"""Build directed car graph. Input directory must be generated locally by extract.py."""
import os,sys,pickle,collections,math,array,struct,gzip,numpy as np
def rows(k):
    with open(sys.argv[1]+'/'+k+'.tmp','rb') as f:
        while True:
            try: yield pickle.load(f)
            except EOFError:return
block=set();rules=collections.defaultdict(list)
for r in rows('extra'):
    if type(r)==int:block.add(r);continue
    kind,mem=r
    ids={a:i for a,t,i in mem if a!='via' or t=='n'}
    if {'from','to','via'}<=ids.keys() and kind.startswith(('only_','no_')):
        rules[ids['via']].append((ids['from'],ids['to'],kind.startswith('only_')))
seen=set();keep=set(rules)
for w,pts,*_ in rows('roads'):
    for p,*_ in pts:
        if p in seen:keep.add(p)
        seen.add(p)
del seen
def xy(p):return p[1]*.111195,p[2]*.087
def reduce(ps):
    # Simplify only between junctions. Preserve bends and dense snap points.
    if len(ps)<3:return ps
    a,b=xy(ps[0]);y,x=xy(ps[-1]);dy=y-a;dx=x-b
    norm=max(.001,math.hypot(dy,dx))
    mid=len(ps)//2
    if norm<75 and len(ps)<100:
        maximum=0
        for j,p in enumerate(ps[1:-1],1):
            u,v=xy(p)
            delta=abs((u-a)*dx-(v-b)*dy)/norm
            if delta>maximum:maximum=delta;mid=j
        if maximum<4 and norm>1:return [ps[0],ps[-1]]
    return reduce(ps[:mid+1])[:-1]+reduce(ps[mid:])
ids={};coords=array.array('i');edges=array.array('i');names={}
def idx(p):
    if p[0] not in ids:
        ids[p[0]]=len(ids);coords.extend(p[1:])
    return ids[p[0]]
via=collections.defaultdict(list)
for w,pts,name,speed,one in rows('roads'):
    prev=0
    road=names.setdefault(name,len(names))
    for j in range(1,len(pts)):
        if pts[j][0] not in keep and pts[j][0] not in block and j!=len(pts)-1:continue
        part=reduce(pts[prev:j+1]);prev=j
        for a,b in zip(part,part[1:]):
            if a[0] in block or b[0] in block or a[0]==b[0]:continue
            u=idx(a);v=idx(b)
            weight=max(1,round(math.dist(xy(a),xy(b))*10/(speed*.44704)))
            edges.extend((u,v,road,weight))
            if not one:edges.extend((v,u,road,weight))
            for vertex,other in [(a,b),(b,a)]:
                if vertex[0] in rules:via[vertex[0]].append((w,idx(other)))
bans=set()
for key,around in via.items():
    for a,b,only in rules[key]:
        for wi,i in around:
            if wi!=a:continue
            for wj,j in around:
                if (wj==b)!=only:bans.add((i,ids[key],j))
print(len(ids),'nodes',len(edges)//4,'edges',len(names),'names',len(bans),'bans',flush=True)
e=np.frombuffer(edges,dtype='i4').reshape(-1,4)
e=e[np.argsort(e[:,0])]
offset=np.cumsum(np.bincount(e[:,0],minlength=len(ids)))
with gzip.open(sys.argv[2],'wb',compresslevel=3) as out:
    def numbers(v):out.write(np.asarray(v,dtype='>i4').tobytes())
    numbers([len(ids),len(e),len(names),len(bans)])
    numbers(coords);numbers(offset);numbers(e[:,1:]);numbers(list(bans))
    for n in names:
        b=n.encode();numbers([len(b)]);out.write(b)
