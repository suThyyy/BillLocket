"""Sinh slide BillLocket-TUPMDD.pptx từ data.json.

Chạy: python tools/slides/build_slides.py
Yêu cầu: pip install -r tools/slides/requirements.txt
"""
import json
import re
import struct
import sys
from pathlib import Path

from pptx import Presentation
from pptx.dml.color import RGBColor
from pptx.enum.shapes import MSO_SHAPE
from pptx.enum.text import MSO_ANCHOR, PP_ALIGN
from pptx.oxml.ns import qn
from pptx.util import Emu, Inches, Pt
from lxml import etree

sys.stdout.reconfigure(encoding="utf-8")
ROOT = Path(__file__).resolve().parents[2]
DATA = json.loads((Path(__file__).parent / "data.json").read_text(encoding="utf-8"))
IMG = ROOT / "docs" / "assets" / "report"
OUT = ROOT / "docs" / "report" / "slides" / "BillLocket-TUPMDD.pptx"

W, H = 13.333, 7.5
FONT = "Calibri"
MONO = "Consolas"
ACCENT = RGBColor(0x1F, 0x5A, 0xA6)
INK = RGBColor(0x1E, 0x2A, 0x38)
GRAY = RGBColor(0x5B, 0x65, 0x73)
LIGHT = RGBColor(0xEE, 0xF3, 0xFA)
LINE = RGBColor(0xC9, 0xD3, 0xE0)
WHITE = RGBColor(0xFF, 0xFF, 0xFF)
BG = RGBColor(0xFF, 0xFF, 0xFF)
WARN = RGBColor(0x9A, 0x4B, 0x00)
WARN_BG = "FDE68A"

TITLE_PT, BODY_PT, SMALL_PT = 30, 20, 16

TOKEN = re.compile(r"(\*\*.+?\*\*|`.+?`|\[(?:MÁY THẬT|Họ tên|Số nhóm)[^\]]*\])")
PLACEHOLDER = re.compile(r"\[(?:MÁY THẬT|Họ tên|Số nhóm)[^\]]*\]")
REF = re.compile(r"\{(\w+)\.(\w+)\}")
SIZES = ("1k", "10k", "20k", "50k")


def vn(x):
    if x >= 30:
        return f"{x:,.0f}".replace(",", ".")
    return f"{x:.1f}".replace(".", ",")


def pct(old, new):
    p = 100 * (1 - new / old)
    return "−" + (f"{p:.2f}" if p >= 99.95 else f"{p:.1f}").replace(".", ",") + "%"


def times(x):
    return f"{x:.0f}" if x >= 10 else f"{x:.1f}".replace(".", ",")


def build_s8f(s8):
    out = {}
    for key, vals in s8.items():
        for size, v in zip(SIZES, vals):
            out[f"{key}_{size}"] = vn(v)
        base, _, kind = key.rpartition("_")
        if kind == "old" and f"{base}_new" in s8:
            out[f"pct_{base}"] = pct(vals[3], s8[f"{base}_new"][3])
            out[f"x_{base}_old"] = times(vals[3] / vals[0])
            out[f"x_{base}_new"] = times(s8[f"{base}_new"][3] / s8[f"{base}_new"][0])
    return out


DATA["s8f"] = build_s8f(DATA["s8"])


def pct0(old, new):
    return "−" + f"{100 * (1 - new / old):.0f}" + "%"


def build_kd(kd):
    out = {}
    for name, v in kd.items():
        for metric in ("ttid", "ttfd"):
            med, lo, hi = v[metric]
            out[f"{name}_{metric}"] = str(med)
            out[f"{name}_{metric}_r"] = f"{lo}–{hi}"
    out["pct_r8_ttfd"] = pct0(kd["A1"]["ttfd"][0], kd["A2a"]["ttfd"][0])
    out["pct_r8_ttid"] = pct0(kd["A1"]["ttid"][0], kd["A2a"]["ttid"][0])
    return out


def vn_int(x):
    return f"{int(x + 0.5):,}".replace(",", ".")


def build_cp(cp):
    import statistics
    out, med = {}, {}
    for name in ("cu", "moi"):
        v = cp[name]
        for metric in ("shot_ms", "norm_ms", "mb"):
            m = statistics.median(v[metric])
            med[(name, metric)] = m
            out[f"{metric}_{name}"] = vn_int(m)
            out[f"{metric}_{name}_r"] = f"{vn_int(min(v[metric]))}–{vn_int(max(v[metric]))}"
        out[f"n_{name}"] = str(len(v["shot_ms"]))
        out[f"photos_{name}"] = v["photos_per_5"]
        out[f"late_{name}"] = v["late_loc"]
    out["late_range_s"] = cp["moi"]["late_range_s"]
    out["pct_shot"] = pct0(med[("cu", "shot_ms")], med[("moi", "shot_ms")])
    out["pct_norm"] = pct0(med[("cu", "norm_ms")], med[("moi", "norm_ms")])
    out["pct_mb"] = pct0(med[("cu", "mb")], med[("moi", "mb")])
    return out


DATA["kd"] = build_kd(DATA["khoi_dong"])
DATA["cp"] = build_cp(DATA["chup"])


def fmt(text):
    def sub(m):
        return DATA[m.group(1)][m.group(2)]
    return REF.sub(sub, text)


def plain(text):
    return re.sub(r"\*\*(.+?)\*\*|`(.+?)`", lambda m: m.group(1) or m.group(2), fmt(text))


def png_size(path):
    with open(path, "rb") as f:
        head = f.read(24)
    return struct.unpack(">II", head[16:24])


def add_highlight(run):
    rpr = run._r.get_or_add_rPr()
    hl = etree.SubElement(rpr, qn("a:highlight"))
    clr = etree.SubElement(hl, qn("a:srgbClr"))
    clr.set("val", WARN_BG)
    fill = rpr.find(qn("a:solidFill"))
    if fill is not None:
        rpr.remove(hl)
        fill.addnext(hl)


def add_runs(p, text, size, color=INK, bold=False):
    for part in TOKEN.split(fmt(text)):
        if not part:
            continue
        if part.startswith("**"):
            add_runs_raw(p, part[2:-2], size, color, True)
        else:
            add_runs_raw(p, part, size, color, bold)


def add_runs_raw(p, text, size, color, bold):
    for part in TOKEN.split(text):
        if not part:
            continue
        r = p.add_run()
        f = r.font
        f.size = Pt(size)
        f.color.rgb = color
        f.bold = bold
        f.name = FONT
        if part.startswith("`"):
            r.text = part[1:-1]
            f.name = MONO
            f.size = Pt(size)
        elif PLACEHOLDER.fullmatch(part):
            r.text = part
            f.bold = True
            f.color.rgb = WARN
            add_highlight(r)
        else:
            r.text = part


def set_bullet(p, level_indent=0.28):
    pPr = p._p.get_or_add_pPr()
    pPr.set("marL", str(int(Inches(level_indent))))
    pPr.set("indent", str(-int(Inches(level_indent))))
    for tag in ("a:buNone", "a:buChar", "a:buAutoNum"):
        el = pPr.find(qn(tag))
        if el is not None:
            pPr.remove(el)
    clr = etree.SubElement(pPr, qn("a:buClr"))
    c = etree.SubElement(clr, qn("a:srgbClr"))
    c.set("val", "1F5AA6")
    bu = etree.SubElement(pPr, qn("a:buChar"))
    bu.set("char", "•")


def textbox(slide, x, y, w, h, paras, size=BODY_PT, color=INK, bullets=False,
            anchor=MSO_ANCHOR.TOP, align=PP_ALIGN.LEFT, space=6, line=1.0, margin=0.05):
    tb = slide.shapes.add_textbox(Inches(x), Inches(y), Inches(w), Inches(h))
    tf = tb.text_frame
    tf.word_wrap = True
    tf.vertical_anchor = anchor
    tf.margin_left = tf.margin_right = Inches(margin)
    tf.margin_top = tf.margin_bottom = Inches(0.03)
    if isinstance(paras, str):
        paras = [paras]
    for i, item in enumerate(paras):
        opts = {}
        if isinstance(item, tuple):
            item, opts = item
        p = tf.paragraphs[0] if i == 0 else tf.add_paragraph()
        p.alignment = opts.get("align", align)
        p.space_after = Pt(opts.get("space", space))
        p.line_spacing = line
        add_runs(p, item, opts.get("size", size), opts.get("color", color), opts.get("bold", False))
        if opts.get("bullet", bullets):
            set_bullet(p)
    return tb


