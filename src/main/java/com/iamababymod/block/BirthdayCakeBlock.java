package com.iamababymod.block;

import com.mojang.serialization.MapCodec;
import com.iamababymod.diaper.DiaperLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Праздничный торт на подставке: сперва задуть свечки и загадать желание, потом семь кусочков. */
public class BirthdayCakeBlock extends CozyBlock {
    public static final MapCodec<BirthdayCakeBlock> CODEC = simpleCodec(BirthdayCakeBlock::new);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final IntegerProperty BITES = BlockStateProperties.BITES;
    /** Огоньки: пять свечек, в долях блока. */
    private static final double[][] FLAMES = {{0.5, 0.5}, {0.33, 0.36}, {0.67, 0.36}, {0.33, 0.64}, {0.67, 0.64}};

    public BirthdayCakeBlock(Properties properties) {
        super(properties, box(1, 0, 1, 15, 13, 15));
        registerDefaultState(defaultBlockState().setValue(LIT, true).setValue(BITES, 0));
    }

    @Override
    protected MapCodec<BirthdayCakeBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LIT, BITES);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isSolid();
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState other, net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        return side == Direction.DOWN && !canSurvive(state, level, pos) ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState() : super.updateShape(state, side, other, level, pos, otherPos);
    }

    /** Огнивом свечки можно зажечь снова, пока торт целый. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.is(Items.FLINT_AND_STEEL) && !state.getValue(LIT) && state.getValue(BITES) == 0) {
            if (!level.isClientSide) {
                level.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1, 1);
                stack.hurtAndBreak(1, player, net.minecraft.world.entity.LivingEntity.getSlotForHand(hand));
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(LIT)) {
            if (level instanceof ServerLevel server) {
                blow(server, pos, state);
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0));
                player.addEffect(new MobEffectInstance(MobEffects.LUCK, 6000, 0));
                DiaperLogic.say((ServerPlayer) player, Component.translatable("message.iamababymod.wish"));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!player.canEat(false)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            player.getFoodData().eat(4, 0.4F);
            level.playSound(null, pos, SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.7F, 1.2F);
            int bites = state.getValue(BITES);
            if (bites < 6) {
                level.setBlock(pos, state.setValue(BITES, bites + 1), Block.UPDATE_ALL);
            } else {
                level.removeBlock(pos, false);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public static void blow(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state.setValue(LIT, false), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.CANDLE_EXTINGUISH, SoundSource.BLOCKS, 1, 1);
        level.playSound(null, pos, SoundEvents.PLAYER_BREATH, SoundSource.BLOCKS, 0.7F, 1.6F);
        for (double[] at : FLAMES) {
            level.sendParticles(ParticleTypes.SMOKE, pos.getX() + at[0], pos.getY() + 0.98, pos.getZ() + at[1], 3, 0.02, 0.05, 0.02, 0.01);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT)) {
            for (double[] at : FLAMES) {
                level.addParticle(ParticleTypes.SMALL_FLAME, pos.getX() + at[0], pos.getY() + 0.98, pos.getZ() + at[1], 0, 0, 0);
            }
        }
    }
}
