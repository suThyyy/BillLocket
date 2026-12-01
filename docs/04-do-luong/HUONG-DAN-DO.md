# Hướng dẫn tái lập toàn bộ phép đo hiệu năng BillLocket trên thiết bị thật

Tài liệu này hướng dẫn từng bước để nhóm tự chạy lại toàn bộ bộ đo hiệu năng (`S1`–`S9`; chụp ảnh, vị trí, bấm Lưu và khởi động đợt 2 ở §11) trên thiết bị Android thật, tách đóng góp từng kỹ thuật bằng `PerfFlags`, thu thập minh chứng (JSON, Perfetto trace, `dumpsys`, logcat) và điền số liệu vào Bảng A, Bảng B trong [BAO-CAO.md](../01-bao-cao/BAO-CAO.md).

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

Cờ `-PperfNoMinify=true` trong `app/build.gradle.kts` cho phép build biến thể `release` hoặc `benchmark` **không bật R8/shrinkResources** trên cùng một commit để đối sánh S9 và tách đóng góp R8 trong Bảng B:

```powershell
# Build KHÔNG R8 (trước tối ưu đóng gói)
.\gradlew.bat :app:assembleRelease :app:assembleBenchmark -PperfNoMinify=true

# Build CÓ R8 + isShrinkResources (mặc định)
.\gradlew.bat :app:assembleRelease :app:assembleBenchmark

# Đo bằng apkanalyzer (nếu máy có cài Android SDK cmdline-tools)
& "$env:ANDROID_HOME\cmdline-tools\latest\bin\apkanalyzer.bat" apk summary app\build\outputs\apk\release\app-release-unsigned.apk
& "$env:ANDROID_HOME\cmdline-tools\latest\bin\apkanalyzer.bat" apk download-size app\build\outputs\apk\release\app-release-unsigned.apk
& "$env:ANDROID_HOME\cmdline-tools\latest\bin\apkanalyzer.bat" dex references app\build\outputs\apk\release\app-release-unsigned.apk
```

> Nếu máy không cài `cmdline-tools`/`apkanalyzer`, có thể đọc trực tiếp kích thước tệp, số tệp `classes*.dex`, tổng `method_ids_size`/`class_defs_size` trong header DEX và dung lượng nén `res/` + `resources.arsc` bằng Python (`zipfile`).

---

## 3. Nạp bộ dữ liệu thử nghiệm D1 / D2 / D3 (`PerfSeedActivity`)

Macrobenchmark sẽ tự gọi `PerfSeedActivity` trong `@Before` dựa vào tham số `perfCount`, và tự bỏ qua nếu cơ sở dữ liệu đã nạp đúng `(count, seed, months)`. Tuy nhiên, khi đo thủ công (Perfetto, Android Studio Profiler, `dumpsys meminfo`/`gfxinfo`), bạn có thể nạp trực tiếp bằng `adb`:

```powershell
# Từ 29/11 (PerfSeedSpec VERSION 2): mật độ cố định ~280 giao dịch/tháng (người ghi chép kỹ), chỉ tăng số năm.
# D1: 1.000 giao dịch, 12 tháng (người dùng phổ thông)
adb shell am start -W -n com.billlocket.app/.perf.PerfSeedActivity --ei count 1000 --el seed 42 --ez confirmWipe true

# D2: 10.000 giao dịch, 36 tháng (3 năm)
adb shell am start -W -n com.billlocket.app/.perf.PerfSeedActivity --ei count 10000 --el seed 42 --ez confirmWipe true

# D2b: 20.000 giao dịch, 72 tháng (6 năm) — bộ dữ liệu dùng cho demo
adb shell am start -W -n com.billlocket.app/.perf.PerfSeedActivity --ei count 20000 --el seed 42 --ez confirmWipe true

# D3: 50.000 giao dịch, 179 tháng (~15 năm) — giới hạn trên, không phải người dùng điển hình
adb shell am start -W -n com.billlocket.app/.perf.PerfSeedActivity --ei count 50000 --el seed 42 --ez confirmWipe true
```

### 3.1. Chuẩn bị demo

