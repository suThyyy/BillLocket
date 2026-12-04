# Script thuyết trình BillLocket (bản Canva 20 slide)

Tổng thời lượng nói khoảng 21 phút (đã tính phần giải thích thuật ngữ), sau đó demo khoảng 10 phút. Mỗi slide nội dung khoảng 1 đến 1,5 phút. Slide bìa, mục lục và cảm ơn nói ngắn. Nếu bị giới hạn thời gian, các câu giải thích thuật ngữ có thể nói nhanh hơn, nhưng không bỏ phần Nielsen và Android vitals ở slide 7.

Ba nhận xét của thầy mà script bám theo:

- Vẽ bức tranh tổng thể trước khi đi vào chi tiết, rồi chỉ ra nhóm em làm phần nào (slide 4).
- Thực nghiệm phải có bộ test, đo lặp nhiều lần, có % cải thiện và đồ thị (slide 9, 13–17).
- Trình bày gọn, tập trung vào nội dung chính. Khi demo, nói trước ba ý: vấn đề gì, công cụ gì, kỳ vọng gì.

Ngoài ra, thầy hỏi trực tiếp từng thành viên về cơ chế, nên mỗi người phải nắm được toàn bộ script, không chỉ phần mình nói. Câu hỏi dự kiến xem `HOI-DAP-VAN-DAP.md`. Bảng giải thích thuật ngữ ở cuối file.

Quy ước khi nói: đọc "ms" là "mi-li-giây", "MP" là "megapixel".

---

## Slide 1. Bìa (khoảng 20 giây)

Em chào thầy và các bạn ạ. Bọn em là nhóm 9, hôm nay bọn em xin trình bày đề tài "Khảo sát và tối ưu hiệu năng ứng dụng quản lý chi tiêu offline-first BillLocket khi quy mô dữ liệu tăng cao". Nhóm em có bốn bạn: Ngô Tuấn Vũ, Nguyễn Chính Hải, Lã Anh Quân và Nguyễn Tiến Đạt. Phần trình bày khoảng 20 phút, xong bọn em sẽ demo trực tiếp trên điện thoại khoảng 10 phút.

## Slide 2. Nội dung trình bày (khoảng 20 giây)

Bài của bọn em có năm phần. Đầu tiên là bối cảnh và phạm vi, tức là đề tài này nằm ở chỗ nào trong bức tranh hiệu năng di động. Thứ hai là những điểm nghẽn bọn em tìm ra trong mã nguồn. Thứ ba là ba hướng giải pháp. Thứ tư là thực nghiệm và kết quả đo trên máy thật. Và cuối cùng là hạn chế với hướng phát triển.

## Slide 3. Dữ liệu tăng theo năm, ứng dụng chậm dần (khoảng 1 phút 15 giây)

BillLocket là app offline-first. Offline-first nghĩa là app được thiết kế để chạy không cần mạng, toàn bộ dữ liệu nằm ngay trên điện thoại. Vì không có máy chủ nào phân trang hay tính tổng hộ, nên đọc, tìm kiếm hay tính tổng, cái gì cũng là máy của người dùng tự làm hết.

Chuyện này không phải bọn em tự nghĩ ra, mà đã xảy ra ở các app cùng loại rồi. Cashew là một app quản lý chi tiêu offline-first khá phổ biến, có một issue, tức là một báo lỗi người dùng gửi lên kho mã nguồn của app, ghi nhận là khi có hơn 2.000 bản ghi thì thêm một giao dịch bị trễ khoảng 1 giây. Còn Simplifi thì bắt đầu chậm sau khoảng 36.000 giao dịch.

Quay lại BillLocket bản gốc. Ảnh bên trái là màn Tìm kiếm khi có 50.000 giao dịch, thầy và các bạn có thể thấy là sau 7 giây nó vẫn đang tải. Đo trên máy thật thì thời gian mở lịch sử tăng từ 86 mi-li-giây lên gần 5 giây, và tăng gần như tuyến tính, tức là dữ liệu gấp đôi thì thời gian cũng gần gấp đôi. Từ khoảng 20.000 giao dịch, tương đương một người ghi chép đều đặn chừng 6 năm, là đã vượt quá 1 giây rồi.

## Slide 4. Phạm vi trong bức tranh hiệu năng di động (khoảng 1 phút 15 giây)

