from pathlib import Path
from playwright.sync_api import sync_playwright
with sync_playwright() as p:
    browser=p.chromium.launch(args=['--disable-gpu'])
    for w,h in [(320,570),(390,820),(824,320)]:
        t=browser.new_page(viewport={'width':w,'height':h})
        errors=[]
        t.on('pageerror',lambda e:errors.append(str(e)))
        t.goto(Path('app/src/main/assets/hud.html').resolve().as_uri())
        def label():
            return t.locator('#gauge').get_attribute('aria-label')
        t.evaluate("window.phoneHeading('327° NNW MAG · TOP')")
        assert 'MAG · TOP' in label(),label()
        t.evaluate("window.live({active:true,fresh:true,speed:11,course:90,path:[]})")
        assert 'GPS E 90°' in label() and 'MAG' not in label(),label()
        t.evaluate("window.live({active:true,fresh:false,course:90,path:[]})")
        assert 'MAG · TOP' in label(),label()
        t.evaluate("window.phoneHeading('COMPASS —')")
        assert 'COMPASS —' in label(),label()
        t.evaluate("window.live({active:false})")
        t.evaluate("window.phoneHeading('000° N MAG · REAR')")
        assert 'MAG · REAR' in label() and not errors,(label(),errors)
        assert t.evaluate('document.documentElement.scrollWidth')==w
        print('PASS stationary, GPS, stale and mount HUD',w)
        t.close()
    browser.close()
