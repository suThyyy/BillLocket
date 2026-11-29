# Gói đo rút gọn trên máy thật (29/11/2026): 3 bước ở D2b = 20.000 giao dịch, mỗi phép 10 lần lặp.
#   A0 Trước      : không R8, tắt mọi PerfFlags, khởi tạo đồng bộ, không Baseline Profile
#   A1 + dữ liệu  : không R8, bật tối ưu dữ liệu (Paging/keyset, FTS4, tổng hợp SQL), khởi tạo đồng bộ
#   A2 Đầy đủ     : R8 + khởi tạo trì hoãn + Baseline Profile (profile đã commit trong app/src/main/generated)
param([int]$Count = 20000, [int]$Iterations = 10, [string]$OutRoot = 'real-rmx3370')
$run = Join-Path $PSScriptRoot 'perf-run-macro.ps1'
$old = @{ Optimized = 'false'; Fts = 'false'; Aggregation = 'false'; Paging = 'false' }

& $run -OutName short-A0-truoc -Count $Count -Iterations $Iterations -NoMinify -Deferred false -OutRoot $OutRoot -KeepPackage @old
& $run -OutName short-A1-dulieu -Count $Count -Iterations $Iterations -NoMinify -Deferred false -OutRoot $OutRoot -KeepPackage
& $run -OutName short-A2-daydu -Count $Count -Iterations $Iterations -Deferred true -Compilation baseline -OutRoot $OutRoot -KeepPackage
