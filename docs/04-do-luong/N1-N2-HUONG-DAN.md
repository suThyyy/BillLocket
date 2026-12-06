# Hướng dẫn đo hiệu năng N1 (Pipeline ảnh AI) và N2 (Cache bền + Quick Entry)

> Tài liệu hướng dẫn tái lập số đo cho bài toán **N1** và **N2 phía app** (tham chiếu `docs/07-mo-rong/KE-HOACH-MO-RONG.md` mục 3 và `docs/04-do-luong/21-PERFORMANCE-MEASUREMENT-PLAN.md`).

---

## 1. Chuẩn bị môi trường build

- Máy Windows cài JDK 25 mặc định không chạy được Gradle 8.11; luôn đặt `JAVA_HOME` tới JBR của Android Studio:
  ```powershell
  $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
  ```
- Bảo đảm đã copy `secrets.properties` và `local.properties` vào thư mục gốc repo (không commit).
- Build APK đo chính thức (**benchmark**, bật R8, không debuggable):
  ```powershell
  .\gradlew.bat :app:assembleBenchmark
  adb install -r app\build\outputs\apk\benchmark\app-benchmark.apk
  ```
- Build APK debug (khi cần chạy `connectedDebugAndroidTest`):
  ```powershell
  .\gradlew.bat :app:assembleDebug
  ```

---

## 2. Công tắc `PerfFlags` (CŨ / MỚI trên cùng một APK)

Các cờ N1/N2 có thể bật/tắt bằng giao diện **BillLocket Perf** (`PerfControlActivity`) hoặc qua `adb`:

```bash
# Đặt toàn bộ cờ N1/N2 về CŨ (baseline) hoặc MỚI
adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity \
  --ez aiImage false --ez aiCache false --ez quickEntryRule false

adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity \
  --ez aiImage true --ez aiWebp false --ei aiQuality 85 --ez aiCache true --ez quickEntryRule true

# Thử nghiệm WebP lossy (chỉ có tác dụng khi aiImage=true)
adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity \
  --ez aiImage true --ez aiWebp true --ei aiQuality 85
```

| Extra | Flag trong `PerfFlags` | CŨ | MỚI |
|---|---|---|---|
| `aiImage` | `aiImagePipelineOptimized` | BitmapFactory ≤ 2048 px q90, `inSampleSize` cũ, mở file 3 lần, chạy song song ML Kit | API 28+ `ImageDecoder` ≤ 1600 px (API 26–27 `BitmapFactory` `inSampleSize` đúng), mở 1 lần, chỉ fallback ML Kit khi AI server lỗi |
| `aiWebp` | `aiImageUseWebp` | `false` (JPEG) | `true` (WebP lossy, không EXIF/GPS) |
| `aiQuality` | `aiImageQuality` | mặc định `85` | cấu hình `50..100` |
| `aiCache` | `aiPersistentCache` | Chỉ cache RAM | Cache đĩa SHA-256 trong `cacheDir/ai-cache/` (JSON, LRU theo `mtime`) |
| `quickEntryRule` | `quickEntryRuleFirst` | Luôn gọi AI server | Tách cục bộ số tiền + ngày + danh mục độ tin cậy cao trước; không chắc mới gọi server |

---

## 3. Đo N1 — Pipeline ảnh AI trên thiết bị

### 3.1. Đo lặp bằng `AiPipelineBenchActivity` (chạy được trên bản `benchmark` có R8)

1. Đẩy bộ ảnh hóa đơn thật (khuyến nghị ≥ 10 ảnh 12 MP / 4000×3000) lên thiết bị.
   - Trên Android 11+ (Scoped Storage), nên đẩy thẳng vào thư mục riêng của app để không cần cấp quyền bộ nhớ ngoài:
     ```bash
     adb shell mkdir -p /sdcard/Android/data/com.billlocket.app/files/n1-input
     adb push <thu-muc-anh-hoa-don>/. /sdcard/Android/data/com.billlocket.app/files/n1-input/
     ```
   - Hoặc đẩy vào `/sdcard/Download/billlocket-n1/` nếu thiết bị cho phép đọc thư mục Download.
