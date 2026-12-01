# Bàn giao đợt tối ưu 2

Ngày 01/12/2026. Gửi Quân, Hải và agent của hai bạn để review.

File này **chỉ ghi phần mới** so với [BAN-GIAO.md](BAN-GIAO.md). Những gì đã làm ở đợt 1 xem trong file đó: 4 nhóm tối ưu, R8, đo theo quy mô dữ liệu, chụp hóa đơn đợt 1.

- Nhánh: `perf/ttpm-hoan-thien`, đã merge vào `ttpm`.
- Đợt 2 bắt đầu từ commit `42e7504`, kết thúc ở commit docs cuối cùng của nhánh.
- Xem toàn bộ thay đổi của đợt 2:

```
git log --oneline 6af9801..origin/ttpm
git diff 6af9801..origin/ttpm --stat -- app tools
```

## 1. Đợt 2 làm gì

Đợt 2 thêm 8 tối ưu. Mỗi tối ưu có:
- công tắc CŨ/MỚI trong app **BillLocket Perf** (bản cài benchmark);
- số đo hiện bằng toast và ghi vào Logcat (tag `PerfStats`);
- unit test cho cả CŨ lẫn MỚI;
- script adb để đo lại.

| # | Tối ưu | Công tắc (extra adb) | Số đo trên RMX3370 (CŨ → MỚI) |
|---|---|---|---|
| 1 | Chụp liền 10 hóa đơn | Chụp ảnh (`capture`) | Bấm xong 10 ảnh: 15.572 → 6.094 ms (−61%). Xử lý xong cả 10: 15.572 → 6.692 ms. Lần bấm bị bỏ qua: 40 → 10. Chuẩn hóa ảnh: 455 ms / +96 MB → 248 ms / +56 MB. Ảnh lưu vẫn 2560² |
| 2 | Chụp trong nhà, GPS yếu | Vị trí khi chụp (`location`) | Từ lúc chụp đến khi có vị trí: 11.546 → 650 ms |
| 3 | Đổi chỗ đột ngột (A → B, cách 7,9 km) | `location` | Ảnh 2 gắn đúng chỗ: 0/2 → 2/2 (tự sửa sau ~0,7 s) |
| 4 | Chỉ cấp quyền vị trí gần đúng | `location` | Ảnh có vị trí: 0/3 → 3/3, nhãn "Vị trí ước tính (±2 km)" |
| 5 | Tắt định vị, chụp, rồi bật lại | `location` | 0/2 → 2/2, gắn bù ~1,9 s sau khi bật lại (đợt 1 mất 25,7–27,8 s) |
| 6 | Mở màn chụp | `capture` | Bind camera 2 → 1 lần. Thời gian gần như không đổi: 695 → 668 ms |
| 7 | Bấm Lưu khi có widget | Bấm Lưu (`save`) | 265 → 32 ms (−88%), đo với 2 widget |
| 8 | Khởi động lạnh (mở rộng cờ cũ) | Khởi động (`deferredStartup`) | `db.onOpen`: 24 ms / 60 lệnh SQL → 1 ms / 0 lệnh. WorkManager rời luồng chính. TTID 206 → 205 ms, TTFD 363 → 342 ms |

Ngoài ra có 3 sửa lỗi **không gắn cờ**, áp dụng cho cả hai chế độ:
- Đổi camera hoặc flash khi đang chụp dở làm mất ảnh: giờ khóa nút đổi cho đến khi chụp xong.
- Thiếu RAM khi chuẩn hóa ảnh (`OutOfMemoryError`) làm crash app: giờ trả lỗi và giải phóng bitmap.
- Rò số đo khi chuẩn hóa ảnh bị lỗi.

Số đo đầy đủ, dữ liệu thô và **ghi chú trung thực** nằm ở [assets/perf/rmx3370-dot2/KET-QUA.md](../assets/perf/rmx3370-dot2/KET-QUA.md). Các ghi chú gồm: case nào dùng vị trí giả lập, case nào cải thiện nhỏ, và điều kiện dữ liệu lúc đo.

