# Kế hoạch mở rộng BillLocket — BẢN NHÁP v0 (LEAD: Claude)

> Ngày: 2026-12-05. Bản nháp để thành viên (Neon) review. Chưa chốt.

## 0. Bối cảnh và mục tiêu

Báo cáo hiện tại (docs/01-bao-cao/BAO-CAO-V2.md) chỉ tối ưu app Android **offline** (truy vấn Room/FTS/Paging, khởi động, Lưu, chụp ảnh). Giảng viên/nhóm khác cho rằng đề tài thiếu chiều sâu. Mục tiêu mở rộng:

1. Hoàn thiện các chức năng **trực tuyến** đã định sẵn nhưng dở dang: kết bạn, chia hóa đơn (ShareBill), thông báo đẩy, OCR hóa đơn.
2. Mỗi chức năng mới phải **đẻ ra ít nhất một bài toán tối ưu đo được**, giữ đúng quy ước demo hiện có: công tắc `PerfFlags` CŨ/MỚI + toast + số đo trên thiết bị thật.
3. Đưa chức năng + bài toán tối ưu mới vào báo cáo Tối ưu.

## 1. Hiện trạng khảo sát

### 1.1 BillLocket.Backend (D:\ForIntern\BillLocket.Backend, .NET 10, EF Core SQL Server, Clean Architecture 4 project)

| Mảng | Trạng thái |
|---|---|
| Auth: đăng ký, xác thực email (SMTP), đăng nhập JWT, refresh token rotation + family revoke, logout, khóa tài khoản 5 lần/15 phút | Xong, có Postman collection |
| Username công khai + đổi username (cooldown) | Xong (`PATCH /api/v1/users/me/username`) |
| Kết bạn | Domain `Friendship` (cặp chuẩn hóa low/high, Pending/Accepted/Rejected, reopen sau 7 ngày, RowVersion), `SendFriendRequestHandler`, ports `IFriendshipRepository`/`IUserDirectory`. **Thiếu**: repository EF, cấu hình DbSet + unique index (UserLowId, UserHighId), migration, controller, accept/reject/cancel/unfriend/list use case. Thư mục `Application/Friendships/` chưa commit. |
| ShareBill | Chỉ entity 5 trường (Id, Title, TotalAmountMinor, CurrencyCode, CreatedAt). Không có participant, item, payment. |
| Push notification | Chưa có gì |
| Hạ tầng chung | Không có rate limiting, không có ProblemDetails chung (TODO trong controller), không có pagination, không có health check, test chỉ có Domain.Tests |

### 1.2 billlocket-ai-service (D:\billlocket-ai-service, FastAPI, của Lã Quân)

- `POST /v1/receipts/extract` (Qwen 27B vision trên vLLM vm-01): ảnh → số tiền, danh mục, ghi chú, **danh sách món (items)**, cảnh báo. Model chỉ chép dòng; code tự tính SL×đơn giá, VAT, đối chiếu tổng (không tin "total" của model).
- `POST /v1/entries/parse` (Qwen 4B): câu nói → giao dịch; quy tắc số tiền/ngày thắng model.
- `POST /v1/recaps/narrate`: tổng kết tháng, kiểm số chống bịa.
- Bảo mật tốt: token thiết bị kiểm trước khi đọc body, xóa EXIF, không lưu ảnh, log không chứa dữ liệu người dùng; limiter in-process (1 worker); Prometheus metrics.
- Hạn chế: độ trễ ảnh 5–6 s (không phải hóa đơn), 16 s (hóa đơn ngắn), 29 s (12 món); bộ đánh giá 10 ảnh (cần ≥30); phụ thuộc GPU vm-01 nội bộ (rủi ro demo); repo **chưa có commit**.

### 1.3 App Android

- **Đã tích hợp** AI service: `RemoteReceiptAssistant` (re-encode JPEG 2048px q90 không EXIF, cache LRU 20 theo ảnh), `RemoteQuickEntryAssistant`, cài đặt URL/token trong Settings. Có ML Kit Image Labeling on-device cho gợi ý danh mục.
- **Chưa có**: tài khoản/đăng nhập, gọi Backend, đồng bộ, FCM. App hiện 100% offline-first (Room).

