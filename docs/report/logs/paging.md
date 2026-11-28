# Log worker W2 `paging` — Nhóm 1: Paging 3 + keyset cho Search; N4 ổn định Compose

Worktree `perf-paging`, nhánh `suThyyy/perf-paging`. Ngày 2026-11-28. Môi trường build: JDK 17 (`C:\Program Files\Java\jdk-17`), Android SDK `%LOCALAPPDATA%\Android\Sdk`. Không dùng emulator/thiết bị.

## 0. Base của nhánh

- Worktree được tạo ở `92c56d9` (= `main`), chưa có `PerfFlags`, `PerfControlActivity`, `docs/21-…`, `docs/report/`, `:macrobenchmark`. Đã hỏi lead → được duyệt fast-forward lên `59515ec` (`suThyyy/inspect-mobile-optimization-repo`).
- `gradlew.bat` bị đánh dấu sửa sẵn (chỉ khác CRLF/LF do `.gitattributes` chuẩn hóa) chặn `merge --ff-only`. Nội dung file trong worktree trùng blob `107acd3` của `59515ec`, nên đã `git checkout 59515ec -- gradlew.bat` rồi `git merge --ff-only 59515ec` → `Fast-forward`, `HEAD = 59515ec`. Không có commit riêng nên không cần rebase; không rewrite lịch sử.

## 1. Chọn phiên bản Paging

Đọc POM/module trên Google Maven:

| Bản | `compose.foundation`/`runtime` yêu cầu | `kotlin-stdlib` | Kết luận |
| --- | --- | --- | --- |
| 3.2.1 | foundation 1.2.1 | 1.8 | dùng được nhưng cũ |
| **3.3.6** (stable cuối dòng 3.3) | foundation/runtime **1.5.0** | 1.8.22 | **chọn** — khớp đúng Compose BOM `2023.08.00` (Compose 1.5.0); coroutines 1.7.3, lifecycle 2.4.0 đều thấp hơn bản app đang dùng nên không kéo nâng gì |
| 3.4.2 | runtime **1.10.0** | 2.0.21 | loại: kéo Compose runtime 1.10 → đè BOM 2023.08.00, làm lẫn kết quả đo (00-PLAN-REVIEW §5 không nâng BOM) |
| 3.5.x | runtime 1.10.0 | 2.1.20 | loại: như trên + stdlib 2.1 > Kotlin 2.0.21 |

Thêm vào `libs.versions.toml`: `paging = "3.3.6"`, `androidx-paging-runtime`, `androidx-paging-compose`, `androidx-paging-testing` (test + androidTest). `paging-testing` 3.3.6 chỉ phụ thuộc `paging-common` nên tương thích.

## 2. PagingSource keyset (N2)

- File: `app/src/main/java/com/billlocket/app/feature/transaction/search/TransactionPagingSource.kt`. Đặt ở tầng presentation/feature vì `docs/03-ARCHITECTURE.md` cấm `domain` phụ thuộc thư viện Android/androidx; PagingSource chỉ phụ thuộc interface `TransactionRepository` của domain, không đụng Room/DAO.
- `PagingSource<PageCursor, TransactionSummary>`: key `null` = từ giao dịch mới nhất; `load()` gọi `repository.page(filter, PageRequest(loadSize.coerceIn(1, 200), key))`; `nextKey = page.next?.before`; `prevKey = null`; `LoadParams.Prepend` trả trang rỗng.
- `getRefreshKey` trả `null`: con trỏ keyset chỉ đi tiếp *sau* một dòng; nếu refresh tại anchor sẽ mất mọi dòng phía trên (không có prevKey để tải ngược). Refresh luôn bắt đầu lại từ dòng mới nhất.
- `Outcome.Failure` → `LoadResult.Error(PageLoadException(reason))`.
- Không sửa `TransactionPageQuery.kt`, DAO, `TransactionRepositoryImpl.kt`.

## 3. Search dùng Paging (bỏ giới hạn 200)

- `TransactionSearchViewModel`:
  - `val results: Flow<PagingData<TransactionSummary>>` = `requests.flatMapLatest { flow { if (debounce) delay(250); emitAll(Pager(PagingConfig(pageSize = 50, enablePlaceholders = false)) { TransactionPagingSource(...) }.flow) } }.cachedIn(viewModelScope)`.
  - `requests` là `MutableStateFlow<SearchRequest(filter, debounce)>`: gõ chữ → debounce 250 ms như cũ; đổi loại/tài khoản/danh mục/ngày → ngay lập tức. Mỗi filter mới tạo Pager mới; `flatMapLatest` hủy pager cũ.
  - Tách `TransactionSearchState.toFilter()` dùng chung cho cả hai nhánh.
  - Cấu hình: trang đầu `initialLoadSize` mặc định = 3 × 50 = 150 dòng, sau đó mỗi lần append 50 dòng, prefetch 50. Không đặt `maxSize` (không hỗ trợ prepend nên không thể bỏ trang đầu) → bộ nhớ tăng theo số dòng người dùng *đã cuộn qua*, không theo N.
