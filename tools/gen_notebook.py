"""Версия 3.2.0: карандашные полоски и мордочки дневника, наклейки, инструменты. Запуск из iamababymod: python tools/gen_notebook.py (перерисует и всё из gen_swaddle.py)"""
import math, random
from gen_swaddle import *
from PIL import Image

GRAPHITE = '#5F5468'
# ---------- Карандаш: линия дрожит, грифель ложится зёрнами. Две точки текстуры на точку экрана ----------
class Pencil:
    def __init__(self, w, h, seed): self.im = Image.new('RGBA', (w, h), (0, 0, 0, 0)); self.r = random.Random(seed)
    def dot(self, x, y, c, a):
        x, y = int(math.floor(x)), int(math.floor(y))
        if 0 <= x < self.im.width and 0 <= y < self.im.height:
            old = self.im.getpixel((x, y)); a = min(255, int(a + old[3] * (1 - a / 255)))
            self.im.putpixel((x, y), G.rgb(c)[:3] + (a,))
    def line(self, pts, c=GRAPHITE, a=190, wide=1.5, wob=.7):
        phase, drift = self.r.uniform(0, 9), self.r.uniform(.07, .13)
        run = 0
        for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
            n = max(1, int(math.hypot(x1 - x0, y1 - y0) * 2)); nx, ny = (y0 - y1) / n * 2, (x1 - x0) / n * 2
            for i in range(n):
                t = i / n; run += .5; off = math.sin(run * drift + phase) * wob
                for k in range(3):
                    s = self.r.uniform(-wide / 2, wide / 2)
                    if self.r.random() < .75: self.dot(x0 + (x1 - x0) * t + nx * (off + s) + .5, y0 + (y1 - y0) * t + ny * (off + s) + .5, c, a * self.r.uniform(.35, .75))
    def hatch(self, inside, c, a=170, gap=2.6, slope=1.5):        # штриховка наискосок, местами гуще
        w, h = self.im.size
        s = -h * slope
        while s < w + h:
            j, lean = self.r.uniform(-.5, .5), slope + self.r.uniform(-.1, .1)
            for i in range(h * 2):
                y = i / 2; x = s + (h - y) * lean * .7 + j
                if inside(x, y) and self.r.random() < .92:
                    self.dot(x, y, c, a * self.r.uniform(.6, 1)); self.dot(x + 1, y, c, a * self.r.uniform(.3, .75))
            s += gap + self.r.uniform(-.4, .5)
    def ring(self, cx, cy, rx, ry, c=GRAPHITE, a=190, wide=1.5, start=0, sweep=390, wob=.7):
        self.line([(cx + math.cos(math.radians(start + d)) * rx, cy + math.sin(math.radians(start + d)) * ry) for d in range(0, sweep + 1, 6)], c, a, wide, wob)
    def save(self, name): G.save(self.im, 'gui/pencil/' + name)

def frame(name, w, h, seed, a=190):                    # рамка от руки: линии чуть вылезают за углы
    p = Pencil(w * 2, h * 2, seed); W, H = w * 2, h * 2
    for k in range(2):
        e = 3 + k * .8
        p.line([(1, e), (W - 2, e + p.r.uniform(-.8, .8))], a=a); p.line([(W - e, 1), (W - e + p.r.uniform(-.8, .8), H - 2)], a=a)
        p.line([(W - 1, H - e), (1, H - e + p.r.uniform(-.8, .8))], a=a); p.line([(e, H - 1), (e + p.r.uniform(-.8, .8), 1)], a=a)
    p.save(name)
frame('bar_short', 68, 11, 3); frame('bar_long', 110, 9, 5); frame('box', 14, 14, 8); frame('picture', 66, 60, 12)
for name, w, h, gap in (('fill', 104, 8, 2.4), ('mark', 142, 14, 3.4), ('wash', 60, 54, 3.2)):  # белая штриховка, краску даёт игра
    p = Pencil(w * 2, h * 2, len(name) + 20); p.hatch(lambda x, y: 0 <= x < w * 2 and 0 <= y < h * 2, '#FFFFFF', 235, gap); p.save(name)
