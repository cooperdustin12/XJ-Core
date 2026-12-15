import re
"""python tools/hiking.py /tmp/paths /tmp/field/counties app/src/main/assets/hiking.gz
Use the WV Census county GeoJSON from the field build. Requires shapely 2, pyproj and requests.
"""
import json,sys,collections,struct,gzip,requests
from pathlib import Path
import shapely as s
from shapely.geometry import shape
from pyproj import Geod
cache=Path(sys.argv[1])
cache.mkdir(exist_ok=True,parents=True)
cs={f['properties']['NAME']:shape(f['geometry']) for f in json.load(open(sys.argv[2]))['features']}
assert len(cs)==55
wv=s.union_all(list(cs.values()))
geod=Geod(ellps='WGS84')
url='https://apps.fs.usda.gov/arcx/rest/services/EDW/EDW_TrailNFSPublish_01/MapServer/0/query'
params=dict(geometry='-82.7,37.1,-77.7,40.65',geometryType='esriGeometryEnvelope',inSR=4326,spatialRel='esriSpatialRelIntersects',outFields='*',outSR=4326,f='geojson',maxAllowableOffset='0.000035',orderByFields='objectid')
seen=set()
groups=collections.defaultdict(list)
for i in range(50):
 page=cache/f'm0_{i}'
 if not page.exists():
  r=requests.get(url,params={**params,'resultOffset':i*1000,'resultRecordCount':1000},timeout=90)
  r.raise_for_status()
  assert 'features' in r.json()
  page.write_bytes(r.content)
 batch=json.loads(page.read_bytes())['features']
 for f in batch:
  a=f['properties']
  assert a['objectid'] not in seen
  seen.add(a['objectid'])
  if not a['hiker_pedestrian_managed'] or any(a['hiker_pedestrian_'+k] for k in ('restricted','disc','accpt_disc')):continue
  g=shape(f['geometry']).intersection(wv)
  if g.length:
   groups[a['trail_cn'],a['trail_name'],a['trail_no'],a['hiker_pedestrian_managed']].append((g,a['trail_surface']))
 if len(batch)<1000:break
else:raise ValueError('Pagination incomplete')
records=[]
coverage=set()
for (cn,name,num,dates),parts in groups.items():
 geom=s.line_merge(s.union_all([g for g,_ in parts]))
 paths=[p for p in s.get_parts(geom) if geod.geometry_length(p)>=25]
 if not paths:continue
 counties=sorted(n for n,c in cs.items() if any(c.intersection(p).length>0 for p in paths))
 assert counties and cn and name
 coverage.update(counties)
 miles=sum(map(geod.geometry_length,paths))/1609.344
 surface=', '.join(sorted({(a or 'Unknown').lower() for _,a in parts}))
 title=re.sub(r" *#.*$","",name).strip().replace("RAILRAOD","RAILROAD").replace(" MTN "," MOUNTAIN ").title().replace("'S ","'s ").replace(" Of "," of ").removesuffix(" Connector T")
 if name.endswith("CONNECTOR T"):title+=" Connector"
 desc=', '.join(counties)+f' • USFS #{num}\n{miles:.2f} mi mapped in WV • {len(paths)} mapped parts • {surface}\nManaged hiking dates {dates}. Check current closures and trailhead access.'
 lines=[[(round(y*1e6),round(x*1e6)) for x,y in p.coords] for p in sorted(paths,key=lambda p:-p.length)]
 records.append((['Hiking','WV',title,desc,'',cn],lines))
records.sort()
assert len({a[-1] for a,_ in records})==len(records)
print(len(records),len(coverage),sorted(coverage),sum(len(l) for _,l in records))
print([a[2] for a,_ in records if 'Creek' in a[2]][:8])
with gzip.GzipFile(sys.argv[3],'wb',mtime=0) as out:
 def number(n):out.write(struct.pack('>i',n))
 number(len(records))
 for data,lines in records:
  for t in data:
   b=t.encode();number(len(b));out.write(b)
  number(len(lines))
  for line in lines:
   number(len(line))
   for y,x in line:out.write(struct.pack('>ii',y,x))
print(collections.Counter((r[0],r[1])for r,_ in records))
