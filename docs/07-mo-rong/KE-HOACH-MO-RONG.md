# KẾ HOẠCH MỞ RỘNG BILLLOCKET: KẾT NỐI, CHIA HÓA ĐƠN, THÔNG BÁO ĐẨY VÀ OCR

> **Phiên bản:** v1 (chốt sau cuộc họp kế hoạch) · **Ngày:** 2026-12-05
> **LEAD:** Claude · **Thành viên review:** Neon (Gemini 4 Neon XHigh)
> **Tài liệu họp:** bản nháp `KE-HOACH-MO-RONG-DRAFT.md`, review `NEON-REVIEW.md` (cùng thư mục)
> **Phạm vi repo:** `D:\ForIntern\BillLocket` (app Android), `D:\ForIntern\BillLocket.Backend` (.NET), `D:\billlocket-ai-service` (FastAPI, Lã Quân)

---

## 0. Tóm tắt điều hành

**Vấn đề.** Báo cáo V2 chỉ tối ưu app khi chạy offline. Bảng 1.1 của báo cáo đang ghi hai mảng **Mạng** và **Năng lượng** là "Ngoài phạm vi". Vì vậy đề tài bị chê là mỏng, một phần vì bài toán quản lý chi tiêu đã cũ.

**Hướng giải quyết.** Đưa BillLocket từ một app *chỉ chạy offline* thành app *offline-first, có kết nối và AI*. Hoàn thiện 4 cụm chức năng còn dở: **kết bạn**, **chia hóa đơn (ShareBill)**, **thông báo đẩy**, **OCR hóa đơn**. Mỗi cụm phải tạo ra bài toán tối ưu **cho thiết bị di động**, đo được, có công tắc `PerfFlags` CŨ/MỚI.

**Kết quả cuộc họp.**
1. Bỏ danh sách 10 bài toán T1–T10 của bản nháp, thay bằng **6 bài toán chính N1–N6**. Cả 6 bài đều tối ưu phía di động, có baseline thật và có công tắc CŨ/MỚI trên cùng một APK.
2. Lý do bỏ: T7 (tối giản nợ) và T10 (rate limiting) không phải tối ưu di động. T1 và T6 chỉ còn là lớp hỗ trợ phía server. T4 đổi cách đo sang **độ trễ cảm nhận** để có CŨ/MỚI công bằng. T9 hạ thành tiện ích phụ.
3. OCR đã nối từ app đến server rồi. Giá trị mới nằm ở chỗ **sửa và tối ưu pipeline ảnh/AI** (đang có bug thật) và **nối danh sách món sang ShareBill**.
4. Lộ trình có **2 kịch bản theo hạn nộp**. Cả hai đều giữ ShareBill bản tối thiểu để có câu chuyện demo liền mạch:
   > Chụp hóa đơn → AI đọc từng món → chia bill cho bạn → bạn nhận push → bạn báo đã trả → chủ bill xác nhận.

---

## 1. Hiện trạng (đã kiểm chứng trên mã nguồn)

### 1.1 BillLocket.Backend (.NET 10, EF Core + SQL Server, 4 project Clean Architecture)

| Mảng | Trạng thái | Bằng chứng / ghi chú |
|---|---|---|
| Xác thực | **Xong**: đăng ký, xác thực email (SMTP), JWT, refresh token xoay vòng + thu hồi cả family khi phát hiện dùng lại, đăng xuất, khóa 5 lần sai/15 phút | `AuthService.cs`, `RefreshTokenService.cs`, Postman collection |
| Username | **Xong**: username công khai, đổi có thời gian chờ | `PATCH /api/v1/users/me/username` |
| Kết bạn | **Dở**: có domain `Friendship` (cặp low/high, Pending/Accepted/Rejected, mở lại sau 7 ngày, RowVersion) và `SendFriendRequestHandler`. **Thiếu**: repository EF, DbSet, cấu hình, migration, DI, controller, các use case accept/reject/cancel/unfriend/list | `Application/Friendships/` **chưa commit** |
| ShareBill | **Gần như trống**: entity 5 trường, đã có trong migration nhưng `Title` và `CurrencyCode` là `nvarchar(max)` | `BillLocketDbContextModelSnapshot.cs:67-90` |
| Push | **Chưa có** | |
| Hạ tầng | Chưa có ProblemDetails/xử lý exception chung, chưa phân trang, chưa health check. Result pattern chưa thống nhất (Phase 2 và Phase 3 dùng kiểu khác nhau) | `USERNAME_TECHNICAL_AUDIT.md` |

**Các bẫy phát hiện thêm (Neon), phải vá ở P0:**
- `GET /auth/me` chỉ trả `userId` và `email`, không có `userName`/`displayName`. Cần thêm `GET /api/v1/users/me`.
- Đăng ký gọi SMTP đồng bộ, không có `try/catch`. Nếu không có Mailpit, request trả **500 sau khi user đã được tạo**. User đó kẹt ở trạng thái chưa xác thực. Link xác thực trỏ `localhost:5087`, điện thoại không mở được.
- `UseHttpsRedirection()` trả 307 khi app gọi HTTP qua LAN hoặc `adb reverse`.
- Connection string hardcode `Server=SUTHYY`. JWT key nằm trong User Secrets, chưa có hướng dẫn setup.
- `SendFriendRequestHandler` chưa đăng ký DI và chưa bắt `DbUpdateException`/`DbUpdateConcurrencyException`. Hai người gửi lời mời cùng lúc sẽ vi phạm unique index và trả 500.
- Các cột UserId kiểu `string` phải đặt `HasMaxLength(450)`, vì SQL Server không cho tạo index trên `nvarchar(max)`. FK về `AspNetUsers` phải dùng `NoAction`, vì SQL Server không cho nhiều đường cascade.
- **Refresh token xoay vòng có thể tự đăng xuất người dùng**. Khi hai request song song cùng gặp 401, cả hai refresh bằng cùng một token. Request thứ hai bị coi là dùng lại token, cả family bị thu hồi (`RefreshTokenService.cs:55-57`). Cách chặn: app phải có Authenticator dùng Mutex.

### 1.2 billlocket-ai-service (FastAPI, Lã Quân)

