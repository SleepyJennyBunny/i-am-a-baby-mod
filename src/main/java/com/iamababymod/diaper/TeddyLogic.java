package com.iamababymod.diaper;

import com.iamababymod.MyMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Жмакать мишку: защита на 15 секунд, а в кровати — ещё и спокойствие. */
public final class TeddyLogic {
    public static final int PROTECTION_TICKS = 15 * 20;
    private static final int PAUSE = 10;
    private static final float CALM = 4;

    private TeddyLogic() {}

    public static boolean isHolding(Player player) {
        return player.isHolding(MyMod.TEDDY_ITEM.get());
    }

    public static boolean has(Player player) {
        return player.getInventory().contains(s -> s.is(MyMod.TEDDY_ITEM));
    }

    public static boolean squeeze(ServerPlayer player) {
        if (!has(player) || player.getCooldowns().isOnCooldown(MyMod.TEDDY_ITEM.get())) {
            return false;
        }
        player.getCooldowns().addCooldown(MyMod.TEDDY_ITEM.get(), PAUSE);
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, PROTECTION_TICKS, 0));
        DiaperLogic.play(player, MyMod.SOUND_TEDDY.get(), 0.7F, 0.95F + player.getRandom().nextFloat() * 0.2F);
        player.serverLevel().sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + (player.isSleeping() ? 0.7 : 2.2), player.getZ(), 2, 0.3, 0.2, 0.3, 0.02);
        DiaperLogic.say(player, Phrases.random(player.isSleeping() ? "teddy_bed" : "teddy", player.getRandom()));
        Milestones.award(player, "teddy", "done");
        TeddyBond.hugged(player);
        DiaperData d = DiaperLogic.data(player);
        if (player.isSleeping() && !d.asleep) {
            d.calm += CALM;
            d.hugged = d.teddyNear = true;
            SleepLogic.sendState(player, d);
        }
        return true;
    }

    /** Клиент -> сервер: пожмакать мишку, лёжа в кровати. */
    public record Payload() implements CustomPacketPayload {
        public static final Type<Payload> TYPE = new Type<>(MyMod.id("squeeze_teddy"));
        public static final StreamCodec<ByteBuf, Payload> STREAM_CODEC = StreamCodec.unit(new Payload());

        public void handle(IPayloadContext context) {
            if (context.player() instanceof ServerPlayer player && player.isSleeping()) {
                squeeze(player);
            }
        }

        @Override
        public Type<Payload> type() {
            return TYPE;
        }
    }
}
