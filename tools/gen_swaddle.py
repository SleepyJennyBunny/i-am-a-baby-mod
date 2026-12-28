"""Версия 2.9.0: пелёнки. Запуск из iamababymod: python tools/gen_swaddle.py (перерисует и всё из gen_diaper.py). Развёртка та же, что в client/SwaddleClient."""
import math
from gen_diaper import *
from gen_clothes import head as hero_head, paste as paste_head

# ткань, узор и его цвет, изнанка и бант, ушки внутри, мордочка на животике, чем красить на верстаке, цвет шерсти
KINDS = {
    'rose': ('#FFC4D8', 'hearts', '#FF8FB4', '#FFF1F6', '#FF7FA8', None, 'pink_dye'),
    'sky': ('#BFE0FF', 'clouds', '#FFFFFF', '#F3FAFF', '#7DB8F2', None, 'light_blue_dye'),
    'bunny': ('#FFE3EC', 'dots', '#FFB9CF', '#FFFFFF', '#F58DB2', 'bunny', 'carrot'),
    'kitty': ('#FFD9BA', 'dots', '#FFB98A', '#FFF6EC', '#FF9A8A', 'kitty', 'cod'),
    'bear': ('#DDB892', 'dots', '#C99A6E', '#FFF1DE', '#8CC2F2', 'bear', 'honeycomb'),
    'whale': ('#9CC8F5', 'dots', '#CDE6FF', '#F0F8FF', '#5E9BE0', 'whale', 'kelp'),
    'duck': ('#FFE98F', 'ducks', '#FFC93C', '#FFFBE6', '#FF9F45', 'duck', 'egg'),
    'stars': ('#A9A6EC', 'stars', '#FFE58A', '#EDEBFF', '#FFD75E', None, 'glowstone_dust'),
}
Q = 4                                                  # точек на пиксель модели
def cloth_c(c, x, y, h):                               # мягкие складки поперёк
    return G.mix(c, '#7A5E8E', 0.05 + 0.07 * (0.5 + 0.5 * math.sin(y * 0.55 + math.sin(x * 0.16) * 1.6)) + 0.05 * y / h)

def fill(im, u, v, w, h, c):
    for x in range(int(w * Q)):
        for y in range(int(h * Q)): im.putpixel((int(u * Q) + x, int(v * Q) + y), G.rgb(cloth_c(c, x, y, h * Q)))
def cuboid(im, u, v, w, h, d, c):
    fill(im, u + d, v, 2 * w, d, c); fill(im, u, v + d, 2 * (w + d), h, c)

