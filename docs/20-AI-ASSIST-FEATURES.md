# Các tính năng hỗ trợ bằng AI (mở rộng service OCR)

**Trạng thái:** Đề xuất. Mới là ý tưởng và thiết kế sơ bộ, chưa cài đặt.
**Ngày:** 2026-10-16
**Phụ thuộc:** [19-RECEIPT-OCR-SERVICE-DESIGN.md](19-RECEIPT-OCR-SERVICE-DESIGN.md). Cả ba tính năng dưới đây chạy chung **một service AI** với OCR, cùng cơ chế xác thực, bảo mật, quyền riêng tư và vận hành đã mô tả ở tài liệu 19.

## 1. Bối cảnh

Dữ liệu thật trong bản backup ngày 2026-10-15 có 46 ảnh. Gần như không có hóa đơn: phần lớn là đồ ăn, bữa ăn nhóm, đồ uống, đồ vật và màn hình. Với cách người dùng thực sự dùng app, **hiểu nội dung ảnh** và **nhập nhanh** mang lại nhiều giá trị hơn OCR đơn thuần.

Thứ tự ưu tiên đề xuất:

| # | Tính năng | Model | Dữ liệu gửi đi | Công sức | Giá trị |
|---|---|---|---|---|---|
| 1 | Nhận diện ảnh → gợi ý danh mục và ghi chú | `qwen35-27b` (đọc ảnh) | Ảnh, gộp chung request OCR | Thấp | Cao |
| 2 | Câu nói/gõ → giao dịch hoàn chỉnh | `qwen35-4b` (chữ) | Một câu chữ | Trung bình | Cao |
| 3 | Tổng kết tháng bằng lời | `qwen35-4b` (chữ) | Số liệu tổng hợp | Thấp | Trung bình |

Nguyên tắc chung cho cả ba:

- **Chỉ gợi ý, không tự lưu.** Người dùng luôn xác nhận.
- **Mặc định tắt**, bật trong Cài đặt kèm thông báo rõ dữ liệu nào được gửi đi.
- **Không có server thì app vẫn chạy như hiện tại.** Mọi lỗi mạng đều im lặng quay về cách nhập tay.
- **Số tiền luôn do code quyết định hoặc kiểm tra**, không tin con số model tự nghĩ ra.

---

## 2. Tính năng 1: Nhận diện ảnh để gợi ý danh mục và ghi chú

### 2.1. Mô tả

Khi người dùng gắn ảnh vào giao dịch chi, app gửi ảnh **một lần** lên endpoint OCR đã có và nhận về đồng thời:

- số tiền, nếu ảnh là hóa đơn hoặc ảnh chuyển khoản (đúng như tài liệu 19);
- **danh mục phù hợp nhất**, chọn từ danh sách danh mục của chính người dùng;
- **một ghi chú ngắn** mô tả ảnh, ví dụ "Phở bò tái", "Trà sữa trân châu", "Ăn hải sản cùng nhóm bạn".

Ví dụ với ảnh có sẵn trong backup:

| Ảnh | Danh mục gợi ý | Ghi chú gợi ý |
|---|---|---|
| Tô phở | Ăn uống | Phở bò |
| Hộp Milo | Cà phê/đồ uống | Sữa Milo hộp |
| Bàn tiệc hải sản đông người | Ăn uống | Ăn hải sản cùng nhóm |
| Lăn khử mùi Old Spice | Mua sắm | Lăn khử mùi Old Spice |

### 2.2. Lý do chọn

- ML Kit Image Labeling hiện tại chỉ trả nhãn chung chung ("Food", "Tableware"), không phân biệt được cà phê với bữa chính, hay đồ dùng cá nhân với đồ ăn.
- App có nhiều danh mục chi tiết (`FOOD`, `COFFEE`, `SHOPPING`, `CLOTHING`, `FUEL`, `PARKING`, `ELECTRICITY`, `WATER`, `INTERNET`, `PHONE`…) cùng danh mục do người dùng tự tạo. Một model hiểu ngữ cảnh chọn đúng hơn nhiều.
- Công thêm rất ít vì dùng chung request với OCR.

