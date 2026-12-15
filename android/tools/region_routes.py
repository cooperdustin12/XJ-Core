import time,json,requests,os
pairs="""OH|Parkersburg|39.2668,-81.5615|Marietta|39.4154,-81.4548
OH|Wheeling|40.0639,-80.7209|St Clairsville|40.0803,-80.9018
OH|Huntington|38.419,-82.445|Ironton|38.5367,-82.6829
KY|Huntington|38.419,-82.445|Ashland|38.478,-82.637
KY|Williamson|37.674,-82.277|Pikeville|37.4793,-82.5188
KY|Kenova|38.398,-82.578|Grayson|38.332,-82.948
VA|Bluefield|37.2698,-81.2223|Tazewell|37.1148,-81.52
VA|White Sulphur Springs|37.797,-80.297|Covington|37.7935,-79.994
VA|Wardensville|39.075,-78.598|Winchester|39.183,-78.165
MD|Keyser|39.4409,-78.9747|Cumberland|39.651,-78.762
MD|Terra Alta|39.445,-79.546|Oakland|39.408,-79.406
MD|Martinsburg|39.456,-77.964|Hagerstown|39.642,-77.72
PA|Morgantown|39.63,-79.956|Uniontown|39.900,-79.726
PA|Weirton|40.418,-80.588|Pittsburgh|40.44,-79.996
PA|Wheeling|40.0639,-80.7209|Washington|40.17,-80.246"""
for i,pair in enumerate(pairs.splitlines()):
 st,a,x,b,y=pair.split('|')
 for z in range(2):
  fn=f'r{i}_{z}.json'
  if not os.path.exists(fn):
   time.sleep(1.25)
   url='https://router.project-osrm.org/route/v1/driving/'+';'.join(','.join(v.split(',')[::-1]) for v in [x,y])+'?overview=full&geometries=geojson&steps=true'
   try:
    r=requests.get(url,timeout=25,headers={'User-Agent':'XJDrive-RegionalPreview/0.11.1'});d=r.json();assert d['code']=='Ok';print(fn,d['routes'][0]['distance'],flush=True);json.dump([st,a,b,d],open(fn,'w'))
   except Exception as e:print(fn,e,flush=True)
  a,b,x,y=b,a,y,x
