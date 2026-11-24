# 21 — Kế hoạch đo hiệu năng trước/sau tối ưu

> Chuyên đề: **Tối ưu tầng dữ liệu cục bộ và thời gian khởi động cho ứng dụng quản lý chi tiêu offline-first (BillLocket)**
> Môn: Tối ưu phần mềm di động — lớp L03

## 1. Mục tiêu

1. Lập **baseline** có thể lặp lại cho BillLocket ở 3 mức dữ liệu (1k / 10k / 50k giao dịch).
2. Áp dụng từng kỹ thuật tối ưu **riêng lẻ**, đo lại cùng kịch bản, để chứng minh mỗi thay đổi đóng góp bao nhiêu.
3. Báo cáo bằng số liệu: thời gian khởi động, độ giật khung hình, bộ nhớ heap, thời gian truy vấn, dung lượng APK.

Ngoài phạm vi: bảo mật, điện năng, pipeline AI hóa đơn (đã có nhóm khác làm).

## 2. Hiện trạng — những điểm nghẽn đã xác định trong code

| # | Vị trí | Vấn đề | Ảnh hưởng dự kiến |
|---|---|---|---|
| H1 | `data/repository/TransactionRepositoryImpl.kt:153` `page()` | Gọi `transactionDao.listActive()` → nạp **toàn bộ** giao dịch kèm ảnh (`@Transaction` + `@Relation`), map sang domain, lọc/sắp xếp/cắt trang **trong Kotlin**. Chỉ trả về ≤ 200 dòng nhưng chi phí tỉ lệ O(N) với tổng số giao dịch. | Home, Insights, Search đều gọi hàm này → chậm và tốn heap khi N lớn |
| H2 | `TransactionRepositoryImpl.kt:243` `matches()` | Tìm kiếm ghi chú bằng `note.contains(..., ignoreCase)` trong bộ nhớ, **bỏ qua bảng FTS4 `transaction_search`** đã được ghi khi tạo/sửa giao dịch. | Tìm kiếm O(N), không tận dụng index |
| H3 | `data/local/dao/Daos.kt:216` `page()` và `:231` `search()` | Đã có truy vấn SQL phân trang và FTS `MATCH` nhưng **không nơi nào gọi** (code chết). | Cơ hội tối ưu "rẻ" |
| H4 | `TransactionRepositoryImpl.kt:111` `observeWidgetPhoto()` | Quan sát `observeActive()` (toàn bộ bảng) chỉ để lấy **1** ảnh mới nhất; phát lại mỗi khi bất kỳ giao dịch nào đổi. | Widget cập nhật tốn CPU/RAM |
| H5 | `TransactionRepositoryImpl.kt:133` `widgetPhotoCandidates()` | Gọi `listActive()` chỉ để tra `categoryId`, trong khi truy vấn projection đã có `LIMIT`. | Như H4 |
| H6 | `TransactionRepositoryImpl.kt:42` `observeCalendar()` | Gom nhóm theo ngày, cộng tiền, lọc category bằng Kotlin; gọi `settings.first()` ở mỗi lần phát. | Mỗi lần đổi tháng/ghi dữ liệu đều tính lại toàn tháng |
| H7 | `TransactionRepositoryImpl.kt:84` `observeMapPhotos()` | Khi không có range dùng khoảng ±1 triệu năm → toàn bộ bảng; `categoryDao.listAll()` gọi lại mỗi lần phát. | Map chậm khi nhiều ảnh |
| H8 | `app/build.gradle.kts` | `isMinifyEnabled = false` cho release; chưa có Baseline Profile; ML Kit, Maps, Hilt graph khởi tạo sớm. | Khởi động lạnh chậm, APK lớn |

**Điểm đối chứng tốt:** `FinancialRepositories.kt:281` `observePeriod()` (Insights) đã đẩy phép tổng hợp xuống SQL (`periodTotals`, `categoryTotals`, `dayTotals`) — dùng làm ví dụ "đúng" để so sánh trong báo cáo.

## 3. Kịch bản đo

