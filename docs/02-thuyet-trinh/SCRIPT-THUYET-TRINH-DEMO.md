# Script thuyết trình phần demo: CŨ và MỚI ở 50.000 giao dịch

Đây là lời nói và thao tác cho từng cảnh khi demo trước thầy. Phần chuẩn bị máy và phương án dự phòng xem ở [KICH-BAN-DEMO.md](KICH-BAN-DEMO.md). Kiến thức nền của từng kỹ thuật xem ở [HOC-TOI-UU-QUA-BILLLOCKET.md](HOC-TOI-UU-QUA-BILLLOCKET.md).

**Nguyên tắc của script này:** lúc demo chỉ chiếu **màn hình điện thoại**. Vì vậy chỉ nói những gì thầy **nhìn thấy được trên điện thoại**: màn hình phản hồi nhanh hay chậm, danh sách có ra hay không, và con số trên toast. Không đọc số trong báo cáo, không nhắc tên bảng hay hình, không chiếu file trên máy tính. Nếu thầy hỏi số đo chi tiết thì trả lời theo [HOI-DAP-VAN-DAP.md](HOI-DAP-VAN-DAP.md).

Cách đọc file:

- **Thao tác**: tay làm gì trên điện thoại.
- **Nói**: lời nói gần như nguyên văn, viết theo kiểu văn nói. Học ý, không cần thuộc từng chữ.
- **Thầy sẽ thấy**: điều hiện trên màn hình điện thoại.

## 0. Chuẩn bị trước (không chiếu)

1. **Nạp 50k vào máy demo (Xiaomi 11T).** Nạp lại sẽ xóa dữ liệu thử cũ:

   ```powershell
   adb shell am start -W -n com.billlocket.app/.perf.PerfSeedActivity --ei count 50000 --el seed 42 --ez confirmWipe true
   adb logcat -d -s PerfSeed:I        # chờ dòng PERF_SEED_DONE
   ```

   Hoặc mở "BillLocket Perf" và bấm **"Nạp 50k"**.

2. Trên màn hình chính phải có 2 widget: **"Giao dịch mới nhất"** và **"Tuần này"**.
3. Mở "BillLocket Perf", bật **"Hiện thời gian bằng toast"**.
4. **Chạy thử cả script một lần ở 50k, bấm giờ**, ghi số toast vào bảng ở mục 7 để biết trước sẽ thấy gì.
5. Trước khi lên: "BillLocket Perf" → **"Tất cả MỚI"**, để điện thoại ở màn hình chính.

> **Rủi ro cần biết:** ở chế độ CŨ, việc lọc và sắp xếp 50.000 dòng chạy ngay trên luồng chính, nên app có thể **đứng hình mấy giây**. Nếu hiện hộp thoại "Ứng dụng không phản hồi", bấm **"Chờ"** rồi nói: *"Đây là lỗi ANR thầy ạ, Android thấy app đứng lâu quá nên hỏi mình có muốn đóng không. Bản cũ ở dữ liệu lớn đụng đúng chỗ này."*

## 1. Thứ tự và thời lượng

Luồng demo đi theo đúng cách người dùng dùng app: mở app xem lịch, vào xem lại lịch sử, tìm một khoản cũ, ghi một khoản mới, rồi chụp hóa đơn. Mỗi phần làm **CŨ trước, MỚI sau** để thầy so ngay.

| # | Phần | Công tắc | Thời lượng | Bản rút gọn |
| --- | --- | --- | --- | --- |
| 0 | Mở đầu | — | 1:00 | ✔ (0:40) |
| 1 | Mở app, chạm một ngày trên lịch | Tất cả CŨ / Tất cả MỚI | 1:30 | ✔ |
| 2 | Vào Tìm kiếm: chờ tải, kéo danh sách quá 200 dòng, rồi tìm "tien dien" | Tất cả CŨ / Tất cả MỚI | 3:00 | ✔ |
| 3 | Ghi một khoản và bấm Lưu khi có widget | Tất cả CŨ / Tất cả MỚI | 2:00 | ✔ |
| 4 | Chụp liền 10 hóa đơn | Chụp ảnh | 1:30 | ✔ |
| 5 | Đổi chỗ khi chụp (tùy chọn) | Vị trí khi chụp | 1:00 | |
| — | Kết | — | 0:30 | ✔ |
| | **Tổng** | | **~10:30** | **~8:00** |

