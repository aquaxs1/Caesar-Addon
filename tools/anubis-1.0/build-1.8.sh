#!/bin/bash
# Adds the "Show Reasons" option (FlagReasons, card hosted by DiscordLinkModule) and the Activity Tracker reveal/tunnel filter
# to addons 1.6.7 -> $AV and Caesar Client 1.5.8 -> $CV (+ Mobile). MC classpath: /mnt/user-data/uploads/Testserver (staged from
# C:\Testserver on Sebi's PC) if present, else the stubs in /tmp/w/stubcls.
# Compiles in the net.caesar.client namespace against the Caesar Client jar + small MC stubs (/tmp/w/stubcls,
# see memory caesar-flag-info), then byte-swaps net/caesar/client -> net/anubis/client for the addons.
set -e; export JAVA_TOOL_OPTIONS=; W=/tmp/w; cd $W
A=/mnt/project-files/caesar/build/anubis-1.0/addon-src; OUT=/mnt/project-files/caesar/build
AV=2.0.0; CV=2.0.0
T=/mnt/user-data/uploads/Testserver
if [ -f $T/minecraft/client-intermediary.jar ]; then CP="$(ls $T/minecraft/*.jar $T/libraries/*.jar | tr '\n' ':')$W/lib/imgui-java-binding-1.90.0.jar"; else CP="$W/stubcls:$W/tools/fastutil.jar:$W/lib/imgui-java-binding-1.90.0.jar"; fi
FILES="CaesarModules modules/FlagReasons modules/FindLog modules/DiscordLinkModule modules/ActivityTrackerModule modules/DiscordAlertsModule modules/NewChunksModule modules/BaseOutlineModule modules/HitMarkerModule modules/TrailsModule modules/PlayerArrowsModule modules/LootTrackerModule modules/Shapes modules/KillEffectModule modules/HitBubblesModule modules/SonarModule modules/ChamsModule modules/KeystrokesModule modules/SmoothHotbarModule modules/PetModule modules/SatelliteModule modules/AmbientParticlesModule modules/FireworkEspModule modules/AfkSellModule PanelView modules/CaesarPanelModule modules/Webhook modules/AutoOrderFillModule modules/AfkGuardModule modules/EarningsModule"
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
# ClickGUI keybind fix (KeyClear + KeyScan): Backspace/Delete clear, left mouse is not captured, a second tap on the bind chip clears
ASMCP=/opt/gradle-8.14.3/lib/asm-9.7.1.jar:/opt/gradle-8.14.3/lib/asm-tree-9.7.1.jar
TL=/mnt/project-files/caesar/build/anubis-1.0/tools
MIXIN=/mnt/project-files/caesar/testserver/libraries/sponge-mixin-0.17.2+mixin.0.8.7.jar
mkdir -p b/ktool && javac -nowarn -cp $ASMCP -d b/ktool $TL/KeyClear.java $TL/PanelHook.java
keyscan() { mkdir -p b/ks/$1; sed "s/^package PKG;/package $1;/" $TL/keyscan/KeyScan.java > b/ks/$1/KeyScan.java; javac --release 21 -nowarn -d "$2" b/ks/$1/KeyScan.java; }
keyclear() { java -cp b/ktool:$ASMCP KeyClear "$@"; }
panelhook() { java -cp b/ktool:$ASMCP PanelHook "$@"; }
# standalone client
mkdir -p b/cc/full b/cc/src/modules b/cc/cls; (cd b/cc/full && unzip -q "$OUT/Caesar Client 1.5.8.jar")
for f in $FILES; do sed 's/net\.anubis\.client\./net.caesar.client./g' $A/advanced/src/net/caesar/addon/advanced/$f.java > b/cc/src/$f.java; done
javac --release 21 -nowarn -proc:none -encoding UTF-8 -cp "b/cc/full:$CP" -d b/cc/cls $(for f in $FILES; do echo b/cc/src/$f.java; done)
cp -r b/cc/cls/. b/cc/full/
keyscan net.caesar.client.gui b/cc/full; keyclear b/cc/full/net/caesar/client/gui/ClickGuiRenderer.class net/caesar/client net/caesar/client/gui/KeyScan
panelhook b/cc/full/net/caesar/client/gui/ClickGuiRenderer.class net/caesar/client net/caesar/addon/advanced/PanelView
sed -i "s/\"version\": \"1.5.8+mc1.21.11\"/\"version\": \"$CV+mc1.21.11\"/" b/cc/full/fabric.mod.json
J="$OUT/Caesar Client $CV.jar"; rm -f "$J"; (cd b/cc/full && zip -qrX -D "$J" META-INF/MANIFEST.MF . -x 'META-INF/MANIFEST.MF')
# addons
for a in advanced classic; do
  P=$A/$a/src/net/caesar/addon/$a; mkdir -p b/$a/jar b/$a/cp b/$a/src/modules b/$a/cls
  (cd b/$a/jar && unzip -q "$OUT/Caesar-Addon-${a^}-1.6.7.jar")
  cp -r b/$a/jar/net b/$a/cp/; swap net/anubis/client net/caesar/client b/$a/cp
  for f in $FILES; do sed 's/net\.anubis\.client\./net.caesar.client./g' $P/$f.java > b/$a/src/$f.java; done
  javac --release 21 -nowarn -proc:none -encoding UTF-8 -cp "b/$a/cp:b/cc/full:$CP" -d b/$a/cls $(for f in $FILES; do echo b/$a/src/$f.java; done)
  if [ $a = classic ]; then
    for mx in ClickGuiKeyMixin ClickGuiPanelMixin; do sed 's/net\.anubis\.client\./net.caesar.client./g' $P/mixin/$mx.java > b/$a/src/$mx.java; done
    javac --release 21 -nowarn -proc:none -encoding UTF-8 -cp "b/$a/cls:b/$a/cp:b/cc/full:$CP:$MIXIN" -d b/$a/cls b/$a/src/ClickGuiKeyMixin.java b/$a/src/ClickGuiPanelMixin.java
    python3 -c "
