# Đo trải nghiệm chụp hóa đơn trên máy thật (bản benchmark), chế độ CŨ và MỚI (ghim location=true để cô lập cờ capture).
# Hỗ trợ bấm cố định -Taps (mặc định 10) hoặc bấm tới khi đủ -TargetPhotos ảnh (vd. 10).
# Kết quả lấy từ logcat (PerfStats, PerfCapture): chụp 10 ảnh: tổng, chụp 10 ảnh: xử lý xong, bấm bị bỏ qua, chụp→sẵn sàng, capture.normalize, capture.staged.
# Ví dụ:
#   .\tools\perf-capture-ux.ps1 -Mode old -Rounds 3 -Taps 10 -GapMs 300
#   .\tools\perf-capture-ux.ps1 -Mode new -Rounds 3 -Taps 10 -GapMs 300
#   .\tools\perf-capture-ux.ps1 -Mode old -Rounds 3 -TargetPhotos 10 -GapMs 300
#   .\tools\perf-capture-ux.ps1 -Mode new -Rounds 3 -TargetPhotos 10 -GapMs 300
param(
    [ValidateSet('old', 'new')][string]$Mode = 'new',
    [int]$Rounds = 5,
    [int]$Taps = 10,
    [int]$GapMs = 300,
    [int]$TargetPhotos = 0,
    [int]$MaxTaps = 80,
    [int]$SettleSeconds = 20,
    [int]$ShutterX = 540,
    [int]$ShutterY = 1870,
    [string]$OutRoot = 'real-rmx3370'
)
$ErrorActionPreference = 'Continue'
$root = Split-Path -Parent $PSScriptRoot
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
$pkg = 'com.billlocket.app'
$outDir = Join-Path $root "docs\assets\perf\$OutRoot"
New-Item -ItemType Directory -Force -Path $outDir | Out-Null
$out = Join-Path $outDir "capture-ux-$Mode.csv"
$raw = Join-Path $outDir "capture-ux-$Mode.log"

function Unlock-PhoneIfNeeded {
    & $adb shell input keyevent KEYCODE_WAKEUP | Out-Null
    Start-Sleep -Milliseconds 400
    $win = (& $adb shell dumpsys window) -join "`n"
    $locked = ($win -match 'mDreamingLockscreen=true') -or ($win -match 'isStatusBarKeyguard=true') -or ($win -match 'mShowingLockscreen=true')
    if (-not $locked) { return }
    & $adb shell input swipe 540 1900 540 700 250 | Out-Null
    Start-Sleep -Milliseconds 500
    if (-not [string]::IsNullOrEmpty($env:PHONE_PIN)) {
        & $adb shell input text $env:PHONE_PIN | Out-Null
        & $adb shell input keyevent KEYCODE_ENTER | Out-Null
        Start-Sleep -Seconds 1
    }
}

function Find-Node([string]$attr, [string]$value) {
    & $adb shell uiautomator dump /sdcard/ui.xml | Out-Null
    $rawXml = (& $adb shell cat /sdcard/ui.xml) -join ''
    if ([string]::IsNullOrWhiteSpace($rawXml)) { return $null }
    try {
        $xml = [xml]$rawXml
    } catch {
        return $null
    }
    $node = $xml.SelectNodes('//node') | Where-Object { $_.$attr -eq $value } | Select-Object -First 1
    if (-not $node) { return $null }
    $m = [regex]::Matches($node.bounds, '\d+')
    if ($m.Count -lt 4) { return $null }
    @([int](([int]$m[0].Value + [int]$m[2].Value) / 2), [int](([int]$m[1].Value + [int]$m[3].Value) / 2))
}

function Discard-IfPrompted {
    & $adb shell input keyevent KEYCODE_BACK | Out-Null
    Start-Sleep -Milliseconds 800
    $discard = Find-Node 'text' 'Bỏ'
    if ($discard) {
        & $adb shell input tap $discard[0] $discard[1] | Out-Null
        Start-Sleep -Seconds 1
    }
}

function Median($values) {
    $nums = @($values | Where-Object { $_ -ne '' -and $null -ne $_ } | ForEach-Object { [double]$_ } | Sort-Object)
    if ($nums.Count -eq 0) { return '' }
    $nums[[int][math]::Floor(($nums.Count - 1) / 2)]
}

$flag = if ($Mode -eq 'new') { 'true' } else { 'false' }
'mode,round,taps,photos,burst_10_ms,burst_10_done_ms,ignored_taps,shot_ms,normalize_ms,normalize_mb,staged_kb,staged_src,location_attached,location_ms' | Set-Content -Encoding utf8 $out
'' | Set-Content -Encoding utf8 $raw

