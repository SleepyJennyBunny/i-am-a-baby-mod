package com.iamababymod.diaper;

import com.iamababymod.MyMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Колготки живут в своей ячейке, штанам и ботинкам не мешают. Надетые няней не снимаются пять минут. */
public final class TightsLogic {
    public static final int LOCK = 5 * DiaperLogic.MINUTE;

    private TightsLogic() {}

    public static ItemStack worn(Player player) {
        return DiaperLogic.data(player).tights;
    }

    public static boolean wears(Player player) {
        return worn(player).is(MyMod.TIGHTS);
    }

    public static boolean locked(Player player) {
        return wears(player) && DiaperLogic.data(player).tightsLock > 0;
    }

    /** Сколько ещё не снять: «4:07». */
    public static String timeLeft(Player player) {
        int seconds = (DiaperLogic.data(player).tightsLock + 19) / 20;
        return seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60;
    }

    private static void sayLocked(ServerPlayer player) {
        DiaperLogic.say(player, Component.translatable("message.iamababymod.tights_locked", timeLeft(player)));
        DiaperLogic.play(player, MyMod.SOUND_FUSS.get(), 0.5F, 1);
    }

    /** Надеть самому: старые, если были, возвращаются в руки. */
    public static boolean putOn(ServerPlayer player, ItemStack stack) {
        if (locked(player)) {
            sayLocked(player);
            return false;
        }
        ItemStack fresh = stack.copyWithCount(1), old = worn(player);
        stack.consume(1, player);
        set(player, fresh, 0);
        if (!old.isEmpty()) {
            DiaperLogic.give(player, old);
        }
        DiaperLogic.say(player, Phrases.random("tights_on", player.getRandom()));
        return true;
    }

    /** Надевает няня: поверх всего, быстро и на пять минут. */
    public static void dress(ServerPlayer player, ItemStack stack) {
        ItemStack old = worn(player);
        set(player, stack.copyWithCount(1), LOCK);
        if (!old.isEmpty()) {
            DiaperLogic.give(player, old);
        }
    }

    private static void set(ServerPlayer player, ItemStack stack, int lock) {
        DiaperData d = DiaperLogic.data(player);
        d.tights = stack;
        d.tightsLock = lock;
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), player.getSoundSource(), 1, 1.3F);
        DiaperLogic.sync(player);
    }

    public static boolean canTakeOff(Player player) {
        return player.isShiftKeyDown() && player.getMainHandItem().isEmpty() && !player.isSpectator() && wears(player)
                && !DiaperLogic.data(player).pacifier;
    }

    public static void takeOff(ServerPlayer player) {
        if (locked(player)) {
            sayLocked(player);
            return;
        }
        ItemStack old = worn(player);
        set(player, ItemStack.EMPTY, 0);
        DiaperLogic.give(player, old);
        DiaperLogic.say(player, Component.translatable("message.iamababymod.tights_off"));
    }

    /** Щелчок по ячейке в инвентаре: меняет местами колготки и то, что на курсоре. */
    public static void click(ServerPlayer player) {
        ItemStack carried = player.inventoryMenu.getCarried();
        if (player.containerMenu != player.inventoryMenu || player.isSpectator() || !carried.isEmpty() && !carried.is(MyMod.TIGHTS)
                || carried.isEmpty() && !wears(player)) {
            return;
        }
        if (locked(player)) {
            sayLocked(player);
            return;
        }
        ItemStack old = worn(player);
        set(player, carried.copy(), 0);
        player.inventoryMenu.setCarried(old);
        player.inventoryMenu.broadcastChanges();
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        DiaperData d = DiaperLogic.data(player);
        if (d.tightsLock > 0) {
            d.tightsLock--;
        }
        if (player instanceof ServerPlayer server && player.tickCount % 20 == 0) { // из прошлых версий: колготки жили на месте ботинок
            ItemStack feet = player.getItemBySlot(EquipmentSlot.FEET);
            if (feet.is(MyMod.TIGHTS)) {
                player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
                if (wears(player)) {
                    DiaperLogic.give(player, feet);
                } else {
                    set(server, feet, 0);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() == InteractionHand.MAIN_HAND && canTakeOff(event.getEntity())) {
            if (event.getEntity() instanceof ServerPlayer player) {
                takeOff(player);
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && wears(player) && !player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
            event.getDrops().add(new ItemEntity(player.level(), player.getX(), player.getY() + 0.5, player.getZ(), worn(player)));
            DiaperLogic.data(player).tights = ItemStack.EMPTY;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onClone(PlayerEvent.Clone event) {
        if (event.isWasDeath() && wears(event.getOriginal())) { // остались, только если вещи не выпадают
            DiaperLogic.data(event.getEntity()).tights = worn(event.getOriginal()).copy();
        }
    }

    /** Клиент -> сервер: щелчок по ячейке колготок или подгузника либо Shift + ПКМ пустой рукой в воздух. */
    public record Payload(int what) implements CustomPacketPayload {
        public static final Type<Payload> TYPE = new Type<>(MyMod.id("tights"));
        public static final StreamCodec<ByteBuf, Payload> STREAM_CODEC =
                net.minecraft.network.codec.ByteBufCodecs.VAR_INT.map(Payload::new, Payload::what);
        public static final int AIR = 0, TIGHTS = 1, DIAPER = 2;

        public void handle(IPayloadContext context) {
            if (context.player() instanceof ServerPlayer player) {
                if (what == TIGHTS) {
                    click(player);
                } else if (what == DIAPER) {
                    DiaperLogic.clickSlot(player);
                } else if (canTakeOff(player)) {
                    takeOff(player);
                }
            }
        }

        @Override
        public Type<Payload> type() {
            return TYPE;
        }
    }
}
