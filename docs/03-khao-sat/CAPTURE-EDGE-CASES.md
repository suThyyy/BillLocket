# Khảo sát toàn diện Edge Cases: Luồng chụp hóa đơn & gắn vị trí — BillLocket

- **Ngày khảo sát:** 01/12/2026 (hạn thuyết trình: Thứ Sáu 04/12/2026).
- **Phạm vi:** Chỉ đọc mã nguồn worktree hiện tại (Android Kotlin/Compose, CameraX `1.4.2`, Room `2.7.1`, `minSdk = 26`, `targetSdk = 35`, máy đo RMX3370 — Snapdragon 870, 8 GB RAM, Android 13 / API 33, ColorOS CN).
- **Cờ đối chiếu:** `PerfFlags.captureOptimized` (`false` = **CŨ**, `true` = **MỚI**; chốt 1 lần khi tạo `CaptureViewModel` ở `CaptureViewModel.kt:133`).
- **Mục tiêu:** Liệt kê đầy đủ edge case, phát hiện lỗi/rủi ro trong bản **MỚI** hiện tại, và chọn **Top 7 case demo** thể hiện rõ *"Vấn đề ở bản CŨ → Cách xử lý → Bản MỚI hết vấn đề"* tái hiện được trên máy thật.

---

## 0. Tóm tắt nhanh: Vì sao "chụp 2 tấm" chưa đủ thuyết phục & bức tranh 30 edge cases

- **Nguyên nhân chênh lệch mờ nhạt ở 2 tấm:** Với ảnh 16 MP trên RMX3370, bản CŨ khóa nút ~1,30 s/tấm còn bản MỚI mở nút ở ~0,45 s/tấm (`capture-ux-old/new.csv`). Khi người dùng bấm tay chậm 2 tấm (nghỉ ~0,8–1 s giữa 2 lần bấm), cảm nhận chỉ lệch < 1 s.
- **Khác biệt bộc lộ rõ nhất ở 4 trục:**
  1. **Chụp liên hoàn 5–10 tấm** (`MAX_CAPTURE_IMAGES = 10`) và **ảnh lớn / máy yếu** (độ trễ cộng dồn 13 s vs 4,5 s, số tấm bắt được, đỉnh RAM +96 MB vs ≤ 45 MB).
  2. **Không có cache vị trí / trong nhà GPS yếu** (bẫy `.awaitAll()` treo 12 s chờ GPS dù Wi-Fi/Network đã trả kết quả trong < 1 s).
  3. **Di chuyển đột ngột giữa 2 điểm (< 5–10 phút)** (cả CŨ lẫn MỚI hiện tại đều gắn nhầm tọa độ cũ; bản MỚI còn tệ hơn vì khóa `sessionFix` 5 phút và tự gia hạn tới 15 phút).
  4. **Quyền gần đúng `COARSE` (Android 12+), tắt/bật vị trí muộn kèm bấm "Tiếp tục" sớm, và vòng đời thực tế** (xoay máy, đổi camera, vào nền, hủy nháp từ Editor).

| Nhóm | Tổng số case | CŨ vs MỚI hiện đã khác rõ | Cả 2 giống nhau / cùng hỏng | MỚI hiện tệ hơn CŨ |
| --- | :---: | :---: | :---: | :---: |
| **(a) Vị trí** (`L01–L12`) | 12 | 2 (`L03`, `L09` một phần) | 6 (`L01`, `L02`, `L07`, `L08`, `L11`, `L12`) | 4 (`L04`, `L05`, `L06`, `L10`) |
| **(b) Camera & Ảnh** (`C01–C06`) | 6 | 3 (`C01`, `C02`, `C03`) | 2 (`C04`, `C06`) | 1 (`C05`) |
| **(c) Vòng đời & Nháp** (`F01–F05`) | 5 | 0 | 3 (`F01`, `F04`, `F05`) | 2 (`F02`, `F03`) |
| **(d) Quyền & Hộp thoại** (`P01–P03`) | 3 | 0 | 3 (`P01`, `P02`, `P03`) | 0 |
| **(e) Bổ sung phát hiện trong mã** (`X01–X04`) | 4 | 1 (`X04`) | 2 (`X01`, `X02`) | 1 (`X03`) |
| **Tổng cộng** | **30** | **6** | **16** | **8** |

---

## 1. Danh mục đầy đủ Edge Cases (30 tình huống)

> **Quy ước đường dẫn rút gọn trong tài liệu:**
> - `CaptureVM` = `app/src/main/java/com/billlocket/app/feature/capture/CaptureViewModel.kt`
> - `CaptureUI` = `app/src/main/java/com/billlocket/app/feature/capture/CaptureExperience.kt`
> - `LocPort` = `app/src/main/java/com/billlocket/app/feature/location/ImageLocationFeature.kt`
> - `MediaStore` = `app/src/main/java/com/billlocket/app/media/AndroidMediaStore.kt`
> - `DecodeSizing` = `app/src/main/java/com/billlocket/app/media/DecodeSizing.kt`
> - `DraftStore` = `app/src/main/java/com/billlocket/app/feature/transaction/draft/SharedPreferencesTransactionDraftStore.kt`
> - `EditorVM` = `app/src/main/java/com/billlocket/app/feature/transaction/editor/TransactionEditorViewModel.kt`
> - `Nav` = `app/src/main/java/com/billlocket/app/Navigation.kt`
> - `MapUI` = `app/src/main/java/com/billlocket/app/feature/map/MapFeature.kt`
> - `TxRepo` = `app/src/main/java/com/billlocket/app/data/repository/TransactionRepositoryImpl.kt`

---

### Nhóm (a) Vị trí (`L01–L12`)

| Mã | Tình huống | Mức độ | CŨ vs MỚI hiện tại | Điểm nút mã nguồn |
| --- | --- | --- | --- | --- |
| `L01` | Không có cache / GPS lạnh (cold start) | **Nghiêm trọng** | Gần giống (đều treo 12 s) | `LocPort:106-151`, `CaptureVM:546` |
| `L02` | Trong nhà tín hiệu yếu (Wi-Fi có, GPS tịt) | **Nghiêm trọng** | Cùng treo 12 s do `.awaitAll()` | `LocPort:143-151` |
| `L03` | Tắt GPS giữa phiên / bật lại muộn | **Cao** | **Đã khác** (0/2 → 2/2) nhưng có 2 lỗ hổng | `CaptureVM:665-691`, `LocPort:99-102` |
| `L04` | Thu hồi quyền giữa phiên / quyền 1 lần | **Cao** | MỚI giữ `sessionFix` 5 p dù thu hồi qua AppOps | `CaptureUI:134-149`, `CaptureVM:195-200` |
| `L05` | Chỉ có quyền `COARSE` (Android 12+) | **Nghiêm trọng** | Cùng 0%; **MỚI tệ hơn** (quay 117 s) | `LocPort:59,61,129-131,173` |
| `L06` | Di chuyển đột ngột (đổi quán / đi xe) | **Nghiêm trọng** | Cùng sai; **MỚI tệ hơn** (khóa 5–15 p) | `LocPort:58,88,106-121`, `CaptureVM:402,461,643` |
| `L07` | Fix kém chính xác (Network/BTS 500–2.000 m) | **Cao** | Cùng từ chối (ngưỡng cứng 500 m) | `LocPort:59-61,155-158,213-217` |
| `L08` | Mock location / nhảy tọa độ bất thường | **Trung bình** | Giống nhau (không kiểm tra mock/vận tốc) | `LocPort:204-206`, `Location.kt:13-19` |
| `L09` | Chụp ngay lúc mới mở màn hình | **Cao** | MỚI không khóa nút, nhưng vị trí dễ hụt 12 s | `CaptureUI:102-109`, `CaptureVM:345-396,546` |
| `L10` | Phiên dài > 5 phút | **Cao** | **MỚI tệ hơn** (tự gia hạn tới 15 p + rò/hủy job) | `CaptureVM:247,352,402-405,462,480` |
| `L11` | Nhập ảnh từ thư viện (EXIF GPS) | **Cao** | Giống nhau (EXIF GPS bị xóa trên Android 10+) | `AndroidManifest.xml:5-14`, `MediaStore:292`, `CaptureUI:237` |
| `L12` | Chụp ở nơi khác rồi gắn vị trí hiện tại | **Trung bình** | Giống nhau (gắn nhầm nơi hiện tại / nơi đi tới) | `CaptureVM:466-470,656-663`, `CaptureUI:789-807` |

#### Chi tiết nhóm (a)

- **`L01` — Không có cache / GPS lạnh (Cold start)** · *Mức độ: Nghiêm trọng*
  - **CŨ:** `fastRecent` rỗng (`LocPort:106-121`), gọi đồng thời `fused`/`gps`/`network` qua `.awaitAll()` (`LocPort:143-151`). Nếu vệ tinh GPS lạnh (TTFF ngoài trời ~15–30 s, trong nhà không chốt), `current()` chờ đủ 12 s; `attachWarmedLocation` cũng đặt `withTimeoutOrNull(12_000L)` (`CaptureVM:546`), nên thường timeout → `Unavailable` và khóa retry 30 s (`CaptureVM:355-359`).
  - **MỚI:** Giống hệt ở bước `current()` (vẫn `.awaitAll()` 12 s). Khác duy nhất: khi `attachWarmedLocation` timeout ở 12 s, nhảy sang `awaitSessionFix` (`CaptureVM:568, 676-690`) thử lại tối đa 8 lần × (12 s + 3 s) = tới **117 s**; không khóa lỗi 30 s.
  - **Người dùng thấy:** Icon xoay `"Đang lấy vị trí"` rất lâu (12 s ở CŨ rồi báo đỏ/xám `"Chưa có vị trí"`; ở MỚI xoay 12–129 s).
  - **CŨ vs MỚI:** Khác ở khả năng retry sau 12 s, nhưng **đều chậm 12 s ở lần đầu**. Cần bỏ `.awaitAll()` để có fix nhanh hơn rõ rệt.
  - **Đề xuất xử lý:** Dùng race-first trên `LocationManagerCompat.getCurrentLocation()` [Android Docs — Retrieve current location] hoặc `Channel` nhận kết quả đầu tiên đạt chuẩn (ưu tiên `fused`/`gps` ≤ 50 m trả ngay; nếu `network` trả trước thì chờ thêm 1,5–2 s cho `gps`, hết 2 s trả luôn `network`). Nếu có Play Services, cân nhắc `FusedLocationProviderClient.getCurrentLocation()` [GMS Docs].
  - **Tái hiện (`adb`, Android 11+/12+):**
    ```powershell
    adb shell am force-stop com.billlocket.app
    adb shell cmd location set-location-enabled false
    Start-Sleep -Seconds 1
    adb shell cmd location set-location-enabled true
    # (Để lặp chính xác trên API 31+, thêm test provider rỗng rồi đẩy tọa độ sau 2 s — xem Phụ lục)
    ```
  - **Số đo chứng minh:** `vị trí: đã gắn (ms)` trong `PerfStats`, tỉ lệ ảnh có vị trí trong 10 lượt khởi động lạnh.

