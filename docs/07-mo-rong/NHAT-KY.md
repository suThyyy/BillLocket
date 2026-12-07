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
- APK benchmark 49.387.061 B, chỉ +34.052 B so với V2 (sửa 06/12: trước đó ghi nhầm +33.052, W8 phát hiện).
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

## Phase 3.5 — W2 (App mạng, đăng nhập, bạn bè, N3, N6) hoàn thành, LEAD gộp (06/12)

**Kết quả:** 7 commit cộng 1 merge, gộp vào `feat/mo-rong` bằng `app@2234dc1`. W2 đã tự merge W3 và tự giải xung đột `PerfFlags`/`PerfControlActivity` theo QĐ-26.
- Thêm OkHttp với một client dùng chung; client gọi `/auth/refresh` tách riêng, không gắn auth.
- `AuthInterceptor` gắn token; `TokenAuthenticator` có Mutex để chỉ một request đi refresh.
- Token mã hóa bằng Keystore (tách `KeystoreSecretCipher` dùng chung).
- `BackendSettingsStore`: base URL mặc định là `10.0.2.2` trên emulator, `127.0.0.1` trên máy thật.
- Room v3 (`MIGRATION_2_3`): bảng `remote_friendships` và `sync_state`. `clearAllRemote()` xóa trong một transaction khi đăng xuất.
- Màn hình: Đăng nhập/Đăng ký, Tài khoản & máy chủ, Bạn bè 3 tab, Tìm bạn.
- **N3** — flag `syncMode` có 3 chế độ: FULL (đi hết các trang rồi thay toàn bộ), SWR (đọc cache trước, làm mới sau), ETAG (304 thì không ghi DB). Ghi PerfStats thời gian tới khi hiện danh sách và số byte tải về.
- **N6** — flag `searchCancelCache`: debounce, hủy `Call` thật, cache tiền tố. Ghi PerfStats số request gửi, số request bị hủy, số lần kết quả về lệch thứ tự.
- `NetworkThrottleInterceptor` (preset 3G) chỉ có ở debug/benchmark/before.

**Bằng chứng (LEAD chạy lại trên cây đã gộp W2 + W3 + W6)**
- `testDebugUnitTest`: **410 tests, 0 failures, 0 errors**.
- `assembleDebug` và `assembleBenchmark` build thành công.
- APK benchmark 49.641.912 B, tăng +288.903 B (+0,59%) so với V2. Phần tăng chủ yếu do OkHttp/Okio.
- Test quan trọng:
  - 20 request song song cùng gặp 401 → chỉ đúng 1 lần gọi `/auth/refresh`.
  - Hủy coroutine → `Call.isCanceled()`.
  - Nhận 304 → không ghi DB.
  - Chế độ CŨ của N6 tạo ra lệch thứ tự (`outOfOrder = 1`), đúng như thiết kế.

**Chưa làm:** chưa chạy instrumented test (chưa có thiết bị), chưa thử tay với backend thật, chưa có số đo trên thiết bị.

**Quyết định**
- **QĐ-29** — Cập nhật hợp đồng theo W2 (app@a6b4e76):
  - Tên trong hợp đồng là tên logic; cột SQLite dùng snake_case.
  - DB hiện ở v3, đợt tiếp theo phải lên 3→4.
  - `endpoint_key` có dạng `<resource>:<view>`.
  - `/auth/logout` cần Bearer.

## Phase 3.6 — W3 v2: sửa an toàn Quick Entry (06/12)

**Kết quả:** commit `app@b82e5ae`, gộp bằng `app@718971f`.
- Câu có **ngày tuyệt đối** (dd/mm, yyyy-mm-dd, "ngày/hôm/mùng N") → chuyển cho server.
- Câu có **từ hai chiều** (lì xì, mừng, biếu, cho) mà không rõ chiều → chuyển cho server.
- Không chỉnh danh mục, không thêm viết tắt (đúng QĐ-28).

**Số đo v1 → v2**

| Bộ | Bypass | silent_wrong | Đúng loại | Danh mục | Đúng mọi trường |
|---|---|---|---|---|---|
| held-out 120 — v1 (**chính thức**) | 95 (79,2%) | 0 | 94/95 | 86/95 | 84/95 (88,4%) |
| held-out 120 — v2 (đã thấy bộ thử) | 92 (76,7%) | 0 | 92/92 | 84/92 | 83/92 (90,2%) |
| tự soạn 100 — v1 → v2 | 79 → 77 | 0 → 0 | 100% | 100% | 100% |

