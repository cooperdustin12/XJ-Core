"""Check the bundled directory against simulated locations without user data."""
from pathlib import Path
import sqlite3, math, re
root=Path(__file__).resolve().parents[1]/'app/src/main'
db=sqlite3.connect((root/'assets/wv/search.db').as_uri()+'?mode=ro',uri=True)
src=(root/'java/dev/xjcore/trail/Directory.kt').read_text()
groups={k:re.findall(r'"([^"]+)"',s) for k,s in re.findall(r'"(\w+)"->listOf\(([^)]+)\)',src)}
for category in ['Fuel','Hospital','Pharmacy','Food','Camping','Charging','Police','Shelter','Fire Station','Drinking Water']:
    kinds=groups.get(category,[category])
    rows=db.execute('SELECT title,address,locality,y,x FROM directory WHERE kind IN ('+','.join('?'*len(kinds))+')',kinds).fetchall()
    assert len(rows)>=10
    winners=set()
    for lat,lon in [(38.35,-81.63),(39.63,-79.95),(37.78,-81.19)]:
        def distance(row):
            return math.hypot(row[3]/1e6-lat,(row[4]/1e6-lon)*math.cos(math.radians(lat)))*111195
        best=sorted(rows,key=distance)[:10]
        assert all(distance(r)<=distance(s) for r,s in zip(best,best[1:]))
        winners.add(best[0])
        assert distance(best[0])<100000
    assert len(winners)==3
    print(category,len(rows),'distinct nearest results for all three origins')
