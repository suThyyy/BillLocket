# Học tối ưu phần mềm di động qua project BillLocket

Tài liệu tự học. Đọc xong cần nắm được hai thứ:

1. **Kiến thức nền của môn**: tối ưu là gì, đo cái gì, ngưỡng nào thì gọi là chậm, làm theo quy trình nào.
2. **Từng tối ưu trong BillLocket**: người dùng gặp vấn đề gì, code cũ sai ở đâu, code mới làm gì, vì sao chọn kỹ thuật đó, và đo được bao nhiêu.

Mọi con số trong tài liệu đều lấy từ báo cáo (`docs/01-bao-cao/BAO-CAO.md`) và từ dữ liệu đo thật trong `docs/assets/perf/`. Đoạn code nào ghi "minh họa" là bản rút gọn để dễ hiểu. Code thật nằm ở đường dẫn ghi kèm.

**Cách đọc:**
- Mới bắt đầu thì đọc Phần A và B trước, rồi lần lượt từng mục ở Phần C.
- Chỉ ôn để đi vấn đáp thì đọc Phần C, mục "Thầy dễ hỏi" ở cuối mỗi tối ưu, và Phần D.

---

## Mục lục

- **Phần A. Nền tảng môn học**
  - A1. Tối ưu phần mềm di động là gì, vì sao di động khó
  - A2. Các mảng hiệu năng
  - A3. Định nghĩa và chỉ số cơ bản
  - A4. Ngưỡng "nhanh/chậm" theo cảm nhận người dùng
  - A5. Quy trình tối ưu đúng cách
  - A6. Công cụ đo
- **Phần B. BillLocket và hạ tầng đo**
  - B1. App làm gì, kiến trúc
  - B2. Công tắc CŨ/MỚI (PerfFlags): kỹ thuật feature flag
  - B3. Bộ dữ liệu thử nghiệm và cách đọc số đo
- **Phần C. Từng tối ưu, trước và sau**
  - Nhóm 1. Dùng app nhiều năm vẫn nhanh: C1–C5
  - Nhóm 2. Mở app và bấm Lưu không phải chờ: C6–C10
  - Nhóm 3. Trải nghiệm chụp hóa đơn: C11–C17
- **Phần D. Bài học, cạm bẫy và cách trả lời khi bị hỏi**
- **Phụ lục.** Bảng tổng kết, thuật ngữ

---

# PHẦN A. NỀN TẢNG MÔN HỌC

## A1. Tối ưu phần mềm di động là gì, vì sao di động khó

**Tối ưu phần mềm** là làm cho chương trình dùng ít tài nguyên hơn hoặc phản hồi nhanh hơn mà **không đổi kết quả đúng**. Tài nguyên ở đây gồm thời gian CPU, bộ nhớ (RAM), đĩa, pin và mạng.

Hai vế quan trọng như nhau:
- **Nhanh hơn / ít tốn hơn**: phải có số đo chứng minh.
- **Không đổi kết quả**: phải có test chứng minh bản mới trả kết quả giống bản cũ. Tối ưu mà sai kết quả là tạo lỗi mới.

**Vì sao điện thoại khó hơn máy tính hay máy chủ:**

| Đặc điểm | Hệ quả |
|---|---|
| CPU yếu hơn, chạy theo nhiệt (nóng là tự hạ xung) | Cùng một đoạn code, điện thoại chạy chậm hơn nhiều lần so với máy tính |
| RAM ít, chia sẻ với nhiều app | App dùng nhiều RAM bị hệ điều hành đóng khi ở nền, hoặc crash `OutOfMemoryError` |
| Chạy pin | Giữ GPS, CPU, mạng lâu là hao pin, người dùng gỡ app |
| Thiết bị rất đa dạng | Máy tầm cao chạy mượt chưa chắc máy rẻ cũng vậy. ROM hãng (ColorOS, MIUI...) cũng có hành vi riêng |
| Một luồng chính duy nhất vẽ giao diện | Làm việc nặng trên luồng này là giao diện đơ ngay |
| Người dùng thao tác bằng tay, rất nhạy độ trễ | Chậm vài trăm ms đã thấy khựng |

**App offline-first như BillLocket còn khó hơn.** Không có máy chủ làm hộ phân trang, thu nhỏ ảnh hay tìm kiếm, nên mọi chi phí đều do điện thoại gánh. Dữ liệu cũng **tăng dần theo năm**: năm đầu vài trăm giao dịch, sau 5 năm vài chục nghìn. Code nào chạy theo kiểu "càng nhiều dữ liệu càng chậm" thì sẽ hỏng dần theo thời gian. Đây là lý do chính của cả đề tài.

## A2. Các mảng hiệu năng

| Mảng | Người dùng cảm nhận | Kỹ thuật tiêu biểu | BillLocket có làm không |
|---|---|---|---|
| Dữ liệu cục bộ và I/O | Tìm kiếm, lịch sử chậm dần theo năm | Index, `LIMIT`, phân trang keyset, FTS, tính tổng trong DB | **Trọng tâm** |
| Luồng phản ứng (reactive) | Lưu một giao dịch mà cả app tính lại | `distinctUntilChanged`, truy vấn hẹp | **Trọng tâm** |
| Khởi động | Mở app lâu | R8, khởi tạo trì hoãn, Baseline Profile | **Trọng tâm** |
| Bộ nhớ và trải nghiệm chụp | Chụp nhiều tấm bị khựng, tốn RAM | Xử lý nền, giải mã đúng kích thước | **Trọng tâm** |
| Dựng hình (rendering) | Cuộn giật | Ngân sách khung hình, ảo hóa danh sách | Có đo để kiểm chứng |
| Dung lượng lưu trữ | Máy báo đầy | Thumbnail, nén ảnh cũ | Mới ghi ở hướng phát triển |
| Mạng, năng lượng | Chậm mạng, hao pin | Cache, WorkManager | Ngoài phạm vi, vì app offline |
| Kích thước APK | Tải và cài nặng | R8, App Bundle | Có, là số phụ của R8 |

## A3. Định nghĩa và chỉ số cơ bản

### Thời gian

- **Độ trễ (latency):** thời gian từ lúc người dùng thao tác đến lúc thấy kết quả. Đây là thứ người dùng cảm nhận trực tiếp.
- **Thông lượng (throughput):** số việc làm được trong một đơn vị thời gian, ví dụ số ảnh xử lý được mỗi giây.
- **Luồng chính (main thread / UI thread):** luồng duy nhất được phép vẽ giao diện và nhận chạm. Đặt I/O (đọc đĩa, DB, mạng) hay tính toán nặng lên luồng này là giao diện đứng hình.
- **Ngân sách khung hình (frame budget):** màn hình làm mới $f$ lần mỗi giây, nên mỗi khung hình chỉ có $1000/f$ ms để tính và vẽ.
  - Ở 60 Hz là **16,7 ms**, ở 120 Hz chỉ còn **8,3 ms**. Máy đo của nhóm (RMX3370) chạy 120 Hz.
  - Vẽ không kịp thì khung hình bị bỏ, người dùng thấy giật. Hiện tượng này gọi là **jank**.
- **ANR (Application Not Responding):** luồng chính không phản hồi trong **5 s**, hệ thống hiện hộp thoại "Ứng dụng không phản hồi".
- **Khởi động lạnh / ấm / nóng:**
  - Lạnh: tiến trình chưa có, phải tạo từ đầu. Chậm nhất.
  - Ấm: tiến trình còn nhưng Activity bị hủy.
  - Nóng: chỉ đưa app từ nền lên.
- **TTID (Time To Initial Display):** lúc khung hình đầu tiên vẽ xong, người dùng thấy app đã mở.
- **TTFD (Time To Full Display):** lúc dữ liệu đầu tiên đã hiện đủ, người dùng dùng được. App tự báo mốc này bằng `reportFullyDrawn()`.

$$\text{TTFD} = \underbrace{T_{\text{tạo tiến trình}} + T_{\text{khởi tạo app}} + T_{\text{Activity}} + T_{\text{khung đầu}}}_{\text{TTID}} + T_{\text{tải dữ liệu đầu}}$$

Công thức này cho thấy muốn giảm TTFD thì phải cắt bớt một trong các số hạng. Mục C6–C10 sẽ cho thấy mỗi kỹ thuật cắt đúng số hạng nào.

### Bộ nhớ

- **Java heap:** vùng chứa đối tượng Kotlin/Java, do **GC (bộ thu gom rác)** dọn. Cấp phát nhiều là GC chạy nhiều, mỗi lần GC có thể làm khựng.
- **Native heap:** vùng nhớ ngoài Java. Từ Android 8, **điểm ảnh của Bitmap nằm ở native heap**.
- **PSS:** tổng bộ nhớ tiến trình thật sự chiếm (chia tỷ lệ phần dùng chung). Hệ điều hành dựa vào đây để quyết định đóng app nào.
- **Bộ nhớ Bitmap** chỉ phụ thuộc số điểm ảnh, không phụ thuộc dung lượng file JPEG. Với định dạng `ARGB_8888` (4 byte mỗi điểm ảnh): $W \times H \times 4$ byte.
  - Ví dụ: ảnh 16 MP (4608 × 3456) giải mã ra chiếm **≈ 60,75 MiB**, dù file JPEG chỉ khoảng 2 MB.

### Độ phức tạp (Big-O)

Đây là cách nói **thời gian tăng thế nào khi dữ liệu tăng**:
- $O(1)$: không đổi.
- $O(\log N)$: tăng rất chậm (tra B-Tree).
- $O(N)$: tăng tuyến tính (quét hết).
- $O(N \log N)$: sắp xếp toàn bộ.

Với app có dữ liệu tăng theo năm, **chuyển từ $O(N)$ sang $O(\log N)$** là kiểu tối ưu đáng giá nhất. Ở 50.000 dòng, $N$ lớn gấp khoảng 3.000 lần $\log_2 N$ (≈ 16).

### Thống kê khi đo

