from pathlib import Path
from collections import Counter
from decimal import Decimal
rows=[s.split('|') for s in (Path(__file__).resolve().parents[1]/'app/src/main/assets/radio.psv').read_text().splitlines()]
assert Counter(r[0] for r in rows)==dict(GMRS=30,FRS=22,CB=40,MURS=5,NOAA=7,HAM=93,Aviation=158)
assert len({tuple(r[:3]) for r in rows})==355
assert all(len(r)==6 and all(r) for r in rows)
lookup={(s,ch):Decimal(f) for s,ch,f,d,*_ in rows if s in ['GMRS','FRS','CB']}
for i in range(1,23):
    ch='CH '+str(i)
    expected=(4625625+250*(i-1) if i<8 else 4675625+250*(i-8) if i<15 else 4625500+250*(i-15))
    assert lookup['FRS',ch]*10000==expected==lookup['GMRS',ch]*10000
    if i>=15:
        assert lookup['GMRS','Input '+str(i)]==lookup['GMRS',ch]+5
cb=[i for i in range(26965,27406,10) if i not in (26995,27045,27095,27145,27195)]
cb[22:25]=[27255,27235,27245]
assert [lookup['CB','CH '+str(i)]*1000 for i in range(1,41)]==cb
assert [Decimal(f)*1000 for s,ch,f,d,*_ in rows if s=='NOAA']==list(range(162400,162551,25))
assert [Decimal(f)*1000 for s,ch,f,d,*_ in rows if s=='MURS']==[151820,151880,151940,154570,154600]
import re
for s,ch,f,d,k,refs in rows:
    for ref in refs.split():
        assert re.fullmatch(r'(nav|nasr)[0-9A-Z]{3,4}',ref) or ref in {'gm1','gm2','net','nts','rb','cb','key','aim','crw','nws','arrl'} or re.fullmatch(r'(87|95|97)\.\d+',ref)
    if k=='Community custom':
        assert '95.931' in refs and set(refs.split()) & {'cb','key'}
    if s=='NOAA':assert re.search(r'[WK][A-Z]{2}\d\d',d)
aviation={f:(c,d) for s,c,f,d,*_ in rows if s=='Aviation' and not _[0].startswith('WV')}
assert len(aviation)==41
assert aviation['121.500'][0]=='Distress'
assert aviation['122.750'][0]=='Fixed wing'
assert aviation['123.025'][0]=='Helicopter'
assert aviation['122.900'][0]=='MULTICOM'
assert aviation['123.450'][0]=='Flight test'
assert {f for f,(c,d) in aviation.items() if c=='UNICOM'}==set('122.700 122.725 122.800 122.950 122.975 123.000 123.050 123.075'.split())
assert {f for s,c,f,*_ in rows if c.startswith('KCRW')}>={'125.700','121.800','127.600'}
assert any(s=='CB' and c=='CH 9' and 'traveler assistance only' in d and k=='FCC rule' for s,c,f,d,k,_ in rows)
local=[r for r in rows if r[4].startswith('WV •')]
assert Counter(r[0] for r in local)==dict(Aviation=117,GMRS=16,HAM=49,NOAA=7)
air=[r for r in local if r[0]=='Aviation']
assert len(set(r[1].split()[0] for r in air))==32
for _,label,f,desc,_,refs in air:
    airport=label.split()[0]
    assert refs==f'nasr{airport} nav{airport}' and 118<=float(f)<137
assert sum(r[5]=='net rb' for r in local)==29
assert sum(r[3].count('(') for r in local if r[1].startswith('Input'))==24
assert all('95.359' in r[5] for r in rows if r[0] in ('CB','FRS','GMRS'))
print('355 entries including 189 WV cards. 32 airports, 49 nets and all 8 GMRS pairs checked.')
