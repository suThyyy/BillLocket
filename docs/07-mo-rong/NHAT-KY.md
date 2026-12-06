# NHẬT KÝ TRIỂN KHAI — BillLocket mở rộng

> Ghi theo từng phase: **đã làm gì, quyết định gì, vì sao, bằng chứng (commit/test/số đo), việc còn treo**.
> LEAD: Claude (được người dùng giao toàn quyền quyết định từ tối 06/12/2026).
> Quy ước:
> - Mỗi quyết định có mã `QĐ-xx` để báo cáo V3 trích dẫn.
> - Commit ghi theo dạng `repo@hash`. Ba repo: `app` = D:\ForIntern\BillLocket, `be` = BillLocket.Backend, `ai` = billlocket-ai-service.
> - Thời gian theo giờ máy.

---

## Phase 0 — Khảo sát và họp kế hoạch (05/12)

**Đã làm**
- Khảo sát 3 repo:
  - **Backend**: auth đã xong. Kết bạn mới có domain và handler. ShareBill là entity rỗng. Chưa có push.
  - **AI service**: OCR chạy end-to-end, độ trễ 7–29 s. Response bỏ mất `discounts` và `surcharges`. Repo chưa có commit nào.
  - **App**: đã gọi OCR qua server. Có bug `inSampleSize` và ML Kit chạy trùng với server.
- Họp với Neon (Gemini 4 Neon XHigh, chạy qua Orca) theo vòng: bản nháp → review phản biện → bản chốt.
- Tài liệu: `KE-HOACH-MO-RONG-DRAFT.md`, `NEON-REVIEW.md`, `KE-HOACH-MO-RONG.md`.

**Quyết định**
- **QĐ-01** — Thay danh sách T1–T10 bằng 6 bài tối ưu thuần di động N1–N6.
  - Lý do: hội đồng chấm chiều sâu tối ưu *di động*. T7 (tối giản nợ, NP-khó) và T10 (rate limit) lệch môn. T4 và T9 là chức năng chống lỗi, không phải tối ưu.
- **QĐ-02** — Cắt các phần: chặn user, tự ghi sổ khi nhận tiền, nhắc nợ định kỳ, SSE, upload ảnh gốc lên server.
  - Lý do: không tạo ra bài toán tối ưu nào mà lại tăng rủi ro.
- **QĐ-03** — Giữ ShareBill bản tối thiểu, dù Neon đề xuất cắt nếu thiếu thời gian.
  - Lý do: người dùng yêu cầu ShareBill. Câu chuyện demo "chụp hóa đơn → OCR → chia bill → push" là điểm ăn tiền của đề tài.
- **QĐ-04** — Không chặn ảnh không phải hóa đơn ở D2.
  - Lý do: chặn sẽ phá tính năng gợi ý cho ảnh đồ ăn và ảnh chuyển khoản. Thay vào đó, không chạy ML Kit song song khi AI server đang bật.

## Phase 0b — Chốt ràng buộc với người dùng (05–06/12)

- Hạn nộp: **thứ 6, 11/12/2026** → **QĐ-05** áp dụng Kịch bản 0: 4 người làm song song, chốt code 09/12 22:00.
- Lã Quân đồng ý cho nhóm sửa repo AI. Firebase chưa có, người dùng tạo sau. Backend chạy trên laptop. Nhóm 4 người.
- **QĐ-06** — Viết code bằng agent (Claude và Antigravity) trong khoảng 2 ngày; thời gian còn lại dành cho tích hợp, đo đạc, báo cáo và luyện vấn đáp.
  - Lý do: nút cổ chai thật là đo trên thiết bị và vấn đáp, không phải tốc độ viết code.
- **QĐ-07** — ShareBill hỗ trợ **chia đều** và **chia tùy chỉnh** số tiền từng người (người dùng yêu cầu 06/12).
  - Server kiểm tra Σ phần = tổng bill, lệch thì trả 400 `SPLIT_SUM_MISMATCH`.
  - Chia đều dùng thuật toán Largest Remainder, có bộ vector test dùng chung cho Backend và App.
- **Thiết bị:** RMX3370 (máy đã đo V2) bị hỏng, người dùng không có máy khác. Xem QĐ-12.

## Phase 1 — Backup và tạo nhánh (06/12 sáng)

