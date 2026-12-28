package com.iamababymod.entity;

import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.DreamBuilder;
import com.iamababymod.diaper.Milestones;
import com.iamababymod.diaper.Phrases;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Облачный кит: пустой плывёт к острову, где ты сейчас, а с седоком катает от острова к острову и поёт. */
public class DreamWhale extends Entity {
    /** Высота спины и длина посадки: первый сидит спереди. */
    public static final double BACK = 2.6;
    private static final int SEATS = 4, WAIT = 70, BEAT = 9;
    private static final double SPEED = 0.36;
    private static final EntityDataAccessor<Boolean> SINGS = SynchedEntityData.defineId(DreamWhale.class, EntityDataSerializers.BOOLEAN);
    /** Песенка: полутоны от соль, -1 — вдох. */
    private static final int[] SONG = {5, -1, 9, 12, -1, 9, 14, -1, 12, -1, -1, -1, 5, -1, 9, 10, -1, 9, 7, -1, 5, -1, -1, -1, 2, -1, 5, 9, -1, 7, 5, -1, 0, -1, 5, -1, -1, -1, -1, -1};

    private final List<BlockPos> docks = new ArrayList<>(), islands = new ArrayList<>();
    private final List<DreamBuilder.Island> kinds = new ArrayList<>();
    private int at, to, direction = 1, waiting, beat;
    private double way;
    private boolean moving;

    private int lerpSteps;
    private double lerpX, lerpY, lerpZ, lerpYaw;

    public DreamWhale(EntityType<? extends DreamWhale> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        setInvulnerable(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SINGS, false);
    }

    public boolean sings() {
        return entityData.get(SINGS);
    }

    /** Причалы: с восточной стороны каждого острова, спина вровень с краем. */
    public void route(DreamBuilder.Dream dream) {
        for (int i = 0; i < dream.stops().size(); i++) {
            islands.add(dream.stops().get(i));
            kinds.add(dream.kinds().get(i));
            docks.add(dream.stops().get(i).offset(dream.kinds().get(i).radius() + 3, -1, 0));
        }
        Vec3 first = docks.getFirst().getBottomCenter();
        moveTo(first.x, first.y, first.z, 0, 0);
    }

    /** Ждать сразу у острова, где стоит игрок. */
    public void waitNear(Player player) {
        at = to = near(player);
        Vec3 dock = docks.get(at).getBottomCenter();
        moveTo(dock.x, dock.y, dock.z, 0, 0);
    }

    public int stop() {
        return at;
    }

