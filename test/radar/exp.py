# exp.py <label> : bots B1..B6 stand still at their site since the server start; scanner A visits each site from the side.
import time,subprocess,json,sys,collections
FIFO='/tmp/w/paper/psrv/in.fifo'
def cmd(*c):
    with open(FIFO,'w') as f:
        for x in c: f.write(x+'\n')
SITES={'plains':(-288,352),'desert':(-2208,640),'taiga':(448,-512),'jungle':(-576,-416),'ocean':(128,384),'savanna':(-800,-96)}
def visit(name,out,dx=176,dz=48,stay=9):
    """teleports the scanner next to every site; returns {site:(t0,t1)}"""
    w={}
    for s,(x,z) in SITES.items():
        n0=sum(1 for l in open(out) if '"k":"pos"' in l)
        cmd(f'tp {name} {x+dx} 150 {z+dz}')
        t=time.time()
        while time.time()-t<20:
            time.sleep(0.5)
            pos=[json.loads(l) for l in open(out) if '"k":"pos"' in l and l.endswith('}\n')]
            if len(pos)>n0: break
        T=pos[-1]['t']
        while time.time()-t<stay+20:
            time.sleep(0.7)
            c=sum(1 for l in open(out) if '"k":"chunk"' in l and l.endswith('}\n') and json.loads(l)['t']>=T)
            if c>=325: break
        time.sleep(1.5)
        w[s]=T
    return w
if __name__=='__main__':
    lab=sys.argv[1]
    out='/tmp/w/bots/out/A1.jsonl'
    w=visit('A1',out)
    json.dump(w,open(f'/tmp/w/bots/out/exp_{lab}.json','w'))
    print(lab,w)
