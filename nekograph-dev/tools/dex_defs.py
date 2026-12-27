"""Which dex files of an APK define a class, and whether each of them calls another: dex_defs.py APK Lcls; [Lother;]"""
import struct, sys, zipfile
def strings(d, i):
    off = struct.unpack_from('<I', d, struct.unpack_from('<I', d, 60)[0] + 4 * i)[0]
    while d[off] & 128: off += 1
    return d[off + 1:d.index(0, off + 1)]
z = zipfile.ZipFile(sys.argv[1]); want = sys.argv[2].encode()
for n in sorted(x for x in z.namelist() if x.endswith('.dex')):
    d = z.read(n)
    if want not in d: continue
    types, (count, defs) = struct.unpack_from('<I', d, 68)[0], struct.unpack_from('<II', d, 96)
    own = any(strings(d, struct.unpack_from('<I', d, types + 4 * struct.unpack_from('<I', d, defs + 32 * k)[0])[0]) == want for k in range(count))
    print(n, 'DEFINES' if own else 'uses', 'and knows it' if len(sys.argv) > 3 and sys.argv[3].encode() in d else '')
