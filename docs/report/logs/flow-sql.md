# Nhật ký worker `flow-sql` (W3 — Nhóm 2/3)

- **Nhánh / worktree**: `suThyyy/perf-flow-sql` (`C:\Users\DELL\orca\workspaces\BillLocket\perf-flow-sql`)
- **Base commit**: fast-forward từ `92c56d9` (`main` / `perf-baseline`) lên `59515ec` (`suThyyy/inspect-mobile-optimization-repo`) theo xác nhận của lead (`git merge --ff-only 59515ec`).

## 1. Các bước đã thực hiện

### 1.1. H4 & H5 — Tối ưu `observeWidgetPhoto()` và `widgetPhotoCandidates()`
- **Projection mới (`Projections.kt`)**: thêm `WidgetPhotoRow` gồm `transaction_id`, `image_id`, `content_uri`, `occurred_at`, `amount_minor`, `currency_code`, `category_id`, `category_name` (có sẵn `category_id` để `FinancialNameLocalizer` dịch tên danh mục mà không cần truy vấn lại bảng `transactions` hay `categories`).
- **Truy vấn chuyên dụng (`Daos.kt` → `TransactionDao`)**:
  - `observeWidgetPhotoTrigger()`: `SELECT COALESCE((SELECT MAX(rowid) FROM transactions), 0) + COALESCE((SELECT MAX(rowid) FROM transaction_images), 0) + COALESCE((SELECT MAX(rowid) FROM categories), 0)` — chỉ thực hiện 3 phép seek O(log N) trên B-tree để nhận thông báo vô hiệu hóa bảng từ Room `InvalidationTracker`.
  - `widgetPhotoCandidatesAtOrBefore(nowEpochMillis, limit)`: `FROM transactions t CROSS JOIN transaction_images i ON i.transaction_id = t.id CROSS JOIN categories c ON c.id = t.category_id WHERE +t.deleted_at IS NULL AND t.occurred_at <= :nowEpochMillis ORDER BY t.occurred_at DESC, t.id DESC, i.position ASC LIMIT :limit`.
  - `widgetPhotoById(transactionId, nowEpochMillis)`: tra cứu O(1) theo khóa chính `t.id = :transactionId`, lọc `deleted_at IS NULL AND occurred_at <= :nowEpochMillis`, `ORDER BY i.position ASC LIMIT 1`.
- **Repository (`TransactionRepositoryImpl.kt`)**:
  - `observeWidgetPhoto(selection)`: khi `PerfFlags.sqlAggregation = true`, dùng `observeWidgetPhotoTrigger().combine(financialNames.languageChanges)` gọi `widgetPhotoById` (nếu có `selection.transactionId`) hoặc `widgetPhotoCandidatesAtOrBefore(now, 1)` (nếu không), áp dụng `distinctUntilChanged()` và đếm phát lại qua `PerfCounters`. Giữ nguyên nhánh cũ `observeWidgetPhotoLegacy` sau `PerfFlags.sqlAggregation = false`.
  - `widgetPhotoCandidates(limit)` (H5): khi `PerfFlags.sqlAggregation = true`, gọi trực tiếp `widgetPhotoCandidatesAtOrBefore(now, bounded)` thay vì gọi `transactionDao.listActive()` chỉ để tra `categoryId`. Giữ nhánh cũ khi `sqlAggregation = false`.

### 1.2. H7 — Tối ưu `observeMapPhotos()`
- **Projection mới (`Projections.kt`)**: thêm `MapPhotoRow` chỉ nạp các cột cần thiết cho ảnh có tọa độ (`latitude IS NOT NULL`).
- **Truy vấn chuyên dụng (`Daos.kt` → `TransactionDao`)**:
  - `observeMapPhotosInRange(fromDay, toDay, type, accountId, categoryId)`: lọc `deleted_at IS NULL`, `local_date_epoch_day BETWEEN :fromDay AND :toDay`, `i.latitude IS NOT NULL` và đầy đủ bộ lọc `type/accountId/categoryId` ngay trong SQLite.
  - `observeMapPhotosAll(type, accountId, categoryId)`: tách riêng nhánh không có `range`, bắt đầu từ `transaction_images i WHERE i.latitude IS NOT NULL` nối `transactions t` theo khóa chính — **loại bỏ hoàn toàn mốc giả ±1 triệu năm** (`-365_243_219_162L .. 365_241_780_471L`).