def rect(slide, x, y, w, h, fill=LIGHT, line=None, shape=MSO_SHAPE.ROUNDED_RECTANGLE, radius=0.06, lw=1.0):
    s = slide.shapes.add_shape(shape, Inches(x), Inches(y), Inches(w), Inches(h))
    if fill is None:
        s.fill.background()
    else:
        s.fill.solid()
        s.fill.fore_color.rgb = fill
    if line is None:
        s.line.fill.background()
    else:
        s.line.color.rgb = line
        s.line.width = Pt(lw)
    s.shadow.inherit = False
    if shape == MSO_SHAPE.ROUNDED_RECTANGLE:
        s.adjustments[0] = radius
    return s


def shape_text(s, paras, size=SMALL_PT, color=INK, align=PP_ALIGN.CENTER, anchor=MSO_ANCHOR.MIDDLE, bold=False, space=2):
    tf = s.text_frame
    tf.word_wrap = True
    tf.vertical_anchor = anchor
    tf.margin_left = tf.margin_right = Inches(0.1)
    tf.margin_top = tf.margin_bottom = Inches(0.04)
    if isinstance(paras, str):
        paras = [paras]
    for i, item in enumerate(paras):
        opts = {}
        if isinstance(item, tuple):
            item, opts = item
        p = tf.paragraphs[0] if i == 0 else tf.add_paragraph()
        p.alignment = opts.get("align", align)
        p.space_after = Pt(space)
        add_runs(p, item, opts.get("size", size), opts.get("color", color), opts.get("bold", bold))


def code_box(slide, x, y, w, lines, size=16):
    h = 0.16 + len(lines) * 0.29
    s = rect(slide, x, y, w, h, fill=RGBColor(0xF1, 0xF4, 0xF9), line=LINE, radius=0.04)
    tf = s.text_frame
    tf.word_wrap = False
    tf.vertical_anchor = MSO_ANCHOR.MIDDLE
    tf.margin_left = Inches(0.14)
    tf.margin_top = tf.margin_bottom = Inches(0.05)
    for i, ln in enumerate(lines):
        p = tf.paragraphs[0] if i == 0 else tf.add_paragraph()
        p.alignment = PP_ALIGN.LEFT
        p.space_after = Pt(0)
        r = p.add_run()
        r.text = ln
        r.font.name = MONO
        r.font.size = Pt(size)
        r.font.color.rgb = INK
    return h


PANEL1, PANEL2, PANEL3 = (0, 0, 735, 720), (735, 0, 1410, 720), (1410, 0, 2100, 720)


def picture_crop(slide, name, box, x, y, w):
    from io import BytesIO
    from PIL import Image
    img = Image.open(IMG / name).crop(box)
    buf = BytesIO()
    img.save(buf, "PNG")
    buf.seek(0)
    h = w * img.height / img.width
    slide.shapes.add_picture(buf, Inches(x), Inches(y), Inches(w), Inches(h))
    return w, h


def picture(slide, name, x, y, w=None, h=None):
    path = IMG / name
    pw, ph = png_size(path)
    if w is not None:
        h = w * ph / pw
    else:
        w = h * pw / ph
    slide.shapes.add_picture(str(path), Inches(x), Inches(y), Inches(w), Inches(h))
    return w, h


def chip(slide, x, y, w, h, big, small, big_pt=24):
    s = rect(slide, x, y, w, h, fill=LIGHT, line=None)
    tf = s.text_frame
    tf.word_wrap = True
    tf.vertical_anchor = MSO_ANCHOR.MIDDLE
    tf.margin_left = tf.margin_right = Inches(0.12)
    p = tf.paragraphs[0]
    p.alignment = PP_ALIGN.LEFT
    p.space_after = Pt(1)
    add_runs(p, big, big_pt, ACCENT, True)
    p2 = tf.add_paragraph()
    p2.alignment = PP_ALIGN.LEFT
    add_runs(p2, small, SMALL_PT, GRAY)
    return s


def table(slide, x, y, col_w, rows, header=True, size=SMALL_PT, row_h=0.45, first_col_bold=False):
    shape = slide.shapes.add_table(len(rows), len(col_w), Inches(x), Inches(y), Inches(sum(col_w)), Inches(row_h * len(rows)))
    tbl = shape.table
    tblPr = tbl._tbl.tblPr
    for attr in ("bandRow", "firstRow"):
        tblPr.set(attr, "0")
    style = tblPr.find(qn("a:tableStyleId"))
    if style is not None:
        style.text = "{5940675A-B579-460E-94D1-54222C63F5DA}"
    for j, cw in enumerate(col_w):
        tbl.columns[j].width = Inches(cw)
    for i, row in enumerate(rows):
        tbl.rows[i].height = Inches(row_h)
        for j, val in enumerate(row):
            c = tbl.cell(i, j)
            c.vertical_anchor = MSO_ANCHOR.MIDDLE
            c.margin_left = c.margin_right = Inches(0.1)
            c.margin_top = c.margin_bottom = Inches(0.04)
            is_head = header and i == 0
            c.fill.solid()
            c.fill.fore_color.rgb = ACCENT if is_head else (LIGHT if i % 2 == 0 else WHITE)
            tf = c.text_frame
            tf.word_wrap = True
            p = tf.paragraphs[0]
            add_runs(p, val, size, WHITE if is_head else INK, bold=is_head or (first_col_bold and j == 0))
            tcPr = c._tc.get_or_add_tcPr()
            for side in ("a:lnL", "a:lnR", "a:lnT", "a:lnB"):
                ln = etree.SubElement(tcPr, qn(side))
                ln.set("w", "9525")
                sf = etree.SubElement(ln, qn("a:solidFill"))
                cc = etree.SubElement(sf, qn("a:srgbClr"))
                cc.set("val", "C9D3E0")
            fill = tcPr.find(qn("a:solidFill"))
            if fill is not None:
                tcPr.remove(fill)
                tcPr.append(fill)
    return shape


prs = Presentation()
prs.slide_width = Inches(W)
prs.slide_height = Inches(H)
BLANK = prs.slide_layouts[6]
NOTES = {}


def new_slide(title, notes, number, cover=False):
    s = prs.slides.add_slide(BLANK)
    bg = s.background.fill
    bg.solid()
    bg.fore_color.rgb = BG
    if not cover:
        rect(s, 0, 0.32, 0.22, 0.72, fill=ACCENT, shape=MSO_SHAPE.RECTANGLE)
        textbox(s, 0.5, 0.28, 12.3, 0.8, [(title, {"bold": True})], size=TITLE_PT, anchor=MSO_ANCHOR.MIDDLE)
        textbox(s, 12.2, 7.0, 0.8, 0.4, str(number), size=SMALL_PT, color=GRAY, align=PP_ALIGN.RIGHT)
    s.notes_slide.notes_text_frame.text = notes_text(notes)
    NOTES[number] = notes_text(notes)
    return s


def notes_text(t):
    return "\n\n".join(plain(p.strip()) for p in t.strip().split("\n\n"))


def section_label(slide, x, y, text, w=6.0):
    textbox(slide, x, y, w, 0.4, [(text, {"bold": True, "color": ACCENT})], size=BODY_PT)


# ---------------------------------------------------------------- 1
s = new_slide("", """
Em chào thầy và các bạn. Nhóm em báo cáo đề tài tối ưu hiệu năng ứng dụng BillLocket, một ứng dụng nhật ký chi tiêu có ảnh hóa đơn, chạy hoàn toàn offline.

Câu hỏi của nhóm rất đơn giản: người dùng ghi chép nhiều năm thì app có chậm dần không; mở app, bấm Lưu và chụp nhiều hóa đơn liên tiếp có phải chờ không.

Bài nói khoảng mười lăm phút. Nhóm bắt đầu bằng bức tranh tổng thể và cách đo, rồi trình bày kết quả theo ba việc người dùng làm, tiếp đến là phần demo năm phút và kết luận. Ba thành viên đều làm chủ toàn bộ nội dung và có thể trả lời bất kỳ phần nào.
""", 1, cover=True)
rect(s, 0, 0, W, 0.16, fill=ACCENT, shape=MSO_SHAPE.RECTANGLE)
textbox(s, 0.8, 0.6, 11.7, 0.5, "Học viện Kỹ thuật Mật mã · Môn Tối ưu phần mềm ứng dụng di động", size=BODY_PT, color=GRAY)
textbox(s, 0.8, 1.35, 11.7, 1.9,
        [("Khảo sát và tối ưu hiệu năng ứng dụng quản lý chi tiêu offline-first BillLocket khi dữ liệu tăng cao", {"bold": True})],
        size=38, anchor=MSO_ANCHOR.TOP, line=0.95)
