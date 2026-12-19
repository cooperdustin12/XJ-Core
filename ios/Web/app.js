const dialog=document.querySelector('dialog'),body=document.querySelector('main')
const coords=p=>p.map(v=>v.toFixed(6)).join(', '),rad=Math.PI/180
function distance(a,b){
 const h=Math.sin((b[0]-a[0])*rad/2)**2+Math.cos(a[0]*rad)*Math.cos(b[0]*rad)*Math.sin((b[1]-a[1])*rad/2)**2
 return 12742000*Math.asin(Math.sqrt(Math.min(1,h)))
}
function direction(a,b){
 const u=a[0]*rad,v=b[0]*rad,l=(b[1]-a[1])*rad
 return (distance(a,b)/1609.344).toFixed(2)+' mi · '+Math.round((Math.atan2(Math.sin(l)*Math.cos(v),Math.cos(u)*Math.sin(v)-Math.sin(u)*Math.cos(v)*Math.cos(l))/rad+360)%360)%360+'° true · direct'
}
function page(t){$('title').textContent=t;body.replaceChildren();if(!dialog.open)dialog.showModal();dialog.scrollTop=0}
function el(tag,t='',root=body){let e=document.createElement(tag);e.textContent=t;root.append(e);return e}
function btn(t,f,root){let e=el('button',t,root);e.onclick=async()=>{try{await f()}catch(err){if(err.name!=='AbortError')alert(err.message)}};return e}
function link(t,url){let e=el('a',t);e.href=url;return e}
function input(t){const e=el('input');e.placeholder=t;return e}
function get(k,d=null){return JSON.parse(localStorage.getItem('xj.'+k)||'null')??d}
function put(k,v){localStorage.setItem('xj.'+k,JSON.stringify(v))}
$('close').onclick=()=>dialog.close()
let watching=null,error='',recording=get('active',false),start=null,routeWorker
track=get('track',[])
function fresh(){return fix&&Date.now()-fix.t>=-1000&&Date.now()-fix.t<20000&&fix.acc<=50}
function status(){
 $('fix').textContent=(recording?'● REC · ':'')+(fresh()?'GPS ±'+Math.ceil(fix.acc)+' m · '+(fix.speed==null?'—':(fix.speed*2.237).toFixed(1))+' mph'+(target?' · '+direction(fix.p,target):''):error||'No recent precise GPS · map center only')
}
function locate(){
 if(!navigator.geolocation){error='GPS needs HTTPS and permission';status();return}
 follow=true
 if(fresh())jump(fix.p,.025)
 follow=true
 if(watching!=null)return
 error='Locating…';status()
 watching=navigator.geolocation.watchPosition(({coords:c,timestamp:t})=>{
 fix={p:[c.latitude,c.longitude],t,acc:c.accuracy,speed:c.speed,alt:c.altitude,heading:c.heading};error=''
 if(fresh()){
 if(follow){origin=fix.p;span=Math.min(.025,span)}
 if(recording&&(!track.length||distance(track.at(-1),fix.p)>Math.max(5,c.accuracy))){
 track.push([...fix.p,t,c.accuracy]);try{put('track',track)}catch{recording=false;alert('Storage full. Recording paused. Export now.')}}
 }
 status();draw()
 },e=>{error=e.message;if(e.code===1){navigator.geolocation.clearWatch(watching);watching=null}status()},{enableHighAccuracy:true,maximumAge:0,timeout:15000})
}
$('gps').onclick=locate
let wasFresh=false
setInterval(()=>{status();if(!!fresh()!==wasFresh){wasFresh=!!fresh();draw()}
 if(dialog.open&&$('live'))$('live').textContent=fresh()?locationText():'No recent precise position. Tap GPS and wait for a fix.'
 if(dialog.open&&$('dash'))$('dash').textContent=$('fix').textContent+'\n'+(fresh()?coords(fix.p)+'\nAltitude '+(fix.alt==null?'—':Math.round(fix.alt*3.281)+' ft')+' · Course '+(fix.heading??'—')+'°':'')+'\n'+new Date().toLocaleTimeString()
},1000)
const message=(name,p)=>name+'\n'+coords(p)+'\nhttps://maps.apple.com/?ll='+p.join(',')+'&q='+p.join(',')
function locationText(){return message('My GPS location · ±'+Math.ceil(fix.acc)+' m · '+new Date(fix.t).toISOString(),fix.p)}
async function share(text){if(navigator.share)await navigator.share({text});else prompt('Copy location',text)}
function sos(){
 page('Emergency')
 link('Call 911','tel:911').style.background='#782c36'
 el('p','Calls and messages require available service. Nothing is sent automatically. Read coordinates aloud if needed.')
 el('p',fresh()?locationText():'Waiting for GPS').id='live'
 btn('Use GPS',locate)
 btn('Share current GPS location',()=>fresh()?share(locationText()):alert('No recent fix within 50 m.'))
 for(const n of get('contacts',[])){link('Call '+n,'tel:'+n);btn('Text '+n,()=>{if(!fresh())return alert('Acquire GPS first');location.href='sms:'+n+(/iPhone|iPad/.test(navigator.userAgent)?'&':'?')+'body='+encodeURIComponent(locationText())})}
 btn('Edit speed dial',()=>{let n=prompt('Phone numbers separated by commas',get('contacts',[]).join(','));if(n===null)return
 let list=n?n.split(',').map(s=>s.replace(/[ ()-]/g,'')):[]
 if(list.some(v=>!/^\+?\d{7,15}$/.test(v)))return alert('Check phone numbers')
 put('contacts',list);sos()})
 for(const k of ['Hospital','Police','Fire Station','Shelter','Drinking Water'])btn('Find '+k,()=>search(k))
}
$('sos').onclick=sos
function mark(name,p,detail='',phone=''){
 page(name);el('h2',coords(p));el('p',detail+'\n'+(fresh()?direction(fix.p,p)+' from GPS':'GPS unavailable · selected point'))
 if(phone&&/^\+?[\d ()-]+$/.test(phone))link('Call '+phone,'tel:'+phone)
 btn('Show on map',()=>{target=p;jump(p);dialog.close()})
 btn('Share pin',()=>share(message(name,p)))
 btn('Save pin',()=>{const label=prompt('Pin name',name);if(label){put('pins',[...get('pins',[]),[label,p,detail]]);saved()}})
 btn('Set as Home',()=>{if(confirm('Save '+coords(p)+' as Home on this device?')){put('home',p);dialog.close()}})
 btn('Set route start',()=>{start=p;dialog.close()})
 btn('Plan road route from '+(start?'selected start':'GPS'),()=>route(start||(fresh()?fix.p:null),p))
 btn('Terrain elevation',async()=>{const y=Math.round((40.8-p[0])*1200),x=Math.round((p[1]+82.8)*1200)
 if(y<0||x<0||x>=6361||y>=4681)return alert('Outside WV grid')
 const d=new DataView(await unpack('height'+Math.floor(y/100),false));let h=0
 for(let i=0;i<=x;i++)h+=d.getInt16(((y%100)*6361+i)*2)
 alert('Approximate terrain · '+Math.round(h*3.281)+' ft')})
}
$('pin').onclick=()=>mark('Dropped pin',origin)
$('home').onclick=()=>{const p=get('home');if(p)return mark('Home',p)
 page('Homestead');el('p','Choose your home point. Saved only on this device.')
 btn('Use map crosshair',()=>mark('Home point',origin));btn('Use current GPS',()=>fresh()?mark('Home point',fix.p):locate());btn('Search places',()=>search())}
