"""Test title token recall in the actual FTS table, before UI result limits."""
from pathlib import Path
import sqlite3,re,collections
db=sqlite3.connect(Path("app/src/main/assets/wv/search.db").resolve().as_uri()+"?mode=ro",uri=True)
counts=collections.Counter()
missing=collections.Counter()
for i,n,k in db.execute("select rowid,title,kind from directory"):
    tokens=re.findall(r"[^\W_]+",re.sub("['’‘ʼ]","",n.lower()))[:8]
    if not tokens:
        counts["no words"]+=1
        continue
    q=" ".join(chr(34)+token+chr(34) for token in tokens)
    if db.execute("select 1 from directory where rowid=? and directory match ?",(i,q)).fetchone():
        counts["matched"]+=1
    else:
        counts["miss"]+=1
        missing[k]+=1
        if counts["miss"]<5:print("unmatched",n,flush=True)
    if i%50000==0:print(i,counts,flush=True)
print(counts,missing.most_common(10))
