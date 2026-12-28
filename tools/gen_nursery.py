"""Детская: стёганая ткань четырёх расцветок, манка, присыпка, крем и значок крема. Запуск из iamababymod: python tools/gen_nursery.py"""
from gen_clothes import *

# ---------- Стёганая ткань 32 x 32: ромбики со строчкой и сердечками ----------
for name, a, c in (('pink', '#FFD3E2', '#F58FB2'), ('blue', '#CBE8FC', '#74B2EC'), ('mint', '#CDF3DF', '#7CCB9A'), ('lilac', '#E4D6FA', '#A98BDD')):
    im = new(32)
    for x in range(32):
        for y in range(32):
            p, q = (x + y) % 16, (x - y) % 16
            puff = min(p, 16 - p, q, 16 - q) / 8                            # к строчке темнее, в середине ромбика светлее
            px(im, x, y, mix(mix(a, c, 0.32), mix(a, '#FFFFFF', 0.45), min(1, puff * 1.7)))
            if p == 0 and x % 2 == 0 or q == 0 and x % 2: px(im, x, y, '#FFFFFF')
    for x, y in ((8, 0), (24, 0), (0, 8), (16, 8), (8, 16), (24, 16), (0, 24), (16, 24)):
        for dx, dy in ((-1, -1), (1, -1), (-1, 0), (0, 0), (1, 0), (0, 1)): px(im, (x + dx) % 32, (y + dy) % 32, c)
    save(im, f'block/quilt_{name}')

# ---------- Манка ----------
im = new(32)
bowl = mask(32, 32, lambda d, s: (d.pieslice((3*s, 4*s, 29*s, 30*s), 0, 180, fill=255), d.rectangle((11*s, 28*s, 21*s, 30.5*s), fill=255)))
for x, y in bowl: px(im, x, y, mix('#BFE3FB', '#74B2EC', (x + y - 20) / 34))
for p in edge(bowl): px(im, *p, '#4F86BC')
top = mask(32, 32, ellipse(3, 11, 29, 21))
for x, y in top: px(im, x, y, mix('#FFFDF4', '#F6E6C4', (y - 11) / 10))
for p in edge(top): px(im, *p, '#8CC4EE')
for x, y, w in ((8, 15, 3), (20, 14, 3), (13, 18, 2), (23, 17, 2)):          # комочки
    rect(im, x, y, w, 2, '#FFFFFF'); rect(im, x, y + 2, w, 1, '#E5CF9F')
