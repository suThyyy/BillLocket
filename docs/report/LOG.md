# Nhật ký thực hiện (lead: Claude)

Mỗi worker ghi log chi tiết riêng trong `docs/report/logs/<tên-worker>.md`. File này là nhật ký tổng của lead: quyết định, phân việc, merge, kết quả đo.

## Phân công

| Worker | Agent | Worktree/nhánh | Phạm vi |
| --- | --- | --- | --- |
| W1 `startup` | Claude | child `perf-startup` | Nhóm 4: R8, Baseline Profile, khởi tạo trì hoãn `AndroidPortableBackup` |
| W2 `paging` | Claude | child `perf-paging` | Nhóm 1: Paging 3 + keyset cho Search; N4 ổn định Compose |
| W3 `flow-sql` | Antigravity | child `perf-flow-sql` | Nhóm 2/3 còn lại: H4 widget, H7 map, bộ đếm phát lại Flow, test EXPLAIN QUERY PLAN |
| W4 `report` | Antigravity | child `perf-report` | Bản nháp báo cáo theo khung Nhóm 2 + hướng dẫn đo |
| Lead | Claude | `suThyyy/inspect-mobile-optimization-repo` | Rà soát kế hoạch, merge, đo trên emulator, hoàn thiện báo cáo |

## Môi trường

- JDK 17: `C:\Program Files\Java\jdk-17` (JAVA_HOME mặc định của máy là JDK 25, phải ghi đè).
- Android SDK: `%LOCALAPPDATA%\Android\Sdk`. Không có máy thật cắm vào; dùng AVD `Pixel_8_Pro`.
- Chỉ lead dùng emulator (một thiết bị, cùng applicationId → các worker chạy song song sẽ cài đè nhau).

## Nhật ký

| Thời điểm | Sự kiện |
| --- | --- |
| 2026-11-28 | Rà soát kế hoạch → `00-PLAN-REVIEW.md`. Gắn tag cục bộ `perf-baseline` tại `92c56d9`. |
| 2026-11-28 | Khởi chạy W1–W4 (run `run_c95d8c530a37`): W1 `ctx_42f85606e9f6`, W2 `ctx_9b2efb7a7b38`, W3 `ctx_44a3fcdc1340`, W4 `ctx_1b9f94c40890`. Spec của từng worker lưu trong lịch sử Orca. |
| 2026-11-28 | W2 phát hiện worktree con được tạo từ `main` (92c56d9), thiếu hạ tầng perf. Lead cho cả 4 worker `git merge --ff-only 59515ec` rồi làm tiếp. |
| 2026-11-28 | W3, W4 (Antigravity) kết thúc lượt khi lệnh còn chạy nền; lead nhắc chạy foreground và làm tiếp. |
| 2026-11-28 | W4 xong (`38cbff0`, `4659c15`): `BAO-CAO.md` (khung Nhóm 2, công thức 2.1–2.12, mục 3.6 N1–N7, 22 chỗ TODO lead), `HUONG-DAN-DO.md`, `README.md`. Lead đối chiếu Bảng 4.5 với `s8-repository-timing.txt`: khớp. Merge vào nhánh lead (`141ceba`). |
