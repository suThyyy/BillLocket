# Đo độ trễ bấm "Lưu" giao dịch trên máy thật (bản benchmark), chế độ CŨ và MỚI.
# LƯU Ý QUAN TRỌNG: trước khi đo, hãy đặt sẵn 3-4 widget BillLocket lên màn hình chính
# (Giao dịch mới nhất, Hôm nay, Tuần này). Nếu có 0 widget, updateAll gần như bằng 0 ms.
#
# Luồng mỗi lượt: Home -> nút "Ghi lại" -> "Bỏ qua ảnh" -> Editor -> nhập số tiền -> bấm Lưu ->
# trích logcat "bấm Lưu→chi tiết" và "làm mới widget" -> xóa vĩnh viễn giao dịch vừa tạo
# (màn Chi tiết -> Xóa -> Xác nhận -> chờ snackbar Undo hết hạn để hard-delete và tự về Home)
# để đảm bảo CŨ và MỚI luôn đo trên cùng một tập dữ liệu và trạng thái ngân sách.
# Nếu màn hình bị khóa, đặt biến môi trường $env:PHONE_PIN trước khi chạy (không ghi PIN ra log).
# Nếu máy không phải RMX3370 (1080x2400) và uiautomator không tìm thấy nút, chỉnh tọa độ dự phòng.
#
# Ví dụ:
#   .\tools\perf-save.ps1 -Mode old -Rounds 7
#   .\tools\perf-save.ps1 -Mode new -Rounds 7
param(
    [ValidateSet('old', 'new')][string]$Mode = 'new',
    [int]$Rounds = 7,
    [string]$Amount = '50000',
    [int]$SettleSeconds = 4,
    [string]$OutRoot = 'real-rmx3370',
    [switch]$KeepDummy,
    [int]$RecordX = 540,
    [int]$RecordY = 2240,
    [int]$SkipX = 540,
    [int]$SkipY = 2230,
    [int]$AmountX = 540,
    [int]$AmountY = 700,
    [int]$SaveX = 940,
    [int]$SaveY = 2180,
    [int]$DeleteX = 1005,
    [int]$DeleteY = 165
)

$ErrorActionPreference = 'Continue'
$root = Split-Path -Parent $PSScriptRoot
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
$pkg = 'com.billlocket.app'
$outDir = Join-Path $root "docs\assets\perf\$OutRoot"
New-Item -ItemType Directory -Path $outDir -Force | Out-Null
$out = Join-Path $outDir "save-$Mode.csv"
$raw = Join-Path $outDir "save-$Mode.log"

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

function Dump-UiXml {
    & $adb shell uiautomator dump /sdcard/ui.xml | Out-Null
    $rawXml = (& $adb shell cat /sdcard/ui.xml) -join ''
    if (-not $rawXml) { return $null }
    try { return [xml]$rawXml } catch { return $null }
}

function Find-NodeAny([string]$attr, [string[]]$values) {
    $xml = Dump-UiXml
    if (-not $xml) { return $null }
    foreach ($value in $values) {
        $node = $xml.SelectNodes('//node') | Where-Object { $_.$attr -eq $value } | Select-Object -First 1
        if ($node) {
            $m = [regex]::Matches($node.bounds, '\d+')
            if ($m.Count -ge 4) {
                return @([int](([int]$m[0].Value + [int]$m[2].Value) / 2), [int](([int]$m[1].Value + [int]$m[3].Value) / 2))
            }
        }
    }
    return $null
}

function Tap-OrFallback($point, [int]$fx, [int]$fy, [string]$label) {
    if ($point) {
        & $adb shell input tap $point[0] $point[1] | Out-Null
    } else {
        Write-Host "  [cảnh báo] không tìm thấy '$label' qua uiautomator, dùng tọa độ dự phòng ($fx, $fy)"
        & $adb shell input tap $fx $fy | Out-Null
    }
}

