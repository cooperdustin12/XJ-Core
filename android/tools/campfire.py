"""Render the original Campfire instrumental set. No samples or external audio."""
from pathlib import Path
import numpy as np
from scipy.signal import butter,sosfilt,fftconvolve
from functools import lru_cache
import subprocess,sys
S=32000
out=Path("app/src/main/assets/campfire")
out.mkdir(exist_ok=True)
# Open strings and fretted chord voicings. The last field is the lead phrase in scale degrees.
chords={'G':[43,47,50,55,59,67],'C':[48,52,55,60,64],'D':[50,57,62,66],
 'E':[40,47,52,55,59,64],'A':[45,52,57,60,64],'B':[47,54,59,62,66],
 'F':[41,48,53,57,60,65],'H':[45,52,57,61,64],'J':[40,47,52,56,59,64],
 'K':[42,49,54,57,61,66],'M':[50,57,62,65],'N':[47,54,57,63,66]}
sets=[
 ('Copper Ridge',86,4,55,'GEDC','GDCGECAD','CGE DCAGD','CDE CGDCG','1253 2120 6542 3210 3568 6530 2321 2000'),
 ('Rain on the Tin',69,3,60,'AFCG','ACFGAFMG','FCGA FMAG','AMFG AFCA','6330 2130 4150 2020 6530 4210 2340 2000'),
 ('County Line',108,4,50,'DGH D','DGHD BGGH','GDBH GDHH','DBGH GDHD','3586 5320 2325 3100 6518 6530 4563 2000'),
 ('Cinders in June',76,4,55,'EBCG','EBCG ECAD','ACGE ACBD','ECGD CADE','6312 3500 4321 2300 6135 6800 6542 3000'),
 ('Porch Light',80,3,57,'HDJH','HKDJ HDJH','DHJK DHJJ','KDJH HDJH','3210 3650 4160 5200 8530 4210 2350 1000')]
