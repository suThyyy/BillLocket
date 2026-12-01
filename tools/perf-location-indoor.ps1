# Case 2 — chụp trong nhà / GPS yếu: test provider gps không bao giờ trả, network trả sau ~0,5 s.
# CŨ: port chờ awaitAll tới hết 12 s của gps (vị trí: lấy fix ≈ 12 000 ms), ảnh thường "Chưa có vị trí".
# MỚI: đua nguồn, network ≤ 50 m trả ngay và tắt gps (vị trí: lấy fix ≈ 0,5–1,5 s).
#   .\tools\perf-location-indoor.ps1 -Mode old
#   .\tools\perf-location-indoor.ps1 -Mode new -Rounds 3
param(
    [ValidateSet('old', 'new')][string]$Mode = 'new',
    [int]$Rounds = 1,
    [int]$Taps = 3,
    [int]$GapMs = 1500,
    [int]$NetworkDelayMs = 500,
    [double]$NetworkAccuracy = 35,
    [int]$SettleSeconds = 20,
    [string]$OutRoot = 'real-rmx3370'
)
$ErrorActionPreference = 'Continue'
. "$PSScriptRoot\perf-location-common.ps1"
$out = Join-Path $root "docs\assets\perf\$OutRoot\location-indoor-$Mode.csv"
$raw = Join-Path $root "docs\assets\perf\$OutRoot\location-indoor-$Mode.log"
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
    $providers = Add-TestProviders @('gps', 'network', 'fused')
    'mode,round,taps,fix_ms,attached,attached_ms,missing' | Set-Content -Encoding utf8 $out
    '' | Set-Content -Encoding utf8 $raw
    for ($r = 1; $r -le $Rounds; $r++) {
        # Re-adding the providers clears their last known location, so every round starts with no cache.
        Remove-TestProviders $providers
        $providers = Add-TestProviders @('gps', 'network', 'fused')
        $netProviders = @($providers | Where-Object { $_ -ne 'gps' })
        Open-Capture
        Start-Sleep -Milliseconds $NetworkDelayMs
        $pusher = Start-LocationPusher $netProviders $pointA.Lat $pointA.Lng $NetworkAccuracy
        Start-Sleep -Seconds 2
        for ($t = 1; $t -le $Taps; $t++) { Invoke-Shutter; Start-Sleep -Milliseconds $GapMs }
        Start-Sleep -Seconds $SettleSeconds
        Stop-LocationPusher $pusher; $pusher = $null
        $log = & $adb logcat -d -s PerfStats:I PerfLocation:I
        "## round $r" | Add-Content -Encoding utf8 $raw
        $log | Add-Content -Encoding utf8 $raw
        $labels = Get-LocationLabels
        '--- nhãn ---' | Add-Content -Encoding utf8 $raw
        $labels | Add-Content -Encoding utf8 $raw
        $fix = $log | Select-String 'vị trí: lấy fix mode=\S+ ms=(\d+)' | ForEach-Object { $_.Matches.Groups[1].Value }
        $ok = $log | Select-String 'vị trí: đã gắn mode=\S+ ms=(\d+)' | ForEach-Object { $_.Matches.Groups[1].Value }
        $miss = $log | Select-String 'vị trí: không có mode=\S+ ms=(\d+)' | ForEach-Object { $_.Matches.Groups[1].Value }
        "$Mode,$r,$Taps,$($fix -join ' '),$(@($ok).Count),$($ok -join ' '),$(@($miss).Count)" | Add-Content -Encoding utf8 $out
        "$Mode round $r  lấy fix=[$($fix -join ' ')] ms  đã gắn=$(@($ok).Count)/$Taps [$($ok -join ' ')]  không có=$(@($miss).Count)"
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
