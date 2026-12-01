# Khảo sát cơ hội tối ưu toàn ứng dụng BillLocket & đề xuất hướng nghiên cứu

> **Ngày khảo sát:** 01/12/2026 · **Mốc bảo vệ:** Thứ Sáu, 04/12/2026 (GV: ThS. Lê Bá Cường, lớp L03) · **Nhóm:** 3 thành viên.  
> **Phạm vi:** Rà soát chỉ đọc toàn bộ mã nguồn `app/src/main` và `app/src/perf`, đối chiếu với các tài liệu hiện có (`BAO-CAO.md`, `BAN-GIAO.md`, `KHAO-SAT-TONG-THE.md`, `GOP-Y-GIANG-VIEN.md`, `KICH-BAN-DEMO.md`, `HOI-DAP-VAN-DAP.md`, `docs/assets/perf/real-rmx3370/`).  
> **Nguyên tắc:** Không đề xuất lại các tối ưu đã hoàn thành; chỉ nêu vấn đề có bằng chứng `file:line`, có cách đo lặp trên máy thật **realme RMX3370 (Android 13, ColorOS)** và bám sát góp ý của giảng viên (*bức tranh tổng thể → vấn đề người dùng thấy → bằng chứng → đo lặp CŨ/MỚI có %*).

---

## 0. Lưu ý đo lường trên máy thật RMX3370 (ColorOS)

Vì ColorOS (`OplusHansManager`) đóng băng tiến trình instrumentation nên Macrobenchmark và `cmd package compile` không chạy được trên RMX3370. Với các cơ hội mới bên dưới, nhóm dùng bộ công cụ **chạy ổn định trên ColorOS**:

| Nhóm chỉ số | Công cụ đo trên RMX3370 | Ghi chú |
| --- | --- | --- |
| Độ trễ thao tác (truy vấn, mở màn, lưu, định vị, backup) | `PerfFlags` + `PerfStats` (Logcat/toast) và `RepositoryQueryTimingTest` (S8 qua `tools/perf-s8-device.sh`) | Chạy lặp ≥ 7–10 lần, báo trung vị, P90, min–max |
| Khung hình & jank (120 Hz, ngân sách 8,33 ms) | `adb shell dumpsys gfxinfo com.billlocket.app framestats reset` → thao tác 10 s → `dumpsys gfxinfo com.billlocket.app` | Thay thế `FrameTimingMetric` của Macrobenchmark |
| Bộ nhớ RAM / Native Heap | `PerfMemory.measureNative()` + `adb shell dumpsys meminfo com.billlocket.app` | Đọc Java Heap, Native Heap, Graphics, Total PSS |
| Pin, GPS radio & đánh thức nền | `adb shell dumpsys batterystats --reset` → thử nghiệm → `dumpsys batterystats`, `dumpsys location` | Không cần root, đo được thời gian bật GPS/wakelock |
| Số lần dựng lại Compose & phát lại Flow | `PerfCounters` (đếm trong app) + Android Studio Layout Inspector | Đếm chính xác số recomposition khi kéo/chạm |
| Khả năng tiếp cận (Accessibility) | Google Accessibility Scanner | Xuất danh sách lỗi vùng chạm `< 48 dp` và thiếu nhãn |

---

## 1. Điểm yếu & khoảng trống trong các phần đã làm

Các hạng mục dưới đây **đã làm trong 4 nhóm + topic chụp ảnh**, nhưng đọc mã cho thấy vẫn còn điểm hở dễ bị giảng viên chất vấn hoặc chưa tối ưu triệt để:

| Phần đã làm | Khoảng trống còn tồn tại (bằng chứng mã nguồn) | Mức ảnh hưởng |
| --- | --- | --- |
| **Độ trễ bấm "Lưu"** (Nhóm 3, S10) | Phép đo S10 chỉ đo `repository.create()` + đọc lại Home/widget. Luồng UI thật `TransactionEditorViewModel.save()` (`TransactionEditorViewModel.kt:452-485`) còn bị chặn bởi: (1) `widget.requestRefresh()` chạy tuần tự 4 Glance widget (`BillLocketWidget.kt:38-43`); (2) `EvaluateBudgetThresholds` chạy `budgetProgress()` **2 lần** + `observeFinancialVersion()` (`FinancialUseCases.kt:209-226`); (3) `promote()` tính lại SHA-256 lần 2 (`AndroidMediaStore.kt:146`). | **Cao** — độ trễ bấm Lưu thật lớn hơn nhiều số S10 nếu người dùng đặt widget. |
| **SQL `page()`** (`TransactionPageQuery.kt`) | Tối ưu tốt khi `range == null`. Nhưng khi có `range` rộng — như `TransactionEditorViewModel.kt:197` (`DateRange(0L, today)`) hoặc `TransactionSearchViewModel.kt:134-135` (`DateRange(Long.MIN_VALUE, end)`) — nhánh `if (range != null)` (`TransactionPageQuery.kt:36-40`) buộc SQLite chọn index ngày rồi vẫn phải `USE TEMP B-TREE FOR ORDER BY` trên cả 50k dòng chỉ để lấy `LIMIT 10`. | **Cao** — mở Editor hoặc lọc 1 đầu ngày ở 20k–50k vẫn chậm $O(N \log N)$. |
| **FTS4 tiếng Việt** (`Entities.kt`, `Daos.kt`) | Cột `transaction_id` đặt `notIndexed = ["transaction_id"]` (`Entities.kt:210`). Khi **Sửa** giao dịch (`Daos.kt:224` → `deleteSearch` ở `Daos.kt:183-184`), `DELETE FROM transaction_search WHERE transaction_id = ?` phải **quét toàn bảng FTS4** $O(N)$. Khi **Xóa vĩnh viễn** (`TransactionRepositoryImpl.kt:381-389`), không gọi `deleteSearch()` nên rác FTS4 tích lũy mãi. | **Trung bình** — Sửa giao dịch chậm dần theo $N$, bảng FTS phình dần. |
| **Khởi tạo trì hoãn** (`MainApplication.kt`) | Chỉ trì hoãn `AndroidPortableBackup` (đo trên RMX3370 không đổi). Thủ phạm thật trên luồng khởi động vẫn còn: `DatabaseInitializer.onOpen()` (`DatabaseInitializer.kt:24-28`) chạy **60 lệnh DDL/DML ngoài transaction** mỗi lần mở app, và `MainApplication.kt:63` gọi `MediaWorkScheduler.schedule(this)` đồng bộ trên Main Thread. | **Trung bình–Cao** — lý giải vì sao A2a → A2 không giảm TTFD. |
| **Chụp hóa đơn & Vị trí** (`CaptureExperience`, `ImageLocationFeature`) | (1) `CaptureExperience.kt:150-154` đưa `state.permission` vào key `DisposableEffect` → chuyển `UNKNOWN → GRANTED` làm unbind & bind CameraX **2 lần** mỗi khi mở màn chụp; (2) `ImageLocationFeature.kt:143-151` (`AndroidDeviceLocationPort`) dùng `.awaitAll()` nên dù Fused/Network xong trong < 1 s vẫn chặn đủ **12 s** giữ GPS chạy hết công suất; (3) chưa làm B1 (`ResolutionSelector`) và chưa thử ZSL. | **Cao** — ảnh hưởng trực tiếp tốc độ mở camera, độ trễ định vị trong nhà và pin. |
| **Dữ liệu đo máy thật** | S8 chạy trên bản `debug` + DB trong bộ nhớ; chưa có số frame P90 / heap giao diện trên máy thật do ColorOS chặn Macrobenchmark. Có thể bổ sung nhanh bằng `dumpsys gfxinfo framestats` và `dumpsys meminfo`. | **Trung bình** — dễ bị thầy hỏi về tính thực tế của số đo khung hình. |

---

## 2. Cơ hội tối ưu toàn ứng dụng (có bằng chứng mã nguồn)

### Bảng tổng hợp nhanh 13 cơ hội

