# Kịch bản demo BillLocket: một app, công tắc CŨ/MỚI

Demo chạy trên **một điện thoại**, **một app** (`app-benchmark.apk`, gói `com.billlocket.app`), bộ dữ liệu **D2b = 20.000 giao dịch**. Công tắc nằm trong app **"BillLocket Perf"**. Mỗi đoạn đi theo một mạch: **nói vấn đề → gạt CŨ, làm thao tác, đọc toast → gạt MỚI, làm lại, đọc toast**.

Số dạng `{{SO:…}}` là chỗ chờ số đo đợt 2, lead điền sau (cùng tên với Bảng 4.9 trong báo cáo). Chưa điền thì **không đọc**, chỉ đọc số trên toast.

Cách đo từng đoạn: [HUONG-DAN-DO.md](../04-do-luong/HUONG-DAN-DO.md) §11. Cơ chế: [GHI-CHU-DOT-2.md](../04-do-luong/GHI-CHU-DOT-2.md).

## 0. Thời lượng và thứ tự

| # | Đoạn | Công tắc | Thời lượng | Bản 5 phút | Bản 3 phút |
| --- | --- | --- | --- | --- | --- |
| 1 | Tìm "tien dien" | Tất cả CŨ / Tất cả MỚI | 0:45 | ✔ | ✔ |
| 2 | Lướt lịch sử | Tìm kiếm: một lần 200 dòng / Paging 3 | 0:40 | | |
| 3 | Bấm Lưu khi có widget | Bấm Lưu | 1:00 | ✔ | ✔ |
| 4 | Chụp liền 10 hóa đơn | Chụp ảnh | 1:00 | ✔ | ✔ |
| 5 | Mở màn chụp | Chụp ảnh | 0:30 | | |
| 6 | Trong nhà, GPS yếu | Vị trí khi chụp | 1:00 | | |
| 7 | Đổi chỗ đột ngột | Vị trí khi chụp | 1:30 | ✔ | |
| 8 | Vị trí gần đúng | Vị trí khi chụp | 1:00 | | |
| 9 | Tắt rồi bật định vị | Vị trí khi chụp | 1:15 | | |
| 10 | Khởi động lạnh | Khởi động | 0:45 | | |
| 11 | R8 (chiếu số, không gạt được) | — | 0:20 | | |
| 12 | Bằng chứng `EXPLAIN QUERY PLAN` | — | 0:30 | ✔ | |
| | **Tổng** | | **10:15** | **4:45** | **2:45** |

Mặc định chạy **bản 5 phút**. Đoạn còn lại để trả lời khi thầy hỏi "case kia demo thế nào".

## 1. Chuẩn bị máy (D−1)

> **Cảnh báo:** `com.billlocket.app` trùng gói với BillLocket thường. Nạp dữ liệu sẽ **xóa toàn bộ giao dịch** đang có. Chỉ làm trên máy dành riêng cho demo.

PowerShell tại gốc repo (đặt `JAVA_HOME`, `ANDROID_HOME` theo [HUONG-DAN-DO.md](../04-do-luong/HUONG-DAN-DO.md) §1.1):

```powershell
.\gradlew.bat :app:assembleBenchmark
adb install -r app\build\outputs\apk\benchmark\app-benchmark.apk

# Nạp D2b (màn Perf chỉ có nút 1k / 10k / 50k nên 20k phải nạp bằng adb)
adb shell am start -W -n com.billlocket.app/.perf.PerfSeedActivity --ei count 20000 --el seed 42 --ez confirmWipe true
adb logcat -d -s PerfSeed:I        # chờ dòng PERF_SEED_DONE

# Thư mục nhận kết quả khi chạy script lúc demo, để không ghi đè số đo thật
New-Item -ItemType Directory -Force docs\assets\perf\demo
```

Trên điện thoại:

