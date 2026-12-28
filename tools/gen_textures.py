"""Рисует все текстуры. Нужна Pillow. Запуск из папки iamababymod: python tools/gen_textures.py
Слои *_base, *_tint и рисунки красятся в цвет красителя (белое = чистый цвет, серое = темнее)."""
import math, pathlib, random
from PIL import Image, ImageDraw
T = pathlib.Path('src/main/resources/assets/iamababymod/textures')
S = 8  # запас разрешения при рисовании гладких форм

def rgb(c, a=255):
    if isinstance(c, tuple):
        return c if len(c) == 4 else c + (a,)
    c = c.lstrip('#')
    return tuple(int(c[i:i+2], 16) for i in range(0, 6, 2)) + (a,)
def mix(a, b, t):
    a, b = rgb(a), rgb(b)
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(4))
def new(w, h=None):
    return Image.new('RGBA', (w, h or w), (0, 0, 0, 0))
def save(im, name):
    f = T / (name + '.png'); f.parent.mkdir(parents=True, exist_ok=True); im.save(f)
def px(im, x, y, c):
    if 0 <= x < im.width and 0 <= y < im.height:
        im.putpixel((int(x), int(y)), rgb(c))
def rect(im, x, y, w, h, c):
    ImageDraw.Draw(im).rectangle((x, y, x + w - 1, y + h - 1), fill=rgb(c))
def art(im, x, y, rows, pal, k=1):
    for j, r in enumerate(rows):
        for i, ch in enumerate(r):
            if ch in pal:
                rect(im, x + i * k, y + j * k, k, k, pal[ch])
def mask(w, h, draw):
    """Маска пикселей гладкой фигуры: draw(d, S) рисует её в S раз крупнее."""
    m = Image.new('L', (w * S, h * S), 0); draw(ImageDraw.Draw(m), S)
    m = m.resize((w, h), Image.BOX)
    return {(x, y) for y in range(h) for x in range(w) if m.getpixel((x, y)) >= 128}
def edge(m):
    return {p for p in m if any((p[0] + a, p[1] + b) not in m for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)))}
def ellipse(x0, y0, x1, y1):
    return lambda d, s: d.ellipse((x0 * s, y0 * s, x1 * s, y1 * s), fill=255)

# ---------- Рисунки: # цвет, d темнее, k глазки, w светлое ----------
MOTIF = {
    'clouds': ['..##...', '.####..', '######.', '#######', '.#####.'],
    'hearts': ['.#.#.', '#####', '#####', '.###.', '..#..'],
    'stars': ['...#...', '..###..', '#######', '.#####.', '.##.##.'],
    'dots': ['.##.', '####', '####', '.##.'],
    'ducks': ['..###..', '..#k#d.', '#.###..', '######.', '.####..'],
    'bears': ['##..##', '######', '#k##k#', '#wkkw#', '.####.'],
    'leaves': ['.##.##.', '.#####.', '..###..', '.#####.', '.##d##.', '...d...'],
    'moons': ['.###.', '##...', '##...', '##..#', '.###.']}
SHADE = {'clouds': ('#CFE3F5', '#B4CCE2')}
def motif_pal(p, base='#FFFFFF'):
    main, dark = SHADE.get(p, (base, '#B9B9B9'))
    return {'#': main, 'd': dark, 'k': '#4A4A52', 'w': '#EDEDED'}
def motif(im, p, cx, cy, k=1, pal=None):
    r = MOTIF[p]
    art(im, round(cx - len(r[0]) * k / 2), round(cy - len(r) * k / 2), r, pal or motif_pal(p), k)

# ---------- Иконка подгузника 32 x 32 ----------
def half(y):
    """Половина ширины подгузника на высоте y: пояс, вырезы для ног, мягкий низ."""
    if y < 14:
        return 14.5
    t = (y - 14) / 13
    w = 6.8 + 7.7 * max(0, 1 - t) ** 1.9
    return w - max(0, y - 25) ** 2 * 0.45
SHAPE = {(x, y) for y in range(6, 29) for x in range(32) if abs(x - 15.5) < half(y)} - {(1, 6), (30, 6)}
def inner(y):
    return min(half(y) - 2.6, 9.6)
PANEL = {(x, y) for (x, y) in SHAPE if 9 <= y <= 27 and abs(x - 15.5) < inner(y)}

base = new(32)
for x, y in SHAPE:
    d = abs(x - 15.5) / 14.5
    v = 1.0 - 0.13 * d ** 2 - 0.10 * max(0, y - 16) / 12
    if y in (7, 8):                       # собранная резинка пояса
        v = 0.97 if x % 2 else 0.84
    if y >= 14 and half(y) - abs(x - 15.5) < 2.4:  # оборки у ног
        v = 0.98 if (x + y) % 3 else 0.84
    base.putpixel((x, y), rgb((round(255 * v),) * 3))
for x, y in edge(SHAPE):
    px(base, x, y, '#9C9CA6' if y > 6 else '#B4B4BC')
save(base, 'item/diaper_base')

panel = new(32)
for x, y in PANEL:
    e = inner(y) - abs(x - 15.5)
    c = mix('#FFFFFF', '#DCE6F2', max(0, 1 - e / 3.2) * 0.75 + max(0, y - 20) / 7 * 0.35)
    if y == 9:
        c = rgb('#E3EAF3')
    px(panel, x, y, c)
for y in (15, 21):                        # мягкая простёжка
    for x in range(32):
        if (x, y) in PANEL and x % 4 != 1 and abs(x - 15.5) > 2:
            px(panel, x, y, '#E6EDF6')
for sx in (0, 1):                         # липучки
    f = lambda x: 31 - x if sx else x
    for y in range(10, 14):
        for x in range(3, 9):
            if (x, y) not in ((8, 10), (8, 13)):
                px(panel, f(x), y, '#FFFFFF' if y < 12 else '#EAF0F7')
    for x in range(3, 8):
        px(panel, f(x), 14, '#B8C4D4')
    for y in (11, 12):
        px(panel, f(8), y, '#C3CEDC'); px(panel, f(6), y, '#F7B6CC')
