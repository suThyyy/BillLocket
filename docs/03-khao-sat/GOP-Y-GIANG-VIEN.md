# Góp ý của giảng viên (buổi báo cáo 20/11/2026): Nhóm 2, Nhóm 8, Nhóm 3 và bài học cho BillLocket

**Nguồn:** "Biên bản chuẩn hóa – Buổi báo cáo môn Tối ưu phần mềm di động" (lập 03/12/2026), biên tập lại từ phụ đề tự động của bản ghi Teams "Cuộc họp-20261120_195452" (kênh General, lớp L03, khoảng 2 giờ). Giảng viên: **ThS. Lê Bá Cường**. Thứ tự báo cáo: Nhóm 2 → Nhóm 8 → Nhóm 3.

**Cách đọc:**

- Mốc `[hh:mm:ss]` lấy theo bản ghi gốc, dùng để mở lại video kiểm tra.
- Lời thầy được **diễn giải sát ý**, không phải trích nguyên văn từng chữ.
- Những chỗ biên bản đánh dấu **[?]** là phụ đề bị méo, chưa ai xác nhận. Gồm 8 điểm: tên app của Nhóm 2 và Nhóm 3, máy đo của Nhóm 2, hai cặp số demo bộ nhớ và tải ảnh của Nhóm 2, giới hạn heap 576 MB của Nhóm 8, và lớp giao tiếp module của Nhóm 3. **Không dùng các số [?] làm số liệu trích dẫn.**
- Không lưu bản chép lời vào repo.

---

## 0. Đọc nhanh

| Nhóm | Đề tài | Thầy đánh giá | Câu khiến nhóm bị trừ điểm |
| --- | --- | --- | --- |
| 2 | Tối ưu giao diện và đồ họa (React Native) | **Tốt.** "Tìm hiểu tương đối cụ thể, chi tiết", "thực nghiệm thể hiện khá rõ", "chuẩn bị khá tốt" | Thiếu bức tranh tổng thể; chỉ chạy app rồi đo một lần, chưa có bộ test, % và đồ thị; trình bày dài |
| 8 | Tối ưu bộ nhớ (thư viện ảnh Android) | **Kém nhất buổi.** "Sơ sài", "thầy đã nghe khoảng trên dưới chục lần", "giống project khóa trước" | Hai thành viên không trả lời được mình làm kỹ thuật nào, và **LRU hoạt động thế nào** |
| 3 | Giảm dung lượng APK và phân phối tính năng động | **Kém.** "Không có điểm nhấn", "phạm vi quá nhỏ", "lơ mơ" | Không nói được **giá trị** ("tôi là developer thì dùng được gì?"); không giải thích được **R8 cắt thư viện không có mã nguồn** bằng cách nào |

**Bài học quan trọng nhất cho BillLocket:** thầy chấm qua vấn đáp. Thầy **gọi đích danh từng thành viên**, hỏi **đào sâu từng tầng cho tới cơ chế**, và hỏi **"làm cái này để làm gì, em đóng góp gì so với công cụ có sẵn"**. Số liệu đẹp không cứu được nhóm nếu thành viên không nói được cơ chế.

---

## 1. Nhóm 2: Tối ưu hiệu năng giao diện và đồ họa

**Thành viên:** Nguyễn Đức Diện (trình bày lý thuyết), Nguyễn Văn Cường (demo), Chu Thị Vân Anh, Phạm Vân Anh.
**Ứng dụng:** app đặt đồ ăn "Delivery Food" [?] viết bằng React Native, đã bật New Architecture (Fabric, Hermes).
**Thời lượng:** lý thuyết 00:01 → 00:42 (khoảng 41 phút), demo 00:42 → 00:59 (khoảng 17 phút), **tổng khoảng 58 phút**.

### 1.1. Nhóm đã làm gì

**Năm vấn đề nêu ra:** giật khung hình khi cuộn và chuyển tab; RAM lên khoảng 550 MB vì ảnh giải mã ở độ phân giải gốc; GPU overdraw (gần như cả màn hình ngả đỏ); render lại dư thừa; tải ảnh chậm.

**Lý thuyết trình bày khá sâu:** pipeline dựng hình Android (VSync → measure → layout → draw → RenderThread/GPU); ba luồng của React Native (UI, Shadow, JS); pipeline Fabric (render → commit → mount, view flattening); kiến trúc cũ (Bridge) so với mới (JSI, Fabric, TurboModules); ngân sách khung hình $\Delta t = 1000/f$ (16,67 ms ở 60 Hz, 8,33 ms ở 120 Hz); công thức bộ nhớ bitmap $W \times H \times B$.

Nhóm có một nhận xét đáng giá: **kiến trúc mới không tự sửa** layout lồng nhau, overdraw, bitmap lớn hay render thừa, nên vẫn phải tối ưu ở tầng ứng dụng.

**Sáu kỹ thuật:**

| # | Kỹ thuật | Áp dụng cụ thể |
| --- | --- | --- |
| 1 | Layout và windowing | Bỏ view bọc ảnh trong `FoodCard`; `getItemLayout` theo chiều cao cố định; `initialNumToRender = 8`, `maxToRenderPerBatch = 8`, `windowSize = 5`; có nêu đánh đổi (vuốt cực nhanh vẫn thấy khoảng trắng) |
| 2 | Giảm GPU overdraw | Nền navigation trong suốt, bỏ nền window; mỗi màn chỉ một nền đặc ở container gốc; bỏ elevation ở Bottom Tab; thẻ món thay bóng đổ bằng viền mảnh |
| 3 | Image pipeline | `getOptimizedImageUrl` chèn tham số resize 220 × 220 vào URL Cloudinary, tức là **thu nhỏ ảnh ở CDN phía máy chủ** |
| 4 | Giảm render lại | `React.memo` kèm comparator, `useCallback`; tách `CartContext` thành State và Dispatch, giữ `useCart` để tương thích ngược |
| 5 | Cache và prefetch | expo-image `cachePolicy: "memory-disk"`; `Image.prefetch` banner trong `PromoSwiper` |
| 6 | Debounce tìm kiếm | Hook `useDebounce` 300 ms, `clearTimeout`, `AbortController` hủy request cũ |

**Kết quả trên slide** (đo trên Realme GT Neo 3T [?], Snapdragon 870, 120 Hz):

| Chỉ số | Trước | Sau | Giảm |
| --- | --- | --- | --- |
| Total PSS | ~545 MB | ~360 MB | 33,9% |
| Graphics | ~154 MB | ~90 MB | 41,7% |
| Native Heap | ~216 MB | ~153 MB | 29,3% |
| Ảnh tải khi cuộn hết danh sách | 20,3 MB | 4,1 MB | 79,8% |

