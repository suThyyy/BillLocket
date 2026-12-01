# Tình huống "vị trí đến muộn": tắt dịch vụ vị trí, chụp 2 tấm, sau $DelaySeconds giây bật lại.
# Bản CŨ: ảnh giữ "Chưa có vị trí". Bản MỚI: nghe sự kiện bật định vị (PROVIDERS_CHANGED/MODE_CHANGED)
# và gắn bù ngay cho ảnh đang chờ, kể cả khi bật lại sau khi 8 lần thử nhanh đã hết (thử -DelaySeconds 25).
# Cờ: capture ghim MỚI, location theo -Mode. Cuối script trả lại dịch vụ vị trí, quyền và chip vị trí như ban đầu.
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
. "$PSScriptRoot\perf-location-common.ps1"
$raw = Join-Path $root "docs\assets\perf\$OutRoot\capture-late-location-$Mode.log"
try {
    Save-DeviceState
    Set-LocationFlag $Mode
    & $adb shell cmd location set-location-enabled true
    Set-AppPermission $coarseLocation $true
    Set-AppPermission $fineLocation $true
    Ensure-AutoLocation
    & $adb shell cmd location set-location-enabled false
    Open-Capture
    Start-Sleep -Seconds 3
    & $adb logcat -c
    Invoke-Shutter
    Start-Sleep -Seconds 2
    Invoke-Shutter
    Start-Sleep -Seconds $DelaySeconds
    & $adb shell cmd location set-location-enabled true
    Start-Sleep -Seconds $SettleSeconds
    $log = & $adb logcat -d -s PerfStats:I PerfLocation:I
    $log | Set-Content -Encoding utf8 $raw
    $labels = Get-LocationLabels
    '--- nhãn trên ảnh ---' | Add-Content -Encoding utf8 $raw
    $labels | Add-Content -Encoding utf8 $raw
    "$Mode"
    $log | Select-String 'vị trí'
    $labels
    Close-CaptureDiscard
} finally {
    Restore-AutoLocation
    Restore-DeviceState
    & $adb shell am force-stop $pkg
    Restore-LocationFlag
}
