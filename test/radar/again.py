# again.py <name>: visits the six occupied sites where other players passed by a few minutes ago
import sys,time,subprocess,json,shutil
from drive2 import Rec,visit,O
n=sys.argv[1]; subprocess.run(['/tmp/w/bots/recs.sh',n]); time.sleep(5); r=Rec(f'/tmp/w/bots/out/{n}.bin'); out=[]
visit(n,O[0],r,'same',out); visit(n,O[1],r,'other',out)
shutil.copy('/tmp/w/bots/out/run2.json',f'/tmp/w/bots/out/again_{n}.json'); subprocess.run(['pkill','-f',f'rec.js {n} ']); print('done',flush=True)
