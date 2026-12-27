"""python tools/merge_hooks.py <new register> : takes over the register of the merged parts; rows that only this machine has stay."""
import pathlib, re, sys
here = pathlib.Path('docs/HOOKS.md'); GONE = {'VG77', 'VG78'}
def rows(t): return {m[1]: l for l in t.split('\n') if (m := re.match(r'\| (\w+) \|', l))}
old = here.read_bytes().decode('utf-8').replace('\r\n', '\n'); new = pathlib.Path(sys.argv[1]).read_bytes().decode('utf-8').replace('\r\n', '\n')
a, b = rows(old), rows(new); only = [i for i in a if i not in b and i not in GONE]
here.write_bytes((new.rstrip('\n') + '\n' + ''.join(a[i] + '\n' for i in only)).encode('utf-8'))
print('rows', len(b) + len(only), 'only here:', only)
