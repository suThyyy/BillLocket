# NHÁP PHẦN MỞ RỘNG CHO BÁO CÁO V3 — BILLLOCKET CÓ KẾT NỐI VÀ AI

> **Cách dùng:** Tài liệu này chứa trọn bộ các mục cần chèn vào `docs/01-bao-cao/BAO-CAO-V2.md` để lập `BAO-CAO-V3.md` sau khi hoàn tất đo trên thiết bị. Không chỉnh sửa `BAO-CAO-V2.md` cho tới khi các ô `[CHỜ ĐO]` có số đo thật.
> - `[CHỜ ĐO: ...]` đánh dấu số đo chưa thực hiện trên thiết bị hoặc máy chủ `vm-01`.
> - `[CẦN KIỂM TRA NGUỒN: ...]` đánh dấu tài liệu tham khảo cần đối chiếu lại chi tiết thư mục/URL trước khi nộp.
> - Công thức nối tiếp từ `(2.9)`, tài liệu tham khảo nối tiếp từ `[37]` của V2. Mã `(QĐ-xx)` tham chiếu `docs/07-mo-rong/NHAT-KY.md`.

### Bổ sung cho BẢNG KÝ HIỆU *(Chèn vào V3 tại: cuối Bảng ký hiệu của V2)*

| Ký hiệu | Chữ viết đầy đủ / Ý nghĩa |
| --- | --- |
| ETag | Entity Tag, thẻ phiên bản tài nguyên HTTP dùng cho yêu cầu có điều kiện |
| EXIF | Exchangeable Image File Format, siêu dữ liệu trong tệp ảnh (hướng xoay, GPS, thiết bị) |
| FCM | Firebase Cloud Messaging, dịch vụ thông báo đẩy của Google |
| JWT | JSON Web Token, mã xác thực phiên người dùng |
| LLM / VLM | Large Language Model / Vision-Language Model, mô hình ngôn ngữ lớn / thị giác–ngôn ngữ |
| OCR | Optical Character Recognition, nhận dạng văn bản trên ảnh hóa đơn |
| RRC | Radio Resource Control, tầng điều khiển tài nguyên vô tuyến di động |
| RTT | Round-Trip Time, độ trễ khứ hồi mạng |
| SHA-256 | Secure Hash Algorithm 256-bit, hàm băm định danh nội dung |
| SWR | Stale-While-Revalidate, chiến lược hiển thị bộ đệm trước rồi làm mới ở nền |

---

# PHẦN 1. BỔ SUNG CHO CHƯƠNG 1 — TỔNG QUAN ĐỀ TÀI

> **Chèn vào V3 tại:**
> 1. Cập nhật *Bảng 1.1* và *Hình 1.1* (mục 1.2), bổ sung *Bảng 1.2b* (mục 1.3).
> 2. Thêm mục **1.5. Mở rộng phạm vi: BillLocket có kết nối và AI** ngay sau mục 1.4 (đẩy mục *1.5* và *1.6* cũ thành *1.6* và *1.7*).
> 3. Bổ sung **H15–H20** vào *Bảng 1.3* và bổ sung chỉ tiêu giai đoạn 2 vào *Bảng 1.4*.

### Cập nhật Bảng 1.1 (mục 1.2)

*Bảng 1.1 (cập nhật cho V3). Các mảng hiệu năng và vị trí của đề tài qua hai giai đoạn*

| Mảng | Kỹ thuật tiêu biểu | Vị trí trong đề tài |
| --- | --- | --- |
| Dữ liệu cục bộ và I/O | Chỉ mục, giới hạn truy vấn, phân trang keyset, FTS4, tổng hợp SQL | Trọng tâm Giai đoạn 1 (mục 3.2) |
| Luồng dữ liệu phản ứng | Lọc phát lại trùng, truy vấn hẹp, ổn định Compose | Trọng tâm Giai đoạn 1 (mục 3.2, 3.3) |
| Khởi động | Khởi tạo trì hoãn, R8, bỏ việc lặp lúc mở CSDL | Trọng tâm Giai đoạn 1 (mục 3.3) |
| Bộ nhớ và xử lý ảnh | Giải mã đúng kích thước, xử lý nền, tối ưu pipeline ảnh AI | Trọng tâm Giai đoạn 1 (mục 3.4) và Giai đoạn 2 (mục 3.6.1) |
| Mạng và đồng bộ | Room + SWR, ETag/304, hủy request đang bay, cache tiền tố, Index Seek | Trọng tâm Giai đoạn 2 (mục 3.6.3, 3.6.5) |
| Năng lượng mạng | Thông báo đẩy FCM data message thay polling định kỳ | Trọng tâm Giai đoạn 2 (mục 3.6.4) |
| Độ trễ AI di động | Cache bền SHA-256, ưu tiên quy tắc trên máy, schema gọn, bỏ nén lại | Trọng tâm Giai đoạn 2 (mục 3.6.2) |
| Dựng hình | Ngân sách khung hình, ảo hóa danh sách, overdraw | Ngoài phạm vi |
| Kích thước ứng dụng | R8, kiểm soát độ phình APK khi thêm mạng/FCM | Số liệu phụ của R8 và đánh đổi Giai đoạn 2 |

*(Ghi chú vẽ lại Hình 1.1: đổi hai ô "Mạng" và "Năng lượng" từ "Ngoài phạm vi" sang "Trọng tâm Giai đoạn 2", gắn nhãn "Pipeline ảnh & AI" nối giữa Bộ nhớ/Ảnh và Mạng.)*

---

### 1.5. Mở rộng phạm vi: BillLocket có kết nối và AI

#### 1.5.1. Động cơ mở rộng và câu chuyện hai giai đoạn

Ở Giai đoạn 1 (V2), BillLocket hoạt động hoàn toàn ngoại tuyến nên *Bảng 1.1* buộc phải đặt hai mảng quan trọng là **Mạng** và **Năng lượng** ngoài phạm vi. Theo tiêu chí đánh giá học phần về cả chiều rộng lẫn chiều sâu kỹ thuật, đề tài chỉ dừng ở tối ưu truy vấn cục bộ trên ứng dụng ghi chép chi tiêu dễ bị đánh giá là hẹp phạm vi.

Nhóm mở rộng đề tài theo **hai giai đoạn** trên cùng một ứng dụng:
- **Giai đoạn 1 (Offline-first cục bộ, H1–H14):** tối ưu truy vấn theo quy mô 1.000–50.000 giao dịch, khởi động lạnh và chụp hóa đơn.
- **Giai đoạn 2 (BillLocket có kết nối và AI, H15–H20):** giữ sổ chi tiêu cá nhân ngoại tuyến, đồng thời bổ sung kết bạn, chia hóa đơn (ShareBill chia đều và tùy chỉnh), hộp thông báo kèm thông báo đẩy và nhận dạng hóa đơn / nhập nhanh AI.

Các chức năng nối thành một mạch thao tác khép kín (QĐ-03): *chụp hóa đơn → AI trích xuất số tiền và danh mục → chia hóa đơn cho bạn → bạn nhận thông báo đẩy → báo đã trả → chủ hóa đơn xác nhận*. Mỗi chặng gắn trực tiếp với một bài tối ưu di động (N1, N2, N3, N5, N6 và phần nền máy chủ N4), điều khiển bật/tắt CŨ–MỚI qua `PerfFlags` trên cùng một APK (QĐ-01).

#### 1.5.2. Kiến trúc ba thành phần

Hệ thống gồm ba thành phần độc lập (Hình 1.4): (1) **Ứng dụng Android (`BillLocket`)** giữ Room offline-first nâng lên phiên bản 4 (13 bảng: 8 bảng cá nhân tách biệt 5 bảng mạng `remote_*`/`sync_state`), một `OkHttpClient` dùng chung kèm `TokenAuthenticator` có `Mutex`, bộ đệm AI dạng tệp JSON theo SHA-256 và dịch vụ FCM; (2) **Máy chủ nghiệp vụ (`BillLocket.Backend`, .NET 10 + EF Core + SQL Server)** phục vụ `/api/v1/*` với JWT + Refresh Token xoay vòng, ETag/304, `Idempotency-Key`, thuật toán chia tiền Largest Remainder và `NotificationOutbox`; (3) **Dịch vụ AI (`billlocket-ai-service`, FastAPI + Pillow)** đứng trước vLLM trên `vm-01` (`qwen38-27b` cho ảnh, `qwen35-4b` cho văn bản), kiểm soát đồng thời 1 worker (`ModelLimiter`) và giữ bộ đệm TTL.

```mermaid
flowchart LR
    subgraph App["Ứng dụng Android (BillLocket)"]
        UI["Compose + PerfFlags"]
        Room["Room v4 (8 bảng cá nhân + 5 bảng mạng)"]
        Ai["ReceiptImagePreparer · PersistentAiResultCache · QuickEntryRules"]
        Net["OkHttp + AuthInterceptor + TokenAuthenticator (Mutex)"]
        Push["BillLocketMessagingService / NotificationPollWorker"]
        UI --> Room
        UI --> Ai
        UI --> Net
        Push --> Room
        Push --> Net
    end
    subgraph BE["BillLocket.Backend (.NET 10)"]
        Api["API /api/v1 (ETag/304, Idempotency-Key)"]
        Sql[("SQL Server 2019")]
        Outbox["NotificationOutbox + NotificationDispatcher"]
        Api --> Sql
        Api --> Outbox
    end
    subgraph AI["billlocket-ai-service (FastAPI)"]
        Ep["/v1/receipts/extract · /v1/entries/parse"]
        Vllm["vLLM vm-01 (qwen38-27b / qwen35-4b)"]
        Ep --> Vllm
    end
    FCM["FCM (HTTP v1)"]
    Net -- "JWT + HTTP/JSON" --> Api
    Ai -- "Token thiết bị" --> Ep
    Outbox -- "FirebaseAdmin" --> FCM
    FCM -- "FCM data message" --> Push
```

*Hình 1.4. Kiến trúc ba thành phần của BillLocket ở Giai đoạn 2*

*Bảng 1.2b (bổ sung cho Bảng 1.2). Công nghệ bổ sung ở Giai đoạn 2*

| Thành phần | Công nghệ |
| --- | --- |
| Tầng mạng & bảo mật Android | OkHttp, `org.json`, `KeystoreSecretCipher` (AES/GCM), `NetworkThrottleInterceptor` (chỉ debug/benchmark) |
| Lưu trữ mở rộng trên máy | Room v4 (5 bảng `remote_*` và `sync_state`), cache tệp JSON LRU (`cacheDir/ai-cache/`) |
| Thông báo đẩy | Firebase Messaging (kích hoạt có điều kiện khi có `google-services.json`), `NotificationCompat` |
| Máy chủ nghiệp vụ & AI | .NET 10, EF Core, SQL Server 2019 Express, FirebaseAdmin 3.7.1; FastAPI, Pillow, vLLM |

#### 1.5.3. Các điểm nghẽn mới ở Giai đoạn 2 (H15–H20)

*Bảng 1.3b (bổ sung cho Bảng 1.3). Các điểm nghẽn hiệu năng Giai đoạn 2 gắn mã nguồn CŨ*

