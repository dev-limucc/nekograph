"""The Nekograph logo as exact geometry: a cat's head whose nose is a paper plane. Straight lines joined by tangent arcs.
The axis of symmetry is x = 0: only the right half is written down, the left one is its mirror. y grows downwards."""
from math import atan2, ceil, cos, hypot, pi, sin, sqrt, tan

# corners before rounding: (x, y, radius)
HEAD = [(16, -27, 8), (41, -47, 6.5), (43.5, 15, 30)]                      # brow, ear, cheek
CHIN = (0, 47, 46)
TIP, WING, NOTCH = (0, -14, 2.4), (19.5, 24, 2.8), (0, 15.5, 2)           # the plane

mirror = lambda c: (-c[0],) + tuple(c[1:])

def rounded(points):
    """points: (x, y, r) in order -> segments [('L',p)|('A',r,sweep,p)], first is the start point"""
    out = []; n = len(points)
    for i in range(n):
        (px, py, *_), (x, y, r), (qx, qy, *_) = points[i - 1], points[i], points[(i + 1) % n]
        a, b = hypot(px - x, py - y), hypot(qx - x, qy - y)
        u, v = ((px - x) / a, (py - y) / a), ((qx - x) / b, (qy - y) / b)
        ang = atan2(abs(u[0] * v[1] - u[1] * v[0]), u[0] * v[0] + u[1] * v[1])
        d = r / tan(ang / 2)
        assert d < a and d < b, (i, d, a, b)
        s, e = (x + u[0] * d, y + u[1] * d), (x + v[0] * d, y + v[1] * d)
        out += [('L', s), ('A', r, 1 if u[0] * v[1] - u[1] * v[0] < 0 else 0, e)]
    return out

def head(): return rounded(HEAD + [CHIN] + [mirror(c) for c in reversed(HEAD)])

def plane(hole=False):
    """As a hole it runs the other way round, so that it is cut out in every renderer."""
    points = [TIP, WING, NOTCH, mirror(WING)]
    return rounded(points[::-1] if hole else points)

def arc(p, r, sweep, e):
    """centre, first and last angle"""
    dx, dy = e[0] - p[0], e[1] - p[1]; q = hypot(dx, dy); h = sqrt(max(0, r * r - q * q / 4)); k = 1 if sweep else -1
    cx, cy = (p[0] + e[0]) / 2 - k * dy / q * h, (p[1] + e[1]) / 2 + k * dx / q * h
    a, b = atan2(p[1] - cy, p[0] - cx), atan2(e[1] - cy, e[0] - cx)
    return cx, cy, a, b + (2 * pi if sweep and b < a else -2 * pi if not sweep and b > a else 0)

def flatten(segs, step=1.5):
    pts = []
    for s in segs:
        if s[0] == 'L': pts.append(s[1]); continue
        cx, cy, a, b = arc(pts[-1], *s[1:]); n = max(2, int(abs(b - a) * s[1] / step))
        pts += [(cx + s[1] * cos(a + (b - a) * t / n), cy + s[1] * sin(a + (b - a) * t / n)) for t in range(1, n + 1)]
    return pts

def knots(segs):
    """The same outline as Bezier knots [point, handle in, handle out]; the handles count from the point."""
    out = []
    for s in segs:
        if s[0] == 'L': out.append([s[1], (0, 0), (0, 0)]); continue
        r = s[1]; cx, cy, a, b = arc(out[-1][0], *s[1:]); n = ceil(abs(b - a) / (pi / 2) - 1e-9); step = (b - a) / n; h = 4 / 3 * tan(step / 4) * r
        for i in range(n):
            t = a + step * (i + 1)
            out[-1][2] = (-h * sin(t - step), h * cos(t - step)); out.append([(cx + r * cos(t), cy + r * sin(t)), (h * sin(t), -h * cos(t)), (0, 0)])
    return out

_xs, _ys = zip(*flatten(head(), .2))
WIDTH, HEIGHT, CY = max(_xs) - min(_xs), max(_ys) - min(_ys), (max(_ys) + min(_ys)) / 2

def place(size, width):
    """Scale and offset that put the logo, its head this wide, into the middle of a size x size canvas."""
    k = width / WIDTH; return k, size / 2, size / 2 - CY * k

num = lambda v, nd=3: ('%.*f' % (nd, v)).rstrip('0').rstrip('.').replace('-0', '0') if abs(v) < 10 ** -nd else ('%.*f' % (nd, v)).rstrip('0').rstrip('.')

def path(segs, k, ox, oy):
    P = lambda p: num(p[0] * k + ox) + ',' + num(p[1] * k + oy)
    out = 'M' + P(segs[0][1])
    for s in segs[1:]: out += ('L' + P(s[1])) if s[0] == 'L' else f'A{num(s[1] * k)},{num(s[1] * k)} 0 0 {s[2]} {P(s[3])}'
    return out + 'Z'

def curve(segs, k, ox, oy):
    """The path without arcs, for readers and animations that know only M, L, C and Z."""
    P = lambda p, h=(0, 0): num((p[0] + h[0]) * k + ox) + ',' + num((p[1] + h[1]) * k + oy)
    ks = knots(segs); out = 'M' + P(ks[0][0])
    for (p, _, o), (q, i, _) in zip(ks, ks[1:]): out += 'L' + P(q) if o == i == (0, 0) else 'C' + P(p, o) + ' ' + P(q, i) + ' ' + P(q)
    return out + 'Z'
