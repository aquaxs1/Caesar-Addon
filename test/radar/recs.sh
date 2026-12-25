#!/bin/bash
# recs.sh name... : starts one recorder per name -> out/<name>.bin
cd /tmp/w/bots
for n in "$@"; do pkill -f "rec.js $n " ; rm -f out/$n.bin; (setsid nohup node rec.js $n ${PORT:-25570} out/$n.bin 8 > out/$n.rlog 2>&1 &); done
