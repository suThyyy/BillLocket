# Ghi chú kỹ thuật đợt tối ưu 2 (nguồn cho báo cáo, kịch bản demo, slide)

Tổng hợp từ báo cáo của các worker và review chéo (`docs/03-khao-sat/REVIEW-toi-uu-dot-2.md`). Số đo thật trên RMX3370 sẽ được điền sau khi chạy script; số "kỳ vọng" dưới đây KHÔNG được đưa vào báo cáo như kết quả.

Tất cả bật/tắt trên cùng APK benchmark trong app "BillLocket Perf" (PerfControlActivity), có nút "Tất cả CŨ"/"Tất cả MỚI". Bật "Hiện thời gian bằng toast" để thấy số đo. Logcat tag `PerfStats` (số đo), `PerfLocation` (tọa độ gắn từng ảnh), `PerfCapture` (bộ nhớ, kích thước ảnh).

## Công tắc

| Công tắc | Extra adb | Phạm vi |
|---|---|---|
| Chụp ảnh | `capture` | nút chụp, xử lý ảnh nền, dải ảnh, độ phân giải chụp, bind camera |
| Vị trí khi chụp | `location` | đua nguồn vị trí, ưu tiên fix mới + tự sửa, vị trí gần đúng, gắn bù khi bật lại định vị, fix theo phiên |
| Bấm Lưu | `save` | làm mới widget + kiểm tra ngân sách chạy nền |
| Khởi động | `deferredStartup` | bỏ 60 lệnh SQL lặp khi mở DB, WorkManager sau khung hình đầu, trì hoãn sao lưu (buộc dừng app sau khi đổi) |

Lưu ý TB1: "Vị trí: CŨ" là hành vi trước cả đợt tối ưu chụp ảnh lần 1 (chưa có fix theo phiên, gắn bù, bỏ khóa lỗi 30 s). Khi đo chụp ảnh thì ghim vị trí = MỚI và ngược lại (script đã làm).

## Case 1. Chụp liền 10 hóa đơn (capture)
- CŨ: nút khóa suốt lúc CameraX ghi file + chuẩn hóa ảnh 16 MP (~1,3 s/tấm); bấm nhanh bị nuốt; ảnh chụp 4608×3456; dải ảnh không tự cuộn.
- MỚI: mở khóa nút tại `onCaptureStarted`, chuẩn hóa nền tuần tự (Mutex); ô chờ đặt cuối dải + tự cuộn; nút Tiếp tục có vòng xoay khi chờ; `ResolutionSelector` chọn kích thước 4:3 nhỏ nhất có cạnh dài ≥ 2560 px (= kích thước ảnh lưu) và tắt use case IMAGE_ANALYSIS thừa; `ImageDecoder.setTargetSize` cho mọi định dạng (API 28+). Không bật ZERO_SHUTTER_LAG: đổi capture mode làm CameraX bind lại (phá case 6), API còn experimental.
- Số đo: `chụp 10 ảnh: tổng` (bấm xong 10 ảnh), `chụp 10 ảnh: xử lý xong` (ảnh 10 xử lý xong, không còn ảnh chờ — cùng mốc cả 2 chế độ), `bấm bị bỏ qua` (rows = số lần chạm khi nút khóa), `chụp→sẵn sàng`, `capture.normalize` (ms, MB), log `capture.staged` (kích thước file tạm, độ phân giải).
- Script: `tools/perf-capture-ux.ps1 -Mode old|new -Rounds 3 -TargetPhotos 10 -GapMs 300` và `-Taps 10 -GapMs 300`.
- Nguồn: CameraX configuration/ResolutionSelector, ImageCapture.OnImageSavedCallback.onCaptureStarted, ImageDecoder; Nielsen "Response Times: 3 limits", Doherty 400 ms.

