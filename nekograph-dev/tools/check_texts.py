"""The phone build throws all Android texts away; a text has to come from LocaleController. Lists our lines and hooks that ask Android for one by its number.
python tools/check_texts.py <staging/src/org/nekograph> [<app/.../org/telegram>]"""
import pathlib, re, sys
ASKS = re.compile(r'\b(?:[cC]ontext|[aA]ctivity|applicationContext|service|this|get(?:Context|ParentActivity|Resources|BaseContext|ApplicationContext)\(\))\.get(?:String|Text)\(\s*R\.string'
                  r'|makeText\((?:[^;"]*?),\s*R\.string|\.set(?:Text|Title|Message|Hint|ContentDescription|ContentTitle|ContentText|Ticker|Summary|ShortLabel|LongLabel)\(\s*R\.string|getQuantityString\(|getIdentifier\(')
# in a class that is a Context a bare getString() is Android's, whatever is imported
CONTEXT = re.compile(r'\bextends\s+(?:[\w.]+\.)?(?:\w*Service|\w*Application|Activity|FragmentActivity|BasePermissionsActivity|LaunchActivity|Context\w*Wrapper)\b')
BARE = re.compile(r'(?<![\w.])get(?:String|Text)\(')
bad = 0
for i, root in enumerate(sys.argv[1:3]):
    for f in sorted(pathlib.Path(root).rglob('*.java')):
        text = f.read_bytes().decode('utf-8', 'replace'); trap = CONTEXT.search(text)
        for n, line in enumerate(text.splitlines(), 1):
            if (i == 0 or 'NEKO:' in line) and (ASKS.search(line) or trap and BARE.search(line)): bad += 1; print(f'{f}:{n}: {line.strip()[:160]}')
print(f'texts asked from Android: {bad}')
sys.exit(bool(bad))
