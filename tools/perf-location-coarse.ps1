# Case 4 — chỉ cấp quyền "Vị trí gần đúng" (ACCESS_COARSE_LOCATION, Android 12+).
# Cuối script trả lại quyền FINE/COARSE và dịch vụ vị trí như trước khi chạy.
# CŨ: port vẫn hỏi GPS_PROVIDER -> SecurityException -> PermissionDenied (và loại fix > 500 m) -> 0/3 ảnh có vị trí.
# MỚI: bỏ GPS khi thiếu FINE, nhận fix tới 3 000 m, lưu accuracy, nhãn "Vị trí ước tính (±2 km)" -> 3/3.
# Mặc định đẩy fix network giả (test provider) cho kết quả lặp lại được; -RealProviders để dùng Wi-Fi/BTS thật.
#   .\tools\perf-location-coarse.ps1 -Mode old
#   .\tools\perf-location-coarse.ps1 -Mode new
param(
    [ValidateSet('old', 'new')][string]$Mode = 'new',
    [int]$Taps = 3,
    [int]$GapMs = 1500,
    [int]$SettleSeconds = 20,
    [switch]$RealProviders,
    [string]$OutRoot = 'real-rmx3370'
)
$ErrorActionPreference = 'Continue'
. "$PSScriptRoot\perf-location-common.ps1"
$out = Join-Path $root "docs\assets\perf\$OutRoot\location-coarse-$Mode.csv"
$raw = Join-Path $root "docs\assets\perf\$OutRoot\location-coarse-$Mode.log"
$providers = @()
$pusher = $null
try {
    Save-DeviceState
    Set-LocationFlag $Mode
    & $adb shell cmd location set-location-enabled true
    & $adb shell am force-stop $pkg
    Set-AppPermission $coarseLocation $true
    Set-AppPermission $fineLocation $false
    Ensure-AutoLocation
    if (-not $RealProviders) {
        Enable-MockLocation
        Remove-TestProviders @('gps', 'network', 'fused')
        $providers = Add-TestProviders @('gps', 'network', 'fused')
        $pusher = Start-LocationPusher @($providers | Where-Object { $_ -ne 'gps' }) $pointA.Lat $pointA.Lng 35
    }
    'mode,taps,attached,attached_ms,missing,fix_ms,labels' | Set-Content -Encoding utf8 $out
    Open-Capture
    Start-Sleep -Seconds 3
    for ($t = 1; $t -le $Taps; $t++) { Invoke-Shutter; Start-Sleep -Milliseconds $GapMs }
    Start-Sleep -Seconds $SettleSeconds
    $log = & $adb logcat -d -s PerfStats:I PerfLocation:I
    $log | Set-Content -Encoding utf8 $raw
    $labels = Get-LocationLabels
    '--- nhãn ---' | Add-Content -Encoding utf8 $raw
    $labels | Add-Content -Encoding utf8 $raw
    $ok = $log | Select-String 'vị trí: đã gắn mode=\S+ ms=(\d+)' | ForEach-Object { $_.Matches.Groups[1].Value }
    $miss = $log | Select-String 'vị trí: không có mode=\S+ ms=(\d+)' | ForEach-Object { $_.Matches.Groups[1].Value }
    $fix = $log | Select-String 'vị trí: lấy fix mode=\S+ ms=(\d+) rows=(\d+)' | ForEach-Object { "$($_.Matches.Groups[1].Value)ms/±$($_.Matches.Groups[2].Value)m" }
    "$Mode,$Taps,$(@($ok).Count),$($ok -join ' '),$(@($miss).Count),$($fix -join ' '),$($labels -join ' | ')" | Add-Content -Encoding utf8 $out
    "$Mode  đã gắn=$(@($ok).Count)/$Taps [$($ok -join ' ')]  không có=$(@($miss).Count)  lấy fix=[$($fix -join ' ')]"
    $labels
    Close-CaptureDiscard
} finally {
    Stop-LocationPusher $pusher
    if (-not $RealProviders) {
        Remove-TestProviders @('gps', 'network', 'fused')
        Restore-MockLocation
    }
    Restore-AutoLocation
    Restore-DeviceState
    & $adb shell am force-stop $pkg
    Restore-LocationFlag
}
"CSV: $out"
