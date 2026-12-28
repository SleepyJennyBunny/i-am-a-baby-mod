package com.iamababymod.item;

import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.DreamLand;
import com.iamababymod.diaper.Phrases;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Звёздочка из сна: спрячь под подушку, и следующей ночью точно попадёшь в Страну снов. */
public class DreamStarItem extends LoreItem {
    public DreamStarItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer who) {
            if (DreamLand.promised(who)) {
                DiaperLogic.say(who, Phrases.random("dream_star_already", who.getRandom()));
                return InteractionResultHolder.fail(stack);
            }
            DreamLand.promise(who, true);
            DiaperLogic.say(who, Phrases.random("dream_star", who.getRandom()));
            DiaperLogic.play(who, MyMod.SOUND_LULLABY.get(), 0.7F, 1.6F);
            stack.consume(1, player);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
