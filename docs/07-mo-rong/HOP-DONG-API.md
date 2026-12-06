# HỢP ĐỒNG API DÙNG CHUNG — BillLocket mở rộng (v1, chốt 06/12/2026)

> Nguồn sự thật duy nhất cho App (TV3, TV4), Backend (Thy) và các agent. Muốn đổi gì thì sửa file này trước rồi mới sửa code, và báo cả nhóm.
> Kế hoạch tổng: `KE-HOACH-MO-RONG.md`. Thuộc Kịch bản 0 (nộp 11/12).

## 0. Quy ước chung

| Mục | Quy ước |
|---|---|
| Base URL | Điện thoại thật: `http://127.0.0.1:5087` (qua `adb reverse tcp:5087 tcp:5087`). Emulator: `http://10.0.2.2:5087`. Tiền tố `/api/v1` |
| Xác thực | `Authorization: Bearer <accessToken>` (JWT, `sub` = userId GUID dạng `D` chữ thường) |
| JSON | camelCase. Thời gian là chuỗi ISO-8601 UTC có `Z`. Tiền là `long` **VND nguyên** (hậu tố `Minor`, 1 = 1 ₫). Id là GUID string |
| Lỗi | `application/problem+json`: `{"status":409,"title":"...","code":"ALREADY_FRIENDS", ...extensions}`. App xử lý theo `code`, không theo `title` |
| Mã HTTP | 200/201 thành công · 204 không có body · 304 không đổi (ETag) · 400 `VALIDATION_FAILED` (kèm `errors`) · 401 · 403 `FORBIDDEN` · 404 `NOT_FOUND` · 409 xung đột · 429 `RATE_LIMITED` |
| Danh sách | Kiểu keyset: `?cursor=&limit=` (limit mặc định 20, tối đa 50). Trả `{"items":[...],"nextCursor":"opaque"|null}` |
| ETag | Chỉ áp dụng cho các endpoint có ghi **[ETag]**. Server trả `ETag: W/"v1-{count}-{maxUpdatedTicks}"`. App gửi `If-None-Match` → nhận **304** với body rỗng. Khi `cursor` khác rỗng thì không dùng ETag (chỉ trang đầu có ETag) |
| Thời gian server | Mọi response danh sách đều có header `X-Server-Time` (ISO UTC). App lưu giá trị này, không dùng đồng hồ điện thoại |
| Idempotency | Các lệnh POST tạo mới hoặc đổi trạng thái của ShareBill **bắt buộc** gửi `Idempotency-Key: <uuid>`. Gửi lại cùng key thì nhận đúng response cũ, không tạo bản ghi mới |

## 1. Xác thực (ĐÃ CÓ — chỉ ghi lại để app dùng)

| Method | Path | Body → Response |
|---|---|---|
| POST | `/auth/register` | `{email, password, displayName, userName}` → 201. `userName`: 3–20 ký tự `[a-z0-9_]`. Mật khẩu ≥8 ký tự, có hoa, thường, số và ký tự đặc biệt |
| POST | `/auth/login` | `{email, password}` → 200 `{accessToken, tokenType:"Bearer", expiresAt, refreshToken}`. Sai mật khẩu, email chưa xác thực hoặc tài khoản bị khóa đều trả **401** (hành vi hiện có, cố ý không tiết lộ lý do) |
| POST | `/auth/refresh` | `{refreshToken}` → 200 cùng dạng với login. **Dùng lại refresh token cũ sẽ bị thu hồi cả family**, nên app bắt buộc dùng Authenticator có Mutex |
| POST | `/auth/logout` | **Cần Bearer** (`[Authorize]`). `{refreshToken}` → 204 |
| GET | `/auth/confirm-email`, POST `/auth/resend-verification` | Giữ nguyên |

**Thay đổi ở A0:**
- `EmailVerification:AutoConfirmInDevelopment=true` thì đăng ký xong đăng nhập được ngay. Gửi mail lỗi thì không trả 500.
- Ở Development không còn chuyển hướng HTTPS.

## 2. Người dùng

### GET `/users/me` (ĐÃ LÀM — commit 974f703)
```json
{"userId":"…","email":"a@x.com","userName":"thy_01","displayName":"Thy","usernameChangedAt":null,"usernameChangeAvailableAt":null}
```

