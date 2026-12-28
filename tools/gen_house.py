"""Домик няни для деревень: один план, пять пород дерева и камня. Запуск из папки iamababymod: python tools/gen_house.py"""
import gzip, io, pathlib, struct
OUT = pathlib.Path('src/main/resources/data/iamababymod/structure/village'); OUT.mkdir(parents=True, exist_ok=True)

class Int(int): pass
def tag(v): return 3 if isinstance(v, (Int, int)) and not isinstance(v, bool) else 6 if isinstance(v, float) else 8 if isinstance(v, str) else 9 if isinstance(v, list) else 10
def put(f, v):
    k = tag(v)
    if k == 3: f.write(struct.pack('>i', v))
    elif k == 6: f.write(struct.pack('>d', v))
    elif k == 8: b = v.encode(); f.write(struct.pack('>H', len(b)) + b)
    elif k == 9:
        f.write(struct.pack('>bi', tag(v[0]) if v else 0, len(v)))
        for x in v: put(f, x)
    else:
        for n, x in v.items(): f.write(struct.pack('>bH', tag(x), len(n.encode())) + n.encode()); put(f, x)
        f.write(b'\0')

STYLES = {
    'plains': dict(wood='oak', wall='white_terracotta', base='cobblestone', wool='pink', crib='crib_moon', plant='poppy'),
    'desert': dict(wood='birch', wall='smooth_sandstone', base='cut_sandstone', wool='light_blue', crib='crib_sea', plant='dead_bush'),
    'savanna': dict(wood='acacia', wall='yellow_terracotta', base='stone_bricks', wool='yellow', crib='crib_rocket', plant='dandelion'),
    'snowy': dict(wood='spruce', wall='white_terracotta', base='stone_bricks', wool='light_blue', crib='crib_moon', plant='blue_orchid'),
    'taiga': dict(wood='spruce', wall='stripped_spruce_wood', base='mossy_cobblestone', wool='lime', crib='crib_forest', plant='fern')}
W, D = 9, 9  # x — вглубь от двери на западе, z — вширь

