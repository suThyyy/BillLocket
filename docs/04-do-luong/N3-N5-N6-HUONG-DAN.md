# Hướng dẫn đo N3, N5, N6 (mạng: đồng bộ danh sách, thông báo, tìm bạn)

Áp dụng cho bản `benchmark` (R8, cùng APK cho CŨ và MỚI) hoặc `debug`. Mọi công tắc nằm trong **BillLocket Perf** (PerfControlActivity), khối "Mạng (mở rộng)". Số liệu từng lần hiện ở mục "Lần đo gần đây" và trong `adb logcat -s PerfStats`. Không có số đo mẫu trong tài liệu này: số thật do người đo ghi lại trên thiết bị.

## 0. Chuẩn bị chung

1. Chạy backend `D:\ForIntern\BillLocket.Backend` (nhánh `feat/mo-rong`), cổng 5087. Máy thật thì chạy `adb reverse tcp:5087 tcp:5087`.
2. Trong app: Cài đặt → Tài khoản & máy chủ → kiểm tra địa chỉ máy chủ (emulator `http://10.0.2.2:5087`, máy thật `http://127.0.0.1:5087`) → đăng nhập (user seed `seed_demo@seed.billlocket.local` / `Demo@12345`).
3. Mạng giả lập (tùy chọn, mặc định tắt): bật "Giả lập mạng chậm" hoặc bấm **3G** (RTT 200 ms, xuống 3 Mbps, lên 1,5 Mbps). Interceptor chỉ có ở debug/benchmark/before.
4. Lệnh adb để đổi chế độ không cần chạm màn hình:

```
adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity --es syncMode FULL      # N3 CŨ
adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity --es syncMode ETAG      # N3 MỚI (SWR cũng có)
adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity --ez searchCancelCache false   # N6 CŨ
adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity --ez pushInsteadOfPolling false # N5 CŨ
adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity --ez throttle true      # 3G
adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity --ez all false          # tất cả CŨ
```

## 1. N3 — Đồng bộ danh sách (Bạn bè, Chia bill, Thông báo)

| Chế độ | Hành vi |
|---|---|
| FULL (CŨ) | Hiện vòng xoay, tải hết các trang, xóa rồi ghi lại cache, xong mới hiện |
| SWR | Hiện ngay từ Room, làm mới nền, cập nhật khi về |
| ETAG | Như SWR + gửi `If-None-Match` (trang đầu). 304 → không parse, không ghi DB |

Endpoint key trong `sync_state`: `friendships:<view>`, `share-bills:all`, `notifications:all`.

Các mẫu PerfStats:
- `bạn bè: TTFD <view>` / `chia bill: TTFD` — ms từ lúc mở màn tới khi danh sách đầu tiên hiện. Ở SWR/ETAG, nếu cache rỗng thì chờ lần làm mới đầu rồi mới tính (không tính màn trống).
- `bạn bè: tải <view> [200|304] <n> B`, `chia bill: tải [...]`, `thông báo: tải [...]` — thời gian đồng bộ và số byte body (cột "dòng" = byte).

Quy trình đề xuất: chọn chế độ → mở màn → quay lại → mở lại 10 lần → ghi trung vị TTFD và tổng byte. Lặp với 3G bật/tắt. Dữ liệu nên có ≥ 30 bạn để 1 trang có kích thước đáng kể.

## 2. N6 — Tìm bạn

- CŨ: mỗi ký tự gửi 1 request, header `X-Perf-Mode: legacy` (server tìm `LIKE '%q%'`), không hủy request cũ, kết quả về sau ghi đè.
- MỚI: debounce 300 ms, `flatMapLatest` hủy `Call` OkHttp thật, cache tiền tố phía client (chỉ khi kết quả trước có `complete=true`).
- **Trước khi đo CŨ** đặt `RateLimiting:UserSearchPerMinute = 1000` trong `appsettings.Local.json` của backend (mặc định 30/phút sẽ trả 429 làm nhiễu).
- PerfStats mỗi kết quả: `tìm bạn: "<q>" gửi=… hủy=… lệch=…` (thêm `(RAM)` khi trả từ cache). `lệch` = số lần kết quả của request cũ hơn tới UI sau kết quả mới hơn.
- Quy trình: gõ cùng một chuỗi (ví dụ `nguyen_a`) với nhịp đều, 10 lần mỗi chế độ, bật 3G để thấy rõ thứ tự về lộn xộn.