| Mã | Bài | Vị trí mã nguồn (chế độ CŨ) | Mô tả điểm nghẽn / bẫy kỹ thuật |
| --- | --- | --- | --- |
| **H15** | N1 | `RemoteReceiptAssistant.kt:96-135` (bản `88bad6c`, giữ ở `ReceiptImagePreparer.kt:166-208`); `TransactionEditorViewModel.kt:262-267, 418-419, 505-523` | Mở tệp ảnh 3 lần, nén 2.048 px q90 trong khi server cắt 1.600 px (`app/config.py:92`, dư ~39% điểm ảnh). Vòng lặp `inSampleSize` cho `sample = 1` trên ảnh 12 MP (`4000×3000`), giải mã nguyên ~48 MB + bản sao `createBitmap`. Chạy ML Kit song song với AI server rồi bỏ kết quả ML Kit. |
| **H16** | N2 | `RemoteReceiptAssistant.kt:41-43`; `app/receipts.py:23, 82-108`; `app/imaging.py:39-43` (bản `c14b2fd`); `TransactionEditorViewModel.kt:796-814` | Cache OCR chỉ ở RAM (20 mục), mất khi đóng app. VLM sinh JSON khóa dài (`MAX_TOKENS = 4.000`). Server nén lại mọi ảnh gửi lên và Pillow giữ lại JPEG comment (`COM`) nếu không xóa `image.info`. Quick Entry luôn gọi `qwen35-4b` kể cả câu đơn giản. |
| **H17** | N3 | `FriendsRepository.kt:68-69`; `ShareBillRepository.kt:31` (`SyncMode.FULL`) | Mở màn Bạn bè/Chia bill/Thông báo đều chặn UI chờ tải toàn bộ các trang, xóa và ghi đè lại cache Room, không dùng `If-None-Match`/304. |
| **H18** | N4 *(nền)* | `NotificationPublisher.cs:20-56` (`DispatchMode.Inline`); `RefreshTokenService.cs` | Gửi push đồng bộ trong request tạo bill làm trễ theo số người; thử lại khi timeout dễ tạo bill trùng nếu thiếu `Idempotency-Key`; nhiều request `401` song song dùng lại refresh token làm thu hồi cả token family. |
| **H19** | N5 | `Realtime.kt:180, 244-273` (`NotificationPollWorker`, chu kỳ 30 s) | Polling định kỳ mỗi 30 giây đánh thức radio liên tục dù không có sự kiện mới và bị Doze giãn chu kỳ. |
| **H20** | N6 | `UserSearchEngine.kt:78-97`; `UserSearchQueries.cs:26-29` | Gửi 1 request cho mỗi ký tự gõ, không hủy request cũ dẫn tới ghi đè lệch thứ tự (`outOfOrder > 0`). Máy chủ dùng `LIKE '%q%'` (và EF `StartsWith` sinh `LIKE @p ESCAPE '\'` không seek được `UserNameIndex`), quét toàn chỉ mục ở 100k người dùng. |

#### 1.5.4. Bổ sung chỉ tiêu cho Bảng 1.4

*Bảng 1.4b (bổ sung cho Bảng 1.4). Ngưỡng tham chiếu và mục tiêu ở Giai đoạn 2*

| Chỉ số | Ngưỡng tham chiếu / Bất biến | Mục tiêu của đề tài |
| --- | --- | --- |
| Pipeline ảnh OCR (N1) | Không làm giảm độ chính xác nhận dạng ở 1.600 px | Mở tệp 1 lần; giảm native heap & dung lượng tải lên; 0 lần chạy ML Kit trùng khi AI server bật |
| Độ chính xác OCR & Quick Entry (N2) | An toàn tài chính: `silent_wrong = 0` | `silent_wrong = 0`; tỷ lệ xử lý cục bộ cao trên bộ độc lập; cache đĩa hit 0 request mạng và bỏ decode |
| TTFD màn mạng khi có cache (N3) | Ngưỡng Doherty 400 ms [11] | Hiển thị tức thì từ Room (< 100 ms); 304 trả 0 B body và 0 lần ghi DB |
| Toàn vẹn ShareBill | Không tạo trùng khi thử lại; bảo toàn tổng VND | 0 bản ghi trùng với `Idempotency-Key`; $\sum s_i = T$ và lệch $\le 1\text{ ₫}$ |
| Tìm kiếm bạn bè (N6) | Không ghi đè lệch thứ tự; SQL không quét toàn bảng | `outOfOrder = 0`; hủy `Call` thật; SQL Server `Index Seek` trên 100k user |
| Thông báo & năng lượng (N5) | Bỏ đánh thức radio định kỳ | 0 job polling khi bật FCM data message; gom nhóm thông báo |

---

# PHẦN 2. BỔ SUNG CHO CHƯƠNG 2 — CƠ SỞ LÝ THUYẾT

> **Chèn vào V3 tại:** ngay sau mục *2.7* và trước mục *Kết luận chương* (đẩy mục *2.8* cũ thành *2.12*).
> *Dẫn chiếu V2:* Phân trang keyset đã trình bày ở mục 2.2 (công thức 2.4–2.5); công thức bộ nhớ Bitmap $W \times H \times 4$ đã có ở mục 2.6 (công thức 2.9).

### 2.9. Đồng bộ offline-first và tối ưu mạng di động

**Stale-While-Revalidate (SWR).** Theo mô hình offline-first của Android [24] và RFC 5861 [38], cơ sở dữ liệu cục bộ (Room) là nguồn hiển thị tức thì cho giao diện. Khi mở màn hình, ứng dụng hiển thị ngay bản đệm đã lưu (có thể cũ) rồi đồng bộ nền với máy chủ; khi có dữ liệu mới, `Flow` tự cập nhật giao diện. Cách này tách TTFD khỏi độ trễ RTT của mạng di động.

**GET có điều kiện (ETag/304) và tối ưu chi phí tính ETag.** RFC 9110 [39] và RFC 9111 [40] cho phép máy khách gửi `If-None-Match` kèm thẻ `ETag` đã lưu; nếu tài nguyên không đổi, máy chủ trả **`304 Not Modified`** (0 byte thân), giúp máy khách bỏ qua truyền tải, phân tích JSON và ghi DB. Nếu tính ETag bằng cách băm toàn bộ JSON phản hồi, máy chủ vẫn phải truy vấn đủ các bảng con và tuần tự hóa chuỗi nên không giảm tải CSDL và CPU. Thay vào đó, **weak ETag** tính từ một truy vấn tổng hợp nhẹ trên chỉ mục:

$$\text{ETag} = \texttt{W/"v1-}\text{COUNT(*)}\texttt{-}\text{MAX(UpdatedAt).Ticks}\texttt{"} \qquad (2.10)$$

cho phép trả `304` mà không đọc bảng con hay dựng DTO. Để thao tác xóa không làm sai lệch `ETag` và đồng bộ được về máy khách, bản ghi xóa dùng cờ mềm **tombstone (`DeletedAt`)** kèm cập nhật `UpdatedAt` trong cửa sổ lưu giữ (30 ngày). Đánh đổi là weak ETag đại diện cho toàn bộ view nên máy khách cần cố định `limit` trang đầu.

**Keyset, thời gian máy chủ và Idempotency.** Kế thừa phân trang keyset ở mục 2.2 (công thức 2.5), API dùng con trỏ `(UpdatedAt DESC, Id DESC)` và trả header `X-Server-Time` (UTC, lấy trước khi đọc dữ liệu) để tránh lệch đồng hồ thiết bị (*clock skew*). Với lệnh ghi dễ bị gửi lại khi mạng di động rớt gói, máy khách gắn `Idempotency-Key` (UUID); máy chủ giữ chỗ bằng chỉ mục duy nhất `(UserId, IdempotencyKey, Endpoint)` trong cùng giao dịch với thay đổi nghiệp vụ để phát lại đúng phản hồi `2xx` mà không tạo bản ghi trùng. Song hành là mẫu **Outbox** ghi thông báo trong cùng giao dịch nghiệp vụ nhằm tránh lỗi *Dual-Write* và tách độ trễ gọi dịch vụ ngoài.

**Hủy yêu cầu đang bay, lệch thứ tự và xoay vòng Refresh Token.** Khi tìm kiếm theo từng phím gõ trên mạng trễ biến thiên, yêu cầu gửi trước (nhưng chậm hơn) có thể về sau yêu cầu mới, gây ghi đè sai thứ tự (*out-of-order*). Kết hợp `debounce`, `flatMapLatest` và hủy thực sự ở tầng socket (`OkHttp Call.cancel()`) [41] vừa tiết kiệm băng thông vừa loại bỏ hiển thị sai; nếu máy chủ báo tiền tố $P$ đã đầy đủ (`complete = true`), mọi chuỗi dài hơn bắt đầu bằng $P$ được lọc trực tiếp trên RAM (*prefix-refinement cache*). Ở tầng xác thực, cơ chế xoay vòng Refresh Token thu hồi cả *token family* nếu phát hiện dùng lại token cũ; do đó nhiều request `401` đồng thời bắt buộc phải tuần tự hóa qua `Mutex` kèm kiểm tra lại token hiện tại trước khi gọi `/auth/refresh`.

---

### 2.10. Năng lượng mạng di động

Trên thiết bị di động, năng lượng tiêu thụ của bộ thu phát vô tuyến không tỷ lệ tuyến tính với số byte truyền. Trong mạng 3G/4G LTE, tầng **RRC** điều khiển radio chuyển giữa trạng thái nghỉ công suất thấp (`RRC_IDLE`) và trạng thái truyền công suất cao (`RRC_CONNECTED`) [42], [43]. Mỗi lần gửi gói tin rời rạc tốn:

$$E_{\text{transfer}} = E_{\text{promo}} + E_{\text{tx/rx}}(\text{bytes}) + E_{\text{tail}}(T_{\text{tail}}) \qquad (2.11)$$

Sau khi truyền xong gói cuối (chỉ vài chục mili giây với một yêu cầu HTTP nhỏ), bộ định thời bất hoạt (*inactivity timer*) vẫn giữ radio ở công suất cao thêm nhiều giây (khoảng 5–12 giây tùy mạng [CẦN KIỂM TRA NGUỒN: con số cụ thể theo [42],[43]]) để chờ gói kế tiếp — gọi là **năng lượng đuôi (*tail energy*, $E_{\text{tail}}$)**. Đo đạc của Balasubramanian và cộng sự [42] cùng Huang và cộng sự [43] cho thấy với các gói tin nhỏ định kỳ, $E_{\text{tail}}$ chiếm phần lớn tổng năng lượng truyền. Do đó polling mỗi 30 giây, dù toàn nhận `304` (0 byte thân), vẫn lặp lại việc nâng trạng thái radio và tiêu hao năng lượng đuôi liên tục.

Bên cạnh đó, Android áp dụng **Doze** và **App Standby** khi máy tắt màn hình và nằm yên [44], gom các tác vụ `WorkManager` vào các cửa sổ bảo trì giãn dần theo hàm mũ. Hệ quả là polling bằng WorkManager vừa tốn pin lúc máy thức vừa bị trễ khó lường lúc máy ngủ. **FCM** khắc phục bằng một kết nối đẩy hợp nhất cấp hệ thống do Google Play Services duy trì [45]. Chọn **data message** thay vì *notification message* cho phép `onMessageReceived()` luôn chạy (kể cả ở nền) để ứng dụng gom nhóm thông báo (`setGroup`) và kích hoạt đồng bộ có điều kiện (`If-None-Match`); `collapse_key` gộp các sự kiện trùng khóa khi máy mất mạng, `priority = high` cho phép đánh thức ngắn thiết bị trong Doze. Đánh đổi là cửa sổ xử lý của `onMessageReceived()` ngắn (khoảng 20 giây) và phụ thuộc Google Play Services.

