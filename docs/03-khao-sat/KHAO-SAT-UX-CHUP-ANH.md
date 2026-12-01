# Khảo sát tối ưu trải nghiệm người dùng khi chụp hóa đơn — BillLocket

Mục đích: làm cơ sở cho chủ đề báo cáo **"Tối ưu trải nghiệm người dùng khi chụp hóa đơn"** của BillLocket (Android, Kotlin/Compose, CameraX, Room, offline-first). Nội dung giữ cùng văn phong với [KHAO-SAT-TONG-THE.md](KHAO-SAT-TONG-THE.md) và bám khung giảng viên yêu cầu: **Vấn đề – Công cụ đo – Kỳ vọng**, có so sánh trước/sau bằng số đo thực tế.

## Hiện trạng BillLocket (đã xác nhận trong mã và đo sơ bộ)

- **Luồng chụp bị chặn tuần tự** (`CaptureExperience.kt`, `CaptureViewModel.kt`, `AndroidMediaStore.kt`): bấm chụp → `isProcessing = true` → khóa nút chụp (hiện `CircularProgressIndicator`), nút "Chọn ảnh" và nút "Tiếp tục" cho tới khi CameraX ghi xong file tạm **và** `normalize()` chạy xong (giải mã ảnh 16 MP nguyên kích thước vì chỉ giảm mẫu khi cạnh dài > 5.120 px, xoay EXIF tạo bản sao bitmap thứ hai, thu nhỏ về 2.560 px, nén JPEG 88, tính SHA-256). Trên máy thật **realme RMX3370** (Snapdragon 870, 8 GB, Android 13, ColorOS CN), bước chuẩn hóa tốn **~370–420 ms** mỗi tấm và đỉnh native heap tăng **+96 MB** (theo [BAN-GIAO.md](../05-ban-giao/BAN-GIAO.md), `capture-normalize.csv` ghi trung vị ~418 ms và +96 MB; nhánh thử `perf/tt-capture` với B2+B3 giảm còn ~297 ms và +76 MB, chưa gộp).
- **Gắn vị trí hay thất bại trong nhà trên ROM Trung Quốc** (`ImageLocationFeature.kt`, `CaptureViewModel.kt`): khi bật tự gắn vị trí, app làm nóng bằng `LocationManager` (không dùng Play Services), chạy song song `fused` / `gps` / `network` trong cửa sổ **12 s**. Fix mới chỉ nhận khi tuổi **≤ 30 s** và sai số **≤ 500 m**; cache `last-known` chỉ nhận khi tuổi **≤ 10 phút** và sai số **≤ 100 m**. Nếu thất bại, kết quả lỗi bị nhớ **30 s** và không thử lại; ảnh hiển thị *"Chưa có vị trí · Có thể thêm sau"*. Trên RMX3370 (ColorOS CN, trong nhà), ảnh thường không có vị trí.

---

## 1. Các app cùng loại xử lý chụp hóa đơn và ảnh thế nào

Bảng dưới khảo sát 7 app (kèm ghi chú 2 app chi tiêu tham chiếu) trên 4 khía cạnh. Mục **(Nguồn)** lấy từ tài liệu chính thức; mục **(Quan sát/Suy luận)** là nhận định từ hành vi phổ biến, không có tài liệu kỹ thuật công bố số đo.

