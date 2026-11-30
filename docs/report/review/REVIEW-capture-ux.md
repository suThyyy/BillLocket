# Review chéo: Tối ưu trải nghiệm chụp hóa đơn (`4040dc5..a38ab70`)

- **Phạm vi**: `git diff 4040dc5..a38ab70 -- app/` (gồm merge `9c75974` từ `perf/tt-capture` và commit `a38ab70`).
- **Kiểm tra unit test**: đã chạy `:app:testDebugUnitTest --tests "com.billlocket.app.feature.transaction.Capture*" --tests "com.billlocket.app.media.DecodeSizingTest"` — toàn bộ test hiện có đều pass (`BUILD SUCCESSFUL`).
- **Tổng hợp phát hiện**: **4 Cao**, **4 Trung bình**, **2 Thấp** (tổng 10 phát hiện).

---

## Phát hiện

### 1. [Cao] Tắt vị trí không dừng job lấy vị trí đang chạy và không kiểm tra lại tùy chọn khi chuẩn hóa nền — vẫn gắn vị trí và tự chạy lại vòng thử GPS

- **Vị trí**:
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureViewModel.kt:244`
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureViewModel.kt:429-431`
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureViewModel.kt:478-496`
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureViewModel.kt:521-533`
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureViewModel.kt:650-663`
- **Mô tả**:
  Khi người dùng tắt vị trí (`ToggleAutomaticLocation`, `DisableAutomaticLocation` hoặc `LocationPermissionChanged(false)`), hàm `stopLocationWork()` không hủy `activeLocationJobs` và không xóa `sessionFix`/`sessionFixAtEpochMillis`. Đồng thời:
  1. Trong `attachWarmedLocation()` (dòng 521–533), khi job lấy vị trí kết thúc sau lúc người dùng đã tắt vị trí: nếu thành công thì vẫn gọi `applyLocation()` gắn vị trí vào ảnh; nếu thất bại/timeout thì nhánh `if (PerfFlags.captureOptimized)` gọi `awaitSessionFix(imageId)` **mà không kiểm tra `locationPreference.get() == ENABLED`**, đưa ảnh về trạng thái `Resolving` và khởi chạy lại `sessionRetryJob` (tối đa 8 lần gọi `deviceLocation.current()`).
  2. Trong `PhotoCaptured` (dòng 244), cờ `attach` được chốt trước khi vào `normalizeInBackground()`; nếu người dùng tắt vị trí trong lúc ảnh đang chuẩn hóa (hoặc xếp hàng sau `normalizeMutex`), `normalizeAndAddNow()` vẫn dùng `attachCurrentLocation = true` cũ -> lấy lại `freshSessionFix(now)` còn sót để gắn vị trí, hoặc thấy `snapshot == null` nên kích hoạt `awaitSessionFix(image.id)` chạy lại `sessionRetryJob` dù vị trí đang TẮT.
- **Kịch bản tái hiện**:
  - **Nhánh A (`attachWarmedLocation`)**:
    1. Bật vị trí, chụp ảnh 1 trong điều kiện GPS chậm (`deviceLocation.current()` chưa trả kết quả). Ảnh 1 chuẩn hóa xong, vào `attachWarmedLocation` (`activeLocationJobs[id1]` đang chạy).
    2. Chạm chip **"Vị trí bật"** để chuyển sang **"Vị trí tắt"** (`locationPreference = DISABLED`, `autoLocationEnabled = false`).
    3. Vài giây sau: nếu `locJob` trả `Success`, ảnh 1 vẫn được gắn vị trí dù chip đang tắt; nếu `locJob` trả `Failure` hoặc hết 12 s, `awaitSessionFix(id1)` bật lại vòng `sessionRetryJob` (gọi GPS 8 lần) và đổi badge ảnh 1 lại thành `Resolving`, rồi gắn vị trí nếu lần thử sau thành công.
  - **Nhánh B (`normalizeInBackground`)**:
    1. Bật vị trí, chụp ảnh 1 (hoặc 2 ảnh liên tiếp); `PhotoCaptured` đã đưa job với `attach = true` vào hàng chờ `normalizeMutex`.
    2. Khi ảnh đang chạy `mediaStore.normalize()` (~300–800 ms), chạm chip tắt vị trí -> `stopLocationWork()` chạy.
    3. `mediaStore.normalize()` xong và tiếp tục `normalizeAndAddNow(..., attachCurrentLocation = true)` -> gắn `sessionFix` cũ (nếu có) hoặc gọi `awaitSessionFix()` khởi động lại GPS retry dù `autoLocationEnabled == false`.
- **Đề xuất sửa**:
  - Trong `stopLocationWork()`: hủy và xóa `activeLocationJobs` (chuyển status các ảnh tương ứng sang `Unavailable`), đồng thời xóa `sessionFix = null; sessionFixAtEpochMillis = null`.
  - Trong `normalizeAndAddNow()`, `attachWarmedLocation()` và `awaitSessionFix()`: kiểm tra lại `locationPreference.get() == CaptureLocationChoice.ENABLED` trước khi dùng `freshSessionFix`, gọi `applyLocation` hoặc khởi chạy `awaitSessionFix`.

---

### 2. [Cao] Có thể vượt quá giới hạn 10 ảnh (`MAX_CAPTURE_IMAGES`) khi chọn ảnh từ thư viện lúc có ảnh chụp đang xử lý nền; UI không tính `pendingImageCount`

- **Vị trí**:
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureViewModel.kt:391-406`
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureExperience.kt:197`
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureExperience.kt:268-271`
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureExperience.kt:497-521`
- **Mô tả**:
  1. `importImages()` tính số chỗ trống bằng `MAX_CAPTURE_IMAGES - _state.value.images.size` (dòng 393), **bỏ qua `_state.value.pendingImageCount`**, và chạy `normalizeAndAddNow()` mà **không qua `normalizeMutex`**. Do đó các ảnh chọn từ thư viện được nạp song song với các ảnh chụp nền đang chờ và tổng số ảnh trong `state.images` cũng như `TransactionDraft` có thể vượt quá 10 (lên tới 19 ảnh).
  2. Trên UI, `CaptureBottomControls` tính `val canAddImages = state.images.size < MAX_CAPTURE_IMAGES` (dòng 497) không cộng `state.pendingImageCount` (khác với `CaptureViewModel.canAddImages()` ở dòng 408). Khi `images.size == 9` và `pendingImageCount == 1`, nút chụp và nút chọn ảnh vẫn ở trạng thái bật; chạm nút chụp vẫn nháy trắng (`isShutterFlashing = true`) rồi không chụp gì. Tương tự `CaptureTopBar` nhận `imageCount = state.images.size` không phản ánh ảnh đang chờ.
- **Kịch bản tái hiện**:
  1. Ở chế độ MỚI (`captureOptimized = true`), chụp nhanh 3 ảnh liên tiếp (`pendingImageCount = 3`, `images.size = 0`, `isProcessing = false`).
  2. Chạm ngay **"Chọn ảnh"** (`canAddImages()` trả `true` vì `0 + 3 < 10`) và chọn 10 ảnh trong photo picker.
  3. `importImages()` tính `remainingSlots = 10 - 0 = 10`, nạp cả 10 ảnh; đồng thời 3 job chụp nền hoàn tất gọi `updateImages(_state.value.images + image)`. Kết quả: bản nháp có **13 ảnh** (> `MAX_CAPTURE_IMAGES = 10`).
  4. Với trường hợp UI: khi đã có 9 ảnh xong và vừa chụp ảnh thứ 10 (`images.size = 9`, `pendingImageCount = 1`), chạm nút chụp thấy màn hình lóe trắng dù `TakePhoto` bị bỏ qua.
- **Đề xuất sửa**:
  - Trong `importImages()`: giữ `normalizeMutex` (hoặc tính `remainingSlots = (MAX_CAPTURE_IMAGES - _state.value.images.size - _state.value.pendingImageCount).coerceAtLeast(0)` và kiểm tra lại giới hạn trước mỗi lần `updateImages`).
  - Trong `CaptureExperience.kt`: tính `val canAddImages = state.images.size + state.pendingImageCount < MAX_CAPTURE_IMAGES` (và chỉ bật `isShutterFlashing` khi thực sự phát `CaptureEffect.CapturePhoto` hoặc `ShutterReleased`).

---

### 3. [Cao] `Continue` khi `pendingImageCount > 0`: chạm nhiều lần mở trùng màn hình Editor; bấm Back/Discard trong lúc `Continue` chờ sẽ hồi sinh bản nháp đã xóa và vẫn điều hướng sang Editor

- **Vị trí**:
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureViewModel.kt:692-696`
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureViewModel.kt:698-710`
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureExperience.kt:535-568`
- **Mô tả**:
  1. `continueToEditor()` tạm dừng ở `_state.first { it.pendingImageCount == 0 }` nhưng không đặt trạng thái khóa/loading cho nút Continue và không hủy/chặn lần gọi trùng. Khi người dùng chạm "Tiếp tục" lúc ảnh cuối đang chuẩn hóa nền, UI không có phản hồi nào trong 0,5–2 s -> người dùng chạm thêm lần nữa sẽ tạo nhiều coroutine cùng chờ, rồi cùng gửi nhiều `CaptureEffect.NavigateEditor(draftId)`. Vì `Navigation.kt:151-153` chỉ `popUpTo(CAPTURE)` ở lần điều hướng đầu, lần gửi thứ hai đẩy thêm một màn hình `TransactionEditorScreen` trùng lên back stack.
  2. Nếu trong lúc `continueToEditor()` đang chờ, người dùng đổi ý bấm **Back / Hủy** (`discardAndNavigateBack()`), việc hủy `pendingNormalizations` làm khối `finally` giảm `pendingImageCount` về `0` -> **đánh thức `continueToEditor()`** đang treo! Coroutine này tiếp tục gọi `persistImages(_state.value.images)` (ghi lại bản nháp vừa bị `draftStore.delete(draftId)` xóa) rồi gửi `CaptureEffect.NavigateEditor(draftId)` ngay cạnh `NavigateBack`.
  3. Khi vừa chụp tấm đầu tiên (`images.isEmpty() && pendingImageCount > 0`), `CaptureBottomControls` (dòng 535–545) vẫn hiển thị nút **"Bỏ qua ảnh"** (`capture_skip_photos`) nhưng bấm vào lại gọi `Continue` — chờ tấm ảnh đang xử lý xong rồi đi vào Editor **kèm tấm ảnh đó**.
