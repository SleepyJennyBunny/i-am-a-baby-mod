"""Версия 3.3.0: телевизор и домашние вещи. Запуск из iamababymod: python tools/gen_tv.py (перерисует и всё из gen_notebook.py)"""
from gen_notebook import *
import gen_data as M
from gen_data import b, quilt, bear, star, lift, turned, NVIEW, NT, FACING, one, prop

def model(name, parts, look='pink', **extra):
    put(A/f'models/block/{name}.json', {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'ambientocclusion': False, 'textures': NT(look), 'elements': parts, **extra})
def thing(name, scale, y, parts, look='pink'):
    put(A/f'models/item/{name}.json', {'parent': 'minecraft:block/block', 'gui_light': 'side', 'textures': NT(look), 'display': NVIEW(scale, y), 'elements': parts})
def glow(parts):
    for e in parts: e['shade'] = False; e['neoforge_data'] = {'block_light': 15, 'sky_light': 15}
    return parts
def heart(x, y, z, c, s=1.0, d=.3):
    return [b(x - 1.6*s, y + 1*s, z, 1.3*s, 1.1*s, d, c), b(x + .3*s, y + 1*s, z, 1.3*s, 1.1*s, d, c), b(x - 1.6*s, y + .5*s, z + .01, 3.2*s, .9*s, d - .02, c), b(x - 1*s, y - .1*s, z + .015, 2*s, .7*s, d - .03, c), b(x - .5*s, y - .7*s, z + .02, 1*s, 1*s, d - .04, c)]

# ---------- Телевизор: 48x32, экран 44x24.75 (те же числа в client/TvClient.Renderer) ----------
tv = [b(-15.8, 3.6, 6.6, 47.6, 28, 2.6, 'white'), b(-14, 5.2, 6.5, 44, 24.75, .3, 'black'),
      b(-15.8, 29.95, 6, 47.6, 1.65, .7, 'pink'), b(-15.8, 3.6, 6, 47.6, 1.6, .7, 'pink'), b(-15.8, 5.2, 6, 1.8, 24.75, .7, 'pink'), b(30, 5.2, 6, 1.8, 24.75, .7, 'pink'),
      b(-8, 9, 9.2, 32, 16, 1.2, 'cream'), b(6, 1, 7, 4, 2.8, 2.4, 'white'), b(0, 0, 5, 16, 1, 6.4, 'pink'), b(.6, 1, 5.6, 14.8, .3, 5.2, 'rose'),
      b(28.4, 4, 5.9, 1, .8, .2, 'mint')] + heart(8, 4.1, 5.8, 'rose', .55, .25)
ear = lambda x: [b(x, 15.6, 6.8, 6, 2, 2.2, 'pink'), b(x + .8, 17.6, 6.8, 4.4, 1.6, 2.2, 'pink'), b(x + 1.6, 15.6, 6.6, 2.8, 2.2, .3, 'rose')]
model('tv', tv); model('tv_top', ear(-11) + ear(21)); model('tv_part', [])
put(A/'blockstates/tv.json', {'variants': {f'facing={f},part={p}': {'model': 'iamababymod:block/' + {1: 'tv', 4: 'tv_top'}.get(p, 'tv_part'), **turned(y)} for f, y in FACING for p in range(6)}})
squeeze = json.loads(json.dumps(tv + lift(ear(-11) + ear(21), 0, 12.4, 0)))
for e in squeeze: e['from'][1] = min(32, e['from'][1]); e['to'][1] = min(32, e['to'][1])
thing('tv', .27, -1.4, [e for e in squeeze if e['from'][1] < e['to'][1]])

