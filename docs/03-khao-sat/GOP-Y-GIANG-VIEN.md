# Góp ý của giảng viên (buổi báo cáo 20/11/2026) và cách áp dụng cho BillLocket

Nguồn: bản chép lời tự động của bản ghi Teams "Cuộc họp-20261120_195452" (kênh General, lớp L03 Tối ưu phần mềm di động), giảng viên **ThS. Lê Bá Cường**. Bản chép lời do máy tạo nên có lỗi nhận dạng; nội dung dưới đây là **diễn giải lại ý chính**, có ghi mốc thời gian để nhóm mở bản ghi kiểm tra. Không lưu bản chép lời vào repo.

## 1. Nhận xét cho Nhóm 2 (tối ưu giao diện và đồ họa, DeliveryFood) — mốc 00:59:27

Đánh giá chung: nội dung tìm hiểu **tương đối cụ thể, chi tiết, đầy đủ**; thực nghiệm **thể hiện khá rõ**; chuẩn bị **khá tốt**. Thầy góp ý 3 điểm:

| # | Góp ý | Ý chính |
| --- | --- | --- |
| G1 | **Vẽ bức tranh tổng thể trước khi đi vào chi tiết** | Trước phần chi tiết phải có một slide (và một mục trong báo cáo) khái quát: bài toán này trên các nền tảng hiện nay ra sao, có những nhóm kỹ thuật nào; rồi chỉ rõ nhóm tập trung vào phần nào trong bức tranh đó. Người nghe mới thấy bối cảnh và đóng góp của nhóm. Thầy nói áp dụng cho cả báo cáo đồ án sau này. |
| G2 | **Thực nghiệm phải có bộ test, đo lặp và vẽ đồ thị** | Không chỉ chạy ứng dụng rồi đo một lần ("nhỡ lần đấy nó thế, lần khác lại không"). Cần bộ test để đánh giá, tính mức cải thiện bao nhiêu phần trăm so với trước, và vẽ đồ thị thể hiện mức giảm/tăng. |
| G3 | **Trình bày gọn hơn** | Phần trình bày của Nhóm 2 kéo dài khoảng 41 phút (00:01 → 00:42); thầy nhắc "demo nhanh, tập trung vào nội dung chính" (00:42:37), hỏi lại "demo cho những vấn đề gì" (00:43:28) và "đang dùng công cụ gì" (00:49:23), rồi yêu cầu "trình bày hết một lượt". |

## 2. Nhận xét cho các nhóm khác nhưng áp dụng trực tiếp cho BillLocket

**Nhóm 8 — tối ưu bộ nhớ ảnh/bitmap trên thư viện ảnh Android (01:21:50 → 01:30:40):**

- Nội dung **sơ sài, thiếu chiều sâu**; chủ đề và kịch bản thực nghiệm **giống các project khóa trước**; cần "đào sâu", có điểm khác biệt.
- Thầy **hỏi trực tiếp từng thành viên** về kỹ thuật cụ thể (cơ chế cache dùng gì, ảnh nào nằm trong RAM, khi nào loại bỏ, **thuật toán LRU hoạt động thế nào**). Thành viên không trả lời được thì **cả nhóm bị đánh giá chung**: không có chuyện chia mỗi người một phần rồi "bạn kia không làm".

**Nhóm 3 — giảm dung lượng APK và phân phối tính năng động (01:41:01 → 01:54:18):**

- Thầy **không thấy giá trị** của việc chỉ giảm kích thước file cài đặt: ứng dụng chỉ tải một lần, giảm dung lượng **không làm ứng dụng chạy nhanh hơn hay tốt hơn**; cần đặt tình huống "tôi là developer, nghe xong tôi dùng được gì".
- Hỏi cơ chế: R8 cắt mã của thư viện **không có mã nguồn** như thế nào, dựa vào đâu để biết chỉ dùng 1–2 hàm. Thầy cho rằng công cụ build **đã tự tối ưu phần này**, nhóm không đóng góp gì thêm.
- Phạm vi bài toán **quá nhỏ**; cần đóng góp theo **chiều rộng** (các vấn đề liên quan) và **chiều sâu** (triển khai, nâng cấp gì so với cách cũ).

**Chung cho cả lớp (01:56:41):** phải dự các buổi báo cáo của nhóm khác để rút kinh nghiệm.

