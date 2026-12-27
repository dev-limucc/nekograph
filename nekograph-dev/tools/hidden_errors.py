"""Errors that the app caught and kept to itself during the tests (LOGS=1 bash tools/run_tests.sh ...), each once, with readable names.
python tools/hidden_errors.py <mapping.txt or -> <test>..."""
import collections, pathlib, re, subprocess, sys, tempfile
mapping, tests = sys.argv[1], sys.argv[2:]
LINE = re.compile(r'^\w/System\.err\(\s*\d+\): (.*)$')
seen = collections.OrderedDict()
def close(block, test):
    if not block: return
    frames = [l for l in block if l.lstrip().startswith('at ')]
    key = (re.sub(r'0x[0-9a-f]+|\d{3,}|@\w+', '#', block[0])[:90], tuple(f.strip() for f in frames[:4]))
    one = seen.setdefault(key, [0, block[:14], []]); one[0] += 1
    if test not in one[2]: one[2].append(test)
for test in tests:
    f = pathlib.Path('logs') / f'err-{test}.txt'; block = []
    if not f.exists(): print('no log of', test); continue
    for raw in f.read_text(encoding='utf-8', errors='replace').splitlines():
        m = LINE.match(raw)
        if not m: continue
        l = m[1]
        if not l.lstrip().startswith(('at ', 'Caused by', '...', 'Suppressed')) and re.match(r'[\w.$]+(Exception|Error|Throwable)\b', l): close(block, test); block = []
        block.append(l)
    close(block, test)
text = '\n\n'.join(f'##{n}\n' + '\n'.join(b) for n, (c, b, t) in enumerate(seen.values()))
if mapping != '-' and seen:
    with tempfile.NamedTemporaryFile('w', suffix='.txt', delete=False, encoding='utf-8') as t: t.write(text)
    r = subprocess.run(['C:/Android/Sdk/cmdline-tools/latest/bin/retrace.bat', mapping, t.name], capture_output=True, text=True, encoding='utf-8', errors='replace')
    pathlib.Path(t.name).unlink(); text = r.stdout if '##0' in r.stdout else text + '\n(names not translated: ' + r.stderr[-300:] + ')'
parts = re.split(r'^##(\d+)\n', text, flags=re.M)[1:]
infos = list(seen.values())
for n, body in zip(parts[::2], parts[1::2]):
    c, _, where = infos[int(n)]; lines = [l.rstrip() for l in body.splitlines() if l.strip()]
    frames = [l for l in lines if l.lstrip().startswith('at ')]; ours = [l for l in frames if 'org.nekograph' in l]
    print(f'{c}x in {" ".join(where)}: {lines[0][:170]}')
    for l in (ours[:2] or frames[:3]): print('     ' + l.strip()[:150])
print(len(seen), 'different hidden errors')