Demo dùng **một** bản `benchmark` và gạt công tắc CŨ/MỚI (xem [KICH-BAN-DEMO.md](../02-thuyet-trinh/KICH-BAN-DEMO.md)). Build type `before` (`com.billlocket.app.before`, không R8, cờ tắt) vẫn còn trong repo nhưng **không dùng cho demo** nữa.

**Cảnh báo:** `com.billlocket.app` trùng tên gói với app BillLocket cũ nếu máy đã cài sẵn. Cài bản benchmark, hoặc chạy `tools/perf-run-*.ps1` (script có `pm clear` và `uninstall`), sẽ **xóa dữ liệu của app cũ**. Phải sao lưu trước.

Theo dõi tiến độ và xác nhận hoàn tất (chờ dòng `PERF_SEED_DONE`):

```powershell
adb logcat -d -s PerfSeed:I
```

- Muốn ép nạp lại dù đã trùng tham số (để xóa lại `cacheDir/image_cache` và ghi mới hoàn toàn), thêm `--ez force true`.
- Sau khi `PERF_SEED_DONE`, dừng tiến trình trước khi đo khởi động lạnh: `adb shell am force-stop com.billlocket.app`.

---

## 4. Bật/tắt từng kỹ thuật tối ưu qua `PerfFlags` và `PerfControlActivity`

Bản `benchmark` cung cấp **8 cờ bật/tắt độc lập** (`optimized`, `fts`, `aggregation`, `paging`, `deferredStartup`, `capture`, `location`, `save`; thêm `all` để đặt cả tám, tương ứng nút "Tất cả CŨ"/"Tất cả MỚI") trong `PerfControlActivity` (biểu tượng **BillLocket Perf**), cho phép đặt bằng công tắc giao diện hoặc lệnh `adb` (ứng dụng lưu vào `SharedPreferences` rồi tự đóng ngay và in `PERF_FLAGS mode=... paging=... deferredStartup=...`):

```powershell
# Tắt toàn bộ tối ưu dữ liệu + khởi tạo trì hoãn (cấu hình cũ)
adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity `
  --ez optimized false --ez fts false --ez aggregation false --ez paging false --ez deferredStartup false

# Chỉ bật Nhóm 1a (O1: SQL + Keyset, tìm kiếm dùng LIKE)
adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity `
  --ez optimized true --ez fts false --ez aggregation false --ez paging false --ez deferredStartup false

# Bật thêm Nhóm 2a (FTS4 bỏ dấu tiếng Việt)
adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity `
  --ez optimized true --ez fts true --ez aggregation false --ez paging false --ez deferredStartup false

# Bật thêm Nhóm 2b & 3a/3b (Calendar/Widget/Map SQL + distinctUntilChanged) và Nhóm 1b (Paging 3 Keyset)
adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity `
  --ez optimized true --ez fts true --ez aggregation true --ez paging true --ez deferredStartup false

# Bật đầy đủ cả nhóm khởi động (cờ deferredStartup)
adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity `
  --ez optimized true --ez fts true --ez aggregation true --ez paging true --ez deferredStartup true
```

> **Lưu ý hiệu lực cờ:**
> - `capture` và `location` đọc khi tạo màn chụp → mở lại màn chụp; `save` có hiệu lực ngay. Khi đo một cờ trong cặp `capture`/`location`, ghim cờ còn lại ở `true`.
> - `location=false` là hành vi **trước cả đợt tối ưu chụp ảnh lần 1**.
> - `aggregation` và `paging` được đọc lúc mở màn hình (tạo `Flow` / `ViewModel`) → cần mở lại màn hình hoặc `force-stop`.
> - `deferredStartup` dùng `commit()` và chỉ đọc một lần trong `MainApplication.onCreate()` → **bắt buộc** chạy `adb shell am force-stop com.billlocket.app` sau khi đổi.
> - Khi chạy Macrobenchmark nối tiếp nhiều cấu hình trên cùng APK, truyền `-Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true` để Gradle không gỡ app (giữ nguyên `SharedPreferences` của `PerfFlags`).

---

## 5. Sinh Baseline Profile và chạy Macrobenchmark (S1–S6)

### 5.1. Sinh Baseline Profile (trước khi đo chế độ `perfCompilation=baseline`)

Trên thiết bị Android API 33+ (không cần root) hoặc API 28–32 (đã root), chạy tác vụ Gradle sau để thu thập `app/src/main/generated/baselineProfiles/baseline-prof.txt` và `startup-prof.txt`:

```powershell
# Máy thật (bỏ suppressErrors nếu là máy thật không mở khóa)
.\gradlew.bat :app:generateBaselineProfile

