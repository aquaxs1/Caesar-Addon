# stage.py : bots B1..B6 move in at the six sites and stay for 10 minutes of game time
import time,subprocess,sys
from drive2 import cmd,S,sprint,ticks
B=['B1','B2','B3','B4','B5','B6']
subprocess.run(['/tmp/w/bots/recs.sh']+B); time.sleep(5)
for n,(s,(x,z)) in zip(B,S): cmd(f'tp {n} {x} 150 {z}')
time.sleep(4); T0=ticks(); sprint(int(sys.argv[1])); print('ticks',ticks()-T0,flush=True)