# ---------- Плита ----------
def stove(on):
    out = [b(0, 0, 1, 16, 14, 15, 'white'), b(0, 14, .6, 16, 1, 15.4, 'pink'), b(0, 15, 14.4, 16, 4.4, 1.6, 'white'), b(0, 19.4, 14.2, 16, .8, 1.8, 'pink'), b(1.6, 0, .6, 12.8, 1.2, .5, 'rose'),
           b(1.8, 2.4, .5, 12.4, 7.4, .6, 'pink'), b(3, 3.4, .3, 10, 5, .4, 'black'), b(3, 9.4, -.4, 10, .8, .8, 'silver'), b(3.2, 9.4, .2, .7, .7, .5, 'silver'), b(12.1, 9.4, .2, .7, .7, .5, 'silver')]
    out += [b(1.6 + i * 3.6, 11.4, .3, 1.8, 1.8, .8, ('gold', 'sky', 'sky', 'gold')[i]) for i in range(4)] + [b(2.3 + i * 3.6, 12.2, .1, .4, .9, .3, 'white') for i in range(4)]
    for x, z in ((1.6, 2), (9.2, 2), (1.6, 8.6), (9.2, 8.6)): out += [b(x, 15, z, 5.2, .3, 5.2, 'silver'), b(x + 1, 15.3, z + 1, 3.2, .15, 3.2, 'coral' if on and (x, z) in ((9.2, 2), (1.6, 8.6)) else 'black')]
    out += [b(2, 15.5, 9, 4.4, 3.4, 4.4, 'sky'), b(1.8, 18.9, 8.8, 4.8, .5, 4.8, 'blue'), b(3.7, 19.4, 10.7, 1, .8, 1, 'gold'), b(1.1, 17.4, 10.6, .9, .6, 1.2, 'blue'), b(6.4, 17.4, 10.6, .9, .6, 1.2, 'blue')]   # кастрюлька
    out += [b(9.5, 15.5, 2.4, 4.6, 1.1, 4.6, 'rose'), b(9.9, 16.3, 2.8, 3.8, .35, 3.8, 'cream' if on else 'navy'), b(11.4, 16, -1.6, .9, .6, 4, 'navy')]                                                # сковородка
    if on: out += glow([b(3.6, 3.9, .22, 8.8, 4, .2, 'orange'), b(5, 4.4, .16, 6, 2, .2, 'gold')]) + [b(11, 16.6, 4, 1.5, .3, 1.5, 'gold')]
    return out + heart(8, 16.6, 14.2, 'rose', .9)

# ---------- Раковина ----------
def sink(on):
    out = [b(0, 0, 1, 16, 12, 15, 'white'), b(.8, 1.2, .5, 7, 9.8, .6, 'sky'), b(8.2, 1.2, .5, 7, 9.8, .6, 'sky'), b(6.4, 6, 0, .8, 2, .6, 'gold'), b(8.8, 6, 0, .8, 2, .6, 'gold'),
           b(0, 12, .4, 16, 1, 1.8, 'cream'), b(0, 12, 12.4, 16, 1, 3.6, 'cream'), b(0, 12, 2.2, 2, 1, 10.2, 'cream'), b(14, 12, 2.2, 2, 1, 10.2, 'cream'), b(2, 12, 2.2, 12, .2, 10.2, 'silver'),
           b(7.2, 13, 13, 1.6, 5, 1.6, 'silver'), b(7.2, 17.2, 8, 1.6, 1.2, 5.2, 'silver'), b(7.4, 16.4, 8, 1.2, 1, 1.2, 'silver'), b(4.6, 13, 13.2, 1.4, 1.6, 1.4, 'rose'), b(10, 13, 13.2, 1.4, 1.6, 1.4, 'blue'),
           b(12.6, 13, 12.8, 2, 3, 2, 'pink'), b(13.2, 16, 13.4, .8, 1, .8, 'white'), b(1, 13, 12.8, 2.6, 1, 2.2, 'gold'), b(1, 14, 12.8, 2.6, .4, 2.2, 'mint')]
    if on: out += [b(7.6, 12.5, 8.2, .8, 4, .8, 'sky'), b(2, 12.2, 2.2, 12, .4, 10.2, 'sky')] + [b(x, 12.5, z, s, s * .7, s, 'white') for x, z, s in ((3, 4, 1.8), (4.6, 5.4, 1.2), (10, 8.4, 2), (11.4, 6.8, 1.4), (6, 9.8, 1.5), (9, 3.4, 1.3))]
    return out + heart(4.2, 5.6, .3, 'white', .7) + heart(11.8, 5.6, .3, 'white', .7)