textbox(s, 0.8, 3.2, 11.7, 0.9, [("Dùng nhiều năm vẫn nhanh. Mở app, bấm Lưu và chụp hóa đơn không phải chờ.", {"color": ACCENT, "bold": True})], size=24)
rect(s, 0.8, 4.2, 11.7, 2.3, fill=LIGHT)
textbox(s, 1.05, 4.35, 11.2, 2.0, [
    "**GVHD:** ThS. Lê Bá Cường",
    "**Nhóm** {nhom.so_nhom} · báo cáo {nhom.ngay}",
    "**Thành viên:** {nhom.tv1}  ·  {nhom.tv2}  ·  {nhom.tv3}",
    "**Máy đo:** {nhom.may}",
], size=BODY_PT, space=8)

# ---------------------------------------------------------------- 2
s = new_slide("Bức tranh tổng thể: nhóm tập trung ở đâu", """
Trước khi vào chi tiết, em xin vẽ bức tranh tổng thể. Hiệu năng của một ứng dụng di động không phải một con số. Nó gồm tám mảng: khởi động, dữ liệu cục bộ, luồng phản ứng, dựng hình, bộ nhớ, mạng, năng lượng và kích thước ứng dụng.

BillLocket là ứng dụng offline-first. Mọi giao dịch nằm trên máy người dùng, không có máy chủ lọc và tổng hợp hộ. Vì vậy chi phí tăng theo số giao dịch và rơi đúng vào hai lúc: lúc mở app và lúc thao tác.

Nhóm chọn ba ô viền xanh: dữ liệu cục bộ, luồng phản ứng và khởi động. Các ô màu xám là mảng nhóm chỉ đo để kiểm chứng, như frame time và heap. Mạng và năng lượng nằm ngoài phạm vi, vì app không dùng mạng cho dữ liệu chính.

Trong phần trình bày, nhóm tổ chức theo ba việc của người dùng: dùng nhiều năm vẫn nhanh; mở app và bấm Lưu không phải chờ; và tối ưu trải nghiệm khi chụp nhiều hóa đơn.
""", 2)
img_w = 11.0
iw, ih = png_size(IMG / "buc-tranh-tong-the.png")
img_h = img_w * ih / iw
ix, iy = (W - img_w) / 2, 1.62
picture(s, "buc-tranh-tong-the.png", ix, iy, w=img_w)
box = rect(s, ix + img_w * 0.012, iy + img_h * 0.100, img_w * 0.738, img_h * 0.395, fill=None, line=ACCENT, shape=MSO_SHAPE.RECTANGLE, lw=3.5)
box.line.dash_style = 4
tag = rect(s, ix + img_w * 0.012, 1.17, 8.6, 0.4, fill=ACCENT, radius=0.2)
shape_text(tag, "Trọng tâm: dữ liệu cục bộ · luồng phản ứng · khởi động · chụp hóa đơn", size=SMALL_PT, color=WHITE, bold=True)
textbox(s, 0.6, iy + img_h + 0.08, 12.1, 0.45,
        "Việc 1 “Nhiều năm vẫn nhanh” · Việc 2 “Mở app, bấm Lưu” · Việc 3 “Chụp hóa đơn liền tay & gắn vị trí”.",
        size=SMALL_PT, color=GRAY)

# ---------------------------------------------------------------- 3
s = new_slide("Bài toán có thật: app cùng loại chậm khi dữ liệu lớn", """
Đây không phải bài toán nhóm tự đặt. Cashew là app quản lý chi tiêu mã nguồn mở, offline, dùng SQLite, giống BillLocket nhất. Trong issue số một nghìn không trăm chín mươi, người dùng báo thêm một giao dịch bị trễ khoảng một giây ở vài nghìn giao dịch, và vẫn lag nặng ở khoảng mười ba nghìn giao dịch.

Tác giả chỉ ra ba nguyên nhân. Một, bảng giao dịch không có index phụ. Hai, truy vấn danh sách không giới hạn, kèm năm phép JOIN. Ba, sáu mươi hai luồng dữ liệu cùng chạy lại sau mỗi lần ghi.

Simplifi, một app có máy chủ, cũng chậm đến mức không dùng được sau khoảng ba mươi sáu nghìn giao dịch. Nhân viên hỗ trợ khuyên người dùng giới hạn lịch sử.

Cả ba nguyên nhân của Cashew đều có trong BillLocket trước tối ưu. Đo trên máy thật, BillLocket cũ ở năm mươi nghìn giao dịch mất khoảng mười hai giây mỗi lần lưu rồi tính lại. Nhóm đã sửa đúng các lỗi này và đo theo quy mô.
""", 3)
rect(s, 0.6, 1.3, 7.55, 1.95, fill=LIGHT)
textbox(s, 0.8, 1.38, 7.2, 1.8, [
    ("Cashew #1090 (mã nguồn mở, offline, SQLite)", {"bold": True, "color": ACCENT}),
    ("Thêm giao dịch trễ **~1 s** ở vài nghìn giao dịch", {"bullet": True}),
    ("Vẫn lag nặng ở ~13.000 giao dịch, 62 ví", {"bullet": True}),
    ("Cashew mới thêm index ngày 24/11/2026", {"bullet": True}),
], size=BODY_PT, space=5)
rect(s, 8.4, 1.3, 4.35, 1.95, fill=LIGHT)
textbox(s, 8.6, 1.38, 4.0, 1.8, [
    ("Simplifi (có máy chủ)", {"bold": True, "color": ACCENT}),
    ("Chậm “không dùng được” sau **~36.000** giao dịch", {"bullet": True}),
    ("Hỗ trợ khuyên giới hạn lịch sử", {"bullet": True}),
], size=BODY_PT, space=5)
table(s, 0.6, 3.5, [6.1, 6.05], [
    ["Nguyên nhân ở Cashew", "BillLocket đã sửa"],
    ["Bảng giao dịch không có index phụ", "Index đúng thứ tự `ORDER BY`, FTS4 cho tìm kiếm"],
    ["Truy vấn không giới hạn (`LIMIT 100000`)", "Keyset + `LIMIT`, Paging 3"],
    ["62 stream chạy lại sau mỗi lần ghi", "Truy vấn hẹp + `distinctUntilChanged`"],
], size=SMALL_PT + 1, row_h=0.56)
band = rect(s, 0.6, 5.85, 12.15, 1.15, fill=ACCENT)
shape_text(band, [
    ("BillLocket sửa đúng các lỗi này và đo theo quy mô.", {"size": 24, "bold": True}),
    ("BillLocket cũ, máy thật, 50k giao dịch: {s8f.refresh_old_50k} ms mỗi lần lưu rồi tính lại", {"size": SMALL_PT + 2}),
], color=WHITE, space=4)

# ---------------------------------------------------------------- 4
s = new_slide("Mô hình người dùng và ngưỡng chuẩn (KPI)", """
Nhóm mô hình hóa người dùng như sau. Người ghi chép kỹ ghi khoảng chín khoản mỗi ngày, tức khoảng hai trăm tám mươi giao dịch mỗi tháng. Con số này không đổi. Cái tăng lên là số năm lịch sử.

Vì vậy nhóm có bốn bộ dữ liệu: một nghìn giao dịch là một năm, mười nghìn là ba năm, hai mươi nghìn là sáu năm và là bộ dùng để demo, năm mươi nghìn là mười lăm năm. Bộ cuối chỉ là giới hạn trên để kiểm thử chịu tải, nhóm không gọi đó là người dùng điển hình.

Bên phải là KPI. Nhóm không tự đặt mục tiêu mà lấy ngưỡng của Android vitals: khởi động lạnh từ năm giây là chậm, một khung hình là mười sáu phẩy bảy mili giây ở sáu mươi héc. Với lưu giao dịch, nhóm đặt mốc một trăm mili giây để có cảm giác tức thì, trong khi Cashew bị chê ở mức một giây.
""", 4)
section_label(s, 0.6, 1.25, "Lịch sử dài ra theo năm, mật độ giữ ~280 giao dịch/tháng", w=7.0)
table(s, 0.6, 1.8, [1.35, 1.55, 3.95], [
    ["Lịch sử", "Giao dịch", "Vai trò"],
    ["1 năm", "1.000", "D1: người dùng phổ thông"],
    ["3 năm", "10.000", "D2: mốc chính"],
    ["6 năm", "20.000", "D2b: bộ dùng để demo"],
    ["15 năm", "50.000", "D3: giới hạn trên, chịu tải"],
], size=BODY_PT - 2, row_h=0.6)
textbox(s, 0.6, 5.0, 6.9, 1.8, [
    ("Mỗi tháng người dùng vẫn chỉ ghi ~280 khoản. Cái tăng lên là **số năm lịch sử**.", {"bullet": True}),
    ("~30% giao dịch có 1–3 ảnh hóa đơn.", {"bullet": True}),
    ("50k không phải người dùng điển hình.", {"bullet": True}),
], size=BODY_PT - 1, space=6)
section_label(s, 7.9, 1.25, "KPI theo Android vitals", w=4.8)
table(s, 7.9, 1.8, [3.1, 1.75], [
    ["Thao tác", "Ngưỡng"],
    ["Khởi động lạnh", "< 5 s"],
    ["Một khung hình (60 / 120 Hz)", "16,7 / 8,3 ms"],
    ["Lưu một giao dịch", "≤ 100 ms"],
    ["Tìm kiếm", "≤ 1 s"],
    ["Chụp → sẵn sàng chụp tiếp", "≤ 1 s"],
], size=SMALL_PT + 1, row_h=0.58)
textbox(s, 7.9, 5.45, 4.85, 1.2, "Nguồn: Android vitals (App startup time, Slow rendering); Nielsen (0,1 s tức thì; 1 s liền mạch); Doherty (≤ 400 ms giữ nhịp).",
        size=SMALL_PT, color=GRAY)

