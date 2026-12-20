"""Render the locally computed county audit as a standalone interactive report."""
import csv,html,sys,io,zipfile,shapefile
from pathlib import Path
from shapely.geometry import shape
with zipfile.ZipFile(sys.argv[1]) as z:
    data=shapefile.Reader(**{n[-3:]:io.BytesIO(z.read(n)) for n in z.namelist() if n[-3:] in ('dbf','shp','shx')})
rows={r['county']:r for r in csv.DictReader(open('ROAD_COVERAGE.csv'))}
assert len(rows)==55
paths=[]
def project(x,y):return f'{(x+82.8)*150:.1f},{(40.8-y)*190:.1f}'
for s in data.iterShapeRecords():
    if s.record.STATEFP!='54':continue
    name=s.record.NAME
    geo=shape(s.shape.__geo_interface__).simplify(.002)
    path=''.join('M'+' '.join(project(x,y) for x,y in p.exterior.coords)+'Z' for p in getattr(geo,'geoms',[geo]))
    value=float(rows[name]['within_35m_pct'])
    color='#dc8468' if value<90 else '#dcbb78' if value<95 else '#63c9ac'
    paths.append(f'<a href="#{name.replace(" ","-")}"><path d="{path}" fill="{color}"><title>{name} · {value}%</title></path></a>')
report="""<!doctype html><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>XJ Drive · West Virginia road comparison</title>
<style>body{font:16px/1.5 system-ui;color:#dfecf5;background:#0c1822;max-width:900px;margin:auto;padding:24px}h1{font-size:clamp(28px,5vw,48px);line-height:1.1}p{max-width:70ch;color:#b4c8d6}a,b{color:#81dfc1}svg{max-width:690px;display:block;margin:auto}path{stroke:#132636;stroke-width:1.5}a:hover path,a:focus path{fill:white}table{width:100%;border-collapse:collapse;font-variant-numeric:tabular-nums}td,th{padding:10px;border-bottom:1px solid #28404e;text-align:right}td:first-child,th:first-child{text-align:left}tr:target,tr:hover{background:#204557}th{color:#9fd7f2}small{letter-spacing:.12em}</style>
<small id="map">XJ DRIVE / 0.13.2 &nbsp; · &nbsp; WEST VIRGINIA</small>
<h1>Where road maps disagree</h1>
<p>Each county shows the approximate share of named Census reference line length within 35 m of a packaged road or path. Nearby parallel roads and paths can count as matches. This measures proximity only. It cannot establish street identity, legal access or routing accuracy.</p>
<b>95% and up</b> &nbsp; <span style="color:#dcbb78">90 to under 95%</span> &nbsp; <span style="color:#dc8468">Below 90%</span>
<svg viewBox="0 0 790 745">"""+''.join(paths)+"""</svg>
<p>Choose a county on the map to jump to its row. Review km includes only unmatched runs at least 120 m long. Address and lane counts reflect the bundled records. Lowest proximity appears first.</p>
<div style="overflow-x:auto"><table><thead><tr><th>County</th><th>Within 35 m</th><th>Reference km</th><th>Review km</th><th>Addresses</th><th>Lanes</th></tr></thead><tbody>"""
for r in sorted(rows.values(),key=lambda x:float(x['within_35m_pct'])):
    name=html.escape(r['county'])
    report+=f'<tr id="{name.replace(" ","-")}"><td><a href="#map">{name}</a></td>'+''.join('<td>'+r[k]+('%' if k.endswith('pct') else '')+'</td>' for k in ('within_35m_pct','reference_km','review_km','address_records','lanes'))+'</tr>'
Path(sys.argv[2]).write_text(report+"""</tbody></table></div><p>Sources · US Census Bureau 2025 TIGER/Line roads and 2024 county outlines. © OpenStreetMap contributors, ODbL 1.0. WV basemap December 13, 2026. Street and Atlas sources December 17, 2026.</p>""")
