# run 4: the same six sites and six wild places with the server's own anti-xray (engine mode = argv[1])
import time,json,random,subprocess,sys
from drive2 import Rec,cmd,S,O,sprint,ticks
import wild
mode=sys.argv[1]; name=f'X{mode}'; B=['B1','B2','B3','B4','B5','B6']
subprocess.run(['/tmp/w/bots/recs.sh']+B); time.sleep(5)
for n,(s,(x,z)) in zip(B,S): cmd(f'tp {n} {x} 150 {z}')
time.sleep(4); T0=ticks(); sprint(12000); print('ticks',ticks()-T0,flush=True)
subprocess.run(['/tmp/w/bots/recs.sh',name]); time.sleep(5); r=Rec(f'/tmp/w/bots/out/{name}.bin'); out=[]
def go(lab,site,x,z,bx,bz):
    r.poll(); n=len(r.tp); c0=r.chunks; cmd(f'tp {name} {x} 150 {z}'); t=time.time()
    while time.time()-t<15 and len(r.poll().tp)<=n: time.sleep(0.2)
    T=r.tp[-1][0]; last=-1; same=0
    while time.time()-t<(70 if lab=='fresh' else 25) and same<4:
        time.sleep(0.5); r.poll(); same=same+1 if r.chunks==last and r.chunks-c0>250 else 0; last=r.chunks
    out.append({'lab':lab,'site':site,'t0':T,'t1':r.t+0.01,'x':x,'z':z,'bx':bx,'bz':bz,'chunks':r.chunks-c0})
for i,(s,(x,z)) in enumerate(S): go('on',s,x+O[0][0],z+O[0][1],x,z)
for k in range(6):
    x,z=wild.P[k*wild.N]; go('wild',f'W{k}',x,z,x,z)
for k,(x,z) in enumerate(((31000+1500*int(mode),5000),(31000+1500*int(mode),-7000))): go('fresh',f'F{k}',x,z,x,z)   # nobody has ever been there
json.dump(out,open(f'/tmp/w/bots/out/ax{mode}.json','w')); print('chunks',[o['chunks'] for o in out],flush=True)
for n in B+[name]: subprocess.run(['pkill','-f',f'rec.js {n} '])
print('done',flush=True)
