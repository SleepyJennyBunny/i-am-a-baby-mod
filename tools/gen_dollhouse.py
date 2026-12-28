"""Версия 2.4.0: кукольный домик и бумажные куколки. Запуск из iamababymod: python tools/gen_dollhouse.py (перерисует и всё из gen_errands.py)
Картинка домика 160x208: чердак, четыре комнаты. Те же точки знает block/DollhouseBlock (комнаты, места) и client/DollArt."""
from gen_errands import *
from PIL import Image, ImageDraw
W, H = 160, 208
R = lambda im, x, y, w, h, c: G.rect(im, x, y, w, h, c)
def P(im, pts_, c, line=None): ImageDraw.Draw(im).polygon(pts_, fill=G.rgb(c) if c else None, outline=G.rgb(line) if line else None)
def O(im, x0, y0, x1, y1, c, line=None): ImageDraw.Draw(im).ellipse((x0, y0, x1, y1), fill=G.rgb(c) if c else None, outline=G.rgb(line) if line else None)
def box(im, x, y, w, h, c, line, top=None):
    """Коробочка с контуром, светлой кромкой сверху и тенью снизу."""
    R(im, x, y, w, h, line); R(im, x + 1, y + 1, w - 2, h - 2, c)
    R(im, x + 1, y + 1, w - 2, 1, top or G.mix(c, '#FFFFFF', .5)); R(im, x + 1, y + h - 2, w - 2, 1, G.mix(c, line, .35))
def heart(im, x, y, c): G.art(im, x, y, ['.#.#.', '#####', '#####', '.###.', '..#..'], {'#': c})
def starlet(im, x, y, c): G.art(im, x, y, ['..#..', '.###.', '#####', '.###.', '.#.#.'], {'#': c})
LOOKS = {'pink': ('#F7A8C4', '#E27FA5', '#B9557F', '#FFE9F1', '#A9D8F5'), 'blue': ('#9CCBF2', '#6FA9DF', '#4678B5', '#E8F4FF', '#F9B4CC'),
         'mint': ('#A3E0C3', '#6FC29D', '#439170', '#EAFBF3', '#FFD98A'), 'lilac': ('#C6B0F0', '#A085DB', '#7259B0', '#F2ECFF', '#F9B4CC')}