**Demo:** dùng **hai bản build ở hai nhánh git** (trước và sau). Overdraw xem bằng mắt (hết đỏ); bộ nhớ đo bằng `dumpsys meminfo` sau khi cuộn hết danh sách; windowing xem bằng mắt (trước thì vuốt khựng khoảng 4 lần, sau thì lướt một mạch); render lại xem bằng highlight của React DevTools; debounce cho thấy cả lần gõ chỉ gửi một request.

### 1.2. Thầy hỏi và nhận xét

| Mốc | Thầy nói hoặc hỏi | Ý thầy muốn |
| --- | --- | --- |
| 00:42:37 | "Demo nhanh em nhé, tập trung vào nội dung chính." | Phần lý thuyết đã quá dài |
| 00:43:28 | "Phần demo này mình demo cho **những vấn đề gì**?" | Trước khi demo phải nói demo cái gì. Nhóm vào thẳng màn hình nên thầy không theo kịp |
| 00:48:54 → 00:49:00 | "Còn gì nữa không?" … "Em **trình bày hết một lượt** đi." | Không muốn hỏi từng phần, muốn nghe liền một mạch |
| 00:49:23 | "Mình đang dùng **tool gì** đấy?" | Phải nói tên công cụ đo trước khi đưa số |
| 00:59:27 | **Nhận xét chung:** nội dung tương đối cụ thể, chi tiết, khá đầy đủ; thực nghiệm khá rõ; chuẩn bị khá tốt | Đây là mức thầy coi là đạt |
| 00:59:27 (1) | **Cách trình bày:** trước khi vào chi tiết phải có slide khái quát. Cùng bài toán này trên các nền tảng khác nhau ra sao, có những kỹ thuật gì, nhóm tập trung vào kỹ thuật nào. "Vẽ khung cảnh chung, nhấn mạnh phần mình tô điểm trong bức tranh đó." Thầy nói áp dụng cho cả đồ án sau này | Người nghe phải thấy bối cảnh và **đóng góp** của nhóm |
| 00:59:27 (2) | **Thực nghiệm:** ngoài chạy app, phải đánh giá độ đo, cải thiện bao nhiêu phần trăm. "Phải có **bộ test**, chứ không phải chạy một lần rồi đo; nhỡ lần đó ra kết quả như vậy nhưng những lần khác thì không." Sau đó **vẽ đồ thị** mức giảm và tăng | Đo lặp, có thống kê, có đồ thị |
| 00:59:27 (3) | "Phần trình bày cố gắng gọn hơn một chút, như vừa rồi hơi dài, mất thời gian." | Gọn |

### 1.3. Ưu điểm

- Lý thuyết đi tới cơ chế (Choreographer, Fabric, cách đọc JS FPS và UI FPS), không chỉ liệt kê tên kỹ thuật.
- Mỗi kỹ thuật có đủ bốn bước: vấn đề, nguyên lý, áp dụng vào file nào, đánh đổi.
- Có lưu ý phương pháp đúng: so sánh trước và sau phải **cùng thiết bị, cùng loại build, cùng kịch bản**; FPS thấp chỉ là dấu hiệu, phải xem frame time.
- Đo trên **máy thật** 120 Hz, dùng công cụ chuẩn (`dumpsys meminfo`, React DevTools Profiler, Debug GPU Overdraw).
- Demo trực quan, mỗi kỹ thuật một cảnh trước và sau.

### 1.4. Nhược điểm

**Thầy đã nêu:** thiếu bức tranh tổng thể; đo một lần, không có bộ test, không có đồ thị; trình bày dài (khoảng 58 phút, thầy phải nhắc 3 lần).

**Nhóm BillLocket tự rút ra khi đọc biên bản:**

- **Vấn đề số 1 là giật khung hình nhưng không có số FPS hay jank** trong bảng kết quả. Bảng chỉ có bộ nhớ và dung lượng ảnh tải. Windowing, overdraw và render lại đều được chứng minh bằng mắt.
- **Số trên slide và số lúc demo lệch nhau:** ảnh tải 20,3 → 4,1 MB trên slide so với khoảng 22 → 3,4 MB lúc demo [?]; PSS ~545 → ~360 MB so với "khoảng 500 → 350 MB". Đây chính là điều thầy lo: mỗi lần chạy ra một số khác, nên một lần đo không đủ tin cậy.
- **Hai bản build ở hai nhánh git** nên không chắc mọi thứ khác đều giống nhau. Nhóm 8 làm tốt hơn ở điểm này (một app, hai chế độ).
- Phần lớn kỹ thuật là **cấu hình thư viện** (thuộc tính FlatList, `cachePolicy`, tham số URL Cloudinary). Resize ảnh làm ở CDN phía máy chủ, không phải trên máy.

---

## 2. Nhóm 8: Tối ưu tài nguyên và bộ nhớ (thư viện ảnh Android)

**Thành viên:** Lê Quốc Huy (trình bày **và** demo), Nguyễn Văn Hoàng, Nguyễn Duy Trường, Trịnh Quốc Dư.
**Sản phẩm:** app thư viện ảnh Android, có hai chế độ chưa tối ưu và đã tối ưu.
**Thời lượng:** trình bày 01:02 → 01:14 (khoảng 11 phút), demo 01:14 → 01:20 (khoảng 7 phút), sau đó thầy hỏi đáp khoảng 7 phút.

### 2.1. Nhóm đã làm gì

- **Đặt vấn đề:** tệp ảnh khoảng 300 KB nhưng bitmap 2000 × 1500 ARGB_8888 chiếm khoảng 11,4 MB (gấp khoảng 40 lần); một lưới 20 ảnh có thể vượt 200 MB. Hệ quả: GC chạy liên tục gây giật, tốn RAM, dễ bị hệ điều hành kết thúc.
- **Ba điểm về bộ nhớ Android:** từ Android 8, pixel của bitmap nằm ở native heap nên phải đo cả Java heap, Native heap và PSS; GC gây jank; Low Memory Killer và `onTrimMemory`.
- **Thiết kế thí nghiệm:** **một app, hai chế độ, giao diện gọi qua một interface tải ảnh chung** nên mọi chênh lệch đo trong cùng điều kiện. Chỉ số: Java heap, Native heap, PSS, thời gian tải (trung bình, P50, P95), tỷ lệ trúng cache, số khung jank, số lần OOM mô phỏng; mỗi phép đo lặp khoảng 5 lần trở lên.
- **Chín kỹ thuật trong 4 nhóm:**
  1. Giảm dữ liệu: downsampling bằng `inSampleSize` lũy thừa 2; định dạng RGB_565.
  2. Cache hai tầng: memory cache LRU (khoảng 1/8 heap [?], tính theo byte); disk cache thumbnail WebP với khóa gồm đường dẫn và thời điểm sửa.
  3. Tái sử dụng: bitmap pool `inBitmap` (tối đa 24); RecyclerView, ViewHolder, DiffUtil.
  4. Vòng đời và áp lực bộ nhớ: hủy tác vụ theo `lifecycleScope`, giới hạn 4 lượt giải mã song song, prefetch từ 7 ảnh (~80 MB) xuống 3 ảnh (~34 MB), `onTrimMemory`.