- **`L02` — Trong nhà tín hiệu GPS yếu (Wi-Fi/Network có nhanh, GPS im lặng)** · *Mức độ: Nghiêm trọng*
  - **CŨ & MỚI (cùng lỗi!):** Dù `network` hoặc `fused` trả fix ≤ 50 m chỉ sau **0,3–1 s**, `candidateProviders.map { async { withTimeoutOrNull(12_000L) { ... } } }.awaitAll()` (`LocPort:143-151`) **buộc chờ `gps` hết đủ 12.000 ms** mới gom kết quả! Đây chính là nguyên nhân thực tế làm `capture-late-location-new.log` tốn 25,6–27,7 s dù bật lại vị trí ở giây thứ 8. Hơn nữa, vì `WARMED_LOCATION_TIMEOUT_MILLIS = 12_000L` (`CaptureVM:805`) trùng khít `FRESH_REQUEST_TIMEOUT_PER_PROVIDER_MS = 12_000L` (`LocPort:84`), chênh lệch vài ms lịch trình khiến CŨ timeout mất luôn kết quả `network` đã về từ 11 s trước!
  - **Người dùng thấy:** Ở trong phòng có Wi-Fi mạnh nhưng vẫn xoay 12 s, bản CŨ hay rớt `"Chưa có vị trí"`.
  - **CŨ vs MỚI:** **Chưa khác ở độ trễ gắn lần đầu.** Sửa `.awaitAll()` thành race-first (sau `PerfFlags.captureOptimized`) sẽ tạo chênh lệch **12.000 ms (hoặc fail) → ~500–1.500 ms (−88%)**!
  - **Đề xuất xử lý:** Race-first bằng `select`/`Channel`: trả ngay nếu `gps`/`fused` có `accuracy ≤ 50 m`; nếu chỉ có `network`/`fused` ≤ 500 m, khởi bộ đếm ngắn 1,5 s để chờ fix tốt hơn rồi trả về và hủy ngay `gps` listener (`removeUpdates`). Đặt `WARMED_LOCATION_TIMEOUT_MILLIS` > `FRESH_REQUEST_TIMEOUT` (vd. 15 s vs 10 s). [GPS.gov: tín hiệu GNSS suy hao mạnh trong nhà; Android Docs: không giữ `GPS_PROVIDER` khi đã có fix đạt yêu cầu].
  - **Tái hiện (`adb`, Android 12+ / API 31+):**
    ```powershell
    adb shell am force-stop com.billlocket.app
    adb shell cmd location providers add-test-provider gps
    adb shell cmd location providers set-test-provider-enabled gps true
    adb shell cmd location providers add-test-provider network
    adb shell cmd location providers set-test-provider-enabled network true
    # Mở Capture, chụp 1 tấm, sau 0.5 s chỉ đẩy network (không đẩy gps):
    adb shell cmd location providers set-test-provider-location network --location 21.0285,105.8542 --accuracy 35
    ```
  - **Số đo chứng minh:** Toast `vị trí: đã gắn`: CŨ ~12.000 ms (hoặc `không có`) vs MỚI ~500–2.000 ms.

- **`L03` — Tắt dịch vụ vị trí giữa phiên (và bật lại muộn)** · *Mức độ: Cao*
  - **CŨ:** Tắt vị trí trước khi chụp → `enabledProviders.isEmpty()` (`LocPort:99-102`) trả `location_disabled` → gắn `Unavailable` ngay (`CaptureVM:516`) và nhớ lỗi 30 s (`CaptureVM:355-359`). Bật lại sau 8 s: **0/2 ảnh** được gắn (`capture-late-location-old.log`). Nếu tắt vị trí *sau* khi đã có cache warm: vẫn dùng cache 30 s (`CaptureVM:382-383`) rồi mới báo lỗi.
  - **MỚI:** Tắt trước khi chụp → vào `awaitSessionFix` thử lại 8 lần cách 3 s (`CaptureVM:676-690`). Bật lại sau 8 s: **2/2 ảnh** tự gắn bù sau 25,6–27,7 s (`capture-late-location-new.log`). **Tuy nhiên còn 2 lỗi:** (1) nếu đã có `sessionFix` trước khi tắt GPS hệ thống, MỚI vẫn gắn `sessionFix` cũ suốt **5 phút** dù dịch vụ vị trí Android đang TẮT (`CaptureVM:402, 461`); (2) nếu bật lại sau > 21 s (khi 8 lần × 3 s đã hết), ảnh kẹt `Unavailable` vĩnh viễn vì dòng trạng thái không bấm thử lại được (`CaptureUI:808-826`).
  - **Đề xuất xử lý:** Kiểm tra `LocationManager.isLocationEnabled()` trước khi dùng `sessionFix`; lắng nghe `LocationManager.MODE_CHANGED_ACTION` / `PROVIDERS_CHANGED_ACTION` để kích hoạt ngay 1 lần gắn bù khi người dùng bật lại vị trí (không phải đợi 3 s hay hết 8 lượt); cho phép chạm `"Chưa có vị trí"` để thử lại thủ công.
  - **Tái hiện (`adb`, Android 11+ / API 30+):** Đã có sẵn `tools/perf-capture-late-location.ps1` (`cmd location set-location-enabled false` → chụp 2 tấm → đợi 8 s → `set-location-enabled true`).
  - **Số đo chứng minh:** Số ảnh được gắn bù (0/2 → 2/2) và độ trễ gắn bù (25–27 s giảm còn ~10 s sau khi sửa `L02`).

- **`L04` — Thu hồi quyền vị trí giữa phiên (Settings / AppOps / Quyền "Chỉ lần này")** · *Mức độ: Cao*
  - **CŨ:** `CaptureUI:136-145` (`ON_RESUME`) **chỉ kiểm tra lại quyền `CAMERA`**, không kiểm tra lại quyền vị trí. Nếu thu hồi bằng AppOps (`ignore`) hoặc quyền 1 lần hết hạn trong nền: chip vẫn hiện `"Vị trí bật"`. Lần chụp kế tiếp, `TakePhoto` phát `LaunchLocationPermission` (`CaptureVM:197`) → nếu quyền đã mất, hộp thoại xin quyền hệ thống đột ngột bật lên chặn thao tác chụp; nếu AppOps `ignore`, `checkSelfPermission` vẫn trả `GRANTED` nhưng `LocationManager` im lặng → treo 12 s rồi `Unavailable`.
  - **MỚI:** Dính thêm lỗi: nếu đã có `sessionFix` trước khi bị thu hồi qua AppOps, bản MỚI vẫn gắn tọa độ cũ 5 phút (`CaptureVM:461`) mà không biết AppOps đã chặn; nếu chưa có `sessionFix`, bản MỚI quay 117 s!
  - **Đề xuất xử lý:** Đồng bộ trạng thái quyền vị trí trong `ON_RESUME` (`CaptureUI:136`); khi quyền mất, cập nhật `autoLocationEnabled = false`, gọi `stopLocationWork()` và hiển thị chip `"Vị trí tắt"` gọn gàng thay vì đợi lúc bấm chụp mới bật hộp thoại. [Android Docs: Permissions best practices — recheck on resume].
  - **Tái hiện (`adb`, API 23+ cho AppOps / API 30+ cho one-time):**
    ```powershell
    # Không kill tiến trình (giả lập chặn quyền nền/OEM):
    adb shell appops set com.billlocket.app FINE_LOCATION ignore
    adb shell appops set com.billlocket.app COARSE_LOCATION ignore
    # Hoặc chọn "Chỉ lần này" (Android 11+), nhấn HOME, đợi hết phiên, mở lại.
    ```
  - **Số đo chứng minh:** Trạng thái chip khớp quyền thật ngay khi `ON_RESUME` (0 hộp thoại bất ngờ khi bấm chụp).

- **`L05` — Chỉ có quyền `ACCESS_COARSE_LOCATION` ("Vị trí gần đúng" trên Android 12+)** · *Mức độ: Nghiêm trọng*
  - **CŨ:** `LocPort:91-93` cho đi qua khi chỉ có `COARSE`, nhưng `LocPort:129-131` kiểm tra `manager.isProviderEnabled(GPS_PROVIDER)` (vốn trả `true` theo công tắc máy, không theo quyền app!) rồi gọi `manager.requestLocationUpdates("gps", ...)` (`LocPort:231`). Trên Android 12+, gọi `GPS_PROVIDER` thiếu `FINE` ném `SecurityException` → `coroutineScope` (`LocPort:143-151`) **hủy luôn cả `fused` và `network`**, nhảy xuống `catch (_: SecurityException)` (`LocPort:173`) trả `PermissionDenied`! Kể cả khi dùng `fused`/`network`, vị trí gần đúng Android 12+ bị làm mờ bán kính ~1.500–2.000 m [Android Docs: Approximate location], bị ngưỡng `500 m` (`LocPort:61`) loại sạch → **0% gắn được**.
  - **MỚI:** **Tệ hơn CŨ!** Cũng 0% gắn được, nhưng mỗi lần `PermissionDenied` rơi vào `awaitSessionFix` (`CaptureVM:568, 676-690`) thử lại vô ích 8 lần (mất 21 s nếu văng `SecurityException` ngay, hoặc **117 s** nếu lọc sai số > 500 m!).
  - **Người dùng thấy:** Đã cấp quyền vị trí ("Gần đúng") nhưng 100% ảnh đều `"Chưa có vị trí"`, bản MỚI quay vòng lâu rồi vẫn báo không có.
  - **CŨ vs MỚI:** Hiện tại đều 0% (MỚI còn quay lâu hơn). Sau khi sửa sau cờ MỚI: **CŨ 0% → MỚI 100% gắn vị trí kèm nhãn "Ước tính (~X km)"!**
  - **Đề xuất xử lý:**
    1. Chỉ thêm `GPS_PROVIDER` khi `fine == true` (`LocPort:129`); không retry khi lỗi là `DomainFailure.PermissionDenied`.
    2. Trả kèm `accuracyMeters` từ `DeviceLocationPort` (đã có sẵn cột `accuracy_meters` ở `Location.kt:25`, `DraftStore:128`, `TxRepo:462`!).
    3. Khi chỉ có `COARSE`, nới ngưỡng nhận `≤ 3.000 m` và hiện nhãn trung thực *"Vị trí ước tính (±1,5 km) · Chạm để sửa"* [Android Docs: Request location permissions — Approximate vs Precise].
  - **Tái hiện (`adb`, Android 12+ / API 31+):**
    ```powershell
    adb shell pm revoke com.billlocket.app android.permission.ACCESS_FINE_LOCATION
    adb shell pm grant com.billlocket.app android.permission.ACCESS_COARSE_LOCATION
    ```
  - **Số đo chứng minh:** Tỉ lệ ảnh có vị trí khi chỉ cấp `COARSE`: CŨ 0/5 → MỚI 5/5 (kèm hiển thị sai số trung thực).

- **`L06` — Di chuyển đột ngột (đổi quán / đi xe trong < 5–10 phút)** · *Mức độ: Nghiêm trọng*
  - **CŨ:**
    - *Cùng phiên:* `pendingLocationResult` giữ 30 s (`CaptureVM:382-383`). Qua 30 s gọi `deviceLocation.current()`, nhưng `LocPort:106-121` giữ cache `@Singleton lastAccurateLocation` + `getLastKnownLocation` tới **10 phút** (`AUTOMATIC_LOCATION_CACHE_MAX_AGE_MILLIS`, `LocPort:58`) và chọn **`minByOrNull { it.accuracy }`** (`LocPort:116`) — bỏ qua độ mới! Nếu Quán A đo 5 phút trước có sai số 8 m còn Quán B đo 2 giây trước có sai số 15 m, bản CŨ vẫn chọn **Quán A**!
    - *Khác phiên (mở màn chụp mới):* Vì `AndroidDeviceLocationPort` là `@Singleton` (`LocPort:79`), `lastAccurateLocation` vẫn giữ Quán A suốt 10 phút → chụp ở Quán B vẫn gắn Quán A!
  - **MỚI (TỆ HƠN CŨ!):** Ngoài mọi lỗi trên của `AndroidDeviceLocationPort`, `CaptureViewModel` còn giữ cứng `sessionFix` suốt **5 phút** (`CaptureVM:643-647, 808`) và **không hỏi lại GPS** (`CaptureVM:402, 461`). Cộng thêm lỗi tự gia hạn `sessionFix` ở `L10`, người dùng ở Quán B chụp hóa đơn vẫn bị gắn Quán A trong 5–15 phút, thậm chí ngay cả khi OS đã có tọa độ Quán B chính xác 3 m!
  - **Người dùng thấy:** Mở tab Bản đồ hoặc Chi tiết giao dịch → hóa đơn uống cà phê ở Quán B lại cắm ghim cách đó nhiều km tại Quán A!
  - **CŨ vs MỚI:** Hiện tại **cả hai cùng sai, MỚI sai nặng hơn**. Cần sửa để tạo case demo cực mạnh!
  - **Đề xuất xử lý:**
    1. Trong `LocPort` (nhánh MỚI): rút TTL fast-cache xuống **≤ 30–60 s**; so sánh ưu tiên **recency trước, accuracy sau** (nếu fix mới hơn fix cũ ≥ 15 s hoặc cách xa > 50 m thì ưu tiên fix mới, không dùng `minByOrNull { it.accuracy }` thuần túy).
    2. Trong `CaptureVM` (nhánh MỚI): rút `SESSION_FIX_MAX_AGE_MILLIS` xuống **30 s** (đủ cho burst 5–10 hóa đơn ở 1 quầy thu ngân), hoặc khi chụp tấm mới sau > 10 s thì luôn chạy 1 probe nhanh không chặn — nếu tọa độ mới dịch chuyển > 50 m so với `sessionFix`, cập nhật ngay cho tấm mới và thay `sessionFix`.
    3. Hiện địa chỉ rút gọn hoặc tọa độ ngắn ngay cạnh `"Đã thêm vị trí"` (hoặc trên toast `PerfStats`) để người dùng và khán giả thấy ngay Quán A vs Quán B.
  - **Tái hiện (`adb`, Android 12+ / API 31+, hoặc app Mock Location trên ColorOS):**
    ```powershell
    adb shell cmd location providers add-test-provider gps
    adb shell cmd location providers set-test-provider-enabled gps true
    # Quán A (Hồ Hoàn Kiếm):
    adb shell cmd location providers set-test-provider-location gps --location 21.0285,105.8542 --accuracy 8
    # Chụp ảnh 1 -> 5 giây sau "đi xe" sang Quán B (Mỹ Đình, cách ~8 km):
    adb shell cmd location providers set-test-provider-location gps --location 21.0332,105.7715 --accuracy 12
    # Chụp ảnh 2 (cùng phiên hoặc mở phiên mới) -> kiểm tra tọa độ 2 ảnh trong Editor/Map/Log.
    ```
  - **Số đo chứng minh:** Khoảng cách sai lệch (mét) giữa tọa độ gắn trên ảnh 2 và tọa độ thực Quán B: CŨ lệch **~8.500 m** (dính Quán A) → MỚI lệch **0 m** (đúng Quán B).

