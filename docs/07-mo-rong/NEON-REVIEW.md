# Review Phản Biện Kế Hoạch Mở Rộng BillLocket (Bản nháp v0)

> **Người review:** Thành viên (Neon)  
> **Gửi tới:** LEAD (Claude)  
> **Đối tượng review:** `D:\ForIntern\BillLocket\docs\07-mo-rong\KE-HOACH-MO-RONG-DRAFT.md`  
> **Ngày:** 2026-12-05  
> **Phạm vi kiểm chứng:** Đọc trực tiếp mã nguồn trên 3 repo `BillLocket`, `BillLocket.Backend`, `billlocket-ai-service` và đối chiếu với `docs/01-bao-cao/BAO-CAO-V2.md`, `docs/03-khao-sat/GOP-Y-GIANG-VIEN.md`, `docs/03-khao-sat/KHAO-SAT-TOI-UU-AI.md`.

---

## Nhận xét tổng quát

Hướng đi của bản nháp đúng về mặt chiến lược: đưa BillLocket từ thuần offline sang **offline-first kết hợp đồng bộ trực tuyến + AI**, qua đó lấp hai ô đang bị đánh dấu *"Ngoài phạm vi"* trong Bảng 1.1 của `BAO-CAO-V2.md` (**Mạng** và **Năng lượng**).

Tuy nhiên, đối chiếu mã nguồn thật và tiêu chí chấm vấn đáp của ThS. Lê Bá Cường (`docs/03-khao-sat/GOP-Y-GIANG-VIEN.md`), bản nháp hiện có **4 vấn đề lớn cần sửa trước khi chốt**:

1. **Lệch trọng tâm sang Backend & tính năng**: Một nửa danh sách T1–T10 là tối ưu backend thuần (T1, T6, T10), tính năng chịu lỗi không có CŨ/MỚI hiệu năng thật (T4, T9) hoặc thuật toán nghiệp vụ không đo được trên mobile (T7). Dễ bị hội đồng hỏi vặn *"đây là môn Tối ưu phần mềm di động hay Backend?"*.
2. **Bỏ lỡ "mỏ vàng" tối ưu AI di động đã khảo sát sẵn**: Bản nháp chưa kế thừa `docs/03-khao-sat/KHAO-SAT-TOI-UU-AI.md` (lập 03/12/2026) — nơi đã chỉ ra các lỗi thật ngay trong code app (`2048px` vs `1600px`, bug `inSampleSize = 1` gây ~60 MB peak native heap, ML Kit chạy song song trùng với AI server). Ngược lại, đề xuất **D2** lọc bỏ ảnh không phải hóa đơn lại **phá tính năng gợi ý ảnh đồ ăn/chuyển khoản** đã thiết kế.
3. **Thiếu 2 mắt xích dữ liệu làm tắc B3 (chia theo món)**: AI service hiện không trả `discounts`/`surcharges` (VAT/phí) ra JSON, còn app Android đang vứt bỏ hoàn toàn trường `items` khi parse và chưa lưu xuống Room.
4. **Lộ trình 26 ngày quá lạc quan cho 1 người chính + 1 người AI**: Khối lượng thực tế cho phạm vi nháp rơi vào khoảng 33–38 ngày, dễ vỡ tiến độ ở phần ShareBill và không kịp đo lặp + luyện vấn đáp.

---

## (A) Xác nhận / sửa hiện trạng (kèm bằng chứng mã nguồn)

### A.1. `BillLocket.Backend` (`D:\ForIntern\BillLocket.Backend`)

**Xác nhận đúng:** Auth cốt lõi (đăng ký, xác thực email, JWT, refresh token rotation + family revoke, logout, khóa 5 lần/15 phút), đổi username có cooldown 30 ngày, domain `Friendship`, `SendFriendRequestHandler`, `ShareBill` 5 trường, thiếu rate limiting / ProblemDetails chung / pagination / health check / Push, và `BillLocket.Application/Friendships/` chưa commit (`git status` xác nhận untracked).

**Cần sửa / bổ sung 6 điểm quan trọng bản nháp chưa nêu:**

1. **`GET /api/v1/auth/me` không trả `UserName` và `DisplayName`**:
   - Bằng chứng: `BillLocket.Api/Controllers/AuthController.cs:59-70`, `BillLocket.Application/DTOs/MeResponse.cs:3`, `BillLocket.Infrastructure/Services/JwtTokenService.cs:30-35`.
   - `Me()` chỉ đọc `sub` và `email` từ JWT claim và trả `MeResponse(userId, email)`. App Android (A2) sau khi đăng nhập sẽ **không biết username, displayName hay ngày được đổi username tiếp theo** trừ khi bổ sung `GET /api/v1/users/me` đọc từ `UserManager`/DB.
2. **Đăng ký gửi SMTP đồng bộ + bắt buộc xác thực email (`RequireConfirmedEmail = true`)**:
   - Bằng chứng: `BillLocket.Api/Program.cs:62`, `BillLocket.Api/appsettings.json:13-22` (`PublicBaseUrl = http://localhost:5087`, `Smtp = localhost:1025`), `BillLocket.Infrastructure/Services/AuthService.cs:54-69` (gọi `SendVerificationEmailAsync` trực tiếp không có `try/catch`, khác với `ResendVerificationAsync` ở `AuthService.cs:158-172`).
   - Hệ quả: nếu máy chạy Backend không bật Mailpit/SMTP cục bộ, `POST /api/v1/auth/register` **tạo xong user trong DB rồi nổ 500**, khiến user kẹt ở trạng thái chưa confirm và không thể login. Link `http://localhost:5087/...` cũng không bấm được từ điện thoại thật.
3. **Cấu hình phụ thuộc máy cá nhân và bật `UseHttpsRedirection()`**:
   - Bằng chứng: `BillLocket.Api/appsettings.json:3` hardcode `Server=SUTHYY;Database=BillLocketDB;Trusted_Connection=True`, `BillLocket.Api/BillLocket.Api.csproj:7` giấu `Jwt:Key` trong User Secrets (không có file mẫu hướng dẫn setup cho thành viên khác), `BillLocket.Api/Program.cs:129` gọi `app.UseHttpsRedirection()` sẽ redirect 307 khi app Android gọi HTTP qua LAN/localhost.
4. **`SendFriendRequestHandler` và `Friendship` còn lỗi race condition & bẫy EF Core SQL Server**:
   - Bằng chứng: `BillLocket.Application/Friendships/UseCases/SendFriendRequestHandler.cs:46-108`, `BillLocket.Application/Friendships/FriendshipErrors.cs:31-33`, `BillLocket.Application/Friendships/DTOs/SendFriendRequestRequest.cs:3-4`, `BillLocket.Api/Program.cs:84-92`.
   - Handler **chưa được đăng ký DI** trong `Program.cs`, còn 4 comment `// TODO:` thừa (`:46-49`), và **không bắt `DbUpdateException` / `DbUpdateConcurrencyException`** khi A và B gửi kết bạn đồng thời (vi phạm unique index `(UserLowId, UserHighId)`) hoặc reopen đồng thời (xung đột `RowVersion`), dù đã khai báo `FriendshipErrors.ConcurrencyConflict`.
   - `SendFriendRequestRequest` nhận `TargetUserId` (canonical GUID), không nhận username — nên API tìm kiếm user bắt buộc phải trả kèm `userId`.
   - `BillLocket.Domain/Entities/Friendship.cs:14-18` dùng `string` cho 4 cột UserId: khi viết EF configuration trên SQL Server bắt buộc phải đặt `HasMaxLength(450)` (khớp `AspNetUsers.Id` tại `BillLocketDbContextModelSnapshot.cs:94-95`) trước khi tạo index, vì **SQL Server cấm tạo index trên `nvarchar(max)`**; đồng thời FK tới `AspNetUsers` phải dùng `DeleteBehavior.NoAction` (SQL Server cấm multiple cascade paths).
   - `BillLocket.Domain.Tests/UnitTest1.cs` mới có 8 test (chưa test `Reopen`, `EnsureCanCancel`, `EnsureCanUnfriend`).
