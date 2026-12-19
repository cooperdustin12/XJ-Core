import base64, gzip, json, sqlite3, shutil, sys
from pathlib import Path
from collections import defaultdict
root=Path(__file__).resolve().parent
a=Path(sys.argv[1]) if len(sys.argv)>1 else root.parent/'android/app/src/main/assets'
w=a/'wv'
out=root/'Web/data'
assert (w/'state.xjmap').exists() and (w/'search.db').exists()
if out.exists(): shutil.rmtree(out)
out.mkdir()
def emit(name,data):
    (out/(name+".bin")).write_bytes(data)
tiles={}
for p in sorted(w.glob('*.xjmap')):
    b=p.read_bytes()
    assert gzip.decompress(b)[:4]==b'XJM1'
    tiles[p.stem]=len(b)
    emit(p.stem,b)
c=sqlite3.connect(f'file:{w}/search.db?mode=ro',uri=True)
cats=defaultdict(list)
for cat,i in c.execute('select category,id from browse'):cats[i].append(cat)
rows=[]
def flush():
    emit('places'+str(len(list(out.glob('places*.bin')))),gzip.compress(json.dumps(rows,ensure_ascii=False,separators=(',',':')).encode(),3))
    rows.clear()
field=set()
for line in (w/'field.psv').read_text().splitlines():
    k,t,d,y,x,*_=line.split('|')
    rows.append([t,k,d,int(y),int(x),k,''])
    field.add(k)
n=len(rows)
for i,t,k,ad,loc,y,x,ph,h in c.execute('select d.rowid,title,kind,address,locality,y,x,phone,hours from directory d left join info i on d.rowid=i.id'):
    rows.append([t,k,' · '.join(filter(None,[ad,loc,h])),y,x,'|'.join(cats[i]),ph or ''])
    n+=1
    if len(rows)>=12000:flush()
if rows:flush()
for p in a.glob('Atlas-*.txt'):shutil.copy(p,out)
shutil.copy(root.parent/'android/ATLAS-0116.md',out/'sources.txt')
meta=dict(tiles=list(tiles),count=n,chunks=len(list(out.glob('places*.bin'))),categories=sorted(field.union(*cats.values())),radio=[s.split('|') for s in (a/'radio.psv').read_text().splitlines()])
(out/'meta.js').write_text('const meta='+json.dumps(meta))
print(n,len(tiles),meta['categories'])
import struct
trails=[]
for src in ['hiking','ridge']:
    with gzip.open(a/(src+'.gz')) as f:
        def integer():return struct.unpack('>i',f.read(4))[0]
        def string():return f.read(integer()).decode()
        for _ in range(integer()):
            desc=[string() for j in range(6)]
            lines=[[[integer(),integer()] for l in range(integer())] for z in range(integer())]
            trails.append(desc+[lines])
        assert not f.read()
def compressed(name,rows):emit(name,gzip.compress(json.dumps(rows,separators=(',',':')).encode(),3))
compressed('trails',trails)
print(len(trails),set(x[0] for x in trails))
streams=sqlite3.connect(f'file:{a}/world.db?mode=ro',uri=True)
compressed('streams',list(streams.execute("select name,code,region,lang,tags,url from streams where url like 'https://%' order by featured desc,name")))
shutil.copy(w/'car.gz',out/'roads.bin')
shutil.copy(a/'relief.webp',out)
for p in (a/'campfire').glob('*.mp3'):shutil.copy(p,out)
(out/'songs.js').write_text('const songs='+json.dumps([s.split('|')[1] for s in (a/'songs.psv').read_text().splitlines()]))
with open(a/'relief.bin','rb') as f:
    for y in range(0,4681,100):
        emit('height'+str(y//100),gzip.compress(f.read(12722*100),3))
files=['data/'+p.name for p in sorted(out.iterdir())]+['index.html','app.js','map.js','route.js','app.webmanifest','icon.png']
(out/'files.js').write_text('const files='+json.dumps(files))

(root/'Web/icon.png').write_bytes(base64.b64decode(b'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'))
