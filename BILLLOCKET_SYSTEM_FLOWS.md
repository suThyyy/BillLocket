# BILLLOCKET — Phân tích toàn bộ luồng hoạt động hệ thống

> Tài liệu này được đối chiếu từ source trong `app/src` của workspace. Tên class, hàm và đường dẫn bên dưới là tên thực tế trong code. Khi source không có một tính năng, tài liệu ghi rõ **chưa xác minh/chưa triển khai**, không suy diễn từ tên package hay dependency.

## Phạm vi khảo sát

- Đã khảo sát **176 file source/config** dưới `app/src` và `gradle`, trong đó có **125 file của source chính** và **109 Kotlin file liên quan trực tiếp đến luồng ứng dụng**.
- Các điểm vào chính: `AndroidManifest.xml`, `MainApplication`, `MainActivity`, `Navigation`.
- Các lớp dữ liệu: Room database, entity, DAO, repository, use case, validator.
- Các feature: home, finance, insights, capture, transaction editor/detail/search, map, location, recap, settings, widget, backup.
- Các tác vụ nền: WorkManager reconcile media và budget notification.

---

## FLOW-ARCHITECTURE — A. Tổng quan kiến trúc thực tế

### A1. Công nghệ và thư viện chính

BillLocket là Android application viết bằng Kotlin:

- `compileSdk = 35`, `minSdk = 26`, `targetSdk = 35`, Java/Kotlin target 11: [app/build.gradle.kts](D:/ForIntern/BillLocket/app/build.gradle.kts).
- UI dùng Jetpack Compose, Material 3, Activity Compose, Lifecycle Compose.
- Điều hướng dùng Navigation Compose.
- Dependency Injection dùng Dagger Hilt và KSP; không có dấu hiệu dùng Koin.
- Lưu trữ cấu trúc dùng Room (`room-runtime`, `room-ktx`, `room-compiler`).
- Ảnh dùng CameraX, Coil 3 và bộ lưu trữ media nội bộ.
- Bản đồ dùng Google Maps Compose.
- Nhận diện ảnh dùng ML Kit Image Labeling.
- Tác vụ định kỳ dùng WorkManager.
- Widget dùng Android Glance.
- JSON/backup dùng `org.json` và `AndroidPortableBackup`.

Các dependency được khai báo ở [app/build.gradle.kts](D:/ForIntern/BillLocket/app/build.gradle.kts) và version ở [libs.versions.toml](D:/ForIntern/BillLocket/gradle/libs.versions.toml).

### A2. Kiến trúc được xác minh

Source thể hiện một kiến trúc phân tầng, gần với **feature-oriented + domain/data separation**, không nên gọi cứng là Clean Architecture hoàn chỉnh. UI feature gọi ViewModel; ViewModel gọi repository/use case; repository gọi DAO; DAO nói chuyện với Room. Một số feature gọi port hoặc repository trực tiếp, nên không phải mọi luồng đều đi qua đủ một UseCase.

| Khu vực | Vai trò thực tế |
|---|---|
| `ui` | Theme, component dùng chung, bottom bar, placeholder; không phải nơi chứa toàn bộ nghiệp vụ. |
| `feature` | Màn hình, state/action/effect và ViewModel theo từng nghiệp vụ: `home`, `finance`, `capture`, `transaction`, `map`, `location`, `insights`, `recap`, `settings`, `widget`. |
| `domain` | Model nghiệp vụ, enum, identifier, `Outcome`/`DomainFailure`, repository contract, platform port, validator và use case. |
| `data` | Room database, entity, projection model, DAO và implementation repository. |
| `di` | Hilt modules bind interface-to-implementation và provide singleton/port. |
| `navigation` | `AppDestination`, `RoutePattern`, tạo/parse ID route và quy tắc điều hướng. |
| `media` | Stage/normalize/promote/commit/delete ảnh, content provider và reconcile file. |
| `notification` | `AndroidNotificationPort`, hiện dùng cho budget threshold. |
| `widget` | AppWidget receiver, Glance UI, action mở app và update widget. |
| `backup` | Export/import dữ liệu và media theo cơ chế portable backup. |

### A3. Sơ đồ kiến trúc

```mermaid
flowchart LR
    U[User / Widget / Android callback] --> UI[Compose Screen]
    UI --> VM[ViewModel]
    VM --> UC[UseCase hoặc Repository contract]
    UC --> PORT[Domain Port<br/>Media / Location / Notification / Widget]
    UC --> REPO[Repository contract]
    REPO --> IMPL[Repository implementation]
    IMPL --> DAO[Room DAO]
    DAO --> DB[(billlocket.db)]
    IMPL --> MODEL[Domain model / Flow / Outcome]
    MODEL --> VM
    VM --> UI
    PORT --> SDK[CameraX / LocationManager / Maps / Android Notification]
    MEDIA[AndroidMediaStore] --> FILES[(App media files)]
    PORT --> MEDIA
    HILT[Hilt SingletonComponent] -. inject .-> VM
    HILT -. provide .-> REPO
    HILT -. provide .-> DAO
    HILT -. provide .-> PORT
```

**Cách đọc:** đi từ trái sang phải khi người dùng thao tác. Compose phát action vào ViewModel; ViewModel điều phối domain; repository chuyển domain command thành entity/DAO; Room ghi hoặc phát `Flow`. Dòng quay về đi theo chiều ngược lại: DAO phát dữ liệu, repository map thành domain model, ViewModel cập nhật state, Compose render lại. Hilt là đường nét đứt vì nó cung cấp dependency, không phải một bước nghiệp vụ.

### A4. Dependency Injection

- `@HiltAndroidApp` trên `MainApplication` tạo application component.
- `@AndroidEntryPoint` trên `MainActivity`; các ViewModel dùng `@HiltViewModel`.
- [DatabaseModule.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/di/DatabaseModule.kt) cung cấp singleton `BillLocketDatabase` và các DAO.
- [FinancialRepositoriesModule.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/di/FinancialRepositoriesModule.kt) bind `TransactionRepositoryImpl`, `AccountRepositoryImpl`, `CategoryRepositoryImpl`, `TransferRepositoryImpl`, `BudgetRepositoryImpl`, `InsightsRepositoryImpl`, `SettingsRepositoryImpl` vào contract.
- [MediaModule.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/di/MediaModule.kt), [LocationModule.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/di/LocationModule.kt) bind implementation Android vào domain port.
- [DeferredFeaturePortsModule.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/di/DeferredFeaturePortsModule.kt) provide widget update và notification port.

