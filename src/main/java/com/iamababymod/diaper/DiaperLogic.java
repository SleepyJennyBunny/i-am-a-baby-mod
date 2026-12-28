package com.iamababymod.diaper;

import com.iamababymod.Config;
import com.iamababymod.MyMod;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Надеть/поменять подгузник, таймеры, дебаф «Мокро», синхронизация, команды /diaper. Только сервер. */
public final class DiaperLogic {
    public static final int MINUTE = 20 * 60;
    private static final int DRINK_SPEEDUP = 3 * MINUTE;
    private static final int MIN_AFTER_DRINK = 5 * 20;

    private DiaperLogic() {}

    public static DiaperData data(Player player) {
        return player.getData(MyMod.DIAPER_DATA);
    }

    /** Возвращает true, если подгузник потрачен. */
    public static boolean applyDiaper(ServerPlayer user, ServerPlayer target, ItemStack stack) {
        DiaperData d = data(target);
        if (d.worn && !d.used) {
            say(user, Component.translatable("message.iamababymod.still_clean"));
            return false;
        }
        boolean change = d.worn;
        if (change) {
            give(user, DiaperArt.put(DiaperDesign.withLook(new ItemStack(MyMod.USED_DIAPER.get()), d.color, d.hero), d.art));
            target.removeEffect(MyMod.SOGGY);
        }
        d.worn = true;
        d.used = false;
        d.color = DiaperDesign.colorOf(stack);
        d.hero = DiaperDesign.heroOf(stack);
        d.art = DiaperArt.of(stack);
        d.fill = 0;
        d.ticksSinceUsed = 0;
        d.ticksUntilUse = randomUseDelay(target.getRandom(), d);
        if (d.art.isEmpty()) {
            Milestones.award(target, d.hero != null ? "friends" : "collector", DiaperDesign.pattern(d.color, d.hero).getSerializedName());
        }
        stack.consume(1, user);
        play(target, MyMod.SOUND_CRINKLE.get(), 1.0F, 1.0F);
        say(target, Phrases.random(change ? "changed" : "put_on", target.getRandom()));
        if (user != target) {
            target.sendSystemMessage(Component.translatable("message.iamababymod.changed_by", user.getDisplayName()));
        }
        sync(target);
        return true;
    }

    public static int randomUseDelay(RandomSource random, DiaperData d) {
        int min = Config.USE_INTERVAL_MIN.get() * MINUTE;
        int max = Math.max(min, Config.USE_INTERVAL_MAX.get() * MINUTE);
        int delay = min + random.nextInt(max - min + 1);
        return DiaperDesign.pullUp(d.color, d.hero) ? delay : delay * 3 / 2;
    }

