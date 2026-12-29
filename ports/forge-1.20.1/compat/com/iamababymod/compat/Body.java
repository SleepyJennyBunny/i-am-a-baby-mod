package com.iamababymod.compat;

import com.iamababymod.MyMod;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Прыжок и скорость копания: в 1.21 это атрибуты, в 1.20.1 их у игрока нет. */
public final class Body {
    private Body() {}

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        LivingEntity who = event.getEntity();
        Vec3 move = who.getDeltaMovement();
        if (who.hasEffect(MyMod.THINKING.get())) {
            who.setDeltaMovement(move.x, Math.min(0, move.y), move.z);
        } else if (who.hasEffect(MyMod.GIGGLES.get())) {
            who.setDeltaMovement(move.add(0, 0.06 * (who.getEffect(MyMod.GIGGLES.get()).getAmplifier() + 1), 0));
        }
    }

    @SubscribeEvent
    public static void onDig(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        if (player.hasEffect(MyMod.DROWSY.get())) {
            event.setNewSpeed(event.getNewSpeed() * 0.8F);
        }
    }
}