function saved(){
 page('Saved');if(get('home'))btn('Home',()=>mark('Home',get('home')))
 const pins=get('pins',[])
 pins.forEach((p,i)=>{btn(p[0],()=>{mark(...p);btn('Delete pin',()=>{if(confirm('Delete pin?')){pins.splice(i,1);put('pins',pins);saved()}})})})
 get('tracks',[]).forEach(([t,l],i)=>btn(t+' · '+l.length+' points',()=>{mark(t,l[0].slice(0,2));btn('Trace on map',()=>showLines([l]));btn('Delete trail',()=>{if(confirm('Delete trail?')){let a=get('tracks');a.splice(i,1);put('tracks',a);saved()}})}))
 btn('Export saved data and track',()=>{let a=el('a');a.href=URL.createObjectURL(new Blob([JSON.stringify({home:get('home'),pins,tracks:get('tracks',[]),track})],{type:'application/json'}));a.download='homestead.json';a.click();a.remove();setTimeout(()=>URL.revokeObjectURL(a.href),5000)})
 btn('Clear Home',()=>{if(confirm('Clear Home?')){put('home',null);saved()}})
}
$('saved').onclick=saved
function search(category=''){
 page('Explore')
 const q=input('Name, town, address or lat, lon'),sel=el('select')
 for(const k of ['',...meta.categories])sel.add(new Option(k||'All categories',k))
 sel.value=category
 const note=el('p','Nearby uses GPS when precise, otherwise map center.'),run=btn('Search offline',go),results=el('section')
 let token=0
 async function go(){
 const id=++token,ref=fresh()?fix.p:origin,source=fresh()?'GPS':'map center',s=q.value.trim().toLowerCase(),words=s.split(/\s+/),k=sel.value
 results.replaceChildren()
 if(/^-?\d+(\.\d+)?\s*,\s*-?\d+(\.\d+)?$/.test(s)){const p=s.split(',').map(Number);if(Math.abs(p[0])<=90&&Math.abs(p[1])<=180)return mark('Coordinates',p);return alert('Invalid coordinates')}
 let best=[];const lakes=new Set()
 for(let i=0;i<meta.chunks;i++){
 note.textContent='Searching · '+(i+1)+' / '+meta.chunks
 const rows=await unpack('places'+i)
 if(id!==token||!results.isConnected)return
 for(const r of rows){
 if(r[1]==='Lake'&&r[5]==='Lake')lakes.add(r[0].toLowerCase())
 else if(['Lake','Lake / reservoir','Reservoir'].includes(r[1])&&lakes.has(r[0].toLowerCase()))continue
 if(k&&!r[5].split('|').includes(k))continue
 if(s){const text=(r[0]+' '+r[1]+' '+r[2]+' '+r[5]).toLowerCase();if(!words.every(w=>text.includes(w)))continue}
 const p=[r[3]/1e6,r[4]/1e6],name=r[0].toLowerCase()
 best.push([s&&name===s?(r[5]===r[1]?-1:0):s&&name.startsWith(s)?1:2,distance(p,ref),r,p])
 }
 best.sort((a,b)=>a[0]-b[0]||a[1]-b[1]);best=best.slice(0,50)
 }
 note.textContent=best.length?'Top '+best.length+' · direct from '+source+' · verify access':'No matching places'
 for(const [,d,r,p] of best)btn(r[0]+' · '+(d/1609.344).toFixed(1)+' mi\n'+r[1]+' · '+r[2].slice(0,82),()=>mark(r[0],p,r[1]+'\n'+r[2],r[6]),results).style.cssText='width:100%;margin-bottom:6px'
 }
 q.onkeydown=e=>{if(e.key==='Enter')run.click()};sel.onchange=()=>run.click();if(category)run.click()
}
$('find').onclick=()=>search()
function showLines(l){
 lines=l;let a=90,b=180,c=-90,d=-180
 for(const line of l)for(const [y,x] of line){a=Math.min(a,y);b=Math.min(b,x);c=Math.max(c,y);d=Math.max(d,x)}
 if(c<a)return alert('No mapped path')
 dialog.close();jump([(a+c)/2,(b+d)/2],Math.max(.015,1.35*(c-a),1.35*(d-b)*.78*Math.max(1,H/W)))
}
function browse(t,rows,label,act){
 page(t);const q=input('Filter by name, type or region'),s=el('section')
 function filter(){s.replaceChildren();let n=0
 for(const r of rows){const text=label(r);if(q.value.toLowerCase().split(/\s+/).every(w=>text.toLowerCase().includes(w))){
 btn(text,()=>act(r),s).style.cssText='width:100%;margin-bottom:6px';if(++n===80)break}}
 el('p',n===80?'Refine your search for more matches':n+' matches',s)}
 q.oninput=filter;filter()
}
function trails(){
 page('Trails');el('p','Keep the app open and screen awake. GPS gaps can create straight segments. Verify permissions and conditions before entering.')
 btn(recording?'Pause recording':'Record in foreground',()=>{recording=!recording;put('active',recording);if(recording)locate();trails()})
 if(track.length){btn('Save '+track.length+' points',()=>{const t=prompt('Trail name');if(!t)return;put('tracks',[...get('tracks',[]),[t,track]]);track=[];recording=false;put('active',false);put('track',[]);saved()});btn('Review track',()=>showLines([track]))}
 btn('Hiking, off-road & regional routes',async()=>{const r=await unpack('trails');if(!dialog.open)return
 browse('Trail atlas',r,x=>x[2]+' · '+x[1]+' · '+x[0],x=>{
 page(x[2]);el('p',x[3]+'\n'+x[5]);const l=x[6].filter(a=>a.length).map(a=>a.map(([y,z])=>[y/1e6,z/1e6]))
 if(l.length){btn('Show path',()=>showLines(l));btn('First mapped point',()=>mark(x[2],l[0][0]))}
 el('p',x[4])})})
 btn('Clear route and target',()=>{target=start=null;lines=[];dialog.close();draw()})
}
$('trails').onclick=trails
function route(a,b){
 if(!a)return alert('Use GPS or select a start pin')
 page('Road preview');el('p','Planning offline…')
 routeWorker?.terminate()
 const worker=routeWorker=new Worker('route.js')
 worker.onmessage=({data:r})=>{worker.terminate();if(!dialog.open||$('title').textContent!=='Road preview')return
 page('Road preview');if(r.error)return el('p',r.error)
 el('p','Approximate road network. Endpoints snap to roads within 250 m. Verify access, closures and conditions.')
 btn('View route',()=>showLines([r.path]));el('p',r.names.join(' → '))}
 worker.onerror=()=>{worker.terminate();alert('Routing unavailable')}
 worker.postMessage([a,b])
}
const player=$('player')
function play(url){player.hidden=false;player.src=url;player.play().catch(()=>alert('Playback unavailable. Check format or connection.'))}
function music(){
 page('Music');btn('International streams · online',async()=>{const rows=await unpack('streams');if(dialog.open)browse('Internet radio',rows,r=>r.slice(0,5).join(' · '),r=>play(r[5]))})
 el('p','Local audio');const f=el('input');f.type='file';f.accept='audio/*';f.onchange=()=>{if(f.files.length)play(URL.createObjectURL(f.files[0]))}
 btn('Stop audio',()=>{player.pause();player.removeAttribute('src');player.load();player.hidden=true})
 el('p','Campfire · Josh Woodward · Jamendo · CC BY 3.0')
 songs.forEach((t,i)=>btn(t,()=>play('data/fire'+i+'.mp3')))
 link('Josh Woodward','https://www.joshwoodward.com');link('CC BY 3.0','https://creativecommons.org/licenses/by/3.0/')
}
function instruments(){
 page('Dashboard');el('h2','Reading…').id='dash';btn('Use GPS',locate)
 const p=el('p','Motion requires permission. Phone orientation only.')
 btn('Enable tilt and compass',async()=>{
 if(!window.DeviceOrientationEvent)return alert('Motion unavailable')
 if(DeviceOrientationEvent.requestPermission&&await DeviceOrientationEvent.requestPermission()!=='granted')return
 window.ondeviceorientation=e=>{if(!p.isConnected||!dialog.open){window.ondeviceorientation=null;return}
 p.textContent='Pitch '+(e.beta?.toFixed(1)??'—')+'° · Roll '+(e.gamma?.toFixed(1)??'—')+'° · Compass '+(e.webkitCompassHeading?.toFixed(0)??'—')+'°'}
 })
}
async function weather(){
 page('Weather');const p=origin.map(n=>n.toFixed(2)),k='forecast'+p
 el('p','Map center '+p.join(', ')+' · requesting sends rounded position to weather.gov')
 const out=el('p',get(k,'No saved forecast'))
 btn('Fetch NWS forecast online',async()=>{
 const a=await (await fetch('https://api.weather.gov/points/'+p.join(','))).json()
 const url=new URL(a.properties.forecast);if(url.origin!=='https://api.weather.gov')throw Error('Forecast unavailable')
 const r=await (await fetch(url)).json();out.textContent='Saved '+new Date().toLocaleString()+'\n'+r.properties.periods.map(x=>x.name+' · '+x.detailedForecast).join('\n\n');put(k,out.textContent)})
}
let busy=false
async function offline(){
 page('Offline West Virginia')
 const out=el('p','Checking local files…')
 if(!navigator.serviceWorker||!window.caches){out.textContent='Requires HTTPS and browser storage';return}
 const c=await caches.open('homestead-0116-r1'),all=[...files,'data/files.js'],have=new Set((await c.keys()).map(x=>x.url))
 const missing=all.filter(k=>!have.has(new URL(k,location.href).href))
 out.textContent=missing.length+' files missing · '+(navigator.serviceWorker.controller?'worker active':'reopen after setup')
 btn('Download or resume · about 207 MiB',async()=>{
 if(busy)return
 busy=true
 try{
 await navigator.serviceWorker.ready
 let done=0
 async function next(){while(missing.length){let k=missing.pop()
 const r=await fetch(k,{cache:'no-store'})
 if(!r.ok||r.redirected||(!k.endsWith('.html')&&r.headers.get('content-type')?.includes('text/html')))throw Error('Missing '+k)
 await c.put(k,r);out.textContent=++done+' saved · '+missing.length+' queued'}}
 const tasks=await Promise.allSettled(Array.from({length:5},next))
 if(tasks.some(t=>t.status==='rejected'))throw Error('Pack incomplete. Check storage and resume.')
 out.textContent='Pack saved. Reopen in airplane mode to verify.'
 }finally{busy=false}})
 btn('Delete offline pack',async()=>{if(!busy&&confirm('Remove maps, music and app cache? Internet needed to reopen.')){await caches.delete('homestead-0116-r1');offline()}})
 el('p','Install to Home Screen first. Keep this window open during setup. Browser storage can be removed. Export saved places regularly.')
}
$('more').onclick=()=>{
 page('Homestead · preview 1')
 btn('Offline downloads',offline);btn('Dashboard & motion',instruments);btn('Weather',weather)
 btn('Radio guide',()=>browse('Frequency reference',meta.radio,r=>r.slice(0,4).join(' · '),r=>{page(r[0]);el('p',r.join('\n'))}))
 btn('Music & internet radio',music)
 btn('Terrain shading · '+(terrain?'on':'off'),()=>{terrain=!terrain;dialog.close();draw()})
 btn('West Virginia overview',()=>{jump([38.7,-80.55],6);dialog.close()})
 btn('Stop GPS',()=>{if(recording)return alert('Pause trail first');navigator.geolocation.clearWatch(watching);watching=null;follow=false;fix=null;status();draw();dialog.close()})
 btn('About & sources',()=>{page('XJ Homestead · preview 1');el('p','Android data 0.11.6 · '+meta.count+' records. Approximate positions and historical data. Verify hours, boundaries, permits and closures. No emergency dispatch.');for(const k of ['sources.txt','Atlas-CDLA.txt','Atlas-Apache.txt'])link(k,'data/'+k)})
}
if(navigator.serviceWorker)navigator.serviceWorker.register('./sw.js').catch(()=>{$('center').textContent='Offline setup failed'})
shade.onload=draw;shade.src='data/relief.webp'
new ResizeObserver(draw).observe(cv);draw()
if(recording){recording=false;put('active',false);error='Recording interrupted · review Trails'}