- **Kịch bản tái hiện**:
  - **Mở trùng Editor**:
    1. Đã có 1 ảnh, chụp thêm ảnh 2 (`ShutterReleased` -> `isProcessing = false`, `pendingImageCount = 1`).
    2. Chạm **"Tiếp tục (1 ảnh)"** 2 lần liên tiếp trong lúc ảnh 2 đang chuẩn hóa.
    3. Khi ảnh 2 xong (`pendingImageCount == 0`), cả 2 coroutine `continueToEditor` đều phát `CaptureEffect.NavigateEditor(draftId)` -> 2 màn hình Editor chồng lên nhau.
  - **Hồi sinh bản nháp khi hủy**:
    1. Chụp ảnh 1 (`images = []`, `pendingImageCount = 1`).
    2. Chạm nút dưới cùng (đang hiện **"Bỏ qua ảnh"** -> gọi `Continue`), rồi ngay lập tức bấm **Hủy** (Back).
    3. `discardAndNavigateBack()` hủy job nền -> `pendingImageCount` về `0` -> `continueToEditor()` thức dậy, lưu lại bản nháp vào `draftStore` và phát `NavigateEditor(draftId)` sau khi đã phát `NavigateBack`.
- **Đề xuất sửa**:
  - Lưu `continueJob: Job?` trong `CaptureViewModel`; bỏ qua nếu `continueJob?.isActive == true`, hủy `continueJob` trong `discardAndNavigateBack()`, và thêm cờ trạng thái (ví dụ `isContinuing: Boolean`) để vô hiệu hóa nút và hiện tiến trình trong lúc chờ.
  - Ở `CaptureBottomControls`: khi `state.images.isEmpty() && state.pendingImageCount > 0`, hiển thị nút Continue (với tổng số ảnh `images.size + pendingImageCount`) thay vì "Bỏ qua ảnh".

