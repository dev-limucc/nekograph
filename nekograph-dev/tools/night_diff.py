"""For nightlive_test.sh: where does a page that changed its colours while open differ from the same page opened afresh? usage: night_diff.py <page>... ; night_diff.py is <picture> dark|light says whether a picture shows that mode"""
import sys
from PIL import Image, ImageChops
CELL = 40
def differs(a, b):
    a, b = (Image.open('shots/%s.png' % n).convert('RGB') for n in (a, b))
    d = ImageChops.difference(a, b).convert('RGB'); r, g, bl = d.split()
    m = ImageChops.lighter(ImageChops.lighter(r, g), bl).point(lambda v: 255 if v > 28 else 0)
    m.paste(0, (0, 0, m.width, 130))
    small = m.resize((m.width // CELL, m.height // CELL), Image.BOX); px = small.load()
    return [(x, y) for y in range(small.height) for x in range(small.width) if px[x, y] > 12]
def places(cells):
    """neighbouring cells as one place"""
    left = set(cells); out = []
    while left:
        todo = [left.pop()]; part = list(todo)
        while todo:
            x, y = todo.pop()
            for n in [(x + i, y + j) for i in (-2, -1, 0, 1, 2) for j in (-1, 0, 1)]:
                if n in left: left.remove(n); todo.append(n); part.append(n)
        xs, ys = [p[0] for p in part], [p[1] for p in part]
        out.append((len(part), min(xs) * CELL, min(ys) * CELL, (max(xs) + 1) * CELL, (max(ys) + 1) * CELL))
    return sorted(out, reverse=True)
if sys.argv[1] == 'is':
    px = sorted(Image.open('shots/%s.png' % sys.argv[2]).convert('L').resize((54, 120)).tobytes())
    sys.exit(0 if (px[len(px) // 2] < 110) == (sys.argv[3] == 'dark') else 1)
def moves(page, place):
    """by itself: the cursor in the field, and the picture of the camera in the attach sheet"""
    _, x0, y0, x1, y1 = place
    return x1 - x0 == CELL and x0 == 120 and y1 - y0 <= 2 * CELL and y0 >= 1600 or page == 'k-attach' and x1 <= 360 and y0 >= 1200 and y1 <= 1760
for p in (q.replace(':', '-').replace('/', '-') for q in sys.argv[1:]):
    for what, a, b in (('turned dark', 2, 3), ('turned light', 4, 1)):
        c = differs('nl-%s-%d' % (p, a), 'nl-%s-%d' % (p, b))
        c = [one for one in places(c) if not moves(p, one)]
        if not c: print('ok: %s %s' % (p, what)); continue
        print('FAIL %s %s: %d places, %s' % (p, what, len(c), '; '.join('%d..%d x %d..%d' % (x0, x1, y0, y1) for _, x0, y0, x1, y1 in c[:6])))
