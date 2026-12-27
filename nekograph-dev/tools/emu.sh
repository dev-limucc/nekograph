#!/bin/bash
# Headless, silent test phones. Usage: tools/emu.sh start|stop|shot NAME|status. PHONE=2 means the second one (port 5582), 3 a third one (port 5586); stop ends all of them.
# tgtest is started so that nothing stays on it (-read-only): every start is the same phone, and it can run twice.
PORT=5580; [ "${PHONE:-1}" = 2 ] && PORT=5582; [ "${PHONE:-1}" = 3 ] && PORT=5586
# PHONE=live: the phone with the login of the owner (AVD tglive, port 5584). Everything stays on it: never wipe it, end it only with "stoplive".
[ "${PHONE:-1}" = live ] && { PORT=5584; export EMU_AVD=tglive; }
S=/c/Android/Sdk; A="$S/platform-tools/adb.exe -s emulator-$PORT"
case "$1" in
  start) timeout 20 $A shell getprop sys.boot_completed 2>/dev/null | grep -q 1 && { echo already up; exit 0; }
    # Started through WMI, not as a child of this ssh command (a child dies with it). Cold boot: a snapshot would roll the logins back.
    EMU_PORT=$PORT powershell -NoProfile -ExecutionPolicy Bypass -File C:/dev/tg-next/tools/emu_start.ps1
    for i in $(seq 110); do sleep 2; timeout 20 $A shell getprop sys.boot_completed 2>/dev/null | grep -q 1 && { echo "up after $((i*2))s"; exit 0; }; done; echo "not booted"; tail -5 /c/dev/tg-next/logs/emu-$PORT.log; exit 1;;
  # A frozen phone never answers: ask with a time limit, then end the program of that port.
  stop) for p in 5580 5582 5586; do timeout 12 "$S/platform-tools/adb.exe" -s emulator-$p emu kill </dev/null 2>/dev/null; done; sleep 3
    for p in 5580 5582 5586; do timeout 40 powershell -NoProfile -ExecutionPolicy Bypass -File C:/dev/tg-next/logs/end_phone.ps1 $p </dev/null; done; true;;
  stoplive) L="$S/platform-tools/adb.exe -s emulator-5584"; $L shell sync </dev/null 2>/dev/null; $L shell reboot -p </dev/null 2>/dev/null; for i in $(seq 20); do sleep 1; "$S/platform-tools/adb.exe" devices | grep -q emulator-5584 || { echo "live phone is off"; exit 0; }; done; $L emu kill 2>/dev/null; echo "live phone was ended";;
  shot) mkdir -p /c/dev/tg-next/shots; $A exec-out screencap -p > /c/dev/tg-next/shots/$2.png; ls -la /c/dev/tg-next/shots/$2.png;;
  status) $A shell getprop sys.boot_completed;;
esac