---

### 4. [Cao] Bấm Back / Discard khi có ảnh đang chụp hoặc chuẩn hóa nền: bỏ qua hộp thoại xác nhận, bỏ sót file tạm đang chụp, race xóa file với `normalize()` trên `Dispatchers.IO`, và `PhotoCaptured` muộn hồi sinh bản nháp

- **Vị trí**:
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureViewModel.kt:243-252`
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureViewModel.kt:272-275`
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureViewModel.kt:573-585`
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureViewModel.kt:698-710`
  - `app/src/main/java/com/billlocket/app/media/AndroidMediaStore.kt:362-365`
- **Mô tả**:
  1. `CaptureAction.Back` (dòng 272–275) chỉ kiểm tra `if (_state.value.images.isEmpty())` mà không kiểm tra `_state.value.pendingImageCount == 0`. Vừa chụp ảnh đầu tiên xong (ảnh đang ghi đĩa hoặc chuẩn hóa nền), bấm Back sẽ **hủy thẳng mà không hiện hộp thoại xác nhận**.
  2. `discardAndNavigateBack()` chỉ hủy và xóa các ảnh đã vào `pendingNormalizations` và `_state.value.images`. Những ảnh đã qua `prepareCapture()` / `ShutterReleased` nhưng CameraX chưa gọi `onImageSaved` (`PhotoCaptured`) không nằm trong cả 2 tập trên -> file tạm `media-staging/<opId>/<imageId>.tmp` không bị xóa. Hơn nữa, nếu `onImageSaved` đến trong lúc màn hình đang chạy hiệu ứng thoát (`CaptureViewModel` chưa `onCleared`), `PhotoCaptured` vẫn chạy `normalizeInBackground` -> `persistImages()` tạo lại bản nháp mới trong `SharedPreferencesTransactionDraftStore` sau khi `draftStore.delete(draftId)` đã chạy.
  3. Với các job đang chạy trong `pendingNormalizations`, dòng 702–705 gọi `job.cancel()` rồi gọi ngay `mediaStore.discardStaged(staged)` **mà không `job.join()`**. Vì `AndroidMediaStore.normalize()` chạy I/O đồng bộ trong `withContext(Dispatchers.IO)` không kiểm tra cancellation giữa chừng, `discardStaged` (gọi `deleteTree`) chạy song song với `compress()` (gọi `file.parentFile?.mkdirs()` ở `AndroidMediaStore.kt:363` rồi ghi `.normalized` và `moveReplacing`), có thể tạo lại thư mục/file mồ côi sau khi đã xóa hoặc làm `check(target.delete())` trong `deleteTree` thất bại.