### A5. Offline/backend

Luồng tài chính chính không gọi HTTP backend. Dữ liệu giao dịch, danh mục, account, budget, ảnh metadata và vị trí được lưu local. `INTERNET` có trong Manifest vì Maps/SDK hoặc chức năng hệ thống có thể cần mạng, nhưng source khảo sát không xác minh một API backend riêng. Vì vậy nên trình bày: **BillLocket là local-first/offline cho dữ liệu tài chính; Maps và SDK ngoài có thể phụ thuộc mạng.**

---

## FLOW-STARTUP — B. Luồng khởi động ứng dụng

### B1. Chuỗi thực thi

1. Android đọc [AndroidManifest.xml](D:/ForIntern/BillLocket/app/src/main/AndroidManifest.xml), thấy `android:name=".MainApplication"` và activity `.MainActivity` có `MAIN`/`LAUNCHER`.
2. `MainApplication.onCreate()` gọi `super.onCreate()`, cài Coil `SingletonImageLoader` với memory cache 25% và disk cache `cacheDir/image_cache` tối đa 512 MB.
3. Cùng trong `onCreate()`, `MediaWorkScheduler.schedule(this)` đăng ký periodic `MediaReconciliationWorker` mỗi 24 giờ, policy `KEEP`, có constraint storage/battery.
4. Android tạo `MainActivity` (`singleTask`). Hilt inject `SettingsRepository` và `AppLocaleController`.
5. `MainActivity.onStart()` gọi `appLocaleController.syncFromSystem()`.
6. `onCreate()` gọi `installSplashScreen()`, `super.onCreate`, `edgeToEdgeWithStyle()`, rồi xử lý intent widget.
7. `setContent` collect `settingsRepository.settings` bằng `collectAsStateWithLifecycle`.
8. `BillLocketApp` áp dụng `AppTheme`, tạo `Surface`, rồi gọi `Navigation`.
9. `Navigation` tạo `NavHost` với `startDestination = RoutePattern.HOME`, render `HomeScreen`.
10. Database không được gọi trực tiếp bằng `MainActivity`; Room được tạo lazy khi dependency DAO/repository đầu tiên cần dùng. Provider là [DatabaseModule.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/di/DatabaseModule.kt).

### B2. Bảng khởi động

| Bước | Thành phần | Hàm thực thi | Công việc | Kết quả |
|---|---|---|---|---|
| 1 | Android | Manifest resolution | Tìm Application/launcher activity | Chọn `MainApplication`, `MainActivity` |
| 2 | `MainApplication` | `onCreate()` | Cài Coil cache, schedule media worker | Image loader và periodic work sẵn sàng |
| 3 | Hilt | generated component | Tạo graph SingletonComponent | Dependency có thể inject |
| 4 | `MainActivity` | `onStart()` | Đồng bộ locale hệ thống | Locale controller được cập nhật |
| 5 | `MainActivity` | `onCreate()` | Splash, edge-to-edge, intent | Activity sẵn sàng dựng Compose |
| 6 | `MainActivity` | `setContent` | Collect settings và dựng `BillLocketApp` | Theme phản ánh `settings.theme` |
| 7 | `Navigation` | `NavHost` | Chọn route mặc định | `HomeScreen` là màn hình đầu tiên |
| 8 | Home | `HomeViewModel`/repository | Đọc dữ liệu dashboard | UI home hiển thị dữ liệu local |

### B3. Sequence diagram

```mermaid
sequenceDiagram
    participant Android
    participant App as MainApplication
    participant Hilt
    participant Activity as MainActivity
    participant Compose
    participant Nav as Navigation
    participant Home as HomeScreen
    Android->>App: create + onCreate()
    App->>App: SingletonImageLoader.setSafe(...)
    App->>App: MediaWorkScheduler.schedule()
    Android->>Hilt: build SingletonComponent
    Android->>Activity: onCreate()
    Activity->>Activity: installSplashScreen()
    Activity->>Activity: edgeToEdgeWithStyle()
    Activity->>Activity: consumeWidgetIntent(intent)
    Activity->>Compose: setContent()
    Compose->>Compose: collect settings
    Compose->>Nav: BillLocketApp -> Navigation()
    Nav->>Nav: NavHost(startDestination = HOME)
    Nav->>Home: HomeScreen()
    Home->>Hilt: obtain HomeViewModel/repositories
    Hilt->>Home: inject dependencies
```

### B4. Giải thích 30 giây

“Khi mở app, Android tạo `MainApplication` trước. Application cấu hình Coil và đăng ký worker dọn media định kỳ. Sau đó `MainActivity` được Hilt inject settings, bật splash và edge-to-edge, rồi dựng Compose. `BillLocketApp` áp theme và chuyển vào `Navigation`. `NavHost` đặt `RoutePattern.HOME` làm start destination, nên màn hình đầu tiên là `HomeScreen`. Room được cung cấp qua Hilt và khởi tạo khi các repository cần truy cập dữ liệu.”

---

## FLOW-GENERAL — C. Luồng xử lý tổng quát

### C1. Luồng đọc

Ví dụ dashboard: `HomeScreen` lấy state từ `HomeViewModel`; ViewModel gọi repository/use case; repository gọi `ProjectionDao` hoặc `TransactionDao`; Room phát `Flow`; repository map projection/entity sang domain model; ViewModel cập nhật `StateFlow`; Compose collect và render. `observe*` là luồng sống, nên thay đổi trong database làm UI cập nhật.

### C2. Luồng ghi

Với giao dịch có ảnh:

```text
User -> TransactionEditorScreen
     -> TransactionEditorViewModel.onAction(Save)
     -> CreateTransactionWithMedia
     -> MediaStorePort.promote (file-first)
     -> TransactionRepository.create
     -> TransactionDao.create @Transaction
     -> transactions + transaction_images + transaction_search
     -> WidgetUpdatePort.requestRefresh
     -> state/effect -> UI
```

Không có ảnh thì use case bỏ qua media và gọi repository trực tiếp. Update dùng `TransactionDao.replace @Transaction`; xóa là soft-delete trước, purge sau.

