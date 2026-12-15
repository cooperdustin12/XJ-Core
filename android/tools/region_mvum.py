import requests,concurrent.futures,json
def get(i):
 url=f'https://apps.fs.usda.gov/arcx/rest/services/EDW/EDW_MVUM_02/MapServer/{i}/query'
 p=dict(geometry='-84.9,36.4,-76.9,42.1',geometryType='esriGeometryEnvelope',inSR=4326,spatialRel='esriSpatialRelIntersects',outFields='*',outSR=4326,f='geojson',maxAllowableOffset='0.0001',orderByFields='objectid')
 for j in range(15):
  r=requests.get(url,params={**p,'resultOffset':j*1000,'resultRecordCount':1000},timeout=90);print(i,j,r.status_code,len(r.content),flush=True)
  if not r.ok:print(r.text[:160]);break
  a=r.json()
  if 'features' not in a:print(str(a)[:300]);break
  open(f'm{i}_{j}','wb').write(r.content)
  if len(a['features'])<1000:break
with concurrent.futures.ThreadPoolExecutor(2) as pool:list(pool.map(get,[1,2]))
