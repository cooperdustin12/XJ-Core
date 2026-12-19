const $=id=>document.getElementById(id),cv=document.querySelector('canvas'),ctx=cv.getContext('2d')
async function unpack(key,json=true){
 const r=await fetch('data/'+key+'.bin')
 if(!r.ok)throw Error('Missing offline data · '+key)
 const out=new Response(r.body.pipeThrough(new DecompressionStream('gzip')))
 return json?out.json():out.arrayBuffer()
}
const tiles=new Map(),shade=new Image()
let origin=[38.7,-80.55],span=6,W,H,sx,sy,fix=null,target=null,lines=[],track=[],terrain=true,follow=false,revision=0
function xy([a,b]){return [W/2+(b-origin[1])*sx,H/2+(origin[0]-a)*sy]}
function geo(x,y){return [origin[0]-(y-H/2)/sy,origin[1]+(x-W/2)/sx]}
function decode(buf){
 const d=new DataView(buf),td=new TextDecoder(),out=[]
 if(d.getUint32(0)!==0x584a4d31)throw Error('Invalid tile')
 let i=20
 while(d.getUint8(i)!==255){
  const k=d.getUint8(i++),l=d.getUint16(i),n=d.getInt32(i+2);i+=6
  const t=td.decode(new Uint8Array(buf,i,l));i+=l
  const pts=new Int32Array(n*2)
  for(let j=0;j<pts.length;j++,i+=4)pts[j]=d.getInt32(i)
  out.push([k,t,pts])
 }
 return out.sort((a,b)=>(a[0]===6?-1:a[0])-(b[0]===6?-1:b[0]))
}
function paint(keys){
 ctx.fillStyle='#13232c';ctx.fillRect(0,0,W,H)
 if(terrain&&shade.naturalWidth){ctx.globalAlpha=.38;ctx.drawImage(shade,...xy([40.8,-82.8]),5.3*sx,3.9*sy);ctx.globalAlpha=1}
 const labels=[],seen=new Set()
 for(const key of keys)for(const [k,t,p] of tiles.get(key)||[]){
  const x=W/2+(p[1]*1e-6-origin[1])*sx,y=H/2+(origin[0]-p[0]*1e-6)*sy
  if(t&&x>0&&x<W&&y>0&&y<H&&(k===5||span<.14))labels.push([k,t,x,y])
  if(k===5)continue
  ctx.beginPath()
  for(let j=0;j<p.length;j+=2)ctx.lineTo(W/2+(p[j+1]*1e-6-origin[1])*sx,H/2+(origin[0]-p[j]*1e-6)*sy)
  ctx.strokeStyle=['#367da4','#4699bf','#a3d497','#778e9a','#e2bd80','','#24463988','#526472','#c39282'][k]
  ctx.lineWidth=k===4?2:1
  if([0,6,7].includes(k)){ctx.fillStyle=ctx.strokeStyle;ctx.fill()}
  else{if(k===2)ctx.setLineDash([4,4]);ctx.stroke();ctx.setLineDash([])}
 }
 ctx.font='13px system-ui';ctx.textAlign='center';ctx.lineWidth=3;ctx.strokeStyle='#111b20';ctx.fillStyle='white'
 for(const [k,t,x,y] of labels.sort((a,b)=>(b[0]===5)-(a[0]===5))){
  const key=Math.floor(x/105)+','+Math.floor(y/33)
  if(seen.has(key)||seen.has(t))continue
  seen.add(key);seen.add(t);ctx.strokeText(t,x,y);ctx.fillText(t,x,y)
 }
 for(const line of [...lines,track]){ctx.beginPath();for(const p of line)ctx.lineTo(...xy(p));ctx.strokeStyle=line===track?'#78f2ba':'#ffab44';ctx.lineWidth=4;ctx.stroke()}
 for(const [p,color] of [[target,'#ffad44'],[fresh()?fix.p:null,'#53baff']])if(p){
  ctx.beginPath();ctx.arc(...xy(p),7,0,7);ctx.fillStyle=color;ctx.fill();ctx.strokeStyle='white';ctx.lineWidth=2;ctx.stroke()
 }
 ctx.fillStyle='white';ctx.fillRect(W/2-8,H/2,16,1);ctx.fillRect(W/2,H/2-8,1,16)
}
function draw(){
 const ver=++revision
 W=cv.clientWidth;H=cv.clientHeight
 if(!W||!H)return
 const ratio=Math.min(devicePixelRatio,2)
 if(cv.width!==Math.round(W*ratio)||cv.height!==Math.round(H*ratio)){cv.width=Math.round(W*ratio);cv.height=Math.round(H*ratio);ctx.scale(ratio,ratio)}
 sy=Math.max(H,W/.78)/span;sx=sy*Math.cos(origin[0]*Math.PI/180)
 const step=span>.21?2:10,keys=[],[a,b]=geo(0,H),[c,d]=geo(W,0)
 if(span>1.05)keys.push('state')
 else for(let y=Math.floor(a*step);y<=Math.floor(c*step);y++)for(let x=Math.floor(b*step);x<=Math.floor(d*step);x++){
  const k=(step===2?'m':'d')+'_'+y+'_'+x
  if(meta.tiles.includes(k))keys.push(k)
 }
 $('center').textContent=coords(origin)+' · '+(keys.length?'Map center':'Outside detail coverage')
 paint(keys)
 clearTimeout(draw.timer)
 draw.timer=setTimeout(async()=>{
 try{
 for(const k of keys)if(!tiles.has(k)){
  const data=await unpack(k,false)
  if(ver!==revision)return
  tiles.set(k,decode(data))
 }
 for(const k of tiles.keys())if(tiles.size>14&&!keys.includes(k))tiles.delete(k)
 paint(keys)
 }catch(e){$('center').textContent='Map incomplete · check offline pack'}
 },65)
}
function jump(p,z=.035){origin=p;span=z;follow=false;draw()}
const fingers=new Map()
function gap(){const [a,b]=fingers.values();return Math.hypot(a[0]-b[0],a[1]-b[1])}
cv.onpointerdown=e=>{cv.setPointerCapture(e.pointerId);fingers.set(e.pointerId,[e.clientX,e.clientY])}
cv.onpointermove=e=>{
 const a=fingers.get(e.pointerId);if(!a)return
 const old=fingers.size===2?gap():0
 fingers.set(e.pointerId,[e.clientX,e.clientY]);follow=false
 if(old)span=Math.max(.002,Math.min(9,span*old/Math.max(1,gap())))
 else origin=[Math.max(-84,Math.min(84,origin[0]+(e.clientY-a[1])/sy)),Math.max(-180,Math.min(180,origin[1]-(e.clientX-a[0])/sx))]
 draw()
}
cv.onpointerup=cv.onpointercancel=e=>fingers.delete(e.pointerId)
$('plus').onclick=()=>{span=Math.max(.002,span/2);draw()}
$('minus').onclick=()=>{span=Math.min(9,span*2);draw()}
