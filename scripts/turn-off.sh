#!/bin/bash
# Turns off one batch of apps-off.txt: turn-off.sh 1|2|3|4. Nothing is deleted.
# Batch 4 is the stock home screen: our launcher becomes Home first, and it goes back if that fails.
set -uo pipefail
case "${1:-}" in 1|2|3|4) ;; *) echo "Usage: $0 1|2|3|4"; exit 1;; esac
. "$(dirname "$0")/common.sh"; need_backup; connect; check_firmware
if [ "$1" = 4 ]; then
  [ -n "$(tv pm path $OURS)" ] || { echo "The launcher isn't installed. Run scripts/install.sh first."; exit 1; }
  tv cmd package set-home-activity $OUR_HOME
fi
bad=0
for p in $(batch "$1"); do
  was_on "$p" || { echo "skip    $p (not on this TV, or already off)"; continue; }
  out=$(tv pm disable-user --user 0 "$p" 2>&1)
  case "$out" in *disabled-user*) echo "off     $p";; *) echo "FAILED  $p: $out"; bad=1;; esac
done
if [ "$1" = 4 ]; then
  now=$(home_now); echo "Home button opens: $now"
  if [ "$now" != "$OUR_HOME" ]; then
    echo "That isn't the launcher. Going back to the stock home screen."
    for p in $(batch 4); do was_on "$p" && tv pm enable "$p"; done
    tv cmd package set-home-activity "$(cat "$STATE/home-before.txt")"; exit 1
  fi
fi
exit $bad
