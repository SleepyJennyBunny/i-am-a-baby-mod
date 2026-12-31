package com.iamababymod.item;

import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.Teeth;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Прорезыватель: зажми ПКМ и жуй. Не кончается, а от жевания понемногу вылезают зубки. */
public class TeetherItem extends LookItem {
    public static final int CHEW_TICKS = 48;
    private static final int MUNCH = 8;

    public TeetherItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int left) {
        if (!level.isClientSide && entity instanceof Player player && left % MUNCH == MUNCH / 2) {
            DiaperLogic.play(player, MyMod.SOUND_TEETHER.get(), 0.5F, 0.9F + level.random.nextFloat() * 0.3F);
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            Teeth.chew(player, level.getDayTime() / 24000);
        }
        return stack;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return CHEW_TICKS;
    }

    /** Как питьё: рука у ротика, но без крошек. */
    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    /** Глотков не слышно: жевание озвучено в onUseTick. */
    @Override
    public SoundEvent getDrinkingSound() {
        return SoundEvents.EMPTY;
    }
}
