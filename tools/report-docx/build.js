// Markdown -> Word theo bố cục báo cáo môn học (một font Times New Roman, bảng viền đơn, tên bảng ở trên).
const fs = require('fs');
const path = require('path');
const d = require('docx');
const {
  Document, Packer, Paragraph, TextRun, ImageRun, Table, TableRow, TableCell, WidthType, BorderStyle,
  AlignmentType, HeadingLevel, LevelFormat, TableOfContents, Footer, PageNumber, TabStopType,
  ExternalHyperlink, ShadingType, PageBreak, VerticalAlign, TableLayoutType,
} = d;

const [, , mdPath, outPath, archPng, logoPng] = process.argv;
const COVER_FRAME = process.argv.includes('--khung');
const mdDir = path.dirname(mdPath);
const lines = fs.readFileSync(mdPath, 'utf8').replace(/\r/g, '').split('\n');

const FONT = 'Times New Roman';
const BODY = 26;          // 13 pt
const CODE_FONT = 'Courier New';
const TABLE_FONT = FONT;
const CONTENT_W = 9360;   // 6.5 in giữa lề 1 in trên khổ Letter
const GRAY = '000000';
const HL = 'yellow';

// ---------- TeX -> runs (công thức hiển thị dạng chữ như báo cáo Nhóm 2) ----------
const SYM = {
  times: '×', cdot: '·', approx: '≈', le: '≤', leq: '≤', ge: '≥', geq: '≥', to: '→', rightarrow: '→',
  Rightarrow: '⇒', Delta: 'Δ', delta: 'δ', infty: '∞', sum: 'Σ', ldots: '…', cdots: '⋯', mid: '|',
  log: 'log', ln: 'ln', qquad: '\t', quad: '  ', ',': ' ', ';': ' ', '!': '', '{': '{', '}': '}',
  '_': '_', '%': '%', '#': '#', '&': '&', neq: '≠', pm: '±', lfloor: '⌊', rfloor: '⌋', lceil: '⌈', rceil: '⌉',
};
const SPACED = new Set(['times', 'cdot', 'approx', 'le', 'leq', 'ge', 'geq', 'to', 'rightarrow', 'Rightarrow', 'neq', 'pm']);
function texSegments(s) {
  const out = [];
  let i = 0;
  const push = (text, mode, italic) => { if (text) out.push({ text, mode, italic }); };
  function group() {
    if (s[i] === '{') {
      let depth = 0, j = i;
      for (; j < s.length; j++) {
        if (s[j] === '{') depth++;
        else if (s[j] === '}') { depth--; if (depth === 0) break; }
      }
      const inner = s.slice(i + 1, j);
      i = j + 1;
      return inner;
    }
    if (s[i] === '\\') {
      const m = /^\\([A-Za-z]+|.)/.exec(s.slice(i));
      i += m[0].length;
      return m[0];
    }
    return s[i++];
  }
  const flat = (t) => texSegments(t).map((x) => x.text).join('');
  while (i < s.length) {
    const c = s[i];
    if (c === '\\') {
      const m = /^\\([A-Za-z]+|.)/.exec(s.slice(i));
      const name = m[1];
      i += m[0].length;
      if (name === 'text' || name === 'mathrm' || name === 'operatorname' || name === 'textbf') {
        push(flat(group()).replace(/\\_/g, '_'), 'n', false);
      } else if (name === 'frac') {
        const a = flat(group()), b = flat(group());
        push((a.length > 1 ? a : a) + '/' + b, 'n', false);
      } else if (name === 'underbrace') {
        const body = group();
        out.push({ text: '(', mode: 'n' });
        texSegments(body).forEach((x) => out.push(x));
        out.push({ text: ')', mode: 'n' });
        if (s[i] === '_') { i++; push(flat(group()), 'sub', false); }
      } else if (name in SYM) {
        push(SPACED.has(name) ? ' ' + SYM[name] + ' ' : SYM[name] + (name === 'log' || name === 'ln' ? ' ' : ''), 'n', false);
        while (s[i] === ' ') i++;
      } else {
        push(name, 'n', false);
        while (s[i] === ' ') i++;
      }
    } else if (c === '_' || c === '^') {
      i++;
      push(flat(group()).replace(/\\_/g, '_'), c === '_' ? 'sub' : 'sup', false);
    } else if (c === '{' || c === '}') {
      i++;
    } else {
      push(c, 'n', /[A-Za-z]/.test(c));
      i++;
    }
  }
  // gộp các đoạn liền nhau cùng kiểu
  const merged = [];
  for (const x of out) {
    const last = merged[merged.length - 1];
    if (last && last.mode === x.mode && !!last.italic === !!x.italic) last.text += x.text;
    else merged.push({ ...x });
  }
  merged.forEach((x) => { x.text = x.text.replace(/ {2,}/g, ' '); });
  return merged;
}
function texRuns(tex, base = {}) {
  return texSegments(tex.trim()).map((x) => new TextRun({
    ...base, text: x.text.replace(/\{,\}/g, ','), font: FONT,
    italics: x.italic || base.italics, subScript: x.mode === 'sub', superScript: x.mode === 'sup',
  }));
}

