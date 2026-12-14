"""Build the offline international station index from Radio Browser public metadata."""
import json, sqlite3, sys, re, unicodedata
from urllib.parse import urlsplit
from pathlib import Path
import urllib.request

def clean(s):
    return ' '.join(str(s or '').split()).replace('|',' ')[:150]
def fold(s):
    return ''.join(c for c in unicodedata.normalize('NFD',s.lower()) if unicodedata.category(c)!='Mn')
def usable(x):
    url=x['url'].strip()
    try:
        u=urlsplit(url)
        if u.scheme!='https' or u.port not in (None,443) or u.username or u.password or not re.fullmatch(r'[a-z0-9.-]+\.[a-z]{2,}',u.hostname or ''):return False
        if u.hostname.endswith(('.local','.lan','.internal','.localhost','.home','.arpa','.invalid','.test')) or len(url)>420:return False
    except ValueError:return False
    if re.search(r'somafm|[\s\\]|(?:token|signature|expires|auth|key|listenerid|uuid|sessionid|password|apikey|user_id)=|\.(?:pls|asx|m3u|xspf)$',url.lower() or '') or u.path.lower().endswith(('.pls','.m3u','.asx','.xspf')):return False
    if x['codec'] not in ['AAC','AAC+','MP3'] or not x['lastcheckok'] or not re.fullmatch('[A-Z]{2}',x['countrycode']):return False
    if 'somafm' in x['name'].lower() or not clean(x['name']) or 'somafm' in (x['homepage'] or '').lower():return False
    return True
if len(sys.argv)<2:
    req=urllib.request.Request('https://de1.api.radio-browser.info/json/stations/search?hidebroken=true&order=clickcount&reverse=true&limit=100000',headers={'User-Agent':'XJDrive/0.9'})
    source=json.load(urllib.request.urlopen(req,timeout=120))
else: source=json.load(open(sys.argv[1]))
featured=set(Path('tools/music-featured.txt').read_text().splitlines())
out=Path('app/src/main/assets/world.db')
out.unlink(missing_ok=True)
db=sqlite3.connect(out)
db.execute('create table streams(id integer primary key, name text, code text, region text, lang text, tags text, rate integer, codec text, url text, words text, featured integer)')
seen=set()
for x in source:
    if not usable(x):continue
    url=x['url'].strip()
    if url in seen:continue
    seen.add(url)
    name,cc,state,lang,tags=[clean(x[k]) for k in ['name','countrycode','state','language','tags']]
    rate=x['bitrate'] if 8<=x['bitrate']<=512 else 0
    key=fold(' '.join([name,cc,clean(x['country']),state,lang,tags]))
    db.execute('insert into streams values(null,?,?,?,?,?,?,?,?,?,?)',(name,cc,state,lang,tags,rate,x['codec'],url,key,int(url in featured)))
db.execute('create index countries on streams(code)')
db.execute('create index picks on streams(featured)')
db.commit()
print(db.execute('select count(*),count(distinct code),sum(featured),sum(rate between 8 and 64) from streams').fetchone())
print(db.execute('select code,count(*) from streams group by code order by 2 desc limit 15').fetchall())