# ---------------------------------------------------------------- 5
s = new_slide("Bộ test và cách đo: lặp lại, tách từng kỹ thuật", """
Thầy yêu cầu thực nghiệm phải có bộ test, đo lặp và có đồ thị. Nhóm có bốn lớp.

Một, đo khởi động: Macrobenchmark trên emulator, còn trên máy thật dùng am start -W vì Macrobenchmark không chạy được trên ColorOS. Mỗi cấu hình mười lần, bỏ lần đầu, báo trung vị và min max. Hai, test truy vấn thuần Repository (hai làm nóng, bảy lần đo) và hai script đo chụp hóa đơn cùng vị trí đến muộn trên máy thật.

Ba, PerfFlags: sáu công tắc bật tắt từng kỹ thuật ngay trong một bản cài, kể cả công tắc Chụp ảnh CŨ và MỚI, cùng máy, cùng dữ liệu sinh từ seed bốn mươi hai. Đồ thị bên phải là kết quả năm bước R0 đến R4 ở một nghìn giao dịch trên emulator.

Bốn, test tương đương kết quả PageParityTest, CalendarFlowTest, CaptureOptimizedFlowTest, để chứng minh nhanh hơn mà không sai. Ngoài ra có EXPLAIN QUERY PLAN và bộ đếm phát lại Flow làm bằng chứng. Số chính thức đo trên máy thật realme RMX3370.
""", 5)
textbox(s, 0.6, 1.3, 6.3, 5.5, [
    ("**Khởi động lạnh**: Macrobenchmark (emulator), `am start -W` (máy thật); 10 lần, bỏ lần 1, trung vị + min–max", {"bullet": True}),
    ("**Test truy vấn & chụp ảnh**: S8 (2 làm nóng + 7 đo); script chụp liên tiếp (5 lượt × 5 bấm) và vị trí đến muộn", {"bullet": True}),
    ("**PerfFlags**: 6 công tắc (gồm Chụp ảnh CŨ/MỚI) trên cùng một APK, cùng dữ liệu (`Random(42)`)", {"bullet": True}),
    ("**Test tương đương**: `PageParityTest`, `CalendarFlowTest`, `CaptureOptimizedFlowTest`", {"bullet": True}),
    ("**Bằng chứng**: `EXPLAIN QUERY PLAN`, bộ đếm `Flow`, `PerfMemory`", {"bullet": True}),
], size=BODY_PT, space=12)
pw, ph = picture(s, "do-thi-bang-b-tim-kiem.png", 7.15, 1.3, w=5.6)
textbox(s, 7.15, 1.3 + ph + 0.05, 5.6, 0.9,
        "Mỗi bước R0 → R4 chỉ bật thêm một kỹ thuật (emulator, D1)", size=SMALL_PT, color=GRAY)
chip(s, 7.15, 5.15, 5.6, 1.15, "Máy thật", "{nhom.may}")

# ---------------------------------------------------------------- 6
s = new_slide("Dùng app nhiều năm vẫn nhanh (1/2): lịch sử và widget", """
Việc thứ nhất: dùng nhiều năm app vẫn phải nhanh. Số đo là của máy thật realme RMX3370, bản debug, cơ sở dữ liệu trong bộ nhớ, trung vị bảy lần sau hai lần làm nóng, nên chỉ so sánh tương đối.

Vấn đề: bản cũ mở lịch sử hay widget đều nạp cả bảng giao dịch kèm ảnh vào RAM rồi mới lọc bằng Kotlin.

Nguyên lý: nếu ORDER BY khớp thứ tự index thì SQLite đi dọc index và dừng ngay sau LIMIT. Keyset dùng con trỏ là cặp occurred_at và id của dòng cuối, thay cho OFFSET vốn phải đọc rồi bỏ các dòng phía trước.

Số đo: mở lịch sử ở năm mươi nghìn giao dịch giảm từ bốn nghìn chín trăm tám mươi mốt xuống ba mươi bốn mili giây, giảm chín mươi chín phẩy ba phần trăm. Từ một nghìn lên năm mươi nghìn, bản cũ chậm đi năm mươi tám lần, bản mới gần như phẳng. Widget từ năm nghìn sáu trăm xuống khoảng một mili giây. Lịch tháng ít khác biệt vì đã giới hạn theo tháng. Bằng chứng là EXPLAIN QUERY PLAN: không còn TEMP B-TREE.
""", 6)
section_label(s, 0.6, 1.2, "Vấn đề → nguyên lý → sửa ở đâu", w=7.3)
textbox(s, 0.6, 1.62, 7.6, 2.1, [
    ("**Vấn đề:** `page()` và widget nạp cả bảng vào RAM rồi lọc: O(N)", {"bullet": True}),
    ("**Nguyên lý:** `ORDER BY` khớp index, keyset thay `OFFSET`, dừng ngay sau `LIMIT`", {"bullet": True}),
    ("**Sửa ở:** `TransactionPageQuery.kt`, `Daos.kt`, `TransactionRepositoryImpl.kt`", {"bullet": True}),
], size=BODY_PT - 2, space=5)
code_box(s, 0.6, 3.8, 7.3, [
    "WHERE t.occurred_at < ?",
    "   OR (t.occurred_at = ? AND t.id < ?)",
    "ORDER BY t.occurred_at DESC, t.id DESC",
    "LIMIT 51   -- trang 50 dòng + 1 để biết còn trang",
])
rect(s, 0.6, 5.3, 7.3, 0.95, fill=RGBColor(0xF1, 0xF4, 0xF9), line=LINE, radius=0.04)
textbox(s, 0.7, 5.32, 7.1, 0.9, [
    ("**EQP trước:** `SEARCH … index_deleted_at` + `TEMP B-TREE`", {"space": 2}),
    ("**EQP sau:** `SCAN t USING INDEX occurred_at_id`, hết `TEMP B-TREE`", {"space": 0}),
], size=SMALL_PT, anchor=MSO_ANCHOR.MIDDLE)
picture_crop(s, "do-thi-may-that-theo-n.png", PANEL1, 8.45, 1.2, w=4.3)
textbox(s, 8.45, 5.5, 4.3, 0.7, "Mở lịch sử `page(all, 50)`, máy thật, bản debug. Xám: cũ, xanh: mới", size=SMALL_PT, color=GRAY)
chip(s, 0.6, 6.4, 3.55, 0.9, "{s8f.page_old_50k} → {s8f.page_new_50k} ms", "mở lịch sử, 50k, {s8f.pct_page}", big_pt=20)
chip(s, 4.3, 6.4, 3.6, 0.9, "{s8f.widget_old_50k} → {s8f.widget_new_50k} ms", "widget ảnh mới nhất, 50k", big_pt=20)
chip(s, 8.45, 6.4, 3.7, 0.9, "cũ ×{s8f.x_page_old} · mới ×{s8f.x_page_new}", "tăng từ 1k lên 50k", big_pt=20)

