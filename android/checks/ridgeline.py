"""Exercise the bundled HUD with real offline relief and synthetic GPS events."""
from itertools import accumulate
from math import cos, radians
from pathlib import Path
import os
import struct
from playwright.sync_api import sync_playwright, expect

assets = Path(__file__).resolve().parents[1]/'app/src/main/assets'
grid = []
with (assets/'relief.bin').open('rb') as relief:
    for y in range(-40,41):
        relief.seek((round((40.8-38.699)*1200)+y)*12722)
        row = list(accumulate(struct.unpack('>6361h', relief.read(12722))))
        grid.extend(row[round(3.268*1200)+round(i/cos(radians(38.699)))] for i in range(-40,41))
assert grid[3280] == 1435

with sync_playwright() as p:
    browser = p.chromium.launch(executable_path=os.getenv('CHROMIUM'), args=['--disable-gpu'])
    page = browser.new_page()
    errors = []
    page.on('pageerror', lambda e: errors.append(str(e)))
    page.goto((assets/'hud.html').as_uri())
    page.evaluate("a=>window.terrain(a,'Map pin')", grid)
    for w,h in [(320,470),(390,720),(600,250),(824,320),(1024,510)]:
        page.set_viewport_size(dict(width=w,height=h))
        page.wait_for_timeout(150)
        assert page.evaluate("document.documentElement.scrollWidth===innerWidth")
        assert '4,708' in page.inner_text('#readout') or '4708' in page.inner_text('#readout')
        assert page.inner_text('#origin').lower() == 'map pin'
        first = page.locator('#map').screenshot()
        page.click('#turn')
        expect(page.locator('#scale')).to_have_text('NE 45°')
        assert first != page.locator('#map').screenshot()
        page.click('#north')
        expect(page.locator('#scale')).to_have_text('N 0°')
        print('PASS layout and rotation',w,h)
    page.click('#demo')
    assert page.inner_text('#state')=='SIMULATED'
    page.evaluate('live({active:true,fresh:true,fixes:2,path:[[0,0,0],[80,60,1]],speed:10,course:90})')
    assert page.is_hidden('#demo') and page.get_attribute('#gauge','aria-label').startswith('22 mph')
    assert page.inner_text('#origin').lower()=='trail trace'
    page.evaluate('live({active:true,fresh:false,fixes:2,speed:25,course:45})')
    assert page.inner_text('#state')=='GPS STALE' and page.get_attribute('#gauge','aria-label')=='Speed unavailable'
    page.evaluate('live({active:false})')
    page.evaluate("terrain(null,'Map center')")
    assert page.is_hidden('#tools') and not page.inner_text('#readout')
    page.evaluate("localStorage.hud41=JSON.stringify({keys:['bad']})")
    page.reload()
    assert page.locator('.tile').count()==4
    assert not errors,errors
    print('PASS demo isolation, stale fix, coverage and preference recovery')
    browser.close()