### C3. Bất đồng bộ và lỗi

- ViewModel dùng `viewModelScope.launch`, `Flow`, `Channel` effect và state bất biến.
- DAO dùng `suspend` cho one-shot và `Flow` cho observe.
- Kết quả nghiệp vụ dùng `Outcome.Success`/`Outcome.Failure` và `DomainFailure`, không coi lỗi là dữ liệu rỗng hợp lệ.
- Hilt không tự tạo transaction; transaction thật nằm ở các hàm DAO có annotation `@Transaction`.
- Worker trả retry khi reconcile media thất bại; camera/location/media có trạng thái lỗi riêng trong state.

### C4. Điều hướng

[Navigation.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/Navigation.kt) là composition root của routes. `AppDestination` tạo route có ID; `newDraftId()` tạo UUID; `parseRouteId()` kiểm tra format. Bottom bar chỉ hiện trên top-level route. Widget gửi extra vào `MainActivity`, sau đó `LaunchedEffect(widgetLaunch.token)` điều hướng đến capture/detail/day/statistics.

---

## FLOW-HOME — D1. Home và Dashboard

**Mục đích:** Hiển thị tổng quan ngày/lịch, recap và điểm vào tạo giao dịch, tìm kiếm, detail, monthly recap.

**Điểm bắt đầu:** `Navigation` route `RoutePattern.HOME` gọi `HomeScreen`; xem [HomeScreen.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/home/HomeScreen.kt), [HomeViewModel.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/home/HomeViewModel.kt), [HomeExperience.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/home/HomeExperience.kt).

**Luồng xử lý:** `HomeScreen` phát event mở ngày/capture/search/detail/recap; `HomeViewModel` observe dữ liệu home và map state; repository/projection đọc tổng hợp từ Room; state quay lại Compose.

**Các file liên quan:**

| Thứ tự | File | Class/hàm | Vai trò |
|---|---|---|---|
| 1 | `Navigation.kt` | `Navigation`, `HomeScreen(...)` | Đăng ký route và callback |
| 2 | `HomeScreen.kt` | `HomeScreen` | Render màn hình |
| 3 | `HomeViewModel.kt` | `HomeViewModel` | State và observe |
| 4 | `FinancialRepositories.kt`/repository implementations | observe methods | Đọc dữ liệu |
| 5 | `Daos.kt` | projection queries | Tổng hợp ngày/kỳ |

**Sơ đồ:**

```mermaid
flowchart LR
    HomeScreen --> HomeViewModel
    HomeViewModel --> InsightsRepository
    HomeViewModel --> TransactionRepository
    InsightsRepository --> ProjectionDao
    TransactionRepository --> TransactionDao
    ProjectionDao --> Room[(billlocket.db)]
    TransactionDao --> Room
    Room --> HomeViewModel --> HomeScreen
```

**Đầu vào:** settings/theme, ngày hiện tại, dữ liệu transaction/category/account trong Room. **Đầu ra:** summary, ngày có giao dịch, thumbnail và callback navigation. **Validation:** route ID/ngày phải parse được; filter được giới hạn theo model. **Lỗi:** ViewModel giữ trạng thái lỗi/loading theo code feature; không có backend fallback được xác minh.

**Cách nói:** “Home không tự tính bằng UI. ViewModel lấy các projection và transaction từ repository, repository đọc Room rồi map thành summary. UI chỉ render state và phát callback. Khi thêm hoặc sửa giao dịch, Flow phát lại nên dashboard đổi theo.”

**Câu hỏi:** 
1. *Home có lưu dữ liệu không?* — Không trực tiếp; lưu qua transaction use case/repository/DAO.
2. *Vì sao UI tự cập nhật?* — DAO expose `Flow`, ViewModel collect và Compose recompose.
3. *Mở ngày đi đâu?* — `Navigation` tạo `AppDestination.Day(epochDay)` tới `DayGalleryScreen`.

---

## FLOW-TRANSACTION — D2. Thêm, sửa và xóa giao dịch

### D2.1. Thêm giao dịch

**Mục đích:** Tạo một income/expense với amount, category, account, note, thời gian và có thể có nhiều ảnh.

**Điểm bắt đầu:** Nút capture/bottom bar hoặc Home gọi `AppDestination.Capture(newDraftId())`; capture tiếp tục đến `AppDestination.NewTransaction(draftId)`. Màn hình editor là [TransactionEditorScreen.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/transaction/editor/TransactionEditorScreen.kt), ViewModel là [TransactionEditorViewModel.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/transaction/editor/TransactionEditorViewModel.kt).

**Luồng xử lý:** 

1. `TransactionEditorViewModel` lấy `draftId`/`transactionId` từ `SavedStateHandle`, nạp categories, accounts, settings và draft.
2. `canSave` yêu cầu không loading/saving, amount không rỗng, category và account đã chọn.
3. `Save` parse amount, type, ngày giờ và tạo `CreateTransactionCommand`.
4. Có ảnh: `CreateTransactionWithMedia` promote từng staged file; lỗi promote thì xóa file đã promote và trả Failure.
5. Repository tạo `TransactionEntity`, `TransactionImageEntity` và `TransactionSearchEntity`.
6. `TransactionDao.create` ghi ba nhóm trong một `@Transaction`.
7. Thành công đánh dấu staged media committed, refresh widget và phát `NavigateDetail`.
8. Editor gọi `EvaluateBudgetThresholds` sau save nếu code của ViewModel đi qua nhánh budget.

**Validation:** [Validators.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/domain/validation/Validators.kt) kiểm tra amount/type/category/account/thời gian và rule domain; `TransactionEditorState.canSave` chặn thiếu field. **Đầu vào:** command và ảnh staged. **Đầu ra:** `TransactionId`, detail mới và widget refresh. **Lỗi:** validation/media/database trả `Outcome.Failure`, file tạm được cleanup; UI giữ lỗi field hoặc save error theo state.

**Các file liên quan:**

| Thứ tự | File | Class/hàm | Vai trò |
|---|---|---|---|
| 1 | `Navigation.kt` | `Capture`, `NewTransaction` routes | Mở capture/editor |
| 2 | `CaptureViewModel.kt` | `Continue`, draft store | Chuẩn bị draft |
| 3 | `TransactionEditorViewModel.kt` | `onAction`, `Save` | Điều phối form |
| 4 | `FinancialUseCases.kt` | `CreateTransactionWithMedia.invoke` | Promote file và gọi repository |
| 5 | `TransactionRepositoryImpl.kt` | `create` | Map command/entity |
| 6 | `Daos.kt` | `TransactionDao.create` | Ghi atomic |

