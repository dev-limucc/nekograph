"""Lists the lines where the message cell leaves room for the photo beside it (48 = 42 + 6)."""
import re, sys
def lines(text):
    t = text.split('\n'); out = []
    for i, l in enumerate(t):
        avatar = re.search(r'isAvatarVisible|[^.]needDrawAvatar\(\)|\.needDrawAvatar\(\)', l)
        if avatar and re.search(r'\? 4[28] : 0|dp\(48\)|\+ 48\b|\? dp\(48\)', l): out.append(i)
        elif avatar and l.rstrip().endswith('{'):
            for j in range(i + 1, min(i + 5, len(t))):
                if '}' in t[j]: break
                if re.search(r'dp\(48\)|\+ 48\)', t[j]): out.append(j)
    return sorted(set(out))
if __name__ == '__main__':
    s = open(sys.argv[1], encoding='utf-8').read(); t = s.split('\n')
    for i in lines(s): print(i + 1, t[i].strip()[:230])
