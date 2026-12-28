"""Версия 2.5.0: облачный кит и сонные игрушки. Запуск из iamababymod: python tools/gen_dreams2.py (перерисует и всё из gen_dollhouse.py)
Кубики кита те же, что в client/WhaleRenderer, порядок игрушек тот же, что в diaper/DreamToy."""
import math, random
from gen_dollhouse import *

# ---- Кит 256x256 ----
rng = random.Random(25)
SKY, DEEP, PALE, WHITE, PINK, DARK = '#BFDDFF', '#A3C6F7', '#E0EFFF', '#FFFFFF', '#FFB3CE', '#3D3A66'
def sides(u, v, w, h, d):
    return {'up': (u + d, v, w, d), 'down': (u + d + w, v, w, d), 'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h), 'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}
def cube(im, u, v, w, h, d, paint):
    for name, (x0, y0, fw, fh) in sides(u, v, w, h, d).items():
        for x in range(fw):
            for y in range(fh): G.px(im, x0 + x, y0 + y, paint(name, x, y, fw, fh))
def skin(name, x, y, w, h):
    t = 0 if name == 'up' else 1 if name == 'down' else y / h
    c = G.mix(SKY, DEEP, max(0, .7 - t)) if t < .7 else G.mix(SKY, PALE, (t - .7) * 2.4)
    soft = math.sin(x * .55 + y * .2) * math.sin(y * .5 - x * .15)                 # облачные разводы
    return G.mix(c, '#FFFFFF', .22 if soft > .55 else .1 if soft > .2 else 0)
def star5(im, cx, cy, r, c):
    pts = [(cx + (r if i % 2 == 0 else r * .5) * math.sin(i * math.pi / 5), cy - (r if i % 2 == 0 else r * .5) * math.cos(i * math.pi / 5)) for i in range(10)]
    P(im, pts, c)
def whale(blink):
    im = G.new(256)
    cube(im, 0, 0, 40, 24, 44, skin); cube(im, 168, 0, 22, 14, 18, skin); cube(im, 168, 32, 12, 8, 12, skin)
    cube(im, 0, 68, 36, 20, 10, skin)
    cube(im, 0, 98, 34, 4, 40, lambda n, x, y, w, h: G.mix(WHITE, '#D9E6FA', .9 if (x if n in ('up', 'down', 'front', 'back') else 1) % 5 == 0 else .1))
    puff = lambda n, x, y, w, h: G.mix('#FFFFFF', PINK, .42 if math.sin(x * .8) + math.sin(y * .9 + x * .2) > .9 else .16)
    cube(im, 0, 142, 22, 3, 30, puff)
    fin = lambda n, x, y, w, h: G.mix(DEEP, PINK, .75 if n in ('up', 'down') and x > w * .72 else 0) if (x + y) % 9 else G.mix(DEEP, '#FFFFFF', .3)
    cube(im, 168, 52, 18, 3, 12, fin); cube(im, 92, 68, 18, 3, 12, fin)
    cube(im, 152, 98, 6, 6, 6, lambda n, x, y, w, h: '#FFF3B0' if 0 < x < w - 1 and 0 < y < h - 1 else '#FFC75A')
    for face in ('left', 'right'):                                                 # звёздочки на боках
        x0, y0, w, h = sides(0, 0, 40, 24, 44)[face]
        for i in range(5): star5(im, x0 + 6 + i * 8, y0 + 5 + (i * 7) % 11, 2.6 + i % 2, '#FFF6C4' if i % 2 else '#FFFFFF')
    x0, y0, w, h = sides(0, 68, 36, 20, 10)['front']                               # мордочка
    for x in (4, 27):
        if blink: ImageDraw.Draw(im).arc((x0 + x, y0 + 5, x0 + x + 4, y0 + 9), 0, 180, fill=G.rgb(DARK))
        else: R(im, x0 + x, y0 + 5, 4, 6, DARK); R(im, x0 + x, y0 + 5, 2, 2, WHITE); G.px(im, x0 + x + 3, y0 + 9, '#8A86D0'); G.px(im, x0 + x + 2, y0 + 9, '#8A86D0')
        R(im, x0 + x - 2 + (0 if x < 15 else 3), y0 + 12, 5, 2, '#FF9FC0')
    ImageDraw.Draw(im).arc((x0 + 12, y0 + 7, x0 + 17, y0 + 13), 10, 170, fill=G.rgb(DARK)); ImageDraw.Draw(im).arc((x0 + 17, y0 + 7, x0 + 22, y0 + 13), 10, 170, fill=G.rgb(DARK))
    return im
