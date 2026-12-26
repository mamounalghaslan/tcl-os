# Shared by the other scripts. Set TV_HOST to your TV's address, or put TV_HOST=<address> in scripts/tv.env.
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"; STATE="${STATE:-$HERE/../state}"
[ -f "$HERE/tv.env" ] && [ -z "${TV_HOST:-}" ] && . "$HERE/tv.env"
[ -n "${TV_HOST:-}" ] || { echo "Set the TV's address first, for example: TV_HOST=192.168.1.50 $0"; exit 1; }
ADB=${ADB:-$(command -v adb || echo /opt/android-sdk/platform-tools/adb)}
TV="$TV_HOST:5555"
FIRMWARE=V8-R51MT05-LF1V652          # what apps-off.txt was tested on
OURS=tv.mg.home; OUR_HOME=$OURS/.MainActivity

tv() { timeout 30 "$ADB" -s "$TV" shell "$@" </dev/null | tr -d '\r'; }

connect() {
  "$ADB" connect "$TV" >/dev/null
  [ "$(timeout 5 "$ADB" -s "$TV" get-state 2>/dev/null)" = device ] || {
    echo "Can't reach $TV. Is USB debugging on, and did you approve this computer on the TV?"; exit 1; }
}

# The app list is only known to be safe on one firmware.
check_firmware() {
  local now; now=$(tv getprop ro.software.version_id)
  [ "$now" = "$FIRMWARE" ] || [ "${ANY_FIRMWARE:-}" = 1 ] || {
    echo "This TV runs '${now:-unknown firmware}', but apps-off.txt was tested on $FIRMWARE."
    echo "Check the list against your own TV, then run again with ANY_FIRMWARE=1."; exit 1; }
}

need_backup() { [ -s "$STATE/enabled-before.txt" ] && [ -s "$STATE/home-before.txt" ] || { echo "Run scripts/backup.sh first."; exit 1; }; }
home_now() { tv cmd package resolve-activity --brief -c android.intent.category.HOME -a android.intent.action.MAIN | tail -1; }
batch() { awk -v b="$1" '$1 == b { print $2 }' "$HERE/apps-off.txt"; }
was_on() { grep -qxF "$1" "$STATE/enabled-before.txt"; }
