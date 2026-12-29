"""Делает из исходников мода для 1.21.1 (NeoForge) исходники для 1.20.1 (Forge).

python3 port.py <src/main мода> <куда сложить>

Чего нет в 1.20.1, лежит в compat/. Замены, которые нужны только одному файлу, лежат в patches.py;
если такая замена перестала находиться (в моде переписали строчку), скрипт останавливается и называет её.
"""
import os
import json
import re
import shutil
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from patches import CUTS, PATCHES, SKIP

C = 'com.iamababymod.compat.'

# Полные имена классов: было -> стало
CLASSES = {
    'net.neoforged.neoforge.registries.DeferredBlock': C + 'DeferredBlock',
    'net.neoforged.neoforge.registries.DeferredHolder': C + 'DeferredHolder',
    'net.neoforged.neoforge.registries.DeferredItem': C + 'DeferredItem',
    'net.neoforged.neoforge.registries.DeferredRegister': C + 'DeferredRegister',
    'net.neoforged.neoforge.network.PacketDistributor': C + 'Packets',
    'net.neoforged.neoforge.network.handling.IPayloadContext': C + 'IPayloadContext',
    'net.minecraft.network.protocol.common.custom.CustomPacketPayload': C + 'CustomPacketPayload',
    'net.minecraft.network.codec.StreamCodec': C + 'StreamCodec',
    'net.minecraft.network.codec.ByteBufCodecs': C + 'ByteBufCodecs',
    'net.minecraft.network.RegistryFriendlyByteBuf': 'net.minecraft.network.FriendlyByteBuf',
    'io.netty.buffer.ByteBuf': 'net.minecraft.network.FriendlyByteBuf',
    'net.minecraft.world.ItemInteractionResult': C + 'ItemInteractionResult',
    'net.minecraft.core.component.DataComponentType': C + 'DataComponentType',
    'net.minecraft.core.component.DataComponents': C + 'DataComponents',
    'net.minecraft.world.item.component.DyedItemColor': C + 'DyedItemColor',
    'net.minecraft.world.item.component.ItemContainerContents': C + 'ItemContainerContents',
    'net.minecraft.world.item.component.ItemLore': C + 'ItemLore',
    'net.neoforged.neoforge.event.tick.PlayerTickEvent': C + 'PlayerTickEvent',
    'net.neoforged.neoforge.event.tick.ServerTickEvent': C + 'ServerTickEvent',
    'net.neoforged.neoforge.client.event.ClientTickEvent': C + 'ClientTickEvent',
    'net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent': C + 'CanPlayerSleepEvent',
    'net.neoforged.neoforge.event.entity.player.CanContinueSleepingEvent': C + 'CanContinueSleepingEvent',
    'net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent': 'net.minecraftforge.event.entity.living.LivingAttackEvent',
    'net.neoforged.neoforge.common.ModConfigSpec': 'net.minecraftforge.common.ForgeConfigSpec',
    'net.neoforged.neoforge.common.NeoForge': 'net.minecraftforge.common.MinecraftForge',
    'net.neoforged.neoforge.common.DeferredSpawnEggItem': 'net.minecraftforge.common.ForgeSpawnEggItem',
    'net.neoforged.neoforge.common.util.TriState': 'net.minecraftforge.eventbus.api.Event.Result',
    'net.minecraft.world.level.pathfinder.PathType': 'net.minecraft.world.level.pathfinder.BlockPathTypes',
    'net.minecraft.world.item.crafting.CraftingInput': 'net.minecraft.world.inventory.CraftingContainer',
    'net.minecraft.core.HolderLookup.Provider': 'net.minecraft.core.HolderLookup.Provider',
}
PACKAGES = [
    ('net.neoforged.neoforge.', 'net.minecraftforge.'),
    ('net.neoforged.bus.api.', 'net.minecraftforge.eventbus.api.'),
    ('net.neoforged.fml.', 'net.minecraftforge.fml.'),
    ('net.neoforged.api.', 'net.minecraftforge.api.'),
]
# Простые имена, которые поменялись вместе с классом
NAMES = {
    'PacketDistributor': 'Packets', 'RegistryFriendlyByteBuf': 'FriendlyByteBuf', 'ByteBuf': 'FriendlyByteBuf',
    'LivingIncomingDamageEvent': 'LivingAttackEvent', 'ModConfigSpec': 'ForgeConfigSpec', 'NeoForge': 'MinecraftForge',
    'DeferredSpawnEggItem': 'ForgeSpawnEggItem', 'PathType': 'BlockPathTypes', 'CraftingInput': 'CraftingContainer',
}
REGEX = [(re.compile(a, re.S), b) for a, b in [
    (r'@Override(\s+)protected ', r'@Override\1public '),
    (r'\bnet\.minecraft\.resources\.ResourceLocation\.(?:parse|withDefaultNamespace|fromNamespaceAndPath)\(', 'new net.minecraft.resources.ResourceLocation('),
    (r'ResourceLocation\.fromNamespaceAndPath\(', 'new ResourceLocation('),
    (r'ResourceLocation\.(parse|withDefaultNamespace)\(', 'new ResourceLocation('),
    (r'Math\.clamp\(', C + 'Java17.clamp('),
    (r'Operation\.ADD_VALUE', 'Operation.ADDITION'),
    (r'Operation\.ADD_MULTIPLIED_TOTAL', 'Operation.MULTIPLY_TOTAL'),
    (r'Operation\.ADD_MULTIPLIED_BASE', 'Operation.MULTIPLY_BASE'),
    (r'\bTriState\.FALSE', 'net.minecraftforge.eventbus.api.Event.Result.DENY'),
    (r'\bTriState\.TRUE', 'net.minecraftforge.eventbus.api.Event.Result.ALLOW'),
    (r'\bTriState\.DEFAULT', 'net.minecraftforge.eventbus.api.Event.Result.DEFAULT'),
    (r'getPartialTick\(\)\.getGameTimeDeltaPartialTick\((true|false)\)', 'getPartialTick()'),
    (r'defineSynchedData\(SynchedEntityData\.Builder \w+\)', 'defineSynchedData()'),
    (r'super\.defineSynchedData\(\w+\)', 'super.defineSynchedData()'),
    (r'\bbuilder\.define\((?=[A-Z_]+,)', 'entityData.define('),
    (r'(void appendHoverText\(ItemStack \w+, )(?:[\w.]*\.)?TooltipContext (\w+)', r'\1net.minecraft.world.level.Level \2'),
    (r'(void lerpTo\([^)]*int steps)\)', r'\1, boolean teleport)'),
    (r'(boolean isPathfindable\(BlockState \w+, )', r'\1net.minecraft.world.level.BlockGetter level, BlockPos pos, '),
    (r'(boolean mouseScrolled\(double \w+, double \w+), double \w+, (double \w+\))', r'\1, \2'),
    (r'\n *@Override\s+public MapCodec<[^{]*\{[^}]*\}\n', '\n'),
    (r'\n[^\n]*MapCodec<[^;]*;(?=\n)', ''),
    (r'\n    @Override\s+public void renderBackground\(GuiGraphics (\w+), int \w+, int \w+, float \w+\)', r'\n    @Override\n    public void renderBackground(GuiGraphics \1)'),
    (r'super\.renderBackground\((\w+), [^;]*\);', r'super.renderBackground(\1);'),
    (r'ItemStack\.isSameItemSameComponents\(', 'ItemStack.isSameItemSameTags('),
    (r'ItemStack\.OPTIONAL_CODEC', 'ItemStack.CODEC'),
    (r'ItemStack\.OPTIONAL_STREAM_CODEC', C + 'ByteBufCodecs.ITEM'),
    (r'BlockPos\.STREAM_CODEC', C + 'ByteBufCodecs.BLOCK_POS'),
    (r'ComponentSerialization\.STREAM_CODEC', C + 'ByteBufCodecs.COMPONENT'),
    (r'ItemStack\.parseOptional\(\w+, ', 'ItemStack.of('),
    (r'(Component\.Serializer\.(?:toJson|fromJson)\(.*?), player\.registryAccess\(\)\)', r'\1)'),
    (r'Tesselator\.getInstance\(\)\.begin\(', C + 'Verts.begin('),
    (r'\.buildOrThrow\(\)', '.end()'),
    (r'registrar\.(playToClient|playToServer)\(([\w.]+)\.TYPE', r'registrar.\1(\2.class, \2.TYPE'),
    (r'\.is\(((?:com\.iamababymod\.)?MyMod\.[A-Z_]+)\)', r'.is(\1.get())'),
    (r'(hasEffect|removeEffect|getEffect|MobEffectInstance)\((MyMod\.[A-Z_]+)', r'\1(\2.get()'),
    (r'\bextends HorizontalDirectionalBlock\b', 'extends ' + C + 'FacingBlock'),
    (r'\bextends Block\b', 'extends ' + C + 'PlainBlock'),
    (r'\bextends BedBlock\b', 'extends ' + C + 'SleepBlock'),
    (r'\bextends BlockEntity\b(?! *>)', 'extends ' + C + 'PlainBlockEntity'),
    (r'\bextends BaseContainerBlockEntity\b', 'extends ' + C + 'BoxBlockEntity'),
    (r'\bimport net\.minecraft\.network\.chat\.ComponentSerialization;\n', ''),
    (r'\bModelResourceLocation\b(?!\.standalone)', 'ResourceLocation'),
    (r'(import net\.minecraft\.client\.resources\.model\.)ResourceLocation;', 'import net.minecraft.resources.ResourceLocation;'),
    (r'\bModelResourceLocation\.standalone\(((?:[^()]|\((?:[^()]|\([^()]*\))*\))*)\)', r'\1'),
    (r'@Override(\s+public AABB getRenderBoundingBox\()', r'\1'),
    (r'SoundEvents\.(ARMOR_EQUIP_LEATHER|TRIDENT_THROW|GENERIC_EXPLODE)\.value\(\)', r'SoundEvents.\1'),
    (r'\b(player)\.hasInfiniteMaterials\(\)', r'\1.getAbilities().instabuild'),
    (r'Codec\.STRING\.validate\(', 'net.minecraft.util.ExtraCodecs.validate(Codec.STRING, '),
    (r'getNewAboutToBeSetTarget\(\)', 'getNewTarget()'),
    (r'(?:net\.minecraft\.world\.entity\.)?LivingEntity\.getSlotForHand\(', C + 'Stacks.slot('),
    (r'\.saturationModifier\(', '.saturationMod('),
    (r'\bnew ItemCost\(', 'new ItemStack('),
    (r'import net\.minecraft\.world\.item\.trading\.ItemCost;\n', ''),
    (r'\bnew AttributeModifier\((?=\w+, )|new net\.minecraft\.world\.entity\.ai\.attributes\.AttributeModifier\((?=\w+, )', C + 'Mods.of('),
    (r'\b(\w+)\.hasModifier\(id\)', C + r'Mods.has(\1, id)'),
    (r'\b(\w+)\.removeModifier\(id\)', C + r'Mods.remove(\1, id)'),
    (r'\.eyeHeight\([\d.]+F\)', ''),
    (r'(super\.setupRotations\([^;]*), scale\);', r'\1);'),
    (r'(void setupRotations\([^)]*), float scale\)', r'\1)'),
    (r'InventoryScreen\.renderEntityInInventoryFollowsMouse\(', C + 'Verts.entity('),
    (r'(TvLibrary\.INFO\.get\((?:[^()]|\(\))*\)|\bINFO\.get\(id\)|ready\.peek\(\)|DollhouseBlock\.playing\(\w+\)|\bvisit\(player\)) instanceof (?=[\w.]+ \w)', r'(Object) \1 instanceof '),
    (r'(public SpawnGroupData finalizeSpawn\([^)]*SpawnGroupData \w+)\)', r'\1, @Nullable net.minecraft.nbt.CompoundTag tag)'),
    (r'(super\.finalizeSpawn\([^;]*)\);', r'\1, tag);'),
    (r'(\.finalizeSpawn\([^;]*), null\);', r'\1, null, null);'),
    (r'\bICancellableEvent\b', 'Event'),
    (r'HolderLookup\.Provider registries\) \{(\s+return result\(|\s+ItemStack out = new ItemStack\(MyMod\.BABY)', r'net.minecraft.core.RegistryAccess registries) {\1'),
]]
# вызов метода -> статический помощник: x.name(...) => Helper.name(x, ...)
HELPERS = [
    (r'\.(getFirst|getLast|removeFirst|removeLast)\(\)', 'Java17'),
    (r'\.(addFirst)\((?=\w)', 'Java17'),
    (r'\.(set|get|getOrDefault|remove|has)\((?=(?:MyMod\.(?:ART|DESIGN|DRAWING|DIAPER_COUNT|BEADS)|(?:net\.minecraft\.core\.component\.|com\.iamababymod\.compat\.)?DataComponents\.\w+)\b)', 'Stacks'),
    (r'\.(consume|consumeAndReturn)\((?=\w+, )', 'Stacks'),
    (r'\.(contains)\((?=\w+ -> \w+\.is\()', 'Stacks'),
    (r'\.(getTextureDiffuseColor)\(\)', 'Stacks'),
    (r'\.(hurtAndBreak)\((?=\d+, )', 'Stacks'),
    (r'\.(getBottomCenter)\(\)', 'Points'),
]


