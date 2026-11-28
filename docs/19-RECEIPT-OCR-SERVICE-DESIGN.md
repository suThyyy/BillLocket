# Thiết kế service đọc hóa đơn (OCR)

**Trạng thái:** Đề xuất. Mới là bản thiết kế, chưa có phần nào được cài đặt.
**Ngày:** 2026-10-15
**Thay thế:** mục hoãn "Receipt OCR" trong [FUTURE_FEATURES.md](FUTURE_FEATURES.md) và §11 của [16-VOICE-LOCALIZATION-AI-PLAN.md](16-VOICE-LOCALIZATION-AI-PLAN.md), sau khi được chấp thuận thành ADR.

## 1. Mục đích

Người dùng chụp hóa đơn (hoặc ảnh chụp màn hình chuyển khoản ngân hàng hay ví điện tử) và nhận gợi ý số tiền tự động, thay vì phải tự gõ.

Việc đọc hóa đơn chạy trong một service HTTP nội bộ nhỏ, gọi là "service OCR". Service này đứng giữa app Android và máy chủ vLLM của tổ chức. App không bao giờ gọi thẳng vLLM.

## 2. Bối cảnh và bằng chứng

Model ML Kit Image Labeling đang chạy trên máy chỉ trả về nhãn ảnh chung chung, không đọc được chữ (xem ghi chú BL-047 trong plan 16). Máy chủ AI nội bộ `vm-01` đã có sẵn một model đọc được ảnh, phục vụ qua API tương thích OpenAI:

| Model | Cổng | Vai trò ở đây |
|---|---|---|
| `qwen35-27b` (Qwen3.5-27B, BF16, đọc ảnh, ≤4 ảnh/request, 16 request song song) | 8000 | **Model đọc hóa đơn chính** |
| `qwen35-4b` (chỉ xử lý chữ) | 8001 | Chưa dùng ở giai đoạn 1 |
| `bge-m3`, `bge-reranker-v2-m3` | 8002/8003 | Không áp dụng |

Kết quả thử nghiệm nhanh ngày 2026-10-15 (script thử để ngoài repo):

| Thử nghiệm | Cách hỏi | Kết quả | Thời gian |
|---|---|---|---|
| Hóa đơn tiếng Việt tự tạo, cài bẫy (số điện thoại, MST, tiền khách đưa, tiền thối) | "Trả về tổng tiền" | **Đúng** 174.960 đ, tên quán và ngày đúng | 3,5 giây |
| Ảnh đồ ăn thật (không phải hóa đơn) | "Trả về tổng tiền" | `is_receipt=false`, số tiền `null` (không bịa số) | 2,8 giây |
| Hóa đơn hải sản thật, bị cắt mất dòng tổng và mép cột thành tiền | "Trả về tổng tiền" | **Sai**: 1.600.000 (đúng là ≈16.135.100), model tự chấm độ tin cậy 0,95 | 3,0 giây |
| Cùng hóa đơn đó | **Liệt kê từng món + code tự tính** | **Đúng**: đủ 12 dòng, kể cả số lượng thập phân (`2,03`, `4,36`); tổng tự cộng 16.135.100 | 25,9 giây |
| Cùng hóa đơn, bật `enable_thinking=true` | Liệt kê từng món | `content=null` (kết quả không nằm trong `content`) | — |

Các kết luận định hướng cho thiết kế:

1. Hỏi thẳng model "tổng bao nhiêu" là không an toàn. Độ tin cậy model tự chấm không có giá trị.
2. Bắt model liệt kê từng món theo cấu trúc rồi để code tự tính thì cho kết quả đáng tin, và code còn phát hiện được chỗ mâu thuẫn.
3. Tắt chế độ thinking.
4. Hóa đơn dài có thể mất vài chục giây, nên phải xử lý bất đồng bộ, không được chặn người dùng.

## 3. Mục tiêu và ngoài phạm vi

**Mục tiêu**

