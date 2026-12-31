"""Puts the official files back to the commit BASE of app/, the last one without the patches from p153 on, and applies the patches to them again, in the order of their numbers. python tools/again.py <first number> ; a copy of what was there before goes to logs/again.diff"""
import pathlib, re, subprocess, sys
first = int(sys.argv[1]); app = pathlib.Path('app'); BASE = '1afcb5ef'; ELSEWHERE = {163}
OFFICIAL = ['TMessagesProj/src/main/java/org/telegram', 'TMessagesProj/src/main/java/androidx', 'TMessagesProj/src/main/res', 'TMessagesProj/src/main/AndroidManifest.xml', 'TMessagesProj/config', 'TMessagesProj/build.gradle', 'TMessagesProj/proguard-rules.pro', 'TMessagesProj/jni']
def git(*a): return subprocess.run(['git', '-C', 'app', *a], capture_output=True, text=True, encoding='utf-8', errors='replace', check=True).stdout
there = [x for x in OFFICIAL if (app / x).exists()]
pathlib.Path('logs/again.diff').write_text(git('diff', BASE, '--', *there), encoding='utf-8')
changed = git('diff', '--name-only', '--diff-filter=MD', BASE, '--', *there).split('\n')[:-1]
if changed: git('checkout', BASE, '--', *changed)
print('put back', len(changed), *(c.rsplit('/', 1)[1] for c in changed))
patches = sorted((int(m[1]), p) for p in pathlib.Path('tools/patches').glob('p*.py') if (m := re.match(r'p(\d+)', p.name)) and int(m[1]) >= first and int(m[1]) not in ELSEWHERE)
for n, p in patches:
    if n in (162,) and 'NEKO:PV7' in (app / 'TMessagesProj/src/main/java/org/telegram/ui/SecretVoicePlayer.java').read_text(encoding='utf-8'): print(p.name, 'is in the commit'); continue
    for mode in (['--check'], []):
        r = subprocess.run([sys.executable, str(p), 'app', *mode], capture_output=True, text=True, encoding='utf-8', errors='replace')
        if r.returncode: print(p.name, 'DOES NOT FIT\n', r.stdout[-1500:], r.stderr[-1500:]); sys.exit(1)
    print(p.name, r.stdout.strip().split('\n')[-1])
