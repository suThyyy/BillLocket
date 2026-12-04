# Câu hỏi vấn đáp dự kiến — BillLocket

Buổi báo cáo của nhóm là **thứ 6, 4/12/2026**. Thầy Lê Bá Cường hỏi **bất kỳ thành viên nào** về cơ chế kỹ thuật, kể cả phần mình không trực tiếp làm, và chấm **chung cho cả nhóm** (xem [GOP-Y-GIANG-VIEN.md](../03-khao-sat/GOP-Y-GIANG-VIEN.md)). Thầy từng chê Nhóm 8 sơ sài vì không trả lời được từng thành viên (câu LRU), và chê Nhóm 3 chỉ giảm dung lượng APK (câu R8 cắt thư viện thế nào). Mỗi câu nên nói được: *vấn đề → cơ chế → trong BillLocket làm ở đâu → số đo*.

## Cách dùng

1. **Tự luyện:** mỗi người tự trả lời **to** từng câu, **không nhìn đáp án**, rồi mới đối chiếu. Câu nào vấp thì tick vào bảng bên dưới sau khi đã nói trôi chảy được 2 lần liên tiếp.
2. **Hai buổi hỏi chéo:** người hỏi **chọn câu không thuộc phần của người trả lời** (ví dụ người làm Paging bị hỏi R8, người làm khởi động bị hỏi FTS4). Người hỏi bấm giờ, mỗi câu tối đa 1 phút.
3. **Số:** chỗ ghi `[MÁY THẬT: ...]` là số đo trên realme RMX3370 đang chờ điền, không tự bịa. Số đợt tối ưu 2 lấy từ [KET-QUA.md](../assets/perf/rmx3370-dot2/KET-QUA.md) (Bảng 4.9). Số emulator thì nói rõ là "emulator".
4. Khung câu trả lời nói miệng: *người dùng thấy gì → nguyên nhân → công cụ đo → kỹ thuật → số trước/sau*.

### Bảng tick

Tick `x` khi thành viên tự trả lời được, không nhìn đáp án.

| Câu | [TV1] | [TV2] | [TV3] |
| --- | --- | --- | --- |
| 1 |  |  |  |
| 2 |  |  |  |
| 3 |  |  |  |
| 4 |  |  |  |
| 5 |  |  |  |
| 6 |  |  |  |
| 7 |  |  |  |
| 8 |  |  |  |
| 9 |  |  |  |
| 10 |  |  |  |
| 11 |  |  |  |
| 12 |  |  |  |
| 13 |  |  |  |
| 14 |  |  |  |
| 15 |  |  |  |
| 16 |  |  |  |
| 17 |  |  |  |
| 18 |  |  |  |
| 19 |  |  |  |
| 20 |  |  |  |
| 21 |  |  |  |
| 22 |  |  |  |
| 23 |  |  |  |
| 24 |  |  |  |
| 25 |  |  |  |
| 26 |  |  |  |
| 27 |  |  |  |
| 28 |  |  |  |
| 29 |  |  |  |
| 30 |  |  |  |
| 31 |  |  |  |
| 32 |  |  |  |
| 33 |  |  |  |
| 34 |  |  |  |
| 35 |  |  |  |
| 36 |  |  |  |
| 37 |  |  |  |
| 38 |  |  |  |
| 39 |  |  |  |
| 40 |  |  |  |
| 41 |  |  |  |
| 42 |  |  |  |
| 43 |  |  |  |
| 44 |  |  |  |
| 45 |  |  |  |
| 46 |  |  |  |
| 47 |  |  |  |
| 48 |  |  |  |
| 49 |  |  |  |
| 50 |  |  |  |
| 51 |  |  |  |
| 52 |  |  |  |
| 53 |  |  |  |
| 54 |  |  |  |
| 55 |  |  |  |
| 56 |  |  |  |
| 57 |  |  |  |
| 58 |  |  |  |
| 59 |  |  |  |
| 60 |  |  |  |
| 61 |  |  |  |
| 62 |  |  |  |
| 63 |  |  |  |
| 64 |  |  |  |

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
Emulator dùng chung CPU, RAM và GPU giả lập với máy tính, nên TTID và frame time tuyệt đối sai lệch. Số emulator chỉ dùng so sánh tương đối giữa các cấu hình; số chính thức đo trên máy thật theo `docs/04-do-luong/HUONG-DAN-DO.md`.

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

## F. Câu mở rộng cho buổi 4/12 (hỏi bất kỳ thành viên nào)

Các câu 23–37 nhắm vào những chỗ thầy dễ hỏi vặn: khác gì project khóa trước, số liệu có thực tế không, cơ chế bên dưới từng kỹ thuật. Các số nêu "emulator" lấy từ báo cáo (Emulator API 34).

