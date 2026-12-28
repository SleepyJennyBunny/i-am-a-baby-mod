"""Сарафан, джинсовый комбинезон, вязаная шапка, ячейка для колготок и значок холода. Запуск из iamababymod: python tools/gen_clothes.py"""
from gen_heroes import *

SMALL = lambda h: 'hearts' if h in ('bunny', 'kitty', 'strawberry', 'unicorn') else 'stars' if h in ('astro', 'octopus') else 'leaves' if h in ('panda', 'dino') else 'dots'
soft = lambda h: {'#': mix(TINT[h], '#FFFFFF', 0.45), 'd': mix(TINT[h], '#555566', 0.2)}
U = lambda v: int(round(v * K))

def looks(name, size, spots, faces, n, item_spots, item_face, item_n):
    """Рисунки на вещи: узоры по точкам, у персонажей мордочка и мелкий узор вокруг."""
    for p in MOTIF:
        im = new(*size)
        for x, y in spots + faces: motif(im, p, U(x), U(y), 1)
        save(im, f'entity/{name}/{p}')
        im = new(32)
        for x, y in item_spots: motif(im, p, x, y, 1)
        save(im, f'item/{name}_{p}')
    for h in HEROES:
        im = new(*size)
        for x, y in spots: motif(im, SMALL(h), U(x), U(y), 1, soft(h))
        for x, y in faces: paste(im, head(h, n), U(x), U(y))
        save(im, f'entity/{name}/{h}')
        im = new(32); paste(im, head(h, item_n), *item_face); save(im, f'item/{name}_{h}')

def cloth(im, x, y, w, h, v, wave=0):
    for i in range(U(w)):
        for j in range(U(h)): grey(im, U(x) + i, U(y) + j, v - (wave * (0.5 + 0.5 * math.sin(i * 0.9))) - 0.0012 * j)
def box(im, x, y, w, h, c): rect(im, U(x), U(y), max(1, U(w)), max(1, U(h)), c)
def clear(im, x, y, w, h):
    for i in range(U(w)):
        for j in range(U(h)): im.putpixel((U(x) + i, U(y) + j), (0, 0, 0, 0))

# ---------- Сарафан ----------
size = (64 * K, 64 * K)
base, panel = new(*size), new(*size)
cloth(base, 0, 4, 24, 10, 1); cloth(base, 4, 0, 8, 4, 0.96)
clear(base, 0, 4, 4, 3.2); clear(base, 12, 4, 4, 3.2)                       # проймы
for x in (4, 16):                                                           # вырез спереди и сзади, остаются лямки
    clear(base, x, 4, 1, 2.6); clear(base, x + 2.6, 4, 2.8, 2.6); clear(base, x + 7, 4, 1, 2.6)
    box(panel, x + 0.8, 6.4, 6.4, 0.5, '#FFFFFF')
    for i in range(6): box(panel, x + 1.1 + i, 6.9, 0.5, 0.3, '#FFFFFF')
clear(base, 4, 0, 1, 4); clear(base, 6.6, 0, 2.8, 4); clear(base, 11, 0, 1, 4)
box(panel, 0, 12.6, 24, 0.9, '#FFFFFF'); box(panel, 0, 13.5, 24, 0.25, '#DDE3EE')
for dx, w, h in ((-1.6, 1.3, 1.5), (0.3, 1.3, 1.5), (-0.4, 0.8, 0.9)): box(panel, 8 + dx, 12.3 + (0.3 if w < 1 else 0), w, h, '#F7A8C4' if w > 1 else '#E8637F')
for x, y, w, h, d, v in ((0, 14, 10, 3, 6, 0.99), (0, 23, 11, 3, 7, 0.95), (0, 33, 12, 3, 8, 0.91)):
    cloth(base, x + d, y, w, d, v); cloth(base, x, y + d, 2 * (w + d), h, v, 0.10)
