"""Run with Census cb_2024_us_county_500k.zip. Boundaries are generalized."""
import sys,struct,zipfile,sqlite3
from pathlib import Path
import numpy as np
from matplotlib.path import Path as Polygon
db=sqlite3.connect(Path('app/src/main/assets/wv/search.db').resolve().as_uri()+'?mode=ro',uri=True)
assert db.execute('pragma integrity_check').fetchone()==('ok',)
for t in ('browse','locator'):
    assert not db.execute(f'select 1 from {t} t left join directory d on d.rowid=t.id where d.rowid is null or d.y!=t.y or d.x!=t.x limit 1').fetchone()
assert not db.execute('select rowid from directory except select id from locator').fetchone()
assert not db.execute('select id from locator group by id having count(*)>1').fetchone()
xy=np.asarray(db.execute('select x,y from directory').fetchall(),dtype=float)/1e6
assert np.isfinite(xy).all() and (abs(xy)<=[180,90]).all()
inside=np.zeros(len(xy),bool)
with zipfile.ZipFile(sys.argv[1]) as z:
    shp=z.read('cb_2024_us_county_500k.shp')
    dbf=z.read('cb_2024_us_county_500k.dbf')
n,start,width=struct.unpack_from('<IHH',dbf,4)
assert dbf[32:39]==b'STATEFP'
offset=100
counts=[]
for i in range(n):
    size=struct.unpack_from('>i',shp,offset+4)[0]*2
    pos=offset+8
    offset=pos+size
    if dbf[start+i*width+1:start+i*width+3]!=b'54':continue
    kind,x,y,X,Y,r,m=struct.unpack_from('<i4dii',shp,pos)
    assert kind==5
    bounds=list(struct.unpack_from(f'<{r}i',shp,pos+44))+[m]
    points=np.frombuffer(shp,'<f8',2*m,pos+44+4*r).reshape(-1,2)
    mask=np.where(((xy>=[x,y])&(xy<=[X,Y])).all(axis=1))[0]
    hits=np.zeros(len(mask),bool)
    for a,b in zip(bounds,bounds[1:]):hits^=Polygon(points[a:b]).contains_points(xy[mask])
    inside[mask[hits]]=True
    counts.append(int(hits.sum()))
assert len(counts)==55 and min(counts)>0
print('Records, inside, outside generalized boundary, counties represented:',len(xy),inside.sum(),(~inside).sum(),len(counts))
print('Category links, distinct categories:',db.execute('select count(*),count(distinct category) from browse').fetchone())
