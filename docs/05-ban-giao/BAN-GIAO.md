# Bàn giao: hoàn thiện đề tài Tối ưu hiệu năng BillLocket

> Phần mới của đợt tối ưu 2 (để review riêng): [BAN-GIAO-DOT-2.md](BAN-GIAO-DOT-2.md).

> **Đọc file này trước tiên.** Dành cho cả thành viên nhóm lẫn AI agent của từng người.
> Cập nhật: 01/12/2026. Ngày báo cáo: **thứ 6, 04/12/2026**. Lớp L03, GV **ThS. Lê Bá Cường**.

---

## 0. Tóm tắt 1 phút

- **Đề tài:** khảo sát và tối ưu hiệu năng app chi tiêu offline-first BillLocket khi lịch sử dữ liệu tăng theo năm (1k → 50k giao dịch có ảnh) và khi chụp nhiều hóa đơn liên tiếp.
- **Cách trình bày (đã chốt):** chia theo **việc người dùng làm**, không chia theo tên kỹ thuật. Cách này làm theo góp ý của thầy cho Nhóm 2: "vẽ bức tranh tổng thể trước, có bộ test, đo lặp, có % và đồ thị".
  1. **Dùng app nhiều năm vẫn nhanh**: keyset + Paging 3, index, FTS4 tiếng Việt không dấu, `EXPLAIN QUERY PLAN`, đẩy tổng hợp xuống SQL, `distinctUntilChanged`.
  2. **Mở app và bấm Lưu không phải chờ**: R8 (kỹ thuật chính có số), khởi tạo trì hoãn, đo độ trễ khi lưu.
  3. **Tối ưu trải nghiệm chụp hóa đơn (đã gộp)**: mở khóa nút chụp ở `onCaptureStarted`, chuẩn hóa ảnh 16 MP chạy nền kèm giải mã gần kích thước đích và xoay sau (B2+B3), gắn vị trí theo phiên chụp có thử lại và gắn bù. Kèm theo là một **lỗi chức năng** đã sửa (hộp thoại mất vị trí + chip "Vị trí bật/tắt"); đây là sửa lỗi, không tính là tối ưu, và đã bỏ khỏi báo cáo `BAO-CAO-V2`.
- **Đợt tối ưu 2 (§2.5):** code xong, đã review chéo và **đã đo trên RMX3370** (01/12/2026): sáu case chụp, bấm Lưu khi có widget, khởi động lạnh.
- **Số đo máy thật đợt 1 đã có đủ:** realme RMX3370, Snapdragon 870, 8 GB, Android 13, ColorOS bản Trung Quốc.
- **Tài liệu và sản phẩm đã cập nhật số đợt 2:**
  - `BAO-CAO.md` / `.docx` / `.pdf` (45 trang; mục 3.3.5–3.3.6, 3.4.5–3.4.6, Bảng 4.9, 5.1);
  - slide `BillLocket-TUPMDD.pptx` (17 trang, 3 slide đợt 2);
  - kịch bản demo theo cách một app, công tắc CŨ/MỚI;
  - 64 câu hỏi vấn đáp.
- **Còn thiếu:**
  - số nhóm, họ tên và MSSV (rồi sinh lại Word/PDF/slide);
  - cài app demo, đặt widget, tập dượt (xem §7).

## 1. Nhánh Git

| Nhánh trên GitHub (`git@github.com:suThyyy/BillLocket.git`) | Nội dung | Trạng thái |
|---|---|---|
| `perf/ttpm-hoan-thien` | **Nhánh chính của đề tài**: toàn bộ code tối ưu (gồm cả trải nghiệm chụp hóa đơn), công cụ đo, số liệu, báo cáo, slide | Đầy đủ, mọi thứ ở đây |
| `suThyyy/inspect-mobile-optimization-repo` (local) | Đợt tối ưu 2 và tài liệu đợt 2, đi trước `perf/ttpm-hoan-thien` | **Chưa push** |
| `perf/tt-capture` | Bản sửa luồng chuẩn hóa ảnh khi chụp (B2+B3) | **Đã gộp** vào nhánh chính cùng pipeline chụp không chặn và vị trí theo phiên (`a38ab70`) |

Lấy về để đọc:

```bash
git fetch origin
git switch -c ttpm origin/perf/ttpm-hoan-thien
```