rect(im, 14, 14, 4, 3, '#FFD75E'); rect(im, 14, 14, 2, 1, '#FFF0A8')        # кусочек масла
for i in range(9): rect(im, 22 + i // 2, 12 - i, 2, 1, '#B9C4D6')
rect(im, 25, 1, 5, 4, '#DDE5F0'); rect(im, 26, 2, 2, 2, '#FFFFFF')
art(im, 13, 23, ['.##.##.', '#######', '.#####.', '..###..', '...#...'], {'#': '#FFFFFF'})
save(im, 'item/semolina')

# ---------- Присыпка ----------
im = new(32)
jar = mask(32, 32, lambda d, s: d.rounded_rectangle((8*s, 10*s, 24*s, 31*s), 3*s, fill=255))
for x, y in jar: px(im, x, y, mix('#FFFFFF', '#D9E6F7', max(0, x - 13) / 11))
rect(im, 8, 14, 16, 2, '#FFB3CE'); rect(im, 8, 27, 16, 2, '#A9DBFA')
for p in edge(jar): px(im, *p, '#8FA9C8')
cap = mask(32, 32, lambda d, s: d.rounded_rectangle((9*s, 5*s, 23*s, 11*s), 2*s, fill=255))
for x, y in cap: px(im, x, y, mix('#FFC4D9', '#F2799F', (x - 9) / 15))
for p in edge(cap): px(im, *p, '#C4527B')
for x in (12, 15, 18): px(im, x, 7, '#A93E66'); px(im, x + 1, 9, '#A93E66')
paste(im, head('bunny', 11), 16, 21)
for x, y in ((6, 4), (4, 7), (26, 3), (28, 6), (13, 2), (20, 1), (8, 1), (25, 8)): rect(im, x, y, 2 if x % 3 == 0 else 1, 1, '#FFFFFF')
save(im, 'item/baby_powder')

# ---------- Крем: приоткрытая баночка ----------
im = new(32)
pot = mask(32, 32, lambda d, s: d.rounded_rectangle((4*s, 16*s, 28*s, 30*s), 4*s, fill=255))
for x, y in pot: px(im, x, y, mix('#D9F0FF', '#7DB9EC', (x + y - 20) / 36))
for p in edge(pot): px(im, *p, '#4F86BC')
swirl = mask(32, 32, lambda d, s: (d.ellipse((6*s, 11*s, 26*s, 20*s), fill=255), d.ellipse((10*s, 7*s, 22*s, 15*s), fill=255), d.polygon([(13*s, 9*s), (19*s, 9*s), (18*s, 3*s)], fill=255)))
for x, y in swirl: px(im, x, y, mix('#FFFFFF', '#F3E3EC', (y - 3) / 17))
for p in edge(swirl): px(im, *p, '#CDB4C4')
rect(im, 10, 14, 11, 1, '#E3CFDA'); rect(im, 13, 10, 7, 1, '#E3CFDA')
art(im, 11, 21, ['.##...##.', '####.####', '#########', '.#######.', '..#####..', '...###...', '....#....'], {'#': '#FF8FB5'})
rect(im, 6, 19, 1, 6, '#FFFFFF')
save(im, 'item/cheek_cream')
im = new(16)
rect(im, 0, 0, 16, 16, '#FFFFFF')
save(im, 'entity/cheek_cream')

icon('creamy', ellipse(3, 3, 33, 33), '#FFE3D0', '#FFC7A8', '#B9765A', (10, 13, ['.#.', '#.#'], {'#': '#5A3A33'}), (23, 13, ['.#.', '#.#'], {'#': '#5A3A33'}), (14, 23, ['#......#', '.######.'], {'#': '#B0505A'}),
     (6, 19, ['.####.', '######', '.####.'], {'#': '#FFFFFF'}), (24, 19, ['.####.', '######', '.####.'], {'#': '#FFFFFF'}), (16, 17, ['####', '.##.'], {'#': '#FFFFFF'}))

# ---------- Качалка: ткань снаружи и плюш внутри, шесть видов ----------
import random
for name, cloth, plush, mark in (('midnight', '#2B2A30', '#A98058', '#C79C6E'), ('bunny', '#F7A8C4', '#FFE9F1', '#F58FB2'), ('bear', '#86BDEB', '#E6F4FF', '#74B2EC'),
                                 ('dino', '#83CFA2', '#EAFBF0', '#7CCB9A'), ('kitty', '#B49AE2', '#F3EBFF', '#A98BDD'), ('cloud', '#F4F1EA', '#FFF3CF', '#F2C75C')):
    rng = random.Random(name); im = new(32)
    for x in range(32):
        for y in range(32): px(im, x, y, mix(cloth, '#FFFFFF' if (x + y) % 4 < 2 else '#000000', .035 + rng.random() * .03))      # саржа
    save(im, f'block/rocker_cloth_{name}')
    im = new(32)
    for x in range(32):
        for y in range(32): px(im, x, y, mix(plush, '#FFFFFF' if rng.random() < .5 else mark, rng.random() * (.16 if name == 'midnight' else .1)))    # ворс
    if name != 'midnight':
        for i, (x, y) in enumerate(((3, 3), (19, 3), (11, 11), (27, 11), (3, 19), (19, 19), (11, 27), (27, 27))):
            art(im, x, y, ['##', '##'] if i % 2 else ['.#.', '###', '.#.'], {'#': mark})
    save(im, f'block/rocker_plush_{name}')
# ---------- Книжки в руках няни (развёртка ванильной книги 64 x 32) и значок альбома ----------
for name, cover, dark in (('nanny_book', '#8CC4F0', '#5B8FC4'), ('nanny_album', '#F48FB4', '#C75C86')):
    im = new(64, 32)
    rect(im, 0, 0, 32, 10, cover); rect(im, 12, 0, 4, 10, dark)                 # крышки и корешок
    for x in (0, 16): rect(im, x, 0, 12, 1, dark); rect(im, x, 9, 12, 1, dark)
    for x in (1, 7, 17, 23): art(im, x, 3, ['#.#', '###', '.#.'], {'#': '#FFFFFF'})
    rect(im, 0, 10, 24, 9, '#FFF8EE'); rect(im, 24, 10, 20, 8, '#FFFFFF')
    for x in (1, 13): rect(im, x, 10, 10, 1, '#E6D8C8')
    for x in ((7, 19, 25, 31, 36) if name == 'nanny_book' else ()):            # строчки
        for y in (12, 14, 16): rect(im, x, y, 3, 1, '#A99AB0')
    for x, c in (zip((7, 19, 25, 31, 36), ('#A9DBFA', '#FFD75E', '#A6E6C6', '#FFB3CE', '#CDB2F5')) if name == 'nanny_album' else ()):   # снимки
        rect(im, x, 12, 3, 3, c); rect(im, x, 16, 3, 1, '#C9B9C4')
    save(im, f'entity/{name}')
im = new(32)
book = mask(32, 32, lambda d, s: d.rounded_rectangle((5*s, 3*s, 28*s, 30*s), 3*s, fill=255))
for x, y in book: px(im, x, y, mix('#FFB9D0', '#EE7FA6', (x + y - 8) / 50))
rect(im, 5, 5, 4, 23, '#D9628F'); rect(im, 26, 6, 2, 21, '#FFF8EE')
for p in edge(book): px(im, *p, '#A93E66')
rect(im, 11, 8, 13, 14, '#FFFFFF'); rect(im, 12, 9, 11, 10, '#BFE6FF')
paste(im, head('bunny', 9), 17, 14)
art(im, 15, 23, ['#.#', '###', '.#.'], {'#': '#FFFFFF'}); art(im, 20, 23, ['#.#', '###', '.#.'], {'#': '#FFF0A8'})
rect(im, 9, 7, 5, 2, '#A9DBFA'); rect(im, 21, 7, 5, 2, '#FFE28A')
save(im, 'item/album')

# ---------- Мелки в коробочке ----------
im = new(32)
for i, (c, h) in enumerate((('#E8503A', 5), ('#F59A3A', 2), ('#FFD75E', 4), ('#7CCB6A', 1), ('#5AA9F0', 3), ('#A77BE0', 5))):
    x = 4 + i * 4
    rect(im, x, h + 3, 4, 14, c); rect(im, x + 1, h, 2, 3, c); rect(im, x, h + 3, 1, 14, mix(c, '#FFFFFF', .45)); rect(im, x + 3, h + 3, 1, 14, mix(c, '#000000', .25))
    rect(im, x, h + 6, 4, 1, mix(c, '#000000', .35)); px(im, x + 1, h, mix(c, '#FFFFFF', .5))
box = mask(32, 32, lambda d, s: d.rounded_rectangle((2*s, 14*s, 30*s, 31*s), 2*s, fill=255))
for x, y in box: px(im, x, y, mix('#FFC4D9', '#F07FA8', (x + y - 16) / 45))
for p in edge(box): px(im, *p, '#B9507C')
rect(im, 3, 16, 26, 2, '#A9DBFA'); rect(im, 3, 28, 26, 1, '#A9DBFA')
paste(im, head('bunny', 11), 16, 22)
for x in (6, 24): art(im, x, 21, ['#.#', '###', '.#.'], {'#': '#FFFFFF'})
save(im, 'item/crayons')

# ---------- Левый носок Вселенной: ночное небо, полоски и заплатка ----------
im = new(32)
sock = mask(32, 32, lambda d, s: (d.rounded_rectangle((11*s, 2*s, 23*s, 24*s), 2*s, fill=255), d.ellipse((3*s, 17*s, 23*s, 30*s), fill=255)))
rng2 = __import__('random').Random(42)
for x, y in sock: px(im, x, y, mix(mix('#6A4FC4', '#2C2A6E', y / 30), '#E07AC8', max(0, .55 - abs(x + y - 30) / 14)))
for x, y in sock:
    if rng2.random() < .07: px(im, x, y, '#FFFFFF' if rng2.random() < .6 else '#FFE28A')
for y in (3, 4, 7): 
    for x in range(11, 23): px(im, x, y, '#FFFFFF' if y != 4 else '#F7A8C4')
for x, y in sock:
    if x < 8 or (x > 17 and y > 21): px(im, x, y, mix('#F7A8C4', '#D9628F', (y - 15) / 16))
for p in edge(sock): px(im, *p, '#1D1A48')
art(im, 13, 11, ['...#...', '..###..', '#######', '.#####.', '..###..', '.##.##.'], {'#': '#FFD75E'})
art(im, 9, 21, ['.##.', '#..#', '#..#', '.##.'], {'#': '#BFE6FF'}); rect(im, 7, 23, 8, 1, '#FFE28A')
for x, y in ((3, 5), (27, 9), (26, 26), (6, 11)): art(im, x - 1, y - 1, ['.#.', '###', '.#.'], {'#': '#FFF0A8'})
save(im, 'item/universe_sock')

# ---------- Записка мишки ----------
im = new(32)
rect(im, 0, 0, 32, 32, '#FFF8EA')
for y in (6, 11, 16): rect(im, 4, y, 24, 1, '#CFE4F6')
for x, w in ((4, 6), (11, 4), (16, 8)): rect(im, x, 4, w, 2, '#8A6A5A')
for x, w in ((4, 3), (8, 8), (18, 5)): rect(im, x, 9, w, 2, '#8A6A5A')
for x, w in ((4, 8), (13, 5)): rect(im, x, 14, w, 2, '#8A6A5A')
art(im, 18, 19, ['..##.##..', '..##.##..', '##.....##', '##.###.##', '..#####..', '..#####..', '...###...'], {'#': '#C98A5E'})
art(im, 5, 21, ['.##.##.', '#######', '#######', '.#####.', '..###..', '...#...'], {'#': '#F58FB2'})
save(im, 'block/teddy_note')
print('детская готова')
