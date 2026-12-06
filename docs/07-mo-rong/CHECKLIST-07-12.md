# Checklist sáng 07/12 — chạy thử đầu-cuối và bắt đầu đo

> Code của Kịch bản 0 đã xong ngày 06/12 (xem `NHAT-KY.md`, mục "Mốc M1+M2").
> Hôm nay cần: **(1)** chạy thử toàn bộ trên thiết bị, **(2)** cắm Firebase, **(3)** chạy eval OCR, **(4)** bắt đầu đo.
> Mọi lệnh Gradle dùng `JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"`. Chạy `gradlew --stop` trước khi build bản đo (QĐ-40).

## 1. Tạo emulator (khoảng 15 phút)
Android Studio → Device Manager → Create Virtual Device:
- **Pixel 7**, system image **API 34 "Google Play"** x86_64. Bản Google Play bắt buộc để FCM chạy được.
- RAM 2–3 GB. Máy chỉ có 16 GB RAM nên đóng bớt Edge, Discord, Zalo khi chạy.
- Nếu Device Manager báo thiếu ảo hóa: bật Windows Hypervisor Platform trong "Turn Windows features on or off", rồi khởi động lại máy.

## 2. Chạy Backend trên laptop
```
cd D:\ForIntern\BillLocket.Backend          (nhánh feat/mo-rong)
dotnet ef database update --project BillLocket.Infrastructure --startup-project BillLocket.Api
dotnet run --project tools/BillLocket.Seed -- seed --users 10000   # tạo user demo seed_demo@seed.billlocket.local / Demo@12345
dotnet run --project BillLocket.Api --launch-profile http          # http://localhost:5087
```
Kiểm tra nhanh: `bash tools/smoke-friends.sh` và `bash tools/smoke-sharebill.sh` phải báo không có ca nào lỗi.

## 3. Cài app và chạy thử luồng chính
```
cd D:\ForIntern\BillLocket                 (nhánh feat/mo-rong)
gradlew :app:installDebug
```
- Emulator gọi `http://10.0.2.2:5087`. App tự chọn địa chỉ này; nếu không đúng thì sửa ở Cài đặt → Tài khoản & máy chủ.
- Máy thật cắm USB: chạy `adb reverse tcp:5087 tcp:5087` rồi dùng `http://127.0.0.1:5087`.

Đánh dấu từng bước khi chạy được. Hai người dùng: A trên emulator, B trên máy thứ hai (máy thật mượn, hoặc emulator thứ hai).

- [ ] Đăng ký A, B → đăng nhập được ngay (môi trường Dev tự xác thực email).
- [ ] A tìm B theo 2–3 ký tự đầu của username → gửi lời mời. B thấy trong tab Lời mời đến → Chấp nhận.
- [ ] Bạn bè hiện ở cả hai bên. Mở lại màn Bạn bè: danh sách hiện ngay từ cache. Xem log `PerfStats` có `304`.
- [ ] A tạo một giao dịch chi 300.000 ₫ → "Chia hóa đơn" → chọn B → **Chia đều** → Tạo.
- [ ] Thử **Tùy chỉnh**: sửa một ô, các ô còn lại tự chia lại; tổng lệch thì nút Tạo bị khóa.
- [ ] B thấy bill (polling 30 s ở chế độ CŨ, hoặc push nếu đã có Firebase) → "Tôi đã trả". A xác nhận → bill chuyển "Đã xong".
- [ ] Hộp thông báo của A và B có đủ các sự kiện; đánh dấu đã đọc được.
- [ ] Đăng xuất A, đăng nhập user khác: **không còn thấy** bạn bè hay bill của A.
- [ ] **KHÔNG chạy `connectedDebugAndroidTest` trên máy có dữ liệu thật: lệnh này gỡ app khi xong và xóa sạch dữ liệu.** Chỉ chạy trên emulator. Migration Room 2→4 đã kiểm chứng trên bản dữ liệu 50k thật (NHAT-KY Phase 6.2).
- Lỗi nào thì ghi vào `NHAT-KY.md` mục "Phase 6 — chạy thử đầu-cuối" (gồm bước, log, ảnh chụp màn hình), rồi báo LEAD.

## 4. Cắm Firebase (khoảng 20 phút)
1. console.firebase.google.com → tạo project "BillLocket".
2. Add app Android: `com.billlocket.app`, rồi add thêm `com.billlocket.app.before`. Tải **một** file `google-services.json` có cả 2 app, đặt vào `D:\ForIntern\BillLocket\app\google-services.json`. File này đã nằm trong gitignore, **không commit**.
3. Project settings → Service accounts → Generate new private key. Lưu file JSON **ngoài repo**, ví dụ `D:\Secrets\billlocket-fcm.json`.
4. Tạo `BillLocket.Api/appsettings.Local.json` với nội dung `{ "Fcm": { "CredentialPath": "D:\\Secrets\\billlocket-fcm.json" } }`, rồi chạy lại API.
5. Build lại app. Trong PerfControlActivity bật `pushInsteadOfPolling`. Cho A mời B → B phải nhận push trong vài giây.

## 5. Eval OCR (Lã Quân)
- Vào mạng nội bộ, kiểm tra `curl -s -m 5 http://10.0.1.216:8000/v1/models`.
- Gom ≥30 ảnh (hóa đơn và ảnh thường, đã che thông tin cá nhân) vào `D:\billlocket-ai-service\eval-data\` kèm `labels.csv` (có cột `item_count`).
- Chạy `scripts/eval_receipts.py` hai lần: cấu hình CŨ (mặc định) và MỚI (`AI_RECEIPT_COMPACT_SCHEMA=true`, `AI_SKIP_REENCODE=true`). Lưu CSV vào `docs/perf/`.
- Chỉ bật compact schema làm mặc định nếu `exact_amount` không giảm và `silent_wrong = 0` (QĐ-16).

## 6. Bộ thử Quick Entry thứ ba (mỗi thành viên, 10 phút)
- Mỗi người gõ 10 câu ghi chi tiêu **thật của mình** theo đúng định dạng file `app/src/test/resources/quick_entry_vi_holdout_120.json`.
- Gửi cho LEAD gộp thành `quick_entry_vi_team_40.json`. Bộ này dùng để chấm quy tắc v2 một cách sạch (QĐ-30).

## 7. Đo (bắt đầu từ chiều 07/12, theo phân công mục 11.2 của kế hoạch)
| Bài | Người | Hướng dẫn | Ghi chú |
|---|---|---|---|
| N1, N2 app | TV4 | `docs/04-do-luong/N1-N2-HUONG-DAN.md` | n ≥ 10, ảnh 12 MP thật |
| N2 server | Lã Quân | README AI service (eval + Server-Timing) | Cần vm-01 |
| N3, N6 | TV3 | `docs/04-do-luong/N3-N5-N6-HUONG-DAN.md` | Bật preset mạng 3G. Khi đo N6 chế độ CŨ đặt `RateLimiting:UserSearchPerMinute=1000` (QĐ-19) |
| N5 | TV4 | như trên | Ưu tiên máy thật. Đo trên emulator thì không báo mAh (QĐ-12) |
| Server N6/N3 | Thy | `BillLocket.Backend/docs/perf/README.md` | Đã có số cho N6. Bổ sung ETag/304 với 10k bản ghi |

- Ghi rõ model máy, phiên bản Android, n, trung vị, min–max.
- CSV và log thô lưu vào `docs/04-do-luong/ket-qua/<bai>/`.