Trước khi đi vào chi tiết thì bọn em muốn đặt đề tài vào bức tranh chung trước. Hiệu năng của một app di động thường chia ra tám mảng: khởi động, dữ liệu cục bộ, luồng dữ liệu phản ứng, dựng hình, bộ nhớ, mạng, năng lượng và kích thước app. Mảng nào cũng có công cụ đo và kỹ thuật riêng.

Luồng dữ liệu phản ứng, hay reactive, thì hiểu đơn giản là dữ liệu trong cơ sở dữ liệu thay đổi thì giao diện tự cập nhật theo, không cần mình bấm tải lại.

Mấy ô màu xanh là phần nhóm em tập trung: dữ liệu cục bộ khi quy mô tăng, luồng phản ứng, khởi động, và bộ nhớ khi xử lý ảnh chụp. Lý do là BillLocket không có máy chủ, nên điểm yếu nằm đúng ở chỗ dữ liệu trên máy cứ tăng dần theo năm.

Mạng và năng lượng thì bọn em để ngoài phạm vi, vì app chạy ngoại tuyến. Dựng hình thì app đã dùng LazyColumn, tức là danh sách chỉ vẽ những dòng đang hiện trên màn hình chứ không vẽ hết, nên bọn em không đặt làm trọng tâm. Còn kích thước APK chỉ là kết quả phụ khi bật R8, cái này em sẽ giải thích ở slide 8. App nhẹ đi không có nghĩa là chạy nhanh hơn, mục tiêu chính khi bật R8 là giảm thời gian khởi động.

## Slide 5. Ứng dụng BillLocket (khoảng 1 phút)

BillLocket là nhật ký chi tiêu bằng ảnh trên Android. Người dùng chụp hóa đơn, nhập số tiền, rồi app hiển thị lịch sử, lịch theo tháng, thống kê, bản đồ ảnh, và có cả widget ngoài màn hình chính.

Về công nghệ thì bọn em dùng bộ thư viện chuẩn của Google cho Android, gọi là Jetpack. App viết bằng Kotlin, giao diện dùng Jetpack Compose. Dữ liệu lưu bằng Room, là một lớp bọc bên trên SQLite, cơ sở dữ liệu nhỏ gọn có sẵn trong mọi điện thoại Android. Tìm kiếm dùng FTS4, là bảng tìm kiếm toàn văn của SQLite. Nó hoạt động giống mục lục cuối sách: tra một từ là ra ngay những dòng nào chứa từ đó. Paging 3 lo việc phân trang, CameraX để chụp ảnh, Glance để làm widget, và WorkManager để chạy các việc ở nền. Tất cả đều chạy hoàn toàn ngoại tuyến.

Sáu chức năng bên phải cũng chính là sáu chỗ bọn em đo và tối ưu ở các phần sau.

## Slide 6. Các điểm nghẽn trước khi tối ưu (khoảng 1 phút 10 giây)

Bọn em rà lại mã nguồn và tìm ra 14 điểm nghẽn, đánh mã từ H1 đến H14, rồi gom lại thành bốn loại.

Loại thứ nhất là truy vấn. Bản gốc lấy cả bảng giao dịch lên bộ nhớ rồi mới lọc, sắp xếp bằng code Kotlin. Tìm ghi chú thì dùng hàm contains, tức là so chuỗi y nguyên, nên gõ không dấu là không ra. Widget thì đọc lại cả bảng chỉ để lấy đúng một cái ảnh mới nhất.

Loại thứ hai là khởi động. Bản phát hành chưa bật R8, nên trong APK có tới 4 tệp DEX, DEX là định dạng mã đã biên dịch mà Android chạy, với hơn 214 nghìn method. Mỗi lần mở app lại còn chạy lại 60 lệnh SQL khởi tạo.

Loại thứ ba là nút Lưu. Cứ ghi một lần là Room chạy lại mọi truy vấn của bảng đó, và nút Lưu phải đợi 4 widget cập nhật xong mới chịu chuyển màn.

Loại thứ tư là chụp hóa đơn. Nút chụp bị khóa khoảng 1,3 giây trong lúc xử lý ảnh 16 megapixel, và app lúc nào cũng đợi GPS, có khi tới 12 giây.

## Slide 7. Mục tiêu đề tài (khoảng 1 phút 30 giây)

Mục tiêu thì bọn em không đặt theo cảm tính, mà đặt bằng con số đo được, dựa trên các ngưỡng đã được công bố.

