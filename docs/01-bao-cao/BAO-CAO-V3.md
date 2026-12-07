## MỤC LỤC

## BẢNG KÝ HIỆU

| Ký hiệu | Chữ viết đầy đủ / Ý nghĩa |
| --- | --- |
| ANR | Application Not Responding, ứng dụng không phản hồi |
| ART | Android Runtime, môi trường thực thi ứng dụng Android |
| AOT / JIT | Biên dịch trước khi chạy / biên dịch trong lúc chạy |
| APK | Android Package, tệp cài đặt ứng dụng Android |
| DEX | Dalvik Executable, tệp mã bytecode của ứng dụng Android |
| EQP | EXPLAIN QUERY PLAN, lệnh xem kế hoạch thực thi truy vấn của SQLite |
| ETag | Entity Tag, mã phiên bản của dữ liệu do máy chủ trả về |
| FCM | Firebase Cloud Messaging, dịch vụ thông báo đẩy của Google |
| FTS4 | Full-Text Search phiên bản 4, phần mở rộng tìm kiếm toàn văn của SQLite |
| GPS | Global Positioning System, hệ thống định vị toàn cầu |
| KPI | Key Performance Indicator, chỉ số mục tiêu |
| MP | Megapixel, triệu điểm ảnh |
| N | Số giao dịch có trong cơ sở dữ liệu |
| OCR | Optical Character Recognition, nhận dạng chữ trong ảnh |
| PSS | Proportional Set Size, bộ nhớ tiến trình chiếm theo tỷ lệ |
| R8 | Trình thu gọn và tối ưu mã của Android Gradle Plugin |
| SWR | Stale-While-Revalidate, hiển thị dữ liệu đã lưu rồi làm mới ở nền |
| TTID | Time To Initial Display, thời gian đến khung hình đầu tiên |
| TTFD | Time To Full Display, thời gian đến khi dữ liệu đầu tiên hiển thị đầy đủ |

## DANH MỤC BẢNG BIỂU

## DANH MỤC HÌNH VẼ

## LỜI CẢM ƠN

Nhóm xin gửi lời cảm ơn đến Ban Giám đốc Học viện Kỹ thuật Mật mã và các thầy cô Khoa Công nghệ thông tin đã tạo điều kiện để nhóm học tập và thực hiện đề tài.

Nhóm xin cảm ơn thầy Lê Bá Cường, giảng viên học phần Tối ưu phần mềm di động. Các nhận xét của thầy trong quá trình thực hiện đề tài, nhất là yêu cầu phải đặt đề tài trong bức tranh chung, phải có bộ kiểm thử và đo lặp nhiều lần, đã giúp nhóm sửa lại cách làm và cách trình bày kết quả.

Do thời gian và kiến thức còn hạn chế, báo cáo khó tránh khỏi thiếu sót. Nhóm mong nhận được góp ý của thầy để hoàn thiện thêm.

Nhóm xin chân thành cảm ơn!

## LỜI NÓI ĐẦU

Ứng dụng quản lý chi tiêu thường được dùng hằng ngày trong nhiều năm. Một người ghi chép đều đặn có thể tích lũy vài chục nghìn giao dịch và hàng nghìn ảnh hóa đơn. Với ứng dụng hoạt động ngoại tuyến (offline-first), toàn bộ dữ liệu này nằm trên điện thoại, nên mọi chi phí đọc, tìm kiếm, tính tổng và xử lý ảnh đều do máy người dùng gánh. Những cách làm chạy tốt ở năm đầu có thể trở nên chậm rõ rệt sau vài năm sử dụng. Đây là một bài toán điển hình của học phần Tối ưu phần mềm di động.

Báo cáo lấy BillLocket, ứng dụng nhật ký chi tiêu bằng ảnh trên Android do nhóm phát triển, làm đối tượng nghiên cứu. Nhóm rà soát mã nguồn để tìm các điểm nghẽn, áp dụng các kỹ thuật tối ưu ở tầng cơ sở dữ liệu, khởi động ứng dụng và luồng chụp hóa đơn, sau đó đo lại trên cùng thiết bị và cùng bộ dữ liệu ở bốn mức từ 1.000 đến 50.000 giao dịch. Mỗi kỹ thuật được gắn một công tắc riêng trong cùng một bản cài, nhờ đó có thể bật, tắt để tách phần đóng góp của từng kỹ thuật.

Sau khi phần ngoại tuyến ổn định, nhóm mở rộng BillLocket thêm kết bạn, chia hóa đơn, thông báo đẩy và đọc hóa đơn bằng AI. Các chức năng này đưa ứng dụng sang hai mảng trước đây chưa chạm tới là mạng và tác vụ nền, từ đó có thêm các bài toán tối ưu mới.

Bố cục báo cáo gồm:

*Chương 1. Tổng quan đề tài:* bức tranh chung về hiệu năng ứng dụng di động, vị trí của đề tài trong bức tranh đó, ứng dụng BillLocket và các điểm nghẽn trước khi tối ưu.

*Chương 2. Cơ sở lý thuyết:* ngân sách khung hình, độ phức tạp truy vấn SQLite, tìm kiếm toàn văn, cơ chế phát lại dữ liệu của Room, quá trình khởi động, R8, bộ nhớ Bitmap, định vị, đồng bộ qua mạng và thông báo đẩy.

*Chương 3. Triển khai các giải pháp tối ưu trên BillLocket.*

*Chương 4. Thực nghiệm và đánh giá:* môi trường, bộ dữ liệu, bộ kiểm thử, kết quả đo và hạn chế.

## CHƯƠNG 1. TỔNG QUAN ĐỀ TÀI

### 1.1. Đặt vấn đề

Các ứng dụng quản lý chi tiêu hiện nay chia thành hai loại. Loại thứ nhất lưu dữ liệu trên máy chủ và chỉ tải về từng trang nhỏ. Loại thứ hai lưu toàn bộ trên thiết bị: không phụ thuộc mạng và riêng tư hơn, nhưng không có máy chủ phân trang hay tính tổng hộ. Nếu ứng dụng nạp cả bảng giao dịch vào bộ nhớ rồi lọc bằng mã Kotlin, thời gian xử lý sẽ tăng theo số giao dịch.

Vấn đề này đã xuất hiện ở nhiều ứng dụng cùng loại. Cashew, một ứng dụng quản lý chi tiêu offline-first dùng SQLite, ghi nhận trong issue #1090 rằng việc thêm một giao dịch trễ khoảng 1 giây khi có hơn 2.000 bản ghi và giật rõ ở khoảng 13.000 bản ghi. Nguyên nhân là thiếu chỉ mục, truy vấn LIMIT 100000 và 62 luồng dữ liệu chạy lại sau mỗi lần ghi [1]. Người dùng Simplifi cũng phản ánh ứng dụng chậm sau khoảng 36.000 giao dịch [2]. Có thể thấy khi dữ liệu tăng theo năm, các lỗi thường lặp lại theo cùng một vài mẫu: thiếu chỉ mục, truy vấn không giới hạn, tính tổng ở tầng ứng dụng và một lần ghi làm mọi màn hình tính lại.

Ngoài dữ liệu, ứng dụng chụp hóa đơn còn có hai yêu cầu riêng. Người dùng thường chụp nhiều hóa đơn liên tiếp ở quầy thu ngân, nên nút chụp không được khóa lâu. Ảnh cần được gắn vị trí, trong khi tín hiệu GPS trong nhà thường yếu hoặc đến muộn. Các ứng dụng như Expensify đều tách bước chụp khỏi bước xử lý ảnh và không bắt người dùng chờ GPS [3].

### 1.2. Bức tranh tổng thể về hiệu năng ứng dụng di động

Hiệu năng của một ứng dụng Android gồm nhiều mảng khác nhau. Mỗi mảng có chỉ số đo, công cụ và nhóm kỹ thuật riêng. Hình 1.1 đặt các mảng này cạnh nhau và đánh dấu phần đề tài tập trung.

<img src="hinh/buc-tranh-tong-the-v3.png" width="640" alt="Các mảng hiệu năng" />

*Hình 1.1. Các mảng hiệu năng của ứng dụng di động và phạm vi của đề tài*

*Bảng 1.1. Các mảng hiệu năng và vị trí của đề tài*

| Mảng | Kỹ thuật tiêu biểu | Vị trí trong đề tài |
| --- | --- | --- |
| Dữ liệu cục bộ và I/O | Chỉ mục, giới hạn truy vấn, phân trang, tìm kiếm toàn văn, tổng hợp trong cơ sở dữ liệu | Trọng tâm, mục 3.2 |
| Luồng dữ liệu phản ứng | Lọc phát lại trùng, truy vấn hẹp, ổn định Compose | Trọng tâm, mục 3.2 và 3.3 |
| Khởi động | Khởi tạo trì hoãn, R8, Baseline Profile | Trọng tâm, mục 3.3 |
| Bộ nhớ và xử lý ảnh | Giải mã đúng kích thước, xử lý ở nền, cache ảnh | Trọng tâm, mục 3.4 và 3.5 |
| Dựng hình | Ngân sách khung hình, ảo hóa danh sách, overdraw | Ngoài phạm vi |
| Mạng | Cache, yêu cầu có điều kiện, hủy yêu cầu thừa | Phần mở rộng, mục 3.5 |
| Tác vụ nền và năng lượng | Thông báo đẩy, gộp tác vụ nền, tắt GPS sớm | Phần mở rộng, mục 3.5 |
| Kích thước ứng dụng | R8, App Bundle | Số liệu phụ của R8 |

Trọng tâm của đề tài là dữ liệu cục bộ khi quy mô tăng, vì đây là mảng gắn trực tiếp với đặc điểm offline-first và là nguyên nhân chính của các phản ánh ở mục 1.1. Mảng mạng và tác vụ nền được bổ sung khi BillLocket có thêm chức năng kết nối. Mảng dựng hình không phải trọng tâm vì các màn hình đã dùng LazyColumn có sẵn cơ chế ảo hóa danh sách.

### 1.3. Ứng dụng BillLocket

BillLocket là ứng dụng nhật ký chi tiêu trên Android theo hướng offline-first. Người dùng chụp ảnh hóa đơn, nhập số tiền và danh mục; ứng dụng hiển thị lịch sử, lịch tháng, thống kê, bản đồ ảnh và các widget trên màn hình chính. Room (SQLite) là nguồn dữ liệu của giao diện, ảnh được lưu trong thư mục riêng của ứng dụng. Mã nguồn tổ chức theo kiến trúc phân lớp như Hình 1.2.

<img src="hinh/kien-truc.png" width="560" alt="Kiến trúc BillLocket" />

*Hình 1.2. Kiến trúc phân lớp của BillLocket*

Ứng dụng viết bằng Kotlin 2.0.21 và Jetpack Compose, dùng Room 2.7.1 với FTS4, Paging 3.3.6, Hilt, CameraX, WorkManager và Glance. Phần mở rộng dùng thêm OkHttp và Firebase Cloud Messaging; máy chủ nghiệp vụ viết bằng ASP.NET Core 10 với SQL Server, dịch vụ AI viết bằng FastAPI. Việc đo dùng Macrobenchmark, Baseline Profile và các công cụ tự viết.

Phần mở rộng thêm bốn nhóm chức năng: tài khoản và kết bạn; chia hóa đơn theo cách chia đều hoặc nhập số tiền từng người; thông báo khi có lời mời, hóa đơn mới hoặc bạn báo đã trả; đọc hóa đơn từ ảnh. Ứng dụng làm việc với hai dịch vụ như Hình 1.3. Sổ chi tiêu cá nhân vẫn chỉ nằm trên máy; khi không có mạng, việc ghi chép vẫn dùng bình thường.