---

### 2.11. Pipeline ảnh và suy luận mô hình ngôn ngữ thị giác (VLM)

**`inSampleSize` lũy thừa 2 so với `ImageDecoder.setTargetSize`.** Từ công thức `(2.9)` ở mục 2.6 ($\text{Memory} = W \times H \times 4$ byte), `BitmapFactory.Options.inSampleSize` chỉ nhận lũy thừa của 2 ($1, 2, 4, \dots$) [46]. Với ảnh 12 MP ($4000 \times 3000$ px) và ngưỡng cũ 2.048 px, vì $4000 / 2 = 2000 < 2048$ nên `inSampleSize = 1`, buộc giải mã đủ ~48 MB lên native heap rồi `Bitmap.createBitmap` cấp thêm ~12,6 MB bản sao xoay/thu nhỏ (~60 MB đỉnh). Hạ ngưỡng về 1.600 px cho phép `inSampleSize = 2` (giảm 4 lần bộ nhớ giải mã). Tốt hơn nữa, từ Android 9 (API 28+), `ImageDecoder.setTargetSize()` [22] giải mã trực tiếp về đúng $1600 \times 1200$ (~7,3 MB) và áp hướng EXIF trong đúng một lần mở tệp.

**Độ trễ suy luận VLM và số token đầu ra.** Độ trễ đầu-cuối của OCR gồm bảy chặng:

$$T_{\text{e2e}} = T_{\text{prepare}} + T_{\text{upload}} + T_{\text{queue}} + T_{\text{preprocess}} + T_{\text{prefill}} + T_{\text{decode}} + T_{\text{parse}} \qquad (2.12)$$

Trên vLLM [47], pha **prefill** xử lý song song các token ảnh và prompt (*compute-bound*), còn pha **decode** sinh tuần tự từng token đầu ra một và phải đọc lại trọng số cùng KV-cache ở mỗi bước (*memory-bandwidth-bound*), nên:

$$T_{\text{decode}} \approx N_{\text{out}} \cdot t_{\text{tok}} \qquad (2.13)$$

Với hóa đơn nhiều món, tên khóa JSON đầy đủ lặp lại làm phình $N_{\text{out}}$. Rút gọn khóa đầu ra rồi ánh xạ lại ở tầng hậu xử lý cắt trực tiếp $N_{\text{out}}$ mà không đổi API với ứng dụng, nhưng cần đánh giá độ chính xác để tránh giảm chất lượng sinh cấu trúc.

**Xử lý ưu tiên quy tắc trên máy (*hybrid rule-first*).** Với nhập nhanh văn bản, chạy bộ quy tắc tất định trên máy trước (tốn vài mili giây, 0 byte mạng) và chỉ gọi LLM khi gặp câu mơ hồ (số viết bằng chữ, hai con số, ngày tuyệt đối, từ hai chiều) tuân theo nguyên tắc an toàn `silent_wrong = 0`: thà chuyển chậm lên máy chủ hơn là điền sai số tiền âm thầm.

---

# PHẦN 3. BỔ SUNG CHO CHƯƠNG 3 — TRIỂN KHAI CÁC GIẢI PHÁP TỐI ƯU

> **Chèn vào V3 tại:**
> 1. Bổ sung một đoạn ngắn vào cuối mục *3.1* về khối công tắc AI/Mạng và `NetworkThrottleInterceptor`.
> 2. Thêm mục **3.6. Tối ưu các chức năng kết nối và AI** trước mục *Tổng hợp các kỹ thuật* (đẩy *3.5* thành *3.7* và bổ sung H15–H20 vào Bảng 3.2; đẩy *3.6* thành *3.8*).

### Bổ sung cho mục 3.1

Lớp `PerfFlags` (`PerfFlags.kt:187-356`) bổ sung hai nhóm công tắc điều khiển được qua `PerfControlActivity` và `adb`: khối AI (`aiImagePipelineOptimized`, `aiImageUseWebp`, `aiImageQuality`, `aiPersistentCache`, `quickEntryRuleFirst`) và khối Mạng (`syncMode = FULL | SWR | ETAG`, `searchCancelCache`, `pushInsteadOfPolling`). Phía máy chủ đặt các công tắc tương ứng: header `X-Perf-Mode: legacy` (chỉ ở Development, QĐ-11), `Notifications:DispatchMode = Inline | Outbox` kèm `FakeSendDelayMs` (QĐ-22), và biến môi trường `AI_RECEIPT_COMPACT_SCHEMA`, `AI_SKIP_REENCODE`, `AI_RESULT_CACHE_TTL_S` (mặc định giữ CŨ, QĐ-16). Để cố định điều kiện mạng khi đo lặp, `NetworkThrottleInterceptor` (`app/src/perf/.../NetworkThrottle.kt:80-129`, chỉ có ở debug/benchmark/before) giả lập 3G (RTT 200 ms, 3/1,5 Mbps) và ngủ theo lát 20 ms để không chặn `Call.cancel()`.

---

### 3.6. Tối ưu các chức năng kết nối và AI

#### 3.6.1. N1 — Tối ưu pipeline ảnh AI trên thiết bị (H15)

**Lỗi thật / bẫy mặc định.** Mã gốc (`RemoteReceiptAssistant.kt:96-135` ở `88bad6c`, giữ nguyên ở `ReceiptImagePreparer.kt:166-208` làm đường CŨ) nén cạnh dài 2.048 px JPEG q90 trong khi máy chủ cắt về 1.600 px (`app/config.py:92`, dư ~39% điểm ảnh); vòng lặp `inSampleSize` cho `sample = 1` với ảnh 12 MP (`4000×3000`); mở luồng tệp 3 lần liên tiếp; và `TransactionEditorViewModel.kt:262-267, 418-419, 505-523` kích hoạt song song ML Kit và AI server trên cùng ảnh rồi vứt bỏ kết quả ML Kit khi server trả về.

*Đoạn mã 3.4. So sánh đường CŨ (`prepareLegacy`, `ReceiptImagePreparer.kt:166-186`) và MỚI (`ImageDecoder`, `:236-254`)*

```kotlin
// CŨ: mở file 3 lần, ngưỡng 2048 => sample=1 cho 4000x3000, tạo bản sao createBitmap
while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 2048) sample *= 2
val output = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)

// MỚI (API 28+): 1 lần mở file, giải mã thẳng về cạnh dài <= 1600 và tự xoay EXIF
val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
    val target = ReceiptImageSizing.fitLongEdge(info.size.width, info.size.height, 1600)
    if (target.width != info.size.width || target.height != info.size.height)
        decoder.setTargetSize(target.width, target.height)
}
```

**Cơ chế & công tắc `PerfFlags`.** Công tắc `PerfFlags.aiImagePipelineOptimized` (`PerfFlags.kt:197`, kèm cờ thử nghiệm `aiImageUseWebp` và `aiImageQuality = 85`) chuyển API 28+ sang `ImageDecoder.setTargetSize(1600)` và nén JPEG q85 (hoặc `WEBP_LOSSY`), loại bỏ hoàn toàn EXIF/GPS. Trên API 26–27 (`ReceiptImagePreparer.kt:257-287`), đường dự phòng mở đúng 1 `ParcelFileDescriptor`, tua bằng `Os.lseek` và dùng ngưỡng 1.600 px (`sample = 2` cho 12 MP). Trong `TransactionEditorViewModel.kt:993-1001`, khi cờ MỚI bật và AI server khả dụng, ML Kit không chạy song song mà chỉ chạy dự phòng khi server lỗi/timeout (`:664-666`), giữ nguyên tính năng gợi ý ảnh đồ ăn và chuyển khoản (QĐ-04).

**Đánh đổi & kiểm thử tương đương.** Hạ xuống 1.600 px q85 (hoặc WebP) có rủi ro mờ chữ nhỏ trên hóa đơn dài (cần kiểm chứng độ chính xác ở mục 4.8); tắt chạy song song ML Kit khiến nhánh dự phòng xuất hiện muộn hơn khi server timeout. Kiểm thử: `ReceiptImagePreparerTest.kt` (4 unit test), `AiImagePipelineTest.kt` (instrumented test xác nhận ảnh 4000×3000 có `ROTATE_90` + GPS ra đúng `1200×1600` sạch EXIF/GPS) và `TransactionEditorAiSuggestionTest.kt`.

---

#### 3.6.2. N2 — Cache bền 2 tầng, tối ưu dịch vụ AI và Quick Entry ưu tiên quy tắc (H16)

**Lỗi thật / bẫy mặc định.** (1) `RemoteReceiptAssistant.kt:41-43` chỉ cache RAM 20 mục, tắt app là mất; (2) `app/imaging.py:39-43` (`c14b2fd`) nén lại mọi ảnh gửi lên — khi kiểm tra nhóm còn phát hiện **lỗi thật của Pillow**: `convert("RGB")` không xóa `image.info`, khiến JPEG comment (`COM`, `0xFE`) bị giữ lại khi nén lại; (3) `app/receipts.py:82-108` sinh JSON khóa dài với `MAX_TOKENS = 4.000`; (4) `TransactionEditorViewModel.kt:796-814` gọi `qwen35-4b` cho mọi câu nhập nhanh.

**Cơ chế & công tắc `PerfFlags`.**
- *Cache bền trên đĩa phía app (`PerfFlags.aiPersistentCache`, `PerfFlags.kt:241`):* `PersistentAiResultCache.kt:25-144` lưu tệp JSON nguyên tử (`.tmp` → `ATOMIC_MOVE`) trong `cacheDir/ai-cache/` (LRU 100 mục / 2 MB theo `mtime`, chọn tệp thay Room để không xung đột migration, QĐ-24). Khóa là **SHA-256 của luồng byte ảnh nguồn** ghép `categoryIds` đã sắp và `locale` (`:127-142`): khi `DISK_HIT` (`RemoteReceiptAssistant.kt:78-88`), app **bỏ qua cả bước `prepareUpload` lẫn request HTTP**.
- *Phía dịch vụ AI (mặc định CŨ theo QĐ-16):* `AI_SKIP_REENCODE` (`app/imaging.py:32-106`) chỉ cho đi thẳng ảnh JPEG RGB ≤ `max_edge` sau khi `_has_clean_jpeg_markers()` duyệt từng marker đến `SOS` (`0xDA`) chặn mọi `COM` và `APP1`–`APP15`; nhánh nén lại bổ sung `image.info.clear()` (`:102`) vá triệt để lỗi Pillow. `AI_RECEIPT_COMPACT_SCHEMA` (`app/receipts.py:35-147`, `receipt_v4.txt`) rút gọn khóa JSON thành 1–2 ký tự rồi `expand_compact()` map ngược lại (trả đủ `discounts`/`surcharges`, D4). `AI_RESULT_CACHE_TTL_S` (`app/cache.py:15-78`) thêm cache LRU TTL trong RAM (`X-Cache`). Mọi endpoint trả `Server-Timing` (5 chặng) và `usage` token (`app/main.py:251-256`).
- *Quick Entry ưu tiên quy tắc (`PerfFlags.quickEntryRuleFirst`, `PerfFlags.kt:256`):* `QuickEntryRules.tryParseLocal()` (`QuickEntryRules.kt:614-652`) chạy trước khi gọi server (`TransactionEditorViewModel.kt:776-793`), chỉ chốt cục bộ khi tách sạch duy nhất 1 số tiền, ngày rõ ràng, loại giao dịch không mơ hồ và khớp duy nhất 1 danh mục không dấu qua `SearchText.normalize()`.