p = Pencil(160, 8, 31); p.line([(x, 4 + math.sin(x * .16) * 1.6) for x in range(2, 158, 3)], '#E8789C', 210); p.save('under')
def heart(cx, cy, r): return lambda x, y: ((x - cx) / r) ** 2 + (-(y - cy) / r - .55 * math.sqrt(abs((x - cx) / r)) + .1) ** 2 < .85
p = Pencil(28, 28, 41); p.hatch(heart(14, 13, 9.5), '#F0507F', 230, 2.1)
p.line([(14, 23), (6, 14), (5, 8), (9, 5), (14, 9), (19, 5), (23, 8), (22, 14), (14, 23)], '#C23A66', 210, 1.3); p.save('heart')
for name, on in (('star', True), ('star_empty', False)):
    p = Pencil(32, 32, 51); pts = [(16 + math.cos(math.radians(-90 + i * 36)) * (13 if i % 2 == 0 else 6), 17 + math.sin(math.radians(-90 + i * 36)) * (13 if i % 2 == 0 else 6)) for i in range(11)]
    m = Image.new('L', (32, 32)); __import__('PIL.ImageDraw', fromlist=['x']).Draw(m).polygon(pts, fill=255)
    if on: p.hatch(lambda x, y: 0 <= x < 32 and 0 <= y < 32 and m.getpixel((int(x), int(y))) > 0, '#FFC62E', 240, 2)
    p.line(pts, GRAPHITE if on else '#A99FB0', 200 if on else 130, 1.3, .4); p.save(name)

# Мордочки настроения: кружок, штриховка и глазки
def eye(p, x, y, kind):
    if kind == 'dot':
        for _ in range(2): p.ring(x, y, 2.2, 3.2, a=230, wide=2.6, sweep=420, wob=.2)
    elif kind == 'shut': p.line([(x - 7, y), (x - 3, y + 4), (x + 3, y + 4), (x + 7, y)], a=230, wide=2.2, wob=.2)
    elif kind == 'glad': p.line([(x - 7, y + 3), (x - 3, y - 3), (x + 3, y - 3), (x + 7, y + 3)], a=230, wide=2.2, wob=.2)
    elif kind == 'flat': p.line([(x - 7, y - 4), (x + 7, y - 4)], a=230, wide=2.2, wob=.2); p.ring(x, y + 1, 2, 2.6, a=230, wide=2.4, wob=.2)
MOODS = {'calm': ('#FFD98A', 'dot', 'smile'), 'rested': ('#FFD23E', 'dot', 'open'), 'played': ('#FFA3C4', 'glad', 'open'), 'bored': ('#A9CBE8', 'flat', 'line'), 'sleepy': ('#C3AEF2', 'shut', 'o'), 'hungry': ('#FFB877', 'dot', 'lick')}
for i, (name, (c, eyes, mouth)) in enumerate(MOODS.items()):
    p = Pencil(104, 104, 60 + i); p.hatch(lambda x, y: ((x - 52) / 43) ** 2 + ((y - 53) / 43) ** 2 < 1, c, 215, 3)
    for k in range(2): p.ring(52, 53, 45 - k, 45 - k * 1.5, start=-80 + k * 50, a=170, wide=1.8, wob=1)
    for x in (24, 80): p.hatch(lambda a, b: ((a - x) / 7) ** 2 + ((b - 62) / 4.5) ** 2 < 1, '#F56F98', 220, 2.2)
    for x in (36, 68): eye(p, x, 46, eyes)
    if mouth == 'smile': p.line([(42, 63), (47, 68), (57, 68), (62, 63)], a=230, wide=2.2, wob=.2)
    if mouth in ('open', 'lick'):
        p.hatch(lambda x, y: y > 62 and ((x - 52) / 12) ** 2 + ((y - 62) / 13) ** 2 < 1, '#E8576F', 235, 1.9)
        p.line([(39, 62), (65, 62), (62, 70), (56, 75), (48, 75), (42, 70), (39, 62)], a=230, wide=2, wob=.2)
    if mouth == 'lick': p.hatch(lambda x, y: ((x - 60) / 5) ** 2 + ((y - 76) / 6) ** 2 < 1, '#FF8FB0', 245, 1.7); p.ring(60, 76, 5, 6, a=200, wob=.2)
    if mouth == 'line': p.line([(41, 68), (63, 66)], a=230, wide=2.2, wob=.2)
    if mouth == 'o': p.ring(52, 67, 5, 6, a=230, wide=2, wob=.2)
    if name == 'sleepy':
        for x, y, s in ((82, 20, 8), (93, 6, 5)): p.line([(x, y), (x + s, y), (x, y + s), (x + s, y + s)], a=220, wide=1.8, wob=.2)
    if name == 'rested':
        for a in range(-150, -20, 26): p.line([(52 + math.cos(math.radians(a)) * r, 53 + math.sin(math.radians(a)) * r) for r in (48, 52)], '#E0A52E', 230, 2, .1)
    p.save('mood_' + name)