### GET `/users/search?q=ngu&limit=20` (MỚI, N6)
- `q`: ≥2 ký tự. Server chuẩn hóa (trim, lowercase) rồi tìm **tiền tố** trên `NormalizedUserName` (`LIKE 'NGU%'`, `NormalizedUserName IS NOT NULL`). Không trả về chính mình.
- Response:
  ```json
  {"items":[{"userId":"…","userName":"nguyen_a","displayName":"Nguyễn A","friendship":{"id":"…","status":"pending_outgoing"}|null}],"complete":true}
  ```
- `friendship.status` ∈ `friends | pending_outgoing | pending_incoming`. Trạng thái rejected không trả về (coi như `null`).
- `complete=true` nghĩa là số kết quả < limit, tức đã trả hết các user khớp tiền tố. **App dựa vào cờ này để lọc trên RAM** khi người dùng gõ thêm ký tự.
- Rate limit 30 request/phút/user → 429.
- **Chế độ CŨ cho N6** (chỉ ở Development): app gửi header `X-Perf-Mode: legacy` thì server tìm bằng `LIKE '%q%'` (contains, không dùng được index). Mặc định là tiền tố. Ở Production, server bỏ qua header này.

### PATCH `/users/me/username` — ĐÃ CÓ.

## 3. Bạn bè

`FriendshipDto`:
```json
{"id":"…","status":"pending|accepted","direction":"incoming|outgoing|null",
 "otherUser":{"userId":"…","userName":"…","displayName":"…"},
 "createdAt":"…","respondedAt":null,"updatedAt":"…","deleted":false}
```

| Method | Path | Ghi chú |
|---|---|---|
| POST | `/friendships/requests` | `{targetUserId}` → 201 `FriendshipDto`. 404 `USER_NOT_FOUND` · 409 `REQUEST_ALREADY_PENDING`, `ALREADY_FRIENDS`, `REQUEST_NOT_ALLOWED` (từ chối chưa đủ 7 ngày / tự kết bạn với mình), `CONCURRENCY_CONFLICT`. Nếu B đã gửi lời mời cho A mà A lại gửi cho B thì trả 409 `REQUEST_ALREADY_PENDING` kèm `friendshipId` để app chuyển sang nút Chấp nhận |
| POST | `/friendships/{id}/accept` | Chỉ người nhận được gọi → 200 `FriendshipDto`. 403 nếu không phải người nhận, 409 nếu lời mời không còn ở trạng thái pending |
| POST | `/friendships/{id}/reject` | Như trên → 204 |
| DELETE | `/friendships/{id}` | Người gửi hủy lời mời đang pending, hoặc một trong hai bên xóa bạn → 204. Server đặt `DeletedAt` (tombstone) |
| GET | `/friendships?view=friends\|incoming\|outgoing&cursor=&limit=` **[ETag]** | Sắp xếp `updatedAt DESC, id DESC`. Item đã xóa trả `deleted:true` trong 30 ngày, để app biết mà xóa khỏi cache |

### 3.1 Quy ước đã chốt sau khi hiện thực (W1, 06/12) — app PHẢI theo

1. accept/reject: không thuộc cặp → 404 `NOT_FOUND`. Người gửi tự accept/reject → 403 `FORBIDDEN`. Không còn pending → 409 `REQUEST_NOT_PENDING`. Người nhận gọi DELETE trên lời mời pending → 403 (phải dùng `/reject`). DELETE trên bản ghi đã xóa/đã từ chối → 204 (idempotent).
2. Item `deleted:true` có thể mang `status` cuối (`accepted|pending|rejected`). App chỉ cần **xóa khỏi cache theo `id`**.
   - View `friends` = accepted, cộng bạn đã xóa trong ≤30 ngày.
   - View `incoming`/`outgoing` = pending, cộng lời mời đã hủy/bị từ chối trong ≤30 ngày.
   - Lời mời được chấp nhận rời khỏi incoming/outgoing **không** để lại tombstone, cùng `id` sẽ xuất hiện ở `friends`. Vì vậy khi nhận sự kiện accepted, app nên làm mới cả hai view.