Trước hết em xin giải thích ngưỡng Nielsen. Jakob Nielsen là một chuyên gia rất nổi tiếng về trải nghiệm người dùng, đồng sáng lập Nielsen Norman Group. Ông đưa ra ba mốc thời gian phản hồi mà tới giờ ngành thiết kế giao diện vẫn dùng làm chuẩn. Mốc thứ nhất là 0,1 giây: dưới mức này, người dùng thấy app phản hồi ngay lập tức. Mốc thứ hai là 1 giây: dưới mức này, người dùng có cảm nhận được là hơi trễ, nhưng vẫn giữ được mạch suy nghĩ, không bị ngắt quãng. Mốc thứ ba là 10 giây: quá mức này là người dùng bắt đầu mất tập trung, quay sang làm việc khác.

Dựa vào đó thì mục tiêu đầu tiên là: thời gian truy vấn không được tăng theo số giao dịch, và phải dưới 100 mi-li-giây ở 50.000 giao dịch. Mốc tham chiếu là 1 giây theo Nielsen, tức là mức mà người dùng vẫn còn giữ được mạch thao tác. Bản gốc thì đã vượt mốc này rồi.

Thứ hai, bấm Lưu không quá 100 mi-li-giây ở mọi mức dữ liệu, tức là đúng mốc "ngay lập tức" 0,1 giây của Nielsen. Trong khi đó người dùng Cashew phản ánh là phải đợi khoảng 1 giây.

Thứ ba, chụp hóa đơn: nút chụp phải mở lại trong vòng dưới 1 giây, và ảnh phải có vị trí đúng kể cả khi GPS yếu.

Thứ tư là khởi động lạnh dưới 5 giây. Khởi động lạnh là mở app khi nó hoàn toàn chưa chạy, hệ thống phải tạo mọi thứ từ đầu, nên đây là trường hợp chậm nhất. Mốc 5 giây lấy từ Android vitals. Android vitals là bộ chỉ số chất lượng mà Google theo dõi cho mọi app trên Google Play, và app nào khởi động lạnh từ 5 giây trở lên thì bị Google coi là quá chậm. Ngoài ra thời gian khởi động cũng không được tăng theo dữ liệu.

## Slide 8. Cơ sở lý thuyết (khoảng 1 phút 45 giây)

Bọn em dựa trên ba cơ sở lý thuyết chính.

Thứ nhất là độ phức tạp của truy vấn. Ký hiệu O lớn dùng để nói thời gian chạy tăng nhanh cỡ nào khi dữ liệu tăng, N ở đây là số giao dịch. Nạp cả bảng rồi lọc, sắp xếp thì tốn cỡ O(N log N), và RAM cũng tăng theo N. Còn nếu có chỉ mục, hay index, giống mục lục của một cuốn sách, cộng thêm LIMIT để chỉ lấy k dòng, thì SQLite chỉ cần dò vị trí bắt đầu trên cây B-tree, là cấu trúc SQLite dùng để lưu chỉ mục, rồi đọc đúng k dòng. Cái này tốn O(log N + k). Nói đơn giản là dữ liệu tăng gấp 10 lần thì thời gian gần như không đổi.

Về phân trang thì có hai kiểu. Kiểu OFFSET là bảo cơ sở dữ liệu "bỏ qua 1.000 dòng đầu rồi lấy 20 dòng", nhưng thật ra nó vẫn phải đi qua 1.000 dòng đó, nên trang càng sâu càng chậm. Kiểu keyset thì nhớ khóa của dòng cuối trang trước, rồi bảo "lấy 20 dòng ngay sau khóa này", nên trang nào cũng nhanh như nhau.

Thứ hai là Room theo dõi thay đổi theo cả bảng chứ không theo từng dòng. Ghi một dòng thôi là mọi truy vấn của bảng đó chạy lại hết, nên phải thêm distinctUntilChanged, một toán tử chỉ cho kết quả đi tiếp khi nó thật sự khác lần trước. Còn về ảnh: bitmap, tức là ảnh đã giải mã ra bộ nhớ, tốn chiều rộng nhân chiều cao nhân 4 byte. Vậy nên ảnh 16 megapixel mà giải mã nguyên thì mất khoảng 60 MiB RAM, MiB thì xấp xỉ megabyte.

Thứ ba là R8. R8 là công cụ của Google chạy lúc build bản phát hành, có nhiệm vụ thu gọn và tối ưu mã. R8 đọc thẳng bytecode nên cắt được cả code trong thư viện mà mình không có mã nguồn. Nó xuất phát từ các điểm vào khai báo trong manifest và các luật keep, tức là danh sách những thứ bắt buộc phải giữ lại, rồi giữ những gì đi tới được, phần còn lại thì bỏ. Có một điểm đáng chú ý là Android Gradle Plugin, công cụ build mặc định của Android, không tự bật R8 cho bản phát hành, mình phải tự bật.

