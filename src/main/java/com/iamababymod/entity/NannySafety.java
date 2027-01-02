package com.iamababymod.entity;

import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperLogic;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.event.EventHooks;

/** Няню не обидишь и чужим модом: не садится в чужой транспорт, не идёт на поводок, от побоев уходит домой, а клетку разносит. */
public class NannySafety {
    /** Ниже этого здоровья няня не остаётся. */
    private static final float ENOUGH = 6;
    /** Столько ударов за столько тиков она терпит. */
    private static final int HITS = 5, MEMORY = 600;
    /** Клетка: своими ногами можно обойти меньше клеточек, чем столько. */
    private static final int TIGHT = 16;
    private static final int CHECK = 100, LOCKED = DiaperLogic.MINUTE, WORDS = 200;

    private final NannyEntity nanny;
    private final Deque<Long> hits = new ArrayDeque<>();
    private int locked, leaves;
    private long nextWords;

    NannySafety(NannyEntity nanny) {
        this.nanny = nanny;
    }

    /** Зовётся каждый тик, даже если няню куда-то посадили силой. */
    void tick() {
        if (nanny.isPassenger()) { // из старого мира или чужим модом в обход отказа
            nanny.stopRiding();
            refuse("nanny_no_ride");
        }
        if (nanny.isLeashed()) {
            nanny.dropLeash(true, true);
            refuse("nanny_no_leash");
        }
        if (nanny.tickCount % CHECK == 0 && nanny.mayLeave() && !nanny.mustStay()) {
            locked = cage() ? locked + CHECK : 0;
            if (locked >= LOCKED) {
                locked = 0;
                if (!punish()) {
                    leave("nanny_uncaged", null);
                }
            }
        }
    }

    /** Для автотестов: будто заперта уже почти минуту. */
    public void hurry() {
        locked = LOCKED - CHECK;
    }

    /** Для автотестов. */
    public String state() {
        return "заперта " + locked + ", клетка " + cage() + ", мест в воздухе " + air().size() + ", свободна " + nanny.mayLeave() + ", уходила " + leaves;
    }

    /** «Я лучше ножками»: говорит тому, кто рядом, но не частит. */
    void refuse(String phrase) {
        long now = nanny.level().getGameTime();
        if (now >= nextWords && nanny.level().getNearestPlayer(nanny, 8) instanceof ServerPlayer player) {
            nextWords = now + WORDS;
            nanny.sayRandom(player, phrase);
        }
    }

    /** До удара. Возвращает true, если няня не стала его терпеть и ушла. */
    boolean spare(DamageSource source, float amount) {
        if (!nanny.mayLeave()) {
            return false;
        }
        boolean fell = source.is(DamageTypes.FELL_OUT_OF_WORLD);
        return (fell || !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && amount > 0 && !nanny.isInvulnerableTo(source) && nanny.getHealth() - amount < ENOUGH) && leave(source);
    }

    /** После удара, который прошёл: пятый подряд уже лишний. */
    boolean enough(DamageSource source) {
        long now = nanny.level().getGameTime();
        hits.addLast(now);
        while (now - hits.peekFirst() > MEMORY) {
            hits.removeFirst();
        }
        return hits.size() >= HITS && nanny.mayLeave() && leave(source);
    }

    /** Сколько раз уходила: по разнице видно, что ушла посреди удара. */
    int leaves() {
        return leaves;
    }

    boolean leave(DamageSource source) {
        return leave("nanny_escape", source.getEntity() instanceof ServerPlayer player ? player : null);
    }

