"""Run once on a fresh 0116 directory after building the atlas. No user data."""
from pathlib import Path
import collections,math,sqlite3,re,shutil,gzip,struct
wv=Path('app/src/main/assets/wv')
dest=wv/'search.db'
tmp=wv/'search.working'
shutil.copyfile(dest,tmp)
db=sqlite3.connect(tmp)
def check():
    assert db.execute('pragma integrity_check').fetchone()[0]=='ok'
    for table in ('browse','locator'):
        assert not db.execute(f'select count(*) from {table} t left join directory d on d.rowid=t.id where d.rowid is null or d.y!=t.y or d.x!=t.x').fetchone()[0]
    assert not db.execute('select count(*) from directory where y not between -90000000 and 90000000 or x not between -180000000 and 180000000 or x is null or y is null').fetchone()[0]
    print('Rows, categories, locators:',[db.execute('select count(*) from '+t).fetchone()[0] for t in ['directory','browse','locator']])
check()
def footprint(y,x,title):
    with gzip.open(wv/f'd_{y//100000}_{x//100000}.xjmap') as f:
        assert f.read(20)[:4]==b'XJM1'
        while (kind:=f.read(1))!=b'\xff':
            length,n=struct.unpack('>Hi',f.read(6))
            name=f.read(length).decode()
            raw=f.read(8*n)
            if kind!=b'\x07' or name!=title:continue
            poly=list(struct.iter_unpack('>ii',raw))
            if sum((a>y)!=(c>y) and x<b+(d-b)*(y-a)/(c-a) for (a,b),(c,d) in zip(poly,poly[1:]+poly[:1]))%2:return True
    return False
with db:
    # Confirm operator-listed phone/address and the named OSM polygon before merging.
    rows=db.execute("""select d.rowid,title,y,x,address,source from directory d join info i on d.rowid=i.id where phone='+13044428989' and title="Tudor's Biscuit World" order by source""").fetchall()
    assert len(rows)==2 and rows[0][-1]=='OSM' and rows[1][-1]=='Overture' and rows[1][4]=='173 Virginia Ave'
    keep,title,y,x,*_=rows[0]
    drop=rows[1][0]
    assert footprint(y,x,title)
    db.execute("update directory set address='173 Virginia Ave',locality='Smithers, WV 25186',alias=alias||' breakfast brunch restaurant Fayette County US 60' where rowid=?",(keep,))
    db.execute("update info set extra=extra||' • Smithers address and phone from tudorsbiscuitworld.com/locations/ • approximate building center' where id=?",(keep,))
    for t in ['info','browse','refs','locator']:db.execute('delete from '+t+' where id=?',(drop,))
    db.execute('delete from directory where rowid=?',(drop,))
    groups=collections.defaultdict(list)
    aliases=[]
    for i,n,y,x,phone,source in db.execute('select d.rowid,title,y,x,phone,source from directory d left join info i on i.id=d.rowid'):
        clean=re.sub("['’‘ʼ]",'',n)
        if n!=clean:aliases.append((' '+clean,i))
        p=re.sub('[^0-9]','',phone or '')
        if len(p)==11 and p.startswith('1'):p=p[1:]
        if len(p)==10:groups[clean.casefold(),p].append((i,y,x,source))
    db.executemany("update directory set alias=coalesce(alias,'')||? where rowid=?",aliases)
    print('Aliases',len(aliases))
    flagged=set()
    for group in groups.values():
        for i,y,x,source in group:
            if any(s!=source and math.hypot((y-a)*.111,(x-b)*.111*math.cos(math.radians(y/1e6)))>100 for j,a,b,s in group):
                flagged.add(i)
    print('Cross-source same name/phone >100m records',len(flagged))
    db.execute('create table disputed(id integer primary key)')
    db.executemany('insert into disputed values (?)',[(i,) for i in flagged])
    db.execute("insert into directory(directory) values ('integrity-check')")
check()
for q in ['tudors* smithers*','tudors*','tudors* biscuit* world*','mcdonalds*','wendys*']:
 print(q,db.execute('select count(*) from directory where directory match ?',(q,)).fetchone())
db.close()
tmp.replace(dest)
