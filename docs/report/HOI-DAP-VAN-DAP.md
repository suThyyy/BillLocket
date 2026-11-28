# Câu hỏi vấn đáp dự kiến — BillLocket

Ở buổi 20/11/2026, giảng viên hỏi trực tiếp **từng thành viên** về cơ chế kỹ thuật và chấm **chung cho cả nhóm** (xem `GOP-Y-GIANG-VIEN.md`). Mọi thành viên đọc hết file này, không chỉ phần mình làm. Mỗi câu trả lời nên nói được: *vấn đề → cơ chế → trong BillLocket làm ở đâu → số đo*.

## A. Bức tranh chung và phương pháp

**1. Đề tài nằm ở đâu trong bức tranh hiệu năng di động? Vì sao chọn phần này?**
Có 7 mảng: khởi động, dựng hình/độ mượt, bộ nhớ, dữ liệu cục bộ & I/O, mạng, năng lượng, kích thước (Hình 1.1). Nhóm tập trung vào khởi động, dữ liệu cục bộ và tính toán lại, vì BillLocket là ứng dụng *offline-first*: mọi giao dịch nằm trên máy, không có máy chủ lọc hộ, nên chi phí tăng theo số giao dịch $N$. Frame time và heap được đo để kiểm chứng; mạng và năng lượng ngoài phạm vi.

**2. Làm sao chắc số đo không phải "ăn may" một lần?**
- Macrobenchmark chạy nhiều lần lặp cho mỗi kịch bản, báo trung vị và P90; trên máy thật làm 3 phiên × 10 lần.
- S8 có 2 lượt làm nóng rồi 7 lượt đo.
- Cùng thiết bị, cùng bộ dữ liệu sinh từ seed cố định (`Random(42)`), cùng bản build. Chỉ khác cờ `PerfFlags`, nên mỗi bước chỉ khác đúng một kỹ thuật.
- Có test kiểm tra kết quả cũ/mới giống nhau (`PageParityTest`, `CalendarFlowTest`), nên nhanh hơn mà không sai.

**3. Macrobenchmark đo TTID/TTFD thế nào?**
- Chạy app thật như người dùng, từ một APK test riêng điều khiển qua UiAutomator, rồi đọc trace hệ thống (Perfetto).
- TTID: lúc hệ thống vẽ khung hình đầu tiên của Activity.
- TTFD: lúc app gọi `reportFullyDrawn()`. BillLocket gọi qua `ReportDrawnWhen { !state.isLoading }` ở Home.
- `CompilationMode.None` xóa mã đã biên dịch trước mỗi lượt, để đo trường hợp xấu nhất; `Partial(BaselineProfileMode.Require)` thì cài kèm Baseline Profile.

**4. Vì sao đo trên emulator có hạn chế?**
Emulator dùng chung CPU, RAM và GPU giả lập với máy tính, nên TTID và frame time tuyệt đối sai lệch. Số emulator chỉ dùng so sánh tương đối giữa các cấu hình; số chính thức đo trên máy thật theo `HUONG-DAN-DO.md`.

## B. Nhóm 1–2: dữ liệu cục bộ

**5. Vì sao `page()` cũ chậm dần theo N?**
Nó nạp **toàn bộ** giao dịch kèm ảnh (`listActive()`), map sang domain, lọc và sắp xếp bằng Kotlin, rồi mới cắt 50 dòng. Chi phí là O(N) đọc + O(N log N) sắp xếp, và heap cũng tăng theo N (~37 MB ở 50k).

**6. Index B-tree giúp gì? Vì sao cần index ghép `(occurred_at, id)`?**
B-tree lưu khóa đã sắp xếp, tìm một khóa mất O(log N). Index `(occurred_at, id)` đã đúng thứ tự `ORDER BY occurred_at DESC, id DESC`, nên SQLite đi dọc index và **dừng ngay sau `LIMIT`**, không phải sắp xếp tạm (`USE TEMP B-TREE`). Cột `id` làm khóa phụ để thứ tự ổn định khi nhiều giao dịch trùng thời điểm.