save(panel, 'item/diaper_panel')
dry = lambda im, x, y0, y1, c, lite: [px(im, x + i, y, lite if i == 0 else c) for y in range(y0, y1) for i in (0, 1)]
im = Image.open(T / 'item/diaper_panel.png'); dry(im, 15, 16, 25, '#F2CF3B', '#FBE67F'); save(im, 'item/diaper_panel')
for p in MOTIF:
    im = new(32)
    if p == 'dots':
        for x, y in ((11, 12), (20, 12), (16, 12), (12, 17), (19, 17), (13, 22), (19, 22)):
            rect(im, x - 1, y - 1, 2, 2, '#FFFFFF')
    else:
        motif(im, p, 16, 12.5)
        for x in (10.5, 21.5):
            motif(im, p, x, 18.5 if p != 'leaves' else 18)
        for x, y in ((12, 23), (19, 23)):
            rect(im, x, y, 1, 1, motif_pal(p)['#'])
    for y in range(32):
        for x in range(32):
            if (x, y) not in PANEL or y < 10 or (x in (15, 16) and y > 15):
                im.putpixel((x, y), (0, 0, 0, 0))
    save(im, f'item/diaper_{p}')

# Использованный: аккуратно свёрнутый валиком и заклеенный липучками
ROLL = mask(32, 32, lambda d, s: d.rounded_rectangle((3 * s, 9 * s, 29 * s, 26 * s), radius=8 * s, fill=255))
base = new(32); panel = new(32)
for x, y in ROLL:
    t = (y - 9) / 17
    v = 1 - 0.24 * abs(t - 0.32) ** 1.3 * 1.6 - (0.08 if x in (7, 24) else 0)
    px(base, x, y, (round(255 * v),) * 3)
for x, y in edge(ROLL):
    px(base, x, y, '#9C9CA6')
for x, y in ROLL - edge(ROLL):
    if 10 <= x <= 21:
        px(panel, x, y, mix('#FFFFFF', '#D8E2EE', abs((y - 14) / 12)))
    if x in (9, 22):
        px(panel, x, y, '#F7B6CC' if y % 2 else '#FBD9E4')
for x in range(5, 27):                    # край верхнего слоя
    px(panel, x, 20, '#C9D4E2')
for x0 in (6, 21):
    rect(panel, x0, 17, 5, 5, '#FFFFFF'); rect(panel, x0, 22, 5, 1, '#B8C4D4'); rect(panel, x0 + 1, 19, 3, 1, '#F7B6CC')
rect(panel, 12, 22, 8, 2, '#F6EDB0'); rect(panel, 12, 22, 8, 1, '#5B93EA')
save(base, 'item/used_diaper_base'); save(panel, 'item/used_diaper_panel')
for p in MOTIF:
    im = new(32); motif(im, p, 16, 15); save(im, f'item/used_diaper_{p}')

# ---------- Соска 32 x 32 ----------
SH = mask(32, 32, lambda d, s: (d.ellipse((2 * s, 11 * s, 17 * s, 22 * s), fill=255), d.ellipse((15 * s, 11 * s, 30 * s, 22 * s), fill=255),
                                d.rectangle((9 * s, 11.6 * s, 23 * s, 21.4 * s), fill=255)))
base = new(32); panel = new(32)
for x, y in SH:
    px(base, x, y, (round(255 * (1 - 0.02 * (y - 11) - 0.004 * abs(x - 16))),) * 3)
for x, y in edge(SH):
    px(base, x, y, '#A2A2AC')
for x in range(6, 13):
    px(base, x, 13, '#FFFFFF')
for x0 in (6, 25):                        # отверстия для воздуха
    rect(base, x0, 16, 1, 2, '#74747E')
nip = mask(32, 32, lambda d, s: (d.ellipse((11 * s, 1 * s, 21 * s, 9.5 * s), fill=255), d.rectangle((13 * s, 7 * s, 19 * s, 12 * s), fill=255)))
for x, y in nip:
    px(panel, x, y, mix('#FBE3C2', '#E2B27C', (x - 11) / 10 * 0.8 + (0.15 if y > 8 else 0)))
for x, y in edge(nip):
    if y < 11: px(panel, x, y, '#CC9A66')
rect(panel, 13, 3, 2, 2, '#FFFFFF'); px(panel, 13, 5, '#FFF6E8')
knob = mask(32, 32, ellipse(11.5, 12.5, 20.5, 20.5))
for x, y in knob:
    px(panel, x, y, mix('#FFFFFF', '#D5DEEA', (y - 12) / 9))
for x, y in edge(knob):
    px(panel, x, y, '#B4C0D0')
ring = mask(32, 32, ellipse(9.5, 18, 22.5, 30.5)) - mask(32, 32, ellipse(12, 20.4, 20, 28))
for x, y in ring:
    if (x, y) not in knob:
        px(panel, x, y, mix('#FBE27A', '#E3B32C', (y - 18) / 12))
for x, y in ((12, 27), (13, 28), (11, 25)):
    px(panel, x, y, '#FFF4BE')
save(base, 'item/pacifier_base'); save(panel, 'item/pacifier_panel')
for p in MOTIF:
    im = new(32); motif(im, p, 16, 16.5, 1, {'#': '#E9E9E9' if p not in SHADE else '#BFD6EC', 'd': '#A8A8A8', 'k': '#4A4A52', 'w': '#FFFFFF'})
    save(im, f'item/pacifier_{p}')

# ---------- Бутылочки 32 x 32 ----------
for name, full in (('baby_bottle', True), ('empty_baby_bottle', False)):
    im = new(32)
    body = mask(32, 32, lambda d, s: (d.rounded_rectangle((9 * s, 12 * s, 23 * s, 30 * s), radius=3.5 * s, fill=255),
                                      ))
    waist = {(x, y) for x, y in body if y in (19, 20, 21) and x in (9, 22)}
    body -= waist
    for x, y in body:
        if full and y >= 14:
            px(im, x, y, mix('#FFFFFF', '#DCE2F0', max(0, x - 15) / 8))
        else:
            px(im, x, y, rgb('#CFEAF7', 120))
    for x, y in edge(body):
        px(im, x, y, '#86AFC8')
    rect(im, 11, 15, 1, 12, '#FFFFFF')
    for y in (16, 19, 22, 25):
        rect(im, 19 if y % 2 else 18, y, 3 if y % 2 else 4, 1, '#7FA6C4')
    motif(im, 'hearts', 14.5, 21.5, 1, {'#': '#F58FB2'})
    rect(im, 8, 9, 16, 4, '#F592B5'); rect(im, 9, 9, 14, 1, '#FCC6D8'); rect(im, 8, 12, 16, 1, '#D66E95')
    for x in range(9, 24, 2):
        px(im, x, 11, '#E27FA4')
    t = mask(32, 32, lambda d, s: (d.ellipse((12.5 * s, 1 * s, 19.5 * s, 7 * s), fill=255), d.polygon([(13.5 * s, 4 * s), (18.5 * s, 4 * s), (21 * s, 9 * s), (11 * s, 9 * s)], fill=255)))
    for x, y in t:
        px(im, x, y, mix('#FCE6C8', '#DFAF7B', (x - 11) / 10))
    for x, y in edge(t):
        if y < 8: px(im, x, y, '#C8965F')
    rect(im, 14, 3, 1, 3, '#FFFFFF')
    if not full:
        rect(im, 13, 28, 5, 1, '#FFFFFF')
    save(im, f'item/{name}')