## Case 2. Chụp trong nhà / GPS yếu (location)
- CŨ: hỏi fused/gps/network cùng lúc nhưng `awaitAll` → luôn chờ GPS hết 12 s dù network có fix sau <1 s; timeout ViewModel cũng 12 s nên hay mất kết quả.
- MỚI: `raceForFix` — fix đầu ≤ 50 m trả ngay; fix kém hơn mở cửa sổ 1,5 s chờ fix tốt hơn; trả là gỡ mọi listener (tắt GPS). Port 10 s < ViewModel 15 s. Không nguồn nào có → thử tiếp ở nền.
- Số đo: `vị trí: lấy fix` (ms, rows = sai số m), `vị trí: đã gắn`, `vị trí: không có`.
- Script: `tools/perf-location-indoor.ps1 -Mode old|new -Rounds 3` (test provider GPS im lặng, network trả fix).
- Nguồn: Android Developers – Location strategies; Optimize location for battery (dừng cập nhật khi có fix đủ dùng).

## Case 3. Đổi chỗ đột ngột (location)
- CŨ: cache chọn fix chính xác nhất bất kể cũ/mới (tới 10 phút) + dùng lại kết quả làm nóng 30 s → ảnh ở quán B ghim tọa độ quán A.
- MỚI: chọn fix theo độ mới (heuristic isBetterLocation, ngưỡng 15 s); tuổi fix tính theo thời điểm máy đo thật; fix theo phiên 45 s; gắn tạm fix cũ > 5 s thì kiểm chứng nền một lần cho cả loạt (Deferred dùng chung); chỉ sửa khi lệch > max(100 m, tổng sai số) VÀ fix mới không kém hơn rõ rệt (≤ max(2× sai số cũ, 100 m)) — đứng yên không bị kéo sang fix mạng kém; trạng thái "Đã cập nhật vị trí".
- Số đo: `vị trí: đã sửa` (ms từ chụp tới sửa, rows = mét lệch); log PerfLocation; CSV có khoảng cách tới A/B.
- Script: `tools/perf-location-move.ps1 -Mode old|new` (A = Hồ Gươm 21.028511,105.854200; B = Mỹ Đình 21.028200,105.778000, cách ~7,9 km).
- Nguồn: Location strategies (isBetterLocation).

## Case 4. Chỉ cấp quyền "vị trí gần đúng" (location)
- CŨ: vẫn gọi GPS_PROVIDER → SecurityException hủy cả fused/network → PermissionDenied; ngưỡng 500 m loại fix gần đúng (~2 km) → 0% ảnh có vị trí; MỚI cũ còn thử lại vô ích.
- MỚI: bỏ GPS khi thiếu FINE; nhận fix ≤ 3.000 m; lưu sai số (cột accuracy_meters có sẵn); nhãn "Vị trí ước tính (±2 km)" khi sai số > 500 m; không thử lại khi lỗi quyền.
- Script: `tools/perf-location-coarse.ps1 -Mode old|new` (thu hồi FINE, giữ COARSE, khôi phục quyền ban đầu).
- Nguồn: Request location permissions – Approximate location (Android 12+).

## Case 5. Tắt định vị, chụp, rồi bật lại (location)
- CŨ: lỗi lần đầu → khóa 30 s, ảnh không bao giờ được gắn (0/2).
- MỚI: khi có ảnh chờ, nghe `PROVIDERS_CHANGED_ACTION`/`MODE_CHANGED_ACTION` → bật định vị là lấy fix và gắn bù ngay; 8 lần thử nhanh rồi chuyển "Chưa có vị trí · Chạm để thử lại" nhưng vẫn chờ (30 s/lần, tối đa 10 phút) khi còn ở màn chụp; ON_RESUME kiểm tra lại quyền vị trí.
- Số đo: `vị trí: đã gắn` (ms từ chụp), số ảnh có vị trí.
- Script: `tools/perf-capture-late-location.ps1 -Mode old|new [-DelaySeconds 8|25]`.

## Case 6. Mở màn chụp (capture)
- CŨ: `DisposableEffect` có key `state.permission`; UNKNOWN→GRANTED ở khung hình 2 làm `unbind()` rồi bind CameraX lần 2.
- MỚI: key theo Boolean `hasCameraPermission` → bind 1 lần.
- Số đo: `mở camera→khung ngắm` (ms tới `PreviewView.StreamState.STREAMING`, rows = số lần bind: CŨ 2, MỚI 1).
- Script: `tools/perf-camera-open.ps1 -Mode old|new -Rounds 10`.
- Nguồn: Compose side-effects (DisposableEffect keys), PreviewView.StreamState.

