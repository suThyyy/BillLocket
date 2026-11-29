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
- [CHƯƠNG 3: GIẢI PHÁP TỐI ƯU TRÊN BILLLOCKET](#chương-3-giải-pháp-tối-ưu-trên-billlocket)
  - [3.1. Hạ tầng đo và PerfFlags](#31-hạ-tầng-đo-và-perfflags)
  - [3.2. Dùng app nhiều năm vẫn nhanh](#32-dùng-app-nhiều-năm-vẫn-nhanh)
  - [3.3. Mở app và bấm Lưu không phải chờ](#33-mở-app-và-bấm-lưu-không-phải-chờ)
  - [3.4. Chụp hóa đơn liền tay: phát hiện, đo và thử nghiệm sửa](#34-chụp-hóa-đơn-liền-tay-phát-hiện-đo-và-thử-nghiệm-sửa)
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
- **Bảng 4.8.** Chụp hóa đơn liền tay: thời gian và bộ nhớ khi chuẩn hóa ảnh trên thiết bị thật
- **Bảng 4.9.** Đối chiếu 6 kỹ thuật của Nhóm 2 với BillLocket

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

Ứng dụng quản lý chi tiêu *offline-first* lưu toàn bộ lịch sử tài chính ngay trên điện thoại. Dữ liệu tích lũy qua nhiều năm: từ vài trăm lên hàng chục nghìn giao dịch, kèm hàng chục nghìn ảnh hóa đơn. Không có máy chủ gánh việc lọc, tìm kiếm và tổng hợp, nên mọi chi phí rơi vào CPU, RAM và bộ nhớ trong của máy người dùng. Với dữ liệu thử nhỏ, cách cài đặt đơn giản như "nạp cả bảng rồi lọc bằng Kotlin" không lộ vấn đề. Khi dữ liệu lên 10.000–50.000 giao dịch, cùng cách đó vượt xa ngân sách khung hình, làm phình heap và kéo dài thời gian mở app.

### 2. Đặt vấn đề tại ứng dụng BillLocket

**BillLocket** là nhật ký chi tiêu *offline-first*, *photo-first* trên Android (Kotlin, Jetpack Compose, Room/SQLite): ghi thu chi kèm ảnh, lịch ký ức theo tháng, thống kê, bản đồ ảnh và widget màn hình chính. Đo sơ bộ trên emulator với 1.000, 10.000 và 50.000 giao dịch cho thấy:

- `page()` nạp toàn bộ giao dịch kèm ảnh vào RAM rồi mới lọc: **89,54 ms** ở 1k, **5.120,86 ms** ở 50k, tốn **37.440 KB** heap. Màn Tìm kiếm vẫn đang tải sau 7 giây.
- Tìm kiếm duyệt chuỗi bằng `String.contains()` dù đã có bảng FTS4; truy vấn ảnh widget dự phòng nạp từ ngày 0 (**4.133,20 ms** ở 50k).
- Mỗi lần ghi, các `Flow` của Room phát lại và tính tổng trong Kotlin, kể cả khi dữ liệu đổi ở tháng khác.
- Bản phát hành chưa bật R8, chưa có Baseline Profile, và còn chạy I/O sao lưu đồng bộ trong `Application.onCreate()`.

Khi rà lại theo hành trình người dùng, nhóm ghi nhận thêm hai điểm: độ trễ khi bấm "Lưu" chưa từng được đo theo quy mô dữ liệu (đúng lỗi app Cashew ghi nhận ở issue #1090), và luồng chụp hóa đơn giải mã nguyên ảnh gốc rồi khóa nút chụp trong lúc xử lý.

### 3. Mục tiêu và nhiệm vụ

Mục tiêu là tìm nguyên nhân gốc của các điểm nghẽn theo trục quy mô dữ liệu (1k / 10k / 20k / 50k giao dịch), tối ưu bằng kỹ thuật chuẩn của Android và đo lặp, tách được đóng góp của từng kỹ thuật. Báo cáo trình bày theo **việc người dùng làm**:

1. **Dùng app nhiều năm vẫn nhanh:** Paging 3 + keyset; index, FTS4 tiếng Việt không dấu, `EXPLAIN QUERY PLAN`; `distinctUntilChanged`, đẩy tổng hợp xuống SQL.
2. **Mở app và bấm Lưu không phải chờ:** R8 (kỹ thuật chính, có số đo trên máy thật), đo độ trễ lưu theo quy mô dữ liệu; khởi tạo trì hoãn và Baseline Profile được ghi trung thực là chưa có cải thiện đo được.
3. **Chụp hóa đơn liền tay:** phát hiện, đo hiện trạng và thử nghiệm bản sửa trên nhánh riêng.

### 4. Đối tượng và phạm vi

- **Đối tượng:** tầng dữ liệu Room/SQLite, luồng `Flow`/`StateFlow`, tái cấu trúc Compose, chu trình khởi động và luồng chụp ảnh của BillLocket.
- **Phạm vi:** khởi động, Home, tìm kiếm, cuộn danh sách, Thống kê, Bản đồ, widget, truy vấn DAO, kích thước APK, lưu giao dịch, chuẩn hóa ảnh chụp (kịch bản S1–S11).
- **Ngoài phạm vi:** bảo mật, pin, AI/OCR, đồng bộ đám mây, GPU overdraw, dung lượng ảnh lưu trữ (chỉ ước tính), bản đồ nền offline, nâng cấp Compose BOM.

### 5. Phương pháp và bố cục

Đề tài kết hợp phân tích độ phức tạp với đo định lượng trước/sau. Cơ chế `PerfFlags` bật/tắt từng kỹ thuật trên cùng một bản cài; mỗi phép đo lặp nhiều lần, báo trung vị và cột "% thay đổi". Ngưỡng "nhanh/chậm" lấy từ Android vitals và Nielsen, không tự đặt.

Báo cáo gồm năm chương: (1) bức tranh tổng thể, bài toán thực tế, hiện trạng và KPI; (2) cơ sở lý thuyết; (3) giải pháp theo việc người dùng làm; (4) thực nghiệm và đánh giá; (5) kết luận, bài học và hướng phát triển.

---

## CHƯƠNG 1: TỔNG QUAN VÀ BỐI CẢNH

### 1.1. Bức tranh tổng thể và phạm vi đề tài

Hiệu năng một app Android gồm nhiều mảng, mỗi mảng có công cụ đo và kỹ thuật riêng. Hình 1.1 và Bảng 1.1 đặt các mảng cạnh nhau và đánh dấu phần đề tài tập trung.

<div align="center">
<img src="../assets/report/buc-tranh-tong-the.png" width="640" alt="Các mảng hiệu năng của ứng dụng di động và phạm vi đề tài" />
</div>

*Hình 1.1. Các mảng hiệu năng của ứng dụng di động và phạm vi của đề tài*

| Mảng | Người dùng cảm nhận | Kỹ thuật tiêu biểu | Vị trí trong đề tài |
| --- | --- | --- | --- |
| Dữ liệu cục bộ & I/O | Tìm kiếm, lịch sử chậm dần theo năm? | Index, `LIMIT`, keyset, FTS, tổng hợp trong DB | **Trọng tâm** (mục 3.2) |
| Luồng phản ứng | Một lần ghi có làm cả màn hình tính lại? | `distinctUntilChanged`, truy vấn hẹp | **Trọng tâm** (mục 3.2, 3.3) |
| Khởi động | Mở app mất bao lâu? | Khởi tạo trì hoãn, R8, Baseline Profile | **Trọng tâm** (mục 3.3) |
| Bộ nhớ | App tốn RAM, bị hệ thống đóng? | Giải mã ảnh đúng kích thước, cache LRU | Đo heap; phát hiện ở luồng chụp (mục 3.4) |
| Dựng hình | Cuộn có giật? | Frame budget, ảo hóa danh sách, overdraw | Đo frame để kiểm chứng |
| Dung lượng lưu trữ | Máy báo đầy sau vài năm? | Thumbnail, nén lại ảnh cũ | Ước tính, ghi ở hạn chế |
| Mạng, năng lượng | Chậm mạng, hao pin? | Cache HTTP, CDN, WorkManager | Ngoài phạm vi (app offline) |
| Kích thước APK | Tải và cài có nặng? | R8, App Bundle | Số phụ của R8 |

*Bảng 1.1. Các mảng hiệu năng và vị trí của đề tài*

**App offline nên mọi chi phí nằm trên máy người dùng.** DeliveryFood của Nhóm 2 có máy chủ, nên phân trang được ở API và giao việc thu nhỏ ảnh cho CDN. BillLocket không có máy chủ: CPU (lọc, sắp xếp, tổng hợp), RAM (nạp danh sách, giải mã ảnh) và bộ nhớ trong (DB, chỉ mục FTS, tệp ảnh) đều do điện thoại trả. Vì vậy phân trang trong đề tài là phân trang **trên SQLite cục bộ**, và lý do dùng keyset thay `OFFSET` là để SQLite không phải duyệt bỏ các dòng phía trước trên chính CPU của máy.

### 1.2. Bài toán ngoài thực tế

Các app cùng loại có nguồn công khai đã gặp đúng các vấn đề này. **Cashew** (Flutter, SQLite, mã nguồn mở, offline-first, giống BillLocket nhất) ghi nhận ở issue #1090: thêm một giao dịch trễ "~1 giây+" ở 2.000+ giao dịch, vẫn "lag nặng" ở ~13.000 giao dịch; nguyên nhân là thiếu index phụ, truy vấn `LIMIT 100000` và 62 stream cùng chạy lại sau mỗi lần ghi [16]. **Simplifi** chậm "không dùng được" sau khi nhập ~36.000 giao dịch, nhân viên hỗ trợ khuyên giới hạn lịch sử [17]. Người dùng **GnuCash** và **Money Manager Ex** phải tự lưu trữ bớt các năm cũ [18], [19]. **BudgetFlow** mất ~5 giây cập nhật số dư mỗi giao dịch [20]. Nhóm không tìm thấy số liệu công khai về Money Lover, MISA hay Locket nên không đưa ra nhận định về các app này.

| Mẫu lỗi | Ví dụ thị trường | BillLocket |
| --- | --- | --- |
| Thiếu index, quét cả bảng | Cashew | Đã sửa: index, FTS4, có bằng chứng EQP (mục 3.2.2–3.2.4) |
| Truy vấn không giới hạn, nạp cả lịch sử | Cashew, Simplifi | Đã sửa: keyset + `LIMIT`, Paging 3 (mục 3.2.1) |
| Một lần ghi làm mọi màn hình tính lại | Cashew (62 stream) | Đã sửa: `distinctUntilChanged`, truy vấn hẹp (mục 3.2.5); lưu rồi tính lại ở 50k từ 12,2 s xuống 94 ms (mục 4.5.2) |
| Tính tổng bằng vòng lặp trên ứng dụng | Cashew, BudgetFlow | Đã sửa: tổng hợp bằng SQL (mục 3.2.5) |
| Khuyên người dùng xóa bớt năm cũ | Simplifi, GnuCash | **Không cần**: đây là thông điệp của đề tài |

*Bảng 1.2. Năm mẫu lỗi lặp lại ở các app cùng loại, đối chiếu với BillLocket*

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
| H10 | `AndroidMediaStore.normalize()` | Giải mã nguyên ảnh 16 MP, xoay thành bản sao, khóa nút chụp | Đỉnh bộ nhớ cao, không chụp liền tay |

*Bảng 1.4. Các điểm nghẽn hiệu năng xác định trong mã nguồn*

<div align="center">
<img src="../assets/perf/baseline-emulator-api37/n50000-search-loading-7s.png" width="280" alt="Màn hình Tìm kiếm đang tải sau 7 giây trước tối ưu" />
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

*Bảng 1.5. Ngưỡng chuẩn dùng làm căn cứ cho KPI*

| Việc người dùng làm | Chỉ số | Mục tiêu |
| --- | --- | --- |
| Dùng app nhiều năm vẫn nhanh | Truy vấn `page()`, tìm kiếm | Giảm > 90%, không tăng theo $N$; tìm kiếm ≤ 1 s; hỗ trợ không dấu |
| Dùng app nhiều năm vẫn nhanh | Lịch tháng, widget, phát lại `Flow` | Vài ms; không phát lại khi dữ liệu ngoài phạm vi đổi |
| Dùng app nhiều năm vẫn nhanh | Khung hình, heap | Frame P90 ≤ 8,3 ms (120 Hz); heap không tăng theo $N$ |
| Mở app và bấm Lưu không phải chờ | TTID/TTFD lạnh | < 5 s, không tăng theo $N$ |
| Mở app và bấm Lưu không phải chờ | Lưu một giao dịch | ≤ 100 ms (Cashew bị chê ở ~1 s) |
| Chụp hóa đơn liền tay | Chụp xong → chụp tiếp | ≤ 1 s; giảm đỉnh native heap |

*Bảng 1.6. Mục tiêu kỹ thuật theo việc người dùng làm*

### 1.6. Cách chia đề tài và đóng góp

| Việc người dùng làm | Kỹ thuật | Mục |
| --- | --- | --- |
| **Dùng app nhiều năm vẫn nhanh**: tìm hóa đơn cũ, lướt lịch sử, xem widget | Paging 3 + keyset; index, FTS4 không dấu, EQP; `distinctUntilChanged`, tổng hợp SQL | 3.2 |
| **Mở app và bấm Lưu không phải chờ**: mở app buổi sáng, ghi ly cà phê | R8 (TTFD −26% trên máy thật); đo độ trễ lưu theo $N$; khởi tạo trì hoãn, Baseline Profile | 3.3 |
| **Chụp hóa đơn liền tay** (phát hiện, thử nghiệm) | Đo khi chuẩn hóa ảnh; thử B2 + B3 trên nhánh riêng | 3.4 |

*Bảng 1.7. Cách chia đề tài theo việc người dùng làm*

Điểm khác biệt của đề tài, mỗi điểm đều có mã và số đo:

1. **Đo theo quy mô dữ liệu theo hồ sơ người dùng thật:** giữ ~280 giao dịch/tháng, chỉ tăng số năm (1k–50k).
2. **Tách đóng góp từng kỹ thuật trên cùng một bản cài** bằng `PerfFlags`.
3. **FTS4 tiếng Việt không dấu** bằng chuẩn hóa văn bản tự viết.
4. **`PagingSource` keyset tự viết** thay cho `PagingSource` dùng `OFFSET` của Room.
5. **Bằng chứng ở mức cơ sở dữ liệu:** `EXPLAIN QUERY PLAN` trước/sau và bộ đếm phát lại `Flow`.
6. **Kết quả âm có đo:** bảng ảnh tính sẵn (N7) và gắn `@Immutable` hàng loạt (N4) được đo rồi kết luận không cần làm.
7. **Đo độ trễ "bấm Lưu" theo $N$**, so trực tiếp với Cashew #1090.
8. **Phát hiện ở luồng chụp hóa đơn**, kèm đo và bản sửa thử nghiệm (−29% thời gian, −21% bộ nhớ).

R8 là kỹ thuật chính của việc "Mở app" vì có cải thiện đo được trên máy thật. Khởi tạo trì hoãn và Baseline Profile không có cải thiện đo được trên máy đo, và báo cáo ghi rõ điều này.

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

Ảnh 16 MP (4608 × 3456) giải mã nguyên chiếm 63.700.992 B ≈ 60,75 MiB; ảnh 2560 × 1920 chiếm 18,75 MiB. Từ Android 8, điểm ảnh của Bitmap nằm ở **native heap**, còn danh sách đối tượng Kotlin nằm ở Java heap; cả hai cộng vào PSS của tiến trình. Cấp phát lớn liên tục làm tăng GC và nguy cơ bị hệ thống tắt hoặc `OutOfMemoryError`.

### 2.5. Phát lại `Flow` của Room và tính ổn định Compose

Room theo dõi thay đổi theo **bảng**, không theo dòng. Mọi `INSERT/UPDATE/DELETE` vào `transactions` làm **mọi** `Flow` của bảng đó chạy lại, kể cả khi dòng đổi nằm ngoài bộ lọc (ví dụ ghi vào tháng trước khi đang xem tháng này). Nếu không có `distinctUntilChanged()` (kèm `data class` so sánh theo giá trị), cùng một kết quả bị phát lại xuống ViewModel và giao diện.

Compose bỏ qua (*skip*) composable khi tham số không đổi. Từ Kotlin 2.0.20, **Strong Skipping** bật mặc định: mọi hàm đều skippable, tham số ổn định so bằng `equals()`, tham số không ổn định so bằng tham chiếu. Khi đó việc cần làm là tránh tạo đối tượng mới mỗi lần recompose (`remember`) và tránh truyền cả đối tượng trạng thái lớn xuống con.

### 2.6. Khởi động Android, R8 và Baseline Profile

Khởi động lạnh (tiến trình chưa có) là trường hợp chậm nhất. TTID là lúc khung hình đầu vẽ xong; TTFD là lúc dữ liệu đầu tiên hiện xong (`reportFullyDrawn`):

$$\text{TTFD} = \underbrace{T_{\text{process}} + T_{\text{app\_init}} + T_{\text{activity}} + T_{\text{first\_frame}}}_{\text{TTID}} + T_{\text{async\_data}} \qquad (2.8)$$

Ba đòn bẩy: **khởi tạo trì hoãn** giảm $T_{\text{app\_init}}$; **R8** bỏ mã không tới được và tối ưu bytecode, giảm số lớp ART phải nạp và xác minh; **Baseline Profile** cho ART biên dịch AOT các phương thức nóng ngay lúc cài. $T_{\text{async\_data}}$ phụ thuộc vào truy vấn dữ liệu đầu tiên (mục 2.2).

---

## CHƯƠNG 3: GIẢI PHÁP TỐI ƯU TRÊN BILLLOCKET

Chương này xếp kỹ thuật theo việc người dùng làm (Bảng 1.7). Mỗi kỹ thuật gồm ba phần: **Vấn đề**, **Giải pháp** (tệp và đoạn mã rút gọn), **Hiệu quả** (số chính). Số đo đầy đủ ở Chương 4; các số trong chương này đo trên **emulator**.

### 3.1. Hạ tầng đo và `PerfFlags`

So hai bản build ở hai thời điểm khác nhau thì khó biết kỹ thuật nào đóng góp bao nhiêu. Nhóm dựng hạ tầng đo để mọi so sánh chạy trên cùng thiết bị, cùng dữ liệu, cùng bản cài:

- **Build `benchmark`** kế thừa `release` (không debuggable, có `profileable`), có thể tắt R8 để tách đóng góp của R8.
- **`PerfFlags`** (`perf/PerfFlags.kt`): năm cờ `optimizedQueries`, `ftsSearch`, `sqlAggregation`, `pagingSearch`, `deferredStartup`, đổi được qua màn `PerfControlActivity`.
- **`PerfTrace`**: các đoạn trace `perf.*` quanh truy vấn và xử lý chính; Home gọi `ReportDrawnWhen` để đo TTFD.
- **`PerfMemory`**: đo thời gian và đỉnh native heap của một thao tác (dùng cho luồng chụp).
- **Bộ sinh dữ liệu tất định** `PerfDatasetGenerator` (seed 42) và **biến thể `before`** ("BillLocket Trước") cài song song với bản tối ưu để demo.
- **Bộ test:** Macrobenchmark (khởi động, cuộn, tìm kiếm, chuyển tab; chạy trên emulator); khởi động lạnh trên máy thật đo bằng `am start -W` và log "Fully drawn"; `RepositoryQueryTimingTest` (S8, 2 lượt làm nóng + 7 lượt đo); test tương đương `PageParityTest`, `CalendarFlowTest`, `FlowEmissionTest`.

### 3.2. Dùng app nhiều năm vẫn nhanh

Người ghi chép kỹ tạo khoảng 280 giao dịch mỗi tháng. Cái tăng lên theo thời gian là **số năm lịch sử**. Mục này gồm ba nhóm kỹ thuật ban đầu: phân trang (3.2.1), truy vấn SQLite (3.2.2–3.2.4), phát lại `Flow` và Compose (3.2.5–3.2.6).

#### 3.2.1. SQL có giới hạn, keyset và Paging 3

- **Vấn đề:** `page()` gọi `listActive()` nạp cả bảng kèm ảnh, lọc và sắp xếp bằng Kotlin rồi mới lấy 5–200 dòng (H1). Màn Tìm kiếm còn cắt cứng 200 kết quả; nếu dùng `PagingSource` của Room thì lại là `OFFSET`, chậm dần khi cuộn sâu (2.4).
- **Giải pháp:** `TransactionPageQuery.kt` sinh SQL động: có khoảng ngày thì dùng chỉ mục `(deleted_at, local_date_epoch_day)`; không có thì viết `+deleted_at` để SQLite đi theo chỉ mục `(occurred_at, id)` và dừng ngay ở `LIMIT`; thay `OFFSET` bằng điều kiện keyset. `TransactionPagingSource.kt` tự viết trên con trỏ keyset, `Pager` trang 50 dòng, `cachedIn(viewModelScope)`. Chọn Paging `3.3.6` vì bản 3.4+ kéo Compose runtime mới, đè BOM của dự án.

*Đoạn mã 3.1: Chọn chỉ mục và điều kiện keyset trong `TransactionPageQuery.kt` (rút gọn)*
```kotlin
if (range != null) {
    where += "t.deleted_at IS NULL"
    where += "t.local_date_epoch_day BETWEEN ? AND ?"
} else {
    where += "+t.deleted_at IS NULL" // tránh chọn nhầm index deleted_at
}
page.before?.let { c ->
    where += "(t.occurred_at < ? OR (t.occurred_at = ? AND t.id < ?))"
    args += c.epochMillis; args += c.epochMillis; args += c.id
}
args += page.limit + 1 // ORDER BY t.occurred_at DESC, t.id DESC LIMIT ?
```

- **Hiệu quả:** `repo.page(all, 50)` ở 50k giảm từ **5.120,86 ms** xuống **8,47 ms** (−99,8%), gần như phẳng theo $N$ (8,82 / 7,13 / 8,47 ms ở 1k / 10k / 50k). Paging keyset giữ thời gian mỗi trang phẳng từ trang 1 đến trang 40 (50k: 33,1 → 20,2 ms). `PageParityTest` xác nhận kết quả giống bản cũ.

#### 3.2.2. FTS4 tìm tiếng Việt không dấu

- **Vấn đề:** Tìm ghi chú bằng `String.contains()` quét $O(N)$ (H2). Chuyển sang `LIKE` thì từ khóa hiếm hoặc không có vẫn phải quét hết bảng, và "ca phe" không khớp "Cà phê".
- **Giải pháp:** `SearchText.kt` chuẩn hóa văn bản trước khi ghi vào bảng FTS4 `transaction_search` và trước khi tìm; truy vấn tách thành token tiền tố (`ca* phe*`). Văn bản gốc vẫn giữ ở bảng chính. Migration 1 → 2 lập lại chỉ mục cho dữ liệu cũ.

*Đoạn mã 3.2: Chuẩn hóa tiếng Việt không dấu trong `SearchText.kt`*
```kotlin
fun normalize(text: String?): String {
    if (text.isNullOrBlank()) return ""
    val lower = text.lowercase().replace('đ', 'd')
    val stripped = combiningMarks.replace(Normalizer.normalize(lower, Normalizer.Form.NFD), "")
    return separators.replace(stripped, " ").trim()
}
fun matchQuery(query: String?): String? {
    val tokens = normalize(query).split(' ').filter { it.isNotEmpty() }
    return if (tokens.isEmpty()) null else tokens.joinToString(" ") { "$it*" }
}
```

- **Hiệu quả:** từ khóa không tồn tại ở 50k: **5.135,65 ms** (bản cũ) và **42,19 ms** (`LIKE`) xuống **7,19 ms** với FTS4 (−99,9% và −83,0%). Gõ "ca phe", "do xang", "TIỀN NHÀ" đều tìm đúng bản ghi có dấu.

#### 3.2.3. Truy vấn Widget và Bản đồ

- **Vấn đề:** Truy vấn ứng viên widget dựng `TEMP B-TREE` trên cả bảng ảnh trước khi cắt `LIMIT 15` (95,16 ms ở 50k). Nhánh dự phòng nạp mọi giao dịch từ năm 1970 (**4.133,20 ms**). Widget quan sát cả bảng chỉ để lấy 1 ảnh (H4–H5); Bản đồ truy vấn khoảng ±1 triệu năm và gọi lại `listAll()` mỗi lần phát (H7).
- **Giải pháp:** `Daos.kt` thêm truy vấn `CROSS JOIN` + `+deleted_at` để SQLite đi theo chỉ mục `(occurred_at, id)` và dừng ở `LIMIT`; một truy vấn kích hoạt rất nhẹ `MAX(rowid)` trên 3 bảng để nhận sự kiện thay đổi rồi mới truy vấn `LIMIT 1` với thời điểm hiện tại. Bản đồ tách hai truy vấn chiếu gọn, lọc `latitude IS NOT NULL` trong SQL; tên danh mục được cache bằng `Flow` riêng có `distinctUntilChanged()`.

*Đoạn mã 3.3: Truy vấn ảnh widget dừng sớm theo chỉ mục trong `Daos.kt` (rút gọn)*
```kotlin
@Query("""
    SELECT t.id AS transaction_id, i.id AS image_id, i.content_uri, t.occurred_at,
      t.amount_minor, t.currency_code, t.category_id, c.name AS category_name
    FROM transactions t
    CROSS JOIN transaction_images i ON i.transaction_id = t.id
    CROSS JOIN categories c ON c.id = t.category_id
    WHERE +t.deleted_at IS NULL AND t.occurred_at <= :nowEpochMillis
    ORDER BY t.occurred_at DESC, t.id DESC, i.position ASC
    LIMIT :limit
""")
suspend fun widgetPhotoCandidatesAtOrBefore(nowEpochMillis: Long, limit: Int): List<WidgetPhotoRow>
```

- **Hiệu quả:** ở 50k, ứng viên widget 95,16 → **0,50 ms** (−99,5%); nhánh dự phòng **4.133,20 → 0,58 ms** (−99,99%). `FlowEmissionTest` xác nhận kết quả tương đương bản cũ.

#### 3.2.4. Bằng chứng `EXPLAIN QUERY PLAN` và thí nghiệm N7

- **Vấn đề:** Cần bằng chứng từ chính SQLite thay vì suy luận, và cần quyết định có nên thêm cột ảnh đại diện tính sẵn (N7) hay không.
- **Giải pháp:** `QueryPlanTest` ghi kế hoạch thực thi ở 10k và đo `pageRows` có/không có subquery ảnh đại diện ở 10k và 50k.

| Truy vấn | Kế hoạch thực thi | Đánh giá |
| --- | --- | --- |
| `listActive` (trước) | `SEARCH ... USING INDEX (deleted_at=?)` → `USE TEMP B-TREE FOR ORDER BY` | Chọn nhầm index, đọc cả bảng rồi sắp xếp tạm |
| `page` mới, kể cả trang keyset thứ 2 | `SCAN t USING INDEX index_transactions_occurred_at_id` + subquery `SEARCH i USING INDEX (transaction_id=?)` | Đi đúng thứ tự, dừng ở `LIMIT`, **hết TEMP B-TREE** |
| Widget cũ / mới | Cũ: kết và sắp xếp cả bảng ảnh. Mới: `SEARCH t USING INDEX ... (occurred_at<?)` | Mới dừng sớm, không sắp xếp toàn bảng |

*Bảng 3.1. Kế hoạch thực thi truy vấn tiêu biểu trước và sau tối ưu*

- **Hiệu quả:** EQP xác nhận các truy vấn chính đi theo chỉ mục. Subquery ảnh đại diện chỉ cộng thêm **1,25–4,00 ms** ở 50k, nên nhóm **không** thêm cột tính sẵn: tránh migration schema mới và chi phí đồng bộ mỗi khi sửa ảnh.

#### 3.2.5. Tổng hợp lịch tháng bằng SQL và `distinctUntilChanged`

- **Vấn đề:** Lịch tháng ở Home nạp mọi giao dịch kèm ảnh của tháng rồi cộng tổng bằng Kotlin (H6). Vì Room phát lại theo bảng, ghi vào tháng khác cũng làm lịch tính lại.
- **Giải pháp:** `Daos.kt` thêm truy vấn `SUM/COUNT ... GROUP BY local_date_epoch_day` và truy vấn chỉ chiếu ảnh đại diện; `TransactionRepositoryImpl.kt` ghép hai `Flow` rồi lọc trùng. `PerfCounters.kt` đếm số lần phát trước và sau `distinctUntilChanged()` trên 4 luồng chính.

*Đoạn mã 3.4: Tổng hợp lịch tháng bằng SQL trong `Daos.kt` (rút gọn)*
```kotlin
@Query("""
    SELECT t.local_date_epoch_day,
      SUM(CASE WHEN t.type = 'INCOME' THEN t.amount_minor ELSE 0 END) AS income_minor,
      SUM(CASE WHEN t.type = 'EXPENSE' THEN t.amount_minor ELSE 0 END) AS expense_minor,
      COUNT(*) AS transaction_count
    FROM transactions t
    WHERE t.deleted_at IS NULL AND t.local_date_epoch_day BETWEEN :fromDay AND :toDay
    GROUP BY t.local_date_epoch_day
""")
fun observeCalendarDayTotals(...): Flow<List<CalendarDayTotalsRow>>
// Repository: combine(totals, thumbnails) { ... }.countEmissions(CALENDAR, distinct = true)
```

- **Hiệu quả:** `observeCalendar` 8,13 → 4,95 ms ở 1k; 28,35 → 7,39 ms (−73,9%) ở 50k (tháng dày bất thường của bộ dữ liệu cũ). Sau 1 lần ghi ngoài phạm vi, cả 4 luồng (lịch, widget, bản đồ, thống kê) giảm từ 1 lần phát thừa xuống **0**; sau 5 lần ghi vào tháng khác, lịch giảm từ 5 xuống 0.

#### 3.2.6. Ổn định Compose (N4)

Kế hoạch ban đầu định gắn `@Immutable` cho các kiểu `List`, `LocalDate` để composable trở thành skippable. Compose Compiler Reports cho thấy Kotlin 2.0.21 đã bật Strong Skipping mặc định: **143/143** composable có tên đều skippable ngay từ đầu, nên việc gắn `@Immutable` hàng loạt gần như không có tác dụng. Nhóm chỉ sửa `HomeExperience.kt`: truyền `selected: Boolean` thay cho ngày đang chọn để khi chọn ngày chỉ 2/42 ô lịch đổi tham số, bọc `remember` cho dữ liệu dẫn xuất, và truyền trường hẹp thay cho cả `HomeState`.

### 3.3. Mở app và bấm Lưu không phải chờ

Mục này gồm R8 (kỹ thuật chính, có số đo trên máy thật), khởi tạo trì hoãn, phép đo độ trễ lưu và Baseline Profile. Trên máy thật, chỉ R8 tạo khác biệt khởi động đo được (Bảng 4.7).

#### 3.3.1. R8: thu gọn và tối ưu mã

- **Vấn đề:** Bản `release` đặt `isMinifyEnabled = false`, cũng là mặc định của AGP cho dự án mới, nên R8 **không tự chạy**. App mang toàn bộ mã thư viện trong 4 tệp DEX (~54,9 MB, 214.614 tham chiếu method). Khi khởi động lạnh, ART phải mở nhiều tệp DEX, nạp và xác minh nhiều lớp hơn, và mã chưa inline chạy chậm hơn ở pha thông dịch/JIT.
- **Giải pháp:** R8 làm việc trên **bytecode** trong JAR/AAR nên cắt được cả thư viện không có mã nguồn: bắt đầu từ các điểm vào trong manifest và luật `-keep`, lần theo mọi lời gọi để đánh dấu phần tới được, bỏ phần còn lại, rồi inline và đổi tên. Điểm yếu là **reflection**: lớp sinh mã của Room, Worker của WorkManager, receiver của Glance trông như "không ai dùng" nên phải giữ bằng luật `-keep`, thiếu thì lỗi lúc chạy. Nhóm bật R8 và thu gọn tài nguyên trong `app/build.gradle.kts`, viết luật giữ tối giản trong `proguard-rules.pro`, đối chiếu tệp mapping và kiểm thử lại trên bản đã thu gọn.
- **Hiệu quả (máy thật, 20.000 giao dịch, Bảng 4.7):** chỉ bật R8 (A1 → A2a) làm TTFD lạnh giảm **26%** (606 → 448 ms) và TTID giảm **18%** (252 → 206 ms). Khoảng min–max của hai cấu hình không chồng nhau, nên đây là cải thiện thật. Số phụ: APK giảm 21,7% (62.909.655 → 49.254.086 B), DEX từ 4 tệp xuống **1 tệp** (−88,9%), tham chiếu method 214.614 → 36.890, số lớp 39.124 → 8.098.

**Trả lời câu hỏi thầy đặt cho Nhóm 3** ("công cụ build đã tự tối ưu phần này?"): không. AGP mặc định `isMinifyEnabled = false`, và BillLocket trước đây cũng tắt. Bật R8 đòi hỏi viết luật giữ cho phần dùng reflection và kiểm thử lại; đổi lại, app **mở nhanh hơn ~26% trên máy thật**, không chỉ nhỏ hơn.

#### 3.3.2. Khởi tạo trì hoãn sao lưu

- **Vấn đề:** `AndroidPortableBackup` quét thư mục khôi phục ngay trong `init`. Vì được inject vào `MainApplication`, việc dựng nó cùng cả đồ thị phụ thuộc (DB, media, widget) và I/O đĩa chạy **đồng bộ trên luồng chính** ở mọi lần khởi động lạnh.
- **Giải pháp:** `MainApplication.kt` inject `dagger.Lazy<AndroidPortableBackup>`; một hàm tĩnh nhẹ chỉ kiểm tra có thư mục `import-*` dở dang hay không. Chỉ khi có mới dựng đối tượng sao lưu. Nhóm không đẩy việc khôi phục sang luồng nền vì nó di chuyển thư mục ảnh; chạy song song có thể làm Home đọc nhầm hoặc làm tác vụ dọn ảnh xóa nhầm.

*Đoạn mã 3.5: Khởi tạo trì hoãn trong `MainApplication.kt` (rút gọn)*
```kotlin
@HiltAndroidApp
class MainApplication : Application() {
    @Inject lateinit var portableBackup: Lazy<AndroidPortableBackup>

    private fun onCreateTraced() {
        super.onCreate()
        PerfFlags.load(this)
        if (!PerfFlags.deferredStartup || AndroidPortableBackup.hasInterruptedImport(this)) portableBackup.get()
    }
}
```

- **Hiệu quả:** trên máy thật, A2a (R8, khởi tạo đồng bộ) và A2 (R8 + trì hoãn) **không khác biệt đo được**: TTFD 448 so với 452 ms, khoảng min–max trùng nhau. Dịch vụ sao lưu nhẹ lúc khởi động trên máy này. Nhóm giữ thay đổi vì không gây hại và tránh I/O đĩa trên luồng chính, nhưng không nhận đây là đóng góp có số.

#### 3.3.3. Đo độ trễ lưu giao dịch theo quy mô dữ liệu

- **Vấn đề:** Bấm Lưu (`TransactionEditorViewModel.save()`) ghi giao dịch và chỉ mục FTS, rồi mọi `Flow` theo dõi bảng (lịch, danh sách ngày, widget) chạy lại. Ở bản cũ các truy vấn này nạp cả bảng, nên độ trễ có thể tăng theo $N$, đúng mẫu lỗi Cashew #1090 [16].
- **Giải pháp:** thêm phép đo vào `RepositoryQueryTimingTest`: ở mỗi mức $N$, đo bản cũ và bản mới cho `save.create` (chỉ ghi) và `save.createAndRefresh` (ghi rồi đọc lại lịch tháng, danh sách hôm nay, ảnh widget).

*Đoạn mã 3.6: Đo lưu rồi tính lại trong `RepositoryQueryTimingTest.kt` (rút gọn)*
```kotlin
// chạy hai lần: tag = "old" (cờ tắt) và tag = "new" (cờ bật)
record("save.create[$tag]", time { if (repository.create(command()) is Outcome.Success) 1 else 0 })
record("save.createAndRefresh[$tag]", time {
    check(repository.create(command()) is Outcome.Success)
    val calendar = step("calendar[$tag]") { repository.observeCalendar(month).first().size }
    val day = step("dayList[$tag]") {
        (repository.page(TransactionFilter(range = DateRange(todayEpochDay, todayEpochDay)), PageRequest(PageRequest.MAX_LIMIT)) as Outcome.Success).value.items.size
    }
    val widget = step("widget[$tag]") { if (repository.observeWidgetPhoto(WidgetSelection()).first() != null) 1 else 0 }
    calendar + day + widget
})
```

- **Hiệu quả (máy thật, Bảng 4.6):** đúng như dự kiến từ mã, `save.create` cũ và mới tương đương (12,89 và 11,22 ms ở 50k). Phần "lưu rồi tính lại" ở bản cũ tăng từ 163,64 ms (1k) lên **12.228,57 ms** (50k); bản mới giữ 44–94 ms ở cả 4 mức, giảm 99,2% ở 50k và đạt KPI ≤ 100 ms.

#### 3.3.4. Baseline Profile

Khi cài mới, ART phải thông dịch và JIT mã Compose, Room và luồng Home trong những lần chạy đầu. Nhóm tích hợp `profileinstaller` và plugin Baseline Profile `1.4.1` (bản 1.5.0 xung đột với KSP trên Windows), viết `BaselineProfileGenerator.kt` đi qua hành trình nóng: khởi động lạnh tới Home, cuộn Home, tìm "cafe" và cuộn kết quả, mở Thống kê; bật `includeInStartupProfile` để sinh thêm Startup Profile. Profile đã sinh có 23.614 dòng và được đóng gói vào bản phát hành.

Trên máy đo, dù đã cài kèm tệp `.dm` chứa profile, ColorOS vẫn để app ở trạng thái `verify` (`reason=install-dm`) và chặn lệnh biên dịch thủ công, nên **profile không được áp dụng**. Vì vậy A3 ≈ A2 (TTFD 448 so với 452 ms). Đây là hạn chế của thiết bị và ROM, không phải kết luận về Baseline Profile nói chung. Profile cũng mới được thu trên cơ sở dữ liệu rỗng (mục 4.7).

### 3.4. Chụp hóa đơn liền tay: phát hiện, đo và thử nghiệm sửa

> B2 + B3 dưới đây **đã thử nghiệm trên nhánh riêng, có số đo**, nhưng chưa gộp vào nhánh chính; nhóm sẽ quyết định. B1 và B4 chưa làm. Số bộ nhớ "tính" lấy từ công thức (2.7); số "đo" lấy từ `PerfMemory.measureNative("capture.normalize")` trên máy thật.

- **Vấn đề:** CameraX lưu JPEG ở độ phân giải gốc (4608 × 3456 trên máy đo) rồi `AndroidMediaStore.normalize()` xử lý:
  1. `decodeBounded()` chỉ thu nhỏ khi cạnh dài > 5.120 px, nên ảnh 16 MP được **giải mã nguyên**: ≈ 60,75 MiB.
  2. `orient()` xoay theo EXIF bằng `Bitmap.createBitmap(...)`, tạo **bản sao thứ hai** khi bản đầu còn sống: đỉnh tính được ≈ **121,5 MiB** (≈ 79,5 MiB nếu không cần xoay).
  3. Thu nhỏ về 2560 × 1920 (+18,75 MiB), nén JPEG, tính SHA-256.

  Đo trên máy thật: mỗi lần chuẩn hóa mất ≈ **418 ms**, đỉnh native heap tăng **96–97 MB**, nằm giữa hai mức tính từ mã (lấy mẫu mỗi 5 ms nên có thể sót đỉnh ngắn). Suốt thời gian đó nút chụp hiện vòng quay và bị khóa (~0,4 s): người dùng **phải chờ mới chụp được tấm tiếp theo**. Một lần bấm chụp trong lúc nút đang khóa đã không được ghi nhận.
- **Giải pháp:**
  - **B1** (chưa làm): giới hạn độ phân giải chụp bằng `ResolutionSelector` (~2560 px cạnh dài).
  - **B2** (đã thử): giải mã thẳng về kích thước cần dùng bằng `ImageDecoder.setTargetSize` (API 28+). `inSampleSize` chỉ chia theo lũy thừa 2 nên với 4.608 px vẫn ra 1; Android 8.x cần đường dự phòng.
  - **B3** (đã thử): xoay **sau** khi đã thu nhỏ.
  - **B4** (chưa làm): pipeline không chặn: hiện ảnh xem trước ngay, chuẩn hóa ở nền, cho chụp tiếp; chỉ chặn nút Lưu khi ảnh chưa xử lý xong.
- **Hiệu quả (máy thật, Bảng 4.8):** B2 + B3 rút thời gian chuẩn hóa từ ≈ 418 xuống 297 ms (**≈ −29%**) và đỉnh native heap từ 96 xuống 76 MB (**≈ −21%**); thời gian khóa nút còn ~0,3 s. Mức giảm bộ nhớ thấp hơn ước tính từ (2.7) (≈ −69%) vì công thức chỉ tính Bitmap, còn phép đo gồm mọi cấp phát native trong lúc xử lý. Muốn chụp liền tay thật sự vẫn cần B4.

### 3.5. Tổng hợp các kỹ thuật

| Việc | Kỹ thuật | Vấn đề | Giải pháp | Trạng thái |
| --- | --- | --- | --- | --- |
| Hạ tầng | `PerfFlags`, trace, build `benchmark`, biến thể `before` | Khó tách đóng góp từng kỹ thuật | 5 cờ trên cùng bản cài; test S8 và Macrobenchmark | Hoàn thành |
| Nhiều năm vẫn nhanh | SQL + keyset + Paging 3 | Nạp cả bảng; `OFFSET`; cắt 200 dòng | SQL động, `+deleted_at`, keyset `LIMIT k+1`, `PagingSource` tự viết | Hoàn thành |
| Nhiều năm vẫn nhanh | FTS4 không dấu | Quét $O(N)$, sai dấu tiếng Việt | Chuẩn hóa NFD + `đ → d`, `MATCH` tiền tố | Hoàn thành |
| Nhiều năm vẫn nhanh | Widget, Bản đồ | `TEMP B-TREE`, nạp từ 1970, ±1 triệu năm | `CROSS JOIN` + `LIMIT`, trigger `MAX(rowid)`, truy vấn chiếu gọn | Hoàn thành |
| Nhiều năm vẫn nhanh | EQP, N7 | Thiếu bằng chứng; có cần cột tính sẵn? | `QueryPlanTest`; chênh 1,25–4,00 ms → không làm | Hoàn thành (kết quả âm) |
| Nhiều năm vẫn nhanh | Lịch SQL + `distinctUntilChanged` | Tổng trong Kotlin; phát lại thừa | `GROUP BY` SQL, lọc trùng, `PerfCounters` | Hoàn thành |
| Nhiều năm vẫn nhanh | Ổn định Compose (N4) | Giả định composable không skippable | Xác nhận Strong Skipping; sửa `HomeExperience` | Hoàn thành (tác dụng nhỏ) |
| Mở app, bấm Lưu | R8 | R8 chưa bật, 4 tệp DEX | Bật R8, luật giữ tối giản | Hoàn thành; TTFD −26% |
| Mở app, bấm Lưu | Khởi tạo trì hoãn | I/O sao lưu trong `onCreate` | `dagger.Lazy` + kiểm tra nhẹ | Hoàn thành; không khác biệt đo được |
| Mở app, bấm Lưu | Đo độ trễ lưu | Chưa biết độ trễ theo $N$ | `save.create`, `save.createAndRefresh` | Đã đo trên máy thật: −99,2% ở 50k |
| Mở app, bấm Lưu | Baseline Profile | JIT ở lần chạy đầu | Generator hành trình nóng | Đã sinh; ROM máy đo không áp dụng |
| Chụp liền tay | Chuẩn hóa ảnh | Giải mã nguyên 16 MP, khóa nút chụp | B2 + B3 (giải mã thu nhỏ, xoay sau) | Thử trên nhánh riêng: −29% thời gian, −21% bộ nhớ |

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
| Thời gian, đỉnh native heap khi chuẩn hóa ảnh | S11 | `PerfMemory.measureNative` (lấy mẫu 5 ms) | `benchmark` |
| Kế hoạch truy vấn, số lần phát lại `Flow` | — | `EXPLAIN QUERY PLAN`, `PerfCounters` | `debug` |

*Bảng 4.3. Công cụ đo cho từng chỉ số*

Quy trình đo:

- Máy thật: pin > 50%, chế độ máy bay, đóng app nền, nghỉ giữa các phiên dài; mỗi bước đo cài lại app sạch.
- Khởi động lạnh trên máy thật ở D2b: mỗi cấu hình 10 lần, bỏ lần 1 (lần mở đầu sau khi cài), n = 9. Năm cấu hình lũy tiến, mỗi bước thêm đúng một thay đổi: **A0 Trước** (không R8, tắt mọi `PerfFlags`, khởi tạo đồng bộ); **A1** + tối ưu dữ liệu; **A2a** + R8; **A2** + khởi tạo trì hoãn; **A3** = A2 + cài kèm Baseline Profile.
- % thay đổi $= (\text{sau} - \text{trước}) / \text{trước} \times 100\%$; âm là giảm.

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
<img src="../assets/report/do-thi-page-theo-n.png" width="600" alt="Thời gian page theo số giao dịch" />
</div>

*Hình 4.1. Thời gian `repo.page(all, 50)` theo số giao dịch: bản cũ tăng theo N, bản mới gần như phẳng (emulator)*

<div align="center">
<img src="../assets/report/do-thi-paging-theo-trang.png" width="600" alt="Thời gian tải mỗi trang theo độ sâu trang" />
</div>

*Hình 4.2. Thời gian tải mỗi trang của Tìm kiếm với keyset theo độ sâu trang (emulator)*

<div align="center">
<img src="../assets/report/do-thi-bang-b-tim-kiem.png" width="620" alt="Thời gian tìm kiếm và heap qua các bước tối ưu" />
</div>

*Hình 4.3. Thời gian tìm kiếm và heap đỉnh qua các bước tối ưu R0–R4 (emulator, D1)*

### 4.5. Kết quả trên thiết bị thật theo việc người dùng làm

Phép đo truy vấn S8 đã chạy trên realme RMX3370 (Snapdragon 870, 8 GB, Android 13) ở 1k / 10k / 20k / 50k giao dịch. Mỗi số là trung vị của 7 lần đo sau 2 lần làm nóng, trên bản build debug và cơ sở dữ liệu trong bộ nhớ. Vì vậy số này chỉ dùng để so tương đối giữa bản cũ và bản mới; thời gian tuyệt đối trên bản release sẽ thấp hơn. Khởi động lạnh và chụp ảnh đo trên bản build benchmark (release, không debuggable).

<div align="center">
<img src="../assets/report/do-thi-may-that-theo-n.png" width="640" alt="Thời gian theo số giao dịch trên máy thật" />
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

Bản cũ tăng gần tuyến tính theo tổng lịch sử: mở lịch sử chậm đi ×58 khi đi từ 1k lên 50k (85,89 → 4.981,05 ms), tìm từ không có ×88. Bản mới gần như phẳng (18–42 ms ở mọi mức), đúng như công thức (2.3), (2.5) và (2.6). Từ 10k (3 năm ghi chép kỹ), bản cũ đã gần nửa giây cho mỗi lần mở lịch sử; ở 20k là hơn 1 giây. Lịch tháng ít khác biệt vì đã giới hạn theo tháng (~280 giao dịch/tháng), nên không tăng theo số năm.

#### 4.5.2. Mở app và bấm Lưu không phải chờ

| Phép đo (ms) | 1k | 10k | 20k | 50k | % thay đổi ở 50k |
| --- | --- | --- | --- | --- | --- |
| Ghi 1 giao dịch `save.create`, cũ | 10,39 | 9,07 | 4,95 | 12,89 | |
| Ghi 1 giao dịch `save.create`, mới | 6,03 | 6,83 | 7,61 | 11,22 | −13,0% |
| Lưu rồi Home + widget tính lại, cũ | 163,64 | 859,25 | 2.035,47 | 12.228,57 | |
| Lưu rồi Home + widget tính lại, mới | 82,39 | 52,38 | 44,49 | 93,67 | **−99,2%** |

*Bảng 4.6. Bấm Lưu: độ trễ lưu một giao dịch theo số giao dịch trên thiết bị thật (S8, trung vị)*

Thao tác ghi (`save.create`) gần như không đổi theo $N$, và cũ với mới tương đương. Cái chậm dần là **phần tính lại sau khi ghi**: Room phát lại theo bảng, Home và widget ở bản cũ nạp lại toàn bộ lịch sử. Phần này tăng ×75 từ 1k lên 50k; ở 50k, bản cũ mất **12,2 s** cho mỗi lần lưu. Đây đúng là mẫu lỗi Cashew #1090, nơi người dùng phàn nàn ở mức ~1 s với vài nghìn giao dịch; bản cũ của BillLocket đã vượt 1 s từ khoảng 20k. Bản mới đạt KPI **≤ 100 ms ở cả 4 mức** (44–94 ms).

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

- **A0 → A1: tối ưu dữ liệu không đổi khởi động** (kết quả âm, min–max trùng nhau), vì Home chỉ đọc một tháng (~280 giao dịch). Số emulator D1 (2.432 → 1.735 ms) chỉ có 2–4 lần đo hợp lệ; nhóm lấy kết quả máy thật.
- **A1 → A2a: R8 là cải thiện thật** (TTFD −26%, TTID −18%, min–max không chồng nhau).
- **A2a → A2** (khởi tạo trì hoãn) và **A2 → A3** (Baseline Profile, không được ROM áp dụng, mục 3.3.4): không khác biệt đo được.

Tổng A0 → A2: TTID −13,2%, TTFD −24,4%; mọi cấu hình đều dưới xa ngưỡng 5 s.

#### 4.5.4. Chụp hóa đơn liền tay

| Phép đo (ảnh 16 MP) | Hiện tại (nhánh chính) | Sửa B2 + B3 (nhánh riêng) | % thay đổi |
| --- | --- | --- | --- |
| Thời gian chuẩn hóa (ms), trung vị (min–max) | ≈ 418 (389–430; n = 4) | 297 (280–319; n = 5) | **≈ −29%** |
| Đỉnh native heap tăng thêm (MB) | 96–97 | 76–77 | **≈ −21%** |
| Thời gian nút chụp bị khóa | ≈ 0,4 s | ≈ 0,3 s | B4 chưa làm |
| Kích thước tệp sau chuẩn hóa | ~1 MB/ảnh (**ước tính**, tối đa 4 MB); `[MÁY THẬT: trung bình 10 ảnh hóa đơn thật]` | — | — |

*Bảng 4.8. Chụp hóa đơn liền tay: thời gian và bộ nhớ khi chuẩn hóa ảnh trên thiết bị thật*

### 4.6. Đối chiếu với 6 kỹ thuật của Nhóm 2

| Kỹ thuật của Nhóm 2 (React Native) | Tương đương ở BillLocket (Compose, offline) | Trạng thái |
| --- | --- | --- |
| Làm phẳng layout, windowing FlatList | `LazyColumn` có sẵn windowing; mọi danh sách có `key` | Frame P90 chỉ đo trên emulator (máy thật không chạy được Macrobenchmark) |
| Giảm GPU overdraw | Debug GPU Overdraw trên Home, Lịch | Chưa đo; ngoài phạm vi |
| Image pipeline (resize qua CDN) | Chuẩn hóa ảnh khi chụp, ngay trên máy | B2 + B3 thử trên nhánh riêng: −29% thời gian, −21% bộ nhớ (mục 3.4) |
| `React.memo`, tách Context | Strong Skipping, `remember`, tham số hẹp; lọc phát lại `Flow` | Đã làm (mục 3.2.5–3.2.6) |
| Cache và prefetch ảnh | Coil cache RAM 25% + đĩa 512 MB | Có sẵn |
| Debounce tìm kiếm | Debounce 250 ms kèm FTS4 + Paging | Có sẵn và mở rộng |
| *(Nhóm 2 không có)* Dữ liệu tăng theo năm | Index, FTS4, keyset, tổng hợp SQL | **Điểm khác biệt chính** (mục 3.2) |

*Bảng 4.9. Đối chiếu 6 kỹ thuật của Nhóm 2 với BillLocket*

### 4.7. Tính khả thi và hạn chế

Mọi kỹ thuật dùng API chính thức của AndroidX, Kotlin và SQLite chuẩn, không cần máy chủ, không đổi kiến trúc. Các truy vấn mới được kiểm chứng tương đương bản cũ bằng test tự động; migration FTS4 không đổi dữ liệu gốc. Hạn chế:

- **Số truy vấn trên máy thật đo ở bản debug, cơ sở dữ liệu trong bộ nhớ**: chỉ dùng để so cũ với mới; thời gian tuyệt đối trên bản release sẽ thấp hơn.
- **FTS4 khớp theo tiền tố từ**, không khớp chuỗi con giữa từ ("afe" không khớp "cafe").
- **Dung lượng ảnh bị che:** dữ liệu thử dùng hard link từ 12 ảnh mẫu. Với ~1 MB/ảnh (**ước tính**), D2 cần ~6 GB, D2b ~12 GB, D3 ~30 GB; với người dùng thật, bộ nhớ trong có thể cạn trước khi truy vấn chậm.
- **Số emulator theo tháng đo với D3 cũ** (60 tháng, mật độ gấp ~3 lần bộ hiện tại).
- **Baseline Profile chưa được kiểm chứng:** ColorOS không áp dụng profile (trạng thái `verify`, chặn biên dịch thủ công), và profile mới được thu trên cơ sở dữ liệu rỗng.
- **Sau R8, APK còn ~47 MiB**, chủ yếu là thư viện native của ML Kit và CameraX, nằm ngoài phạm vi R8.
- **Bản đồ nền cần mạng**: khi offline chỉ thấy lưới trống; nghi vấn dựng lại marker mỗi khung hình khi kéo chưa được đo.
- **Máy đo là máy tầm cao chạy ColorOS bản Trung Quốc:** `OplusHansManager` đóng băng tiến trình instrumentation nên Macrobenchmark không chạy; frame, heap và trace trên giao diện chỉ có số emulator. Chưa đo trên máy yếu nên không kết luận cho máy yếu.

---

## CHƯƠNG 5: KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN

### 5.1. Kết quả đạt được

- **Bức tranh tổng thể và bài toán thật:** đặt đề tài trong các mảng hiệu năng di động và đối chiếu với lỗi công khai của Cashew, Simplifi, GnuCash; KPI lấy từ Android vitals và Nielsen.
- **Hạ tầng đo tái lập:** `PerfFlags`, trace, bộ dữ liệu tất định theo hồ sơ người dùng, Macrobenchmark, test S8 và biến thể "BillLocket Trước" để demo hai app.
- **Dùng app nhiều năm vẫn nhanh:** trên máy thật, bản cũ chậm đi ×58 từ 1k lên 50k, bản mới gần như phẳng; ở 50k, mở lịch sử 4.981,05 → 33,81 ms (−99,3%), tìm từ không có 6.539,57 → 31,02 ms (−99,5%). Trên emulator: `page()` 5.120,86 → 8,47 ms; tìm kiếm xấu nhất 5.135,65 / 42,19 → 7,19 ms; widget dự phòng 4.133,20 → 0,58 ms; ở D1 tìm kiếm 77 → 17 ms, heap 47,2 → 22,4 MB. N7 (1,25–4,00 ms) và N4 được đo rồi kết luận không cần làm.
- **Mở app và bấm Lưu:** lưu rồi tính lại ở 50k giảm 12.228,57 → 93,67 ms (−99,2%), đạt ≤ 100 ms ở cả 4 mức; bản cũ mắc đúng lỗi Cashew #1090. **R8 giảm TTFD lạnh 26%** (606 → 448 ms) và là câu trả lời cho câu hỏi về R8 ở Nhóm 3. Tối ưu dữ liệu không đổi khởi động trên máy thật (emulator D1 từng thấy 2.432 → 1.735 ms với ít lần đo hợp lệ); khởi tạo trì hoãn không khác biệt đo được; Baseline Profile không được ROM áp dụng.
- **Chụp hóa đơn liền tay:** ảnh 16 MP bị giải mã nguyên (~418 ms, +96 MB native heap); B2 + B3 trên nhánh riêng giảm ≈ 29% thời gian, ≈ 21% bộ nhớ.

### 5.2. Hướng phát triển

1. Gộp B2 + B3 sau khi nhóm duyệt; làm B4 (không khóa nút chụp) và B1; đo kích thước ảnh thật.
2. Đo lại Baseline Profile và Macrobenchmark trên máy cho phép biên dịch profile (ROM gốc Android).
3. Bản đồ: `derivedStateOf` cho bậc zoom, vẽ marker ngoài luồng chính, gom cụm theo zoom, bản đồ nền offline; cần đếm số lần dựng lại trước.
4. Quản lý dung lượng ảnh: thumbnail riêng, nén lại ảnh cũ, hạn mức và hiển thị dung lượng đã dùng.
5. Đưa test S8 và kiểm tra `EXPLAIN QUERY PLAN` vào CI để chặn hồi quy; đo thêm điện năng bằng `PowerMetric`.

### 5.3. Bài học áp dụng cho developer

Áp dụng được cho mọi app Android dùng Room/SQLite:

- [ ] **Bỏ `OFFSET`, dùng keyset** khi danh sách cuộn sâu hoặc bảng tăng theo thời gian; `PagingSource` mặc định của Room dùng `OFFSET`.
- [ ] **Đọc `EXPLAIN QUERY PLAN` trước khi thêm index:** `SCAN` là quét bảng, `SEARCH ... USING INDEX` là đi qua B-Tree, `USE TEMP B-TREE` là sắp xếp lại. Chọn nhầm index thì dùng `+cột` hoặc `CROSS JOIN`.
- [ ] **Dùng FTS khi tìm chuỗi trên bảng lớn**, nhất là từ khóa hiếm; với tiếng Việt, chuẩn hóa bỏ dấu cả khi ghi và khi tìm.
- [ ] **Đặt `distinctUntilChanged()` ngay sau `Flow` của Room**, trước bước biến đổi tốn kém; Room phát lại theo bảng, không theo dòng.
- [ ] **Đẩy tổng hợp xuống SQL** (`SUM`, `GROUP BY`) và chỉ chiếu cột cần dùng; cần một dòng thì `LIMIT 1` trên index.
- [ ] **Đo theo quy mô dữ liệu trước khi kết luận**, theo hồ sơ người dùng thật, đo lặp, báo trung vị và %; kết quả âm cũng là kết quả.
- [ ] **Giải mã ảnh theo kích thước cần dùng**, xoay sau khi thu nhỏ, không khóa giao diện trong lúc xử lý.
- [ ] **Dùng ngưỡng công khai làm KPI** và đối chiếu với app cùng loại có số liệu công khai.

### 5.4. Lời kết

Tối ưu hiệu năng là việc dựa trên bằng chứng: đo để tìm đúng điểm nghẽn, sửa có chọn lọc, kiểm chứng tính đúng rồi đo lại. Với BillLocket, chuyển việc lọc, tìm kiếm và tổng hợp từ Kotlin xuống đúng năng lực của SQLite, cùng kiểm soát luồng phản ứng, giúp app không chậm dần theo số năm dữ liệu. Hạ tầng đo và danh sách bài học trong báo cáo dùng lại được cho các app Android *offline-first* dùng Room và Compose.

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