| Mảng | Trạng thái |
|---|---|
| Endpoint | `POST /v1/receipts/extract` (vision `qwen38-27b`), `POST /v1/entries/parse` (`qwen35-4b`), `POST /v1/recaps/narrate`, `/healthz`, `/metrics` |
| Điểm mạnh | Model chỉ chép từng dòng, code tự tính tổng và đối chiếu. Token được kiểm tra trước khi đọc body. Xóa EXIF, không lưu ảnh, log không chứa dữ liệu người dùng. Có limiter cho từng model |
| Hạn chế | Repo **chưa có commit nào**. Bộ đánh giá chỉ 10 ảnh, thư mục `eval-data/` không có trong repo. Số đo độ trễ 16–29 s là của **model cũ** (`qwen35-27b`), trên `qwen38-27b` một hóa đơn 3 món mất khoảng 7,2 s, **phải đo lại** |
| Lỗ hổng dữ liệu | Response **bỏ mất `discounts`/`surcharges`**, dù code dùng chúng để đối chiếu tổng (`receipts.py:187-216`). Điều này chặn chức năng chia theo món có VAT/phí |
| Điểm nghẽn server | Luôn decode và nén lại JPEG q90, kể cả ảnh đã ≤1600 px (`imaging.py:40-42`). `MAX_TOKENS=4000` với khóa JSON dài. Quick Entry luôn gọi model 4B, kể cả khi quy tắc đã tách xong số tiền và ngày |
| Phụ thuộc | GPU `vm-01` (10.0.1.216) nằm trong mạng nội bộ, là rủi ro khi demo |

### 1.3 App Android

- **Đã có:** `RemoteReceiptAssistant` (OCR qua server), `RemoteQuickEntryAssistant`, ML Kit Image Labeling, cài đặt URL/token, `KeystoreSecretCipher` (AES-GCM trên AndroidKeyStore, dùng lại được cho JWT), quyền `POST_NOTIFICATIONS` và NotificationChannel, WorkManager (khởi tạo thủ công).
- **Bug hiệu năng thật trong luồng AI** (đã nêu trong `docs/03-khao-sat/KHAO-SAT-TOI-UU-AI.md`):
  - Lỗi tính `inSampleSize` ở `RemoteReceiptAssistant.kt:106`. Ảnh 4000×3000 cho `sample = 1`, nên app decode cả ảnh (~48 MB) rồi `createBitmap` thêm ~12,6 MB, **đỉnh khoảng 60 MB native heap**. File ảnh còn bị mở 3 lần.
  - App nén ảnh `MAX_EDGE = 2048`, nhưng server cắt về 1600. App gửi dư khoảng 39% pixel và server phải nén lại lần nữa.
  - **ML Kit và AI server chạy song song trên cùng một ảnh** (`TransactionEditorViewModel.kt:263-266`). Kết quả của server lại ghi đè kết quả ML Kit.
- **Lỗ hổng dữ liệu:** parser bỏ qua `items`, `date`, `scene`. Room không lưu danh sách món.
- **Chưa có:** đăng nhập, gọi Backend, đồng bộ, FCM, thư viện HTTP hiện đại, `HiltWorkerFactory`.
- **Lưu ý build:** build type `before` có hậu tố `.before`, nên `google-services.json` phải khai báo cả hai applicationId. Tiền tệ là `Long` với 1 đơn vị = 1 VND.

---

## 2. Danh mục chức năng (đã chốt)

Nguyên tắc chọn: **môn học chấm chiều sâu tối ưu, không chấm số lượng chức năng.** Một chức năng được giữ khi nó tạo ra bài toán N1–N6, hoặc là mắt xích cần thiết cho câu chuyện demo.

### Nhóm A — Tài khoản và bạn bè

| Mã | Chức năng | Mức | Tiêu chí nghiệm thu |
|---|---|---|---|
| A0 | Vá nền Backend (P0): `GET /users/me`, `AutoConfirmEmail` cho Dev/Demo, tắt HTTPS redirect khi Dev, `AddProblemDetails` và exception handler, tách config máy cá nhân ra `appsettings.Local.json` (gitignored) và README setup | **Must** | Thành viên khác setup được trong ≤10 phút. Đăng ký không cần SMTP vẫn đăng nhập được ở Dev |
| A1 | Kết bạn đầy đủ: tìm theo tiền tố username, gửi/chấp nhận/từ chối/hủy lời mời, xóa bạn, danh sách bạn, lời mời đến và đi | **Must** | Postman và test tích hợp cho từng trạng thái. Hai người gửi lời mời cho nhau cùng lúc thì trả 409, không trả 500 |
| A2 | App: đăng ký/đăng nhập/đăng xuất, lưu token bằng `KeystoreSecretCipher`, **OkHttp Authenticator có Mutex**, màn Bạn bè (3 tab), màn Tìm bạn | **Must** | 20 request song song khi access token hết hạn: chỉ 1 lần gọi `/refresh`, 0 lần bị đăng xuất |
| A3 | Chặn người dùng | **Bỏ** | Không tạo bài toán tối ưu mà làm phình mọi truy vấn |

### Nhóm B — ShareBill

| Mã | Chức năng | Mức | Tiêu chí nghiệm thu |
|---|---|---|---|
| B1 | Tạo bill chia sẻ từ một giao dịch có sẵn: tiêu đề, tổng tiền, chọn bạn. **Không upload ảnh gốc**: ảnh chỉ nằm trên máy người tạo, server chỉ giữ metadata và danh sách món | **Must** | Tạo bill 2/5/10 người thành công. Bạn được thêm vào thấy bill trên máy mình |
| B2 | Chia đều và chia tùy chỉnh. **Chỉ dùng VND**. Thuật toán Largest Remainder bảo đảm tổng các phần = tổng bill | **Must** | Test thuộc tính: 10.000 trường hợp ngẫu nhiên, Σ phần = tổng, chênh lệch tối đa 1 ₫ |
| B3 | **Chia theo món từ OCR**: mỗi người tick món mình dùng, giảm giá/VAT/phí phân bổ theo tỷ lệ | **Must ở KB2 / Should ở KB1** | Hóa đơn thật có VAT: preview trên Android khớp 100% với kết quả kiểm tra của Backend |
| B4 | Trạng thái thanh toán: `Unpaid → ClaimedPaid → Confirmed`. Bill tự `Settled` khi mọi người đã `Confirmed` | **Must** | Mỗi lần chuyển trạng thái phát một thông báo đúng người nhận |
| B5 | Số dư ròng theo từng người bạn ("A đang nợ bạn 120k"), tính bằng một truy vấn GROUP BY | **Could** | Không làm thuật toán tối giản nợ (bài toán NP-khó, greedy không cho tối ưu toàn cục) |
| B6 | Tự ghi khoản thu/chi vào sổ cá nhân | **Bỏ** | Dễ làm sai thống kê chi tiêu và ngân sách |

### Nhóm C — Thông báo

| Mã | Chức năng | Mức | Tiêu chí nghiệm thu |
|---|---|---|---|
| C1 | Đăng ký và hủy FCM token (nhiều thiết bị cho mỗi người, tự dọn token chết khi FCM trả `UNREGISTERED`) | **Must** | Đăng nhập/đăng xuất cập nhật token đúng |
| C2 | Gửi push cho: lời mời kết bạn, lời mời được chấp nhận, được thêm vào bill, có người báo đã trả, chủ bill xác nhận. **Làm cho luồng Bạn bè trước** | **Must** | Độ trễ nhận p50 < 5 s khi máy ở trạng thái bình thường |
| C3 | Hộp thông báo trong app (bản tối giản): dùng chung bảng `NotificationOutbox`, đánh dấu đã đọc | **Must** | Là lưới an toàn khi ColorOS làm push đến trễ, đồng thời là nguồn dữ liệu cho đồng bộ delta |
| C4 | Nhắc nợ định kỳ, giờ yên lặng | **Bỏ** | |

