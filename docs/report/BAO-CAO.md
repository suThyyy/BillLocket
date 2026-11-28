<div align="center">

**BÁO CÁO MÔN HỌC**  
**TỐI ƯU PHẦN MỀM ỨNG DỤNG DI ĐỘNG**

---

### Đề tài:
# KHẢO SÁT VÀ TỐI ƯU HIỆU NĂNG ỨNG DỤNG QUẢN LÝ CHI TIÊU OFFLINE-FIRST BILLLOCKET KHI QUY MÔ DỮ LIỆU TĂNG CAO

**Giảng viên hướng dẫn:** `[Họ tên giảng viên hướng dẫn]`  
**Sinh viên thực hiện:** `[Nhóm / Lớp L03]`  
- `[Họ tên thành viên 1 – MSSV]`  
- `[Họ tên thành viên 2 – MSSV]`  
- `[Họ tên thành viên 3 – MSSV]`  
- `[Họ tên thành viên 4 – MSSV]`  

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
  - [3. Mục tiêu và nhiệm vụ nghiên cứu](#3-mục-tiêu-và-nhiệm-vụ-nghiên-cứu)
  - [4. Đối tượng và phạm vi nghiên cứu](#4-đối-tượng-và-phạm-vi-nghiên-cứu)
  - [5. Phương pháp nghiên cứu và bố cục](#5-phương-pháp-nghiên-cứu-và-bố-cục)
- [CHƯƠNG 1: TỔNG QUAN HỆ THỐNG VÀ BỐI CẢNH DỰ ÁN BILLLOCKET](#chương-1-tổng-quan-hệ-thống-và-bối-cảnh-dự-án-billlocket)
  - [1.1. Hệ thống BillLocket](#11-hệ-thống-billlocket)
  - [1.2. Nền tảng thực thi: Android Runtime, Jetpack Compose và Room/SQLite](#12-nền-tảng-thực-thi-android-runtime-jetpack-compose-và-roomsqlite)
  - [1.3. Các điểm nghẽn hiệu năng trước tối ưu](#13-các-điểm-nghẽn-hiệu-năng-trước-tối-ưu)
  - [1.4. Mục tiêu kỹ thuật (KPIs)](#14-mục-tiêu-kỹ-thuật-kpis)
- [CHƯƠNG 2: CƠ SỞ LÝ THUYẾT VỀ TỐI ƯU TẦNG DỮ LIỆU, LUỒNG PHẢN ỨNG VÀ KHỞI ĐỘNG ỨNG DỤNG ANDROID](#chương-2-cơ-sở-lý-thuyết-về-tối-ưu-tầng-dữ-liệu-luồng-phản-ứng-và-khởi-động-ứng-dụng-android)
  - [2.1. Quy trình dựng hình Jetpack Compose, Frame Budget và hiện tượng Jank](#21-quy-trình-dựng-hình-jetpack-compose-frame-budget-và-hiện-tượng-jank)
  - [2.2. Độ phức tạp truy vấn, B-Tree Index và phân trang SQLite (OFFSET so với Keyset)](#22-độ-phức-tạp-truy-vấn-b-tree-index-và-phân-trang-sqlite-offset-so-với-keyset)
  - [2.3. Tìm kiếm toàn văn FTS4 và chỉ mục đảo](#23-tìm-kiếm-toàn-văn-fts4-và-chỉ-mục-đảo)
  - [2.4. Bộ nhớ Bitmap, Heap và áp lực Garbage Collection](#24-bộ-nhớ-bitmap-heap-và-áp-lực-garbage-collection)
  - [2.5. Cơ chế phát lại Flow của Room và tính ổn định trong Jetpack Compose](#25-cơ-chế-phát-lại-flow-của-room-và-tính-ổn-định-trong-jetpack-compose)
  - [2.6. Chu trình khởi động Android, JIT/AOT, R8 và Baseline Profile](#26-chu-trình-khởi-động-android-jitaot-r8-và-baseline-profile)
- [CHƯƠNG 3: THIẾT KẾ VÀ TRIỂN KHAI CÁC GIẢI PHÁP TỐI ƯU TRÊN BILLLOCKET](#chương-3-thiết-kế-và-triển-khai-các-giải-pháp-tối-ưu-trên-billlocket)
  - [3.1. Hạ tầng đo lường và cơ chế tách đóng góp bằng PerfFlags](#31-hạ-tầng-đo-lường-và-cơ-chế-tách-đóng-góp-bằng-perfflags)
  - [3.2. Nhóm kỹ thuật 1: Phân trang Paging 3 và Keyset Pagination](#32-nhóm-kỹ-thuật-1-phân-trang-paging-3-và-keyset-pagination)
  - [3.3. Nhóm kỹ thuật 2: Tối ưu truy vấn SQLite, FTS4 tiếng Việt và EXPLAIN QUERY PLAN](#33-nhóm-kỹ-thuật-2-tối-ưu-truy-vấn-sqlite-fts4-tiếng-việt-và-explain-query-plan)
  - [3.4. Nhóm kỹ thuật 3: Giảm phát lại Flow, đẩy tổng hợp xuống SQL và ổn định Compose](#34-nhóm-kỹ-thuật-3-giảm-phát-lại-flow-đẩy-tổng-hợp-xuống-sql-và-ổn-định-compose)
  - [3.5. Nhóm kỹ thuật 4: Tối ưu thời gian khởi động và đóng gói](#35-nhóm-kỹ-thuật-4-tối-ưu-thời-gian-khởi-động-và-đóng-gói)
  - [3.6. Điều chỉnh so với kế hoạch ban đầu](#36-điều-chỉnh-so-với-kế-hoạch-ban-đầu)
  - [3.7. Tổng hợp các kỹ thuật tối ưu](#37-tổng-hợp-các-kỹ-thuật-tối-ưu)
- [CHƯƠNG 4: THỰC NGHIỆM VÀ ĐÁNH GIÁ KẾT QUẢ](#chương-4-thực-nghiệm-và-đánh-giá-kết-quả)
  - [4.1. Môi trường thử nghiệm, bộ dữ liệu và công cụ đo](#41-môi-trường-thử-nghiệm-bộ-dữ-liệu-và-công-cụ-đo)
  - [4.2. Kết quả đo sơ bộ trên Emulator API 37](#42-kết-quả-đo-sơ-bộ-trên-emulator-api-37)
  - [4.3. Kết quả đối sánh trước/sau trên thiết bị thật](#43-kết-quả-đối-sánh-trướcsau-trên-thiết-bị-thật)
  - [4.4. Tính khả thi và hạn chế](#44-tính-khả-thi-và-hạn-chế)
- [CHƯƠNG 5: KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN](#chương-5-kết-luận-và-hướng-phát-triển)
  - [5.1. Kết quả đạt được](#51-kết-quả-đạt-được)
  - [5.2. Hướng phát triển](#52-hướng-phát-triển)
  - [5.3. Lời kết](#53-lời-kết)
- [TÀI LIỆU THAM KHẢO](#tài-liệu-tham-khảo)

---

## DANH MỤC HÌNH ẢNH

- **Hình 1.1.** Giao diện màn hình chính (Home) của BillLocket với bộ dữ liệu D3 (50.000 giao dịch)
- **Hình 1.2.** Màn hình Tìm kiếm ở trạng thái đang tải sau 7 giây trước tối ưu tại D3 (50.000 giao dịch)
- **Hình 3.1.** Màn hình điều khiển bật/tắt kỹ thuật tối ưu (`PerfControlActivity`) và nhật ký thời gian thực thi
- **Hình 3.2.** Màn hình Tìm kiếm hiển thị kết quả tại D3 (50.000 giao dịch) sau khi tối ưu truy vấn SQL

---

## DANH MỤC BẢNG BIỂU

- **Bảng 1.1.** Công nghệ cốt lõi của ứng dụng BillLocket
- **Bảng 1.2.** Các điểm nghẽn hiệu năng đã xác định trong mã nguồn trước tối ưu
- **Bảng 1.3.** Mục tiêu kỹ thuật (KPIs) và giả thuyết kiểm chứng
- **Bảng 3.1.** Ánh xạ giữa bốn nhóm kỹ thuật báo cáo và mã hạng mục trong kế hoạch đo ban đầu
- **Bảng 3.2.** Các điều chỉnh và kỹ thuật bổ sung so với kế hoạch ban đầu
- **Bảng 3.3.** Tóm tắt các kỹ thuật tối ưu triển khai trên BillLocket
- **Bảng 4.1.** Thông số môi trường và thiết bị thử nghiệm
- **Bảng 4.2.** Cấu trúc ba bộ dữ liệu thử nghiệm D1, D2, D3
- **Bảng 4.3.** Danh sách kịch bản đo hiệu năng S1–S9
- **Bảng 4.4.** Công cụ đo và loại build tương ứng cho từng chỉ số
- **Bảng 4.5.** Kết quả đo S8 (thời gian truy vấn thuần DAO/Repository) trên Emulator API 37 theo quy mô D1–D3
- **Bảng 4.6.** Kết quả Macrobenchmark trạng thái baseline trên Emulator API 37 theo quy mô D1–D3
- **Bảng 4.7.** Bảng A — Đối sánh trước/sau theo mức dữ liệu D1–D3 trên thiết bị thật (trung vị)
- **Bảng 4.8.** Bảng B — Đóng góp lũy tiến của từng kỹ thuật tối ưu tại D2 trên thiết bị thật

---

## DANH MỤC TỪ VIẾT TẮT

| Từ viết tắt | Diễn giải |
| --- | --- |
| AOT | Ahead-of-Time (biên dịch trước khi chạy) |
| APK / AAB | Android Package / Android App Bundle |
| ART | Android Runtime |
| BOM | Bill of Materials |
| DAO | Data Access Object |
| DEX | Dalvik Executable |
| EQP | `EXPLAIN QUERY PLAN` (kế hoạch thực thi truy vấn của SQLite) |
| FPS | Frames Per Second (số khung hình mỗi giây) |
| FTS4 | Full-Text Search phiên bản 4 của SQLite |
| GC | Garbage Collection (thu gom rác bộ nhớ) |
| JIT | Just-in-Time (biên dịch trong lúc chạy) |
| KPI | Key Performance Indicator (chỉ số mục tiêu kỹ thuật) |
| MVVM / UDF | Model–View–ViewModel / Unidirectional Data Flow |
| NFD | Normalization Form Canonical Decomposition (chuẩn tách dấu Unicode) |
| OOM | Out of Memory (tràn bộ nhớ) |
| P50 / P90 / P99 | Phân vị thứ 50 (trung vị), thứ 90 và thứ 99 |
| PSS / RSS | Proportional Set Size / Resident Set Size |
| TTID / TTFD | Time To Initial Display / Time To Full Display |
| VSYNC | Vertical Synchronization (tín hiệu đồng bộ quét màn hình) |
| WAL | Write-Ahead Logging |

---

## LỜI MỞ ĐẦU

### 1. Tính cấp thiết của đề tài

Ứng dụng quản lý chi tiêu cá nhân hoạt động theo mô hình *offline-first* lưu trữ toàn bộ lịch sử tài chính ngay trên thiết bị di động. Khác với các ứng dụng tin tức hay thương mại điện tử vốn chỉ nhận một trang dữ liệu ngắn từ máy chủ, ứng dụng *offline-first* tích lũy dữ liệu liên tục qua nhiều năm sử dụng. Khi số lượng giao dịch tăng từ vài trăm lên hàng chục nghìn bản ghi kèm hàng chục nghìn ảnh hóa đơn và tọa độ địa lý, toàn bộ gánh nặng lọc, sắp xếp, tìm kiếm toàn văn, tổng hợp thống kê và giải mã ảnh đều dồn lên CPU, RAM và bộ lưu trữ cục bộ của điện thoại.

Ở giai đoạn xây dựng tính năng với tập dữ liệu thử nghiệm nhỏ (vài chục đến vài trăm bản ghi), nhiều quyết định cài đặt đơn giản như nạp toàn bộ bảng vào bộ nhớ rồi xử lý bằng ngôn ngữ ứng dụng (Kotlin) thường không bộc lộ độ trễ rõ rệt. Tuy nhiên, khi dữ liệu tăng lên 10.000–50.000 giao dịch, độ phức tạp tuyến tính hoặc bậc cao sẽ nhanh chóng vượt quá ngân sách khung hình ($16{,}67\text{ ms}$ ở 60 Hz hoặc $8{,}33\text{ ms}$ ở 120 Hz), làm tăng đột biến bộ nhớ heap, kích hoạt thu gom rác liên tục và kéo dài thời gian khởi động. Vì vậy, việc khảo sát có hệ thống và áp dụng các kỹ thuật tối ưu chuyên sâu trên Android là yêu cầu thiết yếu để ứng dụng duy trì khả năng sử dụng lâu dài.

### 2. Đặt vấn đề tại ứng dụng BillLocket

**BillLocket** là ứng dụng nhật ký tài chính cá nhân *offline-first* theo hướng *photo-first* trên Android, viết bằng Kotlin, Jetpack Compose và Room (SQLite). Ứng dụng cho phép người dùng ghi lại thu chi kèm ảnh, xem lịch ký ức theo tháng, thống kê theo danh mục, định vị ảnh giao dịch trên bản đồ và hiển thị nhanh trên màn hình chính thông qua Glance Widget.

Qua rà soát mã nguồn và đo sơ bộ bằng bộ kiểm thử truy vấn thuần (S8) cùng Macrobenchmark trên bộ dữ liệu mô phỏng (1.000, 10.000 và 50.000 giao dịch), nhóm ghi nhận bốn vấn đề nghiêm trọng trước khi tối ưu:

- **Nạp toàn bộ dữ liệu vào bộ nhớ khi phân trang và tìm kiếm:** Hàm `TransactionRepositoryImpl.page()` gọi `transactionDao.listActive()` để nạp toàn bộ giao dịch kèm ảnh (`@Relation`) vào RAM rồi mới lọc, sắp xếp và cắt trang bằng Kotlin. Thời gian thực thi tăng tuyến tính từ **89,54 ms** ở 1.000 giao dịch lên **612,18 ms** ở 10.000 giao dịch và **5.120,86 ms** (hơn 5 giây) ở 50.000 giao dịch; riêng thao tác `dao.listActive()` tiêu tốn tới **37.440 KB** ($\approx 36{,}6\text{ MB}$) Java heap ở 50.000 giao dịch. Màn hình Tìm kiếm mất hơn 7 giây vẫn ở trạng thái chờ tải.
- **Bỏ quên chỉ mục tìm kiếm toàn văn (FTS4) và chỉ mục bảng:** Dù cơ sở dữ liệu đã khai báo bảng ảo FTS4 `transaction_search` và năm chỉ mục trên `transactions`, luồng tìm kiếm vẫn duyệt chuỗi bằng `String.contains()` trong Kotlin, còn truy vấn lấy ảnh đại diện cho widget phải sắp xếp toàn bộ bảng ảnh hoặc tải mọi giao dịch từ ngày 0 (`widget.latestFallback` mất **4.133,20 ms** ở 50.000 giao dịch).
- **Phát lại `Flow` dư thừa và tính toán tổng hợp trên tầng ứng dụng:** `observeCalendar()` nạp toàn bộ giao dịch của tháng kèm ảnh để cộng tổng trong Kotlin và phát lại mỗi khi bảng `transactions` thay đổi (kể cả khi ghi dữ liệu vào tháng khác); `observeWidgetPhoto()` quan sát toàn bộ bảng đang hoạt động chỉ để lấy một ảnh mới nhất; `observeMapPhotos()` gọi lại `categoryDao.listAll()` ở mỗi lần phát.
- **Cấu hình đóng gói và khởi động chưa tối ưu:** Bản phát hành (`release`) chưa bật R8 (`isMinifyEnabled = false`), chưa có Baseline Profile cho ART và còn thực thi kiểm tra khôi phục tệp sao lưu đồng bộ trong khối `init` của `AndroidPortableBackup` ngay khi `MainApplication` khởi tạo trên luồng chính.

### 3. Mục tiêu và nhiệm vụ nghiên cứu

Mục tiêu của đề tài là khảo sát nguyên nhân gốc rễ của các điểm nghẽn hiệu năng trên BillLocket theo trục quy mô dữ liệu (1.000 / 10.000 / 50.000 giao dịch), triển khai bốn nhóm kỹ thuật tối ưu chuẩn Android và xây dựng quy trình đo đạc lặp lại, tách biệt đóng góp của từng kỹ thuật. Các nhiệm vụ cụ thể gồm:

- **Nhiệm vụ 1:** Phân tích kiến trúc hệ thống BillLocket, nền tảng thực thi (ART, Jetpack Compose, Room/SQLite) và hệ thống hóa cơ sở lý thuyết về frame budget, độ phức tạp truy vấn B-Tree/Keyset/FTS4, bộ nhớ Bitmap, cơ chế phát lại `Flow`, tính ổn định Compose và quy trình khởi động Android.
- **Nhiệm vụ 2:** Xây dựng hạ tầng đo hiệu năng có khả năng tái lập gồm build type `benchmark`, bộ sinh dữ liệu cố định (`PerfDatasetGenerator`), `PerfFlags` bật/tắt từng kỹ thuật trên cùng một tệp APK, các đoạn trace (`PerfTrace`), bộ đo Macrobenchmark và kiểm thử đo truy vấn thuần S8.
- **Nhiệm vụ 3:** Triển khai và kiểm chứng bốn nhóm kỹ thuật tối ưu: (1) phân trang Paging 3 kết hợp Keyset Pagination; (2) tối ưu truy vấn SQLite gồm index, FTS4 bỏ dấu tiếng Việt, đánh giá bảng ảnh đại diện tính sẵn và `EXPLAIN QUERY PLAN`; (3) giảm phát lại `Flow`, đẩy tổng hợp xuống SQL và ổn định Compose; (4) tối ưu khởi động với R8, Baseline Profile và khởi tạo trì hoãn.
- **Nhiệm vụ 4:** Thực nghiệm so sánh trước/sau trên ba mức dữ liệu D1–D3, đánh giá mức đóng góp riêng lẻ của từng kỹ thuật, phân tích tính khả thi và hạn chế, đồng thời biên soạn hướng dẫn đo tái lập trên thiết bị thật.

### 4. Đối tượng và phạm vi nghiên cứu

- **Đối tượng nghiên cứu:** Tầng truy cập dữ liệu cục bộ (Room/SQLite), luồng dữ liệu phản ứng (`Kotlin Flow`/`StateFlow`), cơ chế tái cấu trúc giao diện Jetpack Compose và chu trình khởi động/đóng gói ứng dụng Android trên BillLocket.
- **Phạm vi nghiên cứu:** Tập trung vào các luồng trọng yếu chịu tác động trực tiếp từ quy mô dữ liệu lớn: khởi động ứng dụng (S1, S2), màn hình chính với lịch ảnh tháng (S3), tìm kiếm giao dịch (S3, S4), chuyển đổi màn hình Thống kê và Bản đồ (S5, S6), cập nhật Widget (S7), thời gian thực thi truy vấn DAO/Repository (S8) và kích thước gói cài đặt APK (S9).
- **Ngoài phạm vi nghiên cứu:** Bảo mật dữ liệu, tiêu thụ điện năng/pin, pipeline AI/OCR nhận diện hóa đơn, đồng bộ đám mây, tối ưu GPU Overdraw, cải tổ Image Pipeline (ứng dụng đã chuẩn hóa ảnh khi nhập và cache bằng Coil) và nâng cấp Compose BOM `2023.08.00` (tránh làm lẫn tác động giữa nâng phiên bản thư viện và kỹ thuật tối ưu mã nguồn).

### 5. Phương pháp nghiên cứu và bố cục

Đề tài kết hợp phân tích lý thuyết (độ phức tạp thuật toán truy vấn, ngân sách khung hình, mô hình bộ nhớ và chu trình khởi động ART) với thực nghiệm định lượng trước/sau. Khác với cách đo chỉ gộp toàn bộ tối ưu vào một lần so sánh đơn lẻ, quy trình đo của nhóm bổ sung cơ chế chuyển mạch `PerfFlags` để tách đóng góp từng kỹ thuật, đo lặp nhiều lần và báo cáo trung vị (P50) cùng phân vị P90 trên ba mốc quy mô dữ liệu 1.000, 10.000 và 50.000 giao dịch.

Bố cục báo cáo gồm năm chương:

- **Chương 1:** Tổng quan hệ thống BillLocket, nền tảng thực thi, hiện trạng điểm nghẽn và mục tiêu kỹ thuật.
- **Chương 2:** Cơ sở lý thuyết về dựng hình Compose, truy vấn SQLite/FTS4, bộ nhớ Bitmap, `Flow` trong Room và chu trình khởi động Android.
- **Chương 3:** Thiết kế, triển khai bốn nhóm kỹ thuật tối ưu trên mã nguồn và các điều chỉnh so với kế hoạch ban đầu.
- **Chương 4:** Thiết lập thực nghiệm, công cụ đo, kết quả sơ bộ trên emulator, khung đối sánh trên thiết bị thật cùng đánh giá hạn chế.
- **Chương 5:** Kết luận và hướng phát triển.

---

## CHƯƠNG 1: TỔNG QUAN HỆ THỐNG VÀ BỐI CẢNH DỰ ÁN BILLLOCKET

### 1.1. Hệ thống BillLocket

BillLocket là ứng dụng quản lý tài chính cá nhân hoạt động hoàn toàn ngoại tuyến (*offline-first*), trong đó Room (SQLite) là nguồn dữ liệu duy nhất (*single source of truth*) cho các bản ghi tài chính và siêu dữ liệu ảnh, còn tệp ảnh thực tế được lưu trong thư mục riêng do ứng dụng quản lý. Ứng dụng tổ chức mã nguồn theo kiến trúc phân lớp hướng vào miền nghiệp vụ (*clean-layered MVVM/UDF*):

```mermaid
flowchart TB
    UI["Presentation: Jetpack Compose Screens & Glance Widgets"] --> VM["ViewModels (StateFlow / Action / Effect)"]
    VM --> UC["Domain: Use Cases & Validators (Kotlin thuần)"]
    UC --> REPO["Domain: Repository Contracts"]
    REPO --> IMPL["Data: Repository Implementations"]
    IMPL --> ROOM[("Room / SQLite (billlocket.db)")]
    IMPL --> MEDIA["App-owned Media Storage (JPEG)"]
    IMPL --> PREF["SharedPreferences / Draft Store"]
    VM --> PLAT["Platform: CameraX, Maps, Speech, ML Kit, WorkManager"]
```

Cơ sở dữ liệu `billlocket.db` gồm tám bảng: `accounts`, `categories`, `transactions`, `transaction_images` (lưu thứ tự ảnh và tọa độ tùy chọn cho từng ảnh), `transfers`, `budgets`, `budget_threshold_events` và bảng ảo toàn văn `transaction_search` (`@Fts4`).

| Thành phần | Công nghệ / Phiên bản |
| --- | --- |
| Ngôn ngữ | Kotlin 2.0.21 |
| Giao diện | Jetpack Compose (BOM `2023.08.00`), Material 3 (`1.3.2`) |
| Kiến trúc UI | Single Activity, Navigation Compose `2.7.3`, MVVM/UDF |
| Bất đồng bộ | Kotlin Coroutines, `Flow`, `StateFlow` |
| Cơ sở dữ liệu | Room `2.7.1`, KSP `2.0.0-1.0.23`, SQLite |
| Dependency Injection | Dagger Hilt `2.51.1` |
| Xử lý ảnh & Camera | CameraX `1.4.2`, Coil 3 (`3.0.4`), ExifInterface `1.3.7` |
| Bản đồ & AI cục bộ | Google Maps Compose `6.1.2`, ML Kit Image Labeling `17.0.9` |
| Widget & Tác vụ nền | Jetpack Glance `1.1.1`, WorkManager `2.10.2` |
| Đo lường hiệu năng | Macrobenchmark `1.5.0`, UIAutomator `2.3.0`, Tracing `1.2.0` |
| Công cụ build | Gradle `8.11.1`, AGP `8.9.0`, JDK 17, `minSdk 26` / `targetSdk 35` |

*Bảng 1.1. Công nghệ cốt lõi của ứng dụng BillLocket*

**Các thành phần đã được thiết kế tốt sẵn trong hiện trạng:** Trước khi tối ưu, mã nguồn đã có một số quyết định đúng đắn đóng vai trò điểm đối chứng:
1. `InsightsRepositoryImpl.observePeriod()` (`data/repository/FinancialRepositories.kt`) đã đẩy các phép tổng hợp xuống SQL (`periodTotals`, `categoryTotals`, `dayTotals`) thay vì tính trong Kotlin.
2. `AndroidMediaStore.normalize()` (`media/AndroidMediaStore.kt`) đã chuẩn hóa ảnh khi nhập/chụp bằng cách giới hạn cạnh dài tối đa `2560 px` (dự phòng `2048 px`), nén JPEG chất lượng 88% (tối đa 4 MB) và giải phóng Bitmap trung gian bằng `recycle()`.
3. `MainApplication` cấu hình Coil 3 sử dụng bộ nhớ đệm RAM 25% và bộ nhớ đệm đĩa 512 MB; widget giải mã ảnh qua `decodeWidgetBitmap()` với `inSampleSize` giới hạn cạnh dài 160–320 px.
4. `TransactionSearchViewModel` đã áp dụng cơ chế trì hoãn gõ (*debounce*) 250 ms (`delay(250)`) và hủy coroutine cũ (`searchJob?.cancel()`) khi người dùng nhập từ khóa liên tục.

### 1.2. Nền tảng thực thi: Android Runtime, Jetpack Compose và Room/SQLite

#### 1.2.1. Android Runtime (ART) và mô hình luồng

Ứng dụng Android chạy trên máy ảo Android Runtime (ART). Khi ứng dụng mới cài đặt mà chưa có hồ sơ biên dịch, mã DEX ban đầu được thông dịch hoặc biên dịch *Just-in-Time* (JIT) trong lúc chạy, gây tốn CPU ngay ở pha khởi động và các thao tác cuộn đầu tiên. Khi thiết bị nhàn rỗi hoặc khi ứng dụng cung cấp *Baseline Profile*, ART biên dịch trước (*Ahead-of-Time*, AOT) các lớp và phương thức nóng thành mã máy gốc, giúp giảm mạnh thời gian khởi động và giảm jank.

Về luồng thực thi, BillLocket sử dụng bốn nhóm luồng chính:
- **Main Thread (UI Thread):** Nhận sự kiện cảm ứng, chạy các pha Compose (Composition, Layout, Draw) và cập nhật trạng thái UI. Mọi tác vụ I/O hoặc xử lý tập dữ liệu lớn trên luồng này đều trực tiếp gây mất khung hình.
- **RenderThread:** Nhận danh sách lệnh vẽ (*display list*) từ Main Thread và gửi tới GPU để raster hóa.
- **Room Query / Transaction Executor và `Dispatchers.IO`:** Thực thi truy vấn SQLite, đọc/ghi tệp ảnh và sao lưu ngoài luồng chính.
- **Default Dispatcher:** Chạy các thao tác xử lý CPU (như gom nhóm hoặc biến đổi danh sách lớn nếu không đẩy xuống SQLite).

#### 1.2.2. Jetpack Compose và Room

Jetpack Compose chuyển đổi trạng thái (`StateFlow`) thành giao diện qua ba pha: *Composition* (xác định cây giao diện cần hiển thị), *Layout* (đo kích thước và đặt vị trí) và *Drawing* (ghi lệnh vẽ). Nhờ trình biên dịch Compose, các composable có tham số ổn định (*stable*) và không thay đổi giá trị có thể được bỏ qua (*skipped*) khi cha tái cấu trúc.

Room là lớp trừu tượng trên SQLite. Các hàm `suspend` thực thi truy vấn một lần trên luồng nền, trong khi các hàm trả về `Flow<T>` đăng ký trình theo dõi `InvalidationTracker` ở mức bảng để tự động chạy lại truy vấn mỗi khi bất kỳ giao dịch ghi nào tác động vào bảng liên quan.

### 1.3. Các điểm nghẽn hiệu năng trước tối ưu

Đối chiếu toàn bộ mã nguồn với kiến trúc dữ liệu ở quy mô 10.000–50.000 giao dịch, nhóm xác định tám nhóm điểm nghẽn (H1–H8), tổng hợp trong Bảng 1.2.

| Mã | Vị trí mã nguồn | Mô tả điểm nghẽn | Tác động khi dữ liệu lớn (10k–50k) |
| --- | --- | --- | --- |
| H1 | `TransactionRepositoryImpl.kt` `page()` | Gọi `transactionDao.listActive()` nạp **toàn bộ** giao dịch kèm ảnh (`@Transaction` + `@Relation`), ánh xạ sang domain rồi mới lọc, sắp xếp và cắt trang bằng Kotlin (chỉ lấy tối đa 200 dòng). | Màn Home, Search và Insights đều gọi `page()`; chi phí $O(N \log N)$, tốn ~37 MB Java heap ở 50k giao dịch. |
| H2 | `TransactionRepositoryImpl.kt` `matches()` | Tìm kiếm ghi chú bằng `note.contains(..., ignoreCase)` trong bộ nhớ, bỏ qua bảng FTS4 `transaction_search` dù vẫn ghi vào bảng này khi tạo/sửa giao dịch. | Quét tuyến tính $O(N)$ trên toàn bộ bảng, không phân biệt/bỏ dấu tiếng Việt nhất quán. |
| H3 | `Daos.kt` `pageFiltered()`, `searchFiltered()` | Đã tồn tại các truy vấn SQL phân trang và `MATCH` nhưng không được gọi ở đâu (mã chết). | Lãng phí cấu trúc chỉ mục đã thiết kế sẵn. |
| H4 | `TransactionRepositoryImpl.kt` `observeWidgetPhoto()` | Quan sát `transactionDao.observeActive()` (toàn bộ bảng kèm ảnh) chỉ để lấy **1** ảnh mới nhất; phát lại mỗi khi bất kỳ giao dịch nào thay đổi. | Widget tiêu tốn CPU/RAM theo $O(N)$ sau mỗi lần ghi dữ liệu. |
| H5 | `TransactionRepositoryImpl.kt` `widgetPhotoCandidates()` | Gọi `transactionDao.listActive()` chỉ để lập bảng ánh xạ `categoryId`, dù `projectionDao.widgetCandidates(limit)` đã có `LIMIT`. | Mất toàn bộ lợi ích của `LIMIT`; thời gian tăng tuyến tính lên > 4,2 giây ở 50k. |
| H6 | `TransactionRepositoryImpl.kt` `observeCalendar()` | Nạp toàn bộ `TransactionWithImages` của tháng, lọc danh mục và tính tổng thu/chi trong Kotlin; gọi `settings.first()` ở mỗi lần phát và không lọc phát lại thừa. | Tốn CPU mỗi khi đổi tháng hoặc ghi dữ liệu ở tháng khác. |
| H7 | `TransactionRepositoryImpl.kt` `observeMapPhotos()` | Khi không chọn khoảng ngày, truy vấn khoảng $\pm 1$ triệu năm (toàn bộ bảng); gọi `categoryDao.listAll()` lại ở mỗi lần phát. | Màn Bản đồ chậm và phát lại dư thừa khi nhiều ảnh gắn tọa độ. |
| H8 | `app/build.gradle.kts`, `MainApplication.kt`, `AndroidPortableBackup.kt` | Chưa bật R8 (`isMinifyEnabled = false`), chưa có Baseline Profile; `AndroidPortableBackup` chạy `recoverInterruptedImports()` (I/O đĩa) ngay trong `init` khi Hilt inject vào `MainApplication`. | Thời gian khởi động lạnh (TTID/TTFD) chậm, dung lượng APK lớn. |

*Bảng 1.2. Các điểm nghẽn hiệu năng đã xác định trong mã nguồn trước tối ưu*

Hình 1.1 và Hình 1.2 minh họa trạng thái thực tế của ứng dụng trên emulator với bộ dữ liệu D3 (50.000 giao dịch, 29.867 ảnh) trước khi tối ưu: màn hình Home vẫn tải được lưới lịch tháng nhờ truy vấn giới hạn theo khoảng ngày, trong khi màn hình Tìm kiếm vẫn kẹt ở thanh tiến trình tải sau 7 giây do `page()` phải đọc toàn bộ 50.000 bản ghi vào bộ nhớ.

<div align="center">
<img src="../assets/perf/baseline-emulator-api37/n50000-home-2s.png" width="280" alt="Màn hình Home với bộ dữ liệu D3 (50.000 giao dịch)" />
</div>

*Hình 1.1. Giao diện màn hình chính (Home) của BillLocket với bộ dữ liệu D3 (50.000 giao dịch)*

<div align="center">
<img src="../assets/perf/baseline-emulator-api37/n50000-search-loading-7s.png" width="280" alt="Màn hình Tìm kiếm đang tải sau 7 giây trước tối ưu tại D3" />
</div>

*Hình 1.2. Màn hình Tìm kiếm ở trạng thái đang tải sau 7 giây trước tối ưu tại D3 (50.000 giao dịch)*

### 1.4. Mục tiêu kỹ thuật (KPIs)

Các mục tiêu trong Bảng 1.3 là giả thuyết kỹ thuật dùng để định hướng thiết kế và kiểm chứng thực nghiệm ở Chương 4, không phải số liệu cam kết trước khi đo.

| Nhóm chỉ số | Kịch bản liên quan | Mục tiêu kỳ vọng (ở mức dữ liệu D2–D3) |
| --- | --- | --- |
| Thời gian truy vấn `page()` | S8, S1, S4 | Giảm trên 90% so với bản gốc; thời gian gần như không tăng theo $N$ từ 1k đến 50k. |
| Độ trễ tìm kiếm ghi chú | S4, S8 | Giảm trên 80% ở trường hợp từ khóa hiếm/không khớp; hỗ trợ không phân biệt hoa/thường và dấu tiếng Việt. |
| Tổng hợp lịch và truy vấn Widget | S3, S7, S8 | Giảm thời gian tổng hợp tháng và truy vấn widget về mức vài mili-giây; loại bỏ phát lại `Flow` khi dữ liệu ngoài phạm vi thay đổi. |
| Độ mượt khung hình và bộ nhớ | S3, S5, S6 | Giảm `frameDurationCpuMs` P90 và tỷ lệ khung hình jank; giữ Java heap khi mở danh sách dài ổn định, không tỉ lệ tuyến tính với $N$. |
| Khởi động và kích thước APK | S1, S2, S9 | Giảm TTID/TTFD khởi động lạnh khoảng 20–40% nhờ R8, Baseline Profile và trì hoãn khởi tạo; giảm kích thước APK phát hành. |

*Bảng 1.3. Mục tiêu kỹ thuật (KPIs) và giả thuyết kiểm chứng*

---

## CHƯƠNG 2: CƠ SỞ LÝ THUYẾT VỀ TỐI ƯU TẦNG DỮ LIỆU, LUỒNG PHẢN ỨNG VÀ KHỞI ĐỘNG ỨNG DỤNG ANDROID

> *Ghi chú phạm vi chương:* Chương này trình bày các nguyên lý lý thuyết, mô hình độ phức tạp và công thức chuẩn theo tài liệu chính thức của Android Developers, SQLite và Kotlin. Toàn bộ cấu hình triển khai và số liệu thực nghiệm của BillLocket được tách riêng sang Chương 3 và Chương 4.

### 2.1. Quy trình dựng hình Jetpack Compose, Frame Budget và hiện tượng Jank

Trên Android, hệ thống đồng bộ hiển thị gửi tín hiệu `VSYNC` định kỳ theo tần số quét $f$ của màn hình. Tại mỗi nhịp `VSYNC`, `Choreographer` kích hoạt chuỗi xử lý đầu vào, hoạt ảnh và dựng hình giao diện. Với Jetpack Compose, một khung hình trải qua ba pha trên Main Thread (*Composition → Layout → Drawing*) trước khi `RenderThread` chuyển danh sách lệnh vẽ sang GPU để raster hóa và tổng hợp lên màn hình.

Ngân sách thời gian tối đa (*frame budget*) cho mỗi khung hình ở màn hình 60 Hz là:

$$\Delta t_{\text{frame}}(60\text{ Hz}) = \frac{1000\text{ ms}}{60} \approx 16{,}67\text{ ms} \qquad (2.1)$$

Ở màn hình có tần số quét 120 Hz, ngân sách thời gian giảm xuống một nửa:

$$\Delta t_{\text{frame}}(120\text{ Hz}) = \frac{1000\text{ ms}}{120} \approx 8{,}33\text{ ms} \qquad (2.2)$$

Tổng quát cho màn hình có tần số quét $f\text{ (Hz)}$:

$$\Delta t_{\text{frame}}(f) = \frac{1000}{f}\text{ (ms)} \qquad (2.3)$$

Nếu ứng dụng và hệ thống không hoàn tất việc chuẩn bị khung hình trước thời hạn `VSYNC` kế tiếp, khung hình đó bị bỏ qua (*dropped frame*) và khung hình cũ bị giữ lại thêm ít nhất một chu kỳ quét. Khi hiện tượng này lặp lại trong lúc cuộn danh sách hoặc chuyển màn hình, người dùng cảm nhận sự khựng hình gọi là **jank**. Việc đo đạc bằng `FrameTimingMetric` ghi nhận cả `frameDurationCpuMs` (thời gian CPU dựng khung hình) và `frameOverrunMs` (mức vượt quá hạn chót khung hình; giá trị dương biểu thị khung hình bị trễ).

### 2.2. Độ phức tạp truy vấn, B-Tree Index và phân trang SQLite (OFFSET so với Keyset)

SQLite tổ chức bảng và chỉ mục (*index*) dưới dạng cấu trúc cây cân bằng **B-Tree** (bảng chính dùng B+Tree theo `rowid`, chỉ mục phụ lưu khóa sắp xếp cùng `rowid` tham chiếu). Nhờ cấu trúc phân tầng theo trang đĩa, thao tác tìm kiếm một khóa trên cây có $N$ bản ghi tốn số phép so sánh tỉ lệ với chiều cao cây $O(\log N)$.

#### 2.2.1. Nạp toàn bộ vào bộ nhớ so với truy vấn có chỉ mục và giới hạn

Giả sử bảng chứa $N$ bản ghi và giao diện chỉ cần hiển thị $k$ bản ghi mới nhất ($k \ll N$). Nếu tầng ứng dụng nạp toàn bộ bảng vào RAM, ánh xạ đối tượng, lọc rồi sắp xếp lại bằng thuật toán sắp xếp tổng quát (như TimSort trong JVM/Kotlin), chi phí thời gian là:

$$T_{\text{load-all}}(N) = O(N) + O(N \log N) = O(N \log N) \qquad (2.4)$$

Đồng thời, chi phí bộ nhớ tạm thời cũng tăng tuyến tính $S_{\text{load-all}}(N) = O(N)$, kéo theo áp lực cấp phát đối tượng lớn và thu gom rác.

Ngược lại, khi đẩy toàn bộ mệnh đề `WHERE`, `ORDER BY` và `LIMIT k` xuống SQLite cùng một chỉ mục phù hợp thứ tự sắp xếp, bộ máy truy vấn định vị điểm bắt đầu trên B-Tree rồi duyệt tuần tự đúng $k$ phần tử kế tiếp và dừng ngay lập tức:

$$T_{\text{indexed}}(N, k) = O(\log N + k) \qquad (2.5)$$

Khi $k$ là hằng số nhỏ (ví dụ 50 hoặc 200), thời gian thực thi gần như không đổi ngay cả khi $N$ tăng gấp 50 lần.

#### 2.2.2. Phân trang OFFSET so với Keyset Pagination

Có hai chiến lược phân trang phổ biến trên SQLite:

1. **Phân trang bằng `LIMIT k OFFSET (p · k)`:** Để lấy trang thứ $p$ (tính từ 0), SQLite vẫn phải duyệt qua toàn bộ $p \cdot k$ bản ghi đầu tiên chỉ để loại bỏ chúng trước khi trả về $k$ bản ghi tiếp theo:

$$T_{\text{offset}}(N, p, k) = O(\log N + p \cdot k) \qquad (2.6)$$

   Ngoài độ phức tạp tăng tuyến tính theo độ sâu trang $p$, phân trang `OFFSET` còn gặp hiện tượng lệch trang (*drift*): nếu có bản ghi mới được chèn vào đầu danh sách giữa hai lần cuộn, các phần tử ở ranh giới trang bị dịch chuyển và xuất hiện trùng lặp.

2. **Phân trang Keyset (Seek Method):** Thay vì đếm số dòng cần bỏ qua, truy vấn sử dụng giá trị khóa sắp xếp của phần tử cuối cùng ở trang trước — gọi là con trỏ (*cursor*) — làm điều kiện tìm kiếm trực tiếp trên B-Tree. Với thứ tự giảm dần theo khóa tổ hợp `(occurred_at DESC, id DESC)`, điều kiện khóa của trang kế tiếp là:

   `(occurred_at < :cursorTime) OR (occurred_at = :cursorTime AND id < :cursorId)`

   Vì B-Tree đã sắp xếp theo đúng cặp khóa này, SQLite nhảy thẳng tới vị trí con trỏ rồi đọc tiếp $k$ bản ghi:

$$T_{\text{keyset}}(N, k) = O(\log N + k) \qquad (2.7)$$

   Chi phí giữ nguyên bất kể người dùng đang ở trang đầu hay trang thứ hàng trăm, đồng thời kết quả ổn định khi có thêm bản ghi mới phía trên. Để kiểm tra sự tồn tại của trang kế tiếp mà không cần chạy thêm truy vấn `COUNT(*)`, kỹ thuật chuẩn là yêu cầu `LIMIT (k + 1)`: nếu nhận đủ $k + 1$ dòng thì trả về $k$ dòng đầu và tạo con trỏ từ dòng thứ $k$.

#### 2.2.3. Kế hoạch thực thi truy vấn (`EXPLAIN QUERY PLAN`)

SQLite cung cấp câu lệnh `EXPLAIN QUERY PLAN` (EQP) để hiển thị chiến lược truy cập dữ liệu mà bộ tối ưu (*query planner*) lựa chọn:
- `SCAN table`: duyệt toàn bộ bảng ($O(N)$), là dấu hiệu cảnh báo trên bảng lớn.
- `SEARCH table USING INDEX idx (...)`: tìm kiếm trực tiếp qua B-Tree ($O(\log N)$).
- `USE TEMP B-TREE FOR ORDER BY`: phải tạo cây tạm để sắp xếp lại kết quả thay vì tận dụng thứ tự sẵn có của chỉ mục.

Khi không có bảng thống kê `sqlite_stat1` (do không chạy `ANALYZE`), bộ tối ưu của SQLite đôi khi chọn nhầm chỉ mục có độ chọn lọc thấp (chẳng hạn cột `deleted_at IS NULL` đúng với hầu hết các dòng). Toán tử một ngôi `+` (viết `+deleted_at IS NULL`) vô hiệu hóa việc dùng chỉ mục trên cột đó mà không thay đổi ý nghĩa biểu thức, hướng bộ tối ưu đi theo chỉ mục sắp xếp `(occurred_at, id)`. Tương tự, `CROSS JOIN` trong SQLite có tác dụng cố định thứ tự kết bảng (*join order*) từ trái sang phải, tránh tình trạng bộ tối ưu duyệt bảng con lớn trước rồi phải dựng `TEMP B-TREE` để sắp xếp.

### 2.3. Tìm kiếm toàn văn FTS4 và chỉ mục đảo

Truy vấn chuỗi con `WHERE note LIKE '%keyword%'` buộc SQLite kiểm tra từng bản ghi do ký tự đại diện `%` ở đầu vô hiệu hóa tìm kiếm tiền tố trên B-Tree, dẫn tới chi phí $O(N \cdot L)$ với $L$ là độ dài trung bình của chuỗi ghi chú.

Tiện ích mở rộng **FTS4** (*Full-Text Search 4*) của SQLite xây dựng **chỉ mục đảo** (*inverted index*): mỗi văn bản được tách thành các từ (*token*) qua bộ tách từ (*tokenizer*), sau đó ánh xạ từng từ trong tập từ vựng kích thước $V$ tới danh sách các tài liệu (*docid/posting list*) chứa từ đó. Khi tìm kiếm với toán tử `MATCH`, bộ máy tra cứu từ khóa trên B-Tree của từ vựng rồi duyệt đúng $m$ bản ghi khớp:

$$T_{\text{FTS}}(V, m) = O(\log V + m) \qquad (2.8)$$

Với tiếng Việt, bộ tách từ mặc định `simple` của FTS4 chỉ chuyển chữ thường đối với ký tự ASCII (`A–Z`), không xử lý chữ hoa có dấu (như `À`, `Đ`, `Ê`) và không tự quy đổi giữa chữ có dấu và không dấu. Dù SQLite hỗ trợ `unicode61`, hành vi xử lý chữ `đ/Đ` vẫn không tự chuyển thành `d` và phụ thuộc phiên bản SQLite tích hợp trên từng thiết bị Android. Do đó, chuẩn hóa văn bản trước khi lập chỉ mục và trước khi truy vấn (chuyển chữ thường, thay `đ → d`, tách chuẩn Unicode NFD rồi loại bỏ dấu tổ hợp `\p{Mn}+`) cho phép tìm kiếm không phân biệt hoa/thường và dấu tiếng Việt một cách đồng nhất trên mọi phiên bản Android, trong khi vẫn giữ nguyên văn bản gốc để hiển thị ở bảng chính.

### 2.4. Bộ nhớ Bitmap, Heap và áp lực Garbage Collection

Trong ứng dụng giàu hình ảnh như nhật ký chi tiêu kèm ảnh hóa đơn, dung lượng tệp JPEG nén trên đĩa nhỏ hơn rất nhiều so với lượng bộ nhớ cần thiết sau khi giải mã thành Bitmap. Dung lượng thô của một ảnh Bitmap trong RAM phụ thuộc vào số điểm ảnh và số byte trên mỗi điểm ảnh:

$$\text{Memory}_{\text{Bitmap}} = W \times H \times \text{BytesPerPixel} \qquad (2.9)$$

Với cấu hình màu mặc định `ARGB_8888` trên Android (mỗi điểm ảnh gồm 4 kênh Alpha, Red, Green, Blue, mỗi kênh 8 bit = 4 byte):

$$\text{Memory}_{\text{ARGB\_8888}} = W \times H \times 4\text{ (byte)} \qquad (2.10)$$

Ví dụ, một ảnh có kích thước $1080 \times 1440\text{ px}$ sau khi giải mã ở độ phân giải đầy đủ chiếm:

$$\text{Memory}_{1080 \times 1440} = 1080 \times 1440 \times 4 = 6.220.800\text{ byte} \approx 6{,}22\text{ MB} \text{ (hay } 5{,}93\text{ MiB)} \qquad (2.11)$$

Từ Android 8.0 (API 26) trở lên, vùng đệm pixel của `Bitmap` được cấp phát trên **Native Heap**, còn đối tượng tham chiếu và các cấu trúc dữ liệu Kotlin/Java (như danh sách `TransactionWithImages` nạp từ Room) nằm trên **Java/ART Heap**. Cả hai vùng này đều đóng góp vào tổng bộ nhớ tiến trình (`TOTAL PSS` trong `dumpsys meminfo`). Việc liên tục cấp phát lượng lớn đối tượng tạm thời khi nạp toàn bộ bảng hoặc giải mã nhiều ảnh chưa hạ kích thước làm tăng tần suất **Garbage Collection (GC)**, tạo ra các khoảng dừng ngắn gây giật khung hình và làm tăng nguy cơ tiến trình bị hệ điều hành chấm dứt (*Low Memory Killer*) hoặc gặp lỗi tràn bộ nhớ (`OutOfMemoryError`).

### 2.5. Cơ chế phát lại Flow của Room và tính ổn định trong Jetpack Compose

#### 2.5.1. Theo dõi thay đổi ở mức bảng của Room `Flow`

Room hiện thực truy vấn phản ứng (`Flow<T>`) bằng cơ chế `InvalidationTracker` gắn trigger theo dõi thay đổi trên từng **bảng** SQLite (mức *table-level*, không phải mức dòng). Điều này dẫn tới hai hệ quả quan trọng:
1. Bất kỳ thao tác `INSERT`, `UPDATE`, `DELETE` nào vào bảng `transactions` đều làm mất hiệu lực và kích hoạt chạy lại **mọi** `Flow` đang quan sát bảng đó, kể cả khi bản ghi bị thay đổi nằm ngoài phạm vi bộ lọc (ví dụ thêm giao dịch ở tháng trước nhưng màn hình đang xem tháng hiện tại).
2. Nếu không áp dụng toán tử lọc trùng như `distinctUntilChanged()` (kết hợp với các `data class` có hàm `equals()` theo giá trị), `Flow` sẽ tiếp tục phát lại cùng một danh sách xuống `ViewModel` và giao diện, kích hoạt tính toán phụ và tái cấu trúc không cần thiết.

#### 2.5.2. Tính ổn định (Stability) và bỏ qua tái cấu trúc trong Jetpack Compose

Trình biên dịch Compose phân tích từng kiểu tham số của hàm `@Composable` để gán nhãn *stable* hoặc *unstable*. Một kiểu được coi là **ổn định (stable)** khi thỏa mãn: kết quả `equals()` giữa hai thực thể luôn nhất quán; khi thuộc tính công khai thay đổi thì Composition được thông báo; và mọi thuộc tính công khai của nó đều ổn định.

Các kiểu nguyên thủy, `String`, hàm lambda không nắm giữ tham chiếu bất ổn và các lớp bất biến được chú thích `@Immutable` (hoặc `@Stable`) là ổn định. Ngược lại, các giao diện tập hợp chuẩn của Kotlin như `List<T>`, `Set<T>`, `Map<K, V>` bị trình biên dịch Compose (ở phiên bản trước chế độ *Strong Skipping Mode* mặc định) coi là **không ổn định** vì có thể trỏ tới một thực thể khả biến (`MutableList`). Khi một composable nhận tham số không ổn định, Compose không thể chắc chắn dữ liệu chưa đổi nên buộc phải chạy lại composable đó trong mỗi lần cha tái cấu trúc (*non-skippable*). Việc bọc danh sách bằng lớp bất biến (`@Immutable`), ổn định hóa đối tượng trạng thái và tránh tạo lambda mới không cần thiết giúp Compose bỏ qua những nhánh giao diện không đổi.

### 2.6. Chu trình khởi động Android, JIT/AOT, R8 và Baseline Profile

Android phân loại ba trạng thái khởi động ứng dụng:
- **Cold Start (Khởi động lạnh):** Tiến trình ứng dụng chưa tồn tại; hệ thống phải tạo tiến trình mới, khởi tạo `Application`, tạo `Activity`, nạp layout và dựng khung hình đầu tiên. Đây là trường hợp chậm nhất và quan trọng nhất khi tối ưu.
- **Warm Start (Khởi động ấm):** Tiến trình vẫn còn trong bộ nhớ nhưng `Activity` cần được tạo lại (`onCreate`).
- **Hot Start (Khởi động nóng):** Cả tiến trình và `Activity` đều còn trong bộ nhớ, hệ thống chỉ đưa `Activity` lên tiền cảnh.

Hai chỉ số chuẩn đo thời gian khởi động là **TTID** (*Time To Initial Display* — thời điểm khung hình đầu tiên được vẽ xong) và **TTFD** (*Time To Full Display* — thời điểm dữ liệu bất đồng bộ ban đầu hoàn tất và ứng dụng gọi `reportFullyDrawn()` hoặc `ReportDrawnWhen`). Tổng thời gian TTFD của một lần khởi động lạnh được mô tả như tổng các pha nối tiếp:

$$\text{TTFD} = \underbrace{T_{\text{process}} + T_{\text{app\_init}} + T_{\text{activity}} + T_{\text{first\_frame}}}_{\text{TTID}} + T_{\text{async\_data}} \qquad (2.12)$$

Trong đó:
- $T_{\text{process}}$ là thời gian hệ điều hành fork tiến trình từ Zygote và nạp mã DEX;
- $T_{\text{app\_init}}$ là thời gian chạy `ContentProvider`, đồ thị Dependency Injection (Hilt) và `Application.onCreate()`;
- $T_{\text{activity}} + T_{\text{first\_frame}}$ là thời gian khởi tạo `Activity` và dựng khung hình Compose đầu tiên;
- $T_{\text{async\_data}}$ là thời gian thực hiện truy vấn dữ liệu đầu tiên (Room) để hiển thị nội dung thật cho người dùng.

Ba đòn bẩy chính để rút ngắn công thức (2.12) gồm:
1. **Khởi tạo trì hoãn (*Lazy Initialization*):** Đẩy các tác vụ I/O đĩa hoặc khởi tạo dịch vụ chưa cần ở khung hình đầu tiên ra khỏi `Application.onCreate()` (dùng `dagger.Lazy<T>` hoặc chạy nền bất đồng bộ), trực tiếp giảm $T_{\text{app\_init}}$.
2. **R8 (Thu gọn và tối ưu mã):** Loại bỏ lớp/phương thức/tài nguyên không dùng (*tree shaking* và *resource shrinking*), nội tuyến (*inlining*) các hàm ngắn và nén mã bytecode DEX, giúp giảm kích thước tệp DEX cần nạp ($T_{\text{process}}$) và giảm dung lượng APK.
3. **Baseline Profile và biên dịch ART:** Cung cấp danh sách các lớp và phương thức nóng trên đường dẫn khởi động/cuộn cho `ProfileInstaller` và trình cài đặt hệ thống (Google Play / ART) để biên dịch AOT ngay lúc cài đặt. Nhờ đó, ứng dụng tránh được chi phí thông dịch và biên dịch JIT trong những lần chạy đầu tiên, cải thiện đồng thời cả TTID, TTFD và độ mượt khung hình.

---

## CHƯƠNG 3: THIẾT KẾ VÀ TRIỂN KHAI CÁC GIẢI PHÁP TỐI ƯU TRÊN BILLLOCKET

Mỗi kỹ thuật dưới đây được trình bày theo trình tự thống nhất: **Vấn đề → Giải pháp trong mã nguồn → Hiệu quả**. Các phần đã hoàn thiện trong mã nguồn trích dẫn trực tiếp đoạn mã thực tế từ repository; các hạng mục đang được tích hợp song song được đánh dấu rõ để cập nhật bổ sung sau khi hợp nhất.

Để thống nhất giữa kế hoạch đo ban đầu (`docs/21-PERFORMANCE-MEASUREMENT-PLAN.md`) và bốn nhóm kỹ thuật theo đề tài, Bảng 3.1 ánh xạ rõ các mã cũ (`O1`–`O6`) sang bốn nhóm kỹ thuật của báo cáo.

| Nhóm kỹ thuật trong báo cáo | Mã trong kế hoạch 21 / mã nguồn | Nội dung chính |
| --- | --- | --- |
| Nhóm 1: Phân trang Paging 3 + Keyset | `O1` (SQL + Keyset), `O5` (Paging 3) | Viết lại `page()` bằng SQL + Keyset; tích hợp Paging 3 với `PagingSource` Keyset cho màn Tìm kiếm |
| Nhóm 2: Tối ưu truy vấn SQLite | `O2` (commit ghi `O3`: FTS4), một phần `O3`/`O4` (Widget, Map), N7 | Index, FTS4 + chuẩn hóa bỏ dấu tiếng Việt, `CROSS JOIN` + `+deleted_at`, đánh giá bảng ảnh đại diện, `EXPLAIN QUERY PLAN` |
| Nhóm 3: Giảm phát lại Flow & ổn định Compose | `O4` (Calendar SQL + `distinctUntilChanged`), phần còn lại `O3`, N4 | Tổng hợp SQL cho lịch tháng, lọc trùng `Flow`, bộ đếm phát lại, tối ưu `observeWidgetPhoto`/`observeMapPhotos`, `@Immutable` Compose |
| Nhóm 4: Tối ưu khởi động & đóng gói | `O6`, N3 | Bật R8, tạo Baseline Profile, khởi tạo trì hoãn `AndroidPortableBackup` |

*Bảng 3.1. Ánh xạ giữa bốn nhóm kỹ thuật báo cáo và mã hạng mục trong kế hoạch đo ban đầu*

### 3.1. Hạ tầng đo lường và cơ chế tách đóng góp bằng `PerfFlags`

- **Vấn đề:** Nếu chỉ so sánh giữa hai bản build ở hai commit cách xa nhau, khó tách bạch mức đóng góp của từng kỹ thuật tối ưu khi đo trên cùng thiết bị và cùng tập dữ liệu. Ngoài ra, đo trên build `debug` sẽ bị sai lệch nặng do mã Compose debug không được tối ưu.
- **Giải pháp trong mã nguồn:**
  - Tạo build type `benchmark` trong `app/build.gradle.kts` kế thừa từ `release`, ký bằng debug key, `isDebuggable = false` và khai báo `<profileable android:shell="true" />` trong `app/src/benchmark/AndroidManifest.xml`.
  - Xây dựng `PerfFlags` (`app/src/main/java/com/billlocket/app/perf/PerfFlags.kt`) lưu các cờ bật/tắt độc lập (`optimizedQueries`, `ftsSearch`, `sqlAggregation`) trong `SharedPreferences`. Trong bản `release` sản phẩm, mọi cờ luôn mặc định `true` và không có giao diện thay đổi; trong bản `benchmark`, `PerfControlActivity` cho phép bật/tắt bằng giao diện hoặc qua lệnh `adb shell am start` để tự động hóa đo lường (Đoạn mã 3.1, Hình 3.1).
  - Bọc các hàm repository trọng yếu bằng `PerfTrace` (`androidx.tracing.traceAsync` cho hàm `suspend` có thể đổi luồng và `trace` cho đoạn xử lý CPU trên một luồng) và gắn `ReportDrawnWhen { !state.isLoading }` trong `HomeExperience.kt` để `StartupTimingMetric` đo được TTFD.

*Đoạn mã 3.1: Cơ chế chuyển mạch `PerfFlags` và gắn nhãn trace `PerfTrace` (rút gọn từ `PerfFlags.kt` và `PerfTrace.kt`)*
```kotlin
// app/src/main/java/com/billlocket/app/perf/PerfFlags.kt
object PerfFlags {
    @Volatile var optimizedQueries: Boolean = true; private set // O1: SQL + keyset
    @Volatile var ftsSearch: Boolean = true; private set        // FTS4 bỏ dấu
    @Volatile var sqlAggregation: Boolean = true; private set   // O4: Calendar & widget SQL

    val modeLabel: String
        get() = when {
            !optimizedQueries -> "CŨ"
            ftsSearch -> "SQL+FTS"
            else -> "SQL"
        }
}

// app/src/main/java/com/billlocket/app/perf/PerfTrace.kt
object PerfTrace {
    @PublishedApi internal val cookies = AtomicInteger()
    suspend inline fun <T> suspending(name: String, crossinline block: suspend () -> T): T =
        traceAsync(name, cookies.incrementAndGet()) { block() }
    inline fun <T> blocking(name: String, crossinline block: () -> T): T = trace(name) { block() }
}
```

<div align="center">
<img src="../assets/perf/o1-emulator-api37/perf-control-screen.png" width="280" alt="Màn hình PerfControlActivity bật tắt chế độ đo hiệu năng" />
</div>

*Hình 3.1. Màn hình điều khiển bật/tắt kỹ thuật tối ưu (`PerfControlActivity`) và nhật ký thời gian thực thi*

- **Hiệu quả:** Cho phép thực hiện phép đo công bằng trên **cùng một tệp APK và cùng một cơ sở dữ liệu đã nạp**, đồng thời tách riêng đóng góp của từng kỹ thuật (O1, FTS4, tổng hợp SQL) mà không bị nhiễu bởi sai khác môi trường.

---

### 3.2. Nhóm kỹ thuật 1: Phân trang Paging 3 và Keyset Pagination

#### 3.2.1. Viết lại `TransactionRepositoryImpl.page()` bằng SQL động và Keyset Pagination

- **Vấn đề:** Trước tối ưu (`pageLegacy` trong `TransactionRepositoryImpl.kt`), mỗi lần màn Home, Insights hoặc Tìm kiếm gọi `page()`, ứng dụng gọi `transactionDao.listActive()` để tải toàn bộ `TransactionWithImages` vào RAM, chuyển đổi sang domain, lọc theo khoảng ngày/loại/tài khoản/danh mục/ghi chú, sắp xếp bằng `sortedWith` rồi mới `take(page.limit)`. Khi $N = 50.000$, thao tác này đọc hết 50.000 giao dịch kèm 29.867 dòng ảnh chỉ để lấy 5–200 dòng.
- **Giải pháp trong mã nguồn:**
  - Tạo đối tượng `TransactionPageQuery` (`app/src/main/java/com/billlocket/app/data/repository/TransactionPageQuery.kt`) sinh câu lệnh SQL động dạng `SimpleSQLiteQuery` thực thi qua `@RawQuery suspend fun pageRows(...)` trong `TransactionDao` (Đoạn mã 3.2).
  - **Chọn chỉ mục có kiểm soát:** Khi có khoảng ngày (`filter.range != null`), truy vấn dùng `t.deleted_at IS NULL AND t.local_date_epoch_day BETWEEN ? AND ?` để khai thác chỉ mục `index_transactions_deleted_at_local_date_epoch_day`. Khi không có khoảng ngày, truy vấn viết `+t.deleted_at IS NULL` để ngăn SQLite chọn chỉ mục `deleted_at` có độ chọn lọc thấp, hướng bộ tối ưu duyệt ngược `index_transactions_occurred_at_id` theo đúng thứ tự `ORDER BY t.occurred_at DESC, t.id DESC` và dừng ngay sau `LIMIT ?` mà không tạo `TEMP B-TREE`.
  - **Keyset Pagination:** Thay `OFFSET` bằng điều kiện con trỏ `(t.occurred_at < ? OR (t.occurred_at = ? AND t.id < ?))`, yêu cầu `limit + 1` dòng để xác định trang kế tiếp và chỉ lấy một ảnh đại diện bằng subquery tương quan `LIMIT 1`.

*Đoạn mã 3.2: Xây dựng truy vấn SQL có Keyset và chọn chỉ mục trong `TransactionPageQuery.kt` (rút gọn)*
```kotlin
// app/src/main/java/com/billlocket/app/data/repository/TransactionPageQuery.kt
internal object TransactionPageQuery {
    fun build(filter: TransactionFilter, page: PageRequest, useFts: Boolean = true): SimpleSQLiteQuery {
        val where = mutableListOf<String>()
        val args = mutableListOf<Any>()

        val range = filter.range
        if (range != null) {
            where += "t.deleted_at IS NULL"
            where += "t.local_date_epoch_day BETWEEN ? AND ?"
            args += range.startEpochDay; args += range.endInclusiveEpochDay
        } else {
            where += "+t.deleted_at IS NULL" // tránh chọn nhầm index deleted_at
        }
        filter.type?.let { where += "t.type = ?"; args += it.name }
        filter.accountId?.let { where += "t.account_id = ?"; args += it.value }
        filter.categoryId?.let { where += "t.category_id = ?"; args += it.value }
        // ... nhánh FTS4 / LIKE cho filter.noteQuery ...
        page.before?.let { cursor ->
            where += "(t.occurred_at < ? OR (t.occurred_at = ? AND t.id < ?))"
            args += cursor.epochMillis; args += cursor.epochMillis; args += cursor.id
        }
        args += page.limit + 1

        val sql = """
            SELECT t.id, t.type, t.amount_minor, t.currency_code, t.account_id, t.category_id, t.note,
              t.occurred_at, t.local_date_epoch_day, t.zone_id,
              (SELECT i.content_uri FROM transaction_images i
                WHERE i.transaction_id = t.id ORDER BY i.position, i.id LIMIT 1) AS thumbnail_uri
            FROM transactions t
            WHERE ${where.joinToString(" AND ")}
            ORDER BY t.occurred_at DESC, t.id DESC
            LIMIT ?
        """.trimIndent()
        return SimpleSQLiteQuery(sql, args.toTypedArray())
    }
}
```

  - Tính tương đương hành vi giữa `pageSql` và `pageLegacy` (cùng tập bản ghi, thứ tự, ảnh đại diện và con trỏ 3 trang đầu trên nhiều tổ hợp bộ lọc) được kiểm chứng tự động bằng kiểm thử tích hợp `PageParityTest` (`app/src/androidTest/java/com/billlocket/app/perf/PageParityTest.kt`).

<div align="center">
<img src="../assets/perf/o1-emulator-api37/n50000-search-new.png" width="280" alt="Màn hình Tìm kiếm sau khi tối ưu truy vấn SQL tại D3" />
</div>

*Hình 3.2. Màn hình Tìm kiếm hiển thị kết quả tại D3 (50.000 giao dịch) sau khi tối ưu truy vấn SQL*

- **Hiệu quả:** Trên bộ đo S8 (Emulator API 37), thời gian `repo.page(all, 50)` tại D3 (50.000 giao dịch) giảm từ **5.120,86 ms** xuống **8,47 ms** (giảm 99,8%, nhanh gấp ~605 lần), và gần như không đổi khi dữ liệu tăng từ 1.000 đến 50.000 bản ghi (8,82 ms → 7,13 ms → 8,47 ms). Màn hình Tìm kiếm hiển thị kết quả tức thì thay vì kẹt tải hơn 7 giây (Hình 3.2).

#### 3.2.2. Tích hợp Paging 3 với `PagingSource` Keyset tự viết cho màn Tìm kiếm

- **Vấn đề:** Sau khi tối ưu SQL cho `page()`, màn hình Tìm kiếm (`TransactionSearchViewModel.kt`) vẫn chỉ gọi một lần `PageRequest(limit = PageRequest.MAX_LIMIT)` (cắt cứng tối đa 200 dòng, người dùng không thể cuộn xem tiếp các giao dịch cũ hơn khi có hàng nghìn kết quả khớp). Trong khi đó, màn Home thực tế chỉ hiển thị giao dịch của một ngày được chọn nên không cần phân trang dài. Ngoài ra, `PagingSource` do Room sinh tự động sử dụng `LIMIT ... OFFSET ...`, sẽ làm mất lợi ích $O(\log N + k)$ của Keyset khi cuộn sâu.
- **Giải pháp dự kiến trong mã nguồn:**
  - Bổ sung thư viện `androidx.paging:paging-runtime` và `androidx.paging:paging-compose`.
  - Xây dựng `PagingSource<PageCursor, TransactionSummary>` tự viết gọi trực tiếp `TransactionRepository.page(filter, PageRequest(limit, before = params.key))`, truyền `page.next?.before` làm `nextKey` để giữ hoàn toàn cơ chế Keyset Pagination (không dùng `OFFSET`).
  - Nối `Pager` + `cachedIn(viewModelScope)` vào `TransactionSearchViewModel` và hiển thị bằng `collectAsLazyPagingItems()` trong `TransactionSearchScreen`, có cấu hình `pageSize`, `prefetchDistance` và `maxSize` để giới hạn số phần tử giữ trong bộ nhớ.
  <!-- TODO lead: cập nhật theo code + log worker W2 (paging) sau khi merge, bổ sung Đoạn mã 3.x trích từ PagingSource và TransactionSearchViewModel -->
- **Hiệu quả dự kiến:** Cho phép cuộn không giới hạn qua toàn bộ tập kết quả tìm kiếm (vượt trần 200 dòng) với chi phí truy vấn mỗi trang $O(\log N + k)$ và mức chiếm dụng Java heap ổn định không phụ thuộc tổng số giao dịch $N$. <!-- TODO lead: cập nhật số liệu thực tế từ đo S3/heap sau khi tích hợp W2 -->

---

### 3.3. Nhóm kỹ thuật 2: Tối ưu truy vấn SQLite, FTS4 tiếng Việt và `EXPLAIN QUERY PLAN`

#### 3.3.1. Tìm kiếm toàn văn FTS4 kết hợp chuẩn hóa bỏ dấu tiếng Việt

- **Vấn đề:** Trước tối ưu, tìm kiếm ghi chú duyệt toàn bộ danh sách trong bộ nhớ bằng `String.contains(ignoreCase = true)` ($O(N)$). Khi chuyển sang SQL `LIKE '%q%'`, truy vấn không dùng được B-Tree nên khi tìm từ khóa hiếm hoặc không tồn tại vẫn phải quét toàn bảng (`repo.page(search-none, 200)[sql]` mất 42,19 ms ở D3), đồng thời `LIKE` mặc định của SQLite chỉ không phân biệt hoa/thường cho ASCII và không khớp giữa `"ca phe"` với `"Cà phê"`.
- **Giải pháp trong mã nguồn:**
  - Xây dựng tiện ích `SearchText` (`app/src/main/java/com/billlocket/app/data/local/SearchText.kt`) chuẩn hóa văn bản theo chuỗi: chuyển chữ thường, đổi `'đ' → 'd'`, phân tách chuẩn Unicode `NFD`, xóa dấu tổ hợp `\p{Mn}+`, thay ký tự phân cách bằng khoảng trắng (Đoạn mã 3.3).
  - Văn bản gốc vẫn giữ nguyên trong `transactions.note`; chỉ bảng ảo `@Fts4(notIndexed = ["transaction_id"])` `transaction_search` lưu bản đã chuẩn hóa.
  - Hàm `SearchText.matchQuery()` tách truy vấn người dùng thành các token chuẩn hóa dạng tiền tố (`"ca* phe*"`), đưa vào câu truy vấn `t.id IN (SELECT transaction_id FROM transaction_search WHERE transaction_search MATCH ?)` trong `TransactionPageQuery.kt`. Do token chỉ gồm chữ thường và chữ số, truy vấn miễn nhiễm với lỗi cú pháp toán tử `MATCH`.
  - Bổ sung `MIGRATION_1_2` trong `BillLocketDatabase.kt` (nâng phiên bản schema từ 1 lên 2, không đổi cấu trúc bảng) gọi `SearchText.rebuildIndex(db)` để lập lại chỉ mục cho dữ liệu cũ; kiểm chứng tương thích bằng `SearchIndexMigrationTest` và `PageParityTest.ftsIgnoresCaseAndVietnameseDiacritics()`.

*Đoạn mã 3.3: Chuẩn hóa tiếng Việt không dấu và `MIGRATION_1_2` (trích từ `SearchText.kt` và `BillLocketDatabase.kt`)*
```kotlin
// app/src/main/java/com/billlocket/app/data/local/SearchText.kt
object SearchText {
    private val combiningMarks = Regex("\\p{Mn}+")
    private val separators = Regex("[^\\p{L}\\p{Nd}]+")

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
}

// app/src/main/java/com/billlocket/app/data/local/BillLocketDatabase.kt
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) = SearchText.rebuildIndex(db)
}
```

- **Hiệu quả:** Trên S8 tại D3 (50.000 giao dịch), truy vấn tìm kiếm từ khóa không tồn tại (`search-none`) giảm từ **5.135,65 ms** (bản cũ) và **42,19 ms** (`LIKE`) xuống còn **7,19 ms** với FTS4 (giảm 83,0% so với `LIKE`, giảm 99,9% so với bản cũ); từ khóa hiếm (`"netflix"`) giảm từ **18,43 ms** xuống **15,31 ms**. Quan trọng hơn, người dùng gõ `"ca phe"`, `"do xang"`, `"TIỀN NHÀ"` đều tìm chính xác các bản ghi tiếng Việt có dấu tương ứng.

#### 3.3.2. Tối ưu kế hoạch kết bảng cho truy vấn Widget và Bản đồ

- **Vấn đề:**
  1. Trong `ProjectionDao.widgetCandidates(limit)`, truy vấn `JOIN` giữa `transactions`, `transaction_images` và `categories` khiến bộ tối ưu SQLite kết toàn bộ bảng ảnh rồi dựng `TEMP B-TREE` để sắp xếp theo `occurred_at DESC` trước khi cắt `LIMIT 15` (tốn 95,16 ms ở D3).
  2. Trong `WidgetCommon.kt`, nhánh dự phòng khi không có ảnh gọi `observeCalendarRange(0L, todayEpochDay).first()`, nạp toàn bộ giao dịch từ năm 1970 đến hiện tại chỉ để lấy giao dịch đầu tiên (tốn 4.133,20 ms ở D3).
  3. Trong `TransactionRepositoryImpl.kt`, hàm `observeWidgetPhoto()` (H4), `widgetPhotoCandidates()` (H5) vẫn gọi `observeActive()` / `listActive()`, và `observeMapPhotos()` (H7) vẫn nạp không giới hạn khoảng ngày kèm gọi lại `categoryDao.listAll()` mỗi lần phát.
- **Giải pháp trong mã nguồn:**
  - **Phần đã hoàn thành (`Daos.kt` và `WidgetCommon.kt`):** Viết `ProjectionDao.widgetCandidatesFast(limit)` sử dụng `CROSS JOIN` để cố định thứ tự kết từ `transactions` sang `transaction_images` cùng `+t.deleted_at IS NULL`, giúp SQLite duyệt ngược `index_transactions_occurred_at_id` và dừng ngay sau `limit` ảnh (Đoạn mã 3.4). Đồng thời thêm `TransactionDao.latestActiveAtOrBefore(nowEpochMillis)` lấy đúng `LIMIT 1` bản ghi cho nhánh dự phòng của widget, bật/tắt qua `PerfFlags.sqlAggregation` và kiểm chứng khớp dữ liệu bằng `CalendarFlowTest.widgetQueriesMatchLegacy()`.

*Đoạn mã 3.4: Tối ưu thứ tự kết bảng và truy vấn `LIMIT 1` cho Widget (trích từ `Daos.kt`)*
```kotlin
// app/src/main/java/com/billlocket/app/data/local/dao/Daos.kt
@Query("""
    SELECT t.id AS transaction_id, i.id AS image_id, i.content_uri, t.occurred_at,
      t.amount_minor, t.currency_code, c.name AS category_name
    FROM transactions t CROSS JOIN transaction_images i ON i.transaction_id = t.id
      JOIN categories c ON c.id = t.category_id
    WHERE +t.deleted_at IS NULL
    ORDER BY t.occurred_at DESC, t.id DESC, i.position, i.id
    LIMIT :limit
""")
suspend fun widgetCandidatesFast(limit: Int): List<WidgetCandidate>

@Query("""
    SELECT * FROM transactions t
    WHERE +t.deleted_at IS NULL AND t.occurred_at <= :nowEpochMillis
    ORDER BY t.occurred_at DESC, t.id DESC
    LIMIT 1
""")
suspend fun latestActiveAtOrBefore(nowEpochMillis: Long): TransactionEntity?
```

  - **Phần đang triển khai (H4, H5, H7):** Thay `observeWidgetPhoto()` bằng truy vấn chuyên dụng có `LIMIT 1` và `distinctUntilChanged()`; bỏ lời gọi `listActive()` thừa trong `TransactionRepositoryImpl.widgetPhotoCandidates()`; thay `observeMapPhotos()` bằng truy vấn SQL chiếu trực tiếp các ảnh có tọa độ hợp lệ (kèm `category_id`, tận dụng chỉ mục `(latitude, longitude)` và lọc khoảng ngày/tài khoản/danh mục ngay trong SQL) kết hợp cache tên danh mục theo `languageChanges`.
  <!-- TODO lead: cập nhật theo code + log worker W3 (flow-sql) sau khi merge -->
- **Hiệu quả:** Với phần đã triển khai trên S8 tại D3 (50.000 giao dịch), `widget.candidates(15)` giảm từ **95,16 ms** xuống **0,50 ms** (giảm 99,5%, nhanh ~190 lần), còn `widget.latestFallback` giảm từ **4.133,20 ms** xuống **0,58 ms** (giảm 99,99%, nhanh > 7.100 lần). <!-- TODO lead: bổ sung số liệu H4, H5, H7 sau khi merge W3 -->

#### 3.3.3. Đánh giá bảng ảnh đại diện tính sẵn và kiểm chứng bằng `EXPLAIN QUERY PLAN`

- **Vấn đề:** Đề tài đặt yêu cầu đánh giá phương án lưu bảng/cột ảnh đại diện tính sẵn (*denormalized thumbnail*) so với việc truy vấn động ảnh đầu tiên của mỗi giao dịch, đồng thời cần bằng chứng định lượng từ `EXPLAIN QUERY PLAN` cho các truy vấn cốt lõi trước và sau tối ưu thay vì chỉ dựa trên nhận định định tính.
- **Giải pháp và tiêu chí đánh giá:**
  - Trong cấu trúc hiện tại (`Entities.kt`), bảng `transaction_images` đã có chỉ mục duy nhất `(transaction_id, position)`. Truy vấn con tương quan trong `TransactionPageQuery.kt`:
    `SELECT i.content_uri FROM transaction_images i WHERE i.transaction_id = t.id ORDER BY i.position, i.id LIMIT 1`
    chỉ chạy cho tối đa `limit + 1` dòng đã cắt (50–200 dòng) và thực hiện tra cứu trực tiếp trên B-Tree (`SEARCH i USING INDEX index_transaction_images_transaction_id_position`).
  - Phương án *denormalized thumbnail* làm tăng chi phí duy trì tính nhất quán ở mọi thao tác thêm/sửa/xóa/sắp xếp lại thứ tự ảnh và yêu cầu migration bổ sung. Do đó, nhóm thiết lập thí nghiệm kiểm chứng trực tiếp bằng `EXPLAIN QUERY PLAN` và đo thời gian thực thi có/không có subquery ảnh đại diện để kết luận có cần bảng tính sẵn hay không.
  <!-- TODO lead: cập nhật kết quả EXPLAIN QUERY PLAN (bảng so sánh EQP trước/sau) và kết luận thí nghiệm denormalized thumbnail từ worker W3 (flow-sql) -->
- **Hiệu quả:** <!-- TODO lead: cập nhật kết luận định lượng từ output EQP và đo thực nghiệm của W3 -->

---

### 3.4. Nhóm kỹ thuật 3: Giảm phát lại `Flow`, đẩy tổng hợp xuống SQL và ổn định Compose

#### 3.4.1. Đẩy tổng hợp lịch tháng xuống SQL và lọc phát lại bằng `distinctUntilChanged`

- **Vấn đề:** Hàm `observeCalendarLegacy()` trong `TransactionRepositoryImpl.kt` gọi `observeCalendarRange()`, nạp toàn bộ bản ghi `TransactionWithImages` trong tháng vào RAM, ánh xạ sang domain, lọc danh mục và tính tổng thu/chi cùng ảnh đại diện cho từng ngày bằng Kotlin. Do Room phát lại ở mức bảng, mọi thao tác ghi giao dịch vào tháng khác vẫn kích hoạt lại toàn bộ chuỗi tính toán và buộc `HomeViewModel` tải lại ngày đang chọn (`loadSelectedDay()`).
- **Giải pháp trong mã nguồn:**
  - Bổ sung hai truy vấn SQL chuyên biệt trong `TransactionDao` (`Daos.kt`): `observeCalendarDayTotals()` thực hiện `SUM(CASE ...)` và `COUNT(*)` nhóm theo `local_date_epoch_day`, và `observeCalendarThumbnails()` chỉ chiếu hai cột `(local_date_epoch_day, content_uri)` đã sắp xếp sẵn (Đoạn mã 3.5).
  - Trong `TransactionRepositoryImpl.observeCalendarSql()`, ghép hai `Flow` bằng `combine`, giới hạn tối đa 4 ảnh đại diện mỗi ngày và gắn toán tử **`.distinctUntilChanged()`** ở cuối luồng.
  - Kiểm chứng tự động bằng `CalendarFlowTest` (`app/src/androidTest/java/com/billlocket/app/perf/CalendarFlowTest.kt`): `sqlCalendarMatchesLegacyCalendar()` xác nhận kết quả giống hệt nhau qua 4 tháng và nhiều bộ lọc; `writesOutsideTheMonthDoNotReEmit()` chèn 5 giao dịch vào tháng khác và xác nhận bản cũ phát lại thừa trong khi luồng SQL + `distinctUntilChanged()` giữ nguyên đúng 1 lần phát ban đầu (0 lần phát lại thừa).

*Đoạn mã 3.5: Đẩy tổng hợp lịch tháng xuống SQL và lọc phát lại bằng `distinctUntilChanged` (trích từ `Daos.kt` và `TransactionRepositoryImpl.kt`)*
```kotlin
// app/src/main/java/com/billlocket/app/data/local/dao/Daos.kt
@Query("""
    SELECT t.local_date_epoch_day,
      SUM(CASE WHEN t.type = 'INCOME' THEN t.amount_minor ELSE 0 END) AS income_minor,
      SUM(CASE WHEN t.type = 'EXPENSE' THEN t.amount_minor ELSE 0 END) AS expense_minor,
      COUNT(*) AS transaction_count
    FROM transactions t
    WHERE t.deleted_at IS NULL
      AND t.local_date_epoch_day BETWEEN :fromDay AND :toDay
      AND (:type IS NULL OR t.type = :type)
      AND (:accountId IS NULL OR t.account_id = :accountId)
      AND (:categoryId IS NULL OR t.category_id = :categoryId)
    GROUP BY t.local_date_epoch_day
    ORDER BY t.local_date_epoch_day
""")
fun observeCalendarDayTotals(...): Flow<List<CalendarDayTotalsRow>>

// app/src/main/java/com/billlocket/app/data/repository/TransactionRepositoryImpl.kt
private fun observeCalendarSql(range: DateRange, filter: TransactionFilter): Flow<List<CalendarDaySummary>> {
    val totals = transactionDao.observeCalendarDayTotals(...)
    val thumbnails = transactionDao.observeCalendarThumbnails(...)
    return combine(totals, thumbnails) { days, images ->
        val currency = settingsRepository.settings.first().currency
        PerfTrace.blocking(PerfTrace.CALENDAR_PROCESS) {
            val uris = images.groupBy({ it.epochDay }, { it.contentUri })
            days.map { day ->
                CalendarDaySummary(
                    epochDay = day.epochDay,
                    income = Money(day.incomeMinor, currency),
                    expense = Money(day.expenseMinor, currency),
                    transactionCount = day.transactionCount,
                    thumbnailUris = uris[day.epochDay].orEmpty().take(4),
                )
            }
        }
    }.distinctUntilChanged()
}
```

- **Hiệu quả:** Trên S8 (Emulator API 37), thời gian `repo.observeCalendar(month)` giảm từ **8,13 ms → 4,95 ms** ở D1 (giảm 39,1%), **11,96 ms → 5,00 ms** ở D2 (giảm 58,2%) và **28,35 ms → 7,39 ms** ở D3 (giảm 73,9%); đồng thời loại bỏ hoàn toàn các lần phát lại thừa khi có giao dịch mới ở tháng khác.

#### 3.4.2. Bộ đếm phát lại `Flow` cho kịch bản S7 và tối ưu quan sát Widget/Map

- **Vấn đề:** Kế hoạch đo yêu cầu định lượng chỉ số "số lần `Flow` phát lại không cần thiết" (đặc biệt ở kịch bản S7 khi thêm giao dịch mới không làm thay đổi ảnh widget hoặc ở màn Lịch/Bản đồ), nhưng mã nguồn hiện mới kiểm thử cục bộ trong `CalendarFlowTest`, chưa có bộ đếm tập trung cho build benchmark/test.
- **Giải pháp dự kiến trong mã nguồn:** Bổ sung bộ đếm phát lại `Flow` gọn nhẹ (chỉ ghi nhận ở chế độ đo/test) trên các luồng `observeCalendar`, `observeWidgetPhoto`, `observeMapPhotos`, kèm kiểm thử so sánh số lần phát lại trước và sau tối ưu khi bật/tắt cờ `PerfFlags`.
  <!-- TODO lead: cập nhật theo code + log worker W3 (flow-sql) sau khi merge -->
- **Hiệu quả dự kiến:** Định lượng trực tiếp mức giảm số lần phát lại `Flow` thừa trên cả ba luồng Lịch, Widget và Bản đồ. <!-- TODO lead: điền số lần phát lại trước/sau từ W3 -->

#### 3.4.3. Ổn định Compose (`@Immutable`, báo cáo trình biên dịch và giảm recomposition)

- **Vấn đề:** Do BillLocket sử dụng Compose BOM `2023.08.00` (chưa bật mặc định *Strong Skipping Mode*), các lớp trạng thái màn hình chứa thuộc tính `List<TransactionSummary>`, `List<CalendarDaySummary>`, `YearMonth` hoặc `TransactionSummary` chưa được đánh dấu ổn định có thể khiến trình biên dịch Compose xem các hàm hiển thị dòng giao dịch (`TransactionRow`, thẻ lịch) là *non-skippable*, gây tái cấu trúc dư thừa khi cuộn hoặc thay đổi một phần trạng thái không liên quan.
- **Giải pháp dự kiến trong mã nguồn:**
  - Kích hoạt xuất *Compose Compiler Metrics/Reports* để kiểm tra danh sách lớp *unstable* và hàm *non-skippable* ở các màn hình chính (Home, Search).
  - Gắn chú thích `@Immutable` cho các mô hình dữ liệu hiển thị bất biến (hoặc dùng lớp bao danh sách bất biến) và ổn định hóa các callback truyền xuống phần tử danh sách.
  - Bổ sung kiểm thử đếm số lần recomposition trước và sau khi tối ưu tính ổn định.
  <!-- TODO lead: cập nhật theo code + log worker W2 (paging) sau khi merge, bổ sung trích đoạn Compose compiler report và số lần recomposition -->
- **Hiệu quả dự kiến:** Giảm số lần tái cấu trúc dư thừa trên từng dòng giao dịch khi cuộn hoặc cập nhật bộ lọc, góp phần hạ `frameDurationCpuMs` P90 ở kịch bản S3. <!-- TODO lead: cập nhật kết quả thực tế từ W2 -->

---

### 3.5. Nhóm kỹ thuật 4: Tối ưu thời gian khởi động và đóng gói

#### 3.5.1. Khởi tạo trì hoãn `AndroidPortableBackup`

- **Vấn đề:** Qua rà soát chuỗi khởi tạo từ `MainApplication.kt`, nhóm phát hiện `MainApplication` khai báo `@Inject lateinit var portableBackup: AndroidPortableBackup`, trong khi lớp singleton `AndroidPortableBackup` gọi trực tiếp `recoverInterruptedImports()` ngay trong khối `init` (Đoạn mã 3.6). Điều này buộc hệ thống phải khởi tạo `BillLocketDatabase`, `SharedPreferences`, `MediaStorePort`, `WidgetUpdatePort` và quét thư mục khôi phục trên ổ đĩa (`noBackupFilesDir/recovery`) **đồng bộ trên Main Thread** ngay bên trong `Application.onCreate()` ở mọi lần khởi động lạnh, dù phần lớn người dùng chưa bao giờ thực hiện khôi phục sao lưu bị gián đoạn.

*Đoạn mã 3.6: Điểm nghẽn khởi tạo sớm đồng bộ trên Main Thread (trích từ `MainApplication.kt` và `AndroidPortableBackup.kt`)*
```kotlin
// app/src/main/java/com/billlocket/app/MainApplication.kt
@HiltAndroidApp
class MainApplication : Application() {
    @Inject lateinit var portableBackup: AndroidPortableBackup
    override fun onCreate() {
        super.onCreate() // Hilt inject toàn bộ đồ thị phụ thuộc của AndroidPortableBackup tại đây
        ...
    }
}

// app/src/main/java/com/billlocket/app/backup/AndroidPortableBackup.kt
@Singleton
class AndroidPortableBackup @Inject constructor(...) : BackupPort {
    init { recoverInterruptedImports() } // chạy I/O đồng bộ ngay khi khởi tạo singleton
}
```

- **Giải pháp dự kiến trong mã nguồn:** Chuyển tiêm phụ thuộc sang `dagger.Lazy<AndroidPortableBackup>` (hoặc tách `recoverInterruptedImports()` ra khỏi `init` để chạy bất đồng bộ trên `Dispatchers.IO` sau khi khung hình đầu tiên đã vẽ), giữ cờ trong `PerfFlags` (nếu cần đối chứng) và đảm bảo vẫn khôi phục an toàn trước khi thao tác backup/restore diễn ra.
  <!-- TODO lead: cập nhật theo code + log worker W1 (startup) sau khi merge -->
- **Hiệu quả dự kiến:** Loại bỏ thao tác I/O đồng bộ và chuỗi dựng đồ thị phụ thuộc không cần thiết khỏi $T_{\text{app\_init}}$ trong pha khởi động lạnh (S1). <!-- TODO lead: bổ sung số liệu TTID/TTFD từ W1 -->

#### 3.5.2. Thu gọn và tối ưu mã bằng R8

- **Vấn đề:** Trong `app/build.gradle.kts`, cấu hình `release` (và do đó cả `benchmark` kế thừa từ `release`) đang đặt `isMinifyEnabled = false` và chưa bật `isShrinkResources = true`. Toàn bộ mã chưa dùng của các thư viện lớn (Material Icons Extended, Maps Compose, ML Kit, CameraX, Glance, Room, Hilt) đều được đóng gói vào nhiều tệp DEX, làm tăng kích thước APK và tăng thời gian nạp lớp lúc khởi động lạnh.
- **Giải pháp dự kiến trong mã nguồn:** Bật `isMinifyEnabled = true` và `isShrinkResources = true` cho `release`/`benchmark`; rà soát và bổ sung các luật giữ cần thiết trong `app/proguard-rules.pro` cho Room, Hilt, Compose/Navigation và các lớp dùng reflection/JSON; chạy đầy đủ kiểm thử trên bản minified để đảm bảo không lỗi runtime.
  <!-- TODO lead: cập nhật theo code + log worker W1 (startup) sau khi merge -->
- **Hiệu quả dự kiến:** Giảm đáng kể kích thước APK (kịch bản S9), số lượng phương thức DEX và thời gian nạp mã lúc khởi động lạnh (S1). <!-- TODO lead: bổ sung số liệu apkanalyzer trước/sau từ W1 -->

#### 3.5.3. Tạo và tích hợp Baseline Profile

- **Vấn đề:** Khi cài mới APK chưa có Baseline Profile, ART phải thông dịch và biên dịch JIT toàn bộ mã Jetpack Compose, Room và màn hình chính ngay trong các khung hình đầu tiên, làm TTID/TTFD và frame time các lần chạy đầu tăng cao.
- **Giải pháp dự kiến trong mã nguồn:** Tích hợp plugin `androidx.baselineprofile` cùng `androidx.profileinstaller` trong `:app`, bổ sung bộ sinh profile (`BaselineProfileGenerator`) ghi nhận luồng khởi động vào Home, cuộn danh sách, mở Tìm kiếm và chuyển tab Thống kê/Bản đồ; biên dịch tệp `baseline-prof.txt` vào bản `release`/`benchmark` và đo đối chứng giữa `CompilationMode.None()` và `CompilationMode.Partial(BaselineProfileMode.Require)`.
  <!-- TODO lead: cập nhật theo code + log worker W1 (startup) sau khi merge -->
- **Hiệu quả dự kiến:** Rút ngắn rõ rệt TTID/TTFD ở S1–S2 và giảm độ giật khung hình ban đầu ở S3, S5–S6. <!-- TODO lead: bổ sung số liệu đo trước/sau Baseline Profile -->

---

### 3.6. Điều chỉnh so với kế hoạch ban đầu

Trong quá trình rà soát mã nguồn thực tế đối chiếu với kế hoạch ban đầu (`docs/21-PERFORMANCE-MEASUREMENT-PLAN.md`, ghi nhận chi tiết tại `docs/report/00-PLAN-REVIEW.md`), nhóm thực hiện bảy điều chỉnh kỹ thuật có căn cứ, tổng hợp trong Bảng 3.2.

| Mã | Điều chỉnh / Kỹ thuật bổ sung | Lý do kỹ thuật | Nguồn phát hiện |
| --- | --- | --- | --- |
| N1 | FTS4 kèm chuẩn hóa bỏ dấu tiếng Việt trong `SearchText` (thay đề xuất `TOKENIZER_UNICODE61`) | Tokenizer `simple` không xử lý chữ có dấu; tự chuẩn hóa NFD + đổi `đ → d` hoạt động đồng nhất, không phụ thuộc phiên bản SQLite của từng máy Android. | Triển khai commit `bad9de1` |
| N2 | Viết `PagingSource` Keyset tự định nghĩa thay cho `PagingSource` mặc định của Room; áp dụng cho màn **Search** thay vì Home | Room `PagingSource` dùng `OFFSET` ($O(\log N + p \cdot k)$) làm mất lợi ích của Keyset; màn Home thực tế chỉ hiển thị giao dịch của 1 ngày trong khi Search bị cắt cứng ở 200 dòng. | Rà soát mã nguồn `HomeViewModel` & `TransactionSearchViewModel` |
| N3 | Chuyển mục tiêu khởi tạo trì hoãn sang `AndroidPortableBackup` thay vì ML Kit và Google Maps | `ImageLabeling.getClient()` đã khởi tạo theo nhu cầu khi gọi `suggest()` và Maps chỉ tạo khi mở tab Bản đồ; ngược lại `AndroidPortableBackup.init` chạy I/O đồng bộ ngay trong `MainApplication.onCreate()`. | Rà soát `MainApplication.kt` & `AndroidPortableBackup.kt` |
| N4 | Bổ sung tối ưu tính ổn định Compose (`@Immutable`, báo cáo trình biên dịch, đếm recomposition) | Thuộc nhóm giảm tính toán lại ở tầng giao diện, tương đương kỹ thuật memoization trong các báo cáo tham khảo và khắc phục hạn chế của Compose BOM `2023.08.00`. | Rà soát thiết kế giao diện và đối chiếu phương pháp đánh giá |
| N5 | Bổ sung `adb shell dumpsys meminfo` và `dumpsys gfxinfo` làm số liệu phụ trợ | Chi phí thu thập thấp, bổ sung góc nhìn PSS/Graphics/Native Heap và % Janky Frames bên cạnh Macrobenchmark. | Chuẩn hóa bộ công cụ đo Android |
| N6 | Sử dụng cơ chế `PerfFlags` bật/tắt từng kỹ thuật trong cùng bản build | Cho phép tách bạch đóng góp từng kỹ thuật trên cùng APK và cùng cơ sở dữ liệu, khắc phục hạn chế chỉ đo gộp tất cả kỹ thuật cùng lúc. | Kiến trúc hạ tầng đo thực tế (`PerfFlags.kt`) |
| N7 | Chuyển phương án bảng ảnh đại diện tính sẵn (*denormalized thumbnail*) thành **thí nghiệm đánh giá** | Subquery `LIMIT 1` đã tận dụng chỉ mục duy nhất `(transaction_id, position)`; chỉ bổ sung bảng tính sẵn nếu `EXPLAIN QUERY PLAN` và số đo thực nghiệm chứng minh là điểm nóng. | Rà soát schema `Entities.kt` & `TransactionPageQuery.kt` |

*Bảng 3.2. Các điều chỉnh và kỹ thuật bổ sung so với kế hoạch ban đầu*

Ngoài ra, nhóm cũng chuẩn hóa lại cách đánh số báo cáo theo bốn nhóm kỹ thuật (Bảng 3.1) để khắc phục sự lệch mã giữa tài liệu kế hoạch và tên commit lịch sử (commit `bad9de1` ghi FTS4 là `O3` trong khi kế hoạch ghi là `O2`, còn commit `4a56658` chứa đồng thời tối ưu lịch tháng `O4` và mã tính năng khác).

---

### 3.7. Tổng hợp các kỹ thuật tối ưu

| Nhóm / Kỹ thuật | Vấn đề | Giải pháp | File tiêu biểu | Trạng thái |
| --- | --- | --- | --- | --- |
| Hạ tầng đo & `PerfFlags` | Khó tách đóng góp từng kỹ thuật; build debug sai lệch | Build `benchmark`, `PerfFlags`, `PerfTrace`, `ReportDrawnWhen`, `PerfDatasetGenerator` | `PerfFlags.kt`, `PerfTrace.kt`, `PerfControlActivity.kt`, `macrobenchmark/` | Hoàn thành |
| 1a. SQL + Keyset cho `page()` | `listActive()` nạp toàn bộ bảng vào RAM, lọc/sắp xếp $O(N \log N)$ | SQL động `WHERE` + `+deleted_at` + Keyset `(occurred_at, id)` + `LIMIT k+1` | `TransactionPageQuery.kt`, `TransactionRepositoryImpl.kt`, `PageParityTest.kt` | Hoàn thành |
| 1b. Paging 3 cho Tìm kiếm | Search cắt cứng 200 dòng; Room Paging dùng `OFFSET` | `PagingSource<PageCursor, TransactionSummary>` Keyset + `Pager` | `TransactionSearchViewModel.kt`, `TransactionSearchScreen.kt` | Đang tích hợp (W2) |
| 2a. FTS4 bỏ dấu tiếng Việt | Tìm kiếm duyệt RAM $O(N)$ hoặc `LIKE` quét bảng, lỗi dấu tiếng Việt | `SearchText` NFD + `đ→d`, bảng `@Fts4`, `MIGRATION_1_2` | `SearchText.kt`, `BillLocketDatabase.kt`, `TransactionPageQuery.kt` | Hoàn thành |
| 2b. Tối ưu truy vấn Widget & Map | `widgetCandidates` dựng `TEMP B-TREE`; fallback/widget/map tải toàn bộ bảng | `CROSS JOIN` + `LIMIT`, `latestActiveAtOrBefore`, truy vấn Map/Widget chuyên biệt | `Daos.kt`, `WidgetCommon.kt`, `TransactionRepositoryImpl.kt` | Một phần xong; H4/H5/H7 đang làm (W3) |
| 2c. EQP & đánh giá bảng ảnh tính sẵn | Chưa có bằng chứng `EXPLAIN QUERY PLAN` và đánh giá denormalize | Test thu thập EQP trước/sau; thí nghiệm đánh giá subquery ảnh đại diện | `app/src/androidTest/.../perf/` | Đang tích hợp (W3) |
| 3a. Tổng hợp lịch tháng SQL + `distinctUntilChanged` | Gom nhóm tháng trong Kotlin; phát lại thừa khi ghi tháng khác | `SUM`/`GROUP BY` SQL + `observeCalendarThumbnails` + `distinctUntilChanged` | `Daos.kt`, `TransactionRepositoryImpl.kt`, `CalendarFlowTest.kt` | Hoàn thành |
| 3b. Bộ đếm phát lại `Flow` | Chưa định lượng số lần phát lại thừa cho S7 | Bộ đếm phát lại trên các luồng quan sát trong chế độ đo | `perf/`, `TransactionRepositoryImpl.kt` | Đang tích hợp (W3) |
| 3c. Ổn định Compose | `List`/model chưa đánh dấu ổn định gây recomposition thừa | `@Immutable`, Compose compiler reports, ổn định hóa callback | `domain/model/`, `feature/home/`, `feature/transaction/search/` | Đang tích hợp (W2) |
| 4a. Khởi tạo trì hoãn backup | `AndroidPortableBackup.init` chạy I/O đồng bộ trong `Application.onCreate` | `dagger.Lazy` / đẩy khôi phục sang luồng nền IO | `MainApplication.kt`, `AndroidPortableBackup.kt` | Đang tích hợp (W1) |
| 4b. R8 & Resource Shrinking | `isMinifyEnabled = false` làm APK lớn, nạp DEX chậm | Bật R8 + `isShrinkResources = true` + luật ProGuard | `app/build.gradle.kts`, `app/proguard-rules.pro` | Đang tích hợp (W1) |
| 4c. Baseline Profile | Biên dịch JIT lúc khởi động và cuộn lần đầu | `androidx.baselineprofile` + `profileinstaller` + `BaselineProfileGenerator` | `app/build.gradle.kts`, `macrobenchmark/` | Đang tích hợp (W1) |

*Bảng 3.3. Tóm tắt các kỹ thuật tối ưu triển khai trên BillLocket*
<!-- TODO lead: cập nhật cột Trạng thái và File tiêu biểu sau khi merge W1, W2, W3 -->

---

## CHƯƠNG 4: THỰC NGHIỆM VÀ ĐÁNH GIÁ KẾT QUẢ

### 4.1. Môi trường thử nghiệm, bộ dữ liệu và công cụ đo

#### 4.1.1. Thiết bị thử nghiệm

Do quá trình phát triển và tích hợp hiện tại chạy trên môi trường máy trạm không gắn sẵn thiết bị vật lý, toàn bộ số liệu sơ bộ đã thu thập đến thời điểm hiện tại được đo trên máy ảo Android (**Emulator `Pixel_8_Pro`**). Số liệu đánh giá chính thức cuối cùng (Bảng A và Bảng B) sẽ được thực hiện trên thiết bị Android thật theo đúng quy trình trong `docs/report/HUONG-DAN-DO.md`.

| Thông số | Môi trường phát triển (đã đo sơ bộ) | Thiết bị Android thật (đo chính thức) |
| --- | --- | --- |
| Thiết bị / AVD | Emulator `Pixel_8_Pro` (`emu64xa16k` / `sdk_gphone16k_x86_64`) | `[cần đo]` |
| CPU / SoC & GPU | 4 vCPU x86_64 (`cpuMaxFreqHz` báo cáo 2000, giả lập) | `[cần đo]` |
| RAM | 3.915 MB (~4 GB, `4.104.695.808 byte`) | `[cần đo]` |
| Hệ điều hành | Android API 37 (`CE2A.260420.019`, `userdebug`) | `[cần đo]` |
| Tần số quét màn hình | 60 Hz (mô phỏng) | `[cần đo]` |
| Lưu ý đo lường | Chỉ dùng kiểm chứng hạ tầng, so sánh tương đối và độ tăng theo $N$; không dùng làm số khởi động/FPS chính thức | Số liệu chính thức cho Bảng A và Bảng B |

*Bảng 4.1. Thông số môi trường và thiết bị thử nghiệm*
<!-- TODO lead: điền thông số máy thật sau khi nhóm chạy đo chính thức -->

#### 4.1.2. Bộ dữ liệu thử nghiệm D1–D3

Bộ dữ liệu được sinh tất định bằng `PerfDatasetGenerator` với hạt giống cố định `Random(42)` để đảm bảo mọi lần đo chạy trên cùng tập bản ghi giống nhau từng byte. Phân phối dữ liệu mô phỏng thực tế sử dụng lâu dài: 85% giao dịch chi và 15% thu; số tiền theo phân phối log-normal; 80% giao dịch có ghi chú lấy từ 40 cụm từ tiếng Việt (gồm nhiều biến thể có dấu/không dấu như `"Cafe sáng"`, `"Cà phê sữa đá"`, `"Đổ xăng"`, `"Netflix"`); khoảng 30% giao dịch có từ 1 đến 3 ảnh JPEG thật độ phân giải `1080 × 1440 px` (tạo hard link từ 12 ảnh mẫu để mỗi ảnh có `content_uri` riêng buộc Coil giải mã thật mà không phình dung lượng ổ đĩa); 50% số ảnh có tọa độ EXIF tại Hà Nội và TP.HCM. Seeder chủ động không chạy `ANALYZE` để bộ lập kế hoạch truy vấn SQLite hoạt động giống máy người dùng thật.

| Bộ dữ liệu | Số giao dịch | Số ảnh sinh ra thực tế | Tỷ lệ ảnh có vị trí | Khoảng thời gian | Mục đích đánh giá |
| --- | --- | --- | --- | --- | --- |
| D1 | 1.000 | 618 | ~50% | 12 tháng | Người dùng phổ thông |
| D2 | 10.000 | 6.151 | ~50% | 36 tháng | Người dùng lâu năm (mốc đối chứng chính) |
| D3 | 50.000 | 29.867 | ~50% | 60 tháng | Kiểm thử chịu tải (*stress test*) |

*Bảng 4.2. Cấu trúc ba bộ dữ liệu thử nghiệm D1, D2, D3 (số lượng ảnh thực tế từ `PerfDatasetGenerator` với `seed = 42`)*

#### 4.1.3. Kịch bản đo S1–S9

| Mã | Kịch bản | Điểm nghẽn liên quan | Thành phần đo |
| --- | --- | --- | --- |
| S1 | **Khởi động lạnh** đến khi Home hiển thị đầy đủ | H1, H6, H8 | `StartupBenchmark` (`StartupMode.COLD`, `StartupTimingMetric` + `ReportDrawnWhen`) |
| S2 | **Khởi động ấm** | H8 | `StartupBenchmark` (`StartupMode.WARM`) |
| S3 | **Cuộn danh sách** (Home fling và Search fling 200+ dòng) | H1, H6, N4 | `NavigationBenchmark.scrollHome`, `SearchBenchmark.scrollResults` (`FrameTimingMetric`) |
| S4 | **Tìm kiếm** gõ `"cafe"` và chờ kết quả hiển thị | H1, H2, H3 | `SearchBenchmark.searchQuery` (`TraceSectionMetric` `perf.page`, `perf.page.process`) |
| S5 | **Mở Thống kê (Statistics)** và chuyển tab | H1 | `NavigationBenchmark.tabs` (`perf.period`, `perf.page`, `FrameTimingMetric`) |
| S6 | **Mở Bản đồ (Map)** với ảnh gắn tọa độ | H7 | `NavigationBenchmark.tabs` (`perf.map.process`, `MemoryUsageMetric`) |
| S7 | **Cập nhật Widget & phát lại Flow** sau khi thêm giao dịch | H4, H5, H6 | Trace `perf.widgetPhoto.process`, `perf.widgetCandidates` + bộ đếm Flow |
| S8 | **Truy vấn thuần DAO/Repository** (không có UI) | H1–H7 | `RepositoryQueryTimingTest` (`System.nanoTime()`, 2 warm-up + 7 lần đo) |
| S9 | **Kích thước APK và số lượng method DEX** | H8 | `apkanalyzer apk summary` trên `app-benchmark.apk` / `app-release.apk` |

*Bảng 4.3. Danh sách kịch bản đo hiệu năng S1–S9*

#### 4.1.4. Công cụ đo và loại build

| Chỉ số cần đo | Đơn vị | Công cụ | Loại build | Ghi chú |
| --- | --- | --- | --- | --- |
| TTID, TTFD | ms | Macrobenchmark `StartupTimingMetric` | `benchmark` | Tắt debuggable, bật `profileable` |
| Frame time (P50/P90/P95/P99), Frame overrun | ms | Macrobenchmark `FrameTimingMetric` | `benchmark` | Thu thập trực tiếp từ trace Perfetto |
| Thời gian từng hàm Repository trong luồng UI | ms | `androidx.tracing` + `TraceSectionMetric` / Perfetto | `benchmark` | Đo cả async slice (`perf.page`) và blocking slice (`perf.*.process`) |
| Java Heap đỉnh, RSS Anon/File | KB / MB | Macrobenchmark `MemoryUsageMetric(Mode.Max)` | `benchmark` | Ghi nhận song song trong mỗi lần lặp |
| TOTAL PSS, Native Heap, Graphics, % Janky frames | KB, % | `adb shell dumpsys meminfo` & `dumpsys gfxinfo` | `benchmark` / `release` | Số liệu phụ trợ theo quy chuẩn Android (quy đổi MB chia 1024) |
| Thời gian truy vấn thuần DAO/Repository (S8) | ms | `RepositoryQueryTimingTest` (`System.nanoTime`) | `debug` (`androidTest`) | Dùng so sánh tương đối trước/sau và độ tăng theo $N$ trên DB in-memory |
| Kế hoạch thực thi SQLite | văn bản | `EXPLAIN QUERY PLAN` (instrumented test) | `debug` (`androidTest`) | Kiểm chứng loại bỏ `SCAN` và `TEMP B-TREE` |
| Số lần `Flow` phát lại không cần thiết | lần | Bộ đếm phát lại + `CalendarFlowTest` | `debug` / `benchmark` | Kiểm chứng tách biệt với thao tác ghi ngoài phạm vi |
| Kích thước APK, số method DEX | MB, method | `apkanalyzer` | `benchmark` / `release` | Đối sánh trước/sau bật R8 và `isShrinkResources` |

*Bảng 4.4. Công cụ đo và loại build tương ứng cho từng chỉ số*

#### 4.1.5. Quy trình đo và kiểm soát sai số

Để đảm bảo kết quả tin cậy và công bằng giữa các phiên bản:
1. **Cố định môi trường:** Máy thật có pin > 50%, bật chế độ máy bay, khóa xoay màn hình, cố định độ sáng, đóng toàn bộ ứng dụng nền và nghỉ 2–3 phút giữa các phiên đo dài để tránh giảm xung nhiệt (*thermal throttling*).
2. **Đo lặp và thống kê bền vững:** Mỗi cấu hình trên máy thật chạy **3 phiên × 10 lần lặp**, báo cáo **trung vị (P50)** và **P90**; loại bỏ và chạy lại phiên có độ lệch quá 15%.
3. **Không lẫn tác động biên dịch:** Mọi phép đo đánh giá nhóm kỹ thuật 1–3 chạy với `CompilationMode.None()` cố định trước; chỉ bật `CompilationMode.Partial(BaselineProfileMode.Require)` ở bước đánh giá riêng nhóm kỹ thuật 4 (Baseline Profile).
4. **Xóa đệm công bằng:** Mỗi lần nạp lại dữ liệu, `PerfSeedActivity` chạy `PRAGMA wal_checkpoint(TRUNCATE)` và xóa `cacheDir/image_cache` của Coil.

---

### 4.2. Kết quả đo sơ bộ trên Emulator API 37

Phần này trình bày trung thực toàn bộ các số liệu đã được đo và lưu minh chứng trong thư mục `docs/assets/perf/` trên Emulator `Pixel_8_Pro` (API 37).

#### 4.2.1. Kết quả S8 — Truy vấn thuần DAO/Repository theo quy mô D1–D3

Nguồn dữ liệu: `docs/assets/perf/o4-emulator-api37/s8-repository-timing.txt` (build `debug`, DB in-memory, 2 lượt làm nóng + 7 lượt đo; các mốc kiểm chứng trung gian lưu tại `baseline-emulator-api37/s8-repository-timing-raw.txt`, `o1-emulator-api37/s8-repository-timing-old-vs-new.txt`, `o3-emulator-api37/s8-repository-timing-old-sql-fts.txt`).

| Thao tác đo (S8) | D1: 1k (Med / P90, ms) | D2: 10k (Med / P90, ms) | D3: 50k (Med / P90, ms) | Nhận xét tại D3 (50k) |
| --- | --- | --- | --- | --- |
| `repo.page(all, 50)` `[old]` | 89,54 / 92,28 | 612,18 / 626,27 | 5.120,86 / 5.158,08 | Tăng tuyến tính mạnh theo $N$ |
| `repo.page(all, 50)` `[sql]` (O1) | **8,82** / 8,98 | **7,13** / 7,72 | **8,47** / 9,50 | **Giảm 99,8%** (~605×), gần như phẳng theo $N$ |
| `repo.page(day, 200)` `[old]` | 76,28 / 79,52 | 595,91 / 600,34 | 5.122,39 / 5.151,61 | Màn Home bị chậm theo toàn bảng |
| `repo.page(day, 200)` `[sql]` (O1) | **7,75** / 10,29 | **6,33** / 6,57 | **6,70** / 7,12 | **Giảm 99,9%** (~765×) |
| `repo.page(month-recent, 5)` `[old]` | 72,61 / 74,59 | 603,95 / 607,35 | 5.140,66 / 5.627,00 | Insights lấy 5 dòng nhưng đọc hết 50k |
| `repo.page(month-recent, 5)` `[sql]` (O1) | **6,98** / 9,84 | **6,92** / 7,62 | **7,42** / 8,05 | **Giảm 99,9%** (~693×) |
| `repo.page(search "cafe", 200)` `[old]` | 83,15 / 87,07 | 634,83 / 646,13 | 5.157,83 / 5.186,92 | Duyệt toàn bộ trong Kotlin |
| `repo.page(search "cafe", 200)` `[sql]` (LIKE) | 9,93 / 12,59 | 12,99 / 14,67 | **14,89** / 15,44 | Từ phổ biến nên `LIKE` dừng sớm sau 200 dòng |
| `repo.page(search "cafe", 200)` `[fts]` | 9,24 / 12,36 | 13,27 / 16,69 | 21,42 / 22,87 | Giảm 99,6% so với `[old]`; thêm khớp dấu tiếng Việt |
| `repo.page(search-rare "netflix", 200)` `[old]` | 75,20 / 76,71 | 597,65 / 609,16 | 5.174,18 / 5.207,37 | Duyệt toàn bộ trong Kotlin |
| `repo.page(search-rare "netflix", 200)` `[sql]` | 8,03 / 12,61 | 16,77 / 17,97 | 18,43 / 18,71 | Quét sâu hơn vì mật độ khớp thấp |
| `repo.page(search-rare "netflix", 200)` `[fts]` | **7,72** / 11,00 | **13,09** / 13,51 | **15,31** / 15,53 | **Giảm 16,9%** so với `LIKE`, **99,7%** so với `[old]` |
| `repo.page(search-none "xyzabc", 200)` `[old]` | 73,14 / 77,54 | 609,48 / 621,08 | 5.135,65 / 5.211,26 | Trường hợp xấu nhất |
| `repo.page(search-none "xyzabc", 200)` `[sql]` | 7,04 / 7,97 | 11,17 / 11,61 | 42,19 / 46,01 | `LIKE` phải quét hết 50.000 dòng |
| `repo.page(search-none "xyzabc", 200)` `[fts]` | **6,30** / 9,47 | **6,33** / 7,94 | **7,19** / 8,64 | **Giảm 83,0%** so với `LIKE`, **99,9%** so với `[old]` |
| `repo.observeCalendar(month)` `[old]` | 8,13 / 10,56 | 11,96 / 12,90 | 28,35 / 56,71 | Gom nhóm trong Kotlin |
| `repo.observeCalendar(month)` `[new]` (O4) | **4,95** / 5,25 | **5,00** / 5,62 | **7,39** / 7,71 | **Giảm 73,9%** (P90 giảm 86,4%) |
| `widget.candidates(15)` `[old]` | 1,83 / 1,95 | 13,46 / 15,31 | 95,16 / 96,99 | Dựng `TEMP B-TREE` trên toàn bộ bảng ảnh |
| `widget.candidates(15)` `[new]` (O4) | **1,08** / 1,28 | **0,66** / 0,73 | **0,50** / 0,77 | **Giảm 99,5%** (~190×) nhờ `CROSS JOIN` |
| `widget.latestFallback` `[old]` | 43,23 / 44,50 | 404,87 / 410,54 | 4.133,20 / 4.189,53 | Nạp từ ngày 0 đến hiện tại |
| `widget.latestFallback` `[new]` (O4) | **0,59** / 3,58 | **0,63** / 0,69 | **0,58** / 0,60 | **Giảm 99,99%** (~7.126×) |
| `repo.widgetPhotoCandidates(10)` *(chưa tối ưu H5)* | 35,67 / 35,82 | 412,50 / 422,99 | 4.268,72 / 4.293,99 | Đang chờ tối ưu ở W3 (vẫn gọi `listActive`) |
| `dao.listActive` *(tham chiếu)* | 30,29 / 33,93 | 402,64 / 405,11 | 4.135,78 / 4.173,74 | Chi phí gốc của đọc toàn bảng |
| `heap.listActive_kb` *(tham chiếu)* | 768 KB | 8.096 KB | 37.440 KB | ~36,56 MB Java heap cho một lần nạp hết |

*Bảng 4.5. Kết quả đo S8 (thời gian truy vấn thuần DAO/Repository) trên Emulator API 37 theo quy mô D1–D3 (nguồn: `docs/assets/perf/o4-emulator-api37/s8-repository-timing.txt`)*

**Phân tích đáng chú ý từ Bảng 4.5:**
1. **Đường cong độ phức tạp khớp sát lý thuyết Chương 2:** Đường thời gian của `repo.page(all, 50)[old]` tăng gần như tuyến tính (thậm chí siêu tuyến tính do GC và sắp xếp) từ 89,54 ms (1k) → 612,18 ms (10k) → 5.120,86 ms (50k), khớp với công thức (2.4). Sau khi chuyển sang SQL + Keyset (`[sql]`), đường thời gian gần như phẳng ở mức 7,13–8,82 ms bất kể $N$ tăng 50 lần, khớp với công thức (2.5) và (2.7).
2. **Đánh đổi giữa `LIKE` và `FTS4` theo độ phổ biến từ khóa:** Với từ khóa xuất hiện dày đặc (`"cafe"`), `LIKE` đi ngược theo chỉ mục `occurred_at` tìm đủ 200 dòng ngay ở phần đầu bảng nên đạt 14,89 ms, nhỉnh hơn FTS4 (21,42 ms, do FTS4 trả về toàn bộ tập ID khớp `"cafe*"` rồi mới tra khóa chính và sắp xếp). Ngược lại, khi từ khóa hiếm (`"netflix"`) hoặc không tồn tại (`"xyzabc"`), `LIKE` phải quét sâu hoặc quét toàn bộ 50.000 dòng (42,19 ms), còn FTS4 giữ ổn định ở 7,19–15,31 ms nhờ chỉ mục đảo (công thức 2.8), đồng thời mang lại tính năng tìm kiếm tiếng Việt không dấu chính xác.

#### 4.2.2. Kết quả Macrobenchmark trạng thái Baseline trên Emulator API 37

Nguồn dữ liệu: `docs/assets/perf/baseline-emulator-api37/macro-n1000.json` (D1), `macro-n10000-full-suite.json` và `macro-n10000-search.json` (D2), `macro-n50000-full-suite.json` (D3). Cấu hình chạy: `CompilationMode.None()`, 5 lần lặp (riêng `macro-n10000-search.json` là 3 lần lặp).

| Kịch bản / Chỉ số (Baseline, Emulator API 37) | D1 (1.000) | D2 (10.000) | D3 (50.000) | File nguồn JSON |
| --- | --- | --- | --- | --- |
| S1 Cold Start — TTID median (ms) | 1.187,08 | 1.323,01 | 1.116,09 | `macro-n1000.json`, `macro-n10000-full-suite.json`, `macro-n50000-full-suite.json` |
| S1 Cold Start — TTFD median (ms) | 2.966,66 | 3.208,29 | 3.065,14\* | nt |
| S1 Cold Start — `perf.calendar.process` median (ms) | 11,17 | 18,50 | 30,42 | nt |
| S1 Cold Start — Heap max median (KB) | 17.555 | 40.593 | 15.508\* | nt |
| S2 Warm Start — TTID / TTFD median (ms) | 401,78 / 1.056,13 | 434,11 / 1.807,00 | 413,56 / 413,56\* | nt |
| S3 `scrollHome` — `frameDurationCpuMs` P50 / P90 (ms) | `[chưa chạy ở bản n1000]` | 73,30 / 129,18 | 84,14 / 134,84 | `macro-n10000-full-suite.json`, `macro-n50000-full-suite.json` |
| S3 `scrollResults` — `frameDurationCpuMs` P50 / P90 (ms) | `[chưa chạy ở bản n1000]` | 56,10 / 66,00 | `[cần đo]` | `macro-n10000-full-suite.json` |
| S4 `searchQuery` — `perf.page` / `perf.page.process` median (ms) | `[cần đo]` | 1.136,51 / 251,19 | `[cần đo]` | `macro-n10000-search.json` |
| S4 `searchQuery` — Heap max median (KB) | `[cần đo]` | 39.587 | `[cần đo]` | `macro-n10000-search.json` |
| S5+S6 `tabs` — `perf.period` median (ms) | 201,56 | 441,26 | 814,14 | `macro-n1000.json`, `macro-n10000-full-suite.json`, `macro-n50000-full-suite.json` |
| S5+S6 `tabs` — `perf.page` / `perf.page.process` median (ms) | 180,57 / 42,43 | 1.980,32 / 358,62 | `0`\* (quá hạn cửa sổ tab) | nt |
| S5+S6 `tabs` — `perf.map.process` median (ms) | 2,40 | 6,50 | `0`\* | nt |
| S5+S6 `tabs` — Heap max median (KB) | 28.577 | 41.636 | 45.897 | nt |
| S5+S6 `tabs` — `frameDurationCpuMs` P50 / P90 (ms) | 69,34 / 190,49 | 66,29 / 132,19 | 68,83 / 144,70 | nt |

*Bảng 4.6. Kết quả Macrobenchmark trạng thái baseline trên Emulator API 37 theo quy mô D1–D3*

*\*Ghi chú quan trọng về số liệu emulator baseline:*
- Tại D3 trong `StartupBenchmark`, `ReportDrawnWhen { !state.isLoading }` kích hoạt ngay khi lưới lịch tháng (`observeCalendar`) xong, trong khi `loadSelectedDay()` (`perf.page`) chạy bất đồng bộ tốn hơn 5 giây nên chưa kết thúc trong cửa sổ đo startup (`perf.pageCount = 0`). Do đó, Heap max tại thời điểm kết thúc cửa sổ startup chỉ phản ánh phần trước khi `listActive()` hoàn tất.
- Tương tự, ở kịch bản `tabs` tại D3, thao tác chuyển tab diễn ra nhanh hơn thời gian `page()` cũ hoàn thành (> 5 giây), khiến lát cắt `perf.page` bị hủy giữa chừng.
- Giá trị tuyệt đối của `frameDurationCpuMs` trên emulator x86_64 cao hơn nhiều lần so với máy thật do dựng hình qua tầng giả lập đồ họa máy chủ.

<!-- TODO lead: sau khi merge W1, W2, W3, chạy lại full suite Macrobenchmark trên Emulator để so sánh Before/After tạm thời (hoặc thay bằng số liệu máy thật ở mục 4.3) -->

---

### 4.3. Kết quả đối sánh trước/sau trên thiết bị thật

Hai bảng dưới đây là cấu trúc báo cáo chính thức trên thiết bị Android thật tầm trung (3 phiên × 10 lần lặp, trung vị và P90), sẽ được điền đầy đủ sau khi hoàn tất hợp nhất W1–W3 và chạy bộ đo theo `docs/report/HUONG-DAN-DO.md`.

#### 4.3.1. Đối sánh theo quy mô dữ liệu D1–D3 (Bảng A)

| Kịch bản | Chỉ số | D1 trước | D1 sau | D2 trước | D2 sau | D3 trước | D3 sau | Cải thiện D3 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| S1 | TTID khởi động lạnh (ms) | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` |
| S1 | TTFD khởi động lạnh (ms) | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` |
| S2 | TTFD khởi động ấm (ms) | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` |
| S3 | Frame P90 cuộn Search/Home (ms) | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` |
| S3 | Janky frames (`gfxinfo`, %) | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` |
| S4 | Tìm kiếm `perf.page` (ms) | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` |
| S6 | Bản đồ `perf.map.process` (ms) | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` |
| S7 | Số lần Flow phát lại thừa (lần) | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` |
| S8 | Truy vấn `repo.page(all, 50)` (ms) | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` |
| — | TOTAL PSS / Java Heap đỉnh (MB) | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` |
| S9 | Kích thước APK `benchmark` (MB) | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` |

*Bảng 4.7. Bảng A — Đối sánh trước/sau theo mức dữ liệu D1–D3 trên thiết bị thật (trung vị)*
<!-- TODO lead: điền số liệu máy thật (3 phiên × 10 lần lặp) theo HUONG-DAN-DO.md -->

#### 4.3.2. Tách đóng góp lũy tiến từng kỹ thuật tại D2 (Bảng B)

Nhờ cơ chế `PerfFlags` và tham số `perfCompilation` của Macrobenchmark, bảng này tách riêng mức đóng góp của từng nhóm kỹ thuật tại bộ dữ liệu D2 (10.000 giao dịch):

| Cấu hình lũy tiến (tại D2 = 10.000) | TTID / TTFD (ms) | Frame P90 (ms) | Search `perf.page` (ms) | Heap max / PSS (MB) | APK (MB) |
| --- | --- | --- | --- | --- | --- |
| Baseline (`PerfFlags` tắt hết, `CompilationMode.None`, chưa R8) | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` |
| + Nhóm 1a: SQL + Keyset (`optimized=true, fts=false`) | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` |
| + Nhóm 2a: FTS4 bỏ dấu (`fts=true`) | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` |
| + Nhóm 2b & 3a: Calendar/Widget/Map SQL + `distinctUntilChanged` (`aggregation=true`) | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` |
| + Nhóm 1b & 3c: Paging 3 Keyset + ổn định Compose | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` |
| + Nhóm 4a & 4b: Khởi tạo trì hoãn `AndroidPortableBackup` + R8 | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` |
| + Nhóm 4c: Baseline Profile (`perfCompilation=baseline`) | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` | `[cần đo]` |

*Bảng 4.8. Bảng B — Đóng góp lũy tiến của từng kỹ thuật tối ưu tại D2 trên thiết bị thật*
<!-- TODO lead: điền số liệu tách đóng góp từng bước bằng PerfFlags + perfCompilation sau khi hoàn tất đo -->

---

### 4.4. Tính khả thi và hạn chế

**Tính khả thi:**
- Toàn bộ các kỹ thuật tối ưu sử dụng API chính thức của AndroidX (Room, Paging 3, Tracing, Macrobenchmark, ProfileInstaller), Kotlin Coroutines/Flow và SQLite chuẩn; không yêu cầu thay đổi máy chủ (ứng dụng hoàn toàn ngoại tuyến) và không phá vỡ cấu trúc kiến trúc phân lớp sẵn có.
- Các tối ưu truy vấn giữ nguyên ngữ nghĩa nghiệp vụ và được kiểm chứng tương đương tự động qua `PageParityTest`, `CalendarFlowTest` và `SearchIndexMigrationTest`. Migration từ phiên bản CSDL 1 lên 2 chỉ lập lại chỉ mục FTS4 mà không làm mất hay thay đổi dữ liệu gốc của người dùng.
- Việc tích hợp `PerfFlags` giúp tái lập demo trước/sau trực tiếp trên một máy thật duy nhất mà không cần cài đi cài lại nhiều phiên bản APK.

**Các hạn chế đã ghi nhận:**
1. **Môi trường số liệu hiện tại:** Toàn bộ số liệu định lượng đã có ở thời điểm bản nháp này được đo trên Emulator `Pixel_8_Pro` (API 37), và phép đo S8 chạy trên build `debug` nên chỉ phản ánh chính xác mức cải thiện tương đối và quy luật tăng theo $N$, chưa thay thế được phép đo trên thiết bị thật cho TTID/TTFD và frame time.
2. **Thay đổi ngữ nghĩa tìm kiếm chuỗi con giữa từ:** Khi bật FTS4 (`SearchText.matchQuery`), tìm kiếm hoạt động theo tiền tố từng từ (ví dụ `"ca ph"` khớp `"Cà phê sữa"`), không còn khớp chuỗi con nằm giữa từ (như `"afe"` trong `"cafe"`). Đây là sự đánh đổi tiêu chuẩn của chỉ mục đảo để đổi lấy tốc độ $O(\log V + m)$ và hỗ trợ tiếng Việt không dấu.
3. **Đặc thù dữ liệu ảnh mô phỏng:** `PerfDatasetGenerator` sử dụng hard link từ 12 ảnh JPEG mẫu `1080 × 1440 px` để tránh chiếm hàng chục GB bộ nhớ máy thử nghiệm; do đó mức áp lực phân mảnh ổ đĩa và page cache của hệ điều hành sẽ nhẹ hơn so với 30.000 tệp ảnh hoàn toàn độc lập ngoài thực tế, dù bước giải mã Bitmap của Coil vẫn thực thi đầy đủ cho từng URI.
4. **Lịch sử commit thực tế:** Commit `4a56658` trên nhánh phát triển gộp chung phần tối ưu lịch tháng (O4) với một số thay đổi tính năng khác; vì nhánh đã được đẩy lên kho chung nên nhóm không viết lại lịch sử mà dùng `PerfFlags` để cô lập tác động khi đo.
5. **Các hạng mục đang hoàn thiện tích hợp:** Nhóm kỹ thuật Paging 3 cho Tìm kiếm, ổn định Compose, H4/H5/H7, bộ đếm Flow, `EXPLAIN QUERY PLAN`, R8, Baseline Profile và trì hoãn `AndroidPortableBackup` đang được triển khai song song và sẽ được cập nhật số liệu cuối cùng sau khi hợp nhất.

---

## CHƯƠNG 5: KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN

### 5.1. Kết quả đạt được

- **Về cơ sở lý thuyết:** Hệ thống hóa đầy đủ khung lý thuyết tối ưu hiệu năng ứng dụng Android *offline-first* giàu dữ liệu gồm quy trình dựng hình Compose và ngân sách khung hình (công thức 2.1–2.3), phân tích độ phức tạp B-Tree, `OFFSET` so với Keyset Pagination (2.4–2.7), chỉ mục đảo FTS4 (2.8), bộ nhớ Bitmap và GC (2.9–2.11), cơ chế phát lại `Flow` mức bảng của Room, tính ổn định Compose và chu trình khởi động ART/R8/Baseline Profile (2.12).
- **Về hạ tầng đo đạc:** Xây dựng hoàn chỉnh bộ công cụ đo tái lập gồm build `benchmark`, bộ sinh dữ liệu tất định D1–D3 (1k / 10k / 50k giao dịch), `PerfFlags` tách đóng góp từng kỹ thuật, `PerfTrace`, `:macrobenchmark` và kiểm thử S8.
- **Về triển khai và kết quả bước đầu:** Các tối ưu tầng dữ liệu đã hoàn thiện cho thấy mức cải thiện đột phá trên phép đo S8 tại D3 (50.000 giao dịch): thời gian `repo.page(all, 50)` giảm **99,8%** (5.120,86 ms → 8,47 ms), `repo.page(day, 200)` giảm **99,9%** (5.122,39 ms → 6,70 ms), tìm kiếm FTS4 trường hợp xấu nhất giảm **99,9%** so với bản cũ và **83,0%** so với `LIKE` (42,19 ms → 7,19 ms) kèm hỗ trợ tiếng Việt không dấu, `observeCalendar` giảm **73,9%** (28,35 ms → 7,39 ms) cùng loại bỏ phát lại thừa, còn `widget.candidates(15)` và `widget.latestFallback` giảm lần lượt **99,5%** và **99,99%**.
<!-- TODO lead: cập nhật tổng kết kết quả máy thật (Bảng A, Bảng B) và kết quả từ W1, W2, W3 sau khi hoàn thành đo -->

### 5.2. Hướng phát triển

1. **Nâng cấp Compose BOM và áp dụng Strong Skipping Mode mặc định:** Nâng cấp Compose BOM từ `2023.08.00` lên phiên bản mới hơn để tự động cải thiện khả năng bỏ qua tái cấu trúc cho các tham số chưa gắn `@Immutable` và tận dụng tối ưu của Compose Compiler mới.
2. **Tối ưu luồng Monthly Recap và thống kê dài hạn:** Xem xét đẩy phần lọc và sắp xếp trong `observeRecapTransactions()` xuống SQL hoặc chiếu cột tối giản thay vì nạp đầy đủ `TransactionWithImages` cho toàn bộ tháng khi mật độ ảnh cao.
3. **Đánh giá GPU Overdraw và Image Pipeline trên màn hình thư viện ảnh:** Khảo sát sâu hơn mức độ vẽ đè (Debug GPU Overdraw) và chiến lược tải trước (*prefetch*) cho trình xem ký ức theo ngày và carousel bản đồ.
4. **Mở rộng tiêu chí đo sang điện năng và kiểm thử tự động trong CI:** Kết hợp `PowerMetric` của Macrobenchmark để đo tác động lên pin khi dữ liệu lớn, đồng thời đưa kiểm thử hồi quy `EXPLAIN QUERY PLAN` và S8 vào quy trình tích hợp liên tục.

### 5.3. Lời kết

Tối ưu hiệu năng là quá trình kỹ thuật dựa trên bằng chứng: đo đạc để tìm đúng điểm nghẽn, can thiệp có chọn lọc, kiểm chứng tính đúng đắn rồi đo lại trong điều kiện kiểm soát. Qua nghiên cứu trên ứng dụng BillLocket, có thể thấy việc chuyển công việc lọc, sắp xếp, tìm kiếm toàn văn và tổng hợp từ tầng ứng dụng xuống đúng năng lực của SQLite cùng chỉ mục B-Tree/FTS4, kết hợp kiểm soát luồng phản ứng và tối ưu biên dịch khởi động ART, mang lại hiệu quả vượt trội khi quy mô dữ liệu tăng hàng chục lần. Bộ hạ tầng đo lường và các giải pháp trong báo cáo có thể tái sử dụng cho nhiều ứng dụng Android *offline-first* dùng Room và Jetpack Compose.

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
