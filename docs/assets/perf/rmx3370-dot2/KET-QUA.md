# Kết quả đo đợt 2 trên máy thật

- Máy: Realme RMX3370, Android 13.
- APK: benchmark, build từ commit c0b4244, cùng một APK cho cả hai chế độ.
- Ngày đo: 01/12/2026, từ 13:46 đến 14:20.
- Bật/tắt chế độ CŨ và MỚI bằng PerfFlags. Khi đo case chụp ảnh thì cờ vị trí để ở MỚI, khi đo case vị trí thì cờ chụp ảnh để ở MỚI.
- Dữ liệu thô nằm ngay trong thư mục này (file CSV và log).

| Case | Chỉ số | CŨ | MỚI | Thay đổi |
|---|---|---|---|---|
| 1. Chụp liền 10 hóa đơn (3 lượt) | Bấm xong 10 ảnh | 15.572 ms (15.487–15.765) | 6.094 ms (6.082–6.125) | −61% |
| | 10 ảnh xử lý xong | 15.572 ms | 6.692 ms (6.683–6.741) | −57% |
| | Lần bấm bị bỏ qua (trung vị) | 40 | 10 | −75% |
| | Chụp → sẵn sàng tấm tiếp | 1.431 ms | 477 ms | −67% |
| | Xử lý 1 ảnh | 455 ms, +96 MB | 248 ms, +56 MB | −45% thời gian, −42% RAM |
| | File chụp tạm / kích thước ảnh lưu | 2.345 KB (3456²) / 2560² | 1.316 KB (2592²) / 2560² | ảnh lưu giữ nguyên 2560² |
| 2. Chụp trong nhà, GPS im lặng, mạng ±150 m (CŨ: lượt 2–3; MỚI: 3 lượt) | Lấy được fix | 12.015 ms (12.009–12.022) | 2.125 ms (1.527–2.133) | −82% |
| | Chụp → ảnh có vị trí | 11.546 ms (9.033–11.582) | 650 ms (594–697) | −94% |
| 3. Đổi chỗ A → B cách 7,9 km (2 lượt) | Ảnh 2 gắn đúng B | 0/2 (lệch 7.909 m) | 2/2 (lệch 0 m) | |
| | Thời gian tự sửa | — | 670–692 ms | |
| 4. Chỉ cấp quyền vị trí gần đúng (3 ảnh) | Số ảnh có vị trí | 0/3 (mỗi lần chờ ~12 s rồi bỏ) | 3/3, nhãn "Vị trí ước tính (±2 km)" | |
| | Chụp → ảnh có vị trí | — | 634–674 ms | |
| 5. Tắt định vị, chụp 2 ảnh, bật lại sau 8 s | Số ảnh có vị trí | 0/2 | 2/2 | |
| | Thời gian gắn bù | — | 9,6–11,7 s sau khi chụp (~1,9 s sau khi bật lại) | đợt 1 cần 25,7–27,8 s |
| 6. Mở màn chụp (10 lượt) | Mở màn → hiện khung ngắm | 695 ms (678–756) | 668 ms (646–700) | −4% |
| | Số lần bind camera | 2 | 1 | |
| Bấm Lưu, 2 widget trên màn chính (7 lượt) | Bấm Lưu → màn chi tiết | 265 ms (227–312) | 32 ms (24–46) | −88% |
| | Làm mới widget | 123 ms, nằm trong đường Lưu | 48 ms, chạy nền sau khi chuyển màn | |
| Khởi động lạnh (10 lượt, lấy lượt 2–10) | TTID | 206 ms | 205 ms | ≈ |
| | TTFD | 363 ms | 342 ms | −6% |
| | db.onOpen | 24 ms, 60 lệnh SQL | 1 ms, 0 lệnh SQL | −96% |
| | Lên lịch WorkManager | 3 ms, trên luồng chính | 9 ms, chạy nền sau khung hình đầu | không còn trên luồng chính |

## Ghi chú trung thực

- **Case 2:** mạng được đặt sai số 150 m. Lý do: fix có sai số ≤ 100 m và tuổi dưới 10 phút sẽ được dùng ngay từ bộ nhớ đệm, khi đó cả hai chế độ đều lấy được fix trong khoảng 3 ms.
  - Lượt 1 của CŨ đã dính đúng trường hợp đó vì máy còn một fix thật từ trước, nên bị loại.
  - Nghĩa là case này chỉ xảy ra khi máy không có fix đủ tốt trong 10 phút gần nhất, ví dụ vừa vào nhà hoặc vừa bật định vị.
  - MỚI mất khoảng 2,1 s, gồm 0,5 s chờ script đẩy fix mạng, khoảng 1 s khởi động tiến trình đẩy fix, và 1,5 s chờ thêm một fix tốt hơn vì fix đầu tiên kém hơn 50 m.
- **Case 3 và 4:** vị trí giả lập bằng `cmd location providers` (test provider). Case 4 thu hồi quyền FINE bằng `pm revoke`.
- **Case 1:** máy đặt cố định, nút chụp được bấm bằng `adb input tap` cách nhau 300 ms.
  - Kích thước file tạm phụ thuộc cảnh chụp. Lần đo này ảnh sáng hơn đợt 1, nên CŨ chậm hơn số đợt 1 (1.300 → 1.431 ms).
  - Hai chế độ được đo liên tiếp trong cùng điều kiện.
- **Bấm Lưu:** chỉ có 2 widget, gồm "Giao dịch mới nhất" và "Tuần này". Đặt thêm widget thì CŨ còn chậm hơn.
  - Có 3 giao dịch 50.000 ₫ sót lại từ lần thử script, có mặt trong cả hai chế độ.
- **Khởi động lạnh:** TTID không đổi vì phần bỏ đi chạy sau khung hình đầu hoặc chạy khi mở DB lúc Home truy vấn. Phần cải thiện thấy ở TTFD và ở db.onOpen.
  - Ở MỚI, lượt 1 vẫn chạy 60 lệnh để đóng dấu DB, nên bị loại.
- **Mở camera:** thời gian chỉ giảm 4%. Lợi ích chính là bỏ một lần bind thừa, tức là bỏ một lần khởi tạo phiên Camera2 rồi hủy.
- **Quy mô dữ liệu:** máy đang có bộ dữ liệu đo cỡ 50k giao dịch (page() kiểu CŨ mất ~7,2 s, đợt 1 ở 50k là 5,0 s), không phải DB trống. Sáu case chụp không truy vấn bảng giao dịch nên không phụ thuộc quy mô; bấm Lưu và TTFD có phụ thuộc, mới đo ở một mức này. Khi đo case vị trí, công tắc page() đang ở CŨ (Home chạy truy vấn nền ~7,2 s) ở cả hai chế độ.
- **Hạn chế chung:** chỉ đo trên 1 máy, số lượt ít, thao tác bấm do adb thực hiện thay người.
