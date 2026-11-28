# Hướng dẫn tái lập toàn bộ phép đo hiệu năng BillLocket trên thiết bị thật

Tài liệu này hướng dẫn từng bước để nhóm tự chạy lại toàn bộ bộ đo hiệu năng (`S1`–`S9`) trên thiết bị Android thật, tách đóng góp từng kỹ thuật bằng `PerfFlags`, thu thập minh chứng (JSON, Perfetto trace, `dumpsys`, logcat) và điền số liệu vào Bảng A, Bảng B trong [BAO-CAO.md](BAO-CAO.md).

> **Cảnh báo dữ liệu:** Build `benchmark` dùng chung `applicationId = com.billlocket.app` với bản `debug`/`release` (do authority của ContentProvider được khai báo cố định). Khi cài bản `benchmark` hoặc chạy `PerfSeedActivity`, **bản ứng dụng cũ sẽ bị ghi đè và toàn bộ giao dịch hiện có trên máy sẽ bị xóa sạch**. Không chạy trên điện thoại đang lưu dữ liệu tài chính cá nhân.

---

## 1. Chuẩn bị môi trường máy tính và thiết bị thật

### 1.1. Môi trường trên Windows (PowerShell)

Dự án yêu cầu **JDK 17** và Android SDK API 35 (Build Tools 35.0.0). Trước khi chạy mọi lệnh Gradle, thiết lập biến môi trường trong phiên PowerShell hiện tại:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-17'
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$env:Path = "$env:JAVA_HOME\bin;$env:ANDROID_HOME\platform-tools;$env:ANDROID_HOME\cmdline-tools\latest\bin;$env:Path"

# Kiểm tra lại phiên bản Java và kết nối thiết bị
java -version
adb devices -l
```

Nếu dùng macOS/Linux hoặc Git Bash, đặt `JAVA_HOME` trỏ tới JDK 17 và `ANDROID_HOME` trỏ tới thư mục Android SDK; trên Git Bash (Windows), đặt thêm `export MSYS_NO_PATHCONV=1` để đường dẫn `/sdcard/...` trong `adb pull` không bị chuyển đổi sai.

### 1.2. Chuẩn bị thiết bị Android thật

1. Ghi lại thông số máy để điền vào Bảng 4.1 của `BAO-CAO.md`:
   ```powershell
   adb shell getprop ro.product.manufacturer
   adb shell getprop ro.product.model
   adb shell getprop ro.build.version.release
   adb shell getprop ro.build.version.sdk
   adb shell getprop ro.hardware.chipname
   adb shell cat /proc/meminfo | Select-String "MemTotal"
   adb shell dumpsys display | Select-String "mBaseDisplayInfo|refreshRate"
   ```
2. Đảm bảo pin > 50%; tắt sạc nhanh (nếu cắm nguồn chỉ để giữ kết nối USB), tắt chế độ tiết kiệm pin (*Battery Saver*) và chế độ hiệu năng ảo của hãng.
3. Bật **Chế độ máy bay (Airplane Mode)**, tắt Wi-Fi/Bluetooth, khóa xoay màn hình (dọc), đặt độ sáng cố định (~50%), đặt thời gian sáng màn hình tối đa (hoặc bật *Stay awake* trong *Developer Options*).
4. Đóng toàn bộ ứng dụng đang chạy nền trước mỗi phiên đo.
5. Nếu máy vừa chạy phiên đo dài và ấm lên, **nghỉ 2–3 phút** trước khi sang phiên tiếp theo để tránh giảm xung nhiệt (*thermal throttling*).

---

## 2. Build bản `benchmark` và đo kích thước APK (S9)

Không đo khởi động hay FPS trên bản `debug` (Compose debug chậm hơn bản phát hành nhiều lần). Luôn build biến thể `benchmark`:

```powershell
# Build APK benchmark (kế thừa release, ký bằng debug key, isDebuggable=false, profileable=true)
.\gradlew.bat :app:assembleBenchmark

# Cài sạch APK lên máy thật (gỡ bản cũ trước nếu khác chữ ký)
adb uninstall com.billlocket.app
adb install -r app\build\outputs\apk\benchmark\app-benchmark.apk
```

### Đo S9 — Kích thước APK và số phương thức DEX

```powershell
# Tổng quan kích thước file và kích thước tải về (download size)
& "$env:ANDROID_HOME\cmdline-tools\latest\bin\apkanalyzer.bat" apk summary app\build\outputs\apk\benchmark\app-benchmark.apk

