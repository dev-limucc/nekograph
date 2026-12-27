"""Icons of the chat tabs: one outline and one filled drawing each, 24x24, drawn from circles, arcs and straight lines only."""
import pathlib
OUT = pathlib.Path(__file__).parent.parent / 'staging/res/drawable'
HEAD = '<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24">\n'
def line(d, w=1.6): return f'    <path android:strokeColor="#FFFFFFFF" android:strokeWidth="{w}" android:strokeLineCap="round" android:strokeLineJoin="round" android:pathData="{d}" />\n'
def fill(d): return f'    <path android:fillColor="#FFFFFFFF" android:fillType="evenOdd" android:pathData="{d}" />\n'
def ring(x, y, r): return f'M{x-r},{y}a{r},{r} 0 1,0 {2*r},0a{r},{r} 0 1,0 {-2*r},0z'
def write(name, body): (OUT / f'{name}.xml').write_text(HEAD + body + '</vector>\n', encoding='utf-8', newline='\n')
import math
def star(R, r, cx=12, cy=12.4):
    p = [(cx + (R if i % 2 == 0 else r) * math.sin(i * math.pi / 5), cy - (R if i % 2 == 0 else r) * math.cos(i * math.pi / 5)) for i in range(10)]
    return 'M' + 'L'.join(f'{x:.2f},{y:.2f}' for x, y in p) + 'z'