<img src="hinh/kien-truc-mo-rong.png" width="560" alt="Kiến trúc mở rộng" />

*Hình 1.3. Ứng dụng và các dịch vụ trong phần mở rộng*

### 1.4. Các điểm nghẽn trước khi tối ưu

Nhóm rà soát mã nguồn theo các mẫu lỗi đã nêu ở mục 1.1 và theo từng thao tác người dùng hay làm. Bảng 1.2 tổng hợp các điểm nghẽn tìm được.

*Bảng 1.2. Các điểm nghẽn hiệu năng xác định trong mã nguồn*

| Mã | Vị trí | Mô tả |
| --- | --- | --- |
| H1 | Truy vấn trang lịch sử, tìm kiếm | Nạp toàn bộ giao dịch kèm ảnh rồi lọc, sắp xếp, cắt trang bằng Kotlin |
| H2 | Tìm kiếm ghi chú | So khớp chuỗi trên từng bản ghi, không dùng FTS4, không tìm được khi gõ không dấu |
| H4 | Widget ảnh mới nhất | Sau mỗi lần ghi, đọc lại toàn bộ giao dịch kèm ảnh và toàn bộ danh mục, chỉ để lấy một giao dịch mới nhất có ảnh |
| H5 | Danh sách ảnh chọn cho widget | Kết toàn bộ bảng ảnh với bảng giao dịch rồi sắp xếp tạm trước khi lấy vài ảnh đầu; đọc thêm cả bảng giao dịch chỉ để tra danh mục |
| H6 | Lịch tháng | Tính tổng tháng bằng Kotlin, chạy lại cả khi ghi vào tháng khác |
| H7 | Bản đồ ảnh | Quét khoảng ngày rất rộng và tải lại toàn bộ sau mỗi lần phát |
| H8 | Bản phát hành, khởi động | Chưa bật R8, chưa có Baseline Profile, có I/O sao lưu trong Application.onCreate |
| H9 | Lưu giao dịch | Mỗi lần lưu, mọi luồng theo dõi bảng giao dịch đều chạy lại |
| H10 | Chụp và chuẩn hóa ảnh | Khóa nút chụp suốt lúc ghi tệp và giải mã nguyên ảnh 16 MP |
| H11 | Lấy vị trí khi chụp | Luôn chờ GPS đến 12 s, ưu tiên vị trí cũ, lỗi khi chỉ có quyền vị trí gần đúng |
| H12 | Mở màn chụp | Camera bị khởi tạo hai lần |
| H13 | Nút Lưu | Phải chờ cập nhật bốn widget và kiểm tra ngân sách xong mới chuyển màn |
| H14 | Mở cơ sở dữ liệu | Chạy lại 60 lệnh SQL khởi tạo ở mọi lần mở; WorkManager khởi tạo trên luồng chính |
| H15 | Chuẩn bị ảnh gửi AI | Giải mã nguyên ảnh 12 MP, mở tệp 3 lần, gửi 2.048 px dù máy chủ chỉ dùng 1.600 px; chạy ML Kit song song rồi bỏ kết quả |
| H16 | Gọi AI | Kết quả chỉ giữ trong RAM nên mở lại ứng dụng phải gọi lại; câu nhập nhanh nào cũng gửi lên máy chủ |
| H17 | Danh sách bạn bè, hóa đơn chia | Mỗi lần mở màn đều tải lại toàn bộ rồi mới hiển thị |
| H18 | Tìm bạn | Mỗi ký tự gửi một yêu cầu, không hủy yêu cầu cũ; máy chủ quét cả bảng người dùng |
| H19 | Biết có thông báo mới | Hỏi máy chủ mỗi 30 giây |
| H20 | Tạo hóa đơn chia | Máy chủ gửi xong thông báo cho từng người mới trả lời |

Ở 50.000 giao dịch, màn Tìm kiếm của bản gốc vẫn hiện vòng tải sau 7 giây trên máy ảo. H15 và H16 là lỗi có sẵn trong mã nguồn. H17 đến H20 là cách làm thông thường của các chức năng mới; nhóm hiện thực chúng làm bản đối chứng để đo.

### 1.5. Mục tiêu, phạm vi và phương pháp

Mục tiêu của đề tài là xử lý các điểm nghẽn ở Bảng 1.2 bằng kỹ thuật chuẩn của Android và SQLite, đo được mức cải thiện của từng kỹ thuật và kiểm tra rằng kết quả hiển thị không thay đổi sau tối ưu. Nhóm chia công việc theo các thao tác của người dùng:

* Dùng ứng dụng nhiều năm vẫn nhanh: mở lịch sử, tìm hóa đơn cũ, xem lịch tháng và widget khi dữ liệu tăng từ 1.000 lên 50.000 giao dịch.
* Mở ứng dụng và bấm Lưu không phải chờ: khởi động lạnh và độ trễ lưu một giao dịch.
* Chụp hóa đơn liên tiếp không bị khựng và ảnh có vị trí đúng.
* Dùng các chức năng kết nối và AI mà không phải chờ mạng khi không cần thiết.

Các ngưỡng dùng làm mục tiêu được lấy từ tài liệu công khai (Bảng 1.3).

*Bảng 1.3. Ngưỡng tham chiếu và mục tiêu của đề tài*

| Chỉ số | Ngưỡng tham chiếu | Mục tiêu của đề tài |
| --- | --- | --- |
| Truy vấn lịch sử, tìm kiếm | Phản hồi dưới 1 s để không ngắt mạch thao tác [4] | Không tăng theo N, dưới 100 ms ở 50.000 giao dịch |
| Lưu một giao dịch | Cashew bị phản ánh ở mức khoảng 1 s [1] | Không quá 100 ms ở mọi mức dữ liệu |
| Khởi động lạnh | Android vitals coi từ 5 s trở lên là chậm [5] | Dưới 5 s và không tăng theo N |
| Mở danh sách bạn khi mạng chậm | 0,4 s giữ nhịp thao tác [6] | Dưới 100 ms khi đã có dữ liệu lưu |
| Đọc hóa đơn bằng AI | | Không có trường hợp sai số tiền mà không cảnh báo |
| Mở lại nút chụp | 0,4 s giữ nhịp thao tác [6]; 1 s giữ mạch suy nghĩ [4] | Dưới 1 s |

Về phương pháp, nhóm phân tích độ phức tạp rồi đo lặp trên cùng thiết bị, cùng bộ dữ liệu và cùng bản cài. Mỗi số đo là trung vị của nhiều lần chạy. Mức thay đổi được tính bằng (sau − trước) / trước × 100%, giá trị âm là giảm.

### 1.6. Kết luận chương

Chương 1 đã trình bày bài toán hiệu năng của ứng dụng quản lý chi tiêu offline-first khi dữ liệu tăng theo năm, đặt đề tài vào bức tranh chung của hiệu năng di động và xác định các điểm nghẽn cụ thể trong BillLocket, gồm cả phần mở rộng có kết nối. Chương 2 trình bày cơ sở lý thuyết cho các kỹ thuật sẽ áp dụng.

## CHƯƠNG 2. CƠ SỞ LÝ THUYẾT

### 2.1. Ngân sách khung hình

Ở mỗi nhịp VSYNC, Compose chạy ba pha Composition, Layout và Drawing trên luồng chính, sau đó RenderThread gửi lệnh vẽ cho GPU. Thời gian tối đa cho một khung hình ở tần số quét f là:

$$\Delta t_{\text{frame}}(f) = \frac{1000}{f}\text{ (ms)} \qquad (2.1)$$

Ở 60 Hz ngân sách là 16,67 ms, ở 120 Hz chỉ còn 8,33 ms. Khung hình không xong trước VSYNC kế tiếp sẽ bị bỏ và người dùng thấy giật. Nếu luồng chính bị chặn liên tục 5 giây, hệ thống báo lỗi ANR [7]. Vì vậy các thao tác đọc cơ sở dữ liệu và xử lý danh sách lớn phải chạy ngoài luồng chính và phải có thời gian ngắn.

### 2.2. Độ phức tạp truy vấn và phân trang keyset

SQLite lưu bảng và chỉ mục dưới dạng cây B-tree, việc tìm một khóa tốn O(log N). Nếu ứng dụng nạp toàn bộ N dòng rồi lọc và sắp xếp bằng Kotlin để lấy k dòng đầu, chi phí là:

$$T_{\text{load-all}}(N) = O(N) + O(N \log N) = O(N \log N) \qquad (2.2)$$

và bộ nhớ tạm cũng tăng theo N. Nếu đưa điều kiện lọc, sắp xếp và giới hạn xuống SQLite, đồng thời có chỉ mục khớp thứ tự sắp xếp, SQLite chỉ cần tìm vị trí bắt đầu rồi đọc k dòng:

$$T_{\text{indexed}}(N, k) = O(\log N + k) \qquad (2.3)$$

Phân trang bằng LIMIT k OFFSET p·k vẫn phải duyệt qua p·k dòng đầu rồi bỏ đi, nên trang càng sâu càng chậm. Ngoài ra khi có bản ghi mới chèn lên đầu, các trang sau bị lệch:

$$T_{\text{offset}}(N, p, k) = O(\log N + p \cdot k) \qquad (2.4)$$

Phân trang keyset dùng khóa của dòng cuối trang trước làm điều kiện tìm. Với thứ tự (occurred_at giảm dần, id giảm dần), điều kiện của trang sau là occurred_at < t hoặc (occurred_at = t và id < id cuối). SQLite nhảy thẳng tới vị trí đó trên B-tree, nên chi phí mỗi trang không phụ thuộc độ sâu:

$$T_{\text{keyset}}(N, k) = O(\log N + k) \qquad (2.5)$$

Để biết còn trang sau hay không, truy vấn lấy k + 1 dòng thay vì đếm toàn bảng.

Lệnh EXPLAIN QUERY PLAN cho biết SQLite thực hiện truy vấn theo cách nào. SCAN nghĩa là quét cả bảng, SEARCH ... USING INDEX nghĩa là đi theo chỉ mục, còn USE TEMP B-TREE FOR ORDER BY nghĩa là phải dựng cây tạm để sắp xếp [8]. Khi không có thống kê từ lệnh ANALYZE, SQLite có thể chọn nhầm một chỉ mục có độ chọn lọc thấp, ví dụ chỉ mục trên cột deleted_at trong khi gần như mọi dòng đều có deleted_at rỗng [9]. Có thể viết +deleted_at để SQLite bỏ qua chỉ mục này.

### 2.3. Tìm kiếm toàn văn FTS4

Điều kiện LIKE '%từ%' không dùng được B-tree vì ký tự % ở đầu, nên phải đọc toàn bộ N ghi chú với độ dài L, chi phí O(N·L). FTS4 dựng chỉ mục đảo: mỗi từ trong tập từ vựng kích thước V trỏ tới danh sách bản ghi chứa từ đó [10]. Toán tử MATCH tra từ rồi đọc đúng m bản ghi khớp:

$$T_{\text{FTS}}(V, m) = O(\log V + m) \qquad (2.6)$$

Bộ tách từ mặc định của FTS4 chỉ chuyển chữ thường cho ký tự ASCII và không bỏ dấu tiếng Việt. Vì vậy "ca phe" không khớp với "Cà phê", và chữ đ không được coi là d. Muốn tìm không dấu, văn bản phải được chuẩn hóa theo cùng một cách cả khi ghi vào chỉ mục và khi tìm.

