# makes a visit list out of a recording: one visit per teleport
import struct,json,sys
for n in sys.argv[1:]:
    b=open(f'/tmp/w/bots/out/{n}.bin','rb'); tp=[]; last=0; cnt=0; out=[]
    while True:
        h=b.read(13)
        if len(h)<13: break
        t,l=struct.unpack('>di',h[1:13]); d=b.read(l)
        if len(d)<l: break
        last=t
        if h[0]==4:
            x,y,z=struct.unpack('>ddd',d)
            if tp and abs(tp[-1][1]-x)+abs(tp[-1][2]-z)<64: continue
            tp.append([t,x,z,0])
        if h[0]==2 and tp: tp[-1][3]+=1
    for i,(t,x,z,c) in enumerate(tp):
        if i==0 or c<100: continue
        e=tp[i+1][0]-0.01 if i+1<len(tp) else last
        out.append({'lab':'gen','site':f'{n}-{i}','t0':t,'t1':e,'x':x,'z':z,'bx':x,'bz':z,'chunks':c})
    json.dump(out,open(f'/tmp/w/bots/out/gen_{n}.json','w')); print(n,[o['chunks'] for o in out])
