"""Десять персонажей мода: подгузники, пачки, соски, бутылочки. Нужна Pillow.
Запуск из папки iamababymod: python tools/gen_heroes.py (заодно перерисует и всё из gen_textures.py)"""
from gen_textures import *

INK = '#4B3B52'
# Общая палитра объёмных деталей (ушки, хвостики): 16 клеток, порядок как в gen_data.py и HeroExtras.java
PALETTE = ['#FFFFFF', '#FFB3CE', '#F2799F', '#FFD0AE', '#FFF1DC', '#4A4550', '#5877B8', '#FFAE57',
           '#A9DBFA', '#74B2EC', '#CDB2F5', '#FFD75E', '#A6E6C6', '#FF9C8C', '#7CCB7A', '#D5DCE8']

# Головы: слои (фигура, координаты 0..100, цвет). e — овал, p — многоугольник
HEAD = {
    'bunny': [('e', (16, 0, 42, 62), '#FFFFFF'), ('e', (58, 0, 84, 62), '#FFFFFF'), ('e', (23, 8, 35, 50), '#FFB3CE'), ('e', (65, 8, 77, 50), '#FFB3CE'), ('e', (6, 36, 94, 100), '#FFFFFF')],
    'kitty': [('p', (8, 50, 12, 6, 46, 30), '#FFC79C'), ('p', (92, 50, 88, 6, 54, 30), '#FFC79C'), ('p', (16, 36, 18, 17, 34, 29), '#FF9FB8'), ('p', (84, 36, 82, 17, 66, 29), '#FF9FB8'),
              ('e', (4, 22, 96, 98), '#FFD9B8'), ('p', (42, 22, 58, 22, 50, 42), '#F5A66F'), ('p', (28, 25, 38, 23, 36, 37), '#F5A66F'), ('p', (72, 25, 62, 23, 64, 37), '#F5A66F'), ('e', (30, 62, 70, 96), '#FFF4E8')],
    'panda': [('e', (4, 6, 36, 40), '#4A4550'), ('e', (64, 6, 96, 40), '#4A4550'), ('e', (4, 16, 96, 98), '#FFFFFF'), ('e', (15, 44, 43, 78), '#5A5462'), ('e', (57, 44, 85, 78), '#5A5462')],
    'penguin': [('e', (5, 6, 95, 98), '#5877B8'), ('e', (14, 30, 54, 90), '#FFFFFF'), ('e', (46, 30, 86, 90), '#FFFFFF'), ('e', (22, 50, 78, 97), '#FFFFFF'), ('p', (44, 9, 50, 0, 56, 9), '#5877B8')],
    'whale': [('e', (4, 26, 96, 98), '#74B2EC'), ('p', (74, 40, 100, 14, 98, 52), '#74B2EC'), ('p', (74, 40, 72, 12, 92, 30), '#74B2EC'), ('e', (10, 64, 88, 98), '#E9F6FF'), ('e', (36, 4, 48, 20), '#A9DBFA'), ('e', (18, 6, 32, 20), '#A9DBFA'), ('p', (30, 12, 38, 12, 36, 30, 32, 30), '#A9DBFA')],
    'unicorn': [('p', (12, 44, 14, 12, 40, 30), '#FFFFFF'), ('p', (88, 44, 86, 12, 60, 30), '#FFFFFF'), ('e', (6, 26, 94, 100), '#FFFFFF'), ('p', (42, 34, 50, 0, 58, 34), '#FFD75E'),
                ('e', (4, 22, 36, 52), '#FFB3CE'), ('e', (24, 18, 50, 42), '#CDB2F5'), ('e', (0, 44, 20, 76), '#A9DBFA')],
    'dino': [('p', (22, 26, 30, 4, 42, 22), '#FF9C8C'), ('p', (40, 20, 50, 0, 60, 20), '#FF9C8C'), ('p', (58, 22, 70, 4, 78, 26), '#FF9C8C'), ('e', (5, 16, 95, 98), '#A6E6C6'), ('e', (18, 60, 82, 98), '#D8F7E6'), ('e', (12, 30, 24, 40), '#7FD0A9'), ('e', (76, 28, 90, 40), '#7FD0A9')],
    'astro': [('e', (2, 4, 98, 100), '#FFFFFF'), ('e', (10, 12, 90, 92), '#8FB4F0'), ('e', (17, 18, 39, 42), '#C8935E'), ('e', (61, 18, 83, 42), '#C8935E'), ('e', (16, 24, 84, 90), '#D9A673'), ('e', (32, 58, 68, 88), '#F8E4C8'), ('e', (14, 18, 30, 30), '#E4F0FF')],
    'strawberry': [('p', (4, 36, 96, 36, 66, 92, 50, 100, 34, 92), '#FF7F98'), ('e', (4, 14, 60, 72), '#FF7F98'), ('e', (40, 14, 96, 72), '#FF7F98'), ('p', (14, 22, 34, 12, 50, 0, 66, 12, 86, 22, 68, 26, 62, 38, 50, 27, 38, 38, 32, 26), '#7CCB7A')],
    'octopus': [('e', (8, 2, 92, 82), '#CDB2F5'), ('e', (2, 66, 28, 98), '#CDB2F5'), ('e', (25, 70, 51, 100), '#CDB2F5'), ('e', (49, 70, 75, 100), '#CDB2F5'), ('e', (72, 66, 98, 98), '#CDB2F5'), ('p', (25, 100, 28, 78, 31, 100), '#9C7CD0'), ('p', (47, 100, 50, 80, 53, 100), '#9C7CD0'), ('p', (69, 100, 72, 78, 75, 100), '#9C7CD0'), ('e', (22, 10, 34, 20), '#EBDDFF'), ('e', (38, 6, 44, 12), '#EBDDFF')]}
# Лицо: высота глаз, рот, румянец, цвет глаз
FACE = {'bunny': (64, 'nose'), 'kitty': (58, 'cat'), 'panda': (60, 'nose'), 'penguin': (56, 'beak'), 'whale': (58, 'smile'), 'unicorn': (64, 'smile'),
        'dino': (52, 'smile'), 'astro': (52, 'nose'), 'strawberry': (52, 'smile'), 'octopus': (48, 'o')}