BUBBLE = 'M10,4a7,7 0 0,1 0,14c-1.2,0 -2.3,-0.3 -3.3,-0.8L3.4,18.4L4.5,15.3A7,7 0 0,1 10,4z'
SECOND = 'M19.4,9.6a5.6,5.6 0 0,1 0.4,7.9L20.9,20.4L18,19.6a6,6 0 0,1 -5.2,0.3'
write('neko_tab_all', line(BUBBLE) + line(SECOND)); write('neko_tab_all_on', fill(BUBBLE) + line(BUBBLE) + line(SECOND, 2.2))
OPEN = 'M14.2,4.7A8,8 0 0,0 4.9,15.6L3.8,19.6L7.9,18.6A8,8 0 0,0 19.3,9.8'
CLOSED = 'M14.6,4.6A4.6,4.6 0 0,0 19.6,10A8,8 0 0,1 7.9,18.6L3.8,19.6L4.9,15.6A8,8 0 0,1 14.6,4.6z'
write('neko_tab_unread', line(OPEN) + line(ring(18.4, 5.6, 2))); write('neko_tab_unread_on', fill(CLOSED) + line(CLOSED) + fill(ring(18.6, 5.4, 2.9)))
write('neko_tab_favorite', line(star(9, 4.1))); write('neko_tab_favorite_on', fill(star(9, 4.1)) + line(star(9, 4.1)))
BODY = 'M5,19.6v-0.6a4.6,4.6 0 0,1 4.6,-4.6h4.8a4.6,4.6 0 0,1 4.6,4.6v0.6'
write('neko_tab_user', line(ring(12, 7.6, 3.6)) + line(BODY)); write('neko_tab_user_on', fill(ring(12, 7.6, 4.2)) + fill(BODY + 'z') + line(BODY + 'z'))
LOCK = 'M7,10.5h10a2,2 0 0,1 2,2v6a2,2 0 0,1 -2,2h-10a2,2 0 0,1 -2,-2v-6a2,2 0 0,1 2,-2z'; BOW = 'M8,10.5v-3a4,4 0 0,1 8,0v3'
write('neko_tab_secret', line(LOCK) + line(BOW) + line('M12,14.4v2.2')); write('neko_tab_secret_on', fill(LOCK + 'M12,13.4a0.9,0.9 0 0,0 -0.9,0.9v2.4a0.9,0.9 0 0,0 1.8,0v-2.4a0.9,0.9 0 0,0 -0.9,-0.9z') + line(BOW))
B1 = 'M2.8,18.8v-0.4a4.2,4.2 0 0,1 4.2,-4.2h3.8a4.2,4.2 0 0,1 4.2,4.2v0.4'; B2 = 'M17.2,14.2a4,4 0 0,1 4,4v0.6'
write('neko_tab_group', line(ring(8.9, 8, 3.2)) + line(B1) + line(ring(17, 8.8, 2.2)) + line(B2))
write('neko_tab_group_on', fill(ring(8.9, 8, 3.8)) + fill(B1 + 'z') + line(B1 + 'z') + fill(ring(17.2, 8.8, 2.9)) + fill('M17,18.8v-0.6a6,6 0 0,0 -1.6,-4h1.8a4,4 0 0,1 4,4v0.6z') + line('M17.6,18.8h3.6v-0.6a4,4 0 0,0 -4,-4'))
HORN = 'M5.4,8.2h4.2L18.6,4.4v15.2L9.6,15.8H5.4a2.4,2.4 0 0,1 -2.4,-2.4v-2.8a2.4,2.4 0 0,1 2.4,-2.4z'; GRIP = 'M6.6,15.8v2.6a1.6,1.6 0 0,0 1.6,1.6h0.6a1.6,1.6 0 0,0 1.6,-1.6v-2.2'
write('neko_tab_channel', line(HORN) + line('M9.6,8.2v7.6') + line(GRIP) + line('M21.2,10.4v3.2')); write('neko_tab_channel_on', fill(HORN) + line(HORN) + fill(GRIP + 'z') + line(GRIP) + line('M21.6,10.4v3.2'))
SHIELD = 'M12,3.4L19,6v5.4c0,4.4 -2.9,7.7 -7,9.2c-4.1,-1.5 -7,-4.8 -7,-9.2V6z'
write('neko_tab_admin', line(SHIELD) + line('M9,12l2.2,2.2l4,-4.2')); write('neko_tab_admin_on', fill(SHIELD + 'M8.4,11.4l-1.2,1.2l4,4l5.8,-6.1l-1.2,-1.2l-4.6,4.9z') + line(SHIELD))
FACE = 'M8,7.4h8a3,3 0 0,1 3,3v5.6a3,3 0 0,1 -3,3h-8a3,3 0 0,1 -3,-3v-5.6a3,3 0 0,1 3,-3z'; EARS = 'M2.6,11.6v3.4M21.4,11.6v3.4M12,7.4v-2.8'
write('neko_tab_bot', line(FACE) + line(EARS) + fill(ring(9.3, 12, 1.1)) + fill(ring(14.7, 12, 1.1)) + line('M9.6,15.6h4.8')); write('neko_tab_bot_on', fill(FACE + ring(9.2, 12, 1.3) + ring(14.8, 12, 1.3) + 'M9.4,14.9h5.2v1.5h-5.2z') + line(EARS) + line(FACE))
DIR = 'M5.4,5h4l2.2,2.4h7a2.2,2.2 0 0,1 2.2,2.2v7.2a2.2,2.2 0 0,1 -2.2,2.2H5.4a2.2,2.2 0 0,1 -2.2,-2.2V7.2a2.2,2.2 0 0,1 2.2,-2.2z'
write('neko_tab_folder', line(DIR)); write('neko_tab_folder_on', fill(DIR) + line(DIR))
write('neko_hide', line('M4,4l16,16') + line('M9.6,6.2A9.8,9.8 0 0,1 21,12a11,11 0 0,1 -2.6,3.4M15.4,17.2A9.8,9.8 0 0,1 3,12a11,11 0 0,1 3.7,-4.2') + line('M10.2,10.2a2.6,2.6 0 0,0 3.6,3.6'))
write('neko_sort_unread', line('M14,5H6a2,2 0 0,0 -2,2v13l3.6,-3h10.4a2,2 0 0,0 2,-2v-4.6') + line(ring(18.6, 5.6, 2)))
print('icons', len(list(OUT.glob('neko_tab_*.xml'))))
write('neko_add_home', line('M4,10.6L12,4l8,6.6v7.4a2,2 0 0,1 -2,2H6a2,2 0 0,1 -2,-2z') + line('M12,10.6v5.6M9.2,13.4h5.6'))
write('neko_preview', line('M12,4a8.4,7.6 0 0,1 0,15.2c-1.5,0 -2.9,-0.4 -4.1,-1L4.2,19.4L5.3,16A7.3,7.3 0 0,1 12,4z') + line('M7.8,11.6c2.2,-3.2 6.2,-3.2 8.4,0c-2.2,3.2 -6.2,3.2 -8.4,0z', 1.4) + fill(ring(12, 11.6, 1.1)))
def tile(x, y, a=6.4, r=1.8): return f'M{x+r},{y}h{a-2*r:.1f}a{r},{r} 0 0,1 {r},{r}v{a-2*r:.1f}a{r},{r} 0 0,1 -{r},{r}h-{a-2*r:.1f}a{r},{r} 0 0,1 -{r},-{r}v-{a-2*r:.1f}a{r},{r} 0 0,1 {r},-{r}z'
TILES = [tile(4, 4), tile(13.6, 4), tile(4, 13.6), tile(13.6, 13.6)]
write('neko_categories', ''.join(line(t) for t in TILES))
write('neko_categories_on', ''.join(fill(t) + line(t) for t in TILES))
write('neko_categories_off', ''.join(line(t) for t in TILES[:3]) + line('M14.2,14.2l5.2,5.2M19.4,14.2l-5.2,5.2'))