**Đã làm**
- Backup ở `D:\Backup_BillLocket\2026-12-06_pre-expansion\` (hướng dẫn khôi phục trong `KHOI-PHUC.md`):
  - Tag `backup/pre-expansion-2026-12-06` ở 3 repo: app@88bad6c, be@51fea09, ai@c14b2fd. Riêng ai@c14b2fd là commit đầu tiên của repo AI.
  - Git bundle của cả 3 repo, file `.bak` của DB (đã chạy VERIFYONLY), các file không nằm trong git.
- APK của bản báo cáo V2, build từ app@88bad6c:
  - `benchmark` (MỚI): 49.353.009 B ≈ 47 MiB, khớp số trong báo cáo.
  - `before` (CŨ): 63.876.902 B.
  - Đã kèm SHA256.
- Tạo nhánh `feat/mo-rong` ở cả 3 repo. `ttpm` và `master` giữ nguyên.

**Quyết định**
- **QĐ-08** — Chỉ bản app ở mốc V2 là bắt buộc phải giữ, theo yêu cầu người dùng. Backup Backend và AI vẫn giữ lại vì không gây hại.
- **QĐ-09** — Không push lên remote khi người dùng chưa đồng ý từng lần.

**Sự cố**
- JDK mặc định của máy là 25, Gradle 8.11 không chạy được. Dùng JBR của Android Studio thay thế (ghi ở mục 11.7 của kế hoạch).
- `packageBefore` lỗi một lần do bị khóa file tạm; chạy lại thì qua.

## Phase 2 — Hợp đồng API và nền Backend (06/12 trưa)

**Đã làm**
- `HOP-DONG-API.md` (app@fbfa7d1, ef67ed2, 9c27a1b, 5558e9c): endpoint, mã lỗi, ETag/304, `X-Server-Time`, Idempotency-Key, schema SQL Server, Room, phân công file giữa các agent, nội dung payload FCM.
- **A0, be@974f703:**
  - Thêm `GET /api/v1/users/me`.
  - `EmailVerification:AutoConfirm` bật ở Development.
  - Đăng ký không còn trả 500 khi SMTP lỗi (lỗi chỉ ghi log).
  - Dùng `AddProblemDetails` + `UseExceptionHandler` + `UseStatusCodePages`.
  - Development không còn chuyển hướng HTTPS.
  - Đọc thêm `appsettings.Local.json` (đã gitignore). Connection string đổi `Server=SUTHYY` → `Server=.`.
  - Viết `README.md` hướng dẫn setup.
- **Bằng chứng:**
  - Build 0 lỗi, `dotnet test` pass 10/10.
  - Smoke test trên API thật: register 201 → login → `/users/me` 200 đủ trường. Gọi HTTP không bị redirect (trả 401). Route sai trả 404 dạng ProblemDetails.
  - User dùng để test đã được xóa khỏi DB.

**Quyết định**
- **QĐ-10** — Giữ hành vi đăng nhập hiện có: sai mật khẩu, chưa xác thực email hay bị khóa đều trả 401. Hợp đồng sửa lại cho khớp code.
  - Lý do: không tiết lộ tài khoản tồn tại hay không. Tránh đụng vào phần auth đã test kỹ.
- **QĐ-11** — Thêm header `X-Perf-Mode: legacy`, chỉ có hiệu lực ở Development, để server có chế độ CŨ `LIKE '%q%'` cho N6.
  - Lý do: CŨ/MỚI phải đo được trên cùng một build.

## Phase 3 — Đợt agent 1 (bắt đầu 06/12 ~12:00)

Run Orca `run_e876961f035f`. Spec lưu ở scratchpad của LEAD, nội dung tóm tắt dưới đây.

| Agent | Model | Dispatch | Workspace | Phạm vi |
|---|---|---|---|---|
| W1 | Claude Opus 5.5 | ctx_0143c657a14e | worktree be `w1-backend-friends` | A1 kết bạn, search tiền tố, ETag/304, keyset, rate limit, seed 10k/100k, test, smoke |
| W2 | Claude Opus 5.5 | ctx_0862d1f4502a | worktree app `w2-app-network` | OkHttp, Auth + Authenticator có Mutex, màn Bạn bè/Tìm bạn, Room migration, N3 (FULL/SWR/ETAG), N6, giả lập mạng chậm |
| W3 | Gemini 4 Neon High | ctx_32ad5bc75c8b | worktree app `w3-app-ai` | N1 pipeline ảnh, N2 phía app (cache file, Quick Entry ưu tiên quy tắc, bộ 100 câu), parse `items` |
| W4 | Gemini 4 Neon High | ctx_56075807e257 | repo ai, nhánh `feat/mo-rong` | D4 trả `discounts`/`surcharges`, N2 server (schema gọn, bỏ nén lại, cache, Server-Timing), D6 Replay, D1 eval |

**Quyết định**
- **QĐ-13** — Chia quyền sở hữu file để tránh xung đột:
  - Chỉ W2 được sửa migration Room. W3 lưu cache bằng file.
  - PerfFlags: mỗi agent thêm một khối riêng ở cuối file, LEAD gộp tay.
- **QĐ-14** — Xen kẽ Claude và Antigravity (Neon) theo yêu cầu người dùng, mỗi bên 2 agent.
- **QĐ-15** — Agent không được push/merge, không được ghi tên AI vào commit, không được bịa số đo. LEAD duyệt rồi mới gộp vào `feat/mo-rong`.

**Treo**
- Firebase: người dùng sẽ tạo sau.
- Push (C1–C3, N5) và ShareBill nằm ở đợt agent 2.

## Quyết định về thiết bị đo

- **QĐ-12** — RMX3370 hỏng, người dùng không có máy Android khác:
  1. Ưu tiên mượn máy Android của một thành viên để đo và demo. Ghi model và phiên bản Android trong báo cáo. Mỗi bài N chỉ so CŨ và MỚI trên cùng một máy, nên đổi máy so với V2 vẫn hợp lệ.
  2. Nếu không mượn được thì đo trên emulator. N1, N2, N3, N6 vẫn so sánh tương đối được (bộ nhớ, số request, byte, thời gian). Với N5 chỉ báo số request, byte và số lần wakeup, **không báo mAh**, và ghi rõ hạn chế.
  3. Mọi công cụ đo phải chạy được trên cả máy thật lẫn emulator.

---
<!-- Các phase tiếp theo ghi tiếp bên dưới -->

## Phase 3.1 — W4 (AI service) hoàn thành, LEAD duyệt (06/12)

**Kết quả:** 7 commit `ai@324413c..fedc3ad` trên `feat/mo-rong`, tác giả đúng git user, không có trailer AI.
- D4: response trả `discounts` và `surcharges` đã chuẩn hóa.
- N2 server:
  - `AI_RECEIPT_COMPACT_SCHEMA`: prompt `receipt_v4.txt` dùng khóa ngắn, code map ngược về khóa cũ.
  - `AI_SKIP_REENCODE`: chỉ cho đi thẳng file JPEG RGB ≤ max_edge, không EXIF, không COM, không APP1–APP15, sau khi đã duyệt từng marker. Ngoài ra sửa thêm lỗi Pillow giữ lại comment khi nén lại ảnh.
  - Cache SHA-256 có TTL, trả header `X-Cache`.
  - `Server-Timing` theo từng chặng, trả thêm `usage` token, log JSON theo chặng (không chứa dữ liệu người dùng).
- D6: Replay/Record theo SHA-256 của ảnh gốc, trả header `X-Replay`.
- D1: `eval_receipts.py` thêm `item_count_accuracy`, `items_sum_match`, `silent_wrong`, p50/p95, completion_tokens, CSV từng ảnh, tham số cấu hình CŨ/MỚI.

**Bằng chứng:** LEAD tự chạy lại `pytest` được `122 passed`. LEAD đọc lại diff `imaging.py` (đường đi thẳng không làm lọt metadata) và đường đi replay/cache trong `main.py`.

**Sự cố / môi trường**
- `.venv` cũ trỏ tới Python 3.12 của máy khác nên agent tạo lại bằng Python 3.14. `.venv` nằm trong gitignore, không ảnh hưởng repo.
- vm-01 (`10.0.1.216:8000`) **timeout từ máy này**, và chưa có thư mục `eval-data/`. Vì vậy chưa đo được độ chính xác thật của `receipt_v4` so với `receipt_v3`.

**Quyết định**
- **QĐ-16** — Giữ mặc định các cờ N2 ở hành vi CŨ cho tới khi có eval thật trên vm-01. Chỉ bật `COMPACT_SCHEMA` làm mặc định nếu eval ≥30 ảnh cho thấy không giảm `exact_amount` và `silent_wrong = 0`.
  - Lý do: rút gọn schema có thể làm model trả lời kém hơn. Không được đánh đổi độ chính xác để lấy độ trễ khi chưa có số liệu.
- **QĐ-17** — Bổ sung mục 9 "AI service" vào `HOP-DONG-API.md` theo đề xuất của W4.

**Treo (giao người)**
- Lã Quân: vào mạng nội bộ tới vm-01, gom ≥30 ảnh vào `eval-data/` (che thông tin cá nhân), chạy eval CŨ/MỚI.
- Nếu tới 10/12 vẫn không vào được vm-01: báo cáo N2 chỉ gồm phần đo được ở client và server (cache, bỏ nén lại, số byte, quy tắc trước model). Phần token/độ chính xác ghi là hạn chế.

## Phase 3.2 — W1 (Backend kết bạn) hoàn thành, LEAD duyệt và gộp (06/12)

**Kết quả:** 8 commit `be@d704bff..7e075f1`. LEAD đã fast-forward vào `be/feat/mo-rong`.
- Domain có tombstone, cancel, unfriend, reopen (gửi lại thì tái sử dụng cùng `id`).
- Migration `AddFriendships`: unique `(UserLowId, UserHighId)`, 4 index, FK `NoAction`, `RowVersion`.
- Endpoint friendships và users/search. Helper `ConditionalList` (ETag/304 + `X-Server-Time`) dùng lại được cho các danh sách khác.
- Rate limit search 30/phút/user (cấu hình được).
- Tool seed 10k/100k user (chỉ chạy ở Dev), script smoke và script race, Postman, `docs/perf`.

**Bằng chứng (LEAD chạy lại sau khi gộp)**
- Build 0 cảnh báo, 0 lỗi. Test Domain 27/27, Application 36/36.
- DB có migration `20261206050402_AddFriendships`, còn đúng 4 user ban đầu.
- Theo báo cáo W1:
  - Smoke đủ luồng: tìm → mời → accept → ETag → 304 body 0 byte → unfriend ra `deleted:true` → mời lại dùng cùng `id`.
  - Race 30 vòng A và B mời nhau cùng lúc: không có 500, toàn 201/409.
  - 32 request search liên tiếp: 30×200 và 2×429.

**Phát hiện kỹ thuật (đưa vào báo cáo N6)**
- EF `StartsWith` sinh `LIKE @p ESCAPE '\'`. Mẫu LIKE có tham số khiến SQL Server **không seek được index** và phải Index Scan.
- W1 đổi sang `NormalizedUserName >= @lo AND <= @hi AND LIKE @pattern` để có Index Seek. Logical reads trên 100.007 user (TOP 21):

  | Truy vấn | EF StartsWith | Range (MỚI) | Contains (CŨ) |
  |---|---|---|---|
  | `NG` | 1.406–1.475 | 89–96 | 100–190 |
  | `NGUYEN_AN11` | 2.287 | 15 | 2.288–2.290 |
  | không khớp | 2.275 | 3 | 2.275 |

  Đây là ví dụ tốt cho mục "bẫy của cách làm mặc định": dùng ORM đúng cú pháp nhưng vẫn quét toàn bảng.
