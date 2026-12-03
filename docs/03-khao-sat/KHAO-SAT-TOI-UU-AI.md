# Khảo sát cơ hội tối ưu phần AI của BillLocket

> **Ngày khảo sát:** 03/12/2026.
> **Phạm vi:** đường đi của một yêu cầu AI, từ app Android (`app/src/main/.../feature/transaction/ai/`) qua service `billlocket-ai-service` tới vLLM trên `vm-01` (`10.0.1.216`).
> **Cách làm:** đọc mã nguồn, và gọi thử cả 3 endpoint trên máy dev. Chưa sửa code tối ưu nào. Các con số bộ nhớ ở mục A2 là **ước tính từ kích thước ảnh**, chưa đo.
> **Nguyên tắc:** mỗi mục có bằng chứng `file:dòng`, có cách đo trước/sau và bật/tắt được bằng `PerfFlags`, theo tiêu chí trong [GOP-Y-GIANG-VIEN.md](GOP-Y-GIANG-VIEN.md).

---

## 0. Hiện trạng

```
App Android ──HTTPS──► service :8100 ──► vLLM qwen38-27b :8000 (đọc ảnh)
                                    └──► vLLM qwen35-4b  :8001 (chữ)
```

**Thay đổi ngày 03/12/2026:** model đọc ảnh trên vm-01 đã đổi từ `qwen35-27b` (Qwen3.5-27B, BF16) sang `qwen38-27b` (Qwen3.8-27B-FP8, ngữ cảnh 64k). Tên model đã được cập nhật trong service, tài liệu 19/20 và dữ liệu mẫu của test. Trên vm-01 cũng phải sửa `AI_VISION_MODEL` trong `/etc/billlocket-ai/ai.env`, nếu không thì `/v1/receipts/extract` sẽ lỗi.

**Đo nhanh trên máy dev, mỗi endpoint gọi 1 lần** (chỉ để biết độ lớn, chưa phải số liệu báo cáo):

| Endpoint | Model | Đầu vào | Thời gian |
|---|---|---|---|
| `/v1/entries/parse` | qwen35-4b | "Ăn phở 50 nghìn tiền mặt hôm qua" | 0,5–1,3 s |
| `/v1/recaps/narrate` | qwen35-4b | Số liệu một tháng | 0,65 s |
| `/v1/receipts/extract` | qwen38-27b | Ảnh hóa đơn tự tạo, 3 món, ảnh sạch | 7,2 s |

Ví dụ trong README của service (model cũ, hóa đơn thật nhiều món) ghi `latency_ms: 29145`. **Đọc hóa đơn chậm hơn hai endpoint chữ hàng chục lần**, nên phần lớn cơ hội tối ưu nằm ở luồng ảnh.

---

## 1. Bảng tổng hợp

| # | Cơ hội | Nằm ở | Chỉ số đo | Công sức | Ưu tiên |
|---|---|---|---|---|---|
| A1 | Ảnh gửi lên to hơn mức server dùng (2048 so với 1600 px) | App | Số byte gửi lên, thời gian gửi, thời gian nén | Nhỏ | **Cao** |
| A2 | Giải mã nguyên ảnh 12 MP khi chuẩn bị gửi | App | Đỉnh heap, thời gian `prepareUpload` | Nhỏ–vừa | **Cao** |
| A3 | Mở file ảnh 3 lần cho một lần gửi | App | Thời gian `prepareUpload` | Nhỏ | Thấp |
| A4 | ML Kit và AI server cùng phân tích một ảnh | App | Số lần giải mã ảnh, CPU, pin | Vừa | Trung bình |
| A5 | Gửi ảnh ngay khi vừa chụp | App | Độ trễ người dùng cảm thấy | Vừa | Trung bình |
| A6 | Cache kết quả tổng kết tháng | App | Số request, thời gian mở màn hình | Nhỏ | Thấp |
| S1 | Bớt số token model đọc ảnh phải sinh ra | Service | `completion_tokens`, `latency_ms` | Vừa | **Cao** |
| S2 | Nhập nhanh: dùng quy tắc trước, chỉ gọi model khi cần | Service | Tỷ lệ request bỏ qua model, P50/P95 | Vừa | **Cao** |
| S3 | Prefix caching của vLLM | Service + vLLM | Thời gian tới token đầu (TTFT) | Nhỏ | Trung bình |
| S4 | Không giải mã/nén lại ảnh đã đúng kích thước | Service | Thời gian `normalize()` | Nhỏ | Thấp |
| S5 | Chi phí base64 khi gửi ảnh cho vLLM | Service | Byte gửi tới vLLM | — | Giảm theo A1 |
| M1 | Đo từ đầu tới cuối, chia theo từng chặng | Cả hai | Thời gian mỗi chặng | Vừa | **Làm trước tiên** |
| H1 | Đọc chữ trên máy (ML Kit Text) cho hóa đơn đơn giản | App | Tỷ lệ chạy không cần mạng, độ chính xác | Lớn | Hướng phát triển |

