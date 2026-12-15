"""Run with the previous preview APK and the proposed update, in that order."""
import subprocess, sys, re

def preview(path):
    def output(*args):
        return subprocess.check_output([*args,path],text=True)
    meta=output("aapt","dump","badging")
    if not meta.startswith("package: name='dev.xjcore.trail.wv.preview' ") or "application-label:'XJ Drive Preview'" not in meta:
        sys.exit("Wrong preview package or label: "+path)
    signature=output("apksigner","verify","--print-certs")
    digest=re.findall(r"certificate SHA-256 digest: (\w+)",signature)
    if digest!=["7f57a423493b52076a118ecf08fcfc2d28e99f7555e09cf0031168f6539d8d98"]:
        sys.exit("Unexpected preview signing certificate")
    output("zipalign","-c","4")
    return int(re.search(r"versionCode='(\d+)'",meta)[1])

old,new=map(preview,sys.argv[1:])
if new<=old:
    sys.exit("Preview build number must increase")
print("PASS preview package, label, signing certificate, alignment and version",old,new)