- **Kịch bản tái hiện**:
  1. Mở màn hình chụp mới (`images = []`), bấm nút chụp ảnh 1.
  2. Ngay sau `onCaptureStarted` (`pendingImageCount = 1`, `images = []`), bấm nút **Hủy** / Back hệ thống.
  3. Không có hộp thoại xác nhận nào hiện ra; `discardAndNavigateBack()` chạy ngay khi CameraX chưa ghi xong file (hoặc đang chạy `normalize` trên `Dispatchers.IO`), bỏ sót file tạm hoặc chạy song song `deleteTree` với `compress`/`moveReplacing`; nếu `onImageSaved` kịp về trước khi `ViewModel` bị hủy, bản nháp bị ghi lại vào `SharedPreferences`.
- **Đề xuất sửa**:
  - Đổi điều kiện ở `Back`: `if (_state.value.images.isEmpty() && _state.value.pendingImageCount == 0 && !isCapturing)`.
  - Theo dõi danh sách/map `inFlightCaptures: MutableMap<String, StagedMedia>` từ lúc `prepareCapture()` tạo `staged` cho đến khi xong/hủy, đánh dấu cờ `isDiscarding = true` trong `discardAndNavigateBack()` để bỏ qua và `discardStaged` mọi `PhotoCaptured` đến muộn.
  - Dùng `job.cancelAndJoin()` trước khi gọi `mediaStore.discardStaged(staged)` trong `discardAndNavigateBack()`.

---

### 5. [Trung bình] `sessionFix` bị gia hạn vô hạn mỗi lần tái sử dụng (mất hiệu lực mốc 5 phút) và làm rò rỉ job `deviceLocation.current()` sau 30 giây

- **Vị trí**:
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureViewModel.kt:350-369`
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureViewModel.kt:429-449`
- **Mô tả**:
  Khi ảnh mới chụp ở thời điểm `now` nằm trong khoảng `30 s < (now - lần lấy đầu) <= 5 phút`:
  1. `prepareCapture()` gọi `warmAutomaticLocation()`. Do đã quá `LOCATION_PREFETCH_MAX_AGE_MILLIS` (30 s), `warmAutomaticLocation()` khởi chạy một job `deviceLocation.current()` mới (`warmJob2`), rồi `createLocationWarmSnapshot()` chuyển `warmJob2` vào `snapshot.job` và đặt `pendingLocationJob = null`.
  2. Đến `normalizeAndAddNow()`, `removeSnapshot(imageId, cancelJob = false)` gỡ `snapshot` ra mà không hủy `warmJob2`. Dòng 429–431 thấy `snapshot.immediateResult == null`, liền lấy `freshSessionFix(now)` (trả về tọa độ cũ `Point A`) và vào nhánh `if (immediatePoint != null)` — **không hủy cũng không await `snapshot.job` (`warmJob2`)**. Lúc này không còn biến nào giữ tham chiếu tới `warmJob2` (kể cả `stopLocationWork()` hay `DiscardDraft` cũng không hủy được), nên `LocationManager.requestLocationUpdates` của `warmJob2` tiếp tục chạy ngầm tới 12 giây.
  3. Nghiêm trọng hơn, dòng 448 lại gọi `rememberSessionFix(immediatePoint, now)` với `now` hiện tại, **ghi đè `sessionFixAtEpochMillis = now`** bằng thời điểm tái sử dụng thay vì thời điểm đo thực tế. Mỗi lần chụp cách nhau dưới 5 phút lại kéo dài hạn dùng thêm 5 phút nữa — `sessionFix` không bao giờ hết hạn và không bao giờ cập nhật tọa độ mới dù người dùng đã di chuyển sang địa điểm khác.
