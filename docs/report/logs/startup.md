# W1 `startup` — Nhóm 4: R8, Baseline Profile, khởi tạo trì hoãn

Worker: Claude. Nhánh `suThyyy/perf-startup`. Ngày 2026-11-28.

## 0. Base của worktree

Worktree được tạo từ `main` (`92c56d9`), chưa có `PerfFlags`, `:macrobenchmark`, `docs/21`, `docs/report`. Coordinator đồng ý fast-forward lên `59515ec` (nhánh `suThyyy/inspect-mobile-optimization-repo`). Lúc đó nhánh chưa có commit riêng. `git merge --ff-only` bị chặn vì `gradlew.bat` luôn hiện "modified" (index lưu CRLF, `.gitattributes` bắt chuẩn hóa: diff chỉ khác kết thúc dòng). Vì vậy dùng `git reset --hard 59515ec`. Kết quả giống fast-forward, không mất gì.

## 1. R8 (S9)

### Thay đổi

- `app/build.gradle.kts`: `release` bật `isMinifyEnabled = true` và `isShrinkResources = true`. Build `benchmark` dùng `initWith(release)` nên được bật theo.
- `app/proguard-rules.pro`: chỉ thêm rule cho những chỗ thư viện không tự lo:

| Rule | Lý do |
| --- | --- |
| `-keepattributes SourceFile,LineNumberTable` + `-renamesourcefileattribute` | Stack trace vẫn đọc được qua `mapping.txt` |
| `-keep class * extends RoomDatabase { <init>(); }` | Room tạo `BillLocketDatabase_Impl` bằng `Class.forName`. Room 2.7 có consumer rule tương tự; rule này để chắc chắn |
| `-keepnames` + giữ constructor `(Context, WorkerParameters)` cho `ListenableWorker` | WorkManager lưu **tên lớp** worker trong DB của nó (`MediaReconciliationWorker`, policy KEEP). Đổi tên giữa hai bản làm hỏng job đã xếp lịch |
| `-keepnames` cho `GlanceAppWidget` / `GlanceAppWidgetReceiver`, giữ `<init>()` của `ActionCallback` | Glance gắn session/state theo tên lớp. Hiện app không dùng `ActionCallback`; rule để phòng sau này |
| `values()`/`valueOf()` cho enum `com.billlocket.app.**` | Tên enum được lưu trong DB, SharedPreferences, JSON backup và đọc lại bằng `valueOf`. File optimize mặc định đã có rule này; ghi lại cho rõ |

Không cần rule riêng cho:

- **AI service (`feature/transaction/ai/remote/*`)**: parse bằng `org.json` (thuộc framework) với khóa là chuỗi cố định. Không dùng Gson/Moshi/kotlinx.serialization hay reflection. Chỉ có `error.javaClass.simpleName` trong log; chuỗi này bị làm rối, nhưng chỉ dùng để log.
- **Backup (`backup/*`)**: `org.json` + `android.util.JsonWriter`, `SELECT *` với tên cột là chuỗi. Không có reflection.
- **Hilt, Compose, coroutines, ML Kit, Maps, Coil**: mỗi thư viện có consumer rule riêng.
- Grep toàn bộ `app/src` để tìm `Class.forName`, `getDeclared*`, `::class.java.get*`, Gson/Moshi/serialization: không có kết quả nào khác.

### Kiểm tra mapping

Trích `app/build/outputs/mapping/release/mapping.txt`:

```
com.billlocket.app.data.local.BillLocketDatabase_Impl -> com.billlocket.app.data.local.BillLocketDatabase_Impl:
com.billlocket.app.MainApplication -> com.billlocket.app.MainApplication:
com.billlocket.app.MainActivity -> com.billlocket.app.MainActivity:
com.billlocket.app.media.MediaReconciliationWorker -> com.billlocket.app.media.MediaReconciliationWorker:
com.billlocket.app.widget.LatestTransactionWidget -> com.billlocket.app.widget.LatestTransactionWidget:
com.billlocket.app.widget.LatestTransactionWidgetReceiver -> com.billlocket.app.widget.LatestTransactionWidgetReceiver:
com.billlocket.app.backup.AndroidPortableBackup -> M3.e:            (bị đổi tên: OK, không dùng reflection)
com.billlocket.app.feature.transaction.ai.remote.AiServiceHttpClient -> j4.f:   (OK, org.json)
com.billlocket.app.data.local.dao.TransactionDao_Impl -> P3.A:      (OK, Room tạo qua _Impl của DB)
com.billlocket.app.domain.model.TransactionType -> U3.W:  INCOME -> L, EXPENSE -> M
```