**Phát hiện hiệu ứng "học tủ", bản sửa v2, đánh đổi & kiểm thử.** Bộ 100 câu ban đầu (`quick_entry_vi_100.json`: bypass 79%, đúng 100%) do cùng nguồn viết quy tắc soạn nên bị rò rỉ dữ liệu kiểm thử. Nhóm tạo **bộ độc lập 120 câu** (`quick_entry_vi_holdout_120.json`, soạn mù không đọc mã quy tắc, QĐ-25). Trên quy tắc **v1** (số chính thức, QĐ-27), bypass giữ ở 79,2% và `silent_wrong = 0` nhưng độ chính xác danh mục hạ xuống **90,5%**, chứng minh hiệu ứng học tủ. Từ 11 ca sai của v1, nhóm chỉ sửa 2 lỗi an toàn tổng quát ở **v2** (`QuickEntryRules.kt:766-800`, QĐ-28): chuyển server câu có ngày tuyệt đối và từ hai chiều (*lì xì, mừng, biếu, cho*), tuyệt đối không tinh chỉnh danh mục theo bộ thử. Đánh đổi: đúng loại lên 92/92 nhưng bypass giảm 2,5 điểm (79,2% → 76,7%) và chặn bảo thủ 1 ca (*"thức ăn cho mèo"*). Kiểm thử: `PersistentAiResultCacheTest.kt` (4 test), `QuickEntryRuleFirstEvaluationTest.kt` (100 câu hồi quy), `QuickEntryRuleFirstHoldoutTest.kt` (120 câu độc lập) và **122** `pytest` phía AI service (`test_imaging.py`, `test_receipts.py`, `test_cache.py`).

---

#### 3.6.3. N3 — Tải màn hình mạng Offline-First: SWR, ETag/304 và `TokenAuthenticator` (H17, H18)

**Lỗi thật / bẫy mặc định.** Chế độ CŨ (`SyncMode.FULL`) hiện vòng xoay tải hết các trang, xóa rồi ghi lại toàn bộ bảng đệm mỗi lần mở màn (`FriendsRepository.kt:68-69`, `ShareBillRepository.kt:31`). Ở tầng xác thực, do máy chủ thu hồi cả refresh token family khi phát hiện tái sử dụng (`RefreshTokenService.cs`), nhiều request `401` chạy song song sẽ tự đá văng người dùng nếu không tuần tự hóa lệnh refresh.

**Cơ chế & công tắc `PerfFlags`.** Công tắc enum `PerfFlags.syncMode` (`PerfFlags.kt:282-295`) gồm `FULL` (CŨ), `SWR` (đọc `Flow` Room ngay, gộp nền + xóa tombstone theo `id`) và `ETAG` (MỚI: gửi `If-None-Match` trang đầu từ `sync_state`, `FriendsRepository.kt:30-43`). Phía máy chủ dùng chung `ConditionalList.cs:9-65` cho Bạn bè, Chia bill và Thông báo: trên trang đầu chỉ chạy 1 truy vấn `COUNT(*)`/`MAX(UpdatedAt)` gồm tombstone 30 ngày (`FriendshipQueries.cs:12-32`, `ShareBillQueries.cs:12-30`); nếu khớp trả ngay `304` mà không gọi `load()`, không đọc `ShareBillParticipants` và không serialize JSON; phía app dừng ngay, không parse và không ghi Room.

*Đoạn mã 3.5. `ConditionalList.cs:42-52` (server) và `TokenAuthenticator.kt:45-61` (app, rút gọn)*

```csharp
if (isFirstPage) {
    var etag = FormatETag(await versionQuery(cancellationToken)); // 1 truy vấn COUNT/MAX
    response.Headers.ETag = etag;
    if (IfNoneMatchSatisfied(httpContext.Request, etag)) return new StatusCodeResult(304);
}
return new OkObjectResult(await load(cancellationToken));
```

```kotlin
mutex.withLock {
    val current = tokens.accessToken() ?: return@withLock null
    if (current != failedToken) return@withLock response.request.withBearer(current) // đã được request khác refresh
    when (val out = refresher.refresh(tokens.refreshToken() ?: return@withLock null)) { ... }
}
```

Khi 20 request song song cùng nhận `401`, `TokenAuthenticator.kt:35-63` bảo đảm chỉ request đầu gọi `/auth/refresh` qua `@BaseHttpClient` (không gắn authenticator tránh đệ quy), 19 request còn lại dùng ngay token mới. Khi đăng xuất/đổi user, `RemoteDao.clearAllRemote()` xóa sạch 5 bảng mạng trong 1 transaction, giữ nguyên sổ chi tiêu cá nhân.

**Đánh đổi & kiểm thử tương đương.** SWR có thể hiển thị bản cũ trong vài trăm ms trước khi cập nhật nền; weak ETag yêu cầu cố định `limit` trang đầu và khi chấp nhận lời mời kết bạn cần làm mới cả hai view vì bản ghi chuyển view không để lại tombstone. Kiểm thử: `FriendsRepositorySyncTest.kt` (5 test), `ShareBillRepositoryTest.kt` (6 test), `InboxRepositoryTest.kt` (2 test), `TokenAuthenticatorTest.kt` (3 test, xác nhận **20 request 401 song song → đúng 1 lần gọi `/auth/refresh`**) và 2 instrumented test migration Room `2 → 3 → 4`.

---

#### 3.6.4. N5 — Thông báo đẩy FCM Data Message thay cho Polling 30 giây (H19)

**Lỗi thật / bẫy mặc định.** Chế độ CŨ dùng `NotificationPollWorker` (`Realtime.kt:244-273`, `OneTimeWorkRequest` tự lên lịch lại mỗi `POLL_INTERVAL_SECONDS = 30`) gọi `GET /notifications` kèm `If-None-Match`. Dù nhận `304`, polling vẫn đánh thức radio ~60 lần/30 phút lúc máy hoạt động và bị Doze kéo giãn chu kỳ lúc máy nghỉ.

**Cơ chế & công tắc `PerfFlags`.** Công tắc `PerfFlags.pushInsteadOfPolling` (`PerfFlags.kt:322`) điều phối qua `RealtimeSync` (`Realtime.kt:156-230`): khi bật MỚI sẽ hủy `NotificationPollWorker` và đăng ký FCM token (`PUT /devices/fcm-token`, gửi `appId = packageName`, QĐ-39; đăng xuất gọi `DELETE` trước khi xóa JWT). Phía máy chủ ghi `NotificationOutbox` trong cùng transaction cho 5 sự kiện và `NotificationDispatcher` (`NotificationDispatcher.cs:18-84`) đẩy **FCM data message** (`collapse_key = type:entityId`, `priority = high`, `ttl = 1h`, kèm sẵn `createdAt`, `title`, `body` theo QĐ-38 để đo độ trễ không bị nhiễu). `BillLocketMessagingService.onMessageReceived()` (`BillLocketMessagingService.kt:16-23`) gọi `RealtimeSync.onPush()` để hiện thông báo gom nhóm `.setGroup("billlocket.$type")` và đồng bộ trang đầu đúng tài nguyên bằng `If-None-Match`. Toàn bộ lệnh gọi Firebase được bọc bằng `isPushConfigured()` và chỉ nạp plugin `google-services` khi có `app/google-services.json` (QĐ-32).

**Đánh đổi & kiểm thử tương đương.** Phụ thuộc Google Play Services và quản lý tiến trình nền của ROM (như ColorOS); `onMessageReceived` dùng `runBlocking` trong cửa sổ ~20 s của FCM (sau nộp chuyển sang WorkManager expedited); đăng ký bằng FCM registration token đang bị đánh dấu deprecated (QĐ-36). Kiểm thử: `InboxRepositoryTest.kt`, `NotificationTests.cs` (Domain và Application kiểm tra outbox, retry/backoff, dead-letter sau 5 lần và payload).

---

#### 3.6.5. N6 — Tìm bạn theo username: Hủy yêu cầu, Cache tiền tố và bẫy chỉ mục SQL Server (H20)

**Lỗi thật / bẫy mặc định.** Chế độ CŨ (`UserSearchEngine.kt:78-97`) gửi 1 request kèm `X-Perf-Mode: legacy` (`LIKE '%q%'`) cho mỗi phím gõ, không hủy request cũ nên kết quả chậm về sau ghi đè kết quả mới. Đáng chú ý nhất là **bẫy EF Core trên SQL Server**: khi chuyển sang `u.NormalizedUserName.StartsWith(q)`, EF Core sinh `LIKE @p ESCAPE '\'`; với mẫu `LIKE` có tham số, SQL Server 2019 Express **không seek được** filtered index `UserNameIndex` mà phải **Index Scan** (~2.275–2.287 logical reads trên 100.007 user cho từ khóa hiếm/không khớp). Ngoài ra, đo bằng `sqlcmd` thiếu cờ `-I` (`QUOTED_IDENTIFIER ON`) làm SQL Server bỏ qua filtered index và quét khóa chính (~12.600 reads).

**Cơ chế & công tắc `PerfFlags`.** Khi bật `PerfFlags.searchCancelCache` (`PerfFlags.kt:307`):
1. `UserSearchEngine.runOptimizedPipeline()` (`UserSearchEngine.kt:106-146`) dùng `debounce(300 ms)` + `distinctUntilChanged()` + `flatMapLatest`; `BackendHttp.kt:49-55` (`Call.awaitResult`) đăng ký `invokeOnCancellation { cancel() }` để **hủy thực sự `Call` OkHttp** ở tầng socket.
2. `SearchPrefixCache` (`UserSearch.kt:75-99`, LRU 32 mục) lưu các kết quả có cờ `complete = true` (server lấy `limit + 1` để báo đã trả hết); gõ tiếp ký tự mở rộng tiền tố được lọc ngay trên RAM với 0 request mạng và tự xóa cache khi thao tác kết bạn (`UserSearchEngine.kt:73-76`).
3. Phía máy chủ (`UserSearchQueries.cs:36-44`), bổ sung cặp điều kiện khoảng tường minh `NormalizedUserName >= @lowerBound AND NormalizedUserName <= @upperBound` (cận trên đệm `'Z'` do username chỉ gồm `[A-Z0-9_]`) kết hợp `EF.Functions.Like`, ép kế hoạch sang **Index Seek** trên `UserNameIndex`.

**Đánh đổi & kiểm thử tương đương.** Tìm tiền tố không khớp chuỗi ở giữa username; `debounce(300 ms)` thêm độ trễ tối đa 300 ms trước request đầu; `Index Seek` vẫn còn tối đa 21 phép `Key Lookup` lấy `UserName`/`DisplayName` vì chưa sửa bảng Identity mặc định. Kiểm thử: `UserSearchEngineTest.kt` (6 test, gồm tái hiện `outOfOrder = 1` ở chế độ CŨ), `AwaitResultCancelTest.kt` (xác nhận `call.isCanceled() == true` trên `MockWebServer` trễ 5 s) và `SearchPrefixCacheTest.kt`.

---

#### 3.6.6. N4 — Tách gửi thông báo bất đồng bộ và Idempotency *(phần nền máy chủ và hướng phát triển ứng dụng)*

