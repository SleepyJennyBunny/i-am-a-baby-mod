package com.iamababymod.entity;

import com.iamababymod.Config;
import com.iamababymod.MyMod;
import com.iamababymod.block.CribBlock;
import com.iamababymod.entity.NannyEntity.Action;
import com.iamababymod.entity.NannyEntity.Mood;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/** «Не пора ли в кроватку?» Няня спрашивает, даёт пять минуточек, берёт за ручку и ведёт к кровати, а если её нет, ставит колыбельку. */
class NannyBedtime {
    private enum Step { IDLE, ASKED, WAIT, LEAD }

    /** За сколько блоков няня замечает монстров, пока ведёт спать, и когда её отвлекли во второй раз. */
    private static final int CALM_RADIUS = 10, RAGE_RADIUS = 30;
    private static final int BED_RADIUS = 20, FIVE_MINUTES = 2400, GIVE_UP = 1600;

    private final NannyEntity nanny;
    private Step step = Step.IDLE;
    @Nullable
    private ServerPlayer player;
    @Nullable
    private BlockPos bed;
    private int ticks, stuck, refused, interruptions;
    private boolean rage;
    private long askAt, doneNight = -1;
    private Vec3 lastPlace = Vec3.ZERO;

    NannyBedtime(NannyEntity nanny) {
        this.nanny = nanny;
    }

    boolean leading() {
        return step == Step.LEAD;
    }

    /** Сегодня ещё не укладывала и не ждёт «пять минуточек». */
    boolean wants() {
        return step == Step.IDLE && Config.NANNY_BEDTIME.get() && late() && doneNight != night() && level().getGameTime() >= askAt;
    }

    boolean raging() {
        return rage;
    }

    int guardRadius() {
        return rage ? RAGE_RADIUS : CALM_RADIUS;
    }

    @Nullable
    ServerPlayer player() {
        return player;
    }

    private ServerLevel level() {
        return (ServerLevel) nanny.level();
    }

    private long night() {
        return level().getDayTime() / 24000;
    }

    private boolean late() {
        return !level().isDay() && level().dimensionType().bedWorks();
    }

    void tick() {
        if (step == Step.IDLE) {
            if (nanny.tickCount % 40 == 0) {
                look();
            }
            return;
        }
        if (player == null || player.isRemoved() || !player.isAlive() || player.isSpectator() || player.level() != level() || !late()
                || nanny.distanceToSqr(player) > 40 * 40 || nanny.isAngryAt(player)) {
            finish(false);
            return;
        }
        if (player.isSleeping()) {
            finish(true);
            return;
        }
        switch (step) {
            case ASKED -> {
                if (!nanny.isTalkingWith(player)) {
                    pause(player); // закрыли окно, не ответив: спросит попозже
                }
            }
            case WAIT -> {
                if (level().getGameTime() >= askAt && nanny.isFree() && nanny.distanceToSqr(player) < 16 * 16 && !nanny.isBusy(player)) {
                    step = Step.ASKED;
                    nanny.invite(player, "bedtime_again");
                }
            }
            case LEAD -> lead();
            default -> { }
        }
    }

    private void look() {
        if (!Config.NANNY_BEDTIME.get() || !late() || nanny.isKeter() || doneNight == night() || level().getGameTime() < askAt || !nanny.isFree()) {
            return;
        }
        for (ServerPlayer near : level().getPlayers(p -> p.isAlive() && !p.isSpectator() && !p.isSleeping() && nanny.distanceToSqr(p) < 100)) {
            boolean taken = !level().getEntitiesOfClass(NannyEntity.class, nanny.getBoundingBox().inflate(48), n -> n != nanny && n.bedtime().player == near).isEmpty();
            if (!taken && nanny.isProtected(near) && !nanny.isBusy(near)) {
                player = near;
                step = Step.ASKED;
                nanny.invite(near, "bedtime");
                return;
            }
        }
    }

    /** «Ещё пять минуточек!» — это две настоящие минуты. */
    void pause(ServerPlayer who) {
        player = who;
        step = Step.WAIT;
        askAt = level().getGameTime() + FIVE_MINUTES;
    }

