"""Build WV directory and local context tiles from original.db, extra.pickle, Census counties, USGS GNIS and WV-intersecting Overture parquet groups."""
import sys,sqlite3,shutil,pickle,struct,re,collections,gzip,zipfile,csv,io,os
from pathlib import Path
import shapefile,shapely as s,duckdb
from shapely.geometry import shape
src,out=map(Path,sys.argv[1:])
counties={a.record.NAME:shape(a.shape.__geo_interface__) for a in shapefile.Reader(str(src/'counties.zip')).iterShapeRecords() if a.record.STATEFP=='54'}
assert len(counties)==55
keys=list(counties);tree=s.STRtree(list(counties.values()))
def county(y,x):
 ids=tree.query(s.Point(x/1e6,y/1e6),predicate='intersects')
 return keys[int(ids[0])] if len(ids) else ''
shutil.copyfile(src/'original.db',src/'new.db')
db=sqlite3.connect(src/'new.db')
db.executescript('pragma synchronous=off;pragma journal_mode=off;create table info(id integer primary key,source text,phone text,url text,hours text,extra text);create table browse(category text,id integer,y integer,x integer);')
seen=collections.defaultdict(list);stats=collections.Counter()
def norm(t):return re.sub('[^a-z0-9]','',t.lower().replace('&','and'))
def remember(n,k,y,x,i):
 if n:seen[norm(n)].append((y,x,i,k))
for i,n,k,y,x in db.execute("select rowid,title,kind,y,x from directory"):remember(n,k,y,x,i)
def put(n,k,y,x,addr,city,alias,source,phone='',url='',hours='',extra='',radius=400):
 for yy,xx,i,kk in seen.get(norm(n),[]):
  if abs(y-yy)+abs(x-xx)<radius and (kk==k or source=='Overture' and kk not in ('Fuel','Pharmacy','Street','Address') and k not in ('Fuel','Pharmacy')):
   if source=='OSM':
    db.execute("update directory set alias=alias||' '||? where rowid=?",(alias,i))
    db.execute('insert or replace into info values(?,?,?,?,?,?)',(i,source,phone,url,hours,extra))
   elif source=='Overture':
    db.execute("insert or ignore into info values(?,?,?,?,?,?)",(i,source,phone,url,hours,extra))
    db.execute("update info set phone=coalesce(nullif(phone,''),?),url=coalesce(nullif(url,''),?) where id=?",(phone,url,i))
   return
 i=db.execute('insert into directory values(?,?,?,?,?,?,?)',(n,k,addr,city,alias,y,x)).lastrowid
 remember(n,k,y,x,i)
 db.execute('insert into info values(?,?,?,?,?,?)',(i,source,phone,url,hours,extra))
 stats[source]+=1