# ---------------------------------------------------------------- 7
s = new_slide("Dùng app nhiều năm vẫn nhanh (2/2): tìm “tien dien”", """
Tình huống tiếp: người dùng sáu năm muốn tìm hóa đơn tiền điện và gõ không dấu, "tien dien".

Vấn đề: bản cũ tìm bằng String contains trên cả danh sách trong RAM. Vừa quét cả bảng, vừa không khớp "tien dien" với "Tiền điện".

Nguyên lý: FTS4 là chỉ mục đảo, mỗi từ trỏ tới danh sách giao dịch chứa từ đó. Nhóm tự chuẩn hóa: chữ thường, đổi đ thành d, tách dấu bằng NFD rồi bỏ dấu, cả khi ghi chỉ mục lẫn khi tìm. Paging 3 dùng PagingSource keyset tự viết nên cuộn sâu không chậm dần.

Số đo máy thật ở năm mươi nghìn giao dịch, với từ khóa không có trong dữ liệu: bản cũ sáu nghìn năm trăm bốn mươi mili giây, LIKE chín mươi mốt, FTS4 ba mươi mốt. Ở hai mươi nghìn giao dịch, tức sáu năm, bản cũ đã mất hơn một giây. Paging trên emulator: mỗi trang hai mươi đến bốn mươi bảy mili giây, không tăng theo độ sâu; số máy thật còn đang đo.
""", 7)
section_label(s, 0.6, 1.2, "Vấn đề → nguyên lý → sửa ở đâu", w=7.3)
textbox(s, 0.6, 1.62, 7.6, 2.1, [
    ("**Vấn đề:** bản cũ không tìm được “tien dien” cho “Tiền điện”, lại quét cả bảng", {"bullet": True}),
    ("**Nguyên lý:** FTS4 = chỉ mục đảo; bỏ dấu (NFD, `đ → d`) khi ghi và khi tìm", {"bullet": True}),
    ("**Sửa ở:** `SearchText.kt`, `TransactionPageQuery.kt`, `TransactionPagingSource.kt`", {"bullet": True}),
], size=BODY_PT - 2, space=5)
code_box(s, 0.6, 3.8, 7.3, [
    "val lower = text.lowercase().replace('đ', 'd')",
    "val nfd = Normalizer.normalize(lower, NFD)",
    "return marks.replace(nfd, \"\")  // → tien dien",
])
rect(s, 0.6, 5.0, 7.3, 1.2, fill=RGBColor(0xF1, 0xF4, 0xF9), line=LINE, radius=0.04)
textbox(s, 0.7, 5.02, 7.1, 1.16, [
    ("Paging 3: mỗi trang **{em.paging_range} ms**, không tăng theo độ sâu (emulator)", {"space": 3}),
    ("Từng trang trên máy thật chưa đo (ngoài S8)", {"space": 0}),
], size=SMALL_PT, anchor=MSO_ANCHOR.MIDDLE)
picture_crop(s, "do-thi-may-that-theo-n.png", PANEL2, 8.6, 1.2, w=4.0)
textbox(s, 8.45, 5.55, 4.3, 0.7, "Tìm từ không có trong dữ liệu, máy thật, bản debug. Xám: cũ, xanh: mới", size=SMALL_PT, color=GRAY)
chip(s, 0.6, 6.4, 4.4, 0.9, "{s8f.none_old_50k} → {s8f.none_like_50k} → {s8f.none_fts_50k} ms", "từ không có, 50k: cũ → LIKE → FTS4", big_pt=20)
chip(s, 5.15, 6.4, 2.75, 0.9, "{s8f.cafe_old_50k} → {s8f.cafe_fts_50k} ms", "“cafe”, 50k: cũ → FTS4", big_pt=20)
chip(s, 8.45, 6.4, 3.7, 0.9, "{s8f.none_old_20k} → {s8f.none_fts_20k} ms", "từ không có, 20k (6 năm)", big_pt=20)

# ---------------------------------------------------------------- 8
s = new_slide("Mở app và bấm Lưu không phải chờ", """
Việc thứ hai: mở app buổi sáng và ghi ly cà phê.

Mở app. Nhóm đo khởi động lạnh trên máy thật ở hai mươi nghìn giao dịch, bằng am start -W, mười lần bỏ lần đầu. Macrobenchmark không chạy được trên ColorOS nên chỉ có số này. Kết quả: tối ưu dữ liệu không đổi khởi động, vì Home chỉ đọc một tháng; kết quả âm này nhóm ghi rõ. Bật R8 làm TTFD giảm hai mươi sáu phần trăm, từ sáu trăm lẻ sáu xuống bốn trăm bốn mươi tám mili giây, khoảng min max không chồng nhau. Đây là câu trả lời cho câu hỏi giảm dung lượng để làm gì: R8 mặc định tắt, bật lên thì app mở nhanh hơn, không chỉ nhẹ hơn. Khởi tạo trì hoãn không khác biệt đo được, nhóm giữ vì không hại. Baseline Profile không được ColorOS áp dụng nên chưa kết luận.

Bấm Lưu. Bản thân việc ghi gần như không đổi theo N. Cái chậm dần là phần tính lại: bản cũ ở năm mươi nghìn giao dịch mất mười hai phẩy hai giây mỗi lần lưu, đúng lỗi của Cashew, họ mất khoảng một giây ở vài nghìn giao dịch. Bản mới từ bốn mươi bốn đến chín mươi bốn mili giây, đạt KPI một trăm mili giây ở cả bốn mức.
""", 8)
section_label(s, 0.6, 1.2, "MỞ APP: khởi động lạnh, 20k", w=5.4)
table(s, 0.6, 1.62, [1.85, 1.65, 1.7], [
    ["Cấu hình", "TTID (ms)", "TTFD (ms)"],
    ["A0 Trước", "{kd.A0_ttid} ({kd.A0_ttid_r})", "{kd.A0_ttfd} ({kd.A0_ttfd_r})"],
    ["A1 + dữ liệu", "{kd.A1_ttid} ({kd.A1_ttid_r})", "{kd.A1_ttfd} ({kd.A1_ttfd_r})"],
    ["**A2a + R8**", "**{kd.A2a_ttid}** ({kd.A2a_ttid_r})", "**{kd.A2a_ttfd}** ({kd.A2a_ttfd_r})"],
    ["A2 + trì hoãn", "{kd.A2_ttid} ({kd.A2_ttid_r})", "{kd.A2_ttfd} ({kd.A2_ttfd_r})"],
    ["A3 + Baseline Profile*", "{kd.A3_ttid} ({kd.A3_ttid_r})", "{kd.A3_ttfd} ({kd.A3_ttfd_r})"],
], size=SMALL_PT, row_h=0.5)
textbox(s, 0.6, 4.95, 5.3, 2.0, [
    ("**R8: TTFD {kd.pct_r8_ttfd}, TTID {kd.pct_r8_ttid}**, khoảng min–max không chồng", {"bullet": True}),
    ("Dữ liệu, khởi tạo trì hoãn: không đổi (khoảng chồng)", {"bullet": True}),
    ("*ColorOS không áp dụng profile: chưa kết luận", {"bullet": True}),
], size=SMALL_PT + 1, space=4)
section_label(s, 6.0, 1.2, "BẤM LƯU", w=6.0)
picture_crop(s, "do-thi-may-that-theo-n.png", PANEL3, 6.0, 1.65, w=3.7)
textbox(s, 6.0, 5.52, 3.7, 0.4, "Máy thật, debug. Xám cũ, xanh mới", size=SMALL_PT, color=GRAY)
textbox(s, 9.9, 1.6, 2.9, 0.45, "Lưu rồi tính lại (ms)", size=SMALL_PT, color=GRAY)
table(s, 9.9, 2.05, [0.7, 1.1, 1.05], [
    ["N", "Cũ", "Mới"],
    ["1k", "{s8f.refresh_old_1k}", "{s8f.refresh_new_1k}"],
    ["10k", "{s8f.refresh_old_10k}", "{s8f.refresh_new_10k}"],
    ["20k", "{s8f.refresh_old_20k}", "{s8f.refresh_new_20k}"],
    ["50k", "{s8f.refresh_old_50k}", "{s8f.refresh_new_50k}"],
], size=SMALL_PT, row_h=0.5)
textbox(s, 9.9, 4.65, 2.9, 0.95, "Cũ ×{s8f.x_refresh_old}, mới ×{s8f.x_refresh_new} từ 1k lên 50k. KPI ≤ 100 ms: đạt ở cả 4 mức",
        size=SMALL_PT, color=GRAY)
band = rect(s, 6.0, 6.05, 6.75, 0.95, fill=ACCENT)
shape_text(band, [
    ("Ghi riêng ở 50k: {s8f.create_old_50k} → {s8f.create_new_50k} ms, không đổi theo N", {"size": SMALL_PT, "bold": True}),
    ("Chậm là phần tính lại: {s8f.refresh_old_50k} ms. Cashew: ~1 s", {"size": SMALL_PT, "bold": True}),
], color=WHITE, space=4)