    void begin(ServerPlayer who) {
        player = who;
        step = Step.LEAD;
        ticks = stuck = refused = interruptions = 0;
        rage = false;
        bed = null;
        lastPlace = nanny.position();
        level().getEntitiesOfClass(NannyEntity.class, nanny.getBoundingBox().inflate(16), n -> n != nanny && n.isAlive() && n.isFree() && !n.isAngryAt(who))
                .stream().min(Comparator.comparingDouble(nanny::distanceToSqr)).ifPresent(sister -> {
                    sister.escort(who);
                    sister.sayRandom(who, "nanny_bed_two");
                });
    }

    /** Няня ушла домой посреди дела, прощаться некогда. */
    void drop() {
        if (leading()) {
            finish(false);
        }
    }

    private void finish(boolean slept) {
        if (slept) {
            if (step == Step.LEAD) {
                com.iamababymod.diaper.Milestones.award(player, "hand", "done");
            }
            doneNight = night();
        } else if (step == Step.LEAD) {
            askAt = level().getGameTime() + FIVE_MINUTES;
        }
        step = Step.IDLE;
        player = null;
        bed = null;
        rage = false;
        if (nanny.getAction() == Action.LEAD) {
            nanny.act(Action.NONE, 0);
        }
    }

    private void lead() {
        ticks++;
        if (bed == null || !free(level().getBlockState(bed))) {
            bed = findBed();
            if (bed == null) {
                bed = placeCrib();
                if (bed != null) {
                    nanny.sayRandom(player, "nanny_bed_crib");
                }
            }
            if (bed == null) {
                nanny.sayRandom(player, "nanny_bed_noplace");
                finish(false);
                return;
            }
        }
        nanny.act(Action.LEAD, 10);
        double apart = nanny.distanceTo(player);
        Vec3 goal = bed.getBottomCenter();
        if (player.position().distanceToSqr(goal) < 6.5) {
            nanny.getNavigation().stop();
            nanny.getLookControl().setLookAt(player, 30, 30);
            if (ticks % 20 == 0) {
                putToBed();
            }
            return;
        }
        if (apart > 3.5) { // отстал или убежал: возвращается и снова берёт за ручку
            nanny.getLookControl().setLookAt(player, 30, 30);
            if (ticks % 8 == 0) {
                nanny.getNavigation().moveTo(player, 0.95);
            }
        } else if (ticks % 8 == 0) {
            nanny.getNavigation().moveTo(goal.x, goal.y, goal.z, 0.6);
        }
        if (ticks % 2 == 0 && apart > 1.5 && apart < 7) {
            pull(apart);
        }
        if (ticks % 60 == 0) {
            stuck = lastPlace.distanceToSqr(nanny.position()) < 1 ? stuck + 1 : 0;
            lastPlace = nanny.position();
        }
        if (stuck >= 3 || ticks > GIVE_UP) { // дорогу перегородили: взмах, и оба уже у кроватки
            hop(goal);
        }
    }

    /** Игрок идёт следом, как на прогулке за ручку. */
    private void pull(double apart) {
        Vec3 way = nanny.position().subtract(player.position()).multiply(1, 0, 1);
        if (way.lengthSqr() < 0.01 || player.isPassenger()) {
            return;
        }
        way = way.normalize().scale(Math.min(0.3, 0.12 + (apart - 1.5) * 0.09));
        boolean step = player.onGround() && nanny.getY() > player.getY() + 0.4;
        player.setDeltaMovement(way.x, step ? 0.44 : Math.min(0, player.getDeltaMovement().y), way.z);
        player.hurtMarked = true;
    }

