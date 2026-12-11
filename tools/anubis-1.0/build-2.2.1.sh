#!/bin/bash
# Caesar 2.2.1: visuals taken over from SoberClient by Violet (GPL-3.0): Font Changer, Anticheat Status, Custom Totems,
# Freelook Animations, Menu Animations, Wings & Crown, Capes, Jelly Blocks. SoberClient is added to the credits.
#
# Same method as build-2.2.sh: starts from the 2.1.9 jars (they carry all client patches: KeyClear/KeyScan/PanelHook,
# ProfileFix, Discord link fix, and MobKeys in Mobile), recompiles the module list FILES and adds the mixins and assets.
# The 2.2.0 jars that were shared as source were built on the old 1.5.6 client and miss those patches, so only their
# seed engine classes (net/caesar/addon/<a>/seed, incl. the Nether DebrisEngine) are taken from them.
# The DonutSMP seed comes from a private file outside the repo ($SEEDFILE); the public source only has a placeholder.
#
# Needs: Minecraft 1.21.11 in intermediary names + its libraries ($MC, made by mc-classpath.sh), the 2.1.9 jars,
# the 2.2.0 jars (seed classes), sponge-mixin + mixinextras, ASM (for CreditsFix).
set -e; export JAVA_TOOL_OPTIONS=
TL=$(cd "$(dirname "$0")" && pwd); REPO=$(cd "$TL/../.." && pwd)
W=${W:-/tmp/w/b221}; MC=${MC:-/tmp/w/mc}
OUT=${OUT:-/mnt/project-files/caesar/build}
V=${V:-2.2.1}
IN=${IN:-$OUT}
PREV_CLIENT=${PREV_CLIENT:-$IN/Caesar Client 2.1.9.jar}
PREV_MOBILE=${PREV_MOBILE:-$IN/Caesar Client 2.1.9 Mobile.jar}
PREV_ADV=${PREV_ADV:-$IN/Caesar-Addon-Advanced-2.1.9.jar}
PREV_CLS=${PREV_CLS:-$IN/Caesar-Addon-Classic-2.1.9.jar}
SEED_CLIENT=${SEED_CLIENT:-$IN/Caesar Client 2.2.0.jar}
SEED_ADV=${SEED_ADV:-$IN/Caesar-Addon-Advanced-2.2.0.jar}
SEED_CLS=${SEED_CLS:-$IN/Caesar-Addon-Classic-2.2.0.jar}
SEEDFILE=${SEEDFILE:-/mnt/project-files/caesar/private/donut-seed.txt}
DONUT=$(tr -dc '0-9-' < "$SEEDFILE" 2>/dev/null || true)
LIBS=${LIBS:-/mnt/project-files/caesar/testserver/libraries}
MIXIN="$LIBS/sponge-mixin-0.17.2+mixin.0.8.7.jar:$LIBS/mixinextras-common-0.5.0-beta.4.jar"
ASM=$(ls /opt/gradle-*/lib/asm-9.7.1.jar | head -1); ASM="$ASM:${ASM%asm-9.7.1.jar}asm-tree-9.7.1.jar"
RES=$REPO/addons/resources-2.2.1
CREDIT="SoberClient by Violet"
# build-2.2.sh list + the 2.2.1 modules
FILES="CaesarModules modules/SniperAutoPrice modules/ItemPickerAll modules/CaesarPanelModule modules/HiddenMenus modules/FindLog modules/BaseFinderModule modules/AhPriceHistoryModule modules/Ah modules/Macro modules/Menus modules/BoneDropperModule modules/QuickHomeModule modules/RtpHuntModule modules/AhWatchlistModule modules/AuctionFlipperModule modules/SkyPainter modules/CustomSkyModule modules/RealisticWaterModule modules/BlinkModule modules/BackTrackModule modules/SilentAimModule modules/ReachModule modules/GrimGlideModule modules/ModHiderModule modules/HideStreamModule modules/AntiEspBypassModule modules/FakeRolesModule modules/AutoCartModule modules/NetheriteSeedFinderModule"
FILES="$FILES modules/GameFontModule modules/AnticheatStatusModule modules/CustomTotemsModule modules/JellyBlocksModule modules/WingsCrownModule modules/CapesModule modules/CapeTexture modules/AccessoryMesh modules/AccessoryLayer modules/FreelookAnimModule modules/MenuAnimationModule"
MIXINS="HiddenMenuMixin AhSniperAutoPriceMixin ItemPickerAllMixin StringListLimitMixin CustomSkyMixin CustomSkyFogMixin RealisticWaterRendererMixin RealisticWaterBiomeMixin RealisticWaterFogMixin ReachMixin FakeRolesNameMixin FakeRolesTabMixin"
MIXINS="$MIXINS GameFontMixin TotemModelMixin AccessoryLayerMixin FreelookAnimMixin FreelookScrollMixin MenuAnimationMixin"