| Mã | Mảng | Vấn đề chính | Có cờ `PerfFlags`? | Công sức | Rủi ro | Giá trị demo |
| --- | --- | --- | --- | --- | --- | --- |
| **O-1** | DB / SQL | Subquery ảnh bị vứt bỏ trong `dayTotals()` + tổng hợp thừa ở Tài khoản "Tất cả" & Thống kê | **Có** | 0,5–1 ngày | Rất thấp | **Rất cao** |
| **O-2** | Dựng hình / RAM | Bản đồ ảnh: bão recompose 120 Hz, chớp toàn bộ marker, Geocoder tuần tự không hủy | **Có** | 1–1,5 ngày | Thấp–TB | **Rất cao** |
| **O-3** | Pin / Độ trễ | `AndroidDeviceLocationPort` dùng `.awaitAll()` chặn 12 s & bật GPS hết công suất trong nhà | **Có** | 0,5 ngày | Thấp | **Rất cao** |
| **O-4** | Phản hồi thao tác | Bấm Lưu bị chặn bởi 4 Widget + 2× `budgetProgress`; mở Editor bị TEMP B-TREE 50k dòng; Sửa quét FTS | **Có** | 0,5–1 ngày | Thấp | **Rất cao** |
| **O-5** | CameraX / Khởi động | CameraX unbind→bind 2 lần khi mở màn chụp; thiếu `ResolutionSelector` (B1) & ZSL | **Có** | 0,5 ngày | Thấp–TB | **Cao** |
| **O-6** | Khởi động lạnh | `DatabaseInitializer.onOpen()` chạy 60 lệnh SQL mỗi lần mở + `WorkManager` chạy trên Main Thread | **Có** | 0,5 ngày | Rất thấp | **Cao** |
| **O-7** | I/O / RAM / Tin cậy | Backup: nén DEFLATE JPEG, giải nén & SHA-256 2 lần, OOM `data.json`, trần 1 GB, thiếu tiến trình | **Có** | 2–3 ngày *(bản gọn 1 ngày)* | Trung bình | **Cao** |
| **O-8** | Pin / DB | 3 Widget đánh thức mỗi 30 phút 24/7; `DayGalleryViewModel` truy vấn N+1 | **Có** *(N+1)* / Build *(XML)* | 0,5 ngày | Rất thấp | **Trung bình** |
| **O-9** | I/O Flash / UX | Ghi `SharedPreferences.commit()` (fsync) mỗi ký tự gõ ở Editor + rò rỉ nháp cũ | **Có** | 0,5 ngày | Thấp | **Trung bình** |
| **O-10** | Dung lượng / Tin cậy | Rò rỉ ảnh sau Xóa/Sửa & rác FTS; thiếu thumbnail 320 px; JPEG thay WebP; thừa 2 index | **Có** *(thumbnail/WebP)* | 1–2 ngày | Thấp–TB | **Trung bình** |
| **O-11** | Dựng hình / Dữ liệu | Detail dùng GoogleMap đầy đủ cho ô 86 dp; Recap vẽ biểu đồ giả + thiếu key; Canvas & Formatter cấp phát mỗi frame | **Có** *(Detail/Cache)* | 1 ngày | Thấp | **Cao** |
| **O-12** | AI cục bộ / RAM | ML Kit tạo mới & đóng model mỗi lần gợi ý; upload AI giải mã 2 bản sao Bitmap | **Có** | 0,5 ngày | Thấp | **Thấp–TB** |
| **O-13** | UX / Accessibility | Nút chết trên Bản đồ; nhãn lọc ngày mơ hồ; vỡ Light Mode; vùng chạm `< 48 dp` | Không (sửa lỗi) | 1–2 ngày | Thấp | **Trung bình** |

---

### Chi tiết từng cơ hội

#### O-1. Subquery ảnh thừa trong `dayTotals()` & truy vấn nặng ở Tài khoản / Thống kê
- **Vấn đề:** `ProjectionDao.dayTotals()` chạy correlated subquery tìm `representative_uri` cho từng ngày nhưng kết quả bị bỏ qua hoàn toàn. `AccountsViewModel` gọi toàn bộ `observePeriod()` (gồm cả phân bố danh mục và chuỗi ngày 100 năm ở tab "Tất cả") chỉ để lấy 3 số thu/chi/ròng. `StatisticsViewModel` luôn tải song song cả năm (365 ngày) ngay khi vừa mở màn hình. `AccountDao.observeAllBalances()` chưa có covering index và không có `distinctUntilChanged()`.
- **Bằng chứng code:**
  - `app/src/main/java/com/billlocket/app/data/local/dao/Daos.kt:595-611` (`dayTotals` chứa subquery `representative_uri` dòng 600-603); `Daos.kt:89-120` (`observeAllBalances`); `Daos.kt:593-594` (`observeFinancialVersion` chạy 3× `COUNT(*)`).
  - `app/src/main/java/com/billlocket/app/data/repository/FinancialRepositories.kt:40-68, 307, 326` (`observePeriod` bỏ qua `it.representativeUri`; các Flow tài khoản thiếu `distinctUntilChanged()`).
  - `app/src/main/java/com/billlocket/app/feature/finance/FinancialViewModels.kt:76-95` (`AccountPeriodTab.ALL` dùng `2000-01-01..2099-12-31`).
  - `app/src/main/java/com/billlocket/app/feature/insights/InsightsViewModels.kt:102-115` (tải `yearRange` ngay trong `init`).
- **Người dùng cảm thấy gì:** Mở tab Tài khoản rồi chọn "Tất cả" (hoặc mở Thống kê) ở dữ liệu nhiều năm (20k–50k) bị khựng/quay chờ lâu do SQLite chạy 365–5.400 subquery ảnh vô ích.
- **Cách tối ưu:** Xóa subquery `representative_uri` chết khỏi `dayTotals()`; tạo hàm gọn `observePeriodTotals()` cho `AccountsViewModel`; chỉ tải `yearlyTrend` khi chọn chế độ Năm (hoặc gom theo tháng trong SQL); thay `observeFinancialVersion()` bằng `MAX(rowid)` và thêm `distinctUntilChanged()`; thêm covering index `(deleted_at, account_id, type, amount_minor)` cho số dư tài khoản.  
  *Nguồn:* SQLite *Query Optimizer Overview* (Covering Indexes & Correlated Subqueries), Android Developers – *Room Query Performance*.
- **Cách đo CŨ vs MỚI trên RMX3370:** Đo bằng `RepositoryQueryTimingTest` (S8) cho `observePeriod(ALL)` / `observePeriod(YEAR)` / `observeAllBalances()` ở 1k–50k + toast `PerfStats` khi bấm tab "Tất cả" ở Tài khoản trên D2b (20k), đối chiếu `EXPLAIN QUERY PLAN`.
- **Cờ `PerfFlags`:** **Có** (cờ `insightsOptimized`, bật/tắt ngay trên cùng APK).
- **Công sức & Rủi ro:** **0,5–1 ngày**. Rủi ro **rất thấp** (phần bỏ subquery và tách `observePeriodTotals` không đụng schema DB).

#### O-2. Giật khung hình, chớp toàn bộ marker và bão Geocoder ở màn Bản đồ ảnh
- **Vấn đề:** (1) Đọc trực tiếp `cameraPositionState.position.zoom` trong composition làm toàn bộ `GoogleMap` và danh sách `Marker` dựng lại ở mọi khung hình kéo/zoom (120 Hz); (2) đổi ảnh đang chọn làm `produceState` đặt lại `value = fallbackMarkers` gây chớp toàn bộ marker rồi giải mã lại mọi cụm; (3) kéo bottom sheet đọc `sheetHeightAnim.value` trong `BoxWithConstraints` bọc cả `OpenPhotoMap` và đổi `.height()` gây relayout; (4) `resolveAddresses()` gọi Geocoder tuần tự cho mọi ảnh trong tháng, phát `_state.update` từng ảnh một (100 ảnh = 100 lần recompose), không hủy job khi đổi tháng, cache `ConcurrentHashMap` không giới hạn; (5) gom cụm cố định `0,01°` không theo zoom và cache marker 12 MB không xả khi `onTrimMemory`.
- **Bằng chứng code:**
  - `app/src/main/java/com/billlocket/app/feature/map/MapFeature.kt:330-341` (`resolveAddresses` không hủy, update mỗi ảnh); `366-380` (`clusterMapPhotos` cố định `0.01°`, `id` nối mọi `imageId`); `408` (đọc `zoom` trực tiếp); `410-425` (vẽ fallback trên main thread, reset `value = fallbackMarkers` dòng 418); `507-547` (`forEach` thiếu `key`, tạo `BitmapDescriptor` mỗi cụm); `869-880` (`sheetHeightAnim.value` + `.height()`).
  - `app/src/main/java/com/billlocket/app/feature/map/PhotoMarkerBitmapFactory.kt:28, 86` (cache 12 MB không trim, decode dư 512 px).
  - `app/src/main/java/com/billlocket/app/feature/location/AddressResolver.kt:42, 45` (`ConcurrentHashMap` vô hạn).
