#!/bin/bash
# Caesar 2.2.0: Blink, BackTrack, SilentAim, Reach (+ReachMixin), Grim Glide, Auto Cart, Anti-ESP Bypass, Fake Roles
# (+FakeRolesNameMixin/FakeRolesTabMixin), Mod Hider, Hide Stream. Starts from the 2.1.6 jars (PREV).
# Everything else in this header describes the 2.1.x build this script was copied from.
# Caesar 2.1.x: new modules (Bone Dropper, Quick Home, RTP Base Hunt, AH Watchlist, Auction Flipper, Realistic Water,
# Custom Sky), Base Finder upgrades (rotated deepslate, geode diff, World Seed checks) and new mixins.
# 2.1.1: AV=2.1.1 CV=2.1.1 PREV=2.1.0 (fixes: Caesar Panel click, Flipper listings/All Items, background AH look-ups,
# DonutSMP seed button, RTP Base Hunt uses the find list, Base Finder keeps far marks).
# The DonutSMP seed comes from a private file outside the repo ($SEEDFILE); the public source only has a placeholder.
# Starts from the PREV jars, which already carry the ClickGUI KeyClear/KeyScan/PanelHook patches and (Mobile) MobKeys,
# so none of those are applied again. Classes that MobKeys patched (ShulkerPreviewModule) are not recompiled.
# Seed engine: run tools/seed/build-seed.sh first (output in $SEED, default /tmp/w/seedbuild).
# MC classpath: /mnt/user-data/uploads/Testserver (staged from C:\Testserver on Sebi's PC).
set -e; export JAVA_TOOL_OPTIONS=; W=/tmp/w; cd $W
A=/mnt/project-files/caesar/build/anubis-1.0/addon-src; OUT=/mnt/project-files/caesar/build
AV=${AV:-2.2.0}; CV=${CV:-2.2.0}; PREV=${PREV:-2.1.6}
SEEDFILE=${SEEDFILE:-/mnt/project-files/caesar/private/donut-seed.txt}
DONUT=$(tr -dc '0-9-' < "$SEEDFILE" 2>/dev/null || true)
SEED=${SEED:-/tmp/w/seedbuild}
T=/mnt/user-data/uploads/Testserver
CP="$(ls $T/minecraft/*.jar $T/libraries/*.jar | tr '\n' ':')$W/lib/imgui-java-binding-1.90.0.jar"
MIXIN=/mnt/project-files/caesar/testserver/libraries/sponge-mixin-0.17.2+mixin.0.8.7.jar
MIXEX=/mnt/project-files/caesar/testserver/libraries/mixinextras-common-0.5.0-beta.4.jar
# 2.1.6: ProfileFix puts back the Anubis words the rebrand replaced in the share-code reader (Anubis CP1 codes open again).
ASM=$(ls /opt/gradle-*/lib/asm-9.7.1.jar | head -1); ASM="$ASM:${ASM%asm-9.7.1.jar}asm-tree-9.7.1.jar"
profilefix() { mkdir -p b/pf; javac -nowarn -cp "$ASM" -d b/pf /mnt/project-files/caesar/build/anubis-1.0/tools/ProfileFix.java && java -cp "b/pf:$ASM" ProfileFix "$1"; }
FILES="CaesarModules modules/SniperAutoPrice modules/ItemPickerAll modules/CaesarPanelModule modules/HiddenMenus modules/FindLog modules/BaseFinderModule modules/AhPriceHistoryModule modules/Ah modules/Macro modules/Menus modules/BoneDropperModule modules/QuickHomeModule modules/RtpHuntModule modules/AhWatchlistModule modules/AuctionFlipperModule modules/SkyPainter modules/CustomSkyModule modules/RealisticWaterModule modules/BlinkModule modules/BackTrackModule modules/SilentAimModule modules/ReachModule modules/GrimGlideModule modules/ModHiderModule modules/HideStreamModule modules/AntiEspBypassModule modules/FakeRolesModule modules/AutoCartModule modules/NetheriteSeedFinderModule"
MIXINS="HiddenMenuMixin AhSniperAutoPriceMixin ItemPickerAllMixin StringListLimitMixin CustomSkyMixin CustomSkyFogMixin RealisticWaterRendererMixin RealisticWaterBiomeMixin RealisticWaterFogMixin ReachMixin FakeRolesNameMixin FakeRolesTabMixin"
for s in seed-advanced seed-classic; do [ -s $SEED/$s.jar ] || { echo "missing $SEED/$s.jar (run tools/seed/build-seed.sh)"; exit 1; }; done
swap() { python3 -c "
import sys,os
a,b=sys.argv[1].encode(),sys.argv[2].encode()
for root,_,fs in os.walk(sys.argv[3]):
  for f in fs:
    if f.endswith('.class'):
      p=os.path.join(root,f); d=open(p,'rb').read(); n=d.replace(a,b)
      if n!=d: open(p,'wb').write(n)
" "$1" "$2" "$3"; }
mixjson() { python3 -c "
import json,sys; p=sys.argv[1]; j=json.load(open(p))
for m in sys.argv[2:]:
  if m not in j['client']: j['client'].append(m)
json.dump(j,open(p,'w'),indent=2)" "$@"; }
sources() { # $1 = source package dir, $2 = target src dir
  mkdir -p $2/modules $2/mixin
  for f in $FILES; do sed -e 's/net\.anubis\.client\./net.caesar.client./g' -e "s/@DONUT_SEED@/$DONUT/" $1/$f.java > $2/$f.java; done
  for m in $MIXINS; do sed 's/net\.anubis\.client\./net.caesar.client./g' $1/mixin/$m.java > $2/mixin/$m.java; done
}
jarup() { rm -f "$2"; (cd "$1" && zip ${3:-} -qrX -D "$2" META-INF/MANIFEST.MF . -x 'META-INF/MANIFEST.MF'); }
rm -rf b; mkdir -p b
# standalone client
mkdir -p b/cc/full b/cc/cls; (cd b/cc/full && unzip -q "$OUT/Caesar Client $PREV.jar")
sources $A/advanced/src/net/caesar/addon/advanced b/cc/src
javac --release 21 -nowarn -proc:none -encoding UTF-8 -cp "b/cc/full:$SEED/seed-advanced.jar:$CP:$MIXIN:$MIXEX" -d b/cc/cls $(find b/cc/src -name '*.java')
cp -r b/cc/cls/. b/cc/full/; (cd b/cc/full && unzip -oq $SEED/seed-advanced.jar 'net/*')
mixjson b/cc/full/caesar-modules.mixins.json $MIXINS
profilefix b/cc/full
sed -i "s/\"version\": \"$PREV+mc1.21.11\"/\"version\": \"$CV+mc1.21.11\"/" b/cc/full/fabric.mod.json
jarup b/cc/full "$OUT/Caesar Client $CV.jar"
# addons
for a in advanced classic; do
  P=$A/$a/src/net/caesar/addon/$a; mkdir -p b/$a/jar b/$a/cp b/$a/cls
  (cd b/$a/jar && unzip -q "$OUT/Caesar-Addon-${a^}-$PREV.jar")
  cp -r b/$a/jar/net b/$a/cp/; swap net/anubis/client net/caesar/client b/$a/cp
  sources $P b/$a/src
  javac --release 21 -nowarn -proc:none -encoding UTF-8 -cp "b/$a/cp:$SEED/seed-$a.jar:b/cc/full:$CP:$MIXIN:$MIXEX" -d b/$a/cls $(find b/$a/src -name '*.java')
  swap net/caesar/client net/anubis/client b/$a/cls
  cp -r b/$a/cls/. b/$a/jar/; (cd b/$a/jar && unzip -oq $SEED/seed-$a.jar 'net/*')
  mixjson b/$a/jar/caesar-$a.mixins.json $MIXINS
  sed -i "s/\"version\": \"$PREV\"/\"version\": \"$AV\"/" b/$a/jar/fabric.mod.json
  jarup b/$a/jar "$OUT/Caesar-Addon-${a^}-$AV.jar"
done
# mobile (MobKeys is already in the 2.0.0 Mobile jar; none of the recompiled classes is one it patches)
rm -rf b/mob; mkdir -p b/mob; (cd b/mob && unzip -q "$OUT/Caesar Client $PREV Mobile.jar"); cp -r b/cc/cls/. b/mob/
(cd b/mob && unzip -oq $SEED/seed-advanced.jar 'net/*')
mixjson b/mob/caesar-modules.mixins.json $MIXINS
profilefix b/mob
sed -i "s/\"version\": \"$PREV+mc1.21.11\"/\"version\": \"$CV+mc1.21.11\"/" b/mob/fabric.mod.json
jarup b/mob "$OUT/Caesar Client $CV Mobile.jar" -9
ls -la "$OUT/Caesar Client $CV.jar" "$OUT/Caesar Client $CV Mobile.jar" $OUT/Caesar-Addon-*-$AV.jar
