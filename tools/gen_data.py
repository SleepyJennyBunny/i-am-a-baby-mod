"""Модели, рецепты, таблицы, теги и sounds.json. Запуск из папки iamababymod: python tools/gen_data.py"""
import json, pathlib
R = pathlib.Path('src/main/resources')
A, D = R/'assets/iamababymod', R/'data'

def put(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, ensure_ascii=False, indent=2) + '\n', encoding='utf-8', newline='\n')

# Рисунки в том же порядке, что DiaperDesign.Pattern; предикат iamababymod:pattern = номер / 17
PATTERNS = ['clouds', 'hearts', 'stars', 'dots', 'ducks', 'bears', 'leaves', 'moons']
HEROES = ['bunny', 'kitty', 'panda', 'penguin', 'whale', 'unicorn', 'dino', 'astro', 'strawberry', 'octopus']
CUT = {'bunny': 'frill', 'kitty': 'pants', 'panda': 'tape', 'penguin': 'pants', 'whale': 'night', 'unicorn': 'frill', 'dino': 'pants', 'astro': 'night', 'strawberry': 'frill', 'octopus': 'tape'}
LOOKS = PATTERNS + HEROES
at = lambda i: max(0, round(i / (len(LOOKS) - 1) - 0.005, 4))
def parts(name, p):
    """Какая заготовка (base и panel) нужна этому виду."""
    if p in HEROES:
        if name == 'diaper' and CUT[p] != 'tape': return f'diaper_{CUT[p]}'
        if name == 'pacifier': return f'pacifier_{p}'
        if name in ('rattle', 'teether'): return f'{name}_hero'
    return name
# Прорезыватель в руке поменьше, чтобы не закрывал личико
SMALL = {'display': {'thirdperson_righthand': {'rotation': [0, 0, 0], 'translation': [0, 3, 1], 'scale': [.36, .36, .36]}, 'thirdperson_lefthand': {'rotation': [0, 0, 0], 'translation': [0, 3, 1], 'scale': [.36, .36, .36]},
    'firstperson_righthand': {'rotation': [0, -90, 25], 'translation': [1.13, 3.2, 1.13], 'scale': [.52, .52, .52]}, 'firstperson_lefthand': {'rotation': [0, 90, -25], 'translation': [1.13, 3.2, 1.13], 'scale': [.52, .52, .52]}}}
for name in ('diaper', 'used_diaper', 'pacifier', 'rattle', 'teether', 'bodysuit', 'tutu', 'tights', 'sundress', 'overalls', 'warm_hat', 'rubber_boots'):
    tex = lambda p: {'layer0': f'iamababymod:item/{parts(name, p)}_base', 'layer1': f'iamababymod:item/{parts(name, p)}_panel', 'layer2': f'iamababymod:item/{name}_{p}'}
    put(A/f'models/item/{name}.json', {'parent': 'minecraft:item/handheld' if name == 'rattle' else 'minecraft:item/generated', 'textures': tex('clouds'), **(SMALL if name == 'teether' else {}),
        'overrides': [{'predicate': {'iamababymod:pattern': at(i)}, 'model': f'iamababymod:item/{name}_{p}'} for i, p in enumerate(LOOKS) if i]})
    for p in LOOKS[1:]:
        put(A/f'models/item/{name}_{p}.json', {'parent': 'minecraft:item/handheld' if name == 'rattle' else 'minecraft:item/generated', 'textures': tex(p), **(SMALL if name == 'teether' else {})})
