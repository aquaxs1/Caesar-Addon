#!/bin/bash
# con.sh "<command>" ... : send console commands to the paper test server
for c in "$@"; do echo "$c" > /tmp/w/paper/psrv/in.fifo; done
