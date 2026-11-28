# 00 — Rà soát kế hoạch 21 trước khi hoàn thiện

Người rà soát: Claude (lead). Ngày: 2026-11-28. Đối chiếu `docs/21-PERFORMANCE-MEASUREMENT-PLAN.md` với code tại commit `2e7b1cd`.

## 1. Kết luận nhanh

Kế hoạch đúng hướng và hạ tầng đo đã có đủ. Có 9 điểm cần sửa hoặc bổ sung trước khi đo lại và viết báo cáo (mục 3). Toàn bộ thay đổi so với kế hoạch gốc được ghi ở mục 4 và phải xuất hiện trong báo cáo (Chương 3, mục "Điều chỉnh so với kế hoạch").

## 2. Trạng thái từng hạng mục của kế hoạch

| Mã | Hạng mục kế hoạch | Trạng thái tại `2e7b1cd` | Bằng chứng |
| --- | --- | --- | --- |
| Hạ tầng | build `benchmark`, seeder, trace, `:macrobenchmark`, S8 | Xong | `app/src/perf`, `macrobenchmark/`, `RepositoryQueryTimingTest` |
| O1 | `page()` bằng SQL + keyset + LIMIT | Xong | `TransactionPageQuery.kt`, commit `314e611` |
| O2 | FTS4 cho tìm kiếm | Xong (commit ghi nhầm là O3) | `SearchText.kt`, commit `bad9de1` |
| O3 | Widget/Map truy vấn chuyên dụng, cache tên danh mục | Một phần: widget candidates/latest xong; `observeWidgetPhoto()` vẫn quan sát cả bảng; Map vẫn gọi `listAll()` mỗi lần phát | `TransactionRepositoryImpl.kt:156` |
| O4 | Calendar tổng hợp SQL + `distinctUntilChanged` | Xong (lẫn trong commit `4a56658` "fix" cùng tính năng AI) | `observeCalendarSql`, `CalendarFlowTest` |
| O5 | Paging 3 | Chưa làm | Không có dependency `androidx.paging` |
| O6 | R8, Baseline Profile, khởi tạo trì hoãn | Chưa làm | `isMinifyEnabled = false` |
| Đo | Bảng A/B trên máy thật | Chưa làm; chỉ có số emulator | `docs/assets/perf/*-emulator-api37` |

## 3. Điểm cần sửa trong kế hoạch

1. **Đánh số O1–O6 lệch.** Kế hoạch gọi FTS là O2, commit `bad9de1` và thư mục `o3-emulator-api37` gọi là O3; O4 thực tế là Calendar/Widget. Báo cáo dùng **nhóm kỹ thuật 1–4** theo đề tài và giữ bảng ánh xạ sang mã O cũ.
2. **Paging 3 và keyset không thay thế nhau.** `PagingSource` mặc định của Room dùng OFFSET. Cần `PagingSource` tự viết, key = `PageCursor(occurredAt, id)`.
3. **Màn cần Paging 3 là Search, không phải Home.** Home chỉ tải giao dịch của một ngày; Search bị cắt cứng ở `PageRequest.MAX_LIMIT = 200`.
4. **Khởi tạo trì hoãn ML Kit và Maps có lợi ích nhỏ.** `ImageLabeling.getClient()` đã tạo khi gọi `suggest()`; Maps chỉ khởi tạo ở màn bản đồ. Ứng viên thật: `AndroidPortableBackup` chạy `recoverInterruptedImports()` (I/O) trong `init`, được inject vào `MainApplication` → chạy trên luồng chính lúc mở app.
5. **Bảng ảnh đại diện tính sẵn (denormalized) chưa chắc cần.** Subquery `LIMIT 1` đã dùng index `(transaction_id, position)`. Chỉ làm nếu EXPLAIN QUERY PLAN và số đo cho thấy là điểm nóng; nếu không, ghi kết luận "không cần" trong báo cáo.
6. **EXPLAIN QUERY PLAN chưa có minh chứng.** Kết luận chỉ nằm trong comment `TransactionPageQuery.kt`. Cần test ghi output EQP trước/sau.
7. **Chỉ số "số lần Flow phát lại" chưa có.** Cần bộ đếm cho kịch bản S7.
8. **Không có máy thật trong môi trường hiện tại.** Mọi số đo trong đợt này chạy trên emulator `Pixel_8_Pro`. Báo cáo phải ghi rõ; nhóm đo lại Bảng A/B trên máy thật theo `HUONG-DAN-DO.md`.
9. **Không có tag `perf-baseline`.** Gắn tag cục bộ `perf-baseline` tại `92c56d9` (trước O1) để tái lập baseline.

## 4. Kỹ thuật mới/điều chỉnh so với kế hoạch gốc (phải ghi vào báo cáo)

| # | Thay đổi | Lý do | Nguồn phát hiện |
| --- | --- | --- | --- |
| N1 | FTS4 kèm chuẩn hóa bỏ dấu tiếng Việt trong `SearchText` (thay cho đề xuất `unicode61` của kế hoạch) | Tokenizer `simple` không xử lý chữ có dấu; tự chuẩn hóa không phụ thuộc phiên bản SQLite | Commit `bad9de1` |
| N2 | `PagingSource` keyset tự viết thay vì PagingSource mặc định của Room | Tránh OFFSET | Rà soát mục 3.2 |
| N3 | Khởi tạo trì hoãn `AndroidPortableBackup` (Hilt `dagger.Lazy` / chạy nền) | Điểm nghẽn khởi động thật, thay cho ML Kit/Maps | Rà soát mục 3.4 |
| N4 | Ổn định Compose (`@Immutable`, compiler reports, đếm recomposition) | Tương đương React.memo trong báo cáo Nhóm 2; thuộc nhóm 3 "giảm tính toán lại" | Khảo sát báo cáo Nhóm 2 |
| N5 | Bổ sung `dumpsys meminfo` / `gfxinfo` làm số liệu phụ | Chi phí thấp, khớp cách đo của Nhóm 2 | Khảo sát báo cáo Nhóm 2 |
| N6 | `PerfFlags` bật/tắt từng kỹ thuật trong cùng bản build | Tách đóng góp từng kỹ thuật (điểm yếu của Nhóm 2) | Có sẵn trong code |
| N7 | Bảng ảnh đại diện tính sẵn chuyển thành **thí nghiệm đánh giá** | Xem mục 3.5 | Rà soát |

## 5. Ngoài phạm vi đợt này

- Tách lại commit `4a56658`: nhánh `ttpm` đã push, viết lại lịch sử ảnh hưởng người khác. Báo cáo chỉ ghi chú.
- Nâng Compose BOM `2023.08.00`: làm lẫn kết quả đo; đưa vào Hướng phát triển.
- Overdraw, image pipeline: không thuộc đề tài; các phần đã tốt sẵn (resize ảnh, debounce 250 ms) ghi ở Chương 1 như hiện trạng.