def receiver(text, dot):
    """Где начинается выражение, у которого в позиции dot вызывают метод."""
    i = dot
    while True:
        while i > 0 and text[i - 1] in ')]':
            depth, i = 1, i - 1
            while depth:
                i -= 1
                depth += (text[i] in ')]') - (text[i] in '([')
        while i > 0 and (text[i - 1].isalnum() or text[i - 1] == '_'):
            i -= 1
        j = i
        while j > 0 and text[j - 1].isspace():
            j -= 1
        if j > 0 and text[j - 1] == '.':
            i = j - 1
            while i > 0 and text[i - 1].isspace():
                i -= 1
            continue
        if text[max(0, i - 4):i] == 'new ':
            i -= 4
        return i


def helper(text, pattern, cls):
    found = re.compile(pattern)
    at = 0
    while m := found.search(text, at):
        start = receiver(text, m.start())
        who = text[start:m.start()]
        if who in ('input', 'builder', 'super', 'this') or not who:
            at = m.end()
            continue
        close = '' if m.group().endswith(')') else ', '
        new = f'{C}{cls}.{m.group(1)}({who}' + (')' if not close else close)
        text = text[:start] + new + text[m.end():]
        at = start + len(C + cls) + 2
    return text


def vertices(text):
    while (dot := text.find('.addVertex(')) >= 0:
        start = receiver(text, dot)
        end = text.index(';', dot)
        text = f'{text[:start]}{C}Verts.at({text[start:dot]}, {text[dot + 11:end]}.end(){text[end:]}'
    return text