# Nếu chạy thử trên emulator
.\gradlew.bat :app:generateBaselineProfile `
  -Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.suppressErrors=EMULATOR
```

Do `mergeIntoMain = true`, hai tệp profile sinh ra sẽ tự động được đóng gói vào cả `release` lẫn `benchmark` ở lần build kế tiếp. Sau khi sinh profile xong, **cài lại bản `benchmark`** (`:app:installBenchmark`) trước khi chạy Macrobenchmark.

### 5.2. Tham số dòng lệnh của `:macrobenchmark`

| Tham số | Mặc định | Giá trị hỗ trợ | Ý nghĩa |
| --- | --- | --- | --- |
| `perfCount` | `10000` | `1000`, `10000`, `50000` | Quy mô bộ dữ liệu D1 / D2 / D3 |
| `perfSeed` | `42` | Số nguyên 64-bit | Hạt giống sinh dữ liệu tất định |
| `perfIterations` | `10` | `5`, `10` | Số vòng lặp trong một phiên đo |
| `perfCompilation` | `none` | `none`, `baseline`, `full` | Chế độ biên dịch ART (`None`, `Partial(BaselineProfile)`, `Full`) |
| `perfQuery` | `cafe` | Chuỗi bất kỳ | Từ khóa tìm kiếm cho kịch bản S4 |
| `perfDeferredStartup` | *(không đặt)* | `true`, `false` | Đặt trực tiếp `PerfFlags.deferredStartup` qua `PerfControlActivity` trong `ensureDataset()` |

### 5.3. Chạy nhanh bằng script tự động hóa (`tools/perf-run-macro.ps1` và `tools/perf-run-table-b.ps1`)

Repository đã cung cấp hai script PowerShell tự thiết lập `JAVA_HOME`/`ANDROID_HOME`, cài bản `benchmark` (tùy chọn `-NoMinify` hoặc `-SkipInstall`), đặt đủ 5 cờ `PerfFlags`, chạy `:macrobenchmark:connectedBenchmarkAndroidTest` và lưu JSON + `config.txt`:

```powershell
# Đo một cấu hình tùy ý (tham số: -OutName, -Count, -Iterations, -Compilation,
# -Optimized, -Fts, -Aggregation, -Paging, -Deferred, -NoMinify, -Class, -SkipInstall)

# Ví dụ: cấu hình cũ (không R8, tắt hết PerfFlags) ở D2, 10 vòng lặp
.\tools\perf-run-macro.ps1 -OutName macro-d2-old -Count 10000 -Iterations 10 `
  -Optimized false -Fts false -Aggregation false -Paging false -Deferred false -NoMinify

# Ví dụ: cấu hình mới (có R8, bật hết PerfFlags, chưa Baseline Profile)
.\tools\perf-run-macro.ps1 -OutName macro-d2-new -Count 10000 -Iterations 10

# Ví dụ: thêm Baseline Profile trên APK vừa cài (-SkipInstall)
.\tools\perf-run-macro.ps1 -OutName macro-d2-bp -Count 10000 -Iterations 10 -Compilation baseline -SkipInstall

# Chạy chuỗi lũy tiến Bảng B (R0 baseline -> R1 nhóm 1-3 -> R2 +R8 -> R3 +lazy init) tại D2:
.\tools\perf-run-table-b.ps1 -Count 10000 -Iterations 10
# Sau khi sinh Baseline Profile, chạy riêng bước cuối R4:
.\tools\perf-run-macro.ps1 -OutName tableB-R4-baselineprofile -Count 10000 -Iterations 10 -Compilation baseline
```

> **Lưu ý khi chạy trên máy thật:** Script `tools/perf-run-macro.ps1` hiện có dòng `-Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.suppressErrors=EMULATOR,UNLOCKED` và ghi đích vào `docs\assets\perf\final-emulator-api34\<OutName>`. Khi đo chính thức trên máy thật, đổi thư mục lưu đích sang `docs\assets\perf\real-device\<OutName>` và bỏ cờ `suppressErrors` (hoặc chạy trực tiếp lệnh Gradle ở mục 5.4).

### 5.4. Chạy thủ công từng class benchmark trên thiết bị thật

```powershell
# Cài trước APK benchmark và giữ app lại giữa các lượt để bảo toàn PerfFlags
.\gradlew.bat :app:installBenchmark