- Gợi ý `amount` (VND, số nguyên), kèm nguồn rõ ràng (`printed` hoặc `computed`) và cờ `needs_review`.
- Trả thêm các trường tùy chọn: `merchant`, `date`, `category_hint` và `items`.
- Giữ prompt, schema, lựa chọn model và logic kiểm tra ở phía server, để thay đổi mà không cần phát hành lại app.
- Không để API key trong APK.
- App vẫn chạy đầy đủ khi service tắt, không kết nối được hoặc phản hồi chậm.

**Ngoài phạm vi (giai đoạn 1)**

- Không bao giờ tự lưu giao dịch. Mọi giá trị chỉ là gợi ý để người dùng xác nhận.
- Server không lưu ảnh hay chữ đọc được.
- Không lưu danh sách món thành dữ liệu có cấu trúc trong Room. Chỉ cho phép thêm vào ghi chú dạng chữ.
- Không mở ra internet công cộng, không có tài khoản nhiều người dùng, không tính phí.
- Giai đoạn 1 chưa có OCR trên máy làm dự phòng. ML Kit Text Recognition có thể làm ở giai đoạn 3.

## 4. Kiến trúc

```
┌──────────────┐  HTTPS + token thiết bị  ┌──────────────────┐  HTTP nội bộ + key dùng chung  ┌───────────────────────┐
│ App Android  │ ───────────────────────► │ Service OCR      │ ─────────────────────────────► │ vLLM qwen35-27b :8000 │
│ BillLocket   │ ◄─────────────────────── │ (FastAPI, CPU)   │ ◄───────────────────────────── │ vm-01 GPU 0           │
└──────────────┘  JSON gợi ý               └──────────────────┘  JSON (ràng buộc schema)        └───────────────────────┘
```

- **Nền tảng:** Python 3.12 + FastAPI + Uvicorn, dùng `httpx` để gọi vLLM và Pillow để xử lý ảnh. Chọn Python vì script thử đã viết bằng Python, và service chủ yếu làm việc nhận/gửi dữ liệu và nối các bước.
- **Đặt ở đâu:** ngay trên `vm-01` (chỉ dùng CPU, không cần cấp GPU) hoặc một VM bất kỳ trong dải `10.0.1.0/24`, chạy dưới dạng systemd unit `billlocket-ocr.service`.
- **Vị trí code:** chưa quyết (câu hỏi mở 1).

## 5. Hợp đồng API (v1)

### `POST /v1/receipts/extract`

Request: `multipart/form-data`

| Trường | Kiểu | Ghi chú |
|---|---|---|
| `image` | file | JPEG/PNG/WebP, ≤ 8 MB. App nên thu nhỏ trước để cạnh dài ≤ 2048 px. |
| `locale` | string, tùy chọn | `vi-VN` (mặc định) hoặc `en-US`; chỉ ảnh hưởng ngôn ngữ của `category_hint` |
| `kind_hint` | string, tùy chọn | `receipt` hoặc `transfer`; người dùng có thể ép loại tài liệu |

Header: `Authorization: Bearer <token thiết bị>`, `X-Request-Id: <uuid>` (tùy chọn; được trả lại trong response).

Response `200`:

```json
{
  "request_id": "6f1c…",
  "document_kind": "receipt",
  "amount": 16135100,
  "currency": "VND",
  "amount_source": "computed",
  "needs_review": true,
  "warnings": ["TOTAL_NOT_VISIBLE"],
  "merchant": null,
  "date": null,
  "category_hint": "FOOD",
  "items": [
    {"name": "CUA HOÀNG ĐẾ", "quantity": 2.03, "unit_price": 2790000, "line_total": 5663700}
  ],
  "model": "qwen35-27b",
  "latency_ms": 25900
}
```

