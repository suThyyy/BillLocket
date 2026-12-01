# Review chéo tối ưu đợt 2 (6bcd99a..643cffa)

Phạm vi: `git diff 6bcd99a..HEAD -- app/ tools/`, gồm 4 cờ `locationOptimized`, `captureOptimized`, `saveOptimized`, `deferredStartup`.
Cách làm: chỉ đọc code, không chạy Gradle hay adb. Mỗi mục dưới đây đã đối chiếu trực tiếp với code. Mục nào chưa chắc thì ghi **nghi vấn**.

Tổng: **0 cao · 4 trung bình · 8 thấp**.

---

## Trung bình

### TB1. Cờ `locationOptimized` làm đường CŨ khác 6bcd99a, nên so sánh "trước/sau" bị lệch
- **Vị trí:** `CaptureViewModel.kt:396, 584, 643, 837-846` (`freshSessionFix`, `rememberSessionFix`, `awaitSession`, nhánh `awaitSessionFix` trong `attachWarmedLocation`, cache lỗi prefetch).
- **Hiện trạng:** Ở 6bcd99a, các nhánh này đi theo `optimized` (= `captureOptimized`, mặc định MỚI). Nghĩa là bản 6bcd99a đã có sẵn: fix theo phiên giữ 5 phút, gắn bù bằng 8 lần thử × 3 s, và không cache lỗi prefetch. Đợt này chuyển toàn bộ sang `locationOptimized`.
- **Kịch bản sai:**
  - (a) Đo case 5 (vị trí đến muộn) với `location=CŨ`, `capture=MỚI`: ảnh không bao giờ được gắn bù. Bản 6bcd99a thật thì vẫn gắn bù nếu bật lại định vị trong khoảng 24 s. Vì vậy mốc "CŨ" trong báo cáo yếu hơn bản đã phát hành, và mức cải thiện bị thổi phồng.
  - (b) Đo `capture=CŨ` trong khi `location` vẫn là MỚI: session fix và gắn bù vẫn chạy (6bcd99a capture CŨ thì không có). `prepareCapture` cũng bỏ qua `warmAutomaticLocation` khi fix phiên còn mới, nên đường capture CŨ không còn giống hệt 6bcd99a.
- **Đề xuất:** Mô tả "CŨ" trong báo cáo đúng với hành vi hiện tại, tức là "trước cả đợt chụp 1", không phải "bản 6bcd99a". Nếu muốn so với đúng 6bcd99a, cho nhánh CŨ của location giữ session fix 5 phút + 8 lần thử (như `optimized` cũ). Ngoài ra, mọi script đo capture/location nên ghim cả hai cờ.

### TB2. `verifyAttachedFix` dời ảnh chỉ dựa trên khoảng cách, không xét độ chính xác, nên có thể dời sang vị trí kém hơn
- **Vị trí:** `CaptureViewModel.kt:803-830` (`moved <= 100 m` ở dòng 822). Ngưỡng nhận fix mới ở `ImageLocationFeature.kt:236`: tới 500 m với FINE, 3 000 m với COARSE.
- **Kịch bản:** Người dùng đứng yên. Ảnh được gắn fix GPS ±10 m có tuổi > 5 s (warm/session). Verify gọi `requestFix(10 s)`, cache đã quá 10 s nên phải đua nguồn. Trong nhà, GPS không trả kịp `RACE_GRACE_MILLIS` (1,5 s), nên network ±400 m thắng và cách 300 m. Kết quả: ảnh bị dời 300 m, hiện nhãn "Đã cập nhật vị trí". Tệ hơn, `rememberSessionFix(fresh)` (dòng 820) còn đưa fix kém này cho các ảnh chụp sau trong 45 s.
- **Đề xuất:** Chỉ dời khi `moved > max(100, fresh.accuracy + attached.accuracy)` và fix mới không kém hơn rõ rệt (ví dụ `fresh.accuracy <= max(attached.accuracy * 2, 100)`). Chỉ gọi `rememberSessionFix` khi fix mới thực sự được chấp nhận.