- **Trung vị (P50):** giá trị đứng giữa khi xếp các lần đo. Ít bị ảnh hưởng bởi một lần đo bất thường, nên dùng tốt hơn trung bình cộng.
- **P90:** 90% số lần đo nhanh hơn giá trị này. Dùng để nói về "trường hợp xấu thường gặp".
- **min–max:** nếu khoảng min–max của CŨ và MỚI **không chồng nhau** thì khác biệt là thật. Nếu chồng nhau thì có thể chỉ là nhiễu.
- **n:** số lần đo. n nhỏ thì kết luận yếu.

## A4. Ngưỡng "nhanh/chậm" theo cảm nhận người dùng

Muốn nói "chậm" thì phải có ngưỡng từ nguồn công khai, không nói theo cảm tính.

| Ngưỡng | Ý nghĩa | Nguồn |
|---|---|---|
| **0,1 s** | Cảm giác tức thì | Nielsen, "Response Times: The 3 Important Limits" |
| **1 s** | Vẫn liền mạch, nhưng đã thấy có chờ | Nielsen |
| **10 s** | Mất tập trung, bỏ đi làm việc khác | Nielsen |
| **400 ms** | Ngưỡng Doherty: dưới mức này người dùng giữ được nhịp thao tác liên tục | Doherty & Thadani (IBM) |
| **16,7 / 8,3 ms** | Ngân sách một khung hình ở 60 / 120 Hz | Android vitals |
| **> 700 ms** | Khung hình bị đơ (frozen frame) | Android vitals |
| **5 s** | ANR; khởi động lạnh ≥ 5 s bị coi là chậm | Android vitals |

Ví dụ áp dụng: bản cũ khóa nút chụp ~1,3 s mỗi tấm, vượt cả ngưỡng 1 s lẫn 400 ms, nên người chụp liền 10 hóa đơn thấy rõ phải chờ. Bản mới còn ~0,45 s, gần ngưỡng 400 ms.

## A5. Quy trình tối ưu đúng cách

**"Premature optimization is the root of all evil"** (Donald Knuth): tối ưu khi chưa đo là đoán mò, dễ làm code phức tạp hơn mà không nhanh hơn. Quy trình đúng gồm 7 bước:

1. **Xác định việc người dùng làm và chỉ số đo**, ví dụ "tìm hóa đơn cũ, đo ms từ lúc gõ đến lúc có kết quả".
2. **Đo hiện trạng (baseline)** trong điều kiện cố định: cùng máy, cùng dữ liệu, cùng bản build.
3. **Tìm nút cổ chai.** Đọc code, dùng trace, dùng `EXPLAIN QUERY PLAN`. Chỉ sửa chỗ thực sự tốn.
4. **Sửa một thứ mỗi lần**, để biết cải thiện đến từ đâu.
5. **Đo lại đúng điều kiện cũ**, so CŨ và MỚI.
6. **Chứng minh kết quả không đổi** bằng test tương đương (parity test).
7. **Ghi cả kết quả âm.** Kỹ thuật nào thử rồi không cải thiện thì ghi rõ và không áp dụng tràn lan. Đây là điểm cộng trong báo cáo, không phải điểm trừ.

**Nguyên tắc tối ưu hay gặp** (BillLocket dùng hầu hết):

| Nguyên tắc | Ý nghĩa | Ví dụ trong BillLocket |
|---|---|---|
| Làm ít việc hơn | Chỉ lấy đúng thứ cần | `LIMIT`, truy vấn hẹp, `distinctUntilChanged` |
| Làm ở đúng chỗ | Để DB lọc, sắp xếp, tính tổng | SQL thay vòng lặp Kotlin |
| Dùng cấu trúc dữ liệu phù hợp | Chỉ mục B-Tree, chỉ mục đảo | Index, FTS4 |
| Không chặn luồng chính / không bắt người dùng chờ | Đẩy việc nặng ra nền | Xử lý ảnh nền, làm mới widget nền |
| Phản hồi lạc quan (optimistic UI) | Cho người dùng thấy kết quả ngay, phần còn lại làm sau | Ô chờ trên dải ảnh |
| Làm một lần thay vì mỗi lần | Đánh dấu việc đã làm | `PRAGMA application_id` |
| Dừng sớm | Có kết quả đủ tốt thì dừng | `LIMIT k+1`, đua nguồn vị trí |
| Giảm kích thước dữ liệu từ gốc | Không tạo thứ lớn rồi mới thu nhỏ | `ResolutionSelector`, `ImageDecoder.setTargetSize` |
| Bỏ code thừa | Ít code để nạp hơn | R8 |

## A6. Công cụ đo

| Công cụ | Đo cái gì | Dùng trong BillLocket |
|---|---|---|
| **Macrobenchmark** (Jetpack) | Khởi động, frame, trace trên app thật, tự động | Emulator. Máy thật ColorOS chặn công cụ này |
| `adb shell am start -W` | TTID khi khởi động | Khởi động lạnh trên máy thật |
| Log "Fully drawn" (`reportFullyDrawn`) | TTFD | Khởi động trên máy thật |
| **Trace** (`androidx.tracing`, Perfetto) | Đánh dấu đoạn code để đo thời gian | `PerfTrace.PAGE`, `perf.*` |
| `dumpsys meminfo`, `dumpsys gfxinfo` | Bộ nhớ, frame | Đối chiếu |
| `EXPLAIN QUERY PLAN` (SQLite) | SQLite chạy truy vấn bằng cách nào | `QueryPlanTest` |
| **Compose Compiler Reports** | Composable nào skippable / stable | Kiểm chứng N4 |
| `apkanalyzer` | Kích thước APK, số DEX, số method | Đánh giá R8 |
| Log tự viết (`PerfStats`, `PerfMemory`) | Đo một thao tác cụ thể, hiện bằng toast | Mọi case demo |
| Script adb (`tools/perf-*.ps1`) | Lặp thao tác giống hệt nhau nhiều lần | Đo đợt 2 |
| Unit test đo thời gian (`RepositoryQueryTimingTest`) | Truy vấn thuần theo N | S8 |

**Emulator hay máy thật?** Emulator chạy trên CPU máy tính, GPU giả lập, nên số tuyệt đối không đúng. Emulator chỉ dùng để **xem xu hướng**. **Số chính thức phải lấy từ máy thật.**

---

# PHẦN B. BILLLOCKET VÀ HẠ TẦNG ĐO

## B1. App làm gì, kiến trúc

BillLocket là app ghi chi tiêu bằng ảnh hóa đơn:
- chụp hóa đơn, ghi số tiền, danh mục, tài khoản;
- tự gắn vị trí;
- xem lịch tháng, thống kê, bản đồ ảnh theo vị trí;
- có widget ngoài màn hình chính.

App **chạy hoàn toàn offline**: dữ liệu nằm trong SQLite qua Room, ảnh nằm trong thư mục riêng của app.

```
Compose UI / Glance widget
        │  quan sát StateFlow
   ViewModel  ──►  Use case (Kotlin thuần)  ──►  Repository  ──►  Room (SQLite) / file ảnh
        │
   CameraX, LocationManager, WorkManager, Maps, ML Kit
```

| Công nghệ | Vai trò |
|---|---|
| Kotlin, Coroutines, `Flow`/`StateFlow` | Ngôn ngữ, bất đồng bộ, luồng dữ liệu phản ứng |
| Jetpack Compose | Giao diện khai báo (UI = hàm của state) |
| Room (SQLite) | Cơ sở dữ liệu cục bộ, có bảng ảo FTS4 để tìm kiếm |
| Paging 3 | Tải danh sách theo trang |
| Hilt | Tiêm phụ thuộc (DI) |
| CameraX | Camera |
| Glance | Widget màn hình chính viết bằng Compose |
| WorkManager | Tác vụ nền đáng tin cậy |

Kiến trúc **MVVM / UDF (luồng dữ liệu một chiều)**: UI chỉ hiển thị state và gửi hành động (action) lên ViewModel; ViewModel cập nhật state.

Kiến trúc này giúp tối ưu dễ hơn: việc nặng nằm ở ViewModel, use case hoặc repository, nên có thể đổi cách làm mà không đụng UI.

## B2. Công tắc CŨ/MỚI (PerfFlags): kỹ thuật feature flag

**Vấn đề:** muốn chứng minh tối ưu có tác dụng thì phải so CŨ và MỚI trong **cùng điều kiện**. Nếu cài 2 APK khác nhau thì mỗi lần cài lại là cache nóng/lạnh khác, dữ liệu có thể khác, ROM biên dịch khác.

**Giải pháp:** **feature flag**, tức giữ **cả code cũ lẫn code mới** trong cùng một APK và chọn đường chạy bằng một biến cờ.

```kotlin
// app/src/main/java/com/billlocket/app/perf/PerfFlags.kt (rút gọn)
object PerfFlags {
    @Volatile var optimizedQueries = true; private set   // đọc từ SharedPreferences "perf_flags"
    @Volatile var captureOptimized = true; private set
    @Volatile var locationOptimized = true; private set
    // ...
}

// Nơi dùng:
val result = if (PerfFlags.optimizedQueries) pageSql(filter, page) else pageLegacy(filter, page)
```

**Cách hoạt động:**
- Giá trị cờ lưu trong `SharedPreferences` và được nạp khi app khởi động.
- `@Volatile` bảo đảm mọi luồng đều thấy giá trị mới nhất.
- Màn **"BillLocket Perf"** (`PerfControlActivity`) chỉ có trong bản `benchmark` và `debug`. Màn này có 8 công tắc, nút "Tất cả CŨ/MỚI" và tùy chọn bật toast hiện số đo. Script đổi cờ qua adb: `am start ... --ez location false`.
- Cờ được đọc vào **đúng lúc phù hợp**:
  - truy vấn đọc cờ mỗi lần gọi;
  - màn chụp chốt cờ một lần khi ViewModel được tạo, để một phiên chụp không bị lẫn hai chế độ;
  - cờ khởi động đọc trong `Application.onCreate`, nên phải buộc dừng app sau khi đổi.

**Ở bản phát hành (release),** không ai ghi cờ về `false` nên app luôn chạy đường MỚI.

**Hai thứ không làm thành cờ được** là R8 và Baseline Profile, vì chúng là thuộc tính lúc build APK, không phải lúc chạy. Hai thứ này phải đo bằng nhiều bản build khác nhau (A0 → A3).