```mermaid
sequenceDiagram
    participant User
    participant Editor as TransactionEditorViewModel
    participant UC as CreateTransactionWithMedia
    participant Media as AndroidMediaStore
    participant Repo as TransactionRepositoryImpl
    participant DAO as TransactionDao
    participant DB as Room
    User->>Editor: Save
    Editor->>Editor: validate + build command
    alt có ảnh
        Editor->>UC: command + preparedImages
        UC->>Media: promote(staged)
        Media-->>UC: owned URI hoặc Failure
    else không ảnh
        Editor->>UC: command + empty list
    end
    UC->>Repo: create(command + ImageInput)
    Repo->>DAO: create(transaction, images, search)
    DAO->>DB: @Transaction insert
    DB-->>Editor: Success(TransactionId)
    UC->>Media: markCommitted(staged)
    UC-->>Editor: widget refresh + success
```

### D2.2. Chỉnh sửa

`TransactionEditorViewModel` nhận `routeTransactionId`, observe detail và dựng baseline. Khi save, `UpdateTransactionWithMedia` giữ `Existing` image, promote `Prepared` image, rồi `TransactionRepository.update` gọi `TransactionDao.replace @Transaction`: update transaction, delete toàn bộ ảnh cũ, insert danh sách ảnh mới, rebuild search row. Nếu repository fail, các file mới promote được xóa. **Câu hỏi:** Vì sao replace ảnh? — để bảo toàn thứ tự ảnh và tránh orphan metadata; code nằm ở `TransactionDao.replace`.

### D2.3. Xóa và undo

`TransactionDetailViewModel` gọi `DeleteTransaction`. Use case lấy `clock.nowEpochMillis()`, gọi `repository.markDeleted`, sau đó trả `DeleteUndoToken` có cửa sổ 5 giây. `UndoDeleteTransaction` chỉ restore nếu chưa hết hạn. Sau đó `FinalizeTransactionDeletion` gọi `purgeDeleted`, lấy URI và `MediaCleanupPort.deleteOwned`. Entity transaction dùng soft-delete (`deleted_at`); ảnh có foreign key cascade khi hard delete. Các query active đều có `deleted_at IS NULL`.

```mermaid
flowchart TD
    Detail --> DeleteTransaction
    DeleteTransaction -->|soft delete| TransactionDao
    DeleteTransaction --> UndoToken
    UndoToken -->|<= 5s| UndoDeleteTransaction
    UndoToken -->|hết hạn| FinalizeTransactionDeletion
    FinalizeTransactionDeletion --> purgeDeleted
    purgeDeleted --> deleteOwned[Delete owned media]
```

---

## FLOW-CATEGORY — D3. Danh mục, account và transfer

**Mục đích:** Quản lý category income/expense, account và chuyển tiền giữa account.

**Điểm bắt đầu:** `MoreScreen` trong `Navigation` mở `Categories`, `Accounts`, `Transfers`; screen/ViewModel tương ứng nằm trong [FinancialScreens.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/finance/FinancialScreens.kt) và [FinancialViewModels.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/finance/FinancialViewModels.kt).

**Luồng:** UI gửi create/update/archive/reorder; ViewModel gọi `CategoryRepository`, `AccountRepository` hoặc use case `CreateTransfer`; repository validate rồi DAO insert/update. Account/category có unique normalized name và kiểm tra reference count trước thao tác ảnh hưởng dữ liệu. Transfer có hai foreign key đến account và xuất hiện trong số dư.

**Đầu vào/đầu ra:** name, type, màu/icon, account fields hoặc from/to account + amount; đầu ra là entity/domain và Flow danh sách mới. **Validation/lỗi:** [Validators.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/domain/validation/Validators.kt) có `ValidateCreateTransfer`; `ForeignKey.RESTRICT`, unique index và `Outcome.Failure` ngăn dữ liệu không hợp lệ.

```mermaid
sequenceDiagram
    participant UI
    participant VM as FinancialViewModel
    participant Repo as Repository
    participant DAO
    participant DB as Room
    UI->>VM: submit category/account/transfer
    VM->>Repo: validate + command
    Repo->>DAO: insert/update
    DAO->>DB: persist
    DB-->>DAO: result
    DAO-->>VM: Flow/Outcome
    VM-->>UI: state cập nhật
```

**Cách nói:** “Category và account là dữ liệu nền của transaction. Transaction giữ foreign key RESTRICT nên không xóa bừa category/account đang được tham chiếu. Transfer không phải transaction expense/income; nó điều chỉnh số dư giữa hai account.”

---

## FLOW-CAPTURE — D4. Camera, chọn ảnh và lưu ảnh

### D4.1. Camera

**Điểm bắt đầu:** Capture route, [CaptureScreen.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/capture/CaptureScreen.kt) và [CaptureExperience.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/capture/CaptureExperience.kt).

**Luồng:** xin camera permission → `CameraX` bind preview/camera → `TakePhoto` kiểm tra số ảnh tối đa 10 và location preference → `CameraCaptureTarget` tạo output file → `ImageCapture.OutputFileOptions` ghi ảnh → callback `PhotoCaptured` → `AndroidMediaStore` stage/inspect/normalize → `DraftImage` lưu trong `TransactionDraftStore` → Continue mở editor. Có toggle lens, flash, zoom; permission bị từ chối vĩnh viễn thì mở app settings.

### D4.2. Gallery

`PickMultipleVisualMedia(10)` trả URI; `AndroidPhotoImportSource` dùng `ContentResolver` đọc URI và stage. Draft chỉ lưu staged metadata/URI; file chính thức chưa được commit cho tới khi transaction save thành công.

### D4.3. Media lifecycle

[AndroidMediaStore.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/media/AndroidMediaStore.kt) thực hiện stage, inspect, normalize (EXIF orientation, resize/compress, SHA-256), promote vào vùng owned, mark committed, move/delete/trash và reconcile orphan. `OwnedMediaContentProvider` expose URI nội bộ; `FileProvider` phục vụ chia sẻ file theo Manifest.

