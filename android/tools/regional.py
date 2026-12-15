"""Build the offline regional reference. See REGIONAL.md for source files."""
import sys,struct,json,gzip,re,collections,shapefile,shapely
from pathlib import Path
from shapely.geometry import shape,Point,box
src=Path(sys.argv[1])
def rows(glob):
 for f in sorted(src.glob(glob)):
  a=json.loads(f.read_bytes())
  yield from a['features']
states='WV KY OH PA MD VA'.split()
counties=[(r.record.STUSPS,r.record.NAMELSAD,shape(r.shape.__geo_interface__).buffer(0)) for r in shapefile.Reader(str(src/'counties.zip')).iterShapeRecords() if r.record.STUSPS in states]
tree=shapely.STRtree([x[2] for x in counties])
def region(g):
 hits=tree.query(g,predicate='intersects')
 return sorted([counties[i][:2] for i in hits])
records=[]
def emit(kind,st,title,detail,g,steps='',flags=''):
 coords=[]
 for line in shapely.get_parts(g):
  v=[(round(y*1e6),round(x*1e6)) for x,y in line.coords]
  if v:coords.append(v)
 if coords:records.append(([kind,st,title,detail,steps,flags],coords))
for i in range(15):
 for direction in range(2):
  st,a,b,d=json.load(open(src/f'r{i}_{direction}.json'))
  route=d['routes'][0]
  line=shape(route['geometry'])
  ends=[region(Point(p['location'])) for p in d['waypoints']]
  assert all(ends) and [e[0][0] for e in ends]==(['WV',st] if not direction else [st,'WV']),(a,b,ends)
  assert max(p['distance'] for p in d['waypoints'])<250
  steps=[]
  for step in route['legs'][0]['steps']:
   m=step['maneuver']
   text=' '.join(filter(None,[m['type'].capitalize(),m.get('modifier'),step.get('ref'),step.get('name'),step.get('destinations')]))
   if 'exit' in m:text+=f" • exit {m['exit']}"
   steps.append(f"{m['location'][1]}|{m['location'][0]}|{text}")
  emit('Routes',st,f'{a} → {b}',f"{route['distance']/1609.344:.1f} mi • OSRM driving preview • fixed endpoints",line,'\n'.join(steps),str(direction))
fields=[('passengervehicle','Passenger'),('highclearancevehicle','High clearance'),('fourwd_gt50inches','4WD >50 in'),('twowd_gt50inches','2WD >50 in'),('atv','ATV'),('motorcycle','Motorcycle'),('otherwheeled_ohv','Other wheeled OHV')]
for k,kind in [(1,'Roads'),(2,'Trails')]:
 ids=set()
 for f in rows(f'm{k}_*'):
  a=f['properties']
  assert a['objectid'] not in ids
  ids.add(a['objectid'])
  g=shape(f['geometry'])
  hits=region(g)
  if not hits:continue
  tags=[];classes=[]
  for field,label in fields:
   if a[field]=='open':
    tags.append(label)
    dates=a.get(field.replace('inches','')+'_datesopen')
    classes.append(label+(' • '+dates if dates else ' • check dates'))
  title=' '.join(filter(None,[a['id'],(a['name'] or '').title()]))
  desc='\n'.join(filter(None,[a['mvum_symbol_name'],a['forestname'],a['districtname'],', '.join(n for _,n in hits),a.get('surfacetype'),a.get('operationalmaintlevel'),*classes,'USFS MVUM • segment '+str(a['objectid'])]))
  emit(kind,' '.join(sorted(set(st for st,_ in hits))),title,desc,g.simplify(.000035),flags='|'.join(tags))
for f in rows('w4'):
 a=f['properties']
 emit('Reference','WV',a['Trail_Syst'].replace('Rokchouse','Rockhouse')+' • '+a['Trail_Numb'],'Region II inventory • '+a['NAME']+' • '+a['Difficulty']+'\nHistorical reference only. Verify the current Hatfield-McCoy map, permit and vehicle class.',shape(f['geometry']))
for f in rows('w3'):
 emit('Reference','MD',f['properties']['TITLE'],'Maryland ORV inventory • historical reference only. Seasonal and vehicle restrictions apply. Check Maryland DNR.',shape(f['geometry']))
for name,y,x in re.findall(r'\["([^"]+)",(3[78]\.\d+),(-8\d\.\d+)',(src/'hmt').read_text()):
 emit('Access','WV',name,'Hatfield-McCoy map marker • confirm parking, permit and vehicle class with operator.',Point(float(x),float(y)))
for st,n,g in counties:emit('County',st,n,'',g.simplify(.0013).boundary)
bounds=box(-85,36.3,-76.8,42.2)
for r in shapefile.Reader(str(src/'primary.zip')).iterShapeRecords(bbox=bounds.bounds):
 g=shape(r.shape.__geo_interface__).intersection(bounds)
 if not g.is_empty:emit('Highway','',r.record.FULLNAME or '','',g.simplify(.00035))
with gzip.GzipFile(sys.argv[2],'wb',mtime=0) as out:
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
