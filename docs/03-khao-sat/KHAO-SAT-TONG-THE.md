# Khảo sát tổng thể: hiệu năng và trải nghiệm người dùng BillLocket (29/11/2026)

Mục đích: làm căn cứ để **cả nhóm (Quân, Hải và bạn) bàn lại phạm vi đề tài**. Tài liệu không bám 4 nhóm kỹ thuật cũ. Cách làm theo đúng khung thầy Cường đã dùng để nhận xét Nhóm 2:

> **Vấn đề người dùng nhìn thấy → nguyên nhân → công cụ đo → kỹ thuật → đo lặp trước/sau, có % và đồ thị**, đặt trong một **bức tranh tổng thể** để thấy nhóm đóng góp ở đâu.

Tài liệu gồm ba nguồn:

1. Các app cùng loại trên thị trường gặp vấn đề gì và sửa ra sao (§2).
2. Ngưỡng chuẩn để biết thế nào là "chậm" (§3).
3. Rà mã BillLocket theo **từng hành trình người dùng**, gồm cả hiệu năng lẫn UX (§4).

Các phát hiện ghi "**(đọc mã)**" là suy ra từ mã nguồn, **chưa đo**. Cần đo trên máy thật trước khi đưa vào báo cáo.

---

## Lưu ý: không làm lại từ đầu

Toàn bộ mã và số đo của 4 nhóm kỹ thuật cũ **được giữ nguyên**. Các trụ A/B/C chỉ là **cách sắp xếp và kể lại** theo hành trình người dùng, kèm một phần bổ sung (Trụ B) có thể làm hoặc không:

| Nhóm cũ | Vào trụ mới | Còn thiếu |
| --- | --- | --- |
| Nhóm 1: Paging 3 + keyset | Trụ A | Đo trên máy thật |
| Nhóm 2: index, FTS4, EQP | Trụ A | Đo trên máy thật |
| Nhóm 3: `distinctUntilChanged`, tổng hợp SQL | Trụ A, và đo "lưu giao dịch" ở Trụ C | Đo trên máy thật, thêm một trace `save_transaction` |
| Nhóm 4: lazy init, R8, Baseline Profile | Trụ C | Đo trên máy thật (Bảng B) |
| *(mới, tùy chọn)* luồng chụp ảnh | Trụ B | Code + đo |

Việc bắt buộc vẫn là **đo trên máy thật**. Trụ B và D chỉ làm thêm nếu nhóm còn thời gian.

## 0. Tóm tắt

1. **Thị trường xác nhận bài toán là có thật.** Cashew (app quản lý chi tiêu mã nguồn mở, ~2.000–13.000 giao dịch) ghi nhận lỗi "thêm giao dịch trễ ~1 giây, tăng theo kích thước dữ liệu". Họ chỉ ra đúng ba nguyên nhân mà BillLocket đã sửa: thiếu index, truy vấn không giới hạn, mọi luồng dữ liệu tính lại sau mỗi lần ghi. Họ vừa sửa ngày 24/11/2026 bằng cách thêm index. Simplifi (Quicken) chậm sau khi người dùng nhập 36.000 giao dịch; nhân viên hỗ trợ khuyên "giới hạn lịch sử". GnuCash và MS Money thì người dùng phải tự lưu trữ bớt các năm cũ. → Phần tối ưu dữ liệu nhóm đã làm có **bằng chứng ngoài thực tế**, không phải bài toán tự đặt ra.
2. **Phát hiện mới, quan trọng nhất: luồng chụp hóa đơn** (thao tác cốt lõi kiểu Locket) có vấn đề bộ nhớ và độ trễ, tương tự vấn đề ảnh Nhóm 2 đã xử lý **(đọc mã)**:
   - Ảnh 12 MP được giải mã **nguyên kích thước** (~46 MB), sau đó xoay thành **bản sao thứ hai**. Đỉnh bộ nhớ khoảng **~90 MB cho một lần chụp**.
   - Nút chụp bị khóa và hiện vòng quay cho tới khi xử lý xong, nên **không chụp liền tay được**.