# ---------------------------------------------------------------- 9
s = new_slide("Tối ưu chụp hóa đơn (1/2): mở nút sớm & chuẩn hóa nền", """
Việc thứ ba là tối ưu trải nghiệm khi chụp nhiều hóa đơn liên tiếp. Toàn bộ bản sửa đã gộp vào nhánh chính, có công tắc Chụp ảnh CŨ và MỚI trên cùng bản cài benchmark, đo trên máy thật RMX3370 ngày một tháng mười hai.

Ở chế độ cũ, nút chụp bị khóa suốt lúc CameraX ghi tệp và chuẩn hóa ảnh mười sáu mê-ga-pích-xen, mất trung vị một nghìn hai trăm bảy mươi chín mili giây, vượt ngưỡng một giây của Nielsen. Ảnh bị giải mã nguyên rồi xoay EXIF tạo bản sao thứ hai, tốn ba trăm năm mươi bảy mili giây và cộng chín mươi sáu mê-ga-bai native heap.

Ở chế độ mới, nút chụp mở lại ngay ở onCaptureStarted khi cảm biến đã chốt phơi sáng, hiện ô chờ nhỏ trên dải ảnh. Ghi tệp và chuẩn hóa chạy tuần tự ở nền qua Mutex nên không cộng dồn RAM, đồng thời giải mã gần kích thước đích bằng ImageDecoder và xoay sau khi thu nhỏ.

Kết quả: chụp đến sẵn sàng giảm sáu mươi ba phần trăm, còn bốn trăm bảy mươi mili giây. Bấm năm lần cách ba trăm mili giây tăng từ hai lên ba trên năm tấm ở cả năm lượt. Chuẩn hóa giảm ba mươi phần trăm còn hai trăm bốn mươi chín mili giây, bộ nhớ giảm hai mươi mốt phần trăm còn cộng bảy mươi sáu mê-ga-bai. Phần còn lại bốn trăm bảy mươi mili giây là thời gian CameraX lấy nét và đo sáng; nhóm chưa thử Zero Shutter Lag và ghi là hướng phát triển.
""", 9)
# Pipeline comparison: CŨ vs MỚI (both end cleanly at x = 12.75)
lbl_cu = rect(s, 0.6, 1.25, 0.95, 0.72, fill=GRAY, radius=0.12)
shape_text(lbl_cu, "CŨ", size=BODY_PT - 2, color=WHITE, bold=True)
cu_steps = [
    ("Bấm chụp", "khóa nút", 2.0, LIGHT),
    ("CameraX ghi tệp", "vẫn khóa nút", 2.55, LIGHT),
    ("Giải mã 16 MP + xoay EXIF", "{cp.norm_ms_cu} ms · +{cp.mb_cu} MB", 3.45, ACCENT),
    ("Mở lại nút", "{cp.shot_ms_cu} ms", 2.09, ACCENT),
]
x = 1.7
for i, (a, b, w_box, fl) in enumerate(cu_steps):
    box = rect(s, x, 1.25, w_box, 0.72, fill=fl, line=None if fl == ACCENT else LINE)
    shape_text(box, [(a, {"bold": True}), (b, {})], size=SMALL_PT - 1, color=WHITE if fl == ACCENT else INK)
    x += w_box
    if i < len(cu_steps) - 1:
        rect(s, x + 0.05, 1.50, 0.22, 0.22, fill=GRAY, shape=MSO_SHAPE.RIGHT_ARROW)
        x += 0.32

lbl_moi = rect(s, 0.6, 2.12, 0.95, 0.72, fill=ACCENT, radius=0.12)
shape_text(lbl_moi, "MỚI", size=BODY_PT - 2, color=WHITE, bold=True)
moi_steps = [
    ("Bấm chụp", "lấy nét / đo sáng", 2.25, LIGHT),
    ("onCaptureStarted → MỞ NÚT", "{cp.shot_ms_moi} ms (chụp tiếp ngay)", 3.65, ACCENT),
    ("Chạy nền tuần tự (Mutex)", "ô chờ trên dải ảnh · {cp.norm_ms_moi} ms · +{cp.mb_moi} MB", 4.51, LIGHT),
]
x = 1.7
for i, (a, b, w_box, fl) in enumerate(moi_steps):
    box = rect(s, x, 2.12, w_box, 0.72, fill=fl, line=None if fl == ACCENT else ACCENT, lw=1.2)
    shape_text(box, [(a, {"bold": True}), (b, {})], size=SMALL_PT - 1, color=WHITE if fl == ACCENT else INK)
    x += w_box
    if i < len(moi_steps) - 1:
        rect(s, x + 0.05, 2.37, 0.22, 0.22, fill=ACCENT, shape=MSO_SHAPE.RIGHT_ARROW)
        x += 0.32

section_label(s, 0.6, 3.05, "Số đo trên máy thật RMX3370 (benchmark, cùng APK, 01/12/2026)", w=9.5)
table(s, 0.6, 3.48, [3.2, 2.15, 2.1, 1.35], [
    ["Chỉ số (ảnh 16 MP)", "Chế độ CŨ", "Chế độ MỚI", "Thay đổi"],
    ["Chụp→sẵn sàng (ms)", "{cp.shot_ms_cu} ({cp.shot_ms_cu_r})", "**{cp.shot_ms_moi}** ({cp.shot_ms_moi_r})", "**{cp.pct_shot}**"],
    ["Bấm 5 lần cách 300 ms", "{cp.photos_cu} tấm (5/5 lượt)", "**{cp.photos_moi} tấm** (5/5 lượt)", "+1 tấm"],
    ["Chuẩn hóa nền (ms)", "{cp.norm_ms_cu} ({cp.norm_ms_cu_r})", "**{cp.norm_ms_moi}** ({cp.norm_ms_moi_r})", "**{cp.pct_norm}**"],
    ["Đỉnh native heap", "+{cp.mb_cu} MB", "**+{cp.mb_moi} MB**", "**{cp.pct_mb}**"],
], size=SMALL_PT - 1, row_h=0.52, first_col_bold=True)

chip(s, 9.65, 3.48, 3.1, 1.05, "{cp.shot_ms_cu} → {cp.shot_ms_moi} ms", "chụp→sẵn sàng ({cp.pct_shot}, ≤ 1 s)", big_pt=20)
chip(s, 9.65, 4.68, 3.1, 1.05, "+{cp.mb_cu} → +{cp.mb_moi} MB", "native heap ({cp.pct_mb}, chuẩn hóa {cp.pct_norm})", big_pt=20)

band = rect(s, 0.6, 6.22, 12.15, 0.78, fill=LIGHT, line=LINE)
shape_text(band, "Phần còn lại ~{cp.shot_ms_moi} ms là thời gian CameraX tới onCaptureStarted (lấy nét/đo sáng); chưa thử ZERO_SHUTTER_LAG (hướng tiếp theo). “Tiếp tục” đợi ảnh nền xong; hủy nháp dọn sạch tệp tạm.",
           size=SMALL_PT - 1, color=INK, align=PP_ALIGN.LEFT)

# ---------------------------------------------------------------- 10
s = new_slide("Tối ưu chụp hóa đơn (2/2): sửa lỗi mất vị trí & gắn bù", """
Slide này tách rõ một lỗi chức năng đã sửa khỏi phần tối ưu khi vị trí đến muộn.

Bên trái là lỗi thật: chạm ra ngoài hộp thoại hỏi vị trí hoặc chọn Không vẫn chụp một lần làm lưu tắt vĩnh viễn, mà màn chụp không có nút bật lại nên mọi ảnh đều Chưa có vị trí. Nhóm sửa để chạm ra ngoài chỉ đóng hộp thoại và thêm chip Vị trí bật tắt ngay màn chụp. Sau sửa, trong nhà có Wi-Fi cả cũ và mới đều gắn vị trí một trăm phần trăm.

Bên phải là tối ưu vị trí đến muộn: giữ tọa độ phiên năm phút cho các hóa đơn cùng cửa hàng, thử lại nền tám lần cách nhau ba giây và tự gắn bù cho ảnh chờ. Thử tắt vị trí, chụp hai tấm, tám giây sau bật lại: cũ bỏ cuộc ngay nên không trên hai ảnh; mới gắn bù cả hai trên hai ảnh sau hai mươi lăm phẩy sáu đến hai mươi bảy phẩy bảy giây, tức khoảng mười lăm giây sau khi bật lại.

Ở dưới là hạn chế đo nhóm ghi trung thực: bấm qua adb, máy úp bàn ảnh tối, một máy với cỡ mẫu nhỏ, và không đo được frame hay jank trên ColorOS.
""", 10)
rect(s, 0.6, 1.3, 5.9, 4.55, fill=LIGHT, line=LINE)
section_label(s, 0.85, 1.45, "1. Lỗi thật đã sửa (khác tối ưu)", w=5.4)
textbox(s, 0.85, 1.92, 5.4, 2.75, [
    ("**Lỗi cũ:** chạm ra ngoài hộp thoại vị trí (hoặc chọn “Không, vẫn chụp”) lưu **TẮT vĩnh viễn**, màn chụp không có chỗ bật lại → mọi ảnh “Chưa có vị trí”.", {"bullet": True}),
    ("**Đã sửa:** chạm ra ngoài chỉ đóng hộp thoại (`DismissLocationConsent`); thêm chip **“Vị trí bật/tắt”** ngay thanh trên màn chụp.", {"bullet": True}),
    ("**Kết quả:** ở điều kiện thường (trong nhà, Wi-Fi), cả CŨ (10/10) và MỚI (15/15) đều gắn vị trí **100%**.", {"bullet": True}),
], size=SMALL_PT + 1, space=6)
tag_bug = rect(s, 0.85, 4.92, 5.4, 0.72, fill=WHITE, line=ACCENT)
shape_text(tag_bug, "Điều kiện thường (sau sửa): CŨ 100% · MỚI 100%", size=BODY_PT - 2, color=ACCENT, bold=True)