1. Mở **"BillLocket Perf"**: bấm **"Tất cả MỚI"**, bật **"Hiện thời gian bằng toast"**.
2. **Đặt widget:** nhấn giữ màn hình chính → Widget → BillLocket, đặt **3–4 widget** (giao dịch mới nhất, hôm nay, tuần này). Không có widget thì đoạn 3 không thấy khác biệt.
3. Cấp quyền camera và vị trí **chính xác**. Mở màn chụp, kiểm tra chip **"Vị trí bật"**.
4. Pin > 50%, khóa xoay, độ sáng cố định, bật Wi-Fi, đóng app nền. Tắt màn hình khóa tự động (script cần màn hình mở).
5. Để sẵn **10 hóa đơn** (hoặc một xấp giấy) cạnh nhau.
6. Chiếu màn hình điện thoại lên máy chiếu, thử đọc toast ở cuối phòng.
7. Chạy thử đoạn 6–9 một lần trong đúng phòng báo cáo.

### Gạt công tắc

Gạt trong "BillLocket Perf" hoặc bằng adb. Nút **"Mở BillLocket"** ở cuối màn Perf mở lại app.

| Tên trên màn hình (MỚI / CŨ) | Extra adb | Sau khi gạt |
| --- | --- | --- |
| "Chế độ TỐI ƯU (mới)" / "Chế độ CŨ (trước tối ưu)" | `optimized` | Dùng ngay |
| "Tìm kiếm: FTS (chỉ mục toàn văn)" / "Tìm kiếm: LIKE '%…%'" (chỉ hiện khi chế độ tối ưu) | `fts` | Dùng ngay |
| "Lịch, widget & bản đồ: SQL + lọc phát lại" / "Lịch, widget & bản đồ: cách CŨ" | `aggregation` | Mở lại màn hình |
| "Tìm kiếm: Paging 3 (keyset)" / "Tìm kiếm: một lần 200 dòng (CŨ)" | `paging` | Mở lại Tìm kiếm |
| "Khởi động: MỚI" / "Khởi động: CŨ" | `deferredStartup` | **Buộc dừng app** |
| "Chụp ảnh: MỚI (không chờ)" / "Chụp ảnh: CŨ (chờ xử lý)" | `capture` | Mở lại màn chụp |
| "Vị trí khi chụp: MỚI" / "Vị trí khi chụp: CŨ" | `location` | Mở lại màn chụp |
| "Bấm Lưu: MỚI (không chờ widget)" / "Bấm Lưu: CŨ (chờ widget)" | `save` | Dùng ngay |
| Nút "Tất cả CŨ" / "Tất cả MỚI" | `all` | Theo từng công tắc ở trên |

```powershell
adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity --ez all false     # Tất cả CŨ
adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity --ez all true      # Tất cả MỚI
adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity --ez save false    # một công tắc
```

Toast hiện `tên phép đo (chế độ): N ms`. Số **dòng** (ảnh, lần bind, mét, số lệnh SQL…) chỉ có ở mục **"Lần đo gần đây"** của màn Perf, dạng `tên · chế độ — N ms · M dòng`. Danh sách này mất khi app bị buộc dừng.

**Quy tắc:** mỗi đoạn chỉ gạt công tắc của đoạn đó; xong đoạn thì trả về **MỚI**.

## 2. Các đoạn demo

### Đoạn 1 — Tìm "tien dien" (0:45)

- **Vấn đề:** "Người dùng sáu năm gõ không dấu để tìm tiền điện: app cũ chờ lâu mà không ra."
- **CŨ:** "Tất cả CŨ" → Tìm kiếm → gõ `tien dien`. Đọc toast `search (CŨ): … ms`; kết quả trống hoặc thiếu.
- **MỚI:** "Tất cả MỚI" → mở lại Tìm kiếm, gõ y hệt. Đọc toast `search (SQL+FTS): … ms`; ra "Tiền điện".
- **Số tham chiếu** (S8, bản debug, DB trong bộ nhớ), từ không có ở 20k: 1.145 → 17,8 ms. Toast đo trên DB thật nên khác.
- **Chốt:** "FTS4 là chỉ mục đảo, chi phí không còn theo số năm lịch sử."

### Đoạn 2 — Lướt lịch sử (0:40)

