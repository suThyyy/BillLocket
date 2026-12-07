import sys
from PIL import Image, ImageDraw, ImageFont

S = 2
W, H = 1300, 430
img = Image.new('RGB', (W * S, H * S), 'white')
d = ImageDraw.Draw(img)
F = lambda size, b=False: ImageFont.truetype('C:/Windows/Fonts/timesbd.ttf' if b else 'C:/Windows/Fonts/times.ttf', size * S)
EDGE, FILL = (70, 70, 70), (238, 243, 250)


def box(x, y, w, h, title, *subs):
    d.rounded_rectangle([x * S, y * S, (x + w) * S, (y + h) * S], radius=10 * S, fill=FILL, outline=EDGE, width=2 * S)
    rows = [(title, F(25, True))] + [(t, F(21)) for t in subs]
    top = y + h / 2 - 17 * len(rows)
    for i, (t, f) in enumerate(rows):
        d.text(((x + w / 2) * S, (top + 34 * i + 17) * S), t, font=f, fill=(20, 20, 20), anchor='mm')


def arrow(x0, y0, x1, y1, label, dy=-18, dashed=False):
    d.line([x0 * S, y0 * S, x1 * S, y1 * S], fill=EDGE, width=3 * S)
    import math
    a = math.atan2(y1 - y0, x1 - x0)
    d.polygon([(x1 * S, y1 * S)] + [((x1 - 14 * math.cos(a + k)) * S, (y1 - 14 * math.sin(a + k)) * S) for k in (0.42, -0.42)], fill=EDGE)
    d.text(((x0 + x1) / 2 * S, ((y0 + y1) / 2 + dy) * S), label, font=F(20), fill=(60, 60, 60), anchor='mm')


box(20, 130, 300, 170, 'Ứng dụng BillLocket', 'Room, WorkManager', 'ML Kit dự phòng')
box(540, 30, 320, 130, 'Máy chủ nghiệp vụ', 'ASP.NET Core, SQL Server', 'Hàng đợi thông báo')
box(540, 270, 320, 130, 'Dịch vụ AI', 'FastAPI', 'Tự đối chiếu tổng tiền')
box(1020, 30, 260, 130, 'Firebase (FCM)', 'Thông báo đẩy')
box(1020, 270, 260, 130, 'Mô hình AI', 'Gemini hoặc Qwen')
arrow(320, 175, 540, 95, 'Bạn bè, hóa đơn chia', -48)
arrow(320, 255, 540, 335, 'Ảnh đã thu nhỏ', 46)
arrow(860, 95, 1020, 95, 'Sự kiện')
arrow(860, 335, 1020, 335, 'Ảnh')
d.line([(1150 * S, 160 * S), (1150 * S, 215 * S), (334 * S, 215 * S)], fill=EDGE, width=3 * S)
d.polygon([(320 * S, 215 * S), (336 * S, 208 * S), (336 * S, 222 * S)], fill=EDGE)
d.text((760 * S, 199 * S), 'Đẩy thông báo tới máy', font=F(20), fill=(60, 60, 60), anchor='mm')
img.save(sys.argv[1])
