"""Puts newer classes in front of those in a built test app: python tools/hot.py <apk> <zip with dex files> <new apk>. Only for tries on the test phone."""
import os, pathlib, subprocess, sys, zipfile
old, hot, new = sys.argv[1:]
TOOLS = 'C:/Android/Sdk/build-tools/36.0.0/'
raw = 'logs/hot-raw.apk'


def number(name): return int(name[7:-4] or 1)


with zipfile.ZipFile(old) as a, zipfile.ZipFile(hot) as h, zipfile.ZipFile(raw, 'w', allowZip64=True) as out:
    fresh = sorted(h.namelist(), key=number)
    dex = sorted((n for n in a.namelist() if n.startswith('classes') and n.endswith('.dex')), key=number)
    # the first one that has a class wins
    for i, (z, n) in enumerate([(h, n) for n in fresh] + [(a, n) for n in dex]):
        out.writestr('classes%s.dex' % (i + 1 if i else ''), z.read(n), zipfile.ZIP_DEFLATED, compresslevel=1)
    for i in a.infolist():
        if i.filename in dex or i.filename.startswith('META-INF/') and i.filename.endswith(('.RSA', '.SF', '.MF')): continue
        out.writestr(i.filename, a.read(i), i.compress_type, compresslevel=1)
subprocess.run([TOOLS + 'zipalign.exe', '-f', '-P', '16', '4', raw, new], check=True)
# the key of the test builds, else the phone refuses it as an update
lines = pathlib.Path('app/gradle.properties').read_text(encoding='utf-8').split('\n')
own = {k.strip(): v.strip() for k, v in (line.split('=', 1) for line in lines if '=' in line and not line.startswith('#'))}
subprocess.run([TOOLS + 'apksigner.bat', 'sign', '--ks', 'app/TMessagesProj/config/release.keystore', '--ks-pass', 'env:STORE', '--ks-key-alias', own['RELEASE_KEY_ALIAS'], '--key-pass', 'env:KEY', new],
               check=True, shell=True, env={**os.environ, 'STORE': own['RELEASE_STORE_PASSWORD'], 'KEY': own['RELEASE_KEY_PASSWORD']})
print(new, len(fresh), 'new of', len(fresh) + len(dex), 'dex files')
