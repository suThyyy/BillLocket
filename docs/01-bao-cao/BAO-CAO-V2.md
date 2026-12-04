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
| FTS4 | Full-Text Search phiên bản 4, phần mở rộng tìm kiếm toàn văn của SQLite |
| GPS | Global Positioning System, hệ thống định vị toàn cầu |
| KPI | Key Performance Indicator, chỉ số mục tiêu |
| MP | Megapixel, triệu điểm ảnh |
| N | Số giao dịch có trong cơ sở dữ liệu |
| P90 | Phân vị thứ 90 |
| PSS | Proportional Set Size, bộ nhớ tiến trình chiếm theo tỷ lệ |
| R8 | Trình thu gọn và tối ưu mã của Android Gradle Plugin |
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

Bố cục báo cáo gồm:

*Chương 1. Tổng quan đề tài:* bức tranh chung về hiệu năng ứng dụng di động, vị trí của đề tài trong bức tranh đó, ứng dụng BillLocket và các điểm nghẽn trước khi tối ưu.

*Chương 2. Cơ sở lý thuyết:* ngân sách khung hình, độ phức tạp truy vấn SQLite, tìm kiếm toàn văn, cơ chế phát lại dữ liệu của Room, quá trình khởi động, R8, bộ nhớ Bitmap và định vị.

*Chương 3. Triển khai các giải pháp tối ưu trên BillLocket.*

*Chương 4. Thực nghiệm và đánh giá:* môi trường, bộ dữ liệu, bộ kiểm thử, kết quả đo và hạn chế.

## CHƯƠNG 1. TỔNG QUAN ĐỀ TÀI

### 1.1. Đặt vấn đề

Các ứng dụng quản lý chi tiêu hiện nay chia thành hai loại. Loại thứ nhất lưu dữ liệu trên máy chủ, ứng dụng chỉ tải về từng trang nhỏ. Loại thứ hai lưu toàn bộ dữ liệu trên thiết bị và chỉ đồng bộ khi cần. Loại thứ hai không phụ thuộc mạng, phản hồi nhanh và giữ dữ liệu riêng tư hơn, nhưng không có máy chủ phân trang hay tính tổng hộ. Nếu ứng dụng nạp cả bảng giao dịch vào bộ nhớ rồi lọc bằng mã Kotlin, thời gian xử lý sẽ tăng theo số giao dịch.

Vấn đề này đã xuất hiện ở nhiều ứng dụng cùng loại. Cashew, một ứng dụng quản lý chi tiêu offline-first dùng SQLite, ghi nhận trong issue #1090 rằng việc thêm một giao dịch trễ khoảng 1 giây khi có hơn 2.000 bản ghi và giật rõ ở khoảng 13.000 bản ghi. Nguyên nhân được chỉ ra là thiếu chỉ mục, truy vấn LIMIT 100000 và 62 luồng dữ liệu chạy lại sau mỗi lần ghi [1]. Người dùng Simplifi phản ánh ứng dụng chậm sau khoảng 36.000 giao dịch [2]; người dùng GnuCash và Money Manager Ex được khuyên lưu trữ bớt các năm cũ [3], [4]; BudgetFlow mất khoảng 5 giây để cập nhật số dư [5]. Có thể thấy khi dữ liệu tăng theo năm, các lỗi thường lặp lại theo cùng một vài mẫu: thiếu chỉ mục, truy vấn không giới hạn, tính tổng ở tầng ứng dụng và một lần ghi làm mọi màn hình tính lại.

Ngoài dữ liệu, ứng dụng chụp hóa đơn còn có hai yêu cầu riêng. Người dùng thường chụp nhiều hóa đơn liên tiếp ở quầy thu ngân, nên nút chụp không được khóa lâu. Ảnh cần được gắn vị trí, trong khi tín hiệu GPS trong nhà thường yếu hoặc đến muộn. Các ứng dụng như Expensify, Zoho Expense hay Adobe Scan đều tách bước chụp khỏi bước xử lý ảnh và không bắt người dùng chờ GPS [6], [7], [8].

### 1.2. Bức tranh tổng thể về hiệu năng ứng dụng di động

Hiệu năng của một ứng dụng Android gồm nhiều mảng khác nhau. Mỗi mảng có chỉ số đo, công cụ và nhóm kỹ thuật riêng. Hình 1.1 đặt các mảng này cạnh nhau và đánh dấu phần đề tài tập trung.

<img src="hinh/buc-tranh-tong-the.png" width="640" alt="Các mảng hiệu năng" />

*Hình 1.1. Các mảng hiệu năng của ứng dụng di động và phạm vi của đề tài*

*Bảng 1.1. Các mảng hiệu năng và vị trí của đề tài*

| Mảng | Kỹ thuật tiêu biểu | Vị trí trong đề tài |
| --- | --- | --- |
| Dữ liệu cục bộ và I/O | Chỉ mục, giới hạn truy vấn, phân trang, tìm kiếm toàn văn, tổng hợp trong cơ sở dữ liệu | Trọng tâm, mục 3.2 |
| Luồng dữ liệu phản ứng | Lọc phát lại trùng, truy vấn hẹp, ổn định Compose | Trọng tâm, mục 3.2 và 3.3 |
| Khởi động | Khởi tạo trì hoãn, R8, Baseline Profile | Trọng tâm, mục 3.3 |
| Bộ nhớ và xử lý ảnh | Giải mã đúng kích thước, xử lý ở nền, cache ảnh | Trọng tâm, mục 3.4 |
| Dựng hình | Ngân sách khung hình, ảo hóa danh sách, overdraw | Ngoài phạm vi |
| Mạng | Cache HTTP, CDN, gộp yêu cầu | Ngoài phạm vi |
| Năng lượng | Gộp tác vụ nền, hạn chế dùng GPS | Ngoài phạm vi, chỉ áp dụng khi tắt GPS sớm |
| Kích thước ứng dụng | R8, App Bundle | Số liệu phụ của R8 |

BillLocket không có máy chủ nên mảng mạng nằm ngoài phạm vi. Mảng dựng hình (overdraw, layout) đã được nhiều đề tài khác khai thác, đồng thời các màn hình của BillLocket dùng LazyColumn có sẵn cơ chế ảo hóa danh sách, vì vậy nhóm không đặt mảng này làm trọng tâm. Nhóm chọn tập trung vào dữ liệu cục bộ khi quy mô tăng, vì đây là mảng gắn trực tiếp với đặc điểm offline-first và là nguyên nhân chính của các phản ánh nêu ở mục 1.1.

### 1.3. Ứng dụng BillLocket

BillLocket là ứng dụng nhật ký chi tiêu trên Android, chạy hoàn toàn ngoại tuyến. Người dùng chụp ảnh hóa đơn, nhập số tiền và danh mục; ứng dụng hiển thị lịch sử, lịch tháng, thống kê, bản đồ ảnh và các widget trên màn hình chính. Room (SQLite) là nguồn dữ liệu duy nhất, ảnh được lưu trong thư mục riêng của ứng dụng. Mã nguồn tổ chức theo kiến trúc phân lớp như Hình 1.2.

