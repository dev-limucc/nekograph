"""Every method and field the app asks one of its own classes for has to be there: check_calls.py <apk>...

The compiler knows Android's classes, the phone gets the j$ copies of some of them, and those lack a few methods
(ConcurrentHashMap.keySet with its own type is one). Such a call ends the app only when it is reached."""
import struct
import sys
import zipfile


def uleb(b, i):
    r = s = 0
    while True:
        v = b[i]
        i += 1
        r |= (v & 127) << s
        if v < 128:
            return r, i
        s += 7


class Dex:
    def __init__(self, b):
        h = struct.unpack_from('<20I', b, 32)
        ns, os_, nt, ot, np, op, nf, of, nm, om, nc, oc = h[6:18]
        self.b = b
        offs = struct.unpack_from('<%dI' % ns, b, os_)
        types = struct.unpack_from('<%dI' % nt, b, ot)
        cache = {}

        def text(n):
            if n not in cache:
                _, i = uleb(b, offs[n])
                cache[n] = b[i:b.index(0, i)].decode('utf-8', 'replace')
            return cache[n]
        self.types = [text(t) for t in types]
        protos = []
        for k in range(np):
            _, back, at = struct.unpack_from('<III', b, op + 12 * k)
            args = ''
            if at:
                n = struct.unpack_from('<I', b, at)[0]
                args = ''.join(self.types[t] for t in struct.unpack_from('<%dH' % n, b, at + 4))
            protos.append('(' + args + ')' + self.types[back])
        self.methods = []
        for k in range(nm):
            c, p, n = struct.unpack_from('<HHI', b, om + 8 * k)
            self.methods.append((self.types[c], text(n) + protos[p]))
        self.fields = []
        for k in range(nf):
            c, t, n = struct.unpack_from('<HHI', b, of + 8 * k)
            self.fields.append((self.types[c], text(n) + ':' + self.types[t]))
        self.classes = {}
        for k in range(nc):
            c, _, sup, inter, _, _, data, _ = struct.unpack_from('<8I', b, oc + 32 * k)
            up = [] if sup == 0xffffffff else [self.types[sup]]
            if inter:
                n = struct.unpack_from('<I', b, inter)[0]
                up += [self.types[t] for t in struct.unpack_from('<%dH' % n, b, inter + 4)]
            own = set()
            if data:
                i = data
                sizes = []
                for _ in range(4):
                    v, i = uleb(b, i)
                    sizes.append(v)
                for part, table in ((0, self.fields), (1, self.fields), (2, self.methods), (3, self.methods)):
                    at = 0
                    for _ in range(sizes[part]):
                        d, i = uleb(b, i)
                        at += d
                        _, i = uleb(b, i)
                        if part > 1:
                            _, i = uleb(b, i)
                        own.add(table[at][1])
            self.classes[self.types[c]] = (up, own)


OBJECT = {'<init>()V', 'getClass()Ljava/lang/Class;', 'hashCode()I', 'equals(Ljava/lang/Object;)Z', 'toString()Ljava/lang/String;', 'clone()Ljava/lang/Object;',
          'notify()V', 'notifyAll()V', 'wait()V', 'wait(J)V', 'wait(JI)V', 'finalize()V'}


def missing(path):
    with zipfile.ZipFile(path) as z:
        all_ = [Dex(z.read(n)) for n in z.namelist() if n.startswith('classes') and n.endswith('.dex')]
    classes = {}
    for d in all_:
        for name, what in d.classes.items():
            classes.setdefault(name, what)

    def has(cls, sign):
        """None: the search ends in one of Android's own classes."""
        todo, seen, outside = [cls], set(), False
        while todo:
            c = todo.pop()
            if c in seen:
                continue
            seen.add(c)
            if c == 'Ljava/lang/Object;':
                if sign in OBJECT:
                    return True
                continue
            if c not in classes:
                outside = True
                continue
            up, own = classes[c]
            if sign in own:
                return True
            todo += up
        # Android's own classes know nothing of the copies
        return None if outside and 'Lj$/' not in sign else False
    bad = set()
    for d in all_:
        for cls, sign in d.methods + d.fields:
            # empty stand-ins for Android's own classes: the phone has the real ones
            if cls in classes and not cls.startswith(('Landroid/', 'Ljava/')) and has(cls, sign) is False:
                bad.add(cls + '->' + sign)
    return len(classes), sorted(bad)


if __name__ == '__main__':
    for apk in sys.argv[1:]:
        n, bad = missing(apk)
        print(f'{apk}: {n} classes, {len(bad)} calls lead nowhere')
        for one in bad:
            print('  ' + one)
