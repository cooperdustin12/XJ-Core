"""Offline OBDLink EX command subset. No access to physical serial ports."""
import os,pty,subprocess,sys,time,select,tempfile,csv,json,shutil
from pathlib import Path
root=Path(__file__).resolve().parents[1]/'backend'/'diagnostics'
out=Path(tempfile.mkdtemp(prefix='EX-SIM-',dir='.')).resolve()
def check(case,error=None):
    folder=out/case
    folder.mkdir()
    master,slave=pty.openpty()
    p=subprocess.Popen([sys.executable,str(root/'xjcore.py'),'--ex','--port',os.ttyname(slave),'--seconds','1'],cwd=folder,stdout=subprocess.PIPE,stderr=subprocess.STDOUT,text=True)
    replies={'ATZ':'ELM327 v1.4b','ATI':'ELM327 v1.4b','ATE0':'OK','ATH0':'OK','ATSP0':'OK','STI':'STN simulated EX',
        '03':'43 03 02 00 00 00 00','07':'NO DATA',
        '0100':'SEARCHING...\rBUS INIT: OK\r41 00 0E 3B 90 00','ATDP':'AUTO, ISO 9141-2',
        '010C':'41 0C 0C 80','0111':'41 11 20','0114':'41 14 90 80','0106':'41 06 80','010B':'41 0B 23',
        '0107':'41 07 7F','0105':'41 05 80','010F':'41 0F 41','010D':'41 0D 00'}
    if case=='offline': replies['0100']='UNABLE TO CONNECT'
    if case=='conflict': replies['010C']+='\r41 0C 10 00'
    if case=='missing': replies['0114']='NO DATA'
    if case=='truncated': replies['0114']='41 14 90'
    if case=='rejected': replies['ATSP0']='?'
    echo=True
    buf=b''
    commands=[]
    deadline=time.monotonic()+12
    try:
        while p.poll() is None:
            if time.monotonic()>deadline: raise TimeoutError(case)
            if not select.select([master],[],[],.05)[0]: continue
            buf+=os.read(master,128)
            if b'\r' not in buf: continue
            cmd=buf.rstrip(b'\r').decode()
            commands.append(cmd)
            buf=b''
            msg=((cmd+'\r' if echo else '')+replies[cmd]+'\r\r>').encode()
            if cmd=='ATE0': echo=False
            if case=='timeout' and cmd=='ATI': continue
            time.sleep(.05 if cmd.startswith('01') else .005)
            os.write(master,msg[:3])
            time.sleep(.003)
            os.write(master,msg[3:])
        result=p.stdout.read()
        (folder/'console.txt').write_text(result)
        assert commands[:5]==['ATZ','ATI','ATE0','ATH0','ATSP0'] or case=='timeout'
        if error:
            assert p.returncode and error in result,result
        else:
            assert p.returncode==0 and 'AUTO, ISO 9141-2' in result,result
            assert commands[5:8]==['STI','0100','ATDP']
            samples=next(folder.glob('XJ-*/samples.csv'))
            report=json.loads((samples.parent/"health.json").read_text())
            assert report["stored"]==["P0302"] and report["pending"] is None and "04" not in commands
            with samples.open() as f: rows=list(csv.DictReader(f))
            values={r['signal']:float(r['value']) for r in rows}
            assert values['rpm']==800 and values['coolant_C']==88 and values['map_kPa']==35
            if case=='normal': assert len(values)==9 and values['b1s1_V']==.72
            else: assert len(values)==8 and 'b1s1_V' not in values
        print('PASS',case,error or 'CSV validated')
    finally:
        if p.poll() is None: p.kill(); p.wait()
        os.close(master);os.close(slave)
        for file in folder.glob('XJ-*/samples.csv'):
            file.write_text(file.read_text().replace(',False',',True'))
        for file in folder.glob("XJ-*/health.json"):
            file.write_text(file.read_text().replace('"demo": false','"demo": true'))
        for file in folder.glob('XJ-*/session.jsonl'):
            file.write_text(file.read_text().replace('"demo": false','"demo": true'))
print('SIMULATED ONLY',out)
check('normal')
check('missing')
check('truncated')
check('conflict','Multiple differing ECU')
check('offline','No usable PID')
check('rejected','ATSP0 failed')
check('timeout','received no prompt')
