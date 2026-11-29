# Đo khởi động lạnh bằng `am start -W` (TTID = TotalTime) và log "Fully drawn" (TTFD) trên máy thật.
# Dùng thay Macrobenchmark trên máy ColorOS (Hans đóng băng tiến trình instrumentation).
# Ví dụ:
#   .\tools\perf-startup-amstart.ps1 -Name A0-truoc -Apk nominify.apk -Flags off -Deferred false -Compile verify
param(
    [Parameter(Mandatory)][string]$Name,
    [Parameter(Mandatory)][string]$Apk,
    [ValidateSet('on', 'off')][string]$Flags = 'on',
    [string]$Deferred = 'true',
    [ValidateSet('verify', 'baseline')][string]$Compile = 'verify',
    [string]$Dm = '',
    [int]$Count = 20000,
    [int]$Runs = 10,
    [string]$OutRoot = 'real-rmx3370'
)
$ErrorActionPreference = 'Continue'
$root = Split-Path -Parent $PSScriptRoot
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
$pkg = 'com.billlocket.app'
$out = Join-Path $root "docs\assets\perf\$OutRoot\startup-$Name.csv"

# ColorOS chặn `cmd package compile`; trạng thái sau khi cài là `verify`. Baseline Profile: cài kèm
# dex metadata (.dm) để ART biên dịch speed-profile ngay lúc cài.
if ($Compile -eq 'baseline') {
    & $adb install-multiple -r $Apk $Dm | Select-Object -Last 1
} else {
    & $adb install -r $Apk | Select-Object -Last 1
}
& $adb shell "dumpsys package dexopt | grep -A2 '\[$pkg\]' | grep status"
& $adb shell input keyevent KEYCODE_WAKEUP
& $adb logcat -c
& $adb shell am start -W -n "$pkg/.perf.PerfSeedActivity" --ei count $Count --el seed 42 --ez confirmWipe true | Out-Null
for ($i = 0; $i -lt 120; $i++) {
    if (& $adb logcat -d -s PerfSeed:I | Select-String 'PERF_SEED_DONE') { break }
    Start-Sleep -Seconds 2
}
& $adb logcat -d -s PerfSeed:I | Select-Object -Last 1
$on = if ($Flags -eq 'on') { 'true' } else { 'false' }
& $adb shell am start -W -n "$pkg/.perf.PerfControlActivity" --ez optimized $on --ez fts $on --ez aggregation $on --ez paging $on --ez deferredStartup $Deferred | Out-Null
Start-Sleep -Seconds 2
& $adb logcat -d -s PerfFlags:I | Select-Object -Last 1
& $adb shell am force-stop $pkg


'run,ttid_ms,ttfd_ms' | Set-Content -Encoding utf8 $out
for ($r = 1; $r -le $Runs; $r++) {
    & $adb shell am force-stop $pkg
    & $adb shell input keyevent KEYCODE_WAKEUP
    Start-Sleep -Seconds 2
    & $adb logcat -c
    $res = & $adb shell am start -W -n "$pkg/.MainActivity"
    $ttid = ($res | Select-String 'TotalTime: (\d+)').Matches.Groups[1].Value
    $ttfd = ''
    for ($w = 0; $w -lt 20 -and -not $ttfd; $w++) {
        Start-Sleep -Milliseconds 500
        $line = & $adb logcat -d -s ActivityTaskManager:I | Select-String "Fully drawn $pkg"
        if ($line) {
            $m = [regex]::Match(($line | Select-Object -Last 1).Line, '\+(?:(\d+)s)?(\d+)ms')
            $ttfd = [int]($m.Groups[1].Value -as [int]) * 1000 + [int]$m.Groups[2].Value
        }
    }
    "$r,$ttid,$ttfd" | Add-Content -Encoding utf8 $out
    "$Name run $r  TTID=$ttid  TTFD=$ttfd"
}
& $adb shell am force-stop $pkg
& $adb shell input keyevent KEYCODE_HOME
$rows = Import-Csv $out
function Median($v) { $s = $v | Sort-Object { [double]$_ }; $s[[int][math]::Floor(($s.Count - 1) / 2)] }
"$Name  TTID median=$(Median ($rows.ttid_ms | ? { $_ }))  TTFD median=$(Median ($rows.ttfd_ms | ? { $_ }))"