3. 409 `REQUEST_ALREADY_PENDING` có thêm `direction: outgoing|incoming`. Nếu `incoming` (phía kia đã mời mình) thì hiện nút Chấp nhận với `friendshipId`.
4. `complete` = server đã trả **hết** kết quả khớp (server lấy limit+1 dòng để biết).
5. `limit` ngoài 1..50 bị kẹp về khoảng này, không trả 400.
6. ETag phụ thuộc `view`, **không phụ thuộc `limit`**, nên app phải giữ `limit` cố định cho trang đầu của mỗi view.
7. Rate limit search cấu hình được qua `RateLimiting:UserSearchPerMinute` (mặc định 30). **Khi đo N6 chế độ CŨ** (mỗi ký tự một request) đặt 1000 trong `appsettings.Local.json`, để kết quả đo không bị 429 làm nhiễu.
8. Mọi thời gian JSON của toàn API là UTC có hậu tố `Z`, kể cả `/auth/*` và `/users/me`.
9. Cooldown 7 ngày sau khi bị từ chối chỉ áp cho **người đã gửi**. Người đã từ chối có thể chủ động mời lại ngay.
10. Gửi lại lời mời sau khi đã hủy/xóa bạn/bị từ chối sẽ **tái sử dụng cùng `id`**.

## 4. ShareBill (Kịch bản 0: chia đều + chia tùy chỉnh số tiền từng người)

`ShareBillDto`:
```json
{"id":"…","title":"Lẩu tối thứ 6","currencyCode":"VND","totalAmountMinor":600000,
 "splitMode":"equal|custom","status":"open|settled|cancelled",
 "createdBy":{"userId":"…","userName":"…","displayName":"…"},
 "participants":[{"userId":"…","userName":"…","displayName":"…","shareAmountMinor":200000,
                  "paidStatus":"unpaid|claimed_paid|confirmed","claimedPaidAt":null,"confirmedAt":null}],
 "clientTransactionId":"…|null","createdAt":"…","updatedAt":"…","deleted":false}
```

| Method | Path | Ghi chú |
|---|---|---|
| POST | `/share-bills` **(Idempotency-Key)** | Body chung: `{title (1–200), totalAmountMinor (1..1e9), splitMode:"equal"\|"custom", clientTransactionId?}`. <br>• **equal**: thêm `participantUserIds:[...]`, `includeMe:true`. Server chia bằng **Largest Remainder** (mục 6). <br>• **custom**: thêm `shares:[{userId, amountMinor}]`, có thể gồm cả chính mình. Mỗi `amountMinor` ≥ 0 và **Σ amountMinor phải đúng bằng totalAmountMinor**, nếu không trả 400 `SPLIT_SUM_MISMATCH` (kèm `expected`, `actual`). `userId` trùng nhau → 400 `DUPLICATE_PARTICIPANT`. <br>Áp dụng cho cả hai cách chia: mọi người tham gia (trừ chủ bill) phải là bạn bè đã accepted, nếu không trả 409 `NOT_FRIENDS`. Có 2–20 người tính cả chủ bill → 201 `ShareBillDto`. Phần của chủ bill tự chuyển `confirmed`; người có phần bằng 0 cũng tự chuyển `confirmed` |
| GET | `/share-bills?cursor=&limit=` **[ETag]** | Gồm bill mình tạo và bill mình được thêm vào. Sắp xếp `updatedAt DESC, id DESC` |
| GET | `/share-bills/{id}` | 404 nếu mình không thuộc bill |
| POST | `/share-bills/{id}/participants/me/claim-paid` **(Idempotency-Key)** | `unpaid → claimed_paid` → 200 `ShareBillDto` |
| POST | `/share-bills/{id}/participants/{userId}/confirm` **(Idempotency-Key)** | Chỉ chủ bill gọi được, `claimed_paid\|unpaid → confirmed`. Khi tất cả đã `confirmed` thì bill chuyển `settled` |
| DELETE | `/share-bills/{id}` | Chủ bill hủy → `cancelled` + tombstone → 204 |

**Màn chia tùy chỉnh trên app:**
- Mở ra với các ô điền sẵn kết quả chia đều.
- Sửa ô nào thì ô đó bị khóa. Phần còn lại tự chia đều (Largest Remainder) cho các ô chưa khóa.
- Dòng "Còn lại: X ₫" chuyển đỏ khi tổng lệch. Nút Tạo chỉ bật khi tổng khớp.
- Kiểm tra trên app chỉ để trải nghiệm mượt; server vẫn kiểm tra lại.

*Dời sang sau khi nộp: `splitMode: by_item`, `items[]`, `discountMinor`, `surchargeMinor`.*

### 4.1 Quy ước đã chốt sau khi hiện thực (W5, 06/12) — app PHẢI theo