- **Người dùng cảm thấy gì:** Kéo/zoom bản đồ ở tháng nhiều ảnh bị rớt khung hình (giật trên màn 120 Hz); chạm 1 marker hoặc lướt thẻ bên dưới làm tất cả marker trên bản đồ nháy trắng; chuyển tháng liên tục vẫn tốn mạng/pin resolve địa chỉ tháng cũ.
- **Cách tối ưu:** Bọc `derivedStateOf { mapMarkerZoomTier(...) }` và `key(cluster.id)`; giữ `Map<String, BitmapDescriptor>` tăng dần theo từng cụm, chỉ cập nhật 2 marker đổi trạng thái `isSelected` (không reset `fallbackMarkers`); giải quyết địa chỉ lười (chỉ cho ảnh đang chọn + 2 ảnh kề trong carousel), hủy `resolveJob` khi đổi tháng, dùng `LruCache` trong `AddressResolver`; tách sheet kéo dùng `graphicsLayer { translationY }` khỏi scope `OpenPhotoMap`; điều chỉnh `cellDegrees` theo `zoomTier`.  
  *Nguồn:* Android Developers – *Jetpack Compose Performance: Defer reads & `derivedStateOf`*, *Compose Phases*.
- **Cách đo CŨ vs MỚI trên RMX3370:** Kéo/zoom bản đồ 10 s ở tháng có ≥ 50 ảnh: đo khung hình P50/P90/Janky frames bằng `adb shell dumpsys gfxinfo com.billlocket.app framestats reset`; đếm số lần recompose `OpenPhotoMap` bằng `PerfCounters` (hiện ngay toast/màn Perf); đếm số lời gọi `Geocoder` trong Logcat.
- **Cờ `PerfFlags`:** **Có** (cờ `mapOptimized` — demo cực trực quan bằng mắt thường: hết chớp marker, số recompose tụt mạnh).
- **Công sức & Rủi ro:** **1–1,5 ngày**. Rủi ro **thấp–trung bình** (cần test kỹ `MarkerState` trên `maps-compose 6.1.2`).