### 2.4. Phát lại dữ liệu của Room và ổn định Compose

Room theo dõi thay đổi theo bảng, không theo dòng. Mỗi lệnh INSERT, UPDATE hoặc DELETE vào bảng transactions khiến mọi Flow đọc bảng đó chạy lại truy vấn, kể cả khi dòng thay đổi nằm ngoài điều kiện lọc [11]. Nếu không lọc bằng distinctUntilChanged() trên dữ liệu so sánh theo giá trị, kết quả trùng sẽ đi tiếp xuống ViewModel và giao diện [12].

Compose bỏ qua một hàm composable khi tham số không đổi. Từ Kotlin 2.0.20, chế độ Strong Skipping được bật mặc định: mọi composable đều có thể bỏ qua, tham số ổn định được so bằng equals(), tham số không ổn định được so theo tham chiếu [13]. Khi đó việc cần làm là tránh tạo đối tượng mới ở mỗi lần dựng lại và tránh truyền cả đối tượng trạng thái lớn xuống các hàm con.

### 2.5. Khởi động ứng dụng, R8 và Baseline Profile

Khởi động lạnh là trường hợp tiến trình chưa tồn tại, cũng là trường hợp chậm nhất. TTID là thời điểm khung hình đầu tiên vẽ xong, TTFD là thời điểm dữ liệu đầu tiên hiển thị đủ và ứng dụng gọi reportFullyDrawn() [5]:

$$\text{TTID} = T_{\text{process}} + T_{\text{app\_init}} + T_{\text{activity}} + T_{\text{first\_frame}} \qquad (2.7)$$

$$\text{TTFD} = \text{TTID} + T_{\text{async\_data}} \qquad (2.8)$$

Khởi tạo trì hoãn giảm $T_{\text{app\_init}}$ bằng cách chỉ tạo đối tượng khi thật sự cần.

R8 là trình thu gọn và tối ưu mã của Android Gradle Plugin [14]. R8 làm việc trên bytecode nên xử lý được cả thư viện bên thứ ba. Nó bắt đầu từ các điểm vào của ứng dụng, lần theo lời gọi, loại bỏ phần không tới được rồi inline, đổi tên và gộp phần còn lại. Nhờ vậy ART phải nạp và xác minh ít lớp hơn khi khởi động. Những thành phần gọi qua reflection như lớp sinh mã của Room, Worker hay receiver của Glance phải được giữ bằng luật -keep. Android Gradle Plugin mặc định không bật R8 cho bản phát hành.

Baseline Profile là danh sách các lớp và phương thức hay dùng, được đóng gói vào APK để ART biên dịch AOT ngay khi cài, thay vì chờ JIT và biên dịch nền sau nhiều lần chạy [15].

### 2.6. Bộ nhớ Bitmap

Tệp JPEG nén nhỏ, nhưng sau khi giải mã, Bitmap chiếm bộ nhớ theo số điểm ảnh. Với định dạng ARGB_8888, mỗi điểm ảnh chiếm 4 byte [16]:

$$\text{Memory}_{\text{Bitmap}} = W \times H \times 4\text{ (byte)} \qquad (2.9)$$

Ảnh 16 MP (4608 × 3456 px) giải mã nguyên kích thước chiếm 63.700.992 byte, khoảng 60,75 MiB. Ảnh 2560 × 1920 px chỉ chiếm khoảng 18,75 MiB. Từ Android 8, dữ liệu điểm ảnh của Bitmap nằm ở native heap. Các lần cấp phát lớn liên tiếp làm tăng áp lực bộ nhớ và có thể dẫn tới OutOfMemoryError. Từ Android 9, ImageDecoder.setTargetSize() cho phép giải mã thẳng về kích thước đích thay vì giải mã nguyên ảnh rồi mới thu nhỏ [17].

### 2.7. Độ trễ khi chụp ảnh và định vị trong nhà

Theo Nielsen, phản hồi dưới 1 giây giữ được mạch suy nghĩ của người dùng [4]; ngưỡng Doherty cho rằng phản hồi dưới 400 ms giữ được nhịp thao tác liên tục [6]. Khi chụp ảnh, shutter lag (từ lúc chạm đến lúc cảm biến chốt khung hình) phụ thuộc phần cứng, còn shot-to-shot latency (đến khi nút chụp mở lại) phụ thuộc việc ứng dụng có bắt người dùng chờ xử lý ảnh hay không [18]. Cách làm phổ biến là mở lại nút ngay khi khung hình đã chốt và đưa phần nặng xuống nền [19].

Tín hiệu GPS suy hao mạnh khi ở trong nhà, nên điện thoại thường phải dựa vào vị trí từ mạng Wi-Fi, trạm phát sóng hoặc vị trí gần nhất đã lưu [20]. Một vị trí cần được đánh giá theo cả độ mới và sai số [21]. Cách tiết kiệm là hỏi nhiều nguồn cùng lúc, dừng ngay khi có kết quả đủ tốt và tắt GPS sớm [22].

### 2.8. Đồng bộ qua mạng, thông báo và ảnh cho AI

Với dữ liệu ít thay đổi như danh sách bạn, cách tải lại toàn bộ mỗi lần mở màn bắt người dùng chờ đủ một vòng mạng. Chiến lược stale-while-revalidate hiển thị ngay dữ liệu đã lưu rồi làm mới ở nền [23]. Yêu cầu có điều kiện giảm tiếp lượng dữ liệu: máy chủ trả kèm mã phiên bản ETag, lần sau ứng dụng gửi lại mã này trong If-None-Match; nếu dữ liệu chưa đổi, máy chủ trả 304 với thân rỗng [24]. Cách tải lại toàn bộ phải chờ đủ các thành phần trong (2.10), còn khi hiển thị từ dữ liệu đã lưu thì chỉ còn thời gian đọc cơ sở dữ liệu cục bộ:

$$\text{TTFD}_{\text{full}} = T_{\text{RTT}} + T_{\text{server}} + T_{\text{download}} + T_{\text{DB}} \qquad (2.10)$$

Để biết có sự kiện mới, ứng dụng có thể hỏi định kỳ (polling) hoặc chờ máy chủ đẩy thông báo. Về lý thuyết, polling tốn pin vì sau mỗi gói tin nhỏ, sóng di động còn giữ ở mức công suất cao thêm một khoảng thời gian [25]. Ngoài ra Android giới hạn tác vụ nền bằng Doze và App Standby [26], một số hãng còn đóng băng tiến trình nền sớm hơn. FCM dùng một kết nối chung do Google Play Services duy trì, tin ưu tiên cao có thể đánh thức ứng dụng trong thời gian ngắn [27].

Với ảnh gửi AI, BitmapFactory chỉ thu nhỏ theo lũy thừa của 2 [28]. Ảnh 4.000 px với ngưỡng 2.048 px cho hệ số 1, vì 4.000 / 2 = 2.000 đã nhỏ hơn ngưỡng, nên phải giải mã cả 48 MB theo (2.9). ImageDecoder nhận kích thước đích bất kỳ nên không gặp vấn đề này.

### 2.9. Kết luận chương

Chương 2 đã trình bày cơ sở lý thuyết cho từng nhóm kỹ thuật: độ phức tạp truy vấn, tìm kiếm toàn văn, phát lại dữ liệu, khởi động, bộ nhớ ảnh, định vị, đồng bộ có điều kiện và thông báo đẩy. Chương 3 trình bày cách áp dụng vào BillLocket.

## CHƯƠNG 3. TRIỂN KHAI CÁC GIẢI PHÁP TỐI ƯU TRÊN BILLLOCKET

### 3.1. Phương pháp tách đóng góp của từng kỹ thuật

Để so sánh trước và sau trên cùng thiết bị, cùng dữ liệu và cùng bản cài, nhóm không giữ hai phiên bản ứng dụng riêng mà đặt mỗi nhóm kỹ thuật sau một công tắc trong lớp PerfFlags. Có mười bốn công tắc. Tám công tắc cho phần ngoại tuyến: truy vấn SQL, FTS4, tổng hợp SQL, Paging 3, khởi động, chụp ảnh, vị trí khi chụp và bấm Lưu. Sáu công tắc cho phần mở rộng: ảnh gửi AI, cache kết quả AI, nhập nhanh theo quy tắc, chế độ đồng bộ, tìm bạn và cách nhận thông báo. Các công tắc được bật, tắt trên một màn hình điều khiển riêng của bản build benchmark. Bản build này kế thừa cấu hình release nên số đo gần với bản phát hành. Riêng R8 và Baseline Profile là thuộc tính lúc build, nên được so bằng các bản build khác nhau.

Để đo, nhóm thêm các đoạn trace có tên (PerfTrace), bộ đếm số lần phát của Flow (PerfCounters) và hàm đo đỉnh native heap (PerfMemory). Đi kèm là bộ kiểm thử tương đương kết quả: PageParityTest kiểm tra truy vấn trang mới trả về đúng như bản cũ, CalendarFlowTest và FlowEmissionTest kiểm tra lịch tháng và số lần phát, CaptureOptimizedFlowTest kiểm tra luồng chụp mới. Như vậy mỗi kỹ thuật vừa được đo tốc độ, vừa được kiểm tra không làm sai kết quả.

Đề tài được thực hiện qua ba giai đoạn. Giai đoạn 1 tập trung vào các điểm nghẽn tăng theo quy mô dữ liệu, R8 và thời gian chờ khi chụp ảnh (H1 đến H10). Giai đoạn 2 rà soát lại các thao tác hằng ngày trên máy thật, từ đó xử lý thêm H11 đến H14 và các tình huống thực tế khi chụp hóa đơn như ở trong nhà, đổi chỗ hay chỉ cấp quyền vị trí gần đúng. Giai đoạn 3 thêm các chức năng kết nối, AI và xử lý H15 đến H20.

### 3.2. Tối ưu truy vấn khi dữ liệu tăng

Với mật độ khoảng 280 giao dịch mỗi tháng, yếu tố tăng theo thời gian là số năm lịch sử. Các kỹ thuật trong mục này nhằm đưa chi phí truy vấn từ dạng (2.2) về dạng (2.3).

#### 3.2.1. Truy vấn có giới hạn, phân trang keyset và Paging 3

Trước khi tối ưu, hàm page() nạp toàn bộ giao dịch kèm ảnh vào bộ nhớ, sau đó lọc, sắp xếp và cắt trang bằng Kotlin, màn Tìm kiếm còn cắt cứng ở 200 dòng (H1). PagingSource mặc định của Room có thể thay thế nhưng dùng OFFSET, nên sẽ chậm dần khi cuộn sâu theo (2.4).

Nhóm viết lớp TransactionPageQuery để sinh câu SQL theo bộ lọc. Khi có lọc theo ngày, truy vấn dùng chỉ mục (deleted_at, local_date_epoch_day). Khi không lọc theo ngày, truy vấn viết +deleted_at để SQLite đi theo chỉ mục (occurred_at, id), đọc đúng thứ tự cần hiển thị và dừng sau k + 1 dòng. Trang sau dùng điều kiện keyset theo dòng cuối của trang trước (Đoạn mã 3.1). Nhóm tự viết TransactionPagingSource theo con trỏ keyset trên Paging 3.3.6, mỗi trang 50 dòng.

*Đoạn mã 3.1. Chọn chỉ mục và điều kiện keyset trong TransactionPageQuery.kt (rút gọn)*