**23. Đề tài này khác gì project khóa trước, có gì sâu?**
- Có bằng chứng ngoài thực tế: Cashew (app chi tiêu offline, mã nguồn mở) có issue #1090, thêm giao dịch trễ ~1 s ở vài nghìn giao dịch. Họ chỉ ra ba nguyên nhân: thiếu index, truy vấn không giới hạn, mọi luồng dữ liệu chạy lại sau mỗi lần ghi. BillLocket đã xử lý đúng ba chỗ đó.
- Sâu ở chỗ **đo theo quy mô** (1k, 10k, 20k, 50k giao dịch) và có bằng chứng cơ chế (`EXPLAIN QUERY PLAN`), không chỉ nói "nhanh hơn".
- Có **hai kết quả âm** được đo rồi bỏ: bảng ảnh đại diện tính sẵn (N7, chỉ tốn thêm 1,3–4,0 ms ở 50k) và gắn `@Immutable` hàng loạt (N4, vì strong skipping đã bật sẵn). Biết đo để quyết định không làm cũng là một đóng góp.
- Phép đo "bấm Lưu → Home/widget tính lại theo N" so được trực tiếp với con số ~1 s của Cashew: [MÁY THẬT: thời gian lưu giao dịch ở 1k / 10k / 20k / 50k, bản Trước và bản Sau].

**24. 50.000 giao dịch có thực tế không?**
- Không nói đó là người dùng điển hình. Nhóm dùng mô hình **~280 giao dịch/tháng** cho người ghi chép kỹ (~9 khoản/ngày; người phổ thông ~85/tháng). Số tham chiếu: khảo sát Atlanta Fed 2024 (Mỹ), khoảng 48 lần thanh toán/người/tháng. Chưa tìm được số liệu công khai của Việt Nam.
- Mật độ giữ cố định, cái tăng là **số năm**: 10.000 giao dịch ≈ 3 năm, 20.000 ≈ 6 năm, 50.000 ≈ 15 năm. 50k là **giới hạn trên / kiểm thử chịu tải**, dùng để chứng minh xu hướng.
- Giới hạn thật với người dùng là **dung lượng ảnh**: ~30% giao dịch có 1–3 ảnh, ~1 MB/ảnh (ước tính), 6 năm khoảng 12 GB. Bộ nhớ trong cạn trước khi truy vấn chậm. Bộ dữ liệu thử dùng hard link từ 12 ảnh mẫu nên che chi phí này. [MÁY THẬT: kích thước thật của 10 ảnh hóa đơn chụp qua app]

**25. App offline thì tối ưu ở đâu, khác app có server thế nào?**
App có server (như Nhóm 2) phân trang ở API, lọc ở máy chủ, nhờ CDN resize ảnh. BillLocket không có server nên **mọi chi phí nằm trên máy người dùng**: CPU lọc/sắp xếp, RAM nạp dữ liệu, truy vấn chạy lại khi ghi, dung lượng ảnh. Vì vậy phân trang là trên SQLite cục bộ (keyset), lọc và tổng hợp đẩy xuống SQL, ảnh phải xử lý ngay tại máy lúc chụp. Chi phí tăng theo số giao dịch $N$ và theo số năm dùng.

**26. Vì sao lưu một giao dịch có thể chậm dần? `InvalidationTracker` hoạt động thế nào? `distinctUntilChanged` chặn được gì và không chặn được gì?**
- Một lần lưu ghi vài bảng (`transactions`, `transaction_images`, `transaction_search`). Room dùng `InvalidationTracker`: trigger SQLite đánh dấu **bảng** nào vừa bị ghi; khi transaction kết thúc, Room báo cho mọi `Flow` quan sát bảng đó chạy lại truy vấn. Granularity là bảng, không phải dòng. Home, lịch, widget, Insights, ngân sách đều chạy lại; nếu truy vấn quét cả bảng thì thời gian lưu tăng theo $N$ (đúng lỗi Cashew).
- `distinctUntilChanged` so kết quả mới với kết quả vừa phát bằng `equals`; bằng nhau thì không phát tiếp, nên map, `StateFlow` và recomposition phía sau không chạy. Nó **chặn được phát thừa** (ví dụ ghi ở tháng khác không làm Home dựng lại).
- Nó **không chặn được** việc truy vấn vẫn chạy lại, vì phép so nằm sau truy vấn. Chi phí truy vấn chỉ giảm nhờ truy vấn hẹp theo tháng, index và `SUM ... GROUP BY`. Chi phí ghi (kể cả cập nhật FTS) cũng không thuộc phạm vi của nó. Mã: `TransactionRepositoryImpl.kt:55-60`.

**27. Keyset khác OFFSET thế nào? Vì sao `getRefreshKey` trả `null`?**
- OFFSET: `LIMIT k OFFSET p·k` phải đọc rồi bỏ p·k dòng đầu, chi phí O(log N + p·k), trang sâu thì chậm. Keyset: nhớ cặp `(occurred_at, id)` của dòng cuối, hỏi `WHERE (occurred_at < ?) OR (occurred_at = ? AND id < ?) ... LIMIT k`; nhờ index `(occurred_at, id)` nhảy thẳng vào vị trí, O(log N + k). Không trùng hay sót dòng khi có giao dịch mới chèn vào.
- `getRefreshKey` trả `null` vì keyset chỉ đi về phía cũ hơn, không có `prevKey` để nạp ngược. Nếu làm mới tại vị trí đang cuộn thì mất các dòng phía trên, nên làm mới luôn tải lại từ dòng mới nhất. `Prepend` trả trang rỗng. Mã: `TransactionPagingSource.kt:25,41`.

