# Xuất báo cáo Word

Chuyển `docs/01-bao-cao/BAO-CAO.md` thành `docs/01-bao-cao/BAO-CAO.docx` (và bản PDF xem trước) theo bố cục báo cáo Nhóm 2: khổ Letter, lề 2,54 cm, Times New Roman 13, tiêu đề chương in hoa đậm 18 căn giữa, mục lục và danh mục hình/bảng/đoạn mã tự động có số trang, số trang góc phải dưới.

Yêu cầu: Node.js, Python có Pillow và matplotlib (`pip install pillow matplotlib`), Microsoft Word (để cập nhật mục lục và xuất PDF).

```powershell
cd tools\report-docx
npm install
python arch.py arch.png
python overview.py ..\..\docs\01-bao-cao\hinh\buc-tranh-tong-the.png
python charts.py ..\..
node build.js ..\..\docs\01-bao-cao\BAO-CAO.md raw.docx arch.png logo.png
.\finalize.ps1 -In "$PWD\raw.docx" -OutDocx "$PWD\..\..\docs\01-bao-cao\BAO-CAO.docx" -OutPdf "$PWD\..\..\docs\01-bao-cao\BAO-CAO.pdf"
```

Bản viết lại `BAO-CAO-V2.md` (bố cục theo các báo cáo mẫu: bìa, trang nhận xét, bảng ký hiệu, lời cảm ơn, kết luận chương):

```powershell
python overview.py ..\..\docs\01-bao-cao\hinh\buc-tranh-tong-the.png
python arch.py ..\..\docs\01-bao-cao\hinh\kien-truc.png
python charts.py ..\..
node build.js ..\..\docs\01-bao-cao\BAO-CAO-V2.md raw-v2.docx x logo-khien.png --khung
.\finalize.ps1 -In "$PWD\raw-v2.docx" -OutDocx "$PWD\..\..\docs\01-bao-cao\BAO-CAO-V2.docx" -OutPdf "$PWD\..\..\docs\01-bao-cao\BAO-CAO-V2.pdf"
```

Bản `BAO-CAO-V3.md` (thêm phần kết nối và AI, mục lục 2 cấp):

```powershell
python overview.py ..\..\docs-bao-cao\hinhuc-tranh-tong-the-v3.png --v3
python arch_v3.py ..\..\docs-bao-cao\hinh\kien-truc-mo-rong.png
node build.js ..\..\docs-bao-cao\BAO-CAO-V3.md raw-v3.docx x logo-khien.png --khung --muc-luc-2
.inalize.ps1 -In "$PWDaw-v3.docx" -OutDocx "$PWD\..\..\docs-bao-cao\BAO-CAO-V3.docx" -OutPdf "$PWD\..\..\docs-bao-cao\BAO-CAO-V3.pdf"
```

| Tệp | Vai trò |
| --- | --- |
| `build.js` | Chuyển Markdown sang `.docx` (bìa, mục lục, bảng, đoạn mã, công thức, hình) |
| `finalize.ps1` | Mở bằng Word, cập nhật mục lục/danh mục và số trang, lưu `.docx` và xuất PDF |
| `charts.py` | Vẽ đồ thị Chương 4 từ số liệu trong `docs/assets/perf` |
| `overview.py`, `arch.py` | Vẽ sơ đồ bức tranh tổng thể (Hình 1.1) và kiến trúc phân lớp |
| `logo.png` | Logo Học viện Kỹ thuật Mật mã cho trang bìa (lấy từ báo cáo mẫu) |
| `logo-khien.png` | Logo hình khiên cho bìa bản V2, lấy từ đề cương ĐATN; cờ `--khung` thêm khung viền đôi ở trang bìa |

Sửa nội dung trong `BAO-CAO.md` rồi chạy lại các lệnh trên; không sửa tay file `.docx` nếu còn định xuất lại. Thông tin trang bìa (giảng viên, nhóm, thành viên) nằm trong hàm `cover()` của `build.js`. Các ô `[cần đo]`, `[Cần bổ sung]` được tô vàng để dễ tìm.
