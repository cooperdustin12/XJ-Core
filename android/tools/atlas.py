"""Generate offline atlas overlays from the WV extract and bundled elevation grid."""
import gzip, sys, osmium, math, re
from collections import defaultdict, Counter
from pathlib import Path
import numpy as np
from shapely.geometry import Polygon

src, relief, dest = map(Path, sys.argv[1:])
dest.mkdir(parents=True, exist_ok=True)
dem = np.fromfile(relief, dtype='>i2').reshape(-1,6361).cumsum(axis=1,dtype=np.int32)
tiles, addresses, counts = defaultdict(list), set(), Counter()

def clean(s):
    return ' '.join(s.split())[:120]

def address(t,y,x):
    num, street = t.get('addr:housenumber'), t.get('addr:street')
    if num and street:
        addresses.add('\t'.join([clean(num),clean(street),clean(t.get('addr:city','')),clean(t.get('addr:postcode','')),str(round(y*1e6)),str(round(x*1e6))]))

def emit(kind,label,pts):
    counts[kind]+=1
    ys,xs=zip(*pts)
    row=kind+'\t'+clean(label)+'\t'+','.join(str(n) for p in pts for n in p)
    for y in range(min(ys)//100000,max(ys)//100000+1):
        for x in range(min(xs)//100000,max(xs)//100000+1):
            tiles[f'd_{y}_{x}'].append(row)

class Atlas(osmium.SimpleHandler):
    def node(self,n):
        if n.tags and n.tags.get('addr:street'): address(n.tags,n.location.lat,n.location.lon)
    def way(self,w):
        t=w.tags
        building=w.is_closed() and t.get('building') not in (None,'no')
        road=t.get('highway')
        track=road=='track' or (road in ('service','unclassified') and re.match(r'^(FR |FS |USFS |Forest (Road|Service))',t.get('ref','') or t.get('name',''),re.I))
        lane=road and any(t.get(k) for k in ('turn:lanes','turn:lanes:forward','turn:lanes:backward'))
        if not (building or track or lane):return
        pts=[(round(p.lat*1e6),round(p.lon*1e6)) for p in w.nodes if p.location.valid()]
        if len(pts)!=len(w.nodes) or len(pts)<2:return
        if building and len(pts)>=4:
            if t.get('addr:street') and t.get('addr:housenumber'):
                poly=Polygon(pts)
                if poly.is_valid:
                    p=poly.representative_point()
                    address(t,p.x/1e6,p.y/1e6)
            y,x=pts[0]
            i,j=round((40.8-y/1e6)*1200),round((82.8+x/1e6)*1200)
            if 0<=i<len(dem) and 0<=j<6361:
                h=t.get('height','').removesuffix('m').strip()
                levels=t.get('building:levels','')
                height=float(h) if re.fullmatch(r'\d{1,3}(\.\d+)?',h) else 0
                if not 1<=height<=400:
                    height=3*int(levels) if levels.isdigit() and levels.isascii() and 1<=int(levels)<=100 else 0
                    counts['levels' if height else 'symbolic']+=1
                else:counts['tagged']+=1
                emit('B',f'{dem[i,j]} {height}',pts)
        if any(t.get(k) in ('private','no','permit','agricultural','forestry','destination','customers') for k in ('access','vehicle','motor_vehicle','motorcar')) or any('conditional' in k.k for k in t):return
        if track:
            emit('T',' · '.join(filter(None,[t.get('ref') or t.get('name') or 'Track',t.get('surface'),t.get('tracktype')])),pts)
        if lane:
            one=t.get('oneway')
            for reverse in (False,True):
                if reverse and one in ('yes','true','1') or not reverse and one=='-1':continue
                turns=t.get('turn:lanes:backward' if reverse else 'turn:lanes:forward')
                if not turns and not reverse and one in ('yes','true','1'):turns=t.get('turn:lanes')
                if not turns or '|' not in turns:continue
                dirs={'left':'←','slight_left':'↖','through':'↑','right':'→','slight_right':'↗','none':'·','':'·'}
                groups=[a.split(';') for a in turns.split('|')]
                if len(groups)>7 or any(d not in dirs for g in groups for d in g):continue
                label=' | '.join(''.join(dirs[d] for d in g) for g in groups)
                if not any(d in label for d in '←↖↑→↗'):continue
                path=pts[::-1] if reverse else pts
                a,b=path[-2:]
                if a==b:continue
                angle=round(math.degrees(math.atan2((b[1]-a[1])*math.cos(math.radians(a[0]/1e6)),b[0]-a[0]))/45)%8
                emit('L','N NE E SE S SW W NW'.split()[angle]+'  '+label,[b])
Atlas().apply_file(str(src),locations=True,idx='sparse_mem_array')
tiles['addresses']=sorted(addresses)
for key,rows in tiles.items():
    (dest/(key+'.gz')).write_bytes(gzip.compress(('\n'.join(rows)+'\n').encode(),6,mtime=0))
print(len(addresses),len(tiles),counts)