<img src="hinh/kien-truc.png" width="560" alt="Kiến trúc BillLocket" />

*Hình 1.2. Kiến trúc phân lớp của BillLocket*

*Bảng 1.2. Công nghệ chính của BillLocket*

| Thành phần | Công nghệ |
| --- | --- |
| Ngôn ngữ, giao diện | Kotlin 2.0.21, Jetpack Compose, Material 3 |
| Dữ liệu, phân trang | Room 2.7.1 (8 bảng, gồm bảng ảo FTS4), Paging 3.3.6 |
| Bất đồng bộ, tiêm phụ thuộc | Coroutines, Flow, StateFlow, Hilt 2.51.1 |
| Ảnh, camera, bản đồ | CameraX 1.4.2, Coil 3, Google Maps Compose, ML Kit |
| Widget, tác vụ nền | Glance 1.1.1, WorkManager 2.10.2 |
| Đo lường | Macrobenchmark 1.5.0, Baseline Profile 1.4.1, Tracing 1.2.0 |

Một số phần của ứng dụng đã được làm tốt từ trước và được giữ làm đối chứng: màn Thống kê đã tính tổng bằng SQL, ảnh nhập vào được thu về cạnh dài 2.560 px, Coil có cache bộ nhớ và cache đĩa, ô tìm kiếm có debounce 250 ms.

### 1.4. Các điểm nghẽn trước khi tối ưu

Nhóm rà soát mã nguồn theo các mẫu lỗi đã nêu ở mục 1.1 và theo từng thao tác người dùng hay làm. Bảng 1.3 tổng hợp các điểm nghẽn tìm được.

*Bảng 1.3. Các điểm nghẽn hiệu năng xác định trong mã nguồn*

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

Ở 50.000 giao dịch, màn Tìm kiếm của bản gốc vẫn hiện vòng tải sau 7 giây (Hình 1.3).

<img src="../assets/perf/baseline-emulator-api37/n50000-search-loading-7s.png" width="200" alt="Màn Tìm kiếm đang tải" />

*Hình 1.3. Màn Tìm kiếm của bản gốc vẫn đang tải sau 7 giây với 50.000 giao dịch (máy ảo)*

### 1.5. Mục tiêu, phạm vi và phương pháp

Mục tiêu của đề tài là xử lý các điểm nghẽn ở Bảng 1.3 bằng kỹ thuật chuẩn của Android và SQLite, đo được mức cải thiện của từng kỹ thuật và kiểm tra rằng kết quả hiển thị không thay đổi sau tối ưu. Nhóm chia công việc theo ba thao tác của người dùng:

* Dùng ứng dụng nhiều năm vẫn nhanh: mở lịch sử, tìm hóa đơn cũ, xem lịch tháng và widget khi dữ liệu tăng từ 1.000 lên 50.000 giao dịch.
* Mở ứng dụng và bấm Lưu không phải chờ: khởi động lạnh và độ trễ lưu một giao dịch.
* Chụp hóa đơn liên tiếp không bị khựng và ảnh có vị trí đúng.

Các ngưỡng dùng làm mục tiêu được lấy từ tài liệu công khai (Bảng 1.4).

*Bảng 1.4. Ngưỡng tham chiếu và mục tiêu của đề tài*

| Chỉ số | Ngưỡng tham chiếu | Mục tiêu của đề tài |
| --- | --- | --- |
| Truy vấn lịch sử, tìm kiếm | Phản hồi dưới 1 s để không ngắt mạch thao tác [9] | Không tăng theo N, dưới 100 ms ở 50.000 giao dịch |
| Lưu một giao dịch | Cashew bị phản ánh ở mức khoảng 1 s [1] | Không quá 100 ms ở mọi mức dữ liệu |
| Khởi động lạnh | Android vitals coi từ 5 s trở lên là chậm [10] | Dưới 5 s và không tăng theo N |
| Mở lại nút chụp | 0,4 s giữ nhịp thao tác [11]; 1 s giữ mạch suy nghĩ [9] | Dưới 1 s |

Về phương pháp, nhóm phân tích độ phức tạp của từng cách làm, sau đó đo lặp trên cùng thiết bị, cùng bộ dữ liệu sinh tất định và cùng bản cài. Mỗi số đo là trung vị của nhiều lần chạy, kèm khoảng nhỏ nhất đến lớn nhất khi cần so sánh độ ổn định. Mức thay đổi được tính bằng (sau − trước) / trước × 100%, giá trị âm là giảm.

### 1.6. Kết luận chương

Chương 1 đã trình bày bài toán hiệu năng của ứng dụng quản lý chi tiêu offline-first khi dữ liệu tăng theo năm, đặt đề tài vào bức tranh chung của hiệu năng di động và xác định các điểm nghẽn cụ thể trong BillLocket. Chương 2 trình bày cơ sở lý thuyết cho các kỹ thuật sẽ áp dụng.

## CHƯƠNG 2. CƠ SỞ LÝ THUYẾT

### 2.1. Ngân sách khung hình

Ở mỗi nhịp VSYNC, Compose chạy ba pha Composition, Layout và Drawing trên luồng chính, sau đó RenderThread gửi lệnh vẽ cho GPU. Thời gian tối đa cho một khung hình ở tần số quét f là:

$$\Delta t_{\text{frame}}(f) = \frac{1000}{f}\text{ (ms)} \qquad (2.1)$$

Ở 60 Hz ngân sách là 16,67 ms, ở 120 Hz chỉ còn 8,33 ms. Khung hình không xong trước VSYNC kế tiếp sẽ bị bỏ và người dùng thấy giật. Nếu luồng chính bị chặn liên tục 5 giây, hệ thống báo lỗi ANR [12]. Vì vậy các thao tác đọc cơ sở dữ liệu và xử lý danh sách lớn phải chạy ngoài luồng chính và phải có thời gian ngắn.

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

Lệnh EXPLAIN QUERY PLAN cho biết SQLite thực hiện truy vấn theo cách nào. SCAN nghĩa là quét cả bảng, SEARCH ... USING INDEX nghĩa là đi theo chỉ mục, còn USE TEMP B-TREE FOR ORDER BY nghĩa là phải dựng cây tạm để sắp xếp [13]. Khi không có thống kê từ lệnh ANALYZE, SQLite có thể chọn nhầm một chỉ mục có độ chọn lọc thấp, ví dụ chỉ mục trên cột deleted_at trong khi gần như mọi dòng đều có deleted_at rỗng [14]. Có thể viết +deleted_at để SQLite không dùng chỉ mục trên cột này, hoặc dùng CROSS JOIN để cố định thứ tự kết bảng.

### 2.3. Tìm kiếm toàn văn FTS4

Điều kiện LIKE '%từ%' không dùng được B-tree vì ký tự % ở đầu, nên phải đọc toàn bộ N ghi chú với độ dài L, chi phí O(N·L). FTS4 dựng chỉ mục đảo: mỗi từ trong tập từ vựng kích thước V trỏ tới danh sách bản ghi chứa từ đó [15]. Toán tử MATCH tra từ rồi đọc đúng m bản ghi khớp:

$$T_{\text{FTS}}(V, m) = O(\log V + m) \qquad (2.6)$$

Bộ tách từ mặc định của FTS4 chỉ chuyển chữ thường cho ký tự ASCII và không bỏ dấu tiếng Việt. Vì vậy "ca phe" không khớp với "Cà phê", và chữ đ không được coi là d. Muốn tìm không dấu, văn bản phải được chuẩn hóa theo cùng một cách cả khi ghi vào chỉ mục và khi tìm.

### 2.4. Phát lại dữ liệu của Room và ổn định Compose

Room theo dõi thay đổi theo bảng, không theo dòng. Mỗi lệnh INSERT, UPDATE hoặc DELETE vào bảng transactions khiến mọi Flow đọc bảng đó chạy lại truy vấn, kể cả khi dòng thay đổi nằm ngoài điều kiện lọc [16]. Ví dụ người dùng đang xem lịch tháng này nhưng vừa ghi một giao dịch vào tháng trước, truy vấn lịch tháng này vẫn chạy lại và phát ra cùng một kết quả. Nếu không lọc bằng distinctUntilChanged() trên dữ liệu so sánh theo giá trị, kết quả trùng sẽ đi tiếp xuống ViewModel và giao diện [17].

Compose bỏ qua một hàm composable khi tham số không đổi. Từ Kotlin 2.0.20, chế độ Strong Skipping được bật mặc định: mọi composable đều có thể bỏ qua, tham số ổn định được so bằng equals(), tham số không ổn định được so theo tham chiếu [18]. Khi đó việc cần làm là tránh tạo đối tượng mới ở mỗi lần dựng lại và tránh truyền cả đối tượng trạng thái lớn xuống các hàm con.

### 2.5. Khởi động ứng dụng, R8 và Baseline Profile

Khởi động lạnh là trường hợp tiến trình chưa tồn tại, cũng là trường hợp chậm nhất. TTID là thời điểm khung hình đầu tiên vẽ xong, TTFD là thời điểm dữ liệu đầu tiên hiển thị đủ và ứng dụng gọi reportFullyDrawn() [10]:

$$\text{TTID} = T_{\text{process}} + T_{\text{app\_init}} + T_{\text{activity}} + T_{\text{first\_frame}} \qquad (2.7)$$

$$\text{TTFD} = \text{TTID} + T_{\text{async\_data}} \qquad (2.8)$$

Trong đó $T_{\text{process}}$ là thời gian tạo tiến trình, $T_{\text{app\_init}}$ là thời gian chạy Application.onCreate và các thư viện khởi tạo cùng, $T_{\text{activity}}$ là thời gian tạo Activity đầu tiên, $T_{\text{first\_frame}}$ là thời gian vẽ khung hình đầu, còn $T_{\text{async\_data}}$ là thời gian truy vấn dữ liệu đầu tiên cho màn hình chính.

Khởi tạo trì hoãn giảm $T_{\text{app\_init}}$ bằng cách chỉ tạo đối tượng khi thật sự cần. Những việc chỉ cần làm một lần nhưng nằm trong $T_{\text{app\_init}}$ hoặc trong lần mở cơ sở dữ liệu đầu tiên sẽ lặp lại ở mọi lần khởi động nếu không được đánh dấu để bỏ qua.

R8 là trình thu gọn và tối ưu mã của Android Gradle Plugin [19]. R8 làm việc trên bytecode (các tệp .class và .dex bên trong JAR, AAR), vì vậy nó xử lý được cả thư viện bên thứ ba không có mã nguồn. R8 bắt đầu từ các điểm vào của ứng dụng, gồm Activity, Service, Receiver khai báo trong manifest và các lớp được giữ bằng luật -keep, rồi lần theo lời gọi để tìm những lớp và phương thức tới được. Phần không tới được bị loại bỏ, phần còn lại được inline, đổi tên và gộp. Kết quả là ART phải nạp và xác minh ít lớp hơn khi khởi động. Những thành phần được gọi qua reflection, như lớp sinh mã của Room, Worker của WorkManager hay receiver của Glance, không xuất hiện trong đồ thị lời gọi nên phải được giữ bằng luật -keep. Android Gradle Plugin mặc định không bật R8 cho bản phát hành (isMinifyEnabled = false), nên đây là một quyết định cần kiểm thử chứ không phải thứ có sẵn.

Baseline Profile là danh sách các lớp và phương thức hay dùng, được đóng gói vào APK để ART biên dịch AOT ngay khi cài, thay vì chờ JIT và biên dịch nền sau nhiều lần chạy [20].

### 2.6. Bộ nhớ Bitmap

Tệp JPEG nén nhỏ, nhưng sau khi giải mã, Bitmap chiếm bộ nhớ theo số điểm ảnh. Với định dạng ARGB_8888, mỗi điểm ảnh chiếm 4 byte [21]:

$$\text{Memory}_{\text{Bitmap}} = W \times H \times 4\text{ (byte)} \qquad (2.9)$$

Ảnh 16 MP (4608 × 3456 px) giải mã nguyên kích thước chiếm 63.700.992 byte, khoảng 60,75 MiB. Ảnh 2560 × 1920 px chỉ chiếm khoảng 18,75 MiB. Từ Android 8, dữ liệu điểm ảnh của Bitmap nằm ở native heap. Các lần cấp phát lớn liên tiếp làm tăng áp lực bộ nhớ và có thể dẫn tới OutOfMemoryError. Từ Android 9, ImageDecoder.setTargetSize() cho phép giải mã thẳng về kích thước đích thay vì giải mã nguyên ảnh rồi mới thu nhỏ [22].

### 2.7. Độ trễ khi chụp ảnh và định vị trong nhà

Theo Nielsen, phản hồi dưới 1 giây giữ được mạch suy nghĩ của người dùng [9]; ngưỡng Doherty cho rằng phản hồi dưới 400 ms giữ được nhịp thao tác liên tục [11]. Khi chụp ảnh cần phân biệt hai loại độ trễ. Shutter lag là khoảng từ lúc chạm nút đến lúc cảm biến chốt khung hình, báo qua callback onCaptureStarted của CameraX. Shot-to-shot latency là khoảng từ lúc bấm đến lúc nút chụp mở lại cho tấm tiếp theo [23]. Shutter lag phụ thuộc phần cứng và điều kiện ánh sáng, còn shot-to-shot latency phụ thuộc nhiều vào việc ứng dụng có bắt người dùng chờ ghi tệp và xử lý ảnh hay không. Cách làm phổ biến ở ứng dụng offline-first là phản hồi lạc quan: mở lại nút ngay khi khung hình đã được chốt, hiển thị ô chờ cho ảnh đang xử lý và đưa phần xử lý nặng xuống nền [24], [25].

Tín hiệu GPS suy hao mạnh khi ở trong nhà [26], nên điện thoại thường phải dựa vào vị trí từ mạng Wi-Fi, trạm phát sóng hoặc vị trí gần nhất đã lưu [27]. Một vị trí cần được đánh giá theo cả độ mới và sai số [28]. Cách tiết kiệm là hỏi nhiều nguồn cùng lúc, dừng ngay khi có kết quả đủ tốt và tắt GPS sớm [29].