## Slide 9. Tám công tắc PerfFlags (khoảng 1 phút 15 giây)

Để tách được mỗi kỹ thuật đóng góp bao nhiêu, bọn em không giữ hai bản app riêng. Mỗi mảng kỹ thuật được đặt sau một công tắc trong cùng một bản cài. Có tám công tắc: SQL, FTS4, tổng hợp SQL, Paging 3, khởi động, bấm Lưu, chụp ảnh và vị trí. Chỉ cần gạt cũ hoặc mới là so được ngay trên cùng một máy, cùng một bộ dữ liệu. Riêng R8 và Baseline Profile là thứ quyết định lúc build, nên hai cái này phải so bằng hai bản build khác nhau.

Về bộ test: trước khi đo, các test tương đương phải chạy qua hết, tức là test kiểm tra code mới trả ra đúng y kết quả như code cũ. Ví dụ PageParityTest kiểm tra truy vấn mới trả đúng như truy vấn cũ, còn FlowEmissionTest đếm xem dữ liệu bị phát lại bao nhiêu lần. Nhờ vậy bọn em vừa đo được tốc độ, vừa chứng minh được là tối ưu xong không làm sai kết quả.

Mỗi con số đo là trung vị của 7 lần, sau 2 lần chạy làm nóng. Trung vị là xếp 7 số từ nhỏ đến lớn rồi lấy số ở giữa, nên không bị một lần đo bất thường kéo lệch. Còn chạy làm nóng là để bộ nhớ đệm và trình biên dịch ổn định trước đã. Kèm theo mỗi số là khoảng min–max và phần trăm thay đổi, nên kết quả không phụ thuộc vào một lần đo may rủi.

## Slide 10. Giải pháp 1: Tối ưu truy vấn (khoảng 1 phút 30 giây)

Trước khi tối ưu, app nạp cả bảng rồi lọc, sắp xếp, cộng tổng bằng Kotlin. Sau khi tối ưu, việc lọc, sắp xếp và LIMIT k+1 được đẩy xuống cho SQLite làm, đi theo chỉ mục trên cột occurred_at, tức là thời điểm giao dịch, và cột id. Lấy dư một dòng, k+1, là để biết còn trang sau hay không.

Cụ thể có bốn kỹ thuật. Một là phân trang keyset, với PagingSource do nhóm em tự viết. Hai là FTS4 có chuẩn hóa tiếng Việt: chuyển hết về chữ thường, đổi đ thành d, bỏ dấu, làm ở cả lúc ghi lẫn lúc tìm, nên gõ "ca phe" vẫn ra "Cà phê". Ba là tổng của lịch tháng thì tính luôn bằng SUM và GROUP BY trong SQL. Bốn là widget chỉ theo dõi MAX(rowid), tức là mã của dòng mới nhất, thay vì theo dõi cả bảng.

Để kiểm chứng, bọn em dùng EXPLAIN QUERY PLAN, là lệnh bảo SQLite in ra nó định chạy truy vấn theo cách nào. Kết quả là truy vấn mới đi theo chỉ mục, và không còn bước TEMP B-TREE nữa, tức là không phải dựng bảng tạm để sắp xếp.

Bọn em cũng có thử hai hướng nhưng quyết định không làm. Thêm cột ảnh tính sẵn thì chỉ đỡ được 1 đến 4 mi-li-giây, không đáng để phải sửa cấu trúc cơ sở dữ liệu. Còn gắn @Immutable hàng loạt thì vô ích, vì từ Kotlin 2.0, Compose đã bật sẵn Strong Skipping, tức là Compose tự bỏ qua việc vẽ lại những phần không thay đổi. Cả 143 composable, tức là 143 khối giao diện, đều đã được bỏ qua sẵn rồi.

## Slide 11. Giải pháp 2: Khởi động và nút Lưu (khoảng 1 phút 20 giây)

Phần khởi động thì thay đổi có tác dụng là bật R8 cùng với thu gọn tài nguyên, kèm luật keep cho những thành phần dùng reflection như Room, WorkManager, Glance. Reflection là kiểu code tìm class theo tên lúc app đang chạy, R8 không nhìn thấy được, nên phải khai báo giữ lại, không thì app sẽ crash. Kết quả là từ 4 tệp DEX còn 1, số method từ hơn 214 nghìn còn khoảng 37 nghìn, nên ART, là môi trường chạy app trên Android, phải nạp và kiểm tra ít class hơn mỗi lần mở app.

