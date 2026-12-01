# Tình huống "vị trí đến muộn": tắt dịch vụ vị trí, chụp 2 tấm, sau $DelaySeconds giây bật lại.
# Bản CŨ: ảnh giữ "Chưa có vị trí". Bản MỚI: nghe sự kiện bật định vị (PROVIDERS_CHANGED/MODE_CHANGED)
# và gắn bù ngay cho ảnh đang chờ, kể cả khi bật lại sau khi 8 lần thử nhanh đã hết (thử -DelaySeconds 25).
# Cờ: PerfFlags.locationOptimized (extra "location").
#   .\tools\perf-capture-late-location.ps1 -Mode old
#   .\tools\perf-capture-late-location.ps1 -Mode new
#   .\tools\perf-capture-late-location.ps1 -Mode new -DelaySeconds 25
param(
    [ValidateSet('old', 'new')][string]$Mode = 'new',
    [int]$DelaySeconds = 8,
    [int]$SettleSeconds = 30,
    [string]$OutRoot = 'real-rmx3370'
)
$ErrorActionPreference = 'Continue'
$root = Split-Path -Parent $PSScriptRoot
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
$pkg = 'com.billlocket.app'
$raw = Join-Path $root "docs\assets\perf\$OutRoot\capture-late-location-$Mode.log"

function Find-Node([string]$attr, [string]$value) {
    & $adb shell uiautomator dump /sdcard/ui.xml | Out-Null
    $xml = [xml]((& $adb shell cat /sdcard/ui.xml) -join '')
    $node = $xml.SelectNodes('//node') | Where-Object { $_.$attr -eq $value } | Select-Object -First 1
    if (-not $node) { return $null }
    $m = [regex]::Matches($node.bounds, '\d+')
    @([int](([int]$m[0].Value + [int]$m[2].Value) / 2), [int](([int]$m[1].Value + [int]$m[3].Value) / 2))
}

$flag = if ($Mode -eq 'new') { 'true' } else { 'false' }
& $adb shell am start -W -n "$pkg/.perf.PerfControlActivity" --ez location $flag | Out-Null
& $adb shell cmd location set-location-enabled false
& $adb shell am force-stop $pkg
& $adb shell input keyevent KEYCODE_WAKEUP
& $adb shell am start -n "$pkg/.MainActivity" | Out-Null
Start-Sleep -Seconds 3
$add = Find-Node 'content-desc' 'Ghi lại'
if (-not $add) { 'không thấy nút Ghi lại'; exit 1 }
& $adb shell input tap $add[0] $add[1]
Start-Sleep -Seconds 3
& $adb logcat -c
& $adb shell input tap 540 1870
Start-Sleep -Seconds 2
& $adb shell input tap 540 1870
Start-Sleep -Seconds $DelaySeconds
& $adb shell cmd location set-location-enabled true
Start-Sleep -Seconds $SettleSeconds
$log = & $adb logcat -d -s PerfStats:I PerfLocation:I
$log | Set-Content -Encoding utf8 $raw
& $adb shell uiautomator dump /sdcard/ui.xml | Out-Null
$labels = ((& $adb shell cat /sdcard/ui.xml) -join '') | Select-String -Pattern 'content-desc="([^"]*vị trí[^"]*)"' -AllMatches | ForEach-Object { $_.Matches | ForEach-Object { $_.Groups[1].Value } }
"--- nhãn trên ảnh ---" | Add-Content -Encoding utf8 $raw
$labels | Add-Content -Encoding utf8 $raw
"$Mode"
$log | Select-String 'vị trí'
$labels
& $adb shell input keyevent KEYCODE_BACK
Start-Sleep -Milliseconds 800
$discard = Find-Node 'text' 'Bỏ'
if ($discard) { & $adb shell input tap $discard[0] $discard[1] }
& $adb shell am force-stop $pkg
& $adb shell am start -W -n "$pkg/.perf.PerfControlActivity" --ez location true | Out-Null
