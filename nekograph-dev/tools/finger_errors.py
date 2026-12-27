"""python tools/finger_errors.py <log>: errors that the app caught, with a line of ours in them, each once with the press before it"""
import re, sys
press, block, seen = '', [], {}
def close():
    ours = [l for l in block if 'at org.nekograph' in l and '.Finger.' not in l and 'TestReceiver' not in l]
    if ours:
        key = (block[0][:90], ours[0].strip()); seen.setdefault(key, [press, 0]); seen[key][1] += 1
for line in open(sys.argv[1], encoding='utf-8', errors='replace'):
    m = re.match(r'([IEWD])/(\w+) *\( *\d+\): (.*)', line.rstrip())
    if not m: continue
    if m[2] == 'NekoTest' and m[3].startswith('press '): close(); block = []; press = m[3][6:120]
    elif m[2] == 'tmessages':
        if re.match(r'\s*(at |Caused by|\.\.\. )', m[3]): block.append(m[3])
        else: close(); block = [m[3]]
close()
for (what, where), (after, n) in seen.items(): print(f'KEPT TO ITSELF x{n}: {what} | {where} | after {after}')
