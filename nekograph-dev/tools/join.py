"""tools/join.py wip/fNN [--write]: puts the edits of joins.md (old and new blocks under '## file') and strings.xml into staging."""
import pathlib, re, sys
wip = pathlib.Path(sys.argv[1]); pairs = 0; src = pathlib.Path('staging/src/org/nekograph'); files = {}; bad = 0
for part in re.split(r'^## ', (wip / 'joins.md').read_text(encoding='utf-8'), flags=re.M)[1:]:
    name = part.split('\n', 1)[0].strip().strip('`')
    f = src / name
    if not f.exists(): print('NO FILE', name); bad += 1; continue
    text = files.get(f) or f.read_text(encoding='utf-8')
    for old, rest in re.findall(r'^old:?\s*\n```java\n(.*?)\n```\s*\nnew:?\s*(nothing|\n```java\n.*?\n```)', part, flags=re.M | re.S | re.I):
        new = '' if rest.lower().startswith('nothing') else re.match(r'\n```java\n(.*)\n```', rest, re.S).group(1)
        if text.count(old) != 1: print('MATCHES', text.count(old), name, '|', old[:90].replace('\n', ' / ')); bad += 1; continue
        pairs += 1; text = text.replace(old + '\n', new) if not new and old + '\n' in text else text.replace(old, new)
    for name2 in re.findall(r'`(org\.(?:nekograph|telegram)\.[\w.]+)`', part.split('```', 1)[0]):
        line = f'import {name2};\n'
        if line not in text:
            at = [m for m in re.finditer(r'^import org\.nekograph\.[^\n]+\n', text, flags=re.M) if m.group(0) < line]
            i = at[-1].end() if at else re.search(r'^import org\.', text, flags=re.M).start()
            text = text[:i] + line + text[i:]
    files[f] = text
s = pathlib.Path('staging/res/values/strings_neko.xml'); all_ = s.read_text(encoding='utf-8')
new = [l for l in (wip / 'strings.xml').read_text(encoding='utf-8').splitlines() if '<string name=' in l or '<plurals' in l or '<item' in l or '</plurals' in l]
names = re.findall(r'<string name="(\w+)"', '\n'.join(new)); twice = [n for n in names if f'name="{n}"' in all_]
print(len(files), 'files', pairs, 'edits', len(new), 'string lines, already there:', twice, 'bad:', bad)
if '--write' in sys.argv and not bad and not twice:
    for f, t in files.items(): f.write_text(t, encoding='utf-8', newline='\n')
    s.write_text(all_.replace('</resources>', '\n'.join(new) + '\n</resources>'), encoding='utf-8', newline='\n')
    for f in (wip / 'src').rglob('*.java'):
        to = pathlib.Path('staging/src') / f.relative_to(wip / 'src'); to.parent.mkdir(parents=True, exist_ok=True); to.write_bytes(f.read_bytes())
    print('written')