    private void hop(Vec3 goal) {
        stuck = 0;
        ticks = 1;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            for (int far = 1; far <= 2; far++) {
                BlockPos pos = bed.relative(side, far);
                if (!(level().getBlockState(pos).getBlock() instanceof BedBlock) && level().getBlockState(pos.below()).isFaceSturdy(level(), pos.below(), Direction.UP)
                        && level().noCollision(nanny, nanny.getType().getDimensions().makeBoundingBox(pos.getBottomCenter()))) {
                    Vec3 to = pos.getBottomCenter();
                    level().sendParticles(ParticleTypes.CHERRY_LEAVES, player.getX(), player.getY() + 1, player.getZ(), 30, 0.5, 0.8, 0.5, 0);
                    player.teleportTo(to.x, to.y, to.z);
                    nanny.moveTo(to.x, to.y, to.z, nanny.getYRot(), 0);
                    level().sendParticles(ParticleTypes.CHERRY_LEAVES, to.x, to.y + 1, to.z, 30, 0.5, 0.8, 0.5, 0);
                    return;
                }
            }
        }
        nanny.sayRandom(player, "nanny_bed_noplace");
        finish(false);
    }

    private void putToBed() {
        ServerPlayer who = player;
        if (who.startSleepInBed(bed).left().isPresent() && ++refused >= 10) { // рядом кто-то страшный или кровать занята
            nanny.sayRandom(who, "nanny_bed_fail");
            finish(false);
        }
    }

    // Монстры по дороге

    /** Возвращает true, если няня сама решила, что сказать перед боем. */
    boolean beforeFight() {
        if (!leading()) {
            return false;
        }
        rage = ++interruptions == 2;
        if (rage) {
            nanny.sayRandom(player, "nanny_bed_rage");
        }
        return true;
    }

    void afterFight() {
        if (player != null) {
            nanny.sayRandom(player, rage ? "nanny_bed_calm" : "nanny_bed_sorry");
        }
        rage = false;
        ticks = 1;
        nanny.act(Action.NONE, 0);
        nanny.feel(Mood.HAPPY, 60);
    }

    // Кровать

    private static boolean free(BlockState state) {
        return state.getBlock() instanceof BedBlock && state.getValue(BedBlock.PART) == BedPart.HEAD && !state.getValue(BedBlock.OCCUPIED);
    }

    @Nullable
    private BlockPos findBed() {
        List<BlockPos> beds = new ArrayList<>();
        BlockPos center = player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-BED_RADIUS, -6, -BED_RADIUS), center.offset(BED_RADIUS, 6, BED_RADIUS))) {
            if (level().isLoaded(pos) && pos.distSqr(center) <= BED_RADIUS * BED_RADIUS && free(level().getBlockState(pos))) {
                beds.add(pos.immutable());
            }
        }
        beds.sort(Comparator.comparingDouble(center::distSqr));
        for (BlockPos pos : beds.subList(0, Math.min(6, beds.size()))) {
            Path path = nanny.getNavigation().createPath(pos, 1);
            if (path != null && path.canReach()) {
                return pos;
            }
        }
        return null;
    }

    /** Колыбелька на ровном месте рядом; возвращает место подушки. */
    @Nullable
    private BlockPos placeCrib() {
        BlockPos center = player.blockPosition();
        BlockPos best = null;
        Direction to = Direction.NORTH;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-5, -1, -5), center.offset(5, 1, 5))) {
            if (best != null && center.distSqr(pos) >= center.distSqr(best) || center.distSqr(pos) < 3) {
                continue;
            }
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                if (fits(pos) && fits(pos.relative(facing)) && center.distSqr(pos.relative(facing)) >= 2) {
                    best = pos.immutable();
                    to = facing;
                }
            }
        }
        if (best == null) {
            return null;
        }
        CribBlock.Kind[] kinds = CribBlock.Kind.values();
        BlockState foot = MyMod.CRIBS.get(kinds[nanny.getRandom().nextInt(kinds.length)]).get().defaultBlockState().setValue(BedBlock.FACING, to);
        BlockPos head = best.relative(to);
        level().setBlock(best, foot, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        level().setBlock(head, foot.setValue(BedBlock.PART, BedPart.HEAD), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        level().sendParticles(ParticleTypes.CHERRY_LEAVES, head.getX() + 0.5, head.getY() + 0.8, head.getZ() + 0.5, 30, 0.7, 0.5, 0.7, 0);
        nanny.playSound(SoundEvents.WOOD_PLACE, 1, 1.2F);
        return head;
    }

    private boolean fits(BlockPos pos) {
        BlockState state = level().getBlockState(pos);
        return state.canBeReplaced() && state.getFluidState().isEmpty() && level().getBlockState(pos.above()).getCollisionShape(level(), pos.above()).isEmpty()
                && level().getBlockState(pos.below()).isFaceSturdy(level(), pos.below(), Direction.UP);
    }
}