**7. Keyset khác OFFSET thế nào?**
`LIMIT k OFFSET p·k` vẫn phải đọc rồi bỏ p·k dòng đầu, nên trang càng sâu càng chậm: O(log N + p·k). Keyset nhớ con trỏ của dòng cuối, gồm `(occurred_at, id)`, và hỏi `WHERE (occurred_at < ?) OR (occurred_at = ? AND id < ?)`. Cách này nhảy thẳng vào index với chi phí O(log N + k), và không trùng hay sót dòng khi có giao dịch mới chèn vào. Số đo: thời gian mỗi trang giữ phẳng từ trang 1 đến trang 40.

**8. Sao không dùng `PagingSource` có sẵn của Room?**
`PagingSource` Room sinh ra dùng OFFSET. Nhóm tự viết `TransactionPagingSource` với key là con trỏ keyset. `getRefreshKey` trả `null`, vì keyset chỉ đi về phía cũ hơn; làm mới thì tải lại từ đầu.

**9. FTS4 nhanh hơn `LIKE '%x%'` vì sao?**
`LIKE` có `%` ở đầu thì không dùng được index, phải quét mọi dòng. FTS4 có **chỉ mục đảo**: từ → danh sách docid chứa từ đó, nên tìm theo từ mất O(log V + m). Ở 50k, từ khóa không có trong dữ liệu: `LIKE` 42,2 ms, FTS 7,2 ms.

**10. Tìm "ca phe" ra "Cà phê" thế nào?**
Tokenizer `simple` của FTS4 chỉ hạ chữ thường ASCII. Nhóm tự chuẩn hóa văn bản (bỏ dấu, `đ → d`, viết thường) **cả khi ghi chỉ mục lẫn khi tìm** (`SearchText`). Dữ liệu cũ được dựng lại chỉ mục bằng migration DB 1 → 2. Đánh đổi: FTS tìm theo **đầu từ**, không khớp chuỗi con giữa từ (ví dụ "afe" trong "cafe").

**11. `EXPLAIN QUERY PLAN` cho biết gì?**
Kế hoạch SQLite định chạy:
- `SCAN`: quét cả bảng.
- `SEARCH ... USING INDEX`: dùng index.
- `USE TEMP B-TREE FOR ORDER BY`: phải sắp xếp tạm.

`page()` cũ có sắp xếp tạm toàn bảng; `page()` mới đi theo `index_transactions_occurred_at_id`. Các biến thể lọc theo ngày hoặc FTS vẫn sắp xếp tạm, nhưng chỉ trên tập đã lọc.

**12. Vì sao không làm bảng ảnh đại diện tính sẵn (N7)?**
Đã đo: subquery lấy ảnh đầu tiên dùng index `(transaction_id, position)` và chỉ chạy cho 50–200 dòng của trang, nên chỉ tốn thêm 1,3–4,0 ms ở 50k. Làm bảng tính sẵn thì phải nâng schema, đồng bộ khi thêm/sửa/xóa/đổi thứ tự ảnh, và có rủi ro lệch dữ liệu. Lợi ích không đáng.

## C. Nhóm 3: luồng phản ứng và tính lại

**13. Vì sao `Flow` của Room phát lại khi dữ liệu không đổi?**
`InvalidationTracker` của Room theo dõi theo **bảng**, không theo dòng. Mọi lần ghi vào bảng `transactions` làm mọi `Flow` đọc bảng đó chạy lại truy vấn và phát kết quả, kể cả khi kết quả y hệt.

**14. `distinctUntilChanged` hoạt động thế nào?**
So sánh giá trị mới với giá trị vừa phát bằng `equals`. Nếu bằng thì bỏ, nên phía sau (map, StateFlow, recomposition) không chạy lại. Số đo: sau 1 lần ghi không liên quan, chế độ cũ phát thừa 1 lần ở cả 4 Flow, chế độ mới không phát thừa lần nào.

**15. "Đẩy tổng hợp xuống SQL" là gì?**
Thay vì đọc mọi giao dịch của tháng rồi cộng tiền theo ngày bằng Kotlin, viết `SUM(...) GROUP BY local_date_epoch_day` để SQLite trả về tối đa 31 dòng tổng. Calendar ở 50k: 28,4 ms → 7,4 ms.

**16. Vì sao gắn `@Immutable` gần như không có tác dụng (N4)?**
Kotlin 2.0.21 bật **strong skipping** mặc định: composable vẫn được bỏ qua kể cả khi tham số "không ổn định", bằng cách so sánh tham chiếu. Compose compiler reports cho thấy 143/143 composable có tên đã skippable sẵn. Nhóm chỉ sửa những chỗ tạo đối tượng mới mỗi lần, ví dụ truyền `selected: Boolean` thay vì cả ngày đang chọn.