- Đánh đổi: hết lỗi sai loại giao dịch và sai ngày, đổi lại tỷ lệ bypass giảm 2,5 điểm.
- Có 1 ca bị chặn quá tay: "thức ăn cho mèo" bị chuyển cho server vì chứa chữ "cho". Đây là hệ quả của quy tắc bảo thủ. Ca này không sai, chỉ chậm hơn.
- Unit test của W3 trên nhánh riêng: 385/385 pass.

**Quyết định**
- **QĐ-30** — Giữ v2 trong code, vì an toàn quan trọng hơn tỷ lệ bypass. Báo cáo trình bày cả hai dòng v1 và v2, nói rõ số chính thức (độc lập) là v1, còn v2 là bản sửa sau khi đã thấy lỗi. Số sạch cho v2 cần bộ thứ ba do thành viên tự gõ.

## Phase 5 — Đợt 2 phía app: W7 = W2 làm tiếp (06/12)

| Agent | Dispatch | Workspace | Phạm vi |
|---|---|---|---|
| W7 (W2 làm tiếp, Claude) | ctx_bf00bdb958fc | worktree `w2-app-network`, merge `feat/mo-rong@718971f` trước khi làm | Room 3→4 (share bills, participants, notifications); chia đều + rebalance tùy chỉnh đọc `split-vectors.json`; tạo bill từ giao dịch kèm Idempotency-Key; danh sách và chi tiết bill (FULL/SWR/ETAG); claim/confirm/cancel; hộp thông báo; **N5** `pushInsteadOfPolling` (CŨ polling 30 s, MỚI FCM data); FCM cắm sau (build xanh khi không có `google-services.json`); xin quyền POST_NOTIFICATIONS; hướng dẫn đo N3/N5/N6 |

**Quyết định**
- **QĐ-31** — Giao W7 cho chính worker W2 thay vì mở agent mới.
  - Lý do: W2 nắm mẫu mạng/Room/ETag nó tự viết, ít rủi ro sai kiến trúc hơn. Room vẫn chỉ có một chủ, đúng QĐ-13.
- **QĐ-32** — Chỉ apply plugin `google-services` khi có file `app/google-services.json`. Mọi lệnh gọi Firebase được bọc bằng `FirebaseApp.getApps()`.
  - Lý do: Firebase chưa được tạo, nhưng build và demo polling không được phép hỏng vì thiếu Firebase.
- **QĐ-33** — Chưa tự cài emulator và system image tối nay.
  - Lý do: tải về khoảng 1,5–2 GB lên ổ C (đang đầy 93%), cần bật ảo hóa, và việc này người dùng làm trong Android Studio Device Manager nhanh hơn.
  - Đưa vào **việc đầu tiên sáng 07/12**: tạo AVD Google Play API 34 x86_64 để chạy thử end-to-end và chạy instrumented test (migration Room).

## Phase 4.1 — W5 (Backend ShareBill + thông báo) hoàn thành, LEAD gộp (06/12)

**Kết quả:** 8 commit `be@8164ce1..e263c6f`, LEAD fast-forward vào `be/feat/mo-rong`.
- ShareBill chia đều và chia tùy chỉnh. Thuật toán Largest Remainder đặt ở Domain, test đọc `split-vectors.json`.
- Migration `AddShareBills`: bảng cũ có 0 dòng, migration có chốt `THROW` để không chạy nhầm trên bảng có dữ liệu.
- Idempotency: filter mở transaction và INSERT giữ chỗ trước khi chạy action. Bill, outbox và bản ghi idempotency commit cùng lúc. Chỉ lưu response 2xx.
- Outbox ghi trong cùng `SaveChanges` cho 5 loại thông báo, bao gồm việc sửa các handler kết bạn của W1.
- Dispatcher nền có backoff và đưa vào dead-letter sau 5 lần thất bại. `LoggingNotificationSender` dùng khi chưa có Firebase; `FcmNotificationSender` (FirebaseAdmin 3.7.1) tự bật khi có credential.
- Có `DispatchMode` Inline/Outbox kèm `FakeSendDelayMs`, và header `Server-Timing` để đo.
- DeviceTokens, `/notifications` (có ETag), đánh dấu đã đọc. Smoke script, seed, Postman, README.

