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
| 2026-11-28 | Khởi chạy W1–W4. |
