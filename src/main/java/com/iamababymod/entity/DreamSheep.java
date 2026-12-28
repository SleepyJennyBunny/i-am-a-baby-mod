package com.iamababymod.entity;

import com.iamababymod.MyMod;
import com.iamababymod.diaper.DreamLand;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Облачная овечка: висит в воздухе и подбрасывает того, кто прыгнул ей на спинку. */
public class DreamSheep extends Sheep {
    private static final double SPRING = 1.12;
    private double home = Double.NaN;

    public DreamSheep(EntityType<? extends DreamSheep> type, Level level) {
        super(type, level);
        setNoAi(true);
        setNoGravity(true);
        setInvulnerable(true);
        setPersistenceRequired();
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            if (Double.isNaN(home)) {
                home = getY();
            }
            setPos(getX(), home + Math.sin((tickCount + getId() * 31) * 0.05) * 0.25, getZ());
        }
        AABB back = getBoundingBox();
        AABB top = new AABB(back.minX - 0.15, back.maxY - 0.5, back.minZ - 0.15, back.maxX + 0.15, back.maxY + 0.35, back.maxZ + 0.15);
        for (Player player : level().getEntitiesOfClass(Player.class, top, p -> !p.isSpectator() && p.getY() > back.minY + 0.5)) {
            if (level().isClientSide) {
                Vec3 v = player.getDeltaMovement();
                if (player.isLocalPlayer() && v.y < 0.05) { // своим движением управляет клиент
                    player.setDeltaMovement(v.x * 1.25, SPRING, v.z * 1.25);
                    player.fallDistance = 0;
                }
            } else if (player instanceof ServerPlayer who && who.fallDistance > 0.2F) {
                who.fallDistance = 0;
                bounced(who);
            }
        }
    }

    public void bounced(ServerPlayer who) {
        level().playSound(null, blockPosition(), MyMod.SOUND_BOING.get(), getSoundSource(), 0.8F, 1 + random.nextFloat() * 0.3F);
        level().playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.SHEEP_AMBIENT, getSoundSource(), 0.5F, 1.5F);
        ((ServerLevel) level()).sendParticles(ParticleTypes.CLOUD, getX(), getY() + getBbHeight(), getZ(), 8, 0.4, 0.1, 0.4, 0.03);
        DreamLand.jumped(who);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.PASS; // стричь облако незачем
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source, amount);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(net.minecraft.world.entity.Entity other) {}

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putDouble("Home", Double.isNaN(home) ? getY() : home);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        home = tag.contains("Home") ? tag.getDouble("Home") : Double.NaN;
    }
}