**Đầu vào:** permission, camera output hoặc content URI. **Đầu ra:** `StagedMedia`, `DraftImage`, rồi `ImageInput`/`TransactionImageEntity`. **Lỗi:** camera callback failure, URI không đọc được, file thiếu, vượt giới hạn, promote/database failure; state có `errorMessage`, draft có thể đánh dấu `isMissing`.

```mermaid
flowchart LR
    Capture --> Permission{Camera permission?}
    Permission -->|yes| CameraX
    Permission -->|no/permanent| Settings[App settings hoặc báo lỗi]
    Gallery[Photo Picker] --> Import[AndroidPhotoImportSource]
    CameraX --> Stage[stage/inspect/normalize]
    Import --> Stage
    Stage --> Draft[TransactionDraftStore]
    Draft --> Editor
    Editor --> Promote[AndroidMediaStore.promote]
    Promote --> RoomImage[TransactionImageEntity]
    Promote --> Owned[(app owned media)]
```

**Cách nói:** “Ảnh được xử lý file-first. Khi chụp/chọn, app chỉ stage vào draft để người dùng sắp xếp hoặc xóa. Khi bấm lưu giao dịch, use case promote file trước, sau đó ghi metadata vào Room. Nếu bước sau lỗi, file vừa tạo sẽ được cleanup để tránh orphan.”

---

## FLOW-MAP — D5. Location và bản đồ

### D5.1. Gắn location

**Điểm bắt đầu:** Capture bật automatic location hoặc màn hình `ImageLocationScreen` trong [ImageLocationFeature.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/location/ImageLocationFeature.kt).

**Luồng:** kiểm tra fine/coarse permission → `AndroidDeviceLocationPort` chọn FUSED/GPS/NETWORK và request fresh location → nhận `GeoPoint` → có thể reverse address bằng `AddressResolver` → người dùng confirm hoặc nhập latitude/longitude/place name → lưu `PhotoLocation` trong draft/`TransactionImageEntity`.

### D5.2. Mở map, marker và detail

`MapViewModel` gọi `TransactionRepository.observeMapPhotos(filter)`. Repository đọc transaction + images, chỉ map những image có `location`, rồi trả `MapPhoto`. `MapScreen` dùng Google Maps Compose `GoogleMap`/`Marker`; `PhotoMarkerBitmapFactory` tạo marker ảnh. Code có clustering theo cell/zoom. Nhấn marker chọn photo; card có thể mở `TransactionDetail`.

**Lọc:** tháng/date range, income/expense, account, category; map có current-location camera và reverse address. **Đầu vào:** quyền, tọa độ, filter, transaction image metadata. **Đầu ra:** marker và transaction detail. **Lỗi:** thiếu permission, provider không có location, tọa độ không hợp lệ, Maps SDK/API key/mạng; UI giữ trạng thái unavailable/error. Room lưu tọa độ và metadata; Google Maps chỉ là SDK hiển thị.

```mermaid
sequenceDiagram
    participant User
    participant Location as AndroidDeviceLocationPort
    participant Draft
    participant Repo as TransactionRepositoryImpl
    participant DAO as TransactionDao
    participant Map as GoogleMap
    User->>Location: enable/use current location
    Location->>Location: check permission + provider
    Location-->>Draft: PhotoLocation
    Draft->>Repo: save transaction with image location
    Repo->>DAO: transaction_images insert/replace
    User->>Map: open MapScreen + filter
    Map->>Repo: observeMapPhotos(filter)
    Repo->>DAO: observe calendar transactions/images
    DAO-->>Repo: Flow rows
    Repo-->>Map: MapPhoto with coordinates
    Map->>Map: create marker/cluster
    User->>Map: tap marker
    Map-->>User: photo/amount/category and open detail
```

**Cách nói:** “Tọa độ không lấy lại từ Google khi mở map; nó đã được lưu trong `transaction_images`. Map chỉ đọc các ảnh có location, tạo `MapPhoto`, rồi dùng Google Maps Compose để vẽ marker. Vì vậy dữ liệu tài chính và tọa độ nằm offline trong Room, còn bản đồ là lớp hiển thị SDK.”

---

## FLOW-INSIGHTS — D6. Thống kê, lọc, budget và recap

### D6.1. Thống kê

`StatisticsScreen` được đăng ký ở `Navigation`. ViewModel trong [InsightsViewModels.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/insights/InsightsViewModels.kt) nhận filter/date; repository gọi các query projection trong `Daos.kt` để lấy period totals, category totals, day totals, account balance và budget progress. UI hiển thị chart/list, mở transaction search/detail hoặc monthly recap.

### D6.2. Tìm kiếm/lọc giao dịch

`TransactionSearchScreen` → `TransactionSearchViewModel` → `TransactionRepository.page(filter, PageRequest)`. Repository chọn `pageFiltered` nếu không có note query, hoặc `searchFiltered` với FTS `transaction_search MATCH`. Filter gồm range, type, account, category; cursor gồm `beforeEpochMillis`/`beforeId`; DAO giới hạn page size và sắp xếp occurred time giảm dần. Đầu ra là `Page<TransactionSummary>`.

### D6.3. Budget và notification

`BudgetsScreen` lưu budget qua `SaveMonthlyBudget`; `EvaluateBudgetThresholds` đọc progress, ghi `BudgetThresholdEventEntity` để chống gửi trùng, rồi gọi `NotificationPort.publishBudgetThreshold`. [AndroidNotificationPort.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/notification/AndroidNotificationPort.kt) tạo channel và notification. `InsightsScreens.kt` có UI xin `POST_NOTIFICATIONS`.

```mermaid
flowchart LR
    FilterUI --> InsightsVM
    InsightsVM --> InsightsRepo
    InsightsRepo --> ProjectionDao
    ProjectionDao --> Room
    Room --> ProjectionDao --> InsightsVM --> FilterUI
    BudgetSave --> SaveMonthlyBudget --> BudgetDao
    BudgetProgress --> EvaluateBudgetThresholds
    EvaluateBudgetThresholds --> ThresholdEvent[(budget_threshold_events)]
    EvaluateBudgetThresholds --> NotificationPort --> AndroidNotification
```

**Validation/lỗi:** budget validator kiểm tra limit/percent/category; notification permission có thể bị từ chối; event unique key ngăn trùng. Notification hiện xác minh cho budget threshold, không phải Smart Habit.