**Kết luận khảo sát:** "Áp dụng OCR" về cơ bản đã có; giá trị mới nằm ở **tối ưu luồng OCR** và **nối OCR sang ShareBill** (chia theo món). Phần Backend là phần thiếu nhiều nhất.

## 2. Danh mục chức năng (MoSCoW)

### Nhóm A — Mạng xã hội (Backend + App)
- **A1 Must** Hoàn thiện kết bạn: tìm theo username (prefix), gửi/chấp nhận/từ chối/hủy/xóa bạn, danh sách bạn, lời mời đến/đi.
- **A2 Must** App: đăng nhập/đăng ký (dùng API có sẵn), lưu token an toàn (EncryptedDataStore/Keystore), tự refresh token; màn Bạn bè.
- **A3 Should** Chặn người dùng (block) — đơn giản thêm trạng thái.

### Nhóm B — ShareBill
- **B1 Must** Tạo bill chia sẻ từ một giao dịch có sẵn trong app (ảnh + số tiền), chọn bạn tham gia.
- **B2 Must** Chia đều / chia theo số tiền tùy chỉnh; tổng phần chia phải = tổng bill (đơn vị minor, xử lý phần dư làm tròn).
- **B3 Should** Chia theo món: lấy `items` từ OCR, mỗi người tick món mình dùng, VAT/phí phân bổ theo tỷ lệ.
- **B4 Must** Trạng thái thanh toán từng người (Chưa trả/Đã báo trả/Đã xác nhận), ghi nhận trả nợ.
- **B5 Should** Số dư ròng giữa bạn bè + **gợi ý tối giản giao dịch trả nợ** (min cash flow, greedy trên số dư ròng).
- **B6 Could** Khi được xác nhận, tự tạo giao dịch chi/thu tương ứng trong sổ cá nhân offline.

### Nhóm C — Thông báo đẩy
- **C1 Must** Đăng ký device token FCM (bảng DeviceTokens, nhiều thiết bị/người).
- **C2 Must** Đẩy khi: có lời mời kết bạn, được chấp nhận, được thêm vào bill, có người báo đã trả, nhắc nợ.
- **C3 Should** Bảng Notifications (in-app inbox) + đánh dấu đã đọc.
- **C4 Could** Nhắc nợ định kỳ (job nền), giờ yên lặng.

### Nhóm D — OCR hóa đơn (AI service + App)
- **D1 Must** Mở rộng bộ đánh giá ≥30 ảnh, chấm số tiền/món/danh mục, công bố độ chính xác + p50/p95 độ trễ.
- **D2 Should** Lọc trước trên máy (ML Kit Text Recognition hoặc Image Labeling sẵn có): ảnh không giống hóa đơn thì không gửi server.
- **D3 Should** Hàng đợi OCR offline: chụp khi mất mạng → WorkManager gửi khi có mạng → cập nhật gợi ý.
- **D4 Should** Nối `items` vào B3.
- **D5 Could** Cache kết quả phía server theo hash ảnh; trả kết quả tiến trình (SSE/polling job).

## 3. Các bài toán tối ưu mới (đề xuất đưa vào báo cáo)

Mỗi bài có công tắc `PerfFlags` CŨ/MỚI, chỉ số, cách đo.

