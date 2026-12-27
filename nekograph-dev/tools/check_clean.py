"""Privacy check of a finished APK against docs/audit/privacy-audit.md. Usage: python tools/check_clean.py <apk>"""
import sys, re, zipfile, base64, pathlib
root = pathlib.Path(__file__).resolve().parent.parent
lines = (root / 'docs/audit/privacy-audit.md').read_text(encoding='utf-8').splitlines()
start = next(i for i, l in enumerate(lines) if l.startswith('## Build-check denylist'))
sec = lines[start:]
def row(prefix):
    i = next(i for i, l in enumerate(sec) if l.startswith(prefix)); return re.findall(r'`([^`]+)`', sec[i + 1])
pk = [p for p in row('Package prefixes') if p != 'com.google.android.gms.measurement']
hosts = row('Hosts')
z = zipfile.ZipFile(sys.argv[1]); bad = []
dex = {n: z.read(n) for n in z.namelist() if re.fullmatch(r'classes\d*\.dex', n)}
for p in pk:
    d = ('L' + p.replace('.', '/')).encode()
    # firebase-messaging links the empty interface package analytics/connector; the library itself is what must not be there
    tail = rb'/(?!connector/)' if p == 'com.google.firebase.analytics' else rb'[/;]'
    hit = [n for n, b in dex.items() if re.search(re.escape(d) + tail, b)]
    if hit: bad.append(f'package {p} in {hit[0]}')
B64 = re.compile(rb'[A-Za-z0-9+/]{16,}={0,2}')
native = [n for n in z.namelist() if n.endswith(('.so', '.js', '.json', '.xml', '.arsc'))]
for n in list(dex) + native:
    b = dex.get(n) or z.read(n); w = b.replace(b'\0', b'')
    for h in hosts:
        if h.encode() in b or (n.endswith(('.xml', '.arsc')) and h.encode() in w): bad.append(f'host {h} in {n}')
    if n in dex:
        for m in set(B64.findall(b)):
            m = m[:len(m) // 4 * 4]
            try: t = base64.b64decode(m)
            except Exception: continue
            for h in hosts:
                if h.encode() in t: bad.append(f'host {h} base64 in {n}')
mf = z.read('AndroidManifest.xml').replace(b'\0', b'')
for w in (b'permission.AD_ID', b'ACCESS_ADSERVICES'):
    if w in mf: bad.append(f'manifest {w.decode()}')
print(f'checked {len(dex)} dex, {len(native)} other files, {len(pk)} packages, {len(hosts)} hosts')
print('\n'.join(sorted(set(bad))) or 'CLEAN'); sys.exit(bool(bad))