| App | Chụp liên tiếp có bị chặn? | Xử lý ảnh: nền hay chặn UI? | Gắn vị trí (EXIF / lúc chụp / sau) | Hiển thị trạng thái & số liệu công khai |
| --- | --- | --- | --- | --- |
| **Expensify (SmartScan)** [1] | **Không chặn.** Hỗ trợ chế độ chụp liên tiếp nhiều hóa đơn (rapid-fire / multi-scan) (Nguồn [1]). | Đưa ảnh vào hàng đợi, chạy OCR/SmartScan ở nền (và đồng bộ lại khi có mạng) (Nguồn [1]). | Không công bố gắn tọa độ GPS theo từng ảnh; tên địa điểm rút ra từ nội dung hóa đơn (Quan sát/Suy luận). | Hiện nhãn trạng thái *Scanning...* rồi tự điền dữ liệu khi xong (Nguồn [1]). Độ trễ shot-to-shot: **không công bố**. |
| **Zoho Expense (Autoscan)** [2] | Cho chụp hoặc tải nhiều hóa đơn vào hộp thư chờ, không bắt chờ OCR xong mới làm việc khác (Nguồn [2]). | Xử lý OCR Autoscan bất đồng bộ ở nền sau khi ảnh đã ghi nhận (Nguồn [2]). | Vị trí gắn ở mức giao dịch/công tác hoặc quãng đường (mileage), không chặn màn chụp để đợi GPS (Nguồn [2], Suy luận). | Hiện trạng thái rõ: *Scan in progress* → *Processed* / *Unreadable* (Nguồn [2]). Độ trễ: **không công bố**. |
| **Microsoft Lens** *(ngừng từ 02–03/2026, chuyển sang OneDrive Scan)* [3] | Chụp từng trang rồi bấm **Add New (+)** để chụp trang tiếp trong cùng phiên; người dùng có thể sắp xếp lại thứ tự (Nguồn [3]). | Ảnh xem trước dựng nhanh để chỉnh khung; bước gộp PDF và lưu sang OneDrive/OneNote đẩy về cuối phiên (Nguồn [3], Quan sát). | Tập trung quét tài liệu, không gắn GPS bắt buộc (Quan sát/Suy luận). | Hiện bộ đếm số trang và nút xem lại ở góc màn hình (Nguồn [3]). Độ trễ: **không công bố**. |
| **Adobe Scan** [4] | **Không chặn phiên nhiều trang.** Hỗ trợ tự động nhận mép và chụp liên tiếp (Auto-capture) hoặc bấm *Keep scanning* (Nguồn [4]). | Chụp xong gom thành danh sách trang; đóng gói PDF và chạy OCR diễn ra ở nền sau khi bấm *Save PDF* (Nguồn [4]). | Không bắt buộc gắn vị trí khi quét (Quan sát/Suy luận). | Hiện ảnh thu nhỏ kèm bộ đếm trang góc dưới phải; tiến trình OCR/tải lên hiện ở danh sách tệp (Nguồn [4]). Độ trễ: **không công bố**. |
| **Google Camera / Pixel Camera** [5] | **Gần như không chặn.** Dùng bộ đệm vòng (Zero-Shutter Lag) lấy sẵn khung hình ngay khi bấm (Nguồn [5]). | Ghép khung HDR+, khử nhiễu và nén ảnh nặng đẩy sang hàng đợi nền (DSP/ISP), giải phóng kính ngắm ngay (Nguồn [5]). | Đọc tọa độ lúc bấm chụp và ghi vào thẻ EXIF của file ảnh đầu ra khi tùy chọn lưu vị trí bật (Quan sát/Suy luận từ hành vi camera Android). | Vòng tròn nhỏ trên ảnh thu nhỏ báo đang xử lý nền; người dùng vẫn chụp tiếp được (Quan sát). Độ trễ: **không công bố** con số cố định theo từng máy. |
| **Snapchat & Instagram Camera** [6][7] | Giữ `CameraCaptureSession` luôn mở (warm), ưu tiên độ trễ mở màn hình và bấm chụp thấp trên Android qua Camera2/CameraX Extensions (Nguồn [6][7]). | Xem trước tức thì; nén, áp hiệu ứng nặng hoặc đăng tải chạy ở nền để người dùng tiếp tục thao tác (Quan sát/Suy luận). | Gắn địa điểm tùy chọn (sticker/tag) **sau khi chụp** ở màn chỉnh sửa, không chờ GPS lúc bấm (Quan sát). | Không khóa màn trập bằng hộp thoại chờ; báo trạng thái tải lên gọn ở góc trên (Quan sát). Độ trễ: **không công bố**. |
| **Locket Widget** [8] *(cùng nhóm UX chụp nhanh với BillLocket)* | Chụp 1 ảnh trực tiếp để gửi ngay, không tải từ thư viện (Nguồn [8]). Không thiết kế để chụp hàng loạt 5–10 hóa đơn (Quan sát). | Nén và gửi ảnh qua mạng sau khi người dùng xác nhận gửi (Quan sát/Suy luận). | Không công bố cơ chế gắn GPS; trọng tâm là ảnh nhanh kèm chú thích (Quan sát/Suy luận). | Chụp xong chuyển ngay sang khung xem trước và gửi (Quan sát). Số liệu hiệu năng: **không công bố**. |

*Ghi chú tham chiếu thêm:* **Cashew** [9] và **Money Lover** (có quét hóa đơn AI ở màn thêm giao dịch) **không công bố** số liệu độ trễ chụp ảnh hay cơ chế gắn vị trí trong tài liệu kỹ thuật công khai.

**Bài học rút ra cho BillLocket:**
1. Mọi app chụp hóa đơn/tài liệu tốt (Expensify, Zoho, Adobe Scan) đều **tách thời điểm bấm chụp khỏi bước xử lý nặng** (chuẩn hóa, nén, OCR).
2. Camera Android nhanh (Pixel Camera, Snapchat) giữ phiên camera ấm, cho phản hồi tức thì và **đẩy việc nặng sang hàng đợi nền**.
3. Không app nào khóa thao tác chụp chỉ để chờ GPS; vị trí được gắn mềm ở nền hoặc để người dùng chọn/xác nhận sau.

---

## 2. Cơ sở lý thuyết và ngưỡng chuẩn

### 2.1. Ngưỡng cảm nhận thời gian và phản hồi giao diện

