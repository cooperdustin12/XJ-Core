"""Offline catalog audit. Does not contact any station."""
import sqlite3
from pathlib import Path
from urllib.parse import urlsplit

db=sqlite3.connect('file:app/src/main/assets/world.db?mode=ro',uri=True)
assert db.execute('pragma integrity_check').fetchone()==('ok',)
total,countries,small,featured=db.execute('select count(*),count(distinct code),sum(rate between 8 and 64),sum(featured) from streams').fetchone()
assert total>0 and countries>1 and small>0
picks=set(Path('tools/music-featured.txt').read_text().splitlines())
seen=set()
for name,code,url,codec,flag in db.execute('select name,code,url,codec,featured from streams'):
    link=urlsplit(url)
    assert name.strip() and len(code)==2 and codec in ('AAC','AAC+','MP3')
    assert link.scheme=='https' and link.hostname and not link.username and not link.password
    assert flag==(url in picks)
    assert url not in seen
    seen.add(url)
for cc,word in [('BR','radio'),('JP','pop'),('DE','rock'),('ZA','music'),('GB','80s')]:
    assert db.execute('select count(*) from streams where code=? and instr(words,?)>0',(cc,word)).fetchone()[0]>0
q='select id from streams where rate between 8 and 64 order by featured desc,id limit 80 offset ?'
assert not set(db.execute(q,(0,))) & set(db.execute(q,(80,)))
print('PASS catalog, distinct URLs, filters and paging',total,countries,small,featured)