3. **Phát hiện mới ở màn Bản đồ** **(đọc mã, cần đo)**:
   - Mức zoom được đọc trực tiếp khi dựng giao diện, nên **có thể** dựng lại toàn bộ marker ở mỗi khung hình khi kéo bản đồ.
   - Bản đồ nền (Google Maps) cần mạng, mâu thuẫn với định vị "app offline".
4. **Đề xuất phạm vi mới, gồm 3 trụ, theo hành trình người dùng:**
   - **A. "Dùng nhiều năm vẫn nhanh"**: phần dữ liệu đã làm.
   - **B. "Chụp là xong"**: luồng ảnh, mới.
   - **C. "Mở app và lưu tức thì"**: khởi động và độ trễ khi lưu theo quy mô dữ liệu.
   - Bản đồ là phần tùy chọn.
   - R8 và Baseline Profile hạ xuống phần phụ.

---

## 1. Bức tranh tổng thể: hiệu năng của một app nhật ký chi tiêu offline có ảnh

| Mảng | Người dùng cảm thấy gì | Trong BillLocket | Phạm vi đề xuất |
| --- | --- | --- | --- |
| Khởi động | Mở app phải chờ | Splash → Home chờ truy vấn tháng | **Trụ C** |
| Phản hồi thao tác (độ trễ ghi) | Bấm "Lưu" phải chờ | Ghi DB + FTS + mọi màn hình tính lại | **Trụ C** |
| Dữ liệu lớn dần | App chậm dần theo năm | Tìm kiếm, lịch sử, widget | **Trụ A** (đã làm) |
| Ảnh: chụp, xử lý, bộ nhớ | Chụp xong phải chờ, máy nóng, app bị tắt nền | Chuẩn hóa ảnh khi chụp | **Trụ B** (mới) |
| Dựng hình, cuộn | Giật khi cuộn hoặc kéo | Lịch, danh sách, bản đồ | Đo kiểm chứng; bản đồ tùy chọn |
| Dung lượng lưu trữ | Máy báo đầy | ~1 MB/ảnh (ước tính) | Đo và ghi hạn chế |
| Mạng | — | Offline, trừ bản đồ nền và AI gợi ý | Ngoài phạm vi, nêu rõ lý do |
| Pin | Máy nóng hoặc hao pin | Chưa đo | Ngoài phạm vi |
| Kích thước APK | — | R8 | Phụ. Thầy đã chê đề tài chỉ làm phần này (Nhóm 3) |

---

## 2. Thị trường: các app cùng loại gặp gì và xử lý thế nào

| App | Mô hình | Vấn đề hiệu năng công khai | Cách xử lý | Nguồn |
| --- | --- | --- | --- | --- |
| **Cashew** (Flutter, SQLite qua Drift, mã nguồn mở) | Offline-first, giống BillLocket nhất | Issue #1090: thêm giao dịch trễ "~1 giây+" ở 2.000+ giao dịch, vẫn "lag nặng" ở ~13.000 giao dịch / 62 ví. Ba nguyên nhân: (1) bảng `transactions` **không có index phụ**; (2) truy vấn danh sách `DEFAULT_LIMIT = 100000` kèm 5 JOIN; (3) 62 stream `.watch()` cùng **chạy lại sau mỗi lần ghi**, tổng theo ví chạy lặp từng ví một | Thêm index (bản beta 6.8.3, 24/11/2026). Đề xuất `GROUP BY wallet_fk` thay vòng lặp: 63 ms → ~2–3 ms với covering index. Gói ghi vào một transaction để stream chỉ phát một lần | GitHub issue #1090 |
| **Simplifi** (Quicken) | Có server | Chậm "không dùng được" sau khi nhập ~36.000 giao dịch | Nhân viên khuyên giới hạn lịch sử tải về | Simplifi Community |
| **GnuCash, MS Money, Money Manager Ex** (desktop, SQLite/tệp) | Offline | Chậm với tệp lớn. MMEX mất vài phút để xóa ~1.800 bản ghi | Người dùng tự **lưu trữ bớt các năm cũ** | Diễn đàn GnuCash, MMEX |
| **BudgetFlow** | — | ~5 giây cập nhật số dư cho mỗi giao dịch | Yêu cầu cải tiến khi dữ liệu lớn | Featurebase #154 |
| **Monzo** (ngân hàng) | Online | Gọi mạng trên luồng chính, đơ giao diện | — | Monzo Community |
| **Bluecoins** | Offline-first | Changelog nhấn mạnh "giao dịch giờ lưu tức thì" | Tối ưu tốc độ lưu | bluecoinsapp.com/changelog |
| **Money Lover, MISA MoneyKeeper** | Có đồng bộ | **Không tìm thấy** số liệu công khai về chậm khi dữ liệu lớn | — | — |
| **Locket** | Online | **Không tìm thấy** tài liệu kỹ thuật về nén ảnh hay widget | — | — |

