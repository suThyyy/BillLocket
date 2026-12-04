# BILLLOCKET — SCRIPT DEMO BẢO VỆ ĐỒ ÁN

> **Mục đích:** Script này dùng để mở trên laptop và đọc trong khi thao tác BillLocket trên điện thoại thật. Nội dung được đối chiếu với source hiện tại. Các nút có thể thay đổi theo ngôn ngữ hệ thống; script dùng đúng nhãn tiếng Việt đang có trong `values/strings.xml`.
>
> **Lưu ý quan trọng:** Source xác minh camera, Photo Picker, transaction, Room, location, map, statistics, budget notification, widget và backup. Source **chưa có Smart Habit Reminder**, vì vậy chức năng này không được đưa vào demo như một tính năng đã hoàn thiện.

---

## PHẦN A — CHECKLIST TRƯỚC DEMO

### A1. Thiết bị và môi trường

- [ ] Điện thoại thật đã bật Developer options và USB debugging.
- [ ] Android Studio nhìn thấy thiết bị trong danh sách chạy app.
- [ ] Chạy đúng build của BillLocket; mở được `MainActivity`.
- [ ] Nếu dùng mirror: kiểm tra hình điện thoại hiển thị rõ trên laptop.
- [ ] Tắt thông báo không liên quan và đặt âm lượng vừa đủ.
- [ ] Để ngày/giờ điện thoại đúng vì giao dịch tương lai bị từ chối.

### A2. Quyền cần chuẩn bị

- [ ] **Camera:** cần nếu demo `Chụp ảnh`. Quyền này được hỏi khi dùng chức năng, không nhất thiết hỏi ở lần mở app.
- [ ] **Location:** cần nếu muốn ảnh có tọa độ tự động hoặc demo nút `Hiện tại` trong `Vị trí ảnh`. Không cấp quyền thì ảnh vẫn có thể lưu.
- [ ] **Notification:** chỉ cần nếu muốn demo budget threshold notification. Đây không phải Smart Habit.
- [ ] **Internet:** nên có khi demo Google Maps; source có `INTERNET` và Maps API key, nhưng tài chính chính vẫn lưu local.

### A3. Dữ liệu demo

- [ ] Có ít nhất một account đang hiển thị trong màn hình chọn `Tài khoản`.
- [ ] Có ít nhất một category phù hợp với loại `Chi tiêu`, ví dụ `Ăn uống`; tên thực tế phụ thuộc dữ liệu trên máy.
- [ ] Chuẩn bị một ảnh hóa đơn trong thư viện. Nên có thêm phương án chụp camera.
- [ ] Có ít nhất một giao dịch cũ nếu muốn biểu đồ, map hoặc recap có dữ liệu.
- [ ] Nếu thiết bị sạch, tạo một giao dịch trước giờ demo hoặc chuẩn bị nói rõ màn hình rỗng.
- [ ] Không tự sửa database, không seed dữ liệu ngoài luồng demo.

### A4. Kiểm tra nhanh trước khi bắt đầu

1. Mở app và xác nhận màn hình đầu là `Trang chủ`.
2. Chạm `Ghi lại`, kiểm tra capture mở được.
3. Kiểm tra `Chọn ảnh` hoặc `Chụp ảnh`; nếu hỏi quyền thì cấp quyền trước khi bắt đầu.
4. Quay lại `Trang chủ`, chạm `Thống kê` và `Bản đồ`.
5. Nếu Map không có dữ liệu có tọa độ, vẫn kiểm tra được màn hình và bộ lọc; không nói rằng marker đã được tạo nếu chưa thấy marker.

### A5. Những thứ **không cần** chuẩn bị

- Không cần backend server cho luồng transaction chính.
- Không cần chờ Smart Habit hoặc lập lịch notification habit vì source chưa triển khai.
- Không cần chạy WorkManager thủ công trong demo. Worker hiện tại là `MediaReconciliationWorker` để reconcile media định kỳ, không phải chức năng trình diễn chính.

---

## PHẦN B — KỊCH BẢN DEMO CHÍNH 5–7 PHÚT

### Hành trình đề xuất

`Trang chủ` → `Ghi lại giao dịch` → chọn/chụp ảnh → `Nhập giao dịch` → `Lưu giao dịch` → `Chi tiết giao dịch` → `Vị trí ảnh` nếu cần → `Bản đồ` → `Thống kê` → kết luận.

**Tổng thời lượng dự kiến:** khoảng 6 phút, không tính thời gian cấp quyền hoặc chờ camera/Maps.

---

## BƯỚC 1 — MỞ ỨNG DỤNG VÀ GIỚI THIỆU

**Thời lượng dự kiến:** 25 giây

**Màn hình hiện tại:** `Trang chủ`

**THAO TÁC TRÊN ĐIỆN THOẠI:**

1. Mở BillLocket từ launcher.
2. Chờ splash kết thúc.
3. Chỉ vào khu vực tổng chi, các giao dịch gần đây hoặc lịch trên `Trang chủ`.
4. Chỉ vào thanh điều hướng dưới cùng, nơi có `Trang chủ`, `Thống kê`, `Bản đồ`, `Thêm` và nút `Ghi lại`.

**LỜI THOẠI — ĐỌC NGUYÊN VĂN:**

“Em xin bắt đầu phần demo BillLocket. Đây là ứng dụng ghi chép thu chi bằng giao dịch và hình ảnh hóa đơn. Ở màn hình `Trang chủ`, người dùng có thể xem nhanh tổng chi trong tháng, các giao dịch đã ghi và đi tới các chức năng chính. Em sẽ đi theo một luồng hoàn chỉnh: tạo một giao dịch có ảnh, lưu lại, xem chi tiết, xem vị trí nếu có và kiểm tra số liệu trên thống kê.”

**GIẢI THÍCH KỸ THUẬT NGẮN:**

`MainActivity` dựng Compose và `Navigation` đặt `RoutePattern.HOME` làm màn hình mặc định. Home đọc dữ liệu local qua ViewModel/repository và cập nhật lại khi Room phát dữ liệu mới.

**FILE SOURCE LIÊN QUAN:**

- [MainActivity.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/MainActivity.kt): `MainActivity.onCreate`, `BillLocketApp`.
- [Navigation.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/Navigation.kt): `Navigation`, `NavHost`, `RoutePattern.HOME`.
- [HomeScreen.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/home/HomeScreen.kt): `HomeScreen`.
- [HomeViewModel.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/home/HomeViewModel.kt): state Home.

**CÂU CHUYỂN TIẾP:**

“Sau khi xem tổng quan, em xin tạo một giao dịch mới để minh họa luồng nhập liệu và lưu trữ.”

**NẾU DEMO BỊ LỖI:**

