"""Версия 3.5.0: свет для серафимов и длани, скины братиков и сестричек. Запуск из iamababymod: python tools/gen_battle.py (перерисует и всё из gen_tv.py)"""
import random
from gen_tv import *
from gen_dreams2 import sides, cube

def tile(name, base, spots, seed):
    im = Image.new('RGBA', (16, 16), G.rgb(base)); r = random.Random(seed)
    for c, n in spots:
        for _ in range(n): G.px(im, r.randrange(16), r.randrange(16), c)
    G.save(im, 'entity/heaven/' + name)
tile('light', '#FFFFFF', [], 1)
tile('skin', '#FFEBD6', [('#FFE3C8', 40), ('#FFF4E6', 40)], 2)
tile('gold', '#FFD873', [('#FFE9A3', 40), ('#F0BC4A', 24)], 3)
im = Image.new('RGBA', (16, 16), G.rgb('#FFFFFF'))
for x in (2, 3, 9, 10):                                                            # складки рукава
    for y in range(16): G.px(im, x, y, '#E6ECFA' if x % 7 == 2 else '#F2F5FD')
G.save(im, 'entity/heaven/sleeve')

def sibling(n, hair, shade, skin, eye, top, trim, legs, shoes, long, mark):
    """Скин 64x64 с тонкими руками: шапка-слой это объёмная причёска."""
    im = G.new(64); blush = G.mix(skin, '#FF8FA0', .45); dark = G.mix(skin, '#B8705A', .22)
    def head(f, x, y, w, h):
        if f == 'down': return skin
        if f == 'up': return shade if (x + y) % 5 == 0 else hair
        if f == 'front': return hair if y < 2 or y == 2 and x in (0, 1, 6, 7) or x in (0, 7) and y < 4 else skin
        if f == 'back': return shade if (x * 2 + y) % 7 == 0 else hair
        front = x if f == 'left' else w - 1 - x                                    # расстояние от лица
        return hair if y < 3 or front > 1 and (y < 6 or long) else skin
    cube(im, 0, 0, 8, 8, 8, head)
    X, Y = 8, 8
    for x in (1, 5): G.px(im, X + x, Y + 4, '#FFFFFF' if x == 1 else eye); G.px(im, X + x + 1, Y + 4, eye if x == 1 else '#FFFFFF')
    for x in (1, 2, 5, 6): G.px(im, X + x, Y + 3, G.mix(skin, shade, .7))
    G.px(im, X, Y + 5, blush); G.px(im, X + 7, Y + 5, blush); G.px(im, X + 1, Y + 5, blush); G.px(im, X + 6, Y + 5, blush)
    for x in (3, 4): G.px(im, X + x, Y + 6, G.mix(skin, '#A8434A', .45))
    G.px(im, X + 3, Y + 5, dark)
    if mark == 'freckles': G.px(im, X + 2, Y + 5, dark); G.px(im, X + 5, Y + 5, dark)
    def hat(f, x, y, w, h):
        if f == 'up': return hair if (x + y) % 3 else shade
        if f == 'front': return hair if y == 0 or y == 1 and x not in (3, 4) else (hair if long and x in (0, 7) else None)
        if f == 'down': return None
        if f == 'back': return (shade if x % 3 == 0 else hair) if y < (8 if long else 5) else None
        front = x if f == 'left' else w - 1 - x
        return hair if y < 2 or front > 2 and y < (8 if long else 4) else None
    def soft(u, v, w, h, d, paint):
        for name, (x0, y0, fw, fh) in sides(u, v, w, h, d).items():
            for x in range(fw):
                for y in range(fh):
                    c = paint(name, x, y, fw, fh)
                    if c is not None: G.px(im, x0 + x, y0 + y, c)
    soft(32, 0, 8, 8, 8, hat)
    knit = lambda x, y: G.mix(top, '#FFFFFF', .14) if (x + y) % 2 else top
    def body(f, x, y, w, h):
        if f in ('up', 'down'): return trim
        if y == 0 and f == 'front' and x in (3, 4): return skin
        if y in (0, h - 1): return trim
        if y in (4, 6) and mark != 'heart': return trim if (x + y // 2) % 2 else knit(x, y)
        return knit(x, y)
    cube(im, 16, 16, 8, 12, 4, body)
    if mark == 'heart': G.art(im, 21, 23, ['##.##', '#####', '.###.', '..#..'], {'#': trim})
    if long: soft(16, 32, 8, 12, 4, lambda f, x, y, w, h: (shade if x % 3 == 0 else hair) if f == 'back' and y < 5 and 0 < x < 7 else None)
    arm = lambda f, x, y, w, h: skin if f == 'down' or f != 'up' and y > 9 else trim if y == 9 and f != 'up' else knit(x, y)
    leg = lambda f, x, y, w, h: shoes if f == 'down' or f != 'up' and y > 8 else G.mix(legs, '#000000', .1) if (x + y) % 5 == 0 else legs
    cube(im, 40, 16, 3, 12, 4, arm); cube(im, 32, 48, 3, 12, 4, arm); cube(im, 0, 16, 4, 12, 4, leg); cube(im, 16, 48, 4, 12, 4, leg)
    G.save(im, f'entity/sibling/{n}')
sibling(0, '#E8B45A', '#CC9440', '#FFDCC2', '#4A7FD0', '#E4574F', '#FFF1DE', '#4C5F8C', '#7A4A33', False, 'heart')      # Миша
sibling(1, '#6B4430', '#53321F', '#F6CDAE', '#5B8F4E', '#F7C948', '#FFFFFF', '#5A7D9A', '#F4F4F8', False, 'freckles')  # Саша
sibling(2, '#B5523A', '#94402C', '#FFE0CC', '#3F9A7E', '#FF9CC2', '#FFFFFF', '#8C79C9', '#FF7FB0', True, 'heart')      # Аня
sibling(3, '#F2F0E6', '#D8D4C4', '#FFE2CF', '#8A6BD0', '#7FB8F0', '#FFFFFF', '#E8DCC4', '#9C7B5C', False, 'stripes')   # Гаврюша
sibling(4, '#2F2A3A', '#211D2A', '#E2B08C', '#6A4A34', '#6CC59A', '#FFF4D6', '#6E6A78', '#3C3A48', False, 'freckles')  # Рафа
