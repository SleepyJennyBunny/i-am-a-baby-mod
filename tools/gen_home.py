"""Версия 2.6.0: оладушки. Запуск из iamababymod: python tools/gen_home.py (перерисует и всё из gen_dreams2.py)"""
from gen_dreams2 import *

im = G.new(32)
O(im, 2, 19, 30, 30, '#E3F0FF', '#8CC4EE')                                         # тарелочка
for i, y in enumerate((18, 13, 8)):                                                # стопка
    x = (5, 6, 5)[i]
    O(im, x, y + 3, x + 21, y + 12, '#D9924A', '#9A5F2C'); O(im, x, y, x + 21, y + 9, '#FFCF85', '#C98A3E')
O(im, 8, 9, 23, 15, '#FFE0A8'); P(im, [(9, 11), (21, 10), (24, 14), (22, 20), (19, 14), (13, 14), (11, 18)], '#E8576F'); R(im, 13, 7, 6, 4, '#FFF3B0'); R(im, 13, 7, 6, 1, '#FFFFFF')
G.save(im, 'item/pancakes')
put(A/'models/item/pancakes.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'iamababymod:item/pancakes'}})
put(rec/'pancakes.json', {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [{'item': 'minecraft:' + i} for i in ('egg', 'milk_bucket', 'wheat', 'sugar')], 'result': {'id': 'iamababymod:pancakes', 'count': 4}})