Enum bị đổi tên lớp/field, nhưng `name()` lấy từ chuỗi hằng truyền vào constructor (`"INCOME"`, `"EXPENSE"`), không đổi. Vì vậy `valueOf` đọc dữ liệu cũ vẫn đúng. Bản `benchmark` vẫn giữ `PerfSeedActivity` và `PerfControlActivity` (khai báo trong manifest). APK `benchmark` chứa `assets/dexopt/baseline.prof` và `baseline.profm`: hiện chỉ có profile của thư viện, vì profile của app chưa được sinh.

### Kích thước APK (S9)

Không có `apkanalyzer`: máy không cài `cmdline-tools`. Số liệu lấy bằng script Python (`zipfile`):
- kích thước file;
- tổng byte các file `classes*.dex`;
- tổng `method_ids_size` và `class_defs_size` trong header của từng dex. Đây là số tham chiếu method theo từng dex, cộng dồn, nên giống số "method references" của `apkanalyzer dex` chứ không phải số method duy nhất;
- tổng dung lượng nén của `res/` + `resources.arsc`.

| APK | Trạng thái | Kích thước file | Số file dex | Byte dex | Method refs (cộng các dex) | Class defs | `res/` + arsc (nén) |
| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: |
| `app-release-unsigned.apk` | trước R8 (`59515ec`) | 62 909 655 B (60,0 MiB) | 4 | 54 941 496 | 214 614 | 39 124 | 2 447 945 |
| `app-release-unsigned.apk` | sau R8 + shrinkResources | 49 254 086 B (47,0 MiB) | 1 | 6 123 484 | 36 890 | 8 098 | 1 385 988 |
| `app-benchmark.apk` | trước R8 | 62 938 527 B (60,0 MiB) | 4 | 54 993 028 | 214 859 | 39 164 | 2 447 945 |
| `app-benchmark.apk` | sau R8 + shrinkResources | 49 266 574 B (47,0 MiB) | 1 | 6 146 880 | 36 987 | 8 117 | 1 385 988 |

Release giảm 21,7% kích thước file, 88,9% byte dex, 82,8% method refs, 43,4% tài nguyên. Phần còn lại của khoảng 47 MiB chủ yếu là thư viện native (ML Kit, CameraX, graphics), và R8 không thu nhỏ được phần này. Hướng xử lý tiếp: dùng App Bundle/ABI split, hoặc ML Kit bản tải qua Play Services. Lưu ý: số "sau" đã gồm `profileinstaller` và cấu hình baseline profile.

## 2. Baseline Profile

### Thay đổi

- `gradle/libs.versions.toml`: thêm `profileinstaller = 1.4.1`, plugin `androidx-baselineprofile` (version `baselineprofilePlugin = 1.4.1`).
- `build.gradle.kts` (gốc): khai báo plugin `apply false`.
- `settings.gradle.kts`: `include(":baselineprofile")`.
- `app/build.gradle.kts`: thêm plugin `androidx.baselineprofile`, `implementation(profileinstaller)`, `baselineProfile(project(":baselineprofile"))`. Cấu hình `baselineProfile { mergeIntoMain = true; automaticGenerationDuringBuild = false }`. Source set `nonMinifiedRelease` (plugin tự tạo build type này) được thêm `src/perf/java` và `src/benchmark/AndroidManifest.xml` để generator dùng được `PerfSeedActivity`. Đây là bản không bao giờ phát hành.
- Module mới `baselineprofile/` (`com.android.test` + plugin `androidx.baselineprofile`, `targetProjectPath = ":app"`). `BaselineProfileGenerator` chạy các bước sau:
  1. seed dữ liệu bằng `PerfSeedActivity` (`perfCount`, mặc định 1000; `perfSeed` 42), cách làm giống `Perf.ensureDataset()`;
  2. khởi động lạnh tới `home_list`;
  3. fling Home xuống rồi lên;
  4. mở Search, gõ `perfQuery` (mặc định `cafe`), chờ kết quả, fling, quay lại;
  5. mở tab `statistics` (Insights).
  
  `includeInStartupProfile = true` để sinh thêm startup profile (DEX layout).

