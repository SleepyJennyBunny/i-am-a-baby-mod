package com.iamababymod.diaper;

import com.iamababymod.MyMod;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Соска: взять, вынуть, звуки, сон рядом с монстрами. */
public final class PacifierLogic {
    private static final int AVERAGE_SUCK_TICKS = 40 * 20;

    private PacifierLogic() {}

    public static void putIn(ServerPlayer player, ItemStack stack) {
        DiaperData d = DiaperLogic.data(player);
        int color = DiaperDesign.colorOf(stack);
        DiaperDesign.Pattern hero = DiaperDesign.heroOf(stack);
        stack.consume(1, player);
        if (d.pacifier) {
            DiaperLogic.give(player, asItem(d));
        }
        d.pacifier = true;
        d.pacifierColor = color;
        d.pacifierHero = hero;
        DiaperLogic.play(player, MyMod.SOUND_PACIFIER_IN.get(), 0.7F, 1.2F);
        DiaperLogic.say(player, Phrases.random("pacifier_in", player.getRandom()));
        DiaperLogic.sync(player);
    }

    public static boolean canTakeOut(Player player) {
        return player.isShiftKeyDown() && player.getMainHandItem().isEmpty() && !player.isSpectator()
                && DiaperLogic.data(player).pacifier;
    }

    public static void takeOut(ServerPlayer player) {
        popOut(player, Component.translatable("message.iamababymod.pacifier_out"));
    }

    private static void popOut(ServerPlayer player, Component message) {
        DiaperData d = DiaperLogic.data(player);
        ItemStack stack = asItem(d);
        d.pacifier = false;
        d.pacifierColor = DiaperData.WHITE;
        d.pacifierHero = null;
        DiaperLogic.give(player, stack);
        DiaperLogic.play(player, MyMod.SOUND_PACIFIER_OUT.get(), 0.7F, 0.9F);
        DiaperLogic.say(player, message);
        DiaperLogic.sync(player);
    }

    public static ItemStack asItem(DiaperData d) {
        return DiaperDesign.withLook(new ItemStack(MyMod.PACIFIER.get()), d.pacifierColor, d.pacifierHero);
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() == InteractionHand.MAIN_HAND && canTakeOut(event.getEntity())) {
            if (event.getEntity() instanceof ServerPlayer player) {
                takeOut(player);
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    @SubscribeEvent
    public static void onStartUsing(LivingEntityUseItemEvent.Start event) {
        if (event.getEntity() instanceof ServerPlayer player && DiaperLogic.data(player).pacifier) {
            UseAnim anim = event.getItem().getUseAnimation();
            if (anim == UseAnim.EAT || anim == UseAnim.DRINK) {
                popOut(player, Component.translatable("message.iamababymod.pacifier_popped"));
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && !player.isSpectator() && !player.isSleeping()
                && DiaperLogic.data(player).pacifier && player.getRandom().nextInt(AVERAGE_SUCK_TICKS) == 0) {
            suck(player);
        }
    }

    static void suck(ServerPlayer player) {
        DiaperLogic.play(player, MyMod.SOUND_SUCK.get(), 0.3F, 1.0F);
    }

    /** С соской монстры рядом не мешают лечь. */
    @SubscribeEvent
    public static void onCanSleep(CanPlayerSleepEvent event) {
        if (event.getProblem() == Player.BedSleepingProblem.NOT_SAFE && DiaperLogic.data(event.getEntity()).pacifier) {
            event.setProblem(null);
        }
    }
}
