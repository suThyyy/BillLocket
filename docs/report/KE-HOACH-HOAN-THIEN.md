# Kế hoạch hoàn thiện BillLocket theo góp ý của ThS. Lê Bá Cường (lập lại ngày 29/11/2026)

Kế hoạch này thay phần "việc còn lại" trong `docs/21-PERFORMANCE-MEASUREMENT-PLAN.md` §10. Căn cứ:

- bản ghi buổi báo cáo 20/11/2026 (Nhóm 2, Nhóm 8, Nhóm 3), đọc lại toàn bộ;
- báo cáo `Nhóm 2-TUPMDD.pdf` (33 trang);
- hiện trạng repo tại `1c5dfa1`.

Ghi chú về góp ý đã tóm tắt trước đó nằm ở [GOP-Y-GIANG-VIEN.md](GOP-Y-GIANG-VIEN.md). Tài liệu này chỉ ghi những gì **rút ra thêm khi khảo sát lại** và kế hoạch mới.

## 1. Khảo sát lại: thầy chấm theo tiêu chí gì

### 1.1. Diễn biến ba buổi báo cáo

| Nhóm | Thời lượng | Thầy can thiệp lúc nào | Kết luận của thầy |
| --- | --- | --- | --- |
| Nhóm 2 (đồ họa, DeliveryFood) | ~58 phút: lý thuyết + kết quả 41 phút (00:01 → 00:42), demo 17 phút | 00:42:37 "demo nhanh, tập trung nội dung chính"; 00:43:28 "demo cho vấn đề gì"; 00:49:23 "đang dùng tool gì"; 00:49:00 "trình bày hết một lượt" | **Khá tốt.** Nội dung cụ thể, chi tiết, đầy đủ; thực nghiệm rõ. Góp ý 3 điểm: bức tranh tổng thể, bộ test đo lặp và đồ thị, trình bày gọn |
| Nhóm 8 (bộ nhớ ảnh) | ~19 phút | Sau phần trình bày, hỏi từng thành viên | **Sơ sài.** "Thầy nghe trên dưới chục lần", "giao diện, kịch bản giống project anh chị khóa trước". Thành viên không giải thích được LRU, nên cả nhóm bị đánh giá chung |
| Nhóm 3 (dung lượng APK, R8) | Bị dừng sau ~10 phút (01:41:01) | "Mình làm gì để tối ưu?", "giảm dung lượng để làm gì?", "R8 cắt thư viện không có mã nguồn thế nào?" | **Sơ sài, phạm vi nhỏ.** Không thấy giá trị: giảm dung lượng không làm app chạy nhanh hơn, công cụ build "đã tự tối ưu" |

### 1.2. Những điều mới rút ra so với lần tóm tắt trước

1. **Phương pháp đo tốt chưa đủ.** Nhóm 8 cũng có một app hai chế độ, đo lặp 5 lần, biểu đồ PSS trực tiếp, mà vẫn bị chê sơ sài. Thầy chấm trước hết ở **chiều sâu và độ mới của nội dung**, rồi mới đến việc mọi thành viên **làm chủ được nội dung**. Phương pháp đo đứng sau hai điều đó.
2. **Điều Nhóm 2 được khen, mình phải giữ được:**
   - Mỗi kỹ thuật đi đủ chuỗi: vấn đề quan sát được → nguyên lý → sửa ở file nào, kèm đoạn mã → kết quả đo.
   - Kết quả là một **bảng trước/sau có % giảm**.
   - Demo trên **máy thật**, nhìn thấy bằng mắt: màn đỏ overdraw, cuộn bị khựng, khung highlight re-render, số request khi gõ.
3. **Điều Nhóm 2 bị trừ không nằm ở báo cáo viết.**
   - Báo cáo 33 trang được khen "đầy đủ". Thầy chê **bài nói**: phần lý thuyết dài (riêng kiến trúc React Native chiếm vài phút) và demo không nói trước mục đích.
   - → **Sửa nhận định cũ:** báo cáo BillLocket 77 trang không phải vấn đề thầy nêu. Việc cần ưu tiên là **bài nói ≤ 20 phút**. Rút gọn báo cáo xuống cuối danh sách.