### Lệch so với yêu cầu: version plugin

Plugin `androidx.baselineprofile` **1.5.0** (cùng version với `benchmark-macro-junit4` đang dùng) làm hỏng bước cấu hình `:app` trên Windows:

```
A problem occurred configuring project ':app'.
> Illegal char <?> at index 67: C:\...\perf-startup\app\provider(?)
  at com.google.devtools.ksp.gradle.KotlinFactoriesKt.isParentOf(KotlinFactories.kt:323)
```

Nguyên nhân: plugin thêm thư mục nguồn dạng `Provider`, còn KSP `2.0.21-1.0.27` gọi `File(provider.toString())`. Lỗi vẫn còn khi thử KSP `2.0.21-1.0.28`, và không do khối `sourceSets` của tôi (bỏ khối đó vẫn lỗi). Plugin **1.4.1** và 1.3.4 cấu hình được. Tôi chọn 1.4.1 và giữ thư viện `benchmark-macro-junit4` 1.5.0. Plugin chỉ điều phối task Gradle, còn rule và collector chạy trên thiết bị là của thư viện 1.5.0. KSP giữ nguyên 1.0.27.

### Đo với Baseline Profile

`Perf.kt` đã có sẵn `perfCompilation=baseline` → `CompilationMode.Partial(BaselineProfileMode.Require)`, nên không cần thêm. Với `Require`, benchmark sẽ **fail** nếu APK không chứa profile. Đây là cách kiểm tra profile đã được đóng gói.

## 3. Khởi tạo trì hoãn

### Phân tích luồng chính lúc mở app

| Chỗ | Việc | Kết luận |
| --- | --- | --- |
| `MainApplication` inject `AndroidPortableBackup` | Hilt (trong `super.onCreate()`) dựng `AndroidPortableBackup` → `BillLocketDatabase` (Room builder), `SharedPreferences`, `AndroidMediaStore`, `WidgetUpdatePort`; `init` gọi `recoverInterruptedImports()` (liệt kê `noBackupFilesDir/recovery`; nếu có import dở thì đọc journal, có thể mở DB tính fingerprint và di chuyển thư mục ảnh) | **Sửa** (bên dưới) |
| `PerfFlags.load` | Đọc 1 file SharedPreferences | Giữ: flag phải có trước truy vấn đầu tiên |
| `SingletonImageLoader.setSafe { }` | Chỉ lưu factory, Coil dựng lười | Giữ |
| `MediaWorkScheduler.schedule` | `WorkManager.getInstance` (đã được App Startup khởi tạo trước đó) + `enqueueUniquePeriodicWork` (chạy trên executor của WorkManager) | Giữ. Ứng viên sau này: khởi tạo WorkManager theo yêu cầu (bỏ `WorkManagerInitializer`). Chưa làm vì phải đổi manifest/`Configuration.Provider`, và chưa có số đo cho thấy đáng làm |
| `MainActivity.onCreate` | splash, edge-to-edge, `setContent`; inject `SettingsRepository`, `AppLocaleController` (đọc locale AppCompat) | Không thấy việc nặng; giữ |
| `di/*` | Toàn bộ là `@Binds`/`@Provides` lười. `@Singleton` chỉ được dựng khi có nơi inject | Ngoài `AndroidPortableBackup` không có singleton nào bị dựng sớm trong `Application` |

### Thay đổi

- `MainApplication`: inject `dagger.Lazy<AndroidPortableBackup>`. Khi `PerfFlags.deferredStartup` bật (mặc định), lớp này chỉ được dựng nếu `AndroidPortableBackup.hasInterruptedImport(this)` (một lần `listFiles`) trả về true. Khi tắt (cách cũ), luôn gọi `get()`, tức là dựng và phục hồi đồng bộ trong `onCreate` như trước.
- `AndroidPortableBackup`: thêm `companion hasInterruptedImport(context)` và `recoveryRoot(context)` dùng chung. `init { recoverInterruptedImports() }` **giữ nguyên**.
- Bọc toàn bộ `onCreate` (cả `super.onCreate()`, nơi Hilt inject) trong trace section `perf.app.onCreate` (`PerfTrace.APP_ON_CREATE`). Dùng `Trace.beginSection/endSection` thay vì `PerfTrace.blocking` vì không gọi được `super` bên trong lambda.

