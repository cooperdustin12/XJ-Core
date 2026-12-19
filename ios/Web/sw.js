const nameKey='homestead-0116-r1'
self.onfetch=e=>{
 const u=new URL(e.request.url)
 if(!u.href.startsWith(self.registration.scope)||e.request.method!='GET')return
 const key=u.href===self.registration.scope?'index.html':e.request
 e.respondWith((async()=>{
 const c=await caches.open(nameKey), r=await c.match(key)
 if(!r)return fetch(e.request)
 const m=/^bytes=(\d+)-(\d*)$/.exec(e.request.headers.get('Range'))
 if(!m)return r
 const b=await r.blob(),a=+m[1],z=m[2]?Math.min(+m[2],b.size-1):b.size-1
 if(a>z)return new Response(null,{status:416})
 return new Response(b.slice(a,z+1),{status:206,headers:{'Content-Range':'bytes '+a+'-'+z+'/'+b.size,'Content-Length':z-a+1,'Content-Type':b.type,'Accept-Ranges':'bytes'}})
 })())
}
self.onactivate=e=>e.waitUntil(self.clients.claim())