- **Demo:** chế độ cũ Native heap lên khoảng 250–280 MB khi lướt nhanh, chế độ mới đỉnh khoảng 167 MB ("giảm khoảng 50%"). Demo rò rỉ bộ nhớ: biến static giữ Activity, Handler giữ tin nhắn trễ, listener không hủy đăng ký; lỗi thứ tư chỉ có trên slide. Giới hạn heap chỉnh tay 576 MB [?].
- **Kết luận của chính nhóm:** "Glide và Coil cũng được xây dựng dựa trên chính các nhóm kỹ thuật này."

### 2.2. Thầy hỏi và nhận xét

**Nhận xét nội dung [01:21:52]:**

> Nội dung chuẩn bị hơi sơ sài. Thầy đã nghe khoảng trên dưới chục lần; tài liệu trong báo cáo thầy lướt qua cũng đã đọc rất nhiều lần. Nghiên cứu và đi sâu ở mức rất đơn giản, thực nghiệm cũng thế. Đã có vài project tương tự của các anh chị khóa trước: **giao diện giống, kịch bản cũng giống**. Phải có cái gì đó mới, đào sâu vào. Nhóm phải hết sức nghiêm túc.

**Hỏi Nguyễn Duy Trường [01:23:12 → 01:24:03]:**

| Thầy hỏi | Trường trả lời | Thầy phản hồi |
| --- | --- | --- |
| Trong các thực nghiệm, em làm phần nào? | "Em xây app và giao diện…" | "Thực nghiệm cho **kỹ thuật nào**, chứ không phải xây app; app thì có gì đâu. Em **cài đặt kỹ thuật tối ưu nào**?" |
| (hỏi lại) | "Nhóm em chia mỗi người một nghiệp vụ chính, và bạn Huy…" | "Em hiểu phần nào thì nói, cứ trả lời vòng vo." → "Tóm lại là không nắm được phần gì cả." |

**Hỏi Trịnh Quốc Dư [01:24:33 → 01:27:13]:** thầy hỏi đào xuống từng tầng.

| Tầng | Thầy hỏi | Dư trả lời | Vì sao chưa đạt |
| --- | --- | --- | --- |
| 1 | Dư nắm kỹ thuật nào? | "Em làm phần thử nghiệm cơ chế cache." | Chưa sai, nhưng mở đường cho câu hỏi sâu hơn |
| 2 | Cài cache trên Java version bao nhiêu? | "Java 17." | Thầy đang dò xem Dư có biết mình dùng lớp nào không |
| 3 | Dùng cái gì để cache? | "Memory cache và disk cache." | Chỉ lặp lại tên trên slide |
| 4 | Memory cache dùng cái gì để cache? | "Em dùng RAM." | Hiển nhiên, không có cấu trúc dữ liệu |
| 5 | Muốn cache một vùng dữ liệu đã tính toán thì làm thế nào? | "Lưu bitmap đã giải mã trực tiếp trong RAM." | "Cái nào mà chẳng lưu trong đấy. Em phải **xử lý việc gì** ở đây?" |
| 6 | (hỏi lại) | Đọc từ ổ cứng, giải mã, lưu RAM, xem lại nhanh hơn, đỡ đọc ghi | "Thầy thấy em chưa hiểu vấn đề. **Lưu 1.000 ảnh thì hệ thống sập luôn**." |
| 7 | (ngầm hỏi: khi nào bỏ ra?) | "Ảnh lâu không dùng thì xóa đi." | Đúng hướng nhưng mơ hồ: "lâu" là bao lâu, ai quyết định? |
| 8 | "Lúc nào thì đưa ra? **Cơ chế LRU hoạt động như thế nào?**" | *(Không trả lời.)* | Không nói được cơ chế của chính kỹ thuật mình phụ trách |

**Kết luận [01:27:13]:**

> Qua vài câu rất cơ bản là thầy đánh giá được ngay nhóm chuẩn bị đến đâu. Làm việc nhóm nhưng rất nhiều người không làm gì, nhìn chất lượng tổng thể là thấy. Đã 2–3 tuần rồi, đủ thời gian để nghiên cứu. Đề nghị nhóm rút kinh nghiệm, rà soát, chuẩn bị lại cho đầy đủ, chi tiết.

**Nguyên tắc làm việc nhóm thầy nhắc cả lớp [01:28:06]:**

- Không có chuyện "nhóm 3 người, người này làm môn này, người kia làm môn kia". Làm nhóm là làm cùng nhau, môn nào cũng thế.
- Thầy có thể **gọi bất kỳ ai**. Một người không trả lời được thì ảnh hưởng **cả nhóm**. Không có chuyện "thầy ơi em làm hết mà tại bạn ấy không làm".
- Đi làm cũng vậy: một người không làm thì cả nhóm bị phạt, không ai được thưởng.
- **Trưởng nhóm phải điều phối**, không tự gánh hết ("cân team"). Thầy gọi đây là "điểm rất dở".

**Câu trả lời mẫu cho câu LRU** (đây là mức thầy chờ nghe):

> LRU (*Least Recently Used*) dùng một bảng băm để tra trong O(1), kèm một danh sách liên kết kép xếp theo thứ tự truy cập. Trong Java đó là `LinkedHashMap(accessOrder = true)`; `android.util.LruCache` bọc lớp này.
>
> - **get:** tìm thấy thì đưa phần tử lên đầu "mới dùng".
> - **put:** cộng kích thước phần tử, đo bằng `sizeOf()`; với bitmap là `allocationByteCount`, không phải số phần tử.
> - **trimToSize:** khi tổng kích thước vượt `maxSize` thì xóa dần từ phía cũ nhất. Thường đặt `maxSize` khoảng 1/8 bộ nhớ app.
> - **entryRemoved:** có thể chuyển bitmap bị loại sang bitmap pool để tái sử dụng.
>
> Vì vậy "lưu 1.000 ảnh" không làm sập: cache **không bao giờ vượt `maxSize` byte**, ảnh lâu không dùng tự bị loại đúng lúc cần chỗ. Phiên bản Java không quan trọng, vì `LinkedHashMap` có từ Java 1.4.

### 2.3. Ưu điểm