| Mã | Kịch bản | Liên quan | Cách đo |
|---|---|---|---|
| S1 | **Khởi động lạnh** tới khi Home hiển thị danh sách | H1, H8 | Macrobenchmark `StartupTimingMetric` (TTID, TTFD với `reportFullyDrawn()`) |
| S2 | **Khởi động ấm** | H8 | `StartupMode.WARM` |
| S3 | **Cuộn Home** 5 lần fling xuống/lên | H1, H6 | `FrameTimingMetric` (P50/P90/P99 frame time, % jank) |
| S4 | **Tìm kiếm** gõ "cafe" và nhận kết quả | H2, H3 | Trace section `search_query` + `TraceSectionMetric` |
| S5 | **Mở Insights** đổi qua 3 tháng | H1 (recent list) | `TraceSectionMetric` + frame |
| S6 | **Mở Map** tháng có nhiều ảnh | H7 | Trace + heap |
| S7 | **Widget refresh** sau khi thêm 1 giao dịch | H4, H5 | Trace section trong `observeWidgetPhoto` |
| S8 | **Truy vấn thuần DAO/Repository** (không UI) | H1–H7 | Instrumented test đo `System.nanoTime()` hoặc Microbenchmark |
| S9 | **Kích thước APK/AAB** | H8 | `apkanalyzer` / Build Analyzer |

## 4. Chỉ số và công cụ

| Chỉ số | Đơn vị | Công cụ |
|---|---|---|
| Time To Initial Display (TTID), Time To Full Display (TTFD) | ms | Macrobenchmark `StartupTimingMetric` |
| Frame duration P50/P90/P99, frame overrun, % jank | ms, % | `FrameTimingMetric`, JankStats (đo bổ sung khi chạy tay) |
| Thời gian từng truy vấn repository | ms | `androidx.tracing` `trace("page_transactions") { }` + `TraceSectionMetric`; Perfetto |
| Java heap đỉnh / sau GC, số lần GC | MB, lần | Android Studio Memory Profiler, `MemoryUsageMetric` (benchmark 1.3+), `dumpsys meminfo` |
| Số dòng SQLite đọc / kế hoạch truy vấn | — | `EXPLAIN QUERY PLAN` qua Database Inspector |
| Kích thước APK (download / install), số method DEX | MB, method | `apkanalyzer`, APK Analyzer |
| Số lần Flow phát lại không cần thiết | lần | Bộ đếm debug trong repository (chỉ build benchmark) |

## 5. Bộ dữ liệu thử nghiệm

| Bộ | Giao dịch | Có ảnh | Có vị trí | Khoảng thời gian | Mục đích |
|---|---|---|---|---|---|
| D1 | 1.000 | 30% (1 ảnh) | 50% số ảnh | 12 tháng | Người dùng bình thường |
| D2 | 10.000 | 30% (1–3 ảnh) | 50% | 36 tháng | Người dùng lâu năm |
| D3 | 50.000 | 30% (1–3 ảnh) | 50% | 60 tháng | Stress test |

Quy tắc sinh dữ liệu:
- **Seed cố định** (`Random(42)`) để mọi lần chạy giống hệt nhau.
- Phân phối: 85% chi / 15% thu; số tiền log-normal; ghi chú lấy từ từ điển ~200 cụm từ tiếng Việt (để FTS có ý nghĩa, ví dụ "cafe", "xăng", "siêu thị").
- Ảnh: dùng 20 ảnh JPEG mẫu (~1–3 MB) lặp lại qua `content_uri` khác nhau để kích thước DB không bùng nổ nhưng thumbnail vẫn phải giải mã.
- Ghi qua **DAO thật** (`insertTransactionWithImages` + `insertSearch`) trong một `withTransaction`, để FTS và index được điền đúng như dữ liệu thật.
- Cách chạy: thêm một debug-only `BroadcastReceiver`/Activity `PerfSeedActivity` (trong `app/src/debug` hoặc build type `benchmark`) nhận extra `count`; Macrobenchmark gọi nó trong `setupBlock` qua `adb shell am start`. Có thể tham khảo `tools/seed-monthly-recap.ps1` hiện có.

## 6. Môi trường và quy trình đo

**Thiết bị**
- Bắt buộc: 1 máy thật tầm trung (ghi rõ model, Android version, RAM), pin > 50%, cắm sạc tắt sạc nhanh nếu có thể.
- Tùy chọn: 1 máy cấu hình thấp (hoặc emulator API 34 giới hạn 2 GB RAM) để thấy rõ khác biệt. **Không** dùng emulator cho số liệu khởi động chính thức.