Cách gạt công tắc ở mọi phần: mở app **"BillLocket Perf"** → bấm **"Tất cả CŨ"** hoặc **"Tất cả MỚI"** → bấm **"Mở BillLocket"**.

## 2. Mở đầu (1:00)

**Thao tác:** điện thoại ở màn hình chính, chưa mở app.

**Nói:**

> "Dạ thưa thầy, trước khi demo em xin nói nhanh một chút về bối cảnh ạ.
>
> BillLocket là app ghi chi tiêu kiểu offline-first, tức là toàn bộ giao dịch với ảnh hóa đơn đều nằm ngay trong điện thoại, không cần mạng. Cái hay là không có mạng vẫn ghi được, dữ liệu tiền nong cũng không ra khỏi máy. Nhưng đổi lại thì không có server làm hộ. Lọc, sắp xếp, tìm kiếm, cái gì cũng do chính điện thoại tự làm hết.
>
> Mà người dùng thì càng dùng lâu dữ liệu càng nhiều. Lúc mới cài, có vài trăm giao dịch, thì bản cũ với bản mới chạy gần như nhau, thầy không thấy khác gì đâu ạ. Cái chậm nó chỉ lộ ra khi người ta dùng lâu năm.
>
> Nên hôm nay em demo luôn trên máy có **50 nghìn giao dịch**. Con số này là cỡ một người ghi chép kỹ, mỗi ngày chín, mười khoản, trong khoảng mười lăm năm. Nhóm em lấy mức này làm mức trên để thấy rõ khác biệt."

**Nói về công tắc (quan trọng để thầy tin):**

> "Trong app em có một cái công tắc CŨ với MỚI. Chế độ CŨ là **đúng code gốc** của app từ bản đầu, nhóm em giữ lại chứ không viết thêm gì cho nó chậm đi cả. Hai chế độ chạy trên cùng một bản cài, cùng dữ liệu, cùng cái máy này. Mỗi lần thao tác thì app hiện một cái toast nhỏ ở dưới báo mất bao nhiêu mili giây, thầy nhìn vào đó là thấy ạ."

## 3. Phần 1: mở app, chạm một ngày trên lịch (1:30)

### CŨ

**Thao tác:**

1. "BillLocket Perf" → **"Tất cả CŨ"** → **"Mở BillLocket"**.
2. Ở màn Home, chạm vào **một ngày bất kỳ** trên lịch tháng (ví dụ hôm qua).
3. Chờ danh sách giao dịch của ngày đó hiện ra, chỉ vào toast `page (CŨ)`.

**Nói trong lúc chờ:**

> "Đây là màn đầu tiên khi mở app, lịch của tháng này. Em bấm thử vào ngày hôm qua nhé thầy. Ngày này thì chỉ có mấy giao dịch thôi… mà thầy thấy đấy, phải đợi một lúc mới hiện ra."

**Thầy sẽ thấy:** danh sách của ngày đó chưa đổi trong mấy giây, app có thể đứng hình. Toast `page (CŨ)` hiện số giây.

**Giải thích:**

> "Lý do là code cũ làm hơi ngược ạ. Muốn lấy mấy giao dịch của một ngày, nó lại đọc **cả 50 nghìn giao dịch** lên bộ nhớ, rồi mới tự lọc từng dòng xem dòng nào đúng ngày, sắp xếp lại, xong mới cắt ra mấy dòng cần hiện. Lấy chín dòng mà phải đọc năm mươi nghìn dòng.
>
> Mà việc lọc với sắp xếp này lại chạy ngay trên luồng giao diện, nên trong lúc đó app vừa chậm vừa đơ, chạm vào không ăn."

### MỚI

**Thao tác:**

1. "BillLocket Perf" → **"Tất cả MỚI"** → **"Mở BillLocket"**.
2. Chạm vào một ngày khác. Chỉ vào toast `page (SQL+FTS)`.

**Thầy sẽ thấy:** danh sách hiện gần như ngay lập tức, toast chỉ vài chục mili giây.

**Nói:**