rm -rf "$W"; mkdir -p "$W"; cd "$W"
MCCP="$MC/client-intermediary.jar:$(ls $MC/lib/*.jar | tr '\n' ':')$MC/fabric-loader-0.18.2.jar"
mkdir -p nested && (cd nested && unzip -q -o "$PREV_CLIENT" 'META-INF/jars/*')
NESTED=$(ls nested/META-INF/jars/*.jar | sed "s#^#$W/#" | tr '\n' ':')
CP="$MCCP:$NESTED$MIXIN"

swap() { python3 -c "
import sys,os
a,b=sys.argv[1].encode(),sys.argv[2].encode()
for root,_,fs in os.walk(sys.argv[3]):
  for f in fs:
    if f.endswith('.class') or f.endswith('.bin'):
      p=os.path.join(root,f); d=open(p,'rb').read(); n=d.replace(a,b)
      if n!=d: open(p,'wb').write(n)
" "$1" "$2" "$3"; }
mixjson() { python3 -c "
import json,sys; p=sys.argv[1]; j=json.load(open(p))
for m in sys.argv[2:]:
  if m not in j['client']: j['client'].append(m)
json.dump(j,open(p,'w'),indent=2)" "$@"; }
sources() { # $1 = addon name (advanced/classic), $2 = target dir; anubis names -> caesar names for compiling
  local P=$REPO/addons/$1/src/net/caesar/addon/$1
  mkdir -p $2/modules $2/mixin
  for f in $FILES; do sed -e 's/net\.anubis\.client\./net.caesar.client./g' -e "s/@DONUT_SEED@/$DONUT/" $P/$f.java > $2/$f.java; done
  for m in $MIXINS; do sed 's/net\.anubis\.client\./net.caesar.client./g' $P/mixin/$m.java > $2/mixin/$m.java; done
}
resources() { cp -r $RES/assets/. $1/assets/; cp $RES/FONT-LICENSES.txt $RES/NOTICE-SoberClient.md $1/; }
credits() { mkdir -p cf; [ -f cf/CreditsFix.class ] || javac -nowarn -cp "$ASM" -d cf $TL/CreditsFix.java
  for f in "$@"; do [ -f "$f" ] && java -cp "cf:$ASM" CreditsFix "$f" "$CREDIT"; done; }
jarup() { rm -f "$2"; (cd "$1" && zip ${3:-} -qrX -D "$2" META-INF/MANIFEST.MF . -x 'META-INF/MANIFEST.MF'); }

# standalone client
mkdir -p cc/full cc/cls; (cd cc/full && unzip -q "$PREV_CLIENT" && unzip -oq "$SEED_CLIENT" 'net/caesar/addon/advanced/seed/*')
sources advanced cc/src
javac --release 21 -nowarn -proc:none -encoding UTF-8 -cp "cc/full:$CP" -d cc/cls $(find cc/src -name '*.java')
cp -r cc/cls/. cc/full/; resources cc/full
mixjson cc/full/caesar-modules.mixins.json $MIXINS
credits cc/full/net/caesar/client/gui/mainmenu/CreditsPopup.class
sed -i -E "s/\"version\": \"[0-9.]+\+mc1.21.11\"/\"version\": \"$V+mc1.21.11\"/" cc/full/fabric.mod.json
jarup cc/full "$OUT/Caesar Client $V.jar"

# mobile
# (MobKeys is already in the Mobile jar; none of the recompiled classes is one it patches)
mkdir -p mob; (cd mob && unzip -q "$PREV_MOBILE" && unzip -oq "$SEED_CLIENT" 'net/caesar/addon/advanced/seed/*')
cp -r cc/cls/. mob/; resources mob
mixjson mob/caesar-modules.mixins.json $MIXINS
credits mob/net/caesar/client/gui/mainmenu/CreditsPopup.class
sed -i -E "s/\"version\": \"[0-9.]+\+mc1.21.11\"/\"version\": \"$V+mc1.21.11\"/" mob/fabric.mod.json
jarup mob "$OUT/Caesar Client $V Mobile.jar" -9

# addons (run on Anubis: compiled against the caesar names, then swapped back to net/anubis/client)
for a in advanced classic; do
  PREV=$PREV_ADV; [ $a = classic ] && PREV=$PREV_CLS
  SEEDJ=$SEED_ADV; [ $a = classic ] && SEEDJ=$SEED_CLS
  mkdir -p $a/jar $a/cp $a/cls; (cd $a/jar && unzip -q "$PREV" && unzip -oq "$SEEDJ" "net/caesar/addon/$a/seed/*")
  cp -r $a/jar/net $a/cp/; swap net/anubis/client net/caesar/client $a/cp
  sources $a $a/src
  javac --release 21 -nowarn -proc:none -encoding UTF-8 -cp "$a/cp:cc/full:$CP" -d $a/cls $(find $a/src -name '*.java')
  swap net/caesar/client net/anubis/client $a/cls
  cp -r $a/cls/. $a/jar/; mkdir -p $a/jar/assets; resources $a/jar
  mixjson $a/jar/caesar-$a.mixins.json $MIXINS
  credits $(find $a/jar -name 'CreditsPopup.bin' -o -name 'CreditsPopup.class')
  sed -i -E "s/\"version\": \"[0-9.]+\"/\"version\": \"$V\"/" $a/jar/fabric.mod.json
  jarup $a/jar "$OUT/Caesar-Addon-${a^}-$V.jar"
done
ls -la "$OUT/Caesar Client $V.jar" "$OUT/Caesar Client $V Mobile.jar" $OUT/Caesar-Addon-*-$V.jar