## 2. Thay đổi ở app đo (BillLocket Perf)

- Thêm 2 công tắc: **"Vị trí khi chụp"** và **"Bấm Lưu"**.
- Thêm nút **"Tất cả CŨ"** và **"Tất cả MỚI"** để chuyển toàn bộ cờ một lần. Qua adb: `--ez all true|false`.
- Công tắc "Chụp ảnh" giờ **chỉ** điều khiển nút chụp, xử lý ảnh và camera. Mọi phần vị trí đã chuyển sang công tắc "Vị trí khi chụp".
- **Lưu ý:** "CŨ" của vị trí là hành vi **trước cả đợt chụp 1**, chứ không phải bản đợt 1.
- Màn hình công tắc giờ cuộn được.

## 3. Code thay đổi: review theo khu vực

| Khu vực | File chính | Test |
|---|---|---|
| Đua nguồn vị trí, chọn fix mới, kiểm chứng rồi sửa | `feature/location/LocationRace.kt` (mới), `feature/location/ImageLocationFeature.kt` (`AndroidDeviceLocationPort.currentFix`, `locationSettingsChanges`) | `LocationRaceTest`, `CaptureLocationOptimizedTest` |
| Vị trí trong màn chụp: fix theo phiên 45 s, verify dùng chung theo thời điểm chụp, nghe sự kiện bật định vị, chạm để thử lại, kiểm tra quyền khi ON_RESUME | `feature/capture/CaptureViewModel.kt` (phần vị trí), `CaptureExperience.kt` (hàng trạng thái, chip) | `CaptureLocationOptimizedTest`, `CaptureLocationStatusTest` |
| Chụp liền: số đo loạt 10 ảnh, đếm lần bấm bị bỏ qua, ô chờ đặt cuối dải và tự cuộn, vòng xoay ở nút Tiếp tục | `CaptureViewModel.kt` (phần chụp), `CaptureExperience.kt` | `CaptureOptimizationCasesTest`, `CaptureOptimizedFlowTest` |
| Độ phân giải: `ResolutionSelector` chọn kích thước có cạnh ngắn ≥ 2560 vì khung ngắm vuông 1:1; tắt `IMAGE_ANALYSIS`; `ImageDecoder` cho mọi định dạng | `CaptureExperience.kt` (`buildOptimizedCaptureResolutionSelector`), `media/DecodeSizing.kt`, `media/AndroidMediaStore.kt` | `DecodeSizingTest` |
| Bind camera 1 lần: key của `DisposableEffect` đổi sang Boolean | `CaptureExperience.kt` (`captureCameraBindKey`) | `CaptureOptimizationCasesTest` |
| Bấm Lưu: widget và ngân sách chạy nền trên `@ApplicationScope` (debounce 300 ms), thoát sớm khi không có ngân sách, `promote()` không băm lại SHA-256 | `domain/usecase/WidgetRefreshScheduler.kt` (mới), `FinancialUseCases.kt`, `di/AppModule.kt`, `widget/BillLocketWidget.kt`, `TransactionEditorViewModel.kt`, `Daos.kt` (`hasBudgetsInMonth`) | `SaveOptimizationTest` |
| Khởi động: đánh dấu khởi tạo bằng `PRAGMA application_id`, gộp 1 transaction, WorkManager khởi tạo khi cần (`Configuration.Provider`) và lên lịch sau khung hình đầu | `data/local/DatabaseInitializer.kt`, `BillLocketDatabase.kt`, `backup/AndroidPortableBackup.kt` (`invalidateInitMarker`), `MainApplication.kt`, `media/MediaReconciliationWorker.kt`, `AndroidManifest.xml` | `DatabaseInitializerTest` |
| Công tắc | `perf/PerfFlags.kt`, `app/src/perf/.../PerfControlActivity.kt` | — |