for name, (base, motif, dot, lining, accent, hero, dye_) in KINDS.items():
    im = G.new(64 * Q)
    pal = {'#': dot, 'd': G.mix(dot, '#8A6A50', .3), 'k': '#4A4A52', 'w': '#FFFFFF'}
    cuboid(im, 0, 0, 11, 13, 7, base); cuboid(im, 0, 20, 9, 9, 6, base); cuboid(im, 30, 20, 6, 3, 5, base)
    small = 1
    for row in range(5):                               # узор по всей пелёнке
        for col in range(9):
            x, y = 2 + col * 4 + (row % 2) * 2, 8.4 + row * 2.6
            if x < 35 and not (hero and 7 < x < 18 and 9.5 < y < 18): G.motif(im, motif, x * Q, y * Q, small, pal)
    for row in range(3):
        for col in range(8):
            x = 2 + col * 4 + (row % 2) * 2
            if x < 29: G.motif(im, motif, x * Q, (27.6 + row * 3) * Q, small, pal)
    # Запах спереди: светлая изнанка воротником и косой край
    fx, fy, fw = 7 * Q, 7 * Q, 11 * Q
    for x in range(fw):
        mid = abs(x - fw / 2) / (fw / 2)
        deep = int((1 - mid) * 4.2 * Q)
        for y in range(deep): im.putpixel((fx + x, fy + y), G.rgb(cloth_c(lining, x, y, 60)))
        im.putpixel((fx + x, fy + deep), G.rgb(G.mix(base, '#7A5E8E', .32)))
        slant = int(4.2 * Q + x * 0.62)
        if x > fw / 2 and slant < 13 * Q: im.putpixel((fx + x, fy + slant), G.rgb(G.mix(base, '#7A5E8E', .28)))
    if hero:
        if hero in ('bunny', 'kitty', 'whale'): paste_head(im, hero_head(hero, 20), fx + fw / 2, fy + 9.4 * Q)
        elif hero == 'bear': G.motif(im, 'bears', fx + fw / 2, fy + 9.4 * Q, 3, {'#': '#A9744A', 'k': '#4A3A3A', 'w': '#FFE9CF', 'd': '#8A5A38'})
        else: G.motif(im, 'ducks', fx + fw / 2, fy + 9.4 * Q, 3, {'#': '#FFC93C', 'd': '#FF9345', 'k': '#4A4A52'})
    # Бант
    for u, w, h, d, v in ((36, 3, 3, 1, 0), (44, 2, 2, 1, 0)): cuboid(im, u, v, w, h, d, accent)
    # Капюшон: спереди открыто личико, по краю изнанка
    cuboid(im, 0, 40, 8, 8, 8, base)
    for row in range(3):
        for x0 in (2, 6, 18, 22, 26, 30): G.motif(im, motif, (x0 + row % 2 - .5) * Q, (49.6 + row * 2.4) * Q, small, pal)
    x0, y0 = 8 * Q, 48 * Q
    for x in range(8 * Q):
        for y in range(8 * Q):
            a, b = (x - 4 * Q + .5) / (3.55 * Q), (y - 4.9 * Q + .5) / (4.0 * Q)
            r = abs(a) ** 3 + abs(b) ** 3
            if r < 1 or y > 7.2 * Q and abs(a) < 1: im.putpixel((x0 + x, y0 + y), (0, 0, 0, 0))
            elif r < 1.5: im.putpixel((x0 + x, y0 + y), G.rgb(lining))
    for x in range(16 * Q, 24 * Q):                    # снизу под подбородком дырка
        for y in range(40 * Q, 48 * Q): im.putpixel((x, y), (0, 0, 0, 0))
    # Ушки, хвостик, клювик, помпон
    ear = {'whale': G.mix(base, '#5E9BE0', .35), 'duck': '#FFC93C'}.get(name, base)
    cuboid(im, 32, 40, 3, 7, 1, ear); fill(im, 33.7, 42, 1.6, 5, accent)
    cuboid(im, 40, 40, 3, 3, 1, ear)
    if name in ('kitty', 'bear'): fill(im, 41.8, 42, 1.4, 2, lining if name == 'bear' else accent)
    cuboid(im, 48, 40, 3, 3, 3, lining if name != 'stars' else '#FFE58A')
    cuboid(im, 32, 48, 6, 2, 1, ear); cuboid(im, 48, 48, 4, 1, 2, '#FF9F45')
    if name == 'kitty':                                # ушки треугольные: срезать углы
        for u, w in ((41, 3), (45, 3)):
            for x in range(w * Q):
                for y in range(3 * Q):
                    if y < abs(x - w * Q / 2 + .5) * 2 - 2: im.putpixel((u * Q + x, 41 * Q + y), (0, 0, 0, 0))
        for u, v, w, h in ((41, 40, 6, 1), (40, 41, 1, 3), (44, 41, 1, 3)):  # и торцы, чтобы не торчали
            for x in range(w * Q):
                for y in range(h * Q): im.putpixel((u * Q + x, v * Q + y), (0, 0, 0, 0))
    G.save(im, f'entity/swaddle/{name}')

    # Значок: свёрнутый кулёчек с бантом
    ic = G.new(32); body = G.mask(32, 32, lambda d, s: (d.ellipse((7*s, 5*s, 25*s, 23*s), fill=255), d.polygon([(7*s, 14*s), (25*s, 14*s), (19*s, 30*s), (13*s, 30*s)], fill=255)))
    ears = {'bunny': (10, 0, 4, 9), 'kitty': (8, 3, 5, 6), 'bear': (7, 3, 6, 6), 'whale': (13, 1, 6, 5), 'duck': (15, 2, 2, 5)}.get(name, (14, 2, 4, 4))
    ex, ey, ew, eh = ears
    for left in ((ex, 32 - ex - ew) if name in ('bunny', 'kitty', 'bear') else (ex,)): body |= G.mask(32, 32, lambda d, s: d.ellipse((left*s, ey*s, (left+ew)*s, (ey+eh)*s), fill=255))
    for x, y in body: G.px(ic, x, y, cloth_c(base, x * 2, y * 2, 64))
    for x, y in ((11, 24), (20, 21), (15, 27)): G.motif(ic, motif, x, y, 1, pal)
    G.ellipse; hole = G.mask(32, 32, G.ellipse(10, 8, 22, 18))
    for x, y in hole: G.px(ic, x, y, lining)
    for x, y in G.edge(hole): G.px(ic, x, y, G.mix(base, '#7A5E8E', .3))
    if hero in ('bunny', 'kitty', 'whale'): paste_head(ic, hero_head(hero, 10), 16, 13)
    elif hero: G.motif(ic, hero + 's', 16, 13, 1, {'#': '#A9744A' if hero == 'bear' else '#FFC93C', 'k': '#4A3A3A', 'w': '#FFE9CF', 'd': '#FF9345'})
    else: G.motif(ic, 'hearts', 16, 13, 1, {'#': accent})
    for x, y in G.edge(body): G.px(ic, x, y, G.mix(base, '#5E4A78', .45))
    G.art(ic, 12, 19, ['##.#.##', '#######', '##.#.##'], {'#': accent})
    G.save(ic, f'item/swaddle_{name}')
    put(A/f'models/item/swaddle_{name}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'iamababymod:item/swaddle_{name}'}})
    put(rec/f'swaddle_{name}.json', {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['WWW', 'WXW'], 'key': {'W': {'tag': 'minecraft:wool'}, 'X': {'item': f'minecraft:{dye_}'}}, 'result': {'id': f'iamababymod:swaddle_{name}', 'count': 1}})
adv('swaddle', 'iamababymod:swaddle_bunny', 'root'); adv('swaddles', 'iamababymod:swaddle_whale', 'swaddle', criteria=tuple(KINDS), frame='challenge')
