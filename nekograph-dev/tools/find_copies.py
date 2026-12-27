"""Blocks of 6+ equal lines that stand in more than one place of our own code."""
import pathlib, re, collections
N = 6
where = collections.defaultdict(list)
for f in sorted(pathlib.Path('staging/src/org/nekograph').rglob('*.java')):
    lines = [(i, l.strip()) for i, l in enumerate(f.read_text(encoding='utf-8').split('\n'), 1)]
    lines = [(i, l) for i, l in lines if len(l) > 3 and not re.match(r'import |package |//|\*|/\*|@Override', l)]
    for k in range(len(lines) - N + 1):
        where['\n'.join(l for _, l in lines[k:k + N])].append((f.name, lines[k][0]))
last = {}
for text, places in where.items():
    if len(places) < 2: continue
    key = tuple(p[0] for p in places)
    if last.get(key, -9) >= places[0][1] - 3: last[key] = places[0][1]; continue
    last[key] = places[0][1]
    print(' = '.join(f'{n}:{l}' for n, l in places), '|', text.split('\n')[0][:90])