HEROES = list(HEAD)

def layer(im, w, h, spec, ox=0, oy=0):
    kind, c, col = spec
    def draw(d, s):
        pts = [v * (w if i % 2 == 0 else h) / 100 * s for i, v in enumerate(c)]
        (d.ellipse if kind == 'e' else d.polygon)(pts, fill=255)
    m = mask(w, h, draw)
    for x, y in m:
        px(im, ox + x, oy + y, col)
    return {(ox + x, oy + y) for x, y in m}

def face(im, name, w, h, ox=0, oy=0):
    """Глазки, румянец и ротик в рамке w x h."""
    ey, mouth = FACE[name]
    cx = ox + w / 2; y = oy + h * ey / 100
    big = w >= 13
    ew, eh = max(1, round(w * (0.12 if w < 30 else 0.155))), max(1, round(h * 0.17)) if big else max(1, round(h * 0.2))
    dx = w * 0.215
    ink = '#FFFFFF' if name == 'panda' else INK
    lx, rx = round(cx - dx - ew / 2), round(cx + dx - ew / 2)
    lx = round(2 * cx) - rx - ew                      # строго симметрично
    ty = round(y - eh / 2)
    for x in (lx, rx):
        if name == 'panda' and big:
            rect(im, x, ty, ew, eh, INK)
        else:
            rect(im, x, ty, ew, eh, ink if not (name == 'panda') else '#FFFFFF')
        if ew >= 4:                                   # крупный глаз скругляем и добавляем блики
            for a, b in ((0, 0), (ew - 1, 0), (0, eh - 1), (ew - 1, eh - 1)):
                base = im.getpixel((x + a, ty - 1)); px(im, x + a, ty + b, base)
            rect(im, x + 1, ty + 1, 2, 2, '#FFFFFF'); px(im, x + ew - 2, ty + eh - 2, '#C9B8D6')
        elif ew >= 2:
            px(im, x, ty, '#FFFFFF')
    bl = '#FF8FAE' if name in ('strawberry', 'octopus', 'astro') else '#FFB3C6'
    if name == 'strawberry': bl = '#FFB9C6'
    bw = max(1, round(w * 0.13)); by = ty + eh + (1 if w >= 18 else 0)
    if big:
        for x in (lx - bw + (0 if w < 18 else -1), rx + ew + (0 if w < 18 else 1)):
            rect(im, x, by, bw, max(1, round(h * 0.07)), bl)
    c = round(2 * cx) // 2                            # рот: чётная ширина — два центральных пикселя
    even = round(2 * cx) % 2 == 0
    k = max(1, round(w / 20))
    my = ty + eh - (0 if w >= 18 else 1)
    cw = 2 if even else 1; x0 = c - 1 if even else c
    if mouth == 'beak':
        rect(im, x0 - k, my, cw + 2 * k, k, '#FFAE57'); rect(im, x0 - k + 1, my + k, cw + 2 * k - 2, k, '#E98C32')
    elif not big:
        px(im, x0, my + 1, '#F2799F' if mouth in ('nose', 'cat') else INK); px(im, x0 + cw - 1, my + 1, '#F2799F' if mouth in ('nose', 'cat') else INK)
    elif mouth in ('nose', 'cat'):
        col = '#F2799F' if name in ('bunny', 'kitty') else INK
        rect(im, x0 - (k - 1), my, cw + 2 * (k - 1), k, col); rect(im, x0, my + k, cw, 1, col)
        for a in range(1, k + 2):
            for s in (x0 - a, x0 + cw - 1 + a):
                px(im, s, my + k + (1 if a <= k else 0), INK)
    elif mouth == 'smile':
        n = 1 + k
        for a in (x0 - n, x0 + cw - 1 + n): rect(im, a, my, 1, k, INK)
        rect(im, x0 - n + 1, my + k, cw + 2 * n - 2, 1, INK)
        if k > 1: rect(im, x0 - n + 1, my + k - 1, cw + 2 * n - 2, 1, '#F2799F')
    else:
        rect(im, x0, my, cw, k + 1, '#A35C9A')
    if name == 'kitty' and w >= 18:
        for s in (-1, 1):
            for j in (0, 1):
                xs = lx - bw - 4 if s < 0 else rx + ew + bw + 1
                rect(im, xs, by + j * 3 * k - 1, 3, 1, '#C98A5C')
    if name == 'strawberry' and big:
        for fx, fy in ((22, 42), (78, 42), (50, 44), (34, 80), (66, 80), (50, 90)):
            px(im, ox + w * fx / 100, oy + h * fy / 100, '#FFE48A')
    if name == 'dino' and big:
        px(im, x0 - 1, ty + 1, '#6FBF98'); px(im, x0 + cw, ty + 1, '#6FBF98')

def head(name, n, outline=True):
    im = new(n)
    m = set()
    for spec in HEAD[name]:
        m |= layer(im, n, n, spec)
    if n >= 12:                                       # мягкая тень снизу
        for x, y in m:
            t = max(0, y / n - 0.72) * 0.45
            if t: px(im, x, y, mix(im.getpixel((x, y)), '#8E7FB0', t))
    if outline:
        for p in edge(m):
            px(im, *p, mix(im.getpixel(p), '#5E4A78', 0.42 if n >= 12 else 0.3))
    face(im, name, n, n)
    return im
def paste(im, part, cx, cy):
    im.alpha_composite(part, (round(cx - part.width / 2), round(cy - part.height / 2)))

# ---------- Фасоны подгузников: иконки ----------
CUT = {'bunny': 'frill', 'kitty': 'pants', 'panda': 'tape', 'penguin': 'pants', 'whale': 'night', 'unicorn': 'frill', 'dino': 'pants', 'astro': 'night', 'strawberry': 'frill', 'octopus': 'tape'}
def grey(im, x, y, v):
    px(im, x, y, (round(255 * max(0, min(1, v))),) * 3)

