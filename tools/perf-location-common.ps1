# Hàm dùng chung cho tools/perf-location-*.ps1 (dot-source: . "$PSScriptRoot\perf-location-common.ps1").
[Console]::OutputEncoding = [Text.Encoding]::UTF8
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
$pkg = 'com.billlocket.app'
$root = Split-Path -Parent $PSScriptRoot
$shutterX = 540
$shutterY = 1870
$pointA = @{ Name = 'A (Hồ Gươm)'; Lat = 21.028511; Lng = 105.854200 }
$pointB = @{ Name = 'B (Mỹ Đình)'; Lat = 21.028200; Lng = 105.778000 }

function Find-Node([string]$attr, [string]$value) {
    & $adb shell uiautomator dump /sdcard/ui.xml | Out-Null
    $xml = [xml]((& $adb shell cat /sdcard/ui.xml) -join '')
    $node = $xml.SelectNodes('//node') | Where-Object { $_.$attr -eq $value } | Select-Object -First 1
    if (-not $node) { return $null }
    $m = [regex]::Matches($node.bounds, '\d+')
    @([int](([int]$m[0].Value + [int]$m[2].Value) / 2), [int](([int]$m[1].Value + [int]$m[3].Value) / 2))
}

function Get-LocationLabels {
    & $adb shell uiautomator dump /sdcard/ui.xml | Out-Null
    $text = ((& $adb shell cat /sdcard/ui.xml) -join '')
    [regex]::Matches($text, '(?:text|content-desc)="([^"]*(?:vị trí|Vị trí|location|Location)[^"]*)"') |
        ForEach-Object { $_.Groups[1].Value } | Where-Object { $_ } | Select-Object -Unique
}

# Ghim capture=MỚI để chỉ cờ vị trí thay đổi giữa hai lượt đo.
function Set-LocationFlag([string]$Mode) {
    $flag = if ($Mode -eq 'new') { 'true' } else { 'false' }
    & $adb shell am start -W -n "$pkg/.perf.PerfControlActivity" --ez capture true --ez location $flag | Out-Null
}

function Restore-LocationFlag {
    & $adb shell am start -W -n "$pkg/.perf.PerfControlActivity" --ez capture true --ez location true | Out-Null
}

$fineLocation = 'android.permission.ACCESS_FINE_LOCATION'
$coarseLocation = 'android.permission.ACCESS_COARSE_LOCATION'

function Test-PermissionGranted([string]$Permission) {
    $dump = (& $adb shell dumpsys package $pkg) -join "`n"
    $dump -match ([regex]::Escape($Permission) + ': granted=true')
}

# Ghi lại trạng thái máy (dịch vụ vị trí, quyền FINE/COARSE) để Restore-DeviceState trả đúng như cũ.
function Save-DeviceState {
    $script:deviceState = @{
        LocationEnabled = ((& $adb shell cmd location is-location-enabled) -join '') -match 'true'
        Fine = Test-PermissionGranted $fineLocation
        Coarse = Test-PermissionGranted $coarseLocation
    }
    "trạng thái ban đầu: vị trí bật=$($script:deviceState.LocationEnabled) FINE=$($script:deviceState.Fine) COARSE=$($script:deviceState.Coarse)" | Write-Host
}

function Set-AppPermission([string]$Permission, [bool]$Granted) {
    if ((Test-PermissionGranted $Permission) -eq $Granted) { return }
    $verb = if ($Granted) { 'grant' } else { 'revoke' }
    & $adb shell pm $verb $pkg $Permission
}

function Restore-DeviceState {
    if ($null -eq $script:deviceState) { return }
    $enabled = if ($script:deviceState.LocationEnabled) { 'true' } else { 'false' }
    & $adb shell cmd location set-location-enabled $enabled
    Set-AppPermission $coarseLocation $script:deviceState.Coarse
    Set-AppPermission $fineLocation $script:deviceState.Fine
}

$chipOn = @('Vị trí bật', 'Location on')
$chipOff = @('Vị trí tắt', 'Location off')

function Find-AnyText([string[]]$Texts) {
    foreach ($t in $Texts) { $n = Find-Node 'text' $t; if ($n) { return $n } }
    $null
}

# Lựa chọn "tự gắn vị trí" (CaptureLocationPreference) phải BẬT, nếu không mọi ảnh ra "không có".
# Bật qua chip trên màn chụp (cần quyền vị trí đã cấp); Restore-AutoLocation trả lại nếu đã đổi.
function Ensure-AutoLocation {
    Open-Capture
    Start-Sleep -Seconds 3
    $off = Find-AnyText $chipOff
    if ($off) {
        & $adb shell input tap $off[0] $off[1]
        Start-Sleep -Seconds 2
        if (-not (Find-AnyText $chipOn)) { throw 'không bật được "Vị trí bật" trên màn chụp (thiếu quyền vị trí?)' }
        $script:autoLocationChanged = $true
    } elseif (-not (Find-AnyText $chipOn)) {
        'không thấy chip vị trí trên màn chụp, giả định đang bật' | Write-Host
    }
    Close-CaptureDiscard
}

function Restore-AutoLocation {
    if (-not $script:autoLocationChanged) { return }
    try {
        Open-Capture
        Start-Sleep -Seconds 3
        $on = Find-AnyText $chipOn
        if ($on) { & $adb shell input tap $on[0] $on[1]; Start-Sleep -Seconds 1 }
        Close-CaptureDiscard
    } catch { "không trả lại được chip vị trí: $_" | Write-Host }
}

