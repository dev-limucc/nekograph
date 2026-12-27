"""walk.py OUT step step ...   One adb trip per step. Steps: t:TEXT  h:TEXT (hold)  x,y  hx,y (hold)  back  up|down (scroll)  w:SEC  s:NAME (shot)  ls:NAME (print texts)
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
shots = []
for st in sys.argv[2:]:
    if st[:2] in ('t:', 'h:') :
        q = st[2:].lower(); ns = nodes()
        hit = [n for n in ns if q in (n[0].lower(), n[1].lower())] or [n for n in ns if q in n[0].lower() or q in n[1].lower()]
        if not hit: print('NOT FOUND', st, '| on screen:', [n[0] or n[1] for n in ns][:25]); break
        b = hit[0][2]; touch((b[0] + b[2]) // 2, (b[1] + b[3]) // 2, st[0] == 'h'); time.sleep(1.2)
    elif re.fullmatch(r'h?\d+,\d+', st):
        x, y = st.lstrip('h').split(','); touch(x, y, st[0] == 'h'); time.sleep(1.2)
    elif st == 'back': run('shell', 'input keyevent 4'); time.sleep(1)
    elif st in ('up', 'down'): run('shell', 'input swipe 540 1700 540 700 350' if st == 'down' else 'input swipe 540 700 540 1700 350'); time.sleep(1)
    elif st[:2] == 'w:': time.sleep(float(st[2:]))
    elif st[:3] == 'ls:':
        print('---', st[3:])
        for t, d, b in nodes(): print(b, '|', t[:80], '|', d[:60])
    elif st[:2] == 's:':
        im = Image.open(io.BytesIO(run('exec-out', 'screencap -p'))).convert('RGB'); im.save(S + st[2:] + '.png'); shots.append(im.resize((432, 960)))
if shots:
    c = min(4, len(shots)); o = Image.new('RGB', (c * 440, (len(shots) + c - 1) // c * 968), 'red')
    for i, im in enumerate(shots): o.paste(im, (i % c * 440, i // c * 968))
    o.save(S + sys.argv[1] + '.png')
