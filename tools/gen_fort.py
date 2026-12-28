"""Версия 2.2.0: крепость из подушек, плед, Страна снов (модели, картинки, измерение, рецепты).
Запуск из iamababymod: python tools/gen_fort.py (перерисует и всё из gen_park.py)"""
import math, random
from gen_park import *
import gen_clothes as G

# ---- Картинки: облако и звёздочка ----
rng = random.Random(22)
for name, a, c in (('pink', '#FFE3EE', '#FFC3DA'), ('blue', '#E2F3FF', '#B9DEFA'), ('mint', '#E3FAEE', '#BCEBD3'), ('lilac', '#EFE6FF', '#D3C2F8')):
    im = G.new(32); puffs = [(rng.random() * 32, rng.random() * 32, 7 + rng.random() * 6) for _ in range(9)]
    for x in range(32):
        for y in range(32):
            v = 0
            for px_, py_, r in puffs:
                dx = min(abs(x - px_), 32 - abs(x - px_)); dy = (y - py_ + 16) % 32 - 16
                v = max(v, 1 - math.hypot(dx, dy + 2) / r)
            G.px(im, x, y, G.mix(G.mix(c, a, .55), '#FFFFFF', min(.6, round(max(0, v) * 4) / 6)))      # мягкие ступеньки света
    G.save(im, f'block/dream_cloud_{name}')
    put(A/f'models/block/dream_cloud_{name}.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'iamababymod:block/dream_cloud_{name}'}})
put(A/'blockstates/dream_cloud.json', {'variants': {f'look={k}': {'model': f'iamababymod:block/dream_cloud_{k}'} for k in LOOK4}})
put(A/'models/item/dream_cloud.json', {'parent': 'iamababymod:block/dream_cloud_pink'})
im = G.new(32)
pts = lambda R, r, cx=16, cy=16.5: [(cx + (R if i % 2 == 0 else r) * math.sin(i * math.pi / 5), cy - (R if i % 2 == 0 else r) * math.cos(i * math.pi / 5)) for i in range(10)]
shape = G.mask(32, 32, lambda d, s: d.polygon([(x * s, y * s) for x, y in pts(14.5, 8)], fill=255))
for x, y in shape: G.px(im, x, y, G.mix('#FFF6C4', '#FFC75A', (x + y - 14) / 36))
for p in G.edge(shape): G.px(im, *p, '#D9913A')
for x, y in ((12, 15), (19, 15)): G.rect(im, x, y, 3, 1, '#7A4E2B'); G.px(im, x, y - 1 + 2, '#7A4E2B')
G.rect(im, 15, 18, 2, 1, '#7A4E2B')
for x in (9, 21): G.rect(im, x, 18, 2, 1, '#FF9FB0')
for x, y in ((15, 6), (14, 8), (15, 7)): G.px(im, x, y, '#FFFFFF')
G.save(im, 'item/dream_star')
put(A/'models/item/dream_star.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'iamababymod:item/dream_star'}})

# ---- Большая подушка: пухлая, с кантом и пуговкой ----
def cushion(k):
    main, dark, pair = LOOK4[k]
    # середина каждой стороны выпирает, рисунок при этом не рвётся: координаты картинки берём от места на блоке
    face = lambda u, v, w, h: ('q', [u, 16 - v - h, u + w, 16 - v], False)
    puff = lambda x, y, z, w, h, d: el([x, y, z], [x + w, y + h, z + d], {**{f: face(x, y, w, h) for f in ('north', 'south')}, **{f: face(z, y, d, h) for f in ('east', 'west')}, **{f: face(x, z, w, d) for f in ('up', 'down')}})
    out = [puff(.9, .9, .9, 14.2, 14.2, 14.2)]
    for i, (m, q) in enumerate(((1.9, .5), (3.4, .2), (5.2, 0))):
        n, l = 16 - 2 * m, 16 - 2 * q
        out += [puff(m, m, q, n, n, l), puff(q, m, m, l, n, n), puff(m, q, m, n, l, n)]
    out += [b(x, .7, z, 1, 14.6, 1, 'white') for x in (.7, 14.3) for z in (.7, 14.3)] + [b(.7, y, z, 14.6, 1, 1, 'white') for y in (.7, 14.3) for z in (.7, 14.3)] + [b(x, y, .7, 1, 1, 14.6, 'white') for x in (.7, 14.3) for y in (.7, 14.3)]
    for z in (-.15, 15.75): out += [b(7, 7, z, 2, 2, .4, pair)]
    for x in (-.15, 15.75): out += [b(x, 7, 7, .4, 2, 2, pair)]
    return out
for k in LOOK4: put(A/f'models/block/cushion_{k}.json', {'parent': 'minecraft:block/block', 'ambientocclusion': False, 'textures': NT(k), 'elements': cushion(k)})
put(A/'blockstates/cushion.json', {'variants': {f'look={k}': {'model': f'iamababymod:block/cushion_{k}'} for k in LOOK4}})
put(A/'models/item/cushion.json', {'parent': 'iamababymod:block/cushion_pink'})

# ---- Плед: полотно и край с бахромой ----
def edge_n(k):
    main, dark, pair = LOOK4[k]
    out = [quilt(0, -4, -.5, 16, 5.6, .7), b(0, -4.2, -.55, 16, .9, .8, 'white')]
    return out + [b(.6 + i * 2, -6 + (i % 2) * .4, -.45, .8, 2 - (i % 2) * .4, .6, main if i % 2 else 'white') for i in range(8)]
for k in LOOK4:
    main, dark, pair = LOOK4[k]
    sheet = [quilt(0, .3, 0, 16, 1.2, 16)] + [b(x, 1.5, 0, 1.4, .12, 16, 'white') for x in (3, 11.6)] + [b(0, 1.52, z, 16, .12, 1.4, 'white') for z in (3, 11.6)]
    put(A/f'models/block/blanket_{k}.json', {'parent': 'minecraft:block/block', 'ambientocclusion': False, 'textures': NT(k), 'elements': sheet})
    put(A/f'models/block/blanket_edge_{k}.json', {'parent': 'minecraft:block/block', 'ambientocclusion': False, 'textures': NT(k), 'elements': edge_n(k)})
SIDES = (('north', 0), ('east', 90), ('south', 180), ('west', 270))
put(A/'blockstates/blanket.json', {'multipart': [x for k in LOOK4 for x in [{'when': {'look': k}, 'apply': {'model': f'iamababymod:block/blanket_{k}'}}]
    + [{'when': {'look': k, d: 'false'}, 'apply': {'model': f'iamababymod:block/blanket_edge_{k}', **turned(y)}} for d, y in SIDES]]})
# в инвентаре плед сложен стопочкой
fold = [quilt(1.5, 1 + i * 2.6, 2.5, 13, 2.3, 11) for i in range(3)] + [b(1.3, 1 + i * 2.6 + .7, 2.3, 13.4, .8, 11.4, 'white') for i in range(3)] + [b(6.8, .8, 2.1, 2.4, 8, 11.8, 'rose'), b(4.6, 8.6, 6.4, 3, 1.4, 3.2, 'rose'), b(8.4, 8.6, 6.4, 3, 1.4, 3.2, 'rose'), b(7, 8.5, 7, 2, 1.8, 2, 'gold')]
put(A/'models/item/blanket.json', {'parent': 'minecraft:block/block', 'gui_light': 'side', 'ambientocclusion': False, 'textures': NT('blue'), 'display': NVIEW(.72, 1.5), 'elements': fold})

# ---- Сундучок со звездой ----
def chest(open_):
    out = [b(2, 0, 2, 12, 6.4, 12, 'pink'), b(1.6, 0, 1.6, 12.8, 1.2, 12.8, 'gold')] + [b(x, 0, z, 1.6, 6.8, 1.6, 'gold') for x in (1.7, 12.7) for z in (1.7, 12.7)]
    if open_:
        t = tilt(8, 6.6, 14, 'x', -45)
        return out + [b(2.8, 6.4, 2.8, 10.4, .15, 10.4, 'black'), b(2, 6.6, 2, 12, 1.4, 12, 'rose', t), b(2.6, 8, 2.6, 10.8, 1.8, 10.8, 'pink', t), b(1.7, 6.5, 1.7, 12.6, .7, 12.6, 'gold', t)]
    out += [b(2, 6.6, 2, 12, 2, 12, 'rose'), b(2.6, 8.6, 2.6, 10.8, 1.7, 10.8, 'pink'), b(1.7, 6.4, 1.7, 12.6, .7, 12.6, 'gold')]
    for e in star(8, 6.6, 1.0, 'gold', .8): out.append(e)
    return out + [b(7.4, 6.2, .8, 1.2, 1.2, .4, 'white')]
for n, o in (('star_chest', False), ('star_chest_open', True)): put(A/f'models/block/{n}.json', {'parent': 'minecraft:block/block', 'ambientocclusion': False, 'textures': NT('pink'), 'elements': chest(o)})
put(A/'blockstates/star_chest.json', {'variants': {f'open={str(o).lower()},facing={f}': {'model': f'iamababymod:block/star_chest{"_open" if o else ""}', **turned(y)} for o in (False, True) for f, y in FACING}})

# ---- Измерение ----
put(D/'iamababymod/dimension_type/dreamland.json', {'ultrawarm': False, 'natural': False, 'coordinate_scale': 1.0, 'has_skylight': True, 'has_ceiling': False, 'ambient_light': .7, 'fixed_time': 6000, 'monster_spawn_light_level': 0, 'monster_spawn_block_light_limit': 0,
    'piglin_safe': False, 'bed_works': False, 'respawn_anchor_works': False, 'has_raids': False, 'logical_height': 256, 'min_y': 0, 'height': 256, 'infiniburn': '#minecraft:infiniburn_overworld', 'effects': 'iamababymod:dreamland'})
put(D/'iamababymod/dimension/dreamland.json', {'type': 'iamababymod:dreamland', 'generator': {'type': 'minecraft:flat', 'settings': {'layers': [], 'biome': 'iamababymod:dreamland', 'features': False, 'lakes': False, 'structure_overrides': []}}})
hexi = lambda c: int(c, 16)
put(D/'iamababymod/worldgen/biome/dreamland.json', {'has_precipitation': False, 'temperature': .8, 'downfall': .4, 'carvers': {}, 'features': [], 'spawn_costs': {}, 'spawners': {},
    'effects': {'sky_color': hexi('E9B7F0'), 'fog_color': hexi('FFDDEB'), 'water_color': hexi('A9D8FF'), 'water_fog_color': hexi('CFE8FF'), 'grass_color': hexi('BCEBD3'), 'foliage_color': hexi('FFC3DA'), 'particle': {'options': {'type': 'minecraft:end_rod'}, 'probability': .0012}}})

# ---- Рецепты, добыча, достижения ----
feather = item('minecraft:feather')
put(rec/'cushion.json', shaped(['WFW', 'FWF', 'WFW'], {'W': wool, 'F': feather}, 'iamababymod:cushion', 6))
put(rec/'blanket.json', shaped(['WWW', 'SSS'], {'W': wool, 'S': item('minecraft:string')}, 'iamababymod:blanket', 6))
for n in ('cushion', 'blanket', 'dream_cloud'): put(D/f'iamababymod/loot_table/blocks/{n}.json', one(n))
adv('fort', 'iamababymod:cushion', 'teddy', frame='goal')
adv('pillow', 'iamababymod:pillow', 'nanny', frame='challenge')
adv('dreamland', 'iamababymod:dream_cloud', 'cozy_night', frame='goal')
adv('dream_all', 'iamababymod:dream_star', 'dreamland', frame='challenge')
