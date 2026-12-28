package com.iamababymod.entity;

import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import com.iamababymod.Config;
import com.iamababymod.MyMod;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.JigsawReplacementProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

/** Домик няни (tools/gen_house.py): попадает в новые деревни вместе с домами, а если деревне он не достался или она старая, няня строит его на свободной лужайке. */
public final class NannyHouses {
    public static final List<String> BIOMES = List.of("plains", "desert", "savanna", "snowy", "taiga");
    private static final int WEIGHT = 5;

    private NannyHouses() {}

    @SubscribeEvent
    public static void onServerStart(ServerAboutToStartEvent event) {
        if (!Config.NANNY_HOUSES.get()) {
            return;
        }
        var pools = event.getServer().registryAccess().registryOrThrow(Registries.TEMPLATE_POOL);
        for (String biome : BIOMES) {
            StructureTemplatePool pool = pools.get(ResourceLocation.withDefaultNamespace("village/" + biome + "/houses"));
            if (pool == null) {
                LogUtils.getLogger().warn("Нет домов деревни {}: домик няни не добавлен", biome);
                continue;
            }
            StructurePoolElement house = StructurePoolElement.legacy(MyMod.MOD_ID + ":village/nanny_house_" + biome).apply(StructureTemplatePool.Projection.RIGID);
            ObjectArrayList<StructurePoolElement> templates = ObfuscationReflectionHelper.getPrivateValue(StructureTemplatePool.class, pool, "templates");
            for (int i = 0; i < WEIGHT; i++) {
                templates.add(house);
            }
            List<Pair<StructurePoolElement, Integer>> raw = new ArrayList<>(ObfuscationReflectionHelper.<List<Pair<StructurePoolElement, Integer>>, StructureTemplatePool>getPrivateValue(StructureTemplatePool.class, pool, "rawTemplates"));
            raw.add(Pair.of(house, WEIGHT));
            ObfuscationReflectionHelper.setPrivateValue(StructureTemplatePool.class, pool, raw, "rawTemplates");
        }
    }

    // Деревня без домика

    private static final String BUILT = "mymod_nanny_houses";
    private static final int SIZE = 9, AROUND = 12;

    /** Какие деревни уже получили домик: по чанку, с которого деревня началась. */
    private static class Built extends SavedData {
        final LongOpenHashSet villages = new LongOpenHashSet();

        static Built load(CompoundTag tag, HolderLookup.Provider provider) {
            Built out = new Built();
            for (long village : tag.getLongArray("Villages")) {
                out.villages.add(village);
            }
            return out;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
            tag.putLongArray("Villages", villages.toLongArray());
            return tag;
        }
    }