- **Vấn đề:** "App cũ gọi một lần, tối đa 200 dòng; muốn xem cũ hơn thì không được."
- **CŨ:** gạt "Tìm kiếm: một lần 200 dòng (CŨ)" và "Chế độ CŨ (trước tối ưu)" → Tìm kiếm để trống, vuốt xuống: hết ở dòng 200. Toast `page (CŨ): … ms`.
- **MỚI:** gạt lại hai công tắc → vuốt qua dòng 200 vẫn tải thêm. Toast `page (SQL+FTS): … ms` mỗi trang.
- **Số tham chiếu** (S8): `page(all, 50)` ở 20k 1.144 → 21,2 ms.

### Đoạn 3 — Bấm Lưu khi có widget (1:00)

- **Vấn đề:** "Đặt widget lên màn hình chính thì bấm Lưu xong app đứng chờ widget vẽ lại."
- **Kiểm tra trước:** widget đã đặt.
- **CŨ:** gạt **"Bấm Lưu: CŨ (chờ widget)"** → Home → nút "Ghi lại" → "Bỏ qua ảnh" → nhập `35000` → **"Lưu giao dịch"**. Đọc hai toast `bấm Lưu→chi tiết (CŨ)` và `làm mới widget (CŨ)`.
- **MỚI:** gạt **"Bấm Lưu: MỚI (không chờ widget)"**, làm lại. Màn chi tiết mở trước, toast `làm mới widget (MỚI)` tới sau; về Home thấy widget đã đổi.
- **Số:** bấm Lưu→chi tiết {{SO:bấm Lưu→chi tiết:CŨ}} → {{SO:bấm Lưu→chi tiết:MỚI}} ms, với {{SO:bấm Lưu: số widget:MỚI}} widget.
- **Chốt:** "Việc làm mới widget vẫn chạy đủ, chỉ không còn chặn người dùng."
- **Nếu hỏi về dữ liệu lớn:** chiếu Bảng 4.6 (lưu rồi tính lại ở 50k: 12.228,57 → 93,67 ms, S8).

### Đoạn 4 — Chụp liền 10 hóa đơn (1:00)

- **Vấn đề:** "Ở quầy thu ngân bấm liền tay, app cũ nuốt cú bấm vì còn bận xử lý ảnh trước."
- **CŨ:** gạt **"Chụp ảnh: CŨ (chờ xử lý)"** → mở màn chụp → bấm liên tục đến khi đủ **10 ảnh**. Đọc toast `bấm bị bỏ qua`, `chụp 10 ảnh: tổng (CŨ)`, `chụp 10 ảnh: xử lý xong (CŨ)`. Thoát, chọn "Bỏ".
- **MỚI:** gạt **"Chụp ảnh: MỚI (không chờ)"** → mở lại màn chụp, làm y hệt. Thấy ô chờ ở cuối dải ảnh, dải tự cuộn.
- **Số lần bấm bị bỏ qua:** mở màn Perf, đọc cột "dòng" của `bấm bị bỏ qua`.
- **Số:** tổng {{SO:chụp 10 ảnh: tổng:CŨ}} → {{SO:chụp 10 ảnh: tổng:MỚI}} ms; xử lý xong {{SO:chụp 10 ảnh: xử lý xong:CŨ}} → {{SO:chụp 10 ảnh: xử lý xong:MỚI}} ms; bỏ qua {{SO:bấm bị bỏ qua:CŨ}} → {{SO:bấm bị bỏ qua:MỚI}} lần.
- **Số đợt 1** (nếu cần): chụp→sẵn sàng 1.300 → 455 ms.
- **Chốt:** "Mở nút khi cảm biến đã chốt ảnh; việc nặng xếp hàng ở nền."

### Đoạn 5 — Mở màn chụp (0:30)

- **Vấn đề:** "Mở màn chụp, khung ngắm lên chậm vì camera bị gắn hai lần."
- **CŨ / MỚI:** gạt "Chụp ảnh", từ Home bấm "Ghi lại". Đọc toast `mở camera→khung ngắm`; màn Perf cho số lần bind (cột "dòng": CŨ 2, MỚI 1).
- **Số:** {{SO:mở camera→khung ngắm:CŨ}} → {{SO:mở camera→khung ngắm:MỚI}} ms.

