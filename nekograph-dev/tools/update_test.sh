# An old build with chats, settings, a draft and a quick link is updated to the newest one; everything must stay. Usage in run_tests: the newest APK is installed already.
. "$(dirname "$0")/home_lib.sh"
new=$(ls -t apk/neko-m*.apk apk/neko-lean*.apk | head -1); old=apk/neko-${OLD:-m44}.apk; echo "from $old to $new"
db() { rm -f logs/upd-$1.db*; $ADB exec-out su 0 cat /data/data/$P/databases/neko.db </dev/null > logs/upd-$1.db; $ADB exec-out su 0 cat /data/data/$P/databases/neko.db-wal </dev/null > logs/upd-$1.db-wal; python - logs/upd-$1.db <<'PY'
import sqlite3,sys
try:
    c=sqlite3.connect(sys.argv[1]); v=c.execute('pragma user_version').fetchone()[0]
    print('version',v,'check',c.execute('pragma integrity_check').fetchone()[0],{t:c.execute(f'select count(*) from "{t}"').fetchone()[0] for (t,) in c.execute("select name from sqlite_master where type='table' and name not like 'android%' order by name")})
except Exception as e: print('NO DATABASE',e)
PY
}
kv() { $ADB shell su 0 sh -c "'ls /data/data/$P/shared_prefs | grep -c xml; ls /data/data/$P/shared_prefs'" </dev/null | tr -d '\r' | grep -iE '^[0-9]+$|neko' | tr '\n' ' '; echo; }
$ADB uninstall $P </dev/null >/dev/null 2>&1; timeout 60 $ADB install -t $old </dev/null 2>&1 | tail -1
for g in POST_NOTIFICATIONS READ_MEDIA_IMAGES READ_MEDIA_VIDEO READ_MEDIA_VISUAL_USER_SELECTED READ_CONTACTS; do $ADB shell pm grant $P android.permission.$g </dev/null; done; start; alive "old build"
bash tools/t.sh home 24; bash tools/t.sh set send_confirm 31; bash tools/t.sh set beautifier 1; bash tools/t.sh favorite 880000001 1; bash tools/t.sh favorite 880000002 1; bash tools/t.sh files; bash tools/t.sh chat 880000001 30; sleep 1.5; alive "old chat"
shot up0; $ADB shell input tap 400 2215 </dev/null; sleep .8; $ADB shell input text "keepmydraft" </dev/null; sleep 1; back; back; sleep 1.5; $ADB shell am force-stop $P </dev/null; echo "old db: $(db old)"; echo "old prefs: $(kv)"
timeout 60 $ADB install -r -t $new </dev/null 2>&1 | tail -1; start; sleep 1; alive "new build over the old one"; shot up1
echo "first page: $(texts 8)"; echo "new prefs: $(kv)"
bash tools/t.sh get send_confirm; bash tools/t.sh get beautifier; bash tools/t.sh home 24; bash tools/t.sh chat 880000001 30; sleep 1.5; alive "new chat"; shot up2
echo "new db: $(db new)"; echo "draft kept: $(ui | grep EditText | grep -c keepmydraft)"; echo "UPDATE DONE"