---

## FLOW-WIDGET — D7. Widget và mở app từ widget

Manifest đăng ký `LatestTransactionWidgetReceiver`, `TodayRecapWidgetReceiver`, `WeeklyRecapWidgetReceiver` và `BillLocketWidgetReceiver`. Widget đọc dữ liệu qua widget repository/use case/Glance. Khi transaction create/update/delete thành công, `WidgetUpdatePort.requestRefresh()` được gọi.

Khi người dùng chạm widget, intent extra `WIDGET_ACTION_EXTRA` và `WIDGET_ID_EXTRA` đi vào `MainActivity`. `consumeWidgetIntent` tạo `WidgetLaunch`; `Navigation` xử lý:

- `WIDGET_ACTION_CAPTURE` → capture với draft mới.
- `WIDGET_ACTION_DETAIL` → detail sau `parseRouteId`.
- `WIDGET_ACTION_TODAY` → day gallery theo epoch day.
- `WIDGET_ACTION_WEEKLY` → statistics.

Đây là một nhánh entry point khác launcher nhưng cuối cùng vẫn vào cùng `NavHost`.

---

## FLOW-BACKUP — D8. Backup, settings và monthly recap

- [AndroidPortableBackup.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/backup/AndroidPortableBackup.kt) export database/media, kiểm tra tên entry an toàn, có option include locations; import replace phục hồi dữ liệu và có recovery khi import gián đoạn.
- `StorageBackupScreen`/settings gọi backup port; đây là luồng file/database, không phải đồng bộ backend.
- `MonthlyRecapScreen` và `MonthlyRecapViewModel` đọc transaction trong date range, dựng recap model; `AndroidMonthlyRecapExporter` xuất recap. Debug-only `MonthlyRecapDemoActivity`/Seeder chỉ nằm ở `app/src/debug`, không phải entry point release.

---

## FLOW-NOTIFICATION — G. Smart Habit Reminder và notification

### Trạng thái xác minh

**Smart Habit Reminder chưa được triển khai trong source hiện tại.** Tìm kiếm source không thấy entity, DAO, repository, use case, ViewModel, Worker hoặc thuật toán có tên/ý nghĩa `SmartHabit`, `Smart Habit` hay `habit`.

Do đó chưa thể khẳng định các bước sau vì không có code:

1. Không có truy vấn lịch sử dành riêng cho habit.
2. Không có thuật toán phát hiện ngày/giờ thói quen.
3. Không có điều kiện “quên ghi giao dịch”.
4. Không có WorkManager worker cho habit.
5. Không có kiểm tra trùng notification cho habit.
6. Không có PendingIntent mở màn hình habit.

### Những phần dễ bị nhầm

- WorkManager thật là [MediaReconciliationWorker.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/media/MediaReconciliationWorker.kt), chạy reconcile media mỗi 24 giờ.
- Notification thật là `AndroidNotificationPort.publishBudgetThreshold`, dùng cho vượt ngưỡng budget.
- `POST_NOTIFICATIONS` có trong Manifest và UI budget, nhưng không chứng minh Smart Habit đã tồn tại.

### Notification budget đã triển khai

`EvaluateBudgetThresholds` → ghi `budget_threshold_events` với khóa budget/threshold → `AndroidNotificationPort` tạo channel và gọi Android notification. Quyền `POST_NOTIFICATIONS` được xin ở UI khi cần. Giới hạn thực tế là permission người dùng và chính sách Android; giới hạn scheduling của habit không áp dụng vì habit chưa có worker.

---

## FLOW-DATABASE — E. Luồng database và quan hệ dữ liệu

### E1. Khởi tạo

[DatabaseModule.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/di/DatabaseModule.kt) gọi:

```kotlin
Room.databaseBuilder(context, BillLocketDatabase::class.java, "billlocket.db")
    .addCallback(DatabaseInitializer.callback)
    .build()
```

[BillLocketDatabase.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/data/local/BillLocketDatabase.kt) khai báo version `1`, export schema và tám entity.

### E2. Entity và quan hệ

| Entity/table | Vai trò | Quan hệ đã xác minh |
|---|---|---|
| `AccountEntity` / `accounts` | Ví/tài khoản | Được transaction/transfer tham chiếu |
| `CategoryEntity` / `categories` | Danh mục income/expense | Được transaction/budget tham chiếu |
| `TransactionEntity` / `transactions` | Giao dịch | FK category/account, RESTRICT |
| `TransactionImageEntity` / `transaction_images` | Metadata ảnh | FK transaction, CASCADE khi hard delete |
| `TransferEntity` / `transfers` | Chuyển tiền | Hai FK from/to account, RESTRICT |
| `BudgetEntity` / `budgets` | Hạn mức tháng | FK category, có thể null category |
| `BudgetThresholdEventEntity` | Đã phát threshold | FK budget, CASCADE |
| `TransactionSearchEntity` / `transaction_search` | FTS note/search | Liên kết transaction bằng ID dữ liệu |

```mermaid
erDiagram
    ACCOUNTS ||--o{ TRANSACTIONS : account_id
    CATEGORIES ||--o{ TRANSACTIONS : category_id
    TRANSACTIONS ||--o{ TRANSACTION_IMAGES : transaction_id
    ACCOUNTS ||--o{ TRANSFERS : from_account_id
    ACCOUNTS ||--o{ TRANSFERS : to_account_id
    CATEGORIES ||--o{ BUDGETS : category_id
    BUDGETS ||--o{ BUDGET_THRESHOLD_EVENTS : budget_id
    TRANSACTIONS ||--o| TRANSACTION_SEARCH : transaction_id
```

Sơ đồ chỉ thể hiện foreign key được khai báo trong `Entities.kt`; `transaction_search` được DAO cập nhật cùng transaction nhưng không khai báo `ForeignKey` trong entity.

### E3. Trình tự thêm/mở/xóa

- **Thêm:** promote media (nếu có) → repository map entity → `TransactionDao.create @Transaction` insert transaction, images, FTS search → mark media committed.
- **Mở lại app:** ViewModel gọi repository; DAO query `deleted_at IS NULL`; repository map `TransactionWithImages`/projection thành domain; Flow đưa lên UI.
- **Xóa:** soft delete transaction; active query ẩn bản ghi; undo restore trong 5 giây; purge hard delete rồi cleanup owned media.
- **Update:** `TransactionDao.replace @Transaction` update transaction, thay images, thay FTS search.
- **Migration:** database version hiện là `1`; source khảo sát không thấy migration chain. Không nên tuyên bố có migration.