rect(s, 6.85, 1.3, 5.9, 4.55, fill=LIGHT, line=LINE)
section_label(s, 7.1, 1.45, "2. Tối ưu khi vị trí đến muộn", w=5.4)
textbox(s, 7.1, 1.92, 5.4, 2.75, [
    ("**Cơ chế MỚI:** giữ tọa độ phiên **5 phút** cho cùng cửa hàng (không lấy vị trí cũ nhiều ngày); thử lại nền **8 × 3 s** và tự gắn bù (`backfillSessionFix`).", {"bullet": True}),
    ("**Kịch bản đo:** tắt vị trí → chụp 2 tấm cách 2 s → 8 s sau bật lại → chờ 30 s.", {"bullet": True}),
    ("**Chế độ CŨ:** bỏ cuộc ngay → cả 2 ảnh “Chưa có vị trí”.", {"bullet": True}),
], size=SMALL_PT + 1, space=6)
tag_opt = rect(s, 7.1, 4.82, 5.4, 0.86, fill=ACCENT)
shape_text(tag_opt, [
    ("CŨ: {cp.late_cu} ảnh  →  MỚI: {cp.late_moi} ảnh gắn bù", {"size": BODY_PT - 1, "bold": True}),
    ("gắn bù sau {cp.late_range_s} s (≈ 15 s sau khi bật lại vị trí)", {"size": SMALL_PT - 1}),
], color=WHITE, space=2)

band = rect(s, 0.6, 6.08, 12.15, 0.85, fill=RGBColor(0xF1, 0xF4, 0xF9), line=LINE)
shape_text(band, "**Hạn chế đo chụp hóa đơn:** thao tác bấm qua `adb`, máy úp xuống bàn (ảnh tối), chỉ 1 máy (RMX3370), cỡ mẫu nhỏ (n = {cp.n_cu}/{cp.n_moi}; vị trí trễ n = 2); không đo được frame/jank vì Macrobenchmark không chạy trên ColorOS.",
           size=SMALL_PT - 1, color=INK, align=PP_ALIGN.LEFT)

# ---------------------------------------------------------------- 11
s = new_slide("Điểm khác biệt: chiều sâu, không làm lại project cũ", """
Thầy hỏi nhóm khác một câu rất đúng: khác gì project khóa trước. Nhóm trả lời bằng sáu điểm.

Một, FTS4 tiếng Việt không dấu: tự chuẩn hóa NFD và đổi đ thành d. Hai, PagingSource keyset tự viết thay cho bản mặc định của Room dùng OFFSET. Ba, EXPLAIN QUERY PLAN làm bằng chứng ở mức cơ sở dữ liệu.

Bốn, các kết quả âm có đo và tách bạch sửa lỗi với tối ưu: N7 bảng ảnh tính sẵn chỉ đỡ một phẩy hai lăm đến bốn mili giây nên không làm; N4 Strong Skipping đã bật sẵn; khởi tạo trì hoãn không đổi khởi động; ở luồng chụp tách riêng lỗi hộp thoại vị trí khỏi tối ưu mở nút và gắn bù.

Năm, đo theo quy mô từ một nghìn lên năm mươi nghìn giao dịch trên máy thật: bản cũ chậm năm mươi tám lần, bản mới gần như phẳng. Sáu, tách từng kỹ thuật bằng sáu cờ PerfFlags ngay trên cùng bản cài, kể cả công tắc Chụp ảnh cũ mới.
""", 11)
textbox(s, 0.6, 1.3, 12.1, 5.6, [
    ("**FTS4 tiếng Việt không dấu**: tự chuẩn hóa NFD + `đ → d`, không phụ thuộc tokenizer", {"bullet": True}),
    ("**`PagingSource` keyset tự viết**: thay `OFFSET` của Room; trang 1 → 40 phẳng", {"bullet": True}),
    ("**`EXPLAIN QUERY PLAN` làm bằng chứng**: hết `TEMP B-TREE`, đi theo index `occurred_at, id`", {"bullet": True}),
    ("**Kết quả âm & tách sửa lỗi khỏi tối ưu**: N7 ({em.n7_range} ms), N4 ({em.n4_skippable} skippable), khởi tạo trì hoãn ({kd.A2a_ttfd} vs {kd.A2_ttfd} ms); tách lỗi hộp thoại vị trí khỏi tối ưu chụp", {"bullet": True}),
    ("**Đo theo quy mô** 1k → 50k, máy thật: bản cũ ×{s8f.x_page_old}, bản mới ×{s8f.x_page_new}", {"bullet": True}),
    ("**Tách từng kỹ thuật** bằng 6 cờ `PerfFlags`: R8 giảm TTFD ({kd.pct_r8_ttfd}); chụp→sẵn sàng {cp.pct_shot}", {"bullet": True}),
], size=BODY_PT + 1, space=13)

# ---------------------------------------------------------------- 12
s = new_slide("Bài học cho developer: checklist cho app Android offline", """
Câu hỏi của thầy với nhóm giảm dung lượng APK là: tôi là developer, nghe xong tôi dùng được gì. Đây là bảy dòng nhóm rút ra, áp dụng cho bất kỳ app Android offline dùng Room và camera nào.

Một, danh sách dài thì dùng LIMIT và keyset, không dùng OFFSET sâu. Hai, ORDER BY phải khớp index, thêm cột id làm khóa phụ để hết sắp xếp tạm, và kiểm tra bằng EXPLAIN QUERY PLAN. Ba, tìm theo từ dùng FTS4 và chuẩn hóa dấu cả khi ghi lẫn khi tìm.

Bốn, tổng hợp bằng SUM và GROUP BY trong SQL, đừng gom bằng Kotlin. Năm, Flow của Room phát lại theo bảng: dùng truy vấn hẹp và distinctUntilChanged. Sáu, tách chụp ảnh khỏi xử lý nặng và GPS: mở khóa nút ở onCaptureStarted, chuẩn hóa nền qua Mutex, giải mã đúng kích thước rồi mới xoay. Bảy, đo theo N, lặp nhiều lần, so trung vị và phân biệt rõ sửa lỗi với tối ưu.
""", 12)
textbox(s, 0.6, 1.25, 12.1, 5.7, [
    ("**1.** Danh sách dài: `LIMIT` + keyset, không `OFFSET` sâu", {"space": 9}),
    ("**2.** `ORDER BY` khớp index (thêm `id` làm khóa phụ), kiểm tra bằng `EXPLAIN QUERY PLAN`", {"space": 9}),
    ("**3.** Tìm theo từ: FTS4, chuẩn hóa dấu khi ghi và khi tìm (`LIKE '%x%'` không dùng được index)", {"space": 9}),
    ("**4.** Tổng hợp bằng `SUM` / `GROUP BY` trong SQL, không gom bằng vòng lặp Kotlin", {"space": 9}),
    ("**5.** `Flow` của Room phát lại sau mỗi lần ghi: truy vấn hẹp + `distinctUntilChanged`", {"space": 9}),
    ("**6.** Chụp ảnh: mở nút ở `onCaptureStarted`, chuẩn hóa nền có `Mutex`, giải mã thu nhỏ rồi xoay, gắn bù vị trí ở nền", {"space": 9}),
    ("**7.** Đo lặp theo N, so trung vị / P90; viết test tương đương; tách rõ sửa lỗi UX với tối ưu", {"space": 9}),
], size=BODY_PT)

