"""Taps spots one after another and says whether the picture of a region changed: taps.py x0,y0,x1,y1 x,y x,y ..."""
import io, os, subprocess, sys, time
from PIL import Image, ImageChops
ADB = ['C:/Android/Sdk/platform-tools/adb.exe', '-s', __import__('os').environ.get('ANDROID_SERIAL', 'emulator-5580')]
box = tuple(map(int, sys.argv[1].split(',')))
def shot():
    raw = subprocess.run(ADB + ['exec-out', 'screencap', '-p'], stdin=subprocess.DEVNULL, capture_output=True, timeout=15).stdout
    return Image.open(io.BytesIO(raw)).convert('L').crop(box)
before = shot()
for p in sys.argv[2:]:
    x, y = p.split(',')
    subprocess.run(ADB + ['shell', 'input', 'swipe', x, y, x, y, os.environ.get('HOLD', '80')], stdin=subprocess.DEVNULL, timeout=15)
    time.sleep(float(os.environ.get("GAP", "1")))
    now = shot()
    d = sum(1 for v in ImageChops.difference(before, now).getdata() if v > 60)
    print(p, 'CHANGED' if d > 60 else 'same', d, flush=True)
    before = now