**Build**
- Tạo build type `benchmark` kế thừa `release`, `signingConfig = debug`, `isDebuggable = false`, `profileable` bật trong manifest. Không đo trên build `debug` (Compose debug chậm hơn nhiều lần).
- Baseline: **gắn tag git `perf-baseline`** trước khi sửa. Mỗi tối ưu là 1 commit/tag riêng (`perf-O1`, `perf-O2`, …) để có thể đo lũy tiến.

**Quy trình**
1. Cài APK benchmark, chạy seeder với D1/D2/D3 (mỗi bộ một lần cài sạch).
2. Macrobenchmark: `iterations = 10`, `CompilationMode.None()` cho baseline thô, `CompilationMode.Partial(BaselineProfileMode.Require)` khi đã có Baseline Profile.
3. Bật chế độ máy bay, khóa xoay màn hình, độ sáng cố định, đóng app nền.
4. Mỗi kịch bản chạy **3 phiên × 10 lần lặp**; báo cáo **median và P90**; loại phiên có độ lệch > 15%.
5. Memory: mỗi kịch bản đo 3 lần bằng Memory Profiler, ghi heap đỉnh và heap sau Force GC.
6. Lưu file JSON của Macrobenchmark và trace Perfetto vào `docs/assets/perf/<tag>/` để làm minh chứng.

## 7. Hạ tầng cần thêm vào dự án

1. Module `:macrobenchmark` (`com.android.test`) với `androidx.benchmark:benchmark-macro-junit4`.
2. Plugin `androidx.baselineprofile` + `androidx.profileinstaller` trong `:app`.
3. `androidx.tracing:tracing-ktx` — bọc các hàm repository bằng `trace("tên") { }`.
4. `ReportDrawnWhen { state.items.isNotEmpty() }` trên Home để TTFD có ý nghĩa.
5. `PerfSeedActivity` (chỉ trong source set benchmark/debug).
6. Instrumented test `RepositoryQueryTimingTest` cho S8 (đo thuần, không UI).

## 8. Ánh xạ tối ưu → chỉ số kỳ vọng

Các con số kỳ vọng là **giả thuyết** để kiểm chứng, không phải cam kết.

| Mã | Tối ưu | Xử lý điểm nghẽn | Chỉ số chính | Kỳ vọng (D2) |
|---|---|---|---|---|
| O1 | Viết lại `page()` bằng SQL: lọc `WHERE`, keyset `(occurred_at, id) < (:ms, :id)`, `LIMIT`; dùng projection `TransactionSummary` thay vì nạp kèm ảnh | H1, H3 | S8 thời gian `page`, S1 TTFD, heap | thời gian `page` giảm > 90%; heap Home giảm rõ |
| O2 | Tìm kiếm qua FTS4 `MATCH` (prefix `cafe*`), giữ fallback `LIKE` khi chuỗi không token hóa được | H2 | S4 | độ trễ tìm kiếm giảm > 80% |
| O3 | Widget/Map: truy vấn chuyên dụng có `LIMIT 1` / có range; cache tên category theo `languageChanges` thay vì `listAll()` mỗi lần phát; `distinctUntilChanged()` | H4, H5, H7 | S6, S7 | giảm số lần phát + thời gian xử lý |
| O4 | Calendar: đẩy `SUM`/`GROUP BY local_date_epoch_day` xuống SQL (giống `observePeriod`), thumbnail lấy bằng subquery `LIMIT 4` | H6 | S3, S5 | frame P90 giảm khi đổi tháng |
| O5 | Paging 3 (`PagingSource` từ Room) cho danh sách Home/Search dài | H1 | S3, heap | heap ổn định không phụ thuộc N |
| O6 | Bật R8 (`isMinifyEnabled`, `isShrinkResources`), Baseline Profile cho luồng khởi động + cuộn Home, khởi tạo trì hoãn ML Kit/Maps | H8 | S1, S2, S9 | TTID giảm 20–40%; APK giảm |

Sau mỗi bước O*n*, đo lại **toàn bộ** S1–S9 để phát hiện hồi quy (ví dụ R8 làm hỏng Room/Hilt).

