# Bàn giao đợt 3: bạn bè, chia hóa đơn, thông báo và AI

Ngày 08/12/2026. Gửi Quân và Hải. Hạn nộp: **thứ Sáu 11/12/2026**.

File này **chỉ ghi phần mới** so với [BAN-GIAO-DOT-2.md](BAN-GIAO-DOT-2.md). Truy vấn 50.000 giao dịch, khởi động, chụp ảnh, định vị và bấm Lưu nằm ở hai file bàn giao trước.

**Đọc theo thời gian bạn có:**

| Có | Đọc |
|---|---|
| 10 phút | Mục 1 và 2: đợt này thêm gì, dùng thế nào |
| 1 giờ | Thêm mục 3 và 4: cơ chế, từng tối ưu và số đo |
| Trước khi sửa code hoặc vấn đáp | Mục 5 đến 9 |

## 1. Đợt 3 làm gì

Đến đợt 2, BillLocket gần như chỉ chạy trên một máy. Đợt 3 thêm phần kết nối, nhưng **sổ chi tiêu cá nhân vẫn nằm trên điện thoại** và vẫn dùng được khi không đăng nhập, không có mạng.

Câu chuyện để demo:

> Chụp hóa đơn → AI điền số tiền → lưu giao dịch → chia cho bạn → bạn nhận thông báo → bạn báo đã trả → mình xác nhận → hóa đơn "Đã xong".

### 1.1. Chức năng

| Nhóm | Mới ở đợt 3 | Đã có từ trước |
|---|---|---|
| Tài khoản | Màn đăng nhập, đăng ký, đăng xuất trên app | API đăng nhập ở backend |
| Bạn bè | Tìm theo tên người dùng, mời, chấp nhận, từ chối, xóa bạn | Mới có phần khung ở backend |
| Chia hóa đơn | Toàn bộ: chia đều, chia tùy chỉnh, báo đã trả, xác nhận, hủy | Một bảng trống |
| Thông báo | Toàn bộ: đẩy qua Firebase (FCM) và hộp thông báo trong app | Không có |
| AI | Chạy được với Gemini, cache kết quả, nhập nhanh xử lý trên máy trước, bỏ số tiền ngoại tệ | Đọc hóa đơn và nhập nhanh bằng câu, qua model Qwen trên `vm-01` |

Như vậy **AI không phải làm mới từ đầu**. Đợt 3 làm cho nó nhẹ hơn, ít phải gọi hơn, chạy được ngoài mạng nội bộ và có số đo.

### 1.2. Sáu tối ưu

Đo ngày 07/12 trên RMX3370, bản benchmark, 50.005 giao dịch. Riêng N2 và N4 đo ở máy chủ hoặc bằng unit test.

| Mã | Tối ưu | CŨ → MỚI |
|---|---|---|
| N1 | Chuẩn bị ảnh gửi AI | 147 → 78 ms; bộ nhớ đỉnh tăng thêm 72.709 → 20.706 KB; dung lượng gửi 412.994 → 235.197 byte |
| N2 | Bớt gọi AI | 95/120 câu nhập nhanh (79,2%) xử lý ngay trên máy, không câu nào sai số tiền |
| N3 | Mở danh sách bạn | Trên 3G giả lập: 538,5 → 29 ms; dữ liệu tải qua 12 lần mở: 258.096 → 0 byte |
| N4 | Tạo hóa đơn không chờ gửi thông báo (chỉ ở máy chủ) | Nhóm 20 người: 2.035 → 23 ms, **với giả định mỗi lần gửi mất 100 ms** |
| N5 | Nhận thông báo khi tắt màn hình | Nhận được 0/5 → 5/5, trễ trung vị 2,2 giây |
| N6 | Tìm bạn | Gõ nhanh 10 ký tự: 9 → 1 request; SQL Server đọc 2.287 → 15 trang |

### 1.3. Code nằm ở đâu