- **`L07` — Fix kém chính xác (Network / BTS sai số 500–2.000 m)** · *Mức độ: Cao*
  - **CŨ & MỚI:** `isEligibleFreshProviderFix` (`LocPort:71-77`) loại bỏ mọi fix có `accuracy > 500f`; `isEligibleAutomaticLocationCache` (`LocPort:63-69`) loại mọi cache `> 100f`. Khi ở vùng chỉ có sóng BTS (accuracy 600–1.500 m), cả hai chờ hết timeout (12 s ở CŨ, 117 s ở MỚI) rồi báo `Unavailable`.
  - **Người dùng thấy:** Đang có mạng di động nhưng app vẫn báo không có vị trí.
  - **Đề xuất xử lý:** Áp dụng chiến lược 2 tầng như `KHAO-SAT-UX-CHUP-ANH.md` §3.2: tầng chính giữ `≤ 500 m`; nếu hết cửa sổ chính không có fix chính xác nhưng có fix `500–2.000 m` (hoặc cache `≤ 60 phút, ≤ 1.500 m`), gắn dưới dạng *"Vị trí ước tính (±800 m) · Chạm để sửa"* kèm lưu `accuracyMeters`.
  - **Tái hiện (`adb`, API 31+):** `adb shell cmd location providers set-test-provider-location network --location 21.0285,105.8542 --accuracy 850`.
  - **Số đo chứng minh:** Tỉ lệ gắn được ở điều kiện sai số 500–1.500 m (0% → 100% có gắn nhãn ước tính).

- **`L08` — Mock location / Nhảy vị trí bất thường (GPS drift / Spoofing)** · *Mức độ: Trung bình*
  - **CŨ & MỚI:** `LocPort:204-206` chỉ kiểm tra `isValidCoordinate` (không phải `NaN`/`Infinity`/`(0.0, 0.0)`, nằm trong `[-90..90, -180..180]`). Không kiểm tra `Location.isMock` (API 31+) hay `isFromMockProvider`, không kiểm tra bước nhảy phi lý (ví dụ nhảy 500 km trong 2 s do lỗi NLP IP/Wi-Fi router cũ).
  - **Người dùng thấy:** Nếu quên tắt app Fake GPS (chơi game / test app), mọi hóa đơn bị ghim nhầm sang nước khác mà không có cảnh báo; ngược lại, không chặn cứng mock để vẫn hỗ trợ kiểm thử.
  - **Đề xuất xử lý:** Không chặn cứng mock (tránh hỏng demo/test), nhưng nếu `Build.VERSION.SDK_INT >= 31 && location.isMock` (hoặc vận tốc nhảy > 300 m/s giữa 2 fix < 10 s ở cùng phiên), đánh dấu cờ cảnh báo nhẹ *"Vị trí giả lập / bất thường"* để người dùng biết.
  - **Tái hiện (`adb`, API 31+):** Đẩy 2 điểm cách nhau 1.000 km (Hà Nội → TP.HCM) trong 2 giây bằng `set-test-provider-location`.
  - **Số đo chứng minh:** Phát hiện & cảnh báo 100% bước nhảy > 300 m/s hoặc `isMock == true`.

- **`L09` — Chụp ngay lập tức lúc mới mở màn hình (Warm-up chưa xong)** · *Mức độ: Cao*
  - **CŨ:** Mở màn chụp → `LaunchedEffect(state.autoLocationEnabled)` (`CaptureUI:102-109`) gọi `WarmAutomaticLocation`. Người dùng bấm chụp sau 0,3 s → `prepareCapture` gói `inFlight` job vào `snapshot.job` (`CaptureVM:389-393`), nhưng nút chụp vẫn bị khóa suốt quá trình `takePicture` + `normalize` (~1,3 s); sau đó `attachWarmedLocation` chờ tối đa 12 s (`CaptureVM:546`) rồi bỏ cuộc nếu lạnh/trong nhà.
  - **MỚI:** Mở nút chụp ngay ở `onCaptureStarted` (~455 ms), không đợi warm-up; nhưng nếu warm-up gặp `L02` (`.awaitAll()` 12 s) thì ảnh vẫn treo `Resolving` ≥ 12 s; nếu người dùng bấm "Tiếp tục" sớm sau 2 s thì mất luôn vị trí (`F04`).
  - **Đề xuất xử lý:** Kết hợp `L02` (race-first) + làm nóng sớm ngay khi bấm nút mở Capture từ Home/Widget + `F04` (gắn bù tiếp sang Editor).
  - **Tái hiện (`adb`):** `am force-stop`, xóa cache vị trí, tap "Ghi lại" → đợi 0,5 s → tap nút chụp ngay.
  - **Số đo chứng minh:** `chụp→sẵn sàng` (1.300 → 455 ms) và `vị trí: đã gắn` khi chụp tức thì sau mở màn.

- **`L10` — Phiên chụp dài > 5 phút (Lỗi gia hạn ngầm `sessionFix` + đốt pin GPS mỗi 30 s)** · *Mức độ: Cao*
  - **CŨ:** Sau mỗi 30 s (`LOCATION_PREFETCH_MAX_AGE_MILLIS`), `warmAutomaticLocation` hỏi lại `deviceLocation.current()` (vẫn có thể dính cache 10 phút ở `LocPort`, nhưng không có `sessionFix` che ở `CaptureVM`).
  - **MỚI (LỖI NGHIÊM TRỌNG TRONG MÃ HIỆN TẠI):**
    1. Tại `t = 35 s..4 p 59 s`, mỗi lần bấm `TakePhoto` (`CaptureVM:195-198`) chạy `LaunchLocationPermission` → `LocationPermissionChanged(true)` → **dòng 247 gọi `warmAutomaticLocation()` bất kể `freshSessionFix != null`!**
    2. `warmAutomaticLocation()` thấy đã quá 30 s (`CaptureVM:352`), liền khởi chạy 1 job GPS mới (`pendingLocationJob`).
    3. `prepareCapture()` (dòng 405) gán job mới này vào `snapshot.job`.
    4. Khi `normalizeAndAddNow()` chạy:
       - Nếu `job` trả nhanh từ `lastAccurateLocation` (cache 10 phút của `LocPort`): `warmedPoint != null` → **dòng 480 gọi `rememberSessionFix(warmedPoint, now)`**, **đặt lại `sessionFixAtEpochMillis = now` bằng tọa độ cũ từ 9 phút trước**, kéo dài tuổi thọ tọa độ sai lên tới **10 + 5 = 15 phút**!
       - Nếu `job` đang lấy GPS mới thật: `warmedPoint == null`, lấy `sessionPoint` cũ rồi **dòng 462 gọi `snapshot?.job?.cancel()`** — bật radio GPS vô ích trên mỗi phát chụp rồi hủy ngay sau 300 ms!
  - **Người dùng thấy:** Chụp rải rác trong 10–15 phút (vd. đi mua nhiều quầy) bị dính mãi tọa độ đầu tiên và tốn pin bật/tắt GPS thừa.
  - **Đề xuất xử lý:** Không gọi `warmAutomaticLocation()` trong `LocationPermissionChanged` khi `freshSessionFix != null` (hoặc ngược lại: bỏ `sessionFix` dài 5 phút, truyền timestamp đo thật `fixCapturedAtMillis` từ `LocPort` thay vì `clock.nowEpochMillis()` khi gọi `rememberSessionFix`).
  - **Tái hiện (Unit test + `adb`):** Chụp ảnh 1 ở `t = 0`, đẩy vị trí mới ở `t = 40 s`, chụp ảnh 2 ở `t = 45 s`, chụp ảnh 3 ở `t = 5 p 20 s` → logcat `PerfStats` / Draft JSON cho thấy ảnh 2 và ảnh 3 vẫn mang tọa độ ảnh 1.
  - **Số đo chứng minh:** Số lần gọi `deviceLocation.current()` bị hủy thừa và tuổi thực của tọa độ gắn trên ảnh sau mốc 5 phút.

- **`L11` — Nhập ảnh từ thư viện (`ImagesPicked` — EXIF GPS bị mất & UI không hiện gợi ý)** · *Mức độ: Cao*
  - **CŨ & MỚI:**
    1. `AndroidManifest.xml:5-14` **không khai báo `ACCESS_MEDIA_LOCATION`**. Trên Android 10+ (API 29+), `PickMultipleVisualMedia` / `ContentResolver.openInputStream()` tự động xóa trắng thẻ EXIF GPS trước khi giao cho app [Android Docs: Access media files — Location info in photos] → `MediaStore:292` (`exif.latLong`) luôn ra `null`!
    2. Kể cả khi ảnh có `locationCandidate != null` (vd. API 26–28 hoặc test), `CaptureUI:237` ẩn hoàn toàn vì `status == NotRequested` (trái ngược `CaptureScreen.kt:273` cũ từng có dòng `"Có gợi ý vị trí"`). Người dùng phải vào sâu Editor → chạm ảnh → `ImageLocationScreen:351` mới thấy chip EXIF.
    3. `MediaStore:102` nén lại JPEG làm mất toàn bộ EXIF gốc (chỉ giữ `locationCandidate` trong `DraftImage` JSON).
    4. `CaptureVM:419-434` khóa `isProcessing = true` suốt vòng lặp nhập nhiều ảnh ở MỚI (không có ô chờ/nền).
  - **Đề xuất xử lý:** Khai báo `ACCESS_MEDIA_LOCATION` (nếu muốn giữ EXIF từ thư viện; lưu ý Photo Picker Android 13+ vẫn ẩn GPS trừ khi đọc MediaStore với `setRequireOriginal`, nên cần ghi rõ giới hạn nền tảng Android); thêm badge/gợi ý nhỏ trên `CaptureScreen` khi `locationCandidate != null`; đưa chuẩn hóa ảnh nhập vào hàng đợi nền `pendingImageCount` giống ảnh chụp.
  - **Tái hiện (`adb`):** Đẩy 1 ảnh JPEG có thẻ EXIF GPS vào `/sdcard/DCIM/Camera/`, quét MediaStore (`am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE`), chọn qua "Chọn ảnh" → mở `ImageLocationScreen` thấy không có chip EXIF.
  - **Số đo chứng minh:** Thời gian khóa UI khi nhập 5 ảnh (2–4 s → < 0,2 s nếu chạy nền) và kiểm tra giữ `locationCandidate`.

