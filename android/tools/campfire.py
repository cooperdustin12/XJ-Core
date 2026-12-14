"""Download pinned Josh Woodward recordings. Keep original sound and license tags."""
from mutagen.id3 import ID3, COMM
from pathlib import Path
import hashlib, urllib.parse, urllib.request, sys
root=Path('app/src/main/assets')
out=root/'campfire'
out.mkdir(exist_ok=True)
for i,line in enumerate((root/'songs.psv').read_text().splitlines()):
    album,title,ms,name,digest=line.split('|')
    url='https://archive.org/download/jamendo-'+album+'/'+urllib.parse.quote(name)
    data=(Path(sys.argv[1])/name).read_bytes() if len(sys.argv)>1 else urllib.request.urlopen(url,timeout=120).read()
    if hashlib.sha256(data).hexdigest()!=digest:
        raise ValueError('Unexpected recording for '+title)
    dest=out/f'fire{i}.mp3'
    dest.write_bytes(data)
    tags=ID3(dest)
    tags.delall('APIC')
    tags.add(COMM(encoding=1,lang='eng',desc='Source',text=[f'https://archive.org/details/jamendo-{album} | www.joshwoodward.com | artwork omitted']))
    tags.save(dest,v2_version=3)
for legacy in out.glob('fire[0-4].m4a'):
    legacy.unlink()
