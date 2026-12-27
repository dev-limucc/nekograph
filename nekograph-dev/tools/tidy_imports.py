"""Sorts the imports of our classes and removes the unused ones."""
import pathlib, re
GROUPS = ('android.', 'androidx.', 'org.', 'com.', 'java.')
changed = 0
for p in pathlib.Path('staging').rglob('*.java'):
    s = p.read_text(encoding='utf-8')
    found = re.findall(r'^import (static )?([\w.]+(?:\.\*)?);\n', s, re.M)
    if not found: continue
    first = s.index('import '); last = [m.end() for m in re.finditer(r'^import .*;\n', s, re.M)][-1]
    body = s[last:]
    used = lambda n: n.endswith('*') or re.search(r'\b' + n.rsplit('.', 1)[1] + r'\b', body)
    keep = sorted({(bool(a), n) for a, n in found if used(n)}, key=lambda x: x[1])
    blocks = ['\n'.join(f'import static {n};' for st, n in keep if st)]
    rest = [n for st, n in keep if not st]
    for g in GROUPS: blocks.append('\n'.join(f'import {n};' for n in rest if n.startswith(g)))
    blocks.append('\n'.join(f'import {n};' for n in rest if not n.startswith(GROUPS)))
    new = s[:first] + '\n\n'.join(b for b in blocks if b) + '\n' + body
    if new != s: p.write_text(new, encoding='utf-8', newline='\n'); changed += 1
print('tidied', changed)
