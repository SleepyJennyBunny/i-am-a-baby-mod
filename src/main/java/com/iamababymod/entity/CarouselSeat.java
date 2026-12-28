package com.iamababymod.entity;

import com.iamababymod.MyMod;
import com.iamababymod.block.CarouselBlock;
import com.iamababymod.block.NurseryBlock;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.Milestones;
import com.iamababymod.diaper.Phrases;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.DismountHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Один зверь карусели: сам невидимый, едет по кругу вместе с картинкой и возит седока. */
public class CarouselSeat extends Entity {
    public static final int COUNT = 4;
    /** Сколько блоков от столбика до седла и на какой высоте седло. */
    public static final float RADIUS = 1.12F, SADDLE = 0.86F;
    private static final EntityDataAccessor<BlockPos> HOME = SynchedEntityData.defineId(CarouselSeat.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Integer> SLOT = SynchedEntityData.defineId(CarouselSeat.class, EntityDataSerializers.INT);
    /** Сколько кругов нужно для достижения. */
    private static final int ROUNDS = 10;

    private float ridden, yawBefore = Float.NaN;
    private int rideTicks;

    public CarouselSeat(EntityType<? extends CarouselSeat> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public CarouselSeat(Level level, BlockPos home, int slot) {
        this(MyMod.CAROUSEL_SEAT.get(), level);
        entityData.set(HOME, home);
        entityData.set(SLOT, slot);
        setPos(place());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(HOME, BlockPos.ZERO).define(SLOT, 0);
    }

    public BlockPos home() {
        return entityData.get(HOME);
    }

    public int slot() {
        return entityData.get(SLOT) & 3;
    }

    /** Зверь то выше, то ниже; стоящая карусель не качает. */
    public static float bob(float angle, float rate, int slot) {
        return Mth.sin((angle * 2 + slot * 90) * Mth.DEG_TO_RAD) * 0.13F * Math.min(1, rate / 1.5F);
    }

    private NurseryBlock.Entity ring() {
        return level().getBlockEntity(home()) instanceof NurseryBlock.Entity ring && ring.getBlockState().getBlock() instanceof CarouselBlock ? ring : null;
    }

    private Vec3 place() {
        NurseryBlock.Entity ring = ring();
        float angle = ring == null ? 0 : ring.angle, up = ring == null ? 0 : bob(ring.angle, ring.rate, slot());
        return Vec3.atBottomCenterOf(home()).add(Vec3.directionFromRotation(0, angle + slot() * 90).scale(RADIUS)).add(0, 0.25 + up, 0);
    }

    @Override
    public void tick() {
        super.tick();
        NurseryBlock.Entity ring = ring();
        if (ring == null) {
            if (!level().isClientSide) {
                discard();
            }
            return;
        }
        setPos(place());
        setYRot(Mth.wrapDegrees(ring.angle + slot() * 90 + 90));
        if (getFirstPassenger() instanceof ServerPlayer rider) {
            ride(rider, ring);
        }
    }

    private void ride(ServerPlayer rider, NurseryBlock.Entity ring) {
        float before = ridden;
        ridden += ring.rate;
        if (++rideTicks == 100) {
            Story.set(rider, "carousel");
            for (NannyEntity nanny : level().getEntitiesOfClass(NannyEntity.class, getBoundingBox().inflate(10))) {
                nanny.play().cheer(rider, "nanny_carousel");
            }
        }
        if (before < ROUNDS * 360 && ridden >= ROUNDS * 360) {
            Milestones.award(rider, "carousel", "done");
            DiaperLogic.say(rider, Phrases.random("carousel_ten", rider.getRandom()));
        }
    }

    public boolean sit(ServerPlayer player) {
        if (isVehicle() || !player.startRiding(this)) {
            return false;
        }
        ridden = rideTicks = 0;
        NurseryBlock.Entity ring = ring();
        if (ring != null) {
            ring.speed = Math.max(1, ring.speed);
            ring.tune = Math.max(1, ring.tune);
            ring.idle = 0;
            ring.changed();
        }
        DiaperLogic.say(player, Phrases.random("carousel_start", player.getRandom()));
        return true;
    }

    /** Прыжок или правая кнопка седока. */
    void press(ServerPlayer player, boolean jump) {
        NurseryBlock.Entity ring = ring();
        if (ring != null) {
            CarouselBlock.press(player, ring, jump);
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || player.isPassenger() || player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer server && !sit(server)) {
            DiaperLogic.say(server, Phrases.random("seat_taken", server.getRandom()));
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected void positionRider(Entity rider, MoveFunction move) {
        if (!hasPassenger(rider)) {
            return;
        }
        move.accept(rider, getX(), getY() - 0.25 + SADDLE - 0.6, getZ());
        if (level().isClientSide) { // голова едет по кругу вместе со зверем
            float by = Float.isNaN(yawBefore) ? 0 : Mth.wrapDegrees(getYRot() - yawBefore);
            yawBefore = getYRot();
            rider.setYRot(rider.getYRot() + by);
            rider.setYHeadRot(rider.getYHeadRot() + by);
        }
        rider.setYBodyRot(getYRot());
    }

    @Override
    protected void addPassenger(Entity rider) {
        super.addPassenger(rider);
        yawBefore = Float.NaN;
        rider.setYRot(getYRot());
        rider.setYHeadRot(getYRot());
    }

    @Override
    protected void removePassenger(Entity rider) {
        super.removePassenger(rider);
        NurseryBlock.Entity ring = level().isClientSide ? null : ring();
        if (ring != null && ring.speed == com.iamababymod.block.RockerBlock.SPEEDS && rider instanceof ServerPlayer player && player.isAlive()) {
            player.addEffect(new MobEffectInstance(MyMod.GIGGLES, 300)); // голова кружится, смешно
        }
    }

    @Override
    public void onPassengerTurned(Entity rider) {
        rider.setYBodyRot(getYRot());
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity rider) {
        Vec3 middle = Vec3.atBottomCenterOf(home()), out = position().subtract(middle).multiply(1, 0, 1).normalize();
        for (int turn = 0; turn < 8; turn++) {
            BlockPos to = BlockPos.containing(middle.add(out.yRot(turn * Mth.HALF_PI / 2).scale(2.3)));
            for (int dy : new int[] {0, 1, -1}) {
                Vec3 spot = DismountHelper.findSafeDismountLocation(rider.getType(), level(), to.above(dy), false);
                if (spot != null) {
                    return spot;
                }
            }
        }
        return position().add(0, 0.6, 0);
    }

    /** Место на круге считаем сами, подсказки сервера не нужны. */
    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {}

    @Override
    public boolean isPickable() {
        return !isRemoved() && !isVehicle();
    }

    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        return true;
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