- Nếu app chưa mở: nói rõ đây là lỗi môi trường/build, không kết luận về nghiệp vụ; kiểm tra thiết bị và log Android Studio.
- Nếu Home rỗng: nói “Thiết bị demo chưa có dữ liệu, em vẫn tiếp tục tạo giao dịch mới để minh họa luồng chính.”
- Nếu app mở ở route khác do widget: nhấn `Trang chủ` ở thanh điều hướng hoặc dùng `Quay lại`.

---

## BƯỚC 2 — MỞ `GHI LẠI GIAO DỊCH`

**Thời lượng dự kiến:** 25 giây

**Màn hình hiện tại:** `Trang chủ` → `Ghi lại giao dịch`

**THAO TÁC TRÊN ĐIỆN THOẠI:**

1. Nhấn nút camera/nút `Ghi lại` ở thanh dưới hoặc nút tạo giao dịch trên Home.
2. Xác nhận tiêu đề màn hình là `Ghi lại giao dịch`.
3. Nếu hiện `Cấp quyền camera`, nhấn và chọn cho phép khi đang dùng ứng dụng.
4. Nếu chưa muốn chụp ngay, giữ nguyên màn hình để chọn `Chọn ảnh`.

**LỜI THOẠI — ĐỌC NGUYÊN VĂN:**

“Em đang ở màn hình `Ghi lại giao dịch`. Màn hình này cho phép người dùng chụp hóa đơn bằng camera hoặc chọn ảnh có sẵn từ thư viện. Việc tách bước ghi ảnh và bước nhập thông tin giúp người dùng có thể xem lại, xóa hoặc sắp xếp ảnh trước khi lưu giao dịch.”

**GIẢI THÍCH KỸ THUẬT NGẮN:**

`Navigation` tạo `DraftId` mới và mở `CaptureScreen`. `CaptureViewModel` giữ ảnh trong `TransactionDraftStore`; ảnh lúc này là bản nháp/staged, chưa phải một giao dịch Room hoàn chỉnh.

**FILE SOURCE LIÊN QUAN:**

- [Navigation.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/Navigation.kt): route `RoutePattern.CAPTURE`.
- [CaptureScreen.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/capture/CaptureScreen.kt): các nút `Chọn ảnh`, `Chụp ảnh`, `Tiếp tục`.
- [CaptureViewModel.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/capture/CaptureViewModel.kt): `CaptureAction`, `onAction`.

**CÂU CHUYỂN TIẾP:**

“Em sẽ chọn một ảnh hóa đơn có sẵn để phần demo ổn định hơn; nếu cần, cùng luồng này có thể thay bằng chụp camera.”

**NẾU DEMO BỊ LỖI:**

- Nếu camera không được cấp quyền, nhấn `Chọn ảnh` để tiếp tục; đây là fallback đã có trong UI.
- Nếu bị từ chối vĩnh viễn, nút sẽ là `Mở cài đặt`; chỉ mở cài đặt khi cần, không mất thời gian trong bản chính.

---

## BƯỚC 3 — CHỌN ẢNH HÓA ĐƠN HOẶC CHỤP ẢNH

**Thời lượng dự kiến:** 40 giây

**Màn hình hiện tại:** `Ghi lại giao dịch`

**THAO TÁC TRÊN ĐIỆN THOẠI:**

### Phương án ưu tiên: chọn ảnh

1. Nhấn `Chọn ảnh`.
2. Trong Photo Picker của Android, chọn một ảnh hóa đơn.
3. Nhấn nút xác nhận của Photo Picker.
4. Chờ ảnh xuất hiện trong dải ảnh của màn hình `Ghi lại giao dịch`.
5. Nếu có nhiều ảnh, chỉ giữ một ảnh cho demo; không cần thêm ảnh thứ hai.

### Phương án thay thế: camera

1. Nhấn biểu tượng camera hoặc nút có content description `Chụp ảnh`.
2. Đưa hóa đơn vào khung.
3. Nhấn nút chụp.
4. Chờ ảnh xuất hiện trong dải ảnh.

6. Nếu hiện hỏi `Tự động lưu vị trí ảnh?`, chọn `Bật vị trí` chỉ khi đã chuẩn bị quyền Location; nếu muốn demo nhanh, chọn `Không, vẫn chụp`.
7. Nhấn `Tiếp tục`.

**LỜI THOẠI — ĐỌC NGUYÊN VĂN:**

“Em đã chọn ảnh hóa đơn. Ứng dụng giới hạn số ảnh theo luồng capture và cho phép xóa hoặc sắp xếp ảnh trước khi tiếp tục. Nếu người dùng đồng ý vị trí, ảnh chụp có thể được gắn tọa độ hiện tại; nếu không cấp quyền, ảnh và giao dịch vẫn có thể được lưu bình thường.”

**GIẢI THÍCH KỸ THUẬT NGẮN:**

Camera dùng CameraX; thư viện dùng Android Photo Picker. `AndroidMediaStore` kiểm tra và chuẩn hóa ảnh, còn `CaptureViewModel` lưu thông tin staged vào draft. Ảnh chỉ được promote vào vùng media sở hữu khi giao dịch được lưu thành công.

**FILE SOURCE LIÊN QUAN:**

- [CaptureExperience.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/capture/CaptureExperience.kt): CameraX, Photo Picker và callback chụp.
- [CapturePlatformPorts.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/capture/CapturePlatformPorts.kt): `AndroidPhotoImportSource`.
- [AndroidMediaStore.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/media/AndroidMediaStore.kt): stage/inspect/normalize.
- [CaptureViewModel.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/capture/CaptureViewModel.kt): `ImagesPicked`, `PhotoCaptured`, `Continue`.

**CÂU CHUYỂN TIẾP:**

“Sau khi ảnh đã nằm trong bản nháp, em nhấn `Tiếp tục` để nhập các thông tin tài chính của giao dịch.”

**NẾU DEMO BỊ LỖI:**

- Photo Picker không trả ảnh: hủy picker, nhấn lại `Chọn ảnh`; không tự tuyên bố ảnh đã được lưu.
- Camera lỗi: nói “CameraX chưa tạo được output trong môi trường này, em chuyển sang Photo Picker để tiếp tục cùng nghiệp vụ ảnh.”
- Location bị từ chối: chọn `Không, vẫn chụp` hoặc tiếp tục; nói rõ ảnh không có tọa độ tự động.

---

## BƯỚC 4 — NHẬP GIAO DỊCH VÀ NHẤN `LƯU GIAO DỊCH`

**Thời lượng dự kiến:** 70 giây

**Màn hình hiện tại:** `Nhập giao dịch`

**THAO TÁC TRÊN ĐIỆN THOẠI:**

