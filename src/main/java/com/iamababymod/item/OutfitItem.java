package com.iamababymod.item;

import com.iamababymod.MyMod;
import com.iamababymod.diaper.Milestones;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Бодик и балетная пачка: надеваются в обычные ячейки брони, подгузнику и соске не мешают. */
public class OutfitItem extends LookItem implements Equipable {
    private final EquipmentSlot slot;

    public OutfitItem(EquipmentSlot slot, Properties properties) {
        super(properties);
        this.slot = slot;
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return slot;
    }

    @Override
    public Holder<SoundEvent> getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_LEATHER;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return swapWithEquipmentSlot(this, level, player, hand);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, net.minecraft.world.entity.Entity entity, int slotId, boolean selected) {
        if (entity instanceof ServerPlayer player && player.tickCount % 40 == 0 && fullSet(player)) {
            Milestones.award(player, "dressed", "done");
        }
    }

    private static boolean fullSet(LivingEntity player) {
        return player.getItemBySlot(EquipmentSlot.CHEST).is(MyMod.BODYSUIT) && player.getItemBySlot(EquipmentSlot.LEGS).is(MyMod.TUTU);
    }
}
