#!/bin/bash
# edge.sh <classes> [mask] [folder]: finds at the edges of explored land (nobody lives there: all of them are false)
D=${3:-/tmp/w/bots/out}; export JAVA_TOOL_OPTIONS=; unset _JAVA_OPTIONS; m=${2:-none}
for g in "1 2 3" "4 5 6"; do for k in $g; do (java -Xmx1500m -cp $1 net.caesar.addon.advanced.modules.CoreTest $D/E$k.bin $D/edge_E$k.json 99 $m 2>/dev/null | cut -c1-230 > edge_$k.txt) & done; wait; done
cat edge_?.txt | grep -v "^look" | grep -v nothing | sed 's/chunks //'; echo "places $(cat edge_?.txt | grep -vc '^look'), without any guess $(cat edge_?.txt | grep -c nothing)"
