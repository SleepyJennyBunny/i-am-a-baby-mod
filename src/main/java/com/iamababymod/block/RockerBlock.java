package com.iamababymod.block;

import com.mojang.serialization.MapCodec;
import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.Phrases;
import com.iamababymod.entity.SeatEntity;
import com.iamababymod.entity.Story;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/** Качалка: ложишься сам, кнопки меняют скорость и мелодию. Сиденье рисует client/RockerRenderer. */
public class RockerBlock extends CozyBlock implements EntityBlock {
    /** Виды; рисунки в tools/gen_data.py, раздел «Качалка». */
    public enum Kind {
        MIDNIGHT, BUNNY, BEAR, DINO, KITTY, CLOUD;

        public String id() {
            return "rocker_" + key();
        }

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }

        @Nullable
        public static Kind of(DyeColor dye) {
            return switch (dye) {
                case BLACK, GRAY, BROWN -> MIDNIGHT;
                case PINK, RED -> BUNNY;
                case LIGHT_BLUE, BLUE, CYAN -> BEAR;
                case LIME, GREEN -> DINO;
                case PURPLE, MAGENTA -> KITTY;
                default -> CLOUD;
            };
        }
    }

    public static final int SPEEDS = 3;
    /** Сиденье качается вокруг ножки на этой высоте, в блоках. */
    public static final float PIVOT = 0.5F;
    private static final float[] SWING = {0, 4, 7, 10};
    private static final float[] PERIOD = {80, 80, 58, 38};
    /** Пустая качалка сама выключается через минуту. */
    private static final int IDLE = 1200;

    /** Мелодии: шаг в тиках и ноты блока (0..24), -1 — пауза. Сочинены для мода. */
    private record Tune(int step, int bar, int[] notes, int[] bass) {}

    private static final Tune[] TUNES = {
        new Tune(5, 6, new int[] {10, -1, 13, 18, -1, 13, 15, -1, 13, 10, -1, -1, 8, -1, 11, 15, -1, 11, 13, -1, -1, -1, -1, -1,
                10, -1, 13, 18, -1, 20, 22, -1, 20, 18, -1, 15, 13, -1, 11, 10, -1, 8, 6, -1, -1, -1, -1, -1}, new int[] {6, 11, 8, 13, 6, 11, 13, 6}),
        new Tune(4, 8, new int[] {6, 10, 13, 18, 17, 13, 10, 13, 15, 11, 15, 18, 20, 18, 15, -1, 13, 10, 13, 17, 20, 17, 13, 11, 10, -1, 8, -1, 6, -1, -1, -1},
                new int[] {6, 11, 13, 6}),
        new Tune(7, 8, new int[] {22, -1, 18, -1, 20, 15, -1, 13, 18, -1, 15, 13, -1, 10, -1, -1, 13, 15, 18, -1, 20, -1, 22, -1, 18, -1, -1, 15, 13, -1, -1, -1},
                new int[] {6, 15, 11, 13}),
    };
    public static final int TUNE_COUNT = TUNES.length;

    private final Kind kind;

    public RockerBlock(Kind kind, Properties properties) {
        super(properties, box(0, 0, 0, 16, 18, 16));
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return simpleCodec(p -> new RockerBlock(kind, p));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new NurseryBlock.Entity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return (l, pos, s, entity) -> {
            if (entity instanceof NurseryBlock.Entity rocker) {
                if (l instanceof ServerLevel server) {
                    serverTick(server, pos, rocker);
                } else {
                    swing(rocker);
                }
            }
        };
    }

    /** Плавно разгоняется и плавно затихает. */
    private static void swing(NurseryBlock.Entity rocker) {
        rocker.angleOld = rocker.angle;
        rocker.power += (SWING[rocker.speed] - rocker.power) * 0.04F;
        rocker.rate += (Mth.TWO_PI / PERIOD[rocker.speed] - rocker.rate) * 0.06F;
        rocker.phase = (rocker.phase + rocker.rate) % Mth.TWO_PI;
        rocker.angle = rocker.power < 0.05F ? 0 : Mth.sin(rocker.phase) * rocker.power;
    }

    public static void serverTick(ServerLevel level, BlockPos pos, NurseryBlock.Entity rocker) {
        if (rocker.speed == 0 && rocker.tune == 0) {
            rocker.idle = rocker.time = 0;
            return;
        }
        rocker.idle = rocker.time % 20 != 0 ? rocker.idle : occupied(level, pos) ? 0 : rocker.idle + 20;
        if (rocker.idle >= IDLE) {
            rocker.speed = rocker.tune = 0;
            rocker.changed();
            return;
        }
        if (rocker.tune > 0) {
            Tune tune = TUNES[rocker.tune - 1];
            if (rocker.time % tune.step == 0) {
                int at = rocker.time / tune.step % tune.notes.length;
                note(level, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), tune.notes[at], 0.35F);
                if (at % tune.bar == 0) {
                    note(level, pos, SoundEvents.NOTE_BLOCK_HARP.value(), tune.bass[at / tune.bar % tune.bass.length], 0.3F);
                }
                if (at % 4 == 0 && tune.notes[at] >= 0) {
                    level.sendParticles(ParticleTypes.NOTE, pos.getX() + 0.5, pos.getY() + 2.3, pos.getZ() + 0.5, 0, tune.notes[at] / 24.0, 0, 0, 1);
                }
            }
        }
        rocker.time++;
    }

    private static void note(ServerLevel level, BlockPos pos, net.minecraft.sounds.SoundEvent sound, int note, float volume) {
        if (note >= 0) {
            level.playSound(null, pos, sound, SoundSource.RECORDS, volume, (float) Math.pow(2, (note - 12) / 12.0));
        }
    }

    private static boolean occupied(Level level, BlockPos pos) {
        return !level.getEntitiesOfClass(SeatEntity.class, new AABB(pos)).isEmpty()
                || level.getBlockState(pos).getBlock() instanceof CarouselBlock && CarouselBlock.seats(level, pos).stream().anyMatch(net.minecraft.world.entity.Entity::isVehicle);
    }

    // ---- Кнопки ----

    public static void press(ServerPlayer player, NurseryBlock.Entity rocker, boolean music) {
        ServerLevel level = player.serverLevel();
        BlockPos pos = rocker.getBlockPos();
        Component said;
        if (music) {
            rocker.tune = (rocker.tune + 1) % (TUNE_COUNT + 1);
            rocker.time = 0;
            said = Component.translatable("message.iamababymod.rocker_tune", Component.translatable("message.iamababymod.rocker_tune." + rocker.tune));
        } else {
            rocker.speed = (rocker.speed + 1) % (SPEEDS + 1);
            said = rocker.speed == SPEEDS ? Phrases.random("rocker_fast", player.getRandom())
                    : Component.translatable("message.iamababymod.rocker_speed", Component.translatable("message.iamababymod.rocker_speed." + rocker.speed));
            if (rocker.speed == SPEEDS && player.getVehicle() instanceof SeatEntity) {
                Story.set(player, "rocker_fast");
            }
        }
        rocker.idle = 0;
        rocker.changed();
        level.playSound(null, pos, SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.4F, music ? 1.8F : 1.4F + rocker.speed * 0.1F);
        DiaperLogic.say(player, said);
    }

    /** Есть ли место для макушки: она оказывается чуть позади блока, на полтора блока выше пола. */
    public static boolean roomy(Level level, BlockPos pos, BlockState state) {
        Direction back = state.getValue(FACING).getOpposite();
        double x = pos.getX() + 0.5 + back.getStepX() * SeatEntity.LYING_BACK, z = pos.getZ() + 0.5 + back.getStepZ() * SeatEntity.LYING_BACK;
        return level.noCollision(new AABB(x - 0.3, pos.getY() + 1.2, z - 0.3, x + 0.3, pos.getY() + 1.9, z + 0.3));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof NurseryBlock.Entity rocker) {
            double y = hit.getLocation().y - pos.getY();
            if (player.isPassenger()) {
                return InteractionResult.CONSUME;
            }
            if (y < 0.4 || player.isShiftKeyDown()) { // нажал на панельку: левая половина — скорость, правая — мелодия
                Direction right = state.getValue(FACING).getCounterClockWise();
                double side = (hit.getLocation().x - pos.getX() - 0.5) * right.getStepX() + (hit.getLocation().z - pos.getZ() - 0.5) * right.getStepZ();
                press(server, rocker, side > 0);
            } else if (!roomy(level, pos, state)) {
                DiaperLogic.say(server, Phrases.random("rocker_low", server.getRandom()));
            } else if (SeatEntity.sit(server, pos, state)) {
                if (rocker.speed == 0) {
                    rocker.speed = 1;
                }
                rocker.idle = 0;
                rocker.changed();
                DiaperLogic.say(server, Phrases.random("rocker_start", server.getRandom()));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Краска превращает качалку в другой вид. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        Kind next = stack.getItem() instanceof DyeItem dye ? Kind.of(dye.getDyeColor()) : kind;
        if (next == kind) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (level instanceof ServerLevel server) {
            int speed = 0, tune = 0;
            if (level.getBlockEntity(pos) instanceof NurseryBlock.Entity old) {
                speed = old.speed;
                tune = old.tune;
            }
            level.setBlock(pos, MyMod.ROCKERS.get(next).get().defaultBlockState().setValue(FACING, state.getValue(FACING)), UPDATE_ALL);
            if (level.getBlockEntity(pos) instanceof NurseryBlock.Entity fresh) {
                fresh.speed = speed;
                fresh.tune = tune;
                fresh.changed();
            }
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1, 1);
            server.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.3, pos.getZ() + 0.5, 10, 0.5, 0.4, 0.5, 0);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}