| Khái niệm / Ngưỡng | Giá trị chuẩn | Ý nghĩa với luồng chụp BillLocket | Nguồn |
| --- | --- | --- | --- |
| **Nielsen — Phản hồi tức thì** | **≤ 0,1 s (100 ms)** | Người dùng thấy hệ thống phản ứng trực tiếp (nháy màn trập, rung nhẹ, hiện ô ảnh mới). | [10] |
| **Doherty Threshold** | **≤ 400 ms** | Dưới 400 ms, người dùng giữ được nhịp làm việc liên tục. BillLocket hiện riêng `normalize()` đã **370–420 ms** (chưa tính CameraX ghi đĩa) nên chạm/vượt ngưỡng này. | [11] |
| **Nielsen — Giữ mạch suy nghĩ** | **≤ 1 s** | Nếu vượt 1 s mà nút chụp vẫn khóa, người dùng thấy khựng rõ khi chụp nhiều hóa đơn. | [10] |
| **Nielsen — Mất tập trung** | **≥ 10 s** | Cửa sổ chờ vị trí **12 s** vượt mốc 10 s: nếu không báo trạng thái mềm ở nền, người dùng sẽ tưởng app bị treo. | [10] |
| **Android vitals — Khung hình & ANR** | Ngân sách khung: **16,7 ms** (60 Hz) / **8,3 ms** (120 Hz); **Frozen frame > 700 ms**; **ANR ≥ 5 s** | Luồng chính không được chạy giải mã/nén ảnh hay gọi `LocationManager` đồng bộ; mọi bước nặng phải ở nền. | [12][13][14] |

### 2.2. Shutter lag, shot-to-shot latency, Optimistic UI và chỉ báo tiến trình

- **Shutter lag** là khoảng thời gian từ lúc ngón tay chạm nút chụp đến đúng khoảnh khắc cảm biến chốt khung hình [18]. **Shot-to-shot latency** là khoảng thời gian từ lúc bấm chụp tấm thứ $i$ đến lúc người dùng bấm chụp được tấm thứ $i+1$. Với hóa đơn đứng yên trên bàn, điều gây khó chịu nhất cho người dùng BillLocket là **shot-to-shot latency** bị kéo dài vì UI bị khóa chờ `normalize()`.
- **Optimistic UI (giao diện lạc quan):** theo kiến trúc offline-first và nguyên lý phản hồi dưới ngưỡng Doherty [11][32], ngay khi camera chốt xong ảnh tạm, UI thêm ngay ô ảnh vào dải nháp (dùng ảnh xem trước hoặc khung chờ nhẹ) và mở lại nút chụp, giả định chuẩn hóa sẽ thành công; nếu lỗi mới gỡ ô ảnh và báo người dùng.
- **Skeleton / Progress indicator:** theo nghiên cứu của Nielsen Norman Group [15][16], vòng quay toàn cục khóa thao tác tạo cảm giác chờ lâu và thụ động; chỉ báo tiến trình nhỏ gắn trực tiếp trên từng phần tử (ví dụ vòng tròn nhỏ ở góc thumbnail đang xử lý) giúp người dùng biết hệ thống đang chạy mà không gián đoạn việc chụp tiếp.

### 2.3. Chuẩn kỹ thuật Android cho CameraX, xử lý ảnh và vị trí

- **CameraX `ImageCapture.takePicture` [17][18]:**
  - `OnImageSavedCallback` ghi trực tiếp ra file/MediaStore (dễ dùng, an toàn bộ nhớ, phù hợp khi cần lưu tạm rồi xử lý nền; hỗ trợ gắn tọa độ vào EXIF qua `ImageCapture.Metadata.setLocation()` [33], hiện BillLocket chưa dùng).
  - `OnImageCapturedCallback` trả `ImageProxy` trong RAM (giảm một lần ghi đĩa tạm, nhưng bắt buộc gọi `image.close()` nhanh kẻo nghẽn đường ống camera).
  - `CAPTURE_MODE_MINIMIZE_LATENCY` (mặc định của `ImageCapture`) tối ưu tốc độ chụp thay vì ghép đa khung; `CAPTURE_MODE_ZERO_SHUTTER_LAG` (từ CameraX 1.2) dùng bộ đệm vòng giảm shutter lag nhưng phụ thuộc phần cứng (`isZslSupported()`) và bị tắt khi dùng flash [18].
  - `ResolutionSelector` [19] cho phép giới hạn độ phân giải ảnh chụp ngay từ camera (ví dụ mục tiêu cạnh dài ~2.560 px thay vì cảm biến 16 MP), giảm dữ liệu ghi đĩa và thời gian giải mã.
- **Giải mã ảnh và xử lý nền:**
  - `ImageDecoder.setTargetSize(w, h)` (API 28+) [20] giải mã kèm thu nhỏ trong một bước thay vì nạp bitmap 16 MP nguyên gốc rồi mới `createScaledBitmap`, giúp hạ đỉnh native heap (nhánh `perf/tt-capture` đã chứng minh giảm +96 MB → +76 MB). Trên Android 8 (API 26–27) giữ đường dự phòng `BitmapFactory` với `inSampleSize`.
  - **Coroutine nền** (`Dispatchers.IO` / `Default`) [21] phù hợp cho tác vụ gắn trực tiếp với màn chụp đang mở (chuẩn hóa ảnh ngay trong phiên nháp, độ trễ vài trăm ms). **WorkManager (`CoroutineWorker`)** [22][23] phù hợp cho việc cần đảm bảo chạy xong kể cả khi người dùng thoát app (ví dụ chuẩn hóa/dọn file sau khi đã lưu nháp hoặc đối soát bộ nhớ).
