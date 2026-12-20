"""Source and package guard for the main map → dashboard and diagnostics paths."""
from pathlib import Path
import sys, zipfile
root=Path("app/src/main")
src=root/"java/dev/xjcore/trail"
home=(src/"Home.kt").read_text()
main=(src/"MainActivity.kt").read_text()
assert 'action("Dashboard",true){open(MainActivity::class.java)}' in home.split('sheet=box()')[0]
assert 'action("Diagnostics")' in home and 'putExtra("diag",true)' in home
assert '!intent.getBooleanExtra("diag",false)' in main
assert 'tab("HUD"){navigate(true)}' in main and 'tab("Diag"){navigate(false)}' in main
if len(sys.argv)>1:
    with zipfile.ZipFile(sys.argv[1]) as apk:
        assert apk.read("assets/hud.html")== (root/"assets/hud.html").read_bytes()
        dex=b"\0".join(apk.read(n) for n in apk.namelist() if n.startswith("classes") and n.endswith(".dex"))
        for name in (b'Dashboard, open full HUD',b'Diagnostics',b'Home',b'MainActivity',b'hud.html'):
            assert name in dex,name
print("PASS dashboard entry and diagnostics source checks", "and package contents" if len(sys.argv)>1 else "")
