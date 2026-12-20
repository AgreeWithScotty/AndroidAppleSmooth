"""Regenerate the self-contained tracker from docs/CHECKLIST.md with Python 3."""
import html
import json
import re
from pathlib import Path

docs = Path(__file__).resolve().parent.parent / "docs"
source = (docs / "CHECKLIST.md").read_text(encoding="utf8")
parts = []
counter = 0
section = 0
table = False


def rich(value):
    value = html.escape(value)
    value = re.sub(r"\*\*(.*?)\*\*", r"<strong>\1</strong> &nbsp;", value)
    return re.sub(r"\[([^\]]+)\]\((https://[^)]+)\)", r'<a href="\2" target="_blank" rel="noopener noreferrer">\1</a>', value)


for line in source.splitlines():
    if table and not line.startswith("|"):
        parts.append("</tbody></table></div>")
        table = False
    if line.startswith("|"):
        cols = [rich(x.strip()) for x in line.strip("|").split("|")]
        if not table:
            parts.append('<div class="table"><table><thead><tr><th>' + "</th><th>".join(cols) + "</th></tr></thead><tbody>")
            table = True
        elif cols[0] != "---":
            parts.append("<tr><td>" + "</td><td>".join(cols) + "</td></tr>")
    elif line.startswith("## "):
        if section:
            parts.append("</section>")
        section += 1
        parts.append('<section><h2>' + rich(line[3:]) + '</h2>')
    elif line.startswith("- ["):
        checked = ' checked' if line[3] == "x" else ''
        priority, task = re.fullmatch(r"- \[.\] \*\*(P\d)\*\* (.*)", line).groups()
        parts.append(f'<label data-priority="{priority}"><input type="checkbox"{checked}><b>{priority}</b><span>{rich(task)}</span></label>')
        counter += 1
    elif line and not line.startswith("# "):
        parts.append("<p>" + rich(line) + "</p>")
parts.append("</section>")
assert counter and section
template = r"""<!doctype html>
<html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Smooth Apple Plus · Android TV checklist</title>
<style>
*{box-sizing:border-box}body{margin:0;font:16px/1.58 system-ui,sans-serif;color:#1d333a;background:#f7f9f9}
main,.inside{max-width:1060px;margin:auto;padding:0 5vw}header{background:#0b2328;color:#fff;padding:44px 0 28px}
small{color:#85ecd6;letter-spacing:.14em;font-weight:700}h1{font-size:clamp(29px,5vw,51px);letter-spacing:-.04em;line-height:1.1;margin:12px 0 22px}
h2{margin:40px 0 14px;line-height:1.25;font-size:24px;letter-spacing:-.02em}a{color:#006656;text-underline-offset:3px}
progress{display:block;width:100%;height:12px;margin-top:8px;accent-color:#65d9c3}
nav{background:#e0eeeb;position:sticky;top:0;z-index:1;padding:13px 0}nav .inside{display:flex;gap:10px;flex-wrap:wrap}
input,select,button{font:inherit;border:1px solid #aec3c2;border-radius:7px;padding:6px 10px;background:white;color:#17363b}
input[type=search]{flex:1;min-width:150px}button{cursor:pointer;background:#103b3b;color:white}
main{padding-bottom:70px}label{display:grid;grid-template-columns:24px 36px 1fr;gap:9px;cursor:pointer;padding:13px 4px;border-top:1px solid #d8e1e1}
label:hover{background:#e8f6f2}label b{font-size:13px;line-height:24px;color:#45606b}
label[data-priority=P0] b{color:#9c3919}input[type=checkbox]{width:19px;height:19px;accent-color:#107566}
input:checked~span{color:#496968}input:checked+b{color:#107566}section{break-inside:auto}
.table{overflow:auto}table{border-collapse:collapse;font-size:15px;width:100%}td,th{padding:11px;text-align:left;vertical-align:top;border-bottom:1px solid #ccdada}th{background:#13353b;color:#fff}td:first-child{font-weight:650;width:22%}
[hidden]{display:none!important}#note{font-size:14px;color:#375760;margin:17px 0}
@media(max-width:700px){nav{position:static}label{grid-template-columns:22px 24px 1fr}table{min-width:560px}}
@media print{nav,#note{display:none}body,header{background:white;color:black}label,tr{break-inside:avoid}h2{break-after:avoid}}
</style>
<header><div class="inside"><small>SMOOTH APPLE PLUS &nbsp; / &nbsp; BUILD 0.3.0</small>
<h1>Android TV checklist</h1><div id="progressText" aria-live="polite"></div><progress id="progress" value="0" max="1"></progress></div></header>
<nav><div class="inside"><input type="search" placeholder="Search requirements" aria-label="Search requirements">
<select id="priority" aria-label="Priority"><option value="">All priorities</option><option>P0</option><option>P1</option><option>P2</option></select>
<select id="status" aria-label="Status"><option value="">All items</option><option value="open">Open</option><option value="done">Complete</option></select>
<button id="download">Export Markdown</button></div></nav>
<main><div id="note"></div>%%body%%</main>
<script>
const md=%%markdown%%;
const key="smooth-apple-plus-checks-0.3.0";
const boxes=[...document.querySelectorAll('label input')];
const pick=s=>document.querySelector(s);
let local=true;
try{
 const old=JSON.parse(localStorage.getItem(key));
 if(Array.isArray(old)&&old.length===boxes.length)boxes.forEach((b,i)=>b.checked=old[i]===true);
}catch{local=false}
function refresh(store){
 if(store)try{localStorage.setItem(key,JSON.stringify(boxes.map(b=>b.checked)))}catch{local=false}
 const q=pick('[type=search]').value.toLowerCase().trim(),p=pick('#priority').value,s=pick('#status').value;
 let visible=0,done=0;
 boxes.forEach(b=>{
  const row=b.parentElement;
  row.hidden=(p&&p!==row.dataset.priority)||(s&&s!==(b.checked?'done':'open'))||!row.innerText.toLowerCase().includes(q);
  if(!row.hidden)visible++;
  if(b.checked)done++;
 });
 for(const group of document.querySelectorAll('section')){
  if(group.querySelector('label'))group.hidden=!group.querySelector('label:not([hidden])');
 }
 pick('#progress').value=done/boxes.length;
 pick('#progressText').textContent=done+' of '+boxes.length+' complete   ·   '+(boxes.length-done)+' open';
 pick('#note').textContent=visible+' matching items. '+(local?'Changes stay in this browser. ':'Local storage unavailable. ')+'Export to keep a copy of all items.';
}
document.addEventListener('input',e=>refresh(e.target.type==='checkbox'));
pick('#download').onclick=()=>{
 let i=0;
 const copy=md.replace(/^- \[[ x]\]/gm,()=>boxes[i++].checked?'- [x]':'- [ ]');
 const a=document.createElement('a');
 a.href=URL.createObjectURL(new Blob([copy],{type:'text/markdown;charset=utf-8'}));
 a.download='SmoothApplePlus-checklist.md';a.click();setTimeout(()=>URL.revokeObjectURL(a.href),5000);
};
refresh(false);
</script></html>"""
out = template.replace("%%body%%", "\n".join(parts)).replace("%%markdown%%", json.dumps(source, ensure_ascii=False).replace("<", r"\u003c"))
(docs / "CHECKLIST.html").write_text(out, encoding="utf8")
print(f"Wrote {counter} items in {section} sections")
