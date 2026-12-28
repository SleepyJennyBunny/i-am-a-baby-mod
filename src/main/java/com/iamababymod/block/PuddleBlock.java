package com.iamababymod.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Лужа: появляется под дождём (WeatherLogic), в ней прыгают, а на солнышке она высыхает. */
public class PuddleBlock extends Block {
    public static final MapCodec<PuddleBlock> CODEC = simpleCodec(PuddleBlock::new);
    /** Чем больше, тем шире лужа. */
    public static final IntegerProperty SIZE = IntegerProperty.create("size", 0, 2);
    private static final VoxelShape SHAPE = box(1, 0, 1, 15, 1, 15);

    public PuddleBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(SIZE, 0));
    }

    @Override
    protected MapCodec<PuddleBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SIZE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState next, LevelAccessor level, BlockPos pos, BlockPos nextPos) {
        return direction == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, direction, next, level, pos, nextPos);
    }

    /** Дождь кончился, лужа понемногу сохнет. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.isRainingAt(pos)) {
            shrink(level, pos, state);
        }
    }

    public static void shrink(Level level, BlockPos pos, BlockState state) {
        int size = state.getValue(SIZE);
        level.setBlock(pos, size == 0 ? Blocks.AIR.defaultBlockState() : state.setValue(SIZE, size - 1), UPDATE_ALL);
    }

    /** Кто идёт по луже, тот шлёпает. Прыжки игрока считает WeatherLogic. */
    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level instanceof ServerLevel server && entity instanceof LivingEntity && entity.tickCount % 7 == 0 && entity.onGround()
                && (Math.abs(entity.getX() - entity.xOld) > 0.02 || Math.abs(entity.getZ() - entity.zOld) > 0.02 || entity.walkDist - entity.walkDistO > 0.02)) {
            server.sendParticles(ParticleTypes.SPLASH, entity.getX(), entity.getY() + 0.1, entity.getZ(), 5, 0.2, 0, 0.2, 0.05);
            level.playSound(null, pos, SoundEvents.PLAYER_SWIM, SoundSource.BLOCKS, 0.08F, 1.6F);
        }
    }
}
