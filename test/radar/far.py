# far.py <name>: the six occupied sites from 240 and 200 blocks away, each side for the first time
import time,subprocess,sys,shutil
from drive2 import Rec,visit
n=sys.argv[1]; subprocess.run(['/tmp/w/bots/recs.sh',n]); time.sleep(5); r=Rec(f'/tmp/w/bots/out/{n}.bin'); out=[]
visit(n,(232,60),r,'d240',out); visit(n,(-192,-56),r,'d200',out)
shutil.copy('/tmp/w/bots/out/run2.json',f'/tmp/w/bots/out/far_{n}.json'); subprocess.run(['pkill','-f',f'rec.js {n} ']); print('done',flush=True)