| # | Bài toán | CŨ (baseline) | MỚI | Chỉ số đo |
|---|---|---|---|---|
| T1 | Danh sách bạn bè/lời mời/bill khi dữ liệu lớn | OFFSET/LIMIT, không index phù hợp | Keyset pagination + index phủ (UserLowId, UserHighId, Status), (AddresseeId, Status) | p50/p95 API ms ở 1k/10k/100k bản ghi, kế hoạch truy vấn SQL Server |
| T2 | Tìm bạn theo username | `LIKE '%x%'` | prefix trên `NormalizedUserName` có index + debounce 300ms phía app + hủy request cũ | ms/truy vấn, số request/ký tự gõ |
| T3 | Mở màn Bạn bè/Bill (mạng chậm/không mạng) | gọi API mỗi lần mở, chờ spinner | Cache Room + stale-while-revalidate + ETag/If-None-Match (304) + delta sync `updatedSince` | Thời gian tới nội dung đầu tiên, byte tải về, hoạt động khi offline |
| T4 | Tạo/cập nhật bill khi mất mạng | thao tác thất bại | **Outbox** trên app (Room) + WorkManager + Idempotency-Key phía server, RowVersion chống ghi đè | Tỷ lệ thao tác thành công khi chập chờn, số bản ghi trùng (=0) |
| T5 | Biết có lời mời/bill mới | Polling 30s | FCM push (data message) + collapse key + gom thông báo | Số request/giờ, byte, pin (Battery Historian/`dumpsys batterystats`), độ trễ nhận |
| T6 | Gửi push từ server | Gửi đồng bộ trong request API | Outbox table + BackgroundService gửi lô (multicast), retry/backoff, dọn token chết | Độ trễ API tạo bill (ms), throughput thông báo/giây |
| T7 | Tối giản trả nợ nhóm | Trả theo từng bill (n giao dịch) | Gộp số dư ròng + greedy min-cash-flow | Số giao dịch thanh toán, thời gian thuật toán theo số người |
| T8 | Độ trễ/chi phí OCR | Gửi mọi ảnh, 2048px q90 | Lọc trước on-device + thử 1600px/q80 (đánh đổi độ chính xác) + cache hash | Số lần gọi server, byte upload, p50/p95 ms, độ chính xác trên bộ ≥30 ảnh |
| T9 | OCR khi mất mạng | Báo lỗi, người dùng nhập tay | Hàng đợi WorkManager, ràng buộc mạng | % ảnh được phân tích cuối cùng, thời gian chờ |
| T10 | Chống lạm dụng API | Không giới hạn | ASP.NET RateLimiter (token bucket theo user) cho search/friend request | Tỷ lệ 429 dưới tải, p95 khi bị spam (k6/bombardier) |

## 4. Kiến trúc tích hợp

```
App Android (Room offline-first + Outbox + WorkManager)
  ├─ JWT ──► BillLocket.Backend (.NET) ── SQL Server
  │            ├─ NotificationOutbox ─► BackgroundService ─► FCM
  │            └─ (tùy chọn) phát token ngắn hạn cho AI service
  └─ token thiết bị ──► billlocket-ai-service ──► vLLM vm-01
```
- Đề xuất: Backend phát "AI token" ngắn hạn để bỏ nhập token tay trong Settings (Could).
- Rủi ro demo vm-01: cần chế độ **mock** trong AI service (trả kết quả ghi sẵn theo hash ảnh) để demo không phụ thuộc GPU.

## 5. Lộ trình (ước lượng, 1 người chính + Lã Quân phần AI)

| Pha | Nội dung | Ước lượng |
|---|---|---|
| P0 | Commit AI service, chốt hợp đồng API (OpenAPI), ProblemDetails chung, migration Friendship | 2 ngày |
| P1 | A1 Backend + test + Postman; A2 App đăng nhập + màn Bạn bè | 5 ngày |
| P2 | B1/B2/B4 Backend + App; T4 outbox | 6 ngày |
| P3 | C1/C2 FCM + outbox server (T5/T6) | 4 ngày |
| P4 | D1/D2/D3 + B3 chia theo món (T8/T9) | 5 ngày |
| P5 | Đo T1–T10, bổ sung báo cáo + slide | 4 ngày |

## 6. Cập nhật báo cáo (đề xuất)

- Ch.1: thêm 1.x "Mở rộng phạm vi: BillLocket kết nối" — điểm nghẽn mới của app có mạng.
- Ch.2: thêm 2.9 Đồng bộ offline-first (outbox, idempotency, ETag/delta), 2.10 Push vs polling và năng lượng, 2.11 Keyset trên SQL Server, 2.12 Bài toán tối giản nợ, 2.13 Pipeline OCR bằng VLM và đánh đổi độ trễ/độ chính xác.
- Ch.3: thêm 3.6 "Tối ưu các chức năng trực tuyến" (T1–T10), đẩy "Tổng hợp" xuống sau.
- Ch.4: thêm 4.8–4.10 kết quả mạng/push/OCR; cập nhật Hạn chế, Kết luận.

## 7. Câu hỏi mở
1. Hạn nộp báo cáo/bảo vệ? (quyết định cắt Should/Could)
2. Lã Quân có tiếp tục làm phần AI không, hay mình làm?
3. Có Firebase project sẵn không?
4. Backend chạy ở đâu khi demo (máy cá nhân SUTHYY, LAN, hay cloud)?