**Không push lên `main`.** Muốn sửa thì tạo nhánh riêng từ `perf/ttpm-hoan-thien` rồi mở pull request vào nhánh đó.

## 2. Đã làm gì, kèm số chính

Số **máy thật** là trung vị. Số **emulator** chỉ để tham khảo. Mọi số đều lấy từ file trong `docs/assets/perf/`.

### 2.1. Dùng app nhiều năm vẫn nhanh

Đo trên máy thật (`real-rmx3370/s8-repository-timing.csv`), trung vị 7 lần sau 2 lần làm nóng, bản debug. Đơn vị ms.

| Thao tác | 1k (1 năm) | 10k (3 năm) | 20k (6 năm) | 50k (~15 năm) |
|---|---|---|---|---|
| Mở lịch sử, cũ → mới | 86 → 27 | 474 → 30 | 1.144 → 21 | **4.981 → 34** |
| Tìm từ không có, cũ → FTS4 | 74 → 22 | 445 → 19 | 1.145 → 18 | **6.540 → 31** |
| Widget ảnh mới nhất, cũ → mới | 31 → 1,6 | 319 → 0,2 | 853 → 1,5 | **5.618 → 1,1** |
| **Bấm Lưu rồi Home + widget tính lại**, cũ → mới | 164 → 82 | 859 → 52 | 2.035 → 44 | **12.229 → 94** |