2. Chạy đo lặp `n = 10` lần cho cả 3 chế độ (`old`, `new_jpeg`, `new_webp`):
   ```bash
   adb logcat -c
   adb shell am start -W -n com.billlocket.app/.perf.AiPipelineBenchActivity \
     --es inputDir /sdcard/Android/data/com.billlocket.app/files/n1-input \
     --ei iterations 10 --ei quality 85 --es modes old,new_jpeg,new_webp
   ```
   *(Để chạy thử nhanh không cần đẩy ảnh, thêm `--ez synthetic true` để tự sinh ảnh 4000×3000 có EXIF ROTATE_90 + GPS).*
3. Khi màn hình hiện `PERF_N1_DONE ...`, kéo file CSV và log tổng kết về máy:
   ```bash
   adb pull /sdcard/Android/data/com.billlocket.app/files/perf/n1_prepare_upload.csv .
   adb logcat -d -v raw PerfN1:I PerfStats:I '*:S' > n1_logcat.txt
   ```
   Các cột trong `n1_prepare_upload.csv`:
   `file,mode,iteration,elapsed_ms,upload_bytes,src_w,src_h,out_w,out_h,opens,native_before_kb,native_peak_delta_kb,native_after_kb`

> **Cảnh báo:** `connectedDebugAndroidTest` gỡ app khi chạy xong và xóa toàn bộ dữ liệu. Chỉ chạy trên emulator hoặc máy không có dữ liệu cần giữ.

### 3.2. Đo lặp và kiểm thử đúng chức năng bằng Instrumentation Test (`androidTest`)

- Kiểm tra đúng chức năng trên ảnh 4000×3000 có EXIF ROTATE_90 + GPS (cạnh dài ≤ 1600, xoay đúng `1200x1600`, không còn EXIF/GPS):
  ```powershell
  $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
  .\gradlew.bat :app:connectedDebugAndroidTest `
    -Pandroid.testInstrumentationRunnerArguments.class=com.billlocket.app.feature.transaction.ai.AiImagePipelineTest#prepareUploadOptimized4000x3000CapsEdgeAppliesExifAndStripsMetadata
  ```
- Chạy benchmark qua `androidTest` (opt-in):
  ```powershell
  $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
  .\gradlew.bat :app:connectedDebugAndroidTest `
    -Pandroid.testInstrumentationRunnerArguments.class=com.billlocket.app.feature.transaction.ai.AiImagePipelineTest#benchmarkPrepareUploadOptIn `
    -Pandroid.testInstrumentationRunnerArguments.n1Bench=true `
    -Pandroid.testInstrumentationRunnerArguments.n1Iterations=10
  adb logcat -d -v raw PerfN1:I '*:S' > n1_androidtest.csv
  ```

### 3.3. Đo peak Native Heap lặp lại được (`PerfStats` + `dumpsys meminfo`)

Từ Android 8+, pixel của `Bitmap` nằm trên **Native Heap**. Có 2 cách đo bổ trợ nhau:

1. **Tự động trong app (`PerfStats`):** `ReceiptImagePreparer` đọc `Debug.getNativeHeapAllocatedSize()` trước khi giải mã, lấy mẫu mỗi 2 ms trong suốt quá trình decode/scale/compress để bắt đỉnh (`nativePeakDeltaKb`), và ghi log tag `PerfStats`:
   ```bash
   adb logcat -s PerfStats
   ```
2. **Đo ngoài tiến trình bằng `adb shell dumpsys meminfo`:**
   Chạy vòng lặp ghi mẫu mỗi 200 ms trong khi chạy `AiPipelineBenchActivity` hoặc khi chụp/chọn ảnh hóa đơn trong `TransactionEditor`:
   ```powershell
   # PowerShell trên máy host (chạy trước khi kích hoạt prepareUpload, dừng bằng Ctrl+C sau khi xong)
   while ($true) {
       $ts = Get-Date -Format "HH:mm:ss.fff"
       $line = adb shell dumpsys meminfo com.billlocket.app | Select-String "Native Heap"
       if ($line) { "$ts | $line" | Tee-Object -FilePath dumpsys_native_heap.log -Append }
       Start-Sleep -Milliseconds 200
   }
   ```
   Ghi lại giá trị lớn nhất của cột **Heap Alloc (KB)** và **Pss Total / Private Dirty (KB)** trên dòng `Native Heap` cho cả chế độ `CŨ` và `MỚI`, chạy ít nhất 3 phiên và buộc dừng app (`adb shell am force-stop com.billlocket.app`) giữa các chế độ.

