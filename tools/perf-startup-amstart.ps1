# Đo khởi động lạnh bằng `am start -W` (TTID = TotalTime), log "Fully drawn" (TTFD) và
# PerfStats (`khởi động: db.onOpen`, `khởi động: lên lịch WorkManager`) trên máy thật.
# Dùng thay Macrobenchmark trên máy ColorOS (Hans đóng băng tiến trình instrumentation).
# Nếu màn hình bị khóa, đặt $env:PHONE_PIN trước khi chạy (không ghi PIN ra log/file).
#
# Ví dụ:
#   .\tools\perf-startup-amstart.ps1 -Mode old -SkipSeed -Runs 10
#   .\tools\perf-startup-amstart.ps1 -Mode new -SkipSeed -Runs 10
#   .\tools\perf-startup-amstart.ps1 -Name A2-sau -Apk app-benchmark.apk -Flags on -Deferred true -Compile verify
param(
    [string]$Name = '',
    [string]$Apk = '',
    [ValidateSet('', 'old', 'new')][string]$Mode = '',
    [ValidateSet('on', 'off')][string]$Flags = 'on',
    [string]$Deferred = 'true',
    [ValidateSet('verify', 'baseline')][string]$Compile = 'verify',
    [string]$Dm = '',
    [int]$Count = 20000,
    [int]$Runs = 10,
    [switch]$SkipSeed,
    [string]$OutRoot = 'real-rmx3370'
)

$ErrorActionPreference = 'Continue'
$root = Split-Path -Parent $PSScriptRoot
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
$pkg = 'com.billlocket.app'

if ($Mode) {
    $Deferred = if ($Mode -eq 'new') { 'true' } else { 'false' }
    if (-not $Name) { $Name = "deferred-$Mode" }
}
if (-not $Name) {
    $Name = if ($Deferred -eq 'true') { 'deferred-new' } else { 'deferred-old' }
}

$outDir = Join-Path $root "docs\assets\perf\$OutRoot"
New-Item -ItemType Directory -Path $outDir -Force | Out-Null
$out = Join-Path $outDir "startup-$Name.csv"
$raw = Join-Path $outDir "startup-$Name.log"

function Read-PerfFlagsXml {
    $xmlText = (& $adb shell run-as $pkg cat shared_prefs/perf_flags.xml 2>$null) -join "`n"
    if ($xmlText -and $xmlText -match '<map') { return $xmlText }
    return $null
}

