# Nhật ký worker W4 (`report`)

- **Worker:** `report` (Antigravity)
- **Nhánh / Worktree:** `suThyyy/perf-report` (`C:\Users\DELL\orca\workspaces\BillLocket\perf-report`)
- **Phạm vi file được sửa:** `docs/report/BAO-CAO.md`, `docs/report/HUONG-DAN-DO.md`, `docs/report/README.md`, `docs/report/logs/report.md`. Không sửa mã nguồn, không sửa `LOG.md` hoặc `00-PLAN-REVIEW.md`.

---

## 1. Các bước đã thực hiện

1. **Khảo sát trạng thái worktree và đồng bộ nhánh gốc:**
   - Kiểm tra `git status`, `git log`, `git worktree list`: phát hiện worktree `perf-report` được khởi tạo từ `92c56d9` (nhánh `main`, trước khi có hạ tầng perf) và `gradlew.bat` bị đánh dấu modified do khác biệt CRLF/LF (`.gitattributes`).
   - Đọc `docs/report/LOG.md` tại commit `59515ec` xác nhận chỉ dẫn của lead cho cả 4 worker fast-forward lên `59515ec`.
   - Kiểm tra `git merge-base --is-ancestor HEAD 59515ec` (exit code `0`) rồi đưa worktree về `59515ec` bằng `git reset --hard 59515ec` (fast-forward sạch, không viết lại lịch sử).
2. **Đọc tài liệu tham chiếu và mã nguồn thực tế:**
   - Đọc toàn bộ 33 trang báo cáo mẫu Nhóm 2 (`D:\Downloads\Nhóm 2-TUPMDD.pdf`) để nắm chuẩn bố cục, văn phong học thuật, cách đánh số công thức/đoạn mã/bảng biểu và các điểm cần cải thiện so với Nhóm 2 (tách đóng góp từng kỹ thuật, đo lặp báo trung vị/P90, trục quy mô D1–D3, khớp hoàn toàn danh mục hình/bảng).
   - Đọc các tài liệu dự án: `docs/21-PERFORMANCE-MEASUREMENT-PLAN.md`, `docs/report/00-PLAN-REVIEW.md`, `docs/report/LOG.md`, `docs/03-ARCHITECTURE.md`, `docs/04-DATABASE.md`, `README.md`, `gradle/libs.versions.toml`, `app/build.gradle.kts`, `app/src/benchmark/AndroidManifest.xml`.
   - Đọc mã nguồn liên quan: `TransactionPageQuery.kt`, `TransactionRepositoryImpl.kt`, `SearchText.kt`, `BillLocketDatabase.kt`, `Entities.kt`, `Daos.kt`, `FinancialRepositories.kt`, `PerfFlags.kt`, `PerfTrace.kt`, `PerfControlActivity.kt`, `PerfSeedActivity.kt`, `PerfDatasetGenerator.kt`, `MainApplication.kt`, `AndroidPortableBackup.kt`, `HomeScreen.kt`, `HomeExperience.kt`, `HomeViewModel.kt`, `TransactionSearchViewModel.kt`, `WidgetCommon.kt`, `AndroidMediaStore.kt`, `MediaPolicy.kt`, `TimeAndPaging.kt`, `RepositoryQueryTimingTest.kt`, `PageParityTest.kt`, `CalendarFlowTest.kt`, và toàn bộ module `macrobenchmark/`.
   - Đọc và kiểm tra trực tiếp tất cả tệp số liệu và ảnh minh họa trong `docs/assets/perf/**`.
3. **Biên soạn tài liệu đầu ra:**
   - Viết `docs/report/BAO-CAO.md`: đầy đủ Trang bìa, Mục lục, Danh mục hình ảnh (4 hình có thật), Danh mục bảng biểu (14 bảng khớp 100% với văn bản), Danh mục từ viết tắt, Lời mở đầu, Chương 1–5 (Chương 2 có 12 công thức đánh số `(2.1)`–`(2.12)`; Chương 3 trích 6 đoạn mã thật từ repo, có mục riêng 3.6 "Điều chỉnh so với kế hoạch ban đầu" cho N1–N7 và Bảng tóm tắt 3.3; Chương 4 điền đầy đủ số liệu emulator đã có và để `[cần đo]` cho phần máy thật; Chương 5 + 15 tài liệu tham khảo chính thức có URL).
   - Viết `docs/report/HUONG-DAN-DO.md`: quy trình 9 bước giúp nhóm tái lập toàn bộ phép đo S1–S9 trên máy thật, kèm lệnh `PerfControlActivity`, `dumpsys meminfo`/`gfxinfo` và script PowerShell trích nhanh JSON Macrobenchmark.
   - Viết `docs/report/README.md`: mục lục thư mục `docs/report/`, bảng phân công và checklist review trước khi xuất bản.
   - Viết file log này (`docs/report/logs/report.md`).