**Năm mẫu lỗi lặp lại** ở các app trên, đối chiếu với BillLocket:

| Mẫu lỗi | Ví dụ thị trường | BillLocket |
| --- | --- | --- |
| Thiếu index, quét cả bảng | Cashew | Đã sửa: index, FTS4, có bằng chứng `EXPLAIN QUERY PLAN` |
| Truy vấn không giới hạn, nạp cả lịch sử | Cashew (`LIMIT 100000`), Simplifi | Đã sửa: keyset + `LIMIT`, Paging 3 |
| Một lần ghi làm mọi màn hình tính lại | Cashew (62 stream) | Đã sửa một phần: `distinctUntilChanged`, truy vấn hẹp theo tháng. **Chưa đo độ trễ lưu theo N** |
| Tính tổng bằng vòng lặp trên ứng dụng | Cashew (lặp từng ví), BudgetFlow | Đã sửa: đẩy tổng hợp xuống SQL |
| "Khuyên người dùng xóa bớt năm cũ" | Simplifi, GnuCash | BillLocket **không cần**: đó là thông điệp của đề tài |

→ Dùng được ngay cho **slide "bức tranh tổng thể"** và câu trả lời khi thầy hỏi "khác gì project cũ". Ngoài việc chạy được, nhóm còn chỉ ra **app thật đang dính đúng lỗi này** và **cách mình làm sâu hơn**: đo theo quy mô, đưa ra bằng chứng EQP, tách đóng góp từng kỹ thuật.

---

## 3. Ngưỡng chuẩn: thế nào là "chậm"

Dùng các ngưỡng này làm KPI, thay cho mục tiêu tự đặt:

| Chỉ số | Ngưỡng | Nguồn |
| --- | --- | --- |
| Khởi động lạnh bị coi là chậm | ≥ 5 s (ấm ≥ 2 s, nóng ≥ 1,5 s) | Android vitals, *App startup time* |
| Ngân sách một khung hình | 16,7 ms ở 60 Hz (8,3 ms ở 120 Hz) | Android vitals, *Slow rendering* |
| Khung hình bị "đơ" | > 700 ms | Android vitals, *Frozen frames* |
| ANR do thao tác | Luồng chính không phản hồi đầu vào trong 5 s | Android vitals, *ANRs* |
| Cảm nhận của người dùng | 0,1 s = tức thì; 1 s = còn liền mạch; 10 s = mất tập trung | Nielsen, *Response Times* |

Với BillLocket, quy ra:
- **Lưu một giao dịch:** ≤ 100 ms để có cảm giác tức thì. Cashew bị chê ở mức ~1 s.
- **Chụp xong, sẵn sàng chụp tiếp:** ≤ 1 s.
- **Tìm kiếm:** kết quả ≤ 1 s sau khi ngừng gõ.

---

## 4. Rà BillLocket theo hành trình người dùng

Ký hiệu trạng thái: ✅ đã tối ưu và đã đo · 🟡 đã làm nhưng chưa đo trên máy thật · 🔴 phát hiện mới, cần tối ưu · ⚪ cần đo để biết có vấn đề không.

### J1. Sáng mở app (khởi động lạnh) 🟡

- **Hiện trạng:** có `installSplashScreen()`. Home gọi `ReportDrawnWhen { !state.isLoading }`, nên TTFD đo được. `AndroidPortableBackup` đã được trì hoãn bằng `dagger.Lazy`.
- **Chưa biết:** TTFD có tăng theo số năm dữ liệu không. Số emulator ở D1 cho thấy riêng phần tối ưu dữ liệu đã giảm TTFD lạnh từ 2.432 xuống 1.735 ms (Bảng 4.7).
- **Việc:** đo TTFD lạnh ở 1k / 10k / 20k / 50k, bản trước và bản sau, trên máy thật.

