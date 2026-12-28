package com.iamababymod.block;

import com.iamababymod.MyMod;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Кроватка с бортиками. Спится как в обычной, но у каждой своё любимое место, свои мультики и свой подарок после сна. */
public class CribBlock extends BedBlock {
    /** Порядок совпадает с темами снов в client/Dreams (там тема 0 — обычная кровать). */
    public enum Kind {
        MOON(MobEffects.NIGHT_VISION), FOREST(MobEffects.REGENERATION), SEA(MobEffects.WATER_BREATHING), ROCKET(MobEffects.SLOW_FALLING);

        public final Holder<MobEffect> gift;

        Kind(Holder<MobEffect> gift) {
            this.gift = gift;
        }

        public String id() {
            return "crib_" + name().toLowerCase(java.util.Locale.ROOT);
        }

        /** Стоит ли кроватка там, где ей нравится. */
        public boolean likes(Level level, BlockPos pos) {
            return switch (this) {
                case MOON -> level.canSeeSky(pos.above());
                case FOREST -> BlockPos.betweenClosedStream(pos.offset(-5, -1, -5), pos.offset(5, 5, 5)).anyMatch(p -> level.getBlockState(p).is(BlockTags.LEAVES));
                case SEA -> BlockPos.betweenClosedStream(pos.offset(-5, -3, -5), pos.offset(5, 2, 5)).anyMatch(p -> level.getFluidState(p).is(FluidTags.WATER));
                case ROCKET -> pos.getY() >= 90;
            };
        }
    }

    public static final BooleanProperty MOBILE = BooleanProperty.create("mobile");
    private static final VoxelShape SHAPE = Shapes.or(box(0, 0, 0, 16, 9, 16));

    public final Kind kind;

    public CribBlock(Kind kind, Properties properties) {
        super(DyeColor.WHITE, properties);
        this.kind = kind;
        registerDefaultState(defaultBlockState().setValue(MOBILE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(MOBILE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == BedPart.HEAD ? new Entity(pos, state) : null;
    }

    /** Повесить мобиль. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(MyMod.MOBILE) || state.getValue(MOBILE)) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (!level.isClientSide) {
            setMobile(level, pos, true);
            stack.consume(1, player);
            level.playSound(null, pos, MyMod.SOUND_MOBILE.get(), SoundSource.BLOCKS, 0.6F, 1);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Shift и пустая рука — снять мобиль, иначе лечь. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isShiftKeyDown() && state.getValue(MOBILE) && player.getMainHandItem().isEmpty()) {
            if (!level.isClientSide) {
                setMobile(level, pos, false);
                com.iamababymod.diaper.DiaperLogic.give(player, new ItemStack(MyMod.MOBILE.get()));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useWithoutItem(state, level, pos, player, hit);
    }

    private void setMobile(Level level, BlockPos pos, boolean on) {
        BlockState state = level.getBlockState(pos);
        BlockPos other = pos.relative(getConnectedDirection(state));
        level.setBlock(pos, state.setValue(MOBILE, on), Block.UPDATE_ALL);
        BlockState second = level.getBlockState(other);
        if (second.is(this)) {
            level.setBlock(other, second.setValue(MOBILE, on), Block.UPDATE_ALL);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }

    /** Нужна только затем, чтобы мобиль крутился (client/MobileRenderer). */
    public static class Entity extends BlockEntity {
        public Entity(BlockPos pos, BlockState state) {
            super(MyMod.CRIB_ENTITY.get(), pos, state);
        }

        @Override
        public BlockEntityType<?> getType() {
            return MyMod.CRIB_ENTITY.get();
        }
    }
}
