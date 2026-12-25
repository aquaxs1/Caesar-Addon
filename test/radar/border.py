# border.py 10 5 [seed]: the edge of explored land. Places of wild.py (made and left long ago), looked at from 90 to 230 blocks beside where the
# bot stood that made them, so that old land, half made chunks and new land are in view together. Nobody ever lived there.
import sys,random,math,subprocess
import wild
random.seed(int(sys.argv[3]) if len(sys.argv)>3 else 11)
for i,(x,z) in enumerate(wild.P):
    a,d=random.random()*2*math.pi,random.uniform(90,230); wild.P[i]=(int(x+math.cos(a)*d),int(z+math.sin(a)*d))
E=[f'E{k}' for k in range(1,7)]
wild.tour(E,60,2.5,'edge')
for n in E: subprocess.run(['pkill','-f',f'rec.js {n} '])
print('done',flush=True)
