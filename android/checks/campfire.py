"""Check decoded tracks and optionally compare against the packaged APK."""
from pathlib import Path
import subprocess, json, sys, zipfile, hashlib
apk=zipfile.ZipFile(sys.argv[1]) if len(sys.argv)>1 else None
seen=set()
for i,duration in enumerate([115.7,108.4,92.9,130.4,94]):
    name=f'assets/campfire/fire{i}.m4a'
    path=Path('app/src/main')/name
    meta=json.loads(subprocess.check_output(['ffprobe','-v','error','-show_format','-show_streams','-of','json',path]))
    track=meta['streams'][0]
    assert track['codec_name']=='aac' and track['channels']==2
    assert abs(float(meta['format']['duration'])-duration)<0.1
    pcm=subprocess.check_output(['ffmpeg','-v','error','-xerror','-i',path,'-f','s16le','-'])
    assert any(pcm)
    seen.add(hashlib.sha256(pcm).digest())
    if apk:
        assert apk.getinfo(name).compress_type==zipfile.ZIP_STORED
        assert apk.read(name)==path.read_bytes()
    print(meta['format']['tags']['title'],duration)
assert len(seen)==5