### J2. Chụp hóa đơn: thao tác cốt lõi 🔴 (đọc mã)

Luồng: `CaptureExperience` → `LifecycleCameraController.takePicture()` lưu JPEG **ở độ phân giải gốc của cảm biến** (không giới hạn độ phân giải) → `CaptureViewModel.normalizeAndAddNow()` → `AndroidMediaStore.normalize()`.

`normalize()` làm 5 bước, trên `Dispatchers.IO`:

1. `decodeBounded()` chỉ thu nhỏ khi cạnh dài lớn hơn **5.120 px** (`PRIMARY_LONG_EDGE * 2`). Vì vậy ảnh 12 MP (4000×3000) được **giải mã nguyên**: 4000 × 3000 × 4 byte ≈ **46 MB**.
2. `orient()` xoay ảnh bằng `Bitmap.createBitmap(..., matrix)`. Ảnh chụp dọc thường mang EXIF 90°, nên bước này tạo **bản sao thứ hai ~46 MB** trong khi bản đầu vẫn còn sống. Đỉnh bộ nhớ khoảng **~90 MB**.
3. `scaleLongEdge(2560)`: thêm ~19 MB.
4. Nén JPEG 88. Nếu vượt 4 MB thì nén lại.
5. Tính SHA-256 toàn tệp (bước `promote()` tính thêm một lần nữa).

**UX:** trong lúc đó `state.isProcessing = true`:
- nút chụp hiện `CircularProgressIndicator` và bị `enabled = false`;
- nút "Tiếp tục" cũng bị khóa.

→ Người dùng **phải chờ mới chụp được tấm tiếp theo**. Điều này ngược với tinh thần "chụp nhanh như Locket".

**Đề xuất kỹ thuật** (tương tự "Image Pipeline" của Nhóm 2, nhưng xử lý ảnh **ngay tại nguồn trên máy** vì không có CDN):
- **(B1)** Giới hạn độ phân giải chụp bằng `ResolutionSelector` cho `ImageCapture`, khoảng 2560 px cạnh dài. Camera ghi tệp nhỏ hơn, bớt được việc giải mã và nén.
- **(B2)** Sửa `decodeBounded()` để chọn `inSampleSize` lớn nhất mà vẫn ≥ 2560 px, thay ngưỡng 5.120 px. Với 12 MP chọn `inSampleSize = 1`, nên cần **giải mã kèm thu nhỏ** bằng `ImageDecoder.setTargetSize` (API 28+). App có `minSdk = 26` nên Android 8.x cần đường dự phòng: kết hợp `inSampleSize` với `inDensity` / `inTargetDensity`, hoặc giữ cách hiện tại.
- **(B3)** Xoay theo EXIF **sau khi đã thu nhỏ**: xoay ảnh 2560 px thay vì ảnh 4000 px.
- **(B4)** **Pipeline không chặn:** hiện ảnh xem trước ngay từ tệp tạm, chuẩn hóa ở nền, cho chụp tấm tiếp theo luôn. Chỉ chặn nút "Lưu" khi ảnh chưa xử lý xong.

**Đo:**
- thời gian từ bấm chụp đến khi sẵn sàng (trace section);
- heap/PSS đỉnh khi chụp liên tiếp 5 tấm (Memory Profiler, `dumpsys meminfo`);
- kích thước tệp đầu ra.

**Demo:** chụp liên tiếp 5 tấm trên hai app "Trước" và "Sau", có đồng hồ trên màn hình. Người xem thấy rõ bằng mắt, giống cách Nhóm 2 demo.

### J3. Lưu giao dịch 🟡 (cần đo theo N, đúng lỗi Cashew)

