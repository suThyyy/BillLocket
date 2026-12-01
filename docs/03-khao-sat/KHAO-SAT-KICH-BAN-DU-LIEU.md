# Khảo sát lại: bộ dữ liệu thử và kịch bản demo trước/sau (29/11/2026)

Tài liệu này trả lời hai câu hỏi của nhóm:

1. Bộ dữ liệu 1k / 10k / 50k giao dịch có hợp với cách một người dùng thật dùng app nhiều năm không?
2. Demo "app trước và sau tối ưu" như Nhóm 2 thì làm thế nào với BillLocket?

Kết luận dẫn tới các điều chỉnh trong [HUONG-DAN-DO.md](../04-do-luong/HUONG-DAN-DO.md) và [BAO-CAO.md](../01-bao-cao/BAO-CAO.md).

## 1. BillLocket là app offline: mọi chi phí nằm trên máy người dùng

DeliveryFood (Nhóm 2) có server, nên có thể phân trang ở API và đẩy việc resize ảnh cho CDN. BillLocket thì không có server:

| Tài nguyên | Ai trả chi phí khi lịch sử dài ra | Kỹ thuật liên quan trong đề tài |
| --- | --- | --- |
| CPU, luồng chính | Máy người dùng: lọc, sắp xếp, tổng hợp bằng Kotlin trên cả bảng | Đẩy tổng hợp xuống SQL, index, FTS4 |
| RAM (heap) | Máy người dùng: nạp toàn bộ `TransactionWithImages` vào bộ nhớ | Keyset + `LIMIT`, Paging 3 |
| Truy vấn lại khi ghi | Máy người dùng: Room phát lại cả bảng sau mỗi lần thêm giao dịch | `distinctUntilChanged`, truy vấn hẹp theo tháng |
| Bộ nhớ trong (storage) | Máy người dùng: DB, chỉ mục FTS, **file ảnh gốc** | *Ngoài phạm vi tối ưu, nhưng cần đo* (mục 3) |
| Khởi động | Máy người dùng: Home chờ truy vấn đầu tiên | Lazy init, R8, Baseline Profile |

Phân trang ở đây là phân trang **trên SQLite cục bộ**, không phải phân trang API. Lý do dùng keyset thay vì OFFSET cũng nằm ở đây: OFFSET buộc SQLite duyệt bỏ qua các dòng phía trước, trên chính CPU của điện thoại.

## 2. Mô hình người dùng: lịch sử dài ra theo năm, không phải mỗi tháng thật nhiều

### 2.1. Một người ghi bao nhiêu giao dịch mỗi ngày

Không tìm được số liệu công khai cho Việt Nam. Số tham chiếu gần nhất:

- Khảo sát Atlanta Fed 2024 (Mỹ): khoảng **48 lần thanh toán mỗi người mỗi tháng**, gộp mọi hình thức (tiền mặt, thẻ, chuyển khoản), tức khoảng **1,6 lần/ngày**.
- Người Việt chi nhiều khoản nhỏ bằng tiền mặt hoặc QR (gửi xe, cà phê, ăn sáng), nên người **ghi chép kỹ** có thể lên 8–10 khoản/ngày.

Nhóm dùng hai mức:

| Hồ sơ | Giao dịch/ngày | Giao dịch/tháng | Giao dịch/năm |
| --- | --- | --- | --- |
| Phổ thông | ~3 | ~85 | ~1.000 |
| Ghi chép kỹ (nhóm mục tiêu của đề tài) | ~9 | ~280 | ~3.300 |

### 2.2. Bộ dữ liệu hiện tại

Cách sinh trong `PerfDatasetGenerator.defaultMonths`: rải đều giao dịch theo thời gian, tức là **không** dồn 50k vào một tháng.

