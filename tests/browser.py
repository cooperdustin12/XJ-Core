import os
from pathlib import Path
import tempfile
from playwright.sync_api import sync_playwright
with sync_playwright() as driver, tempfile.TemporaryDirectory() as d:
    b=driver.chromium.launch(executable_path=os.getenv('CHROME','/usr/bin/chromium'),args=['--no-sandbox'])
    p=b.new_page(viewport={'width':390,'height':830})
    errors=[]
    p.on('pageerror',lambda e:errors.append(e))
    p.goto(Path('DriveReview.html').resolve().as_uri())
    def check(tag):
        assert tag in p.inner_text('#tag') and not p.inner_text('#error'),p.inner_text('body')
    check('SIMULATED')
    assert p.evaluate('document.documentElement.scrollWidth<=390')
    for width in [320,390,430,1024]:
        p.set_viewport_size({'width':width,'height':844})
        assert p.evaluate('document.documentElement.scrollWidth<=innerWidth'),width
    p.set_viewport_size({'width':390,'height':844})
    p.screenshot(path='/tmp/mobile.png')
    p.click('#plot',position={'x':85,'y':50})
    t=int(p.input_value('#cursor'))
    assert 0<t<60000
    p.click('#next')
    assert int(p.input_value('#cursor'))==t+1000
    p.click('#prev')
    p.click('#add')
    p.fill('#memo','Hesitation <test>')
    p.click('#next')
    p.click('#add')
    p.fill('#memo','Recovered')
    assert p.locator('#marks div').count()==2
    p.locator('#marks button').first.click()
    assert p.input_value('#memo')=='Hesitation <test>'
    with p.expect_download() as report:
        p.click('#report')
    txt=report.value.path().read_text()
    assert all(w in txt for w in ['SIMULATED','Hesitation <test>','Recovered','Engine RPM'])
    assert 'Latitude' not in txt
    p.locator('#marks button').nth(1).click()
    assert p.locator('#marks div').count()==1
    p.select_option('#signal','b1s1_V')
    with p.expect_download() as download:
        p.click('#save')
    clip=Path(d)/'clip.csv'
    download.value.save_as(clip)
    assert all(s.endswith(',True') for s in clip.read_text().splitlines()[1:])
    p.set_input_files('#file',clip)
    p.wait_for_timeout(150)
    check('SIMULATED')
    gps=Path(d)/'gps.csv'
    gps.write_text('utc,latitude_deg,longitude_deg\n2026-12-12T12:00:00Z,38.3333333,-81.6000000\n')
    p.set_input_files('#file',gps)
    p.wait_for_timeout(150)
    check('GPS')
    assert p.is_hidden('#book') and p.is_disabled('#add') and not p.input_value('#memo')
    p.set_input_files('#file',next(Path('.').glob('EX-SIM-*/normal/*/samples.csv')))
    p.wait_for_timeout(150)
    check('SIMULATED')
    assert '800' in p.inner_text('#stats')
    gps.write_text(gps.read_text().replace('38.33','98.33'))
    p.set_input_files('#file',gps)
    p.wait_for_timeout(150)
    assert 'Invalid' in p.inner_text('#error')
    assert not errors,errors
    print('PASS mobile width, export/reimport, GPS, serial simulator, corrupt coordinate')
    b.close()