- **Hướng dẫn chính thức Android về vị trí:**
  - Trên máy có Google Play Services, Google khuyến nghị `FusedLocationProviderClient` [24][25]: dùng `getLastLocation()` để lấy nhanh vị trí đệm (ít tốn pin, có thể cũ hoặc `null`) và `getCurrentLocation()` để lấy một fix mới tự tắt sau khi xong thay cho vòng lặp `requestLocationUpdates()`.
  - Trên máy không có Play Services (hoặc mã chỉ dùng framework AOSP), dùng `LocationManagerCompat.getCurrentLocation()` [26] và `LocationManager.FUSED_PROVIDER` (từ Android 12 / API 31) [27] thay cho `requestLocationUpdates()` bản cũ.
  - **Approximate vs Precise (Android 12+ / API 31+)** [28]: khi xin `ACCESS_FINE_LOCATION` phải xin kèm `ACCESS_COARSE_LOCATION`; người dùng có thể chỉ cấp vị trí **gần đúng** (sai số cỡ vài trăm mét đến vài km). App phải hoạt động bình thường với quyền gần đúng; `Location.getAccuracy()` trả về bán kính sai số ngang ở mức tin cậy 68% [29].

---

## 3. Bài toán vị trí trên máy ROM Trung Quốc (không/hạn chế GMS) và trong nhà

### 3.1. Vì sao GPS không ra fix trong nhà và Network Provider phụ thuộc gì

- **Suy hao tín hiệu GPS/GNSS trong nhà:** theo GPS.gov [30], GPS trên điện thoại đạt sai số trung bình khoảng 4,9 m khi **ngoài trời thoáng**, nhưng bị suy giảm mạnh trong nhà, dưới mái bê tông hoặc giữa nhà cao tầng vì tín hiệu vệ tinh xuống mặt đất rất yếu và cần đường nhìn thẳng (line-of-sight). Vật liệu xây dựng làm suy hao tín hiệu và gây phản xạ đa đường (multipath), khiến máy không đủ vệ tinh để chốt tọa độ trong cửa sổ 12 s.
- **Phụ thuộc của Network Location Provider (NLP):** trong nhà, Android dựa vào định vị mạng (quét SSID Wi-Fi và mã trạm BTS) thông qua dịch vụ NLP hệ thống [24]. Trên máy quốc tế, Google Play Services cung cấp cả `FusedLocationProviderClient` lẫn cơ sở dữ liệu Wi-Fi/BTS toàn cầu. Trên **ROM Trung Quốc** (như ColorOS bản nội địa trên RMX3370), GMS bị gỡ hoặc hạn chế nền; ROM dùng dịch vụ NLP nội địa (Baidu/AMap/OEM) vốn thiếu độ phủ Wi-Fi tại Việt Nam hoặc không trả kết quả cho app bên thứ ba [31]. Khi cả GPS trong nhà lẫn NLP đều im lặng, `LocationManager` chạy hết 12 s rồi trả rỗng.
- **Ba điểm nghẽn do chính cấu hình BillLocket hiện tại:**
  1. Cache `last-known` đòi **≤ 10 phút** và **≤ 100 m** (`ImageLocationFeature.kt:58–59`), quá chặt với người dùng vừa vào quán ăn/siêu thị hơn 10 phút trước.
  2. Fix mới đòi **≤ 30 s** và **≤ 500 m** (`ImageLocationFeature.kt:60–61`), loại bỏ cả fix gần đúng (`ACCESS_COARSE_LOCATION`) hoặc fix BTS trong nhà.
  3. Thất bại bị nhớ **30 s** (`CaptureViewModel.kt:277–281`), khiến các lần chụp tiếp theo trong 30 s đó không thử lấy lại dù điều kiện tín hiệu thay đổi.

### 3.2. Các chiến lược thực tế phù hợp cho app chi tiêu offline-first

| Chiến lược | Cách hoạt động | Đánh đổi cần minh bạch |
| --- | --- | --- |
| **1. Nới tầng dự phòng `last-known` kèm nhãn "Ước tính"** | Giữ tầng ưu tiên (fix mới ≤ 500 m, cache ≤ 10 phút & ≤ 100 m). Nếu hết cửa sổ vẫn không có, lấy `last-known` gần nhất (ví dụ ≤ 60 phút, ≤ 1.500 m) và đánh dấu nguồn là *ước tính*. | Tọa độ có thể lệch nếu người dùng vừa di chuyển xa; bù lại phải hiện rõ nhãn "Vị trí ước tính · Chạm để sửa". |
| **2. Tái sử dụng một fix cho cả phiên chụp** | Chụp 5 tờ hóa đơn ở cùng một cửa hàng thì chỉ cần 1 fix hợp lệ trong suốt phiên `CaptureScreen` (ví dụ giữ 5–10 phút thay vì 30 s). | Tiết kiệm pin, tấm 2–5 có vị trí ngay (0 ms) thay vì đợi lại. |
| **3. Gắn vị trí trễ sau khi chụp (deferred attachment)** | Tiếp tục chờ/cập nhật vị trí cả khi người dùng đã bấm "Tiếp tục" sang màn soạn giao dịch; tự điền nếu người dùng chưa chọn tay. | Không bao giờ chặn luồng chụp; tăng cơ hội có fix khi người dùng đi ra gần cửa thanh toán. |
| **4. Bỏ khóa thất bại 30 s + nút thử lại** | Không cache kết quả `Failure` 30 s; cho chạm trực tiếp vào dòng *"Chưa có vị trí"* để thử lại ngay hoặc mở bản đồ chọn nhanh. | Tránh bị "kẹt lỗi" giả tạo khi người dùng vừa di chuyển ra chỗ thoáng. |
| **5. Dùng vị trí xác nhận gần đây của chính người dùng** | Gợi ý nhanh 1 chạm theo vị trí giao dịch trước đó trong ngày (hoàn toàn offline, không cần mạng hay GMS). | Chính xác cao khi chi tiêu nhiều lần cùng khu vực (trường học, văn phòng, siêu thị). |

