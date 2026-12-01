# Chạy Macrobenchmark cho một cấu hình PerfFlags và lưu JSON vào docs/assets/perf/<OutName>.
# Ví dụ:
#   .\tools\perf-run-macro.ps1 -OutName macro-d2-old -Count 10000 -Optimized false -Fts false -Aggregation false -Paging false
#   .\tools\perf-run-macro.ps1 -OutName macro-d2-new -Count 10000
#   .\tools\perf-run-macro.ps1 -OutName macro-d2-bp -Count 10000 -Compilation baseline -SkipInstall
param(
    [Parameter(Mandatory = $true)][string]$OutName,
    [int]$Count = 10000,
    [int]$Iterations = 5,
    [ValidateSet('none', 'full', 'baseline')][string]$Compilation = 'none',
    [string]$Optimized = 'true',
    [string]$Fts = 'true',
    [string]$Aggregation = 'true',
    [string]$Paging = 'true',
    [string]$Deferred = 'true',
    [switch]$NoMinify,
    [string]$Class = '',
    [switch]$SkipInstall,
    [string]$OutRoot = 'final-emulator-api34',
    # ColorOS (máy thật) hỏi xác nhận mỗi lần cài gói MỚI: giữ gói lại, chỉ xóa dữ liệu rồi cài đè.
    [switch]$KeepPackage
)
$ErrorActionPreference = 'Continue'
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root
if (-not $env:ANDROID_HOME) { $env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk" }
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-17'
$adb = "$env:ANDROID_HOME\platform-tools\adb.exe"

$extra = @(); if ($NoMinify) { $extra += '-PperfNoMinify=true' }
if (-not $SkipInstall) {
    # Clean install each run: no stale data, compiled code or Coil cache filling the device.
    & $adb shell am force-stop com.billlocket.app
    & $adb shell pm clear com.billlocket.app 2>$null | Out-Null
    if (-not $KeepPackage) { & $adb uninstall com.billlocket.app 2>$null | Out-Null }
}
if (-not $SkipInstall) { .\gradlew.bat :app:installBenchmark @extra; if ($LASTEXITCODE -ne 0) { throw 'installBenchmark failed' } }

& $adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity --ez optimized $Optimized --ez fts $Fts --ez aggregation $Aggregation --ez paging $Paging --ez deferredStartup $Deferred | Out-Null
Start-Sleep -Seconds 2
& $adb logcat -d -s PerfFlags:I | Select-Object -Last 3

$gradleArgs = $extra + @(
    ':macrobenchmark:connectedBenchmarkAndroidTest',
    '-Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true',
    "-Pandroid.testInstrumentationRunnerArguments.perfCount=$Count",
    "-Pandroid.testInstrumentationRunnerArguments.perfIterations=$Iterations",
    "-Pandroid.testInstrumentationRunnerArguments.perfCompilation=$Compilation",
    '-Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.suppressErrors=EMULATOR,UNLOCKED'
)
if ($Class) { $gradleArgs += "-Pandroid.testInstrumentationRunnerArguments.class=$Class" }
$outRoot = 'macrobenchmark\build\outputs\connected_android_test_additional_output'
if (Test-Path $outRoot) { Remove-Item -Recurse -Force $outRoot }
.\gradlew.bat @gradleArgs
$status = $LASTEXITCODE

$src = Get-ChildItem 'macrobenchmark\build\outputs\connected_android_test_additional_output\benchmark\connected' -Directory | Select-Object -First 1
$dst = Join-Path $root "docs\assets\perf\$OutRoot\$OutName"
New-Item -ItemType Directory -Force $dst | Out-Null
Get-ChildItem $src.FullName -Filter *.json | Copy-Item -Destination $dst
"flags: optimized=$Optimized fts=$Fts aggregation=$Aggregation paging=$Paging deferredStartup=$Deferred noMinify=$NoMinify count=$Count iterations=$Iterations compilation=$Compilation gradleExit=$status" | Out-File -Encoding utf8 (Join-Path $dst 'config.txt')
Write-Output "saved to $dst (gradle exit $status)"
