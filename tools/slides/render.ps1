# Xuất từng slide ra PNG để kiểm tra bằng mắt (cần PowerPoint trên Windows).
# Dùng: powershell -File tools/slides/render.ps1 [-OutDir <thư mục>]
param(
    [string]$Pptx = (Join-Path $PSScriptRoot '..\..\docs\02-thuyet-trinh\BillLocket-TUPMDD.pptx'),
    [string]$OutDir = (Join-Path $env:TEMP 'billlocket-slides-render')
)
$Pptx = (Resolve-Path $Pptx).Path
New-Item -ItemType Directory -Force $OutDir | Out-Null
Get-ChildItem $OutDir -Filter *.png | Remove-Item -Force
$app = New-Object -ComObject PowerPoint.Application
try {
    $pres = $app.Presentations.Open($Pptx, $true, $false, $false)
    foreach ($slide in $pres.Slides) {
        $slide.Export((Join-Path $OutDir ('slide{0:D2}.png' -f $slide.SlideIndex)), 'PNG', 1920, 1080)
    }
    $pres.Close()
} finally {
    $app.Quit()
}
Write-Output "Đã xuất vào $OutDir"