1. Xác nhận tiêu đề `Nhập giao dịch`.
2. Chọn chip `Chi tiêu`.
3. Tại trường `Số tiền (VND)`, nhập `35000`.
4. Tại `Danh mục`, chọn category chi phù hợp đang có trên thiết bị, ưu tiên `Ăn uống` nếu hiển thị.
5. Tại `Tài khoản`, chọn account đang có, ví dụ `Tiền mặt` hoặc account đầu tiên.
6. Tại `Ghi chú (tùy chọn)`, nhập `Bữa sáng trước khi đi học`.
7. Giữ ngày/giờ mặc định là hôm nay, không chọn ngày tương lai.
8. Kiểm tra phần `Ảnh (1)`.
9. Nhấn `Lưu giao dịch`.
10. Chờ màn hình `Chi tiết giao dịch` xuất hiện.

**LỜI THOẠI — ĐỌC NGUYÊN VĂN:**

“Ở màn hình `Nhập giao dịch`, em chọn loại `Chi tiêu`, nhập số tiền 35.000 đồng, chọn danh mục và tài khoản đang có trên thiết bị. Em thêm ghi chú để sau này có thể tìm lại giao dịch. Khi nhấn `Lưu giao dịch`, hệ thống kiểm tra số tiền, danh mục, tài khoản và thời gian trước khi ghi dữ liệu.”

**GIẢI THÍCH KỸ THUẬT NGẮN:**

`TransactionEditorViewModel` tạo command và gọi `CreateTransactionWithMedia`. Use case promote ảnh, sau đó `TransactionRepositoryImpl` gọi `TransactionDao.create`, ghi transaction, ảnh và search row trong `@Transaction`; thành công thì refresh widget.

**FILE SOURCE LIÊN QUAN:**

- [TransactionEditorScreen.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/transaction/editor/TransactionEditorScreen.kt): `TransactionEditorScreen`, field và nút `Lưu giao dịch`.
- [TransactionEditorViewModel.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/transaction/editor/TransactionEditorViewModel.kt): `TransactionEditorAction.Save`, `canSave`.
- [FinancialUseCases.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/domain/usecase/FinancialUseCases.kt): `CreateTransactionWithMedia`.
- [TransactionRepositoryImpl.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/data/repository/TransactionRepositoryImpl.kt): `create`.
- [Daos.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/data/local/dao/Daos.kt): `TransactionDao.create`.
- [Validators.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/domain/validation/Validators.kt): `ValidateCreateTransaction`.

**CÂU CHUYỂN TIẾP:**

“Giao dịch đã được lưu. Em đang ở `Chi tiết giao dịch`, nơi người dùng có thể kiểm tra lại nội dung, ảnh, vị trí hoặc chỉnh sửa giao dịch.”

**NẾU DEMO BỊ LỖI:**

- Nút `Lưu giao dịch` bị mờ: kiểm tra đã chọn amount, category và account chưa.
- Hiện `Số tiền phải lớn hơn 0`: nhập lại `35000`, không nhập dấu chấm hoặc chữ.
- Hiện `Ngày giao dịch không thể lớn hơn hôm nay`: chọn ngày hôm nay.
- Hiện lỗi ảnh thiếu: xóa ảnh có nhãn `Ảnh bị thiếu` rồi lưu lại.
- Lưu thất bại: nói rõ “Hệ thống trả lỗi lưu dữ liệu, em không giả lập kết quả; em sẽ kiểm tra lại các trường bắt buộc hoặc dùng bản dự phòng không ảnh.”

---

## BƯỚC 5 — XEM `CHI TIẾT GIAO DỊCH` VÀ CHỈNH SỬA

**Thời lượng dự kiến:** 45 giây

**Màn hình hiện tại:** `Chi tiết giao dịch`

**THAO TÁC TRÊN ĐIỆN THOẠI:**

1. Chỉ vào số tiền, loại giao dịch, `Danh mục`, `Tài khoản`, `Thời gian`, `Ghi chú` và ảnh.
2. Nếu ảnh có tọa độ, chỉ vào phần `Vị trí`.
3. Nhấn biểu tượng hoặc nút `Chỉnh sửa`.
4. Trong `Chỉnh sửa giao dịch`, sửa ghi chú thành `Bữa sáng trước khi đi học - đã kiểm tra`.
5. Nhấn `Cập nhật giao dịch` nếu nhãn này hiển thị.
6. Chờ quay lại `Chi tiết giao dịch` và kiểm tra ghi chú mới.

**LỜI THOẠI — ĐỌC NGUYÊN VĂN:**

“Màn hình `Chi tiết giao dịch` đọc lại dữ liệu đã lưu cùng ảnh liên quan. Em thử chỉnh sửa ghi chú để cho thấy giao dịch không chỉ được tạo một lần mà còn có thể cập nhật. Sau khi cập nhật, hệ thống thay đổi phần transaction và đồng bộ lại danh sách ảnh cũng như dữ liệu tìm kiếm.”

**GIẢI THÍCH KỸ THUẬT NGẮN:**

ViewModel quan sát detail bằng `Flow`. Khi cập nhật, `UpdateTransactionWithMedia` gọi `TransactionDao.replace @Transaction`: update transaction, thay danh sách ảnh và rebuild search row.

**FILE SOURCE LIÊN QUAN:**

- [TransactionDetailScreen.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/transaction/detail/TransactionDetailScreen.kt): `TransactionDetailScreen`, `Chỉnh sửa`.
- [TransactionDetailViewModel.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/transaction/detail/TransactionDetailViewModel.kt): `Edit`.
- [TransactionEditorViewModel.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/transaction/editor/TransactionEditorViewModel.kt): update flow.
- [FinancialUseCases.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/domain/usecase/FinancialUseCases.kt): `UpdateTransactionWithMedia`.
- [Daos.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/data/local/dao/Daos.kt): `TransactionDao.replace`.

**CÂU CHUYỂN TIẾP:**

“Ngoài thông tin tài chính, nếu ảnh có vị trí thì em có thể xem nó trên bản đồ. Em chuyển sang kiểm tra phần location và map.”

**NẾU DEMO BỊ LỖI:**

- Nếu chưa quay lại detail sau save, chờ `Đang lưu…` kết thúc; không nhấn nhiều lần.
- Nếu ảnh không còn khả dụng, nói rõ media file không đọc được và tiếp tục với phần transaction/statistics.

---

## BƯỚC 6 — XEM VỊ TRÍ VÀ `BẢN ĐỒ`

**Thời lượng dự kiến:** 60 giây

**Màn hình hiện tại:** `Chi tiết giao dịch` hoặc `Bản đồ`

**THAO TÁC TRÊN ĐIỆN THOẠI:**

### Nếu ảnh đã có vị trí

1. Trong `Chi tiết giao dịch`, nhấn phần `Vị trí` hoặc hành động mở map.
2. Chờ `Bản đồ` tải.
3. Chỉ vào marker ảnh.
4. Nhấn marker/card nếu muốn mở lại `Chi tiết giao dịch`.

### Nếu ảnh chưa có vị trí nhưng muốn minh họa luồng