- **`L12` — Ảnh chụp ở nơi khác rồi gắn vị trí hiện tại (Chụp hóa đơn ở nhà / đi ra khỏi quán mới có GPS)** · *Mức độ: Trung bình*
  - **CŨ & MỚI:** Khi chụp hóa đơn giấy lúc về tới nhà (đang bật tự gắn vị trí), cả hai âm thầm gắn tọa độ **Nhà** làm `LocationSource.CURRENT` (`CaptureVM:468`), không hiện tên đường/quận trên `CaptureScreen` (`CaptureUI:802` chỉ hiện chung chung `"Đã thêm vị trí"`), nên người dùng dễ bỏ qua sai lệch. Ở MỚI, `backfillSessionFix` (`CaptureVM:656-663`) còn có thể gắn tọa độ phố B vào ảnh chụp ở quán A nếu người dùng giữ nguyên màn chụp trong lúc rời quán.
  - **Đề xuất xử lý:** Hiện ngắn gọn tên khu vực/tọa độ ngay trên dòng `"Đã thêm vị trí"` (tận dụng `AddressResolver` đã có) kèm nút chạm đổi nhanh/gỡ vị trí; giới hạn cửa sổ gắn bù (vd. ≤ 60 s) và gắn nhãn *"Ước tính (gắn bù)"* nếu fix về sau > 15 s.
  - **Tái hiện:** Chụp 1 hóa đơn với vị trí bật, quan sát dòng `"Đã thêm vị trí"` không cho biết đang gắn ở đâu cho đến khi lưu xong.
  - **Số đo chứng minh:** Người dùng nhận diện sai vị trí ngay trên màn chụp (0 bước thừa vào Editor).

---

### Nhóm (b) Camera & Ảnh (`C01–C06`)

| Mã | Tình huống | Mức độ | CŨ vs MỚI hiện tại | Điểm nút mã nguồn |
| --- | --- | --- | --- | --- |
| `C01` | Chụp liên tục 10 tấm (`MAX_CAPTURE_IMAGES=10`) | **Cao** | **Khác rõ** (còn cải thiện mạnh được nữa) | `CaptureVM:46,605-625`, `CaptureUI:73,594-608` |
| `C02` | Máy yếu / thiếu RAM (2–3 GB RAM, OOM) | **Cao** | Khác 21% RAM (+96 → +76 MB); cùng thiếu catch OOM | `MediaStore:84-100,405-419`, `DecodeSizing:7-20` |
| `C03` | Ảnh lớn / 20–108 MP / HDR / HEIC / PNG | **Cao** | Khác với JPEG; **bằng nhau với PNG/WebP/HEIC** | `MediaStore:83,275,304-345,425-428` |
| `C04` | Xoay máy (Portrait ↔ Landscape) | **Cao** | Cùng hỏng layout & rớt ảnh đang chụp | `AndroidManifest.xml:62-73`, `CaptureUI:73,150,381` |
| `C05` | Đổi camera / flash / zoom giữa lúc xử lý | **Cao** | **MỚI dễ rớt ảnh hơn** (`ToggleLens` hủy `inFlight`) | `CaptureUI:155-159,394-422`, `CaptureVM:283-289` |
| `C06` | Xử lý lỗi chụp / chuẩn hóa / đầy ổ đĩa | **Trung bình** | Rò rỉ `snapshot.job` & `shotStartedAtNanos` | `CaptureVM:400,407-410,448,452-455` |

#### Chi tiết nhóm (b)

- **`C01` — Chụp liên tục 10 tấm (`MAX_CAPTURE_IMAGES = 10`)** · *Mức độ: Cao*
  - **CŨ:** Khóa nút chụp suốt `takePicture` + `normalize` (~1.300 ms/tấm trên RMX3370). Bấm nhanh 5 lần cách 300 ms chỉ lưu được **2/5 tấm**; chụp đủ 10 tấm tốn tối thiểu **~13–15 s**. CameraX dùng độ phân giải mặc định 16 MP (4608×3456), không đặt `ResolutionSelector`.
  - **MỚI:** Mở khóa nút ở `onCaptureStarted` (~455 ms/tấm, bắt **3/5 tấm** khi bấm 300 ms; chụp đủ 10 tấm ~4,5–5 s). Chuẩn hóa chạy tuần tự qua `normalizeMutex` (`CaptureVM:617`, ~250 ms/tấm). **Còn 3 điểm chưa tối ưu / lỗi UX:**
    1. Chưa dùng `ResolutionSelector` (B1 trong `KHAO-SAT-UX-CHUP-ANH.md`) và chưa đánh giá `CAPTURE_MODE_ZERO_SHUTTER_LAG` (`CaptureUI:73`) → file tạm vẫn là 16 MP (10 tấm ≈ 40–60 MB ghi đĩa thừa), `onCaptureStarted` vẫn ~455 ms.
    2. `LocketDraftStrip` (`CaptureUI:594-608`) vẽ `items(pendingCount)` ở **bên trái** rồi mới vẽ `itemsIndexed(images)` ở **bên phải**, và không có `LazyListState` tự cuộn → mỗi lần 1 ảnh xong, cả hàng thumbnail giật sang trái trong khi ảnh mới xuất hiện khuất ngoài lề phải từ tấm 5 trở đi!
    3. Bấm "Tiếp tục" ngay sau tấm 10 sẽ đợi `pendingImageCount == 0` (~1–2 s), nút "Tiếp tục" bị mờ đi nhưng **không hiện `CircularProgressIndicator`** (`CaptureUI:553-573`) nên người dùng dễ tưởng nút bị đơ.
  - **Đề xuất xử lý:**
    1. Gắn `controller.imageCaptureResolutionSelector` mục tiêu cạnh dài `2560 px` (`ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY` hoặc `FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER`) [Android API: `ResolutionSelector`]. Nếu `cameraInfo.isZslSupported` và không bật đèn, thử `CAPTURE_MODE_ZERO_SHUTTER_LAG` [Android API: `ImageCapture`].
    2. Đảo `items(pendingCount)` ra **sau** `itemsIndexed(images)` + tự cuộn `LazyListState` về cuối khi `images.size + pendingImageCount` tăng; hiện spinner nhỏ trong nút "Tiếp tục" khi `state.isContinuing`.
  - **Tái hiện (`adb`):** Chạy `tools/perf-capture-ux.ps1 -Taps 10 -GapMs 450 -Rounds 3` (hoặc bấm tay liên tục 10 tờ hóa đơn trên bàn).
  - **Số đo chứng minh:** Tổng thời gian chụp 10 tấm, số tấm lưu được / 10 lần bấm, đỉnh native heap (`+96 MB` → `≤ 45 MB` khi thêm `ResolutionSelector`), dung lượng thư mục `media-staging/`.