### TB3. "chụp 10 ảnh: tổng" có mốc kết thúc khác nhau giữa CŨ và MỚI
- **Vị trí:** `CaptureViewModel.kt:611` (CŨ: `recordShot` sau khi normalize xong), `releaseShutter` → `recordShot` (MỚI: ngay khi nhả màn trập), số đo ghi ở dòng 752.
- **Kịch bản:** Ở MỚI, số "tổng" dừng lúc nhả màn trập lần thứ 10, trong khi tới 10 ảnh có thể vẫn đang chuẩn hóa nền. Ở CŨ, số này gồm cả thời gian chuẩn hóa ảnh thứ 10. Nếu báo cáo ghi "tổng thời gian chụp xong 10 ảnh", con số MỚI đang bỏ ngoài phần chuẩn hóa còn lại. `chụp→sẵn sàng` cũng lệch mốc như vậy (lỗi này có từ trước).
- **Đề xuất:** Ghi rõ đây là "thời gian người dùng bấm xong 10 ảnh". Nếu cần số "xử lý xong", thêm một số đo riêng kết thúc khi `pendingImageCount == 0` sau ảnh thứ 10 (hoặc tại `capture.normalize` cuối), áp dụng cho cả hai chế độ.

### TB4. `MEMORY_POLICY_LOW_RAM` có thể giải mã ảnh hóa đơn sang RGB_565 (**nghi vấn** về mức ảnh hưởng nhìn thấy được)
- **Vị trí:** `AndroidMediaStore.kt:374`.
- **Hiện trạng:** Theo tài liệu `ImageDecoder`, LOW_RAM cho phép ảnh opaque, mà JPEG luôn opaque, giải mã thành `RGB_565`. Bitmap 565 sau đó được scale, xoay rồi nén lại JPEG q=PRIMARY. Bóng đổ và nền giấy dễ bị vệt màu (banding), chữ mờ thì mất mức xám. Điều này ảnh hưởng mọi ảnh chụp và ảnh nhập ở MỚI, mà MỚI là mặc định của bản release.
- **Lý do đáng cân nhắc bỏ:** `setTargetSize` (dòng 384) đã giảm bộ nhớ đúng kích thước đích, nên LOW_RAM chỉ tiết kiệm thêm ~50% của một bitmap ~2560×1920 (~10 MB → ~5 MB).
- **Đề xuất:** Bỏ LOW_RAM (giữ DEFAULT), hoặc so cùng một ảnh hóa đơn trước khi quyết định giữ.

---

## Thấp

### T1. Gỡ `WorkManagerInitializer` cũng làm đổi đường CŨ của khởi động
- **Vị trí:** `AndroidManifest.xml:62-71`, `MediaReconciliationWorker.kt:56-64`.
- **Hiện trạng:** Gỡ initializer áp dụng cho cả hai chế độ. Ở CŨ, WorkManager giờ được khởi tạo on-demand ngay trong `runMeasured` trên main (6bcd99a làm việc này trong startup provider, trước `onCreate`). Vì vậy `lên lịch WorkManager` CŨ = khởi tạo + enqueue, còn 6bcd99a chỉ đo enqueue. Tổng TTID CŨ gần như không đổi, chỉ dời chỗ tốn thời gian.
- **Đề xuất:** Ghi chú điều này trong báo cáo.
- **Đã kiểm tra, không lỗi:** test instrumentation dùng `AndroidJUnitRunner` mặc định, tức chạy `MainApplication`, nên `Configuration.Provider` vẫn hoạt động. Các initializer androidx.startup khác vẫn được giữ (`tools:node="merge"`).

### T2. IdleHandler "sau khung hình đầu" không chắc chạy sau khung hình đầu (**nghi vấn**)
- **Vị trí:** `MediaReconciliationWorker.kt:82`.
- **Hiện trạng:** `handler.post { addIdleHandler }` được đăng ký trong `Application.onCreate`. Hàng đợi main có thể rảnh giữa `bindApplication` và lúc launch Activity, nên IdleHandler có thể chạy trước khung hình đầu. Việc này vô hại vì công việc chạy trên IO, nhưng câu mô tả trong công tắc và báo cáo chưa chính xác.

