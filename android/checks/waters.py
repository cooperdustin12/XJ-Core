"""Check generated offline layers from the android directory."""
import gzip,sqlite3,struct
from pathlib import Path
root=Path('app/src/main/assets/wv')
db=sqlite3.connect(f'file:{root}/search.db?mode=ro',uri=True)
assert db.execute('pragma integrity_check').fetchone()==('ok',)
for name in ('Summersville Lake','Sutton Lake','Bluestone Lake','New River','Gauley River','Elk River','New River Gorge National Park and Preserve'):
    assert db.execute("select 1 from directory where directory match ? and title=? and address='Map reference only'",(name,name)).fetchone(),name
for i in range(3):
    with gzip.open(root/f'outdoors{i}.gz') as f:
        names=set()
        while (k:=f.read(1))!=b'\xff':
            assert k and k[0]<=3
            length,n,y,x=struct.unpack('>HHii',f.read(12))
            name=f.read(length).decode()
            names.add((k[0],name))
            assert n and name
            for _ in range(n):
                count,=struct.unpack('>i',f.read(4))
                assert 4<=count<=500000
                points=f.read(count*8)
                assert len(points)==count*8 and points[:8]==points[-8:]
        assert not f.read()
        assert (0,'Summersville Lake') in names
        assert (1,'New River Gorge National Park and Preserve') in names
        assert len([1 for k,name in names if k==2])==3
print('Water search and three zoom levels passed')