```kotlin
where += if (range != null)
    listOf("t.deleted_at IS NULL", "t.local_date_epoch_day BETWEEN ? AND ?")
else
    listOf("+t.deleted_at IS NULL")   // không dùng chỉ mục deleted_at
page.before?.let { c ->
    where += "(t.occurred_at < ? OR (t.occurred_at = ? AND t.id < ?))"
    args += listOf(c.epochMillis, c.epochMillis, c.id)
}
// ORDER BY t.occurred_at DESC, t.id DESC LIMIT (limit + 1)
```

Kết quả đo ở mục 4.4 cho thấy thời gian mở lịch sử gần như không đổi từ 1.000 đến 50.000 giao dịch, và thời gian tải trang 40 không lớn hơn trang 1.

#### 3.2.2. Tìm kiếm tiếng Việt không dấu bằng FTS4

Bản gốc tìm ghi chú bằng String.contains() trên từng bản ghi (H2). Chuyển sang LIKE vẫn phải quét cả bảng với từ khóa không có trong dữ liệu, và vẫn không tìm được "Cà phê" khi gõ "ca phe".

Nhóm dùng bảng ảo FTS4 transaction_search. Hàm normalize() trong SearchText.kt chuyển văn bản về chữ thường, đổi đ thành d, tách tổ hợp Unicode theo dạng NFD rồi bỏ các dấu (Đoạn mã 3.2). Hàm này được dùng cả khi ghi ghi chú vào bảng FTS4 và khi tạo câu tìm kiếm; từ khóa được chuyển thành dạng tiền tố, ví dụ "ca\* phe\*". Ghi chú gốc vẫn giữ nguyên ở bảng chính. Dữ liệu cũ được lập chỉ mục lại khi nâng cơ sở dữ liệu từ phiên bản 1 lên 2.

*Đoạn mã 3.2. Chuẩn hóa tiếng Việt không dấu trong SearchText.kt*

```kotlin
fun normalize(text: String?): String {
    if (text.isNullOrBlank()) return ""
    val decomposed = Normalizer.normalize(text.lowercase().replace('đ', 'd'), Normalizer.Form.NFD)
    return separators.replace(combiningMarks.replace(decomposed, ""), " ").trim()
}

fun matchQuery(query: String?) = normalize(query).split(' ')
    .filter { it.isNotEmpty() }.takeIf { it.isNotEmpty() }
    ?.joinToString(" ") { "$it*" }
```

#### 3.2.3. Truy vấn của widget và bản đồ ảnh

Để lấy một ảnh mới nhất cho widget, bản gốc theo dõi toàn bộ bảng giao dịch: sau mỗi lần ghi, nó đọc lại mọi giao dịch kèm ảnh và mọi danh mục rồi duyệt bằng Kotlin (H4). Danh sách ảnh trong màn cài đặt widget tuy có LIMIT nhưng SQLite phải kết toàn bộ bảng ảnh với bảng giao dịch và sắp xếp tạm trước khi cắt (H5).

Nhóm thay cách lấy ảnh mới nhất bằng một truy vấn LIMIT 1 đi theo chỉ mục (occurred_at, id). Widget không theo dõi cả bảng nữa mà theo dõi một truy vấn rất nhẹ là MAX(rowid) của các bảng liên quan; chỉ khi giá trị này thay đổi, ứng dụng mới chạy lại truy vấn lấy ảnh. Với danh sách ảnh, nhóm dùng CROSS JOIN để cố định thứ tự kết bảng và viết +deleted_at, nhờ đó SQLite duyệt giao dịch từ mới đến cũ theo chỉ mục và dừng ngay khi đủ số ảnh; tên danh mục được lấy luôn trong cùng truy vấn. Bản đồ ảnh lọc các ảnh có tọa độ ngay trong SQL và giữ tên danh mục qua một Flow có distinctUntilChanged() thay vì gọi lại danh sách danh mục ở mỗi lần phát (H7).

#### 3.2.4. Tổng hợp lịch tháng bằng SQL và lọc phát lại

Bản gốc nạp toàn bộ giao dịch kèm ảnh của tháng rồi cộng tổng theo ngày bằng Kotlin (H6). Nhóm chuyển phần này xuống SQL bằng SUM, COUNT và GROUP BY theo ngày, chỉ lấy riêng ảnh đại diện của mỗi ngày. Các Flow được ghép và lọc bằng distinctUntilChanged(). Bộ đếm PerfCounters cho thấy sau một lần ghi vào tháng khác, số lần phát thừa của cả bốn luồng lịch tháng, widget, bản đồ và thống kê giảm từ 1 xuống 0. Với 5 lần ghi vào tháng khác, lịch tháng giảm từ 5 lần phát xuống 0.

#### 3.2.5. Kiểm chứng bằng kế hoạch truy vấn và các thử nghiệm không áp dụng

Nhóm dùng QueryPlanTest để ghi kế hoạch thực thi thật của SQLite ở 10.000 giao dịch (Bảng 3.1).

*Bảng 3.1. Kế hoạch thực thi của một số truy vấn trước và sau tối ưu*

| Truy vấn | Kế hoạch thực thi | Nhận xét |
| --- | --- | --- |
| Danh sách giao dịch (trước) | SEARCH USING INDEX (deleted_at=?), sau đó USE TEMP B-TREE FOR ORDER BY | Chọn nhầm chỉ mục, đọc cả bảng rồi sắp xếp tạm |
| Trang lịch sử mới, kể cả trang thứ hai | SCAN t USING INDEX index_transactions_occurred_at_id | Đi đúng thứ tự, dừng ở LIMIT, không còn sắp xếp tạm |
| Danh sách ảnh cho widget | Trước: kết cả bảng ảnh rồi USE TEMP B-TREE FOR ORDER BY. Sau: SEARCH t USING INDEX (occurred_at<?) | Dừng sớm, không sắp xếp toàn bảng |

Nhóm cũng thử hai hướng tối ưu khác và quyết định không áp dụng sau khi đo. Thứ nhất, truy vấn trang lịch sử có một truy vấn con lấy ảnh đại diện; nhóm đo riêng phần này và thấy nó chỉ thêm 1,25 đến 4,00 ms ở 50.000 giao dịch. Mức này không đáng để thêm một cột tính sẵn, vì cột đó cần migration và dễ lệch dữ liệu khi người dùng sửa ảnh. Thứ hai, nhóm định gắn @Immutable cho các lớp trạng thái để Compose bỏ qua dựng lại. Báo cáo của Compose Compiler cho thấy với Kotlin 2.0.21, cả 143 composable có tên đều đã có thể bỏ qua nhờ Strong Skipping, nên việc gắn hàng loạt không có tác dụng. Nhóm chỉ sửa màn Home: ô lịch nhận tham số selected kiểu Boolean thay vì nhận ngày đang chọn, nhờ đó khi đổi ngày chỉ 2 trên 42 ô phải dựng lại.

### 3.3. Tối ưu khởi động và thao tác lưu

#### 3.3.1. Bật R8 cho bản phát hành

Trước khi tối ưu, bản phát hành để isMinifyEnabled = false. APK chứa 4 tệp DEX, tổng khoảng 54,9 MB với 214.614 tham chiếu phương thức. Nhóm bật R8 cùng thu gọn tài nguyên, viết luật -keep cho các thành phần dùng reflection (Room, WorkManager, Glance) như đã phân tích ở mục 2.5, rồi chạy lại các kiểm thử trên bản đã thu gọn. Sau R8, ứng dụng còn 1 tệp DEX, số tham chiếu phương thức giảm còn 36.890 và số lớp giảm từ 39.124 xuống 8.098. Mục đích chính của bước này là giảm thời gian khởi động; kích thước APK giảm 21,7% chỉ là kết quả phụ.

#### 3.3.2. Khởi tạo trì hoãn và Baseline Profile

Lớp AndroidPortableBackup quét thư mục khôi phục ngay trong MainApplication.onCreate. Nhóm chuyển sang dagger.Lazy và chỉ khởi tạo khi thật sự có thư mục nhập dở dang. Nhóm cũng sinh và đóng gói Baseline Profile cho các hành trình khởi động, cuộn Home, tìm kiếm và Thống kê.

Cả hai thay đổi này không tạo khác biệt đo được trên máy thật (Bảng 4.6). Với khởi tạo trì hoãn, lý do là việc quét thư mục gần như rỗng khi không có lần nhập dở. Với Baseline Profile, hệ điều hành ColorOS của máy đo giữ trạng thái biên dịch ở mức verify và chặn biên dịch thủ công, nên profile không được áp dụng. Đây là hạn chế của ROM, không phải kết luận chung về Baseline Profile. Nhóm vẫn giữ khởi tạo trì hoãn vì nó tránh I/O trên luồng chính.

#### 3.3.3. Bỏ các việc lặp lại ở mỗi lần mở ứng dụng

Do khởi tạo trì hoãn không có tác dụng, nhóm tìm tiếp những việc chạy ở mọi lần mở (H14). Hàm DatabaseInitializer.onOpen chạy lại 14 lệnh CREATE TRIGGER IF NOT EXISTS và 46 lệnh INSERT OR IGNORE, tổng 60 lệnh và không nằm trong transaction. WorkManager được khởi tạo và lên lịch đồng bộ trên luồng chính trong Application.onCreate.

Nhóm dùng PRAGMA application_id để đánh dấu cơ sở dữ liệu đã được khởi tạo theo phiên bản [29], kèm một bước kiểm tra nhẹ số trigger, tài khoản và danh mục. Nếu thiếu dữ liệu, vừa nâng cấp hoặc vừa nhập bản sao lưu thì chạy lại toàn bộ trong một transaction [30]; các lần mở khác không chạy lệnh nào. WorkManager được chuyển sang khởi tạo theo yêu cầu [31] và chỉ lên lịch trên luồng nền sau khi khung hình đầu tiên đã vẽ.

#### 3.3.4. Bấm Lưu không chờ widget

Khi lưu một giao dịch, mọi Flow theo dõi bảng giao dịch đều chạy lại (H9), đúng như mẫu lỗi của Cashew. Nhóm đo hai thao tác ở tầng Repository: chỉ ghi (save.create) và ghi rồi đọc lại các màn hình bị ảnh hưởng gồm lịch tháng, danh sách hôm nay và ảnh widget (save.createAndRefresh). Nhờ các truy vấn ở mục 3.2, phần đọc lại này đã giảm mạnh.

Phép đo trên giao diện còn cho thấy một nguyên nhân khác (H13). Sáu use case liên quan đến giao dịch đều chờ widget.requestRefresh(), tức là chờ bốn widget Glance cập nhật lần lượt. Hàm kiểm tra ngân sách tính tiến độ hai lần và chạy ba lệnh COUNT kể cả khi tháng đó không có ngân sách. Nhóm chuyển việc cập nhật widget và kiểm tra ngân sách sang scope cấp ứng dụng chạy ở nền [32], gộp các yêu cầu đến trong 300 ms nhưng không bỏ lần cập nhật cuối, và cho kiểm tra ngân sách thoát sớm khi tháng không có ngân sách. Nút Lưu chỉ chờ phần ghi dữ liệu.

### 3.4. Tối ưu luồng chụp hóa đơn

Các thay đổi trong mục này được điều khiển bằng hai công tắc: chụp ảnh và vị trí khi chụp. Khi đo một công tắc, công tắc còn lại được giữ ở chế độ mới.

#### 3.4.1. Mở lại nút chụp sớm và xử lý ảnh ở nền

