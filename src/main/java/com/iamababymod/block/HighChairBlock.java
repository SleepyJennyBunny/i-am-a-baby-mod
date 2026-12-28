package com.iamababymod.block;

import com.mojang.serialization.MapCodec;
import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.Milestones;
import com.iamababymod.diaper.Phrases;
import com.iamababymod.entity.SeatEntity;
import com.iamababymod.entity.Story;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Стульчик со столиком: кладёшь на столик еду, садишься и ешь сам. За столом сытнее. */
public class HighChairBlock extends NurseryBlock {
    public static final MapCodec<HighChairBlock> CODEC = simpleCodec(HighChairBlock::new);
    public static final int BITES = 4;

    public HighChairBlock(Properties properties) {
        super(properties, box(1, 0, 1, 15, 17, 15));
    }

    @Override
    protected MapCodec<HighChairBlock> codec() {
        return CODEC;
    }

    private static boolean edible(ItemStack stack, Player player) {
        return stack.getFoodProperties(player) != null || stack.is(MyMod.BABY_BOTTLE);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof Entity chair && chair.tray.isEmpty() && edible(stack, player)) {
            if (!level.isClientSide) {
                chair.setTray(stack.consumeAndReturn(1, player));
                level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.5F, 1.5F);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof Entity chair)) {
            return InteractionResult.PASS;
        }
        boolean mine = player.getVehicle() instanceof SeatEntity seat && seat.home().equals(pos);
        if (player instanceof ServerPlayer server) {
            if (mine) {
                act(server, chair);
            } else if (player.isShiftKeyDown()) {
                DiaperLogic.give(server, chair.tray);
                chair.setTray(ItemStack.EMPTY);
            } else if (!player.isPassenger() && SeatEntity.sit(server, pos, state)) {
                DiaperLogic.say(server, Phrases.random(chair.tray.isEmpty() ? "chair_empty" : "chair_start", server.getRandom()));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Щелчок сидящего: положить еду из руки, если столик пуст, иначе откусить. */
    public static void act(ServerPlayer player, Entity chair) {
        ItemStack held = player.getMainHandItem();
        if (chair.tray.isEmpty() && edible(held, player)) {
            chair.setTray(held.consumeAndReturn(1, player));
            player.level().playSound(null, chair.getBlockPos(), SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.5F, 1.5F);
            return;
        }
        bite(player, chair);
    }

    /** Один «ам». Пустой столик — стучим ладошками. */
    public static void bite(ServerPlayer player, Entity chair) {
        Level level = player.level();
        BlockPos pos = chair.getBlockPos();
        if (chair.tray.isEmpty()) {
            level.playSound(null, pos, MyMod.SOUND_TRAY.get(), SoundSource.PLAYERS, 0.8F, 0.9F + player.getRandom().nextFloat() * 0.3F);
            DiaperLogic.say(player, Phrases.random("chair_bang", player.getRandom()));
            return;
        }
        FoodProperties food = chair.tray.getFoodProperties(player);
        if (food != null && !player.canEat(food.canAlwaysEat()) && !player.isCreative()) {
            DiaperLogic.say(player, Phrases.random("chair_full", player.getRandom()));
            return;
        }
        Vec3 at = trayTop(chair);
        player.serverLevel().sendParticles(new ItemParticleOption(ParticleTypes.ITEM, chair.tray), at.x, at.y + 0.15, at.z, 7, 0.12, 0.08, 0.12, 0.06);
        boolean drink = chair.tray.is(MyMod.BABY_BOTTLE);
        level.playSound(null, pos, drink ? SoundEvents.GENERIC_DRINK : SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.6F, 0.95F + player.getRandom().nextFloat() * 0.25F);
        if (++chair.bites < BITES) {
            chair.changed();
            return;
        }
        ItemStack meal = chair.tray;
        chair.setTray(ItemStack.EMPTY);
        ItemStack left = meal.copy().finishUsingItem(level, player);
        if (!left.isEmpty() && !ItemStack.isSameItem(left, meal)) {
            chair.setTray(ItemStack.EMPTY);
            DiaperLogic.give(player, left);
        }
        player.getFoodData().eat(1, 2); // за столом сытнее
        DiaperLogic.say(player, Phrases.random("chair_done", player.getRandom()));
        player.serverLevel().sendParticles(ParticleTypes.HEART, at.x, at.y + 0.6, at.z, 4, 0.3, 0.2, 0.3, 0.02);
        Milestones.award(player, "chair", "done");
        Story.set(player, "chair");
    }

    private static Vec3 trayTop(Entity chair) {
        var front = chair.getBlockState().getValue(FACING).getStepX();
        var side = chair.getBlockState().getValue(FACING).getStepZ();
        return Vec3.atBottomCenterOf(chair.getBlockPos()).add(front * 0.42, 1.12, side * 0.42);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof Entity chair && !chair.tray.isEmpty()) {
            Block.popResource(level, pos, chair.tray);
        }
        super.onRemove(state, level, pos, next, moved);
    }
}