- `document_kind`: `receipt` (hóa đơn), `transfer` (chuyển khoản) hoặc `other` (khác). Khi là `other` thì `amount` là `null`.
- `amount_source`:
  - `printed`: đọc từ dòng tổng in trên hóa đơn;
  - `computed`: cộng từ các món, có tính giảm giá và phụ phí;
  - `transfer`: số tiền trên ảnh chuyển khoản;
  - `null`: không có số tiền.
- `category_hint` dùng khóa cố định, ánh xạ sang `BuiltInCategoryIds`: `FOOD`, `SHOPPING`, `TRANSPORT`, `HOME` hoặc `OTHER`. Không bao giờ là tên hiển thị đã dịch.
- `warnings` là danh sách mã cố định:
  - `TOTAL_NOT_VISIBLE`: không thấy dòng tổng;
  - `TOTAL_MISMATCH`: dòng tổng lệch với tổng tự cộng;
  - `LINE_MISMATCH`: thành tiền một dòng lệch với SL × đơn giá;
  - `LOW_QUALITY_IMAGE`: ảnh kém chất lượng;
  - `MULTIPLE_TOTALS`: có nhiều dòng tổng;
  - `CURRENCY_NOT_VND`: không phải tiền VND.

Lỗi trả về dạng `{"error": "<CODE>", "message": "…"}`:

| HTTP | Mã | Hành vi của app |
|---|---|---|
| 400 | `INVALID_IMAGE` | Báo "Không đọc được ảnh này" và giữ nhập tay |
| 401 | `UNAUTHORIZED` | Gợi ý kiểm tra Cài đặt; tắt tự chạy cho đến khi sửa |
| 413 | `IMAGE_TOO_LARGE` | Thu nhỏ ảnh thêm và thử lại một lần |
| 429 | `BUSY` (+`Retry-After`) | Không báo gì; không thử lại cho ảnh này |
| 502 / 504 | `UPSTREAM_ERROR` / `UPSTREAM_TIMEOUT` | Không báo gì, quay về nhập tay |

### `GET /healthz`

Trả về `200 {"status":"ok","upstream":"ok|down"}`. App dùng endpoint này cho nút "Kiểm tra kết nối" trong Cài đặt.

## 6. Quy trình xử lý

1. **Kiểm tra và chuẩn hóa ảnh:**
   - kiểm tra định dạng và dung lượng;
   - xoay ảnh theo EXIF, chuyển sang RGB;
   - thu nhỏ để cạnh dài 1600 px, nén lại JPEG chất lượng 90;
   - xóa EXIF, vì GPS không bao giờ được rời khỏi máy, kể cả khi nằm trong ảnh.
2. **Gọi vLLM:** `POST /v1/chat/completions` với:
   - `model=qwen35-27b`, `temperature=0`, `max_tokens≈4000`, `chat_template_kwargs.enable_thinking=false`;
   - một ảnh kèm prompt hướng dẫn bằng tiếng Việt, có đánh phiên bản (ví dụ `prompts/receipt_v2.txt`);
   - `response_format = json_schema` (guided decoding của vLLM).
   - **Schema thô phía model:** `document_kind`, `items[] {name, quantity, unit_price, line_total|null}`, `subtotal|null`, `discounts[] {label, amount}`, `surcharges[] {label, amount}` (VAT, phí phục vụ, tiền tip), `printed_total|null`, `transfer_amount|null`, `merchant|null`, `date|null`, `category_hint`.
   - **Quy tắc prompt đã chứng minh hiệu quả trong lần thử:**
     - "dấu chấm là phân cách hàng nghìn";
     - "số lượng thập phân dùng dấu phẩy";
     - "cột có thể bị cắt ở mép ảnh, khi đó suy ra thành tiền = số lượng × đơn giá";
     - "chỉ điền printed_total khi thực sự thấy dòng tổng";
     - "không bao giờ dùng tiền khách đưa, tiền thối, số điện thoại hay mã số thuế".
