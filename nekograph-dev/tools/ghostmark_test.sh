# Ghost mode in the bar above the chat list and the ghost before the time of what was read with it. Pictures: shots/gm1..gm5.
. "$(dirname "$0")/home_lib.sh"
fresh; bash tools/t.sh home tabs 24 >/dev/null; offline; sleep 1.5; shot gm1
has "$(ui)" 'Turn on Ghost mode' "the bar has the ghost"; tap 'Turn on Ghost mode' 1.2; shot gm2; has "$(ui)" 'Turn off Ghost mode' "one tap turns it on"
hold 'Turn off Ghost mode' 1.8; shot gm3; U=$(ui); has "$U" 'What is hidden' "held it opens its settings"; has "$U" 'Mark what you read' "with the switch for the marks"; back
proof ghost 0 60; shot gm4; alive "marks"
start; bash tools/t.sh home 24 >/dev/null; $ADB shell cmd uimode night yes </dev/null >/dev/null; proof ghost 1 40; shot gm5; $ADB shell cmd uimode night no </dev/null >/dev/null; alive "after a start"
crash; echo "GHOSTMARK DONE"
