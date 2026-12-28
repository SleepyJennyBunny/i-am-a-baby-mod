package com.iamababymod.block;

import com.mojang.serialization.MapCodec;
import com.iamababymod.MyMod;
import com.iamababymod.diaper.Phrases;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Домашние вещи: ПКМ включает и выключает. Няня возится с ними по дому (entity/NannyRoutine). */
public class HomeBlock extends CozyBlock {
    public enum Kind {
        STOVE("stove", 7), SINK("sink", 0), WASHER("washer", 0), IRONING("ironing_board", 0), LAMP("floor_lamp", 14), CABINET("cabinet", 0);

        public final String id;
        public final int light;

        Kind(String id, int light) {
            this.id = id;
            this.light = light;
        }
    }

    public static final BooleanProperty RUN = BlockStateProperties.LIT;
    /** Сколько тактов стирает машинка. */
    public static final int WASH = 400;

    public final Kind kind;

    public HomeBlock(Properties properties, Kind kind) {
        super(properties, switch (kind) {
            case LAMP -> box(4, 0, 4, 12, 16, 12);
            case IRONING -> box(1, 0, 4, 15, 14, 12);
            case CABINET -> box(0, 0, 1, 16, 12, 16);
            default -> box(0, 0, 0, 16, 16, 16);
        });
        this.kind = kind;
        registerDefaultState(defaultBlockState().setValue(RUN, false));
    }

    @Override
    protected MapCodec<HomeBlock> codec() {
        return simpleCodec(p -> new HomeBlock(p, kind));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(RUN);
    }

    /** Из крана наливается вода. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack full = kind != Kind.SINK ? ItemStack.EMPTY : stack.is(Items.BUCKET) ? new ItemStack(Items.WATER_BUCKET)
                : stack.is(Items.GLASS_BOTTLE) ? PotionContents.createItemStack(Items.POTION, Potions.WATER) : ItemStack.EMPTY;
        if (full.isEmpty()) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (!level.isClientSide) {
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, full));
            level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.7F, 1.3F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (kind == Kind.CABINET) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            run(server, pos, !state.getValue(RUN));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Включить или выключить. Утюг пшикает и сам остывает, машинка сама достирывает. */
    public void run(ServerLevel level, BlockPos pos, boolean on) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(this) || state.getValue(RUN) == on) {
            return;
        }
        level.setBlock(pos, state.setValue(RUN, on), Block.UPDATE_ALL);
        if (kind == Kind.WASHER || kind == Kind.IRONING) {
            if (on) {
                level.scheduleTick(pos, this, kind == Kind.WASHER ? WASH : 40);
            }
        }
        SoundEvent sound = switch (kind) {
            case STOVE -> on ? SoundEvents.FLINTANDSTEEL_USE : SoundEvents.FIRE_EXTINGUISH;
            case SINK -> on ? SoundEvents.BUCKET_EMPTY : SoundEvents.LEVER_CLICK;
            case WASHER -> on ? SoundEvents.BARREL_CLOSE : SoundEvents.BARREL_OPEN;
            case IRONING -> on ? SoundEvents.FIRE_EXTINGUISH : SoundEvents.LEVER_CLICK;
            default -> SoundEvents.LEVER_CLICK;
        };
        level.playSound(null, pos, sound, SoundSource.BLOCKS, 0.35F, on ? 1.5F : 1.3F);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(RUN) || level.getBlockTicks().hasScheduledTick(pos, this)) {
            return;
        }
        run(level, pos, false);
        if (kind == Kind.WASHER) {
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.7F, 1.7F);
            if (random.nextInt(4) == 0) { // старая загадка
                level.getPlayers(p -> p.distanceToSqr(pos.getCenter()) < 64).forEach(p -> p.displayClientMessage(Phrases.random("washer_sock", random), true));
            }
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(RUN)) {
            return;
        }
        Vec3 front = Vec3.atLowerCornerOf(state.getValue(FACING).getNormal());
        double x = pos.getX() + 0.5, y = pos.getY(), z = pos.getZ() + 0.5;
        switch (kind) {
            case STOVE -> {
                puff(level, ParticleTypes.CLOUD, x - 0.2 + random.nextDouble() * 0.4, y + 1.35, z - 0.1 + random.nextDouble() * 0.2, 0.05);
                hum(level, pos, SoundEvents.CAMPFIRE_CRACKLE, 0.5F, 1.3F, random, 12);
            }
            case SINK -> {
                puff(level, ParticleTypes.SPLASH, x + front.x * 0.05, y + 1.02, z + front.z * 0.05, 0);
                hum(level, pos, SoundEvents.WATER_AMBIENT, 0.25F, 1.7F, random, 10);
            }
            case WASHER -> {
                puff(level, ParticleTypes.BUBBLE_POP, x + front.x * 0.55 + (random.nextDouble() - 0.5) * 0.4, y + 0.5 + random.nextDouble() * 0.5, z + front.z * 0.55 + (random.nextDouble() - 0.5) * 0.4, 0.04);
                hum(level, pos, SoundEvents.BOAT_PADDLE_WATER, 0.3F, 0.8F, random, 5);
            }
            case IRONING -> puff(level, ParticleTypes.CLOUD, x, y + 1.05, z, 0.04);
            default -> { }
        }
    }

    private static void puff(Level level, ParticleOptions what, double x, double y, double z, double up) {
        level.addParticle(what, x, y, z, 0, up, 0);
    }

    private static void hum(Level level, BlockPos pos, SoundEvent sound, float volume, float pitch, RandomSource random, int rare) {
        if (random.nextInt(rare) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, sound, SoundSource.BLOCKS, volume, pitch, false);
        }
    }

    @Nullable
    public static Kind kindAt(Level level, BlockPos pos) {
        return level.getBlockState(pos).getBlock() instanceof HomeBlock home ? home.kind : null;
    }
}