### 2.3. Thay đổi so với tài liệu 19

Tài liệu 19 dùng `category_hint` với vài khóa cố định. Như vậy không đủ cho danh mục tự tạo. Đổi thành:

- **Request** thêm trường `categories`: danh sách `{id, name}` các danh mục **chi** đang hoạt động (không lưu trữ) của người dùng. Chỉ gửi tên danh mục, không gửi dữ liệu tài chính.
- **Schema phía model:** `category_id` là `enum` gồm đúng các id trong danh sách, cộng `null`. Guided decoding của vLLM bảo đảm model không bịa ra id lạ.
- **Response** thêm:

```json
{
  "category_id": "10000000-0000-4000-8000-000000000001",
  "note_suggestion": "Phở bò tái",
  "scene": "food"
}
```

- `scene` là nhãn thô cố định (`food`, `drink`, `group_meal`, `shopping_item`, `receipt`, `transfer`, `screen`, `other`) để ghi log và đo lường, không hiển thị.
- Ảnh không có nội dung rõ (ảnh đen, ảnh bàn phím, ảnh màn hình) thì `category_id = null` và `note_suggestion = null`.

### 2.4. Giao diện và hành vi trong app

- Dùng lại `CategorySuggestionCard` hiện có. Khi service trả kết quả, gợi ý từ server thay gợi ý ML Kit. Khi service không có, ML Kit vẫn chạy như cũ.
- Ghi chú gợi ý hiện thành một chip phía dưới ô ghi chú: "Gợi ý: Phở bò tái · Thêm".
  - Ô ghi chú **trống**: bấm "Thêm" để điền vào.
  - Ô ghi chú **đã có chữ**: bấm "Thêm" để nối vào cuối, không bao giờ ghi đè.
- Người dùng đã tự chọn danh mục thì không đổi danh mục nữa. Quy tắc `categoryWasManuallySelected` trong `TransactionEditorViewModel` vẫn giữ nguyên.
- Cache kết quả theo id ảnh, giống OCR, để không gửi ảnh lại khi vẽ lại giao diện.

### 2.5. Prompt và kiểm tra

- Prompt yêu cầu: ghi chú bằng ngôn ngữ của app (`locale`), tối đa khoảng 40 ký tự, không suy đoán thương hiệu nếu không nhìn thấy rõ, không mô tả người trong ảnh (không nhận xét ngoại hình, tuổi, giới tính).
- Server cắt `note_suggestion` còn tối đa 60 ký tự và loại bỏ xuống dòng.
- Nếu `category_id` không nằm trong danh sách gửi lên, coi như `null`. Guided decoding đã chặn trường hợp này, đây chỉ là lớp kiểm tra thêm.

### 2.6. Nghiệm thu

- Bộ ảnh chuẩn: dùng 46 ảnh trong backup cộng thêm ảnh mới, mỗi ảnh gán nhãn danh mục đúng bằng tay.
- Mục tiêu đề xuất:
  - ≥ 85% đúng danh mục trên ảnh có nội dung rõ;
  - 100% trả `null` với ảnh không có nội dung (ảnh đen, bàn phím);
  - so sánh với ML Kit trên cùng bộ ảnh để chứng minh cải thiện.

---

## 3. Tính năng 2: Câu nói hoặc câu gõ thành giao dịch hoàn chỉnh

### 3.1. Mô tả

Người dùng nói hoặc gõ một câu tự nhiên. App điền sẵn các ô của màn nhập giao dịch.

| Câu nhập | Loại | Số tiền | Danh mục | Tài khoản | Ngày | Ghi chú |
|---|---|---|---|---|---|---|
| "Ăn phở 50 nghìn tiền mặt hôm qua" | Chi | 50.000 | Ăn uống | Tiền mặt | Hôm qua | Phở |
| "Đổ xăng 80k" | Chi | 80.000 | Xăng xe | (mặc định) | Hôm nay | Đổ xăng |
| "Nhận lương 12 triệu vào Vietcombank" | Thu | 12.000.000 | Lương | Vietcombank | Hôm nay | Lương |
| "Trà sữa hai lăm nghìn chiều thứ bảy" | Chi | 25.000 | Cà phê/đồ uống | (mặc định) | Thứ bảy gần nhất | Trà sữa |