1. Từ màn hình chỉnh sửa, nhấn `Gắn vị trí` cạnh ảnh.
2. Trong `Vị trí ảnh`, có thể nhấn `Hiện tại` nếu đã cấp quyền.
3. Hoặc nhập tọa độ hợp lệ vào `Vĩ độ` và `Kinh độ`, thêm `Tên địa điểm (không bắt buộc)`.
4. Nhấn `Xác nhận`, quay lại editor và nhấn `Cập nhật giao dịch`.
5. Mở `Bản đồ` từ thanh điều hướng.
6. Thử bộ lọc `Tất cả`, `Chi`, `Thu`, account hoặc category; chỉ nhấn `Tháng trước`/`Tháng sau` nếu cần.

**LỜI THOẠI — ĐỌC NGUYÊN VĂN:**

“Đây là phần `Bản đồ`. Ứng dụng không tự suy đoán vị trí từ giao dịch; tọa độ phải được gắn và xác nhận cho ảnh. Khi mở map, hệ thống đọc những ảnh có latitude và longitude từ dữ liệu local, tạo marker theo vị trí, sau đó người dùng có thể lọc theo tháng, loại giao dịch, tài khoản hoặc danh mục.”

**GIẢI THÍCH KỸ THUẬT NGẮN:**

`TransactionRepositoryImpl.observeMapPhotos` lấy transaction images có `PhotoLocation` và chuyển thành `MapPhoto`. `MapFeature.kt` dùng Google Maps Compose, `Marker` và clustering theo cell/zoom; dữ liệu tọa độ vẫn nằm trong Room.

**FILE SOURCE LIÊN QUAN:**

- [ImageLocationFeature.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/location/ImageLocationFeature.kt): `ImageLocationScreen`, `UseCurrent`, `Save`.
- [MapFeature.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/map/MapFeature.kt): `MapViewModel`, `observeMapPhotos`, `GoogleMap`, marker và filter.
- [TransactionRepositoryImpl.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/data/repository/TransactionRepositoryImpl.kt): `observeMapPhotos`.
- [Entities.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/data/local/entity/Entities.kt): `TransactionImageEntity` với latitude/longitude.

**CÂU CHUYỂN TIẾP:**

“Sau khi xem một giao dịch trên bản đồ, em chuyển sang `Thống kê` để xem dữ liệu được tổng hợp theo thời gian và danh mục.”

**NẾU DEMO BỊ LỖI:**

- Nếu Map không tải: kiểm tra Internet/API key và nói rõ đây là phụ thuộc Google Maps SDK; không nói marker đã hoạt động nếu màn hình chưa vẽ được.
- Nếu Map tải nhưng không có marker: nói “Dữ liệu hiện tại chưa có ảnh được xác nhận vị trí”; chuyển sang filter/statistics.
- Nếu Location bị từ chối: dùng `Vị trí ảnh` nhập/xác nhận tọa độ chỉ khi có dữ liệu hợp lệ; nếu không, giữ giao dịch không có location.

---

## BƯỚC 7 — XEM `THỐNG KÊ` VÀ TÌM GIAO DỊCH

**Thời lượng dự kiến:** 55 giây

**Màn hình hiện tại:** `Thống kê`

**THAO TÁC TRÊN ĐIỆN THOẠI:**

1. Nhấn `Thống kê` trên thanh điều hướng.
2. Chỉ vào phần tổng thu, tổng chi, biểu đồ theo kỳ và tổng theo category nếu có.
3. Nhấn mũi tên tháng trước/tháng sau hoặc nút về hôm nay nếu cần.
4. Nếu có nút xem giao dịch, nhấn để mở `Tìm kiếm giao dịch`.
5. Tại ô `Tìm theo ghi chú, danh mục, tài khoản…`, nhập `Bữa sáng`.
6. Chọn bộ lọc `Chi` nếu cần.
7. Nhấn kết quả để quay lại `Chi tiết giao dịch`.

**LỜI THOẠI — ĐỌC NGUYÊN VĂN:**

“Màn hình `Thống kê` tổng hợp dữ liệu giao dịch theo khoảng thời gian, loại thu chi và danh mục. Em có thể đổi kỳ xem hoặc mở danh sách để tìm một giao dịch cụ thể. Ở đây em tìm theo ghi chú `Bữa sáng`, nên người dùng không cần nhớ chính xác ngày đã phát sinh giao dịch.”

**GIẢI THÍCH KỸ THUẬT NGẮN:**

Statistics dùng các projection query của `ProjectionDao`. Tìm kiếm dùng `TransactionRepository.page`; khi có từ khóa, `TransactionDao.searchFiltered` dùng FTS `transaction_search MATCH` kết hợp filter và phân trang cursor.

**FILE SOURCE LIÊN QUAN:**

- [InsightsScreens.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/insights/InsightsScreens.kt): `StatisticsScreen`.
- [InsightsViewModels.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/insights/InsightsViewModels.kt): `StatisticsViewModel`, `StatisticsAction`.
- [TransactionSearchScreen.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/transaction/search/TransactionSearchScreen.kt): ô tìm kiếm và filter.
- [TransactionSearchViewModel.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/transaction/search/TransactionSearchViewModel.kt): `TransactionSearchAction`.
- [Daos.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/data/local/dao/Daos.kt): `ProjectionDao`, `pageFiltered`, `searchFiltered`.

**CÂU CHUYỂN TIẾP:**

“Như vậy một thao tác nhập giao dịch đã đi tới ba kết quả: chi tiết để kiểm tra, map để xem vị trí và thống kê để theo dõi tổng quan. Em xin kết thúc phần demo chính bằng cách tóm tắt luồng.”

**NẾU DEMO BỊ LỖI:**

- Nếu thống kê chưa có dữ liệu: kiểm tra giao dịch đã lưu thành công và đúng tháng chưa.
- Nếu tìm kiếm không có kết quả: tìm theo một phần ghi chú đúng với text đã nhập; không nói FTS tìm thấy nếu kết quả rỗng.
- Nếu Flow chưa cập nhật ngay: chờ loading kết thúc hoặc quay lại màn hình; không bấm lưu lặp lại.

---

## BƯỚC 8 — KẾT LUẬN DEMO

**Thời lượng dự kiến:** 25 giây

**Màn hình hiện tại:** `Thống kê` hoặc `Trang chủ`

**THAO TÁC TRÊN ĐIỆN THOẠI:**

1. Quay về `Trang chủ` nếu cần.
2. Chỉ lại giao dịch vừa tạo hoặc số liệu vừa cập nhật.
3. Dừng thao tác, nhìn giảng viên.

**LỜI THOẠI — ĐỌC NGUYÊN VĂN:**

