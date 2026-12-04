"""In bảng Markdown cho mục 4.2.3 (Bảng B lũy tiến trên emulator) từ JSON Macrobenchmark."""
import glob, json, os, sys

root = sys.argv[1]
base = os.path.join(root, 'docs', 'assets', 'perf', 'final-emulator-api34')
steps = [('tableB-R0-baseline', 'R0 — Baseline (tắt mọi cờ, chưa R8, khởi tạo đồng bộ)'),
         ('tableB-R1-nhom123', 'R1 — + Tối ưu dữ liệu (SQL/keyset, FTS4, tổng hợp SQL + `distinctUntilChanged`, Paging 3)'),
         ('tableB-R2-r8', 'R2 — + R8'),
         ('tableB-R3-lazyinit', 'R3 — + Khởi tạo trì hoãn `AndroidPortableBackup`'),
         ('tableB-R4-baselineprofile', 'R4 — + Baseline Profile (`perfCompilation=baseline`)')]


def metric(j, bench, name):
    for b in j['benchmarks']:
        if b['name'].startswith(bench):
            m = b['metrics'].get(name) or b.get('sampledMetrics', {}).get(name)
            if m:
                return m
    return None


def fmt(v, d=0):
    s = f'{v:,.{d}f}'.replace(',', 'X').replace('.', ',').replace('X', '.')
    return s


def cell(m, key='median', d=0, rng=True):
    if not m:
        return '—'
    if key == 'p90':
        return fmt(m['P90'], d)
    runs = m.get('runs') or []
    text = fmt(m['median'], d)
    if rng and runs:
        text += f" ({fmt(min(runs))}–{fmt(max(runs))}; n={len(runs)})"
    return text


rows = []
for d, label in steps:
    files = glob.glob(os.path.join(base, d, '*.json'))
    if not files:
        continue
    j = json.load(open(files[0], encoding='utf-8'))
    heap = metric(j, 'searchQuery', 'memoryHeapSizeMaxKb')
    rows.append('| ' + ' | '.join([
        label,
        cell(metric(j, 'startup[COLD]', 'timeToInitialDisplayMs')),
        cell(metric(j, 'startup[COLD]', 'timeToFullDisplayMs')),
        cell(metric(j, 'startup[WARM]', 'timeToFullDisplayMs')),
        cell(metric(j, 'searchQuery', 'perf.pageSumMs'), rng=False),
        fmt(heap['median'] / 1024, 1) if heap else '—',
        cell(metric(j, 'scrollHome', 'frameDurationCpuMs'), key='p90', d=1),
    ]) + ' |')

print('| Bước (D1 = 1.000 giao dịch) | TTID lạnh, ms (min–max; số lần hợp lệ) | TTFD lạnh, ms (min–max; số lần hợp lệ) | TTFD ấm, ms (min–max; số lần hợp lệ) | Tìm kiếm `perf.page`, ms | Heap đỉnh khi tìm kiếm, MB | Frame CPU P90 cuộn Home, ms |')
print('| --- | --- | --- | --- | --- | --- | --- |')
print('\n'.join(rows))
