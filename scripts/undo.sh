#!/bin/bash
# Puts the TV back: stock home screen first, then every app turn-off.sh turned off, then removes the launcher.
# Apps that were already off before backup.sh ran are left alone.
set -uo pipefail; . "$(dirname "$0")/common.sh"; need_backup; connect
before=$(cat "$STATE/home-before.txt")
for b in 4 3 2 1; do for p in $(batch $b); do
  was_on "$p" || continue
  case "$(tv pm enable "$p" 2>&1)" in *enabled*) echo "on      $p";; *) echo "FAILED  $p";; esac
done; done
tv cmd package set-home-activity "$before" >/dev/null
now=$(home_now); echo "Home button opens: $now"
if [ "${now%%/*}" = "${before%%/*}" ]; then "$ADB" -s "$TV" uninstall $OURS; echo "Done. Restart the TV once."
else echo "The stock home screen isn't back yet, so the launcher stays installed."; exit 1; fi
