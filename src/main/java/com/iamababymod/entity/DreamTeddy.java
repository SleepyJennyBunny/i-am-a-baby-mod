package com.iamababymod.entity;

import com.iamababymod.MyMod;
import com.iamababymod.diaper.DreamLand;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Во сне мишка живой у всех: топает следом, прыгает за тобой с острова на остров и показывает лапой, где сундучок. */
public class DreamTeddy extends TeddyEntity {
    private static final int FAR = 9, POINT = 240;
    @Nullable
    private UUID friend;
    private int pointing;

    public DreamTeddy(EntityType<? extends DreamTeddy> type, Level level) {
        super(type, level);
        setInvulnerable(true);
    }

    @Override
    protected void registerGoals() {}

    public void follow(ServerPlayer player, Vec3 at) {
        friend = player.getUUID();
        moveTo(at.x, at.y, at.z, 180, 0);
    }

    @Override
    protected void customServerAiStep() {
        ServerLevel level = (ServerLevel) level();
        if (friend == null || !(level.getPlayerByUUID(friend) instanceof ServerPlayer player)) {
            if (tickCount > 100) {
                discard();
            }
            return;
        }
        if (player.getVehicle() instanceof DreamWhale whale) {
            if (getVehicle() != whale) {
                startRiding(whale, true);
            }
            return;
        }
        if (isPassenger()) {
            stopRiding();
        }
        getLookControl().setLookAt(player, 20, 20);
        double far = distanceToSqr(player);
        if (player.onGround() && far > FAR * FAR || getY() < player.getY() - 12 || player.isInWater() && far > 30) {
            hop(level, player);
        } else if (player.isInWater() && isInWater()) { // в море плывёт рядышком
            Vec3 way = player.getEyePosition().subtract(position());
            setDeltaMovement(way.lengthSqr() > 5 ? way.normalize().scale(0.22) : getDeltaMovement().scale(0.8));
        } else if (tickCount % 10 == 0) {
            if (far > 9) {
                getNavigation().moveTo(player, 1.15);
            } else {
                getNavigation().stop();
            }
        }
        if (tickCount % POINT == POINT / 2) {
            pointing = 30;
            playSound(MyMod.SOUND_TEDDY.get(), 0.6F, 1.2F);
        }
        BlockPos chest = pointing > 0 ? DreamLand.nearestChest(player) : null;
        if (chest != null && --pointing % 2 == 0) { // дорожка из искорок к сундучку
            Vec3 from = position().add(0, 1.2, 0), way = chest.getCenter().subtract(from);
            Vec3 at = from.add(way.normalize().scale(Math.min(way.length(), (30 - pointing) * 0.45)));
            level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 2, 0.05, 0.05, 0.05, 0.005);
        }
    }

    /** Кувырком к хозяину. */
    private void hop(ServerLevel level, ServerPlayer player) {
        level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.6, getZ(), 6, 0.2, 0.2, 0.2, 0.02);
        Vec3 side = Vec3.directionFromRotation(0, player.getYRot() + 100);
        for (double d : new double[] {1.3, 0}) {
            Vec3 at = player.position().add(side.scale(d));
            if (level.noCollision(this, getBoundingBox().move(at.subtract(position())))
                    && (d == 0 || player.isInWater() || !level.getBlockState(BlockPos.containing(at).below()).isAir())) {
                getNavigation().stop();
                teleportTo(at.x, at.y, at.z);
                setDeltaMovement(Vec3.ZERO);
                level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.6, at.z, 6, 0.2, 0.2, 0.2, 0.02);
                return;
            }
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, net.minecraft.world.damagesource.DamageSource source) {
        return false;
    }
}