---

## 2. Chi tiết từng mục

### M1. Đo theo từng chặng (làm trước mọi mục khác)

- **Vì sao:** chưa có bảng chia thời gian theo chặng thì chưa nói được nên tối ưu chặng nào. Đây là câu "đo rồi mới quyết định" trong [GOP-Y-GIANG-VIEN.md](GOP-Y-GIANG-VIEN.md) §5.4.
- **Các chặng:**
  1. Chuẩn bị ảnh trên máy (`prepareUpload`).
  2. Gửi lên mạng.
  3. Server xử lý ảnh (`normalize`).
  4. Chờ trong hàng đợi (`limiter.py`).
  5. Model chạy.
  6. Hậu xử lý.
  7. Hiển thị kết quả.
- **Cách làm:**
  - Phía server: đã có `/metrics` cho Prometheus và `latency_ms` trong mỗi response. Thêm số token (`usage.prompt_tokens`, `usage.completion_tokens`) vào log và metrics.
  - Phía app: đo thời gian quanh `prepareUpload` và `http.postMultipart` trong `RemoteReceiptAssistant.kt`.
- **Kết quả cần có:** bảng P50/P95 cho từng chặng, đo trên một bộ ảnh cố định (bộ `eval-data`), mỗi ảnh chạy ít nhất 5 lần.

### A1. Ảnh gửi lên to hơn mức server dùng

- **Bằng chứng:**
  - App thu ảnh về cạnh dài 2048 px, JPEG chất lượng 90: `RemoteReceiptAssistant.kt:132-133`.
  - Server lại thu tiếp xuống 1600 px: `billlocket-ai-service/app/config.py:92` (`image_max_edge = 1600`), `imaging.py:40`.
  - Như vậy khoảng **39% số pixel** (1 − 1600²/2048²) được gửi qua mạng rồi bị bỏ.
- **Cách tối ưu:**
  - Đặt `MAX_EDGE = 1600` cho khớp server (đặt sau một cờ `PerfFlags`).
  - Thử thêm chất lượng JPEG 80–85, hoặc định dạng WebP (server đã nhận WebP).
- **Đo:** số byte gửi lên, thời gian gửi khi giả lập mạng 4G/3G chậm, thời gian nén trên realme RMX3370.
- **Rủi ro:** độ chính xác đọc số có thể giảm với hóa đơn chữ nhỏ. Bắt buộc chạy `scripts/eval_receipts.py` cho cả hai chế độ và ghi kết quả vào báo cáo.

### A2. Giải mã nguyên ảnh 12 MP khi chuẩn bị gửi

- **Bằng chứng:**
  - `RemoteReceiptAssistant.kt:106`: `while (maxOf(w, h) / (sample * 2) >= MAX_EDGE) sample *= 2`.
  - Với ảnh 4000×3000: một nửa là 2000 < 2048, nên `inSampleSize = 1` và app giải mã **nguyên ảnh**, khoảng 4000×3000×4 B ≈ **48 MB** (ARGB_8888).
  - `RemoteReceiptAssistant.kt:116`: `createBitmap` tạo thêm bitmap 2048×1536 ≈ **12,6 MB**.
  - Đỉnh bộ nhớ ước tính **khoảng 60 MB** cho mỗi lần phân tích. Con số này **ước tính, chưa đo**.
- **Cách tối ưu:**
  - Dùng `ImageDecoder` + `setTargetSize` (API 28+) để giải mã thẳng ra đúng kích thước. Máy cũ hơn thì chọn `inSampleSize` gần kích thước đích nhất.
  - Kết hợp với A1 (1600 px): giải mã ra khoảng 2000×1500 (≈ 12 MB) hoặc ra thẳng 1600×1200 (≈ 7,7 MB).
