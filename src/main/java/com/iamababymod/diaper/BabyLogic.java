package com.iamababymod.diaper;

import com.iamababymod.Config;
import com.iamababymod.MyMod;
import com.iamababymod.entity.Story;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Детские способности: мягкая посадка, «я в домике», бесилки после сна, икота от молока и хихикалка. */
public final class BabyLogic {
    private static final String HIDE = "mymod_hide", HIDE_AGAIN = "mymod_hide_again";
    private static final int HIDE_AFTER = 30, HIDE_TICKS = 200, HIDE_PAUSE = DiaperLogic.MINUTE;

    private BabyLogic() {}

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive()) {
            return;
        }
        safeZone(player);
        if (player.hasEffect(MyMod.HICCUPS)) {
            if (DiaperLogic.data(player).pacifier) { // соска от икоты помогает лучше всего
                player.removeEffect(MyMod.HICCUPS);
            } else if (player.tickCount % 90 == 0) {
                DiaperLogic.say(player, Phrases.random("hiccup", player.getRandom()));
                DiaperLogic.play(player, MyMod.SOUND_TEDDY.get(), 0.5F, 1.7F);
                if (player.onGround() && !player.isShiftKeyDown() && !player.isSleeping() && !player.isPassenger()) {
                    Vec3 move = player.getDeltaMovement();
                    player.setDeltaMovement(move.x, 0.24, move.z);
                    player.hurtMarked = true;
                }
            }
        }
        if (player.hasEffect(MyMod.GIGGLES) && player.tickCount % 50 == 0) {
            DiaperLogic.say(player, Phrases.random("giggles", player.getRandom()));
            player.serverLevel().sendParticles(ParticleTypes.NOTE, player.getX(), player.getY() + 2, player.getZ(), 1, 0.3, 0.1, 0.3, 1);
            DiaperLogic.play(player, MyMod.SOUND_TEDDY.get(), 0.3F, 1.4F + player.getRandom().nextFloat() * 0.4F);
        }
    }

    /** Присел с мишкой в руках — ты в домике: монстры теряют тебя из виду, пока не встанешь или не ударишь. */
    private static void safeZone(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        boolean hiding = Config.BABY_POWERS.get() && player.isShiftKeyDown() && TeddyLogic.isHolding(player) && !player.isSpectator();
        if (!hiding) {
            if (data.contains(HIDE)) { // встал из домика; облачко присыпки и песенка браслета действуют и стоя
                data.remove(HIDE);
                player.removeEffect(MyMod.SAFE_ZONE);
            }
            return;
        }
        int still = data.getInt(HIDE) + 1;
        data.putInt(HIDE, still);
        long now = player.level().getGameTime(), again = data.getLong(HIDE_AGAIN);
        if (still == HIDE_AFTER && (now >= again || again - now > HIDE_PAUSE)) {
            data.putLong(HIDE_AGAIN, now + HIDE_PAUSE);
            hide(player);
        }
    }

    public static void hide(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(MyMod.SAFE_ZONE, HIDE_TICKS, 0));
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(24), m -> m.getTarget() == player)) {
            mob.setTarget(null);
        }
        DiaperLogic.say(player, Phrases.random("safe_zone", player.getRandom()));
        player.serverLevel().sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 1.2, player.getZ(), 20, 0.6, 0.5, 0.6, 0.01);
        Milestones.award(player, "safe_zone", "done");
        Story.set(player, "safe_zone");
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof Monster && event.getNewAboutToBeSetTarget() instanceof Player player && player.hasEffect(MyMod.SAFE_ZONE)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (event.getEntity().hasEffect(MyMod.SAFE_ZONE)) {
            event.getEntity().removeEffect(MyMod.SAFE_ZONE); // из домика не дерутся
        }
    }

    /** Подгузник, колготки и нянина забота смягчают падение; вместе вдвое и больше. */
    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player && Config.BABY_POWERS.get()) {
            event.setDamageMultiplier(event.getDamageMultiplier() * softness(player));
        }
    }

    public static float softness(Player player) {
        float soft = DiaperLogic.data(player).worn ? 0.65F : 1;
        soft *= TightsLogic.wears(player) ? 0.8F : 1;
        return player.hasEffect(MyMod.CUDDLED) ? soft * 0.6F : soft;
    }

    /** Молоко залпом: иногда нападает икота. */
    static void drank(ServerPlayer player) {
        if (Config.BABY_POWERS.get() && !DiaperLogic.data(player).pacifier && player.getRandom().nextInt(6) == 0) {
            player.addEffect(new MobEffectInstance(MyMod.HICCUPS, DiaperLogic.MINUTE));
        }
    }

    /** Выспался: ножки сами бегут. */
    static void wokeUp(ServerPlayer player) {
        if (Config.BABY_POWERS.get()) {
            player.addEffect(new MobEffectInstance(MyMod.ZOOMIES, DiaperLogic.MINUTE));
            DiaperLogic.say(player, Phrases.random("zoomies", player.getRandom()));
        }
    }
}