Phía máy chủ đã hoàn thiện trọn bộ nền tảng cho N4: `IdempotentAttribute.cs:17-82` và `IdempotencyStore.cs:22-102` mở transaction `INSERT` giữ chỗ trên unique index `(UserId, IdempotencyKey, Endpoint)` để tuần tự hóa request trùng đồng thời và chỉ lưu response `2xx` (phát lại kèm `Idempotent-Replayed: true`); `NotificationPublisher.cs:11-57` cùng `NotificationOptions.cs:3-30` cung cấp công tắc `DispatchMode = Inline | Outbox` kèm `FakeSendDelayMs` và `Server-Timing: app;dur` để đo tác động tách push bất đồng bộ; thuật toán chia tiền `LargestRemainder.cs:9-31` khớp 100% với `SplitCalculator` trên Android qua bộ vector `split-vectors.json`. Phía ứng dụng đã gửi `Idempotency-Key` khi tạo/cập nhật ShareBill (`ShareBillRepository.kt:39-44`); phần hàng đợi `sync_outbox` + Optimistic UI ngoại tuyến trong Room được dời sang hướng phát triển sau nộp.

---

### Bổ sung cho Bảng 3.2 (mục 3.7 mới)

*Bảng 3.2b (chèn cuối Bảng 3.2 của V2). Tóm tắt các kỹ thuật áp dụng ở Giai đoạn 2*

| Kỹ thuật | Điểm nghẽn | Giải pháp | Tệp tiêu biểu |
| --- | --- | --- | --- |
| N1 — Pipeline ảnh AI | H15 | `ImageDecoder.setTargetSize(1600)` mở 1 lần, tắt ML Kit trùng khi AI server bật | `ReceiptImagePreparer.kt`, `TransactionEditorViewModel.kt` |
| N2 — Cache AI & tối ưu server | H16 | Cache đĩa SHA-256 ảnh nguồn; `receipt_v4`; `AI_SKIP_REENCODE` + vá lỗi Pillow; cache TTL | `PersistentAiResultCache.kt`, `imaging.py`, `receipts.py`, `cache.py` |
| N2 — Quick Entry quy tắc | H16 | Phân tích tất định không dấu trên máy; bảo thủ chuyển server khi mơ hồ (`silent_wrong = 0`) | `QuickEntryRules.kt` |
| N3 — SWR + ETag/304 | H17 | Đọc Room tức thì; weak ETag `COUNT/MAX` trả 304; `TokenAuthenticator` có `Mutex` | `FriendsRepository.kt`, `ConditionalList.cs`, `TokenAuthenticator.kt` |
| N5 — FCM data message | H19 | Thay polling 30 s bằng FCM data message, `collapse_key`, gom nhóm `setGroup` | `Realtime.kt`, `BillLocketMessagingService.kt`, `NotificationDispatcher.cs` |
| N6 — Hủy request & Index Seek | H20 | `debounce(300 ms)` + hủy `Call` + `SearchPrefixCache`; điều kiện khoảng ép `Index Seek` | `UserSearchEngine.kt`, `BackendHttp.kt`, `UserSearchQueries.cs` |
| N4 *(nền server)* | H18 | `Idempotency-Key` nguyên tử, `NotificationOutbox` bất đồng bộ, `LargestRemainder` | `IdempotencyStore.cs`, `NotificationPublisher.cs`, `LargestRemainder.cs` |

---

# PHẦN 4. BỔ SUNG CHO CHƯƠNG 4 — THỰC NGHIỆM VÀ ĐÁNH GIÁ

> **Chèn vào V3 tại:**
> 1. Bổ sung *Bảng 4.1b* và *4.3b* vào mục 4.1, 4.3.
> 2. Thêm mục **4.8**, **4.9**, **4.10** sau mục 4.7; đổi mục *4.8. Hạn chế* cũ thành **4.11** (gộp bổ sung dưới đây) và *4.9* cũ thành **4.12**.

### Bổ sung môi trường và công cụ đo Giai đoạn 2 (mục 4.1, 4.3)

Các bài đo Giai đoạn 2 chạy trên chính realme RMX3370 của Giai đoạn 1, đêm 07/12/2026, với bộ dữ liệu 50.005 giao dịch đã nâng cấp Room 2→4. Mỗi bài N so CŨ–MỚI trên cùng máy và cùng APK `benchmark` (R8 bật).

*Bảng 4.1b (bổ sung Bảng 4.1). Môi trường đo Giai đoạn 2*

| Thành phần | Cấu hình | Vai trò |
| --- | --- | --- |
| Thiết bị Android Giai đoạn 2 | realme RMX3370, Android 13 (cấu hình như Bảng 4.1), cắm USB, Thermal Status 0 | Đo N1, N3, N5, N6 trên bản `benchmark` |
| Máy chủ nghiệp vụ & SQL | Windows, .NET 10, SQL Server 2019 Express RTM (`SQL_Latin1_General_CP1_CI_AS`) | Chạy Backend (`:5087` qua `adb reverse`/`10.0.2.2`), đo N6 trên 100.007 user |
| Dịch vụ AI & vLLM | FastAPI (`:8100`) → `vm-01` (`10.0.1.216:8000` `qwen38-27b`, `:8001` `qwen35-4b`) | Đo phân rã chặng N2 và eval OCR |
| Mạng 3G giả lập | `NetworkThrottleInterceptor` (source set `perf`): RTT 200 ms, 3 Mbps xuống / 1,5 Mbps lên | Giảm phương sai đo lặp cho N1, N3, N6 |

---

### 4.8. Kết quả tối ưu AI và OCR (N1, N2)

**N1 — Pipeline ảnh AI.** Theo quy trình `docs/04-do-luong/N1-N2-HUONG-DAN.md`, chạy `AiPipelineBenchActivity` (`n = 15`) trên một ảnh 12 MP (`4000×3000`) **do công cụ tự sinh**, nên dung lượng tuyệt đối có thể khác ảnh hóa đơn thật, cho 3 chế độ `old`, `new_jpeg`, `new_webp`, kết hợp lấy mẫu native heap trong app (2 ms) và `dumpsys meminfo` (200 ms, `force-stop` giữa các chế độ).

*Bảng 4.10. Kết quả tối ưu pipeline ảnh AI (N1, `n = 15`, trung vị và min–max)*

| Chỉ số | CŨ (2048 px, JPEG q90) | MỚI (1600 px, JPEG q85) | MỚI (1600 px, WebP q85) | Thay đổi (JPEG / CŨ) |
| --- | --- | --- | --- | --- |
| Số lần mở tệp ảnh nguồn | 3 | 1 | 1 | −66,7% |
| Thời gian `prepareUpload` (ms) | 147 (139–159) | **78** (58–83) | 222 (214–237) | −46,9% |
| Đỉnh native heap tăng thêm — `PerfStats` (KB) | 72.709 (72.612–72.759) | **20.706** (20.702–25.601) | 20.706 (20.700–20.713) | −71,5% |
| Đỉnh Native Heap Alloc — `dumpsys meminfo` (KB) | `[CHỜ ĐO: ≥ 3 phiên]` | `[CHỜ ĐO: ≥ 3 phiên]` | `[CHỜ ĐO: ≥ 3 phiên]` | `[CHỜ ĐO: %]` |
| Dung lượng tải lên (byte) | 412.994 | **235.197** | 127.862 | −43,1% |
| Thời gian truyền ở 1,5 Mbps (ms) — *tính từ dung lượng, không phải đo* | 2.203 | 1.254 | 682 | −43,1% |
| Số lần giải mã ML Kit khi AI server bật | 1 (chạy song song) | 0 (chỉ fallback) | 0 (chỉ fallback) | −100% |

**N2 — OCR.** Máy chủ GPU `vm-01` không truy cập được từ môi trường demo, nên dịch vụ AI được bổ sung lựa chọn gọi Gemini (`AI_UPSTREAM_PROVIDER=gemini`), giữ nguyên bước tự tính lại tổng tiền. Phép đo dùng `gemini-3.5-flash-lite` (gói miễn phí) trên 18 hóa đơn VND khác nhau, hai lượt xen kẽ cho mỗi cấu hình (36 lần gọi). Ảnh chủ yếu lấy từ Internet, không phải nhóm tự chụp; đáp án ghi trước khi chạy model.

*Bảng 4.11. Chất lượng và độ trễ OCR với Gemini (N2, 18 hóa đơn)*

| Chỉ số | CŨ (khóa JSON dài, luôn nén lại) | MỚI (khóa ngắn, bỏ nén lại) | Thay đổi |
| --- | --- | --- | --- |
| Hóa đơn đúng tổng tiền | 17/18 | 17/18 | 0 |
| Sai mà không gắn cờ cần xem lại (`silent_wrong`) | 0 | 0 | 0 |
| Đúng số món (16 hóa đơn có nhãn) | 15/16 | 14/16 | −1 |
| `completion_tokens` trung bình mỗi ảnh | 627 | 548 | −12,6% |
| Độ trễ phía dịch vụ, trung vị / p95 (ms) | 2.096 / 5.006 | 2.133 / 3.936 | Không cải thiện trung vị |
| Lần gọi không được trả lời (429/503 sau 2 lần thử lại) | 2/36 | 5/36 | Do hạn mức gói miễn phí |

Rút gọn khóa JSON giảm 12,6% token nhưng **không làm nhanh hơn một cách đo được**, nên cấu hình CŨ vẫn là mặc định. Ca sai duy nhất là hóa đơn có VAT 100%: model lấy tổng trước thuế, và hệ thống đã gắn cờ cần xem lại. Hai hóa đơn ngoại tệ ban đầu bị điền nhầm thành VND (có gắn cờ); dịch vụ đã được sửa để bỏ trống số tiền. Chưa đo tỷ lệ bịa số tiền trên ảnh không phải hóa đơn vì chưa có ảnh loại này.

**N2 — Quick Entry ưu tiên quy tắc (đã có số liệu thật).** Kết quả đánh giá từ `QuickEntryRuleFirstHoldoutTest` (120 câu độc lập) và `QuickEntryRuleFirstEvaluationTest` (100 câu hồi quy) trình bày ở Bảng 4.12 và 4.13. Theo QĐ-27 và QĐ-30, **v1 trên bộ held-out 120 câu là số chính thức**, còn v2 là bản sau khi sửa 2 lỗi an toàn.

*Bảng 4.12. Kết quả chính thức Quick Entry ưu tiên quy tắc (v1) trên bộ độc lập 120 câu*

| Nhóm câu | Số câu | Xử lý trên máy (bypass) | Đúng số tiền | `silent_wrong` | Đúng danh mục | Đúng mọi trường |
| --- | --- | --- | --- | --- | --- | --- |
| Hằng ngày (`everyday`) | 60 | 55 (91,7%) | 55/55 (100%) | **0** | 53/55 (96,4%) | 53/55 (96,4%) |
| Thân mật (`informal`) | 30 | 25 (83,3%) | 25/25 (100%) | **0** | 23/25 (92,0%) | 22/25 (88,0%) |
| Lắt léo (`tricky`) | 30 | 15 (50,0%) | 15/15 (100%) | **0** | 10/15 (66,7%) | 9/15 (60,0%) |
| **Tổng (held-out v1)** | **120** | **95 (79,2%)** | **95/95 (100%)** | **0** | **86/95 (90,5%)** | **84/95 (88,4%)** |

*Bảng 4.13. So sánh hiệu ứng "học tủ" (tự soạn vs held-out) và chuyển đổi v1 → v2*

