"""Build offline WV relief from Mapzen / AWS Skadi HGT. Run from android."""
import gzip,subprocess,os
from pathlib import Path
import numpy as np
from PIL import Image
from scipy.ndimage import gaussian_filter, median_filter
cache=Path(os.getenv("HGT_CACHE","/tmp/hgt"))
cache.mkdir(exist_ok=True)
assets=Path("app/src/main/assets")
grid=np.full((4681,6361),-32768,np.int16)
for south in range(36,41):
 for west in range(78,84):
    name=f'N{south}W{west:03d}'
    file=cache/(name+'.gz')
    if not file.exists():
        subprocess.run(['curl','-fsSL','--retry','3',f'https://s3.amazonaws.com/elevation-tiles-prod/skadi/{name[:3]}/{name}.hgt.gz','-o',str(file)],check=True)
    with gzip.open(file) as f:
        raw=np.frombuffer(f.read(),dtype='>i2').reshape(3601,3601)
    row=round((40.8-south-1)*1200);col=round((82.8-west)*1200)
    a=max(0,row);b=max(0,col);c=min(row+1201,4681);d=min(col+1201,6361)
    grid[a:c,b:d]=raw[::3,::3][a-row:c-row,b-col:d-col]
assert grid.min()>-100 and grid.max()<2000,(grid.min(),grid.max())
mid=median_filter(grid,3)
bad=(grid<0)|(abs(grid-mid)>150)
grid[bad]=mid[bad]
print('grid',grid.shape,grid.min(),grid.max(),bad.sum())
for r,c in zip(*np.where(grid<0)):
    region=grid[max(0,r-8):r+9,max(0,c-8):c+9]
    grid[r,c]=np.median(region[region>=0])
assert grid.min()>=0
# Each row starts with absolute meters, followed by signed horizontal differences.
delta=grid.copy()
delta[:,1:]=np.diff(grid,axis=1)
assert np.array_equal(np.cumsum(delta,axis=1,dtype=np.int16),grid)
delta.astype('>i2').tofile(assets/'relief.bin')
# Multiscale hillshade with a NW light source. Keep map text readable.
z=np.array(Image.fromarray(grid.astype('f')).resize((3181,2341),Image.Resampling.LANCZOS))
light=np.zeros_like(z)
for blur,weight in [(.65,.65),(2,.40),(7,.32)]:
    y,x=np.gradient(gaussian_filter(z,blur))
    light+=weight*(x+y)*.53
light=np.clip(light,-26,40)
rgb=np.stack([np.interp(z,[0,220,470,850,1200,1550],palette)+light for palette in [[14,21,33,54,92,135],[34,51,65,75,91,121],[45,53,61,68,79,105]]],axis=-1)
Image.fromarray(np.clip(rgb,0,255).astype('uint8')).save(assets/'relief.webp',quality=91)
