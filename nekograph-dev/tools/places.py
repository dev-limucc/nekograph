"""Sheets of the pictures that finger_test.sh took: python tools/places.py light|dark [<pictures a sheet>] writes logs/finger/sheet-<light|dark>-<n>.png; BOOK=logs/finger1 for one half"""
import os, pathlib, sys
from PIL import Image, ImageDraw, ImageFont
kind = sys.argv[1]; many = int(sys.argv[2]) if len(sys.argv) > 2 else 18
B = pathlib.Path(os.environ.get('BOOK', 'logs/finger')); W, H, ROW, TEXT = 250, 556, 6, 34
for old in B.glob('sheet-%s-*.png' % kind): old.unlink()
looks = {}; number = {}
for line in (B / 'book.txt').read_text(encoding='utf-8', errors='replace').splitlines():
    part = line.split('\t')
    if part[0] != 'place': continue
    scene = part[1].split(' ')[0]; number[scene] = number.get(scene, 0) + 1
    looks['%s~%03d' % (scene.replace(':', '_'), number[scene])] = part[1].split(' ')[1] + ' ' + part[2]
files = sorted((B / kind).glob('*.jpg')); font = ImageFont.truetype('C:/Windows/Fonts/segoeui.ttf', 11)
for n in range(0, len(files), many):
    some = files[n:n + many]; rows = -(-len(some) // ROW)
    sheet = Image.new('RGB', (ROW * (W + 8) + 8, rows * (H + TEXT + 8) + 8), '#8a8f98'); d = ImageDraw.Draw(sheet)
    for i, f in enumerate(some):
        x, y = 8 + i % ROW * (W + 8), 8 + i // ROW * (H + TEXT + 8)
        text = f.stem + ' ' + looks.get(f.stem, ''); d.text((x, y), text[:44], fill='white', font=font); d.text((x, y + 15), text[44:90], fill='white', font=font)
        sheet.paste(Image.open(f).convert('RGB').resize((W, H), Image.LANCZOS), (x, y + TEXT))
    sheet.save(B / ('sheet-%s-%02d.png' % (kind, n // many + 1)))
print(len(files), 'pictures')
