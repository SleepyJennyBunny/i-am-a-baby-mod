"""Картинки, модели и достижения к версии 2.3.0: браслет сестёр и пуговка с зайчиком. Запуск из iamababymod: python tools/gen_errands.py"""
from gen_fort import *

# ---- Браслет: шнурок, девять цветных бусинок и золотая корона внизу. Модель выбирается по числу бусинок ----
BEADS = ('#F48FB4', '#FFB84D', '#E05A6E', '#FF8A4C', '#A98BE8', '#6FC3F2', '#5F8DEB', '#B9C4F5', '#7CCF8A')
def spot(i):
    """0…8 — бусинки по кругу от левого края короны, 9 — корона внизу."""
    a = math.radians(90 + (0 if i == 9 else 36 * (i + 1)))
    return round(15.5 + 11.3 * math.cos(a)), round(14.6 + 10.6 * math.sin(a))
def ball(im, x, y, r, c):
    m = G.mask(32, 32, lambda d, s: d.ellipse([(x - r + .5) * s, (y - r + .5) * s, (x + r + .5) * s, (y + r + .5) * s], fill=255))
    for px_, py in m: G.px(im, px_, py, G.mix(G.mix(c, '#FFFFFF', .3), G.mix(c, '#5E4A78', .18), max(0, min(1, (px_ - x + py - y + 2 * r) / (4 * r)))))
    for p in G.edge(m): G.px(im, *p, G.mix(c, '#4A3560', .42))
    G.px(im, round(x - 1), round(y - 1), '#FFFFFF'); G.px(im, round(x), round(y - 1), G.mix(c, '#FFFFFF', .6))
def bracelet(n):
    im = G.new(32)
    ring = G.mask(32, 32, lambda d, s: d.ellipse([4.2 * s, 4 * s, 27.8 * s, 26.2 * s], outline=255, width=int(1.7 * s)))
    for x, y in ring: G.px(im, x, y, G.mix('#FFD9E6', '#D88BAA', (x + y) / 56))
    for i in range(min(n, 9)): ball(im, *spot(i), 3.5, BEADS[i])
    x, y = spot(9)
    if n < 10:                                                                 # пока вместо короны бантик
        for dx in (-3, 2): G.rect(im, round(x) + dx, round(y) - 1, 2, 3, '#F58DB2')
        G.rect(im, round(x) - 1, round(y) - 1, 3, 2, '#D9688F')
        return im
    crown = ['#..#..#', '##.#.##', '#######', '#######', '.#####.']
    at = [(round(x) - 3 + i, round(y) - 3 + j) for j, row in enumerate(crown) for i, c in enumerate(row) if c == '#']
    for px_, py in at:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if (px_ + dx, py + dy) not in at: G.px(im, px_ + dx, py + dy, '#A8701F')
    for px_, py in at: G.px(im, px_, py, '#FFE27A' if py < y else '#F5BE45')
    G.px(im, round(x), round(y), '#FF9FBE'); G.px(im, round(x) - 2, round(y), '#9AD2FF'); G.px(im, round(x) + 2, round(y), '#9AD2FF')
    return im
for n in range(11): G.save(bracelet(n), f'item/sisters_bracelet_{n}')
flat = lambda t: {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'iamababymod:item/{t}'}}
for n in range(1, 11): put(A/f'models/item/sisters_bracelet_{n}.json', flat(f'sisters_bracelet_{n}'))
put(A/'models/item/sisters_bracelet.json', {**flat('sisters_bracelet_0'), 'overrides': [{'predicate': {'iamababymod:beads': n / 10 - .01}, 'model': f'iamababymod:item/sisters_bracelet_{n}'} for n in range(1, 11)]})

# ---- Пуговка с зайчиком ----
im = G.new(32)
m = G.mask(32, 32, lambda d, s: d.ellipse([3 * s, 3 * s, 29 * s, 29 * s], fill=255))
for x, y in m:
    r = math.hypot(x - 15.5, y - 15.5)
    G.px(im, x, y, G.mix('#FFE3EE', '#F5A3C2', (x + y) / 62) if r > 9.6 else G.mix('#D8EEFF', '#A9D3F5', (x + y - 14) / 36))
for p in G.edge(m): G.px(im, *p, '#C4648B')
for x, y in m:
    if 9.2 < math.hypot(x - 15.5, y - 15.5) < 10.2: G.px(im, x, y, '#E286AA')
bun = G.mask(32, 32, lambda d, s: (d.ellipse([10.4 * s, 14 * s, 21.6 * s, 23.6 * s], fill=255), d.ellipse([11 * s, 7 * s, 14.6 * s, 17 * s], fill=255), d.ellipse([17.4 * s, 7 * s, 21 * s, 17 * s], fill=255)))
for x, y in bun: G.px(im, x, y, '#FFFFFF')
for x in (12, 19): G.rect(im, x, 10, 1, 4, '#FFB5CC')
for x in (13, 18): G.rect(im, x, 17, 1, 2, '#5A3A56')                         # глазки, они же дырочки для нитки
G.rect(im, 15, 19, 2, 1, '#F58DB2')
for x in (11, 20): G.px(im, x, 20, '#FFC2D6')
for x, y in ((8, 7), (7, 8), (9, 6)): G.px(im, x, y, '#FFFFFF')
G.save(im, 'item/bunny_button')
put(A/'models/item/bunny_button.json', flat('bunny_button'))

# ---- Достижения ----
adv('bead', 'iamababymod:bunny_button', 'nanny')
adv('sisters', 'iamababymod:sisters_bracelet', 'bead', frame='challenge', components={'iamababymod:beads': 511})
adv('secret', 'iamababymod:sisters_bracelet', 'sisters', frame='challenge', components={'iamababymod:beads': 1023})