# Dung lượng tải ước tính (byte)
& "$env:ANDROID_HOME\cmdline-tools\latest\bin\apkanalyzer.bat" apk download-size app\build\outputs\apk\benchmark\app-benchmark.apk

# Tổng số tham chiếu method trong các file DEX
& "$env:ANDROID_HOME\cmdline-tools\latest\bin\apkanalyzer.bat" dex references app\build\outputs\apk\benchmark\app-benchmark.apk
```

> Lưu kết quả S9 ở cả hai trạng thái: trước khi bật R8 (tại tag `perf-baseline` hoặc khi `isMinifyEnabled = false`) và sau khi bật R8 + `isShrinkResources = true`.
<!-- TODO lead: cập nhật đường dẫn hoặc task assembleRelease nếu W1 tách cấu hình R8 riêng giữa benchmark và release -->

---

## 3. Nạp bộ dữ liệu thử nghiệm D1 / D2 / D3 (`PerfSeedActivity`)

Macrobenchmark sẽ tự gọi `PerfSeedActivity` trong `@Before` dựa vào tham số `perfCount`, và tự bỏ qua nếu cơ sở dữ liệu đã nạp đúng `(count, seed, months)`. Tuy nhiên, khi đo thủ công (Perfetto, Android Studio Profiler, `dumpsys meminfo`/`gfxinfo`), bạn có thể nạp trực tiếp bằng `adb`:

```powershell
# D1: 1.000 giao dịch (~618 ảnh, 12 tháng)
adb shell am start -W -n com.billlocket.app/.perf.PerfSeedActivity --ei count 1000 --el seed 42 --ez confirmWipe true

# D2: 10.000 giao dịch (~6.151 ảnh, 36 tháng)
adb shell am start -W -n com.billlocket.app/.perf.PerfSeedActivity --ei count 10000 --el seed 42 --ez confirmWipe true

# D3: 50.000 giao dịch (~29.867 ảnh, 60 tháng)
adb shell am start -W -n com.billlocket.app/.perf.PerfSeedActivity --ei count 50000 --el seed 42 --ez confirmWipe true
```

Theo dõi tiến độ và xác nhận hoàn tất (chờ dòng `PERF_SEED_DONE`):

```powershell
adb logcat -d -s PerfSeed:I
```

- Muốn ép nạp lại dù đã trùng tham số (để xóa lại `cacheDir/image_cache` và ghi mới hoàn toàn), thêm `--ez force true`.
- Sau khi `PERF_SEED_DONE`, dừng tiến trình trước khi đo khởi động lạnh: `adb shell am force-stop com.billlocket.app`.

---

## 4. Bật/tắt từng kỹ thuật tối ưu qua `PerfFlags` và `PerfControlActivity`

Bản `benchmark` có thêm biểu tượng ứng dụng **BillLocket Perf** (`PerfControlActivity`) cho phép bật/tắt từng kỹ thuật bằng công tắc hoặc bằng lệnh `adb` (ứng dụng lưu cờ vào `SharedPreferences` rồi tự đóng ngay):

```powershell
# Tắt toàn bộ tối ưu dữ liệu (tương đương Baseline cho O1/FTS/O4)
adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity `
  --ez optimized false --ez fts false --ez aggregation false

# Chỉ bật Nhóm 1a (O1: SQL + Keyset, tìm kiếm dùng LIKE)
adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity `
  --ez optimized true --ez fts false --ez aggregation false

# Bật thêm Nhóm 2a (FTS4 bỏ dấu tiếng Việt)
adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity `
  --ez optimized true --ez fts true --ez aggregation false

# Bật thêm Nhóm 2b & 3a (Calendar SQL + distinctUntilChanged + Widget SQL)
adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity `
  --ez optimized true --ez fts true --ez aggregation true
