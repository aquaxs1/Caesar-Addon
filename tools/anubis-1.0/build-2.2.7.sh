#!/bin/bash
# Caesar 2.2.7: starts from the 2.2.6 jars and recompiles the addon sources on top. New: Liquid Glass menu and title
# screen, live backgrounds, click effects, glass HUD widgets, a new browser.
# Usage and inputs as build-2.2.2.sh; extra credits are listed in CREDITS (one per line).
set -e; export JAVA_TOOL_OPTIONS=
TL=$(cd "$(dirname "$0")" && pwd); REPO=$(cd "$TL/../.." && pwd)
W=${W:-/tmp/w/b227}; MC=${MC:-/tmp/w/mc}
OUT=${OUT:-/mnt/project-files/caesar/build}
V=${V:-2.2.7}
IN=${IN:-$OUT}
PREV_CLIENT=${PREV_CLIENT:-$IN/Caesar Client 2.2.6.jar}
PREV_MOBILE=${PREV_MOBILE:-$IN/Caesar Client 2.2.6 Mobile.jar}
PREV_ADV=${PREV_ADV:-$IN/Caesar-Addon-Advanced-2.2.6.jar}
PREV_CLS=${PREV_CLS:-$IN/Caesar-Addon-Classic-2.2.6.jar}
SEED_CLIENT=${SEED_CLIENT:-$IN/Caesar Client 2.2.6.jar}
SEED_ADV=${SEED_ADV:-$IN/Caesar-Addon-Advanced-2.2.6.jar}
SEED_CLS=${SEED_CLS:-$IN/Caesar-Addon-Classic-2.2.6.jar}
SEEDFILE=${SEEDFILE:-/mnt/project-files/caesar/private/donut-seed.txt}
DONUT=$(tr -dc '0-9-' < "$SEEDFILE" 2>/dev/null || true)
LIBS=${LIBS:-/mnt/project-files/caesar/testserver/libraries}
ANUBIS=${ANUBIS:-/mnt/project-files/caesar/testtools/anubis-1.0.jar}
MIXIN="$LIBS/sponge-mixin-0.17.2+mixin.0.8.7.jar:$LIBS/mixinextras-common-0.5.0-beta.4.jar"
ASM=$(ls /opt/gradle-*/lib/asm-9.7.1.jar | head -1); ASM="$ASM:${ASM%asm-9.7.1.jar}asm-tree-9.7.1.jar"
RES=$REPO/addons/resources-2.2.1
RES2=$REPO/addons/resources-2.2.2
RES3=$REPO/addons/resources-2.2.4
RES4=$REPO/addons/resources-2.2.7
CREDITS=${CREDITS:-"Lyrics Cord by polishtraps85
MCEF Modern by DimasKama
Robot model by Quaternius (CC0)
Aiko model by pixiv Inc. (VRM Public License)
Title screens Snowy Forest, Vanilla Plus, Sakura Home, Island: SoberClient by Violet
Smooth Sober menu, menu sounds and animated skies: SoberClient by Violet, yepestein build (GPL-3.0)
Christmas house: Building in Christmas by Kayozz (CC-BY-4.0)"}
# build-2.2.sh list + the 2.2.2 modules
FILES="CaesarModules modules/SniperAutoPrice modules/ItemPickerAll modules/CaesarPanelModule modules/HiddenMenus modules/FindLog modules/BaseFinderModule modules/AhPriceHistoryModule modules/Ah modules/Macro modules/Menus modules/BoneDropperModule modules/QuickHomeModule modules/RtpHuntModule modules/AhWatchlistModule modules/AuctionFlipperModule modules/SkyPainter modules/CustomSkyModule modules/RealisticWaterModule modules/BlinkModule modules/BackTrackModule modules/SilentAimModule modules/ReachModule modules/GrimGlideModule modules/ModHiderModule modules/HideStreamModule modules/AntiEspBypassModule modules/FakeRolesModule modules/AutoCartModule modules/NetheriteSeedFinderModule"
FILES="$FILES modules/GameFontModule modules/AnticheatStatusModule modules/CustomTotemsModule modules/JellyBlocksModule modules/WingsCrownModule modules/CapesModule modules/CapeTexture modules/AccessoryMesh modules/AccessoryLayer modules/FreelookAnim modules/MenuAnimationModule modules/GuiStyleModule modules/GuiStyles modules/SettingPreviews modules/PerformanceModeModule modules/PerformanceTitleButton modules/AutoMineModule modules/AreaMinerExtras modules/EmotesModule modules/BrowserModule modules/BrowserScreen modules/SettingsTab PanelView modules/FireworkEspModule modules/BundledCharacters modules/GuiCalls modules/BetterSusSettle modules/TitleScreenModule modules/TitleScreens modules/TitleKit modules/TitleSober modules/TitleLarp modules/TitlePalette modules/TitleBackdrop modules/TitleWidgets modules/TitleBackgrounds modules/CaesarCapeLayer modules/FreecamAnim modules/LarpSchematic modules/LarpBaseModule modules/LiquidGlassModule modules/GlassLook"
FILES="$FILES modules/SoftUi modules/SoftFonts modules/SoftRows modules/FrostGlass modules/SoberPanel modules/ClarityPanel modules/WheelPanel modules/SkyShaders modules/SwordSkinsModule modules/SettingOrder modules/SoftSkin modules/DugTerrain modules/DigDown modules/BaseOutlineModule modules/FlagReasons modules/SoundFinderModule modules/TunnelMap modules/TunnelPath modules/TunnelTrace modules/TunnelWalk modules/NaturalAim modules/AttackHold modules/AutoTunnelModule modules/AutosaveConfigModule modules/HeldItemLeak modules/LightFinderModule modules/LampScan modules/RadarStates modules/ChunkPrint modules/GrowthClock modules/GroundMap modules/ShaftMap modules/HiddenMap modules/Markers modules/RadarField modules/IdClock modules/RadarCore modules/BaseRadarModule modules/RadarRecorder modules/HiddenGround modules/PingLevel modules/ActivityTrackerModule modules/DiscordAlertsModule"
FILES="$FILES modules/Glass modules/Spring modules/OwnStaff modules/ModuleIcons modules/ClickFx modules/LiquidDock modules/LiquidPanel modules/LiquidWidgets modules/HudGlass modules/ClickEffectsModule modules/GlKeep modules/LiveScenes modules/TitleLiquid modules/LastWorld modules/ScenePicker modules/BrowserStore modules/BrowserEngine modules/BrowserPage modules/BrowserHost modules/BrowserUi modules/BrowserField modules/BrowserBar modules/BrowserHome modules/BrowserPanels modules/BrowserPrefs modules/BrowserChat"
MIXINS="HiddenMenuMixin AhSniperAutoPriceMixin ItemPickerAllMixin StringListLimitMixin CustomSkyMixin CustomSkyFogMixin RealisticWaterRendererMixin RealisticWaterBiomeMixin RealisticWaterFogMixin ReachMixin FakeRolesNameMixin FakeRolesTabMixin"
MIXINS="$MIXINS GameFontMixin TotemModelMixin AccessoryLayerMixin FreelookAnimMixin FreelookScrollMixin MenuAnimationMixin GuiStyleMixin SettingPreviewMixin PerformanceModeMixin PerformanceTitleMixin EmotePoseMixin ChatCaptureMixin BrowserHudMixin HudTabMixin PerformanceDockMixin DisplayInvoker BlockDisplayInvoker JellyHideMixin CapeOnCharacterMixin BetterSusSettleMixin TitleScreenMixin TitleBackdropMixin HudRegionPreviewMixin CapeLayerMixin SoftFontMixin SoftEditorMixin ClearWorldMixin EmoteArmorMixin EmoteBodyMixin FreecamAnimMixin LarpBaseMixin LarpBaseWorldMixin LarpBaseChunkMixin LiquidGlassMixin ConfigProfilesMixin NoInvLeakSettingMixin NoInvLeakHandMixin NoInvLeakBodyMixin StreamOverlayMixin TracerLevelMixin ScannerPingMixin AttackHoldMixin"
MIXINS="$MIXINS BorderlessMixin StaffListMixin GlassHookMixin ImGuiFrameMixin LiquidWidgetsMixin HudGlassMixin HudMotionMixin TitleCardsMixin BrowserStartMixin"

rm -rf "$W"; mkdir -p "$W"; cd "$W"
MCCP="$MC/client-intermediary.jar:$(ls $MC/lib/*.jar | tr '\n' ':')$MC/fabric-loader-0.18.2.jar"
mkdir -p nested && (cd nested && unzip -q -o "$PREV_CLIENT" 'META-INF/jars/*')
NESTED=$(ls nested/META-INF/jars/*.jar | sed "s#^#$W/#" | tr '\n' ':')
# MCEF Modern (LGPL-2.1, by DimasKama): the in-game browser's Chromium library, nested into the standalone client only.
# Its "fabric-api" dependency is dropped (Caesar bundles the Fabric API modules it uses); see NOTICE-MCEF.md.
MCEF_URL=https://cdn.modrinth.com/data/YJFfu5pH/versions/NfheQM6w/mcef-modern-0.3.3%2Bmc1.21.11.jcef146.0.10.jar
MCEF_SHA1=b858ac0e6ca436a72018dfc061900db23e9645ec
MCEF_JAR=${MCEF_JAR:-/tmp/w/mcef-modern-0.3.3.jar}
[ -f "$MCEF_JAR" ] || curl -sL -o "$MCEF_JAR" "$MCEF_URL"
echo "$MCEF_SHA1  $MCEF_JAR" | sha1sum -c --quiet
mkdir -p mcef/x && (cd mcef/x && unzip -q -o "$MCEF_JAR")
python3 -c "
import json,sys; p=sys.argv[1]; j=json.load(open(p)); j['depends'].pop('fabric-api',None); json.dump(j,open(p,'w'),indent=2)" mcef/x/fabric.mod.json
(cd mcef/x && zip -qrX ../mcef-modern-0.3.3-caesar.jar .)
MCEFCP="$MCEF_JAR:$(ls mcef/x/META-INF/jars/*.jar | sed "s#^#$W/#" | tr '\n' ':')"
CP="$MCCP:$NESTED$MIXIN:$MCEFCP"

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
  for m in $MIXINS; do sed -e 's/net\.anubis\.client\./net.caesar.client./g' -e 's#net/anubis/client/#net/caesar/client/#g' $P/mixin/$m.java > $2/mixin/$m.java; done
}
chars() { mkdir -p $1/assets/caesar-addon/characters; cp $RES2/characters/*.glb $1/assets/caesar-addon/characters/; cp $RES2/NOTICE-Characters.md $1/; }
resources() { cp -r $RES/assets/. $1/assets/; cp $RES/FONT-LICENSES.txt $RES/NOTICE-SoberClient.md $1/
  cp -r $RES3/assets/. $1/assets/; cp -r $RES4/assets/. $1/assets/; for n in $RES3/NOTICE-*.md; do [ -f "$n" ] && cp "$n" $1/; done
  [ -d $RES2/assets ] && cp -r $RES2/assets/. $1/assets/; for n in $RES2/NOTICE-*.md; do [ -f "$n" ] && cp "$n" $1/; done; true; }
# old classes of everything that is compiled anew, so no inner class of an earlier version stays behind
stale() { find "$1" -name 'FreelookAnimModule*.class' -delete
  local p; p=$(dirname "$(find "$1" -name 'CaesarModules.class' | head -1)")
  for f in $FILES; do rm -f "$p/$f.class" "$p/$f"\$*.class; done; for m in $MIXINS; do rm -f "$p/mixin/$m.class" "$p/mixin/$m"\$*.class; done; }
credits() { mkdir -p cf; [ -f cf/CreditsFix.class ] || javac -nowarn -cp "$ASM" -d cf $TL/CreditsFix.java
  for f in "$@"; do [ -f "$f" ] || continue; while IFS= read -r c; do [ -n "$c" ] && java -cp "cf:$ASM" CreditsFix "$f" "$c"; done <<< "$CREDITS"; done; true; }
# Settings and Browser tabs in the menu dock (Caesar Client only; the Anubis addons keep the client's own dock)
tabs() { mkdir -p tf; [ -f tf/TabFix.class ] || javac -nowarn -cp "$ASM" -d tf $TL/TabFix.java
  java -cp "tf:$ASM" TabFix "$1/net/caesar/client/gui/ClickGuiRenderer\$Tab.class" "${@:2}"; }
jarup() { rm -f "$2"; (cd "$1" && zip ${3:-} -qrX -D "$2" META-INF/MANIFEST.MF . -x 'META-INF/MANIFEST.MF'); }

# standalone client
mkdir -p cc/full cc/cls; (cd cc/full && unzip -q "$PREV_CLIENT" && unzip -oq "$SEED_CLIENT" 'net/caesar/addon/advanced/seed/*')
sources advanced cc/src
javac --release 21 -nowarn -proc:none -encoding UTF-8 -cp "cc/full:$CP" -d cc/cls $(find cc/src -name '*.java')
stale cc/full; cp -r cc/cls/. cc/full/; resources cc/full; chars cc/full
mixjson cc/full/caesar-modules.mixins.json $MIXINS
credits cc/full/net/caesar/client/gui/mainmenu/CreditsPopup.class
# (no tabs step: the 2.2.2 base jars already carry the Settings and Browser tabs; TabFix would find nothing to remap)
sed -i -E "s/\"version\": \"[0-9.]+\+mc1.21.11\"/\"version\": \"$V+mc1.21.11\"/" cc/full/fabric.mod.json
cp mcef/mcef-modern-0.3.3-caesar.jar cc/full/META-INF/jars/
python3 -c "
import json,sys; p=sys.argv[1]; j=json.load(open(p)); e={'file':'META-INF/jars/mcef-modern-0.3.3-caesar.jar'}
j.setdefault('jars',[]); j['jars']=[x for x in j['jars'] if 'mcef' not in x['file']]+[e]; json.dump(j,open(p,'w'),indent=2)" cc/full/fabric.mod.json
cp $RES2/NOTICE-MCEF.md cc/full/ 2>/dev/null || true
jarup cc/full "$OUT/Caesar Client $V.jar"

# mobile
# (MobKeys is already in the Mobile jar; none of the recompiled classes is one it patches)
mkdir -p mob; (cd mob && unzip -q "$PREV_MOBILE" && unzip -oq "$SEED_CLIENT" 'net/caesar/addon/advanced/seed/*')
stale mob; cp -r cc/cls/. mob/; resources mob; chars mob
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
  sources $a $a/src; mkdir -p $a/src/swap; cp $REPO/addons/$a/src/net/caesar/addon/$a/swap/SwapPlugin.java $a/src/swap/
  sed 's/net\.anubis\.client\./net.caesar.client./g' $REPO/addons/$a/src/net/caesar/addon/$a/mixin/OpenMixin.java > $a/src/mixin/OpenMixin.java
  javac --release 21 -nowarn -proc:none -encoding UTF-8 -cp "$a/cp:cc/full:$CP:$ASM" -d $a/cls $(find $a/src -name '*.java')
  swap net/caesar/client net/anubis/client $a/cls; swap net.caesar.client. net.anubis.client. $a/cls # the dotted names are the ones looked up as text
  stale $a/jar; cp -r $a/cls/. $a/jar/; mkdir -p $a/jar/assets; resources $a/jar
  mixjson $a/jar/caesar-$a.mixins.json $MIXINS OpenMixin
  credits $(find $a/jar -name 'CreditsPopup.bin' -o -name 'CreditsPopup.class')
  sed -i -E "s/\"version\": \"[0-9.]+\"/\"version\": \"$V\"/" $a/jar/fabric.mod.json
  jarup $a/jar "$OUT/Caesar-Addon-${a^}-$V.jar"
done
# would the addons start on Anubis? (Classic did not from 2.2.0 to 2.2.5, and nobody noticed)
if [ -f "$ANUBIS" ]; then
  mkdir -p ac; javac -nowarn -cp "$ASM:$MIXIN" -d ac $TL/AddonCheck.java
  for a in Advanced Classic; do java -cp "ac:$ASM:$MIXIN" AddonCheck "$OUT/Caesar-Addon-$a-$V.jar" "$ANUBIS" "$MC/client-intermediary.jar"; done
else echo "No Anubis jar at '$ANUBIS': the addons were not checked"; fi
ls -la "$OUT/Caesar Client $V.jar" "$OUT/Caesar Client $V Mobile.jar" $OUT/Caesar-Addon-*-$V.jar
