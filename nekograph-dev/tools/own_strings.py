"""Texts of another Telegram app that official Telegram and we do not have: own_strings.py APK OUT"""
import glob, re, subprocess, sys
aapt = sorted(glob.glob('C:/Android/Sdk/build-tools/*/aapt2.exe'))[-1]
out = subprocess.run([aapt, 'dump', 'resources', sys.argv[1]], capture_output=True).stdout.decode('utf-8', 'replace')
known = set(re.findall(r'<string name="(\w+)"', open('app/TMessagesProj/src/main/res/values/strings.xml', encoding='utf-8').read()))
own, name = {}, None
for line in out.split('\n'):
    m = re.match(r'\s*resource 0x\w+ string/(\S+)', line)
    if m or 'resource 0x' in line: name = m.group(1) if m else None; continue
    m = re.match(r'\s*\(\) "(.*)"', line)
    if name and m and name not in known: own[name] = m.group(1)
open(sys.argv[2], 'w', encoding='utf-8').write('\n'.join(f'{k}\t{v}' for k, v in sorted(own.items())))
print(len(own))