| Bộ thử & phiên bản | Bypass | `silent_wrong` | Đúng loại | Đúng danh mục | Đúng mọi trường | Độ trễ trung vị (ms) |
| --- | --- | --- | --- | --- | --- | --- |
| Held-out 120 — **v1 (chính thức)** | 95/120 (79,2%) | **0** | 94/95 (98,9%) | 86/95 (90,5%) | 84/95 (88,4%) | `[CHỜ ĐO: cục bộ vs CŨ 4B]` |
| Held-out 120 — v2 *(sau QĐ-28)* | 92/120 (76,7%) | **0** | 92/92 (100%) | 84/92 (91,3%) | 83/92 (90,2%) | `[CHỜ ĐO: cục bộ vs CŨ 4B]` |
| Tự soạn 100 (hồi quy) — v1 → v2 | 79% → 77% | 0 → 0 | 100% | 100% | 100% | — |

Mọi ca khó (số bằng chữ, hai số, câu nhiễu) đều chuyển an toàn sang máy chủ nên `silent_wrong = 0`. Độ lệch ~10 điểm danh mục giữa bộ tự soạn (100%) và bộ độc lập (90,5%) khẳng định cần bộ held-out khi đánh giá quy tắc/AI.

---

### 4.9. Kết quả tối ưu mạng và đồng bộ (N3, N6 và số liệu phụ trợ)

**N3 — Đồng bộ Bạn bè và Chia bill.** Theo `docs/04-do-luong/N3-N5-N6-HUONG-DAN.md`, mở lại màn Bạn bè 12 lần liên tiếp, sau 1 lần làm nóng bị loại (tài khoản seed 56 bạn) ở ba chế độ `FULL` (CŨ), `SWR` và `ETAG` (MỚI) trên cả mạng cục bộ và 3G giả lập.

*Bảng 4.14. Kết quả tối ưu đồng bộ danh sách (N3, `n = 12` lượt mở, trung vị và min–max)*

| Chỉ số | `FULL` (CŨ) | `SWR` | `ETAG` (MỚI) | Thay đổi (`ETAG` / `FULL`) |
| --- | --- | --- | --- | --- |
| TTFD Bạn bè — cục bộ qua USB (ms) | 80 (48–129) | 31,5 (24–43) | **30** (13–42) | −62,5% |
| TTFD Bạn bè — 3G giả lập (ms) | 538,5 (524–758) | 30 (16–38) | **29** (20–39) | −94,6% |
| Tổng byte thân qua 12 lượt — không đổi (byte) | 258.096 | 258.096 | **0** | −100% |
| Tổng byte thân qua 10 lượt — có 1 thay đổi (KB) | `[CHỜ ĐO]` | `[CHỜ ĐO]` | `[CHỜ ĐO]` | `[CHỜ ĐO: %]` |
| Tỷ lệ `304` / số lần ghi Room khi 304 | 0/12 | 0/12 | **12/12** / 0 *(unit test)* | — |

**N6 — SQL Server trên 100.007 người dùng (đã đo thật).** Đo trên SQL Server 2019 Express cục bộ với 100.007 user, `TOP(21)`, cache ấm, 3 lần chạy qua `sqlcmd -I` (`BillLocket.Backend/docs/perf/n6-search-result.txt`).

*Bảng 4.15. Hiệu năng truy vấn tìm username trên SQL Server (100.007 user, `TOP(21)`, 3 lần chạy)*

| Từ khóa `q` | Biến thể SQL | Logical reads (lần 1/2/3) | CPU (ms) | Elapsed (ms) | Kế hoạch thực thi |
| --- | --- | --- | --- | --- | --- |
| `NG` | A — EF `StartsWith` | 1.475 / 1.416 / 1.406 | 16 / 16 / 15 | 125 / 17 / 16 | Index Scan `UserNameIndex` |
| | B — **Range (MỚI)** | **96 / 91 / 89** | **0 / 0 / 0** | **0 / 0 / 0** | **Index Seek** `UserNameIndex` |
| | C — Contains (CŨ) | 190 / 110 / 100 | 0 / 0 / 0 | 2 / 0 / 0 | Index Scan `UserNameIndex` |
| `HOANG` | A — EF `StartsWith` | 878 / 802 / 792 | 16 / 16 / 15 | 11 / 10 / 9 | Index Scan `UserNameIndex` |
| | B — **Range (MỚI)** | **92 / 91 / 91** | **0 / 0 / 0** | **0 / 0 / 0** | **Index Seek** `UserNameIndex` |
| | C — Contains (CŨ) | 187 / 114 / 104 | 0 / 0 / 0 | 3 / 0 / 0 | Index Scan `UserNameIndex` |
| `NGUYEN_` | A — EF `StartsWith` | 1.597 / 1.543 / 1.530 | 16 / 16 / 0 | 21 / 19 / 27 | Index Scan `UserNameIndex` |
| | B — **Range (MỚI)** | **91 / 90 / 89** | **0 / 16 / 0** | **0 / 0 / 3** | **Index Seek** `UserNameIndex` |
| | C — Contains (CŨ) | 1.523 / 1.524 / 1.530 | 62 / 78 / 94 | 76 / 84 / 128 | Index Scan `UserNameIndex` |
| `NGUYEN_AN11` | A — EF `StartsWith` | 2.287 (cả 3 lần) | 31 / 32 / 16 | 44 / 32 / 32 | Index Scan + Key Lookup |
| | B — **Range (MỚI)** | **15** (cả 3 lần) | **0 / 0 / 0** | **0 / 0 / 0** | **Index Seek** + Key Lookup |
| | C — Contains (CŨ) | 2.290 / 2.288 / 2.290 | 110 / 140 / 110 | 136 / 135 / 138 | Index Scan + Key Lookup |
| `ZZQ` *(không khớp)* | A — EF `StartsWith` | 2.275 (cả 3 lần) | 47 / 47 / 31 | 40 / 49 / 44 | Index Scan `UserNameIndex` |
| | B — **Range (MỚI)** | **3** (cả 3 lần) | **0 / 15 / 0** | **0 / 0 / 0** | **Index Seek** `UserNameIndex` |
| | C — Contains (CŨ) | 2.275 (cả 3 lần) | 141 / 141 / 109 | 166 / 190 / 139 | Index Scan `UserNameIndex` |

`StartsWith` mặc định của EF quét tới 2.275–2.287 trang logic ở chuỗi hiếm/không khớp (tương đương `Contains`). Biến thể Range đạt **Index Seek**, giảm logical reads còn **15 trang (−99,3%)** với `NGUYEN_AN11` và **3 trang (−99,9%)** với `ZZQ`, đồng thời ổn định 89–96 trang khi đủ 21 dòng.

**N6 phía ứng dụng và phụ trợ máy chủ.** Đo gõ chuỗi 10 ký tự trên 3G giả lập (`n = 10`, đặt `RateLimiting:UserSearchPerMinute = 5000` khi đo CŨ theo QĐ-19). Ngoài ra, kiểm thử khói trên Backend thật xác nhận: 30 vòng race kết bạn cho 0 lỗi 500; 32 request search liên tiếp cho đúng 30×200 và 2×429; 3 request tạo ShareBill đồng thời cùng `Idempotency-Key` tạo đúng 1 bill; chia đều 100.000 ₫ cho 3 người ra `33.334/33.333/33.333`; smoke cả `Outbox` và `Inline` đạt `fails = 0`.

*Bảng 4.16. Khung đo N6 phía ứng dụng (3G, `n = 10`) và phụ trợ N4 server (`Server-Timing: app;dur`)*

| Bài & Chỉ số | CŨ | MỚI | Thay đổi |
| --- | --- | --- | --- |
| N6 — Số HTTP request / lượt gõ `nguyen_an1`, gõ nhanh (~70 ms/ký tự) | 9 | **1** | −88,9% |
| N6 — Số HTTP request / lượt, gõ chậm (~420 ms/ký tự) | 9 | **7** | −22,2% |
| N6 — Độ trễ câu truy vấn cuối, gõ nhanh / gõ chậm (ms, trung vị) | 222,5 / 223,5 | 218 / **0** (RAM), chưa gồm 300 ms debounce | — |
| N6 — Số `Call` bị hủy / trúng `SearchPrefixCache` (gõ chậm) | 0 / 0 | 0 / 2 | — |
| N6 — Số lần hiển thị lệch thứ tự / 10 lượt | 0 *(mạng giả lập có RTT cố định nên không tái hiện được; chỉ tái hiện trong unit test)* | 0 | — |
| N6 — Tổng dung lượng tải / lượt gõ (KB) | `[CHỜ ĐO]` | `[CHỜ ĐO]` | `[CHỜ ĐO: %]` |
| N4 server — `POST /share-bills` 2 / 5 / 10 / 20 người (ms, `n = 10`, **giả lập 100 ms mỗi lần gửi**) | 125 / 442 / 1.009 / 2.035 | **8 / 9 / 12 / 23** | −93,4% đến −98,9% |

**Kích thước APK và kiểm thử tự động (đã có số liệu thật).** Toàn bộ Giai đoạn 2 chỉ làm APK `benchmark` (R8 bật) tăng **+455.941 B (+0,92%)** so với mốc V2 (Bảng 4.17), và toàn hệ thống có **688 kiểm thử tự động pass 100%**: Android **428/428** (`testDebugUnitTest`), Backend **138/138** (Domain 65, Application 69, Infrastructure 4) và AI service **122/122** (`pytest`).

*Bảng 4.17. Kích thước APK `benchmark` (R8 bật) qua các mốc mở rộng*

| Mốc | Kích thước APK (byte) | Chênh lệch so với V2 | Thành phần bổ sung chính |
| --- | --- | --- | --- |
| V2 (`app@88bad6c`) | 49.353.009 (≈ 47,07 MiB) | Mốc đối chứng | Offline-first (H1–H14) |
| Sau N1, N2 (`app@3807fe3`) | 49.387.061 | +34.052 B (+0,07%) | Pipeline ảnh AI, cache đĩa, Quick Entry quy tắc |
| Sau N3, N6 (`app@2234dc1`) | 49.641.912 | +288.903 B (+0,59%) | OkHttp/Okio, Auth, Room v3, Bạn bè, Tìm bạn |
| Sau ShareBill, N5 (`app@a2ec8b6`) | **49.808.950** (≈ 47,50 MiB) | **+455.941 B (+0,92%)** | Room v4, ShareBill UI, FCM (chưa kèm `google-services.json`) |

---

### 4.10. Kết quả tối ưu năng lượng và thông báo (N5)

Đo theo mục 3 của `docs/04-do-luong/N3-N5-N6-HUONG-DAN.md`: chạy `dumpsys batterystats --reset` và `dumpsys netstats`, tắt màn hình **30 phút** (rút cáp USB hoặc `battery unplug` trên máy thật), máy chủ phát tự động **5 sự kiện** (phút 3, 9, 15, 21, 27), lặp 2–3 phiên cho mỗi chế độ `CŨ` (polling 30 s) và `MỚI` (FCM data message). Nếu đo trên máy ảo thì chỉ báo số job, request, byte và độ trễ, **không báo mAh** (QĐ-12).

*Bảng 4.18. So sánh Polling 30 giây và FCM Data Message trong phiên 30 phút màn hình tắt (N5, 5 sự kiện)*