```

> **Lưu ý:** Luôn chạy `adb shell am force-stop com.billlocket.app` sau khi đổi cờ `aggregation` (vì cờ `sqlAggregation` được đọc lúc khởi tạo `Flow` khi mở màn hình).
<!-- TODO lead: bổ sung các extra mới của PerfControlActivity từ W1 (lazy backup), W2 (paging/compose stability), W3 (widget/map H4/H7) sau khi merge -->

---

## 5. Chạy Macrobenchmark (S1, S2, S3, S4, S5, S6)

Module `:macrobenchmark` nhận các tham số dòng lệnh sau:

| Tham số | Mặc định | Giá trị hỗ trợ | Ý nghĩa |
| --- | --- | --- | --- |
| `perfCount` | `10000` | `1000`, `10000`, `50000` | Quy mô bộ dữ liệu D1 / D2 / D3 |
| `perfSeed` | `42` | Số nguyên 64-bit | Hạt giống sinh dữ liệu tất định |
| `perfIterations` | `10` | `5`, `10` | Số vòng lặp trong một phiên đo |
| `perfCompilation` | `none` | `none`, `baseline`, `full` | Chế độ biên dịch ART (`None`, `Partial(BaselineProfile)`, `Full`) |
| `perfQuery` | `cafe` | Chuỗi bất kỳ | Từ khóa tìm kiếm cho kịch bản S4 |

### 5.1. Chạy từng class benchmark trên thiết bị thật

```powershell
# S1 & S2 — Khởi động lạnh (COLD) và ấm (WARM)
.\gradlew.bat :macrobenchmark:connectedBenchmarkAndroidTest `
  -Pandroid.testInstrumentationRunnerArguments.class=com.billlocket.macrobenchmark.StartupBenchmark `
  -Pandroid.testInstrumentationRunnerArguments.perfCount=10000 `
  -Pandroid.testInstrumentationRunnerArguments.perfIterations=10 `
  -Pandroid.testInstrumentationRunnerArguments.perfCompilation=none

# S3 (cuộn Search) & S4 (tìm kiếm "cafe")
.\gradlew.bat :macrobenchmark:connectedBenchmarkAndroidTest `
  -Pandroid.testInstrumentationRunnerArguments.class=com.billlocket.macrobenchmark.SearchBenchmark `
  -Pandroid.testInstrumentationRunnerArguments.perfCount=10000 `
  -Pandroid.testInstrumentationRunnerArguments.perfIterations=10 `
  -Pandroid.testInstrumentationRunnerArguments.perfCompilation=none `
  -Pandroid.testInstrumentationRunnerArguments.perfQuery=cafe

# S3 (cuộn Home), S5 (Thống kê) & S6 (Bản đồ)
.\gradlew.bat :macrobenchmark:connectedBenchmarkAndroidTest `
  -Pandroid.testInstrumentationRunnerArguments.class=com.billlocket.macrobenchmark.NavigationBenchmark `
  -Pandroid.testInstrumentationRunnerArguments.perfCount=10000 `
  -Pandroid.testInstrumentationRunnerArguments.perfIterations=10 `
  -Pandroid.testInstrumentationRunnerArguments.perfCompilation=none
```

- Để chạy toàn bộ ba class cùng lúc, bỏ dòng `-Pandroid.testInstrumentationRunnerArguments.class=...`.
- Để đo hiệu quả riêng của **Baseline Profile** (Nhóm 4), đổi `-Pandroid.testInstrumentationRunnerArguments.perfCompilation=baseline`.
- **Chỉ khi thử nghiệm trên Emulator** (không dùng cho số liệu chính thức): thêm `-Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.suppressErrors=EMULATOR,UNLOCKED`.
<!-- TODO lead: bổ sung lệnh chạy BaselineProfileGenerator sau khi W1 hoàn thành module/task sinh Baseline Profile -->

### 5.2. Thu thập kết quả JSON và Perfetto trace

Sau khi lệnh kết thúc, Gradle tự kéo báo cáo JSON và các tệp `.perfetto-trace` về máy tính tại:

```text
macrobenchmark\build\outputs\connected_android_test_additional_output\benchmark\connected\<ten-thiet-bi>\
```

Sao chép file `*benchmarkData.json` (và tối thiểu 1 file `.perfetto-trace` đại diện) vào thư mục minh chứng theo cấu trúc:

```text
docs\assets\perf\<ten-moc-do>\
  ├── macro-d1-session1.json
  ├── macro-d2-session1.json
  ├── macro-d3-session1.json
  └── *.perfetto-trace
```

---

## 6. Chạy S8 — Truy vấn thuần DAO/Repository và kiểm thử đúng đắn

### 6.1. Đo S8 (`RepositoryQueryTimingTest`)

Kiểm thử này chạy trên build `debug` với cơ sở dữ liệu Room in-memory (không UI), đo lần lượt D1, D2, D3 ở cả các chế độ cũ và mới (`[old]`, `[sql]`, `[fts]`):

```powershell
# Xóa log cũ trước khi chạy để dễ lọc kết quả
adb logcat -c

.\gradlew.bat :app:connectedDebugAndroidTest `
  -Pandroid.testInstrumentationRunnerArguments.class=com.billlocket.app.perf.RepositoryQueryTimingTest `
  -Pandroid.testInstrumentationRunnerArguments.perfTiming=true `
  -Pandroid.testInstrumentationRunnerArguments.perfSizes=1000,10000,50000