3. **Kiểm tra phía server (xác định, có unit test):**
   - Mỗi dòng tính `calc = round(quantity × unit_price)`. Nếu có `line_total` mà lệch quá 1.000 đ thì thêm `LINE_MISMATCH` và tin `calc`.
   - `items_sum = Σ calc`
   - `expected = items_sum − Σ giảm giá + Σ phụ phí`
4. **Chọn số tiền:**

| Trường hợp | `amount` | `amount_source` | `needs_review` |
|---|---|---|---|
| `document_kind = other` | `null` | `null` | — |
| `transfer` có `transfer_amount` | `transfer_amount` | `transfer` | `false` |
| Có `printed_total`, có món, và ∣printed − expected∣ ≤ max(1.000, 0,5%) | `printed_total` | `printed` | `false` |
| Có `printed_total`, lệch với tổng các món | `printed_total` | `printed` | `true` + `TOTAL_MISMATCH` |
| Có `printed_total`, không đọc được món nào | `printed_total` | `printed` | `true` |
| Không có `printed_total`, có món | `expected` | `computed` | `true` + `TOTAL_NOT_VISIBLE` |
| Không có gì dùng được | `null` | `null` | — |

5. **Giới hạn hợp lý:** loại số tiền ≤ 0 hoặc > 1.000.000.000 đ (đặt thành `null` kèm cảnh báo). Làm tròn thành số nguyên VND.

## 7. Vận hành model

- **Số request song song:** service giới hạn tối đa 4 request đang chờ model (cấu hình được), kèm hàng đợi FIFO 16 chỗ. Vượt quá thì trả `429 BUSY`. Mục đích là bảo vệ GPU 0, vốn đang dùng chung với `bge-m3` và reranker, và giữ dưới xa giới hạn 16 request của model.
- **Timeout:** 5 giây cho kết nối, 60 giây chờ model trả lời. Không tự gọi lại khi lỗi, vì mỗi lần chạy model 27B rất tốn tài nguyên.
- **Đổi model:** tên model, base URL và phiên bản prompt nằm trong biến môi trường hoặc file cấu hình. Sau này chuyển sang model khác, hoặc sang đường rẻ hơn (ML Kit OCR lấy chữ → `qwen35-4b`), chỉ cần sửa cấu hình hoặc code phía server.
- **Chế độ thinking:** tắt. Nếu muốn bật thì phải xử lý trước vị trí trả về của phần suy luận, vì lần thử nhận về `content=null`.

## 8. Bảo mật

- **API key của vLLM** chỉ service đọc, từ `/etc/billlocket-ocr/ocr.env`. Không bao giờ nằm trong APK, repo hay log.
- **Xác thực từ app tới service:** mỗi thiết bị hoặc mỗi người thử có một bearer token cố định, liệt kê trong file env. Thu hồi bằng cách xóa token và khởi động lại service. Giai đoạn 1 chưa có tài khoản người dùng.
- **Kênh truyền:** đặt Caddy hoặc nginx phía trước service để chạy HTTPS. Android mặc định không tin CA do người dùng tự cài, nên chọn một trong hai:
  1. dùng tên miền nội bộ với chứng chỉ từ một CA mà thiết bị đã tin sẵn; hoặc
  2. dùng `network_security_config` để chỉ tin một CA nội bộ đóng gói trong app, áp dụng riêng cho tên miền đó.

  Tuyệt đối không mở HTTP thường cho toàn app. Đây là câu hỏi mở 3.
- **Giới hạn:** thân request ≤ 8 MB; từ chối file không phải ảnh; giải mã ảnh bằng Pillow với cơ chế chống "bom giải nén" được bật.
- **Ghi log:** request id, id của token (không ghi token), thời gian xử lý, trạng thái, mã cảnh báo, dung lượng ảnh. **Không bao giờ** ghi nội dung ảnh, chữ đọc được, số tiền hay tên quán.

## 9. Quyền riêng tư

Tính năng này gửi ảnh ra khỏi thiết bị, tức là đi ngược ADR-003 (offline-first) và mục hoãn "phân tích bằng AI tạo sinh từ xa". Vì vậy:

- **Mặc định tắt.** Người dùng bật trong Cài đặt, kèm thông báo rõ ràng: "Ảnh hóa đơn sẽ được gửi tới <máy chủ> để đọc số tiền. Ảnh không được lưu lại."
- Chỉ chạy với ảnh người dùng gắn vào giao dịch **chi**, và chỉ khi đã bật.
- Server không giữ lại gì: ảnh xử lý trong bộ nhớ rồi bỏ, không có cache trên đĩa.
- EXIF, kể cả GPS, được xóa trên thiết bị trước khi gửi và xóa thêm một lần nữa trên server.
- Tính năng chỉ chạy trong mạng nội bộ hoặc qua VPN. Khi không kết nối được server, màn nhập giao dịch hoạt động y hệt hiện tại.
- Phải có một ADR mới (`ADR-017 Optional server-side receipt extraction`) ghi lại quyết định này trước khi cài đặt.

## 10. Tích hợp vào app Android (cho giai đoạn cài đặt sau)

Làm theo mẫu gợi ý danh mục đang có trong `feature/transaction/ai/`.

| Đang có | Thêm mới |
|---|---|
| `ImageCategorySuggestionEngine` | `ReceiptExtractionPort` (port tầng domain, trả về `Outcome<ReceiptSuggestion>`) |
| `AndroidMlKitImageCategorySuggestionEngine` | `RemoteReceiptExtractionClient` (client OkHttp/Ktor, port không chứa kiểu dữ liệu Android) |
| `CategorySuggestionState` | `AmountSuggestionState` (`NotRequested`, `Running`, `Suggested`, `Applied`, `Dismissed`, `Unavailable`) |
| `CategorySuggestionCard` | `AmountSuggestionCard`: "Đọc từ hóa đơn: 16.135.100 đ · Áp dụng / Bỏ qua", thêm dòng "Kiểm tra lại — không thấy dòng tổng" khi `needs_review` |
| `checkAndTriggerAnalysis()` | gọi thêm việc đọc hóa đơn cho ảnh đầu tiên của bản nháp giao dịch chi |

Quy tắc:

- Nếu ô số tiền **trống và chưa ai chạm vào**, gợi ý được phép tự điền, có đánh dấu rõ "từ hóa đơn". Nếu người dùng đã gõ gì đó, app chỉ hiện thẻ gợi ý, không bao giờ ghi đè.
- `category_hint` chỉ áp dụng khi người dùng chưa chọn danh mục. Không được "giành" với gợi ý ML Kit: khi có cả hai, gợi ý từ hóa đơn được ưu tiên.
- `date` và `merchant` chỉ hiện dưới dạng gợi ý. Ngày vẫn phải qua quy tắc "không được là ngày tương lai".
- `merchant` và `items` có thể đưa vào thao tác "Thêm vào ghi chú". Danh sách món không bao giờ được lưu thành dữ liệu có cấu trúc.
- Kết quả được cache theo id ảnh trong bản nháp, để vẽ lại giao diện, app bị hệ thống tắt hay đổi thứ tự ảnh không làm gửi ảnh lên lần nữa.
- Cài đặt có thêm mục "Đọc hóa đơn (qua server)" gồm: công tắc bật/tắt, địa chỉ service, token, và nút "Kiểm tra kết nối" gọi `/healthz`. Token được lưu bằng `EncryptedSharedPreferences` hoặc preference được bọc bằng Keystore.
- Sao lưu/xuất dữ liệu không chứa token.

## 11. Triển khai và vận hành