1. **Idempotent:** claim-paid khi đã claimed/confirmed, hoặc confirm khi đã confirmed → **200** trả DTO hiện tại (no-op, không sinh thông báo mới).
2. **409 `BILL_NOT_OPEN`** (mã mới): claim hoặc confirm trên bill đã hủy; DELETE bill đã settled. DELETE bill đã hủy → 204.
3. **Phân quyền:** người không thuộc bill → 404. Participant gọi confirm hoặc DELETE → 403. Confirm một `userId` không có trong bill → 404.
4. **`NOT_FRIENDS`** có extension `userIds` (danh sách người chưa là bạn) để app đánh dấu đúng người.
5. **`includeMe:false`:** chủ bill không chia tiền nhưng vẫn thấy bill và vẫn được tính vào giới hạn 2–20 người. Nếu chủ bill có trong `participantUserIds` thì coi như `includeMe:true`.
6. **Idempotency-Key:**
   - Response được phát lại có header `Idempotent-Replayed: true`.
   - **Chỉ response 2xx được lưu.** Request bị 4xx thì gửi lại cùng key sẽ chạy lại.
   - Server không so body giữa các lần gửi cùng key, nên app **không được dùng lại key cho nội dung khác**.
   - Thiếu header → 400 `VALIDATION_FAILED`.
7. **Thứ tự `/notifications`:** server trả theo `updatedAt DESC` để ETag/đồng bộ thống nhất với các danh sách khác (đánh dấu đã đọc cũng làm đổi `updatedAt`). **App hiển thị theo `createdAt DESC`** từ cache Room. (QĐ-35)
8. **Server-Timing:** `POST /share-bills` trả header `Server-Timing: app;dur=<ms>`. Dùng để đo chênh lệch giữa `Notifications:DispatchMode` Inline (CŨ) và Outbox (MỚI) với nhóm 2/5/10/20 người, giả lập chi phí gửi bằng `Notifications:FakeSendDelayMs`.
9. **FCM:** backend dùng FirebaseAdmin 3.7.1 và bật khi `Fcm:CredentialPath` trỏ tới file có thật. Registration token bị Google đánh dấu deprecated, nên sau khi nộp sẽ cân nhắc chuyển sang Firebase Installation ID. Đợt này giữ registration token.

## 5. Thiết bị và thông báo

| Method | Path | Ghi chú |
|---|---|---|
| PUT | `/devices/fcm-token` | `{token, platform:"android", appId:"com.billlocket.app"}` → 204. Upsert theo `token`: nếu token đang thuộc user khác thì chuyển sang user hiện tại |
| DELETE | `/devices/fcm-token` | `{token}` → 204. App gọi khi đăng xuất, trước khi xóa JWT |
| GET | `/notifications?cursor=&limit=` **[ETag]** | `[{id, type, entityId, title, body, createdAt, readAt}]`. Đây cũng là endpoint mà **chế độ CŨ (polling 30 s) của N5** gọi |
| POST | `/notifications/{id}/read` | → 204 |

**Các loại `type` và nội dung FCM data message** (chỉ dùng *data*, không dùng *notification* payload, để app tự quyết cách hiển thị):

| type | Người nhận | data |
|---|---|---|
| `friend_request` | người được mời | `{type, notificationId, entityId: friendshipId, actorName}` |
| `friend_accepted` | người đã gửi lời mời | như trên |
| `bill_added` | mọi người tham gia trừ chủ bill | `{type, notificationId, entityId: shareBillId, actorName, amountMinor}` |
| `bill_claimed_paid` | chủ bill | `{…, entityId: shareBillId, actorName}` |
| `bill_confirmed` | người vừa được xác nhận | như trên |

- `collapse_key` = `type:entityId`, `priority=high`, `ttl=1h`.
- **(06/12, QĐ-38)** Mọi data message có thêm `createdAt` (ISO UTC, `Z`), `title`, `body` (be@f40b7e3). App đo độ trễ N5 bằng giờ nhận − `createdAt`. Khi demo, server và emulator cùng chạy trên laptop nên lệch đồng hồ không đáng kể; khi đo trên máy thật, đồng bộ giờ mạng trước khi đo và ghi rõ trong báo cáo.
- `appId` trong `PUT /devices/fcm-token` = **packageName của app** (`com.billlocket.app` hoặc `com.billlocket.app.before`), không ghi cứng.
- `DELETE /devices/fcm-token` vẫn dùng body `{token}` trong đợt này (demo chạy LAN/adb reverse, không qua proxy). Sau khi nộp sẽ đổi sang `DELETE /devices/fcm-token/{token}`.
- Khi nhận message, app hiển thị thông báo (gom nhóm theo `type` bằng `setGroup`) rồi tải lại trang đầu của danh sách tương ứng, có gửi `If-None-Match`.

