package com.iamababymod.item;

import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.Milestones;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** Самый странный подарок: левый носок Вселенной. Правый до сих пор ищут. ПКМ — случится что-нибудь маленькое и необъяснимое. */
public class SockItem extends LoreItem {
    public static final int WONDERS = 6, PAUSE = 100 * 20;

    public SockItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player who, InteractionHand hand) {
        ItemStack stack = who.getItemInHand(hand);
        if (who instanceof ServerPlayer player) {
            player.getCooldowns().addCooldown(this, PAUSE);
            wonder(player, player.getRandom().nextInt(WONDERS));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    public static void wonder(ServerPlayer player, int which) {
        ServerLevel level = player.serverLevel();
        switch (which) {
            case 0 -> { // Вселенная ненадолго отпустила
                player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 50, 0));
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 400, 0));
            }
            case 1 -> { // все вокруг подпрыгнули
                for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(14), Mob::onGround)) {
                    mob.setDeltaMovement(mob.getDeltaMovement().add(0, 0.55, 0));
                    mob.hurtMarked = true;
                    level.sendParticles(ParticleTypes.NOTE, mob.getX(), mob.getY() + mob.getBbHeight() + 0.3, mob.getZ(), 1, 0, 0, 0, 1);
                }
            }
            case 2 -> { // печеньковый дождик
                for (int i = 0; i < 5; i++) {
                    ItemEntity cookie = new ItemEntity(level, player.getX() + level.random.nextGaussian(), player.getY() + 4, player.getZ() + level.random.nextGaussian(), new ItemStack(Items.COOKIE));
                    cookie.setPickUpDelay(15);
                    level.addFreshEntity(cookie);
                }
            }
            case 3 -> { // звёзды днём
                level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 2.5, player.getZ(), 90, 4, 1.6, 4, 0.01);
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1200, 0));
            }
            case 4 -> player.addEffect(new MobEffectInstance(MyMod.GIGGLES, 400, 0));
            default -> player.addEffect(new MobEffectInstance(MobEffects.LUCK, 6000, 1));
        }
        player.displayClientMessage(Component.translatable("message.iamababymod.sock." + which), true);
        DiaperLogic.play(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.7F + which * 0.15F);
        level.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1.2, player.getZ(), 30, 0.4, 0.5, 0.4, 0.4);
        Milestones.award(player, "sock", "done");
    }
}
