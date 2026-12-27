"""Launcher icons: ten Nekograph icons from tools/icon replace Telegram's; run after p02."""
import json, re, shutil, subprocess, sys, pathlib
from patchlib import Patch
ROOT = pathlib.Path(sys.argv[1]); HERE = pathlib.Path(__file__).resolve().parent.parent
OUT = HERE.parent / 'staging/icon/out'
subprocess.run([sys.executable, 'make_icons.py', str(OUT)], cwd=HERE / 'icon', check=True)
icons = json.loads((OUT / 'icons.json').read_text()); first = next(iter(icons))
x = Patch(ROOT); J = 'TMessagesProj/src/main/java/org/telegram/ui/'; M = 'TMessagesProj/src/main/AndroidManifest.xml'
comp = lambda i: 'DefaultIcon' if i == first else 'Neko' + i.capitalize() + 'Icon'
# --- the picker's list
p = J + 'LauncherIconController.java'; s = x.load(p); nl = '\r\n' if '\r\n' in s else '\n'
a, b = s.index('        DEFAULT("DefaultIcon"'), s.index('        public final String key;')
rows = [f'        {"DEFAULT" if i == first else i.upper()}("{comp(i)}", R.drawable.neko_icon_{i}_bg, R.drawable.neko_icon_{i}_fg, R.string.NekoIcon{i.capitalize()})' for i in icons]
x.files[p] = s[:a] + (',' + nl).join(rows) + ';' + nl + nl + s[b:]
# --- one launcher alias per icon
s = x.load(M); nl = '\r\n' if '\r\n' in s else '\n'
blocks = list(re.finditer(r'[ \t]*<activity-alias\b.*?</activity-alias>\s*?\n', s, re.S))
mine = [m for m in blocks if re.search(r'org\.telegram\.messenger\.(Default|Vintage|Aqua|Premium|Turbo|Nox)Icon"', m.group())]
if len(mine) != 6: x.fails.append(f'{M}: expected 6 icon aliases, found {len(mine)}')
else:
    alias = '''        <activity-alias
            android:enabled="%s"
            android:name="org.telegram.messenger.%s"
            android:targetActivity="org.telegram.ui.LaunchActivity"
            android:icon="@mipmap/neko_icon_%s"
            android:roundIcon="@mipmap/neko_icon_%s"
            android:exported="true">

            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
                <category android:name="android.intent.category.MULTIWINDOW_LAUNCHER" />
            </intent-filter>
            <meta-data android:name="android.app.shortcuts" android:resource="@xml/shortcuts" />
        </activity-alias>
'''
    text = '\n'.join(alias % ('true' if i == first else 'false', comp(i), i, i) for i in icons).replace('\n', nl)
    for n, m in reversed(list(enumerate(mine))): s = s[:m.start()] + (text if n == 0 else '') + s[m.end():]
    x.files[M] = s
for f in ('TMessagesProj_AppStandalone/src/main/res/mipmap-anydpi-v26/ic_launcher_sa.xml', 'TMessagesProj/src/main/res/mipmap-anydpi-v26/ic_launcher.xml', 'TMessagesProj/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml'):
    x.load(f); x.files[f] = (OUT / f'res/mipmap-anydpi-v26/neko_icon_{first}.xml').read_text(encoding='utf-8')
if x.finish():
    res = ROOT / 'TMessagesProj/src/neko/res'
    shutil.copytree(OUT / 'res', res, dirs_exist_ok=True)
    (res / 'values').mkdir(parents=True, exist_ok=True)