“Qua luồng vừa rồi, người dùng bắt đầu từ `Ghi lại giao dịch`, chọn hoặc chụp ảnh, nhập thông tin chi tiêu rồi lưu. Dữ liệu được kiểm tra trước khi ghi vào Room; ảnh được quản lý riêng và liên kết với giao dịch. Sau khi lưu, cùng dữ liệu đó được hiển thị ở chi tiết, bản đồ và thống kê. Trong phạm vi source hiện tại, notification đã có cho cảnh báo ngân sách; Smart Habit Reminder chưa được triển khai nên em không trình bày như một chức năng đang hoạt động.”

**GIẢI THÍCH KỸ THUẬT NGẮN:**

Luồng chính là Compose UI → ViewModel → use case/repository → DAO/Room, rồi Flow quay lại UI. `MediaReconciliationWorker` là tác vụ nền reconcile media, không phải habit reminder.

**FILE SOURCE LIÊN QUAN:**

- [MainApplication.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/MainApplication.kt): schedule media work.
- [MediaReconciliationWorker.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/media/MediaReconciliationWorker.kt): worker thật.
- [AndroidNotificationPort.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/notification/AndroidNotificationPort.kt): budget notification.

**CÂU CHUYỂN TIẾP:**

“Em xin kết thúc phần demo. Em sẵn sàng giải thích sâu hơn về kiến trúc, database hoặc xử lý ảnh nếu thầy/cô muốn hỏi thêm.”

**NẾU DEMO BỊ LỖI:**

Không cố tạo kết quả giả. Nói đúng màn hình đã chạy được, chỉ rõ bước nào lỗi và chuyển sang source/test để giải thích cơ chế.

---

## PHẦN C — BẢNG NHÌN NHANH KHI ĐANG TRÌNH CHIẾU

| Thứ tự | Màn hình | Thao tác | Câu cần nói | Thời lượng |
|---:|---|---|---|---:|
| 1 | `Trang chủ` | Mở app, chỉ tổng quan | “Đây là màn hình tổng quan thu chi và điểm vào các chức năng.” | 25s |
| 2 | `Ghi lại giao dịch` | Nhấn `Ghi lại` | “Em bắt đầu tạo giao dịch mới.” | 25s |
| 3 | Capture | `Chọn ảnh` hoặc `Chụp ảnh`, rồi `Tiếp tục` | “Ảnh được stage trong bản nháp trước khi lưu.” | 40s |
| 4 | `Nhập giao dịch` | Nhập `35000`, chọn category/account, ghi chú, `Lưu giao dịch` | “Hệ thống validate rồi ghi transaction, ảnh và search index.” | 70s |
| 5 | `Chi tiết giao dịch` | Kiểm tra, `Chỉnh sửa`, `Cập nhật giao dịch` | “Detail đọc dữ liệu đã lưu và update dùng replace atomic.” | 45s |
| 6 | `Bản đồ` | Mở map, xem marker/filter | “Map chỉ hiển thị ảnh đã có tọa độ lưu trong Room.” | 60s |
| 7 | `Thống kê`/Search | Xem chart, tìm `Bữa sáng` | “Projection và FTS tổng hợp/tìm lại giao dịch.” | 55s |
| 8 | Trang kết thúc | Quay Home, kết luận | “Một transaction được dùng lại ở detail, map và statistics.” | 25s |

**Tổng:** khoảng 5 phút 25 giây thao tác/lời thoại; cộng thời gian cấp quyền và chờ thiết bị là khoảng 5–7 phút.

---

## PHẦN D — SCRIPT DEMO 3 PHÚT

### Chuẩn bị

Đảm bảo app đã mở ở `Trang chủ`, có sẵn ít nhất một account và category. Nếu muốn tiết kiệm thời gian, dùng `Chọn ảnh` thay vì camera; chỉ demo map khi đã có ảnh có location.

### Kịch bản

**[MỞ HOME]**

“Đây là `Trang chủ` của BillLocket. Em sẽ thực hiện nhanh một luồng ghi chi tiêu có ảnh, sau đó kiểm tra lại ở chi tiết và thống kê.”

**[NHẤN GHI LẠI]**

“Màn hình `Ghi lại giao dịch` cho phép chụp hóa đơn bằng CameraX hoặc chọn ảnh từ Photo Picker. Em chọn ảnh hóa đơn có sẵn để thao tác ổn định hơn.”

**[NHẤN CHỌN ẢNH]**

Chọn một ảnh, chờ ảnh xuất hiện, rồi nhấn `Tiếp tục`.

“Ảnh đang nằm trong bản nháp. Chưa có giao dịch hoàn chỉnh cho tới khi em nhập đủ thông tin và lưu.”

**[NHẬP GIAO DỊCH]**

Nhập `35000`, chọn `Chi tiêu`, chọn category/account đang có, nhập ghi chú `Bữa sáng trước khi đi học`.

“Em nhập số tiền, danh mục, tài khoản và ghi chú. Đây là các trường được dùng để kiểm tra và tổng hợp sau này.”

**[NHẤN LƯU GIAO DỊCH]**

“Khi nhấn lưu, ViewModel gọi use case; hệ thống promote ảnh, ghi transaction cùng metadata ảnh vào Room và cập nhật search index.”

**[MỞ CHI TIẾT]**

“Giao dịch đã xuất hiện ở `Chi tiết giao dịch`. Người dùng có thể kiểm tra lại thông tin và chỉnh sửa nếu cần.”

**[MỞ THỐNG KÊ]**

Nhấn `Thống kê`, chỉ tổng chi hoặc biểu đồ.

“Cùng dữ liệu vừa lưu được dùng để tổng hợp thống kê. Nếu có thời gian, em có thể mở tìm kiếm và tìm theo ghi chú.”

**[KẾT THÚC]**

“Như vậy luồng cốt lõi từ nhập ảnh, lưu giao dịch đến đọc lại và tổng hợp đã hoàn tất. Smart Habit chưa có trong source hiện tại nên em không giả lập phần này.”

---

## PHẦN E — SCRIPT DEMO 10 PHÚT

Bản 10 phút dùng sau khi hoàn thành Bản chính. Không cần thao tác lại mọi bước nếu thời gian bị giới hạn; có thể vừa giữ màn hình vừa giải thích.

### E1. Giới thiệu kiến trúc — 60 giây

“Về kiến trúc, UI là Jetpack Compose theo từng feature. ViewModel giữ state và xử lý action; domain chứa model, validator, use case và repository contract; data chứa Room entity, DAO và repository implementation. Hilt nối các dependency này. Một số Android capability được bọc qua port như media, location, notification và widget.”

Mở hoặc chiếu source:

- `MainApplication.kt`
- `MainActivity.kt`
- `Navigation.kt`
- `di/DatabaseModule.kt`
- `di/FinancialRepositoriesModule.kt`

### E2. Database — 75 giây

“Room database tên `billlocket.db`, version hiện tại là 1. Các bảng chính gồm account, category, transaction, transaction image, transfer, budget, budget threshold event và transaction search. Transaction có foreign key tới account và category; ảnh có foreign key tới transaction. Khi tạo giao dịch, `TransactionDao.create` ghi transaction, image và search row trong một `@Transaction`.”

