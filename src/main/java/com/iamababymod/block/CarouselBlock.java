package com.iamababymod.block;

import com.mojang.serialization.MapCodec;
import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.Phrases;
import com.iamababymod.entity.CarouselSeat;
import com.iamababymod.entity.Story;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/** Карусель три на три: стоит на одном блоке, четыре зверя по кругу. Зверят рисует client/NurseryRenderer, возит CarouselSeat. */
public class CarouselBlock extends NurseryBlock {
    public static final MapCodec<CarouselBlock> CODEC = simpleCodec(CarouselBlock::new);
    /** Градусов за тик на каждой скорости. */
    private static final float[] TURN = {0, 1.8F, 3.2F, 5};

    public CarouselBlock(Properties properties) {
        super(properties, box(3, 0, 3, 13, 16, 13));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    /** Нужна площадка три на три и три блока вверх. */
    public static boolean roomy(Level level, BlockPos pos) {
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 2, 1))) {
            if (!p.equals(pos) && !level.getBlockState(p).getCollisionShape(level, p).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        if (!roomy(context.getLevel(), context.getClickedPos())) {
            if (context.getPlayer() instanceof ServerPlayer player) {
                DiaperLogic.say(player, Phrases.random("carousel_room", player.getRandom()));
            }
            return null;
        }
        return super.getStateForPlacement(context);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return (l, pos, s, entity) -> {
            if (entity instanceof NurseryBlock.Entity ring) {
                spin(ring);
                if (l instanceof ServerLevel server) {
                    RockerBlock.serverTick(server, pos, ring);
                    if (server.getGameTime() % 20 == 0) {
                        animals(server, pos);
                    }
                }
            }
        };
    }

    /** Одинаково считается у сервера и у игрока: разгоняется и останавливается плавно. */
    private static void spin(NurseryBlock.Entity ring) {
        ring.rate += (TURN[ring.speed] - ring.rate) * 0.03F;
        if (ring.speed == 0 && ring.rate < 0.02F) {
            ring.rate = 0;
        }
        ring.angleOld = ring.angle;
        ring.angle += ring.rate;
        if (ring.angle >= 3600) {
            ring.angle -= 3600;
            ring.angleOld -= 3600;
        }
    }

    /** Все четыре зверя на месте? Кого нет, того зовём. */
    public static void animals(ServerLevel level, BlockPos pos) {
        boolean[] here = new boolean[CarouselSeat.COUNT];
        for (CarouselSeat seat : seats(level, pos)) {
            here[seat.slot()] = true;
        }
        for (int i = 0; i < here.length; i++) {
            if (!here[i]) {
                level.addFreshEntity(new CarouselSeat(level, pos, i));
            }
        }
    }

    public static java.util.List<CarouselSeat> seats(Level level, BlockPos pos) {
        return level.getEntitiesOfClass(CarouselSeat.class, new AABB(pos).inflate(1.6), seat -> seat.home().equals(pos));
    }

    /** Кнопки у седока: прыжок — скорость, правая кнопка — мелодия. */
    public static void press(ServerPlayer player, NurseryBlock.Entity ring, boolean faster) {
        Component said;
        if (faster) {
            ring.speed = ring.speed % RockerBlock.SPEEDS + 1;
            said = Phrases.random(ring.speed == RockerBlock.SPEEDS ? "carousel_fast" : ring.speed == 1 ? "carousel_slow" : "carousel_middle", player.getRandom());
            if (ring.speed == RockerBlock.SPEEDS) {
                Story.set(player, "carousel_fast");
            }
        } else {
            ring.tune = (ring.tune + 1) % (RockerBlock.TUNE_COUNT + 1);
            ring.time = 0;
            said = Component.translatable("message.iamababymod.rocker_tune", Component.translatable("message.iamababymod.rocker_tune." + ring.tune));
        }
        ring.idle = 0;
        ring.changed();
        player.level().playSound(null, ring.getBlockPos(), SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 0.25F, 1.8F);
        DiaperLogic.say(player, said);
    }

    /** Щелчок по столбику: сесть на ближнего свободного зверя. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isShiftKeyDown() || player.isPassenger()) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer server) {
            animals(server.serverLevel(), pos);
            seats(level, pos).stream().filter(seat -> !seat.isVehicle()).min(java.util.Comparator.comparingDouble(seat -> seat.distanceToSqr(player)))
                    .ifPresentOrElse(seat -> seat.sit(server), () -> DiaperLogic.say(server, Phrases.random("seat_taken", server.getRandom())));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