### 2.8. Kết luận chương

Chương 2 đã trình bày các cơ sở lý thuyết cho từng nhóm kỹ thuật: công thức độ phức tạp cho thấy vì sao cách nạp cả bảng chậm dần theo N còn truy vấn có chỉ mục thì không; FTS4 và yêu cầu chuẩn hóa tiếng Việt; cơ chế phát lại theo bảng của Room; các thành phần của thời gian khởi động và cách R8 thu gọn mã; bộ nhớ Bitmap và độ trễ khi chụp ảnh. Chương 3 trình bày cách nhóm áp dụng các cơ sở này vào BillLocket.

## CHƯƠNG 3. TRIỂN KHAI CÁC GIẢI PHÁP TỐI ƯU TRÊN BILLLOCKET

### 3.1. Phương pháp tách đóng góp của từng kỹ thuật

Để so sánh trước và sau trên cùng thiết bị, cùng dữ liệu và cùng bản cài, nhóm không giữ hai phiên bản ứng dụng riêng mà đặt mỗi nhóm kỹ thuật sau một công tắc trong lớp PerfFlags. Có tám công tắc: truy vấn SQL, FTS4, tổng hợp SQL, Paging 3, khởi động, chụp ảnh, vị trí khi chụp và bấm Lưu. Các công tắc được bật, tắt trên một màn hình điều khiển riêng của bản build benchmark. Bản build này kế thừa cấu hình release nên số đo gần với bản phát hành. Riêng R8 và Baseline Profile là thuộc tính lúc build, nên được so bằng các bản build khác nhau.

Để đo, nhóm thêm các đoạn trace có tên (PerfTrace), bộ đếm số lần phát của Flow (PerfCounters) và hàm đo đỉnh native heap (PerfMemory). Đi kèm là bộ kiểm thử tương đương kết quả: PageParityTest kiểm tra truy vấn trang mới trả về đúng như bản cũ, CalendarFlowTest và FlowEmissionTest kiểm tra lịch tháng và số lần phát, CaptureOptimizedFlowTest kiểm tra luồng chụp mới. Như vậy mỗi kỹ thuật vừa được đo tốc độ, vừa được kiểm tra không làm sai kết quả.

Đề tài được thực hiện qua hai giai đoạn. Giai đoạn 1 tập trung vào các điểm nghẽn tăng theo quy mô dữ liệu, R8 và thời gian chờ khi chụp ảnh (H1 đến H10). Giai đoạn 2 rà soát lại các thao tác hằng ngày trên máy thật, từ đó xử lý thêm H11 đến H14 và các tình huống thực tế khi chụp hóa đơn như ở trong nhà, đổi chỗ hay chỉ cấp quyền vị trí gần đúng.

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

Widget trên màn hình chính hiển thị ảnh hóa đơn mới nhất. Ở bản gốc, để lấy một ảnh này, ứng dụng theo dõi toàn bộ bảng giao dịch: sau mỗi lần ghi, nó đọc lại mọi giao dịch kèm ảnh và mọi danh mục, rồi duyệt bằng Kotlin để tìm giao dịch mới nhất có ảnh (H4). Màn cài đặt widget cần một danh sách vài ảnh gần nhất để người dùng chọn. Truy vấn của danh sách này đã có LIMIT, nhưng SQLite kết toàn bộ bảng ảnh với bảng giao dịch và sắp xếp tạm trước khi cắt; ngoài ra ứng dụng còn đọc thêm cả bảng giao dịch chỉ để tra danh mục của từng ảnh (H5).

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

Lớp AndroidPortableBackup quét thư mục khôi phục ngay trong MainApplication.onCreate. Nhóm chuyển sang dagger.Lazy và chỉ khởi tạo khi thật sự có thư mục nhập dở dang. Nhóm cũng sinh Baseline Profile gồm 23.614 dòng, đi qua các hành trình khởi động, cuộn Home, tìm kiếm và Thống kê, rồi đóng gói vào bản phát hành.

Cả hai thay đổi này không tạo khác biệt đo được trên máy thật (Bảng 4.4). Với khởi tạo trì hoãn, lý do là việc quét thư mục gần như rỗng khi không có lần nhập dở. Với Baseline Profile, hệ điều hành ColorOS của máy đo giữ trạng thái biên dịch ở mức verify và chặn biên dịch thủ công, nên profile không được áp dụng. Đây là hạn chế của ROM, không phải kết luận chung về Baseline Profile. Nhóm vẫn giữ khởi tạo trì hoãn vì nó tránh I/O trên luồng chính.

#### 3.3.3. Bỏ các việc lặp lại ở mỗi lần mở ứng dụng

Do khởi tạo trì hoãn không có tác dụng, nhóm tìm tiếp những việc chạy ở mọi lần mở (H14). Hàm DatabaseInitializer.onOpen chạy lại 14 lệnh CREATE TRIGGER IF NOT EXISTS và 46 lệnh INSERT OR IGNORE, tổng 60 lệnh và không nằm trong transaction. WorkManager được khởi tạo và lên lịch đồng bộ trên luồng chính trong Application.onCreate.

Nhóm dùng PRAGMA application_id để đánh dấu cơ sở dữ liệu đã được khởi tạo theo phiên bản [30], kèm một bước kiểm tra nhẹ số trigger, tài khoản và danh mục. Nếu thiếu dữ liệu, vừa nâng cấp hoặc vừa nhập bản sao lưu thì chạy lại toàn bộ trong một transaction [31]; các lần mở khác không chạy lệnh nào. WorkManager được chuyển sang khởi tạo theo yêu cầu [32] và chỉ lên lịch trên luồng nền sau khi khung hình đầu tiên đã vẽ.

#### 3.3.4. Bấm Lưu không chờ widget

Khi lưu một giao dịch, mọi Flow theo dõi bảng giao dịch đều chạy lại (H9), đúng như mẫu lỗi của Cashew. Nhóm đo hai thao tác ở tầng Repository: chỉ ghi (save.create) và ghi rồi đọc lại các màn hình bị ảnh hưởng gồm lịch tháng, danh sách hôm nay và ảnh widget (save.createAndRefresh). Nhờ các truy vấn ở mục 3.2, phần đọc lại này đã giảm mạnh.

Phép đo trên giao diện còn cho thấy một nguyên nhân khác (H13). Sáu use case liên quan đến giao dịch đều chờ widget.requestRefresh(), tức là chờ bốn widget Glance cập nhật lần lượt. Hàm kiểm tra ngân sách tính tiến độ hai lần và chạy ba lệnh COUNT kể cả khi tháng đó không có ngân sách. Nhóm chuyển việc cập nhật widget và kiểm tra ngân sách sang scope cấp ứng dụng chạy ở nền [33], gộp các yêu cầu đến trong 300 ms nhưng không bỏ lần cập nhật cuối, và cho kiểm tra ngân sách thoát sớm khi tháng không có ngân sách. Nút Lưu chỉ chờ phần ghi dữ liệu.

