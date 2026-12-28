package com.iamababymod.entity;

import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.Milestones;
import com.iamababymod.diaper.Phrases;
import com.iamababymod.item.KiteItem;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Воздушный змей в небе: держится на верёвочке у того, у кого в руке катушка. */
public class KiteEntity extends Entity {
    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(KiteEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(KiteEntity.class, EntityDataSerializers.INT);
    /** Минута в небе — достижение. */
    private static final int LONG = 1200;

    private int flown;
    private boolean caught;
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ;

    public KiteEntity(EntityType<? extends KiteEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0).define(OWNER, -1);
    }

    public KiteItem.Kind kind() {
        return KiteItem.Kind.values()[Math.floorMod(entityData.get(KIND), KiteItem.Kind.values().length)];
    }

    @Nullable
    public Player owner() {
        return level().getEntity(entityData.get(OWNER)) instanceof Player player ? player : null;
    }

    public void launch(ServerPlayer player, KiteItem.Kind kind) {
        entityData.set(KIND, kind.ordinal());
        entityData.set(OWNER, player.getId());
        setPos(player.getEyePosition().add(player.getLookAngle().scale(1.2)));
    }

    @Nullable
    public static KiteEntity of(Player player) {
        return player.level().getEntitiesOfClass(KiteEntity.class, player.getBoundingBox().inflate(48), k -> k.owner() == player).stream().findFirst().orElse(null);
    }

    /** Откуда дует: ветер потихоньку меняется, одинаково для всех. */
    public static float wind(Level level) {
        float t = level.getGameTime() % 240000;
        return 40 * Mth.sin(t / 900) + 25 * Mth.sin(t / 370) + (float) (level.getDayTime() / 24000 % 8) * 45;
    }

    private Vec3 target(Player owner) {
        float t = level().getGameTime() % 24000, gust = level().isRaining() ? 1.7F : 1;
        float yaw = wind(level()) + 14 * gust * Mth.sin(t * 0.045F);
        double far = 7 + Math.min(4, owner.getDeltaMovement().horizontalDistance() * 12), up = 9 + 1.4 * gust * Mth.sin(t * 0.07F);
        Vec3 from = owner.getEyePosition(), to = from.add(Vec3.directionFromRotation(0, yaw).scale(far)).add(0, up, 0);
        var hit = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? to : from.lerp(hit.getLocation(), 0.85); // ветка мешает — держим короче
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (lerpSteps > 0) {
                double part = 1.0 / lerpSteps--;
                setPos(Mth.lerp(part, getX(), lerpX), Mth.lerp(part, getY(), lerpY), Mth.lerp(part, getZ(), lerpZ));
            }
            return;
        }
        if (!(owner() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator() || !KiteItem.holds(player, kind()) || distanceToSqr(player) > 2500) {
            discard();
            return;
        }
        Vec3 to = target(player);
        setPos(position().lerp(to, 0.07));
        flown++;
        if (flown % 30 == 0) {
            playSound(SoundEvents.WOOL_STEP, 0.35F, 1.5F);
        }
        if (flown == 100) {
            Story.set(player, "kite");
            for (NannyEntity nanny : level().getEntitiesOfClass(NannyEntity.class, player.getBoundingBox().inflate(10))) {
                nanny.play().cheer(player, "nanny_kite");
            }
        }
        if (flown == LONG) {
            Milestones.award(player, "kite", "done");
            DiaperLogic.say(player, Phrases.random("kite_minute", player.getRandom()));
        }
        if (!player.onGround() && player.fallDistance > 2.5F && !player.isPassenger()) { // змей придерживает
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 40, 0, true, false, true));
            if (!caught) {
                caught = true;
                DiaperLogic.say(player, Phrases.random("kite_float", player.getRandom()));
            }
        } else if (player.onGround()) {
            caught = false;
        }
        if (level().isThundering()) {
            DiaperLogic.say(player, Phrases.random("kite_thunder", player.getRandom()));
            reel(player);
        }
    }

    public void reel(Player player) {
        player.playNotifySound(SoundEvents.FISHING_BOBBER_RETRIEVE, net.minecraft.sounds.SoundSource.PLAYERS, 0.8F, 1.2F);
        discard();
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpSteps = 4;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 16384;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
