# Đo trải nghiệm chụp hóa đơn trên máy thật (bản benchmark), chế độ CŨ và MỚI.
# Mỗi lượt: mở màn chụp, bấm nút chụp $Taps lần cách nhau $GapMs, chờ xử lý và gắn vị trí, rồi hủy bản nháp.
# Kết quả lấy từ logcat (PerfStats, PerfCapture). Ví dụ:
#   .\tools\perf-capture-ux.ps1 -Mode old -Rounds 5
#   .\tools\perf-capture-ux.ps1 -Mode new -Rounds 5
param(
    [ValidateSet('old', 'new')][string]$Mode = 'new',
    [int]$Rounds = 5,
    [int]$Taps = 5,
    [int]$GapMs = 300,
    [int]$SettleSeconds = 20,
    [string]$OutRoot = 'real-rmx3370'
)
$ErrorActionPreference = 'Continue'
$root = Split-Path -Parent $PSScriptRoot
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
$pkg = 'com.billlocket.app'
$out = Join-Path $root "docs\assets\perf\$OutRoot\capture-ux-$Mode.csv"
$raw = Join-Path $root "docs\assets\perf\$OutRoot\capture-ux-$Mode.log"

function Find-Node([string]$attr, [string]$value) {
    & $adb shell uiautomator dump /sdcard/ui.xml | Out-Null
    $xml = [xml]((& $adb shell cat /sdcard/ui.xml) -join '')
    $node = $xml.SelectNodes('//node') | Where-Object { $_.$attr -eq $value } | Select-Object -First 1
    if (-not $node) { return $null }
    $m = [regex]::Matches($node.bounds, '\d+')
    @([int](([int]$m[0].Value + [int]$m[2].Value) / 2), [int](([int]$m[1].Value + [int]$m[3].Value) / 2))
}

$flag = if ($Mode -eq 'new') { 'true' } else { 'false' }
& $adb shell am start -W -n "$pkg/.perf.PerfControlActivity" --ez capture $flag | Out-Null
'mode,round,taps,photos,shot_ms,normalize_ms,location_attached,location_ms' | Set-Content -Encoding utf8 $out
'' | Set-Content -Encoding utf8 $raw

for ($r = 1; $r -le $Rounds; $r++) {
    & $adb shell am force-stop $pkg
    & $adb shell input keyevent KEYCODE_WAKEUP
    & $adb shell am start -n "$pkg/.MainActivity" | Out-Null
    Start-Sleep -Seconds 3
    $add = Find-Node 'content-desc' 'Ghi lại'
    if (-not $add) { "round ${r}: không thấy nút Ghi lại"; continue }
    & $adb shell input tap $add[0] $add[1]
    Start-Sleep -Seconds 3
    & $adb logcat -c
    for ($t = 1; $t -le $Taps; $t++) {
        & $adb shell input tap 540 1870
        Start-Sleep -Milliseconds $GapMs
    }
    Start-Sleep -Seconds $SettleSeconds
    $log = & $adb logcat -d -s PerfStats:I PerfCapture:I
    "## round $r" | Add-Content -Encoding utf8 $raw
    $log | Add-Content -Encoding utf8 $raw
    $shots = $log | Select-String 'chụp→sẵn sàng mode=\S+ ms=(\d+)' | ForEach-Object { $_.Matches.Groups[1].Value }
    $norm = $log | Select-String 'capture.normalize ms=(\d+)' | ForEach-Object { $_.Matches.Groups[1].Value }
    $locOk = $log | Select-String 'vị trí: đã gắn mode=\S+ ms=(\d+)' | ForEach-Object { $_.Matches.Groups[1].Value }
    "$Mode,$r,$Taps,$(@($shots).Count),$($shots -join ' '),$($norm -join ' '),$(@($locOk).Count),$($locOk -join ' ')" | Add-Content -Encoding utf8 $out
    "$Mode round $r  photos=$(@($shots).Count)/$Taps  shot=[$($shots -join ' ')]  normalize=[$($norm -join ' ')]  location=$(@($locOk).Count) [$($locOk -join ' ')]"

    & $adb shell input keyevent KEYCODE_BACK
    Start-Sleep -Milliseconds 800
    $discard = Find-Node 'text' 'Bỏ'
    if ($discard) { & $adb shell input tap $discard[0] $discard[1]; Start-Sleep -Seconds 1 }
}
& $adb shell am force-stop $pkg
& $adb shell am start -W -n "$pkg/.perf.PerfControlActivity" --ez capture true | Out-Null
"CSV: $out"
