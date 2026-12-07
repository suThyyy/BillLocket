import sys
from PIL import Image, ImageDraw, ImageFont

out = sys.argv[1]
S = 2
W, H = 1500, 980
img = Image.new('RGB', (W * S, H * S), 'white')
d = ImageDraw.Draw(img)
F = lambda size, b=False: ImageFont.truetype('C:/Windows/Fonts/timesbd.ttf' if b else 'C:/Windows/Fonts/times.ttf', size * S)
ink, quiet, edge = (25, 25, 25), (90, 90, 90), (120, 120, 120)
FOCUS, PART, OUT = (214, 232, 250), (238, 238, 238), (255, 255, 255)
FOCUS_EDGE = (30, 90, 170)

def text_c(cx, y, t, f, fill=ink):
    w = f.getbbox(t)[2] - f.getbbox(t)[0]
    d.text((cx * S - w / 2, y * S), t, font=f, fill=fill)


areas = [
    ('Khởi động', ['TTID / TTFD', 'R8, Baseline Profile', 'Khởi tạo trì hoãn'], 'focus', 'Mục 3.3'),
    ('Dữ liệu cục bộ & I/O', ['Index, truy vấn SQL', 'Phân trang, FTS', 'Tổng hợp trong DB'], 'focus', 'Mục 3.2'),
    ('Luồng phản ứng & tính lại', ['Phát lại Flow', 'distinctUntilChanged', 'Ổn định Compose'], 'focus', 'Mục 3.2, 3.3'),
    ('Dựng hình & độ mượt', ['Frame budget, jank', 'Overdraw, layout', 'Ảo hóa danh sách'], 'out', 'Ngoài phạm vi'),
    ('Bộ nhớ & xử lý ảnh', ['Heap, native heap', 'Giải mã Bitmap 16 MP', 'Xử lý ảnh ở nền'], 'focus', 'Mục 3.4'),
    ('Mạng', ['Cache HTTP, CDN', 'Nén, gộp request', 'Prefetch'], 'out', 'Ngoài phạm vi'),
    ('Năng lượng', ['WorkManager, wakelock', 'Vị trí, cảm biến', 'Doze, batch'], 'out', 'Ngoài phạm vi'),
    ('Kích thước ứng dụng', ['R8 shrink', 'App Bundle, ABI', 'Tải tính năng động'], 'part', 'Kết quả phụ của R8'),
]
if '--v3' in sys.argv:
    areas[4] = (*areas[4][:3], 'Mục 3.4, 3.5')
    areas[5] = ('Mạng', ['Dữ liệu lưu sẵn, ETag', 'Hủy yêu cầu thừa', 'Giảm dung lượng gửi'], 'focus', 'Mục 3.5')
    areas[6] = ('Tác vụ nền & năng lượng', ['Thông báo đẩy', 'Doze, đóng băng tiến trình', 'Vị trí, cảm biến'], 'focus', 'Mục 3.5')
cols, bw, bh, gx, gy = 4, 340, 250, 26, 30
x0 = (W - cols * bw - (cols - 1) * gx) / 2
y0 = 20
for i, (title, items, kind, tag) in enumerate(areas):
    r, c = divmod(i, cols)
    x, y = x0 + c * (bw + gx), y0 + r * (bh + gy)
    fill = {'focus': FOCUS, 'part': PART, 'out': OUT}[kind]
    outline = FOCUS_EDGE if kind == 'focus' else edge
    width = 4 if kind == 'focus' else 2
    dash = kind == 'out'
    d.rounded_rectangle([x * S, y * S, (x + bw) * S, (y + bh) * S], radius=14 * S, fill=fill, outline=outline, width=width * S)
    text_c(x + bw / 2, y + 18, title, F(25, True))
    for k, it in enumerate(items):
        text_c(x + bw / 2, y + 68 + k * 38, it, F(22), ink if kind != 'out' else quiet)
    tag_f = F(21, True)
    tw = tag_f.getbbox(tag)[2] - tag_f.getbbox(tag)[0]
    tx, ty = x + bw / 2 - tw / S / 2 - 12, y + bh - 50
    tag_fill = FOCUS_EDGE if kind == 'focus' else (150, 150, 150)
    d.rounded_rectangle([tx * S, ty * S, (tx + tw / S + 24) * S, (ty + 34) * S], radius=17 * S, fill=tag_fill)
    d.text(((tx + 12) * S, (ty + 4) * S), tag, font=tag_f, fill='white')

ly = y0 + 2 * (bh + gy) + 6
items = [(FOCUS, FOCUS_EDGE, 'Trọng tâm của đề tài'), (PART, edge, 'Kết quả phụ'), (OUT, edge, 'Ngoài phạm vi')]
lx = x0
for fill, outline, label in items:
    d.rounded_rectangle([lx * S, ly * S, (lx + 34) * S, (ly + 26) * S], radius=6 * S, fill=fill, outline=outline, width=2 * S)
    d.text(((lx + 44) * S, (ly - 1) * S), label, font=F(22), fill=ink)
    lx += 44 + (F(22).getbbox(label)[2]) / S + 50
img = img.crop((0, 0, W * S, int((ly + 44) * S)))
img.save(out)
print(img.size)
