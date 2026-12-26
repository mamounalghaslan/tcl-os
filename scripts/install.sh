#!/bin/bash
# Installs the launcher next to the current home screen and opens it. Home stays as it was until batch 4.
set -euo pipefail; . "$(dirname "$0")/common.sh"
APK="$HERE/../launcher/build/mg-home.apk"
[ -f "$APK" ] || { echo "Build it first: launcher/build.sh"; exit 1; }
connect
"$ADB" -s "$TV" install --no-incremental -r "$APK"
tv am start -n "$OUR_HOME" --ez intro true