**Bằng chứng (LEAD chạy lại sau khi gộp)**
- Build 0 cảnh báo, 0 lỗi.
- Test: Domain 65/65, Application 68/68, Infrastructure 4/4.
- Không có file credential Firebase nào bị commit.
- Theo báo cáo W5, smoke trên API thật cho `fails=0` ở cả hai chế độ Outbox và Inline. Ca đáng chú ý: 3 request đồng thời cùng một key chỉ tạo 1 bill; chia đều 100.000 cho 3 người ra 33.334/33.333/33.333; custom lệch tổng bị chặn; ETag trả 304; luồng claim → confirm → settled chạy đúng.
- DB được dọn về 4 user ban đầu, API đã tắt.

**Quyết định**
- **QĐ-34** — Chấp nhận 6 đề xuất của W5 và ghi thành mục 4.1 trong hợp đồng (app@2b4e61a), gửi cho W7 (msg_c89db60916d8). Các điểm chính: mã `BILL_NOT_OPEN`, claim/confirm idempotent trả 200 no-op, `NOT_FRIENDS.userIds`, header `Idempotent-Replayed`.
- **QĐ-35** — Server sắp `/notifications` theo `updatedAt`, app tự hiển thị theo `createdAt`.
  - Lý do: một khóa thứ tự chung giữ cho ETag/delta thống nhất trên mọi danh sách. Thứ tự hiển thị là việc của giao diện, xử lý ở cache Room.
- **QĐ-36** — Giữ FCM registration token cho đợt này. Firebase Installation ID ghi vào việc sau khi nộp.
  - Lý do: API vẫn chạy được. Chuyển sang FID đụng cả app lẫn server mà không tạo thêm bài tối ưu nào.

**Trạng thái Backend sau đợt 2:** Phần Backend của Kịch bản 0 đã đủ: A0, A1, B1, B2 (equal + custom), B4, C1–C3. Còn lại phía Backend chỉ là chạy FCM thật khi có Firebase và đo Inline so với Outbox.

## Sự cố 06/12 — W7 chạm giới hạn phiên của Claude

- W7 (ctx_bf00bdb958fc) dừng vì hết hạn mức 5 giờ của Claude, reset lúc 14:50. Orca tự cho chạy tiếp; lúc 14:50:41 LEAD kiểm tra thấy `liveness=live, activity=working`.
- **QĐ-37** — Giữ W7 trên Claude, không chuyển agent giữa chừng.
  - Lý do: W7 đang dở migration Room 3→4 và UI. Chuyển sang agent khác phải làm lại ngữ cảnh và dễ đụng đúng file đang sửa.
  - Phương án dự phòng: nếu W7 dừng lại vì hạn mức trước khi xong, LEAD `worker-stop` rồi `worker-start --task task_c3cd098da067 --retry-of ctx_bf00bdb958fc --agent antigravity` (Neon) để làm tiếp từ các commit đã có trên nhánh `w2-app-network`.
- **Bài học cho các đợt sau:** hạn mức Claude dùng chung cho các worker Claude và cho chính LEAD. Việc dài và độc lập nên chia đều sang Antigravity (Neon).

## Phase 5.1 — W7 (App ShareBill, hộp thông báo, N5) hoàn thành, LEAD gộp (06/12 chiều)

**Kết quả:** 6 commit `app@aca2d0a..91664df`, gộp vào `feat/mo-rong` bằng `app@a2ec8b6`.
- Room 3→4 thêm 3 bảng `remote_*` (share bills, participants, notifications), có migration test (androidTest).
- Chia đều và rebalance tùy chỉnh; test đọc `split-vectors.json`.
- Tạo bill từ giao dịch chi tiêu (chia đều hoặc tùy chỉnh), gửi kèm Idempotency-Key.
- Danh sách và chi tiết bill chạy theo FULL/SWR/ETAG; claim/confirm/cancel.
- Hộp thông báo: server trả theo `updatedAt`, app hiển thị theo `createdAt`.
- **N5** — flag `pushInsteadOfPolling`: CŨ = WorkManager poll 30 s; MỚI = FCM data message → hiện thông báo theo nhóm → làm mới danh sách bằng If-None-Match.
- FCM chỉ bật khi có `app/google-services.json` (QĐ-32). File này đã gitignore và không có trong repo.
- Xin quyền POST_NOTIFICATIONS sau khi đăng nhập.
- Thêm `docs/04-do-luong/N3-N5-N6-HUONG-DAN.md`.

