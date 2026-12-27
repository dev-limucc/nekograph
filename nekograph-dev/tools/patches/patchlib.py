"""All-or-nothing source patches: every anchor must match exactly, otherwise nothing is written."""
import sys, pathlib
class Patch:
    def __init__(self, root): self.root = pathlib.Path(root); self.files = {}; self.fails = []
    def load(self, p):
        if p not in self.files: self.files[p] = (self.root / p).read_bytes().decode('utf-8')
        return self.files[p]
    def sub(self, p, old, new, count=1):
        s = self.load(p)
        if '\r\n' in s: old, new = (x.replace('\r\n', '\n').replace('\n', '\r\n') for x in (old, new))
        n = s.count(old)
        if n != count: self.fails.append(f'{p}: expected {count}, found {n}: {old[:80]!r}'); return
        self.files[p] = s.replace(old, new)
    def after(self, p, anchor, new, count=1): self.sub(p, anchor, anchor + new, count)
    def before(self, p, anchor, new, count=1): self.sub(p, anchor, new + anchor, count)
    def once(self, p, anchor, new):
        """After the anchor, in a file that again.py does not put back: the line of an earlier run goes first."""
        there = self.load(p).replace('\r\n', '\n').count(new)
        if there: self.sub(p, new, '', there)
        self.after(p, anchor, new)
    def finish(self):
        if self.fails: print('NOT APPLIED\n' + '\n'.join(self.fails)); sys.exit(1)
        if '--check' in sys.argv: print(f'check ok, {len(self.files)} files'); return False
        for p, s in self.files.items(): (self.root / p).write_bytes(s.encode('utf-8'))
        print(f'applied to {len(self.files)} files'); return True