# force-stop xóa lastAccurateLocation (@Singleton trong tiến trình) trước mỗi lượt.
function Open-Capture {
    & $adb shell am force-stop $pkg
    & $adb shell input keyevent KEYCODE_WAKEUP
    & $adb shell am start -n "$pkg/.MainActivity" | Out-Null
    Start-Sleep -Seconds 3
    $add = Find-Node 'content-desc' 'Ghi lại'
    if (-not $add) { throw 'không thấy nút Ghi lại (máy đang khóa màn hình?)' }
    & $adb logcat -c
    & $adb shell input tap $add[0] $add[1]
}

function Invoke-Shutter { & $adb shell input tap $shutterX $shutterY }

function Close-CaptureDiscard {
    & $adb shell input keyevent KEYCODE_BACK
    Start-Sleep -Milliseconds 800
    $discard = Find-Node 'text' 'Bỏ'
    if ($discard) { & $adb shell input tap $discard[0] $discard[1]; Start-Sleep -Seconds 1 }
    & $adb shell am force-stop $pkg
}

function Enable-MockLocation {
    if ($null -eq $script:mockBefore) {
        $script:mockBefore = (& $adb shell appops get com.android.shell android:mock_location) -join ' '
    }
    & $adb shell appops set com.android.shell android:mock_location allow
}

function Restore-MockLocation {
    if ($null -ne $script:mockBefore -and $script:mockBefore -notmatch 'allow') {
        & $adb shell appops set com.android.shell android:mock_location default | Out-Null
    }
}

function Add-TestProviders([string[]]$Providers) {
    $added = @()
    foreach ($p in $Providers) {
        & $adb shell cmd location providers add-test-provider $p 2>&1 | Out-Null
        if ($LASTEXITCODE -eq 0) {
            & $adb shell cmd location providers set-test-provider-enabled $p true | Out-Null
            $added += $p
        } else { "không thêm được test provider '$p' (bỏ qua)" | Write-Host }
    }
    $added
}

function Remove-TestProviders([string[]]$Providers) {
    foreach ($p in $Providers) { & $adb shell cmd location providers remove-test-provider $p 2>&1 | Out-Null }
}

function Set-TestLocation([string[]]$Providers, [double]$Lat, [double]$Lng, [double]$Accuracy) {
    $loc = [string]::Format([Globalization.CultureInfo]::InvariantCulture, '{0},{1}', $Lat, $Lng)
    foreach ($p in $Providers) {
        & $adb shell cmd location providers set-test-provider-location $p --location $loc --accuracy $Accuracy | Out-Null
    }
}

# Đẩy fix mới liên tục (mỗi giây) ở nền để listener nào đăng ký sau cũng nhận được.
function Start-LocationPusher([string[]]$Providers, [double]$Lat, [double]$Lng, [double]$Accuracy) {
    Start-Job -ArgumentList $adb, $Providers, $Lat, $Lng, $Accuracy -ScriptBlock {
        param($adb, $providers, $lat, $lng, $accuracy)
        $loc = [string]::Format([Globalization.CultureInfo]::InvariantCulture, '{0},{1}', $lat, $lng)
        while ($true) {
            foreach ($p in $providers) { & $adb shell cmd location providers set-test-provider-location $p --location $loc --accuracy $accuracy | Out-Null }
            Start-Sleep -Milliseconds 1000
        }
    }
}

function Stop-LocationPusher($job) {
    if ($job) { Stop-Job $job -ErrorAction SilentlyContinue; Remove-Job $job -Force -ErrorAction SilentlyContinue }
}

function Get-DistanceMeters([double]$lat1, [double]$lng1, [double]$lat2, [double]$lng2) {
    $r = 6371000.0
    $p1 = $lat1 * [Math]::PI / 180; $p2 = $lat2 * [Math]::PI / 180
    $dp = ($lat2 - $lat1) * [Math]::PI / 180; $dl = ($lng2 - $lng1) * [Math]::PI / 180
    $h = [Math]::Sin($dp / 2) * [Math]::Sin($dp / 2) + [Math]::Cos($p1) * [Math]::Cos($p2) * [Math]::Sin($dl / 2) * [Math]::Sin($dl / 2)
    $r * 2 * [Math]::Atan2([Math]::Sqrt($h), [Math]::Sqrt(1 - $h))
}

# Dòng PerfLocation: "<sự kiện> mode=.. imageId=.. lat=.. lng=.. accuracy=.. ageMs=.. source=.."
function Get-FinalPhotoLocations($lines) {
    $order = New-Object System.Collections.ArrayList
    $final = @{}
    foreach ($line in $lines) {
        $m = [regex]::Match($line, 'PerfLocation[^:]*:\s*(\S+(?: bù)?) mode=(\S+) imageId=(\S+) lat=([-\d.]+) lng=([-\d.]+) accuracy=(\S+) ageMs=(\S+) source=(\S+)')
        if (-not $m.Success) { continue }
        $id = $m.Groups[3].Value
        if (-not $final.ContainsKey($id)) { [void]$order.Add($id) }
        $final[$id] = [pscustomobject]@{
            ImageId = $id; Event = $m.Groups[1].Value; Mode = $m.Groups[2].Value
            Lat = [double]::Parse($m.Groups[4].Value, [Globalization.CultureInfo]::InvariantCulture)
            Lng = [double]::Parse($m.Groups[5].Value, [Globalization.CultureInfo]::InvariantCulture)
            Accuracy = $m.Groups[6].Value; AgeMs = $m.Groups[7].Value; Source = $m.Groups[8].Value
        }
    }
    foreach ($id in $order) { $final[$id] }
}
