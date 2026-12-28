package com.iamababymod.entity;

import com.iamababymod.MyMod;
import com.iamababymod.block.Look;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.Milestones;
import com.iamababymod.diaper.Phrases;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Санки: с горки разгоняются сами, по ровному снегу их отталкивают ножкой или везёт за верёвочку няня. */
public class SledEntity extends Entity {
    private static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(SledEntity.class, EntityDataSerializers.INT);
    /** Номер няни, которая тянет за верёвочку; -1 — никто. */
    private static final EntityDataAccessor<Integer> TOW = SynchedEntityData.defineId(SledEntity.class, EntityDataSerializers.INT);
    /** Длина верёвочки. */
    public static final double ROPE = 2.3;
    private static final double FASTEST = 0.95, PUSH = 0.22;
    /** С горки какой высоты уже положено достижение. */
    private static final double HILL = 8;

    private double speed, descent;
    private int still;
    private long shouted = -1000;
    private boolean cheered;

    private int lerpSteps;
    private double lerpX, lerpY, lerpZ, lerpYaw;
    private float yawBefore = Float.NaN;

    public SledEntity(EntityType<? extends SledEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LOOK, 0).define(TOW, -1);
    }

    public Look look() {
        return Look.values()[Math.floorMod(entityData.get(LOOK), Look.values().length)];
    }

    public void setLook(Look look) {
        entityData.set(LOOK, look.ordinal());
    }

    @Nullable
    public Entity puller() {
        return entityData.get(TOW) < 0 ? null : level().getEntity(entityData.get(TOW));
    }

    void setPuller(@Nullable Entity who) {
        entityData.set(TOW, who == null ? -1 : who.getId());
    }

    @Nullable
    public ServerPlayer rider() {
        return getFirstPassenger() instanceof ServerPlayer player ? player : null;
    }

    public double speed() {
        return speed;
    }

    /** Сколько тиков санки стоят, а седок ждёт. */
    int still() {
        return still;
    }

    /** Снег или лёд под полозьями. */
    public boolean slick() {
        for (BlockPos pos : new BlockPos[] {blockPosition(), BlockPos.containing(getX(), getY() - 0.1, getZ())}) {
            BlockState state = level().getBlockState(pos);
            if (state.is(BlockTags.SNOW) || state.is(BlockTags.ICE)) {
                return true;
            }
        }
        return false;
    }

    // ---- Движение ----

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            clientTick();
            return;
        }
        ServerPlayer rider = rider();
        if (puller() == null || rider == null) {
            setPuller(null);
        }
        if (rider != null && puller() == null) {
            setYRot(Mth.approachDegrees(getYRot(), rider.getYRot(), speed > 0.4 ? 4 : 7));
        }
        slide(rider == null || puller() != null ? 0 : rider.zza);
    }

    /** Один тик: push больше нуля — отталкивается, меньше — тормозит пяточками. */
    public void slide(float push) {
        boolean slick = slick();
        if (onGround()) {
            speed *= slick ? 0.988 : 0.82;
            if (push > 0 && speed < PUSH) {
                speed += slick ? 0.02 : 0.012;
            } else if (push < 0) {
                speed *= 0.85;
            }
        }
        double fall = onGround() ? -0.08 : isInWater() ? -0.02 : Math.max(-1.5, getDeltaMovement().y - 0.08), y = getY();
        setDeltaMovement(0, fall, 0);
        move(MoverType.SELF, Vec3.directionFromRotation(0, getYRot()).scale(speed).add(0, fall, 0));
        double down = y - getY();
        if (down > 0 && speed > 0.04) {
            speed = Math.min(FASTEST, speed + down * 0.17); // горка сама разгоняет
            descent += down;
        } else if (down < 0) {
            speed = Math.max(0, speed + down * 0.22);
        }
        if (horizontalCollision) {
            speed *= 0.3;
        }
        if (onGround()) {
            setDeltaMovement(Vec3.ZERO);
        }
        if (speed < 0.03) {
            speed = push > 0 ? speed : 0;
            descent = 0;
            cheered = false;
            still++;
        } else {
            still = 0;
            if (level() instanceof ServerLevel server) {
                ride(server, slick);
            }
        }
    }

    private void ride(ServerLevel level, boolean slick) {
        if (slick && onGround() && speed > 0.15) {
            level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.1, getZ(), 2, 0.4, 0.05, 0.4, speed * 0.15);
            if (tickCount % 6 == 0) {
                level.playSound(null, blockPosition(), SoundEvents.SNOW_STEP, SoundSource.NEUTRAL, (float) speed * 0.6F, 0.7F + (float) speed * 0.5F);
            }
        }
        ServerPlayer rider = rider();
        if (rider == null) {
            return;
        }
        if (speed > 0.45 && level.getGameTime() - shouted > 80) {
            shouted = level.getGameTime();
            level.playSound(null, blockPosition(), MyMod.SOUND_WEE.get(), SoundSource.PLAYERS, 0.8F, 1 + (float) speed * 0.15F);
        }
        if (descent >= 3) {
            Story.set(rider, "sled");
        }
        if (descent >= HILL && !cheered) {
            cheered = true;
            Milestones.award(rider, "sled", "done");
            DiaperLogic.say(rider, Phrases.random("sled_hill", rider.getRandom()));
            for (NannyEntity nanny : level.getEntitiesOfClass(NannyEntity.class, getBoundingBox().inflate(16))) {
                nanny.play().cheer(rider, "nanny_sled_hill");
            }
        }
    }

    /** Няня идёт впереди, санки едут за верёвочкой. */
    void towed(Vec3 hand) {
        Vec3 way = hand.subtract(position()).multiply(1, 0, 1);
        double far = way.length();
        if (far > 0.5) {
            setYRot(Mth.approachDegrees(getYRot(), (float) Math.toDegrees(Math.atan2(-way.x, way.z)), 8));
        }
        speed = Mth.clamp((far - ROPE) * 0.35, 0, 0.3);
    }

    @Override
    public float maxUpStep() {
        return 1.05F;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYaw = yaw;
        lerpSteps = 4;
    }

    private void clientTick() {
        if (lerpSteps > 0) {
            float part = 1F / lerpSteps--;
            setPos(Mth.lerp(part, getX(), lerpX), Mth.lerp(part, getY(), lerpY), Mth.lerp(part, getZ(), lerpZ));
            setYRot(getYRot() + part * Mth.wrapDegrees((float) lerpYaw - getYRot()));
        }
    }

    // ---- Седок ----

    @Override
    protected void positionRider(Entity rider, MoveFunction move) {
        if (!hasPassenger(rider)) {
            return;
        }
        Vec3 at = position().subtract(Vec3.directionFromRotation(0, getYRot()).scale(0.25));
        move.accept(rider, at.x, at.y - 0.13, at.z);
        rider.fallDistance = 0;
        if (level().isClientSide && puller() != null) { // везут, и головой крутить не надо
            float by = Float.isNaN(yawBefore) ? 0 : Mth.wrapDegrees(getYRot() - yawBefore);
            rider.setYRot(rider.getYRot() + by);
            rider.setYHeadRot(rider.getYHeadRot() + by);
        }
        yawBefore = getYRot();
        rider.setYBodyRot(getYRot());
    }

    @Override
    protected void addPassenger(Entity rider) {
        super.addPassenger(rider);
        yawBefore = Float.NaN;
        still = 0;
        rider.setYRot(getYRot());
        rider.setYHeadRot(getYRot());
    }

    @Override
    public void onPassengerTurned(Entity rider) {
        rider.setYBodyRot(getYRot());
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity rider) {
        for (int side : new int[] {90, -90, 180, 0}) {
            BlockPos to = BlockPos.containing(position().add(Vec3.directionFromRotation(0, getYRot() + side).scale(1.1)));
            for (int dy : new int[] {0, 1, -1}) {
                Vec3 spot = DismountHelper.findSafeDismountLocation(rider.getType(), level(), to.above(dy), false);
                if (spot != null) {
                    return spot;
                }
            }
        }
        return position().add(0, 0.5, 0);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hasPassenger(player)) {
            return InteractionResult.PASS;
        }
        Look paint = stack.getItem() instanceof DyeItem dye ? Look.of(dye.getDyeColor()) : null;
        if (paint != null && paint != look()) {
            if (!level().isClientSide) {
                setLook(paint);
                stack.consume(1, player);
                playSound(SoundEvents.DYE_USE, 1, 1);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer who) {
            if (isVehicle()) {
                DiaperLogic.say(who, Phrases.random("seat_taken", who.getRandom()));
            } else if (who.startRiding(this)) {
                DiaperLogic.say(who, Phrases.random(slick() ? "sled_sit" : "sled_grass", who.getRandom()));
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved() || isVehicle() || !(source.getEntity() instanceof Player player)) {
            return false;
        }
        if (!player.getAbilities().instabuild) {
            spawnAtLocation(getPickResult());
        }
        playSound(SoundEvents.WOOD_BREAK, 1, 1.2F);
        discard();
        return true;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(MyMod.SLED_ITEMS.get(look()).get());
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(LOOK, tag.getInt("Look"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Look", entityData.get(LOOK));
    }
}