### 3.4. Tối ưu luồng chụp hóa đơn

Các thay đổi trong mục này được điều khiển bằng hai công tắc: chụp ảnh và vị trí khi chụp. Khi đo một công tắc, công tắc còn lại được giữ ở chế độ mới.

#### 3.4.1. Mở lại nút chụp sớm và xử lý ảnh ở nền

Ở bản gốc, nút chụp bị khóa suốt lúc CameraX ghi tệp tạm và ứng dụng chuẩn hóa ảnh 16 MP, trung vị hơn 1 giây (H10). Nhóm lắng nghe callback onCaptureStarted() để mở lại nút ngay khi cảm biến đã chốt khung hình. Ảnh vừa chụp hiện một ô chờ trên dải ảnh nháp. Việc ghi tệp và chuẩn hóa chạy ở nền, lần lượt từng ảnh qua một Mutex để không cộng dồn bộ nhớ (Đoạn mã 3.3). Nút Tiếp tục chỉ phải chờ khi còn ảnh chưa xử lý xong; hủy bản nháp thì hủy luôn tác vụ nền và xóa tệp tạm.

*Đoạn mã 3.3. Mở lại nút chụp và chuẩn hóa tuần tự ở nền trong CaptureViewModel.kt (rút gọn)*

```kotlin
private fun releaseShutter(staged: StagedMedia) {
    if (!releasedShutters.add(staged.imageId.value)) return
    _state.update { it.copy(isProcessing = false, pendingImageCount = it.pendingImageCount + 1) }
}

private fun normalizeInBackground(staged: StagedMedia, attach: Boolean) = viewModelScope.launch {
    try {
        normalizeMutex.withLock { normalizeAndAddNow(staged, attach) }
    } finally {
        _state.update { it.copy(pendingImageCount = (it.pendingImageCount - 1).coerceAtLeast(0)) }
    }
}
```

Ở giai đoạn 2, nhóm xử lý thêm trường hợp chụp liền 10 hóa đơn. Dải ảnh tự cuộn tới ô chờ mới nhất. Khung chụp là hình vuông nhưng ảnh tạm được ghi ở 3456 × 3456 px, lớn hơn ảnh lưu 2560 × 2560 px. Nhóm dùng ResolutionSelector để chọn độ phân giải nhỏ nhất có cạnh ngắn không dưới 2.560 px, nên ảnh lưu vẫn giữ 2560 × 2560 px, và tắt use case phân tích ảnh không dùng tới [34]. Nhóm không bật chế độ Zero Shutter Lag vì đổi chế độ chụp khiến CameraX phải khởi tạo lại phiên, và API này vẫn đang ở mức thử nghiệm [23].

#### 3.4.2. Giải mã ảnh gần kích thước đích

Bản gốc của hàm chuẩn hóa giải mã nguyên ảnh 16 MP, khoảng 60,75 MiB theo (2.9), sau đó xoay theo EXIF và tạo thêm một bản sao trước khi thu về 2.560 px. Nhóm dùng ImageDecoder.setTargetSize() trên Android 9 trở lên để giải mã thẳng về gần kích thước đích, rồi mới xoay ảnh [22]. Với Android 8, ứng dụng vẫn dùng BitmapFactory như cũ.

#### 3.4.3. Lấy vị trí khi chụp

Phần vị trí được xử lý theo các tình huống người dùng thường gặp.

Ảnh chụp liên tiếp ở cùng cửa hàng dùng chung vị trí của phiên chụp, thời gian giữ là 45 giây. Ảnh chưa có tọa độ được thử lại ở nền và tự gắn bù khi có tín hiệu, không chặn việc chụp tiếp.

Khi ở trong nhà, bản gốc hỏi cùng lúc ba nguồn fused, GPS và mạng nhưng chờ đủ cả ba, nên luôn đợi GPS hết 12 giây dù nguồn mạng đã trả kết quả. Nhóm đổi thành cách đua nguồn: vị trí có sai số không quá 50 m được dùng ngay; vị trí kém hơn thì chờ thêm 1,5 giây xem có kết quả tốt hơn không. Có kết quả xong, ứng dụng gỡ mọi listener để tắt GPS [29].

Khi người dùng vừa đổi chỗ, bản gốc chọn vị trí chính xác nhất trong cache bất kể cũ hay mới, nên ảnh chụp ở quán B có thể mang tọa độ quán A. Nhóm chọn theo độ mới dựa trên cách đánh giá trong tài liệu Location strategies của Android [28]. Ảnh gắn tạm một vị trí cũ hơn 5 giây sẽ được kiểm tra lại bằng vị trí lấy từ lúc bấm chụp. Ứng dụng chỉ sửa khi hai vị trí lệch nhau đủ lớn và vị trí mới không kém rõ rệt, để người đứng yên không bị kéo sang một vị trí mạng kém chính xác.

Khi người dùng chỉ cấp quyền vị trí gần đúng, bản gốc vẫn gọi GPS, bị SecurityException và hủy luôn các nguồn còn lại. Nhóm bỏ GPS khi không có quyền chính xác, chấp nhận vị trí sai số đến 3.000 m, lưu sai số vào cơ sở dữ liệu và hiển thị nhãn "Vị trí ước tính (±2 km)" [35].

Khi người dùng tắt định vị rồi bật lại, bản gốc nhớ lỗi trong 30 giây và không gắn bù. Nhóm lắng nghe sự kiện thay đổi trạng thái định vị của hệ thống; khi định vị được bật lại và còn ảnh đang chờ, ứng dụng lấy vị trí và gắn bù ngay.

#### 3.4.4. Khởi tạo camera một lần khi mở màn chụp

Mỗi lần mở màn chụp, CameraX bị gắn, gỡ rồi gắn lại (H12). Nguyên nhân là DisposableEffect dùng trạng thái quyền làm khóa, trạng thái này đổi từ UNKNOWN sang GRANTED ở khung hình thứ hai. Nhóm đổi khóa sang một giá trị Boolean cho biết đã có quyền camera hay chưa, nên camera chỉ được gắn một lần [36].

### 3.5. Tổng hợp các kỹ thuật

*Bảng 3.2. Tóm tắt các kỹ thuật đã áp dụng*