- **Thiết kế thí nghiệm tốt nhất buổi:** một app, hai chế độ, một interface chung. BillLocket cũng làm theo cách này với `PerfFlags`.
- Chỉ số phong phú và đúng (Java heap, Native heap, PSS, P50, P95, tỷ lệ trúng cache, jank, OOM), có đo lặp.
- Lý thuyết bộ nhớ Android đúng (bitmap ở native heap từ Android 8, `inBitmap`, `onTrimMemory`); có phần rò rỉ bộ nhớ.
- Trình bày gọn (khoảng 18 phút).

### 2.4. Nhược điểm

**Thầy đã nêu:** sơ sài, không chiều sâu; giống khóa trước cả giao diện lẫn kịch bản; thành viên không nắm kỹ thuật; chia việc kiểu mỗi người một phần.

**Nhóm BillLocket tự rút ra:**

- **Tự thừa nhận không có đóng góp mới.** Câu kết "Glide và Coil cũng dựa trên các kỹ thuật này" cho thấy nhóm chỉ cài lại thứ thư viện đã làm sẵn, trên một app đồ chơi. Chính nhóm còn nói "sau cuối kỳ dự định làm một app khác".
- Kết quả nói bằng ước lượng khi demo ("khoảng 50%"), không thấy bảng số đo lặp hay đồ thị dù đã thiết kế đo P50 và P95.
- Giới hạn heap chỉnh tay (576 MB [?]) và cảnh báo "ô đỏ" tự tạo, tức là điều kiện thí nghiệm nhân tạo.
- Một người vừa trình bày vừa demo, ba người còn lại im lặng cho tới khi bị gọi.

---

## 3. Nhóm 3: Giảm dung lượng ứng dụng Android và phân phối tính năng động

**Người trình bày:** Vũ Mạnh Chiến. **Người trả lời thay:** Phan Trọng Hoàn.
**Ứng dụng:** LiveTravel [?], do nhóm tự dựng theo hướng tối giản thư viện.
**Thời lượng:** trình bày 01:31 → 01:41 thì **bị thầy ngắt**, chưa tới phần kết quả thực nghiệm. Hỏi đáp kéo dài khoảng 14 phút.

### 3.1. Nhóm đã làm gì

- **Mục tiêu:** đưa app từ hơn 3,3 MB xuống khoảng 140 KB **lần tải đầu**, vẫn đủ tính năng và chạy ổn định.
- **Cấu trúc gói Android:** DEX, thư viện native theo kiến trúc CPU, tài nguyên, assets, cấu hình và chữ ký số.
- **Hiểu đúng `.aab` không phải dung lượng người dùng tải:** Play chỉ gửi phần hợp với CPU, mật độ màn hình và ngôn ngữ của máy. Vì vậy nhóm **cố định một cấu hình thiết bị** và **đo tách ba thứ**: dung lượng tải lần đầu, dung lượng tải thêm tính năng, dung lượng chiếm sau khi cài. Nhóm cũng giữ nguyên chữ ký giữa các phiên bản để so sánh công bằng.
- **Ba câu hỏi nghiên cứu:** chỉ bật thu gọn thì giảm bao nhiêu; tách tính năng ít dùng thì giảm thêm bao nhiêu; sau khi bị rút gọn và đổi tên, module tải động có tìm được màn hình để mở không hay gặp `ClassNotFoundException`.
- **Lớp tối ưu 1 (R8):** loại mã thừa (tree shaking), inline, đổi tên; keep rules và lưu mapping file; thu gọn tài nguyên (cẩn thận với tên tài nguyên ghép động); WebP và vector; dùng APK Analyzer để biết thư viện nào nặng.
- **Lớp tối ưu 2 (Play Feature Delivery):** ba chế độ install-time, conditional, on-demand. Module chính phụ thuộc một chiều qua lớp trung gian [?]; luồng trạng thái tải có thanh phần trăm và khóa nút chống tải đồng thời; dùng `SplitCompat`. Có nêu đánh đổi: chờ vài giây khi mở lần đầu, và tổng dung lượng tăng nhẹ nếu tải đủ mọi module.
- **Ví dụ:** Liên Quân Mobile tải ban đầu nhỏ rồi tải thêm trang phục, chế độ chơi lên tới hàng GB.

### 3.2. Thầy hỏi và nhận xét

| Mốc | Thầy nói hoặc hỏi | Nhóm trả lời | Ý thầy |
| --- | --- | --- | --- |
| 01:41:01 | "Mình đang trình bày những vấn đề này thì mình **làm gì cho việc tối ưu**? Ở đây tối ưu cái gì? Thầy cứ thấy kích thước file." | "Như tên đề tài, tối ưu dung lượng…" | Không thấy đầu ra kỹ thuật |
| 01:42:00 → 01:42:23 | App 10 MB xuống 5 MB thì **để làm gì**? Cài lên thì nó vẫn bung ra để chạy; tải nhanh hơn thì cũng chỉ lần đầu | "Giảm dung lượng chiếm dụng." | Dung lượng không phải hiệu năng |
| 01:43:10 → 01:43:35 | (Nhóm đưa ví dụ Liên Quân.) Thầy: đó là chuyện **tương thích thiết bị**, máy mạnh cấu hình cao, máy yếu bản nhỏ hơn, "mình đâu phải can thiệp gì" | — | Ví dụ không khớp kỹ thuật của nhóm |
| 01:43:35 | "Mình thực sự chưa hiểu **giá trị (value)** của bạn là gì, đóng góp trong việc gì. Phải đặt tình huống: **giả sử tôi là developer, nghe xong tôi dùng được gì** trong bài toán của tôi?" | — | **Câu hỏi then chốt** |
| 01:47:04 | "Bạn nỗ lực build file cài đặt nhỏ nhất, chứ **không đóng góp gì vào việc làm ứng dụng chạy nhanh hơn hay tốt hơn**, đúng không?" | Hoàn: "Vâng ạ, đúng rồi." | Nhóm **tự xác nhận** đề tài không cải thiện hiệu năng |
| 01:47:24 | "Kể cả đưa cả thư viện vào, cài xong dùng hàm nào thì hàm đó mới được nạp và chạy; bỏ hàm khác đi cũng không ảnh hưởng vận hành." | "Vâng ạ." | Xem chú ý kỹ thuật ở mục 3.5 |
| 01:48:22 | Nội dung sơ sài, "nhìn sơ qua là hình dung được rồi, **không có điểm nhấn**". Phải mở rộng: làm sao để app **chạy ổn hơn**, cái gì tốn tài nguyên thì xử lý. "**Phạm vi bài toán ít quá, nhỏ quá**." | "Nhóm em chưa rõ thầy yêu cầu độ rộng đến đâu." | — |
| 01:49:47 | Phải có đóng góp **theo chiều rộng** (các vấn đề liên quan) và **theo chiều sâu** (triển khai, cập nhật, nâng cấp gì so với cái cũ) | — | **Định nghĩa "đủ rộng, đủ sâu" của thầy** |
| 01:50:19 → 01:50:55 | Bỏ thư viện thừa thì dùng gì? → "R8." → R8 làm thế nào? App gọi một thư viện mà chỉ dùng 1–2 hàm, **làm sao biết chỉ dùng 1–2 hàm** để giữ lại? | — | Hỏi cơ chế |
| 01:51:30 | — | Hoàn: "Em nghiên cứu phần phân phối động, nên phần tối ưu này em **chỉ nắm qua qua**." | Đúng lỗi Nhóm 8 vừa bị chê |
| 01:51:43 | "Thư viện đóng gói sẵn, **em đâu có mã nguồn** để cắt? Cơ chế gì? Của em hay của người khác? **Dạng DLL hay dạng gì?** Bạn nào trả lời cũng được. … Thư viện như một hộp đen. Phải check chi tiết, check sâu." | Không ai trả lời được | — |
| 01:54:11 | "Phần này chưa tìm hiểu chi tiết, **lơ mơ**. Khi biên dịch, bản thân trình biên dịch và công cụ đóng gói **đã tối ưu sẵn**: cái gì dùng thì đóng gói vào. Em không cần can thiệp gì. Nhóm chuẩn bị lại kỹ hơn." | — | Xem chú ý kỹ thuật ở mục 3.5 |

