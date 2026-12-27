"""tap.py TEXT|x,y [hold]  - taps the element whose text or description contains TEXT on the test phone.  tap.py ls - lists all."""
import re, subprocess, sys
ADB = 'C:/Android/Sdk/platform-tools/adb.exe'
def sh(*a): return subprocess.run([ADB, 'shell', *a], capture_output=True, timeout=40).stdout.decode('utf-8', 'replace')
what = sys.argv[1]; hold = 'hold' in sys.argv[2:]
m = re.fullmatch(r'(\d+),(\d+)', what)
if m: x, y = map(int, m.groups())
else:
    sh('uiautomator', 'dump', '/sdcard/u.xml'); xml = sh('cat', '/sdcard/u.xml'); found = []
    for n in re.findall(r'<node [^>]*>', xml):
        t = re.search(r' text="([^"]*)"', n).group(1); d = re.search(r'content-desc="([^"]*)"', n).group(1)
        b = list(map(int, re.search(r'bounds="\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]"', n).groups()))
        if t or d: found.append((t, d, b))
    if what == 'ls':
        for t, d, b in found: print(b, '|', t[:70].replace('&#10;', ' / '), '|', d[:70].replace('&#10;', ' / '))
        sys.exit()
    hit = [f for f in found if what.lower() in (f[0], f[1]) or what.lower() in f[0].lower() or what.lower() in f[1].lower()]
    if not hit: print('not found:', what); sys.exit(1)
    b = hit[0][2]; x, y = (b[0] + b[2]) // 2, (b[1] + b[3]) // 2
sh('input', *(['swipe', str(x), str(y), str(x), str(y), '750'] if hold else ['tap', str(x), str(y)])); print('hold' if hold else 'tap', x, y)