---

## FLOW-CLASS-MAP — H. Bản đồ liên kết class

| Class | Tầng | Được gọi bởi | Gọi đến | Chức năng |
|---|---|---|---|---|
| `MainApplication` | Android/app | Android | Coil, `MediaWorkScheduler` | Khởi tạo process |
| `MainActivity` | UI host | Android | `BillLocketApp`, locale controller | Entry activity |
| `Navigation` | navigation/UI | `BillLocketApp` | Screens, `NavController` | Route và bottom bar |
| `HomeViewModel` | feature | `HomeScreen` | repositories/flows | Dashboard state |
| `CaptureViewModel` | feature | `CaptureScreen` | draft/media/location | Chụp/chọn ảnh |
| `TransactionEditorViewModel` | feature | editor screen | create/update use case, repositories | Form giao dịch |
| `TransactionDetailViewModel` | feature | detail screen | delete/restore/repository | Detail và xóa |
| `TransactionSearchViewModel` | feature | search screen | `TransactionRepository.page` | Lọc/tìm kiếm |
| `MapViewModel` | feature | map screen | `observeMapPhotos` | Marker/filter |
| `CreateTransactionWithMedia` | domain use case | editor VM | `MediaStorePort`, repository | Ghi giao dịch + ảnh |
| `UpdateTransactionWithMedia` | domain use case | editor VM | media/repository | Sửa giao dịch + ảnh |
| `DeleteTransaction` | domain use case | detail VM | repository/widget/clock | Soft delete + undo token |
| `TransactionRepositoryImpl` | data | use cases/ViewModels | DAO/settings | Map và persistence |
| `TransactionDao` | data DAO | repository | Room | CRUD/query/FTS |
| `BillLocketDatabase` | data | Hilt module | entities/DAOs | Room database |
| `AndroidMediaStore` | platform/data | media port/use cases | file system/ContentResolver | Lifecycle ảnh |
| `AndroidDeviceLocationPort` | platform | capture/location feature | `LocationManager` | Lấy vị trí |
| `AndroidNotificationPort` | platform | budget use case | NotificationManager | Budget notification |
| `MediaReconciliationWorker` | background | WorkManager | media store | Dọn/reconcile media |

### Phân biệt quan hệ

- **Gọi hàm:** `TransactionEditorViewModel` gọi `CreateTransactionWithMedia.invoke`.
- **Phụ thuộc:** Hilt bind `TransactionRepository` tới `TransactionRepositoryImpl`; use case phụ thuộc interface, không phụ thuộc trực tiếp DAO.
- **Quan hệ dữ liệu:** `TransactionEntity` có FK đến account/category; `TransactionImageEntity` có FK đến transaction. Đây không phải quan hệ gọi hàm.

```mermaid
flowchart TD
    MainActivity --> Navigation
    Navigation --> HomeScreen
    Navigation --> CaptureScreen
    Navigation --> TransactionEditorScreen
    Navigation --> MapScreen
    TransactionEditorScreen --> TransactionEditorViewModel
    TransactionEditorViewModel --> CreateTransactionWithMedia
    CreateTransactionWithMedia --> TransactionRepository
    TransactionRepository --> TransactionRepositoryImpl
    TransactionRepositoryImpl --> TransactionDao
    TransactionDao --> BillLocketDatabase
    BillLocketDatabase --> TransactionEntity
    BillLocketDatabase --> TransactionImageEntity
```

---

## FLOW-DEFENSE — I. Kịch bản thuyết trình

### Phiên bản 30 giây

“BillLocket là app Android Kotlin dùng Jetpack Compose cho UI, Hilt cho dependency injection và Room cho dữ liệu local. Khi mở app, `MainApplication` cấu hình image cache và đăng ký media worker; `MainActivity` dựng Compose; `Navigation` mở `HomeScreen`. Với một giao dịch, UI gửi action vào ViewModel, ViewModel gọi use case/repository, repository ghi Room qua DAO. Dữ liệu trả về bằng Flow nên dashboard và thống kê tự cập nhật. Ảnh được stage rồi promote vào media riêng và liên kết bằng `transaction_images`; map đọc tọa độ ảnh từ Room.”

### Phiên bản 2 phút

“Manifest khai báo `MainApplication` và `MainActivity` là launcher. Application cài Coil cache và WorkManager reconcile ảnh mỗi 24 giờ. Hilt tạo graph gồm Room database, DAO, repository và các Android port. Activity collect settings, áp theme rồi gọi Navigation với start destination là home. Các màn hình Compose theo feature có ViewModel quản lý state/effect. Khi thêm giao dịch, editor kiểm tra amount, category, account và thời gian. Nếu có ảnh, media store promote file trước; repository sau đó dùng `TransactionDao.create` để ghi transaction, ảnh metadata và search index trong một transaction Room. Khi đọc, DAO phát Flow hoặc projection, repository map về domain và ViewModel đưa state lại UI. Xóa dùng soft delete, có undo 5 giây, rồi mới purge file. Thống kê dùng projection query; map dùng location đã lưu trong image. Notification hiện có là budget threshold, còn Smart Habit chưa triển khai.”

### Phiên bản 5 phút

“Em trình bày theo bốn lớp. Lớp UI là Compose screen và ViewModel theo feature; lớp domain chứa model, validator, repository contract và use case; lớp data dùng Room entity/DAO/repository implementation; lớp platform adapter kết nối CameraX, LocationManager, Google Maps, media file, notification và widget. Hilt nối các lớp này bằng SingletonComponent.

Luồng khởi động đi từ Manifest vào Application rồi Activity. Application không tự đọc transaction; nó chỉ cấu hình cache và schedule media reconciliation. Activity xử lý widget intent, collect settings và dựng NavHost. Navigation có các top-level Home, Statistics, Map, More và các route detail/editor/capture.

Khi tạo transaction, capture tạo draft và stage ảnh. Người dùng có thể chụp bằng CameraX hoặc chọn tối đa 10 ảnh bằng Photo Picker. Editor nạp account/category, kiểm tra form và gọi `CreateTransactionWithMedia`. Use case promote file, repository tạo entity, DAO ghi transaction/images/search atomic. Nếu lỗi, file đã promote bị xóa. Update thay ảnh bằng `replace`; delete soft-delete và có undo.

