package com.iamababymod.block;

import com.mojang.serialization.MapCodec;
import com.iamababymod.MyMod;
import com.iamababymod.diaper.Milestones;
import com.iamababymod.diaper.Phrases;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Уютные вещи у кровати: рядом с ними засыпается быстрее (SleepLogic). */
public abstract class CozyBlock extends HorizontalDirectionalBlock {
    private final VoxelShape shape;

    protected CozyBlock(Properties properties, VoxelShape shape) {
        super(properties);
        this.shape = shape;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, java.util.List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
    }

    /** Плюшевый мишка: ПКМ — обнять. */
    public static class Teddy extends CozyBlock {
        public static final MapCodec<Teddy> CODEC = simpleCodec(Teddy::new);
        /** Ушёл охранять кроватку, на месте осталась записка. */
        public static final BooleanProperty AWAY = BooleanProperty.create("away");
        private static final VoxelShape NOTE = box(5, 0, 5, 11, 1, 11);

        public Teddy(Properties properties) {
            super(properties, box(4, 0, 4, 12, 10, 12));
            registerDefaultState(defaultBlockState().setValue(AWAY, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(AWAY);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(AWAY) ? NOTE : super.getShape(state, level, pos, context);
        }

        /** Проверяет, на посту ли ещё мишка: после перезапуска мира он просто снова сидит здесь. */
        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) {
            if (state.getValue(AWAY)) {
                if (com.iamababymod.diaper.TeddyBond.isOut(level, pos)) {
                    level.scheduleTick(pos, this, 40);
                } else {
                    com.iamababymod.entity.TeddyEntity.sitBack(level, pos);
                }
            }
        }

        @Override
        protected MapCodec<Teddy> codec() {
            return CODEC;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (state.getValue(AWAY)) {
                if (!level.isClientSide) {
                    player.displayClientMessage(Component.translatable("message.iamababymod.teddy_note"), true);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            if (level instanceof ServerLevel server) {
                com.iamababymod.diaper.TeddyBond.hugged((ServerPlayer) player);
                level.playSound(null, pos, MyMod.SOUND_TEDDY.get(), SoundSource.BLOCKS, 0.7F, 0.95F + level.random.nextFloat() * 0.2F);
                server.sendParticles(ParticleTypes.HEART, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 3, 0.25, 0.2, 0.25, 0.02);
                player.displayClientMessage(Phrases.random("teddy", level.random), true);
                Milestones.award((ServerPlayer) player, "teddy", "done");
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    /** Ночник-облачко: ПКМ — включить или выключить. */
    public static class NightLight extends CozyBlock {
        public static final MapCodec<NightLight> CODEC = simpleCodec(NightLight::new);
        public static final BooleanProperty LIT = BlockStateProperties.LIT;

        public NightLight(Properties properties) {
            super(properties, box(3, 0, 5, 13, 8, 11));
            registerDefaultState(defaultBlockState().setValue(LIT, true));
        }

        @Override
        protected MapCodec<NightLight> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(LIT);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide) {
                boolean lit = !state.getValue(LIT);
                level.setBlock(pos, state.setValue(LIT, lit), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.3F, lit ? 1.5F : 1.2F);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }
}