| Kỹ thuật | Điểm nghẽn | Giải pháp | Tệp tiêu biểu |
| --- | --- | --- | --- |
| Truy vấn có giới hạn, keyset, Paging 3 | H1 | Đưa lọc, sắp xếp, LIMIT xuống SQLite; PagingSource theo keyset | TransactionPageQuery.kt |
| FTS4 không dấu | H2 | Chuẩn hóa NFD, đổi đ thành d, MATCH tiền tố | SearchText.kt |
| Truy vấn widget, bản đồ | H4, H5, H7 | CROSS JOIN, +deleted_at, truy vấn kích hoạt MAX(rowid) | Daos.kt |
| Tổng hợp lịch tháng | H6 | SUM, GROUP BY trong SQL; distinctUntilChanged | Daos.kt |
| R8 | H8 | Bật thu gọn mã và tài nguyên, luật -keep tối thiểu | app/build.gradle.kts |
| Bỏ việc lặp lúc khởi động | H14 | Đánh dấu bằng application_id; WorkManager theo yêu cầu | DatabaseInitializer.kt |
| Lưu không chờ widget | H9, H13 | Cập nhật widget, ngân sách ở nền và gộp yêu cầu | WidgetRefreshScheduler.kt |
| Chụp không chặn | H10 | Mở nút ở onCaptureStarted, chuẩn hóa nền qua Mutex, ResolutionSelector | CaptureViewModel.kt |
| Giải mã đúng kích thước | H10 | ImageDecoder.setTargetSize | AndroidMediaStore.kt |
| Vị trí khi chụp | H11 | Vị trí theo phiên, đua nguồn, ưu tiên vị trí mới, hỗ trợ vị trí gần đúng, gắn bù | AndroidDeviceLocationPort.kt |
| Khởi tạo camera một lần | H12 | Đổi khóa của DisposableEffect | CaptureExperience.kt |

### 3.6. Kết luận chương

Chương 3 đã trình bày cách nhóm áp dụng các kỹ thuật tối ưu vào BillLocket theo ba thao tác của người dùng. Ở tầng dữ liệu, các truy vấn được đưa về dạng có chỉ mục và có giới hạn, kiểm chứng bằng kế hoạch thực thi. Ở phần khởi động và lưu, nhóm bật R8, bỏ các việc lặp lại và đưa việc cập nhật widget ra khỏi đường đi của nút Lưu. Ở luồng chụp, nhóm tách thời điểm chụp khỏi việc xử lý ảnh và lấy vị trí. Nhóm cũng ghi lại hai hướng đã thử nhưng không áp dụng vì số đo cho thấy không cần thiết. Chương 4 trình bày kết quả đo.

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

Nhóm không tìm được số liệu công khai về số khoản chi mỗi ngày của người Việt Nam. Số gần nhất là khảo sát của Ngân hàng Dự trữ Liên bang Atlanta năm 2024, khoảng 48 lần thanh toán mỗi người mỗi tháng [37]. Người ghi chép kỹ còn ghi cả các khoản nhỏ như gửi xe hay cà phê, nên có thể lên 8 đến 10 khoản mỗi ngày. Bộ dữ liệu giữ mật độ khoảng 280 giao dịch mỗi tháng và chỉ thay đổi số năm. Dữ liệu được sinh tất định với seed 42: 85% khoản chi, 15% khoản thu; 80% giao dịch có ghi chú tiếng Việt; khoảng 30% có từ 1 đến 3 ảnh, một nửa số ảnh có tọa độ.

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
| Kế hoạch truy vấn, số lần phát Flow | EXPLAIN QUERY PLAN, PerfCounters | Ghi trong kiểm thử |
| Chụp ảnh, chuẩn hóa, native heap | Script adb điều khiển nút chụp, PerfStats, PerfMemory | 5 lượt × 5 lần bấm; chụp 10 ảnh 3 lượt |
| Vị trí khi chụp | Script adb đặt vị trí giả và bật, tắt định vị | 2 đến 3 lượt mỗi tình huống |
| Bấm Lưu khi có widget | Script adb, 2 widget trên màn hình chính | 7 lần |
| Kích thước APK, DEX | apkanalyzer | 1 lần mỗi bản build |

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

Trên máy ảo, nhóm đo thêm thời gian tải từng trang khi cuộn sâu trong màn Tìm kiếm (Hình 4.2). Với phân trang keyset, thời gian tải trang 40 không lớn hơn trang 1, đúng như công thức (2.5).

<img src="hinh/do-thi-paging-theo-trang.png" width="470" alt="Thời gian tải mỗi trang" />

*Hình 4.2. Thời gian tải mỗi trang của màn Tìm kiếm theo độ sâu trang (máy ảo)*

Hình 4.3 cho thấy thời gian tìm kiếm và heap đỉnh trên giao diện qua từng bước tối ưu ở bộ D1 trên máy ảo. Bước tối ưu dữ liệu (R1) giảm thời gian tìm kiếm từ 77 ms xuống 17 ms (−78%) và heap đỉnh từ 47,2 MB xuống 22,4 MB (−52,5%). Các bước R2 đến R4 lần lượt thêm R8, khởi tạo trì hoãn và Baseline Profile; trên máy ảo các bước này chỉ có 2 đến 5 lần đo hợp lệ nên nhóm chỉ dùng để tham khảo, kết luận về khởi động lấy từ máy thật ở mục 4.6.

<img src="hinh/do-thi-bang-b-tim-kiem.png" width="470" alt="Thời gian tìm kiếm và heap" />

*Hình 4.3. Thời gian tìm kiếm và heap đỉnh qua các bước tối ưu (máy ảo, bộ D1)*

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

Bảng 4.7 là kết quả của việc bỏ các việc lặp lại lúc khởi động (mục 3.3.3), đo 10 lần và lấy lần 2 đến lần 10.

*Bảng 4.7. Kết quả bỏ việc lặp lại khi khởi động trên thiết bị thật*

| Chỉ số | Chế độ cũ | Chế độ mới | Thay đổi |
| --- | --- | --- | --- |
| Thời gian mở cơ sở dữ liệu (ms) | 24 | 1 | −96% |
| Số lệnh SQL khi mở cơ sở dữ liệu | 60 | 0 | |
| Lên lịch WorkManager (ms) | 3, trên luồng chính | 9, trên luồng nền sau khung hình đầu | Rời luồng chính |
| TTID (ms) | 206 | 205 | Gần như không đổi |
| TTFD (ms) | 363 | 342 | −6% |

Phần bỏ đi chạy sau khung hình đầu hoặc lúc Home mở cơ sở dữ liệu, nên TTID không đổi. TTFD chỉ giảm 21 ms và các lượt đo của hai chế độ còn chồng nhau, vì vậy nhóm không coi đây là cải thiện lớn về thời gian. Kết quả chắc chắn là thời gian mở cơ sở dữ liệu giảm từ 24 ms xuống 1 ms và WorkManager không còn chạy trên luồng chính. Không so số tuyệt đối của Bảng 4.7 với Bảng 4.6 vì hai lần đo dùng bản build khác nhau.

### 4.7. Kết quả luồng chụp hóa đơn

Các phép đo dưới đây thực hiện ngày 01/12/2026 trên RMX3370, bản build benchmark, ảnh 16 MP, chỉ gạt công tắc giữa hai chế độ. Thao tác bấm được điều khiển bằng adb, máy úp xuống bàn trong nhà có Wi-Fi.

*Bảng 4.8. Kết quả chụp liên tiếp và chuẩn hóa ảnh trên thiết bị thật*

