"""Run after AtlasPlusTest with Playwright Chromium installed."""
from pathlib import Path
import json, math, itertools, struct
from playwright.sync_api import sync_playwright

root=Path("app/src/main/assets").resolve()
blocks=json.loads(Path('app/build/blocks.json').read_text())
grid=[]
with (root/'relief.bin').open('rb') as f:
    for j in range(-40,41):
        f.seek((round((40.8-38.351)*1200)+j)*12722)
        row=list(itertools.accumulate(struct.unpack('>6361h',f.read(12722))))
        grid.extend(row[round((-81.633+82.8)*1200)+round(i/math.cos(math.radians(38.351)))] for i in range(-40,41))
with sync_playwright() as p:
    browser=p.chromium.launch(args=['--disable-gpu'])
    page=browser.new_page(viewport={'width':420,'height':860},device_scale_factor=2)
    errors=[]
    page.on('pageerror',lambda e:errors.append(str(e)))
    page.goto((root/'hud.html').as_uri())
    page.evaluate("a=>window.terrain(a,'Map pin')",grid)
    def pixels():
        return page.evaluate("document.querySelector('#map').toDataURL()")
    before=pixels()
    page.evaluate("a=>window.terrain(a[0],'Map pin',a[1])",[grid,blocks])
    after=pixels()
    assert before!=after
    page.screenshot(path='app/build/hud-city.png',full_page=True)
    page.click('#turn')
    page.wait_for_timeout(350)
    assert pixels()!=after
    page.evaluate("window.terrain(null,'Map pin')")
    assert not errors,errors
    print('PASS projected HUD geometry, rotation and missing terrain',len(blocks))
    browser.close()