# S1 & S2 — Khởi động lạnh (COLD) và ấm (WARM)
.\gradlew.bat :macrobenchmark:connectedBenchmarkAndroidTest `
  -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true `
  -Pandroid.testInstrumentationRunnerArguments.class=com.billlocket.macrobenchmark.StartupBenchmark `
  -Pandroid.testInstrumentationRunnerArguments.perfCount=10000 `
  -Pandroid.testInstrumentationRunnerArguments.perfIterations=10 `
  -Pandroid.testInstrumentationRunnerArguments.perfCompilation=none

# S3 (cuộn Search) & S4 (tìm kiếm "cafe")
.\gradlew.bat :macrobenchmark:connectedBenchmarkAndroidTest `
  -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true `
  -Pandroid.testInstrumentationRunnerArguments.class=com.billlocket.macrobenchmark.SearchBenchmark `
  -Pandroid.testInstrumentationRunnerArguments.perfCount=10000 `
  -Pandroid.testInstrumentationRunnerArguments.perfIterations=10 `
  -Pandroid.testInstrumentationRunnerArguments.perfCompilation=none `
  -Pandroid.testInstrumentationRunnerArguments.perfQuery=cafe

# S3 (cuộn Home), S5 (Thống kê) & S6 (Bản đồ)
.\gradlew.bat :macrobenchmark:connectedBenchmarkAndroidTest `
  -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true `
  -Pandroid.testInstrumentationRunnerArguments.class=com.billlocket.macrobenchmark.NavigationBenchmark `
  -Pandroid.testInstrumentationRunnerArguments.perfCount=10000 `
  -Pandroid.testInstrumentationRunnerArguments.perfIterations=10 `
  -Pandroid.testInstrumentationRunnerArguments.perfCompilation=none