Mở:

- `BillLocketDatabase.kt`
- `Entities.kt`
- `Daos.kt`
- `TransactionRepositoryImpl.kt`

### E3. Ảnh hóa đơn — 60 giây

“Camera dùng CameraX, còn chọn ảnh dùng Photo Picker. Ảnh được stage để draft có thể bị xóa hoặc sắp xếp. Khi lưu, `AndroidMediaStore` normalize và promote file; metadata được ghi vào `transaction_images`. Nếu ghi database thất bại, các file mới promote sẽ được cleanup.”

Có thể giữ `Chi tiết giao dịch` và chỉ vào ảnh; không cần chụp lại nếu bản chính đã thực hiện.

### E4. Location và Map — 75 giây

“Location được lấy từ `LocationManager` sau khi kiểm tra quyền fine/coarse, hoặc người dùng nhập/chọn vị trí trong `Vị trí ảnh`. Repository chỉ đưa ảnh có location thành `MapPhoto`. Map dùng Google Maps Compose để hiển thị marker, lọc và mở lại detail. Nếu không có ảnh đã xác nhận vị trí thì map vẫn mở được nhưng có thể không có marker.”

Mở:

- `ImageLocationFeature.kt`
- `MapFeature.kt`
- `TransactionRepositoryImpl.observeMapPhotos`

### E5. Thống kê và tìm kiếm — 60 giây

“Thống kê dùng các projection query để tính tổng theo ngày, kỳ, danh mục và account. Search dùng FTS table `transaction_search`, kết hợp filter loại giao dịch, account, category và date range. Đây là lý do ghi chú vừa nhập có thể được tìm lại.”

### E6. Notification và background — 45 giây

“Notification đã triển khai là budget threshold. Use case ghi `BudgetThresholdEventEntity` để tránh gửi lại cùng threshold, sau đó `AndroidNotificationPort` tạo channel và publish notification; quyền `POST_NOTIFICATIONS` được xử lý ở UI budget. WorkManager hiện chạy `MediaReconciliationWorker` mỗi 24 giờ để reconcile media, không phải Smart Habit.”

### E7. Kết luận kỹ thuật — 30 giây

“Điểm chính của thiết kế là dữ liệu tài chính local-first, luồng ghi có validation và transaction Room, ảnh có lifecycle riêng, còn UI nhận dữ liệu bằng Flow. Vì vậy sau khi lưu, Home, Detail, Map và Statistics có thể dùng cùng một nguồn dữ liệu. Những phần chưa có trong source, như Smart Habit Reminder, em tách riêng và không trình bày như đã hoàn thành.”

---

## PHẦN F — CÁC CÂU HỎI GIẢNG VIÊN CÓ THỂ NGẮT LỜI

### 1. Khởi động và kiến trúc

**Thầy hỏi:** Màn hình đầu tiên được xác định ở đâu?

**Em trả lời:** Trong `Navigation.kt`, `NavHost` dùng `RoutePattern.HOME` làm `startDestination`, route này render `HomeScreen`.

**File cần mở:** [Navigation.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/Navigation.kt).

**Thầy hỏi:** Hilt được khởi tạo ở đâu?

**Em trả lời:** `MainApplication` có `@HiltAndroidApp`, Activity có `@AndroidEntryPoint`, còn database/repository được provide hoặc bind trong các module dưới `di`.

**File cần mở:** [MainApplication.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/MainApplication.kt), [DatabaseModule.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/di/DatabaseModule.kt).

**Thầy hỏi:** App có backend không?

**Em trả lời:** Trong source hiện tại em chưa xác minh API backend riêng. Luồng tài chính chính đọc/ghi Room local; Maps và SDK ngoài có thể cần Internet.

**File cần mở:** [app/build.gradle.kts](D:/ForIntern/BillLocket/app/build.gradle.kts), repository package.

### 2. Thêm giao dịch

**Thầy hỏi:** Khi bấm `Lưu giao dịch`, dữ liệu đi qua đâu?

**Em trả lời:** `TransactionEditorViewModel` tạo command, gọi `CreateTransactionWithMedia`, sau đó repository gọi `TransactionDao.create`. DAO ghi transaction, images và search row trong một Room transaction.

**File cần mở:** [TransactionEditorViewModel.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/transaction/editor/TransactionEditorViewModel.kt), [FinancialUseCases.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/domain/usecase/FinancialUseCases.kt), [Daos.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/data/local/dao/Daos.kt).

**Thầy hỏi:** Validation nằm ở UI hay domain?

**Em trả lời:** UI có `canSave` để chặn thiếu trường cơ bản, còn rule nghiệp vụ nằm trong `ValidateCreateTransaction` ở domain. Kết quả lỗi trả qua `Outcome.Failure`.

**File cần mở:** [Validators.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/domain/validation/Validators.kt).

**Thầy hỏi:** Nếu lưu ảnh thất bại thì transaction có được ghi không?

**Em trả lời:** Use case promote ảnh trước khi gọi repository. Nếu promote hoặc repository thất bại, các file đã promote được cleanup và trả lỗi, không coi là thành công.

**File cần mở:** [FinancialUseCases.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/domain/usecase/FinancialUseCases.kt).

### 3. Camera và media

**Thầy hỏi:** Camera có phải camera giả lập không?

**Em trả lời:** Không. Source dùng CameraX `ImageCapture`, `PreviewView` và `OutputFileOptions`; callback thành công/thất bại đưa kết quả về `CaptureViewModel`.

**File cần mở:** [CaptureExperience.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/capture/CaptureExperience.kt).

**Thầy hỏi:** Ảnh lưu trong Room hay trong file?

**Em trả lời:** File ảnh nằm trong vùng media của ứng dụng; Room lưu `contentUri` và metadata như MIME, kích thước, vị trí. `TransactionImageEntity` liên kết metadata với transaction.

**File cần mở:** [AndroidMediaStore.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/media/AndroidMediaStore.kt), [Entities.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/data/local/entity/Entities.kt).

**Thầy hỏi:** Vì sao không ghi file chính thức ngay khi chụp?

**Em trả lời:** Ảnh đi qua draft/staged trước để người dùng có thể xóa hoặc sắp xếp. Chỉ khi transaction save thành công, ảnh mới được promote và mark committed; cách này giúp cleanup khi lưu lỗi.

### 4. Xóa và database

**Thầy hỏi:** Xóa giao dịch là xóa vật lý ngay không?

**Em trả lời:** Không ngay lập tức. `DeleteTransaction` soft-delete bằng `deleted_at` và trả undo token 5 giây. Sau đó `FinalizeTransactionDeletion` purge bản ghi và cleanup media.

**File cần mở:** [FinancialUseCases.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/domain/usecase/FinancialUseCases.kt).

**Thầy hỏi:** Có transaction trong Room không?