### Vì sao không chạy phục hồi trên luồng nền

Phục hồi khôi phục `files/media/images` sau một lần import bị ngắt. Nếu chạy nền thì có thể có race:
- Home và widget đọc ảnh trong lúc thư mục ảnh còn ở trạng thái nửa vời;
- `MediaReconciliationWorker` dọn "ảnh mồ côi" trên dữ liệu sai.

Vì vậy, khi **có** import dở, phục hồi vẫn chạy đồng bộ trước khi có màn hình nào, đúng như trước. Phần tiết kiệm nằm ở trường hợp thường gặp (không có import dở): không dựng đồ thị backup trong `Application.onCreate`. Ngữ nghĩa với thao tác backup/restore không đổi. Nơi dùng duy nhất là `SettingsScreens.kt` qua `BackupPort` (`MediaModule.bindBackup`). Khi được inject lần đầu, `init` vẫn gọi `recoverInterruptedImports()` trước mọi `export/inspect/importReplace`. Thư mục recovery chỉ được tạo bởi `importReplace` trong cùng tiến trình và được xóa ở `finally`, nên không có import dở nào bị bỏ sót.

### Công tắc `PerfFlags.deferredStartup`

- Khóa `deferred_startup` trong prefs `perf_flags`, mặc định `true`. Ghi bằng `commit()` để giá trị kịp lưu trước khi force-stop.
- Giá trị chỉ được đọc một lần trong `Application.onCreate`, nên sau khi đổi phải force-stop app.
- `PerfControlActivity`: thêm switch "Khởi động: trì hoãn sao lưu" và extra `--ez deferredStartup true|false`.
- `:macrobenchmark` `Perf.kt`: tham số `perfDeferredStartup=true|false`. `ensureDataset()` sẽ đặt flag này qua `PerfControlActivity`. `StartupBenchmark` thêm metric `perf.app.onCreate`.
- Như vậy S1/S2 cũ/mới của riêng kỹ thuật này đo được trong **cùng một APK**. R8 và Baseline Profile thì không có công tắc (là cấu hình build), nên so sánh qua tag git hoặc qua `perfCompilation=none|baseline`.

## 4. Sự cố: build tự chạy generator trên emulator của lead

- **Thời điểm**: khoảng 16:13 đến 16:45, 2026-11-28.
- **Lệnh**: `./gradlew.bat assembleRelease assembleBenchmark :baselineprofile:assemble :macrobenchmark:assembleBenchmark --continue`.
- **Chuyện đã xảy ra**: task `:baselineprofile:assemble` kéo theo `:baselineprofile:collectNonMinifiedReleaseBaselineProfile` → `:baselineprofile:connectedNonMinifiedReleaseAndroidTest`. Task này cài `app-nonMinifiedRelease` lên AVD `Pixel_8_Pro` đang cắm, chạy `PerfSeedActivity` (xóa giao dịch, seed 1000) và bắt đầu `BaselineProfileGenerator`. Lệnh chạy nền bị dừng vì hết giờ. Tôi kill tiến trình UTP (pid 33732) và báo lead. Lead đã force-stop process và sẽ cài lại bản benchmark, seed lại.
- **Nguyên nhân**: plugin producer `androidx.baselineprofile` nối việc thu profile vào lifecycle `assemble` của module `com.android.test`. `automaticGenerationDuringBuild = false` (đặt ở `:app`) không ảnh hưởng tới điều này. `--dry-run` xác nhận `:app:assembleRelease`, `:app:assembleBenchmark`, `:macrobenchmark:assembleBenchmark` **không** chạm thiết bị. Chỉ `:baselineprofile:assemble` (và `build`, `check`) có chạm.
- **Cách tránh**: chỉ build module này theo từng variant: `:baselineprofile:assembleNonMinifiedRelease :baselineprofile:assembleBenchmarkRelease`. Trước khi chạy một tổ hợp task mới, kiểm tra bằng `-m` rồi grep `connected|collect|install`. Không gọi `:baselineprofile:assemble`, `build`, `check` hay `generateBaselineProfile` trên máy có thiết bị đang cắm, trừ khi chủ đích sinh profile.

