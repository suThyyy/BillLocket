# Thư mục báo cáo hiệu năng BillLocket (`docs/report/`)

Thư mục này chứa toàn bộ tài liệu phục vụ báo cáo môn **Tối ưu phần mềm ứng dụng di động** cho đề tài khảo sát và tối ưu ứng dụng quản lý chi tiêu *offline-first* **BillLocket** ở quy mô 10.000–50.000 giao dịch có kèm ảnh.

> **Thành viên mới / AI agent: đọc [BAN-GIAO.md](BAN-GIAO.md) trước tiên.**

## Mục lục tài liệu

| Tệp / Thư mục | Vai trò | Đối tượng sử dụng |
| --- | --- | --- |
| [BAO-CAO.md](BAO-CAO.md) | Bản nháp báo cáo học thuật đầy đủ 5 chương (theo bố cục chuẩn: Lời mở đầu, Tổng quan, Cơ sở lý thuyết, Thiết kế & Triển khai, Thực nghiệm, Kết luận, Tài liệu tham khảo) | Cả nhóm đọc rà soát, điền số liệu máy thật và xuất bản nộp |
| [HUONG-DAN-DO.md](HUONG-DAN-DO.md) | Hướng dẫn tái lập toàn bộ phép đo `S1`–`S9` trên thiết bị Android thật (chuẩn bị máy, build `benchmark`, seed D1–D3, bật/tắt `PerfFlags`, chạy Macrobenchmark/S8/`dumpsys`, trích xuất JSON và điền Bảng A/B) | Thành viên chạy đo trên máy thật |
| [KE-HOACH-HOAN-THIEN.md](KE-HOACH-HOAN-THIEN.md) | **Kế hoạch hoàn thiện lập lại 29/11** theo góp ý của giảng viên (khảo sát lại buổi 20/11 và báo cáo Nhóm 2): ưu tiên P1–P4, cấu trúc slide, kịch bản demo, điều kiện hoàn thành | Cả nhóm, đọc trước tiên |
| [KHAO-SAT-TONG-THE.md](KHAO-SAT-TONG-THE.md) | **Khảo sát tổng thể 29/11**: app cùng loại trên thị trường (Cashew, Simplifi, GnuCash...), ngưỡng Android vitals, rà 12 hành trình người dùng (hiệu năng + UX), đề xuất phạm vi 3 trụ A/B/C, câu hỏi để nhóm bàn | Cả nhóm, đọc trước khi họp |
| [KHAO-SAT-KICH-BAN-DU-LIEU.md](KHAO-SAT-KICH-BAN-DU-LIEU.md) | Khảo sát lại bộ dữ liệu theo mô hình người dùng lâu năm (mật độ cố định, tăng số năm), chi phí đặc thù của app offline (dung lượng ảnh), thiết kế demo hai app Trước/Sau cài song song | Cả nhóm |
| [GOP-Y-GIANG-VIEN.md](GOP-Y-GIANG-VIEN.md) | Góp ý của giảng viên cho Nhóm 2/8/3 và đối chiếu với BillLocket | Cả nhóm |
| [HOI-DAP-VAN-DAP.md](HOI-DAP-VAN-DAP.md) | Câu hỏi vấn đáp dự kiến và đáp án ngắn | Mọi thành viên |
| [00-PLAN-REVIEW.md](00-PLAN-REVIEW.md) | Rà soát đối chiếu kế hoạch gốc (`docs/21-PERFORMANCE-MEASUREMENT-PLAN.md`) với mã nguồn thực tế, liệt kê 9 điểm cần sửa và 7 điều chỉnh `N1`–`N7` | Lead và nhóm kiểm tra phạm vi |
| [LOG.md](LOG.md) | Nhật ký điều phối tổng hợp của lead (phân công W1–W4, quyết định kỹ thuật, tích hợp và kết quả đo) | Theo dõi tiến độ chung |
| `logs/` | Nhật ký chi tiết của từng worker (`startup.md`, `paging.md`, `flow-sql.md`, `report.md`): bước thực hiện, lệnh kiểm tra, nguồn số liệu và việc còn lại | Đối chiếu khi hợp nhất và viết báo cáo cuối |

## Phân công tổng quan

| Vai trò | Phạm vi chính |
| --- | --- |
| Lead | Rà soát kế hoạch, hợp nhất các nhánh, chạy đo trên emulator/thiết bị và hoàn thiện số liệu cuối |
| W1 `startup` | Nhóm 4: R8, Baseline Profile, khởi tạo trì hoãn `AndroidPortableBackup` |
| W2 `paging` | Nhóm 1b & 3c: Paging 3 Keyset cho màn Tìm kiếm; tối ưu tính ổn định Compose (`@Immutable`, compiler reports) |
| W3 `flow-sql` | Nhóm 2b/2c & 3b: H4/H5 Widget, H7 Map, bộ đếm phát lại Flow, kiểm thử `EXPLAIN QUERY PLAN` và đánh giá bảng ảnh đại diện tính sẵn |
| W4 `report` | Bản nháp [BAO-CAO.md](BAO-CAO.md), [HUONG-DAN-DO.md](HUONG-DAN-DO.md), mục lục `README.md` và log [logs/report.md](logs/report.md) |

## Quy trình nhóm rà soát và hoàn thiện báo cáo

1. **Cập nhật các đoạn đánh dấu `TODO` sau khi hợp nhất W1–W3:** Tìm toàn bộ thẻ `<!-- TODO lead:` trong [BAO-CAO.md](BAO-CAO.md) và [HUONG-DAN-DO.md](HUONG-DAN-DO.md), bổ sung đoạn mã thực tế từ nhánh đã hợp nhất cùng lệnh chạy kiểm thử mới.
2. **Chạy đo trên thiết bị thật và điền ô `[cần đo]`:** Làm theo từng mục trong [HUONG-DAN-DO.md](HUONG-DAN-DO.md), lưu JSON/trace/log vào `docs/assets/perf/<ten-moc>/`, sau đó điền thông số máy thật (Bảng 4.1), Bảng A (Bảng 4.7) và Bảng B (Bảng 4.8).
3. **Kiểm tra chéo trước khi xuất bản PDF/Word:**
   - Mọi thẻ `<!-- TODO lead: ... -->`, `[cần đo]` và thông tin trang bìa (`[Họ tên ...]`) đều đã được thay bằng dữ liệu thật.
   - Không còn hình ảnh hay bảng biểu nào xuất hiện trong Danh mục nhưng thiếu trong nội dung (và ngược lại).
   - Mọi số liệu đều khớp chính xác với file minh chứng trong `docs/assets/perf/` và nêu rõ đơn vị, trung vị/P90, thiết bị đo.
   - Đọc soát thuật ngữ, đánh số công thức `(2.1)`–`(2.12)`, đánh số Đoạn mã `3.x` và danh sách tài liệu tham khảo `[1]`–`[15]`.
