"""Compare WV offline map to 2025 TIGER roads. Run from android, see ROAD_COVERAGE.md."""
import csv, gzip, hashlib, io, math, struct, sys, zipfile
from collections import Counter, defaultdict
from pathlib import Path
import numpy as np
import shapefile
import shapely as g

src=Path('app/src/main/assets/wv')
work=Path(sys.argv[1])
out=src/'roads'
out.mkdir(exist_ok=True)
if any(out.iterdir()): raise ValueError('Use an empty output directory')

def reader(path):
    with zipfile.ZipFile(path) as z:
        return shapefile.Reader(**{f[-3:]:io.BytesIO(z.read(f)) for f in z.namelist() if f[-3:] in ('shp','dbf','shx')})

counties={s.record.COUNTYFP:(s.record.NAME,g.geometry.shape(s.shape.__geo_interface__))
          for s in reader(work/'counties.zip').iterShapeRecords() if s.record.STATEFP=='54'}
assert len(counties)==55
ids=sorted(counties)
regions=g.STRtree([counties[i][1] for i in ids])
stats={k:Counter() for k in ids}
def inventory(rows):
    if not rows:return
    p=np.asarray([(x/1e6,y/1e6) for k,x,y in rows])
    for j,i in zip(*regions.query(g.points(p),predicate='within')):
        stats[ids[i]][rows[j][0]]+=1

for f in sorted((src/'streets').glob('*.xjs')):
    raw=gzip.decompress(f.read_bytes())
    assert raw[:4]==b'XJS1'
    i=4
    rows=[]
    while raw[i]!=255:
        k,y,x,n=struct.unpack_from('>BiiB',raw,i)
        rows.append((['numbers','signals','crossings','stop_signs','entrances','bus_stops','arrow_positions'][k-30],x,y))
        i+=10+n
    inventory(rows)
for f,k in [('atlas/addresses.gz','address_records'),('lanes.tsv','lanes')]:
    raw=(src/f).read_bytes()
    lines=(gzip.decompress(raw) if f.endswith('.gz') else raw).decode().splitlines()
    rows=[]
    for row in lines:
        y,x=row.replace(',','\t').split('\t')[-2:]
        rows.append((k,int(x),int(y)))
    inventory(rows)

buffers=defaultdict(bytearray)
def store(name,pts,step,kind):
    y,x=zip(*pts)
    b=name.encode()
    if len(b)>512 or len(pts)<2:return
    data=struct.pack('>BHI',kind,len(b),len(pts))+b+np.asarray(pts,dtype='>i4').tobytes()
    prefix='m' if step==500000 else 'd'
    for a in range(min(y)//step,max(y)//step+1):
        for c in range(min(x)//step,max(x)//step+1):
            buffers[f'{prefix}_{a}_{c}'].extend(data)

roads=[]
seen=set()
features=[]
for f in sorted(src.glob('d_*.xjmap')):
    data=gzip.decompress(f.read_bytes())
    i=20
    while data[i]!=255:
        start=i
        k,n,size=struct.unpack_from('>BHI',data,i)
        i+=7
        name=data[i:i+n].decode()
        i+=n+size*8
        if k not in (2,3,4,5) or (k==5 and ' · ' not in name):continue
        key=hashlib.blake2b(data[start:i],digest_size=16).digest()
        if key in seen:continue
        seen.add(key)
        pts=np.frombuffer(data,dtype='>i4',count=size*2,offset=i-size*8).reshape(-1,2)
        y,x=map(int,pts[size//2])
        if k==5:
            features.append(('labeled_poi',x,y))
            continue
        if size<2:continue
        line=g.LineString(pts[:,::-1]*[.087,.1112])
        roads.append(line)
        if k in (3,4) and name.removeprefix('Restricted ').strip():
            features.append(('named_segments',x,y))
            if k==3 and line.length>=65:
                thin=g.simplify(line,12,preserve_topology=False)
                store(name,np.rint(np.asarray(thin.coords)[:,::-1]/[.1112,.087]).astype(int).tolist(),500000,3)
    inventory(features)
    features.clear()
print('Base paths',len(roads),'medium tiles',len(buffers),flush=True)
tree=g.STRtree(roads)
# Measure proximity at evenly spaced points. Only retain continuous unmatched runs.
for county in ids:
    cnt=stats[county]
    pending=[]
    def measure():
        if not pending:return
        samples=np.concatenate([p for name,p,step in pending])
        close=np.zeros(len(samples),dtype=bool)
        pairs=tree.query(g.points(samples),predicate='dwithin',distance=35)
        close[pairs[0]]=True
        offset=0
        for name,p,step in pending:
            hit=close[offset:offset+len(p)]
            offset+=len(p)
            cnt['reference_m']+=step*(len(p)-1)
            cnt['near_m']+=step*(hit[:-1].sum()+hit[1:].sum())/2
            if hit.all():continue
            edges=np.flatnonzero(np.diff(np.r_[False,~hit,False].astype(int)))
            for a,b in edges.reshape(-1,2):
                if (b-a-1)*step<120:continue
                part=g.simplify(g.LineString(p[a:b]),3,preserve_topology=False)
                store(name,np.rint(np.asarray(part.coords)[:,::-1]/[.1112,.087]).astype(int).tolist(),100000,3)
                cnt['review_m']+=step*(b-a-1)
                cnt['runs']+=1
        pending.clear()
    for s in reader(work/'roads25'/(county+'.zip')).iterShapeRecords():
        name=s.record.FULLNAME.strip()
        if not name or s.record.MTFCC not in ('S1100','S1200','S1400'):continue
        parts=list(s.shape.parts)+[len(s.shape.points)]
        for a,b in zip(parts,parts[1:]):
            if b-a<2:continue
            line=g.LineString(np.asarray(s.shape.points[a:b])*[87000,111200])
            if line.length<1:continue
            n=math.ceil(line.length/20)
            p=g.get_coordinates(g.line_interpolate_point(line,np.linspace(0,line.length,n+1)))
            pending.append((name,p,line.length/n))
            if len(pending)>=250:measure()
    measure()
    print(counties[county][0],cnt['runs'],flush=True)
fields='named_segments labeled_poi numbers address_records signals crossings stop_signs entrances bus_stops arrow_positions lanes'.split()
with open('ROAD_COVERAGE.csv','w') as file:
    w=csv.writer(file,lineterminator='\n')
    w.writerow(['county','fips',*fields,'reference_km','within_35m_pct','review_runs','review_km'])
    for k in ids:
        c=stats[k]
        w.writerow([counties[k][0],'54'+k,*[c[f] for f in fields],round(c['reference_m']/1000,2),round(100*c['near_m']/c['reference_m'],2),c['runs'],round(c['review_m']/1000,2)])
with (out/'index.txt').open('w') as index:
    for key,b in sorted(buffers.items()):
        data=gzip.compress(b'XJM1'+struct.pack('>iiii',37000000,-82700000,40700000,-77600000)+b+b'\xff',6,mtime=0)
        (out/(key+'.gz')).write_bytes(data)
        print(key,hashlib.sha256(data).hexdigest(),file=index)
