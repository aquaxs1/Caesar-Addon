#!/bin/bash
# Adds the "Show Reasons" option (FlagReasons, card hosted by DiscordLinkModule) and the Activity Tracker reveal/tunnel filter
# to addons 1.6.7 -> $AV and Caesar Client 1.5.8 -> $CV (+ Mobile). MC classpath: /mnt/user-data/uploads/Testserver (staged from
# C:\Testserver on Sebi's PC) if present, else the stubs in /tmp/w/stubcls.
# Compiles in the net.caesar.client namespace against the Caesar Client jar + small MC stubs (/tmp/w/stubcls,
# see memory caesar-flag-info), then byte-swaps net/caesar/client -> net/anubis/client for the addons.
set -e; export JAVA_TOOL_OPTIONS=; W=/tmp/w; cd $W
A=/mnt/project-files/caesar/build/anubis-1.0/addon-src; OUT=/mnt/project-files/caesar/build
AV=1.8.1; CV=1.7.1
T=/mnt/user-data/uploads/Testserver
if [ -f $T/minecraft/client-intermediary.jar ]; then CP="$(ls $T/minecraft/*.jar $T/libraries/*.jar | tr '\n' ':')$W/lib/imgui-java-binding-1.90.0.jar"; else CP="$W/stubcls:$W/tools/fastutil.jar:$W/lib/imgui-java-binding-1.90.0.jar"; fi
FILES="CaesarModules modules/FlagReasons modules/FindLog modules/DiscordLinkModule modules/ActivityTrackerModule modules/DiscordAlertsModule modules/NewChunksModule modules/BaseOutlineModule modules/HitMarkerModule modules/TrailsModule modules/PlayerArrowsModule modules/LootTrackerModule"
swap() { python3 -c "
import sys,os
a,b=sys.argv[1].encode(),sys.argv[2].encode()
for root,_,fs in os.walk(sys.argv[3]):
  for f in fs:
    if f.endswith('.class'):
      p=os.path.join(root,f); d=open(p,'rb').read(); n=d.replace(a,b)
      if n!=d: open(p,'wb').write(n)
" "$1" "$2" "$3"; }
rm -rf b; mkdir -p b
# standalone client
mkdir -p b/cc/full b/cc/src/modules b/cc/cls; (cd b/cc/full && unzip -q "$OUT/Caesar Client 1.5.8.jar")
for f in $FILES; do sed 's/net\.anubis\.client\./net.caesar.client./g' $A/advanced/src/net/caesar/addon/advanced/$f.java > b/cc/src/$f.java; done
javac --release 21 -nowarn -proc:none -encoding UTF-8 -cp "b/cc/full:$CP" -d b/cc/cls $(for f in $FILES; do echo b/cc/src/$f.java; done)
cp -r b/cc/cls/. b/cc/full/; sed -i "s/\"version\": \"1.5.8+mc1.21.11\"/\"version\": \"$CV+mc1.21.11\"/" b/cc/full/fabric.mod.json
J="$OUT/Caesar Client $CV.jar"; rm -f "$J"; (cd b/cc/full && zip -qrX -D "$J" META-INF/MANIFEST.MF . -x 'META-INF/MANIFEST.MF')
# addons
for a in advanced classic; do
  P=$A/$a/src/net/caesar/addon/$a; mkdir -p b/$a/jar b/$a/cp b/$a/src/modules b/$a/cls
  (cd b/$a/jar && unzip -q "$OUT/Caesar-Addon-${a^}-1.6.7.jar")
  cp -r b/$a/jar/net b/$a/cp/; swap net/anubis/client net/caesar/client b/$a/cp
  for f in $FILES; do sed 's/net\.anubis\.client\./net.caesar.client./g' $P/$f.java > b/$a/src/$f.java; done
  javac --release 21 -nowarn -proc:none -encoding UTF-8 -cp "b/$a/cp:b/cc/full:$CP" -d b/$a/cls $(for f in $FILES; do echo b/$a/src/$f.java; done)
  swap net/caesar/client net/anubis/client b/$a/cls
  cp -r b/$a/cls/. b/$a/jar/; sed -i "s/\"version\": \"1.6.7\"/\"version\": \"$AV\"/" b/$a/jar/fabric.mod.json
  J="$OUT/Caesar-Addon-${a^}-$AV.jar"; rm -f "$J"; (cd b/$a/jar && zip -qrX -D "$J" META-INF/MANIFEST.MF . -x 'META-INF/MANIFEST.MF')
done
ls -la "$OUT/Caesar Client $CV.jar" $OUT/Caesar-Addon-*-$AV.jar
# mobile
rm -rf b/mob; mkdir -p b/mob; (cd b/mob && unzip -q "$OUT/Caesar Client 1.5.8 Mobile.jar"); cp -r b/cc/cls/. b/mob/
sed -i "s/\"version\": \"1.5.8+mc1.21.11\"/\"version\": \"$CV+mc1.21.11\"/" b/mob/fabric.mod.json
# Android keys: record key callbacks and poll through CaesarKeys (lost when the Android parts were grafted onto Anubis 1.0)
ASMCP=/opt/gradle-8.14.3/lib/asm-9.7.1.jar:/opt/gradle-8.14.3/lib/asm-tree-9.7.1.jar
mkdir -p b/mobtool && javac -nowarn -cp $ASMCP -d b/mobtool /mnt/project-files/caesar/build/anubis-1.0/tools/MobKeys.java && java -cp b/mobtool:$ASMCP MobKeys b/mob
J="$OUT/Caesar Client $CV Mobile.jar"; rm -f "$J"; (cd b/mob && zip -9 -qrX -D "$J" META-INF/MANIFEST.MF . -x 'META-INF/MANIFEST.MF'); ls -la "$J"