- `TransactionSearchScreen`: `collectAsLazyPagingItems()`, `LazyColumn` `items(count, key = itemKey { it.id.value })`; hiển thị loading (`refresh` Loading → `LinearProgressIndicator` testTag `search_loading`), lỗi (banner), rỗng (`BillLocketEmptyState`), append loading (spinner, testTag `search_append_loading`), append lỗi (banner + nút "Thử lại" dùng lại chuỗi `map_retry` để không phải sửa `strings.xml`). Giữ testTag `search_input`, `search_results`.
- Hàng kết quả tách thành `SearchResultRow` dùng chung cho hai nhánh (UI giữ nguyên).

## 4. PerfFlags `pagingSearch`

- `PerfFlags.pagingSearch` (mặc định `true`, key `paging_search`), `setPagingSearch()`. Tắt → nhánh `LegacyResults` + `refresh()` cũ: một lần `page(..., PageRequest(MAX_LIMIT = 200))`.
- ViewModel đọc cờ khi tạo (mở màn Search) → đổi cờ xong phải mở lại Search. Khi tắt, `results = emptyFlow()` nên không tạo Pager.
- `PerfControlActivity`: thêm công tắc "Tìm kiếm: Paging 3 (keyset)" / "một lần 200 dòng (CŨ)" và extra `paging` cho script:
  `adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity --ez paging false`
  (dòng xác nhận in `PERF_FLAGS mode=… paging=false`).

## 5. Test

- JVM: `app/src/test/java/com/billlocket/app/feature/transaction/search/TransactionPagingSourceTest.kt` (7 test, dùng `TestPager` của `paging-testing` + repository giả cài đúng hợp đồng keyset của `page()`):
  1. 437 dòng trên 60 mốc thời gian (nhiều trang cắt giữa nhóm trùng `occurred_at`): nối 9 trang đủ 437 dòng, không trùng/sót, đúng thứ tự `occurred_at DESC, id DESC`, mọi request `limit = 50`, request đầu không có con trỏ.
  2. Hết dữ liệu: `nextKey = null`, `append()` trả `null`, chỉ 1 request.
  3. 120 dòng cùng `occurred_at`: con trỏ trang 1 = `(42, same-070)`, trang 2 bắt đầu `same-069`, kích thước 50/50/20.
  4. Filter truyền nguyên vẹn; `loadSize = 600` bị kẹp về 200.
  5. `Outcome.Failure` → `LoadResult.Error` giữ `DomainFailure`.
  6. Kết quả rỗng kết thúc ngay.
  7. `getRefreshKey` luôn `null`.
- androidTest (chỉ compile): `app/src/androidTest/java/com/billlocket/app/perf/SearchPagingTimingTest.kt` — DB in-memory seed bằng `PerfDatasetGenerator`, tải lần lượt tối đa `perfPages` trang qua `TransactionPagingSource` + `TestPager`, ghi thời gian từng trang và heap tăng thêm, cho filter "all" và "query"; assert không trùng và đúng thứ tự keyset. Kỳ vọng: thời gian trang k ≈ trang 1 (không quét OFFSET).

## 6. N4 — ổn định Compose

### Cấu hình reports

`app/build.gradle.kts` (mặc định tắt):

```
./gradlew :app:compileDebugKotlin --rerun -PcomposeReports=true -Pkotlin.incremental=false
./gradlew :app:compileDebugKotlin --rerun -PcomposeReports=true -PcomposeStrongSkipping=false -Pkotlin.incremental=false
```

Kết quả ở `app/build/compose_compiler/` (`app_debug-module.json`, `-composables.txt/.csv`, `-classes.txt`). Lưu ý: phải `--rerun` + tắt incremental (và xóa thư mục cũ); nếu không, Kotlin chỉ biên dịch lại file đổi và report bị thiếu/cũ — lần chạy đầu của tôi bị đúng lỗi này và đã chạy lại.

### Strong skipping

`app_debug-module.json` ghi `"featureFlags": {"StrongSkipping": true}` → Kotlin 2.0.21 bật strong skipping mặc định. Khi đó mọi composable restartable đều skippable; tham số không ổn định được so bằng `===` (cùng instance), tham số ổn định so bằng `equals`. `-PcomposeStrongSkipping=false` chỉ dùng để thấy "nếu không có strong skipping thì sao", không dùng cho bản build thật.