| Bộ | Giao dịch | Số tháng | Giao dịch/tháng | Giao dịch/ngày | Đánh giá |
| --- | --- | --- | --- | --- | --- |
| D1 | 1.000 | 12 | 83 | 2,8 | Hợp lý: người phổ thông, 1 năm |
| D2 | 10.000 | 36 | 278 | 9,1 | Hợp lý: người ghi kỹ, 3 năm |
| D3 | 50.000 | 60 | **833** | **27,8** | **Không hợp lý** cho cá nhân: 28 khoản/ngày suốt 5 năm |

D3 hiện tại sai ở hai chỗ:

1. **Nghe vô lý khi thuyết trình.** Thầy hỏi "ai ghi 28 khoản một ngày?" là bài mất điểm.
2. **Làm phồng chi phí các màn theo tháng.** Home (lịch tháng), Insights và Map chỉ đọc dữ liệu một tháng. Ở D3 mỗi tháng có 833 dòng, gấp 3 lần thực tế. Ví dụ, số `observeCalendar` ở D3 (28,35 → 7,39 ms) đang đo trên một tháng dày bất thường.

### 2.3. Đề xuất: giữ mật độ cố định, tăng số năm

Giữ mật độ **~280 giao dịch/tháng** (người ghi kỹ), chỉ kéo dài lịch sử:

| Bộ | Giao dịch | Số tháng | Ý nghĩa khi trình bày | Ảnh (30% giao dịch có 1–3 ảnh) |
| --- | --- | --- | --- | --- |
| D1 | 1.000 | 12 | Người phổ thông, năm đầu (giữ nguyên) | ~600 |
| D2 | 10.000 | 36 | Người ghi kỹ, **3 năm** (mốc chính) | ~6.000 |
| D2b (mới) | 20.000 | 72 | Người ghi kỹ, **6 năm** | ~12.000 |
| D3 | 50.000 | 180 | **Giới hạn trên / kiểm thử chịu tải**: 15 năm ghi kỹ. Chỉ dùng để chứng minh xu hướng theo quy mô, không gọi là "người dùng điển hình" | ~30.000 |

Cách nói trên slide: *"Mỗi tháng người dùng vẫn chỉ ghi ~280 khoản. Cái tăng lên là **số năm lịch sử**. Bản cũ chậm dần theo số năm, bản mới thì không."*

Thay đổi mã cần làm, tác động nhỏ:
- `PerfSeedSpec.defaultMonths`: đổi thành `months = ceil(count / 280)`, giữ D1 = 12 tháng.
- Tăng `VERSION` lên 2 để dữ liệu cũ bị sinh lại.
- Các script đo nhận thêm `-Count 20000`.

Số emulator đã có vẫn dùng được cho các phép đo **chỉ phụ thuộc tổng N** (`page(all)`, search, widget fallback). Số theo tháng (calendar, Insights, Map) ở D3 phải đo lại.

### 2.4. Màn nào chậm theo số năm, màn nào theo mật độ tháng

Đây là điểm mấu chốt cho câu chuyện "dùng lâu năm":

| Thao tác của người dùng lâu năm | Bản cũ phụ thuộc vào | Bản mới phụ thuộc vào | Hệ quả |
| --- | --- | --- | --- |
| Tìm lại hóa đơn cũ ("tiền điện") | **Tổng lịch sử N**: `String.contains` trên cả bảng | Số kết quả khớp: FTS4 + trang 50 | Bản cũ chậm dần theo năm (Hình 1.3: vẫn đang tải sau 7 s ở D3) |
| Mở danh sách giao dịch / lịch sử | **N**: `page()` nạp cả bảng rồi lọc | Kích thước trang: keyset `LIMIT 51` | 90 ms → 5,1 s theo N, so với ~8 ms cố định |
| Widget ảnh mới nhất, sau khi thêm giao dịch | **N**: `latestFallback` quét từ ngày 0 | O(log N): index | 4,1 s ở 50k, so với 0,6 ms |
| Mở Home tháng hiện tại | Mật độ tháng (đã giới hạn theo tháng) **+ phát lại khi ghi bất kỳ đâu** | Mật độ tháng, chỉ phát khi tháng đó đổi | Chi phí mỗi lần nhỏ, nhưng lặp lại theo số lần ghi |
| Mở app buổi sáng | Truy vấn đầu tiên của Home + khởi tạo đồng bộ | Như trái, trừ phần đã trì hoãn | Cần đo theo N (thí nghiệm C1) |