---

## 2. Lệnh đã chạy và kết quả

| Lệnh | Mục đích | Kết quả |
| --- | --- | --- |
| `git status; git branch --show-current; git worktree list; git log -n 10 --oneline --all --decorate` | Kiểm tra nhánh, worktree và lịch sử commit | Pass — phát hiện worktree đang ở `92c56d9`, nhánh lead ở `59515ec` |
| `git merge-base --is-ancestor HEAD 59515ec` | Xác nhận `92c56d9` là tổ tiên trực tiếp của `59515ec` | Pass (`is-ancestor=0`) |
| `git merge --ff-only 59515ec` | Fast-forward trực tiếp | Thất bại do `gradlew.bat` bị `.gitattributes` đổi CRLF trong working tree |
| `git reset --hard 59515ec` | Fast-forward worktree sạch về `59515ec` | Pass — `HEAD is now at 59515ec` |
| Script PowerShell `ConvertFrom-Json` trên `docs/assets/perf/baseline-emulator-api37/*.json` | Trích xuất chính xác toàn bộ `min/med/max` và `P50/P90/P95/P99` từ 5 tệp JSON | Pass — xuất đủ số liệu cho D1, D2, D3 |
| Kiểm tra đường dẫn ảnh, đối chiếu danh mục hình/bảng/công thức, `git diff --check`, `git status` | Xác minh 4 ảnh tồn tại, khớp 100% danh mục hình/bảng/đoạn mã và không có lỗi định dạng git | Pass — 4/4 ảnh tồn tại (`exists=True`), đúng 4 file trong phạm vi cho phép, `git diff --check` không báo lỗi |

*(Worker chỉ sửa file tài liệu Markdown, không thay đổi mã Kotlin/Gradle nên không cần chạy Gradle build hay test JVM; không chạm thiết bị/emulator theo quy định).*

---

## 3. Nguồn từng số liệu đã điền vào `BAO-CAO.md`

| Vị trí trong `BAO-CAO.md` | Nội dung số liệu | Tệp nguồn chính xác |
| --- | --- | --- |
| Mục 1.1, Bảng 1.1 | Phiên bản Kotlin, Compose BOM, Room, Hilt, Coil, Maps, ML Kit, Glance, Macrobenchmark | `gradle/libs.versions.toml`, `app/build.gradle.kts`, `README.md` |
| Mục 1.1 (hiện trạng tốt) | Giới hạn ảnh `2560/2048 px`, `4 MB`, cache Coil 25% / 512 MB, debounce 250 ms | `MediaPolicy.kt`, `AndroidMediaStore.kt`, `MainApplication.kt`, `TransactionSearchViewModel.kt`, `WidgetCommon.kt` |
| Hình 1.1, 1.2, 3.1, 3.2 | 4 ảnh chụp giao diện thực tế (đã kiểm tra nội dung pixel) | `docs/assets/perf/baseline-emulator-api37/n50000-home-2s.png`, `n50000-search-loading-7s.png`; `docs/assets/perf/o1-emulator-api37/perf-control-screen.png`, `n50000-search-new.png` |
| Bảng 4.1 | Cấu hình emulator (`emu64xa16k`, 4 vCPU, RAM `4.104.695.808 byte` = 3.915 MB, SDK 37, `CE2A.260420.019`) | Khối `context` trong `docs/assets/perf/baseline-emulator-api37/macro-*.json` |
| Bảng 4.2 | Số ảnh sinh ra thực tế: D1 = 618, D2 = 6.151, D3 = 29.867; 40 cụm từ mẫu, 12 ảnh mẫu `1080×1440` | `PerfDatasetGenerator.kt` và dòng `seeded PerfSeedResult(...)` trong `docs/assets/perf/o4-emulator-api37/s8-repository-timing.txt` |
| Bảng 4.5 (và trích dẫn ở Lời mở đầu, Chương 3, Chương 5) | Toàn bộ số liệu S8 (median / P90, ms) cho `repo.page` (`[old]`/`[sql]`/`[fts]`), `observeCalendar`, `widget.candidates`, `widget.latestFallback`, `repo.widgetPhotoCandidates`, `dao.listActive`, `heap.listActive_kb` ở D1/D2/D3 | `docs/assets/perf/o4-emulator-api37/s8-repository-timing.txt` (đối chiếu nhất quán với `baseline-emulator-api37/s8-repository-timing-raw.txt`, `o1-emulator-api37/s8-repository-timing-old-vs-new.txt`, `o3-emulator-api37/s8-repository-timing-old-sql-fts.txt`) |
| Bảng 4.6 | Số liệu Macrobenchmark baseline trên Emulator API 37 (TTID, TTFD, `frameDurationCpuMs`, `perf.page`, `perf.period`, `perf.map.process`, `perf.calendar.process`, `memoryHeapSizeMaxKb`) | `docs/assets/perf/baseline-emulator-api37/macro-n1000.json`, `macro-n10000-full-suite.json`, `macro-n10000-search.json`, `macro-n50000-full-suite.json` |

