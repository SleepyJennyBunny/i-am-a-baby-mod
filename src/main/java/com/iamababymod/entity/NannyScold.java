package com.iamababymod.entity;

import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.entity.NannyEntity.Action;
import com.iamababymod.entity.NannyEntity.Mood;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundHurtAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Няню не пинают. Первый раз она прощает, а за второй подряд: бонк подушкой по макушке, а друга ещё и в угол, подумать. */
public class NannyScold {
    private enum Step { IDLE, BONK, CORNER }

    /** Сколько тиков няня помнит первый пинок. */
    public static final int GRACE = 300;
    private static final int SWING = 16, SHAME = DiaperLogic.MINUTE;
    public static final int THINKING = DiaperLogic.MINUTE;

    private final NannyEntity nanny;
    private final Map<UUID, Long> firstHit = new HashMap<>();
    private Step step = Step.IDLE;
    @Nullable
    private ServerPlayer player;
    private boolean friend;
    private int ticks;
    private Vec3 spot = Vec3.ZERO;

    NannyScold(NannyEntity nanny) {
        this.nanny = nanny;
    }

    boolean active() {
        return step != Step.IDLE;
    }

    /** Возвращает true, если это уже второй пинок подряд и терпение кончилось. */
    boolean provoked(ServerPlayer who) {
        long now = nanny.level().getGameTime();
        Long first = firstHit.get(who.getUUID());
        if (first != null && now - first <= GRACE) {
            firstHit.remove(who.getUUID());
            return true;
        }
        firstHit.put(who.getUUID(), now);
        return false;
    }

    void begin(ServerPlayer who, boolean friend) {
        this.friend = friend;
        player = who;
        step = Step.BONK;
        ticks = 0;
        if (nanny.distanceTo(who) > 2.2) {
            nanny.teleportNear(who);
        }
        nanny.getNavigation().stop();
        nanny.feel(Mood.OFFENDED, 200);
        nanny.sayRandom(who, "nanny_scold_start");
        nanny.playSound(MyMod.SOUND_AH.get(), 1, 1);
        nanny.act(Action.BONK, SWING * bonks() + 6);
    }

    private int bonks() {
        return friend ? 2 : 3;
    }

    void tick() {
        if (step == Step.IDLE) {
            return;
        }
        if (player == null || player.isRemoved() || !player.isAlive() || player.isSpectator() || player.level() != nanny.level()) {
            release();
            return;
        }
        ticks++;
        nanny.getNavigation().stop();
        nanny.getLookControl().setLookAt(player, 40, 40);
        if (step == Step.BONK) {
            if (ticks % SWING == SWING / 2 + 2) {
                bonk();
            }
            if (ticks >= SWING * bonks() + 8) {
                if (friend) {
                    corner();
                } else {
                    player.addEffect(new MobEffectInstance(MyMod.SHAME, SHAME));
                    nanny.sayRandom(player, "nanny_scold_rude");
                    release();
                }
            }
            return;
        }
        if (player.hurtTime > 0 || player.isPassenger()) { // настоящая опасность важнее угла
            release();
            return;
        }
        if (player.position().distanceToSqr(spot) > 2 && !player.getAbilities().flying) {
            player.teleportTo(spot.x, spot.y, spot.z);
        }
        int left = THINKING - ticks;
        if (ticks % 20 == 0) {
            player.displayClientMessage(Component.translatable("message.iamababymod.thinking", left / 20), true);
        }
        if (ticks % 400 == 200) {
            nanny.sayRandom(player, "nanny_corner");
        }
        if (left <= 0) {
            nanny.sayRandom(player, "nanny_corner_end");
            nanny.feel(Mood.HAPPY, 100);
            player.serverLevel().sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.9, player.getZ(), 4, 0.3, 0.2, 0.3, 0);
            release();
        }
    }

    /** Мягко, со звёздочками и перьями: урона нет. */
    private void bonk() {
        ServerLevel level = player.serverLevel();
        double x = player.getX(), y = player.getY() + player.getBbHeight() + 0.15, z = player.getZ();
        level.playSound(null, x, y, z, SoundEvents.WOOL_PLACE, player.getSoundSource(), 1.2F, 0.8F);
        level.playSound(null, x, y, z, MyMod.SOUND_BONK.get(), player.getSoundSource(), 1, 0.95F + ticks * 0.004F);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.FEATHER)), x, y, z, 8, 0.2, 0.1, 0.2, 0.08);
        for (int i = 0; i < 6; i++) { // звёздочки кружком
            double a = i * Math.PI / 3;
            level.sendParticles(ParticleTypes.WAX_ON, x + Math.cos(a) * 0.5, y + 0.15, z + Math.sin(a) * 0.5, 1, 0, 0, 0, 0);
        }
        player.connection.send(new ClientboundHurtAnimationPacket(player));
    }

    private void corner() {
        step = Step.CORNER;
        ticks = 0;
        float yaw = player.getYRot() + 180;
        spot = player.position();
        BlockPos best = null;
        for (BlockPos pos : BlockPos.betweenClosed(player.blockPosition().offset(-7, -1, -7), player.blockPosition().offset(7, 1, 7))) {
            if ((best == null || pos.distSqr(player.blockPosition()) < best.distSqr(player.blockPosition())) && cornerYaw(pos) >= 0) {
                best = pos.immutable();
            }
        }
        if (best != null) {
            spot = best.getBottomCenter();
            yaw = cornerYaw(best);
        }
        player.stopRiding();
        player.teleportTo(player.serverLevel(), spot.x, spot.y, spot.z, yaw, 15);
        player.addEffect(new MobEffectInstance(MyMod.THINKING, THINKING + 10));
        nanny.sayRandom(player, "nanny_corner_go");
        nanny.act(Action.POSE, 100);
    }

    /** Куда смотреть, если это угол из двух стен, до которого можно дойти взглядом; иначе -1. */
    private float cornerYaw(BlockPos pos) {
        ServerLevel level = (ServerLevel) nanny.level();
        if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP) || !level.getFluidState(pos).isEmpty()
                || !level.noCollision(player, player.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(pos.getBottomCenter()))) {
            return -1;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (wall(level, pos, side) && wall(level, pos, side.getClockWise())
                    && level.clip(new ClipContext(player.getEyePosition(), pos.getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS) {
                return (side.toYRot() + 45) % 360;
            }
        }
        return -1;
    }

    private static boolean wall(ServerLevel level, BlockPos pos, Direction side) {
        BlockPos at = pos.relative(side);
        return level.getBlockState(at).isFaceSturdy(level, at, side.getOpposite()) && level.getBlockState(at.above()).isFaceSturdy(level, at.above(), side.getOpposite());
    }

    void release() {
        if (step == Step.CORNER && player != null) {
            player.removeEffect(MyMod.THINKING);
        }
        step = Step.IDLE;
        player = null;
        if (nanny.getAction() == Action.BONK) {
            nanny.act(Action.NONE, 0);
        }
    }
}