- **Cache tên danh mục & chống phát lại (`TransactionRepositoryImpl.kt`)**:
  - Thêm `observeCategoryNames()` kết hợp `categoryDao.observeAll()` với `financialNames.languageChanges` kèm `.distinctUntilChanged()` — không còn gọi `categoryDao.listAll()` mỗi khi bảng `transactions` thay đổi.
  - Kết hợp `rowsFlow` với `observeCategoryNames()`, giữ lọc `noteQuery` trong Kotlin (chỉ trên các ảnh có vị trí, bảo toàn khớp chuỗi không phân biệt hoa/thường Unicode) và bọc `distinctUntilChanged()` qua `PerfCounters`.
  - Giữ nguyên nhánh cũ `observeMapPhotosLegacy` sau `PerfFlags.sqlAggregation = false`.

### 1.3. Bộ đếm phát lại Flow (S7) và `FlowEmissionTest`
- **Thêm `app/src/main/java/com/billlocket/app/perf/PerfCounters.kt`**:
  - `FlowMetric` cho 4 Flow: `CALENDAR`, `WIDGET_PHOTO`, `MAP_PHOTOS`, `INSIGHTS_PERIOD`.
  - Dùng cặp `AtomicLong` (`beforeDistinct`, `afterDistinct`) và extension `Flow<T>.countEmissions(metric, distinct)` chi phí thấp (~vài ns, không cấp phát).
  - Gắn `countEmissions` vào `observeCalendar`, `observeWidgetPhoto`, `observeMapPhotos` (`TransactionRepositoryImpl.kt`) và `observePeriod` (`FinancialRepositories.kt` — bật `distinctUntilChanged()` khi `PerfFlags.sqlAggregation = true`).
  - Cập nhật mô tả cờ `sqlAggregation` trong `PerfFlags.kt` và nhãn công tắc tương ứng trong `PerfControlActivity.kt` (giữ nguyên extra `aggregation` để không phá kịch bản `adb`).
- **Thêm `app/src/androidTest/java/com/billlocket/app/perf/FlowEmissionTest.kt`**:
  - Kiểm tra đồng nhất kết quả cũ/mới cho `observeWidgetPhoto` (ảnh mới nhất, giao dịch ghim có ảnh / không ảnh / đã xóa mềm / tương lai), `widgetPhotoCandidates`, `observeMapPhotos` (có range, lọc type/account/category/note, và không range).
  - Kiểm tra `observeWidgetPhoto` phản ứng đúng khi tạo giao dịch mới có `occurred_at` lớn hơn thời điểm đăng ký Flow.
  - Đo số lần phát trước/sau `distinctUntilChanged` của cả 4 Flow sau khi ghi 1 giao dịch không liên quan (lùi 200 ngày, không có ảnh) ở chế độ `old` (`sqlAggregation = false`) và `new` (`sqlAggregation = true`), xuất CSV qua logcat tag `PerfTiming`.

