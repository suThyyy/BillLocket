# Xuất báo cáo Word

Chuyển `docs/report/BAO-CAO.md` thành `docs/report/BAO-CAO.docx` (và bản PDF xem trước) theo bố cục báo cáo Nhóm 2: khổ Letter, lề 2,54 cm, Times New Roman 13, tiêu đề chương in hoa đậm 18 căn giữa, mục lục và danh mục hình/bảng/đoạn mã tự động có số trang, số trang góc phải dưới.

Yêu cầu: Node.js, Python có Pillow, Microsoft Word (để cập nhật mục lục và xuất PDF).

```powershell
cd tools\report-docx
npm install
python arch.py arch.png
node build.js ..\..\docs\report\BAO-CAO.md raw.docx arch.png
.\finalize.ps1 -In "$PWD\raw.docx" -OutDocx "$PWD\..\..\docs\report\BAO-CAO.docx" -OutPdf "$PWD\..\..\docs\report\BAO-CAO.pdf"
```

Sửa nội dung trong `BAO-CAO.md` rồi chạy lại các lệnh trên; không sửa tay file `.docx` nếu còn định xuất lại. Trang bìa (tên trường, khoa, logo, thành viên) nằm trong hàm `cover()` của `build.js`. Các ô `[cần đo]`, `[Cần bổ sung]` được tô vàng để dễ tìm.