### Số liệu (module `app`, variant debug)

| Lần đo | Strong skipping | skippable / restartable (tổng, gồm lambda) | composable có tên: skippable / restartable | Home+Insights+Search không skippable |
| --- | --- | --- | --- | --- |
| Trước (`59515ec`) | BẬT (mặc định) | 835 / 1412 | 143 / 143 | 0 |
| Sau | BẬT (mặc định) | 842 / 1421 | 146 / 146 | 0 |
| Trước | TẮT (thí nghiệm) | 791 / 1412 | 99 / 143 | 15 |
| Sau | TẮT (thí nghiệm) | 795 / 1421 | 99 / 146 | 18 |

(Chênh lệch tổng giữa "trước/sau" chủ yếu do 3 composable mới của Search: `PagedResults`, `LegacyResults`, `SearchResultRow` và lambda của chúng.)

Danh sách không skippable khi TẮT strong skipping (trước): Home `MonthTotalsCard`, `HomeFilters`, `CalendarCard`, `CalendarCell`, `HomeMonthlyRecapBanner` (+ `MonthTotals`, `CalendarGrid` của `LegacyHomeScreen` không còn dùng); Insights `MonthHeaderSection`, `SummaryMetricCards`, `PeriodComparisonInsightCard`, `CategorySpendingSection`, `SpendingTrendSection`, `SpendingTrendChart`, `RecentTransactionsSection`, `BudgetBottomSheet`. Nguyên nhân: `HomeState`, `List<…>`, `Map<…>`, `java.time.LocalDate/YearMonth`, `Locale`, `PeriodInsights` bị suy là không ổn định.

### Kết luận và sửa

- **Với strong skipping (cấu hình thực tế), số composable skippable đã là 100% trước khi sửa → chỉ số "restartable nhưng không skippable" không còn ý nghĩa; N4 theo nghĩa "gắn `@Immutable`/`@Stable` để thành skippable" gần như không còn tác dụng.** Không gắn `@Immutable` tràn lan: `@Immutable` chỉ đổi phép so sánh từ `===` sang `equals`, có lợi khi cùng nội dung nhưng khác instance; StateFlow (`distinctUntilChanged` sẵn) và O4 đã lọc các lần phát trùng.
- Thứ còn ảnh hưởng dưới strong skipping là **tham số tạo instance mới mỗi lần recompose** hoặc **truyền cả state lớn** (so `===` luôn khác). Đã sửa ở Home (`feature/home/HomeExperience.kt`), màn có tương tác thường xuyên nhất (chọn ngày):
  1. `CalendarCell(date, selectedEpochDay, …)` → `CalendarCell(date, selected: Boolean, …)`: trước đây đổi ngày chọn làm đổi tham số của cả 42 ô; giờ chỉ 2 ô (ngày cũ/mới) đổi tham số.
  2. `calendarCells(state.month).chunked(7)` bọc `remember(state.month)`: `LocalDate` không ổn định nên được so `===`; trước đây mỗi lần `CalendarCard` recompose tạo `LocalDate` mới → mọi ô luôn recompose.
  3. `summaries = remember(state.days) { associateBy }`, `allMonthPhotos = remember(summaries) { … }`: bỏ tạo lại Map/List mỗi lần recompose (đối số của `CalendarCard`/banner).
  4. `MonthTotalsCard(state)` → `MonthTotalsCard(days, amountVisibility, …)` (tổng tiền `remember(days)`); `HomeFilters(state)` → `HomeFilters(typeFilter, accountFilter, accounts, …)`: chọn ngày đổi `HomeState` nhưng không đổi các trường này → hai card được bỏ qua.
  5. `onAction = remember(viewModel) { viewModel::onAction }`: đảm bảo cùng instance lambda qua các lần recompose, không phụ thuộc vào việc compiler có tự memo function reference hay không.
- Insights: không sửa. `trendBars` đã `remember`, các section nhận đối tượng con của `PeriodInsights` (cùng instance tới khi ViewModel phát mới) → đã skip đúng dưới strong skipping.
- Search: hàng kết quả nhận `TransactionSummary` từ `LazyPagingItems` (cùng instance) + `key` ổn định.
- Kỳ vọng hiệu quả: khi chọn ngày trên Home, `CalendarCell` recompose 2 thay vì 42, `MonthTotalsCard`/`HomeFilters` không recompose. Chỉ số này không thấy được qua compose reports; đo bằng Layout Inspector (recomposition counts) hoặc `FrameTimingMetric` khi chạm ngày. Chưa có số đo vì không dùng thiết bị.