- **Đo:** Java/Native heap bằng `dumpsys meminfo` hoặc Memory Profiler trong lúc phân tích, và thời gian `prepareUpload`. Lặp với ảnh 12 MP và ảnh 50 MP nếu máy hỗ trợ.
- **Điểm để nói khi bảo vệ:** đây là lỗi tính `inSampleSize` cụ thể, có số liệu, không phải kỹ thuật quen thuộc nói chung. Cách trình bày này tránh được nhận xét mà Nhóm 8 bị góp ý.

### A3. Mở file ảnh 3 lần

- **Bằng chứng:** `RemoteReceiptAssistant.kt:103` (đọc kích thước), `:107-108` (giải mã), `:110` (đọc EXIF). Mỗi lần gọi `openInputStream` qua `ContentResolver`.
- **Cách tối ưu:** đọc EXIF và kích thước trong cùng một lần mở. Nếu dùng `ImageDecoder` (A2) thì xoay ảnh theo EXIF đã được làm sẵn.
- **Đo:** thời gian `prepareUpload`. Mức lợi có thể nhỏ, kết quả âm cũng ghi lại.

### A4. ML Kit và AI server cùng phân tích một ảnh

- **Bằng chứng:** `TransactionEditorViewModel.kt:650` gọi `receiptAssistant.analyze(...)`, còn `:994` gọi `suggestionEngine.suggest(...)` (ML Kit). Mỗi luồng tự giải mã ảnh.
- **Chưa kiểm tra:** hai luồng chạy song song hay nối tiếp, và có cùng xảy ra với một ảnh không.
- **Cách tối ưu (nếu có trùng):** khi server đang bật và trả về `category_id` thì bỏ ML Kit cho ảnh đó. ML Kit chỉ chạy khi server tắt hoặc lỗi.
- **Đo:** số lần giải mã ảnh, thời gian CPU (Perfetto), pin.

### A5. Gửi ảnh ngay khi vừa chụp

- **Ý tưởng:** bắt đầu gửi ảnh lên phân tích ngay khi chụp xong, trong lúc người dùng còn xem ảnh hay chọn danh mục. Kết quả có sẵn khi họ cần.
- **Chưa kiểm tra:** luồng chụp hiện tại gọi `analyze` vào lúc nào.
- **Đo:** thời gian từ lúc bấm chụp tới lúc thẻ gợi ý hiện ra. App đã có cache LRU theo ảnh, nên kết quả tính trước dùng lại được.
- **Rủi ro:** tốn request cho ảnh người dùng bỏ đi. Cần đếm tỷ lệ này.

### A6. Cache kết quả tổng kết tháng

- **Ý tưởng:** đoạn tổng kết chỉ phụ thuộc vào số liệu tháng. Lưu kết quả theo `(tháng, hash của facts, giọng văn, include_amounts)`, để mở lại màn hình không phải gọi lại.
- **Đo:** số request mỗi phiên, thời gian hiện đoạn tổng kết khi mở lần 2.

### S1. Bớt số token model đọc ảnh phải sinh ra (tác động lớn nhất tới độ trễ)

- **Vì sao:** với LLM, thời gian sinh kết quả gần như tỷ lệ thuận với số token đầu ra. Endpoint hóa đơn cho phép tới `MAX_TOKENS = 4_000` (`receipts.py:23`) và yêu cầu model chép lại từng món.
- **Cách tối ưu:**
  - Rút gọn tên khóa trong JSON schema (ví dụ `unit_price` thành `p`), rồi service đổi lại tên đầy đủ trước khi trả cho app.
  - Bỏ những trường app không dùng.
  - Hóa đơn rất dài thì giới hạn số món, chỉ giữ dòng tổng.
- **Đo:** `usage.completion_tokens` và `latency_ms` trên bộ `eval-data`, so P50/P95 trước và sau.
- **Rủi ro:** việc tự tính lại tổng tiền (`_select_amount`, `receipts.py:142`) dựa vào danh sách món. Bớt món có thể làm mất bước đối chiếu này. Phải chạy `eval_receipts.py`.

### S2. Nhập nhanh: dùng quy tắc trước, chỉ gọi model khi cần

