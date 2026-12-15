"""python tools/waters.py region.osm.pbf nps.geojson base.db app/src/main/assets/wv
Requires osmium, shapely and scipy. Use a clean places.py database.
OSM-derived waters and index © OpenStreetMap contributors, ODbL 1.0.
NPS Land Resources Division FeatureServer layer 2, WGS84 GeoJSON.
"""
import gzip,json,osmium,pathlib,shutil,sqlite3,struct,sys
from shapely import wkb
from shapely.geometry import shape
from scipy.spatial import cKDTree
src,parks,base,out=sys.argv[1:]
out=pathlib.Path(out)
shutil.copyfile(base,out/'search.db')
db=sqlite3.connect(out/'search.db')
towns=db.execute("select title,y,x from directory where kind in ('Town','City','Village','Hamlet')").fetchall()
tree=cKDTree([(y*.1112,x*.087) for _,y,x in towns])
seen={}
def index(name,kind,y,x):
    y,x=round(y*1e6),round(x*1e6)
    if not 37000000<y<40700000 or not -82700000<x<-77600000:return
    _,j=tree.query((y*.1112,x*.087))
    town=towns[j][0]
    key=name,kind,town
    if key in seen:return
    seen[key]=True
    db.execute('insert into directory values(?,?,?,?,?,?,?)',(name,kind,'Map reference only','Near '+town,'water' if kind!='NPS' else 'park',y,x))
records=[]
def add(g,kind,name):
    if not g.is_valid:g=g.buffer(0)
    if g.is_empty:return
    p=g.representative_point()
    index(name,['Lake / reservoir','NPS','NPS','Pond'][kind],p.y,p.x)
    for part in getattr(g,'geoms',[g]):
        if part.geom_type!='Polygon':continue
        if kind in (0,3) and part.area<0.0000003:continue
        records.append((kind,name,part))
for f in json.load(open(parks))['features']:
    a=f['properties']
    if a['UNIT_CODE'] in ('NERI','BLUE','GARI','HAFE'):
        add(shape(f['geometry']),1 if a['UNIT_CODE']=='NERI' else 2,a['UNIT_NAME'])
assert len({r[1] for r in records})==4
factory=osmium.geom.WKBFactory()
for o in osmium.FileProcessor(src).with_areas():
    if o.is_node() or o.is_relation():continue
    t=o.tags
    name=t.get('name')
    if not name:continue
    if o.is_way() and t.get('waterway') in ('river','stream'):
        if len(o.nodes):
            n=o.nodes[len(o.nodes)//2]
            if n.location.valid():index(name,t.get('waterway').title(),n.lat,n.lon)
    if not o.is_area():continue
    if t.get('natural')!='water' and t.get('landuse')!='reservoir':continue
    if t.get('water') not in (None,'lake','reservoir','pond'):continue
    if t.get('waterway') or t.get('water') is None and any(x in name.lower() for x in ['river','creek','fork','run ']):continue
    try:g=wkb.loads(factory.create_multipolygon(o),hex=True)
    except RuntimeError:continue
    add(g,3 if t.get('water')=='pond' or 'pond' in name.lower() else 0,name)
records.sort(key=lambda r:-r[2].area)
print('polygons',len(records),'examples',[(r[1],round(r[2].area,6)) for r in records[:12]])
for level,tol in enumerate((.00065,.00009,.000009)):
    with gzip.GzipFile(str(out/f'outdoors{level}.gz'),'wb',mtime=0) as file:
        for kind,name,g in records:
            if kind in (0,3) and g.area<(0.00035,0.000003,0)[level]:continue
            geom=g.simplify(tol,preserve_topology=True)
            p=g.representative_point()
            b=name.encode()
            rings=[geom.exterior,*geom.interiors]
            file.write(struct.pack('>BHHii',kind,len(b),len(rings),round(p.y*1e6),round(p.x*1e6))+b)
            for ring in rings:
                file.write(struct.pack('>i',len(ring.coords)))
                for x,y in ring.coords:file.write(struct.pack('>ii',round(y*1e6),round(x*1e6)))
        file.write(b'\xff')
db.execute("insert into directory(directory) values('optimize')")
db.commit()
print(db.execute("select kind,count(*),count(distinct title) from directory where address='Map reference only' group by kind").fetchall())
print(db.execute("select distinct title from directory where title in ('Summersville Lake','Sutton Lake','Elk River','Bluestone Lake','New River','Gauley River')").fetchall())