# ---------- Значки эффектов 36 x 36 ----------
im = new(36)
drop = mask(36, 36, lambda d, s: (d.ellipse((8 * s, 13 * s, 28 * s, 33 * s), fill=255), d.polygon([(18 * s, 2 * s), (26.8 * s, 18.5 * s), (9.2 * s, 18.5 * s)], fill=255)))
for x, y in drop:
    px(im, x, y, mix('#8CC4FF', '#3F7FE0', (x + y - 20) / 36))
for x, y in edge(drop):
    px(im, x, y, '#24509B')
rect(im, 12, 19, 2, 6, '#E4F2FF'); rect(im, 14, 17, 1, 3, '#E4F2FF')
for x in (15, 21):
    rect(im, x, 23, 2, 2, '#1F3E78')
art(im, 16, 27, ['.####.', '#....#'], {'#': '#1F3E78'})
save(im, 'mob_effect/soggy')
im = new(36)
moon = mask(36, 36, ellipse(3, 6, 29, 32)) - mask(36, 36, ellipse(12, 2, 34, 24))
for x, y in moon:
    px(im, x, y, mix('#FFF3AE', '#F1CB5A', (y - 6) / 26))
for x, y in edge(moon):
    px(im, x, y, '#9A78CF')
art(im, 9, 20, ['#..#', '.##.'], {'#': '#8A6BC9'}); px(im, 17, 26, '#F5A9A3'); px(im, 16, 26, '#F5A9A3')
art(im, 18, 11, ['####', '..#.', '.#..', '####'], {'#': '#FFFFFF'})
art(im, 25, 3, ['######', '....#.', '...#..', '..#...', '.#....', '######'], {'#': '#FFFFFF'})
save(im, 'mob_effect/drowsy')
def icon(name, shape, a, b, line, *art_):
    im = new(36); m = mask(36, 36, shape)
    for x, y in m: px(im, x, y, mix(a, b, y / 36))
    for p in edge(m): px(im, *p, line)
    for x, y, rows, pal in art_: art(im, x, y, rows, pal)
    save(im, f'mob_effect/{name}')
FACE_ = lambda c: [(12, 17, ['##', '##'], {'#': c}), (22, 17, ['##', '##'], {'#': c}), (14, 22, ['#......#', '.######.'], {'#': c})]
icon('cuddled', lambda d, s: (d.ellipse((3*s, 6*s, 19*s, 21*s), fill=255), d.ellipse((17*s, 6*s, 33*s, 21*s), fill=255), d.polygon([(4.4*s, 17*s), (31.6*s, 17*s), (18*s, 33*s)], fill=255)), '#FFC3D8', '#F07BA6', '#B24A75', (11, 14, ['#..#', '.##.'], {'#': '#8A2F57'}), (21, 14, ['#..#', '.##.'], {'#': '#8A2F57'}), (16, 19, ['#..#', '.##.'], {'#': '#8A2F57'}))
icon('giggles', ellipse(3, 3, 33, 33), '#FFF0A6', '#F6BE4C', '#B5792A', (9, 13, ['.##.', '#..#'], {'#': '#7A4A1E'}), (23, 13, ['.##.', '#..#'], {'#': '#7A4A1E'}), (11, 20, ['##############', '#rrrrrrrrrrrr#', '.#rrrppppprr#.', '..##rppppp##..', '....######....'], {'#': '#7A4A1E', 'r': '#D9545F', 'p': '#F7A8C4'}))
icon('zoomies', lambda d, s: d.polygon([(20*s, 2*s), (7*s, 20*s), (16*s, 20*s), (12*s, 34*s), (29*s, 14*s), (19*s, 14*s)], fill=255), '#D6F7C4', '#6FBF76', '#3F7F4C', (2, 9, ['#####', '.....', '.....', '.####'], {'#': '#FFFFFF'}), (2, 25, ['######', '......', '..####'], {'#': '#FFFFFF'}))
icon('hiccups', ellipse(4, 12, 24, 32), '#C9FBF4', '#5FC9BC', '#2F8A80', (9, 19, ['##', '##'], {'#': '#1F5F58'}), (17, 19, ['##', '##'], {'#': '#1F5F58'}), (12, 24, ['.##.', '#..#', '.##.'], {'#': '#1F5F58'}), (24, 4, ['.##.', '#..#', '#..#', '.##.'], {'#': '#FFFFFF'}), (30, 1, ['##', '##'], {'#': '#FFFFFF'}))
icon('safe_zone', lambda d, s: (d.polygon([(18*s, 3*s), (2*s, 18*s), (34*s, 18*s)], fill=255), d.rectangle((7*s, 16*s, 29*s, 32*s), fill=255)), '#FFD9A0', '#EE9A4C', '#A35A22', (13, 21, ['##......##', '##########', '#.#....#.#', '#...##...#', '.########.'], {'#': '#7A4A2A', '.': '#E9C79A'}))

# ---------- Подгузник на игроке: развёртка брони 64 x 32, в 4 раза подробнее ----------
K = 4
def ent():
    return new(64 * K, 32 * K)
base, panel = ent(), ent()
WAIST, HEM = 26 * K, 32 * K
rect(base, 16 * K, WAIST, 24 * K, 6 * K, '#FFFFFF')
for y in range(WAIST, HEM):
    for x in range(16 * K, 40 * K):
        r = y - WAIST
        v = 0.97 - 0.10 * (r / 24) ** 2
        if 1 <= r <= 4:
            v = 0.98 if x % 3 else 0.82      # резинка со сборкой
        if r in (0, 5):
            v = 0.80
        px(base, x, y, (round(255 * v),) * 3)