// ---------- inline markdown -> runs ----------
function highlightRuns(text, opts) {
  return text.split(/(\[cần đo\]|\[MÁY THẬT[^\]]*\]|`?\[Họ tên[^\]]*\]`?|\[Nhóm[^\]]*\])/).filter(Boolean).map((t) => new TextRun({
    ...opts, text: t, highlight: /^\[cần đo\]$|^\[MÁY THẬT|^\[Họ tên|^\[Nhóm/.test(t) ? HL : undefined,
  }));
}
function inline(src, base = {}) {
  const runs = [];
  let bold = !!base.bold, italic = !!base.italics, buf = '';
  const size = base.size || BODY, font = base.font || FONT;
  const flush = () => {
    if (!buf) return;
    runs.push(...highlightRuns(buf, { font, size, bold, italics: italic, color: base.color }));
    buf = '';
  };
  let i = 0;
  while (i < src.length) {
    const rest = src.slice(i);
    if (rest.startsWith('<br/>') || rest.startsWith('<br>')) { flush(); runs.push(new TextRun({ break: 1 })); i += rest.startsWith('<br/>') ? 5 : 4; continue; }
    if (src[i] === '\\' && i + 1 < src.length && /[\\`*_\[\]()#+\-.!|$]/.test(src[i + 1])) { buf += src[i + 1]; i += 2; continue; }
    if (src[i] === '`') {
      const j = src.indexOf('`', i + 1);
      if (j > i) {
        flush();
        const code = src.slice(i + 1, j);
        runs.push(...highlightRuns(code, { font, size, bold, italics: italic }));
        i = j + 1; continue;
      }
    }
    if (src[i] === '$' && src[i + 1] !== '$') {
      const j = src.indexOf('$', i + 1);
      if (j > i + 1) { flush(); runs.push(...texRuns(src.slice(i + 1, j), { size, bold })); i = j + 1; continue; }
    }
    if (src[i] === '[') {
      const m = /^\[([^\]]+)\]\(([^)\s]+)\)/.exec(rest);
      if (m) {
        flush();
        runs.push(new ExternalHyperlink({ link: m[2], children: inline(m[1], { ...base, bold, italics: italic, color: '0563C1' }) }));
        i += m[0].length; continue;
      }
    }
    const url = /^https?:\/\/[^\s)]+/.exec(rest);
    if (url) {
      flush();
      runs.push(new ExternalHyperlink({ link: url[0], children: [new TextRun({ text: url[0], font, size, color: '0563C1', underline: {} })] }));
      i += url[0].length; continue;
    }
    if (rest.startsWith('**')) { flush(); bold = !bold; i += 2; continue; }
    if (src[i] === '*' && (italic || /\S/.test(src[i + 1] || ''))) { flush(); italic = !italic; i += 1; continue; }
    buf += src[i]; i++;
  }
  flush();
  return runs;
}

