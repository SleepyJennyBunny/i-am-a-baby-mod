package com.iamababymod.item;

import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.Phrases;
import com.iamababymod.entity.Story;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Присыпка и крем: один щелчок, облачко — готово. */
public abstract class CareItem extends LoreItem {
    protected CareItem(Properties properties) {
        super(properties);
    }

    protected abstract int pause();

    protected abstract void apply(ServerPlayer player);

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer server) {
            apply(server);
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        }
        player.getCooldowns().addCooldown(this, pause());
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** Присыпка: белое облако, в котором монстры теряют тебя из виду. И апчхи. */
    public static class Powder extends CareItem {
        public Powder(Properties properties) {
            super(properties);
        }

        @Override
        protected int pause() {
            return 300;
        }

        @Override
        protected void apply(ServerPlayer player) {
            player.serverLevel().sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 1, player.getZ(), 60, 0.7, 0.6, 0.7, 0.03);
            player.serverLevel().sendParticles(ParticleTypes.WHITE_ASH, player.getX(), player.getY() + 1.6, player.getZ(), 60, 0.8, 0.5, 0.8, 0.05);
            DiaperLogic.play(player, MyMod.SOUND_PUFF.get(), 0.9F, 1.1F);
            DiaperLogic.play(player, SoundEvents.PANDA_SNEEZE, 0.6F, 1.5F);
            for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(16), m -> m.getTarget() == player)) {
                mob.setTarget(null);
            }
            player.addEffect(new MobEffectInstance(MyMod.SAFE_ZONE, 80));
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200));
            DiaperLogic.say(player, Phrases.random("powder", player.getRandom()));
            Story.set(player, "powder");
        }
    }

    /** Крем для щёчек: три минуты не мёрзнешь. */
    public static class Cream extends CareItem {
        public Cream(Properties properties) {
            super(properties);
        }

        @Override
        protected int pause() {
            return 40;
        }

        @Override
        protected void apply(ServerPlayer player) {
            player.addEffect(new MobEffectInstance(MyMod.CREAMY, 3 * DiaperLogic.MINUTE));
            DiaperLogic.play(player, SoundEvents.HONEY_BLOCK_PLACE, 0.6F, 1.5F);
            player.serverLevel().sendParticles(ParticleTypes.HEART, player.getX(), player.getEyeY(), player.getZ(), 3, 0.3, 0.1, 0.3, 0.02);
            DiaperLogic.say(player, Phrases.random("cream", player.getRandom()));
            Story.set(player, "cream");
        }
    }
}