**28. FTS4 lưu gì, chỉ mục đảo là gì, vì sao phải bỏ dấu tiếng Việt cả khi ghi lẫn khi tìm?**
- FTS4 là bảng ảo; SQLite tách văn bản thành từ (token) rồi lưu **chỉ mục đảo**: mỗi từ → danh sách `docid` (dòng) chứa từ đó. Tìm một từ là tra từ trong cấu trúc có thứ tự rồi lấy danh sách, không quét từng dòng. Trong BillLocket, bảng `transaction_search` chứa ghi chú; cột `transaction_id` khai báo `notIndexed` (`Entities.kt:210`).
- Tokenizer `simple` chỉ hạ chữ thường **ASCII**, nên "Cà phê" không khớp "ca phe". Nhóm chuẩn hóa (hạ chữ, NFD bỏ dấu, `đ → d`, ký tự lạ thành khoảng trắng) bằng `SearchText.normalize` (`SearchText.kt:20-25`).
- Phải làm **cả hai phía**: chỉ mục chứa "ca phe" mà truy vấn còn dấu "cà phê" thì không khớp, và ngược lại. Truy vấn thành `ca* phe*` (khớp đầu từ, `SearchText.kt:32-35`). Ghi chú gốc vẫn nằm ở `transactions.note`; chỉ bản sao trong chỉ mục bị bỏ dấu.

**29. `EXPLAIN QUERY PLAN` đọc thế nào? `SCAN` và `SEARCH USING INDEX` khác gì? `USE TEMP B-TREE FOR ORDER BY` là gì?**
- `EXPLAIN QUERY PLAN` cho biết SQLite **định** chạy truy vấn thế nào, không chạy thật.
- `SCAN`: duyệt cả bảng, O(N). `SEARCH ... USING INDEX`: dùng index nhảy tới đúng khoảng dòng cần, O(log N + số dòng khớp).
- `USE TEMP B-TREE FOR ORDER BY`: không có index đúng thứ tự nên SQLite gom mọi dòng khớp vào cấu trúc tạm rồi sắp xếp, O(M log M), và chưa trả được dòng đầu khi chưa đọc hết. Với index `(occurred_at, id)` khớp `ORDER BY`, dòng này biến mất và truy vấn dừng ngay sau `LIMIT`.
- Cách trình bày: `page()` cũ `SCAN transactions` kèm sắp xếp tạm; `page()` mới `SEARCH ... USING INDEX index_transactions_occurred_at_id`. Index khai báo ở `Entities.kt:71`.

**30. R8 cắt thư viện không có mã nguồn bằng cách nào? Vì sao nói nó là phần phụ? AGP có tự bật không?**
- R8 làm trên **bytecode**, không cần mã nguồn: bắt đầu từ điểm vào (thành phần khai báo trong Manifest và các luật `-keep`, gồm luật đi kèm thư viện), lần theo lời gọi để đánh dấu cái tới được, bỏ phần còn lại (*tree shaking*), rồi inline, gộp lớp, đổi tên.
- **AGP không tự bật.** Mặc định `isMinifyEnabled = false` cho release. BillLocket bật tường minh ở `app/build.gradle.kts:36-38`, có cờ `-PperfNoMinify=true` để tắt khi cần đo riêng đóng góp của R8. Reflection (Room, WorkManager, Glance) cần luật `-keep`, nên phải kiểm thử lại bản thu gọn.
- Là **phần phụ có đo**, không phải đóng góp chính: giảm dung lượng không phải mục tiêu, và thầy đã chê Nhóm 3 vì chỉ làm phần này. Số phụ (báo cáo, S9): APK `release` −21,7%, DEX −88,9% (4 tệp → 1 tệp), số lớp 39.124 → 8.098. Tác động lên khởi động trên emulator **chưa kết luận được** (nhiễu). [MÁY THẬT: TTID/TTFD lạnh R1 so với R2, trung vị và P90]

**31. Baseline Profile là gì, khác JIT/AOT ra sao, vì sao không chắc thấy khác biệt trên máy mạnh?**
- ART bình thường thông dịch, JIT các hàm nóng khi chạy, rồi biên dịch AOT dần lúc máy rảnh. Lần chạy đầu sau khi cài vì thế chạy nhiều mã chưa biên dịch.
- Baseline Profile là danh sách lớp/hàm của luồng khởi động và cuộn, đóng gói trong APK; `ProfileInstaller` cho ART biên dịch AOT chúng ngay khi cài. Sinh bằng `BaselineProfileGenerator` chạy luồng thật.
- Trên máy mạnh (Snapdragon 870) JIT làm nóng rất nhanh và ART tự biên dịch nền sau vài lần chạy, nên khác biệt chủ yếu nằm ở **lần mở đầu tiên sau cài** và có thể chìm trong nhiễu. Trên emulator nhóm chưa kết luận được. Vì vậy chỉ so bằng `CompilationMode.None` với `Partial(BaselineProfileMode.Require)`. [MÁY THẬT: TTID/TTFD lạnh R3 so với R4; nếu chênh lệch nằm trong nhiễu thì nói thẳng là không chứng minh được]

**32. Đo thế nào cho khỏi bị "lần đó thế, lần khác không thế"?**
- Macrobenchmark chạy nhiều lượt lặp mỗi kịch bản, có lượt làm nóng bỏ đi (S8: 2 làm nóng + 7 đo); báo **trung vị** (không bị một lần dị thường kéo lệch) và **P90** (xem trường hợp xấu). Trên máy thật: 3 phiên × 10 lần.
- `CompilationMode` đặt cố định: `None` để đo trường hợp xấu nhất, `Partial` + Baseline Profile để đo trường hợp thực tế sau cài.
- Cùng bộ dữ liệu sinh từ `seed = 42` (giống nhau từng dòng), cùng máy, cùng bản build; mỗi bước chỉ đổi đúng một kỹ thuật. Có test kiểm tra kết quả cũ/mới trùng nhau. Bằng chứng nhiễu: ở emulator có lần TTFD ấm 18.022 ms, nên nhóm không dùng các số khởi động đó để kết luận.

