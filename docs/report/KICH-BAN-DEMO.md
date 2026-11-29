# Kịch bản demo BillLocket: hai app "Trước" và "Sau" (≤ 5 phút)

Demo chạy trên **một điện thoại**, hai app cài song song, cùng bộ dữ liệu **D2b = 20.000 giao dịch (6 năm)**. Mỗi đoạn mở bằng một câu theo khung **Vấn đề – Công cụ – Kỳ vọng** (góp ý G3 của thầy), rồi làm cùng một thao tác trên bản **Trước**, sau đó bản **Sau**.

Nguồn: [KHAO-SAT-KICH-BAN-DU-LIEU.md](KHAO-SAT-KICH-BAN-DU-LIEU.md) §4, [HUONG-DAN-DO.md](HUONG-DAN-DO.md) §3.1. Slide 12 tóm tắt đúng 4 đoạn chính.

| App | Tên trên máy | Gói | APK | Biểu tượng đo |
| --- | --- | --- | --- | --- |
| Trước | BillLocket Trước | `com.billlocket.app.before` | `app-before.apk` (không R8, mọi `PerfFlags` tắt, khởi tạo đồng bộ, đã bỏ Baseline Profile) | "Perf (Trước)" |
| Sau | BillLocket | `com.billlocket.app` | `app-benchmark.apk` (R8, `PerfFlags` bật, đóng gói Baseline Profile; ColorOS không áp dụng profile trên máy đo) | "BillLocket Perf" |

## 1. Chuẩn bị trước buổi (làm một lần, tối thiểu D−1)

> **Cảnh báo:** `com.billlocket.app` trùng gói với app BillLocket thường. Cài bản `benchmark` và chạy `PerfSeedActivity` sẽ **xóa toàn bộ giao dịch đang có** của gói đó. Chỉ làm trên máy dành riêng cho đo và demo, không dùng máy đang lưu dữ liệu thật.

Chạy trong PowerShell, tại thư mục gốc repo (đã đặt `JAVA_HOME`, `ANDROID_HOME` như [HUONG-DAN-DO.md](HUONG-DAN-DO.md) §1.1):

```powershell
.\gradlew.bat :app:assembleBefore :app:assembleBenchmark
adb install -r app\build\outputs\apk\before\app-before.apk          # "BillLocket Trước"
adb install -r app\build\outputs\apk\benchmark\app-benchmark.apk    # "BillLocket"

# Nạp cùng bộ D2b (seed 42, dữ liệu giống nhau từng dòng)
adb shell am start -W -n com.billlocket.app.before/com.billlocket.app.perf.PerfSeedActivity --ei count 20000 --el seed 42 --ez confirmWipe true
adb shell am start -W -n com.billlocket.app/.perf.PerfSeedActivity --ei count 20000 --el seed 42 --ez confirmWipe true

# Chờ dòng PERF_SEED_DONE cho cả hai lần nạp
adb logcat -d -s PerfSeed:I

# Mở "BillLocket Trước" một lần, rồi bỏ hiệu lực Baseline Profile của bản Trước.
# Trên ColorOS lệnh này bị chặn và profile vốn không được áp dụng (status=verify), nên có thể bỏ qua bước này.
adb shell cmd package compile -m verify -f com.billlocket.app.before
```

Thiết lập từng app (ở app nào làm trên app đó):

1. Mở biểu tượng đo ("Perf (Trước)" hoặc "BillLocket Perf"), bật công tắc **"Hiện thời gian bằng toast"**.
2. Kiểm tra cờ. Bản Trước phải hiện **"Chế độ CŨ"**, bản Sau **"Chế độ TỐI ƯU"**. Dòng "Lần đo gần đây" ghi `CŨ` hoặc `SQL+FTS`, nhờ đó khán giả thấy đang xem bản nào.
3. Tắt hẳn hai app (vuốt khỏi danh sách gần đây). Pin > 50%, bật chế độ máy bay, khóa xoay, độ sáng cố định, đóng app nền.
4. Chiếu màn hình điện thoại lên máy chiếu (cách của nhóm: cáp + phần mềm chiếu, hoặc Cast). Thử độ nét chữ ở hàng ghế cuối.
5. Xếp hai app cạnh nhau trên màn hình chính, "BillLocket Trước" bên trái, "BillLocket" bên phải. Hai app có tên gần giống nhau, nên **nói tên app ra miệng** mỗi lần chuyển.
6. Mỗi app ở trạng thái xuất phát: mở Tìm kiếm một lần, để trống, quay lại Home (làm nóng bộ nhớ đệm giống nhau).