# ---------- Наклейки: картинка, белый краешек и тень ----------
def sticker(name, im):
    w, h = im.width + 6, im.height + 6; out = G.new(w, h); solid = {(x + 3, y + 3) for x in range(im.width) for y in range(im.height) if im.getpixel((x, y))[3] > 0}
    edge = {(x + dx, y + dy) for x, y in solid for dx in range(-2, 3) for dy in range(-2, 3) if dx * dx + dy * dy <= 5}
    for x, y in edge: out.putpixel((min(w - 1, x + 1), min(h - 1, y + 1)), (70, 50, 90, 70))
    for x, y in edge: out.putpixel((x, y), (255, 255, 255, 255))
    for x, y in solid: out.putpixel((x, y), im.getpixel((x - 3, y - 3))[:3] + (255,))
    G.save(out, 'gui/sticker/' + name)
def own(name, rows, pal):
    im = G.new(len(rows[0]), len(rows)); G.art(im, 0, 0, rows, {**{'k': '#4A2F4F', 'w': '#FFFFFF'}, **pal}); sticker(name, im)
HEART = ['..kkk...kkk..', '.kaaak.kaaak.', 'kawwaakaaaaak', 'kawaaaaaaaaak', 'kaaaaaaaaaabk', 'kaaaaaaaaaabk', '.kaaaaaaaabk.', '..kaaaaaabk..', '...kaaaabk...', '....kaabk....', '.....kbk.....', '......k......']
own('heart_pink', HEART, {'a': '#FF8FB4', 'b': '#EC6A97'}); own('heart_blue', HEART, {'a': '#8CC4EE', 'b': '#5E9BE0'})
own('bow', ['.kkk.......kkk.', 'kaaakk...kkaaak', 'kawaaakkkaaaaak', 'kaaaabkckbaaaak', 'kaaaabkckbaaaak', 'kaaaaakkkaaaaak', 'kaaakkakakkaaak', '.kkkkakkkakkkk.', '...kaak.kaak...', '..kaabk.kbaak..', '..kkkk...kkkk..'], {'a': '#FF9DC0', 'b': '#E8709C', 'c': '#FFC8DC'})
own('pacifier', ['.....kkkkk.....', '....kaaaaak....', '....kakkkak....', '....kak.kak....', '..kkkkkkkkkkk..', '.kbbbbbbbbbbbk.', 'kbbwbbpppbbbbbk', 'kbbbbbpppbbbbbk', '.kbbbbbbbbbbbk.', '..kkkkkkkkkkk..', '.....kyyyk.....', '....kyyyyyk....', '....kyyyyyk....', '.....kkkkk.....'], {'a': '#FF8FB4', 'b': '#8CC4EE', 'p': '#FF8FB4', 'y': '#FFE3B0'})
own('diaper', ['kkkkkkkkkkkkkkkkk', 'kbbwwwwwwwwwwwbbk', 'kbbwwwpwwwpwwwbbk', 'kwwwwwwpwpwwwwwwk', 'kwwwwwwwpwwwwwwwk', '.kwwwwwwwwwwwwwk.', '..kcwwwwwwwwwck..', '...kcwwwwwwwck...', '....kcwwwwwck....', '.....kkkkkkk.....'], {'b': '#8CC4EE', 'p': '#FF8FB4', 'c': '#DCEBFA'})
bow_ = G.new(21, 12)
for x in range(21):
    for y in range(12):
        r = math.hypot(x - 10, y - 11)
        for k, c in enumerate(('#4A2F4F', '#F27A92', '#FFB067', '#FFE07A', '#9ADFA6', '#8CC4EE', '#4A2F4F')):
            if 10.5 - k * 1.25 >= r > 9.25 - k * 1.25: bow_.putpixel((x, y), G.rgb(c))