5. **Bảng `ShareBills` đã có trong migration nhưng cột chưa chuẩn hóa**:
   - Bằng chứng: `BillLocket.Infrastructure/Persistence/BillLocketDbContext.cs:17`, `BillLocket.Infrastructure/Persistence/Migrations/BillLocketDbContextModelSnapshot.cs:67-90`.
   - `Title` và `CurrencyCode` đang là `nvarchar(max)`, chưa có `CreatedByUserId`, `UpdatedAt`, `RowVersion`, `IdempotencyKey`, `Status`, `DeletedAt`.
6. **Không đồng nhất Result pattern & thiếu Global Exception Handler**:
   - Bằng chứng: `USERNAME_TECHNICAL_AUDIT.md:17`, `BillLocket.Infrastructure/Services/UserService.cs:22,76-77,103`, `BillLocket.Api/Controllers/UsersController.cs:37`.
   - Phase 2 dùng `RegisterResult`/`LoginResult`/`RefreshTokenRotationResult`; Phase 3 dùng `Result<T>`/`AppError`. `UserService.cs:103` ném `InvalidOperationException` thẳng ra ngoài trong khi `Program.cs` chưa có `AddProblemDetails()` / `UseExceptionHandler()`.

### A.2. `billlocket-ai-service` (`D:\billlocket-ai-service`)

**Xác nhận đúng:** Ba endpoint `/v1/receipts/extract`, `/v1/entries/parse`, `/v1/recaps/narrate`, kiểm tra device token constant-time trước khi đọc body (`app/main.py:143-149`, `app/auth.py:9-23`), xóa EXIF & xử lý trong RAM (`app/imaging.py:29-50`, `app/main.py:94`), `ModelLimiter` in-process 1 worker (`app/limiter.py:16-63`), Prometheus `/metrics`, và repo chưa có commit nào (`git log` báo branch `main` rỗng).

**Cần sửa / bổ sung 4 điểm quan trọng:**

1. **Model vision đã đổi sang `qwen38-27b` và số đo độ trễ trong nháp đã lỗi thời**:
   - Bằng chứng: `app/config.py:83` (`vision_model = "qwen38-27b"`), `deploy/ai.env.example:7`, `docs/03-khao-sat/KHAO-SAT-TOI-UU-AI.md:17,25`.
   - Con số `5–6 s / 16 s / 29 s` trong bản nháp lấy từ `README.md:142` (đo ngày 2026-10-18 trên model `qwen35-27b` BF16 cũ). Trên `qwen38-27b` (FP8), đo nhanh hóa đơn 3 món sạch chỉ còn **~7,2 s**. Phải đo lại baseline trên `qwen38-27b`.
2. **Response `/v1/receipts/extract` đang VỨT `discounts` và `surcharges` (VAT/phí dịch vụ)**:
   - Bằng chứng: `app/receipts.py:187-216`.
   - Model vẫn trích xuất `discounts` và `surcharges` (`receipts.py:62-63`) và `_select_amount` dùng chúng để đối chiếu tổng (`:190-191`), **nhưng dict trả về ở `:203-216` không hề chứa `discounts` hay `surcharges`**. Điều này chặn trực tiếp tính năng **B3** (phân bổ VAT/phí theo tỷ lệ).
3. **Thư mục `eval-data/` không tồn tại trong repo và `eval_receipts.py` chưa chấm được `items`**:
   - Bằng chứng: `.gitignore:8` (`eval-data/`), kiểm tra thư mục thực tế không có `eval-data`, và `scripts/eval_receipts.py:3-6,54-71` chỉ chấm `amount` và `category_id`, chưa có schema ground-truth lẫn metric cho `items` như D1 yêu cầu.
4. **Điểm nghẽn có sẵn ở server chưa được nháp nhắc tới**:
   - `app/config.py:92` đặt `image_max_edge = 1600`, còn `app/imaging.py:40-42` luôn decode và nén lại JPEG `quality=90` kể cả khi ảnh gửi lên đã hợp lệ và ≤ 1600 px.
   - `app/receipts.py:23` cho phép `MAX_TOKENS = 4_000` với tên trường JSON dài; `app/main.py:254-273` luôn gọi model `qwen35-4b` cho mọi câu Quick Entry bất kể quy tắc đã tách xong số tiền/ngày (`app/entries.py:3`).

### A.3. App Android (`D:\ForIntern\BillLocket`)

**Xác nhận đúng:** Đã tích hợp `RemoteReceiptAssistant` (2048 px q90, LRU 20 trong RAM), `RemoteQuickEntryAssistant`, ML Kit Image Labeling, cài đặt URL/token, chưa có tài khoản/Backend/đồng bộ/FCM.

**Cần bổ sung 7 sự thật kỹ thuật quan trọng từ mã nguồn:**

1. **App đang BỎ QUA hoàn toàn `items` (và `date`, `scene`) từ phản hồi OCR và Room chưa lưu `items`**:
   - Bằng chứng: `app/src/main/java/com/billlocket/app/feature/transaction/ai/remote/AiServiceResponses.kt:16-52`, `.../ai/ReceiptSuggestionModels.kt:11-20`, `.../data/local/BillLocketDatabase.kt:22-35`, `.../data/local/entity/Entities.kt:74-88`.
   - Do đó các giao dịch đã lưu sẵn trong app (B1) không có danh sách món để đưa sang B3 nếu không mở rộng parser + thêm bảng `transaction_receipt_items` (Room migration v2 → v3).
2. **`POST /v1/recaps/narrate` chưa tích hợp trên Android**:
   - Bằng chứng: `app/src/main/java/com/billlocket/app/feature/recap/MonthlyRecapViewModel.kt:57-138` chỉ tổng hợp cục bộ, không gọi AI service.
3. **Lỗi hiệu năng thật đang tồn tại sẵn trong luồng AI Android** (đã nêu ở `KHAO-SAT-TOI-UU-AI.md` nhưng vắng bóng trong bản nháp):
   - **Mismatch độ phân giải**: `RemoteReceiptAssistant.kt:132` nén `MAX_EDGE = 2048` trong khi server cắt xuống `1600` (`billlocket-ai-service/app/config.py:92`) → gửi dư **~39% pixel** rồi bị server nén lại lần 2.
   - **Lỗi tính `inSampleSize`**: `RemoteReceiptAssistant.kt:106` (`while (maxOf(w, h) / (sample * 2) >= MAX_EDGE)`) khiến ảnh 12 MP (`4000×3000`) bị `inSampleSize = 1` → decode full ~48 MB + `createBitmap` ~12,6 MB (**~60 MB peak native heap**), đồng thời mở file ảnh 3 lần (`:102, :107, :110`).
   - **Chạy trùng ML Kit và AI Server trên cùng một ảnh**: `TransactionEditorViewModel.kt:263-266, 292-294, 418-419, 505-523` gọi cả `checkAndTriggerAnalysis` (ML Kit decode 1024 px ở `AndroidMlKitImageCategorySuggestionEngine.kt:50,189`) lẫn `checkAndTriggerReceipt` (AI Server) đồng thời, rồi khi server trả về thì thay thế kết quả ML Kit (`ReceiptSuggestionModels.kt:73-74`).
4. **App ĐÃ CÓ sẵn `KeystoreSecretCipher` (AES/GCM/NoPadding trên `AndroidKeyStore`)**:
   - Bằng chứng: `app/src/main/java/com/billlocket/app/feature/transaction/ai/remote/AiServiceSettingsStore.kt:83-117`.
   - Không cần tìm *"EncryptedDataStore"* (không có artifact Jetpack chính thức) hay `androidx.security:security-crypto` (đã deprecated); chỉ cần tách `KeystoreSecretCipher` ra lớp dùng chung cho JWT/refresh token (A2).