## B3. Bộ dữ liệu thử nghiệm và cách đọc số đo

- Dữ liệu được **sinh tất định** (seed 42): chạy lại lúc nào cũng ra đúng bộ dữ liệu đó, nên các lần đo so được với nhau.
- Mật độ giữ khoảng **280 giao dịch/tháng** (người ghi chép kỹ); chỉ thay đổi số năm lịch sử:

| Bộ | Giao dịch | Tương đương |
|---|---|---|
| D1 | 1.000 | 1 năm đầu |
| D2 | 10.000 | 3 năm |
| D2b | 20.000 | 6 năm (mốc chính trên máy thật) |
| D3 | 50.000 | ~15 năm (giới hạn trên, để thấy xu hướng) |

- Đo theo nhiều mức $N$ để thấy **đường cong**: bản cũ tăng theo $N$ (×58 từ 1k lên 50k), bản mới gần như phẳng. Đây là bằng chứng mạnh hơn một con số đơn lẻ.
- Đo trên máy thật: Realme RMX3370 (Snapdragon 870, 8 GB, Android 13, màn 120 Hz).

---

# PHẦN C. TỪNG TỐI ƯU, TRƯỚC VÀ SAU

Mỗi mục trình bày theo cùng một khung: **Người dùng gặp gì → Nguyên nhân trong code cũ → Kiến thức nền → Code mới → Vì sao chọn cách này → Kết quả → Thầy dễ hỏi.**

## NHÓM 1. DÙNG APP NHIỀU NĂM VẪN NHANH

### C1. Truy vấn có giới hạn, chỉ mục và phân trang keyset (Paging 3)

**Người dùng gặp gì:** sau vài năm, mở lịch sử hoặc tìm kiếm phải chờ vài giây. Màn Tìm kiếm ở 50k giao dịch vẫn còn quay sau 7 giây.

**Nguyên nhân trong code cũ** (`TransactionRepositoryImpl.pageLegacy`):

```kotlin
// CŨ: lấy 50 dòng mà phải nạp toàn bộ bảng
val rows = transactionDao.listActive()                 // nạp TẤT CẢ giao dịch + ảnh vào RAM
val matching = rows.map { it.toDomain() }
    .filter { it.matches(filter) }                     // lọc bằng Kotlin: O(N)
    .filter { /* so con trỏ trang */ }
    .sortedWith(compareByDescending { it.occurred.epochMillis }
        .thenByDescending { it.id.value })            // sắp xếp: O(N log N)
val selected = matching.take(page.limit)               // cuối cùng chỉ giữ 50 dòng
```

Muốn hiện 50 dòng mà phải đọc 50.000 dòng, tạo 50.000 đối tượng, rồi sắp xếp cả 50.000 dòng. Thời gian $O(N \log N)$, bộ nhớ $O(N)$ (~37 MB heap ở 50k).

**Kiến thức nền:**
- SQLite lưu bảng và **chỉ mục (index)** dưới dạng **B-Tree**, nên tìm một khóa chỉ mất $O(\log N)$.
- Nếu chỉ mục **khớp thứ tự sắp xếp** (`occurred_at DESC, id DESC`) thì SQLite đi dọc chỉ mục và **dừng ngay khi đủ `LIMIT k`**, chi phí $O(\log N + k)$.
- **Phân trang OFFSET** (`LIMIT 50 OFFSET 2000`) vẫn phải duyệt bỏ 2.000 dòng đầu, càng cuộn sâu càng chậm. Ngoài ra, có bản ghi mới chèn lên đầu thì trang bị lệch (trùng hoặc sót dòng).
- **Phân trang keyset (cursor)** dùng khóa của dòng cuối trang trước làm điều kiện: `occurred_at < :t OR (occurred_at = :t AND id < :id)`. SQLite nhảy thẳng tới vị trí đó trên B-Tree, trang nào cũng $O(\log N + k)$.
- Lấy **`LIMIT k + 1`**: nếu nhận được k+1 dòng thì còn trang sau. Không cần chạy `COUNT(*)`.

**Code mới** (`TransactionPageQuery.kt`, `TransactionRepositoryImpl.pageSql`):

```kotlin
where += if (range != null) listOf("t.deleted_at IS NULL", "t.local_date_epoch_day BETWEEN ? AND ?")
         else listOf("+t.deleted_at IS NULL")          // dấu + : cấm SQLite dùng index deleted_at
page.before?.let { c ->
    where += "(t.occurred_at < ? OR (t.occurred_at = ? AND t.id < ?))"   // keyset
    args += listOf(c.epochMillis, c.epochMillis, c.id)
}
// ... ORDER BY t.occurred_at DESC, t.id DESC LIMIT (limit + 1)
```

Mẹo `+t.deleted_at`:
- Hầu hết các dòng có `deleted_at IS NULL`, nên chỉ mục trên cột này gần như không lọc bớt được gì (độ chọn lọc thấp).
- Khi chưa chạy `ANALYZE`, SQLite có thể chọn nhầm chỉ mục này rồi phải sắp xếp tạm cả bảng (`USE TEMP B-TREE FOR ORDER BY`).
- Thêm dấu `+` trước tên cột thì SQLite không dùng chỉ mục trên cột đó nữa, mà đi theo chỉ mục `(occurred_at, id)` đúng thứ tự cần.

Màn Tìm kiếm dùng `TransactionPagingSource` tự viết theo keyset, trên **Paging 3**: tải từng trang 50 dòng khi cuộn tới, không giới hạn số kết quả.

**Vì sao chọn cách này:**
- Đây là cách duy nhất làm thời gian **không tăng theo số năm**.
- Không chọn `PagingSource` mặc định của Room, vì nó dùng `OFFSET`.
- Không chọn "cache toàn bộ vào RAM", vì tốn bộ nhớ $O(N)$ và vẫn chậm lần đầu.

**Kết quả (máy thật, 50k):** mở lịch sử **4.981 → 34 ms (−99,3%)**. Từ 1k lên 50k, bản cũ chậm đi ×58, bản mới gần như phẳng (21–34 ms). Paging keyset giữ phẳng từ trang 1 đến trang 40. `PageParityTest` chứng minh kết quả trùng bản cũ.

**Thầy dễ hỏi:**
- *"Keyset khác OFFSET thế nào?"* OFFSET duyệt bỏ các dòng trước nên chậm dần và lệch trang khi có dữ liệu mới. Keyset nhảy thẳng bằng khóa nên trang nào cũng nhanh như nhau.
- *"Làm sao biết SQLite dùng index?"* Xem `EXPLAIN QUERY PLAN` (mục C3).
- *"Tại sao không thêm index cho mọi cột?"* Mỗi index làm thao tác ghi chậm hơn và tốn đĩa. Chỉ thêm index phục vụ truy vấn thật.

### C2. Tìm kiếm toàn văn FTS4, hỗ trợ tiếng Việt không dấu

**Người dùng gặp gì:** tìm "ca phe" không ra "Cà phê", và tìm từ không có trong dữ liệu thì chờ lâu nhất.

**Nguyên nhân trong code cũ:**
- Ghi chú được so bằng `String.contains()` trên toàn bộ danh sách, tức quét $O(N)$.
- Dùng `LIKE '%từ%'` cũng không dùng được index, vì ký tự `%` ở đầu khiến B-Tree không biết bắt đầu từ đâu. Chi phí vẫn $O(N \cdot L)$, với $L$ là độ dài ghi chú.
- Từ không có trong dữ liệu là trường hợp xấu nhất: phải quét hết mới biết là không có.

**Kiến thức nền:**
- **Chỉ mục đảo (inverted index)** là cấu trúc của mọi công cụ tìm kiếm: mỗi **từ** trỏ tới danh sách các bản ghi chứa nó.
- Tra một từ mất $O(\log V + m)$, với $V$ là số từ trong từ điển và $m$ là số kết quả.
- SQLite có sẵn bảng ảo **FTS4** làm việc này. Truy vấn bằng `MATCH 'ca* phe*'`, trong đó dấu `*` nghĩa là khớp tiền tố.
- **Bộ tách từ mặc định của FTS4 không bỏ dấu tiếng Việt**, và `đ` không thành `d`. Vì vậy app phải tự chuẩn hóa văn bản trước.

**Code mới** (`SearchText.kt`):

```kotlin
fun normalize(text: String?): String {
    if (text.isNullOrBlank()) return ""
    val stripped = combiningMarks.replace(
        Normalizer.normalize(text.lowercase().replace('đ', 'd'), Normalizer.Form.NFD), "")
    return separators.replace(stripped, " ").trim()
}
fun matchQuery(query: String?) = normalize(query).split(' ').filter { it.isNotEmpty() }
    .takeIf { it.isNotEmpty() }?.joinToString(" ") { "$it*" }   // "ca phe" → "ca* phe*"
```

- **Unicode NFD** tách "ế" thành "e" và các **dấu tổ hợp** (combining marks) riêng. Xóa các dấu này đi là được chữ không dấu.
- Văn bản được chuẩn hóa ở **cả hai phía**: khi ghi vào bảng FTS (`transaction_search`) và khi người dùng gõ tìm. Ghi chú gốc có dấu vẫn giữ nguyên ở bảng chính để hiển thị.
- Bảng FTS được lập lại chỉ mục qua migration DB 1 → 2.

**Vì sao chọn cách này:**
- FTS4 có sẵn trong SQLite của mọi máy Android, không cần thêm thư viện.
- Chuẩn hóa tự viết vì bộ tách từ mặc định không bỏ dấu, còn bộ tách từ `unicode61` dù bỏ được dấu nhưng vẫn không đổi `đ` thành `d`.
- Không chọn tìm trên máy chủ, vì app offline.

**Kết quả (máy thật, 50k):**
- Tìm từ không có: bản cũ **6.540 ms**, `LIKE` **91 ms**, FTS4 **31 ms**. Tức −99,5% so với bản cũ và −66% so với `LIKE`.
- Gõ không dấu tìm đúng bản ghi có dấu.