> **Đoạn 6–9** dùng script ở chế độ demo (`-OutRoot demo`). Script tự gạt công tắc, bấm chụp, in kết quả, rồi **trả máy về trạng thái cũ và công tắc về MỚI**. Màn hình phải đang mở; toạ độ nút chụp đặt cho RMX3370. Nếu PowerShell chặn script: `powershell -ExecutionPolicy Bypass -File <script> …`.

### Đoạn 6 — Trong nhà, GPS yếu (1:00)

- **Vấn đề:** "Trong nhà GPS không trả, app cũ vẫn đợi đủ 12 giây dù mạng đã có vị trí."
- **Giả lập:** GPS giả im lặng, network trả vị trí (±35 m) sau khoảng 0,5 s.

```powershell
.\tools\perf-location-indoor.ps1 -Mode old -Rounds 1 -SettleSeconds 8 -OutRoot demo
.\tools\perf-location-indoor.ps1 -Mode new -Rounds 1 -SettleSeconds 8 -OutRoot demo
```

- **Đọc:** toast `vị trí: lấy fix`, nhãn trên ảnh; script in "đã gắn = …/3".
- **Số:** lấy fix {{SO:vị trí trong nhà: lấy fix:CŨ}} → {{SO:vị trí trong nhà: lấy fix:MỚI}} ms; ảnh có vị trí {{SO:vị trí trong nhà: ảnh có vị trí:CŨ}} → {{SO:vị trí trong nhà: ảnh có vị trí:MỚI}}.
- **Chốt:** "Nguồn nào đủ tốt thì dùng ngay và tắt GPS."

### Đoạn 7 — Đổi chỗ đột ngột (1:30)

- **Vấn đề:** "Chụp ở quán A, sang quán B cách khoảng 7,9 km chụp tiếp: ảnh vẫn ghim ở quán A."
- **Giả lập:** A = Hồ Gươm `21.028511,105.854200`; B = Mỹ Đình `21.028200,105.778000`.

```powershell
.\tools\perf-location-move.ps1 -Mode old -SettleSeconds 8 -OutRoot demo
.\tools\perf-location-move.ps1 -Mode new -SettleSeconds 8 -OutRoot demo
```

- **Đọc:** dòng "ảnh 2: cách A …, cách B …"; ở MỚI có toast `vị trí: đã sửa` và nhãn **"Đã cập nhật vị trí"**.
- **Số:** ảnh 2 đúng nơi {{SO:đổi chỗ: ảnh 2 đúng nơi:CŨ}} → {{SO:đổi chỗ: ảnh 2 đúng nơi:MỚI}}; sửa sau {{SO:đổi chỗ: đã sửa vị trí:MỚI}} ms.
- **Chốt:** "Ưu tiên vị trí mới; chỉ sửa khi lệch lớn hơn sai số và vị trí mới đủ tin."

Làm tay (khi script lỗi), gạt công tắc "Vị trí khi chụp" rồi:

```powershell
adb shell appops set com.android.shell android:mock_location allow
foreach ($p in 'gps','network','fused') {
  adb shell cmd location providers add-test-provider $p
  adb shell cmd location providers set-test-provider-enabled $p true
}
function Push-Loc($loc, $seconds) {          # đẩy vị trí giả mỗi giây
  1..$seconds | ForEach-Object {
    foreach ($p in 'gps','network','fused') { adb shell cmd location providers set-test-provider-location $p --location $loc --accuracy 8 }
    Start-Sleep 1
  }
}
Push-Loc '21.028511,105.854200' 12     # trong lúc này: mở màn chụp, chụp ảnh 1
Push-Loc '21.028200,105.778000' 20     # chờ vài giây rồi chụp ảnh 2

foreach ($p in 'gps','network','fused') { adb shell cmd location providers remove-test-provider $p }
adb shell appops set com.android.shell android:mock_location default
```

### Đoạn 8 — Chỉ cấp "vị trí gần đúng" (1:00)

- **Vấn đề:** "Người dùng chọn vị trí gần đúng vì riêng tư: app cũ không gắn được ảnh nào."
- **Giả lập:** thu hồi quyền chính xác, giữ quyền gần đúng; network giả trả vị trí. Muốn dùng Wi-Fi/BTS thật thì thêm `-RealProviders`.