Ở bản gốc, nút chụp bị khóa suốt lúc CameraX ghi tệp tạm và ứng dụng chuẩn hóa ảnh 16 MP, trung vị hơn 1 giây (H10). Nhóm lắng nghe callback onCaptureStarted() để mở lại nút ngay khi cảm biến đã chốt khung hình. Ảnh vừa chụp hiện một ô chờ trên dải ảnh nháp. Việc ghi tệp và chuẩn hóa chạy ở nền, lần lượt từng ảnh qua một Mutex để không cộng dồn bộ nhớ. Nút Tiếp tục chỉ phải chờ khi còn ảnh chưa xử lý xong; hủy bản nháp thì hủy luôn tác vụ nền và xóa tệp tạm.

Ở giai đoạn 2, nhóm xử lý thêm trường hợp chụp liền 10 hóa đơn. Khung chụp là hình vuông nhưng ảnh tạm được ghi ở 3456 × 3456 px, lớn hơn ảnh lưu 2560 × 2560 px. Nhóm dùng ResolutionSelector để chọn độ phân giải nhỏ nhất có cạnh ngắn không dưới 2.560 px, nên ảnh lưu vẫn giữ 2560 × 2560 px, và tắt use case phân tích ảnh không dùng tới [33].

#### 3.4.2. Giải mã ảnh gần kích thước đích

Bản gốc của hàm chuẩn hóa giải mã nguyên ảnh 16 MP, khoảng 60,75 MiB theo (2.9), sau đó xoay theo EXIF và tạo thêm một bản sao trước khi thu về 2.560 px. Nhóm dùng ImageDecoder.setTargetSize() trên Android 9 trở lên để giải mã thẳng về gần kích thước đích, rồi mới xoay ảnh [17]. Với Android 8, ứng dụng vẫn dùng BitmapFactory như cũ.

#### 3.4.3. Lấy vị trí khi chụp

Phần vị trí được xử lý theo các tình huống người dùng thường gặp.

Ảnh chụp liên tiếp ở cùng cửa hàng dùng chung vị trí của phiên chụp, thời gian giữ là 45 giây. Ảnh chưa có tọa độ được thử lại ở nền và tự gắn bù khi có tín hiệu, không chặn việc chụp tiếp.

Khi ở trong nhà, bản gốc hỏi cùng lúc ba nguồn fused, GPS và mạng nhưng chờ đủ cả ba, nên luôn đợi GPS hết 12 giây dù nguồn mạng đã trả kết quả. Nhóm đổi thành cách đua nguồn: vị trí có sai số không quá 50 m được dùng ngay; vị trí kém hơn thì chờ thêm 1,5 giây xem có kết quả tốt hơn không. Có kết quả xong, ứng dụng gỡ mọi listener để tắt GPS [22].

Khi người dùng vừa đổi chỗ, bản gốc chọn vị trí chính xác nhất trong cache bất kể cũ hay mới, nên ảnh chụp ở quán B có thể mang tọa độ quán A. Nhóm ưu tiên vị trí mới [21] và kiểm tra lại ảnh đã gắn tạm vị trí cũ hơn 5 giây; chỉ sửa khi hai vị trí lệch đủ lớn và vị trí mới không kém rõ rệt.

Khi người dùng chỉ cấp quyền vị trí gần đúng, bản gốc vẫn gọi GPS, bị SecurityException và hủy luôn các nguồn còn lại. Nhóm bỏ GPS khi không có quyền chính xác, chấp nhận vị trí sai số đến 3.000 m, lưu sai số vào cơ sở dữ liệu và hiển thị nhãn "Vị trí ước tính (±2 km)" [34].

Khi người dùng tắt định vị rồi bật lại, bản gốc nhớ lỗi trong 30 giây và không gắn bù. Nhóm lắng nghe sự kiện thay đổi trạng thái định vị của hệ thống; khi định vị được bật lại và còn ảnh đang chờ, ứng dụng lấy vị trí và gắn bù ngay.

#### 3.4.4. Khởi tạo camera một lần khi mở màn chụp

Mỗi lần mở màn chụp, CameraX bị gắn, gỡ rồi gắn lại (H12). Nguyên nhân là DisposableEffect dùng trạng thái quyền làm khóa, trạng thái này đổi từ UNKNOWN sang GRANTED ở khung hình thứ hai. Nhóm đổi khóa sang một giá trị Boolean cho biết đã có quyền camera hay chưa, nên camera chỉ được gắn một lần [35].

### 3.5. Tối ưu các chức năng kết nối và AI

#### 3.5.1. Chuẩn bị ảnh gửi AI

Bản cũ (H15) giải mã nguyên ảnh rồi tạo thêm một bản sao để thu nhỏ và xoay. Nhóm dùng ImageDecoder để lấy thẳng ảnh có cạnh dài 1.600 px, đúng mức máy chủ cần, và chỉ mở tệp một lần (Đoạn mã 3.3). Ảnh nén lại không mang EXIF nên không gửi kèm tọa độ. ML Kit trên máy chỉ chạy khi dịch vụ AI lỗi hoặc đang tắt. Đánh đổi là người dùng không còn gợi ý danh mục tạm thời trong lúc chờ AI.

*Đoạn mã 3.3. Giải mã thẳng về kích thước cần gửi trong ReceiptImagePreparer.kt (rút gọn)*

```kotlin
val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
    val target = fitLongEdge(info.size.width, info.size.height, 1600)
    decoder.setTargetSize(target.width, target.height)
}
```

#### 3.5.2. Hạn chế gọi AI khi không cần

Thời gian đọc một hóa đơn phần lớn nằm ở mô hình AI, ứng dụng không rút ngắn được, nên cách hiệu quả nhất là tránh gọi lại (H16). Kết quả được lưu thành tệp trên máy với khóa là mã băm SHA-256 của ảnh gốc cùng danh sách danh mục. Nhóm băm ảnh gốc thay vì ảnh đã thu nhỏ để khi trúng cache thì bỏ qua được cả bước giải mã. Cache giữ tối đa 100 kết quả hoặc 2 MB và xóa mục lâu không dùng trước.

Với câu nhập nhanh như "ăn phở 50k hôm qua", ứng dụng thử tách số tiền, ngày và danh mục bằng quy tắc trước, chỉ gửi lên máy chủ khi không chắc chắn. Số viết bằng chữ, ngày cụ thể hoặc từ không rõ chiều thu chi như "lì xì" luôn được chuyển lên máy chủ.

Dịch vụ AI chỉ để mô hình chép lại từng dòng hóa đơn. Phần cộng tiền, trừ giảm giá, cộng thuế và đối chiếu với tổng in trên hóa đơn do mã nguồn thực hiện; nếu lệch thì gắn cờ để người dùng kiểm tra lại.

#### 3.5.3. Danh sách bạn bè và hóa đơn chia

Nhóm hiện thực ba chế độ để tách đóng góp (H17): FULL tải lại toàn bộ rồi mới hiển thị; SWR hiển thị dữ liệu trong Room rồi làm mới ở nền; ETAG thêm yêu cầu có điều kiện. Máy chủ tính ETag từ số bản ghi và thời điểm cập nhật mới nhất bằng một truy vấn, không cần dựng danh sách. Bản ghi bị xóa được giữ dấu vết 30 ngày để các máy khác biết mà xóa theo.

Khi mở ứng dụng, nhiều yêu cầu có thể cùng gặp lỗi hết phiên. Máy chủ thu hồi cả phiên nếu một mã làm mới bị dùng hai lần, nên nhóm khóa bước làm mới bằng Mutex. Kiểm thử với 20 yêu cầu đồng thời cho thấy chỉ có đúng một lần làm mới.

#### 3.5.4. Tìm bạn theo tên người dùng

Ở ứng dụng (H18), nhóm chờ người dùng ngừng gõ 300 ms, hủy yêu cầu đang chạy khi có chữ mới, và lọc ngay trên RAM khi máy chủ đã trả hết kết quả của tiền tố trước đó.

Ở máy chủ, đổi từ tìm chuỗi con sang tìm tiền tố bằng hàm StartsWith của Entity Framework vẫn không dùng được chỉ mục, vì câu lệnh sinh ra là LIKE có tham số kèm ESCAPE. Nhóm viết thêm điều kiện khoảng (tên ≥ cận dưới và tên ≤ cận trên) để SQL Server đi theo chỉ mục. Trường hợp này cho thấy viết đúng cú pháp của thư viện chưa bảo đảm truy vấn được tối ưu, cần xem kế hoạch thực thi như ở mục 3.2.5.

#### 3.5.5. Nhận thông báo và tạo hóa đơn chia

Bản đối chứng dùng WorkManager hỏi máy chủ mỗi 30 giây (H19). Bản mới nhận tin dữ liệu của FCM, hiện thông báo rồi mới làm mới danh sách liên quan bằng yêu cầu có điều kiện.

Khi tạo hóa đơn chia, máy chủ ghi hóa đơn và các thông báo cần gửi trong cùng một giao dịch cơ sở dữ liệu rồi trả lời ngay; một tác vụ nền gửi thông báo sau và thử lại nếu lỗi (H20). Mỗi lần tạo có một khóa chống trùng, nên gửi lại do mất mạng không tạo hóa đơn thứ hai. Tiền được chia bằng số nguyên: phần dư R sau phép chia được cộng 1 đồng cho R người đầu, nên tổng các phần luôn bằng tổng hóa đơn và hai người chia đều lệch nhau nhiều nhất 1 đồng.

### 3.6. Tổng hợp các kỹ thuật

*Bảng 3.2. Tóm tắt các kỹ thuật đã áp dụng*

| Kỹ thuật | Điểm nghẽn | Giải pháp |
| --- | --- | --- |
| Truy vấn có giới hạn, keyset, Paging 3 | H1 | Đưa lọc, sắp xếp, LIMIT xuống SQLite; PagingSource theo keyset |
| FTS4 không dấu | H2 | Chuẩn hóa NFD, đổi đ thành d, MATCH tiền tố |
| Truy vấn widget, bản đồ | H4, H5, H7 | CROSS JOIN, +deleted_at, truy vấn kích hoạt MAX(rowid) |
| Tổng hợp lịch tháng | H6 | SUM, GROUP BY trong SQL; distinctUntilChanged |
| R8 | H8 | Bật thu gọn mã và tài nguyên, luật -keep tối thiểu |
| Bỏ việc lặp lúc khởi động | H14 | Đánh dấu bằng application_id; WorkManager theo yêu cầu |
| Lưu không chờ widget | H9, H13 | Cập nhật widget, ngân sách ở nền và gộp yêu cầu |
| Chụp không chặn | H10 | Mở nút ở onCaptureStarted, chuẩn hóa nền qua Mutex, ResolutionSelector |
| Giải mã đúng kích thước | H10 | ImageDecoder.setTargetSize |
| Vị trí khi chụp | H11 | Vị trí theo phiên, đua nguồn, ưu tiên vị trí mới, hỗ trợ vị trí gần đúng, gắn bù |
| Khởi tạo camera một lần | H12 | Đổi khóa của DisposableEffect |
| Ảnh gửi AI | H15 | ImageDecoder về 1.600 px, mở tệp một lần, ML Kit chỉ dự phòng |
| Hạn chế gọi AI | H16 | Cache theo SHA-256 ảnh gốc; nhập nhanh theo quy tắc trước |
| Đồng bộ danh sách | H17 | Hiển thị từ Room, ETag và 304 |
| Tìm bạn | H18 | Chờ gõ, hủy yêu cầu, lọc trên RAM; điều kiện khoảng ở máy chủ |
| Thông báo | H19, H20 | FCM; hàng đợi gửi nền ở máy chủ |

