import sys
from PIL import Image, ImageDraw, ImageFont

out = sys.argv[1]
S = 2
W, H = 1400 * S, 1000 * S
img = Image.new('RGB', (W, H), 'white')
d = ImageDraw.Draw(img)
font = ImageFont.truetype('C:/Windows/Fonts/times.ttf', 26 * S)
bold = ImageFont.truetype('C:/Windows/Fonts/timesbd.ttf', 26 * S)
ink, edge, fill = (20, 20, 20), (60, 60, 60), (238, 243, 250)

def box(cx, cy, w, h, title, sub=None, db=False):
    x0, y0, x1, y1 = (cx - w / 2) * S, (cy - h / 2) * S, (cx + w / 2) * S, (cy + h / 2) * S
    if db:
        d.rounded_rectangle([x0, y0, x1, y1], radius=40 * S, fill=fill, outline=edge, width=2 * S)
    else:
        d.rounded_rectangle([x0, y0, x1, y1], radius=10 * S, fill=fill, outline=edge, width=2 * S)
    lines = [(title, bold)] + ([(sub, font)] if sub else [])
    total = sum(f.getbbox(t)[3] - f.getbbox(t)[1] for t, f in lines) + 8 * S * (len(lines) - 1)
    y = (cy * S) - total / 2
    for t, f in lines:
        bw = f.getbbox(t)[2] - f.getbbox(t)[0]
        bh = f.getbbox(t)[3] - f.getbbox(t)[1]
        d.text(((cx * S) - bw / 2, y - f.getbbox(t)[1]), t, font=f, fill=ink)
        y += bh + 8 * S
    return (cx, cy, w, h)

def arrow(x0, y0, x1, y1):
    d.line([x0 * S, y0 * S, x1 * S, y1 * S], fill=edge, width=3 * S)
    import math
    a = math.atan2(y1 - y0, x1 - x0)
    L = 16
    p1 = (x1 - L * math.cos(a - 0.4), y1 - L * math.sin(a - 0.4))
    p2 = (x1 - L * math.cos(a + 0.4), y1 - L * math.sin(a + 0.4))
    d.polygon([(x1 * S, y1 * S), (p1[0] * S, p1[1] * S), (p2[0] * S, p2[1] * S)], fill=edge)

bw, bh, gap = 560, 84, 46
cx = 470
ys = [70, 70 + (bh + gap), 70 + 2 * (bh + gap), 70 + 3 * (bh + gap), 70 + 4 * (bh + gap)]
box(cx, ys[0], bw, bh, 'Presentation', 'Jetpack Compose Screens & Glance Widgets')
box(cx, ys[1], bw, bh, 'ViewModels', 'StateFlow / Action / Effect')
box(cx, ys[2], bw, bh, 'Domain: Use Cases & Validators', 'Kotlin thuần')
box(cx, ys[3], bw, bh, 'Domain: Repository Contracts')
box(cx, ys[4], bw, bh, 'Data: Repository Implementations')
for i in range(4):
    arrow(cx, ys[i] + bh / 2, cx, ys[i + 1] - bh / 2)
box(1100, ys[1], 580, bh, 'Platform', 'CameraX, Maps, Speech, ML Kit, WorkManager')
arrow(cx + bw / 2, ys[1], 1100 - 290, ys[1])
yb = ys[4] + bh + 130
leaves = [(230, 'Room / SQLite', 'billlocket.db', True), (700, 'App-owned Media Storage', 'ảnh JPEG', False), (1150, 'SharedPreferences', 'Draft Store', False)]
for x, t, s, db in leaves:
    box(x, yb, 400 if x != 700 else 420, bh + 10, t, s, db)
    arrow(cx + (x - cx) * 0.35, ys[4] + bh / 2, x, yb - (bh + 10) / 2)
img = img.crop((0, 0, W, int((yb + bh) * S)))
img.save(out)
print(img.size)
