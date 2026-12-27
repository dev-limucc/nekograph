"""crawl_settings.py: opens every page of Telegraph Settings, scrolls to its end, saves pictures and texts. Changes nothing.
(first part copied from walk.py)
walk.py OUT step step ...   One adb trip per step. Steps: t:TEXT  h:TEXT (hold)  x,y  hx,y (hold)  back  up|down (scroll)  w:SEC  s:NAME (shot)  ls:NAME (print texts)
Shots land in shots/NAME.png and side by side in shots/OUT.png. Stops at the first text that is not found."""
import io, re, subprocess, sys, time
import xml.etree.ElementTree as ET
from PIL import Image
ADB = ['C:/Android/Sdk/platform-tools/adb.exe', '-s', __import__('os').environ.get('ANDROID_SERIAL', 'emulator-5580')]; S = 'C:/dev/tg-next/shots/'
def run(*a): return subprocess.run([*ADB, *a], capture_output=True, timeout=40).stdout
def nodes():
    for _ in range(3):
        r = nodes1()
        if r: return r
    return []
def nodes1():
    xml = run('exec-out', 'rm -f /sdcard/u.xml; uiautomator dump /sdcard/u.xml >/dev/null; cat /sdcard/u.xml').decode('utf-8', 'replace'); out = []
    try: root = ET.fromstring(xml[xml.index('<?xml'):xml.rindex('</hierarchy>') + 12])
    except (ValueError, ET.ParseError): return []
    for n in root.iter('node'):
        t = n.get('text') or ''; d = n.get('content-desc') or ''
        b = list(map(int, re.findall(r'-?\d+', n.get('bounds'))))
        if t or d: out.append((t.replace('\n', ' / '), d.replace('\n', ' / '), b))
    return out
def touch(x, y, hold): run('shell', f'input swipe {x} {y} {x} {y} 750' if hold else f'input tap {x} {y}')

import os
OUT = 'C:/dev/tg-next/docs/live/settings/'; os.makedirs(OUT, exist_ok=True)
FRAME = {'Go back', 'Web tabs', 'More options', 'Search Telegraph Settings', 'Search'}
def shot(name):
    im = Image.open(io.BytesIO(run('exec-out', 'screencap -p'))).convert('RGB').resize((432, 960)); im.save(OUT + name + '.jpg', quality=82); return im
def swipe(up=False): run('shell', 'input swipe 540 1900 540 700 400' if not up else 'input swipe 540 600 540 2100 200'); time.sleep(.9)
def title(ns): return next((n[0] for n in ns if n[0] and 140 <= n[2][1] <= 175 and n[2][3] <= 265), '')
def go(name):
    for turn in range(2):
        for n in nodes():
            if n[0] == name and n[2][1] > 280 and n[2][3] < 2330: touch((n[2][0] + n[2][2]) // 2, (n[2][1] + n[2][3]) // 2, False); time.sleep(1.4); return True
        swipe(up=turn == 1)
    return False
for page in sys.argv[1:]:
    ns = nodes()
    if title(ns) != 'Telegraph Settings': print('NOT ON THE ROOT PAGE, stop:', title(ns)); break
    swipe(up=True)
    if not go(page): print(page, ': NOT FOUND'); continue
    lines, k = [], 0
    while k < 9:
        ns = nodes(); new = []
        for t, d, b in ns:
            for x in (t, d):
                x = x.strip()
                if x and x not in FRAME and x not in lines and b[1] > 280: lines.append(x); new.append(x)
        if k and not new: break
        shot(f"{page.replace(' ', '_').replace('&', 'and')}_{k}"); k += 1; swipe()
    open(OUT + page.replace(' ', '_').replace('&', 'and') + '.txt', 'w', encoding='utf-8').write(f'# {page}  (title on screen: {title(ns)})\n' + '\n'.join(lines) + '\n')
    print(f'{page}: {k} screens, {len(lines)} texts, title "{title(ns)}"', flush=True)
    for _ in range(3):
        if title(nodes()) == 'Telegraph Settings': break
        run('shell', 'input keyevent 4'); time.sleep(1)
