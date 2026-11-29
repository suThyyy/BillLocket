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
- `[Họ tên thành viên 4 – MSSV]`

**Hà Nội, 2026**

</div>

---

## MỤC LỤC

- [DANH MỤC HÌNH ẢNH](#danh-mục-hình-ảnh)
- [DANH MỤC BẢNG BIỂU](#danh-mục-bảng-biểu)
- [DANH MỤC ĐOẠN MÃ](#danh-mục-đoạn-mã)
- [DANH MỤC TỪ VIẾT TẮT](#danh-mục-từ-viết-tắt)
- [LỜI MỞ ĐẦU](#lời-mở-đầu)
  - [1. Tính cấp thiết của đề tài](#1-tính-cấp-thiết-của-đề-tài)
  - [2. Đặt vấn đề tại ứng dụng BillLocket](#2-đặt-vấn-đề-tại-ứng-dụng-billlocket)
  - [3. Mục tiêu và nhiệm vụ nghiên cứu](#3-mục-tiêu-và-nhiệm-vụ-nghiên-cứu)
  - [4. Đối tượng và phạm vi nghiên cứu](#4-đối-tượng-và-phạm-vi-nghiên-cứu)
  - [5. Phương pháp nghiên cứu và bố cục](#5-phương-pháp-nghiên-cứu-và-bố-cục)
- [CHƯƠNG 1: TỔNG QUAN HỆ THỐNG VÀ BỐI CẢNH DỰ ÁN BILLLOCKET](#chương-1-tổng-quan-hệ-thống-và-bối-cảnh-dự-án-billlocket)
  - [1.1. Bức tranh tổng thể về hiệu năng ứng dụng di động và phạm vi đề tài](#11-bức-tranh-tổng-thể-về-hiệu-năng-ứng-dụng-di-động-và-phạm-vi-đề-tài)
  - [1.2. Hệ thống BillLocket](#12-hệ-thống-billlocket)
  - [1.3. Nền tảng thực thi: Android Runtime, Jetpack Compose và Room/SQLite](#13-nền-tảng-thực-thi-android-runtime-jetpack-compose-và-roomsqlite)
  - [1.4. Các điểm nghẽn hiệu năng trước tối ưu](#14-các-điểm-nghẽn-hiệu-năng-trước-tối-ưu)
  - [1.5. Mục tiêu kỹ thuật (KPIs)](#15-mục-tiêu-kỹ-thuật-kpis)
  - [1.6. Đóng góp và điểm khác biệt của đề tài](#16-đóng-góp-và-điểm-khác-biệt-của-đề-tài)
- [CHƯƠNG 2: CƠ SỞ LÝ THUYẾT VỀ TỐI ƯU TẦNG DỮ LIỆU, LUỒNG PHẢN ỨNG VÀ KHỞI ĐỘNG ỨNG DỤNG ANDROID](#chương-2-cơ-sở-lý-thuyết-về-tối-ưu-tầng-dữ-liệu-luồng-phản-ứng-và-khởi-động-ứng-dụng-android)
  - [2.1. Quy trình dựng hình Jetpack Compose, Frame Budget và hiện tượng Jank](#21-quy-trình-dựng-hình-jetpack-compose-frame-budget-và-hiện-tượng-jank)
  - [2.2. Độ phức tạp truy vấn, B-Tree Index và phân trang SQLite (OFFSET so với Keyset)](#22-độ-phức-tạp-truy-vấn-b-tree-index-và-phân-trang-sqlite-offset-so-với-keyset)
  - [2.3. Tìm kiếm toàn văn FTS4 và chỉ mục đảo](#23-tìm-kiếm-toàn-văn-fts4-và-chỉ-mục-đảo)
  - [2.4. Bộ nhớ Bitmap, Heap và áp lực Garbage Collection](#24-bộ-nhớ-bitmap-heap-và-áp-lực-garbage-collection)
  - [2.5. Cơ chế phát lại Flow của Room và tính ổn định trong Jetpack Compose](#25-cơ-chế-phát-lại-flow-của-room-và-tính-ổn-định-trong-jetpack-compose)
  - [2.6. Chu trình khởi động Android, JIT/AOT, R8 và Baseline Profile](#26-chu-trình-khởi-động-android-jitaot-r8-và-baseline-profile)
- [CHƯƠNG 3: THIẾT KẾ VÀ TRIỂN KHAI CÁC GIẢI PHÁP TỐI ƯU TRÊN BILLLOCKET](#chương-3-thiết-kế-và-triển-khai-các-giải-pháp-tối-ưu-trên-billlocket)
  - [3.1. Hạ tầng đo lường và cơ chế tách đóng góp bằng PerfFlags](#31-hạ-tầng-đo-lường-và-cơ-chế-tách-đóng-góp-bằng-perfflags)
  - [3.2. Dùng app nhiều năm vẫn nhanh](#32-dùng-app-nhiều-năm-vẫn-nhanh)
  - [3.3. Mở app và bấm Lưu không phải chờ](#33-mở-app-và-bấm-lưu-không-phải-chờ)
  - [3.4. Chụp hóa đơn liền tay: phát hiện và đề xuất](#34-chụp-hóa-đơn-liền-tay-phát-hiện-và-đề-xuất)
  - [3.5. Điều chỉnh so với kế hoạch ban đầu](#35-điều-chỉnh-so-với-kế-hoạch-ban-đầu)
  - [3.6. Tổng hợp các kỹ thuật tối ưu](#36-tổng-hợp-các-kỹ-thuật-tối-ưu)
  - [3.7. Sự cố trong quá trình thực hiện](#37-sự-cố-trong-quá-trình-thực-hiện)
- [CHƯƠNG 4: THỰC NGHIỆM VÀ ĐÁNH GIÁ KẾT QUẢ](#chương-4-thực-nghiệm-và-đánh-giá-kết-quả)
  - [4.1. Môi trường thử nghiệm, bộ dữ liệu và công cụ đo](#41-môi-trường-thử-nghiệm-bộ-dữ-liệu-và-công-cụ-đo)
  - [4.2. Kết quả đo sơ bộ trên Emulator API 37](#42-kết-quả-đo-sơ-bộ-trên-emulator-api-37)
  - [4.3. Kết quả đối sánh trước/sau trên thiết bị thật](#43-kết-quả-đối-sánh-trướcsau-trên-thiết-bị-thật)
  - [4.4. Tính khả thi và hạn chế](#44-tính-khả-thi-và-hạn-chế)
- [CHƯƠNG 5: KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN](#chương-5-kết-luận-và-hướng-phát-triển)
  - [5.1. Kết quả đạt được](#51-kết-quả-đạt-được)
  - [5.2. Hướng phát triển](#52-hướng-phát-triển)
  - [5.3. Bài học áp dụng cho developer](#53-bài-học-áp-dụng-cho-developer)
  - [5.4. Lời kết](#54-lời-kết)
- [TÀI LIỆU THAM KHẢO](#tài-liệu-tham-khảo)

---

## DANH MỤC HÌNH ẢNH

- **Hình 1.1.** Các mảng hiệu năng của ứng dụng di động và phạm vi của đề tài
- **Hình 1.2.** Giao diện màn hình chính (Home) của BillLocket với bộ dữ liệu D3 (50.000 giao dịch)
- **Hình 1.3.** Màn hình Tìm kiếm ở trạng thái đang tải sau 7 giây trước tối ưu tại D3 (50.000 giao dịch)
- **Hình 3.1.** Màn hình điều khiển bật/tắt kỹ thuật tối ưu (`PerfControlActivity`) và nhật ký thời gian thực thi
- **Hình 3.2.** Màn hình Tìm kiếm hiển thị kết quả tại D3 (50.000 giao dịch) sau khi tối ưu truy vấn SQL
- **Hình 4.1.** Thời gian `repo.page(all, 50)` theo số giao dịch N: bản cũ tăng theo N, bản SQL + keyset gần như không đổi (trung vị S8, emulator)
- **Hình 4.2.** Thời gian tải mỗi trang của màn Tìm kiếm với Paging 3 và `PagingSource` keyset theo độ sâu trang (emulator API 34, build debug)
- **Hình 4.3.** Thời gian tìm kiếm và heap đỉnh qua các bước tối ưu lũy tiến R0–R4 (emulator API 34, D1)

---

## DANH MỤC BẢNG BIỂU

- **Bảng 1.1.** Các mảng hiệu năng, kỹ thuật tiêu biểu và vị trí của đề tài
- **Bảng 1.2.** Vấn đề hiệu năng công khai của các app quản lý chi tiêu cùng loại
- **Bảng 1.3.** Năm mẫu lỗi lặp lại ở các app cùng loại, đối chiếu với BillLocket
- **Bảng 1.4.** Cách chia đề tài theo việc người dùng làm
- **Bảng 1.5.** Công nghệ cốt lõi của ứng dụng BillLocket
- **Bảng 1.6.** Các điểm nghẽn hiệu năng đã xác định trong mã nguồn trước tối ưu
- **Bảng 1.7.** Ngưỡng chuẩn dùng làm căn cứ cho KPI
- **Bảng 1.8.** Mục tiêu kỹ thuật (KPIs) và giả thuyết kiểm chứng
- **Bảng 3.1.** Ánh xạ giữa việc người dùng làm, nhóm kỹ thuật ban đầu và mã hạng mục trong kế hoạch đo
- **Bảng 3.2.** Kế hoạch thực thi truy vấn (`EXPLAIN QUERY PLAN`) tiêu biểu trước và sau tối ưu
- **Bảng 3.3.** Kết quả thí nghiệm N7 đánh giá chi phí subquery ảnh đại diện tại 10.000 và 50.000 giao dịch
- **Bảng 3.4.** Số lần phát lại `Flow` trước và sau `distinctUntilChanged` sau khi ghi dữ liệu không liên quan
- **Bảng 3.5.** Kết quả phân tích Compose Compiler Reports cho module `app` (variant `debug`)
- **Bảng 3.6.** Ba phép đo độ trễ lưu giao dịch
- **Bảng 3.7.** Kích thước APK và số lượng tham chiếu DEX trước và sau R8 + Resource Shrinking (S9)
- **Bảng 3.8.** Các bước chuẩn hóa ảnh khi chụp và bộ nhớ Bitmap tính từ mã (ảnh 16 MP)
- **Bảng 3.9.** Đề xuất B1–B4 cho luồng chụp hóa đơn
- **Bảng 3.10.** Các điều chỉnh và phát hiện kỹ thuật so với kế hoạch ban đầu
- **Bảng 3.11.** Tóm tắt các kỹ thuật tối ưu triển khai trên BillLocket
- **Bảng 4.1.** Thông số môi trường và thiết bị thử nghiệm
- **Bảng 4.2.** Cấu trúc bốn bộ dữ liệu thử nghiệm D1, D2, D2b, D3 (số ảnh D1, D2 thực tế từ `PerfDatasetGenerator` với `seed = 42`; giao dịch/ngày tính theo 30,4 ngày/tháng)
- **Bảng 4.3.** Danh sách kịch bản đo hiệu năng S1–S11
- **Bảng 4.4.** Công cụ đo và loại build tương ứng cho từng chỉ số
- **Bảng 4.5.** Kết quả đo S8 (thời gian truy vấn thuần DAO/Repository) trên Emulator API 37 theo quy mô D1–D3
- **Bảng 4.6.** Kết quả Macrobenchmark trạng thái baseline trên Emulator API 37 theo quy mô D1–D3
- **Bảng 4.7.** Bảng B trên emulator — đóng góp lũy tiến của từng kỹ thuật tại D1 (trung vị; trong ngoặc là khoảng min–max và số lần đo hợp lệ)
- **Bảng 4.8.** Thời gian truy vấn theo quy mô dữ liệu trên thiết bị thật (S8, trung vị)
- **Bảng 4.9.** Khởi động, tìm kiếm và cuộn ở D2b (20.000 giao dịch) trên thiết bị thật: ba bước A0 / A1 / A2 (trung vị, 10 lần lặp)
- **Bảng 4.10.** Độ trễ lưu một giao dịch theo quy mô dữ liệu trên thiết bị thật (S10, trung vị)
- **Bảng 4.11.** Thời gian và bộ nhớ khi chuẩn hóa ảnh chụp 16 MP (S11)
- **Bảng 4.12.** Bảng A — Đối sánh trước/sau theo mức dữ liệu D1–D3 trên thiết bị thật (trung vị)
- **Bảng 4.13.** Bảng B — Đóng góp lũy tiến của từng kỹ thuật tối ưu tại D2 trên thiết bị thật
- **Bảng 4.14.** Đối chiếu 6 kỹ thuật của Nhóm 2 với phần tương đương ở BillLocket

---

## DANH MỤC ĐOẠN MÃ

- **Đoạn mã 3.1:** Cơ chế chuyển mạch `PerfFlags`, gắn nhãn `PerfTrace` và `Perf.launchHome()` (rút gọn từ `PerfFlags.kt`, `PerfTrace.kt` và `Perf.kt`)
- **Đoạn mã 3.2:** Xây dựng truy vấn SQL có Keyset và chọn chỉ mục trong `TransactionPageQuery.kt` (rút gọn)
- **Đoạn mã 3.3:** `TransactionPagingSource` Keyset và `Pager` trong `TransactionSearchViewModel.kt` (rút gọn)
- **Đoạn mã 3.4:** Chuẩn hóa tiếng Việt không dấu và `MIGRATION_1_2` trong `SearchText.kt` và `BillLocketDatabase.kt`
- **Đoạn mã 3.5:** Trigger `MAX(rowid)` và truy vấn `LIMIT` cho Widget (H4/H5) trong `Daos.kt` và `TransactionRepositoryImpl.kt` (rút gọn)
- **Đoạn mã 3.6:** Truy vấn ảnh bản đồ chuyên dụng và cache tên danh mục (H7) trong `Daos.kt` và `TransactionRepositoryImpl.kt` (rút gọn)
- **Đoạn mã 3.7:** Đẩy tổng hợp lịch tháng xuống SQL và lọc phát lại bằng `distinctUntilChanged` trong `Daos.kt` và `TransactionRepositoryImpl.kt`
- **Đoạn mã 3.8:** Bộ đếm phát lại `Flow` (`PerfCounters.kt`) cho kịch bản S7 (rút gọn)
- **Đoạn mã 3.9:** Tránh tạo thực thể mới và truyền trạng thái hẹp trong `HomeExperience.kt` (rút gọn)
- **Đoạn mã 3.10:** Khởi tạo trì hoãn `AndroidPortableBackup` bằng `dagger.Lazy` trong `MainApplication.kt` và `AndroidPortableBackup.kt` (rút gọn)
- **Đoạn mã 3.11:** Trace `perf.save` trong `TransactionEditorViewModel.kt` và phép đo lưu theo $N$ trong `RepositoryQueryTimingTest.kt` (rút gọn)
- **Đoạn mã 3.12:** Cấu hình R8 với `-PperfNoMinify` (`app/build.gradle.kts`) và luật giữ chính (`app/proguard-rules.pro`)
- **Đoạn mã 3.13:** Hành trình sinh Baseline Profile trong `BaselineProfileGenerator.kt` (rút gọn)
- **Đoạn mã 3.14:** Giải mã và xoay ảnh trong `AndroidMediaStore.kt` (rút gọn)

---

## DANH MỤC TỪ VIẾT TẮT

| Từ viết tắt | Diễn giải |
| --- | --- |
| ANR | Application Not Responding (ứng dụng không phản hồi) |
| AOT | Ahead-of-Time (biên dịch trước khi chạy) |
| APK / AAB | Android Package / Android App Bundle |
| ART | Android Runtime |
| BOM | Bill of Materials |
| DAO | Data Access Object |
| DEX | Dalvik Executable |
| EQP | `EXPLAIN QUERY PLAN` (kế hoạch thực thi truy vấn của SQLite) |
| EXIF | Exchangeable Image File Format (siêu dữ liệu ảnh, gồm hướng xoay) |
| FPS | Frames Per Second (số khung hình mỗi giây) |
| FTS4 | Full-Text Search phiên bản 4 của SQLite |
| GC | Garbage Collection (thu gom rác bộ nhớ) |
| JIT | Just-in-Time (biên dịch trong lúc chạy) |
| KPI | Key Performance Indicator (chỉ số mục tiêu kỹ thuật) |
| MiB | Mebibyte ($2^{20}$ byte) |
| MP | Megapixel (triệu điểm ảnh) |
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

Khi rà lại mã theo từng hành trình người dùng, nhóm ghi nhận thêm hai điểm chưa có số đo:

- **Độ trễ khi bấm "Lưu":** mỗi lần lưu, mọi `Flow` theo dõi bảng `transactions` đều chạy lại. Đây đúng là lỗi mà app mã nguồn mở Cashew ghi nhận ở issue #1090 (trễ khoảng 1 giây ở vài nghìn giao dịch). BillLocket chưa từng đo độ trễ này theo quy mô dữ liệu.
- **Luồng chụp hóa đơn:** bước chuẩn hóa ảnh giải mã nguyên ảnh gốc của camera rồi mới thu nhỏ, và khóa nút chụp trong lúc xử lý (đọc mã, mục 3.4).

### 3. Mục tiêu và nhiệm vụ nghiên cứu

Mục tiêu của đề tài là khảo sát nguyên nhân gốc rễ của các điểm nghẽn hiệu năng trên BillLocket theo trục quy mô dữ liệu (1.000 / 10.000 / 20.000 / 50.000 giao dịch), triển khai các kỹ thuật tối ưu chuẩn Android và xây dựng quy trình đo đạc lặp lại, tách biệt đóng góp của từng kỹ thuật. Báo cáo trình bày theo **việc người dùng làm**, không theo tên kỹ thuật: (1) dùng app nhiều năm vẫn nhanh; (2) mở app và bấm Lưu không phải chờ; kèm (3) một phát hiện và đề xuất cho luồng chụp hóa đơn. Các nhiệm vụ cụ thể gồm:

- **Nhiệm vụ 1:** Phân tích kiến trúc hệ thống BillLocket, nền tảng thực thi (ART, Jetpack Compose, Room/SQLite) và hệ thống hóa cơ sở lý thuyết về frame budget, độ phức tạp truy vấn B-Tree/Keyset/FTS4, bộ nhớ Bitmap, cơ chế phát lại `Flow`, tính ổn định Compose và quy trình khởi động Android.
- **Nhiệm vụ 2:** Xây dựng hạ tầng đo hiệu năng có khả năng tái lập gồm build type `benchmark`, bộ sinh dữ liệu cố định (`PerfDatasetGenerator`), `PerfFlags` bật/tắt từng kỹ thuật trên cùng một tệp APK, các đoạn trace (`PerfTrace`), bộ đo Macrobenchmark và kiểm thử đo truy vấn thuần S8.
- **Nhiệm vụ 3:** Triển khai và kiểm chứng các kỹ thuật tối ưu, xếp theo việc người dùng làm:
  - *Dùng app nhiều năm vẫn nhanh:* phân trang Paging 3 kết hợp Keyset Pagination; tối ưu truy vấn SQLite gồm index, FTS4 bỏ dấu tiếng Việt, đánh giá bảng ảnh đại diện tính sẵn và `EXPLAIN QUERY PLAN`; giảm phát lại `Flow`, đẩy tổng hợp xuống SQL và ổn định Compose.
  - *Mở app và bấm Lưu không phải chờ:* khởi tạo trì hoãn; đo độ trễ lưu giao dịch theo quy mô dữ liệu; R8 và Baseline Profile là phần phụ có đo.
  - *Chụp hóa đơn liền tay:* phân tích mã, đo bộ nhớ và đề xuất cách sửa.
- **Nhiệm vụ 4:** Thực nghiệm so sánh trước/sau trên bốn mức dữ liệu D1, D2, D2b, D3, đánh giá mức đóng góp riêng lẻ của từng kỹ thuật, phân tích tính khả thi và hạn chế, đồng thời biên soạn hướng dẫn đo tái lập trên thiết bị thật.

### 4. Đối tượng và phạm vi nghiên cứu

- **Đối tượng nghiên cứu:** Tầng truy cập dữ liệu cục bộ (Room/SQLite), luồng dữ liệu phản ứng (`Kotlin Flow`/`StateFlow`), cơ chế tái cấu trúc giao diện Jetpack Compose và chu trình khởi động/đóng gói ứng dụng Android trên BillLocket.
- **Phạm vi nghiên cứu:** Tập trung vào các luồng trọng yếu chịu tác động trực tiếp từ quy mô dữ liệu lớn: khởi động ứng dụng (S1, S2), màn hình chính với lịch ảnh tháng (S3), tìm kiếm giao dịch (S3, S4), chuyển đổi màn hình Thống kê và Bản đồ (S5, S6), cập nhật Widget (S7), thời gian thực thi truy vấn DAO/Repository (S8), kích thước gói cài đặt APK (S9), độ trễ lưu giao dịch (S10) và bộ nhớ khi chuẩn hóa ảnh chụp (S11).
- **Ngoài phạm vi nghiên cứu:** Bảo mật dữ liệu, tiêu thụ điện năng/pin, pipeline AI/OCR nhận diện hóa đơn, đồng bộ đám mây, tối ưu GPU Overdraw, tối ưu dung lượng ảnh lưu trữ (chỉ ước tính và ghi ở hạn chế), bản đồ nền offline và nâng cấp Compose BOM `2023.08.00` (tránh làm lẫn tác động giữa nâng phiên bản thư viện và kỹ thuật tối ưu mã nguồn). Luồng chụp ảnh chỉ dừng ở mức phát hiện, đo và đề xuất (mục 3.4); màn Bản đồ chỉ nêu là hướng phát triển.

### 5. Phương pháp nghiên cứu và bố cục

Đề tài kết hợp phân tích lý thuyết (độ phức tạp thuật toán truy vấn, ngân sách khung hình, mô hình bộ nhớ và chu trình khởi động ART) với thực nghiệm định lượng trước/sau. Khác với cách đo chỉ gộp toàn bộ tối ưu vào một lần so sánh đơn lẻ, quy trình đo của nhóm bổ sung cơ chế chuyển mạch `PerfFlags` để tách đóng góp từng kỹ thuật, đo lặp nhiều lần và báo cáo trung vị (P50) cùng phân vị P90 trên các mốc quy mô dữ liệu 1.000, 10.000, 20.000 và 50.000 giao dịch. Mọi bảng trước/sau đều có cột "% thay đổi". Mục tiêu được đặt theo ngưỡng công khai của Android vitals và Nielsen, không tự đặt.

Bố cục báo cáo gồm năm chương:

- **Chương 1:** Bức tranh tổng thể, bài toán ngoài thực tế, hệ thống BillLocket, hiện trạng điểm nghẽn và mục tiêu kỹ thuật.
- **Chương 2:** Cơ sở lý thuyết về dựng hình Compose, truy vấn SQLite/FTS4, bộ nhớ Bitmap, `Flow` trong Room và chu trình khởi động Android.
- **Chương 3:** Thiết kế, triển khai các kỹ thuật tối ưu theo việc người dùng làm, phát hiện ở luồng chụp ảnh và các điều chỉnh so với kế hoạch ban đầu.
- **Chương 4:** Thiết lập thực nghiệm, công cụ đo, kết quả sơ bộ trên emulator, kết quả trên thiết bị thật, đối chiếu chiều rộng với Nhóm 2 cùng đánh giá hạn chế.
- **Chương 5:** Kết luận, bài học áp dụng cho developer và hướng phát triển.

---

## CHƯƠNG 1: TỔNG QUAN HỆ THỐNG VÀ BỐI CẢNH DỰ ÁN BILLLOCKET

### 1.1. Bức tranh tổng thể về hiệu năng ứng dụng di động và phạm vi đề tài

#### 1.1.1. Các mảng hiệu năng và vị trí của đề tài

Hiệu năng của một ứng dụng Android không phải một chỉ số duy nhất mà gồm nhiều mảng có công cụ đo và kỹ thuật riêng. Hình 1.1 xếp các mảng này cạnh nhau và đánh dấu phần đề tài tập trung.

<div align="center">
<img src="../assets/report/buc-tranh-tong-the.png" width="640" alt="Các mảng hiệu năng của ứng dụng di động và phạm vi đề tài" />
</div>

*Hình 1.1. Các mảng hiệu năng của ứng dụng di động và phạm vi của đề tài*

| Mảng hiệu năng | Câu hỏi người dùng cảm nhận | Kỹ thuật tiêu biểu | Vị trí trong đề tài |
| --- | --- | --- | --- |
| Khởi động | Mở app mất bao lâu mới dùng được? | Baseline Profile, R8, khởi tạo trì hoãn, App Startup | **Trọng tâm**: Mở app và bấm Lưu không phải chờ (mục 3.3) |
| Dữ liệu cục bộ & I/O | Danh sách, tìm kiếm, thống kê có chậm dần khi dữ liệu nhiều lên? | Index, truy vấn SQL có giới hạn, phân trang keyset, FTS, tổng hợp trong DB | **Trọng tâm**: Dùng app nhiều năm vẫn nhanh (mục 3.2) |
| Luồng phản ứng & tính toán lại | Một thay đổi nhỏ, hay một lần bấm Lưu, có kéo theo tính lại cả màn hình? | `distinctUntilChanged`, truy vấn hẹp, ổn định Compose | **Trọng tâm**: giảm phát lại (mục 3.2) và đo độ trễ lưu (mục 3.3) |
| Dựng hình & độ mượt | Cuộn có giật không? | Frame budget, giảm overdraw, làm phẳng layout, ảo hóa danh sách | Đo frame time để kiểm chứng tác động; không tối ưu riêng đồ họa |
| Bộ nhớ | App có tốn RAM, bị hệ thống đóng? | Giảm cấp phát, cache ảnh có giới hạn (LRU), giải mã đúng kích thước | Đo heap; luồng chụp ảnh có phát hiện mới, nêu ở dạng đề xuất (mục 3.4) |
| Dung lượng lưu trữ | Sau vài năm máy có báo đầy? | Thumbnail riêng, nén lại ảnh cũ, hạn mức dung lượng | Ngoài phạm vi tối ưu; ước tính và ghi ở hạn chế (mục 4.4.3) |
| Mạng | Tải dữ liệu có chậm, tốn dung lượng? | Cache HTTP, CDN, nén, gộp request | Ngoài phạm vi: ứng dụng ngoại tuyến, trừ bản đồ nền và AI gợi ý |
| Năng lượng | Có hao pin khi chạy nền? | WorkManager, gom việc nền, hạn chế vị trí | Ngoài phạm vi |
| Kích thước ứng dụng | Tải và cài có nặng? | R8 shrink, App Bundle theo ABI, tính năng tải động | Chỉ ghi nhận như số phụ của R8 |

*Bảng 1.1. Các mảng hiệu năng, kỹ thuật tiêu biểu và vị trí của đề tài*

Đề tài chọn ba mảng đầu vì đây là chỗ một ứng dụng *offline-first* chịu ảnh hưởng trực tiếp khi dữ liệu tăng: mọi giao dịch nằm trên máy, không có máy chủ gánh việc lọc và tổng hợp, nên chi phí truy vấn và tính lại tăng theo số giao dịch $N$ và rơi đúng vào lúc mở app và lúc thao tác. Các mảng đồ họa và bộ nhớ không bị bỏ qua mà được dùng làm thước đo phụ để chắc rằng tối ưu tầng dữ liệu cải thiện được trải nghiệm thật (frame time, heap).

**App offline nên mọi chi phí nằm trên máy người dùng.** DeliveryFood của Nhóm 2 có máy chủ, nên có thể phân trang ở API và giao việc thu nhỏ ảnh cho CDN. BillLocket không có máy chủ. Khi lịch sử dài ra, điện thoại của người dùng phải tự trả mọi chi phí:

- **CPU và luồng chính:** lọc, sắp xếp, tổng hợp trên cả bảng.
- **RAM (heap):** nạp danh sách giao dịch kèm ảnh vào bộ nhớ; giải mã ảnh khi chụp.
- **Bộ nhớ trong:** cơ sở dữ liệu, chỉ mục FTS và tệp ảnh gốc.

Vì vậy phân trang trong đề tài là phân trang **trên SQLite cục bộ**. Lý do dùng keyset thay cho `OFFSET` cũng nằm ở đây: `OFFSET` buộc SQLite duyệt bỏ qua các dòng phía trước, trên chính CPU của điện thoại.

#### 1.1.2. Bài toán ngoài thực tế

Các app cùng loại trên thị trường đã gặp đúng các vấn đề này. Bảng 1.2 chỉ liệt kê những trường hợp có nguồn công khai.

| App | Mô hình | Vấn đề hiệu năng công khai | Cách xử lý | Nguồn |
| --- | --- | --- | --- | --- |
| **Cashew** (Flutter, SQLite qua Drift, mã nguồn mở) | Offline-first, giống BillLocket nhất | Issue #1090: thêm giao dịch trễ "~1 giây+" ở 2.000+ giao dịch, vẫn "lag nặng" ở ~13.000 giao dịch / 62 ví. Ba nguyên nhân: bảng `transactions` không có index phụ; truy vấn danh sách `DEFAULT_LIMIT = 100000` kèm 5 JOIN; 62 stream `.watch()` cùng chạy lại sau mỗi lần ghi | Thêm index (bản beta 6.8.3, 24/11/2026); đề xuất `GROUP BY` thay vòng lặp theo ví (63 ms → ~2–3 ms); gói ghi vào một transaction để stream chỉ phát một lần | [16] |
| **Simplifi** (Quicken) | Có máy chủ | Chậm "không dùng được" sau khi nhập ~36.000 giao dịch | Nhân viên hỗ trợ khuyên giới hạn lịch sử tải về | [17] |
| **GnuCash, Money Manager Ex** (desktop, SQLite/tệp) | Offline | Chậm với tệp lớn; MMEX mất vài phút để xóa ~1.800 bản ghi | Người dùng tự **lưu trữ bớt các năm cũ** | [18], [19] |
| **BudgetFlow** | — | ~5 giây cập nhật số dư cho mỗi giao dịch | Yêu cầu cải tiến khi dữ liệu lớn | [20] |

*Bảng 1.2. Vấn đề hiệu năng công khai của các app quản lý chi tiêu cùng loại*

Nhóm không tìm thấy số liệu công khai về hiệu năng của Money Lover, MISA MoneyKeeper hay Locket, nên báo cáo không đưa ra nhận định nào về các app này.

Từ Bảng 1.2, có năm mẫu lỗi lặp lại. Bảng 1.3 đối chiếu từng mẫu với BillLocket.

| Mẫu lỗi | Ví dụ thị trường | BillLocket |
| --- | --- | --- |
| Thiếu index, quét cả bảng | Cashew | Đã sửa: index, FTS4, có bằng chứng `EXPLAIN QUERY PLAN` (mục 3.2.3–3.2.5) |
| Truy vấn không giới hạn, nạp cả lịch sử | Cashew (`LIMIT 100000`), Simplifi | Đã sửa: keyset + `LIMIT`, Paging 3 (mục 3.2.1–3.2.2) |
| Một lần ghi làm mọi màn hình tính lại | Cashew (62 stream) | Đã sửa một phần: `distinctUntilChanged`, truy vấn hẹp theo tháng (mục 3.2.6–3.2.7); đo độ trễ lưu theo $N$ ở mục 3.3.2 |
| Tính tổng bằng vòng lặp trên ứng dụng | Cashew (lặp từng ví), BudgetFlow | Đã sửa: đẩy tổng hợp xuống SQL (mục 3.2.6) |
| Khuyên người dùng xóa bớt năm cũ | Simplifi, GnuCash | BillLocket **không cần** làm vậy: đây chính là thông điệp của đề tài |

*Bảng 1.3. Năm mẫu lỗi lặp lại ở các app cùng loại, đối chiếu với BillLocket*

#### 1.1.3. Cách chia đề tài theo việc người dùng làm

Báo cáo không trình bày theo tên kỹ thuật mà theo **việc người dùng làm**. Mã và số đo của bốn nhóm kỹ thuật ban đầu được giữ nguyên, chỉ sắp xếp lại như Bảng 1.4.

| Việc người dùng làm | Nhóm kỹ thuật ban đầu | Nội dung | Mục |
| --- | --- | --- | --- |
| **Dùng app nhiều năm vẫn nhanh**: tìm hóa đơn cũ, lướt lịch sử, xem widget | Nhóm 1, 2, 3 | Paging 3 + keyset; index, FTS4 tiếng Việt không dấu, `EXPLAIN QUERY PLAN`; `distinctUntilChanged`, đẩy tổng hợp xuống SQL, sửa Widget/Bản đồ | 3.2 |
| **Mở app và bấm Lưu không phải chờ**: mở app buổi sáng, ghi ly cà phê | Nhóm 4, cộng phép đo mới | Khởi tạo trì hoãn `AndroidPortableBackup`; đo độ trễ lưu theo $N$; R8 và Baseline Profile là **phần phụ có đo** | 3.3 |
| **Chụp hóa đơn liền tay** (phát hiện, đề xuất) | Mới | Chuẩn hóa ảnh khi chụp giải mã nguyên ảnh 16 MP, xoay thêm một bản sao và khóa nút chụp | 3.4 |

*Bảng 1.4. Cách chia đề tài theo việc người dùng làm*

### 1.2. Hệ thống BillLocket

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
| Cơ sở dữ liệu & Phân trang | Room `2.7.1`, KSP, SQLite, Paging `3.3.6` |
| Dependency Injection | Dagger Hilt `2.51.1` |
| Xử lý ảnh & Camera | CameraX `1.4.2`, Coil 3 (`3.0.4`), ExifInterface `1.3.7` |
| Bản đồ & AI cục bộ | Google Maps Compose `6.1.2`, ML Kit Image Labeling `17.0.9` |
| Widget & Tác vụ nền | Jetpack Glance `1.1.1`, WorkManager `2.10.2` |
| Đo lường & Biên dịch ART | Macrobenchmark `1.5.0`, Baseline Profile plugin `1.4.1`, ProfileInstaller `1.4.1`, UIAutomator `2.3.0`, Tracing `1.2.0` |
| Công cụ build | Gradle `8.11.1`, AGP `8.9.0`, JDK 17, `minSdk 26` / `targetSdk 35` |

*Bảng 1.5. Công nghệ cốt lõi của ứng dụng BillLocket*

**Các thành phần đã được thiết kế tốt sẵn trong hiện trạng:** Trước khi tối ưu, mã nguồn đã có một số quyết định đúng đắn đóng vai trò điểm đối chứng:
1. `InsightsRepositoryImpl.observePeriod()` (`data/repository/FinancialRepositories.kt`) đã đẩy các phép tổng hợp xuống SQL (`periodTotals`, `categoryTotals`, `dayTotals`) thay vì tính trong Kotlin.
2. `AndroidMediaStore.normalize()` (`media/AndroidMediaStore.kt`) đã chuẩn hóa ảnh khi nhập/chụp bằng cách giới hạn cạnh dài tối đa `2560 px` (dự phòng `2048 px`), nén JPEG chất lượng 88% (tối đa 4 MB) và giải phóng Bitmap trung gian bằng `recycle()`. Tệp đầu ra vì vậy đã gọn. Tuy nhiên bước giải mã **trước** khi thu nhỏ vẫn đọc nguyên ảnh gốc của camera; đây là phát hiện ở mục 3.4.
3. `MainApplication` cấu hình Coil 3 sử dụng bộ nhớ đệm RAM 25% và bộ nhớ đệm đĩa 512 MB; widget giải mã ảnh qua `decodeWidgetBitmap()` với `inSampleSize` giới hạn cạnh dài 160–320 px.
4. `TransactionSearchViewModel` đã áp dụng cơ chế trì hoãn gõ (*debounce*) 250 ms (`delay(250)`) và hủy coroutine cũ (`searchJob?.cancel()`) khi người dùng nhập từ khóa liên tục.

### 1.3. Nền tảng thực thi: Android Runtime, Jetpack Compose và Room/SQLite

#### 1.3.1. Android Runtime (ART) và mô hình luồng

Ứng dụng Android chạy trên máy ảo Android Runtime (ART). Khi ứng dụng mới cài đặt mà chưa có hồ sơ biên dịch, mã DEX ban đầu được thông dịch hoặc biên dịch *Just-in-Time* (JIT) trong lúc chạy, gây tốn CPU ngay ở pha khởi động và các thao tác cuộn đầu tiên. Khi thiết bị nhàn rỗi hoặc khi ứng dụng cung cấp *Baseline Profile*, ART biên dịch trước (*Ahead-of-Time*, AOT) các lớp và phương thức nóng thành mã máy gốc, giúp giảm mạnh thời gian khởi động và giảm jank.

Về luồng thực thi, BillLocket sử dụng bốn nhóm luồng chính:
- **Main Thread (UI Thread):** Nhận sự kiện cảm ứng, chạy các pha Compose (Composition, Layout, Draw) và cập nhật trạng thái UI. Mọi tác vụ I/O hoặc xử lý tập dữ liệu lớn trên luồng này đều trực tiếp gây mất khung hình.
- **RenderThread:** Nhận danh sách lệnh vẽ (*display list*) từ Main Thread và gửi tới GPU để raster hóa.
- **Room Query / Transaction Executor và `Dispatchers.IO`:** Thực thi truy vấn SQLite, đọc/ghi tệp ảnh và sao lưu ngoài luồng chính.
- **Default Dispatcher:** Chạy các thao tác xử lý CPU (như gom nhóm hoặc biến đổi danh sách lớn nếu không đẩy xuống SQLite).

#### 1.3.2. Jetpack Compose và Room

Jetpack Compose chuyển đổi trạng thái (`StateFlow`) thành giao diện qua ba pha: *Composition* (xác định cây giao diện cần hiển thị), *Layout* (đo kích thước và đặt vị trí) và *Drawing* (ghi lệnh vẽ). Nhờ trình biên dịch Compose, các composable có tham số ổn định (*stable*) và không thay đổi giá trị có thể được bỏ qua (*skipped*) khi cha tái cấu trúc.

Room là lớp trừu tượng trên SQLite. Các hàm `suspend` thực thi truy vấn một lần trên luồng nền, trong khi các hàm trả về `Flow<T>` đăng ký trình theo dõi `InvalidationTracker` ở mức bảng để tự động chạy lại truy vấn mỗi khi bất kỳ giao dịch ghi nào tác động vào bảng liên quan.

### 1.4. Các điểm nghẽn hiệu năng trước tối ưu

Đối chiếu toàn bộ mã nguồn với kiến trúc dữ liệu ở quy mô 10.000–50.000 giao dịch, nhóm xác định tám nhóm điểm nghẽn (H1–H8). Khi rà lại theo hành trình người dùng, nhóm bổ sung H9 (lưu giao dịch) và H10 (chụp ảnh). Tất cả tổng hợp trong Bảng 1.6.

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
| H9 | `TransactionEditorViewModel.save()`, `TransactionRepositoryImpl.create()` | Mỗi lần lưu ghi `transactions` và `transaction_search`; sau đó mọi `Flow` theo dõi các bảng này (Home, lịch, widget, Thống kê) đều chạy lại. Chưa có số đo độ trễ lưu theo $N$. | Đúng mẫu lỗi Cashew #1090. Độ trễ "bấm Lưu → thấy kết quả" có thể tăng theo $N$. |
| H10 | `AndroidMediaStore.normalize()`, `CaptureViewModel`, `CaptureExperience.kt` | `decodeBounded()` chỉ thu nhỏ khi cạnh dài > 5.120 px, nên ảnh 16 MP (4608 × 3456) được giải mã nguyên; `orient()` tạo thêm một bản sao khi xoay; `isProcessing` khóa nút chụp đến khi xử lý xong. | Đỉnh native heap cao ở mỗi lần chụp; người dùng không chụp liền tay được (đọc mã, mục 3.4). |

*Bảng 1.6. Các điểm nghẽn hiệu năng đã xác định trong mã nguồn trước tối ưu*

Hình 1.2 và Hình 1.3 minh họa trạng thái thực tế của ứng dụng trên emulator với bộ dữ liệu D3 cũ (50.000 giao dịch trong 60 tháng, 29.867 ảnh) trước khi tối ưu: màn hình Home vẫn tải được lưới lịch tháng nhờ truy vấn giới hạn theo khoảng ngày, trong khi màn hình Tìm kiếm vẫn kẹt ở thanh tiến trình tải sau 7 giây do `page()` phải đọc toàn bộ 50.000 bản ghi vào bộ nhớ.

<div align="center">
<img src="../assets/perf/baseline-emulator-api37/n50000-home-2s.png" width="280" alt="Màn hình Home với bộ dữ liệu D3 (50.000 giao dịch)" />
</div>

*Hình 1.2. Giao diện màn hình chính (Home) của BillLocket với bộ dữ liệu D3 (50.000 giao dịch)*

<div align="center">
<img src="../assets/perf/baseline-emulator-api37/n50000-search-loading-7s.png" width="280" alt="Màn hình Tìm kiếm đang tải sau 7 giây trước tối ưu tại D3" />
</div>

*Hình 1.3. Màn hình Tìm kiếm ở trạng thái đang tải sau 7 giây trước tối ưu tại D3 (50.000 giao dịch)*

### 1.5. Mục tiêu kỹ thuật (KPIs)

Nhóm không tự đặt ngưỡng "nhanh" hay "chậm". Bảng 1.7 lấy ngưỡng công khai của Android vitals (Google dùng để đánh giá app trên Play Console) và của Nielsen về cảm nhận thời gian phản hồi.

| Chỉ số | Ngưỡng | Nguồn |
| --- | --- | --- |
| Khởi động lạnh bị coi là chậm | ≥ 5 s (ấm ≥ 2 s, nóng ≥ 1,5 s) | Android vitals, *App startup time* [1] |
| Ngân sách một khung hình | 16,7 ms ở 60 Hz (8,3 ms ở 120 Hz) | Android vitals, *Slow rendering* [2] |
| Khung hình bị "đơ" (*frozen frame*) | > 700 ms | Android vitals, *Frozen frames* [21] |
| ANR do thao tác | Luồng chính không phản hồi đầu vào trong 5 s | Android vitals, *ANRs* [22] |
| Cảm nhận của người dùng | 0,1 s = tức thì; 1 s = còn liền mạch; 10 s = mất tập trung | Nielsen, *Response Times* [23] |

*Bảng 1.7. Ngưỡng chuẩn dùng làm căn cứ cho KPI*

Quy ra cho BillLocket:

- **Lưu một giao dịch:** ≤ 100 ms để có cảm giác tức thì. Cashew bị người dùng phàn nàn ở mức ~1 s.
- **Chụp xong, sẵn sàng chụp tiếp:** ≤ 1 s.
- **Tìm kiếm:** có kết quả ≤ 1 s sau khi ngừng gõ.
- **Khởi động lạnh:** dưới 5 s và không tăng theo số năm dữ liệu.

Các mục tiêu trong Bảng 1.8 là giả thuyết kỹ thuật dùng để định hướng thiết kế và kiểm chứng thực nghiệm ở Chương 4, không phải số liệu cam kết trước khi đo.

| Việc người dùng làm | Nhóm chỉ số | Kịch bản liên quan | Mục tiêu kỳ vọng (ở mức dữ liệu D2–D3) | Ngưỡng tham chiếu |
| --- | --- | --- | --- | --- |
| Dùng app nhiều năm vẫn nhanh | Thời gian truy vấn `page()` | S8, S1, S4 | Giảm trên 90% so với bản gốc; thời gian gần như không tăng theo $N$ từ 1k đến 50k. | Một trang ≤ 16,7 ms |
| Dùng app nhiều năm vẫn nhanh | Độ trễ tìm kiếm ghi chú | S4, S8 | Giảm trên 80% ở trường hợp từ khóa hiếm/không khớp; hỗ trợ không phân biệt hoa/thường và dấu tiếng Việt. | Kết quả ≤ 1 s |
| Dùng app nhiều năm vẫn nhanh | Tổng hợp lịch và truy vấn Widget | S3, S7, S8 | Giảm thời gian tổng hợp tháng và truy vấn widget về mức vài mili-giây; loại bỏ phát lại `Flow` khi dữ liệu ngoài phạm vi thay đổi. | — |
| Dùng app nhiều năm vẫn nhanh | Độ mượt khung hình và bộ nhớ | S3, S5, S6 | Giảm `frameDurationCpuMs` P90 và tỷ lệ khung hình jank; giữ Java heap khi mở danh sách dài ổn định, không tỉ lệ tuyến tính với $N$. | 8,3 ms/khung ở 120 Hz; không có khung > 700 ms |
| Mở app và bấm Lưu không phải chờ | Khởi động và kích thước APK | S1, S2, S9 | Giảm TTID/TTFD khởi động lạnh khoảng 20–40% nhờ R8, Baseline Profile và trì hoãn khởi tạo; giảm kích thước APK phát hành (số phụ). | Lạnh < 5 s, ấm < 2 s |
| Mở app và bấm Lưu không phải chờ | Độ trễ lưu giao dịch | S10 | Không tăng theo $N$; bản sau thấp hơn bản trước ở phần "lưu rồi tính lại Home/widget". | ≤ 100 ms; Cashew ~1 s |
| Chụp hóa đơn liền tay | Thời gian và đỉnh native heap khi chuẩn hóa ảnh | S11 | Đo hiện trạng; ước tính mức giảm của đề xuất B1–B4. | Sẵn sàng chụp tiếp ≤ 1 s |

*Bảng 1.8. Mục tiêu kỹ thuật (KPIs) và giả thuyết kiểm chứng*

### 1.6. Đóng góp và điểm khác biệt của đề tài

So với các đề tài tối ưu hiệu năng thường gặp (giảm bộ nhớ ảnh, giảm overdraw, giảm kích thước APK), đề tài có các điểm riêng sau. Điểm 1–6 đã có mã nguồn và số đo; điểm 7–8 được bổ sung khi rà lại theo việc người dùng làm:

1. **Đo theo quy mô dữ liệu, theo hồ sơ người dùng thật:** cùng một phép đo ở 1.000 / 10.000 / 20.000 / 50.000 giao dịch có ảnh, giữ mật độ ~280 giao dịch/tháng (người ghi chép kỹ) và chỉ tăng **số năm lịch sử**. Kết quả cho thấy chi phí cũ tăng theo $N$ còn chi phí mới gần như không đổi.
2. **Tách đóng góp từng kỹ thuật trong cùng một bản cài:** cơ chế `PerfFlags` bật/tắt từng kỹ thuật, nên trước/sau được đo trên cùng thiết bị, cùng dữ liệu, cùng bản build.
3. **Tìm kiếm tiếng Việt không dấu bằng FTS4:** tự chuẩn hóa văn bản (bỏ dấu, `đ → d`) khi ghi chỉ mục và khi tìm, thay cho tokenizer `unicode61` không có sẵn trên mọi phiên bản SQLite của Android.
4. **Paging 3 với `PagingSource` keyset tự viết** thay cho `PagingSource` mặc định của Room (dùng `OFFSET`).
5. **Bằng chứng ở mức cơ sở dữ liệu:** kế hoạch thực thi `EXPLAIN QUERY PLAN` trước/sau và bộ đếm số lần `Flow` phát lại.
6. **Kết quả âm được đo và ghi nhận:** bảng ảnh đại diện tính sẵn (N7) và gắn `@Immutable` hàng loạt (N4) được đánh giá bằng số đo và kết luận không cần làm — tránh thêm độ phức tạp không đem lại lợi ích.
7. **Đo độ trễ "bấm Lưu" theo quy mô dữ liệu, so trực tiếp với Cashew #1090:** phép đo `save.create` và `save.createAndRefresh` (bản cũ và bản mới) ở 1k–50k giao dịch, cùng trace `perf.save` trên giao diện (mục 3.3.2).
8. **Phát hiện ở luồng chụp hóa đơn:** chỉ ra từ mã nguồn rằng ảnh 16 MP được giải mã nguyên rồi xoay thành bản sao, đo bằng `PerfMemory`, và đề xuất bốn bước sửa B1–B4 (mục 3.4).

R8 và Baseline Profile **không** phải đóng góp chính. Chúng được giữ như phần phụ có đo, viết theo hướng khởi động, kèm giải thích cơ chế (mục 3.3.3–3.3.4).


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

Các kiểu nguyên thủy, `String`, hàm lambda không nắm giữ tham chiếu bất ổn và các lớp bất biến được chú thích `@Immutable` (hoặc `@Stable`) là ổn định. Ngược lại, các giao diện tập hợp chuẩn của Kotlin như `List<T>`, `Set<T>`, `Map<K, V>` theo mặc định trước đây bị coi là **không ổn định** vì có thể trỏ tới thực thể khả biến (`MutableList`), khiến composable nhận chúng trở thành *non-skippable*. Tuy nhiên, từ trình biên dịch Compose tích hợp trong Kotlin `2.0.20+`, chế độ **Strong Skipping Mode** được bật mặc định: mọi hàm *restartable* đều trở thành *skippable*, trong đó tham số ổn định được so sánh bằng `equals()` còn tham số không ổn định được so sánh theo tham chiếu đối tượng (`===`). Dưới Strong Skipping, việc ngăn tái cấu trúc dư thừa tập trung vào việc tránh tạo thực thể mới cho tham số trong mỗi lần recompose (bằng `remember`) và tránh truyền cả đối tượng trạng thái lớn xuống các thành phần con chỉ cần một phần dữ liệu.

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

Chương này xếp các kỹ thuật theo **việc người dùng làm** (Bảng 1.4): mục 3.2 "Dùng app nhiều năm vẫn nhanh", mục 3.3 "Mở app và bấm Lưu không phải chờ", mục 3.4 "Chụp hóa đơn liền tay" (phát hiện và đề xuất). Mỗi kỹ thuật vẫn được trình bày theo trình tự thống nhất: **Vấn đề → Giải pháp trong mã nguồn → Hiệu quả**. Các đoạn mã được trích rút gọn trực tiếp từ mã nguồn đã hợp nhất kèm tên tệp; số liệu đối sánh Macrobenchmark toàn luồng trước/sau và đóng góp lũy tiến được tổng hợp ở Chương 4.

Để thống nhất giữa kế hoạch đo ban đầu (`docs/21-PERFORMANCE-MEASUREMENT-PLAN.md`), bốn nhóm kỹ thuật ban đầu và cách chia mới, Bảng 3.1 ánh xạ các mã cũ (`O1`–`O6`) sang từng mục của chương.

| Việc người dùng làm (mục) | Nhóm kỹ thuật ban đầu | Mã trong kế hoạch 21 / mã nguồn | Nội dung chính |
| --- | --- | --- | --- |
| Dùng app nhiều năm vẫn nhanh (3.2.1–3.2.2) | Nhóm 1: Phân trang Paging 3 + Keyset | `O1` (SQL + Keyset), `O5` (Paging 3) | Viết lại `page()` bằng SQL + Keyset; tích hợp Paging `3.3.6` với `TransactionPagingSource` Keyset cho màn Tìm kiếm |
| Dùng app nhiều năm vẫn nhanh (3.2.3–3.2.5) | Nhóm 2: Tối ưu truy vấn SQLite | `O2` (commit ghi `O3`: FTS4), `O3`/`O4` (Widget H4/H5, Map H7), N7 | Index, FTS4 + bỏ dấu tiếng Việt, `CROSS JOIN` + `+deleted_at`, trigger `MAX(rowid)`, `EXPLAIN QUERY PLAN` và đánh giá bảng ảnh đại diện |
| Dùng app nhiều năm vẫn nhanh (3.2.6–3.2.8) | Nhóm 3: Giảm phát lại Flow & ổn định Compose | `O4` (Calendar SQL + `distinctUntilChanged`), S7 (`PerfCounters`), N4 | Tổng hợp SQL lịch tháng, lọc trùng 4 `Flow`, bộ đếm `PerfCounters`, đánh giá Strong Skipping và tối ưu `HomeExperience` |
| Mở app và bấm Lưu không phải chờ (3.3) | Nhóm 4: Tối ưu khởi động & đóng gói, cộng phép đo lưu mới | `O6`, N3, S10 | Khởi tạo trì hoãn `AndroidPortableBackup` (`dagger.Lazy`); đo `save.create` / `save.createAndRefresh` và trace `perf.save`; bật R8 + `-PperfNoMinify`, tích hợp Baseline Profile (`1.4.1`) là phần phụ |
| Chụp hóa đơn liền tay (3.4) | Mới (phát hiện, đề xuất) | S11 | Đo `PerfMemory.measureNative("capture.normalize")`; đề xuất B1–B4 |

*Bảng 3.1. Ánh xạ giữa việc người dùng làm, nhóm kỹ thuật ban đầu và mã hạng mục trong kế hoạch đo*

### 3.1. Hạ tầng đo lường và cơ chế tách đóng góp bằng `PerfFlags`

- **Vấn đề:** Nếu chỉ so sánh giữa hai bản build ở hai commit cách xa nhau, khó tách bạch mức đóng góp của từng kỹ thuật tối ưu trên cùng thiết bị và cùng tập dữ liệu. Ngoài ra, đo trên build `debug` bị sai lệch nặng do mã Compose debug không được tối ưu; còn trên bản `benchmark`, việc khai báo `PerfControlActivity` là một `LAUNCHER` thứ hai từng khiến `startActivityAndWait()` của Macrobenchmark mở nhầm màn điều khiển thay vì `MainActivity`.
- **Giải pháp trong mã nguồn:**
  - Tạo build type `benchmark` trong `app/build.gradle.kts` kế thừa từ `release` (ký bằng debug key, `isDebuggable = false`, `<profileable android:shell="true" />` trong `app/src/benchmark/AndroidManifest.xml`), bổ sung thuộc tính Gradle `-PperfNoMinify=true` để có thể build không R8 nhằm tách riêng đóng góp của R8 trên cùng mã nguồn.
  - Xây dựng `PerfFlags` (`app/src/main/java/com/billlocket/app/perf/PerfFlags.kt`) quản lý năm cờ độc lập (`optimizedQueries`, `ftsSearch`, `sqlAggregation`, `pagingSearch`, `deferredStartup`) trong `SharedPreferences`. Bản `release` luôn giữ mọi cờ ở `true`; bản `benchmark` cung cấp `PerfControlActivity` cho phép chuyển cờ qua giao diện hoặc lệnh `adb shell am start` (Hình 3.1).
  - Bọc các đoạn thực thi trọng yếu bằng `PerfTrace` (`perf.app.onCreate`, `perf.page`, `perf.page.process`, `perf.calendar.process`, `perf.map.process`, `perf.widgetPhoto.process`, `perf.widgetCandidates`, `perf.period`, `perf.save`), đo thời gian và đỉnh native heap của bước chuẩn hóa ảnh bằng `PerfMemory.measureNative` (mục 3.4), gắn `ReportDrawnWhen { !state.isLoading }` trong `HomeExperience.kt` để đo TTFD, và thêm `Perf.launchHome()` trong `macrobenchmark/.../Perf.kt` mở tường minh `MainActivity` (Đoạn mã 3.1).

*Đoạn mã 3.1: Cơ chế chuyển mạch `PerfFlags`, gắn nhãn `PerfTrace` và `Perf.launchHome()` (rút gọn từ `PerfFlags.kt`, `PerfTrace.kt` và `Perf.kt`)*
```kotlin
// app/src/main/java/com/billlocket/app/perf/PerfFlags.kt
object PerfFlags {
    @Volatile var optimizedQueries: Boolean = true; private set // O1: SQL + keyset
    @Volatile var ftsSearch: Boolean = true; private set        // FTS4 bỏ dấu
    @Volatile var sqlAggregation: Boolean = true; private set   // H4/H5/H6/H7 + distinctUntilChanged
    @Volatile var pagingSearch: Boolean = true; private set     // Paging 3 keyset cho Search
    @Volatile var deferredStartup: Boolean = true; private set  // Trì hoãn AndroidPortableBackup
}

// app/src/main/java/com/billlocket/app/perf/PerfTrace.kt
object PerfTrace {
    @PublishedApi internal val cookies = AtomicInteger()
    suspend inline fun <T> suspending(name: String, crossinline block: suspend () -> T): T =
        traceAsync(name, cookies.incrementAndGet()) { block() }
    inline fun <T> blocking(name: String, crossinline block: () -> T): T = trace(name) { block() }
    const val APP_ON_CREATE = "perf.app.onCreate"
}

// macrobenchmark/src/main/java/com/billlocket/macrobenchmark/Perf.kt
fun MacrobenchmarkScope.launchHome() =
    startActivityAndWait(Intent(Intent.ACTION_MAIN).setClassName(PACKAGE, "$PACKAGE.MainActivity"))
```

<div align="center">
<img src="../assets/perf/o1-emulator-api37/perf-control-screen.png" width="280" alt="Màn hình PerfControlActivity bật tắt chế độ đo hiệu năng" />
</div>

*Hình 3.1. Màn hình điều khiển bật/tắt kỹ thuật tối ưu (`PerfControlActivity`) và nhật ký thời gian thực thi*

- **Hiệu quả:** Cho phép thực hiện phép đo công bằng trên **cùng một tệp APK và cùng cơ sở dữ liệu đã nạp**, tách riêng đóng góp của từng kỹ thuật (O1, FTS4, tổng hợp SQL + Flow, Paging 3, khởi tạo trì hoãn, R8 và Baseline Profile) và đảm bảo mọi kịch bản Macrobenchmark luôn khởi chạy đúng `MainActivity`.

---

### 3.2. Dùng app nhiều năm vẫn nhanh

Người dùng ghi chép kỹ tạo khoảng 280 giao dịch mỗi tháng. Mỗi tháng không nhiều thêm; cái tăng lên là **số năm lịch sử**. Mục này gom ba nhóm kỹ thuật ban đầu, cùng trả lời câu hỏi "tìm hóa đơn cũ, lướt lịch sử, xem widget có chậm dần theo năm không":

- mục 3.2.1–3.2.2 (nhóm 1 ban đầu): Paging 3 + keyset;
- mục 3.2.3–3.2.5 (nhóm 2 ban đầu): index, FTS4 tiếng Việt không dấu, `EXPLAIN QUERY PLAN`;
- mục 3.2.6–3.2.8 (nhóm 3 ban đầu): `distinctUntilChanged`, đẩy tổng hợp xuống SQL, sửa Widget/Bản đồ và ổn định Compose.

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

- **Hiệu quả:** Trên bộ đo S8 (Emulator API 37), thời gian `repo.page(all, 50)` tại D3 (50.000 giao dịch) giảm từ **5.120,86 ms** xuống **8,47 ms** (giảm 99,8%, nhanh gấp ~605 lần), gần như không đổi khi dữ liệu tăng từ 1.000 lên 50.000 bản ghi (8,82 ms → 7,13 ms → 8,47 ms). Màn hình Tìm kiếm hiển thị kết quả tức thì thay vì kẹt tải hơn 7 giây (Hình 3.2).

#### 3.2.2. Tích hợp Paging 3 với `PagingSource` Keyset tự viết cho màn Tìm kiếm

- **Vấn đề:** Sau khi tối ưu SQL cho `page()`, màn hình Tìm kiếm (`TransactionSearchViewModel.kt`) vẫn gọi một lần `PageRequest(limit = PageRequest.MAX_LIMIT)` cắt cứng tối đa 200 dòng, khiến người dùng không thể cuộn xem các giao dịch cũ hơn khi tập kết quả lớn. Trong khi đó, màn Home chỉ hiển thị giao dịch của một ngày đang chọn nên không cần phân trang dài. Nếu dùng `PagingSource` mặc định do Room sinh ra, SQLite sẽ truy vấn bằng `LIMIT ... OFFSET ...`, làm mất độ phức tạp $O(\log N + k)$ của Keyset khi cuộn sâu. Ngoài ra, Paging `3.4+` kéo theo `compose.runtime 1.10.0`, đè Compose BOM `2023.08.00` của dự án.
- **Giải pháp trong mã nguồn:**
  - Chọn **Paging `3.3.6`** (`androidx-paging-runtime`, `androidx-paging-compose`, `androidx-paging-testing`), phiên bản ổn định cuối dòng 3.3 khớp đúng Compose `1.5.0` trong BOM `2023.08.00`.
  - Viết `TransactionPagingSource` (`app/src/main/java/com/billlocket/app/feature/transaction/search/TransactionPagingSource.kt`) kế thừa `PagingSource<PageCursor, TransactionSummary>` đặt ở tầng `feature` (giữ lớp `domain` thuần Kotlin, chỉ phụ thuộc interface `TransactionRepository`). Hàm `load()` gọi `repository.page(filter, PageRequest(loadSize.coerceIn(1, 200), params.key))`, đặt `prevKey = null` và `nextKey = result.value.next?.before`. Hàm `getRefreshKey()` trả `null` vì con trỏ keyset chỉ đi tiếp về phía bản ghi cũ hơn (khởi động lại giữa danh sách sẽ mất các dòng phía trên).
  - Trong `TransactionSearchViewModel.kt`, nối `requests.flatMapLatest` với `Pager(PagingConfig(pageSize = 50, enablePlaceholders = false))` (giữ debounce 250 ms khi gõ chữ, tải ngay khi đổi chip lọc) và `.cachedIn(viewModelScope)`, điều khiển bật/tắt qua `PerfFlags.pagingSearch` (`--ez paging`) (Đoạn mã 3.3). Trong `TransactionSearchScreen.kt`, hiển thị bằng `collectAsLazyPagingItems()`, khóa phần tử `itemKey { it.id.value }`, bổ sung trạng thái tải trang nối tiếp (`search_append_loading`) và nút thử lại khi lỗi.

*Đoạn mã 3.3: `TransactionPagingSource` Keyset và `Pager` trong `TransactionSearchViewModel.kt` (rút gọn)*
```kotlin
// app/src/main/java/com/billlocket/app/feature/transaction/search/TransactionPagingSource.kt
class TransactionPagingSource(
    private val repository: TransactionRepository,
    private val filter: TransactionFilter,
) : PagingSource<PageCursor, TransactionSummary>() {
    override suspend fun load(params: LoadParams<PageCursor>): LoadResult<PageCursor, TransactionSummary> {
        if (params is LoadParams.Prepend) return LoadResult.Page(emptyList(), prevKey = null, nextKey = null)
        val request = PageRequest(params.loadSize.coerceIn(1, PageRequest.MAX_LIMIT), params.key)
        return when (val result = repository.page(filter, request)) {
            is Outcome.Success -> LoadResult.Page(result.value.items, prevKey = null, nextKey = result.value.next?.before)
            is Outcome.Failure -> LoadResult.Error(PageLoadException(result.reason))
        }
    }
    override fun getRefreshKey(state: PagingState<PageCursor, TransactionSummary>): PageCursor? = null
}

// app/src/main/java/com/billlocket/app/feature/transaction/search/TransactionSearchViewModel.kt
val results: Flow<PagingData<TransactionSummary>> =
    if (!pagingEnabled) emptyFlow()
    else requests.flatMapLatest { request ->
        flow {
            if (request.debounce) delay(SEARCH_DEBOUNCE_MS)
            emitAll(
                Pager(PagingConfig(pageSize = PAGE_SIZE, enablePlaceholders = false)) {
                    TransactionPagingSource(transactions, request.filter)
                }.flow,
            )
        }
    }.cachedIn(viewModelScope)
```

- **Hiệu quả:** Bỏ hoàn toàn giới hạn 200 dòng trên màn Tìm kiếm; 7/7 kiểm thử đơn vị trong `TransactionPagingSourceTest` (gồm trường hợp 437 dòng cắt qua nhiều mốc thời gian trùng `occurred_at`) đều đạt. Kết quả đo `SearchPagingTimingTest` trên emulator API 34 (`docs/assets/perf/final-emulator-api34/search-paging-timing.txt`, tải liên tiếp 40 trang × 50 dòng = 2.000 dòng) xác nhận thời gian mỗi trang giữ phẳng theo độ sâu (10k: trang 1 = 46,6 ms, trang 40 = 25,7 ms; 50k: trang 1 = 33,1 ms, trang 40 = 20,2 ms; tìm từ khóa `"cafe"` ở 50k: 43,9 ms → 34,0 ms), không xuất hiện hiện tượng chậm dần như `OFFSET` và mức chênh lệch heap dao động quanh 0 nhờ GC. Hiệu quả trên luồng UI Macrobenchmark (S3/S4) được đối sánh ở Chương 4.

#### 3.2.3. Tìm kiếm toàn văn FTS4 kết hợp chuẩn hóa bỏ dấu tiếng Việt

- **Vấn đề:** Trước tối ưu, tìm kiếm ghi chú duyệt toàn bộ danh sách trong bộ nhớ bằng `String.contains(ignoreCase = true)` ($O(N)$). Khi chuyển sang SQL `LIKE '%q%'`, truy vấn không dùng được B-Tree nên khi tìm từ khóa hiếm hoặc không tồn tại vẫn phải quét toàn bảng (`repo.page(search-none, 200)[sql]` mất 42,19 ms ở D3), đồng thời `LIKE` mặc định của SQLite chỉ không phân biệt hoa/thường cho ASCII và không khớp giữa `"ca phe"` với `"Cà phê"`.
- **Giải pháp trong mã nguồn:**
  - Xây dựng tiện ích `SearchText` (`app/src/main/java/com/billlocket/app/data/local/SearchText.kt`) chuẩn hóa văn bản theo chuỗi: chuyển chữ thường, đổi `'đ' → 'd'`, phân tách chuẩn Unicode `NFD`, xóa dấu tổ hợp `\p{Mn}+`, thay ký tự phân cách bằng khoảng trắng (Đoạn mã 3.4).
  - Văn bản gốc vẫn giữ nguyên trong `transactions.note`; chỉ bảng ảo `@Fts4(notIndexed = ["transaction_id"])` `transaction_search` lưu bản đã chuẩn hóa.
  - Hàm `SearchText.matchQuery()` tách truy vấn người dùng thành các token chuẩn hóa dạng tiền tố (`"ca* phe*"`), đưa vào câu truy vấn `t.id IN (SELECT transaction_id FROM transaction_search WHERE transaction_search MATCH ?)` trong `TransactionPageQuery.kt`. Do token chỉ gồm chữ thường và chữ số, truy vấn miễn nhiễm với lỗi cú pháp toán tử `MATCH`.
  - Bổ sung `MIGRATION_1_2` trong `BillLocketDatabase.kt` (nâng phiên bản schema từ 1 lên 2, không đổi cấu trúc bảng) gọi `SearchText.rebuildIndex(db)` để lập lại chỉ mục cho dữ liệu cũ; kiểm chứng tương thích bằng `SearchIndexMigrationTest` và `PageParityTest.ftsIgnoresCaseAndVietnameseDiacritics()`.

*Đoạn mã 3.4: Chuẩn hóa tiếng Việt không dấu và `MIGRATION_1_2` trong `SearchText.kt` và `BillLocketDatabase.kt`*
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

#### 3.2.4. Tối ưu kế hoạch kết bảng cho truy vấn Widget (H4, H5) và Bản đồ (H7)

- **Vấn đề:**
  1. Trong `ProjectionDao.widgetCandidates(limit)`, truy vấn `JOIN` giữa `transactions`, `transaction_images` và `categories` khiến bộ tối ưu SQLite duyệt qua toàn bộ bảng rồi dựng `TEMP B-TREE FOR ORDER BY` trước khi cắt `LIMIT 15` (95,16 ms ở D3). Nhánh dự phòng khi không có ảnh (`WidgetCommon.kt`) gọi `observeCalendarRange(0L, todayEpochDay).first()` nạp toàn bộ bảng từ năm 1970 (4.133,20 ms ở D3).
  2. Trong `TransactionRepositoryImpl.kt`, `observeWidgetPhoto()` (H4) quan sát `observeActive()` (toàn bộ bảng kèm ảnh) và gọi `categoryDao.listAll()` mỗi lần phát chỉ để lấy 1 ảnh mới nhất; `widgetPhotoCandidates(limit)` (H5) gọi `transactionDao.listActive()` chỉ để tra `categoryId` (4.268,72 ms ở D3).
  3. Hàm `observeMapPhotos()` (H7) dùng mốc giả $\pm 1$ triệu năm khi không có khoảng ngày (`-365_243_219_162L .. 365_241_780_471L`), nạp cả những giao dịch không có ảnh/tọa độ và gọi lại `categoryDao.listAll()` ở mỗi lần phát.
- **Giải pháp trong mã nguồn:**
  - **Widget (H4, H5 và `WidgetCommon.kt`):**
    - Bổ sung `ProjectionDao.widgetCandidatesFast(limit)` và `TransactionDao.latestActiveAtOrBefore(nowEpochMillis)` sử dụng `CROSS JOIN` cùng `+t.deleted_at IS NULL` để cố định thứ tự kết bảng đi theo chỉ mục `index_transactions_occurred_at_id` và dừng ngay tại `LIMIT`.
    - Cho `observeWidgetPhoto()` và `widgetPhotoCandidates()`, thêm bản chiếu gọn `WidgetPhotoRow` (có sẵn `category_id` và `category_name` để địa phương hóa mà không cần gọi `listActive()` hay `categoryDao.listAll()`), truy vấn `widgetPhotoCandidatesAtOrBefore(now, limit)` (bỏ `, i.id` thừa ở `ORDER BY` vì bảng `transaction_images` đã có `UNIQUE(transaction_id, position)`) và `widgetPhotoById(transactionId, now)` tra cứu khóa chính $O(1)$ cho giao dịch được ghim (Đoạn mã 3.5).
    - Để giữ thời điểm `clock.nowEpochMillis()` luôn mới qua mỗi lần phát (nếu truyền cố định `:now` vào `@Query Flow` thì mọi giao dịch tạo sau thời điểm đăng ký sẽ có `occurred_at > now_cũ` và bị ẩn vĩnh viễn), nhóm thiết kế truy vấn kích hoạt siêu nhẹ `observeWidgetPhotoTrigger()` tính tổng `MAX(rowid)` trên 3 bảng (`transactions`, `transaction_images`, `categories` — chỉ 3 phép seek $O(\log N)$ để nhận sự kiện thay đổi từ Room `InvalidationTracker`), sau đó mới gọi truy vấn `LIMIT 1` với `now` hiện tại và lọc trùng bằng `distinctUntilChanged()`.

*Đoạn mã 3.5: Trigger `MAX(rowid)` và truy vấn `LIMIT` cho Widget (H4/H5) trong `Daos.kt` và `TransactionRepositoryImpl.kt` (rút gọn)*
```kotlin
// app/src/main/java/com/billlocket/app/data/local/dao/Daos.kt
@Query("""
    SELECT COALESCE((SELECT MAX(rowid) FROM transactions), 0)
      + COALESCE((SELECT MAX(rowid) FROM transaction_images), 0)
      + COALESCE((SELECT MAX(rowid) FROM categories), 0)
""")
fun observeWidgetPhotoTrigger(): Flow<Long>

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

// app/src/main/java/com/billlocket/app/data/repository/TransactionRepositoryImpl.kt
private fun observeWidgetPhotoSql(selection: WidgetSelection): Flow<WidgetPhoto?> =
    transactionDao.observeWidgetPhotoTrigger()
        .combine(financialNames.languageChanges) { _, _ ->
            val now = clock.nowEpochMillis()
            val row = if (selection.transactionId != null) {
                transactionDao.widgetPhotoById(selection.transactionId.value, now)
            } else {
                transactionDao.widgetPhotoCandidatesAtOrBefore(now, 1).firstOrNull()
            }
            PerfTrace.blocking(PerfTrace.WIDGET_PHOTO_PROCESS) { row?.toWidgetPhoto(financialNames) }
        }
        .countEmissions(FlowMetric.WIDGET_PHOTO, distinct = true)
```

  - **Bản đồ (H7):** Tách thành hai truy vấn trả về bản chiếu gọn `MapPhotoRow` (`observeMapPhotosInRange` khi có khoảng ngày và `observeMapPhotosAll` khi không có khoảng ngày — loại bỏ hoàn toàn mốc giả $\pm 1$ triệu năm), lọc `i.latitude IS NOT NULL` và các điều kiện `type`, `accountId`, `categoryId` ngay trong SQLite. Đồng thời thêm `observeCategoryNames()` ghép `categoryDao.observeAll()` với `financialNames.languageChanges` kèm `distinctUntilChanged()` để không còn gọi `categoryDao.listAll()` mỗi khi bảng `transactions` thay đổi (Đoạn mã 3.6). Toàn bộ H4, H5, H7 đều có nhánh cũ sau cờ `PerfFlags.sqlAggregation` và vượt qua kiểm thử tương đương `FlowEmissionTest`.

*Đoạn mã 3.6: Truy vấn ảnh bản đồ chuyên dụng và cache tên danh mục (H7) trong `Daos.kt` và `TransactionRepositoryImpl.kt` (rút gọn)*
```kotlin
// app/src/main/java/com/billlocket/app/data/local/dao/Daos.kt
@Query("""
    SELECT i.id AS image_id, t.id AS transaction_id, i.content_uri, i.latitude, i.longitude,
      i.accuracy_meters, i.place_name, i.location_source, i.location_confirmed_at,
      t.amount_minor, t.currency_code, t.category_id, t.occurred_at, t.local_date_epoch_day, t.zone_id, t.note
    FROM transaction_images i JOIN transactions t ON t.id = i.transaction_id
    WHERE i.latitude IS NOT NULL AND t.deleted_at IS NULL
      AND (:type IS NULL OR t.type = :type) AND (:accountId IS NULL OR t.account_id = :accountId)
      AND (:categoryId IS NULL OR t.category_id = :categoryId)
    ORDER BY t.occurred_at DESC, t.id DESC, i.position ASC, i.id ASC
""")
fun observeMapPhotosAll(type: String? = null, accountId: String? = null, categoryId: String? = null): Flow<List<MapPhotoRow>>

// app/src/main/java/com/billlocket/app/data/repository/TransactionRepositoryImpl.kt
private fun observeCategoryNames(): Flow<Map<String, String>> =
    categoryDao.observeAll()
        .combine(financialNames.languageChanges) { categories, _ ->
            categories.associate { it.id to financialNames.categoryName(it.id, it.name) }
        }
        .distinctUntilChanged()
```

- **Hiệu quả:** Trên S8 tại D3 (50.000 giao dịch), `widget.candidates(15)` giảm từ **95,16 ms** xuống **0,50 ms** (giảm 99,5%, nhanh ~190 lần), `widget.latestFallback` giảm từ **4.133,20 ms** xuống **0,58 ms** (giảm 99,99%, nhanh > 7.100 lần). Toàn bộ 11/11 kiểm thử tích hợp gồm `FlowEmissionTest` (đối chứng tương đương H4/H5/H7 và kiểm tra phản ứng khi tạo giao dịch mới) đều đạt; hiệu quả đo toàn luồng S6/S7 được tổng hợp ở Chương 4.

#### 3.2.5. Kiểm chứng `EXPLAIN QUERY PLAN` và đánh giá bảng ảnh đại diện tính sẵn (N7)

- **Vấn đề:** Cần bằng chứng kế hoạch thực thi thực tế từ SQLite (`EXPLAIN QUERY PLAN`) cho các truy vấn cốt lõi trước/sau tối ưu thay vì suy đoán lý thuyết, đồng thời đánh giá thực nghiệm xem có cần tạo bảng/cột ảnh đại diện tính sẵn (*denormalized thumbnail*) hay không.
- **Giải pháp và thực nghiệm kiểm chứng:** Xây dựng kiểm thử `QueryPlanTest` (`app/src/androidTest/java/com/billlocket/app/perf/QueryPlanTest.kt`) ghi toàn bộ kế hoạch thực thi EQP tại 10.000 giao dịch (`dumpExplainQueryPlans`) và đo so sánh thời gian truy vấn `transactionDao.pageRows(...)` có so với không có subquery ảnh đại diện tại 10.000 và 50.000 giao dịch (`benchmarkThumbnailSubqueryN7`). Toàn bộ kết quả thu trên Emulator API 34 lưu tại `docs/assets/perf/final-emulator-api34/explain-query-plan.txt` và `flow-emission-and-n7-timing.txt`.

| Truy vấn | Kế hoạch thực thi (`EXPLAIN QUERY PLAN`) | Đánh giá |
| --- | --- | --- |
| `legacy_listActive` (trước O1) | `SEARCH transactions USING INDEX index_transactions_deleted_at_local_date_epoch_day (deleted_at=?)` → `USE TEMP B-TREE FOR ORDER BY` | Chọn nhầm index `deleted_at`, phải đọc toàn bộ bảng và dựng cây tạm để sắp xếp |
| `page_new_all` & `page_new_all_keyset_p2` (sau O1) | `SCAN t USING INDEX index_transactions_occurred_at_id` + `CORRELATED SCALAR SUBQUERY 1`: `SEARCH i USING INDEX index_transaction_images_transaction_id_position (transaction_id=?)` | Đi đúng thứ tự `occurred_at DESC, id DESC`, dừng ngay sau `LIMIT`, **không còn `TEMP B-TREE`** |
| `page_new_day` (lọc 1 ngày) | `SEARCH t USING INDEX index_transactions_deleted_at_local_date_epoch_day (deleted_at=? AND local_date_epoch_day>? AND local_date_epoch_day<?)` → subquery ảnh `SEARCH i ...` → `USE TEMP B-TREE FOR ORDER BY` | Chỉ đọc các dòng của khoảng ngày qua chỉ mục; sắp xếp tạm chỉ trên vài dòng của ngày đó |
| `page_new_search_fts` | `SEARCH t USING INDEX sqlite_autoindex_transactions_1 (id=?)` + `LIST SUBQUERY` trên `transaction_search VIRTUAL TABLE INDEX 4` → `USE TEMP B-TREE FOR ORDER BY` | FTS trả tập id khớp từ khóa, tra khóa chính rồi sắp xếp tạm trên tập khớp (không phải toàn bảng) |
| `widget_old_candidates` (trước) | `SEARCH t USING INDEX index_transactions_deleted_at_local_date_epoch_day (deleted_at=?)` → `SEARCH c` → `SEARCH i` → `USE TEMP B-TREE FOR ORDER BY` | Kết và sắp xếp toàn bộ bảng ảnh trước khi `LIMIT` |
| `widget_new_photo_latest` & `widget_new_photo_by_id` (sau) | Latest: `SEARCH t USING INDEX index_transactions_occurred_at_id (occurred_at<?)` + `RIGHT PART OF ORDER BY` (chỉ phần `position`). ById: `SEARCH t (id=?)` → `SEARCH i (transaction_id=?)` → `SEARCH c (id=?)` | Dừng sớm trên `occurred_at` hoặc tra cứu trực tiếp khóa chính $O(1)$ không sắp xếp |
| `thumbnail_subquery` (đánh giá N7) | `SEARCH i USING INDEX index_transaction_images_transaction_id_position (transaction_id=?)` | Tra cứu trực tiếp B-Tree duy nhất cho tối đa `limit + 1` dòng đã cắt |

*Bảng 3.2. Kế hoạch thực thi truy vấn (`EXPLAIN QUERY PLAN`) tiêu biểu trước và sau tối ưu (nguồn: `docs/assets/perf/final-emulator-api34/explain-query-plan.txt`)*

| Quy mô ($N$) | Kịch bản `pageRows` | Có subquery ảnh (Med / P90, ms) | Không subquery ảnh (Med / P90, ms) | Chênh lệch (`delta_ms`) | Tỷ lệ phụ trội |
| --- | --- | ---: | ---: | ---: | ---: |
| 10.000 | `page(all, 50)` | 7,00 / 9,15 | 7,19 / 7,80 | −0,19 | −2,7% |
| 10.000 | `page(all, 200)` | 17,32 / 20,80 | 14,84 / 19,71 | +2,48 | +14,3% |
| 10.000 | `page(search_fts, 200)` | 19,34 / 21,91 | 17,60 / 23,53 | +1,75 | +9,0% |
| 10.000 | `page(month, 200)` | 12,84 / 14,98 | 14,42 / 17,17 | −1,58 | −12,3% |
| 50.000 | `page(all, 50)` | 9,40 / 10,81 | 7,04 / 7,99 | **+2,36** | +25,1% |
| 50.000 | `page(all, 200)` | 16,01 / 18,03 | 14,34 / 15,24 | **+1,67** | +10,4% |
| 50.000 | `page(search_fts, 200)` | 34,68 / 44,54 | 33,43 / 46,45 | **+1,25** | +3,6% |
| 50.000 | `page(month, 200)` | 18,13 / 22,21 | 14,13 / 22,08 | **+4,00** | +22,1% |

*Bảng 3.3. Kết quả thí nghiệm N7 đánh giá chi phí subquery ảnh đại diện tại 10.000 và 50.000 giao dịch (nguồn: `docs/assets/perf/final-emulator-api34/flow-emission-and-n7-timing.txt`, build `debug`, Emulator API 34)*

- **Hiệu quả và kết luận N7:** Bằng chứng `EXPLAIN QUERY PLAN` xác nhận truy vấn `page()` không lọc (kể cả trang keyset thứ hai) và `widgetPhotoById()` không còn bước `USE TEMP B-TREE FOR ORDER BY`; các biến thể lọc theo ngày và tìm FTS vẫn sắp xếp tạm nhưng chỉ trên tập dòng đã lọc qua chỉ mục (một ngày, hoặc các dòng khớp từ khóa), không phải toàn bảng; còn subquery ảnh đại diện khai thác trực tiếp chỉ mục duy nhất `(transaction_id, position)`. Tại 50.000 giao dịch (29.867 ảnh), chi phí cộng thêm của subquery chỉ từ **1,25 ms đến 4,00 ms** trên bản `debug` (ngay cả khi tải 200 dòng). Do đó, nhóm **kết luận không cần tạo bảng/cột ảnh đại diện tính sẵn (N7)** — tránh nâng schema Room lên version 3, tránh chi phí đồng bộ khi thêm/sửa/xóa/đổi thứ tự ảnh và tránh rủi ro sai lệch dữ liệu.

#### 3.2.6. Đẩy tổng hợp lịch tháng xuống SQL và lọc phát lại bằng `distinctUntilChanged`

- **Vấn đề:** Hàm `observeCalendarLegacy()` trong `TransactionRepositoryImpl.kt` gọi `observeCalendarRange()`, nạp toàn bộ bản ghi `TransactionWithImages` trong tháng vào RAM, ánh xạ sang domain, lọc danh mục và tính tổng thu/chi cùng ảnh đại diện cho từng ngày bằng Kotlin. Do Room phát lại ở mức bảng, mọi thao tác ghi giao dịch vào tháng khác vẫn kích hoạt lại toàn bộ chuỗi tính toán và buộc `HomeViewModel` tải lại ngày đang chọn (`loadSelectedDay()`).
- **Giải pháp trong mã nguồn:**
  - Bổ sung hai truy vấn SQL chuyên biệt trong `TransactionDao` (`Daos.kt`): `observeCalendarDayTotals()` thực hiện `SUM(CASE ...)` và `COUNT(*)` nhóm theo `local_date_epoch_day`, và `observeCalendarThumbnails()` chỉ chiếu hai cột `(local_date_epoch_day, content_uri)` đã sắp xếp sẵn (Đoạn mã 3.7).
  - Trong `TransactionRepositoryImpl.observeCalendarSql()`, ghép hai `Flow` bằng `combine`, giới hạn tối đa 4 ảnh đại diện mỗi ngày và gắn `.countEmissions(FlowMetric.CALENDAR, distinct = true)` (bọc `distinctUntilChanged()`).
  - Kiểm chứng tự động bằng `CalendarFlowTest`: xác nhận kết quả giống hệt nhau qua 4 tháng và nhiều bộ lọc, đồng thời chặn toàn bộ phát lại thừa khi ghi dữ liệu vào tháng khác.

*Đoạn mã 3.7: Đẩy tổng hợp lịch tháng xuống SQL và lọc phát lại bằng `distinctUntilChanged` trong `Daos.kt` và `TransactionRepositoryImpl.kt`*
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
    }.countEmissions(FlowMetric.CALENDAR, distinct = true)
}
```

- **Hiệu quả:** Trên S8 (Emulator API 37), thời gian `repo.observeCalendar(month)` giảm từ **8,13 ms → 4,95 ms** ở D1 (giảm 39,1%), **11,96 ms → 5,00 ms** ở D2 (giảm 58,2%) và **28,35 ms → 7,39 ms** ở D3 (giảm 73,9%); đồng thời loại bỏ hoàn toàn các lần phát lại thừa khi có giao dịch mới ở tháng khác.

#### 3.2.7. Bộ đếm phát lại `Flow` cho kịch bản S7

- **Vấn đề:** Cần định lượng chính xác số lần `Flow` phát lại trước và sau `distinctUntilChanged()` trên cả bốn luồng phản ứng chính của ứng dụng (`calendar`, `widgetPhoto`, `mapPhotos`, `insightsPeriod`) khi có giao dịch ghi không liên quan (kịch bản S7).
- **Giải pháp trong mã nguồn:**
  - Xây dựng `PerfCounters` (`app/src/main/java/com/billlocket/app/perf/PerfCounters.kt`) dùng cặp `AtomicLong` (`beforeDistinct`, `afterDistinct`) chi phí vài nano-giây và hàm mở rộng `Flow<T>.countEmissions(metric, distinct)` (Đoạn mã 3.8).
  - Gắn `countEmissions` vào `observeCalendar`, `observeWidgetPhoto`, `observeMapPhotos` (`TransactionRepositoryImpl.kt`) và `observePeriod` (`FinancialRepositories.kt`, bật `distinctUntilChanged()` khi `PerfFlags.sqlAggregation = true`).
  - Viết kiểm thử đơn vị `PerfCountersTest` và kiểm thử tích hợp `FlowEmissionTest` ghi 1 giao dịch không liên quan (lùi 200 ngày, không có ảnh) rồi so sánh số lần phát thừa ở chế độ cũ (`sqlAggregation = false`) và mới (`sqlAggregation = true`).

*Đoạn mã 3.8: Bộ đếm phát lại `Flow` (`PerfCounters.kt`) cho kịch bản S7 (rút gọn)*
```kotlin
// app/src/main/java/com/billlocket/app/perf/PerfCounters.kt
enum class FlowMetric(val label: String) { CALENDAR("calendar"), WIDGET_PHOTO("widgetPhoto"), MAP_PHOTOS("mapPhotos"), INSIGHTS_PERIOD("insightsPeriod") }

internal fun <T> Flow<T>.countEmissions(metric: FlowMetric, distinct: Boolean): Flow<T> {
    val upstream = onEach { PerfCounters.recordBefore(metric) }
    val filtered = if (distinct) upstream.distinctUntilChanged() else upstream
    return filtered.onEach { PerfCounters.recordAfter(metric) }
}
```

| Luồng (`FlowMetric`) | Số lần ghi ngoài phạm vi | Chế độ cũ: trước / sau `distinct` (phát thừa) | Chế độ mới: trước / sau `distinct` (phát thừa / đã chặn) |
| --- | ---: | --- | --- |
| `calendar` (`FlowEmissionTest`) | 1 | 2 / 2 (**1** lần thừa) | 3 / 1 (**0** lần thừa, chặn 2) |
| `widgetPhoto` (`FlowEmissionTest`) | 1 | 2 / 2 (**1** lần thừa) | 2 / 1 (**0** lần thừa, chặn 1) |
| `mapPhotos` (`FlowEmissionTest`) | 1 | 2 / 2 (**1** lần thừa) | 2 / 1 (**0** lần thừa, chặn 1) |
| `insightsPeriod` (`FlowEmissionTest`) | 1 | 2 / 2 (**1** lần thừa) | 2 / 1 (**0** lần thừa, chặn 1) |
| `calendar` (`CalendarFlowTest`) | 5 | 6 / 6 (**5** lần thừa) | **0** lần thừa |

*Bảng 3.4. Số lần phát lại `Flow` trước và sau `distinctUntilChanged` sau khi ghi dữ liệu không liên quan (nguồn: `docs/assets/perf/final-emulator-api34/flow-emission-and-n7-timing.txt`)*

- **Hiệu quả:** `distinctUntilChanged()` chặn **100%** các lần phát lại thừa trên cả bốn luồng chính (giảm từ 1 xuống 0 sau 1 lần ghi ngoài phạm vi ở cả 4 Flow, và từ 5 xuống 0 sau 5 lần ghi ngoài tháng ở lịch tháng).

#### 3.2.8. Ổn định Compose (N4): Khảo sát Strong Skipping và tối ưu `HomeExperience`

- **Vấn đề:** Ở giai đoạn lập kế hoạch (N4), nhóm giả định Compose BOM `2023.08.00` không có Strong Skipping nên các tham số kiểu `List<T>`, `Map<K, V>`, `YearMonth`, `LocalDate` sẽ làm các composable ở Home, Insights và Search trở thành *non-skippable*, đòi hỏi gắn `@Immutable`/`@Stable` rộng rãi.
- **Giải pháp và phát hiện thực nghiệm trong mã nguồn:**
  - Cấu hình xuất *Compose Compiler Reports* trong `app/build.gradle.kts` thông qua `-PcomposeReports=true` (và cờ thí nghiệm `-PcomposeStrongSkipping=false` để đối chứng).
  - Kết quả từ `app_debug-module.json` cho thấy trình biên dịch Compose đi kèm **Kotlin `2.0.21`** đã bật **`StrongSkipping: true` mặc định**, nên ngay trước khi sửa mã, **143/143 (100%) composable có tên đều đã skippable** (Bảng 3.5). Chỉ khi cố tình tắt Strong Skipping mới xuất hiện 15 hàm không skippable trên Home và Insights. Do đó, việc gắn `@Immutable` hàng loạt để biến hàm thành skippable gần như không còn tác dụng (chỉ đổi phép so sánh từ `===` sang `equals()`, trong khi `StateFlow` và O4 đã lọc trùng sẵn).

| Trạng thái đo | Strong Skipping | Tổng skippable / restartable (gồm lambda) | Composable có tên: skippable / restartable | Home + Insights + Search không skippable |
| --- | --- | ---: | ---: | ---: |
| Trước sửa (`59515ec`) | BẬT (mặc định Kotlin 2.0.21) | 835 / 1.412 | **143 / 143** | **0** |
| Sau sửa | BẬT (mặc định Kotlin 2.0.21) | 842 / 1.421 | **146 / 146** | **0** |
| Trước sửa (thí nghiệm) | TẮT (`-PcomposeStrongSkipping=false`) | 791 / 1.412 | 99 / 143 | 15 |
| Sau sửa (thí nghiệm) | TẮT (`-PcomposeStrongSkipping=false`) | 795 / 1.421 | 99 / 146 | 18 |

*Bảng 3.5. Kết quả phân tích Compose Compiler Reports cho module `app` (variant `debug`, nguồn: `docs/report/logs/paging.md`)*

  - Dưới Strong Skipping, điểm còn gây recompose thừa là **tham số bị tạo thực thể mới trong mỗi lần recompose** hoặc **truyền cả đối tượng `HomeState` lớn** (khiến phép so sánh `===` luôn trả về `false`). Nhóm tập trung tối ưu trực tiếp tại `app/src/main/java/com/billlocket/app/feature/home/HomeExperience.kt` (Đoạn mã 3.9):
    1. Đổi `CalendarCell(date, selectedEpochDay, ...)` thành `CalendarCell(date, selected: Boolean, ...)` để thao tác chọn ngày chỉ làm thay đổi tham số của **2 ô** (ngày cũ và ngày mới) thay vì toàn bộ **42 ô** lịch.
    2. Bọc `remember(state.month)` cho `calendarCells(state.month).chunked(7)` (vì `LocalDate` là kiểu không ổn định nên được so theo `===`), `remember(state.days)` cho `summaries`, `remember(summaries)` cho `allMonthPhotos`, và `remember(viewModel)` cho `onAction`.
    3. Truyền trường hẹp xuống `MonthTotalsCard(state.days, state.amountVisibility, onAction)` và `HomeFilters(state.typeFilter, state.accountFilter, state.accounts, onAction)` thay vì cả `HomeState`, để thao tác chọn ngày không làm hai thẻ này tái cấu trúc.

*Đoạn mã 3.9: Tránh tạo thực thể mới và truyền trạng thái hẹp trong `HomeExperience.kt` (rút gọn)*
```kotlin
// app/src/main/java/com/billlocket/app/feature/home/HomeExperience.kt
val summaries = remember(state.days) { state.days.associateBy(CalendarDaySummary::epochDay) }
val onAction: (HomeAction) -> Unit = remember(viewModel) { viewModel::onAction }
...
item { MonthTotalsCard(state.days, state.amountVisibility, onAction) }
item { HomeFilters(state.typeFilter, state.accountFilter, state.accounts, onAction) }
item { CalendarCard(state, summaries, onAction) }
item {
    val allMonthPhotos = remember(summaries) { summaries.values.flatMap { it.thumbnailUris } }
    HomeMonthlyRecapBanner(month = state.month, photoCount = allMonthPhotos.size, thumbnails = allMonthPhotos.take(2), ...)
}

// Trong CalendarCard:
val weeks = remember(state.month) { calendarCells(state.month).chunked(7) }
weeks.forEach { week ->
    week.forEach { date ->
        CalendarCell(date, date?.toEpochDay() == state.selectedEpochDay, date?.toEpochDay()?.let(summaries::get), onAction, Modifier.weight(1f))
    }
}
```

- **Hiệu quả:** Kết luận định tính rõ ràng: nhờ Strong Skipping bật mặc định ở Kotlin `2.0.21`, kỹ thuật N4 theo nghĩa gắn `@Immutable` có tác dụng rất nhỏ; tối ưu tập trung vào `HomeExperience.kt` giúp khi chọn ngày chỉ 2/42 ô lịch đổi tham số và `MonthTotalsCard`/`HomeFilters` được bỏ qua. Tác động trên khung hình tổng thể dẫn sang Chương 4.

---

### 3.3. Mở app và bấm Lưu không phải chờ

Hai khoảnh khắc người dùng gặp nhiều nhất là mở app buổi sáng và ghi một khoản chi (ví dụ ly cà phê). Mục này gồm:

- mục 3.3.1 (nhóm 4 ban đầu): khởi tạo trì hoãn `AndroidPortableBackup`, đóng góp chính về khởi động;
- mục 3.3.2 (mới): đo độ trễ lưu một giao dịch rồi Home/widget tính lại, theo quy mô dữ liệu, đối chiếu Cashew #1090;
- mục 3.3.3–3.3.4 (nhóm 4 ban đầu): R8 và Baseline Profile. Đây là **phần phụ có đo**, không phải đóng góp chính, vì công cụ build đã làm phần lớn việc; phần nhóm làm là bật, viết luật giữ, kiểm thử và đo.

#### 3.3.1. Khởi tạo trì hoãn `AndroidPortableBackup` bằng `dagger.Lazy`

- **Vấn đề:** Trước tối ưu, `MainApplication` khai báo `@Inject lateinit var portableBackup: AndroidPortableBackup`, còn lớp singleton `AndroidPortableBackup` gọi trực tiếp `recoverInterruptedImports()` trong khối `init`. Khi `super.onCreate()` chạy Hilt injection, hệ thống buộc phải dựng `AndroidPortableBackup` cùng toàn bộ đồ thị phụ thuộc (`BillLocketDatabase`, `SharedPreferences`, `AndroidMediaStore`, `WidgetUpdatePort`) và quét thư mục khôi phục `noBackupFilesDir/recovery` **đồng bộ trên Main Thread** ở mọi lần khởi động lạnh.
- **Giải pháp trong mã nguồn:**
  - Chuyển sang `@Inject lateinit var portableBackup: dagger.Lazy<AndroidPortableBackup>` trong `MainApplication.kt` và bổ sung hàm tĩnh gọn nhẹ `AndroidPortableBackup.hasInterruptedImport(context)` (chỉ thực hiện một phép `listFiles()` kiểm tra xem có thư mục `import-*` tồn tại hay không) trong `AndroidPortableBackup.kt` (Đoạn mã 3.10).
  - Trong `MainApplication.onCreate()` (bọc bằng `Trace.beginSection(PerfTrace.APP_ON_CREATE)` / `endSection()`), khi `PerfFlags.deferredStartup` bật (mặc định), chỉ gọi `portableBackup.get()` nếu thật sự có bản import bị gián đoạn; khi cờ tắt (chế độ đối chứng), luôn gọi `get()` như cũ.
  - **Lý do không đẩy việc phục hồi sang luồng nền:** Thao tác khôi phục di chuyển thư mục `files/media/images`. Nếu chạy song song trên luồng nền, màn Home/widget có thể đọc nhầm thư mục ảnh đang phục hồi dang dở hoặc `MediaReconciliationWorker` có thể xóa nhầm ảnh. Cách làm trên giữ nguyên tính an toàn tuyệt đối khi có lỗi import, đồng thời loại bỏ hoàn toàn chi phí dựng đồ thị backup ở > 99% lần khởi động thông thường.

*Đoạn mã 3.10: Khởi tạo trì hoãn `AndroidPortableBackup` bằng `dagger.Lazy` trong `MainApplication.kt` và `AndroidPortableBackup.kt` (rút gọn)*
```kotlin
// app/src/main/java/com/billlocket/app/MainApplication.kt
@HiltAndroidApp
class MainApplication : Application() {
    @Inject lateinit var portableBackup: Lazy<AndroidPortableBackup>

    override fun onCreate() {
        Trace.beginSection(PerfTrace.APP_ON_CREATE)
        try { onCreateTraced() } finally { Trace.endSection() }
    }

    private fun onCreateTraced() {
        super.onCreate()
        PerfFlags.load(this)
        if (!PerfFlags.deferredStartup || AndroidPortableBackup.hasInterruptedImport(this)) portableBackup.get()
        ...
    }
}

// app/src/main/java/com/billlocket/app/backup/AndroidPortableBackup.kt
companion object {
    fun hasInterruptedImport(context: Context): Boolean =
        recoveryRoot(context).listFiles()?.any { it.isDirectory && it.name.startsWith("import-") } == true
    private fun recoveryRoot(context: Context) = File(context.noBackupFilesDir, "recovery")
}
```

- **Hiệu quả:** Loại bỏ hoàn toàn việc dựng đồ thị backup trong $T_{\text{app\_init}}$ của các lần khởi động bình thường và tách đo được trên cùng một APK nhờ công tắc `PerfFlags.deferredStartup` (`--ez deferredStartup` / `-Pandroid.testInstrumentationRunnerArguments.perfDeferredStartup`). Số liệu TTID, TTFD và `perf.app.onCreate` được đối sánh ở Chương 4.

#### 3.3.2. Đo độ trễ lưu giao dịch theo quy mô dữ liệu

- **Vấn đề:** Luồng lưu đi qua `TransactionEditorViewModel.save()` → `createTransaction` (ghi `transactions`, `transaction_images`, `transaction_search`) → `evaluateBudgetThresholds(monthStart)` → điều hướng sang màn chi tiết. Ngay sau lần ghi, `InvalidationTracker` của Room báo các bảng đã đổi, và mọi `Flow` đang theo dõi chạy lại: lịch tháng ở Home, danh sách ngày, widget, Thống kê, ngân sách (mục 2.5.1). Ở bản cũ, các truy vấn này nạp cả bảng (H1, H4–H6), nên chi phí "tính lại sau một lần ghi" tăng theo $N$. Đây đúng mẫu lỗi Cashew #1090: trễ khoảng 1 s ở vài nghìn giao dịch [16]. Mục 3.2 đã giảm phần tính lại, nhưng trước đây nhóm chưa đo trực tiếp độ trễ này.
- **Giải pháp trong mã nguồn:** không đổi logic lưu, chỉ thêm hai lớp đo.
  - Trong `RepositoryQueryTimingTest` (S8), ở mỗi mức $N$ đo hai thao tác. Mỗi thao tác chạy ở bản cũ (`optimizedQueries = false`, `sqlAggregation = false`) và bản mới (cả hai cờ bật), 2 lượt làm nóng + 7 lượt đo:
    - `save.create[old|new]`: chỉ ghi một giao dịch chi 35.000 đ "cà phê sáng" vào hôm nay qua `repository.create()`.
    - `save.createAndRefresh[old|new]`: ghi như trên, rồi đọc lại đúng ba thứ Home và widget phải tính lại: lịch tháng (`observeCalendar(month).first()`), danh sách hôm nay (`page(day, 200)`) và ảnh widget (`observeWidgetPhoto().first()`).
  - Trong `TransactionEditorViewModel.save()`, bọc phần ghi và `evaluateBudgetThresholds` bằng trace `perf.save` (`PerfTrace.SAVE`), để đo trên giao diện thật bằng Perfetto ở cả hai app "BillLocket Trước" và "BillLocket" (Đoạn mã 3.11).

| Phép đo | Gồm những gì | Công cụ, build | Ý nghĩa với người dùng |
| --- | --- | --- | --- |
| `save.create[old\|new]` | Ghi `transactions` + `transaction_search` | `RepositoryQueryTimingTest`, `debug` (`androidTest`) | Chi phí thuần của lần ghi |
| `save.createAndRefresh[old\|new]` | Ghi, rồi tính lại lịch tháng, danh sách hôm nay, ảnh widget | `RepositoryQueryTimingTest`, `debug` (`androidTest`) | Gần với "bấm Lưu → Home và widget cập nhật". So được với Cashew |
| `perf.save` | Ghi qua use case + kiểm tra ngưỡng ngân sách, trên giao diện thật | Trace Perfetto, `benchmark` / `before` | Thời gian nút Lưu bị chiếm. Không gồm phần các màn tính lại, vì phần đó chạy bất đồng bộ sau khi trace kết thúc |

*Bảng 3.6. Ba phép đo độ trễ lưu giao dịch*

*Đoạn mã 3.11: Trace `perf.save` trong `TransactionEditorViewModel.kt` và phép đo lưu theo $N$ trong `RepositoryQueryTimingTest.kt` (rút gọn)*
```kotlin
// app/src/main/java/com/billlocket/app/feature/transaction/editor/TransactionEditorViewModel.kt
val result = PerfTrace.suspending(PerfTrace.SAVE) {
    if (sourceId == null) {
        createTransaction(command, current.images.mapNotNull(DraftImage::asPrepared))
    } else {
        // ... updateTransaction(...) ...
    }.also { saved -> if (saved is Outcome.Success) evaluateBudgetThresholds(monthStart) }
}

// app/src/androidTest/java/com/billlocket/app/perf/RepositoryQueryTimingTest.kt
for ((tag, on) in listOf("old" to false, "new" to true)) {
    PerfFlags.setOptimizedQueries(context, on)
    PerfFlags.setSqlAggregation(context, on)
    record("save.create[$tag]", time { if (repository.create(command()) is Outcome.Success) 1 else 0 })
    record("save.createAndRefresh[$tag]", time {
        check(repository.create(command()) is Outcome.Success)
        repository.observeCalendar(month).first().size +
            (repository.page(TransactionFilter(range = DateRange(todayEpochDay, todayEpochDay)), PageRequest(PageRequest.MAX_LIMIT)) as Outcome.Success).value.items.size +
            (if (repository.observeWidgetPhoto(WidgetSelection()).first() != null) 1 else 0)
    })
}
```

- **Hiệu quả:** Chưa có số trên máy thật; kết quả điền ở Bảng 4.10. Theo mã, đường ghi giống nhau ở hai bản, nên `save.create` cũ và mới **dự kiến** gần bằng nhau; khác biệt nằm ở `save.createAndRefresh`. Ở bản cũ, `page(day, 200)` vẫn nạp cả bảng (S8 emulator: `repo.page(day, 200)[old]` = 5.122,39 ms ở D3 cũ), nên phần "lưu rồi tính lại" dự kiến tăng theo $N$. Đây là dự kiến từ mã, cần số máy thật để xác nhận: `[MÁY THẬT: save.createAndRefresh old/new ở 1k, 10k, 20k, 50k]`.

#### 3.3.3. Thu gọn và tối ưu mã bằng R8 (phần phụ)

- **Vai trò trong đề tài:** R8 là phần phụ có đo. Công cụ build làm phần lớn việc; phần nhóm làm là quyết định bật, viết luật giữ cho các lớp dùng reflection, kiểm thử lại trên bản đã thu gọn và đo tác động lên khởi động.
- **Vấn đề:** Trong `app/build.gradle.kts`, cấu hình `release` (và `benchmark` kế thừa) đặt `isMinifyEnabled = false` — đây cũng là mặc định của dự án Android mới, nên R8 **không tự chạy** nếu nhóm không bật và cấu hình. Ứng dụng vì vậy mang theo toàn bộ mã của các thư viện trong 4 tệp DEX (~54,9 MB bytecode, hơn 214.000 tham chiếu method). Với đề tài, điều quan trọng không phải dung lượng tải về mà là **chi phí lúc khởi động lạnh**: ART phải mở nhiều tệp DEX hơn, nạp và xác minh (*verify*) nhiều lớp hơn, và mã chưa được tối ưu (chưa inline, chưa bỏ lớp trung gian) chạy chậm hơn trong giai đoạn thông dịch/JIT đầu tiên.
- **Cơ chế R8 cắt được mã thư viện không có mã nguồn:** R8 làm việc trên **bytecode** (`.class` trong JAR/AAR của thư viện và của ứng dụng), không cần mã nguồn. Nó bắt đầu từ các **điểm vào** — các thành phần khai báo trong `AndroidManifest.xml` (Activity, Service, BroadcastReceiver, ContentProvider) và các lớp được chỉ định bằng luật `-keep` — rồi lần theo mọi lời gọi, truy cập trường và kế thừa để đánh dấu những gì **tới được** (*reachability analysis*); phần không tới được bị loại (*tree shaking*). Sau đó R8 tối ưu phần còn lại (inline hàm ngắn, gộp lớp, bỏ nhánh chết) và đổi tên (*obfuscation*). Điểm yếu của phân tích tĩnh này là **reflection**: lớp chỉ được tạo qua tên chuỗi (lớp sinh mã của Room, `ListenableWorker` của WorkManager, receiver của Glance) trông như "không ai dùng" nên phải giữ bằng luật `-keep`; thiếu luật thì app biên dịch được nhưng **lỗi lúc chạy**. Vì vậy bật R8 là một thay đổi có rủi ro, phải kiểm thử lại trên bản đã thu gọn (Macrobenchmark chạy trên bản `benchmark` có R8).
- **Giải pháp trong mã nguồn:**
  - Bật `isMinifyEnabled = minify` và `isShrinkResources = minify` trong `app/build.gradle.kts`, với `val minify = !project.hasProperty("perfNoMinify")` để cho phép tắt R8 có kiểm soát bằng `-PperfNoMinify=true` khi đo Bảng B.
  - Rà soát toàn bộ mã nguồn để tìm mọi điểm dùng reflection hoặc tên lớp lưu bền vững (xác nhận AI service và backup đều dùng `org.json` khóa cố định, không dùng Gson/Moshi/reflection; Hilt/Compose/Coroutines/ML Kit/Maps/Coil đã có consumer rules), sau đó khai báo tối giản các luật giữ bắt buộc trong `app/proguard-rules.pro` (Đoạn mã 3.12) và kiểm tra chéo tệp `app/build/outputs/mapping/release/mapping.txt` (`BillLocketDatabase_Impl`, `MediaReconciliationWorker`, các lớp `GlanceAppWidget` được giữ nguyên tên; `AndroidPortableBackup`, `TransactionDao_Impl`, `AiServiceHttpClient` được obfuscate an toàn; enum giữ `values()`/`valueOf()`).

*Đoạn mã 3.12: Cấu hình R8 với `-PperfNoMinify` (`app/build.gradle.kts`) và luật giữ chính (`app/proguard-rules.pro`)*
```kotlin
// app/build.gradle.kts
buildTypes {
    release {
        val minify = !project.hasProperty("perfNoMinify")
        isMinifyEnabled = minify
        isShrinkResources = minify
        proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
}
```
```proguard
# app/proguard-rules.pro
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keepnames class * extends androidx.work.ListenableWorker
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keepnames class * extends androidx.glance.appwidget.GlanceAppWidget
-keepnames class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver
-keep class * implements androidx.glance.appwidget.action.ActionCallback { <init>(); }
-keepclassmembers enum com.billlocket.app.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
```

- **Hiệu quả:** Chỉ số chính của R8 trong đề tài là **thời gian khởi động** (TTID/TTFD), đo bằng hai bước liên tiếp R1 → R2 của Bảng B (mục 4.2.3): hai bước chỉ khác nhau đúng việc bật R8. Kích thước là **số phụ** (S9, Bảng 3.7): APK `release` giảm **21,7%** (62.909.655 B → 49.254.086 B), bytecode DEX giảm **88,9%** (54,9 MB trên 4 tệp → 6,1 MB trên **1 tệp**), tham chiếu method giảm **82,8%** (214.614 → 36.890), số lớp giảm từ 39.124 xuống 8.098. Số lớp và tệp DEX ít hơn chính là phần việc ART không phải làm khi khởi động. Khoảng 47 MiB còn lại chủ yếu là thư viện native (`.so` của ML Kit và CameraX) nằm ngoài phạm vi R8.

| Tệp APK | Trạng thái | Kích thước tệp | Số tệp DEX | Tổng byte DEX | Method refs (cộng DEX) | Class defs | `res/` + `arsc` (nén) |
| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: |
| `app-release-unsigned.apk` | Trước R8 (`59515ec`) | 62.909.655 B (60,0 MiB) | 4 | 54.941.496 B (~54,9 MB) | 214.614 | 39.124 | 2.447.945 B |
| `app-release-unsigned.apk` | Sau R8 + shrinkResources | **49.254.086 B (47,0 MiB)** | **1** | **6.123.484 B (~6,1 MB)** | **36.890** | **8.098** | **1.385.988 B** |
| `app-benchmark.apk` | Trước R8 | 62.938.527 B (60,0 MiB) | 4 | 54.993.028 B (~55,0 MB) | 214.859 | 39.164 | 2.447.945 B |
| `app-benchmark.apk` | Sau R8 + shrinkResources | **49.266.574 B (47,0 MiB)** | **1** | **6.146.880 B (~6,1 MB)** | **36.987** | **8.117** | **1.385.988 B** |

*Bảng 3.7. Kích thước APK và số lượng tham chiếu DEX trước và sau R8 + Resource Shrinking (S9, nguồn: `docs/report/logs/startup.md`)*

#### 3.3.4. Tạo và tích hợp Baseline Profile (phần phụ)

- **Vai trò trong đề tài:** phần phụ có đo, giống R8. Plugin AndroidX sinh profile; phần nhóm làm là viết hành trình nóng, tích hợp vào build và đo bằng `CompilationMode.Partial(BaselineProfileMode.Require)`.
- **Vấn đề:** Khi cài mới APK chưa có Baseline Profile của ứng dụng, ART phải thông dịch và biên dịch JIT mã Compose, Room và luồng Home/Search ngay trong các lần chạy đầu, làm tăng TTID/TTFD và khung hình giật ban đầu.
- **Giải pháp trong mã nguồn:**
  - Tích hợp `androidx.profileinstaller:1.4.1` và plugin **`androidx.baselineprofile:1.4.1`** trong `app/build.gradle.kts` cùng module producer mới `:baselineprofile` (`com.android.test`, `targetProjectPath = ":app"`). Nhóm chủ động chọn plugin **1.4.1** thay vì **1.5.0** vì plugin `1.5.0` xung đột với KSP trên Windows (`Illegal char <?> ... provider(?)` tại `KotlinFactoriesKt.isParentOf`), trong khi vẫn giữ thư viện `benchmark-macro-junit4:1.5.0` cho collector chạy trên thiết bị.
  - Cấu hình `baselineProfile { mergeIntoMain = true; automaticGenerationDuringBuild = false }` trong `app/build.gradle.kts` và bổ sung `src/perf/java` cùng `src/benchmark/AndroidManifest.xml` vào biến thể `nonMinifiedRelease` (chỉ dùng nội bộ lúc sinh profile) để generator gọi được `PerfSeedActivity`.
  - Xây dựng `BaselineProfileGenerator` (`baselineprofile/src/main/java/com/billlocket/baselineprofile/BaselineProfileGenerator.kt`) với `includeInStartupProfile = true` (sinh đồng thời `baseline-prof.txt` và `startup-prof.txt` tối ưu bố cục DEX) đi qua toàn bộ hành trình nóng: seed 1.000 giao dịch → khởi động lạnh mở thẳng `MainActivity` tới `home_list` → cuộn Home → mở Tìm kiếm gõ `"cafe"` và cuộn kết quả → mở tab `statistics` (Đoạn mã 3.13). Sinh tệp profile bằng lệnh `./gradlew :app:generateBaselineProfile` trên thiết bị/emulator API 33+ (không cần root) hoặc API 28–32 (root), sau đó đóng gói tự động vào cả `release` và `benchmark`.

*Đoạn mã 3.13: Hành trình sinh Baseline Profile trong `BaselineProfileGenerator.kt` (rút gọn)*
```kotlin
// baselineprofile/src/main/java/com/billlocket/baselineprofile/BaselineProfileGenerator.kt
@Test
fun generate() {
    ensureDataset()
    rule.collect(packageName = PACKAGE, includeInStartupProfile = true) {
        pressHome()
        startActivityAndWait(Intent(Intent.ACTION_MAIN).setClassName(PACKAGE, "$PACKAGE.MainActivity"))
        waitFor("home_list")
        scrollHome()
        search()
        openTab("statistics")
    }
}
```

- **Hiệu quả:** Đóng gói đường dẫn biên dịch AOT và Startup Profile vào APK, cho phép Macrobenchmark kiểm chứng nghiêm ngặt bằng `CompilationMode.Partial(BaselineProfileMode.Require)` (báo lỗi nếu thiếu profile) đối chứng trực tiếp với `CompilationMode.None()` ở Chương 4.

---

### 3.4. Chụp hóa đơn liền tay: phát hiện và đề xuất

> Mục này là **phát hiện và đề xuất**, chưa phải kỹ thuật đã triển khai. Căn cứ gồm đọc mã nguồn và phép đo `PerfMemory.measureNative("capture.normalize")` đã gắn vào luồng chụp. Các con số bộ nhớ dưới đây **tính từ công thức (2.10)**, chưa phải số đo.

- **Vấn đề:** Chụp hóa đơn là thao tác cốt lõi của một app kiểu Locket. Luồng hiện tại là `CaptureExperience` → `LifecycleCameraController.takePicture()` lưu JPEG ở **độ phân giải gốc của cảm biến** (không đặt giới hạn độ phân giải) → `CaptureViewModel.normalizeAndAddNow()` → `AndroidMediaStore.normalize()` trên `Dispatchers.IO`. Với camera 16 MP của máy đo (4608 × 3456), `normalize()` làm các bước trong Bảng 3.8.

| Bước | Mã | Việc làm | Bộ nhớ Bitmap (tính, ARGB_8888) |
| --- | --- | --- | --- |
| 1 | `decodeBounded()` | Chỉ thu nhỏ khi cạnh dài > 5.120 px (`PRIMARY_LONG_EDGE * 2`). Cạnh dài 4.608 px nên `inSampleSize = 1`: **giải mã nguyên ảnh** | 4608 × 3456 × 4 = 63.700.992 B ≈ 63,7 MB (60,75 MiB) |
| 2 | `orient()` | Xoay theo EXIF bằng `Bitmap.createBitmap(..., matrix)`. Nếu ảnh mang EXIF 90° thì tạo **bản sao thứ hai** trong khi bản đầu vẫn còn sống | thêm ≈ 60,75 MiB; đỉnh ≈ **121,5 MiB** |
| 3 | `scaleLongEdge(2560)` | Thu nhỏ về 2560 × 1920 (bản gốc đã `recycle()` trước bước này) | thêm 18,75 MiB; lúc này ≈ 79,5 MiB |
| 4 | `compress()` | Nén JPEG 88; nếu > 4 MB thì nén lại | — |
| 5 | `sha256()` | Tính SHA-256 toàn tệp; bước `promote()` tính thêm một lần | — |

*Bảng 3.8. Các bước chuẩn hóa ảnh khi chụp và bộ nhớ Bitmap tính từ mã (ảnh 16 MP)*

  Nếu CameraX đã xoay sẵn điểm ảnh (EXIF 0°) thì bước 2 không tạo bản sao, đỉnh còn ≈ 79,5 MiB. Máy đo thuộc trường hợp nào phải xác định bằng phép đo.

  Về trải nghiệm, trong suốt thời gian này `state.isProcessing = true`: nút chụp hiện `CircularProgressIndicator` và bị khóa (`clickable(enabled = canCapture && !state.isProcessing)`), nút "Tiếp tục" cũng bị khóa. Người dùng **phải chờ mới chụp được tấm tiếp theo**.

*Đoạn mã 3.14: Giải mã và xoay ảnh trong `AndroidMediaStore.kt` (rút gọn)*
```kotlin
// app/src/main/java/com/billlocket/app/media/AndroidMediaStore.kt
private fun decodeBounded(file: File, width: Int, height: Int): Bitmap {
    var sample = 1
    while (maxOf(width, height) / sample > MediaCompressionPolicy.PRIMARY_LONG_EDGE * 2) sample *= 2
    return requireNotNull(BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample }))
}

private fun orient(bitmap: Bitmap, degrees: Int, mirrored: Boolean): Bitmap {
    if (degrees == 0 && !mirrored) return bitmap
    val matrix = Matrix().apply {
        if (mirrored) postScale(-1f, 1f)
        if (degrees != 0) postRotate(degrees.toFloat())
    }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
}

// app/src/main/java/com/billlocket/app/feature/capture/CaptureViewModel.kt
when (val result = PerfMemory.measureNative("capture.normalize") { mediaStore.normalize(staged) }) { ... }
```

- **Cách đo đã gắn vào mã:** `PerfMemory.measureNative()` (`app/src/main/java/com/billlocket/app/perf/PerfMemory.kt`) lấy mẫu `Debug.getNativeHeapAllocatedSize()` mỗi 5 ms trong lúc `normalize()` chạy, ghi thời gian và đỉnh native heap tăng thêm ra logcat (tag `PerfCapture`) và vào `PerfStats`. Từ Android 8, điểm ảnh của Bitmap nằm ở native heap (mục 2.4), nên đây là chỉ số đúng chỗ. Do lấy mẫu 5 ms, đỉnh rất ngắn có thể bị bỏ sót. Số đo: `[MÁY THẬT: thời gian và đỉnh native heap khi chuẩn hóa ảnh 16 MP]` (Bảng 4.11).
- **Đề xuất (chưa triển khai):** tương tự "Image Pipeline" của Nhóm 2, nhưng xử lý ngay tại máy vì không có CDN.

| Mã | Đề xuất | Tác động dự kiến | Lưu ý |
| --- | --- | --- | --- |
| B1 | Giới hạn độ phân giải chụp bằng `ResolutionSelector` cho `ImageCapture`, khoảng 2560 px cạnh dài | Camera ghi tệp nhỏ hơn, bớt việc giải mã và nén | Cần kiểm tra chất lượng chữ trên hóa đơn |
| B2 | Giải mã kèm thu nhỏ theo kích thước cần dùng: `ImageDecoder.setTargetSize` (API 28+), thay ngưỡng 5.120 px | Bitmap giải mã chỉ còn 2560 × 1920 ≈ 18,75 MiB | `inSampleSize` chỉ chia theo lũy thừa 2 nên với 4.608 px vẫn ra 1; `minSdk = 26` nên Android 8.x cần đường dự phòng (`inSampleSize` + `inDensity`/`inTargetDensity`, hoặc giữ cách cũ) |
| B3 | Xoay theo EXIF **sau** khi đã thu nhỏ | Bản sao khi xoay chỉ còn 18,75 MiB thay vì 60,75 MiB | — |
| B4 | Pipeline không chặn: hiện ảnh xem trước ngay từ tệp tạm, chuẩn hóa ở nền, cho chụp tấm tiếp theo luôn; chỉ chặn nút "Lưu" khi ảnh chưa xử lý xong | Người dùng chụp liền tay được | Phải giữ đúng thứ tự ảnh và xử lý lỗi từng ảnh |

*Bảng 3.9. Đề xuất B1–B4 cho luồng chụp hóa đơn*

- **Hiệu quả dự kiến:** theo công thức (2.10), B2 + B3 đưa đỉnh Bitmap từ ≈ 121,5 MiB xuống ≈ 37,5 MiB khi ảnh cần xoay (giảm ≈ 69%), hoặc từ ≈ 79,5 MiB xuống ≈ 18,75 MiB khi không cần xoay (giảm ≈ 76%). Đây là **ước tính**, chưa đo; cần triển khai và đo lại mới kết luận được.

---

### 3.5. Điều chỉnh so với kế hoạch ban đầu

Trong quá trình rà soát mã nguồn và triển khai thực tế đối chiếu với kế hoạch gốc (`docs/21-PERFORMANCE-MEASUREMENT-PLAN.md`, chi tiết tại `docs/report/00-PLAN-REVIEW.md` và `docs/report/LOG.md`), nhóm ghi nhận các điều chỉnh và phát hiện kỹ thuật có căn cứ trong Bảng 3.10.

| Mã | Điều chỉnh / Phát hiện kỹ thuật | Lý do và bằng chứng thực tế | Nguồn phát hiện |
| --- | --- | --- | --- |
| N1 | FTS4 kèm chuẩn hóa bỏ dấu tiếng Việt trong `SearchText` (thay đề xuất `TOKENIZER_UNICODE61`) | Tokenizer `simple` không xử lý chữ có dấu; tự chuẩn hóa NFD + đổi `đ → d` hoạt động đồng nhất, không phụ thuộc phiên bản SQLite của từng máy Android. | Commit `bad9de1` |
| N2 | `TransactionPagingSource` Keyset tự viết thay `PagingSource` Room; **chỉ áp dụng cho Search** (không áp cho Home); chọn **Paging `3.3.6`** thay vì `3.4+` | Room `PagingSource` dùng `OFFSET` ($O(\log N + p \cdot k)$); màn Home chỉ tải giao dịch 1 ngày; Paging `3.4+` kéo Compose runtime `1.10.0` đè BOM `2023.08.00` làm lẫn kết quả đo. | Rà soát mã nguồn & log W2 (`paging.md`) |
| N3 | Khởi tạo trì hoãn `AndroidPortableBackup` bằng `dagger.Lazy` thay cho ML Kit / Maps | ML Kit (`ImageLabeling.getClient()`) và Maps đã khởi tạo theo nhu cầu; ngược lại `AndroidPortableBackup.init` chạy I/O đồng bộ trong `MainApplication.onCreate()`. | Rà soát & log W1 (`startup.md`) |
| N4 | Đánh giá ổn định Compose: **Strong Skipping bật mặc định ở Kotlin `2.0.21`** → tác dụng nhỏ | Báo cáo trình biên dịch xác nhận 143/143 composable có tên đã skippable sẵn; không gắn `@Immutable` tràn lan, chỉ sửa các tham số tạo instance mới ở `HomeExperience.kt`. | Compose Compiler Reports (`paging.md`) |
| N5 | Bổ sung `adb shell dumpsys meminfo` và `dumpsys gfxinfo` làm số liệu phụ trợ | Chi phí thấp, bổ sung góc nhìn TOTAL PSS, Native Heap, Graphics và % Janky frames bên cạnh Macrobenchmark. | Chuẩn hóa công cụ đo |
| N6 | Cơ chế `PerfFlags` (5 cờ) bật/tắt từng kỹ thuật trong cùng bản build | Cho phép tách bạch đóng góp từng kỹ thuật trên cùng APK và cùng cơ sở dữ liệu. | `PerfFlags.kt`, `PerfControlActivity.kt` |
| N7 | Chuyển bảng ảnh đại diện tính sẵn thành thí nghiệm đánh giá → **kết luận không làm** | `EXPLAIN QUERY PLAN` xác nhận subquery dùng chỉ mục duy nhất `(transaction_id, position)`; chi phí cộng thêm ở 50k chỉ 1,25–4,00 ms (`flow-emission-and-n7-timing.txt`), không đáng đánh đổi độ phức tạp đồng bộ và migration v3. | `QueryPlanTest` (`flow-sql.md`, `LOG.md`) |
| N8 | Sửa lỗi **`LAUNCHER` thứ hai** (`PerfControlActivity`) khiến Macrobenchmark mở nhầm màn hình | Có từ commit `314e611`: `startActivityAndWait()` không tham số mở `PerfControlActivity` thay vì `MainActivity`, gây lỗi "Home list not shown". Sửa bằng `Perf.launchHome()` và `Intent` tường minh trong `BaselineProfileGenerator`. | Rà soát thực thi (`LOG.md`) |
| N9 | Thêm cờ Gradle **`-PperfNoMinify=true`** cho bản `release`/`benchmark` | Tách riêng đóng góp của R8 trong Bảng B trên cùng một commit mà không cần checkout nhánh cũ. | `app/build.gradle.kts`, `tools/perf-run-table-b.ps1` |
| N10 | Dùng plugin `androidx.baselineprofile` **`1.4.1`** thay vì `1.5.0` | Plugin `1.5.0` gây lỗi `Illegal char <?> ... provider(?)` với KSP trên Windows; giữ `benchmark-macro-junit4:1.5.0` cho collector thiết bị. | Log W1 (`startup.md`) |
| N11 | Đổi ảnh emulator từ **API 37 sang API 34** (`Pixel_8_Pro` x86_64) cho đợt đo cuối | Môi trường đo hợp nhất cuối dùng AVD API 34 (số mới lưu riêng tại `docs/assets/perf/final-emulator-api34/`, tách biệt với số sơ bộ API 37). | Nhật ký lead (`LOG.md`) |
| N12 | Đổi bộ dữ liệu sang **mật độ cố định ~280 giao dịch/tháng**, thêm D2b = 20.000 (72 tháng), D3 = 50.000 kéo dài 179 tháng và gọi là giới hạn trên | D3 cũ (60 tháng) tương đương 833 giao dịch/tháng, ~27 khoản/ngày, không giống người dùng cá nhân và làm phồng chi phí các màn theo tháng. | `PerfDatasetGenerator.defaultMonths`, `KHAO-SAT-KICH-BAN-DU-LIEU.md` |
| N13 | Trình bày theo **việc người dùng làm** thay cho tên kỹ thuật; hạ R8 và Baseline Profile xuống phần phụ có đo | Góp ý của giảng viên: vẽ bức tranh tổng thể trước, và giảm kích thước APK không làm app chạy nhanh hơn. | `GOP-Y-GIANG-VIEN.md`, `KHAO-SAT-TONG-THE.md` |
| N14 | Thêm phép đo **lưu giao dịch theo $N$** (`save.create`, `save.createAndRefresh`) và trace `perf.save` | Cashew #1090 cho thấy đây là lỗi thật ở app cùng loại; trước đây chưa có số. | `RepositoryQueryTimingTest.kt`, `TransactionEditorViewModel.kt` |
| N15 | Thêm biến thể build `before` ("BillLocket Trước", `applicationIdSuffix = ".before"`) cài song song với bản tối ưu | Demo trước/sau trên cùng điện thoại, cùng dữ liệu, không phải cài lại; bao được cả R8 và Baseline Profile. | `app/build.gradle.kts` |
| N16 | Gắn `PerfMemory.measureNative("capture.normalize")` vào luồng chụp | Có số đo thời gian và đỉnh native heap cho phát hiện ở mục 3.4. | `PerfMemory.kt`, `CaptureViewModel.kt` |

*Bảng 3.10. Các điều chỉnh và phát hiện kỹ thuật so với kế hoạch ban đầu*

Ngoài ra, nhóm chuẩn hóa cách đánh số báo cáo theo bốn nhóm kỹ thuật ban đầu rồi xếp lại theo việc người dùng làm (Bảng 3.1) để khắc phục sự lệch mã giữa tài liệu kế hoạch và tên commit lịch sử (commit `bad9de1` ghi FTS4 là `O3` trong khi kế hoạch ghi là `O2`, còn commit `4a56658` chứa đồng thời tối ưu lịch tháng `O4` và mã tính năng khác).

---

### 3.6. Tổng hợp các kỹ thuật tối ưu

Trong Bảng 3.11, các dòng 1a–3c thuộc "Dùng app nhiều năm vẫn nhanh" (mục 3.2), các dòng 4a–4d thuộc "Mở app và bấm Lưu không phải chờ" (mục 3.3), dòng 5 là phát hiện "Chụp hóa đơn liền tay" (mục 3.4).

| Nhóm / Kỹ thuật | Vấn đề | Giải pháp | File tiêu biểu | Trạng thái |
| --- | --- | --- | --- | --- |
| Hạ tầng đo & `PerfFlags` | Khó tách đóng góp; lỗi `LAUNCHER` thứ hai khi chạy benchmark | Build `benchmark`, 5 cờ `PerfFlags`, `-PperfNoMinify`, `PerfTrace`, `Perf.launchHome()` | `PerfFlags.kt`, `PerfTrace.kt`, `PerfControlActivity.kt`, `macrobenchmark/Perf.kt` | Hoàn thành |
| 1a. SQL + Keyset cho `page()` | `listActive()` nạp toàn bộ bảng vào RAM, lọc/sắp xếp $O(N \log N)$ | SQL động `WHERE` + `+deleted_at` + Keyset `(occurred_at, id)` + `LIMIT k+1` | `TransactionPageQuery.kt`, `TransactionRepositoryImpl.kt`, `PageParityTest.kt` | Hoàn thành |
| 1b. Paging 3 Keyset cho Search | Search cắt cứng 200 dòng; Room Paging dùng `OFFSET` | Paging `3.3.6`, `TransactionPagingSource` Keyset (`PageCursor`), `Pager` + `cachedIn` | `TransactionPagingSource.kt`, `TransactionSearchViewModel.kt`, `TransactionSearchScreen.kt` | Hoàn thành |
| 2a. FTS4 bỏ dấu tiếng Việt | Duyệt RAM $O(N)$ hoặc `LIKE` quét bảng, lỗi dấu tiếng Việt | `SearchText` NFD + `đ→d`, bảng `@Fts4`, `MIGRATION_1_2` | `SearchText.kt`, `BillLocketDatabase.kt`, `TransactionPageQuery.kt` | Hoàn thành |
| 2b. Tối ưu truy vấn Widget (H4/H5) & Map (H7) | `widgetCandidates` dựng `TEMP B-TREE`; H4/H5 gọi `observeActive`/`listActive`; H7 mốc ±1 triệu năm & `listAll()` | `CROSS JOIN` + `LIMIT`, trigger `MAX(rowid)`, `widgetPhotoById`, `observeMapPhotosInRange`/`All`, `observeCategoryNames()` | `Daos.kt`, `Projections.kt`, `WidgetCommon.kt`, `TransactionRepositoryImpl.kt` | Hoàn thành |
| 2c. EQP & đánh giá bảng ảnh tính sẵn (N7) | Chưa có bằng chứng EQP và đánh giá chi phí subquery thumbnail | `QueryPlanTest` xuất EQP và đo N7 tại 10k/50k (chênh 1,25–4,00 ms) → giữ nguyên schema v2 | `QueryPlanTest.kt`, `explain-query-plan.txt` | Hoàn thành (không tạo bảng) |
| 3a. Tổng hợp lịch tháng SQL + `distinctUntilChanged` | Gom nhóm tháng trong Kotlin; phát lại thừa khi ghi tháng khác | `SUM`/`GROUP BY` SQL + `observeCalendarThumbnails` + `distinctUntilChanged` | `Daos.kt`, `TransactionRepositoryImpl.kt`, `CalendarFlowTest.kt` | Hoàn thành |
| 3b. Bộ đếm phát lại `Flow` (S7) | Chưa định lượng số lần phát lại thừa trên 4 luồng chính | `PerfCounters` (`AtomicLong`) + `countEmissions` + `FlowEmissionTest` (giảm phát thừa về 0) | `PerfCounters.kt`, `FinancialRepositories.kt`, `FlowEmissionTest.kt` | Hoàn thành |
| 3c. Ổn định Compose (N4) | Giả định `List`/model gây *non-skippable* | Xác nhận Strong Skipping bật sẵn (143/143 skippable); `remember` + tách tham số hẹp tại Home | `HomeExperience.kt`, `app/build.gradle.kts` | Hoàn thành (tác dụng nhỏ) |
| 4a. Khởi tạo trì hoãn backup | `AndroidPortableBackup.init` chạy I/O đồng bộ trong `Application.onCreate` | `dagger.Lazy<AndroidPortableBackup>` + `hasInterruptedImport()` + trace `perf.app.onCreate` | `MainApplication.kt`, `AndroidPortableBackup.kt` | Hoàn thành |
| 4b. R8 & Resource Shrinking (S9, phần phụ) | `isMinifyEnabled = false` làm APK 60 MiB, 4 tệp DEX | Bật R8 + `isShrinkResources` + keep rules tối giản + `-PperfNoMinify` (APK −21,7%, DEX −88,9%) | `app/build.gradle.kts`, `app/proguard-rules.pro` | Hoàn thành |
| 4c. Baseline Profile (phần phụ) | Biên dịch JIT lúc khởi động và cuộn lần đầu | Plugin `1.4.1` + `profileinstaller` + `BaselineProfileGenerator` (`includeInStartupProfile = true`) | `baselineprofile/build.gradle.kts`, `BaselineProfileGenerator.kt`, `app/build.gradle.kts` | Đã tích hợp; profile đã sinh (23.614 dòng), chờ đo máy thật |
| 4d. Đo độ trễ lưu giao dịch (S10) | Chưa biết "bấm Lưu → Home cập nhật" mất bao lâu ở $N$ lớn (mẫu lỗi Cashew #1090) | `save.create[old\|new]`, `save.createAndRefresh[old\|new]` trong S8; trace `perf.save` | `RepositoryQueryTimingTest.kt`, `TransactionEditorViewModel.kt`, `PerfTrace.kt` | Đã có mã đo, chờ số máy thật |
| 5. Chụp hóa đơn liền tay (S11) | Giải mã nguyên ảnh 16 MP, xoay thành bản sao, khóa nút chụp | Đo `PerfMemory.measureNative("capture.normalize")`; đề xuất B1–B4 | `AndroidMediaStore.kt`, `CaptureViewModel.kt`, `PerfMemory.kt` | Phát hiện và đề xuất, chưa triển khai |

*Bảng 3.11. Tóm tắt các kỹ thuật tối ưu triển khai trên BillLocket*

---

### 3.7. Sự cố trong quá trình thực hiện

Trong quá trình triển khai song song và vận hành đo lường trên emulator dùng chung, nhóm gặp ba sự cố hạ tầng thực tế và rút ra quy tắc phòng tránh (tích hợp vào `docs/report/HUONG-DAN-DO.md`):

1. **Plugin `androidx.baselineprofile` kéo theo instrumented test khi gọi `assemble`:** Lệnh biên dịch `:baselineprofile:assemble` tự kích hoạt `collectNonMinifiedReleaseBaselineProfile` → `connectedNonMinifiedReleaseAndroidTest`, cài đè biến thể `nonMinifiedRelease` và nạp lại 1.000 giao dịch lên emulator đang chạy phiên đo Macrobenchmark D2 (buộc phải hủy phiên đo trùng). **Cách phòng tránh:** Chỉ biên dịch module này theo variant cụ thể (`:baselineprofile:assembleNonMinifiedRelease :baselineprofile:assembleBenchmarkRelease`) và luôn chạy thử `--dry-run` (`-m`) để kiểm tra không có task `connected*`/`collect*` trước khi chạy tổ hợp lệnh mới.
2. **Emulator đầy phân vùng `/data` (98%):** Do các bản APK cũ không được gỡ sạch giữa nhiều lần cài đặt và nạp dữ liệu 50.000 giao dịch, phân vùng dữ liệu đầy làm thất bại lượt đo. **Cách phòng tránh:** Kiểm tra dung lượng trống trước mỗi phiên dài bằng `adb shell df -h /data`, chạy `adb shell pm clear com.billlocket.app` và gỡ các APK thử nghiệm cũ khi cần.
3. **Kịch bản PowerShell dừng sớm do `$ErrorActionPreference = 'Stop'`:** Gradle đôi khi ghi cảnh báo thông thường ra `stderr`, khiến PowerShell hiểu nhầm là lỗi nghiêm trọng và ngắt phiên đo giữa chừng. **Cách phòng tránh:** Đặt `$ErrorActionPreference = 'Continue'` trong các script đo (`tools/perf-run-macro.ps1`) và kiểm tra lỗi tường minh qua `$LASTEXITCODE`.

---

## CHƯƠNG 4: THỰC NGHIỆM VÀ ĐÁNH GIÁ KẾT QUẢ

### 4.1. Môi trường thử nghiệm, bộ dữ liệu và công cụ đo

#### 4.1.1. Thiết bị thử nghiệm

Số liệu sơ bộ đến nay được đo trên máy ảo Android (**Emulator `Pixel_8_Pro`**). Số liệu chính thức được đo trên điện thoại thật **realme RMX3370**, theo quy trình trong `docs/report/HUONG-DAN-DO.md` và gói đo rút gọn `tools/perf-run-real-short.ps1` (mục 4.1.5).

| Thông số | Emulator đợt đầu (S8, baseline) | Emulator đợt cuối (EQP, N7, Flow, Paging, Bảng B) | Thiết bị Android thật (đo chính thức) |
| --- | --- | --- | --- |
| Thiết bị / AVD | Emulator `Pixel_8_Pro` (`emu64xa16k` / `sdk_gphone16k_x86_64`) | AVD `Pixel_8_Pro` (`google_apis_playstore`, x86_64) | realme RMX3370 |
| CPU / SoC & GPU | 4 vCPU x86_64 (`cpuMaxFreqHz` báo cáo 2000, giả lập) | 4 vCPU x86_64, GPU giả lập (`hw.gpu.mode=auto`) | Qualcomm Snapdragon 870 |
| RAM | 3.915 MB (~4 GB, `4.104.695.808 byte`) | 2.048 MB; phân vùng dữ liệu 6 GB | 8 GB |
| Hệ điều hành | Android API 37 (`CE2A.260420.019`, `userdebug`) | Android 14 (API 34) | Android 13 |
| Tần số quét màn hình | 60 Hz (mô phỏng) | 60 Hz (mô phỏng) | 120 Hz (ngân sách khung hình 8,3 ms) |
| Ảnh camera ghi ra (cho S11) | — | — | 4608 × 3456 (16 MP) |
| Lưu ý đo lường | Kiểm chứng hạ tầng, so sánh tương đối và độ tăng theo $N$ | So sánh tương đối giữa các cấu hình; Macrobenchmark chỉ chạy được D1 | Số liệu chính thức. Máy tầm cao, không phải máy yếu (mục 4.4.3) |

*Bảng 4.1. Thông số môi trường và thiết bị thử nghiệm*

#### 4.1.2. Bộ dữ liệu thử nghiệm D1, D2, D2b, D3

**Mô hình người dùng.** Không có số liệu công khai cho Việt Nam về số khoản chi mỗi ngày. Số tham chiếu gần nhất là khảo sát Atlanta Fed 2024 (Mỹ): khoảng 48 lần thanh toán mỗi người mỗi tháng, tức ~1,6 lần/ngày, gộp mọi hình thức [24]. Người ghi chép kỹ ghi cả khoản nhỏ (gửi xe, cà phê, ăn sáng) nên có thể lên 8–10 khoản/ngày. Nhóm dùng hai hồ sơ: **phổ thông** ~3 giao dịch/ngày (~85/tháng) và **ghi chép kỹ** ~9 giao dịch/ngày (~280/tháng), là nhóm mục tiêu của đề tài. Bộ dữ liệu giữ mật độ ~280 giao dịch/tháng và chỉ kéo dài **số năm lịch sử** (`PerfDatasetGenerator.defaultMonths`, `HEAVY_USER_PER_MONTH = 280`).

Bộ dữ liệu được sinh tất định bằng `PerfDatasetGenerator` với hạt giống cố định `Random(42)` để đảm bảo mọi lần đo chạy trên cùng tập bản ghi giống nhau từng byte. Phân phối dữ liệu mô phỏng thực tế sử dụng lâu dài: 85% giao dịch chi và 15% thu; số tiền theo phân phối log-normal; 80% giao dịch có ghi chú lấy từ 40 cụm từ tiếng Việt (gồm nhiều biến thể có dấu/không dấu như `"Cafe sáng"`, `"Cà phê sữa đá"`, `"Đổ xăng"`, `"Netflix"`); khoảng 30% giao dịch có từ 1 đến 3 ảnh JPEG thật độ phân giải `1080 × 1440 px` (tạo hard link từ 12 ảnh mẫu để mỗi ảnh có `content_uri` riêng buộc Coil giải mã thật mà không phình dung lượng ổ đĩa); 50% số ảnh có tọa độ EXIF tại Hà Nội và TP.HCM. Seeder chủ động không chạy `ANALYZE` để bộ lập kế hoạch truy vấn SQLite hoạt động giống máy người dùng thật.

| Bộ dữ liệu | Số giao dịch | Khoảng thời gian | Giao dịch/tháng | Giao dịch/ngày | Hồ sơ người dùng | Số ảnh sinh ra | Tỷ lệ ảnh có vị trí | Mục đích đánh giá |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| D1 | 1.000 | 12 tháng | ~83 | ~2,7 | Phổ thông, năm đầu | 618 | ~50% | Người dùng phổ thông |
| D2 | 10.000 | 36 tháng | ~278 | ~9,1 | Ghi chép kỹ, 3 năm | 6.151 | ~50% | Người dùng lâu năm (mốc đối chứng chính) |
| D2b | 20.000 | 72 tháng | ~278 | ~9,1 | Ghi chép kỹ, 6 năm | ~12.000 (ước tính) | ~50% | Mốc đo máy thật và demo hai app |
| D3 | 50.000 | 179 tháng | ~279 | ~9,2 | Ghi chép kỹ, ~15 năm: **giới hạn trên** | ~30.000 (ước tính) | ~50% | Kiểm thử chịu tải, chỉ để chứng minh xu hướng theo quy mô; không phải người dùng điển hình |

*Bảng 4.2. Cấu trúc bốn bộ dữ liệu thử nghiệm D1, D2, D2b, D3 (số ảnh D1, D2 thực tế từ `PerfDatasetGenerator` với `seed = 42`; giao dịch/ngày tính theo 30,4 ngày/tháng)*

**Ghi chú về số emulator cũ.** Các số emulator trong mục 4.2 đo với **D3 cũ = 50.000 giao dịch trong 60 tháng** (~833 giao dịch/tháng, ~27 khoản/ngày, 29.867 ảnh), mật độ cao hơn bộ hiện tại khoảng 3 lần. Các phép đo **chỉ phụ thuộc tổng $N$** (`page(all)`, tìm kiếm, `widget.latestFallback`) vẫn dùng được để so xu hướng. Các phép đo **theo tháng** (lịch tháng, Thống kê, Bản đồ) ở D3 cũ đang đo trên một tháng dày bất thường, nên phải đo lại với D3 mới.

#### 4.1.3. Kịch bản đo S1–S11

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
| S10 | **Lưu một giao dịch** rồi Home/widget tính lại, theo $N$ | H9 | `RepositoryQueryTimingTest` (`save.create`, `save.createAndRefresh`, cũ/mới) + trace `perf.save` |
| S11 | **Chuẩn hóa ảnh chụp** 16 MP | H10 | `PerfMemory.measureNative("capture.normalize")` (logcat `PerfCapture`), `dumpsys meminfo` |

*Bảng 4.3. Danh sách kịch bản đo hiệu năng S1–S11*

#### 4.1.4. Công cụ đo và loại build

| Chỉ số cần đo | Đơn vị | Công cụ | Loại build | Ghi chú |
| --- | --- | --- | --- | --- |
| TTID, TTFD | ms | Macrobenchmark `StartupTimingMetric` | `benchmark` | Tắt debuggable, bật `profileable` |
| Frame time (P50/P90/P95/P99), Frame overrun | ms | Macrobenchmark `FrameTimingMetric` | `benchmark` | Thu thập trực tiếp từ trace Perfetto |
| Thời gian từng hàm Repository trong luồng UI | ms | `androidx.tracing` + `TraceSectionMetric` / Perfetto | `benchmark` | Đo cả async slice (`perf.page`) và blocking slice (`perf.*.process`) |
| Java Heap đỉnh, RSS Anon/File | KB / MB | Macrobenchmark `MemoryUsageMetric(Mode.Max)` | `benchmark` | Ghi nhận song song trong mỗi lần lặp |
| TOTAL PSS, Native Heap, Graphics, % Janky frames | KB, % | `adb shell dumpsys meminfo` & `dumpsys gfxinfo` | `benchmark` / `release` | Số liệu phụ trợ theo quy chuẩn Android (quy đổi MB chia 1024) |
| Thời gian truy vấn thuần DAO/Repository (S8) | ms | `RepositoryQueryTimingTest` (`System.nanoTime`) | `debug` (`androidTest`) | Dùng so sánh tương đối trước/sau và độ tăng theo $N$ trên DB in-memory |
| Kế hoạch thực thi SQLite | văn bản | `EXPLAIN QUERY PLAN` (instrumented test) | `debug` (`androidTest`) | Kiểm chứng truy vấn dùng chỉ mục và bước `TEMP B-TREE` chỉ còn trên tập đã lọc |
| Số lần `Flow` phát lại không cần thiết | lần | Bộ đếm phát lại + `CalendarFlowTest` | `debug` / `benchmark` | Kiểm chứng tách biệt với thao tác ghi ngoài phạm vi |
| Kích thước APK, số method DEX | MB, method | `apkanalyzer` | `benchmark` / `release` | Đối sánh trước/sau bật R8 và `isShrinkResources` |
| Độ trễ lưu giao dịch (S10) | ms | `RepositoryQueryTimingTest` (`save.*`) và Perfetto (`perf.save`) | `debug` (`androidTest`); `benchmark` / `before` | Cũ/mới theo $N$; trace trên giao diện thật |
| Thời gian và đỉnh native heap khi chuẩn hóa ảnh (S11) | ms, MB | `PerfMemory.measureNative` (lấy mẫu 5 ms) | `benchmark` | Có thể bỏ sót đỉnh rất ngắn; đối chiếu `dumpsys meminfo` |

*Bảng 4.4. Công cụ đo và loại build tương ứng cho từng chỉ số*

#### 4.1.5. Quy trình đo và kiểm soát sai số

Để đảm bảo kết quả tin cậy và công bằng giữa các phiên bản:
1. **Cố định môi trường:** Máy thật có pin > 50%, bật chế độ máy bay, khóa xoay màn hình, cố định độ sáng, đóng toàn bộ ứng dụng nền và nghỉ 2–3 phút giữa các phiên đo dài để tránh giảm xung nhiệt (*thermal throttling*).
2. **Đo lặp và thống kê bền vững:** Mỗi cấu hình trên máy thật chạy **3 phiên × 10 lần lặp**, báo cáo **trung vị (P50)** và **P90**; loại bỏ và chạy lại phiên có độ lệch quá 15%.
3. **Không lẫn tác động biên dịch:** Mọi phép đo đánh giá nhóm kỹ thuật 1–3 chạy với `CompilationMode.None()` cố định trước; chỉ bật `CompilationMode.Partial(BaselineProfileMode.Require)` ở bước đánh giá riêng nhóm kỹ thuật 4 (Baseline Profile).
4. **Xóa đệm công bằng:** Mỗi lần nạp lại dữ liệu, `PerfSeedActivity` chạy `PRAGMA wal_checkpoint(TRUNCATE)` và xóa `cacheDir/image_cache` của Coil.
5. **Gói đo rút gọn trên máy thật:** `tools/perf-run-real-short.ps1` chạy ba bước ở D2b (20.000 giao dịch), mỗi phép 10 lần lặp:
   - **A0 Trước:** không R8, tắt mọi `PerfFlags`, khởi tạo đồng bộ, không Baseline Profile;
   - **A1 + dữ liệu:** không R8, bật tối ưu dữ liệu (Paging/keyset, FTS4, tổng hợp SQL), vẫn khởi tạo đồng bộ;
   - **A2 Đầy đủ:** R8 + khởi tạo trì hoãn + Baseline Profile.
   
   A1 so với A0 tách được phần "Dùng app nhiều năm vẫn nhanh". A2 gộp cả R8, khởi tạo trì hoãn và Baseline Profile, nên gói rút gọn **không** tách riêng từng kỹ thuật khởi động; việc tách đó thuộc Bảng B đầy đủ (mục 4.3.5).
6. **Cách tính % thay đổi:** $\%\ \text{thay đổi} = \dfrac{\text{sau} - \text{trước}}{\text{trước}} \times 100\%$. Giá trị âm nghĩa là giảm (tốt hơn với thời gian và bộ nhớ).

---

### 4.2. Kết quả đo sơ bộ trên Emulator API 37

Phần này trình bày trung thực toàn bộ các số liệu đã được đo và lưu minh chứng trong thư mục `docs/assets/perf/` trên Emulator `Pixel_8_Pro` (API 37; đợt cuối API 34). Mọi số ở đây là số **emulator**, đo với D3 cũ (60 tháng, xem ghi chú dưới Bảng 4.2).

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

<div align="center">
<img src="../assets/report/do-thi-page-theo-n.png" width="600" alt="Thời gian page theo số giao dịch, cũ và mới" />
</div>

*Hình 4.1. Thời gian `repo.page(all, 50)` theo số giao dịch N: bản cũ tăng theo N, bản SQL + keyset gần như không đổi (trung vị S8, emulator)*

**Phân tích đáng chú ý từ Bảng 4.5:**
1. **Đường cong độ phức tạp khớp sát lý thuyết Chương 2:** Đường thời gian của `repo.page(all, 50)[old]` tăng gần như tuyến tính (thậm chí siêu tuyến tính do GC và sắp xếp) từ 89,54 ms (1k) → 612,18 ms (10k) → 5.120,86 ms (50k), khớp với công thức (2.4). Sau khi chuyển sang SQL + Keyset (`[sql]`), đường thời gian gần như phẳng ở mức 7,13–8,82 ms bất kể $N$ tăng 50 lần, khớp với công thức (2.5) và (2.7).
2. **Đánh đổi giữa `LIKE` và `FTS4` theo độ phổ biến từ khóa:** Với từ khóa xuất hiện dày đặc (`"cafe"`), `LIKE` đi ngược theo chỉ mục `occurred_at` tìm đủ 200 dòng ngay ở phần đầu bảng nên đạt 14,89 ms, nhỉnh hơn FTS4 (21,42 ms, do FTS4 trả về toàn bộ tập ID khớp `"cafe*"` rồi mới tra khóa chính và sắp xếp). Ngược lại, khi từ khóa hiếm (`"netflix"`) hoặc không tồn tại (`"xyzabc"`), `LIKE` phải quét sâu hoặc quét toàn bộ 50.000 dòng (42,19 ms), còn FTS4 giữ ổn định ở 7,19–15,31 ms nhờ chỉ mục đảo (công thức 2.8), đồng thời mang lại tính năng tìm kiếm tiếng Việt không dấu chính xác.

Đồ thị Hình 4.2 kiểm chứng tính chất của keyset khi kết hợp Paging 3 (`SearchPagingTimingTest`, 40 trang liên tiếp × 50 dòng): thời gian tải mỗi trang dao động trong khoảng 20–47 ms và **không tăng theo độ sâu trang**, ở cả 10.000 và 50.000 giao dịch. Với `OFFSET`, trang thứ 40 phải đọc rồi bỏ 1.950 dòng trước nó nên đường thời gian sẽ đi lên.

<div align="center">
<img src="../assets/report/do-thi-paging-theo-trang.png" width="600" alt="Thời gian tải mỗi trang theo độ sâu trang" />
</div>

*Hình 4.2. Thời gian tải mỗi trang của màn Tìm kiếm với Paging 3 và `PagingSource` keyset theo độ sâu trang (emulator API 34, build debug)*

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

#### 4.2.3. Đóng góp lũy tiến của từng kỹ thuật trên emulator (Bảng B, D1)

Bảng 4.7 đo lại toàn bộ bộ Macrobenchmark sau khi hợp nhất cả 4 nhóm kỹ thuật, theo năm bước nối tiếp nhau; mỗi bước chỉ khác bước trước đúng một thay đổi (bật cờ `PerfFlags`, bật R8 qua `-PperfNoMinify`, hoặc chế độ biên dịch). Mỗi bước cài lại ứng dụng sạch và chạy 5 lần lặp ở `CompilationMode.None` (R4 dùng `Partial(BaselineProfileMode.Require)`). Do giới hạn bộ nhớ của AVD (mục 4.4), bảng đo ở D1 (1.000 giao dịch). Số liệu gốc: `docs/assets/perf/final-emulator-api34/tableB-R*/`; bảng được sinh tự động bằng `tools/report-docx/table_b.py`.

| Bước (D1 = 1.000 giao dịch) | TTID lạnh, ms (min–max; số lần hợp lệ) | TTFD lạnh, ms (min–max; số lần hợp lệ) | TTFD ấm, ms (min–max; số lần hợp lệ) | Tìm kiếm `perf.page`, ms | Heap đỉnh khi tìm kiếm, MB | Frame CPU P90 cuộn Home, ms |
| --- | --- | --- | --- | --- | --- | --- |
| R0 — Baseline (tắt mọi cờ, chưa R8, khởi tạo đồng bộ) | 989 (904–1.074; n=2) | 2.432 (2.316–2.548; n=2) | 1.256 (1.137–1.867; n=4) | 77 | 47,2 | 42,8 |
| R1 — + Nhóm 1–3 (SQL/keyset, FTS4, tổng hợp SQL + `distinctUntilChanged`, Paging 3) | 1.228 (926–1.701; n=4) | 1.735 (1.579–2.257; n=4) | 815 (737–1.267; n=4) | 17 | 22,4 | 33,5 |
| R2 — + R8 | 1.805 (1.800–1.810; n=2) | 2.266 (2.211–2.320; n=2) | 1.041 (931–1.091; n=4) | 10 | 16,4 | 65,5 |
| R3 — + Khởi tạo trì hoãn `AndroidPortableBackup` | 1.797 (1.464–2.130; n=2) | 2.915 (2.779–3.052; n=2) | 2.216 (2.045–18.022; n=4) | 11 | 16,2 | 149,9 |
| R4 — + Baseline Profile (`perfCompilation=baseline`) | — | — | 4.329 (4.007–4.974; n=3) | 9 | 10,2 | 508,3 |

*Bảng 4.7. Bảng B trên emulator — đóng góp lũy tiến của từng kỹ thuật tại D1 (trung vị; trong ngoặc là khoảng min–max và số lần đo hợp lệ)*

<div align="center">
<img src="../assets/report/do-thi-bang-b-tim-kiem.png" width="620" alt="Thời gian tìm kiếm và heap qua các bước tối ưu" />
</div>

*Hình 4.3. Thời gian tìm kiếm và heap đỉnh qua các bước tối ưu lũy tiến R0–R4 (emulator API 34, D1)*

**Kết luận rút ra được:**

1. **Nhóm kỹ thuật 1–3 có tác dụng rõ và ổn định ở mức giao diện.** Từ R0 sang R1, thời gian truy vấn khi tìm kiếm giảm từ 77 ms xuống 17 ms (−78%) và heap đỉnh khi tìm kiếm giảm khoảng một nửa (47,2 → 22,4 MB). TTFD khởi động lạnh giảm từ 2.432 ms xuống 1.735 ms, khớp với việc `page()` không còn nạp toàn bộ bảng trong lúc Home tải dữ liệu.
2. **Heap tiếp tục giảm qua các bước sau** (16,4 MB ở R2, 10,2 MB ở R4) và thời gian tìm kiếm giữ ở 9–11 ms. Hai chỉ số này dao động ít giữa các lần đo nên đủ tin cậy để so sánh.
3. **Chưa kết luận được tác động của R8 (R2), khởi tạo trì hoãn (R3) và Baseline Profile (R4) lên thời gian khởi động.** Ở các bước này emulator chỉ ghi nhận được 2 lần khởi động lạnh hợp lệ trên 5, khoảng min–max của các bước chồng lấn nhau (ví dụ TTID ở R1 dao động 926–1.701 ms) và có lần đo bất thường (TTFD ấm 18.022 ms ở R3). Ở R4, Macrobenchmark không ghi nhận được TTID/TTFD khởi động lạnh, và TTFD ấm tăng lên 4.329 ms — trái với kỳ vọng lý thuyết và trùng lúc máy chủ chạy nhiều tiến trình khác. Nhóm **không** dùng các con số khởi động này để kết luận R8, khởi tạo trì hoãn hay Baseline Profile làm app nhanh hơn hoặc chậm hơn; phép đo quyết định là kết quả trên thiết bị thật (mục 4.3.2 và 4.3.5).
4. **Frame time cuộn Home trên emulator không phản ánh độ mượt thật** (P90 tăng từ 42,8 ms lên hàng trăm ms ở các bước sau), vì dựng hình đi qua GPU giả lập dùng chung với máy chủ; cột này chỉ để tham khảo.

Baseline Profile đã được sinh (`app/src/main/generated/baselineProfiles/baseline-prof.txt`, 23.614 dòng) và đóng gói vào bản release. Do biến thể `nonMinifiedRelease` mà plugin dùng để sinh profile không chứa `PerfSeedActivity`, profile được thu trên cơ sở dữ liệu rỗng: luồng khởi động, Home, Tìm kiếm và Thống kê được ghi lại, nhưng phần hiển thị danh sách có dữ liệu chưa được bao phủ đầy đủ (ghi ở mục 4.4).


---

### 4.3. Kết quả đối sánh trước/sau trên thiết bị thật

Các bảng dưới đây là kết quả chính thức trên realme RMX3370 (Bảng 4.1). Lead đang đo; mọi ô có dạng `[MÁY THẬT: ...]` sẽ được điền bằng trung vị của 10 lần lặp. Cột "% thay đổi" tính theo công thức ở mục 4.1.5. Cột "Emulator (tham chiếu)" lấy từ mục 4.2, đo trên emulator với D3 cũ; không so trực tiếp con số tuyệt đối với máy thật.

#### 4.3.1. Truy vấn theo quy mô dữ liệu (S8 trên máy thật)

Phép đo này trả lời câu hỏi "dùng app nhiều năm có chậm dần không": cùng một truy vấn, đo ở 1k / 10k / 20k / 50k giao dịch, bản trước và bản sau.

| Truy vấn | $N$ | Trước (ms) | Sau (ms) | % thay đổi | Emulator (tham chiếu): trước → sau, ms |
| --- | --- | --- | --- | --- | --- |
| `repo.page(all, 50)` `[old]` → `[sql]` | 1.000 | `[MÁY THẬT: page(all,50) old, 1k]` | `[MÁY THẬT: page(all,50) sql, 1k]` | `[MÁY THẬT: %]` | 89,54 → 8,82 |
| `repo.page(all, 50)` `[old]` → `[sql]` | 10.000 | `[MÁY THẬT: page(all,50) old, 10k]` | `[MÁY THẬT: page(all,50) sql, 10k]` | `[MÁY THẬT: %]` | 612,18 → 7,13 |
| `repo.page(all, 50)` `[old]` → `[sql]` | 20.000 | `[MÁY THẬT: page(all,50) old, 20k]` | `[MÁY THẬT: page(all,50) sql, 20k]` | `[MÁY THẬT: %]` | — (chưa đo) |
| `repo.page(all, 50)` `[old]` → `[sql]` | 50.000 | `[MÁY THẬT: page(all,50) old, 50k]` | `[MÁY THẬT: page(all,50) sql, 50k]` | `[MÁY THẬT: %]` | 5.120,86 → 8,47 |
| `repo.page(search-none, 200)` `[old]` → `[fts]` | 1.000 | `[MÁY THẬT: search-none old, 1k]` | `[MÁY THẬT: search-none fts, 1k]` | `[MÁY THẬT: %]` | 73,14 → 6,30 |
| `repo.page(search-none, 200)` `[old]` → `[fts]` | 10.000 | `[MÁY THẬT: search-none old, 10k]` | `[MÁY THẬT: search-none fts, 10k]` | `[MÁY THẬT: %]` | 609,48 → 6,33 |
| `repo.page(search-none, 200)` `[old]` → `[fts]` | 20.000 | `[MÁY THẬT: search-none old, 20k]` | `[MÁY THẬT: search-none fts, 20k]` | `[MÁY THẬT: %]` | — (chưa đo) |
| `repo.page(search-none, 200)` `[old]` → `[fts]` | 50.000 | `[MÁY THẬT: search-none old, 50k]` | `[MÁY THẬT: search-none fts, 50k]` | `[MÁY THẬT: %]` | 5.135,65 → 7,19 |
| `widget.latestFallback` `[old]` → `[new]` | 1.000 | `[MÁY THẬT: latestFallback old, 1k]` | `[MÁY THẬT: latestFallback new, 1k]` | `[MÁY THẬT: %]` | 43,23 → 0,59 |
| `widget.latestFallback` `[old]` → `[new]` | 10.000 | `[MÁY THẬT: latestFallback old, 10k]` | `[MÁY THẬT: latestFallback new, 10k]` | `[MÁY THẬT: %]` | 404,87 → 0,63 |
| `widget.latestFallback` `[old]` → `[new]` | 20.000 | `[MÁY THẬT: latestFallback old, 20k]` | `[MÁY THẬT: latestFallback new, 20k]` | `[MÁY THẬT: %]` | — (chưa đo) |
| `widget.latestFallback` `[old]` → `[new]` | 50.000 | `[MÁY THẬT: latestFallback old, 50k]` | `[MÁY THẬT: latestFallback new, 50k]` | `[MÁY THẬT: %]` | 4.133,20 → 0,58 |
| `repo.observeCalendar(month)` `[old]` → `[new]` | 1.000 | `[MÁY THẬT: observeCalendar old, 1k]` | `[MÁY THẬT: observeCalendar new, 1k]` | `[MÁY THẬT: %]` | 8,13 → 4,95 |
| `repo.observeCalendar(month)` `[old]` → `[new]` | 10.000 | `[MÁY THẬT: observeCalendar old, 10k]` | `[MÁY THẬT: observeCalendar new, 10k]` | `[MÁY THẬT: %]` | 11,96 → 5,00 |
| `repo.observeCalendar(month)` `[old]` → `[new]` | 20.000 | `[MÁY THẬT: observeCalendar old, 20k]` | `[MÁY THẬT: observeCalendar new, 20k]` | `[MÁY THẬT: %]` | — (chưa đo) |
| `repo.observeCalendar(month)` `[old]` → `[new]` | 50.000 | `[MÁY THẬT: observeCalendar old, 50k]` | `[MÁY THẬT: observeCalendar new, 50k]` | `[MÁY THẬT: %]` | 28,35 → 7,39 (tháng dày 833 giao dịch, không so trực tiếp) |

*Bảng 4.8. Thời gian truy vấn theo quy mô dữ liệu trên thiết bị thật (S8, trung vị)*

`[MÁY THẬT: vẽ lại đồ thị như Hình 4.1 với số máy thật ở 1k / 10k / 20k / 50k]`

#### 4.3.2. Khởi động, tìm kiếm và cuộn ở D2b: Trước / + dữ liệu / Đầy đủ

Đo bằng gói rút gọn (mục 4.1.5) ở D2b = 20.000 giao dịch, tức người ghi chép kỹ dùng app 6 năm.

| Chỉ số | A0 Trước | A1 + dữ liệu | A2 Đầy đủ | % thay đổi A1 so với A0 | % thay đổi A2 so với A0 | Ngưỡng (Bảng 1.7) |
| --- | --- | --- | --- | --- | --- | --- |
| TTID khởi động lạnh (ms) | `[MÁY THẬT: TTID lạnh A0]` | `[MÁY THẬT: TTID lạnh A1]` | `[MÁY THẬT: TTID lạnh A2]` | `[MÁY THẬT: %]` | `[MÁY THẬT: %]` | < 5 s |
| TTFD khởi động lạnh (ms) | `[MÁY THẬT: TTFD lạnh A0]` | `[MÁY THẬT: TTFD lạnh A1]` | `[MÁY THẬT: TTFD lạnh A2]` | `[MÁY THẬT: %]` | `[MÁY THẬT: %]` | < 5 s |
| TTFD khởi động ấm (ms) | `[MÁY THẬT: TTFD ấm A0]` | `[MÁY THẬT: TTFD ấm A1]` | `[MÁY THẬT: TTFD ấm A2]` | `[MÁY THẬT: %]` | `[MÁY THẬT: %]` | < 2 s |
| Tìm kiếm `perf.page` (ms) | `[MÁY THẬT: perf.page tìm kiếm A0]` | `[MÁY THẬT: perf.page tìm kiếm A1]` | `[MÁY THẬT: perf.page tìm kiếm A2]` | `[MÁY THẬT: %]` | `[MÁY THẬT: %]` | ≤ 1 s |
| Heap đỉnh khi tìm kiếm (MB) | `[MÁY THẬT: heap max tìm kiếm A0]` | `[MÁY THẬT: heap max tìm kiếm A1]` | `[MÁY THẬT: heap max tìm kiếm A2]` | `[MÁY THẬT: %]` | `[MÁY THẬT: %]` | — |
| Frame CPU P90 cuộn Home (ms) | `[MÁY THẬT: frame P90 cuộn Home A0]` | `[MÁY THẬT: frame P90 cuộn Home A1]` | `[MÁY THẬT: frame P90 cuộn Home A2]` | `[MÁY THẬT: %]` | `[MÁY THẬT: %]` | 8,3 ms ở 120 Hz |
| Frame CPU P90 cuộn kết quả tìm kiếm (ms) | `[MÁY THẬT: frame P90 cuộn Search A0]` | `[MÁY THẬT: frame P90 cuộn Search A1]` | `[MÁY THẬT: frame P90 cuộn Search A2]` | `[MÁY THẬT: %]` | `[MÁY THẬT: %]` | 8,3 ms ở 120 Hz |
| Thống kê `perf.period` (ms) | `[MÁY THẬT: perf.period A0]` | `[MÁY THẬT: perf.period A1]` | `[MÁY THẬT: perf.period A2]` | `[MÁY THẬT: %]` | `[MÁY THẬT: %]` | — |

*Bảng 4.9. Khởi động, tìm kiếm và cuộn ở D2b (20.000 giao dịch) trên thiết bị thật: ba bước A0 / A1 / A2 (trung vị, 10 lần lặp)*

Tham chiếu emulator ở D1 (Bảng 4.7): từ R0 sang R1, TTFD lạnh 2.432 → 1.735 ms và tìm kiếm 77 → 17 ms. Đây là số emulator, chỉ để đối chiếu xu hướng.

#### 4.3.3. Độ trễ lưu giao dịch theo quy mô dữ liệu (S10)

Phép đo này so trực tiếp được với Cashew #1090 (~1 s ở vài nghìn giao dịch) và với ngưỡng 100 ms (Bảng 1.7).

| $N$ | `save.create` trước (ms) | `save.create` sau (ms) | % thay đổi | `save.createAndRefresh` trước (ms) | `save.createAndRefresh` sau (ms) | % thay đổi |
| --- | --- | --- | --- | --- | --- | --- |
| 1.000 | `[MÁY THẬT: save.create old, 1k]` | `[MÁY THẬT: save.create new, 1k]` | `[MÁY THẬT: %]` | `[MÁY THẬT: save.createAndRefresh old, 1k]` | `[MÁY THẬT: save.createAndRefresh new, 1k]` | `[MÁY THẬT: %]` |
| 10.000 | `[MÁY THẬT: save.create old, 10k]` | `[MÁY THẬT: save.create new, 10k]` | `[MÁY THẬT: %]` | `[MÁY THẬT: save.createAndRefresh old, 10k]` | `[MÁY THẬT: save.createAndRefresh new, 10k]` | `[MÁY THẬT: %]` |
| 20.000 | `[MÁY THẬT: save.create old, 20k]` | `[MÁY THẬT: save.create new, 20k]` | `[MÁY THẬT: %]` | `[MÁY THẬT: save.createAndRefresh old, 20k]` | `[MÁY THẬT: save.createAndRefresh new, 20k]` | `[MÁY THẬT: %]` |
| 50.000 | `[MÁY THẬT: save.create old, 50k]` | `[MÁY THẬT: save.create new, 50k]` | `[MÁY THẬT: %]` | `[MÁY THẬT: save.createAndRefresh old, 50k]` | `[MÁY THẬT: save.createAndRefresh new, 50k]` | `[MÁY THẬT: %]` |
| D2b, trên giao diện (`perf.save`) | `[MÁY THẬT: perf.save trên app BillLocket Trước, D2b]` | `[MÁY THẬT: perf.save trên app BillLocket, D2b]` | `[MÁY THẬT: %]` | — | — | — |

*Bảng 4.10. Độ trễ lưu một giao dịch theo quy mô dữ liệu trên thiết bị thật (S10, trung vị)*

Theo mã (mục 3.3.2), `save.create` trước và sau dự kiến gần bằng nhau; khác biệt dự kiến nằm ở `save.createAndRefresh`. Kết luận chỉ đưa ra khi có số.

#### 4.3.4. Bộ nhớ khi chụp ảnh (S11)

Phép đo hiện trạng cho phát hiện ở mục 3.4. Vì B1–B4 chưa triển khai, cột "sau" là ước tính từ công thức (2.10), không phải số đo.

| Chỉ số | Hiện tại: tính từ mã | Hiện tại: đo trên máy thật | Sau B2 + B3: ước tính (chưa làm) | % thay đổi ước tính |
| --- | --- | --- | --- | --- |
| Đỉnh Bitmap khi ảnh cần xoay (MiB) | ≈ 121,5 | `[MÁY THẬT: đỉnh native heap tăng thêm khi chuẩn hóa ảnh 16 MP, nativePeakDeltaMb]` | ≈ 37,5 | ≈ −69% |
| Đỉnh Bitmap khi không cần xoay (MiB) | ≈ 79,5 | (cùng phép đo trên, tùy hướng EXIF) | ≈ 18,75 | ≈ −76% |
| Thời gian `capture.normalize` (ms) | — | `[MÁY THẬT: thời gian capture.normalize, ms, trung vị 5 lần chụp]` | `[cần đo sau khi làm B1–B4]` | — |
| Bấm chụp → sẵn sàng chụp tiếp (ms) | — | `[MÁY THẬT: thời gian nút chụp bị khóa, ms]` | Gần như tức thì nếu làm B4 (dự kiến) | — |
| Kích thước tệp đầu ra (KB) | ≤ 4 MB (giới hạn của `MediaCompressionPolicy`) | `[MÁY THẬT: kích thước trung bình 10 ảnh hóa đơn sau chuẩn hóa]` | — | — |
| Hướng EXIF của ảnh CameraX ghi ra | — | `[MÁY THẬT: EXIF orientation của ảnh chụp dọc, 0° hay 90°]` | — | — |

*Bảng 4.11. Thời gian và bộ nhớ khi chuẩn hóa ảnh chụp 16 MP (S11)*

#### 4.3.5. Bảng A và Bảng B đầy đủ

Hai bảng dưới đây là kế hoạch đo đầy đủ (3 phiên × 10 lần lặp). Gói rút gọn ở mục 4.3.1–4.3.4 đã bao phần chính; hai bảng này điền thêm nếu còn thời gian. Riêng Bảng 4.13 là chỗ duy nhất tách được đóng góp riêng của R8, khởi tạo trì hoãn và Baseline Profile.

| Kịch bản | Chỉ số | D1 trước | D1 sau | D2 trước | D2 sau | D3 trước | D3 sau | % thay đổi D3 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| S1 | TTID khởi động lạnh (ms) | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: %]` |
| S1 | TTFD khởi động lạnh (ms) | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: %]` |
| S2 | TTFD khởi động ấm (ms) | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: %]` |
| S3 | Frame P90 cuộn Search/Home (ms) | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: %]` |
| S3 | Janky frames (`gfxinfo`, %) | `[MÁY THẬT: %]` | `[MÁY THẬT: %]` | `[MÁY THẬT: %]` | `[MÁY THẬT: %]` | `[MÁY THẬT: %]` | `[MÁY THẬT: %]` | `[MÁY THẬT: %]` |
| S4 | Tìm kiếm `perf.page` (ms) | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: %]` |
| S6 | Bản đồ `perf.map.process` (ms) | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: %]` |
| S7 | Số lần Flow phát lại thừa (lần) | `[MÁY THẬT: lần]` | `[MÁY THẬT: lần]` | `[MÁY THẬT: lần]` | `[MÁY THẬT: lần]` | `[MÁY THẬT: lần]` | `[MÁY THẬT: lần]` | `[MÁY THẬT: %]` |
| S8 | Truy vấn `repo.page(all, 50)` (ms) | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: %]` |
| — | TOTAL PSS / Java Heap đỉnh (MB) | `[MÁY THẬT: MB]` | `[MÁY THẬT: MB]` | `[MÁY THẬT: MB]` | `[MÁY THẬT: MB]` | `[MÁY THẬT: MB]` | `[MÁY THẬT: MB]` | `[MÁY THẬT: %]` |
| S9 | Kích thước APK `benchmark` (MB) | `[MÁY THẬT: MB]` | `[MÁY THẬT: MB]` | `[MÁY THẬT: MB]` | `[MÁY THẬT: MB]` | `[MÁY THẬT: MB]` | `[MÁY THẬT: MB]` | `[MÁY THẬT: %]` |

*Bảng 4.12. Bảng A — Đối sánh trước/sau theo mức dữ liệu D1–D3 trên thiết bị thật (trung vị)*

Nhờ cơ chế `PerfFlags` và tham số `perfCompilation` của Macrobenchmark, Bảng 4.13 tách riêng mức đóng góp của từng nhóm kỹ thuật tại bộ dữ liệu D2 (10.000 giao dịch):

| Cấu hình lũy tiến (tại D2 = 10.000) | TTID / TTFD (ms) | Frame P90 (ms) | Search `perf.page` (ms) | Heap max / PSS (MB) | APK (MB) | % thay đổi TTFD so với bước trước |
| --- | --- | --- | --- | --- | --- | --- |
| Baseline (`PerfFlags` tắt hết, `CompilationMode.None`, chưa R8) | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: MB]` | `[MÁY THẬT: MB]` | — |
| + Nhóm 1a: SQL + Keyset (`optimized=true, fts=false`) | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: MB]` | `[MÁY THẬT: MB]` | `[MÁY THẬT: %]` |
| + Nhóm 2a: FTS4 bỏ dấu (`fts=true`) | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: MB]` | `[MÁY THẬT: MB]` | `[MÁY THẬT: %]` |
| + Nhóm 2b & 3a: Calendar/Widget/Map SQL + `distinctUntilChanged` (`aggregation=true`) | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: MB]` | `[MÁY THẬT: MB]` | `[MÁY THẬT: %]` |
| + Nhóm 1b & 3c: Paging 3 Keyset + ổn định Compose | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: MB]` | `[MÁY THẬT: MB]` | `[MÁY THẬT: %]` |
| + Nhóm 4a & 4b: Khởi tạo trì hoãn `AndroidPortableBackup` + R8 | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: MB]` | `[MÁY THẬT: MB]` | `[MÁY THẬT: %]` |
| + Nhóm 4c: Baseline Profile (`perfCompilation=baseline`) | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: ms]` | `[MÁY THẬT: MB]` | `[MÁY THẬT: MB]` | `[MÁY THẬT: %]` |

*Bảng 4.13. Bảng B — Đóng góp lũy tiến của từng kỹ thuật tối ưu tại D2 trên thiết bị thật*

---

### 4.4. Tính khả thi và hạn chế

#### 4.4.1. Tính khả thi

- Toàn bộ các kỹ thuật tối ưu sử dụng API chính thức của AndroidX (Room, Paging 3, Tracing, Macrobenchmark, ProfileInstaller), Kotlin Coroutines/Flow và SQLite chuẩn; không yêu cầu thay đổi máy chủ (ứng dụng hoàn toàn ngoại tuyến) và không phá vỡ cấu trúc kiến trúc phân lớp sẵn có.
- Các tối ưu truy vấn giữ nguyên ngữ nghĩa nghiệp vụ và được kiểm chứng tương đương tự động qua `PageParityTest`, `CalendarFlowTest` và `SearchIndexMigrationTest`. Migration từ phiên bản CSDL 1 lên 2 chỉ lập lại chỉ mục FTS4 mà không làm mất hay thay đổi dữ liệu gốc của người dùng.
- Việc tích hợp `PerfFlags` giúp tái lập demo trước/sau trực tiếp trên một máy thật duy nhất mà không cần cài đi cài lại nhiều phiên bản APK. Biến thể build `before` ("BillLocket Trước") cài song song với bản tối ưu, nên demo được cả R8 và Baseline Profile trên cùng điện thoại, cùng dữ liệu D2b.

#### 4.4.2. Đối chiếu chiều rộng với 6 kỹ thuật của Nhóm 2

Giảng viên yêu cầu đề tài có chiều rộng (góp ý cho Nhóm 3). Bảng 4.14 đặt 6 kỹ thuật giao diện mà Nhóm 2 (DeliveryFood, React Native) đã làm cạnh phần tương đương ở BillLocket (Compose, offline), để thấy nhóm đã xét đủ các mảng và không bỏ sót mảng giao diện.

| Kỹ thuật của Nhóm 2 (React Native) | Tương đương ở BillLocket (Compose, offline) | Trạng thái |
| --- | --- | --- |
| Làm phẳng layout, `getItemLayout`, windowing FlatList | `LazyColumn` có sẵn windowing; mọi danh sách đã có `key` | Kiểm chứng bằng frame P90 khi cuộn (Bảng 4.9) |
| Giảm GPU overdraw | Debug GPU Overdraw trên Home, Lịch, Recap | Chưa đo; ngoài phạm vi |
| Image pipeline (Cloudinary resize) | Chuẩn hóa ảnh khi chụp, xử lý ngay tại máy vì không có CDN | Phát hiện và đề xuất B1–B4 (mục 3.4) |
| `React.memo`, Context splitting (re-render dư thừa) | Strong skipping của Compose, `remember`, truyền tham số hẹp; Room `Flow` phát lại khi ghi | Đã làm (mục 3.2.6–3.2.8); đo độ trễ lưu (mục 3.3.2); `derivedStateOf` ở Bản đồ là hướng phát triển |
| Caching và prefetch ảnh | Coil cache RAM 25% + đĩa 512 MB | Có sẵn (mục 1.2) |
| Debounce tìm kiếm | Đã có 250 ms, kèm FTS4 + Paging | Đã có (mục 1.2, 3.2.2) |
| *(Nhóm 2 không có)* Dữ liệu tăng theo năm | Index, FTS4, keyset, tổng hợp SQL | Đã làm: **điểm khác biệt chính** (mục 3.2) |

*Bảng 4.14. Đối chiếu 6 kỹ thuật của Nhóm 2 với phần tương đương ở BillLocket*

#### 4.4.3. Hạn chế

1. **Môi trường số liệu hiện tại:** Toàn bộ số liệu định lượng đã có trong báo cáo được đo trên emulator: S8 và Macrobenchmark baseline đợt đầu trên ảnh API 37, đợt đo cuối (EQP, N7, bộ đếm Flow, Paging, Bảng B lũy tiến) trên AVD `Pixel_8_Pro` API 34 x86_64. Phân vùng dữ liệu 6 GB của AVD chỉ đủ cho bộ D1 khi chạy Macrobenchmark (bộ D2 chiếm khoảng 0,85 GB ảnh, D3 khoảng 4,5 GB), nên Bảng B lũy tiến trên emulator được đo ở D1; quy luật tăng theo $N$ (1k/10k/50k) lấy từ các phép đo S8, `SearchPagingTimingTest` và N7 chạy trên cơ sở dữ liệu trong bộ nhớ. Emulator dùng chung CPU, RAM và GPU giả lập với máy chủ nên TTID/TTFD và frame time chỉ có giá trị so sánh tương đối giữa các cấu hình; Bảng A và Bảng B chính thức (mục 4.3) cần đo trên thiết bị thật theo `HUONG-DAN-DO.md`.
2. **Thay đổi ngữ nghĩa tìm kiếm chuỗi con giữa từ:** Khi bật FTS4 (`SearchText.matchQuery`), tìm kiếm hoạt động theo tiền tố từng từ (ví dụ `"ca ph"` khớp `"Cà phê sữa"`), không còn khớp chuỗi con nằm giữa từ (như `"afe"` trong `"cafe"`). Đây là sự đánh đổi tiêu chuẩn của chỉ mục đảo để đổi lấy tốc độ $O(\log V + m)$ và hỗ trợ tiếng Việt không dấu.
3. **Đặc thù dữ liệu ảnh mô phỏng:** `PerfDatasetGenerator` sử dụng hard link từ 12 ảnh JPEG mẫu `1080 × 1440 px` để tránh chiếm hàng chục GB bộ nhớ máy thử nghiệm; do đó mức áp lực phân mảnh ổ đĩa và page cache của hệ điều hành sẽ nhẹ hơn so với 30.000 tệp ảnh hoàn toàn độc lập ngoài thực tế, dù bước giải mã Bitmap của Coil vẫn thực thi đầy đủ cho từng URI.
4. **Lịch sử commit thực tế:** Commit `4a56658` trên nhánh phát triển gộp chung phần tối ưu lịch tháng (O4) với một số thay đổi tính năng khác; vì nhánh đã được đẩy lên kho chung nên nhóm không viết lại lịch sử mà dùng `PerfFlags` để cô lập tác động khi đo.
5. **Baseline Profile thu trên dữ liệu rỗng:** biến thể `nonMinifiedRelease` do plugin `androidx.baselineprofile` tạo không nhận cấu hình source set bổ sung, nên không có `PerfSeedActivity`; profile được thu với cơ sở dữ liệu rỗng và cần sinh lại trên thiết bị thật có dữ liệu khi khắc phục được cấu hình này.
6. **Phạm vi R8:** Sau R8, khoảng 47 MiB còn lại của APK chủ yếu là thư viện native (`.so` của ML Kit và CameraX) nằm ngoài phạm vi thu gọn của R8; giảm tiếp cần tách ML Kit thành tính năng tải theo yêu cầu hoặc dùng App Bundle theo ABI.
7. **Dung lượng ảnh trên máy người dùng:** ảnh được chuẩn hóa về cạnh dài 2560 px, JPEG 88, tối đa 4 MB. Một ảnh hóa đơn cỡ này khoảng ~1 MB, nhưng đây là **ước tính**, chưa đo. Theo ước tính đó, D2 (~6.000 ảnh) cần ~6 GB, D2b (~12.000 ảnh) ~12 GB, D3 (~30.000 ảnh) ~30 GB. Dữ liệu thử dùng hard link từ 12 ảnh mẫu (mục 4.1.2), nên **che mất chi phí này**. Với người dùng thật, bộ nhớ trong có thể cạn trước khi truy vấn chậm; đây là thêm một lý do gọi D3 là giới hạn trên. Sao lưu và khôi phục (`AndroidPortableBackup`) cũng phải xử lý toàn bộ số ảnh đó. Tối ưu dung lượng ảnh nằm ngoài phạm vi; số thật: `[MÁY THẬT: kích thước trung bình 10 ảnh hóa đơn chụp qua app]`.
8. **Bản đồ nền cần mạng:** màn Bản đồ dùng Google Maps, khi offline chỉ thấy lưới trống, trái với định vị *offline-first*. Đọc mã còn thấy mức zoom được đọc ngay khi dựng giao diện, nên **có thể** dựng lại marker ở mỗi khung hình khi kéo; điều này chưa đo. Bản đồ chỉ được nêu là hướng phát triển (mục 5.2).
9. **Máy đo là máy tầm cao:** realme RMX3370 (Snapdragon 870, 8 GB RAM) không phải máy yếu. Trên máy tầm thấp, chênh lệch trước/sau và áp lực bộ nhớ khi chụp ảnh có thể khác; nhóm chưa đo nên không kết luận cho máy yếu.
10. **Số emulator cũ đo với D3 = 60 tháng:** mật độ ~833 giao dịch/tháng, cao hơn bộ hiện tại khoảng 3 lần. Các số theo tháng ở D3 cũ (ví dụ `observeCalendar` 28,35 → 7,39 ms) không đại diện cho người dùng thật (ghi chú dưới Bảng 4.2).

---

## CHƯƠNG 5: KẾT LUẬN VÀ HƯỚNG PHÁT TRIỂN

### 5.1. Kết quả đạt được

- **Về cơ sở lý thuyết:** Hệ thống hóa đầy đủ khung lý thuyết tối ưu hiệu năng ứng dụng Android *offline-first* giàu dữ liệu gồm quy trình dựng hình Compose và ngân sách khung hình (công thức 2.1–2.3), phân tích độ phức tạp B-Tree, `OFFSET` so với Keyset Pagination (2.4–2.7), chỉ mục đảo FTS4 (2.8), bộ nhớ Bitmap và GC (2.9–2.11), cơ chế phát lại `Flow` mức bảng của Room, tính ổn định Compose và chu trình khởi động ART/R8/Baseline Profile (2.12).
- **Về hạ tầng đo đạc:** Xây dựng hoàn chỉnh bộ công cụ đo tái lập gồm build `benchmark`, bộ sinh dữ liệu tất định D1, D2, D2b, D3 (1k / 10k / 20k / 50k giao dịch, mật độ ~280 giao dịch/tháng), `PerfFlags` tách đóng góp từng kỹ thuật, `PerfTrace` (kể cả `perf.save`), `PerfMemory`, `:macrobenchmark`, kiểm thử S8 và biến thể `before` để demo hai app song song.
- **Về triển khai và kết quả bước đầu:** Các tối ưu tầng dữ liệu đã hoàn thiện cho thấy mức cải thiện đột phá trên phép đo S8 tại D3 (50.000 giao dịch): thời gian `repo.page(all, 50)` giảm **99,8%** (5.120,86 ms → 8,47 ms), `repo.page(day, 200)` giảm **99,9%** (5.122,39 ms → 6,70 ms), tìm kiếm FTS4 trường hợp xấu nhất giảm **99,9%** so với bản cũ và **83,0%** so với `LIKE` (42,19 ms → 7,19 ms) kèm hỗ trợ tiếng Việt không dấu, `observeCalendar` giảm **73,9%** (28,35 ms → 7,39 ms) cùng loại bỏ phát lại thừa, còn `widget.candidates(15)` và `widget.latestFallback` giảm lần lượt **99,5%** và **99,99%**.
- **Về các kỹ thuật bổ sung sau khảo sát:** Paging 3 với `PagingSource` keyset bỏ giới hạn 200 kết quả của màn Tìm kiếm, thời gian mỗi trang giữ phẳng từ trang 1 đến trang 40 (10k: 46,6 → 25,7 ms; 50k: 33,1 → 20,2 ms); bộ đếm phát lại cho thấy sau một lần ghi không liên quan, chế độ cũ phát thừa 1 lần ở cả 4 `Flow` còn chế độ mới không phát thừa lần nào; R8 giảm APK release **21,7%** (62,9 MB → 49,3 MB) và mã DEX **88,9%**; `EXPLAIN QUERY PLAN` xác nhận các truy vấn mới đi theo chỉ mục, và thí nghiệm N7 (chênh 1,25–4,00 ms ở 50k) cho phép kết luận không cần bảng ảnh đại diện tính sẵn.
- **Về kết quả ở mức giao diện:** Kết quả Macrobenchmark lũy tiến trên emulator được trình bày ở mục 4.2.3; số liệu chính thức trên thiết bị thật (mục 4.3) do nhóm đo bổ sung theo `HUONG-DAN-DO.md`.
- **Về cách trình bày:** đề tài được xếp lại theo việc người dùng làm. "Dùng app nhiều năm vẫn nhanh" có số đo emulator rõ ràng (bảng 4.5, 4.7). "Mở app và bấm Lưu không phải chờ" có thêm phép đo lưu theo $N$, so được trực tiếp với Cashew #1090: `[MÁY THẬT: kết luận độ trễ lưu so với ngưỡng 100 ms và mức ~1 s của Cashew]`. "Chụp hóa đơn liền tay" dừng ở phát hiện, phép đo hiện trạng và đề xuất B1–B4.

### 5.2. Hướng phát triển

1. **Nâng cấp Compose BOM và áp dụng Strong Skipping Mode mặc định:** Nâng cấp Compose BOM từ `2023.08.00` lên phiên bản mới hơn để tự động cải thiện khả năng bỏ qua tái cấu trúc cho các tham số chưa gắn `@Immutable` và tận dụng tối ưu của Compose Compiler mới.
2. **Tối ưu luồng Monthly Recap và thống kê dài hạn:** Xem xét đẩy phần lọc và sắp xếp trong `observeRecapTransactions()` xuống SQL hoặc chiếu cột tối giản thay vì nạp đầy đủ `TransactionWithImages` cho toàn bộ tháng khi mật độ ảnh cao.
3. **Đánh giá GPU Overdraw và Image Pipeline trên màn hình thư viện ảnh:** Khảo sát sâu hơn mức độ vẽ đè (Debug GPU Overdraw) và chiến lược tải trước (*prefetch*) cho trình xem ký ức theo ngày và carousel bản đồ.
4. **Mở rộng tiêu chí đo sang điện năng và kiểm thử tự động trong CI:** Kết hợp `PowerMetric` của Macrobenchmark để đo tác động lên pin khi dữ liệu lớn, đồng thời đưa kiểm thử hồi quy `EXPLAIN QUERY PLAN` và S8 vào quy trình tích hợp liên tục.
5. **Triển khai đề xuất B1–B4 cho luồng chụp hóa đơn** (mục 3.4), rồi đo lại Bảng 4.11 với số thật thay cho ước tính.
6. **Bản đồ mượt và dùng được khi offline:** dùng `derivedStateOf` cho bậc zoom để chỉ dựng lại marker khi đổi bậc, vẽ marker ngoài luồng chính, gom cụm theo mức zoom; cân nhắc bản đồ nền offline. Phần này mới là nghi vấn từ đọc mã, cần đếm số lần dựng lại bằng Layout Inspector trước.
7. **Quản lý dung lượng ảnh:** lưu thêm thumbnail nhỏ, nén lại ảnh cũ, đặt hạn mức và hiển thị dung lượng đã dùng cho người dùng.

### 5.3. Bài học áp dụng cho developer

Danh sách dưới đây rút ra từ BillLocket nhưng áp dụng được cho mọi app Android dùng Room/SQLite:

- [ ] **Bỏ `OFFSET`, dùng keyset** khi danh sách có thể cuộn sâu hoặc bảng tăng không giới hạn theo thời gian. `OFFSET` tốn $O(p \cdot k)$ theo độ sâu trang và lệch trang khi có bản ghi mới; keyset theo khóa sắp xếp `(occurred_at, id)` tốn $O(\log N + k)$. `PagingSource` mặc định của Room dùng `OFFSET`, nên cần tự viết nếu muốn keyset.
- [ ] **Đọc `EXPLAIN QUERY PLAN` trước khi thêm index.** `SCAN bảng` là quét cả bảng; `SEARCH bảng USING INDEX ...` là đi qua B-Tree; `USE TEMP B-TREE FOR ORDER BY` là phải sắp xếp lại. Nếu SQLite chọn nhầm index có độ chọn lọc thấp, dùng `+cột` để loại index đó, hoặc `CROSS JOIN` để cố định thứ tự kết bảng.
- [ ] **Dùng FTS khi tìm chuỗi trong cột văn bản trên bảng lớn**, nhất là khi từ khóa hiếm hoặc không có: `LIKE '%q%'` phải quét đến hết bảng. Với tiếng Việt, tự chuẩn hóa (chữ thường, `đ → d`, NFD, bỏ dấu) cả lúc ghi chỉ mục và lúc tìm. Đổi lại, FTS khớp theo tiền tố từ, không khớp chuỗi con giữa từ.
- [ ] **Đặt `distinctUntilChanged()` ngay sau `Flow` của Room**, trước bước biến đổi tốn kém và trước khi vào `StateFlow` của ViewModel. Room theo dõi theo **bảng**, nên ghi một dòng ở tháng khác vẫn làm mọi `Flow` của bảng đó chạy lại. Kiểu dữ liệu phát ra phải có `equals()` theo giá trị (`data class`).
- [ ] **Đẩy tổng hợp xuống SQL** (`SUM`, `COUNT`, `GROUP BY`) thay vì nạp danh sách rồi cộng bằng Kotlin, và chỉ chiếu đúng các cột cần dùng. Truy vấn chỉ để lấy một dòng thì dùng `LIMIT 1` trên index, không quan sát cả bảng.
- [ ] **Đo theo quy mô dữ liệu trước khi kết luận.** Với 100 bản ghi, mọi cách đều nhanh. Đo cùng một phép ở nhiều mức $N$ theo hồ sơ người dùng thật (ở đây ~280 giao dịch/tháng, tăng số năm), đo lặp, báo trung vị và % thay đổi. Kết quả âm (như N7) cũng là kết quả.
- [ ] **Giải mã ảnh theo kích thước cần dùng.** Bitmap chiếm $W \times H \times 4$ byte bất kể tệp JPEG nhỏ cỡ nào. Hãy giải mã thẳng về kích thước đích (`ImageDecoder.setTargetSize`, hoặc `inSampleSize` khi đủ), xoay **sau** khi thu nhỏ, và không khóa giao diện trong lúc xử lý.
- [ ] **Dùng ngưỡng công khai làm KPI** (Android vitals, Nielsen) thay cho mục tiêu tự đặt, và đối chiếu với app cùng loại có số liệu công khai.

### 5.4. Lời kết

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
- [16] Cashew (jameskokoska/Cashew), "Transaction insert lag scales with database size," GitHub issue #1090. [Online]. Available: https://github.com/jameskokoska/Cashew/issues/1090
- [17] Simplifi Community, "Slow Performance after importing years worth of transactions." [Online]. Available: https://community.simplifimoney.com/discussion/comment/20105
- [18] Money Manager Ex forum, "Why the desktop app is so slow." [Online]. Available: https://forum.moneymanagerex.org/viewtopic.php?p=18498
- [19] GnuCash user mailing list, "performance issue on larger accounts," Nov. 2025. [Online]. Available: https://lists.gnucash.org/pipermail/gnucash-user/2025-November/118121.html
- [20] BudgetFlow, "Performance improvements when working with large amounts of data," Featurebase #154. [Online]. Available: https://budgetflow.featurebase.app/p/154-performance-improvements-when-working-with-large-amounts-of-data
- [21] Google, "Frozen frames," Android vitals, Android Developers. [Online]. Available: https://developer.android.com/topic/performance/vitals/frozen
- [22] Google, "ANRs," Android vitals, Android Developers. [Online]. Available: https://developer.android.com/google/play/vitals/anr
- [23] J. Nielsen, "Response Times: The 3 Important Limits," Nielsen Norman Group. [Online]. Available: https://www.nngroup.com/articles/response-times-3-important-limits/
- [24] Federal Reserve Bank of Atlanta, "2024 Survey and Diary of Consumer Payment Choice." [Online]. Available: https://www.atlantafed.org/banking-and-payments/consumer-payments/survey-and-diary-of-consumer-payment-choice/2024-survey-and-diary
