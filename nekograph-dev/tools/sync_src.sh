#!/bin/bash
[ -d /c/dev/tg-next/logs/.lock ] && { echo "a build is running, nothing synced"; exit 9; }
# staging -> app (our own package and resources only)
cd /c/dev/tg-next || exit 1
# java files that are gone from staging go from the app too
(cd app/TMessagesProj/src/main/java/org/nekograph && find . -name "*.java" | while read f; do [ -f "/c/dev/tg-next/staging/src/org/nekograph/$f" ] || { echo "gone: $f"; rm "$f"; }; done)
# pictures and texts that are gone too: both folders hold nothing but ours
over=app/TMessagesProj_AppStandalone/src/neko/res; mkdir -p "$over"
gone() { (cd "$2" && find . -type f) | while read f; do [ -f "$1/$f" ] || { echo "gone: $f"; rm "$2/$f"; }; done; }
gone staging/res app/TMessagesProj/src/neko/res; gone staging/over "$over"
cp -r staging/over/. "$over/" && cp -r staging/src/org/nekograph/. app/TMessagesProj/src/main/java/org/nekograph/ && cp -r staging/res/. app/TMessagesProj/src/neko/res/ && cp staging/assets/*.attheme app/TMessagesProj/src/main/assets/ && cp -r staging/test/debug/. app/TMessagesProj_AppStandalone/src/afatDebug/ && echo synced
