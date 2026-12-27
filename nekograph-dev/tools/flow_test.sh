# LIMIT 300
# Switches: on pages of ours and of Telegram each one flows as a drop when its row is tapped, also in rows with a text below; without glass they are Telegram's.
. "$(dirname "$0")/home_lib.sh"
fresh; bash tools/t.sh home 24 >/dev/null; offline
for glass in 1 0; do
  bash tools/t.sh set material_glass $glass >/dev/null; start; bash tools/t.sh home 24 >/dev/null
  for page in contacts profile notifications toasts ghost; do
    $ADB shell am start -W -a android.intent.action.VIEW -d "tg://settings/neko/$page" -p $P </dev/null >/dev/null 2>&1; sleep 2
    echo "- $page, glass $glass"; $ADB logcat -c -b main </dev/null; proof flow 0 60; [ $page = notifications ] && shot flow-$glass >/dev/null; alive "$page, glass $glass"; back
  done
done
echo "FLOW DONE"