> "Còn đây là bản mới, em bấm cái là ra luôn.
>
> Bản mới thì không tự lọc trong Kotlin nữa mà **giao hẳn việc đó cho SQLite**. Trong câu truy vấn mình nói luôn là lấy ngày nào, xếp theo thứ tự nào, lấy tối đa bao nhiêu dòng. SQLite chỉ trả về đúng mấy dòng cần hiện thôi.
>
> Nó nhanh được là nhờ **chỉ mục**. Thầy cứ hình dung bảng giao dịch như một cuốn sổ năm mươi nghìn trang. Code cũ muốn tìm ngày hôm qua thì lật từng trang một. Còn chỉ mục giống như cái mục lục xếp theo ngày ở đầu sổ, tra một cái là biết ngay ngày đó nằm trang nào. Bên dưới SQLite lưu chỉ mục dạng cây B-Tree, nên dù dữ liệu có nhiều lên thì cũng chỉ thêm vài bước tra thôi ạ.
>
> Nhóm em tạo chỉ mục đúng theo thứ tự thời gian mà màn hình cần, nên SQLite cứ đi dọc theo chỉ mục, đủ số dòng là dừng, không phải sắp xếp gì thêm. Vì thế dữ liệu có tăng lên bao nhiêu năm thì bản mới vẫn gần như không chậm đi."

## 4. Phần 2: vào Tìm kiếm (3:00)

Phần này đi đúng thứ tự người dùng gặp: vào màn Tìm kiếm thì app **tự tải danh sách lịch sử** trước, mình chờ nó tải xong và kéo xem danh sách, rồi mới gõ tìm.

### CŨ

**Thao tác:**

1. "BillLocket Perf" → **"Tất cả CŨ"** → **"Mở BillLocket"** → vào màn **Tìm kiếm**. Nếu màn này đang mở sẵn thì thoát ra rồi vào lại.
2. **Chưa gõ gì cả.** Chờ thanh tải chạy xong, danh sách hiện ra. Chỉ vào toast `page (CŨ)`.
3. Vuốt nhanh xuống cuối danh sách. Danh sách **dừng hẳn ở dòng thứ 200**, không tải thêm.
4. Kéo lên đầu, gõ `tien dien` (không dấu). Chờ, chỉ vào toast `search (CŨ)`.

**Nói lúc vừa vào màn (đang chờ tải):**

> "Giờ em vào màn tìm kiếm. Em chưa gõ gì đâu thầy, vào cái là app tự tải danh sách giao dịch gần nhất cho người dùng xem lại. Thầy thấy thanh tải nó chạy khá lâu, vì vẫn cái kiểu cũ, đọc cả 50 nghìn dòng lên rồi mới cắt ra."

**Nói lúc vuốt xuống cuối:**

> "Giờ em kéo xuống xem lại các khoản cũ hơn… kéo… và hết. Thầy thấy nó dừng ở đây, đúng **200 dòng**. Bản cũ chỉ tải một lần, tối đa 200 dòng là thôi. Mà để có 200 dòng này, nó vẫn phải đọc hết cả bảng. Tức là vừa chậm, vừa không xem được gì cũ hơn. Người dùng muốn xem lại tháng trước, năm trước là chịu."

**Nói lúc gõ tìm:**

> "Thế thì người dùng phải tìm thôi. Ví dụ muốn xem lại tiền điện mấy năm trước. Mà mình gõ điện thoại thì hay gõ **không dấu** đúng không thầy, nên em gõ 'tien dien'…"

**Thầy sẽ thấy:** thanh tải chạy mấy giây rồi **không ra kết quả nào**, dù trong dữ liệu có rất nhiều khoản ghi chú "Tiền điện".

**Giải thích:**

> "Đấy, đợi mãi xong lại không ra gì. Bản cũ ở đây bị hai lỗi cùng lúc ạ.
>
> Một là **chậm**: nó vẫn đọc hết 50 nghìn dòng rồi so từng ghi chú một với chữ mình gõ.
>
> Hai là **sai**: nó so từng ký tự, mà chữ 'ề' với chữ 'e' là hai ký tự khác nhau, nên 'tien dien' không bao giờ khớp được với 'Tiền điện'."

### MỚI