5. **Chưa có thư viện HTTP hiện đại, chưa có `HiltWorkerFactory`, Coil 3 chưa có network fetcher**:
   - Bằng chứng: `gradle/libs.versions.toml:1-97`, `app/build.gradle.kts:109-168`, `AiServiceHttpClient.kt:58-131` (dùng `HttpURLConnection` thuần, `useCaches = false`), `MainApplication.kt:30-36` (`Configuration.Builder().build()` mặc định, tắt `WorkManagerInitializer` ở `AndroidManifest.xml:63-71`).
   - Lưu ý thêm: `AndroidManifest.xml:11` và `app/src/main/java/com/billlocket/app/notification/AndroidNotificationPort.kt:24-71` đã có sẵn quyền `POST_NOTIFICATIONS` và `NotificationChannel` (cho cảnh báo ngân sách).
6. **Build type `before` có `applicationIdSuffix = ".before"`**:
   - Bằng chứng: `app/build.gradle.kts:53-60`. Khi tích hợp Firebase (`google-services` plugin), `google-services.json` phải khai báo cả `com.billlocket.app` và `com.billlocket.app.before` để không gãy bản build so sánh side-by-side.
7. **Quy ước tiền tệ hiện hành là VND nguyên (`Long`)**:
   - Bằng chứng: `domain/model/Money.kt:22-25`, `docs/06-ky-thuat/05-BUSINESS-RULES.md:56-57`, `AiServiceResponses.kt:11`, `QuickEntryRules.kt:186` (`MAX_AMOUNT = 1_000_000_000L`). Toàn app dùng 1 minorUnit = 1 VND.

---

## (B) Góp ý danh mục chức năng (MoSCoW)

Nguyên tắc lọc theo `GOP-Y-GIANG-VIEN.md`: **môn học không chấm số lượng chức năng xã hội**, mà chấm **chiều sâu tối ưu di động** và **bằng chứng đo lường**. Chức năng chỉ nên giữ những gì phục vụ trực tiếp bài toán tối ưu và tạo luồng demo mạch lạc.

