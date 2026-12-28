package com.iamababymod.diaper;

import com.iamababymod.Config;
import com.iamababymod.MyMod;
import com.iamababymod.entity.NannyEntity;
import io.netty.buffer.ByteBuf;
import java.util.Comparator;
import java.util.function.IntConsumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** «Никто не уходит в мою смену»: рядом с няней смертельный удар не смертелен. Работает как тотем, только с погремушкой. */
public final class RescueLogic {
    private RescueLogic() {}

    /** Подожгли: урон проходит, но няня рядом сразу тушит. */
    @SubscribeEvent
    public static void onHurt(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getSource().is(DamageTypes.ON_FIRE)) {
            NannyEntity.douse(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent event) {
        // /kill и бездна сильнее даже няни
        if (event.getEntity() instanceof ServerPlayer player && Config.NANNY_RESCUE.get()
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) && rescue(player)) {
            event.setCanceled(true);
        }
    }

    public static boolean rescue(ServerPlayer player) {
        int radius = Config.NANNY_RESCUE_RADIUS.get();
        NannyEntity nanny = player.serverLevel().getEntitiesOfClass(NannyEntity.class, player.getBoundingBox().inflate(radius),
                n -> n.isAlive() && n.distanceToSqr(player) <= radius * radius).stream().min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
        if (nanny == null) {
            return false;
        }
        player.setHealth(Math.max(1, player.getMaxHealth() / 2));
        player.clearFire();
        player.fallDistance = 0;
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 200, 1));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400, 0));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 3));
        DiaperLogic.play(player, MyMod.SOUND_RESCUE.get(), 1, 1);
        player.serverLevel().sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1, player.getZ(), 60, 0.4, 0.8, 0.4, 0.4);
        PacketDistributor.sendToPlayer(player, new Payload(nanny.getId()));
        nanny.rescue(player);
        return true;
    }

    /** Сервер -> спасённый: показать на весь экран погремушку. */
    public record Payload(int nannyId) implements CustomPacketPayload {
        public static final Type<Payload> TYPE = new Type<>(MyMod.id("rescue"));
        public static final StreamCodec<ByteBuf, Payload> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Payload::nannyId, Payload::new);
        /** Клиентская часть; на сервере пустая. */
        public static IntConsumer show = id -> {};

        public void handle(IPayloadContext context) {
            show.accept(nannyId);
        }

        @Override
        public Type<Payload> type() {
            return TYPE;
        }
    }
}