# Trích xuất bảng kết quả từ logcat (quan trọng: Gradle gỡ APK test sau khi chạy xong nên file CSV trong /sdcard có thể bị xóa)
adb logcat -d -v raw PerfTiming:I '*:S' | Out-File -Encoding utf8 docs\assets\perf\real-device\s8-repository-timing.txt
```

> Lưu ý: Vì S8 chạy trên build `debug`, chỉ dùng số liệu S8 để so sánh **tương đối** trước/sau và xem tốc độ tăng theo quy mô $N$ (1k → 10k → 50k).

### 6.2. Chạy bộ kiểm thử xác minh tính đúng đắn, phát lại Flow và `EXPLAIN QUERY PLAN`

```powershell
# Kiểm chứng SQL/FTS trả kết quả giống hệt đường cũ + hỗ trợ tiếng Việt không dấu
.\gradlew.bat :app:connectedDebugAndroidTest `
  -Pandroid.testInstrumentationRunnerArguments.class=com.billlocket.app.perf.PageParityTest

# Kiểm chứng lịch tháng SQL + widget + không phát lại thừa khi ghi ngoài tháng
.\gradlew.bat :app:connectedDebugAndroidTest `
  -Pandroid.testInstrumentationRunnerArguments.class=com.billlocket.app.perf.CalendarFlowTest

# Kiểm chứng migration 1 -> 2 lập lại chỉ mục FTS4
.\gradlew.bat :app:connectedDebugAndroidTest `
  -Pandroid.testInstrumentationRunnerArguments.class=com.billlocket.app.data.local.SearchIndexMigrationTest
```

<!-- TODO lead: bổ sung lệnh chạy test EXPLAIN QUERY PLAN, bộ đếm Flow S7 (từ W3), test Paging 3 và recomposition count (từ W2) sau khi merge -->

---

## 7. Đo bổ sung bộ nhớ và khung hình bằng `dumpsys meminfo` & `dumpsys gfxinfo`

Kỹ thuật này bổ sung các chỉ số `TOTAL PSS`, `Java Heap`, `Native Heap`, `Graphics` và `% Janky frames` trên bản `benchmark` (tương đồng cách trình bày báo cáo chuẩn Android):

### 7.1. Đo khung hình (`dumpsys gfxinfo`) khi cuộn nhanh (S3)

```powershell
# 1. Mở ứng dụng, đi tới màn Tìm kiếm (hoặc Home) trên bộ dữ liệu D2/D3
# 2. Xóa bộ đếm khung hình cũ
adb shell dumpsys gfxinfo com.billlocket.app reset

# 3. Thực hiện thao tác cuộn nhanh (ví dụ 5 lần fling xuống và 5 lần fling lên)

# 4. Xuất số liệu khung hình
adb shell dumpsys gfxinfo com.billlocket.app | Select-String -Pattern "Total frames|Janky frames|percentile"
```

### 7.2. Đo bộ nhớ tiến trình (`dumpsys meminfo`)

```powershell
# Đo ngay sau khi hoàn tất thao tác cuộn hoặc tải màn hình (chưa ép GC để lấy đỉnh)
adb shell dumpsys meminfo com.billlocket.app | Select-String -Pattern "Java Heap:|Native Heap:|Graphics:|TOTAL PSS:|TOTAL RSS:"
```

- **Quy đổi đơn vị:** `dumpsys meminfo` báo cáo theo đơn vị **KB (KiB = 1.024 byte)**. Để đổi sang MB (MiB), chia cho `1024`.
- Mỗi kịch bản đo lặp 3 lần (giữa mỗi lần `am force-stop` rồi mở lại) và lấy giá trị trung vị.

---

## 8. Quy tắc thống kê (3 phiên × 10 lần) và tách đóng góp

