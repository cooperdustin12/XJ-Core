"""python tools/towns.py 2025_Gaz_place_national.zip counties.zip app/src/main/assets/towns.psv"""
import csv,collections,io,sys,zipfile,re,shapefile,shapely
from shapely.geometry import shape,Point
z=zipfile.ZipFile(sys.argv[1])
rows=csv.DictReader(io.TextIOWrapper(z.open(z.namelist()[0]),encoding='latin1'),delimiter='|')
places=[]
for r in rows:
 if r['USPS'] in ('OH','WV','VA','KY','MD','PA'):
  places.append((r['USPS'],re.sub(' (city|town|village|borough|CDP)$','',r['NAME']),r['INTPTLAT'],r['INTPTLONG'],r['NAME']))
dupes=collections.Counter((s,n) for s,n,*_ in places)
areas=[(r.record.STUSPS,r.record.NAMELSAD,shape(r.shape.__geo_interface__)) for r in shapefile.Reader(sys.argv[2]).iterShapeRecords() if r.record.STUSPS in ('OH','WV','VA','KY','MD','PA')]
tree=shapely.STRtree([a[-1] for a in areas])
seen=set()
with open(sys.argv[3],'w') as out:
 for s,n,y,x,full in places:
  if dupes[s,n]>1:
   hits=[areas[i][1] for i in tree.query(Point(float(x),float(y)),predicate='intersects') if areas[i][0]==s]
   full+=' ('+(', '.join(hits) if hits else y+', '+x)+')'
   if (s,full) in seen:full+=' '+y+', '+x
  assert (s,full) not in seen
  seen.add((s,full))
  print(s,full,y,x,sep='|',file=out)
print(len(places))
