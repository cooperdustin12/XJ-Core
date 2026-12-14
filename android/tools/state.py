"""python tools/state.py west-virginia.osm.pbf app/src/main/assets/wv
Requires osmium. Output is a derivative OpenStreetMap database under ODbL 1.0.
"""
import sys,osmium,struct,gzip,math,collections,pathlib,shutil
src,path=sys.argv[1:]
out=pathlib.Path(path)
out.mkdir(exist_ok=True,parents=True)
for f in out.glob("*.xjmap"):f.unlink()
counts=collections.Counter()
tiles=collections.defaultdict(bytearray)
search=set()
def emit(k,name,pts,overview=False,medium=False):
    if not pts or len(pts)>50000:return
    counts[k]+=1
    name=name.replace('\t',' ').replace('\n',' ')[:80]
    b=name.encode()
    if k==5 and name:search.add((name,*pts[0]))
    def encode(ps):
        return struct.pack('>BHI',k,len(b),len(ps))+b+b''.join(struct.pack('>ii',y,x) for y,x in ps)
    def store(step,prefix,data):
        ys,xs=zip(*pts)
        for y in range(min(ys)//step,max(ys)//step+1):
            for x in range(min(xs)//step,max(xs)//step+1):
                tiles[f'{prefix}_{y}_{x}'].extend(data)
    store(100000,'d',encode(pts))
    if medium or overview:
        def thin(delta):
            selected=[pts[0]]
            for y,x in pts[1:-1]:
                a,c=selected[-1]
                if abs(y-a)+abs(x-c)>delta:selected.append((y,x))
            if len(pts)>1:selected.append(pts[-1])
            return encode(selected)
        store(500000,'m',thin(450))
        if overview:tiles['state'].extend(thin(2500))
def poi(tags):
    for key in ('amenity','tourism','natural','highway','shop','emergency'):
        value=tags.get(key)
        if value in ('fuel','hospital','clinic','pharmacy','ranger_station','police','fire_station','drinking_water','toilets','shelter','charging_station','parking','camp_site','caravan_site','picnic_site','viewpoint','peak','trailhead','rest_area','supermarket','convenience','car_repair','water_point','information','spring','cave_entrance','rescue_station','hotel','motel','restaurant','fast_food','bus_station','parking_entrance','waterfall','emergency_phone','defibrillator','public_bath','car_wash','tyres','hardware','outdoor','bicycle','pharmacy','museum'):
            text=value.replace('_',' ').title()
            return text+(' · '+tags['name'] if tags.get('name') else '')
def at(p):return round(p.lat*1e6),round(p.lon*1e6)
class WV(osmium.SimpleHandler):
    def node(self,n):
        if not n.tags:return
        p=n.tags.get('place')
        if p in ('city','town','village','hamlet','suburb','neighbourhood','locality') and n.tags.get('name'):
            emit(5,n.tags['name'],[at(n.location)],p=='city',p in ('town','village','suburb'))
        else:
            label=poi(n.tags)
            if label:emit(5,label,[at(n.location)])
    def way(self,w):
        tags=w.tags
        h=tags.get('highway')
        water=tags.get('waterway')
        k=None
        if h and h not in ('construction','proposed','abandoned','platform','elevator'):
            k=4 if h in ('motorway','trunk','primary','secondary','tertiary') else 2 if h in ('footway','steps','cycleway','path','track','bridleway') else 3
        elif water in ('stream','river','canal','ditch','drain'):k=1
        elif w.is_closed() and (tags.get('natural')=='water' or water=='riverbank'):k=0
        elif w.is_closed() and (tags.get('landuse')=='forest' or tags.get('natural')=='wood' or tags.get('leisure')=='park'):k=6
        elif tags.get('railway')=='rail':k=8
        elif w.is_closed() and tags.get('building') and tags.get('building')!='no':k=7
        label=poi(tags) if w.is_closed() else None
        if k is None and not label:return
        pts=[at(p) for p in w.nodes if p.location.valid()]
        if len(pts)<2:return
        if label:emit(5,label,[pts[0]])
        if k is None:return
        name=tags.get('name') or tags.get('ref') or ''
        if tags.get('access') in ('private','no') or tags.get('motor_vehicle') in ('private','no'):
            name='Restricted '+name
        big=h in ('motorway','trunk','primary') or water=='river'
        mid=k==4 or water=='canal' or (k==0 and len(pts)>120)
        emit(k,name,pts,big,mid)
WV().apply_file(src,locations=True,idx='sparse_mem_array')
print(counts,len(tiles),len(search),flush=True)
with open(out/'index.txt','w') as index:
    for name,data in sorted(tiles.items()):
        raw=b'XJM1'+struct.pack('>iiii',37000000,-82700000,40700000,-77600000)+data+b'\xff'
        (out/(name+'.xjmap')).write_bytes(gzip.compress(raw,6,mtime=0))
        print(name,len(data),file=index)
with open(out/'places.tsv','w') as f:
    for row in sorted(search):print(*row,sep='\t',file=f)
(out/'source.txt').write_text("© OpenStreetMap contributors • ODbL 1.0\nhttps://www.openstreetmap.org/copyright\nhttps://opendatacommons.org/licenses/odbl/1-0/\nGeofabrik West Virginia "+osmium.io.Reader(src).header().get("osmosis_replication_timestamp")+"\nDerived vector database in assets/wv.\n")
