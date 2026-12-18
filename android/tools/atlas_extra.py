"""Run with a WV Geofabrik extract and a working folder. Outputs OSM derivatives under ODbL."""
import osmium,sys,pickle,collections
from pathlib import Path
folder=Path(sys.argv[2])
out=open(folder/'extra.pickle','wb')
seen=set()
stats=collections.Counter()
class Detail(osmium.SimpleHandler):
 def poi(self,t,p):
  if t.get('access') in ('private','no'):return
  kind=next((t.get(k) for k in ('shop','amenity','tourism','healthcare','leisure','emergency','office','historic','craft','aeroway','public_transport','natural','man_made','sport','railway','waterway','barrier','highway') if t.get(k)),None)
  if not kind:return
  if kind in ('yes','no','residential','primary','secondary','tertiary','service','track','path','footway','motorway','unclassified','stream','river','ditch','drain','water','wood','forest','rail','traffic_signals','crossing'):return
  name=t.get('name') or t.get('brand') or ''
  if not name and kind not in ('bench','picnic_table','playground','dog_park','sports_centre','pitch','swimming_pool','fishing','bicycle_parking','boat_rental','boat_launch','slipway','pier','parking','toilets','atm','water_point','drinking_water','defibrillator','shelter','recycling','charging_station','fuel','car_wash','laundry','gate','lift_gate','ford','waterfall','spring','trailhead','rest_area','viewpoint','bus_stop','camp_site','waste_disposal','sanitary_dump_station','picnic_site','parking_entrance','information','post_box','public_bath','vending_machine','telephone','ferry_terminal','fire_station','police'):return
  tags={k:t.get(k) for k in ('addr:city','addr:housenumber','addr:street','addr:postcode','cuisine','brand','phone','contact:phone','website','contact:website','opening_hours','wheelchair','fee','surface','sport','ele','alt_name','operator','access','ref') if t.get(k)}
  pickle.dump(('poi',p,name,kind,tags),out);stats['poi']+=1
 def node(self,n):
  if n.tags and n.location.valid():self.poi(n.tags,(n.location.y,n.location.x))
 def way(self,w):
  t=w.tags
  if not t:return
  h=t.get('highway')
  road=h and t.get('name') and h not in ('abandoned','construction','proposed') and t.get('access') not in ('private','no')
  area=w.is_closed() and (t.get('landuse') or t.get('leisure') or t.get('amenity') or t.get('natural'))
  if not (road or area or w.is_closed() and (t.get('name') or t.get('shop') or t.get('tourism'))):return
  pts=[(p.location.y,p.location.x) for p in w.nodes if p.location.valid()]
  if len(pts)<2:return
  mid=pts[len(pts)//2]
  if road:
   key=(t['name'],mid[0]//150000,mid[1]//150000)
   if key not in seen:
    seen.add(key);pickle.dump(('road',mid,t['name'],h,t.get('surface','')),out);stats['roads']+=1
  if not w.is_closed():return
  y,x=zip(*pts[:-1])
  self.poi(t,(round(sum(y)/len(y)),round(sum(x)/len(x))))
  if not area or len(pts)>30000:return
  kind=next((i for i,values in enumerate((('residential',),('industrial','quarry','construction'),('commercial','retail'),('farmland','orchard','farmyard','meadow','grass'),('wetland','marsh'),('park','nature_reserve','recreation_ground','golf_course','playground','pitch','garden'),('parking',),('school','college','university','hospital'),('cemetery','grave_yard'))) if any(t.get(k) in values for k in ('landuse','leisure','amenity','natural'))),None)
  if kind is not None:
   pickle.dump(('polygon',pts,kind),out);stats[kind]+=1
Detail().apply_file(sys.argv[1],locations=True,idx='sparse_mem_array')
print(stats)