---

## 4. Đề xuất KPI đo được cho BillLocket

Mọi ngưỡng mục tiêu dưới đây neo theo chuẩn ở §2. Những ô chưa đo ghi rõ **"chưa đo"** để tránh suy diễn.

| Nhóm KPI | Định nghĩa cụ thể | Hiện trạng BillLocket (RMX3370) | Cách đo lặp (≥ 7 lần, lấy trung vị & P90) | Ngưỡng mục tiêu (kèm nguồn) |
| --- | --- | --- | --- | --- |
| **(a) Shot-to-shot latency** | Thời gian từ lúc bấm nút chụp tấm $i$ đến lúc bấm được tấm $i+1$ (và tổng thời gian chụp liên tiếp 5 tấm). | **Chưa đo đủ end-to-end**; riêng `normalize()` tốn **~370–420 ms** (ảnh 16 MP). | `PerfTrace` + log mốc `ACTION_DOWN` nút chụp → thời điểm nút bật lại (`enabled=true`); hiển thị toast tổng 5 tấm trên màn demo. | **≤ 400 ms/tấm** (Doherty [11]), tốt nhất **≤ 1 s** trên mọi máy tầm trung (Nielsen [10]); chụp 5 tấm **≤ 3 s**. |
| **(b) Thời gian khóa UI** | Khoảng thời gian nút chụp, "Chọn ảnh" và "Tiếp tục" bị `isProcessing = true`. | Khóa suốt `takePicture` + `normalize()` (**> 400 ms**, chưa đo phần `takePicture`). | Ghi cặp mốc thời gian bật/tắt `isProcessing` trong `CaptureViewModel` ra `PerfCounters` / logcat và toast. | Khóa nút chụp **≤ 100–250 ms** (chỉ lúc CameraX chốt khung, Nielsen [10]); nút "Chọn ảnh" không bị khóa bởi chuẩn hóa nền. |
| **(c) Tỉ lệ ảnh có vị trí & thời gian gắn vị trí** | (c1) % ảnh tự gắn được vị trí sau 20 lần chụp (10 trong nhà + 10 ngoài trời); (c2) thời gian từ bấm chụp đến lúc trạng thái chuyển sang `Attached`. | **Chưa đo định lượng**; quan sát trong nhà trên ColorOS CN thường thất bại (0% nếu không có cache ≤ 10 phút). | Log kết quả `CaptureLocationStatus` (`Attached` / `Estimated` / `Unavailable`) và độ trễ gắn vị trí (`t_attached - t_shutter`) ra CSV/logcat. | Ngoài trời **≥ 90%**, trong nhà (có tầng dự phòng ước tính) **≥ 70%**; thời gian gắn khi đã làm nóng **≤ 1 s** (Nielsen [10]), không bao giờ chặn chụp. |
| **(d) Đỉnh bộ nhớ native heap** | Mức tăng đỉnh `Debug.getNativeHeapAllocatedSize()` khi chuẩn hóa 1 tấm và khi chụp liên tiếp 5 tấm. | **+96 MB** cho 1 tấm 16 MP (nhánh `perf/tt-capture` B2+B3: **+76 MB**). | `PerfMemory.measureNative("capture.normalize")` kết hợp `adb shell dumpsys meminfo` (Native Heap + Graphics) khi chụp 5 tấm. | **≤ 50 MB** tăng thêm mỗi tấm (khi kết hợp `ResolutionSelector` + `ImageDecoder`); không tăng tuyến tính theo số tấm chụp liên tiếp (hàng đợi tuần tự 1–2 ảnh). |

---

## 5. Danh sách kỹ thuật đề xuất cho BillLocket (xếp theo ưu tiên)

Xếp hạng theo tỉ số **Tác động UX / Công sức** (P1 làm trước). Mỗi kỹ thuật bên dưới trình bày theo khung **Vấn đề – Công cụ – Kỳ vọng**.

| Ưu tiên | Mã | Kỹ thuật | Tác động UX | Công sức |
| --- | --- | --- | --- | --- |
| **P1** | B4 | Pipeline chụp không chặn + xem trước lạc quan (hàng đợi coroutine nền) | Rất cao | Vừa |
| **P2** | B1–B3 | `ResolutionSelector` + `CAPTURE_MODE_MINIMIZE_LATENCY` + `ImageDecoder.setTargetSize` & xoay sau thu nhỏ | Cao | Thấp–Vừa |
| **P3** | L1–L3 | Chiến lược vị trí đa tầng cho ROM CN / trong nhà (bỏ nhớ lỗi 30 s, tái dùng theo phiên, dự phòng "Ước tính", gắn trễ) | Cao | Thấp |
| **P4** | UX1 | Phản hồi chạm < 100 ms, badge tiến trình theo từng ảnh, bỏ băm SHA-256 lặp | Trung bình | Rất thấp |
| **P5** | L4 | `LocationManagerCompat.getCurrentLocation()` + tùy chọn `FusedLocationProviderClient` khi có GMS | Trung bình | Vừa |
| **P6** | M1 | Mở rộng tùy chọn: `WorkManager` cho xử lý bền bỉ & đánh giá Zero-Shutter Lag (ZSL) | Thấp–Vừa | Vừa |