- **Luồng:** `TransactionEditorViewModel.save()` → `createTransaction` (ghi `transactions`, `transaction_images`, `transaction_search`) → `evaluateBudgetThresholds(monthStart)` → điều hướng sang màn chi tiết.
- Mọi `Flow` của Room theo dõi các bảng này đều chạy lại: Home, lịch, widget, Insights, ngân sách. Nhóm đã giảm phần này bằng truy vấn hẹp theo tháng và `distinctUntilChanged`. Nhưng **chưa ai đo** "bấm Lưu → thấy màn chi tiết" mất bao lâu ở 1k so với 50k.
- **Việc:** thêm trace `save_transaction`, đo bản trước và bản sau theo N. Đây là **KPI có thể so trực tiếp với Cashew**: họ ~1 s ở vài nghìn giao dịch.

### J4. Xem Home tháng, lịch có ảnh ⚪

- Ảnh trong ô lịch và hàng giao dịch dùng `AsyncImage` với kích thước cố định (`Modifier.size(38–56.dp)`, hoặc `fillMaxSize` trong ô). Coil 3 lấy kích thước từ ràng buộc, nên **giải mã theo kích thước ô, không theo ảnh gốc**.
- Cache: RAM 25%, đĩa 512 MB, có `crossfade`.
- `LazyColumn` / `LazyRow` đều có `key`.
- **Việc:**
  - Đo frame P90 khi cuộn ở D2b.
  - Đo `dumpsys meminfo` (Graphics, Native) khi lướt 12 tháng.
  - Bật Debug GPU Overdraw chụp màn Home (5 phút, đối chiếu kỹ thuật của Nhóm 2).
  - Có vấn đề mới sửa; không có thì ghi là "đã kiểm chứng".

### J5. Tìm lại hóa đơn cũ ✅

- FTS4 tìm không dấu, có debounce (`SEARCH_DEBOUNCE_MS`), Paging 3 keyset.
- Bản cũ dùng `String.contains`: không tìm được "tien dien" (không dấu) và quét cả bảng.

### J6. Lướt lịch sử dài ✅

- Keyset + `LIMIT`: thời gian tải trang của bản mới gần như phẳng theo N, so với 90 ms → 5,1 s của bản cũ.

### J7. Bản đồ ảnh 🔴 (đọc mã, cần đo)

| Phát hiện | Vị trí | Tác động có thể |
| --- | --- | --- |
| `mapMarkerZoomTier(cameraPositionState.position.zoom)` đọc trạng thái camera **ngay khi dựng giao diện** | `MapFeature.kt:408` | Mỗi khung hình khi kéo hoặc zoom có thể làm cả khối `GoogleMap { clusters.forEach { Marker(...) } }` dựng lại. Cách sửa chuẩn: `derivedStateOf { mapMarkerZoomTier(...) }` để chỉ dựng lại khi đổi bậc zoom |
| Marker dự phòng vẽ bằng `Canvas` cho **mọi cụm** ngay trong `remember(...)` trên luồng chính | `MapFeature.kt:410` | Đổi bậc zoom hoặc chọn ảnh → vẽ lại hàng loạt bitmap trên luồng chính |
| Gom cụm theo ô cố định 0,01° (~1,1 km), không phụ thuộc mức zoom | `clusterMapPhotos` | Khi zoom xa, nhiều marker chồng lên nhau (UX rối) |
| `MapCluster.id` = nối toàn bộ `imageId` trong cụm | `MapFeature.kt:373` | Khóa dài, cụm lớn thì tốn khi so sánh và làm khóa cache |
| Bản đồ nền Google Maps cần mạng | — | Offline thì chỉ thấy lưới trống. Mâu thuẫn với "offline-first" (UX) |

- **Đo:** Layout Inspector (đếm số lần dựng lại), `FrameTimingMetric` khi kéo bản đồ ở tháng nhiều ảnh.
- Nếu xác nhận được thì đây là ví dụ "dựng lại giao diện dư thừa" của Compose, tương đương React re-render mà Nhóm 2 demo.

### J8. Widget màn hình chính ✅

- H4/H5 đã sửa: `widget.latestFallback` 4,1 s → 0,6 ms ở 50k.

### J9. Recap tháng, Insights ⚪

- Nhiều ảnh và biểu đồ. Một số màn hiện `CircularProgressIndicator` toàn màn hình (`FinancialScreens.kt:946`).
- **UX:** cân nhắc khung xương (skeleton) giữ bố cục thay cho vòng quay.
- **Việc:** đo thời gian mở và frame khi cuộn ở D2b.

