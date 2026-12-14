"""Validate complete credited audio, optional APK and original downloads."""
from pathlib import Path
import json,sys,zipfile,subprocess
root=Path('app/src/main/assets')
rows=(root/'songs.psv').read_text().splitlines()
assert len(rows)==10
apk=zipfile.ZipFile(sys.argv[1]) if len(sys.argv)>1 and sys.argv[1]!='-' else None
def decode(p):
    return subprocess.check_output(['ffmpeg','-v','error','-xerror','-i',p,'-map','0:a','-f','hash','-'])
seen=set()
for i,row in enumerate(rows):
    album,title,ms,name,digest=row.split('|')
    path=root/f'campfire/fire{i}.mp3'
    info=json.loads(subprocess.check_output(['ffprobe','-v','error','-show_format','-of','json',path]))['format']
    tags=info['tags']
    assert tags['title']==title and tags['artist']=='Josh Woodward'
    assert tags['copyright']=='http://creativecommons.org/licenses/by/3.0/'
    assert abs(float(info['duration'])*1000-int(ms))<100 and int(ms)>180000
    if apk:
        key='assets/'+str(path.relative_to(root))
        assert apk.getinfo(key).compress_type==zipfile.ZIP_STORED and apk.read(key)==path.read_bytes()
    pcm=decode(path)
    if len(sys.argv)>2:assert pcm==decode(Path(sys.argv[2])/name),title
    seen.add(pcm)
    print(title,ms,flush=True)
assert len(seen)==len(rows)