### P1. Pipeline chụp không chặn + xem trước lạc quan (B4) — *Tác động: Rất cao · Công sức: Vừa*
- **Vấn đề:** `CaptureViewModel` giữ `isProcessing = true` cho tới khi `normalize()` hoàn tất (~370–420 ms + thời gian ghi đĩa), khóa nút chụp, "Chọn ảnh" và "Tiếp tục" khiến người dùng không thể chụp liền tay nhiều hóa đơn.
- **Công cụ:** `PerfTrace` đo shot-to-shot và thời gian khóa nút chụp; toast thời gian chụp liên tiếp 5 tấm; `dumpsys meminfo` theo dõi đỉnh RAM khi hàng đợi chạy nền.
- **Kỳ vọng:** Ngay khi CameraX báo `onImageSaved`, thêm ảnh tạm vào `LocketDraftStrip` kèm badge đang xử lý nhỏ, mở khóa nút chụp ngay và đưa `normalize()` vào hàng đợi coroutine nền (giới hạn song song 1–2 tác vụ để không vọt RAM). Chỉ giữ nút "Lưu" ở màn sau chờ nếu còn ảnh chưa chuẩn hóa xong. Thời gian khóa nút chụp giảm xuống chỉ còn phần CameraX chốt khung (kỳ vọng tổng chụp 5 tấm giảm rõ bằng mắt thường, shot-to-shot tiến về ≤ 400 ms).

### P2. Thu nhỏ sớm từ cảm biến (`ResolutionSelector` B1 + `CAPTURE_MODE_MINIMIZE_LATENCY`) kết hợp `ImageDecoder.setTargetSize` & xoay sau thu nhỏ (B2+B3) — *Tác động: Cao · Công sức: Thấp–Vừa*
- **Vấn đề:** CameraX đang chụp ở độ phân giải tối đa của cảm biến (16 MP), sau đó `AndroidMediaStore` giải mã nguyên kích thước rồi mới xoay và thu nhỏ về 2.560 px, gây tốn ~418 ms và đỉnh +96 MB native heap.
- **Công cụ:** `PerfMemory.measureNative("capture.normalize")`, `capture-normalize.csv` (lặp 7 lần sau 2 lần làm nóng trên RMX3370), kiểm tra dung lượng file tạm và ảnh đầu ra.
- **Kỳ vọng:** Giữ B2+B3 đã thử trên `perf/tt-capture` (~418 → ~297 ms, +96 → +76 MB) và bổ sung `ResolutionSelector` chọn độ phân giải gần 2.560 px + `CAPTURE_MODE_MINIMIZE_LATENCY` [18][19]. Giảm thêm dung lượng file tạm CameraX ghi đĩa, hạ đỉnh native heap xuống **≤ 50 MB** và rút ngắn thời gian chuẩn hóa nền.

### P3. Chiến lược vị trí đa tầng chịu lỗi cho máy ROM CN và trong nhà (L1–L3) — *Tác động: Cao · Công sức: Thấp*
- **Vấn đề:** Trên RMX3370 (ColorOS CN, trong nhà), GPS không chốt được trong 12 s, NLP không trả dữ liệu, cache đòi ≤ 10 phút & ≤ 100 m và thất bại bị nhớ 30 s, nên đa số ảnh hóa đơn rơi vào *"Chưa có vị trí"*.
- **Công cụ:** Bộ đo 20 lần chụp (10 trong nhà + 10 ngoài trời) ghi log `CaptureLocationStatus`, độ tuổi/sai số fix và thời gian gắn vị trí.
- **Kỳ vọng:** (1) Bỏ nhớ lỗi 30 s và cho bấm dòng trạng thái để thử lại; (2) Dùng chung fix hợp lệ trong suốt phiên chụp; (3) Thêm tầng dự phòng `last-known` nới lỏng (tuổi ≤ 60 phút, sai số ≤ 1.500 m) kèm trạng thái riêng *"Vị trí ước tính · Chạm để sửa"* và cho phép gắn trễ khi đã sang màn soạn giao dịch. Nâng tỉ lệ ảnh có vị trí trong nhà từ gần 0% lên **≥ 70%** mà vẫn trung thực với người dùng về độ chính xác.

### P4. Tối ưu phản hồi tức thì và bỏ tính SHA-256 thừa (UX1) — *Tác động: Trung bình · Công sức: Rất thấp*
- **Vấn đề:** Người dùng chỉ thấy vòng quay chặn trên nút chụp mà không biết ảnh nào đang xử lý; `AndroidMediaStore` tính SHA-256 hai lần cho cùng một file (ở `normalize()` và lại ở `promote()`).
- **Công cụ:** `PerfTrace` cho `normalize()` và `promote()`; kiểm tra khung hình bằng Layout Inspector / GPU Profile Rendering.
- **Kỳ vọng:** Phản hồi thị giác/rung khi bấm nút < 100 ms (Nielsen [10]); hiển thị vòng tròn tiến trình nhỏ trên góc từng thumbnail đang chuẩn hóa thay vì khóa nút chụp; bỏ bước băm lại không cần thiết giúp giảm I/O đĩa khi lưu nhiều ảnh.

