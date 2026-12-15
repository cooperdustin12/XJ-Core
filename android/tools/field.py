"""Build simplified WV field data from the government files listed in FIELD.md.
Run with the input directory and output directory as arguments. Requires Shapely.
"""
from pathlib import Path
import sys,json,csv,gzip,struct,datetime as dt,collections
from shapely.geometry import shape
src,out=map(Path,sys.argv[1:])
def features(file):
 a=json.load(open(src/file))
 assert not a.get('properties',{}).get('exceededTransferLimit')
 for x in a['features']:yield x['properties'],x['geometry']
def clean(s):return ' '.join(str(s or '').split()).replace('|',' ')
def species(a,m):return ', '.join(label for k,label in m.items() if a.get(k)==1)
fish=dict(ChanCatfish='Channel catfish',Crappie='Crappie',StripBass='Striped bass',LrgmthBass='Largemouth bass',Musky='Muskellunge',SmmthBass='Smallmouth bass',Trout='Trout',WhtBass='White bass',Walleye='Walleye')
game=dict(hDeer='Deer',hRabbit='Rabbit',hSquirrel='Squirrel',hTurkey='Turkey',hWaterfowl='Waterfowl',hGrouse='Grouse',hBear='Bear',hDove='Dove',hWoodcock='Woodcock',hSnowhare='Snowshoe hare')
from shapely import union_all, get_parts
counties={a['NAME'].removesuffix(' County'):shape(g).buffer(0) for a,g in features('counties')}
assert len(counties)==55
wv=union_all(list(counties.values()))
parks=collections.defaultdict(list)
lands={'US forest','Park','State forest','Hunt','Review','NPS','Wild','Refuge'}
records=[]
shapes=[]
def add(k,title,info,geo,link='',point=False):
 g=shape(geo)
 if not g.is_valid:g=g.buffer(0)
 names=[]
 if k in lands:
  parts=[x for x in get_parts(g.intersection(wv)) if x.geom_type=='Polygon' and x.area>1e-8]
  if not parts:return
  g=union_all(parts)
  names=sorted(n for n,c in counties.items() if c.intersects(g) and c.intersection(g).area>1e-8)
 if g.is_empty:return
 parts=sorted(getattr(g,'geoms',[g]),key=lambda p:(p.area,p.length),reverse=True)
 p=parts[0];center=p.interpolate(.5,normalized=True) if p.geom_type=='LineString' else p.representative_point()
 i=len(records)
 records.append((k,title,' • '.join(str(x) for x in info if x),round(center.y*1e6),round(center.x*1e6),link,','.join(names),','.join(map(str,g.bounds))))
 if point:return
 for p in parts:
  if p.geom_type in ('Polygon','LineString') and (p.geom_type=='LineString' or p.area>1e-8):shapes.append((i,p))
for filename in ['data1_14','data9_16','data15_18','data17_28','data4_29','data3_33']:
 for a,g in features(filename):
  county=', '.join(filter(None,[a.get('County')]+[a.get('County_'+str(i)) for i in range(1,5)]))
  code=a.get('StockCode')
  if filename=='data1_14':
   names=species(a,game)
   # District 6 entries 77, 80, 83, 84, 92 and 94 list prospects even though GIS flags are missing.
   d6=a['DNRDistrict']==6 and a['Name'].split(' Wildlife Management Area')[0] in {'Burning Springs','Federal Ridge','Little Kanawha River','Lynn Camp','Toll Gate','Walker Creek'}
   if d6 and not names:names='See District 6 hunting prospects'
   k='Hunt'  if names and a['NoHunting']!=1 else 'Review'
   notes='Hunting prohibited by WVDNR layer' if a['NoHunting']==1 else ('Listed game: '+names if names else 'No verified hunting listing')
   add(k,a['Name'],[county,'District '+str(a['DNRDistrict']),notes,a['Owner'],a['Telephone']],g,a.get('MapURL'))
  if filename=='data9_16':add('State forest',a['Name'],[county,'Review local restrictions'],g)
  if filename=='data15_18':parks[a['Unit_Nm']].append(shape(g).buffer(0))
  if filename=='data17_28':
   add('Ramp' if 'Ramp' in a['AccessType'] else 'Access',a['SiteName'],[a['Waterbody'],county,a['AccessType'],a['LaunchType'] if a['LaunchType']!='No' else '', 'Parking listed' if a['ParkingLot']==1 else '','Pier' if a['Pier']==1 else ''],g)
  if filename=='data4_29':
   add('Lake',a['LakeName'],[county,species(a,fish),str(a['Reg_Acres'])+' acres' if a['Reg_Acres'] else '', 'Special rules listed' if a['SpecialRegCodes'] else '', 'Check fish consumption advisory' if (a['ConsumptionAdv'] or 0)>0 else ''],g,a.get('HighResURL'))
  if filename=='data3_33':
   add('Trout',a['Name'],[county,a['NearCity'],a['RegType'],'Check dated reports' if code!='NS' else 'No stocking inferred'],g)