### 1.4. `EXPLAIN QUERY PLAN` và đánh giá N7 (`QueryPlanTest`)
- **Thêm `app/src/androidTest/java/com/billlocket/app/perf/QueryPlanTest.kt`**:
  - `dumpExplainQueryPlans()`: seed 10.000 giao dịch trong DB in-memory (dùng `PerfDatasetGenerator` như `RepositoryQueryTimingTest`), chạy `EXPLAIN QUERY PLAN` cho: `legacy_listActive`, các biến thể `TransactionPageQuery.build` (`all`, `all_without_thumbnail`, `keyset_p2`, `search_fts`, `search_like`, `day`), `calendar_sql_totals`, `calendar_sql_thumbnails`, `widget_old_candidates`, `widget_new_photo_latest`, `widget_new_photo_by_id`, `widget_new_trigger`, `widget_new_latest_fallback`, `map_new_in_range`, `map_new_all`, và `thumbnail_subquery`. In ra logcat tag `PerfQueryPlan` dạng gọn dễ chép vào báo cáo.
  - `benchmarkThumbnailSubqueryN7()`: đo thời gian truy vấn `transactionDao.pageRows(...)` có subquery ảnh đại diện so với cùng truy vấn thay subquery bằng `NULL AS thumbnail_uri` ở **10.000 và 50.000 giao dịch** trên 4 kịch bản (`page(all,50)`, `page(all,200)`, `page(search_fts,200)`, `page(month,200)`), xuất median/P90/delta/% chênh lệch ra `PerfQueryPlan` và `PerfTiming`.

### 1.5. Unit test JVM
- **Thêm `app/src/test/java/com/billlocket/app/perf/PerfCountersTest.kt`**: kiểm tra `countEmissions` với `distinct = true/false`, `reset()`, và ánh xạ `MapPhotoRow.toMapPhoto`.

## 2. Quyết định kỹ thuật và lý do

1. **Dùng chung `PerfFlags.sqlAggregation` cho H4, H5, H7 và Insights `distinctUntilChanged`**:
   - Lý do: cờ `sqlAggregation` đã điều khiển Calendar SQL và Widget trong `WidgetCommon.kt`; gom toàn bộ nhóm 2/3 (truy vấn SQL chuyên dụng + lọc phát lại Flow) dưới cùng một cờ giúp tái lập chế độ cũ/mới bằng một công tắc trong `PerfControlActivity` và không làm phức tạp kịch bản đo Macrobenchmark (`--ez aggregation false/true`).
2. **Dùng trigger `MAX(rowid)` + truy vấn `LIMIT 1` cho `observeWidgetPhoto` thay vì truyền cố định `:nowEpochMillis` vào `@Query` Flow**:
   - Lý do: nếu truyền `clock.nowEpochMillis()` lúc gọi `observeWidgetPhoto()`, mọi giao dịch tạo mới sau thời điểm đăng ký đều có `occurred_at > now_cũ` nên sẽ bị ẩn vĩnh viễn trên widget. Trigger `MAX(rowid)` chỉ mất O(log N) để nhận tín hiệu từ Room, sau đó gọi `widgetPhotoCandidatesAtOrBefore(clock.nowEpochMillis(), 1)` với `now` mới nhất.
3. **Bỏ `, i.id` trong `ORDER BY` của `widgetPhotoCandidatesAtOrBefore` và `widgetPhotoById`**:
   - Lý do: bảng `transaction_images` đã có `UNIQUE INDEX (transaction_id, position)`, nên với mỗi `transaction_id`, cột `position` là duy nhất — thứ tự `i.position ASC` tương đương hoàn toàn `i.position ASC, i.id ASC` nhưng tránh SQLite phát sinh bước sắp xếp phụ cho phần `i.id`.
4. **Sửa 1 dòng trong `FinancialRepositories.kt` (`InsightsRepositoryImpl.observePeriod`)**:
   - Lý do: yêu cầu mục 3 chỉ định đếm trước/sau `distinctUntilChanged` cho cả 4 Flow (calendar, widget photo, map, insights period). Không có worker nào khác đụng tới `FinancialRepositories.kt`.