## 2. Các đoạn demo

Tổng 5:00 nếu có đoạn tùy chọn, 4:00 nếu bỏ.

### Đoạn 0 (tùy chọn, 1:00): "Sáng mở app"

- **Câu mở:** "Vấn đề: khởi động lạnh. Công cụ: bảng số `am start -W` ở slide 8, hoặc video quay chậm. Kỳ vọng: bản Sau hiện Home sớm hơn khoảng 150 ms."
- **Thao tác:** vuốt tắt hẳn từng app, mở lại, nhìn đến lúc Home hiện đủ lịch.
- **Số máy thật** (RMX3370, D2b, `am start -W` và log "Fully drawn", 10 lần bỏ lần 1, n = 9): TTFD lạnh A0 Trước 598 ms (546–643) → A2 Sau 452 ms (401–468); TTID 243 → 211 ms. Phần lớn do **R8**: A1 → A2a TTFD 606 → 448 ms (−26%), khoảng min–max không chồng.
- **Khó thấy bằng mắt:** chênh khoảng 150 ms. Chỉ giữ đoạn này khi có video quay chậm hoặc chiếu bảng slide 8; nếu thiếu giờ thì bỏ. Không hứa với khán giả rằng "thấy ngay".
- **Đừng nói Baseline Profile giúp ở đây:** ColorOS không áp dụng profile (A3 ≈ A2), nên bản Sau không hưởng lợi từ nó trên máy này.

### Đoạn 1 (1:30): "Tìm lại hóa đơn tiền điện năm ngoái"

- **Câu mở:** "Vấn đề: tìm kiếm quét cả lịch sử 20.000 giao dịch và không hiểu tiếng Việt không dấu. Công cụ: toast thời gian và màn Perf. Kỳ vọng: bản Trước chậm hoặc không ra, bản Sau ra ngay."
- **Bản Trước:** Tìm kiếm → gõ `tien dien` (không dấu) → chờ.
  - Thấy: vòng quay lâu hơn, toast `search (CŨ): … ms`, kết quả trống hoặc thiếu, vì bản cũ so chuỗi và `tien dien` khác `Tiền điện`.
  - Mở "Perf (Trước)" → "Lần đo gần đây": dòng `search · CŨ`.
- **Bản Sau:** làm lại y hệt.
  - Thấy: kết quả "Tiền điện" hiện gần như tức thì, toast `search (SQL+FTS): … ms`. Cuộn xuống vẫn tải thêm trang (Paging 3).
- **Số dự kiến:**
  - Máy thật (S8, bản debug, DB trong bộ nhớ, trung vị 7 lần), từ khóa không có trong dữ liệu: ở 20k cũ 1.145 ms → FTS4 17,8 ms; ở 50k cũ 6.540 ms, `LIKE` 91 ms, FTS4 31 ms. Tìm "cafe" ở 20k: 1.134 → 38 ms.
  - Số trên toast (bản benchmark, DB thật trên ổ) sẽ **khác** các số S8 này; dùng S8 làm tham chiếu, đọc thật số trên màn hình lúc tập dượt.
- **Câu chốt:** "FTS4 là chỉ mục đảo, nên chi phí không còn tỉ lệ với số năm lịch sử."

### Đoạn 2 (1:00): "Lướt lịch sử về các năm trước"