**Kiểm tra trước khi review:**

```
$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"; $env:ANDROID_HOME="$env:LOCALAPPDATA\Android\Sdk"
.\gradlew :app:testDebugUnitTest          # 367/367 pass ở bản cuối
.\gradlew :app:assembleBenchmark          # APK benchmark để demo/đo
```

Nếu không muốn build, có sẵn APK benchmark ở `D:\ForIntern\BillLocket-backup-2026-12-01\app-benchmark-c0b4244.apk` trên máy của Thy.

## 4. Những điểm nên soi kỹ khi review

1. **Đường CŨ phải giữ nguyên hành vi cũ**, nếu không thì demo "trước/sau" sẽ sai. Những chỗ có chủ ý đổi luôn cả đường CŨ:
   - 3 sửa lỗi ở mục 1;
   - gỡ `WorkManagerInitializer` khỏi manifest. Ở CŨ, WorkManager khởi tạo đồng bộ trong `onCreate`, nên tổng thời gian chiếm luồng chính tương đương trước.
2. **Vị trí (MỚI):**
   - Ảnh gắn tạm một fix đã cũ hơn 5 s thì luôn được kiểm chứng lại.
   - Chỉ sửa vị trí khi lệch hơn `max(100 m, tổng sai số)` **và** fix mới không kém hơn rõ rệt. Có test cho trường hợp đứng yên mà nhận fix mạng ±400 m: ảnh không bị dời.
   - Hai lỗi này **chỉ lộ ra khi đo trên máy thật** và đã sửa: ảnh chụp sau còn dùng lại kết quả kiểm chứng cũ; ảnh lưu ra chỉ 1944 px vì camera chọn khổ 2592×1944 rồi bị cắt vuông. Đáng thêm test nếu thấy thiếu.
3. **Khởi động:** dấu `application_id` phải bị xóa khi import backup (`invalidateInitMarker`) và sau migration (so với `db.version`). Room dùng `user_version`, không đụng `application_id`.
4. **Bấm Lưu:** widget phải vẫn cập nhật khi người dùng rời màn ngay sau khi lưu. Lỗi trong scope nền giờ được ghi log, không bị nuốt.
5. **Rủi ro đã biết, chưa làm:**
   - `promote()` ở MỚI chỉ so kích thước file nên không phát hiện file hỏng mà cùng kích thước;
   - chưa thử chế độ chụp `ZERO_SHUTTER_LAG`, vì đổi chế độ chụp làm camera bind lại (phá case 6);
   - ảnh chụp trước khi có fix vẫn có thể được gắn bù vị trí của nơi đi tới (L12).

Review chéo nội bộ (0 lỗi cao, 4 trung bình, 8 thấp, đều đã xử lý) ở [03-khao-sat/REVIEW-toi-uu-dot-2.md](../03-khao-sat/REVIEW-toi-uu-dot-2.md).

## 5. Đo lại

Tất cả script ghi kết quả vào `docs/assets/perf/<OutRoot>/`. Đợt 2 dùng `-OutRoot rmx3370-dot2`.

| Case | Lệnh (PowerShell, trừ dòng Git Bash) |
|---|---|
| 1 | `.\tools\perf-capture-ux.ps1 -Mode old\|new -Rounds 3 -TargetPhotos 10 -GapMs 300 -OutRoot rmx3370-dot2` |
| 2 | `.\tools\perf-location-indoor.ps1 -Mode old\|new -Rounds 3 -NetworkAccuracy 150 -OutRoot rmx3370-dot2` |
| 3 | `.\tools\perf-location-move.ps1 -Mode old\|new -Rounds 2 -OutRoot rmx3370-dot2` |
| 4 | `.\tools\perf-location-coarse.ps1 -Mode old\|new -OutRoot rmx3370-dot2` |
| 5 | `.\tools\perf-capture-late-location.ps1 -Mode old\|new -OutRoot rmx3370-dot2` |
| 6 | `.\tools\perf-camera-open.ps1 -Mode old\|new -Rounds 10 -OutRoot rmx3370-dot2` |
| Lưu | Git Bash: `bash tools/perf-save-adb.sh old\|new 7 docs/assets/perf/rmx3370-dot2/save-<mode>.csv` (`perf-save.ps1` chạy chập chờn, không dùng) |
| Khởi động | `.\tools\perf-startup-amstart.ps1 -Mode old\|new -SkipSeed -Runs 10 -OutRoot rmx3370-dot2` |