### T3. Mỗi ảnh có fix cũ hơn 5 s tự mở một yêu cầu vị trí riêng
- **Vị trí:** `CaptureViewModel.kt:810-818`.
- **Kịch bản:** Chụp liền 10 ảnh lúc fix phiên đã quá 10 s thì có tới 10 lần `raceForFix` song song, khoảng 30 listener GPS/network/fused. Việc này không sai kết quả (listener được gỡ khi hủy, đã kiểm tra `invokeOnCancellation`), nhưng tốn pin và nhiễu log `vị trí: lấy fix`.
- **Đề xuất:** Dùng chung một `Deferred` verify đang chạy cho các ảnh trong cùng loạt.

### T4. Một số thay đổi nhỏ ở đường CŨ khác 6bcd99a
- `CaptureViewModel.kt:308`: chặn đổi camera/flash khi đang chụp, áp dụng cả CŨ.
- `CaptureExperience` `enableTorch(... && lens == BACK)`: áp dụng cả CŨ.
- `runMediaOutcome`: OOM giờ thành `Failure` thay vì crash, áp dụng cả CŨ. Nếu demo CŨ từng dựa trên "crash OOM" thì sẽ không tái hiện được nữa.
- `BillLocketWidget.kt:58`: `installedWidgetCount` gọi 4 lần binder `getAppWidgetIds` nằm trong `requestRefresh`. Ở CŨ, hàm này chạy đồng bộ trong luồng Lưu nên `bấm Lưu→chi tiết` CŨ bị cộng thêm vài ms so với 6bcd99a. Số này nhỏ, nhưng làm lệch theo hướng có lợi cho MỚI.

### T5. `promote()` ở MỚI chỉ so kích thước file
- **Vị trí:** `AndroidMediaStore.kt:183`.
- **Hiện trạng:** File staging nằm trong `noBackupFilesDir` riêng của app và được ghi bằng `moveReplacing`, nên rủi ro thấp. Kiểm tra kích thước bắt được file bị cắt cụt, nhưng không bắt được file hỏng mà cùng kích thước. Khi đó DB vẫn lưu checksum lúc normalize, không khớp nội dung thật.
- **Đề xuất:** Nếu muốn an toàn hơn, chỉ bỏ SHA khi `normalize` chạy trong cùng tiến trình (ví dụ cờ trong bộ nhớ). Draft khôi phục sau khi tiến trình chết thì vẫn băm.

### T6. `ApplicationScope` không có `CoroutineExceptionHandler`
- **Vị trí:** `AppModule.kt`, `WidgetRefreshScheduler.kt:150`.
- **Hiện trạng:**
  - Lỗi trong `appScope.launch` của `scheduleOnStartup` (ví dụ SQLiteFull từ DB WorkManager) làm crash tiến trình trên luồng IO. CŨ cũng crash, chỉ là crash trên main, nên hai chế độ tương đương.
  - `BudgetThresholdScheduler` ở MỚI nuốt mọi lỗi của `EvaluateBudgetThresholds`, trong khi CŨ ném lên `viewModelScope`. Thông báo ngân sách vì thế có thể mất mà không ai thấy.
- **Đề xuất:** Ghi log lỗi trong các `catch (_: Throwable)` và khai báo handler cho scope.

### T7. Script không khôi phục đủ trạng thái máy / không ghim điều kiện đo
- `perf-location-*.ps1`, `perf-capture-late-location.ps1`:
  - Không ghim `capture` và lựa chọn "tự gắn vị trí" (nếu chưa bật thì mọi ảnh ra "không có").
  - `cmd location set-location-enabled true` không trả lại trạng thái ban đầu.
