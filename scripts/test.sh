#!/bin/bash
# Runs the scripts against a pretend TV. Needs no TV and no adb.
set -uo pipefail; cd "$(dirname "$0")"; W=$(mktemp -d); trap 'rm -rf "$W"' EXIT
cat > "$W/adb" <<'FAKE'
#!/bin/bash
D=$(dirname "$0"); [ "$1" = connect ] && exit 0; shift 2
[ "$1" = get-state ] && { echo device; exit; }
[ "$1" = uninstall ] && { sed -i "/^$2$/d" $D/on; exit; }
shift; c="$*"; p="${!#}"
case "$c" in
  "getprop ro.software"*) cat $D/fw;;
  "pm list packages -e") sed 's/^/package:/' $D/on;;
  "pm path"*) grep -qx "$p" $D/on && echo "package:/x";;
  "pm disable-user"*) sed -i "/^$p$/d" $D/on; echo "$p" >> $D/off; echo "Package $p new state: disabled-user";;
  "pm enable"*) sed -i "/^$p$/d" $D/off; echo "$p" >> $D/on; echo "Package $p new state: enabled";;
  *set-home-activity*) [ -e $D/stubborn ] && [ "$p" = tv.mg.home/.MainActivity ] || echo "$p" > $D/home; echo Success;;
  *resolve-activity*) echo "priority=0"; cat $D/home;;
esac
FAKE
chmod +x "$W/adb"; export ADB="$W/adb" TV_HOST=test STATE="$W/state"
n=0; ok() { n=$((n+1)); if eval "$2"; then echo "ok    $1"; else echo "FAIL  $1"; exit 1; fi; }
awk '/^[1-4] /{print $2}' apps-off.txt | grep -vx com.tcl.hearaid > "$W/on"; echo com.netflix.ninja >> "$W/on"; echo tv.mg.home >> "$W/on"; : > "$W/off"
echo com.google.android.apps.tv.launcherx/.home.HomeActivity > "$W/home"; echo V8-R51MT05-LF1V652 > "$W/fw"; sort "$W/on" > "$W/start"
ok "refuses without a backup"          '! ./turn-off.sh 1 >/dev/null && [ ! -s "$W/off" ]'
ok "backup works"                      './backup.sh >/dev/null && [ -s "$STATE/home-before.txt" ]'
ok "backup never overwrites"           '! ./backup.sh >/dev/null'
echo other > "$W/fw"
ok "refuses other firmware"            '! ./turn-off.sh 1 >/dev/null && [ ! -s "$W/off" ]'
ok "unless told otherwise"             'ANY_FIRMWARE=1 ./turn-off.sh 1 >/dev/null && grep -qx com.tcl.bi "$W/off"'
echo V8-R51MT05-LF1V652 > "$W/fw"
ok "skips apps this TV doesn't have"   './turn-off.sh 2 | grep "skip    com.tcl.hearaid" >/dev/null && ! grep -qx com.tcl.hearaid "$W/off"'
touch "$W/stubborn"
ok "goes back if Home isn't ours"      '! ./turn-off.sh 4 >/dev/null && grep -qx com.google.android.apps.tv.launcherx "$W/on" && grep -q launcherx "$W/home"'
rm "$W/stubborn"
ok "home screen swap"                  './turn-off.sh 3 >/dev/null && ./turn-off.sh 4 >/dev/null && grep -q tv.mg.home "$W/home"'
ok "never touches other apps"          'grep -qx com.netflix.ninja "$W/on"'
ok "undo puts everything back"         './undo.sh >/dev/null && [ ! -s "$W/off" ] && grep -q launcherx "$W/home" && diff <(grep -vx tv.mg.home "$W/start") <(sort "$W/on")'
echo "PASS, $n checks"