5. **Nhận định ban đầu về N7 (bảng ảnh đại diện tính sẵn — KHÔNG tạo bảng mới)**:
   - Theo cấu trúc index hiện tại, subquery `(SELECT i.content_uri FROM transaction_images i WHERE i.transaction_id = t.id ORDER BY i.position, i.id LIMIT 1)` chạy tối đa `limit + 1` lần (51 hoặc 201 lần) và mỗi lần tra cứu trực tiếp bằng `UNIQUE INDEX index_transaction_images_transaction_id_position (transaction_id, position)` với `LIMIT 1` — chi phí chỉ tăng theo O(log M), gần như không đổi giữa 10k và 50k giao dịch.
   - Tạo bảng/cột tính sẵn sẽ buộc nâng schema Room (v2 → v3), thêm trigger hoặc đồng bộ ảnh khi thêm/sửa/xóa/đổi thứ tự ảnh và tăng rủi ro lệch dữ liệu.
   - **Đề xuất cho lead**: chạy `QueryPlanTest.benchmarkThumbnailSubqueryN7`; nếu `delta_ms` ở 50k giao dịch nhỏ (dưới ~3–5 ms cho trang 50–200 dòng và `EXPLAIN QUERY PLAN` xác nhận dùng `index_transaction_images_transaction_id_position`), ghi kết luận **"Không cần tạo bảng ảnh đại diện tính sẵn (N7)"** vào báo cáo.

## 3. Khác biệt so với kế hoạch 21

- Không tạo bảng ảnh đại diện tính sẵn; giữ nguyên schema DB version 2 (phù hợp điều chỉnh N7 trong `docs/report/00-PLAN-REVIEW.md`).
- Bổ sung bộ đếm `PerfCounters` cho cả `InsightsRepositoryImpl.observePeriod` kèm `distinctUntilChanged()` sau `PerfFlags.sqlAggregation` để đủ 4 Flow chính của ứng dụng.
- Không sửa `TransactionPageQuery.kt`, Search UI, hay `build.gradle.kts` (thuộc phạm vi worker khác).

## 4. Lệnh kiểm tra đã chạy và kết quả

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-17'
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest
```

- **Kết quả**: **PASS** (`BUILD SUCCESSFUL in 13m 55s`, 77/77 tasks executed).
  - `:app:assembleDebug`: PASS (`app-debug.apk`, 71,358,814 bytes; Room KSP sinh `TransactionDao_Impl.kt` theo dõi đủ 3 bảng `transactions`, `transaction_images`, `categories` cho `observeWidgetPhotoTrigger`).
  - `:app:assembleDebugAndroidTest`: PASS (`app-debug-androidTest.apk`, 1,458,732 bytes; biên dịch sạch `FlowEmissionTest` và `QueryPlanTest`, không lỗi/cảnh báo).
  - `:app:testDebugUnitTest`: PASS (40 file kết quả XML, **277/277 tests pass**, 0 failures, 0 errors, bao gồm `PerfCountersTest`).

## 5. Lệnh cho lead chạy trên emulator / thiết bị

### 5.1. Chạy `FlowEmissionTest` (parity H4/H5/H7 + bộ đếm phát lại Flow S7)

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-17'
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
adb logcat -c
.\gradlew.bat :app:connectedDebugAndroidTest `
  -Pandroid.testInstrumentationRunnerArguments.class=com.billlocket.app.perf.FlowEmissionTest
adb logcat -d -v raw PerfTiming:I '*:S'
```

### 5.2. Chạy `QueryPlanTest` (`EXPLAIN QUERY PLAN` + thí nghiệm N7 ở 10k và 50k)

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-17'
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
adb logcat -c
.\gradlew.bat :app:connectedDebugAndroidTest `
  -Pandroid.testInstrumentationRunnerArguments.class=com.billlocket.app.perf.QueryPlanTest `
  -Pandroid.testInstrumentationRunnerArguments.perfSizes=10000,50000
adb logcat -d -v raw PerfQueryPlan:I '*:S'
```

_(Có thể chạy riêng từng test bằng `#dumpExplainQueryPlans` hoặc `#benchmarkThumbnailSubqueryN7` sau tên class.)_

## 6. Việc còn lại

- Lead chạy `FlowEmissionTest` và `QueryPlanTest` trên emulator/máy thật, thu thập logcat `PerfTiming` và `PerfQueryPlan` để đưa vào báo cáo và chốt quyết định N7.
- Lead chạy lại `CalendarFlowTest` và `RepositoryQueryTimingTest` để ghi nhận số liệu trước/sau của `widgetPhotoCandidates` (H5) cùng nhóm 2/3.