# трусики: резинка кругом, без липучек
legs = mask(32, 32, lambda d, s: (d.ellipse((-6 * s, 17 * s, 11.5 * s, 34 * s), fill=255), d.ellipse((20.5 * s, 17 * s, 38 * s, 34 * s), fill=255)))
P = mask(32, 32, lambda d, s: d.rounded_rectangle((3 * s, 5 * s, 29 * s, 28 * s), radius=4 * s, fill=255)) - legs
base, panel = new(32), new(32)
near = lambda x, y, r: any((x + a, y + b) in legs for a in range(-r, r + 1) for b in range(-r, r + 1))
for x, y in P:
    v = 1 - 0.12 * ((x - 15.5) / 13) ** 2 - 0.06 * max(0, y - 14) / 14
    if y in (6, 7, 9, 10): v = 0.98 if x % 2 else 0.83
    if near(x, y, 2): v = 0.98 if (x + y) % 2 else 0.82
    grey(base, x, y, v)
for p in edge(P): px(base, *p, '#9C9CA6')
for x, y in P:
    if 12 <= y <= 26 and 7 <= x <= 24 and not near(x, y, 3) and (x, y) not in edge(P):
        px(panel, x, y, mix('#FFFFFF', '#DCE6F2', 0.6 if x in (7, 24) or y == 12 else 0))
save(base, 'item/diaper_pants_base'); save(panel, 'item/diaper_pants_panel')