Room có account, category, transaction, transaction image, transfer, budget, threshold event và FTS search. Foreign key transaction tới account/category là RESTRICT; image tới transaction là CASCADE khi hard delete. Map không lưu marker riêng; repository chuyển image có location thành `MapPhoto`, Google Maps Compose chỉ render marker và cluster. Thống kê đọc projection query, search dùng FTS và cursor paging. Widget có thể gọi ngược vào Activity bằng action extra.

Cuối cùng, em phân biệt rõ hai chức năng nền: WorkManager hiện là reconcile media, notification hiện là budget threshold có event chống trùng. Source chưa có Smart Habit Reminder, nên em không trình bày nó như chức năng đã hoàn thiện.”

---

## FLOW-QUICK-LOOKUP — J. Tra cứu nhanh khi bị hỏi

| Thầy hỏi | Luồng cần xem | File cần mở | Hàm/class quan trọng | Trả lời nhanh |
|---|---|---|---|---|
| App mở màn hình nào đầu tiên? | `FLOW-STARTUP` | `Navigation.kt` | `NavHost`, `RoutePattern.HOME` | Home là start destination |
| Hilt khởi tạo ở đâu? | `FLOW-ARCHITECTURE` | `MainApplication.kt`, `di/*` | `@HiltAndroidApp`, modules | Hilt SingletonComponent |
| Database tạo ở đâu? | `FLOW-DATABASE` | `DatabaseModule.kt`, `BillLocketDatabase.kt` | `Room.databaseBuilder` | Local `billlocket.db` |
| Thêm giao dịch đi qua đâu? | `FLOW-TRANSACTION` | `TransactionEditorViewModel.kt`, `FinancialUseCases.kt` | `CreateTransactionWithMedia` | Editor → use case → repository → DAO |
| Ảnh có lưu ngay khi chụp không? | `FLOW-CAPTURE` | `CaptureViewModel.kt`, `AndroidMediaStore.kt` | stage/promote/commit | Chụp là staged; save mới promote/commit |
| Xóa có xóa ngay không? | `FLOW-TRANSACTION` | `FinancialUseCases.kt`, `Daos.kt` | `DeleteTransaction`, `purgeDeleted` | Soft delete, undo 5 giây, purge sau |
| Search dùng gì? | `FLOW-INSIGHTS` | `TransactionRepositoryImpl.kt`, `Daos.kt` | `searchFiltered`, FTS `MATCH` | FTS cho note + filter/cursor |
| Map lấy marker từ đâu? | `FLOW-MAP` | `MapFeature.kt`, `TransactionRepositoryImpl.kt` | `observeMapPhotos` | Ảnh có location trong Room |
| Tọa độ lưu ở đâu? | `FLOW-DATABASE`/`FLOW-MAP` | `Entities.kt` | `TransactionImageEntity` | latitude/longitude/place metadata |
| Có backend không? | `FLOW-ARCHITECTURE` | `app/build.gradle.kts`, repositories | local Room | Chưa xác minh API backend; tài chính local-first |
| WorkManager làm gì? | `FLOW-NOTIFICATION` | `MediaReconciliationWorker.kt` | `MediaWorkScheduler.schedule` | Reconcile media mỗi 24 giờ |
| Có Smart Habit không? | `FLOW-NOTIFICATION` | Toàn bộ source notification/media | không có class habit | Chưa triển khai |
| Notification dùng cho gì? | `FLOW-INSIGHTS` | `AndroidNotificationPort.kt` | `publishBudgetThreshold` | Budget threshold |
| Widget mở đúng màn hình thế nào? | `FLOW-WIDGET` | `MainActivity.kt`, `Navigation.kt` | `consumeWidgetIntent`, `LaunchedEffect` | Action extra → route |
| Category xóa thế nào khi đang được dùng? | `FLOW-CATEGORY` | `Entities.kt`, `FinancialViewModels.kt` | FK RESTRICT/reference count | Không xóa nếu còn tham chiếu |
| Có transaction Room không? | `FLOW-DATABASE` | `Daos.kt` | `TransactionDao.create/replace` | Có `@Transaction` cho create/replace |
| Có migration chưa? | `FLOW-DATABASE` | `BillLocketDatabase.kt` | `version = 1` | Chưa thấy migration chain trong source |

### Từ khóa Ctrl+F

- `FLOW-ARCHITECTURE`: công nghệ, tầng, DI, offline/backend.
- `FLOW-STARTUP`: Manifest → Application → Activity → Home.
- `FLOW-GENERAL`: mẫu đọc/ghi/Flow/navigation.
- `FLOW-HOME`: Home/Dashboard.
- `FLOW-TRANSACTION`: create/update/delete/undo.
- `FLOW-CATEGORY`: category/account/transfer.
- `FLOW-CAPTURE`: camera/gallery/media lifecycle.
- `FLOW-MAP`: permission/location/marker/map.
- `FLOW-INSIGHTS`: statistics/search/filter/budget.
- `FLOW-WIDGET`: widget action và refresh.
- `FLOW-BACKUP`: export/import và recap.
- `FLOW-DATABASE`: entity/DAO/relation/Room transaction.
- `FLOW-NOTIFICATION`: budget notification và Smart Habit status.
- `FLOW-CLASS-MAP`: class dependency.
- `FLOW-DEFENSE`: kịch bản 30 giây/2 phút/5 phút.
- `FLOW-QUICK-LOOKUP`: bảng hỏi đáp bảo vệ.

---

## Kết luận và giới hạn xác minh

Các luồng đã xác minh là: khởi động, DI, navigation, Home/Dashboard, transaction CRUD, category/account/transfer, camera, gallery, media lifecycle, location, map/marker, statistics, filtering/search, budget, notification budget, widget, backup và monthly recap. Các luồng nền đã xác minh là media reconciliation và widget refresh.

Chưa xác minh/chưa triển khai trong source hiện tại: Smart Habit Reminder, thuật toán phát hiện thói quen/quên ghi giao dịch, habit worker và notification habit; một backend API riêng; migration sau database version 1. Những phần này không được mô tả như tính năng đang hoạt động.
