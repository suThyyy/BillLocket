<div align="center">

**BÁO CÁO MÔN HỌC**<br/>
**TỐI ƯU PHẦN MỀM ỨNG DỤNG DI ĐỘNG**

---

### Đề tài:
# KHẢO SÁT VÀ TỐI ƯU HIỆU NĂNG ỨNG DỤNG QUẢN LÝ CHI TIÊU OFFLINE-FIRST BILLLOCKET KHI QUY MÔ DỮ LIỆU TĂNG CAO

**Giảng viên hướng dẫn:** ThS. Lê Bá Cường<br/>
**Sinh viên thực hiện:** `[Nhóm / Lớp L03]`

- `[Họ tên thành viên 1 – MSSV]`
- `[Họ tên thành viên 2 – MSSV]`
- `[Họ tên thành viên 3 – MSSV]`

**Hà Nội, 2026**

</div>

---

## MỤC LỤC

- [DANH MỤC HÌNH ẢNH](#danh-mục-hình-ảnh)
- [DANH MỤC BẢNG BIỂU](#danh-mục-bảng-biểu)
- [DANH MỤC TỪ VIẾT TẮT](#danh-mục-từ-viết-tắt)
- [LỜI MỞ ĐẦU](#lời-mở-đầu)
  - [1. Tính cấp thiết của đề tài](#1-tính-cấp-thiết-của-đề-tài)
  - [2. Đặt vấn đề tại ứng dụng BillLocket](#2-đặt-vấn-đề-tại-ứng-dụng-billlocket)
  - [3. Mục tiêu và nhiệm vụ](#3-mục-tiêu-và-nhiệm-vụ)
  - [4. Đối tượng và phạm vi](#4-đối-tượng-và-phạm-vi)
  - [5. Phương pháp và bố cục](#5-phương-pháp-và-bố-cục)
- [CHƯƠNG 1: TỔNG QUAN VÀ BỐI CẢNH](#chương-1-tổng-quan-và-bối-cảnh)
  - [1.1. Bức tranh tổng thể và phạm vi đề tài](#11-bức-tranh-tổng-thể-và-phạm-vi-đề-tài)
  - [1.2. Bài toán ngoài thực tế](#12-bài-toán-ngoài-thực-tế)
  - [1.3. Hệ thống BillLocket](#13-hệ-thống-billlocket)
  - [1.4. Các điểm nghẽn trước tối ưu](#14-các-điểm-nghẽn-trước-tối-ưu)
  - [1.5. Mục tiêu kỹ thuật (KPIs)](#15-mục-tiêu-kỹ-thuật-kpis)
  - [1.6. Cách chia đề tài và đóng góp](#16-cách-chia-đề-tài-và-đóng-góp)
- [CHƯƠNG 2: CƠ SỞ LÝ THUYẾT](#chương-2-cơ-sở-lý-thuyết)
  - [2.1. Ngân sách khung hình và jank](#21-ngân-sách-khung-hình-và-jank)
  - [2.2. Độ phức tạp truy vấn, B-Tree và phân trang keyset](#22-độ-phức-tạp-truy-vấn-b-tree-và-phân-trang-keyset)
  - [2.3. Tìm kiếm toàn văn FTS4](#23-tìm-kiếm-toàn-văn-fts4)
  - [2.4. Bộ nhớ Bitmap](#24-bộ-nhớ-bitmap)
  - [2.5. Phát lại Flow của Room và tính ổn định Compose](#25-phát-lại-flow-của-room-và-tính-ổn-định-compose)
  - [2.6. Khởi động Android, R8 và Baseline Profile](#26-khởi-động-android-r8-và-baseline-profile)
  - [2.7. Độ trễ chụp ảnh, phản hồi lạc quan và định vị trong nhà](#27-độ-trễ-chụp-ảnh-phản-hồi-lạc-quan-và-định-vị-trong-nhà)
- [CHƯƠNG 3: GIẢI PHÁP TỐI ƯU TRÊN BILLLOCKET](#chương-3-giải-pháp-tối-ưu-trên-billlocket)
  - [3.1. Hạ tầng đo và PerfFlags](#31-hạ-tầng-đo-và-perfflags)
  - [3.2. Dùng app nhiều năm vẫn nhanh](#32-dùng-app-nhiều-năm-vẫn-nhanh)
  - [3.3. Mở app và bấm Lưu không phải chờ](#33-mở-app-và-bấm-lưu-không-phải-chờ)
  - [3.4. Tối ưu trải nghiệm người dùng khi chụp hóa đơn](#34-tối-ưu-trải-nghiệm-người-dùng-khi-chụp-hóa-đơn)
  - [3.5. Tổng hợp các kỹ thuật](#35-tổng-hợp-các-kỹ-thuật)
- [CHƯƠNG 4: THỰC NGHIỆM VÀ ĐÁNH GIÁ](#chương-4-thực-nghiệm-và-đánh-giá)
  - [4.1. Môi trường thử nghiệm](#41-môi-trường-thử-nghiệm)
  - [4.2. Bộ dữ liệu thử nghiệm](#42-bộ-dữ-liệu-thử-nghiệm)
  - [4.3. Công cụ đo và quy trình](#43-công-cụ-đo-và-quy-trình)
  - [4.4. Kết quả sơ bộ trên emulator](#44-kết-quả-sơ-bộ-trên-emulator)
  - [4.5. Kết quả trên thiết bị thật theo việc người dùng làm](#45-kết-quả-trên-thiết-bị-thật-theo-việc-người-dùng-làm)
  - [4.6. Đối chiếu với 6 kỹ thuật của Nhóm 2](#46-đối-chiếu-với-6-kỹ-thuật-của-nhóm-2)
  - [4.7. Tính khả thi và hạn chế](#47-tính-khả-thi-và-hạn-chế)
- [CHƯƠNG 5: KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN](#chương-5-kết-luận-và-hướng-phát-triển)
  - [5.1. Kết quả đạt được](#51-kết-quả-đạt-được)
  - [5.2. Hướng phát triển](#52-hướng-phát-triển)
  - [5.3. Bài học áp dụng cho developer](#53-bài-học-áp-dụng-cho-developer)
  - [5.4. Lời kết](#54-lời-kết)
- [TÀI LIỆU THAM KHẢO](#tài-liệu-tham-khảo)

---

## DANH MỤC HÌNH ẢNH

- **Hình 1.1.** Các mảng hiệu năng của ứng dụng di động và phạm vi của đề tài
- **Hình 1.2.** Màn Tìm kiếm vẫn đang tải sau 7 giây trước tối ưu, 50.000 giao dịch (emulator)
- **Hình 4.1.** Thời gian `repo.page(all, 50)` theo số giao dịch: bản cũ tăng theo N, bản mới gần như phẳng (emulator)
- **Hình 4.2.** Thời gian tải mỗi trang của Tìm kiếm với keyset theo độ sâu trang (emulator)
- **Hình 4.3.** Thời gian tìm kiếm và heap đỉnh qua các bước tối ưu R0–R4 (emulator, D1)
- **Hình 4.4.** Thời gian theo số giao dịch trên thiết bị thật: mở lịch sử, tìm từ không có, bấm Lưu rồi Home và widget tính lại (trung vị 7 lần, trục log)

---

## DANH MỤC BẢNG BIỂU

- **Bảng 1.1.** Các mảng hiệu năng và vị trí của đề tài
- **Bảng 1.2.** Năm mẫu lỗi lặp lại ở các app cùng loại, đối chiếu với BillLocket
- **Bảng 1.3.** Công nghệ cốt lõi của BillLocket
- **Bảng 1.4.** Các điểm nghẽn hiệu năng xác định trong mã nguồn
- **Bảng 1.5.** Ngưỡng chuẩn dùng làm căn cứ cho KPI
- **Bảng 1.6.** Mục tiêu kỹ thuật theo việc người dùng làm
- **Bảng 1.7.** Cách chia đề tài theo việc người dùng làm
- **Bảng 3.1.** Kế hoạch thực thi truy vấn tiêu biểu trước và sau tối ưu
- **Bảng 3.2.** Tổng hợp các kỹ thuật tối ưu trên BillLocket
- **Bảng 4.1.** Môi trường thử nghiệm
- **Bảng 4.2.** Bộ dữ liệu thử nghiệm
- **Bảng 4.3.** Công cụ đo cho từng chỉ số
- **Bảng 4.4.** Kết quả chính trên emulator (trung vị)
- **Bảng 4.5.** Dùng app nhiều năm vẫn nhanh: truy vấn theo số giao dịch trên thiết bị thật (S8, trung vị)
- **Bảng 4.6.** Bấm Lưu: độ trễ lưu một giao dịch theo số giao dịch trên thiết bị thật (S8, trung vị)
- **Bảng 4.7.** Khởi động lạnh ở D2b trên thiết bị thật (n = 9)
- **Bảng 4.8.** Tối ưu trải nghiệm người dùng khi chụp hóa đơn trước và sau trên thiết bị thật (RMX3370)
- **Bảng 4.9.** Kết quả đợt tối ưu 2 trên thiết bị thật (RMX3370)
- **Bảng 4.10.** Đối chiếu 6 kỹ thuật của Nhóm 2 với BillLocket
- **Bảng 5.1.** Hướng phát triển và bài toán tối ưu tương ứng

---

## DANH MỤC TỪ VIẾT TẮT

| Từ viết tắt | Diễn giải |
| --- | --- |
| ANR | Application Not Responding (ứng dụng không phản hồi) |
| ART | Android Runtime |
| EQP | `EXPLAIN QUERY PLAN` (kế hoạch thực thi truy vấn của SQLite) |
| FTS4 | Full-Text Search phiên bản 4 của SQLite |
| JIT / AOT | Biên dịch trong lúc chạy / biên dịch trước khi chạy |
| KPI | Key Performance Indicator (chỉ số mục tiêu) |
| MP | Megapixel (triệu điểm ảnh) |
| P50 / P90 | Trung vị / phân vị thứ 90 |
| PSS | Proportional Set Size (bộ nhớ tiến trình chia theo tỷ lệ) |
| TTID / TTFD | Time To Initial Display / Time To Full Display |

---

## LỜI MỞ ĐẦU

### 1. Tính cấp thiết của đề tài

Ứng dụng quản lý chi tiêu *offline-first* lưu toàn bộ lịch sử giao dịch và ảnh hóa đơn ngay trên điện thoại. Không có máy chủ lọc và tổng hợp hộ, mọi chi phí CPU, RAM và bộ nhớ trong dồn lên máy người dùng. Cách làm đơn giản như nạp cả bảng rồi lọc bằng Kotlin chạy ổn ở dữ liệu nhỏ, nhưng khi lịch sử lên 10.000–50.000 giao dịch sẽ vượt ngân sách khung hình, làm phình heap và kéo dài thời gian thao tác.

### 2. Đặt vấn đề tại ứng dụng BillLocket

**BillLocket** là nhật ký chi tiêu *offline-first*, *photo-first* trên Android (Kotlin, Jetpack Compose, Room/SQLite) gồm ghi thu chi kèm ảnh, lịch theo tháng, thống kê, bản đồ ảnh và widget. Khảo sát sơ bộ (chi tiết ở Bảng 1.4 và mục 4.4) cho thấy bốn điểm nghẽn chính: nạp toàn bộ bảng kèm ảnh vào RAM khi mở lịch sử hoặc widget; tìm kiếm duyệt chuỗi bằng Kotlin và bỏ qua FTS4; Room phát lại `Flow` và tính tổng lịch trong Kotlin sau mỗi lần ghi; bản phát hành chưa bật R8, chưa có Baseline Profile và chạy I/O sao lưu trên luồng chính. Ngoài ra, độ trễ bấm "Lưu" chưa được đo theo quy mô (lỗi Cashew #1090), còn luồng chụp hóa đơn khóa nút chụp suốt lúc ghi tệp và giải mã ảnh 16 MP, đồng thời dễ mất vị trí do lỗi hộp thoại đồng ý và bỏ cuộc ngay khi tín hiệu đến trễ. Đợt rà soát thứ hai tìm thêm các điểm chờ trong định vị khi chụp, bấm Lưu khi có widget và khởi động lạnh.

### 3. Mục tiêu và nhiệm vụ

Đề tài tìm nguyên nhân gốc các điểm nghẽn theo quy mô dữ liệu (1k–50k giao dịch), tối ưu bằng kỹ thuật chuẩn của Android và đo lặp, tách đóng góp từng kỹ thuật theo ba **việc người dùng làm**:

1. **Dùng app nhiều năm vẫn nhanh:** phân trang keyset + Paging 3, chỉ mục SQLite, FTS4 tiếng Việt không dấu, `EXPLAIN QUERY PLAN`, tổng hợp SQL và `distinctUntilChanged`.
2. **Mở app và bấm Lưu không phải chờ:** bật R8, đo độ trễ lưu theo quy mô, không để widget chặn nút Lưu, bỏ việc lặp lại lúc mở app; ghi nhận trung thực khởi tạo trì hoãn và Baseline Profile.
3. **Tối ưu trải nghiệm chụp hóa đơn:** mở khóa nút chụp sớm, chuẩn hóa ảnh ở nền, rồi xử lý sáu tình huống thật (chụp liền 10 ảnh, GPS yếu, đổi chỗ, vị trí gần đúng, tắt/bật định vị, mở màn chụp).

### 4. Đối tượng và phạm vi

Đối tượng nghiên cứu là tầng dữ liệu Room/SQLite, luồng `Flow`, tái cấu trúc Compose, khởi động và luồng chụp hóa đơn của BillLocket (kịch bản S1–S15: khởi động, Home, tìm kiếm, cuộn, thống kê, bản đồ, widget, DAO, APK, lưu giao dịch, chụp ảnh và gắn vị trí). Ngoài phạm vi gồm bảo mật, pin, AI/OCR, đồng bộ đám mây, GPU overdraw, bản đồ nền offline và nâng cấp Compose BOM; dung lượng ảnh lưu trữ chỉ ước tính.

### 5. Phương pháp và bố cục

Đề tài kết hợp phân tích độ phức tạp với đo định lượng lặp lại trên cùng thiết bị, cùng dữ liệu nhờ cơ chế công tắc `PerfFlags`, báo trung vị và % thay đổi theo ngưỡng Android vitals, Nielsen và Doherty. Báo cáo gồm năm chương: (1) Tổng quan và bối cảnh; (2) Cơ sở lý thuyết; (3) Giải pháp tối ưu theo việc người dùng làm; (4) Thực nghiệm và đánh giá; (5) Kết luận và hướng phát triển.

---

## CHƯƠNG 1: TỔNG QUAN VÀ BỐI CẢNH

### 1.1. Bức tranh tổng thể và phạm vi đề tài

Hiệu năng một app Android gồm nhiều mảng, mỗi mảng có công cụ đo và kỹ thuật riêng. Hình 1.1 và Bảng 1.1 đặt các mảng cạnh nhau và đánh dấu phần đề tài tập trung.

<div align="center">
<img src="hinh/buc-tranh-tong-the.png" width="640" alt="Các mảng hiệu năng của ứng dụng di động và phạm vi đề tài" />
</div>

*Hình 1.1. Các mảng hiệu năng của ứng dụng di động và phạm vi của đề tài*

| Mảng | Người dùng cảm nhận | Kỹ thuật tiêu biểu | Vị trí trong đề tài |
| --- | --- | --- | --- |
| Dữ liệu cục bộ & I/O | Tìm kiếm, lịch sử chậm dần theo năm? | Index, `LIMIT`, keyset, FTS, tổng hợp trong DB | **Trọng tâm** (mục 3.2) |
| Luồng phản ứng | Một lần ghi có làm cả màn hình tính lại? | `distinctUntilChanged`, truy vấn hẹp | **Trọng tâm** (mục 3.2, 3.3) |
| Khởi động | Mở app mất bao lâu? | Khởi tạo trì hoãn, R8, Baseline Profile | **Trọng tâm** (mục 3.3) |
| Bộ nhớ & trải nghiệm chụp | Chụp nhiều hóa đơn có bị khựng, tốn RAM? | Mở khóa nút sớm, xử lý nền, giải mã đúng kích thước, cache LRU | **Trọng tâm** (mục 3.4); đo heap và độ trễ trên máy thật |
| Dựng hình | Cuộn có giật? | Frame budget, ảo hóa danh sách, overdraw | Đo frame để kiểm chứng |
| Dung lượng lưu trữ | Máy báo đầy sau vài năm? | Thumbnail, nén lại ảnh cũ | Ước tính, ghi ở hạn chế |
| Mạng, năng lượng | Chậm mạng, hao pin? | Cache HTTP, CDN, WorkManager | Ngoài phạm vi (app offline) |
| Kích thước APK | Tải và cài có nặng? | R8, App Bundle | Số phụ của R8 |

*Bảng 1.1. Các mảng hiệu năng và vị trí của đề tài*

**App offline nên mọi chi phí nằm trên máy người dùng.** Không có máy chủ phân trang hay thu nhỏ ảnh hộ, BillLocket tự gánh CPU, RAM và dung lượng: phân trang phải làm trên SQLite (keyset thay `OFFSET`), ảnh phải xử lý ngay tại máy.

### 1.2. Bài toán ngoài thực tế

Nhiều ứng dụng cùng loại đã ghi nhận các vấn đề tương tự: **Cashew** (Flutter, SQLite, offline-first) ở issue #1090 bị trễ "~1 giây+" khi thêm giao dịch từ 2.000+ bản ghi và lag ở ~13.000 bản ghi do thiếu index phụ, truy vấn `LIMIT 100000` và 62 stream chạy lại sau mỗi lần ghi [16]. **Simplifi** chậm sau ~36.000 giao dịch [17]; người dùng **GnuCash** và **Money Manager Ex** phải lưu trữ bớt năm cũ [18], [19]; **BudgetFlow** mất ~5 giây cập nhật số dư [20]. Nhóm không tìm thấy số liệu công khai của Money Lover, MISA hay Locket nên không nhận định.

| Mẫu lỗi | Ví dụ thị trường | BillLocket |
| --- | --- | --- |
| Thiếu index, quét cả bảng | Cashew | Đã sửa: index, FTS4, bằng chứng EQP (mục 3.2.2–3.2.4) |
| Truy vấn không giới hạn | Cashew, Simplifi | Đã sửa: keyset + `LIMIT`, Paging 3 (mục 3.2.1) |
| Một lần ghi làm mọi màn hình tính lại | Cashew (62 stream) | Đã sửa: `distinctUntilChanged`, truy vấn hẹp (mục 3.2.5, 4.5.2) |
| Tính tổng bằng vòng lặp ở tầng app | Cashew, BudgetFlow | Đã sửa: tổng hợp SQL (mục 3.2.5) |
| Khuyên xóa bớt năm cũ | Simplifi, GnuCash | **Không cần**: thông điệp chính của đề tài |

*Bảng 1.2. Năm mẫu lỗi lặp lại ở các app cùng loại, đối chiếu với BillLocket*

Về chụp hóa đơn, khảo sát **Expensify** [29], **Zoho Expense** [30], **Adobe Scan** [31] và **Google Camera** [32] cho thấy ba nguyên tắc chung: tách thời điểm chụp khỏi bước nén/xử lý nặng ở nền, không khóa nút chụp bằng vòng quay toàn cục, và không chặn chụp để chờ GPS.

### 1.3. Hệ thống BillLocket

BillLocket chạy hoàn toàn ngoại tuyến. Room (SQLite) là nguồn dữ liệu duy nhất; tệp ảnh nằm trong thư mục riêng của app. Mã nguồn theo kiến trúc phân lớp MVVM/UDF:

```mermaid
flowchart TB
    UI["Compose Screens & Glance Widgets"] --> VM["ViewModels (StateFlow)"]
    VM --> UC["Use Cases (Kotlin thuần)"]
    UC --> REPO["Repository Contracts"]
    REPO --> IMPL["Repository Implementations"]
    IMPL --> ROOM[("Room / SQLite")]
    IMPL --> MEDIA["Media Storage (JPEG)"]
    VM --> PLAT["CameraX, Maps, ML Kit, WorkManager"]
```

| Thành phần | Công nghệ |
| --- | --- |
| Ngôn ngữ, giao diện | Kotlin 2.0.21; Jetpack Compose (BOM `2023.08.00`), Material 3 |
| Dữ liệu, phân trang | Room `2.7.1` (8 bảng, gồm bảng ảo FTS4 `transaction_search`), Paging `3.3.6` |
| Bất đồng bộ, DI | Coroutines, `Flow`, `StateFlow`; Hilt `2.51.1` |
| Ảnh, camera, bản đồ | CameraX `1.4.2`, Coil 3, Google Maps Compose, ML Kit |
| Widget, tác vụ nền | Glance `1.1.1`, WorkManager `2.10.2` |
| Đo lường | Macrobenchmark `1.5.0`, Baseline Profile `1.4.1`, Tracing `1.2.0` |

*Bảng 1.3. Công nghệ cốt lõi của BillLocket*

Một số phần đã tốt sẵn và là điểm đối chứng: Thống kê đã tổng hợp bằng SQL; ảnh nhập được chuẩn hóa về cạnh dài 2560 px, JPEG 88; Coil có cache RAM 25% và đĩa 512 MB; tìm kiếm có debounce 250 ms.

### 1.4. Các điểm nghẽn trước tối ưu

| Mã | Vị trí | Điểm nghẽn | Tác động ở 10k–50k |
| --- | --- | --- | --- |
| H1 | `TransactionRepositoryImpl.page()` | Nạp toàn bộ giao dịch kèm ảnh rồi lọc, sắp xếp, cắt trang bằng Kotlin | $O(N \log N)$, ~37 MB heap ở 50k |
| H2 | `matches()` | Tìm ghi chú bằng `String.contains()`, bỏ qua FTS4 | Quét $O(N)$, không xử lý dấu tiếng Việt |
| H4–H5 | Widget | Quan sát cả bảng để lấy 1 ảnh; gọi `listActive()` chỉ để tra danh mục | > 4,2 s ở 50k |
| H6 | `observeCalendar()` | Tính tổng tháng trong Kotlin, phát lại khi ghi tháng khác | Tốn CPU sau mỗi lần ghi |
| H7 | `observeMapPhotos()` | Khoảng ngày ±1 triệu năm, gọi lại `listAll()` mỗi lần phát | Bản đồ chậm, phát lại thừa |
| H8 | Build, `MainApplication` | Chưa bật R8, chưa có Baseline Profile, I/O sao lưu trong `onCreate` | Khởi động lạnh chậm |
| H9 | `save()` | Mỗi lần lưu, mọi `Flow` theo dõi bảng chạy lại; chưa đo theo $N$ | Mẫu lỗi Cashew #1090 |
| H10 | `CaptureViewModel`, `AndroidMediaStore.normalize()` | Khóa nút chụp suốt lúc ghi file và giải mã nguyên ảnh 16 MP; chạm ra ngoài hộp thoại vị trí làm tắt vĩnh viễn và bỏ cuộc ngay khi vị trí đến trễ | Chụp→sẵn sàng ~1,3 s, đỉnh +96 MB, dễ mất vị trí |
| H11 | `AndroidDeviceLocationPort`, `CaptureViewModel` | `awaitAll` chờ GPS 12 s; ưu tiên fix cũ; hỏng khi chỉ có vị trí gần đúng; không gắn bù | Ảnh thiếu hoặc sai vị trí |
| H12 | `CaptureExperience` | CameraX bind 2 lần khi mở màn chụp | Khung ngắm hiện chậm |
| H13 | Use case giao dịch | Bấm Lưu chờ 4 widget và kiểm tra ngân sách | Đặt widget thì lưu chậm |
| H14 | `DatabaseInitializer.onOpen`, `MainApplication` | 60 lệnh SQL mỗi lần mở; WorkManager trên luồng chính | Việc thừa lúc khởi động |

*Bảng 1.4. Các điểm nghẽn hiệu năng xác định trong mã nguồn*

<div align="center">
<img src="../assets/perf/baseline-emulator-api37/n50000-search-loading-7s.png" width="200" alt="Màn hình Tìm kiếm đang tải sau 7 giây trước tối ưu" />
</div>

*Hình 1.2. Màn Tìm kiếm vẫn đang tải sau 7 giây trước tối ưu, 50.000 giao dịch (emulator)*

### 1.5. Mục tiêu kỹ thuật (KPIs)

Ngưỡng dùng làm KPI lấy từ nguồn công khai (Bảng 1.5).

| Chỉ số | Ngưỡng | Nguồn |
| --- | --- | --- |
| Khởi động lạnh bị coi là chậm | ≥ 5 s (ấm ≥ 2 s) | Android vitals [1] |
| Ngân sách một khung hình | 16,7 ms ở 60 Hz; 8,3 ms ở 120 Hz | Android vitals [2] |
| Khung hình bị đơ | > 700 ms | Android vitals [21] |
| ANR | Luồng chính không phản hồi trong 5 s | Android vitals [22] |
| Cảm nhận phản hồi | 0,1 s tức thì; 1 s liền mạch; 10 s mất tập trung | Nielsen [23] |
| Nhịp thao tác liên tục | ≤ 400 ms giữ nhịp tương tác không bị khựng | Doherty Threshold [25] |

*Bảng 1.5. Ngưỡng chuẩn dùng làm căn cứ cho KPI*

| Việc người dùng làm | Chỉ số | Mục tiêu |
| --- | --- | --- |
| Dùng app nhiều năm vẫn nhanh | Truy vấn `page()`, tìm kiếm | Giảm > 90%, không tăng theo $N$; tìm kiếm ≤ 1 s; hỗ trợ không dấu |
| Dùng app nhiều năm vẫn nhanh | Lịch tháng, widget, phát lại `Flow` | Vài ms; không phát lại khi dữ liệu ngoài phạm vi đổi |
| Dùng app nhiều năm vẫn nhanh | Khung hình, heap | Frame P90 ≤ 8,3 ms (120 Hz); heap không tăng theo $N$ |
| Mở app và bấm Lưu không phải chờ | TTID/TTFD lạnh | < 5 s, không tăng theo $N$ |
| Mở app và bấm Lưu không phải chờ | Lưu một giao dịch | ≤ 100 ms (Cashew bị chê ở ~1 s) |
| Tối ưu trải nghiệm chụp hóa đơn | Chụp→sẵn sàng, bộ nhớ, vị trí | Chụp→sẵn sàng ≤ 1 s (hướng về 400 ms); giảm đỉnh native heap; gắn bù được vị trí khi đến muộn |

*Bảng 1.6. Mục tiêu kỹ thuật theo việc người dùng làm*

### 1.6. Cách chia đề tài và đóng góp

| Việc người dùng làm | Kỹ thuật | Mục |
| --- | --- | --- |
| **Dùng app nhiều năm vẫn nhanh**: tìm hóa đơn cũ, lướt lịch sử, xem widget | Paging 3 + keyset; index, FTS4 không dấu, EQP; `distinctUntilChanged`, tổng hợp SQL | 3.2 |
| **Mở app và bấm Lưu không phải chờ**: mở app buổi sáng, ghi ly cà phê | R8 (TTFD −26% trên máy thật); đo độ trễ lưu theo $N$; khởi tạo trì hoãn, Baseline Profile; đợt 2: Lưu không chờ widget, khởi tạo DB một lần | 3.3 |
| **Tối ưu trải nghiệm chụp hóa đơn**: chụp liền nhiều hóa đơn ở quầy thu ngân | Mở nút sớm, chuẩn hóa nền, sửa lỗi hộp thoại vị trí; đợt 2: đua nguồn vị trí, ưu tiên fix mới, vị trí gần đúng, gắn bù, bind camera một lần | 3.4 |

*Bảng 1.7. Cách chia đề tài theo việc người dùng làm*

**Đóng góp chính của đề tài:** (1) đo lặp theo quy mô lịch sử 1k–50k (~280 giao dịch/tháng) và tách từng kỹ thuật trên cùng APK qua `PerfFlags`; (2) cài đặt FTS4 tiếng Việt không dấu, `PagingSource` keyset tự viết và đối chiếu `EXPLAIN QUERY PLAN`, số lần phát `Flow`; (3) đo độ trễ bấm Lưu theo $N$ (so trực tiếp Cashew #1090) và tối ưu trọn luồng chụp hóa đơn có số đo máy thật, tách rõ lỗi hộp thoại vị trí khỏi tối ưu; (4) ghi nhận trung thực các kết quả âm có đo (bảng ảnh tính sẵn N7, gắn `@Immutable` N4, khởi tạo trì hoãn, Baseline Profile trên ColorOS). Chi tiết số liệu nằm ở Chương 4.

---

## CHƯƠNG 2: CƠ SỞ LÝ THUYẾT

### 2.1. Ngân sách khung hình và jank

Mỗi nhịp `VSYNC`, Compose chạy ba pha *Composition → Layout → Drawing* trên luồng chính rồi `RenderThread` gửi lệnh vẽ cho GPU. Ngân sách một khung hình ở tần số quét $f$:

$$\Delta t_{\text{frame}}(f) = \frac{1000}{f}\text{ (ms)} \qquad (2.1)$$

Ở 60 Hz là 16,67 ms, ở 120 Hz chỉ còn 8,33 ms. Khung hình không xong trước `VSYNC` kế tiếp bị bỏ, người dùng thấy giật (*jank*). Mọi tác vụ I/O hay xử lý danh sách lớn trên luồng chính đều ăn trực tiếp vào ngân sách này.

### 2.2. Độ phức tạp truy vấn, B-Tree và phân trang keyset

SQLite lưu bảng và chỉ mục dưới dạng B-Tree, tìm một khóa tốn $O(\log N)$. Nếu ứng dụng nạp cả $N$ dòng rồi lọc và sắp xếp bằng Kotlin để lấy $k$ dòng:

$$T_{\text{load-all}}(N) = O(N) + O(N \log N) = O(N \log N) \qquad (2.2)$$

bộ nhớ tạm cũng tăng $O(N)$. Nếu đẩy `WHERE`, `ORDER BY`, `LIMIT k` xuống SQLite với chỉ mục khớp thứ tự sắp xếp:

$$T_{\text{indexed}}(N, k) = O(\log N + k) \qquad (2.3)$$

Phân trang `LIMIT k OFFSET p·k` vẫn phải duyệt bỏ $p \cdot k$ dòng đầu, và lệch trang khi có bản ghi mới chèn lên đầu:

$$T_{\text{offset}}(N, p, k) = O(\log N + p \cdot k) \qquad (2.4)$$

Phân trang **keyset** dùng khóa của dòng cuối trang trước làm điều kiện tìm, với thứ tự `(occurred_at DESC, id DESC)`: `occurred_at < :t OR (occurred_at = :t AND id < :id)`. SQLite nhảy thẳng tới vị trí đó trên B-Tree:

$$T_{\text{keyset}}(N, k) = O(\log N + k) \qquad (2.5)$$

Lấy `LIMIT k + 1` để biết còn trang sau mà không cần `COUNT(*)`.

`EXPLAIN QUERY PLAN` cho biết SQLite chọn cách nào: `SCAN` là quét cả bảng; `SEARCH ... USING INDEX` là đi qua B-Tree; `USE TEMP B-TREE FOR ORDER BY` là phải dựng cây tạm để sắp xếp. Khi không có thống kê `ANALYZE`, SQLite có thể chọn nhầm chỉ mục có độ chọn lọc thấp (như `deleted_at IS NULL`, đúng với gần hết các dòng). Viết `+deleted_at` vô hiệu hóa chỉ mục trên cột đó; `CROSS JOIN` cố định thứ tự kết bảng.

### 2.3. Tìm kiếm toàn văn FTS4

`LIKE '%từ%'` không dùng được B-Tree vì ký tự `%` ở đầu, tốn $O(N \cdot L)$ với $L$ là độ dài ghi chú. FTS4 dựng **chỉ mục đảo**: mỗi từ trong tập từ vựng kích thước $V$ trỏ tới danh sách bản ghi chứa nó. Toán tử `MATCH` tra từ rồi duyệt đúng $m$ bản ghi khớp:

$$T_{\text{FTS}}(V, m) = O(\log V + m) \qquad (2.6)$$

Bộ tách từ mặc định chỉ chuyển chữ thường cho ASCII, không quy đổi chữ có dấu sang không dấu, và `đ` không thành `d`. Vì vậy cần chuẩn hóa văn bản (chữ thường, `đ → d`, tách Unicode NFD, bỏ dấu tổ hợp) cả khi ghi chỉ mục và khi tìm.

### 2.4. Bộ nhớ Bitmap

Tệp JPEG nhỏ, nhưng Bitmap sau giải mã chiếm theo số điểm ảnh. Với `ARGB_8888`:

$$\text{Memory}_{\text{Bitmap}} = W \times H \times 4\text{ (byte)} \qquad (2.7)$$

Ảnh 16 MP (4608 × 3456) giải mã nguyên chiếm 63.700.992 B ≈ 60,75 MiB; ảnh 2560 × 1920 chiếm 18,75 MiB. Từ Android 8, điểm ảnh của Bitmap nằm ở **native heap**, còn danh sách đối tượng Kotlin nằm ở Java heap; cả hai cộng vào PSS của tiến trình. Cấp phát lớn liên tục làm tăng GC và nguy cơ bị hệ thống tắt hoặc `OutOfMemoryError`. Từ Android 9 (API 28), `ImageDecoder.setTargetSize(w, h)` [35] cho phép giải mã thẳng về kích thước đích trong một bước thay vì nạp nguyên ảnh rồi mới thu nhỏ.

### 2.5. Phát lại `Flow` của Room và tính ổn định Compose

Room theo dõi thay đổi theo **bảng**, không theo dòng. Mọi `INSERT/UPDATE/DELETE` vào `transactions` làm **mọi** `Flow` của bảng đó chạy lại, kể cả khi dòng đổi nằm ngoài bộ lọc (ví dụ ghi vào tháng trước khi đang xem tháng này). Nếu không có `distinctUntilChanged()` (kèm `data class` so sánh theo giá trị), cùng một kết quả bị phát lại xuống ViewModel và giao diện.

Compose bỏ qua (*skip*) composable khi tham số không đổi. Từ Kotlin 2.0.20, **Strong Skipping** bật mặc định: mọi hàm đều skippable, tham số ổn định so bằng `equals()`, tham số không ổn định so bằng tham chiếu. Khi đó việc cần làm là tránh tạo đối tượng mới mỗi lần recompose (`remember`) và tránh truyền cả đối tượng trạng thái lớn xuống con.

### 2.6. Khởi động Android, R8 và Baseline Profile

Khởi động lạnh (tiến trình chưa có) là trường hợp chậm nhất. TTID là lúc khung hình đầu vẽ xong; TTFD là lúc dữ liệu đầu tiên hiện xong (`reportFullyDrawn`):

$$\text{TTFD} = \underbrace{T_{\text{process}} + T_{\text{app\_init}} + T_{\text{activity}} + T_{\text{first\_frame}}}_{\text{TTID}} + T_{\text{async\_data}} \qquad (2.8)$$

Ba đòn bẩy: **khởi tạo trì hoãn** giảm $T_{\text{app\_init}}$; **R8** bỏ mã không tới được và tối ưu bytecode, giảm số lớp ART phải nạp và xác minh; **Baseline Profile** cho ART biên dịch AOT các phương thức nóng ngay lúc cài. $T_{\text{async\_data}}$ phụ thuộc vào truy vấn dữ liệu đầu tiên (mục 2.2). Việc nằm trong $T_{\text{app\_init}}$ và lần mở DB đầu tiên lặp lại ở mọi lần khởi động, nên việc chỉ cần làm một lần phải được đánh dấu để bỏ qua.

### 2.7. Độ trễ chụp ảnh, phản hồi lạc quan và định vị trong nhà

Cảm nhận mượt khi chụp nhiều hóa đơn phụ thuộc **ngưỡng Doherty (≤ 400 ms)** giữ nhịp thao tác [25] và **ngưỡng Nielsen (≤ 1 s)** giữ mạch suy nghĩ [23]. Cần phân biệt **shutter lag** (chạm nút đến khi cảm biến chốt khung ở `onCaptureStarted`, phụ thuộc lấy nét/đo sáng) và **shot-to-shot latency** (từ lúc bấm chụp đến lúc nút mở lại cho tấm tiếp theo) [26]. Thay vì khóa nút chụp suốt lúc ghi tệp và giải mã ảnh 16 MP, kiến trúc *offline-first* dùng **giao diện lạc quan** (*Optimistic UI*) [27] kèm chỉ báo tiến trình gắn trên từng phần tử [28]: mở nút ngay khi phần cứng chốt khung, hiện ô chờ trên dải ảnh và đưa chuẩn hóa vào hàng đợi nền có giới hạn song song để tránh phình RAM.

Về định vị, tín hiệu GPS suy hao mạnh trong nhà [33] khiến máy phải dựa vào định vị mạng (Wi-Fi/BTS) hoặc cache gần nhất [34]. Ứng dụng không nên khóa chụp để chờ GPS hay bỏ cuộc ngay sau một lần thử, mà cần tái dùng vị trí theo phiên chụp ngắn và tự gắn bù ở nền khi tín hiệu về muộn. Một fix vị trí được đánh giá theo cả **độ mới** lẫn **sai số** [37]; nghe nhiều nguồn rồi dừng ngay khi đủ tốt vừa giảm chờ vừa tắt sớm GPS [38].

---

## CHƯƠNG 3: GIẢI PHÁP TỐI ƯU TRÊN BILLLOCKET

Chương này trình bày giải pháp theo ba việc người dùng làm (Bảng 1.7); số đo đầy đủ nằm ở các bảng Chương 4.

### 3.1. Hạ tầng đo và `PerfFlags`

Để tách đóng góp từng kỹ thuật trên cùng thiết bị, cùng dữ liệu (sinh tất định từ `seed 42`) và cùng bản cài, nhóm xây dựng build `benchmark` (kế thừa `release`, hỗ trợ tắt R8 riêng) cùng tám công tắc `PerfFlags` (truy vấn SQL, FTS4, tổng hợp SQL, Paging 3, Khởi động, Chụp ảnh, Vị trí khi chụp, Bấm Lưu) bật/tắt trên màn **"BillLocket Perf"**, có nút **"Tất cả CŨ" / "Tất cả MỚI"** và toast hiện thời gian. Demo vì vậy chỉ cần **một** bản cài; riêng R8 và Baseline Profile là thuộc tính lúc build nên không gạt được. Việc đo dùng `PerfTrace` (kèm `ReportDrawnWhen` đo TTFD), `PerfMemory` (native heap), Macrobenchmark (emulator), `am start -W` (khởi động máy thật), `RepositoryQueryTimingTest` (S8: 2 làm nóng + 7 đo) và các test kiểm chứng tương đương kết quả (`PageParityTest`, `CalendarFlowTest`, `FlowEmissionTest`, `CaptureOptimizedFlowTest`).

### 3.2. Dùng app nhiều năm vẫn nhanh

Với mật độ ~280 giao dịch/tháng, yếu tố tăng theo thời gian là số năm lịch sử.

#### 3.2.1. SQL có giới hạn, keyset và Paging 3

- **Vấn đề:** `page()` nạp toàn bộ bảng kèm ảnh vào RAM rồi lọc, sắp xếp bằng Kotlin và cắt cứng 200 dòng ở màn Tìm kiếm (H1); dùng `PagingSource` mặc định của Room lại dựa trên `OFFSET`, chậm dần khi cuộn sâu (2.4).
- **Giải pháp:** `TransactionPageQuery.kt` sinh SQL động, dùng chỉ mục `(deleted_at, local_date_epoch_day)` khi lọc theo ngày, hoặc viết `+deleted_at` để SQLite đi theo `(occurred_at, id)` và dừng ngay ở `LIMIT k + 1` với điều kiện keyset. Nhóm tự viết `TransactionPagingSource` theo con trỏ keyset trên Paging `3.3.6` (trang 50 dòng, giữ nguyên Compose BOM của dự án).

*Đoạn mã 3.1: Chọn chỉ mục và keyset trong `TransactionPageQuery.kt` (rút gọn)*
```kotlin
where += if (range != null) listOf("t.deleted_at IS NULL", "t.local_date_epoch_day BETWEEN ? AND ?")
         else listOf("+t.deleted_at IS NULL") // tránh chọn nhầm index deleted_at
page.before?.let { c ->
    where += "(t.occurred_at < ? OR (t.occurred_at = ? AND t.id < ?))"
    args += listOf(c.epochMillis, c.epochMillis, c.id)
} // ORDER BY t.occurred_at DESC, t.id DESC LIMIT (limit + 1)
```

- **Hiệu quả:** `repo.page(all, 50)` giảm >99% và giữ phẳng theo $N$ trên cả emulator lẫn máy thật (Bảng 4.4, 4.5); Paging keyset giữ phẳng từ trang 1 đến trang 40 (33,1 → 20,2 ms ở 50k trên emulator). `PageParityTest` xác nhận kết quả trùng bản cũ.

#### 3.2.2. FTS4 tìm tiếng Việt không dấu

- **Vấn đề:** Tìm ghi chú bằng `String.contains()` quét $O(N)$ (H2); dùng `LIKE` vẫn quét cả bảng với từ khóa hiếm và "ca phe" không khớp "Cà phê".
- **Giải pháp:** `SearchText.kt` chuẩn hóa văn bản (chữ thường, `đ → d`, tách NFD bỏ dấu) cả khi ghi vào bảng FTS4 `transaction_search` lẫn khi truy vấn tiền tố (`ca* phe*`), giữ nguyên ghi chú gốc ở bảng chính và lập lại chỉ mục qua migration DB 1 → 2.

*Đoạn mã 3.2: Chuẩn hóa tiếng Việt không dấu trong `SearchText.kt`*
```kotlin
fun normalize(text: String?): String {
    if (text.isNullOrBlank()) return ""
    val stripped = combiningMarks.replace(Normalizer.normalize(text.lowercase().replace('đ', 'd'), Normalizer.Form.NFD), "")
    return separators.replace(stripped, " ").trim()
}
fun matchQuery(query: String?) = normalize(query).split(' ').filter { it.isNotEmpty() }.takeIf { it.isNotEmpty() }?.joinToString(" ") { "$it*" }
```

- **Hiệu quả:** Tìm từ không tồn tại giảm >99% so với bản cũ và giảm mạnh so với `LIKE` trên cả emulator lẫn máy thật (Bảng 4.4, 4.5); gõ không dấu tìm đúng bản ghi có dấu.

#### 3.2.3. Truy vấn Widget và Bản đồ

- **Vấn đề:** Truy vấn ứng viên widget sắp xếp tạm cả bảng ảnh trước khi `LIMIT 15`, nhánh dự phòng nạp giao dịch từ năm 1970, còn widget và Bản đồ quan sát rộng và tải lại toàn bộ sau mỗi lần ghi (H4–H5, H7).
- **Giải pháp:** `Daos.kt` dùng `CROSS JOIN` + `+deleted_at` để đi theo chỉ mục `(occurred_at, id)` và dừng ở `LIMIT`, kết hợp truy vấn kích hoạt nhẹ `MAX(rowid)` rồi mới lấy `LIMIT 1`. Bản đồ lọc `latitude IS NOT NULL` trong SQL và cache tên danh mục qua `Flow` có `distinctUntilChanged()`.

- **Hiệu quả:** Widget giảm >99,5% trên cả emulator và máy thật (Bảng 4.4, 4.5); `FlowEmissionTest` xác nhận kết quả tương đương.

#### 3.2.4. Bằng chứng `EXPLAIN QUERY PLAN` và thí nghiệm N7

`QueryPlanTest` ghi kế hoạch thực thi từ SQLite ở 10k (Bảng 3.1) và đo riêng chi phí subquery lấy ảnh đại diện (N7) ở 10k và 50k.

| Truy vấn | Kế hoạch thực thi | Đánh giá |
| --- | --- | --- |
| `listActive` (trước) | `SEARCH ... USING INDEX (deleted_at=?)` → `USE TEMP B-TREE FOR ORDER BY` | Chọn nhầm index, đọc cả bảng rồi sắp xếp tạm |
| `page` mới, kể cả trang keyset thứ 2 | `SCAN t USING INDEX index_transactions_occurred_at_id` + subquery `SEARCH i USING INDEX (transaction_id=?)` | Đi đúng thứ tự, dừng ở `LIMIT`, **hết TEMP B-TREE** |
| Widget cũ / mới | Cũ: kết và sắp xếp cả bảng ảnh. Mới: `SEARCH t USING INDEX ... (occurred_at<?)` | Mới dừng sớm, không sắp xếp toàn bảng |

*Bảng 3.1. Kế hoạch thực thi truy vấn tiêu biểu trước và sau tối ưu*

EQP xác nhận các truy vấn chính đi theo chỉ mục. Subquery ảnh đại diện chỉ cộng thêm **1,25–4,00 ms** ở 50k nên nhóm **không** tạo cột tính sẵn (kết quả âm có đo), tránh migration và rủi ro đồng bộ khi sửa ảnh.

#### 3.2.5. Tổng hợp lịch tháng bằng SQL và `distinctUntilChanged`

- **Vấn đề:** Lịch tháng nạp toàn bộ giao dịch kèm ảnh của tháng rồi cộng tổng bằng Kotlin (H6), và phát lại thừa mỗi khi ghi vào tháng khác.
- **Giải pháp:** `Daos.kt` đẩy tổng hợp xuống SQL (`SUM/COUNT ... GROUP BY local_date_epoch_day`), chiếu riêng ảnh đại diện, ghép `Flow` kèm `distinctUntilChanged()` và đếm số lần phát bằng `PerfCounters`.

- **Hiệu quả:** `observeCalendar` giảm rõ trên tháng dày (Bảng 4.4, 4.5); sau 1 lần ghi ngoài phạm vi, cả 4 luồng (lịch, widget, bản đồ, thống kê) giảm từ 1 xuống **0** lần phát thừa (5 lần ghi tháng khác: lịch giảm 5 → 0).

#### 3.2.6. Ổn định Compose (N4)

Compose Compiler Reports cho thấy Kotlin 2.0.21 đã bật Strong Skipping mặc định (**143/143** composable có tên đều skippable sẵn), nên gắn `@Immutable` hàng loạt không cần thiết (kết quả âm có đo). Nhóm chỉ tinh gọn `HomeExperience.kt`: truyền `selected: Boolean` thay cho ngày đang chọn (chỉ 2/42 ô lịch đổi tham số), bọc `remember` cho dữ liệu dẫn xuất và truyền trường hẹp thay cho cả `HomeState`.

### 3.3. Mở app và bấm Lưu không phải chờ

Ở đợt 1, chỉ **R8** tạo khác biệt khởi động đo được trên máy thật (Bảng 4.7). Mục 3.3.5–3.3.6 là đợt 2, số đo ở Bảng 4.9.

#### 3.3.1. R8: thu gọn và tối ưu mã

- **Vấn đề:** AGP mặc định `isMinifyEnabled = false` cho bản phát hành nên R8 không tự chạy; app mang 4 tệp DEX (~54,9 MB, 214.614 tham chiếu method), khiến ART nạp và xác minh nhiều lớp hơn khi khởi động lạnh.
- **Giải pháp:** R8 phân tích **bytecode** từ điểm vào (manifest và luật `-keep`), loại bỏ mã không tới được của cả thư viện bên thứ ba rồi inline và đổi tên. Nhóm bật R8 cùng thu gọn tài nguyên trong `app/build.gradle.kts`, viết luật `-keep` tối giản cho phần dùng reflection (Room, WorkManager, Glance) và kiểm thử lại bản đã thu gọn.
- **Hiệu quả:** R8 giảm TTFD lạnh **26%** và TTID **18%** trên máy thật (Bảng 4.7, khoảng min–max không chồng). Số phụ: APK giảm 21,7% (Bảng 4.4), DEX từ 4 xuống **1 tệp** (−88,9%), tham chiếu method 214.614 → 36.890, số lớp 39.124 → 8.098. Đây là câu trả lời cho câu hỏi giảng viên đặt với Nhóm 3: AGP không tự bật R8, và bật R8 giúp app mở nhanh hơn rõ rệt chứ không chỉ giảm dung lượng.

#### 3.3.2. Khởi tạo trì hoãn sao lưu

- **Vấn đề & Giải pháp:** `AndroidPortableBackup` chạy I/O quét thư mục khôi phục đồng bộ trong `MainApplication.onCreate`. Nhóm chuyển sang `dagger.Lazy<AndroidPortableBackup>` và chỉ khởi tạo khi thật sự tồn tại thư mục `import-*` dở dang (giữ chạy đồng bộ khi cần khôi phục để tránh xung đột thư mục ảnh với Home).

- **Hiệu quả:** Không có khác biệt đo được trên máy thật (Bảng 4.7, min–max trùng nhau). Nhóm giữ sửa đổi vì tránh I/O trên luồng chính nhưng không tính là đóng góp có số (nguyên nhân còn lại xem 3.3.6).

#### 3.3.3. Đo độ trễ lưu giao dịch theo quy mô dữ liệu

- **Vấn đề & Giải pháp:** Sau khi lưu giao dịch, mọi `Flow` theo dõi bảng đều chạy lại — đúng mẫu lỗi Cashew #1090 [16]. Nhóm bổ sung phép đo `save.create` (chỉ ghi) và `save.createAndRefresh` (ghi rồi đọc lại lịch tháng, danh sách hôm nay và ảnh widget) trong `RepositoryQueryTimingTest` ở cả hai chế độ cũ/mới theo $N$.

- **Hiệu quả:** Thao tác ghi thuần gần như không đổi theo $N$, còn phần tính lại sau khi ghi giảm **99,2%** ở 50k và đạt KPI ≤ 100 ms ở cả 4 mức (Bảng 4.6).

#### 3.3.4. Baseline Profile

Nhóm tích hợp `profileinstaller` và plugin Baseline Profile `1.4.1` (bản 1.5.0 xung đột KSP trên Windows), sinh profile 23.614 dòng đi qua hành trình khởi động, cuộn Home, tìm kiếm và Thống kê (`includeInStartupProfile`), đóng gói vào bản phát hành. Tuy nhiên trên máy đo ColorOS, hệ thống giữ trạng thái `verify` (`reason=install-dm`) và chặn biên dịch thủ công nên profile **không được áp dụng** (Bảng 4.7); đây là hạn chế của ROM, không phải kết luận về Baseline Profile nói chung.

#### 3.3.5. Bấm Lưu không chờ widget và ngân sách (đợt 2)

- **Vấn đề (CŨ):** có widget trên màn hình chính thì bấm Lưu xong vẫn phải đợi mới sang màn chi tiết. Sáu use case giao dịch `await widget.requestRefresh()`: bốn widget Glance `updateAll` tuần tự (truy vấn, giải mã ảnh). `EvaluateBudgetThresholds` chạy `budgetProgress` hai lần và ba lần `COUNT` cả khi tháng không có ngân sách; `promote()` băm SHA-256 ảnh lần thứ hai. S10 (Bảng 4.6) chỉ đo ở Repository nên không thấy phần chờ này.
- **Cách xử lý:** `WidgetRefreshScheduler` và `BudgetThresholdScheduler` chạy trên scope cấp ứng dụng (`SupervisorJob`, `CoroutineExceptionHandler` ghi log) [43], gộp yêu cầu trong 300 ms mà không mất lần cập nhật cuối, vẫn chạy khi đã rời màn [42], [44]. Tháng không có ngân sách thì thoát sớm; `promote()` chỉ so kích thước tệp.
- **Demo:** công tắc **"Bấm Lưu"**, đặt sẵn 3–4 widget BillLocket (không có widget thì CŨ cũng nhanh).

#### 3.3.6. Khởi động lạnh: bỏ việc lặp lại mỗi lần mở (đợt 2)

- **Vì sao A2a → A2 không giảm TTFD:** đợt 1 chỉ trì hoãn sao lưu, việc gần như rỗng khi không có lần nhập dở. Hai việc chạy ở **mọi** lần mở vẫn còn nguyên.
- **Vấn đề (CŨ):** `DatabaseInitializer.onOpen` chạy lại 14 `CREATE TRIGGER IF NOT EXISTS` và 46 `INSERT OR IGNORE` (60 lệnh, ngoài transaction); WorkManager khởi tạo và lên lịch đồng bộ trên luồng chính trong `Application.onCreate`.
- **Cách xử lý:** đánh dấu đã khởi tạo bằng `PRAGMA application_id` [46] theo (phiên bản khởi tạo, phiên bản DB), kèm kiểm tra nhẹ trigger, tài khoản và 45 danh mục. Thiếu dữ liệu, sau migration hoặc sau nhập backup thì chạy lại trong **một transaction** [47]; các lần mở khác chạy 0 lệnh. WorkManager khởi tạo theo yêu cầu (`Configuration.Provider`, gỡ `WorkManagerInitializer`) [45] và lên lịch trên `Dispatchers.IO` sau khung hình đầu (`onActivityResumed` + `Choreographer.postFrameCallback`, dự phòng 2 s) [1].
- **Lưu ý khi đọc số:** để một APK đo được cả hai chế độ, việc gỡ `WorkManagerInitializer` áp dụng cho cả hai. Ở CŨ, WorkManager được khởi tạo trên luồng chính trong `onCreate`, nên số `lên lịch WorkManager` CŨ gồm cả khởi tạo; tổng thời gian chặn luồng chính tương đương bản trước.
- **Demo:** công tắc **"Khởi động"**, buộc dừng app rồi mở lại. Lần mở đầu ở MỚI có thể còn chạy đủ lệnh để đóng dấu, đọc số từ lần thứ hai.

### 3.4. Tối ưu trải nghiệm người dùng khi chụp hóa đơn

Từ phát hiện ban đầu về chuẩn hóa ảnh 16 MP (nhánh `perf/tt-capture`), nhóm đã **gộp toàn bộ bản sửa vào nhánh chính** cùng pipeline chụp không chặn, sửa lỗi mất vị trí và gắn bù vị trí theo phiên, điều khiển bằng công tắc **"Chụp ảnh: CŨ/MỚI"** (`PerfFlags.captureOptimized`) trên cùng APK `benchmark`. Nhóm tách rõ một **lỗi chức năng** (3.4.1) khỏi ba **tối ưu trải nghiệm và hiệu năng** (3.4.2–3.4.4); số đo đợt 1 nằm ở Bảng 4.8. Mục 3.4.5–3.4.12 là đợt 2; từ đợt này phần vị trí tách sang công tắc riêng **"Vị trí khi chụp"**.

#### 3.4.1. Sửa lỗi hộp thoại hỏi vị trí và thêm chip "Vị trí bật/tắt"

- **Vấn đề & Giải pháp:** Chạm ra ngoài hộp thoại xin tự gắn vị trí (hoặc chọn "Không, vẫn chụp" một lần) làm app lưu trạng thái TẮT vĩnh viễn, trong khi màn chụp không có chỗ bật lại nên mọi ảnh sau đó đều hiện *"Chưa có vị trí"*. Nhóm tách thao tác chạm ra ngoài để chỉ đóng hộp thoại và thêm chip **"Vị trí bật/tắt"** ngay thanh trên màn chụp (`CaptureExperience.kt`, `CaptureViewModel.kt`).
- **Công cụ đo và kết quả:** unit test và log `PerfStats` trên RMX3370: bật/tắt lại được ngay; điều kiện thường (trong nhà, Wi-Fi) cả CŨ và MỚI gắn vị trí **100%** (Bảng 4.8).

#### 3.4.2. Pipeline chụp không chặn: mở khóa nút chụp ở `onCaptureStarted`

- **Vấn đề & Giải pháp:** Chế độ cũ khóa nút chụp suốt lúc CameraX ghi tệp tạm và chuẩn hóa ảnh 16 MP (trung vị > 1 s, vượt ngưỡng Nielsen [23] và Doherty [25]). Chế độ mới lắng nghe callback `onCaptureStarted()` của CameraX để mở khóa nút chụp ngay khi phần cứng chốt phơi sáng, hiện ô chờ trên dải ảnh nháp và đưa ghi tệp + chuẩn hóa chạy nối tiếp ở nền qua `Mutex` (tối đa một ảnh xử lý cùng lúc để không cộng dồn RAM). Bấm "Tiếp tục" chỉ đợi khi còn ảnh nền chưa xong; hủy nháp sẽ hủy tác vụ nền và xóa tệp tạm.

*Đoạn mã 3.3: Mở khóa nút chụp sớm và chuẩn hóa tuần tự ở nền trong `CaptureViewModel.kt` (rút gọn)*
```kotlin
private fun releaseShutter(staged: StagedMedia) {
    if (!releasedShutters.add(staged.imageId.value)) return
    _state.update { it.copy(isProcessing = false, pendingImageCount = it.pendingImageCount + 1) }; recordShot()
}
private fun normalizeInBackground(staged: StagedMedia, attach: Boolean) = viewModelScope.launch {
    try { normalizeMutex.withLock { normalizeAndAddNow(staged, attach) } }
    finally { _state.update { it.copy(pendingImageCount = (it.pendingImageCount - 1).coerceAtLeast(0)) } }
}
```

- **Công cụ đo và kết quả:** `perf-capture-ux.ps1` (5 lượt × 5 lần bấm cách 300 ms): `chụp→sẵn sàng` giảm **≈ 65%** (đạt KPI ≤ 1 s), lưu được nhiều tấm hơn ở cả 5/5 lượt (Bảng 4.8). Đợt 1 chưa thử `CAPTURE_MODE_ZERO_SHUTTER_LAG` [26] (quyết định ở 3.4.6).

#### 3.4.3. Chuẩn hóa ảnh 16 MP: giải mã gần kích thước đích và xoay sau thu nhỏ (B2 + B3)

- **Vấn đề & Giải pháp:** Nhánh cũ của `AndroidMediaStore.normalize()` giải mã nguyên ảnh 16 MP (≈ 60,75 MiB theo (2.7)) rồi xoay EXIF tạo bản sao thứ hai trước khi thu nhỏ về 2.560 px. Bản sửa B2 + B3 (đã gộp từ `perf/tt-capture`) dùng `ImageDecoder.setTargetSize` [35] trên API 28+ (giữ dự phòng `BitmapFactory` cho API 26–27) để giải mã thẳng gần kích thước đích rồi mới xoay EXIF, chạy nền sau `Mutex`.
- **Công cụ đo và kết quả:** `PerfMemory.measureNative` (lấy mẫu 5 ms): thời gian giảm **≈ 31%**, đỉnh native heap giảm **≈ 21%** (Bảng 4.8); mức giảm RAM thấp hơn lý thuyết (2.7) vì phép đo gồm cả vùng đệm ngoài Bitmap.

#### 3.4.4. Gắn vị trí theo phiên chụp, thử lại và gắn bù khi vị trí đến muộn

- **Vấn đề & Giải pháp:** Khi dịch vụ vị trí tạm tắt hoặc tín hiệu trong nhà đến trễ, chế độ cũ bỏ cuộc ngay và nhớ lỗi 30 s. Chế độ mới lưu tọa độ hợp lệ của phiên chụp trong **5 phút** để tái dùng cho các hóa đơn cùng cửa hàng (không lấy vị trí cũ nhiều ngày); ảnh chưa có tọa độ được coroutine nền thử lại tối đa **8 lần × 3 s** và tự động gắn bù ngay khi có tín hiệu mà không chặn chụp tiếp. Đợt 2 rút thời gian giữ còn **45 s** và thêm bước kiểm chứng (3.4.8).
- **Công cụ đo và kết quả:** `perf-capture-late-location.ps1` (tắt vị trí, chụp 2 tấm, bật lại sau 8 s): CŨ **0/2**, MỚI **2/2 ảnh** (Bảng 4.8).

#### 3.4.5. Đợt 2: từ "chụp 2 tấm" đến sáu tình huống thật

Rà soát các tình huống biên của luồng chụp chọn ra sáu tình huống người dùng gặp thật. Case 1 và 6 dùng công tắc **"Chụp ảnh"**; case 2–5 dùng **"Vị trí khi chụp"**. Khi đo một công tắc, công tắc còn lại được ghim ở MỚI. Lưu ý: **"CŨ" của "Vị trí khi chụp" là hành vi trước cả đợt chụp 1** (chưa có vị trí theo phiên, chưa gắn bù, nhớ lỗi 30 s), không phải bản đợt 1. Số trước/sau của cả sáu case nằm ở Bảng 4.9.

#### 3.4.6. Case 1: chụp liền 10 hóa đơn

- **Vấn đề (CŨ):** bấm nhanh bị nuốt, dải ảnh không tự cuộn. Nút khóa suốt lúc ghi tệp và chuẩn hóa từng ảnh; camera chụp 4608 × 3456 dù ảnh lưu chỉ cần cạnh dài 2560 px.
- **Cách xử lý:** mở nút ở `onCaptureStarted` [48], chuẩn hóa tuần tự ở nền; ô chờ đặt cuối dải và tự cuộn, nút "Tiếp tục" có vòng xoay khi còn chờ. `ResolutionSelector` chọn kích thước 4:3 nhỏ nhất có cạnh dài ≥ 2560 px và tắt use case `IMAGE_ANALYSIS` thừa [36]; `ImageDecoder.setTargetSize` cho mọi định dạng [35]. **Không** bật Zero Shutter Lag: đổi capture mode làm CameraX bind lại (ngược với case 6) và API còn thử nghiệm [26].
- **Cách đo:** `chụp 10 ảnh: tổng` là lúc bấm xong tấm thứ 10; `xử lý xong` là lúc không còn ảnh chờ (cùng mốc ở hai chế độ).

#### 3.4.7. Case 2: trong nhà, GPS yếu

- **Vấn đề (CŨ):** ảnh rất lâu mới có vị trí hoặc "Chưa có vị trí". App hỏi fused, GPS, network cùng lúc nhưng `awaitAll` nên luôn đợi GPS hết 12 s dù nguồn mạng đã trả; ViewModel cũng hết hạn ở 12 s nên hay mất kết quả.
- **Cách xử lý:** đua nguồn (`raceForFix`): fix sai số ≤ 50 m trả ngay; fix kém hơn mở cửa sổ 1,5 s chờ fix tốt hơn; trả xong gỡ mọi listener để tắt GPS [38]. Hạn lấy fix 10 s, ngắn hơn hạn 15 s của ViewModel; chưa nguồn nào trả thì thử tiếp ở nền.

#### 3.4.8. Case 3: đổi chỗ đột ngột

- **Vấn đề (CŨ):** chụp ở quán B nhưng ảnh ghim tọa độ quán A. Cache chọn fix **chính xác nhất** bất kể cũ mới (tới 10 phút) và dùng lại fix làm nóng trong 30 s.
- **Cách xử lý:** chọn theo **độ mới** (theo heuristic `isBetterLocation` [37], cửa sổ 15 s), tính tuổi theo lúc máy đo thật; giữ fix theo phiên 45 s. Ảnh gắn tạm fix cũ hơn 5 s được kiểm chứng nền (một yêu cầu chung cho cả loạt). Chỉ sửa khi lệch hơn max(100 m, tổng sai số) **và** fix mới không kém rõ rệt (≤ max(2 × sai số cũ, 100 m)), để người đứng yên không bị kéo sang fix mạng kém. Ảnh được sửa hiện "Đã cập nhật vị trí".

#### 3.4.9. Case 4: chỉ cấp "vị trí gần đúng"

- **Vấn đề (CŨ):** không ảnh nào có vị trí. App vẫn gọi `GPS_PROVIDER` khi thiếu quyền chính xác, `SecurityException` hủy luôn fused và network; ngưỡng 500 m loại fix gần đúng (~2 km).
- **Cách xử lý:** thiếu `ACCESS_FINE_LOCATION` thì bỏ GPS, nhận fix tới 3.000 m, lưu sai số vào cột `accuracy_meters`, hiện "Vị trí ước tính (±2 km)" khi sai số > 500 m, không thử lại khi lỗi quyền [39].

#### 3.4.10. Case 5: tắt định vị, chụp, rồi bật lại

- **Vấn đề (CŨ):** bật lại định vị, ảnh vẫn không có vị trí vì lỗi đầu tiên bị nhớ 30 s và không có gắn bù.
- **Cách xử lý:** khi còn ảnh chờ, nghe `PROVIDERS_CHANGED_ACTION` / `MODE_CHANGED_ACTION`, bật định vị là lấy fix và gắn bù. Sau 8 lần thử nhanh, ảnh chuyển "Chưa có vị trí · Chạm để thử lại" nhưng vẫn chờ (30 s/lần, tối đa 10 phút khi còn ở màn chụp); quay lại app thì kiểm tra lại quyền.

#### 3.4.11. Case 6: mở màn chụp

- **Vấn đề (CŨ):** khung ngắm hiện chậm. `DisposableEffect` dùng `state.permission` làm key; trạng thái đổi `UNKNOWN → GRANTED` ở khung hình thứ hai nên CameraX unbind rồi bind lần hai.
- **Cách xử lý:** key theo Boolean `hasCameraPermission` nên chỉ bind một lần [40]. Đo từ lúc mở màn tới `PreviewView.StreamState.STREAMING` đầu tiên [41], kèm số lần bind.

#### 3.4.12. Sửa lỗi đi kèm (không có công tắc)

Áp dụng cho cả CŨ và MỚI nên không tính vào số cải thiện: khóa đổi camera/flash khi còn ảnh đang chụp (trước đây mất ảnh); `OutOfMemoryError` khi xử lý ảnh trả lỗi "Ảnh không hợp lệ hoặc quá lớn" thay vì crash; không còn rò số đo khi chuẩn hóa lỗi.

### 3.5. Tổng hợp các kỹ thuật

| Việc | Kỹ thuật | Giải pháp chính | Kết quả |
| --- | --- | --- | --- |
| Hạ tầng | `PerfFlags`, trace, `benchmark` | 8 cờ trên một APK; S8, Macrobenchmark, script | Dùng cho mọi phép đo |
| Nhiều năm vẫn nhanh | SQL, keyset, Paging 3 | `+deleted_at`, `LIMIT k+1`, `PagingSource` tự viết | Bảng 4.5 |
| Nhiều năm vẫn nhanh | FTS4 không dấu | Chuẩn hóa NFD + `đ → d`, `MATCH` tiền tố | Bảng 4.5 |
| Nhiều năm vẫn nhanh | Widget, Bản đồ, lịch tháng | `CROSS JOIN` + `LIMIT`, `GROUP BY`, `distinctUntilChanged` | Bảng 4.5 |
| Nhiều năm vẫn nhanh | EQP, N7, N4 | Bằng chứng kế hoạch truy vấn; bỏ cột tính sẵn, bỏ `@Immutable` hàng loạt | Kết quả âm có đo |
| Mở app, bấm Lưu | R8 | Bật R8, luật `-keep` tối giản | TTFD −26% |
| Mở app, bấm Lưu | Đo độ trễ lưu theo $N$ | `save.create`, `save.createAndRefresh` | −99,2% ở 50k |
| Mở app, bấm Lưu | Khởi tạo trì hoãn, Baseline Profile | `dagger.Lazy`; sinh profile | Không đổi đo được; ColorOS không áp dụng |
| Mở app, bấm Lưu (đợt 2) | Lưu không chờ widget; khởi tạo một lần | Scope ứng dụng, debounce; `application_id`, WorkManager on-demand | Bảng 4.9 |
| Chụp hóa đơn (đợt 1) | Sửa lỗi hộp thoại vị trí | Tách đóng hộp thoại, chip "Vị trí bật/tắt" | 100% ở điều kiện thường |
| Chụp hóa đơn (đợt 1) | Pipeline không chặn, B2+B3, gắn bù | `onCaptureStarted`, `Mutex`, `ImageDecoder`, vị trí phiên | −65% chờ; 0/2 → 2/2 |
| Chụp hóa đơn (đợt 2) | Sáu tình huống thật | `ResolutionSelector`, đua nguồn, ưu tiên fix mới, vị trí gần đúng, nghe bật định vị, bind một lần | Bảng 4.9 |

*Bảng 3.2. Tổng hợp các kỹ thuật tối ưu trên BillLocket*

---

## CHƯƠNG 4: THỰC NGHIỆM VÀ ĐÁNH GIÁ

### 4.1. Môi trường thử nghiệm

| Thông số | Emulator (số sơ bộ) | Thiết bị thật (số chính thức) |
| --- | --- | --- |
| Thiết bị | AVD `Pixel_8_Pro`, x86_64 | realme RMX3370 |
| SoC | 4 vCPU x86_64, GPU giả lập | Qualcomm Snapdragon 870 |
| RAM | 2–4 GB | 8 GB |
| Hệ điều hành | Android 14 (API 34) và API 37 | Android 13 |
| Màn hình | 60 Hz | 120 Hz (ngân sách 8,3 ms/khung) |
| Ảnh camera ghi ra | — | 4608 × 3456 (16 MP) |
| Giá trị | So sánh tương đối, xu hướng theo $N$ | Số chính thức |

*Bảng 4.1. Môi trường thử nghiệm*

### 4.2. Bộ dữ liệu thử nghiệm

Không có số liệu công khai cho Việt Nam về số khoản chi mỗi ngày; số gần nhất là khảo sát Atlanta Fed 2024 (Mỹ), khoảng 48 lần thanh toán mỗi người mỗi tháng [24]. Người ghi chép kỹ ghi cả khoản nhỏ (gửi xe, cà phê) nên có thể lên 8–10 khoản/ngày. Bộ dữ liệu giữ mật độ ~280 giao dịch/tháng và chỉ kéo dài số năm. Dữ liệu sinh tất định (seed 42): 85% chi, 15% thu; 80% có ghi chú tiếng Việt; ~30% có 1–3 ảnh 1080 × 1440 px (hard link từ 12 ảnh mẫu); nửa số ảnh có tọa độ.

| Bộ | Giao dịch | Thời gian | Giao dịch/tháng | Giao dịch/ngày | Hồ sơ người dùng | Số ảnh |
| --- | --- | --- | --- | --- | --- | --- |
| D1 | 1.000 | 12 tháng | ~83 | ~2,7 | Phổ thông, năm đầu | 618 |
| D2 | 10.000 | 36 tháng | ~278 | ~9,1 | Ghi chép kỹ, 3 năm | 6.151 |
| D2b | 20.000 | 72 tháng | ~278 | ~9,1 | Ghi chép kỹ, 6 năm (mốc đo máy thật, demo) | ~12.000 (ước tính) |
| D3 | 50.000 | 179 tháng | ~279 | ~9,2 | ~15 năm: **giới hạn trên**, chỉ để thấy xu hướng | ~30.000 (ước tính) |

*Bảng 4.2. Bộ dữ liệu thử nghiệm*

**Lưu ý:** số emulator trong mục 4.4 đo với D3 cũ (50.000 giao dịch trong 60 tháng, ~833 giao dịch/tháng, 29.867 ảnh). Các phép đo chỉ phụ thuộc tổng $N$ (`page(all)`, tìm kiếm, widget) vẫn dùng được; các phép đo theo tháng ở D3 cũ đang đo trên một tháng dày bất thường.

### 4.3. Công cụ đo và quy trình

| Chỉ số | Kịch bản | Công cụ | Build |
| --- | --- | --- | --- |
| TTID, TTFD lạnh | S1, S2 | Emulator: Macrobenchmark; máy thật: `am start -W` (TTID) và log "Fully drawn" (TTFD) | `benchmark` |
| Frame CPU P90 khi cuộn | S3 | Macrobenchmark `FrameTimingMetric` (chỉ emulator) | `benchmark` |
| Thời gian tìm kiếm, thống kê, bản đồ, widget | S4–S7 | `TraceSectionMetric` trên các đoạn `perf.*` | `benchmark` |
| Heap đỉnh | S3–S6 | `MemoryUsageMetric`, `dumpsys meminfo` | `benchmark` |
| Truy vấn DAO/Repository thuần | S8 | `RepositoryQueryTimingTest` (2 làm nóng + 7 lần đo) | `debug` |
| Kích thước APK, DEX | S9 | `apkanalyzer` | `release` |
| Độ trễ lưu giao dịch | S10 | `save.create`, `save.createAndRefresh` | `debug` |
| Trải nghiệm chụp hóa đơn (chụp→sẵn sàng, chuẩn hóa, native heap, vị trí đến muộn) | S11 | `tools/perf-capture-ux.ps1`, `tools/perf-capture-late-location.ps1`, `PerfStats`, `PerfMemory.measureNative` (lấy mẫu 5 ms) | `benchmark` |
| Kế hoạch truy vấn, số lần phát lại `Flow` | — | `EXPLAIN QUERY PLAN`, `PerfCounters` | `debug` |
| Chụp liền 10 ảnh, mở màn chụp | S12 | `perf-capture-ux.ps1`, `perf-camera-open.ps1` | `benchmark` |
| Vị trí: GPS yếu, đổi chỗ, gần đúng, tắt/bật | S13 | `perf-location-indoor/move/coarse.ps1`, `perf-capture-late-location.ps1` | `benchmark` |
| Bấm Lưu khi có widget | S14 | `perf-save.ps1` | `benchmark` |
| `db.onOpen`, WorkManager, TTID/TTFD (đợt 2) | S15 | `perf-startup-amstart.ps1` | `benchmark` |

*Bảng 4.3. Công cụ đo cho từng chỉ số*

Quy trình đo: trên máy thật giữ pin > 50%, đóng app nền, cài sạch trước mỗi bước; khởi động lạnh ở D2b đo 10 lần, bỏ lần đầu (n = 9) qua năm cấu hình lũy tiến (**A0** gốc không R8, tắt `PerfFlags`, khởi tạo đồng bộ; **A1** + tối ưu dữ liệu; **A2a** + R8; **A2** + khởi tạo trì hoãn; **A3** + Baseline Profile). Công thức % thay đổi $= (\text{sau} - \text{trước}) / \text{trước} \times 100\%$ (âm là giảm).

### 4.4. Kết quả sơ bộ trên emulator

| Việc | Phép đo (emulator) | Mức dữ liệu | Trước | Sau | % thay đổi |
| --- | --- | --- | --- | --- | --- |
| Nhiều năm vẫn nhanh | `repo.page(all, 50)` (ms) | 50k | 5.120,86 | 8,47 | −99,8% |
| Nhiều năm vẫn nhanh | Tìm từ không tồn tại (ms): cũ / `LIKE` → FTS4 | 50k | 5.135,65 / 42,19 | 7,19 | −99,9% / −83,0% |
| Nhiều năm vẫn nhanh | Widget: ứng viên ảnh (ms) | 50k | 95,16 | 0,50 | −99,5% |
| Nhiều năm vẫn nhanh | Widget: nhánh dự phòng (ms) | 50k | 4.133,20 | 0,58 | −99,99% |
| Nhiều năm vẫn nhanh | Lịch tháng `observeCalendar` (ms) | 50k (tháng dày) | 28,35 | 7,39 | −73,9% |
| Nhiều năm vẫn nhanh | Tìm kiếm trên giao diện `perf.page` (ms), R0 → R1 | D1 | 77 | 17 | −78% |
| Nhiều năm vẫn nhanh | Heap đỉnh khi tìm kiếm (MB), R0 → R1 | D1 | 47,2 | 22,4 | −52,5% |
| Mở app | TTFD khởi động lạnh (ms), R0 → R1 | D1 | 2.432 | 1.735 | −28,7% |
| Mở app | APK `release` (B), trước/sau R8 | — | 62.909.655 | 49.254.086 | −21,7% |

*Bảng 4.4. Kết quả chính trên emulator (trung vị)*

R0 là bản gốc, R1 bật cả ba nhóm tối ưu dữ liệu. Số khởi động trên emulator chỉ có 2–5 lần hợp lệ và khoảng min–max chồng lấn, nên kết luận về khởi động lấy từ máy thật (mục 4.5.3). Frame time trên emulator đi qua GPU giả lập nên chỉ để tham khảo.

<div align="center">
<img src="hinh/do-thi-page-theo-n.png" width="600" alt="Thời gian page theo số giao dịch" />
</div>

*Hình 4.1. Thời gian `repo.page(all, 50)` theo số giao dịch: bản cũ tăng theo N, bản mới gần như phẳng (emulator)*

<div align="center">
<img src="hinh/do-thi-paging-theo-trang.png" width="600" alt="Thời gian tải mỗi trang theo độ sâu trang" />
</div>

*Hình 4.2. Thời gian tải mỗi trang của Tìm kiếm với keyset theo độ sâu trang (emulator)*

<div align="center">
<img src="hinh/do-thi-bang-b-tim-kiem.png" width="620" alt="Thời gian tìm kiếm và heap qua các bước tối ưu" />
</div>

*Hình 4.3. Thời gian tìm kiếm và heap đỉnh qua các bước tối ưu R0–R4 (emulator, D1)*

### 4.5. Kết quả trên thiết bị thật theo việc người dùng làm

Phép đo truy vấn S8 đã chạy trên realme RMX3370 (Snapdragon 870, 8 GB, Android 13) ở 1k / 10k / 20k / 50k giao dịch. Mỗi số là trung vị của 7 lần đo sau 2 lần làm nóng, trên bản build debug và cơ sở dữ liệu trong bộ nhớ. Vì vậy số này chỉ dùng để so tương đối giữa bản cũ và bản mới; thời gian tuyệt đối trên bản release sẽ thấp hơn. Khởi động lạnh và chụp ảnh đo trên bản build benchmark (release, không debuggable).

<div align="center">
<img src="hinh/do-thi-may-that-theo-n.png" width="640" alt="Thời gian theo số giao dịch trên máy thật" />
</div>

*Hình 4.4. Thời gian theo số giao dịch trên thiết bị thật: mở lịch sử, tìm từ không có, bấm Lưu rồi Home và widget tính lại (trung vị 7 lần, trục log)*

#### 4.5.1. Dùng app nhiều năm vẫn nhanh

| Phép đo (ms) | 1k | 10k | 20k | 50k | % thay đổi ở 50k |
| --- | --- | --- | --- | --- | --- |
| Mở lịch sử `page(all, 50)`, cũ | 85,89 | 473,51 | 1.144,19 | 4.981,05 | |
| Mở lịch sử `page(all, 50)`, mới | 27,12 | 29,62 | 21,19 | 33,81 | **−99,3%** |
| Tìm "cafe", cũ | 67,35 | 441,90 | 1.134,46 | 5.004,91 | |
| Tìm "cafe", FTS4 | 37,98 | 27,99 | 38,38 | 41,44 | **−99,2%** |
| Tìm từ không có, cũ | 74,49 | 445,06 | 1.144,99 | 6.539,57 | |
| Tìm từ không có, `LIKE` | 30,96 | 25,81 | 49,12 | 91,33 | −98,6% so với cũ |
| Tìm từ không có, FTS4 | 21,71 | 18,53 | 17,82 | 31,02 | **−99,5%** so với cũ; −66,0% so với `LIKE` |
| Ảnh mới nhất cho widget, cũ | 30,90 | 319,20 | 853,04 | 5.617,53 | |
| Ảnh mới nhất cho widget, mới | 1,56 | 0,19 | 1,48 | 1,08 | **−99,98%** |
| Lịch tháng `observeCalendar`, cũ | 12,35 | 24,08 | 19,52 | 24,80 | |
| Lịch tháng `observeCalendar`, mới | 7,02 | 11,56 | 8,74 | 18,94 | −23,6% |

*Bảng 4.5. Dùng app nhiều năm vẫn nhanh: truy vấn theo số giao dịch trên thiết bị thật (S8, trung vị)*

Bản cũ tăng gần tuyến tính theo lịch sử: từ 1k lên 50k, mở lịch sử chậm đi ×58, tìm từ không có ×88; ở 20k đã hơn 1 giây. Bản mới gần như phẳng (18–42 ms), đúng công thức (2.3), (2.5), (2.6). Lịch tháng ít khác biệt vì đã giới hạn theo tháng.

#### 4.5.2. Mở app và bấm Lưu không phải chờ

| Phép đo (ms) | 1k | 10k | 20k | 50k | % thay đổi ở 50k |
| --- | --- | --- | --- | --- | --- |
| Ghi 1 giao dịch `save.create`, cũ | 10,39 | 9,07 | 4,95 | 12,89 | |
| Ghi 1 giao dịch `save.create`, mới | 6,03 | 6,83 | 7,61 | 11,22 | −13,0% |
| Lưu rồi Home + widget tính lại, cũ | 163,64 | 859,25 | 2.035,47 | 12.228,57 | |
| Lưu rồi Home + widget tính lại, mới | 82,39 | 52,38 | 44,49 | 93,67 | **−99,2%** |

*Bảng 4.6. Bấm Lưu: độ trễ lưu một giao dịch theo số giao dịch trên thiết bị thật (S8, trung vị)*

Ghi (`save.create`) gần như không đổi theo $N$. Cái chậm dần là **phần tính lại sau khi ghi**: tăng ×75 từ 1k lên 50k, bản cũ mất **12,2 s** ở 50k, vượt mức ~1 s của Cashew #1090 từ khoảng 20k. Bản mới đạt KPI **≤ 100 ms ở cả 4 mức** (44–94 ms).

#### 4.5.3. Khởi động lạnh ở D2b (20.000 giao dịch)

Macrobenchmark **không chạy được** trên máy đo: ROM ColorOS bản Trung Quốc có `OplusHansManager` đóng băng tiến trình instrumentation. Vì vậy trên máy thật chỉ đo khởi động lạnh bằng `am start -W` và log "Fully drawn"; frame P90, heap đỉnh, `perf.page` và `perf.save` trên giao diện **không đo** trên máy thật (frame và heap chỉ có số emulator, mục 4.4).

| Cấu hình | TTID trung vị (min–max), ms | % so với bước trước | TTFD trung vị (min–max), ms | % so với bước trước |
| --- | --- | --- | --- | --- |
| A0 Trước | 243 (233–268) | — | 598 (546–643) | — |
| A1 + tối ưu dữ liệu | 252 (240–277) | +3,7% | 606 (545–669) | +1,3% |
| A2a + R8 | 206 (200–232) | **−18,3%** | 448 (407–483) | **−26,1%** |
| A2 + khởi tạo trì hoãn | 211 (193–238) | +2,4% | 452 (401–468) | +0,9% |
| A3 + cài kèm Baseline Profile | 217 (208–239) | +2,8% | 448 (425–471) | −0,9% |

*Bảng 4.7. Khởi động lạnh ở D2b trên thiết bị thật (n = 9)*

**A0 → A1** không đổi vì Home chỉ đọc một tháng; **A1 → A2a** (R8) là cải thiện thật (TTFD −26%, TTID −18%, min–max không chồng); **A2a → A2** và **A2 → A3** không khác biệt đo được. Tổng A0 → A2: TTID −13,2%, TTFD −24,4%.

#### 4.5.4. Tối ưu trải nghiệm người dùng khi chụp hóa đơn

Đo ngày 01/12/2026 trên RMX3370 (bản `benchmark`) bằng công tắc **"Chụp ảnh" CŨ/MỚI** trên cùng APK: chụp liên tiếp 5 lượt × 5 lần bấm cách 300 ms qua `adb` (máy úp xuống bàn trong nhà, có Wi-Fi, vị trí bật); vị trí đến muộn tắt vị trí, chụp 2 tấm cách 2 s, 8 s sau bật lại rồi chờ 30 s.

| Chỉ số (RMX3370, bản `benchmark`, ảnh 16 MP) | Chế độ CŨ | Chế độ MỚI | Thay đổi |
| --- | --- | --- | --- |
| Chụp→sẵn sàng (mở lại nút chụp), trung vị (min–max) | 1.300 ms (1.225–1.338; n = 10) | **455 ms** (434–492; n = 15) | **≈ −65%** (đạt KPI ≤ 1 s) |
| Số ảnh chụp được khi bấm 5 lần cách 300 ms | 2/5 tấm (5/5 lượt) | **3/5 tấm** (5/5 lượt) | +1 tấm/lượt |
| Thời gian chuẩn hóa ảnh 16 MP (chạy nền ở MỚI) | 364 ms (339–404) | **250 ms** (219–278) | **≈ −31%** |
| Đỉnh native heap tăng thêm khi chuẩn hóa | +96 MB | **+76 MB** (76–81) | **≈ −21%** |
| Gắn vị trí điều kiện thường (trong nhà, Wi-Fi, sau sửa lỗi) | 100% (10/10 ảnh) | 100% (15/15 ảnh) | Đều đạt nhờ sửa lỗi hộp thoại |
| Vị trí đến muộn (tắt vị trí, chụp 2 tấm, 8 s sau bật lại) | 0/2 ảnh (bỏ cuộc ngay) | **2/2 ảnh** gắn bù sau 25,6–27,7 s | Tự gắn bù (≈ 15 s sau khi bật lại) |

*Bảng 4.8. Tối ưu trải nghiệm người dùng khi chụp hóa đơn trước và sau trên thiết bị thật (RMX3370)*

Khoảng min–max `chụp→sẵn sàng` của CŨ và MỚI tách biệt hoàn toàn; phần còn lại **~455 ms** là thời gian CameraX lấy nét/đo sáng tới `onCaptureStarted`. Điều kiện thường đạt 100% ở cả hai chế độ nhờ sửa lỗi hộp thoại; vị trí theo phiên xử lý phần đến muộn.

#### 4.5.5. Kết quả đợt tối ưu 2

Đo ngày {{SO:đợt 2: ngày đo:MỚI}} trên RMX3370, bản `benchmark`, cùng APK, chỉ gạt công tắc của case. Thao tác chạy bằng script ở Bảng 4.3 (mặc định: chụp 3 lượt × 10 ảnh cách 300 ms, mở camera 10 lượt, bấm Lưu 7 lượt, khởi động 10 lượt bỏ lượt đầu); thời gian lấy trung vị. Cột "Thay đổi" tính theo công thức ở mục 4.3.

| Case | Chỉ số | CŨ | MỚI | Thay đổi |
| --- | --- | --- | --- | --- |
| 1. Chụp liền 10 ảnh | Bấm xong 10 ảnh (ms) | {{SO:chụp 10 ảnh: tổng:CŨ}} | {{SO:chụp 10 ảnh: tổng:MỚI}} | {{SO:thay đổi % chụp 10 ảnh: tổng:MỚI}} |
|  | Xử lý xong 10 ảnh (ms) | {{SO:chụp 10 ảnh: xử lý xong:CŨ}} | {{SO:chụp 10 ảnh: xử lý xong:MỚI}} | {{SO:thay đổi % chụp 10 ảnh: xử lý xong:MỚI}} |
|  | Lần chạm bị bỏ qua | {{SO:bấm bị bỏ qua:CŨ}} | {{SO:bấm bị bỏ qua:MỚI}} | — |
|  | Chụp→sẵn sàng (ms) | {{SO:chụp→sẵn sàng đợt 2:CŨ}} | {{SO:chụp→sẵn sàng đợt 2:MỚI}} | {{SO:thay đổi % chụp→sẵn sàng đợt 2:MỚI}} |
|  | Chuẩn hóa một ảnh (ms) | {{SO:capture.normalize: thời gian:CŨ}} | {{SO:capture.normalize: thời gian:MỚI}} | {{SO:thay đổi % capture.normalize: thời gian:MỚI}} |
|  | Đỉnh native heap tăng (MB) | {{SO:capture.normalize: đỉnh native heap:CŨ}} | {{SO:capture.normalize: đỉnh native heap:MỚI}} | — |
|  | Độ phân giải chụp | {{SO:capture.staged: độ phân giải:CŨ}} | {{SO:capture.staged: độ phân giải:MỚI}} | — |
|  | Tệp tạm (KB) | {{SO:capture.staged: kích thước tệp tạm:CŨ}} | {{SO:capture.staged: kích thước tệp tạm:MỚI}} | — |
| 2. GPS yếu | Lấy fix (ms) | {{SO:vị trí trong nhà: lấy fix:CŨ}} | {{SO:vị trí trong nhà: lấy fix:MỚI}} | {{SO:thay đổi % vị trí trong nhà: lấy fix:MỚI}} |
|  | Chụp→gắn vị trí (ms) | {{SO:vị trí trong nhà: đã gắn:CŨ}} | {{SO:vị trí trong nhà: đã gắn:MỚI}} | — |
|  | Ảnh có vị trí | {{SO:vị trí trong nhà: ảnh có vị trí:CŨ}} | {{SO:vị trí trong nhà: ảnh có vị trí:MỚI}} | — |
| 3. Đổi chỗ | Ảnh 2 đúng nơi mới | {{SO:đổi chỗ: ảnh 2 đúng nơi:CŨ}} | {{SO:đổi chỗ: ảnh 2 đúng nơi:MỚI}} | — |
|  | Ảnh 2 cách điểm mới (m) | {{SO:đổi chỗ: ảnh 2 cách điểm B:CŨ}} | {{SO:đổi chỗ: ảnh 2 cách điểm B:MỚI}} | — |
|  | Chụp→sửa vị trí (ms) | {{SO:đổi chỗ: đã sửa vị trí:CŨ}} | {{SO:đổi chỗ: đã sửa vị trí:MỚI}} | — |
| 4. Vị trí gần đúng | Ảnh có vị trí | {{SO:vị trí gần đúng: ảnh có vị trí:CŨ}} | {{SO:vị trí gần đúng: ảnh có vị trí:MỚI}} | — |
|  | Chụp→gắn vị trí (ms) | {{SO:vị trí gần đúng: đã gắn:CŨ}} | {{SO:vị trí gần đúng: đã gắn:MỚI}} | — |
| 5. Tắt rồi bật định vị | Ảnh có vị trí (bật sau 8 s) | {{SO:bật lại định vị sau 8 s: ảnh có vị trí:CŨ}} | {{SO:bật lại định vị sau 8 s: ảnh có vị trí:MỚI}} | — |
|  | Chụp→gắn vị trí (ms) | {{SO:bật lại định vị sau 8 s: đã gắn:CŨ}} | {{SO:bật lại định vị sau 8 s: đã gắn:MỚI}} | — |
|  | Ảnh có vị trí (bật sau 25 s) | {{SO:bật lại định vị sau 25 s: ảnh có vị trí:CŨ}} | {{SO:bật lại định vị sau 25 s: ảnh có vị trí:MỚI}} | — |
| 6. Mở màn chụp | Mở camera→khung ngắm (ms) | {{SO:mở camera→khung ngắm:CŨ}} | {{SO:mở camera→khung ngắm:MỚI}} | {{SO:thay đổi % mở camera→khung ngắm:MỚI}} |
|  | Số lần bind | {{SO:mở camera: số lần bind:CŨ}} | {{SO:mở camera: số lần bind:MỚI}} | — |
| Bấm Lưu | Bấm Lưu→chi tiết (ms) | {{SO:bấm Lưu→chi tiết:CŨ}} | {{SO:bấm Lưu→chi tiết:MỚI}} | {{SO:thay đổi % bấm Lưu→chi tiết:MỚI}} |
|  | Làm mới widget (ms) | {{SO:làm mới widget:CŨ}} | {{SO:làm mới widget:MỚI}} | — |
|  | Số widget đang đặt | {{SO:bấm Lưu: số widget:CŨ}} | {{SO:bấm Lưu: số widget:MỚI}} | — |
| Khởi động | `db.onOpen` (ms) | {{SO:khởi động: db.onOpen:CŨ}} | {{SO:khởi động: db.onOpen:MỚI}} | {{SO:thay đổi % khởi động: db.onOpen:MỚI}} |
|  | Số lệnh SQL khi mở DB | {{SO:khởi động: số lệnh SQL:CŨ}} | {{SO:khởi động: số lệnh SQL:MỚI}} | — |
|  | Lên lịch WorkManager (ms) | {{SO:khởi động: lên lịch WorkManager:CŨ}} | {{SO:khởi động: lên lịch WorkManager:MỚI}} | — |
|  | TTID lạnh (ms) | {{SO:khởi động lạnh: TTID:CŨ}} | {{SO:khởi động lạnh: TTID:MỚI}} | {{SO:thay đổi % khởi động lạnh: TTID:MỚI}} |
|  | TTFD lạnh (ms) | {{SO:khởi động lạnh: TTFD:CŨ}} | {{SO:khởi động lạnh: TTFD:MỚI}} | {{SO:thay đổi % khởi động lạnh: TTFD:MỚI}} |

*Bảng 4.9. Kết quả đợt tối ưu 2 trên thiết bị thật (RMX3370)*

### 4.6. Đối chiếu với 6 kỹ thuật của Nhóm 2

| Kỹ thuật của Nhóm 2 (React Native) | Tương đương ở BillLocket (Compose, offline) | Trạng thái |
| --- | --- | --- |
| Làm phẳng layout, windowing FlatList | `LazyColumn` có sẵn windowing; mọi danh sách có `key` | Frame P90 chỉ đo trên emulator (máy thật không chạy được Macrobenchmark) |
| Giảm GPU overdraw | Debug GPU Overdraw trên Home, Lịch | Chưa đo; ngoài phạm vi |
| Image pipeline (resize qua CDN) | Pipeline chụp không chặn + chuẩn hóa ảnh 16 MP ngay trên máy (B2+B3) | Đã gộp và đo trên máy thật: −65% chờ nút, −31% chuẩn hóa, −21% bộ nhớ (mục 3.4) |
| `React.memo`, tách Context | Strong Skipping, `remember`, tham số hẹp; lọc phát lại `Flow` | Đã làm (mục 3.2.5–3.2.6) |
| Cache và prefetch ảnh | Coil cache RAM 25% + đĩa 512 MB | Có sẵn |
| Debounce tìm kiếm | Debounce 250 ms kèm FTS4 + Paging | Có sẵn và mở rộng |
| *(Nhóm 2 không có)* Dữ liệu tăng theo năm | Index, FTS4, keyset, tổng hợp SQL | **Điểm khác biệt chính** (mục 3.2) |

*Bảng 4.10. Đối chiếu 6 kỹ thuật của Nhóm 2 với BillLocket*

### 4.7. Tính khả thi và hạn chế

Mọi kỹ thuật đều dùng API chính thức của AndroidX, Kotlin và SQLite, không cần máy chủ, không đổi kiến trúc và đã có test tương đương kiểm chứng. Các hạn chế chính gồm:

- **Dữ liệu & đo truy vấn:** S8 trên máy thật đo ở bản debug với DB trong bộ nhớ (chỉ so tương đối); dữ liệu emulator theo tháng dùng D3 cũ (60 tháng, mật độ gấp ~3 lần); FTS4 chỉ khớp tiền tố từ; dung lượng ảnh bị che bởi hard link (ước tính ~1 MB/ảnh, D2b cần ~12 GB, D3 ~30 GB nên bộ nhớ trong có thể cạn trước khi truy vấn chậm).
- **Thiết bị & ROM ColorOS CN:** máy đo là máy tầm cao (chưa kiểm chứng trên máy yếu); `OplusHansManager` đóng băng instrumentation nên Macrobenchmark không chạy (frame/jank và heap giao diện chỉ có số emulator) và ROM không áp dụng Baseline Profile (cộng thêm profile mới thu trên DB rỗng). Sau R8, APK còn ~47 MiB chủ yếu do thư viện native ML Kit/CameraX; bản đồ nền cần mạng và nghi vấn recompose marker khi kéo chưa đo.
- **Phép đo chụp hóa đơn:** thao tác bấm chạy qua `adb`, máy đặt úp bàn (ảnh tối nên lấy nét/đo sáng lâu hơn ngoài sáng), mới đo trên một máy với cỡ mẫu nhỏ (`n = 10/15`, vị trí đến muộn `n = 2`) và không đo được frame/jank trên ColorOS.
- **Đợt 2:** một máy, `adb` bấm thay người, cỡ mẫu nhỏ, không đo năng lượng. Case 2–4 dùng vị trí giả (test provider, mock location) nên đo **logic chọn và sửa vị trí**, không đo chất lượng sóng thật. Widget phải đặt tay trước khi đo Lưu. CŨ của vị trí là bản trước đợt chụp 1. Các sửa lỗi ở 3.4.12 và việc gỡ `WorkManagerInitializer` tác động cả hai chế độ. `promote()` bỏ băm lại nên không phát hiện tệp hỏng mà giữ nguyên kích thước.

---

## CHƯƠNG 5: KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN

### 5.1. Kết quả đạt được

- **Phương pháp & hạ tầng:** đặt đề tài trong bức tranh hiệu năng di động theo ngưỡng Android vitals, Nielsen và Doherty, đối chiếu app thực tế (Cashew, Simplifi, Expensify, Google Camera), xây dựng `PerfFlags` (8 cờ), bộ dữ liệu tất định, test S8/Macrobenchmark, các script đo trên máy thật và demo bật/tắt CŨ/MỚI trên một bản cài.
- **Dùng app nhiều năm vẫn nhanh:** trên máy thật ở 50k giao dịch, mở lịch sử giảm **−99,3%** (4.981,05 → 33,81 ms), tìm từ không có giảm **−99,5%** (6.539,57 → 31,02 ms), widget giảm **−99,98%**, giữ gần như phẳng từ 1k đến 50k (Bảng 4.5); N7 và N4 được đo rồi bỏ có căn cứ.
- **Mở app và bấm Lưu:** lưu rồi tính lại ở 50k giảm **−99,2%** (12.228,57 → 93,67 ms, Bảng 4.6); **R8 giảm TTFD lạnh 26%** (606 → 448 ms, Bảng 4.7); khởi tạo trì hoãn và Baseline Profile không đổi đo được.
- **Chụp hóa đơn (đợt 1):** `chụp→sẵn sàng` **≈ −65%** (1.300 → 455 ms, bấm 5 lần tăng 2/5 → 3/5 tấm); chuẩn hóa nền **≈ −31%** thời gian và **≈ −21%** native heap; điều kiện thường gắn vị trí **100%**, vị trí đến muộn **0/2 → 2/2 ảnh** (Bảng 4.8).
- **Đợt 2 (Bảng 4.9):** bấm xong 10 ảnh {{SO:chụp 10 ảnh: tổng:CŨ}} → {{SO:chụp 10 ảnh: tổng:MỚI}} ms; lấy vị trí khi GPS yếu {{SO:vị trí trong nhà: lấy fix:CŨ}} → {{SO:vị trí trong nhà: lấy fix:MỚI}} ms; vị trí gần đúng {{SO:vị trí gần đúng: ảnh có vị trí:CŨ}} → {{SO:vị trí gần đúng: ảnh có vị trí:MỚI}} ảnh; mở camera {{SO:mở camera→khung ngắm:CŨ}} → {{SO:mở camera→khung ngắm:MỚI}} ms; bấm Lưu {{SO:bấm Lưu→chi tiết:CŨ}} → {{SO:bấm Lưu→chi tiết:MỚI}} ms; TTFD {{SO:khởi động lạnh: TTFD:CŨ}} → {{SO:khởi động lạnh: TTFD:MỚI}} ms.

### 5.2. Hướng phát triển

| Hướng | Bài toán tối ưu |
| --- | --- |
| Bản đồ ảnh (O-2) | Kéo/thu phóng không dựng lại toàn bộ marker (`derivedStateOf`, gom cụm, hủy Geocoder thừa); đo frame P90 bằng `dumpsys gfxinfo`. |
| Truy vấn còn thừa (O-1) | Bỏ subquery ảnh trong `dayTotals()` và phần tổng hợp thừa ở Tài khoản/Thống kê; hết `TEMP B-TREE` khi màn nhập lấy 10 giao dịch gần đây. |
| Sao lưu, khôi phục (O-7) | Xử lý theo luồng, không nén lại JPEG, không giải nén và băm hai lần, không nạp cả `data.json` vào RAM. |
| Pin và I/O nền (O-8, O-9) | Giảm widget tự thức mỗi 30 phút, bỏ truy vấn N+1 ở thư viện ngày, gộp lần ghi nháp theo phím gõ. |
| Dung lượng và dựng hình (O-10, O-11) | Dọn ảnh và dòng FTS mồ côi, thêm thumbnail; bỏ dựng hình thừa ở Chi tiết và Recap. |
| ML Kit, khả năng tiếp cận (O-12, O-13) | Tái dùng model thay vì nạp lại mỗi lần; vùng chạm ≥ 48 dp, sửa nút chưa gắn hành động. |
| **Mới:** OCR hóa đơn trên máy | Cân bằng độ trễ, đỉnh native RAM và độ đúng khi đọc tổng tiền theo độ phân giải ảnh đầu vào. |
| **Mới:** gợi ý danh mục theo vị trí | Gợi ý từ vị trí và giờ chụp mà không quét cả lịch sử 50k giao dịch trên mỗi lần nhập. |
| **Mới:** nén ảnh phân tầng theo tuổi | Giảm dung lượng ảnh cũ nhưng vẫn đọc được số tiền; chạy nền theo lô khi đang sạc, không làm nóng máy. |
| Mở rộng phép đo | Zero Shutter Lag trên máy hỗ trợ, nhiều máy và ảnh ngoài sáng, Baseline Profile/Macrobenchmark trên Android gốc, S8 và EQP trong CI. |

*Bảng 5.1. Hướng phát triển và bài toán tối ưu tương ứng*

### 5.3. Bài học áp dụng cho developer

- [ ] **Dùng keyset + `LIMIT` thay `OFFSET`** cho danh sách dài và kiểm chứng `ORDER BY` khớp index bằng `EXPLAIN QUERY PLAN` (dùng `+cột` hoặc `CROSS JOIN` khi SQLite chọn nhầm index).
- [ ] **Dùng FTS4 chuẩn hóa không dấu** cả khi ghi lẫn khi tìm thay vì `LIKE '%x%'`; đẩy tổng hợp (`SUM`, `GROUP BY`) xuống SQL.
- [ ] **Đặt `distinctUntilChanged()` sau `Flow` của Room** và thu hẹp truy vấn để tránh tính lại khi ghi vào bảng liên quan.
- [ ] **Tách chụp ảnh khỏi xử lý nặng và GPS:** mở khóa nút ở `onCaptureStarted`, chuẩn hóa nền có `Mutex`, giải mã gần kích thước đích rồi mới xoay, gắn bù vị trí ở nền và phân biệt sửa lỗi UX với tối ưu.
- [ ] **Không để việc phụ chặn thao tác** (widget, ngân sách) và đánh dấu việc khởi tạo chỉ cần làm một lần.
- [ ] **Vị trí:** đua nguồn rồi tắt sớm, ưu tiên fix mới, xử lý quyền gần đúng và lúc người dùng bật lại định vị.
- [ ] **Đo lặp theo quy mô dữ liệu** bằng ngưỡng công khai, báo trung vị và % thay đổi; ghi nhận trung thực cả kết quả âm.

### 5.4. Lời kết

Tối ưu hiệu năng cần dựa trên bằng chứng: đo đúng điểm nghẽn, sửa có chọn lọc, kiểm chứng tính đúng rồi đo lại. Hạ tầng đo và các bài học trên áp dụng lại được cho ứng dụng Android *offline-first* dùng Room, Compose và CameraX.

---

## TÀI LIỆU THAM KHẢO

- [1] Google, "App startup time," Android Developers. [Online]. Available: https://developer.android.com/topic/performance/vitals/launch-time
- [2] Google, "Slow rendering and jank," Android Developers. [Online]. Available: https://developer.android.com/topic/performance/vitals/render
- [3] Google, "Write a Macrobenchmark," Android Developers. [Online]. Available: https://developer.android.com/topic/performance/benchmarking/macrobenchmark-overview
- [4] Google, "Overview of Baseline Profiles," Android Developers. [Online]. Available: https://developer.android.com/topic/performance/baselineprofiles/overview
- [5] Google, "Shrink, obfuscate, and optimize your app (R8)," Android Developers. [Online]. Available: https://developer.android.com/build/shrink-code
- [6] Google, "Jetpack Compose performance and stability," Android Developers. [Online]. Available: https://developer.android.com/develop/ui/compose/performance/stability
- [7] Google, "Paging library overview (Paging 3)," Android Developers. [Online]. Available: https://developer.android.com/topic/libraries/architecture/paging/v3-overview
- [8] Google, "Save data in a local database using Room," Android Developers. [Online]. Available: https://developer.android.com/training/data-storage/room
- [9] Google, "Managing Bitmap memory," Android Developers. [Online]. Available: https://developer.android.com/topic/performance/graphics/manage-memory
- [10] Google, "Inspect app memory and graphics with dumpsys (meminfo, gfxinfo)," Android Developers. [Online]. Available: https://developer.android.com/tools/dumpsys
- [11] SQLite Consortium, "Query Planning and EXPLAIN QUERY PLAN," SQLite Documentation. [Online]. Available: https://www.sqlite.org/eqp.html
- [12] SQLite Consortium, "The SQLite Query Optimizer Overview," SQLite Documentation. [Online]. Available: https://www.sqlite.org/optoverview.html
- [13] SQLite Consortium, "SQLite FTS3 and FTS4 Extensions," SQLite Documentation. [Online]. Available: https://www.sqlite.org/fts3.html
- [14] JetBrains, "Asynchronous Flow (`distinctUntilChanged`, `combine`, `flatMapLatest`)," Kotlin Documentation. [Online]. Available: https://kotlinlang.org/docs/flow.html
- [15] Google, "Dependency injection with Hilt and Dagger `Lazy`," Android Developers & Dagger Documentation. [Online]. Available: https://developer.android.com/training/dependency-injection/hilt-android
- [16] Cashew (jameskokoska/Cashew), "Transaction insert lag scales with database size," GitHub issue #1090. [Online]. Available: https://github.com/jameskokoska/Cashew/issues/1090
- [17] Simplifi Community, "Slow Performance after importing years worth of transactions." [Online]. Available: https://community.simplifimoney.com/discussion/comment/20105
- [18] Money Manager Ex forum, "Why the desktop app is so slow." [Online]. Available: https://forum.moneymanagerex.org/viewtopic.php?p=18498
- [19] GnuCash user mailing list, "performance issue on larger accounts," Nov. 2025. [Online]. Available: https://lists.gnucash.org/pipermail/gnucash-user/2025-November/118121.html
- [20] BudgetFlow, "Performance improvements when working with large amounts of data," Featurebase #154. [Online]. Available: https://budgetflow.featurebase.app/p/154-performance-improvements-when-working-with-large-amounts-of-data
- [21] Google, "Frozen frames," Android vitals, Android Developers. [Online]. Available: https://developer.android.com/topic/performance/vitals/frozen
- [22] Google, "ANRs," Android vitals, Android Developers. [Online]. Available: https://developer.android.com/google/play/vitals/anr
- [23] J. Nielsen, "Response Times: The 3 Important Limits," Nielsen Norman Group. [Online]. Available: https://www.nngroup.com/articles/response-times-3-important-limits/
- [24] Federal Reserve Bank of Atlanta, "2024 Survey and Diary of Consumer Payment Choice." [Online]. Available: https://www.atlantafed.org/banking-and-payments/consumer-payments/survey-and-diary-of-consumer-payment-choice/2024-survey-and-diary
- [25] Laws of UX, "Doherty Threshold" (trích W. J. Doherty & A. J. Thadani, IBM, 1982). [Online]. Available: https://lawsofux.com/doherty-threshold/
- [26] Google, "ImageCapture (`CAPTURE_MODE_MINIMIZE_LATENCY`, `CAPTURE_MODE_ZERO_SHUTTER_LAG`)," Android API Reference. [Online]. Available: https://developer.android.com/reference/androidx/camera/core/ImageCapture
- [27] Google, "Build an offline-first app," Android Developers. [Online]. Available: https://developer.android.com/topic/architecture/data-layer/offline-first
- [28] Nielsen Norman Group, "Progress Indicators Make a Slow System Less Insufferable." [Online]. Available: https://www.nngroup.com/articles/progress-indicators/
- [29] Expensify Help, "Create an expense (SmartScan & multi-receipt capture)." [Online]. Available: https://help.expensify.com/articles/new-expensify/expenses-and-payments/Create-an-expense
- [30] Zoho Expense Help, "Autoscan Receipts." [Online]. Available: https://www.zoho.com/expense/help/expenses/autoscan-receipts/
- [31] Adobe, "Adobe Scan on Google Play." [Online]. Available: https://play.google.com/store/apps/details?id=com.adobe.scan.android
- [32] Google Research, "HDR+: Low Light and High Dynamic Range photography in the Google Camera App." [Online]. Available: https://research.google/blog/hdr-low-light-and-high-dynamic-range-photography-in-the-google-camera-app/
- [33] GPS.gov, "GPS Accuracy." [Online]. Available: https://www.gps.gov/gps-accuracy
- [34] Google, "Get the last known location & Retrieve current location," Android Developers. [Online]. Available: https://developer.android.com/develop/sensors-and-location/location/retrieve-current
- [35] Google, "ImageDecoder (`setTargetSize`)," Android API Reference. [Online]. Available: https://developer.android.com/reference/android/graphics/ImageDecoder
- [36] Google, "CameraX configuration options (`ResolutionSelector`)," Android Developers. [Online]. Available: https://developer.android.com/media/camera/camerax/configuration
- [37] Google, "Location strategies" (bản lưu trữ), Android Developers. [Online]. Available: https://web.archive.org/web/20200103152017/https://developer.android.com/guide/topics/location/strategies
- [38] Google, "Optimize location for battery," Android Developers. [Online]. Available: https://developer.android.com/develop/sensors-and-location/location/battery
- [39] Google, "Request location permissions (approximate location)," Android Developers. [Online]. Available: https://developer.android.com/develop/sensors-and-location/location/permissions
- [40] Google, "Side-effects in Compose (`DisposableEffect`)," Android Developers. [Online]. Available: https://developer.android.com/develop/ui/compose/side-effects
- [41] Google, "`PreviewView.StreamState`," Android API Reference. [Online]. Available: https://developer.android.com/reference/androidx/camera/view/PreviewView.StreamState
- [42] Google, "Manage and update `GlanceAppWidget`," Android Developers. [Online]. Available: https://developer.android.com/develop/ui/compose/glance/glance-app-widget
- [43] Google, "Best practices for coroutines in Android," Android Developers. [Online]. Available: https://developer.android.com/kotlin/coroutines/coroutines-best-practices
- [44] Google, "Keep your app responsive," Android Developers. [Online]. Available: https://developer.android.com/topic/performance/anrs/keep-your-app-responsive
- [45] Google, "Custom WorkManager configuration and initialization," Android Developers. [Online]. Available: https://developer.android.com/develop/background-work/background-tasks/persistent/configuration/custom-configuration
- [46] SQLite Consortium, "PRAGMA Statements (`application_id`)," SQLite Documentation. [Online]. Available: https://www.sqlite.org/pragma.html
- [47] SQLite Consortium, "Transaction," SQLite Documentation. [Online]. Available: https://www.sqlite.org/lang_transaction.html
- [48] Google, "`ImageCapture.OnImageSavedCallback` (`onCaptureStarted`)," Android API Reference. [Online]. Available: https://developer.android.com/reference/androidx/camera/core/ImageCapture.OnImageSavedCallback