def chains(text):
    """define(A).define(B) -> два отдельных вызова."""
    def split(m):
        return re.sub(r'\)\.define\(', ');\n        entityData.define(', m.group())
    return re.sub(r'entityData\.define\([^;]*;', split, text)


def colours(text):
    """part.render(pose, buffer, light, overlay, argb) и model.renderToBuffer(...): в 1.20.1 цвет не одним числом."""
    for name, to in ('renderToBuffer', 'model'), ('render', 'part'):
        at = 0
        while (dot := text.find(f'.{name}(pose, ', at)) >= 0:
            start, open_ = receiver(text, dot), dot + len(name) + 1
            who = text[start:dot]
            end, depth, commas = open_, 0, 0
            while True:
                depth += (text[end] in '([{') - (text[end] in ')]}')
                commas += text[end] == ',' and depth == 1
                if not depth:
                    break
                end += 1
            args = text[open_ + 1:end]
            if commas == 4 and who != 'super' and 'light' in args.lower() and 'overlay' in args.lower():
                text = f'{text[:start]}{C}Verts.{to}({who}, {args}){text[end + 1:]}'
            at = dot + 10
    return text


def java(text, name):
    for start, end in CUTS.get(name, []):
        a = text.find(start)
        b = text.find(end, a)
        if min(a, b) < 0:
            sys.exit(f'port.py: в {name} не нашлось, что вырезать:\n{start}')
        text = text[:a] + text[b:]
    for a, b in PATCHES.get(name, []):
        if a not in text:
            sys.exit(f'port.py: в {name} больше нет строчки из patches.py:\n{a}')
        text = text.replace(a, b)
    for a, b in CLASSES.items():
        text = re.sub(re.escape(a) + r'\b', b, text)
    for a, b in PACKAGES:
        text = text.replace(a, b)
    for a, b in NAMES.items():
        text = re.sub(rf'(?<![\w.]){a}\b', b, text)
    for a, b in REGEX:
        text = a.sub(b, text)
    for pattern, cls in HELPERS:
        text = helper(text, pattern, cls)
    text = colours(chains(vertices(text)))
    if name.endswith('Block.java'):
        text = re.sub(r'(void appendHoverText\(ItemStack \w+, )net\.minecraft\.world\.level\.Level ', r'\1net.minecraft.world.level.BlockGetter ', text)
    if name.endswith('Screen.java'):  # в 1.21 фон рисует сам super.render
        text = re.sub(r'(\n +)(super\.render\((\w+), )', r'\1renderBackground(\3);\1\2', text)
    text = helper(text, r'\.(getData)\(MyMod\.DIAPER_DATA\)', 'Attach').replace('Attach.getData(', 'Attach.get(')
    if name == 'ModTests.java':  # в 1.20.1 группы проверок идут в другом порядке, и забытые няни мешают соседям
        for i, batch in enumerate(sorted({'defaultBatch', *re.findall(r'batch = "(\w+)"', text)})):
            text = f'''{text.rstrip()[:-1]}
    @net.minecraft.gametest.framework.BeforeBatch(batch = "{batch}")
    public static void before{i}(net.minecraft.server.level.ServerLevel level) {{
        Ported.peace(level);
    }}

    @net.minecraft.gametest.framework.AfterBatch(batch = "{batch}")
    public static void after{i}(net.minecraft.server.level.ServerLevel level) {{
        Ported.goodbye(level);
    }}
}}
'''
    if name == 'ModTests.java' and (only := os.environ.get('PORT_TESTS')):
        text = re.sub(r'@GameTest\([^\n]*\)(\s+public static void (\w+)\()', lambda m: m.group() if re.fullmatch(only, m[2]) else m[1], text)
    # одинаковые импорты после замен
    seen, out = set(), []
    for line in text.split('\n'):
        if line.startswith('import '):
            if line in seen:
                continue
            seen.add(line)
        out.append(line)
    return '\n'.join(out)