### Nhóm D — OCR và AI

| Mã | Chức năng | Mức | Tiêu chí nghiệm thu |
|---|---|---|---|
| D0 | Commit repo AI service, có sự đồng ý của Lã Quân | **Must** | Có lịch sử git |
| D1 | Bộ đánh giá ≥30 ảnh (che thông tin cá nhân). Chỉ số: `exact_amount`, `silent_wrong = 0`, `category_accuracy`, `item_count_accuracy`, `items_sum_match`, p50/p95 độ trễ, `completion_tokens` | **Must** | Script `eval_receipts.py` có thêm chỉ số cho món và xuất CSV |
| D2 | **Không chặn** ảnh không phải hóa đơn, vì sẽ phá gợi ý cho ảnh đồ ăn/chuyển khoản. Thay bằng: khi AI server bật thì không chạy ML Kit song song, ML Kit chỉ dùng khi offline hoặc server lỗi | **Must** (thuộc N1) | Mỗi ảnh chỉ đi qua một pipeline |
| D3 | Hàng đợi OCR khi mất mạng (WorkManager) | **Could** | Dùng chung hạ tầng với N4 |
| D4 | Response trả `discounts`/`surcharges`. App parse `items`, lưu bảng `transaction_receipt_items` (Room migration) | **Must** | Là điều kiện cần cho B3 |
| D5 | Cache kết quả theo SHA-256 ảnh (Room trên app và TTL trên server) | **Must** (thuộc N2) | Mở lại cùng ảnh thì 0 request |
| D6 | Chế độ **Replay/Mock** trong AI service, trả kết quả ghi sẵn theo SHA-256 | **Must** (phòng khi demo) | Chỉ dùng khi demo. Số đo trong báo cáo phải đo thật |

---

## 3. Sáu bài toán tối ưu chính N1–N6

Mỗi bài trong báo cáo đi theo cùng một cấu trúc:
1. **Lỗi thật hoặc bẫy của cách làm mặc định.**
2. **Cơ chế và công tắc `PerfFlags`.**
3. **Đánh đổi và kiểm thử tương đương.**

Phần sửa lỗi/chức năng phải tách bạch với phần tối ưu.

Quy ước đo chung cho N1, N3, N4, N6:
- Lặp **n ≥ 10** lần, báo cáo trung vị, min–max và p95.
- Dùng bản `benchmark` (R8 bật), máy thật.
- Mạng giả lập cố định bằng `NetworkThrottleInterceptor` trong source set perf/debug, không có trong release: RTT 200 ms, tải lên/xuống 1,5/3 Mbps, mất gói 5% khi cần.

### N1 — Pipeline ảnh AI trên thiết bị *(Bộ nhớ, CPU, Mạng)*
- **CŨ (code hiện tại):** decode bằng `inSampleSize` tính sai, nén 2048 px JPEG q90, mở file 3 lần, chạy ML Kit và AI server song song.
- **MỚI:**
  - Dùng `ImageDecoder.setTargetSize` để decode thẳng về 1600 px (API 28+). API 26–27 dùng `inSampleSize` tính đúng.
  - Mở file một lần.
  - Thử JPEG q80 so với WebP q80, chọn theo số đo.
  - Khi AI server bật thì không chạy ML Kit.
- **Đo:**
  - Peak native heap (`dumpsys meminfo`, Perfetto).
  - Thời gian `prepareUpload` (ms).
  - Kích thước upload (KB) và thời gian upload trên mạng giả lập 3G/4G.
  - CPU time.
  - **Độ chính xác trên bộ ≥30 ảnh ở từng cấu hình**, để chứng minh hạ độ phân giải không làm giảm độ chính xác.
- **Flag:** `aiImagePipelineOptimized`.

### N2 — Độ trễ AI từ đầu đến cuối *(Mạng, độ trễ suy luận)*
- **CŨ:**
  - Cache chỉ nằm trong RAM, mất khi đóng app.
  - Model sinh JSON với khóa dài, `MAX_TOKENS = 4000`.
  - Server nén lại ảnh đã chuẩn.
  - Quick Entry câu nào cũng gọi model 4B.
- **MỚI:**
  1. Đo tách 7 chặng: chuẩn bị ảnh, upload, xếp hàng ở limiter, tiền xử lý ở server, prefill, decode token, parse.
  2. Rút gọn khóa JSON đầu ra (vd. `line_total` thành `t`, map lại ở server). Bỏ bước nén lại nếu ảnh đã ≤1600 px và không có EXIF.
  3. Cache 2 tầng theo SHA-256: Room trên app, TTL trên server.
  4. **Quick Entry ưu tiên quy tắc**: mở rộng `QuickEntryRules.kt`, khớp từ khóa danh mục/tài khoản dạng không dấu (`SearchText.kt`). Câu đơn giản được xử lý ngay trên máy, không tốn request.
- **Đo:**
  - Bảng 7 chặng (p50/p95), `completion_tokens` trên ≥30 ảnh.
  - Bộ 100 câu Quick Entry: tỷ lệ bỏ qua model, p50/p95, độ chính xác danh mục.
- **Flag:** `aiLatencyOptimized` (có thể tách thành `aiPersistentCache` và `quickEntryRuleFirst`).
- **Phân công:** phần server do Lã Quân làm.

### N3 — Mở màn Bạn bè/ShareBill theo kiểu offline-first *(Mạng, Dữ liệu)*
- **CŨ:** mỗi lần mở màn gọi `GET` toàn bộ, xóa rồi nạp lại, hiện spinner. Server dùng OFFSET.
- **MỚI:** đo tăng dần qua 3 lớp. Flag dạng enum `syncMode = FULL | SWR | ETAG | DELTA`.
  1. **Room cache + stale-while-revalidate**: hiện ngay dữ liệu đã lưu, cập nhật ngầm.
  2. **GET có điều kiện**: dùng weak ETag `W/"v1-{count}-{maxUpdatedTicks}"`, tính bằng một truy vấn `COUNT/MAX` có tính cả các dòng tombstone. Nếu khớp thì trả **304**, không serialize, không đọc bảng con.
  3. **Đồng bộ delta**: `updatedSince` + tombstone `DeletedAt` + keyset phía SQL Server. App chỉ lưu `serverTimeUtc` do server trả, không dùng đồng hồ điện thoại.