### J10. Sao lưu và khôi phục ⚪

- `AndroidPortableBackup` phải xử lý **toàn bộ ảnh**: 6 năm ≈ 12 GB (ước tính).
- **Việc:**
  - Đo thời gian sao lưu và khôi phục ở D2 với ảnh thật (không dùng hard link).
  - Kiểm tra có tiến trình và ước lượng thời gian hiển thị cho người dùng không.

### J11. AI gợi ý hóa đơn ⚪

- Có gọi dịch vụ từ xa (`AiServiceHttpClient` có `connectTimeout` / `readTimeout`), bên cạnh ML Kit chạy trên máy.
- **UX cần đảm bảo:** khi offline, việc lưu không bị chặn chờ AI. Gợi ý đến sau thì không ghi đè số đã nhập. Mã có cờ `amountWasEdited`, cần kiểm thử khi tắt mạng.

### J12. Dung lượng lưu trữ ⚪

- ~1 MB/ảnh (ước tính, chưa đo); khoảng 3.300 ảnh/năm với người ghi kỹ.
- App chưa có màn hiển thị dung lượng đã dùng.
- **Việc:**
  - Đo kích thước thật của 10 ảnh hóa đơn.
  - Đưa vào phần hạn chế và hướng phát triển: thumbnail riêng, nén lại ảnh cũ, cảnh báo dung lượng.

---

## 5. Đối chiếu với 6 kỹ thuật của Nhóm 2

Bảng này cho thấy nhóm đã xét **đủ chiều rộng** (thầy yêu cầu điều này ở Nhóm 3), không bỏ sót mảng giao diện:

| Kỹ thuật của Nhóm 2 (React Native) | Tương đương ở BillLocket (Compose, offline) | Trạng thái |
| --- | --- | --- |
| Làm phẳng layout, `getItemLayout`, windowing FlatList | `LazyColumn` có sẵn windowing; mọi danh sách đã có `key` | Kiểm chứng bằng frame P90 (J4) |
| Giảm GPU overdraw | Debug GPU Overdraw trên Home, Lịch, Recap | Chưa đo (J4), 5 phút |
| Image pipeline (Cloudinary resize) | **Chuẩn hóa ảnh khi chụp** (không có CDN, xử lý tại máy) | 🔴 Trụ B (J2) |
| `React.memo`, Context splitting (re-render dư thừa) | Strong skipping của Compose; `derivedStateOf` ở Bản đồ; Room `Flow` phát lại khi ghi | Map 🔴 (J7); `Flow` 🟡 (J3) |
| Caching và prefetch ảnh | Coil cache RAM 25% + đĩa 512 MB | Có sẵn; đo hit rate nếu cần |
| Debounce tìm kiếm | Đã có, kèm FTS + Paging | ✅ |
| *(Nhóm 2 không có)* Dữ liệu tăng theo năm | Index, FTS, keyset, tổng hợp SQL | ✅ Trụ A: **điểm khác biệt chính** |

---

## 6. Đề xuất phạm vi mới để nhóm bàn

| Trụ | Câu chuyện người dùng | Kỹ thuật | KPI (theo §3) | Demo |
| --- | --- | --- | --- | --- |
| **A. Dùng nhiều năm vẫn nhanh** (đã làm) | Tìm hóa đơn cũ, lướt lịch sử, widget | Index, FTS4 không dấu, keyset + Paging 3, tổng hợp SQL, `distinctUntilChanged` | Tìm kiếm ≤ 1 s; trang ≤ 16 ms, không tăng theo N | Gõ "tien dien" ở 20k giao dịch |
| **B. Chụp là xong** (mới) | Chụp liên tiếp nhiều hóa đơn | B1–B4 (§4, J2) | Bấm chụp → sẵn sàng ≤ 1 s; đỉnh bộ nhớ giảm | Chụp 5 tấm liên tiếp, đồng hồ trên màn hình |
| **C. Mở app và lưu tức thì** | Mở app buổi sáng, ghi ly cà phê | Trì hoãn khởi tạo, truy vấn Home hẹp; đo `save_transaction` theo N; R8 và Baseline Profile là **phần phụ có đo** | TTFD lạnh < 5 s và không tăng theo N; lưu ≤ 100 ms | Ghi 1 giao dịch ở 20k giao dịch, đối chiếu Cashew ~1 s |
| *D. Bản đồ mượt (tùy chọn)* | Kéo, zoom bản đồ tháng nhiều ảnh | `derivedStateOf`, vẽ marker ngoài luồng chính, gom cụm theo zoom | Frame P90 khi kéo ≤ 16,7 ms | Kéo bản đồ, bật hiển thị số lần dựng lại |

