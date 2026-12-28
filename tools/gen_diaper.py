"""Версия 2.8.0: редкие подгузники из снов, свой рисунок, значок с полоской, нянины рожицы. Запуск из iamababymod: python tools/gen_diaper.py (перерисует и всё из gen_diary.py)"""
import json
from gen_diary import *
from PIL import Image

RAINBOW = ['#FF9DB5', '#FFC08A', '#FFE58A', '#A9E8A8', '#9AD4FF', '#C9B0FF']
def shade(c, v):
    c = G.rgb(c); return tuple(min(255, round(c[i] * v)) for i in range(3)) + (255,)
def pattern(kind, x, y, step, top):
    if kind == 'rainbow': return RAINBOW[int((x + y) // step) % 6]
    return G.mix('#A9D8FF', '#E9F6FF', min(1, max(0, (y - top) / (step * 6))))

# ---------- На игроке ----------
K, WAIST = G.K, G.WAIST
base = Image.open(G.T/'entity/diaper/base.png').convert('RGBA')
for kind in ('cloud', 'rainbow'):
    im = G.ent()
    for x in range(im.width):
        for y in range(im.height):
            r, _, _, a = base.getpixel((x, y))
            tape = (17*K <= x < 22*K or 26*K <= x < 31*K) and WAIST + 6 <= y < WAIST + 13
            if a and not tape: im.putpixel((x, y), shade(pattern(kind, x, y, 4, WAIST), r / 255 * 1.02))
    if kind == 'cloud':
        spots = [(20*K+7, WAIST+18), (20*K+25, WAIST+10), (32*K+8, WAIST+9), (32*K+23, WAIST+13), (32*K+9, WAIST+20), (29*K, WAIST+19), (17*K+4, WAIST+19)]
        for x, y in spots:
            G.art(im, x - 5, y - 3, ['...###....', '.######.#.', '##########', '##########', '.bbbbbbbb.'], {'#': '#FFFFFF', 'b': '#CFE6F8'})
        for x, y in ((32*K+16, WAIST+20), (32*K+16, WAIST+7), (20*K+4, WAIST+9), (36*K+12, WAIST+18)):
            G.art(im, x, y, ['.#.', '###', '.#.'], {'#': '#FFDF6B'})
    else:
        for x, y in ((32*K+16, WAIST+14),):
            G.motif(im, 'hearts', x, y, 2, {'#': '#FFFFFF'})
        for x, y in ((32*K+5, WAIST+10), (32*K+27, WAIST+19), (20*K+5, WAIST+17), (20*K+26, WAIST+20)):
            G.art(im, x, y, ['.#.', '###', '.#.'], {'#': '#FFFFFF'})
    G.save(im, f'entity/diaper/{kind}')

# ---------- Предметы ----------
def lay(name): return Image.open(G.T/f'item/{name}.png').convert('RGBA')
for item in ('diaper', 'used_diaper'):
    model = json.loads((A/f'models/item/{item}.json').read_text(encoding='utf-8'))
    b, p = (lay(model['textures'][f'layer{i}'].split('/')[1]) for i in (0, 1))
    for kind in ('cloud', 'rainbow'):
        im = G.new(32)
        for x in range(32):
            for y in range(32):
                r, _, _, a = b.getpixel((x, y))
                if a: im.putpixel((x, y), shade(pattern(kind, x, y, 4, 8), r / 255)[:3] + (a,))
        im.alpha_composite(p)
        if kind == 'cloud': G.art(im, 11, 14, ['...###....', '.######.#.', '##########', '##########', '.bbbbbbbb.'], {'#': '#FFFFFF', 'b': '#B9D9F2'}); G.art(im, 22, 10, ['.#.', '###', '.#.'], {'#': '#FFD75E'})
        else: G.motif(im, 'hearts', 16, 16, 1, {'#': '#FF6F9C'})
        G.save(im, f'item/{item}_{kind}')
        put(A/f'models/item/{item}_{kind}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'iamababymod:item/{item}_{kind}'}})
    im = G.new(32)
    G.art(im, 11, 12, ['..g.g.g...', '...ggg.r.r', '.ggggg.rrr', '...ggg..r.', '..g.g.g...', '..........', 'bbb.bbb.bb', '..b.b.b.b.'], {'g': '#FFC93C', 'r': '#EF5B6B', 'b': '#4A78DC'})
    G.save(im, f'item/{item}_crayon')
    put(A/f'models/item/{item}_crayon.json', {'parent': 'minecraft:item/generated', 'textures': {**model['textures'], 'layer2': f'iamababymod:item/{item}_crayon'}})
    model['overrides'] = [o for o in model['overrides'] if 'iamababymod:art' not in o['predicate']] + [{'predicate': {'iamababymod:art': v}, 'model': f'iamababymod:item/{item}_{k}'} for v, k in ((0.2, 'crayon'), (0.45, 'cloud'), (0.95, 'rainbow'))]
    put(A/f'models/item/{item}.json', model)
put(rec/'draw_on_diaper.json', {'type': 'iamababymod:draw_on_diaper', 'category': 'misc'})
adv('art', 'iamababymod:crayons', 'nanny'); adv('dream_diaper', 'iamababymod:dream_star', 'nanny', frame='goal')

# ---------- Значок 16 x 16 ----------
ROWS = ['................', '................', '.oooooooooooooo.', '.oeeeeeeeeeeeeo.', '.owwwwwwwwwwwwo.', '.oWWwwwwwwwwWWo.', '.oWWwwwwwwwwWWo.', '.owwwwwwwwwwwwo.', '..owwwwwwwwwwo..', '...owwwwwwwwo...', '....owwwwwwo....', '....owwwwwwo....', '....owwwwwwo....', '....oeeeeeeo....', '.....oooooo.....', '................']
for kind in ('', 'cloud', 'rainbow'):
    im = G.new(16)
    G.art(im, 0, 0, ROWS, {'o': '#8E86A6', 'e': '#DCDCE8', 'w': '#FFFFFF', 'W': '#ECECF6'})
    if kind:
        for x in range(16):
            for y in range(16):
                if ROWS[y][x] in 'we': im.putpixel((x, y), shade(pattern(kind, x, y, 2, 3), 1))
    G.save(im, 'gui/diaper' + ('_' + kind if kind else ''))

# ---------- Рожицы: язычок, щёки, губки трубочкой, глаза к носику ----------
def silly(im, name):
    im = im.copy(); f = lambda x, y, rows, pal: G.art(im, 16 + x, 16 + y, rows, pal); E = G.EYE
    R(im, 16, 22, 16, 10, G.SKIN)
    lips = {'m': '#B24A50', 'r': '#F0848A', 'p': '#FF8FA8', 'P': '#E8708C'}
    if name == 'tongue':
        f(2, 6, ['.ll.'], E); f(2, 7, ['kkkk', 'kwgw', '.gGg', '.ww.'], E); f(10, 8, ['k..k', '.kk.'], E)
        R(im, 17, 27, 3, 2, '#F79C9C'); R(im, 28, 27, 3, 2, '#F79C9C')
        f(5, 11, ['mmmmmm', 'mrrrrm', '.pppp.', '.pPpp.', '..pp..'], lips)
    elif name == 'cheeks':
        f(2, 5, ['.ll.'], E); f(10, 5, ['.ll.'], E)
        f(2, 7, ['kkkk', 'wggw', 'wGgw'], E); f(10, 7, ['kkkk', 'wggw', 'wGgw'], E)
        for x in (0, 10): f(x, 10, ['.####.', '######', '#hh###', '######', '.####.'], {'#': '#F58F96', 'h': '#FFC2C2'})
        f(7, 12, ['mm', 'mm'], lips)
    elif name == 'kiss':
        f(2, 5, ['.ll.', 'l..l'], E); f(10, 5, ['.ll.', 'l..l'], E)
        f(2, 8, ['kkkk', '.gg.'], E); f(10, 8, ['kkkk', '.gg.'], E)
        R(im, 17, 27, 3, 2, '#F79C9C'); R(im, 28, 27, 3, 2, '#F79C9C')
        f(6, 11, ['.pp.', 'pPPp', 'pmmp', '.pp.'], lips)
    else:
        f(1, 5, ['..ll', 'll..'], E); f(11, 5, ['ll..', '..ll'], E)
        f(2, 7, ['kkkk', 'wwwg', 'wwgG', '.www'], E); f(10, 7, ['kkkk', 'gwww', 'Ggww', 'www.'], E)
        R(im, 17, 27, 2, 2, '#F79C9C'); R(im, 29, 27, 2, 2, '#F79C9C')
        f(4, 12, ['mm..mm..', '..mm..mm'], lips)
    return im
for style, look in G.STYLES.items():
    vars(G).update(G.DEFAULTS); vars(G).update({k: v for k, v in look.items() if k != 'eye'})
    G.EYE['g'], G.EYE['G'] = look.get('eye', ('#5B9A63', '#7FBF83'))
    calm = Image.open(G.T/f'entity/nanny/{style}/calm.png').convert('RGBA')
    for name in ('tongue', 'cheeks', 'kiss', 'crossed'):
        im = silly(calm, name)
        if G.GLASSES:
            for x in (1, 9):
                for i in range(6):
                    for px, py in ((x + i, 6), (x + i, 11), (x, 6 + i), (x + 5, 6 + i)): G.px(im, 16 + px, 16 + py, '#5C6BA8')
        G.save(im, f'entity/nanny/{style}/{name}')
vars(G).update(G.DEFAULTS)

# ---------- Звуки ----------
# Пустая ячейка в инвентаре: серый силуэт
im = Image.open(G.T/'gui/diaper.png').convert('RGBA')
for x in range(16):
    for y in range(16):
        if im.getpixel((x, y))[3]: im.putpixel((x, y), (111, 111, 111, 255))
im.save(G.T/'gui/diaper_slot.png')
s = json.loads((A/'sounds.json').read_text(encoding='utf-8'))
for k, n in {'diaper_crinkle': 3, 'diaper_step': 4, 'diaper_squish': 3, 'velcro': 3, 'diaper_poof': 3, 'diaper_used': 2, 'swaddle_wrap': 3}.items():
    s[k] = {'subtitle': f'subtitles.iamababymod.{k}', 'sounds': [{'name': f'iamababymod:{k}{i + 1}', 'volume': 1.0} for i in range(n)]}
put(A/'sounds.json', s)