### 3.7. Kết luận chương

Chương 3 đã trình bày các kỹ thuật tối ưu theo từng nhóm thao tác của người dùng: truy vấn có chỉ mục và giới hạn, khởi động và lưu không chờ việc phụ, tách thời điểm chụp khỏi xử lý ảnh, giảm số lần phải chờ mạng và chờ AI. Chương 4 trình bày kết quả đo.

## CHƯƠNG 4. THỰC NGHIỆM VÀ ĐÁNH GIÁ

### 4.1. Môi trường thử nghiệm

Số đo chính thức được lấy trên điện thoại thật. Máy ảo chỉ dùng cho các phép đo mà máy thật không chạy được và để quan sát xu hướng.

*Bảng 4.1. Môi trường thử nghiệm*

| Thông số | Thiết bị thật | Máy ảo |
| --- | --- | --- |
| Thiết bị | realme RMX3370 | Android Virtual Device Pixel 8 Pro, x86_64 |
| Vi xử lý | Qualcomm Snapdragon 870 | 4 nhân ảo x86_64, GPU giả lập |
| RAM | 8 GB | 2 đến 4 GB |
| Hệ điều hành | Android 13 (ColorOS) | Android 14 (API 34) và API 37 |
| Màn hình | 120 Hz, ngân sách 8,3 ms mỗi khung hình | 60 Hz |
| Ảnh camera | 4608 × 3456 px (16 MP) | Không dùng |
| Vai trò | Số đo chính thức | Số đo tham khảo, xu hướng theo N |

### 4.2. Bộ dữ liệu thử nghiệm

Nhóm không tìm được số liệu công khai về số khoản chi mỗi ngày của người Việt Nam. Số gần nhất là khảo sát của Ngân hàng Dự trữ Liên bang Atlanta năm 2024, khoảng 48 lần thanh toán mỗi người mỗi tháng [36]. Người ghi chép kỹ còn ghi cả các khoản nhỏ như gửi xe hay cà phê, nên có thể lên 8 đến 10 khoản mỗi ngày. Bộ dữ liệu giữ mật độ khoảng 280 giao dịch mỗi tháng và chỉ thay đổi số năm. Dữ liệu được sinh tất định với seed 42: 85% khoản chi, 15% khoản thu; 80% giao dịch có ghi chú tiếng Việt; khoảng 30% có từ 1 đến 3 ảnh, một nửa số ảnh có tọa độ.

*Bảng 4.2. Bộ dữ liệu thử nghiệm*

| Bộ | Số giao dịch | Thời gian | Giao dịch mỗi ngày | Tương ứng |
| --- | --- | --- | --- | --- |
| D1 | 1.000 | 12 tháng | khoảng 2,7 | Người dùng phổ thông, năm đầu |
| D2 | 10.000 | 36 tháng | khoảng 9,1 | Ghi chép kỹ trong 3 năm |
| D2b | 20.000 | 72 tháng | khoảng 9,1 | Ghi chép kỹ trong 6 năm |
| D3 | 50.000 | 179 tháng | khoảng 9,2 | Khoảng 15 năm, dùng làm giới hạn trên |

### 4.3. Bộ kiểm thử và quy trình đo

Mỗi chỉ số được đo bằng một công cụ phù hợp và lặp lại nhiều lần (Bảng 4.3). Trước khi đo, các kiểm thử tương đương nêu ở mục 3.1 phải đạt để bảo đảm bản tối ưu trả về cùng kết quả với bản gốc.

*Bảng 4.3. Công cụ và số lần đo cho từng chỉ số*

| Chỉ số | Công cụ | Số lần đo |
| --- | --- | --- |
| Thời gian truy vấn ở tầng Repository | RepositoryQueryTimingTest | 2 lần làm nóng, 7 lần đo, lấy trung vị |
| Độ trễ lưu một giao dịch | save.create, save.createAndRefresh | 2 lần làm nóng, 7 lần đo |
| Khởi động lạnh trên máy thật | am start -W (TTID) và log Fully drawn (TTFD) | 10 lần, bỏ lần đầu |
| Thời gian khung hình, heap, khởi động trên máy ảo | Macrobenchmark | Theo cấu hình Macrobenchmark |
| Chụp ảnh, chuẩn hóa, native heap | Script adb điều khiển nút chụp, PerfStats, PerfMemory | 5 lượt × 5 lần bấm; chụp 10 ảnh 3 lượt |
| Vị trí khi chụp | Script adb đặt vị trí giả và bật, tắt định vị | 2 đến 3 lượt mỗi tình huống |
| Bấm Lưu khi có widget | Script adb, 2 widget trên màn hình chính | 7 lần |
| Ảnh gửi AI | AiPipelineBenchActivity | 15 lần mỗi chế độ |
| Danh sách bạn, tìm bạn | Script adb điều khiển giao diện, PerfStats | 12 lần mở; 10 lượt gõ |
| Nhận thông báo khi tắt màn hình | Script adb, batterystats | 1 phiên 30 phút mỗi chế độ, 5 sự kiện |
| Đọc hóa đơn | eval_receipts.py, 18 hóa đơn và 8 ảnh khác | 2 lượt mỗi cấu hình |

Trên máy thật, nhóm giữ pin trên 50%, đóng ứng dụng nền và cài lại sạch trước mỗi cấu hình. Khởi động lạnh được đo qua các cấu hình lũy tiến: A0 là bản gốc; A1 thêm các tối ưu dữ liệu; A2a thêm R8; A2 thêm khởi tạo trì hoãn; A3 thêm Baseline Profile.

### 4.4. Kết quả truy vấn theo quy mô dữ liệu

Bảng 4.4 là số đo trên máy thật ở bốn mức dữ liệu. Các phép đo chạy trên bản build debug với cơ sở dữ liệu trong bộ nhớ, nên số này dùng để so sánh tương đối giữa bản gốc và bản tối ưu; thời gian tuyệt đối trên bản phát hành sẽ thấp hơn.

*Bảng 4.4. Thời gian truy vấn theo số giao dịch trên thiết bị thật (ms, trung vị 7 lần)*

| Phép đo | 1.000 | 10.000 | 20.000 | 50.000 | Thay đổi ở 50.000 |
| --- | --- | --- | --- | --- | --- |
| Mở lịch sử, bản gốc | 85,89 | 473,51 | 1.144,19 | 4.981,05 | |
| Mở lịch sử, bản tối ưu | 27,12 | 29,62 | 21,19 | 33,81 | −99,3% |
| Tìm "cafe", bản gốc | 67,35 | 441,90 | 1.134,46 | 5.004,91 | |
| Tìm "cafe", FTS4 | 37,98 | 27,99 | 38,38 | 41,44 | −99,2% |
| Tìm từ không có, bản gốc | 74,49 | 445,06 | 1.144,99 | 6.539,57 | |
| Tìm từ không có, LIKE | 30,96 | 25,81 | 49,12 | 91,33 | −98,6% |
| Tìm từ không có, FTS4 | 21,71 | 18,53 | 17,82 | 31,02 | −99,5% |
| Ảnh cho widget, bản gốc | 30,90 | 319,20 | 853,04 | 5.617,53 | |
| Ảnh cho widget, bản tối ưu | 1,56 | 0,19 | 1,48 | 1,08 | −99,98% |
| Lịch tháng, bản gốc | 12,35 | 24,08 | 19,52 | 24,80 | |
| Lịch tháng, bản tối ưu | 7,02 | 11,56 | 8,74 | 18,94 | −23,6% |

<img src="hinh/do-thi-may-that-theo-n.png" width="640" alt="Thời gian theo số giao dịch" />

*Hình 4.1. Thời gian theo số giao dịch trên thiết bị thật, trục tung theo thang logarit*

Bản gốc tăng gần tuyến tính theo lịch sử. Từ 1.000 lên 50.000 giao dịch, thời gian mở lịch sử tăng khoảng 58 lần, tìm từ không có tăng khoảng 88 lần, và từ mức 20.000 giao dịch (khoảng 6 năm) đã vượt 1 giây. Bản tối ưu gần như không đổi, trong khoảng 18 đến 42 ms, phù hợp với các công thức (2.3), (2.5) và (2.6). Khi tìm từ không có trong dữ liệu, FTS4 nhanh hơn LIKE 66% ở 50.000 giao dịch, vì LIKE vẫn phải đọc hết các ghi chú. Lịch tháng ít khác biệt nhất vì truy vấn cũ đã giới hạn trong một tháng.

Trên máy ảo, thời gian tải trang 40 của màn Tìm kiếm không lớn hơn trang 1, đúng như công thức (2.5). Cũng trên máy ảo, ở bộ D1, bước tối ưu dữ liệu giảm thời gian tìm kiếm trên giao diện từ 77 ms xuống 17 ms và heap đỉnh từ 47,2 MB xuống 22,4 MB.

### 4.5. Kết quả thao tác lưu

*Bảng 4.5. Độ trễ lưu một giao dịch theo số giao dịch trên thiết bị thật (ms, trung vị 7 lần)*

| Phép đo | 1.000 | 10.000 | 20.000 | 50.000 | Thay đổi ở 50.000 |
| --- | --- | --- | --- | --- | --- |
| Chỉ ghi, bản gốc | 10,39 | 9,07 | 4,95 | 12,89 | |
| Chỉ ghi, bản tối ưu | 6,03 | 6,83 | 7,61 | 11,22 | −13,0% |
| Ghi và tính lại các màn hình, bản gốc | 163,64 | 859,25 | 2.035,47 | 12.228,57 | |
| Ghi và tính lại các màn hình, bản tối ưu | 82,39 | 52,38 | 44,49 | 93,67 | −99,2% |

Thao tác ghi gần như không đổi theo N. Phần chậm dần là việc tính lại sau khi ghi: ở bản gốc tăng khoảng 75 lần từ 1.000 lên 50.000 giao dịch, mất 12,2 giây ở 50.000 và vượt mức khoảng 1 giây mà người dùng Cashew phản ánh từ mức 20.000. Bản tối ưu đạt mục tiêu không quá 100 ms ở cả bốn mức.

Trên giao diện, với 2 widget đặt trên màn hình chính, thời gian từ lúc bấm Lưu đến khi màn chi tiết hiện ra giảm từ 265 ms (227 đến 312 ms) xuống 32 ms (24 đến 46 ms), tức giảm 88%. Việc cập nhật widget vẫn diễn ra, mất 48 ms ở nền sau khi đã chuyển màn, thay vì 123 ms nằm trên đường đi của nút Lưu. Càng đặt nhiều widget thì bản gốc càng chậm.

### 4.6. Kết quả khởi động lạnh

Nhóm định đo khởi động bằng Macrobenchmark trên máy thật nhưng không chạy được, vì ColorOS bản Trung Quốc có dịch vụ OplusHansManager đóng băng tiến trình đo. Vì vậy trên máy thật nhóm đo bằng am start -W và log Fully drawn, ở bộ D2b (20.000 giao dịch).

*Bảng 4.6. Khởi động lạnh ở bộ D2b trên thiết bị thật (ms, n = 9)*