**33. Bitmap 16 MP tốn bao nhiêu RAM? Vì sao xoay ảnh lại tốn gấp đôi? `inSampleSize` là gì?**
- Bitmap giải mã `ARGB_8888` tốn W × H × 4 byte. Ảnh 16 MP (4608 × 3456) là 4608 × 3456 × 4 ≈ 63,7 triệu byte ≈ **61 MB**, bất kể file JPEG chỉ vài MB.
- Ở chế độ CŨ, `decodeLegacy` chỉ giảm mẫu khi cạnh dài > 5.120 px (`AndroidMediaStore.kt`), nên ảnh 16 MP bị giải mã nguyên; `orient()` xoay bằng `Bitmap.createBitmap(..., matrix)` tạo **bản sao thứ hai** trong khi bản gốc còn sống (đỉnh tính lý thuyết ~122 MB), sau đó mới thu nhỏ về 2.560 px.
- `inSampleSize = n` (lũy thừa của 2) giảm số pixel đi $n^2$ lần nhưng bước nhảy thô (với 4.608 px, $n = 2$ ra 2.304 px, nhỏ hơn 2.560 px mong muốn). Chế độ MỚI (đã gộp, bật theo `PerfFlags.captureOptimized`) dùng `ImageDecoder.setTargetSize` trên API 28+ (giữ dự phòng `BitmapFactory` + `DecodeSizing` cho API 26–27) để giải mã thẳng gần 2.560 px rồi mới xoay EXIF.
- **Số máy thật RMX3370** (bản `benchmark`, cùng APK, 01/12/2026): chuẩn hóa giảm từ **364 → 250 ms (≈ −31%)**, đỉnh native heap giảm từ **+96 → +76 MB (≈ −21%)**; kết hợp mở khóa nút ở `onCaptureStarted`, `chụp→sẵn sàng` giảm từ **1.300 → 455 ms (≈ −65%)**.

**34. LRU cache của Coil hoạt động thế nào? Bộ nhớ đệm RAM 25% và đĩa 512 MB nghĩa là gì?** *(thầy đã hỏi Nhóm 8)*
- LRU (*Least Recently Used*): khi cache đầy, bỏ mục **ít được dùng gần đây nhất**. Cài đặt điển hình: bảng băm để tra O(1) kết hợp danh sách liên kết theo thứ tự truy cập; mỗi lần đọc thì đưa mục lên đầu, khi vượt giới hạn thì xóa từ cuối (Java: `LinkedHashMap` ở chế độ access-order).
- Cấu hình ở `MainApplication.kt:48-56`: `maxSizePercent(context, 0.25)` nghĩa là bộ nhớ đệm RAM (Bitmap đã giải mã) tối đa **25% bộ nhớ hệ thống cấp cho app**, không phải 25% RAM máy. `maxSizeBytes(512 MB)` là trần dung lượng thư mục `cacheDir/image_cache`; vượt thì xóa mục cũ nhất.
- Mục RAM tính theo số byte của Bitmap, nên ảnh to chiếm nhiều chỗ và đẩy ảnh khác ra. Vì Coil giải mã theo kích thước khung hiển thị, mỗi ô lịch chỉ tốn vài trăm KB. Theo thiết kế của Coil, đĩa cache chủ yếu dành cho ảnh tải qua mạng; ảnh BillLocket nằm sẵn trên máy (chưa kiểm tra riêng tác dụng của đĩa cache trong BillLocket). [MÁY THẬT: `dumpsys meminfo` khi lướt 12 tháng, nếu đo]

**35. Demo một app có công tắc CŨ/MỚI thì có công bằng không?**
- **Một APK** `benchmark`, một điện thoại, một bộ dữ liệu: chỉ đổi cờ `PerfFlags` trong màn "BillLocket Perf", nên mỗi lần gạt chỉ khác đúng nhánh mã đó. Cờ tắt thì chạy nhánh cũ vẫn giữ trong repo; bản release luôn chạy nhánh mới.
- Điều cần nói thật: "CŨ" **không phải** app trước đề tài. Vẫn có R8, cùng lược đồ và index. R8 và Baseline Profile là thuộc tính lúc build nên chỉ chiếu số (Bảng 4.7). Một số sửa lỗi và việc gỡ `WorkManagerInitializer` tác động cả hai chế độ.
- Số chính thức lấy từ script lặp nhiều lượt; demo để thấy hành vi.

**36. Ngưỡng nào thì gọi là chậm?**
Dùng chuẩn ngoài, không tự đặt:
- Android vitals: khởi động lạnh chậm khi ≥ 5 s (ấm ≥ 2 s, nóng ≥ 1,5 s); ngân sách khung hình 16,7 ms ở 60 Hz (8,3 ms ở 120 Hz, RMX3370 chạy 120 Hz); khung hình đơ khi > 700 ms; ANR khi luồng chính không phản hồi đầu vào trong 5 s.
- Nielsen: 0,1 s là cảm giác tức thì, 1 s còn liền mạch, 10 s mất tập trung.
- Quy ra BillLocket: lưu giao dịch ≤ 100 ms; tìm kiếm ≤ 1 s sau khi ngừng gõ; chụp xong sẵn sàng chụp tiếp ≤ 1 s. Cashew bị chê ở mức ~1 s khi lưu.