```

- Để chạy toàn bộ ba class cùng lúc, bỏ dòng `-Pandroid.testInstrumentationRunnerArguments.class=...`.
- Để đo riêng hiệu quả **Baseline Profile**, đổi `perfCompilation=baseline` (lưu ý: `BaselineProfileMode.Require` sẽ báo lỗi ngay nếu APK chưa đóng gói profile).
- Để đo riêng không R8 trên cùng commit, thêm `-PperfNoMinify=true` vào cả `:app:installBenchmark` và `:macrobenchmark:connectedBenchmarkAndroidTest`.
- **Chỉ khi thử trên Emulator:** thêm `-Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.suppressErrors=EMULATOR,UNLOCKED`.

### 5.5. Thu thập kết quả JSON và Perfetto trace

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

### 6.2. Chạy bộ kiểm thử xác minh tính đúng đắn, phát lại Flow (S7), `EXPLAIN QUERY PLAN` (N7) và Paging 3

| Kiểm thử (`com.billlocket.app.perf.*`) | Mục đích | Tag logcat thu kết quả |
| --- | --- | --- |
| `FlowEmissionTest` | Đối chứng tương đương H4/H5/H7 và đo số lần phát lại trước/sau `distinctUntilChanged` trên 4 Flow (S7) | `PerfTiming` |
| `QueryPlanTest` | Xuất `EXPLAIN QUERY PLAN` cho các truy vấn cốt lõi và đo thí nghiệm N7 (subquery ảnh đại diện ở 10k/50k) | `PerfQueryPlan` (và `PerfTiming`) |
| `SearchPagingTimingTest` | Đo thời gian từng trang và heap tăng thêm qua 40 trang Keyset (`TransactionPagingSource`) ở 10k/50k | `PerfPaging` |
| `PageParityTest` | Kiểm chứng SQL/FTS trả kết quả giống đường cũ và tìm không phân biệt dấu tiếng Việt | *(JUnit assert)* |
| `CalendarFlowTest` | Kiểm chứng lịch tháng SQL + widget + 0 lần phát lại thừa sau 5 lần ghi ngoài tháng | `PerfTiming` |
| `data.local.SearchIndexMigrationTest` | Kiểm chứng `MIGRATION_1_2` lập lại chỉ mục FTS4 từ dữ liệu v1 | *(JUnit assert)* |

```powershell
# 1) FlowEmissionTest (S7 + parity H4/H5/H7) — tag PerfTiming
adb logcat -c
.\gradlew.bat :app:connectedDebugAndroidTest `
  -Pandroid.testInstrumentationRunnerArguments.class=com.billlocket.app.perf.FlowEmissionTest
adb logcat -d -v raw PerfTiming:I '*:S'

# 2) QueryPlanTest (EXPLAIN QUERY PLAN + N7) — tag PerfQueryPlan
adb logcat -c
.\gradlew.bat :app:connectedDebugAndroidTest `
  -Pandroid.testInstrumentationRunnerArguments.class=com.billlocket.app.perf.QueryPlanTest `
  -Pandroid.testInstrumentationRunnerArguments.perfSizes=10000,50000
adb logcat -d -v raw PerfQueryPlan:I '*:S'

# 3) SearchPagingTimingTest (Paging 3 Keyset, 40 trang × 50 dòng) — tag PerfPaging
adb logcat -c
.\gradlew.bat :app:connectedDebugAndroidTest `
  -Pandroid.testInstrumentationRunnerArguments.class=com.billlocket.app.perf.SearchPagingTimingTest `
  -Pandroid.testInstrumentationRunnerArguments.perfTiming=true `
  -Pandroid.testInstrumentationRunnerArguments.perfSizes=10000,50000 `
  -Pandroid.testInstrumentationRunnerArguments.perfPages=40
adb logcat -d -v raw PerfPaging:I '*:S'

# 4) Bộ kiểm thử tương đương và migration
.\gradlew.bat :app:connectedDebugAndroidTest `
  -Pandroid.testInstrumentationRunnerArguments.class=com.billlocket.app.perf.PageParityTest,com.billlocket.app.perf.CalendarFlowTest,com.billlocket.app.data.local.SearchIndexMigrationTest
```

### 6.3. Xuất Compose Compiler Reports (N4 — không cần thiết bị)

```powershell
# Mặc định (Kotlin 2.0.21 bật Strong Skipping)
.\gradlew.bat :app:compileDebugKotlin --rerun -PcomposeReports=true "-Pkotlin.incremental=false"