rect(base, 28 * K, 16 * K, 8 * K, 4 * K, '#EDEDED'); rect(panel, 28 * K, 16 * K, 8 * K, 4 * K, '#F3F7FC')
for face in (20, 32):                        # спереди и сзади: белая мягкая вставка
    x0 = face * K
    for y in range(WAIST + 6, HEM):
        for i in range(32):
            e = min(i, 31 - i); r = y - WAIST
            if e < 3 + (r - 6) * 0.12:
                continue
            c = mix('#FFFFFF', '#D9E4F0', max(0, 1 - (e - 3) / 4) * 0.8 + max(0, r - 18) / 6 * 0.3)
            px(panel, x0 + i, y, c)
    for i in range(6, 26):
        if i % 4: px(panel, x0 + i, WAIST + 14, '#E4ECF5')
for x0, w in ((17 * K, 5 * K), (26 * K, 5 * K)):   # липучки заходят с боков на перед
    rect(panel, x0, WAIST + 7, w, 5, '#FFFFFF'); rect(panel, x0, WAIST + 12, w, 1, '#B8C4D4'); rect(panel, x0, WAIST + 6, w, 1, '#D5DEEA')
rect(panel, 20 * K + 5, WAIST + 8, 1, 3, '#F7A8C4'); rect(panel, 27 * K - 2, WAIST + 8, 1, 3, '#F7A8C4')
for x in range(16 * K):                      # верх ног и оборка
    for r in range(8):
        v = 0.92 if r < 4 else (0.99 if x % 3 else 0.84)
        if r < (6 if x % 4 in (1, 2) else 8) or r < 6:
            px(base, x, 20 * K + r, (round(255 * v),) * 3)
rect(base, 4 * K, 16 * K, 4 * K, 4 * K, '#EDEDED')
for x in range(16 * K):
    if x % 4 in (1, 2):
        px(panel, x, 20 * K + 5, '#FFFFFF')
for y in range(4):                           # белая вставка продолжается между ног
    rect(panel, 7 * K, 20 * K + y, 6 * K, 1, '#F3F7FC')
save(base, 'entity/diaper/base'); save(panel, 'entity/diaper/panel')
for p in MOTIF:
    im = ent()
    for face in (20, 32):
        x0 = face * K
        if p == 'dots':
            pts = [(x, y) for j, y in enumerate((9, 14, 19)) for x in ((8, 24) if j % 2 else (11, 21))]
            pts = [(x, y) for x, y in pts if face == 32 or y > 12] + ([(16, 11)] if face == 32 else [])
        else:
            pts = [(8, 18), (24, 18)] + ([(16, 11)])
            if face == 32: pts += [(16, 20)]
        for x, y in pts:
            motif(im, p, x0 + x, WAIST + y)
    save(im, f'entity/diaper/{p}')
# Полоска: три белых кусочка, цвет даёт игра (DiaperPhysics.stripe); снизу вверх
for i in range(3):
    im = ent(); rect(im, 24 * K - 1, WAIST + 21 - i * 3, 2, 3, '#ECECEC'); rect(im, 24 * K - 1, WAIST + 21 - i * 3, 1, 3, '#FFFFFF'); save(im, f'entity/diaper/stripe_{i}')
# Ткань снизу чуть тускнеет: ровный переход, без пятен
im = ent()
for x in range(im.width):
    for y in range(im.height):
        if not base.getpixel((x, y))[3]: continue
        a = max(0, (y - WAIST - 8) / 16) if y >= WAIST else .75 * max(0, 1 - (y - 20 * K) / 8) if y >= 20 * K else (1 if 4 * K <= x < 8 * K or x >= 28 * K else 0)
        if a > 0: im.putpixel((x, y), (150, 146, 160, round(105 * min(1, a))))
save(im, 'entity/diaper/damp')

# ---------- Соска на лице 16 x 16, в 4 раза подробнее ----------
im = new(64)
rect(im, 0, 0, 40, 12, '#DADADA'); rect(im, 4, 4, 16, 8, '#FFFFFF')
rect(im, 4, 10, 16, 2, '#E2E2E2'); rect(im, 5, 5, 8, 1, '#FFFFFF')
for x in (4, 19):
    for y in (4, 11):
        px(im, x, y, (0, 0, 0, 0))
rect(im, 6, 7, 1, 2, '#7E7E88'); rect(im, 17, 7, 1, 2, '#7E7E88')
rect(im, 0, 16, 24, 8, '#E3EAF3'); rect(im, 4, 20, 8, 4, '#FFFFFF'); rect(im, 4, 23, 8, 1, '#C6D1DF')
art(im, 0, 32, ['.YY......YY.', '.Yy......yy.', '.Yy......yo.', '.yy......yo.', '.yyy....yyo.', '..yyyyyyyo..', '...yyyyoo...'],
    {'Y': '#FFF0A8', 'y': '#F2CF3B', 'o': '#D8A826'})
save(im, 'entity/pacifier')

# ---------- Пачка: мягкий пакет, 4 точки на пиксель ----------
W, H, D = 40, 30, 32
def gloss(w, h):
    im = new(64)
    for y in range(h):
        for x in range(w):
            v = 1.0 - 0.13 * (y / h) ** 2
            e = min(x, w - 1 - x)
            v -= 0.10 if e == 0 else 0.04 if e == 1 else 0
            if y in (3, 4) and x % 3 == 0:
                v -= 0.10                      # складки у запайки
            if (x + y) % 37 in (6, 7, 8) and y > 6:
                v = min(1, v + 0.06)           # блик плёнки
            px(im, x, y, (round(255 * min(1, v)),) * 3)
    rect(im, 0, h - 1, w, 1, '#C8C8C8')
    return im
save(gloss(W, H), 'block/diaper_pack_front_tint'); save(gloss(D, H), 'block/diaper_pack_side_tint')
def wave(im, w):
    for x in range(w):
        t = 1.6 + 1.2 * math.sin(x / w * math.tau * (w / 16))
        for y in range(round(t) + 1):
            px(im, x, y, '#FFFFFF')
        px(im, x, round(t) + 1, '#E3EAF3')