- **Kịch bản tái hiện**:
  1. Tại `t = 0`: chụp ảnh 1 tại địa điểm A -> có `sessionFix = A`, `sessionFixAtEpochMillis = 0`.
  2. Tại `t = 4 phút 30 giây` (hoặc `t = 35 giây`), di chuyển tới địa điểm B và chụp ảnh 2:
     - `prepareCapture()` khởi chạy `warmJob2` lấy GPS mới.
     - `normalizeAndAddNow()` dùng `freshSessionFix(now)` trả về `A`, bỏ mặc `warmJob2` chạy rò rỉ không ai quản lý, gắn `A` cho ảnh 2 và đặt lại `sessionFixAtEpochMillis = 4 phút 30 giây`.
  3. Tại `t = 8 phút 30 giây`: chụp ảnh 3 -> vẫn nhận `A` (dù `A` đã đo từ 8 phút 30 giây trước, vượt quá `SESSION_FIX_MAX_AGE_MILLIS = 5 phút`).
- **Đề xuất sửa**:
  - Chỉ gọi `rememberSessionFix(point, now)` khi nhận được tọa độ **mới** từ `snapshot.immediateResult` / `completedOutcome` / `attachWarmedLocation` / `sessionRetryJob`, **không** gọi lại khi tái sử dụng `freshSessionFix`.
  - Nếu chọn tái sử dụng `freshSessionFix(now)` thì không gọi `warmAutomaticLocation()` trong `prepareCapture()` (hoặc hủy `snapshot.job` nếu không dùng); ngược lại nếu đã gọi `warmAutomaticLocation()` thì ưu tiên `snapshot.job` thay vì bỏ mặc nó.

---

### 6. [Trung bình] `CaptureFailed` sau `ShutterReleased` của ảnh trước làm mở khóa sớm `isProcessing = false` khi ảnh sau đang chụp

