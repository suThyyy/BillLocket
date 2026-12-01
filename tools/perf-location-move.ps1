# Case 3 — đổi chỗ đột ngột: mở màn chụp ở A (Hồ Gươm), chụp ảnh 1, "đi" sang B (Mỹ Đình, ~7,9 km), chờ vài giây, chụp ảnh 2.
# CŨ: ảnh 2 vẫn mang tọa độ A (dùng lại kết quả làm nóng 30 s / cache chọn theo độ chính xác).
# MỚI: ảnh 2 gắn tạm rồi tự sửa sang B ("Đã cập nhật vị trí"), PerfStats "vị trí: đã sửa".
# Kết quả cuối của từng ảnh lấy từ logcat PerfLocation (dòng cuối của mỗi imageId).
#   .\tools\perf-location-move.ps1 -Mode old
#   .\tools\perf-location-move.ps1 -Mode new
param(
    [ValidateSet('old', 'new')][string]$Mode = 'new',
    [int]$Rounds = 1,
    [int]$WaitAfterMoveSeconds = 4,
    [double]$Accuracy = 8,
    [int]$SettleSeconds = 15,
    [string]$OutRoot = 'real-rmx3370'
)
$ErrorActionPreference = 'Continue'
. "$PSScriptRoot\perf-location-common.ps1"
$out = Join-Path $root "docs\assets\perf\$OutRoot\location-move-$Mode.csv"
$raw = Join-Path $root "docs\assets\perf\$OutRoot\location-move-$Mode.log"
$providers = @()
$pusher = $null
try {
    Save-DeviceState
    Set-LocationFlag $Mode
    & $adb shell cmd location set-location-enabled true
    Set-AppPermission $coarseLocation $true
    Set-AppPermission $fineLocation $true
    Ensure-AutoLocation
    Enable-MockLocation
    'mode,round,photo,image_id,lat,lng,accuracy_m,age_ms,source,event,dist_to_A_m,dist_to_B_m,correct_place' | Set-Content -Encoding utf8 $out
    '' | Set-Content -Encoding utf8 $raw
    for ($r = 1; $r -le $Rounds; $r++) {
        Remove-TestProviders @('gps', 'network', 'fused')
        $providers = Add-TestProviders @('gps', 'network', 'fused')
        $pusher = Start-LocationPusher $providers $pointA.Lat $pointA.Lng $Accuracy
        Start-Sleep -Seconds 3
        Open-Capture
        Start-Sleep -Seconds 4
        Invoke-Shutter
        Start-Sleep -Seconds 3
        Stop-LocationPusher $pusher
        $pusher = Start-LocationPusher $providers $pointB.Lat $pointB.Lng $Accuracy
        Start-Sleep -Seconds $WaitAfterMoveSeconds
        Invoke-Shutter
        Start-Sleep -Seconds $SettleSeconds
        Stop-LocationPusher $pusher; $pusher = $null

        $log = & $adb logcat -d -s PerfStats:I PerfLocation:I
        "## round $r" | Add-Content -Encoding utf8 $raw
        $log | Add-Content -Encoding utf8 $raw
        $labels = Get-LocationLabels
        '--- nhãn ---' | Add-Content -Encoding utf8 $raw
        $labels | Add-Content -Encoding utf8 $raw

        $photos = @(Get-FinalPhotoLocations $log)
        $expected = @($pointA, $pointB)
        for ($i = 0; $i -lt $photos.Count; $i++) {
            $p = $photos[$i]
            $dA = [Math]::Round((Get-DistanceMeters $p.Lat $p.Lng $pointA.Lat $pointA.Lng))
            $dB = [Math]::Round((Get-DistanceMeters $p.Lat $p.Lng $pointB.Lat $pointB.Lng))
            $want = if ($i -lt $expected.Count) { $expected[$i] } else { $pointB }
            $dWant = if ($want -eq $pointA) { $dA } else { $dB }
            $correct = if ($dWant -le 100) { 'yes' } else { 'no' }
            $line = [string]::Format([Globalization.CultureInfo]::InvariantCulture,
                '{0},{1},{2},{3},{4:F6},{5:F6},{6},{7},{8},{9},{10},{11},{12}',
                $Mode, $r, ($i + 1), $p.ImageId, $p.Lat, $p.Lng, $p.Accuracy, $p.AgeMs, $p.Source, $p.Event, $dA, $dB, $correct)
            $line | Add-Content -Encoding utf8 $out
            "$Mode round $r  ảnh $($i + 1): cách A $dA m, cách B $dB m, mong đợi $($want.Name) -> $correct  (sự kiện cuối: $($p.Event), nguồn $($p.Source))"
        }
        $fixed = $log | Select-String 'vị trí: đã sửa mode=\S+ ms=(\d+) rows=(\d+)' | ForEach-Object { "$($_.Matches.Groups[1].Value) ms / lệch $($_.Matches.Groups[2].Value) m" }
        if ($fixed) { "vị trí: đã sửa -> $($fixed -join '; ')" }
        $labels
        Close-CaptureDiscard
    }
} finally {
    Stop-LocationPusher $pusher
    Remove-TestProviders @('gps', 'network', 'fused')
    Restore-MockLocation
    Restore-AutoLocation
    Restore-DeviceState
    & $adb shell am force-stop $pkg
    Restore-LocationFlag
}
"CSV: $out"