4. **Hai điểm yếu của Nhóm 2 mà thầy gọi tên dưới dạng G2:**
   - Số liệu chỉ đo một lần.
   - "Kết quả của cả bộ kỹ thuật, chưa tách riêng từng kỹ thuật" (chính báo cáo Nhóm 2 tự ghi ở §4.2).
   - BillLocket đã có cả hai thứ (đo lặp, tách R0→R4 bằng `PerfFlags`), nhưng **số khởi động mới đo trên emulator và chưa đáng tin**. Phải đo lại trên máy thật thì mới thực sự hơn Nhóm 2 ở điểm này.
5. **Câu hỏi của Nhóm 3 là câu hỏi dành cho chính Nhóm 4 của mình.**
   - Ba kỹ thuật R8, Baseline Profile và lazy init thuộc mảng "đóng gói, khởi động", đúng mảng thầy cho là "công cụ đã làm sẵn".
   - Thầy sẽ hỏi: "App mở nhanh hơn bao nhiêu? Số đâu? Nếu công cụ tự làm thì nhóm đóng góp gì?"
   - Hiện mình **chưa có số đáng tin** (Bảng 4.7 R2–R4: n=2/5, khoảng trùng nhau; R4 không ghi được cold start).
   - Đây là **rủi ro lớn nhất** của bài.
6. **Thầy muốn câu trả lời cho "developer nghe xong dùng được gì"** (01:44). Báo cáo và slide cần một trang **bài học áp dụng được**, kiểu checklist:
   - khi nào thay OFFSET bằng keyset;
   - đọc `EXPLAIN QUERY PLAN` thế nào;
   - khi nào cần FTS;
   - `distinctUntilChanged` đặt ở đâu.

   Một bảng kỹ thuật thuần mô tả không trả lời được câu này.
7. **"Mở rộng bài toán nhìn ở các góc cạnh: app chạy ok hơn hay tốn tài nguyên"** (01:48). Mỗi kỹ thuật nên báo **cả thời gian lẫn tài nguyên**: ms, heap MB, số lần phát lại `Flow`, frame P90. Không chỉ báo ms.
8. **Làm việc nhóm** (01:28):
   - Thầy gọi bất kỳ ai. Một người không trả lời được thì **cả nhóm fail**.
   - Trưởng nhóm phải điều phối, không ôm việc.
   - Không có chuyện "mỗi người một môn".
   - → Ai cũng phải tự **chạy được demo** và trả lời được mọi phần, không chỉ phần mình.

### 1.3. Đối chiếu hiện trạng BillLocket

| Tiêu chí của thầy | Hiện trạng | Đánh giá |
| --- | --- | --- |
| Bức tranh tổng thể trước chi tiết (G1) | Có §1.1, Hình 1.1, Bảng 1.1 trong báo cáo | Đạt trong báo cáo. **Chưa có slide** |
| Chiều sâu, khác biệt (Nhóm 8) | §1.6 nêu 7 điểm: FTS tiếng Việt không dấu, `PagingSource` keyset tự viết, bằng chứng EQP, N7 cho kết quả âm, phát hiện strong skipping, đo theo 1k/10k/50k | Đạt về nội dung. Cần **đưa lên slide** và nói rõ "khác project cũ ở đâu" |
| Đo lặp, có % và đồ thị (G2) | Nhóm 1–3 có số emulator lặp, Hình 4.1–4.3 | Nhóm 1–3 đạt trên emulator. **Nhóm 4 chưa đạt.** **Chưa có máy thật** (Nhóm 2 dùng máy thật) |
| Tách đóng góp từng kỹ thuật | `PerfFlags` R0→R4 | Có cơ chế. Số R2–R4 chưa đáng tin |
| Giá trị R8 (Nhóm 3) | §3.5.2 viết lại theo hướng khởi động, có giải thích cơ chế | Lý lẽ đã có. **Thiếu số đo** |
| Trình bày gọn, demo có mục đích (G3) | Chưa có slide, chưa có kịch bản demo | **Chưa làm** |
| Ai cũng trả lời được (Nhóm 8) | `HOI-DAP-VAN-DAP.md` 22 câu | Có tài liệu. **Chưa tập dượt**, chưa phân ai hỏi ai |
| Developer dùng được gì (Nhóm 3) | Chưa có mục riêng | **Thiếu** |