**Thầy dễ hỏi:**
- *"FTS4 có nhược điểm gì?"* Chỉ khớp theo **tiền tố của từ**: tìm "phe" ra "phê", nhưng tìm "hê" không ra "phê". Bảng FTS cũng tốn thêm dung lượng và phải đồng bộ mỗi khi sửa hoặc xóa giao dịch.
- *"Sao không dùng FTS5?"* SQLite đi kèm Android không bật sẵn FTS5 trên các phiên bản app hỗ trợ (minSdk 26), muốn dùng phải tự đóng gói SQLite riêng. FTS4 thì có sẵn ở mọi máy và Room hỗ trợ trực tiếp (`@Fts4`).

### C3. Truy vấn widget và bản đồ, bằng chứng `EXPLAIN QUERY PLAN`

**Người dùng gặp gì:** widget ngoài màn hình chính cập nhật chậm, ở 50k mất hơn 4–5 giây. Bản đồ chậm và tải lại liên tục.

**Nguyên nhân trong code cũ:**
- Muốn lấy **1 ảnh mới nhất** cho widget mà phải kết nối (join) và sắp xếp cả bảng ảnh. Nhánh dự phòng còn nạp giao dịch từ năm 1970.
- Gọi `listActive()` chỉ để tra tên danh mục.
- Bản đồ lấy khoảng ngày ±1 triệu năm, rồi lọc ảnh có tọa độ bằng Kotlin.

**Kiến thức nền:** dùng `EXPLAIN QUERY PLAN` để xem SQLite định chạy truy vấn thế nào.

| Kết quả EQP | Nghĩa |
|---|---|
| `SCAN t` | Quét cả bảng. Xấu khi bảng lớn |
| `SEARCH t USING INDEX ...` | Đi theo B-Tree. Tốt |
| `USE TEMP B-TREE FOR ORDER BY` | Phải dựng cây tạm để sắp xếp, tức đọc hết rồi mới sắp. Xấu |

- `CROSS JOIN` trong SQLite **cố định thứ tự kết bảng**: bảng bên trái là vòng lặp ngoài. Viết vậy để SQLite đi theo chỉ mục thời gian của bảng giao dịch trước, rồi mới tra ảnh.

**Code mới** (`Daos.kt`):
- `CROSS JOIN` + `+deleted_at` để đi theo chỉ mục `(occurred_at, id)` và dừng ở `LIMIT`.
- Truy vấn "kích hoạt" nhẹ `MAX(rowid)` để biết dữ liệu có đổi không, rồi mới lấy `LIMIT 1`.
- Bản đồ lọc `latitude IS NOT NULL` ngay trong SQL. Tên danh mục được cache qua `Flow` có `distinctUntilChanged()`.

| Truy vấn | Trước | Sau |
|---|---|---|
| Danh sách | `USING INDEX (deleted_at=?)` rồi `USE TEMP B-TREE FOR ORDER BY` | `SCAN t USING INDEX index_transactions_occurred_at_id`, **hết TEMP B-TREE** |
| Widget | Kết nối và sắp xếp cả bảng ảnh | `SEARCH t USING INDEX ... (occurred_at<?)`, dừng sớm |

**Kết quả (máy thật, 50k):** ảnh mới nhất cho widget **5.618 → 1,08 ms (−99,98%)**.

**Thí nghiệm N7 (kết quả âm có đo):**
- Nhóm thử đo xem có nên thêm một cột "ảnh đại diện tính sẵn" để khỏi phải chạy subquery hay không.
- Subquery chỉ tốn thêm **1,25–4,00 ms ở 50k**, nên nhóm **không** làm.
- Làm cột tính sẵn sẽ phải viết migration và tốn công giữ dữ liệu đồng bộ mỗi khi sửa ảnh, mà lợi chẳng đáng.

**Thầy dễ hỏi:** *"Sao không làm cột tính sẵn cho nhanh?"* Đã đo: lợi tối đa chỉ vài ms. Thêm cột là thêm migration và nguy cơ dữ liệu lệch khi sửa ảnh, nên không đáng.

### C4. Tính tổng lịch tháng bằng SQL và chặn phát lại thừa (`distinctUntilChanged`)

**Người dùng gặp gì:** lưu một giao dịch xong, cả lịch, widget, bản đồ, thống kê đều tính lại, kể cả khi giao dịch vừa lưu thuộc tháng khác tháng đang xem.

**Nguyên nhân trong code cũ:**
- Lịch tháng nạp toàn bộ giao dịch kèm ảnh của tháng rồi cộng tổng bằng vòng lặp Kotlin.
- **Room theo dõi thay đổi theo BẢNG, không theo DÒNG.** Bất kỳ lệnh `INSERT/UPDATE/DELETE` nào vào bảng `transactions` cũng làm **mọi** `Flow` đang quan sát bảng đó chạy lại.
- Truy vấn chạy lại thì ra **cùng kết quả**, nhưng vẫn phát (emit) tiếp xuống ViewModel, rồi xuống UI vẽ lại.
- Đây đúng là lỗi app Cashew gặp: issue #1090 ghi nhận 62 stream chạy lại sau mỗi lần ghi.

**Kiến thức nền:**
- `Flow` là luồng dữ liệu phản ứng: dữ liệu đổi thì giá trị mới chảy xuống.
- `distinctUntilChanged()` bỏ qua giá trị **bằng** giá trị trước đó, so bằng `equals()`, nên dữ liệu phải là `data class`.
- Đẩy phép tổng xuống SQL (`SUM`, `COUNT`, `GROUP BY`) thì DB chỉ trả vài chục dòng tổng, thay vì hàng trăm giao dịch kèm ảnh.

**Minh họa trước / sau:**

```kotlin
// CŨ (minh họa): nạp hết rồi cộng bằng Kotlin, phát lại sau mọi lần ghi
dao.observeMonth(start, end).map { txs -> txs.groupBy { it.day }.mapValues { it.value.sumOf { t -> t.amount } } }

// MỚI (minh họa): SQL tính tổng, chỉ phát khi kết quả thực sự khác
// SELECT local_date_epoch_day, SUM(CASE WHEN type='EXPENSE' THEN amount_minor END) ... GROUP BY local_date_epoch_day
dao.observeDayTotals(start, end).distinctUntilChanged()
```

**Kết quả:**
- Sau 1 lần ghi vào tháng khác, cả 4 luồng (lịch, widget, bản đồ, thống kê) giảm từ **1 xuống 0 lần phát thừa**. Ghi 5 lần vào tháng khác thì lịch phát lại **5 → 0** lần (đếm bằng `PerfCounters`).
- Thời gian tính lịch tháng giảm ít (−23,6% trên máy thật), vì lịch vốn đã giới hạn trong một tháng.

### C5. Tính ổn định của Compose (N4): kết quả âm có đo

**Kiến thức nền:**
- Compose vẽ lại (recompose) một hàm composable khi tham số đổi, và **bỏ qua (skip)** hàm đó nếu tham số không đổi.
- Từ **Kotlin 2.0.20**, chế độ **Strong Skipping** bật mặc định: mọi composable đều skip được. Tham số ổn định được so bằng `equals()`, tham số không ổn định được so bằng tham chiếu.

**Nhóm đã kiểm tra:**
- Compose Compiler Reports cho thấy **143/143 composable có tên đều đã skippable sẵn**.
- Vì vậy việc gắn `@Immutable` hàng loạt là **không cần thiết**. Đây là kết quả âm.
- Nhóm chỉ tinh gọn `HomeExperience.kt`:
  - truyền `selected: Boolean` cho từng ô lịch thay vì truyền ngày đang chọn, nên khi đổi ngày chỉ 2/42 ô phải vẽ lại;
  - bọc `remember` cho dữ liệu tính từ state;
  - truyền đúng trường cần thay vì cả `HomeState`.

**Thầy dễ hỏi:** *"Sao không gắn @Immutable cho chắc?"* Đã đo bằng Compiler Reports, mọi composable đều skippable sẵn. Gắn thêm vừa không nhanh hơn, vừa có thể sai, vì nếu đối tượng thật ra vẫn thay đổi bên trong thì `@Immutable` khiến Compose không vẽ lại khi cần.

## NHÓM 2. MỞ APP VÀ BẤM LƯU KHÔNG PHẢI CHỜ

### C6. R8: thu gọn và tối ưu mã

**Người dùng gặp gì:** mở app lần đầu trong ngày (khởi động lạnh) chậm.

**Nguyên nhân:**
- Mặc định AGP để `isMinifyEnabled = false` cho bản phát hành, nên **R8 không tự chạy**.
- App mang theo 4 file DEX (~54,9 MB, 214.614 tham chiếu method), gồm cả phần thư viện không dùng tới.
- Khi khởi động, ART (máy ảo của Android) phải nạp và **xác minh (verify)** nhiều lớp hơn.

**Kiến thức nền:** R8 phân tích bytecode bắt đầu từ các điểm vào (khai báo trong manifest và các luật `-keep`), rồi làm 4 việc:
1. **Bỏ code không bao giờ chạy tới** (tree shaking), kể cả code của thư viện bên thứ ba.
2. **Tối ưu**: chèn thân hàm nhỏ vào chỗ gọi (inline), bỏ nhánh chết.
3. **Đổi tên ngắn lại** (obfuscation).
4. **Bỏ tài nguyên thừa** (`isShrinkResources`).

Thư viện nào dùng **reflection** (Room, WorkManager, Glance) thì cần luật `-keep`, nếu không R8 sẽ xóa nhầm vì không thấy ai gọi trực tiếp.

**Code mới:** bật `isMinifyEnabled = true` và `isShrinkResources = true` trong `app/build.gradle.kts`, viết luật `-keep` tối giản, rồi test lại bản đã thu gọn.

**Kết quả (máy thật, 20k):**
- **TTFD −26%** (606 → 448 ms), **TTID −18%** (252 → 206 ms). Khoảng min–max không chồng nhau, nên đây là khác biệt thật.
- Số phụ: DEX 4 → **1** file, method 214.614 → 36.890, số lớp 39.124 → 8.098, APK −21,7%.

**Thầy dễ hỏi:**
- *"R8 chỉ giảm dung lượng thôi à?"* Không. Ít lớp hơn thì ART nạp và xác minh ít hơn, nên **mở app nhanh hơn**. Đo được −26% TTFD.
- *"Rủi ro của R8?"* Xóa nhầm code chạy bằng reflection, gây crash lúc chạy. Vì vậy phải viết luật `-keep` và test lại bản đã thu gọn.

