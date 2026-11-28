"""Vẽ đồ thị cho báo cáo từ số liệu đo trong docs/assets/perf. Chạy: python charts.py <thư mục repo>."""
import csv, json, os, sys
import matplotlib
matplotlib.use('Agg')
import matplotlib.pyplot as plt

root = sys.argv[1]
perf = os.path.join(root, 'docs', 'assets', 'perf')
out = os.path.join(root, 'docs', 'assets', 'report')
os.makedirs(out, exist_ok=True)
plt.rcParams.update({'font.family': 'Times New Roman', 'font.size': 12, 'axes.spines.top': False, 'axes.spines.right': False})
GREY, BLUE = '#9a9a9a', '#1f5aa6'


def s8_rows(path):
    import re
    pat = re.compile(r'^(\d+),(.+?),([\d.]+),')
    rows = {}
    for line in open(path, encoding='utf-8'):
        m = pat.match(line.strip())
        if m:
            rows[(int(m.group(1)), m.group(2))] = float(m.group(3))
    return rows


def chart_page_vs_n():
    rows = s8_rows(os.path.join(perf, 'o4-emulator-api37', 's8-repository-timing.txt'))
    ns = [1000, 10000, 50000]
    old = [rows[(n, 'repo.page(all,50)[old]')] for n in ns]
    new = [rows[(n, 'repo.page(all,50)[sql]')] for n in ns]
    fig, ax = plt.subplots(figsize=(6.4, 3.6), dpi=200)
    ax.plot(ns, old, 'o-', color=GREY, lw=2, label='Cũ: nạp cả bảng rồi lọc bằng Kotlin')
    ax.plot(ns, new, 'o-', color=BLUE, lw=2.5, label='Mới: SQL + keyset + LIMIT')
    for x, y in zip(ns, old):
        ax.annotate(f'{y:,.0f} ms'.replace(',', '.'), (x, y), textcoords='offset points', xytext=(0, 8), ha='center', color='#555')
    for x, y in zip(ns, new):
        ax.annotate(f'{y:.1f} ms'.replace('.', ','), (x, y), textcoords='offset points', xytext=(0, -16), ha='center', color=BLUE)
    ax.set_xscale('log'); ax.set_yscale('log')
    ax.set_xticks(ns); ax.set_xticklabels(['1.000', '10.000', '50.000'])
    ax.set_xlabel('Số giao dịch trong cơ sở dữ liệu (N)'); ax.set_ylabel('Thời gian page(all, 50), ms (thang log)')
    ax.set_ylim(3, 20000); ax.grid(axis='y', color='#e5e5e5'); ax.legend(frameon=False, loc='upper left')
    fig.tight_layout(); fig.savefig(os.path.join(out, 'do-thi-page-theo-n.png')); plt.close(fig)


def chart_paging():
    data = {}
    for line in open(os.path.join(perf, 'final-emulator-api34', 'search-paging-timing.txt'), encoding='utf-8-sig'):
        p = line.strip().split(',')
        if len(p) == 6 and p[0].isdigit() and p[1] == 'all':
            data.setdefault(int(p[0]), []).append((int(p[2]), float(p[3])))
    fig, ax = plt.subplots(figsize=(6.4, 3.4), dpi=200)
    for n, color in [(10000, GREY), (50000, BLUE)]:
        xs, ys = zip(*sorted(data[n]))
        ax.plot(xs, ys, '-', color=color, lw=2, label=f'{n:,} giao dịch'.replace(',', '.'))
    ax.set_ylim(0, 60); ax.set_xlabel('Trang thứ (mỗi trang 50 dòng)'); ax.set_ylabel('Thời gian tải trang, ms')
    ax.grid(axis='y', color='#e5e5e5'); ax.legend(frameon=False, loc='upper right')
    fig.tight_layout(); fig.savefig(os.path.join(out, 'do-thi-paging-theo-trang.png')); plt.close(fig)


def median_metric(path, bench, metric):
    d = json.load(open(path, encoding='utf-8'))
    for b in d['benchmarks']:
        if b['name'].startswith(bench) and metric in b['metrics']:
            return b['metrics'][metric]['median']
    return None


def chart_table_b():
    steps = [('tableB-R0-baseline', 'R0\nBaseline'), ('tableB-R1-nhom123', 'R1\n+ Nhóm 1–3'), ('tableB-R2-r8', 'R2\n+ R8'),
             ('tableB-R3-lazyinit', 'R3\n+ Trì hoãn'), ('tableB-R4-baselineprofile', 'R4\n+ Baseline Profile')]
    labels, ttid, ttfd = [], [], []
    for d, label in steps:
        f = os.path.join(perf, 'final-emulator-api34', d, 'com.billlocket.macrobenchmark-benchmarkData.json')
        if not os.path.exists(f):
            continue
        a, b = median_metric(f, 'startup[COLD]', 'timeToInitialDisplayMs'), median_metric(f, 'startup[COLD]', 'timeToFullDisplayMs')
        if a is None or b is None:
            continue
        labels.append(label); ttid.append(a); ttfd.append(b)
    if len(labels) < 2:
        print('table B: not enough data'); return
    fig, ax = plt.subplots(figsize=(6.4, 3.6), dpi=200)
    xs = range(len(labels)); w = 0.38
    ax.bar([x - w / 2 for x in xs], ttid, w, color='#c8d8ee', label='TTID')
    ax.bar([x + w / 2 for x in xs], ttfd, w, color=BLUE, label='TTFD')
    for x, (a, b) in enumerate(zip(ttid, ttfd)):
        ax.text(x - w / 2, a + 30, f'{a:,.0f}'.replace(',', '.'), ha='center', fontsize=9)
        ax.text(x + w / 2, b + 30, f'{b:,.0f}'.replace(',', '.'), ha='center', fontsize=9)
    ax.set_xticks(list(xs)); ax.set_xticklabels(labels, fontsize=10)
    ax.set_ylabel('Khởi động lạnh, ms (trung vị)'); ax.grid(axis='y', color='#e5e5e5'); ax.legend(frameon=False)
    fig.tight_layout(); fig.savefig(os.path.join(out, 'do-thi-bang-b-khoi-dong.png')); plt.close(fig)


chart_page_vs_n(); chart_paging(); chart_table_b()
print('charts written to', out)
