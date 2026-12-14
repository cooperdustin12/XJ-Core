from pathlib import Path
from collections import Counter
from decimal import Decimal
rows=[s.split('|') for s in (Path(__file__).resolve().parents[1]/'app/src/main/assets/radio.psv').read_text().splitlines()]
assert Counter(r[0] for r in rows)==dict(GMRS=30,FRS=22,CB=40,MURS=5,NOAA=7,HAM=44)
assert len({tuple(r[:3]) for r in rows})==148
assert all(len(r)==4 and all(r) for r in rows)
lookup={(s,ch):Decimal(f) for s,ch,f,d in rows if s in ['GMRS','FRS','CB']}
for i in range(1,23):
    ch='CH '+str(i)
    expected=(4625625+250*(i-1) if i<8 else 4675625+250*(i-8) if i<15 else 4625500+250*(i-15))
    assert lookup['FRS',ch]*10000==expected==lookup['GMRS',ch]*10000
    if i>=15:
        assert lookup['GMRS','Input '+str(i)]==lookup['GMRS',ch]+5
cb=[i for i in range(26965,27406,10) if i not in (26995,27045,27095,27145,27195)]
cb[22:25]=[27255,27235,27245]
assert [lookup['CB','CH '+str(i)]*1000 for i in range(1,41)]==cb
assert [Decimal(f)*1000 for s,ch,f,d in rows if s=='NOAA']==list(range(162400,162551,25))
assert [Decimal(f)*1000 for s,ch,f,d in rows if s=='MURS']==[151820,151880,151940,154570,154600]
print('148 records, counts, descriptions, channel tables and repeater pairs OK')