def house(biome, s):
    world = {}
    def b(x, y, z, name, nbt=None, **props):
        world[x, y, z] = ((name if ':' in name else 'minecraft:' + name), tuple(sorted(props.items())), nbt)
    wood = s['wood']; log = wood + '_log'
    X0, X1, Z0, Z1 = 1, 8, 1, 7
    for x in range(X0, X1 + 1):
        for z in range(Z0, Z1 + 1):
            b(x, 0, z, s['base'])
            for y in range(1, 7): b(x, y, z, 'air')
            edge = x in (X0, X1) or z in (Z0, Z1)
            if not edge: b(x, 0, z, wood + '_planks')
            else:
                for y in range(1, 5):
                    b(x, y, z, log if (x in (X0, X1) and z in (Z0, Z1)) else s['wall'], **({'axis': 'y'} if x in (X0, X1) and z in (Z0, Z1) or s['wall'].endswith('wood') else {}))
    for x in range(0, W): b(x, 0, 0, s['base']) if False else None
    # двускатная крыша, конёк вдоль x; карнизы выступают на блок
    for i, y in enumerate((4, 5, 6, 7)):
        for x in range(X0 - 1, X1 + 1):
            if i < 4:
                a, c = Z0 - 1 + i, Z1 + 1 - i
                if a < c:
                    b(x, y, a, wood + '_stairs', facing='south', half='bottom', shape='straight', waterlogged='false')
                    b(x, y, c, wood + '_stairs', facing='north', half='bottom', shape='straight', waterlogged='false')
            for z in range(Z0 + i, Z1 - i + 1):
                if y > 4 and x in (X0, X1) and Z0 - 1 + i < z < Z1 + 1 - i: b(x, y, z, s['wool'] + '_wool' if y == 5 and z == 4 else wood + '_planks')
    for x in range(X0 - 1, X1 + 1): b(x, 8, 4, wood + '_slab', type='bottom', waterlogged='false')
    # дверь, окна
    b(1, 1, 4, wood + '_door', facing='east', half='lower', hinge='left', open='false', powered='false')
    b(1, 2, 4, wood + '_door', facing='east', half='upper', hinge='left', open='false', powered='false')
    glass = lambda x, z, ns: b(x, 2, z, s['wool'] + '_stained_glass_pane', north=ns, south=ns, east='false' if ns == 'true' else 'true', west='false' if ns == 'true' else 'true', waterlogged='false')
    for z in (2, 6): glass(1, z, 'true')
    glass(8, 4, 'true')
    for x in (3, 6): glass(x, 1, 'false')
    glass(6, 7, 'false')          # напротив кроватки глухая стена: там телевизор
    # внутри: кроватка с мобилем, коврик, полка, ночник, мишка, очаг
    crib = 'iamababymod:' + s['crib']
    b(5, 1, 2, crib, facing='east', part='foot', occupied='false', mobile='true')
    b(6, 1, 2, crib, facing='east', part='head', occupied='false', mobile='true', )
    b(7, 1, 2, wood + '_planks'); b(7, 2, 2, 'iamababymod:night_light', facing='west', lit='true')
    b(3, 1, 2, 'iamababymod:changing_mat', facing='south')
    b(2, 1, 2, 'barrel', {'id': 'minecraft:barrel', 'LootTable': 'iamababymod:chests/nanny_house'}, facing='up', open='false')
    b(7, 1, 6, 'bookshelf'); b(7, 2, 6, 'potted_' + s['plant']); b(6, 1, 6, 'bookshelf'); b(6, 2, 6, 'iamababymod:teddy_bear', facing='north', away='false')
    look = {'pink': 'pink', 'light_blue': 'blue', 'yellow': 'lilac', 'lime': 'mint'}[s['wool']]
    for y, half in ((1, 'lower'), (2, 'upper')): b(2, y, 6, 'iamababymod:fridge', facing='north', half=half, look=look)   # для рисунков
    b(4, 1, 2, 'crafting_table')
    for i, x in enumerate((3, 4, 5)):                                   # тумба, на ней плазма
        b(x, 1, 6, 'iamababymod:cabinet', facing='north', lit='false')
        for row in (0, 1): b(x, 2 + row, 6, 'iamababymod:tv', facing='north', part=str(row * 3 + i), lit='false')
    for z, what in ((3, 'stove'), (4, 'sink'), (5, 'washer')): b(7, 1, z, 'iamababymod:' + what, facing='west', lit='false')   # кухонька под окном
    for x in (3, 4, 5, 6):
        for z in (3, 4, 5): b(x, 1, z, ('white' if (x + z) % 2 else s['wool']) + '_carpet')
    b(4, 5, 4, wood + '_planks'); b(4, 4, 4, 'lantern', hanging='true', waterlogged='false')
    b(5, 1, 4, 'minecraft:air')
    b(6, 1, 5, 'iamababymod:ironing_board', facing='west', lit='false'); b(2, 1, 3, 'iamababymod:floor_lamp', facing='east', lit='false')
    b(0, 3, 3, 'wall_torch', facing='west'); b(0, 3, 5, 'wall_torch', facing='west')
    # Вход: jigsaw цепляется к улице; центральный даёт жителя
    b(0, 0, 4, 'jigsaw', {'id': 'minecraft:jigsaw', 'name': 'minecraft:building_entrance', 'target': 'minecraft:building_entrance', 'pool': f'minecraft:village/{biome}/streets', 'joint': 'aligned',
        'final_state': f'minecraft:{wood}_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]'}, orientation='west_up')
    b(4, 0, 4, 'jigsaw', {'id': 'minecraft:jigsaw', 'name': 'minecraft:bottom', 'target': 'minecraft:bottom', 'pool': 'minecraft:empty', 'joint': 'rollable', 'final_state': f'minecraft:{wood}_planks'}, orientation='up_north')
    palette, blocks = [], []
    for (x, y, z), (name, props, nbt) in sorted(world.items(), key=lambda e: (e[0][1], e[0][2], e[0][0])):
        state = {'Name': name, **({'Properties': dict(props)} if props else {})}
        if state not in palette: palette.append(state)
        blocks.append({'pos': [Int(x), Int(y), Int(z)], 'state': Int(palette.index(state)), **({'nbt': nbt} if nbt else {})})
    entity = {'pos': [3.5, 1.1, 4.5], 'blockPos': [Int(3), Int(1), Int(4)], 'nbt': {'id': 'iamababymod:nanny'}}
    root = {'DataVersion': Int(3955), 'size': [Int(W), Int(9), Int(D)], 'palette': palette, 'blocks': blocks, 'entities': [entity]}
    f = io.BytesIO(); f.write(b'\x0a\0\0'); put(f, root)
    (OUT/f'nanny_house_{biome}.nbt').write_bytes(gzip.compress(f.getvalue(), mtime=0))
for name, s in STYLES.items(): house(name, s)
# Старые миры помнят домики, сундуки и край Страны снов под прежним именем мода, см. Legacy.java
OLD = pathlib.Path('src/main/resources/data/mymod')
for part in [*OUT.glob('*.nbt'), OUT.parents[1]/'loot_table/chests/nanny_house.json', OUT.parents[1]/'worldgen/biome/dreamland.json']:
    copy = OLD/part.relative_to(OUT.parents[1]); copy.parent.mkdir(parents=True, exist_ok=True); copy.write_bytes(part.read_bytes())
print(len(STYLES), 'домиков')
