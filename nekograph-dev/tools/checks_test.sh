# App files and suspicious links: made-up files, and addresses that reach nobody. Nothing is sent. Pictures: shots/ck1..ck7.
. "$(dirname "$0")/home_lib.sh"
trap '$ADB shell cmd uimode night no </dev/null >/dev/null' EXIT
t() { bash tools/t.sh "$@" | tail -1; }
# what is asked on the screen now, and how a walk through many questions went
q() { t asked x 1; }
asked() { local i r=; for i in $(seq 40); do r=$(t asked); case "$r" in *still*) sleep .6;; *) break;; esac; done; echo "$r"; }
# holds the text of an incoming message where msg taps it
press() { local p; U=$(ui); p=$(echo "$U" | grep -E "(text|content-desc)=\"$1" | grep -oE 'bounds="[^"]*"' | head -1 | tr -c '0-9\n' ' ' | awk '{print $1+200, int(($2+$4)/2)}'); [ -n "$p" ] && $ADB shell input swipe $p $p 800 </dev/null || echo "NOT FOUND: $1"; sleep 1.2; }
front() { $ADB shell dumpsys activity activities </dev/null | grep -i resumedactivity | tr -d '\r\n'; }
INSTALL='shown 1 / Install this app? / ' LINK='shown 1 / Suspicious link / '
$ADB shell appops set $P REQUEST_INSTALL_PACKAGES default </dev/null
fresh; bash tools/t.sh home 24; sleep 1
r=$(t checks); has "$r" "wrong 0 links" "names of app files, honest ones too"; has "${r#*links}" "wrong 0" "addresses, honest ones too"

bash tools/t.sh risky -990003; sleep 2
msg '[^"]*Calculator\.apk'; has "$(q)" "${INSTALL}No warning signs" "a tap in the chat asks"; shot ck1; tap 'Install\"'
r=$(q); has "$r" "shown 1 / APK installation is restricted" "after Install comes Android's own question"; back; alive "tap in the chat"
$ADB shell appops set $P REQUEST_INSTALL_PACKAGES allow </dev/null; sleep .5
[ -n "$($ADB shell pidof $P </dev/null)" ] || { start; bash tools/t.sh home 24; sleep 1; bash tools/t.sh reopen -990003; sleep 2; }
msg '[^"]*Calculator\.apk'; tap 'Install\"' 2.5; has "$(front)" packageinstaller "with the permission Install brings the installer, and no second question"; back
bash tools/t.sh risks -990003; has "$(asked)" "questions 13 wrong 0" "every app file asks once before the installer: risk, name, what is in it, sender"; alive "risks"
has "$(t apploads -990003)" "app 000 unchecked 111 document 111" "app files never load by themselves, other files do"
has "$(t appstate Rasmlar.apk)" "file=true arrow=false" "the file is on the phone"
msg '[^"]*Rasmlar\.apk'; has "$(q)" "${INSTALL}High risk" "a fake: the risk stands first"; shot ck2; tap 'Delete file' 1.5
has "$(t appstate Rasmlar.apk)" "file=false arrow=true" "Delete file: it is gone, and the bubble offers to load it"; alive "delete"

$ADB shell cmd uimode night yes </dev/null >/dev/null; sleep 1
bash tools/t.sh profile x 0; sleep 2.5; tap 'x.xapk\"'; has "$(q)" "${INSTALL}Be careful" "Shared media, Files"; shot ck3; back
bash tools/t.sh chatfiles -990003; sleep 2; tap 'x.xapk\"'; has "$(q)" "${INSTALL}Be careful" "our file manager"; back; alive "lists"

bash tools/t.sh risky 880000001 1; sleep 2; has "$(t doors x 1)" "off 0" "switched off nothing is asked"
msg 'http://203'; has "$(q)" "${LINK}http://203.0.113.5/win" "a tap on a bare number asks"; shot ck4; tap 'Open anyway' 2.5
has "$(q)" "shown 0" "Open anyway asks nothing more"; has "$(t pages)" "pages 1 again false" "it opens once, and this host does not ask again"; sleep 1
press 'https://web'; tap 'Open in Browser' 1.5; has "$(q)" "${LINK}https://web.telegram.org.example.com/k" "a held link: one question, ours"; back
bash tools/t.sh doors; has "$(asked)" "questions 10 wrong 0" "every way to open an address asks once, an honest one as before"; alive "links"
bash tools/t.sh article; sleep 2.5; shot ck5; msg 'Take your gift'; has "$(q)" "${LINK}https://telegram-gift.example.com" "a link in an article"; shot ck6; back; back
$ADB shell am start -a android.intent.action.VIEW -d "tg://settings/neko/link_check" -p $P </dev/null >/dev/null 2>&1; sleep 1.8; has "$(texts 40)" "Warn about suspicious links" "the switch in the settings"; shot ck7
alive "end"; echo "CHECKS DONE"
