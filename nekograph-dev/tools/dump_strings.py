import struct,re,sys
B='C:/dev/tg-next'; T=B+'/apk/telegraph-src'
def jh(s):
    h=0
    for c in s: h=(h*31+ord(c))&0xffffffff
    return h
def table(p):
    b=open(p,'rb').read(); n=struct.unpack_from('<I',b)[0]; o=4; d={}
    for _ in range(n):
        h=struct.unpack_from('<I',b,o)[0]; o+=4
        l=b[o]
        if l==254: l=b[o+1]|b[o+2]<<8|b[o+3]<<16; s=o+4; t=4+l
        else: s=o+1; t=1+l
        d[h]=b[s:s+l].decode('utf8','replace'); o+=(t+3)//4*4
    return d
en=table(T+'/resources/assets/localization_en.bin')
names=re.findall(r'public static (?:final )?int (\w+) =',open(T+'/sources/org/telegram/messenger/R$string.java',encoding='utf8').read())
off=set()
import glob
for f in glob.glob(B+'/app/TMessagesProj/src/main/res/values/*.xml'):
    off|=set(re.findall(r'name="([^"]+)"',open(f,encoding='utf8').read()))
only=[(n,en[jh(n)]) for n in sorted(names) if n not in off and jh(n) in en]
with open(B+'/docs/telegraph_strings.tsv','w',encoding='utf8') as f:
    for n,v in only: f.write(n+'\t'+v.replace('\n','\\n')+'\n')
with open(B+'/docs/telegraph_strings_all.tsv','w',encoding='utf8') as f:
    for n in sorted(names):
        if jh(n) in en: f.write(n+'\t'+en[jh(n)].replace('\n','\\n')+'\n')
print('table',len(en),'names',len(names),'telegraph-only',len(only))