#### O-3. Chờ đủ 12 giây và đốt pin GPS do `.awaitAll()` trong `AndroidDeviceLocationPort`
- **Vấn đề:** Khi không có cache vị trí (< 10 phút), `AndroidDeviceLocationPort.current()` gọi đồng thời `FUSED`, `GPS`, `NETWORK` nhưng dùng `.awaitAll()` với timeout 12 giây cho từng provider. Trong nhà (quán ăn, siêu thị), GPS không bắt được vệ tinh nên dù `FUSED`/`NETWORK` đã trả tọa độ chuẩn trong ~300 ms, hàm vẫn **chặn đủ 12 giây** và giữ chip GPS chạy ở chế độ `minTime = 0 ms, minDistance = 0 m`! Vòng retry 8 lần ở màn chụp khuếch đại thêm lỗi này.
- **Bằng chứng code:**
  - `app/src/main/java/com/billlocket/app/feature/location/ImageLocationFeature.kt:84, 143-151` (`FRESH_REQUEST_TIMEOUT_PER_PROVIDER_MS = 12_000L` + `.awaitAll()`); `231` (`requestLocationUpdates(provider, 0L, 0f, ...)`).
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureViewModel.kt:677-685` (vòng lặp `SESSION_RETRY_ATTEMPTS = 8` gọi `deviceLocation.current()`).
- **Người dùng cảm thấy gì:** Bấm nút "Vị trí hiện tại" trên Bản đồ hoặc chụp hóa đơn trong nhà lần đầu phải chờ 12 giây mới thấy tọa độ dù Wi-Fi đã định vị xong từ giây thứ 1; máy ấm và hao pin nhanh khi chụp nhiều.
- **Cách tối ưu:** Đổi `.awaitAll()` sang **đua có ngưỡng (racing)**: mở kênh nhận kết quả đầu tiên đạt `accuracy <= 50 m` (trả ngay và `cancel()` mọi provider khác để tắt GPS radio tức thì), hoặc chờ thêm tối đa 1,5–2 s nếu kết quả đầu có sai số `50–100 m` để ưu tiên Fused/GPS rồi trả sớm; dùng `LocationManagerCompat.getCurrentLocation()` trên API 30+ thay cho `requestLocationUpdates(0, 0f)`.  
  *Nguồn:* Android Developers – *Optimize location for battery*, *LocationManagerCompat.getCurrentLocation*.
- **Cách đo CŨ vs MỚI trên RMX3370:** Tắt/bật lại Vị trí trong phòng học (có Wi-Fi, không có GPS), đo thời gian `deviceLocation.current()` qua `PerfStats` (10 lượt) và đo thời lượng mở GPS radio bằng `adb shell dumpsys location` + `dumpsys batterystats`.
- **Cờ `PerfFlags`:** **Có** (cờ `locationRaceOptimized` — demo ngay trong phòng học: CŨ ~12.000 ms, MỚI < 1.000 ms).
- **Công sức & Rủi ro:** **0,5 ngày**. Rủi ro **thấp** (giữ điều kiện `accuracy <= 50 m` khi trả ngay nên không giảm độ chính xác ngoài trời).

#### O-4. Nút "Lưu" bị chặn bởi 4 Widget & ngân sách chạy kép; mở Editor bị `TEMP B-TREE`; Sửa giao dịch quét FTS4
- **Vấn đề:** Luồng UI thật khi tạo/sửa giao dịch có 4 điểm nghẽn chưa xử lý: (1) `CreateTransactionWithMedia` & `UpdateTransactionWithMedia` gọi `suspend widget.requestRefresh()` chặn điều hướng trong khi `AndroidWidgetUpdatePort` chạy tuần tự 4 Glance widget (giải mã tới 10 ảnh + gọi `observePeriod`); (2) `EvaluateBudgetThresholds` chạy `budgetProgress()` 2 lần + `observeFinancialVersion()` 3× `COUNT(*)` dù tháng không có ngân sách; (3) mở Editor gọi `page(DateRange(0L, today), 10)` khiến `TransactionPageQuery` đi vào nhánh `range != null` → sắp xếp tạm toàn bộ 50k dòng trước khi `restoreDraft()` chạy (lỗi tương tự ở Tìm kiếm khi chọn 1 đầu ngày); (4) Sửa giao dịch gọi `DELETE FROM transaction_search WHERE transaction_id = ?` trên cột `notIndexed` → quét toàn bảng FTS4 $O(N)$.
- **Bằng chứng code:**
  - `app/src/main/java/com/billlocket/app/widget/BillLocketWidget.kt:38-43`; `app/src/main/java/com/billlocket/app/domain/usecase/FinancialUseCases.kt:76, 146, 209-226`.
  - `app/src/main/java/com/billlocket/app/feature/transaction/editor/TransactionEditorViewModel.kt:197, 203, 479`; `app/src/main/java/com/billlocket/app/data/repository/TransactionPageQuery.kt:35-43`.
  - `app/src/main/java/com/billlocket/app/feature/transaction/search/TransactionSearchViewModel.kt:134-135`.
  - `app/src/main/java/com/billlocket/app/data/local/dao/Daos.kt:183-184, 224` + `Entities.kt:210`; `AndroidMediaStore.kt:126, 146` (tính SHA-256 2 lần).
- **Người dùng cảm thấy gì:** Khi đã gắn widget lên màn hình chính, bấm "Lưu" mất hàng trăm ms đến > 1 s mới sang màn Chi tiết; bấm nút thêm/sửa giao dịch ở dữ liệu 20k–50k bị khựng trước khi hiện form.
- **Cách tối ưu:** (1) Chuyển `widget.requestRefresh()` và `evaluateBudgetThresholds()` sang background `ApplicationScope` (debounce 300 ms, không chặn điều hướng); (2) gộp `EvaluateBudgetThresholds` thành 1 lần đọc, thoát sớm nếu không có ngân sách; (3) ở `TransactionEditorViewModel` gọi `page(TransactionFilter(range = null), PageRequest(10))` (hoặc cho `TransactionPageQuery` dùng `+t.deleted_at IS NULL` khi `range` rộng > 180 ngày) để đi dọc `index_transactions_occurred_at_id` + dừng ở `LIMIT`; (4) tối ưu xóa/sửa FTS4 bằng ánh xạ `docid` (hoặc content-table FTS ở migration sau) và bỏ tính SHA-256 lặp lại trong `promote()`.  
  *Nguồn:* Android Developers – *App Responsiveness*, *Glance AppWidget Updates*, SQLite *FTS4 `docid`*.
- **Cách đo CŨ vs MỚI trên RMX3370:** Đặt 3 widget lên màn hình chính ở D2b (20k), đo `perf.save` (từ lúc bấm Lưu tới khi điều hướng) và `perf.editor_open` qua `PerfStats` (10 lần); đo `transactionDao.replace()` ở 1k–50k trong S8.
- **Cờ `PerfFlags`:** **Có** (gắn vào `PerfFlags` hiện có hoặc cờ `saveFlowOptimized`).
- **Công sức & Rủi ro:** **0,5–1 ngày** (chưa tính đổi schema FTS `docid`). Rủi ro **thấp** (dùng `ApplicationScope` đảm bảo widget vẫn cập nhật nếu đóng màn ngay).

#### O-5. CameraX unbind→bind 2 lần mỗi khi mở màn chụp & chưa áp dụng B1 (`ResolutionSelector`) / ZSL
- **Vấn đề:** `CaptureExperience` đưa `state.permission` vào danh sách key của `DisposableEffect`. Khi mở màn chụp (quyền đã cấp), frame 1 `state.permission = UNKNOWN` → `hasPermission = true` → gọi `bindToLifecycle()`; frame 2 `LaunchedEffect(Unit)` đổi thành `GRANTED` → `DisposableEffect` chạy `onDispose { unbind() }` phá phiên Camera2 vừa khởi tạo rồi gọi `bindToLifecycle()` lần 2! Ngoài ra `LifecycleCameraController` không tắt `IMAGE_ANALYSIS` thừa, chưa đặt `ResolutionSelector` (~2560 px, mục B1) nên vẫn chụp cảm biến 16–64 MP, và chưa thử `CAPTURE_MODE_ZERO_SHUTTER_LAG` cho phần 455 ms còn lại.
- **Bằng chứng code:**
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureExperience.kt:73, 87-92, 150-154`.
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureViewModel.kt:60`.
- **Người dùng cảm thấy gì:** Mở màn chụp camera nháy đen/chậm hiện khung ngắm; chụp nhiều hóa đơn liên tiếp ở bản MỚI vẫn còn độ trễ ~455 ms (vượt ngưỡng Doherty 400 ms) và tệp tạm 16 MP chiếm nhiều I/O.
- **Cách tối ưu:** Đổi key `DisposableEffect` thành `hasPermission: Boolean` (sửa 1 dòng, hết bind kép); gọi `controller.setEnabledUseCases(CameraController.IMAGE_CAPTURE)`; thêm `ResolutionSelector` chọn độ phân giải gần 2560 px; bật `CAPTURE_MODE_ZERO_SHUTTER_LAG` có điều kiện (`isZslSupported` và không bật flash).  
  *Nguồn:* Android Developers – *CameraX `ImageCapture` (ZSL & ResolutionSelector)*, *Jetpack Compose Side-effects*.
- **Cách đo CŨ vs MỚI trên RMX3370:** Đo thời gian từ `CaptureScreen` khởi tạo → `PreviewView.PreviewStreamState.STREAMING` (10 lần); chạy lại `tools/perf-capture-ux.ps1` đo `chụp→sẵn sàng`, kích thước tệp tạm, và native heap.
- **Cờ `PerfFlags`:** **Có** (nằm chung hoặc tách cạnh `PerfFlags.captureOptimized`).
- **Công sức & Rủi ro:** **0,5 ngày**. Rủi ro **thấp–trung bình** (sửa `DisposableEffect` rủi ro bằng 0; ZSL cần kiểm tra tương thích HAL ColorOS trên RMX3370).

#### O-6. Khởi động lạnh: 60 lệnh SQLite DDL/DML ngoài transaction trong `onOpen()` & `WorkManager` chạy trên Main Thread
- **Vấn đề:** Mỗi lần mở app, `DatabaseInitializer.onOpen()` chạy lại toàn bộ 14 câu `CREATE TRIGGER IF NOT EXISTS` và 46 câu `INSERT OR IGNORE` (60 câu lệnh rời rạc, không bọc transaction) trước khi truy vấn đầu tiên của Home hoàn tất. Đồng thời `MainApplication.onCreateTraced()` gọi đồng bộ `MediaWorkScheduler.schedule(this)` kéo `WorkManager` (mở SQLite `workdb` + IPC JobScheduler) ngay trên luồng chính.
- **Bằng chứng code:**
  - `app/src/main/java/com/billlocket/app/data/local/DatabaseInitializer.kt:24-28, 31-159`.
  - `app/src/main/java/com/billlocket/app/MainApplication.kt:63`; `app/src/main/java/com/billlocket/app/media/MediaReconciliationWorker.kt:40-45`.
- **Người dùng cảm thấy gì:** Kéo dài thời gian khởi động lạnh (TTID/TTFD), nhất là trên máy bộ nhớ flash chậm; đồng thời là nguyên nhân khiến kết quả đo A2 (`deferredStartup`) hiện chưa giảm so với A2a.
- **Cách tối ưu:** Chỉ chạy `installGuards()` + `seedDefaults()` trong `onCreate()` (hoặc kiểm tra 1 lần bằng flag/tổng số danh mục rồi bọc `beginTransaction()`); chuyển `MediaWorkScheduler.schedule()` sang coroutine `Dispatchers.IO` sau khi khung hình đầu đã vẽ (kết hợp tắt auto-init `WorkManagerInitializer` nếu cần).  
  *Nguồn:* Android Developers – *App Startup Time*, *WorkManager On-Demand Initialization*.
- **Cách đo CŨ vs MỚI trên RMX3370:** Dùng đúng `tools/perf-startup-amstart.ps1` (10 lần, bỏ lần 1) đo TTID/TTFD ở D2b + `PerfTrace` cho `db.onOpen` và `work.schedule`.
- **Cờ `PerfFlags`:** **Có** (mở rộng cờ `PerfFlags.deferredStartup`).
- **Công sức & Rủi ro:** **0,5 ngày**. Rủi ro **rất thấp** (lưu ý đảm bảo `seedDefaults` vẫn chạy sau khi backup import xóa trắng bảng).

#### O-7. Sao lưu & Khôi phục: nén DEFLATE vô ích cho JPEG, giải nén & SHA-256 kép, OOM `data.json`, trần 1 GB, thiếu tiến trình
- **Vấn đề:** (1) `export()` dùng `ZipEntry` chế độ `DEFLATED` mặc định nén lại hàng nghìn tệp `.jpg` vốn đã nén sẵn → tốn CPU gấp 3–10 lần; (2) `inspect()` giải nén toàn bộ ZIP hàng GB ra đĩa, `copyBounded()` tính SHA-256 rồi vứt bỏ, sau đó đọc lại toàn bộ tệp để tính SHA-256 lần 2, đọc toàn bộ `data.json` thành `String` + `JSONObject` DOM trên Java heap (dễ OOM ở 50k dòng), rồi xóa sạch — tới lúc bấm "Khôi phục" lại làm lại toàn bộ; (3) giới hạn cứng `MAX_ARCHIVE_BYTES = 1 GB` và `MAX_ENTRIES = 20_100` làm backup nhiều năm (3–12 GB) chắc chắn lỗi; (4) `databaseSchemaVersion` ghi cứng `1` dù DB là v2; biên dịch `Regex` mới ở từng dòng trong 50k dòng; (5) chạy trong `viewModelScope` (thoát màn là đứt) và chỉ có thanh loading vô định, nuốt mọi lỗi `Throwable`.
- **Bằng chứng code:**
  - `app/src/main/java/com/billlocket/app/backup/AndroidPortableBackup.kt:34-36, 70, 87, 102-105, 146-174, 208, 281, 288, 301-302`.
  - `app/src/main/java/com/billlocket/app/feature/settings/SettingsScreens.kt:209-236`.
- **Người dùng cảm thấy gì:** Sao lưu/khôi phục bộ dữ liệu nhiều năm cực lâu, máy nóng, không biết tiến độ, thoát màn hình là hỏng, hoặc thất bại vô cớ khi vượt 1 GB.
- **Cách tối ưu:** Dùng `ZipEntry.STORED` (size + CRC32) cho `media/*.jpg`; `inspect()` chỉ đọc `manifest.json` từ `ZipFile` (~1 ms); tính SHA-256 trong đúng 1 lượt ghi lúc giải nén; đọc `data.json` dạng streaming (`JsonReader`) + `SQLiteStatement`; biên dịch sẵn `Regex` hằng; nâng trần phù hợp bộ nhớ trống và báo mã lỗi rõ; đẩy export/import sang `WorkManager` (foreground) kèm tiến trình `x/y ảnh`.  
  *Nguồn:* Android Developers – *Long-running Workers*, *Streaming `android.util.JsonReader`*, Java `ZipOutputStream` / `STORED`.
- **Cách đo CŨ vs MỚI trên RMX3370:** Bộ thử 1.000 ảnh thật (~500 MB): đo thời gian `export()`, `inspect()`, `importReplace()`, Java heap đỉnh (`dumpsys meminfo`) và nhiệt độ pin (`dumpsys battery`).
- **Cờ `PerfFlags`:** **Có** (cờ `backupOptimized`).
- **Công sức & Rủi ro:** **2–3 ngày** cho bản hoàn chỉnh (hoặc **0,5–1 ngày** cho bản gọn: `STORED` + `inspect` chỉ đọc manifest + bỏ SHA-256 kép + thanh %). Rủi ro **trung bình** (liên quan toàn vẹn dữ liệu người dùng, cần test rollback kỹ).

#### O-8. Widget đánh thức mỗi 30 phút 24/7 (tốn pin) & `DayGalleryViewModel` dính truy vấn N+1
- **Vấn đề:** (1) Cả 3 widget đặt `updatePeriodMillis="1800000"` (30 phút = 48 lần đánh thức/ngày/widget) dù BillLocket chạy hoàn toàn offline và mọi thao tác ghi đã gọi `widget.requestRefresh()`. Mỗi lần dậy, `loadWeeklyRecapData` gọi cả `observeCalendarRange` lẫn `observePeriod` (4 SQL query) rồi lọc `exists()` trên toàn bộ danh sách trước khi `.take(5)` và giải mã 5 ảnh; (2) `DayGalleryViewModel.load()` lặp từng giao dịch có ảnh trong ngày gọi `transactions.observe(item.id).firstOrNull()` — mẫu lỗi **N+1 query** điển hình (20 giao dịch → 41 SQL query + 20 lần đăng ký/hủy Room Flow).
- **Bằng chứng code:**
  - `app/src/main/res/xml/widget_latest_transaction_info.xml:10`, `widget_today_recap_info.xml:10`, `widget_weekly_recap_info.xml:10`.
  - `app/src/main/java/com/billlocket/app/widget/WidgetCommon.kt:327-328, 359-384`.
  - `app/src/main/java/com/billlocket/app/feature/home/HomeViewModel.kt:259-266`.
- **Người dùng cảm thấy gì:** Hao pin nền âm thầm khi đặt widget trên màn hình chính; mở "Kỷ niệm" của ngày nhiều hóa đơn bị trễ tuyến tính theo số giao dịch.
- **Cách tối ưu:** Đổi `updatePeriodMillis="0"` và đặt 1 lịch `WorkManager`/Alarm vào **00:00 mỗi ngày** (giảm ~98% lần đánh thức nền); sửa `WidgetCommon` dùng `asSequence().filter(...).take(n)` và 1 query SQL tổng hợp nhẹ; thay vòng N+1 trong `DayGalleryViewModel` bằng 1 query lấy toàn bộ ảnh theo `local_date_epoch_day`.  
  *Nguồn:* Android Developers – *App Widgets: Best practices for battery*, *Optimize for Doze*.
- **Cách đo CŨ vs MỚI trên RMX3370:** Đo wakeup/CPU widget trong 2 giờ qua `adb shell dumpsys batterystats` (so sánh build `before` vs `benchmark`); đo `DayGalleryViewModel.load()` trên ngày có 20 giao dịch có ảnh qua `PerfStats`.
- **Cờ `PerfFlags`:** **Có** cho `DayGallery` N+1 & query widget; XML `updatePeriodMillis` so bằng 2 biến thể build (`before` vs `benchmark`).
- **Công sức & Rủi ro:** **0,5 ngày**. Rủi ro **rất thấp**.

#### O-9. Ghi `SharedPreferences.commit()` đồng bộ (fsync) trên mỗi ký tự gõ ở màn Nhập giao dịch
- **Vấn đề:** Mỗi lần nhập 1 chữ số tiền hoặc 1 ký tự ghi chú, `TransactionEditorViewModel` gọi `mutate` → `drafts.save()` không debounce. Bên dưới, `SharedPreferencesTransactionDraftStore` tuần tự hóa toàn bộ JSON nháp và gọi `.commit()` (ghi lại toàn bộ tệp XML SharedPreferences + `fsync()` vào bộ nhớ flash) trên từng ký tự! Đồng thời không có cơ chế dọn các key `transaction_draft.*` mồ côi khi app crash/kill.
- **Bằng chứng code:**
  - `app/src/main/java/com/billlocket/app/feature/transaction/editor/TransactionEditorViewModel.kt:296, 318, 526-547`.
  - `app/src/main/java/com/billlocket/app/feature/transaction/draft/SharedPreferencesTransactionDraftStore.kt:29-33, 61, 81`.
- **Người dùng cảm thấy gì:** Gõ ghi chú 40 ký tự phát sinh 40 lượt ghi đĩa đồng bộ; trên máy flash chậm có thể khựng gõ phím; file SharedPreferences chứa cài đặt chung ngày càng phình to làm chậm cả lúc khởi động app.
- **Cách tối ưu:** Debounce lưu nháp 400 ms (flush ngay khi `Save`, chuyển sang `Capture`/`ImageLocation`, hoặc `onCleared`); tách riêng file `SharedPreferences` cho nháp (không chung với cài đặt chính), chuyển sang `.apply()` (hoặc lưu Room/file riêng); dọn nháp quá 7 ngày trong `MediaReconciliationWorker`.  
  *Nguồn:* Android Developers – *SharedPreferences `apply()` vs `commit()`*, *StrictMode*.
- **Cách đo CŨ vs MỚI trên RMX3370:** Gõ chuỗi 30 ký tự vào ghi chú, đếm số lượt ghi đĩa qua `PerfCounters` (30 → 1–2 lần) và đo tổng thời gian I/O trong Logcat.
- **Cờ `PerfFlags`:** **Có** (cờ `draftDebounceOptimized`).
- **Công sức & Rủi ro:** **0,5 ngày**. Rủi ro **thấp**.

#### O-10. Rò rỉ ảnh sau khi Sửa/Xóa giao dịch, thiếu thumbnail 320 px, nén JPEG nặng & thừa 2 index
- **Vấn đề:** (1) Khi Xóa giao dịch, `FinalizeTransactionDeletion` chỉ chạy khi snackbar Undo tự tắt (`TransactionDetailScreen.kt:89`); nếu người dùng bấm Back hoặc đóng app ngay, bản ghi ở trạng thái `deleted_at != null` mãi mãi và `allImageUris()` không lọc `deleted_at IS NULL` khiến `reconcile()` bảo vệ vĩnh viễn ảnh đã xóa; (2) khi Sửa xóa bớt ảnh, `UpdateTransactionWithMedia` không xóa file cũ ngay; `purgeDeleted()` không xóa bản ghi FTS4; (3) thư mục `thumbnailRoot` tạo sẵn nhưng không dùng — mọi ô lịch Home, danh sách Tìm kiếm, lưới Recap, Widget đều phải mở và giải mã ảnh JPEG gốc 2560 px (~0,5–1,5 MB); (4) `MediaCompressionPolicy` luôn lưu JPEG 88 thay vì WebP lossy (tiết kiệm 25–35% dung lượng đĩa); (5) thừa 2 index trùng tiền tố (`transaction_images.transaction_id` và `budget_threshold_events.budget_id`), và Coil `DiskCache` 512 MB cấu hình dư thừa cho app chỉ đọc ảnh cục bộ.
- **Bằng chứng code:**
  - `app/src/main/java/com/billlocket/app/feature/transaction/detail/TransactionDetailScreen.kt:82-90`; `Daos.kt:189-190`; `FinancialUseCases.kt:139-148`; `TransactionRepositoryImpl.kt:381-389`.
  - `app/src/main/java/com/billlocket/app/media/AndroidMediaStore.kt:102, 124, 437`; `MainApplication.kt:53-58`.
  - `app/src/main/java/com/billlocket/app/data/local/entity/Entities.kt:101, 103, 193, 202`.
- **Người dùng cảm thấy gì:** Bộ nhớ trong tăng âm thầm ngay cả khi đã xóa giao dịch (rủi ro cạn bộ nhớ sau 3–6 năm); lướt lưới nhiều ảnh (Home, Recap) tải ảnh chậm hơn mức cần thiết do phải giải mã JPEG 2560 px.
- **Cách tối ưu:** Bổ sung bước dọn giao dịch soft-deleted quá hạn (> 1 giờ) vào `MediaReconciliationWorker` + sửa `allImageUris()` lọc `deleted_at IS NULL` + gọi `deleteSearch()` trong `purgeDeleted()`; sinh thêm thumbnail 320 px (~15–25 KB) lưu cạnh ảnh gốc để Home/Search/Recap/Widget đọc tức thì; cân nhắc nén `WEBP_LOSSY` (quality 82–85 trên API 30+); xóa 2 index trùng tiền tố ở migration kế tiếp.  
  *Nguồn:* Android Developers – *Create WebP images*, *Loading Large Bitmaps Efficiently*, SQLite Index Docs.
- **Cách đo CŨ vs MỚI trên RMX3370:** So tổng dung lượng 50 ảnh hóa đơn thật (JPEG 88 vs WebP 82); đo thời gian decode & `dumpsys meminfo` (Native/PSS) khi cuộn 12 tháng Home + Recap gallery (gốc 2560 px vs thumbnail 320 px).
- **Cờ `PerfFlags`:** **Có** (cho nhánh đọc thumbnail vs gốc và WebP vs JPEG).
- **Công sức & Rủi ro:** **1–2 ngày**. Rủi ro **thấp–trung bình** (cần cập nhật `OwnedMediaContentProvider` & đảm bảo tương thích backup).

#### O-11. Dựng hình thừa ở Chi tiết giao dịch (GoogleMap 86 dp), Recap tháng (biểu đồ giả + thiếu key), `DayGallery`, Biểu đồ Thống kê & `BillLocketFormatters`
- **Vấn đề:** Cụm vấn đề dựng hình/bộ nhớ/dữ liệu trên các màn xem lại:
  1. `TransactionDetailScreen` khởi tạo 1 `GoogleMap` tương tác đầy đủ (OpenGL surface, ~30–60 MB RAM, 150–400 ms) chỉ cho hộp preview tĩnh 86 dp — và không cập nhật tọa độ khi đổi ảnh vì thiếu key cho `rememberCameraPositionState`/`rememberMarkerState`.
  2. `MonthlyRecapScreen` dùng **công thức giả `((day * 7) % 11 + 2) / 13f`** vẽ biểu đồ chi tiêu ngày; in cứng chữ `"MM/2026"`; `RecapGalleryPage` gọi `chunked(2)` không `remember` và `items(rows)` **thiếu `key`**; `RecapLocationPage` nhúng `GoogleMap` không `remember` `MapProperties`/`MapUiSettings`, vẽ tất cả marker không gom cụm trong `HorizontalPager`; `MonthlyRecapViewModel` chạy `buildMonthlyRecap()` trên Main Thread và `observeRecapTransactions` không có `distinctUntilChanged()`.
  3. `DayGalleryScreen` đọc `pagerState.currentPageOffsetFraction` trực tiếp trong composition thay vì trong `graphicsLayer {}` → recompose mỗi khung hình khi vuốt.
  4. Biểu đồ cột Thống kê gọi `textMeasurer.measure()` và cấp phát `PathEffect.dashPathEffect()` trong `Canvas` draw block ở mỗi khung hình kéo ngón tay.
  5. `BillLocketFormatters` tạo mới `NumberFormat.getNumberInstance(locale)` và `DateTimeFormatter.ofPattern(...)` trên mọi lần gọi (mọi dòng danh sách / mọi frame) → tăng rác bộ nhớ và GC.
- **Bằng chứng code:**
  - `app/src/main/java/com/billlocket/app/feature/transaction/detail/TransactionDetailScreen.kt:310-362`.
  - `app/src/main/java/com/billlocket/app/feature/recap/MonthlyRecapScreen.kt:863, 930, 1128-1155, 1302-1303, 1419`; `MonthlyRecapViewModel.kt:89-95`; `TransactionRepositoryImpl.kt:112-129`.
  - `app/src/main/java/com/billlocket/app/feature/home/HomeExperience.kt:572`.
  - `app/src/main/java/com/billlocket/app/feature/insights/InsightsScreens.kt:1096-1210` (và dòng 1078/1090 `coerceIn(0, items.size - 1)` có thể crash nếu `items` rỗng).
  - `app/src/main/java/com/billlocket/app/locale/BillLocketFormatters.kt:67, 101, 116, 129, 144-167, 235-276`.
- **Người dùng cảm thấy gì:** Mở Chi tiết giao dịch bị nháy đen/trễ và tốn RAM; vuốt ảnh hoặc kéo xem cột Thống kê kém mượt ở 120 Hz; biểu đồ ngày trong Recap sai lệch so với chi tiêu thật.
- **Cách tối ưu:** Chuyển mini-map Detail sang Google Maps **Lite Mode** (`GoogleMapOptions().liteMode(true)`) + key theo `primaryLocation`; thay biểu đồ giả Recap bằng `insights.trend` thật, thêm `key` cho `RecapGalleryPage`, `remember` cho `MapProperties` và đẩy `buildMonthlyRecap` sang `Dispatchers.Default`; defer đọc `currentPageOffsetFraction` vào `graphicsLayer {}`; cache `TextLayoutResult` & `PathEffect` bằng `remember` ngoài `Canvas`; cache `DateTimeFormatter` (bất biến, thread-safe) và `ThreadLocal<NumberFormat>` trong `BillLocketFormatters`.  
  *Nguồn:* Google Maps SDK – *Lite Mode*, Android Developers – *Compose Phases & Defer Reads*, *Graphics Performance*.
- **Cách đo CŨ vs MỚI trên RMX3370:** Mở Detail đo RAM (`dumpsys meminfo` Graphics/PSS) và độ trễ vẽ đầu tiên; kéo biểu đồ Thống kê & vuốt DayGallery 10 s đo bằng `dumpsys gfxinfo framestats`; benchmark vòng lặp 10.000 lần format trong unit/S8 test cho `BillLocketFormatters`.
- **Cờ `PerfFlags`:** **Có** (cho Detail Lite Mode & Formatter cache).
- **Công sức & Rủi ro:** **1 ngày**. Rủi ro **thấp**.

#### O-12. Nạp lại model ML Kit mỗi lần phân tích ảnh & giải mã trùng khi gửi ảnh AI
- **Vấn đề:** `AndroidMlKitImageCategorySuggestionEngine.suggest()` tạo mới `ImageLabeling.getClient(...)` (nạp model TFLite) rồi gọi `labeler.close()` ngay sau mỗi ảnh, và không đăng ký `continuation.invokeOnCancellation` để hủy/giải phóng Bitmap khi người dùng rời Editor sớm. Ngoài ra `RemoteReceiptAssistant.prepareUpload()` mở stream 3 lần và tạo 2 bản sao Bitmap tới 2048 px dù ảnh đã chuẩn hóa sẵn. *(Ghi chú phụ: phụ thuộc `mlkit:image-labeling` dạng bundled kéo ~15–25 MB `.so` 4 ABI làm APK sau R8 vẫn ~47 MiB; nhưng theo góp ý thầy cho Nhóm 3, chỉ coi giảm APK là số phụ nếu chuyển sang unbundled Play Services).*
- **Bằng chứng code:**
  - `app/src/main/java/com/billlocket/app/feature/transaction/ai/AndroidMlKitImageCategorySuggestionEngine.kt:39-47, 160-214`.
  - `app/src/main/java/com/billlocket/app/feature/transaction/ai/remote/RemoteReceiptAssistant.kt:97-126`.
  - `app/build.gradle.kts:151`; `gradle/libs.versions.toml:78`.
- **Người dùng cảm thấy gì:** Mỗi lần chụp hóa đơn sang Editor phải chờ model ML Kit nạp lại từ đầu (~200–500 ms + vọt RAM native); thoát sớm khi đang phân tích vẫn giữ Bitmap trong bộ nhớ.
- **Cách tối ưu:** Tái sử dụng 1 thực thể `ImageLabeler` (lazy singleton kết hợp `Mutex`, đóng khi `onTrimMemory`) + thêm `invokeOnCancellation`; dùng `ImageDecoder.setTargetSize` trong `RemoteReceiptAssistant.prepareUpload()`.  
  *Nguồn:* Google ML Kit – *Image Labeling Performance Tips*, Android Developers – *Manage Bitmap Memory*.
- **Cách đo CŨ vs MỚI trên RMX3370:** Đo thời gian `suggest()` lần 2–10 và đỉnh native heap (`PerfMemory.measureNative`) khi chuyển nhanh qua 5 ảnh trong Editor.
- **Cờ `PerfFlags`:** **Có**.
- **Công sức & Rủi ro:** **0,5 ngày**. Rủi ro **thấp**.

#### O-13. Trải nghiệm người dùng (UX), Giao diện Sáng (Light Mode) & Khả năng tiếp cận (Accessibility)
- **Vấn đề:**
  1. **Nút chết / nhãn mơ hồ:** Trên Bản đồ, tiêu đề tháng có mũi tên `KeyboardArrowDown` và nút `CalendarMonth` đều không có `onClick`; trong Tìm kiếm, cả 2 nút "Từ ngày" và "Đến ngày" đều hiện nhãn `"Tất cả"`, thiếu nút `X` xóa từ khóa, dòng kết quả **không hiển thị ngày giao dịch**, và chọn `start > end` bị âm thầm bỏ lọc; banner Recap ở Home đếm số ảnh bị cắt ở mức 4 ảnh/ngày; `AccountDetailScreen` hiện `CircularProgressIndicator` toàn màn thay vì skeleton.
  2. **Vỡ chế độ Sáng (Light Mode):** Cài đặt cho chọn `ThemeMode.LIGHT`, nhưng các màn Bản đồ, Recap, Chi tiết, Editor, DayGallery, Thống kê và `EdgeToEdge` cứng màu tối (`0xFF0F0E0C`, `Color.White`) → bật Sáng bị loang lổ.
  3. **Accessibility:** Nhiều nút bấm nhỏ hơn ngưỡng tối thiểu **48×48 dp** (24–38 dp trên Map, Home, Recap, Editor); nhiều ảnh thiếu `contentDescription` mô tả giao dịch; `PermissionRow` trong Cài đặt không cập nhật khi quay lại từ Cài đặt hệ thống; từ Home bấm nút giữa BottomBar luôn mở Camera kể cả khi chỉ muốn ghi nhanh không ảnh.
- **Bằng chứng code:**
  - `app/src/main/java/com/billlocket/app/feature/map/MapFeature.kt:787, 1056, 1065-1111, 1284, 1497`.
  - `app/src/main/java/com/billlocket/app/feature/transaction/search/TransactionSearchScreen.kt:94-102, 148-153, 248-252`; `TransactionSearchViewModel.kt:133`.
  - `app/src/main/java/com/billlocket/app/feature/home/HomeExperience.kt:91, 241, 244, 477, 786`; `MonthlyRecapScreen.kt:71, 257, 273, 325`.
  - `app/src/main/java/com/billlocket/app/feature/settings/SettingsScreens.kt:143, 195-199`; `EdgeToEdge.kt:20`; `FinancialScreens.kt:946`; `Navigation.kt:81`.
- **Người dùng cảm thấy gì:** Bấm nút lịch/tháng trên Bản đồ không phản hồi; tìm hóa đơn cũ không biết thuộc ngày nào; khó bấm chính xác các nút 24–34 dp; bật chế độ Sáng bị lỗi hiển thị.
- **Cách tối ưu:** Gắn hành động hoặc bỏ mũi tên/icon thừa trên Bản đồ; sửa nhãn "Từ ngày / Đến ngày", thêm ngày giao dịch & nút `X` trên Tìm kiếm; dùng `Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)` cho mọi nút; chuẩn hóa màu theo `MaterialTheme.colorScheme` (hoặc khóa chỉ Dark Mode cho tới khi hoàn thiện Light Mode); thêm `LifecycleEventObserver(ON_RESUME)` cho `PermissionRow`.  
  *Nguồn:* Android Developers – *Make apps more accessible (48dp touch targets)*, Material Design 3.
- **Cách đo CŨ vs MỚI trên RMX3370:** Quét bằng **Google Accessibility Scanner** đếm tổng số cảnh báo trước/sau trên 6 màn chính; đo số bước chạm (tap count) cho luồng ghi nhanh không ảnh.
- **Cờ `PerfFlags`:** Không cần cờ (là sửa lỗi UX/Accessibility).
- **Công sức & Rủi ro:** **1–2 ngày** cho UX + Accessibility cơ bản (~2–3 ngày riêng nếu làm đầy đủ Light Mode). Rủi ro **thấp**.

---

## 3. Đề xuất 5 tính năng mới có "bài toán tối ưu" rõ để nghiên cứu

Các đề xuất dưới đây **không trùng** với phần đã cài đặt (FTS4, AI server Qwen trong `docs/06-ky-thuat/19–20`, ML Kit Image Labeling) và đều có **bài toán tối ưu hiệu năng/pin/bộ nhớ/dung lượng** rõ ràng để thực nghiệm và vẽ đồ thị:

| Mã | Tính năng mới | Bài toán tối ưu cốt lõi | Cách đo trên máy thật (RMX3370) | Công sức |
| --- | --- | --- | --- | --- |
| **F-1** | **OCR hóa đơn hoàn toàn trên máy (On-Device Receipt OCR)** *(ML Kit Text Recognition v2 unbundled + parser tọa độ)* | Cân bằng **độ trễ (< 600 ms)**, **đỉnh native RAM (< 60 MB)** và **độ chính xác đọc tổng tiền VND** (tránh nhầm SĐT, MST, tiền thối) theo độ phân giải ảnh đầu vào (1024 / 1600 / 2560 px); chạy gối đầu (*pipeline overlap*) ngay lúc chuẩn hóa ảnh ở màn Chụp để sang Editor có kết quả tức thì (0 ms chờ). | Bộ 30–50 ảnh hóa đơn thật: vẽ đường cong Pareto *Độ chính xác vs Thời gian suy luận (P50/P90) & Native Heap* theo từng mức phân giải; đo nhiệt độ khi chạy 10 ảnh liên tiếp. | **3–5 ngày** |
| **F-2** | **Gợi ý danh mục & ghi chú cá nhân hóa trên máy theo vị trí + thói quen** *(Hybrid Spatial-Temporal Classifier)* | Gợi ý quán quen/danh mục từ lịch sử 10k–50k giao dịch dựa trên cụm tọa độ (Geohash ~100 m), khung giờ và tần suất suy giảm theo thời gian — giữ độ trễ gợi ý **≤ 10 ms** và **RAM < 2 MB** bằng bảng tóm tắt/index không gian thay vì duyệt lịch sử $O(N)$ trong Kotlin. | Replay 80% lịch sử cũ → kiểm thử 20% mới: đo **Hit@1 / Hit@3**, thời gian truy vấn gợi ý ở 1k / 10k / 50k, và mức giảm số lần chạm khi nhập giao dịch. | **2–3 ngày** |
| **F-3** | **Nén ảnh phân tầng theo tuổi dữ liệu & quản lý dung lượng thông minh** *(Tiered Storage Archiver)* | Giải quyết hạn chế lớn nhất của BillLocket (~12 GB sau 6 năm): giữ nguyên 2560 px cho ảnh mới (< 3 tháng), tự động sinh thumbnail 320 px và nén lại ảnh cũ (> 6 tháng) sang 1600 px WebP lossy bằng `WorkManager` ràng buộc sạc + máy rảnh (`requiresCharging`, `requiresDeviceIdle`), chạy theo lô 50 ảnh có checkpoint để không nóng máy / không tụt pin. | Bộ 100–500 ảnh hóa đơn thật: đo dung lượng đĩa trước/sau (% giảm), chỉ số chất lượng ảnh **PSNR/SSIM** (còn đọc rõ số tiền không), tốc độ tải lưới ảnh, và năng lượng/nhiệt độ (`dumpsys batterystats`, `thermalservice`). | **2–3 ngày** |
| **F-4** | **Bản đồ Offline & Gom cụm không gian theo vùng nhìn** *(Viewport Spatial Query + Adaptive Clustering)* | Khắc phục mâu thuẫn "app offline nhưng bản đồ cần mạng": dùng bản đồ vector/tile cache cục bộ (MapLibre/MBTiles có giới hạn LRU) kết hợp truy vấn SQLite theo **Bounding Box** (`WHERE latitude BETWEEN ... AND longitude BETWEEN ...` tận dụng index `(latitude, longitude)` có sẵn ở `Entities.kt:104`) + gom cụm Quadtree theo zoom trên `Dispatchers.Default` → hiển thị mượt 10.000+ điểm ảnh chế độ "Tất cả" ở 120 Hz. | Kéo/zoom bản đồ "Tất cả thời gian" (~6.000 ảnh có tọa độ ở D2b) trong chế độ máy bay: đo frame P90 (`dumpsys gfxinfo`), thời gian gom cụm (ms) và RAM (`dumpsys meminfo`). | **4–6 ngày** *(chỉ Spatial + Clustering trên Google Maps: 1–2 ngày)* |
| **F-5** | **Sao lưu tăng dần (Incremental Delta Backup) tiết kiệm pin & I/O** | Thay vì mỗi lần sao lưu lại nén hàng GB toàn bộ ảnh cũ, dùng bảng manifest nội dung theo SHA-256 chỉ đóng gói ảnh mới thêm + delta DB nén gọn; gom lô I/O chạy qua `WorkManager` lúc cắm sạc để giảm ghi flash, thời gian và năng lượng. | Trên kho 2.000 ảnh, thêm 50 giao dịch mới rồi đo sao lưu toàn phần vs tăng dần: thời gian (s), lượng MB ghi ra đĩa (kỳ vọng giảm > 95%), năng lượng (`dumpsys batterystats`) và kiểm chứng khôi phục 100%. | **4–5 ngày** |

---

## 4. Xếp hạng tổng & Lộ trình hành động (Trước thứ Sáu 04/12 vs Hướng phát triển)

Hiện báo cáo đã đạt **39 trang** (ngưỡng đẹp ≤ 42 trang), đã có đủ số đo máy thật cho 3 trụ chính và chỉ còn **3 ngày** (01/12 → 04/12) để chốt code, đo lại, sinh Word/PDF/slide và tập dượt vấn đáp 44 câu. Do đó cần ưu tiên **giá trị demo/điểm cao nhất, rủi ro thấp nhất, KHÔNG đổi schema DB**.

### Bảng xếp hạng ưu tiên

| Hạng | Mục | Nhóm thời điểm | Lý do chọn / hoãn | Công sức |
| --- | --- | --- | --- | --- |
| **1** | **O-2** (Bản đồ mượt: `derivedStateOf`, bỏ chớp marker, hủy/lazy Geocoder) | **A — Nên làm trước thứ Sáu** *(nếu muốn thêm 1 mảng "Dựng hình" mạnh)* | Lấp đúng lỗ hổng "nghi vấn chưa đo" ở `BAN-GIAO.md §6.8` & câu 37 vấn đáp; đối trọng trực tiếp với bài React re-render của Nhóm 2; demo bật/tắt `PerfFlags` cực trực quan + đo được trên ColorOS qua `dumpsys gfxinfo`. | 1–1,5 ngày |
| **2** | **O-3** (Đua định vị hủy sớm GPS 12 s → < 1 s) + **O-5 phần nhanh** (sửa `DisposableEffect` bind CameraX 2 lần) | **A — Nên làm trước thứ Sáu** | Công sức nhỏ, rủi ro thấp, tăng tốc ngay **Đoạn 4 demo chụp ảnh trong phòng học** (vị trí lên tức thì thay vì chờ 12 s) và bổ sung điểm sáng về **Pin/Năng lượng** khi thầy hỏi về bức tranh tổng thể. | 0,5–1 ngày |
| **3** | **O-1** (Bỏ subquery `representative_uri` thừa ở `dayTotals()` + tách `observePeriodTotals`) + **O-4 phần nhẹ** (bỏ `widget.requestRefresh()` chặn nút Lưu, sửa `DateRange(0L, today)` ở Editor, gộp `EvaluateBudgetThresholds`) | **A — Nên làm trước thứ Sáu** | Không đổi schema DB, sửa gọn trong ngày, giúp luồng **bấm Lưu**, **mở Editor**, **Tài khoản "Tất cả"** và **Thống kê** thực sự nhanh như cam kết của đề tài; bật/tắt được qua `PerfFlags`. | 1 ngày |
| **4** | **O-6** (Bỏ 60 lệnh lặp lại trong `DatabaseInitializer.onOpen()` + hoãn `WorkManager`) | **A — Nên làm trước thứ Sáu** *(nếu muốn có số thật cho khởi tạo trì hoãn)* | Sửa gọn, rủi ro rất thấp; có thể biến kết quả âm của `deferredStartup` (A2a → A2) thành mức giảm TTFD đo được trên RMX3370 bằng script có sẵn `perf-startup-amstart.ps1`. | 0,5 ngày |
| **5** | **Vá lỗi hiển thị Recap** (biểu đồ giả `MonthlyRecapScreen.kt:863` và `"MM/..."` dòng 1419) | **A — Nên sửa nhanh** *(1–2 giờ)* | Tránh rủi ro bị phát hiện biểu đồ giả nếu thầy yêu cầu bấm thử màn Recap lúc demo. | 0,2 ngày |
| **6** | **O-8** (Widget `updatePeriodMillis="0"` + sửa N+1 `DayGallery`) | **B — Làm nếu dư thời gian** | Nhanh, an toàn, có thêm bằng chứng tối ưu pin nền và N+1; nhưng khó trình diễn trực tiếp trong 5 phút demo. | 0,5 ngày |
| **7** | **O-9** (Debounce lưu nháp Editor) & **O-11** (Lite Mode mini-map Detail + cache Formatter/Canvas) & **O-12** (tái dùng ML Kit) | **B — Làm nếu dư thời gian** | Tốt cho chất lượng tổng thể và điểm sâu khi vấn đáp, nhưng tác động trực quan lúc demo thấp hơn Nhóm A. | 1–1,5 ngày |
| **8** | **O-13** (Nút chết Map, nhãn Tìm kiếm, Accessibility 48 dp) | **B — Làm phần nhỏ / C — Light Mode** | Vá nút chết & nhãn Tìm kiếm làm nhanh (~0,5 ngày); Light Mode toàn app nên để Hướng phát triển. | 0,5–3 ngày |
| **9** | **O-7** (Viết lại Backup/Restore streaming + `STORED` + WorkManager) | **C — Hướng phát triển** | Giá trị kỹ thuật cao nhưng động tới khôi phục dữ liệu, cần test nhiều tình huống biên; không nên rủi ro sát ngày bảo vệ. | 2–3 ngày |
| **10** | **O-10** (Thumbnail 320 px + WebP + dọn soft-delete + bỏ 2 index) | **C — Hướng phát triển** | Cần thay đổi `OwnedMediaContentProvider`, migration DB và tương thích backup; phù hợp đưa vào Chương 5 cùng F-3. | 1–2 ngày |
| **11** | **F-1 → F-5** (OCR on-device, Gợi ý cá nhân hóa, Nén phân tầng, Bản đồ Offline, Delta Backup) | **C — Hướng phát triển** | Các bài toán nghiên cứu sâu (2–6 ngày/mục), tạo tầm nhìn rộng cho Chương 5 và trả lời câu hỏi "nếu có thêm thời gian nhóm sẽ phát triển gì?". | 2–6 ngày/mục |

### Khuyến nghị thực tế cho 3 người trong 72 giờ cuối (01/12 → 04/12)

- **Phương án an toàn nhất (nếu ưu tiên chắc điểm & tập dượt kỹ):** Giữ nguyên phạm vi 3 trụ đã hoàn thành (đã đủ chiều rộng + sâu + số máy thật), chỉ vá nhanh **O-3** (định vị < 1 s trong phòng học), **O-5 phần `DisposableEffect` 1 dòng** và **biểu đồ giả Recap**, dành trọn ngày 03/12 cho tập dượt demo 5 phút + hỏi chéo 44 câu vấn đáp.
- **Phương án nâng điểm tối đa (nếu 3 người code song song hết ngày 02/12, sáng 03/12 đo RMX3370, chiều 03/12 cập nhật báo cáo/slide và tập dượt):**
  - *Thành viên 1:* Làm **O-2** (Bản đồ: `derivedStateOf`, bỏ chớp marker, hủy/lazy Geocoder) + đo `dumpsys gfxinfo` & đếm recompose trên RMX3370.
  - *Thành viên 2:* Làm **O-1 + O-4 phần nhẹ** (bỏ subquery ảnh `dayTotals`, tách `observePeriodTotals`, mở Editor bỏ TEMP B-TREE, bỏ chặn nút Lưu bởi 4 widget) + đo `PerfStats` & S8 trên RMX3370.
  - *Thành viên 3:* Làm **O-3 + O-5 (1 dòng) + O-6** (đua định vị tắt GPS sớm, sửa bind kép CameraX, bỏ 60 lệnh trong `onOpen()` + hoãn WorkManager) + đo lại khởi động & định vị, sau đó rà soát đồng bộ báo cáo/slide.
- **Quy tắc chốt:** Tuyệt đối **không** mở thêm sửa đổi sau **18:00 ngày 03/12**; mọi số mới đưa vào báo cáo/slide đều phải lưu log/CSV vào `docs/assets/perf/real-rmx3370/` và không làm báo cáo vượt quá 42 trang.

---

## 5. Tài liệu tham khảo chính thức

1. Android Developers, *App startup time*: https://developer.android.com/topic/performance/vitals/launch-time
2. Android Developers, *Jetpack Compose performance — Follow best practices (`derivedStateOf`, defer reads)*: https://developer.android.com/develop/ui/compose/performance/bestpractices
3. Android Developers, *Jetpack Compose phases*: https://developer.android.com/develop/ui/compose/phases
4. Android Developers, *Optimize location for battery*: https://developer.android.com/develop/sensors-and-location/location/battery
5. Android Developers, *CameraX ImageCapture (Zero-Shutter Lag & ResolutionSelector)*: https://developer.android.com/media/camera/camerax/take-photo
6. Android Developers, *WorkManager — On-demand initialization & Long-running workers*: https://developer.android.com/develop/background-work/background-tasks/persistent/configuration/custom-configuration
7. Android Developers, *App widgets — Optimize battery & update frequency*: https://developer.android.com/develop/ui/views/appwidgets/advanced
8. Android Developers, *Inspect GPU rendering speed (`dumpsys gfxinfo`) & memory (`dumpsys meminfo`)*: https://developer.android.com/topic/performance/rendering/inspect-gpu-rendering
9. Android Developers, *Create WebP images* & *Handling Bitmaps*: https://developer.android.com/studio/write/convert-webp
10. Android Developers, *Make apps more accessible (48dp touch targets)*: https://developer.android.com/guide/topics/ui/accessibility/apps
11. Google Maps SDK for Android, *Lite Mode*: https://developers.google.com/maps/documentation/android-sdk/lite
12. Google ML Kit, *Text Recognition v2 & Image Labeling performance tips*: https://developers.google.com/ml-kit/vision/text-recognition/v2/android
13. SQLite Documentation, *The SQLite Query Optimizer Overview (Covering Indexes)*: https://www.sqlite.org/optoverview.html
14. SQLite Documentation, *SQLite FTS3 and FTS4 Extensions (`docid` & `notindexed`)*: https://www.sqlite.org/fts3.html
