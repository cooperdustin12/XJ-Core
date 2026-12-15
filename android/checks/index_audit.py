"""Compare bundled sources before the runtime search merge. Run from android/."""
import csv, sqlite3, collections
from pathlib import Path
assets=Path("app/src/main/assets")
db=sqlite3.connect(f"file:{assets}/wv/search.db?mode=ro",uri=True)
assert db.execute("pragma integrity_check").fetchone()==("ok",)
names=set();count=0
for title,y,x in db.execute("select title,y,x from directory"):
    assert title.strip() and -90000000<=y<=90000000 and -180000000<=x<=180000000
    names.add(title.lower());count+=1
print("Directory",count,len(names))
def data(path):
    return list(csv.reader((assets/path).open(),delimiter='|'))
fields=data('wv/field.psv')
for key in sorted({f[0] for f in fields}):
    rows=[f for f in fields if f[0]==key]
    print(key,len(rows),sum(f[1].lower() not in names for f in rows))
assert len(fields)==len({(r[1],r[3],r[4]) for r in fields})==1384
towns=data('towns.psv')
assert len(towns)==len({(r[0],r[1]) for r in towns})==5498
print('Place rows',collections.Counter(r[0] for r in towns))