# Ресурсы

FOLDERS = {'recipe': 'recipes', 'advancement': 'advancements', 'loot_table': 'loot_tables', 'structure': 'structures'}
TAGS = {'block': 'blocks', 'item': 'items', 'entity_type': 'entity_types', 'fluid': 'fluids'}


def place(rel):
    parts = list(rel.parts)
    if parts[0] == 'data' and len(parts) > 2:
        if parts[1] in ('neoforge', 'mymod'):  # под именем mymod мод жил только на 1.21.1, старых миров на 1.20.1 нет
            return None
        parts[2] = FOLDERS.get(parts[2], parts[2])
        if parts[2] == 'tags':
            parts[3] = TAGS.get(parts[3], parts[3])
    return Path(*parts)


def snbt(components):
    out = []
    for key, value in components.items():
        out.append(f'"{key}":{json.dumps(value)}')
    return '{' + ','.join(out) + '}'


def data(value, rel):
    kind = rel.parts[2] if rel.parts[0] == 'data' else ''
    if kind == 'recipe' and isinstance(value.get('result'), dict):
        value['result']['item'] = value['result'].pop('id')
    if kind == 'advancement' and 'icon' in value.get('display', {}):
        icon = value['display']['icon']
        icon['item'] = icon.pop('id')
        if 'components' in icon:
            icon['nbt'] = snbt(icon.pop('components'))
    if kind == 'advancement':
        for one in value.get('criteria', {}).values():
            for item in one.get('conditions', {}).get('items', []):
                if isinstance(item, dict) and isinstance(item.get('items'), str):
                    item['items'] = [item['items']]
    if kind == 'loot_table':
        loot(value)
    return value