- **Đo:**
  - TTFD của màn hình.
  - Tổng KB tải về qua 10 lần mở (trường hợp không đổi và trường hợp có 1 thay đổi).
  - Số lần parse JSON.
  - Thời gian SQL (`SET STATISTICS IO, TIME ON`) và execution plan ở 10k/100k bản ghi.

### N4 — Tạo bill và xác nhận trả: Optimistic UI + Outbox + Idempotency + gửi push bất đồng bộ *(Độ trễ cảm nhận)*
- **CŨ:** bấm nút thì khóa giao diện chờ HTTP. Server gửi FCM đồng bộ cho k người ngay trong request. Retry khi timeout có thể tạo bill trùng.
- **MỚI:**
  - **App:** ghi Room ngay, giao diện phản hồi lập tức. Thao tác vào bảng `sync_outbox`, WorkManager gửi lên kèm `Idempotency-Key` (UUID tạo trên máy).
  - **Server:** ghi `ShareBill` và `NotificationOutbox` trong **cùng một transaction**, trả 201 ngay. `BackgroundService` gửi FCM theo lô, có retry và backoff.
- **Đo:**
  - Độ trễ tương tác (ms) trên Wi-Fi và 3G giả lập với nhóm 2/5/10 người.
  - Số bill trùng (= 0) qua 20 lần giả lập timeout.
  - Tỷ lệ đồng bộ thành công sau khi mất mạng rồi có mạng lại.
- Cả CŨ và MỚI đều chạy đúng khi có mạng, nên phép so sánh công bằng.
- **Flag:** `optimisticOutbox`.

### N5 — Thông báo: FCM data message so với polling *(Năng lượng, Mạng)*
- **CŨ:** polling mỗi 30 s (WorkManager/Handler gọi `GET /notifications?updatedSince`).
- **MỚI:** FCM data message + `collapse_key` + gom nhóm thông báo (`setGroup`/`InboxStyle`). Khi nhận push, app mới gọi đồng bộ delta (N3).
- **Quy trình đo:**
  - Pin > 80%, ngắt USB, dùng `adb tcpip`.
  - Chạy `dumpsys batterystats --reset` và `netstats`.
  - Tắt màn hình 30 phút. Server tạo 5 sự kiện ở phút 3, 9, 15, 21, 27.
  - Lấy `batterystats --checkin`: thời gian radio/wifi active, số lần wakeup, rx/tx bytes, mAh ước tính. Kèm độ trễ nhận từng sự kiện.
  - Mỗi chế độ đo 2–3 phiên.
- **Lý thuyết:** máy trạng thái RRC và năng lượng đuôi radio (tail energy) giải thích vì sao polling gói nhỏ vẫn tốn pin.
- **Flag:** `pushInsteadOfPolling`.

### N6 — Tìm bạn theo username *(Mạng, Tương tác)*
- **CŨ:** mỗi ký tự gõ gửi một request `LIKE '%q%'`, không hủy request cũ, kết quả có thể về sai thứ tự và ghi đè nhau.
- **MỚI:**
  - Tìm theo tiền tố trên `NormalizedUserName`, dùng `UserNameIndex` có sẵn (thêm điều kiện `IS NOT NULL` để SQL Server chọn Index Seek).
  - `debounce(300 ms)`.
  - `flatMapLatest` để **hủy OkHttp Call đang chạy**.
  - **Cache tinh chỉnh tiền tố phía app:** nếu kết quả của "ngu" đã ít hơn pageSize thì "nguy" được lọc ngay trên RAM, không gọi server. Đây là điểm vượt kỹ thuật debounce mà các nhóm khác đã trình bày.
- **Đo:** gõ 10 ký tự (150 ms/ký tự) trên 3G giả lập. Ghi số request HTTP, KB, số lần UI hiển thị kết quả sai thứ tự (= 0), p50/p95 SQL ở 10k/100k user.
- **Flag:** `searchCancelCache`.

### Các hạng mục chuẩn production (làm nhưng không đưa vào bài toán tối ưu)
- Rate limiting của ASP.NET (token bucket theo user cho search và gửi lời mời).
- Health check.
- Dọn `IdempotencyRecords` cũ hơn 24 giờ.

---

## 4. Kiến trúc và hợp đồng giao tiếp

```
App Android (Room offline-first · sync_outbox · WorkManager/HiltWorkerFactory · OkHttp + Authenticator(Mutex))
  ├── JWT ─────────► BillLocket.Backend (.NET 10) ──► SQL Server
  │                    ├── NotificationOutbox ─► BackgroundService ─► FCM (HTTP v1)
  │                    └── IdempotencyRecords
  ├── FCM data msg ◄── (đánh thức → delta sync)
  └── token thiết bị ─► billlocket-ai-service ──► vLLM vm-01 (hoặc Replay khi demo)
```

### 4.1 API Backend mới (tiền tố `/api/v1`, lỗi dạng ProblemDetails có `code`)

| Method | Đường dẫn | Ghi chú |
|---|---|---|
| GET | `/users/me` | `userId, email, userName, displayName, usernameChangedAt` |
| GET | `/users/search?q=&limit=20` | Tìm theo tiền tố, ≥2 ký tự, không trả về chính mình. Trả `userId, userName, displayName, friendshipStatus` |
| POST | `/friendships/requests` | `{targetUserId}` → 201 / 409 (`REQUEST_ALREADY_PENDING`, `ALREADY_FRIENDS`, `CONCURRENCY_CONFLICT`) |
| POST | `/friendships/{id}/accept` · `/reject` | Chỉ người nhận được gọi |
| DELETE | `/friendships/{id}` | Hủy lời mời (người gửi) hoặc xóa bạn (cả hai bên) → đặt tombstone |
| GET | `/friendships?view=friends\|incoming\|outgoing&updatedSince=&cursor=&limit=` | Có ETag/304. Trả `{items, deletedIds, nextCursor, serverTimeUtc, hasMore}` |
| POST | `/share-bills` | Header `Idempotency-Key` bắt buộc. Body: `title, totalMinor, splitMode, participants[], items[]?, discountMinor, surchargeMinor` |
| GET | `/share-bills?updatedSince=&cursor=&limit=` · `/share-bills/{id}` | Có ETag/304, delta |
| POST | `/share-bills/{id}/participants/me/claim-paid` | Có Idempotency-Key |
| POST | `/share-bills/{id}/participants/{userId}/confirm` | Chỉ chủ bill được gọi |
| DELETE | `/share-bills/{id}` | Chủ bill hủy → `Cancelled` + tombstone |
| PUT / DELETE | `/devices/fcm-token` | Upsert token theo `Token` (unique) |
| GET | `/notifications?updatedSince=&limit=` · POST `/notifications/{id}/read` | Hộp thông báo C3, đồng thời là nguồn dữ liệu cho polling ở chế độ CŨ của N5 |

### 4.2 Schema SQL Server (EF Core)

