"""Версия 2.1.0: карусель, санки, снеговик, лужа, воздушные змеи (модели, рецепты, картинки).
Запуск из iamababymod: python tools/gen_park.py (перерисует и всё из gen_data.py)"""
import random
from gen_data import *

def disc(x, z, R, y, h, colour, step=3):
    """Круг из полосок вдоль x; colour — цвет или функция от номера полоски."""
    out, n = [], int(-(-2 * R // step))
    for i in range(n):
        a = -n * step / 2 + i * step; m = min(abs(a), abs(a + step)) if a * (a + step) > 0 else 0
        w = max(0, R * R - (m + step * .35) ** 2) ** .5
        if w > .5: out.append(b(x - w, y + i * .002, z + a, 2 * w, h, step, colour(i) if callable(colour) else colour))
    return out

# ---- Карусель: круг с полом, крыша-шатёр и четыре зверя. Крутит их client/NurseryRenderer.java ----
FAR = 17.92  # от столбика до зверя, как RADIUS в CarouselSeat
def ring(k):
    main, dark, pair = LOOK4[k]
    out = disc(8, 8, 23.6, 0, 1.2, dark) + disc(8, 8, 22.8, 1.2, .8, lambda i: 'cream' if i % 2 else 'white')
    out += disc(8, 8, 8, 2, 1, main, 2) + [b(5, 3, 5, 6, 29, 6, 'white')]
    for i in range(6): out += [b(4.7, 4.5 + i * 4.6, 4.7, 6.6, 1.5, 6.6, main if i % 2 else pair)]
    for f in range(4): out += paw(8, 15 + f * 4 - f * 4, 4.55, dark) if f == 0 else []
    for x, z in ((.4, 8 + FAR), (8 - FAR, .4), (15.6, 8 - FAR), (8 + FAR, 15.6)):
        out += [b(x - .3, 2, z - .3, .6, 30, .6, 'gold'), b(x - 1.1, 2, z - 1.1, 2.2, .7, 2.2, 'gold')]
    return out
def roof(k):
    main, dark, pair = LOOK4[k]
    out = [b(5, 0, 5, 6, 8, 6, 'white')]
    for x, z in ((.4, 8 + FAR), (8 - FAR, .4), (15.6, 8 - FAR), (8 + FAR, 15.6)): out.append(b(x - .3, 0, z - .3, .6, 7, .6, 'gold'))
    for j, (R, y) in enumerate(((23.8, 6.4), (20.4, 8.4), (16.4, 10), (12.4, 11.6), (8.4, 13.2), (4.6, 14.8))): out += disc(8, 8, R, y, 2 if j == 0 else 1.7, 'white' if j % 2 else main)
    # фестончики и лампочки по краю
    for i in range(16):
        import math
        a = math.tau * i / 16; x, z = 8 + 22.2 * math.cos(a), 8 + 22.2 * math.sin(a)
        out += [b(x - 1.6, 4.6, z - 1.6, 3.2, 2, 3.2, pair if i % 2 else 'white'), b(x - 1, 3.8, z - 1, 2, .9, 2, pair if i % 2 else 'white')]
        g = b(x - .5, 3, z - .5, 1, 1, 1, 'gold'); g['neoforge_data'] = {'block_light': 15, 'sky_light': 0}; out.append(g)
    return out + [b(7.3, 16.4, 7.3, 1.4, 2, 1.4, 'gold')] + star(8, 20.4, 7.2)

def eyes(y, z, w=2.9): return [e for s in (-1, 1) for e in (b(8 + s * w - .6, y, z, 1.2, 1.7, .3, 'black'), b(8 + s * w - .5, y + 1, z - .06, .5, .5, .2, 'white'), b(8 + s * (w + .5) - .6, y - 1, z + .02, 1.2, .7, .3, 'pink'))]
def saddle(c, trim='gold'): return [b(3.9, 11.4, 5.2, 8.2, 2.6, 6.4, c), b(3.8, 11, 5, 8.4, .6, 6.8, trim), b(4.6, 14, 10.4, 6.8, 1.6, 1.4, c)]
def hop(c, hoof): return [e for x in (4.5, 9.1) for e in (b(x, 4.4, .6, 2.4, 4, 2.4, c, tilt(8, 8, 2, 'x', 22.5)), b(x, 4, .5, 2.4, 1, 2.5, hoof, tilt(8, 8, 2, 'x', 22.5)), b(x, 4.4, 12.6, 2.4, 4, 2.4, c, tilt(8, 8, 14, 'x', -22.5)), b(x, 4, 12.5, 2.4, 1, 2.5, hoof, tilt(8, 8, 14, 'x', -22.5)))]
def animal(n):
    if n == 'bunny':
        out = [b(4.3, 7, 1.6, 7.4, 6.6, 13, 'white'), b(4.9, 6.5, 2.4, 6.2, 7.6, 11.4, 'white')] + hop('white', 'pink') + saddle('pink')
        out += [b(3.7, 11, -4.4, 8.6, 7.4, 7, 'white'), b(4.3, 10.5, -4, 7.4, 8.4, 6.2, 'white')] + eyes(14.2, -4.6) + [b(7.4, 13, -4.7, 1.2, .8, .4, 'rose')]
        for x in (4.6, 8.8): out += [b(x, 18.6, -1.6, 2.6, 7, 1.5, 'white'), b(x + .6, 19.2, -1.8, 1.4, 5.4, .3, 'pink')]
        return out + [b(6.2, 9.4, 14, 3.6, 3.6, 3, 'white')]
    if n == 'whale':
        out = [b(3.4, 6.6, -4, 9.2, 7, 16, 'blue'), b(4, 6, -4.6, 8, 8, 17, 'blue'), b(3.9, 5.4, -4.7, 8.2, 3, 15, 'white')] + eyes(10, -4.85, 2.8) + saddle('sky', 'white')
        out += [b(5, 8.4, 12, 6, 4.6, 4, 'blue'), b(6, 10.4, 15, 4, 3.6, 3, 'blue'), b(2.6, 14, 16, 5, 1.6, 3.4, 'blue'), b(8.4, 14, 16, 5, 1.6, 3.4, 'blue')]
        out += [b(1.8, 6.6, 1, 1.8, 1, 4, 'blue'), b(12.4, 6.6, 1, 1.8, 1, 4, 'blue'), b(7.6, 14, -2.4, .8, 3, .8, 'sky'), b(6, 16.6, -2.6, 1.6, .9, 1.2, 'sky'), b(8.4, 16.6, -2.6, 1.6, .9, 1.2, 'sky')]
        return out
    if n == 'unicorn':
        out = [b(4.4, 7, 1.6, 7.2, 6.6, 13, 'white'), b(5, 6.5, 2.4, 6, 7.4, 11.4, 'white')] + hop('white', 'lilac') + saddle('lilac')
        out += [b(5.4, 11, -1.6, 5.2, 6, 4.6, 'white'), b(4.4, 14.4, -4.6, 7.2, 6.2, 6.6, 'white'), b(5, 13.8, -7, 6, 4, 4, 'cream')] + eyes(16.8, -4.8, 2.5)
        out += [b(6, 15.6, -7.2, .7, .7, .3, 'peach'), b(9.3, 15.6, -7.2, .7, .7, .3, 'peach'), b(7.2, 20.6, -3.4, 1.6, 2, 1.6, 'gold'), b(7.5, 22.6, -3.1, 1, 2, 1, 'gold'), b(4.8, 20.4, -.6, 1.8, 2, 1.2, 'white'), b(9.4, 20.4, -.6, 1.8, 2, 1.2, 'white')]
        for i, c in enumerate(('pink', 'lilac', 'sky', 'mint', 'pink')): out.append(b(6.8 + (i % 2) * .4, 19 - i * 1.9, 1 + i * .55, 2.2, 2.4, 2, c))
        return out + [b(6.6, 11, 14.2, 2.8, 2.6, 2, 'pink'), b(6.8, 8.4, 15.4, 2.4, 3.4, 1.8, 'lilac'), b(7, 6.4, 16, 2, 2.4, 1.6, 'sky')]
    out = [b(4.2, 6.8, 1.4, 7.6, 6.8, 13, 'mint'), b(4.8, 6.2, 2.4, 6.4, 7.8, 11, 'mint'), b(5, 6, 2, 6, 2, 11, 'cream')] + hop('mint', 'gold') + saddle('orange', 'white')
    out += [b(5.2, 11, -1.2, 5.6, 5, 4.4, 'mint'), b(3.8, 13.4, -5, 8.4, 6.6, 7, 'mint'), b(4.4, 13, -6.6, 7.2, 3.6, 3, 'mint'), b(4.6, 12.9, -6.5, 6.8, 1.2, 4, 'cream')] + eyes(16.4, -5.2)
    for y, z in ((19.8, -3), (19.6, 0), (15.6, 2.4)): out += [b(7.2, y, z, 1.6, 1.8, 2, 'coral'), b(7.4, y + 1.8, z + .5, 1.2, .8, 1, 'coral')]
    return out + [b(5.6, 7.6, 14, 4.8, 4.4, 3, 'mint'), b(6.4, 8.4, 16.6, 3.2, 3, 2.6, 'mint'), b(7.2, 9.6, 18.6, 1.6, 1.8, 2, 'mint'), b(7.3, 11.6, 14.6, 1.4, 1.4, 1.6, 'coral')]
ANIMALS = ('bunny', 'whale', 'unicorn', 'dino')
for a in ANIMALS: put(A/f'models/block/carousel_{a}.json', {'textures': NT('pink'), 'elements': animal(a)})
for k in LOOK4:
    put(A/f'models/block/carousel_ring_{k}.json', {'textures': NT(k), 'elements': ring(k)})
    put(A/f'models/block/carousel_roof_{k}.json', {'textures': NT(k), 'elements': roof(k)})
    put(A/f'models/block/carousel_{k}.json', {'parent': 'minecraft:block/block', 'textures': NT(k), 'elements': [b(5, 0, 5, 6, .1, 6, 'white')]})
put(A/'blockstates/carousel.json', {'variants': {f'look={k}': {'model': f'iamababymod:block/carousel_{k}'} for k in LOOK4}})
def spun(parts, i):
    """Повернуть деталь по кругу на i четвертей (наклоны не нужны картинке)."""
    out = json.loads(json.dumps(parts))
    for e in out:
        e.pop('rotation', None)
        for _ in range(i):
            (ax, ay, az), (bx, by, bz) = e['from'], e['to']
            e['from'], e['to'] = [round(16 - bz, 3), ay, ax], [round(16 - az, 3), by, bx]
            f = e['faces']; e['faces'] = {{'north': 'east', 'east': 'south', 'south': 'west', 'west': 'north'}.get(s, s): q for s, q in f.items()}
    return out
whole = ring('pink') + lift(roof('pink'), 0, 32, 0)
for i, a in enumerate(ANIMALS): whole += spun(lift(spun(animal(a), 3), 0, 0, FAR), i)
view = NVIEW(.62, -5); view['gui']['rotation'] = [18, 225, 0]
put(A/'models/item/carousel.json', {'parent': 'minecraft:block/block', 'gui_light': 'side', 'ambientocclusion': False, 'textures': NT('pink'), 'display': view, 'elements': scaled(whole, .5)})

# ---- Санки ----
def sled(k):
    main, dark, pair = LOOK4[k]
    out = []
    for x in (2.2, 12.4):
        out += [b(x, 0, -2, 1.4, 1.2, 20, 'silver'), b(x, .6, -3.6, 1.4, 1.2, 2, 'silver'), b(x, 1.6, -4.8, 1.4, 1.8, 1.6, 'silver'), b(x, 3.2, -5.4, 1.4, 2.2, 1.4, 'silver'), b(x, 5.2, -5, 1.4, 1.2, 1.8, 'silver')]
        out += [b(x + .1, 1.2, z, 1.2, 3.6, 1.4, 'white') for z in (1, 13.6)]
    out += [b(2, 4.8, z, 12, .9, 1.6, 'white') for z in (.8, 13.4)] + [b(1.6 + i * 3.3, 5.6, -2.6, 2.9, .9, 20, main if i % 2 == 0 else 'white') for i in range(4)]
    out += [b(2, 5.5, -3.6, 12, 1.1, 1.3, dark), b(2.2, 4.9, -5.2, 11.6, .9, .9, dark), quilt(2.4, 6.5, 2.2, 11.2, .9, 13.2)]
    out += [b(2, 6.5, 16, 1.2, 7, 1.2, 'white'), b(12.8, 6.5, 16, 1.2, 7, 1.2, 'white'), b(1.6, 9.6, 15.8, 12.8, 3.8, 1.5, main), b(2.6, 13.4, 15.9, 10.8, 1.3, 1.3, main), b(5.6, 14.7, 16, 4.8, .8, 1.1, main)]
    out += [b(5.4, 10.4, 15.6, 2.2, 2.2, .4, pair), b(8.4, 10.4, 15.6, 2.2, 2.2, .4, pair), b(7.4, 10.9, 15.5, 1.2, 1.2, .5, 'gold')]        # бантик
    return out
for k in LOOK4:
    put(A/f'models/block/sled_{k}.json', {'textures': NT(k), 'elements': sled(k)})
    put(A/f'models/item/sled_{k}.json', {'parent': 'minecraft:block/block', 'gui_light': 'side', 'ambientocclusion': False, 'textures': NT(k), 'display': NVIEW(.6, -1), 'elements': sled(k)})

# ---- Снеговик ----
def ball(y, R):
    c = y + R; o = lambda p, q, s: b(8 - R * p, c - R * q, 8 - R * s, 2 * R * p, 2 * R * q, 2 * R * s, 'white')
    return [o(1, .55, .55), o(.55, 1, .55), o(.55, .55, 1), o(.93, .4, .72), o(.72, .4, .93), o(.82, .72, .82), o(.6, .9, .74), o(.74, .9, .6)]
balls = [ball(-.6, 6.6), ball(10.4, 4.9), ball(18, 4.1)]
COAL = [e for s in (-1, 1) for e in (b(8 + s * 1.6 - .5, 22.6, 3.75, 1, 1.4, .6, 'black'), b(8 + s * 2.6 - .5, 21.2, 4, 1, .6, .5, 'pink'))] + [b(6.4 + i * .8, 20.2 + abs(i - 1.5) * .35 - .2, 4.05, .6, .5, .5, 'black') for i in range(4)] + [b(7.5, y, z, 1, 1, .6, 'black') for y, z in ((12.4, 2.75), (15, 2.85), (17, 3.6))]
ARMS = [e for s in (-1, 1) for e in (b(8 + (4.4 if s > 0 else -9.4), 15.2, 7.6, 5, .8, .8, 'orange', tilt(8 + s * 4.4, 15.6, 8, 'z', s * 22.5)), b(8 + s * 8 - .4, 16.6, 7.6, .8, 2.4, .8, 'orange'))]
NOSE = [b(7.4, 21.4, 2, 1.2, 1.2, 2, 'orange'), b(7.6, 21.6, .8, .8, .8, 1.2, 'orange')]
def scarf(k):
    main, dark, pair = LOOK4[k]
    return [b(3.9, 18, 3.9, 8.2, 1.9, 8.2, main), b(3.6, 18.4, 4.6, 8.8, 1.1, 6.8, main), b(4.6, 18.4, 3.6, 6.8, 1.1, 8.8, main), b(9.2, 13.2, 2.7, 2, 5.6, 1.1, main), b(9.2, 14.4, 2.65, 2, .9, 1.2, 'white'), b(9.2, 16.4, 2.65, 2, .9, 1.2, 'white')] + [b(9.2 + i * .75, 12.5, 2.8, .5, .7, .9, dark) for i in range(3)]
SN = {'parent': 'minecraft:block/block', 'ambientocclusion': False, 'textures': NT('pink')}
for i, x in enumerate(balls, 1): put(A/f'models/block/snowman_{i}.json', {**SN, 'elements': x})
put(A/'models/block/snowman_coal.json', {**SN, 'elements': COAL + ARMS}); put(A/'models/block/snowman_nose.json', {**SN, 'elements': NOSE})
for k in LOOK4: put(A/f'models/block/snowman_scarf_{k}.json', {**SN, 'textures': NT(k), 'elements': scarf(k)})
part = lambda when, m: [{'when': {**when, 'facing': f}, 'apply': {'model': f'iamababymod:block/snowman_{m}', **turned(y)}} for f, y in FACING]
put(A/'blockstates/snowman.json', {'multipart': [{'apply': {'model': 'iamababymod:block/snowman_1'}}, {'when': {'balls': '2|3'}, 'apply': {'model': 'iamababymod:block/snowman_2'}}, {'when': {'balls': '3'}, 'apply': {'model': 'iamababymod:block/snowman_3'}}]
    + part({'coal': 'true'}, 'coal') + part({'nose': 'true'}, 'nose') + [x for k in LOOK4 for x in part({'scarf': 'true', 'look': k}, f'scarf_{k}')]})
put(A/'models/item/snowman.json', {**SN, 'gui_light': 'side', 'display': {'gui': {'rotation': [24, 215, 0], 'translation': [0, 1.6, 0], 'scale': [.95, .95, .95]}, 'ground': {'scale': [.4, .4, .4], 'translation': [0, 3, 0]}, 'fixed': {'scale': [.6, .6, .6]},
    'thirdperson_righthand': {'translation': [0, 2.5, 0], 'scale': [.4, .4, .4]}, 'firstperson_righthand': {'translation': [0, 3, 0], 'scale': [.4, .4, .4]}}, 'elements': balls[0]})

# ---- Лужа ----
for n in range(3):
    put(A/f'models/block/puddle_{n}.json', {'parent': 'minecraft:block/block', 'render_type': 'minecraft:translucent', 'ambientocclusion': False, 'textures': {'p': f'iamababymod:block/puddle_{n}', 'particle': f'iamababymod:block/puddle_{n}'},
        'elements': [el([0, .2, 0], [16, .25, 16], {'up': ('p', [0, 0, 16, 16], False)})]})
put(A/'blockstates/puddle.json', {'variants': {f'size={n}': [{'model': f'iamababymod:block/puddle_{n}', **turned(y)} for y in (0, 90, 180, 270)] for n in range(3)}})

KITES = ('bunny', 'whale', 'dino', 'octopus')
for k in KITES: put(A/f'models/item/kite_{k}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'iamababymod:item/kite_{k}'}})

# ---- Рецепты, добыча, достижения ----
WOOL4 = {'pink': 'pink', 'blue': 'light_blue', 'mint': 'lime', 'lilac': 'purple'}
put(rec/'carousel.json', shaped(['WGW', 'SIS', 'PNP'], {'W': wool, 'G': item('minecraft:gold_ingot'), 'S': item('minecraft:saddle') if False else item('minecraft:string'), 'I': item('minecraft:iron_block'), 'P': planks, 'N': item('minecraft:note_block')}, 'iamababymod:carousel'))
for k, w in WOOL4.items(): put(rec/f'sled_{k}.json', shaped(['W W', 'PPP', 'I I'], {'W': item(f'minecraft:{w}_wool'), 'P': planks, 'I': item('minecraft:iron_ingot')}, f'iamababymod:sled_{k}'))
for k, w in zip(KITES, WOOL4.values()): put(rec/f'kite_{k}.json', shaped(['PDP', 'PIP', ' S '], {'P': paper, 'D': item(f'minecraft:{w}_dye'), 'I': item('minecraft:stick'), 'S': item('minecraft:string')}, f'iamababymod:kite_{k}'))
snow = item('minecraft:snowball')
put(rec/'snowman.json', shaped(['SS', 'SS'], {'S': item('minecraft:snow_block')}, 'iamababymod:snowman', 3))
put(rec/'rubber_boots.json', shaped(['W W', 'K K'], {'W': wool, 'K': [item('minecraft:slime_ball'), item('minecraft:dried_kelp'), item('minecraft:honeycomb')]}, 'iamababymod:rubber_boots'))
put(D/'iamababymod/loot_table/blocks/carousel.json', one('carousel'))
adv('puddle', 'iamababymod:rubber_boots', 'nanny', frame='goal')
adv('snowman', 'iamababymod:snowman', 'nanny', frame='goal')
adv('sled', 'iamababymod:sled_pink', 'snowman', frame='challenge')
adv('carousel', 'iamababymod:carousel', 'pen', frame='goal')
adv('kite', 'iamababymod:kite_bunny', 'pen', frame='goal')
