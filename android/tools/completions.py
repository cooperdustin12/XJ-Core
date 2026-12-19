"""Rebuild the offline completion lexicon from the packaged West Virginia atlas."""
from pathlib import Path
import sqlite3, collections, re
assets=Path(__file__).resolve().parents[1]/'app/src/main/assets'
db=sqlite3.connect((assets/'wv/search.db').as_uri()+'?mode=ro',uri=True)
entries={}
def add(title,weight):
    name=' '.join(title.split())
    if 2<=len(name)<=65 and any(c.isalpha() for c in name):
        key=name.lower()
        if key not in entries or entries[key][0]<weight:
            entries[key]=(weight,name)
for title,n in db.execute('select title,count(*) from directory group by title collate nocase order by title'):
    add(title,min(n,80))
for row in (assets/'towns.psv').read_text().splitlines():
    state,title,*_=row.split('|')
    if state=='WV':
        add(re.sub(' (city|town|CDP|village)$','',title),120 if title.endswith(' city') else 88)
for row in (assets/'wv/field.psv').read_text().splitlines():
    kind,title,*_=row.split('|')
    add(title,110 if kind in ('Lake','Park') else 25)
with (assets/'wv/completions.txt').open('w') as out:
    for key in sorted(entries):
        w,title=entries[key]
        out.write(f'{w}\t{title}\n')
print(len(entries),'distinct labels')