- **`C02` — Máy yếu / Thiếu RAM (2–3 GB RAM, `OutOfMemoryError`)** · *Mức độ: Cao*
  - **CŨ:** `decodeLegacy` (`MediaStore:304-308`) giữ `inSampleSize = 1` cho mọi ảnh ≤ 5.120 px → ảnh 16 MP cấp ~64 MB native + `orient()` sao chép lần 2 → đỉnh **+96 MB** (20 MP lên tới **+160 MB**!). `mediaOutcome` (`MediaStore:405-419`) **không bắt `OutOfMemoryError`** (`Error`, không phải `Exception`) → crash văng app ngay trên máy yếu!
  - **MỚI:** `ImageDecoder.setTargetSize` hạ đỉnh còn **+76 MB** trên ảnh 16 MP (và `normalizeMutex` ngăn 2 ảnh giải mã song song), nhưng **vẫn không bắt `OutOfMemoryError`**, và với ảnh 16 MP vẫn chưa đạt mục tiêu `≤ 50 MB` do cảm biến vẫn chụp 16 MP (thiếu `ResolutionSelector`).
  - **Đề xuất xử lý:** Thêm `ResolutionSelector` (giảm dữ liệu đầu vào trước khi giải mã); bắt `OutOfMemoryError` trong `mediaOutcome` (recycle bitmap đang giữ và trả `Outcome.Failure(StorageUnavailable("out_of_memory"))` thay vì crash); đảm bảo `finally` giải phóng bitmap nếu `compress` ném lỗi. [Android Docs: Manage your app's memory / Handling bitmaps].
  - **Tái hiện (`adb`):**
    ```powershell
    adb shell am send-trim-memory com.billlocket.app RUNNING_CRITICAL
    adb shell dumpsys meminfo com.billlocket.app | Select-String "Native Heap|Graphics|TOTAL PSS"
    # Hoặc chạy trên AVD RAM 2 GB, nhập/chụp liên tiếp 10 ảnh 16–20 MP.
    ```
  - **Số đo chứng minh:** Đỉnh `Native Heap` (`PerfMemory` + `dumpsys meminfo`) và tỷ lệ crash 0% dưới áp lực RAM.

- **`C03` — Ảnh lớn (20–108 MP) / 10-bit HDR / Ultra HDR / HEIC / PNG** · *Mức độ: Cao*
  - **CŨ:**
    - Ảnh 20 MP (5120×3840): `5120 / 1 <= 5120` → `sample = 1` → đỉnh ~160 MB!
    - Ảnh > 100 MP hoặc > 32 MB (`MediaStore:425-426`): bị `inspect()` từ chối an toàn → `"Ảnh không hợp lệ hoặc quá lớn"`.
  - **MỚI:**
    - Với JPEG: `ImageDecoder.setTargetSize` giảm tải tốt.
    - **Lỗ hổng 1 (`MediaStore:313`):** Nhánh `ImageDecoder` chỉ bật cho `JPEG_MIME`! Ảnh **PNG, WebP, HEIC/HEIF** (rất hay gặp khi nhập ảnh từ iPhone hoặc ảnh chụp màn hình chuyển khoản 4K) bị đẩy về `BitmapFactory` với `sampleSizeKeepingLongEdge` (`DecodeSizing:7-13`), vốn trả `sample = 1` cho ảnh < 5.120 px → giải mã nguyên gốc như bản CŨ!
    - **Lỗ hổng 2 (`MediaStore:331-343`):** Không đặt `decoder.memorySizePolicy = ImageDecoder.MEMORY_POLICY_LOW_RAM` (API 28+). Với ảnh 10-bit HDR / Ultra HDR / Display-P3, `ImageDecoder` có thể cấp phát `RGBA_F16` (8 byte/pixel = **gấp đôi RAM** so với `ARGB_8888`) rồi mới nén ra JPEG 8-bit!
  - **Đề xuất xử lý:** Mở rộng `decodeWithImageDecoder` cho mọi định dạng trong `SUPPORTED_MIME_TYPES` trên API 28+ (Android 9+ `ImageDecoder` hỗ trợ sẵn JPEG, PNG, WebP, HEIF/HEIC) [Android API: `ImageDecoder`]; cân nhắc `MEMORY_POLICY_LOW_RAM` để tránh `RGBA_F16` không cần thiết cho JPEG 8-bit.
  - **Tái hiện (`adb`):** `adb push` 1 ảnh PNG/HEIC 16 MP (4608×3456) vào `/sdcard/Pictures/`, nhập qua "Chọn ảnh", xem log `PerfCapture: capture.normalize ms=... nativePeakDeltaMb=...`.
  - **Số đo chứng minh:** `capture.normalize` ms & native heap MB cho ảnh PNG/HEIC 16 MP (CŨ/hiện tại ~+96 MB vs sau sửa ~+35–50 MB).

- **`C04` — Xoay máy (Portrait ↔ Landscape) khi đang ở màn chụp** · *Mức độ: Cao*
  - **CŨ & MỚI:**
    1. `MainActivity` không khóa hướng (`AndroidManifest.xml:62-73`) → xoay máy hủy và dựng lại Activity + `CaptureScreen`. `DisposableEffect` (`CaptureUI:153`) gọi `controller.unbind()`, hủy ngang lệnh `takePicture` đang chạy (`ERROR_CAMERA_CLOSED` → `"Không thể chụp ảnh"`).
    2. **Vỡ giao diện Landscape:** `CameraStage` ép `Modifier.fillMaxWidth().aspectRatio(1f)` (`CaptureUI:381`) trong khi `CaptureBottomControls` chiếm ~220 dp chiều dọc → trên màn hình ngang (~360–410 dp cao), khung camera và dải ảnh `LocketDraftStrip` bị ép biến mất/cắt cụt!
    3. `selectedImageId` dùng `remember` thay vì `rememberSaveable` (`CaptureUI:75`) → xoay máy bị nhảy chọn về ảnh cuối; `enableTorch` (`CaptureUI:158`) chạy lại khi camera chưa init xong dễ bị mất đèn nhưng icon vẫn sáng.
  - **Đề xuất xử lý:** Đổi `selectedImageId` sang `rememberSaveable`; bố trí layout thích ứng `Row` khi `configuration.orientation == ORIENTATION_LANDSCAPE` (hoặc khóa `ActivityInfo.SCREEN_ORIENTATION_PORTRAIT` riêng cho `CaptureScreen` nếu không cần giao diện ngang — CameraX vẫn đọc `OrientationEventListener` để ghi đúng EXIF ngang cho hóa đơn rộng!).
  - **Tái hiện (`adb`, API 23+):**
    ```powershell
    adb shell settings put system accelerometer_rotation 0
    adb shell settings put system user_rotation 1   # Xoay ngang 90° ngay sau khi bấm chụp
    # Khôi phục:
    adb shell settings put system user_rotation 0
    ```
  - **Số đo chứng minh:** Chụp ảnh màn hình Landscape (`adb exec-out screencap -p`) trước/sau và đếm số ảnh bị `CaptureFailed` khi xoay máy.

- **`C05` — Đổi camera / Bật flash / Zoom giữa lúc xử lý** · *Mức độ: Cao*
  - **CŨ:** Nút đổi cam/flash/zoom vẫn bấm được khi `isProcessing == true` (`CaptureUI:394-422`), nhưng người dùng ít bấm vì nút chụp đang quay vòng chờ.
  - **MỚI (DỄ VẤP HƠN CŨ!):** Ngay sau `ShutterReleased`, `isProcessing` về `false` trong khi CameraX vẫn đang đọc cảm biến/ghi file (`inFlightCaptures` chưa rỗng). Người dùng chạm **Đổi camera** (`ToggleLens`) → `CaptureUI:156` gán `controller.cameraSelector` ngay lập tức → CameraX unbind cam sau → **hủy ngang tấm ảnh vừa bấm chụp** (`CaptureFailed` → mất ảnh)!
  - **Lỗi phụ về Flash (`CaptureUI:158, 403`):** Dùng `controller.enableTorch` (đèn pin sáng liên tục) thay vì `imageCaptureFlashMode`; khi đổi sang cam trước rồi đổi lại cam sau, `state.flashEnabled` không đổi giá trị nên `LaunchedEffect(state.flashEnabled)` không chạy lại → icon hiện Flash BẬT nhưng đèn pin thực tế TẮT!
  - **Đề xuất xử lý:** Khóa nút `ToggleLens` khi `state.isProcessing || inFlightCaptures.isNotEmpty()` (hoặc expose `isSwitchingAllowed` trên `CaptureState`); đưa `state.lens` vào key của `LaunchedEffect(state.flashEnabled, state.lens)` và tắt `flashEnabled` khi chuyển sang `CameraLens.FRONT`.
  - **Tái hiện:** Chụp tấm 1 ở chế độ MỚI → lập tức bấm nút Đổi camera trong 200 ms sau khi nút chụp mở khóa.
  - **Số đo chứng minh:** Tỉ lệ mất ảnh khi bấm đổi camera ngay sau chụp (MỚI hiện tại mất ảnh → sau sửa 0% mất ảnh).

- **`C06` — Lỗi chụp / Lỗi chuẩn hóa / Đầy bộ nhớ** · *Mức độ: Trung bình*
  - **CŨ & MỚI:**
    1. `stageCapture` thất bại (`CaptureVM:407-411`): không xóa `shotStartedAtNanos` (đặt ở dòng 400) → lần chụp thành công tiếp theo ghi sai độ trễ `chụp→sẵn sàng` cộng dồn cả thời gian từ lần lỗi!
    2. `normalize()` thất bại (`CaptureVM:452-455`): dòng 448 gọi `removeSnapshot(imageId, cancelJob = false)`, đến nhánh `Outcome.Failure` **không hủy `snapshot?.job`** → rò rỉ job GPS 12 s và không xóa `capturedAtNanos[imageId]`.
    3. `CaptureFailed` sau `ShutterReleased`: đã sửa an toàn ở `CaptureVM:273-281` (không mở khóa sớm nút của ảnh kế tiếp).
  - **Đề xuất xử lý:** Xóa `shotStartedAtNanos = null` khi `stageCapture` lỗi; hủy `snapshot?.job?.cancel()` và `capturedAtNanos.remove(imageId)` trong nhánh `normalize()` thất bại.
  - **Tái hiện:** Unit test mô phỏng `FakeMediaStore.normalize()` trả `Outcome.Failure` và kiểm tra `snapshot.job.isCancelled`.
  - **Số đo chứng minh:** 0 job GPS rò rỉ, số đo `PerfStats` không bị lệch sau lỗi.

---

### Nhóm (c) Vòng đời & Quản lý bản nháp (`F01–F05`)

| Mã | Tình huống | Mức độ | CŨ vs MỚI hiện tại | Điểm nút mã nguồn |
| --- | --- | --- | --- | --- |
| `F01` | Thoát / Back / Hủy khi đang xử lý hoặc nhập ảnh | **Cao** | Cùng lỗi `importImages` hồi sinh nháp & race xóa file | `CaptureVM:419-434,755-768` |
| `F02` | Kill app (`am kill` / `am force-stop`) khi đang xử lý | **Cao** | **MỚI mất ảnh nền**; cả 2 rò rỉ key `SharedPreferences` | `CaptureVM:149-151,613-625`, `MediaReconciliationWorker.kt:41` |
| `F03` | Vào nền (Home / Settings) khi đang chờ GPS | **Cao** | **MỚI đốt hết 8 lượt trong 21 s**, `ON_RESUME` không nối lại | `CaptureVM:676-690`, `CaptureUI:102-109,134-149` |
| `F04` | Bấm "Tiếp tục" sang Editor khi vị trí đang `Resolving` | **Cao** | **MỚI mất hết lợi thế gắn bù** khi thoát màn chụp sớm | `CaptureVM:741-753`, `Nav:150-154` |
| `F05` | Editor → Thêm ảnh → Hủy (mất sạch nháp) / Tiếp tục (trùng màn) | **Nghiêm trọng** | Cùng lỗi ở cả CŨ & MỚI | `CaptureVM:755-768`, `Nav:150-167,182-193` |

#### Chi tiết nhóm (c)

- **`F01` — Thoát / Back / Hủy khi đang xử lý nền hoặc đang nhập ảnh** · *Mức độ: Cao*
  - **CŨ & MỚI:**
    1. `DiscardDraft` đã kiểm tra `pendingImageCount > 0 || inFlightCaptures.isNotEmpty()` (`CaptureVM:294`) và `cancelAndJoin()` `pendingNormalizations` (`CaptureVM:760`), nhưng **không hủy `importJob` của `importImages()`** (`CaptureVM:419-434`) và `importImages()` không kiểm tra `discarding` → ảnh chọn từ thư viện vẫn tiếp tục chạy và gọi `persistImages()`, **hồi sinh bản nháp đã xóa**!
    2. `CaptureVM:764` gọi `mediaStore.discardStaged(it)` trên `inFlightCaptures` ngay khi CameraX có thể vẫn đang ghi `.tmp` trên executor khác → nguy cơ file tạm mồ côi nếu `ViewModel` bị `onCleared` trước khi `onImageSaved` về.
    3. `AndroidMediaStore.normalize()` không gọi `ensureActive()` giữa các bước decode/scale/compress, nên `cancelAndJoin()` vẫn phải chờ trọn 250–400 ms mỗi ảnh mới thoát được.
  - **Đề xuất xử lý:** Lưu `importJob: Job?`, hủy và `cancelAndJoin()` trong `discardAndNavigateBack()`; kiểm tra `if (discarding)` trong `importImages()`; chèn `coroutineContext.ensureActive()` trước `compress()` và `moveReplacing()` trong `AndroidMediaStore.normalize()`.
  - **Tái hiện:** Chọn 10 ảnh nặng từ thư viện → lập tức bấm Hủy → Bỏ → kiểm tra `SharedPreferences` (debug `run-as`) thấy key `transaction_draft.<id>` bị ghi lại.
  - **Số đo chứng minh:** 0 draft hồi sinh, 0 tệp mồ côi trong `no_backup/media-staging/`.

- **`F02` — Kill tiến trình (`am kill` / `am force-stop` / OOM) giữa lúc xử lý nền & chờ GPS** · *Mức độ: Cao*
  - **CŨ:** Ảnh đã xong `normalize` được ghi ngay vào `draftStore`. Nếu bị `am kill` (OS thu hồi nền, giữ back stack) thì ảnh đã xong còn nguyên, nhưng ảnh đang `Resolving` vị trí bị khôi phục thành `NotRequested` (`CaptureVM:149-151`, mất badge vị trí).
  - **MỚI (RỦI RO CAO HƠN):** Vì người dùng có thể chụp nhanh 5 tấm vào hàng đợi `normalizeMutex` (nằm hoàn toàn trong RAM của `CaptureViewModel`), nếu OS kill tiến trình đúng lúc hàng đợi còn 3 tấm, **3 tấm đó biến mất âm thầm không thông báo** khi quay lại app, còn 3 file `.tmp` nằm lại 24 giờ chờ `MediaReconciliationWorker` (`MediaStore:427`).
  - **Lỗi chung khi `am force-stop` (vuốt tắt app):** `HomeViewModel.kt:170` luôn tạo `newDraftId()` mới → **không có cơ chế khôi phục nháp dở**, đồng thời các key `transaction_draft.<uuid>` trong `SharedPreferences` (`DraftStore:85`) **không bao giờ được dọn dẹp** (tích tụ rác mãi mãi).
  - **Đề xuất xử lý:** (Dài hạn / P6) Dùng `WorkManager` (`CoroutineWorker`) cho tác vụ chuẩn hóa bền bỉ [Android Docs: WorkManager]; (Ngắn hạn, an toàn) lưu danh sách `pendingStaged` vào draft trước khi chuẩn hóa để khôi phục hoặc dọn ngay khi mở lại, và bổ sung dọn `transaction_draft.*` quá hạn (> 24 h) trong `MediaReconciliationWorker`.
  - **Tái hiện (`adb`, API 23+):**
    ```powershell
    # Sau khi chụp nhanh 5 tấm ở chế độ MỚI:
    adb shell input keyevent KEYCODE_HOME
    adb shell am kill com.billlocket.app
    # Mở lại từ Recents -> đếm số ảnh còn lại & kiểm tra file mồ côi:
    adb shell run-as com.billlocket.app ls -la no_backup/media-staging
    ```
  - **Số đo chứng minh:** Số ảnh mất / số file mồ côi sau `am kill`.

- **`F03` — Vào nền (Home / Nghe điện thoại / Mở Settings bật GPS) khi đang chờ GPS** · *Mức độ: Cao*
  - **CŨ & MỚI:** `CaptureUI` không có xử lý `ON_STOP` / `ON_PAUSE` cho vị trí, và `ON_RESUME` (`CaptureUI:136-145`) không gọi lại `WarmAutomaticLocation` hay nối lại `awaitSessionFix`. Trên Android 10+, app ở nền không có `ACCESS_BACKGROUND_LOCATION` sẽ bị hệ thống chặn nhận vị trí [Android Docs: Location in the background]; trên ColorOS (`OplusHansManager`), tiến trình nền bị đóng băng (`BAN-GIAO.md:210`).
  - **MỚI:** Nếu người dùng chụp khi GPS tắt rồi ra Settings bật GPS mất > 21 s, `sessionRetryJob` đã tự đốt hết 8 lượt × 3 s trong lúc ở nền → khi quay về `CaptureScreen`, ảnh đứng chết ở `"Chưa có vị trí"`!
  - **Đề xuất xử lý:** Tạm dừng vòng retry khi `ON_STOP` (hoặc giữ lại bộ đếm lượt thử), và tự động thử lại ngay 1 lượt khi `ON_RESUME` nếu còn ảnh chưa có vị trí và `autoLocationEnabled == true`.
  - **Tái hiện (`adb`, API 30+):** Tắt vị trí → chụp 1 tấm ở MỚI → nhấn HOME 25 s → bật lại vị trí → mở lại app → ảnh kẹt `Unavailable` dù vị trí đã bật.
  - **Số đo chứng minh:** Tỉ lệ tự gắn bù khi người dùng ra Settings bật GPS mất 30 s rồi quay lại (0% → 100%).

- **`F04` — Bấm "Tiếp tục" sang Editor khi vị trí vẫn đang `Resolving`** · *Mức độ: Cao*
  - **CŨ & MỚI:** `continueToEditor()` (`CaptureVM:741-753`) chỉ chờ `pendingImageCount == 0 && inFlightCaptures.isEmpty()`, rồi `Nav:151-153` dùng `popUpTo(RoutePattern.CAPTURE) { inclusive = true }` → **hủy `CaptureViewModel` và `viewModelScope` ngay lập tức**, cắt đứt cả `activeLocationJobs` lẫn `sessionRetryJob`!
  - **Người dùng thấy:** Chụp nhanh 3 hóa đơn trong 2 s rồi bấm ngay "Tiếp tục" để nhập số tiền (hành vi tự nhiên nhất!) → toàn bộ 3 ảnh ở Editor đều hiện icon gạch chéo `"Gắn vị trí"`, không bao giờ được gắn bù dù 3 giây sau GPS đã có!
  - **Đề xuất xử lý:** Tách vòng gắn bù vị trí thành `@Singleton` `DraftLocationBackfillCoordinator` (dùng application-scoped coroutine có giới hạn timeout), ghi kết quả thẳng qua `draftStore.updateImageLocation(draftId, imageId, location)` và phát `SharedFlow<DraftId>` để `TransactionEditorViewModel` tự gọi `refreshImages()` khi bản nháp đang mở được cập nhật!
  - **Tái hiện (`adb`, API 30+):** Tắt vị trí → chụp 2 tấm ở MỚI → bấm ngay **"Tiếp tục (2)"** sang Editor → 5 s sau chạy `cmd location set-location-enabled true` → quan sát 2 ảnh ở `CompactPhotoStrip` trên Editor (`TransactionEditorExperience.kt:1072-1088`).
  - **Số đo chứng minh:** Số ảnh tự đổi từ `LocationOff` sang `LocationOn` ngay trên màn Editor (0/2 → 2/2).

- **`F05` — Luồng Editor → "Thêm ảnh" → Hủy (xóa sạch nháp!) hoặc Tiếp tục (mở trùng Editor)** · *Mức độ: Nghiêm trọng*
  - **CŨ & MỚI:**
    1. Đang soạn giao dịch ở `TransactionEditorScreen` (đã nhập 500.000đ, ghi chú, 2 ảnh cũ), bấm nút thêm ảnh (`AddImages` → đẩy `Capture(draftId)` lên back stack, `Nav:163`). Nếu người dùng đổi ý bấm **"Hủy" → "Bỏ"** ở `CaptureScreen`, `discardAndNavigateBack()` (`CaptureVM:755-768`) gọi `draftStore.delete(draftId)` và xóa `mediaStore.discardStaged` cho **TẤT CẢ ảnh trong draft** — phá hủy toàn bộ công sức ở Editor!
    2. Nếu chụp thêm ảnh rồi bấm **"Tiếp tục"**, `Nav:151-153` điều hướng tới `NewTransaction(draftId)` mới (chỉ pop `CAPTURE`), đẩy **2 màn Editor chồng nhau** (thậm chí khi đang sửa giao dịch cũ `TRANSACTION_EDIT` ở `Nav:188`, lại nhảy sang route `TRANSACTION_NEW`!).
  - **Đề xuất xử lý:** Phân biệt chế độ `Capture` độc lập vs `Capture` mở từ Editor (truyền cờ hoặc kiểm tra `navController.previousBackStackEntry`): khi mở từ Editor, `Continue` chỉ lưu draft và `popBackStack()` về Editor (Editor sẵn có `ON_RESUME` → `RefreshImages`), còn `Discard` chỉ xóa những ảnh mới thêm trong phiên chụp này!
  - **Tái hiện:** Chụp 1 ảnh → Tiếp tục → nhập `50000` + ghi chú → bấm nút `AddAPhoto` → bấm `Hủy` → `Bỏ` → quay về Editor bấm Lưu bị lỗi thiếu ảnh / mất draft.
  - **Số đo chứng minh:** Bảo toàn 100% ảnh & dữ liệu Editor khi Hủy; back stack chỉ còn đúng 1 màn Editor khi Tiếp tục.

---

### Nhóm (d) Quyền & Hộp thoại làm gián đoạn thao tác chụp (`P01–P03`)

| Mã | Tình huống | Mức độ | CŨ vs MỚI hiện tại | Điểm nút mã nguồn |
| --- | --- | --- | --- | --- |
| `P01` | Chụp lần đầu (`UNKNOWN`): lóe trắng giả + 2 hộp thoại + tự bóp cò | **Cao** | Giống nhau (đều làm giật mình / ra ảnh rung) | `CaptureUI:273-276`, `CaptureVM:189-227,250-253` |
| `P02` | Từ chối quyền vị trí vĩnh viễn → cấp lại trong Settings → quay về | **Trung bình** | Giống nhau (`ON_RESUME` không cập nhật chip) | `CaptureUI:123-129,134-149`, `CaptureVM:216-238` |
| `P03` | Từ chối quyền camera vĩnh viễn → chuyển app quay lại | **Thấp** | Giống nhau (`ON_RESUME` reset `DENIED_PERMANENTLY`) | `CaptureUI:118-122,137` |

#### Chi tiết nhóm (d)

- **`P01` — Chụp lần đầu (`CaptureLocationChoice.UNKNOWN`): Lóe trắng giả + 2 hộp thoại chặn nút chụp + Tự động chụp khi đóng hộp thoại** · *Mức độ: Cao*
  - **CŨ & MỚI:**
    1. `CaptureUI:274` đặt `isShutterFlashing = true` **ngay khi chạm nút chụp**, trước khi `CaptureVM:190-194` biết rằng phải mở hộp thoại `showLocationConsent` → màn hình lóe trắng như đã chụp dù chưa chụp gì!
    2. Bấm `"Bật vị trí"` (`EnableAutomaticLocation`, `CaptureVM:216-221`) lại mở tiếp hộp thoại xin quyền hệ thống (2 hộp thoại liên tiếp đúng lúc người dùng đang giơ máy căn hóa đơn) và ghi sớm `locationPreference.set(ENABLED)` trước khi có kết quả quyền.
    3. Vừa đóng hộp thoại (dù chọn `"Bật vị trí"`, `"Không, vẫn chụp"` hay từ chối quyền), `captureAfterLocationPermission == true` tự động gọi `prepareCapture()` (`CaptureVM:226, 250-253`) → máy tự chụp ngay khi tay người dùng đã hạ xuống (ra ảnh mờ/chụp mặt bàn)!
  - **Đề xuất xử lý:** Chỉ bật `isShutterFlashing = true` khi nhận `CaptureEffect.CapturePhoto` (hoặc `ShutterReleased`); bỏ tự động gọi `prepareCapture()` sau khi đóng hộp thoại consent/quyền — hoặc tốt hơn: hỏi bật vị trí bằng chip/banner nhẹ ngay khi mở màn hình thay vì chặn nút chụp [Android Permissions UX: hỏi quyền đúng ngữ cảnh, không gián đoạn tác vụ chính].
  - **Tái hiện (`adb`):** `adb shell pm clear com.billlocket.app` (hoặc xóa khóa `capture.auto_location_choice`), cấp quyền camera, mở Capture và bấm chụp lần đầu.
  - **Số đo chứng minh:** 0 lần lóe trắng giả, 0 ảnh chụp ngoài ý muốn sau hộp thoại.

- **`P02` — Từ chối quyền vị trí vĩnh viễn & cấp lại ở Cài đặt hệ thống** · *Mức độ: Trung bình*
  - **CŨ & MỚI:** Đã sửa luồng bấm chip `"Vị trí tắt"` mở được App Settings (`CaptureVM:233`). **Tuy nhiên:** (1) Khi người dùng vào Settings bật lại quyền vị trí rồi bấm Back về `CaptureScreen`, `ON_RESUME` (`CaptureUI:136`) không kiểm tra lại quyền vị trí → chip vẫn giữ `"Vị trí tắt"` và dòng `"Không có quyền vị trí. Ảnh vẫn được lưu."` không biến mất; (2) nếu quyền vị trí đã bị từ chối vĩnh viễn từ `MapScreen`/`ImageLocationScreen` trước đó, bấm `"Bật vị trí"` trong hộp thoại consent không mở Settings (`enableLocationAfterPermission == false`, `CaptureVM:230`).
  - **Đề xuất xử lý:** Kiểm tra lại quyền vị trí trong `ON_RESUME`; nếu người dùng vừa mở Settings qua `OpenAppSettings` và nay `hasLocationPermission == true`, tự chuyển `autoLocationEnabled = true`, xóa notice và warm vị trí ngay.
  - **Tái hiện:** Từ chối quyền vị trí 2 lần → bấm chip `"Vị trí tắt"` → cấp quyền trong Settings → Back về app.
  - **Số đo chứng minh:** Chip tự đổi sang `"Vị trí bật"` sau 0 lần bấm thêm.

- **`P03` — Từ chối quyền Camera vĩnh viễn rồi chuyển app quay lại** · *Mức độ: Thấp*
  - **CŨ & MỚI:** `CaptureUI:137` trong `ON_RESUME` gọi `CaptureAction.PermissionChanged(granted)` với mặc định `permanentlyDenied = false` → ghi đè `CameraPermissionState.DENIED_PERMANENTLY` về `DENIED`, làm nút `"Mở cài đặt"` nhảy lại thành `"Cấp quyền camera"` (bấm vào không hiện hộp thoại nào).
  - **Đề xuất xử lý:** Giữ lại trạng thái `DENIED_PERMANENTLY` trong `CaptureVM:164-172` nếu `!action.granted && it.permission == CameraPermissionState.DENIED_PERMANENTLY`.
  - **Tái hiện:** Từ chối camera 2 lần → nhấn nút Recent Apps rồi quay lại → thấy nhãn nút đổi sai.
  - **Số đo chứng minh:** Nhãn nút giữ đúng `"Mở cài đặt"`.

---

### Nhóm (e) Các edge case bổ sung phát hiện qua đọc mã nguồn (`X01–X04`)

| Mã | Tình huống | Mức độ | CŨ vs MỚI hiện tại | Điểm nút mã nguồn |
| --- | --- | --- | --- | --- |
| `X01` | Băm SHA-256 hai lần & ghi `SharedPreferences.commit()` đồng bộ liên tục | **Thấp–TB** | Giống nhau (thừa I/O khi chụp 10 tấm) | `MediaStore:126,146`, `DraftStore:31,61` |
| `X02` | Màn chọn vị trí (`ImageLocationScreen`) & Bản đồ dính cache 10 p + 12 s không spinner | **Trung bình** | Giống nhau (dùng chung `AndroidDeviceLocationPort`) | `LocPort:297-302`, `MapUI:354-359` |
| `X03` | Vòng lặp thừa `TakePhoto → LaunchLocationPermission → warm` trên MỌI phát chụp | **Trung bình** | Gây ra lỗi gia hạn `sessionFix` ở MỚI (`L10`) | `CaptureVM:195-198,246-253`, `CaptureUI:166-171` |
| `X04` | Nhập nhiều ảnh ở bản CŨ mở khóa `isProcessing` sớm ngay sau ảnh đầu tiên | **Trung bình** | CŨ lỗi mở khóa sớm; MỚI khóa cả lô | `CaptureVM:419-434,603` |

#### Chi tiết nhóm (e)

- **`X01` — I/O thừa khi lưu nhiều ảnh: SHA-256 tính 2 lần & `SharedPreferences.commit()` toàn bộ JSON** · *Mức độ: Thấp–Trung bình*
  - **CŨ & MỚI:** `MediaStore:126` tính SHA-256 ở `normalize()`, rồi `MediaStore:146` tính lại SHA-256 ở `promote()` khi bấm Lưu (10 ảnh ≈ đọc lại 10–15 MB không cần thiết). `DraftStore:31, 61` gọi `.commit()` (fsync đồng bộ) ghi lại toàn bộ JSON của 10 ảnh mỗi khi xong 1 ảnh hoặc gắn 1 vị trí (tối đa 20 lần fsync cho 1 phiên 10 ảnh).
  - **Đề xuất xử lý:** Dùng `.apply()` hoặc debounce ghi nháp ở `DraftStore` (trừ lúc `Continue` gọi `commit()` cuối); có thể giữ kiểm tra SHA-256 ở `promote()` nếu coi trọng toàn vẹn file (ghi rõ đây là đánh đổi an toàn vs I/O).

- **`X02` — Nút "Hiện tại" trên `ImageLocationScreen` và `MapScreen` dính chung lỗi `L02` + `L06` và thiếu loading** · *Mức độ: Trung bình*
  - **CŨ & MỚI:** `ImageLocationViewModel.onAction(ResolveCurrent)` (`LocPort:297-302`) và `MapViewModel` (`MapUI:354-359`) cùng gọi `@Singleton AndroidDeviceLocationPort.current()`. Bấm "Hiện tại" không bật `isLoading`, nếu di chuyển trong 10 phút thì nhảy về vị trí cũ (`lastAccurateLocation`), nếu trong nhà không cache thì đơ im 12 s rồi mới báo lỗi.
  - **Đề xuất xử lý:** Sửa `AndroidDeviceLocationPort` (`L02` + `L06`) sẽ tự động sửa lợi ích cho cả 3 màn hình (`Capture`, `ImageLocation`, `Map`); thêm cờ `isResolvingCurrent` trên `ImageLocationState`.

- **`X03` — Vòng round-trip thừa `TakePhoto → LaunchLocationPermission` trên mọi phát chụp** · *Mức độ: Trung bình*
  - **CŨ & MỚI:** Khi `locationPreference == ENABLED`, mỗi lần bấm chụp đều gửi `CaptureEffect.LaunchLocationPermission` sang Compose → kiểm tra `checkSelfPermission` → gửi ngược `LocationPermissionChanged(true)` → gọi `warmAutomaticLocation()` → rồi mới gọi `prepareCapture()` (`CaptureVM:195-198, 246-253`). Tăng thêm 1 vòng channel/Compose trước khi bắt đầu tính `shotStartedAtNanos`, đồng thời là nguồn gốc trực tiếp gây ra lỗi `L10`.
  - **Đề xuất xử lý:** Kiểm tra quyền trực tiếp qua một port nhẹ (hoặc chỉ gửi `LaunchLocationPermission` khi chưa có quyền), tách riêng `LocationPermissionChanged` khỏi `warmAutomaticLocation()` khi `freshSessionFix != null`.

- **`X04` — `importImages` ở bản CŨ mở khóa `isProcessing` sớm ngay sau ảnh đầu tiên** · *Mức độ: Trung bình*
  - **CŨ:** `importImages` (`CaptureVM:420`) đặt `isProcessing = true`, nhưng ảnh nhập #1 kết thúc `normalizeAndAddNow` gọi `keepProcessing(true)` (`CaptureVM:603`) → trả `false` khi `!optimized` → mở khóa nút chụp, nút chọn ảnh và nút Tiếp tục trong khi ảnh #2..#10 vẫn đang chạy nền!
  - **MỚI:** `keepProcessing(true)` trả `true` nên khóa đến hết vòng lặp (không bị mở sớm, nhưng lại chưa chạy nền như ảnh chụp).
  - **Đề xuất xử lý:** Đưa chuẩn hóa ảnh nhập vào cùng hàng đợi `pendingImageCount` + `normalizeMutex` (bản MỚI), để nhập 10 ảnh cũng mượt như chụp 10 ảnh.

---

## 2. Tổng hợp các Lỗi & Rủi ro trong bản MỚI hiện tại (`captureOptimized = true`)

Các phát hiện dưới đây là **lỗi thật đã xác nhận trực tiếp trên mã nguồn hiện tại** (sau commit `a38ab70` và các bản vá sau đợt review chéo code chụp ảnh):

| # | Mức độ | Lỗi / Rủi ro trong bản MỚI hiện tại | Vị trí (`file:line`) | Tác động thực tế |
| :---: | --- | --- | --- | --- |
| **B1** | **Nghiêm trọng** | **Dính tọa độ cũ 5–15 phút khi đổi chỗ:** `sessionFix` giữ cứng 5 phút; mỗi phát chụp sau 30 s bị `LocationPermissionChanged` gọi `warmAutomaticLocation()` → nếu trúng cache 10 phút của `@Singleton AndroidDeviceLocationPort`, dòng 480 gia hạn lại `sessionFix` tới **15 phút**; nếu GPS thật đang chạy, dòng 462 hủy ngang để ép dùng `sessionFix` cũ! | `CaptureVM:247, 402-405, 458-481, 643-654`; `LocPort:58, 79, 88, 106-121` | **Bản MỚI sai vị trí tệ hơn bản CŨ** khi đổi quán / di chuyển; ngoài ra vẫn gắn `sessionFix` dù đã tắt GPS máy! |
| **B2** | **Nghiêm trọng** | **Bẫy `.awaitAll()` treo 12 s trong nhà:** `current()` đợi đủ cả `gps` timeout 12 s mới trả fix `network`/`fused` đã có ở 0,5 s; timeout 12 s trùng khít `WARMED_LOCATION_TIMEOUT_MILLIS = 12 s`. | `LocPort:84, 143-151`; `CaptureVM:546, 805` | Gắn vị trí lạnh/đến muộn chậm ~25–27 s thay vì ~2–3 s. |
| **B3** | **Nghiêm trọng** | **`COARSE`-only (`Approximate` Android 12+) thất bại 100% và quay 117 s:** thêm `GPS_PROVIDER` khi thiếu `FINE` → `SecurityException` hủy cả `fused`/`network`; ngưỡng 500 m loại sạch fix 1,5–2 km; `sessionRetryJob` lặp 8 lần đốt pin tới ~2 phút. | `LocPort:59, 61, 129-131, 143-151, 173`; `CaptureVM:676-690` | Mọi người dùng chọn "Gần đúng" mất 100% vị trí và hao pin. |
| **B4** | **Nghiêm trọng** | **`DiscardDraft` từ Editor → Thêm ảnh xóa sạch toàn bộ draft & ảnh cũ ở Editor; `Continue` đẩy trùng màn Editor.** | `CaptureVM:755-768`; `Nav:150-167, 182-193` | Mất dữ liệu người dùng đang nhập dở ở Editor. |
| **B5** | **Cao** | **Bấm "Tiếp tục" sớm hủy `CaptureViewModel` → giết chết `sessionRetryJob` & `activeLocationJobs`.** | `CaptureVM:741-753`; `Nav:150-154` | Chụp xong bấm Tiếp tục ngay làm mất hoàn toàn cơ chế gắn bù vị trí. |
| **B6** | **Cao** | **Đổi camera (`ToggleLens`) hoặc xoay máy sau `ShutterReleased` hủy ngang `takePicture` (`inFlightCaptures`).** | `CaptureUI:73, 150-157, 403-410`; `CaptureVM:283-285` | Mất ảnh vừa bấm chụp; xoay ngang làm vỡ bố cục `CameraStage`. |
| **B7** | **Cao** | **`importImages()` không bị hủy khi `DiscardDraft` và không kiểm tra `discarding`.** | `CaptureVM:419-434, 755-768` | Hồi sinh bản nháp đã xóa trong `SharedPreferences` và rò rỉ tệp tạm. |
| **B8** | **Cao** | **`sessionRetryJob` đốt hết 8 lượt trong 21 s khi app ở nền (vào Settings bật GPS); `ON_RESUME` không nối lại và không đồng bộ quyền vị trí.** | `CaptureVM:676-690`; `CaptureUI:102-109, 134-149` | Quay lại từ Settings ảnh kẹt `Unavailable`, chip vẫn báo "Vị trí tắt". |
| **B9** | **Trung bình** | **`am kill` làm mất âm thầm ảnh đang chờ trong `normalizeMutex` + mất badge `Resolving`; `SharedPreferences` tích tụ rác `transaction_draft.*` vĩnh viễn.** | `CaptureVM:149-151, 613-625`; `DraftStore:85` | Mất ảnh khi thiếu RAM; tệp tạm tồn 24 h, JSON nháp tồn mãi. |
| **B10** | **Trung bình** | **`LocketDraftStrip` đặt ô chờ bên trái, ảnh hoàn tất thêm bên phải, không tự cuộn; nút "Tiếp tục" khi `isContinuing` không có spinner.** | `CaptureUI:553-573, 594-608` | Nhảy layout khi chụp 5–10 tấm; từ tấm 5 ảnh mới bị khuất. |
| **B11** | **Trung bình** | **Thiếu catch `OutOfMemoryError`; PNG/WebP/HEIC bỏ qua `ImageDecoder`; thiếu `ACCESS_MEDIA_LOCATION`; lóe trắng giả khi mở dialog consent; rò rỉ `snapshot.job` khi `normalize()` fail.** | `MediaStore:292, 313, 405-419`; `CaptureUI:274`; `CaptureVM:400, 407, 448, 452` | Crash OOM trên máy yếu; ảnh HEIC/PNG tốn RAM gấp đôi; lóe màn hình khó hiểu. |

---

## 3. Xếp hạng Top 7 Case đáng Demo nhất (trước Thứ Sáu 04/12/2026)

Tiêu chí chấm điểm (thang 5): **Độ rõ bằng mắt trên máy chiếu** · **Lặp lại ổn định trên RMX3370** · **An toàn sửa trong 48 giờ** (mọi thay đổi đặt sau cờ `PerfFlags.captureOptimized` để so sánh trực tiếp CŨ ↔ MỚI).

| Hạng | Mã | Case demo ("Vấn đề CŨ → Cách xử lý → MỚI hết vấn đề") | Hiện trạng | Công sức code | Rủi ro | Điểm nhấn trực quan trên sân khấu |
| :---: | :---: | --- | --- | :---: | :---: | --- |
| **#1** | `L02` + `L01` | **Không cache / Trong nhà GPS tịt (bẫy `.awaitAll()` 12 s)** | Cần sửa `LocPort` | **~1,5–2 giờ** | Thấp | **CŨ:** xoay 12 s rồi rớt `"Chưa có vị trí"` → **MỚI:** gắn xanh trong **~1 s** (−85%)! |
| **#2** | `L06` + `L10` | **Đổi vị trí đột ngột (Quán A → Quán B trong 10 s)** | **Phải sửa** (MỚI đang sai!) | **~2–3 giờ** | Vừa | **CŨ:** cả 2 hóa đơn ghim nhầm Quán A (lệch 8 km) → **MỚI:** tấm 1 Quán A, tấm 2 đúng Quán B! |
| **#3** | `C01` + `C02` | **Chụp liên hoàn 10 hóa đơn (`MAX=10`) + `ResolutionSelector` + dải ảnh tự cuộn** | Đã có 60%; thêm B1 + strip | **~2 giờ** | Thấp | **CŨ:** 13+ s (rớt 60% cú bấm), RAM **+96 MB** → **MỚI:** ~4,5 s đủ **10/10**, RAM **≤ 50 MB**, dải ảnh không giật! |
| **#4** | `L05` + `L07` | **Quyền vị trí "Gần đúng" (`COARSE` Android 12+) / Fix sai số 800–1.500 m** | Cần sửa `LocPort` + UI nhãn | **~2–3 giờ** | Thấp–Vừa | **CŨ:** 0/3 ảnh có vị trí (văng `SecurityException`/loại >500 m) → **MỚI:** 3/3 ảnh có **"Vị trí ước tính (±1 km)"**! |
| **#5** | `L03` + `F04` | **Mất sóng / Tắt vị trí → Chụp → Bấm "Tiếp tục" sang Editor ngay → Bật lại** | Capture đã có; mở sang Editor | **~2,5–3 giờ** | Vừa | **CŨ:** 0/2 ảnh có vị trí → **MỚI:** tự đổi icon vị trí xanh **2/2 ngay trên màn Editor**! |
| **#6** | `P01` + `P02` | **Lần chụp đầu tiên không bị lóe giả & không tự bóp cò + `ON_RESUME` từ Settings** | Cần sửa nhỏ `CaptureUI`/`VM` | **~1–1,5 giờ** | Rất thấp | **CŨ:** lóe trắng + 2 dialog + tự chụp mờ sàn nhà → **MỚI:** mượt, không lóe giả, quay về từ Settings tự bật chip! |
| **#7** | `C05` + `F05` + `C03` | **Chịu lỗi thao tác nhanh: Đổi camera sau chụp + Nhập ảnh PNG/HEIC lớn + Hủy từ Editor** | Cần sửa nhỏ | **~2 giờ** | Thấp | **CŨ:** rớt ảnh khi đổi cam / mất sạch nháp Editor / RAM +96 MB cho PNG → **MỚI:** bảo toàn 100% ảnh & nháp! |

### Kế hoạch thực thi an toàn (01/12 → 03/12, tổng ~13–16 giờ code + test)

- **Ngày 01–02/12 (Ưu tiên bắt buộc — Top #1, #2, #3, #4, ~8–10 giờ):**
  1. Sửa `AndroidDeviceLocationPort` (`L02` race-first bỏ `.awaitAll()`, `L06` recency-first & rút cache khi `captureOptimized`, `L05`/`L07` tách nhánh `fine` cho `GPS_PROVIDER` + trả `DeviceFix(point, accuracyMeters, ageMillis)` + tầng ước tính ≤ 2.000–3.000 m).
  2. Sửa `CaptureViewModel` (`L06`/`L10` rút `sessionFix` còn 30 s, chặn gia hạn sai & hủy thừa, kiểm tra `isLocationEnabled()`).
  3. Bổ sung `ResolutionSelector` 2560 px + đảo thứ tự & auto-scroll `LocketDraftStrip` + spinner nút "Tiếp tục" (`C01`).
  4. Chạy lại unit test + đo lặp 5–7 lượt trên RMX3370, lưu log CSV mới vào `docs/assets/perf/real-rmx3370/`.
- **Ngày 02–03/12 (Nâng tầm demo & vá an toàn — Top #5, #6, #7, ~5–6 giờ):**
  5. Tách `DraftLocationBackfillCoordinator` gắn bù xuyên sang Editor + bấm `"Chưa có vị trí"` để thử lại (`F04`, `L03`).
  6. Sửa `P01`/`P02` (lóe trắng giả, không auto-capture, `ON_RESUME` quyền vị trí), `C05` (khóa `ToggleLens` khi `inFlightCaptures`), `F05` (`DiscardDraft` từ Editor), `C03` (`ImageDecoder` cho PNG/WebP/HEIC + catch `OutOfMemoryError`).
  7. Quay video dự phòng cả bộ demo trên RMX3370; cập nhật `BAO-CAO.md`, slide và tập dượt ngày 03/12.

### Gợi ý ghép thành chuỗi Demo sân khấu (2 phút 30 — rõ hơn hẳn kịch bản 2 tấm cũ)

Mỗi mục mở bằng 1 câu theo khung **Vấn đề – Công cụ – Kỳ vọng** (góp ý G3 của thầy Lê Bá Cường):

1. **Màn 1 — Chụp liên hoàn 10 hóa đơn (`#3`, 45 s):** So sánh công tắc CŨ vs MỚI bằng script/tay bấm nhanh 10 tờ hóa đơn trên bàn → đọc toast `chụp→sẵn sàng` + số tấm bắt được + đối chiếu đỉnh RAM (`+96 → ≤ 50 MB`).
2. **Màn 2 — Trong nhà không cache (`#1`, 30 s):** Đẩy test provider chỉ có `network` (giả lập trong nhà tịt GPS) → CŨ xoay 12 s (hoặc báo không có) → MỚI gắn xanh sau ~1 s.
3. **Màn 3 — Đổi quán đột ngột (`#2`, 30 s):** Đẩy Quán A → chụp tấm 1 → 5 s sau đẩy Quán B → chụp tấm 2 → CŨ ghim cả 2 ở Quán A; MỚI tấm 1 Quán A, tấm 2 Quán B.
4. **Màn 4 — Quyền "Gần đúng" (`#4`) hoặc Tắt vị trí + Tiếp tục sang Editor (`#5`, 45 s):** Chọn 1 trong 2 tùy thời gian (hoặc chạy cả 2 nếu có 3 phút).

---

## 4. Phụ lục: Bộ lệnh `adb` tái hiện & Tài liệu tham khảo

### 4.1. Bảng lệnh `adb` tái hiện trên máy thật (RMX3370 — Android 13 / API 33)

> **Lưu ý riêng cho ColorOS (RMX3370):**
> - Trước buổi demo, kiểm thử trước nhóm lệnh `cmd location providers add-test-provider` trên RMX3370. Nếu ColorOS chặn shell tạo test provider, chạy thêm `adb shell appops set com.android.shell android:mock_location allow`, hoặc dùng app *Mock Location* cài sẵn trong *Tùy chọn nhà phát triển → Chọn ứng dụng vị trí giả* làm phương án dự phòng.
> - Sau khi thử nghiệm xong **nhớ gỡ test provider** (`remove-test-provider`) và khôi phục quyền (`pm grant`, `appops allow`, `user_rotation 0`).

| Kịch bản | Lệnh `adb` (PowerShell) | Yêu cầu Android |
| --- | --- | --- |
| **Chuyển CŨ / MỚI nhanh** | `adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity --ez capture false` (hoặc `true`) | Mọi bản (`benchmark`/`debug`) |
| **Tắt / Bật vị trí máy** | `adb shell cmd location set-location-enabled false` / `true` | Android 11+ (API 30+); API 28–29 dùng `settings put secure location_mode 0`/`3` |
| **Giả lập trong nhà (Network nhanh, GPS tịt)** | `adb shell cmd location providers add-test-provider gps`<br>`adb shell cmd location providers set-test-provider-enabled gps true`<br>`adb shell cmd location providers add-test-provider network`<br>`adb shell cmd location providers set-test-provider-enabled network true`<br>`adb shell cmd location providers set-test-provider-location network --location 21.0285,105.8542 --accuracy 35` | Android 12+ (API 31+) cho `--accuracy`; API 30 hỗ trợ lệnh không cờ `--accuracy` |
| **Giả lập đổi vị trí đột ngột (Quán A → Quán B)** | `adb shell cmd location providers set-test-provider-location gps --location 21.0285,105.8542 --accuracy 8`<br>*(chụp tấm 1, đợi 5 s)*<br>`adb shell cmd location providers set-test-provider-location gps --location 21.0332,105.7715 --accuracy 12` | Android 12+ (API 31+); Emulator dùng `adb emu geo fix 105.8542 21.0285` |
| **Giả lập fix sai số lớn (850 m)** | `adb shell cmd location providers set-test-provider-location network --location 21.0285,105.8542 --accuracy 850` | Android 12+ (API 31+) |
| **Dọn test provider** | `adb shell cmd location providers remove-test-provider gps`<br>`adb shell cmd location providers remove-test-provider network` | Android 11+ (API 30+) |
| **Chỉ cấp quyền `COARSE` (Gần đúng)** | `adb shell pm revoke com.billlocket.app android.permission.ACCESS_FINE_LOCATION`<br>`adb shell pm grant com.billlocket.app android.permission.ACCESS_COARSE_LOCATION` | Android 12+ (API 31+) |
| **Chặn quyền giữa phiên không kill app** | `adb shell appops set com.billlocket.app FINE_LOCATION ignore`<br>`adb shell appops set com.billlocket.app COARSE_LOCATION ignore` | Android 6+ (API 23+) |
| **Xoay ngang / dọc cưỡng bức** | `adb shell settings put system accelerometer_rotation 0`<br>`adb shell settings put system user_rotation 1` *(0 = dọc, 1 = ngang)* | Android 6+ (API 23+); API 30+ có thể dùng `wm user-rotation lock 1` |
| **Giả lập OS kill tiến trình nền (giữ back stack)** | `adb shell input keyevent KEYCODE_HOME`<br>`adb shell am kill com.billlocket.app` | Android 6+ (API 23+) |
| **Áp lực RAM & đo Native Heap** | `adb shell am send-trim-memory com.billlocket.app RUNNING_CRITICAL`<br>`adb shell dumpsys meminfo com.billlocket.app` | Android 6+ (API 23+) |
| **Xem log đo & kiểm tra tệp tạm rò rỉ** | `adb logcat -s PerfStats:I PerfCapture:I`<br>`adb shell run-as com.billlocket.app ls -la no_backup/media-staging` *(chỉ bản debug)* | Mọi bản |

### 4.2. Nguồn tài liệu kỹ thuật & nghiên cứu

1. Android Developers — *Retrieve the last known location & current location*: https://developer.android.com/develop/sensors-and-location/location/retrieve-current
2. Android Developers — *Request location permissions (Approximate vs Precise, Android 12+)*: https://developer.android.com/develop/sensors-and-location/location/permissions
3. Android Developers — *Access location in the background*: https://developer.android.com/develop/sensors-and-location/location/background
4. Android API Reference — `LocationManagerCompat.getCurrentLocation()`: https://developer.android.com/reference/androidx/core/location/LocationManagerCompat
5. Android API Reference — `Location` (`getAccuracy()`, `isMock()`, `getElapsedRealtimeNanos()`): https://developer.android.com/reference/android/location/Location
6. Android Developers — *CameraX `ImageCapture` & `CAPTURE_MODE_ZERO_SHUTTER_LAG`*: https://developer.android.com/reference/androidx/camera/core/ImageCapture
7. Android API Reference — `ResolutionSelector`: https://developer.android.com/reference/androidx/camera/core/resolutionselector/ResolutionSelector
8. Android API Reference — `ImageDecoder` (`setTargetSize`, `MEMORY_POLICY_LOW_RAM`, hỗ trợ JPEG/PNG/WebP/HEIF trên API 28+): https://developer.android.com/reference/android/graphics/ImageDecoder
9. Android Developers — *Access media files from shared storage (`ACCESS_MEDIA_LOCATION`, Photo Picker redaction)*: https://developer.android.com/training/data-storage/shared/media#location-media-captured
10. Android Developers — *Schedule tasks with WorkManager*: https://developer.android.com/topic/libraries/architecture/workmanager
11. GPS.gov — *GPS Accuracy (suy hao tín hiệu vệ tinh trong nhà)*: https://www.gps.gov/gps-accuracy
12. Jakob Nielsen (NN/g) — *Response Times: The 3 Important Limits* (0,1 s / 1 s / 10 s): https://www.nngroup.com/articles/response-times-3-important-limits/
13. Doherty Threshold (IBM 1982, ≤ 400 ms): https://lawsofux.com/doherty-threshold/
