"""Extract OSM places, addresses and drivable ways into temporary files."""
import osmium,pickle,sys
folder=sys.argv[2]+'/'
roads=open(folder+'roads.tmp','wb')
pois=open(folder+'places.tmp','wb')
extra=open(folder+'extra.tmp','wb')
types={'motorway':65,'trunk':55,'primary':45,'secondary':40,'tertiary':35,'residential':22,'unclassified':25,'living_street':10,'service':10,'motorway_link':30,'trunk_link':30,'primary_link':25,'secondary_link':25,'tertiary_link':20}
def point(p):return round(p.lat*1e6),round(p.lon*1e6)
def poi(t,p):
    place=t.get('place','')
    cat=next((t.get(k) for k in ('shop','amenity','tourism','healthcare','leisure','emergency','office','historic','craft','aeroway','public_transport','place') if t.get(k)),None)
    if not cat and t.get('natural') in ('peak','spring','cave_entrance','waterfall'):cat=t.get('natural')
    if not cat and t.get('highway') in ('trailhead','rest_area','services'):cat=t.get('highway')
    address=' '.join(filter(None,[t.get('addr:housenumber'),t.get('addr:street')]))
    name=t.get('name') or t.get('brand')
    if not cat and not address and not (name and t.get('building')):return
    if not name and not address and cat not in ('fuel','hospital','parking','pharmacy','drinking_water','toilets','camp_site','shelter','charging_station','trailhead','picnic_site','fire_station','police','viewpoint','rest_area'):return
    pickle.dump((p,name or '',cat or 'address',address,t.get('addr:city',''),t.get('addr:state',''),t.get('addr:postcode',''),t.get('brand',''),place),pois)
class Extract(osmium.SimpleHandler):
    def node(self,n):
        t=n.tags
        if not t:return
        if t.get('barrier') in ('gate','lift_gate','bollard','block','chain','bus_trap','swing_gate','jersey_barrier') and t.get('motor_vehicle',t.get('access')) not in ('yes','permissive','public'):pickle.dump(n.id,extra)
        poi(t,point(n.location))
    def way(self,w):
        t=w.tags
        kind=t.get('highway')
        drive=kind in types and t.get('area')!='yes' and t.get('motorcar',t.get('motor_vehicle',t.get('vehicle',t.get('access','yes')))) in ('yes','public','permissive','designated') and t.get('service') not in ('driveway','emergency_access','drive-through') and not any(k in t for k in ('access:conditional','motor_vehicle:conditional','oneway:conditional','ford','construction'))
        shop=w.is_closed() and any(k in t for k in ('name','amenity','shop','addr:street','tourism','brand','leisure'))
        if not drive and not shop:return
        if not all(n.location.valid() for n in w.nodes):return
        pts=[(n.ref,*point(n)) for n in w.nodes]
        if len(pts)<2:return
        if shop:poi(t,tuple(round(sum(p[j] for p in pts[:-1])/(len(pts)-1)) for j in (1,2)))
        if not drive:return
        one=t.get('oneway','yes' if t.get('junction')=='roundabout' or kind=='motorway' else 'no')
        if one not in ('-1','yes','true','1','no','false','0'):return
        if one=='-1':pts.reverse()
        name=t.get('name') or t.get('ref') or kind.replace('_',' ').title()
        speed=types[kind]
        if t.get('surface') in ('gravel','unpaved','dirt','ground'):speed=min(speed,12)
        pickle.dump((w.id,pts,name,speed,one not in ('no','false','0')),roads)
    def relation(self,r):
        if r.tags.get('type')=='restriction':
            pickle.dump((r.tags.get('restriction',''),[(m.role,m.type,m.ref) for m in r.members]),extra)
Extract().apply_file(sys.argv[1],locations=True,idx='sparse_mem_array')