## 2. Thay đổi nội dung kỹ thuật

Đây không chỉ là đổi cách trình bày. Đối chiếu với tiêu chí của thầy, nội dung có ba chỗ yếu phải sửa.

| # | Chỗ yếu | Thầy sẽ hỏi | Thay đổi |
| --- | --- | --- | --- |
| C1 | **Nhóm 4 là ba kỹ thuật "bật cấu hình"** (R8, Baseline Profile) cộng một sửa nhỏ (lazy init). Không gắn với đề tài "dữ liệu tăng". Đúng kiểu thầy chê Nhóm 3 | "Công cụ có sẵn, nhóm đóng góp gì? Liên quan gì đến 50k giao dịch?" | Đổi Nhóm 4 thành **"Khởi động lạnh khi dữ liệu lớn"**:<br>• Thí nghiệm mới: đo TTID/TTFD lạnh ở D1/D2/D3, bản cũ và bản mới. Giả thuyết: TTFD bản cũ tăng theo N vì màn Home phải chờ truy vấn tháng và lịch nạp cả bảng. Bằng chứng ban đầu: ở D1, R0 → R1 cho TTFD lạnh 2.432 → 1.735 ms, chỉ nhờ Nhóm 1–3<br>• Lazy init `AndroidPortableBackup` giữ lại làm kỹ thuật chính, vì là sửa mã thật<br>• R8 và Baseline Profile chuyển thành **phần phụ có đo**. Chỉ nhận là đóng góp nếu số máy thật vượt khoảng dao động |
| C2 | **Đề tài ghi "giao dịch có ảnh" nhưng không đo ảnh.** Báo cáo xếp image pipeline "ngoài phạm vi vì đã làm", mà không có số nào chứng minh | "Đề tài có ảnh, vậy bộ nhớ ảnh thế nào khi 50k giao dịch?" (thầy vừa hỏi Nhóm 8 về cache ảnh, LRU) | Thêm **thí nghiệm kiểm chứng ảnh**, không thêm kỹ thuật:<br>• `dumpsys meminfo` (Total PSS, Graphics, Native) khi cuộn lịch và danh sách ở D2, kèm Coil memory/disk cache hit<br>• Chứng minh thumbnail được giải mã theo kích thước view (`Modifier.size(52–56.dp)` → Coil tự lấy size từ ràng buộc), không phải ảnh gốc 1080×1440<br>• Thêm một mục ngắn trong Chương 4. Nếu số cho thấy ảnh **là** điểm nghẽn thì mới thêm kỹ thuật |
| C3 | **Chiều sâu Nhóm 1–2 dễ bị coi là kiến thức sách** (index, phân trang). Thầy chê Nhóm 8 "nghe chục lần rồi" | "Index, Paging ai cũng biết, khác gì project cũ?" | Giữ kỹ thuật, nhưng đưa phần sâu lên trước:<br>• **Mô hình chi phí đo được**: hệ số tăng theo N (1k→10k→50k) của bản cũ ~×57, bản mới ~×1, đặt cạnh độ phức tạp O(N) với O(log N + k)<br>• EQP trước/sau là bằng chứng, không chỉ là kết luận<br>• Hai kết quả âm (N7, N4/strong skipping) cho thấy nhóm có đo trước khi làm |

**Không đổi:** mã nguồn và kỹ thuật của Nhóm 1–3 (keyset `PagingSource`, FTS4 tiếng Việt không dấu, tổng hợp SQL + `distinctUntilChanged`, sửa Widget/Map). Đây là phần mạnh nhất và đã có số.