Quy tắc chung: mọi cột UserId là `nvarchar(450)`, FK về `AspNetUsers` dùng `NoAction`, `RowVersion` dùng `.IsRowVersion()`.

- **Friendships:** unique `(UserLowId, UserHighId)`. Index `(AddresseeId, Status, UpdatedAt DESC)`, `(UserLowId, Status, UpdatedAt DESC)`, `(UserHighId, Status, UpdatedAt DESC)`. Thêm `DeletedAt` để làm tombstone.
- **ShareBills** (migration nâng cấp bảng đã có):
  - `Title nvarchar(200)`, `CurrencyCode char(3) default 'VND'`.
  - Thêm: `CreatedByUserId`, `SplitMode tinyint (Equal=1, Custom=2, ByItem=3)`, `SubtotalMinor`, `DiscountMinor`, `SurchargeMinor`, `TotalAmountMinor bigint`, `Status tinyint (Open=1, Settled=2, Cancelled=3)`, `UpdatedAt`, `DeletedAt`, `RowVersion`.
- **ShareBillParticipants:** `(Id, ShareBillId, UserId, ShareAmountMinor, PaidStatus, ClaimedPaidAt, ConfirmedAt, UpdatedAt, RowVersion)`. Unique `(ShareBillId, UserId)`, index `(UserId, PaidStatus, UpdatedAt DESC)`.
- **ShareBillItems:** `(Id, ShareBillId, Name nvarchar(120), Quantity decimal(10,3), UnitPriceMinor bigint NULL, LineTotalMinor bigint, SortOrder)`.
- **ShareBillItemShares:** PK `(ShareBillItemId, UserId)`.
- **IdempotencyRecords:** `(UserId, IdempotencyKey nvarchar(64), Endpoint nvarchar(100), StatusCode, ResponseJson, CreatedAt, ExpiresAt)`, unique `(UserId, IdempotencyKey, Endpoint)`.
- **DeviceTokens:** `(Id, UserId, Token nvarchar(512) unique, Platform, UpdatedAt, LastSeenAt, RevokedAt)`, index `(UserId, RevokedAt)`.
- **NotificationOutbox** (dùng chung cho hộp thông báo và hàng đợi gửi): `(Id, RecipientUserId, Type, EntityId, CollapseKey, Title, Body, PayloadJson, ReadAt, DeliveryStatus [Pending/Sent/DeadLetter], RetryCount, NextAttemptAt, CreatedAt, SentAt, UpdatedAt)`, index `(DeliveryStatus, NextAttemptAt)` và `(RecipientUserId, UpdatedAt DESC)`.

### 4.3 Room (app) — migration mới

| Bảng | Vai trò |
|---|---|
| `transaction_receipt_items` | Danh sách món OCR gắn với giao dịch (D4) |
| `ai_result_cache` | Cache theo SHA-256 (N2) |
| `remote_friends`, `remote_share_bills`, `remote_share_bill_participants`, `remote_share_bill_items`, `remote_notifications` | Cache dữ liệu mạng (N3) |
| `sync_state` | `endpoint, etag, serverCursor` |
| `sync_outbox` | `id, op, payloadJson, idempotencyKey, status [PENDING/SENDING/FAILED_CONFLICT/DONE], attempts, createdAt` (N4) |

- **Tách sổ chi tiêu cá nhân và dữ liệu mạng.** Khi đăng xuất hoặc đổi tài khoản, xóa toàn bộ bảng `remote_*`, `sync_*` trong một transaction và hủy mọi WorkManager có tag `sync`.
- Outbox chỉ retry khi lỗi mạng hoặc 5xx. Gặp 409/4xx thì chuyển `FAILED_CONFLICT` và kéo bản mới nhất về.

### 4.4 Thay đổi AI service
- Response của `/v1/receipts/extract` thêm `discounts[]`, `surcharges[]` (`{label, amount}`), giữ tương thích ngược.
- Rút gọn khóa JSON đầu ra trong prompt `receipt_v4.txt`, map lại trong `receipts.py`. Cấu hình bằng cờ để đo CŨ/MỚI.
- Bỏ bước nén lại khi ảnh đã hợp lệ. Thêm cache SHA-256 có TTL trong bộ nhớ.
- Bật chế độ `AI_REPLAY_DIR` khi demo.
- `eval_receipts.py` có thêm chỉ số cho món và độ trễ theo chặng.

### 4.5 Thư viện mới cho app
- OkHttp. Parse JSON tiếp tục dùng `org.json`, hoặc `kotlinx.serialization` để không phụ thuộc reflection và an toàn với R8.
- Firebase Messaging (BOM).
- `androidx.hilt:hilt-work`.
- **Kiểm tra bản build `benchmark` (R8 bật) và đo kích thước APK sau mỗi pha**. Mốc so sánh là 47 MiB của V2.

---

## 5. Thuật toán chia tiền: Largest Remainder (dùng chung Android và Backend)

1. Với mỗi món m có `lineTotal_m` và k_m ≥ 1 người dùng chung: `raw_i = Σ_{m∋i} lineTotal_m / k_m`, và `S = Σ raw_i`. Tính bằng `BigDecimal`/`decimal`, không dùng `Double`.
2. `T = TotalAmountMinor` (= tổng các món − giảm giá + phụ phí/VAT). `exact_i = T · raw_i / S`.
3. `b_i = ⌊exact_i⌋`, `f_i = exact_i − b_i`, phần dư `R = T − Σ b_i ∈ [0, n−1]`.
4. Sắp xếp theo `(f_i giảm dần, userId tăng dần)`, cộng thêm 1 cho R người đầu tiên.

**Bảo đảm:** Σ phần = T tuyệt đối. Hai người có cùng `raw` thì lệch nhau tối đa 1 ₫. Preview trên Android khớp với Backend.
- Chia đều: `raw_i = 1`.
- Chia tùy chỉnh: kiểm tra Σ = T, không phân bổ lại.
- Nếu OCR trả `TOTAL_MISMATCH`, app hiện dòng chênh lệch và bắt người dùng xác nhận trước khi tạo bill.
- **Kiểm thử:** dùng cùng bộ vector test JSON cho cả xUnit và JUnit, cộng 10.000 trường hợp ngẫu nhiên.

---

## 6. Lộ trình

**Thứ tự giảm rủi ro sớm:**
- **AI làm trước**: 80% code đã có, chốt được kết quả đầu tiên nhanh.
- **Push gắn vào luồng Bạn bè trước**: kiểm tra sớm rủi ro ColorOS trên RMX3370.
- **ShareBill sau cùng.**

### Kịch bản 1 — Hạn ≤ 3 tuần (~17–18 ngày làm việc)