### 3.4. Kiểm chứng loại bỏ chạy song song ML Kit

- Bật AI server trong Cài đặt app và gắn ảnh vào giao dịch chi mới:
  - **CŨ (`--ez aiImage false`):** cả `ReceiptAssistant` và `AndroidMlKitImageCategorySuggestionEngine` cùng chạy song song trên cùng ảnh.
  - **MỚI (`--ez aiImage true`):** chỉ `ReceiptAssistant` chạy; ML Kit không giải mã ảnh. Khi AI server tắt/chưa cấu hình hoặc trả lỗi/timeout, app tự fallback sang ML Kit.

---

## 4. Đo N2 phía app

### 4.1. Cache kết quả phân tích bền (`aiPersistentCache`)

- **Lý do chọn key là SHA-256 của byte file ảnh nguồn** (kết hợp danh sách id danh mục chi đang hoạt động đã sắp xếp và `locale`):
  - Nếu băm trên byte ảnh *đã chuẩn bị*, app vẫn phải chạy `prepareUpload` (decode + resize + nén, tốn CPU và native heap) trước mới biết có trúng cache hay không.
  - Băm trực tiếp luồng byte của file nguồn chỉ tốn ~2–5 ms và ~8 KB bộ đệm, không cấp phát `Bitmap`; khi trúng cache trên đĩa (`context.cacheDir/ai-cache/<sha256>.json`), app **bỏ qua hoàn toàn cả bước decode ảnh lẫn request HTTP**.
- **Quy trình đo qua khởi động lại:**
  1. Bật `--ez aiCache true`, mở app, chọn một ảnh hóa đơn đã kết nối AI server → log `PerfStats` ghi `ai.receiptCache mode=MỚI(MISS)`.
  2. Buộc dừng app: `adb shell am force-stop com.billlocket.app`.
  3. Mở lại app, chọn lại đúng ảnh đó → log `PerfStats` ghi `ai.receiptCache mode=MỚI(DISK_HIT)` với `0` request mạng và không có dòng `ai.prepareUpload`.
  4. Lặp lại với `--ez aiCache false` (CŨ) → sau khi force-stop phải chạy lại `ai.prepareUpload` và gửi lại request HTTP (`CŨ(MISS)`).

### 4.2. Quick Entry ưu tiên quy tắc (`quickEntryRuleFirst`) và bộ 100 câu tiếng Việt

- Chạy unit test đánh giá bộ 100 câu tiếng Việt (`app/src/test/resources/quick_entry_vi_100.json`):
  ```powershell
  $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
  .\gradlew.bat :app:testDebugUnitTest --tests "com.billlocket.app.feature.transaction.quickentry.QuickEntryRuleFirstEvaluationTest" --rerun-tasks
  ```
- Báo cáo chi tiết nằm trong stdout của test (`app/build/test-results/testDebugUnitTest/TEST-com.billlocket.app.feature.transaction.quickentry.QuickEntryRuleFirstEvaluationTest.xml`), gồm:
  - Tỷ lệ bypass cục bộ / tổng 100 câu (và tách theo 3 nhóm: `standard` 60 câu, `colloquial` 20 câu, `hard` 20 câu).
  - Độ chính xác trên nhánh quy tắc cho từng trường (số tiền, loại, ngày, danh mục, tài khoản) và số lần sai số tiền im lặng (`silent_wrong` bắt buộc = 0).
  - Độ trễ trung bình phía quy tắc (ms/câu) so với ~500–1.300 ms khi gọi `qwen35-4b` ở chế độ CŨ (`--ez quickEntryRule false`).
