package com.iamababymod.block;

import com.mojang.serialization.MapCodec;
import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.Milestones;
import com.iamababymod.diaper.Phrases;
import com.iamababymod.entity.NannyEntity;
import com.iamababymod.entity.Story;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Снеговик: три кома друг на друга, потом уголёк, морковка и шарф из любой шерсти. */
public class SnowmanBlock extends CozyBlock {
    public static final MapCodec<SnowmanBlock> CODEC = simpleCodec(SnowmanBlock::new);
    public static final IntegerProperty BALLS = IntegerProperty.create("balls", 1, 3);
    public static final BooleanProperty COAL = BooleanProperty.create("coal"), NOSE = BooleanProperty.create("nose"), SCARF = BooleanProperty.create("scarf");
    private static final VoxelShape LOW = box(1, 0, 1, 15, 11, 15), MIDDLE = Shapes.or(LOW, box(3, 11, 3, 13, 19, 13)), TALL = Shapes.or(MIDDLE, box(4, 19, 4, 12, 24, 12));

    public SnowmanBlock(Properties properties) {
        super(properties, LOW);
        registerDefaultState(defaultBlockState().setValue(BALLS, 1).setValue(COAL, false).setValue(NOSE, false).setValue(SCARF, false).setValue(Look.PROPERTY, Look.PINK));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BALLS, COAL, NOSE, SCARF, Look.PROPERTY);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(BALLS)) {
            case 1 -> LOW;
            case 2 -> MIDDLE;
            default -> TALL;
        };
    }

    public static boolean finished(BlockState state) {
        return state.getValue(BALLS) == 3 && state.getValue(COAL) && state.getValue(NOSE) && state.getValue(SCARF);
    }

    /** Что станет со снеговиком, если дать ему эту вещь; null — ничего. */
    private static BlockState with(BlockState state, ItemStack stack) {
        boolean head = state.getValue(BALLS) == 3;
        if (stack.is(MyMod.SNOWMAN_ITEM)) {
            return head ? null : state.setValue(BALLS, state.getValue(BALLS) + 1);
        }
        if (!head) {
            return null;
        }
        if (stack.is(ItemTags.COALS)) {
            return state.getValue(COAL) ? null : state.setValue(COAL, true);
        }
        if (stack.is(Items.CARROT)) {
            return state.getValue(NOSE) ? null : state.setValue(NOSE, true);
        }
        if (stack.is(ItemTags.WOOL)) {
            DyeColor dye = DyeColor.byName(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().replace("_wool", ""), DyeColor.PINK);
            Look look = Look.of(dye) == null ? Look.PINK : Look.of(dye);
            return state.getValue(SCARF) && state.getValue(Look.PROPERTY) == look ? null : state.setValue(SCARF, true).setValue(Look.PROPERTY, look);
        }
        return null;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        BlockState next = with(state, stack);
        if (next == null) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (player instanceof ServerPlayer server) {
            SoundEvent sound = stack.is(MyMod.SNOWMAN_ITEM) ? SoundEvents.SNOW_PLACE : stack.is(ItemTags.WOOL) ? SoundEvents.WOOL_PLACE : SoundEvents.SNOW_HIT;
            stack.consume(1, player);
            level.setBlock(pos, next, UPDATE_ALL);
            level.playSound(null, pos, sound, SoundSource.BLOCKS, 1, 1);
            server.serverLevel().sendParticles(ParticleTypes.SNOWFLAKE, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 12, 0.35, 0.4, 0.35, 0.02);
            if (finished(next) && !finished(state)) {
                done(server, pos);
            } else if (!finished(next) && next.getValue(BALLS) == 3) {
                DiaperLogic.say(server, Phrases.random("snowman_needs", server.getRandom()));
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void done(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 20, 0.5, 0.6, 0.5, 0);
        level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.4F, 1.6F);
        DiaperLogic.say(player, Phrases.random("snowman_done", player.getRandom()));
        Milestones.award(player, "snowman", "done");
        Story.set(player, "snowman");
        for (NannyEntity nanny : level.getEntitiesOfClass(NannyEntity.class, player.getBoundingBox().inflate(10))) {
            nanny.play().cheer(player, "nanny_snowman");
        }
    }

    /** Готового снеговика можно обнять. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!finished(state)) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer server) {
            server.addEffect(new MobEffectInstance(MyMod.GIGGLES, 600));
            level.playSound(null, pos, SoundEvents.SNOW_STEP, SoundSource.BLOCKS, 1, 1.2F);
            server.serverLevel().sendParticles(ParticleTypes.SNOWFLAKE, pos.getX() + 0.5, pos.getY() + 1.4, pos.getZ() + 0.5, 15, 0.4, 0.4, 0.4, 0.03);
            DiaperLogic.say(server, Phrases.random("snowman_hug", server.getRandom()));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** У печки и в пустыне тает по кому за раз. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBrightness(LightLayer.BLOCK, pos) > 11 || level.getBiome(pos).value().getBaseTemperature() >= 1.5F) {
            int balls = state.getValue(BALLS);
            level.sendParticles(ParticleTypes.DRIPPING_WATER, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 15, 0.3, 0.4, 0.3, 0);
            if (balls == 1) {
                level.removeBlock(pos, false);
            } else {
                level.setBlock(pos, state.setValue(BALLS, balls - 1).setValue(COAL, false).setValue(NOSE, false).setValue(SCARF, false), UPDATE_ALL);
                if (balls == 3) { // морковку и уголёк возвращает, шарф тоже
                    drops(state).forEach(stack -> popResource(level, pos, stack));
                }
            }
        }
    }

    private static List<ItemStack> drops(BlockState state) {
        List<ItemStack> out = new java.util.ArrayList<>();
        if (state.getValue(COAL)) {
            out.add(new ItemStack(Items.COAL));
        }
        if (state.getValue(NOSE)) {
            out.add(new ItemStack(Items.CARROT));
        }
        if (state.getValue(SCARF)) {
            out.add(new ItemStack(switch (state.getValue(Look.PROPERTY)) {
                case PINK -> Items.PINK_WOOL;
                case BLUE -> Items.LIGHT_BLUE_WOOL;
                case MINT -> Items.LIME_WOOL;
                case LILAC -> Items.PURPLE_WOOL;
            }));
        }
        return out;
    }

    /** Разобрали: комья и всё, чем украшали. */
    @Override
    protected List<ItemStack> getDrops(BlockState state, net.minecraft.world.level.storage.loot.LootParams.Builder params) {
        List<ItemStack> out = drops(state);
        out.add(new ItemStack(MyMod.SNOWMAN_ITEM.get(), state.getValue(BALLS)));
        return out;
    }
}