### P5. Chuẩn hóa gọi vị trí với `LocationManagerCompat.getCurrentLocation()` và nhánh tùy chọn Play Services (L4) — *Tác động: Trung bình · Công sức: Vừa*
- **Vấn đề:** `AndroidDeviceLocationPort` đang dùng `requestLocationUpdates` (đã deprecated ở các API mới) với nhiều listener thủ công, đồng thời trên máy quốc tế có GMS lại bỏ qua `FusedLocationProviderClient` [24].
- **Công cụ:** Đo thời gian chốt fix đầu tiên (TTFF) và tỉ lệ thành công trên cả máy ROM CN (không GMS) lẫn máy/emulator có GMS.
- **Kỳ vọng:** Dùng `FusedLocationProviderClient.getCurrentLocation()` khi máy có Play Services khả dụng, tự động rơi về `LocationManagerCompat.getCurrentLocation()` [26] trên ROM không GMS; giảm mã tự quản lý listener và cải thiện độ ổn định định vị trong nhà trên máy quốc tế.

### P6. Mở rộng tùy chọn: `WorkManager` cho dọn/chuẩn hóa bền bỉ & đánh giá Zero-Shutter Lag (ZSL) — *Tác động: Thấp–Vừa · Công sức: Vừa*
- **Vấn đề:** Nếu người dùng thoát app đột ngột khi hàng đợi chuẩn hóa nền chưa xong, coroutine theo `viewModelScope` sẽ bị hủy. Ngoài ra có thể cân nhắc ZSL để giảm shutter lag.
- **Công cụ:** Kiểm thử vòng đời (tắt màn hình / thoát app ngay sau chụp) và kiểm tra `cameraInfo.isZslSupported()` trên máy thật.
- **Kỳ vọng:** Dùng `WorkManager` (`CoroutineWorker`) [22] nếu cần đảm bảo xử lý sau khi rời màn hình; với ZSL, chỉ bật có điều kiện khi phần cứng hỗ trợ và tắt flash [18], ghi nhận trung thực nếu máy đo không hỗ trợ.

---

## 6. Gợi ý kịch bản demo trước/sau trên sân khấu (≤ 1 phút 30)

Giữ đúng cấu trúc hai app cài song song (**BillLocket Trước** bên trái, **BillLocket Sau** bên phải) và công tắc **"Hiện thời gian bằng toast"** như [KICH-BAN-DEMO.md](../02-thuyet-trinh/KICH-BAN-DEMO.md). Chuẩn bị sẵn **5 tờ hóa đơn** xếp cạnh nhau trên bàn để thao tác lặp giống nhau.

- **0:00 – 0:15 · Câu mở (Vấn đề – Công cụ – Kỳ vọng):**
  - *"Vấn đề: khi chụp liên tiếp nhiều hóa đơn, bản Trước khóa nút chụp để chờ giải mã ảnh 16 MP và xoay nén xong mới cho chụp tiếp (~418 ms, đỉnh +96 MB), còn trong phòng học thì ảnh thường không có vị trí. Công cụ: hai bản cài song song có toast đo tổng thời gian chụp 5 tấm và ảnh chụp Memory Profiler. Kỳ vọng: bản Sau chụp liền tay 5 tấm không bị khựng và gắn vị trí ước tính ngay."*
- **0:15 – 0:45 · Chạy trên "BillLocket Trước":**
  1. Mở màn chụp (đã bật tự gắn vị trí), bấm chụp liên tiếp **5 tờ hóa đơn** nhanh nhất có thể.
  2. Khán giả thấy nút chụp hiện vòng quay và bị khóa sau từng tấm; thao tác bị ngắt nhịp rõ rệt.
  3. Đọc **toast thời gian** hiện ở cuối tấm 5 (ví dụ: `Chụp 5 ảnh (CŨ): … ms · khóa nút trung bình … ms`) và chỉ vào dòng trạng thái vị trí *"Chưa có vị trí · Có thể thêm sau"*.
- **0:45 – 1:15 · Chạy trên "BillLocket Sau":**
  1. Mở màn chụp trên bản Sau, bấm chụp liên tiếp đúng **5 tờ hóa đơn** đó.
  2. Khán giả thấy ảnh tạm xuất hiện ngay ở dải dưới kèm vòng tiến trình nhỏ ở góc ảnh, nút chụp mở lại gần như tức thì để bấm tấm tiếp theo.
  3. Đọc **toast thời gian** (ví dụ: `Chụp 5 ảnh (TỐI ƯU): … ms · khóa nút trung bình … ms`) và chỉ vào badge vị trí (đã gắn trong phiên hoặc *"Vị trí ước tính"*).