function Remove-CurrentTransactionFromDetail {
    $delBtn = Find-NodeAny 'content-desc' @('Xóa giao dịch?', 'Delete transaction?')
    Tap-OrFallback $delBtn $DeleteX $DeleteY 'Xóa giao dịch?'
    Start-Sleep -Milliseconds 700

    $confirm = Find-NodeAny 'text' @('Xóa', 'Delete')
    if (-not $confirm) {
        Write-Host "  [cảnh báo] không thấy nút xác nhận Xóa, quay lại Home bằng Back"
        & $adb shell input keyevent KEYCODE_BACK | Out-Null
        Start-Sleep -Milliseconds 1200
        return $false
    }
    & $adb shell input tap $confirm[0] $confirm[1] | Out-Null

    # Chờ snackbar Undo (~4 s) tự hết để TransactionDetailViewModel chạy finalizeDeletion (hard-delete) và tự về Home.
    $deadline = (Get-Date).AddSeconds(9)
    $backOnHome = $false
    while ((Get-Date) -lt $deadline) {
        Start-Sleep -Milliseconds 900
        if (Find-NodeAny 'content-desc' @('Ghi lại', 'Record')) {
            $backOnHome = $true
            break
        }
    }
    if (-not $backOnHome) {
        Write-Host "  [cảnh báo] chưa thấy màn Home sau khi xóa, nhấn Back"
        & $adb shell input keyevent KEYCODE_BACK | Out-Null
        Start-Sleep -Milliseconds 1000
    }
    # Cho đợt làm mới widget nền từ thao tác xóa lắng xong trước lượt kế tiếp.
    Start-Sleep -Milliseconds 800
    return $backOnHome
}

function Get-Percentile([double[]]$values, [double]$p) {
    if (-not $values -or $values.Count -eq 0) { return '' }
    $sorted = $values | Sort-Object
    $idx = [int][math]::Ceiling($p * $sorted.Count) - 1
    $idx = [math]::Max(0, [math]::Min($sorted.Count - 1, $idx))
    return [math]::Round($sorted[$idx], 1)
}

$priorXml = Read-PerfFlagsXml
$origSave = Get-PrefBool $priorXml 'save_optimized' 'true'
$flag = if ($Mode -eq 'new') { 'true' } else { 'false' }

