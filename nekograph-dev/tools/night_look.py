"""For nightlive_test.sh: the places where two pictures differ, cut out and set side by side. usage: night_look.py <picture a> <picture b> [more pairs] -> shots/look.png"""
import sys
from PIL import Image, ImageChops
CELL, EDGE = 40, 60


def boxes(a, b):
    d = ImageChops.difference(a, b); r, g, bl = d.split()
    m = ImageChops.lighter(ImageChops.lighter(r, g), bl).point(lambda v: 255 if v > 28 else 0)
    m.paste(0, (0, 0, m.width, 130))
    small = m.resize((m.width // CELL, m.height // CELL), Image.BOX); px = small.load()
    left = {(x, y) for y in range(small.height) for x in range(small.width) if px[x, y] > 12}; out = []
    while left:
        todo = [left.pop()]; part = list(todo)
        while todo:
            x, y = todo.pop()
            for n in [(x + i, y + j) for i in (-2, -1, 0, 1, 2) for j in (-1, 0, 1)]:
                if n in left: left.remove(n); todo.append(n); part.append(n)
        xs, ys = [p[0] for p in part], [p[1] for p in part]
        out.append((max(0, min(xs) * CELL - EDGE), max(0, min(ys) * CELL - EDGE), min(a.width, (max(xs) + 1) * CELL + EDGE), min(a.height, (max(ys) + 1) * CELL + EDGE)))
    return sorted(out, key=lambda box: box[1])[:4]


rows = []
for i in range(1, len(sys.argv) - 1, 2):
    a, b = (Image.open('shots/%s.png' % n).convert('RGB') for n in sys.argv[i:i + 2])
    for box in boxes(a, b):
        box = (box[0], box[1], min(box[2], box[0] + 520), min(box[3], box[1] + 300))
        rows.append((a.crop(box), b.crop(box)))
        print(sys.argv[i], box)
if not rows: sys.exit('no place differs')
sheet = Image.new('RGB', (1060, sum(r[0].height + 10 for r in rows)), (255, 0, 255))
y = 0
for a, b in rows:
    sheet.paste(a, (0, y)); sheet.paste(b, (540, y)); y += a.height + 10
sheet.save('shots/look.png')