for name in ('empty_baby_bottle', 'baby_bottle'):
    put(A/f'models/item/{name}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'iamababymod:item/{name}'},
        'overrides': [{'predicate': {'iamababymod:pattern': at(LOOKS.index(h))}, 'model': f'iamababymod:item/{name}_{h}'} for h in HEROES]})
    for h in HEROES:
        put(A/f'models/item/{name}_{h}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'iamababymod:item/{name}_{h}'}})
for h in HEROES:  # соска на лице игрока: без сосочка
    put(A/f'models/item/worn_pacifier_{h}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'iamababymod:item/worn_pacifier_{h}_base', 'layer1': f'iamababymod:item/worn_pacifier_{h}'}})
put(A/'models/item/catalog.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'iamababymod:item/catalog'}})
put(A/'models/item/nanny_spawn_egg.json', {'parent': 'minecraft:item/template_spawn_egg'})

def el(a, b, faces, rot=None):
    """faces: грань -> (текстура, uv или None, красить ли)"""
    out = {'from': a, 'to': b, 'faces': {}}
    if rot: out['rotation'] = rot
    for f, (t, uv, tint) in faces.items():
        out['faces'][f] = {**({'uv': uv} if uv else {}), 'texture': '#' + t, **({'tintindex': 0} if tint else {})}
    return out
ALL = 'north south east west up down'.split()
SIDES = 'north south east west'.split()
FACING = (('north', 0), ('east', 90), ('south', 180), ('west', 270))

# Пачка: мягкий пакет с откинутым верхом, внутри столько сложенных подгузников, сколько показывает fill
H, e = 7.5, 0.02
F, S_ = [0, 0, 10, 7.5], [0, 0, 8, 7.5]
bag = [el([3, 0, 4], [13, H, 12], {**{f: ('front_tint', F, True) for f in ('north', 'south')}, **{f: ('side_tint', S_, True) for f in ('east', 'west')}, 'down': ('flap', [0, 0, 10, 8], True)}),
       el([3-e, 0, 4-e], [13+e, H, 12+e], {**{f: ('front', F, False) for f in ('north', 'south')}, **{f: ('side', S_, False) for f in ('east', 'west')}})]
inside = lambda f: {f: ('inside', [0, 0, 8, 7], False), 'up': ('inside', [0, 0, 8, 1], False)}
bag += [el([3, 0.2, 4], [13, H, 4.3], inside('south')), el([3, 0.2, 11.7], [13, H, 12], inside('north')),
        el([3, 0.2, 4], [3.3, H, 12], inside('east')), el([12.7, 0.2, 4], [13, H, 12], inside('west')),
        el([3.2, 0.2, 4.2], [12.8, 0.6, 11.8], {'up': ('inside', [0, 0, 8, 7], False)}),
        el([3, H, 11.8], [13, H + 3, 12], {'north': ('flap', [0, 0, 10, 3], True), 'south': ('flap', [0, 0, 10, 3], True), 'up': ('flap', [0, 0, 10, 0.5], True)},
           {'origin': [8, H, 12], 'axis': 'x', 'angle': 22.5})]
def folded(i):
    x, top = 3.45 + i * 2.3, 8.3 + (0.35 if i % 2 else 0)
    a, b = [x, 0.6, 4.6], [x + 2.2, top, 11.4]
    side, up = [0, 0, 7, 7.7], [0, 0, 2.25, 7]
    grow = lambda d: ([a[0] - d, a[1], a[2] - d], [b[0] + d, b[1] + d, b[2] + d])
    return [el(a, b, {**{f: ('folded', [0, 0, 2.25, 7.7], False) for f in ('north', 'south')}, **{f: ('folded', side, False) for f in ('east', 'west')}, 'up': ('folded', up, False)}),
            el(*grow(e), {'up': ('folded_tint', up, True)})]
# В инвентаре пачка повёрнута картинкой к игроку
PACK_VIEW = {'gui': {'rotation': [22, 158, 0], 'translation': [0, 2.2, 0], 'scale': [0.95, 0.95, 0.95]}}
for fill in range(1, 5):
    put(A/f'models/block/diaper_pack_{fill}.json', {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'gui_light': 'front', 'display': PACK_VIEW,
        'textures': {'front_tint': 'iamababymod:block/diaper_pack_front_tint', 'side_tint': 'iamababymod:block/diaper_pack_side_tint', 'front': 'iamababymod:block/diaper_pack_front_clouds',
                     'side': 'iamababymod:block/diaper_pack_side_clouds', 'flap': 'iamababymod:block/diaper_pack_flap', 'inside': 'iamababymod:block/diaper_pack_inside',
                     'folded': 'iamababymod:block/folded_diaper', 'folded_tint': 'iamababymod:block/folded_diaper_tint', 'particle': 'iamababymod:block/folded_diaper'},
        'elements': bag + [x for i in range(fill) for x in folded(i)]})
    for p in PATTERNS:
        put(A/f'models/block/diaper_pack_{fill}_{p}.json', {'parent': f'iamababymod:block/diaper_pack_{fill}',
            'textures': {'front': f'iamababymod:block/diaper_pack_front_{p}', 'side': f'iamababymod:block/diaper_pack_side_{p}'}})

# ---- Пачки персонажей: своя форма у каждой ----
C = {n: i for i, n in enumerate('white pink rose peach cream black navy orange sky blue lilac gold mint coral green silver'.split())}
def b(x, y, z, w, h, d, c, rot=None):
    u, v = C[c] % 4 * 4, C[c] // 4 * 4
    side = lambda p, q: ('c', [u, v, u + min(p, 4), v + min(q, 4)], False)
    r = lambda n: round(n, 3)
    return el([r(x), r(y), r(z)], [r(x + w), r(y + h), r(z + d)], {'north': side(w, h), 'south': side(w, h), 'east': side(d, h), 'west': side(d, h), 'up': side(w, d), 'down': side(w, d)}, rot)
def tilt(x, y, z, axis, angle): return {'origin': [x, y, z], 'axis': axis, 'angle': angle}
SIZE = {'bunny': (10, 7.5, 8), 'kitty': (11, 8, 8), 'panda': (10.5, 8, 9), 'penguin': (10, 9.5, 8), 'whale': (10.5, 7.5, 9), 'unicorn': (10, 8, 8), 'dino': (11, 8, 8), 'astro': (10, 9.5, 8), 'strawberry': (10, 8, 8), 'octopus': (10.5, 8, 9)}
def body(W, H, D, tub):
    x0, x1, z0, z1 = 8 - W/2, 8 + W/2, 8 - D/2, 8 + D/2
    F, S = [0, 0, W, H], [0, 0, D, H]
    ft, st = [0, 0, 10, 7.5], [0, 0, 8, 7.5]
    ins = lambda f: {f: ('inside', [0, 0, 8, 7], False), 'up': ('inside', [0, 0, 8, 1], False)}
    out = [el([x0, 0, z0], [x1, H, z1], {'north': ('front_tint', ft, True), 'south': ('front_tint', ft, True), 'east': ('side_tint', st, True), 'west': ('side_tint', st, True), 'down': ('flap', [0, 0, W, D], True)}),
           el([x0-e, 0, z0-e], [x1+e, H, z1+e], {'north': ('front', F, False), 'east': ('side', S, False), 'west': ('side', S, False), 'south': ('side', [0, 0, 8, H], False)}),
           el([x0, .2, z0], [x1, H, z0+.3], ins('south')), el([x0, .2, z1-.3], [x1, H, z1], ins('north')), el([x0, .2, z0], [x0+.3, H, z1], ins('east')), el([x1-.3, .2, z0], [x1, H, z1], ins('west')),
           el([x0+.2, .2, z0+.2], [x1-.2, .6 + max(0, H-7.5), z1-.2], {'up': ('inside', [0, 0, 8, 7], False)})]
    if tub:  # скруглённые бока
        for a in (x0 - .8, x1):
            out.append(el([a, 0, z0+1.2], [a+.8, H-.6, z1-1.2], {**{f: ('side_tint', st, True) for f in ('north', 'south', 'east', 'west')}, 'up': ('flap', [0, 0, 1, 6], True), 'down': ('flap', [0, 0, 1, 6], True)}))
    return out
def lid(W, H, D, h, angle=22.5, deep=.4):
    x0, x1, z1 = 8 - W/2, 8 + W/2, 8 + D/2
    return el([x0, H, z1-.2], [x1, H+h, z1-.2+deep], {f: ('flap', [0, 0, 10, 3], True) for f in ALL}, tilt(8, H, z1, 'x', angle))
def handle(x0, x1, y, h, cols):
    n = len(cols); w = (x1 - x0 + .8) / n
    return [b(x0-.6, y-2, 7.4, .7, h+2, 1.2, cols[0]), b(x1-.1, y-2, 7.4, .7, h+2, 1.2, cols[-1])] + [b(x0-.6 + i*w*1.033, y+h, 7.4, w*1.033, .8, 1.2, c) for i, c in enumerate(cols)]
def details(h, W, H, D):
    x0, x1, z0, z1 = 8 - W/2, 8 + W/2, 8 - D/2, 8 + D/2
    if h == 'bunny':
        return [lid(W, H, D, 2.4), b(4.3, H-.3, z0-.15, 2.4, 5.2, .8, 'white', tilt(5.5, H, z0, 'z', 0)), b(4.9, H+.2, z0-.3, 1.2, 4, .2, 'pink'),
                b(9.3, H-.3, z0-.15, 2.4, 3.2, .8, 'white'), b(9.9, H+.2, z0-.3, 1.2, 2.7, .2, 'pink'), b(9.3, H+2.6, z0-1.6, 2.4, .8, 2.2, 'white'), b(9.3, H+.9, z0-1.6, 2.4, 2, .7, 'white'),
                b(4, 0, z0-1.2, 2.6, 1.3, 1.3, 'white'), b(9.4, 0, z0-1.2, 2.6, 1.3, 1.3, 'white'), b(4.7, .3, z0-1.3, 1.2, .7, .2, 'pink'), b(10.1, .3, z0-1.3, 1.2, .7, .2, 'pink'), b(6.6, 1, z1, 2.8, 2.8, 2, 'white')]
    if h == 'kitty':
        ears = []
        for s in (0, 1):
            m = lambda x, w: 16 - x - w if s else x
            ears += [b(m(x0+.1, 3.4), H-.2, z0-.1, 3.4, 1.2, .8, 'peach'), b(m(x0+.4, 2.5), H+1, z0-.1, 2.5, 1, .8, 'peach'), b(m(x0+.6, 1.4), H+2, z0-.1, 1.4, .9, .8, 'orange'), b(m(x0+.9, 1.6), H, z0-.25, 1.6, 1.4, .2, 'pink')]
        return ears + [lid(W, H, D, 5, 22.5, .6), b(4, 0, z0-1, 2.4, 1.2, 1.1, 'cream'), b(9.6, 0, z0-1, 2.4, 1.2, 1.1, 'cream'),
                       b(x1, .4, z1-2, 2.2, 1.2, 1.2, 'peach'), b(x1+1.2, 1.6, z1-2, 1.2, 3.2, 1.2, 'peach'), b(x1+1.2, 4.8, z1-2, 1.2, 1.4, 1.2, 'orange')]
    if h == 'panda':
        out = [lid(W, H, D, 2.6)]
        for s in (0, 1):
            m = lambda x, w: 16 - x - w if s else x
            out += [b(m(x0-.3, 3.2), H-.4, z0-.1, 3.2, 1.9, .9, 'black'), b(m(x0+.2, 2.2), H+1.5, z0-.1, 2.2, .7, .9, 'black'), b(m(x0+.5, 1.6), H+.1, z0-.25, 1.6, 1.1, .2, 'pink'), b(m(x0-.4, 2.4), 0, z0-1.2, 2.4, 1.7, 1.3, 'black'), b(m(x0+.3, 1), .5, z0-1.35, 1, .7, .2, 'pink')]
        return out + [b(x1+.2, 1.5, z0+.8, .8, 7.5, .8, 'green'), b(x1+.1, 4.2, z0+.7, 1, .3, 1, 'mint'), b(x1+.1, 6.8, z0+.7, 1, .3, 1, 'mint'), b(x1+.8, 8, z0+.6, 1.7, .7, 1.1, 'green')]
    if h == 'penguin':
        return [lid(W, H, D, 2), b(6.9, 4.3, z0-1.2, 2.2, .9, 1.2, 'orange'), b(3.6, 0, z0-1.5, 3, .8, 1.7, 'orange'), b(9.4, 0, z0-1.5, 3, .8, 1.7, 'orange'),
                b(x0-.8, 2, 6, .8, 5.4, 3.4, 'navy', tilt(x0, 7.4, 8, 'z', -22.5)), b(x1, 2, 6, .8, 5.4, 3.4, 'navy', tilt(x1, 7.4, 8, 'z', 22.5)),
                b(7.2, H-.1, z0-.1, .6, 1.5, .6, 'navy', tilt(8, H, z0, 'z', 22.5)), b(8.2, H-.1, z0-.1, .6, 1.5, .6, 'navy', tilt(8, H, z0, 'z', -22.5))]
    if h == 'whale':
        return [b(6.2, 1, z1, 3.6, 3.4, 2, 'blue'), b(6.8, 2.8, z1+1.6, 2.4, 2.4, 1.4, 'blue'), b(3.8, 5, z1+1.4, 3.6, 1, 2, 'blue', tilt(8, 5, z1+2, 'z', -22.5)), b(8.6, 5, z1+1.4, 3.6, 1, 2, 'blue', tilt(8, 5, z1+2, 'z', 22.5)),
                b(x0-2.2, 1.2, 6.5, 2, .8, 2.6, 'blue', tilt(x0, 2, 8, 'z', 22.5)), b(x1+.2, 1.2, 6.5, 2, .8, 2.6, 'blue', tilt(x1, 2, 8, 'z', -22.5)),
                b(7.6, H-.2, z0, .8, 2.6, .7, 'sky'), b(6, H+2.4, z0, 1.8, .7, .7, 'sky'), b(8.2, H+2.4, z0, 1.8, .7, .7, 'sky'), b(5.4, H+1.3, z0, .8, 1.5, .7, 'white'), b(9.8, H+1.3, z0, .8, 1.5, .7, 'white'), lid(W, H, D, 1.6)]
    if h == 'unicorn':
        return handle(x0, x1, H, 5, ['pink', 'peach', 'gold', 'mint', 'sky', 'lilac']) + [b(7, H-.3, z0-.5, 2, 1.6, 1.2, 'gold'), b(7.3, H+1.3, z0-.4, 1.4, 1.5, 1, 'peach'), b(7.6, H+2.8, z0-.3, .8, 1.6, .8, 'gold'),
                b(3.6, H-.2, z0-.1, 1.8, 2, .8, 'white'), b(10.6, H-.2, z0-.1, 1.8, 2, .8, 'white'), b(4, H, z0-.25, 1, 1.2, .2, 'pink'), b(11, H, z0-.25, 1, 1.2, .2, 'pink'),
                b(x0-.5, H-3.4, z0-.4, 1.4, 3.8, 1.4, 'sky'), b(x0-.7, H-6, z0-.4, 1.4, 2.8, 1.4, 'lilac'), b(7.2, 3.5, z1, 1.6, 2, 1.2, 'pink'), b(7, .8, z1+.6, 2, 3, 1.2, 'lilac')]
    if h == 'dino':
        sp = lambda x, y, z: [b(x-.9, y, z, 1.8, 1, .8, 'coral'), b(x-.45, y+1, z, .9, .9, .8, 'coral')]
        return [lid(W, H, D, 3)] + sp(4.4, H-.2, z0) + sp(8, H+.1, z0) + sp(11.6, H-.2, z0) + [b(6, 0, z1, 4, 3, 1.6, 'mint'), b(6.6, 0, z1+1.6, 2.8, 2, 1.4, 'mint'), b(7.2, 0, z1+3-.1, 1.6, 1.1, 1, 'mint'), b(7.5, 3, z1+.2, 1, 1.2, 1, 'coral'), b(7.6, 2, z1+1.7, .8, .9, .8, 'coral'),
                b(3.2, 0, z0-1.2, 2.8, 1.3, 1.3, 'mint'), b(10, 0, z0-1.2, 2.8, 1.3, 1.3, 'mint')] + [b(x, 0, z0-1.45, .5, .5, .3, 'white') for x in (3.5, 4.4, 5.3, 10.3, 11.2, 12.1)]
    if h == 'astro':
        return [lid(W, H, D, 1.8), b(x0-1.5, 2.2, 6.4, 1.5, 5.6, 3.2, 'silver'), b(x1, 2.2, 6.4, 1.5, 5.6, 3.2, 'silver'), b(x0-1.2, 7.8, 7, 1, .9, 2, 'coral'), b(x1+.2, 7.8, 7, 1, .9, 2, 'coral'),
                b(x0-1.1, 1.2, 7, .9, 1, 2, 'orange'), b(x1+.2, 1.2, 7, .9, 1, 2, 'orange'), b(4.2, H-.1, z0, .5, 2.6, .5, 'silver'), b(3.8, H+2.4, z0-.4, 1.3, 1.3, 1.3, 'gold'), b(11.3, H-.1, z0, .5, 1.8, .5, 'silver'), b(10.9, H+1.6, z0-.4, 1.3, 1.3, 1.3, 'coral'),
                b(3.6, 0, z0-1, 2.8, 1.2, 1.1, 'silver'), b(9.6, 0, z0-1, 2.8, 1.2, 1.1, 'silver')]
    if h == 'strawberry':
        leaves = []
        for i, x in enumerate((3, 5, 7, 9, 11)):
            leaves += [b(x, H-(1.6 if i % 2 == 0 else 2.6), z0-.5, 1.9, 1.9 if i % 2 == 0 else 2.9, .5, 'green'), b(x, H-(1.6 if i % 2 == 0 else 2.6), z1, 1.9, 1.9 if i % 2 == 0 else 2.9, .5, 'green')]
        for z in (4.2, 6.6, 9): leaves += [b(x0-.5, H-2, z, .5, 2.3, 2.2, 'green'), b(x1, H-2, z, .5, 2.3, 2.2, 'green')]
        return leaves + handle(x0, x1, H, 4.6, ['green', 'mint', 'green']) + [b(9.6, H+5.2, 6.6, 2.4, .8, 1.6, 'pink'), b(10.4, H+5.2, 6, .8, 1, 2.8, 'white')]
    legs = []
    for x in (2.4, 5.4, 8.4, 11.4):
        legs += [b(x, 0, z0-1.5, 2.2, 1.6, 1.6, 'lilac'), b(x+.3, 0, z0-2.3, 1.6, .9, .9, 'pink'), b(x, 0, z1-.1, 2.2, 1.6, 1.6, 'lilac')]
    return legs + [lid(W, H, D, 2.2), b(x0-2.1, 0, 7, 1.6, 1.6, 2.2, 'lilac'), b(x1+.5, 0, 7, 1.6, 1.6, 2.2, 'lilac'), b(9.6, H-.2, z0-.4, 1.7, 1.5, .9, 'pink'), b(12, H-.2, z0-.4, 1.7, 1.5, .9, 'pink'), b(11.2, H, z0-.6, .9, 1, 1.1, 'rose')]
HERO_VIEW = {'gui': {'rotation': [18, 158, 0], 'translation': [0, 1.2, 0], 'scale': [0.8, 0.8, 0.8]}}
for h in HEROES:
    up = SIZE[h][1] - 7.5
    shell = body(*SIZE[h], h in ('panda', 'whale', 'octopus')) + details(h, *SIZE[h])
    for fill in range(1, 5):
        inner = json.loads(json.dumps([x for i in range(fill) for x in folded(i)]))
        for x in inner:
            x['from'][1] = round(x['from'][1] + up, 3); x['to'][1] = round(x['to'][1] + up, 3)
        put(A/f'models/block/diaper_pack_{fill}_{h}.json', {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'gui_light': 'front', 'display': HERO_VIEW,
            'textures': {'front_tint': 'iamababymod:block/diaper_pack_front_tint', 'side_tint': 'iamababymod:block/diaper_pack_side_tint', 'front': f'iamababymod:block/diaper_pack_front_{h}', 'side': f'iamababymod:block/diaper_pack_side_{h}',
                         'flap': 'iamababymod:block/diaper_pack_flap', 'inside': 'iamababymod:block/diaper_pack_inside', 'folded': 'iamababymod:block/folded_diaper', 'folded_tint': 'iamababymod:block/folded_diaper_tint', 'c': 'iamababymod:block/pack_colors', 'particle': 'iamababymod:block/folded_diaper'},
            'elements': shell + inner})
put(A/'blockstates/diaper_pack.json', {'variants': {f'facing={f},fill={n},pattern={p}': {'model': f'iamababymod:block/diaper_pack_{n}_{p}', **({'y': y} if y else {})}
    for f, y in FACING for n in range(1, 5) for p in LOOKS}})
put(A/'models/item/diaper_pack.json', {'parent': 'iamababymod:block/diaper_pack_3_clouds',
    'overrides': [{'predicate': {'iamababymod:pattern': at(i), 'iamababymod:fill': n}, 'model': f'iamababymod:block/diaper_pack_{n}_{p}'}
                  for i, p in enumerate(LOOKS) for n in range(1, 5)]})

# Плюшевый мишка сидит лицом к игроку
whole = lambda t, w, h, d: {'north': (t, [0, 0, w, h], False), 'south': (t, [0, 0, w, h], False), 'east': (t, [0, 0, d, h], False), 'west': (t, [0, 0, d, h], False), 'up': (t, [0, 0, w, d], False), 'down': (t, [0, 0, w, d], False)}
def cube(x, y, z, w, h, d, t, front=None, rot=None):
    f = whole(t, w, h, d)
    if front: f['north'] = (front, [0, 0, w, h], False)
    return el([x, y, z], [x + w, y + h, z + d], f, rot)
TEDDY = {'parent': 'minecraft:block/block', 'gui_light': 'front', 'display': {'gui': {'rotation': [15, 205, 0], 'translation': [0, 2.2, 0], 'scale': [1.05, 1.05, 1.05]},
    'firstperson_righthand': {'rotation': [0, 200, 0], 'translation': [0, 5, 0], 'scale': [0.8, 0.8, 0.8]}, 'firstperson_lefthand': {'rotation': [0, 160, 0], 'translation': [0, 5, 0], 'scale': [0.8, 0.8, 0.8]},
    'thirdperson_righthand': {'rotation': [75, 0, 0], 'translation': [0, 3, 2], 'scale': [0.6, 0.6, 0.6]}},
    'textures': {'fur': 'iamababymod:block/teddy_fur', 'light': 'iamababymod:block/teddy_light', 'face': 'iamababymod:block/teddy_face', 'bow': 'iamababymod:block/teddy_bow', 'particle': 'iamababymod:block/teddy_fur'},
    'elements': [cube(5.5, 0, 6.5, 5, 5, 4, 'fur'), cube(6.25, 0.6, 6.3, 3.5, 3.6, 0.3, 'light'),
                 cube(5, 5, 6, 6, 5, 5, 'fur', 'face'), cube(4.4, 8.6, 7.6, 2, 2.2, 1.2, 'fur', 'light'), cube(9.6, 8.6, 7.6, 2, 2.2, 1.2, 'fur', 'light'),
                 cube(4.4, 0, 3.4, 2.4, 2.2, 4, 'fur', 'light'), cube(9.2, 0, 3.4, 2.4, 2.2, 4, 'fur', 'light'),
                 cube(4.1, 2, 6.2, 1.6, 3, 2.2, 'fur', None, {'origin': [5, 5, 7.5], 'axis': 'x', 'angle': 22.5}), cube(10.3, 2, 6.2, 1.6, 3, 2.2, 'fur', None, {'origin': [11, 5, 7.5], 'axis': 'x', 'angle': 22.5}),
                 cube(6, 4.4, 5.6, 1.6, 1.3, 0.6, 'bow'), cube(8.4, 4.4, 5.6, 1.6, 1.3, 0.6, 'bow'), cube(7.5, 4.6, 5.4, 1, 0.9, 0.6, 'bow')]}
put(A/'models/block/teddy_bear.json', TEDDY)
put(A/'models/item/teddy_bear.json', {'parent': 'iamababymod:block/teddy_bear', 'overrides': [{'predicate': {'iamababymod:squeezed': 0.5}, 'model': 'iamababymod:item/teddy_bear_squeezed'}]})
squish = lambda x, y, z: [round(8 + (x - 8) * 1.28, 3), round(y * 0.66 + 1, 3), round(8 + (z - 8) * 1.12, 3)]
bear = json.loads(json.dumps(TEDDY))
for e in bear['elements']:
    e['from'], e['to'] = squish(*e['from']), squish(*e['to']); e.pop('rotation', None)
put(A/'models/item/teddy_bear_squeezed.json', bear)
# Ночник: облачко с мордочкой на подставке
for name, glow in (('night_light', True), ('night_light_off', False)):
    parts = [cube(5, 0, 5.5, 6, 1.5, 5, 'base'), cube(4, 1.5, 6, 8, 5, 4, 'glow'), cube(3, 2.2, 6.5, 1, 3, 3, 'glow'), cube(12, 2.2, 6.5, 1, 3, 3, 'glow'), cube(5.5, 6.5, 6.5, 5, 1.6, 3, 'glow')]
    for q in parts[1:]:
        if glow: q['shade'] = False; q['neoforge_data'] = {'block_light': 15, 'sky_light': 15}
    put(A/f'models/block/{name}.json', {'parent': 'minecraft:block/block', 'gui_light': 'front', 'display': {'gui': {'rotation': [15, 205, 0], 'translation': [0, 3, 0], 'scale': [1, 1, 1]}}, 'textures': {'base': 'iamababymod:block/night_light_base', 'glow': 'iamababymod:block/night_light_glow', 'particle': 'iamababymod:block/night_light_base'}, 'elements': parts})
put(A/'blockstates/night_light.json', {'variants': {f'facing={f},lit={l}': {'model': 'iamababymod:block/night_light' + ('' if l == 'true' else '_off'), **({'y': y} if y else {})} for f, y in FACING for l in ('true', 'false')}})
put(A/'models/item/night_light.json', {'parent': 'iamababymod:block/night_light'})

# ---- Кроватки: изножье и изголовье, у каждой свои фигурки; предмет — обе половины сразу ----
WOODS = {'moon': 'birch', 'forest': 'oak', 'sea': 'birch', 'rocket': 'spruce'}
def crib(kind):
    """Возвращает (изножье, изголовье). Север — изголовье. w — доски, c — палитра pack_colors."""
    w = lambda x, y, z, a, h, d, rot=None: cube(x, y, z, a, h, d, 'w', None, rot)
    sheet, pillow, rail = {'moon': ('navy', 'cream', 'lilac'), 'forest': ('mint', 'cream', 'green'), 'sea': ('sky', 'white', 'blue'), 'rocket': ('coral', 'white', 'silver')}[kind]
    foot = [w(0, 3, 0, 16, 2, 15), b(1, 5, 0, 14, 4, 15, 'white'), b(.7, 8.2, 0, 14.6, 1.1, 14.6, sheet), w(0, 0, 14, 2, 14, 2), w(14, 0, 14, 2, 14, 2), w(2, 4, 14.6, 12, 9, 1)]
    head = [w(0, 3, 1, 16, 2, 15), b(1, 5, 1, 14, 4, 15, 'white'), b(.7, 8.2, 9, 14.6, 1.1, 7, sheet), b(3, 9, 2, 10, 1.6, 5, pillow), w(0, 0, 0, 2, 17, 2), w(14, 0, 0, 2, 17, 2), w(2, 4, .4, 12, 13, 1)]
    for part, z0, z1 in ((foot, 0, 14), (head, 2, 16)):  # бортики с перекладинками
        for x in (0, 15):
            part.append(b(x, 12.2, z0, 1, 1, z1 - z0, rail)); part.append(b(x, 5, z0, 1, .8, z1 - z0, rail))
            part += [b(x + .2, 5.8, z0 + 1.4 + i * 3.3, .6, 6.4, .9, 'white') for i in range(4)]
    if kind == 'moon':  # полумесяц в изголовье, звёздочки на одеяле
        head += [b(5, 17, .3, 6, 1.4, 1.2, 'gold'), b(4, 18.4, .3, 2.6, 4, 1.2, 'gold'), b(5, 22.4, .3, 6, 1.4, 1.2, 'gold'), b(9.6, 21.4, .3, 1.6, 1, 1.2, 'gold'), b(9.6, 18.4, .3, 1.6, 1, 1.2, 'gold'), b(8.4, 19.6, .5, 1.4, 1.4, .8, 'white')]
        foot += [b(x, 9.3, z, 1.5, .12, 1.5, 'gold') for x, z in ((3, 2), (10, 4), (6, 8), (12, 11), (3, 12))]
    elif kind == 'forest':  # ушки-листики, грибок и ёжик
        head += [b(1, 16.5, -.2, 14, 1.6, 2.4, 'green'), b(2.4, 18, 0, 4, 2, 2, 'mint'), b(9.4, 18, 0, 4, 2.6, 2, 'green'), b(7, 18, .4, 1.4, 2, 1.2, 'cream'), b(5.9, 20, -.1, 3.6, 1.6, 2.2, 'rose'), b(6.8, 21.6, .3, 1.8, .6, 1.4, 'rose')]
        foot += [b(2, 13, 14.2, 12, 1.2, 1.8, 'green')] + [b(x, 9.3, z, 2, .12, 1, 'green') for x, z in ((3, 3), (9, 2), (6, 7), (11, 10), (3, 12))]
    elif kind == 'sea':  # волна, ракушка и рыбки
        head += [b(1.5, 17, .3, 3, 2, 1.2, 'blue'), b(4.5, 17, .3, 3, 3.2, 1.2, 'sky'), b(7.5, 17, .3, 3, 2, 1.2, 'blue'), b(10.5, 17, .3, 3, 3.2, 1.2, 'sky'), b(7, 19, .1, 3.4, 2.4, 1.6, 'pink'), b(7.6, 21.4, .3, 2.2, .8, 1.2, 'peach')]
        foot += [b(2, 13, 14.4, 4, 1.4, 1.2, 'sky'), b(6, 13, 14.4, 4, 2, 1.2, 'blue'), b(10, 13, 14.4, 4, 1.4, 1.2, 'sky')] + [y for x, z in ((3, 3), (9, 6), (4, 10)) for y in (b(x, 9.3, z, 2.4, .12, 1.4, 'orange'), b(x + 2.4, 9.3, z - .2, .9, .12, 1.8, 'orange'))]
    else:  # нос ракеты, сопла и иллюминаторы
        head += [b(3, 17, .1, 10, 3, 1.6, 'white'), b(4.6, 20, .2, 6.8, 2.4, 1.4, 'white'), b(6.2, 22.4, .3, 3.6, 2.2, 1.2, 'rose'), b(7.2, 24.6, .4, 1.6, 1.4, 1, 'rose'), b(6.6, 18, -.1, 2.8, 2.8, .4, 'sky'), b(6.6, 18, 1.5, 2.8, 2.8, .4, 'sky')]
        foot += [b(2.5, 5, 15.4, 3, 3, .6, 'silver'), b(10.5, 5, 15.4, 3, 3, .6, 'silver'), b(3.2, 5.7, 15.7, 1.6, 1.6, .3, 'orange'), b(11.2, 5.7, 15.7, 1.6, 1.6, .3, 'orange')] + [b(x, 9.3, z, 1.4, .12, 1.4, 'white') for x, z in ((3, 3), (10, 5), (5, 9), (11, 12))]
    return foot, head
CTEX = lambda kind: {'w': f'minecraft:block/{WOODS[kind]}_planks', 'c': 'iamababymod:block/pack_colors', 'particle': f'minecraft:block/{WOODS[kind]}_planks'}
def shift(parts, dz):
    out = json.loads(json.dumps(parts))
    for x in out: x['from'][2] = round(x['from'][2] + dz, 3); x['to'][2] = round(x['to'][2] + dz, 3)
    return out
CRIB_VIEW = {'gui': {'rotation': [28, 215, 0], 'translation': [0, .6, 0], 'scale': [.47, .47, .47]}, 'ground': {'scale': [.3, .3, .3], 'translation': [0, 2, 0]}, 'fixed': {'scale': [.45, .45, .45]},
             'thirdperson_righthand': {'rotation': [30, 160, 0], 'translation': [0, 3, 0], 'scale': [.3, .3, .3]}, 'firstperson_righthand': {'rotation': [20, 150, 0], 'translation': [0, 3, 0], 'scale': [.35, .35, .35]}}
# Мобиль: стойка от изголовья (часть кроватки) и крутящиеся игрушки (рисует MobileRenderer)
put(A/'models/block/crib_mobile_arm.json', {'parent': 'minecraft:block/block', 'textures': {'w': 'minecraft:block/birch_planks', 'particle': 'minecraft:block/birch_planks'},
    'elements': [cube(13.4, 13, -.1, 1, 18, 1, 'w'), cube(8, 30, -.1, 5.6, 1, 1, 'w'), cube(7.6, 30, .4, .8, .8, 9.4, 'w')]})
def toys(kind):
    string = lambda x, z, y: b(x - .1, y, z - .1, .2, 1 - y, .2, 'silver')
    at = [(2.5, 8), (13.5, 8), (8, 2.5), (8, 13.5)]
    out = [b(2, 1, 7.6, 12, .6, .8, 'cream'), b(7.6, 1, 2, .8, .6, 12, 'cream'), b(7.2, .8, 7.2, 1.6, 1.4, 1.6, 'gold')]
    for i, (x, z) in enumerate(at):
        y = -3 - i % 2 * 1.4; out.append(string(x, z, y))
        if kind == 'moon':
            out += [b(x-1.2, y-2.4, z-.4, 2.4, 2.4, .8, 'gold'), b(x-.4, y-3.1, z-.35, .8, 3.8, .7, 'gold'), b(x-1.9, y-1.6, z-.35, 3.8, .8, .7, 'gold')] if i % 2 else [b(x-1.4, y-3, z-.4, 1.2, 3, .8, 'lilac'), b(x-.4, y-3, z-.4, 1.6, .8, .8, 'lilac'), b(x-.4, y-.8, z-.4, 1.6, .8, .8, 'lilac')]
        elif kind == 'forest':
            out += [b(x-.5, y-2.8, z-.5, 1, 1.4, 1, 'cream'), b(x-1.4, y-1.4, z-1.4, 2.8, 1.4, 2.8, 'rose')] if i % 2 else [b(x-1.3, y-2.6, z-.3, 2.6, 2, .6, 'green'), b(x-.7, y-.8, z-.3, 1.4, .8, .6, 'mint')]
        elif kind == 'sea':
            out += [b(x-1.5, y-2, z-.5, 2.6, 2, 1, 'orange'), b(x+1.1, y-2.3, z-.3, .9, 2.6, .6, 'coral'), b(x-1.1, y-1, z-.6, .4, .4, 1.2, 'black')] if i % 2 else [b(x-1.2, y-2, z-1.2, 2.4, 2, 2.4, 'lilac')] + [b(x+k, y-3.4, z-.4, .6, 1.4, .8, 'lilac') for k in (-1.2, -.3, .6)]
        else:
            out += [b(x-.8, y-3, z-.8, 1.6, 3, 1.6, 'white'), b(x-.5, y, z-.5, 1, .9, 1, 'rose'), b(x-1.4, y-3.2, z-.3, 2.8, 1, .6, 'rose')] if i % 2 else [b(x-1.2, y-2.4, z-1.2, 2.4, 2.4, 2.4, 'peach'), b(x-2.1, y-1.4, z-2.1, 4.2, .4, 4.2, 'gold')]
    return out
for kind in WOODS:
    foot, head = crib(kind); base = {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'textures': CTEX(kind)}
    put(A/f'models/block/crib_{kind}_foot.json', {**base, 'elements': foot}); put(A/f'models/block/crib_{kind}_head.json', {**base, 'elements': head})
    put(A/f'models/item/crib_{kind}.json', {**base, 'gui_light': 'side', 'display': CRIB_VIEW, 'elements': shift(foot, 8) + shift(head, -8)})
    put(A/f'models/block/mobile_{kind}.json', {'textures': {'c': 'iamababymod:block/pack_colors', 'particle': 'iamababymod:block/pack_colors'}, 'elements': toys(kind)})
    turn = lambda y: {'y': y} if y else {}
    put(A/f'blockstates/crib_{kind}.json', {'multipart': [{'when': {'facing': f, 'part': p}, 'apply': {'model': f'iamababymod:block/crib_{kind}_{p}', **turn(y)}} for f, y in FACING for p in ('foot', 'head')]
        + [{'when': {'facing': f, 'part': 'head', 'mobile': 'true'}, 'apply': {'model': 'iamababymod:block/crib_mobile_arm', **turn(y)}} for f, y in FACING]})
put(A/'models/item/mobile.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'iamababymod:item/mobile'}})
# Коврик: клеёнка с мягкими валиками; картинка головой к северу
mat = el([0, 0, 0], [16, 1, 16], {'up': ('m', [0, 0, 16, 16], False), 'down': ('m', [0, 0, 16, 16], False), **{f: ('m', [2, 0, 14, 1], False) for f in SIDES}})
put(A/'models/block/changing_mat.json', {'parent': 'minecraft:block/block', 'textures': {'m': 'iamababymod:block/changing_mat', 'c': 'iamababymod:block/pack_colors', 'particle': 'iamababymod:block/changing_mat'},
    'elements': [mat, b(0, 1, 0, 1.8, 1.2, 16, 'pink'), b(14.2, 1, 0, 1.8, 1.2, 16, 'pink'), b(4, 1, .6, 8, 1, 3, 'white')]})
put(A/'models/item/changing_mat.json', {'parent': 'iamababymod:block/changing_mat', 'display': {'gui': {'rotation': [50, 205, 0], 'translation': [0, 1.5, 0], 'scale': [.68, .68, .68]}}})
put(A/'blockstates/changing_mat.json', {'variants': {f'facing={f}': {'model': 'iamababymod:block/changing_mat', **({'y': y} if y else {})} for f, y in FACING}})

# ---- Детская: манеж, прыгунки, стульчик. Четыре расцветки: основной цвет, потемнее, парный ----
LOOK4 = {'pink': ('pink', 'rose', 'sky'), 'blue': ('sky', 'blue', 'pink'), 'mint': ('mint', 'green', 'gold'), 'lilac': ('lilac', 'navy', 'pink')}
NT = lambda k: {'c': 'iamababymod:block/pack_colors', 'q': f'iamababymod:block/quilt_{k}', 'particle': f'iamababymod:block/quilt_{k}'}
def quilt(x, y, z, w, h, d):
    side = lambda p, q: ('q', [0, 0, min(16, p), min(16, max(.5, q))], False)
    return el([x, y, z], [x + w, y + h, z + d], {'north': side(w, h), 'south': side(w, h), 'east': side(d, h), 'west': side(d, h), 'up': ('q', [0, 0, min(16, w), min(16, d)], False), 'down': ('q', [0, 0, min(16, w), min(16, d)], False)})
def bear(x, y, z, fur='peach', light='cream', s=1.0):
    """Мордочка мишки, смотрит на север; x, y — левый нижний угол, ширина 4s."""
    return [b(x, y, z, 4*s, 3.2*s, 1*s, fur), b(x-.4*s, y+2.5*s, z+.2*s, 1.3*s, 1.3*s, .7*s, fur), b(x+3.1*s, y+2.5*s, z+.2*s, 1.3*s, 1.3*s, .7*s, fur), b(x-.1*s, y+2.8*s, z+.1*s, .7*s, .7*s, .2*s, 'pink'), b(x+3.4*s, y+2.8*s, z+.1*s, .7*s, .7*s, .2*s, 'pink'),
            b(x+1.1*s, y+.3*s, z-.3*s, 1.8*s, 1.3*s, .4*s, light), b(x+1.7*s, y+1.1*s, z-.45*s, .6*s, .45*s, .3*s, 'black'), b(x+.7*s, y+1.7*s, z-.1*s, .5*s, .6*s, .2*s, 'black'), b(x+2.8*s, y+1.7*s, z-.1*s, .5*s, .6*s, .2*s, 'black'),
            b(x+.2*s, y+1*s, z-.08*s, .6*s, .4*s, .1*s, 'rose'), b(x+3.2*s, y+1*s, z-.08*s, .6*s, .4*s, .1*s, 'rose')]
def star(x, y, z, c='gold', d=.8): return [b(x-.5, y-1.5, z, 1, 3, d, c), b(x-1.5, y-.4, z+.02, 3, 1, d-.04, c), b(x-1, y-1.2, z+.01, 2, 1.9, d-.02, c)]
def pen_wall(k):
    """Северный бортик: мягкие валики, круглые столбики с шариками, дуга с мишкой."""
    main, dark, pair = LOOK4[k]
    out = [b(0, 1, .3, 16, 2, 1.6, main), b(0, 12.6, .1, 16, 2.2, 1.7, main), b(0, 14.8, .4, 16, .5, 1.3, dark), b(0, 3, .5, 16, .5, 1.1, 'white')]
    for i, x in enumerate((1.6, 4.4, 10.6, 13.4)): out.append(b(x, 3.5, .6, 1, 9.1, .9, 'white' if i in (0, 3) else pair))
    for x in (0, 14.2): out += [b(x, 0, 0, 1.8, 15.6, 2, 'white'), b(x + .1, 15.6, .2, 1.6, 1.5, 1.6, pair)]
    out += [b(5.4, 4.6, .5, 5.2, 6.4, 1.1, 'cream')] + bear(6.05, 5.8, .3, s=.98)                         # панелька с мишкой
    out += [b(5.9, 5.2, .35, 4.2, .4, .3, dark), b(7.2, 12.2, -.1, 1.6, 1.6, .3, 'gold')]
    out += [b(6.4, 7.8, 1.5, 1.5, 1.5, .3, dark), b(8.1, 7.8, 1.5, 1.5, 1.5, .3, dark), b(6.9, 6.8, 1.5, 2.2, 1.4, .29, dark), b(7.5, 6.1, 1.5, 1, .8, .28, dark)]   # сердечко изнутри
    return out
import random as _r
def pen_balls():
    rng, out = _r.Random(16), []
    for i in range(5):
        for j in range(5):
            c = ['pink', 'sky', 'gold', 'mint', 'lilac', 'white', 'coral'][rng.randrange(7)]; y = rng.random() * 1.6
            x, z = i * 3.15 + rng.random() * .5 - .1, j * 3.15 + rng.random() * .5 - .1
            for w, hh, d in ((3.2, 1.6, 1.6), (1.6, 3.2, 1.6), (1.6, 1.6, 3.2), (2.8, 2.2, 2.2), (2.2, 2.8, 2.2), (2.2, 2.2, 2.8)):   # шарик из шести коробочек
                out.append(b(x + 1.6 - w/2, y + 2 - hh/2, z + 1.6 - d/2, w, hh, d, c))
            for e in out[-6:]: e['shade'] = False                                                  # без граней: кругло
            for f in out[-6:]: f['faces'] = {n: v for n, v in f['faces'].items() if n != 'down'}
            out.append(b(x + .9, y + 3.1, z + .9, .6, .45, .6, 'white'))                        # блик
    return out
def jumper_frame(k):
    main, dark, pair = LOOK4[k]
    out = [quilt(1, 0, 1, 14, .9, 14), b(-1, 0, -1, 18, 1.6, 2, main), b(-1, 0, 15, 18, 1.6, 2, main), b(-1, 0, 1, 2, 1.6, 14, main), b(15, 0, 1, 2, 1.6, 14, main)]
    for x in (-1, 15):
        for z in (-1, 15):
            out += [b(x, 1.6, z, 2, 27, 2, 'white'), b(x - .2, 8, z - .2, 2.4, 1.4, 2.4, pair), b(x - .2, 19, z - .2, 2.4, 1.4, 2.4, main), b(x - .3, 28.6, z - .3, 2.6, 1.2, 2.6, dark), b(x + .7, 29.8, z + .7, .6, 1.4, .6, 'silver')]
    return out
def jumper_seat(k):
    """Кольцо-столик с игрушками и мягкое сиденье. Стоит на высоте пояса, в игре подпрыгивает."""
    main, dark, pair = LOOK4[k]
    out = [b(1, 10.4, 1, 14, 1.6, 2.6, main), b(1, 10.4, 12.4, 14, 1.6, 2.6, main), b(1, 10.4, 3.6, 2.4, 1.6, 8.8, main), b(12.6, 10.4, 3.6, 2.4, 1.6, 8.8, main),
           b(.6, 11.7, .6, 14.8, .6, .8, 'white'), b(.6, 11.7, 14.6, 14.8, .6, .8, 'white'), b(.6, 11.7, 1.4, .8, .6, 13.2, 'white'), b(14.6, 11.7, 1.4, .8, .6, 13.2, 'white')]
    for x in (.1, 14.3):
        for z in (.1, 14.3): out.append(b(x, 10.8, z, 1.6, 1.6, 1.6, dark))
    out += [quilt(3.4, 7.2, 3.4, 9.2, 3.4, .5), quilt(3.4, 7.2, 12.1, 9.2, 3.4, .5), quilt(3.4, 7.2, 3.9, .5, 3.4, 8.2), quilt(12.1, 7.2, 3.9, .5, 3.4, 8.2)]
    out += bear(6.4, 11.9, 1.3, s=.8) + star(3, 13.6, 1.8, 'gold') + [b(2.8, 11.9, 1.95, .4, .4, .4, 'silver')]                          # мишка и звёздочка спереди
    out += [b(11.6, 12, 1.4, 2.2, 1.5, 1.6, 'gold'), b(11.4, 13.2, 1.2, 1.4, 1.3, 1.4, 'gold'), b(10.8, 13.4, 1.6, .7, .4, .7, 'orange'), b(11.6, 13.8, 1.1, .3, .3, .2, 'black')]      # уточка
    for i, c in enumerate(('coral', 'sky', 'mint')): out.append(b(1.4, 12.1, 5 + i * 2, 1.4, 1, 1.4, c))
    for i, c in enumerate(('lilac', 'gold', 'pink')): out.append(b(13.2, 12.1, 5 + i * 2, 1.4, 1, 1.4, c))
    return out
def jumper_toy(k):
    main, dark, pair = LOOK4[k]
    return [b(-.5, -.5, -.5, 1, 1, 1, 'gold'), b(.5, -.3, -.7, 1.8, .7, 1.4, main), b(-2.3, -.3, -.7, 1.8, .7, 1.4, main), b(-.7, -.3, .5, 1.4, .7, 1.8, pair), b(-.7, -.3, -2.3, 1.4, .7, 1.8, pair)]
spring = [b(-.35, i * 2, -.35 + (.2 if i % 2 else -.2), .7, 1.1, .7, 'silver') for i in range(8)] + [b(-.2, 0, -.2, .4, 16, .4, 'white')]
def chair(k):
    main, dark, pair = LOOK4[k]
    out = []
    for x, sx in ((1, -1), (13, 1)):
        for z, sz in ((1, -1), (13.4, 1)):
            out += [b(x, 4, z, 2, 6, 2, 'white'), b(x + sx * .7, 0, z + sz * .7, 2, 4.4, 2, 'white'), b(x + sx * .7 - .2, 0, z + sz * .7 - .2, 2.4, 1, 2.4, dark)]
    out += [b(2.4, 3, 1.4, 11.2, 1.2, 1.4, pair), b(1.4, 5, 2.6, 1.2, 1, 11.2, 'white'), b(13.4, 5, 2.6, 1.2, 1, 11.2, 'white'), b(3, 3.4, -1.6, 10, .8, 3.2, main)]    # перекладины и подножка
    out += [b(1, 9, 2, 14, 1.4, 13, 'white'), quilt(2, 10.4, 3, 12, 1, 10.6)]                                                               # сиденье
    out += [b(1.4, 10.4, 13.4, 13.2, 15, 1.8, 'white'), quilt(2.6, 11.4, 12.6, 10.8, 13, .9), b(2.6, 25.4, 13.5, 10.8, 1.6, 1.6, main)]                      # спинка
    out += [b(1.2, 26, 13.3, 3.4, 3.2, 1.9, 'peach'), b(11.4, 26, 13.3, 3.4, 3.2, 1.9, 'peach'), b(2, 26.8, 13.1, 1.8, 1.7, .3, 'pink'), b(12.2, 26.8, 13.1, 1.8, 1.7, .3, 'pink')]   # ушки
    for x in (0, 14.4): out += [b(x, 10.4, 11.6, 1.6, 5.4, 1.8, 'white'), b(x, 15.6, 1, 1.6, 1.2, 12.4, main)]                                                 # подлокотники
    out += [b(-.6, 16.2, -5, 17.2, 1, 8, 'white'), b(-.6, 17.2, -5, 17.2, .7, .8, main), b(-.6, 17.2, 2.2, 17.2, .5, .8, main), b(-.6, 17.2, -4.2, .8, .7, 6.4, main), b(15.8, 17.2, -4.2, .8, .7, 6.4, main)]   # столик
    out += [b(4.6, 17.2, -4, 6.8, .25, 5.2, 'cream'), b(5.2, 17.3, -3.5, 5.6, .25, 4.2, pair)]                                                               # тарелочка
    out += [b(12.6, 17.2, -2.6, 2, 2.4, 2, pair), b(12.4, 19.4, -2.8, 2.4, .5, 2.4, dark), b(13.2, 19.9, -1.9, .8, .9, .6, 'white'), b(1.6, 17.25, -3.6, .8, .3, 3.2, 'silver'), b(1.2, 17.25, -4, 1.6, .35, 1.4, 'silver')]   # поильник и ложечка
    return out
NVIEW = lambda s, y: {'gui': {'rotation': [24, 215, 0], 'translation': [0, y, 0], 'scale': [s, s, s]}, 'ground': {'scale': [.3, .3, .3], 'translation': [0, 2, 0]}, 'fixed': {'scale': [.45, .45, .45]},
    'thirdperson_righthand': {'rotation': [30, 160, 0], 'translation': [0, 3, 0], 'scale': [.3, .3, .3]}, 'firstperson_righthand': {'rotation': [10, 150, 0], 'translation': [0, 1, 0], 'scale': [.32, .32, .32]}}
turned = lambda y: {'y': y} if y else {}
def face(parts, side):
    """Повернуть детали бортика вокруг середины блока, чтобы собрать картинку предмета."""
    out = json.loads(json.dumps(parts))
    for x in out:
        (ax, ay, az), (bx, by, bz) = x['from'], x['to']
        if side == 'south': x['from'], x['to'] = [16-bx, ay, 16-bz], [16-ax, by, 16-az]
        if side == 'east': x['from'], x['to'] = [16-bz, ay, ax], [16-az, by, bx]
        if side == 'west': x['from'], x['to'] = [az, ay, 16-bx], [bz, by, 16-ax]
        if side == 'south': x['faces']['north'], x['faces']['south'] = x['faces']['south'], x['faces']['north']
    return out
for k in LOOK4:
    base = {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'ambientocclusion': False, 'textures': NT(k)}
    put(A/f'models/block/playpen_floor_{k}.json', {**base, 'elements': [quilt(0, 0, 0, 16, 1, 16)]})
    put(A/f'models/block/playpen_wall_{k}.json', {**base, 'elements': pen_wall(k)})
    put(A/f'models/block/jumper_{k}.json', {**base, 'elements': jumper_frame(k)})
    for part, parts in (('seat', jumper_seat(k)), ('toy', jumper_toy(k)), ('spring', spring)): put(A/f'models/block/jumper_{part}_{k}.json', {'textures': NT(k), 'elements': parts})
    put(A/f'models/block/high_chair_{k}.json', {**base, 'elements': chair(k)})
base = {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'gui_light': 'side', 'ambientocclusion': False, 'textures': NT('pink')}
put(A/'models/block/playpen_balls.json', {**base, 'elements': pen_balls()})
put(A/'models/item/playpen.json', {**base, 'display': NVIEW(.6, 0), 'elements': [quilt(0, 0, 0, 16, 1, 16)] + pen_balls() + [e for s in ('north', 'south', 'east', 'west') for e in face(pen_wall('pink'), s)]})
def lift(parts, x, y, z):
    out = json.loads(json.dumps(parts))
    for e in out: e['from'] = [round(p + q, 3) for p, q in zip(e['from'], (x, y, z))]; e['to'] = [round(p + q, 3) for p, q in zip(e['to'], (x, y, z))]
    return out
def squash(parts, k):
    out = json.loads(json.dumps(parts))
    for e in out: e['from'][1] = round(e['from'][1] * k, 3); e['to'][1] = round(e['to'][1] * k, 3)
    return out
posts = [(x, z) for x in (.6, 15.4) for z in (.6, 15.4)]
put(A/'models/item/jumper.json', {**base, 'display': NVIEW(.44, -2.6), 'elements': jumper_frame('pink') + jumper_seat('pink') + [e for x, z in posts for e in lift(squash(spring, 17/16), x, 12, z)] + [e for x in (0, 16) for z in (0, 16) for e in lift(jumper_toy('pink'), x, 31.4, z)]})
put(A/'models/item/high_chair.json', {**base, 'display': NVIEW(.46, -2.6), 'elements': chair('pink')})
put(A/'blockstates/playpen.json', {'multipart': [{'when': {'look': k}, 'apply': {'model': f'iamababymod:block/playpen_floor_{k}'}} for k in LOOK4]
    + [{'when': {'look': k, f: 'false'}, 'apply': {'model': f'iamababymod:block/playpen_wall_{k}', **turned(y)}} for k in LOOK4 for f, y in FACING] + [{'when': {'balls': 'true'}, 'apply': {'model': 'iamababymod:block/playpen_balls'}}]})
for n in ('jumper', 'high_chair'):
    put(A/f'blockstates/{n}.json', {'variants': {f'facing={f},look={k}': {'model': f'iamababymod:block/{n}_{k}', **turned(y)} for f, y in FACING for k in LOOK4}})
for n in ('semolina', 'baby_powder', 'cheek_cream'): put(A/f'models/item/{n}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'iamababymod:item/{n}'}})

# ---- Площадка: качели, горка, песочница ----
TILT = lambda a, y, z: {'origin': [8, y, z], 'axis': 'x', 'angle': a}
def swing_frame(k):
    main, dark, pair = LOOK4[k]
    out = [b(-7, 29.4, 6.8, 30, 2.4, 2.4, main), b(-7.6, 29, 6.5, .8, 2.9, 3, dark), b(22.8, 29, 6.5, .8, 2.9, 3, dark)]
    for x in (-6, 20):
        for a in (22.5, -22.5): out += [b(x, -1.9, 7, 2, 32, 2, 'white', TILT(a, 30.4, 8)), b(x - .2, 9, 6.8, 2.4, 1.6, 2.4, pair, TILT(a, 30.4, 8)), b(x - .2, 19, 6.8, 2.4, 1.6, 2.4, main, TILT(a, 30.4, 8))]
        out += [b(x + .4, 9, -.6, 1.2, 1.2, 17.2, dark)] + [b(x - .6, 0, z, 3.2, 1, 3.6, dark) for z in (-6.6, 19)]
    out += bear(5.8, 26.2, 5.9, s=1.1) + star(-1, 28.2, 6.3) + star(17, 28.2, 6.3)
    return out
def swing_seat(k):
    main, dark, pair = LOOK4[k]
    out = [quilt(-1, 6.7, 3.6, 18, 1.4, 9), b(-1.2, 6.4, 3.2, 18.4, 1.9, .6, main), b(-1.2, 6.4, 12.4, 18.4, 1.9, .6, main), quilt(-1, 8.1, 11.8, 18, 5.4, .9), b(-1.2, 13.3, 11.6, 18.4, .9, 1.3, dark)]
    for x in (-1.2, 16.6): out += [b(x, 8, 7.7, .6, 21.6, .6, 'cream'), b(x - .4, 14, 7.3, 1.4, 1.4, 1.4, pair), b(x - .4, 16, 7.3, 1.4, 1.4, 1.4, 'gold'), b(x - .4, 18, 7.3, 1.4, 1.4, 1.4, main), b(x - .3, 29, 7.4, 1.2, 2.2, 1.2, 'silver')]
    return out
def slide(k):
    main, dark, pair = LOOK4[k]
    out = [quilt(1, 20.4, 8.6, 14, 1.4, 8.6), b(0, 20, 8.4, 16, .9, 9, main)]
    for x in (0, 14.4): out += [b(x, 0, 8.6, 1.6, 27.5, 1.6, 'white'), b(x, 0, 15.6, 1.6, 27.5, 1.6, 'white'), b(x - .1, 27.3, 8.4, 1.8, 1.6, 9, main), b(x + .2, 23.8, 10, 1.2, 1, 5.8, pair), b(x - .2, 0, 8.4, 2, 1, 2, dark), b(x - .2, 0, 15.4, 2, 1, 2, dark)]
    out += [b(1, 12.1, -12.9, 14, 1.2, 25.8, pair, TILT(-45, 13, 0))] + [b(x, 12, -13.2, 1.4, 3.4, 26.2, main, TILT(-45, 13, 0)) for x in (0, 14.6)]          # спуск и бортики
    out += [b(1, 3, -14.2, 14, .9, 5.4, pair), b(0, 2.8, -14.4, 1.4, 2.8, 5.4, main), b(14.6, 2.8, -14.4, 1.4, 2.8, 5.4, main), b(1.4, 0, -12.6, 1.6, 3, 1.6, 'white'), b(13, 0, -12.6, 1.6, 3, 1.6, 'white')]
    out += [b(1.6, y, 18.2, 12.8, 1.2, 1.5, c) for y, c in ((3, pair), (7.4, 'gold'), (11.8, main), (16.2, pair))] + [b(x, 0, 18, 1.4, 22, 1.7, 'white') for x in (.4, 14.2)]    # лесенка
    out += [b(3, 6, 9.2, 10, 11, .8, 'cream')] + bear(5.4, 8.4, 8.9, s=1.3)
    out += [b(15, 28.9, 16.2, .5, 3.1, .5, 'silver'), b(11.6, 30, 16.3, 3.4, 1.9, .3, 'gold')]                                              # флажок
    return out
ST = lambda k: {**NT(k), 's': 'minecraft:block/sand'}
def sand(x, y, z, w, h, d):
    r = lambda n: round(n, 3)
    side = lambda p, q: ('s', [r(x % 8), r(z % 8), r(x % 8 + min(8, p)), r(z % 8 + min(8, q))], False)
    return el([r(x), r(y), r(z)], [r(x + w), r(y + h), r(z + d)], {'north': side(w, h), 'south': side(w, h), 'east': side(d, h), 'west': side(d, h), 'up': ('s', [0, 0, 16, 16], False) if w == 16 else side(w, d), 'down': side(w, d)})
def sand_wall(k):
    main, dark, pair = LOOK4[k]
    out = [b(0, 0, 0, 16, 5.4, 1.8, main), b(0, 5.4, -.4, 16, 1.2, 3, 'white')]
    for i, x in enumerate((3, 8, 13)): out += star(x, 3, -.35, ('gold', 'white', 'gold')[i], .4)
    return out + [b(x, 0, -.5, 2, 7.2, 2.4, pair) for x in (0, 14)]
def cakes(n):
    """Куличики один за другим: башенка, сердечко, мишка, звёздочка."""
    Y = 4.9
    out = [sand(2.4, Y, 2.4, 4, 2.4, 4), sand(3, Y + 2.4, 3, 2.8, 1.8, 2.8)] + [sand(x, Y + 4.2, z, .9, .9, .9) for x in (3, 4.9) for z in (3, 4.9)] + [b(4.3, Y + 4.2, 4.3, .25, 2.6, .25, 'white'), b(4.5, Y + 5.6, 4.35, 1.5, 1.1, .15, 'coral')]
    if n > 1: out += [sand(9.6, Y, 3, 2, 1.8, 1.8), sand(12, Y, 3, 2, 1.8, 1.8), sand(9.6, Y, 4.2, 4.4, 1.8, 1.4), sand(10.4, Y, 5.6, 2.8, 1.8, 1.1), sand(11.2, Y, 6.7, 1.2, 1.8, .8)]
    if n > 2: out += [sand(2.6, Y, 10.2, 3.8, 1.8, 3.4), sand(2.1, Y, 9.4, 1.5, 1.8, 1.5), sand(5.4, Y, 9.4, 1.5, 1.8, 1.5), b(3.5, Y + 1.8, 11, .5, .2, .5, 'black'), b(5, Y + 1.8, 11, .5, .2, .5, 'black'), b(4.1, Y + 1.8, 11.9, .8, .25, .6, 'peach')]
    if n > 3: out += [sand(11.2, Y, 9, 1.4, 1.8, 5.6), sand(9.2, Y, 10.6, 5.4, 1.8, 1.5), sand(10.2, Y, 10, 3.4, 1.8, 2.9), b(11.6, Y + 1.8, 11.2, .6, .3, .6, 'gold')]
    return out
tools_ = [b(7.2, 4.9, 6.6, 2.2, 2.4, 2.2, 'sky'), b(7, 7.1, 6.4, 2.6, .5, 2.6, 'white'), b(6.4, 5, 9.4, .7, .5, 3.4, 'gold'), b(6, 4.95, 12.6, 1.5, .4, 2, 'coral')]     # ведёрко и совочек
for k in LOOK4:
    base = {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'ambientocclusion': False, 'textures': ST(k)}
    put(A/f'models/block/swing_{k}.json', {**base, 'elements': swing_frame(k)})
    put(A/f'models/block/swing_seat_{k}.json', {'textures': NT(k), 'elements': swing_seat(k)})
    put(A/f'models/block/slide_{k}.json', {**base, 'elements': slide(k)})
    put(A/f'models/block/sandbox_wall_{k}.json', {**base, 'elements': sand_wall(k)})
base = {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'gui_light': 'side', 'ambientocclusion': False, 'textures': {**ST('pink'), 'particle': 'minecraft:block/sand'}}
floor_ = [sand(0, 0, 0, 16, 4.9, 16)]
floor_[0]['faces'] = {f: v for f, v in floor_[0]['faces'].items() if f in ('up', 'down')}   # бока закрыты бортиками
put(A/'models/block/sandbox_floor.json', {**base, 'elements': floor_})
for n in range(1, 5): put(A/f'models/block/sandbox_cakes{n}.json', {**base, 'elements': cakes(n) + tools_})
put(A/'models/item/sandbox.json', {**base, 'display': NVIEW(.62, 1), 'elements': floor_ + cakes(4) + tools_ + [e for s in ('north', 'south', 'east', 'west') for e in face(sand_wall('pink'), s)]})
put(A/'models/item/swing.json', {**base, 'display': NVIEW(.4, -2.6), 'elements': swing_frame('pink') + swing_seat('pink')})
put(A/'models/item/slide.json', {**base, 'display': NVIEW(.38, -2.4), 'elements': slide('pink')})
for n in ('swing', 'slide'):
    put(A/f'blockstates/{n}.json', {'variants': {f'facing={f},look={k}': {'model': f'iamababymod:block/{n}_{k}', **turned(y)} for f, y in FACING for k in LOOK4}})
put(A/'blockstates/sandbox.json', {'multipart': [{'apply': {'model': 'iamababymod:block/sandbox_floor'}}] + [{'when': {'cakes': str(n)}, 'apply': {'model': f'iamababymod:block/sandbox_cakes{n}'}} for n in range(1, 5)]
    + [{'when': {'look': k, f: 'false'}, 'apply': {'model': f'iamababymod:block/sandbox_wall_{k}', **turned(y)}} for k in LOOK4 for f, y in FACING]})
put(A/'models/item/album.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'iamababymod:item/album'}})
# Телефон няни: розовый, с ушками; экран к няне, глазок камеры наружу
put(A/'models/item/nanny_phone.json', {'textures': NT('pink'), 'elements': [b(5, 3, 7.5, 6, 10.6, 1, 'pink'), b(5.4, 3.5, 8.45, 5.2, 9.6, .2, 'sky'), b(6, 6, 8.6, 4, 4, .1, 'white'), b(4.6, 13, 7.6, 2.2, 1.8, .8, 'rose'), b(9.2, 13, 7.6, 2.2, 1.8, .8, 'rose'),
    b(8.7, 11, 7.3, 1.7, 1.7, .3, 'black'), b(9.3, 11.6, 7.25, .5, .5, .1, 'white'), b(7.6, 11.3, 7.4, .8, .8, .2, 'gold')] + star(8, 7.4, 7.35, 'gold', .3),
    'display': {h: {'rotation': [0, 0, 0], 'translation': [0, 1.5, 0], 'scale': [.62, .62, .62]} for h in ('thirdperson_righthand', 'thirdperson_lefthand')}})

# ---- Качалка: овальное сиденье на ножке, капюшон, два зверёнка, круглая база с панелькой. Шесть видов ----
# вид: дуга базы, кант, кольцо панельки, колпачки
ROCKERS = {'midnight': ('black', 'gold', 'gold', 'silver'), 'bunny': ('white', 'white', 'rose', 'pink'), 'bear': ('white', 'white', 'blue', 'sky'),
           'dino': ('white', 'white', 'green', 'mint'), 'kitty': ('white', 'white', 'gold', 'lilac'), 'cloud': ('white', 'gold', 'gold', 'cream')}
RT = lambda k: {'c': 'iamababymod:block/pack_colors', 'f': f'iamababymod:block/rocker_cloth_{k}', 'p': f'iamababymod:block/rocker_plush_{k}', 'particle': f'iamababymod:block/rocker_cloth_{k}'}
def cloth(x, y, z, w, h, d, t='f', faces=None):
    """Кусок ткани: рисунок идёт по месту, а не начинается заново у каждой детали. faces — другая ткань у отдельных граней."""
    r = lambda n: round(n, 3)
    def uv(p, q, a, c):
        u, v = ((p + 16) * .8) % 16, ((q + 16) * .8) % 16; a, c = min(a * .8, 16), min(c * .8, 16)
        u, v = min(u, 16 - a), min(v, 16 - c)
        return [r(u), r(v), r(u + a), r(v + c)]
    f = {'up': uv(x, z, w, d), 'down': uv(x, z, w, d), 'north': uv(x, y, w, h), 'south': uv(x, y, w, h), 'east': uv(z, y, d, h), 'west': uv(z, y, d, h)}
    return el([r(x), r(y), r(z)], [r(x + w), r(y + h), r(z + d)], {n: ((faces or {}).get(n, t), q, False) for n, q in f.items()})
def lean(parts):
    """Всё сиденье целиком откинуто назад."""
    out = json.loads(json.dumps(parts))
    for e in out: e['rotation'] = tilt(8, 16, 8, 'x', -22.5)
    return out
def rocker_base(k):
    tube, trim, ring, cap = ROCKERS[k]
    out, at = [], lambda a: {'origin': [8, 1, 8], 'axis': 'y', 'angle': a}
    out += [b(3.2, 0, -3.4, 9.6, 2, 2, tube), b(-3.4, 0, 3.2, 2, 2, 9.6, tube), b(17.4, 0, 3.2, 2, 2, 9.6, tube)]                         # дуга: восьмиугольник, сзади открыт
    out += [b(3.2, .01, -3.4, 9.6, 1.98, 2, tube, at(a)) for a in (45, -45)]
    out += [b(9.4, .01, 17.4, 3.4, 1.98, 2, tube, at(45)), b(3.2, .01, 17.4, 3.4, 1.98, 2, tube, at(-45))]
    out += [b(8.6, -.01 + .02, 17.2, .9, 2.2, 2.4, cap, at(45)), b(6.5, .01, 17.2, .9, 2.2, 2.4, cap, at(-45))]                                 # колпачки на концах
    out += [b(3.4, 0, -4.6, 9.2, 3.4, 6.4, tube), b(4.4, 3.4, -4, 7.2, 1.8, 5.6, tube), b(5, .6, 1.8, 6, 3.4, 3, tube)]                    # круглый корпус
    out += [b(6, 4, .6, 4, 7, 4, tube), b(5.7, 7.2, .3, 4.6, .8, 4.6, trim)]                                                          # ножка
    d = -5.3
    for w, h in ((5.6, 2.4), (4.6, 3.8), (3.2, 4.8)): out.append(b(8 - w/2, 2.7 - h/2, d + (5.6 - w) * .02, w, h, .8, ring))                  # кольцо
    for w, h in ((4.6, 1.8), (3.6, 3), (2.4, 3.8)): out.append(b(8 - w/2, 2.7 - h/2, d - .15 + (4.6 - w) * .02, w, h, .5, 'black'))
    out += [b(6.7, 1.4, d - .3, .6, .6, .3, 'sky'), b(7.7, 1.2, d - .3, .6, .6, .3, 'white'), b(8.7, 1.4, d - .3, .6, .6, .3, 'pink')]                 # кнопочки
    return out
def rocker_shell(k):
    tube, trim, ring, cap = ROCKERS[k]
    out, hw = [], lambda z, A, L: A * max(0, 1 - abs((z - 8) / L) ** 2.6) ** (1 / 2.6)
    for i in range(16):                                                                                                                   # овал ломтиками
        z = -8 + i * 2; w, inner, low = hw(z + 1, 10, 16.3), hw(z + 1, 8.1, 14), hw(z + 1, 8.6, 14.6)
        if low > 1: out.append(cloth(8 - low, 11.6, z, low * 2, 1.4, 2))
        if inner > 1.5:
            out += [cloth(8 - w, 13, z, w - inner, 4.2, 2), cloth(8 + inner, 13, z, w - inner, 4.2, 2), cloth(8 - inner, 13, z, inner * 2, 3, 2, 'p')]
            out += [b(8 - inner - .35, 17.1, z, .35, .3, 2, trim), b(8 + inner, 17.1, z, .35, .3, 2, trim)]                                       # кант
        else: out.append(cloth(8 - w, 13, z, w * 2, 4.2, 2))
    out += [cloth(3.4, 16, 17, 9.2, 1.1, 5, 'p'), cloth(4.4, 16, 16.2, 7.2, 1, 6.6, 'p'), cloth(5.6, 17, 18, 4.8, .35, 3, 'f')]                         # подголовник
    # капюшон: четверть яйца, внутри плюш
    A, H, L, T, y0, z0 = 10.4, 11, 13, 1.3, 16, 13
    for i in range(7):
        z = z0 + i * 2 - (.8 if i == 0 else 0); d = 2.8 if i == 0 else (1.6 if i == 6 else 2); t = (i * 2 + .6) / L
        cut = max(0, 1 - t * t) ** .5; ti = (i * 2 + 1.2) / (L - T); cin = max(0, 1 - ti * ti) ** .5
        for j in range(10):
            y = y0 + j * 1.1; s = (j * 1.1 + .4) / (H * cut) if cut else 9
            if s >= 1: continue
            xo = A * cut * (1 - s * s) ** .5; si = (j * 1.1 + .55) / ((H - T) * cin) if cin > .05 else 9
            xi = (A - T) * cin * (1 - si * si) ** .5 if si < 1 else 0
            front = {'north': 'p', 'down': 'p'}
            if xi < .5: out.append(cloth(8 - xo, y, z, xo * 2, 1.1, d, 'f', front))
            else: out += [cloth(8 - xo, y, z, xo - xi, 1.1, d, 'f', {**front, 'east': 'p'}), cloth(8 + xi, y, z, xo - xi, 1.1, d, 'f', {**front, 'west': 'p'})]
            if i == 0: out += [b(8 - xo - .15, y, z - .3, 1.1 if xi >= .5 else xo * 2 + .3, 1.1, .5, trim)] + ([b(8 + xo - .95, y, z - .3, 1.1, 1.1, .5, trim)] if xi >= .5 else [])   # кант по краю
    if k == 'bunny':
        for x in (3.2, 10): out += [cloth(x, 25, 14.4, 2.8, 7, 1.6), b(x + .7, 25.8, 14.2, 1.4, 5.2, .3, 'white')]
        out.append(b(6.2, 19, 25.6, 3.6, 3.6, 2.6, 'white'))
    if k == 'bear':
        for x in (-.2, 11.8): out += [cloth(x, 24, 14.4, 4.4, 4.2, 1.8), cloth(x + .7, 28.2, 14.5, 3, .9, 1.6), b(x + 1, 25, 14.2, 2.4, 2.4, .3, 'cream')]
    if k == 'kitty':
        for x in (.4, 10.6): out += [cloth(x + i * .6, 23.6 + i * 1.9, 14.4 + i * .02, 5 - i * 1.2, 1.9, 1.6) for i in range(4)] + [b(x + 1.3, 25.6, 14.2, 2.4, 2, .3, 'pink'), b(x + 1.9, 27.6, 14.21, 1.2, 1.4, .3, 'pink')]
        out += [cloth(12, 14, 25, 1.4, 1.4, 5), cloth(12.02, 14, 29, 1.36, 5, 1.4), b(12, 19, 29, 1.4, 1.4, 1.4, 'white')]
    if k == 'dino':
        for z, h in ((14, 4), (17.5, 4), (21, 3.4)): out += [b(7.3, 25.4 - max(0, z - 17) * .9, z, 1.4, h, 2.4, 'gold'), b(7.4, 25.4 - max(0, z - 17) * .9 + h, z + .6, 1.2, 1, 1.2, 'gold')]
    if k == 'cloud':
        for x, y, w in ((1.6, 24, 4), (6, 25.8, 4.4), (10.6, 24, 4)): out += [b(x, y, 14.2, w, 3, 3.2, 'white'), b(x + .6, y + 3, 14.6, w - 1.2, .8, 2.2, 'white')]
        out += star(8, 28, 13.6)
    if k == 'midnight': out += [b(7.1, 27, 14.6, 1.8, .5, 3, 'gold')]
    return out
def rocker_belt(k):
    """Мягкие ремешки: лежат на сиденье, а когда сидят — поверх кофты."""
    trim = ROCKERS[k][2]
    out = [cloth(4.7, 16, 7.6, 1.9, .55, 8, 'f'), cloth(9.4, 16, 7.6, 1.9, .55, 8, 'f'), cloth(5, 16.5, 10, 1.3, .3, 4.6, 'p'), cloth(9.7, 16.5, 10, 1.3, .3, 4.6, 'p')]
    out += [cloth(3.6, 16.02, 5.8, 8.8, .6, 2.1, 'f'), b(6.6, 16.3, 5.4, 2.8, .7, 2.9, trim), b(7.4, 16.8, 6.2, 1.2, .4, 1.2, 'white')]
    return out
def hippo(fur, face):
    """Мягкий бегемотик на верёвочке; верёвочка начинается в нуле. fur, face — ('c', цвет) или ткань."""
    p = lambda m, x, y, z, w, h, d: b(x, y, z, w, h, d, m[1]) if m[0] == 'c' else cloth(x, y, z, w, h, d, m[0])
    return [b(-.12, -1, -.12, .24, 1, .24, 'silver'), p(fur, -1.1, -2.9, -.9, 2.2, 1.9, 1.8), p(face, -1.25, -2.8, -1.6, 2.5, 1.2, .9), p(fur, -1.2, -1.2, -.2, .7, .7, .4), p(fur, .5, -1.2, -.2, .7, .7, .4),
            b(-.75, -1.6, -1, .35, .4, .2, 'white'), b(.4, -1.6, -1, .35, .4, .2, 'white'), b(-.65, -1.6, -1.06, .2, .3, .1, 'black'), b(.45, -1.6, -1.06, .2, .3, .1, 'black'), b(-.7, -2.2, -1.7, .3, .3, .15, 'black'), b(.4, -2.2, -1.7, .3, .3, .15, 'black'),
            p(fur, -.95, -4.5, -.7, 1.9, 1.7, 1.5), p(face, -1.5, -4.6, -1.3, .9, .8, 1.4), p(face, .6, -4.6, -1.3, .9, .8, 1.4), p(fur, -1.5, -3.7, -.8, .7, 1, .8), p(fur, .8, -3.7, -.8, .7, 1, .8)]
def buddy(fur, light, ears):
    """Зверёнок-подвеска: голова, животик, лапки и свои ушки."""
    out = [b(-.12, -1, -.12, .24, 1, .24, 'silver'), b(-1.2, -2.9, -.9, 2.4, 1.9, 1.8, fur), b(-.6, -2.8, -1.15, 1.2, .8, .4, light), b(-.2, -2.3, -1.25, .4, .3, .2, 'black'), b(-.85, -2.1, -1, .35, .45, .2, 'black'), b(.5, -2.1, -1, .35, .45, .2, 'black'),
           b(-1.05, -2.6, -.96, .4, .3, .1, 'pink'), b(.65, -2.6, -.96, .4, .3, .1, 'pink'), b(-.95, -4.5, -.7, 1.9, 1.7, 1.4, fur), b(-.6, -4.3, -.85, 1.2, 1.2, .3, light), b(-1.4, -4.7, -1.1, .8, .8, 1.2, fur), b(.6, -4.7, -1.1, .8, .8, 1.2, fur), b(-1.5, -3.7, -.7, .7, .9, .7, fur), b(.8, -3.7, -.7, .7, .9, .7, fur)]
    for s in (-1, 1):
        if ears == 'long': out.append(b(s * .75 - .35, -1.2, -.2, .7, 2, .5, fur))
        if ears == 'round': out.append(b(s * 1.05 - .45, -1.4, -.2, .9, .9, .5, fur))
        if ears == 'cat': out += [b(s * .8 - .4, -1.1, -.2, .8, .5, .5, fur), b(s * .85 - .2, -.7, -.2, .4, .4, .5, fur)]
    if ears == 'spikes': out += [b(-.3, -1.1, i * .6 - .7, .6, .6, .4, 'gold') for i in range(3)] + [b(-.4, -4.4, .7, .8, .8, 1.2, fur)]
    return out
string = [b(-.12, -1.6, -.12, .24, 1.6, .24, 'silver')]
MOONLET = string + [b(-1.4, -4.4, -.4, 1.2, 3, .8, 'gold'), b(-.5, -4.6, -.38, 1.7, .9, .76, 'gold'), b(-.5, -2.1, -.38, 1.7, .9, .76, 'gold'), b(-1.1, -3, -.5, .3, .3, .2, 'black')]
RTOYS = {'midnight': (hippo(('c', 'black'), ('c', 'silver')), hippo(('p', ''), ('p', ''))), 'bunny': (buddy('white', 'pink', 'long'), buddy('pink', 'white', 'long')), 'bear': (buddy('peach', 'cream', 'round'), buddy('sky', 'white', 'round')),
         'dino': (buddy('mint', 'cream', 'spikes'), buddy('orange', 'cream', 'spikes')), 'kitty': (buddy('lilac', 'white', 'cat'), buddy('cream', 'white', 'cat')), 'cloud': (MOONLET, string + star(0, -2.6, -.4))}
SPOTS = ((4.4, 25.2, 14.4), (11.6, 25.2, 14.4))   # откуда свисают зверята; то же в client/RockerRenderer.java
for k in ROCKERS:
    base = {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'ambientocclusion': False, 'textures': RT(k)}
    seat, belt = lean(rocker_shell(k)), lean(rocker_belt(k))
    put(A/f'models/block/rocker_{k}.json', {**base, 'elements': rocker_base(k)})
    for part, parts in (('seat', seat), ('belt', belt), ('toy1', RTOYS[k][0]), ('toy2', RTOYS[k][1])): put(A/f'models/block/rocker_{k}_{part}.json', {'textures': RT(k), 'elements': parts})
    hung = [e for (x, y, z), toy in zip(SPOTS, RTOYS[k]) for e in lift(toy, x, y, z)]
    view = NVIEW(.4, -1.4); view['gui']['rotation'] = [18, 212, 0]
    put(A/f'models/item/rocker_{k}.json', {**base, 'gui_light': 'side', 'display': view, 'elements': rocker_base(k) + seat + belt + lean(hung)})
    put(A/f'blockstates/rocker_{k}.json', {'variants': {f'facing={f}': {'model': f'iamababymod:block/rocker_{k}', **turned(y)} for f, y in FACING}})
for n, c in (('lamp', 'gold'), ('note', 'pink')): put(A/f'models/block/rocker_{n}.json', {'textures': RT('bunny'), 'elements': [b(-.3, -.3, -.15, .6, .6, .3, c)]})

# ---- Коляска: рама с колёсами, люлька, капюшон из долек. Три кузова: овал как у качалки, ретро с большими колёсами, прогулочная ----
# вид: кузов, рама, кант и колпаки колёс, шина, радиус колёс спереди и сзади (то же в client/StrollerRenderer.java)
STROLLERS = {'midnight': ('oval', 'black', 'gold', 'black', 5, 5), 'cloud': ('oval', 'white', 'gold', 'cream', 5, 5), 'bunny': ('retro', 'white', 'rose', 'white', 6.5, 6.5),
             'bear': ('retro', 'white', 'blue', 'white', 6.5, 6.5), 'dino': ('sport', 'white', 'green', 'mint', 3.6, 5), 'kitty': ('sport', 'white', 'gold', 'lilac', 3.6, 5)}
def wheel(k):
    """Колесо радиусом 5 вокруг нуля, ось вдоль x: обод из шестнадцати кусочков, спицы, колпак."""
    _, tube, trim, tyre, _, _ = STROLLERS[k]
    at, out = (lambda a: tilt(0, 0, 0, 'x', a)), []
    for i, a in enumerate((-45, -22.5, 0, 22.5, 45)):
        for sy in (-1, 1):
            out.append(b(-.8 + i * .01, 4.1 if sy > 0 else -5, -1, 1.6 - i * .02, .9, 2, tyre, at(a)))
            out.append(b(-.5 + i * .01, 3.6 if sy > 0 else -4.1, -.82, 1 - i * .02, .5, 1.64, trim, at(a)))
        if abs(a) < 45:
            for sz in (-1, 1):
                out.append(b(-.77 + i * .01, -1, 4.1 if sz > 0 else -5, 1.54 - i * .02, 2, .9, tyre, at(a)))
                out.append(b(-.47 + i * .01, -.82, 3.6 if sz > 0 else -4.1, .94 - i * .02, 1.64, .5, trim, at(a)))
    out += [b(-.25, -3.8, -.25, .5, 7.6, .5, tube), b(-.24, -.25, -3.8, .48, .5, 7.6, tube), b(-.23, -3.8, -.25, .46, 7.6, .5, tube, at(45)), b(-.22, -3.8, -.25, .44, 7.6, .5, tube, at(-45))]
    return out + [b(-1.1, -.9, -.9, 2.2, 1.8, 1.8, trim), b(-1.3, -.4, -.4, 2.6, .8, .8, 'white')]
def stroller_frame(k):
    shape, tube, trim, tyre, rf, rb = STROLLERS[k]
    out = []
    for sx in (-1, 1):
        x = 8 + sx * 8.6 - .6
        side = lambda y, z, h, d, c=tube, rot=None, o=0: out.append(b(x + o, y, z, 1.2 - 2 * o, h, d, c, rot))
        if shape == 'retro':                                                       # рессоры: две дуги, люлька висит между ними
            side(6, -2, 1.2, 20); side(4.6, 2, 1.4, 12, trim, None, .15)
            side(6, -5.2, 1.2, 4, tube, tilt(8, 6.6, -2, 'x', 22.5), .02); side(6, 18, 1.2, 4, tube, tilt(8, 6.6, 18, 'x', -22.5), .02)
            side(7, -1, 3, 1.4, trim, None, .1); side(7, 15.6, 3, 1.4, trim, None, .1)
        else:
            side(4.6, -2, 1.2, 20, trim if shape == 'sport' else tube)
            side(5, 7, 1.2, 12, tube, tilt(8, 5.6, 7, 'x', -45), .02)                 # крест-накрест, как у складной
            side(5, -3, 1.2, 12, tube, tilt(8, 5.6, 9, 'x', 45), .04)
        # ручка: наклонная стойка от кузова назад и вверх
        side(8.4, 17, 1.2, 9, tube, tilt(8, 9, 17, 'x', -45), .03)
        side(14.6, 22.6, 1.2, 6, tube, tilt(8, 15.2, 23, 'x', -22.5), .05)
    out += [b(-1.2, 17, 27.9, 18.4, 1.5, 1.5, tube), b(1.2, 16.85, 27.75, 5.2, 1.8, 1.8, trim), b(9.6, 16.85, 27.75, 5.2, 1.8, 1.8, trim)]
    out += [b(-1, rf - .4, -.4, 18, .8, .8, 'silver'), b(-1, rb - .4, 15.6, 18, .8, .8, 'silver')]                                           # оси
    out += [cloth(1.4, 3.4, 3.6, 13.2, .5, 9.6), cloth(1.4, 3.9, 3.6, 13.2, 1.8, .5), cloth(1.4, 3.9, 12.7, 13.2, 1.8, .5), cloth(1.4, 3.9, 4.1, .5, 1.8, 8.6), cloth(14.1, 3.9, 4.1, .5, 1.8, 8.6)]    # корзинка
    if k in ('midnight', 'cloud'): out += [b(6.2, 16.6, 27.5, 3.6, 2.4, 2.3, 'black'), b(6.6, 17.2, 27.35, .7, .7, .2, 'pink'), b(7.65, 17.2, 27.35, .7, .7, .2, 'white'), b(8.7, 17.2, 27.35, .7, .7, .2, 'sky')]
    return out
def stroller_tub(k):
    """Люлька: головой назад, ноги вперёд; середина в (8, 8), бортик на высоте 17.5."""
    shape, tube, trim, tyre, _, _ = STROLLERS[k]
    out, hw = [], lambda z, A, L, e=3.2: A * max(0, 1 - abs((z - 8) / L) ** e) ** (1 / e)
    for i in range(14):
        z = -6 + i * 2; u = abs(z + 1 - 8) / 14
        w, inner = hw(z + 1, 10, 14.6), hw(z + 1, 8.8, 13)
        low = {'oval': 7.4 + 3.4 * u ** 3, 'retro': 7.2 + 5 * u ** 2, 'sport': 7.6}[shape]                                            # днище лодочкой
        top = {'oval': 17.5, 'retro': 16.4 + 1.9 * u ** 2, 'sport': 17.5 if z > 7 else 12.4}[shape]
        if shape == 'sport' and z < -3: continue
        out.append(cloth(8 - w * .92, low, z, w * 1.84, 1.6, 2))
        if inner > 2:
            out += [cloth(8 - w, low + 1.2, z, w - inner, top - low - 1.2, 2), cloth(8 + inner, low + 1.2, z, w - inner, top - low - 1.2, 2), cloth(8 - inner, low + 1.6, z, inner * 2, .8, 2, 'p')]
            out += [b(8 + s * (w + inner) / 2 - .75, top, z, 1.5, .6, 2, trim) for s in (-1, 1)]
        else: out += [cloth(8 - w, low + 1.2, z, w * 2, top - low - 1.2, 2), b(8 - w, top, z, w * 2, .6, 2, trim)]
    out += [cloth(1, 10, 17, 14, 11.5, 2, 'p'), cloth(2.6, 18, 16.2, 10.8, 4.4, 1.2, 'p'), cloth(2.4, 9.9, 2, 11.2, 1, 14, 'p')]                       # спинка, подголовник, матрасик
    if shape == 'sport':                                                              # подножка и бампер
        out += [cloth(2, 5, -4.4, 12, 4.6, 1.2), cloth(2, 4, -8, 12, 1.2, 4.4), b(1.8, 3.8, -8.2, 12.4, .5, 4.8, trim)]
        out += [b(-.6, 15.4, -1.4, 17.2, 1.6, 1.6, tube), b(4, 15.2, -1.6, 8, 2, 2, trim), b(-.6, 15.4, .2, 1.4, 1.6, 7, tube), b(15.2, 15.4, .2, 1.4, 1.6, 7, tube), b(-.5, 12.4, -1, 1.2, 3, 1.2, tube), b(15.3, 12.4, -1, 1.2, 3, 1.2, tube)]
    if shape == 'retro': out += [b(5.4, 12.2, -7.1, 2.2, 2.6, 1, trim), b(8.4, 12.2, -7.1, 2.2, 2.6, 1, trim), b(7.2, 12.7, -7.4, 1.6, 1.6, 1.2, 'white')]
    if k == 'midnight': out += [b(6.4, 13, -7, 3.2, 1.6, .8, 'gold')]
    if k == 'cloud': out += star(8, 14, -7.2)
    return out
HOOD_R, HOOD_X = 14, 10.6
def hood(k, front=False, back=False):
    """Долька капюшона вокруг нуля, 22,5 градуса. back — лежит назад (для картинки предмета)."""
    trim, out, T = STROLLERS[k][2], [], 1.1
    r = lambda x: HOOD_R * max(0, 1 - (x / HOOD_X) ** 2) ** .5
    n = 7; step = HOOD_X / n
    def put_(x, y, w, h, half, t, z=None, d=None):
        z0, d0 = (-half, half * 2) if z is None else (z, d)
        c = (lambda *a: cloth(*a, 'f', {'down': 'p', 'west' if x >= 0 else 'east': 'p'})) if t == 'f' else (lambda *a: b(*a, t))
        if back: out.append((lambda *a: cloth(*a, 'f', {'north': 'p'}))(x, -z0 - d0, y, w, d0, h) if t == 'f' else b(x, -z0 - d0, y, w, d0, h, t))
        else: out.append(c(x, y, z0, w, h, d0))
    for i in range(n):
        x = i * step; hi, lo = r(x + step * .35), max(0, r(min(x + step * 1.35, HOOD_X)) - T)
        if i == n - 1: lo = 0
        for sx in (-1, 1):
            put_(x if sx > 0 else -x - step, lo, step, hi - lo, hi * .205, 'f')
            if front: put_((x if sx > 0 else -x - step) - .02, max(0, hi - (hi - lo) - .05), step + .04, hi - lo + .4, 0, trim, -hi * .205 - .5, .9)
    if front and not back:
        if k == 'bunny':
            for x in (-4.8, 2): out += [cloth(x, 12.6, -.8, 2.8, 7.4, 1.6), b(x + .7, 13.6, -1, 1.4, 5.4, .3, 'white')]
        if k == 'bear':
            for x in (-8, 3.6): out += [cloth(x, 10.6, -.9, 4.4, 4.4, 1.8), cloth(x + .7, 15, -.8, 3, .9, 1.6), b(x + 1, 11.8, -1.1, 2.4, 2.4, .3, 'cream')]
        if k == 'kitty':
            for x in (-7.6, 2.6): out += [cloth(x + i * .6, 11 + i * 1.8, -.8 + i * .02, 5 - i * 1.2, 1.8, 1.6) for i in range(4)] + [b(x + 1.3, 13, -1, 2.4, 2, .3, 'pink')]
        if k == 'cloud':
            for x, y, w in ((-6.4, 12, 4), (-2.2, 13.6, 4.4), (2.4, 12, 4)): out += [b(x, y, -1.6, w, 2.6, 3.2, 'white'), b(x + .6, y + 2.6, -1.1, w - 1.2, .8, 2.2, 'white')]
    if k == 'dino' and not back: out += [b(-.7, HOOD_R - .3, -1.4, 1.4, 2.6, 2.8, 'gold'), b(-.6, HOOD_R + 2.3, -.7, 1.2, 1, 1.4, 'gold')]
    return out
def scaled(parts, s):
    out = json.loads(json.dumps(parts)); f = lambda v: [round(8 + (v[0] - 8) * s, 3), round(v[1] * s, 3), round(8 + (v[2] - 8) * s, 3)]
    for e in out:
        e['from'], e['to'] = f(e['from']), f(e['to'])
        if 'rotation' in e: e['rotation']['origin'] = f(e['rotation']['origin'])
    return out
def placed(parts, x, y, z, k=1, angle=0):
    """Деталь, нарисованная вокруг нуля: увеличить, повернуть вокруг оси x и поставить на место."""
    out = json.loads(json.dumps(parts)); f = lambda v: [round(v[0] * k + x, 3), round(v[1] * k + y, 3), round(v[2] * k + z, 3)]
    for e in out:
        e['from'], e['to'] = f(e['from']), f(e['to'])
        if 'rotation' in e: e['rotation']['origin'] = f(e['rotation']['origin'])
        elif angle: e['rotation'] = tilt(x, y, z, 'x', angle)
    return out
for k, (shape, tube, trim, tyre, rf, rb) in STROLLERS.items():
    base = {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'ambientocclusion': False, 'textures': RT(k)}
    for part, parts in (('frame', stroller_frame(k)), ('tub', stroller_tub(k)), ('hood', hood(k)), ('brim', hood(k, True)), ('wheel', wheel(k))): put(A/f'models/block/stroller_{k}_{part}.json', {'textures': RT(k), 'elements': parts})
    whole = stroller_frame(k) + stroller_tub(k) + [e for x in (-1.6, 17.6) for z, r in ((0, rf), (16, rb)) for e in placed(wheel(k), x, r, z, r / 5)]
    whole += [e for a in (0, -22.5) for e in placed(hood(k, False, True), 8, 17.5, 13, 1, a)] + [e for a in (45, 22.5, 0) for e in placed(hood(k), 8, 17.5, 13, 1, a)]
    whole += placed(hood(k, True), 8, 17.5, 13, 1, -22.5)
    view = NVIEW(.46, -2.2); view['gui']['rotation'] = [18, 222, 0]
    put(A/f'models/item/stroller_{k}.json', {**base, 'gui_light': 'side', 'display': view, 'elements': scaled(whole, .72)})

# Рецепты
rec = D/'iamababymod/recipe'
item, tag = lambda i: {'item': i}, lambda t: {'tag': t}
shaped = lambda pat, key, res, n=1: {'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': pat, 'key': key, 'result': {'id': res, 'count': n}}
shapeless = lambda ing, res, n=1: {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': ing, 'result': {'id': res, 'count': n}}
paper, wool = item('minecraft:paper'), tag('minecraft:wool')
put(rec/'diaper.json', shaped(['PWP', ' P '], {'P': paper, 'W': wool}, 'iamababymod:diaper'))
put(rec/'diaper_pack.json', shaped(['PPP', 'PWP', 'PPP'], {'P': paper, 'W': wool}, 'iamababymod:diaper_pack'))
put(rec/'pacifier.json', shaped(['S', 'W', 'T'], {'S': [item('minecraft:slime_ball'), item('minecraft:honeycomb')], 'W': wool, 'T': item('minecraft:string')}, 'iamababymod:pacifier'))
put(rec/'empty_baby_bottle.json', shapeless([item('minecraft:glass_bottle'), item('minecraft:pink_dye')], 'iamababymod:empty_baby_bottle'))
# эти два рецепта считает код: они сохраняют вид бутылочки и сажают персонажа на предмет
put(rec/'baby_bottle.json', {'type': 'iamababymod:fill_bottles', 'category': 'misc'})
put(rec/'decorate.json', {'type': 'iamababymod:decorate', 'category': 'misc'})
put(rec/'catalog.json', shapeless([item('minecraft:book'), wool], 'iamababymod:catalog'))
put(rec/'bodysuit.json', shaped(['W W', 'WWW', ' S '], {'W': wool, 'S': item('minecraft:string')}, 'iamababymod:bodysuit'))
put(rec/'tutu.json', shaped(['SSS', 'WWW', 'PPP'], {'W': wool, 'S': item('minecraft:string'), 'P': item('minecraft:paper')}, 'iamababymod:tutu'))
put(rec/'tights.json', shaped(['W W', 'W W', 'W W'], {'W': wool}, 'iamababymod:tights'))
put(rec/'sundress.json', shaped(['WFW', ' W ', 'W W'], {'W': wool, 'F': item('minecraft:oxeye_daisy')}, 'iamababymod:sundress'))
put(rec/'overalls.json', shaped(['S S', 'BBB', 'B B'], {'B': item('minecraft:blue_wool'), 'S': item('minecraft:string')}, 'iamababymod:overalls'))
put(rec/'warm_hat.json', shaped([' F ', 'WWW', 'W W'], {'W': wool, 'F': item('minecraft:feather')}, 'iamababymod:warm_hat'))
put(rec/'pillow.json', shaped(['FWF', 'FWF'], {'W': wool, 'F': item('minecraft:feather')}, 'iamababymod:pillow'))
PILLOW = lambda y: {'rotation': [0, y, 45], 'translation': [0, 7, 1], 'scale': [1.05, 1.05, 1.6]}   # плоской стороной вперёд, а не ребром
put(A/'models/item/pillow.json', {'parent': 'minecraft:item/handheld', 'textures': {'layer0': 'iamababymod:item/pillow'}, 'display': {'thirdperson_righthand': PILLOW(0), 'thirdperson_lefthand': PILLOW(180)}})
put(rec/'rattle.json', shaped(['W', 'S', 'I'], {'W': wool, 'S': item('minecraft:wheat_seeds'), 'I': item('minecraft:stick')}, 'iamababymod:rattle'))
put(rec/'teether.json', shaped([' H ', 'HSH', ' H '], {'H': item('minecraft:honeycomb'), 'S': item('minecraft:string')}, 'iamababymod:teether'))

put(D/'iamababymod/loot_table/blocks/diaper_pack.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1,
    'conditions': [{'condition': 'minecraft:survives_explosion'}],
    'entries': [{'type': 'minecraft:item', 'name': 'iamababymod:diaper_pack', 'functions': [
        {'function': 'minecraft:copy_components', 'source': 'block_entity', 'include': ['iamababymod:diaper_count', 'iamababymod:design', 'minecraft:dyed_color']}]}]}]})
put(rec/'teddy_bear.json', shaped(['WSW', 'LWL', 'W W'], {'W': wool, 'S': item('minecraft:string'), 'L': item('minecraft:leather')}, 'iamababymod:teddy_bear'))
put(rec/'night_light.json', shaped(['PPP', 'PGP', 'WWW'], {'P': paper, 'G': [item('minecraft:glowstone_dust'), item('minecraft:glow_berries')], 'W': tag('minecraft:planks')}, 'iamababymod:night_light'))
planks = tag('minecraft:planks')
for kind, colour, extra in (('moon', 'blue', [item('minecraft:glowstone_dust')]), ('forest', 'green', [tag('minecraft:saplings')]), ('sea', 'light_blue', [item('minecraft:nautilus_shell'), item('minecraft:kelp')]), ('rocket', 'red', [item('minecraft:gunpowder')])):
    put(rec/f'crib_{kind}.json', shaped(['PEP', 'WWW', 'PPP'], {'P': planks, 'E': extra, 'W': item(f'minecraft:{colour}_wool')}, f'iamababymod:crib_{kind}'))
    put(D/f'iamababymod/loot_table/blocks/crib_{kind}.json', {'type': 'minecraft:block', 'pools': [
        {'rolls': 1, 'conditions': [{'condition': 'minecraft:survives_explosion'}, {'condition': 'minecraft:block_state_property', 'block': f'iamababymod:crib_{kind}', 'properties': {'part': 'head', **more}}], 'entries': [{'type': 'minecraft:item', 'name': name}]}
        for name, more in ((f'iamababymod:crib_{kind}', {}), ('iamababymod:mobile', {'mobile': 'true'}))]})
put(rec/'mobile.json', shaped([' I ', 'SSS', 'FNF'], {'I': item('minecraft:stick'), 'S': item('minecraft:string'), 'F': item('minecraft:feather'), 'N': [item('minecraft:note_block'), item('minecraft:bell')]}, 'iamababymod:mobile'))
put(rec/'changing_mat.json', shaped(['WWW', 'PPP'], {'W': wool, 'P': paper}, 'iamababymod:changing_mat'))
# Бочонок в домике няни
gift = lambda name, w, n=(1, 1): {'type': 'minecraft:item', 'name': name, 'weight': w, 'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': n[0], 'max': n[1]}}]}
put(D/'iamababymod/loot_table/chests/nanny_house.json', {'type': 'minecraft:chest', 'pools': [{'rolls': {'type': 'minecraft:uniform', 'min': 5, 'max': 8}, 'entries': [
    gift('iamababymod:diaper', 6, (1, 4)), gift('iamababymod:diaper_pack', 2), gift('iamababymod:pacifier', 3), gift('iamababymod:rattle', 2), gift('iamababymod:teether', 2), gift('iamababymod:empty_baby_bottle', 3, (1, 2)), gift('iamababymod:mobile', 2), gift('iamababymod:catalog', 1),
    gift('minecraft:cookie', 6, (2, 6)), gift('minecraft:paper', 4, (2, 8)), gift('minecraft:white_wool', 4, (1, 4)), gift('minecraft:book', 3, (1, 2)), gift('minecraft:poppy', 2, (1, 3))]}]})
put(rec/'playpen.json', shaped(['SPS', 'WWW'], {'S': item('minecraft:stick'), 'P': planks, 'W': wool}, 'iamababymod:playpen', 4))
put(rec/'jumper.json', shaped(['ISI', 'IWI', 'PSP'], {'I': item('minecraft:iron_ingot'), 'S': item('minecraft:slime_ball'), 'W': wool, 'P': planks}, 'iamababymod:jumper'))
put(rec/'high_chair.json', shaped(['P  ', 'PWP', 'S S'], {'P': planks, 'W': wool, 'S': item('minecraft:stick')}, 'iamababymod:high_chair'))
put(rec/'semolina.json', shapeless([item('minecraft:bowl'), item('minecraft:milk_bucket'), item('minecraft:wheat'), item('minecraft:sugar')], 'iamababymod:semolina'))
put(rec/'baby_powder.json', shapeless([item('minecraft:bone_meal'), item('minecraft:bone_meal'), paper, tag('minecraft:small_flowers')], 'iamababymod:baby_powder'))
put(rec/'cheek_cream.json', shapeless([item('minecraft:honeycomb'), item('minecraft:sugar'), item('minecraft:glass_bottle'), tag('minecraft:small_flowers')], 'iamababymod:cheek_cream'))
for k, wool_, metal in (('midnight', 'black', 'gold'), ('bunny', 'pink', 'iron'), ('bear', 'light_blue', 'iron'), ('dino', 'lime', 'iron'), ('kitty', 'purple', 'iron'), ('cloud', 'white', 'iron')):
    put(rec/f'rocker_{k}.json', shaped(['WWW', 'SWS', 'INI'], {'W': item(f'minecraft:{wool_}_wool'), 'S': item('minecraft:string'), 'I': item(f'minecraft:{metal}_ingot'), 'N': item('minecraft:note_block')}, f'iamababymod:rocker_{k}'))
    put(rec/f'stroller_{k}.json', shaped(['WWI', 'WSI', 'M M'], {'W': item(f'minecraft:{wool_}_wool'), 'S': item('minecraft:string'), 'I': item(f'minecraft:{metal}_ingot'), 'M': item('minecraft:iron_ingot')}, f'iamababymod:stroller_{k}'))
put(rec/'swing.json', shaped(['PPP', 'SWS', 'I I'], {'P': planks, 'S': item('minecraft:string'), 'W': wool, 'I': item('minecraft:iron_ingot')}, 'iamababymod:swing'))
put(rec/'slide.json', shaped(['  I', ' WP', 'WPP'], {'P': planks, 'W': wool, 'I': item('minecraft:iron_ingot')}, 'iamababymod:slide'))
put(rec/'sandbox.json', shaped(['PSP', 'PSP'], {'P': planks, 'S': item('minecraft:sand')}, 'iamababymod:sandbox', 4))
put(rec/'album.json', shapeless([item('minecraft:book'), wool, tag('minecraft:small_flowers')], 'iamababymod:album'))
for name in ('swing', 'slide', 'sandbox', 'teddy_bear', 'night_light', 'changing_mat', 'playpen', 'jumper', 'high_chair', *(f'rocker_{k}' for k in ROCKERS)):
    put(D/f'iamababymod/loot_table/blocks/{name}.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'conditions': [{'condition': 'minecraft:survives_explosion'}], 'entries': [{'type': 'minecraft:item', 'name': f'iamababymod:{name}'}]}]})

# ---- Праздник: холодильник, торт, подарок, записка мишки ----
paw = lambda x, y, z, c='rose', s=1.0: [b(x-.9*s, y-.8*s, z, 1.8*s, 1.4*s, .2, c), b(x-1.5*s, y+.5*s, z, .8*s, .9*s, .2, c), b(x-.4*s, y+.9*s, z, .8*s, .9*s, .2, c), b(x+.7*s, y+.5*s, z, .8*s, .9*s, .2, c)]
def fridge(k):
    """Корпус без дверцы, перёд на севере: ножки, ушки, полочки с припасами."""
    main, dark, pair = LOOK4[k]
    out = [b(x, 0, z, 2, 1, 2, dark) for x in (1.2, 12.8) for z in (3.4, 13)]
    out += [b(.5, 1, 14.4, 15, 28.6, 1.4, main), b(.5, 1, 3, 1.3, 28.6, 11.4, main), b(14.2, 1, 3, 1.3, 28.6, 11.4, main), b(1.8, 1, 3, 12.4, 1.2, 11.4, main), b(1.8, 28.4, 3, 12.4, 1.2, 11.4, main), b(1, 29.6, 3.6, 14, .4, 11.6, dark)]
    out += [b(1.8, 2.2, 14.1, 12.4, 26.2, .3, 'white'), b(1.8, 2.2, 3.3, .3, 26.2, 10.8, 'white'), b(13.9, 2.2, 3.3, .3, 26.2, 10.8, 'white'), b(2.1, 2.2, 3.3, 11.8, .3, 10.8, 'white'), b(2.1, 28.1, 3.3, 11.8, .3, 10.8, 'white')]
    out += [b(2.1, y, 3.6, 11.8, .4, 10.4, 'sky') for y in (8, 14, 20)]
    out += [b(5.6, 27.6, 7, 4.8, .5, 3, 'cream')]                                                              # лампочка
    out += [b(3, 2.5, 6, 2.6, 4.4, 2.6, 'white'), b(3.7, 6.9, 6.7, 1.2, .8, 1.2, 'blue'), b(7, 2.5, 5.4, 2.4, 2.4, 2.4, 'rose'), b(8, 4.9, 6.4, .4, .7, .4, 'green'), b(10.2, 2.5, 7, 2.6, 2.6, 2.6, 'gold')]
    out += [b(3, 8.4, 6, 5, 2.4, 4, 'peach'), b(3, 10.8, 6, 5, .8, 4, 'pink'), b(5.2, 11.6, 7.6, .8, .8, .8, 'rose'), b(9.6, 8.4, 6.4, 2.8, 3.6, 2.8, 'mint'), b(9.8, 12, 6.6, 2.4, .6, 2.4, 'white')]
    out += [b(3 + i * 2.5, 14.4, 6.4, 1.9, 1.9, 1.9, c) for i, c in enumerate(('coral', 'green', 'gold', 'coral'))] + [b(4, 20.4, 6, 3, 2.2, 3.4, 'gold'), b(8.6, 20.4, 6.2, 1.6, 4, 1.6, 'pink'), b(11, 20.4, 6.2, 1.6, 4, 1.6, 'sky')]
    return out
def fridge_ears(k):
    """Ушки выше двух блоков, поэтому живут в модели верхней половины."""
    main, dark, pair = LOOK4[k]; out = []
    for x in (1, 10.6):
        out += [b(x, 14, 6.6, 4.4, 2.6, 2.6, main), b(x + .5, 16.6, 6.6, 3.4, .8, 2.6, main), b(x + 1.1, 17.4, 6.6, 2.2, .4, 2.6, main), b(x + .9, 14, 6.35, 2.6, 2.2, .3, pair), b(x + 1.4, 16.2, 6.35, 1.6, .5, .3, pair)]
    return out
def fridge_door(k):
    main, dark, pair = LOOK4[k]
    out = [b(.4, 1.3, 1, 15.2, 28, 2, main), b(.9, 28.6, .8, 14.2, .5, .3, 'white'), b(.9, 1.6, .8, 14.2, .5, .3, 'white'), b(.7, 5.4, .85, 14.6, .5, .3, dark), b(1.6, 2.1, 3, 12.8, 26.2, .3, 'white')]
    out += [b(.8, 13, .1, .9, 6, .6, 'silver'), b(.8, 13, .6, .9, .8, .5, 'silver'), b(.8, 18.2, .6, .9, .8, .5, 'silver')]
    out += paw(4.6, 3.6, .75, pair, .9) + paw(8, 3.6, .75, 'white', .9) + paw(11.4, 3.6, .75, pair, .9)
    out += [b(2.4, y, 3.3, 11.2, 1.8, 1.6, 'sky') for y in (4.6, 12, 19.4)] + [b(4, 6.4, 3.5, 1.2, 2.6, 1.2, 'coral'), b(7, 6.4, 3.5, 1.2, 3, 1.2, 'gold'), b(4, 13.8, 3.5, 1.4, 2, 1.2, 'white'), b(9.6, 13.8, 3.5, 1.4, 2, 1.2, 'white')]
    return out
for k in LOOK4:
    base = {'parent': 'minecraft:block/block', 'ambientocclusion': False, 'gui_light': 'side', 'textures': NT(k)}
    put(A/f'models/block/fridge_{k}.json', {**base, 'elements': fridge(k)})
    put(A/f'models/block/fridge_door_{k}.json', {**base, 'elements': fridge_door(k)})
    put(A/f'models/block/fridge_top_{k}.json', {**base, 'elements': fridge_ears(k)})
put(A/'models/item/fridge.json', {'parent': 'minecraft:block/block', 'gui_light': 'side', 'textures': NT('pink'), 'display': NVIEW(.41, -3.4), 'elements': lift(fridge('pink') + fridge_door('pink') + lift(fridge_ears('pink'), 0, 16, 0), 0, -4, 0)})
put(A/'blockstates/fridge.json', {'variants': {f'facing={f},half={h},look={k}': {'model': f'iamababymod:block/fridge_{k}' if h == 'lower' else f'iamababymod:block/fridge_top_{k}', **turned(y)} for f, y in FACING for h in ('lower', 'upper') for k in LOOK4}})

def cake(bites, lit):
    """Два яруса на подставке. Кусочки уходят с запада; на срезе виден бисквит с кремом."""
    out = [b(5, 0, 5, 6, .6, 6, 'white'), b(6.8, .6, 6.8, 2.4, 1, 2.4, 'white'), b(1, 1.6, 1, 14, .6, 14, 'sky'), b(1.3, 2.2, 1.3, 13.4, .15, 13.4, 'white')]
    body = [b(2, 2.3, 2, 12, 4.6, 12, 'cream'), b(1.85, 5.6, 1.85, 12.3, 1.5, 12.3, 'pink'), b(4.4, 7, 4.4, 7.2, 3.8, 7.2, 'cream'), b(4.25, 9.8, 4.25, 7.5, 1.2, 7.5, 'sky')]
    drip = []
    for i in range(6):                                                                                          # потёки глазури и бусинки крема
        q, h = 2.3 + i * 2, (1.4, .6, 1.8, .9, 1.5, .7)[i]
        drip += [b(q, 5.6 - h, 1.8, 1.4, h, .3, 'pink'), b(q, 5.6 - h, 13.9, 1.4, h, .3, 'pink'), b(1.8, 5.6 - h, q, .3, h, 1.4, 'pink'), b(13.9, 5.6 - h, q, .3, h, 1.4, 'pink')]
        drip += [b(q + .2, 2.3, 1.5, 1, .9, .7, 'white'), b(q + .2, 2.3, 13.8, 1, .9, .7, 'white'), b(1.5, 2.3, q + .2, .7, .9, 1, 'white'), b(13.8, 2.3, q + .2, .7, .9, 1, 'white')]
    for i in range(4):
        q, h = 4.7 + i * 1.8, (.9, 1.5, .7, 1.2)[i]
        drip += [b(q, 9.8 - h, 4.2, 1.1, h, .3, 'sky'), b(q, 9.8 - h, 11.5, 1.1, h, .3, 'sky'), b(4.2, 9.8 - h, q, .3, h, 1.1, 'sky'), b(11.5, 9.8 - h, q, .3, h, 1.1, 'sky')]
    berries = [e for x, z in ((3, 3), (12, 3), (3, 12), (12, 12)) for e in (b(x - .5, 7.1, z - .5, 2, 1.1, 2, 'white'), b(x - .1, 8.1, z - .1, 1.2, 1.2, 1.2, 'rose'), b(x + .3, 9.3, z + .3, .4, .3, .4, 'green'))]
    front = [b(6.9, 3.4, 1.7, 1, 1, .3, 'rose'), b(8.1, 3.4, 1.7, 1, 1, .3, 'rose'), b(7.1, 2.9, 1.7, 1.8, .9, .29, 'rose'), b(7.6, 2.5, 1.7, .8, .6, .28, 'rose')]
    bits = body + drip + berries + front
    if bites:
        cut, kept = 2 + bites * 12 / 7, []
        for e in bits:
            if e['to'][0] > cut + .05:
                e['from'][0] = round(max(e['from'][0], cut), 3); kept.append(e)
        top = 14 - cut
        bits = kept + [b(cut - .06, 2.4, 2.1, .1, 1.6, 11.8, 'peach'), b(cut - .06, 4, 2.1, .1, .5, 11.8, 'rose'), b(cut - .06, 4.5, 2.1, .1, 1.2, 11.8, 'peach')]
        if 4.4 < cut < 11.4: bits += [b(cut - .06, 7.1, 4.5, .1, 2.7, 7, 'peach'), b(cut - .06, 8.2, 4.5, .12, .5, 7, 'rose')]
    else:
        for (x, z), c in zip(((8, 8), (5.28, 5.76), (10.72, 5.76), (5.28, 10.24), (10.72, 10.24)), ('gold', 'rose', 'blue', 'mint', 'lilac')):
            bits += [b(x - .4, 11, z - .4, .8, 3.6, .8, c), b(x - .42, 12, z - .42, .84, .4, .84, 'white'), b(x - .42, 13.2, z - .42, .84, .4, .84, 'white'), b(x - .1, 14.6, z - .1, .2, .5, .2, 'black')]
            if lit:
                flame = [b(x - .3, 14.9, z - .3, .6, 1, .6, 'gold'), b(x - .15, 15.9, z - .15, .3, .5, .3, 'orange')]
                for e in flame: e['shade'] = False; e['neoforge_data'] = {'block_light': 15, 'sky_light': 15}
                bits += flame
    return out + bits
CAKE = {'parent': 'minecraft:block/block', 'ambientocclusion': False, 'gui_light': 'side', 'textures': {'c': 'iamababymod:block/pack_colors', 'particle': 'iamababymod:block/quilt_pink'}}
for n in range(7): put(A/f'models/block/birthday_cake_{n}.json', {**CAKE, 'elements': cake(n, False)})
put(A/'models/block/birthday_cake_lit.json', {**CAKE, 'elements': cake(0, True)})
put(A/'models/item/birthday_cake.json', {**CAKE, 'display': NVIEW(.6, -.6), 'elements': cake(0, True)})
put(A/'blockstates/birthday_cake.json', {'variants': {f'bites={n},facing={f},lit={l}': {'model': 'iamababymod:block/birthday_cake_' + ('lit' if l == 'true' and n == 0 else str(n)), **turned(y)} for n in range(7) for f, y in FACING for l in ('true', 'false')}})

present = [b(3, 0, 3, 10, 8, 10, 'pink'), b(2.4, 8, 2.4, 11.2, 2.6, 11.2, 'rose'), b(7, -.1, 2.8, 2, 8.1, 10.4, 'sky'), b(2.8, -.1, 7, 10.4, 8.1, 2, 'sky'), b(6.9, 8, 2.2, 2.2, 2.8, 11.6, 'sky'), b(2.2, 8, 6.9, 11.6, 2.8, 2.2, 'sky'),
           b(7.1, 10.7, 7.1, 1.8, 1.5, 1.8, 'blue'), b(3.6, 10.9, 7.2, 3.5, 2.4, 1.6, 'sky', {'origin': [7, 10.9, 8], 'axis': 'z', 'angle': -22.5}), b(8.9, 10.9, 7.2, 3.5, 2.4, 1.6, 'sky', {'origin': [9, 10.9, 8], 'axis': 'z', 'angle': 22.5})]
for x, y in ((4.5, 2), (10.3, 5), (4.6, 5.6), (10.6, 1.6)): present += [b(x, y, 2.9, 1.1, 1.1, .2, 'white'), b(x, y, 12.9, 1.1, 1.1, .2, 'white'), b(2.9, y, x, .2, 1.1, 1.1, 'white'), b(12.9, y, x, .2, 1.1, 1.1, 'white')]
put(A/'models/item/gift_box.json', {**CAKE, 'display': {'gui': {'rotation': [24, 215, 0], 'translation': [0, .6, 0], 'scale': [.82, .82, .82]}, 'ground': {'scale': [.45, .45, .45], 'translation': [0, 3, 0]}, 'fixed': {'scale': [.7, .7, .7]},
    'thirdperson_righthand': {'rotation': [75, 45, 0], 'translation': [0, 2.5, 0], 'scale': [.45, .45, .45]}, 'firstperson_righthand': {'rotation': [0, 35, 0], 'translation': [0, 3, 0], 'scale': [.32, .32, .32]}}, 'elements': present})
put(A/'models/block/teddy_note.json', {'parent': 'minecraft:block/block', 'textures': {'n': 'iamababymod:block/teddy_note', 'particle': 'iamababymod:block/teddy_note'},
    'elements': [el([4.5, 0, 5], [11.5, .2, 11], {'up': ('n', [0, 0, 16, 16], False), 'down': ('n', [0, 0, 1, 1], False), **{f: ('n', [0, 0, 1, 1], False) for f in SIDES}})]})
put(A/'blockstates/teddy_bear.json', {'variants': {f'away={a},facing={f}': {'model': 'iamababymod:block/' + ('teddy_note' if a == 'true' else 'teddy_bear'), **turned(y)} for f, y in FACING for a in ('true', 'false')}})
for n in ('crayons', 'universe_sock'): put(A/f'models/item/{n}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'iamababymod:item/{n}'}})
put(A/'models/item/drawing.json', {'parent': 'builtin/entity', 'gui_light': 'front', 'textures': {'particle': 'minecraft:item/paper'}, 'display': {'gui': {'rotation': [0, 0, -6]}, 'ground': {'translation': [0, 2, 0], 'scale': [.5, .5, .5]},
    'thirdperson_righthand': {'rotation': [0, 0, 0], 'translation': [0, 4, 1], 'scale': [.6, .6, .6]}, 'firstperson_righthand': {'rotation': [0, -12, 6], 'translation': [-1, 4.4, 0], 'scale': [.42, .42, .42]}}})
dyes = lambda *c: [item(f'minecraft:{x}_dye') for x in c]
put(rec/'crayons.json', shapeless([dyes('red', 'pink'), dyes('blue', 'light_blue'), dyes('yellow', 'orange'), dyes('green', 'lime'), item('minecraft:honeycomb')], 'iamababymod:crayons'))
put(rec/'fridge.json', shaped(['IWI', 'IBI', 'ISI'], {'I': item('minecraft:iron_ingot'), 'W': wool, 'B': item('minecraft:barrel'), 'S': [item('minecraft:snowball'), item('minecraft:ice')]}, 'iamababymod:fridge'))
put(rec/'birthday_cake.json', shapeless([item('minecraft:cake'), item('minecraft:sugar'), item('minecraft:sweet_berries'), tag('minecraft:candles')], 'iamababymod:birthday_cake'))
put(rec/'gift_box.json', shaped(['PSP', 'PWP', 'PPP'], {'P': paper, 'S': item('minecraft:string'), 'W': wool}, 'iamababymod:gift_box'))
one = lambda name, cond=(): {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'conditions': [{'condition': 'minecraft:survives_explosion'}, *cond], 'entries': [{'type': 'minecraft:item', 'name': f'iamababymod:{name}'}]}]}
prop = lambda name, **p: {'condition': 'minecraft:block_state_property', 'block': f'iamababymod:{name}', 'properties': p}
put(D/'iamababymod/loot_table/blocks/fridge.json', one('fridge', [prop('fridge', half='lower')]))
put(D/'iamababymod/loot_table/blocks/birthday_cake.json', one('birthday_cake', [prop('birthday_cake', bites='0')]))

# Достижения. have — получить предмет; остальное выдаёт код (Milestones)
def adv(name, icon, parent=None, have=None, criteria=('done',), frame='task', **extra):
    out = {**({'parent': f'iamababymod:{parent}'} if parent else {}),
           'display': {'icon': {'id': icon, **extra}, 'title': {'translate': f'advancements.iamababymod.{name}'}, 'description': {'translate': f'advancements.iamababymod.{name}.desc'}, 'frame': frame,
                       **({} if parent else {'background': 'minecraft:textures/block/light_blue_wool.png', 'show_toast': False, 'announce_to_chat': False})},
           'criteria': {'have': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': have}]}}} if have else {c: {'trigger': 'minecraft:impossible'} for c in criteria}}
    put(D/f'iamababymod/advancement/{name}.json', out)
dye = lambda c: {'components': {'minecraft:dyed_color': {'rgb': c}}}
adv('root', 'iamababymod:diaper', have='iamababymod:diaper', **dye(0xF38BAA))
adv('pack', 'iamababymod:diaper_pack', 'root', have='iamababymod:diaper_pack')
adv('collector', 'iamababymod:diaper', 'pack', criteria=PATTERNS, frame='challenge', **dye(0xFED83D))
adv('friends', 'iamababymod:diaper', 'pack', criteria=HEROES, frame='challenge', components={'iamababymod:design': 'bunny'})
adv('rattle', 'iamababymod:rattle', 'root', have='iamababymod:rattle')
adv('teether', 'iamababymod:teether', 'root', have='iamababymod:teether')
adv('tooth', 'iamababymod:teether', 'teether', components={'iamababymod:design': 'bunny'}, frame='goal')
adv('teeth_all', 'iamababymod:teether', 'tooth', components={'iamababymod:design': 'unicorn'}, frame='challenge')
adv('pacifier', 'iamababymod:pacifier', 'root', have='iamababymod:pacifier')
adv('teddy', 'iamababymod:teddy_bear', 'root')
adv('cozy_night', 'iamababymod:night_light', 'teddy', frame='goal')
adv('nanny', 'iamababymod:baby_bottle', 'root')
adv('nanny_shop', 'minecraft:emerald', 'nanny')
adv('dressed', 'iamababymod:tutu', 'root', frame='goal')
adv('nanny_pat', 'minecraft:pink_petals', 'nanny')
adv('hand', 'iamababymod:crib_moon', 'nanny', frame='goal')
adv('tights', 'iamababymod:tights', 'nanny', components={'iamababymod:design': 'bunny'})
adv('omnipresence', 'minecraft:feather', 'tights', frame='challenge')
adv('safe_zone', 'iamababymod:teddy_bear', 'teddy', frame='goal')
adv('nanny_guard', 'minecraft:netherite_sword', 'nanny', frame='goal')
adv('keter', 'minecraft:nether_star', 'nanny_best', frame='challenge')
adv('crib', 'iamababymod:crib_moon', 'teddy')
adv('pen', 'iamababymod:playpen', 'teddy')
adv('jumper', 'iamababymod:jumper', 'pen', frame='challenge')
adv('chair', 'iamababymod:high_chair', 'pen')
adv('rocker', 'iamababymod:rocker_midnight', 'pen')
adv('rockers', 'iamababymod:rocker_cloud', 'rocker', criteria=list(ROCKERS), frame='challenge')
adv('stroll', 'iamababymod:stroller_midnight', 'nanny')
adv('strollers', 'iamababymod:stroller_cloud', 'stroll', criteria=list(STROLLERS), frame='challenge')
adv('stroll_awake', 'minecraft:clock', 'stroll', frame='goal')
adv('hide', 'minecraft:chest', 'nanny', frame='goal')
adv('swing', 'iamababymod:swing', 'pen', frame='goal')
adv('slide', 'iamababymod:slide', 'pen')
adv('sand', 'iamababymod:sandbox', 'pen')
adv('album', 'iamababymod:album', 'nanny', frame='challenge')
adv('mat', 'iamababymod:changing_mat', 'pack')
adv('drawing', 'iamababymod:crayons', 'root')
adv('drawing_gift', 'iamababymod:fridge', 'drawing', frame='goal')
adv('birthday', 'iamababymod:birthday_cake', 'nanny', frame='challenge')
adv('sock', 'iamababymod:universe_sock', 'birthday', frame='goal')
adv('teddy_alive', 'iamababymod:teddy_bear', 'cozy_night', frame='challenge')
adv('rescue', 'iamababymod:rattle', 'nanny', frame='goal')
adv('boss', 'minecraft:dragon_head', 'nanny_guard', frame='challenge')
adv('nanny_war', 'minecraft:totem_of_undying', 'boss', frame='challenge')
adv('nanny_best', 'minecraft:poppy', 'nanny', frame='challenge')

put(D/'minecraft/tags/item/dyeable.json', {'values': ['iamababymod:diaper', 'iamababymod:diaper_pack', 'iamababymod:pacifier', 'iamababymod:rattle', 'iamababymod:teether', 'iamababymod:bodysuit', 'iamababymod:tutu', 'iamababymod:tights', 'iamababymod:sundress', 'iamababymod:overalls', 'iamababymod:warm_hat', 'iamababymod:rubber_boots']})
put(D/'neoforge/data_maps/item/compostables.json', {'values': {'iamababymod:used_diaper': {'chance': 0.3}}})

# Звуки самого Minecraft с другой высотой и громкостью
ev = lambda n, p=1.0, v=1.0: {'name': f'minecraft:{n}', 'type': 'event', 'pitch': p, 'volume': v}
fl = lambda n, p=1.0, v=1.0: {'name': f'minecraft:{n}', 'pitch': p, 'volume': v}
S = {'diaper_crinkle': [ev('item.book.page_turn', 1.4), ev('item.armor.equip_leather', 1.4)],
     'diaper_used': [ev('item.bottle.fill', 1.0, 0.6)],
     'pacifier_in': [fl('random/pop')], 'pacifier_out': [fl('random/pop')],
     'pacifier_suck': [ev('entity.axolotl.idle_air', 1.5)],
     'toss_turn': [ev('block.wool.step'), ev('block.wool.break', 1.0, 0.7)],
     'lullaby': [ev('block.note_block.bell')],
     'teddy_squeak': [fl('random/pop', 1.6), ev('block.wool.place', 1.3)],
     'rattle': [ev('block.note_block.hat', 1.5), ev('block.note_block.chime', 1.8, 0.35), ev('block.note_block.hat', 1.8)],
     'teether': [ev('block.slime_block.step', 1.7, 0.7), ev('block.slime_block.hit', 1.9, 0.7), ev('block.honey_block.step', 1.6, 0.8)],
     'tooth': [ev('block.amethyst_block.chime', 1.5), ev('block.note_block.chime', 1.6, 0.6)],
     'sleepy_purr': [ev('entity.cat.purr')],
     'boing': [ev('entity.slime.jump_small', 1.3), ev('block.slime_block.step', 1.5)],
     'pen_balls': [fl('random/pop', 0.8, 0.7), fl('random/pop', 1.1, 0.6), ev('block.bamboo_wood.hit', 1.6, 0.6)],
     'tray_bang': [ev('block.wood.hit', 1.3), ev('block.bamboo_wood.hit', 1.0)],
     'powder_puff': [ev('block.wool.break', 1.6), ev('entity.puffer_fish.blow_out', 1.5, 0.6)]}
own = lambda n, v=1.0: {'name': f'iamababymod:{n}', 'volume': v}
for k, files in {'hum': 4, 'kiai': 6, 'mobile': 4, 'fuss': 3, 'blades': 4, 'rescue': 4, 'nanny_oh': 2, 'nanny_hey': 2, 'nanny_ah': 2, 'nanny_stop': 4, 'nanny_got': 2, 'bonk': 4, 'wee': 6, 'nanny_seek': 2, 'nanny_found': 2, 'nanny_smile': 2, 'nanny_bday': 2, 'nanny_candles': 2, 'nanny_forme': 2, 'nanny_squeal': 1, 'nanny_sisters': 4, 'nanny_together': 2}.items(): S[k] = [own(f'{k}{i + 1}') for i in range(files)]
english = {'nanny_oh': 2, 'nanny_hey': 2, 'nanny_ah': 2, 'nanny_stop': 4, 'nanny_got': 2, 'nanny_seek': 2, 'nanny_found': 2, 'nanny_smile': 2, 'nanny_bday': 2, 'nanny_candles': 2, 'nanny_forme': 2, 'nanny_sisters': 4, 'nanny_together': 2}  # тот же список в client/Voice
put(A/'sounds.json', {k: {'subtitle': f'subtitles.iamababymod.{k}', 'sounds': v} for k, v in S.items()}
    | {f'en.{k}': {'subtitle': f'subtitles.iamababymod.{k}', 'sounds': [own(f'en/{k}{i + 1}') for i in range(n)]} for k, n in english.items()})