try {
    Unlock-PhoneIfNeeded
    & $adb shell am start -W -n "$pkg/.perf.PerfControlActivity" --ez capture $flag --ez location true | Out-Null

    for ($r = 1; $r -le $Rounds; $r++) {
        & $adb shell am force-stop $pkg
        Unlock-PhoneIfNeeded
        & $adb shell am start -n "$pkg/.MainActivity" | Out-Null
        Start-Sleep -Seconds 3
        $add = Find-Node 'content-desc' 'Ghi lại'
        if (-not $add) {
            "round ${r}: không thấy nút Ghi lại"
            continue
        }
        & $adb shell input tap $add[0] $add[1] | Out-Null
        Start-Sleep -Seconds 3
        & $adb logcat -c

        $actualTaps = 0
        if ($TargetPhotos -gt 0) {
            for ($t = 1; $t -le $MaxTaps; $t++) {
                $sw = [System.Diagnostics.Stopwatch]::StartNew()
                & $adb shell input tap $ShutterX $ShutterY | Out-Null
                $actualTaps = $t
                $curLog = & $adb logcat -d -s PerfStats:I
                if ($TargetPhotos -eq 10 -and ($curLog | Select-String 'chụp 10 ảnh: tổng')) { break }
                $readyCount = @($curLog | Select-String 'chụp→sẵn sàng').Count
                if ($readyCount -ge $TargetPhotos) { break }
                $remain = $GapMs - [int]$sw.ElapsedMilliseconds
                if ($remain -gt 0) { Start-Sleep -Milliseconds $remain }
            }
        } else {
            $actualTaps = $Taps
            for ($t = 1; $t -le $Taps; $t++) {
                & $adb shell input tap $ShutterX $ShutterY | Out-Null
                Start-Sleep -Milliseconds $GapMs
            }
        }

        Start-Sleep -Seconds $SettleSeconds
        $log = & $adb logcat -d -s PerfStats:I PerfCapture:I
        "## round $r" | Add-Content -Encoding utf8 $raw
        $log | Add-Content -Encoding utf8 $raw

        $shots = @($log | Select-String 'chụp→sẵn sàng mode=\S+ ms=(\d+)' | ForEach-Object { $_.Matches[0].Groups[1].Value })
        $burstMatches = @($log | Select-String 'chụp 10 ảnh: tổng mode=\S+ ms=(\d+) rows=(\d+)' | ForEach-Object { $_.Matches[0].Groups[1].Value })
        $burst10 = if ($burstMatches.Count -gt 0) { $burstMatches[-1] } else { '' }
        $burstDoneMatches = @($log | Select-String 'chụp 10 ảnh: xử lý xong mode=\S+ ms=(\d+) rows=(\d+)' | ForEach-Object { $_.Matches[0].Groups[1].Value })
        $burst10Done = if ($burstDoneMatches.Count -gt 0) { $burstDoneMatches[-1] } else { '' }
        $ignoredMatches = @($log | Select-String 'bấm bị bỏ qua mode=\S+ ms=\d+ rows=(\d+)' | ForEach-Object { $_.Matches[0].Groups[1].Value })
        $ignored = if ($ignoredMatches.Count -gt 0) { $ignoredMatches[-1] } else { '0' }
        $normMatches = @($log | Select-String 'capture\.normalize ms=(\d+) nativePeakDeltaMb=(-?\d+)')
        $normMs = @($normMatches | ForEach-Object { $_.Matches[0].Groups[1].Value })
        $normMb = @($normMatches | ForEach-Object { $_.Matches[0].Groups[2].Value })
        $stagedMatches = @($log | Select-String 'capture\.staged .*kb=(\d+) src=(\S+)')
        $stagedKb = @($stagedMatches | ForEach-Object { $_.Matches[0].Groups[1].Value })
        $stagedSrc = @($stagedMatches | ForEach-Object { $_.Matches[0].Groups[2].Value } | Select-Object -Unique)
        $locOk = @($log | Select-String 'vị trí: đã gắn mode=\S+ ms=(\d+)' | ForEach-Object { $_.Matches[0].Groups[1].Value })

        "$Mode,$r,$actualTaps,$($shots.Count),$burst10,$burst10Done,$ignored,$($shots -join ' '),$($normMs -join ' '),$($normMb -join ' '),$($stagedKb -join ' '),$($stagedSrc -join ' '),$($locOk.Count),$($locOk -join ' ')" | Add-Content -Encoding utf8 $out
        "$Mode round $r  photos=$($shots.Count)/$actualTaps  burst10=${burst10}ms  done10=${burst10Done}ms  ignored=$ignored  shot=[$($shots -join ' ')]  normMs=[$($normMs -join ' ')]  normMb=[$($normMb -join ' ')]  stagedKb=[$($stagedKb -join ' ')] src=[$($stagedSrc -join ' ')]"

        Discard-IfPrompted
    }
} finally {
    Discard-IfPrompted
    & $adb shell am force-stop $pkg | Out-Null
    & $adb shell am start -W -n "$pkg/.perf.PerfControlActivity" --ez capture true --ez location true | Out-Null
}

$rows = Import-Csv $out
if ($rows) {
    $allShots = $rows.shot_ms | ForEach-Object { $_ -split ' ' } | Where-Object { $_ }
    $allNormMs = $rows.normalize_ms | ForEach-Object { $_ -split ' ' } | Where-Object { $_ }
    $allNormMb = $rows.normalize_mb | ForEach-Object { $_ -split ' ' } | Where-Object { $_ }
    $allStagedKb = $rows.staged_kb | ForEach-Object { $_ -split ' ' } | Where-Object { $_ }
    "SUMMARY mode=$Mode  photos_med=$(Median $rows.photos)  burst10_med=$(Median $rows.burst_10_ms)ms  done10_med=$(Median $rows.burst_10_done_ms)ms  ignored_med=$(Median $rows.ignored_taps)  shot_med=$(Median $allShots)ms  norm_med=$(Median $allNormMs)ms/+$(Median $allNormMb)MB  staged_med=$(Median $allStagedKb)KB"
}
"CSV: $out"
"LOG: $raw"