- Khi đo bằng sqlcmd phải bật `-I` (QUOTED_IDENTIFIER). Thiếu cờ này, SQL Server bỏ qua filtered index `UserNameIndex` và quét PK khoảng 12.600 reads. Lần đo đầu bị sai vì lý do này nên đã bỏ.

**Quyết định**
- **QĐ-18** — Chấp nhận cả 7 đề xuất sửa hợp đồng của W1, ghi thành mục 3.1 "Quy ước đã chốt" trong `HOP-DONG-API.md` (app@cb1df9d) và gửi cho W2 (msg_ceed16e44063).
  - Nguyên tắc: code đã test và chạy thật thì hợp đồng theo code, trừ khi code sai nghiệp vụ.
- **QĐ-19** — Khi đo N6 ở chế độ CŨ, nâng `RateLimiting:UserSearchPerMinute` lên 1000.
  - Lý do: CŨ gửi một request cho mỗi ký tự. Nếu bị 429, số đo phản ánh rate limit chứ không phản ánh hiệu năng tìm kiếm.
- **QĐ-20** — Tạo `split-vectors.json` gồm 3 nhóm: equal, custom và customRebalance (cho UI khóa ô). LEAD đã kiểm tra mọi ca bằng Python trước khi commit. Backend và App cùng đọc file này.