- **1:15 – 1:30 · Chốt số và phương án dự phòng:**
  - Chiếu nhanh 1 slide/ảnh so sánh **Memory Profiler** (đỉnh native heap trước/sau) và bảng % cải thiện đo lặp 7 lần trên RMX3370.
  - *Lưu ý trung thực & dự phòng:* Chỉ đọc số thật trên toast sau khi hoàn tất bản Sau; nếu phòng học chiếu màn hình bị trễ hoặc mất tín hiệu hoàn toàn, chuyển ngay sang video quay màn hình trên chính máy demo.

---

## Nguồn

1. Expensify Help, *Create an expense (SmartScan & multi-receipt capture)*: https://help.expensify.com/articles/new-expensify/expenses-and-payments/Create-an-expense
2. Zoho Expense Help, *Autoscan Receipts*: https://www.zoho.com/expense/help/expenses/autoscan-receipts/
3. Microsoft Support, *Microsoft Lens for Android*: https://support.microsoft.com/en-us/office/microsoft-lens-for-android-ec124207-0049-4201-afaf-b5874a8e6f2b
4. Adobe Scan on Google Play (mô tả tính năng chụp nhiều trang và OCR tự động): https://play.google.com/store/apps/details?id=com.adobe.scan.android
5. Google Research Blog, *HDR+: Low Light and High Dynamic Range photography in the Google Camera App*: https://research.google/blog/hdr-low-light-and-high-dynamic-range-photography-in-the-google-camera-app/
6. Android Developers Blog, *Snapchat integrated new camera features faster with Camera2 Extensions API*: https://android-developers.googleblog.com/2023/11/snapchat-integrated-new-camera-features-faster-with-camera2-extensions-api.html
7. Android Developers Blog, *Instagram on Android: Low light photos*: https://android-developers.googleblog.com/2024/12/instagram-on-android-low-light-photos.html
8. Locket Widget on Google Play: https://play.google.com/store/apps/details?id=com.locket.Locket
9. Cashew (mã nguồn mở trên GitHub): https://github.com/jameskokoska/Cashew
10. Jakob Nielsen (NN/g), *Response Times: The 3 Important Limits*: https://www.nngroup.com/articles/response-times-3-important-limits/
11. Laws of UX, *Doherty Threshold* (trích Doherty & Thadani, IBM 1982): https://lawsofux.com/doherty-threshold/
12. Android vitals, *Slow rendering*: https://developer.android.com/topic/performance/vitals/render
13. Android vitals, *Frozen frames*: https://developer.android.com/topic/performance/vitals/frozen
14. Android vitals, *ANRs*: https://developer.android.com/topic/performance/vitals/anr
15. Nielsen Norman Group, *Skeleton Screens 101*: https://www.nngroup.com/articles/skeleton-screens/
16. Nielsen Norman Group, *Progress Indicators Make a Slow System Less Insufferable*: https://www.nngroup.com/articles/progress-indicators/
17. Android Developers, *Capture an image with CameraX*: https://developer.android.com/media/camera/camerax/take-photo
18. Android API Reference, *ImageCapture* (`CAPTURE_MODE_MINIMIZE_LATENCY`, `CAPTURE_MODE_ZERO_SHUTTER_LAG`): https://developer.android.com/reference/androidx/camera/core/ImageCapture
19. Android API Reference, *ResolutionSelector*: https://developer.android.com/reference/androidx/camera/core/resolutionselector/ResolutionSelector
20. Android API Reference, *ImageDecoder* (`setTargetSize`): https://developer.android.com/reference/android/graphics/ImageDecoder
21. Android Developers, *Kotlin coroutines on Android*: https://developer.android.com/kotlin/coroutines
22. Android Developers, *Schedule tasks with WorkManager*: https://developer.android.com/topic/libraries/architecture/workmanager
23. Android Developers, *Threading in CoroutineWorker*: https://developer.android.com/topic/libraries/architecture/workmanager/advanced/coroutineworker
24. Android Developers, *Get the last known location & Retrieve current location*: https://developer.android.com/develop/sensors-and-location/location/retrieve-current
25. Google Play Services API Reference, *FusedLocationProviderClient*: https://developers.google.com/android/reference/com/google/android/gms/location/FusedLocationProviderClient
26. Android API Reference, *LocationManagerCompat* (`getCurrentLocation`): https://developer.android.com/reference/androidx/core/location/LocationManagerCompat
27. Android API Reference, *LocationManager* (`FUSED_PROVIDER`, `NETWORK_PROVIDER`): https://developer.android.com/reference/android/location/LocationManager
28. Android Developers, *Request location permissions (Approximate vs Precise, Android 12+)*: https://developer.android.com/develop/sensors-and-location/location/permissions
29. Android API Reference, *Location* (`getAccuracy()` mức tin cậy 68%): https://developer.android.com/reference/android/location/Location
30. GPS.gov, *GPS Accuracy*: https://www.gps.gov/gps-accuracy
31. microG GmsCore (tài liệu triển khai lớp thay thế GMS và Network Location Provider cho thiết bị không có Play Services): https://github.com/microg/GmsCore
32. Android Developers, *Build an offline-first app (cập nhật cục bộ lạc quan trước khi xử lý/đồng bộ nền)*: https://developer.android.com/topic/architecture/data-layer/offline-first
33. Android API Reference, *ImageCapture.Metadata* (`setLocation`): https://developer.android.com/reference/androidx/camera/core/ImageCapture.Metadata