Bọn em cũng đánh dấu là cơ sở dữ liệu đã được khởi tạo rồi, bằng PRAGMA application_id, là một ô số nhỏ lưu ngay trong file SQLite. Nhờ vậy từ lần mở thứ hai trở đi chạy 0 lệnh thay vì 60. WorkManager thì được hẹn chạy ở nền, sau khi khung hình đầu tiên đã hiện ra.

Có hai thứ bọn em thử nhưng không đo ra khác biệt: trì hoãn khởi tạo phần sao lưu, và Baseline Profile. Baseline Profile là danh sách những đoạn code hay dùng lúc khởi động, gửi kèm app để hệ thống biên dịch sẵn từ trước. Nhưng ROM ColorOS trên máy bọn em đo lại không áp dụng profile này.

Với nút Lưu, trước đây sáu use case, tức là sáu luồng nghiệp vụ có ghi dữ liệu, đều phải đợi bốn widget cập nhật lần lượt và kiểm tra ngân sách xong. Giờ phần đó chạy ở nền, gộp các yêu cầu trong 300 mi-li-giây nhưng không bỏ sót lần cập nhật cuối, nên nút Lưu chỉ còn đợi đúng phần ghi dữ liệu.

## Slide 12. Giải pháp 3: Luồng chụp hóa đơn (khoảng 1 phút 15 giây)

Luồng mới đi theo năm bước trên slide. Khi bấm chụp, app nghe sự kiện onCaptureStarted của CameraX, là lúc cảm biến đã chốt xong khung hình, để mở lại nút ngay lúc đó. Việc ghi file và chuẩn hóa ảnh chạy ở nền, xử lý lần lượt từng ảnh qua Mutex, là một cái khóa đảm bảo mỗi lúc chỉ có một ảnh được xử lý, để bộ nhớ không bị cộng dồn. Ảnh được giải mã thẳng về gần kích thước cần dùng bằng ImageDecoder.setTargetSize, thay vì giải mã nguyên 16 megapixel rồi mới thu nhỏ. Trên dải ảnh thì hiện một ô chờ cho ảnh đang xử lý.

ResolutionSelector, phần chọn độ phân giải của CameraX, giúp ảnh tạm nhỏ hơn mà ảnh lưu vẫn giữ 2560 × 2560. Bọn em không bật Zero Shutter Lag, chế độ chụp gần như không có độ trễ màn trập, vì nó phải khởi tạo lại camera và API này vẫn còn đang thử nghiệm.

Về vị trí: chụp liền nhiều ảnh thì dùng chung vị trí trong một phiên 45 giây. App hỏi nhiều nguồn vị trí cùng lúc, nguồn nào trả về sai số dưới 50 mét là dùng luôn rồi tắt GPS. Khi người dùng đổi chỗ thì ưu tiên vị trí mới. App hỗ trợ cả quyền vị trí gần đúng, và tự gắn bù vị trí khi người dùng bật lại định vị.

## Slide 13. Môi trường và dữ liệu thử nghiệm (khoảng 1 phút)

Mọi số chính thức đều đo trên máy thật, là realme RMX3370, chip Snapdragon 870, RAM 8 GB, Android 13 bản ColorOS, màn 120 Hz, camera 16 megapixel. Máy ảo thì chỉ dùng để tham khảo.

Dữ liệu được sinh tất định với seed 42. Seed là hạt giống cho bộ sinh số ngẫu nhiên, cố định seed thì lần nào sinh cũng ra đúng một bộ dữ liệu, nên ai chạy lại cũng ra kết quả như nhau. Có bốn mức: 1.000, 10.000, 20.000 và 50.000 giao dịch. Mật độ khoảng 280 giao dịch mỗi tháng, tức là từ khoảng 1 năm đến 15 năm ghi chép.

Quy trình là 2 lần làm nóng rồi 7 lần đo, lấy trung vị. Khởi động lạnh thì đo 10 lần, bỏ lần đầu. Đối chứng luôn là cùng một APK, chỉ gạt công tắc cũ hay mới.

## Slide 14. Kết quả: Truy vấn không còn tăng theo dữ liệu (khoảng 1 phút 10 giây)

Đồ thị này có trục tung theo thang log, tức là mỗi nấc trên trục là gấp 10 lần, để vẽ chung được cả số vài chục mi-li-giây lẫn vài nghìn mi-li-giây. Đường xám là bản gốc, tăng gần tuyến tính theo số giao dịch. Đường xanh là bản tối ưu, gần như nằm ngang.