**Bổ sung cho mọi kỹ thuật:**
- Báo **thời gian và tài nguyên** (heap, số lần phát lại `Flow`, frame P90).
- Có cột **%**.
- Có mục **bài học cho developer**.

Việc đo mới (C1, C2) gộp vào P1 bên dưới.

## 3. Kế hoạch mới

Thứ tự ưu tiên theo mức thầy sẽ trừ điểm nếu thiếu. Ngày báo cáo của nhóm chưa rõ, nên lịch tính theo **D** = ngày báo cáo.

### P1. Số liệu trên máy thật (trước D−5). Bắt buộc

Mục tiêu: trả lời được "số đâu?" cho cả 4 nhóm kỹ thuật, ngang hoặc hơn Nhóm 2 (họ đo trên Realme GT Neo3T).

1. Chọn **một máy Android thật** (Android 9+, bật được USB debugging) và ghi cấu hình vào Bảng 4.1. Nếu máy không mở được tùy chọn nhà phát triển thì mượn máy khác. Không thay máy thật bằng emulator.
2. Chạy **Bảng B** ở D2 = 10.000 giao dịch:
   - Lệnh: `tools/perf-run-table-b.ps1 -Count 10000`, theo [HUONG-DAN-DO.md](HUONG-DAN-DO.md).
   - Mỗi bước R0→R4 đo 10 lần lặp. Kết quả cần xem gồm TTID/TTFD lạnh và ấm, tìm kiếm, heap, frame P90.
3. Chạy **Bảng A** (S1–S9) ở D1/D2/D3 cho các truy vấn chính.
   - **C1:** chạy `StartupBenchmark` lạnh ở D1/D2/D3 cho R0 và R1, để có đồ thị TTFD theo N.
   - **C2:** chạy `dumpsys meminfo` khi cuộn lịch và danh sách ở D2, mỗi chế độ 3 lần.
4. Sinh lại Bảng 4.7–4.9 và Hình 4.3 bằng `tools/report-docx/table_b.py` và `charts.py`. Thêm **đồ thị khởi động R0→R4** dạng cột, có thanh min–max.
5. **Quy tắc trung thực:**
   - Nếu R8 / Baseline Profile / lazy init **không** cải thiện vượt khoảng dao động thì ghi đúng như vậy.
   - Hạ Nhóm 4 từ "kỹ thuật chính" xuống "kỹ thuật kiểm chứng", và nói trên slide rằng "công cụ có sẵn, nhưng mặc định tắt (`isMinifyEnabled=false`). Nhóm đã bật, đo và thấy X".
   - Một kết quả âm có đo đàng hoàng vẫn tốt hơn lời khẳng định không có số. N7 đã là tiền lệ trong báo cáo.

### P2. Slide và kịch bản demo (trước D−3). Bắt buộc

Tổng **≤ 20 phút**: nói 13–14 phút, demo 5 phút, kết luận 1 phút. Khoảng một nửa Nhóm 2.

