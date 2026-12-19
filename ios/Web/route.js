onmessage=async({data:[a,b]})=>{
 try{
 const res=await fetch('data/roads.bin')
 const buf=await new Response(res.body.pipeThrough(new DecompressionStream('gzip'))).arrayBuffer()
 const v=new DataView(buf);let off=0
 function int(){off+=4;return v.getInt32(off-4)}
 const n=int(),e=int(),k=int(),bans=int()
 function read(size){const out=new Int32Array(buf,off,size);for(let i=0;i<size;i++)out[i]=int();return out}
 const xy=read(n*2),end=read(n),edges=read(e*3),forbid=new Set()
 for(let i=0;i<bans;i++)forbid.add([int(),int(),int()].join())
 const roads=[],dec=new TextDecoder()
 for(let i=0;i<k;i++){let l=int();roads.push(dec.decode(new Uint8Array(buf,off,l)));off+=l}
 function near([y,x],start){
 let best=250,id=-1
 for(let i=0;i<n;i++){
 if(start&&end[i]===(end[i-1]||0))continue
 const dy=(xy[i*2]-y*1e6)*.111195
 if(Math.abs(dy)>best)continue
 const d=Math.hypot(dy,(xy[i*2+1]-x*1e6)*.111195*Math.cos(y*Math.PI/180))
 if(d<best){id=i;best=d}}
 if(id<0)throw Error('No mapped road within 250 m')
 return id}
 const start=near(a,true),goal=near(b,false)
 if(start===goal)throw Error('Same road point')
 const cost=new Int32Array(e).fill(2147483647),prev=new Int32Array(e),q=[[0,start,-1,0]]
 function push(t){let i=q.length;while(i>0){const j=(i-1)>>1;if(q[j][0]<=t[0])break;q[i]=q[j];i=j}q[i]=t}
 function pop(){const t=q[0],last=q.pop();if(q.length){let i=0
 while(i*2+1<q.length){let j=i*2+1;if(j+1<q.length&&q[j+1][0]<q[j][0])j++
 if(q[j][0]>=last[0])break;q[i]=q[j];i=j}q[i]=last}return t}
 const point=i=>[xy[2*i]/1e6,xy[2*i+1]/1e6]
 while(q.length){
 const [,u,incoming,time]=pop()
 if(incoming>=0&&cost[incoming]!==time)continue
 if(u===goal){
 const path=[],names=[]
 for(let i=incoming;i>=0;i=prev[i]){
 path.push(point(edges[i*3]));const name=roads[edges[i*3+1]]
 if(name&&names.at(-1)!==name)names.push(name)}
 path.push(point(start));postMessage({path:path.reverse(),names:names.reverse()});return}
 const parent=incoming<0?-1:prev[incoming]<0?start:edges[prev[incoming]*3]
 for(let i=end[u-1]||0;i<end[u];i++){
 const dest=edges[i*3]
 if(dest===parent||forbid.has([parent,u,dest].join()))continue
 const t=time+edges[i*3+2]+(incoming>=0&&edges[3*i+1]!==edges[3*incoming+1]?45:0)
 if(t>=cost[i])continue
 cost[i]=t;prev[i]=incoming
 push([t+Math.hypot((xy[2*dest]-xy[2*goal])*.111,(xy[2*dest+1]-xy[2*goal+1])*.087)/3.2,dest,i,t])
 }}
 throw Error('No connected route')
 }catch(e){postMessage({error:e.message})}
}
