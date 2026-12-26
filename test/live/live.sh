#!/bin/bash
# Starts the real game without a screen and steers it. See README.md.
#   live.sh fetch                 downloads what the game needs besides mc-classpath.sh, once
#   live.sh build                 compiles the probe
#   live.sh start [world]         starts the game with $JAR (and $XM), waits until the title screen or the world is there
#   live.sh do "line" "line" ...  hands commands to the running game, waits for the last one, prints what the probe says
#   live.sh log [lines]           end of the game's log
HERE=$(cd "$(dirname "$0")" && pwd)
export G=${G:-/tmp/live-game}                    # game folder; one per running game
MC=${MC:-/tmp/w/mc}                              # game files from tools/anubis-1.0/mc-classpath.sh
EXTRA=${EXTRA:-$MC/extra}                        # what "live.sh fetch" adds to them
PROBE=${PROBE:-/tmp/liveprobe.jar}
SIZE=${WH:-1280x720}
CP="$MC/client-intermediary.jar:$(ls "$MC"/lib/*.jar "$EXTRA"/*.jar "$MC"/fabric-loader-*.jar 2>/dev/null | grep -v fabric-api | tr '\n' ':')"
export JAVA_TOOL_OPTIONS=

fetch() {
  local fabric=https://maven.fabricmc.net api=0.141.6+1.21.11 mixin=0.17.2+mixin.0.8.7 extras=0.5.0-beta.4
  mkdir -p "$EXTRA"; cd "$EXTRA" || exit 1
  {
    python3 -c '
import json, sys
for library in json.load(open(sys.argv[1]))["libraries"]:
    artifact = library.get("downloads", {}).get("artifact", {})
    if artifact.get("path", "").endswith("-natives-linux.jar"):
        print(artifact["url"])' "$MC/v.json"
    for m in asm asm-analysis asm-commons asm-tree asm-util; do echo "$fabric/org/ow2/asm/$m/9.8/$m-9.8.jar"; done
    echo "$fabric/net/fabricmc/fabric-api/fabric-api/$api/fabric-api-$api.jar"
    echo "$fabric/net/fabricmc/sponge-mixin/$mixin/sponge-mixin-$mixin.jar"
    echo "https://repo1.maven.org/maven2/io/github/llamalad7/mixinextras-common/$extras/mixinextras-common-$extras.jar"
  } | xargs -n1 -P8 curl -sfO || { echo "a download failed"; exit 1; }
  ls | wc -l
}

build() {
  local out; out=$(mktemp -d)
  javac --release 21 -nowarn -proc:none -cp "$CP" -d "$out" "$HERE/LiveProbe.java" || exit 1
  cp "$HERE/fabric.mod.json" "$out/"
  (cd "$out" && jar cf "$PROBE" .)
  rm -rf "$out"
}

game() {
  rm -rf "$G/mods"; mkdir -p "$G/mods" "$G/tmp" "$G/assets/indexes" "$G/pictures"
  echo '{"objects":{}}' > "$G/assets/indexes/x.json"
  cp "$EXTRA"/fabric-api-*.jar "$PROBE" "$JAR" "$G/mods/"; [ -n "$XM" ] && cp "$XM" "$G/mods/"
  [ -f "$G/options.txt" ] || printf '%s\n' onboardAccessibility:false renderDistance:4 simulationDistance:5 tutorialStep:none \
    narrator:0 maxFps:30 soundCategory_master:0.0 joinedFirstServer:true > "$G/options.txt"
  cd "$G" || exit 1
  ALSOFT_DRIVERS=none LIBGL_ALWAYS_SOFTWARE=1 timeout "${TMO:-1800}" xvfb-run -a -s "-screen 0 ${SIZE}x24" \
    java -Djava.io.tmpdir="$G/tmp" -Xmx4G -Dfabric.development=true -Dfabric.runtimeMappingNamespace=intermediary $JV \
    -cp "$CP" net.fabricmc.loader.impl.launch.knot.KnotClient --gameDir "$G" --assetsDir "$G/assets" --assetIndex x \
    --accessToken 0 --version 1.21.11 --username "${NAME:-Probe}" --width "${SIZE%x*}" --height "${SIZE#*x}" "$@" > "$G/run.log" 2>&1
  echo "exit $?" >> "$G/run.log"
}

waitfor() { # text, tenths of a second
  for _ in $(seq 1 "$2"); do grep -q "$1" "$G/run.log" 2>/dev/null && return; grep -q "^exit" "$G/run.log" 2>/dev/null && return; sleep 0.1; done
}

case $1 in
  fetch) fetch;;
  build) build;;
  game) shift; game "$@";;
  start) [ -f "$PROBE" ] || build
    [ -f "$JAR" ] || { echo "set JAR to the client jar"; exit 1; }
    mkdir -p "$G"; rm -f "$G/run.log" "$G/live.txt"
    export JAR XM JV WH TMO NAME PROBE MC EXTRA
    setsid nohup bash "$HERE/live.sh" game ${2:+--quickPlaySingleplayer "$2"} > /dev/null 2>&1 &
    waitfor "\[TP\] READY" $((${MAXS:-90} * 10)); grep -E "\[TP\]|^exit|Mixin apply|InvalidMixin|InjectionError" "$G/run.log" | tail -4 | cut -c1-240;;
  do) shift; end=end$RANDOM$RANDOM; from=$(wc -l < "$G/run.log")
    printf '%s\n' "$@" "say $end" >> "$G/live.txt"
    waitfor "$end" $((${MAXS:-60} * 10)); tail -n "+$((from + 1))" "$G/run.log" | grep -E "\[TP\]|^exit|Exception" | grep -v "$end" | tail -"${N:-12}" | cut -c1-240;;
  log) tail -"${2:-40}" "$G/run.log" | cut -c1-300;;
  *) sed -n 2,8p "$0";;
esac
