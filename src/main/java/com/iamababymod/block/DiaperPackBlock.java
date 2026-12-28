package com.iamababymod.block;

import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import com.mojang.serialization.MapCodec;
import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperDesign;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.item.DiaperItem;
import com.iamababymod.item.DiaperPackItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class DiaperPackBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<DiaperPackBlock> CODEC = simpleCodec(DiaperPackBlock::new);
    public static final IntegerProperty FILL = IntegerProperty.create("fill", 1, 4);
    public static final EnumProperty<DiaperDesign.Pattern> PATTERN = EnumProperty.create("pattern", DiaperDesign.Pattern.class);

    public DiaperPackBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(FILL, 3).setValue(PATTERN, DiaperDesign.Pattern.CLOUDS));
    }

    @Override
    protected MapCodec<DiaperPackBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, FILL, PATTERN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        ItemStack stack = context.getItemInHand();
        return looks(defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()),
                DiaperPackItem.count(stack), DiaperDesign.pattern(stack));
    }

    /** Вид пачки: сколько в ней осталось и какой на ней рисунок. */
    static BlockState looks(BlockState state, int count, DiaperDesign.Pattern pattern) {
        return state.setValue(FILL, DiaperPackItem.fill(count)).setValue(PATTERN, pattern);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        DiaperDesign.Pattern p = state.getValue(PATTERN);
        boolean ns = state.getValue(FACING).getAxis() == Direction.Axis.Z;
        double x = (ns ? p.width : p.depth) / 2, z = (ns ? p.depth : p.width) / 2;
        return box(8 - x, 0, 8 - z, 8 + x, p.height, 8 + z);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DiaperPackBlockEntity(pos, state);
    }

    /** Пустая рука: взять один подгузник. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof DiaperPackBlockEntity pack) {
            DiaperLogic.give(player, DiaperDesign.withLook(new ItemStack(MyMod.DIAPER.get()), pack.getColor(), pack.getHero()));
            DiaperLogic.play(player, MyMod.SOUND_CRINKLE.get(), 0.6F, 1.1F);
            if (pack.getCount() <= 1) {
                level.removeBlock(pos, false);
            } else {
                pack.setCount(pack.getCount() - 1);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Подгузник в руке: положить обратно. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!(stack.getItem() instanceof DiaperItem)) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof DiaperPackBlockEntity pack) {
            if (pack.getColor() != DiaperDesign.colorOf(stack) || pack.getHero() != DiaperDesign.heroOf(stack)) {
                player.displayClientMessage(Component.translatable("message.iamababymod.pack_other_color"), true);
            } else if (pack.getCount() >= DiaperPackItem.CAPACITY) {
                player.displayClientMessage(Component.translatable("message.iamababymod.pack_full"), true);
            } else {
                stack.consume(1, player);
                pack.setCount(pack.getCount() + 1);
                DiaperLogic.play(player, MyMod.SOUND_CRINKLE.get(), 0.6F, 1.1F);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        ItemStack stack = super.getCloneItemStack(level, pos, state);
        if (level.getBlockEntity(pos) instanceof DiaperPackBlockEntity pack) {
            stack.applyComponents(pack.collectComponents());
        }
        return stack;
    }
}