**Thao tác:**

1. "BillLocket Perf" → **"Tất cả MỚI"** → **"Mở BillLocket"** → vào lại màn **Tìm kiếm** (phải vào lại thì công tắc mới có tác dụng).
2. Chưa gõ gì. Danh sách hiện gần như ngay. Chỉ vào toast `page`.
3. Vuốt nhanh xuống. Tới cuối mỗi trang có **vòng quay nhỏ**, rồi tải thêm, **vượt qua dòng 200** vẫn kéo tiếp được. Mỗi trang hiện một toast `page`.
4. Kéo lên đầu, gõ y hệt `tien dien`. Chỉ vào toast `search (SQL+FTS)`.

**Nói lúc vào màn và kéo xuống:**

> "Bản mới vào cái là có danh sách luôn. Giờ em kéo xuống… thầy để ý dưới cuối có cái vòng quay nhỏ, nó đang tải thêm trang tiếp. Qua 200 rồi, vẫn kéo tiếp được, muốn xem lùi về bao nhiêu năm cũng được.
>
> Cái này là **phân trang**. Thay vì tải một cục, mỗi lần app chỉ lấy khoảng 50 dòng, kéo tới đâu tải tới đó, nhóm em dùng thư viện Paging 3 của Android.
>
> Có một điểm là nhóm không phân trang kiểu 'bỏ qua mấy nghìn dòng đầu rồi lấy 50 dòng', vì kiểu đó giống như đọc sách mà lần nào cũng phải đếm lại từ trang một, càng về sau càng chậm. Nhóm em dùng kiểu **keyset**, giống cái **kẹp đánh dấu trang**: nhớ dòng cuối của trang trước, rồi nhảy thẳng tới đó trên chỉ mục. Nên trang đầu hay trang thứ bốn mươi cũng nhanh như nhau. Thầy nhìn toast mỗi trang thì thấy nó không tăng lên."

**Nói lúc gõ tìm:**

> "Giờ em gõ y hệt lúc nãy, 'tien dien', không dấu…"

**Thầy sẽ thấy:** ra ngay danh sách các khoản "Tiền điện" **có dấu**, toast chỉ vài chục mili giây.

**Giải thích:**

> "Ra luôn, mà ra đúng các khoản 'Tiền điện' có dấu.
>
> Chỗ này nhóm em dùng **FTS4**, là bộ tìm kiếm toàn văn có sẵn trong SQLite của Android, không phải cài thêm thư viện gì. Nó giống phần **tra cứu thuật ngữ ở cuối sách giáo trình** ấy thầy: mỗi từ đi kèm danh sách những trang có từ đó. Muốn tìm 'điện' thì tra đúng mục 'điện' là xong, không phải đọc cả cuốn sách.
>
> Còn chuyện không dấu thì FTS4 tự nó không bỏ dấu tiếng Việt, nên nhóm em tự chuẩn hóa. Đổi 'đ' thành 'd', rồi tách mỗi chữ có dấu thành chữ gốc với dấu, bỏ phần dấu đi. Việc này làm **cả lúc lưu lẫn lúc tìm**: 'Tiền điện' được lưu thành 'tien dien', người dùng gõ có dấu hay không dấu thì cũng thành 'tien dien', thế là khớp. Còn ghi chú gốc có dấu vẫn giữ nguyên để hiển thị.
>
> Thêm nữa là gõ chưa hết từ, kiểu 'tien d', cũng ra kết quả rồi ạ."

(Nếu còn thời gian, xóa bớt rồi gõ `tien d` để thầy thấy.)

## 5. Phần 3: ghi một khoản và bấm Lưu (2:00)

**Kiểm tra trước:** 2 widget BillLocket đang nằm trên màn hình chính.

### CŨ

**Thao tác:**

1. "BillLocket Perf" → **"Tất cả CŨ"** → **"Mở BillLocket"**.
2. Home → **"Ghi lại"** → **"Bỏ qua ảnh"** → nhập `35000` → bấm **"Lưu giao dịch"**.
3. Chỉ vào hai toast `bấm Lưu→chi tiết (CŨ)` và `làm mới widget (CŨ)`.

**Nói:**