- **Câu mở:** "Vấn đề: bản cũ nạp cả bảng vào RAM rồi mới lọc. Công cụ: màn Perf và ảnh Memory Profiler chụp sẵn. Kỳ vọng: bản Trước khựng và dừng ở 200 dòng, bản Sau tải theo trang."
- **Thao tác:** Tìm kiếm, để trống ô tìm, **vuốt nhanh** xuống cuối danh sách. Làm lần lượt Trước rồi Sau.
- **Bản Trước:** vuốt tới dòng thứ 200 thì danh sách **hết** (bản cũ gọi một lần `page()` với `LIMIT 200`). Màn Perf: `page · CŨ · … ms · 200 dòng`.
- **Bản Sau:** vuốt qua dòng 200 vẫn tải thêm (mỗi trang 50 dòng), thời gian mỗi trang gần như phẳng. Màn Perf: `page · SQL+FTS · … ms`.
- **Số dự kiến:**
  - Máy thật (S8, debug): `page(all, 50)` ở 20k cũ 1.144 ms → mới 21,2 ms; ở 50k 4.981 → 34 ms; từ 1k lên 50k cũ ×58, mới ×1,2.
  - Tham chiếu emulator: mỗi trang Paging 20–47 ms, không tăng theo độ sâu (từng trang trên máy thật chưa đo).
  - Heap: chiếu **ảnh Memory Profiler chụp sẵn** lúc tập dượt (bản cũ ~37 MB cho một lần nạp ở 50k, theo S8). Không mở Profiler trực tiếp vì tốn thời gian.

### Đoạn 3 (1:00): "Ghi thêm ly cà phê"

- **Câu mở:** "Vấn đề: một lần ghi làm Home, lịch, widget tính lại, đúng lỗi Cashew #1090 (~1 s). Công cụ: trace `perf.save` và 'Lần đo gần đây'. Kỳ vọng: bản Sau lưu và quay về Home mượt hơn."
- **Thao tác (cả hai app):** nút thêm → số tiền `35000`, ghi chú `cà phê sáng` → Lưu → màn chi tiết → quay lại Home.
- **Bản Trước:** thấy khựng giữa lúc bấm Lưu và lúc Home vẽ lại. Mở màn Perf: dòng `page · CŨ` mới sinh ra sau lần lưu (Home nạp lại).
- **Bản Sau:** lưu và quay về Home liền mạch. Dòng `page · SQL+FTS` mới, ms nhỏ.
- **Lưu ý trung thực:** thời gian **toàn bộ** "bấm Lưu → màn chi tiết" nằm ở trace `perf.save` (Perfetto/Macrobenchmark), **không hiện trên màn hình**. Trên sân khấu chỉ chỉ ra được `page` sau lưu. Con số chính thức đọc ở bảng slide 8 (S8 máy thật, lưu rồi Home + widget tính lại): ở 20k cũ 2.035 ms → mới 44 ms; ở 50k 12.229 → 94 ms; KPI ≤ 100 ms đạt ở cả 4 mức. Cashew ~1 s ở vài nghìn giao dịch.
- **Ghi riêng không đổi theo N** (50k: cũ 12,9 ms, mới 11,2 ms); cái chậm dần là phần tính lại sau khi ghi. Số lần phát lại `Flow` có trong báo cáo (Bảng 3.4: 1 → 0 sau một lần ghi ngoài phạm vi, emulator), chưa có giao diện hiển thị trong app.

### Đoạn 4 (0:30): "Vì sao nhanh: bằng chứng `EXPLAIN QUERY PLAN`"

- **Câu mở:** "Vấn đề: cần bằng chứng, không chỉ cảm giác. Công cụ: `EXPLAIN QUERY PLAN` từ `QueryPlanTest`. Kỳ vọng: hết bước sắp xếp tạm, đi theo index."
- **Thao tác:** chiếu một ảnh chụp hai khối chữ, lấy từ `docs/assets/perf/final-emulator-api34/explain-query-plan.txt` (Bảng 3.2 của báo cáo):
  - Trước (`legacy_listActive`): `SEARCH transactions USING INDEX index_transactions_deleted_at_local_date_epoch_day (deleted_at=?)` rồi `USE TEMP B-TREE FOR ORDER BY`.
  - Sau (`page_new_all`): `SCAN t USING INDEX index_transactions_occurred_at_id`, **không còn** `TEMP B-TREE`, dừng ngay sau `LIMIT`.
- **Câu chốt:** "ORDER BY khớp index nên SQLite đi dọc index và dừng sau LIMIT."

## 3. Phương án dự phòng