W = 40
box(panel, 0, 43.1, W, 0.9, '#FFFFFF')
for i in range(W): box(panel, i, 42.7, 0.5, 0.4, '#FFFFFF')
save(base, 'entity/sundress/base'); save(panel, 'entity/sundress/panel')
looks('sundress', size, [(x + 1.5, 21.5) for x in range(0, 32, 4)] + [(x + 3, 31.5) for x in range(0, 34, 5)] + [(x + 1.5, 42) for x in range(0, 38, 4)], [(8, 9.6)], U(4.6),
      [(12, 21), (20, 23), (15, 26), (16, 12)], (16, 20), 12)

dress = mask(32, 32, lambda d, s: (d.polygon([(11*s, 9*s), (21*s, 9*s), (21*s, 15*s), (29*s, 28*s), (3*s, 28*s), (11*s, 15*s)], fill=255), d.rectangle((11*s, 3*s, 13*s, 10*s), fill=255), d.rectangle((19*s, 3*s, 21*s, 10*s), fill=255)))
base, panel = new(32), new(32)
for x, y in dress: grey(base, x, y, 1 - 0.007 * y - (0.09 if y > 16 and (x * 2 + y) % 7 == 0 else 0))
for p in edge(dress): px(base, *p, '#A2A2AC')
for x, y in dress:
    if y in (14, 15): px(panel, x, y, '#FFFFFF' if y == 14 else '#DDE3EE')
    if (x, y + 1) not in dress and y > 20: px(panel, x, y, '#FFFFFF')
    if (x, y + 2) not in dress and y > 20 and x % 2: px(panel, x, y, '#FFFFFF')
    if y == 9 and 11 <= x <= 20: px(panel, x, y, '#FFFFFF')
art(panel, 13, 13, ['pp.pp', 'pprpp', 'p...p'], {'p': '#F7A8C4', 'r': '#E8637F'})
save(base, 'item/sundress_base'); save(panel, 'item/sundress_panel')

# ---------- Джинсовый комбинезон: ткань синяя всегда, краска красит карманы, заплатки и отвороты ----------
DENIM, DARK, SEAM = '#5E86BE', '#3F6299', '#F0B35A'
def denim(im, x, y, w, h):
    for i in range(U(w)):
        for j in range(U(h)):
            a, b = U(x) + i, U(y) + j
            px(im, a, b, mix(DENIM, DARK, 0.28 if (a + b) % 4 == 0 else 0.1 if (a - b) % 5 == 0 else 0))
base, panel = ent(), ent()
denim(panel, 0, 20, 16, 12); denim(panel, 4, 16, 8, 4); denim(panel, 16, 27.4, 24, 4.6); denim(panel, 21, 22, 6, 5.5)
for x in (21, 26, 33, 38): denim(panel, x, 20, 1.1, 7.5)
for x in (21, 26): denim(panel, x, 16, 1.1, 4)
denim(panel, 33, 24.5, 6, 3)
for x, y, w in ((16, 27.5, 24), (21.2, 22.3, 5.6)): box(panel, x, y, w, 0.25, SEAM)
for x in (1.9, 9.9, 23.9): box(panel, x, 28.2 if x > 20 else 20, 0.25, 3.8 if x > 20 else 10.4, SEAM)
for x in (21.05, 26.05): box(panel, x, 22.1, 1, 1, '#FFE08A'); box(panel, x + .3, 22.4, .4, .4, '#C98A2E')
def patch(x, y, w, h):
    clear(panel, x, y, w, h); cloth(base, x, y, w, h, 1)
    for i in range(0, U(w), 2): px(panel, U(x) + i, U(y), SEAM); px(panel, U(x) + i, U(y + h) - 1, SEAM)
patch(22.2, 23.6, 3.6, 3.4)                                                 # кармашек на груди
patch(5, 24.8, 2.4, 2.4)                                                    # заплатка на коленке
patch(33.6, 28.6, 2, 2.2); patch(36.4, 28.6, 2, 2.2)
clear(panel, 0, 30.6, 16, 1.4); cloth(base, 0, 30.6, 16, 1.4, 0.97)          # отвороты
save(base, 'entity/overalls/base'); save(panel, 'entity/overalls/panel')
looks('overalls', (64 * K, 32 * K), [(6.2, 26), (34.6, 29.7), (37.4, 29.7)], [(24, 25.3)], U(3.3), [(16, 14), (11, 24)], (16, 14), 9)