### C7. Khởi tạo trì hoãn và Baseline Profile: hai kết quả âm có đo

**Khởi tạo trì hoãn (đợt 1):**
- Ý tưởng: đừng làm việc gì trong `Application.onCreate` mà chưa cần ngay.
- Nhóm chuyển `AndroidPortableBackup` sang `dagger.Lazy`: chỉ tạo đối tượng khi thật sự có một lần nhập dữ liệu bị dở.
- **Kết quả: không đổi đo được** (TTFD 448 → 452 ms, min–max trùng nhau). Lý do: khi không có lần nhập dở, việc này vốn gần như rỗng. Hai việc thật sự tốn ở mỗi lần mở app thì nằm chỗ khác, xem C10.

**Baseline Profile:**
- Là danh sách các method "nóng" (chạy nhiều khi khởi động và khi cuộn) đóng gói kèm APK. Khi cài, ART **biên dịch trước (AOT)** các method này, thay vì chạy thông dịch hoặc JIT lúc đầu.
- Nhóm sinh profile 23.614 dòng cho các hành trình: khởi động, cuộn Home, tìm kiếm, thống kê.
- **Trên máy ColorOS, profile không được áp dụng:** hệ thống giữ trạng thái `verify` (`reason=install-dm`) và chặn biên dịch thủ công. Đây là **hạn chế của ROM**, không phải kết luận rằng Baseline Profile vô dụng.

**Bài học:** ghi kết quả âm trung thực làm báo cáo đáng tin hơn. Thầy hỏi thì có số đo để trả lời, không phải đoán.

### C8. Đo độ trễ bấm Lưu theo quy mô dữ liệu (đợt 1)

- Lưu một giao dịch thì **thao tác ghi** gần như không đổi theo $N$ (5–13 ms).
- Thứ chậm dần là **phần tính lại sau khi ghi**: mọi `Flow` của Home và widget chạy lại (mục C4). Bản cũ mất **12.229 ms ở 50k** (12 giây!).
- Sau các tối ưu C1–C4, phần này còn **94 ms ở 50k (−99,2%)**, đạt mục tiêu ≤ 100 ms ở cả 4 mức dữ liệu.
- Ý nghĩa: **tối ưu phần đọc cũng làm thao tác ghi nhanh hơn**, vì app có tính phản ứng (reactive): ghi xong là các luồng đọc chạy lại.

### C9. Bấm Lưu không chờ widget (đợt 2, công tắc "Bấm Lưu")

**Người dùng gặp gì:** có đặt widget BillLocket ngoài màn hình chính thì bấm Lưu xong phải đợi một lúc mới sang màn chi tiết.

**Nguyên nhân trong code cũ** (`FinancialUseCases.kt`):

```kotlin
// CŨ (minh họa): use case chờ làm mới widget xong mới trả kết quả
val result = repository.create(command)
if (result is Outcome.Success) widget.requestRefresh()   // suspend: 4 widget updateAll() LẦN LƯỢT
evaluateBudgetThresholds()                               // budgetProgress chạy 2 lần + 3× COUNT(*)
return result                                            // lúc này Editor mới được chuyển màn
```

- Có 4 widget Glance, mỗi widget làm mới đều phải truy vấn DB và giải mã ảnh, và chúng chạy **tuần tự**.
- Kiểm tra ngân sách vẫn chạy kể cả khi tháng đó không đặt ngân sách nào.
- `promote()` băm SHA-256 file ảnh **lần thứ hai**, dù đã băm lúc chuẩn hóa.
- Phép đo S10 ở đợt 1 chỉ đo tầng repository nên **không thấy** phần chờ này. Đây là bài học: phải đo đúng hành trình người dùng, không chỉ đo một tầng.

**Kiến thức nền:**
- **Việc người dùng không cần thấy ngay thì không nên bắt người dùng chờ.** Widget ở màn hình chính, người dùng đang ở trong app nên không nhìn thấy nó.
- **CoroutineScope cấp ứng dụng** (`@ApplicationScope`): sống suốt đời tiến trình, không bị hủy khi người dùng rời màn hình. `viewModelScope` thì bị hủy khi màn đóng, nên không dùng được cho việc phải chạy xong sau khi rời màn.
- **`SupervisorJob`**: một tác vụ con lỗi không kéo theo các tác vụ con khác. **`CoroutineExceptionHandler`** ghi log lỗi thay vì để lỗi bị nuốt mất.
- **Debounce**: gom nhiều yêu cầu đến sát nhau thành một. Lưu 3 giao dịch liên tiếp thì chỉ làm mới widget một lần.

**Code mới** (`WidgetRefreshScheduler.kt`, minh họa):

```kotlin
class WidgetRefreshScheduler @Inject constructor(@ApplicationScope private val scope: CoroutineScope, ...) {
    fun request() {
        pending?.cancel()                          // gom các yêu cầu trong 300 ms
        pending = scope.launch {
            delay(300)
            if (running) { dirty = true; return@launch }   // đang chạy thì đánh dấu, chạy xong làm lại 1 lần
            widget.requestRefresh()                // chạy nền, Editor đã chuyển màn từ trước
        }
    }
}
```

- Tháng không có ngân sách thì thoát sớm, nhờ truy vấn `hasBudgetsInMonth` dùng index. Có ngân sách thì chỉ đọc 1 lần.
- `promote()` ở MỚI chỉ so kích thước file thay vì băm lại.
- Cơ chế "dirty" bảo đảm **không mất lần cập nhật cuối**: yêu cầu nào đến lúc đang làm mới thì sẽ được chạy lại thêm một lần nữa.

**Kết quả (máy thật, 2 widget):**
- Bấm Lưu → màn chi tiết **265 → 32 ms (−88%)**.
- Làm mới widget (123 ms) chuyển ra chạy nền sau khi đã chuyển màn.

**Thầy dễ hỏi:**
- *"Widget có bị cũ không?"* Không. Widget vẫn được cập nhật, chỉ là sau khoảng 0,3 s, khi người dùng đã sang màn khác. Thoát app ngay thì scope cấp ứng dụng vẫn chạy cho xong.
- *"Không có widget thì sao?"* Bản cũ cũng nhanh, vì không có widget nào để vẽ. Lợi ích tỷ lệ với số widget đang đặt.
- *"Bỏ băm SHA-256 có rủi ro không?"* Có, một chút: không phát hiện được file hỏng mà kích thước giữ nguyên. Rủi ro thấp vì file nằm trong thư mục riêng của app. Báo cáo đã ghi rõ ở phần hạn chế.

### C10. Khởi động lạnh: bỏ việc lặp lại ở mỗi lần mở (đợt 2, công tắc "Khởi động")

**Người dùng gặp gì:** không thấy rõ bằng mắt. Đây là việc thừa chạy ngầm ở **mọi** lần mở app.

**Nguyên nhân trong code cũ:**
- `DatabaseInitializer.onOpen` chạy lại **60 lệnh SQL** mỗi lần mở DB: 14 `CREATE TRIGGER IF NOT EXISTS` và 46 `INSERT OR IGNORE` cho tài khoản và danh mục mặc định. Các lệnh chạy rời rạc, không bọc transaction.
- `IF NOT EXISTS` và `OR IGNORE` làm kết quả đúng, nhưng SQLite vẫn phải chạy từng lệnh.
- WorkManager khởi tạo (mở DB riêng của nó, gọi JobScheduler) và lên lịch **đồng bộ trên luồng chính** trong `Application.onCreate`.

**Kiến thức nền:**
- **Việc chỉ cần làm một lần thì đánh dấu là đã làm**, các lần sau bỏ qua.
- **`PRAGMA application_id`** là một số nguyên trong header file SQLite, dành cho ứng dụng tự dùng. Room dùng `user_version` chứ không đụng tới số này.
- **Transaction**: gộp nhiều lệnh ghi vào một transaction thì SQLite chỉ ghi nhật ký và đồng bộ đĩa (fsync) một lần, nhanh hơn nhiều so với từng lệnh riêng lẻ.
- **Khởi tạo theo yêu cầu (on-demand initialization)**: thư viện chỉ được khởi tạo khi có người cần. Với WorkManager, làm bằng cách gỡ `WorkManagerInitializer` khỏi manifest và cài đặt `Configuration.Provider` trong Application.
- **Sau khung hình đầu**: dùng `Choreographer.postFrameCallback` sau `onActivityResumed` để chắc chắn việc phụ chạy sau khi người dùng đã thấy app.

**Code mới** (`DatabaseInitializer.kt`, minh họa):

```kotlin
override fun onOpen(db: SupportSQLiteDatabase) {
    if (PerfFlags.deferredStartup && isInitialized(db)) return      // 0 lệnh
    db.beginTransaction()
    try { installGuards(db); seedDefaults(db); stampMarker(db); db.setTransactionSuccessful() }
    finally { db.endTransaction() }
}
// isInitialized: đọc PRAGMA application_id == mã(revision, db.version)
//               + kiểm tra nhẹ: đủ 14 trigger, tài khoản và 45 danh mục mặc định
```

Dấu đánh dấu bị **xóa** sau khi nhập backup (`invalidateInitMarker`) và tự hết hiệu lực sau migration (vì `db.version` đổi). Khi đó các lệnh khởi tạo sẽ chạy lại trong một transaction.

**Kết quả (máy thật):**
- `db.onOpen` **24 ms / 60 lệnh → 1 ms / 0 lệnh**.
- WorkManager rời luồng chính.
- TTID không đổi (206 → 205 ms), TTFD giảm nhẹ 363 → 342 ms (−6%, các lượt đo còn chồng nhau).

**Thầy dễ hỏi:**
- *"Sao TTID không giảm?"* Phần bỏ đi chạy trên luồng nền lúc Home mở DB, hoặc chạy sau khung hình đầu, nên không nằm trên đường tới TTID. Bằng chứng chắc là `db.onOpen` giảm từ 60 lệnh về 0.
- *"Sau khi nhập backup thì sao?"* Dấu đánh dấu bị xóa trong cùng transaction nhập, nên lần mở sau sẽ khởi tạo lại.
- *"Sao đợt 1 trì hoãn sao lưu không ăn thua?"* Vì đó không phải nút cổ chai. Đợt 2 đo kỹ hơn và tìm ra hai việc thật sự lặp lại ở mỗi lần mở app.

