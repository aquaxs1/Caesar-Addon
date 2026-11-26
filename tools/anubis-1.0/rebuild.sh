#!/bin/bash
# Rebuilds Caesar addons 1.2.0 on Anubis 1.0: merge -> assemble -> Fix10 -> build.py
set -e
export JAVA_TOOL_OPTIONS=
L=/tmp/cz/lib; CP=/tmp/an10/tool:$L/asm-9.8.jar:$L/asm-tree-9.8.jar:$L/asm-util-9.9.jar:$L/asm-analysis-9.8.jar
cd /tmp/an10/tool && javac -nowarn -cp $CP -d . Merge3.java Fix10.java 2>&1 | grep -v JAVA_TOOL || true
cd /tmp/an10
# advanced
S=/tmp/cz/addons/advanced/swap; names=$(cd $S; while read o; do ls $o.class $o\$*.class 2>/dev/null; done < /tmp/an10/m/outers.txt | sed 's/\.class$//' | sort -u)
rm -rf m/adv_out; java -Dours=net/anubis/client/gui/ClickGuiRenderer,net/anubis/client/gui/mainmenu/CommunityPopup, -Dgraft=net/anubis/client/gui/RegionMapRenderer, -cp $CP Merge3 old $S new m/adv_out $names > m/adv_merge.log
N=/tmp/cz/addons10/advanced/swap; rm -rf $N; cp -r $S $N
(cd $N; find . -name '*.class' | sed 's|^\./||;s|\.class$||' | while read r; do case $r in net/anubis/client/gui/DonutRegionMapData*) continue;; esac; if [ ! -f /tmp/an10/new/$r.class ] && [ -f /tmp/an10/old/$r.class ]; then rm $r.class; fi; done)
cp -r m/adv_out/. $N/
# classic
S=/tmp/cz/addons/classic/swap; names=$(cd $S; find . -name '*.class' | sed 's|^\./||;s/\.class$//')
rm -rf m/cls_out; java -cp $CP Merge3 old $S new m/cls_out $names > m/cls_merge.log
N2=/tmp/cz/addons10/classic/swap; rm -rf $N2; cp -r $S $N2; cp -r m/cls_out/. $N2/
java -cp $CP Fix10 $N; java -cp $CP Fix10 $N2
cd /tmp/cz/addons10
for a in advanced classic; do java -cp tool/bin:$L/asm-9.8.jar:$L/asm-tree-9.8.jar RefCheck $a/swap $a/swap $( [ -d $a/codes ] && echo $a/codes) /tmp/an10/new /tmp/cz/cp/*.jar 2>&1 | grep -v 'JAVA_TOOL\|RandomStringUtils' | tail -5; done
export OCLS=/tmp/an10/new
for a in classic advanced; do python3 tool/build.py $a | tail -2; done