- **Vị trí**:
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureViewModel.kt:253-261`
- **Mô tả**:
  Ở chế độ MỚI, sau `ShutterReleased(staged1)`, `isProcessing` đã được đặt về `false` để người dùng bấm chụp ảnh 2 (`prepareCapture()` đặt lại `isProcessing = true`). Nếu lúc này CameraX gọi `onError` (`CaptureFailed(staged1)`) cho ảnh 1 (lỗi ghi JPEG sau khi đã chụp cảm biến), dòng 260 vẫn đặt vô điều kiện `isProcessing = false` và dòng 254 xóa `shotStartedAtNanos = null` — làm mở khóa sớm nút chụp trong khi ảnh 2 (hoặc `importImages`) đang xử lý và làm sai/mất số liệu đo của ảnh 2.
- **Kịch bản tái hiện**:
  1. Chụp ảnh 1 -> `onCaptureStarted` (`ShutterReleased(staged1)`) đặt `isProcessing = false`, `pendingImageCount = 1`.
  2. Người dùng lập tức bấm chụp ảnh 2 -> `prepareCapture()` đặt `isProcessing = true`, `shotStartedAtNanos = t2`, gửi `CapturePhoto(staged2)`.
  3. Trước khi ảnh 2 phát `onCaptureStarted`, ảnh 1 gặp lỗi lưu file -> `onError` phát `CaptureFailed(staged1)`.
  4. `CaptureFailed` trừ `pendingImageCount` về `0` (đúng), nhưng đồng thời đặt `isProcessing = false` dù ảnh 2 vẫn đang chờ màn trập (và xóa `shotStartedAtNanos` của ảnh 2).
- **Đề xuất sửa**:
  - Lưu `val hadReleased = releasedShutters.remove(action.staged.imageId.value)`. Chỉ đặt `isProcessing = false` và `shotStartedAtNanos = null` khi `!hadReleased` (tức lỗi xảy ra trước khi ảnh đó mở khóa màn trập).

---

### 7. [Trung bình] Race ghi đè `TransactionDraftStore` giữa `applyLocation()` (gắn vị trí nền/bù) và `persistImages()` có thể làm mất vị trí vừa gắn trên đĩa

- **Vị trí**:
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureViewModel.kt:441, 464, 475`
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureViewModel.kt:551-561`
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureViewModel.kt:613`
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureViewModel.kt:680, 712-720`
- **Mô tả**:
  `applyLocation()` (được gọi từ `attachWarmedLocation` và `backfillSessionFix` — cả hai chạy coroutine riêng ngoài `normalizeMutex`) cập nhật từng ảnh nguyên tử bằng `draftStore.updateImageLocation()`. Trong khi đó `persistImages(images)` (được gọi từ `updateImages()`, `removeImage()`, `moveImage()`) lại `load()` rồi `save()` ghi đè **toàn bộ danh sách `images`** bằng bản chụp `images` lấy trước khi `draftStore.load()` tạm dừng trên `Dispatchers.IO`.
  Nếu `applyLocation(img1, loc)` ghi `loc` vào `draftStore` xong trong lúc `persistImages([img1(loc=null), img2])` của ảnh 2 đang chờ `draftStore.mutex`, lệnh `draftStore.save()` ngay sau đó sẽ ghi đè `img1.confirmedLocation` trên đĩa về `null`, trong khi UI vẫn hiện badge xanh `Attached`.
- **Kịch bản tái hiện**:
  1. Ảnh 1 đã xong chuẩn hóa với `confirmedLocation = null` và đang chờ trong `awaitingSessionFix` (hoặc `attachWarmedLocation`).
  2. Ảnh 2 chuẩn hóa xong, gọi `updateImages([img1(loc=null), img2])`; `_state` cập nhật xong và `persistImages` tạm dừng ở `draftStore.load()` (IO).
  3. Cùng lúc đó, `sessionRetryJob` / `attachWarmedLocation` lấy được tọa độ và chạy `applyLocation(img1.id, loc)` -> `draftStore.updateImageLocation()` ghi `loc` vào `SharedPreferences` rồi cập nhật `_state` sang `Attached`.
  4. `persistImages([img1(loc=null), img2])` tiếp tục chạy `draftStore.save(...)` -> xóa mất `confirmedLocation` của ảnh 1 trong `SharedPreferences`. Nếu người dùng thoát app/bị hệ điều hành thu hồi tiến trình rồi mở lại bản nháp trước khi kịp bấm `Continue`, vị trí ảnh 1 bị mất.
- **Đề xuất sửa**:
  - Đồng bộ hóa các thao tác đọc-sửa-ghi `draftStore` của `CaptureViewModel` qua cùng một `Mutex` (hoặc truyền transform/đọc `_state.value.images` bên trong khóa `draftMutex`, hoặc hợp nhất `confirmedLocation` đã lưu trong `draftStore` khi `persistImages` lưu).

---

### 8. [Trung bình] Chip bật vị trí (`ToggleAutomaticLocation`): ghi sớm `ENABLED` trước khi có quyền và không có đường mở Cài đặt khi quyền vị trí bị từ chối vĩnh viễn

- **Vị trí**:
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureViewModel.kt:202-211`
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureViewModel.kt:225-241`
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureExperience.kt:123-125`
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureExperience.kt:162-167`
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureExperience.kt:238-259`
- **Mô tả**:
  1. Khi chạm chip **"Vị trí tắt"**, `ToggleAutomaticLocation` lập tức ghi `locationPreference.set(ENABLED)` và đặt `autoLocationEnabled = true` **trước khi** kết quả xin quyền hệ thống trả về. Nếu có ảnh đang chụp chờ `onImageSaved` (`PhotoCaptured`) về trong lúc hộp thoại xin quyền đang mở, dòng 244 đọc `locationPreference.get() == ENABLED` -> `attach = true` dù chưa có quyền; hoặc nếu tiến trình bị đóng khi hộp thoại đang mở, preference bị lưu kẹt là `ENABLED` dù không có quyền.
  2. Khi người dùng đã từ chối quyền vị trí 2 lần trên Android 11+ (từ chối vĩnh viễn), chạm lại chip **"Vị trí tắt"** chỉ gọi `locationPermissionLauncher.launch(...)` — Android lập tức trả `granted = false` mà không hiện hộp thoại nào. Khác với quyền camera (có `DENIED_PERMANENTLY` -> `CaptureEffect.OpenAppSettings`), luồng vị trí không kiểm tra `shouldShowRequestPermissionRationale` và không có nút/hành động mở Cài đặt, nên chip như bị "liệt"; đồng thời dòng thông báo hiện `"Không có quyền vị trí. Ảnh vẫn được lưu."` (gây khó hiểu khi chưa chụp ảnh nào) và `CaptureAction.DismissLocationNotice` (dòng 241) không được gắn ở đâu trên UI.
