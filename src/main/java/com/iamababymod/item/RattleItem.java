package com.iamababymod.item;

import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.entity.NannyEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Погремушка: гремит, подзывает детёнышей и веселит няню. */
public class RattleItem extends LookItem {
    public RattleItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.getCooldowns().addCooldown(this, 8);
        if (level instanceof ServerLevel server) {
            DiaperLogic.play(player, MyMod.SOUND_RATTLE.get(), 0.8F, 0.9F + level.random.nextFloat() * 0.3F);
            server.sendParticles(ParticleTypes.NOTE, player.getX(), player.getEyeY() + 0.3, player.getZ(), 2, 0.4, 0.2, 0.4, 0.5);
            for (AgeableMob baby : level.getEntitiesOfClass(AgeableMob.class, player.getBoundingBox().inflate(10), m -> m.isAlive() && m.isBaby())) {
                baby.getNavigation().moveTo(player, 1.2);
                server.sendParticles(ParticleTypes.HEART, baby.getX(), baby.getY() + 0.8, baby.getZ(), 1, 0.2, 0.2, 0.2, 0);
            }
            for (NannyEntity nanny : level.getEntitiesOfClass(NannyEntity.class, player.getBoundingBox().inflate(8), n -> n.isAlive() && !n.isAngryAt(player))) {
                nanny.feel(NannyEntity.Mood.HAPPY, 60);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