**Bằng chứng (W7):** khi KHÔNG có `google-services.json`, `testDebugUnitTest` cho 428 tests, 0 failures. `assembleDebug`, `compileDebugAndroidTestKotlin`, `assembleBenchmark` đều build xanh. APK benchmark 49.808.950 B, +455.941 B (+0,92%) so với V2.

**LEAD bổ sung**
- **QĐ-38** — Thêm `createdAt`, `title`, `body` vào data push (be@f40b7e3, thêm test; Backend 65 + 69 + 4 test pass).
  - Lý do: đo độ trễ push không cần gọi lại `/notifications`; nếu gọi lại thì chính lần gọi đó làm sai số đo. App đã ưu tiên đọc `data.createdAt` và vẫn giữ đường dự phòng.
- **QĐ-39** — Hợp đồng: `appId` = packageName. `DELETE /devices/fcm-token` vẫn có body trong đợt này (dời việc đổi route sang sau khi nộp vì không có proxy ở môi trường demo).

**Rủi ro W7 nêu, LEAD ghi nhận**
- WorkManager polling bị Doze giãn chu kỳ khi máy nằm yên. Đây là đặc tính thật của cách làm CŨ và nên đưa vào phần phân tích N5.
- `onMessageReceived` dùng `runBlocking` để làm mới danh sách. Mạng rất chậm có thể chạm giới hạn khoảng 20 s của FCM. Chấp nhận trong đồ án; sau khi nộp sẽ chuyển sang enqueue WorkManager expedited.
- Push nhận được khi flag CŨ đang bật thì bị bỏ qua, để không hiện thông báo đôi.

**Kiểm chứng của LEAD trên cây đã gộp W7 (app@a2ec8b6 + sửa comment):**
- Lần build đầu lỗi `collectBenchmarkDependencies: Java heap space`. Nguyên nhân: Gradle daemon (`-Xmx2048m`) đã chạy nhiều lượt liên tiếp, lúc đó RAM trống chỉ còn 1,1/15,7 GB. Không phải lỗi code.
- Sau `gradlew --stop` và build lại: `testDebugUnitTest` cho **428 tests, 0 failures**. `assembleDebug`, `compileDebugAndroidTestKotlin`, `assembleBenchmark` đều xanh. APK benchmark **49.808.950 B**.
- **QĐ-40** — Chưa tăng `org.gradle.jvmargs`. Khi build bản đo, dừng daemon trước (`gradlew --stop`) và đóng bớt ứng dụng nặng.
  - Lý do: tăng heap trên máy 16 GB đang chạy nhiều agent chỉ dời lỗi sang chỗ khác. Ghi vào hướng dẫn đo.

## Mốc M1+M2 (kế hoạch 11.6) — trạng thái cuối 06/12

Phần **viết code** của Kịch bản 0 đã xong, sớm khoảng 3 ngày so với kế hoạch (mốc chốt code là 09/12 22:00):

| Hạng mục | Trạng thái | Commit |
|---|---|---|
| A0, A1 (Backend xác thực nền, kết bạn, tìm user) | ✅ | be@974f703, be@7e075f1 |
| B1, B2 (equal + custom), B4 (Backend) | ✅ | be@e263c6f |
| C1–C3 Backend (outbox, device token, inbox, FCM cắm sau) | ✅ | be@e263c6f, be@f40b7e3 |
| A2 App (đăng nhập, Bạn bè, Tìm bạn) + N3 + N6 | ✅ | app@2234dc1 |
| N1, N2 app | ✅ | app@3807fe3, app@718971f |
| Bộ thử độc lập Quick Entry | ✅ | app@baa73f6 |
| App ShareBill, Inbox, N5 | ✅ | app@a2ec8b6 |
| AI service D4, N2 server, D6, D1 | ✅ | ai@fedc3ad |
| Chạy thử end-to-end trên emulator/máy thật | ⏳ cần AVD hoặc máy | — |
| FCM thật | ⏳ cần Firebase | — |
| Eval OCR trên vm-01 | ⏳ cần mạng nội bộ và ảnh | — |
| Số đo trên thiết bị (N1, N2, N3, N5, N6) | ⏳ | — |
| Báo cáo V3 | ⏳ | — |

