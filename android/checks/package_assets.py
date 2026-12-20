"""Check the actual packaged bytes against the local build inputs."""
from pathlib import Path
import sys, zipfile, hashlib
root = Path(__file__).resolve().parents[1]/'app/src/main/assets'
required = {'wv/atlas/addresses.gz','wv/atlas/d_383_-817.gz','wv/atlas/d_383_-817.jpg','hud.html','relief.bin','relief.webp','world.db','wv/search.db','wv/streets/index.txt','wv/car.gz','hiking.gz','ridge.gz'}
required.update('wv/'+part+str(i)+'.gz' for part in ('field','outdoors') for i in range(3))
required.update(f'campfire/fire{i}.mp3' for i in range(10))
inputs = {p.relative_to(root).as_posix():p for p in root.rglob('*') if p.is_file() and not p.name.startswith('.')}
assert required <= inputs.keys(),required-inputs.keys()
def digest(f):
    h=hashlib.sha256()
    for block in iter(lambda:f.read(1048576),b''):h.update(block)
    return h.digest()
with zipfile.ZipFile(sys.argv[1]) as apk:
    names = [p[7:] for p in apk.namelist() if p.startswith('assets/') and not p.endswith('/')]
    assert len(set(names))==len(names)
    assert set(names)==inputs.keys(),set(names)^inputs.keys()
    for name,path in inputs.items():
        with apk.open('assets/'+name) as src,path.open('rb') as ref:
            assert digest(src)==digest(ref),name
    print('PASS packaged asset digests',len(names))
