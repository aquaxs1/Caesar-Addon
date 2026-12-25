#!/bin/bash
# reg.sh <classes> [mask]: short table of all recordings
cd /tmp/w/radar; export JAVA_TOOL_OPTIONS=; unset _JAVA_OPTIONS; T=net.caesar.addon.advanced.modules.CoreTest; C=$1; m=${2:-none}
one() { java -Xmx$4 -cp $C $T /tmp/w/bots/out/$1.bin $2 ${5:-99} $m 2>/dev/null | awk '{k=$1; r="-"; if (match($0,/\| [0-9]+% \([0-9]+\) [A-Za-z]+ off [0-9]+/)) {r=substr($0,RSTART+2,RLENGTH-2); sub(/ off /,"~",r); sub(/% \(/,"/",r); sub(/\) /," ",r)} a[k]=a[k] "  " substr($2,1,6) ": " r} END{for (k in a) if (k!="look") print k a[k]}' | sort > reg_$3.txt; }
one R1 run2e.json a 3g & one X2 /tmp/w/bots/out/ax2.json b 1500m & one X1 /tmp/w/bots/out/ax1.json c 1500m & wait
(for k in 1 2 3; do one W$k /tmp/w/bots/out/wild_W$k.json w$k 1200m & done; wait; for k in 4 5 6; do one W$k /tmp/w/bots/out/wild_W$k.json w$k 1200m & done; wait)
cat reg_[abc].txt; echo "wild places with a guess: $(cat reg_w?.txt | grep -o 'W[0-9]-[0-9]: [0-9][^ ]* [^ ]*' | tr '\n' ' ')"
