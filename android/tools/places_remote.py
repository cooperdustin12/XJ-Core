import re,requests,concurrent.futures as cf,os
parts=re.findall('<Key>(.*?)</Key>.*?<Size>(.*?)</Size>',open('places').read())
def get(i,a,b):
 key,size=parts[i]
 r=requests.get('https://overturemaps-us-west-2.s3.us-west-2.amazonaws.com/'+key,headers={'Range':f'bytes={a}-{b}'},stream=True,timeout=75)
 assert r.status_code==206,(r.status_code,r.headers.get('Content-Length'))
 data=r.content
 assert len(data)==b-a+1
 with open(f'p{i}','r+b') as f:f.seek(a);f.write(data)
def start(i):
 size=int(parts[i][1])
 with open(f'p{i}','wb') as f:f.write(b'PAR1');f.truncate(size)
 get(i,size-3400000,size-1);print(i,flush=True)
if __name__=='__main__':
 with cf.ThreadPoolExecutor(8) as pool:list(pool.map(start,range(len(parts))))
