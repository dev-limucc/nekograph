"""Telegram 13.5.0 generates its scheme classes (org.telegram.tlgen) and lists the old names in app/Tools/old_method_names.txt.
python tools/tl_names.py remerge            the unmerged official files of app/: our side and the common base get the new names, then merged again
python tools/tl_names.py files <path>...    new names in our own java files (with the import) and in patches (text only); --check writes nothing
The rules are those of the official Tools/tl_method_names.py."""
import pathlib, re, subprocess, sys

NAMES = pathlib.Path('app/Tools/old_method_names.txt')
IMPORT = 'import org.telegram.tlgen.*;'
ENUM_IMPORT = 'import org.telegram.tgnet.TLEnumObject;'
NAME = r'(?<![\w$.])(?:org\.telegram\.tgnet\.(?:tl\.)?)?(TLRPC|TL_\w+)\.(\w+)\b'
MENTION = re.compile(NAME)
CHECK_TYPE = re.compile(r'\binstanceof\s+' + NAME)
CHECK_RESPONSE = re.compile(r'\b([\w.]+)\s+instanceof\s+' + NAME)
CREATE = re.compile(r'\bnew\s+' + NAME + r'\(\)')


def load():
    return dict(l.split() for l in NAMES.read_text(encoding='utf-8').split('\n') if l.strip() and not l.startswith('#'))


def rename(text, names):
    count = 0

    def replace(m):
        nonlocal count
        new = names.get(m[1] + '.' + m[2])
        if new is None: return m[0]
        count += 1
        return new

    def response(m):
        if not names.get(m[2] + '.' + m[3], '').startswith('TLGen_Bool.'): return m[0]
        return MENTION.sub(replace, m[2] + '.' + m[3]) + '.is(' + m[1] + ')'

    def constant(m):
        new = names.get(m[1] + '.' + m[2], '')
        if '.' not in new: return m[0]
        if new.startswith('TLGen_Bool.'): return 'new TLEnumObject<>(' + replace(m) + ')'
        return ('== ' if m[0].startswith('instanceof') else '') + replace(m)

    text = CHECK_RESPONSE.sub(response, text)
    text = CREATE.sub(constant, CHECK_TYPE.sub(constant, text))
    return MENTION.sub(replace, text), count


def add_import(text, name):
    eol = '\r\n' if '\r\n' in text else '\n'
    lines = text.split(eol)
    if name in lines: return text
    imports = [i for i, l in enumerate(lines) if l.startswith('import ') and not l.startswith('import static ')]
    at = imports[-1] + 1 if imports else next(i for i, l in enumerate(lines) if l.startswith('package ')) + 1
    lines.insert(at, name)
    return eol.join(lines)


def git(*a, ok=(0,)):
    r = subprocess.run(['git', '-C', 'app', *a], capture_output=True)
    if r.returncode not in ok: sys.exit(r.stderr.decode('utf-8', 'replace'))
    return r


def remerge(names, only=()):
    tmp = pathlib.Path('logs/tmp17'); tmp.mkdir(exist_ok=True)
    stages = {}
    for line in git('ls-files', '-u').stdout.decode().split('\n')[:-1]:
        meta, path = line.split('\t'); stages.setdefault(path, set()).add(meta.split()[2])
    left = 0
    for path, have in sorted(stages.items()):
        if have != {'1', '2', '3'}: print('not both sides:', path); continue
        if only and path not in only: continue
        ends = {}
        for stage, to in (('1', 'base'), ('2', 'ours'), ('3', 'theirs')):
            text = git('show', ':%s:%s' % (stage, path)).stdout.decode('utf-8')
            ends[to] = (text.count('\r\n'), text.count('\n'))
            text = text.replace('\r\n', '\n')
            if stage != '3': text = rename(text, names)[0]
            (tmp / to).write_bytes(text.encode('utf-8'))
        r = subprocess.run(['git', 'merge-file', '-p', '-L', 'ours', '-L', 'base', '-L', 'official', str(tmp / 'ours'), str(tmp / 'base'), str(tmp / 'theirs')], capture_output=True)
        out = r.stdout
        crlf = ends['theirs'][0] * 2 > ends['theirs'][1]
        if crlf: out = out.replace(b'\n', b'\r\n')
        (pathlib.Path('app') / path).write_bytes(out)
        n = out.count(b'\n<<<<<<< ')
        left += n
        print('%3d %s%s' % (n, path, '  line ends (crlf, all) %s' % ends if len(set(e[0] > 0 for e in ends.values())) > 1 or crlf else ''))
    print('conflicts left:', left)