Thầy cũng nhắc Hoàn **bật camera** khi phát biểu [01:45:04].

**Câu trả lời mẫu cho câu "R8 cắt thư viện không có mã nguồn thế nào":**

> Thư viện Android phát hành dưới dạng **JAR/AAR chứa bytecode** (`.class`, hoặc DEX), không phải DLL và không cần mã nguồn. R8 đọc **bytecode** của cả app lẫn thư viện.
>
> 1. Bắt đầu từ **điểm vào**: các thành phần khai báo trong Manifest (Activity, Service, Receiver, Provider) và các luật `-keep`. Luật `-keep` gồm cả luật thư viện tự mang theo trong AAR (consumer rules).
> 2. Lần theo mọi lời gọi, truy cập field và kế thừa để đánh dấu thứ **tới được** (reachability).
> 3. Bỏ phần không tới được, sau đó inline, gộp lớp và đổi tên.
>
> Thứ gọi qua reflection (Room, WorkManager, Glance, tên lớp ghép từ chuỗi) R8 không nhìn thấy, nên phải giữ lại bằng `-keep` rồi kiểm thử lại bản đã thu gọn.

### 3.3. Ưu điểm

- **Phương pháp đo đúng và tinh:** phân biệt `.aab` với dung lượng tải thật; cố định cấu hình thiết bị; tách ba loại dung lượng; giữ chữ ký.
- **Có câu hỏi nghiên cứu rõ ràng**, gồm một câu về **rủi ro** (reflection, đổi tên, module động dẫn tới `ClassNotFoundException`).
- Nêu đúng các bẫy thực tế: keep rules, mapping file, tài nguyên tên động, `SplitCompat`; có đánh đổi và "điểm dừng hợp lý".

### 3.4. Nhược điểm

**Thầy đã nêu:** không nói được giá trị; dung lượng không làm app nhanh hơn; phạm vi quá nhỏ (chỉ 2 điểm); không giải thích được cơ chế R8; nội dung lơ mơ.

**Nhóm BillLocket tự rút ra:**

- **Bài toán nhân tạo:** app tự dựng 3,3 MB, tối giản thư viện. Giảm xuống 140 KB trên app như vậy không thuyết phục.
- **Đồng ý ngay khi thầy nói "không làm app nhanh hơn"** [01:47:23], thay vì đưa số đo ra phản biện. Nhóm không đo khởi động hay bộ nhớ nên không có gì để phản biện.
- **Ví dụ Liên Quân là tải tài nguyên game** (asset pack), không phải R8 hay feature module, nên bị thầy bác ngay.
- **Không đi được tới phần kết quả** vì bị ngắt sau 10 phút. Nhóm mở đầu bằng cấu trúc gói APK mà không nói ngay "đóng góp là gì".
- Người trả lời thay chỉ nắm phần của mình, lặp lại đúng lỗi Nhóm 8 bị chê 20 phút trước đó.

### 3.5. Chú ý kỹ thuật: hai nhận định của thầy và cách BillLocket nên trả lời

Hai câu ở 01:47:24 và 01:54:11 **đúng một phần**. BillLocket có số đo liên quan trực tiếp, nên cần chuẩn bị cách nói **tôn trọng, đưa bằng chứng, không cãi tay đôi**:

| Nhận định | Phần đúng | Phần BillLocket có bằng chứng khác |
| --- | --- | --- |
| "Dùng hàm nào thì hàm đó mới được nạp; bỏ hàm khác không ảnh hưởng vận hành" | ART nạp lớp lười, lớp không dùng thì không chạy | R8 không chỉ cắt mã: còn **inline, gộp lớp, bỏ nhánh chết, gộp DEX**, nên lúc khởi động có ít lớp và method phải nạp và xác minh hơn. BillLocket đo trên máy thật ở bước A1 → A2a: **TTFD −26,1%, TTID −18,3%**, min–max không chồng (Bảng 4.7) |
| "Công cụ đóng gói đã tối ưu sẵn, không cần can thiệp" | AGP có tích hợp R8 | Với bản release, Android Gradle Plugin **mặc định `isMinifyEnabled = false`**. BillLocket trước đây cũng chưa bật (điểm nghẽn H8). Bật lên phải viết luật `-keep` cho Room, WorkManager, Glance và kiểm thử lại; có cờ `-PperfNoMinify=true` để đo riêng đóng góp của R8 |

**Cách nói gợi ý:** "Dạ đúng là R8 có sẵn trong bộ công cụ, nhưng mặc định không bật cho bản release; app nhóm em trước đây chưa bật. Nhóm em không dùng R8 để giảm dung lượng, mà đo nó như một kỹ thuật khởi động: trên máy thật TTFD giảm 26%. Dung lượng APK chỉ là số phụ."

---

## 4. Nhắc nhở chung cuối buổi

- **[01:55:48]** Buổi sau là Nhóm 4 và Nhóm 5; nhóm nào còn trống thì các nhóm tiếp theo (5, 6…) lên kế tiếp.
- **[01:56:48]** Chỉ có **50/76** người dự, vắng gần 30 người. Thầy cảnh báo nếu còn lơ mơ thì cho lên trường học buổi tối từ 6 giờ.
- Phải **dự buổi của nhóm khác** để xem cách làm đã ổn chưa và rút kinh nghiệm, không phải đến lượt mình mới vào. Thầy không thích điểm danh, sinh viên sắp đi làm phải tự có ý thức.