## Phase 4 — Đợt agent 2: W5 Backend ShareBill + thông báo (bắt đầu 06/12)

| Agent | Model | Dispatch | Workspace | Phạm vi |
|---|---|---|---|---|
| W5 | Claude Opus 5.5 | ctx_d740b2695b15 | worktree be `w5-backend-sharebill`, tách từ `feat/mo-rong` đã có W1 | ShareBill (equal + custom, Largest Remainder ở Domain), Idempotency-Key, DeviceTokens, NotificationOutbox ghi cùng transaction cho 5 loại sự kiện, dispatcher nền có retry/backoff/dead-letter, `INotificationSender` (Logging mặc định, FCM bật khi có credential), `DispatchMode=Outbox\|Inline` để đo, smoke |

**Quyết định**
- **QĐ-21** — Push được viết theo kiểu cắm sau: Firebase chưa có thì dùng `LoggingNotificationSender`. Khi có file service account thì chỉ cần trỏ `Fcm:CredentialPath`, không phải sửa code.
  - Lý do: không để việc thiếu Firebase chặn các phần khác, và hộp thông báo C3 vẫn chạy được ngay.
- **QĐ-22** — Có công tắc `Notifications:DispatchMode = Inline` (CŨ) / `Outbox` (MỚI), kèm `FakeSendDelayMs`.
  - Lý do: giữ khả năng đo "gửi push đồng bộ trong request" so với "outbox". Đây là phần server của N4/N5, dù N4 phía app đã dời sang sau ngày nộp.