**Ngoài phạm vi, có lý do:**
- mạng (app offline);
- pin;
- kích thước APK (thầy đã chê ở Nhóm 3);
- tối ưu dung lượng ảnh (chỉ đo và đề xuất);
- bản đồ nền offline (ghi là hạn chế).

**Khối lượng ước tính** cho phần mới:
- Trụ B: B1–B4 ~1–2 ngày code, cộng đo.
- Đo J3: ~nửa ngày.
- Trụ D: ~1 ngày nếu làm.

Cách chia việc cho 3 người, nhưng ai cũng phải hiểu cả ba trụ (thầy hỏi bất kỳ ai):
- một người lo Trụ B;
- một người lo Trụ C cùng phần đo máy thật;
- một người lo Trụ A, báo cáo và slide.

---

## 7. Những điều chưa chắc, phải xác minh trước khi đưa vào báo cáo

1. Đỉnh bộ nhớ ~90 MB khi chụp là **tính từ mã**. Cần đo bằng Memory Profiler trên máy thật. Kết quả phụ thuộc độ phân giải cảm biến, và việc CameraX ghi EXIF hay xoay sẵn pixel.
2. Việc dựng lại marker theo từng khung hình ở Bản đồ là **nghi vấn**. Phải đếm bằng Layout Inspector. `maps-compose` có thể tự giới hạn phần này.
3. ~1 MB/ảnh là **ước tính**.
4. Không tìm được số liệu công khai về hiệu năng của Money Lover, MISA và Locket. Không được nói "các app Việt Nam bị chậm".

## 8. Câu hỏi để bàn với Quân và Hải

1. Có thêm **Trụ B (chụp ảnh)** không? Đây là phần dễ demo nhất và sát tinh thần app nhất, nhưng phải sửa mã luồng chụp.
2. Trụ D (bản đồ) làm hay để hướng phát triển?
3. Máy Android thật nào dùng để đo? Nên chọn máy tầm trung hoặc thấp để thấy rõ vấn đề bộ nhớ.
4. Có đồng ý hạ R8 và Baseline Profile xuống phần phụ không?
5. Chia người theo 3 trụ như §6?

---

## Nguồn

- Cashew issue #1090, *Transaction insert lag scales with database size*: https://github.com/jameskokoska/Cashew/issues/1090
- Simplifi Community, *Slow Performance after importing years worth of transactions*: https://community.simplifimoney.com/discussion/comment/20105
- Money Manager Ex forum, *Why the desktop app is so slow*: https://forum.moneymanagerex.org/viewtopic.php?p=18498
- GnuCash user list, *performance issue on larger accounts*: https://lists.gnucash.org/pipermail/gnucash-user/2025-November/118121.html
- BudgetFlow, *Performance improvements when working with large amounts of data*: https://budgetflow.featurebase.app/p/154-performance-improvements-when-working-with-large-amounts-of-data
- Monzo Community, *Slow app*: https://community.monzo.com/t/slow-app/83380
- Bluecoins changelog: https://www.bluecoinsapp.com/changelog/
- Android vitals, *Slow rendering*: https://developer.android.com/topic/performance/vitals/render
- Android vitals, *Frozen frames*: https://developer.android.com/topic/performance/vitals/frozen
- Android vitals, *App startup time*: https://developer.android.com/topic/performance/vitals/launch-time
- Android vitals, *ANRs*: https://developer.android.com/google/play/vitals/anr
- Jakob Nielsen, *Response Times: The 3 Important Limits*: https://www.nngroup.com/articles/response-times-3-important-limits/