> "Đây là việc người dùng làm nhiều nhất trong ngày: ghi một khoản. Ví dụ một ly cà phê 35 nghìn. Em bấm Lưu…"

**Thầy sẽ thấy:** bấm Lưu xong màn hình đứng lại một lúc rồi mới sang màn chi tiết.

**Giải thích:**

> "Thầy thấy là bấm xong phải đợi. Mà ghi một dòng vào cơ sở dữ liệu thì nhanh lắm, cái chậm là những việc app làm **sau khi ghi**, có hai chỗ ạ.
>
> Chỗ thứ nhất: thêm có một dòng thôi mà **cả app tính lại**. Room theo dõi thay đổi theo cả bảng chứ không theo từng dòng, nên ghi một dòng là mọi màn hình, mọi widget đang theo dõi bảng giao dịch đều chạy lại truy vấn. Mà truy vấn kiểu cũ thì như mình vừa thấy, đọc cả bảng. Ví dụ widget ảnh mới nhất, đọc cả 50 nghìn dòng chỉ để lấy đúng một tấm ảnh.
>
> Chỗ thứ hai: bấm Lưu xong, app bắt người dùng **đợi làm mới xong từng cái widget** rồi mới chuyển màn. Trong khi lúc đấy người ta đang ở trong app, có nhìn thấy widget ngoài màn hình chính đâu."

### MỚI

**Thao tác:**

1. "BillLocket Perf" → **"Tất cả MỚI"** → **"Mở BillLocket"**.
2. Làm y hệt: "Ghi lại" → "Bỏ qua ảnh" → `35000` → "Lưu giao dịch".
3. Màn chi tiết mở ngay, toast `làm mới widget (MỚI)` tới sau một chút.
4. Bấm nút Home của điện thoại, chỉ vào widget đã có khoản 35.000 vừa ghi.

**Thầy sẽ thấy:** bấm Lưu là chuyển màn ngay, ra màn hình chính thì widget vẫn cập nhật đúng.

**Nói:**

> "Bản mới bấm cái là sang luôn. Mà thầy xem, em ra màn hình chính đây, widget vẫn cập nhật đủ, có khoản 35 nghìn vừa ghi.
>
> Nhóm em sửa cả hai chỗ ạ.
>
> Chỗ thứ nhất là **bớt tính lại**. Widget lấy ảnh mới nhất thì đi theo chỉ mục, lấy đúng một dòng là dừng. Lịch tháng thì cho SQLite cộng tổng luôn, chỉ trả về vài chục con số tổng chứ không trả cả trăm giao dịch. Rồi nhóm thêm một bước lọc: dữ liệu có đổi thì app vẫn kiểm tra, nhưng **chỉ vẽ lại khi kết quả thật sự khác lần trước**. Giống như chuông báo, trước đây ai đi vào tòa nhà là cả tòa nhà reo, giờ thì chỉ reo đúng phòng có việc.
>
> Chỗ thứ hai là **không bắt người dùng chờ widget**. Việc làm mới widget được giao cho một luồng chạy nền ở cấp cả ứng dụng, không gắn với màn hình. Giống như mình đưa thư cho người chạy việc rồi đi tiếp: thư vẫn tới, mà mình không phải đứng đợi. Kể cả người dùng thoát app ngay thì widget vẫn được cập nhật xong. Còn nếu lưu liền mấy khoản thì app gom lại, chỉ làm mới widget một lần thôi."

**Câu chốt phần dữ liệu:**

> "Thầy thấy là sửa phần đọc thì phần ghi cũng nhanh theo, vì app này ghi xong là các màn hình tự đọc lại."

## 6. Phần 4: chụp liền 10 hóa đơn (1:30)

**Nói khi chuyển phần:**

> "Mấy phần vừa rồi là chậm do dữ liệu nhiều lên theo năm. Phần tiếp theo thì khác, là trải nghiệm lúc chụp hóa đơn. Cái này thì **có ngay từ ngày đầu**, dữ liệu ít hay nhiều cũng thế, vì lúc chụp app không đụng tới bảng giao dịch."

**Thao tác chung:** "BillLocket Perf" → bấm **"Tất cả MỚI"** trước, sau đó chỉ gạt **đúng một công tắc "Chụp ảnh"**.

### CŨ

