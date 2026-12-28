package com.iamababymod.entity;

import com.iamababymod.MyMod;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Братик или сестричка няни в обычном виде. Пришёл, помахал, поздоровался и ушёл в свет. */
public class SiblingEntity extends Mob {
    public static final int COUNT = 5, STAY = 320;
    private static final EntityDataAccessor<Integer> WHO = SynchedEntityData.defineId(SiblingEntity.class, EntityDataSerializers.INT);
    private ServerPlayer friend;

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        com.iamababymod.Legacy.name(this);
    }

    public SiblingEntity(EntityType<? extends SiblingEntity> type, Level level) {
        super(type, level);
        setInvulnerable(true);
    }

    static void visit(ServerLevel level, Vec3 at, ServerPlayer friend, int who) {
        SiblingEntity guest = new SiblingEntity(MyMod.SIBLING.get(), level);
        guest.entityData.set(WHO, who);
        guest.friend = friend;
        guest.setCustomName(Component.translatable("sibling.iamababymod." + who));
        guest.setCustomNameVisible(true);
        float yaw = (float) Math.toDegrees(Math.atan2(-(friend.getX() - at.x), friend.getZ() - at.z));
        guest.moveTo(at.x, at.y, at.z, yaw, 0);
        guest.yBodyRot = guest.yHeadRot = yaw;
        level.addFreshEntity(guest);
        guest.glow();
    }

    private void glow() {
        ((ServerLevel) level()).sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1, getZ(), 18, 0.25, 0.6, 0.25, 0.04);
    }

    public int who() {
        return Math.clamp(entityData.get(WHO), 0, COUNT - 1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(WHO, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        if (friend == null || friend.isRemoved() || friend.level() != level() || tickCount > STAY + who() * 6) {
            glow();
            discard();
            return;
        }
        getLookControl().setLookAt(friend, 20, 30);
        if (tickCount == 25 + who() * 35) {
            friend.sendSystemMessage(Component.translatable("chat.type.text", getDisplayName(), Component.translatable("sibling.iamababymod." + who() + ".hi")));
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }
}