**37. Nhóm 2 làm đồ họa, nhóm mình có xét overdraw, recomposition không?**
Có xét, theo bảng đối chiếu 6 kỹ thuật của Nhóm 2:
- Windowing / `getItemLayout`: `LazyColumn` có sẵn windowing, mọi danh sách có `key`; kiểm chứng bằng frame P90.
- Overdraw: kiểm bằng Debug GPU Overdraw trên Home, Lịch, Recap. [MÁY THẬT: ảnh chụp overdraw, nếu đã làm]
- Image pipeline: tương ứng là chuẩn hóa ảnh khi chụp (không có CDN, xử lý ngay trên máy).
- `React.memo` / Context splitting: tương ứng là strong skipping của Compose (đã đo, N4 là kết quả âm) và `distinctUntilChanged`.
- Cache và prefetch ảnh: Coil LRU (câu 34).
- Debounce tìm kiếm: đã có, kèm FTS và Paging.
- **Nghi vấn chưa đo:** màn Bản đồ đọc `cameraPositionState.position.zoom` ngay trong composition (`MapFeature.kt:408`), có thể làm dựng lại marker mỗi khung hình khi kéo. Cách sửa chuẩn là `derivedStateOf`. Đây mới là suy ra từ đọc mã, cần đếm bằng Layout Inspector trước khi khẳng định.

## G. Tối ưu trải nghiệm chụp hóa đơn (câu 38–44)

**38. Vì sao mở khóa nút chụp ở `onCaptureStarted` là an toàn? Chụp liền 5 tấm có đè tệp tạm hay vọt RAM không?**
- CameraX gọi `onCaptureStarted` sau khi cảm biến đã chốt phơi sáng và xếp lệnh ghi tệp vào đường ống nội bộ, nên người dùng có thể di chuyển máy sang tờ hóa đơn tiếp theo mà không hỏng khung trước.
- Không đè tệp: mỗi lần chụp tạo `MediaOperationId` và `MediaImageId` (UUID) riêng cho tệp tạm (`CaptureViewModel.kt`).
- Không vọt RAM: `normalizeInBackground()` chạy nối tiếp qua `normalizeMutex.withLock`, tối đa 1 ảnh 16 MP giải mã tại một thời điểm nên đỉnh native heap giữ quanh **+76 MB** thay vì cộng dồn. Giới hạn 10 ảnh tính cả `images.size + pendingImageCount`.

**39. Nếu người dùng bấm "Tiếp tục" hoặc thoát màn chụp khi ảnh đang xử lý ở nền thì sao?**
- **Bấm "Tiếp tục":** `continueToEditor()` đợi `_state.first { it.pendingImageCount == 0 }` rồi mới lưu nháp và sang màn soạn giao dịch, nên không bao giờ thiếu ảnh hay sang màn sau với ảnh chưa chuẩn hóa.
- **Bấm Quay lại và chọn Hủy nháp:** `discardAndNavigateBack()` hủy mọi coroutine trong `pendingNormalizations` và xóa tệp tạm qua `mediaStore.discardStaged(staged)`.
- **Thoát đột ngột (tắt app giữa chừng):** coroutine chạy trong `viewModelScope` sẽ dừng, tệp tạm mồ côi được cơ chế dọn rác ảnh dọn sau; nếu cần bền bỉ vượt vòng đời màn hình, hướng tiếp theo là đẩy sang `WorkManager`.

**40. Vì sao vị trí theo phiên chỉ giữ 45 giây (đợt 1 là 5 phút)?**
- Giữ lâu thì người đã sang quán khác vẫn bị gắn tọa độ quán cũ (case 3). 45 s đủ cho một xấp hóa đơn chụp liền ở cùng quầy (`SESSION_FIX_MAX_AGE_MILLIS`).
- Gắn tạm một fix cũ hơn 5 s thì app kiểm chứng ở nền và sửa nếu cần (câu 52).
- Cache của `AndroidDeviceLocationPort` vẫn giới hạn tuổi ≤ 10 phút và sai số ≤ 100 m (≤ 3.000 m khi chỉ có quyền gần đúng), nhưng giờ chọn theo **độ mới** trước.

**41. Trong phần chụp hóa đơn, khác nhau thế nào giữa "sửa lỗi" và "tối ưu"?**
- **Sửa lỗi** (lỗi chức năng, không tính là tối ưu; báo cáo `BAO-CAO-V2` không trình bày phần này, chỉ trả lời khi thầy hỏi) là khắc phục hành vi sai: chạm ra ngoài hộp thoại hỏi vị trí (hoặc chọn "Không, vẫn chụp" một lần) lưu lựa chọn `DISABLED` vĩnh viễn và màn chụp không có chỗ bật lại → mọi ảnh hiện *"Chưa có vị trí"*. Nhóm tách `DismissLocationConsent` và thêm chip **"Vị trí bật/tắt"**; sau khi sửa, ở điều kiện thường (trong nhà, Wi-Fi), cả CŨ (10/10) và MỚI (15/15) đều gắn vị trí **100%**.
- **Tối ưu** là cải thiện tốc độ, bộ nhớ và khả năng chịu trễ khi chức năng đã đúng: mở nút ở `onCaptureStarted` (1.300 → 455 ms, ≈ −65%), giải mã gần kích thước đích + xoay sau (364 → 250 ms, +96 → +76 MB), và thử lại/gắn bù khi vị trí đến muộn (0/2 → 2/2).