### 3.2. Lý do chọn

- App **đã có** nhận giọng nói (`feature/transaction/voice/`), nhưng hiện chỉ đổ chữ vào ô ghi chú. Plan 16 đã ghi rõ việc tách số tiền, tài khoản, ngày, danh mục từ giọng nói đang hoãn. Đây là bước tiếp theo tự nhiên.
- Chỉ gửi **một câu chữ**, không gửi ảnh: nhẹ, nhanh, ít rủi ro riêng tư.
- `qwen35-4b` nhanh hơn bản 27B khoảng 4–6 lần, và được ghi rõ là phù hợp cho tác vụ nhẹ.

### 3.3. Luồng xử lý

```
Người dùng nói/gõ ──► Chữ (nhận giọng nói trên máy, đã có sẵn)
                         │
                         ├──► (1) Bộ tách theo quy tắc trên máy: số tiền, ngày tương đối
                         │
                         └──► (2) Service AI: POST /v1/entries/parse  (nếu đã bật và kết nối được)
                                     │
                                     ▼
                         Gộp kết quả, kiểm tra ──► Điền sẵn màn nhập ──► Người dùng xác nhận, Lưu
```

- **(1) Bộ tách trên máy** viết bằng Kotlin thuần, có unit test. Luôn chạy, kể cả offline:
  - số tiền: "50k", "50 nghìn", "50 ngàn", "1 triệu 2", "1tr2", "hai trăm rưỡi", "1,5 triệu";
  - ngày tương đối: "hôm nay", "hôm qua", "hôm kia", "thứ bảy", "tuần trước";
  - loại: "nhận", "lương", "được cho" là Thu; còn lại mặc định Chi.
- **(2) Service AI** hiểu phần còn lại: danh mục, tài khoản, ghi chú gọn, các câu khó.
- **Gộp kết quả:** số tiền và ngày ưu tiên bộ tách trên máy nếu nó tìm được, vì quy tắc xác định đáng tin hơn. Nếu bộ tách và model ra số tiền khác nhau, điền số của bộ tách và hiện cảnh báo nhỏ.

### 3.4. Endpoint mới: `POST /v1/entries/parse`

Request (JSON):

```json
{
  "text": "Ăn phở 50 nghìn tiền mặt hôm qua",
  "locale": "vi-VN",
  "today": "2026-10-16",
  "timezone": "Asia/Ho_Chi_Minh",
  "categories": [{"id": "…", "name": "Ăn uống", "type": "EXPENSE"}],
  "accounts":   [{"id": "…", "name": "Tiền mặt"}]
}
```

- Chỉ gửi **tên** danh mục và tài khoản, không gửi số dư hay lịch sử giao dịch.
- `today` do app gửi, để server không phụ thuộc giờ của máy chủ khi hiểu "hôm qua".

Response:

```json
{
  "type": "EXPENSE",
  "amount": 50000,
  "category_id": "…",
  "account_id": "…",
  "date": "2026-10-15",
  "note": "Phở",
  "warnings": []
}
```

- `category_id` và `account_id` dùng `enum` theo danh sách gửi lên, giống tính năng 1.
- Trường nào không chắc thì trả `null` để app giữ giá trị mặc định.
- Server kiểm tra thêm:
  - `amount` > 0 và ≤ 1.000.000.000;
  - `date` không được sau `today`;
  - `type` khớp với loại của danh mục đã chọn, nếu không khớp thì bỏ danh mục.

### 3.5. Giao diện

- **Điểm vào:**
  - nút micro trên màn nhập giao dịch, thêm chế độ "Nhập nhanh bằng giọng nói" bên cạnh chế độ đọc ghi chú hiện có;
  - một ô "Nhập nhanh" dạng gõ chữ.
