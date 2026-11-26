#!/bin/bash
# Caesar Client standalone on Anubis 1.0: Anubis 1.0 + Advanced swap/new classes + addon modules -> Rebrand -> Post10 -> jar
set -e
export JAVA_TOOL_OPTIONS=
VER=${VER:-1.2.0}
L=/tmp/cz/lib; TCP=/tmp/an10/cc/tool:$L/asm-9.8.jar:$L/asm-tree-9.8.jar:$L/asm-commons-9.8.jar
W=/tmp/an10/cc/work; rm -rf $W; mkdir -p $W/pre $W/out
cp -r /tmp/an10/new/. $W/pre/
rm -f $W/pre/META-INF/ANUBIS.SF $W/pre/META-INF/ANUBIS.EC
printf 'Manifest-Version: 1.0\r\n\r\n' > $W/pre/META-INF/MANIFEST.MF
A=/tmp/cz/addons10/advanced
cp -r $A/swap/. $W/pre/
mkdir -p $W/pre/net/caesar/addon/advanced && cp -r $A/build/classes/net/caesar/addon/advanced/{CaesarAdvancedAddon.class,CaesarModules.class,modules} $W/pre/net/caesar/addon/advanced/
python3 - $W/pre/fabric.mod.json $VER <<'PY'
import json,sys
p,ver=sys.argv[1],sys.argv[2]; j=json.load(open(p))
j['version']=ver+'+mc1.21.11'; j['name']='Caesar Client'
j['description']='Caesar Client, a modified version of Anubis Client 1.0 by 4ldenz (GPL-3.0). See LICENSE.md.'
j['authors']=['Sebi']; j['contributors']=['4ldenz (Anubis Client)','Meteor Client']
j['contact']={'homepage':'https://discord.gg/ujCQB8NZRT'}
j['entrypoints']['anubis']=['net.caesar.addon.advanced.CaesarAdvancedAddon']
j['suggests']={}
json.dump(j,open(p,'w'),indent=2)
PY
java -cp $TCP Rebrand $W/pre $W/out
# Caesar assets win over the renamed Anubis ones
cp -r $A/res/assets/caesar/. $W/out/assets/caesar/
cp "/mnt/project-files/caesar/build/LICENSE.md" $W/out/LICENSE.md
# module mixins (shulker preview, AH tooltip) with their own mixin config
mkdir -p $W/out/net/caesar/addon/advanced/mixin && cp $A/build/classes/net/caesar/addon/advanced/mixin/{ItemTooltipMixin,ShulkerPreviewMixin}.class $W/out/net/caesar/addon/advanced/mixin/
python3 - $W/out <<'PY'
import json,sys,os
d=sys.argv[1]
json.dump({"required":True,"minVersion":"0.8","package":"net.caesar.addon.advanced.mixin","compatibilityLevel":"JAVA_21","client":["ItemTooltipMixin","ShulkerPreviewMixin"],"injectors":{"defaultRequire":1}},open(os.path.join(d,'caesar-modules.mixins.json'),'w'),indent=2)
p=os.path.join(d,'fabric.mod.json'); j=json.load(open(p)); j.setdefault('mixins',[]).append('caesar-modules.mixins.json'); json.dump(j,open(p,'w'),indent=2)
PY
java -cp $TCP Post10 $W/out
JAR="/mnt/project-files/caesar/build/Caesar Client $VER.jar"; rm -f "$JAR"
(cd $W/out && zip -qrX -D "$JAR" META-INF/MANIFEST.MF . -x 'META-INF/MANIFEST.MF')
ls -la "$JAR"; md5sum "$JAR"