| Chỉ số | CŨ — Polling 30 s (`WorkManager`) | MỚI — FCM Data Message | Thay đổi |
| --- | --- | --- | --- |
| Thông báo tới máy trong phiên | **0/5** | **5/5** | — |
| Số lần app được gọi dậy để xử lý | 0 lần polling (lý thuyết ~60) | 5 (mỗi push một lần) | — |
| Trạng thái app theo `OplusHansManager` | Đóng băng từ giây thứ 9 tới khi bật màn hình | Đóng băng, được thả ra ngay khi push tới, đóng băng lại sau ~8–17 s | — |
| Giữ wakelock của app (`batterystats`) | 0,4 s | 8,9 s | — |
| Năng lượng ước tính của app (mAh, `batterystats`, cắm USB và giả lập rút sạc) | 0,0147 | 0,163 | *không so sánh được: bản CŨ không được chạy* |
| Độ trễ nhận thông báo (ms, `n = 5`, trung vị và min–max) | Không tới trong phiên | **2.157** (1.379–2.275) | — |

Kết quả trái với giả thuyết ban đầu. Trên RMX3370 (ColorOS), polling **không tốn pin vì nó không được chạy**: hệ thống đóng băng tiến trình khoảng 9 giây sau khi tắt màn hình, nên cả 5 sự kiện đều không được báo. FCM tới được vì Google Play Services nhận tin và đánh thức app. Lợi ích đo được của N5 trên máy này vì vậy là **khả năng nhận thông báo**, không phải tiết kiệm pin; lập luận về năng lượng đuôi ở mục 2.10 vẫn là lý thuyết, chưa được phép đo này kiểm chứng. Trong độ trễ push, khoảng 1,5 giây (trung vị) là thời gian hàng đợi phía máy chủ chờ và gửi. Đồng hồ máy nhanh hơn laptop tối đa 0,4 giây nên độ trễ thật có thể thấp hơn chừng đó.

Giới hạn: mỗi chế độ một phiên hợp lệ 30 phút; một phiên polling trước đó bị loại vì màn hình tự sáng (log thô vẫn giữ). Chưa đo trên máy Android không can thiệp tiến trình nền.

---

### 4.11. Hạn chế (bổ sung cho mục 4.8 của V2)

- **Phạm vi phép đo:** một thiết bị (RMX3370), cắm USB, máy chủ trên cùng laptop qua `adb reverse`, mạng 3G là giả lập trong ứng dụng; ảnh N1 do công cụ sinh.
- **Mạng nội bộ `vm-01` và cỡ bộ ảnh OCR:** `vm-01` (`10.0.1.216:8000`) chỉ vào được trong mạng nội bộ; đánh giá OCR CŨ/MỚI cần bộ ≥ 30 ảnh đã che thông tin cá nhân trên `vm-01` trước khi đổi mặc định cờ N2 server (QĐ-16).
- **FCM registration token deprecated (QĐ-36):** đợt này giữ registration token; chuyển sang Firebase Installation ID dời sang sau khi nộp.
- **Đồng bộ đồng bộ trong `onMessageReceived`:** `BillLocketMessagingService` dùng `runBlocking` làm mới danh sách trong giới hạn ~20 s của FCM; mạng cực chậm có thể chạm ngưỡng (cần chuyển sang WorkManager expedited).
- **Đánh giá sạch v2 Quick Entry & N4 phía app:** cần bộ thứ ba do thành viên tự gõ để đánh giá sạch v2 (QĐ-30); N4 phía app chưa cài `sync_outbox` offline trong Room. N6 SQL Server còn tối đa 21 Key Lookup do giữ nguyên bảng Identity mặc định.

---

# PHẦN 5. KẾT LUẬN BỔ SUNG, TÀI LIỆU THAM KHẢO VÀ PHỤ LỤC

> **Chèn vào V3 tại:** mở rộng **KẾT LUẬN**, nối tiếp **TÀI LIỆU THAM KHẢO** từ `[38]`, thêm **PHỤ LỤC A–C** cuối báo cáo.

## KẾT LUẬN (bổ sung cho Giai đoạn 2)

Giai đoạn 2 mở rộng BillLocket thành hệ thống offline-first ba thành phần có kết nối và AI, lấp đầy hai mảng **Mạng** và **Năng lượng** còn bỏ ngỏ ở V2, giữ nguyên nguyên tắc bật/tắt `PerfFlags` trên cùng một APK (`+455.941 B`, chỉ `+0,92%`) với **688 kiểm thử tự động pass**. Các kết quả đã xác nhận gồm: phát hiện bẫy EF `StartsWith` và chuyển SQL Server sang `Index Seek` (giảm logical reads **−99,3% đến −99,9%** ở 100.007 user); chứng minh hiệu ứng "học tủ" và đạt **79,2% bypass, `silent_wrong = 0`** trên bộ Quick Entry độc lập 120 câu (v1 chính thức); sửa lỗi Pillow giữ JPEG comment; xác nhận 20 request `401` chỉ gọi đúng 1 lần `/auth/refresh` và `Idempotency-Key` chống tạo trùng tuyệt đối. Trên RMX3370: N1 giảm thời gian xử lý ảnh 46,9% và đỉnh native heap 71,5%; N3 giảm TTFD trên 3G giả lập từ 538,5 xuống 29 ms và không tải lại thân dữ liệu khi không đổi; N6 giảm 9 xuống 1 request khi gõ nhanh (9 xuống 7 khi gõ chậm); N5 đưa số thông báo nhận được khi tắt màn hình từ 0/5 lên 5/5. N2 đạt 17/18 hóa đơn đúng tổng tiền với Gemini, không có ca sai nào không được gắn cờ.

**Hướng phát triển tiếp theo:** hoàn thiện `sync_outbox` + Optimistic UI phía app cho N4; nối `items`/`discounts`/`surcharges` sang chia hóa đơn theo món (B3) bằng Largest Remainder có trọng số; chuyển sang Firebase Installation ID, WorkManager expedited cho FCM và chỉ mục phủ `INCLUDE` cho tìm kiếm người dùng.

---

## TÀI LIỆU THAM KHẢO BỔ SUNG (tiếp nối từ [37])

