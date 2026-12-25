#!/bin/bash
# ingame.sh <name> [-Dprobe.tour=... -Dprobe.hunt=... -Dprobe.late=true]: one run of the real client against the test server (paths of the test machine)
N=$1; shift; mkdir -p /tmp/g_$N; [ -f /tmp/g_$N/options.txt ] || cp /tmp/g_radar/options.txt /tmp/g_$N/
G=/tmp/g_$N TMO=${TMO:-300} USERN=${USERN:-Probe} XARGS="--quickPlayMultiplayer 127.0.0.1:25570" bash /tmp/w/run.sh "/tmp/w/outq/Caesar Client 2.2.5.jar" -Dprobe.base=radar -Dprobe.me=${USERN:-Probe} "$@"