**42. Con số 455 ms còn lại ở chế độ MỚI gồm những gì? Làm sao giảm thêm?**
- 455 ms (min–max 434–492 ms, n = 15) là thời gian từ lúc bắt đầu chụp đến khi CameraX gọi `onCaptureStarted`: chủ yếu là CameraX và HAL camera thực hiện **lấy nét tự động (AF), đo sáng (AE) và chốt phơi sáng**. Vì kịch bản đo đặt máy úp xuống bàn (ảnh tối), AF/AE còn lâu hơn ngoài sáng.
- Cách giảm tiếp là `CAPTURE_MODE_ZERO_SHUTTER_LAG` (lấy khung từ bộ đệm vòng, cần phần cứng hỗ trợ, không dùng khi bật flash). Đợt 2 nhóm **không bật** (câu 45) và chưa đo nên không khẳng định mức giảm.

**43. Vì sao bấm 5 lần cách nhau 300 ms thì chế độ MỚI chỉ lưu 3/5 tấm chứ không phải 5/5 tấm?**
- Vì mỗi lần chụp vẫn cần trung vị **455 ms** để tới `onCaptureStarted` và mở khóa nút chụp. Khi `adb` gửi 5 lần chạm cách nhau đều 300 ms, những lần chạm rơi vào lúc nút vẫn đang khóa trong cửa sổ ~455 ms bị bỏ qua nên lưu đều **3/5 tấm** ở cả 5/5 lượt.
- So với chế độ CŨ khóa nút trung vị **1.300 ms** (chỉ lưu **2/5 tấm** ở cả 5/5 lượt), chế độ MỚI ghi nhận thêm 1 tấm mỗi lượt trong cùng nhịp bấm nhanh.

**44. Phép đo trải nghiệm chụp hóa đơn có những hạn chế gì?**
- Thao tác bấm thực hiện qua `adb` (nhịp cố định 300 ms), máy đặt úp xuống bàn nên **ảnh tối** (có thể kéo dài AF/AE), mới đo trên **một máy** (RMX3370) với **cỡ mẫu nhỏ** (`n = 10` CŨ, `n = 15` MỚI; kịch bản vị trí đến muộn `n = 2`).
- **Không đo được frame/jank** trong lúc chụp vì Macrobenchmark không chạy được trên ROM ColorOS (`OplusHansManager` đóng băng tiến trình instrumentation).

## H. Đợt tối ưu 2: sáu case chụp, bấm Lưu, khởi động (câu 45–64)

**45. Vì sao không bật Zero Shutter Lag?**
- Đổi capture mode làm CameraX **bind lại** camera, đi ngược case 6 (bind một lần).
- API ZSL trên bản CameraX đang dùng còn thử nghiệm, phụ thuộc phần cứng và không dùng với flash. Nhóm chưa đo, ghi ở hướng phát triển.

**46. `ResolutionSelector` chọn kích thước nào? Ảnh có kém đi không?**
- Khung chụp là hình vuông 1:1, nên chọn kích thước **ít điểm ảnh nhất có cạnh ngắn ≥ 2560 px**; camera không đạt thì lấy kích thước lớn nhất. Ảnh lưu vẫn **2560 × 2560** ở cả hai chế độ.
- Tắt use case `IMAGE_ANALYSIS` không dùng; `ImageDecoder.setTargetSize` cho mọi định dạng (API 28+).
- Số đo: ảnh vuông tạm 3456 → 2592 px, tệp 2.345 → 1.316 KB (tùy cảnh chụp); xử lý một ảnh 455 → 248 ms, đỉnh native heap +96 → +56 MB.

**47. Vì sao camera bị bind hai lần? Sửa thế nào?**
- `DisposableEffect` chạy lại (dispose rồi tạo mới) khi **key** đổi. Key cũ là `state.permission`; khung hình thứ hai đổi `UNKNOWN → GRANTED` nên `unbind()` rồi bind lại, dù quyền thật không đổi.
- Key mới là Boolean `hasCameraPermission`, giá trị đúng ngay từ khung đầu nên bind **2 → 1** lần. Thời gian tới `PreviewView.StreamState.STREAMING` chỉ 695 → 668 ms (−4%, khoảng dao động chồng nhau): lợi ích là bớt một phiên camera thừa, không phải mở nhanh hơn.

**48. `chụp 10 ảnh: tổng` khác `xử lý xong` thế nào, sao cần cả hai?**
- `tổng`: lúc người dùng bấm xong tấm thứ 10. `xử lý xong`: lúc không còn ảnh chờ chuẩn hóa.
- Chỉ có `tổng` thì MỚI được lợi không công bằng vì còn ảnh xử lý ở nền; `xử lý xong` cùng mốc cho hai chế độ (review chéo chỉ ra).
- Số: tổng 15.572 → 6.094 ms (−61%); xử lý xong 15.572 → 6.692 ms (−57%); lần bấm bị bỏ qua 40 → 10. MỚI còn bỏ qua vì nút khóa ~477 ms, dài hơn nhịp bấm 300 ms.