```powershell
.\tools\perf-location-coarse.ps1 -Mode old -SettleSeconds 8 -OutRoot demo
.\tools\perf-location-coarse.ps1 -Mode new -SettleSeconds 8 -OutRoot demo
```

- **Đọc:** "đã gắn = …/3" và nhãn ảnh; MỚI hiện **"Vị trí ước tính (±…)"** khi sai số > 500 m.
- **Vì sao thấy ±2 km:** vị trí giả đẩy ±35 m, nhưng Android làm mờ vị trí trước khi giao cho app chỉ có quyền gần đúng. Tập dượt để xác nhận nhãn hiện đúng trên máy demo.
- **Số:** ảnh có vị trí {{SO:vị trí gần đúng: ảnh có vị trí:CŨ}} → {{SO:vị trí gần đúng: ảnh có vị trí:MỚI}}.
- **Làm tay:** `adb shell pm revoke com.billlocket.app android.permission.ACCESS_FINE_LOCATION` (app bị đóng, mở lại), chụp 2 ảnh; xong `adb shell pm grant com.billlocket.app android.permission.ACCESS_FINE_LOCATION`.

### Đoạn 9 — Tắt định vị, chụp, rồi bật lại (1:15)

- **Vấn đề:** "Quên bật định vị, chụp xong mới bật: app cũ không bao giờ gắn lại."

```powershell
.\tools\perf-capture-late-location.ps1 -Mode old -SettleSeconds 15 -OutRoot demo
.\tools\perf-capture-late-location.ps1 -Mode new -SettleSeconds 15 -OutRoot demo
```

- **Đọc:** nhãn trên 2 ảnh và toast `vị trí: đã gắn`.
- **Số:** ảnh có vị trí {{SO:bật lại định vị sau 8 s: ảnh có vị trí:CŨ}} → {{SO:bật lại định vị sau 8 s: ảnh có vị trí:MỚI}}.
- **Làm tay:** `adb shell cmd location set-location-enabled false` → chụp 2 ảnh → chờ 8 giây → `… set-location-enabled true` (hoặc dùng Cài đặt nhanh). Để định vị tắt khoảng 25 giây ở MỚI sẽ thấy "Chưa có vị trí · Chạm để thử lại", bật định vị vẫn gắn bù.

### Đoạn 10 — Khởi động lạnh (0:45)

- **Vấn đề:** "Mỗi lần mở, app cũ chạy lại 60 lệnh SQL và lên lịch tác vụ nền ngay trên luồng chính."
- **CŨ:** gạt **"Khởi động: CŨ"** → buộc dừng → mở app → đọc toast `khởi động: db.onOpen (CŨ)` và `khởi động: lên lịch WorkManager (CŨ/main)`.
- **MỚI:** gạt **"Khởi động: MỚI"** → buộc dừng → mở app **một lần để đóng dấu** → buộc dừng, mở lại → đọc toast.
- **Số lệnh SQL:** màn Perf, cột "dòng" của `khởi động: db.onOpen` (CŨ 60, MỚI 0). Mở "BillLocket Perf" **không** buộc dừng giữa chừng.

```powershell
adb shell am force-stop com.billlocket.app
adb shell am start -W -n com.billlocket.app/.MainActivity
```

- **Số:** db.onOpen {{SO:khởi động: db.onOpen:CŨ}} → {{SO:khởi động: db.onOpen:MỚI}} ms; TTFD {{SO:khởi động lạnh: TTFD:CŨ}} → {{SO:khởi động lạnh: TTFD:MỚI}} ms.
- **Không hứa nhìn thấy bằng mắt.** Đọc toast.

### Đoạn 11 — R8 (0:20, chiếu slide)

- **Nói:** "R8 là thuộc tính lúc build, không gạt được trên một APK, nên nhóm chiếu số đo: A1 → A2a TTFD 606 → 448 ms, khoảng min–max không chồng."
- Không nói "Tất cả CŨ" là bản trước R8.

### Đoạn 12 — `EXPLAIN QUERY PLAN` (0:30)

- Chiếu hai khối chữ từ `docs/assets/perf/final-emulator-api34/explain-query-plan.txt`:
  - Trước (`legacy_listActive`): `SEARCH transactions USING INDEX …deleted_at…` rồi `USE TEMP B-TREE FOR ORDER BY`.
  - Sau (`page_new_all`): `SCAN t USING INDEX index_transactions_occurred_at_id`, **hết** `TEMP B-TREE`.