- Sau khi tách xong, các ô được điền sẽ **nhấp nháy nhẹ hoặc có viền** để người dùng biết ô nào do AI điền, và sửa được ngay.
- Không bao giờ tự bấm Lưu.
- Không có server thì vẫn có kết quả từ bộ tách trên máy: thường là số tiền, ngày và loại thu/chi.

### 3.6. Nghiệm thu

- Bộ ít nhất 100 câu mẫu tiếng Việt, gồm câu có dấu và không dấu, viết tắt ("50k", "1tr2"), số bằng chữ ("hai lăm nghìn"), câu thu nhập, câu có tên tài khoản. Mỗi câu có đáp án đúng.
- Mục tiêu đề xuất:
  - ≥ 95% đúng số tiền;
  - ≥ 90% đúng ngày;
  - ≥ 80% đúng danh mục;
  - p95 thời gian ≤ 2 giây với `qwen35-4b`.
- Bộ tách trên máy phải tự đạt ≥ 90% đúng số tiền khi không có server.

---

## 4. Tính năng 3: Tổng kết tháng bằng lời

### 4.1. Mô tả

Màn "Tổng kết tháng" (`feature/recap/`) hiện có thêm một đoạn văn ngắn, ví dụ:

> Tháng 9 bạn chi 5,3 triệu, trong đó ăn uống chiếm 62%. Bạn có 6 bữa ăn nhóm, nhiều hơn tháng 8 hai bữa. Trà sữa xuất hiện 4 lần. Ngày chi nhiều nhất là 27/9 với 980 nghìn.

### 4.2. Lý do chọn

- Rất an toàn về quyền riêng tư: chỉ gửi **số liệu tổng hợp**, không gửi ảnh, không gửi từng giao dịch.
- Công sức thấp: màn tổng kết và các truy vấn thống kê đã có sẵn.
- Làm phần tổng kết sinh động hơn, hợp với tinh thần "nhật ký chi tiêu bằng hình ảnh".

### 4.3. Nguyên tắc chống bịa số

- **App tự tính toàn bộ số liệu** từ Room và gửi lên dưới dạng các "sự kiện" đã tính sẵn.
- Model **chỉ được diễn đạt** các sự kiện đó thành câu, không được tự tính hay thêm số.
- Server kiểm tra: mọi con số xuất hiện trong đoạn văn phải khớp với một giá trị trong danh sách sự kiện (sau khi chuẩn hóa cách viết "5,3 triệu" = 5.308.000 làm tròn). Có số lạ thì bỏ đoạn văn và trả lỗi, app không hiển thị gì.

### 4.4. Endpoint mới: `POST /v1/recaps/narrate`

Request:

```json
{
  "locale": "vi-VN",
  "month": "2026-09",
  "facts": {
    "total_expense": 5308000,
    "total_income": 12000000,
    "top_categories": [{"name": "Ăn uống", "amount": 3290000, "share": 0.62}],
    "transaction_count": 45,
    "photo_count": 46,
    "busiest_day": {"date": "2026-09-27", "amount": 980000},
    "previous_month": {"total_expense": 4600000},
    "frequent_notes": [{"text": "Trà sữa", "count": 4}]
  },
  "tone": "friendly"
}
```

- `frequent_notes` là tùy chọn và **chỉ gửi khi người dùng bật** "Cho phép dùng ghi chú trong tổng kết", vì ghi chú có thể chứa thông tin cá nhân.
- Không gửi tên tài khoản, vị trí hay ảnh.

Response:

```json
{ "text": "Tháng 9 bạn chi 5,3 triệu…", "warnings": [] }
```

### 4.5. Giao diện và quyền riêng tư

- Đoạn văn hiện ở đầu màn tổng kết, kèm nút "Tạo lại" và nút ẩn.
- Lưu cache đoạn văn theo tháng trên máy. Chỉ tạo lại khi dữ liệu tháng thay đổi hoặc người dùng bấm "Tạo lại".
- **Tôn trọng các công tắc chia sẻ hiện có** (`RecapPrivacy`: `ShowAmounts`, `ShowNotes`, `ShowPlaces`):
  - nếu người dùng ẩn số tiền khi chia sẻ, ảnh chia sẻ không chứa đoạn văn có số tiền;
  - có thể yêu cầu server tạo một phiên bản không chứa số (`"include_amounts": false`).