    public static int soggyDelay(DiaperData d) {
        return Config.SOGGY_DELAY.get() * MINUTE * (DiaperDesign.pullUp(d.color, d.hero) ? 1 : 2);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && !player.isSpectator()) {
            tick(player);
        }
    }

    public static void tick(ServerPlayer player) {
        DiaperData d = data(player);
        if (!d.worn) {
            return;
        }
        if (!d.used) {
            if (--d.ticksUntilUse <= 0) {
                d.used = true;
                d.ticksSinceUsed = 0;
                wet(player, d, "used");
            }
            return;
        }
        if (d.fill < DiaperData.FULL && --d.ticksUntilUse <= 0) {
            wet(player, d, "wet_more");
        }
        int delay = soggyDelay(d);
        d.ticksSinceUsed++;
        if (d.ticksSinceUsed == delay) {
            say(player, Phrases.random("soggy", player.getRandom()));
        } else if (d.ticksSinceUsed == delay / 2) {
            say(player, Phrases.random("reminder", player.getRandom()));
        }
        if (d.ticksSinceUsed >= delay && (d.ticksSinceUsed - delay) % 20 == 0) {
            player.addEffect(new MobEffectInstance(MyMod.SOGGY, 60, 0, false, false, true));
        }
    }

    /** Надетый подгузник предметом: для ячейки в инвентаре. */
    public static ItemStack wornStack(Player player) {
        DiaperData d = data(player);
        return !d.worn ? ItemStack.EMPTY : DiaperArt.put(DiaperDesign.withLook(new ItemStack(d.fill > 0 ? MyMod.USED_DIAPER.get() : MyMod.DIAPER.get()), d.color, d.hero), d.art);
    }

    /** Щелчок по ячейке: надеть то, что на курсоре, а прежний вернуть; пустым курсором снять. */
    public static void clickSlot(ServerPlayer player) {
        ItemStack carried = player.inventoryMenu.getCarried(), old = wornStack(player);
        if (player.containerMenu != player.inventoryMenu || player.isSpectator() || data(player).matTicks > 0
                || !carried.isEmpty() && !carried.is(MyMod.DIAPER) || carried.isEmpty() && old.isEmpty()) {
            return;
        }
        data(player).clearDiaper();
        player.removeEffect(MyMod.SOGGY);
        if (carried.isEmpty()) {
            play(player, MyMod.SOUND_CRINKLE.get(), 0.7F, 1.1F);
            sync(player);
        } else {
            applyDiaper(player, player, carried);
        }
        if (player.inventoryMenu.getCarried().isEmpty()) {
            player.inventoryMenu.setCarried(old);
        } else if (!old.isEmpty()) {
            give(player, old);
        }
        player.inventoryMenu.broadcastChanges();
    }

    /** Ещё чуть-чуть: полоска синеет на деление, подгузник пухнет. */
    private static void wet(ServerPlayer player, DiaperData d, String phrase) {
        d.fill++;
        d.ticksUntilUse = randomUseDelay(player.getRandom(), d);
        say(player, Phrases.random(phrase, player.getRandom()));
        play(player, MyMod.SOUND_USED.get(), 0.4F, 0.95F + player.getRandom().nextFloat() * 0.15F);
        sync(player);
    }

    private static void thirst(DiaperData d, int ticks) {
        if (d.worn && d.fill < DiaperData.FULL) {
            d.ticksUntilUse = Math.min(d.ticksUntilUse, Math.max(MIN_AFTER_DRINK, d.ticksUntilUse - ticks));
        }
    }

    /** Любое питьё приближает следующий раз. Бутылочка считает себя сама. */
    @SubscribeEvent
    public static void onFinishDrinking(net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getItem().getUseAnimation() == net.minecraft.world.item.UseAnim.DRINK && !event.getItem().is(MyMod.BABY_BOTTLE)) {
            thirst(data(player), DRINK_SPEEDUP / 2);
        }
    }

    /** Выпита бутылочка молока. */
    public static void onDrink(ServerPlayer player) {
        player.addEffect(new MobEffectInstance(MyMod.DROWSY, MINUTE));
        BabyLogic.drank(player);
        say(player, Phrases.random("drink", player.getRandom()));
        play(player, MyMod.SOUND_PURR.get(), 0.6F, 1.0F);
        thirst(data(player), DRINK_SPEEDUP);
    }

    // Синхронизация

    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, DiaperSyncPayload.of(player));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        sync((ServerPlayer) event.getEntity());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        sync((ServerPlayer) event.getEntity());
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        sync((ServerPlayer) event.getEntity());
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target) {
            PacketDistributor.sendToPlayer((ServerPlayer) event.getEntity(), DiaperSyncPayload.of(target));
        }
    }

    // Общие мелочи

    /** Короткая фраза над панелью предметов. */
    public static void say(ServerPlayer player, Component text) {
        DiaperData d = data(player);
        d.phraseUntil = d.bedTicks + 50;
        player.displayClientMessage(text, true);
    }

    public static void give(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    public static void play(Player player, SoundEvent sound, float volume, float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    // Команды

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("diaper").requires(s -> s.hasPermission(2))
                .then(Commands.literal("status").executes(DiaperLogic::status))
                .then(Commands.literal("use").executes(c -> {
                    DiaperData d = data(c.getSource().getPlayerOrException());
                    if (!d.worn || d.fill >= DiaperData.FULL) {
                        c.getSource().sendFailure(Component.translatable("command.iamababymod.need_clean"));
                        return 0;
                    }
                    d.ticksUntilUse = 1;
                    return ok(c, "command.iamababymod.use");
                }))
                .then(Commands.literal("soggy").executes(c -> {
                    ServerPlayer player = c.getSource().getPlayerOrException();
                    DiaperData d = data(player);
                    if (!d.worn) {
                        c.getSource().sendFailure(Component.translatable("command.iamababymod.not_worn"));
                        return 0;
                    }
                    d.used = true;
                    d.fill = DiaperData.FULL;
                    d.ticksUntilUse = 0;
                    d.ticksSinceUsed = Math.max(0, soggyDelay(d) - 1);
                    sync(player);
                    return ok(c, "command.iamababymod.soggy");
                }))
                .then(Commands.literal("remove").executes(c -> {
                    ServerPlayer player = c.getSource().getPlayerOrException();
                    data(player).clearDiaper();
                    player.removeEffect(MyMod.SOGGY);
                    sync(player);
                    return ok(c, "command.iamababymod.remove");
                })));
    }

    private static int ok(CommandContext<CommandSourceStack> c, String key) {
        c.getSource().sendSuccess(() -> Component.translatable(key), false);
        return 1;
    }

    private static int status(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        DiaperData d = data(c.getSource().getPlayerOrException());
        Component text;
        if (!d.worn) {
            text = Component.translatable("command.iamababymod.not_worn");
        } else if (!d.used) {
            text = Component.translatable("command.iamababymod.status_clean", minutes(d.ticksUntilUse));
        } else {
            text = Component.translatable("command.iamababymod.status_used", minutes(d.ticksSinceUsed), minutes(Math.max(0, soggyDelay(d) - d.ticksSinceUsed)));
        }
        c.getSource().sendSuccess(() -> text, false);
        return 1;
    }

    private static String minutes(int ticks) {
        return String.format(Locale.ROOT, "%.1f", ticks / (float) MINUTE);
    }
}