**49. "CŨ" của "Vị trí khi chụp" là bản nào?**
- Là hành vi **trước cả đợt tối ưu chụp ảnh lần 1**: không fix theo phiên, không gắn bù, nhớ lỗi 30 s, chờ mọi nguồn 12 s.
- Không phải bản đợt 1, nên không lấy cột MỚI của Bảng 4.8 làm CŨ mới. Khi đo vị trí, cờ chụp ảnh ghim ở MỚI và ngược lại.

**50. `raceForFix` làm gì? Vì sao 50 m và 1,5 s?**
- Nghe fused, GPS, network cùng lúc. Fix đầu tiên sai số ≤ 50 m: trả ngay. Kém hơn: mở cửa sổ 1,5 s chờ fix tốt hơn. Hết 10 s trả fix tốt nhất đang có.
- Trả xong thì hủy các coroutine con; `invokeOnCancellation` gỡ listener nên GPS được tắt.
- 50 m đủ nhận ra cửa hàng; 1,5 s là đánh đổi giữa chờ và chính xác. Hai ngưỡng do nhóm chọn, chưa khảo sát tối ưu.
- Cũ dùng `awaitAll`: nguồn chậm nhất quyết định thời gian. Số: lấy fix 12.015 → 2.125 ms, ảnh có vị trí sau 11.546 → 650 ms.
- Điều kiện đo: GPS im lặng, mạng ±150 m, cache không có fix tốt (≤ 100 m, dưới 10 phút). Có fix tốt thì cả hai lấy trong khoảng 3 ms. 2,1 s của MỚI gồm 0,5 s chờ script, khoảng 1 s khởi động tiến trình đẩy fix và 1,5 s chờ fix tốt hơn.

**51. "Fix mới hơn" được chọn thế nào?**
- Theo heuristic `isBetterLocation` của Android: mới hơn quá 15 s thì thắng; cũ hơn quá 15 s thì thua; trong khoảng đó xét sai số rồi nguồn. Tuổi tính theo lúc **máy đo**, không theo lúc app nhận.
- Bản cũ lấy fix chính xác nhất trong 10 phút nên fix GPS rất chuẩn ở quán A thắng fix mới ở quán B.

**52. Người đứng yên có bị kéo sang vị trí mạng kém không?**
- Chỉ sửa khi **cả hai** đúng: lệch > max(100 m, sai số cũ + sai số mới) **và** sai số mới ≤ max(2 × sai số cũ, 100 m).
- Ví dụ ảnh gắn GPS ±10 m, fix mạng mới ±400 m cách 300 m: không đạt điều kiện hai nên giữ nguyên. Đây là lỗi review chéo tìm ra và đã sửa.
- Yêu cầu kiểm chứng bắt đầu từ lúc bấm chụp (cache tối đa 3 s); các ảnh chụp trước khi nó bắt đầu dùng chung, ảnh chụp sau thì lấy lại. Chính lần đo trên máy thật cho thấy ảnh sau khi đổi chỗ còn nhận kết quả cũ, đã sửa trước khi đo lại (đổi chỗ 0/2 → 2/2).

**53. Dùng mock location để đo có hợp lệ không?**
- Hợp lệ cho câu hỏi **"app xử lý nguồn vị trí thế nào"**: test provider đi qua đúng `LocationManager`, và cho kịch bản lặp lại y hệt ở CŨ và MỚI (GPS im lặng, đổi chỗ đúng thời điểm).
- **Không** chứng minh được thời gian bắt sóng hay độ chính xác thật trong nhà. Nhóm ghi rõ ở hạn chế; script trả máy về trạng thái cũ sau khi đo.

**54. Sao cấp "vị trí gần đúng" mà bản cũ không gắn được ảnh nào?**
- Gọi `GPS_PROVIDER` khi thiếu `ACCESS_FINE_LOCATION` ném `SecurityException`, hủy luôn fused và network; ngưỡng 500 m cũng loại fix gần đúng (sai số cỡ 2 km).
- Mới: bỏ GPS khi thiếu FINE, nhận ≤ 3.000 m, **lưu sai số** (`accuracy_meters`) và ghi nhãn "Vị trí ước tính" khi > 500 m để không giả vờ chính xác. Số: ảnh có vị trí 0/3 → 3/3.

**55. Bật lại định vị thì app biết bằng cách nào? Có hao pin không?**
- `BroadcastReceiver` nghe `PROVIDERS_CHANGED_ACTION` / `MODE_CHANGED_ACTION`, đăng ký trong `callbackFlow`, gỡ ở `awaitClose`; chỉ sống khi còn ảnh chờ và trong `viewModelScope`.
- Thử nhanh 8 lần cách 3 s; sau đó 30 s/lần, tối đa 10 phút khi còn ở màn chụp. Giới hạn này chặn hao pin; nhóm **chưa đo năng lượng**.
- Số (bật sau 8 s): ảnh có vị trí 0/2 → 2/2, gắn bù khoảng 1,9 s sau khi bật lại.