**Thao tác:**

1. Gạt **"Chụp ảnh: CŨ (chờ xử lý)"** → "Mở BillLocket" → Home → **"Ghi lại"**.
2. Đưa camera vào xấp hóa đơn, **bấm liên tục** cho tới khi đủ 10 ảnh.
3. Chỉ vào toast `chụp 10 ảnh: tổng (CŨ)`. Thoát, chọn **"Bỏ"**.

**Nói:**

> "Tình huống là đứng ở quầy thu ngân, hoặc cuối ngày ngồi chụp một lúc mười cái hóa đơn. Thầy để ý cái nút chụp nhé: mỗi lần bấm là nó quay một lúc, mà trong lúc nó quay em bấm thêm thì **không ăn**, bị nuốt mất.
>
> Lý do là bản cũ khóa nút từ lúc bấm cho tới khi xử lý ảnh xong hết: ghi file, giải mã ảnh, xoay ảnh, thu nhỏ, nén lại. Người dùng phải đợi hết mấy việc mà họ đâu cần nhìn thấy ngay."

### MỚI

**Thao tác:**

1. Gạt **"Chụp ảnh: MỚI (không chờ)"** → mở lại màn chụp → bấm liên tục y hệt.
2. Chỉ vào **ô ảnh có vòng quay nhỏ** ở cuối dải ảnh, dải tự cuộn tới ảnh mới nhất. Chỉ vào toast `chụp 10 ảnh: tổng (MỚI)`.

**Thầy sẽ thấy:** bấm được liên tục hơn, mỗi ảnh vừa chụp hiện ngay một ô nhỏ có vòng quay, xử lý xong thì ảnh hiện lên.

**Nói:**

> "Bản mới thì thầy thấy em bấm liên tục được, ảnh nào vừa chụp là có ngay một ô ở dưới, có vòng quay nhỏ báo đang xử lý.
>
> Nhóm em làm ba việc ạ.
>
> Một là **mở nút đúng lúc**. Camera có báo đúng cái thời điểm cảm biến đã chụp xong khung hình. Bản mới mở nút ngay lúc đó, còn xử lý ảnh thì đẩy ra chạy nền. Giống máy ảnh phim ấy thầy, bấm xong là lên phim chụp tiếp, còn rửa ảnh thì để sau. Kiểu này gọi là giao diện lạc quan: cho người dùng thấy là đã nhận rồi, chỉ có một dấu nhỏ trên từng ảnh chứ không khóa cả màn hình.
>
> Hai là **xử lý lần lượt từng ảnh**. Một ảnh to giải mã ra tốn mấy chục MB bộ nhớ, mười ảnh cùng xử lý một lúc là dễ hết RAM. Nên nhóm dùng một cái khóa, mỗi lúc chỉ xử lý một ảnh, các ảnh khác xếp hàng.
>
> Ba là **chụp vừa đủ cỡ**. App cắt ảnh thành hình vuông rồi lưu cỡ 2560, nên chụp to quá là thừa. Nhóm chọn cỡ chụp nhỏ nhất mà vẫn đủ 2560, lúc giải mã thì giải mã thẳng ra đúng cỡ đó luôn. Ảnh lưu lại vẫn y nguyên chất lượng như cũ ạ."

## 7. Phần 5: đổi chỗ khi chụp (tùy chọn, 1:00)

Chỉ làm nếu còn thời gian. Phần này cần máy tính cắm cáp chạy script **ở phía sau**, không chiếu màn hình máy tính, chỉ chiếu điện thoại.

```powershell
.\tools\perf-location-move.ps1 -Mode old -SettleSeconds 8 -OutRoot demo
.\tools\perf-location-move.ps1 -Mode new -SettleSeconds 8 -OutRoot demo
```

**Nói:**

