"""sheet.py OUT a b c ...  - puts shots/a.png ... side by side into shots/OUT.png"""
import sys
from PIL import Image
S = 'C:/dev/tg-next/shots/'; ims = [Image.open(S + n + '.png').convert('RGB').resize((432, 960)) for n in sys.argv[2:]]
c = min(4, len(ims)); o = Image.new('RGB', (c * 440, (len(ims) + c - 1) // c * 968), 'red')
for i, im in enumerate(ims): o.paste(im, (i % c * 440, i // c * 968))
o.save(S + sys.argv[1] + '.png')