- systemd unit `billlocket-ocr.service` (`After=network-online.target`), chạy dưới user không phải root, đọc biến môi trường từ `/etc/billlocket-ocr/ocr.env`.
- Các khóa cấu hình: `OCR_UPSTREAM_BASE_URL`, `OCR_UPSTREAM_API_KEY`, `OCR_MODEL`, `OCR_PROMPT_VERSION`, `OCR_DEVICE_TOKENS`, `OCR_MAX_INFLIGHT`, `OCR_QUEUE_SIZE`, `OCR_UPSTREAM_TIMEOUT_S`.
- `/metrics` (Prometheus): số request theo trạng thái, phân bố thời gian xử lý, lỗi từ model, độ dài hàng đợi, số lần xuất hiện từng mã cảnh báo.
- Thêm vào cột "Ứng dụng áp dụng" của `qwen35-27b` trong bảng quản lý GPU/model vm-01: `BillLocket OCR service`.

## 12. Kiểm thử và nghiệm thu

- **Unit test (không cần mạng):** quy tắc chọn số tiền (§6.4), cách đọc số, ngưỡng sai lệch cho phép và giới hạn hợp lý, dùng các file JSON kết quả model đã ghi lại.
- **Contract test:** dùng test client của FastAPI với model giả lập, phủ hết các mã lỗi ở §5.
- **Bộ ảnh chuẩn:** ít nhất 30 ảnh thật, đã che thông tin cá nhân, lưu ngoài repo công khai. Nên gồm:
  - hóa đơn quán ăn: in thường hoặc in nhiệt, bị phai, nhăn, bị cắt như mẫu ngày 2026-10-15;
  - hóa đơn siêu thị có VAT và giảm giá;
  - ảnh chụp màn hình chuyển khoản ngân hàng và MoMo/ZaloPay;
  - ảnh không phải hóa đơn.

  Mỗi ảnh có số tiền đúng gán nhãn tay. Một script chạy cả bộ và báo cáo các chỉ số bên dưới.
- **Mục tiêu nghiệm thu giai đoạn 1 (đề xuất):**
  - ≥ 90% đúng chính xác số tiền với hóa đơn rõ và ảnh chuyển khoản;
  - ≥ 75% với hóa đơn khó;
  - 0 trường hợp trả số tiền với ảnh không phải hóa đơn;
  - mọi số tiền sai đều phải có `needs_review=true` hoặc kèm cảnh báo;
  - p95 thời gian xử lý ≤ 15 giây với hóa đơn thông thường.

## 13. Câu hỏi mở

1. Vị trí code: thư mục `server/ocr-service/` trong repo này, hay một repo riêng?
2. Gửi ảnh hóa đơn lên `vm-01` có được phép theo quy định dữ liệu của trường/tổ chức không? Phải trả lời trước khi viết ADR-017.
3. HTTPS: dùng tên miền nội bộ và CA nào mà thiết bị thử nghiệm tin được?
4. Ai cấp và đổi token cho thiết bị?
5. Giai đoạn 3 có thêm đường nhanh, rẻ hơn (ML Kit Text Recognition trên máy + `qwen35-4b`) và chỉ dùng model đọc ảnh 27B khi đường nhanh không đủ không?

## 14. Kế hoạch theo giai đoạn

| Giai đoạn | Phạm vi | Điều kiện hoàn thành |
|---|---|---|
| 0 | Chấp thuận thiết kế này và ADR-017; trả lời câu hỏi mở 1–3 | Các quyết định đã được ghi lại |
| 1 | Service OCR: endpoint, quy trình xử lý, kiểm tra, xác thực, health, metrics, triển khai systemd; script đánh giá trên bộ ảnh chuẩn | Unit test và contract test đều qua; đạt mục tiêu trên bộ ảnh chuẩn |
| 2 | App Android: port, client, Cài đặt, thẻ gợi ý, nối vào màn nhập, bản dịch vi/en, test | Nghiệm thu trên thiết bị trong mạng nội bộ; app không đổi hành vi khi offline hoặc tắt tính năng |
| 3 (tùy chọn) | Đường OCR nhanh trên máy, tinh chỉnh cho ảnh chuyển khoản, hỗ trợ đưa món vào ghi chú | Đo được cải thiện về tốc độ hoặc độ chính xác |