---

## 5. Tổng kết: rút ra cho BillLocket

### 5.1. Tiêu chí chấm của thầy, suy ra từ ba nhóm

| # | Tiêu chí | Nhóm minh họa | BillLocket hiện có | Còn phải làm |
| --- | --- | --- | --- | --- |
| T1 | **Bức tranh tổng thể trước chi tiết**, chỉ rõ phần nhóm đóng góp | Nhóm 2 (bị nhắc) | Hình 1.1 và Bảng 1.1 trong báo cáo (8 mảng hiệu năng, đánh dấu trọng tâm và ngoài phạm vi) | Slide thứ 2 dùng đúng hình này. Nói một câu "nhóm em tô vào ô dữ liệu cục bộ, luồng phản ứng, khởi động, chụp ảnh" |
| T2 | **Giá trị: "tôi là developer thì dùng được gì"**, và người dùng được gì | Nhóm 3 (bị chê) | Chia đề tài theo **việc người dùng làm**; mục 5.3 "Bài học áp dụng cho developer"; bằng chứng thị trường (Cashew #1090, Simplifi, GnuCash) | Mỗi phần mở đầu bằng *người dùng thấy gì → developer học được gì*. Không mở đầu bằng tên kỹ thuật hay kích thước APK |
| T3 | **Bộ test, đo lặp, % cải thiện, đồ thị** | Nhóm 2 (bị nhắc) | Macrobenchmark, S8 (2 lượt làm nóng + 7 lượt đo), n = 9 khi khởi động, trung vị và min–max, test tương đương kết quả, Hình 4.1–4.4 | Khi nói số luôn kèm **n và min–max**. Chuẩn bị giải thích các chỗ n nhỏ ở đợt 2 (xem 5.3) |
| T4 | **Chiều sâu và khác biệt**, không lặp project khóa trước | Nhóm 8, Nhóm 3 (bị chê) | FTS4 tiếng Việt không dấu; `PagingSource` keyset tự viết; bằng chứng `EXPLAIN QUERY PLAN`; đếm số lần `Flow` phát lại; đo theo quy mô 1k/10k/20k/50k; kết quả âm có đo (N7, N4) | **Nói điểm khác biệt ngay ở 2 phút đầu**, không để tới cuối |
| T5 | **Chiều rộng và chiều sâu** (01:49:47) | Nhóm 3 | Rộng: 3 việc người dùng, nhiều tầng (SQL, `Flow`, Compose, khởi động, camera, vị trí). Sâu: cơ chế kèm số đo máy thật kèm kết quả âm | Nói rõ mảng **không làm** và lý do (mạng, năng lượng, overdraw) |
| T6 | **Mọi thành viên nói được cơ chế, kể cả phần không làm** | Nhóm 8, Nhóm 3 (bị chê nặng) | `HOI-DAP-VAN-DAP.md` (câu 22 LRU, 26 `InvalidationTracker`, 27 keyset, 28 FTS4, 29 EQP, 30 R8…) | Luyện hỏi chéo **kiểu đào 4–5 tầng** như thầy hỏi Dư (mục 5.2) |
| T7 | **Trả lời bằng kỹ thuật, không bằng đầu việc** ("em làm giao diện" là sai) | Nhóm 8 (Trường) | — | Mỗi người thuộc câu: *"Em cài đặt kỹ thuật X ở file Y, đo bằng công cụ Z, kết quả trước → sau"* |
| T8 | **Trình bày gọn; demo nói trước "vấn đề gì – công cụ gì"** | Nhóm 2 (bị nhắc 3 lần) | Demo CŨ/MỚI trên **một APK** bằng `PerfFlags` (`KICH-BAN-DEMO.md`) | Mục tiêu của nhóm (thầy không đặt số cụ thể): trình bày ≤ 15 phút, demo ≤ 5 phút; trước mỗi cảnh demo nói 1 câu vấn đề, công cụ, kỳ vọng |
| T9 | **Ý thức và làm nhóm thật** | Cả buổi | — | Đủ người, **bật camera**, dự cả buổi; trưởng nhóm điều phối, không gánh hết |

### 5.2. Kiểu câu thầy hỏi và câu tương ứng BillLocket có thể bị hỏi

Thầy hỏi theo năm kiểu lặp lại. Dưới đây là câu tương ứng cho BillLocket và chỗ đã có đáp án.

| Kiểu câu của thầy | Ví dụ trong buổi | Câu tương ứng cho BillLocket | Đáp án ở đâu |
| --- | --- | --- | --- |
| **"Em cài đặt kỹ thuật nào?"** | Hỏi Trường, Dư | "Em làm kỹ thuật nào, ở file nào, đo ra bao nhiêu?" | Mỗi người tự chuẩn bị 1 câu; số ở Bảng 4.5–4.9 |
| **Đào sâu tới cơ chế** | Cache → RAM → xử lý gì → 1.000 ảnh thì sao → LRU | Index → B-tree → vì sao O(log N) → keyset khác OFFSET → `getRefreshKey` trả `null`. FTS → chỉ mục đảo → vì sao bỏ dấu cả hai phía. `Flow` → `InvalidationTracker` → `distinctUntilChanged` chặn được gì và không chặn được gì | HOI-DAP câu 26–29 |
| **"Tràn thì sao?"** (lưu 1.000 ảnh thì sập) | Hỏi Dư | "Cuộn 50.000 giao dịch thì RAM giữ bao nhiêu?" "Chụp 10 ảnh liền có cộng dồn RAM không?" "Cache ảnh có giới hạn không?" | Coil: RAM 25%, đĩa 512 MB (`MainApplication.kt:55-64`). Marker bản đồ: `LruCache` 12 MB tính theo `allocationByteCount` (`PhotoMarkerBitmapFactory.kt:28,35-37`). Chụp: `Mutex` cho tối đa 1 ảnh chuẩn hóa cùng lúc. **Lưu ý:** Paging ở Tìm kiếm **không đặt `maxSize`** (`TransactionSearchViewModel.kt:74`), nên các trang đã tải được giữ lại. Trả lời trung thực: mỗi dòng là dữ liệu chữ, ảnh do Coil quản lý có giới hạn; nếu cần thì đặt `maxSize` để bỏ trang xa |
| **"Để làm gì / giá trị là gì?"** | Nhóm 3 | "50.000 giao dịch có thực tế không?" "App offline tối ưu để làm gì?" "Bấm Lưu nhanh hơn 200 ms thì người dùng có thấy không?" | HOI-DAP câu 24, 25; Cashew #1090 (trễ ~1 s từ vài nghìn giao dịch); bản cũ 12,2 s khi tính lại sau lưu ở 50k |
| **"Công cụ làm sẵn rồi, em đóng góp gì?"** | Nhóm 3 (R8) | "Paging 3 có sẵn rồi?" "Room có FTS sẵn rồi?" "Coil có cache sẵn rồi?" "R8 tự có rồi?" | Paging 3 có sẵn nhưng **`PagingSource` keyset do nhóm tự viết**. Tokenizer `simple` của FTS **không bỏ dấu tiếng Việt**, nhóm phải chuẩn hóa. Cache của Coil là **có sẵn, không nhận là đóng góp**. R8 xem mục 3.5 |
| **"Dùng tool gì? Đo mấy lần?"** | Nhóm 2 | "Số này đo bằng gì, bao nhiêu lần, trên máy nào?" | Bảng 4.3 (công cụ), Bảng 4.1 (máy); khởi động n = 9, S8 7 lượt, chụp n = 10/15 |

### 5.3. BillLocket đang có nguy cơ mắc lỗi của nhóm nào

| Nguy cơ | Giống nhóm | Biểu hiện ở BillLocket | Cách xử lý |
| --- | --- | --- | --- |
| Trình bày dài | 2 | Báo cáo khoảng 40 trang, 15 kịch bản đo (S1–S15), 2 đợt, 6 case chụp ảnh | Slide chỉ giữ một chỉ số "đinh" cho mỗi việc. Phần chụp ảnh gom thành **1 bảng 6 dòng** |
| Đo ít lần | 2 | Một số chỗ ở đợt 2 có n = 2–3 (đổi chỗ, tắt rồi bật định vị, vị trí gần đúng) | Nói rõ: các chỗ n nhỏ là phép **kiểm chứng đúng/sai** (0/2 → 2/2), không phải phép đo thời gian. Phép đo thời gian có n = 7–15 và min–max tách nhau |
| "Nghe chục lần rồi" | 8 | Index, phân trang, FTS, R8 là kỹ thuật quen thuộc | Không định nghĩa kỹ thuật; mỗi kỹ thuật nói theo 3 câu *lỗi thật → bẫy của cách làm mặc định → số đo*. Xem mục 5.4, phần A |
| Kỹ thuật có sẵn hoặc không đổi đo được | 8, 3 | Cache của Coil, Baseline Profile (ColorOS không áp dụng), khởi tạo trì hoãn (đo không thấy khác biệt) | Bỏ khỏi phần "kết quả", gom vào một slide "đo rồi quyết định"; khởi tạo trì hoãn kể thành chuỗi điều tra dẫn sang đợt 2. Xem mục 5.4, phần B |
| Dung lượng APK | 3 | Bảng 4.4 có dòng APK −21,7% | Luôn đặt **sau** TTFD −26%; gọi là "số phụ của R8" |
| Thành viên chỉ nắm phần mình | 8, 3 | Mỗi người phụ trách một mảng | Hỏi chéo trước buổi báo cáo theo HOI-DAP: người làm Paging bị hỏi R8, người làm chụp ảnh bị hỏi FTS4 |
| Phần chụp ảnh giống sửa lỗi sản phẩm | — | Sáu case vị trí và camera nhiều chi tiết `ViewModel` | Tách rõ **sửa lỗi chức năng** (không tính vào cải thiện, mục 3.4.1 và 3.4.6) khỏi **tối ưu** (có số trước/sau) |

### 5.4. Xử lý hai nguy cơ: "kỹ thuật quen thuộc" và "kỹ thuật có sẵn"

**BillLocket khác Nhóm 8 ở đâu.** Nhóm 8 cài lại thứ Glide và Coil đã làm sẵn, trên một app dựng ra để demo, nên không có lỗi thật nào để tìm. BillLocket không phát minh kỹ thuật mới. Đóng góp của BillLocket là:

1. Tìm ra chỗ **app thật** đang sai (mã H1–H14, có file cụ thể).
2. Chỉ ra vì sao **cách làm hiển nhiên hoặc mặc định của thư viện không đủ**.
3. Chứng minh bằng **số đo theo N trên máy thật** và bằng chứng cơ chế.

Dùng kỹ thuật quen thuộc không phải là lỗi. Lỗi là **trình bày kỹ thuật quen thuộc như một bài giảng**, đúng điều thầy chê ở Nhóm 8 ("thầy đã nghe khoảng trên dưới chục lần").

#### A. Kỹ thuật quen thuộc: nói cái bẫy, không nói định nghĩa

Mỗi kỹ thuật chỉ nói ba câu: *lỗi trong app → bẫy khiến cách làm hiển nhiên không đủ → số đo*. Không chiếu slide định nghĩa B-tree hay Paging; để dành cho lúc thầy hỏi.

| Kỹ thuật | Cách làm ai cũng biết | Bẫy BillLocket gặp và cách vượt qua | Bằng chứng |
| --- | --- | --- | --- |
| Index | "Thêm index là xong" | Có index rồi nhưng SQLite **chọn nhầm** index `deleted_at`, vốn đúng với gần hết các dòng nên lọc được rất ít, và vẫn phải sắp xếp tạm (`USE TEMP B-TREE`). Nhóm viết `+deleted_at` và `CROSS JOIN` để ép SQLite đi theo `(occurred_at, id)` rồi dừng ở `LIMIT` | Bảng 3.1 (`EXPLAIN QUERY PLAN` trước và sau) |
| Phân trang | "Dùng Paging 3 của Room" | `PagingSource` do Room sinh ra dùng **OFFSET**, trang càng sâu càng chậm. Nhóm **tự viết** `TransactionPagingSource` theo keyset; `getRefreshKey` trả `null` | Hình 4.2: thời gian mỗi trang phẳng tới trang 40; `PageParityTest` |
| Tìm kiếm | "Bật FTS4" | Tokenizer `simple` chỉ hạ chữ thường ASCII, nên gõ "ca phe" không ra "Cà phê". Nhóm chuẩn hóa NFD, `đ → d` **cả khi ghi lẫn khi tìm** | Máy thật, 50k: tìm từ không có −99,5% |
| Luồng dữ liệu | "Room `Flow` tự cập nhật" | `InvalidationTracker` báo theo **bảng**, nên mỗi lần lưu mọi màn đều chạy lại truy vấn (đúng lỗi Cashew #1090). `distinctUntilChanged` chặn được phát thừa nhưng **không chặn được truy vấn**, nên phải kèm truy vấn hẹp và `SUM ... GROUP BY` | Lưu rồi tính lại ở 50k: 12,2 s → 94 ms; phát thừa 5 → 0 lần |
| R8 | "Công cụ tự làm rồi" | AGP **mặc định tắt** R8 cho release; phần dùng reflection cần luật `-keep`. Đo R8 như kỹ thuật **khởi động**, không phải giảm dung lượng | TTFD −26%; DEX 4 → 1 tệp; số lớp 39.124 → 8.098 |
| Compose | "Gắn `@Immutable` cho mọi thứ" | Strong skipping đã bật sẵn, 143/143 composable có tên đều skippable, nên gắn hàng loạt **không cần** | Compose Compiler Reports (kết quả âm) |

**Nếu thầy nói "mấy cái này ai cũng biết rồi":**

> "Dạ đúng ạ, kỹ thuật thì phổ biến. Phần nhóm em làm là tìm ra chỗ app đang sai và chỗ cách làm mặc định không đủ: index có rồi mà SQLite vẫn chọn nhầm, Paging của Room vẫn dùng OFFSET, FTS không hiểu tiếng Việt có dấu, R8 không tự bật. Mỗi chỗ nhóm em có `EXPLAIN QUERY PLAN` hoặc số đo theo 1k đến 50k giao dịch trên máy thật."

#### B. Kỹ thuật có sẵn hoặc không đổi đo được: chuyển thành "đo rồi quyết định"

Không đưa những mục này vào phần kết quả. Gom chúng vào **một slide "Đo rồi quyết định"** ở gần cuối. Nhóm 8 và Nhóm 3 không có slide kiểu này: nó cho thấy nhóm biết dùng số đo để **quyết định không làm**, không chỉ để khoe số.

| Mục | Trạng thái thật | Cách nói | Không được nói |
| --- | --- | --- | --- |
| Cache ảnh của Coil (RAM 25%, đĩa 512 MB) | **Có sẵn từ trước**, là điểm đối chứng (mục 1.3) | Không trình bày như kỹ thuật của nhóm. Chỉ dùng khi bị hỏi LRU, để chứng tỏ hiểu cơ chế (mục 2.2) | "Nhóm em tối ưu cache ảnh" |
| Baseline Profile | Đã tích hợp và sinh profile 23.614 dòng, nhưng ROM ColorOS giữ trạng thái `verify` (`reason=install-dm`) nên **không áp dụng** | Một câu trong phần hạn chế: đây là phát hiện về việc đo trên ROM của hãng điện thoại, không phải kết luận về Baseline Profile | "Baseline Profile giúp nhanh x%" |
| Khởi tạo trì hoãn sao lưu (đợt 1) | Không đổi đo được (min–max trùng) | **Kể thành chuỗi điều tra:** đợt 1 không đổi → hỏi vì sao → phát hiện việc bị trì hoãn gần như rỗng, còn hai việc chạy ở **mọi** lần mở là 60 lệnh SQL và WorkManager trên luồng chính → đợt 2: `db.onOpen` 24 → 1 ms, 60 → 0 lệnh. Nói thật: TTID không đổi, TTFD chỉ −6% và các lượt chồng nhau | "Khởi động nhanh hơn nhiều" |
| Mở màn chụp (case 6) | −4%, min–max chồng nhau | Lợi ích là **bớt một lần khởi tạo phiên camera thừa**, không phải tốc độ | "Mở camera nhanh hơn" |
| Bảng ảnh tính sẵn (N7) | Subquery chỉ tốn thêm 1,25–4,00 ms ở 50k | **Quyết định không làm** để tránh migration và rủi ro lệch dữ liệu khi sửa ảnh | — |
| `@Immutable` hàng loạt (N4) | Strong skipping đã bật sẵn | **Quyết định không làm**; chỉ sửa tham số hẹp ở `HomeExperience.kt` | — |

#### C. Thứ tự slide gợi ý

1. Bức tranh tổng thể (Hình 1.1).
2. **Đóng góp**: 4 dòng lấy từ mục 1.6 của báo cáo. Đặt ngay sau slide 1, trước mọi kỹ thuật.
3. Ba việc người dùng làm. Mỗi việc một chỉ số chính và một đồ thị theo N.
4. Bẫy của các kỹ thuật quen thuộc (bảng A, rút gọn).
5. **Đo rồi quyết định** (bảng B).
6. Hạn chế và hướng phát triển.

**Câu mở đầu khoảng 60 giây:**

> "App quản lý chi tiêu offline lưu mọi thứ trên máy, nên càng dùng lâu càng chậm. Cashew, một app cùng loại, đã bị báo trễ khoảng 1 giây khi thêm giao dịch từ vài nghìn bản ghi. BillLocket bản cũ ở 50.000 giao dịch mất 12 giây sau mỗi lần bấm Lưu. Nhóm em đo từ 1.000 đến 50.000 giao dịch trên máy thật, tìm ra các điểm nghẽn trong mã nguồn, sửa và đưa thời gian bấm Lưu rồi tính lại về dưới 100 ms ở cả bốn mức dữ liệu. Mỗi kỹ thuật gạt bật/tắt được trên cùng một bản cài để thầy xem trực tiếp."

### 5.5. Việc cần làm trước buổi báo cáo 4/12/2026

- [ ] **Mọi thành viên** trả lời to được các câu 22, 26–30 trong `HOI-DAP-VAN-DAP.md`, kể cả phần không làm. Tập ít nhất một vòng hỏi chéo **đào 4–5 tầng** theo đúng cách thầy hỏi Dư.
- [ ] Mỗi người thuộc câu một dòng: *kỹ thuật X, file Y, công cụ Z, trước → sau*.
- [ ] Chuẩn bị sẵn câu trả lời cho **"tối ưu để làm gì"** và **"công cụ làm sẵn rồi, em đóng góp gì"** (mục 5.2).
- [ ] Chuẩn bị câu R8 theo mục 3.5: tôn trọng, có số đo, không cãi.
- [ ] Chuẩn bị câu Paging không đặt `maxSize` (mục 5.2), trả lời trung thực.
- [ ] Thêm slide **Đóng góp** ngay sau bức tranh tổng thể, và slide **Đo rồi quyết định** gần cuối (mục 5.4). Mỗi người tập câu trả lời cho "mấy cái này ai cũng biết rồi".
- [ ] Slide 2 là bức tranh tổng thể. Mỗi cảnh demo nói trước *vấn đề – công cụ – kỳ vọng*; dùng một APK, gạt `PerfFlags`.
- [ ] Bấm giờ tập: trình bày ≤ 15 phút, demo ≤ 5 phút.
- [ ] Điền **họ tên và MSSV** trên bìa `docs/01-bao-cao/BAO-CAO.md` (đang còn placeholder).
- [ ] Đủ người, bật camera, dự cả buổi.
