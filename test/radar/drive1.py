import time,json,re
from exp import cmd,visit
LOG='/tmp/w/paper/psrv/server.log'
def ticks():
    n=sum(1 for l in open(LOG,errors='ignore') if 'game time is' in l.lower() or 'The time is' in l)
    cmd('time query gametime')
    for _ in range(100):
        time.sleep(0.1)
        L=[l for l in open(LOG,errors='ignore') if 'The time is' in l]
        if len(L)>n: return int(re.search(r'The time is (\d+)',L[-1]).group(1))
def sprint(n):
    c=sum(1 for l in open(LOG,errors='ignore') if 'print completed' in l)
    cmd(f'tick sprint {n}'); t=time.time()
    while time.time()-t<900:
        time.sleep(0.5)
        if sum(1 for l in open(LOG,errors='ignore') if 'print completed' in l)>c: return
if __name__=='__main__':
    T0=ticks()
    for lab,target in (('t1',1200),('t5',6000),('t15',18000),('t60',72000)):
        now=ticks()-T0
        if target>now+100: 
            cmd('tp A1 -5000 150 3000'); sprint(target-now)
        g0=ticks()-T0
        w=visit('A1','/tmp/w/bots/out/A1.jsonl')
        g1=ticks()-T0
        w={k:v for k,v in w.items()}
        json.dump(w,open(f'/tmp/w/bots/out/exp_{lab}.json','w'))
        print(lab,'ticks',g0,g1,time.strftime('%X'),flush=True)
    print('done',flush=True)