- **Chốt:** "ORDER BY khớp index nên SQLite đi dọc index và dừng sau LIMIT."

## 3. Dọn máy sau demo (hoặc sau khi một đoạn lỗi)

```powershell
foreach ($p in 'gps','network','fused') { adb shell cmd location providers remove-test-provider $p }
adb shell appops set com.android.shell android:mock_location default
adb shell pm grant com.billlocket.app android.permission.ACCESS_COARSE_LOCATION
adb shell pm grant com.billlocket.app android.permission.ACCESS_FINE_LOCATION
adb shell cmd location set-location-enabled true
adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity --ez all true
```

## 4. Phương án dự phòng

Quay và chụp sẵn khi tập dượt, lưu cả trên máy tính và USB:

```powershell
adb shell screenrecord --time-limit 120 /sdcard/demo-doan4.mp4    # Ctrl+C để dừng sớm
adb pull /sdcard/demo-doan4.mp4
adb shell screencap -p /sdcard/demo-doan3-cu.png; adb pull /sdcard/demo-doan3-cu.png
```

Mỗi đoạn cần: 1 video, ảnh chụp toast CŨ và MỚI.

| Sự cố | Xử lý |
| --- | --- |
| Toast không hiện | Mở màn Perf, đọc "Lần đo gần đây"; kiểm tra công tắc toast |
| Script lỗi hoặc không thấy nút | Chạy khối dọn máy §3, chiếu video; không sửa script tại chỗ |
| Định vị phòng học chậm (đoạn 9) | Chờ tối đa 20 giây, rồi chiếu số và ảnh chụp sẵn |
| App văng, mất dữ liệu | Chiếu video; không nạp lại 20k giữa buổi |
| Máy chiếu lỗi | Chiếu slide: tìm kiếm 7, lịch sử 6, Lưu 8 và 13, chụp 9–11, vị trí 12, khởi động 13, EQP 6 |
| Thầy bảo "demo nhanh" | Chạy bản 3 phút: đoạn 1, 3, 4 |

Mang theo: điện thoại đã sạc, cáp, `app-benchmark.apk` trên USB, video dự phòng.

## 5. Ai cũng phải chạy được

Thầy có thể gọi **bất kỳ ai**. Mỗi người tự chạy trọn §1 → §3 ít nhất một lần có bấm giờ; ba lượt tập dượt xoay vai **thao tác / nói / bấm giờ và dự phòng**.

| Việc | [Họ tên 1] | [Họ tên 2] | [Họ tên 3] |
| --- | --- | --- | --- |
| Cài app, nạp 20k, đặt widget, bật toast | ☐ | ☐ | ☐ |
| Gạt đúng công tắc, biết cái nào phải mở lại màn hoặc buộc dừng | ☐ | ☐ | ☐ |
| Chạy bản 5 phút đúng giờ; rút còn 3 phút | ☐ | ☐ | ☐ |
| Chạy được script đoạn 6–9 và khối dọn máy | ☐ | ☐ | ☐ |
| Nói được vấn đề của từng đoạn không nhìn giấy | ☐ | ☐ | ☐ |
| Giải thích "CŨ của vị trí" là bản trước đợt chụp 1 | ☐ | ☐ | ☐ |
| Chuyển sang video dự phòng trong 10 giây | ☐ | ☐ | ☐ |

## 6. Điểm chưa chắc, kiểm tra khi tập dượt

- Số đợt 2 chưa điền; thời lượng các đoạn, nhất là đoạn dùng script, là ước lượng chưa bấm giờ.
- Một APK nên "CŨ" là nhánh mã cũ trong cùng bản build: **vẫn có R8** và cùng lược đồ DB.
- Số S8 đo bản debug với DB trong bộ nhớ, chỉ so tương đối; toast sẽ khác.
- Đoạn 6–8 dùng vị trí giả: minh họa logic chọn vị trí, không phải chất lượng sóng thật.
- Xác nhận đoạn 1: ở CŨ, `tien dien` không ra "Tiền điện".