- [38] M. Nottingham, "HTTP Cache-Control Extensions for Stale Content," RFC 5861, IETF, May 2010. [Online]. Available: https://www.rfc-editor.org/rfc/rfc5861
- [39] R. Fielding, M. Nottingham, and J. Reschke, "HTTP Semantics," RFC 9110, IETF, June 2022. [Online]. Available: https://www.rfc-editor.org/rfc/rfc9110
- [40] R. Fielding, M. Nottingham, and J. Reschke, "HTTP Caching," RFC 9111, IETF, June 2022. [Online]. Available: https://www.rfc-editor.org/rfc/rfc9111
- [41] Square, "OkHttp — Calls and Authenticator." [Online]. Available: https://square.github.io/okhttp/ `[CẦN KIỂM TRA NGUỒN: xác minh đường dẫn trang Recipes/Calls cụ thể]`
- [42] N. Balasubramanian, A. Balasubramanian, and A. Venkataramani, "Energy consumption in mobile phones: a measurement study and implications for network applications," in *Proc. 9th ACM SIGCOMM Conf. Internet Measurement (IMC '09)*, 2009, pp. 280–293.
- [43] J. Huang, F. Qian, A. Gerber, Z. M. Mao, S. Sen, and O. Spatscheck, "A close examination of performance and power characteristics of 4G LTE networks," in *Proc. 10th Int. Conf. Mobile Systems, Applications, and Services (MobiSys '12)*, 2012, pp. 225–238.
- [44] Google, "Optimize for Doze and App Standby," Android Developers. [Online]. Available: https://developer.android.com/training/monitoring-device-state/doze-standby
- [45] Google, "About FCM messages," Firebase Documentation. [Online]. Available: https://firebase.google.com/docs/cloud-messaging/concept-options
- [46] Google, "Load large bitmaps efficiently," Android Developers. [Online]. Available: https://developer.android.com/topic/performance/graphics/load-bitmap
- [47] W. Kwon et al., "Efficient Memory Management for Large Language Model Serving with PagedAttention," in *Proc. 29th Symp. Operating Systems Principles (SOSP '23)*, 2023. `[CẦN KIỂM TRA NGUỒN: bổ sung danh sách đủ tác giả và số trang SOSP '23 theo chuẩn IEEE]`
- [48] Microsoft, "Create Filtered Indexes & Query Processing Architecture Guide," SQL Server Documentation. `[CẦN KIỂM TRA NGUỒN: bổ sung URL chính thức trên learn.microsoft.com]`

---

## PHỤ LỤC A. HỢP ĐỒNG API RÚT GỌN

*Nguồn: `docs/07-mo-rong/HOP-DONG-API.md` (v1, 06/12/2026). Tiền tố `/api/v1`, JWT Bearer, ISO-8601 UTC (`Z`), tiền `long` VND nguyên, lỗi `application/problem+json` mang trường `code`.*

| Nhóm | Method & Đường dẫn | Quy ước / Tối ưu |
| --- | --- | --- |
| Xác thực | `POST /auth/register`, `/login`, `/refresh`, `/logout` | Refresh xoay vòng (reuse thu hồi family); `/logout` cần Bearer |
| Người dùng | `GET /users/me`, `GET /users/search?q=&limit=20` | Tiền tố `Index Seek`, cờ `complete`; `X-Perf-Mode: legacy` (Dev) |
| Bạn bè | `GET /friendships?view=friends\|incoming\|outgoing&cursor=&limit=`; `POST /requests`, `/{id}/accept`, `/{id}/reject`; `DELETE /{id}` | **[ETag]**, `X-Server-Time`, keyset, tombstone 30 ngày; race trả `409` |
| Chia bill | `POST /share-bills`, `GET /share-bills`, `GET/DELETE /{id}`, `POST /{id}/participants/me/claim-paid`, `/{userId}/confirm` | `POST` bắt buộc **Idempotency-Key** (`Idempotent-Replayed`), `Server-Timing`; `GET` có **[ETag]** |
| Thiết bị & Inbox | `PUT/DELETE /devices/fcm-token`; `GET /notifications`; `POST /notifications/{id}/read` | **[ETag]**, sắp `updatedAt DESC` (app hiện `createdAt DESC`); FCM chỉ dùng `data` (`collapse_key = type:entityId`, kèm `createdAt/title/body`) |
| Dịch vụ AI | `POST /v1/receipts/extract`, `/v1/entries/parse`, `/v1/recaps/narrate` | Token thiết bị; trả `items`, `discounts`, `surcharges`, `usage`, `Server-Timing`, `X-Cache`, `X-Replay` |

---

## PHỤ LỤC B. LƯỢC ĐỒ CƠ SỞ DỮ LIỆU MỞ RỘNG

**SQL Server (EF Core):** mọi `UserId` là `nvarchar(450)`, FK về `AspNetUsers` dùng `NoAction`, kiểm soát đồng thời bằng `RowVersion`.
- `Friendships`: unique `(UserLowId, UserHighId)`, 4 index theo `AddresseeId`/`RequesterId`/`UserLowId`/`UserHighId` + `UpdatedAt`, có `DeletedAt`.
- `ShareBills` & `ShareBillParticipants`: `CurrencyCode = 'VND'`, `SplitMode (Equal/Custom)`, `DeletedAt`; unique `(ShareBillId, UserId)`, index `(CreatedByUserId, UpdatedAt)` và `(UserId, UpdatedAt)`.
- `IdempotencyRecords`: unique `(UserId, IdempotencyKey, Endpoint)`, index `(ExpiresAt)` dọn sau 24 giờ.
- `DeviceTokens`: unique `(Token)`, index `(UserId, RevokedAt)`.
- `NotificationOutbox`: dùng chung cho hộp thông báo và hàng đợi gửi; index `(DeliveryStatus, NextAttemptAt)` và `(RecipientUserId, UpdatedAt)`.

**Room trên Android (`BillLocketDatabase`, phiên bản 4, `MIGRATION_2_3` + `MIGRATION_3_4`):** thêm 5 bảng `remote_friendships`, `sync_state`, `remote_share_bills`, `remote_share_bill_participants` (FK cascade), `remote_notifications`. Khi đăng xuất hoặc đổi user, `RemoteDao.clearAllRemote()` xóa sạch 5 bảng này trong 1 transaction và hủy WorkManager tag `sync`, không đụng 8 bảng chi tiêu cá nhân.

---

## PHỤ LỤC C. THUẬT TOÁN LARGEST REMAINDER VÀ CHỨNG MINH

Cho tổng $T \in \mathbb{Z}_{\ge 0}$ (VND) và $n \ge 1$ người sắp tăng dần theo `userId` (`Ordinal`, chỉ số $i = 0, \dots, n - 1$). Đặt $b = \lfloor T / n \rfloor$, $R = T - b \cdot n$ và:

$$s_i = \begin{cases} b + 1 & \text{khi } 0 \le i < R, \\ b & \text{khi } R \le i < n. \end{cases} \qquad (C.1)$$

**Chứng minh:**
1. *Bảo toàn tổng:* theo định lý chia Euclide, $0 \le R \le n - 1$, nên có đúng $R$ người nhận $b + 1$ và $(n - R)$ người nhận $b$. Suy ra $\sum_{i=0}^{n-1} s_i = R(b + 1) + (n - R)b = n \cdot b + R = T$.
2. *Lệch tối đa 1 ₫:* mọi $s_i \in \{b, b + 1\} \Rightarrow |s_i - s_j| \le (b + 1) - b = 1$ với mọi $i, j$. Thứ tự `Ordinal` tất định bảo đảm Android và Backend luôn khớp từng đồng (kiểm chứng chéo qua `docs/07-mo-rong/split-vectors.json`: ví dụ $T = 100.000, n = 3 \to [33.334, 33.333, 33.333]$; $T = 10^9, n = 7 \to [142.857.143 \times 6, 142.857.142]$; $T = 1, n = 2 \to [1, 0]$).

---

# PHẦN 6. CÂU HỎI VẤN ĐÁP DỰ KIẾN (KHÔNG IN TRONG BÁO CÁO NỘP)

> *Lưu ý:* Giảng viên hỏi đào sâu 4–5 tầng tới cơ chế và gọi đích danh bất kỳ thành viên nào (`docs/03-khao-sat/GOP-Y-GIANG-VIEN.md`). Mỗi người cần nắm chắc phần mình lẫn câu hỏi cốt lõi của đồng đội.

### 1. Thy (N3 phía server, ShareBill, Idempotency & Outbox)
1. **Vì sao tính weak ETag bằng `COUNT/MAX(UpdatedAt)` thay vì băm thân JSON?** — Băm JSON vẫn phải đọc đủ dòng, `JOIN` `ShareBillParticipants` và serialize trước khi trả `304`, không giảm tải DB/CPU. `COUNT/MAX` chạy 1 lệnh trên chỉ mục (`ConditionalList.cs`), khớp thì trả `304` không chạy `load()`.
2. **Xóa bạn bè có làm trùng ETag không?** — Không xóa cứng mà đặt tombstone `DeletedAt` và cập nhật `UpdatedAt = now` (cửa sổ 30 ngày), nên `MAX(UpdatedAt)` luôn tăng và client nhận `deleted: true` để xóa khỏi Room. Đánh đổi: phải cố định `limit` trang đầu.
3. **Hai request `POST /share-bills` cùng `Idempotency-Key` đến cùng lúc bị chặn trùng ở tầng nào?** — `IdempotencyStore` mở transaction và `INSERT` giữ chỗ vào `IdempotencyRecords` có unique index `(UserId, IdempotencyKey, Endpoint)`. Khóa chỉ mục SQL Server chặn request 2 cho tới khi request 1 commit, sau đó request 2 bắt unique violation, rollback và phát lại response `2xx` kèm `Idempotent-Replayed: true`.
4. **Vì sao ghi `NotificationOutbox` trong cùng transaction thay vì gọi FCM ngay? Chạy 2 instance server thì sao?** — Tránh tăng trễ API theo số người và tránh lỗi Dual-Write. `NotificationDispatcher` hiện giả định 1 instance; scale nhiều instance cần `WITH (UPDLOCK, READPAST, ROWLOCK)` hoặc cột lease.
5. **Chứng minh Largest Remainder không lệch tổng và khớp giữa .NET với Kotlin?** — Dùng `long` nguyên VND, $R = T - \lfloor T/n \rfloor n \in [0, n-1]$, cộng +1 cho $R$ người đầu theo `Ordinal` nên $\sum s_i = T$ và lệch $\le 1\text{ ₫}$; xUnit và JUnit cùng đọc `split-vectors.json`.

### 2. Lã Quân (N2 phía server, dịch vụ AI, Pillow & eval OCR)
1. **Rút gọn khóa JSON trong `receipt_v4` giảm trễ ở pha prefill hay decode?** — Pha **decode**, vì VLM sinh tuần tự từng token (*memory-bandwidth-bound*, $T_{\text{decode}} \propto N_{\text{out}}$). Rút khóa lặp lại ở từng dòng món (`unit_price` → `p`, `line_total` → `t`) giảm thẳng $N_{\text{out}}$, rồi `expand_compact()` map ngược về hợp đồng cũ.
2. **Tại sao `AI_SKIP_REENCODE` phải duyệt từng marker JPEG và lỗi Pillow nhóm tìm ra là gì?** — Chỉ `getexif()` không bắt được `COM` (`0xFE`) hay `APP1`–`APP15` (XMP/ICC); `_has_clean_jpeg_markers()` duyệt tới `SOS` (`0xDA`) để chặn tuyệt đối metadata ẩn. Trên nhánh nén lại, Pillow giữ nguyên `comment` trong `image.info` nên phải gọi `image.info.clear()` (`app/imaging.py:102`).
3. **Vì sao giữ `AI_RECEIPT_COMPACT_SCHEMA = false` làm mặc định?** — Khóa ngắn có thể làm giảm ngữ cảnh khi model sinh JSON; theo QĐ-16 chỉ bật mặc định khi eval ≥ 30 ảnh trên `vm-01` chứng minh không giảm `exact_amount` và `silent_wrong = 0`.
4. **Hóa đơn bị mờ làm tổng các món lệch tổng in sẵn thì xử lý ra sao?** — `receipts.py` không tin tổng model tự cộng; tự tính `sum(line_total) - discounts + surcharges` rồi đối chiếu `printed_total` (dung sai `max(1000, 0.5%)`), lệch thì gắn `TOTAL_MISMATCH` và `needs_review = true`.

### 3. TV3 (N3 phía app, N6 tìm bạn, OkHttp & Auth)
1. **20 request song song gặp `401` làm sao không bị thu hồi refresh token family?** — `TokenAuthenticator` bọc trong `Mutex`: request đầu gọi `/auth/refresh` qua `@BaseHttpClient` (không gắn authenticator tránh đệ quy) và lưu token mới; 19 request sau vào khóa thấy `current != failedToken` nên gắn ngay token mới và retry (`TokenAuthenticatorTest`).
2. **N6 khác gì kỹ thuật debounce thông thường?** — Ba tầng sâu hơn: hủy socket thực sự (`Call.awaitResult` gọi `Call.cancel()` khi `flatMapLatest` hủy), **bộ đệm tinh chỉnh tiền tố (`SearchPrefixCache`)** lọc trên RAM khi `complete = true` (0 request mạng), và sửa bẫy EF `StartsWith` trên SQL Server 100k user.
3. **Vì sao EF `StartsWith` không Index Seek được và cặp điều kiện khoảng sửa thế nào?** — EF dịch thành `LIKE @p ESCAPE '\'`; tham số động khiến SQL Server chọn `Index Scan` (2.287 reads). Thêm `>= @lowerBound AND <= @upperBound` (đệm `'Z'`) tạo *Seek Predicate* → `Index Seek` còn 3–15 reads (`UserSearchQueries.cs`). Nhớ bật `sqlcmd -I` (`QUOTED_IDENTIFIER ON`) cho filtered index `UserNameIndex`.
4. **Khi nào `SearchPrefixCache` không lưu hoặc phải xóa?** — Không lưu khi `complete = false` (vì tập kết quả bị cắt ở `limit = 20`, lọc tiếp sẽ thiếu người); gọi `cache.clear()` ngay sau thao tác kết bạn để không giữ trạng thái cũ.

### 4. TV4 (N1 pipeline ảnh, N2 phía app, N5 polling vs FCM)
1. **Vì sao ảnh 12 MP (`4000×3000`) với ngưỡng cũ 2.048 px tốn ~60 MB native heap, còn `ImageDecoder.setTargetSize(1600)` giảm mạnh?** — `inSampleSize` là lũy thừa 2: $4000/2 = 2000 < 2048 \Rightarrow \text{sample} = 1$, giải mã đủ 48 MB + ~12,6 MB bản sao `createBitmap` và mở tệp 3 lần. `ImageDecoder` giải mã trực tiếp về `1600×1200` (~7,3 MB) và xoay EXIF trong 1 lần mở tệp; API 26–27 dùng `inSampleSize = 2` qua `ParcelFileDescriptor` + `Os.lseek`.
2. **Vì sao khóa `PersistentAiResultCache` băm byte ảnh NGUỒN thay vì ảnh đã chuẩn hóa?** — Băm luồng byte nguồn chỉ dùng buffer 8 KB (vài ms, không cấp phát Bitmap); khi `DISK_HIT` bỏ qua hoàn toàn bước giải mã `prepareUpload` lẫn request HTTP. Ghép thêm `categoryIds` và `locale` để tránh trả sai danh mục khi người dùng sửa danh mục hoặc đổi ngôn ngữ.
3. **Hiệu ứng "học tủ" trong Quick Entry và đánh đổi v1 → v2 là gì?** — Bộ tự soạn 100 câu đạt 100% vì do cùng nguồn viết quy tắc tạo ra; trên bộ độc lập 120 câu (v1 chính thức) độ chính xác danh mục là 90,5% (`silent_wrong = 0`). v2 chỉ sửa 2 quy tắc an toàn tổng quát (ngày tuyệt đối, từ hai chiều), đưa đúng loại lên 92/92 nhưng giảm bypass 2,5 điểm (79,2% → 76,7%) và chặn bảo thủ 1 ca *"thức ăn cho mèo"*.
4. **Vì sao polling 30 s dù nhận `304` (0 B body) vẫn tốn pin hơn FCM data message?** — Do máy trạng thái **RRC** và **tail energy**: mỗi gói nhỏ đều nâng radio lên `RRC_CONNECTED` và giữ thêm 5–12 s sau khi truyền xong (~60 lần/30 phút), còn lúc máy ngủ lại bị Doze giãn chu kỳ. FCM dùng chung 1 kết nối đẩy cấp hệ thống, chỉ đánh thức khi có sự kiện.
5. **Vì sao chọn FCM *data message* thay vì *notification message*?** — *Data message* luôn vào `onMessageReceived()` kể cả khi app ở nền, giúp tự gom nhóm `setGroup`, thay thế theo `type:entityId`, gọi đồng bộ `If-None-Match` và đo độ trễ `receivedAt - createdAt`. Khi thiếu `google-services.json`, `isPushConfigured()` trả `false` để app không crash; ở chế độ CŨ thì bỏ qua push để không thông báo đôi.