## 6. Thuật toán chia đều (Largest Remainder) — Backend và App phải cho kết quả giống hệt

```
input: T (long > 0), participants sắp xếp theo userId tăng dần (ordinal), n = số người
base = T / n            (chia nguyên)
R    = T - base * n     (0 ≤ R < n)
share_i = base + (i < R ? 1 : 0)   với i là chỉ số sau khi sắp xếp
```
Bảo đảm Σ phần = T và hai người bất kỳ lệch nhau tối đa 1 ₫. Bản tổng quát có trọng số và chia theo món nằm ở mục 5 của kế hoạch tổng, dời sang sau khi nộp.

**Bộ vector test chung** (ĐÃ TẠO: `docs/07-mo-rong/split-vectors.json`, gồm equal, custom và customRebalance cho UI; xUnit và JUnit cùng đọc):
`[{T:600000,n:3,→[200000,200000,200000]}, {T:100000,n:3,→[33334,33333,33333]}, {T:1,n:2,→[1,0]}, {T:1000000000,n:7,→[142857143,142857143,142857143,142857143,142857143,142857143,142857142]}]`

## 7. Schema (EF Core, SQL Server)

Mọi cột UserId là `nvarchar(450)`, FK về `AspNetUsers` dùng `DeleteBehavior.NoAction`, `RowVersion` dùng `.IsRowVersion()`.

- **Friendships**: các cột đã có + `DeletedAt datetimeoffset NULL`.
  - Unique `(UserLowId, UserHighId)`.
  - Index `(AddresseeId, Status, UpdatedAt)`, `(RequesterId, Status, UpdatedAt)`, `(UserLowId, UpdatedAt)`, `(UserHighId, UpdatedAt)`.
- **ShareBills** (migration nâng cấp bảng đã có):
  - `Title nvarchar(200)`, `CurrencyCode char(3) default 'VND'`.
  - Thêm `CreatedByUserId`, `SplitMode tinyint (Equal=1, Custom=2)`, `Status tinyint`, `ClientTransactionId nvarchar(64) NULL`, `UpdatedAt`, `DeletedAt NULL`, `RowVersion`.
  - Index `(CreatedByUserId, UpdatedAt)`.
- **ShareBillParticipants**: `Id, ShareBillId (FK cascade), UserId, ShareAmountMinor bigint, PaidStatus tinyint, ClaimedPaidAt, ConfirmedAt, UpdatedAt, RowVersion`.
  - Unique `(ShareBillId, UserId)`, index `(UserId, UpdatedAt)`.
- **IdempotencyRecords**: `Id, UserId, IdempotencyKey nvarchar(64), Endpoint nvarchar(100), StatusCode int, ResponseJson nvarchar(max), CreatedAt, ExpiresAt`.
  - Unique `(UserId, IdempotencyKey, Endpoint)`, index `(ExpiresAt)` cho job dọn.
- **DeviceTokens**: `Id, UserId, Token nvarchar(512), Platform tinyint, AppId nvarchar(100), UpdatedAt, LastSeenAt, RevokedAt NULL`.
  - Unique `(Token)`, index `(UserId, RevokedAt)`.
- **NotificationOutbox**: `Id, RecipientUserId, Type nvarchar(40), EntityId uniqueidentifier, CollapseKey nvarchar(100), Title nvarchar(200), Body nvarchar(500), PayloadJson nvarchar(2000), ReadAt NULL, DeliveryStatus tinyint (Pending=1, Sent=2, DeadLetter=3), RetryCount int, NextAttemptAt, CreatedAt, SentAt NULL, UpdatedAt`.
  - Index `(DeliveryStatus, NextAttemptAt)`, `(RecipientUserId, UpdatedAt)`.
  - Bản ghi outbox được ghi **trong cùng transaction** với thay đổi nghiệp vụ.

## 8. Phía app (Room, flag) — để TV3/TV4 không đụng nhau

**Room** (migration do **TV3** sở hữu, TV4 gửi yêu cầu bảng cho TV3):
- `remote_friendships`, `remote_share_bills`, `remote_share_bill_participants`, `remote_notifications`.
- `sync_state(endpointKey PK, etag, serverTime, updatedAt)`.
- ~~`ai_result_cache`~~ → **đổi (QĐ-24):** cache AI dùng file JSON trong `cacheDir/ai-cache/`, key = SHA-256(byte ảnh nguồn + categoryIds + locale), LRU 100 mục / 2 MB (`PersistentAiResultCache.kt`). Lý do: không đụng migration Room của W2, và khi cache hit thì bỏ qua được cả bước decode ảnh.
- `transaction_receipt_items(id, transactionId FK, name, quantity, unitPrice, lineTotal, sortOrder)` — bảng của TV4.

