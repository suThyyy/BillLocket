# Hướng dẫn & dữ liệu đo hiệu năng (`docs/04-do-luong/`)

Thư mục này tập hợp tài liệu hướng dẫn đo và kế hoạch đo lường; dữ liệu thô được lưu cố định tại [`docs/assets/perf/`](../assets/perf/) để khớp với các script tự động trong [`tools/`](../../tools/).

## Tài liệu trong thư mục

| Tệp | Nội dung |
| --- | --- |
| [HUONG-DAN-DO.md](HUONG-DAN-DO.md) | Quy trình từng bước tái lập bộ đo `S1`–`S9` trên thiết bị Android thật (`PerfFlags`, `PerfSeedActivity`, Macrobenchmark, S8, `dumpsys`, trích xuất JSON); §11: script đợt 2 và file kết quả |
| [21-PERFORMANCE-MEASUREMENT-PLAN.md](21-PERFORMANCE-MEASUREMENT-PLAN.md) | Kế hoạch đo gốc (lịch sử), giữ vì mã nguồn trỏ tới các mã `H1`–`H8`, `S1`–`S9`, `D1`–`D3`, `O1`–`O6` định nghĩa ở đây; quy trình hiện hành xem `HUONG-DAN-DO.md` |

## Dữ liệu đo tại `docs/assets/perf/`

| Thư mục dữ liệu | Thiết bị / Môi trường | Nội dung chính |
| --- | --- | --- |
| [`../assets/perf/real-rmx3370/`](../assets/perf/real-rmx3370/README.txt) | **realme RMX3370** (Snapdragon 870, 8 GB, Android 13, ColorOS CN) | Số đo **máy thật** chính thức: S8 theo `N` (`s8-repository-timing.csv`, `s8/`), khởi động lạnh (`startup-*.csv`), trải nghiệm chụp ảnh (`capture-normalize.csv`, `capture-ux-*.csv`), vị trí đến muộn (`capture-late-location-*.log`); xem chi tiết trong [`real-rmx3370/README.txt`](../assets/perf/real-rmx3370/README.txt) |
| [`../assets/perf/rmx3370-dot2/`](../assets/perf/rmx3370-dot2/KET-QUA.md) | **realme RMX3370**, đợt tối ưu 2 | `KET-QUA.md` (bảng và ghi chú), CSV và log của sáu case chụp, bấm Lưu, khởi động |
| [`../assets/perf/final-emulator-api34/`](../assets/perf/final-emulator-api34/) | Emulator `Pixel_8_Pro` API 34 x86_64 | Minh chứng `EXPLAIN QUERY PLAN`, số lần phát lại Flow + N7, timing Paging 3 (`search-paging-timing.txt`), và Bảng B lũy tiến `tableB-R0` → `tableB-R4` |
| [`../assets/perf/baseline-emulator-api37/`](../assets/perf/baseline-emulator-api37/) | Emulator API 37 | Baseline Macrobenchmark (`D1`–`D3`), S8 baseline và ảnh chụp trước tối ưu |
| `../assets/perf/o1-emulator-api37/`, `o3-emulator-api37/`, `o4-emulator-api37/` | Emulator API 37 | Số đo S8 trung gian qua từng đợt tối ưu `O1`, `O3` (FTS4), `O4` |

Số đợt 2 (01/12/2026) ở [`../assets/perf/rmx3370-dot2/KET-QUA.md`](../assets/perf/rmx3370-dot2/KET-QUA.md); đo lại thì lưu thư mục mới.

## Script đo liên quan (`tools/`)

- `tools/perf-s8-device.sh` — chạy `RepositoryQueryTimingTest` theo từng mức `N` trên máy thật.
- `tools/perf-startup-amstart.ps1` — đo khởi động lạnh TTID/TTFD bằng `am start -W` và log `Fully drawn`.
- `tools/perf-capture-ux.ps1` — đo chụp liên tiếp ở hai chế độ CŨ/MỚI (`-Taps` hoặc `-TargetPhotos 10`).
- `tools/perf-camera-open.ps1` — đo mở màn chụp tới khung ngắm, kèm số lần bind.
- `tools/perf-location-indoor.ps1`, `perf-location-move.ps1`, `perf-location-coarse.ps1` — GPS yếu, đổi chỗ, vị trí gần đúng (vị trí giả); dùng chung `perf-location-common.ps1`.
- `tools/perf-capture-late-location.ps1` — đo tình huống tắt/bật lại vị trí khi chụp (`-DelaySeconds`).
- `tools/perf-save-adb.sh` — đo bấm Lưu khi có widget (Git Bash). `tools/perf-save.ps1` còn chập chờn.
- `tools/perf-run-macro.ps1`, `tools/perf-run-table-b.ps1`, `tools/perf-run-real-short.ps1` — chạy Macrobenchmark (trên emulator hoặc máy không chặn tiến trình nền).