| Pha | Việc chính | Ngày |
|---|---|---|
| **P0 Nền** | D0 commit AI service. A0 vá Backend. Migration Friendship chuẩn. Chốt OpenAPI. `adb reverse` + `network_security_config` cho debug/benchmark. Thử FCM trên RMX3370 | 2 |
| **P1 AI (N1, N2)** | Sửa `RemoteReceiptAssistant` (ImageDecoder 1600, mở file 1 lần, tắt ML Kit chạy trùng) + flag. D4 (`discounts/surcharges`, parse `items`, Room). Cache SHA-256. Quick Entry ưu tiên quy tắc. **Lã Quân**: rút gọn schema, bỏ nén lại, cache server, eval ≥30 ảnh | 4 |
| **P2 Bạn bè (A1, A2, N3, N6)** | Use case và controller Friendship có xử lý race. Search tiền tố. App: Auth + Authenticator Mutex + màn Bạn bè/Tìm bạn + Room SWR + ETag/304 + delta + hủy request/cache tiền tố | 5 |
| **P3 Push (C1–C3, N5)** | `DeviceTokens`, `NotificationOutbox`, `BackgroundService`, FCM HTTP v1. App nhận data message → delta sync. Hộp thông báo. Đo polling và FCM | 3 |
| **P3b ShareBill tối thiểu** | B1 + B2 (chỉ chia đều) + B4, chưa có Outbox (N4 chưa đo) | 2 |
| **P4 Đo và báo cáo** | Đo lặp N1, N2, N3, N5, N6 trên bản benchmark. Viết BAO-CAO-V3, slide, luyện hỏi chéo | 4 |

Phần làm sau nếu kịp: B3 chia theo món, N4.

### Kịch bản 2 — Hạn 4–5 tuần (~28–30 ngày làm việc, đủ N1–N6)
- P0 (2) → P1 AI (4) → P2 Bạn bè (5) → P3 Push (3–4).
- **P4 ShareBill đầy đủ + B3 + N4 (8 ngày):**
  - Backend: 5 bảng, Idempotency, transaction ghi ShareBill + Outbox.
  - Largest Remainder dùng chung cho cả hai phía.
  - App: UI tạo bill và chọn món, `sync_outbox`, `HiltWorkerFactory`.
  - Đo N4.
- **P5 Đo tổng hợp + báo cáo V3 + luyện vấn đáp (6 ngày).**

### Phân công đề xuất
Mỗi thành viên chịu trách nhiệm ít nhất một bài N, gồm code, đo và hiểu cơ chế, vì giảng viên hỏi đích danh từng người.

| Người | Phụ trách |
|---|---|
| Thy (suThyy) | Backend A0/A1/B/C, N3, N4 |
| Lã Quân | AI service, D1, phía server của N2, eval |
| Thành viên 3 | App: Auth, Bạn bè, N6, N5 (đo pin) |
| Thành viên 4 | N1, phía app của N2, ShareBill UI |

Nếu nhóm ít người hơn thì gộp các dòng, nhưng vẫn giữ nguyên tắc mỗi người sở hữu ít nhất một bài N.

### Định nghĩa "xong" cho mỗi bài N
- Có flag `PerfFlags` CŨ/MỚI và nút gạt trong `PerfControlActivity`.
- `PerfStats.record` gắn đúng nhãn và có toast.
- Có test tương đương: kết quả CŨ và MỚI giống nhau về nghiệp vụ.
- Có số đo n ≥ 10 trên máy thật (N5 là 2–3 phiên), lưu CSV trong `docs/04-do-luong/`.
- Có một đoạn "đánh đổi" và một mục "đo rồi quyết định", kể cả khi kết quả âm.
- Bản benchmark (R8) chạy được.

---

## 7. Rủi ro và phương án

| # | Rủi ro | Phương án |
|---|---|---|
| R1 | ColorOS (`OplusHansManager`) trên RMX3370 đóng băng FCM và WorkManager | Thử ngay ở P0. Tắt tối ưu pin và bật tự khởi động khi đo. Chuẩn bị một máy Android bản quốc tế dự phòng cho N5. Hộp thông báo C3 làm lưới an toàn. `google-services.json` khai báo cả `.before` |
| R2 | Refresh xoay vòng làm người dùng bị đăng xuất khi có request song song | Authenticator có Mutex: so sánh token của request lỗi với token mới nhất trước khi gọi `/refresh` |
| R3 | Mạng khi demo (vm-01 nội bộ, HTTPS, SMTP) | `adb reverse tcp:5087` / `tcp:8100`. Cleartext chỉ cho localhost ở debug/benchmark. `AutoConfirmEmail` ở Dev. Chế độ Replay cho AI |
| R4 | Bẫy EF Core/SQL Server | `HasMaxLength(450)`, `NoAction`, xem execution plan, tách config máy cá nhân |
| R5 | Lộ dữ liệu giữa hai tài khoản trên cùng máy | Xóa cache mạng và outbox khi đăng xuất/đổi user, hủy WorkManager sync |
| R6 | Sai lệch làm tròn, OCR trả `TOTAL_MISMATCH` | `Long` + Largest Remainder + bắt người dùng xác nhận khi lệch |
| R7 | APK phình, R8 làm gãy (OkHttp, Firebase, HiltWorker) | Kiểm tra bản benchmark sau mỗi pha. Không dùng thư viện JSON dựa trên reflection. Ghi rõ chênh lệch APK trong báo cáo |
| R8 | Chỉ một người nắm hết hệ thống | Phân công theo bài N. Dành ít nhất 1 ngày luyện hỏi chéo 4–5 tầng |
| R9 | Repo AI là của Lã Quân | Thống nhất với Lã Quân trước khi commit hoặc sửa. Mọi thay đổi server làm qua nhánh riêng và để Lã Quân review |

---

## 8. Đưa vào báo cáo Tối ưu (V2 → V3)

Kể theo **2 giai đoạn**:
- Giai đoạn 1: offline-first, các điểm nghẽn H1–H14 hiện có.
- Giai đoạn 2: kết nối và AI, các điểm nghẽn mới **H15–H20**.

Cập nhật Hình 1.1 và Bảng 1.1: mảng **Mạng** và **Năng lượng** chuyển từ "Ngoài phạm vi" sang "Giai đoạn 2". Bổ sung mảng **Pipeline ảnh/AI**.