def diaper_pic(im, cx, cy, sc=0.62):
    """Маленький подгузник: прозрачные места показывают цвет пачки."""
    w = {}
    for y in range(6, 29):
        for x in range(32):
            if (x, y) in SHAPE:
                w[(round(cx + (x - 15.5) * sc - 0.01), round(cy + (y - 17) * sc))] = (x, y)
    pts = set(w)
    for q in pts:
        x, y = w[q]
        px(im, *q, '#FFFFFF' if (x, y) in PANEL else '#E8F0F8')
    for q in edge(pts):
        px(im, *q, '#8E9DB5')
    return pts
def pack_front(p):
    im = new(64); wave(im, W)
    cloud = mask(64, 64, lambda d, s: (d.ellipse((4 * s, 9 * s, 20 * s, 25 * s), fill=255), d.ellipse((20 * s, 9 * s, 36 * s, 25 * s), fill=255),
                                       d.ellipse((11 * s, 5 * s, 29 * s, 23 * s), fill=255), d.rounded_rectangle((3 * s, 15 * s, 37 * s, 27 * s), radius=6 * s, fill=255)))
    for x, y in cloud:
        px(im, x, y, '#FFFFFF')
    for x, y in edge(cloud):
        px(im, x, y, '#E6EEF7')
    pts = diaper_pic(im, 19.5, 17, 0.72)
    # мордашка на картинке делает пачку живой
    for x in (15, 23):
        rect(im, x, 15, 2, 2, '#3E4760'); px(im, x, 15, '#FFFFFF')
    art(im, 18, 17, ['#..#', '.##.'], {'#': '#3E4760'})
    rect(im, 13, 17, 2, 1, '#F9B0C6'); rect(im, 25, 17, 2, 1, '#F9B0C6')
    return im
def pack_side(p):
    im = new(64); wave(im, D)
    c = {'#': '#FFFFFF', 'd': '#E3E8F0', 'k': '#6A7285', 'w': '#F1F1F1'}
    for x, y in ((8, 11), (24, 11), (16, 18), (8, 25), (24, 25)):
        motif(im, p, x, y, 1, c)
    return im
for p in MOTIF:
    f = pack_front(p); c = {'#': '#FFFFFF', 'd': '#E3E8F0', 'k': '#6A7285', 'w': '#F1F1F1'}
    save(f, f'block/diaper_pack_front_{p}'); save(pack_side(p), f'block/diaper_pack_side_{p}')
im = new(64); rect(im, 0, 0, 64, 64, '#FFFFFF')
for x in range(0, 64, 3): rect(im, x, 0, 1, 64, '#E6E6E6')
save(im, 'block/diaper_pack_flap')
im = new(64); rect(im, 0, 0, 64, 64, '#D8DEE8'); save(im, 'block/diaper_pack_inside')
# сложенный подгузник: верх 9 x 28, бок
im = new(64)
for y in range(64):
    for x in range(64):
        e = min(x % 9, 8 - x % 9)
        px(im, x, y, mix('#FFFFFF', '#C4D0DF', [0.9, 0.35, 0.08, 0, 0][e]))
save(im, 'block/folded_diaper')
im = new(64)
for y in range(28):
    for x in range(9):
        if y in (3, 4, 23, 24) or (x in (3, 4, 5) and 12 <= y <= 15):
            px(im, x, y, '#FFFFFF' if x not in (0, 8) else '#C9C9C9')
save(im, 'block/folded_diaper_tint')