## NHÓM 3. TRẢI NGHIỆM CHỤP HÓA ĐƠN

**Bối cảnh:** người dùng đứng ở quầy thu ngân, chụp liền nhiều hóa đơn, muốn app ghi đúng vị trí cửa hàng. Ba nguyên tắc rút ra từ các app tham khảo (Expensify, Zoho Expense, Adobe Scan, Google Camera):
1. Tách lúc chụp khỏi bước xử lý nặng.
2. Không khóa nút chụp bằng một vòng quay chung cho cả màn.
3. Không bắt người dùng chờ GPS.

Có **hai công tắc**:
- **"Chụp ảnh"**: nút chụp, xử lý ảnh, camera.
- **"Vị trí khi chụp"**: lấy và gắn vị trí. Lưu ý: "CŨ" của công tắc này là hành vi **trước cả đợt chụp 1**.

### C11. Sửa lỗi trước, tối ưu sau: phân biệt "bug fix" với "tối ưu"

**Lỗi:**
- Chạm ra ngoài hộp thoại hỏi "tự gắn vị trí?" khiến app lưu trạng thái TẮT **vĩnh viễn**.
- Màn chụp lại không có chỗ nào để bật lại, nên mọi ảnh sau đó đều "Chưa có vị trí".

**Sửa:**
- Chạm ra ngoài thì chỉ đóng hộp thoại.
- Thêm chip **"Vị trí bật/tắt"** ngay trên màn chụp.

**Vì sao phải tách riêng khỏi phần tối ưu:**
- Sửa lỗi làm app **đúng**, còn tối ưu làm app **nhanh hoặc nhẹ hơn**.
- Nếu tính "0% ảnh có vị trí → 100%" là thành quả tối ưu thì sẽ bị thầy bắt lỗi ngay. Báo cáo ghi rõ đây là sửa lỗi.
- Các sửa lỗi khác cũng không có công tắc, áp dụng cho cả hai chế độ:
  - đổi camera khi đang chụp dở làm mất ảnh;
  - `OutOfMemoryError` làm crash.

### C12. Pipeline chụp không chặn: mở nút ở `onCaptureStarted` (case 1)

**Người dùng gặp gì:** bấm chụp xong, nút quay vòng khoảng 1,3–1,4 s mới chụp được tấm tiếp. Bấm nhanh thì nhiều lần bị nuốt.

**Kiến thức nền:**
- **Shutter lag**: từ lúc chạm nút đến lúc cảm biến chốt khung hình (phụ thuộc lấy nét và đo sáng của phần cứng). CameraX báo mốc này qua callback `onCaptureStarted()`.
- **Shot-to-shot latency**: từ lúc chụp tấm này đến lúc chụp được tấm tiếp. Người chụp liền nhiều tấm cảm nhận chỉ số này.
- **Giao diện lạc quan (optimistic UI)**: cho người dùng thấy thao tác đã được nhận ngay, phần việc còn lại làm ở nền, với một chỉ báo nhỏ gắn trên từng phần tử (ô chờ có vòng quay) thay vì khóa cả màn hình.
- **Mutex**: khóa bảo đảm **mỗi lúc chỉ xử lý một ảnh**. Nếu xử lý 5 ảnh 16 MP song song, RAM tăng gấp 5 và có thể bị OOM.

**Code cũ:** khóa nút (`isProcessing = true`) từ lúc bấm, qua lúc CameraX ghi file, qua lúc chuẩn hóa ảnh xong, rồi mới mở.

**Code mới** (`CaptureViewModel.kt`, rút gọn):

```kotlin
// Cảm biến đã chốt khung (onCaptureStarted) → mở nút ngay, thêm 1 ô chờ
private fun releaseShutter(staged: StagedMedia) {
    if (!releasedShutters.add(staged.imageId.value)) return
    _state.update { it.copy(isProcessing = false, pendingImageCount = it.pendingImageCount + 1) }
}
// File chụp xong → chuẩn hóa ở nền, tuần tự từng ảnh
private fun normalizeInBackground(staged: StagedMedia, attach: Boolean) = viewModelScope.launch {
    try { normalizeMutex.withLock { normalizeAndAddNow(staged, attach) } }
    finally { _state.update { it.copy(pendingImageCount = (it.pendingImageCount - 1).coerceAtLeast(0)) } }
}
```

- Bấm "Tiếp tục" thì chỉ chờ khi còn ảnh đang xử lý. Nút "Tiếp tục" có vòng xoay nhỏ trong lúc đó.
- Đợt 2 thêm: ô chờ đặt **cuối** dải ảnh và dải tự cuộn tới ô mới nhất (trước đây ảnh mới bị khuất ở mép).

**Vì sao không bật chế độ Zero Shutter Lag (ZSL)?**
- ZSL giữ sẵn vài khung hình trong bộ đệm để giảm shutter lag.
- Nhưng muốn đổi chế độ chụp thì CameraX phải bind lại camera (ngược với case 6), API còn thử nghiệm (`@ExperimentalZeroShutterLag`), và bộ đệm tốn thêm RAM.
- Phần ~455 ms còn lại là thời gian phần cứng lấy nét và đo sáng.

**Kết quả (máy thật):**
- Đợt 1: chụp → sẵn sàng **1.300 → 455 ms (−65%)**.
- Đợt 2, chụp liền 10 ảnh:
  - bấm xong 10 ảnh **15,6 → 6,1 s (−61%)**;
  - xử lý xong cả 10 ảnh **15,6 → 6,7 s (−57%)**, đo cùng mốc để so công bằng;
  - lần bấm bị bỏ qua **40 → 10**.

**Thầy dễ hỏi:**
- *"Ảnh chưa xử lý xong mà người dùng bấm Tiếp tục thì sao?"* Nút Tiếp tục chờ đến khi hết ảnh chờ, có vòng xoay báo đang chờ. Hủy bản nháp thì app hủy các tác vụ nền và xóa file tạm.
- *"Sao không xử lý song song cho nhanh?"* Ảnh 16 MP giải mã ra ~60 MB. Chạy song song nhiều ảnh dễ hết RAM. Mutex giữ mỗi lúc một ảnh, đổi lại bộ nhớ ổn định.

### C13. Giải mã ảnh đúng kích thước: `ImageDecoder.setTargetSize` (B2 + B3)

**Nguyên nhân trong code cũ:**
- Giải mã **nguyên ảnh 16 MP** (~60,75 MiB).
- Xoay theo EXIF, tạo ra **bản sao thứ hai** cùng kích thước.
- Rồi mới thu nhỏ về cạnh 2560 px.
- Đỉnh bộ nhớ vì vậy rất cao.

**Kiến thức nền:** từ Android 9 (API 28), `ImageDecoder.setTargetSize(w, h)` giải mã **thẳng ra kích thước đích trong một bước**. Bộ giải mã JPEG có thể bỏ bớt dữ liệu ngay lúc đọc, nên không bao giờ phải tạo Bitmap lớn.

**Minh họa:**

```kotlin
// CŨ: decode nguyên ảnh → xoay (bản sao 2) → thu nhỏ
val full = BitmapFactory.decodeFile(path)                 // ~60 MB
val rotated = rotate(full, exif); val out = scale(rotated, 2560)

// MỚI: decode thẳng gần kích thước đích → (xoay trên ảnh nhỏ)
val bmp = ImageDecoder.decodeBitmap(source) { decoder, info, _ -> decoder.setTargetSize(w, h) }
```

Máy Android 8 (API 26–27) vẫn dùng `BitmapFactory` với `inSampleSize` để dự phòng.

**Kết quả:**
- Đợt 1: thời gian chuẩn hóa **−31%**, đỉnh native heap **+96 → +76 MB (−21%)**.
- Mức giảm RAM thấp hơn lý thuyết vì phép đo gồm cả các vùng đệm khác ngoài Bitmap.

### C14. Chụp đúng độ phân giải cần dùng: `ResolutionSelector` (case 1, đợt 2)

**Nguyên nhân:**
- Camera chụp ảnh 4608 × 3456 (16 MP).
- App cắt ảnh thành **khung vuông 1:1** rồi thu nhỏ về **2560 × 2560** để lưu. Nghĩa là phần lớn số điểm ảnh chụp ra bị bỏ đi.

**Kỹ thuật:**
- `ResolutionSelector` của CameraX cho phép chọn kích thước ảnh chụp.
- Bộ lọc chọn kích thước **ít điểm ảnh nhất mà cạnh ngắn vẫn ≥ 2560 px**. Phải xét cạnh ngắn vì ảnh bị cắt vuông theo cạnh ngắn.
- Tắt thêm use case `IMAGE_ANALYSIS` không dùng tới.

**Bài học khi đo thật:**
- Bản đầu chọn khổ 2592 × 1944. Sau khi cắt vuông, ảnh còn **1944 × 1944, nhỏ hơn ảnh lưu 2560 px**. Tức là **giảm chất lượng ảnh**.
- Unit test không bắt được lỗi này, **chỉ đo trên máy thật mới thấy**.
- Đã sửa: giờ ảnh tạm khoảng 2592², ảnh lưu vẫn **2560 × 2560**.

**Kết quả:**
- Đỉnh RAM khi xử lý một ảnh **+96 → +56 MB (−42%)**.
- Thời gian xử lý **455 → 248 ms (−45%)**.
- File chụp tạm 2,3 → 1,3 MB.

**Nguyên tắc rút ra:** giảm kích thước dữ liệu **ngay từ nguồn** (lúc chụp) luôn rẻ hơn là tạo dữ liệu lớn rồi mới thu nhỏ.

### C15. Bind camera một lần: khóa (key) của `DisposableEffect` (case 6)

**Kiến thức nền:** trong Compose, `DisposableEffect(key1, key2, ...)` chạy khối lệnh khi màn hình xuất hiện và dọn dẹp (`onDispose`) khi rời đi. Ngoài ra, **mỗi khi một key thay đổi giá trị**, Compose cũng dọn dẹp rồi chạy lại toàn bộ khối lệnh.

