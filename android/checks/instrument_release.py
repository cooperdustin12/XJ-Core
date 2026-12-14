"""Compare two preview APKs. Run with previous and new APK paths."""
import sys,subprocess,zipfile
old,new=sys.argv[1:]
def dump(*args):
    return subprocess.check_output(args,text=True)
def cert(p):
    return next(x for x in dump("apksigner","verify","--print-certs",p).splitlines() if "SHA-256 digest" in x)
assert cert(old)==cert(new)
assert dump("aapt","dump","permissions",old)==dump("aapt","dump","permissions",new)
assert 'dev.xjcore.trail.Instruments' in dump('aapt','dump','xmltree',new,'AndroidManifest.xml') or '.Instruments' in dump('aapt','dump','xmltree',new,'AndroidManifest.xml')
with zipfile.ZipFile(old) as a,zipfile.ZipFile(new) as b:
    def assets(z):return {s for s in z.namelist() if s.startswith('assets/')}
    assert assets(a)<=assets(b) and assets(b)-assets(a)<=set(['assets/relief.bin','assets/relief.webp'])
    for name in assets(a):assert a.read(name)==b.read(name),name
    print("PASS signature, permissions, Instruments and",len(assets(b)),"identical assets")