suit = R2((10, 9, 22, 20, 1), (8, 16, 24, 21, 1), (8, 18, 15, 30, 1), (17, 18, 24, 30, 1), (10, 2, 13, 12, 1), (19, 2, 22, 12, 1))
base, panel = new(32), new(32)
for x, y in suit:
    (px(panel, x, y, mix(DENIM, DARK, 0.3 if (x + y) % 3 == 0 else 0)) if y < 27 else grey(base, x, y, 1))
for x, y in edge(suit): px(panel, x, y, '#2F4A78') if y < 27 else px(base, x, y, '#A2A2AC')
for x0, y0, w, h in ((12, 11, 8, 7), (9, 22, 5, 4)):
    for x in range(x0, x0 + w):
        for y in range(y0, y0 + h):
            rim = x in (x0, x0 + w - 1) or y in (y0, y0 + h - 1)
            panel.putpixel((x, y), rgb(SEAM) if rim and (x + y) % 2 else (0, 0, 0, 0)); grey(base, x, y, 1)
rect(panel, 9, 19, 14, 1, SEAM)
for x in (10, 20): rect(panel, x, 9, 2, 2, '#FFE08A')
save(base, 'item/overalls_base'); save(panel, 'item/overalls_panel')

# ---------- Вязаная шапка ----------
size = (64 * K, 32 * K)
base, panel = new(*size), new(*size)
def knit(im, x, y, w, h, v):
    for i in range(U(w)):
        for j in range(U(h)): grey(im, U(x) + i, U(y) + j, v - (0.14 if i % 4 == 3 else 0.07 if (j + (i % 4 == 1)) % 3 == 0 else 0))
knit(base, 8, 0, 8, 8, 0.97); knit(base, 0, 8, 32, 5, 1); knit(base, 8, 13, 16, 8, 0.86); knit(base, 0, 21, 32, 2, 0.88); knit(base, 34, 13, 8, 7, 0.95)
rng = random.Random(5)
for i in range(U(16)):
    for j in range(U(8)):
        if j >= U(4) or U(4) <= i < U(12): v = 1 - rng.random() * 0.13; px(panel, U(34) + i, U(0) + j, (round(255 * v), round(252 * v), round(248 * v)))
box(panel, 34, 19.2, 8, 0.8, '#FFFFFF')
box(panel, 0, 21, 32, 0.25, '#FFFFFF'); box(panel, 0, 22.75, 32, 0.25, '#FFFFFF')
save(base, 'entity/warm_hat/base'); save(panel, 'entity/warm_hat/panel')
looks('warm_hat', size, [(x, 9.4) for x in (2, 6, 18, 22, 26, 30)], [(12, 9.4)], 11, [(16, 14), (10, 17), (22, 17)], (16, 15), 11)

cap = mask(32, 32, ellipse(5, 7, 27, 33)) - R2((0, 22, 32, 32, 0)); cuff = R2((3, 20, 29, 27, 2)); flaps = R2((3, 25, 8, 31, 2), (24, 25, 29, 31, 2)); pom = mask(32, 32, ellipse(11, 1, 21, 10))
base, panel = new(32), new(32)
for part_, v in ((flaps, 0.9), (cap, 1), (cuff, 0.86)):
    for x, y in part_: grey(base, x, y, v - (0.12 if x % 3 == 0 else 0.05 if (y + x) % 2 else 0))
    for p in edge(part_): px(base, *p, '#A2A2AC')
for x, y in pom: px(panel, x, y, mix('#FFFFFF', '#DCD6E6', rng.random() * 0.8))
for p in edge(pom): px(panel, *p, '#B9B0C8')
save(base, 'item/warm_hat_base'); save(panel, 'item/warm_hat_panel')

