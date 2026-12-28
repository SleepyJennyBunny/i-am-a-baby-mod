"""Шкурка живого мишки 64 x 64. Кубики те же, что в client/TeddyRenderer. Запуск из iamababymod: python tools/gen_teddy.py"""
import pathlib, random
from PIL import Image
OUT = pathlib.Path('src/main/resources/assets/iamababymod/textures/entity/living_teddy.png')
im = Image.new('RGBA', (64, 64)); rng = random.Random(20)
rgb = lambda h: tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))
mix = lambda a, b, k: tuple(round(p + (q - p) * k) for p, q in zip(a, b))
FUR, LIGHT, PINK, BLUE, WHITE = map(rgb, ('#C99A72', '#FFE9C9', '#F7A8C4', '#8CC4F0', '#FFFFFF'))

def faces(u, v, w, h, d):
    """Стороны кубика на развёртке; front — та, что смотрит вперёд."""
    return {'up': (u + d, v, w, d), 'down': (u + d + w, v, w, d), 'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h), 'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}
def box(u, v, w, h, d, paint, noise=.1):
    for name, (x0, y0, fw, fh) in faces(u, v, w, h, d).items():
        for x in range(fw):
            for y in range(fh):
                c = paint(name, x, y, fw, fh)
                c = mix(c, WHITE if rng.random() < .5 else (90, 60, 50), rng.random() * noise)
                if name in ('front', 'back', 'left', 'right') and y == fh - 1: c = mix(c, (90, 60, 60), .12)
                im.putpixel((x0 + x, y0 + y), (*c, 255))
def dots(u, v, w, h, d, face, pts, c):
    x0, y0, *_ = faces(u, v, w, h, d)[face]
    for x, y in pts: im.putpixel((x0 + x, y0 + y), (*rgb(c), 255))
plain = lambda c: lambda *a: c

box(0, 0, 10, 8, 8, plain(FUR))
F = (0, 0, 10, 8, 8, 'front')
dots(*F, [(2, 3), (2, 4), (7, 3), (7, 4)], '#2E2230'); dots(*F, [(2, 3), (7, 3)], '#FFFFFF'); dots(*F, [(3, 4), (3, 3), (6, 4), (6, 3)], '#2E2230')
dots(*F, [(1, 5), (8, 5), (0, 5), (9, 5)], '#F59AB5')
box(36, 0, 4, 3, 1, plain(LIGHT), .05); dots(36, 0, 4, 3, 1, 'front', [(1, 0), (2, 0)], '#4A3040'); dots(36, 0, 4, 3, 1, 'front', [(1, 2), (2, 2)], '#D98C8C')
for u in (36, 46):
    box(u, 4, 3, 3, 2, plain(FUR)); dots(u, 4, 3, 3, 2, 'front', [(1, 1), (1, 2)], '#F7B6CC')
box(36, 10, 6, 2, 1, plain(BLUE), .05); dots(36, 10, 6, 2, 1, 'front', [(0, 0), (0, 1), (1, 0), (4, 0), (5, 0), (5, 1)], '#5B8FC4'); dots(36, 10, 6, 2, 1, 'front', [(2, 0), (3, 0), (2, 1), (3, 1)], '#D9F0FF')
box(0, 18, 7, 7, 5, lambda f, x, y, w, h: LIGHT if f == 'front' and 1 <= x <= 5 and 1 <= y <= 5 else FUR)
dots(0, 18, 7, 7, 5, 'front', [(2, 2), (4, 2), (2, 3), (3, 3), (4, 3), (3, 4)], '#F58FB2')      # сердечко из ткани
box(24, 18, 2, 2, 1, plain(LIGHT), .05)
for u in (24, 36): box(u, 22, 3, 6, 3, lambda f, x, y, w, h: LIGHT if f == 'down' else FUR)
for u in (0, 14):
    box(u, 54, 3, 4, 4, lambda f, x, y, w, h: LIGHT if f == 'down' or f == 'front' and y > 1 else FUR)
    dots(u, 54, 3, 4, 4, 'front', [(1, 3)], '#F58FB2')
stripes = lambda f, x, y, w, h: (PINK if (y // 1) % 4 < 2 else WHITE) if f not in ('up', 'down') else PINK
box(0, 32, 7, 2, 7, plain(WHITE), .04); box(28, 32, 5, 3, 5, stripes, .05); box(48, 32, 3, 4, 3, stripes, .05); box(48, 40, 3, 3, 3, plain(BLUE), .15)
pillow = lambda f, x, y, w, h: rgb('#E2F1FF') if (x + y) % 4 else rgb('#BFE0FA')
box(0, 42, 8, 8, 3, lambda f, x, y, w, h: WHITE if f in ('front', 'back') and (x in (0, w - 1) or y in (0, h - 1)) else pillow(f, x, y, w, h), .03)
box(22, 42, 6, 6, 4, pillow, .03)
for f in ('front', 'back'): dots(22, 42, 6, 6, 4, f, [(1, 1), (3, 1), (1, 2), (2, 2), (3, 2), (2, 3)], '#F58FB2')
im.save(OUT); print('мишка одет')