# Thí nghiệm tắt Strong Skipping để đối chứng
.\gradlew.bat :app:compileDebugKotlin --rerun -PcomposeReports=true -PcomposeStrongSkipping=false "-Pkotlin.incremental=false"
```

Kết quả xuất tại `app\build\compose_compiler\` (`app_debug-module.json`, `-composables.txt/.csv`, `-classes.txt`). Trong PowerShell, cần đặt `"-Pkotlin.incremental=false"` trong ngoặc kép để tránh tách tham số tại dấu chấm.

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

---

## 10. Lưu ý tránh sự cố khi đo

1. **Không gọi `:baselineprofile:assemble` (hoặc `build`, `check`) khi đang có thiết bị đo nối vào:** Plugin `androidx.baselineprofile` gắn tác vụ thu thập trên thiết bị (`connectedNonMinifiedReleaseAndroidTest`) vào lifecycle `assemble` của module `:baselineprofile`, sẽ tự cài đè `nonMinifiedRelease` và xóa sạch bộ dữ liệu đang đo. Nếu chỉ muốn kiểm tra biên dịch, dùng đúng variant:
   ```powershell
   .\gradlew.bat :baselineprofile:assembleNonMinifiedRelease :baselineprofile:assembleBenchmarkRelease
   ```
   Trước khi chạy tổ hợp task Gradle lạ, luôn kiểm tra bằng cờ `--dry-run` (`-m`) để chắc chắn không có task `connected*`/`collect*`/`install*`.
2. **Kiểm tra dung lượng phân vùng `/data` trước mỗi đợt đo:** Dữ liệu 50.000 giao dịch cùng nhiều lần cài APK có thể làm đầy bộ nhớ máy ảo/thiết bị. Kiểm tra trước khi bắt đầu:
   ```powershell
   adb shell df -h /data
   ```
   Nếu phân vùng gần đầy (> 85–90%), dọn sạch bằng `adb shell pm clear com.billlocket.app` và `adb uninstall com.billlocket.app` trước khi cài lại bản `benchmark`.
3. **Luôn mở `MainActivity` tường minh qua `Perf.launchHome()`:** Vì bản `benchmark` đăng ký `PerfControlActivity` làm `LAUNCHER` thứ hai, hàm `startActivityAndWait()` không tham số của Macrobenchmark có thể mở nhầm `PerfControlActivity` khiến kiểm thử báo `Home list not shown`. Mọi benchmark mới và `BaselineProfileGenerator` đều phải khởi chạy tường minh `com.billlocket.app.MainActivity` qua `Perf.launchHome()`.
4. **Cấu hình PowerShell khi tự động hóa:** Đặt `$ErrorActionPreference = 'Continue'` (như trong `tools/perf-run-macro.ps1`) thay vì `'Stop'` để các cảnh báo `stderr` của Gradle không làm ngắt script giữa chừng, và kiểm tra lỗi qua `$LASTEXITCODE`. Với tham số Gradle có dấu chấm (như `-Pkotlin.incremental=false`), luôn bọc trong ngoặc kép `"-Pkotlin.incremental=false"`.

---

## 11. Đợt tối ưu 2: chụp ảnh, vị trí, bấm Lưu, khởi động

Cơ chế từng case: [GHI-CHU-DOT-2.md](GHI-CHU-DOT-2.md). Mọi phép đo chạy trên bản `benchmark`, cùng APK, chỉ đổi cờ của case. Kết quả điền vào Bảng 4.9 của báo cáo bằng cách thay `{{SO:…}}`.

### 11.1. Chuẩn bị

1. Cài `app-benchmark.apk`, nạp D2b (§3). Cấp quyền camera và vị trí chính xác.
2. Màn hình luôn mở, máy không khóa (hoặc đặt `$env:PHONE_PIN` cho `perf-capture-ux`, `perf-camera-open`, `perf-save`, `perf-startup-amstart`).
3. **Trước `perf-save.ps1`:** đặt 3–4 widget BillLocket lên màn hình chính.
4. Script vị trí cần `appops` mock location cho shell (script tự bật và trả lại). Toạ độ bấm mặc định cho RMX3370 (1080 × 2400).
5. Lưu số đợt 2 vào **thư mục riêng** để không ghi đè log đợt 1 (`capture-ux-*`, `capture-late-location-*` trong `real-rmx3370/` đang là minh chứng của Bảng 4.8). Script vị trí không tự tạo thư mục:

```powershell
$o = 'real-rmx3370-dot2'
foreach ($d in $o, "$o\taps", "$o\late25") { New-Item -ItemType Directory -Force "docs\assets\perf\$d" }
```

### 11.2. Lệnh đo (mỗi dòng chạy lại với `-Mode new`)

```powershell
# Case 1: chụp liền 10 ảnh. Hai kiểu chạy ghi cùng tên file nên tách thư mục
.\tools\perf-capture-ux.ps1 -Mode old -Rounds 3 -TargetPhotos 10 -GapMs 300 -OutRoot $o
.\tools\perf-capture-ux.ps1 -Mode old -Rounds 3 -Taps 10 -GapMs 300 -OutRoot "$o\taps"
# Case 6: mở màn chụp
.\tools\perf-camera-open.ps1 -Mode old -Rounds 10 -OutRoot $o
# Case 2, 3, 4: vị trí giả (test provider)
.\tools\perf-location-indoor.ps1 -Mode old -Rounds 3 -OutRoot $o
.\tools\perf-location-move.ps1 -Mode old -OutRoot $o
.\tools\perf-location-coarse.ps1 -Mode old -OutRoot $o          # thêm -RealProviders để dùng Wi-Fi/BTS thật
# Case 5: tắt rồi bật định vị, hai độ trễ
.\tools\perf-capture-late-location.ps1 -Mode old -OutRoot $o
.\tools\perf-capture-late-location.ps1 -Mode old -DelaySeconds 25 -OutRoot "$o\late25"
# Bấm Lưu khi có widget (script tự xóa giao dịch đo sau mỗi lượt)
.\tools\perf-save.ps1 -Mode old -Rounds 7 -OutRoot $o
# Khởi động lạnh (lấy trung vị lượt 2..10)
.\tools\perf-startup-amstart.ps1 -Mode old -SkipSeed -Runs 10 -OutRoot $o
```

`perf-location-common.ps1` là hàm dùng chung (ghim cờ, lưu và khôi phục quyền, dịch vụ vị trí, chip "Vị trí bật"), không chạy trực tiếp.

### 11.3. Lấy số cho từng chỗ trống

| Tên trong `{{SO:…}}` | File kết quả | Cột / dòng |
| --- | --- | --- |
| `chụp 10 ảnh: tổng` | `capture-ux-<mode>.csv` (TargetPhotos) | `burst_10_ms` |
| `chụp 10 ảnh: xử lý xong` | như trên | `burst_10_done_ms` |
| `bấm bị bỏ qua` | như trên | `ignored_taps` |
| `chụp→sẵn sàng đợt 2` | như trên | `shot_ms` |
| `capture.normalize: thời gian` / `: đỉnh native heap` | như trên | `normalize_ms` / `normalize_mb` |
| `capture.staged: độ phân giải` / `: kích thước tệp tạm` | như trên | `staged_src` / `staged_kb` |
| `vị trí trong nhà: lấy fix` / `: đã gắn` / `: ảnh có vị trí` | `location-indoor-<mode>.csv` | `fix_ms` / `attached_ms` / `attached` trên `taps` |
| `đổi chỗ: ảnh 2 đúng nơi` / `: ảnh 2 cách điểm B` | `location-move-<mode>.csv`, dòng `photo = 2` | `correct_place` / `dist_to_B_m` |
| `đổi chỗ: đã sửa vị trí` | màn hình console / `.log` | `vị trí: đã sửa … ms` (CŨ không có) |
| `vị trí gần đúng: ảnh có vị trí` / `: đã gắn` | `location-coarse-<mode>.csv` | `attached` trên `taps` / `attached_ms` |
| `bật lại định vị sau 8 s: ảnh có vị trí` / `: đã gắn` | `capture-late-location-<mode>.log` | dòng `vị trí: đã gắn` trên 2 ảnh |
| `bật lại định vị sau 25 s: ảnh có vị trí` | `late25/…log` | như trên |
| `mở camera→khung ngắm` / `mở camera: số lần bind` | `camera-open-<mode>.csv` | `open_ms` / `binds` |
| `bấm Lưu→chi tiết` / `làm mới widget` / `bấm Lưu: số widget` | `save-<mode>.csv` | `save_ms` / `widget_ms` / `widgets` |
| `khởi động: db.onOpen` / `: số lệnh SQL` / `: lên lịch WorkManager` | `startup-deferred-<mode>.csv`, lượt 2..10 | `db_open_ms` / `db_open_sql` / `work_ms` |
| `khởi động lạnh: TTID` / `: TTFD` | như trên | `ttid_ms` / `ttfd_ms` |
| `đợt 2: ngày đo` | — | ngày chạy script |
| `thay đổi % <tên>` | tính từ hai số trên | (MỚI − CŨ) / CŨ × 100% như mục 4.3 của báo cáo (âm là giảm) |

Giá trị thay vào là **số hoặc tỷ số** (đơn vị đã ghi sẵn trong tài liệu). Riêng `thay đổi % …` ghi kèm dấu và `%`. Chỉ số không đo được thì ghi "không có", không để trống.

### 11.4. Lưu ý khi đọc

- `chụp 10 ảnh: tổng` kết thúc lúc bấm xong tấm 10; `xử lý xong` mới là mốc không còn ảnh chờ.
- Khởi động: lượt đầu ở MỚI có thể chạy đủ lệnh để đóng dấu. Số `lên lịch WorkManager` CŨ gồm cả khởi tạo WorkManager.
- Case 2–4 dùng vị trí giả: kết quả nói về logic chọn vị trí, không phải chất lượng sóng thật.
- Script bị ngắt giữa chừng: chạy khối dọn máy ở [KICH-BAN-DEMO.md](../02-thuyet-trinh/KICH-BAN-DEMO.md) §3.