G.save(whale(False), 'entity/dream_whale'); G.save(whale(True), 'entity/dream_whale_blink')

# ---- Игрушки 22x22, низ на нижней кромке; у висящих сверху ниточка ----
def line(im, pts_, c, w=1): ImageDraw.Draw(im).line(pts_, fill=G.rgb(c), width=w)
def face(im, x, y, gap=5):
    for q in (x, x + gap): R(im, q, y, 1, 2, '#4A3040')
    G.px(im, x - 1, y + 2, '#FF9FB0'); G.px(im, x + gap + 1, y + 2, '#FF9FB0'); R(im, x + gap // 2, y + 2, 2 if gap % 2 else 1, 1, '#4A3040')
def toy(n):
    im = G.new(22)
    if n == 'sheep':
        for x in (5, 9, 13): R(im, x, 17, 2, 4, '#5A4A66')
        for x, y in ((2, 7), (7, 5), (12, 7), (3, 11), (11, 11), (7, 10)): O(im, x, y, x + 7, y + 7, '#FFFFFF', '#C8CCE0')
        O(im, 4, 7, 16, 16, '#FFFFFF'); O(im, 12, 8, 20, 16, '#FFE3D2', '#C99A8A'); face(im, 14, 11, 4); P(im, [(5, 6), (9, 3), (12, 6)], '#A085DB', '#7259B0'); O(im, 7, 1, 10, 4, '#FFE27A')
    if n == 'cloud':
        line(im, [(11, 0), (11, 7)], '#B9A0C8')
        for x, y, r in ((1, 10, 7), (6, 6, 9), (12, 9, 8)): O(im, x, y, x + r, y + r, '#FFFFFF', '#A9CDF7')
        O(im, 4, 9, 17, 16, '#FFFFFF'); face(im, 8, 11); [G.px(im, x, y, '#FFD76A') for x, y in ((5, 19), (11, 20), (16, 19))]
    if n == 'rainbow':
        line(im, [(4, 0), (4, 9)], '#B9A0C8'); line(im, [(17, 0), (17, 9)], '#B9A0C8')
        for i, c in enumerate(('#F487AC', '#FFB870', '#FFE27A', '#8FD8A8', '#8CC4F0', '#C6B0F0')): ImageDraw.Draw(im).arc((2 + i, 5 + i, 19 - i, 24 - i), 180, 360, fill=G.rgb(c))
        for x in (0, 14): O(im, x, 13, x + 7, 19, '#FFFFFF', '#C8CCE0')
    if n == 'owl':
        O(im, 3, 4, 18, 21, '#B98BD9', '#7A52A0'); P(im, [(4, 8), (4, 2), (9, 5)], '#B98BD9', '#7A52A0'); P(im, [(17, 8), (17, 2), (12, 5)], '#B98BD9', '#7A52A0')
        O(im, 6, 12, 15, 21, '#F2E3FF')
        for x in (4, 11): O(im, x, 6, x + 6, 12, '#FFFFFF', '#7A52A0'); R(im, x + 2, 8, 2, 3, '#3D3A66'); G.px(im, x + 2, 8, '#FFFFFF')
        P(im, [(10, 11), (12, 11), (11, 13)], '#FFB83D'); [G.px(im, x, y, '#C6A0E8') for x, y in ((8, 15), (11, 16), (13, 15), (9, 18), (12, 18))]
    if n == 'moon':
        line(im, [(11, 0), (11, 4)], '#B9A0C8'); O(im, 3, 4, 18, 20, '#FFE27A', '#D9A13A'); O(im, 9, 2, 21, 15, (0, 0, 0, 0)); ImageDraw.Draw(im).arc((9, 2, 21, 15), 95, 200, fill=G.rgb('#D9A13A'))
        line(im, [(6, 12), (8, 12)], '#7A4E2B'); G.px(im, 6, 15, '#FF9FB0'); G.px(im, 9, 16, '#7A4E2B'); starlet(im, 15, 8, '#FFF3B0')
    if n == 'garland':
        line(im, [(0, 1), (5, 6), (11, 8), (17, 6), (21, 1)], '#A085DB')
        for x, y, c in ((2, 4, '#FFD76A'), (8, 8, '#F7A8C4'), (14, 7, '#A9D8F5')): line(im, [(x + 2, y), (x + 2, y + 3)], '#A085DB'); starlet(im, x, y + 3, c)
    if n == 'mushroom':
        O(im, 7, 10, 14, 21, '#FFF6E6', '#C9B08A'); O(im, 1, 2, 20, 17, '#F487AC', '#B9557F'); R(im, 0, 12, 22, 6, (0, 0, 0, 0)); R(im, 2, 11, 18, 1, '#B9557F'); O(im, 7, 9, 14, 21, '#FFF6E6'); R(im, 2, 11, 18, 1, '#B9557F')
        for x, y in ((5, 5), (11, 3), (15, 7), (9, 7)): R(im, x, y, 2, 2, '#FFFFFF')
        face(im, 9, 14, 3)
    if n == 'strawberry':
        P(im, [(2, 8), (6, 5), (15, 5), (19, 8), (18, 14), (11, 21), (3, 14)], '#F0607E', '#B0304F'); [G.px(im, x, y, '#FFE27A') for x, y in ((6, 9), (15, 9), (8, 17), (13, 17), (11, 8))]
        P(im, [(5, 5), (8, 2), (11, 5), (14, 2), (17, 5), (11, 8)], '#8FD8A8', '#439170'); face(im, 8, 11)
    if n == 'hedgehog':
        for i in range(9): P(im, [(1 + i, 18), (2 + i * 1.6, 5 + abs(i - 4)), (6 + i, 18)], '#A9744F', '#7A4F36')
        O(im, 9, 9, 20, 21, '#FFE3C2', '#B98A62'); O(im, 2, 11, 13, 21, '#A9744F'); G.px(im, 20, 14, '#4A3040'); face(im, 13, 13, 4); O(im, 5, 2, 10, 8, '#F0607E', '#B0304F'); G.px(im, 8, 1, '#439170')
    if n == 'shell':
        P(im, [(11, 2), (18, 5), (21, 12), (1, 12), (4, 5)], '#FFC3DA', '#D9688F'); [line(im, [(11, 12), (x, 4)], '#F487AC') for x in (5, 8, 11, 14, 17)]
        O(im, 1, 11, 20, 21, '#FFE3EE', '#D9688F'); O(im, 7, 9, 14, 16, '#FFFFFF', '#C8CCE0'); G.px(im, 9, 11, '#E3F0FF'); [line(im, [(11, 20), (x, 17)], '#F7A8C4') for x in (5, 9, 13, 17)]
    if n == 'boat':
        P(im, [(1, 13), (20, 13), (16, 20), (5, 20)], '#FFFFFF', '#6FA9DF'); line(im, [(3, 16), (18, 16)], '#9CCBF2'); R(im, 10, 2, 1, 11, '#C98F62')
        P(im, [(11, 2), (19, 11), (11, 11)], '#F7A8C4', '#C4648B'); P(im, [(9, 4), (3, 11), (9, 11)], '#FFFFFF', '#C8CCE0'); heart(im, 12, 6, '#FFFFFF')
    if n == 'fish':
        line(im, [(3, 1), (18, 1)], '#C98F62'); line(im, [(11, 0), (11, 1)], '#B9A0C8')
        for x, y, c, d_ in ((0, 8, '#FFB870', '#D9802A'), (13, 7, '#8CC4F0', '#4678B5'), (6, 14, '#F7A8C4', '#C4648B')):
            line(im, [(x + 4, 1), (x + 4, y)], '#B9A0C8'); P(im, [(x + 6, y + 2), (x + 8, y), (x + 8, y + 5)], c, d_); O(im, x, y - 1, x + 6, y + 5, c, d_); G.px(im, x + 2, y + 1, '#4A3040')
    if n == 'rocket':
        P(im, [(11, 0), (16, 7), (16, 16), (6, 16), (6, 7)], '#FFFFFF', '#8A86B0'); P(im, [(11, 0), (15, 6), (7, 6)], '#F487AC', '#C4648B'); O(im, 8, 7, 14, 13, '#8CC4F0', '#4678B5'); G.px(im, 10, 9, '#FFFFFF')
        P(im, [(6, 11), (2, 18), (6, 17)], '#F487AC', '#C4648B'); P(im, [(16, 11), (20, 18), (16, 17)], '#F487AC', '#C4648B'); P(im, [(8, 17), (14, 17), (11, 21)], '#FFD76A', '#F2A154')
    if n == 'cheese':
        P(im, [(1, 12), (13, 5), (20, 11), (20, 20), (1, 20)], '#FFD76A', '#C99A3A'); P(im, [(1, 12), (13, 5), (20, 11)], '#FFEDA8', '#C99A3A'); [O(im, x, y, x + r, y + r, '#E8B23E') for x, y, r in ((4, 14, 3), (14, 13, 3), (10, 17, 2), (16, 17, 2))]
        O(im, 6, 0, 10, 4, '#C9C5D8', '#7A7494'); O(im, 13, 0, 17, 4, '#C9C5D8', '#7A7494'); O(im, 7, 2, 16, 10, '#DEDBEA', '#7A7494'); G.px(im, 10, 5, '#4A3040'); G.px(im, 13, 5, '#4A3040'); R(im, 11, 7, 2, 1, '#F487AC')
    if n == 'planet':
        line(im, [(11, 0), (11, 5)], '#B9A0C8'); O(im, 5, 5, 17, 17, '#C6B0F0', '#7259B0'); ImageDraw.Draw(im).arc((0, 7, 21, 15), 0, 180, fill=G.rgb('#FFD76A'), width=2); G.px(im, 0, 10, '#FFD76A'); G.px(im, 21, 10, '#FFD76A'); R(im, 7, 8, 3, 1, '#E3D6FF'); G.px(im, 9, 10, '#4A3040'); G.px(im, 13, 10, '#4A3040')
    return im
TOYS = ('sheep', 'cloud', 'rainbow', 'owl', 'moon', 'garland', 'mushroom', 'strawberry', 'hedgehog', 'shell', 'boat', 'fish', 'rocket', 'cheese', 'planet')
box22 = G.new(22 * len(TOYS), 22)
for i, n in enumerate(TOYS): box22.paste(toy(n), (i * 22, 0))
G.save(box22, 'entity/dream_toys')
adv('dream_whale', 'iamababymod:dream_cloud', 'dreamland', frame='goal')
adv('dream_toys', 'iamababymod:dream_star', 'dreamland', frame='challenge')
if __name__ == '__main__':
    import sys
    if len(sys.argv) > 1:
        out = Image.new('RGBA', (330, 210), G.rgb('#FFE9F1')); out.alpha_composite(box22, (0, 4)); out.alpha_composite(whale(False).crop((0, 0, 256, 176)), (0, 30)); out.resize((1320, 840), Image.NEAREST).save(sys.argv[1])