| Cấu hình | TTID trung vị (nhỏ nhất–lớn nhất) | So với bước trước | TTFD trung vị (nhỏ nhất–lớn nhất) | So với bước trước |
| --- | --- | --- | --- | --- |
| A0 Bản gốc | 243 (233–268) | | 598 (546–643) | |
| A1 Thêm tối ưu dữ liệu | 252 (240–277) | +3,7% | 606 (545–669) | +1,3% |
| A2a Thêm R8 | 206 (200–232) | −18,3% | 448 (407–483) | −26,1% |
| A2 Thêm khởi tạo trì hoãn | 211 (193–238) | +2,4% | 452 (401–468) | +0,9% |
| A3 Thêm Baseline Profile | 217 (208–239) | +2,8% | 448 (425–471) | −0,9% |

Từ A0 lên A1 không có thay đổi vì màn Home chỉ đọc dữ liệu của một tháng. Bước thêm R8 là cải thiện thật: TTFD giảm 26,1%, TTID giảm 18,3%, và khoảng nhỏ nhất đến lớn nhất của A2a không chồng với A1. Hai bước sau không tạo khác biệt đo được, với lý do đã nêu ở mục 3.3.2. Tính chung từ A0 đến A2, TTID giảm 13,2% và TTFD giảm 24,4%. Cả hai chỉ số đều thấp hơn nhiều so với ngưỡng 5 giây của Android vitals.

Bỏ các việc lặp lại lúc khởi động (mục 3.3.3) giảm thời gian mở cơ sở dữ liệu từ 24 ms xuống 1 ms, số lệnh SQL từ 60 xuống 0 và đưa WorkManager ra khỏi luồng chính. TTID không đổi (206 và 205 ms); TTFD giảm từ 363 xuống 342 ms nhưng các lượt đo còn chồng nhau, nên nhóm không coi đây là cải thiện lớn về thời gian.

### 4.7. Kết quả luồng chụp hóa đơn

Các phép đo dưới đây thực hiện ngày 01/12/2026 trên RMX3370, bản build benchmark, ảnh 16 MP, chỉ gạt công tắc giữa hai chế độ. Thao tác bấm được điều khiển bằng adb, máy úp xuống bàn trong nhà có Wi-Fi.

*Bảng 4.7. Kết quả chụp liên tiếp và chuẩn hóa ảnh trên thiết bị thật*

| Chỉ số | Chế độ cũ | Chế độ mới | Thay đổi |
| --- | --- | --- | --- |
| Thời gian từ lúc chụp đến khi nút mở lại, trung vị (ms) | 1.300 (1.225–1.338) | 455 (434–492) | −65% |
| Số ảnh chụp được khi bấm 5 lần cách nhau 300 ms | 2 | 3 | +1 ảnh mỗi lượt |
| Thời gian bấm xong 10 ảnh (ms) | 15.572 | 6.094 | −61% |
| Thời gian chuẩn hóa một ảnh 16 MP (ms) | 364 (339–404) | 250 (219–278) | −31% |
| Đỉnh native heap tăng thêm khi chuẩn hóa (MB) | +96 | +76 | −21% |
| Đỉnh native heap khi chụp 10 ảnh, có ResolutionSelector (MB) | +96 | +56 | −42% |

Khoảng nhỏ nhất đến lớn nhất của thời gian mở lại nút ở hai chế độ tách biệt hoàn toàn. Khoảng 455 ms còn lại là thời gian CameraX lấy nét và đo sáng cho đến onCaptureStarted, phụ thuộc phần cứng. Mức giảm bộ nhớ đo được thấp hơn tính toán theo (2.9) vì phép đo native heap bao gồm cả các vùng đệm khác ngoài Bitmap.

*Bảng 4.8. Kết quả gắn vị trí khi chụp trên thiết bị thật*

| Tình huống | Chỉ số | Chế độ cũ | Chế độ mới |
| --- | --- | --- | --- |
| Trong nhà, chỉ có vị trí mạng sai số khoảng 150 m | Thời gian có vị trí (ms) | 12.015 | 2.125 |
| | Từ lúc chụp đến khi ảnh có vị trí (ms) | 11.546 | 650 |
| Đổi chỗ từ A sang B cách 7,9 km | Ảnh thứ hai gắn đúng vị trí B | 0/2 (lệch 7.909 m) | 2/2 (lệch 0 m) |
| Chỉ cấp quyền vị trí gần đúng | Ảnh có vị trí | 0/3 | 3/3, có nhãn ±2 km |
| Tắt định vị, chụp, bật lại sau 8 s | Ảnh có vị trí | 0/2 | 2/2, gắn bù khoảng 1,9 s sau khi bật |

Các tình huống đổi chỗ, vị trí trong nhà và quyền gần đúng dùng vị trí giả do script đặt, nên kết quả kiểm tra logic chọn và sửa vị trí, không đo chất lượng tín hiệu thật. Ở tình huống trong nhà, 2,1 giây của chế độ mới gồm cả thời gian script đẩy vị trí mạng và 1,5 giây chờ xem có vị trí tốt hơn.

Với màn chụp, thời gian từ lúc mở màn đến khi khung ngắm có hình giảm từ 695 ms xuống 668 ms (−4%), hai khoảng đo chồng nhau. Lợi ích thật của thay đổi này là camera chỉ được khởi tạo một lần thay vì hai lần.

### 4.8. Kết quả phần kết nối và AI

Các phép đo dưới đây thực hiện ngày 07/12/2026 trên cùng máy RMX3370, bản build benchmark, với cơ sở dữ liệu 50.005 giao dịch. Máy chủ chạy trên máy tính nối qua cáp USB. Mạng 3G được giả lập trong ứng dụng với độ trễ 200 ms, tải xuống 3 Mbps và tải lên 1,5 Mbps.

#### 4.8.1. Ảnh gửi AI và đọc hóa đơn

*Bảng 4.9. Chuẩn bị ảnh 12 MP để gửi AI trên thiết bị thật (trung vị, n = 15)*

| Chỉ số | Chế độ cũ | Chế độ mới (JPEG) | Thử WebP | Thay đổi (JPEG) |
| --- | --- | --- | --- | --- |
| Thời gian chuẩn bị (ms) | 147 (139–159) | 78 (58–83) | 222 (214–237) | −46,9% |
| Đỉnh native heap tăng thêm (KB) | 72.709 | 20.706 | 20.706 | −71,5% |
| Dung lượng gửi (byte) | 412.994 | 235.197 | 127.862 | −43,1% |

Ảnh dùng để đo do công cụ sinh nên dung lượng tuyệt đối có thể khác ảnh hóa đơn thật. WebP nhỏ hơn nhưng mã hóa chậm gần gấp ba JPEG nên nhóm không chọn.

Việc đọc hóa đơn được đo với mô hình gemini-3.5-flash-lite trên 18 hóa đơn tiền Việt, chủ yếu lấy từ Internet. Đáp án được ghi trước khi chạy mô hình.

*Bảng 4.10. Kết quả đọc 18 hóa đơn*

| Chỉ số | Đầu ra đầy đủ | Đầu ra rút gọn |
| --- | --- | --- |
| Đúng tổng tiền | 17/18 | 17/18 |
| Sai tổng tiền mà không gắn cờ kiểm tra lại | 0 | 0 |
| Số token đầu ra trung bình | 627 | 548 |
| Độ trễ trung vị (ms) | 2.096 | 2.133 |

Trường hợp sai là một hóa đơn có thuế VAT 100%: mô hình lấy tổng trước thuế và hệ thống đã gắn cờ. Rút gọn đầu ra giảm 12,6% số token nhưng không nhanh hơn đo được, nên nhóm giữ cấu hình đầy đủ. Mỗi cấu hình gọi 36 lần, trong đó 2 và 5 lần không được trả lời do giới hạn của gói miễn phí; mỗi hóa đơn đều có ít nhất một lần được trả lời.

Nhóm thử thêm 8 ảnh khác, mỗi ảnh hai lần. Với 6 ảnh đồ ăn, đồ uống, mô hình gợi ý danh mục và ghi chú như "Bún bò", "Bánh giò" và để trống số tiền ở cả 12 lần gọi. Với 2 ảnh chuyển khoản đã che thông tin cá nhân, số tiền đúng cả 4 lần.

Với nhập nhanh, bộ 100 câu đầu tiên do chính người viết quy tắc soạn cho kết quả đúng 100%, không đủ khách quan. Nhóm lập bộ 120 câu khác, soạn mà không xem mã quy tắc. Trên bộ này, 95 câu (79,2%) được xử lý ngay trên máy, số tiền đúng 95/95, danh mục đúng 86/95 (90,5%). Sau khi sửa hai lỗi về ngày cụ thể và từ hai chiều, tỷ lệ xử lý trên máy còn 76,7% và loại thu chi đúng 92/92; số sau khi sửa chỉ để tham khảo vì nhóm đã xem bộ câu này.

#### 4.8.2. Danh sách bạn và tìm bạn

*Bảng 4.11. Mở danh sách 56 bạn trên thiết bị thật (trung vị, n = 12)*

| Chỉ số | FULL | SWR | ETAG | ETAG so với FULL |
| --- | --- | --- | --- | --- |
| TTFD, mạng cục bộ (ms) | 80 (48–129) | 31,5 (24–43) | 30 (13–42) | −62,5% |
| TTFD, 3G giả lập (ms) | 538,5 (524–758) | 30 (16–38) | 29 (20–39) | −94,6% |
| Dữ liệu tải qua 12 lần mở (byte) | 258.096 | 258.096 | 0 | −100% |

Hiển thị từ Room giúp thời gian chờ không còn phụ thuộc mạng, đúng với (2.10). ETag không làm màn hình hiện nhanh hơn SWR mà giảm lượng dữ liệu: cả 12 lần mở đều nhận 304.

*Bảng 4.12. Tìm bạn trên 3G giả lập và ở máy chủ*

| Chỉ số | Chế độ cũ | Chế độ mới |
| --- | --- | --- |
| Số yêu cầu khi gõ nhanh 10 ký tự | 9 | 1 |
| Số yêu cầu khi gõ chậm 10 ký tự | 9 | 7 |
| Số trang SQL Server phải đọc, tiền tố dài, 100.007 người dùng | 2.287 | 15 |
| Số trang SQL Server phải đọc, không có kết quả | 2.275 | 3 |

Hai dòng cuối so cách dùng StartsWith với điều kiện khoảng. Lợi ích phụ thuộc tốc độ gõ: khi gõ chậm hơn 300 ms mỗi ký tự, chỉ hai ký tự cuối được lọc trên RAM. Độ trễ của câu tìm cuối khi gõ nhanh gần như không đổi (khoảng 220 ms, chưa kể 300 ms chờ gõ).

#### 4.8.3. Thông báo khi tắt màn hình

Mỗi chế độ chạy một phiên 30 phút, màn hình tắt, máy chủ tạo 5 hóa đơn chia ở các phút 3, 9, 15, 21 và 27.

*Bảng 4.13. Nhận thông báo khi tắt màn hình trên thiết bị thật*

| Chỉ số | Hỏi mỗi 30 giây | FCM |
| --- | --- | --- |
| Số thông báo nhận được trong phiên | 0/5 | 5/5 |
| Độ trễ trung vị (ms) | Không nhận được | 2.157 (1.379–2.275) |
| Năng lượng ứng dụng dùng, ước tính (mAh) | 0,015 | 0,163 |

Kết quả khác với dự đoán ban đầu. Trên máy này polling không tốn pin vì nó không được chạy: OplusHansManager đóng băng ứng dụng khoảng 9 giây sau khi tắt màn hình. FCM đánh thức được ứng dụng, xử lý xong thì ứng dụng lại bị đóng băng. Vì vậy lợi ích đo được của FCM ở đây là thông báo đến nơi, không phải tiết kiệm pin. Một phiên polling trước đó bị loại vì màn hình tự sáng giữa chừng.

