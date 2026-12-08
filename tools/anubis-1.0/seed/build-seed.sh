#!/bin/bash
# Builds the seed engine (Base Finder "World Seed" checks) for both addons.
# The engine sources are written in yarn names (addon-src/seed/src, package net.caesar.addon.advanced.seed; the classic copy
# is made with sed). They are compiled against mc-yarn67.jar (Minecraft 1.21.11 in yarn names) and remapped to intermediary
# with tiny-remapper and named2int.tiny, all kept next to this script.
# Output: $OUT/seed-advanced.jar and $OUT/seed-classic.jar (intermediary names, ready to merge into the jars).
# Needs the Minecraft libraries staged in /mnt/user-data/uploads/Testserver/libraries (from C:\Testserver on Sebi's PC).
set -e; export JAVA_TOOL_OPTIONS=
TL=$(cd "$(dirname "$0")" && pwd)
SRC=$TL/../../addon-src/seed/src
OUT=${1:-/tmp/w/seedbuild}
T=/mnt/user-data/uploads/Testserver
LIBS=$(ls $T/libraries/*.jar | tr '\n' ':')
rm -rf "$OUT" && mkdir -p "$OUT"
for a in advanced classic; do
  mkdir -p "$OUT/$a/src/net/caesar/addon/$a/seed" "$OUT/$a/cls"
  for f in "$SRC"/net/caesar/addon/advanced/seed/*.java; do
    sed "s/net\.caesar\.addon\.advanced/net.caesar.addon.$a/g" "$f" > "$OUT/$a/src/net/caesar/addon/$a/seed/$(basename "$f")"
  done
  javac --release 21 -nowarn -proc:none -encoding UTF-8 -cp "$TL/mc-yarn67.jar:$LIBS" -d "$OUT/$a/cls" $(find "$OUT/$a/src" -name '*.java')
  (cd "$OUT/$a/cls" && jar cf "$OUT/$a-named.jar" .)
  java -jar "$TL/tiny-remapper-0.15.0-fat.jar" "$OUT/$a-named.jar" "$OUT/seed-$a.jar" "$TL/named2int.tiny" named official "$TL/mc-yarn67.jar" 2>&1 | grep -v "INFO" || true
  [ -s "$OUT/seed-$a.jar" ] || { echo "remap failed for $a"; exit 1; }
done
ls -la "$OUT"/seed-*.jar