## Phase 6 — Chuẩn bị đo và báo cáo (06/12 chiều)

| Agent | Model | Dispatch | Workspace | Phạm vi |
|---|---|---|---|---|
| W8 | Gemini 4 Neon High | ctx_f8960a8c01b4 | worktree app `w8-report-draft` | Nháp `BAO-CAO-V3-PHAN-MO-RONG.md`: Ch.1 (1.x, H15–H20), Ch.2 (2.9–2.11), Ch.3 (3.6 N1–N6), Ch.4 (4.8–4.10 có ô `[CHỜ ĐO]`), Hạn chế, phụ lục, câu hỏi vấn đáp theo người phụ trách |

- LEAD viết `CHECKLIST-07-12.md`: tạo AVD, chạy backend + seed, cài app, các bước chạy thử đầu-cuối, cắm Firebase, eval OCR, bộ Quick Entry thứ ba, bảng phân công đo.

**Quyết định**
- **QĐ-41** — Viết nháp báo cáo song song với việc chờ thiết bị. Mọi số chưa đo để `[CHỜ ĐO]`, chỉ điền số đã có thật trong nhật ký.
  - Lý do: phần lý thuyết và cơ chế không phụ thuộc số đo. Viết sớm thì thứ 5–6 chỉ còn việc điền số và luyện vấn đáp.
- **QĐ-42** — Giao W8 cho Neon (Antigravity) thay vì Claude.
  - Lý do: hạn mức Claude dùng chung với LEAD và các worker khác (bài học QĐ-37). Việc viết dài, độc lập, ít rủi ro xung đột file nên hợp với Neon.

## Phase 6.1 — W8 nháp báo cáo V3 hoàn thành, LEAD gộp (06/12)

**Kết quả:** `docs/07-mo-rong/BAO-CAO-V3-PHAN-MO-RONG.md` (579 dòng, khoảng 18–20 trang in), commit `app@b1e878f`, gộp vào `feat/mo-rong`.
- Phần 1–5: Ch.1 (1.x, H15–H20), Ch.2 (2.9–2.11), Ch.3 (3.6 N1–N6), Ch.4 (4.8–4.11), Kết luận, Phụ lục.
- Phần 6: ngân hàng 18 câu vấn đáp, chia theo Thy / Lã Quân / TV3 / TV4.
- Không sửa `BAO-CAO-V2.md` hay mã nguồn.

**LEAD kiểm tra:** rà các con số có đơn vị không nằm trong ô `[CHỜ ĐO]`. Tất cả đều có nguồn:
- số trong nhật ký;
- số tính từ cấu trúc code (3→1 lần mở file, bộ nhớ lý thuyết W×H×4);
- chỉ tiêu cần đạt.

Nhận định "tail 5–12 s" trích từ tài liệu được đánh dấu thêm `[CẦN KIỂM TRA NGUỒN]`. Tổng số kiểm thử tự động 688 = app 428 + backend 138 + AI 122, khớp với nhật ký.

**Còn mở trong nháp**
- 34 ô `[CHỜ ĐO]`: thiết bị Giai đoạn 2; N1 thời gian, heap, dung lượng, upload 3G; N2 các chặng, token, độ chính xác OCR, cache đĩa; độ trễ Quick Entry cục bộ so với 4B; N3 TTFD, byte, tỷ lệ 304; N6 app; Inline so với Outbox; N5 30 phút; Kết luận.
- 4 chỗ `[CẦN KIỂM TRA NGUỒN]`: [41] OkHttp Calls, [47] PagedAttention SOSP'23, [48] Microsoft Learn Filtered Index, và con số tail 5–12 s.

**Sửa sai:** nhật ký Phase 3.3 ghi APK sau W3 tăng +33.052 B. Đúng là **+34.052 B** (49.387.061 − 49.353.009). W8 phát hiện, LEAD đã sửa.

**Quyết định**
- **QĐ-43** — Chưa gộp nháp vào `BAO-CAO-V2.md`/V3 chính thức. Chỉ gộp sau khi đã điền đủ `[CHỜ ĐO]` từ số đo thật (dự kiến 10/12). Trước khi xuất docx/pdf phải kiểm tra lại cả 4 nguồn `[CẦN KIỂM TRA NGUỒN]`.

