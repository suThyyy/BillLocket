# Nhật ký thực hiện (lead: Claude)

Mỗi worker ghi log chi tiết riêng trong `docs/report/logs/<tên-worker>.md`. File này là nhật ký tổng của lead: quyết định, phân việc, merge, kết quả đo.

## Phân công

| Worker | Agent | Worktree/nhánh | Phạm vi |
| --- | --- | --- | --- |
| W1 `startup` | Claude | child `perf-startup` | Nhóm 4: R8, Baseline Profile, khởi tạo trì hoãn `AndroidPortableBackup` |
| W2 `paging` | Claude | child `perf-paging` | Nhóm 1: Paging 3 + keyset cho Search; N4 ổn định Compose |
| W3 `flow-sql` | Antigravity | child `perf-flow-sql` | Nhóm 2/3 còn lại: H4 widget, H7 map, bộ đếm phát lại Flow, test EXPLAIN QUERY PLAN |
| W4 `report` | Antigravity | child `perf-report` | Bản nháp báo cáo theo khung Nhóm 2 + hướng dẫn đo |
| Lead | Claude | `suThyyy/inspect-mobile-optimization-repo` | Rà soát kế hoạch, merge, đo trên emulator, hoàn thiện báo cáo |

## Môi trường

- JDK 17: `C:\Program Files\Java\jdk-17` (JAVA_HOME mặc định của máy là JDK 25, phải ghi đè).
- Android SDK: `%LOCALAPPDATA%\Android\Sdk`. Không có máy thật cắm vào; dùng AVD `Pixel_8_Pro`.
- Chỉ lead dùng emulator (một thiết bị, cùng applicationId → các worker chạy song song sẽ cài đè nhau).

## Nhật ký

