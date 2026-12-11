#!/bin/bash
# Downloads Minecraft 1.21.11 (client + libraries) from Mojang, remaps the client to intermediary names with
# tiny-remapper and fetches Fabric Loader. Output in $MC (default /tmp/w/mc), used as the compile classpath by build-2.2.1.sh.
set -e; export JAVA_TOOL_OPTIONS=
MC=${MC:-/tmp/w/mc}; mkdir -p $MC/lib; cd $MC
curl -s -o v.json "$(curl -s https://piston-meta.mojang.com/mc/game/version_manifest_v2.json | python3 -c "import json,sys;print([v['url'] for v in json.load(sys.stdin)['versions'] if v['id']=='1.21.11'][0])")"
python3 -c "
import json; v=json.load(open('v.json'))
print(v['downloads']['client']['url'])
for l in v['libraries']:
  a=l.get('downloads',{}).get('artifact')
  if a and 'natives' not in a['path']: print(a['url'])" > urls.txt
curl -s -o client-official.jar "$(head -1 urls.txt)"
(cd lib && tail -n +2 ../urls.txt | xargs -n1 -P8 curl -s -O)
curl -s -O https://maven.fabricmc.net/net/fabricmc/intermediary/1.21.11/intermediary-1.21.11-v2.jar
unzip -o -q intermediary-1.21.11-v2.jar mappings/mappings.tiny
curl -s -O https://maven.fabricmc.net/net/fabricmc/tiny-remapper/0.11.1/tiny-remapper-0.11.1-fat.jar
curl -s -O https://maven.fabricmc.net/net/fabricmc/fabric-loader/0.18.2/fabric-loader-0.18.2.jar
java -jar tiny-remapper-0.11.1-fat.jar client-official.jar client-intermediary.jar mappings/mappings.tiny official intermediary lib/*.jar
ls -la client-intermediary.jar
