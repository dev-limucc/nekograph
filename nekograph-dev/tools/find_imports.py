"""Names our classes use without importing them, judged by what our other classes import."""
import pathlib, re, collections
files = {p: p.read_text(encoding='utf-8') for p in pathlib.Path('staging').rglob('*.java')}
known = collections.defaultdict(set)
for s in files.values():
    for n in re.findall(r'^import ([\w.]+);', s, re.M): known[n.rsplit('.', 1)[1]].add(n)
for p, s in files.items(): known[p.stem].add(re.search(r'^package ([\w.]+);', s, re.M).group(1) + '.' + p.stem)
missing = 0
for p, s in files.items():
    package = re.search(r'^package ([\w.]+);', s, re.M).group(1)
    have = {n.rsplit('.', 1)[1] for n in re.findall(r'^import (?:static )?([\w.]+);', s, re.M)} | {q.stem for q in p.parent.glob('*.java')}
    body = re.sub(r'^import .*$', '', s, flags=re.M)
    body = re.sub(r'/\*.*?\*/|//[^\n]*|"(?:\\.|[^"\\])*"', ' ', body, flags=re.S)
    own = set(re.findall(r'\b(?:class|interface|enum|record)\s+(\w+)', body))
    for name in sorted(set(re.findall(r'(?<![.\w])([A-Z]\w*[a-z]\w*)\b', body)) - have - own):
        if name in known and not any(n.rsplit('.', 1)[0] == package for n in known[name]):
            print(f'{p}: {name} ({", ".join(sorted(known[name]))})'); missing += 1
print('missing imports', missing)
