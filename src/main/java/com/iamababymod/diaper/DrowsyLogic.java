package com.iamababymod.diaper;

import com.iamababymod.Config;
import com.iamababymod.MyMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.CanContinueSleepingEvent;
import net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
import net.neoforged.neoforge.event.level.SleepFinishedTimeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Сонливость: спотыкаешься на ходу, а в кровати можно вздремнуть и днём. На земле никто не засыпает. */
public final class DrowsyLogic {
    /** Раз в сколько тиков ходьбы в среднем случается заминка. */
    private static final int AVERAGE_STUMBLE = 260;
    private static final int FALL_TICKS = 24;
    private static final long DAY = 24000, DUSK = 12600;

    private DrowsyLogic() {}

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        DiaperData d = DiaperLogic.data(player);
        if (d.fallTicks > 0) {
            if (--d.fallTicks == 0 || player.isPassenger() || player.hurtTime > 0) {
                d.fallTicks = 0;
                player.setForcedPose(null);
                PacketDistributor.sendToPlayer(player, new FallPayload(0));
            }
        } else if (player.hasEffect(MyMod.DROWSY) && Config.DROWSY_STUMBLE.get() && player.getRandom().nextInt(AVERAGE_STUMBLE) == 0 && canStumble(player)) {
            stumble(player, player.getRandom().nextInt(3) == 0);
        }
    }

    /** Только на ровном месте и в безопасности: не у обрыва, не в бою и не в воде. */
    private static boolean canStumble(ServerPlayer player) {
        if (!player.onGround() || player.isCreative() || player.isSpectator() || player.isSleeping() || player.isPassenger()
                || player.isInWaterOrBubble() || player.isInLava() || player.isShiftKeyDown() || player.isUsingItem() || player.hurtTime > 0
                || player.containerMenu != player.inventoryMenu || player.walkDist - player.walkDistO < 0.01F) {
            return false;
        }
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (player.level().noCollision(player, player.getBoundingBox().move(x, -1.1, z))) {
                    return false;
                }
            }
        }
        return player.level().getEntitiesOfClass(Monster.class, player.getBoundingBox().inflate(12), LivingEntity::isAlive).isEmpty();
    }

    public static void stumble(ServerPlayer player, boolean fall) {
        RandomSource random = player.getRandom();
        DiaperLogic.play(player, MyMod.SOUND_TOSS.get(), 0.7F, 0.8F);
        DiaperLogic.say(player, Phrases.random(fall ? "fall" : "stumble", random));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, fall ? FALL_TICKS + 6 : 14, fall ? 5 : 3, false, false, false));
        if (fall) {
            DiaperLogic.data(player).fallTicks = FALL_TICKS;
            player.setForcedPose(Pose.SWIMMING);
            PacketDistributor.sendToPlayer(player, new FallPayload(FALL_TICKS));
        }
    }

    // Дневной сон

    @SubscribeEvent
    public static void onCanSleep(CanPlayerSleepEvent event) {
        if (event.getProblem() == Player.BedSleepingProblem.NOT_POSSIBLE_NOW && event.getEntity().hasEffect(MyMod.DROWSY)) {
            DiaperLogic.data(event.getEntity()).napping = true;
            event.setProblem(null);
        }
    }

    @SubscribeEvent
    public static void onContinueSleeping(CanContinueSleepingEvent event) {
        if (event.getProblem() == Player.BedSleepingProblem.NOT_POSSIBLE_NOW && event.getEntity() instanceof ServerPlayer player
                && DiaperLogic.data(player).napping) {
            event.setContinueSleeping(true);
        }
    }

    /** Дневной сон длится до вечера, а не до следующего утра. */
    @SubscribeEvent
    public static void onSleepFinished(SleepFinishedTimeEvent event) {
        if (event.getLevel() instanceof ServerLevel level) {
            long now = level.getDayTime(), time = now % DAY;
            boolean nap = level.players().stream().anyMatch(p -> p.isSleeping() && DiaperLogic.data(p).napping);
            if (nap && time < DUSK) {
                event.setTimeAddition(now - time + DUSK);
            }
        }
    }

    /** Сервер -> свой игрок: полежать на земле столько тиков (0 — встать). */
    public record FallPayload(int ticks) implements CustomPacketPayload {
        public static final Type<FallPayload> TYPE = new Type<>(MyMod.id("drowsy_fall"));
        public static final StreamCodec<ByteBuf, FallPayload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, FallPayload::ticks, FallPayload::new);

        public void handle(IPayloadContext context) {
            context.player().setForcedPose(ticks > 0 ? Pose.SWIMMING : null);
        }

        @Override
        public Type<FallPayload> type() {
            return TYPE;
        }
    }
}
