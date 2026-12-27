"""python tools/side.py OUT.png "title|ours.png|telegraph.png" ...  -> pairs, ours left, Telegraph right"""
import sys
from PIL import Image, ImageDraw, ImageFont
out, pairs = sys.argv[1], [a.split('|') for a in sys.argv[2:]]
W, H, PAD, TOP = 540, 1200, 16, 84
sheet = Image.new('RGB', (PAD + len(pairs) * (2 * W + 3 * PAD), H + TOP + PAD), '#20242B')
d = ImageDraw.Draw(sheet)
big, small = (ImageFont.truetype('C:/Windows/Fonts/segoeuib.ttf', s) for s in (28, 22))
x = PAD
for title, ours, ref in pairs:
    d.text((x, 8), title, font=big, fill='white')
    for name, path, color in (('Nekograph (ours)', ours, '#7FE0A8'), ('Telegraph', ref, '#8CC4FF')):
        d.text((x, 48), name, font=small, fill=color)
        sheet.paste(Image.open(path).convert('RGB').resize((W, H), Image.LANCZOS), (x, TOP))
        x += W + PAD
    x += PAD
sheet.save(out)
print(out, sheet.size)