- **Kịch bản tái hiện**:
  - **Ghi sớm `ENABLED`**:
    1. Vị trí đang TẮT và chưa cấp quyền vị trí. Chụp ảnh 1 (`ShutterReleased`), rồi trước khi `onImageSaved` trả về, chạm chip **"Vị trí tắt"**.
    2. `locationPreference` lập tức thành `ENABLED`; `PhotoCaptured` chạy với `attach = true` -> gọi `awaitSessionFix` dù người dùng chưa đồng ý cấp quyền (rồi nếu người dùng từ chối quyền trong lúc ảnh đang chuẩn hóa, kết hợp lỗi #1 sẽ vẫn gọi GPS retry).
  - **Từ chối vĩnh viễn**:
    1. Từ chối quyền vị trí 2 lần.
    2. Chạm chip **"Vị trí tắt"** để bật lại -> không có hộp thoại hệ thống hay nút mở Cài đặt; chip nháy rồi giữ nguyên "Vị trí tắt" kèm dòng `"Không có quyền vị trí. Ảnh vẫn được lưu."` không tắt được.
- **Đề xuất sửa**:
  - Chỉ gọi `locationPreference.set(ENABLED)` và đặt `autoLocationEnabled = true` bên trong `LocationPermissionChanged(granted = true)` (dùng một cờ tạm như `pendingEnableLocation = true` khi bấm chip).
  - Phát hiện từ chối vĩnh viễn tương tự quyền camera (`!ActivityCompat.shouldShowRequestPermissionRationale(...)` sau khi đã yêu cầu và bị từ chối) để hiện hành động mở `CaptureEffect.OpenAppSettings` và gắn nút đóng gọi `DismissLocationNotice`.

---

### 9. [Thấp] Ảnh mới vào `awaitingSessionFix` trong lúc `sessionRetryJob` đang `delay(3 s)` sau lần thử thứ 8 bị đánh dấu `Unavailable` ngay mà không được thử lại lần nào

- **Vị trí**:
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureViewModel.kt:625-648`
- **Mô tả**:
  Trong `sessionRetryJob`, vòng `repeat(SESSION_RETRY_ATTEMPTS)` vẫn chạy `delay(SESSION_RETRY_DELAY_MILLIS)` (3 giây) sau cả lần thử cuối cùng (lần thứ 8) đã thất bại. Nếu một ảnh mới gọi `awaitSessionFix(imageId)` đúng trong 3 giây chờ thừa này, kiểm tra `if (sessionRetryJob?.isActive == true) return` sẽ thoát sớm mà không tạo lượt thử mới; ngay khi `delay` kết thúc, vòng `repeat` thoát và đánh dấu luôn ảnh mới là `Unavailable` với **0 lần thử**.
- **Kịch bản tái hiện**:
  1. Ảnh 1 vào `awaitSessionFix`, 8 lần `deviceLocation.current()` đều thất bại; `sessionRetryJob` đang ở `delay(3_000L)` của lần thứ 8.
  2. Trong cửa sổ 3 giây đó, ảnh 2 hoàn tất chuẩn hóa và gọi `awaitSessionFix(img2.id)`.
  3. Vài trăm ms sau, `delay(3_000L)` kết thúc -> `gaveUp` chứa cả `img2.id` -> ảnh 2 lập tức chuyển sang `Unavailable` mà chưa từng được gọi `deviceLocation.current()` lần nào.
- **Đề xuất sửa**:
  - Chỉ `delay(SESSION_RETRY_DELAY_MILLIS)` giữa các lần thử (`if (attempt < SESSION_RETRY_ATTEMPTS - 1) delay(...)`), hoặc kiểm tra xem có ảnh mới được thêm vào `awaitingSessionFix` trong lúc chạy để cấp thêm lượt thử cho ảnh mới.

---

### 10. [Thấp] Đổi `PerfFlags.captureOptimized` từ `true` sang `false` giữa `ShutterReleased` và `PhotoCaptured` làm `pendingImageCount` kẹt mãi > 0 (`Continue` treo vĩnh viễn)

- **Vị trí**:
  - `app/src/main/java/com/billlocket/app/feature/capture/CaptureViewModel.kt:242-252`
- **Mô tả**:
  `ShutterReleased` tăng `pendingImageCount` và thêm `imageId` vào `releasedShutters` khi `PerfFlags.captureOptimized == true`. Nếu cờ `PerfFlags.captureOptimized` bị đổi sang `false` (qua `PerfControlActivity` hoặc `adb` trong build perf/debug) trước khi `PhotoCaptured` đến, `PhotoCaptured` rẽ sang nhánh `else` (`normalizeAndAdd`) — nhánh này không bao giờ xóa `releasedShutters` và không giảm `pendingImageCount`. Khi đó ô chờ quay mãi và `Continue` (`_state.first { it.pendingImageCount == 0 }`) treo vĩnh viễn.
- **Kịch bản tái hiện**:
  1. Mở màn hình chụp ở chế độ MỚI (`captureOptimized = true`), chụp ảnh 1 -> `ShutterReleased` chạy (`pendingImageCount = 1`).
  2. Trước khi `PhotoCaptured` chạy, đổi `PerfFlags.captureOptimized` sang `false`.
  3. `PhotoCaptured` chạy nhánh CŨ `normalizeAndAdd` -> ảnh 1 xuất hiện trong `images`, nhưng `pendingImageCount` vẫn là `1` mãi mãi; bấm `Continue` bị treo vĩnh viễn.
- **Đề xuất sửa**:
  - Trong `PhotoCaptured`, kiểm tra `if (PerfFlags.captureOptimized || action.staged.imageId.value in releasedShutters)` (hoặc chốt `private val captureOptimized = PerfFlags.captureOptimized` một lần khi khởi tạo `CaptureViewModel`).

---

## Các điểm đã kiểm tra và không thấy lỗi

1. **Hành vi chế độ CŨ (`PerfFlags.captureOptimized = false`)**:
   - Đã rà soát toàn bộ các nhánh phụ thuộc `PerfFlags.captureOptimized` trong `CaptureViewModel.kt` và `AndroidMediaStore.kt`: ở chế độ CŨ, `ShutterReleased` không chạy, `PhotoCaptured` gọi `normalizeAndAdd` đồng bộ, `warmAutomaticLocation` giữ nguyên cơ chế chặn thử lại 30 s sau lỗi, `keepProcessing` luôn trả `false`, `freshSessionFix`/`rememberSessionFix` không có tác dụng, `attachWarmedLocation` hết 12 s chuyển thẳng `Unavailable` không retry, và `AndroidMediaStore.normalize` chạy đúng luồng cũ `decodeLegacy` -> `orient` -> `scaleLongEdge`.
   - Bộ unit test `:app:testDebugUnitTest --tests "com.billlocket.app.feature.transaction.Capture*" --tests "com.billlocket.app.media.DecodeSizingTest"` (gồm 3 bộ test cũ ghim chế độ CŨ và `CaptureOptimizedFlowTest`) chạy thành công toàn bộ.
2. **Giải mã `ImageDecoder` và xoay EXIF (`AndroidMediaStore.kt:84-92, 312-345`, `DecodeSizing.kt:22-37`)**:
   - Đã đối chiếu với mã nguồn AOSP `ImageDecoder.java` (SDK `android-36.1`) và hành vi `SkAndroidCodec::ExifOrientationBehavior::kRespect`: trên Android 9+ (API 28+), `ImageDecoder` tự áp hướng EXIF (kể cả 90°/180°/270° và lật gương) và trả kích thước đã xoay trong `info.size`, nên `DecodeSizing.fitLongEdge(size.width, size.height, PRIMARY_LONG_EDGE)` truyền vào `decoder.setTargetSize()` khớp hệ tọa độ sau xoay.
   - `DecodeSizing.decoderAppliedOrientation()` xử lý đúng cả trường hợp 90°/270° đã đảo trục lẫn ảnh vuông không xoay thừa; `decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE` tránh lỗi crash trên hardware bitmap khi nén JPEG; nhánh fallback `BitmapFactory` (API 26–27 hoặc ảnh PNG/WebP/HEIC) thu nhỏ trước rồi xoay cho kích thước đích nhất quán.
3. **Coil (`AsyncImage`) đọc file tạm `.tmp` qua `OwnedMediaContentProvider`**:
   - `AndroidMediaStore.normalize()` nén ra file riêng `${imageId}.normalized` rồi di chuyển thay thế nguyên tử (`ATOMIC_MOVE` / `REPLACE_EXISTING`) lên `${imageId}.tmp` **trước khi** trả `Outcome.Success`.
   - `CaptureViewModel` chỉ thêm `DraftImage` vào `_state.value.images` sau khi `normalize()` thành công, và `LocketDraftStrip` chỉ dựng `AsyncImage(image.previewUri)` cho `state.images` (ô chờ `pendingCount` chỉ hiện `CircularProgressIndicator`). Mỗi lần chụp có `operationId`/`imageId` riêng nên không có tình huống Coil đọc file đang bị ghi đè.
4. **Đóng hộp thoại hỏi vị trí (`DismissLocationConsent`)**:
   - Chạm ra ngoài `AlertDialog` gọi `DismissLocationConsent`, đặt `captureAfterLocationPermission = false`, ẩn hộp thoại và giữ nguyên `CaptureLocationChoice.UNKNOWN` thay vì khóa sang `DISABLED` vĩnh viễn.
5. **Ảnh nhập từ thư viện (`isImport = true`) không bị gắn nhầm vị trí phiên**:
   - `importImages()` truyền `attachCurrentLocation = false, isImport = true`, đặt trạng thái `NotRequested` và không đưa vào `awaitingSessionFix`.
6. **Xóa ảnh (`RemoveImage`) trong khi đang lấy vị trí nền**:
   - `removeImage()` hủy `activeLocationJobs[id]`, gỡ khỏi `awaitingSessionFix` và `locationStatusByImageId`; cả `applyLocation()` lẫn phần đánh dấu `Unavailable` cuối `sessionRetryJob` đều kiểm tra `current.images.any { it.id == id }` nên không tái tạo ảnh đã xóa hay để lại entry mồ côi trong map trạng thái.