## Phase 6.2 — Chạy thử đầu-cuối và đo trên RMX3370 (đêm 07/12)

**Bối cảnh:** RMX3370 kết nối lại được qua adb, nên QĐ-12 (mượn máy/emulator) không còn cần thiết cho N1, N3, N6.

**Sao lưu máy trước khi nâng cấp:** app trên máy là bản benchmark V2 (không đọc dữ liệu được). Cài đè bản debug V2 cùng chữ ký, chép dữ liệu qua `run-as` ra `D:\Backup_BillLocket\2026-12-07_phone\app-data.tar` (4,76 GB, 30.159/30.159 file, DB khớp SHA-256, `integrity_check` ok).

**Chạy thử đầu-cuối (Backend thật qua `adb reverse`; user B điều khiển qua API)**
- Room 2→4 trên dữ liệu thật: giữ đủ 50.005 giao dịch, 30.121 ảnh, `quick_check` ok, không crash.
- Đạt: đăng nhập, tìm bạn, gửi lời mời, B chấp nhận, danh sách bạn, tạo bill tùy chỉnh từ giao dịch, B báo trả, xác nhận tới "Đã xong", hộp thông báo, polling 30 s hiện thông báo hệ thống.
- Chưa thử trên máy: đăng ký, đăng xuất/đổi tài khoản, hủy bill, FCM thật, OCR thật.

**Lỗi tìm thấy và đã sửa**
1. Màn Chia hóa đơn: phần chia tiền và nút Tạo nằm dưới toàn bộ danh sách bạn (55 người phải cuộn hết). Đã đưa lên trên, ghim nút Tạo ở đáy.
2. Xóa hết ô tiền thì tự điền "0", gõ 20000 thành 200000. App vẫn chặn tạo bill do lệch tổng. Đã sửa.
3. Bản debug thiếu `PerfControlActivity` trong manifest. Đã thêm.
4. Checklist của LEAD bảo chạy `connectedDebugAndroidTest` trên máy: lệnh này gỡ app và xóa dữ liệu. Đã sửa thành cảnh báo.

**Số đo** (CSV thô ở `docs/04-do-luong/ket-qua/`; N1, N3, N6 trên bản benchmark)
- N1 (n=15, ảnh 12 MP tự sinh): 147→78 ms; upload 412.994→235.197 B; đỉnh native heap 72.709→20.706 KB. WebP 127.862 B nhưng 222 ms.
- N3 (n=12): TTFD 3G giả lập 538,5→29 ms, cục bộ 80→30 ms; 258.096→0 B, 12/12 lần 304.
- N6 (n=10): gõ nhanh 9→1 request; gõ chậm 9→7, hai câu cuối lấy từ RAM. Độ trễ câu cuối khi gõ nhanh gần như không đổi. Không tái hiện được lệch thứ tự vì RTT giả lập cố định.
- N4 server (n=10, giả lập 100 ms/lần gửi): 20 người 2.035→23 ms.

**Quyết định**
- **QĐ-44** — Giữ JPEG q85 làm mặc định cho N1: WebP nhỏ hơn 46% nhưng mã hóa chậm gần 3 lần.
- **QĐ-45** — Báo cả kết quả kém của N6 (gõ chậm, độ trễ câu cuối, không tái hiện lệch thứ tự), và ghi rõ số N4 phụ thuộc độ trễ giả lập.

## Phase 6.3 — Firebase và đo N5 trên RMX3370 (07/12, 01:12–02:14)

- Người dùng tạo project Firebase `billlocket-5725a`, đủ 2 app id. `google-services.json` và `appsettings.Local.json` đều nằm ngoài git. APK benchmark có Firebase: 49.811.486 B.
- Push thật đầu tiên tới máy sau 3,6 s (màn hình sáng).
- Mỗi chế độ 30 phút, màn hình tắt, 5 sự kiện ở phút 3/9/15/21/27:
  - CŨ (polling 30 s): 0 lần polling, **0/5** thông báo, 0,0147 mAh. `OplusHansManager` đóng băng app từ giây thứ 9.
  - MỚI (FCM): **5/5**, độ trễ trung vị 2.157 ms (1.379–2.275), 0,163 mAh.
