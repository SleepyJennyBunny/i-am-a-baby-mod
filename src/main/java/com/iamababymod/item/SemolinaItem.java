package com.iamababymod.item;

import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.Phrases;
import com.iamababymod.entity.Story;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Манка. Иногда с комочком: кто его одолел, тот герой. */
public class SemolinaItem extends LoreItem {
    public SemolinaItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack left = super.finishUsingItem(stack, level, entity);
        if (entity instanceof ServerPlayer player) {
            boolean lump = player.getRandom().nextInt(3) == 0;
            DiaperLogic.say(player, Phrases.random(lump ? "semolina_lump" : "semolina", player.getRandom()));
            if (lump) {
                DiaperLogic.play(player, SoundEvents.SLIME_BLOCK_BREAK, 0.6F, 1.4F);
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 2 * DiaperLogic.MINUTE));
            }
            Story.set(player, "semolina");
        }
        return left;
    }
}
