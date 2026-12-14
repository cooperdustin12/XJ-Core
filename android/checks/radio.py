from pathlib import Path
from collections import Counter
from decimal import Decimal
rows=[s.split('|') for s in (Path(__file__).resolve().parents[1]/'app/src/main/assets/radio.psv').read_text().splitlines()]
assert Counter(r[0] for r in rows)==dict(GMRS=30,FRS=22,CB=40,MURS=5,NOAA=7,HAM=44,Aviation=44)
assert len({tuple(r[:3]) for r in rows})==192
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
        assert ref in {'cb','key','aim','crw','nws','arrl'} or re.fullmatch(r'(87|95|97)\.\d+',ref)
    if k=='Community custom':
        assert '95.931' in refs and set(refs.split()) & {'cb','key'}
    if s=='NOAA':assert re.search(r'[WK][A-Z]{2}\d\d',d)
aviation={f:(c,d) for s,c,f,d,*_ in rows if s=='Aviation'}
assert len(aviation)==44
assert aviation['121.500'][0]=='Distress'
assert aviation['122.750'][0]=='Fixed wing'
assert aviation['123.025'][0]=='Helicopter'
assert aviation['122.900'][0]=='MULTICOM'
assert aviation['123.450'][0]=='Flight test'
assert {f for f,(c,d) in aviation.items() if c=='UNICOM'}==set('122.700 122.725 122.800 122.950 122.975 123.000 123.050 123.075'.split())
assert {f for f,(c,d) in aviation.items() if c.startswith('KCRW')}=={'125.700','121.800','127.600'}
assert any(s=='CB' and c=='CH 9' and 'traveler assistance only' in d and k=='FCC rule' for s,c,f,d,k,_ in rows)
print('192 source-tagged records. Channel, repeater pairing and aviation checks passed.')
