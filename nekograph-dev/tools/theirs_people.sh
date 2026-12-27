# Telegraph's pages about people, opened from its main menu. Usage: theirs_people.sh NAME "menu text". Picture: shots/NAME.png. Only looks.
. "$(dirname "$0")/home_lib.sh"
T=ir.ilmili.telegraph
$ADB shell am force-stop $T </dev/null; $ADB shell monkey -p $T -c android.intent.category.LAUNCHER 1 </dev/null >/dev/null 2>&1; sleep 5
tap 'More options\"' 1.5
[ -n "${2:-}" ] && tap "$2" 2.5
shot $1; echo "$1: $(texts 34)"
$ADB shell am force-stop $T </dev/null
