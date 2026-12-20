"""Check installed metadata wiring, navigation labels and release consistency."""
from pathlib import Path
import re,sys,subprocess,zipfile
root=Path("app/src/main/java/dev/xjcore/trail")
home=(root/"Home.kt").read_text()
assert 'action("Menu"){menu()}' in home and 'action("About",true){aboutDrive()}' in home
assert 'getPackageInfo(packageName,0)' in home and 'info.longVersionCode' in home
assert 'info.versionName' in home
labels=re.findall(r'item\("([^"]+)"',home)
assert len(set(labels))==20 and len(labels)==20
gradle=Path("app/build.gradle").read_text()
version=re.search(r"versionName '([^']+)'",gradle)[1]
code=re.search(r"versionCode (\d+)",gradle)[1]
for file in ["MainActivity","Track","TrailService"]:
    assert version in (root/(file+".kt")).read_text()
if len(sys.argv)>1:
    apk=sys.argv[1]
    meta=subprocess.check_output(["aapt","dump","badging",apk],text=True).splitlines()[0]
    assert f"versionCode='{code}'" in meta and f"versionName='{version}'" in meta
    with zipfile.ZipFile(apk) as z:
        dex=b"\0".join(z.read(n) for n in z.namelist() if n.startswith("classes") and n.endswith(".dex"))
        for label in labels+["About XJ Drive","Copy version details","getPackageInfo"]:
            assert label.encode() in dex,label
print("PASS release",version,code,"and",len(labels),"menu entries")