## 3. Điều chỉ app offline mới gặp: dung lượng ảnh

Ảnh được chuẩn hóa khi nhập (`MediaCompressionPolicy`): cạnh dài tối đa 2560 px, JPEG chất lượng 88, tối đa 4 MB. Một ảnh hóa đơn chụp thật cỡ này thường khoảng ~1 MB (**ước tính, cần đo**).

| Bộ | Số ảnh | Dung lượng ảnh ước tính |
| --- | --- | --- |
| D2 (3 năm) | ~6.000 | ~6 GB |
| D2b (6 năm) | ~12.000 | ~12 GB |
| D3 (15 năm) | ~30.000 | ~30 GB |

Hệ quả:

1. **Bộ dữ liệu thử đang che chi phí này.** `PerfDatasetGenerator` dùng hard link từ 12 ảnh mẫu, nên ổ đĩa gần như không tốn thêm. Báo cáo đã ghi điều này ở §4.4, nhưng chưa nói ra hệ quả thực tế.
2. **Với người dùng thật, bộ nhớ trong cạn trước khi truy vấn chậm.** Đây là lý do mạnh để gọi D3 là giới hạn trên, không phải trường hợp điển hình.
3. **Sao lưu và khôi phục** (`AndroidPortableBackup`) phải xử lý toàn bộ số ảnh đó, chi phí tăng theo số năm.

Đề xuất xử lý:
- Ghi rõ điều này trong mục "bức tranh tổng thể" và mục hạn chế: tối ưu dung lượng ảnh là ngoài phạm vi, kèm lý do.
- Đo thực tế: chụp 10 ảnh hóa đơn qua app trên máy thật, đo kích thước trong `filesDir/media/images`, thay số ước tính ở trên.
- Đưa vào hướng phát triển: lưu thêm thumbnail nhỏ, đặt hạn mức dung lượng, nén lại ảnh cũ.

## 4. Kịch bản demo trước/sau

### 4.1. So sánh các cách

| Cách | Mô tả | Ưu | Nhược |
| --- | --- | --- | --- |
| Hai nhánh, cài lại (Nhóm 2) | Build bản chưa tối ưu, cài, demo; checkout, build bản tối ưu, cài lại | Ai cũng hiểu | Tốn thời gian; thầy đã phải nhắc "demo nhanh" |
| Một bản cài, bật/tắt cờ (hiện có) | `PerfControlActivity` đổi `PerfFlags` | Nhanh, cùng dữ liệu | Không bao được R8, Baseline Profile. Khán giả không thấy hai bản chạy cạnh nhau |
| **Hai app cài song song** (đề xuất) | "BillLocket – Trước" và "BillLocket – Sau" trên cùng một điện thoại, seed **cùng** bộ dữ liệu D2b (seed 42, giống nhau từng dòng) | Giống Nhóm 2 nhưng không phải cài lại; bao được cả R8 và Baseline Profile; mở xen kẽ trong vài giây | Phải thêm một biến thể build (mục 4.2) |

### 4.2. Cách dựng hai app song song

- **Biến thể `before`:**
  - `initWith(benchmark)`, `applicationIdSuffix = ".before"`, tên app "BillLocket – Trước".
  - `isMinifyEnabled = false`.
  - `PerfFlags` mặc định **tắt** hết (qua `BuildConfig`).
  - Sau khi cài, xóa profile bằng `adb shell cmd package compile -m verify -f com.billlocket.app.before`.