# ---------- Ячейка, замочек, значок холода ----------
im = new(16)
art(im, 3, 1, ['.########.', '.########.', '.########.', '.###..###.', '.###..###.', '.###..###.', '.###..###.', '.###..###.', '.###..###.', '.###..###.', '.###..###.', '####..####', '####..####'], {'#': '#6F6F6F'})
save(im, 'gui/tights_slot')
im = new(7, 8); art(im, 0, 0, ['..kkk..', '.k...k.', '.k...k.', 'kkkkkkk', 'kyyyyyk', 'kyykyyk', 'kyyyyyk', 'kkkkkkk'], {'k': '#5B3A1E', 'y': '#FFD25E'})
save(im, 'gui/lock')
def flake(d, s):
    for a in range(6):
        c, q = math.cos(a * math.pi / 3 + math.pi / 6), math.sin(a * math.pi / 3 + math.pi / 6)
        d.line((18*s, 18*s, (18 + 15*c)*s, (18 + 15*q)*s), fill=255, width=int(3*s))
        for side in (-1, 1):
            e = a * math.pi / 3 + math.pi / 6 + side * 0.9
            d.line(((18 + 9*c)*s, (18 + 9*q)*s, (18 + 9*c + 5*math.cos(e))*s, (18 + 9*q + 5*math.sin(e))*s), fill=255, width=int(2.4*s))
    d.ellipse((10*s, 10*s, 26*s, 26*s), fill=255)
icon('chilly', flake, '#E8FAFF', '#7CC4EE', '#3F7FB5', (13, 16, ['#.#....#.#', '.#......#.'], {'#': '#2F5F8F'}), (15, 21, ['.####.', '#.##.#'], {'#': '#2F5F8F'}))

# ---------- Подушка и ещё два значка ----------
im = new(32)
pil = mask(32, 32, lambda d, s: (d.rounded_rectangle((4*s, 8*s, 28*s, 25*s), 5*s, fill=255), d.polygon([(3*s, 6*s), (9*s, 9*s), (6*s, 13*s)], fill=255), d.polygon([(29*s, 6*s), (23*s, 9*s), (26*s, 13*s)], fill=255), d.polygon([(3*s, 27*s), (9*s, 24*s), (6*s, 20*s)], fill=255), d.polygon([(29*s, 27*s), (23*s, 24*s), (26*s, 20*s)], fill=255)))
for x, y in pil: px(im, x, y, mix('#FFFFFF', '#C9D8F2', max(0, (y - 9) / 20)))
for x, y in pil:
    if (x + y) % 9 == 0: px(im, x, y, '#DCE6F8')
for p in edge(pil): px(im, *p, '#8FA3C8')
motif(im, 'stars', 16, 16, 1, {'#': '#FFD25E', 'd': '#E8A93A', 'k': '#4A4A52', 'w': '#FFFFFF'})
save(im, 'item/pillow')
icon('shame', lambda d, s: (d.ellipse((4*s, 10*s, 32*s, 34*s), fill=255), d.ellipse((13*s, 2*s, 24*s, 17*s), fill=255)), '#FFD9C4', '#F29A8C', '#A84A4A', (9, 20, ['#..#', '.##.'], {'#': '#7A2F38'}), (23, 20, ['#..#', '.##.'], {'#': '#7A2F38'}), (14, 27, ['.####.', '#....#'], {'#': '#7A2F38'}), (3, 3, ['..y..', 'yyyyy', '.yyy.', '.y.y.'], {'y': '#FFD25E'}), (28, 5, ['..y..', 'yyyyy', '.yyy.', '.y.y.'], {'y': '#FFD25E'}), (17, 6, ['##', '##'], {'#': '#E8637F'}))
icon('thinking', lambda d, s: (d.ellipse((3*s, 3*s, 33*s, 23*s), fill=255), d.ellipse((8*s, 23*s, 15*s, 29*s), fill=255), d.ellipse((4*s, 30*s, 8*s, 34*s), fill=255)), '#FFFFFF', '#B9C8E6', '#5F7299', (9, 11, ['###', '###', '###'], {'#': '#5F7299'}), (16, 11, ['###', '###', '###'], {'#': '#5F7299'}), (23, 11, ['###', '###', '###'], {'#': '#5F7299'}))
