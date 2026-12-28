package com.iamababymod.diaper;

import com.iamababymod.MyMod;
import com.iamababymod.block.FortBlock;
import com.iamababymod.block.Look;
import com.iamababymod.block.StarChestBlock;
import com.iamababymod.entity.DreamSheep;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Строит один сон: пять островов цепочкой на юг, между ними овечки. Какие острова, решает кроватка. Каждый раз по-новому. */
public final class DreamBuilder {
    public static final int HEIGHT = 100;
    public static final float START_YAW = 0;
    private static final int GAP = 9, FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final Block[] RAINBOW = {Blocks.PINK_WOOL, Blocks.ORANGE_WOOL, Blocks.YELLOW_WOOL, Blocks.LIME_WOOL, Blocks.LIGHT_BLUE_WOOL, Blocks.PURPLE_WOOL};
    private static final DyeColor[] FLEECE = {DyeColor.PINK, DyeColor.LIGHT_BLUE, DyeColor.WHITE, DyeColor.PINK, DyeColor.YELLOW, DyeColor.WHITE};

    public enum Island {
        GROVE(8), CASTLE(8), LAKE(9), MEADOW(9), MOON(9),
        PEARL(8), REEF(11), BOAT(9), CRATERS(9), ROCKET(8), CHEESE(9), LANTERNS(8), STAR(10), MUSHROOMS(9), STUMP(8), BERRIES(8);

        final int radius;

        Island(int radius) {
            this.radius = radius;
        }

        public int radius() {
            return radius;
        }
    }

    /** Темы снов; порядок как у d.theme: 0 — обычная кровать, дальше CribBlock.Kind. Первый остров всегда начальный. */
    public enum Theme {
        CLOUDS(Island.GROVE, Island.CASTLE, Island.LAKE, Island.MEADOW, Island.MOON),
        STARS(Island.LANTERNS, Island.STAR, Island.MOON, Island.CASTLE, Island.MEADOW),
        FOREST(Island.MUSHROOMS, Island.STUMP, Island.BERRIES, Island.GROVE, Island.LAKE),
        SEA(Island.PEARL, Island.REEF, Island.BOAT, Island.LAKE, Island.MEADOW),
        SPACE(Island.CRATERS, Island.ROCKET, Island.CHEESE, Island.MOON, Island.MEADOW);

        public final List<Island> islands;

        Theme(Island... islands) {
            this.islands = List.of(islands);
        }

        public String key() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        /** Каждая тема живёт на своей полосе измерения, поэтому и небо на клиенте знает её по координате. */
        public static Theme at(double z) {
            return values()[Mth.clamp(Mth.floor((z + STRIP / 4.0) / STRIP), 0, values().length - 1)];
        }

        public int z() {
            return ordinal() * STRIP;
        }
    }

    /** Готовый сон: куда поставить игрока, где середины островов (и какие они) и где сундучки. */
    public record Dream(BlockPos first, List<BlockPos> stops, List<Island> kinds, List<BlockPos> chests) {}

    public static final int STRIP = 1024;
    /** Сундучки строящегося сна. */
    private static final List<BlockPos> CHESTS = new ArrayList<>();

    private DreamBuilder() {}

    /** Начальный остров всегда первый, остальные вперемешку. */
    public static Dream build(ServerLevel level, BlockPos start, Theme theme, RandomSource random) {
        clear(level, start);
        CHESTS.clear();
        List<BlockPos> stops = new ArrayList<>();
        List<Island> order = new ArrayList<>(theme.islands.subList(1, theme.islands.size()));
        Collections.shuffle(order, new java.util.Random(random.nextLong()));
        order.addFirst(theme.islands.getFirst());
        BlockPos centre = start;
        Island before = null;
        for (Island kind : order) {
            if (before != null) {
                double turn = (random.nextDouble() - 0.5) * 1.2;
                int far = before.radius + kind.radius + GAP;
                Vec3 way = new Vec3(Math.sin(turn), 0, Math.cos(turn));
                BlockPos next = centre.offset((int) Math.round(way.x * far), random.nextInt(4) - 1, (int) Math.round(way.z * far));
                Vec3 middle = centre.getCenter().add(way.scale(before.radius + GAP / 2.0));
                sheep(level, middle.x, Math.min(centre.getY(), next.getY()) - 0.7, middle.z, random);
                puff(level, BlockPos.containing(centre.getCenter().add(way.scale(before.radius + 2.2))).below(), 1, Look.values()[random.nextInt(4)]);
                puff(level, BlockPos.containing(centre.getCenter().add(way.scale(far - kind.radius - 2.2))).atY(next.getY() - 1), 1, Look.values()[random.nextInt(4)]);
                centre = next;
            }
            island(level, centre, kind, random);
            stops.add(centre);
            before = kind;
        }
        return new Dream(start.above().north(4), stops, order, List.copyOf(CHESTS));
    }