| Chương | Thay đổi |
|---|---|
| Ch.1 | Thêm mục "Mở rộng phạm vi: BillLocket có kết nối". Bảng điểm nghẽn H15–H20 có file/dòng thật (`RemoteReceiptAssistant.kt:106,132`, `TransactionEditorViewModel.kt:263-266`, ...). Thêm chỉ tiêu vào Bảng 1.4: độ chính xác OCR, 0 sai im lặng, 0 ghi trùng, TTFD màn mạng khi có cache |
| Ch.2 | Chỉ thêm **3 mục**: **2.9** Đồng bộ offline-first và tối ưu mạng di động (SWR, ETag/304, delta + tombstone, outbox + idempotency, hủy request). **2.10** Năng lượng mạng di động: RRC, tail energy, polling và push. **2.11** Pipeline ảnh và suy luận VLM: kích thước ảnh quyết định bộ nhớ và băng thông, số token đầu ra quyết định độ trễ, xử lý theo quy tắc trên máy |
| Ch.3 | Thêm **3.6 Tối ưu các chức năng kết nối và AI**: N1–N6, mỗi bài theo cấu trúc 3 bước. Mục "Tổng hợp các kỹ thuật" chuyển xuống sau và gộp cả H1–H20 |
| Ch.4 | Thêm **4.8 AI và OCR (N1–N2)**, **4.9 Mạng và đồng bộ (N3, N4, N6)**, **4.10 Năng lượng (N5)**. Mỗi bảng ghi rõ n, trung vị, min–max/p95, điều kiện mạng giả lập. Cập nhật Hạn chế (ColorOS, vm-01, cỡ bộ ảnh) và Kết luận |
| Phụ lục | Hợp đồng API, schema, chứng minh Largest Remainder, quy trình đo pin |
| Bảo vệ | ≤15 phút trình bày + ≤5 phút demo. Chọn 2–3 cảnh CŨ/MỚI: (1) offline 50k bản ghi, (2) AI N1/N2, (3) Mạng N3/N4 hoặc Push N5 |

Báo cáo chỉ được cập nhật **sau khi có số đo thật**. Không viết trước kết quả.

---

## 9. Quyết định đã chốt (05/12/2026)

| # | Câu hỏi | Quyết định | Hệ quả |
|---|---|---|---|
| 1 | Hạn nộp | **Thứ 6, 11/12/2026**, còn 6 ngày | Kịch bản 1 và 2 đều không vừa. Áp dụng **Kịch bản 0 (mục 11)**: 4 người làm song song, chốt code tối 09/12 |
| 2 | Repo AI | Lã Quân **đồng ý** | Commit ngay. Lã Quân làm phần server của N2 và D1 |
| 3 | Firebase | **Chưa có, sẽ tạo** | Tạo ngay hôm nay (mục 11.4) |
| 4 | Backend khi demo | **Laptop cá nhân** | Điện thoại thật dùng `adb reverse`. Người dùng thứ hai chạy trên emulator có Google Play, gọi `10.0.2.2` |
| 5 | Thành viên | **4 người**, mỗi người học sâu một phần | Mỗi người làm chủ một cụm bài N (mục 11.2) |
| 6 | Máy Android bản quốc tế | **Không có** | N5 đo trên RMX3370 (ColorOS) sau khi tắt tối ưu pin cho app. Chỉ số chính là số request, byte và số lần đánh thức (`netstats`, `batterystats`), mAh chỉ để tham khảo. Nếu ColorOS chặn hoặc làm FCM đến trễ thì báo cáo trung thực ở mục Hạn chế. Emulator dùng để chứng minh chức năng |

---

## 10. Việc làm ngay (tối 05/12)
- [ ] Commit `Application/Friendships/` hiện có ở Backend (nhánh mới, không push).
- [ ] A0: `GET /users/me`, `AutoConfirmEmail` cho Dev, tắt HTTPS redirect khi Dev, ProblemDetails, `appsettings.Local.json` + README.
- [ ] Cấu hình EF cho Friendship + migration + đăng ký DI + bắt lỗi race.
- [ ] Đo lại baseline AI trên `qwen38-27b`, gồm 7 chặng và peak heap của bản hiện tại. Đây là số liệu CŨ cho N1/N2.
- [ ] Thử nhận FCM trên RMX3370 bằng một app mẫu.

---

## 11. Kịch bản 0 — Nộp ngày 11/12/2026 (6 ngày, 4 người song song)

### 11.1 Phạm vi sau khi cắt

| Giữ (bắt buộc có số đo) | Giữ (chức năng, đo nếu kịp) | Dời sang sau khi nộp |
|---|---|---|
| **N1** pipeline ảnh AI · **N2** độ trễ AI (cache SHA-256, Quick Entry ưu tiên quy tắc; rút gọn schema ở server) · **N3** ở 2 mức (SWR → +ETag/304) · **N6** tìm bạn · **N5** push so với polling | A0, A1, A2 (kết bạn đầy đủ) · C1, C2, C3 tối giản · **ShareBill tối thiểu**: B1 + B2 chia đều + B4 · D0, D1, D4 (trả `discounts`/`surcharges`, app parse `items`) · D6 Replay | N4 (Outbox/Idempotency) · B3 chia theo món · mức delta của N3 · B5 · D3 |

Câu chuyện demo vẫn liền mạch: chụp hóa đơn (N1/N2) → tạo bill chia đều cho bạn → bạn nhận push (N5) → bạn báo đã trả → chủ bill xác nhận. Màn Bạn bè (N3) mở ngay từ cache.

### 11.2 Phân công: mỗi người làm chủ một cụm và phải trả lời được 4–5 tầng câu hỏi về cụm đó

| Thành viên | Làm chủ | Phải hiểu sâu để vấn đáp |
|---|---|---|
| **TV1 – Thy** (Backend) | A0, A1, C1–C3 phía server, ShareBill API, **phía server của N3** (ETag, keyset) | Xử lý tranh chấp ghi (unique index, RowVersion), weak ETag và 304, refresh token xoay vòng, outbox thông báo |
| **TV2 – Lã Quân** (AI) | D0, D1, D4 server, D6, **phía server của N2** | Thời gian suy luận phụ thuộc số token đầu ra, cách đối chiếu tổng tiền, cách chấm eval, cache và Replay |
| **TV3** (App mạng) | A2 (Auth, Authenticator Mutex), màn Bạn bè/Tìm bạn, **N3 phía app**, **N6**, UI ShareBill | Stale-while-revalidate, request có điều kiện, `flatMapLatest` hủy request, kết quả về sai thứ tự, cache tiền tố |
| **TV4** (App AI + Push) | **N1**, **N2 phía app**, D4 app (parse `items`), FCM client, **N5** | Bộ nhớ Bitmap, `inSampleSize`/`ImageDecoder`, SHA-256 cache, quy tắc trước model, RRC và năng lượng đuôi radio, Doze, ColorOS |

Điền tên thật của TV3/TV4 vào bảng.

### 11.3 Lịch theo ngày

