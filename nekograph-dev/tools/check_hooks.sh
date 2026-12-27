#!/bin/bash
# compares // NEKO:<id> markers in the code with docs/HOOKS.md
cd /c/dev/tg-next || exit 1
a=$(grep -arhoE '(//|/\*|#) NEKO:[A-Z]+[0-9]+[a-z]?' app/TMessagesProj/proguard-rules.pro app/TMessagesProj/src/main/java/org/telegram app/TMessagesProj_AppStandalone/src app/TMessagesProj_Modules/webrtc/src/main/java app/TMessagesProj/jni/tgnet app/buildSrc/src app/TMessagesProj/build.gradle app/TMessagesProj_AppStandalone/build.gradle | sed 's/.*NEKO://' | sort -u)
b=$(grep -oE '^\| [A-Z]+[0-9]+[a-z]? \|' docs/HOOKS.md | tr -d '| ' | sort -u)
twice=$(grep -oE '^\| [A-Z]+[0-9]+[a-z]? \|' docs/HOOKS.md | sort | uniq -d | tr -d '| ' | tr '\n' ' '); [ -z "$twice" ] || { echo "USED TWICE: $twice"; exit 1; }
d=$(diff <(echo "$a") <(echo "$b")) && echo "hooks ok: $(echo "$a" | wc -l)" || { echo "HOOK MISMATCH (< code, > register)"; echo "$d"; exit 1; }
twice=$(grep -oE '<string name="[^"]+"' app/TMessagesProj/src/neko/res/values/strings_neko.xml | sort | uniq -d)
[ -z "$twice" ] || { echo "TEXT NAMES TWICE: $twice"; exit 1; }