| # | Slide | Thời lượng | Nội dung | Đáp ứng |
| --- | --- | --- | --- | --- |
| 1 | Đề tài, thành viên | 0:30 | Tên đề tài, 4 thành viên | — |
| 2 | **Bức tranh tổng thể** | 1:30 | Hình 1.1: 7 mảng hiệu năng di động → kỹ thuật tiêu biểu từng mảng → **vùng nhóm tập trung** (dữ liệu cục bộ khi N lớn, cùng khởi động) và vùng không làm (đồ họa, mạng, năng lượng) | G1 |
| 3 | Vấn đề tại BillLocket | 1:00 | Đồ thị `page()` 1k→50k của bản cũ tăng tuyến tính từ 90 ms lên ~5,1 s, bản mới giữ ~8 ms (Hình 4.1). Một câu: "dữ liệu tăng thì app chậm theo" | Nhóm 2 mở bằng vấn đề quan sát được |
| 4 | Bộ test và cách đo | 1:00 | Macrobenchmark + S8 lặp, trung vị/P90; `PerfFlags` tách R0→R4 trên **một bản cài**; test tương đương kết quả | G2 |
| 5–8 | Mỗi nhóm kỹ thuật một slide | 4 × 2:00 | Bố cục cố định: **Vấn đề → Nguyên lý (1 hình) → Sửa ở đâu (tên file, ≤ 6 dòng mã) → Số trước/sau và %** (thời gian **và** tài nguyên) | Giữ điểm Nhóm 2 được khen |
| 9 | Bảng B lũy tiến R0→R4 | 1:00 | Đồ thị cột trên máy thật, đóng góp từng bước | G2, tách đóng góp |
| 10 | Điểm khác biệt / chiều sâu | 1:00 | FTS tiếng Việt không dấu; keyset tự viết; EQP làm bằng chứng; N7 kết quả âm; strong skipping làm N4 gần như vô tác dụng | Nhóm 8 |
| 11 | **Developer dùng được gì** | 1:00 | Checklist 6 dòng áp dụng cho mọi app Room/SQLite | Nhóm 3 |
| 12 | Demo | 5:00 | Xem kịch bản bên dưới | G3 |
| 13 | Kết luận, hạn chế | 1:00 | Số chính, hạn chế trung thực (emulator, phạm vi R8) | — |

Lý thuyết (B-tree, FTS, ART/AOT) **không có slide riêng**. Mỗi slide kỹ thuật chỉ có một hình nguyên lý; phần chi tiết để trong báo cáo Chương 2. Nhóm 2 mất thời gian chính ở chỗ này.

> **Cập nhật 29/11:** kịch bản demo và bộ dữ liệu đã được khảo sát lại trong [KHAO-SAT-KICH-BAN-DU-LIEU.md](KHAO-SAT-KICH-BAN-DU-LIEU.md), và tài liệu đó thay cho bảng bên dưới. Ba điểm chính:
> - Demo dùng **hai app cài song song** ("Trước" và "Sau", cùng dữ liệu D2b = 20k giao dịch, tương đương 6 năm).
> - Dữ liệu giữ **mật độ ~280 giao dịch/tháng** và chỉ tăng số năm.
> - D3 50k được gọi là **giới hạn trên** (15 năm), không phải người dùng điển hình.

