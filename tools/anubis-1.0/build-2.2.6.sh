#!/bin/bash
# Caesar 2.2.6: same steps and base jars (2.2.4) as 2.2.5, with the current sources.
V=2.2.6 exec bash "$(dirname "$0")/build-2.2.5.sh" "$@"