    public boolean moving() {
        return moving;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (lerpSteps > 0) {
                float part = 1F / lerpSteps--;
                setPos(Mth.lerp(part, getX(), lerpX), Mth.lerp(part, getY(), lerpY), Mth.lerp(part, getZ(), lerpZ));
                setYRot(getYRot() + part * Mth.wrapDegrees((float) lerpYaw - getYRot()));
            }
            return;
        }
        if (docks.isEmpty()) {
            if (tickCount > 40) {
                discard(); // остался от прошлого сна
            }
            return;
        }
        boolean ridden = getPassengers().stream().anyMatch(e -> e instanceof Player);
        if (moving) {
            swim();
        } else {
            Vec3 dock = docks.get(at).getBottomCenter();
            setPos(dock.x, dock.y + Math.sin(tickCount * 0.06) * 0.12, dock.z);
            waiting++;
            if (ridden && waiting > WAIT) {
                direction = at + direction < 0 || at + direction >= docks.size() ? -direction : direction;
                go(at + direction);
            } else if (!ridden && tickCount % 20 == 0 && waiting > 40) {
                Player player = level().getNearestPlayer(this, 200);
                int want = player == null ? at : near(player);
                if (want != at) {
                    go(want);
                }
            }
        }
        if (!isVehicle()) {
            board();
        }
        sing(ridden);
    }

    private int near(Player player) {
        int best = at;
        for (int i = 0; i < islands.size(); i++) {
            if (islands.get(i).distSqr(player.blockPosition()) < islands.get(best).distSqr(player.blockPosition())) {
                best = i;
            }
        }
        return best;
    }

    private void go(int stop) {
        to = stop;
        way = 0;
        moving = true;
    }

    /** От причала к причалу по дуге, мягко трогаясь и мягко причаливая. */
    private void swim() {
        Vec3 a = docks.get(at).getBottomCenter(), b = docks.get(to).getBottomCenter();
        double length = Math.max(1, a.distanceTo(b));
        way = Math.min(1, way + SPEED / length * (0.25 + 0.95 * Math.sin(Math.PI * Mth.clamp(way, 0.02, 0.98))));
        Vec3 now = a.lerp(b, way).add(0, Math.sin(Math.PI * way) * 5, 0);
        float yaw = (float) Math.toDegrees(Math.atan2(-(b.x - a.x), b.z - a.z));
        setYRot(getYRot() + Mth.clamp(Mth.wrapDegrees(yaw - getYRot()), -3, 3));
        setPos(now);
        if (tickCount % 3 == 0) {
            ((ServerLevel) level()).sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.8, getZ(), 2, 1.2, 0.3, 1.2, 0.01);
        }
        if (way >= 1) {
            at = to;
            waiting = 0;
            moving = false;
            for (Entity rider : getPassengers()) {
                if (rider instanceof ServerPlayer player) {
                    player.displayClientMessage(Component.translatable("message.iamababymod.whale_stop", Component.translatable("island.iamababymod." + kinds.get(at).name().toLowerCase(java.util.Locale.ROOT))), true);
                }
            }
        }
    }

    /** Прыгнул на спину — поехали. */
    private void board() {
        AABB box = getBoundingBox();
        AABB back = new AABB(box.minX, box.maxY - 0.4, box.minZ, box.maxX, box.maxY + 0.8, box.maxZ);
        for (ServerPlayer player : level().getEntitiesOfClass(ServerPlayer.class, back, p -> !p.isPassenger() && !p.isShiftKeyDown() && p.getDeltaMovement().y <= 0 && !p.onGround())) {
            sit(player);
        }
    }

    private void sit(ServerPlayer player) {
        if (!player.startRiding(this)) {
            return;
        }
        waiting = Math.max(0, WAIT - 40);
        Story.set(player, "dream_whale");
        Milestones.award(player, "dream_whale", "done");
        DiaperLogic.say(player, Phrases.random("whale_ride", random));
    }

    private void sing(boolean ridden) {
        entityData.set(SINGS, ridden);
        if (tickCount % BEAT != 0 || !ridden && tickCount % 900 > 24 * BEAT) {
            return;
        }
        int note = SONG[beat++ % SONG.length];
        if (note < 0) {
            return;
        }
        float volume = ridden ? 0.7F : 0.35F, pitch = (float) Math.pow(2, (note - 12) / 12.0);
        level().playSound(null, getX(), getY() + 2, getZ(), SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.NEUTRAL, volume, pitch);
        level().playSound(null, getX(), getY() + 2, getZ(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, volume * 0.35F, pitch);
        ((ServerLevel) level()).sendParticles(ParticleTypes.NOTE, getX(), getY() + 3.2, getZ(), 0, note / 24.0, 0, 0, 1);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYaw = yaw;
        lerpSteps = 3;
    }

    // ---- Седоки ----

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player.isShiftKeyDown() || player.isPassenger()) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer who) {
            sit(who);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected boolean canAddPassenger(Entity rider) {
        return getPassengers().size() < SEATS;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity rider, EntityDimensions size, float scale) {
        int place = Math.max(0, getPassengers().indexOf(rider));
        return new Vec3(0, BACK, 1.0 - place * 0.85).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    /** Сходят на ближайший остров, даже если прыгнули посреди пути. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity rider) {
        if (islands.isEmpty()) {
            return super.getDismountLocationForPassenger(rider);
        }
        int stop = moving && way > 0.5 ? to : at;
        BlockPos island = islands.get(stop);
        for (int out = kinds.get(stop).radius() - 1; out >= 0; out--) {
            for (int up = 1; up <= 7; up++) {
                BlockPos foot = island.offset(out, up, 0);
                if (level().getBlockState(foot.below()).isCollisionShapeFullBlock(level(), foot.below())
                        && level().noCollision(rider, rider.getDimensions(rider.getPose()).makeBoundingBox(foot.getBottomCenter()))) {
                    return foot.getBottomCenter();
                }
            }
        }
        return island.above().getBottomCenter();
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