---

## 4. Quyết định và khác biệt so với kế hoạch 21

1. **Dùng bố cục 4 nhóm kỹ thuật thay cho mã `O1`–`O6`:** Giải quyết triệt để sự lệch mã giữa `docs/21-PERFORMANCE-MEASUREMENT-PLAN.md` (FTS = O2) và lịch sử commit (`bad9de1` ghi FTS = O3, `o3-emulator-api37`), đồng thời cung cấp Bảng 3.1 ánh xạ tường minh để người đọc đối chiếu được với cả kế hoạch và comment trong mã nguồn.
2. **Đưa đầy đủ 7 điều chỉnh `N1`–`N7` vào mục riêng 3.6:** Bám sát `00-PLAN-REVIEW.md` mục 4 (FTS4 bỏ dấu `SearchText`, PagingSource Keyset tự viết cho Search, khởi tạo trì hoãn `AndroidPortableBackup`, ổn định Compose `@Immutable`, bổ sung `dumpsys`, `PerfFlags`, chuyển bảng ảnh đại diện tính sẵn thành thí nghiệm đánh giá).
3. **Không bịa số liệu và giải thích hiện tượng bất thường trên emulator:** Với các chỉ số chưa đo trên máy thật (Bảng 4.1 cột máy thật, Bảng 4.7 Bảng A, Bảng 4.8 Bảng B), để rõ `[cần đo]`. Ở Bảng 4.6 (baseline emulator), ghi chú minh bạch lý do `perf.pageCount = 0` trong cửa sổ đo startup và `tabs` tại D3 để tránh hiểu sai số liệu.
4. **Quy đổi dung lượng Bitmap chính xác:** Công thức (2.11) ghi rõ `1080 × 1440 × 4 = 6.220.800 byte ≈ 6,22 MB (hay 5,93 MiB)` để khớp cả chuẩn thập phân ($10^6$) lẫn nhị phân ($2^{20}$).

---

## 5. Danh sách các vị trí `TODO` và `[cần đo]` cần lead/nhóm hoàn thiện

