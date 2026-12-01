# Đo thời gian mở màn chụp tới khi khung ngắm CameraX phát khung hình đầu tiên (PreviewView.StreamState.STREAMING).
# Đối chiếu chế độ CŨ (DisposableEffect bind 2 lần: UNKNOWN -> GRANTED) và MỚI (key hasPermission, bind 1 lần), ghim location=true.
# Kết quả lấy từ logcat (PerfStats: "mở camera→khung ngắm", rows = số lần bind).
# Ví dụ:
#   .\tools\perf-camera-open.ps1 -Mode old -Rounds 10
#   .\tools\perf-camera-open.ps1 -Mode new -Rounds 10
param(
    [ValidateSet('old', 'new')][string]$Mode = 'new',
    [int]$Rounds = 10,
    [int]$WaitSeconds = 8,
    [switch]$WarmProcess,
    [string]$OutRoot = 'real-rmx3370'
)
$ErrorActionPreference = 'Continue'
$root = Split-Path -Parent $PSScriptRoot
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
$pkg = 'com.billlocket.app'
$outDir = Join-Path $root "docs\assets\perf\$OutRoot"
New-Item -ItemType Directory -Force -Path $outDir | Out-Null
$out = Join-Path $outDir "camera-open-$Mode.csv"
$raw = Join-Path $outDir "camera-open-$Mode.log"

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

function Median($values) {
    $nums = @($values | Where-Object { $_ -ne '' -and $null -ne $_ } | ForEach-Object { [double]$_ } | Sort-Object)
    if ($nums.Count -eq 0) { return '' }
    $nums[[int][math]::Floor(($nums.Count - 1) / 2)]
}

$flag = if ($Mode -eq 'new') { 'true' } else { 'false' }
'mode,round,open_ms,binds' | Set-Content -Encoding utf8 $out
'' | Set-Content -Encoding utf8 $raw

try {
    Unlock-PhoneIfNeeded
    & $adb shell am start -W -n "$pkg/.perf.PerfControlActivity" --ez capture $flag --ez location true | Out-Null

    for ($r = 1; $r -le $Rounds; $r++) {
        if (-not $WarmProcess -or $r -eq 1) {
            & $adb shell am force-stop $pkg
            Unlock-PhoneIfNeeded
            & $adb shell am start -n "$pkg/.MainActivity" | Out-Null
            Start-Sleep -Seconds 3
        }

        $add = Find-Node 'content-desc' 'Ghi lại'
        if (-not $add) {
            "round ${r}: không thấy nút Ghi lại"
            continue
        }

        & $adb logcat -c
        & $adb shell input tap $add[0] $add[1] | Out-Null

        $openMs = ''
        $binds = ''
        $deadline = (Get-Date).AddSeconds($WaitSeconds)
        while ((Get-Date) -lt $deadline) {
            Start-Sleep -Milliseconds 250
            $probe = & $adb logcat -d -s PerfStats:I
            $match = $probe | Select-String 'mở camera→khung ngắm mode=\S+ ms=(\d+) rows=(\d+)' | Select-Object -Last 1
            if ($match) {
                $openMs = $match.Matches[0].Groups[1].Value
                $binds = $match.Matches[0].Groups[2].Value
                break
            }
        }

        $log = & $adb logcat -d -s PerfStats:I PerfCapture:I
        "## round $r" | Add-Content -Encoding utf8 $raw
        $log | Add-Content -Encoding utf8 $raw

        "$Mode,$r,$openMs,$binds" | Add-Content -Encoding utf8 $out
        "$Mode round $r  open_ms=$openMs  binds=$binds"

        & $adb shell input keyevent KEYCODE_BACK | Out-Null
        Start-Sleep -Milliseconds 800
    }
} finally {
    & $adb shell am force-stop $pkg | Out-Null
    & $adb shell am start -W -n "$pkg/.perf.PerfControlActivity" --ez capture true --ez location true | Out-Null
}

$rows = Import-Csv $out
if ($rows) {
    $msList = @($rows.open_ms | Where-Object { $_ } | ForEach-Object { [int]$_ })
    $minMs = if ($msList.Count -gt 0) { ($msList | Measure-Object -Minimum).Minimum } else { '' }
    $maxMs = if ($msList.Count -gt 0) { ($msList | Measure-Object -Maximum).Maximum } else { '' }
    "SUMMARY mode=$Mode  open_med=$(Median $rows.open_ms)ms (min=${minMs}ms, max=${maxMs}ms)  binds_med=$(Median $rows.binds)"
}
"CSV: $out"
"LOG: $raw"
