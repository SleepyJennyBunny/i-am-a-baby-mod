package com.iamababymod.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Тот, кто приходит в бой со света: серафим с мечом или длань с небес. Куда двигаться, решают NannyCombo и NannySeal; сам он только исчезает, если о нём забыли. */
public class HeavenEntity extends Entity {
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(HeavenEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> SWING = SynchedEntityData.defineId(HeavenEntity.class, EntityDataSerializers.BOOLEAN);
    private int lerpSteps, forgotten, swungAt = -1;
    private Vec3 lerpTo = Vec3.ZERO;
    private float lerpYaw;

    public HeavenEntity(EntityType<? extends HeavenEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
        setNoGravity(true);
        setInvulnerable(true);
    }

    static HeavenEntity call(EntityType<HeavenEntity> type, Level level, Vec3 at, Vec3 lookAt, float size) {
        HeavenEntity guest = new HeavenEntity(type, level);
        guest.entityData.set(SIZE, size);
        guest.moveTo(at.x, at.y, at.z, 0, 0);
        guest.fly(at, lookAt);
        level.addFreshEntity(guest);
        return guest;
    }

    void fly(Vec3 to, Vec3 lookAt) {
        forgotten = 0;
        Vec3 way = lookAt.subtract(to);
        if (way.horizontalDistanceSqr() > 0.01) {
            setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
        }
        setPos(to);
    }

    void swing() {
        entityData.set(SWING, true);
    }

    public float size() {
        return entityData.get(SIZE);
    }

    /** Сколько тиков назад взмахнул мечом; меньше нуля, если ещё нет. Только на клиенте. */
    public float swung(float partial) {
        return swungAt < 0 ? -1 : tickCount + partial - swungAt;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SWING.equals(key) && entityData.get(SWING)) {
            swungAt = tickCount;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            if (++forgotten > 20) {
                discard();
            }
        } else if (lerpSteps > 0) {
            setPos(position().lerp(lerpTo, 1.0 / lerpSteps));
            setYRot(lerpYaw);
            lerpSteps--;
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        lerpTo = new Vec3(x, y, z);
        lerpYaw = yaw;
        lerpSteps = 2;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 200 * 200;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SIZE, 1F).define(SWING, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