- **QĐ-23** — Chưa mở agent cho ShareBill UI và nhận push trên app.
  - Lý do: phần này phụ thuộc tầng mạng của W2 (OkHttp, Auth, Room migration). Làm song song sẽ xung đột Room và DI. Sẽ mở ngay sau khi gộp W2.

## Phase 3.3 — W3 (App N1/N2) hoàn thành, LEAD duyệt và gộp (06/12)

**Kết quả:** 6 commit `app@d08bbe3..d71532d`, gộp vào `feat/mo-rong` bằng merge commit `app@3807fe3`.
- **N1** (`aiImagePipelineOptimized`):
  - CŨ giữ nguyên 100% code gốc: 2048 px, q90, mở file 3 lần, vòng lặp `inSampleSize` gốc. LEAD đã đối chiếu `prepareLegacy`.
  - MỚI:
    - API 28+ dùng `ImageDecoder` decode thẳng về cạnh dài ≤1600 px. API 26–27 dùng `BitmapFactory` mở file đúng 1 lần, `inSampleSize` tính đúng.
    - JPEG q85, có tùy chọn WebP. Không mang EXIF/GPS.
    - Không chạy ML Kit song song khi AI server đang bật; ML Kit chỉ chạy dự phòng khi server lỗi.
  - Ghi PerfStats: thời gian, số byte, native heap trước/đỉnh/sau.
- **N2 phía app:**
  - `aiPersistentCache`: cache file JSON theo SHA-256 ảnh nguồn. Cache hit thì bỏ qua cả decode lẫn request mạng.
  - `quickEntryRuleFirst`: khớp danh mục/tài khoản không dấu, xử lý trên máy khi đủ tin cậy.
- Parse đủ `items`, `date`, `scene`, `discounts`, `surcharges`.
- Công cụ đo `AiPipelineBenchActivity` (debug/benchmark), androidTest, hướng dẫn `docs/04-do-luong/N1-N2-HUONG-DAN.md`.

**Bằng chứng (báo cáo W3)**
- Unit test: 51 suite, 383 test, 0 lỗi. `assembleDebug` và `assembleBenchmark` thành công.
- APK benchmark 49.387.061 B, chỉ +33.052 B so với V2.
- Chưa có số đo trên thiết bị: lúc chạy không có emulator hay máy thật nào kết nối.

**Phát hiện của LEAD: lỗi phương pháp**
- Bộ 100 câu Quick Entry (79% xử lý trên máy, đúng 100% trên nhánh quy tắc) **do chính agent viết quy tắc tự soạn**. Đây là rò rỉ dữ liệu kiểm thử ("học tủ"), nên con số này **không được đưa vào báo cáo như kết quả đánh giá**.
- **QĐ-25** — Tạo bộ thử độc lập 120 câu bằng agent W6 (Claude). W6 bị cấm đọc `QuickEntryRules.kt` và bộ 100 câu cũ. Báo cáo dùng số của bộ độc lập. Bộ 100 câu chỉ là test hồi quy.
  - Bổ sung khi có người: mỗi thành viên gõ 10 câu thật của mình làm bộ thứ ba.
