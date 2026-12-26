#!/bin/bash
# Saves which apps are on and what the Home button opens, so undo.sh can put it all back. Changes nothing on the TV.
set -uo pipefail; . "$(dirname "$0")/common.sh"
[ ! -e "$STATE/enabled-before.txt" ] || { echo "Already saved in $STATE. Delete that folder only if the TV is back to stock."; exit 1; }
connect; mkdir -p "$STATE"
home=$(home_now)
case "$home" in */*) ;; *) echo "Couldn't read the current home screen. Nothing saved."; exit 1;; esac
[ "$home" != "$OUR_HOME" ] || { echo "The launcher is already the home screen, so this isn't the original state. Nothing saved."; exit 1; }
tv pm list packages -e | sed 's/^package://' | sort > "$STATE/enabled-before.txt"
echo "$home" > "$STATE/home-before.txt"
echo "Saved $(wc -l < "$STATE/enabled-before.txt") apps. Home button opens $home."