## D. Nhóm 4: khởi động

**17. Giảm APK thì có làm app chạy nhanh hơn không? Vì sao bật R8?**
Giảm dung lượng tải về **không** phải mục tiêu. Mục tiêu là khởi động: ít tệp DEX và ít lớp hơn nên ART nạp và xác minh ít hơn, mã đã inline chạy nhanh hơn ngay từ đầu. Đánh giá bằng TTID/TTFD (R1 → R2 của Bảng B, chỉ khác việc bật R8). Kích thước APK chỉ là số phụ.

**18. R8 cắt mã thư viện không có mã nguồn bằng cách nào?**
- R8 làm việc trên **bytecode** (`.class` trong JAR/AAR).
- Nó bắt đầu từ các **điểm vào**: các thành phần trong `AndroidManifest.xml` và các luật `-keep`.
- Từ đó lần theo mọi lời gọi, truy cập trường và kế thừa để đánh dấu những gì tới được (*reachability*). Phần không tới được bị bỏ (*tree shaking*).
- Sau đó tối ưu (inline, gộp lớp, bỏ nhánh chết) và đổi tên.

**19. "Trình biên dịch tự tối ưu rồi, cần gì làm?"**
AGP mặc định `isMinifyEnabled = false` cho release; BillLocket trước đây cũng vậy. Bật R8 là quyết định phải làm và có rủi ro. Code dùng **reflection** (lớp sinh mã của Room, `ListenableWorker` của WorkManager, receiver của Glance) trông như không ai gọi, nên phải viết luật `-keep`; thiếu luật thì app vẫn build được nhưng lỗi lúc chạy. Vì vậy phải kiểm thử lại trên bản đã thu gọn.

**20. Baseline Profile là gì, khác JIT/AOT thế nào?**
- Bình thường ART thông dịch rồi JIT các hàm nóng, và chỉ biên dịch AOT dần qua Cloud Profile hoặc khi máy rảnh.
- Baseline Profile là danh sách lớp/hàm dùng ở luồng khởi động và cuộn. Danh sách này được đóng gói trong APK; `ProfileInstaller` báo ART biên dịch AOT các hàm đó **ngay khi cài**, nên lần mở đầu tiên đã chạy mã máy.
- Danh sách được sinh bằng `BaselineProfileGenerator`, chạy luồng thật trên thiết bị.

**21. Khởi tạo trì hoãn `AndroidPortableBackup` để làm gì? Có làm sai ngữ nghĩa không?**
- Trước đây `MainApplication` inject lớp này, và `init` của nó quét thư mục phục hồi (I/O) trên luồng chính lúc mở app.
- Nay dùng `dagger.Lazy`: chỉ dựng khi thật sự có lần nhập backup bị dở (kiểm tra bằng một lần liệt kê thư mục).
- Nếu có import dở thì vẫn phục hồi đồng bộ như cũ, nên ngữ nghĩa giữ nguyên.

## E. Bộ nhớ (câu giảng viên đã hỏi nhóm khác)

**22. Cache ảnh trong RAM hoạt động thế nào? LRU là gì?**
- Coil có 2 tầng cache.
  - **Memory cache:** giữ Bitmap đã giải mã trong RAM. BillLocket giới hạn ở 25% bộ nhớ ứng dụng.
  - **Disk cache:** giữ tệp đã tải hoặc biến đổi trên bộ nhớ trong, giới hạn 512 MB.
- Khi đầy, cache bỏ phần tử **ít được dùng gần đây nhất** (*Least Recently Used*). Cài đặt gồm một bảng băm để tra O(1) và một danh sách liên kết theo thứ tự truy cập: mỗi lần đọc thì đưa phần tử lên đầu, khi vượt giới hạn dung lượng thì xóa từ cuối.
- Không phải mọi ảnh đọc lên đều được giữ mãi; giới hạn dung lượng ngăn tràn RAM.
- Bitmap được giải mã theo kích thước khung hiển thị, vì bộ nhớ = W × H × 4 byte. Một ảnh 1080×1440 chiếm khoảng 6,2 MB nếu giải mã nguyên kích thước.
