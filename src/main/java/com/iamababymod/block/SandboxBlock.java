package com.iamababymod.block;

import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.Milestones;
import com.iamababymod.diaper.Phrases;
import com.iamababymod.entity.Story;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Песочница: соседние срастаются, щелчок лепит куличик, пятый щелчок устраивает «бух». */
public class SandboxBlock extends Block {
    public static final IntegerProperty CAKES = IntegerProperty.create("cakes", 0, 4);
    private static final VoxelShape SAND = box(0, 0, 0, 16, 5, 16);

    public SandboxBlock(Properties properties) {
        super(properties);
        BlockState state = stateDefinition.any().setValue(Look.PROPERTY, Look.PINK).setValue(CAKES, 0);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            state = state.setValue(side(d), false);
        }
        registerDefaultState(state);
    }

    private static BooleanProperty side(Direction d) {
        return PipeBlock.PROPERTY_BY_DIRECTION.get(d);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(Look.PROPERTY, CAKES, PipeBlock.NORTH, PipeBlock.EAST, PipeBlock.SOUTH, PipeBlock.WEST);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState();
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockState next = context.getLevel().getBlockState(context.getClickedPos().relative(d));
            if (next.is(this)) {
                state = state.setValue(side(d), true).setValue(Look.PROPERTY, next.getValue(Look.PROPERTY));
            }
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState next, LevelAccessor level, BlockPos pos, BlockPos nextPos) {
        return direction.getAxis().isHorizontal() ? state.setValue(side(direction), next.is(this)) : state;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SAND;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return NurseryBlock.paint(stack, state, level, pos, player) ? ItemInteractionResult.sidedSuccess(level.isClientSide)
                : super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isPassenger()) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer server) {
            int cakes = state.getValue(CAKES) == 4 ? 0 : state.getValue(CAKES) + 1;
            level.setBlock(pos, state.setValue(CAKES, cakes), Block.UPDATE_ALL);
            level.playSound(null, pos, cakes == 0 ? SoundEvents.SAND_BREAK : SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 0.9F, cakes == 0 ? 0.8F : 1 + cakes * 0.1F);
            server.serverLevel().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()),
                    pos.getX() + 0.5, pos.getY() + 0.45, pos.getZ() + 0.5, cakes == 0 ? 40 : 10, 0.3, 0.1, 0.3, 0.05);
            if (cakes == 0) {
                DiaperLogic.say(server, Phrases.random("sand_boom", server.getRandom()));
            } else if (cakes == 4) {
                DiaperLogic.say(server, Phrases.random("sand_four", server.getRandom()));
                Milestones.award(server, "sand", "done");
                Story.set(server, "sand");
            } else if (cakes == 1) {
                DiaperLogic.say(server, Phrases.random("sand_cake", server.getRandom()));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, net.minecraft.world.entity.Entity entity, float distance) {
        entity.causeFallDamage(distance, 0.4F, level.damageSources().fall());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }
}