**Code cũ:**

```kotlin
DisposableEffect(controller, lifecycleOwner, state.permission, isInitiallyGranted) {
    val hasPermission = state.permission == GRANTED || (state.permission == UNKNOWN && isInitiallyGranted)
    if (hasPermission) controller.bindToLifecycle(lifecycleOwner)
    onDispose { controller.unbind() }
}
```

- Khung hình 1: quyền là `UNKNOWN` nhưng đã cấp từ trước, nên app **bind camera**.
- Khung hình 2: state đổi thành `GRANTED`. Key `state.permission` đổi giá trị, nên Compose gọi **`unbind()` rồi bind lại lần nữa**.
- Kết quả là một phiên camera được tạo ra rồi bị hủy ngay, hoàn toàn thừa.

**Code mới:** key theo giá trị Boolean `hasCameraPermission`. Cả hai khung hình giá trị này đều là `true`, nên khối lệnh không chạy lại.

**Kết quả:**
- Số lần bind **2 → 1**.
- Thời gian mở màn chụp chỉ **695 → 668 ms (−4%)**, khoảng min–max chồng nhau.
- Phải nói đúng: lợi ích là **bỏ một phiên camera thừa**, không phải "mở nhanh hơn".

**Bài học Compose:** **key của effect phải là thứ thật sự quyết định hành vi**, càng hẹp càng tốt. Đây cùng tinh thần với "truyền tham số hẹp" ở C5.

### C16. Vị trí khi chụp (case 2–5)

Bốn tình huống thật, cùng một vùng code: `LocationRace.kt`, `AndroidDeviceLocationPort`, phần vị trí trong `CaptureViewModel`.

**Kiến thức nền về định vị Android:**
- Có nhiều nguồn vị trí:
  - **GPS**: chính xác vài mét, nhưng **trong nhà thường không bắt được vệ tinh**;
  - **network**: dựa vào Wi-Fi và trạm phát sóng, nhanh nhưng sai số hàng chục đến hàng trăm mét;
  - **fused**: hệ thống tự kết hợp các nguồn.
- Mỗi kết quả vị trí (gọi là **fix**) có **độ chính xác** (accuracy, tính bằng mét) và **thời điểm đo**. Đánh giá một fix phải xét **cả hai** yếu tố. Đây là heuristic `isBetterLocation` trong tài liệu "Location strategies" của Android.
- Giữ GPS bật lâu thì **hao pin**. Có fix đủ tốt rồi thì phải gỡ listener ngay.
- Từ Android 12, người dùng có thể chỉ cấp quyền **"vị trí gần đúng"** (`ACCESS_COARSE_LOCATION`, sai số khoảng 2 km).

#### Case 2. Trong nhà, GPS yếu: "chờ tất cả" → "đua, ai đủ tốt thì dừng"

```kotlin
// CŨ: hỏi 3 nguồn song song nhưng CHỜ CẢ 3 → luôn mất trọn 12 s vì GPS không trả
val fixes = providers.map { p -> async { withTimeoutOrNull(12_000) { requestFresh(p) } } }.awaitAll()

// MỚI: raceForFix — fix ≤ 50 m thì trả ngay; fix kém hơn thì chờ thêm tối đa 1,5 s xem có fix tốt hơn;
// trả xong là hủy các nguồn còn lại (gỡ listener → GPS tắt)
val fix = raceForFix(sources, accuracyOf = { it.accuracy }, timeoutMillis = 10_000)
```

- Kỹ thuật: dùng `Channel` nhận kết quả từ từng nguồn ngay khi có, rồi `cancelChildren()` để hủy các nguồn còn lại.
- Hạn lấy vị trí là 10 s, ngắn hơn hạn chờ 15 s của ViewModel. Bản cũ để cả hai cùng 12 s nên hay mất luôn kết quả vừa về.
- **Kết quả:** từ lúc chụp đến khi ảnh có vị trí **11,5 s → 0,65 s (−94%)**.
- **Điều kiện xảy ra:** máy không có sẵn fix đủ tốt (≤ 100 m, dưới 10 phút). Nếu có sẵn thì cả hai bản đều lấy ngay.

#### Case 3. Đổi chỗ đột ngột: ưu tiên fix mới, kiểm chứng rồi tự sửa

- **CŨ:** bộ nhớ đệm chọn fix **chính xác nhất**, bất kể đã cũ bao lâu (tới 10 phút). Chụp ở quán B mà ảnh lại ghim tọa độ quán A, lệch 7,9 km.
- **MỚI:**
  - chọn theo **độ mới trước**;
  - tuổi của fix tính theo lúc máy đo thật, không phải lúc app nhận được;
  - ảnh nào được gắn tạm một fix đã cũ hơn 5 s thì **kiểm chứng** bằng một fix lấy từ lúc bấm chụp; lệch nhiều thì **tự sửa** và hiện "Đã cập nhật vị trí".
- **Chống sửa nhầm:** chỉ sửa khi lệch hơn `max(100 m, tổng sai số của hai fix)` **và** fix mới không kém hơn rõ rệt. Nhờ vậy người đứng yên không bị kéo sang một fix mạng sai số ±400 m.
- **Bài học khi đo thật:** bản đầu vẫn sai, vì ảnh chụp sau dùng lại kết quả kiểm chứng của ảnh chụp trước (kết quả từ lúc còn ở quán A). Sửa lại: kết quả kiểm chứng chỉ được dùng chung cho các ảnh chụp **trước** khi lần kiểm chứng đó bắt đầu.
- **Kết quả:** ảnh 2 gắn đúng chỗ **0/2 → 2/2**, tự sửa sau khoảng 0,7 s. Đo bằng vị trí giả lập qua adb test provider.

#### Case 4. Chỉ cấp quyền "vị trí gần đúng"

- **CŨ:** app vẫn gọi `GPS_PROVIDER` khi thiếu quyền chính xác. Android ném `SecurityException`, coroutine scope bị hủy kéo theo luôn hai nguồn fused và network. Thêm nữa, ngưỡng 500 m loại bỏ mọi fix gần đúng (~2 km). Kết quả: **0% ảnh có vị trí**.
- **MỚI:**
  - thiếu `ACCESS_FINE_LOCATION` thì bỏ GPS;
  - nhận fix có sai số tới 3.000 m;
  - lưu sai số vào cột `accuracy_meters`;
  - hiện **"Vị trí ước tính (±2 km)"** để người dùng biết vị trí không chính xác;
  - lỗi quyền thì không thử lại vô ích.
- **Kết quả:** **0/3 → 3/3** ảnh có vị trí.
- **Nguyên tắc:** tôn trọng lựa chọn quyền riêng tư của người dùng, và **trung thực về độ chính xác** trên giao diện.

#### Case 5. Tắt định vị, chụp, rồi bật lại

- **CŨ:** lỗi lần đầu bị nhớ trong 30 s, và không có cơ chế gắn bù, nên **0/2** ảnh có vị trí.
- **Đợt 1** đã thêm cơ chế thử lại 8 lần, mỗi lần cách 3 s, nhưng phải mất 25,7–27,8 s mới gắn bù được.
- **Đợt 2:** khi còn ảnh đang chờ vị trí, app **lắng nghe sự kiện hệ thống** `PROVIDERS_CHANGED_ACTION` / `MODE_CHANGED_ACTION` (BroadcastReceiver). Người dùng bật định vị là app lấy fix và gắn bù ngay.
  - Ảnh hiện "Chưa có vị trí · Chạm để thử lại".
  - App vẫn chờ ở nền tối đa 10 phút trong lúc còn ở màn chụp.
  - Quay lại app thì kiểm tra lại quyền.
- **Kết quả:** **0/2 → 2/2**, gắn bù khoảng **1,9 s sau khi bật** định vị.
- **Nguyên tắc:** **lắng nghe sự kiện** thay vì **hỏi liên tục (polling)**: vừa nhanh hơn vừa đỡ tốn pin.

**Thầy dễ hỏi:**
- *"Giả lập vị trí có hợp lệ không?"* Có. Giả lập đo **logic chọn và sửa vị trí** một cách lặp lại được. Không ai có thể chạy 8 km giữa hai lần chụp trong lớp học. Báo cáo ghi rõ: không đo chất lượng sóng thật.
- *"Sao giữ fix theo phiên 45 s?"* Đủ cho một loạt hóa đơn ở cùng một quầy. Đi sang quán khác thường mất hơn 45 s, và ngoài ra mọi fix cũ hơn 5 s đều được kiểm chứng lại.

### C17. Ghép lại: luồng chụp hiện nay

```
Mở màn chụp ── bind camera 1 lần ── bắt đầu lấy vị trí sẵn (nếu chip "Vị trí bật")
Bấm chụp ──► onCaptureStarted ──► MỞ NÚT NGAY, thêm ô chờ (người dùng chụp tiếp được)
          └► CameraX ghi file (độ phân giải vừa đủ) ──► hàng đợi Mutex: giải mã đúng kích thước,
             xoay, nén JPEG 2560² ──► ảnh hiện trên dải, ô chờ biến mất
Vị trí:   có fix mới (≤ 5 s) → gắn luôn
          fix cũ hơn → gắn tạm + kiểm chứng → lệch nhiều thì tự sửa
          chưa có → "Đang lấy vị trí", đua nguồn ở nền / chờ sự kiện bật định vị → gắn bù
Tiếp tục ──► chờ hết ô chờ ──► lưu bản nháp (tọa độ = 2 số lat/lng) ──► Editor
```

Màn **Bản đồ** **không** xử lý gì lúc chụp. Khi mở bản đồ, app mới truy vấn các ảnh có tọa độ để vẽ ghim, và tra tên địa chỉ.

---

# PHẦN D. BÀI HỌC, CẠM BẪY VÀ CÁCH TRẢ LỜI

## D1. Bài học về phương pháp