**PerfFlags mới** (file `PerfFlags.kt` do **TV4** sở hữu, TV3 gửi yêu cầu flag cho TV4):

| Flag | Bài | Ghi chú |
|---|---|---|
| `aiImagePipelineOptimized` | N1 | |
| `aiImageUseWebp`, `aiImageQuality` | N1 (phụ) | Thử nghiệm WebP lossy và chất lượng nén, mặc định JPEG q85 |
| `aiPersistentCache` | N2 | |
| `quickEntryRuleFirst` | N2 | |
| `syncMode` | N3 | enum `FULL` / `SWR` / `ETAG` |
| `searchCancelCache` | N6 | |
| `pushInsteadOfPolling` | N5 | |

Mỗi flag có nhãn CŨ/MỚI, được ghi qua `PerfStats.record`, có nút gạt trong `PerfControlActivity`.

**Mạng:**
- OkHttp, một `OkHttpClient` singleton (Hilt).
- `AuthInterceptor` gắn token, `TokenAuthenticator` có Mutex.
- `NetworkThrottleInterceptor` chỉ có ở debug/benchmark, dùng cho mạng giả lập: RTT 200 ms, băng thông 1,5/3 Mbps.
- Parse JSON bằng `org.json` như code hiện có.


**Quy ước Room đã chốt sau W2 (06/12):**
- Tên trong mục 8 là tên logic. Cột thật trong SQLite viết snake_case theo quy ước repo (`other_user_id`, `endpoint_key`, `server_time`…).
- DB đang ở version **3** (`MIGRATION_2_3`). Agent ShareBill thêm bảng `remote_share_bills`, `remote_share_bill_participants`, `remote_notifications` thì phải tăng lên **3 → 4** và thêm các bảng mới vào `RemoteDao.clearAllRemote()`.
- `sync_state.endpoint_key` có dạng `<resource>:<view>`, ví dụ `friendships:friends`, `share-bills:all`, `notifications:all`.
- Tầng mạng app: `di/NetworkModule.kt` (`@BaseHttpClient` không gắn auth, dùng cho `/auth/refresh`; client chính dùng chung pool), `network/BackendHttp.awaitResult` (hủy Call thật), `BackendErrors` (map theo `code`), `SessionManager`, `FriendsRepository` (mẫu FULL/SWR/ETAG để ShareBill/Notifications làm lại theo).

**Tách tài khoản:** khi đăng xuất hoặc đăng nhập user khác thì xóa toàn bộ các bảng `remote_*` và `sync_state` trong một transaction, hủy WorkManager có tag `sync`. Sổ chi tiêu cá nhân giữ nguyên.

## 9. AI service (`billlocket-ai-service`, nhánh feat/mo-rong) — bổ sung 06/12

`POST /v1/receipts/extract`: response giữ nguyên các trường cũ (tương thích ngược), thêm các trường sau:
- `discounts: [{label, amount}]`, `surcharges: [{label, amount}]` (đã chuẩn hóa, VND nguyên, không có thì `[]`)
- `usage: {prompt_tokens, completion_tokens}` (tùy chọn, có khi upstream trả về)
- Header: `Server-Timing` (read, preprocess, queue, upstream, parse), `X-Cache: HIT|MISS` (khi bật cache), `X-Replay: 1` (khi trả từ thư mục replay)

Cờ env, mặc định đều là hành vi CŨ:

| Biến | Mặc định | Bài |
|---|---|---|
| `AI_RECEIPT_COMPACT_SCHEMA` | `false` | N2 |
| `AI_SKIP_REENCODE` | `false` | N2 |
| `AI_RESULT_CACHE_TTL_S` | `0` (tắt) | N2 |
| `AI_RESULT_CACHE_MAX_ITEMS` | `256` | N2 |
| `AI_REPLAY_DIR` | rỗng (tắt) | D6, chỉ dùng khi demo, **không dùng khi đo** |
| `AI_REPLAY_RECORD` | `false` | D6 |

App không cần đổi gì để tương thích. Parser phía app (W3, đã gộp) đọc `items: [{name, quantity, unit_price, line_total}]`, `date`, `scene`, `discounts`/`surcharges: [{label, amount}]`. Thiếu trường nào thì bỏ qua, không lỗi.
