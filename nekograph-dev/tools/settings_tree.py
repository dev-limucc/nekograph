"""Prints the pages of the Nekograph settings with the names on the screen, then the settings without a place. python tools/settings_tree.py [staging]"""
import pathlib, re, sys
root = pathlib.Path(sys.argv[1] if len(sys.argv) > 1 else 'staging')
names = {}
for f in root.glob('res/values/*.xml'):
    for k, v in re.findall(r'<string name="([^"]+)"[^>]*>(.*?)</string>', f.read_text(encoding='utf-8'), re.S): names[k] = v
def words(res): return names.get(res, res)
code = {f.stem: f.read_text(encoding='utf-8') for f in (root / 'src/org/nekograph').rglob('*.java')}
flat = {c: re.sub(r'\s+', ' ', t) for c, t in code.items()}
decl = {}
for c, t in flat.items():
    for m in re.finditer(r'\bSetting (\w+) = (?:[\w.]*Setting\.|Setting\.)?(\w+)\((.{0,700}?);', t):
        s = re.search(r'R\.string\.(\w+)', m[3]); k = re.search(r'"([a-z_0-9]+)"', m[3])
        decl[c, m[1]] = (k[1] if k else '?', s[1] if s else '', '() -> false' in m[3])
    for m in re.finditer(r'\bItemSet (\w+) = (.{0,400}?);', t): decl[c, m[1] + '.setting'] = ('items', (re.search(r'R\.string\.(\w+)', m[2]) or [0, ''])[1], False)
neko = flat['Neko']; start = neko.index('SettingsRegistry.add(section('); body = neko[start:]
used = set()
entries = dict(re.findall(r'\.add\("?(\w+)"?, R\.string\.(\w+)', flat['MainMenu'])); direct = []
for part in body.split('SettingsRegistry.add(section(')[1:]:
    part = part.split('; ', 1)[0] if '.group(' in part.split('; ', 1)[0] else part
    inside = re.search(r'\.inside\("(\w+)"\)', part)
    print('\n##', words(re.search(r'R\.string\.(\w+)', part)[1]), '(on the first page)' if '.inline()' in part else '', '(last row of ' + inside[1] + ')' if inside else '')
    if '.direct()' in part and not re.match(r'\w+(?:\.string\.\w+)?, Setting\.(?:open|custom)\(', part.split('.group(')[1]): direct.append(words(re.search(r'R\.string\.(\w+)', part)[1]))
    for g in part.split('.group(')[1:]:
        h = re.match(r'R\.string\.(\w+)', g); row = []
        for m in re.finditer(r'MainMenu\.open\((?:MainMenu\.)?"?(\w+)"?\)|Setting\.open\("(\w+)", R\.string\.(\w+)|\b([A-Z]\w+(?:\.[A-Z]+)?)\.(\w+(?:\.setting)?)|(?<=[ ,(])([a-z]\w+)(?=[,)])', g):
            if m[1]: row.append('> ' + words(entries[m[1]])); continue
            if m[2]: row.append('> ' + words(m[3])); continue
            if m[6]: key = ('Neko', m[6])
            elif m[4] in ('R', 'LayoutHelper'): continue
            else: key = (m[4].split('.')[0], (m[4].split('.')[1] + '.' if '.' in m[4] else '') + m[5])
            if key in decl:
                used.add(key); row.append(words(decl[key][1]) + (' [not shown]' if decl[key][2] else ''))
            elif '.' in (m[4] or ''): row.append(key[0] + '.' + key[1])
        print('  ', (words(h[1]) if h else '-') + ':', ' | '.join(row))
print('\n## WITHOUT A PLACE')
for (c, f), (k, s, off) in sorted(decl.items()):
    if (c, f) not in used: print('  ', c + '.' + f, k, '-', words(s), '[not shown]' if off else '')
print('\nopens at once but has no page:', direct or 'none')