Ở máy chủ, với giả định mỗi lần gửi thông báo mất 100 ms, thời gian tạo hóa đơn cho 20 người giảm từ 2.035 ms xuống 23 ms khi chuyển việc gửi sang hàng đợi (n = 10). Con số này phụ thuộc vào giả định nêu trên.

### 4.9. Hạn chế

* Phép đo truy vấn trên máy thật chạy ở bản debug với cơ sở dữ liệu trong bộ nhớ, nên chỉ dùng để so sánh tương đối. FTS4 hiện chỉ khớp tiền tố của từ.
* Mọi số đo trên máy thật được lấy trên một điện thoại tầm cao chạy ColorOS. Trên máy này Macrobenchmark không chạy được, nên thời gian khung hình và heap trên giao diện chỉ có số của máy ảo; Baseline Profile cũng không được hệ điều hành áp dụng. Chưa kiểm chứng trên máy cấu hình thấp.
* Các phép đo luồng chụp có số lượt ít, thao tác bấm chạy qua adb thay cho người dùng, máy đặt úp nên ảnh tối và lấy nét lâu hơn khi chụp ngoài trời.
* Dung lượng ảnh chưa được đo thật vì bộ dữ liệu dùng liên kết cứng tới 12 ảnh mẫu. Theo ước tính khoảng 1 MB mỗi ảnh, bộ D3 cần khoảng 30 GB, tức bộ nhớ trong có thể đầy trước khi truy vấn trở nên chậm.
* Sau R8, APK còn khoảng 47 MiB, chủ yếu là thư viện native của ML Kit và CameraX. Phần mở rộng làm APK tăng thêm 0,9%.
* Phần kết nối và AI đo với máy chủ trên cùng máy tính và mạng giả lập; mỗi chế độ thông báo mới có một phiên đo. Bộ ảnh thử AI còn nhỏ, gồm 18 hóa đơn và 8 ảnh khác. Ảnh được gửi sang dịch vụ của Google nên người dùng phải chủ động bật chức năng này.

### 4.10. Kết luận chương

Chương 4 đã trình bày kết quả đo trên thiết bị thật và máy ảo. Các truy vấn chính của bản tối ưu gần như không phụ thuộc số giao dịch, trong khi bản gốc tăng tuyến tính và vượt 1 giây từ mức 20.000 giao dịch. R8 là kỹ thuật duy nhất tạo khác biệt rõ về thời gian khởi động. Luồng chụp hóa đơn rút ngắn thời gian chờ nút khoảng 65% và gắn đúng vị trí trong các tình huống mà bản gốc thất bại. Ở phần mở rộng, danh sách bạn hiện ra không phụ thuộc mạng, thông báo đến được khi màn hình tắt và 17 trên 18 hóa đơn được đọc đúng tổng tiền. Một số kỹ thuật không mang lại khác biệt đo được và đã được ghi nhận cùng lý do.

## KẾT LUẬN

**Kết quả đạt được**

Đề tài đã đặt bài toán hiệu năng của ứng dụng quản lý chi tiêu offline-first vào bức tranh chung của hiệu năng di động và chọn tập trung vào dữ liệu cục bộ khi quy mô tăng, cùng với khởi động, luồng chụp hóa đơn và các chức năng kết nối. Nhóm xây dựng cách đo tách đóng góp của từng kỹ thuật bằng mười bốn công tắc trên cùng một bản cài, bộ dữ liệu sinh tất định ở bốn mức từ 1.000 đến 50.000 giao dịch và bộ kiểm thử tương đương kết quả.

Ở 50.000 giao dịch trên thiết bị thật, thời gian mở lịch sử giảm từ 4.981,05 ms xuống 33,81 ms (−99,3%), tìm từ không có giảm từ 6.539,57 ms xuống 31,02 ms (−99,5%), thao tác lưu và tính lại giảm từ 12.228,57 ms xuống 93,67 ms (−99,2%). Bật R8 giảm TTFD khởi động lạnh 26,1%. Bấm Lưu khi có widget giảm từ 265 ms xuống 32 ms. Trong luồng chụp, thời gian chờ nút mở lại giảm khoảng 65%, chụp 10 ảnh nhanh hơn 61%, đỉnh native heap giảm 21% đến 42%.

Ở phần mở rộng, chuẩn bị ảnh gửi AI nhanh hơn 46,9% và giảm 71,5% đỉnh native heap; danh sách bạn trên 3G giả lập hiện sau 29 ms thay vì 538,5 ms; khi tắt màn hình, số thông báo nhận được tăng từ 0/5 lên 5/5.

Ngoài các kết quả trên, nhóm ghi nhận những kỹ thuật không có tác dụng trong điều kiện của đề tài: cột ảnh tính sẵn, gắn @Immutable hàng loạt, khởi tạo trì hoãn, Baseline Profile trên ColorOS và rút gọn đầu ra của mô hình AI.

**Hạn chế**

Số đo chính thức mới lấy trên một điện thoại. Các tình huống vị trí dùng vị trí giả, phần kết nối đo với máy chủ cục bộ và mạng giả lập. Chưa đo dung lượng ảnh thật.

**Hướng phát triển**

Nhóm dự kiến đo lại trên nhiều thiết bị, nhất là máy cấu hình thấp và máy chạy Android gốc để có số liệu Macrobenchmark và Baseline Profile; đưa các phép đo truy vấn và kế hoạch thực thi vào quy trình kiểm thử tự động. Về tính năng, các hướng tiếp theo đều có bài toán tối ưu riêng: tạo hóa đơn chia khi mất mạng rồi tự gửi lại; chia tiền theo từng món đọc được từ hóa đơn; gom cụm ảnh trên bản đồ; sao lưu theo luồng thay vì nạp cả tệp vào bộ nhớ; nhận dạng hóa đơn ngay trên máy để không phải gửi ảnh ra ngoài.

## TÀI LIỆU THAM KHẢO

- [1] Cashew, "Transaction insert lag scales with database size," GitHub issue #1090. [Online]. Available: https://github.com/jameskokoska/Cashew/issues/1090
- [2] Simplifi Community, "Slow Performance after importing years worth of transactions." [Online]. Available: https://community.simplifimoney.com/discussion/comment/20105
- [3] Expensify Help, "Create an expense." [Online]. Available: https://help.expensify.com/articles/new-expensify/expenses-and-payments/Create-an-expense
- [4] J. Nielsen, "Response Times: The 3 Important Limits," Nielsen Norman Group. [Online]. Available: https://www.nngroup.com/articles/response-times-3-important-limits/
- [5] Google, "App startup time," Android Developers. [Online]. Available: https://developer.android.com/topic/performance/vitals/launch-time
- [6] Laws of UX, "Doherty Threshold." [Online]. Available: https://lawsofux.com/doherty-threshold/
- [7] Google, "ANRs," Android vitals, Android Developers. [Online]. Available: https://developer.android.com/google/play/vitals/anr
- [8] SQLite Consortium, "Query Planning and EXPLAIN QUERY PLAN," SQLite Documentation. [Online]. Available: https://www.sqlite.org/eqp.html
- [9] SQLite Consortium, "The SQLite Query Optimizer Overview," SQLite Documentation. [Online]. Available: https://www.sqlite.org/optoverview.html
- [10] SQLite Consortium, "SQLite FTS3 and FTS4 Extensions," SQLite Documentation. [Online]. Available: https://www.sqlite.org/fts3.html
- [11] Google, "Save data in a local database using Room," Android Developers. [Online]. Available: https://developer.android.com/training/data-storage/room
- [12] JetBrains, "Asynchronous Flow," Kotlin Documentation. [Online]. Available: https://kotlinlang.org/docs/flow.html
- [13] Google, "Jetpack Compose performance and stability," Android Developers. [Online]. Available: https://developer.android.com/develop/ui/compose/performance/stability
- [14] Google, "Shrink, obfuscate, and optimize your app (R8)," Android Developers. [Online]. Available: https://developer.android.com/build/shrink-code
- [15] Google, "Overview of Baseline Profiles," Android Developers. [Online]. Available: https://developer.android.com/topic/performance/baselineprofiles/overview
- [16] Google, "Managing Bitmap memory," Android Developers. [Online]. Available: https://developer.android.com/topic/performance/graphics/manage-memory
- [17] Google, "ImageDecoder," Android API Reference. [Online]. Available: https://developer.android.com/reference/android/graphics/ImageDecoder
- [18] Google, "ImageCapture," Android API Reference. [Online]. Available: https://developer.android.com/reference/androidx/camera/core/ImageCapture
- [19] Google, "Build an offline-first app," Android Developers. [Online]. Available: https://developer.android.com/topic/architecture/data-layer/offline-first
- [20] Google, "Retrieve the current location," Android Developers. [Online]. Available: https://developer.android.com/develop/sensors-and-location/location/retrieve-current
- [21] Google, "Location strategies" (bản lưu trữ), Android Developers. [Online]. Available: https://web.archive.org/web/20200103152017/https://developer.android.com/guide/topics/location/strategies
- [22] Google, "Optimize location for battery," Android Developers. [Online]. Available: https://developer.android.com/develop/sensors-and-location/location/battery
- [23] M. Nottingham, "HTTP Cache-Control Extensions for Stale Content," RFC 5861, IETF, May 2010. [Online]. Available: https://www.rfc-editor.org/rfc/rfc5861
- [24] R. Fielding, M. Nottingham, and J. Reschke, "HTTP Semantics," RFC 9110, IETF, June 2022. [Online]. Available: https://www.rfc-editor.org/rfc/rfc9110
- [25] N. Balasubramanian, A. Balasubramanian, and A. Venkataramani, "Energy consumption in mobile phones: a measurement study and implications for network applications," in Proc. ACM IMC, 2009, pp. 280–293.
- [26] Google, "Optimize for Doze and App Standby," Android Developers. [Online]. Available: https://developer.android.com/training/monitoring-device-state/doze-standby
- [27] Google, "About FCM messages," Firebase Documentation. [Online]. Available: https://firebase.google.com/docs/cloud-messaging/concept-options
- [28] Google, "Load large bitmaps efficiently," Android Developers. [Online]. Available: https://developer.android.com/topic/performance/graphics/load-bitmap
- [29] SQLite Consortium, "PRAGMA Statements," SQLite Documentation. [Online]. Available: https://www.sqlite.org/pragma.html
- [30] SQLite Consortium, "Transaction," SQLite Documentation. [Online]. Available: https://www.sqlite.org/lang_transaction.html
- [31] Google, "Custom WorkManager configuration and initialization," Android Developers. [Online]. Available: https://developer.android.com/develop/background-work/background-tasks/persistent/configuration/custom-configuration
- [32] Google, "Best practices for coroutines in Android," Android Developers. [Online]. Available: https://developer.android.com/kotlin/coroutines/coroutines-best-practices
- [33] Google, "CameraX configuration options," Android Developers. [Online]. Available: https://developer.android.com/media/camera/camerax/configuration
- [34] Google, "Request location permissions," Android Developers. [Online]. Available: https://developer.android.com/develop/sensors-and-location/location/permissions
- [35] Google, "Side-effects in Compose," Android Developers. [Online]. Available: https://developer.android.com/develop/ui/compose/side-effects
- [36] Federal Reserve Bank of Atlanta, "2024 Survey and Diary of Consumer Payment Choice." [Online]. Available: https://www.atlantafed.org/banking-and-payments/consumer-payments/survey-and-diary-of-consumer-payment-choice/2024-survey-and-diary