| Chỉ số | Chế độ cũ | Chế độ mới | Thay đổi |
| --- | --- | --- | --- |
| Thời gian từ lúc chụp đến khi nút mở lại, trung vị (ms) | 1.300 (1.225–1.338) | 455 (434–492) | −65% |
| Số ảnh chụp được khi bấm 5 lần cách nhau 300 ms | 2 | 3 | +1 ảnh mỗi lượt |
| Thời gian bấm xong 10 ảnh (ms) | 15.572 | 6.094 | −61% |
| Thời gian đến khi cả 10 ảnh xử lý xong (ms) | 15.572 | 6.692 | −57% |
| Số lần bấm bị bỏ qua khi chụp 10 ảnh | 40 | 10 | −75% |
| Thời gian chuẩn hóa một ảnh 16 MP (ms) | 364 (339–404) | 250 (219–278) | −31% |
| Đỉnh native heap tăng thêm khi chuẩn hóa (MB) | +96 | +76 | −21% |
| Đỉnh native heap khi chụp 10 ảnh, có ResolutionSelector (MB) | +96 | +56 | −42% |
| Kích thước ảnh lưu (px) | 2560 × 2560 | 2560 × 2560 | Giữ nguyên |

Khoảng nhỏ nhất đến lớn nhất của thời gian mở lại nút ở hai chế độ tách biệt hoàn toàn. Khoảng 455 ms còn lại là thời gian CameraX lấy nét và đo sáng cho đến onCaptureStarted, phụ thuộc phần cứng. Vì mức này vẫn dài hơn nhịp bấm 300 ms, chế độ mới vẫn bỏ qua một số lần bấm khi chụp quá nhanh. Mức giảm bộ nhớ đo được thấp hơn tính toán theo (2.9) vì phép đo native heap bao gồm cả các vùng đệm khác ngoài Bitmap.

*Bảng 4.9. Kết quả gắn vị trí khi chụp trên thiết bị thật*

| Tình huống | Chỉ số | Chế độ cũ | Chế độ mới |
| --- | --- | --- | --- |
| Trong nhà, chỉ có vị trí mạng sai số khoảng 150 m | Thời gian có vị trí (ms) | 12.015 | 2.125 |
| | Từ lúc chụp đến khi ảnh có vị trí (ms) | 11.546 | 650 |
| Đổi chỗ từ A sang B cách 7,9 km | Ảnh thứ hai gắn đúng vị trí B | 0/2 (lệch 7.909 m) | 2/2 (lệch 0 m) |
| Chỉ cấp quyền vị trí gần đúng | Ảnh có vị trí | 0/3 | 3/3, có nhãn ±2 km |
| Tắt định vị, chụp, bật lại sau 8 s | Ảnh có vị trí | 0/2 | 2/2, gắn bù khoảng 1,9 s sau khi bật |

Các tình huống đổi chỗ, vị trí trong nhà và quyền gần đúng dùng vị trí giả do script đặt, nên kết quả kiểm tra logic chọn và sửa vị trí, không đo chất lượng tín hiệu thật. Ở tình huống trong nhà, 2,1 giây của chế độ mới gồm cả thời gian script đẩy vị trí mạng và 1,5 giây chờ xem có vị trí tốt hơn.

Với màn chụp, thời gian từ lúc mở màn đến khi khung ngắm có hình giảm từ 695 ms xuống 668 ms (−4%), hai khoảng đo chồng nhau. Lợi ích thật của thay đổi này là camera chỉ được khởi tạo một lần thay vì hai lần.

### 4.8. Hạn chế

* Phép đo truy vấn trên máy thật chạy ở bản debug với cơ sở dữ liệu trong bộ nhớ, nên chỉ dùng để so sánh tương đối. FTS4 hiện chỉ khớp tiền tố của từ.
* Mọi số đo trên máy thật được lấy trên một điện thoại tầm cao chạy ColorOS. Trên máy này Macrobenchmark không chạy được, nên thời gian khung hình và heap trên giao diện chỉ có số của máy ảo; Baseline Profile cũng không được hệ điều hành áp dụng. Chưa kiểm chứng trên máy cấu hình thấp.
* Các phép đo luồng chụp có số lượt ít, thao tác bấm chạy qua adb thay cho người dùng, máy đặt úp nên ảnh tối và lấy nét lâu hơn khi chụp ngoài trời. Chưa đo mức tiêu thụ pin.
* Dung lượng ảnh chưa được đo thật vì bộ dữ liệu dùng liên kết cứng tới 12 ảnh mẫu. Theo ước tính khoảng 1 MB mỗi ảnh, bộ D3 cần khoảng 30 GB, tức bộ nhớ trong có thể đầy trước khi truy vấn trở nên chậm.
* Sau R8, APK còn khoảng 47 MiB, chủ yếu là thư viện native của ML Kit và CameraX.

### 4.9. Kết luận chương

Chương 4 đã trình bày kết quả đo trên thiết bị thật và máy ảo. Các truy vấn chính của bản tối ưu gần như không phụ thuộc số giao dịch, trong khi bản gốc tăng tuyến tính và vượt 1 giây từ mức 20.000 giao dịch. R8 là kỹ thuật duy nhất tạo khác biệt rõ về thời gian khởi động. Luồng chụp hóa đơn rút ngắn thời gian chờ nút khoảng 65% và gắn đúng vị trí trong các tình huống mà bản gốc thất bại. Một số kỹ thuật không mang lại khác biệt đo được và đã được ghi nhận cùng lý do.

## KẾT LUẬN

**Kết quả đạt được**

Đề tài đã đặt bài toán hiệu năng của ứng dụng quản lý chi tiêu offline-first vào bức tranh chung của hiệu năng di động và chọn tập trung vào dữ liệu cục bộ khi quy mô tăng, cùng với khởi động và luồng chụp hóa đơn. Nhóm xây dựng cách đo tách đóng góp của từng kỹ thuật bằng tám công tắc trên cùng một bản cài, bộ dữ liệu sinh tất định ở bốn mức từ 1.000 đến 50.000 giao dịch và bộ kiểm thử tương đương kết quả.

Ở 50.000 giao dịch trên thiết bị thật, thời gian mở lịch sử giảm từ 4.981,05 ms xuống 33,81 ms (−99,3%), tìm từ không có giảm từ 6.539,57 ms xuống 31,02 ms (−99,5%), thao tác lưu và tính lại giảm từ 12.228,57 ms xuống 93,67 ms (−99,2%); các chỉ số này gần như không đổi từ 1.000 đến 50.000 giao dịch. Bật R8 giảm TTFD khởi động lạnh 26,1%. Bấm Lưu khi có widget giảm từ 265 ms xuống 32 ms. Trong luồng chụp, thời gian chờ nút mở lại giảm khoảng 65%, chụp 10 ảnh nhanh hơn 61%, đỉnh native heap giảm 21% đến 42%; ảnh được gắn đúng vị trí trong các tình huống GPS yếu, đổi chỗ, chỉ có quyền gần đúng và bật lại định vị.

Ngoài các kết quả trên, nhóm ghi nhận những kỹ thuật không có tác dụng trong điều kiện của đề tài: cột ảnh tính sẵn, gắn @Immutable hàng loạt, khởi tạo trì hoãn và Baseline Profile trên ColorOS. Mỗi trường hợp đều có số đo và lý do đi kèm.

