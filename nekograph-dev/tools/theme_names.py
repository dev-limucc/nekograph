"""Which fields the live theme switch looks up by name, and what became of them in the shrunk build. usage: theme_names.py MAPPING"""
import re, pathlib, collections, sys
root = pathlib.Path('app/TMessagesProj/src/main/java/org')
names = collections.defaultdict(set)
rx = re.compile(r'new Class\[\]\s*\{([^}]*)\}\s*,\s*new String\[\]\s*\{([^}]*)\}'); n = 0
for f in root.rglob('*.java'):
    t = f.read_text(encoding='utf-8', errors='replace')
    if 'ThemeDescription' not in t: continue
    for c, s in rx.findall(t):
        n += 1
        for cl in re.findall(r'(\w+(?:\.\w+)*)\.class', c): names[cl.split('.')[-1]] |= set(re.findall(r'"(\w+)"', s))
cur = None; fields = collections.defaultdict(dict); seen = {}
for l in open(sys.argv[1], encoding='utf-8'):
    if l[0] == '#' or ' -> ' not in l: continue
    if l[0] != ' ':
        full, new = l.rstrip(':\n').split(' -> '); s = re.split(r'[.$]', full)[-1]; cur = s if s in names and full.startswith('org.telegram') else None
        if cur: seen[cur] = new
    elif cur and '(' not in l:
        m = re.match(r'\s+\S+ (\w+) -> (\w+)', l)
        if m: fields[cur][m[1]] = m[2]
ok = 0; lost = []; gone = []
for c, xs in sorted(names.items()):
    for x in sorted(xs):
        if x not in fields[c]: gone.append('%s.%s%s' % (c, x, '' if c in seen else ' (no such class)'))
        elif fields[c][x] == x: ok += 1
        else: lost.append('%s.%s' % (c, x))
print('by name', n, 'kept', ok, 'renamed', len(lost), 'not in the class', len(gone)); print('RENAMED', ', '.join(lost)); print('GONE', ', '.join(gone))
