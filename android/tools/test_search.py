"""Run from android with the original WV snapshot. Output pins for RoadCheck."""
import sqlite3
import sys
db=sqlite3.connect('file:app/src/main/assets/wv/search.db?mode=ro',uri=True)
assert db.execute('pragma integrity_check').fetchone()==('ok',)
for s in ('walmart* belle*','walmart* summersville*','walmart* 25309*'):
    rows=db.execute('select title,kind,address,locality from directory where directory match ?', (s,)).fetchall()
    assert any(r[2] and 'WV' in r[3] for r in rows)
with open(sys.argv[1],'w') as f:
    for city in ['Belle','South Charleston','Cross Lanes','Hurricane','Beckley','Summersville','Sutton','Weston','Clarksburg','Morgantown','Fairmont']:
        y,x=db.execute("select y,x from directory where title like 'Walmart%' and locality like ? and kind in ('Supermarket','Department Store') order by rowid",(city+',%',)).fetchone()
        print(y,x,sep=',',file=f)