    /** Стереть прошлый сон на этом участке. */
    private static void clear(ServerLevel level, BlockPos start) {
        AABB plot = new AABB(start).inflate(110, 60, 0).expandTowards(0, 0, 170).expandTowards(0, 0, -24);
        for (int cx = Mth.floor(plot.minX) >> 4; cx <= Mth.floor(plot.maxX) >> 4; cx++) {
            for (int cz = Mth.floor(plot.minZ) >> 4; cz <= Mth.floor(plot.maxZ) >> 4; cz++) {
                var chunk = level.getChunk(cx, cz);
                for (int i = 0; i < chunk.getSectionsCount(); i++) {
                    if (chunk.getSection(i).hasOnlyAir()) {
                        continue;
                    }
                    int y = chunk.getSectionYFromSectionIndex(i) << 4;
                    for (BlockPos pos : BlockPos.betweenClosed(cx << 4, y, cz << 4, (cx << 4) + 15, y + 15, (cz << 4) + 15)) {
                        if (!level.getBlockState(pos).isAir()) {
                            level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
                        }
                    }
                }
            }
        }
        level.getEntitiesOfClass(Entity.class, plot, e -> !(e instanceof Player)).forEach(Entity::discard);
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, FLAGS);
    }

    private static BlockState cloud(Look look) {
        return MyMod.DREAM_CLOUD.get().defaultBlockState().setValue(Look.PROPERTY, look);
    }

    private static void sheep(ServerLevel level, double x, double y, double z, RandomSource random) {
        DreamSheep sheep = MyMod.DREAM_SHEEP.get().create(level);
        sheep.moveTo(x, y, z, random.nextInt(360), 0);
        sheep.yBodyRot = sheep.yHeadRot = sheep.getYRot();
        sheep.setColor(FLEECE[random.nextInt(FLEECE.length)]);
        level.addFreshEntity(sheep);
    }

    /** Маленькое облачко. */
    private static void puff(ServerLevel level, BlockPos at, int r, Look look) {
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-r, 0, -r), at.offset(r, 0, r))) {
            if (pos.distManhattan(at) <= r && level.getBlockState(pos).isAir()) {
                set(level, pos, cloud(look));
            }
        }
    }

    /** Остров: ровный верх на высоте centre, снизу пухлое брюшко. Стоять на centre.above(). */
    public static void island(ServerLevel level, BlockPos centre, Island kind, RandomSource random) {
        if (kind == Island.REEF) {
            reef(level, centre, random);
            return;
        }
        int r = kind.radius;
        double a = random.nextDouble() * 6.28, b = random.nextDouble() * 6.28;
        Look main = Look.values()[random.nextInt(4)], second = Look.values()[(main.ordinal() + 1 + random.nextInt(3)) % 4];
        for (int x = -r - 1; x <= r + 1; x++) {
            for (int z = -r - 1; z <= r + 1; z++) {
                double angle = Math.atan2(z, x), edge = r * (0.92 + 0.06 * Math.sin(3 * angle + a) + 0.05 * Math.sin(5 * angle + b));
                double d = Math.sqrt(x * x + z * z) / edge;
                if (d > 1) {
                    continue;
                }
                int deep = 1 + (int) ((1 - d * d) * r * 0.55 + Math.sin(x * 1.3 + a) * 0.7 + Math.sin(z * 1.1 + b) * 0.7);
                boolean spot = Math.sin(x * 0.7 + a) + Math.sin(z * 0.8 + b) > 0.9;
                for (int y = 0; y < Math.max(1, deep); y++) {
                    Look look = y == 0 ? spot ? second : main : y % 2 == 0 ? main : second;
                    set(level, centre.offset(x, -y, z), ground(kind, look, y, spot));
                }
            }
        }
        for (int i = 0; i < 4; i++) { // огоньки в облаке
            double angle = i * Math.PI / 2 + 0.7;
            set(level, centre.offset((int) (Math.cos(angle) * r * 0.65), 0, (int) (Math.sin(angle) * r * 0.65)), Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState());
        }
        switch (kind) {
            case GROVE -> grove(level, centre, random);
            case CASTLE -> castle(level, centre);
            case LAKE -> lake(level, centre);
            case MEADOW -> meadow(level, centre, random);
            case MOON -> moon(level, centre);
            case PEARL -> pearl(level, centre, random);
            case BOAT -> boat(level, centre);
            case CRATERS -> craters(level, centre);
            case ROCKET -> rocket(level, centre);
            case CHEESE -> cheese(level, centre);
            case LANTERNS -> lanterns(level, centre, random);
            case STAR -> star(level, centre);
            case MUSHROOMS -> mushrooms(level, centre);
            case STUMP -> stump(level, centre, random);
            case BERRIES -> berries(level, centre);
            case REEF -> { }
        }
    }

    /** Из чего сам остров: у лунных пыль, у морских песок, у лесных мох, остальное облако. */
    private static BlockState ground(Island kind, Look look, int y, boolean spot) {
        return switch (kind) {
            case CRATERS, ROCKET -> (y > 1 ? Blocks.SMOOTH_STONE : spot ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.WHITE_CONCRETE).defaultBlockState();
            case CHEESE -> (spot && y == 0 ? Blocks.HONEYCOMB_BLOCK : Blocks.YELLOW_CONCRETE).defaultBlockState();
            case PEARL, BOAT -> y == 0 && spot ? Blocks.SMOOTH_SANDSTONE.defaultBlockState() : y == 0 ? Blocks.CUT_SANDSTONE.defaultBlockState() : cloud(y % 2 == 0 ? Look.BLUE : Look.MINT);
            case MUSHROOMS, STUMP, BERRIES -> y == 0 ? (spot ? Blocks.MOSS_BLOCK : Blocks.LIME_WOOL).defaultBlockState() : cloud(y % 2 == 0 ? Look.MINT : Look.PINK);
            default -> cloud(look);
        };
    }

    private static void chest(ServerLevel level, BlockPos pos) {
        set(level, pos, MyMod.STAR_CHEST.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH).setValue(StarChestBlock.OPEN, false));
        CHESTS.add(pos.immutable());
    }

    /** Шар или его часть: from и to — от какой до какой высоты. */
    private static void ball(ServerLevel level, BlockPos at, double r, int from, int to, BlockState state) {
        int n = Mth.ceil(r);
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-n, from, -n), at.offset(n, to, n))) {
            if (pos.distSqr(at) <= r * r) {
                set(level, pos, state);
            }
        }
    }

    // ---- Море ----

    /** Ракушка с жемчужиной: створка открыта, внутри светится жемчуг и стоит сундучок. */
    private static void pearl(ServerLevel level, BlockPos centre, RandomSource random) {
        for (int x = -5; x <= 5; x++) {
            for (int z = 0; z <= 5; z++) { // нижняя створка веером
                if (x * x + (z - 1) * (z - 1) <= 26) {
                    set(level, centre.offset(x, 1, z), (Math.floorMod(x, 2) == 0 ? Blocks.PINK_CONCRETE : Blocks.WHITE_CONCRETE).defaultBlockState());
                }
            }
            for (int y = 2; y <= 7; y++) { // верхняя створка стоит за ней
                if (x * x + (y - 1) * (y - 1) <= 33) {
                    set(level, centre.offset(x, y, 6), (Math.floorMod(x, 2) == 0 ? Blocks.PINK_CONCRETE : Blocks.WHITE_CONCRETE).defaultBlockState());
                }
            }
        }
        ball(level, centre.offset(0, 4, 4), 1.5, -1, 1, Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState());
        chest(level, centre.offset(0, 2, 1));
        Block[] corals = {Blocks.TUBE_CORAL_BLOCK, Blocks.BRAIN_CORAL_BLOCK, Blocks.BUBBLE_CORAL_BLOCK, Blocks.HORN_CORAL_BLOCK};
        for (int i = 0; i < 4; i++) {
            BlockPos foot = centre.offset(i < 2 ? -6 : 6, 1, i % 2 == 0 ? -1 : 2);
            for (int y = 0; y < 1 + random.nextInt(3); y++) {
                set(level, foot.above(y), corals[i].defaultBlockState());
            }
        }
    }

    /** Чаша моря: стеклянные бока, кораллы и рыбки, на дне затонувший сундучок. Верх вровень с соседними островами. */
    private static void reef(ServerLevel level, BlockPos centre, RandomSource random) {
        int r = Island.REEF.radius;
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-r, -r, -r), centre.offset(r, 0, r))) {
            double d = Math.sqrt(pos.distSqr(centre));
            int y = pos.getY() - centre.getY();
            if (d > r + 0.4) {
                continue;
            }
            boolean bottom = y <= -r + 3;
            if (d > r - 1.1) {
                set(level, pos, y == 0 ? cloud(Look.BLUE) : bottom ? Blocks.SMOOTH_SANDSTONE.defaultBlockState() : Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState());
            } else if (y <= -r + 2) {
                set(level, pos, Blocks.SMOOTH_SANDSTONE.defaultBlockState());
            }
        }
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-r, -r + 3, -r), centre.offset(r, 0, r))) {
            if (Math.sqrt(pos.distSqr(centre)) <= r - 1.1) {
                set(level, pos, Blocks.WATER.defaultBlockState());
            }
        }
        BlockPos floor = centre.below(r - 3);
        Block[] blocks = {Blocks.TUBE_CORAL_BLOCK, Blocks.BRAIN_CORAL_BLOCK, Blocks.BUBBLE_CORAL_BLOCK, Blocks.FIRE_CORAL_BLOCK, Blocks.HORN_CORAL_BLOCK};
        Block[] fans = {Blocks.TUBE_CORAL, Blocks.BRAIN_CORAL, Blocks.BUBBLE_CORAL, Blocks.FIRE_CORAL, Blocks.HORN_CORAL};
        for (int i = 0; i < 9; i++) {
            double angle = i * 0.698;
            BlockPos foot = floor.offset((int) Math.round(Math.cos(angle) * 4.4), 0, (int) Math.round(Math.sin(angle) * 4.4));
            int tall = 1 + random.nextInt(3);
            for (int y = 0; y < tall; y++) {
                set(level, foot.above(y), blocks[i % 5].defaultBlockState());
            }
            set(level, foot.above(tall), i % 3 == 0 ? Blocks.SEA_LANTERN.defaultBlockState() : fans[i % 5].defaultBlockState());
        }
        chest(level, floor);
        for (int i = 0; i < 9; i++) {
            net.minecraft.world.entity.animal.TropicalFish fish = net.minecraft.world.entity.EntityType.TROPICAL_FISH.create(level);
            double angle = i * 0.7;
            fish.moveTo(centre.getX() + 0.5 + Math.cos(angle) * 4, centre.getY() - 3 - i % 3, centre.getZ() + 0.5 + Math.sin(angle) * 4, i * 40, 0);
            fish.finalizeSpawn(level, level.getCurrentDifficultyAt(centre), net.minecraft.world.entity.MobSpawnType.MOB_SUMMONED, null);
            fish.setPersistenceRequired();
            level.addFreshEntity(fish);
        }
    }

    /** Бумажный кораблик с полосатым парусом. */
    private static void boat(ServerLevel level, BlockPos centre) {
        for (int z = -5; z <= 5; z++) {
            int half = z == -5 || z == 5 ? 0 : Math.abs(z) == 4 ? 1 : Math.abs(z) == 3 ? 2 : 3;
            for (int x = -half; x <= half; x++) {
                set(level, centre.offset(x, 1, z), Blocks.WHITE_WOOL.defaultBlockState());
                if (Math.abs(x) == half || Math.abs(z) >= 4) {
                    set(level, centre.offset(x, 2, z), Blocks.LIGHT_BLUE_WOOL.defaultBlockState());
                    if (Math.abs(z) >= 4) {
                        set(level, centre.offset(x, 3, z), Blocks.WHITE_WOOL.defaultBlockState());
                    }
                }
            }
        }
        set(level, centre.offset(-3, 2, -1), Blocks.AIR.defaultBlockState()); // трап
        set(level, centre.offset(3, 2, -1), Blocks.AIR.defaultBlockState());
        for (int y = 2; y <= 10; y++) {
            set(level, centre.offset(0, y, 1), Blocks.STRIPPED_CHERRY_LOG.defaultBlockState());
        }
        for (int y = 4; y <= 9; y++) {
            for (int x = -(10 - y) / 2 - 1; x <= (10 - y) / 2 + 1; x++) {
                set(level, centre.offset(x, y, 0), (y % 2 == 0 ? Blocks.PINK_WOOL : Blocks.WHITE_WOOL).defaultBlockState());
            }
        }
        set(level, centre.offset(0, 11, 1), Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState());
        chest(level, centre.offset(0, 2, 3));
    }

    // ---- Луна ----

    /** Кратеры: в самом глубоком сундучок. */
    private static void craters(ServerLevel level, BlockPos centre) {
        int[][] holes = {{0, 3, 3}, {-5, -1, 2}, {5, -2, 2}, {4, 5, 1}, {-4, 5, 1}};
        for (int[] h : holes) {
            for (int x = -h[2] - 1; x <= h[2] + 1; x++) {
                for (int z = -h[2] - 1; z <= h[2] + 1; z++) {
                    double d = Math.sqrt(x * x + z * z);
                    BlockPos pos = centre.offset(h[0] + x, 0, h[1] + z);
                    if (d <= h[2] - 0.2) {
                        set(level, pos, Blocks.AIR.defaultBlockState());
                        set(level, pos.below(), (h[2] == 3 ? Blocks.LIGHT_BLUE_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE).defaultBlockState());
                        set(level, pos.below(2), Blocks.SMOOTH_STONE.defaultBlockState());
                    } else if (d <= h[2] + 0.9 && h[2] > 1 && !level.getBlockState(pos).isAir()) {
                        set(level, pos.above(), Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
                    }
                }
            }
        }
        chest(level, centre.offset(0, 0, 3));
        for (int y = 1; y <= 4; y++) { // флажок
            set(level, centre.offset(-3, y, -3), Blocks.WHITE_CONCRETE.defaultBlockState());
        }
        for (int x = -6; x <= -4; x++) {
            set(level, centre.offset(x, 4, -3), Blocks.PINK_WOOL.defaultBlockState());
            set(level, centre.offset(x, 3, -3), Blocks.LIGHT_BLUE_WOOL.defaultBlockState());
        }
    }

    /** Игрушечная ракета, дверца открыта. */
    private static void rocket(ServerLevel level, BlockPos centre) {
        for (int y = 1; y <= 12; y++) {
            double r = y <= 7 ? 3.2 : 3.2 - (y - 7) * 0.62;
            for (int x = -4; x <= 4; x++) {
                for (int z = -4; z <= 4; z++) {
                    double d = Math.sqrt(x * x + z * z);
                    if (d > r || d <= r - 1.1 && y <= 8) {
                        continue;
                    }
                    set(level, centre.offset(x, y, z), (y > 8 ? Blocks.PINK_CONCRETE : y == 5 ? Blocks.LIGHT_BLUE_CONCRETE : Blocks.WHITE_CONCRETE).defaultBlockState());
                }
            }
        }
        for (int y = 1; y <= 3; y++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -4; z <= -2; z++) {
                    set(level, centre.offset(x, y, z), Blocks.AIR.defaultBlockState());
                }
            }
        }
        for (int s : new int[] {-1, 1}) {
            for (int y = 1; y <= 4; y++) { // крылышки и круглые окошки
                for (int out = 3; out <= 6 - y / 2 - (y == 1 ? 0 : 1); out++) {
                    set(level, centre.offset(s * out, y, 1), Blocks.PINK_CONCRETE.defaultBlockState());
                }
            }
            set(level, centre.offset(s * 3, 6, 0), Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState());
        }
        set(level, centre.offset(0, 8, 0), Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState());
        chest(level, centre.offset(0, 1, 1));
    }

    /** Луна же из сыра: дырявая горка, сундучок в норке. */
    private static void cheese(ServerLevel level, BlockPos centre) {
        ball(level, centre.above(), 6, 0, 6, Blocks.YELLOW_CONCRETE.defaultBlockState());
        double[][] holes = {{0, 1, -4, 2.6}, {0, 1, -1, 2.3}, {-5, 3, 1, 1.9}, {5, 2, 2, 1.8}, {1, 6, 1, 1.7}, {-2, 4, -4, 1.4}, {3, 5, -3, 1.3}, {-3, 2, 5, 1.7}};
        for (double[] h : holes) {
            BlockPos at = centre.offset((int) h[0], 1 + (int) h[1], (int) h[2]);
            for (BlockPos pos : BlockPos.betweenClosed(at.offset(-3, -3, -3), at.offset(3, 3, 3))) {
                if (pos.getY() > centre.getY() && pos.distSqr(at) <= h[3] * h[3]) {
                    set(level, pos, Blocks.AIR.defaultBlockState());
                }
            }
        }
        set(level, centre.offset(0, 5, 0), Blocks.OCHRE_FROGLIGHT.defaultBlockState());
        chest(level, centre.offset(0, 1, 0));
    }

    // ---- Звёздная ночь ----

    /** Деревца, на которых растут фонарики. */
    private static void lanterns(ServerLevel level, BlockPos centre, RandomSource random) {
        int[][] spots = {{-5, 0}, {5, 1}, {-3, 5}, {4, 5}};
        for (int[] s : spots) {
            BlockPos foot = centre.offset(s[0], 1, s[1]);
            int tall = 4 + random.nextInt(2);
            for (int y = 0; y < tall; y++) {
                set(level, foot.above(y), Blocks.STRIPPED_WARPED_STEM.defaultBlockState());
            }
            ball(level, foot.above(tall), 2.3, -1, 2, cloud(Look.LILAC));
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos hang = foot.above(tall - 2).relative(side, 2);
                set(level, hang.above(), cloud(Look.LILAC));
                set(level, hang, Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
            }
        }
        chest(level, centre.offset(0, 1, 3));
    }

    /** Большая звезда лежит на облаке и улыбается вверх. */
    private static void star(ServerLevel level, BlockPos centre) {
        for (int x = -9; x <= 9; x++) {
            for (int z = -9; z <= 9; z++) {
                double angle = Math.atan2(x, z), part = Math.abs(Math.floorMod((int) Math.round(Math.toDegrees(angle)), 72) / 36.0 - 1);
                if (Math.sqrt(x * x + z * z) <= 4 + 5 * part * part) {
                    boolean face = z == 1 && Math.abs(x) == 2 || z == 0 && Math.abs(x) == 2 || z == -2 && Math.abs(x) <= 1 || z == -1 && Math.abs(x) == 2;
                    boolean cheek = z == -1 && Math.abs(x) == 3;
                    set(level, centre.offset(x, 1, z), (face ? Blocks.BROWN_WOOL : cheek ? Blocks.PINK_WOOL : (x + z) % 5 == 0 ? Blocks.OCHRE_FROGLIGHT : Blocks.YELLOW_WOOL).defaultBlockState());
                }
            }
        }
        chest(level, centre.offset(0, 2, 4));
    }

    // ---- Сладкий лес ----

    /** Грибы-великаны: на высокий забираются по шляпкам пониже. */
    private static void mushrooms(ServerLevel level, BlockPos centre) {
        int[][] caps = {{-4, -2, 1, 2}, {-5, 3, 2, 2}, {0, 4, 3, 3}, {5, 1, 5, 2}};
        BlockState[] colours = {Blocks.PINK_WOOL.defaultBlockState(), Blocks.RED_WOOL.defaultBlockState(), Blocks.PINK_WOOL.defaultBlockState(), Blocks.PURPLE_WOOL.defaultBlockState()};
        for (int i = 0; i < caps.length; i++) {
            int[] c = caps[i];
            for (int y = 1; y < c[2] + 1; y++) {
                set(level, centre.offset(c[0], y, c[1]), Blocks.MUSHROOM_STEM.defaultBlockState());
            }
            for (int x = -c[3]; x <= c[3]; x++) {
                for (int z = -c[3]; z <= c[3]; z++) {
                    if (Math.abs(x) + Math.abs(z) < c[3] * 2) {
                        boolean dot = Math.floorMod(x * 2 + z * 3 + i, 5) == 0;
                        set(level, centre.offset(c[0] + x, c[2] + 1, c[1] + z), dot ? Blocks.WHITE_WOOL.defaultBlockState() : colours[i]);
                    }
                }
            }
        }
        set(level, centre.offset(-2, 1, 0), cushion(1)); // приступочка
        chest(level, centre.offset(0, 5, 4));
    }

    /** Домик в пеньке. */
    private static void stump(ServerLevel level, BlockPos centre, RandomSource random) {
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                double d = Math.sqrt(x * x + z * z);
                for (int y = 1; y <= 5; y++) {
                    if (d <= 4.4 && d > 3.2) {
                        set(level, centre.offset(x, y, z), Blocks.OAK_WOOD.defaultBlockState());
                    }
                }
                if (d <= 4.9) {
                    set(level, centre.offset(x, 6, z), (d > 4 ? Blocks.OAK_WOOD : (int) d % 2 == 0 ? Blocks.STRIPPED_OAK_WOOD : Blocks.STRIPPED_BIRCH_WOOD).defaultBlockState());
                }
                if (d > 4.4 && d <= 5.6 && random.nextInt(3) == 0) {
                    set(level, centre.offset(x, 1, z), Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
                }
            }
        }
        for (int y = 1; y <= 3; y++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -6; z <= -3; z++) {
                    if (y < 3 || x == 0) {
                        set(level, centre.offset(x, y, z), Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
        set(level, centre.offset(0, 5, 0), Blocks.SHROOMLIGHT.defaultBlockState());
        set(level, centre.offset(-2, 1, 0), cushion(0));
        set(level, centre.offset(2, 1, 0), cushion(1));
        chest(level, centre.offset(0, 1, 2));
    }

    /** Клубничины ростом с дом. */
    private static void berries(ServerLevel level, BlockPos centre) {
        int[][] at = {{-4, 3, 3}, {4, 4, 3}, {5, -3, 2}, {-5, -3, 2}};
        for (int[] b : at) {
            BlockPos foot = centre.offset(b[0], 0, b[1]);
            int tall = b[2] * 2 + 1;
            for (int y = 1; y <= tall; y++) {
                double r = b[2] * Math.sin(Math.PI * (0.12 + 0.62 * y / tall)) + 0.25;
                for (int x = -b[2]; x <= b[2]; x++) {
                    for (int z = -b[2]; z <= b[2]; z++) {
                        if (x * x + z * z <= r * r) {
                            set(level, foot.offset(x, y, z), (Math.floorMod(x * 3 + y * 5 + z * 7, 9) == 0 ? Blocks.YELLOW_WOOL : Blocks.RED_WOOL).defaultBlockState());
                        }
                    }
                }
            }
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    set(level, foot.offset(x, tall + 1, z), Blocks.LIME_WOOL.defaultBlockState());
                }
            }
            set(level, foot.above(tall + 2), Blocks.GREEN_WOOL.defaultBlockState());
        }
        chest(level, centre.offset(0, 1, 3));
    }

    /** Деревья из сладкой ваты. */
    private static void grove(ServerLevel level, BlockPos centre, RandomSource random) {
        int[][] spots = {{-5, 1}, {5, 2}, {-2, 5}, {3, -3}};
        Look[] candy = {Look.PINK, Look.BLUE, Look.LILAC, Look.PINK};
        for (int i = 0; i < spots.length; i++) {
            BlockPos foot = centre.offset(spots[i][0], 1, spots[i][1]);
            int tall = 3 + random.nextInt(2);
            for (int y = 0; y < tall; y++) {
                set(level, foot.above(y), Blocks.STRIPPED_CHERRY_LOG.defaultBlockState());
            }
            BlockPos top = foot.above(tall + 1);
            for (BlockPos pos : BlockPos.betweenClosed(top.offset(-2, -1, -2), top.offset(2, 2, 2))) {
                double d = pos.distToCenterSqr(top.getX() + 0.5, top.getY() + 0.8, top.getZ() + 0.5);
                if (d < 5.2) {
                    set(level, pos, d > 3.6 && random.nextInt(3) == 0 ? Blocks.CHERRY_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true) : cloud(candy[i]));
                }
            }
        }
        chest(level, centre.offset(0, 1, 3));
    }

    /** Крепость из подушек с пледом: сундучок внутри. */
    private static void castle(ServerLevel level, BlockPos centre) {
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                boolean wall = Math.abs(x) == 3 || Math.abs(z) == 3, corner = Math.abs(x) == 3 && Math.abs(z) == 3;
                int tall = corner ? 5 : wall ? z == -3 && x == 0 ? 0 : 3 : 0;
                for (int y = 1; y <= tall; y++) {
                    set(level, centre.offset(x, y, z), cushion(x + 2 * y + 3 * z));
                }
            }
        }
        set(level, centre.offset(0, 3, -3), cushion(1));
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                BlockPos pos = centre.offset(x, 3, z);
                set(level, pos, MyMod.BLANKET.get().defaultBlockState().setValue(Look.PROPERTY, Look.LILAC));
            }
        }
        for (int x = -2; x <= 2; x++) { // срастить полотно
            for (int z = -2; z <= 2; z++) {
                BlockPos pos = centre.offset(x, 3, z);
                set(level, pos, ((FortBlock.Blanket) MyMod.BLANKET.get()).joined(level.getBlockState(pos), level, pos));
            }
        }
        chest(level, centre.offset(0, 1, 1));
    }

    private static BlockState cushion(int n) {
        return MyMod.CUSHION.get().defaultBlockState().setValue(Look.PROPERTY, Look.values()[Math.floorMod(n, 4)]);
    }

    /** Озеро с островком, а над ним радуга. */
    private static void lake(ServerLevel level, BlockPos centre) {
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                int d = x * x + z * z;
                if (d <= 26 && d > 2) {
                    set(level, centre.offset(x, -1, z), cloud(Look.BLUE));
                    set(level, centre.offset(x, 0, z), Blocks.WATER.defaultBlockState());
                }
            }
        }
        chest(level, centre.above());
        for (int c = 0; c < RAINBOW.length; c++) {
            double r = 8.4 - c * 0.85;
            for (double angle = 0; angle <= Math.PI; angle += 0.04) {
                BlockPos pos = centre.offset((int) Math.round(Math.cos(angle) * r), 1 + (int) Math.round(Math.sin(angle) * r), 3);
                if (level.getBlockState(pos).isAir()) {
                    set(level, pos, RAINBOW[c].defaultBlockState());
                }
            }
        }
    }

    /** Лужайка с овечками: до сундучка на высоком облаке только с их спинок. */
    private static void meadow(ServerLevel level, BlockPos centre, RandomSource random) {
        for (int i = 0; i < 5; i++) {
            double angle = i * 1.257;
            sheep(level, centre.getX() + 0.5 + Math.cos(angle) * 4.6, centre.getY() + 1, centre.getZ() + 0.5 + Math.sin(angle) * 4.6, random);
        }
        puff(level, centre.above(5), 2, Look.PINK);
        chest(level, centre.above(6));
        for (int i = 0; i < 6; i++) {
            double angle = i * 1.047 + 0.4;
            set(level, centre.offset((int) (Math.cos(angle) * 7), 1, (int) (Math.sin(angle) * 7)), Blocks.AMETHYST_CLUSTER.defaultBlockState());
        }
    }

    /** Месяц лежит на облаке, как люлька. */
    private static void moon(ServerLevel level, BlockPos centre) {
        for (int x = -7; x <= 7; x++) {
            for (int y = 0; y <= 14; y++) {
                double outer = Math.hypot(x, y - 7), inner = Math.hypot(x - 1.5, y - 9.6);
                if (outer < 7.3 && inner > 6.1) {
                    for (int z = 1; z <= 2; z++) {
                        set(level, centre.offset(x, y + 1, z), (outer > 6.4 ? Blocks.YELLOW_WOOL : Blocks.OCHRE_FROGLIGHT).defaultBlockState());
                    }
                }
            }
        }
        BlockPos cradle = centre.offset(1, 1, 1);
        while (!level.getBlockState(cradle).isAir()) {
            cradle = cradle.above();
        }
        chest(level, cradle);
        for (int i = 0; i < 3; i++) { // ступеньки из подушек
            for (int y = 1; y <= i + 1; y++) {
                set(level, centre.offset(1, y, i - 3), cushion(i + y));
            }
        }
    }
}