## 3. N5 — Thông báo: polling 30 s (CŨ) và FCM push (MỚI)

- CŨ (`pushInsteadOfPolling=false`): `NotificationPollWorker` (WorkManager OneTimeWork, ràng buộc có mạng, tag `sync`) gọi `GET /notifications` kèm `If-None-Match`, mục mới chưa đọc → thông báo hệ thống, rồi tự lên lịch lại sau 30 s. Lần đồng bộ đầu sau đăng nhập chỉ nạp cache, không bắn thông báo. PerfStats: `N5 poll [200|304] <n> B`.
- MỚI: không polling. FCM data message → hiện thông báo (gom nhóm theo `type`, thay thế theo `type:entityId`) → làm mới trang đầu danh sách tương ứng với `If-None-Match`. PerfStats: `N5 push <type>` với thời gian = lúc nhận − `createdAt` của thông báo (đọc từ `/notifications` sau khi làm mới). Hai đồng hồ (server và máy) có thể lệch; đồng bộ giờ máy trước khi đo.
- Không có Firebase (thiếu `google-services.json`) mà flag MỚI đang bật: PerfControlActivity hiện "Push chưa cấu hình", app không crash, nhưng sẽ không nhận được thông báo.

### Đo pin và mạng (30 phút mỗi chế độ, màn hình tắt)

```
adb shell dumpsys batterystats --reset
adb shell dumpsys netstats --reset    # nếu máy không hỗ trợ thì ghi số trước/sau
# ... để máy 30 phút, rút cáp USB nếu đo pin thật (hoặc: adb shell dumpsys battery unplug)
adb shell dumpsys batterystats com.billlocket.app > n5-<che-do>-battery.txt
adb shell dumpsys netstats detail | findstr /i billlocket > n5-<che-do>-net.txt
adb shell dumpsys jobscheduler | findstr /i billlocket      # số job WorkManager đã chạy
adb shell dumpsys battery reset
```

Các con số cần ghi: số lần thức dậy/job (polling ≈ 60 lần/30 phút), số byte rx/tx của uid app, mục "Estimated power use" của app, và độ trễ trung bình từ PerfStats. Lưu ý Doze sẽ giãn WorkManager khi máy nằm yên lâu: đây chính là nhược điểm của polling cần nêu.

## 4. Bật FCM (5 bước)

1. Vào https://console.firebase.google.com → tạo project (ví dụ `billlocket-dev`).
2. Thêm **2 ứng dụng Android** với applicationId `com.billlocket.app` (debug và benchmark) và `com.billlocket.app.before` (bản "Trước").
3. Tải `google-services.json` (file chứa cả hai client) → đặt vào `app/google-services.json`. File đã nằm trong `.gitignore`, không commit.
4. Build lại (`gradlew :app:assembleBenchmark`): Gradle tự áp plugin `com.google.gms.google-services` khi thấy file. Trong PerfControlActivity dòng thông báo sẽ đổi thành "FCM data message, không polling".
5. Backend: tạo khóa service account (Project settings → Service accounts → Generate new private key), trỏ `Fcm:CredentialPath` của backend tới file đó. Đăng nhập lại trên app để app gọi `PUT /devices/fcm-token`; đăng xuất thì app gọi `DELETE /devices/fcm-token` trước khi xóa JWT.

Quyền thông báo (Android 13+) được xin một lần ngay sau khi đăng nhập (màn Tài khoản). Kênh thông báo: "Bạn bè & chia bill".