> "Tình huống là chụp hóa đơn ở quán A gần Hồ Gươm, rồi sang quán B ở Mỹ Đình, cách gần 8 cây số, chụp tiếp. Trong lớp thì em không chạy 8 cây số được, nên em giả lập vị trí của Android để đổi chỗ.
>
> Bản cũ thì ảnh thứ hai vẫn bị gắn vị trí quán A. Vì nó chọn vị trí **chính xác nhất** trong bộ nhớ đệm mà không xem vị trí đó đã cũ bao lâu, nên cái vị trí GPS rất chuẩn ở quán A lại thắng.
>
> Bản mới thì xét **độ mới trước**. Ảnh nào lỡ gắn một vị trí cũ thì app kiểm tra lại bằng vị trí lấy đúng lúc bấm chụp, lệch nhiều là tự sửa. Thầy thấy ở đây hiện chữ **'Đã cập nhật vị trí'** ạ."

**Thầy sẽ thấy:** ở MỚI, trên màn chụp hiện nhãn **"Đã cập nhật vị trí"** và toast `vị trí: đã sửa`. Ở CŨ không có nhãn này.

## 8. Kết (0:30)

**Thao tác:** "BillLocket Perf" → **"Tất cả MỚI"**, để máy ở màn hình chính.

**Nói:**

> "Dạ tóm lại thì vì app là offline-first nên mọi việc đều do điện thoại người dùng làm, và dùng càng lâu thì càng nặng. Phần dữ liệu, nhóm em đẩy việc xuống cho SQLite làm: chỉ mục, giới hạn số dòng, phân trang keyset, FTS4 có xử lý không dấu, và chỉ vẽ lại khi dữ liệu thật sự đổi. Nên bản mới dù dữ liệu nhiều năm vẫn nhanh như lúc mới cài. Phần thao tác, nhóm không bắt người dùng đợi những việc họ không cần thấy ngay, như widget hay xử lý ảnh.
>
> Tất cả các tối ưu đều có công tắc CŨ với MỚI như thầy vừa xem, chạy trên cùng một máy, cùng dữ liệu. Em xin hết phần demo ạ."

## 9. Lỗi dễ gặp khi đang demo

| Tình huống | Xử lý |
| --- | --- |
| Vừa mở app ở CŨ đã có toast `page (CŨ)` bật lên | Do màn Home tự chạy truy vấn cũ khi mở app. Nói: "Đây là Home vừa tải xong bằng cách cũ ạ." Làm tiếp bình thường. |
| Hộp thoại "Ứng dụng không phản hồi" ở CŨ | Bấm **"Chờ"**, nói đây là ANR, minh chứng thêm cho việc làm nặng trên luồng giao diện. |
| Gạt "Tất cả MỚI" mà Tìm kiếm vẫn dừng ở 200 dòng | Công tắc phân trang chỉ có tác dụng khi mở lại màn. Thoát Tìm kiếm rồi vào lại. |
| Ở CŨ đang gõ "tien dien" mà danh sách 200 dòng chưa tải xong | Chờ tải xong rồi mới gõ, đừng gõ chồng lên, kẻo hai toast lẫn nhau. |
| Bấm Lưu ở CŨ và MỚI nhanh như nhau | Kiểm tra widget còn trên màn hình chính không. Không có widget thì không có gì để chờ. |
| Toast không hiện | Mở "BillLocket Perf", xem mục "Lần đo gần đây" rồi đọc số ở đó. |
| Script phần 5 lỗi | Bỏ qua phần 5, không sửa script tại chỗ. |
| Thầy bảo làm nhanh | Chạy bản rút gọn: mở đầu ngắn, phần 1, 2, 3, 4, kết. Ở phần 2 có thể bỏ đoạn gõ `tien d`. |

## 10. Bảng ghi khi tập dượt (máy Xiaomi 11T, 50k)

Chỉ để mình biết trước sẽ thấy gì trên toast, **không đọc bảng này khi thuyết trình**.

| Cảnh | Toast CŨ | Toast MỚI | Có ANR ở CŨ? | Thời gian cảnh |
| --- | --- | --- | --- | --- |
| 1. Chạm ngày | … ms | … ms | ☐ | … |
| 2. Vào Tìm kiếm, tải danh sách | … ms | … ms | ☐ | … |
| 2. Tìm "tien dien" | … ms | … ms | ☐ | … |
| 3. Bấm Lưu → chi tiết | … ms | … ms | ☐ | … |
| 3. Làm mới widget | … ms | … ms | — | — |
| 4. Bấm xong 10 ảnh | … ms | … ms | — | … |
| 5. Tự sửa vị trí | — | … ms | — | … |