# ---- Задняя стенка: обои, окна, картинки ----
def back(k):
    roof, dark, line, pale, pair = LOOKS[k]
    im = G.new(W, H)
    P(im, [(80, 2), (158, 80), (2, 80)], '#E9C39B')
    P(im, [(80, 14), (124, 58), (124, 78), (36, 78), (36, 58)], '#F6DDBB')
    for x in range(36, 125, 8):                                                # доски чердака
        t = max(0, abs(x - 80) - 44 + 44) + 14
        R(im, x, min(77, t + 1), 1, max(0, 78 - t - 1), '#E8C79D')
    O(im, 70, 26, 90, 46, '#C98F62'); O(im, 72, 28, 88, 44, '#2F3D73'); O(im, 77, 31, 85, 39, '#FFF0B8'); O(im, 80, 30, 88, 38, '#2F3D73')
    for x, y in ((75, 33), (77, 40), (83, 41)): G.px(im, x, y, '#FFF6CF')
    R(im, 79, 28, 1, 17, '#C98F62'); R(im, 72, 36, 17, 1, '#C98F62')
    for i, c in enumerate(('#F7A8C4', '#FFE08A', '#9CCBF2', '#A3E0C3', '#C6B0F0', '#F7A8C4', '#FFE08A', '#9CCBF2')):   # флажки
        x = 44 + i * 9; y = 52 + [0, 2, 3, 4, 4, 3, 2, 0][i]
        P(im, [(x, y), (x + 6, y), (x + 3, y + 6)], c); R(im, x - 1, y - 1, 9, 1, '#B98A66')
    R(im, 8, 80, 144, 122, '#FFFFFF')
    rooms = ((12, 84, '#FFDDE9', '#FFC9DB', 'heart'), (82, 84, '#DDEFFF', '#C6E2FA', 'cloud'), (12, 146, '#FFF3CF', '#FFE6A6', 'check'), (82, 146, '#E3F6E9', '#CBECD6', 'stripe'))
    for x0, y0, a, b_, kind in rooms:
        R(im, x0, y0, 66, 56, a)
        if kind == 'heart':
            for j in range(4):
                for i in range(6): heart(im, x0 + 3 + i * 11 + (j % 2) * 5, y0 + 5 + j * 11, b_) if x0 + 8 + i * 11 + (j % 2) * 5 < x0 + 66 else None
        if kind == 'cloud':
            for x, y in ((8, 8), (40, 5), (24, 21), (52, 24), (6, 32)): G.art(im, x0 + x, y0 + y, ['...##....', '.#####.#.', '#########', '.#######.'], {'#': '#FFFFFF'})
        if kind == 'check':
            for x in range(0, 66, 6):
                for y in range(28, 50, 6): R(im, x0 + x, y0 + y, 6, 6, '#FFFFFF' if (x + y - 28) // 6 % 2 else '#BFE4F7')
            R(im, x0, y0 + 27, 66, 1, '#8FC4DE')
            for x in range(3, 66, 9): O(im, x0 + x, y0 + 8 + x % 2 * 8, x0 + x + 2, y0 + 10 + x % 2 * 8, b_)
        if kind == 'stripe':
            for x in range(0, 66, 8): R(im, x0 + x, y0, 4, 56, b_)
        R(im, x0, y0 + 50, 66, 6, '#FFFFFF'); R(im, x0, y0 + 50, 66, 1, '#E7D5DE')     # плинтус
        R(im, x0, y0, 66, 2, G.mix(b_, '#8A6A8A', .25))                                   # тень под потолком
    def window(x, y, sky, extra):
        box(im, x, y, 20, 22, '#FFFFFF', '#C9AEBB'); R(im, x + 3, y + 3, 14, 16, sky); extra(x, y); R(im, x + 9, y + 3, 2, 16, '#FFFFFF'); R(im, x + 3, y + 10, 14, 2, '#FFFFFF')
    window(29, 92, '#3D4C86', lambda x, y: (O(im, x + 11, y + 4, x + 15, y + 8, '#FFF0B8'), G.px(im, x + 5, y + 6, '#FFFFFF'), G.px(im, x + 6, y + 14, '#FFFFFF')))
    for x in (26, 46): P(im, [(x, 91), (x + 5, 91), (x + (0 if x == 26 else 5), 112)], '#F7A8C4'); 
    R(im, 24, 90, 30, 2, '#D88BAA')
    window(105, 88, '#A9DDFB', lambda x, y: (O(im, x + 4, y + 5, x + 8, y + 9, '#FFE27A'), R(im, x + 3, y + 16, 14, 3, '#9BDB9B')))
    box(im, 130, 90, 13, 13, '#FFFBEF', '#C98F62'); starlet(im, 134, 94, '#F5BE45')                                   # картинка
    window(50, 150, '#A9DDFB', lambda x, y: (R(im, x + 3, y + 13, 14, 6, '#9BDB9B'), O(im, x + 5, y + 10, x + 9, y + 14, '#F487AC')))
    box(im, 14, 152, 24, 13, '#FFFFFF', '#C9A98B')                                                                       # полка с чашками
    R(im, 14, 164, 24, 2, '#C98F62')
    for x, c in ((17, '#F7A8C4'), (24, '#9CCBF2'), (31, '#A3E0C3')): R(im, x, 158, 4, 5, c); G.px(im, x + 4, 160, c)
    box(im, 90, 150, 17, 14, '#CFE9FF', '#C98F62'); O(im, 95, 153, 101, 160, '#FFFFFF'); G.px(im, 97, 156, '#5A3A56'); G.px(im, 99, 156, '#5A3A56')   # портрет овечки
    box(im, 125, 150, 14, 14, '#FFF7DF', '#C98F62'); O(im, 127, 152, 136, 161, '#FFFFFF', '#D8B08A'); R(im, 131, 154, 1, 4, '#5A3A56'); R(im, 131, 157, 3, 1, '#5A3A56')  # часы
    for x, y in ((44, 84), (114, 84), (44, 146), (114, 146), (80, 14)):                                                    # лампы под потолком
        R(im, x, y, 1, 5, '#8A6A7A'); P(im, [(x - 5, y + 10), (x + 5, y + 10), (x + 2, y + 5), (x - 2, y + 5)], '#FFE08A', '#C99A4A'); R(im, x - 1, y + 11, 3, 1, '#FFFBE0')
    return im

# ---- Мебель ----
def furniture():
    im = G.new(W, H); L = '#8E5B50'
    # чердак: телескоп и сундук
    for a, b_ in (((49, 66), (44, 77)), ((49, 66), (54, 77)), ((49, 66), (49, 77))): ImageDraw.Draw(im).line((*a, *b_), fill=G.rgb('#A8714A'), width=1)
    P(im, [(40, 61), (55, 55), (57, 60), (42, 66)], '#7FA8E8', '#4678B5'); P(im, [(54, 54), (58, 53), (60, 60), (57, 61)], '#FFD76A', '#C99A3A')
    box(im, 105, 64, 18, 14, '#D9935B', L); P(im, [(105, 64), (107, 58), (120, 58), (122, 64)], '#E7A86C', L); R(im, 105, 67, 18, 1, '#FFD76A'); R(im, 112, 65, 4, 5, '#FFD76A'); G.px(im, 113, 67, L)
    # спальня: кровать, комод с зеркалом
    box(im, 13, 110, 5, 30, '#FFFFFF', '#D88BAA'); O(im, 12, 106, 18, 112, '#FFD76A', '#C99A3A'); box(im, 45, 120, 4, 20, '#FFFFFF', '#D88BAA'); O(im, 44, 117, 49, 121, '#FFD76A', '#C99A3A')
    box(im, 17, 128, 29, 9, '#FFF7FB', '#D88BAA'); box(im, 18, 124, 10, 6, '#CDE8FF', '#8FB8DD')
    O(im, 64, 98, 76, 118, '#FFD76A', '#C99A3A'); O(im, 66, 100, 74, 116, '#DDF3FF'); ImageDraw.Draw(im).line((68, 110, 72, 104), fill=G.rgb('#FFFFFF'))
    box(im, 62, 117, 16, 23, '#FFC3DA', '#C4648B'); R(im, 63, 128, 14, 1, '#C4648B'); R(im, 69, 122, 2, 2, '#FFD76A'); R(im, 69, 133, 2, 2, '#FFD76A')
    # детская: пианино, лошадка
    box(im, 83, 112, 17, 28, '#FFFFFF', '#6FA9DF'); R(im, 84, 126, 15, 1, '#6FA9DF'); box(im, 83, 122, 18, 6, '#FFFFFF', '#6FA9DF')
    for x in range(85, 99, 3): R(im, x, 123, 1, 3, '#3D3A52')
    box(im, 87, 114, 9, 7, '#FFF3CF', '#C99A4A'); G.px(im, 89, 118, '#3D3A52'); G.px(im, 92, 116, '#3D3A52'); starlet(im, 89, 131, '#FFD76A')
    d = ImageDraw.Draw(im); d.arc((120, 118, 148, 140), 20, 160, fill=G.rgb('#E27FA5'), width=2)
    O(im, 125, 122, 144, 134, '#FFF3E0', '#C98F62'); P(im, [(124, 126), (121, 114), (126, 110), (132, 116), (132, 125)], '#FFF3E0', '#C98F62'); R(im, 118, 114, 6, 5, '#FFF3E0'); G.px(im, 123, 115, '#5A3A56')
    for i in range(6): R(im, 127 + i % 2, 109 + i * 3, 3, 3, '#F487AC')
    for x in (127, 139): R(im, x, 132, 3, 6, '#FFF3E0')
    R(im, 130, 121, 9, 4, '#7FA8E8'); d.line((144, 126, 148, 134), fill=G.rgb('#F487AC'), width=2)
    # кухня: плита, стол (передняя часть стола рисуется поверх кукол)
    box(im, 13, 178, 17, 24, '#FFFFFF', '#8FB8DD'); box(im, 16, 187, 11, 9, '#5E5A78', '#8FB8DD'); R(im, 18, 190, 7, 4, '#FFB45E')
    for x in (15, 20, 25): R(im, x, 180, 2, 2, '#F487AC')
    R(im, 14, 176, 15, 2, '#8A86A0'); box(im, 17, 169, 9, 8, '#F7A8C4', '#C4648B'); R(im, 15, 171, 2, 2, '#C4648B'); R(im, 26, 171, 2, 2, '#C4648B')
    # гостиная: диван, торшер, граммофон
    box(im, 84, 176, 33, 20, '#A9D8F5', '#5F94C4'); O(im, 87, 180, 97, 189, '#BFE4FA'); O(im, 103, 180, 113, 189, '#BFE4FA'); box(im, 83, 190, 35, 9, '#BFE4FA', '#5F94C4')
    box(im, 82, 183, 6, 17, '#9CCBF2', '#5F94C4'); box(im, 113, 183, 6, 17, '#9CCBF2', '#5F94C4')
    for x in (84, 114): R(im, x, 200, 3, 2, '#8E5B50')
    box(im, 107, 184, 7, 7, '#FFD98A', '#C99A4A')
    box(im, 137, 188, 12, 14, '#E7A86C', L); R(im, 138, 194, 10, 1, L); R(im, 138, 185, 10, 3, '#3D3A52'); R(im, 142, 184, 2, 1, '#F487AC')
    P(im, [(140, 184), (143, 178), (137, 170), (149, 168), (146, 179), (143, 184)], '#FFD76A', '#C99A3A'); O(im, 136, 166, 149, 173, '#FFE9A8', '#C99A3A')
    return im
def over():
    """Поверх кукол: одеяло и стол с тортом."""
    im = G.new(W, H)
    box(im, 27, 124, 20, 13, '#F7A8C4', '#C4648B'); R(im, 28, 125, 4, 11, '#FFE3EE')
    for x, y in ((35, 128), (41, 131)): heart(im, x - 1, y - 1, '#FFFFFF')
    box(im, 46, 186, 31, 5, '#FFFFFF', '#D88BAA'); P(im, [(47, 190), (75, 190), (73, 195), (68, 192), (63, 195), (58, 192), (53, 195), (49, 192)], '#FFC3DA')
    for x in (49, 71): R(im, x, 194, 3, 8, '#C98F62')
    box(im, 66, 180, 9, 6, '#FFFFFF', '#D88BAA'); R(im, 67, 181, 7, 2, '#F7A8C4'); G.px(im, 70, 179, '#E05A6E')
    R(im, 48, 182, 5, 4, '#9CCBF2'); G.px(im, 53, 183, '#9CCBF2')
    return im

# ---- Фасад: рамка, перекрытия, пряничная кромка ----
def frame(k):
    roof, dark, line, pale, pair = LOOKS[k]
    im = G.new(W, H); d = ImageDraw.Draw(im)
    for i in range(15):                                                        # скаты
        c = line if i in (0, 14) else pale if i in (5, 6, 7) else roof if i < 11 else dark
        d.line((80, i, 0, 80 + i), fill=G.rgb(c)); d.line((80, i, 159, 79 + i), fill=G.rgb(c))
        if i: d.line((80, i, 1, 79 + i), fill=G.rgb(c)); d.line((79, i, 159, 80 + i), fill=G.rgb(c))
    for i in range(8, 80, 9):                                                  # глазурь каплями
        for s in (-1, 1):
            x = 80 + s * i; O(im, x - 2, i + 11, x + 2, i + 17, '#FFFFFF')
    for x in (0, 159): R(im, x, 94, 1, 114, (0, 0, 0, 0))
    for x0, x1 in ((8, 12), (148, 152), (78, 82)): R(im, x0, 80, x1 - x0, 122, pale); R(im, x0, 80, 1, 122, line); R(im, x1 - 1, 80, 1, 122, line)
    for y in (78, 140): R(im, 8 if y > 80 else 30, y, 144 if y > 80 else 100, 6, pale); R(im, 8 if y > 80 else 30, y, 144 if y > 80 else 100, 1, line); R(im, 8 if y > 80 else 30, y + 5, 144 if y > 80 else 100, 1, line)
    for y in (78, 140):
        for x in range(14 if y > 80 else 36, 146 if y > 80 else 124, 8): R(im, x, y + 2, 3, 2, pair)
    R(im, 4, 202, 152, 6, dark); R(im, 4, 202, 152, 1, line); R(im, 4, 207, 152, 1, line); R(im, 5, 203, 150, 1, roof)
    for x in range(8, 152, 10): O(im, x, 204, x + 3, 206, '#FFFFFF')
    m = G.mask(24, 22, lambda dd, s: (dd.ellipse([1 * s, 1 * s, 12.6 * s, 12 * s], fill=255), dd.ellipse([11.4 * s, 1 * s, 23 * s, 12 * s], fill=255), dd.polygon([(1.6 * s, 8 * s), (22.4 * s, 8 * s), (12 * s, 20.6 * s)], fill=255)))
    for x, y in m: G.px(im, 68 + x, y, G.mix('#FFFFFF', pair, .25 + y / 30))     # сердечко на коньке
    for x, y in G.edge(m): G.px(im, 68 + x, y, line)
    for x, y in ((73, 4), (74, 4), (73, 5)): G.px(im, x, y, '#FFFFFF')
    return im
def rear(k):
    roof, dark, line, pale, pair = LOOKS[k]
    im = G.new(W, H); P(im, [(80, 0), (159, 80), (0, 80)], pale); R(im, 8, 80, 144, 122, pale); R(im, 4, 202, 152, 6, dark)
    for y in range(20, 202, 9): R(im, 8 if y > 80 else max(8, 81 - y), y, 144 if y > 80 else min(144, (y - 1) * 2), 1, G.mix(pale, line, .25))
    for x, y in ((28, 98), (108, 98), (28, 156), (68, 36)):
        box(im, x, y, 24, 26, '#FFFFFF', line); R(im, x + 3, y + 3, 18, 20, '#BFE4FA'); R(im, x + 11, y + 3, 2, 20, '#FFFFFF'); R(im, x + 3, y + 12, 18, 2, '#FFFFFF'); R(im, x - 2, y + 25, 28, 4, dark)
        for i in range(4): O(im, x + i * 7 - 1, y + 21, x + i * 7 + 4, y + 26, ('#F487AC', '#FFD76A')[i % 2], line)
    box(im, 104, 152, 30, 50, roof, line); O(im, 112, 160, 126, 174, '#BFE4FA', line); R(im, 127, 180, 3, 3, '#FFD76A')
    return im
for k in LOOKS:
    G.save(back(k), f'block/dollhouse_back_{k}'); G.save(frame(k), f'block/dollhouse_frame_{k}'); G.save(rear(k), f'block/dollhouse_rear_{k}')
G.save(furniture(), 'block/dollhouse_things'); G.save(over(), 'block/dollhouse_over')

# ---- Куколки 24x36: спокойная, радостная, спящая; ниже шапочки ----
NAMES = ('classic', 'sunny', 'sakura', 'ginger', 'chestnut', 'maid', 'scholar', 'moon', 'honey', 'keter')
HAIRDO = dict(classic=('bun', 'bow'), sunny=('long', 'straw_hat'), sakura=('ponytail', 'flower'), ginger=('braids', 'kerchief'), chestnut=('bob', 'headband'), maid=('twintails', 'cap'), scholar=('bun', 'beret'), moon=('long', 'flower'), honey=('puffs', 'headband'), keter=('long', 'halo'))
def nanny_doll(n, face):
    st = {'HAIR': ['#7A4C2B', '#84532F', '#8E5C36'], 'HD': '#64391E', 'HL': '#A56F45', 'PINK': '#F487AC', 'DRESS': ['#9AC8EE'] * 3, 'DD': '#6FA5D3', 'APRON': '#FFFFFF', 'SKIN': '#FFE0CB', **G.STYLES[n]}
    src = Image.open(G.T/f'entity/nanny/{n}/{face}.png').convert('RGBA'); im = G.new(24, 36); hr, hd, hl, pk = st['HAIR'][1], st['HD'], st['HL'], st['PINK']
    do, hat = HAIRDO[n]
    if do == 'long': box(im, 2, 6, 20, 21, hr, hd); [R(im, x, 12, 1, 14, hd) for x in (4, 19)]
    if do == 'ponytail': P(im, [(17, 4), (23, 8), (23, 24), (20, 27), (18, 14)], hr, hd)
    if do == 'bob': box(im, 2, 6, 20, 14, hr, hd)
    if do == 'bun': O(im, 7, -3, 16, 6, hr, hd)
    if do == 'puffs': O(im, -1, 1, 7, 9, hr, hd); O(im, 16, 1, 24, 9, hr, hd)
    if do == 'twintails': [O(im, x, 6, x + 5, 25, hr, hd) for x in (-1, 19)]
    if do == 'braids': [O(im, x, 14 + i * 4, x + 4, 18 + i * 4, hr, hd) for x in (0, 19) for i in range(3)]
    # ножки, платье колокольчиком, фартук, ручки
    for x in (8, 13): R(im, x, 30, 3, 5, '#FFFFFF'); R(im, x - (x < 10), 34, 4, 2, '#7A4A5A')
    dr, dd = st['DRESS'][0], st['DD']
    P(im, [(8, 20), (15, 20), (20, 31), (3, 31)], dr, dd); R(im, 4, 30, 16, 1, '#FFFFFF')
    if st.get('APRON_ON', True): P(im, [(9, 21), (14, 21), (16, 29), (7, 29)], st['APRON'])
    for x in (5, 16): R(im, x, 21, 3, 5, dr); R(im, x + (x > 10), 25, 2, 3, G.mix(st['SKIN'], '#C98F72', .1))
    R(im, 10, 21, 4, 2, pk)
    im.alpha_composite(src.crop((16, 16, 32, 32)), (4, 4)); im.alpha_composite(src.crop((80, 16, 96, 32)), (4, 4))
    for x in range(4, 20): G.px(im, x, 3, hd if x in (4, 19) else hr)
    for y in range(4, 19): G.px(im, 3, y, hd); G.px(im, 20, y, hd)
    if hat == 'bow': P(im, [(12, 3), (6, 0), (6, 6)], pk); P(im, [(12, 3), (18, 0), (18, 6)], pk); R(im, 11, 2, 2, 3, G.mix(pk, '#8A3355', .4))
    if hat == 'straw_hat': O(im, 0, 2, 23, 8, '#F6DC9A', '#C9A052'); O(im, 5, -3, 18, 6, '#F9E4AE', '#C9A052'); R(im, 5, 3, 14, 2, pk)
    if hat == 'flower': [O(im, 16 + a, 3 + b_, 19 + a, 6 + b_, pk) for a, b_ in ((-2, 0), (2, 0), (0, -2), (0, 2))]; R(im, 17, 4, 2, 2, '#FFF3B0')
    if hat == 'kerchief': P(im, [(3, 6), (12, -1), (20, 6)], pk); R(im, 3, 5, 18, 2, G.mix(pk, '#FFFFFF', .4))
    if hat == 'headband': R(im, 4, 4, 16, 2, pk); O(im, 15, 1, 19, 5, G.mix(pk, '#FFFFFF', .4))
    if hat == 'cap': [O(im, 4 + i * 4, 0, 8 + i * 4, 5, '#FFFFFF', '#D8D4E4') for i in range(4)]; R(im, 4, 4, 16, 1, pk)
    if hat == 'beret': O(im, 4, -1, 20, 6, pk, G.mix(pk, '#5A3A20', .4))
    if hat == 'halo': O(im, 5, 0, 18, 4, None, '#FFD76A')
    return im
def creature(kind, mood):
    im = G.new(24, 36)
    fur, dark, light = {'teddy': ('#D9A06B', '#A8714A', '#F6DDBB'), 'bunny': ('#FFFFFF', '#CDB6C6', '#FFD5E2'), 'kitty': ('#F6BE86', '#BF8147', '#FFF0DC'), 'sheep': ('#FFFFFF', '#C8CCE0', '#FFE3D2')}[kind]
    if kind == 'teddy': [(O(im, x, 3, x + 7, 10, fur, dark), O(im, x + 2, 5, x + 5, 8, light)) for x in (2, 14)]
    if kind == 'bunny': [(O(im, x, -4, x + 5, 12, fur, dark), R(im, x + 2, 1, 2, 8, light)) for x in (5, 13)]
    if kind == 'kitty': [P(im, [(x, 10), (x + (1 if x < 10 else 5), 2), (x + 6, 8)], fur, dark) for x in (3, 14)]
    for x in (6, 13): O(im, x, 29, x + 5, 35, fur, dark)
    if kind == 'kitty': ImageDraw.Draw(im).arc((14, 18, 23, 32), 270, 100, fill=G.rgb(dark), width=2)
    O(im, 5, 18, 18, 33, fur, dark); O(im, 8, 21, 15, 31, light)
    for x in (2, 17): O(im, x, 20, x + 4, 27, fur, dark)
    if kind == 'sheep':
        for x, y in ((1, 5), (6, 2), (12, 2), (16, 6), (0, 11), (17, 12), (4, 15), (13, 15)): O(im, x, y, x + 7, y + 7, fur, dark)
        O(im, 3, 4, 20, 20, fur)
        O(im, 5, 7, 18, 20, light, '#E2B9A4'); [O(im, x, 9, x + 4, 13, light, '#E2B9A4') for x in (1, 18)]; O(im, 6, 4, 17, 10, fur)
    else: O(im, 2, 5, 21, 21, fur, dark); O(im, 8, 13, 15, 20, light)
    y = 12
    for x in (7, 15):
        if mood == 0: R(im, x, y, 2, 3, '#4A3040'); G.px(im, x, y, '#FFFFFF')
        elif mood == 1: G.px(im, x - 1, y + 1, '#4A3040'); R(im, x, y, 2, 1, '#4A3040'); G.px(im, x + 2, y + 1, '#4A3040')
        else: G.px(im, x - 1, y, '#4A3040'); R(im, x, y + 1, 2, 1, '#4A3040'); G.px(im, x + 2, y, '#4A3040')
        G.px(im, x - 2 if x < 10 else x + 3, y + 4, '#FF9FB0'); G.px(im, x - 1 if x < 10 else x + 2, y + 4, '#FF9FB0')
    R(im, 11, 15, 2, 1, '#E07A98' if kind != 'teddy' else '#5A3A2A'); G.px(im, 10, 17, '#4A3040'); G.px(im, 13, 17, '#4A3040'); R(im, 11, 18 if mood == 1 else 17, 2, 1, '#4A3040')
    c = {'teddy': '#6FA9DF', 'bunny': '#F487AC', 'kitty': '#A085DB', 'sheep': '#F5BE45'}[kind]
    P(im, [(12, 22), (7, 20), (7, 25)], c); P(im, [(12, 22), (16, 20), (16, 25)], c); R(im, 11, 21, 2, 3, G.mix(c, '#4A3040', .3))
    return im
CREATURES = ('teddy', 'bunny', 'kitty', 'sheep')
sheet = G.new(24 * 14, 36 * 4)
for i, n in enumerate(NAMES):
    for j, f in enumerate(('calm', 'happy', 'blink')): sheet.paste(nanny_doll(n, f), (i * 24, j * 36))
for i, n in enumerate(CREATURES):
    for j in range(3): sheet.paste(creature(n, j), (240 + i * 24, j * 36))
def hats():
    a = G.new(24, 36); P(a, [(12, 6), (3, 1), (3, 11)], '#F487AC', '#C4648B'); P(a, [(12, 6), (20, 1), (20, 11)], '#F487AC', '#C4648B'); R(a, 10, 4, 4, 5, '#FFC3DA')
    c = G.new(24, 36); P(c, [(4, 11), (3, 2), (8, 7), (12, 0), (15, 7), (20, 2), (19, 11)], '#FFD76A', '#B87F22'); R(c, 5, 8, 14, 2, '#FFE9A8'); [R(c, x, 8, 2, 2, q) for x, q in ((7, '#F487AC'), (11, '#6FC3F2'), (15, '#F487AC'))]
    q = G.new(24, 36); P(q, [(5, 11), (12, 0), (18, 11)], '#9CCBF2', '#4678B5'); [O(q, x, y, x + 2, y + 2, '#FFE27A') for x, y in ((8, 8), (12, 5), (14, 8))]; O(q, 10, -1, 14, 3, '#F487AC')
    return a, c, q
for i, h_ in enumerate(hats()): sheet.paste(h_, (i * 24, 108))
G.save(sheet, 'entity/dolls')

# ---- Модель: слои-декорации в деревянной коробке ----
FULL = [0, 0, 16, 16]
def plane(z, t, side='north', cull=False): return el([0, 0, z], [16, 20.8, z + .01], {side: (t, FULL, False)})
def house(k):
    main, dark, pair = LOOK4[k]
    s = {'origin': [8, 20.8, 8], 'axis': 'z', 'angle': 45}; s2 = {**s, 'angle': -45}
    out = [b(.4, 0, 1.6, 15.2, .6, 12.8, dark), b(.8, .6, 2, .4, 12.2, 12, 'white'), b(14.8, .6, 2, .4, 12.2, 12, 'white'), b(7.85, .6, 2.1, .3, 11.9, 11.8, 'white')]
    out += [b(1.2, 6.3, 2.1, 13.6, .3, 11.8, 'cream'), b(1.2, 12.5, 2.1, 13.6, .3, 11.8, 'cream'), b(1.2, .6, 2.1, 13.6, .02, 11.8, 'peach')]
    out += [b(8, 20.2, 1.4, 11.3, .6, 13.2, main, s2), b(-3.3, 20.2, 1.4, 11.3, .6, 13.2, main, s)]
    out += [plane(8.5, 'back'), plane(6.4, 'things'), plane(1.98, 'frame'), plane(14.02, 'rear', 'south')]
    out += [b(11.6, 16, 9.6, 1.8, 4.2, 1.8, 'white'), b(11.4, 20, 9.4, 2.2, .5, 2.2, pair)]                     # труба
    return out
TX = lambda k: {**NT(k), 'back': f'iamababymod:block/dollhouse_back_{k}', 'things': 'iamababymod:block/dollhouse_things', 'frame': f'iamababymod:block/dollhouse_frame_{k}', 'rear': f'iamababymod:block/dollhouse_rear_{k}', 'over': 'iamababymod:block/dollhouse_over'}
for k in LOOK4: put(A/f'models/block/dollhouse_{k}.json', {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'ambientocclusion': False, 'textures': TX(k), 'elements': house(k)})
view = NVIEW(.56, -2.2); view['gui']['rotation'] = [12, 200, 0]
put(A/'models/item/dollhouse.json', {'parent': 'iamababymod:block/dollhouse_pink', 'gui_light': 'front', 'display': view})
put(A/'blockstates/dollhouse.json', {'variants': {f'facing={f},lamps={n},look={k}': {'model': f'iamababymod:block/dollhouse_{k}', **turned(y)} for f, y in FACING for n in range(6) for k in LOOK4}})
put(rec/'dollhouse.json', shaped(['PWP', 'GRG', 'PWP'], {'P': tag('minecraft:planks'), 'W': wool, 'G': item('minecraft:glass_pane'), 'R': paper}, 'iamababymod:dollhouse'))
put(D/'iamababymod/loot_table/blocks/dollhouse.json', one('dollhouse'))
adv('dollhouse', 'iamababymod:dollhouse', 'nanny', frame='goal')
if __name__ == '__main__':
    import sys
    if len(sys.argv) > 1:                                                      # посмотреть, что вышло: python tools/gen_dollhouse.py куда.png
        out = Image.new('RGBA', (W * 2 + 24 * 14 + 20, H + 10), G.rgb('#8A9AB0'))
        for i, k in enumerate(('pink', 'blue')):
            for layer in (back(k), furniture(), over(), frame(k)): out.alpha_composite(layer, (i * (W + 5), 4))
        out.alpha_composite(sheet, (W * 2 + 15, 10)); out.resize((out.width * 3, out.height * 3), Image.NEAREST).save(sys.argv[1])
