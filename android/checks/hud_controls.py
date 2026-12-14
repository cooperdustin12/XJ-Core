import os
from playwright.sync_api import sync_playwright
from pathlib import Path
with sync_playwright() as p:
 b=p.chromium.launch(executable_path=os.environ.get('CHROMIUM'),args=['--no-sandbox','--disable-gpu'])
 for w,h in [(320,570),(375,710),(824,320)]:
  t=b.new_page(viewport={'width':w,'height':h})
  errors=[]
  t.on('pageerror',lambda e:errors.append(e))
  t.goto(Path('app/src/main/assets/hud.html').resolve().as_uri())
  t.click('#demo')
  for i in range(4):
   t.locator('.tile').nth(i).click()
   t.click('#done')
  t.click('#edit')
  for k in ['showDial','showMap','metric']:t.click('#'+k)
  for name in t.locator('select').first.locator('option').evaluate_all('(a)=>a.map(e=>e.value)'):
   t.locator('select').first.select_option(name)
  t.click('#reset');t.click('#done');t.click('#demo')
  assert t.evaluate('document.documentElement.scrollWidth')==w
  assert not errors,errors
  print('PASS HUD',w);t.close()
 b.close()