- Lượt polling đầu (00:46) bị loại: cử chỉ nhấc máy bật màn hình lúc 00:54, script chưa canh màn hình. Log giữ ở `ket-qua/N5/luot1_HONG_*`.
- Đã xóa các bill do phép đo N4/N5 tạo ra khỏi DB local.
- **QĐ-46** — Đổi trọng tâm N5 từ "tiết kiệm pin" sang "thông báo có tới được không". Lý do: số đo trái giả thuyết, polling không tốn pin vì bị đóng băng. Không dùng số mAh để so hai chế độ.
- **Treo:** hủy bill, đăng xuất, đăng ký trên máy (máy đã khóa); eval OCR trên vm-01.

## Phase 6.4 — Hoàn tất chạy thử trên máy (07/12 sáng)

- Đạt trên RMX3370: đăng xuất (server gỡ luôn device token), đăng ký user mới, user mới không thấy bạn bè/bill của người trước, đăng nhập lại, hủy bill.
- Người dùng không thấy thông báo của phép đo đêm: cả 6 thông báo đã hiện nhưng bị xóa lúc 02:14:04 khi script thử nghiệm `force-stop` app (Android xóa thông báo của app bị buộc dừng). Không phải lỗi app.
- **QĐ-47** — Nâng kênh thông báo lên IMPORTANCE_HIGH kèm rung, dùng id mới `billlocket_social_v2`. Lý do: kênh cũ không banner, không rung, máy để im lặng thì dễ bỏ lỡ; Android không cho nâng mức của kênh đã tạo.
  - Kiểm tra trên RMX3370: kênh mới đã ở mức 4 (banner + rung), nhưng từng thông báo vẫn bị hệ thống xếp mức 3 và không hiện banner; chỉ có biểu tượng trên thanh trạng thái. Chưa xác định nguyên nhân. Khi demo: bật "Biểu ngữ" cho BillLocket trong cài đặt thông báo và tắt chế độ im lặng, rồi thử lại.

## Phase 6.5 — Chuyển OCR sang Gemini và đo (07/12 sáng)

- Thêm `AI_UPSTREAM_PROVIDER=gemini` cạnh `vllm` (ai@67d880b và commit sau), tự thử lại 429/500/503 tối đa 2 lần, script `scripts/run-gemini.ps1`. Phần Qwen/vm-01 giữ nguyên và vẫn là mặc định.
- Bộ ảnh: 22 file người dùng gom, chủ yếu từ Internet; bỏ 1 file trùng và 1 ảnh cùng hóa đơn; còn 18 VND + 2 ngoại tệ. Đáp án do LEAD đọc từ ảnh trước khi chạy model, chờ người dùng dò lại.
- Kết quả 2 lượt xen kẽ: 17/18 đúng tổng tiền ở cả hai cấu hình, `silent_wrong = 0`; token 627→548; trung vị 2.096 và 2.133 ms.
- **QĐ-48** — Dùng Gemini cho demo và số đo, vì vm-01 chỉ vào được từ mạng nội bộ. Đánh đổi: ảnh hóa đơn được gửi sang Google; phải nói rõ trong báo cáo.
- **QĐ-49** — Không bật schema rút gọn làm mặc định: giảm token nhưng không nhanh hơn đo được, số món đúng giảm 1.
- **QĐ-50** — Hóa đơn không phải VND thì bỏ trống số tiền. Trước đó S$4.398 bị đọc thành 439.800 ₫ (có gắn cờ).

## Phase 7 — Báo cáo V3 (07/12)

- `docs/01-bao-cao/BAO-CAO-V3.md/.docx/.pdf`, 43 trang (V2 là 41), giữ format V2. Phần cũ được rút gọn, thêm H15–H20, mục 2.8, 3.5, 4.8; tài liệu tham khảo còn 36 mục, đánh lại số.
- **QĐ-51** — Bỏ khỏi báo cáo các nguồn chưa kiểm tra được ([41], [47], [48] của bản nháp).
- Nhánh Backend `feat/mo-rong` đã push. Nhánh App chưa push vì repo công khai và nhánh chứa nhật ký nội bộ; chờ người dùng quyết.
- Thử 8 ảnh khác với Gemini, 2 lượt: 6 ảnh đồ ăn/đồ uống để trống số tiền 12/12 lần; 2 ảnh chuyển khoản (đã che tên, số tài khoản) đúng số tiền 4/4 lần. Đã đưa vào V3 mục 4.8.1.