### Trong `docs/report/BAO-CAO.md`
- **Trang bìa:** Điền `[Họ tên giảng viên hướng dẫn]` và danh sách `[Họ tên thành viên – MSSV]`.
- **Mục 3.2.2 (Paging 3 Keyset cho Search):** `<!-- TODO lead: cập nhật theo code + log worker W2 (paging) ... -->` — chèn đoạn mã thật từ `PagingSource` / `TransactionSearchViewModel` và số liệu thực tế.
- **Mục 3.3.2 (Widget H4/H5 & Map H7):** `<!-- TODO lead: cập nhật theo code + log worker W3 (flow-sql) ... -->` — chèn giải pháp và số liệu cho `observeWidgetPhoto`, `widgetPhotoCandidates`, `observeMapPhotos`.
- **Mục 3.3.3 (`EXPLAIN QUERY PLAN` & đánh giá bảng ảnh đại diện tính sẵn):** `<!-- TODO lead: cập nhật kết quả EXPLAIN QUERY PLAN ... từ worker W3 (flow-sql) -->`.
- **Mục 3.4.2 (Bộ đếm phát lại Flow S7):** `<!-- TODO lead: cập nhật theo code + log worker W3 (flow-sql) ... -->`.
- **Mục 3.4.3 (Ổn định Compose):** `<!-- TODO lead: cập nhật theo code + log worker W2 (paging) ... -->` — bổ sung trích đoạn Compose compiler report và số lần recomposition.
- **Mục 3.5.1, 3.5.2, 3.5.3 (Khởi tạo trì hoãn `AndroidPortableBackup`, R8, Baseline Profile):** `<!-- TODO lead: cập nhật theo code + log worker W1 (startup) ... -->` — chèn đoạn mã thực tế, số liệu `apkanalyzer` và TTID/TTFD.
- **Bảng 3.3 (Tổng hợp kỹ thuật):** Cập nhật cột `Trạng thái` và `File tiêu biểu` sau khi merge W1–W3.
- **Bảng 4.1 (Thiết bị thật):** Điền thông số máy thật thay cho `[cần đo]`.
- **Mục 4.2.2:** Cập nhật/chạy bổ sung Macrobenchmark sau khi merge W1–W3 (nếu muốn đối chứng thêm trên emulator).
- **Bảng 4.7 (Bảng A) và Bảng 4.8 (Bảng B):** Điền toàn bộ ô `[cần đo]` bằng số liệu máy thật (3 phiên × 10 lần lặp).
- **Mục 5.1 (Kết quả đạt được):** Cập nhật con số tổng kết cuối cùng trên thiết bị thật.

### Trong `docs/report/HUONG-DAN-DO.md`
- **Mục 2 (S9):** Cập nhật task/đường dẫn APK nếu W1 tách cấu hình R8 giữa `benchmark` và `release`.
- **Mục 4 (`PerfControlActivity`):** Bổ sung tên extra mới từ W1/W2/W3 (nếu có thêm cờ trong `PerfFlags`).
- **Mục 5 (Macrobenchmark):** Bổ sung lệnh chạy `BaselineProfileGenerator` từ W1.
- **Mục 6.2 (Kiểm thử):** Bổ sung lệnh chạy test `EXPLAIN QUERY PLAN`, bộ đếm Flow S7 (từ W3), test Paging 3 và đếm recomposition (từ W2).

---

## 6. Follow-up sau khi hợp nhất W1, W2, W3 (`1766a74`)

- **Thời điểm:** 2026-11-28 (dispatch `task_4985a1872bb6`).
- **Đồng bộ nhánh:** `git merge --ff-only 1766a74` thành công sạch (`4659c15..1766a74`, 40 files changed).

### 6.1. Nguồn đã đọc trong đợt follow-up
- Nhật ký: `docs/report/LOG.md`, `docs/report/logs/startup.md`, `docs/report/logs/paging.md`, `docs/report/logs/flow-sql.md`.
- Số liệu thực nghiệm mới (Emulator API 34): `docs/assets/perf/final-emulator-api34/explain-query-plan.txt`, `flow-emission-and-n7-timing.txt`, `search-paging-timing.txt` (tóm tắt từ `LOG.md`).
- Mã nguồn đã hợp nhất: `TransactionPagingSource.kt`, `TransactionSearchViewModel.kt`, `TransactionRepositoryImpl.kt`, `Daos.kt`, `PerfCounters.kt`, `PerfFlags.kt`, `PerfControlActivity.kt`, `HomeExperience.kt`, `MainApplication.kt`, `AndroidPortableBackup.kt`, `app/build.gradle.kts`, `app/proguard-rules.pro`, `baselineprofile/build.gradle.kts`, `BaselineProfileGenerator.kt`, `macrobenchmark/.../Perf.kt`, `FlowEmissionTest.kt`, `QueryPlanTest.kt`, `SearchPagingTimingTest.kt`, `tools/perf-run-macro.ps1`, `tools/perf-run-table-b.ps1`.