Ở 50.000 giao dịch: mở lịch sử từ 4.981 mi-li-giây còn 34, giảm 99,3%. Tìm một từ không có trong dữ liệu từ 6.540 còn 31 mi-li-giây, giảm 99,5%. FTS4 cũng nhanh hơn LIKE 66%, vì LIKE vẫn phải đọc hết tất cả ghi chú. Ảnh mới nhất cho widget từ hơn 5,6 giây còn khoảng 1 mi-li-giây. Lịch tháng thì ít khác biệt, vì truy vấn cũ vốn đã chỉ lấy dữ liệu trong một tháng rồi.

Tóm lại, bản tối ưu nằm trong khoảng 18 đến 42 mi-li-giây trên toàn bộ dải dữ liệu, khớp với độ phức tạp O(log N + k) mà bọn em nói ở phần lý thuyết.

## Slide 15. Kết quả: Thao tác Lưu (khoảng 50 giây)

Bên trái là bản gốc. Lưu một giao dịch rồi tính lại màn Home và widget mất 164 mi-li-giây ở 1.000 giao dịch, nhưng lên tới 12,2 giây ở 50.000, tức là tăng 75 lần. Nguyên nhân nằm ở phần tính lại sau khi ghi, còn bản thân việc ghi thì gần như không đổi.

Bên phải là bản tối ưu. Phần tính lại chỉ còn 44 đến 94 mi-li-giây ở cả bốn mức, đạt mục tiêu dưới 100, và giảm 99,2% ở 50.000.

Còn trên giao diện, khi có 2 widget, thời gian từ lúc bấm Lưu đến lúc màn chi tiết hiện ra giảm từ 265 còn 32 mi-li-giây, giảm 88%. Widget vẫn được cập nhật, chỉ là chạy ở nền sau khi đã chuyển màn rồi.

## Slide 16. Kết quả: Khởi động lạnh (khoảng 1 phút 15 giây)

Đồ thị này là các cấu hình cộng dồn từ A0 đến A3, nghĩa là mỗi cấu hình giữ nguyên các thay đổi trước và thêm một thay đổi mới. Đo ở 20.000 giao dịch, mỗi cấu hình 9 lượt. Thanh đen là khoảng min–max.

Ở đây có hai chỉ số chuẩn của Android. TTID, viết tắt của Time To Initial Display, là thời gian đến khi khung hình đầu tiên hiện lên. TTFD, Time To Full Display, là thời gian đến khi màn hình hiện đầy đủ nội dung và dùng được.

Từ A0 lên A1 không đổi, vì màn Home chỉ đọc dữ liệu của một tháng. Bước có tác dụng là thêm R8 ở A2a: TTFD từ 606 còn 448 mi-li-giây, giảm 26,1%, còn TTID giảm 18,3%. Khoảng min–max của hai cấu hình không chồng lên nhau, nên đây là cải thiện thật chứ không phải do nhiễu đo. Hai bước sau là trì hoãn khởi tạo và Baseline Profile thì không đo ra khác biệt, bọn em ghi lại đúng như vậy.

Đây cũng là câu trả lời cho câu hỏi R8 có ích gì: không chỉ làm APK nhẹ đi mà còn giảm thời gian mở app. Còn phần bỏ khởi tạo lặp làm thời gian mở cơ sở dữ liệu từ 24 còn 1 mi-li-giây, nhưng TTFD chỉ giảm 6%.

## Slide 17. Kết quả: Luồng chụp hóa đơn (khoảng 1 phút 10 giây)

Phần này có ba loại kết quả.

Một là chụp liên tiếp. Thời gian từ lúc chụp đến khi nút mở lại giảm từ 1.300 còn 455 mi-li-giây, giảm 65%. Chụp 10 hóa đơn nhanh hơn 61%, số lần bấm bị bỏ qua từ 40 còn 10. 455 mi-li-giây còn lại là thời gian CameraX lấy nét và đo sáng, cái này phụ thuộc phần cứng.

Hai là bộ nhớ. Chuẩn hóa một ảnh 16 megapixel nhanh hơn 31%. Đỉnh native heap, tức là vùng bộ nhớ nằm ngoài Java mà ảnh bitmap chiếm, giảm 21%, chụp 10 ảnh thì giảm 42%, mà ảnh lưu vẫn giữ nguyên kích thước. Riêng thời gian mở màn chụp chỉ giảm 4%, lợi ích thật ở đây là camera chỉ phải khởi tạo một lần.