- **Biến thể `after`:** bản `benchmark` hiện tại, R8 bật, có Baseline Profile, `PerfFlags` mặc định bật.
- Cả hai seed D2b bằng `PerfSeedActivity` trước buổi báo cáo. Đây là thao tác **một lần**, mất vài giây.
- Thêm **ô số ở góc màn hình** cho cả hai bản: thời gian truy vấn gần nhất (ms), số lần phát lại `Flow` (lấy từ `PerfCounters`). Nhờ đó khán giả thấy con số, không chỉ "trông có vẻ nhanh hơn".

### 4.3. Kịch bản: kể bằng câu chuyện người dùng 6 năm (D2b, 20.000 giao dịch)

Mỗi đoạn mở bằng một câu theo khung "**vấn đề – công cụ – kỳ vọng**", rồi làm cùng một thao tác trên bản Trước, sau đó bản Sau.

| # | Câu chuyện | Vấn đề | Công cụ | Thao tác | Kỳ vọng |
| --- | --- | --- | --- | --- | --- |
| 1 (1:00) | "Sáng mở app" | Khởi động lạnh | Ô số, hoặc video Macrobenchmark quay sẵn | Vuốt tắt hẳn app, mở lại | Bản Sau hiện Home nhanh hơn (chỉ giữ đoạn này nếu số máy thật khác biệt rõ) |
| 2 (1:30) | "Tìm lại hóa đơn tiền điện năm ngoái" | Tìm kiếm quét cả lịch sử | Ô số (ms) | Gõ "tien dien" (không dấu) | Bản Trước quay vòng vài giây, có thể không ra kết quả không dấu; bản Sau ra ngay, tìm được cả khi không dấu |
| 3 (1:00) | "Lướt lịch sử về các năm trước" | Nạp cả bảng vào RAM | Ô số + Memory Profiler (heap) | Mở danh sách, cuộn nhanh | Bản Trước heap tăng mạnh, khựng lúc mở; bản Sau tải theo trang, heap phẳng |
| 4 (1:00) | "Ghi thêm ly cà phê" | Một lần ghi làm Home, widget tính lại | Ô số (số lần phát lại) | Thêm 1 giao dịch | Bản Trước đếm phát lại tăng nhiều; bản Sau chỉ tăng ở luồng liên quan |
| 5 (0:30, tùy chọn) | "Vì sao nhanh" | — | Ảnh chụp `EXPLAIN QUERY PLAN` | Chiếu 2 dòng | Trước: `USE TEMP B-TREE FOR ORDER BY` (phải sắp xếp tạm) → Sau: đi thẳng theo index `(occurred_at, id)`, hết TEMP B-TREE (Bảng 3.2) |

- Tổng khoảng 5 phút.
- **Quay video dự phòng** cả 5 đoạn trên máy thật.
- **Mỗi thành viên phải tự chạy được** kịch bản này.

## 5. Việc cần làm sau khảo sát

1. Đổi `defaultMonths` theo mật độ 280/tháng, tăng `VERSION`, thêm D2b vào script đo và [HUONG-DAN-DO.md](../04-do-luong/HUONG-DAN-DO.md).
2. Thêm biến thể `before` và ô số trên màn hình.
3. Đo kích thước ảnh thật (10 ảnh chụp qua app).
4. Sửa báo cáo:
   - Bảng 4.2: thêm cột giao dịch/ngày và hồ sơ người dùng.
   - Đổi nhãn D3 thành "giới hạn trên".
   - §1.1: thêm ý "offline: chi phí nằm trên máy".
   - §4.4: thêm hạn chế về dung lượng ảnh.
   - Bỏ cách nói "50.000 giao dịch" như thể đó là người dùng điển hình.
5. Đo lại trên máy thật theo bộ dữ liệu mới (P1 trong kế hoạch).

## Nguồn

- Atlanta Fed, *2024 Survey and Diary of Consumer Payment Choice*: https://www.atlantafed.org/banking-and-payments/consumer-payments/survey-and-diary-of-consumer-payment-choice/2024-survey-and-diary
- Federal Reserve, *National Payment Volumes, Top-Line Data (CY 2015–24)*: https://www.federalreserve.gov/paymentsystems/frps_cy2015_24_topline.htm
