from PIL import Image
import math,subprocess,concurrent.futures as cf,numpy as np,os
def x(l):return (180+l)/360*262144
def y(l):return (1-math.asinh(math.tan(math.radians(l)))/math.pi)*131072
xs=x(np.linspace(-82.8,-77.5,2401));ys=np.array([y(l) for l in np.linspace(40.8,36.9,2201)])
a,b=int(xs.min()/256),int(ys.min()/256)
img=np.zeros((2201,2401),dtype='>i2')
def tile(ij):
 i,j=ij;p=f'/tmp/xjterrain_t{i}_{j}.png'
 if not os.path.exists(p):subprocess.run(['curl','--max-time','30','--retry','3','-fsSL',f'https://s3.amazonaws.com/elevation-tiles-prod/terrarium/10/{i}/{j}.png','-o',p],check=True)
 v=np.array(Image.open(p)).astype(int);xx=np.where(xs.astype(int)//256==i)[0];yy=np.where(ys.astype(int)//256==j)[0]
 img[np.ix_(yy,xx)]=(v[:,:,0]*256+v[:,:,1]-32768)[np.ix_(ys[yy].astype(int)%256,xs[xx].astype(int)%256)]
with cf.ThreadPoolExecutor(10) as pool:list(pool.map(tile,[(i,j) for i in range(a,int(xs.max()/256)+1) for j in range(b,int(ys.max()/256)+1)]))
from scipy.ndimage import median_filter
mid=median_filter(img.astype(float),size=3)
mask=(img<0)|(abs(img-mid)>200)
img[mask]=mid[mask]
assert img.min()>=0
print(img.min(),img.max());img.tofile('app/src/main/assets/relief.bin')
from scipy.ndimage import gaussian_filter
v=gaussian_filter(img.astype(float),.9)
y,x=np.gradient(v)
light=np.clip((x+y)*.58,-23,28)
rgb=np.stack([np.interp(v,[0,300,650,1100,1600],palette)+light for palette in [[16,25,45,85,128],[37,54,70,77,112],[49,60,66,62,94]]],axis=-1)
Image.fromarray(np.clip(rgb,0,255).astype('uint8')).save('app/src/main/assets/relief.webp',quality=85)