try {
    Unlock-DeviceIfNeeded
    & $adb shell am start -W -n "$pkg/.perf.PerfControlActivity" --ez save $flag | Out-Null
    Start-Sleep -Milliseconds 800

    'mode,round,save_ms,images,widget_ms,widgets,cleaned' | Set-Content -Encoding utf8 $out
    '' | Set-Content -Encoding utf8 $raw

    & $adb shell am force-stop $pkg | Out-Null
    & $adb shell am start -W -n "$pkg/.MainActivity" | Out-Null
    Start-Sleep -Seconds 3

    for ($r = 1; $r -le $Rounds; $r++) {
        Unlock-DeviceIfNeeded

        # 1. Từ Home mở màn Chụp ("Ghi lại")
        $record = Find-NodeAny 'content-desc' @('Ghi lại', 'Record')
        Tap-OrFallback $record $RecordX $RecordY 'Ghi lại'
        Start-Sleep -Milliseconds 1500

        # 2. Bấm "Bỏ qua ảnh" để sang TransactionEditorScreen
        $skip = Find-NodeAny 'text' @('Bỏ qua ảnh', 'Skip photos')
        Tap-OrFallback $skip $SkipX $SkipY 'Bỏ qua ảnh'
        Start-Sleep -Milliseconds 1200

        # 3. Nhập số tiền (Editor tự focus ô số tiền; chạm dự phòng nếu cần)
        $zeroNode = Find-NodeAny 'text' @('0')
        if ($zeroNode) {
            & $adb shell input tap $zeroNode[0] $zeroNode[1] | Out-Null
            Start-Sleep -Milliseconds 300
        } else {
            & $adb shell input tap $AmountX $AmountY | Out-Null
            Start-Sleep -Milliseconds 300
        }
        & $adb shell input text $Amount | Out-Null
        Start-Sleep -Milliseconds 400

        # 4. Tìm nút Lưu giao dịch trước khi xóa logcat để tránh nhiễu uiautomator vào phép đo
        $saveBtn = Find-NodeAny 'content-desc' @('Lưu giao dịch', 'Save transaction')
        & $adb logcat -c
        Tap-OrFallback $saveBtn $SaveX $SaveY 'Lưu giao dịch'

        # 5. Chờ cả "bấm Lưu→chi tiết" và "làm mới widget" (kể cả sau debounce 300 ms ở MỚI)
        $saveMs = ''
        $images = ''
        $widgetMs = ''
        $widgets = ''
        $deadline = (Get-Date).AddSeconds([math]::Max(2, $SettleSeconds))
        do {
            Start-Sleep -Milliseconds 500
            $log = & $adb logcat -d -s PerfStats:I
            $saveMatch = $log | Select-String 'bấm Lưu→chi tiết mode=\S+ ms=(\d+) rows=(\d+)' | Select-Object -Last 1
            $widgetMatch = $log | Select-String 'làm mới widget mode=\S+ ms=(\d+) rows=(\d+)' | Select-Object -Last 1
            if ($saveMatch) {
                $saveMs = $saveMatch.Matches.Groups[1].Value
                $images = $saveMatch.Matches.Groups[2].Value
            }
            if ($widgetMatch) {
                $widgetMs = $widgetMatch.Matches.Groups[1].Value
                $widgets = $widgetMatch.Matches.Groups[2].Value
            }
        } while (((-not $saveMs) -or (-not $widgetMs)) -and ((Get-Date) -lt $deadline))

        # 6. Xóa vĩnh viễn giao dịch vừa tạo (hoặc quay lại Home nếu -KeepDummy)
        $cleaned = $false
        if ($KeepDummy) {
            & $adb shell input keyevent KEYCODE_BACK | Out-Null
            Start-Sleep -Milliseconds 1200
        } else {
            $cleaned = Remove-CurrentTransactionFromDetail
        }

        "## round $r" | Add-Content -Encoding utf8 $raw
        $log | Add-Content -Encoding utf8 $raw
        "$Mode,$r,$saveMs,$images,$widgetMs,$widgets,$cleaned" | Add-Content -Encoding utf8 $out
        Write-Host ("$Mode round $r  save=${saveMs}ms (ảnh=$images)  widget=${widgetMs}ms (widgets=$widgets)  cleaned=$cleaned")
    }

    $rows = Import-Csv $out
    $saveVals = @($rows | Where-Object { $_.save_ms -ne '' } | ForEach-Object { [double]$_.save_ms })
    $widgetVals = @($rows | Where-Object { $_.widget_ms -ne '' } | ForEach-Object { [double]$_.widget_ms })
    $widgetCounts = @($rows | Where-Object { $_.widgets -ne '' } | ForEach-Object { [int]$_.widgets })

    if ($saveVals.Count -gt 0) {
        $minS = ($saveVals | Measure-Object -Minimum).Minimum
        $maxS = ($saveVals | Measure-Object -Maximum).Maximum
        Write-Host ("Tổng kết $Mode — bấm Lưu→chi tiết: median=$(Get-Percentile $saveVals 0.5) ms  P90=$(Get-Percentile $saveVals 0.9) ms  min=$minS  max=$maxS  (n=$($saveVals.Count))")
    }
    if ($widgetVals.Count -gt 0) {
        $minW = ($widgetVals | Measure-Object -Minimum).Minimum
        $maxW = ($widgetVals | Measure-Object -Maximum).Maximum
        Write-Host ("Tổng kết $Mode — làm mới widget:   median=$(Get-Percentile $widgetVals 0.5) ms  P90=$(Get-Percentile $widgetVals 0.9) ms  min=$minW  max=$maxW  (n=$($widgetVals.Count))")
    }
    if ($widgetCounts.Count -gt 0 -and (($widgetCounts | Measure-Object -Maximum).Maximum -eq 0)) {
        Write-Host "CẢNH BÁO: phát hiện 0 widget trên màn hình chính! Hãy gắn 3-4 widget BillLocket rồi đo lại." -ForegroundColor Yellow
    }
    Write-Host "CSV: $out"
    Write-Host "LOG: $raw"
} finally {
    & $adb shell rm -f /sdcard/ui.xml | Out-Null
    & $adb shell am force-stop $pkg | Out-Null
    & $adb shell am start -W -n "$pkg/.perf.PerfControlActivity" --ez save $origSave | Out-Null
    & $adb shell input keyevent KEYCODE_HOME | Out-Null
}
