"""Build a read-only offline FTS4 directory from extract.py output."""
import pickle,sys,sqlite3,os,re,math
from scipy.spatial import cKDTree
def read(path):
    with open(path,'rb') as f:
        while True:
            try: yield pickle.load(f)
            except EOFError:return
cache=sys.argv[1]
target=sys.argv[2]
if os.path.exists(target):os.remove(target)
db=sqlite3.connect(target)
db.executescript("""pragma journal_mode=off; pragma synchronous=off;
create virtual table directory using fts4(title,kind,address,locality,alias,y,x,notindexed=y,notindexed=x,tokenize=unicode61);
""")
def xy(p):return p[0]*.1112,p[1]*.087
towns=[(xy(p),name) for p,name,cat,addr,city,state,zip_,brand,place in read(cache+'/places.tmp') if name and place in ('city','town','village','hamlet')]
tree=cKDTree([t[0] for t in towns])
roads=[]
for _,pts,name,speed,one in read(cache+'/roads.tmp'):
    if speed>10 and name not in ('Residential','Primary','Secondary','Unclassified','Tertiary','Trunk','Motorway'):
        roads.extend((xy(p[1:]),name) for p in pts[::4])
streets=cKDTree([r[0] for r in roads])
seen=set()
for p,name,kind,addr,city,state,zip_,brand,place in read(cache+'/places.tmp'):
    k=kind.replace('_',' ').title()
    title=name or addr or k
    locality=', '.join(filter(None,[city,state])) if city else ''
    if place and not locality:locality=k
    if not locality:
        ds,j=tree.query(xy(p))
        locality='Near '+towns[j][1] if ds<32000 else 'Locality unavailable'
        if state:locality+=', '+state
    if zip_:locality+=' '+zip_
    if not addr and not place:
        ds,j=streets.query(xy(p))
        if ds<220:addr='By '+roads[j][1]
    if title==addr:addr=''
    key=(title,k,p)
    if key in seen:continue
    seen.add(key)
    alias={'fuel':'gas gasoline petrol','hospital':'medical emergency','pharmacy':'medicine','supermarket':'groceries grocery','camp_site':'camping campground','fast_food':'restaurant','police':'emergency','fire_station':'emergency'}.get(kind,'')
    db.execute('insert into directory values(?,?,?,?,?,?,?)',(title,k,addr,locality,brand+' '+alias,*p))
db.execute("insert into directory(directory) values('optimize')")
db.commit()
print('rows',len(seen))
print(db.execute("select kind,count(*) from directory where directory match 'walmart*' group by kind").fetchall())
print(db.execute("select title,kind,address,locality from directory where directory match 'walmart*' and kind!='Fuel' limit 8").fetchall())
db.close()