1. **Đo trước khi sửa.** Đợt 1 trì hoãn sao lưu mà không giảm được gì. Đo kỹ hơn mới thấy nút cổ chai thật nằm ở 60 lệnh SQL và WorkManager.
2. **Đo đúng hành trình người dùng.** S10 chỉ đo tầng repository nên không thấy cảnh phải chờ widget. Phải đo từ lúc bấm Lưu đến lúc chuyển màn.
3. **So hai chế độ trong cùng điều kiện.** Đó là lý do có công tắc CŨ/MỚI trên một APK. Ví dụ: cùng một case chụp, đo hôm có ánh sáng khác cho số khác (1.300 → 1.431 ms ở bản CŨ). Vì vậy chỉ so hai chế độ được đo liên tiếp.
4. **Đo cùng mốc.** "Bấm xong 10 ảnh" của bản MỚI chưa tính phần xử lý nền. Muốn công bằng thì phải thêm số "xử lý xong cả 10 ảnh" cho cả hai chế độ.
5. **Đo trên máy thật** bắt được những lỗi unit test không thấy: ảnh còn 1944 px, case đổi chỗ vẫn gắn sai, script bấm trượt nút.
6. **Ghi kết quả âm và kết quả nhỏ.** Ví dụ: N7, N4, Baseline Profile trên ColorOS, mở camera chỉ −4%, TTID khởi động không đổi. Nói đúng mức thì đáng tin hơn thổi phồng.
7. **Review chéo.** Một người (hoặc agent) khác đọc code tìm ra 4 lỗi mức trung bình. Ví dụ: chế độ giải mã ảnh tiết kiệm RAM có thể làm ảnh hóa đơn bị vệt màu, nên đã bỏ.

## D2. Cạm bẫy khi đo

| Cạm bẫy | Ví dụ trong project | Cách tránh |
|---|---|---|
| Cache làm số đẹp giả | Case 2: máy còn sẵn fix ≤ 100 m nên cả hai bản đều lấy được vị trí trong 3 ms | Loại lượt đo bị cache, ghi rõ điều kiện đo |
| Cài lại APK làm khác trạng thái | ROM biên dịch lại code, mất profile | Một APK, gạt công tắc |
| Emulator khác máy thật | GPU giả lập, CPU máy tính | Emulator chỉ để xem xu hướng |
| Lượt đầu chạy khác các lượt sau | Khởi động MỚI lượt 1 vẫn chạy 60 lệnh để đặt dấu đánh dấu | Bỏ lượt đầu, đo lặp nhiều lần |
| Trạng thái do lần đo trước để lại | Công tắc `page()` còn ở CŨ khi đo case vị trí | Ghim mọi công tắc trong script, khôi phục khi xong |
| Dữ liệu ảnh hưởng | Bấm Lưu phụ thuộc số widget và số giao dịch | Ghi rõ đo với 2 widget, ~50k giao dịch |
| Mẫu ít | n = 2–3 ở một số case | Nêu ở phần hạn chế |

## D3. Câu trả lời mẫu khi đi vấn đáp

- **"Tối ưu của nhóm khác gì làm lại project cũ?"** Nhóm đo theo quy mô dữ liệu 1k–50k. Có bằng chứng `EXPLAIN QUERY PLAN`, có công tắc CŨ/MỚI trên cùng APK, có số đo trên máy thật, và ghi cả kết quả âm.
- **"Cái nào đóng góp nhiều nhất?"**
  - Về dữ liệu: đẩy việc xuống SQL dùng chỉ mục cùng keyset, từ $O(N \log N)$ xuống $O(\log N + k)$. Bản cũ chậm ×58 khi tăng 1k → 50k, bản mới gần như phẳng.
  - Về trải nghiệm: không bắt người dùng chờ, gồm mở nút chụp sớm, chuẩn hóa ảnh ở nền, làm mới widget ở nền, đua nguồn vị trí.
- **"Sao biết tối ưu không làm sai kết quả?"** Có test tương đương (`PageParityTest`, `CalendarFlowTest`, `FlowEmissionTest`). Unit test chạy cho cả hai chế độ, toàn bộ 367 test pass.
- **"Hạn chế?"**
  - Đo trên một máy, số lượt ít;
  - adb bấm thay người;
  - vị trí giả lập ở case 3–4;
  - Macrobenchmark không chạy được trên ColorOS nên không có số frame trên máy thật;
  - chưa tối ưu bản đồ và backup.

---

# PHỤ LỤC

## P1. Bảng tổng kết

| # | Tối ưu | Kỹ thuật cốt lõi | Nguyên tắc | Kết quả chính (máy thật) |
|---|---|---|---|---|
| C1 | Lịch sử, danh sách | SQL `WHERE/ORDER BY/LIMIT k+1`, index, keyset, Paging 3 | Làm ít, làm ở DB, dừng sớm | 4.981 → 34 ms ở 50k |
| C2 | Tìm kiếm | FTS4, chuẩn hóa NFD + `đ→d`, `MATCH` tiền tố | Chỉ mục đảo | 6.540 → 31 ms |
| C3 | Widget, bản đồ | `CROSS JOIN`, `+deleted_at`, `MAX(rowid)`, EQP | Đi đúng index | 5.618 → 1,08 ms |
| C4 | Lịch tháng, phát lại | `SUM/GROUP BY`, `distinctUntilChanged` | Không làm lại việc vô ích | Phát thừa 1 → 0 |
| C5 | Compose | Strong Skipping, tham số hẹp, `remember` | Đo trước khi gắn chú thích | 143/143 skippable (kết quả âm) |
| C6 | Khởi động | R8 + thu gọn tài nguyên | Bỏ code thừa | TTFD −26% |
| C7 | Khởi động | `dagger.Lazy`, Baseline Profile | — | Không đổi đo được (kết quả âm) |
| C8 | Lưu theo N | Tác dụng phụ của C1–C4 | Đọc nhanh thì ghi cũng nhanh | 12.229 → 94 ms ở 50k |
| C9 | Bấm Lưu | Scope cấp ứng dụng, debounce, thoát sớm | Không bắt người dùng chờ | 265 → 32 ms |
| C10 | Khởi động | `PRAGMA application_id`, transaction, WorkManager on-demand, sau khung hình đầu | Làm một lần, rời luồng chính | 60 → 0 lệnh SQL |
| C11 | Hộp thoại vị trí | Sửa lỗi | Tách lỗi khỏi tối ưu | Gắn vị trí lại được |
| C12 | Chụp liền | `onCaptureStarted`, Mutex, optimistic UI | Không chặn người dùng | 10 ảnh 15,6 → 6,1 s |
| C13 | RAM ảnh | `ImageDecoder.setTargetSize` | Giải mã đúng kích thước | Đỉnh RAM −21% (đợt 1) |
| C14 | RAM ảnh | `ResolutionSelector` cạnh ngắn ≥ 2560 | Giảm dữ liệu từ nguồn | +96 → +56 MB |
| C15 | Mở camera | Key Boolean cho `DisposableEffect` | Key hẹp | Bind 2 → 1 |
| C16 | Vị trí | Đua nguồn, ưu tiên fix mới + kiểm chứng, quyền gần đúng, lắng nghe sự kiện | Dừng sớm, trung thực về sai số, không polling | 11,5 → 0,65 s; 0/2 → 2/2; 0/3 → 3/3; 0/2 → 2/2 |

## P2. Thuật ngữ

| Thuật ngữ | Giải thích ngắn |
|---|---|
| ANR | App không phản hồi 5 s trên luồng chính |
| AOT / JIT | Biên dịch trước khi chạy / biên dịch trong lúc chạy |
| B-Tree | Cấu trúc cây SQLite dùng cho bảng và chỉ mục, tìm mất $O(\log N)$ |
| Baseline Profile | Danh sách method nóng để ART biên dịch trước lúc cài |
| Debounce | Gom nhiều yêu cầu sát nhau thành một |
| EQP | `EXPLAIN QUERY PLAN`: xem SQLite chạy truy vấn thế nào |
| Feature flag | Cờ chọn đường code lúc chạy |
| Fix (vị trí) | Một kết quả vị trí, gồm tọa độ, sai số và thời điểm đo |
| FTS4 | Bảng tìm kiếm toàn văn của SQLite (chỉ mục đảo) |
| GC | Bộ thu gom rác của Java heap |
| Jank | Khung hình vẽ không kịp, người dùng thấy giật |
| Keyset pagination | Phân trang bằng khóa của dòng cuối trang trước |
| Mutex | Khóa bảo đảm mỗi lúc chỉ một tác vụ chạy đoạn code |
| Native heap | Bộ nhớ ngoài Java, nơi chứa điểm ảnh Bitmap |
| Optimistic UI | Hiện kết quả ngay, việc còn lại làm ở nền |
| P50 / P90 | Trung vị / phân vị 90 |
| PSS | Bộ nhớ thực của tiến trình (chia tỷ lệ phần dùng chung) |
| R8 | Công cụ thu gọn, tối ưu, đổi tên mã khi build |
| Recompose / Skip | Compose vẽ lại / bỏ qua một hàm UI |
| Shutter lag / shot-to-shot | Độ trễ chốt khung / độ trễ giữa hai lần chụp |
| Strong Skipping | Chế độ Compose (mặc định từ Kotlin 2.0.20) cho mọi hàm đều skip được |
| TTID / TTFD | Khung hình đầu / dữ liệu đầu hiện xong |
| Test provider | Nguồn vị trí giả lập qua adb để đo lặp lại được |

## P3. Đọc tiếp ở đâu

- Báo cáo đầy đủ: `docs/01-bao-cao/BAO-CAO.md`. Chương 2 là lý thuyết, Chương 3 là giải pháp, Chương 4 là số đo.
- Kịch bản demo: `docs/02-thuyet-trinh/KICH-BAN-DEMO.md`. Hỏi đáp: `HOI-DAP-VAN-DAP.md`.
- Phần mới của đợt 2 (để review): `docs/05-ban-giao/BAN-GIAO-DOT-2.md`.
- Dữ liệu đo và ghi chú trung thực: `docs/assets/perf/rmx3370-dot2/KET-QUA.md`.
- Tài liệu Android chính thức nên đọc:
  - App startup time;
  - Android vitals;
  - Room / SQLite performance;
  - Paging 3;
  - Compose performance (phases, stability);
  - CameraX configuration;
  - ImageDecoder;
  - Location strategies;
  - WorkManager custom initialization.
