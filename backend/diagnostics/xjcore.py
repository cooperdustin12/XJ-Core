"""XJ-Core 0.1 | 1997 Cherokee 4.0 automatic | Python 3.11
USB ELM327-compatible serial adapter with legacy OBD support.
Run parked. No writes to vehicle. Raw responses in session.jsonl.
"""
import argparse, csv, json, time, re
from datetime import datetime, timezone
from pathlib import Path

signals = {
  4: ('load_pct',1,lambda a:100*a/255),
  14: ('advance_deg',1,lambda a:a/2-64),
  12: ('rpm',2,lambda a,b:(256*a+b)/4),
  17: ('throttle_pct',1,lambda a:100*a/255),
  20: ('b1s1_V',2,lambda a,b:a/200),
  6: ('short_trim_pct',1,lambda a:(a-128)*100/128),
  11: ('map_kPa',1,lambda a:a),
  7: ('long_trim_pct',1,lambda a:(a-128)*100/128),
  5: ('coolant_C',1,lambda a:a-40),
  15: ('intake_C',1,lambda a:a-40),
  13: ('speed_kmh',1,lambda a:a)
}
def payload(raw,pid,n):
    values=set()
    for line in raw.upper().splitlines():
        s=''.join(line.split())
        if re.fullmatch('41%02X'%pid+'[0-9A-F]{%d}'%(2*n),s):
            values.add(bytes.fromhex(s[4:]))
    if len(values)>1:
        raise ValueError('Multiple differing ECU responses. Review raw log.')
    return next(iter(values),None)

def serial_query(port,cmd):
    port.write((cmd+'\r').encode('ascii'))
    buf=bytearray()
    deadline=time.monotonic()+(35 if cmd=='0100' else 5)
    while time.monotonic()<deadline:
        c=port.read(1)
        if c==b'>':
            return buf.decode('ascii',errors='replace').strip()
        buf.extend(c)
    raise TimeoutError(f'{cmd} received no prompt. Check serial device, baud and adapter power. {buf!r}')

def demo(cmd):
    if cmd.startswith('AT'):
        return {'ATI':'SIMULATOR','ATDP':'SIMULATED'}.get(cmd,'OK')
    if cmd in ('03','07'):return {'03':'43 03 02 00 00 00 00','07':'47 00 00 00 00 00 00'}[cmd]
    return '41' +cmd[2:]+' '+{'00':'1E 3F 90 00','04':'40','0E':'90','11':'20','06':'80','07':'7F','05':'80','0C':'0C 80',
                                '0B':'23','0D':'00','0F':'41','14':'90 80'}[cmd[2:]]

def codes(raw,mode):
    # Headerless legacy SAE J1979. Unknown framing remains unavailable.
    entries=set()
    valid=False
    for line in raw.upper().splitlines():
        data=''.join(line.split())
        if not data or data==mode:continue
        if not re.fullmatch('4'+mode[-1]+'(?:[0-9A-F]{4}){1,3}',data):return None
        valid=True
        for i in range(2,len(data),4):
            word=int(data[i:i+4],16)
            if word:entries.add('PCBU'[word>>14]+format(word&16383,'04X'))
    return sorted(entries) if valid else None

def run(args,query):
    folder=Path(('DEMO-' if args.demo else 'XJ-')+datetime.now().strftime('%Y%m%d-%H%M%S-%f'))
    folder.mkdir()
    print(folder.resolve())
    with (folder/'session.jsonl').open('w',buffering=1) as log,(folder/'samples.csv').open('w',newline='',buffering=1) as out:
        writer=csv.writer(out)
        writer.writerow(['utc','signal','value','latency_ms','simulated'])
        def ask(cmd):
            t=time.monotonic()
            raw=query(cmd)
            stamp=datetime.now(timezone.utc).isoformat()
            ms=round(1000*(time.monotonic()-t),1)
            print(json.dumps(dict(utc=stamp,cmd=cmd,raw=raw,ms=ms,demo=args.demo)),file=log)
            return raw,stamp,ms
        for cmd in ['ATZ','ATI','ATE0','ATH0','ATSP0']:
            raw=ask(cmd)[0]
            if cmd=='ATI': print(raw)
            if cmd not in ('ATZ','ATI') and 'OK' not in raw.upper():
                raise ValueError(f'{cmd} failed {raw!r}')
        if args.ex and not args.demo: print("STN identity",ask("STI")[0])
        raw=ask('0100')[0]
        mask=payload(raw,0,4)
        if not mask:
            raise ValueError(f'No usable PID bitmap. Check ignition and adapter. {raw!r}')
        active=[p for p in signals if int.from_bytes(mask,'big') & (1<<(32-p))]
        print('Protocol',ask('ATDP')[0])
        print('Available', [signals[p][0] for p in active])
        if not active: raise ValueError('No requested signals supported')
        report=dict(format="xj-health-1",demo=args.demo,utc=datetime.now(timezone.utc).isoformat(),
                    stored=codes(ask('03')[0],'03'),pending=codes(ask('07')[0],'07'),samples={})
        t=time.monotonic()
        good=bad=0
        while time.monotonic()-t<args.seconds:
            for p in active:
                if time.monotonic()-t>=args.seconds: break
                name,n,decode=signals[p]
                raw,stamp,ms=ask('01%02X'%p)
                data=payload(raw,p,n)
                if data is None:
                    bad+=1
                    continue
                writer.writerow([stamp,name,round(decode(*data),4),ms,args.demo])
                report['samples'].setdefault(name,[]).append(round(decode(*data),4))
                good+=1
            if args.demo: time.sleep(.25)
        print(f'{good} samples, {bad} missing, {good/(time.monotonic()-t):.2f} total samples/sec')
        if not good: raise ValueError('No valid samples. Check session.jsonl')
        report['seconds']=round(time.monotonic()-t,2)
        (folder/'health.json').write_text(json.dumps(report),encoding='utf-8')

if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    group=parser.add_mutually_exclusive_group(required=True)
    group.add_argument('--demo',action='store_true')
    group.add_argument('--port')
    parser.add_argument('--baud',type=int,default=115200)
    parser.add_argument('--seconds',type=int,default=30)
    parser.add_argument("--ex",action="store_true",help="Request STN identification")
    args=parser.parse_args()
    if args.seconds<1: parser.error('seconds must be positive')
    if args.demo: run(args,demo)
    else:
        import serial
        with serial.Serial(args.port,args.baud,timeout=.1,write_timeout=2) as port:
            time.sleep(.5)
            port.reset_input_buffer()
            run(args,lambda cmd:serial_query(port,cmd))