// ---------- paragraph helpers ----------
const SP = { line: 312, after: 120 }; // 1,3 dòng, sau 6 pt
const P = (children, opt = {}) => new Paragraph({ children, spacing: SP, alignment: AlignmentType.JUSTIFIED, indent: { firstLine: 567 }, ...opt });

function captionKind(text) {
  if (!/^\*[^*]/.test(text.trim())) return null;
  const t = text.replace(/^\*+|\*+$/g, '').trim();
  if (/^Bảng \d/.test(t)) return 'CapBang';
  if (/^Hình \d/.test(t)) return 'CapHinh';
  if (/^Đoạn mã \d/.test(t)) return 'CapMa';
  return null;
}
function caption(text, style) {
  const t = text.trim().replace(/^\*/, '').replace(/\*$/, '');
  return new Paragraph({ style, children: inline(t, { bold: style === 'CapBang', italics: style !== 'CapBang' }), keepNext: style !== 'CapHinh' });
}

function pngSize(file) {
  const b = fs.readFileSync(file);
  return { w: b.readUInt32BE(16), h: b.readUInt32BE(20) };
}
function image(file, widthPx) {
  const { w, h } = pngSize(file);
  const width = widthPx, height = Math.round((h / w) * widthPx);
  return new Paragraph({
    alignment: AlignmentType.CENTER, spacing: { before: 120, after: 60 }, keepNext: true,
    children: [new ImageRun({ type: 'png', data: fs.readFileSync(file), transformation: { width, height } })],
  });
}

