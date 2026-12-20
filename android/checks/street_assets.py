"""Audit all offline street tiles and pin unchanged assets to the trusted build 49 Preview."""
import hashlib, struct, gzip, sys, zipfile, io, collections
from pathlib import Path

def sha(data):return hashlib.sha256(data).hexdigest()
def file_sha(path):
    digest=hashlib.sha256()
    with open(path,'rb') as f:
        for block in iter(lambda:f.read(1048576),b''):digest.update(block)
    return digest.hexdigest()
def require(ok,what):
    if not ok:raise ValueError(what)

def decode(key,data,stats):
    f=io.BytesIO(gzip.decompress(data))
    require(f.read(4)==b'XJS1',key)
    while True:
        kind=f.read(1)[0]
        if kind==255:break
        y,x,n=struct.unpack('>iiB',f.read(9))
        require(30<=kind<=36 and n<=96 and key==f'd_{y//100000}_{x//100000}',key)
        label=f.read(n).decode()
        if kind==36:require(0<=int(label)<360,key)
        elif kind==30:require(label.strip(),key)
        else:require(not label,key)
        stats[kind]+=1
    require(not f.read(),key)

def verify_lane_index(z,atlas):
    lanes=sorted(row for n in atlas if n.endswith('.gz') and '/d_' in n
                     for row in gzip.decompress(z.read(n)).splitlines() if row.startswith(b'L\t'))
    require(len(lanes)==821 and z.read('assets/wv/lanes.tsv')==b'\n'.join(lanes)+b'\n','Independent lane index')

def main(apk,preview):
    require(file_sha(preview)=='196996f00728605a76a95bb37dd6737f9ea90be0d08a035cb39734812f82e153','Unexpected Preview input')
    prefix='assets/wv/streets/'
    with zipfile.ZipFile(apk) as z,zipfile.ZipFile(preview) as old:
        assets={p for p in old.namelist() if p.startswith('assets/')}
        for name in assets-{'assets/hud.html'}:
            require(sha(old.read(name))==sha(z.read(name)),name)
        index=z.read(prefix+'index.txt')
        require(sha(index)=='686f639feaa25a098d951f01e70083df2d4b0823b696428a9a4de5ebfd54c027','Wrong street snapshot')
        table=dict(row.split() for row in index.decode().splitlines())
        require(len(table)==557,'Street tile count')
        expected=assets|{prefix+'index.txt'}|{prefix+k+'.xjs' for k in table}
        extra='assets/wv/atlas/'
        atlas=sorted(n for n in z.namelist() if n.startswith(extra))
        snapshot=hashlib.sha256()
        for n in atlas:
            snapshot.update(n[len(extra):].encode()+b'\0'+hashlib.sha256(z.read(n)).digest())
        require(len(atlas)==861 and snapshot.hexdigest()=='0c5b29a9398f056606befe28625f3ac1df075f487cff32bf477e961e6d760a8e','Atlas snapshot')
        verify_lane_index(z,atlas)
        expected.add('assets/wv/lanes.tsv')
        roads='assets/wv/roads/'
        road_index=z.read(roads+'index.txt')
        require(sha(road_index)=='d920092eef817376f0ccd602c1bfddcf2cc664d25df944b1cb2029f56916b454','Road index mismatch')
        expected.add(roads+'index.txt')
        for key,digest in (line.split() for line in road_index.decode().splitlines()):
            path=roads+key+'.gz'
            require(sha(z.read(path))==digest,path)
            expected.add(path)
        expected.update(atlas)
        require(expected=={n for n in z.namelist() if n.startswith('assets/')},'Unexpected asset set')
        stats=collections.Counter()
        for k,h in table.items():
            data=z.read(prefix+k+'.xjs')
            require(sha(data)==h,k)
            decode(k,data,stats)
        print('PASS baseline except HUD, street integrity, feature counts',sorted(stats.items()))
if __name__=='__main__': main(*sys.argv[1:])
