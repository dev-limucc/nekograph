"""Is Telegram's old logo still in the app? python tools/logo_check.py <apk>: every picture of staging/over must be in it, and none of those it replaces. Files are compared by what they hold, drawings by their longest path."""
import hashlib, pathlib, re, sys, zipfile
OVER, OFFICIAL, MODULE = pathlib.Path('staging/over'), pathlib.Path('app/TMessagesProj/src/main/res'), pathlib.Path('app/TMessagesProj_AppStandalone/src/main/res')
SKIP = ('values',)
def plain(b): return b.replace(b'\r\n', b'\n')
def path(p):
    found = re.findall(r'pathData="([^"]+)"', p.read_text(encoding='utf-8'))
    return max(found, key=len) if found else None
with zipfile.ZipFile(sys.argv[1]) as z: held = {n: z.read(n) for n in z.namelist() if n.startswith('res/')}
sums = {hashlib.sha1(plain(b)).hexdigest() for b in held.values()}
drawings = b'\0'.join(b for b in held.values() if b[:4] == b'\x03\x00\x08\x00')
def inside(p):
    if p.suffix != '.xml': return hashlib.sha1(plain(p.read_bytes())).hexdigest() in sums
    d = path(p)
    return d is not None and (d.encode('utf-8') in drawings or d.encode('utf-16-le') in drawings)
ours = [p for p in OVER.rglob('*') if p.is_file() and not p.parent.name.startswith(SKIP) and (p.suffix != '.xml' or path(p))]
names = {(p.parent.name.split('-')[0], p.stem) for p in ours}
old = [p for p in OFFICIAL.rglob('*') if p.is_file() and (p.parent.name.split('-')[0], p.stem) in names and (p.suffix != '.xml' or path(p))]
old += [p for p in MODULE.rglob('*_launcher_sa*') if p.is_file() and p.suffix != '.xml']
new = {hashlib.sha1(plain(p.read_bytes())).hexdigest() for p in ours}
old = [p for p in old if hashlib.sha1(plain(p.read_bytes())).hexdigest() not in new]
missing, left = [p for p in ours if not inside(p)], [p for p in old if inside(p)]
print(f'{len(ours)} pictures of ours, {len(old)} old ones')
print('ok: ours are all in it' if not missing else 'FAIL not in it: ' + ' '.join(f'{p.parent.name}/{p.name}' for p in missing))
print('ok: none of the old ones is left' if not left else 'FAIL the old logo is still there: ' + ' '.join(f'{p.parent.name}/{p.name}' for p in left))
sys.exit(bool(missing or left))