    /** Житель подгрузился: есть ли в его деревне домик няни? Возвращает true, если домик только что построен. */
    static boolean check(Villager villager) {
        ServerLevel level = (ServerLevel) villager.level();
        if (!Config.NANNY_HOUSES.get()) {
            return false;
        }
        StructureStart village = level.structureManager().getStructureWithPieceAt(villager.blockPosition(), StructureTags.VILLAGE);
        if (!village.isValid()) {
            return false;
        }
        Built built = level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Built::new, Built::load), BUILT);
        long key = village.getChunkPos().toLong();
        if (built.villages.contains(key)) {
            return false;
        }
        boolean ready = village.getPieces().stream().anyMatch(piece -> piece.toString().contains("nanny_house"));
        ResourceLocation id = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getKey(village.getStructure());
        String biome = id == null ? "" : id.getPath().replace("village_", "");
        List<BoundingBox> houses = village.getPieces().stream().map(piece -> piece.getBoundingBox()).toList();
        boolean now = !ready && build(level, villager.blockPosition(), BIOMES.contains(biome) ? biome : "plains", houses);
        if (ready || now) {
            built.villages.add(key);
            built.setDirty();
        }
        return now;
    }

    /** Ищет ближайшую ровную лужайку и ставит домик дверью к center. */
    public static boolean build(ServerLevel level, BlockPos center, String biome, List<BoundingBox> taken) {
        StructureTemplate house = level.getStructureManager().get(MyMod.id("village/nanny_house_" + biome)).orElse(null);
        if (house == null) {
            return false;
        }
        for (boolean rough : new boolean[] {false, true}) { // ровного места нет: сойдёт и склон с деревьями
            for (int ring = 4; ring <= 40; ring += 2) {
                for (int side = -ring; side <= ring; side += 3) {
                    for (int[] at : new int[][] {{side, -ring}, {side, ring}, {-ring, side}, {ring, side}}) {
                        BlockPos corner = lawn(level, center.getX() + at[0], center.getZ() + at[1], center.getY(), taken, rough);
                        if (corner != null) {
                            place(level, house, corner, center);
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    /** Угол свободного квадрата с нетронутой землёй: ни построек, ни дорожек, ни грядок. */
    @Nullable
    private static BlockPos lawn(ServerLevel level, int x0, int z0, int near, List<BoundingBox> taken, boolean rough) {
        BoundingBox area = new BoundingBox(x0 - 1, -4096, z0 - 1, x0 + SIZE, 4096, z0 + SIZE);
        if (!level.hasChunksAt(x0 - 1, z0 - 1, x0 + SIZE, z0 + SIZE) || taken.stream().anyMatch(area::intersects)) {
            return null;
        }
        int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = x0; x < x0 + SIZE; x++) {
            for (int z = z0; z < z0 + SIZE; z++) {
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1;
                BlockState ground = level.getBlockState(pos.set(x, y, z));
                while (rough && tree(ground)) {
                    ground = level.getBlockState(pos.set(x, --y, z));
                }
                boolean wild = ground.is(BlockTags.DIRT) || ground.is(BlockTags.SAND) || ground.is(Blocks.SNOW_BLOCK) || ground.is(BlockTags.TERRACOTTA) || ground.is(BlockTags.BASE_STONE_OVERWORLD);
                if (!wild || Math.abs(y - near) > (rough ? 2 * AROUND : AROUND)) {
                    return null;
                }
                low = Math.min(low, y);
                high = Math.max(high, y);
                for (int up = 1; up <= SIZE; up++) {
                    BlockState above = level.getBlockState(pos.set(x, y + up, z));
                    if (!above.isAir() && !(above.canBeReplaced() && above.getFluidState().isEmpty()) && !above.is(BlockTags.FLOWERS) && !(rough && tree(above))) {
                        return null;
                    }
                }
            }
        }
        AABB box = new AABB(x0, low, z0, x0 + SIZE, high + SIZE, z0 + SIZE);
        return high - low > (rough ? 6 : 2) || !level.getEntitiesOfClass(Player.class, box).isEmpty() ? null : new BlockPos(x0, high, z0);
    }

    private static boolean tree(BlockState state) {
        return state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES);
    }

    private static void place(ServerLevel level, StructureTemplate house, BlockPos corner, BlockPos center) {
        double dx = center.getX() - corner.getX() - 4, dz = center.getZ() - corner.getZ() - 4;
        // В заготовке дверь смотрит на запад
        Rotation turn = Math.abs(dx) > Math.abs(dz) ? dx < 0 ? Rotation.NONE : Rotation.CLOCKWISE_180 : dz < 0 ? Rotation.CLOCKWISE_90 : Rotation.COUNTERCLOCKWISE_90;
        for (int x = 0; x < SIZE; x++) { // под домиком не должно остаться пустоты
            for (int z = 0; z < SIZE; z++) {
                BlockPos pos = corner.offset(x, 0, z);
                for (int down = 0; down < 8 && (level.getBlockState(pos).canBeReplaced() || tree(level.getBlockState(pos))); down++, pos = pos.below()) {
                    level.setBlock(pos, Blocks.DIRT.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
        for (BlockPos pos : BlockPos.betweenClosed(corner.offset(0, 1, 0), corner.offset(SIZE - 1, SIZE, SIZE - 1))) {
            if (tree(level.getBlockState(pos))) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        BlockPos middle = corner.offset(4, 1, 4);
        List<NannyEntity> before = level.getEntitiesOfClass(NannyEntity.class, new AABB(middle).inflate(64), n -> !n.isKeter());
        StructurePlaceSettings settings = new StructurePlaceSettings().setRotation(turn).setIgnoreEntities(!before.isEmpty()).addProcessor(JigsawReplacementProcessor.INSTANCE);
        BlockPos start = house.getZeroPositionWithTransform(corner, Mirror.NONE, turn);
        house.placeInWorld(level, start, start, settings, level.getRandom(), Block.UPDATE_ALL);
        before.stream().min(Comparator.comparingDouble(n -> n.distanceToSqr(middle.getCenter()))).ifPresent(n -> n.moveHome(middle));
        LogUtils.getLogger().info("Няня построила домик: {}", middle.toShortString());
    }
}
