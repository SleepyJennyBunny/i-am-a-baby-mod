package com.iamababymod.entity;

import com.iamababymod.MyMod;
import com.iamababymod.block.JumperBlock;
import com.iamababymod.block.NurseryBlock;
import com.iamababymod.block.RockerBlock;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.Milestones;
import com.iamababymod.diaper.Phrases;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Невидимое сиденье прыгунков, стульчика и качалки. В прыгунках считает прыжки в такт. */
public class SeatEntity extends Entity {
    private static final EntityDataAccessor<Float> POWER = SynchedEntityData.defineId(SeatEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> BEAT = SynchedEntityData.defineId(SeatEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COMBO = SynchedEntityData.defineId(SeatEntity.class, EntityDataSerializers.INT);
    /** Сами по себе прыгунки чуть качаются; выше блока не взлететь. */
    private static final float IDLE = 0.12F, STEP = 0.11F, HIGHEST = 1;
    /** За сколько тиков до касания и сколько после пробел ещё считается «в такт». */
    private static final int EARLY = 6, LATE = 3;
    private static final String BEST = "mymod_jumper_best";
    /** Где глаза лежащего в качалке: насколько позади середины блока и на какой высоте. */
    public static final double LYING_BACK = 0.51, LYING_EYES = 1.55;
    private static final int COZY = 200, LULLED = 1200;
    /** Качели: длина одного «туда-обратно», размах в радианах, высота перекладины и длина верёвочек. */
    private static final int SWING = 40;
    public static final float WIDE = 0.95F, BAR = 1.9F, ROPE = 1.42F;
    /** Горка: сколько сидим наверху и сколько едем. */
    private static final int TOP = 14, DOWN = 16;

    private int phase, seenBeat, rocked;
    private float roof = HIGHEST;
    private boolean armed, tooSoon, praised;

    public SeatEntity(EntityType<? extends SeatEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** Сколько места над головой для прыжков, в блоках (0 — не поместиться). */
    public static float headroom(Level level, BlockPos pos) {
        AABB body = new AABB(pos.getX() + 0.2, pos.getY() + 1, pos.getZ() + 0.2, pos.getX() + 0.8, pos.getY() + 1.95, pos.getZ() + 0.8);
        if (!level.noCollision(body)) {
            return 0;
        }
        float free = 0.1F;
        while (free < HIGHEST && level.noCollision(body.move(0, free + 0.1, 0))) {
            free += 0.1F;
        }
        return Math.min(free, HIGHEST);
    }

    public static boolean sit(ServerPlayer player, BlockPos pos, BlockState state) {
        if (!player.level().getEntitiesOfClass(SeatEntity.class, new AABB(pos)).isEmpty()) {
            DiaperLogic.say(player, Phrases.random("seat_taken", player.getRandom()));
            return false;
        }
        SeatEntity seat = new SeatEntity(MyMod.SEAT.get(), player.level());
        seat.setPos(Vec3.atBottomCenterOf(pos));
        seat.setYRot(state.getValue(NurseryBlock.FACING).toYRot());
        seat.roof = headroom(player.level(), pos);
        player.level().addFreshEntity(seat);
        if (!player.startRiding(seat, true)) {
            seat.discard();
            return false;
        }
        return true;
    }

    public BlockPos home() {
        return blockPosition();
    }

    public boolean jumping() {
        return level().getBlockState(home()).getBlock() instanceof JumperBlock;
    }

    public boolean rocking() {
        return level().getBlockState(home()).getBlock() instanceof RockerBlock;
    }

    public boolean swinging() {
        return level().getBlockState(home()).getBlock() instanceof com.iamababymod.block.SwingBlock;
    }

    public boolean sliding() {
        return level().getBlockState(home()).getBlock() instanceof com.iamababymod.block.SlideBlock;
    }

    /** Где жмут пробел в такт. */
    public boolean bouncy() {
        return jumping() || swinging();
    }

    /** Наклон качелей: минус — назад, плюс — вперёд. */
    public float swingAngle(float partial) {
        return -Mth.cos((phase + partial) / length() * Mth.TWO_PI) * WIDE * entityData.get(POWER);
    }

    /** Качели только что вернулись: самое время подтолкнуть. */
    boolean justLanded() {
        return phase <= LATE && entityData.get(BEAT) > 0;
    }

    /** Толкает няня: засчитывается как удачный пробел. */
    public void push() {
        if (!armed && !praised) {
            tooSoon = false;
            hop();
        }
    }

    public int combo() {
        return entityData.get(COMBO);
    }

    /** Сколько тиков длится один прыжок. */
    public int length() {
        return swinging() ? SWING : 9 + (int) (13 * Mth.sqrt(entityData.get(POWER)));
    }

    public float height() {
        float x = Math.min(1, (float) phase / length());
        return jumping() ? entityData.get(POWER) * 4 * x * (1 - x) : 0;
    }

    /** Пора ли жать пробел: по этому признаку светится подсказка. */
    public boolean ready() {
        return length() - phase <= EARLY;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (seenBeat != entityData.get(BEAT)) {
                seenBeat = entityData.get(BEAT);
                phase = 0;
            } else {
                phase++;
            }
            if (level().getBlockEntity(home()) instanceof NurseryBlock.Entity block) {
                block.heightOld = block.height;
                block.height = swinging() ? swingAngle(0) : height();
                block.spinOld = block.spin;
                block.spin += combo() * 1.5F;
                block.lying = rocking() && isVehicle();
            }
            if (rocking() && getFirstPassenger() instanceof Player player) {
                player.walkAnimation.setSpeed(0); // лежит спокойно, ножками не перебирает
            }
            if (jumping() && getFirstPassenger() instanceof Player player) {
                player.walkAnimation.update(phase < 8 ? 0.9F : 0.35F, 0.5F); // ножки болтаются
            }
            return;
        }
        if (!(level().getBlockState(home()).getBlock() instanceof NurseryBlock) && !rocking() || !isVehicle()) {
            discard();
            return;
        }
        if (bouncy() && ++phase >= length()) {
            land();
        }
        if (sliding()) {
            slide();
        }
        if (rocking() && getFirstPassenger() instanceof ServerPlayer player && level().getBlockEntity(home()) instanceof NurseryBlock.Entity block && block.speed > 0) {
            lull(player, ++rocked);
            if (rocked >= 600 && rocked % 40 == 0) {
                com.iamababymod.diaper.DreamLand.singAt(player);
            }
        }
    }

    /** Качает и убаюкивает: понемногу лечит, а через минуту будто выспался, и фантомы не прилетят. */
    public void lull(ServerPlayer player, int ticks) {
        if (ticks % COZY != 0) {
            return;
        }
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 110, com.iamababymod.diaper.SwaddleLogic.wrapped(player) ? 1 : 0, true, false, true));
        if (ticks == COZY) {
            DiaperLogic.say(player, Phrases.random("rocker_cozy", player.getRandom()));
            Story.set(player, "rocker");
            Milestones.award(player, "rocker", "done");
            if (level().getBlockState(home()).getBlock() instanceof RockerBlock rocker) {
                Milestones.award(player, "rockers", rocker.kind().key());
            }
        }
        if (ticks == LULLED) {
            DiaperLogic.say(player, Phrases.random("rocker_lulled", player.getRandom()));
        }
        if (ticks >= LULLED) {
            player.resetStat(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.TIME_SINCE_REST));
        }
    }

    @Override
    public void onClientRemoval() {
        if (level().getBlockEntity(home()) instanceof NurseryBlock.Entity block) {
            block.height = block.heightOld = 0;
            block.lying = false;
        }
        super.onClientRemoval();
    }

    /** Нажат пробел. */
    public void hop() {
        if (armed || !bouncy()) {
            return;
        }
        if (length() - phase <= EARLY) {
            armed = !tooSoon;
        } else if (phase <= LATE && !praised && entityData.get(BEAT) > 0) {
            praised = true;
            score();
        } else {
            tooSoon = true; // барабанить по пробелу бесполезно
        }
    }

    private void land() {
        phase = 0;
        boolean good = armed;
        if (!praised && !good) { // прошлый прыжок пропущен
            entityData.set(COMBO, 0);
            entityData.set(POWER, Math.max(IDLE, entityData.get(POWER) * 0.7F));
        }
        armed = tooSoon = false;
        praised = good;
        if (good) {
            score();
        }
        entityData.set(BEAT, entityData.get(BEAT) + 1);
        float power = entityData.get(POWER);
        if (swinging()) {
            level().playSound(null, home(), net.minecraft.sounds.SoundEvents.CHAIN_STEP, net.minecraft.sounds.SoundSource.BLOCKS, 0.25F, 0.7F);
            if (power > 0.35F && random.nextInt(power > 0.8F ? 2 : 4) == 0) { // чем выше, тем громче
                level().playSound(null, home(), MyMod.SOUND_WEE.get(), net.minecraft.sounds.SoundSource.PLAYERS, power * power, 0.95F + power * 0.15F);
            }
            return;
        }
        level().playSound(null, home(), MyMod.SOUND_BOING.get(), net.minecraft.sounds.SoundSource.BLOCKS, 0.25F + power * 0.4F, 0.8F + Math.min(combo(), 16) * 0.05F);
    }

    private void score() {
        int combo = combo() + 1;
        entityData.set(COMBO, combo);
        entityData.set(POWER, Math.min(roof, entityData.get(POWER) + STEP));
        if (!(getFirstPassenger() instanceof ServerPlayer player)) {
            return;
        }
        player.serverLevel().sendParticles(ParticleTypes.NOTE, getX(), getY() + 1.4, getZ(), 2, 0.6, 0.2, 0.6, 1);
        if (swinging()) {
            Story.set(player, "swing");
            if (combo == 12) {
                DiaperLogic.say(player, Phrases.random("swing_sky", player.getRandom()));
                Milestones.award(player, "swing", "done");
                Story.set(player, "swing_sky");
                player.serverLevel().sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 1.5, getZ(), 20, 0.7, 0.6, 0.7, 0);
            }
            return;
        }
        CompoundTag data = player.getPersistentData();
        data.putInt(BEST, Math.max(combo, data.getInt(BEST)));
        Story.set(player, "jumper");
        if (combo == 10) {
            DiaperLogic.say(player, Phrases.random("jumper_ten", player.getRandom()));
            player.addEffect(new MobEffectInstance(MyMod.ZOOMIES, DiaperLogic.MINUTE));
            player.addEffect(new MobEffectInstance(MobEffects.JUMP, DiaperLogic.MINUTE));
            player.serverLevel().sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 1.5, getZ(), 20, 0.7, 0.6, 0.7, 0);
            for (NannyEntity nanny : player.level().getEntitiesOfClass(NannyEntity.class, getBoundingBox().inflate(12))) {
                nanny.feel(NannyEntity.Mood.HAPPY, 60);
            }
        } else if (combo == 25) {
            DiaperLogic.say(player, Phrases.random("jumper_star", player.getRandom()));
            Milestones.award(player, "jumper", "done");
            Story.set(player, "jumper_star");
        }
    }

    /** Горка: посидели наверху, вжух, и внизу. */
    private void slide() {
        phase++;
        if (!(getFirstPassenger() instanceof ServerPlayer player)) {
            return;
        }
        if (phase == TOP) {
            level().playSound(null, home(), MyMod.SOUND_WEE.get(), net.minecraft.sounds.SoundSource.PLAYERS, 0.7F, 1.1F);
        }
        if (phase >= TOP + DOWN + 2) {
            Vec3 end = position().add(Vec3.directionFromRotation(0, getYRot()).scale(1.75));
            player.stopRiding();
            player.teleportTo(end.x, end.y + 0.05, end.z);
            player.fallDistance = 0;
            DiaperLogic.play(player, MyMod.SOUND_BOING.get(), 0.4F, 1);
            DiaperLogic.say(player, Phrases.random("slide_down", player.getRandom()));
            Story.set(player, "slide");
            Milestones.award(player, "slide", "done");
            discard();
        }
    }

    // ---- Посадка ----

    /** Где ступни сидящего относительно блока. */
    private Vec3 feet() {
        Vec3 front = Vec3.directionFromRotation(0, getYRot());
        if (rocking()) { // глаза там, где подголовник; саму позу рисует client/RockerRenderer
            float angle = level().getBlockEntity(home()) instanceof NurseryBlock.Entity block ? block.angle * Mth.DEG_TO_RAD : 0;
            double up = LYING_EYES - RockerBlock.PIVOT, eyes = getFirstPassenger() == null ? 1.62 : getFirstPassenger().getEyeHeight();
            return front.scale(-LYING_BACK).add(front.z * Mth.sin(angle) * up, RockerBlock.PIVOT + Mth.cos(angle) * up - eyes, -front.x * Mth.sin(angle) * up);
        }
        if (swinging()) {
            float angle = swingAngle(0);
            return front.scale(Mth.sin(angle) * ROPE).add(0, BAR - Mth.cos(angle) * ROPE - 0.6, 0);
        }
        if (sliding()) { // наверху, потом под сорок пять градусов вниз и чуть-чуть по ровному
            float t = Mth.clamp((phase - TOP) / (float) DOWN, 0, 1);
            t *= t;
            return front.scale(-0.15 + 1.45 * t).add(0, Math.max(0.78 - 1.35 * t, -0.35), 0);
        }
        return jumping() ? new Vec3(0, 0.06 + height(), 0) : front.scale(-0.1).add(0, 0.14, 0);
    }

    @Override
    protected void positionRider(Entity rider, MoveFunction move) {
        if (hasPassenger(rider)) {
            Vec3 at = position().add(feet());
            move.accept(rider, at.x, at.y, at.z);
            turn(rider);
        }
    }

    @Override
    protected void addPassenger(Entity rider) {
        super.addPassenger(rider);
        rider.setYRot(getYRot());
        rider.setYHeadRot(getYRot());
    }

    @Override
    public void onPassengerTurned(Entity rider) {
        turn(rider);
    }

    /** Туловище смотрит вперёд, головой вертеть можно. */
    private void turn(Entity rider) {
        rider.setYBodyRot(getYRot());
        float off = Mth.wrapDegrees(rider.getYRot() - getYRot()), limit = rocking() ? 75 : 105, kept = Mth.clamp(off, -limit, limit);
        rider.yRotO += kept - off;
        rider.setYRot(rider.getYRot() + kept - off);
        rider.setYHeadRot(rider.getYRot());
    }

    @Override
    public boolean shouldRiderSit() {
        return !jumping() && !rocking();
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity rider) {
        Direction front = Direction.fromYRot(getYRot());
        for (Direction d : new Direction[] {front, front.getClockWise(), front.getCounterClockWise(), front.getOpposite()}) {
            for (int dy = 0; dy >= -1; dy--) {
                Vec3 spot = DismountHelper.findSafeDismountLocation(rider.getType(), level(), home().relative(d).above(dy), false);
                if (spot != null) {
                    return spot;
                }
            }
        }
        return Vec3.atBottomCenterOf(home().above());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(POWER, IDLE).define(BEAT, 0).define(COMBO, 0);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    /** Клиент -> сервер: пробел (jump) или правая кнопка. В прыгунках прыжок, за столиком «ам», в качалке мелодия и скорость. */
    public record Hop(boolean jump) implements CustomPacketPayload {
        public static final Type<Hop> TYPE = new Type<>(MyMod.id("hop"));
        public static final StreamCodec<ByteBuf, Hop> STREAM_CODEC = net.minecraft.network.codec.ByteBufCodecs.BOOL.map(Hop::new, Hop::jump);

        public void handle(IPayloadContext context) {
            if (context.player() instanceof ServerPlayer rider && rider.getVehicle() instanceof StrollerEntity stroller) {
                stroller.press(rider, jump);
            } else if (context.player() instanceof ServerPlayer rider && rider.getVehicle() instanceof CarouselSeat animal) {
                animal.press(rider, jump);
            } else if (context.player().getVehicle() instanceof SeatEntity seat) {
                if (seat.bouncy()) {
                    seat.hop();
                } else if (seat.rocking()) {
                    if (context.player() instanceof ServerPlayer player && player.level().getBlockEntity(seat.home()) instanceof NurseryBlock.Entity block) {
                        RockerBlock.press(player, block, jump);
                    }
                } else if (!jump && !seat.sliding() && context.player() instanceof ServerPlayer player && player.level().getBlockEntity(seat.home()) instanceof NurseryBlock.Entity chair) {
                    com.iamababymod.block.HighChairBlock.act(player, chair);
                }
            }
        }

        @Override
        public Type<Hop> type() {
            return TYPE;
        }
    }
}