- `perf-location-coarse.ps1`: cuối script luôn `pm grant` cả FINE và COARSE, bất kể trạng thái ban đầu.
- `perf-startup-amstart.ps1` (khối `finally`): chỉ trả `deferredStartup=true`. Nếu chạy với `-Flags off`, các cờ `optimized/fts/aggregation/paging` bị để ở trạng thái tắt.
- `perf-save.ps1`: mỗi lượt tạo thêm một giao dịch 50 000 mà không dọn. Dữ liệu và ngân sách của lần đo sau vì thế khác lần trước, chạy CŨ trước rồi MỚI sau là không cùng dataset.
- **Đã kiểm tra, khớp:** mọi regex (`vị trí: …`, `bấm Lưu→chi tiết`, `làm mới widget`, `khởi động: db\.onOpen`, `lên lịch WorkManager mode=(\S+)`, `mở camera→khung ngắm`, `capture\.normalize … nativePeakDeltaMb`, `capture\.staged … kb= src=`, dòng `PerfLocation` kể cả "gắn bù") khớp với chuỗi `Log`/`PerfStats` trong code. Tag `PerfCapture`, `PerfLocation`, `PerfStats` đều có trong `-s`.

### T8. Cột `location_ms` của `perf-capture-ux.ps1` dùng mốc bắt đầu khác nhau theo chế độ capture (lỗi có từ trước)
- **Hiện trạng:** `capturedAtNanos` ở CŨ được đặt tại `PhotoCaptured` (`CaptureViewModel.kt:284`), còn ở MỚI đặt tại `releaseShutter`, sớm hơn. So sánh `location_ms` giữa hai chế độ capture vì thế không cùng mốc.

---

## Đã kiểm tra, không thấy lỗi
- **`DatabaseInitializer`:**
  - DB mới: stamp được ghi trong `onCreate`, lúc này `version` = 0 nên rơi về `SCHEMA_VERSION` = 2, khớp `@Database(version = 2)`.
  - Sau migration 1→2: app_id = 0 nên chạy lại đầy đủ rồi stamp.
  - Sau import backup: `invalidateInitMarker` chạy trong cùng transaction.
  - Đổi qua lại CŨ↔MỚI: CŨ vẫn chạy đủ 60 lệnh như trước.
  - Đếm 45 danh mục mặc định và 14 trigger `*_guard` khớp code.
  - `PRAGMA application_id` không đụng Room (Room dùng `user_version`).
- **`WidgetRefreshScheduler`:** không nuốt lần cập nhật cuối. Yêu cầu đến khi đang chạy thì đặt `dirty`, chạy xong sẽ chạy lại. Yêu cầu đến trong lúc debounce thì hủy job cũ và tạo job mới. `CancellationException` được ném lại đúng.
- **`evaluateMonthThresholds` (MỚI):** tương đương logic CŨ. Tập `delivered` đọc trước khi clear không ảnh hưởng kết quả, vì các mức vừa clear đều có `percent < mức`.
- **`raceForFix`:** `cancelChildren` gỡ listener qua `invokeOnCancellation`. Khi hết giờ vẫn trả fix tốt nhất đã có.
- **Receiver vị trí:** `locationSettingsChanges` gỡ receiver trong `awaitClose` và chỉ sống trong `viewModelScope`.
- **`ResolutionSelector`:** filter ưu tiên kích thước nhỏ nhất có cạnh dài ≥ 2560 (= `PRIMARY_LONG_EDGE`). Chỉ khi camera không đạt tới mức đó mới chọn kích thước lớn nhất, nên không chọn thấp hơn ảnh đích.
- **`CameraOpenTracker`:** CŨ và MỚI dùng cùng mốc bắt đầu (lần compose đầu, hoặc lúc bind nếu chưa có quyền) và cùng mốc kết thúc (STREAMING đầu tiên).
- **`bấm Lưu→chi tiết`:** cùng mốc cho hai chế độ.
- **`PerfStats.listener`:** toast được post lên main, nên gọi `record` từ luồng DB/IO không crash.
