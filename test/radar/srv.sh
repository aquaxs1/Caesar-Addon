#!/bin/bash
# srv.sh <anti-xray mode, 0 = off>: restarts my paper test server with that setting
P=/tmp/w/paper/psrv; cd $P
PID=$(pgrep -f "java -Xmx5G -Xms2G .*paper.jar nogui" | head -1)
if [ -n "$PID" ]; then echo stop > in.fifo; for i in $(seq 1 60); do kill -0 $PID 2>/dev/null || break; sleep 0.5; done; fi
python3 - "$1" <<'Y'
import sys,re
p='/tmp/w/paper/psrv/config/paper-world-defaults.yml'; s=open(p).read(); m=sys.argv[1]
s=re.sub(r'(  anti-xray:\n    enabled: )\w+(\n    engine-mode: )\d',lambda k:k[1]+('false' if m=='0' else 'true')+k[2]+(m if m!='0' else '1'),s); open(p,'w').write(s)
Y
(setsid nohup java -Xmx5G -Xms2G -XX:+UseG1GC -Djava.io.tmpdir=/tmp/w/paper/tmp -jar paper.jar nogui 0<>in.fifo > /tmp/w/paper/psrv/server.log 2>&1 &)
for i in $(seq 1 60); do grep -q "Done (" /tmp/w/paper/psrv/server.log && break; sleep 1; done; grep -A2 "anti-xray:" config/paper-world-defaults.yml | tr '\n' ' '; grep "Done (" /tmp/w/paper/psrv/server.log | cut -c1-60