def loot(value):
    if isinstance(value, list):
        for v in value:
            loot(v)
    elif isinstance(value, dict):
        if value.get('function') == 'minecraft:copy_components':
            value.clear()
            value.update({'function': 'minecraft:copy_nbt', 'source': 'block_entity', 'ops': [
                {'source': a, 'target': b, 'op': 'replace'} for a, b in
                [('count', '"iamababymod:diaper_count"'), ('design', '"iamababymod:design"'), ('dye', 'display.color')]]})
        elif value.get('function') == 'minecraft:set_components':
            tag = snbt(value['components'])
            value.clear()
            value.update({'function': 'minecraft:set_nbt', 'tag': tag})
        for v in value.values():
            loot(v)


def main(src, out):
    if out.exists():
        shutil.rmtree(out)
    for f in sorted((src / 'java').rglob('*.java')):
        rel = f.relative_to(src / 'java')
        if rel.as_posix() in SKIP:
            continue
        to = out / 'java' / rel
        to.parent.mkdir(parents=True, exist_ok=True)
        to.write_text(java(f.read_text('utf-8'), rel.name), 'utf-8')
    for f in sorted((src / 'resources').rglob('*')):
        rel = f.relative_to(src / 'resources')
        if f.is_dir() or (target := place(rel)) is None:
            continue
        to = out / 'resources' / target
        to.parent.mkdir(parents=True, exist_ok=True)
        if f.suffix == '.json' and rel.parts[0] == 'data':
            to.write_text(json.dumps(data(json.loads(f.read_text('utf-8')), rel), ensure_ascii=False, indent=2), 'utf-8')
        elif f.suffix == '.json' and 'models' in rel.parts:
            to.write_text(f.read_text('utf-8').replace('"neoforge_data"', '"forge_data"'), 'utf-8')
        else:
            shutil.copyfile(f, to)


main(Path(sys.argv[1]), Path(sys.argv[2]))