- Tháng chưa có giao dịch thì không gọi server.

### 4.6. Nghiệm thu

- 0 đoạn văn hiển thị chứa con số không có trong `facts`. Đây là điều kiện bắt buộc, có test tự động.
- Đoạn văn dài 2–4 câu, đúng ngôn ngữ của app.
- Thời gian ≤ 3 giây với `qwen35-4b`.

---

## 5. Thay đổi chung cho service AI

| Hạng mục | Nội dung |
|---|---|
| Endpoint | `POST /v1/receipts/extract` (mở rộng: `categories`, `category_id`, `note_suggestion`, `scene`); `POST /v1/entries/parse` (mới); `POST /v1/recaps/narrate` (mới) |
| Model | `qwen35-27b` cho ảnh; `qwen35-4b` cho chữ. Mỗi endpoint cấu hình model riêng qua biến môi trường. |
| Giới hạn song song | Đặt riêng theo model: 27B tối đa 4, 4B tối đa 8 (cấu hình được) |
| Prompt | Mỗi endpoint một file prompt có phiên bản (`receipt_v3`, `entry_v1`, `recap_v1`) |
| Log | Giữ nguyên quy tắc tài liệu 19: không ghi chữ người dùng nhập, ảnh, số tiền hay tên. Chỉ ghi id, thời gian, trạng thái, mã cảnh báo. |
| Bảng vm-01 | Ghi `BillLocket AI service` vào cột "Ứng dụng áp dụng" của cả `qwen35-27b` và `qwen35-4b` |

## 6. Cài đặt trong app

Mục "Trợ lý AI (qua server)" trong Cài đặt, gồm:

- địa chỉ service, token và nút "Kiểm tra kết nối" (dùng chung cho cả ba tính năng và OCR);
- công tắc riêng cho từng tính năng:
  - "Đọc hóa đơn và nhận diện ảnh" (OCR + tính năng 1);
  - "Nhập nhanh bằng câu nói" (tính năng 2);
  - "Tổng kết tháng bằng lời" (tính năng 3);
  - "Cho phép dùng ghi chú trong tổng kết" (con của tính năng 3).
- Mỗi công tắc có dòng mô tả ngắn **dữ liệu nào được gửi đi**.

## 7. Kế hoạch theo giai đoạn

Nối tiếp kế hoạch ở tài liệu 19.

| Giai đoạn | Phạm vi | Điều kiện hoàn thành |
|---|---|---|
| 1 | Service OCR theo tài liệu 19 **cộng tính năng 1** (cùng request) | Đạt mục tiêu OCR và mục tiêu danh mục ở §2.6 |
| 2 | App: OCR + tính năng 1 (thẻ số tiền, danh mục, chip ghi chú, Cài đặt) | Nghiệm thu trên thiết bị; app không đổi hành vi khi tắt hoặc offline |
| 3 | Bộ tách số tiền/ngày trên máy + endpoint `/v1/entries/parse` + giao diện nhập nhanh (tính năng 2) | Đạt mục tiêu ở §3.6, kể cả khi không có server |
| 4 | Endpoint `/v1/recaps/narrate` + đoạn văn trong màn tổng kết (tính năng 3) | Đạt §4.6, đặc biệt là 0 số bịa |

## 8. Câu hỏi mở

1. Tính năng 2 có cần hỗ trợ câu tiếng Anh ngay từ đầu không, hay chỉ tiếng Việt?
2. Tính năng 2 có cho phép tạo **chuyển tiền giữa tài khoản** ("chuyển 2 triệu từ Vietcombank sang MoMo") không, hay chỉ thu/chi?
3. Tính năng 3 có cần tổng kết theo tuần cho widget "weekly recap" không?
4. Có cần ADR riêng cho từng tính năng, hay gộp vào ADR-017 của tài liệu 19 thành một ADR chung "Trợ lý AI qua server nội bộ"?