- Bản cũ chậm dần theo **số năm lịch sử**, vì nạp cả bảng rồi lọc bằng Kotlin. Bản mới gần như phẳng.
- Bản thân thao tác ghi không chậm đi. Thứ chậm dần là **phần tính lại sau khi ghi**: Room phát lại cả bảng, Home và widget nạp lại toàn bộ.
- Đây đúng là mẫu lỗi của Cashew (issue #1090, ~1 s mỗi lần thêm giao dịch ở vài nghìn giao dịch).
- Bộ dữ liệu giữ mật độ **~280 giao dịch/tháng** (người ghi chép kỹ), chỉ tăng số năm. Riêng 1k là người dùng phổ thông trong 12 tháng.

### 2.2. Mở app và bấm Lưu

Khởi động lạnh ở 20k giao dịch, đo bằng `am start -W` và log "Fully drawn". 10 lần, bỏ lần đầu, nên n = 9. Số liệu trong `real-rmx3370/startup-*.csv`.

| Cấu hình | TTID (ms) | TTFD (ms, min–max) |
|---|---|---|
| A0 Trước | 243 | 598 (546–643) |
| A1 + tối ưu dữ liệu | 252 | 606 (545–669): **không đổi** |
| **A2a + R8** | **206** | **448 (407–483): −26%** |
| A2 + R8 + khởi tạo trì hoãn | 211 | 452: không khác biệt đo được |
| A3 + Baseline Profile | 217 | 448: **ColorOS không áp dụng profile** |

- **R8 là kỹ thuật làm app mở nhanh hơn.** Đây là câu trả lời cho câu thầy hỏi Nhóm 3: AGP mặc định `isMinifyEnabled=false`, bật R8 thì app nhanh hơn, không chỉ nhỏ dung lượng.
- Tối ưu dữ liệu không đổi khởi động, vì Home chỉ đọc một tháng. Kết quả âm này được ghi trung thực trong báo cáo.

### 2.3. Tối ưu trải nghiệm chụp hóa đơn (đã gộp, commit `a38ab70`)

Đo ngày 01/12/2026 trên RMX3370 (Android 13, ColorOS, bản `benchmark`), công tắc **"Chụp ảnh" CŨ/MỚI** (`PerfFlags.captureOptimized`) trên cùng APK. Ảnh 16 MP (4608×3456). Số liệu trong `real-rmx3370/capture-ux-old/new.csv` và `capture-late-location-old/new.log`.

| Chỉ số | Chế độ CŨ | Chế độ MỚI | Thay đổi |
|---|---|---|---|
| Chụp→sẵn sàng (mở lại nút chụp), trung vị (min–max) | 1.300 ms (1.225–1.338, n = 10) | **455 ms** (434–492, n = 15) | **≈ −65%** |
| Bấm 5 lần cách 300 ms | 2/5 tấm (5/5 lượt) | **3/5 tấm** (5/5 lượt) | +1 tấm/lượt |
| Chuẩn hóa ảnh 16 MP (chạy nền ở MỚI) | 364 ms (339–404) | **250 ms** (219–278) | **≈ −31%** |
| Bộ nhớ native đỉnh tăng thêm | +96 MB | **+76 MB** (76–81) | **≈ −21%** |
| Vị trí đến muộn (tắt vị trí, chụp 2 tấm, 8 s sau bật lại) | 0/2 ảnh (bỏ cuộc ngay) | **2/2 ảnh** gắn bù sau 25,7–27,8 s | Tự gắn bù (≈ 15 s sau bật lại) |

- **Lỗi chức năng (không tính là tối ưu, không có trong `BAO-CAO-V2`):** chạm ra ngoài hộp thoại hỏi vị trí (hoặc chọn "Không, vẫn chụp") trước đây lưu TẮT vĩnh viễn và màn chụp không có chỗ bật lại → mọi ảnh "Chưa có vị trí". Đã sửa (`DismissLocationConsent` + chip **"Vị trí bật/tắt"** trên màn chụp). Sau sửa, ở điều kiện thường (trong nhà, Wi-Fi), cả CŨ và MỚI gắn vị trí **100%**.
- **Chế độ MỚI:** mở khóa nút chụp ở `onCaptureStarted`, ghi file và chuẩn hóa ảnh chạy nền tuần tự qua `normalizeMutex` (ô chờ trên dải ảnh), nút "Tiếp tục" đợi xử lý xong; gộp B2+B3 (`ImageDecoder.setTargetSize` + xoay sau thu nhỏ); giữ vị trí phiên 5 phút (đợt 2 rút còn 45 s), thử lại nền 8×3 s và gắn bù cho ảnh chờ.
- Phần còn lại **~455 ms** là thời gian CameraX tới `onCaptureStarted` (lấy nét/đo sáng); đợt 2 không bật `CAPTURE_MODE_ZERO_SHUTTER_LAG` (hướng phát triển).
- **Review chéo code chụp ảnh (đợt 1):** 10 lỗi biên (tắt vị trí khi đang lấy, vượt 10 ảnh khi chọn ảnh lúc đang xử lý, bấm "Tiếp tục" hai lần, hủy khi ảnh đang chụp, ghi đè bản nháp…). Đã sửa cả 10, thêm test hồi quy trong `CaptureOptimizedFlowTest`, rồi đo lại: các số ở bảng trên là số của bản đã sửa.

### 2.4. Kết quả emulator (đo trước đó)

`page(all,50)` ở 50k: 5.120,86 → 8,47 ms. Widget ở 50k: 4.133,20 → 0,58 ms. Tìm kiếm ở 50k: 5.135,65 (cũ) / 42,19 (LIKE) / 7,19 (FTS) ms. N7 (subquery ảnh đại diện) chỉ thêm 1,25–4,00 ms, nên quyết định không tạo bảng tính sẵn. Số khởi động trên emulator không đáng tin, chỉ được 2/5 lần hợp lệ.

### 2.5. Đợt tối ưu 2

Đo ngày 01/12/2026, RMX3370, bản `benchmark`, trung vị. Nguồn số duy nhất: [KET-QUA.md](../assets/perf/rmx3370-dot2/KET-QUA.md) (kèm "Ghi chú trung thực"). Review: [REVIEW-toi-uu-dot-2.md](../03-khao-sat/REVIEW-toi-uu-dot-2.md).

| Case | Công tắc (extra adb) | Script đo (`tools/`) | CŨ → MỚI |
|---|---|---|---|
| 1. Chụp liền 10 ảnh | "Chụp ảnh" (`capture`) | `perf-capture-ux.ps1 -TargetPhotos 10` | Bấm xong 15.572 → 6.094 ms; xử lý xong → 6.692 ms |
| 2. GPS yếu | "Vị trí khi chụp" (`location`) | `perf-location-indoor.ps1 -NetworkAccuracy 150` | Ảnh có vị trí sau 11.546 → 650 ms |
| 3. Đổi chỗ | "Vị trí khi chụp" | `perf-location-move.ps1` | Đúng nơi 0/2 → 2/2 |
| 4. Vị trí gần đúng | "Vị trí khi chụp" | `perf-location-coarse.ps1` | Có vị trí 0/3 → 3/3 |
| 5. Tắt rồi bật định vị | "Vị trí khi chụp" | `perf-capture-late-location.ps1` | Có vị trí 0/2 → 2/2 |
| 6. Mở màn chụp | "Chụp ảnh" | `perf-camera-open.ps1` | Bind 2 → 1; thời gian 695 → 668 ms (−4%) |
| Bấm Lưu (2 widget) | "Bấm Lưu" (`save`) | `perf-save-adb.sh` (Git Bash) | 265 → 32 ms |
| Khởi động lạnh | "Khởi động" (`deferredStartup`) | `perf-startup-amstart.ps1 -SkipSeed` | TTID 206 → 205; TTFD 363 → 342 ms; db.onOpen 24 → 1 ms |
| Sửa lỗi (đổi camera khi đang chụp, OOM, rò số đo) | Không có | — | Áp dụng cả hai chế độ |

- **"Vị trí khi chụp: CŨ"** là hành vi **trước cả đợt chụp 1**, không phải bản đợt 1.
- Lần đo đầu phát hiện thêm hai chỗ, đã sửa trước khi đo số trên: ảnh sau khi đổi chỗ nhận kết quả kiểm chứng cũ (`0c118b0`) và chọn độ phân giải theo cạnh ngắn ≥ 2560 (`141271b`).
- Review chéo ghi 4 mục trung bình, 8 mục thấp; các commit sửa nằm trước merge `8086a97`. Còn giới hạn đã biết: `promote()` chỉ so kích thước tệp (T5); gỡ `WorkManagerInitializer` đổi cả đường CŨ (T1).
- `perf-save.ps1` **còn chập chờn**, dùng `perf-save-adb.sh`.

## 3. Thứ tự đọc

**Mọi người (khoảng 30 phút):**
1. File này.
2. `docs/03-khao-sat/GOP-Y-GIANG-VIEN.md`: thầy đã chấm Nhóm 2, 8, 3 thế nào.
3. `docs/01-bao-cao/BAO-CAO.pdf`: bản nộp (sinh lại từ `BAO-CAO.md`).
4. `docs/02-thuyet-trinh/HOI-DAP-VAN-DAP.md`: **64 câu, ai cũng phải trả lời được hết**. Thầy hỏi bất kỳ ai và chấm chung cả nhóm.

**Người trình bày:** `docs/02-thuyet-trinh/BillLocket-TUPMDD.pptx` (17 slide, xem phần notes) và `docs/02-thuyet-trinh/KICH-BAN-DEMO.md`.

**Muốn hiểu sâu, hoặc agent review:**
- `docs/03-khao-sat/KHAO-SAT-TONG-THE.md`: khảo sát thị trường, ngưỡng Android vitals, 12 hành trình người dùng.
- `docs/03-khao-sat/KHAO-SAT-UX-CHUP-ANH.md`: khảo sát các app chụp hóa đơn/camera, ngưỡng Doherty/Nielsen, bài toán định vị trong nhà.
- `docs/03-khao-sat/KHAO-SAT-KICH-BAN-DU-LIEU.md`: vì sao chọn mật độ 280 giao dịch/tháng; thiết kế demo hai app (phương án cũ; demo hiện dùng một app).
- `docs/04-do-luong/HUONG-DAN-DO.md`: cách đo lại.
- `docs/assets/perf/real-rmx3370/README.txt`: cách đo từng file số liệu trên máy thật.
- Kế hoạch gốc `docs/04-do-luong/21-PERFORMANCE-MEASUREMENT-PLAN.md` (nhật ký và kế hoạch trung gian đã dọn khỏi worktree, xem lịch sử git nếu cần).

**Mã tối ưu chính, để đọc khi bị hỏi "sửa ở đâu":**

| Việc | File |
|---|---|
| SQL động + keyset `page()` | `app/src/main/java/com/billlocket/app/data/repository/TransactionRepositoryImpl.kt`, `TransactionPageQuery.kt` |
| Paging 3 keyset | `.../data/repository/TransactionPagingSource.kt`, `.../feature/transaction/search/TransactionSearchViewModel.kt` |
| FTS4 không dấu | `.../data/local/SearchText.kt`, `.../data/local/dao/Daos.kt` |
| Bật/tắt từng kỹ thuật để so sánh | `.../perf/PerfFlags.kt`, `app/src/perf/java/.../perf/PerfControlActivity.kt` |
| Khởi tạo trì hoãn | `.../MainApplication.kt` (`dagger.Lazy<AndroidPortableBackup>`) |
| R8 | `app/build.gradle.kts`, `app/proguard-rules.pro` |
| Trải nghiệm chụp hóa đơn & gắn vị trí (đã gộp) | `.../feature/capture/CaptureExperience.kt`, `CaptureViewModel.kt`, `.../media/AndroidMediaStore.kt`, `.../media/DecodeSizing.kt` |
| Vị trí: đua nguồn, chọn fix, ngưỡng sửa | `.../feature/location/LocationRace.kt`, `ImageLocationFeature.kt` |
| Bấm Lưu chạy nền | `.../domain/usecase/WidgetRefreshScheduler.kt`, `FinancialUseCases.kt`, `.../di/AppModule.kt` |
| Khởi động đợt 2 | `.../data/local/DatabaseInitializer.kt`, `.../media/MediaReconciliationWorker.kt`, `AndroidManifest.xml` |
| Đo lường | `.../perf/PerfTrace.kt`, `PerfCounters.kt`, `PerfMemory.kt`; `app/src/androidTest/.../perf/*Test.kt` |

## 4. Bản đồ thư mục

```
docs/
  README.md                     mục lục 1 trang (đọc gì trước, vai trò từng thư mục)
  01-bao-cao/
    BAO-CAO.md / .docx / .pdf   báo cáo (md là nguồn; docx/pdf sinh từ md)
    hinh/                       hình/đồ thị dùng trong báo cáo/slide (sinh bằng tools/report-docx/charts.py)
  02-thuyet-trinh/
    BillLocket-TUPMDD.pptx      slide 17 trang (sinh từ tools/slides)
    KICH-BAN-DEMO.md            demo một app, công tắc CŨ/MỚI (bản 5 và 3 phút)
    HOI-DAP-VAN-DAP.md          64 câu vấn đáp + bảng tick
  03-khao-sat/                  khảo sát thị trường, UX, dữ liệu, edge cases & góp ý giảng viên
  04-do-luong/                  HUONG-DAN-DO.md, kế hoạch đo gốc, README dữ liệu
  05-ban-giao/BAN-GIAO.md       file này
  06-ky-thuat/                  tài liệu kiến trúc, đặc tả và ADR gốc của app
  assets/perf/
    real-rmx3370/               số đo MÁY THẬT đợt 1 (S8 theo N, khởi động, chụp ảnh & vị trí) + README.txt
    rmx3370-dot2/               số đo MÁY THẬT đợt 2 + KET-QUA.md
    final-emulator-api34/, o4-emulator-api37/ ...   số đo emulator
tools/
  report-docx/   build.js (md → docx), finalize.ps1 (Word cập nhật mục lục + PDF), charts.py
  slides/        build_slides.py + data.json (mọi con số trên slide), render.ps1
  perf-s8-device.sh         đo truy vấn trên máy (mỗi N một tiến trình)
  perf-startup-amstart.ps1  đo khởi động lạnh bằng am start -W
  perf-capture-ux.ps1       đo chụp liên tiếp, chụp đủ 10 ảnh
  perf-camera-open.ps1      đo mở màn chụp tới khung ngắm
  perf-location-*.ps1       GPS yếu (indoor), đổi chỗ (move), gần đúng (coarse); common = hàm dùng chung
  perf-capture-late-location.ps1  đo tình huống tắt/bật định vị
  perf-save-adb.sh          đo bấm Lưu khi có widget (Git Bash, script ổn định)
  perf-save.ps1             bản PowerShell, còn chập chờn
  perf-run-macro.ps1, perf-run-real-short.ps1   Macrobenchmark (chạy được trên emulator/máy không phải ColorOS)
```

## 5. Hướng dẫn sử dụng

Môi trường Windows: JDK 17, Android SDK, Node.js, Python có `pillow matplotlib python-pptx pymupdf`, và Microsoft Word, PowerPoint.

```powershell
$env:JAVA_HOME='C:\Program Files\Java\jdk-17'; $env:ANDROID_HOME="$env:LOCALAPPDATA\Android\Sdk"
```

### 5.1. Sinh lại báo cáo Word/PDF sau khi sửa `BAO-CAO.md`

Sửa nội dung ở **`BAO-CAO.md`**, không sửa thẳng file .docx, vì lần sinh sau sẽ ghi đè.

```powershell
cd tools\report-docx; npm install
python charts.py ..\..                      # nếu số liệu/đồ thị đổi
node build.js ..\..\docs\01-bao-cao\BAO-CAO.md raw.docx arch.png logo.png
.\finalize.ps1 -In "$PWD\raw.docx" -OutDocx "$PWD\..\..\docs\01-bao-cao\BAO-CAO.docx" -OutPdf "$PWD\..\..\docs\01-bao-cao\BAO-CAO.pdf"
```

Trước khi chạy `finalize.ps1`, **đóng file BAO-CAO.docx trong Word**: script điều khiển Word qua COM.

### 5.2. Sinh lại slide

Mọi con số và tên nằm trong `tools/slides/data.json`.

```powershell
python tools\slides\build_slides.py
powershell -File tools\slides\render.ps1    # xuất PNG từng slide để soát lỗi
```

### 5.3. Đo lại trên máy thật

Chi tiết ở `HUONG-DAN-DO.md` và `real-rmx3370/README.txt`.

```powershell
# Truy vấn theo N (S8):
.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest   # rồi adb install -r cả 2 APK
adb push tools\perf-s8-device.sh /data/local/tmp/
adb shell "nohup sh /data/local/tmp/perf-s8-device.sh > /sdcard/Download/s8-run.txt 2>&1 &"
adb pull /sdcard/Download/s8

# Khởi động lạnh: build benchmark không R8 (-PperfNoMinify=true) và có R8, rồi:
.\tools\perf-startup-amstart.ps1 -Name A0-truoc -Apk <nominify.apk> -Flags off -Deferred false
.\tools\perf-startup-amstart.ps1 -Name A2a-chi-r8 -Apk <app-benchmark.apk> -Flags on -Deferred false

# Đợt 2: cùng APK benchmark, mỗi lệnh chạy cả old và new.
# Số đã đo nằm ở rmx3370-dot2; đo lại thì đặt thư mục khác để không ghi đè (xem HUONG-DAN-DO.md §11).
$o = 'rmx3370-dot2-lan2'
New-Item -ItemType Directory -Force "docs\assets\perf\$o"
.\tools\perf-capture-ux.ps1 -Mode old -Rounds 3 -TargetPhotos 10 -GapMs 300 -OutRoot $o
.\tools\perf-camera-open.ps1 -Mode old -Rounds 10 -OutRoot $o
.\tools\perf-location-indoor.ps1 -Mode old -Rounds 3 -NetworkAccuracy 150 -OutRoot $o
.\tools\perf-location-move.ps1 -Mode old -Rounds 2 -OutRoot $o
.\tools\perf-location-coarse.ps1 -Mode old -OutRoot $o
.\tools\perf-capture-late-location.ps1 -Mode old -OutRoot $o
.\tools\perf-startup-amstart.ps1 -Mode old -SkipSeed -Runs 10 -OutRoot $o
# Bấm Lưu: chạy trong Git Bash, đặt 2 widget trước
#   bash tools/perf-save-adb.sh old 7 docs/assets/perf/rmx3370-dot2-lan2/save-old.csv
```

**Lưu ý với máy realme/OPPO (ColorOS), học từ lần đo này:**
- Cài **gói mới** qua USB sẽ bị hỏi xác nhận, phải nhập mã khóa màn hình. Bật *Tùy chọn nhà phát triển → Tắt giám sát quyền* để cài đè không bị hỏi. **Đo xong thì tắt lại.**
- Android 13 và OplusHansManager **đóng băng tiến trình nền**, nên test chạy nền bị treo ở 0% CPU. `perf-s8-device.sh` giữ app ở tiền cảnh để tránh việc này. Macrobenchmark không chạy được trên ROM này.
- ColorOS chặn `cmd package compile`, nên Baseline Profile không đo được trên máy này.
- Cáp USB rớt thì lệnh `am instrument -w` chạy từ máy tính chết theo. Vì vậy chạy bằng `nohup` trên máy.

### 5.4. Chuẩn bị demo: một app, công tắc CŨ/MỚI

Chi tiết ở `KICH-BAN-DEMO.md` (đặt widget, bật toast, giả lập vị trí, dọn máy).

```powershell
.\gradlew.bat :app:assembleBenchmark
adb install -r app\build\outputs\apk\benchmark\app-benchmark.apk
adb shell am start -W -n com.billlocket.app/.perf.PerfSeedActivity --ei count 20000 --el seed 42 --ez confirmWipe true
adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity --ez all true
```

## 6. Điểm yếu đã biết, phải nói trước khi bị hỏi

1. Số truy vấn S8 đo trên bản **debug**, chỉ dùng để so sánh tương đối. Khởi động đo trên bản release-like (`benchmark`).
2. Trên máy thật không có frame P90 khi cuộn hay heap khi tìm kiếm, vì Macrobenchmark bị ColorOS chặn. Hai số này chỉ có trên emulator.
3. Baseline Profile không được ColorOS áp dụng, nên **không kết luận** về Baseline Profile.
4. Khởi tạo trì hoãn không có khác biệt đo được. Vẫn giữ trong code vì không hại.
5. Dung lượng ảnh ~1 MB/ảnh là **ước tính**. Dữ liệu thử dùng hard link nên che mất chi phí bộ nhớ trong.
6. Máy đo là máy tầm cao (Snapdragon 870), không phải máy yếu.
7. 50k giao dịch là **giới hạn trên** (~15 năm ghi kỹ), không phải người dùng điển hình.
8. Bản đồ: có nghi vấn dựng lại giao diện mỗi khung hình khi kéo (`MapFeature.kt:408`), nhưng chưa đo. Bản đồ nền cần mạng.
9. Phép đo chụp hóa đơn: bấm qua `adb`, máy úp mặt xuống bàn (ảnh tối nên lấy nét/đo sáng lâu hơn), chỉ 1 máy (RMX3370), cỡ mẫu nhỏ (`n = 10/15`, vị trí đến muộn `n = 2`), không đo được frame/jank vì Macrobenchmark không chạy trên ColorOS. Phần còn lại ~455 ms là thời gian CameraX tới `onCaptureStarted`; đợt 2 không bật `CAPTURE_MODE_ZERO_SHUTTER_LAG`.
10. Đợt 2: một máy, ít lượt, `adb` bấm thay người; vị trí giả cho case 2–4; case 2 chỉ đúng khi cache không có fix tốt (đã loại một lượt); Lưu đo với 2 widget, còn 3 giao dịch thử trong dữ liệu; chưa đo năng lượng.
11. Demo một app: "CŨ" vẫn có R8; R8 và Baseline Profile chỉ chiếu số.
12. Hai kết quả khiêm tốn phải nói đúng: mở màn chụp chỉ −4% (lợi ích là bind một lần); khởi động TTID không đổi, TTFD giảm ít và các lượt chồng nhau.

## 7. Việc còn lại trước thứ 6

| Việc | Ai |
|---|---|
| (Tùy chọn) Vẽ đồ thị đợt 2 từ `rmx3370-dot2` (góp ý G2) | Người giữ tài liệu |
| Điền số nhóm, họ tên, MSSV vào `BAO-CAO.md` (bìa) và `data.json` | Người giữ tài liệu |
| Sau khi điền tên: sinh lại `BAO-CAO.docx`, `BAO-CAO.pdf`, `.pptx` | Người giữ Word/PowerPoint |
| Cài app demo, nạp 20k, đặt 2 widget, quay video dự phòng | Người demo |
| Trên điện thoại đo: tắt lại "Tắt giám sát quyền", trả quyền và vị trí giả, đổi mã khóa màn hình | Chủ máy |
| Mỗi người tự trả lời 64 câu; 2 buổi hỏi chéo | Cả nhóm |
| Tổng duyệt có bấm giờ: slide ≤ 15 phút + demo ≤ 5 phút; **ai cũng chạy được demo** | Cả nhóm |

## 8. Hướng dẫn review chéo cho AI agent

Mục tiêu: mỗi thành viên cho agent của mình review **một phần khác phần mình làm**, rồi tổng hợp. Agent **không viết lại từ đầu**: chỉ tìm lỗi và đề xuất sửa có căn cứ.

### 8.1. Quy tắc bắt buộc cho agent

- **Không bịa số.** Mọi con số trong báo cáo/slide phải truy được về file trong `docs/assets/perf/`. Thấy số không khớp thì báo, kèm file:dòng.
- **Không đổi số đo** trừ khi đã đo lại và commit file số liệu mới.
- Giữ cách chia theo **việc người dùng làm**. Giữ báo cáo ≤ ~45 trang (hiện 45): thầy khen Nhóm 2 chỉ 33 trang.
- Giữ trung thực các kết quả âm (A0→A1 không đổi; khởi tạo trì hoãn; Baseline Profile; N7).
- Không đụng điện thoại đo của người khác. Không push lên `main`. Làm trên nhánh riêng và mở PR vào `perf/ttpm-hoan-thien`.
- Commit bằng git user của chính thành viên. **Không** thêm `Co-Authored-By` hay dòng "Generated with ..." nhắc tới AI.

### 8.2. Phân vai review gợi ý

| Agent của | Review phần | Câu hỏi phải trả lời |
|---|---|---|
| Thành viên A | Chương 3–4 + `docs/assets/perf/` | Mọi số trong bảng có khớp CSV không? % tính đúng không? Kết luận có vượt quá số liệu không? |
| Thành viên B | Chương 1–2 + slide | Bức tranh tổng thể đã rõ chưa? Lý thuyết có sai không (B-tree, FTS, keyset, R8, ART)? Slide có khớp báo cáo, có chỗ tràn chữ không? |
| Thành viên C | Mã nguồn + `HOI-DAP-VAN-DAP.md` + `KICH-BAN-DEMO.md` | Câu trả lời vấn đáp có khớp mã thật không? Demo có chạy được đúng các bước không? Bản sửa `perf/tt-capture` có rủi ro gì? |

### 8.3. Prompt mẫu, dán cho agent

```text
Bạn review đề tài BillLocket (Android, Room/SQLite, Compose) cho môn Tối ưu phần mềm di động.
Đọc docs/05-ban-giao/BAN-GIAO.md trước, rồi docs/03-khao-sat/GOP-Y-GIANG-VIEN.md.
Phần bạn review: <điền theo bảng 8.2>.
Yêu cầu: tìm lỗi sai số liệu (đối chiếu docs/assets/perf/), lỗi kỹ thuật, chỗ thầy Lê Bá Cường có thể
chất vấn (xem góp ý cho Nhóm 2/3/8), chỗ trình bày dài hoặc khó hiểu. Không bịa số, không viết lại toàn bộ.
Xuất kết quả vào docs/03-khao-sat/REVIEW-<tên>.md theo mẫu ở BAN-GIAO.md §8.4.
Chỉ sửa trực tiếp lỗi chính tả/định dạng nhỏ; thay đổi nội dung thì đề xuất, không tự sửa.
```

### 8.4. Mẫu file kết quả review

```markdown
# Review: <phần> (<tên thành viên>, <ngày>)
| # | Mức độ (Cao/Vừa/Thấp) | Vị trí (file:dòng hoặc slide) | Vấn đề | Căn cứ | Đề xuất sửa |
|---|---|---|---|---|---|
## Câu hỏi thầy có thể hỏi mà tài liệu chưa trả lời được
## Kết luận: sẵn sàng nộp? (Có / Có, sau khi sửa mục ... / Chưa)
```

Sau khi có đủ review, một người tổng hợp các mục mức "Cao", sửa trên nhánh riêng, sinh lại Word/slide và mở PR vào `perf/ttpm-hoan-thien`.

## 9. Ghi chú quá trình

- Agent chính (Claude) điều phối 4 worker Orca chạy song song, mỗi worker một model Claude:
  - Opus: báo cáo, sửa luồng chụp;
  - Sonnet: slide, hỏi đáp.
- Lead tự đo trên điện thoại và kiểm tra lại mọi kết quả trước khi gộp.
- Lỗi đã gặp và đã sửa:
  - Lead làm hỏng 27 unit test vì `PerfMemory` dùng API Android trên JVM; đã sửa ở `f268f78`.
  - Mô tả `EXPLAIN QUERY PLAN` trong tài liệu khảo sát ban đầu viết sai; đã sửa ở `8d7b74b`.
  - Test bị treo do Android đóng băng app nền; đã sửa bằng `perf-s8-device.sh`.
- Báo cáo ban đầu dài 95 trang vì lẫn nhật ký làm việc, đã rút còn 39 trang. Chi tiết quá trình nằm trong lịch sử git.
