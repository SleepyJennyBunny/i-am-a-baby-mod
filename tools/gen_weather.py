"""Картинки к версии 2.1.0: резиновые сапожки, лужи, воздушные змеи. Запуск из iamababymod: python tools/gen_weather.py"""
from gen_clothes import *

# ---------- Сапожки: цветное голенище, белый отворот и подошва ----------
size = (64 * K, 32 * K)
base, panel = new(*size), new(*size)
cloth(base, 0, 0, 16, 10, 1); cloth(base, 18, 0, 12, 4, 1)
box(panel, 0, 10, 16, 6, '#FFFFFF'); box(panel, 0, 15.1, 16, 0.4, '#DDE3EE')
box(panel, 18, 10, 22, 7, '#F3EDF7'); box(panel, 18, 16.3, 20, 0.4, '#D9CFE4')
for x in (2, 6, 10, 14): box(panel, x - 0.25, 4.4, 0.5, 0.25, '#FFFFFF')
box(panel, 21, 0.4, 0.8, 0.5, '#FFFFFF'); box(panel, 19, 2.3, 0.6, 0.5, '#FFFFFF')      # блики на резине
save(base, 'entity/rubber_boots/base'); save(panel, 'entity/rubber_boots/panel')
looks('rubber_boots', size, [(2, 6.6), (10, 6.6), (14, 6.6)], [(6, 6.4)], U(3.4), [(10, 13), (22, 13)], (22, 13), 9)

boot = lambda x: R2((x, 7, x + 9, 25, 2), (x - 3, 18, x + 9, 27, 3))
base, panel = new(32), new(32)
for x0 in (5, 18):
    m = boot(x0)
    for x, y in m: grey(base, x, y, 1 - 0.006 * y - (0.06 if x > x0 + 6 else 0))
    for p in edge(m): px(base, *p, '#A2A2AC')
    for x, y in m:
        if y >= 25: px(panel, x, y, '#FFFFFF' if y == 25 else '#D9CFE4')
        if 7 <= y <= 9: px(panel, x, y, '#FFFFFF' if y < 9 else '#DDE3EE')
    px(panel, x0 - 1, 20, '#FFFFFF'); px(panel, x0 + 1, 11, '#FFFFFF'); px(panel, x0 + 1, 12, '#FFFFFF')
save(base, 'item/rubber_boots_base'); save(panel, 'item/rubber_boots_panel')

# ---------- Лужи: мягкая капля, светлый край, облачко в отражении ----------
rng = random.Random(21)
for n, r in enumerate((9.5, 12.5, 15.5)):
    im = new(32); lumps = [rng.random() * math.tau for _ in range(3)]
    for x in range(32):
        for y in range(32):
            dx, dy = x - 15.5, y - 15.5; a = math.atan2(dy, dx)
            d = math.hypot(dx, dy) / (r * (0.9 + 0.06 * math.sin(2 * a + lumps[0]) + 0.05 * math.sin(3 * a + lumps[1])))
            if d < 1:
                c = mix('#8CC9F2', '#5FA3DD', max(0, 1 - d * 1.2)); al = 150
                if d > 0.86: c, al = '#D8F0FF', 190
                elif math.hypot((dx + r * .25) / 1.7, dy + r * .3) < r * .2 or math.hypot((dx + r * .05) / 1.4, dy + r * .38) < r * .16: c, al = '#EAF7FF', 175
                im.putpixel((x, y), rgb(c)[:3] + (al,))
    save(im, f'block/puddle_{n}')

# ---------- Воздушные змеи ----------
KITE = {'bunny': ('#FFC2D6', '#F78FB0'), 'whale': ('#BFE3FB', '#7DBCEB'), 'dino': ('#C4F0DA', '#83D3AE'), 'octopus': ('#E0CDF9', '#B798EA')}
def kite(h, n, face_n):
    a, c = KITE[h]; im = new(n); s_ = n / 100
    shape = mask(n, n, lambda d, s: d.polygon([(50 * s_ * s, 1), (94 * s_ * s, 38 * s_ * s), (50 * s_ * s, 98 * s_ * s), (6 * s_ * s, 38 * s_ * s)], fill=255))
    for x, y in shape:
        left, up = x < n / 2, y < n * .38
        px(im, x, y, a if left == up else c)
        if abs(x - (n - 1) / 2) < 0.8 or abs(y - n * .38) < 0.6: px(im, x, y, '#FFFFFF')
    for p in edge(shape): px(im, *p, '#FFFFFF' if n > 40 else mix(c, '#5E4A78', .4))
    if n > 40:
        for x, y in ((50, 82), (28, 26), (72, 26)): motif(im, SMALL(h), x * s_, y * s_, 1, {'#': '#FFFFFF', 'd': '#FFFFFF'})
    paste(im, head(h, face_n), 50 * s_, 45 * s_)
    return im
for h in KITE:
    save(kite(h, 64, 30), f'entity/kite/{h}')
    im = new(32); im.alpha_composite(kite(h, 24, 13), (8, 0))
    for i, (x, y) in enumerate(((18, 24), (15, 25), (12, 24), (10, 25), (8, 27), (6, 28))): px(im, x, y, '#FFFFFF'); px(im, x - 1, y, '#C9BFD6')
    rect(im, 2, 26, 6, 4, KITE[h][1]); rect(im, 1, 25, 8, 1, '#FFE08A'); rect(im, 1, 30, 8, 1, '#E8B84A')          # катушка
    for x, y in ((15, 26), (15, 24), (10, 26), (10, 24)): px(im, x, y, '#F7A8C4')
    save(im, f'item/kite_{h}')
im = new(16)
art(im, 1, 4, ['##........##', '####....####', '#####..#####', '############', '############', '#####..#####', '####....####', '##........##'], {'#': '#FFFFFF'})
rect(im, 6, 7, 2, 2, '#E6DDEE')
save(im, 'entity/kite/bow')
