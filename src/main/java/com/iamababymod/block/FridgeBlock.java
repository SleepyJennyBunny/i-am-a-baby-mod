package com.iamababymod.block;

import com.mojang.serialization.MapCodec;
import com.iamababymod.MyMod;
import com.iamababymod.diaper.Drawing;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ChestLidController;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Холодильник с ушками: внутри 27 ячеек, а на дверце шесть рисунков. Дверца — в client/FridgeRenderer. */
public class FridgeBlock extends CozyBlock implements EntityBlock {
    public static final MapCodec<FridgeBlock> CODEC = simpleCodec(FridgeBlock::new);
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    private static final VoxelShape TOP = box(0.1, 0, 0.1, 15.9, 14.5, 15.9);

    public FridgeBlock(Properties properties) {
        super(properties, box(0.1, 0, 0.1, 15.9, 16, 15.9));
        registerDefaultState(defaultBlockState().setValue(HALF, DoubleBlockHalf.LOWER).setValue(Look.PROPERTY, Look.PINK));
    }

    @Override
    protected MapCodec<FridgeBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(HALF, Look.PROPERTY);
    }

    private static boolean upper(BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.UPPER;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return upper(state) ? TOP : super.getShape(state, level, pos, context);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos above = context.getClickedPos().above();
        return above.getY() < context.getLevel().getMaxBuildHeight() && context.getLevel().getBlockState(above).canBeReplaced(context) ? super.getStateForPlacement(context) : null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return !upper(state) || level.getBlockState(pos.below()).is(this);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        if (side == (upper(state) ? Direction.DOWN : Direction.UP) && !other.is(this)) {
            return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, side, other, level, pos, otherPos);
    }

    /** Ломают верх в творческом: низ не должен выпасть предметом. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && upper(state) && level.getBlockState(pos.below()).is(this)) {
            level.destroyBlock(pos.below(), !player.isCreative(), player);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof Entity fridge) {
            Containers.dropContents(level, pos, fridge);
            fridge.drawings.forEach(d -> Block.popResource(level, pos, d.stack()));
        }
        super.onRemove(state, level, pos, next, moved);
    }

    @Nullable
    public static Entity at(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof FridgeBlock && level.getBlockEntity(upper(state) ? pos.below() : pos) instanceof Entity fridge ? fridge : null;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        Entity fridge = at(level, pos);
        if (fridge == null) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        Drawing drawing = stack.get(MyMod.DRAWING);
        if (drawing != null) {
            if (!level.isClientSide) {
                fridge.hang(drawing);
                stack.consume(1, player);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stack.getItem() instanceof DyeItem dye && Look.of(dye.getDyeColor()) != null) {
            BlockPos low = fridge.getBlockPos();
            Look look = Look.of(dye.getDyeColor());
            if (NurseryBlock.paint(stack, level.getBlockState(low), level, low, player)) {
                if (!level.isClientSide) {
                    level.setBlock(low.above(), level.getBlockState(low.above()).setValue(Look.PROPERTY, look), Block.UPDATE_ALL);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    /** ПКМ — открыть, Shift + ПКМ пустой рукой — снять последний рисунок. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        Entity fridge = at(level, pos);
        if (fridge == null) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            if (player.isSecondaryUseActive() && !fridge.drawings.isEmpty()) {
                com.iamababymod.diaper.DiaperLogic.give(player, fridge.drawings.removeLast().stack());
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 1, 1.2F);
                fridge.changed();
            } else {
                player.openMenu(fridge);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return upper(state) ? null : new Entity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide && !upper(state) ? (l, p, s, e) -> ((Entity) e).door.tickLid() : null;
    }

    /** Открыта ли дверца: сигнал идёт через блок. */
    @Override
    protected boolean triggerEvent(BlockState state, Level level, BlockPos pos, int id, int count) {
        return level.getBlockEntity(pos) instanceof Entity fridge && fridge.triggerEvent(id, count);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) {
        if (level.getBlockEntity(pos) instanceof Entity fridge && !fridge.isRemoved()) {
            fridge.openers.recheckOpeners(level, pos, state);
        }
    }

    /** Ближайший холодильник к точке. */
    @Nullable
    public static BlockPos near(Level level, BlockPos center, int radius) {
        return BlockPos.betweenClosedStream(center.offset(-radius, -4, -radius), center.offset(radius, 4, radius)).filter(p -> level.isLoaded(p) && level.getBlockEntity(p) instanceof Entity)
                .map(BlockPos::immutable).min(Comparator.comparingDouble(p -> p.distSqr(center))).orElse(null);
    }

    /** Ставит холодильник у стены рядом с точкой: в старых домиках его ещё нет. */
    @Nullable
    public static BlockPos install(ServerLevel level, BlockPos center) {
        List<BlockPos> spots = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-4, -1, -4), center.offset(4, 1, 4))) {
            spots.add(pos.immutable());
        }
        spots.sort(Comparator.comparingDouble(p -> p.distSqr(center)));
        for (BlockPos pos : spots) {
            if (!free(level, pos) || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP) || level.canSeeSky(pos)
                    || !level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).expandTowards(0, 1, 0)).isEmpty()) {
                continue;
            }
            for (Direction front : Direction.Plane.HORIZONTAL) {
                BlockPos wall = pos.relative(front.getOpposite()), step = pos.relative(front);
                if (level.getBlockState(wall).isSolidRender(level, wall) && level.getBlockState(wall.above()).isSolidRender(level, wall.above()) && free(level, step) && !byDoor(level, pos)) {
                    BlockState state = MyMod.FRIDGE.get().defaultBlockState().setValue(FACING, front);
                    level.setBlock(pos, state, Block.UPDATE_ALL);
                    level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
                    return pos;
                }
            }
        }
        return null;
    }

    private static boolean free(Level level, BlockPos pos) {
        for (BlockPos p : new BlockPos[] {pos, pos.above()}) {
            BlockState state = level.getBlockState(p);
            if (!state.isAir() && !state.is(net.minecraft.tags.BlockTags.WOOL_CARPETS)) {
                return false;
            }
        }
        return true;
    }

    private static boolean byDoor(Level level, BlockPos pos) {
        return Direction.Plane.HORIZONTAL.stream().anyMatch(d -> level.getBlockState(pos.relative(d)).is(net.minecraft.tags.BlockTags.DOORS));
    }

    public static class Entity extends BaseContainerBlockEntity {
        public static final int MAX = 6;
        private NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
        public final List<Drawing> drawings = new ArrayList<>();
        public final ChestLidController door = new ChestLidController();
        private final ContainerOpenersCounter openers = new ContainerOpenersCounter() {
            @Override
            protected void onOpen(Level level, BlockPos pos, BlockState state) {
                level.playSound(null, pos, SoundEvents.BARREL_OPEN, SoundSource.BLOCKS, 0.5F, 1.4F);
            }

            @Override
            protected void onClose(Level level, BlockPos pos, BlockState state) {
                level.playSound(null, pos, SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, 0.5F, 1.3F);
            }

            @Override
            protected void openerCountChanged(Level level, BlockPos pos, BlockState state, int before, int now) {
                level.blockEvent(pos, state.getBlock(), 1, now);
            }

            @Override
            protected boolean isOwnContainer(Player player) {
                return player.containerMenu instanceof ChestMenu menu && menu.getContainer() == Entity.this;
            }
        };

        public Entity(BlockPos pos, BlockState state) {
            super(MyMod.FRIDGE_ENTITY.get(), pos, state);
        }

        /** Свежий рисунок на дверцу; если места нет, самый старый уходит в холодильник, а то и на пол. */
        public void hang(Drawing drawing) {
            drawings.add(drawing);
            if (drawings.size() > MAX) {
                ItemStack old = drawings.removeFirst().stack();
                int slot = -1;
                for (int i = 0; i < items.size() && slot < 0; i++) {
                    slot = items.get(i).isEmpty() ? i : -1;
                }
                if (slot >= 0) {
                    items.set(slot, old);
                } else {
                    Block.popResource(level, worldPosition.relative(getBlockState().getValue(FACING)), old);
                }
            }
            level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1, 1.2F);
            changed();
        }

        private void changed() {
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }

        @Override
        public boolean triggerEvent(int id, int count) {
            if (id == 1) {
                door.shouldBeOpen(count > 0);
                return true;
            }
            return super.triggerEvent(id, count);
        }

        @Override
        public void startOpen(Player player) {
            if (!remove && !player.isSpectator()) {
                openers.incrementOpeners(player, level, worldPosition, getBlockState());
            }
        }

        @Override
        public void stopOpen(Player player) {
            if (!remove && !player.isSpectator()) {
                openers.decrementOpeners(player, level, worldPosition, getBlockState());
            }
        }

        @Override
        protected Component getDefaultName() {
            return Component.translatable("block.iamababymod.fridge");
        }

        @Override
        protected NonNullList<ItemStack> getItems() {
            return items;
        }

        @Override
        protected void setItems(NonNullList<ItemStack> items) {
            this.items = items;
        }

        @Override
        protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
            return ChestMenu.threeRows(id, inventory, this);
        }

        @Override
        public int getContainerSize() {
            return 27;
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
            super.saveAdditional(tag, provider);
            net.minecraft.world.ContainerHelper.saveAllItems(tag, items, provider);
            saveDrawings(tag);
        }

        private void saveDrawings(CompoundTag tag) {
            Drawing.CODEC.listOf().encodeStart(NbtOps.INSTANCE, List.copyOf(drawings)).result().ifPresent(list -> tag.put("Drawings", list));
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
            super.loadAdditional(tag, provider);
            items = NonNullList.withSize(27, ItemStack.EMPTY);
            net.minecraft.world.ContainerHelper.loadAllItems(tag, items, provider);
            drawings.clear();
            if (tag.contains("Drawings")) {
                Drawing.CODEC.listOf().parse(NbtOps.INSTANCE, tag.get("Drawings")).result().ifPresent(drawings::addAll);
            }
        }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider provider) {
            CompoundTag tag = new CompoundTag();
            saveDrawings(tag);
            return tag;
        }

        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }
    }
}
