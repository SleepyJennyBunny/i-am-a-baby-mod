package com.iamababymod.compat;

import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Методы ItemStack, которых нет в 1.20.1. */
public final class Stacks {
    private Stacks() {}

    @Nullable
    public static <T> T get(ItemStack stack, Supplier<? extends DataComponentType<T>> type) {
        return type.get().read(stack);
    }

    public static <T> T getOrDefault(ItemStack stack, Supplier<? extends DataComponentType<T>> type, T other) {
        T value = type.get().read(stack);
        return value == null ? other : value;
    }

    public static boolean has(ItemStack stack, Supplier<? extends DataComponentType<?>> type) {
        return type.get().read(stack) != null;
    }

    public static <T> void set(ItemStack stack, Supplier<? extends DataComponentType<T>> type, @Nullable T value) {
        if (value == null) {
            type.get().clear(stack);
        } else {
            type.get().write(stack, value);
        }
    }

    public static void remove(ItemStack stack, Supplier<? extends DataComponentType<?>> type) {
        type.get().clear(stack);
    }

    public static void consume(ItemStack stack, int count, @Nullable LivingEntity who) {
        if (!(who instanceof Player player) || !player.getAbilities().instabuild) {
            stack.shrink(count);
        }
    }

    public static void hurtAndBreak(ItemStack stack, int amount, Object level, LivingEntity who, Consumer<Item> broken) {
        Item item = stack.getItem();
        stack.hurtAndBreak(amount, who, w -> broken.accept(item));
    }

    public static void hurtAndBreak(ItemStack stack, int amount, LivingEntity who, net.minecraft.world.entity.EquipmentSlot slot) {
        stack.hurtAndBreak(amount, who, w -> w.broadcastBreakEvent(slot));
    }

    public static CompoundTag save(ItemStack stack) {
        return stack.save(new CompoundTag());
    }

    public static ItemStack consumeAndReturn(ItemStack stack, int count, @Nullable LivingEntity who) {
        ItemStack out = stack.copyWithCount(count);
        consume(stack, count, who);
        return out;
    }

    public static boolean contains(net.minecraft.world.entity.player.Inventory all, java.util.function.Predicate<ItemStack> what) {
        for (int i = 0; i < all.getContainerSize(); i++) {
            if (what.test(all.getItem(i))) {
                return true;
            }
        }
        return false;
    }

    public static net.minecraft.world.entity.EquipmentSlot slot(net.minecraft.world.InteractionHand hand) {
        return hand == net.minecraft.world.InteractionHand.MAIN_HAND ? net.minecraft.world.entity.EquipmentSlot.MAINHAND : net.minecraft.world.entity.EquipmentSlot.OFFHAND;
    }

    public static int getTextureDiffuseColor(net.minecraft.world.item.DyeColor dye) {
        float[] c = dye.getTextureDiffuseColors();
        return 0xFF000000 | Math.round(c[0] * 255) << 16 | Math.round(c[1] * 255) << 8 | Math.round(c[2] * 255);
    }
}
