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

text_c(W / 2, 18, 'Bức tranh tổng thể: các mảng hiệu năng của ứng dụng di động và phạm vi đề tài', F(30, True))

areas = [
    ('Khởi động', ['TTID / TTFD', 'R8, Baseline Profile', 'Khởi tạo trì hoãn'], 'focus', 'Nhóm 4'),
    ('Dữ liệu cục bộ & I/O', ['Index, truy vấn SQL', 'Phân trang, FTS', 'Tổng hợp trong DB'], 'focus', 'Nhóm 1, 2'),
    ('Luồng phản ứng & tính lại', ['Phát lại Flow', 'distinctUntilChanged', 'Ổn định Compose'], 'focus', 'Nhóm 3'),
    ('Dựng hình & độ mượt', ['Frame budget, jank', 'Overdraw, layout', 'Ảo hóa danh sách'], 'part', 'Đo frame'),
    ('Bộ nhớ', ['Heap, GC', 'Bitmap, cache ảnh', 'Rò rỉ bộ nhớ'], 'part', 'Đo heap'),
    ('Mạng', ['Cache HTTP, CDN', 'Nén, gộp request', 'Prefetch'], 'out', 'Ngoài phạm vi'),
    ('Năng lượng', ['WorkManager, wakelock', 'Vị trí, cảm biến', 'Doze, batch'], 'out', 'Ngoài phạm vi'),
    ('Kích thước ứng dụng', ['R8 shrink', 'App Bundle, ABI', 'Tải tính năng động'], 'out', 'Số phụ của R8'),
]
cols, bw, bh, gx, gy = 4, 340, 250, 26, 30
x0 = (W - cols * bw - (cols - 1) * gx) / 2
y0 = 80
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
items = [(FOCUS, FOCUS_EDGE, 'Trọng tâm đề tài (đo trước/sau, tách đóng góp)'), (PART, edge, 'Đo để kiểm chứng tác động'), (OUT, edge, 'Ngoài phạm vi')]
lx = x0
for fill, outline, label in items:
    d.rounded_rectangle([lx * S, ly * S, (lx + 34) * S, (ly + 26) * S], radius=6 * S, fill=fill, outline=outline, width=2 * S)
    d.text(((lx + 44) * S, (ly - 1) * S), label, font=F(22), fill=ink)
    lx += 44 + (F(22).getbbox(label)[2]) / S + 50
img = img.crop((0, 0, W * S, int((ly + 44) * S)))
img.save(out)
print(img.size)