def render(idx):
 title,bpm,beats,key,intro,verse,bridge,last,theme=sets[idx]
 rng=np.random.default_rng(8701+idx)
 beat=60/bpm
 sequence=''.join((intro+verse+verse+bridge+last+intro).split())
 assert len(sequence)==40
 size=int((len(sequence)*beat*beats+4)*S)
 mix=np.zeros((2,size),dtype=np.float32)
 def noise(n):return rng.normal(size=n)
 def filt(y,f,mode):return sosfilt(butter(2,f,btype=mode,fs=S,output='sos'),y)
 @lru_cache(None)
 def note(m,kind,v):
    f=440*2**((m-69+rng.uniform(-.032,.032))/12)
    t=np.arange(int(S*3.7))/S
    if kind=='steel':
        phase=2*np.pi*f*(t-.0015*(1-np.exp(-t/.058))+.000083*np.sin(31*t)*np.minimum(1,t*2))
        return (.87*np.sin(phase)+.13*np.sin(phase*2)+.056*np.sin(phase*3))*np.exp(-t*.73)*(1-np.exp(-t*12))
    if kind=='bass':
        phase=2*np.pi*f*(t+.00055*(1-np.exp(-t*32)))
        return (np.sin(phase)+.37*np.sin(2*phase)+.17*np.sin(3*phase))*np.exp(-t*2.2)*(1-np.exp(-t*190))
    y=np.zeros_like(t)
    point=rng.uniform(.125,.23)
    for h in range(1,min(36,int(9700/f))):
        hz=h*f*np.sqrt(1+.000026*h*h)
        n=min(len(t),int(S*8/(1.12+.19*h+hz*.0006)))
        u=t[:n]
        body=.7+1.05*np.exp(-((hz-195)/52)**2)+.45*np.exp(-((hz-410)/100)**2)
        env=np.exp(-u*(1.12+.19*h+hz*.0006))*(1+.18*np.cos(u*hz*.008))
        y[:n]+=body*np.sin(point*h*np.pi)/h**1.19*env*np.sin(2*np.pi*hz*(u+.00012*(1-np.exp(-u*45)))+rng.uniform(-.25,.25))
    y[:2400]+=.052*filt(noise(2400),[1200,6100],'bandpass')*np.exp(-110*t[:2400])
    return y*(1-np.exp(-t*850))
 def put(sec,y,vol,pan,length=4):
    start=max(0,int(sec*S));n=min(len(y),size-start,int(length*S))
    if n<=0:return
    w=y[:n]*vol*rng.uniform(.91,1.07)
    k=min(n,int(.055*S));w[-k:]*=np.linspace(1,0,k)
    mix[0,start:start+n]+=w*np.sqrt(.5-pan*.5)
    mix[1,start:start+n]+=w*np.sqrt(.5+pan*.5)
 def play(b,m,v,pan,span,kind='pick'):
    put(.08+b*beat+rng.normal(0,.009),note(m,kind,int(rng.integers(2))),v,pan,span*beat)
 scale=[key+x for x in [0,2,4,5,7,9,11,12,14,16]]
 for i,ch in enumerate(sequence):
    start=i*beats;end=i==39
    a=chords[ch];body=4<=i<36;lift=12<=i<20 or 28<=i<36
    if end:a=chords[['G','A','D','E','H'][idx]]
    if body or end:
        play(start,a[0]-12,.29,0,beats if end else 1.65,'bass')
        if not end:play(start+(2 if beats==4 else 2),a[0]-5 if i%2==0 else a[0]-12,.17,0,.85,'bass')
    for j in range(beats*2):
        if end and j:break
        x=start+j/2+(.055 if j%2 and idx in (2,4) else 0)
        finger=[[0,2,-2,-1,1,-2,2,-1],[0,-2,-1,1,2,-2],[0,1,-1,-2,0,2,-2,-1],[0,-1,2,-2,1,2,-1,-2],[0,2,-1,-2,1,-1]][idx][j]
        play(x,a[finger],.27 if j%2==0 else .21,-.38,1.8 if not end else 5)
        if (j in ([0,2,5,6] if beats==4 else [0,2,4]) and (body or j==0)) or end:
            sweep=a if j==0 else a[-3:][::(-1 if j%2 else 1)]
            for z,m in enumerate(sweep):
                play(x+z*(.023 if not end else .095),m,.105 if not lift else .146,.52,5 if end else (2.5 if j==0 else 1.12))
        if body and idx!=1:
            t=np.arange(int(S*.28))/S
            if j==0 or (j==4 and beats==4):
                put(x*beat+.08,np.sin(2*np.pi*(56*t+.96*(1-np.exp(-40*t))))*np.exp(-17*t),.20,0)
            if j in ([2,6] if beats==4 else [4]):
                put(x*beat+.085,filt(noise(len(t)),[320,4500],'bandpass')*np.exp(-22*t),.117,.1)
            if lift or idx==2:
                put(x*beat+.08,filt(noise(len(t)),6300,'highpass')*np.exp(-44*t),.048 if j%2 else .027,-.28)
    if body:
        motif=theme.split()[(i-4)%8]
        if 20<=i<28:
            for j,m in enumerate(a[-3:]):
                play(start+j*beats/3,m+12,.15,.12,1.6)
            play(start,a[-2],.145,-.05,beats,'steel')
        else:
            for j,digit in enumerate(motif):
                if digit=='0':continue
                degree=int(digit)-1
                m=scale[degree]+(12 if key<55 else 0)
                x=start+[0,.75,1.5,2.5][j] if beats==4 else start+[0,.5,1.5,2.5][j]
                if j==0 and i%2==0:m=min([n+o for n in a for o in (0,12,24)],key=lambda z:abs(z-m))
                play(x,m,.29,.06,1.85 if j==2 else .91)
                if lift and j in (0,2):play(x+.025,scale[degree+2]+(12 if key<55 else 0),.105,-.18,1.7,'steel')
    elif i%2==1 and not end:play(start,a[-1],.126,.08,beats,'steel')
 for channel in range(2):
    t=np.arange(S*2)/S
    ir=filt(noise(len(t)),4900,'lowpass')*np.exp(-t*3.4)
    ir[:900]=0;ir/=np.linalg.norm(ir)
    mix[channel]+=.145*fftconvolve(mix[channel],ir)[:size]
    mix[channel]=filt(mix[channel],37,'highpass')
 mix=np.tanh(mix*.93)
 mix[:,-2*S:]*=np.linspace(1,0,2*S)
 dest=out/f'fire{idx}.m4a'
 subprocess.run(['ffmpeg','-loglevel','error','-y','-f','f32le','-ar',str(S),'-ac','2','-i','-','-af','loudnorm=I=-16:TP=-1.5:LRA=10','-ar',str(S),'-c:a','aac','-b:a','112k','-metadata','title='+title,'-metadata','album=After the Last Bar','-movflags','+faststart',str(dest)],input=mix.T.astype('<f4').tobytes(),check=True)
 print(title,round(size/S),dest.stat().st_size,flush=True)
if __name__=='__main__':
 for i in map(int,sys.argv[1:] or range(len(sets))):render(i)
