# LIMIT 150
# Whom does the app talk to in its first minute? Every packet of the app is counted; what does not go to Telegram's own servers is a FAIL.
# net_test.sh on | read | off: the same count for other tests, read says what has gone elsewhere since the last time.
. "$(dirname "$0")/home_lib.sh"
T4="127.0.0.0/8 149.154.160.0/20 91.108.0.0/16 91.105.192.0/23 95.161.64.0/20 185.76.151.0/24"
T6="::1/128 2001:b28:f23c::/47 2001:b28:f23f::/48 2001:67c:4e8::/48 2a0a:f280::/32"
root() { $ADB shell "su 0 $*" </dev/null 2>&1 | tr -d '\r'; }
off() { local t; for t in iptables ip6tables; do root $t -D OUTPUT -j neko_count; root $t -F neko_count; root $t -X neko_count; done >/dev/null; }
on() { local t n u; off; u=$($ADB shell pm list packages -U $P </dev/null | tr -d '\r' | sed -n "s/^package:$P uid://p"); [ -n "$u" ] || { echo "FAIL the app is not there"; exit 2; }
  for t in iptables ip6tables; do root $t -N neko_count; root $t -A neko_count -m owner ! --uid-owner $u -j RETURN
    for n in $([ $t = iptables ] && echo $T4 || echo $T6); do root $t -A neko_count -d $n -j RETURN; done
    root $t -A neko_count -j RETURN; root $t -I OUTPUT 1 -j neko_count; done; }
# packets of the app: to Telegram, to others
count() { local t; for t in iptables ip6tables; do root $t -L neko_count -v -x -n; done | awk '$3 == "RETURN" && !/! owner/ {if (/0\.0\.0\.0\/0 +0\.0\.0\.0\/0 *$|::\/0 +::\/0 *$/) other += $1; else if (!/127\.0\.0\.0|::1/) own += $1} END {print own + 0, other + 0}'; }
# Telegram asks these for its servers when they do not answer at once: dns.google.com, mozilla.cloudflare-dns.com
LOOKUP='^(8\.8\.8\.8|8\.8\.4\.4|1\.[01]\.[01]\.1|104\.16\.24[89]\.249|162\.159\.61\.4|172\.64\.41\.4|2001:4860:4860::|2606:4700:|2803:f800:53::4|2a06:98c1:52::4)'
# the far ends of the app's open connections that are not Telegram's
OWN='^(127\.|149\.154\.1[67]|91\.108\.|91\.105\.19[23]|95\.161\.[67]|185\.76\.151\.|2001:b28:|2001:67c:4e8|2a0a:f280|::1|\*|10\.0\.2\.|fe80|fec0|$)'
ends() { $ADB shell "su 0 ss -tunp" </dev/null | tr -d '\r' | grep "pid=$($ADB shell pidof $P </dev/null | tr -d '\r')," | awk '{print $6}' | sed 's/^\[//; s/^::ffff://; s/\]\?:[0-9*]*$//; s/%.*//' | grep -vE "$OWN" | sort -u | tr '\n' ' '; }
case ${1:-} in
  on) on; exit;; off) off; exit;;
  read) set -- $(count); [ $2 = 0 ] || echo "ELSEWHERE: $2 packets, open now: $(ends)"; for t in iptables ip6tables; do root $t -Z neko_count; done; exit;;
esac
[ -n "${NET:-}" ] || trap off EXIT
on; U=$($ADB shell pm list packages -U $P </dev/null | tr -d '\r' | sed -n "s/^package:$P uid://p")
$ADB shell "su 0 sh -c 'i=0; while [ \$i -lt 420 ]; do ss -tune | grep uid:$U; sleep .1; i=\$((i+1)); done'" </dev/null 2>/dev/null | tr -d '\r' > logs/net-ends.txt & W=$!
fresh; sleep 38; set -- $(count); alive "the first minute"; wait $W
all=$(awk '{print $6}' logs/net-ends.txt | sed 's/^\[//; s/^::ffff://; s/\]\?:[0-9*]*$//; s/%.*//' | grep -vE "$OWN" | sort -u); other=$(echo "$all" | grep -vE "$LOOKUP" | tr '\n' ' ')
[ $1 -gt 0 ] && echo "ok: it has spoken with Telegram ($1 packets)" || echo "FAIL it has not spoken with Telegram, so this says nothing"
if [ $2 = 0 ]; then echo "ok: and with nobody else"
elif [ -n "$all" ] && [ -z "${other// }" ]; then echo "ok: and besides only with the name servers where Telegram looks for its own servers ($2 packets: $(echo $all))"
else echo "FAIL $2 packets went elsewhere; far ends meanwhile: $(echo $all)"; fi
files=$($ADB shell "su 0 cat /proc/$($ADB shell pidof $P </dev/null | tr -d '\r')/maps" </dev/null | grep -oiE '/data/[^ ]*(gms|dynamite)[^ ]*' | sort -u | tr '\n' ' ')
[ -z "$files" ] && echo "ok: nothing of Google's services runs in it" || echo "FAIL Google's services run in it: $files"
echo "NET DONE"