## 7. Lệnh kiểm tra đã chạy

| Lệnh | Kết quả |
| --- | --- |
| `gradlew.bat :app:testDebugUnitTest --tests "com.billlocket.app.feature.transaction.search.*"` | PASS, `TransactionPagingSourceTest` 7/7 |
| `gradlew.bat assembleDebug assembleDebugAndroidTest assembleBenchmark testDebugUnitTest` | BUILD SUCCESSFUL (18 phút); unit test toàn bộ 280 test, 0 lỗi |
| `gradlew.bat :app:compileDebugKotlin --rerun -PcomposeReports=true -Pkotlin.incremental=false` (trước/sau, BẬT/TẮT strong skipping) | PASS, số liệu ở mục 6 |

Lưu ý PowerShell: phải đặt `"-Pkotlin.incremental=false"` trong ngoặc kép, nếu không PowerShell tách tại dấu chấm.

## 8. Lệnh cho lead (thiết bị)

S4 (`SearchBenchmark.searchQuery`) bật/tắt Paging. `connected*AndroidTest` gỡ app sau khi chạy (docs/21 dòng 210) nên cờ phải đặt **sau khi cài** và giữ app lại giữa hai lượt; cài mới thì `pagingSearch` mặc định = bật. ViewModel đọc cờ khi mở Search, benchmark kill process mỗi iteration nên cờ có hiệu lực ngay.

```
./gradlew :app:installBenchmark
adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity --ez paging true     # in PERF_FLAGS ... paging=true
./gradlew :macrobenchmark:connectedBenchmarkAndroidTest   -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true   -Pandroid.testInstrumentationRunnerArguments.class=com.billlocket.macrobenchmark.SearchBenchmark   -Pandroid.testInstrumentationRunnerArguments.perfCount=50000

adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity --ez paging false    # in PERF_FLAGS ... paging=false
./gradlew :macrobenchmark:connectedBenchmarkAndroidTest   -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true   -Pandroid.testInstrumentationRunnerArguments.class=com.billlocket.macrobenchmark.SearchBenchmark   -Pandroid.testInstrumentationRunnerArguments.perfCount=50000
adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity --ez paging true     # trả về mặc định
```

Nếu nghi cờ không giữ được, kiểm tra bằng toast/`PerfControlActivity` (mục "Lần đo gần đây": lượt Paging ghi `search … 150 dòng`, lượt cũ ghi `200 dòng` khi có ≥ 200 kết quả). So sánh `perf.pageSum`, `perf.page.processSum`, `memoryHeapSizeMax`. Kỳ vọng: Paging tải trang đầu 150 dòng thay vì 200 → `page` nhanh hơn chút; khác biệt chính là heap không tăng theo tổng số kết quả và không còn bị cắt ở 200.

Thời gian từng trang/heap theo số trang (androidTest, debug build):

```
./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.billlocket.app.perf.SearchPagingTimingTest \
  -Pandroid.testInstrumentationRunnerArguments.perfTiming=true \
  -Pandroid.testInstrumentationRunnerArguments.perfSizes=10000,50000 \
  -Pandroid.testInstrumentationRunnerArguments.perfPages=40
adb logcat -d -v raw PerfPaging:I '*:S'
```

(CSV `/sdcard/Android/data/com.billlocket.app/files/perf/search_paging.csv` bị xóa khi Gradle gỡ app — lấy qua logcat như S8.)

## 9. Khác biệt so với kế hoạch 21 / rủi ro / việc còn lại

- Kế hoạch 21 (O5) ghi "PagingSource từ Room cho Home/Search"; thực hiện: PagingSource keyset tự viết (N2, tránh OFFSET) và chỉ cho Search (Home chỉ tải 1 ngày) — đúng 00-PLAN-REVIEW §3.2–3.3.
- `SearchBenchmark.scrollResults` (S3) có comment "up to 200 rows"; với Paging danh sách dài hơn và có append trong lúc fling → số frame S3 bật/tắt Paging không hoàn toàn cùng khối lượng việc. Không sửa `:macrobenchmark` (ngoài phạm vi); lead cân nhắc khi viết báo cáo.
- Kết quả Search khi bật Paging không tự làm mới khi dữ liệu thay đổi lúc đang mở màn (giống hành vi cũ: chỉ tải lại khi đổi query/filter).
- N4: chưa có số đo recomposition/frames trên thiết bị (mục 6).
- Không có `graphify-out/` trong repo nên không chạy `graphify update`.