function Get-PrefBool([string]$xmlText, [string]$key, [string]$defaultValue = 'true') {
    if (-not $xmlText) { return $defaultValue }
    $m = [regex]::Match($xmlText, "name=`"$([regex]::Escape($key))`"\s+value=`"(true|false)`"")
    if ($m.Success) { return $m.Groups[1].Value }
    return $defaultValue
}

function Unlock-DeviceIfNeeded {
    & $adb shell input keyevent KEYCODE_WAKEUP | Out-Null
    $lockState = (& $adb shell dumpsys window | Select-String 'mDreamingLockscreen=true|isStatusBarKeyguard=true')
    if ($lockState) {
        & $adb shell input swipe 540 1900 540 700 250 | Out-Null
        Start-Sleep -Milliseconds 500
        if ($env:PHONE_PIN) {
            & $adb shell input text $env:PHONE_PIN | Out-Null
            & $adb shell input keyevent KEYCODE_ENTER | Out-Null
            Start-Sleep -Milliseconds 800
        }
    }
}

function Median($v) {
    $valid = @($v | Where-Object { $_ -ne '' -and $null -ne $_ } | Sort-Object { [double]$_ })
    if ($valid.Count -eq 0) { return '' }
    return $valid[[int][math]::Floor(($valid.Count - 1) / 2)]
}

# Đọc trạng thái 5 cờ trước khi chạy (bản benchmark không debuggable sẽ rơi về mặc định true).
$priorXml = Read-PerfFlagsXml
$origOptimized = Get-PrefBool $priorXml 'optimized_queries' 'true'
$origFts = Get-PrefBool $priorXml 'fts_search' 'true'
$origAggregation = Get-PrefBool $priorXml 'sql_aggregation' 'true'
$origPaging = Get-PrefBool $priorXml 'paging_search' 'true'
$origDeferred = Get-PrefBool $priorXml 'deferred_startup' 'true'

try {
    Unlock-DeviceIfNeeded

    # ColorOS chặn `cmd package compile`; trạng thái sau khi cài là `verify`. Baseline Profile: cài kèm
    # dex metadata (.dm) để ART biên dịch speed-profile ngay lúc cài.
    if ($Apk) {
        if ($Compile -eq 'baseline') {
            & $adb install-multiple -r $Apk $Dm | Select-Object -Last 1
        } else {
            & $adb install -r $Apk | Select-Object -Last 1
        }
        & $adb shell "dumpsys package dexopt | grep -A2 '\[$pkg\]' | grep status"
    }

    if (-not $SkipSeed) {
        & $adb logcat -c
        & $adb shell am start -W -n "$pkg/.perf.PerfSeedActivity" --ei count $Count --el seed 42 --ez confirmWipe true | Out-Null
        for ($i = 0; $i -lt 120; $i++) {
            if (& $adb logcat -d -s PerfSeed:I | Select-String 'PERF_SEED_DONE') { break }
            Start-Sleep -Seconds 2
        }
        & $adb logcat -d -s PerfSeed:I | Select-Object -Last 1
    }

    $on = if ($Flags -eq 'on') { 'true' } else { 'false' }
    & $adb shell am start -W -n "$pkg/.perf.PerfControlActivity" --ez optimized $on --ez fts $on --ez aggregation $on --ez paging $on --ez deferredStartup $Deferred | Out-Null
    Start-Sleep -Seconds 2
    & $adb shell am force-stop $pkg | Out-Null

    'run,ttid_ms,ttfd_ms,db_open_ms,db_open_sql,work_ms,work_mode' | Set-Content -Encoding utf8 $out
    '' | Set-Content -Encoding utf8 $raw

    for ($r = 1; $r -le $Runs; $r++) {
        & $adb shell am force-stop $pkg | Out-Null
        Unlock-DeviceIfNeeded
        Start-Sleep -Seconds 2
        & $adb logcat -c
        $res = & $adb shell am start -W -n "$pkg/.MainActivity"
        $ttidMatch = $res | Select-String 'TotalTime: (\d+)' | Select-Object -First 1
        $ttid = if ($ttidMatch) { $ttidMatch.Matches.Groups[1].Value } else { '' }

        $ttfd = ''
        for ($w = 0; $w -lt 20 -and -not $ttfd; $w++) {
            Start-Sleep -Milliseconds 500
            $line = & $adb logcat -d -s ActivityTaskManager:I | Select-String "Fully drawn $pkg"
            if ($line) {
                $m = [regex]::Match(($line | Select-Object -Last 1).Line, '\+(?:(\d+)s)?(\d+)ms')
                $ttfd = [int]($m.Groups[1].Value -as [int]) * 1000 + [int]$m.Groups[2].Value
            }
        }

        # Chờ tối đa 3 s sau TTFD để thu đủ log nền `khởi động: lên lịch WorkManager` (sau khung hình đầu ở MỚI).
        $dbMs = ''; $dbSql = ''; $workMs = ''; $workMode = ''
        $statsDeadline = (Get-Date).AddMilliseconds(3000)
        do {
            $perfLog = & $adb logcat -d -s PerfStats:I
            $dbMatch = $perfLog | Select-String 'khởi động: db\.onOpen mode=\S+ ms=(\d+) rows=(\d+)' | Select-Object -Last 1
            $workMatch = $perfLog | Select-String 'khởi động: lên lịch WorkManager mode=(\S+) ms=(\d+) rows=\d+' | Select-Object -Last 1
            if ($dbMatch) {
                $dbMs = $dbMatch.Matches.Groups[1].Value
                $dbSql = $dbMatch.Matches.Groups[2].Value
            }
            if ($workMatch) {
                $workMode = $workMatch.Matches.Groups[1].Value
                $workMs = $workMatch.Matches.Groups[2].Value
            }
            if (-not ($dbMatch -and $workMatch)) { Start-Sleep -Milliseconds 300 }
        } while ((-not ($dbMatch -and $workMatch)) -and ((Get-Date) -lt $statsDeadline))

        "## run $r (TTID=$ttid TTFD=$ttfd)" | Add-Content -Encoding utf8 $raw
        $perfLog | Add-Content -Encoding utf8 $raw
        "$r,$ttid,$ttfd,$dbMs,$dbSql,$workMs,$workMode" | Add-Content -Encoding utf8 $out
        Write-Host "$Name run $r  TTID=${ttid}ms  TTFD=${ttfd}ms  db.onOpen=${dbMs}ms (${dbSql} SQL)  work=${workMs}ms ($workMode)"
    }

    $rows = Import-Csv $out
    $steady = @($rows | Select-Object -Skip 1)
    Write-Host "$Name (all n=$($rows.Count))   TTID median=$(Median $rows.ttid_ms) ms  TTFD median=$(Median $rows.ttfd_ms) ms  db.onOpen median=$(Median $rows.db_open_ms) ms  work median=$(Median $rows.work_ms) ms"
    if ($steady.Count -gt 0) {
        Write-Host "$Name (runs 2..$Runs) TTID median=$(Median $steady.ttid_ms) ms  TTFD median=$(Median $steady.ttfd_ms) ms  db.onOpen median=$(Median $steady.db_open_ms) ms  work median=$(Median $steady.work_ms) ms"
    }
    Write-Host "CSV: $out"
    Write-Host "LOG: $raw"
} finally {
    & $adb shell am force-stop $pkg | Out-Null
    & $adb shell am start -W -n "$pkg/.perf.PerfControlActivity" --ez optimized $origOptimized --ez fts $origFts --ez aggregation $origAggregation --ez paging $origPaging --ez deferredStartup $origDeferred | Out-Null
    & $adb shell am force-stop $pkg | Out-Null
    & $adb shell input keyevent KEYCODE_HOME | Out-Null
}