| Ngày | TV1 Thy (Backend) | TV2 Lã Quân (AI) | TV3 (App mạng) | TV4 (App AI + Push) |
|---|---|---|---|---|
| **T7 05/12 (tối)** | Commit `Friendships/`. A0: `/users/me`, AutoConfirm khi Dev, tắt HTTPS redirect, ProblemDetails, `appsettings.Local.json`. **Chốt hợp đồng API (mục 4.1) cho cả nhóm** | Commit repo AI. Gom ≥30 ảnh (che thông tin cá nhân), gán nhãn | Thêm OkHttp, tách `KeystoreSecretCipher` dùng chung | Tạo Firebase project (11.4). Đo **baseline N1** trên bản hiện tại: peak heap, thời gian `prepareUpload`, KB |
| **CN 06/12** | Friendship: cấu hình EF, migration, use case accept/reject/cancel/unfriend/list, bắt lỗi race, search tiền tố, ETag cho list. Postman | Baseline N2 trên `qwen38-27b`: đo 7 chặng, `completion_tokens`. Trả `discounts`/`surcharges` | Màn Đăng ký/Đăng nhập, Authenticator Mutex, test 20 request song song | **N1 MỚI**: ImageDecoder 1600 px, mở file một lần, tắt ML Kit chạy trùng, flag `aiImagePipelineOptimized` |
| **T2 07/12** | `DeviceTokens`, `NotificationOutbox`, BackgroundService gửi FCM HTTP v1, `GET /notifications`, sự kiện push cho kết bạn | Rút gọn schema (`receipt_v4`, có cờ), bỏ nén lại, cache TTL, chế độ Replay | Màn Bạn bè (3 tab) + Tìm bạn. **N6** CŨ/MỚI (`searchCancelCache`) | FCM client: đăng ký token, nhận data message, gom nhóm thông báo. **Polling 30 s** làm chế độ CŨ (`pushInsteadOfPolling`) |
| **T3 08/12** | **ShareBill tối thiểu**: migration, tạo bill chia đều (Largest Remainder), claim-paid/confirm, push. Test xUnit theo bộ vector chung | Chạy eval CŨ/MỚI (schema, độ phân giải 2048/1600, JPEG/WebP theo yêu cầu của TV4). Xuất CSV | **N3** CŨ/SWR/ETAG (`syncMode`) cho màn Bạn bè + hộp thông báo | **N2 phía app**: cache SHA-256 trong Room, Quick Entry ưu tiên quy tắc (bộ 100 câu). Parse `items` |
| **T4 09/12** | Tích hợp đầu-cuối với app, sửa lỗi. Đo SQL (STATISTICS IO/TIME, execution plan) ở 10k/100k | Hỗ trợ tích hợp, viết nội dung 2.11 và 4.8 | UI ShareBill tối thiểu (tạo bill từ giao dịch, chọn bạn, trạng thái). **22:00 CHỐT CODE** | **Đo N5**: 2 phiên × 30 phút cho mỗi chế độ (polling/FCM), 5 sự kiện tự động. **22:00 CHỐT CODE** |
| **T5 10/12** | Build benchmark (R8 bật), đo kích thước APK. Viết 3.6 (N3 phía server) và phụ lục API/schema | Viết 4.8 (bảng số liệu N2) | Đo **N3, N6** (n ≥ 10, mạng giả lập). Viết 2.9, 3.6, 4.9 | Đo **N1, N2** (n ≥ 10). Viết 2.10, 3.6, 4.8, 4.10 |
| **T6 11/12** | **Sáng:** LEAD gộp vào BAO-CAO-V3 (Ch.1 H15–H20, Bảng 1.1 hai giai đoạn, Kết luận), xuất docx/pdf, slide. **Chiều:** chạy thử demo trọn vẹn + hỏi chéo (mỗi người bị hỏi về cụm của người khác). **NỘP** | | | |

**Quy tắc chạy dự án:**
- Mỗi tối 21:00 sync 15 phút.
- Không ai push lên `main`. Mỗi người làm trên nhánh riêng `feat/<cụm>`, LEAD gộp.
- Việc gì trễ quá 1 ngày thì cắt theo thứ tự: ShareBill UI → N2 schema server → N5 phiên thứ 2. **Không cắt N1, N3, N6**, vì đây là các bài chắc chắn có số đo.

### 11.4 Thiết lập Firebase (TV4, tối 05/12)
1. Tạo project trên Firebase console và thêm 2 app Android: `com.billlocket.app` và `com.billlocket.app.before`. Tải một file `google-services.json` có đủ cả hai.
2. App: thêm plugin `com.google.gms.google-services` + `firebase-bom` + `firebase-messaging`. **Không commit `google-services.json` nếu repo public.** Làm tương tự `secrets.properties` và ghi vào memory worktree.
3. Backend: tạo service account (Firebase Admin), lưu JSON **ngoài repo**, trỏ tới bằng `appsettings.Local.json` (`Fcm:CredentialPath`). Dùng `FirebaseAdmin` NuGet để gửi theo lô (`SendEachForMulticastAsync`).
4. Trên RMX3370: tắt tối ưu pin cho app, bật tự khởi động. Gửi thử một tin bằng Firebase console ngay tối nay để biết sớm ColorOS có chặn không.

### 11.5 Hạ tầng demo trên laptop
- SQL Server + Backend (`http://localhost:5087`) + AI service (`localhost:8100`, có Replay khi `vm-01` không truy cập được) cùng chạy trên laptop.
- **Điện thoại thật (người dùng A):** `adb reverse tcp:5087 tcp:5087`, `adb reverse tcp:8100 tcp:8100`. `network_security_config` chỉ cho phép cleartext tới localhost ở debug/benchmark.
- **Emulator có Google Play (người dùng B):** gọi `10.0.2.2:5087`. Dùng để demo nhận lời mời và push ở máy thứ hai.
- Chuẩn bị sẵn 2 tài khoản đã xác thực và một kịch bản seed (vài bạn bè, 1 bill) để demo không phụ thuộc vào thao tác tại chỗ.

### 11.6 Mốc kiểm soát
| Mốc | Thời điểm | Tiêu chí |
|---|---|---|
| M1 | Tối CN 06/12 | Đăng nhập trên app thành công, gửi và chấp nhận kết bạn qua Postman, có baseline N1/N2 |
| M2 | Tối T3 08/12 | Bạn bè chạy đầu-cuối trên 2 máy, push đến được emulator, N1 và N6 có công tắc CŨ/MỚI |
| M3 | 22:00 T4 09/12 | Chốt code. Bản benchmark build được. Kịch bản demo chạy trọn |
| M4 | Tối T5 10/12 | Đủ CSV số đo N1, N2, N3, N5, N6. Nháp các mục báo cáo |
| M5 | T6 11/12 | Nộp BAO-CAO-V3 + slide |

### 11.7 Lưu ý môi trường build (máy GOVITA-VU)
- JDK mặc định là 25, Gradle 8.11 **không chạy được**. Build app bằng JDK của Android Studio: `JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"` (hoặc `C:\Program Files\Java\jdk-17`).
- Lần build đầu có thể lỗi `packageBefore` vì file tạm bị khóa, chạy lại là qua.
- Bản V2 (`88bad6c`): benchmark 49,35 MB (≈47 MiB, khớp báo cáo), before 63,9 MB. Lưu ở `D:\Backup_BillLocket�6-12-06_pre-expansionpk\`.