**Em trả lời:** Có, `TransactionDao.create` và `replace` được đánh dấu `@Transaction`. Create ghi nhiều phần liên quan như một thao tác atomic.

**File cần mở:** [Daos.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/data/local/dao/Daos.kt).

### 5. Map và Location

**Thầy hỏi:** Marker được lấy từ đâu?

**Em trả lời:** Repository đọc các transaction image có `PhotoLocation`, chuyển thành `MapPhoto`; Map dùng Google Maps Compose để render marker.

**File cần mở:** [TransactionRepositoryImpl.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/data/repository/TransactionRepositoryImpl.kt), [MapFeature.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/map/MapFeature.kt).

**Thầy hỏi:** Nếu không cấp quyền Location thì sao?

**Em trả lời:** Ảnh vẫn có thể được lưu. Ứng dụng hiển thị trạng thái unavailable hoặc thông báo quyền; người dùng có thể thêm/sửa vị trí sau trong `Vị trí ảnh`.

### 6. Statistics và notification

**Thầy hỏi:** Thống kê có tính ở UI không?

**Em trả lời:** Các tổng hợp chính đến từ projection query/Insights repository; UI nhận state và hiển thị, không tự truy cập database.

**File cần mở:** [InsightsViewModels.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/feature/insights/InsightsViewModels.kt), [Daos.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/data/local/dao/Daos.kt).

**Thầy hỏi:** App có Smart Habit Reminder chưa?

**Em trả lời:** Chưa. Source hiện có notification cho budget threshold và WorkManager cho media reconciliation, nhưng chưa có habit algorithm, habit worker hoặc habit notification.

**File cần mở:** [AndroidNotificationPort.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/notification/AndroidNotificationPort.kt), [MediaReconciliationWorker.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/media/MediaReconciliationWorker.kt).

---

## PHẦN G — KỊCH BẢN DỰ PHÒNG

| Tình huống | Phân loại | Cách xử lý trung thực |
|---|---|---|
| Camera không mở | Có thể là permission hoặc môi trường | Dùng `Chọn ảnh`; nói CameraX không mở được trong môi trường hiện tại, không giả lập ảnh camera |
| Không cấp quyền Location | Quyền người dùng | Chọn tiếp tục không vị trí; nói ảnh vẫn lưu nhưng không có tọa độ tự động |
| Map không tải | SDK/API key/mạng/thiết bị | Kiểm tra Internet/API key; nếu vẫn lỗi, trình bày source `MapFeature.kt`, không tuyên bố marker hoạt động |
| Giao dịch không xuất hiện ngay | Loading/Flow/dữ liệu | Chờ state hoàn tất, quay lại Home hoặc mở lại list; kiểm tra detail trước khi kết luận lưu lỗi |
| Không có dữ liệu thống kê | Dữ liệu demo chưa có hoặc sai kỳ | Kiểm tra tháng của giao dịch; nói rõ màn hình rỗng là dữ liệu rỗng |
| Notification chưa xuất hiện | Permission/điều kiện threshold | Không chờ trong demo chính; nói notification chỉ phát khi budget threshold và permission hợp lệ |
| WorkManager chưa chạy | Scheduling/constraint Android | Không gọi đây là lỗi chức năng transaction; worker là media reconcile định kỳ, có thể bị Android trì hoãn |
| Điện thoại mất ADB | Môi trường | Kiểm tra cable/USB debugging/thiết bị Android Studio; không thay bằng kết quả giả |
| Android Studio lag | Môi trường | Dừng thao tác liên tục, dùng mirror ổn định hoặc mở source đã chuẩn bị; không nhấn Save nhiều lần |
| Ảnh không đọc được | Media/file | Xóa ảnh có nhãn `Ảnh bị thiếu`, chọn ảnh khác; không nói metadata ảnh đã lưu nếu UI báo lỗi |
| Nút save bị mờ | Validation | Kiểm tra amount, category, account và ngày; đây là cơ chế chặn dữ liệu không hợp lệ |

### Câu nói chung khi cần chuyển sang source

“Ở bước này môi trường thiết bị không cho kết quả ổn định, nên em không giả lập dữ liệu. Em xin chỉ vào source để giải thích đúng luồng đã triển khai, còn kết quả trên máy được ghi nhận là chưa kiểm thử thành công trong phiên demo này.”

---

## PHẦN H — SCRIPT CHỈ CÓ LỜI THOẠI

Phần này là bản đọc liên tục. Chỉ thực hiện thao tác trong ngoặc vuông, sau đó đọc đoạn bên dưới.

### [MỞ HOME]

“Em xin bắt đầu phần demo BillLocket. Đây là ứng dụng ghi chép thu chi bằng giao dịch và hình ảnh hóa đơn. Ở màn hình `Trang chủ`, người dùng có thể xem tổng chi, giao dịch và đi tới các chức năng chính. Em sẽ tạo một giao dịch có ảnh, lưu lại, xem chi tiết, xem vị trí nếu có và kiểm tra thống kê.”

### [NHẤN GHI LẠI]

“Màn hình `Ghi lại giao dịch` cho phép người dùng chụp hóa đơn hoặc chọn ảnh từ Photo Picker. Em sẽ chọn ảnh có sẵn để thao tác nhanh và ổn định hơn.”

### [NHẤN CHỌN ẢNH]

Chọn ảnh hóa đơn, chờ ảnh xuất hiện, rồi nhấn `Tiếp tục`.

“Ảnh đang ở trạng thái bản nháp. Người dùng có thể xóa hoặc sắp xếp ảnh trước khi nhập giao dịch; lúc này chưa có một giao dịch hoàn chỉnh trong Room.”

### [NHẬP GIAO DỊCH]

Nhập `35000`, chọn `Chi tiêu`, chọn category chi và account đang hiển thị, nhập `Bữa sáng trước khi đi học`.

“Em nhập số tiền, loại chi, danh mục, tài khoản và ghi chú. Đây là các dữ liệu được dùng cho việc hiển thị chi tiết, lọc và thống kê.”

### [NHẤN LƯU GIAO DỊCH]

“Khi nhấn `Lưu giao dịch`, hệ thống kiểm tra các trường bắt buộc. Nếu có ảnh, ảnh được promote trước; sau đó transaction, metadata ảnh và search index được ghi qua repository và DAO trong một transaction Room.”

### [XEM CHI TIẾT]

“Giao dịch đã được lưu và hiển thị ở `Chi tiết giao dịch`. Em có thể xem số tiền, danh mục, tài khoản, ghi chú và ảnh. Màn hình này cũng cho phép chỉnh sửa hoặc xóa giao dịch.”

### [NHẤN CHỈNH SỬA]

Sửa ghi chú thành `Bữa sáng trước khi đi học - đã kiểm tra`, nhấn `Cập nhật giao dịch`.

