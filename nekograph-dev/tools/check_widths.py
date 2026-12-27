"""Names of settings that do not fit into their row, in our three languages. python tools/check_widths.py Roboto-Regular.ttf [staging] [width of the screen in dp]"""
import pathlib, re, sys
from PIL import ImageFont
root = pathlib.Path(sys.argv[2] if len(sys.argv) > 2 else 'staging'); screen = int(sys.argv[3]) if len(sys.argv) > 3 else 393
font = ImageFont.truetype(sys.argv[1], 160)
def wide(text): return font.getlength(re.sub(r"\\(['\"])", r'\1', text).replace('&amp;', '&')) / 10
def read(folder): return dict(re.findall(r'<string name="(\w+)"[^>]*>(.*?)</string>', (root / 'res' / folder / 'strings_neko.xml').read_text(encoding='utf-8'), re.S))
words = {lang: read(folder) for lang, folder in (('en', 'values'), ('ru', 'values-ru'), ('uz', 'values-uz'))}
CARD = 24
found = 0
for f in sorted((root / 'src/org/nekograph').rglob('*.java')):
    t = re.sub(r'\s+', ' ', f.read_text(encoding='utf-8'))
    for m in re.finditer(r'Setting\.(toggle|pick|open|action|slider|text|color|flags|custom)\("(\w+)", R\.string\.(\w+)(.{0,700}?)(?:;|(?=Setting\.(?:toggle|pick|open|action|slider|text|color|flags|custom)\())', t):
        kind, key, name, rest = m.groups()
        if '() -> false' in rest or '.view(' in rest or '.slide(' in rest: continue
        info = '.info(' in rest; options = re.findall(r'R\.string\.(\w+)', rest.split('.info(')[0].split(').')[0]) if kind == 'pick' else []
        for lang, w in words.items():
            title = w.get(name)
            if not title: continue
            if kind == 'toggle': room, need = screen - CARD - (103 if info else 91), wide(title)
            elif kind in ('pick', 'flags') and '.aside(' not in rest or info: room, need = screen - CARD - 42, wide(title)
            else:
                room = screen - CARD - 94
                need = wide(title) + max([min(wide(w.get(o, '')), screen / 2.5) for o in options] or [0]) + (8 if options else 0)
            if need > room: found += 1; print(f'{need - room:4.0f} dp too long  {lang}  {key}: {title}' + (f'  [{max(options, key=lambda o: wide(w.get(o, "")))}]' if options and '.aside(' in rest else ''))
print(found, 'names are too long for a screen of', screen, 'dp')