| Mã | Mức nháp | Đề xuất mới | Lý do & điều chỉnh cụ thể |
|---|---|---|---|
| **A1** | Must | **Must** (+ sửa thiếu sót) | Giữ trọn luồng kết bạn + tìm kiếm prefix. **Bổ sung bắt buộc:** `GET /api/v1/users/me` (trả `userName`, `displayName`, `usernameChangedAt`) và cờ `AutoConfirmEmail` cho môi trường dev/demo. |
| **A2** | Must | **Must** | Giữ đăng nhập/đăng ký, màn Bạn bè. Tái sử dụng `KeystoreSecretCipher` sẵn có. Bắt buộc cài **OkHttp `Authenticator` có `Mutex`** để chống race condition refresh token. |
| **A3** (Block) | Should | **Cắt (Won't)** | Không đẻ ra bài toán tối ưu nào nhưng làm phình điều kiện lọc ở mọi query (Search, Friendship, ShareBill, Push). Cắt ngay để tiết kiệm 2–3 ngày công. |
| **B1** | Must | **Must (thu gọn ảnh!)** | **Bỏ upload ảnh hóa đơn gốc lên Backend** ở phạm vi đồ án (chỉ đồng bộ metadata bill + danh sách món OCR JSON; ảnh hóa đơn giữ local ở máy người tạo). Nếu upload ảnh sẽ phát sinh Object Storage, bảo mật URL ảnh, thêm `coil-network-okhttp`, đội scope quá lớn. |
| **B2** | Must | **Must (khóa cứng VND)** | Giữ chia đều / chia tùy chỉnh, kiểm tra tổng = `TotalAmountMinor` bằng `long`. Khóa cứng `CurrencyCode = "VND"` trong đồ án để tránh bẫy tỷ giá/exponent đa tiền tệ. |
| **B3** (Chia theo món OCR) | Should | **Nâng lên Must** | Đây là **điểm kết nối giá trị nhất** biến OCR và ShareBill thành một câu chuyện sản phẩm liền mạch (thay vì 2 tính năng rời rạc). Yêu cầu bổ sung `discounts`/`surcharges` ở AI service + lưu `items` vào Room. |
| **B4** | Must | **Must** | Giữ 3 trạng thái `Unpaid` → `ClaimedPaid` → `Confirmed` (đủ tạo luồng Outbox/Idempotency và sự kiện Push). |
| **B5** (Số dư ròng + tối giản nợ) | Should | **Hạ xuống Could** (chỉ giữ Số dư ròng theo cặp bạn bè nếu còn thời gian) | Hiển thị *"A đang nợ bạn 120k"* (1 câu SQL `GROUP BY` đơn giản) hữu ích cho UX; nhưng **cắt thuật toán min-cash-flow khỏi mục tiêu tối ưu** (xem phân tích T7 ở mục C). |
| **B6** (Tự ghi sổ cá nhân) | Could | **Cắt (Won't)** | Dính bẫy nghiệp vụ kế toán (chủ bill đã ghi chi 500k, khi bạn trả 250k mà tự tạo khoản Thu 250k sẽ làm sai thống kê chi tiêu và ngân sách tháng!). Không đáng rủi ro. |
| **C1, C2** | Must | **Must** | Trọng tâm để tạo bài toán **Năng lượng & Mạng (Push vs Polling)**. Lưu ý: **gắn C1–C2 cho lời mời kết bạn trước**, không đợi xong ShareBill mới làm Push! |
| **C3** (In-app inbox) | Should | **Nâng lên Must (bản tối giản)** | Rất rẻ (1 bảng `Notifications`), vừa giúp kiểm chứng/demo khi ColorOS trễ push vừa là nguồn dữ liệu tuyệt vời cho delta sync. |
| **C4** (Nhắc nợ định kỳ) | Could | **Cắt (Won't)** | Không tạo bài toán tối ưu di động mới. |
| **D1** (Bộ đánh giá ≥30 ảnh) | Must | **Must (chỉnh metric)** | Đổi yêu cầu chấm `items` từ so khớp từng chữ sang `item_count_accuracy` và `items_sum_match` (kèm `exact_amount`, `silent_wrong = 0`, `category_accuracy`) để gán nhãn khả thi. |
| **D2** (Lọc ảnh không phải hóa đơn) | Should | **ĐỔI THIẾT KẾ** | **Không được chặn cứng ảnh không phải hóa đơn**, vì sẽ phá tính năng gợi ý danh mục/ghi chú cho ảnh đồ ăn & chuyển khoản (`20-AI-ASSIST-FEATURES.md:9-45`, `receipt_v3.txt:26-28`). Thay bằng: (1) Sửa pipeline ảnh + **ngừng chạy ML Kit song song** khi AI server bật (`KHAO-SAT-TOI-UU-AI.md` A1/A2/A4), và (2) Nếu cần chế độ tiết kiệm dữ liệu, dùng ML Kit làm nhánh **on-device fast-path** tùy chọn cho ảnh đồ ăn không cần OCR số tiền. |
| **D3** (Hàng đợi OCR offline) | Should | **Hạ xuống Could** | Là tính năng resilience, không phải tối ưu hiệu năng; chỉ làm nếu còn thời gian sau khi xong Outbox ShareBill. |
| **D4** (Nối `items` vào B3) | Should | **Nâng lên Must** | Đi cặp với B3 (parse `items` + `discounts`/`surcharges` + lưu bảng `transaction_receipt_items` trong Room). |
| **D5** (Cache server + SSE) | Could | **Tách đôi**: Cache SHA-256 → **Must**; SSE/polling job → **Cắt** | Cache kết quả theo SHA-256 (cả Room trên app lẫn memory/TTL ở AI service) + **rút gọn JSON schema VLM (S1)** + **Quick Entry rule-first (S2)** tạo mức giảm độ trễ cực lớn mà công sức nhỏ. SSE quá cồng kềnh và không cần thiết. |

---

## (C) Góp ý bài toán tối ưu (T1–T10) & Đề xuất bộ bài toán mới

### C.1. Đánh giá phản biện T1–T10 trong bản nháp

Tiêu chí đánh giá bám sát môn học và `GOP-Y-GIANG-VIEN.md`: *(1) Đúng trọng tâm tối ưu di động? (2) Có CŨ/MỚI thật qua `PerfFlags` trên 1 APK? (3) Có chiều sâu cơ chế, không trùng thứ đã làm ở V2 hay thư viện cấu hình sẵn? (4) Đo lặp sạch trên thiết bị thật?*

| # | Đánh giá | Điểm yếu / Vấn đề phản biện | Quyết định |
|---|---|---|---|
| **T1** (Keyset SQL Server) | **Yếu — Lệch môn & Trùng V2** | (1) Là tối ưu Backend, không phải di động; (2) Lặp lại đúng kỹ thuật keyset pagination mà báo cáo V2 đã làm rất sâu ở SQLite/Room (`H1`, `Paging 3`, Hình 4.2); (3) 100k bạn bè cho 1 người là kịch bản nhân tạo (nên áp cho `ShareBills`/`Notifications` nếu muốn đo quy mô). | **Gộp làm lớp server phụ trợ cho N3**, không để đứng đầu bảng như bài toán độc lập. |
| **T2** (Tìm username: `LIKE '%x%'` → prefix + debounce) | **Trung bình — Dễ bị chê trùng Nhóm 2** | Nhóm 2 vừa trình bày đúng *debounce 300ms + AbortController* (`GOP-Y-GIANG-VIEN.md:49`), và BillLocket V2 đã có debounce 250ms (`BAO-CAO-V2.md:106`). Ngoài ra `AspNetUsers.NormalizedUserName` **đã có sẵn unique index `UserNameIndex`** (`BillLocketDbContextModelSnapshot.cs:159-162`) nên baseline `LIKE '%x%'` hơi cố tình viết tệ. | **Nâng cấp thành N6**: tập trung vào **hủy in-flight HTTP + chống race condition out-of-order + client prefix-refinement cache** (gõ thêm ký tự lọc luôn trên RAM khi trang trước đã đủ nhỏ — vượt xa Nhóm 2!). |
| **T3** (Room SWR + ETag/304 + Delta sync) | **Rất mạnh** | Đánh thẳng vào mảng **Mạng** còn trống ở V2; CŨ/MỚI công bằng, đo lặp sạch (TTFD, KB tải về, JSON parse); nhiều cơ chế sâu để trả lời vấn đáp (weak ETag không hash body, tombstone `DeletedAt`, server cursor chống clock skew). | **Giữ làm bài toán đinh N3**, thiết kế đo lũy tiến 3 bước (Full → +SWR → +ETag 304 → +Delta). |
| **T4** (Outbox khi mất mạng) | **Yếu về góc độ hiệu năng** | Bản CŨ (*"thao tác thất bại"*) vs MỚI (*"thành công"*) là **tính năng chịu lỗi**, không phải tối ưu hiệu năng — vi phạm cảnh báo tách sửa lỗi/chức năng khỏi tối ưu (`GOP-Y-GIANG-VIEN.md:306`). Bật `PerfFlags` CŨ mà làm app hỏng thì không thuyết phục. | **Chuyển trục đo thành N4 (Optimistic UI + Outbox + Idempotency)**: đo **độ trễ cảm nhận nút Tạo Bill/Xác nhận trả** trên 3G (CŨ: chặn UI chờ HTTP + server gửi push đồng bộ 800–2500 ms → MỚI: ghi Room phản hồi < 50 ms + WorkManager đồng bộ nền). Cả 2 chế độ đều chạy đúng khi có mạng! |
| **T5** (Polling 30s → FCM Push) | **Rất mạnh** | Đánh thẳng vào mảng **Năng lượng** còn trống ở V2; CŨ/MỚI rõ rệt; có chiều sâu vật lý di động (**Radio Tail Energy**, RRC state, wakeups). Cần thiết kế phép đo `dumpsys batterystats` + `netstats` chuẩn xác thay vì nhìn % pin. | **Giữ làm bài toán đinh N5**. |
| **T6** (Server Outbox gửi FCM lô) | **Lệch sang Backend** | Bản thân `BackgroundService` là tối ưu server; chỉ có ý nghĩa với môn di động khi đo bằng **độ trễ API cảm nhận trên app Android** lúc tạo bill cho nhóm nhiều người (2 / 5 / 10 / 20 người). | **Gộp vào N4 & N5** như tầng server hỗ trợ giảm tail latency và giải quyết bài toán Dual-Write. |
| **T7** (Min-cash-flow greedy) | **Rất yếu — Nên cắt!** | (1) Không phải tối ưu hiệu năng di động (với 5–20 người chạy < 0,05 ms, không có số đo CPU/RAM/pin có nghĩa); (2) Giảm số giao dịch chuyển khoản là UX/nghiệp vụ; (3) **Bẫy lý thuyết**: bài toán tối thiểu hóa số giao dịch là **NP-complete** (quy về Subset Sum), greedy chỉ cho cận trên $\le n - 1$ chứ **không tối ưu toàn cục** — rất dễ bị hội đồng hỏi vặn. | **Loại khỏi danh sách bài toán tối ưu.** |
| **T8** (OCR: lọc trước + 1600px/q80 + cache) | **Chưa khai thác hết lỗi thật trong code** | Nháp gộp chung và đề xuất lọc ảnh gây vỡ tính năng, trong khi code thật đang có sẵn 4 lỗi hiệu năng cực ngon trong `KHAO-SAT-TOI-UU-AI.md` (`inSampleSize = 1`, 2048 vs 1600, ML Kit chạy trùng, VLM output tokens, Quick Entry luôn gọi 4B). | **Tách & nâng cấp thành 2 bài toán đinh N1 và N2**. |
| **T9** (OCR khi mất mạng) | **Yếu về góc độ hiệu năng** | Cùng vấn đề với T4: CŨ = báo lỗi, MỚI = xếp hàng gửi sau → là tính năng offline resilience, không phải tối ưu có CŨ/MỚI đo hiệu năng. | **Loại khỏi danh sách tối ưu độc lập** (nếu làm D3 thì chỉ mô tả ngắn như tiện ích phụ dùng chung hạ tầng WorkManager của N4). |
| **T10** (ASP.NET RateLimiter) | **Rất yếu — Lệch môn** | 100% bảo mật/bảo vệ backend bằng middleware có sẵn của .NET, không có `PerfFlags` trên app, không cải thiện hiệu năng thiết bị di động — đúng lỗi *"công cụ làm sẵn rồi, đóng góp gì?"* (`GOP-Y-GIANG-VIEN.md:214`). | **Loại khỏi báo cáo tối ưu** (vẫn nên cài 15 dòng `AddRateLimiter` trong Backend như chuẩn sản xuất). |

---

### C.2. Đề xuất bộ 6 bài toán tối ưu ĐINH (N1–N6) thay cho T1–T10

Mỗi bài đều có **lỗi/baseline thật**, **công tắc `PerfFlags` CŨ/MỚI trên 1 APK**, **cơ chế sâu 4–5 tầng**, và **kịch bản đo lặp trên thiết bị thật**:

| Mã | Bài toán & Mảng | CŨ (Baseline) | MỚI (Tối ưu) | Chỉ số & Công cụ đo |
|---|---|---|---|---|
| **N1** | **Pipeline ảnh AI trên thiết bị** *(Bộ nhớ + Mạng + CPU)* | Đang chạy thật trong code: `RemoteReceiptAssistant.kt:106,132` (`2048px q90`, bug `inSampleSize=1` → ~60 MB heap, mở file 3 lần) + `TransactionEditorViewModel.kt:263-266` chạy **song song cả ML Kit và AI Server** | `ImageDecoder.setTargetSize(1600)` (API 28+, fallback `inSampleSize` chuẩn cho API 26–27) + đánh giá JPEG q80 vs WebP q80 + **tắt ML Kit khi AI Server đang bật** (chỉ dùng ML Kit làm fallback offline) | Peak Native Heap (`dumpsys meminfo`), thời gian `prepareUpload` (ms), payload upload (KB), upload time trên mạng 3G/4G giả lập, CPU time (Perfetto), **độ chính xác trên bộ ≥30 ảnh (`eval_receipts.py`)** |
| **N2** | **Độ trễ End-to-End AI: Token VLM, Cache 2 tầng & Hybrid Rule-First** *(Mạng + AI Latency)* | Cache RAM mất khi đóng app; VLM sinh JSON schema khóa dài (`MAX_TOKENS=4000`); server nén lại ảnh đã chuẩn (`imaging.py:40-42`); Quick Entry luôn gọi `qwen35-4b` (0,5–1,3 s) | (1) Đo phân rã 7 chặng; (2) Rút gọn khóa JSON đầu ra VLM + skip re-encode ở server nếu đã ≤1600 px không EXIF; (3) Cache 2 tầng SHA-256 (Room + server TTL); (4) **Hybrid Quick Entry**: mở rộng `QuickEntryRules.kt` + khớp từ khóa danh mục/tài khoản chuẩn hóa không dấu (`SearchText.kt`) → câu đơn giản xử lý cục bộ **0 ms mạng** | Bảng 7 chặng (p50/p95), `completion_tokens` & `latency_ms` trên ≥30 ảnh; tỷ lệ bypass model, p50/p95 latency & độ chính xác danh mục trên 100 câu Quick Entry |
| **N3** | **Tải màn Bạn bè / ShareBill Offline-First** *(Mạng + Dữ liệu)* | Mở màn gọi full `GET`, xóa-tải lại toàn bộ, hiện spinner; SQL Server dùng `OFFSET` | Đo lũy tiến 3 lớp: **(1) Room Cache + SWR** → **(2) Conditional GET `ETag`/`If-None-Match` → `304`** → **(3) Delta Sync (`updatedSince` + tombstone `DeletedAt`) + Keyset SQL Server** | TTFD màn hình (ms), tổng KB tải về qua 10 lượt mở (không đổi & có 1 thay đổi), số lần parse JSON, thời gian SQL Server (`SET STATISTICS IO, TIME ON`) |
| **N4** | **Tạo Bill & Xác nhận trả: Optimistic Outbox + Idempotency + Async Push** *(Mạng + UX Latency)* | Bấm nút khóa UI chờ HTTP round-trip; server gọi FCM đồng bộ cho $k$ người trong cùng request; retry khi timeout dễ tạo bill trùng | Client ghi Room ngay (UI phản hồi tức thì), xếp `sync_outbox` + WorkManager kèm `Idempotency-Key`; Server ghi `ShareBill` + `NotificationOutbox` trong **1 SQL transaction** rồi trả `201` ngay, `BackgroundService` đẩy FCM lô | Độ trễ tương tác UI (ms) trên Wi-Fi & 3G giả lập (RTT 200 ms, 5% loss) với nhóm 2 / 5 / 10 người; số bản ghi trùng (= 0 qua 20 lượt giả lập timeout); tỷ lệ đồng bộ thành công khi mất mạng rồi có mạng |
| **N5** | **Thông báo đẩy FCM Data Message vs Polling** *(Năng lượng + Mạng)* | Polling định kỳ mỗi 30 giây | FCM data message + `collapse_key` + gom nhóm thông báo (`InboxStyle`/`setGroup`) | Trong phiên 30–60 phút (5 sự kiện): số request/giờ, KB truyền nhận (`dumpsys netstats`), số lần wakeup & thời gian radio active (`dumpsys batterystats`), độ trễ nhận thông báo (p50/p95) |
| **N6** | **Tìm bạn theo Username: Cancel Request + Prefix Index + Client Refinement Cache** *(Mạng + Tương tác)* | Gửi 1 request `LIKE '%q%'` cho mỗi ký tự gõ, không hủy request cũ (xảy ra ghi đè kết quả sai thứ tự) | Prefix trên `NormalizedUserName` dùng `UserNameIndex` + `debounce(300ms)` + `flatMapLatest` hủy OkHttp Call đang bay + **client prefix cache** (nếu kết quả của `"ngu"` đã `< pageSize` thì gõ `"nguy"` lọc ngay trên RAM, không gọi server) | Gõ 10 ký tự (150 ms/ký tự) trên 3G giả lập: số HTTP request, KB tải, số lần out-of-order UI glitch (= 0), p50/p95 SQL Server ở 10k/100k user |

---

### C.3. Đề xuất thiết kế kỹ thuật cụ thể (API / Schema / Thuật toán / Cách đo)

#### 1. Schema SQL Server tối thiểu & chuẩn (tránh bẫy EF Core)
- **Bảng `Friendships`**:
  - `RequesterId`, `AddresseeId`, `UserLowId`, `UserHighId`: bắt buộc `nvarchar(450)` (khớp `AspNetUsers.Id`), FK tới `AspNetUsers` với `DeleteBehavior.NoAction`.
  - Unique Index: `(UserLowId, UserHighId)`.
  - Covering Indexes cho truy vấn danh sách/đếm: `(AddresseeId, Status, UpdatedAt DESC)` và `(UserLowId, Status, UpdatedAt DESC)`, `(UserHighId, Status, UpdatedAt DESC)`.
  - `RowVersion`: `.IsRowVersion()` (SQL Server `rowversion` 8 byte).
- **Bảng `ShareBills`** (migration nâng cấp bảng sẵn có):
  - Thu gọn `Title` → `nvarchar(200)`, `CurrencyCode` → `char(3)` (mặc định `'VND'`).
  - Bổ sung: `CreatedByUserId nvarchar(450)` (FK `NoAction`), `SplitMode tinyint` (`Equal=1, Custom=2, ByItem=3`), `SubtotalMinor bigint`, `DiscountMinor bigint`, `SurchargeMinor bigint`, `Status tinyint` (`Open=1, Settled=2, Cancelled=3`), `UpdatedAt datetimeoffset`, `DeletedAt datetimeoffset NULL` (tombstone cho delta sync), `RowVersion rowversion`.
- **Bảng `ShareBillParticipants`**: `(Id, ShareBillId, UserId, ShareAmountMinor, PaidStatus [Unpaid/ClaimedPaid/Confirmed], ClaimedPaidAt, ConfirmedAt, UpdatedAt, RowVersion)`, Unique `(ShareBillId, UserId)`, Index `(UserId, PaidStatus, UpdatedAt DESC)`.
- **Bảng `ShareBillItems` & `ShareBillItemShares`** (cho B3):
  - `ShareBillItems (Id, ShareBillId, Name nvarchar(120), Quantity decimal(10,3), UnitPriceMinor bigint?, LineTotalMinor bigint, SortOrder int)`.
  - `ShareBillItemShares (ShareBillItemId, UserId)` (PK ghép — biết những ai cùng ăn món đó).
- **Bảng `IdempotencyRecords`**: `(Id, UserId nvarchar(450), IdempotencyKey nvarchar(64), Endpoint nvarchar(100), StatusCode int, ResponseJson nvarchar(max), CreatedAt, ExpiresAt)`, Unique `(UserId, IdempotencyKey, Endpoint)` — tự dọn bản ghi > 24 giờ.
- **Bảng `DeviceTokens`**: `(Id, UserId nvarchar(450), Token nvarchar(512), Platform tinyint, UpdatedAt, LastSeenAt, RevokedAt)`, Unique `(Token)`, Index `(UserId, RevokedAt)`.
- **Bảng `Notifications` & `NotificationOutbox`**:
  - Có thể gộp thành **1 bảng `NotificationOutbox`** dùng chung cho cả In-App Inbox (C3) lẫn hàng đợi gửi FCM (T6/N4) để giảm số bảng: `(Id, RecipientUserId, Type, EntityId, CollapseKey, Title, Body, PayloadJson, ReadAt, DeliveryStatus [Pending/Sent/DeadLetter], RetryCount, NextAttemptAt, CreatedAt, SentAt)`.

#### 2. Thiết kế ETag nhẹ & Delta Sync chống Clock Skew (cho N3)
- **ETag không hash toàn bộ payload**: Với màn Friends hoặc ShareBills của `userId`, truy vấn 1 lệnh nhẹ:
  ```sql
  SELECT COUNT(*) AS Cnt, MAX(UpdatedAt) AS MaxUpdated
  FROM ... -- gồm cả dòng có DeletedAt IS NOT NULL (tombstone)
  ```
  Tạo Weak ETag: `W/"v1-{Cnt}-{MaxUpdatedTicks}"`. Nếu khớp `If-None-Match` → trả ngay **`304 Not Modified`** (0 byte body, không serialize JSON, không đọc các bảng con!).
- **Delta Sync**: Endpoint `GET /api/v1/share-bills?updatedSince={cursor}&limit=20` trả về:
  ```json
  {
    "items": [...],
    "deletedIds": ["..."],
    "nextCursor": "...",
    "serverTimeUtc": "2026-12-10T10:00:00.1234567Z",
    "hasMore": false
  }
  ```
  Client **luôn lưu `serverTimeUtc` do server cấp** làm `updatedSince` cho lần gọi sau (tuyệt đối không dùng đồng hồ điện thoại để tránh lệch giờ làm mất dữ liệu!).

#### 3. Thuật toán chia theo món + phân bổ VAT/giảm giá bảo toàn tổng tuyệt đối (cho B3)
Dùng **Largest Remainder Method (Hamilton)** chạy đồng nhất trên cả Android (preview) và Backend (authoritative validation):
1. Với mỗi món $m$ có `lineTotal_m` được $k_m \ge 1$ người tick dùng chung, tính phần thô (dùng `BigDecimal`/`decimal`, không dùng `Double`):
   $$\text{raw}_i = \sum_{m \ni i} \frac{\text{lineTotal}_m}{k_m}, \qquad S = \sum_{i=1}^{n} \text{raw}_i$$
2. Tổng cần chia $T = \text{TotalAmountMinor}$ (đã tính trừ `discount` + cộng `surcharge`/VAT). Phần chính xác của người $i$:
   $$\text{exact}_i = T \cdot \frac{\text{raw}_i}{S}$$
3. Lấy phần nguyên $b_i = \lfloor \text{exact}_i \rfloor$, phần thập phân $f_i = \text{exact}_i - b_i$, phần dư $R = T - \sum_i b_i \in \{0, \dots, n-1\}$.
4. Sắp xếp danh sách người theo `(f_i giảm dần, userId tăng dần)` để tie-break tất định, cộng `+1` cho $R$ người đầu tiên.
- **Đảm bảo toán học:** $\sum_{i=1}^{n} \text{share}_i \equiv T$ tuyệt đối, chênh lệch làm tròn giữa hai người bất kỳ tối đa 1₫, và Android preview khớp 100% với Backend!

#### 4. Quy trình đo giả lập mạng & đo pin lặp được (chuẩn bị cho Chương 4)
- **Giả lập mạng 3G/4G cố định (cho N1, N3, N4, N6)**: Thêm một `NetworkThrottleInterceptor` trong source set `src/perf` (chỉ có trong build `benchmark`/`debug`, không vào `release`), cho phép cố định RTT = 200 ms, băng thông upload/download = 1,5 Mbps / 3 Mbps (hoặc dùng `adb` + proxy cục bộ như `toxiproxy` trên laptop). Điều này bảo đảm số đo lặp $n \ge 10$ có phương sai thấp, không bị nhiễu bởi sóng Wi-Fi/4G ngoài thực tế!
- **Đo pin / radio cho N5 (Polling vs FCM)**:
  1. Sạc đầy hoặc cố định pin > 80%, rút USB qua `adb tcpip` (để `batterystats` ghi nhận tiêu thụ thật khi không cắm sạc!).
  2. Chạy `adb shell dumpsys batterystats --reset` và `adb shell dumpsys netstats`.
  3. Giữ máy màn hình tắt 30 phút ở chế độ **CŨ (Polling 30s)**, kịch bản server tự động tạo 5 sự kiện vào phút 3, 9, 15, 21, 27 → xuất `dumpsys batterystats --checkin` (lấy `wifi/radio active ms`, `alarm/job wakeups`, `rx/tx bytes`, `estimated mAh`) và log độ trễ nhận từng sự kiện.
  4. Lặp y hệt 30 phút ở chế độ **MỚI (FCM Push)** (tối thiểu 2–3 phiên cho mỗi chế độ để báo cáo trung vị & min–max).

---

## (D) Rủi ro kỹ thuật & Phương án phòng ngừa

| # | Rủi ro | Bằng chứng / Nguyên nhân gốc | Phương án giảm thiểu |
|---|---|---|---|
| **R1** | **ColorOS (`OplusHansManager`) trên RMX3370 đóng băng FCM nền & WorkManager** | `BAO-CAO-V2.md:522` đã ghi nhận máy thật RMX3370 chạy ColorOS CN chặn tiến trình nền (tới mức không chạy được Macrobenchmark). Ngoài ra build type `before` có `applicationIdSuffix = ".before"` (`app/build.gradle.kts:55`). | (1) Kiểm tra sớm ở P0 xem RMX3370 có GMS nhận FCM ổn định không; tắt tối ưu pin / bật Auto-launch cho BillLocket khi đo; chuẩn bị sẵn 1 máy Android quốc tế dự phòng cho N5. (2) Đăng ký cả 2 `applicationId` trong `google-services.json`. (3) Có sẵn In-app Inbox (C3) làm lưới an toàn khi demo. |
| **R2** | **Refresh Token Rotation tự đá văng user khi có 2 request song song gặp 401** | `RefreshTokenService.cs:55-60,78-95` phát hiện reuse và **revoke toàn bộ token family**. Khi mở app gọi đồng thời `GET /friends` và `GET /share-bills` lúc Access Token hết hạn, 2 request cùng refresh bằng 1 token → request thứ 2 kích hoạt revoke family → logout đột ngột! | Cài OkHttp `Authenticator` bọc trong `Mutex`/`synchronized`: trước khi gọi `/refresh`, so sánh token của request lỗi với token mới nhất trong store — nếu đã khác (do request trước vừa refresh xong) thì chỉ việc gắn token mới và retry. |
| **R3** | **Kết nối mạng khi demo trên lớp (LAN, `vm-01`, HTTPS, SMTP)** | `vm-01` (`10.0.1.216`) ở mạng nội bộ; Backend `Program.cs:129` bật `UseHttpsRedirection()`; Android API 28+ chặn plain HTTP (`AiServiceHttpClient.kt:123`) và chặn self-signed cert; `AuthService.cs:69` gọi SMTP `localhost:1025` đồng bộ. | (1) Demo qua cáp USB + `adb reverse tcp:5087 tcp:5087` và `adb reverse tcp:8100 tcp:8100`, kèm `network_security_config.xml` (chỉ ở `debug`/`benchmark`) cho phép cleartext riêng `127.0.0.1`/`localhost`; tắt `UseHttpsRedirection` khi `IsDevelopment()`. (2) Thêm cờ `EmailVerification:AutoConfirmInDevelopment` cho Dev/Demo. (3) Thêm chế độ **Replay/Mock theo SHA-256 ảnh** trong AI service để phòng sự cố `vm-01` lúc demo (nhưng số đo báo cáo bắt buộc đo thật). |
| **R4** | **Bẫy EF Core / SQL Server: Filtered Index, `nvarchar(max)`, Multiple Cascade Paths** | `Friendship` chưa có `HasMaxLength(450)`; `ShareBill` có `nvarchar(max)` (`BillLocketDbContextModelSnapshot.cs:76-82`); `UserNameIndex` là filtered index (`WHERE NormalizedUserName IS NOT NULL`, `:159-162`); `appsettings.json:3` hardcode `Server=SUTHYY`. | (1) Khai báo rõ `HasMaxLength(450)` + `DeleteBehavior.NoAction` cho mọi bảng có ≥2 FK trỏ về `AspNetUsers`. (2) Truy vấn prefix search kèm `NormalizedUserName != null` để SQL Server chọn **Index Seek** trên `UserNameIndex` (kiểm chứng bằng `Execution Plan`). (3) Tách connection string & JWT key sang User Secrets / `appsettings.Local.json` (gitignored) + thêm file `README` hướng dẫn setup 5 phút. |
| **R5** | **Rò rỉ dữ liệu giữa 2 tài khoản khi đổi user + xung đột đồng bộ Room** | App vốn thiết kế cho 1 chủ thiết bị (`15-CURRENT-PRODUCT-SPEC-AND-ROADMAP.md:69-71`). Nếu User A đăng xuất, User B đăng nhập trên cùng máy sẽ thấy cache bạn bè/bill/outbox của User A. Ngoài ra lỗi `409 Conflict` nếu retry vô hạn sẽ kẹt hàng đợi WorkManager. | (1) Khi `logout` hoặc đăng nhập `userId` khác: **xóa toàn bộ bảng cache mạng (`friends`, `share_bills`, `notifications`, `sync_outbox`)** trong 1 transaction Room và hủy toàn bộ tag WorkManager sync; giữ sổ chi tiêu cá nhân offline tách biệt. (2) Outbox chỉ retry lỗi mạng/`5xx`, còn lỗi `409`/`4xx` chuyển sang `FAILED_CONFLICT` và pull bản mới nhất từ server. |
| **R6** | **Sai lệch làm tròn tiền tệ & `TOTAL_MISMATCH` từ OCR** | Chia đều hoặc chia theo món có VAT/giảm giá dễ hụt 1–2₫ nếu làm tròn từng phép chia bằng `Double`; `receipts.py:164-167` có thể trả `TOTAL_MISMATCH` khi tổng món ≠ tổng in. | Dùng `Long` (1 đơn vị = 1 VND) + `BigDecimal`/`decimal` + thuật toán **Largest Remainder** (mục C.3); khóa cứng `VND`; khi có `TOTAL_MISMATCH`, hiển thị dòng chênh lệch bắt người dùng xác nhận trước khi tạo bill. |
| **R7** | **Phình APK & lỗi R8 khi thêm OkHttp + Firebase + HiltWorker** | `BAO-CAO-V2.md:590` ghi APK sau R8 đang là 47 MiB; `proguard-rules.pro` mới có keep rule cho `ListenableWorker` constructor chuẩn, chưa có rule cho `HiltWorker` hay DTO JSON serializer nếu dùng Gson/Moshi/Kotlinx Serialization. | Ưu tiên `org.json` (đã dùng sẵn ở `AiServiceResponses.kt`) hoặc `kotlinx.serialization` (compile-time, thân thiện R8, không reflection); test bản build **`benchmark` (R8 ON)** ngay sau mỗi pha thay vì đợi tới P5; đo lại APK delta để ghi minh bạch trong báo cáo. |
| **R8** | **Rủi ro vấn đáp nhóm (chỉ 1 người nắm hết)** | `GOP-Y-GIANG-VIEN.md:22,145-150`: thầy Cường gọi đích danh từng thành viên và trừ điểm cả nhóm nếu 1 người không hiểu cơ chế kỹ thuật. | Phân công mỗi thành viên **sở hữu tối thiểu 1 bài tối ưu trong N1–N6** (code + chạy benchmark + hiểu cơ chế), và dành ít nhất 1 ngày ở cuối để luyện hỏi chéo 4–5 tầng. |

---

## (E) Đánh giá Lộ trình & Đề xuất điều chỉnh

### E.1. Đánh giá ước lượng 26 ngày của bản nháp
Ước lượng **26 ngày (P0–P5)** cho 1 người chính + Lã Quân phần AI là **không thực tế** với danh mục A+B+C+D + T1–T10:
- **P2 (6 ngày)** bị đánh giá thấp nặng nhất: vừa thiết kế/migration 5–6 bảng ShareBill trên SQL Server, vừa viết API CRUD + Idempotency + Outbox Room + `HiltWorkerFactory` + toàn bộ UI chia bill/xác nhận trả trên Compose cần tối thiểu **8–10 ngày** cho 1 người.
- **P1 (5 ngày)** cũng sát trần (**6–7 ngày**) vì app chưa có tầng networking (OkHttp + Mutex Refresh Authenticator + Room cache + ETag + Search cancel/cache).
- **P5 (4 ngày)** không đủ (**6–7 ngày**) vì đo pin `batterystats` tốn thời gian thực (mỗi phiên 30–60 phút × nhiều lần lặp), chạy `eval_receipts.py` trên ≥30 ảnh × 3–4 cấu hình tốn nhiều giờ, cộng viết lại 4 chương báo cáo, vẽ đồ thị và luyện vấn đáp.
- **Tổng thực tế cho phạm vi gốc của nháp:** ~33–38 ngày làm việc.

### E.2. Đề xuất lộ trình mới theo nguyên tắc "giảm rủi ro sớm" (2 kịch bản theo deadline)

Thay đổi thứ tự quan trọng nhất: **đẩy phần AI di động (N1–N2) lên làm trước** (vì 80% đã tích hợp sẵn, chốt ngay điểm ăn tiền đầu tiên!) và **tách FCM Push (N5) gắn vào Friends trước** để đo pin sớm trên ColorOS mà không bị chặn bởi ShareBill.

#### Kịch bản 1 — Hạn nộp gấp (≤ 3 tuần / ~16–18 ngày làm việc)
> **Mục tiêu:** Đảm bảo có đủ 4 bài tối ưu đinh phủ đủ 3 mảng mới (**N1, N2** AI/Bộ nhớ; **N3, N6** Mạng; **N5** Năng lượng), cắt tạm ShareBill sang bản tiếp theo nếu không kịp.

| Pha | Nội dung | Thời lượng |
|---|---|---|
| **P0** | Commit AI service; chốt OpenAPI; vá Backend (`GET /users/me`, `AutoConfirmEmail` dev, tắt `UseHttpsRedirection` dev, `AddProblemDetails`, migration `Friendship` chuẩn); cấu hình `adb reverse` + `network_security_config` | 2 ngày |
| **P1 (AI trước!)** | **N1 + N2**: sửa `RemoteReceiptAssistant` (`ImageDecoder` 1600px/WebP, tắt ML Kit chạy trùng), trả `discounts`/`surcharges`, parse `items`, rút gọn schema VLM + cache 2 tầng SHA-256 + Hybrid Quick Entry rule-first; Lã Quân thu thập & chạy `eval_receipts.py` ≥30 ảnh | 4 ngày |
| **P2 (Social + Network)** | **A1 + A2 + N3 + N6**: Hoàn thiện Backend Friends + Search prefix; App Auth (tái sử dụng `KeystoreSecretCipher` + OkHttp `Mutex` refresh) + màn Friends + Room SWR + ETag/304 + Delta sync + Search cancel/refinement cache | 5 ngày |
| **P3 (Push + Energy)** | **C1–C3 + N5**: FCM + `DeviceTokens` + `NotificationOutbox` + `BackgroundService` gắn cho luồng Bạn bè; đo Polling 30s vs FCM bằng `dumpsys batterystats` | 3 ngày |
| **P4 (Đo & Báo cáo)** | Đo lặp hoàn chỉnh N1, N2, N3, N5, N6 trên bản `benchmark` (R8 ON); cập nhật `BAO-CAO-V3`, slide, tập hỏi chéo | 4 ngày |

#### Kịch bản 2 — Hạn nộp đủ rộng (4–5 tuần / ~28–30 ngày làm việc — Đủ cả ShareBill B1–B4 + N1–N6)
- Giữ nguyên **P0 (2 ngày) → P1 AI N1–N2 (4 ngày) → P2 Social N3/N6 (5 ngày) → P3 Push N5 (3–4 ngày)**.
- Thêm **P4 (ShareBill + B3 + N4 — 8 ngày)**: Backend ShareBill (không upload ảnh gốc, khóa VND, chia đều/tùy chỉnh/theo món Largest Remainder, `IdempotencyRecords`, nối `NotificationOutbox`) + App UI ShareBill + Room `sync_outbox` + WorkManager `HiltWorkerFactory` + đo N4.
- **P5 (Đo tổng hợp N1–N6 + Báo cáo V3 + Luyện vấn đáp — 6 ngày)**.

---

## (F) Góp ý cách đưa vào Báo cáo (`BAO-CAO-V2.md` → V3)

1. **Dùng Bảng 1.1 & Hình 1.1 làm "xương sống kể chuyện" 2 giai đoạn**:
   - Ở `BAO-CAO-V2.md:72-85`, hai mảng **Mạng** và **Năng lượng** đang ghi *"Ngoài phạm vi"*. Hãy cập nhật Hình 1.1 và Bảng 1.1 theo mô hình **2 giai đoạn**: Giai đoạn 1 (Offline-first: Dữ liệu cục bộ, Luồng phản ứng, Khởi động, Chụp ảnh — H1–H14) → Giai đoạn 2 (Mở rộng kết nối & AI: **Mạng**, **Năng lượng**, **Pipeline ảnh/AI di động** — H15–H20). Cách kể này biến phần mở rộng thành bước tiến tự nhiên, giải quyết trực diện nhận xét *"thiếu chiều rộng/chiều sâu"*.
2. **Giữ báo cáo gọn, tránh phình 70–80 trang**:
   - Đừng đưa cả 10 mục T1–T10 và 5 tiểu mục lý thuyết 2.9–2.13 như nháp. Chỉ đưa **6 bài toán N1–N6** và **3 mục lý thuyết mới ở Chương 2**:
     - **2.9 Đồng bộ Offline-First và tối ưu mạng di động**: SWR, HTTP Conditional GET (ETag/304), Delta Sync + Tombstone, Outbox + Idempotency, Request Cancellation.
     - **2.10 Năng lượng trên mạng di động (Radio Tail Energy, Polling và Push/FCM)**: đi sâu vào máy trạng thái RRC/Wi-Fi tail energy giải thích *vì sao* polling 30s gói tin nhỏ vẫn đốt pin mạnh — cực hợp gu đào sâu cơ chế của thầy Cường.
     - **2.11 Pipeline ảnh và đánh đổi suy luận VLM / Hybrid On-Device AI**: kích thước ảnh → bộ nhớ Bitmap/băng thông, số output token quyết định độ trễ LLM, chiến lược rule-first on-device giảm chi phí gọi model.
   - *(Bỏ 2.11 Keyset SQL Server vì 2.2 đã chứng minh lý thuyết Keyset B-tree rồi; bỏ 2.12 Tối giản nợ.)*
3. **Giữ chuẩn học thuật đã làm rất tốt ở V2**:
   - **Chương 1**: Bổ sung Bảng điểm nghẽn mới (**H15–H20**) gắn file/dòng thật (`RemoteReceiptAssistant.kt:106,132`, `TransactionEditorViewModel.kt:263-266`, v.v.) và cập nhật Bảng 1.4 ngưỡng KPI (độ chính xác OCR, 0 silent wrong, 0 duplicate write, TTFD màn mạng từ cache).
   - **Chương 3 (mục 3.6)**: Mỗi kỹ thuật N1–N6 giữ đúng cấu trúc 3 bước *Lỗi thật / Bẫy cách làm mặc định → Cơ chế triển khai & công tắc `PerfFlags` → Đánh đổi & Kiểm thử tương đương* (tách rõ phần sửa lỗi/tính năng khỏi tối ưu).
   - **Chương 4 (mục 4.8–4.10)**: Chia gọn theo 3 cụm (**4.8 AI & OCR [N1–N2]**, **4.9 Mạng & Đồng bộ [N3–N4, N6]**, **4.10 Năng lượng Push vs Polling [N5]**); mọi bảng số liệu có $n$, trung vị, min–max/p95, điều kiện mạng giả lập cố định, biểu đồ, và giữ lại slide/mục **"Đo rồi quyết định"** (kể cả kết quả âm như WebP vs JPEG hoặc chênh lệch APK khi thêm OkHttp + Firebase SDK so với mốc 47 MiB của V2).
   - **Quy chuẩn trình bày khi bảo vệ**: Slide vẫn giữ tổng thời lượng **≤ 15 phút trình bày + ≤ 5 phút demo**, chọn tối đa 2–3 cảnh demo CŨ/MỚI ấn tượng nhất (VD: 1 cảnh Offline 50k lưu/tìm + 1 cảnh AI N1/N2 + 1 cảnh Mạng/Outbox N3/N4 hoặc Push N5).

---

## (G) Top 5 thay đổi đề nghị LEAD áp dụng ngay

1. **Cắt T7, T10; gộp T1/T6/T9; thay toàn bộ bảng T1–T10 bằng 6 bài toán ĐINH đậm chất di động (N1–N6)**: Kế thừa trực tiếp các lỗi hiệu năng thật đã chứng minh ở `KHAO-SAT-TOI-UU-AI.md` (`RemoteReceiptAssistant.kt:106,132`, `TransactionEditorViewModel.kt:263-266`, S1, S2) và chuyển T4 sang đo **Optimistic UI latency + Idempotency** để có CŨ/MỚI hiệu năng công bằng.
2. **Sửa thiết kế D2 và vá ngay 2 lỗ hổng dữ liệu chặn B3 (chia theo món)**: Không chặn ảnh không phải hóa đơn (tránh phá tính năng gợi ý ảnh đồ ăn/chuyển khoản ở `20-AI-ASSIST-FEATURES.md`); bổ sung trả `discounts` & `surcharges` trong `billlocket-ai-service/app/receipts.py:203-216`, đồng thời parse và lưu `items` vào Room ở `AiServiceResponses.kt` / `Entities.kt`.
3. **Cắt phạm vi phụ (A3 Block, B6 tự ghi sổ, C4 nhắc định kỳ, SSE ở D5, upload ảnh gốc ở B1) và đảo thứ tự lộ trình**: Đẩy **N1–N2 (AI di động + eval ≥30 ảnh)** lên làm ở Pha 1 (đã có 80% code, chốt thắng lợi sớm) và gắn **FCM Push (N5)** lên luồng Bạn bè trước để kiểm chứng sớm rủi ro ColorOS `OplusHansManager` trên RMX3370 thay vì chờ xong ShareBill.
4. **Vá ngay các bẫy tích hợp Backend ↔ Android ở P0**: Bổ sung `GET /api/v1/users/me`, thêm cờ `AutoConfirmEmail` dev/demo, tắt `UseHttpsRedirection` khi Dev + chốt chạy demo qua `adb reverse`, xử lý race condition `DbUpdateException`/`RowVersion` trong `SendFriendRequestHandler`, cấu hình `HasMaxLength(450)` + `DeleteBehavior.NoAction` cho `Friendship`, và bắt buộc cài **`Mutex` cho luồng refresh token trên Android** để không bị `RefreshTokenService` revoke cả token family khi có request song song gặp 401.
5. **Tái sử dụng tài sản sẵn có của Android và thu gọn cấu trúc Báo cáo V3**: Tái sử dụng `KeystoreSecretCipher` (`AiServiceSettingsStore.kt:83-117`) thay vì *"EncryptedDataStore"*, thêm OkHttp + `HiltWorkerFactory` (kèm kiểm tra R8 & kích thước APK sớm), và gom lý thuyết Chương 2 xuống 3 mục đinh (Offline-First Sync, Radio Tail Energy/Push vs Polling, Hybrid VLM/On-Device AI) bám thẳng vào Hình 1.1/Bảng 1.1 của `BAO-CAO-V2.md`.