for name,areas in parks.items():
 add('State forest' if name=='Panther State Forest' else 'Park',name,['Recreation boundary only. Check access.'],union_all(areas))
for name,c in sorted(counties.items()):add('County',name+' County',['Census TIGERweb'],c)
for a,g in features('nps'):
 code=a['UNIT_CODE']
 if code in {'APPA','CHOH','GARI','NERI','BLUE','HAFE'}:
  add('NPS',a['UNIT_NAME'],['NPS boundary only. Park and preserve zones are combined.' if code=='NERI' else 'NPS boundary • check access and restrictions'],g,'https://www.nps.gov/'+code.lower()+'/index.htm')
for a,g in features('wild'):
 if a['wildernessname']!='Peters Mountain Wilderness' and shape(g).intersection(wv).area>.0001:
  add('Wild',a['wildernessname'],['USFS designated wilderness • verify travel restrictions'],g)
for a,g in features('fws'):
 if a['RSL_TYPE']=='NWR' and a['INTTYPE1']=='O':
  add('Refuge',a['ORGNAME'].title(),['USFWS ownership • check refuge rules and open areas'],g)
for a,g in features('forests'):
 if a['ownerclassification']=='USDA FOREST SERVICE' and (a['forestname'] or '').startswith(('Monongahela','George Washington')):add('US forest',a['forestname'],['USFS ownership • WV portion only'],g)
for a,g in features('basin'):
 if 'WV' in a['states']:add('Basin',a['name'],['HUC10 '+a['huc10'],a['states']],g)
sites={a['id']:a['monitoring_location_name'] for a,_ in features('f5')}
for a,g in features('g1'):
 key=a['monitoring_location_id']
 if key in sites and a['time']>='2026-12-08' and a['unit_of_measure']=='ft' and a['parameter_code']=='00065':
  add('Gauge',sites[key],['USGS '+key[5:]],g,key)
with open(out/'field.psv','w') as f:
 for row in records:print('|'.join(map(clean,row)),file=f)
print(collections.Counter(x[0] for x in records))
for level,tolerance in enumerate([.0012,.00023,.000055]):
 with gzip.GzipFile(str(out/f'field{level}.gz'),'wb',mtime=0) as file:
  for i,p in shapes:
   if level==0 and p.geom_type=='Polygon' and p.area<.00005 and records[i][0] not in lands:continue
   q=p.simplify(tolerance,preserve_topology=True)
   rings=[q] if q.geom_type=='LineString' else [q.exterior,*q.interiors]
   file.write(struct.pack('>ii',i,len(rings)))
   for r in rings:
    file.write(struct.pack('>i',len(r.coords)))
    for x,y in r.coords:file.write(struct.pack('>ii',round(y*1e6),round(x*1e6)))
  file.write(struct.pack('>i',-1))
rows=set()
for r in list(csv.reader(open(src/'stock2',encoding='utf-8-sig')))[1:]:
 if len(r)<2 or not r[0]:continue
 date=dt.datetime.strptime(r[0].strip(),'%m/%d/%Y').date()
 if date.year==2026:
  for water in r[1].splitlines():
   if clean(water):rows.add((date.isoformat(),clean(water)))
with open(out/'stock.psv','w') as f:
 for r in sorted(rows,reverse=True):print('|'.join(r),file=f)
print(len(rows),min(rows),max(rows))

# Replace the legacy four-unit overlay while retaining the original water geometry.
import io
for level,tol in enumerate((.00065,.00009,.000009)):
 path=out/f'outdoors{level}.gz'
 if not path.exists():continue
 raw=gzip.decompress(path.read_bytes())
 reader=io.BytesIO(raw)
 result=io.BytesIO()
 while True:
  start=reader.tell()
  k=reader.read(1)[0]
  if k==255:break
  size,n,y,x=struct.unpack('>HHii',reader.read(12))
  reader.seek(size,1)
  for _ in range(n):reader.seek(8*struct.unpack('>i',reader.read(4))[0],1)
  if k in (0,3):result.write(raw[start:reader.tell()])
 for i,p in shapes:
  if records[i][0]!='NPS':continue
  name=records[i][1].encode()
  g=p.simplify(tol,preserve_topology=True)
  rings=[g.exterior,*g.interiors]
  pt=g.representative_point()
  result.write(struct.pack('>BHHii',1 if name.startswith(b'New River Gorge') else 2,len(name),len(rings),round(pt.y*1e6),round(pt.x*1e6))+name)
  for r in rings:
   result.write(struct.pack('>i',len(r.coords)))
   for x,y in r.coords:result.write(struct.pack('>ii',round(y*1e6),round(x*1e6)))
 path.write_bytes(gzip.compress(result.getvalue()+b'\xff',mtime=0))