- **QĐ-24** — Chấp nhận cache AI dùng file thay cho Room. Hợp đồng mục 8 đã sửa (app@8badfb2).
  - Lý do: tránh xung đột migration với W2. Cache hit còn bỏ qua được bước decode, nhanh hơn thiết kế dùng Room ban đầu.
- **QĐ-26** — Yêu cầu W2 tự merge `feat/mo-rong` (đã có W3) vào nhánh của mình và giải xung đột `PerfFlags`/`PerfControlActivity` trước khi báo xong.
  - Lý do: người viết code hiểu rõ phần của mình hơn LEAD, nên tự giải xung đột ít rủi ro hơn.

| Agent | Model | Dispatch | Workspace | Phạm vi |
|---|---|---|---|---|
| W6 | Claude Opus 5.5 | ctx_85a395dbf114 | worktree app `w6-qe-holdout` | Bộ thử độc lập 120 câu (everyday / informal / tricky), test in bypass, độ chính xác, silent_wrong và danh sách ca sai. Không sửa quy tắc |

## Phase 3.4 — W6 bộ thử độc lập Quick Entry, LEAD gộp (06/12)

**Kết quả:** 2 commit `app@3b1f020, 63499dd`, gộp bằng `app@baa73f6`. Chỉ thêm file test và dataset, không đụng code chính (LEAD đã kiểm tra `git diff --stat -- app/src/main` rỗng).
- `quick_entry_vi_holdout_120.json` gồm 120 câu: everyday 60, informal 30, tricky 30. W6 soạn **mà không đọc** `QuickEntryRules.kt` hay bộ 100 câu cũ.
- Fixture danh mục/tài khoản được tách ra `QuickEntryEvalFixtures.kt` để hai test dùng chung.

**Số chính thức cho báo cáo (N2 — Quick Entry ưu tiên quy tắc, quy tắc v1):**

| Nhóm | Xử lý trên máy | Số tiền | silent_wrong | Danh mục | Đúng mọi trường |
|---|---|---|---|---|---|
| Tất cả (120) | 95 (79,2%) | 95/95 | **0** | 86/95 (90,5%) | 84/95 (88,4%) |
| everyday (60) | 55 (91,7%) | — | 0 | 53/55 | 53/55 (96,4%) |
| informal (30) | 25 (83,3%) | — | 0 | 23/25 | 22/25 (88,0%) |
| tricky (30) | 15 (50,0%) | — | 0 | 10/15 | 9/15 (60,0%) |

So với bộ 100 câu tự soạn (bypass 79%, đúng 100%), tỷ lệ bypass gần như giữ nguyên, nhưng độ chính xác danh mục giảm khoảng 10 điểm. Điều này **chứng minh có hiệu ứng học tủ** và cho thấy cần một bộ thử độc lập. Đây là luận điểm phương pháp nên đưa vào báo cáo.

Các ca khó đều được chuyển cho server, không có ca nào trả số tiền sai: số viết bằng chữ, số không có đơn vị, câu có hai số, câu nhiễu.

11 ca sai trên nhánh quy tắc:
- Danh mục (8 ca): trà sữa/nước mía → Cà phê; "grab food" → Di chuyển; "sửa ống nước" → Nước; "mẹ cho" → Trợ cấp. Một vài ca có thể tranh luận được.
- Ngày (2 ca): viết tắt "hqua"; ngày tuyệt đối 15/10 bị gán thành hôm nay.
- Loại giao dịch (1 ca): "lì xì cháu" bị đoán thành thu nhập. Đây là lỗi nặng nhất.

**Quyết định**
- **QĐ-27** — Số trên bộ held-out với quy tắc v1 là **số chính thức**, được chốt trước khi sửa bất cứ gì.
- **QĐ-28** — Chỉ sửa 2 lỗi an toàn tổng quát theo nguyên tắc "mơ hồ thì để server làm": (1) câu có ngày tuyệt đối thì chuyển cho server; (2) từ hai chiều như lì xì/mừng/biếu/cho mà không rõ chiều thì chuyển cho server.
  - **Không** sửa danh mục, **không** thêm viết tắt "hqua". Làm vậy là tinh chỉnh theo bộ thử và sẽ làm mất tính độc lập.
  - Số sau khi sửa (v2) ghi là "đã nhìn thấy bộ thử". Muốn đánh giá v2 sạch thì cần bộ thứ ba do thành viên tự gõ.
  - Giao lại cho W3 (msg gửi tới ctx_32ad5bc75c8b).