## 3. Đối chiếu với BillLocket và việc cần làm

| Góp ý | Hiện trạng BillLocket | Việc cần làm | Trạng thái |
| --- | --- | --- | --- |
| G1 Bức tranh tổng thể | Báo cáo đi thẳng vào 4 nhóm kỹ thuật | Thêm mục 1.3 "Bức tranh tổng thể": 7 mảng hiệu năng di động (khởi động, dựng hình, bộ nhớ, dữ liệu/IO, mạng, năng lượng, kích thước) → kỹ thuật tiêu biểu → mảng nhóm chọn (dữ liệu cục bộ khi N lớn + khởi động) và lý do; có sơ đồ. Slide thứ 2 dùng đúng sơ đồ này | Làm trong báo cáo |
| G2 Bộ test, đo lặp, đồ thị | Đã có: Macrobenchmark lặp nhiều lần (trung vị, P90), S8 2 lượt làm nóng + 7 lượt đo, test tương đương kết quả (`PageParityTest`, `CalendarFlowTest`), `PerfFlags` bật/tắt trong cùng bản build | Nói rõ "bộ test" trong báo cáo và slide; thêm **đồ thị**: thời gian `page()` theo N (cũ tăng tuyến tính, mới phẳng), Bảng B dạng cột lũy tiến, Paging theo số trang | Làm trong báo cáo |
| G3 Trình bày gọn | — | Slide ≤ 15 phút; demo ≤ 5 phút, mỗi demo nói trước "vấn đề gì – công cụ gì – kỳ vọng gì"; dùng `PerfControlActivity` bật/tắt ngay trên một bản cài thay vì cài 2 bản | Khi làm slide |
| Nhóm 3: giá trị của R8 | Báo cáo đang nhấn mạnh APK −21,7% | **Đổi trọng tâm**: R8 trong đề tài là kỹ thuật khởi động (ít lớp/method phải nạp và xác minh, inline, gộp 1 DEX), đo bằng TTID/TTFD (bước R1 → R2 của Bảng B); kích thước APK chỉ là số phụ. Giải thích cơ chế: R8 làm việc trên bytecode (`.class`/`.dex` trong JAR/AAR) nên cắt được thư viện không có mã nguồn; phân tích khả năng tới được (reachability) từ các điểm vào (Activity/Service/Receiver trong manifest + keep rule); thứ dùng reflection (Room, WorkManager, Glance) phải giữ bằng keep rule. AGP mặc định **không** bật R8 cho release (`isMinifyEnabled = false` — đúng như BillLocket trước đây), nên đây là quyết định có rủi ro cần kiểm thử, không phải "tự động có sẵn" | Làm trong báo cáo |
| Nhóm 8: chiều sâu, khác biệt | Đã có nhiều điểm riêng | Nêu rõ trong mục "Đóng góp" những điểm không phải "làm lại project cũ": chuẩn hóa tiếng Việt không dấu cho FTS4; `PagingSource` keyset tự viết; bộ đếm phát lại `Flow`; bằng chứng `EXPLAIN QUERY PLAN`; thí nghiệm N7 cho kết quả âm (không làm bảng tính sẵn); phát hiện strong skipping làm N4 gần như vô tác dụng; đo theo quy mô 1k/10k/50k | Làm trong báo cáo |
| Nhóm 8: ai cũng phải trả lời được | — | Soạn `docs/02-thuyet-trinh/HOI-DAP-VAN-DAP.md`: câu hỏi dự kiến + đáp án ngắn cho từng kỹ thuật (B-tree, keyset vs OFFSET, FTS chỉ mục đảo, Room InvalidationTracker, `distinctUntilChanged`, LRU cache của Coil, R8 tree shaking, ART/dex2oat và Baseline Profile, Paging 3, strong skipping, Macrobenchmark đo thế nào). **Mỗi thành viên đọc hết**, không chỉ phần mình | Làm |
| Nhóm 3: phạm vi đủ rộng và sâu | 4 nhóm kỹ thuật, 3 mức dữ liệu | Giữ nguyên; trong mục bức tranh tổng thể nói rõ những mảng **không** làm (đồ họa/overdraw, mạng, năng lượng) và vì sao | Làm trong báo cáo |
