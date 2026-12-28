"""Версия 2.7.0: дневник дел и мордочки настроения. Запуск из iamababymod: python tools/gen_diary.py (перерисует и всё из gen_home.py)"""
from gen_home import *

# ---------- Дневник: голубая обложка с сердечком и закладкой ----------
im = G.new(32)
R(im, 6, 3, 21, 27, '#4F86BC'); R(im, 7, 4, 19, 25, '#8CC4EE'); R(im, 7, 4, 4, 25, '#6FA4D3')
R(im, 25, 5, 3, 24, '#FFF8EE'); R(im, 25, 9, 3, 1, '#E6D8C8'); R(im, 25, 14, 3, 1, '#E6D8C8'); R(im, 25, 19, 3, 1, '#E6D8C8'); R(im, 25, 24, 3, 1, '#E6D8C8')
R(im, 12, 5, 13, 1, '#C4E4FB')
G.art(im, 13, 10, ['..##...##..', '.####.####.', '###########', '###########', '###########', '.#########.', '..#######..', '...#####...', '....###....', '.....#.....'], {'#': '#FF8FB4'})
R(im, 15, 12, 2, 2, '#FFD3E1')
R(im, 20, 28, 3, 4, '#FFD75E'); R(im, 21, 31, 1, 1, '#4F86BC')
for y in (7, 14, 21): R(im, 5, y, 3, 2, '#FFFFFF')
G.save(im, 'item/diary')
put(A/'models/item/diary.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'iamababymod:item/diary'}})
put(rec/'diary.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [{'item': 'minecraft:' + i} for i in ('book', 'paper', 'light_blue_dye')], 'result': {'id': 'iamababymod:diary', 'count': 1}})

# ---------- Мордочки 16x16 ----------
FACES = {
    #          кожа       край       глаза и рот
    'calm':   ('#FFE3A8', '#D9A24E', ['.##....##.', '.##....##.', '..........', '..........', '..#....#..', '...####...']),
    'rested': ('#FFE27A', '#E0A52E', ['.##....##.', '.##....##.', '..........', '.########.', '.#rrrrrr#.', '..######..']),
    'played': ('#FFC0D6', '#E0709A', ['.#......#.', '#.#....#.#', '..........', '.########.', '..#rrrr#..', '...####...']),
    'bored':  ('#CFE0EE', '#8AA6C0', ['###....###', '.##....##.', '..........', '..........', '..######..', '..........']),
    'sleepy': ('#D9CCF5', '#9A84CF', ['..........', '###....###', '..........', '....##....', '...#rr#...', '....##....']),
    'hungry': ('#FFD0A6', '#DB8B4C', ['.##....##.', '.##....##.', '..........', '...####...', '..#rrrr#..', '...#tt#...']),
}
for name, (skin, rim, face) in FACES.items():
    im = G.new(16)
    O(im, 0, 0, 15, 15, rim, rim); O(im, 1, 1, 14, 14, skin, skin)
    R(im, 4, 2, 4, 1, '#FFFFFF')
    R(im, 2, 9, 2, 1, '#FF9DBD'); R(im, 12, 9, 2, 1, '#FF9DBD')
    G.art(im, 3, 5, face, {'#': '#5A4460', 'r': '#E8576F', 't': '#FF9DBD'})
    if name == 'sleepy': G.art(im, 10, 0, ['####.', '..#..', '.#...', '####.'], {'#': '#5A4460'})
    if name == 'rested': G.art(im, 0, 0, ['#.', '.#'], {'#': '#FFF3B0'}); G.art(im, 14, 0, ['.#', '#.'], {'#': '#FFF3B0'})
    if name == 'hungry': R(im, 10, 13, 1, 2, '#8CC4EE')
    G.save(im, 'gui/mood/' + name)

adv('diary', 'iamababymod:diary', 'nanny', frame='goal')
adv('diary_full', 'iamababymod:diary', 'diary', frame='challenge')
