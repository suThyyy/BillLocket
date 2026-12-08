# Tài liệu dự án BillLocket

Bộ tài liệu phục vụ môn **Tối ưu phần mềm ứng dụng di động** (thuyết trình **04/12/2026**, lớp L03 — GV **ThS. Lê Bá Cường**) và tài liệu kỹ thuật gốc của ứng dụng **BillLocket**.

## Đọc gì trước?

1. **Bàn giao nhanh (5 phút):** [05-ban-giao/BAN-GIAO.md](05-ban-giao/BAN-GIAO.md) — tóm tắt đề tài, số liệu chính trên máy thật, bảng công tắc đợt 2, việc còn lại và hướng dẫn sinh báo cáo/slide/demo. Chỉ phần mới của đợt 2 (để review): [05-ban-giao/BAN-GIAO-DOT-2.md](05-ban-giao/BAN-GIAO-DOT-2.md). Đợt 3 (bạn bè, chia hóa đơn, thông báo, AI): [05-ban-giao/BAN-GIAO-DOT-3.md](05-ban-giao/BAN-GIAO-DOT-3.md).
2. **Góp ý giảng viên:** [03-khao-sat/GOP-Y-GIANG-VIEN.md](03-khao-sat/GOP-Y-GIANG-VIEN.md) — tiêu chí chấm của thầy Lê Bá Cường.
3. **Báo cáo nộp:** [01-bao-cao/BAO-CAO.pdf](01-bao-cao/BAO-CAO.pdf) (nguồn tại [01-bao-cao/BAO-CAO.md](01-bao-cao/BAO-CAO.md)).
4. **Học để hiểu môn và từng tối ưu (trước/sau, vì sao):** [02-thuyet-trinh/HOC-TOI-UU-QUA-BILLLOCKET.md](02-thuyet-trinh/HOC-TOI-UU-QUA-BILLLOCKET.md).
5. **Chuẩn bị thuyết trình & vấn đáp:** [02-thuyet-trinh/BillLocket-TUPMDD.pptx](02-thuyet-trinh/BillLocket-TUPMDD.pptx), [02-thuyet-trinh/KICH-BAN-DEMO.md](02-thuyet-trinh/KICH-BAN-DEMO.md), [02-thuyet-trinh/SCRIPT-THUYET-TRINH-DEMO.md](02-thuyet-trinh/SCRIPT-THUYET-TRINH-DEMO.md) (lời nói demo ở 50k), [02-thuyet-trinh/HOI-DAP-VAN-DAP.md](02-thuyet-trinh/HOI-DAP-VAN-DAP.md).

> **Đợt tối ưu 2:** số đo máy thật ở [assets/perf/rmx3370-dot2/KET-QUA.md](assets/perf/rmx3370-dot2/KET-QUA.md), đã đưa vào báo cáo, slide và kịch bản demo.

## Cấu trúc thư mục

| Thư mục | Mục đích | Tài liệu chính |
| --- | --- | --- |
| [01-bao-cao/](01-bao-cao/BAO-CAO.md) | Báo cáo môn học (Markdown nguồn, Word, PDF) và hình/đồ thị dùng trong báo cáo | `BAO-CAO.md`, `BAO-CAO.docx`, `BAO-CAO.pdf`, `hinh/*.png` |
| [02-thuyet-trinh/](02-thuyet-trinh/KICH-BAN-DEMO.md) | Tài liệu trình bày trước lớp và vấn đáp | `BillLocket-TUPMDD.pptx`, `KICH-BAN-DEMO.md`, `HOI-DAP-VAN-DAP.md` |
| [03-khao-sat/](03-khao-sat/KHAO-SAT-TONG-THE.md) | Góp ý giảng viên, khảo sát thị trường, UX chụp ảnh, bộ dữ liệu và cơ hội tối ưu | `GOP-Y-GIANG-VIEN.md`, `KHAO-SAT-*.md`, `APP-OPPORTUNITIES.md`, `CAPTURE-EDGE-CASES.md`, `REVIEW-toi-uu-dot-2.md`, `KHAO-SAT-TOI-UU-AI.md` |
| [04-do-luong/](04-do-luong/README.md) | Hướng dẫn tái lập phép đo, kế hoạch đo gốc và mục lục dữ liệu đo | `README.md`, `HUONG-DAN-DO.md`, `21-PERFORMANCE-MEASUREMENT-PLAN.md` |
| [05-ban-giao/](05-ban-giao/BAN-GIAO.md) | Điều phối nhóm, quy trình build/demo và danh sách việc còn lại | `BAN-GIAO.md`, `BAN-GIAO-DOT-2.md`, `BAN-GIAO-DOT-3.md` |
| [06-ky-thuat/](06-ky-thuat/03-ARCHITECTURE.md) | Đặc tả sản phẩm, kiến trúc, CSDL, ADR và thiết kế tính năng gốc của BillLocket | `00-VISION.md` … `20-AI-ASSIST-FEATURES.md`, `DECISIONS.md`, `FUTURE_FEATURES.md` |
| `assets/perf/` | Số liệu đo hiệu năng thô (CSV, JSON, log, ảnh minh chứng) — **giữ nguyên đường dẫn** vì script đo ghi trực tiếp vào đây | `real-rmx3370/`, `rmx3370-dot2/`, `final-emulator-api34/`, `baseline-emulator-api37/`, `o1/o3/o4-emulator-api37/` |
| `assets/readme/` | Ảnh minh họa cho [README.md](../README.md) ở gốc repo | `home-september.png`, `statistics-september.png`, … |