    private boolean leave(String phrase, @Nullable ServerPlayer culprit) {
        ServerLevel level = (ServerLevel) nanny.level();
        if (nanny.mustStay()) {
            hits.clear();
            leaves++;
            nanny.setHealth(nanny.getMaxHealth());
            nanny.clearFire();
            return true;
        }
        BlockPos to = refuge(level);
        ServerPlayer hears = culprit != null ? culprit : level.getNearestPlayer(nanny, 16) instanceof ServerPlayer near ? near : null;
        Vec3 from = nanny.position();
        nanny.dropEverything();
        if (hears != null) {
            nanny.sayRandom(hears, phrase);
        }
        if (culprit != null) {
            nanny.sulk(culprit);
        }
        hits.clear();
        locked = 0;
        leaves++;
        nanny.setHealth(nanny.getMaxHealth());
        nanny.clearFire();
        nanny.fallDistance = 0;
        nanny.setDeltaMovement(Vec3.ZERO);
        petals(level, from);
        if (to != null) {
            nanny.moveTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5, nanny.getYRot(), 0);
            petals(level, nanny.position());
        }
        return true;
    }

    private void petals(ServerLevel level, Vec3 at) {
        level.sendParticles(ParticleTypes.CHERRY_LEAVES, at.x, at.y + 1, at.z, 30, 0.4, 0.8, 0.4, 0);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_CHIME, nanny.getSoundSource(), 1, 1.3F);
    }

    /** Место дома, где можно встать и откуда можно выйти; если дом застроили, то рядом с ним на улице. */
    @Nullable
    private BlockPos refuge(ServerLevel level) {
        BlockPos home = nanny.refugeCenter();
        if (good(home)) {
            return home;
        }
        RandomSource random = nanny.getRandom();
        for (int i = 0; i < 40; i++) {
            BlockPos pos = home.offset(random.nextIntBetweenInclusive(-6, 6), random.nextIntBetweenInclusive(-2, 2), random.nextIntBetweenInclusive(-6, 6));
            if (good(pos)) {
                return pos;
            }
        }
        for (int i = 0; i < 30; i++) {
            BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, home.offset(random.nextIntBetweenInclusive(-20, 20), 0, random.nextIntBetweenInclusive(-20, 20)));
            if (good(pos)) {
                return pos;
            }
        }
        return null;
    }

    private boolean good(BlockPos pos) {
        nanny.level().getChunkAt(pos); // дом мог быть далеко и выгружен
        return nanny.stands(pos) && reach(pos).size() >= TIGHT;
    }

    // Клетка

    /** Заперта в тесноте. Если рядом внутри сидит друг, это не клетка, а домик. */
    private boolean cage() {
        Set<BlockPos> room = reach(nanny.blockPosition());
        return room.size() < TIGHT && nanny.level().players().stream().noneMatch(p -> !p.isSpectator() && nanny.isFriendly(p)
                && (room.contains(p.blockPosition()) || p.getVehicle() == nanny));
    }

    /** Клеточки, до которых няня дойдёт сама; дальше TIGHT не считает. Деревянную дверь она откроет, по лестнице вылезет. */
    private Set<BlockPos> reach(BlockPos start) {
        Set<BlockPos> seen = new HashSet<>(List.of(start));
        Deque<BlockPos> queue = new ArrayDeque<>(seen);
        while (!queue.isEmpty() && seen.size() < TIGHT) {
            BlockPos pos = queue.removeFirst();
            if (state(pos).is(BlockTags.CLIMBABLE) && free(pos.above(), false)) {
                visit(pos.above(), seen, queue);
            }
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos next = pos.relative(side);
                if (free(next, true) && free(next.above(), false)) {
                    for (int i = 0; i < 3 && free(next.below(), false); i++) { // спрыгнет
                        next = next.below();
                    }
                    visit(next, seen, queue);
                } else if (free(pos.above(2), false) && free(next.above(), true) && free(next.above(2), false) && !tall(next)) { // запрыгнет
                    visit(next.above(), seen, queue);
                }
            }
        }
        return seen;
    }

    // Божественная кара

    /** Область 5 на 5: столько блоков в каждую сторону; вверх — четыре от пола. */
    private static final int BLAST = 2, UP = 4;
    /** Закрыта наглухо, если даже летая нашла бы меньше мест, чем столько. */
    private static final int SEALED = 48;

    /** Ломает клетку, если та закрыта и сверху. Открытую сверху загородку и яму не трогает. Возвращает true, если вышла на волю. */
    private boolean punish() {
        ServerLevel level = (ServerLevel) nanny.level();
        if (!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING) || air().size() >= SEALED) {
            return false;
        }
        boolean said = false;
        for (int layer = 0; layer < 3 && cage(); layer++) { // стенки бывают двойные
            List<BlockPos> shell = shell();
            if (shell.isEmpty()) {
                break;
            }
            if (!said) {
                said = true;
                if (level.getNearestPlayer(nanny, 16) instanceof ServerPlayer player) {
                    nanny.sayRandom(player, "nanny_kara");
                }
            }
            shell.forEach(pos -> level.destroyBlock(pos, true, nanny));
        }
        if (said) {
            push(level);
            nanny.punished();
        }
        return said && !cage();
    }

    /** Места, куда няня поместилась бы, умей она летать: так видно, есть ли выход сверху. */
    private Set<BlockPos> air() {
        Set<BlockPos> seen = new HashSet<>(List.of(nanny.blockPosition()));
        Deque<BlockPos> queue = new ArrayDeque<>(seen);
        while (!queue.isEmpty() && seen.size() < SEALED) {
            BlockPos pos = queue.removeFirst();
            for (Direction side : Direction.values()) {
                BlockPos next = pos.relative(side);
                if (free(next, false) && free(next.above(), false)) {
                    visit(next, seen, queue);
                }
            }
        }
        return seen;
    }

    /** Стенки и крышка вплотную к месту, где она заперта, не дальше 5 на 5 от середины клетки: няня могла стоять и в уголке. Пол и всё, что за клеткой, остаётся. */
    private List<BlockPos> shell() {
        BlockPos center = nanny.blockPosition();
        var x = air().stream().mapToInt(BlockPos::getX).summaryStatistics();
        var z = air().stream().mapToInt(BlockPos::getZ).summaryStatistics();
        center = new BlockPos(Math.clamp(Math.floorDiv(x.getMin() + x.getMax(), 2), center.getX() - 1, center.getX() + 1), center.getY(),
                Math.clamp(Math.floorDiv(z.getMin() + z.getMax(), 2), center.getZ() - 1, center.getZ() + 1));
        Set<BlockPos> out = new HashSet<>();
        for (BlockPos body : air()) {
            for (BlockPos pos : BlockPos.betweenClosed(body.offset(-1, 0, -1), body.offset(1, 2, 1))) {
                int up = pos.getY() - center.getY();
                if (Math.abs(pos.getX() - center.getX()) <= BLAST && Math.abs(pos.getZ() - center.getZ()) <= BLAST && up >= 0 && up < UP && breaks(pos)) {
                    out.add(pos.immutable());
                }
            }
        }
        return List.copyOf(out);
    }

    /** Сундуки и прочее с содержимым, неразрушимое, вещи нашего мода и чужие приваты не трогает. */
    private boolean breaks(BlockPos pos) {
        BlockState state = state(pos);
        return !state.getCollisionShape(nanny.level(), pos).isEmpty() && state.getDestroySpeed(nanny.level(), pos) >= 0 && !state.hasBlockEntity()
                && !BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals(MyMod.MOD_ID)
                && state.canEntityDestroy(nanny.level(), pos, nanny) && EventHooks.onEntityDestroyBlock(nanny, pos, state);
    }

    /** Волна: игроков и монстров мягко отодвигает, никого не ранит. */
    private void push(ServerLevel level) {
        for (LivingEntity who : level.getEntitiesOfClass(LivingEntity.class, nanny.getBoundingBox().inflate(4), e -> e instanceof Enemy || e instanceof Player && !e.isSpectator())) {
            who.knockback(0.9, nanny.getX() - who.getX(), nanny.getZ() - who.getZ());
            who.hurtMarked = true;
        }
        for (int i = 0; i < 32; i++) {
            double a = i * Math.PI / 16;
            level.sendParticles(ParticleTypes.END_ROD, nanny.getX() + Math.cos(a) * 2, nanny.getY() + 0.8, nanny.getZ() + Math.sin(a) * 2, 1, 0, 0, 0, 0.02);
        }
        level.sendParticles(ParticleTypes.EXPLOSION, nanny.getX(), nanny.getY() + 1, nanny.getZ(), 3, 1, 0.5, 1, 0);
        level.playSound(null, nanny.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, nanny.getSoundSource(), 1.5F, 0.6F);
        level.playSound(null, nanny.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, nanny.getSoundSource(), 1.5F, 0.5F);
    }

    private static void visit(BlockPos pos, Set<BlockPos> seen, Deque<BlockPos> queue) {
        if (seen.add(pos)) {
            queue.add(pos);
        }
    }

    private BlockState state(BlockPos pos) {
        return nanny.level().getBlockState(pos);
    }

    /** Пройдёт ли через блок; через низенький (коврик, плита) перешагнёт, если он под ногами. */
    private boolean free(BlockPos pos, boolean feet) {
        BlockState state = state(pos);
        if (state.getBlock() instanceof DoorBlock) {
            return state.getValue(DoorBlock.OPEN) || DoorBlock.isWoodenDoor(state);
        }
        if (state.getBlock() instanceof TrapDoorBlock && state.getValue(TrapDoorBlock.OPEN) || state.is(BlockTags.CLIMBABLE)) {
            return true;
        }
        VoxelShape shape = state.getCollisionShape(nanny.level(), pos);
        return shape.isEmpty() || feet && shape.max(Direction.Axis.Y) <= 0.6;
    }

    /** Забор и стена выше, чем она прыгает. */
    private boolean tall(BlockPos pos) {
        VoxelShape shape = state(pos).getCollisionShape(nanny.level(), pos);
        return !shape.isEmpty() && shape.max(Direction.Axis.Y) > 1.1;
    }
}