**Lưu ý khi đo lại:**
- Case 2 cần `-NetworkAccuracy 150`. Nếu máy còn một fix ≤ 100 m chưa quá 10 phút thì cả hai chế độ đều có vị trí ngay; script tự loại lượt đó.
- Case 3 và 4 dùng vị trí giả lập (`cmd location providers`). Script tự khôi phục quyền và trạng thái định vị khi chạy xong.
- Case "Lưu" cần đặt sẵn widget BillLocket trên màn hình chính.
- Đo trên bộ dữ liệu cỡ 50k giao dịch còn sẵn trên máy, chỉ ở **một mức dữ liệu**. Sáu case chụp không phụ thuộc số giao dịch. Bấm Lưu và TTFD có phụ thuộc nhưng chưa đo theo 1k–50k.

## 6. Tài liệu: sắp xếp lại và cập nhật

Thư mục `docs/` đã được sắp xếp lại; mục lục ở [docs/README.md](../README.md).

| Thư mục | Nội dung |
|---|---|
| `01-bao-cao/` | `BAO-CAO.md` / `.docx` / `.pdf` (45 trang) |
| `02-thuyet-trinh/` | Slide (17 trang), `KICH-BAN-DEMO.md` (viết lại theo cách 1 app có công tắc), `HOI-DAP-VAN-DAP.md` |
| `03-khao-sat/` | Các file khảo sát, `CAPTURE-EDGE-CASES.md` (30 tình huống), `APP-OPPORTUNITIES.md` (13 cơ hội + 5 tính năng), `REVIEW-toi-uu-dot-2.md`, `GOP-Y-GIANG-VIEN.md` |
| `04-do-luong/` | Hướng dẫn đo, kế hoạch đo |
| `05-ban-giao/` | `BAN-GIAO.md` (toàn bộ) và file này (đợt 2) |
| `06-ky-thuat/` | Tài liệu kỹ thuật gốc của app |
| `assets/perf/` | Dữ liệu đo, giữ nguyên đường dẫn |

- Báo cáo có thêm mục 3.3.5–3.3.6 (Lưu, khởi động), 3.4.5–3.4.6 (6 case chụp, sửa lỗi), Bảng 4.9 (kết quả đợt 2), hướng phát triển (bản đồ, truy vấn, backup, OCR...) và hạn chế đợt 2.
- Đã xóa các file log nội bộ, kế hoạch đã xong, file trùng, cùng 5 tài liệu không còn dùng. Có thể xem lại qua `git log --diff-filter=D --stat`.

## 7. Việc còn lại

- Điền họ tên và MSSV ở bìa báo cáo và slide (chỗ `[Họ tên – MSSV]`).
- Tập demo theo `02-thuyet-trinh/KICH-BAN-DEMO.md` trên bản cài benchmark.
  - Trước khi demo: bấm "Tất cả MỚI", bật toast, đặt widget.
  - Xóa 3 giao dịch thử 50.000 ₫ ngày 01/12.
- Chưa làm, đã ghi trong mục hướng phát triển:
  - tối ưu bản đồ (vẽ lại marker liên tục, Geocoder);
  - truy vấn tab Tài khoản / Thống kê;
  - backup / khôi phục;
  - OCR trên máy.