### 6.2. Các nội dung đã cập nhật
1. **`docs/report/BAO-CAO.md` (Chương 1–3, giữ nguyên Chương 4 phần số liệu trước/sau đang đo):**
   - Bổ sung **DANH MỤC ĐOẠN MÃ** (12 đoạn mã `3.1`–`3.12`) và cập nhật **DANH MỤC BẢNG BIỂU** (19 bảng, thêm các Bảng `3.2`–`3.6` cho EQP, thí nghiệm N7, bộ đếm Flow S7, Compose Compiler Reports và kích thước APK S9).
   - Cập nhật Bảng 1.1 (thêm Paging `3.3.6`, Baseline Profile plugin `1.4.1`, ProfileInstaller `1.4.1`) và mục 2.5.2 (bổ sung lý thuyết Strong Skipping Mode trong Kotlin `2.0.20+` để nhất quán với mục 3.4.3).
   - Thay **toàn bộ thẻ `<!-- TODO lead: ... -->` ở Chương 3** bằng nội dung và đoạn mã trích từ mã nguồn thật: 3.1 (`PerfFlags` 5 cờ + `Perf.launchHome()`), 3.2.2 (Paging `3.3.6` + `TransactionPagingSource` Keyset + số đo `SearchPagingTimingTest`), 3.3.2 (Widget H4/H5 với trigger `MAX(rowid)` giữ `now` mới, Map H7 với `observeMapPhotosInRange`/`All` và cache `observeCategoryNames()`), 3.3.3 (`EXPLAIN QUERY PLAN` 4 cặp truy vấn tiêu biểu + kết quả thí nghiệm N7 chênh 1,25–4,00 ms ở 50k → kết luận không tạo bảng tính sẵn), 3.4.2 (`PerfCounters` + bảng kết quả phát lại Flow S7), 3.4.3 (Strong Skipping bật mặc định ở Kotlin 2.0.21 → 143/143 composable có tên đã skippable, chỉ tối ưu `HomeExperience.kt`, kết luận N4 tác dụng nhỏ), 3.5.1 (`dagger.Lazy<AndroidPortableBackup>` + `hasInterruptedImport()` + lý do giữ phục hồi đồng bộ khi có import dở), 3.5.2 (R8 + `-PperfNoMinify` + `proguard-rules.pro` + Bảng 3.6 số S9: release 62.909.655 B → 49.254.086 B, −21,7%, DEX 54,9 MB → 6,1 MB, method refs 214.614 → 36.890), 3.5.3 (Baseline Profile plugin `1.4.1` tránh lỗi KSP `provider(?)` trên Windows + `BaselineProfileGenerator.kt`).
   - Mở rộng mục 3.6 (Bảng 3.7 `N1`–`N11`): bổ sung lỗi `LAUNCHER` thứ hai → `launchHome()`, Paging chỉ áp cho Search & chọn `3.3.6`, Strong Skipping làm N4 tác dụng nhỏ, N7 đo xong kết luận không làm, cờ `-PperfNoMinify`, plugin Baseline Profile `1.4.1`, đổi emulator API 37 → API 34.
   - Cập nhật Bảng 3.8 tổng hợp kỹ thuật và thêm mục **3.8 "Sự cố trong quá trình thực hiện"** (3 sự cố: `:baselineprofile:assemble`, đầy `/data`, PowerShell `$ErrorActionPreference`).
2. **`docs/report/HUONG-DAN-DO.md`:**
   - Xóa toàn bộ 4 thẻ `TODO`, bổ sung `-PperfNoMinify=true`, đủ 5 cờ `PerfControlActivity` (`optimized`, `fts`, `aggregation`, `paging`, `deferredStartup`), lệnh `:app:generateBaselineProfile`, hướng dẫn `tools/perf-run-macro.ps1` và `tools/perf-run-table-b.ps1`, bảng 6 kiểm thử instrumented (`FlowEmissionTest`, `QueryPlanTest`, `SearchPagingTimingTest`, `PageParityTest`, `CalendarFlowTest`, `SearchIndexMigrationTest`) kèm tag logcat (`PerfTiming`, `PerfQueryPlan`, `PerfPaging`), lệnh xuất Compose Compiler Reports và mục 10 **"Lưu ý tránh sự cố khi đo"**.

### 6.3. Kiểm tra và việc còn lại cho lead
- Mọi thẻ `TODO` còn lại chỉ nằm ở **Chương 4** (Bảng 4.1 thông số máy thật, mục 4.2.2 cập nhật kết quả Macrobenchmark, Bảng 4.7 Bảng A, Bảng 4.8 Bảng B), **Chương 5.1** (số liệu tổng kết cuối) và **Trang bìa** (`[Họ tên ...]`). Chương 3 và `HUONG-DAN-DO.md` không còn `TODO`.
