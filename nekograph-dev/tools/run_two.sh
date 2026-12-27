# tools/run_two.sh <apk name> <test>...: the tests on two phones at once; a phone that is free takes the next one of the list.
# a+b+c: on the same phone, one after the other. What changes nothing else: LOGS=1 and NET=1 as in run_tests.sh.
cd "$(dirname "$0")/.."; [ -d logs/.lock ] && { echo "a build is running, no test started"; exit 9; }
apk=$1; shift; export TAKEN=logs/.taken; rm -rf $TAKEN; mkdir -p $TAKEN; trap 'rm -rf logs/.taken' EXIT
for t in $(echo "$@" | tr + ' '); do rm -f logs/t-$t.log; done
PHONE=1 bash tools/run_tests.sh $apk "$@" > logs/two-1.out 2>&1 & sleep 25
PHONE=2 bash tools/run_tests.sh $apk "$@" > logs/two-2.out 2>&1 &
wait; cat logs/two-1.out logs/two-2.out