# ---------------------------------------------------------------- 13
s = new_slide("Demo: 5 đoạn (≤ 5 phút), 20.000 giao dịch, hai app cạnh nhau", """
Phần demo kéo dài tối đa năm phút, chạy năm đoạn chính trên cùng điện thoại với hai app BillLocket Trước và BillLocket cài song song, cùng hai mươi nghìn giao dịch. Mỗi đoạn mở bằng một câu theo khung vấn đề, công cụ, kỳ vọng.

Riêng đoạn bốn là chụp liền ba hóa đơn ở quầy thu ngân, kéo dài một phút rưỡi: dùng công tắc Chụp ảnh CŨ và MỚI trong màn Perf cùng toast chụp đến sẵn sàng, rồi chỉ chip Vị trí bật tắt và tình huống tắt bật vị trí trong Cài đặt nhanh. Nếu thiếu giờ còn ba phút, nhóm bỏ đoạn hai và phần tắt bật vị trí, giữ đoạn tìm kiếm, chụp liền ba hóa đơn và EXPLAIN QUERY PLAN. Nếu máy gặp sự cố sẽ chuyển ngay sang video quay sẵn.
""", 13)
demo = [
    ("1", "Tìm “tien dien” (1:00)",
     "Vấn đề: quét cả lịch sử, sai dấu · Công cụ: toast + Perf · Kỳ vọng: Trước chờ/thiếu, Sau ra ngay"),
    ("2", "Lướt lịch sử nhiều năm (0:45 — bỏ khi thiếu giờ)",
     "Vấn đề: nạp cả bảng vào RAM · Công cụ: Perf + ảnh Memory Profiler · Kỳ vọng: Trước dừng 200 dòng, Sau tải trang"),
    ("3", "Ghi thêm ly cà phê (0:45)",
     "Vấn đề: một lần ghi làm mọi màn hình tính lại · Công cụ: Perf sau lưu + slide 8 · Kỳ vọng: Sau mượt, đạt ≤ 100 ms"),
    ("4", "Chụp liền 3 hóa đơn & vị trí (1:30)",
     "Vấn đề: khóa nút ~1,28 s, mất vị trí khi trễ · Công cụ: công tắc Chụp ảnh CŨ/MỚI, toast, Cài đặt nhanh · Kỳ vọng: ~470 ms, chip bật/tắt, gắn bù"),
    ("5", "Vì sao nhanh: `EXPLAIN QUERY PLAN` (0:30)",
     "Vấn đề: cần bằng chứng, không chỉ cảm giác · Công cụ: `QueryPlanTest` · Kỳ vọng: hết `TEMP B-TREE`, đi theo index"),
]
for i, (n, head, body) in enumerate(demo):
    y = 1.2 + i * 1.06
    rect(s, 0.6, y, 12.15, 0.94, fill=LIGHT)
    b = rect(s, 0.75, y + 0.14, 0.66, 0.66, fill=ACCENT, shape=MSO_SHAPE.OVAL)
    shape_text(b, n, size=20, color=WHITE, bold=True)
    textbox(s, 1.58, y + 0.02, 11.0, 0.90, [
        (head, {"bold": True, "size": BODY_PT - 2, "space": 1}),
        (body, {"size": SMALL_PT - 1, "color": GRAY, "space": 0}),
    ], anchor=MSO_ANCHOR.MIDDLE)
textbox(s, 0.6, 6.58, 12.1, 0.45, "Tùy chọn (1:00): mở app · Khi thiếu giờ (≤ 3:00): giữ 1, 4A, 5 · Dự phòng: video quay sẵn hoặc đồ thị slide 6–10",
        size=SMALL_PT, color=GRAY)

# ---------------------------------------------------------------- 14
s = new_slide("Kết luận và hạn chế", """
Em xin kết luận theo ba việc người dùng. Một, nhiều năm vẫn nhanh: ở năm mươi nghìn giao dịch, mở lịch sử giảm chín mươi chín phẩy ba phần trăm và phẳng theo N; tìm không dấu dùng được. Hai, mở app và bấm Lưu: R8 giảm khởi động lạnh hai mươi sáu phần trăm; lưu rồi tính lại từ mười hai phẩy hai giây xuống chín mươi bốn mili giây, đạt KPI một trăm mili giây. Ba, chụp hóa đơn đã gộp: chụp đến sẵn sàng giảm sáu mươi ba phần trăm còn bốn trăm bảy mươi mili giây, chuẩn hóa nền giảm ba mươi phần trăm thời gian và hai mươi mốt phần trăm RAM, sửa lỗi mất vị trí và gắn bù hai trên hai ảnh khi vị trí trễ.

Về hạn chế: số S8 đo ở bản debug với DB trong bộ nhớ; trên ColorOS Macrobenchmark không chạy và Baseline Profile không áp dụng; đo chụp hóa đơn dùng adb khi máy úp bàn ảnh tối trên một máy, cỡ mẫu nhỏ, chưa thử Zero Shutter Lag; dung lượng ảnh ước tính một mê-ga-bai mỗi ảnh.

Em xin cảm ơn thầy và các bạn.
""", 14)
section_label(s, 0.6, 1.2, "Kết luận (đã gộp, số máy thật RMX3370)", w=5.9)
textbox(s, 0.6, 1.65, 6.0, 4.15, [
    ("**Nhiều năm vẫn nhanh:** mở lịch sử 50k {s8f.pct_page} ({s8f.page_old_50k} → {s8f.page_new_50k} ms); FTS4 từ không có {s8f.none_old_50k} → {s8f.none_fts_50k} ms", {"bullet": True}),
    ("**Mở app:** R8 làm TTFD {kd.pct_r8_ttfd} ({kd.A1_ttfd} → {kd.A2a_ttfd} ms)", {"bullet": True}),
    ("**Bấm Lưu:** lưu + tính lại 50k {s8f.refresh_old_50k} → {s8f.refresh_new_50k} ms (≤ 100 ms)", {"bullet": True}),
    ("**Chụp hóa đơn (đã gộp):** chụp→sẵn sàng {cp.shot_ms_cu} → {cp.shot_ms_moi} ms ({cp.pct_shot}); chuẩn hóa {cp.pct_norm}, RAM {cp.pct_mb}; vị trí trễ {cp.late_cu} → {cp.late_moi}", {"bullet": True}),
], size=SMALL_PT + 1, space=8)
section_label(s, 6.9, 1.2, "Hạn chế và hướng tiếp theo", w=5.8)
textbox(s, 6.9, 1.65, 5.85, 4.15, [
    ("**Bản debug, DB trong bộ nhớ** (S8): chỉ so tương đối", {"bullet": True}),
    ("**ColorOS:** Macrobenchmark không chạy (không có frame/jank); Baseline Profile không áp dụng, chưa kết luận", {"bullet": True}),
    ("**Đo chụp hóa đơn:** tap `adb`, máy úp bàn (ảnh tối), 1 máy, n nhỏ; còn ~{cp.shot_ms_moi} ms CameraX, chưa thử ZSL", {"bullet": True}),
    ("**Dung lượng ảnh:** ~1 MB/ảnh (ước tính), 6 năm ≈ 12 GB", {"bullet": True}),
], size=SMALL_PT + 1, space=8)
band = rect(s, 0.6, 5.95, 12.15, 0.95, fill=ACCENT)
shape_text(band, "Kết quả âm và lỗi thật được ghi rõ: dữ liệu/khởi tạo trì hoãn không đổi khởi động; sửa lỗi hộp thoại vị trí tách riêng khỏi tối ưu chụp.", size=SMALL_PT + 1, color=WHITE, bold=True)

OUT.parent.mkdir(parents=True, exist_ok=True)
prs.save(str(OUT))

words = {n: len(t.split()) for n, t in NOTES.items()}
speak = [n for n in words if n not in (13,)]
total = sum(words[n] for n in speak)
print(f"Đã ghi {OUT}")
print(f"{len(prs.slides._sldIdLst)} slide")
print("Số từ notes:", words)
print(f"Slide 1–12 và 14: {total} từ, ~{total / 150:.1f} phút ở 150 từ/phút")
left = sorted({m for sl in prs.slides for sh in sl.shapes if sh.has_text_frame for m in PLACEHOLDER.findall(sh.text_frame.text)})
for sl in prs.slides:
    for sh in sl.shapes:
        if sh.has_table:
            for row in sh.table.rows:
                for c in row.cells:
                    left += PLACEHOLDER.findall(c.text_frame.text)
print(f"Placeholder trên slide: {len(set(left))} loại khác nhau")