## 9. Mẫu bảng kết quả (dùng trong báo cáo)

**Bảng A — theo mức dữ liệu (median, máy thật)**

| Kịch bản | Chỉ số | D1 trước | D1 sau | D2 trước | D2 sau | D3 trước | D3 sau | Cải thiện D3 |
|---|---|---|---|---|---|---|---|---|
| S1 | TTFD (ms) | | | | | | | |
| S3 | Frame P90 (ms) | | | | | | | |
| S3 | Jank (%) | | | | | | | |
| S4 | Search (ms) | | | | | | | |
| S8 | `page()` (ms) | | | | | | | |
| — | Heap đỉnh Home (MB) | | | | | | | |

**Bảng B — đóng góp lũy tiến (D2)**

| Bước | TTFD | Frame P90 | Search | Heap | APK |
|---|---|---|---|---|---|
| baseline | | | | | |
| + O1 | | | | | |
| + O2 | | | | | |
| + O3 | | | | | |
| + O4 | | | | | |
| + O5 | | | | | |
| + O6 | | | | | |

Biểu đồ đề xuất: đường "thời gian `page()` theo N" (trước = tăng tuyến tính, sau = gần phẳng) — đây là minh chứng mạnh nhất cho chuyên đề.

## 10. Lịch trình gợi ý (4 người, ~5 tuần)

| Tuần | Việc | Phụ trách gợi ý |
|---|---|---|
| 1 | Module macrobenchmark, build type benchmark, seeder, trace sections; tag `perf-baseline` | TV1 + TV2 |
| 2 | Đo baseline đủ S1–S9 × D1–D3, lưu trace | Cả nhóm |
| 3 | O1, O2 (tầng dữ liệu) + unit/instrumented test giữ đúng hành vi | TV3 |
| 3 | O3, O4 | TV4 |
| 4 | O5 Paging, O6 R8 + Baseline Profile | TV1 + TV2 |
| 5 | Đo lại, làm bảng/biểu đồ, viết báo cáo, demo | Cả nhóm |

## 11. Rủi ro và lưu ý tính công bằng

- **Cùng điều kiện:** cùng máy, cùng bộ dữ liệu, cùng build type; chỉ khác commit.
- **Không lẫn tác động:** Baseline Profile (O6) làm mọi kịch bản nhanh hơn — đo O1–O5 với `CompilationMode` cố định trước, rồi mới thêm O6.
- **Đúng hành vi:** mỗi tối ưu tầng dữ liệu phải qua test so sánh kết quả cũ/mới (cùng filter → cùng danh sách, cùng thứ tự, cùng cursor trang sau).
- **R8:** cần kiểm tra rule cho Room, Hilt, kotlinx serialization/JSON của AI service; chạy lại toàn bộ test trên bản minified.
- **Nhiệt độ máy:** nghỉ 2–3 phút giữa các phiên dài; bỏ phiên nếu máy bị throttle.
- **FTS tiếng Việt:** `@Fts4` hiện dùng tokenizer mặc định `simple` (chỉ hạ chữ thường ASCII, không xử lý chữ có dấu như "Cà phê"/"CÀ PHÊ"). Khi làm O2 cần chuyển sang `tokenizer = FtsOptions.TOKENIZER_UNICODE61` (cần migration) hoặc lưu thêm cột đã bỏ dấu; đây cũng là một tiêu chí đúng/sai cần kiểm thử, không chỉ tốc độ.

## 12. Hạ tầng đo đã dựng — cách chạy

### Thành phần