| Repo | Nhánh | Bắt đầu đợt 3 từ |
|---|---|---|
| [BillLocket](https://github.com/suThyyy/BillLocket) (app Android) | `feat/mo-rong` | `88bad6c` (= `ttpm`) |
| [BillLocket-backend](https://github.com/suThyyy/BillLocket-backend) (.NET 10, SQL Server) | `feat/mo-rong` | `51fea09` (= `master`) |
| [billlocket-ai-service](https://github.com/suThyyy/billlocket-ai-service) (FastAPI, Private, cần chấp nhận lời mời) | `feat/mo-rong` | `c14b2fd` (= `main`) |

**Cả ba repo phải `git checkout feat/mo-rong`.** Nhánh mặc định là bản cũ.

```
git diff 88bad6c..origin/feat/mo-rong --stat -- app        # app
git diff origin/master..origin/feat/mo-rong --stat         # backend
git diff origin/main..origin/feat/mo-rong --stat           # AI
```

## 2. Dùng thử từng chức năng

**Cài đặt và chạy:** làm theo `HUONG-DAN.md` trong thư mục `BillLocket-Setup` Thy gửi riêng. Thư mục đó có key thật, không commit.

### 2.1. Chuẩn bị hai người dùng

Chia hóa đơn cần hai tài khoản trên **cùng một backend**. Cách dễ nhất là một laptop chạy backend, nối với điện thoại thật (A) và một emulator hoặc điện thoại thứ hai (B).

- Điện thoại thật: cắm cáp, chạy `adb reverse tcp:5087 tcp:5087` và `adb reverse tcp:8100 tcp:8100`, trong app dùng `127.0.0.1`.
- Emulator: trong app dùng `10.0.2.2`, không cần `adb reverse`.
- Nhiều thiết bị cùng lúc: thêm mã máy, ví dụ `adb -s <mã máy> reverse ...`. Xem mã bằng `adb devices`.

> **Không gọi được qua IP Wi-Fi** (kiểu `http://192.168.x.x`). App chỉ cho phép `http` tới `127.0.0.1`, `localhost` và `10.0.2.2`, và chỉ ở các bản debug, benchmark, before. Địa chỉ khác phải là `https`.

### 2.2. Bạn bè

1. Cài đặt → **Tài khoản & máy chủ** → Đăng nhập / Đăng ký. Ở chế độ Development, đăng ký xong dùng được ngay, không cần xác thực email.
2. **Tìm bạn** → gõ ít nhất 2 ký tự **đầu** của tên người dùng → **Kết bạn**.
3. Máy B: **Bạn bè** → tab **Lời mời đến** → **Chấp nhận**.

### 2.3. Chia hóa đơn

1. Máy A: mở chi tiết một giao dịch **chi tiêu** → bấm biểu tượng nhóm người ở góc trên.
2. Chọn bạn, rồi chọn cách chia:
   - **Chia đều:** app tự tính. Có thể bỏ "Tính cả phần của tôi".
   - **Tùy chỉnh:** sửa ô nào thì ô đó bị khóa, phần còn lại tự chia đều cho các ô chưa khóa. Tổng phải khớp mới tạo được.
3. Bấm **Tạo hóa đơn chia**. Máy B nhận thông báo.
4. Máy B: mở hóa đơn → **Tôi đã trả**.
5. Máy A: **Xác nhận**. Khi mọi người đều đã xác nhận, hóa đơn chuyển sang **Đã xong**.

Ví dụ: 100.000 ₫ chia 3 người ra 33.334 + 33.333 + 33.333, cộng lại đúng 100.000.

App **không chuyển tiền thật** và không tự ghi khoản thu vào sổ. Nó chỉ ghi ai đã trả, ai chưa.

### 2.4. AI

1. Cài đặt → **Trợ lý AI qua máy chủ** → nhập địa chỉ (`http://127.0.0.1:8100`) và token → **Lưu** → **Kiểm tra kết nối**.
2. Bật **Đọc hóa đơn và nhận diện ảnh**. Muốn gõ câu như "ăn phở 50k hôm qua" thì bật thêm **Nhập nhanh bằng câu**.
3. Tạo giao dịch chi có ảnh. Thẻ "Trợ lý AI" hiện số tiền, danh mục và ghi chú gợi ý.

| Ảnh | AI trả về |
|---|---|
| Hóa đơn tiền Việt | Số tiền, danh mục, ghi chú; nhắc kiểm tra nếu các món không khớp tổng |
| Ảnh chuyển khoản | Số tiền |
| Ảnh đồ ăn, đồ uống | Danh mục và ghi chú, để trống số tiền |
| Hóa đơn ngoại tệ | Để trống số tiền |

AI chỉ **gợi ý**. Giao dịch chỉ được lưu khi người dùng bấm Lưu.

## 3. Hệ thống hoạt động thế nào

### 3.1. Các thành phần

```
                    ┌── JWT ────► Backend .NET :5087 ──► SQL Server
                    │                   │
App Android ────────┤                   └──► Firebase (FCM) ──► điện thoại người nhận
(Room: sổ cá nhân   │
 + cache danh sách) └── token ──► AI service :8100 ──► Gemini  (hoặc Qwen trên vm-01)
```

- **App không gọi thẳng Gemini** và không giữ key Gemini. Key chỉ nằm ở máy chạy AI service.
- Backend và AI service **độc lập**: tắt cái này thì cái kia vẫn chạy. Tắt cả hai thì sổ cá nhân vẫn dùng bình thường.
- Đăng nhập backend dùng JWT, AI service dùng token thiết bị. Hai thứ này khác nhau.
- Room từ version 2 lên **4**, thêm các bảng `remote_*` và `sync_state`. Đây chỉ là bản sao để hiện nhanh; đăng xuất là xóa, sổ cá nhân giữ nguyên.

### 3.2. Khi A tạo một hóa đơn chia

1. App tính phần từng người để xem trước, rồi gửi `POST /api/v1/share-bills` kèm `Idempotency-Key` (một mã ngẫu nhiên).
2. Backend giữ chỗ mã đó. Nếu mã đã dùng, nó trả lại đúng kết quả cũ và dừng.
3. Backend kiểm tra: 2 đến 20 người, tất cả đã là bạn, tổng các phần bằng tổng hóa đơn.
4. Backend ghi **hóa đơn và các thông báo cần gửi trong cùng một transaction**, rồi trả lời app ngay.
5. Tác vụ nền `NotificationDispatcher` gửi thông báo qua FCM. Lỗi thì thử lại, sau 5 lần thì dừng.
6. Máy B nhận tin, hiện thông báo, rồi làm mới danh sách hóa đơn.

**Vì sao cần bước 2:** mạng có thể rớt sau khi máy chủ đã tạo hóa đơn nhưng trước khi app nhận được trả lời. App gửi lại cùng mã nên không sinh hóa đơn thứ hai.

**Vì sao cần bước 4:** nếu lưu hóa đơn rồi mới gọi Firebase, máy chủ sập ở giữa sẽ làm mất thông báo. Ghi chung transaction thì có cả hai hoặc không có gì. Cách này gọi là **outbox**.

### 3.3. Cách chia tiền (Largest Remainder)

```
phần cơ bản = tổng / n            (chia lấy nguyên)
dư          = tổng - cơ bản * n
"dư" người đầu tiên (xếp theo userId) nhận thêm 1 ₫
```

- Chỉ dùng số nguyên, nên không có sai số làm tròn.
- Hai người chia đều lệch nhau nhiều nhất 1 ₫.
- App và backend phải ra kết quả giống hệt. Test của hai bên dùng chung bộ dữ liệu [split-vectors.json](../07-mo-rong/split-vectors.json); backend giữ một bản sao, **sửa file gốc thì phải chép lại**.

### 3.4. Khi AI đọc một hóa đơn

1. App băm ảnh gốc (SHA-256). Ảnh đã đọc rồi thì lấy kết quả từ cache, không gọi mạng.
2. Chưa có thì thu ảnh về cạnh dài 1.600 px, bỏ vị trí và thông tin thiết bị, rồi gửi lên AI service.
3. Model **chỉ chép lại** từng dòng món, giảm giá, thuế phí và dòng tổng.
4. Code trong `app/receipts.py` tự cộng: các món − giảm giá + thuế phí, rồi so với tổng in trên hóa đơn. Cho phép lệch 1.000 ₫ hoặc 0,5%, lấy số lớn hơn.
5. Lệch quá mức thì gắn cờ `TOTAL_MISMATCH`, app nhắc người dùng kiểm tra.

Lý do: model ngôn ngữ chép chữ tốt nhưng cộng số không đáng tin.

## 4. Giải thích từng tối ưu

### N1. Chuẩn bị ảnh gửi AI

- **Vấn đề:** ảnh 4000 × 3000 px được giải mã nguyên cỡ, tốn 4000 × 3000 × 4 byte = 48 MB, rồi tạo thêm bản sao để thu nhỏ. `inSampleSize` chỉ nhận lũy thừa của 2; chia đôi còn 2.000, nhỏ hơn ngưỡng 2.048, nên code cũ chọn không thu nhỏ.
- **Cách làm:** `ImageDecoder.setTargetSize` giải mã thẳng về 1.600 px, mở file 1 lần thay vì 3. ML Kit chỉ chạy khi AI service tắt hoặc lỗi.
- **Đánh đổi:** không còn gợi ý danh mục tạm từ ML Kit trong lúc chờ AI.
- **Thử nhưng không chọn:** WebP nhỏ hơn 46% so với JPEG mới nhưng mất 222 ms thay vì 78 ms.
- **Giới hạn:** ảnh đo do công cụ sinh ra (n = 15), dung lượng ảnh thật có thể khác.

### N2. Bớt gọi AI

Phần lớn thời gian chờ nằm ở model, app không rút ngắn được. Cách hiệu quả nhất là **không gọi khi không cần**.

- **Cache trên máy:** khóa là SHA-256 của **ảnh gốc** cộng danh sách danh mục và ngôn ngữ. Băm ảnh gốc để khi trúng cache thì bỏ qua cả bước giải mã ảnh. Giữ tối đa 100 kết quả hoặc 2 MB.
- **Nhập nhanh dùng quy tắc trước:** "ăn phở 50k hôm qua" tách được ngay trên máy. Không chắc thì mới gọi AI, ví dụ số viết bằng chữ, ngày cụ thể (15/10), hoặc từ không rõ thu hay chi ("lì xì").

| Bộ thử nhập nhanh | Xử lý trên máy | Đúng số tiền | Đúng danh mục |
|---|---|---|---|
| 120 câu độc lập, quy tắc v1 (**số chính thức**) | 95 (79,2%) | 95/95 | 86/95 |
| Cùng bộ đó, quy tắc v2 (đang chạy trong code) | 92 (76,7%) | 92/92 | 84/92 |

Bộ 100 câu đầu tiên cho kết quả đúng 100%, nhưng do chính bên viết quy tắc soạn ra nên không khách quan. Vì vậy mới có bộ 120 câu, soạn mà không xem code. v2 sửa sau khi đã thấy lỗi trên bộ này nên chỉ để tham khảo.

**Đọc hóa đơn với Gemini** (`gemini-3.5-flash-lite`, 18 hóa đơn tiền Việt, chủ yếu lấy từ Internet):

| | Đầu ra đầy đủ (đang dùng) | Đầu ra rút gọn |
|---|---|---|
| Đúng tổng tiền | 17/18 | 17/18 |
| Sai mà không gắn cờ | 0 | 0 |
| Token đầu ra trung bình | 627 | 548 |
| Độ trễ trung vị | 2.096 ms | 2.133 ms |

- Ca sai là hóa đơn có VAT 100%. Hệ thống đã gắn cờ cho ca này.
- Rút gọn đầu ra giảm 12,6% token nhưng **không nhanh hơn**, nên không bật.
- Mỗi cấu hình gọi 36 lần, có 2 và 5 lần không được trả lời do giới hạn gói miễn phí.

### N3. Mở danh sách bạn

Có ba chế độ để thấy từng kỹ thuật đóng góp gì:

| Chế độ | Cách làm | Chờ trên 3G giả lập | Tải qua 12 lần mở |
|---|---|---|---|
| FULL (CŨ) | Tải hết rồi mới hiện | 538,5 ms | 258.096 byte |
| SWR | Hiện từ Room ngay, tải mới ở nền | 30 ms | 258.096 byte |
| ETAG (MỚI) | Như SWR, kèm hỏi "có gì đổi không?" | 29 ms | 0 byte |

- **SWR làm màn hình hiện nhanh, ETag làm giảm dữ liệu.** Hai lợi ích khác nhau, đừng gộp khi trả lời.
- ETag là "số phiên bản" của danh sách, tính từ số bản ghi và lần sửa cuối bằng một truy vấn. Không đổi thì máy chủ trả `304` với nội dung rỗng.
- Bạn bị xóa vẫn giữ dấu vết 30 ngày, để máy khác biết mà xóa theo.
- 0 byte là phần nội dung và đúng khi danh sách không đổi. Header vẫn tốn một ít.
- Danh sách hóa đơn và thông báo dùng cùng cơ chế, nhưng chỉ đo trên danh sách bạn (56 người, n = 12).

**Hết phiên đăng nhập:** refresh token chỉ dùng được một lần, dùng lại thì máy chủ thu hồi cả phiên. Khi nhiều request cùng gặp 401, `TokenAuthenticator` dùng Mutex để chỉ một request đi làm mới, các request khác dùng lại token mới. Test với 20 request song song: đúng 1 lần làm mới.

### N4. Tạo hóa đơn không chờ gửi thông báo

- **CŨ (`Inline`):** gửi xong thông báo cho từng người rồi mới trả lời app.
- **MỚI (`Outbox`):** trả lời ngay, gửi ở nền (mục 3.2).
- **Giới hạn:** 2.035 → 23 ms dựa trên độ trễ giả lập 100 ms mỗi lần gửi. Luôn nói kèm giả định này.
- **Chưa làm ở app:** mất mạng thì chưa tạo được hóa đơn chia để tự gửi sau.

### N5. Nhận thông báo khi tắt màn hình

| 30 phút, tắt màn hình, 5 sự kiện | Hỏi mỗi 30 giây (CŨ) | FCM (MỚI) |
|---|---|---|
| Nhận được | 0/5 | 5/5 |
| Độ trễ trung vị | không nhận được | 2.157 ms |
| Pin app dùng (ước tính) | 0,015 mAh | 0,163 mAh |

- ColorOS đóng băng app khoảng 9 giây sau khi tắt màn hình, nên vòng hỏi 30 giây không chạy được. FCM đi qua dịch vụ của hệ thống nên đánh thức được app.
- **Không nói "FCM tiết kiệm pin".** Số đo cho thấy điều ngược lại, vì bản CŨ không làm việc gì cả. Lợi ích đo được là **thông báo đến nơi**.
- Mỗi chế độ mới đo một phiên, trên một máy.

### N6. Tìm bạn

- **Ở app:** chờ ngừng gõ 300 ms, hủy request cũ khi có chữ mới, và lọc ngay trên RAM nếu lần trước máy chủ đã trả hết kết quả.
- **Ở máy chủ:** `StartsWith` của Entity Framework sinh ra `LIKE` có tham số, SQL Server vẫn quét cả chỉ mục. Thêm điều kiện khoảng (`>= cận dưới AND <= cận trên`) thì đi thẳng tới đúng đoạn. Đo với 100.007 người dùng.
- **Giới hạn:** gõ chậm chỉ giảm từ 9 xuống 7 request. Độ trễ của lần tìm cuối gần như không đổi, khoảng 220 ms chưa kể 300 ms chờ.

## 5. Công tắc CŨ/MỚI

Mở app **BillLocket Perf** (bản debug hoặc benchmark), hoặc dùng adb:

```
adb shell am start -W -n com.billlocket.app/.perf.PerfControlActivity --ez aiImage false
```

| Bài | Tham số adb | CŨ | MỚI (mặc định) |
|---|---|---|---|
| N1 | `--ez aiImage` | `false` | `true` |
| N2 cache | `--ez aiCache` | `false` | `true` |
| N2 nhập nhanh | `--ez quickEntryRule` | `false` | `true` |
| N3 | `--es syncMode` | `FULL` | `ETAG` (hoặc `SWR`) |
| N5 | `--ez pushInsteadOfPolling` | `false` | `true` |
| N6 | `--ez searchCancelCache` | `false` | `true` |
| Giả lập 3G | `--ez throttle` | | mặc định `false` |
| Tất cả, gồm cả đợt 1 và 2 | `--ez all` | `false` | `true` |

- Đổi công tắc xong phải **mở lại màn hình** đang đo.
- Xem số đo: mục "Lần đo gần đây" trong BillLocket Perf, hoặc `adb logcat -s PerfStats`.
- N4 đổi ở backend bằng biến môi trường `Notifications__DispatchMode=Inline` (CŨ) hoặc `Outbox` (MỚI).
- Trước khi đo N6 chế độ CŨ, đặt `RateLimiting:UserSearchPerMinute` = 1000 trong `appsettings.Local.json`, nếu không sẽ bị chặn (lỗi 429).

Cách đo chi tiết: [N1, N2](../04-do-luong/N1-N2-HUONG-DAN.md) và [N3, N5, N6](../04-do-luong/N3-N5-N6-HUONG-DAN.md). Dữ liệu thô: `docs/04-do-luong/ket-qua/`.

## 6. Bản đồ code

### App (`app/src/main/java/com/billlocket/app/`)

| Phần | File chính | Test |
|---|---|---|
| Gọi backend, giữ phiên đăng nhập | `network/BackendHttp.kt`, `TokenAuthenticator.kt`, `SessionManager.kt`, `di/NetworkModule.kt` | `TokenAuthenticatorTest`, `AwaitResultCancelTest` |
| Đồng bộ danh sách (N3) | `network/PagedSync.kt`, `feature/friends/FriendsRepository.kt` | `FriendsRepositorySyncTest` |
| Màn đăng nhập, tài khoản | `feature/account/` | `AuthValidationTest` |
| Tìm bạn (N6) | `feature/friends/UserSearchEngine.kt`, `UserSearch.kt` | `UserSearchEngineTest`, `SearchPrefixCacheTest` |
| Chia hóa đơn | `feature/sharebill/`; phần tính tiền ở `SplitCalculator.kt` | `SplitCalculatorTest`, `SplitRowsTest`, `ShareBillRepositoryTest` |
| Thông báo (N5) | `feature/inbox/Realtime.kt`, `BillLocketMessagingService.kt`, `InboxRepository.kt` | `InboxRepositoryTest` |
| Ảnh gửi AI (N1) | `feature/transaction/ai/remote/ReceiptImagePreparer.kt`, `RemoteReceiptAssistant.kt` | `ReceiptImagePreparerTest`, `AiImagePipelineTest` |
| Cache AI (N2) | `feature/transaction/ai/remote/PersistentAiResultCache.kt` | `PersistentAiResultCacheTest` |
| Nhập nhanh (N2) | `feature/transaction/quickentry/QuickEntryRules.kt` | `QuickEntryRuleFirstHoldoutTest` (bộ 120 câu) |
| Bảng Room mới | `data/local/entity/RemoteEntities.kt`, `dao/RemoteDao.kt` | `ShareBillTablesMigrationTest` |
| Công tắc | `perf/PerfFlags.kt`; giao diện ở `app/src/perf/` | |

### Backend

| Phần | File chính |
|---|---|
| API | `BillLocket.Api/Controllers/` (Friendships, ShareBills, Notifications, Devices, Users) |
| ETag và 304 | `BillLocket.Api/Http/ConditionalList.cs` |
| Chống tạo trùng | `BillLocket.Api/Http/IdempotentAttribute.cs`, `BillLocket.Infrastructure/Idempotency/IdempotencyStore.cs` |
| Chia tiền | `BillLocket.Domain/Splitting/LargestRemainder.cs` |
| Tạo hóa đơn | `BillLocket.Application/ShareBills/UseCases/CreateShareBillHandler.cs` |
| Gửi thông báo nền | `BillLocket.Infrastructure/Notifications/NotificationDispatcher.cs`, `FcmNotificationSender.cs` |
| Tìm người dùng | `BillLocket.Infrastructure/Queries/UserSearchQueries.cs` |

Đầy đủ endpoint và mã lỗi: [HOP-DONG-API.md](../07-mo-rong/HOP-DONG-API.md). **Muốn đổi API thì sửa file đó trước rồi mới sửa code.**

### AI service

| Phần | File chính |
|---|---|
| Endpoint, cache, Replay | `app/main.py`, `app/cache.py` |
| Đối chiếu tổng tiền | `app/receipts.py` |
| Xử lý ảnh, bỏ metadata | `app/imaging.py` |
| Gọi Gemini hoặc vLLM | `app/upstream.py`, chọn bằng `AI_UPSTREAM_PROVIDER` |
| Chấm độ chính xác | `scripts/eval_receipts.py` |

- **Chạy với Gemini:** `scripts/run-gemini.ps1`. **Chạy với Qwen trên `vm-01`:** `scripts/run-dev.ps1`, cần vào được mạng nội bộ.
- **Replay** (`AI_REPLAY_DIR`) trả lại kết quả đã ghi sẵn cho đúng ảnh đó, để phòng khi demo mất mạng. Không bật khi đo, và khi demo bằng Replay thì phải nói rõ.
- `/v1/recaps/narrate` (tổng kết tháng bằng lời) đã có ở service nhưng **app chưa dùng**.

## 7. Kiểm tra trước khi sửa code

Chạy lại ngày 08/12, tất cả đều pass:

| Repo | Lệnh | Kết quả |
|---|---|---|
| App | `.\gradlew :app:testDebugUnitTest` | 428 |
| Backend | `dotnet test` | 138 |
| AI service | `.venv\Scripts\python -m pytest -q` (cần cài `requirements-dev.txt`) | 127 |

App cần `$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"`.

> **Không chạy `connectedDebugAndroidTest` trên điện thoại có dữ liệu thật.** Lệnh này gỡ app khi xong và xóa sạch dữ liệu. Chỉ chạy trên emulator.

**Đã chạy thử trên RMX3370:** đăng ký, đăng nhập, đăng xuất, đổi tài khoản, kết bạn, chia tùy chỉnh, báo trả, xác nhận, hủy, push thật. Nâng cấp Room 2 → 4 giữ đủ 50.005 giao dịch và 30.121 ảnh.

## 8. Chưa làm và lỗi đã biết

**Chưa làm:**
- Tạo hóa đơn chia khi mất mạng rồi tự gửi lại.
- Chia theo từng món. AI đã trả về danh sách món và app đã đọc được, nhưng chưa hiển thị, chưa lưu vào Room và chưa nối sang chia hóa đơn.
- Bản release chưa gọi được máy chủ qua `http`, cần có `https`.

**Đã biết:**
- **Thông báo không hiện banner trên RMX3370**, chỉ có biểu tượng ở thanh trạng thái. Chưa rõ nguyên nhân. Trước khi demo: bật "Biểu ngữ" cho BillLocket trong cài đặt thông báo, tắt chế độ im lặng, rồi thử lại.
- **Chữ trong app chưa khớp khi dùng Gemini:** thẻ gợi ý vẫn ghi "máy chủ AI nội bộ", trong khi ảnh được gửi tiếp sang Google. Nếu được hỏi, nói rõ điều này. Không đưa ảnh có thông tin cá nhân vào khi demo.
- Chỉ chạy **một** tiến trình backend. Chạy hai cái cùng database có thể gửi trùng thông báo.
- Buộc dừng app (force-stop) sẽ xóa thông báo đang hiện. Đây là cách Android hoạt động.

## 9. Ôn vấn đáp

Thầy hỏi sâu và có thể gọi bất kỳ ai, nên mỗi người nắm chắc phần mình và hiểu ý chính các phần khác.

| Người | Phần nên nắm chắc |
|---|---|
| Thy | Backend: ETag, chống tạo trùng, outbox, chia tiền |
| Quân | AI service: mục 3.4 và N2 (đối chiếu tổng tiền, cách chấm, vì sao không bật đầu ra rút gọn) |
| Hải (**đề xuất**, cần nhóm chốt) | App: N3, N6, màn chia hóa đơn, Mutex khi làm mới token |
| Thành viên còn lại (**đề xuất**) | App: N1, cache AI, N5 |

**Câu hỏi dễ gặp:**

1. **Vì sao không để AI tự cộng tổng tiền?** Model chép chữ tốt nhưng cộng không đáng tin. Code cộng lại và so với tổng in, lệch thì gắn cờ.
2. **17/18 có đủ kết luận AI chính xác không?** Chưa. Bộ thử nhỏ và chủ yếu lấy từ Internet. Điều đáng nói là không có ca nào sai mà không gắn cờ.
3. **Bấm Tạo hai lần hoặc mạng rớt thì có hai hóa đơn không?** Không. Cùng nội dung thì app gửi cùng `Idempotency-Key`. Database có unique index trên mã đó, nên request thứ hai phải chờ rồi nhận lại kết quả của request đầu.
4. **100.000 ₫ chia 3 thì ai chịu 1 đồng lẻ?** Người đứng đầu khi xếp theo userId. Quy tắc cố định nên app và máy chủ luôn ra giống nhau.
5. **ETag có làm màn hình hiện nhanh hơn không?** Hầu như không. Hiện nhanh là nhờ đọc Room trước. ETag giảm dữ liệu tải.
6. **FCM có tiết kiệm pin hơn polling không?** Số đo của nhóm không chứng minh được. Trên máy này polling bị đóng băng nên không tốn pin, nhưng cũng không nhận được thông báo nào.
7. **Vì sao dùng `StartsWith` rồi mà vẫn chậm?** EF sinh `LIKE` có tham số nên SQL Server quét cả chỉ mục. Phải xem kế hoạch thực thi mới thấy.

Thêm câu hỏi ở Phần 6 của [BAO-CAO-V3-PHAN-MO-RONG.md](../07-mo-rong/BAO-CAO-V3-PHAN-MO-RONG.md). File đó viết **trước khi đo**: câu nói polling tốn pin hơn FCM không còn đúng với số đo. Khi lệch nhau, theo [BAO-CAO-V3.pdf](../01-bao-cao/BAO-CAO-V3.pdf).

## 10. Việc còn lại trước 11/12

| Việc | Người |
|---|---|
| Chạy được cả hệ thống trên máy mình, báo lỗi nếu vướng | Quân, Hải |
| Đọc báo cáo V3 mục 3.5 và 4.8, góp ý chỗ sai hoặc khó hiểu | Quân, Hải |
| Dò lại đáp án 18 hóa đơn (`docs/04-do-luong/ket-qua/N2-ocr-gemini/labels.csv`) | Thy; Quân xem chéo nếu được |
| Điền tên, MSSV, số nhóm ở bìa báo cáo và slide | Thy |
| Làm slide V3, vì bộ hiện tại là của bản cũ | Cần chốt |
| Thêm phần mới vào kịch bản demo và câu hỏi vấn đáp | Cần chốt |
| Tập demo cả nhóm, có phương án khi mất mạng | Cả nhóm |

Lý do của từng quyết định (QĐ-01 đến QĐ-51) nằm ở [NHAT-KY.md](../07-mo-rong/NHAT-KY.md).