def files(names, paths, check):
    total = 0
    for root in paths:
        root = pathlib.Path(root)
        for p in sorted([root] if root.is_file() else [*root.rglob('*.java'), *root.rglob('*.py')]):
            old = p.read_bytes().decode('utf-8')
            new, n = rename(old, names)
            if not n: continue
            if p.suffix == '.java':
                new = add_import(new, IMPORT)
                if 'TLEnumObject<' in new: new = add_import(new, ENUM_IMPORT)
            total += n
            if not check: p.write_bytes(new.encode('utf-8'))
            print('%4d %s' % (n, p))
    print(total, 'mentions' + (' (not written)' if check else ''))


def side(path, number, take):
    """The conflict <number> (from 1) of a file becomes the lines of one side: ours, official or both (ours first)."""
    p = pathlib.Path(path); text = p.read_bytes().decode('utf-8')
    found = list(re.finditer(r'<<<<<<< ours\r?\n(.*?)=======\r?\n(.*?)>>>>>>> official\r?\n', text, re.S))
    m = found[int(number) - 1]
    new = {'ours': m[1], 'official': m[2], 'both': m[1] + m[2]}[take]
    p.write_bytes((text[:m.start()] + new + text[m.end():]).encode('utf-8'))
    print(path, 'conflict', number, 'of', len(found), '->', take, new.count('\n'), 'lines')


if __name__ == '__main__':
    if sys.argv[1] == 'side': side(*sys.argv[2:5]); sys.exit()
    if sys.argv[1] == 'hooks':
        mark = r'NEKO:[A-Z]+[0-9]+[a-z]?'
        then = set(re.findall(mark, git('grep', '-h', '-o', '-E', mark, sys.argv[2], ok=(0, 1)).stdout.decode('utf-8', 'replace')))
        now = set(re.findall(mark, git('grep', '-h', '-o', '-E', mark, *sys.argv[3:4], ok=(0, 1)).stdout.decode('utf-8', 'replace')))
        print(len(then), 'then,', len(now), 'now; lost:', *sorted(then - now), '; new:', *sorted(now - then))
        sys.exit()
    if sys.argv[1] == 'cr':
        p = pathlib.Path(sys.argv[2]); b = p.read_bytes(); n = b.replace(b'\r\n', b'\n').replace(b'\r', b'')
        print(sys.argv[2], 'crlf', b.count(b'\r\n'), 'cr', b.count(b'\r'), 'lf', b.count(b'\n'))
        if 'strip' in sys.argv: p.write_bytes(n)
        sys.exit()
    if sys.argv[1] == 'content':
        # MessageObject.contentType is an enum now
        kinds = {'0': 'MESSAGE', '1': 'ACTION'}
        for root in sys.argv[2:]:
            for p in sorted(pathlib.Path(root).rglob('*.java')):
                old = p.read_bytes().decode('utf-8')
                new, n = re.subn(r'\.contentType ([=!]=) ([01])\b', lambda m: '.contentType %s ChatItemType.%s' % (m[1], kinds[m[2]]), old)
                if not n: continue
                p.write_bytes(add_import(new, 'import org.telegram.ui.Cells.Messages.ChatItemType;').encode('utf-8'))
                print('%4d %s' % (n, p))
        sys.exit()
    names = load()
    if sys.argv[1] == 'remerge': remerge(names, sys.argv[2:])
    else: files(names, [a for a in sys.argv[2:] if a != '--check'], '--check' in sys.argv)