**Kịch bản demo cũ** (trên một bản cài `benchmark`, dữ liệu D2 seed sẵn, bật/tắt bằng `PerfControlActivity`. Mỗi đoạn mở bằng một câu: "**Vấn đề – Công cụ – Kỳ vọng**":

| Đoạn | Vấn đề | Công cụ | Thao tác | Kỳ vọng nhìn thấy |
| --- | --- | --- | --- | --- |
| D1 (1:30) | Tìm kiếm chậm khi 10k giao dịch | App + đồng hồ trên màn hình | Tắt `fts` + `paging` → gõ "cafe" → bật lại → gõ lại | Kết quả hiện chậm hẳn so với tức thì |
| D2 (1:30) | Cuộn Home khựng, nạp cả bảng | App, Profiler Memory | Tắt `optimized` → cuộn → bật → cuộn | Heap tăng mạnh so với phẳng |
| D3 (1:00) | Truy vấn quét cả bảng | `EXPLAIN QUERY PLAN` (kết quả `QueryPlanTest`) | Chiếu output trước/sau | Trước: `USE TEMP B-TREE FOR ORDER BY` (phải sắp xếp tạm) → Sau: đi thẳng theo index `(occurred_at, id)`, hết TEMP B-TREE (Bảng 3.2) |
| D4 (1:00) | Khởi động lạnh | Video quay sẵn 2 lần mở app R0/R4, hoặc số Macrobenchmark | Phát song song | Chỉ demo nếu P1 cho thấy khác biệt rõ |

- **Cần thêm vào app (nhỏ):** một lớp hiển thị góc màn hình trong bản `benchmark`, gồm thời gian truy vấn gần nhất (ms) và số lần phát lại `Flow` lấy từ `PerfCounters`. Nhóm 8 được thầy "ok ok" ở chỗ có số trên màn hình. Nhìn bằng mắt "nhanh hơn" chưa đủ.
- **Quay video dự phòng** cả 4 đoạn, phòng khi máy hoặc mạng lỗi lúc báo cáo.

### P3. Mọi thành viên làm chủ nội dung (D−3 → D−1). Bắt buộc

1. **Mỗi người tự chạy được demo D1–D3** trên máy của nhóm. Thầy có thể bảo bất kỳ ai thao tác.
2. **Hai buổi hỏi chéo** bằng [HOI-DAP-VAN-DAP.md](HOI-DAP-VAN-DAP.md). Người hỏi chọn ngẫu nhiên câu thuộc phần **không phải** của người trả lời. Ưu tiên những câu kiểu thầy đã hỏi:
   - "Em cài đặt kỹ thuật nào, dùng cái gì, cơ chế ra sao?"
   - LRU;
   - R8 cắt thư viện không có mã nguồn thế nào;
   - "Tối ưu này để làm gì, app nhanh hơn bao nhiêu?"
3. Bổ sung vào bộ hỏi đáp các câu kiểu Nhóm 3:
   - "Giảm APK để làm gì?"
   - "R8 có sẵn trong AGP rồi, nhóm đóng góp gì?"
   - "Paging/Index là kiến thức cơ bản, khác project cũ ở đâu?"
4. **Tổng duyệt có bấm giờ ≤ 20 phút.** Mỗi người trình bày ít nhất một slide kỹ thuật, không để một người nói hết.

### P4. Chỉnh báo cáo (song song với P2)

1. Thêm mục **5.x "Bài học áp dụng cho developer"** (checklist, khớp slide 11).
2. Thêm cột **% thay đổi** cho mọi bảng trước/sau. Nhóm 2 có cột này, thầy nhắc đến "% cải thiện".
3. Điền số máy thật từ P1 và thông tin trang bìa (tên nhóm, họ tên, MSSV). Sinh lại Word/PDF bằng `tools/report-docx`.
4. *(Thấp nhất)* Rút gọn: chuyển phần chi tiết của Bảng 4.5 và các đoạn mã dài sang phụ lục. Chỉ làm khi còn thời gian, vì thầy không chê độ dài báo cáo.

## 4. Phân công đề xuất

Gán theo năng lực, nhưng **mọi người đều đọc hết mọi phần** (P3).

| Việc | Người chính | Người kiểm tra chéo |
| --- | --- | --- |
| P1 đo máy thật | TV có máy Android thật | Lead đối chiếu số với JSON |
| P2 slide 1–4, 9–13 | Lead | TV khác bấm giờ |
| P2 slide 5–8 (mỗi người một nhóm kỹ thuật) | TV1–TV4 | Người kế tiếp trong vòng |
| P2 lớp hiển thị số trên màn hình + video demo | TV phụ trách code | Lead |
| P3 hỏi chéo | Cả nhóm | — |
| P4 báo cáo | Lead + TV viết | Cả nhóm đọc soát |

## 5. Điều kiện hoàn thành

- [ ] Có đồ thị TTFD lạnh theo N (C1) và số bộ nhớ ảnh khi cuộn ở D2 (C2).
- [ ] Bảng 4.8/4.9 có số máy thật, mỗi ô có trung vị và min–max, n ≥ 8/10 lần hợp lệ.
- [ ] Nhóm 4 có câu trả lời bằng số cho câu "app mở nhanh hơn bao nhiêu", hoặc đã hạ cấp một cách trung thực.
- [ ] Slide ≤ 13 trang, tổng duyệt ≤ 20 phút. Mỗi đoạn demo mở bằng "vấn đề – công cụ – kỳ vọng".
- [ ] Mỗi thành viên tự chạy được demo và qua được 2 buổi hỏi chéo.
- [ ] Báo cáo có mục "Bài học cho developer" và cột %. Trang bìa đã điền.
