package com.iamababymod.item;

import com.iamababymod.MyMod;
import com.iamababymod.entity.NannyEntity;
import com.iamababymod.entity.PillowShot;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Подушка для подушечных боёв: не ранит, зато отбрасывает, и летят перья. ПКМ бросает. Удар по знакомой няне начинает бой. */
public class PillowItem extends Item {
    public PillowItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, net.minecraft.world.entity.Entity entity) {
        if (!(entity instanceof LivingEntity target)) {
            return false;
        }
        if (player.level() instanceof ServerLevel && player.getAttackStrengthScale(0.5F) > 0.7F) {
            bonk(target, player.position(), 0.7);
            if (target instanceof NannyEntity nanny && player instanceof ServerPlayer who) {
                nanny.pillow().hit(who);
            }
        }
        player.resetAttackStrengthTicker();
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SNOWBALL_THROW, player.getSoundSource(), 0.6F, 0.7F);
        player.getCooldowns().addCooldown(this, 12);
        if (!level.isClientSide) {
            PillowShot shot = new PillowShot(level, player);
            shot.setItem(stack.copyWithCount(1));
            shot.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, 1.1F, 1);
            level.addFreshEntity(shot);
        }
        stack.consume(1, player);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** Мягкий «бонк»: толчок без урона. */
    public static void bonk(LivingEntity target, Vec3 from, double strength) {
        target.knockback(strength, from.x - target.getX(), from.z - target.getZ());
        target.hurtMarked = true;
        if (target.level() instanceof ServerLevel level) {
            level.playSound(null, target.getX(), target.getY(), target.getZ(), MyMod.SOUND_BONK.get(), target.getSoundSource(), 0.8F, 0.95F + level.random.nextFloat() * 0.15F);
            feathers(level, target.getEyePosition(), 10);
        }
    }

    public static void feathers(ServerLevel level, Vec3 at, int count) {
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.FEATHER)), at.x, at.y, at.z, count, 0.3, 0.2, 0.3, 0.1);
    }
}