tiles=collections.defaultdict(bytearray)
def tile(k,pts,name=''):
 b=name[:80].encode()
 data=struct.pack('>BHI',k,len(b),len(pts))+b+b''.join(struct.pack('>ii',*p) for p in pts)
 ys,xs=zip(*pts)
 for a in range(min(ys)//100000,max(ys)//100000+1):
  for z in range(min(xs)//100000,max(xs)//100000+1):
   tiles[f'd_{a}_{z}'].extend(data)
with open(src/'extra.pickle','rb') as f:
 while True:
  try:r=pickle.load(f)
  except EOFError:break
  if r[0]=='polygon':
   tile(20+r[2],[(round(y/10),round(x/10)) for y,x in r[1]]);continue
  tag,(y,x),name,kind,t=r
  y,x=round(y/10),round(x/10)
  co=county(y,x)
  if not co:continue
  if tag=='road':
   put(name,'Street',y,x,'',co+' County, WV',kind,'OSM',extra='Street reference • '+(t or kind).replace('_',' '),radius=15000);continue
  k=kind.replace('_',' ').title()
  addr=' '.join(filter(None,[t.get('addr:housenumber'),t.get('addr:street')]))
  city=t.get('addr:city') or co+' County'
  alias=' '.join(t.get(a,'') for a in ('brand','alt_name','cuisine','sport','operator','ref')).replace('_',' ')
  extra=' · '.join(a+' '+t[a].replace('_',' ') for a in ('cuisine','sport','wheelchair','fee','access') if a in t)
  put(name or k,k,y,x,addr,city+', WV '+t.get('addr:postcode',''),alias,'OSM',t.get('phone') or t.get('contact:phone',''),t.get('website') or t.get('contact:website',''),t.get('opening_hours',''),extra,150)
print('OSM',stats,flush=True)
z=zipfile.ZipFile(src/'names.zip')
for a in csv.DictReader(io.TextIOWrapper(z.open(next(n for n in z.namelist() if n.endswith('.txt'))),'utf-8-sig'),delimiter='|'):
 if a['state_numeric']!='54' or '(historical)' in a['feature_name'].lower():continue
 y,x=round(float(a['prim_lat_dec'])*1e6),round(float(a['prim_long_dec'])*1e6)
 if county(y,x):put(a['feature_name'],a['feature_class'],y,x,'',a['county_name']+' County, WV',a['map_name'],'USGS',extra='Map reference only',radius=1200)
print('GNIS',stats,flush=True)
rename={'gas_station':'Fuel','fueling_station':'Fuel','general_hospital':'Hospital','fast_food_restaurant':'Fast Food','grocery_store':'Supermarket','ev_charging_station':'Charging Station','police_station':'Police','campground':'Camp Site','rv_park':'Caravan Site','casual_eatery':'Restaurant','coffee_shop':'Cafe','national_park':'Park','convenience_store':'Convenience'}
query="""select names.primary, basic_category,taxonomy.primary,addresses[1].freeform,addresses[1].locality,addresses[1].postcode,phones[1],websites[1],geometry from read_parquet(?) where coalesce(operating_status,'') not like '%closed' and confidence>=0.6 and (addresses[1].region is null or addresses[1].region in ('US-WV','WV')) order by confidence desc,id"""
for n,cat,t,addr,city,zipcode,phone,url,geom in duckdb.connect().execute(query,[str(src/'w*.parquet')]).fetchall():
 if not n or not cat:continue
 p=s.from_wkb(geom)
 y,x=round(p.y*1e6),round(p.x*1e6)
 co=county(y,x)
 if not co:continue
 k=rename.get(cat,cat.replace('_',' ').title())
 alias=(t or '').replace('_',' ')
 put(n,k,y,x,addr or '',(city or co+' County')+', WV '+(zipcode or ''),alias+' '+co+' County','Overture',phone or '',url or '',extra=alias if alias.lower()!=k.lower() else '',radius=1400)
print('all',stats,flush=True)
cats={
'Food':'restaurant|fast food|cafe|food court|bakery|food truck stand|ice cream|food and drink|deli',
'Coffee':'cafe|coffee|coffee shop','Groceries':'supermarket|convenience|greengrocer|food and beverage store|marketplace|grocery|farm shop|farm|butcher',
'Parks':'park|dog park|playground|nature reserve|recreation ground|garden|state park|national park|skate park',
'Outdoors':'viewpoint|trailhead|picnic site|waterfall|recreational trail or path|fishing|slipway|boat rental|beach|marina|outdoor|picnic table|pier',
'Camping':'camp site|camping|camp pitch|caravan site','Lodging':'hotel|motel|lodging|guest house|hostel|chalet|resort',
'Shopping':'mall|department store|discount store|fashion and apparel store|variety store|gift|clothes|shoes|electronics|hardware home and garden store|sporting goods store|hardware|books|furniture|beauty|florist',
'Auto service':'car repair|tyres|car parts|automotive service|car wash|motorcycle|auto parts store|car rental',
'Attractions':'attraction|museum|historic site|cinema|theatre|amusement park|art gallery|gallery|zoo|arts centre|aquarium|theme park',
'Sports':'sports centre|fitness centre|pitch|golf course|sports complex|sport or fitness facility|sport court|swimming pool|sport field|stadium',
'Medical':'clinic|doctors|dentist|health care|medical service|specialized health care|urgent care|healthcare|hospital',
'Banking':'bank|atm|bank or credit union','Restrooms':'toilets|rest area','Parking':'parking|parking garage|parking lot','Transit':'bus station|bus stop|train station|ferry terminal|airport|aerodrome',
'Pets':'veterinary|animal and pet store|animal or pet service|dog park|pet',
'Public services':'library|townhall|post office|government office|community centre|courthouse',
'Charging':'charging station'}
for c in ('Fuel','Hospital','Pharmacy','Police','Fire Station','Drinking Water','Shelter'):cats[c]=c.lower()
groups=collections.defaultdict(list)
for c,names in cats.items():
 for k in names.split('|'):groups[k].append(c)
labels=set()
for i,n,k,y,x in db.execute("select rowid,title,kind,y,x from directory order by rowid"):
 g=groups[k.lower()]
 for c in g:db.execute('insert into browse values(?,?,?,?)',(c,i,y,x))
 if (y,x) in labels or len(n)<2:continue
 if g and n!=k and g[0] not in ('Parking','Transit','Banking'):
  color=10 if g[0] in ('Food','Coffee','Groceries') else 11 if g[0] in ('Parks','Outdoors','Camping','Sports') else 12 if g[0] in ('Medical','Hospital','Pharmacy','Police','Fire Station') else 13
 elif k in ('Ridge','Gap','Valley','Summit','Falls','Cliff','Island','Rapids'):color=14
 else:continue
 labels.add((y,x));tile(color,[(y,x)],n)
db.executescript("create index nearby on browse(category,y,x);insert into directory(directory) values('optimize');")
db.commit()
print('labels',len(labels),'tiles',len(tiles),'total',db.execute('select count(*) from directory').fetchone(),db.execute('select category,count(*) from browse group by category').fetchall())
db.close()
shutil.copyfile(src/'new.db',out/'search.db')
with open(out/'details.txt','w') as idx:
 for key,data in sorted(tiles.items()):
  (out/(key+'.ctx')).write_bytes(gzip.compress(data+b'\xff',6,mtime=0))
  print(key,file=idx)
