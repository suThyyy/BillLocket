# Bảng B (đóng góp lũy tiến, D2 = 10.000 giao dịch). Mỗi bước chỉ khác bước trước đúng một kỹ thuật.
# R4 (+Baseline Profile) cần sinh profile trước: .\gradlew.bat :app:generateBaselineProfile, rồi chạy riêng:
#   .\tools\perf-run-macro.ps1 -OutName tableB-R4-baselineprofile -Compilation baseline
param([int]$Count = 10000, [int]$Iterations = 5)
$run = Join-Path $PSScriptRoot 'perf-run-macro.ps1'
$old = @{ Optimized = 'false'; Fts = 'false'; Aggregation = 'false'; Paging = 'false' }

& $run -OutName tableB-R0-baseline -Count $Count -Iterations $Iterations -NoMinify -Deferred false @old
& $run -OutName tableB-R1-nhom123 -Count $Count -Iterations $Iterations -NoMinify -Deferred false
& $run -OutName tableB-R2-r8 -Count $Count -Iterations $Iterations -Deferred false
& $run -OutName tableB-R3-lazyinit -Count $Count -Iterations $Iterations -Deferred true
