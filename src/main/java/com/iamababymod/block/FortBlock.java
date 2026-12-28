package com.iamababymod.block;

import com.iamababymod.MyMod;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Мягкое для крепости (diaper/FortLogic): падать не больно, цвет каждый раз новый, краска красит. */
public class FortBlock extends Block {
    public FortBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(Look.PROPERTY, Look.PINK));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(Look.PROPERTY);
    }

    /** Подушки ложатся вперемешку, чтобы крепость сразу получалась пёстрой. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        return defaultBlockState().setValue(Look.PROPERTY, Look.values()[Math.floorMod(pos.getX() + pos.getY() * 2 + pos.getZ() * 3, 4)]);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        Look look = stack.getItem() instanceof DyeItem dye ? Look.of(dye.getDyeColor()) : null;
        if (look == null || look == state.getValue(Look.PROPERTY)) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (!level.isClientSide) {
            level.setBlock(pos, state.setValue(Look.PROPERTY, look), UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1, 1);
            stack.consume(1, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float distance) {
        entity.causeFallDamage(distance, 0, level.damageSources().fall());
    }

    /** Упал с высоты: пружинит. С обычного прыжка остаёшься на месте. */
    @Override
    public void updateEntityAfterFallOn(BlockGetter level, Entity entity) {
        Vec3 v = entity.getDeltaMovement();
        if (v.y < -0.5 && !entity.isSuppressingBounce()) {
            entity.setDeltaMovement(v.x, -v.y * bounce(), v.z);
        } else {
            super.updateEntityAfterFallOn(level, entity);
        }
    }

    protected double bounce() {
        return 0.55;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }

    /** Облако из Страны снов: почти батут. */
    public static class Cloud extends FortBlock {
        public Cloud(Properties properties) {
            super(properties);
        }

        @Override
        protected double bounce() {
            return 0.8;
        }
    }

    /** Плед: крыша крепости. Соседние срастаются, а по краям свисает бахрома. */
    public static class Blanket extends FortBlock {
        private static final VoxelShape SHAPE = box(0, 0, 0, 16, 1.5, 16);

        public Blanket(Properties properties) {
            super(properties);
            BlockState state = defaultBlockState();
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
            super.createBlockStateDefinition(builder);
            builder.add(PipeBlock.NORTH, PipeBlock.EAST, PipeBlock.SOUTH, PipeBlock.WEST);
        }

        public BlockState joined(BlockState state, BlockGetter level, BlockPos pos) {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                state = state.setValue(side(d), level.getBlockState(pos.relative(d)).is(this));
            }
            return state;
        }

        /** Плед одного цвета с соседним: получается одно большое полотно. */
        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            BlockState state = super.getStateForPlacement(context);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockState next = context.getLevel().getBlockState(context.getClickedPos().relative(d));
                if (next.is(this)) {
                    state = state.setValue(Look.PROPERTY, next.getValue(Look.PROPERTY));
                }
            }
            return joined(state, context.getLevel(), context.getClickedPos());
        }

        @Override
        protected BlockState updateShape(BlockState state, Direction direction, BlockState next, LevelAccessor level, BlockPos pos, BlockPos nextPos) {
            return direction.getAxis().isHorizontal() ? state.setValue(side(direction), next.is(this)) : state;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }
    }

    public static boolean soft(BlockState state) {
        return state.is(MyMod.CUSHION);
    }
}