| Thời điểm | Sự kiện |
| --- | --- |
| 2026-11-28 | Rà soát kế hoạch → `00-PLAN-REVIEW.md`. Gắn tag cục bộ `perf-baseline` tại `92c56d9`. |
| 2026-11-28 | Khởi chạy W1–W4 (run `run_c95d8c530a37`): W1 `ctx_42f85606e9f6`, W2 `ctx_9b2efb7a7b38`, W3 `ctx_44a3fcdc1340`, W4 `ctx_1b9f94c40890`. Spec của từng worker lưu trong lịch sử Orca. |
| 2026-11-28 | W2 phát hiện worktree con được tạo từ `main` (92c56d9), thiếu hạ tầng perf. Lead cho cả 4 worker `git merge --ff-only 59515ec` rồi làm tiếp. |
| 2026-11-28 | W3, W4 (Antigravity) kết thúc lượt khi lệnh còn chạy nền; lead nhắc chạy foreground và làm tiếp. |
| 2026-11-28 | W4 xong (`38cbff0`, `4659c15`): `BAO-CAO.md` (khung Nhóm 2, công thức 2.1–2.12, mục 3.6 N1–N7, 22 chỗ TODO lead), `HUONG-DAN-DO.md`, `README.md`. Lead đối chiếu Bảng 4.5 với `s8-repository-timing.txt`: khớp. Merge vào nhánh lead (`141ceba`). |
| 2026-11-28 | W3 xong (`9d5b205`): H4/H5 widget (truy vấn LIMIT + "trigger" `MAX(rowid)` để Room báo thay đổi 3 bảng), H7 map (truy vấn riêng có/không range, cache tên danh mục), `PerfCounters` + `countEmissions`, `FlowEmissionTest`, `QueryPlanTest`, N7 chưa tạo bảng. Build + 277 unit test pass (theo worker). Lead review: map mới dùng `requireNotNull` cho source/confirmed_at — an toàn vì trigger DB bắt buộc đủ trường khi có latitude. Merge (`8857a83`). |
| 2026-11-28 | Emulator thực tế là `Pixel_8_Pro` **API 34** x86_64 (số liệu cũ trong `docs/assets/perf/*-api37` đo trên ảnh API 37). Số mới lưu ở `docs/assets/perf/final-emulator-api34/`. Chạy `FlowEmissionTest`, `QueryPlanTest`, `PageParityTest`, `CalendarFlowTest`. |
| 2026-11-28 | Kết quả: 11/11 test instrumented pass (28 phút, gồm seed 50k). Phát lại Flow sau 1 lần ghi không liên quan: chế độ cũ 1 lần phát thừa ở cả 4 Flow, chế độ mới 0 (calendar: 5 lần ghi → cũ 5, mới 0). N7: subquery ảnh đại diện tốn thêm 1,3–4,0 ms ở 50k (trang 50–200 dòng) → **kết luận không cần bảng tính sẵn**. EQP: `listActive` cũ có `USE TEMP B-TREE FOR ORDER BY`; page mới `SCAN t USING INDEX index_transactions_occurred_at_id` + subquery `SEARCH ... (transaction_id=?)`. File: `docs/assets/perf/final-emulator-api34/`. |
| 2026-11-28 | W2 xong (`cf982e0`): Paging 3.3.6 (3.4+ kéo Compose runtime 1.10, đè BOM 2023.08.00), `TransactionPagingSource` keyset (key `PageCursor`, `getRefreshKey = null` vì keyset không lùi được), Search bỏ giới hạn 200, cờ `pagingSearch`; N4: strong skipping bật mặc định ở Kotlin 2.0.21 → 143/143 composable có tên đã skippable, nên `@Immutable` gần như không còn tác dụng; chỉ sửa tham số tạo instance mới ở `HomeExperience` (CalendarCell nhận `selected: Boolean`). 280 unit test pass (theo worker). Lead review PagingSource: đúng. Merge sạch. Nhánh gộp W2+W3+W4: `assembleDebug`, `assembleDebugAndroidTest` pass, 284/284 unit test pass (lead chạy). |
| 2026-11-28 | `SearchPagingTimingTest` (debug, emulator API 34, 40 trang × 50 dòng): thời gian mỗi trang phẳng theo độ sâu — 10k: trang 1 = 46,6 ms, trang 40 = 25,7 ms; 50k: 33,1 → 20,2 ms (tìm "query": 43,9 → 34,0 ms). Heap delta dao động quanh 0 do GC, không tăng theo số trang. Cột: count, case, page, ms, rows_loaded, heap_delta_kb. File `final-emulator-api34/search-paging-timing.txt`. |
| 2026-11-28 16:13–16:30 | **Sự cố:** lệnh compile của W1 (`:baselineprofile:assemble`) bị plugin `androidx.baselineprofile` 1.4.1 kéo theo `connectedNonMinifiedReleaseAndroidTest`, cài bản nonMinifiedRelease, xóa DB và seed 1000 giao dịch trên emulator dùng chung. Lượt Macrobenchmark D2 "cũ" của lead bắt đầu 16:27 bị trùng → **hủy, không dùng số liệu**. Lead force-stop `com.billlocket.baselineprofile`, yêu cầu W1 chỉ compile theo variant cụ thể. Bài học cho hướng dẫn: không gọi `:baselineprofile:assemble` khi có thiết bị đang đo. |
| 2026-11-28 | Lượt D2 "cũ" thất bại 2 lần do hạ tầng: (1) script dùng `$ErrorActionPreference='Stop'` làm stderr của Gradle thành lỗi → sửa thành `Continue`; (2) emulator đầy bộ nhớ (`/data` 98%) vì bản app cũ không gỡ được → `pm clear` + gỡ, còn trống 1,1 GB. Chạy lại. |
| 2026-11-28 | W1 xong (`a914cb7`): R8 + `shrinkResources` cho release/benchmark, keep rule (Room, WorkManager, Glance, enum); module `:baselineprofile` (plugin 1.4.1 vì 1.5.0 lỗi KSP trên Windows) + `profileinstaller`; `MainApplication` dùng `dagger.Lazy<AndroidPortableBackup>`, chỉ dựng khi có import dở (cờ `deferredStartup`, trace `perf.app.onCreate`). S9: release 62.909.655 B → 49.254.086 B (−21,7%), DEX 54,9 MB → 6,1 MB, method refs 214.614 → 36.890. 273 unit test pass (theo worker). Lead review: ngữ nghĩa phục hồi giữ nguyên (có import dở thì vẫn chạy đồng bộ). Chờ lượt D2 chạy xong mới merge. |
| 2026-11-28 | **Phát hiện lỗi có từ commit `314e611`:** bản `benchmark` khai báo `PerfControlActivity` là LAUNCHER thứ hai, nên `startActivityAndWait()` của Macrobenchmark mở nhầm `PerfControlActivity` → mọi test báo "Home list not shown". Hệ quả: chưa từng có lượt Macrobenchmark "sau tối ưu" hợp lệ trước đây. Sửa: thêm `Perf.launchHome()` mở thẳng `MainActivity` (cả `BaselineProfileGenerator`). |
| 2026-11-28 | Merge W1 (`perf-startup`): xung đột 4 file (version catalog, `app/build.gradle.kts`, `PerfFlags`, `PerfControlActivity`) — đều là hợp hai phía (Paging + Baseline Profile; cờ `pagingSearch` + `deferredStartup`); lead giải quyết tay. Build `:app` debug/benchmark/androidTest, `:macrobenchmark`, `:baselineprofile:assembleNonMinifiedRelease` pass. |
| 2026-11-28 | Thêm cờ `-PperfNoMinify=true` (bản benchmark không R8) và `tools/perf-run-table-b.ps1`. Chạy Bảng B ở D2 (10k), 5 lần lặp, `CompilationMode.None`: R0 baseline (không R8, tắt mọi cờ, khởi tạo đồng bộ) → R1 +nhóm 1–3 → R2 +R8 → R3 +khởi tạo trì hoãn. R4 (+Baseline Profile) chạy sau khi sinh profile. |
| 2026-11-28 | Giao follow-up cho W4 (dispatch `ctx_27d3444c9859`): cập nhật Chương 3, mục 3.6 và `HUONG-DAN-DO.md` theo code đã gộp; Chương 4 lead tự điền. |
| 2026-11-28 | **Giới hạn môi trường:** AVD `Pixel_8_Pro` có phân vùng data 5,8 GB, dùng chung với app khác của người dùng; bộ D2 chiếm ~0,85 GB ảnh JPEG thật → không đủ chỗ cài lại APK giữa các lượt; D3 (~4,5 GB ảnh) không thể chạy. Ổ C máy chủ chỉ còn ~4,9 GB nên không tạo AVD lớn hơn; không resize/wipe AVD của người dùng. **Quyết định:** Bảng B (Macrobenchmark) chạy ở D1 (1k) trên emulator, mỗi lượt `pm clear` + cài sạch; độ tăng theo N (1k/10k/50k) lấy từ S8, `SearchPagingTimingTest`, N7 (test in-memory). D2/D3 Macrobenchmark để nhóm đo trên máy thật. |
| 2026-11-28 | W4 follow-up xong (`069cfa1`): Chương 3 đủ 12 đoạn mã thật, mục 3.6 thêm N8–N11, mục 3.8 sự cố, `HUONG-DAN-DO.md` có lệnh script thật. Merge. Lead đối chiếu số N7/S9/N4: khớp. Cần sửa ở bước hoàn thiện: câu "loại bỏ hoàn toàn TEMP B-TREE trên page()" chưa đúng — truy vấn lọc theo ngày và FTS vẫn sắp xếp tạm trên tập đã lọc. |
| 2026-11-28 17:16 | Bảng B R0 (D1, không R8, tắt mọi cờ, khởi tạo đồng bộ) xong trong ~13 phút: TTID lạnh 988,8 ms, TTFD lạnh 2.432,0 ms; TTFD ấm 1.256,3 ms. |
| 2026-11-28 17:17 | Tiến trình emulator (chạy nền từ terminal của lead) bị dừng do chạm giới hạn 2 giờ của tác vụ nền → R1 bị cắt. Khởi động lại emulator dưới dạng tiến trình tách rời (`Start-Process`), chạy lại R1→R3, sinh Baseline Profile, R4. |
| 2026-11-28 17:28 | Chuỗi R1→R4 trên emulator lỗi ngay (Gradle `Failed to create MD5 hash for file content` ở `connectedBenchmarkAndroidTest`, `generateBaselineProfile` exit 1); ổ C còn 6,9 GB nên không phải hết đĩa, **nguyên nhân thật: lượt Bảng B đầu tiên (`bryei1pkc`) vẫn chạy song song sau khi emulator khởi động lại** — hai tiến trình Gradle cùng cài/test, khóa file của nhau. Bài học: kiểm tra không còn lượt đo nào chạy trước khi bắt đầu lượt mới. Xóa 4 thư mục kết quả rỗng. Người dùng đề xuất đo Macrobenchmark trên điện thoại thật; lead đồng ý (emulator dùng chung CPU/RAM/GPU với laptop, chỉ chạy được D1) và tạm dừng đo trên emulator. |
| 2026-11-28 | Theo yêu cầu người dùng: push nhánh `perf/ttpm-hoan-thien` (chứa toàn bộ `origin/ttpm` + W1–W4 + kết quả đo) và tag `perf-baseline` lên `github.com/suThyyy/BillLocket` để nhóm review chéo. Không push đè `ttpm`. 3 commit cũ của Thinh trên `ttpm` có trailer `Co-Authored-By: Claude` — không sửa vì đã nằm trên nhánh chung. |