**56. Vì sao phải đặt widget mới thấy bấm Lưu nhanh hơn?**
- Việc bị chặn là `updateAll` của 4 widget Glance. Không đặt widget nào thì gần như không có gì để vẽ lại nên CŨ cũng nhanh. Đây là điều kiện của kịch bản, phải nói ra.
- S10 trước đây đo ở Repository nên không thấy phần này. Số (2 widget): bấm Lưu→chi tiết 265 → 32 ms (−88%); làm mới widget 123 ms trong đường Lưu → 48 ms ở nền. Đặt thêm widget thì CŨ còn chậm hơn.

**57. Chạy nền thì widget có mất lần cập nhật cuối không?**
- Debounce 300 ms: yêu cầu mới trong lúc chờ thì hủy job cũ, lập job mới. Yêu cầu đến khi đang vẽ thì đánh dấu `dirty`, vẽ xong chạy lại.
- Chạy trên scope cấp ứng dụng nên rời màn vẫn chạy (`viewModelScope` sẽ bị hủy). `SupervisorJob` + `CoroutineExceptionHandler` để một lỗi không kéo đổ việc khác và vẫn được ghi log.
- Giới hạn: tiến trình bị giết đúng lúc chờ thì lần đó mất, widget cập nhật ở lần ghi sau hoặc chu kỳ của widget.

**58. `promote()` bỏ băm SHA-256 lần hai, chỉ so kích thước, có an toàn không?**
- Tệp nằm trong thư mục riêng của app, được ghi rồi đổi tên; so kích thước bắt được tệp bị cắt cụt.
- **Không** bắt được tệp hỏng mà giữ nguyên kích thước. Đây là đánh đổi có ý thức (rủi ro thấp), ghi ở hạn chế; muốn chặt hơn thì băm lại cho bản nháp khôi phục sau khi tiến trình chết.

**59. `PRAGMA application_id` có an toàn không?**
- Là số 32 bit trong header tệp SQLite, dành cho ứng dụng tự dùng; Room quản phiên bản bằng `user_version` nên không đụng nhau.
- Không tin mỗi con dấu: còn kiểm tra đủ trigger, tài khoản mặc định, 45 danh mục. Thiếu thì chạy lại trong **một transaction**, đóng dấu cùng transaction nên không có trạng thái nửa vời.
- Con dấu gồm phiên bản khởi tạo và phiên bản DB, nên migration làm chạy lại; nhập backup thì xóa dấu trong cùng transaction. Đổi dữ liệu mặc định phải nhớ tăng phiên bản khởi tạo.

**60. Vì sao lần trước khởi tạo trì hoãn không giảm TTFD, lần này khác gì? Có chắc nhanh hơn không?**
- Lần trước chỉ hoãn sao lưu; khi không có lần nhập dở thì việc đó gần như rỗng (A2a → A2: 448 → 452 ms).
- Lần này nhắm hai việc chạy ở mọi lần mở: 60 lệnh SQL trong `onOpen` và WorkManager trên luồng chính.
- Nói thẳng: `db.onOpen` 24 → 1 ms (60 → 0 lệnh); **TTID không đổi** (206 → 205 ms) vì phần bỏ đi chạy sau khung hình đầu hoặc lúc mở DB; TTFD 363 → 342 ms (−6%) nhưng các lượt hai chế độ chồng nhau nên không coi là cải thiện lớn. Không so với Bảng 4.7 vì khác lần đo và bản build.

**61. WorkManager khởi tạo theo yêu cầu nghĩa là gì? Số CŨ có công bằng không?**
- Gỡ `WorkManagerInitializer`, `MainApplication` cài `Configuration.Provider`; WorkManager dựng ở lần `getInstance()` đầu tiên. MỚI gọi trên `Dispatchers.IO` sau khung hình đầu (`onActivityResumed` + `Choreographer.postFrameCallback`, dự phòng 2 s).
- Việc gỡ initializer áp dụng **cả hai** chế độ. Ở CŨ, khởi tạo diễn ra trên main trong `onCreate`, nên số CŨ gồm khởi tạo + enqueue; tổng chặn main tương đương bản trước.
- Số: CŨ 3 ms trên luồng chính, MỚI 9 ms ở nền. Lợi ích là **rời luồng chính**, không phải chạy nhanh hơn; 3 ms vốn đã nhỏ.

**62. Tiến trình bị giết trước khung hình đầu thì tác vụ đồng bộ có mất không?**
- Lên lịch chạy lại ở mỗi lần mở app, nên lần sau đăng ký tiếp; tác vụ đã đăng ký được WorkManager lưu bền. Đường dự phòng 2 s xử lý trường hợp không có Activity.

**63. Những sửa nào không có công tắc, sao không tính vào số cải thiện?**
- Khóa đổi camera/flash khi còn ảnh đang chụp (trước mất ảnh); `OutOfMemoryError` trả lỗi "Ảnh không hợp lệ hoặc quá lớn" thay vì crash; không rò số đo khi chuẩn hóa lỗi.
- Đó là sửa hành vi sai, áp dụng cho cả hai chế độ, không có trước/sau để so tốc độ.

**64. Phép đo đợt 2 hạn chế gì?**
- Một máy (RMX3370), `adb` bấm thay người, ít lượt; case 2–4 dùng vị trí giả, case 2 đã loại một lượt dính cache; Lưu đo với 2 widget; không đo năng lượng và khung hình.
- Một APK nên "CŨ" vẫn có R8; vài thay đổi tác động cả hai chế độ (câu 35, 61, 63).

