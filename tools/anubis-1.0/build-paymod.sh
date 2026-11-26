#!/bin/bash
# Rebuilds Base Finder + Pay Mod into Classic/Advanced 1.5.0 and Caesar Client 1.4.0 by patching the 1.3.0/1.2.0 jars.
set -e; export JAVA_TOOL_OPTIONS=; cd /tmp/bf; A=/mnt/project-files/caesar/build/anubis-1.0/addon-src; OUT=/mnt/project-files/caesar/build
CPJ=$(ls /tmp/cz/cp/*.jar /tmp/cz/imgui/*.jar | tr '\n' ':')
sed 's/net\.caesar\.addon\.advanced/net.caesar.addon.classic/' $A/advanced/src/net/caesar/addon/advanced/modules/BaseFinderModule.java > $A/classic/src/net/caesar/addon/classic/modules/BaseFinderModule.java
sed 's/net\.caesar\.addon\.advanced/net.caesar.addon.classic/' $A/advanced/src/net/caesar/addon/advanced/modules/PayModule.java > $A/classic/src/net/caesar/addon/classic/modules/PayModule.java
for a in advanced classic; do
  P=$A/$a/src/net/caesar/addon/$a; rm -rf $a/cls $a/out; mkdir -p $a/cls
  javac --release 21 -nowarn -proc:none -encoding UTF-8 -cp "$a/jar:/tmp/an10/new:$CPJ" -d $a/cls $P/CaesarModules.java $P/modules/BaseFinderModule.java $P/modules/PayModule.java 2>&1 | grep -v JAVA_TOOL || true
  cp -r $a/jar $a/out; cp -r $a/cls/. $a/out/; sed -i 's/"version": "1.3.0"/"version": "1.5.0"/' $a/out/fabric.mod.json
  J="$OUT/Caesar-Addon-${a^}-1.5.0.jar"; rm -f "$J"; (cd $a/out && zip -qrX -D "$J" META-INF/MANIFEST.MF . -x 'META-INF/MANIFEST.MF')
done
rm -rf cc/src cc/cls; mkdir -p cc/src/modules cc/cls
for f in CaesarModules modules/BaseFinderModule modules/PayModule; do sed 's/net\.anubis\.client\./net.caesar.client./g; s/\[Caesar Addon\]/[Caesar Client]/' $A/advanced/src/net/caesar/addon/advanced/$f.java > cc/src/$f.java; done
javac --release 21 -nowarn -proc:none -encoding UTF-8 -cp "cc/full:$CPJ" -d cc/cls cc/src/CaesarModules.java cc/src/modules/BaseFinderModule.java cc/src/modules/PayModule.java 2>&1 | grep -v JAVA_TOOL || true
rm -f cc/full/net/caesar/addon/advanced/modules/BaseFinderModule*.class cc/full/net/caesar/addon/advanced/modules/PayModule*.class; cp -r cc/cls/. cc/full/
J="$OUT/Caesar Client 1.4.0.jar"; rm -f "$J"; (cd cc/full && zip -qrX -D "$J" META-INF/MANIFEST.MF . -x 'META-INF/MANIFEST.MF')
ls -la $OUT/Caesar-Addon-*-1.5.0.jar "$J"
