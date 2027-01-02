#!/usr/bin/env python3
"""Regenerate strings-review.html from strings.json (run after editing the table)."""
import json
import os

OUT = os.path.dirname(os.path.abspath(__file__))
doc = json.load(open(os.path.join(OUT, "strings.json"), encoding="utf-8"))
rows = []
for k, v in doc["strings"].items():
    rows.append({"key": k, "en": v.get("en", ""), "zh": v.get("zh", ""), "my": v.get("my", ""),
                 "src": v.get("src", ""), "note": v.get("note", "")})
data = json.dumps(rows, ensure_ascii=False)

html = """<!DOCTYPE html>
<html lang="zh-CN">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>LinkVPN · 字符串总表（en / zh / my）</title>
<style>
  :root{--bg:#0a0f1c;--line:rgba(255,255,255,.08);--text:#E8EEFB;--muted:#8A9ABE;--cyan:#4BE3FF;--font:"Noto Sans SC","Noto Sans CJK SC",Roboto,"PingFang SC","Microsoft YaHei",system-ui,sans-serif}
  *{box-sizing:border-box}
  body{margin:0;font-family:var(--font);color:var(--text);background:radial-gradient(90% 30% at 50% 0%,#10193a,transparent 70%),var(--bg);padding:24px 22px 60px}
  .wrap{max-width:1200px;margin:0 auto}
  .eyebrow{font-size:12px;letter-spacing:2px;color:var(--cyan);text-transform:uppercase;font-weight:600}
  h1{font-size:26px;margin:8px 0 6px}
  .lede{font-size:13.5px;color:var(--muted);line-height:1.7;margin:0 0 16px;max-width:860px}
  .bar{display:flex;gap:10px;flex-wrap:wrap;align-items:center;margin:14px 0 14px}
  input[type=search]{flex:1;min-width:240px;font:inherit;font-size:14px;color:var(--text);background:rgba(255,255,255,.05);border:1px solid var(--line);border-radius:10px;padding:9px 12px;outline:none}
  input[type=search]:focus{border-color:rgba(90,190,255,.6)}
  .chip{font:inherit;font-size:12px;font-weight:600;color:var(--muted);background:rgba(255,255,255,.04);border:1px solid var(--line);border-radius:999px;padding:7px 13px;cursor:pointer}
  .chip.on{color:#04122A;background:linear-gradient(135deg,#39D2FF,#2F7BF6);border-color:transparent}
  .count{font-size:12.5px;color:var(--muted);margin-left:auto;font-variant-numeric:tabular-nums}
  table{width:100%;border-collapse:collapse;font-size:13px}
  thead th{position:sticky;top:0;background:#0c1428;text-align:left;font-size:12px;letter-spacing:.5px;color:var(--muted);font-weight:600;padding:10px 10px;border-bottom:1px solid var(--line);z-index:2}
  tbody td{padding:9px 10px;border-bottom:1px solid rgba(255,255,255,.05);vertical-align:top;line-height:1.55}
  td.key{font-family:ui-monospace,Menlo,Consolas,monospace;font-size:11.5px;color:#9FC0E8;max-width:250px;word-break:break-all}
  td.zh{max-width:250px}
  td.en{max-width:260px;color:#C3D2EE}
  td.my{max-width:330px;color:#D7E3F7}
  .tag{display:inline-block;font-size:10px;font-weight:700;letter-spacing:.4px;border-radius:5px;padding:1px 5px;margin-top:4px;color:var(--muted);border:1px solid var(--line)}
  .tag.hc{color:#FFB162;border-color:rgba(255,177,98,.35)}
  .tag.st{color:var(--cyan);border-color:rgba(75,227,255,.3)}
  mark{background:rgba(75,227,255,.25);color:inherit;border-radius:3px}
  p.note{font-size:12px;color:var(--muted);margin:18px 0 0;line-height:1.7}
</style>
</head>
<body>
<div class="wrap">
  <div class="eyebrow">LinkVPN · i18n · 待人工核对</div>
  <h1>字符串总表 · en / zh / my</h1>
  <p class="lede">共 <b id="total"></b> 条。key 沿用现有 <code>strings.xml</code>；硬编码文本用 <code>hc_*</code> 新 key。<b>my 列为机器翻译初稿</b>，需要缅语母语/人工逐条核对；术语建议见 <code>README.md</code> 的 gloss。</p>
  <div class="bar">
    <input type="search" id="q" placeholder="搜索 key / 中文 / English / မြန်မာ …">
    <button type="button" class="chip on" data-src="all">全部</button>
    <button type="button" class="chip" data-src="strings">strings.xml</button>
    <button type="button" class="chip" data-src="hardcoded">硬编码</button>
    <span class="count" id="count"></span>
  </div>
  <table>
    <thead><tr><th style="width:230px">key</th><th>中文 zh</th><th>English en</th><th>မြန်မာ my（初稿）</th></tr></thead>
    <tbody id="tb"></tbody>
  </table>
  <p class="note">导出自 <code>design-proposals/i18n/strings.json</code>（同行还有 <code>strings_table.csv</code>，可用 Excel/Sheets 打开核对）。</p>
</div>
<script>
const DATA = __DATA__;
const tb = document.getElementById('tb');
document.getElementById('total').textContent = DATA.length;
let src = 'all', q = '';
function esc(s){ return s.replace(/[&<>]/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;'}[c])); }
function hl(v){
  if(!q) return esc(v);
  const i = v.toLowerCase().indexOf(q.toLowerCase());
  if(i < 0) return esc(v);
  return esc(v.slice(0,i)) + '<mark>' + esc(v.slice(i,i+q.length)) + '</mark>' + esc(v.slice(i+q.length));
}
function render(){
  const ql = q.toLowerCase();
  const rows = DATA.filter(r => (src === 'all' || r.src === src) &&
    (!ql || (r.key + ' ' + r.zh + ' ' + r.en + ' ' + r.my).toLowerCase().includes(ql)));
  document.getElementById('count').textContent = rows.length + ' / ' + DATA.length + ' 条';
  tb.innerHTML = rows.map(r => `<tr>
    <td class="key">${esc(r.key)}<br><span class="tag ${r.src==='hardcoded'?'hc':'st'}">${r.src==='hardcoded'?'hardcoded':'strings'}</span></td>
    <td class="zh">${hl(r.zh)}</td>
    <td class="en">${hl(r.en)}</td>
    <td class="my">${hl(r.my)}</td></tr>`).join('');
}
document.getElementById('q').addEventListener('input', e => { q = e.target.value.trim(); render(); });
document.querySelectorAll('.chip').forEach(c => c.addEventListener('click', () => {
  src = c.dataset.src;
  document.querySelectorAll('.chip').forEach(x => x.classList.toggle('on', x === c));
  render();
}));
render();
</script>
</body>
</html>
"""
html = html.replace("__DATA__", data)
open(os.path.join(OUT, "strings-review.html"), "w", encoding="utf-8").write(html)
print("review html regenerated:", len(rows), "rows")