| Sự cố | Xử lý |
| --- | --- |
| Máy treo, app văng, chiếu màn hình lỗi | Chiếu **video quay sẵn** cả 4–5 đoạn (quay bằng Screen recorder của máy trên chính điện thoại demo, lưu 2 bản: máy tính và USB). Nói rõ "đây là video quay trên cùng máy". |
| Không có video | Chiếu đồ thị: slide 6 (`page` theo N) và slide 7 (tìm kiếm, trang theo độ sâu), cộng ảnh EQP đoạn 4. |
| Một app mất dữ liệu hoặc nạp sai | Cài lại bằng lệnh ở §1 và nạp lại D2b. Bấm giờ lúc tập dượt để biết mất bao lâu. Không nạp lại giữa buổi nếu quá 1 phút, chuyển sang video. |
| Toast không hiện | Mở màn Perf, đọc dòng "Lần đo gần đây" thay thế. |
| Thầy bảo "demo nhanh" | Bỏ đoạn 0, rút đoạn 2, giữ đoạn 1 và đoạn 4. |

Mang theo: điện thoại demo đã sạc, cáp, **một máy dự phòng hoặc video**, file `app-before.apk` và `app-benchmark.apk` trên USB.

## 4. Phân công: ai cũng phải chạy được cả kịch bản

Thầy có thể gọi **bất kỳ ai** thao tác và chấm chung cả nhóm. Vì vậy không chia "mỗi người một đoạn" theo kiểu chỉ người đó biết.

- **Mỗi thành viên tự chạy trọn kịch bản** (§1 → §2, kể cả cài và nạp dữ liệu) ít nhất một lần, có bấm giờ, trước D−1.
- Khi tập dượt, **xoay vai** mỗi lượt:
  - **Người thao tác:** [Họ tên] cầm máy, làm các đoạn 1–3.
  - **Người nói:** [Họ tên] nói câu mở "Vấn đề – Công cụ – Kỳ vọng" và câu chốt.
  - **Người bấm giờ và dự phòng:** [Họ tên] giữ đồng hồ, video, đồ thị, chiếu đoạn 4.
- Ba lượt tập dượt, mỗi người đổi sang vai khác, để cả ba đều từng giữ cả ba vai.
- Ngày báo cáo, nhóm chọn vai tại chỗ. Ai cũng có thể bị yêu cầu cầm máy.

Danh sách tự kiểm (mỗi người đánh dấu):

| Việc | [Họ tên 1] | [Họ tên 2] | [Họ tên 3] |
| --- | --- | --- | --- |
| Cài hai app và nạp D2b từ đầu, thấy `PERF_SEED_DONE` | ☐ | ☐ | ☐ |
| Phân biệt được "Perf (Trước)" và "BillLocket Perf", đọc được `CŨ` / `SQL+FTS` | ☐ | ☐ | ☐ |
| Chạy đủ 4 đoạn, tổng ≤ 5 phút | ☐ | ☐ | ☐ |
| Nói được "vấn đề – công cụ – kỳ vọng" của từng đoạn không nhìn giấy | ☐ | ☐ | ☐ |
| Giải thích được vì sao bản Trước không tìm ra "tien dien" | ☐ | ☐ | ☐ |
| Giải thích được keyset khác `OFFSET` và đọc được kết quả EQP | ☐ | ☐ | ☐ |
| Chuyển được sang video dự phòng trong 10 giây | ☐ | ☐ | ☐ |

## 5. Điểm chưa chắc

- Số S8 máy thật là **bản debug, DB trong bộ nhớ**, chỉ so tương đối. Macrobenchmark không chạy được trên ColorOS (`OplusHansManager` đóng băng tiến trình đo), nên khung hình, heap và `perf.page` trên máy thật **không có số**; khởi động lạnh chỉ đo bằng `am start -W`.
- Chụp ảnh (slide 9) không nằm trong kịch bản demo vì bản sửa B2+B3 nằm ở nhánh `suThyyy/tt-capture`, chưa gộp. Nếu gộp, thêm một đoạn chụp 5 tấm liên tiếp và đo lại.
- Chưa có ô số trên màn hình cho số lần phát lại `Flow` và cho tổng thời gian lưu (kế hoạch từng đề xuất, hiện app chỉ hiện `page` và `search` qua toast và màn Perf). Đoạn 3 vì thế dựa vào cảm nhận và số ở slide 8.
- Trước buổi báo cáo, chạy thử đoạn 1 để xác nhận bản Trước **không** hiện "Tiền điện" khi gõ `tien dien`, đúng như mô tả ở slide 7.
- Thời gian nạp 20.000 giao dịch lần đầu chưa được đo trong tài liệu này, hãy bấm giờ khi tập dượt.
