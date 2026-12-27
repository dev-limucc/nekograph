"""One time: the settings page hooks S1-S5 become SE1-SE5 (S belongs to the selection), Quick Links' Q1 becomes QL1. Comments only."""
import re, pathlib
J = pathlib.Path('app/TMessagesProj/src/main/java/org/telegram/ui')
def ch(path, pairs):
    p = pathlib.Path(path); b = p.read_bytes().decode('utf-8')
    for a, c, n in pairs:
        assert len(re.findall(a, b)) == n, (path, a, len(re.findall(a, b)))
        b = re.sub(a, c, b)
    p.write_bytes(b.encode('utf-8'))
ch(J/'SettingsActivity.java', [(r'NEKO:S([125])\b', r'NEKO:SE\1', 3)])
ch(J/'LinkManager.java', [(r'NEKO:S3\b', 'NEKO:SE3', 1)])
ch(J/'ProfileActivity.java', [(r'NEKO:S4\b', 'NEKO:SE4', 1)])
ch(J/'MainTabsActivity.java', [(r'NEKO:Q1\b', 'NEKO:QL1', 1)])
ch('tools/patches/p05_settings.py', [(r'NEKO:S([1-5])\b', r'NEKO:SE\1', 5)])
ch('tools/patches/p26_quick_links.py', [(r'NEKO:Q1\b', 'NEKO:QL1', 1)])
h = pathlib.Path('docs/HOOKS.md'); s = h.read_text(encoding='utf-8')
s = re.sub(r'(?m)^\| S([1-5]) (\| ui/(SettingsActivity|LinkManager|ProfileActivity))', r'| SE\1 \2', s)
s = s.replace('| Q1 | ui/MainTabsActivity.java', '| QL1 | ui/MainTabsActivity.java')
h.write_text(s, encoding='utf-8', newline='\n')
