"""Build a private offline map from a regional OSM PBF and local GPX files.
Usage: python build_atlas.py region.osm.pbf output.xjmap drives/*.gpx
Requires osmium. Do not commit local data or generated packs.
"""
import gzip, math, struct, sys, xml.etree.ElementTree as ET
from collections import Counter
import osmium

source, dest, *files = sys.argv[1:]
points = [(float(p.get("lat")), float(p.get("lon"))) for f in files
          for p in ET.parse(f).findall(".//{*}trkpt")]
# Round outward so edge coordinates do not represent individual trip endpoints.
lat, lon = zip(*points)
bounds = [math.floor((min(lat)-.035)*10)/10, math.floor((min(lon)-.045)*10)/10,
          math.ceil((max(lat)+.035)*10)/10, math.ceil((max(lon)+.045)*10)/10]
south, west, north, east = bounds
counts = Counter()
def coord(v):
    return round(v*1000000)
def inside(y,x):
    return south <= y <= north and west <= x <= east
def feature(kind,name,pts):
    if len(pts)>50000: return
    label = name[:80].encode('utf8')
    out.write(struct.pack('>BHI',kind,len(label),len(pts)))
    out.write(label)
    for y,x in pts: out.write(struct.pack('>ii',coord(y),coord(x)))
    counts[kind]+=1

class Atlas(osmium.SimpleHandler):
    def node(self,n):
        if n.tags.get('place') in ('city','town','village','hamlet','suburb','neighbourhood') and n.tags.get('name'):
            if inside(n.location.lat,n.location.lon):
                feature(5,n.tags['name'],[(n.location.lat,n.location.lon)])
    def way(self,w):
        h=w.tags.get('highway')
        if h:
            if h in ('construction','proposed','abandoned','platform','elevator'): return
            if h in ('motorway','trunk','primary','secondary','tertiary'): k=4
            elif h in ('footway','steps','cycleway','path','track','bridleway'): k=2
            else: k=3
        elif w.tags.get('waterway') in ('stream','river','canal','ditch'): k=1
        elif w.is_closed() and (w.tags.get('natural')=='water' or w.tags.get('waterway')=='riverbank'): k=0
        elif w.is_closed() and (w.tags.get('landuse')=='forest' or w.tags.get('natural')=='wood'): k=6
        else: return
        pts=[(p.lat,p.lon) for p in w.nodes if p.location.valid()]
        if len(pts)<2:return
        y,x=zip(*pts)
        if min(y)>north or max(y)<south or min(x)>east or max(x)<west:return
        name=w.tags.get('name') or w.tags.get('ref') or ''
        if k in (0,6):
            if all(inside(*p) for p in pts):feature(k,name,pts)
            return
        # Keep adjacent edge vertices for line continuity, never join across an excursion.
        run=[]
        for a,b in zip(pts,pts[1:]):
            if inside(*a) or inside(*b):
                if not run:run.append(a)
                run.append(b)
            elif run:
                feature(k,name,run);run=[]
        if run:feature(k,name,run)

with gzip.open(dest,'wb',compresslevel=6) as out:
    out.write(b'XJM1'+struct.pack('>iiii',*map(coord,bounds)))
    Atlas().apply_file(source,locations=True,idx='sparse_mem_array')
    out.write(b'\xff')
print('point count',len(points),'extent km',round((east-west)*111.195*math.cos(math.radians(sum(lat)/len(lat))),1),round((north-south)*111.195,1),'features',counts)
