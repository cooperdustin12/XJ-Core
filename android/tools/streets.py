"""Build local-only street tiles from the matching Geofabrik WV OSM extract."""
from collections import Counter, defaultdict
from pathlib import Path
import gzip, hashlib, osmium, struct, sys

source, dest = map(Path, sys.argv[1:])
dest.mkdir(parents=True, exist_ok=True)
if any(dest.iterdir()):
    raise SystemExit("Use an empty destination to avoid mixing snapshots")
tiles = defaultdict(bytearray)
counts = Counter()

def emit(kind, lat, lon, text=''):
    y,x = round(lat*1e6), round(lon*1e6)
    cell = f'd_{y//100000}_{x//100000}'
    data = text.encode('utf-8')
    if len(data)>96: return
    tiles[cell].extend(struct.pack('>BiiB',kind,y,x,len(data))+data)
    counts[kind]+=1

class Streets(osmium.SimpleHandler):
    def node(self,n):
        if not n.tags: return
        t=n.tags
        category={'traffic_signals':31,'crossing':32,'stop':33,'bus_stop':35}.get(t.get('highway'))
        if category: emit(category,n.location.lat,n.location.lon)
        if t.get('entrance') in ('yes','main','shop','staircase') and t.get('access') not in ('private','no'):
            emit(34,n.location.lat,n.location.lon)
        number=t.get('addr:housenumber')
        if number: emit(30,n.location.lat,n.location.lon,number)
    def way(self,w):
        t=w.tags
        reverse=t.get('oneway') in ('-1','reverse')
        one=reverse or t.get('oneway') in ('yes','1','true')
        number=t.get('addr:housenumber') if t.get('building') and w.is_closed() else None
        road=one and t.get('highway') in ('motorway','motorway_link','trunk','trunk_link','primary','primary_link','secondary','secondary_link','tertiary','residential','unclassified','living_street','service') and not t.get('oneway:conditional') and t.get('access') not in ('private','no') and t.get('motor_vehicle') not in ('private','no')
        if not (road or number): return
        pts=[(p.lat,p.lon) for p in w.nodes if p.location.valid()]
        if len(pts)!=len(w.nodes) or len(pts)<2: return
        if number and len(pts)>=4:
            from shapely.geometry import Polygon
            poly=Polygon(pts)
            if poly.is_valid:
                p=poly.representative_point()
                emit(30,p.x,p.y,number)
        if road:
            import math
            if reverse: pts.reverse()
            # Even spacing along each directed way. Short links get one mark.
            parts=[]
            total=0
            for (y,x),(v,u) in zip(pts,pts[1:]):
                dy,dx=v-y,(u-x)*math.cos(math.radians(y))
                length=111195*math.hypot(dx,dy)
                if length>0:
                    parts.append((y,x,v,u,length,round(math.degrees(math.atan2(dx,dy)))%360))
                    total+=length
            if total<12: return
            n=max(1,round(total/85))
            step=total/n
            offset=step/2
            for y,x,v,u,length,heading in parts:
                while offset<length:
                    emit(36,y+(v-y)*offset/length,x+(u-x)*offset/length,str(heading))
                    offset+=step
                offset-=length

Streets().apply_file(str(source),locations=True,idx='sparse_mem_array')
with (dest/'index.txt').open('w') as index:
    for name,data in sorted(tiles.items()):
        buf=gzip.compress(b'XJS1'+data+b'\xff',compresslevel=6,mtime=0)
        (dest/(name+'.xjs')).write_bytes(buf)
        print(name,hashlib.sha256(buf).hexdigest(),file=index)
print(len(tiles),sorted(counts.items()))