“Khi chỉnh sửa, hệ thống cập nhật transaction và đồng bộ lại ảnh cũng như search row. UI nhận dữ liệu mới qua state/Flow nên nội dung chi tiết được cập nhật lại.”

### [MỞ VỊ TRÍ ẢNH] — chỉ dùng nếu có ảnh

“Nếu ảnh có vị trí, em có thể mở `Vị trí ảnh` để dùng vị trí hiện tại hoặc nhập tọa độ, sau đó nhấn `Xác nhận`. Nếu không cấp quyền location thì giao dịch vẫn được lưu, chỉ là ảnh không có tọa độ tự động.”

### [MỞ MAP]

“Ở `Bản đồ`, hệ thống chỉ lấy các ảnh đã có tọa độ lưu trong Room để tạo `MapPhoto` và marker. Em có thể lọc theo tháng, loại giao dịch, tài khoản hoặc danh mục. Nhấn marker có thể mở lại giao dịch liên quan.”

### [MỞ THỐNG KÊ]

“Tiếp theo là `Thống kê`. Dữ liệu được tổng hợp theo thời gian, loại thu chi và danh mục. Em có thể mở tìm kiếm và nhập `Bữa sáng` để tìm lại giao dịch vừa tạo.”

### [KẾT THÚC]

“Qua demo, một luồng nhập giao dịch đã được sử dụng lại ở chi tiết, map và thống kê. Ứng dụng lưu dữ liệu tài chính local bằng Room, quản lý ảnh bằng media store riêng và xử lý quyền camera/location theo từng chức năng. Notification hiện có phục vụ budget threshold; Smart Habit Reminder chưa được triển khai trong source nên em không mô phỏng phần đó. Em xin kết thúc phần demo.”

---

## PHẦN I — TỔNG ÔN 2 PHÚT

### Câu mở đầu

“BillLocket là ứng dụng ghi chép thu chi bằng hình ảnh. Em sẽ demo một giao dịch từ lúc tạo ảnh, nhập thông tin, lưu dữ liệu, xem lại chi tiết đến kiểm tra map và thống kê.”

### Thứ tự màn hình

1. `Trang chủ`
2. `Ghi lại giao dịch`
3. Photo Picker hoặc camera
4. `Nhập giao dịch`
5. `Chi tiết giao dịch`
6. `Vị trí ảnh` nếu có location
7. `Bản đồ`
8. `Thống kê`

### Năm điểm nổi bật có thể nói

1. Giao dịch có thể gắn ảnh hóa đơn.
2. Dữ liệu được kiểm tra trước khi lưu.
3. Ảnh và metadata được quản lý tách khỏi transaction nhưng có liên kết rõ ràng.
4. Location của ảnh có thể được xác nhận và hiển thị trên map.
5. Cùng dữ liệu local được dùng cho detail, search, statistics và widget.

### Câu chuyển tiếp ngắn

- “Từ tổng quan, em đi vào luồng tạo giao dịch.”
- “Ảnh đã ở trong draft, em tiếp tục nhập dữ liệu tài chính.”
- “Giao dịch đã lưu, em kiểm tra lại ở detail.”
- “Từ detail, em chuyển sang map để xem location.”
- “Cuối cùng em kiểm tra dữ liệu tổng hợp ở statistics.”

### Câu kết luận

“Luồng demo cho thấy UI không tự lưu trực tiếp mà đi qua ViewModel, domain/repository và DAO Room. Dữ liệu sau khi lưu được tái sử dụng ở nhiều màn hình, còn ảnh và location có lifecycle riêng.”

### Tuyệt đối không khẳng định nếu chưa kiểm chứng

- Không nói có Smart Habit Reminder.
- Không nói có thuật toán AI dự đoán thói quen chi tiêu.
- Không nói có backend/cloud sync nếu chưa thấy API/source tương ứng.
- Không nói map luôn có marker nếu giao dịch chưa có location hoặc SDK chưa tải.
- Không nói notification budget sẽ xuất hiện ngay nếu chưa có budget vượt threshold và quyền notification.
- Không nói WorkManager chạy đúng thời điểm demo; Android có thể trì hoãn periodic work.
- Không nói ảnh đã lưu thành công nếu UI vẫn báo staged/missing/error.

---

## DỮ LIỆU DEMO ĐỀ XUẤT

| Trường trên UI | Giá trị đề xuất | Ghi chú |
|---|---|---|
| Loại | `Chi tiêu` | Chip thực tế trong editor |
| Số tiền | `35000` | Nhập số, không nhập dấu chấm |
| Danh mục | `Ăn uống` nếu đang có | Nếu không có, chọn category chi hiện trên thiết bị |
| Tài khoản | `Tiền mặt` nếu đang có | Nếu không có, chọn account đang hiển thị |
| Ghi chú | `Bữa sáng trước khi đi học` | Dùng lại để demo search |
| Ngày | Hôm nay | Không dùng ngày tương lai |
| Ảnh | Một ảnh hóa đơn | Chọn từ Photo Picker hoặc chụp |
| Vị trí | Không bắt buộc | Chỉ gắn nếu đã chuẩn bị Location |

**Không tạo dữ liệu bằng cách sửa database.** Nếu category/account mẫu không có, cần tạo qua UI `Thêm` → `Danh mục` hoặc `Tài khoản` trước buổi demo; thao tác này cần kiểm tra trên thiết bị thật vì dữ liệu seed hiện tại không được xác định chắc chỉ từ source.

---

## ĐỐI CHIẾU TRƯỚC KHI BẢO VỆ

- [x] Đã đối chiếu route và start destination với [Navigation.kt](D:/ForIntern/BillLocket/app/src/main/java/com/billlocket/app/Navigation.kt).
- [x] Đã đối chiếu nhãn chính với [strings.xml](D:/ForIntern/BillLocket/app/src/main/res/values/strings.xml).
- [x] Đã đối chiếu camera/gallery với `CaptureScreen`, `CaptureExperience`, `CaptureViewModel`.
- [x] Đã đối chiếu create/update/delete với editor/detail ViewModel, use case và DAO.
- [x] Đã đối chiếu map/location với `ImageLocationFeature`, `MapFeature` và repository.
- [x] Đã đối chiếu statistics/search với `Insights*`, `TransactionSearch*`, DAO.
- [x] Đã loại Smart Habit khỏi hành trình chính vì chưa có source triển khai.
- [ ] CẦN KIỂM TRA TRÊN THIẾT BỊ: tên category/account seed thực tế.
- [ ] CẦN KIỂM TRA TRÊN THIẾT BỊ: quyền camera/location/notification đã được cấp hay chưa.
- [ ] CẦN KIỂM TRA TRÊN THIẾT BỊ: Maps API key, Internet và dữ liệu ảnh có location.
- [ ] CẦN KIỂM TRA TRÊN THIẾT BỊ: thời gian loading và hành vi Flow trên build sẽ trình diễn.