1. **Quy tắc 3 phiên × 10 lần lặp:** Với mỗi cấu hình cần đưa vào Bảng A hoặc Bảng B, chạy 3 phiên độc lập (`perfIterations=10`), nghỉ nhiệt 2–3 phút giữa hai phiên.
2. **Kiểm tra độ ổn định giữa các phiên:** So sánh giá trị trung vị giữa 3 phiên. Nếu phiên nào lệch quá **15%** so với trung vị chung (thường do máy bị throttle hoặc tác vụ hệ thống chạy ngầm), loại bỏ phiên đó và chạy bù 1 phiên mới.
3. **Tổng hợp báo cáo:** Gộp 30 mẫu hợp lệ (hoặc lấy trung vị của 3 phiên tùy chỉ số) để báo cáo **Median (P50)** và **P90**.
4. **Thứ tự đo cho Bảng B (tại D2 = 10.000):**
   - Bước 1: Đo Baseline tại tag `perf-baseline` (hoặc bản chưa bật R8, toàn bộ `PerfFlags = false`, `perfCompilation = none`).
   - Bước 2–4: Trên cùng bản chưa bật R8 (hoặc ghi rõ nếu đo trên bản đã bật R8 — giữ cố định một điều kiện cho cả chuỗi), bật lũy tiến từng cờ `PerfFlags` với `perfCompilation = none`.
   - Bước 5: Tích hợp Paging 3 + ổn định Compose (`perfCompilation = none`).
   - Bước 6: Bật khởi tạo trì hoãn `AndroidPortableBackup` + R8 (`perfCompilation = none`).
   - Bước 7: Giữ nguyên APK bước 6, chuyển `perfCompilation = baseline` để tách riêng phần đóng góp của Baseline Profile.

---

## 9. Trích xuất nhanh từ JSON Macrobenchmark để điền Bảng A và Bảng B

Thay vì đọc thủ công hàng nghìn dòng trong `*benchmarkData.json`, chạy đoạn PowerShell sau để in gọn `median`, `min`, `max` và `P50/P90/P95/P99` cho toàn bộ file JSON trong một thư mục:

```powershell
$dir = "docs\assets\perf\real-device"
Get-ChildItem "$dir\*.json" | ForEach-Object {
    $j = Get-Content $_.FullName -Raw | ConvertFrom-Json
    Write-Output "=== $($_.Name) (model=$($j.context.build.model), sdk=$($j.context.build.version.sdk), comp=$($j.context.compilationMode)) ==="
    foreach ($b in $j.benchmarks) {
        Write-Output "  [$($b.className).$($b.name)] iters=$($b.repeatIterations)"
        foreach ($p in $b.metrics.PSObject.Properties) {
            $v = $p.Value
            Write-Output ("    {0}: min={1:N2}  med={2:N2}  max={3:N2}" -f $p.Name, $v.minimum, $v.median, $v.maximum)
        }
        foreach ($p in $b.sampledMetrics.PSObject.Properties) {
            $v = $p.Value
            Write-Output ("    {0}: P50={1:N2}  P90={2:N2}  P95={3:N2}  P99={4:N2}" -f $p.Name, $v.P50, $v.P90, $v.P95, $v.P99)
        }
    }
}
```

### Ánh xạ trường JSON sang Bảng A / Bảng B trong `BAO-CAO.md`

| Cột trong Bảng A / Bảng B | Tên benchmark & trường trong JSON / nguồn khác |
| --- | --- |
| S1 TTID / TTFD (ms) | `StartupBenchmark.startup[COLD]` → `timeToInitialDisplayMs.median`, `timeToFullDisplayMs.median` |
| S2 TTFD (ms) | `StartupBenchmark.startup[WARM]` → `timeToFullDisplayMs.median` |
| S3 Frame P90 (ms) | `SearchBenchmark.scrollResults` và `NavigationBenchmark.scrollHome` → `frameDurationCpuMs.P90` |
| S3 Janky frames (%) | `dumpsys gfxinfo` → dòng `Janky frames: ... (X.XX%)` |
| S4 Search `perf.page` (ms) | `SearchBenchmark.searchQuery` → `perf.pageSumMs.median` |
| S6 Map `perf.map.process` (ms) | `NavigationBenchmark.tabs` → `perf.map.processSumMs.median` |
| S8 `repo.page(all, 50)` (ms) | File log `PerfTiming` → dòng `<count>,repo.page(all,50)[old|sql],<median>,<p90>,...` |
| Heap max / PSS (MB) | JSON `memoryHeapSizeMaxKb.median / 1024` và `dumpsys meminfo` `TOTAL PSS / 1024` |
| S9 APK (MB) | `apkanalyzer apk summary` (quy đổi MB chia `1048576` hoặc ghi rõ theo `10^6`) |

Công thức tính phần trăm cải thiện cho cột **Cải thiện D3** (áp dụng cho chỉ số càng nhỏ càng tốt):

$$\text{Cải thiện (\%)} = \frac{\text{Giá trị trước} - \text{Giá trị sau}}{\text{Giá trị trước}} \times 100\%$$