import json,sys; p=sys.argv[1]; j=json.load(open(p))
[j['client'].insert(1,m) for m in ('ClickGuiKeyMixin','ClickGuiPanelMixin') if m not in j['client']]
json.dump(j,open(p,'w'),indent=2)" b/$a/jar/caesar-classic.mixins.json
  else
    keyscan net.caesar.addon.advanced b/$a/jar
    keyclear b/$a/jar/caesar_advanced_swap/net/anubis/client/gui/ClickGuiRenderer.bin net/anubis/client net/caesar/addon/advanced/KeyScan
    panelhook b/$a/jar/caesar_advanced_swap/net/anubis/client/gui/ClickGuiRenderer.bin net/anubis/client net/caesar/addon/advanced/PanelView
  fi
  swap net/caesar/client net/anubis/client b/$a/cls
  cp -r b/$a/cls/. b/$a/jar/; sed -i "s/\"version\": \"1.6.7\"/\"version\": \"$AV\"/" b/$a/jar/fabric.mod.json
  J="$OUT/Caesar-Addon-${a^}-$AV.jar"; rm -f "$J"; (cd b/$a/jar && zip -qrX -D "$J" META-INF/MANIFEST.MF . -x 'META-INF/MANIFEST.MF')
done
ls -la "$OUT/Caesar Client $CV.jar" $OUT/Caesar-Addon-*-$AV.jar
# mobile
rm -rf b/mob; mkdir -p b/mob; (cd b/mob && unzip -q "$OUT/Caesar Client 1.5.8 Mobile.jar"); cp -r b/cc/cls/. b/mob/
keyscan net.caesar.client.gui b/mob; keyclear b/mob/net/caesar/client/gui/ClickGuiRenderer.class net/caesar/client net/caesar/client/gui/KeyScan
panelhook b/mob/net/caesar/client/gui/ClickGuiRenderer.class net/caesar/client net/caesar/addon/advanced/PanelView
sed -i "s/\"version\": \"1.5.8+mc1.21.11\"/\"version\": \"$CV+mc1.21.11\"/" b/mob/fabric.mod.json
# Android keys: record key callbacks and poll through CaesarKeys (lost when the Android parts were grafted onto Anubis 1.0)
mkdir -p b/mobtool && javac -nowarn -cp $ASMCP -d b/mobtool /mnt/project-files/caesar/build/anubis-1.0/tools/MobKeys.java && java -cp b/mobtool:$ASMCP MobKeys b/mob
J="$OUT/Caesar Client $CV Mobile.jar"; rm -f "$J"; (cd b/mob && zip -9 -qrX -D "$J" META-INF/MANIFEST.MF . -x 'META-INF/MANIFEST.MF'); ls -la "$J"