**Hạn chế**

Số đo chính thức mới lấy trên một điện thoại. Thời gian khung hình và heap trên giao diện chỉ có số của máy ảo. Các tình huống vị trí dùng vị trí giả nên chỉ kiểm tra logic xử lý. Chưa đo mức tiêu thụ pin và dung lượng ảnh thật.

**Hướng phát triển**

Nhóm dự kiến đo lại trên nhiều thiết bị, nhất là máy cấu hình thấp và máy chạy Android gốc để có số liệu Macrobenchmark và Baseline Profile; đưa các phép đo truy vấn và kế hoạch thực thi vào quy trình kiểm thử tự động. Về tính năng, các hướng tiếp theo đều có bài toán tối ưu riêng: bản đồ ảnh cần gom cụm và tránh dựng lại toàn bộ marker khi kéo; sao lưu và khôi phục cần xử lý theo luồng thay vì nạp cả tệp vào bộ nhớ; ảnh cũ có thể được nén lại theo lô khi máy đang sạc; nhận dạng hóa đơn trên máy cần cân bằng giữa độ trễ, bộ nhớ và độ chính xác theo độ phân giải ảnh đầu vào.

## TÀI LIỆU THAM KHẢO

- [1] Cashew, "Transaction insert lag scales with database size," GitHub issue #1090. [Online]. Available: https://github.com/jameskokoska/Cashew/issues/1090
- [2] Simplifi Community, "Slow Performance after importing years worth of transactions." [Online]. Available: https://community.simplifimoney.com/discussion/comment/20105
- [3] Money Manager Ex forum, "Why the desktop app is so slow." [Online]. Available: https://forum.moneymanagerex.org/viewtopic.php?p=18498
- [4] GnuCash user mailing list, "performance issue on larger accounts," Nov. 2025. [Online]. Available: https://lists.gnucash.org/pipermail/gnucash-user/2025-November/118121.html
- [5] BudgetFlow, "Performance improvements when working with large amounts of data," Featurebase #154. [Online]. Available: https://budgetflow.featurebase.app/p/154-performance-improvements-when-working-with-large-amounts-of-data
- [6] Expensify Help, "Create an expense." [Online]. Available: https://help.expensify.com/articles/new-expensify/expenses-and-payments/Create-an-expense
- [7] Zoho Expense Help, "Autoscan Receipts." [Online]. Available: https://www.zoho.com/expense/help/expenses/autoscan-receipts/
- [8] Adobe, "Adobe Scan on Google Play." [Online]. Available: https://play.google.com/store/apps/details?id=com.adobe.scan.android
- [9] J. Nielsen, "Response Times: The 3 Important Limits," Nielsen Norman Group. [Online]. Available: https://www.nngroup.com/articles/response-times-3-important-limits/
- [10] Google, "App startup time," Android Developers. [Online]. Available: https://developer.android.com/topic/performance/vitals/launch-time
- [11] Laws of UX, "Doherty Threshold." [Online]. Available: https://lawsofux.com/doherty-threshold/
- [12] Google, "ANRs," Android vitals, Android Developers. [Online]. Available: https://developer.android.com/google/play/vitals/anr
- [13] SQLite Consortium, "Query Planning and EXPLAIN QUERY PLAN," SQLite Documentation. [Online]. Available: https://www.sqlite.org/eqp.html
- [14] SQLite Consortium, "The SQLite Query Optimizer Overview," SQLite Documentation. [Online]. Available: https://www.sqlite.org/optoverview.html
- [15] SQLite Consortium, "SQLite FTS3 and FTS4 Extensions," SQLite Documentation. [Online]. Available: https://www.sqlite.org/fts3.html
- [16] Google, "Save data in a local database using Room," Android Developers. [Online]. Available: https://developer.android.com/training/data-storage/room
- [17] JetBrains, "Asynchronous Flow," Kotlin Documentation. [Online]. Available: https://kotlinlang.org/docs/flow.html
- [18] Google, "Jetpack Compose performance and stability," Android Developers. [Online]. Available: https://developer.android.com/develop/ui/compose/performance/stability
- [19] Google, "Shrink, obfuscate, and optimize your app (R8)," Android Developers. [Online]. Available: https://developer.android.com/build/shrink-code
- [20] Google, "Overview of Baseline Profiles," Android Developers. [Online]. Available: https://developer.android.com/topic/performance/baselineprofiles/overview
- [21] Google, "Managing Bitmap memory," Android Developers. [Online]. Available: https://developer.android.com/topic/performance/graphics/manage-memory
- [22] Google, "ImageDecoder," Android API Reference. [Online]. Available: https://developer.android.com/reference/android/graphics/ImageDecoder
- [23] Google, "ImageCapture," Android API Reference. [Online]. Available: https://developer.android.com/reference/androidx/camera/core/ImageCapture
- [24] Google, "Build an offline-first app," Android Developers. [Online]. Available: https://developer.android.com/topic/architecture/data-layer/offline-first
- [25] Nielsen Norman Group, "Progress Indicators Make a Slow System Less Insufferable." [Online]. Available: https://www.nngroup.com/articles/progress-indicators/
- [26] GPS.gov, "GPS Accuracy." [Online]. Available: https://www.gps.gov/gps-accuracy
- [27] Google, "Retrieve the current location," Android Developers. [Online]. Available: https://developer.android.com/develop/sensors-and-location/location/retrieve-current
- [28] Google, "Location strategies" (bản lưu trữ), Android Developers. [Online]. Available: https://web.archive.org/web/20200103152017/https://developer.android.com/guide/topics/location/strategies
- [29] Google, "Optimize location for battery," Android Developers. [Online]. Available: https://developer.android.com/develop/sensors-and-location/location/battery
- [30] SQLite Consortium, "PRAGMA Statements," SQLite Documentation. [Online]. Available: https://www.sqlite.org/pragma.html
- [31] SQLite Consortium, "Transaction," SQLite Documentation. [Online]. Available: https://www.sqlite.org/lang_transaction.html
- [32] Google, "Custom WorkManager configuration and initialization," Android Developers. [Online]. Available: https://developer.android.com/develop/background-work/background-tasks/persistent/configuration/custom-configuration
- [33] Google, "Best practices for coroutines in Android," Android Developers. [Online]. Available: https://developer.android.com/kotlin/coroutines/coroutines-best-practices
- [34] Google, "CameraX configuration options," Android Developers. [Online]. Available: https://developer.android.com/media/camera/camerax/configuration
- [35] Google, "Request location permissions," Android Developers. [Online]. Available: https://developer.android.com/develop/sensors-and-location/location/permissions
- [36] Google, "Side-effects in Compose," Android Developers. [Online]. Available: https://developer.android.com/develop/ui/compose/side-effects
- [37] Federal Reserve Bank of Atlanta, "2024 Survey and Diary of Consumer Payment Choice." [Online]. Available: https://www.atlantafed.org/banking-and-payments/consumer-payments/survey-and-diary-of-consumer-payment-choice/2024-survey-and-diary
