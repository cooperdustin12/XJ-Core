"""Read-only check of the app's actual nearby query at three synthetic origins."""
from pathlib import Path
import re,sqlite3,math
root=Path(__file__).resolve().parents[1]/'app/src/main'
src=(root/'java/dev/xjcore/trail/Directory.kt').read_text()
db=sqlite3.connect((root/'assets/wv/search.db').as_uri()+'?mode=ro',uri=True)
sql=src.split('fun nearby(')[1].split('val sql="""')[1].split('"""')[0].replace('$clause','')
categories=re.findall('"([^"]+)"',src.split('val categories=listOf(')[1].split(')')[0])
assert set(categories)=={v for v, in db.execute("select distinct category from browse")}
for category in categories:
 winners=set()
 for lat,lon in [(38.35,-81.63),(39.63,-79.95),(37.78,-81.19)]:
  y,x=int(lat*1e6),int(lon*1e6)
  factor=math.cos(math.radians(lat))**2
  rows=db.execute(sql,(category,y,y,x,x,factor)).fetchall()
  assert len(rows)>=10,category
  distances=[math.sqrt((r[3]-y)**2+(r[4]-x)**2*factor)*.111195 for r in rows]
  assert distances==sorted(distances) and distances[0]<100000,(category,distances[0])
  winners.add(rows[0][3:5])
 assert len(winners)==3,category
 print('PASS',category)