| Thành phần | Vị trí | Vai trò |
|---|---|---|
| Build type `benchmark` | `app/build.gradle.kts` | Kế thừa `release`, ký bằng debug key, `profileable`. Cùng applicationId `com.billlocket.app` (authority provider bị hard-code) → **cài đè lên bản debug, seeder sẽ xoá giao dịch** |
| Bộ sinh dữ liệu | `app/src/perf/java/.../perf/PerfDatasetGenerator.kt` | Seed cố định, ghi trực tiếp SQLite (cùng bảng, trigger, FTS); ảnh JPEG 1080×1440 thật qua hard link |
| `PerfSeedActivity` | `app/src/perf/...`, đăng ký trong `app/src/benchmark/AndroidManifest.xml` | Seed dữ liệu vào DB thật; chạy lại cùng tham số thì bỏ qua |
| Trace sections | `app/src/main/java/.../perf/PerfTrace.kt` + `TransactionRepositoryImpl`, `InsightsRepositoryImpl` | `perf.page`, `perf.page.process`, `perf.calendar.process`, `perf.map.process`, `perf.widgetPhoto.process`, `perf.widgetCandidates`, `perf.period` |
| TTFD | `HomeScreen` → `ReportDrawnWhen { !state.isLoading }` | Cho `StartupTimingMetric` đo Time To Full Display |
| Test tags | `home_list`, `home_search`, `nav_<route>`, `search_input`, `search_results` (+ `testTagsAsResourceId`) | Để UiAutomator tìm phần tử |
| `:macrobenchmark` | `StartupBenchmark` (S1/S2), `SearchBenchmark` (S3/S4), `NavigationBenchmark` (S5/S6 + cuộn Home) | Đo trên build `benchmark` |
| S8 | `app/src/androidTest/.../perf/RepositoryQueryTimingTest.kt` | Đo DAO/repository trên DB in-memory, xuất CSV |

### Lệnh chạy

```bash
# Baseline (gắn tag trước khi tối ưu)
git tag perf-baseline

# Macrobenchmark — đổi perfCount cho D1/D2/D3
./gradlew :macrobenchmark:connectedBenchmarkAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.perfCount=10000
# Chỉ một class:
#   -Pandroid.testInstrumentationRunnerArguments.class=com.billlocket.macrobenchmark.StartupBenchmark
# Tham số khác: perfIterations (10), perfCompilation (none|full|baseline), perfQuery (cafe), perfSeed (42)

# Kết quả JSON + trace Perfetto:
#   macrobenchmark/build/outputs/connected_android_test_additional_output/benchmark/connected/<device>/

# S8 — timing DAO/repository (debug build, dùng để so sánh tương đối)
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.billlocket.app.perf.RepositoryQueryTimingTest \
  -Pandroid.testInstrumentationRunnerArguments.perfTiming=true \
  -Pandroid.testInstrumentationRunnerArguments.perfSizes=1000,10000,50000
adb pull /sdcard/Android/data/com.billlocket.app/files/perf/repository_timing.csv

# Seed tay để xem bằng Perfetto / Profiler (build benchmark)
adb shell am start -W -n com.billlocket.app/.perf.PerfSeedActivity --ei count 10000 --ez confirmWipe true

# S9 — kích thước APK
./gradlew :app:assembleBenchmark
$ANDROID_HOME/cmdline-tools/latest/bin/apkanalyzer apk summary app/build/outputs/apk/benchmark/app-benchmark.apk
```

### Lưu ý khi đọc số liệu

- `perf.page` là **async slice** (coroutine có thể đổi luồng giữa chừng), còn `perf.*.process` là slice thường (chỉ phần CPU trên một luồng). Đã kiểm chứng với `androidx.benchmark` 1.5.0: `TraceSectionMetric` đọc được cả hai loại.
- **Phải dùng `androidx.benchmark` ≥ 1.5.0.** Bản 1.3.4 báo lỗi `Unable to confirm activity launch completion` trên Android 37.
- **Chạy trên emulator:** thêm `-Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.suppressErrors=EMULATOR,UNLOCKED`. Số liệu emulator chỉ dùng để thử; số chính thức phải đo trên máy thật.
- **S8:** `connectedDebugAndroidTest` gỡ app sau khi chạy xong, nên file CSV bị xoá theo. Lấy kết quả bằng `adb logcat -d -v raw PerfTiming:I '*:S'`. Trên Git Bash/Windows cần đặt `MSYS_NO_PATHCONV=1` khi dùng `adb pull`.
- Seeder **không** chạy `ANALYZE`, để bộ lập kế hoạch truy vấn của SQLite hoạt động giống máy người dùng thật.
- Mỗi lần seed lại sẽ xoá cache ảnh Coil (`cacheDir/image_cache`). Giữa các vòng lặp cache được giữ nguyên, tức là số liệu phản ánh trường hợp "đã từng mở app".
- S8 chạy trên build debug nên số tuyệt đối cao hơn release. Chỉ dùng S8 để so sánh tương đối (trước/sau, và mức tăng theo N).