# с рюшами: оборка по поясу и ножкам, бантик
F_ = {(x, y) for y in range(7, 29) for x in range(32) if abs(x - 15.5) < half(y) - 1.5 + (1.5 if (y // 2) % 2 and y > 13 else 0)}
F_ |= {(x, y) for x in range(1, 31) for y in range(5, 9) if y > 5 or x % 4 in (1, 2)}
base, panel = new(32), new(32)
for x, y in F_:
    v = 1 - 0.10 * (abs(x - 15.5) / 14.5) ** 2
    if y <= 8: v = (1.0, 0.9, 0.97, 0.84)[(x + (y > 6)) % 4]
    if y > 13 and half(y) - abs(x - 15.5) < 3.4: v = 1.0 if (y // 2) % 2 else 0.86
    grey(base, x, y, v)
for p in edge(F_): px(base, *p, '#A8A8B2')
for x, y in PANEL:
    if y >= 10 and (x, y) in F_ and abs(x - 15.5) < inner(y) - 0.6:
        px(panel, x, y, mix('#FFFFFF', '#E9E2F2', max(0, y - 20) / 9))
save(base, 'item/diaper_frill_base'); save(panel, 'item/diaper_frill_panel')

# ночной: пухлый, стёганый, с полумесяцем
N = mask(32, 32, lambda d, s: (d.rounded_rectangle((1 * s, 5 * s, 31 * s, 15 * s), radius=3 * s, fill=255), d.ellipse((4.5 * s, 7 * s, 27.5 * s, 30 * s), fill=255)))
base, panel = new(32), new(32)
for x, y in N:
    v = 1 - 0.14 * (abs(x - 15.5) / 14) ** 2 - 0.10 * max(0, y - 16) / 14
    if y in (6, 7): v = 0.97 if x % 2 else 0.84
    if (x + y) % 7 == 0 or (x - y) % 7 == 0: v -= 0.07
    grey(base, x, y, v)
for p in edge(N): px(base, *p, '#94949E')
ins = mask(32, 32, ellipse(7, 9, 25, 28))
for x, y in ins:
    px(panel, x, y, mix('#FFFFFF', '#D8E3F3', max(0, (y - 18) / 12)))
for x0 in (3, 25): rect(panel, x0, 9, 4, 4, '#FFFFFF'); rect(panel, x0, 13, 4, 1, '#B8C4D4')
save(base, 'item/diaper_night_base'); save(panel, 'item/diaper_night_panel')

def bow(im, cx, y, c='#FFB3CE', d='#F2799F'):
    art(im, cx - 4, y, ['##...##', '###d###', '##ddd##', '#..d..#'], {'#': c, 'd': d})
for h in HEROES:
    im = new(32)
    c = CUT[h]
    paste(im, head(h, 11 if c == 'pants' else 14), *((16.5, 17.5) if c == 'pants' else (16, 18)))   # у трусиков вырезы для ножек: большая мордочка вылезает за край
    for x in (15, 16): px(im, x, 26, '#F2CF3B')
    if c == 'frill': bow(im, 16, 6, *(('#FF9C8C', '#E0707A') if h == 'strawberry' else ('#CDB2F5', '#A487DA') if h == 'unicorn' else ()))
    if c == 'night':
        for x, y in ((9, 10), (22, 9), (6, 19), (25, 19)): px(im, x, y, '#FFE27A')
    save(im, f'item/diaper_{h}')
    im = new(32); paste(im, head(h, 12), 16, 16); save(im, f'item/used_diaper_{h}')

# ---------- Соски: разные щитки и колечки ----------
def heart(cx, cy, r):
    return lambda d, s: (d.ellipse(((cx - r) * s, (cy - r * .8) * s, (cx + r * .12) * s, (cy + r * .32) * s), fill=255), d.ellipse(((cx - r * .12) * s, (cy - r * .8) * s, (cx + r) * s, (cy + r * .32) * s), fill=255),
                         d.polygon([((cx - r * .93) * s, (cy + .02 * r) * s), ((cx + r * .93) * s, (cy + .02 * r) * s), (cx * s, (cy + r) * s)], fill=255))
def star(cx, cy, r, k=0.62):
    pts = [(cx + math.sin(i * math.pi / 5) * (r if i % 2 == 0 else r * k), cy - math.cos(i * math.pi / 5) * (r if i % 2 == 0 else r * k)) for i in range(10)]
    return lambda d, s: d.polygon([(a * s, b * s) for a, b in pts], fill=255)
def flower(cx, cy, r, n=6):
    return lambda d, s: [d.ellipse(((cx + math.cos(a) * r * .58 - r * .5) * s, (cy + math.sin(a) * r * .58 - r * .5) * s, (cx + math.cos(a) * r * .58 + r * .5) * s, (cy + math.sin(a) * r * .58 + r * .5) * s), fill=255) for a in [i * math.tau / n - math.pi / 2 for i in range(n)]] + [d.ellipse(((cx - r * .6) * s, (cy - r * .6) * s, (cx + r * .6) * s, (cy + r * .6) * s), fill=255)]
def cloud(cx, cy, r):
    return lambda d, s: [d.ellipse(((cx + a - b) * s, (cy + c - b) * s, (cx + a + b) * s, (cy + c + b) * s), fill=255) for a, c, b in ((-r * .62, r * .1, r * .45), (r * .62, r * .1, r * .45), (-r * .2, -r * .25, r * .55), (r * .3, -r * .2, r * .5), (0, r * .25, r * .5))]
CY = 16.5
SHIELD = {'round': ellipse(6, 7, 26, 26), 'heart': heart(16, 16.5, 12), 'star': star(16, 17.5, 13.5), 'flower': flower(16, CY, 11), 'cloud': cloud(16, 16.5, 13), 'oval': ellipse(3, 9, 29, 24)}
def loop(outer, inn):
    return mask(32, 32, outer) - mask(32, 32, inn)
HANDLE = {'ring': loop(ellipse(9.5, 20, 22.5, 32), ellipse(12, 22.4, 20, 29.6)), 'heart': loop(heart(16, 25, 6.8), heart(16, 24.9, 4.1)), 'star': loop(star(16, 25.5, 7.2, .55), star(16, 25.5, 3.6, .55)),
          'bow': mask(32, 32, lambda d, s: (d.polygon([(8 * s, 23 * s), (16 * s, 26 * s), (8 * s, 31 * s)], fill=255), d.polygon([(24 * s, 23 * s), (16 * s, 26 * s), (24 * s, 31 * s)], fill=255), d.ellipse((13.5 * s, 24 * s, 18.5 * s, 29 * s), fill=255))), 'button': set()}
PAC = {'bunny': ('heart', 'bow'), 'kitty': ('oval', 'ring'), 'panda': ('flower', 'ring'), 'penguin': ('round', 'button'), 'whale': ('cloud', 'ring'), 'unicorn': ('star', 'heart'),
       'dino': ('flower', 'star'), 'astro': ('star', 'star'), 'strawberry': ('heart', 'heart'), 'octopus': ('cloud', 'button')}
for h, (sh, hd) in PAC.items():
    base, panel, over = new(32), new(32), new(32)
    m = mask(32, 32, SHIELD[sh])
    for x, y in m: grey(base, x, y, 1.0 - 0.012 * (y - 7))
    for p in edge(m): px(base, *p, '#A2A2AC')
    for x, y in HANDLE[hd] - m: grey(base, x, y, 0.93 if (x + y) % 5 else 1.0)
    for x, y in edge(HANDLE[hd]) - m:
        if hd == 'bow': px(base, x, y, '#B0B0BA')
    for x, y in nip:                                   # сосочек прячется за щитком
        if (x, y) not in m:
            px(panel, x, y, mix('#FBE3C2', '#E2B27C', (x - 11) / 10 * 0.8) if (x, y) not in edge(nip) else '#CC9A66')
    if (13, 3) in nip: rect(panel, 13, 3, 2, 2, '#FFFFFF')
    for x in ((7, 24) if sh in ('oval', 'cloud', 'round') else ()):
        if (x, 17) in m: rect(over, x, 17, 1, 2, '#74747E')
    paste(over, head(h, 14), 16, 16 if sh != 'star' else 17)
    worn = [im.copy() for im in (base, over)]
    save(worn[0], f'item/worn_pacifier_{h}_base'); save(worn[1], f'item/worn_pacifier_{h}')
    save(base, f'item/pacifier_{h}_base'); save(panel, f'item/pacifier_{h}_panel'); save(over, f'item/pacifier_{h}')

# ---------- Бутылочки ----------
TINT = {'bunny': '#F9A9C8', 'kitty': '#FFC49C', 'panda': '#B7E3AE', 'penguin': '#9CD2F5', 'whale': '#7FB6EE', 'unicorn': '#DDBBF5', 'dino': '#9BE0BE', 'astro': '#93A9EA', 'strawberry': '#FF9DB2', 'octopus': '#E7ADE6'}
R_ = lambda x0, y0, x1, y1, r: lambda d, s: d.rounded_rectangle((x0 * s, y0 * s, x1 * s, y1 * s), radius=r * s, fill=255)
BODY = {'round': ellipse(6, 11, 26, 31), 'tall': R_(9, 11, 23, 31, 3), 'wide': R_(7, 13, 25, 31, 5), 'waist': lambda d, s: (d.ellipse((8 * s, 10 * s, 24 * s, 22 * s), fill=255), d.ellipse((7 * s, 17 * s, 25 * s, 31 * s), fill=255)),
        'heart': heart(16, 20.5, 11.5), 'star': star(16, 21, 12.5, .68)}
BOTTLE = {'bunny': ('waist', 'nipple'), 'kitty': ('round', 'nipple'), 'panda': ('wide', 'handles'), 'penguin': ('tall', 'nipple'), 'whale': ('round', 'straw'), 'unicorn': ('heart', 'nipple'),
          'dino': ('wide', 'straw'), 'astro': ('star', 'nipple'), 'strawberry': ('waist', 'handles'), 'octopus': ('round', 'handles')}
def bottle(h, full):
    shape, top = BOTTLE[h]; t = TINT[h]; lo, hi = mix(t, '#6A5A9A', 0.28), mix(t, '#FFFFFF', 0.55)
    im = new(32)
    if top == 'handles':
        for box in ((1, 14, 13, 27), (19, 14, 31, 27)):
            m = mask(32, 32, ellipse(*box)); g = m - mask(32, 32, ellipse(box[0] + 2.6, box[1] + 2.6, box[2] - 2.6, box[3] - 2.6))
            for p in g: px(im, *p, t)
            for p in edge(m): px(im, *p, lo)
    b = mask(32, 32, BODY[shape])
    for x, y in b:
        px(im, x, y, mix('#FFFFFF', '#DFE2F2', max(0, x - 16) / 9) if full and y >= 14 else rgb(mix('#DDF1FB', t, 0.18)[:3], 135))
    for p in edge(b): px(im, *p, mix('#86AFC8', t, 0.35))
    for y in range(24, 29):
        if (24 - y, y) in b: pass
    paste(im, head(h, 14 if shape not in ('tall',) else 13), 16, 22 if shape != 'star' else 21.5)
    for i, y in enumerate(range(16, 28, 3)):           # мерные чёрточки на боку
        xs = [x for x, yy in b if yy == y]
        if xs and shape in ('tall', 'wide', 'waist'): px(im, max(xs) - 1, y, '#7FA6C4')
    # крышка
    cw = 16 if shape in ('wide', 'round') else 14
    x0 = 16 - cw // 2
    rect(im, x0, 9, cw, 4, t); rect(im, x0 + 1, 9, cw - 2, 1, hi); rect(im, x0, 12, cw, 1, lo)
    for x in range(x0 + 1, x0 + cw, 2): px(im, x, 11, mix(t, lo, 0.5))
    if top == 'straw':
        for i, (x, y) in enumerate(((17, 8), (17, 7), (17, 6), (17, 5), (18, 4), (19, 3), (20, 2), (21, 2))):
            rect(im, x, y, 2, 1 if y > 2 else 2, '#FFFFFF' if i % 3 == 0 else t)
        rect(im, 12, 7, 8, 2, hi)
    else:
        n2 = mask(32, 32, lambda d, s: (d.ellipse((12.5 * s, 1 * s, 19.5 * s, 7 * s), fill=255), d.polygon([(13.5 * s, 4 * s), (18.5 * s, 4 * s), (21 * s, 9 * s), (11 * s, 9 * s)], fill=255)))
        for x, y in n2: px(im, x, y, mix('#FCE6C8', '#DFAF7B', (x - 11) / 10))
        for x, y in edge(n2):
            if y < 8: px(im, x, y, '#C8965F')
        rect(im, 14, 3, 1, 3, '#FFFFFF')
    return im
for h in HEROES:
    save(bottle(h, True), f'item/baby_bottle_{h}'); save(bottle(h, False), f'item/empty_baby_bottle_{h}')

# ---------- Погремушка ----------
def stick(base, panel, top):
    for y in range(top, 26):
        for x in (14, 15, 16, 17): grey(base, x, y, (0.86, 1, 0.97, 0.8)[x - 14])
    r = loop(ellipse(11.5, 22, 20.5, 31), ellipse(13.8, 24.2, 18.2, 28.8))
    for x, y in r: grey(base, x, y, 0.92 if (x + y) % 4 else 1)
    for x in range(12, 20): px(panel, x, top, '#FFFFFF'); px(panel, x, top + 1, '#DDE3EE')
base, panel = new(32), new(32)
ball = mask(32, 32, ellipse(6, 1, 26, 20))
for x, y in ball: grey(base, x, y, 1 - 0.018 * max(0, y - 6) - 0.006 * abs(x - 14))
for p in edge(ball): px(base, *p, '#A2A2AC')
stick(base, panel, 20)
for x, y in ball - edge(ball):
    if 8 <= y <= 13: px(panel, x, y, '#FFFFFF' if y not in (8, 13) else '#DDE3EE')
rect(panel, 10, 4, 3, 2, '#FFFFFF')
save(base, 'item/rattle_base'); save(panel, 'item/rattle_panel')
for p in MOTIF:
    im = new(32)
    for x in (10.5, 21.5) if len(MOTIF[p][0]) > 4 else (9, 16, 23): motif(im, p, x, 11, 1)
    for x, y in [(x, y) for x in range(32) for y in range(32) if (x, y) not in ball - edge(ball)]: im.putpixel((x, y), (0, 0, 0, 0))
    save(im, f'item/rattle_{p}')
base, panel = new(32), new(32); stick(base, panel, 19)
save(base, 'item/rattle_hero_base'); save(panel, 'item/rattle_hero_panel')
for h in HEROES:
    im = new(32); paste(im, head(h, 20), 16, 10); save(im, f'item/rattle_{h}')

# ---------- Прорезыватель: колечко из мягких бусин ----------
BEADS = ('#FFB3CE', '#A9DBFA', '#FFE58A', '#B9EBCB', '#D9C3F8')
def bead(x, y, r):
    return mask(32, 32, ellipse(x - r, y - r, x + r, y + r))
for kind in ('teether', 'teether_hero'):
    base, panel = new(32), new(32)
    for i in range(10):
        a = math.radians(-90 + 36 * i); cx, cy = 16 + 10 * math.cos(a), 19 + 9.6 * math.sin(a); m = bead(cx, cy, 3.4)
        for x, y in m:
            v = 1 - 0.035 * max(0, x - cx + y - cy); rim = (x, y) in edge(m)
            if i % 2: grey(base, x, y, 0.72 if rim else v)
            else: px(panel, x, y, mix(BEADS[i // 2], '#7A6A92', 0.3 if rim else 1 - v))
        px(panel, round(cx - 2), round(cy - 2), '#FFFFFF')
    if kind == 'teether':
        disc = bead(16, 8, 7.2)
        for x, y in disc:
            grey(base, x, y, 0.72 if (x, y) in edge(disc) else 1)
            px(panel, x, y, (0, 0, 0, 0))
        for x, y in bead(16, 8, 5.8): px(panel, x, y, '#FFFFFF')
    save(base, f'item/{kind}_base'); save(panel, f'item/{kind}_panel')
for p in MOTIF:
    im = new(32); motif(im, p, 16, 8, 1); save(im, f'item/teether_{p}')
for h in HEROES:
    im = new(32); paste(im, head(h, 18), 16, 9); save(im, f'item/teether_{h}')

# ---------- Каталог ----------
im = new(32)
bk = mask(32, 32, R_(4, 3, 28, 30, 3))
for x, y in bk: px(im, x, y, mix('#FFB9D2', '#F48FB4', y / 32))
for p in edge(bk): px(im, *p, '#C9608A')
rect(im, 5, 27, 22, 2, '#FFFFFF'); rect(im, 5, 28, 22, 1, '#DDE3EE'); rect(im, 7, 4, 2, 23, '#D9739B')
paste(im, head('bunny', 14), 18, 15); art(im, 13, 23, ['.#.#.', '#####', '.###.', '..#..'], {'#': '#FFFFFF'}); art(im, 19, 23, ['.#.#.', '#####', '.###.', '..#..'], {'#': '#A9DBFA'})
save(im, 'item/catalog')

# ---------- На игроке ----------
pn = Image.open(T / 'entity/diaper/panel.png').convert('RGBA')
for x0, w in ((16 * K, 4 * K), (28 * K, 4 * K)): pn.paste((0, 0, 0, 0), (x0, WAIST + 6, x0 + w, WAIST + 13))   # трусики без липучек
pn.paste((0, 0, 0, 0), (17 * K, WAIST + 6, 20 * K, WAIST + 13))
save(pn, 'entity/diaper/panel_pants')
for h in HEROES:
    im = ent()
    c = {'#': PALETTE[1]}
    for fx, n in ((20, 13), (32, 18)):
        x0 = fx * K
        for x, y in (((5, 11), (27, 11), (8, 19), (24, 19)) if n == 13 else ((4, 11), (28, 11), (4, 20), (28, 20))):
            motif(im, 'hearts' if h in ('bunny', 'kitty', 'strawberry', 'unicorn') else 'stars' if h == 'astro' else 'dots', x0 + x, WAIST + y, 1, {'#': mix(TINT[h], '#FFFFFF', 0.15)}) if h not in ('panda', 'dino') else motif(im, 'leaves', x0 + x, WAIST + y, 1, {'#': '#9FD99A', 'd': '#7CBF78'})
        paste(im, head(h, n), x0 + 16, WAIST + (10 if n == 13 else 14))
    save(im, f'entity/diaper/{h}')
im = new(256)                                          # детали: 16 клеток палитры по 16 x 16 точек модели
for i, c in enumerate(PALETTE):
    x0, y0 = i % 4 * 64, i // 4 * 64
    for y in range(64):
        for x in range(64):
            v = ((x // 2) * 7 + (y // 2) * 13 + (x // 2) * (y // 2)) % 5
            px(im, x0 + x, y0 + y, mix(c, '#8878A8', 0.035 * v / 2))
save(im, 'entity/diaper/extras')

# ---------- Пачки: лицо персонажа во весь перед ----------
im = new(64)
for i, c in enumerate(PALETTE):
    for y in range(16):
        for x in range(16):
            px(im, i % 4 * 16 + x, i // 4 * 16 + y, mix(mix(c, '#FFFFFF', 0.18 if y == 0 else 0), '#8878A8', 0.12 * y / 16))
save(im, 'block/pack_colors')
E = lambda *c: ('e', c[:4], c[4]); Pg = lambda *c: ('p', c[:-1], c[-1])
# размеры пачки в пикселях блока (как в gen_data.py) и роспись переда поверх заливки
SIZE = {'bunny': (10, 7.5, 8), 'kitty': (11, 8, 8), 'panda': (10.5, 8, 9), 'penguin': (10, 9.5, 8), 'whale': (10.5, 7.5, 9), 'unicorn': (10, 8, 8), 'dino': (11, 8, 8), 'astro': (10, 9.5, 8), 'strawberry': (10, 8, 8), 'octopus': (10.5, 8, 9)}
FRONT = {
    'bunny': ('#FFFFFF', [E(34, 62, 66, 110, '#FFF3F7')]),
    'kitty': ('#FFD9B8', [Pg(44, 0, 56, 0, 50, 24, '#F5A66F'), Pg(26, 0, 36, 0, 33, 17, '#F5A66F'), Pg(74, 0, 64, 0, 67, 17, '#F5A66F'), Pg(0, 40, 12, 46, 0, 52, '#F5A66F'), Pg(100, 40, 88, 46, 100, 52, '#F5A66F'), E(30, 52, 70, 100, '#FFF4E8')]),
    'panda': ('#FFFFFF', [E(16, 26, 42, 70, '#5A5462'), E(58, 26, 84, 70, '#5A5462')]),
    'penguin': ('#5877B8', [E(8, 14, 54, 82, '#FFFFFF'), E(46, 14, 92, 82, '#FFFFFF'), E(12, 44, 88, 120, '#FFFFFF')]),
    'whale': ('#74B2EC', [E(-10, 58, 110, 140, '#E9F6FF'), Pg(22, 100, 24, 74, 26, 100, '#BFDDF5'), Pg(48, 100, 50, 72, 52, 100, '#BFDDF5'), Pg(74, 100, 76, 74, 78, 100, '#BFDDF5'), E(10, 8, 20, 16, '#A9DBFA'), E(82, 14, 88, 20, '#A9DBFA')]),
    'unicorn': ('#FFFFFF', [E(-8, -30, 40, 30, '#FFB3CE'), E(26, -34, 66, 22, '#CDB2F5'), E(56, -30, 90, 14, '#A9DBFA'), E(-14, 10, 12, 60, '#A9DBFA'), E(-10, 48, 10, 90, '#CDB2F5')]),
    'dino': ('#A6E6C6', [E(14, 56, 86, 130, '#D8F7E6'), E(6, 8, 18, 22, '#7FD0A9'), E(84, 6, 94, 20, '#7FD0A9'), E(22, 4, 28, 12, '#7FD0A9')]),
    'astro': ('#F4F7FD', [E(6, 5, 94, 86, '#AEB9D6'), E(9, 8, 91, 83, '#7FA4E8'), E(16, 12, 38, 34, '#C8935E'), E(62, 12, 84, 34, '#C8935E'), E(15, 18, 85, 96, '#D9A673'), Pg(0, 84, 100, 84, 100, 100, 0, 100, '#F4F7FD'), E(33, 48, 67, 80, '#F8E4C8'), E(14, 14, 28, 24, '#DCE9FF')]),
    'strawberry': ('#FF7F98', [Pg(0, 0, 100, 0, 100, 6, 88, 18, 76, 7, 62, 22, 50, 8, 38, 22, 24, 7, 12, 18, 0, 6, '#7CCB7A')]),
    'octopus': ('#CDB2F5', [E(8, 6, 22, 20, '#EBDDFF'), E(26, 4, 33, 11, '#EBDDFF'), E(80, 10, 90, 20, '#BC9DEA'), E(70, 5, 76, 11, '#BC9DEA')])}
FEY = {'bunny': 42, 'kitty': 44, 'panda': 48, 'penguin': 46, 'whale': 40, 'unicorn': 48, 'dino': 40, 'astro': 46, 'strawberry': 46, 'octopus': 44}
for h in HEROES:
    w, hh, d = (round(v * 4) for v in SIZE[h])
    fill, layers = FRONT[h]
    im = new(64); rect(im, 0, 0, w, hh, fill)
    pic = new(w, hh)
    for s in layers: layer(pic, w, hh, s)
    im.alpha_composite(pic)
    for y in range(hh):                                # плёнка: тень по краям и снизу
        for x in range(w):
            e = min(x, w - 1 - x)
            t = (0.16 if e == 0 else 0.05 if e == 1 else 0) + 0.10 * (y / hh) ** 3
            px(im, x, y, mix(im.getpixel((x, y)), '#6B5A90', t))
    old = FACE[h]; FACE[h] = (FEY[h], old[1])
    fw = 34
    face(im, h, fw, hh, round((w - fw) / 2), 0)
    FACE[h] = old
    if h == 'strawberry':
        for x, y in ((5, 12), (35, 12), (12, 25), (28, 26), (20, 28), (4, 23), (36, 23)): rect(im, x, y, 1, 2, '#FFE48A')
    if h == 'astro':
        rect(im, 4, hh - 5, 6, 3, '#FF9C8C'); rect(im, 12, hh - 5, 3, 3, '#FFD75E'); rect(im, 17, hh - 5, 3, 3, '#A9DBFA')
    bx, by = w - 7, hh - 6                             # кружок с подгузником
    bd = mask(64, 64, ellipse(bx - 5.5, by - 5.5, bx + 5.5, by + 5.5))
    for p in bd: px(im, *p, '#FFFFFF')
    for p in edge(bd): px(im, *p, TINT[h])
    art(im, bx - 4, by - 3, ['########', '#######.'[::-1][::-1], '.######.', '..####..', '...##...'], {'#': TINT[h]}); rect(im, bx - 2, by - 2, 4, 2, '#FFFFFF')
    save(im, f'block/diaper_pack_front_{h}')
    im = new(64); wave(im, d)
    for x, y in ((8, 13), (d - 8, 13), (d / 2, hh - 9)): paste(im, head(h, 11), x, y)
    for x, y in ((d / 2, 8), (4, hh - 8), (d - 5, hh - 8)): motif(im, 'hearts', x, y, 1, {'#': '#FFFFFF'})
    save(im, f'block/diaper_pack_side_{h}')

# ---------- Бодики и балетные пачки ----------
def R2(*boxes): return set().union(*[mask(32, 32, R_(*b)) for b in boxes])
suit = R2((9, 4, 23, 23, 2), (4, 5, 28, 13, 3)) | mask(32, 32, ellipse(10, 14, 22, 29))
suit -= mask(32, 32, ellipse(12, 0, 20, 8)); suit -= mask(32, 32, ellipse(3, 19, 13, 33)); suit -= mask(32, 32, ellipse(19, 19, 29, 33))
base, panel = new(32), new(32)
for x, y in suit: grey(base, x, y, 1 - 0.006 * y - (0.08 if x in (9, 22) and y > 11 else 0))
for p in edge(suit): px(base, *p, '#A2A2AC')
for x, y in suit:
    if y in (12, 13) and (x < 9 or x > 22): px(panel, x, y, '#FFFFFF' if y == 12 else '#DDE3EE')
for x in range(11, 21):
    ys = [y for y in range(4, 12) if (x, y) in suit]
    if ys: px(panel, x, ys[0], '#FFFFFF'); px(panel, x, ys[0] + 1, '#DDE3EE')
for x in (14, 16, 18): px(panel, x - (x > 16), 27, '#8C95AC')
save(base, 'item/bodysuit_base'); save(panel, 'item/bodysuit_panel')
for p in MOTIF:
    im = new(32); motif(im, p, 16, 15, 1); save(im, f'item/bodysuit_{p}')
for h in HEROES:
    im = new(32); paste(im, head(h, 13), 16, 16); save(im, f'item/bodysuit_{h}')

# балетная пачка: атласный пояс и три слоя фатина
base, panel = new(32), new(32)
for i, (x0, x1, y0, y1) in enumerate(((5, 27, 11, 20), (3, 29, 14, 23), (1, 31, 17, 26))):
    m = mask(32, 32, ellipse(x0, y0, x1, y1))
    for x, y in m: grey(base, x, y, (0.86, 0.93, 1)[i] - (0.10 if (x * 3 + i) % 7 == 0 else 0))
    for x, y in m:
        if (x, y + 1) not in m and x % 2: px(base, x, y, '#FFFFFF')
        elif (x, y + 1) not in m: px(base, x, y, '#B4B4BE')
for x in range(10, 22):
    for y in range(8, 14): grey(base, x, y, 0.95 if y < 12 else 0.8)
rect(panel, 10, 11, 12, 2, '#FFFFFF'); rect(panel, 10, 13, 12, 1, '#DDE3EE')
for x, y in ((7, 19), (24, 20), (12, 23), (19, 24), (4, 21), (27, 22)): px(panel, x, y, '#FFF6C8')
save(base, 'item/tutu_base'); save(panel, 'item/tutu_panel')
for p in MOTIF:
    im = new(32); motif(im, p, 16, 18.5, 1); save(im, f'item/tutu_{p}')
for h in HEROES:
    im = new(32); paste(im, head(h, 11), 16, 18); save(im, f'item/tutu_{h}')

# На игроке: бодик на туловище, плечах и верху бёдер (развёртка как у подгузника)
base, panel = ent(), ent()
def part(im, x, y, w, h, v):
    for i in range(int(w * K)):
        for j in range(int(h * K)): grey(im, int(x * K) + i, int(y * K) + j, v - (0.05 if i % (4 * K) == 0 else 0) - 0.0008 * j)
part(base, 16, 20, 24, 12, 1); part(base, 20, 16, 16, 4, 0.95)
part(base, 40, 20, 16, 4, 0.98); part(base, 44, 16, 4, 4, 1)
part(base, 0, 20, 16, 1.5, 0.96); part(base, 4, 16, 4, 4, 0.95)
rect(panel, 40 * K, int(23.4 * K), 16 * K, int(0.6 * K), '#FFFFFF'); rect(panel, 0, int(21 * K), 16 * K, int(0.5 * K), '#FFFFFF')
neck = lambda x, y: ((x - 24 * K) / (2.4 * K)) ** 2 + ((y - 20 * K) / (1.7 * K)) ** 2
for x in range(20 * K, 28 * K):
    for y in range(20 * K, 23 * K):
        d = neck(x + .5, y + .5)
        if d < 1: base.putpixel((x, y), (0, 0, 0, 0))
        elif d < 1.75: px(panel, x, y, '#FFFFFF' if d < 1.5 else '#DDE3EE')
for i in (-1, 0, 1): rect(panel, int((24 + i * 1.1) * K) - 2, int(31.2 * K), 4, 4, '#8C95AC'); rect(panel, int((24 + i * 1.1) * K) - 2, int(31.2 * K), 2, 2, '#FFFFFF')
save(base, 'entity/bodysuit/base'); save(panel, 'entity/bodysuit/panel')
spots = [(21.3, 25), (26.7, 25), (22, 29.5), (26, 29.5), (34, 23.5), (38, 23.5), (36, 26), (34, 28.7), (38, 28.7), (18, 23), (18, 28), (30, 23), (30, 28), (42, 21.6), (46, 21.6), (50, 21.6)]
for p in MOTIF:
    im = ent()
    for x, y in spots + [(24, 27)]: motif(im, p, int(x * K), int(y * K), 1)
    save(im, f'entity/bodysuit/{p}')
for h in HEROES:
    im = ent(); paste(im, head(h, 5 * K), 24 * K, int(26.2 * K))
    m = 'hearts' if h in ('bunny', 'kitty', 'strawberry', 'unicorn') else 'stars' if h in ('astro', 'octopus') else 'leaves' if h in ('panda', 'dino') else 'dots'
    for x, y in spots[4:]: motif(im, m, int(x * K), int(y * K), 1, {'#': mix(TINT[h], '#FFFFFF', 0.45), 'd': mix(TINT[h], '#555566', 0.2)})
    save(im, f'entity/bodysuit/{h}')
# ---------- Колготки ----------
legs = R2((9, 3, 23, 12, 2), (9, 6, 15, 27, 2), (17, 6, 23, 27, 2), (6, 23, 15, 29, 3), (17, 23, 26, 29, 3))
base, panel = new(32), new(32)
for x, y in legs: grey(base, x, y, 1 - (0.05 if x % 2 else 0) - (0.10 if y in (16, 18) and x % 6 < 4 else 0))
for p in edge(legs): px(base, *p, '#A2A2AC')
rect(panel, 10, 4, 12, 2, '#FFFFFF'); rect(panel, 10, 6, 12, 1, '#DDE3EE')
for x, y in legs:
    if y > 25 and (x < 9 or x > 22): px(panel, x, y, '#FFFFFF' if (x, y + 1) in legs else '#DDE3EE')
for x, y in ((15, 3), (17, 3)): rect(panel, x - 1, y - 1, 2, 3, '#F7A8C4')
px(panel, 15, 3, '#E8637F'); px(panel, 16, 3, '#E8637F')
save(base, 'item/tights_base'); save(panel, 'item/tights_panel')
for p in MOTIF:
    im = new(32); motif(im, p, 12, 13, 1); motif(im, p, 20, 20, 1); save(im, f'item/tights_{p}')
for h in HEROES:
    im = new(32); paste(im, head(h, 9), 11.5, 17); paste(im, head(h, 9), 20.5, 17); save(im, f'item/tights_{h}')
base, panel = ent(), ent()
part(base, 0, 20, 16, 12, 1); part(base, 4, 16, 8, 4, 0.94); part(base, 16, 28, 24, 4, 0.98)
for x in range(16 * K):                                # рубчик и гармошка на коленках
    for y in range(20 * K, 32 * K):
        if x % 3 == 0: grey(base, x, y, 0.92)
        if y in (int(26.2 * K), int(27.2 * K), int(28 * K)) and (x // 5 + y) % 4: grey(base, x, y, 0.84)
rect(panel, 0, int(31 * K), 16 * K, K, '#FFFFFF'); rect(panel, 0, int(30.8 * K), 16 * K, 1, '#DDE3EE')
rect(panel, 8 * K, 16 * K, 4 * K, 4 * K, '#FFFFFF')
rect(panel, 16 * K, 28 * K, 24 * K, max(1, K // 2), '#FFFFFF')
save(base, 'entity/tights/base'); save(panel, 'entity/tights/panel')
dots = [(2, 22), (2, 28.8), (10, 22), (10, 28.8), (14, 24.5), (14, 29), (6, 22), (6, 29)]
for p in MOTIF:
    im = ent()
    for x, y in dots + [(2, 25.4), (10, 25.4)]: motif(im, p, int(x * K), int(y * K), 1)
    save(im, f'entity/tights/{p}')
for h in HEROES:                                       # зверята на коленках
    im = ent()
    m = 'hearts' if h in ('bunny', 'kitty', 'strawberry', 'unicorn') else 'stars' if h in ('astro', 'octopus') else 'leaves' if h in ('panda', 'dino') else 'dots'
    for x, y in dots[:6]: motif(im, m, int(x * K), int(y * K), 1, {'#': mix(TINT[h], '#FFFFFF', 0.45), 'd': mix(TINT[h], '#555566', 0.2)})
    paste(im, head(h, int(3.6 * K)), 6 * K, int(25.4 * K)); save(im, f'entity/tights/{h}')
# Фатин: 64 x 64, верхняя половина плотнее, нижний слой прозрачнее к краю
im = new(64)
for y in range(64):
    for x in range(64):
        v = 1 - (0.12 if (x * 5 + y // 7) % 9 == 0 else 0) - (0.06 if (x + y) % 2 else 0)
        px(im, x, y, tuple([int(255 * v)] * 3))
for x in range(0, 64, 5): px(im, x, (x * 7) % 64, '#FFFFFF')
save(im, 'entity/tutu')