# ---------- Няня: 64 x 64, в 2 раза подробнее ----------
rnd = random.Random(7)
SKIN, SKIN2 = '#FBD9BE', '#F0C2A2'
HAIR = ['#7A4C2B', '#84532F', '#8E5C36']; HD, HL = '#64391E', '#A56F45'
DRESS = ['#94C6F0', '#8FC1EC', '#9ACBF3']; DD = '#78ABDB'
APRON, AP2 = '#FFFFFF', '#E6ECF5'
PINK, PINK2, PINKL = '#F487AC', '#D9638D', '#FCC0D4'
APRON_ON, GLASSES = True, False
def nanny_base():
    im = new(128)
    def cloth(x, y, w, h, cols):
        for j in range(h * 2):
            for i in range(w * 2):
                px(im, x * 2 + i, y * 2 + j, cols[(i // 2 + rnd.randrange(2)) % len(cols)])
    def hair(x, y, w, h):
        for i in range(w * 2):
            c = rnd.choice(HAIR)
            for j in range(h * 2):
                t = HL if j in (3, 4) and (i % 5) else HD if (i % 5 == 0 and j > 5) else c
                px(im, x * 2 + i, y * 2 + j, t)
    # голова
    hair(0, 8, 32, 8)
    for y in range(16):
        for x in range(16):
            px(im, 16 + x, y, HL if (x - 8) ** 2 + (y - 9) ** 2 in range(26, 40) else rnd.choice(HAIR))
    rect(im, 32, 0, 16, 16, SKIN2)
    rect(im, 16, 16, 16, 16, SKIN)
    # уши и щёки по бокам
    rect(im, 11, 22, 5, 10, SKIN); rect(im, 32, 22, 5, 10, SKIN); rect(im, 12, 25, 2, 3, SKIN2); rect(im, 34, 25, 2, 3, SKIN2)

    for x in range(16):
        depth = [9, 8, 6, 5, 5, 4, 4, 5, 4, 4, 5, 5, 6, 7, 8, 9][x]
        for y in range(depth):
            px(im, 16 + x, 16 + y, HL if y == 1 and x % 4 else HAIR[(x * 7) % 3] if y < depth - 1 else HD)
    for x in (0, 15):
        for y in range(9, 13): px(im, 16 + x, 16 + y, HAIR[0])
    # тело
    cloth(16, 20, 24, 12, DRESS); cloth(20, 16, 16, 4, DRESS)
    fx = 40
    rect(im, fx + 5, 40, 6, 2, SKIN); rect(im, fx + 6, 42, 4, 1, SKIN2)
    for i in range(5):                          # белый круглый воротничок
        px(im, fx + 3 + i, 40 + i // 2, APRON); px(im, fx + 12 - i, 40 + i // 2, APRON)
        px(im, fx + 3 + i, 41 + i // 2, APRON); px(im, fx + 12 - i, 41 + i // 2, APRON)
        px(im, fx + 3 + i, 42 + i // 2, AP2); px(im, fx + 12 - i, 42 + i // 2, AP2)
    rect(im, fx + 7, 44, 2, 2, PINK2); rect(im, fx + 4, 43, 3, 3, PINK); rect(im, fx + 9, 43, 3, 3, PINK); px(im, fx + 5, 44, PINKL); px(im, fx + 10, 44, PINKL)
    if APRON_ON:
        rect(im, fx + 3, 47, 10, 17, APRON); rect(im, fx + 3, 47, 10, 1, AP2)
        rect(im, fx + 2, 42, 2, 6, APRON); rect(im, fx + 12, 42, 2, 6, APRON)
    motif(im, 'hearts', fx + 8, 51.5, 1, {'#': PINK})
    rect(im, 32, 56, 48, 2, PINKL); rect(im, 32, 57, 48, 1, PINK)      # пояс
    rect(im, 70, 55, 4, 4, PINK2); rect(im, 65, 53, 5, 5, PINK); rect(im, 74, 53, 5, 5, PINK); rect(im, 66, 54, 2, 2, PINKL); rect(im, 76, 54, 2, 2, PINKL)
    # руки
    for ox, oy in ((40, 16), (32, 48)):
        cloth(ox, oy + 4, 14, 4, DRESS); cloth(ox + 4, oy, 3, 4, DRESS)
        for i in range(28):
            px(im, ox * 2 + i, oy * 2 + 15, DD); px(im, ox * 2 + i, oy * 2 + 16, APRON)
            px(im, ox * 2 + i, oy * 2 + 17, APRON if i % 3 else AP2)
        rect(im, ox * 2, oy * 2 + 18, 28, 14, SKIN); rect(im, ox * 2, oy * 2 + 27, 28, 1, SKIN2)
        rect(im, ox * 2 + 14, oy * 2, 6, 8, SKIN)
    # ноги: панталоны, гольфы с бантиком, туфельки
    for ox, oy in ((0, 16), (16, 48)):
        cloth(ox, oy + 4, 16, 4, DRESS); cloth(ox + 4, oy, 4, 4, DRESS)
        rect(im, ox * 2, oy * 2 + 16, 32, 2, SKIN)
        rect(im, ox * 2, oy * 2 + 18, 32, 9, '#FAFAFD'); rect(im, ox * 2, oy * 2 + 18, 32, 1, PINKL)
        for i in range(0, 32, 4): rect(im, ox * 2 + i, oy * 2 + 20, 1, 7, '#ECEFF6')
        rect(im, ox * 2, oy * 2 + 27, 32, 5, '#7A4632'); rect(im, ox * 2, oy * 2 + 31, 32, 1, '#5A3123')
        rect(im, ox * 2 + 10, oy * 2 + 27, 4, 2, '#FAFAFD'); rect(im, ox * 2 + 8, oy * 2 + 28, 8, 1, '#94583F'); rect(im, ox * 2 + 16, oy * 2, 8, 8, '#5A3123')
    # юбка 9 x 6 x 5 в (0, 32)
    u, v = 0, 64
    cloth(5, 32, 18, 5, DRESS); cloth(0, 37, 28, 6, DRESS)
    for i in range(56):
        for j in range(12):
            if i % 5 == 0: px(im, u + i, v + 10 + j, DD)
        px(im, u + i, v + 21, APRON); px(im, u + i, v + 20, APRON if i % 3 else AP2)
    if APRON_ON:
        rect(im, 13, 74, 12, 11, APRON); rect(im, 13, 74, 1, 11, AP2); rect(im, 24, 74, 1, 11, AP2)
        for i in range(12):
            px(im, 13 + i, 84, AP2 if i % 2 else APRON)
        rect(im, 15, 78, 4, 1, AP2); rect(im, 15, 79, 4, 3, '#F3F6FB'); rect(im, 20, 78, 4, 1, AP2)
    # пучок 4 x 4 x 3 в (28, 32); бантик: крыло 3 x 3 x 1 в (42, 32), узел 2 x 2 x 2 в (50, 32)
    hair(28, 32, 14, 7)
    rect(im, 84, 64, 16, 8, PINK); rect(im, 86, 66, 6, 6, PINK); rect(im, 87, 67, 3, 2, PINKL); rect(im, 90, 69, 2, 3, PINK2)
    rect(im, 100, 64, 16, 8, PINK2); rect(im, 104, 68, 4, 4, PINK2); px(im, 105, 69, PINKL)
    return im
EYE = {'w': '#FFFFFF', 'g': '#5B9A63', 'G': '#7FBF83', 'k': '#3A2A24', 'l': '#6B4030'}
OPEN = ['.kkk', 'kkwg', '.ggg', '.GGG']
def mood(im, name):
    im = im.copy()
    f = lambda x, y, rows, pal: art(im, 16 + x, 16 + y, rows, pal)
    blush = lambda c='#F8B4AC', w=3: (rect(im, 17, 27, w, 2, c), rect(im, 32 - 1 - w, 27, w, 2, c))
    flip = lambda rows: [r[::-1] for r in rows]
    eyes = lambda rows, y=7: (f(2, y, rows, EYE), f(10, y, flip(rows), EYE))
    if name in ('calm', 'talk', 'blink'):
        eyes(OPEN if name != 'blink' else ['....', '....', 'k..k', '.kk.']); blush()
        f(6, 12, ['.kk.'] if False else ['m..m', '.mm.'], {'m': '#C9605F'}) if name != 'talk' else f(6, 12, ['mmmm', 'mrrm', '.mm.'], {'m': '#B24A50', 'r': '#F0848A'})
    elif name == 'happy':
        eyes(['.kk.', 'k..k', 'k..k']); blush('#F79C9C')
        f(5, 11, ['mmmmmm', 'mwwwwm', '.mrrm.', '..mm..'], {'m': '#B24A50', 'r': '#F0848A', 'w': '#FFFFFF'})
    elif name == 'surprised':
        f(2, 6, ['.ll.'], EYE); f(10, 6, ['.ll.'], EYE)
        eyes(['kkkk', 'kwwk', 'wggw', 'wGgw', '.ww.'], 7); blush('#FAC6BE', 2)
        f(7, 12, ['mm', 'rr', 'mm'], {'m': '#B24A50', 'r': '#8A3038'})
    elif name == 'offended':
        f(2, 6, ['ll..', '..ll'], EYE); f(10, 6, ['..ll', 'll..'], EYE)
        eyes(['kkkk', 'wggk', '.ww.'], 8); blush('#F29A90')
        f(6, 13, ['.mm.', 'm..m'], {'m': '#C9605F'})
    elif name == 'sleepy':
        eyes(['k..k', '.kk.'], 9); blush(); f(7, 12, ['mm', 'mm'], {'m': '#C9605F'})
    elif name == 'fierce':
        f(2, 6, ['ll..', '.lll'], EYE); f(10, 6, ['..ll', 'lll.'], EYE)
        eyes(['kkkk', 'kGwk', '.GG.'], 8); blush()
        f(6, 12, ['m...', '.mmm'], {'m': '#B24A50'})
    elif name == 'smirk':                                      # хитрый прищур, бровь домиком, улыбка на один бок
        f(1, 5, ['.lll', 'l...'], EYE); f(10, 6, ['.lll', 'l...'], EYE)
        eyes(['kkkk', 'kGwk', '.gg.'], 8); blush('#F79C9C')
        f(6, 11, ['.....m', '....mm', 'mmmm..'], {'m': '#B24A50'})
    if GLASSES:
        for x in (1, 9):
            for i in range(6): px(im, 16 + x + i, 16 + 6, '#5C6BA8'); px(im, 16 + x + i, 16 + 11, '#5C6BA8')
            for i in range(6): px(im, 16 + x, 16 + 6 + i, '#5C6BA8'); px(im, 16 + x + 5, 16 + 6 + i, '#5C6BA8')
        rect(im, 16 + 7, 16 + 8, 2, 1, '#5C6BA8')
    return im

# Внешности: порядок и имена как в NannyStyle.java. Развёртка 128 x 128, детали причёсок и катана — справа и снизу.
STYLES = {
    'classic': dict(),
    'sunny': dict(HAIR=['#F3CE74', '#EFC566', '#F7D786'], HD='#D9A948', HL='#FFEBB0', DRESS=['#F9B9CC', '#F6AFC4', '#FBC4D4'], DD='#E592AC', PINK='#F487AC', eye=('#4F86C6', '#7FB0E3')),
    'sakura': dict(HAIR=['#2B2734', '#302B3B', '#262230'], HD='#1B1823', HL='#5A5270', DRESS=['#B5384F', '#AE3149', '#BE4259'], DD='#8C2439', APRON='#F6E7D2', AP2='#E2CBAC', PINK='#F2B544', PINK2='#C98A22', PINKL='#FBDB98', APRON_ON=False, eye=('#8E3B52', '#C2617A')),
    'ginger': dict(HAIR=['#D9743A', '#D36C33', '#E07F45'], HD='#B3541F', HL='#F5A56C', DRESS=['#7DB77F', '#75B078', '#86BF88'], DD='#5B955F', PINK='#F6C453', PINK2='#D79B25', PINKL='#FBE1A0', eye=('#4E8E57', '#7DBB82')),
    'chestnut': dict(HAIR=['#8E4A33', '#87442E', '#97523A'], HD='#6C3221', HL='#C07A5C', DRESS=['#BFA3E6', '#B89BE1', '#C7ADEA'], DD='#9A7CC9', PINK='#8FD3C8', PINK2='#5FAEA2', PINKL='#C6ECE6', GLASSES=True, eye=('#7A5130', '#A97B4F')),
    'maid': dict(HAIR=['#F4A6C6', '#F09CBE', '#F7B2CE'], HD='#D97BA2', HL='#FFD6E6', DRESS=['#3F3D52', '#3A384C', '#454359'], DD='#2B2A3A', PINK='#F487AC', eye=('#8A55B8', '#B98AE0')),
    'scholar': dict(HAIR=['#C9CEDC', '#C2C8D7', '#D1D6E2'], HD='#A1A8BC', HL='#F2F4FA', DRESS=['#4F68A8', '#4962A2', '#5670B0'], DD='#374D87', PINK='#E9C46A', PINK2='#C39B3A', PINKL='#F6E2AE', eye=('#4A6FA5', '#7C9FCC')),
    'keter': dict(HAIR=['#F4F3FA', '#ECEBF5', '#FFFFFF'], HD='#CFCDE3', HL='#FFFFFF', DRESS=['#FBF6EA', '#F6F0E1', '#FFFBF2'], DD='#DCC98F', APRON='#FFFDF6', AP2='#EAD9A2', PINK='#E8C766', PINK2='#C79E37', PINKL='#F8E7AE', eye=('#D9A93A', '#F4D57C')),
    'moon': dict(HAIR=['#B9A3E8', '#B29BE3', '#C2ADEC'], HD='#9079C9', HL='#E2D6FB', DRESS=['#38406F', '#333B68', '#3E4678'], DD='#262C52', PINK='#C9B8F5', PINK2='#9A86D6', PINKL='#E9E0FF', APRON_ON=False, eye=('#6C62C4', '#A096EA')),
    'honey': dict(SKIN='#B97A52', SKIN2='#A2663F', HAIR=['#33241F', '#3A2A24', '#2D1F1B'], HD='#201512', HL='#5C443B', DRESS=['#F7CE62', '#F4C757', '#F9D672'], DD='#DBA738', PINK='#F0784E', PINK2='#C9562F', PINKL='#F9B397', eye=('#6B4A2C', '#94693F')),
}
def nanny_extras(im):
    """Детали модели из NannyModel: места на развёртке те же."""
    U = lambda u, v, w, h, c: rect(im, u * 2, v * 2, w * 2, h * 2, c)
    def strands(u, v, w, h, tip=True):
        for i in range(w * 2):
            c = HAIR[(i * 5 + u) % 3]
            for j in range(h * 2):
                t = HD if i % 5 == 0 and j > 4 or tip and j > h * 2 - 3 else HL if j in (6, 7) and i % 5 else c
                px(im, u * 2 + i, v * 2 + j, t)
    strands(64, 0, 20, 13); strands(84, 0, 10, 14); strands(96, 0, 12, 6, False); strands(108, 0, 8, 13); strands(116, 0, 8, 11)
    for j in range(8, 22, 4): U(116, j // 2, 8, 1, HD)                       # переплетения косы
    U(116, 9, 8, 1, PINK); strands(64, 16, 28, 13); strands(92, 16, 16, 8, False)
    for i in range(90):                                                       # кудряшки
        x, y = rnd.randrange(32), rnd.randrange(16); px(im, 184 + x, 32 + y, HL if i % 2 else HD)
    U(64, 32, 56, 15, '#EBCB86')                                              # соломенная шляпа
    for x in range(112):
        for y in range(30):
            if (x + y * 2) % 5 == 0: px(im, 128 + x, 64 + y, '#D6B067')
    U(64, 48, 32, 11, '#EBCB86')
    for x in range(64):
        for y in range(22):
            if (x + y * 2) % 5 == 0: px(im, 128 + x, 96 + y, '#D6B067')
    U(64, 57, 32, 2, PINK); U(64, 57, 32, 1, PINK2)
    U(98, 48, 24, 4, '#FFFFFF')                                               # кружевная наколка
    for x in range(48): px(im, 196 + x, 96 + (x % 4 > 1), '#D9E1EE'); px(im, 196 + x, 100, PINKL)
    U(64, 64, 40, 13, PINK2); U(64, 74, 40, 1, PINK)                          # берет
    U(64, 80, 32, 13, PINK)                                                   # косынка
    for x in range(2, 64, 8):
        for y in range(2, 26, 8): U(64 + x // 2, 80 + y // 2, 1, 1, PINKL)
    U(98, 80, 24, 12, PINK); U(98, 80, 24, 1, PINKL)                          # ободок
    strands(0, 88, 24, 17)                                                    # волосы до пола
    for y0, h, w in ((108, 2, 22), (111, 9, 18)):                              # нимб: полупрозрачное золото
        im.paste((255, 226, 130, 175), (0, y0 * 2, w * 2, (y0 + h) * 2)); im.paste((255, 250, 214, 215), (0, y0 * 2, w * 2, y0 * 2 + 1))
    U(98, 94, 10, 7, '#F7B4CB'); U(100, 96, 1, 1, '#FFE28A'); U(103, 98, 1, 1, '#FFE28A')   # цветок
    # катана: клинок, рукоять, гарда
    U(0, 64, 40, 21, '#DCE6F5')
    for x in range(80):
        for y in range(42):
            if y % 5 == 4: px(im, x, 128 + y, '#9FB4D3')
            elif y % 5 == 0: px(im, x, 128 + y, '#FFFFFF')
    U(42, 64, 16, 8, '#4B2F45')
    for x in range(32):
        for y in range(16):
            if (x + y) % 6 < 2 or (x - y) % 6 < 1: px(im, 84 + x, 128 + y, PINK)
    U(42, 74, 14, 6, '#E9B949'); U(42, 74, 14, 1, '#FFE7A0')
    U(28, 88, 4, 31, '#6A4438')                                               # древко косы и копья с лентой
    for y in range(62):
        for x in range(8):
            if x % 4 == 0: px(im, 56 + x, 176 + y, '#85594A')
            if (y + x) % 14 < 3: px(im, 56 + x, 176 + y, PINK)
MOODS = ('calm', 'blink', 'talk', 'happy', 'surprised', 'offended', 'sleepy', 'fierce', 'smirk')
DEFAULTS = {k: globals()[k] for k in ('SKIN', 'SKIN2', 'HAIR', 'HD', 'HL', 'DRESS', 'DD', 'APRON', 'AP2', 'PINK', 'PINK2', 'PINKL', 'APRON_ON', 'GLASSES')}
for style, look in STYLES.items():
    globals().update(DEFAULTS); globals().update({k: v for k, v in look.items() if k != 'eye'})
    EYE['g'], EYE['G'] = look.get('eye', ('#5B9A63', '#7FBF83'))
    body = new(256); body.paste(nanny_base(), (0, 0)); nanny_extras(body)
    for m in MOODS:
        save(mood(body, m), f'entity/nanny/{style}/{m}')
globals().update(DEFAULTS)

# ---------- Мишка и ночник: 16 x 16 в 4 раза подробнее ----------
def fur(cols, w=64):
    im = new(w)
    for y in range(w):
        for x in range(w):
            px(im, x, y, cols[(x * 3 + y * 5 + rnd.randrange(3)) % len(cols)])
    return im
FUR = ['#C8935E', '#C28C57', '#CE9A66']
save(fur(FUR), 'block/teddy_fur')
save(fur(['#F3DDBD', '#EFD6B2', '#F6E3C7']), 'block/teddy_light')
im = fur(FUR)                                # лицо 6 x 5 -> 24 x 20 точек
sn = mask(64, 64, ellipse(6, 9, 18, 19))
for x, y in sn: px(im, x, y, '#F6E3C7')
for x in (5, 16):
    rect(im, x, 6, 3, 4, '#2F2420'); px(im, x, 6, '#FFFFFF')
rect(im, 10, 10, 4, 2, '#4A3229'); rect(im, 11, 12, 2, 1, '#4A3229'); art(im, 9, 13, ['#....#', '.####.'], {'#': '#4A3229'})
rect(im, 2, 11, 3, 2, '#EFA08C'); rect(im, 19, 11, 3, 2, '#EFA08C')
save(im, 'block/teddy_face')
im = new(64); rect(im, 0, 0, 64, 64, '#F487AC'); rect(im, 0, 0, 64, 2, '#FCC0D4'); rect(im, 0, 6, 64, 2, '#D9638D'); save(im, 'block/teddy_bow')
im = new(64)
for y in range(64):
    for x in range(64):
        px(im, x, y, mix('#FFF8D6', '#FFDF8E', min(1, math.hypot(x - 16, y - 14) / 26)))
for x in (10, 19):
    art(im, x, 13, ['#..#', '.##.'], {'#': '#A9762F'})
art(im, 15, 17, ['#..#', '.##.'], {'#': '#A9762F'}); rect(im, 7, 17, 3, 2, '#FFB48C'); rect(im, 23, 17, 3, 2, '#FFB48C')
save(im, 'block/night_light_glow')
im = new(64)
for y in range(64): rect(im, 0, y, 64, 1, mix('#B9A5E8', '#8F78CC', min(1, y / 16)))
for x in range(4, 64, 12): motif(im, 'stars', x + 2, 6, 1, {'#': '#FFF0A8'})
save(im, 'block/night_light_base')

# логотип мода
logo = new(32)
for n in ('base', 'panel', 'hearts'):
    l = Image.open(T / f'item/diaper_{n}.png').convert('RGBA')
    if n != 'panel':
        l = Image.merge('RGBA', [ch.point(lambda v, k=k: v * k // 255) for ch, k in zip(l.split(), (246, 164, 192, 255))])
    logo.alpha_composite(l)
bg = Image.new('RGBA', (32, 32), rgb('#DDF0FF')); bg.alpha_composite(logo)
bg.resize((256, 256), Image.NEAREST).save('src/main/resources/logo.png')
