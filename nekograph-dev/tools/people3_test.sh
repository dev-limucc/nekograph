# The lists of people: contact changes, blocked people, exceptions and contacts (1); a group, its rights, privacy rules, mentions, notices (2).
# Everybody is made up, nothing leaves the phone. people3_test.sh 1 or 2 runs one half. Pictures: shots/po0..po5.
. "$(dirname "$0")/home_lib.sh"
# the parts inside the app one after another: prints each claim once and makes the pictures they ask for
proof() {
  local i line all n=0; W=0 bash tools/t.sh people3 $1 >/dev/null
  for i in $(seq 100); do
    all=$($ADB logcat -d -v raw -s NekoTest </dev/null | tr -d '\r' | grep -aE '^(ok: |FAIL |- |look |people3 finished)')
    while read -r line; do case "$line" in
      'look '*) shot ${line#look }; $ADB shell "am broadcast -n $P/org.nekograph.TestReceiver -a org.nekograph.TEST --es do people3 --es a seen" </dev/null >/dev/null;;
      'people3 finished') alive "$1"; return;;
      ?*) echo "$line";;
    esac; done < <(echo "$all" | tail -n +$((n + 1)))
    n=$(echo "$all" | grep -c .); sleep .4
  done
  echo "FAIL $1 does not come to its end"; alive "$1"
}
fresh; bash tools/t.sh home 24 >/dev/null; sleep 1.5
if [ ${1:-1} = 1 ]; then
  proof logic,changes,blocked,exceptions
  bash tools/t.sh people contacts 12 >/dev/null; sleep 1.5; hold 'Person 5"'; x=$(texts 40); shot po0
  has "$x" ',Select all,' "a finger held on a contact selects it"; has "$x" ',Edit,' "one can be edited"; back; alive "contacts"
  proof contacts
fi
[ ${1:-2} = 2 ] && proof group,rights,rules,mention,notice
echo "PEOPLE3 DONE"