Ba là vị trí. Trong nhà, GPS yếu, thời gian đến khi ảnh có vị trí giảm từ 11,5 giây còn 650 mi-li-giây. Các tình huống đổi chỗ, chỉ cấp quyền vị trí gần đúng, hay tắt rồi bật lại định vị thì bản cũ đều thất bại, bản mới đều gắn đúng. Mấy tình huống này dùng vị trí giả lập, nên là kiểm tra phần logic xử lý.

## Slide 18. Hạn chế (khoảng 1 phút)

Bọn em xin nêu ba hạn chế.

Về thiết bị: bọn em mới đo trên một máy chạy ColorOS. Trên máy này Macrobenchmark, là thư viện đo hiệu năng chính thức của Google, tự động thao tác và đo trên app thật, lại không chạy được. Nên số khung hình và heap trên giao diện chỉ có từ máy ảo. Baseline Profile cũng không được áp dụng. Và bọn em chưa thử trên máy cấu hình thấp.

Về cách đo: truy vấn được đo ở bản debug với cơ sở dữ liệu nằm trong bộ nhớ, nên chỉ dùng để so tương đối giữa cũ và mới. Luồng chụp thì được bấm qua adb, là công cụ dòng lệnh để điều khiển điện thoại từ máy tính, và số lượt còn ít.

Về những gì chưa đo: pin, nhiệt độ và dung lượng ảnh thật. Theo ước tính, 50.000 giao dịch cần khoảng 30 GB ảnh, nên có khi bộ nhớ máy đầy trước cả khi truy vấn kịp chậm.

## Slide 19. Kết luận và hướng phát triển (khoảng 1 phút)

Tóm lại, nhóm em đã xây được cách đo tách riêng đóng góp của từng kỹ thuật bằng tám công tắc, có bộ dữ liệu từ 1.000 đến 50.000 giao dịch, và có bộ test tương đương. Trên nền đó, bọn em tối ưu truy vấn, khởi động, nút Lưu và luồng chụp hóa đơn.

Kết quả chính ở 50.000 giao dịch: lịch sử giảm 99,3%, tìm kiếm giảm 99,5%, nút Lưu giảm 99,2%. R8 giảm thời gian khởi động 26%. Thời gian chờ nút chụp giảm 65%. Bọn em cũng ghi lại cả những kết quả âm, có số đo đầy đủ: cột tính sẵn, @Immutable, khởi tạo trì hoãn và Baseline Profile.

Hướng tiếp theo là đo trên nhiều máy hơn, nhất là máy yếu và máy chạy Android gốc, và đưa phép đo truy vấn vào quy trình kiểm thử tự động. Về tính năng thì bản đồ ảnh cần gom cụm marker, sao lưu cần xử lý theo luồng, và nhận dạng hóa đơn ngay trên máy sẽ là một bài toán tối ưu mới.

## Slide 20. Cảm ơn (khoảng 15 giây)

Phần trình bày của nhóm em đến đây là hết ạ. Tiếp theo bọn em xin demo trực tiếp trên điện thoại khoảng 10 phút, sau đó rất mong được nghe câu hỏi và góp ý của thầy và các bạn. Em cảm ơn thầy và các bạn đã lắng nghe.

---

## Gợi ý chia demo 10 phút

Mỗi demo nói trước ba ý: vấn đề gì, công cụ gì, kỳ vọng gì. Dùng màn hình công tắc PerfFlags trên một bản cài, không cài hai bản. Chi tiết thao tác xem `KICH-BAN-DEMO.md`.

| Thời gian | Demo | Vấn đề | Công cụ | Kỳ vọng |
| --- | --- | --- | --- | --- |
| 2 phút | Tìm kiếm ở 20.000 giao dịch, gõ "ca phe" | Bản cũ quét cả bảng, không tìm được khi gõ không dấu | Công tắc SQL và FTS4, toast hiện thời gian | Cũ hơn 1 giây; mới vài chục ms và ra "Cà phê" |
| 2 phút | Bấm Lưu khi có 2 widget | Nút Lưu chờ widget cập nhật | Công tắc Bấm Lưu | Mới chuyển màn gần như tức thì, widget vẫn cập nhật sau đó |
| 3 phút | Chụp liền nhiều hóa đơn | Nút chụp bị khóa khoảng 1,3 giây mỗi tấm | Công tắc Chụp ảnh | Mới bấm liên tục được, ảnh xử lý ở nền |
| 2 phút | Tắt định vị, chụp, rồi bật lại | Ảnh cũ mất vị trí | Công tắc Vị trí khi chụp | Mới tự gắn bù vị trí khoảng 2 giây sau khi bật |
| 1 phút | Mở lại app | Khởi động | Log "Fully drawn" | Nói ngắn: R8 là cải thiện chính, số đo ở slide 16 |