// ---------- tables ----------
const cellBorder = { style: BorderStyle.SINGLE, size: 4, color: GRAY };
const borders = { top: cellBorder, bottom: cellBorder, left: cellBorder, right: cellBorder };
function splitRow(line) {
  let s = line.trim();
  if (s.startsWith('|')) s = s.slice(1);
  if (s.endsWith('|')) s = s.slice(0, -1);
  const cells = [];
  let cur = '', inCode = false;
  for (let i = 0; i < s.length; i++) {
    const c = s[i];
    if (c === '\\' && s[i + 1] === '|') { cur += '|'; i++; continue; }
    if (c === '`') inCode = !inCode;
    if (c === '|' && !inCode) { cells.push(cur.trim()); cur = ''; continue; }
    cur += c;
  }
  cells.push(cur.trim());
  return cells;
}
function table(rows) {
  const header = splitRow(rows[0]);
  const body = rows.slice(2).map(splitRow);
  const n = header.length;
  const fontSize = n >= 5 ? 22 : 24; // 11 / 12 pt
  const plain = (t) => t.replace(/[`*$\\]/g, '').replace(/\[([^\]]+)\]\([^)]+\)/g, '$1');
  const weight = header.map((h, c) => {
    const lens = [plain(h).length, ...body.map((r) => plain(r[c] || '').length)];
    const avg = lens.reduce((a, b) => a + b, 0) / lens.length;
    const longest = Math.max(...[h, ...body.map((r) => r[c] || '')].flatMap((t) => plain(t).split(/\s+/)).map((w) => w.length));
    return Math.min(Math.max(avg, longest * 1.15, 6), 70);
  });
  const total = weight.reduce((a, b) => a + b, 0);
  let widths = weight.map((w) => Math.max(Math.round((w / total) * CONTENT_W), 900));
  const sum = widths.reduce((a, b) => a + b, 0);
  widths = widths.map((w) => Math.round((w * CONTENT_W) / sum));
  widths[widths.length - 1] += CONTENT_W - widths.reduce((a, b) => a + b, 0);
  const mkCell = (text, c, head) => new TableCell({
    borders, width: { size: widths[c], type: WidthType.DXA }, verticalAlign: VerticalAlign.CENTER,
    margins: { top: 60, bottom: 60, left: 100, right: 100 },
    children: [new Paragraph({
      alignment: head || /^[−+\-]?[\d.,]+( ?[%×])?( \(.*\))?$/.test((text || '').trim()) ? AlignmentType.CENTER : AlignmentType.LEFT, spacing: { line: 264, after: 0 },
      children: inline(text || '', { font: TABLE_FONT, size: fontSize, bold: head }),
    })],
  });
  return new Table({
    width: { size: CONTENT_W, type: WidthType.DXA }, columnWidths: widths, layout: TableLayoutType.FIXED,
    rows: [
      new TableRow({ tableHeader: true, cantSplit: true, children: header.map((h, c) => mkCell(h, c, true)) }),
      ...body.map((r) => new TableRow({ cantSplit: true, children: header.map((_, c) => mkCell(r[c], c, false)) })),
    ],
  });
}

// ---------- cover ----------
const TITLE = 'KHẢO SÁT VÀ TỐI ƯU HIỆU NĂNG ỨNG DỤNG QUẢN LÝ CHI TIÊU OFFLINE-FIRST BILLLOCKET KHI QUY MÔ DỮ LIỆU TĂNG CAO';
function cover() {
  const C = (text, size, opts = {}) => new Paragraph({
    alignment: AlignmentType.CENTER, spacing: { after: opts.after ?? 60, before: opts.before ?? 0 },
    children: [new TextRun({ text, font: FONT, size, bold: opts.bold ?? true, italics: opts.it, highlight: opts.hl ? HL : undefined })],
  });
  const L = (text, opts = {}) => new Paragraph({
    indent: { left: 2880 }, spacing: { after: 60 },
    children: [new TextRun({ text, font: FONT, size: 28, bold: opts.bold ?? true, italics: opts.it, highlight: opts.hl ? HL : undefined })],
  });
  const logo = logoPng ? [new Paragraph({
    alignment: AlignmentType.CENTER, spacing: { after: 360 },
    children: [new ImageRun({ type: 'png', data: fs.readFileSync(logoPng), transformation: { width: COVER_FRAME ? 177 : 170, height: Math.round((COVER_FRAME ? 177 : 170) * pngSize(logoPng).h / pngSize(logoPng).w) } })],
  })] : [];
  const dots = () => new Paragraph({ spacing: { after: 120 }, children: [new TextRun({ text: '.'.repeat(118), font: FONT, size: 26 })] });
  return [
    C('HỌC VIỆN KỸ THUẬT MẬT MÃ', 28, { before: 200 }),
    C('KHOA CÔNG NGHỆ THÔNG TIN', 28, { after: 480 }),
    ...logo,
    C('BÁO CÁO MÔN TỐI ƯU PHẦN MỀM DI ĐỘNG', 30, { before: 240, after: 360 }),
    C('ĐỀ TÀI:', 28, { after: 120 }),
    C(TITLE, 30, { after: 720 }),
    L('Giảng viên hướng dẫn:', { it: true }),
    L('ThS. Lê Bá Cường', { after: 200 }),
    L('Sinh viên thực hiện:', { it: true }),
    L('[Họ tên thành viên 1 – MSSV]', { hl: true }),
    L('[Họ tên thành viên 2 – MSSV]', { hl: true }),
    L('[Họ tên thành viên 3 – MSSV]', { hl: true }),
    L('[Họ tên thành viên 4 – MSSV]', { hl: true }),
    L('Lớp:', { it: true }),
    L('L03 – Nhóm [số nhóm]', { hl: true }),
    C('Hà Nội, 2026', 28, { before: 720 }),
    new Paragraph({ children: [new PageBreak()] }),
    C('HỌC VIỆN KỸ THUẬT MẬT MÃ', 28, { before: 200 }),
    C('KHOA CÔNG NGHỆ THÔNG TIN', 28, { after: 360 }),
    C('BÁO CÁO MÔN TỐI ƯU PHẦN MỀM DI ĐỘNG', 28, { after: 240 }),
    C('ĐỀ TÀI:', 28, { after: 120 }),
    C(TITLE, 28, { after: 480 }),
    new Paragraph({ spacing: { after: 120 }, children: [new TextRun({ text: 'Nhận xét của giảng viên hướng dẫn:', font: FONT, size: 26, bold: true })] }),
    ...Array.from({ length: 10 }, dots),
    new Paragraph({ spacing: { before: 240, after: 120 }, children: [new TextRun({ text: 'Điểm chuyên cần: ' + '.'.repeat(80), font: FONT, size: 26 })] }),
    new Paragraph({ spacing: { after: 360 }, children: [new TextRun({ text: 'Điểm báo cáo: ' + '.'.repeat(84), font: FONT, size: 26 })] }),
    new Paragraph({ alignment: AlignmentType.RIGHT, indent: { right: 720 }, children: [new TextRun({ text: 'Xác nhận của giảng viên hướng dẫn', font: FONT, size: 26, bold: true })] }),
  ];
}

// ---------- body ----------
const children = [...cover()];
let listInstance = 0;
let inOrdered = false;
let idx = lines.findIndex((l) => /^## MỤC LỤC/.test(l));

function heading(level, text) {
  const t = text.replace(/\s+$/, '');
  const h = [HeadingLevel.HEADING_1, HeadingLevel.HEADING_2, HeadingLevel.HEADING_3][level - 1];
  return new Paragraph({ heading: h, children: inline(t, { bold: true, size: [32, 28, 26][level - 1] }) });
}
function captionToc(style) {
  return new TableOfContents('Danh mục', { hyperlink: true, stylesWithLevels: [{ styleName: style, level: 1 }] });
}

let skipUntilHeading = false;
while (idx < lines.length) {
  let line = lines[idx];

  const h = /^(#{2,4}) (.*)$/.exec(line);
  if (h) {
    const level = h[1].length - 1;
    const text = h[2];
    skipUntilHeading = false;
    inOrdered = false;
    children.push(heading(level, text));
    if (/^MỤC LỤC/.test(text)) { children.push(new TableOfContents('Mục lục', { hyperlink: true, headingStyleRange: process.argv.includes('--muc-luc-2') ? '1-2' : '1-3' })); skipUntilHeading = true; }
    else if (/^DANH MỤC HÌNH/.test(text)) { children.push(captionToc('CapHinh')); skipUntilHeading = true; }
    else if (/^DANH MỤC BẢNG/.test(text)) { children.push(captionToc('CapBang')); skipUntilHeading = true; }
    else if (/^DANH MỤC ĐOẠN MÃ/.test(text)) { children.push(captionToc('CapMa')); skipUntilHeading = true; }
    idx++; continue;
  }
  if (skipUntilHeading) { idx++; continue; }

  if (/^\s*$/.test(line) || /^---\s*$/.test(line) || /^<\/?div/.test(line)) { idx++; continue; }

  if (/^<!--/.test(line)) {
    let text = line;
    while (!/-->/.test(text) && idx + 1 < lines.length) text += ' ' + lines[++idx];
    text = text.replace(/<!--\s*(TODO lead:)?\s*/, '').replace(/\s*-->.*/, '');
    children.push(P([new TextRun({ text: '[Cần bổ sung] ' + text, font: FONT, size: 24, italics: true, highlight: HL })]));
    idx++; continue;
  }

  if (/^```/.test(line)) {
    const lang = line.slice(3).trim();
    const code = [];
    idx++;
    while (idx < lines.length && !/^```/.test(lines[idx])) code.push(lines[idx++]);
    idx++;
    if (lang === 'mermaid') {
      children.push(image(archPng, 560));
      children.push(new Paragraph({ alignment: AlignmentType.CENTER, spacing: { after: 160 }, children: [new TextRun({ text: 'Sơ đồ kiến trúc phân lớp của BillLocket', font: FONT, size: BODY, italics: true })] }));
      continue;
    }
    const thin = { style: BorderStyle.SINGLE, size: 4, color: '808080' };
    children.push(new Table({
      width: { size: CONTENT_W, type: WidthType.DXA }, columnWidths: [CONTENT_W], layout: TableLayoutType.FIXED,
      rows: [new TableRow({ cantSplit: true, children: [new TableCell({
        borders: { top: thin, bottom: thin, left: thin, right: thin }, width: { size: CONTENT_W, type: WidthType.DXA },
        margins: { top: 80, bottom: 80, left: 140, right: 140 },
        children: code.map((c) => new Paragraph({ spacing: { line: 240, after: 0 }, children: [new TextRun({ text: c.length ? c : ' ', font: CODE_FONT, size: 19 })] })),
      })] })],
    }));
    children.push(new Paragraph({ spacing: { after: 120 }, children: [] }));
    continue;
  }

  if (/^<img /.test(line)) {
    const src = /src="([^"]+)"/.exec(line)[1];
    const w = Number((/width="(\d+)"/.exec(line) || [])[1] || 280);
    children.push(image(path.resolve(mdDir, src), w >= 400 ? 600 : 250));
    idx++; continue;
  }

  if (/^\$\$/.test(line)) {
    let tex = line;
    while (!/\$\$\s*$/.test(tex.slice(2)) && idx + 1 < lines.length) tex += ' ' + lines[++idx];
    tex = tex.replace(/^\$\$/, '').replace(/\$\$\s*$/, '');
    const m = /\\qquad\s*\(([\d.]+)\)\s*$/.exec(tex);
    const body = m ? tex.slice(0, m.index) : tex;
    children.push(new Paragraph({
      spacing: { before: 120, after: 120 },
      tabStops: [{ type: TabStopType.CENTER, position: CONTENT_W / 2 }, { type: TabStopType.RIGHT, position: CONTENT_W }],
      children: [new TextRun({ text: '\t', font: FONT }), ...texRuns(body, { size: BODY }), ...(m ? [new TextRun({ text: `\t(${m[1]})`, font: FONT, size: BODY })] : [])],
    }));
    idx++; continue;
  }

  if (/^\|/.test(line)) {
    const rows = [];
    while (idx < lines.length && /^\|/.test(lines[idx])) rows.push(lines[idx++]);
    children.push(table(rows));
    const next = lines.slice(idx).find((l) => l.trim() !== '');
    if (!next || !captionKind(next)) children.push(new Paragraph({ spacing: { after: 120 }, children: [] }));
    continue;
  }

  if (/^> /.test(line)) {
    let text = line.slice(2);
    while (idx + 1 < lines.length && /^> /.test(lines[idx + 1])) text += ' ' + lines[++idx].slice(2);
    children.push(P(inline(text), { indent: { left: 567 } }));
    idx++; continue;
  }

  const ref = /^- (\[\d+\] .*)$/.exec(line);
  if (ref) {
    children.push(new Paragraph({ alignment: AlignmentType.LEFT, spacing: { line: 276, after: 100 }, indent: { left: 567, hanging: 567 }, children: inline(ref[1]) }));
    idx++; continue;
  }
  const li = /^(\s*)([-*]|\d+\.) (.*)$/.exec(line);
  if (li) {
    const level = Math.min(Math.floor(li[1].length / 2), 3) > 0 ? (li[1].length >= 4 ? 1 : 1) : 0;
    const ordered = /\d+\./.test(li[2]);
    let text = li[3];
    while (idx + 1 < lines.length && /^\s{2,}\S/.test(lines[idx + 1]) && !/^\s*([-*]|\d+\.) /.test(lines[idx + 1])) text += ' ' + lines[++idx].trim();
    if (ordered && level === 0 && !inOrdered) { listInstance++; inOrdered = true; }
    if (!ordered && level === 0) inOrdered = false;
    children.push(new Paragraph({
      alignment: AlignmentType.JUSTIFIED, spacing: { line: 312, after: 60 },
      numbering: ordered ? { reference: 'num', level, instance: listInstance } : { reference: 'bullet', level },
      children: inline(text),
    }));
    idx++; continue;
  }

  const ck = captionKind(line);
  if (ck) { children.push(caption(line, ck)); idx++; continue; }

  // đoạn văn: gộp các dòng liền nhau
  let text = line;
  while (idx + 1 < lines.length && lines[idx + 1].trim() !== '' && !/^(#|\||```|<|\$\$|> |\s*([-*]|\d+\.) |---)/.test(lines[idx + 1]) && !captionKind(lines[idx + 1])) text += ' ' + lines[++idx];
  inOrdered = false;
  children.push(P(inline(text)));
  idx++;
}

// ---------- document ----------
const capStyle = (id, name, bold) => ({
  id, name, basedOn: 'Normal', next: 'Normal', quickFormat: true,
  run: { font: FONT, size: 24, italics: !bold, bold },
  paragraph: { alignment: AlignmentType.CENTER, spacing: { before: 120, after: 120 } },
});
const doc = new Document({
  creator: 'Nhóm BillLocket',
  title: 'Báo cáo Tối ưu phần mềm di động – BillLocket',
  features: { updateFields: true },
  styles: {
    default: {
      document: { run: { font: FONT, size: BODY } },
      heading1: { run: { font: FONT, size: 32, bold: true }, paragraph: { alignment: AlignmentType.CENTER, spacing: { before: 0, after: 360, line: 276 }, keepNext: true, pageBreakBefore: true } },
      heading2: { run: { font: FONT, size: 28, bold: true }, paragraph: { spacing: { before: 240, after: 120 }, keepNext: true } },
      heading3: { run: { font: FONT, size: 26, bold: true, italics: true }, paragraph: { spacing: { before: 200, after: 120 }, keepNext: true } },
    },
    paragraphStyles: [capStyle('CapBang', 'CapBang', true), capStyle('CapHinh', 'CapHinh', false), capStyle('CapMa', 'CapMa', false)],
  },
  numbering: {
    config: [
      { reference: 'bullet', levels: [
        { level: 0, format: LevelFormat.BULLET, text: '•', alignment: AlignmentType.LEFT, style: { run: { font: FONT }, paragraph: { indent: { left: 720, hanging: 360 } } } },
        { level: 1, format: LevelFormat.BULLET, text: '-', alignment: AlignmentType.LEFT, style: { run: { font: FONT }, paragraph: { indent: { left: 1440, hanging: 360 } } } },
      ] },
      { reference: 'num', levels: [
        { level: 0, format: LevelFormat.DECIMAL, text: '%1.', alignment: AlignmentType.LEFT, style: { paragraph: { indent: { left: 720, hanging: 360 } } } },
        { level: 1, format: LevelFormat.BULLET, text: '-', alignment: AlignmentType.LEFT, style: { run: { font: FONT }, paragraph: { indent: { left: 1440, hanging: 360 } } } },
      ] },
    ],
  },
  sections: [{
    properties: {
      titlePage: true,
      page: {
        size: { width: 12240, height: 15840 }, margin: { top: 1440, bottom: 1440, left: 1440, right: 1440, footer: 708 },
        // Khung trang bìa giống đề cương ĐATN: viền đôi mỏng-dày 3 pt, chỉ ở trang đầu.
        ...(COVER_FRAME ? { borders: {
          pageBorders: { display: d.PageBorderDisplay.FIRST_PAGE },
          pageBorderTop: { style: BorderStyle.THIN_THICK_SMALL_GAP, size: 24, space: 1, color: 'auto' },
          pageBorderLeft: { style: BorderStyle.THIN_THICK_SMALL_GAP, size: 24, space: 4, color: 'auto' },
          pageBorderBottom: { style: BorderStyle.THIN_THICK_SMALL_GAP, size: 24, space: 1, color: 'auto' },
          pageBorderRight: { style: BorderStyle.THIN_THICK_SMALL_GAP, size: 24, space: 4, color: 'auto' },
        } } : {}),
      },
    },
    footers: {
      default: new Footer({ children: [new Paragraph({ alignment: AlignmentType.RIGHT, children: [new TextRun({ children: [PageNumber.CURRENT], font: FONT, size: 24 })] })] }),
      first: new Footer({ children: [new Paragraph({ children: [] })] }),
    },
    children,
  }],
});
Packer.toBuffer(doc).then((buf) => { fs.writeFileSync(outPath, buf); console.log('written', outPath, children.length, 'blocks'); });