# ---------- Стиральная машинка с мордочкой мишки ----------
def washer(on):
    out = [b(0, 0, 1, 16, 15, 15, 'white'), b(0, 15, .8, 16, 1, 15.2, 'pink'), b(0, 12, .7, 16, 3, .4, 'pink'), b(1, 12.6, .4, 5, 1.8, .4, 'cream'), b(7.4, 12.7, .4, 1.7, 1.7, .5, 'gold'), b(10.4, 12.8, .4, 4.6, 1.4, .4, 'mint' if on else 'navy'),
           b(3.6, 2.6, .5, 8.8, 7.6, .6, 'rose'), b(4.4, 1.8, .5, 7.2, 9.2, .59, 'rose'), b(4.6, 3.4, .2, 6.8, 6, .5, 'sky' if on else 'black'), b(5.4, 2.7, .2, 5.2, 7.4, .49, 'sky' if on else 'black'), b(12, 5.4, .1, .8, 2.2, .6, 'silver'),
           b(1, 0, .8, 2, .6, .3, 'silver'), b(13, 0, .8, 2, .6, .3, 'silver')]
    out += [b(1.6, 16, 5, 4, 2.4, 1.6, 'pink'), b(10.4, 16, 5, 4, 2.4, 1.6, 'pink'), b(2.5, 16, 4.8, 2.2, 1.5, .3, 'rose'), b(11.3, 16, 4.8, 2.2, 1.5, .3, 'rose')]          # ушки
    out += ([b(5.4, 3, 0, 3, 2.2, .3, 'pink'), b(7.6, 4.6, -.05, 2.8, 2, .3, 'gold'), b(5, 5.4, .02, 2.4, 1.6, .3, 'lilac'), b(8.2, 7.4, 0, 1.2, 1.2, .3, 'white'), b(6, 7.8, 0, .9, .9, .3, 'white'), b(9.6, 3.4, 0, .8, .8, .3, 'white')]
            if on else [b(6, 6.4, .1, .8, 1, .2, 'white'), b(9.2, 6.4, .1, .8, 1, .2, 'white'), b(7.4, 5, .1, 1.2, .5, .2, 'pink')])
    return out

# ---------- Гладильная доска ----------
def ironing(on):
    leg = lambda x, a: b(x, .2, 7.4, 1, 13.4, 1.2, 'silver', {'origin': [8, 6.6, 8], 'axis': 'z', 'angle': a})
    out = [leg(7.5, 22.5), leg(7.5, -22.5), b(1, 0, 4.6, 1.6, .8, 6.8, 'rose'), b(13.4, 0, 4.6, 1.6, .8, 6.8, 'rose'), b(.2, 12.2, 4.4, 13, .8, 7.2, 'silver'), quilt(0, 13, 4, 13.4, 1, 8), quilt(13.4, 13, 5, 1.6, 1, 6), quilt(15, 13, 6.2, 1, 1, 3.6)]
    x, y = (4.6, 14.6) if on else (1.2, 14)
    out += [b(7.2, 14, 5, 5, .5, 6, 'sky'), b(7.6, 14.5, 5.4, 4.2, .3, 5.2, 'white')] if not on else [b(3.4, 14, 4.8, 9, .3, 6.4, 'sky')]
    return out + [b(x, y, 6.4, 5, .6, 3.2, 'silver'), b(x + .2, y + .6, 6.6, 4.2, 1.4, 2.8, 'rose'), b(x + .6, y + 2, 7.4, .7, 1.4, 1.2, 'white'), b(x + 3.2, y + 2, 7.4, .7, 1.4, 1.2, 'white'), b(x + .6, y + 3.3, 7.3, 3.4, .8, 1.4, 'white')]

# ---------- Торшер-облачко ----------
def lamp(on):
    shade = [b(3, 20, 3, 10, 5.4, 10, 'cream' if on else 'pink'), b(4, 25.4, 4, 8, 1.6, 8, 'cream' if on else 'pink'), b(2.4, 19.2, 2.4, 11.2, 1.2, 11.2, 'gold' if on else 'rose')]
    return [b(4, 0, 4, 8, 1, 8, 'pink'), b(5, 1, 5, 6, .8, 6, 'rose'), b(7.3, 1.8, 7.3, 1.4, 17.6, 1.4, 'white'), b(6.9, 10, 6.9, 2.2, 1.2, 2.2, 'gold'), b(11, 14.6, 7.8, .3, 4.8, .3, 'white'), b(10.7, 13.4, 7.5, .9, 1.2, .9, 'gold')] \
        + (glow(shade) if on else shade) + heart(8, 21.6, 2.8, 'rose' if on else 'white', 1.1)

# ---------- Тумба под телевизор: соседние встают вплотную ----------
def cabinet(on):
    return [b(0, 1, 1.4, 16, 10, 14.6, 'white'), b(0, 11, 1, 16, 1, 15, 'pink'), b(0, 0, 2, 16, 1, 13, 'rose'), b(.8, 1.8, .9, 14.4, 3.9, .6, 'cream'), b(.8, 6.3, .9, 14.4, 3.9, .6, 'cream')] + heart(8, 3.4, .5, 'rose', .8, .5) + heart(8, 7.9, .5, 'rose', .8, .5)

