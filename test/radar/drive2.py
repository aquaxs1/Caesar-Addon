# second run: recorder R1 visits the six sites from sides nobody used before
import time,json,re,subprocess,struct,os
from exp import cmd,SITES
from drive1 import ticks,sprint
B=['B1','B2','B3','B4','B5','B6']; S=list(SITES.items())
class Rec:
    def __init__(s,f): s.f=f; s.pos=0; s.chunks=0; s.tp=[]; s.t=0
    def poll(s):
        try: b=open(s.f,'rb')
        except FileNotFoundError: return s
        with b:
            b.seek(s.pos)
            while True:
                h=b.read(13)
                if len(h)<13: break
                t,l=struct.unpack('>di',h[1:13]); d=b.read(l)
                if len(d)<l: break
                s.pos+=13+l; s.t=t
                if h[0]==2: s.chunks+=1
                if h[0]==4: s.tp.append((t,)+struct.unpack('>ddd',d)); s.at=s.chunks
        return s
def visit(name,off,rec,lab,out):
    for s,(x,z) in S:
        rec.poll(); n=len(rec.tp); c0=rec.chunks
        cmd(f'tp {name} {x+off[0]} 150 {z+off[1]}'); t=time.time()
        while time.time()-t<15 and len(rec.poll().tp)<=n: time.sleep(0.2)
        T=rec.tp[-1][0]; last=-1; same=0
        while time.time()-t<25 and same<4:
            time.sleep(0.5); rec.poll()
            same=same+1 if rec.chunks==last and rec.chunks-c0>250 else 0; last=rec.chunks
        out.append({'lab':lab,'site':s,'t0':T,'t1':rec.t+0.01,'x':x+off[0],'z':z+off[1],'bx':x,'bz':z,'chunks':rec.chunks-c0})
        json.dump(out,open('/tmp/w/bots/out/run2.json','w'))
    print(lab,time.strftime('%X'),[o['chunks'] for o in out[-6:]],flush=True)
O=[(176,48),(-176,-48),(48,-176),(-48,176)]
if __name__=='__main__':
    out=[]; r=Rec('/tmp/w/bots/out/R1.bin')
    subprocess.run(['/tmp/w/bots/recs.sh','R1']); time.sleep(5)
    visit('R1',O[3],r,'c0',out)
    cmd('tp R1 -5000 150 3000'); time.sleep(20)
    subprocess.run(['/tmp/w/bots/recs.sh']+B); time.sleep(5)
    for n,(s,(x,z)) in zip(B,S): cmd(f'tp {n} {x} 150 {z}')
    time.sleep(3); T0=ticks()
    for lab,target,off in (('t5',6000,O[0]),('t20',24000,O[1]),('t60',72000,O[2])):
        g=ticks()-T0
        if target-g>200: cmd('tp R1 -5000 150 3000'); sprint(target-g)
        a=ticks()-T0; visit('R1',off,r,lab,out); print('  ticks',a,ticks()-T0,flush=True)
    cmd('tp R1 -5000 150 3000')
    for n in B: subprocess.run(['pkill','-f',f'rec.js {n} '])
    time.sleep(25)
    visit('R1',O[0],r,'off0',out)          # bots gone: O0 side again, chunks unloaded in between
    cmd('tp R1 -5000 150 3000'); time.sleep(20)
    visit('R1',(0,0),r,'offc',out)
    print('done',flush=True)
