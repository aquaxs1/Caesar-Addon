#!/bin/bash
# Test only: launches the 1.21.11 client with Fabric + Caesar Client under Xvfb and runs the sky probe.
export JAVA_TOOL_OPTIONS=
T=/mnt/user-data/uploads/Testserver; H=/tmp/w/harness; G=/tmp/mcgame
rm -rf $G; mkdir -p $G/mods $G/assets/indexes; echo '{"objects":{}}' > $G/assets/indexes/x.json
cp $H/lib/fabric-api-0.141.6+1.21.11.jar "/mnt/project-files/caesar/build/Caesar Client 2.1.0.jar" $H/probe/skyprobe.jar $G/mods/
printf 'onboardAccessibility:false\nrenderDistance:6\nsimulationDistance:5\ntutorialStep:none\nnarrator:0\nmaxFps:30\nsoundCategory_master:0.0\njoinedFirstServer:true\n' > $G/options.txt
CP="$T/minecraft/client-intermediary.jar:$(ls $T/libraries/*.jar /tmp/w/seed/lib/*.jar $H/lib/*.jar /opt/gradle-8.14.3/lib/asm-*9.7.1.jar /mnt/project-files/caesar/testserver/libraries/*.jar | grep -v fabric-api | tr '\n' ':')"
cd $G
ALSOFT_DRIVERS=none LIBGL_ALWAYS_SOFTWARE=1 timeout 720 xvfb-run -a -s "-screen 0 1280x720x24" \
  java -Xmx4G -Dfabric.development=true -Dfabric.runtimeMappingNamespace=intermediary -Dprobe.delay=${DELAY:-25000} -Dprobe.dusk=${DUSK:-false} \
  -cp "$CP" net.fabricmc.loader.impl.launch.knot.KnotClient \
  --gameDir $G --assetsDir $G/assets --assetIndex x --accessToken 0 --version 1.21.11 --username Probe --width 1280 --height 720 > $G/run.log 2>&1
echo "exit $?" >> $G/run.log