HOME = {'stove': (stove, .52, -2.4), 'sink': (sink, .54, -1.6), 'washer': (washer, .56, -1.2), 'ironing_board': (ironing, .56, -1.4), 'floor_lamp': (lamp, .5, -4), 'cabinet': (cabinet, .6, 0)}
for name, (make, scale, y) in HOME.items():
    model(name, make(False)); model(name + '_on', make(True))
    put(A/f'blockstates/{name}.json', {'variants': {f'facing={f},lit={l}': {'model': f'iamababymod:block/{name}' + ('_on' if l == 'true' else ''), **turned(q)} for f, q in FACING for l in ('true', 'false')}})
    thing(name, scale, y, make(name == 'floor_lamp'))
    put(D/f'iamababymod/loot_table/blocks/{name}.json', one(name))
put(D/'iamababymod/loot_table/blocks/tv.json', one('tv', [prop('tv', part='1')]))

item, shaped, planks, wool = M.item, M.shaped, M.planks, M.wool
mc = lambda n: item('minecraft:' + n)
dye = lambda *c: [mc(x + '_dye') for x in c]
I = mc('iron_ingot')
put(rec/'tv.json', shaped(['PIP', 'GRG', 'PNP'], {'P': planks, 'I': I, 'G': mc('glass_pane'), 'R': mc('redstone'), 'N': mc('note_block')}, 'iamababymod:tv'))
put(rec/'stove.json', shaped(['DID', 'IFI', 'III'], {'D': dye('pink', 'white'), 'I': I, 'F': mc('furnace')}, 'iamababymod:stove'))
put(rec/'sink.json', shaped(['DID', 'PBP', 'PPP'], {'D': dye('light_blue', 'white'), 'I': I, 'B': mc('bucket'), 'P': planks}, 'iamababymod:sink'))
put(rec/'washer.json', shaped(['IDI', 'IGI', 'IBI'], {'I': I, 'D': dye('pink', 'white'), 'G': mc('glass_pane'), 'B': mc('bucket')}, 'iamababymod:washer'))
put(rec/'ironing_board.json', shaped(['WWI', 'S S'], {'W': wool, 'I': I, 'S': mc('stick')}, 'iamababymod:ironing_board'))
put(rec/'floor_lamp.json', shaped(['WWW', 'WTW', ' S '], {'W': wool, 'T': mc('glowstone_dust'), 'S': mc('stick')}, 'iamababymod:floor_lamp'))
put(rec/'cabinet.json', shaped(['PDP', 'PCP'], {'P': planks, 'D': dye('pink', 'white'), 'C': mc('chest')}, 'iamababymod:cabinet'))
adv('tv', 'iamababymod:tv', 'nanny')

s = json.loads((A/'sounds.json').read_text(encoding='utf-8'))
s['tv'] = {'subtitle': 'subtitles.iamababymod.tv', 'sounds': [{'name': 'minecraft:random/pop', 'stream': True, 'attenuation_distance': 24}]}   # сам файл не звучит: дорожку подставляет TvShow
put(A/'sounds.json', s)

# ---------- Заставки: включается и потерялось ----------
def card(name, sky, rows, pal):
    im = G.new(128, 72)
    for y in range(72):
        for x in range(128): im.putpixel((x, y), G.rgb(G.mix(sky[0], sky[1], y / 71))[:3] + (255,))
    for x, y in ((12, 12), (108, 16), (24, 52), (112, 54), (92, 8), (40, 10)): G.art(im, x, y, ['.w.', 'www', '.w.'], {'w': '#FFFFFF'})
    k = 3; art = G.new(len(rows[0]), len(rows)); G.art(art, 0, 0, rows, pal)
    big = art.resize((art.width * k, art.height * k), Image.NEAREST); im.alpha_composite(big, ((128 - big.width) // 2, (72 - big.height) // 2)); G.save(im, 'gui/' + name)
CLOUD = ['.....wwww......', '...wwwwwwww....', '..wwwwwwwwwww..', '.wwwwwwwwwwwww.', 'wwwkkwwwwkkwwww', 'wwwkkwwwwkkwwww', 'wppwwwkkwwwwppw', '.wwwwwwwwwwwww.', '..sssssssssss..']
card('tv_wait', ('#8CC4EE', '#FFC4D8'), CLOUD, {'w': '#FFFFFF', 'k': '#4A2F4F', 'p': '#FFB3CC', 's': '#DCEBFA'})
card('tv_lost', ('#8E86C8', '#C9B4E8'), CLOUD[:6] + ['wppwwwkkkwwwppw', '.wwwwkwwwkwwww.', '..sssssssssss..', '...b.....b.....', '.....b.....b...'], {'w': '#F4F0FF', 'k': '#4A2F4F', 'p': '#FFB3CC', 's': '#D5C9EA', 'b': '#8CC4EE'})