## Bấm Lưu khi có widget (save)
- CŨ: 6 use case giao dịch `await widget.requestRefresh()` — 4 Glance widget `updateAll` tuần tự (query + giải mã ảnh); `EvaluateBudgetThresholds` chạy `budgetProgress` 2 lần + 3× COUNT kể cả khi tháng không có ngân sách; `promote()` băm SHA-256 lần 2. Editor chờ hết mới chuyển màn.
- MỚI: `WidgetRefreshScheduler`/`BudgetThresholdScheduler` chạy trên `@ApplicationScope` (SupervisorJob, có CoroutineExceptionHandler ghi log), debounce 300 ms, không mất lần cập nhật cuối, vẫn chạy khi rời màn; thoát sớm khi tháng không có ngân sách (index); `promote()` chỉ so kích thước file.
- Số đo: `bấm Lưu→chi tiết` (rows = số ảnh), `làm mới widget` (rows = số widget đang đặt).
- Điều kiện demo: đặt sẵn 3–4 widget BillLocket trên màn hình chính (0 widget thì CŨ cũng nhanh).
- Script: `tools/perf-save.ps1 -Mode old|new -Rounds 7` (tự xóa giao dịch đo sau mỗi lượt).
- Nguồn: App responsiveness; Glance AppWidget updates; Coroutines best practices (application scope).

## Khởi động lạnh (deferredStartup)
- CŨ: `DatabaseInitializer.onOpen` chạy lại 14 CREATE TRIGGER IF NOT EXISTS + 46 INSERT OR IGNORE (60 lệnh, ngoài transaction) mỗi lần mở; WorkManager khởi tạo + lên lịch đồng bộ trên luồng chính trong `Application.onCreate`. Giải thích vì sao lần trước A2a → A2 (chỉ trì hoãn sao lưu) TTFD gần như không đổi (448 → 452 ms).
- MỚI: đánh dấu khởi tạo bằng `PRAGMA application_id` theo (revision, db.version) + kiểm tra nhẹ (trigger, tài khoản, 45 danh mục); thiếu gì / sau migration / sau import backup (`invalidateInitMarker`) thì chạy lại trong 1 transaction; lần mở sau: 0 lệnh. WorkManager khởi tạo theo yêu cầu (`Configuration.Provider`, gỡ `WorkManagerInitializer`), lên lịch trên Dispatchers.IO sau khung hình đầu (`ActivityLifecycleCallbacks.onActivityResumed` + `Choreographer.postFrameCallback`, fallback 2 s).
- Lưu ý T1: để cùng APK đo được cả 2 chế độ, gỡ `WorkManagerInitializer` áp dụng cả 2; ở CŨ `WorkManager.getInstance()` chạy đồng bộ trên main trong `onCreate` — tổng chặn luồng chính tương đương bản trước, số đo `lên lịch WorkManager (CŨ/main)` gồm cả khởi tạo + enqueue.
- Số đo: `khởi động: db.onOpen` (rows = số lệnh SQL: 60 vs 0), `khởi động: lên lịch WorkManager` (mode CŨ/main vs MỚI/nền), TTID/TTFD.
- Script: `tools/perf-startup-amstart.ps1 -Mode old|new -SkipSeed -Runs 10` (lượt 1 ở MỚI có thể chạy 60 lệnh để đóng dấu; lấy trung vị lượt 2..10).
- Nguồn: App startup time (TTID/TTFD); WorkManager on-demand initialization; SQLite PRAGMA application_id, transactions.

## Sửa lỗi (không có công tắc, áp dụng cả hai)
- Chạm ra ngoài hộp thoại đồng ý vị trí làm tắt tự gắn vị trí vĩnh viễn → hộp thoại chỉ đóng; chip "Vị trí bật/tắt" (đợt 1).
- Đổi camera/flash khi còn ảnh đang chụp dở làm mất ảnh → khóa nút đổi tới khi chụp xong.
- `OutOfMemoryError` khi xử lý ảnh làm crash → trả lỗi "Ảnh không hợp lệ hoặc quá lớn", giải phóng bitmap.
- Số đo rò khi chuẩn hóa lỗi.