G.art(bow_, 0, 8, ['.kkk.', 'kwwwk', 'kwwwk', '.kkk.'], {'k': '#4A2F4F', 'w': '#FFFFFF'}); G.art(bow_, 16, 8, ['.kkk.', 'kwwwk', 'kwwwk', '.kkk.'], {'k': '#4A2F4F', 'w': '#FFFFFF'})
sticker('rainbow', bow_)
for n in ('teddy', 'star', 'moon', 'cloud', 'whale', 'sheep', 'owl', 'kitten', 'hedgehog', 'squirrel', 'octopus', 'crab', 'fish', 'cake', 'balloon', 'rocket', 'mushroom', 'snowman'):
    sticker(n, Image.open(G.T/f'gui/dream/{n}.png').convert('RGBA'))

# ---------- Инструменты 16x16 ----------
TOOLS = {
    'draw': (['............kk..', '...........kppk.', '..........kyppk.', '.........kyykk..', '........kyyyk...', '.......kyyyk....', '......kyyyk.....', '.....kyyyk......', '....kyyyk.......', '....ktyk........', '...kttk.........', '...kkk..........', '.bb..bb..bb..b..', 'b..bb..bb..bb...'], {'p': '#FF8FB4', 'y': '#FFD24A', 't': '#FFE8C8', 'b': '#8CC4EE'}),
    'stick': (['..kkkkkkkkkk....', '.kwwwwwwwwwwk...', '.kwwaawwaawwk...', '.kwaaaaaaaawk...', '.kwaaaaaaaawk...', '.kwwaaaaaawwk...', '.kwwwaaaawwwk...', '.kwwwwaawwwkkk..', '.kwwwwwwwwkggk..', '.kwwwwwwwkggk...', '..kkkkkkkkkk....'], {'a': '#FF8FB4', 'g': '#D5C9DC'}),
    'pencil': (['...........kkk..', '..........kppk..', '.........kaapk..', '........kaaak...', '.......kaaak....', '......kaaak.....', '.....kaaak......', '....kaaak.......', '...kttak........', '...ktttk........', '..kkttk.........', '..kkk...........'], {'p': '#FF8FB4', 'a': '#8E859A', 't': '#FFE8C8'}),
    'crayon': (['..........kkkk..', '.........kaaaak.', '........kbaaaak.', '.......kwwbaaak.', '......kawwwbak..', '.....kaaawwbk...', '....kaaaaabk....', '...kwaaaabk.....', '...kwwaabk......', '..kakwwbk.......', '..kaakkk........', '..kkk...........'], {'a': '#F0568A', 'b': '#C93E70', 'w': '#FFE3EE'}),
    'marker': (['...........kkk..', '..........kaaak.', '.........kkaaak.', '........kwwkak..', '.......kwwwwkk..', '......kwwwwwk...', '.....kwwwwwk....', '....kwwwwwk.....', '...kgwwwwk......', '..kaagwwk.......', '..kaaakk........', '.kbkkk..........', '.kkk............'], {'a': '#4A9FE8', 'b': '#2F78BD', 'g': '#D5C9DC'}),
    'paint': (['............kkk.', '...........kddk.', '..........kddk..', '.........kddk...', '........kddk....', '.......kssk.....', '......kssk......', '.....kaakk......', '....kaaak.......', '...kaaak........', '...kaak.........', '...kkk..........', '.bbbb...........', 'bbbbbb..bb......', '.bbbb...........'], {'d': '#E0A56B', 's': '#C9C2D2', 'a': '#B08BE6', 'b': '#CDB4F2'}),
    'eraser': (['................', '......kkkkkkk...', '.....kbbbppppk..', '....kbbbppppkk..', '...kbbbppppkpk..', '..kbbbppppkppk..', '..kkkkkkkkkpk...', '..kcccqqqqkk....', '..kcccqqqqk.....', '..kkkkkkkk......'], {'b': '#8CC4EE', 'p': '#FFB3CC', 'c': '#5E9BE0', 'q': '#F58DB2'}),
    'undo': (['................', '....kk..........', '...kak..........', '..kaakkkkkk.....', '.kaaaaaaaaak....', 'kaaaaaaaaaaak...', '.kaaaaaaaaaaak..', '..kaakkkkkaaak..', '...kak...kaaak..', '....kk...kaaak..', '......kkkaaak...', '......kaaaak....', '......kkkkk.....'], {'a': '#B79AE8'}),
    'done': (['................', '.............kk.', '............kaak', '...........kaaak', '..........kaaak.', '.kk......kaaak..', 'kaak....kaaak...', 'kaaak..kaaak....', '.kaaakkaaak.....', '..kaaaaaak......', '...kaaaak.......', '....kaak........', '.....kk.........'], {'a': '#7ED08A'}),
    'peel': (['.kkkkkkk........', 'kwwwwwwwk.......', 'kwaawaawk..kkk..', 'kwaaaaawk.ksssk.', 'kwwaaawwkkssssk.', 'kwwwawwkgkssssk.', '.kwwwwkgggksssk.', '..kkkkkkkksssk..', '........kssssk..', '.......kssssk...', '.......kkkkk....'], {'a': '#FF8FB4', 'g': '#D5C9DC', 's': '#FFD9BE'}),
}
for name, (rows, pal) in TOOLS.items():
    im = G.new(16); G.art(im, 0, (16 - len(rows)) // 2, rows, {'k': '#4A2F4F', 'w': '#FFFFFF', **pal}); G.save(im, 'gui/pencil/tool_' + name)

# ---------- Пачка наклеек ----------
im = G.new(32)
R(im, 5, 2, 22, 28, '#C9688E'); R(im, 6, 3, 20, 26, '#FFF6FA'); R(im, 6, 3, 20, 6, '#FF9DC0'); R(im, 6, 3, 20, 1, '#FFC8DC'); R(im, 14, 4, 4, 2, '#C9688E')
G.art(im, 8, 11, ['.##.##.', '#######', '#######', '.#####.', '..###..', '...#...'], {'#': '#FF6F9C'})
G.art(im, 17, 11, ['...#...', '..###..', '#######', '.#####.', '.##.##.', '.#...#.'], {'#': '#FFC93C'})
G.art(im, 8, 20, ['..###...', '.######.', '########', '########', '.######.'], {'#': '#8CC4EE'})
G.art(im, 18, 19, ['#.##.#', '######', '#k##k#', '##pp##', '.####.'], {'#': '#C99A6E', 'k': '#4A2F4F', 'p': '#FFE3C8'})
R(im, 22, 26, 4, 3, '#E9D3DF'); R(im, 23, 25, 3, 1, '#E9D3DF')
G.save(im, 'item/stickers')
put(A/'models/item/stickers.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'iamababymod:item/stickers'}})
put(rec/'stickers.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [{'item': 'minecraft:' + i} for i in ('paper', 'paper', 'honeycomb', 'pink_dye', 'light_blue_dye')], 'result': {'id': 'iamababymod:stickers', 'count': 1}})
adv('notebook', 'iamababymod:diary', 'diary')