## 5. Lệnh để lead chạy trên emulator/máy thật

```bash
# 0) Sinh Baseline Profile (cài app-nonMinifiedRelease, XÓA + seed 1000 giao dịch, chạy hành trình).
#    API 33+ không cần root; API 28-32 cần root.
./gradlew :app:generateBaselineProfile \
  -Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.suppressErrors=EMULATOR
#    Kết quả: app/src/main/generated/baselineProfiles/baseline-prof.txt và startup-prof.txt
#    (mergeIntoMain = true → dùng cho cả release lẫn benchmark). Commit 2 file này.

# 1) Đo S1/S2 không profile và có profile (cài lại bản benchmark sau bước 0)
./gradlew :macrobenchmark:connectedBenchmarkAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.billlocket.macrobenchmark.StartupBenchmark \
  -Pandroid.testInstrumentationRunnerArguments.perfCount=10000 \
  -Pandroid.testInstrumentationRunnerArguments.perfCompilation=none
#    ... lặp lại với perfCompilation=baseline (bắt buộc APK có profile, nếu không sẽ fail)

# 2) Khởi tạo trì hoãn: cùng APK, đổi flag
#    thêm -Pandroid.testInstrumentationRunnerArguments.perfDeferredStartup=false  (cách cũ)
#    và  -Pandroid.testInstrumentationRunnerArguments.perfDeferredStartup=true   (mới)
#    xem metric perf.app.onCreateSumMs cùng timeToInitialDisplayMs / timeToFullDisplayMs.
#    Đặt tay: adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity --ez deferredStartup false

# 3) R8 trước/sau trên S1: checkout tag trước commit này (vd. perf-baseline hoặc 59515ec), build benchmark, đo;
#    sau đó checkout commit này. Số S9 ở mục 6.

# Trên emulator luôn thêm: -Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.suppressErrors=EMULATOR,UNLOCKED
```

## 6. Kết quả build/test

Tất cả lệnh chạy với `JAVA_HOME=C:\Program Files\Java\jdk-17`, `ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk`.

| Lệnh | Kết quả |
| --- | --- |
| `assembleRelease assembleBenchmark` (trước khi bật minify, ở `59515ec`) | `BUILD SUCCESSFUL in 18m 2s`, 131 tasks |
| `:app:assembleRelease :app:assembleBenchmark :baselineprofile:assembleNonMinifiedRelease :baselineprofile:assembleBenchmarkRelease :macrobenchmark:assembleBenchmark --continue` | `BUILD SUCCESSFUL in 3m 39s`, 185 tasks (R8 cho release/benchmark đã chạy xong ở lần build trước bị dừng; lần build trước có `:app:minifyReleaseWithR8` hoàn tất, không có cảnh báo "Missing class") |
| `:app:testDebugUnitTest` | `BUILD SUCCESSFUL in 4m 4s`: 273 test, 0 fail, 0 lỗi, 0 skip. Không có test nào fail từ trước |
| `:app:assembleDebugAndroidTest` | `BUILD SUCCESSFUL in 2m 23s` |
| `--dry-run` của từng tổ hợp trên | Không có task `connected*`/`install*`/`collect*Baseline*` |

Các lỗi đã gặp và đã sửa trong quá trình làm:
- Plugin 1.5.0 + KSP (mục 2).
- `@LargeTest` không resolve được trong module `com.android.test` vì thiếu `androidx.test:runner` trong `implementation`. Đã bỏ annotation vì không cần.

## 7. Việc còn lại

- Lead sinh `baseline-prof.txt` trên thiết bị (mục 5) rồi commit.
- Chạy lại toàn bộ test instrumented và macrobenchmark trên bản minified để bắt lỗi R8 khi chạy (Room, Hilt, Glance, WorkManager). Ở bước này mới chỉ build và đọc mapping.
- Cân nhắc khởi tạo WorkManager theo yêu cầu, nếu trace `perf.app.onCreate` cho thấy `MediaWorkScheduler.schedule` tốn đáng kể.