- **Bằng chứng:** `entries.py:3` ghi rõ số tiền và ngày tìm được bằng quy tắc sẽ thắng kết quả model. Nhưng `parse_entry` (`main.py:254`) lần nào cũng gọi model.
- **Cách tối ưu:** nếu quy tắc đã tách được số tiền và ngày, còn danh mục và tài khoản khớp được bằng từ khóa (ví dụ "phở" → Ăn uống, "tiền mặt" → cash), thì trả kết quả ngay mà không gọi model.
- **Đo:**
  - Tỷ lệ câu nhập bỏ qua được model, trên một bộ câu mẫu khoảng 100 câu.
  - P50/P95 độ trễ: hiện khoảng 0,5–1,3 s; khi bỏ qua model chỉ còn vài ms.
  - Độ đúng danh mục so với khi có model.
- **Điểm để nói khi bảo vệ:** đây là quyết định thiết kế nhóm tự làm (khi nào cần model), không phải kỹ thuật có sẵn. Hợp tiêu chí "chiều sâu".

### S3. Prefix caching của vLLM

- **Ý tưởng:** vLLM dùng lại kết quả tính của phần đầu prompt giống nhau giữa các request. Muốn trúng cache thì phần cố định (system prompt, hướng dẫn, danh mục) phải nằm **trước**, phần thay đổi (ảnh, câu người dùng nhập) nằm **sau**.
- **Cần kiểm tra:**
  - Thứ tự message trong `receipts.py` (`build_messages`, dòng 79) và `entries.py`.
  - vm-01 đã bật `--enable-prefix-caching` chưa. Việc này cần người quản lý vm-01.
- **Đo:** thời gian tới token đầu (TTFT) và chỉ số prefix cache hit của vLLM (`/metrics` của vLLM).

### S4. Không giải mã/nén lại ảnh đã đúng kích thước

- **Bằng chứng:** `imaging.py:40-42` luôn giải mã, thu nhỏ rồi nén JPEG lại với chất lượng 90, kể cả khi ảnh đã ≤ 1600 px.
- **Cách tối ưu:** nếu ảnh là JPEG, ≤ `image_max_edge`, không có thông tin xoay EXIF thì dùng luôn bytes gốc. Bỏ được thời gian CPU và một lần nén JPEG làm giảm chất lượng.
- **Đo:** thời gian `normalize()` qua metrics của service.
- **Lưu ý:** vẫn phải giữ kiểm tra định dạng và số pixel tối đa (chống ảnh độc hại).

### S5. Chi phí base64

- `receipts.py:93` gửi ảnh cho vLLM dạng `data:image/jpeg;base64,...`, làm dữ liệu to thêm khoảng 33%. Đây là cách API của vLLM nhận ảnh nên khó bỏ. Mục này **tự giảm theo A1** vì ảnh nhỏ hơn. Chỉ cần ghi lại trong bảng chia chặng (M1).

### H1. Đọc chữ trên máy cho hóa đơn đơn giản (hướng phát triển)

- Dùng ML Kit Text Recognition (chạy trên máy) cùng các quy tắc tách số tiền sẵn có (`vn_numbers.py` chuyển sang Kotlin). Hóa đơn ngắn, rõ chữ thì xử lý ngay trên máy; ảnh khó mới gửi lên server.
- **Lợi ích:** chạy được khi không có mạng, server đỡ tải, không gửi ảnh ra khỏi máy.
- **Đổi lại:** độ chính xác thấp hơn, app to thêm vì có model ML Kit. Đây là việc lớn, nên để ở phần "hướng tiếp theo" của báo cáo.

---

## 3. Đề xuất thứ tự làm

1. **M1:** dựng bảng đo theo từng chặng. Không có bước này thì các mục sau không có số "trước".
2. **A1 + A2** (cùng một hàm `prepareUpload`): đặt sau một cờ `PerfFlags`. Đo số byte, đỉnh heap và thời gian, đồng thời chạy `eval_receipts.py`.
3. **S1:** bớt token đầu ra cho model đọc ảnh. Đo `completion_tokens` và `latency_ms`.
4. **S2:** nhập nhanh dùng quy tắc trước.
5. Các mục còn lại làm nếu còn thời gian. Mục nào đo ra không có lợi thì vẫn ghi lại như kết quả âm, giống N4/N7 ở các đợt trước.

Với mỗi mục khi trình bày, mỗi người trong nhóm cần nói được: *"Em cài đặt kỹ thuật X ở file Y, đo bằng công cụ Z, kết quả trước → sau"* (tiêu chí T7 trong [GOP-Y-GIANG-VIEN.md](GOP-Y-GIANG-VIEN.md) §5.1).