---

## Bảng thuật ngữ (để cả nhóm ôn trước khi vấn đáp)

| Thuật ngữ | Giải thích ngắn khi bị hỏi |
| --- | --- |
| Ngưỡng Nielsen | Ba mốc thời gian phản hồi của Jakob Nielsen (Nielsen Norman Group): 0,1 giây thấy tức thì, 1 giây vẫn giữ mạch suy nghĩ, 10 giây bắt đầu mất tập trung. |
| Android vitals | Bộ chỉ số chất lượng Google theo dõi cho app trên Google Play. Khởi động lạnh từ 5 giây trở lên bị coi là quá chậm. |
| Offline-first | App thiết kế để chạy không cần mạng, dữ liệu nằm trên máy. |
| Khởi động lạnh | Mở app khi tiến trình chưa chạy, phải tạo mọi thứ từ đầu, là trường hợp chậm nhất. |
| TTID / TTFD | Time To Initial Display: đến khung hình đầu tiên. Time To Full Display: đến khi màn hình đầy đủ nội dung, dùng được. |
| O lớn, O(N log N), O(log N + k) | Cách mô tả thời gian chạy tăng theo kích thước dữ liệu N. O(log N + k) gần như không đổi khi N tăng. |
| Chỉ mục, B-tree | Chỉ mục giống mục lục sách. B-tree là cấu trúc cây SQLite dùng để lưu chỉ mục, tra cứu nhanh theo log N. |
| OFFSET và keyset | OFFSET bỏ qua n dòng nhưng vẫn phải đi qua chúng. Keyset nhớ khóa dòng cuối trang trước, trang nào cũng nhanh như nhau. |
| FTS4 | Bảng tìm kiếm toàn văn của SQLite, giống mục lục từ, không phải quét từng ghi chú như LIKE. |
| EXPLAIN QUERY PLAN, TEMP B-TREE | Lệnh in ra cách SQLite định chạy truy vấn. TEMP B-TREE nghĩa là phải dựng bảng tạm để sắp xếp. |
| Room, distinctUntilChanged | Room là lớp bọc SQLite của Google. distinctUntilChanged chỉ cho kết quả đi tiếp khi khác lần trước. |
| R8, DEX, luật keep, reflection | R8 thu gọn và tối ưu mã lúc build. DEX là định dạng mã Android chạy. Luật keep là danh sách bắt buộc giữ. Reflection là tìm class theo tên lúc chạy nên R8 không thấy. |
| ART | Android Runtime, môi trường chạy app trên Android. |
| Baseline Profile | Danh sách code hay dùng lúc khởi động, gửi kèm app để hệ thống biên dịch sẵn. ColorOS trên máy đo không áp dụng. |
| Macrobenchmark | Thư viện đo hiệu năng chính thức của Google, tự thao tác và đo trên app thật. |
| Strong Skipping, @Immutable, composable | Composable là một khối giao diện Compose. Strong Skipping (mặc định từ Kotlin 2.0) tự bỏ qua vẽ lại phần không đổi, nên gắn @Immutable thêm không có tác dụng. |
| Bitmap, native heap, MiB | Bitmap là ảnh đã giải mã ra RAM, tốn rộng × cao × 4 byte. Native heap là vùng bộ nhớ ngoài Java nơi bitmap nằm. MiB xấp xỉ megabyte. |
| Mutex | Khóa đảm bảo mỗi lúc chỉ một ảnh được xử lý. |
| Zero Shutter Lag | Chế độ chụp gần như không có độ trễ màn trập của CameraX, còn đang thử nghiệm. |
| Trung vị, làm nóng, min–max | Trung vị là số ở giữa sau khi xếp thứ tự, không bị lần đo bất thường kéo lệch. Làm nóng là chạy trước cho bộ nhớ đệm và trình biên dịch ổn định. |
| Seed | Hạt giống bộ sinh số ngẫu nhiên, cố định thì dữ liệu sinh ra lần nào cũng giống nhau. |
| Thang log | Trục mà mỗi nấc là gấp 10 lần, để vẽ chung số rất nhỏ và rất lớn. |
| adb | Công cụ dòng lệnh điều khiển điện thoại Android từ máy tính. |
