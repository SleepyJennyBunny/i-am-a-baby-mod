package com.iamababymod.block;

import com.mojang.serialization.MapCodec;
import com.iamababymod.MyMod;
import com.iamababymod.diaper.Milestones;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Плазма три на два блока. Сервер помнит только, что включено и с какого такта; сами видео лежат у игроков (client/TvClient, client/TvLibrary).
 * Части: 0–2 нижний ряд, 3–5 верхний; главная — середина низа.
 */
public class TvBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<TvBlock> CODEC = simpleCodec(TvBlock::new);
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 5);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final int MAIN = 1;
    /** Встроенные мультики по порядку, файлы в assets/iamababymod/tv. */
    public static final java.util.List<String> CARTOONS = java.util.List.of("llama_drama", "gran_dillama", "llamigos", "wing_it", "glass_half");
    private static final VoxelShape Z = box(0, 0, 6, 16, 16, 10), X = box(6, 0, 0, 10, 16, 16);

    /** Открыть пульт и сыграть первый мультик: подставляет MyModClient. */
    public static Consumer<BlockPos> remote = pos -> {};
    /** Второе — зовёт ли няня: её можно попросить не включать. */
    public static java.util.function.BiConsumer<BlockPos, Boolean> starter = (pos, nanny) -> {};
    public static Consumer<Entity> watcher = tv -> {};

    public TvBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, MAIN).setValue(LIT, false));
    }

    @Override
    protected MapCodec<TvBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, LIT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? Z : X;
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, java.util.List<net.minecraft.network.chat.Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
        tooltip.add(net.minecraft.network.chat.Component.translatable(getDescriptionId() + ".desc").withStyle(net.minecraft.ChatFormatting.GRAY));
    }

    /** Где стоит часть, если главная в main. */
    private static BlockPos part(BlockPos main, Direction front, int part) {
        return main.relative(front.getClockWise(), part % 3 - 1).above(part / 3);
    }

    public static BlockPos main(BlockPos pos, BlockState state) {
        int part = state.getValue(PART);
        return pos.relative(state.getValue(FACING).getClockWise(), 1 - part % 3).below(part / 3);
    }

    @Nullable
    public static Entity at(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof TvBlock && level.getBlockEntity(main(pos, state)) instanceof Entity tv ? tv : null;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction front = context.getHorizontalDirection().getOpposite();
        for (int i = 0; i < 6; i++) {
            BlockPos pos = part(context.getClickedPos(), front, i);
            if (context.getLevel().isOutsideBuildHeight(pos) || !context.getLevel().getBlockState(pos).canBeReplaced(context)) {
                return null;
            }
        }
        return defaultBlockState().setValue(FACING, front);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        hang(level, pos, state.getValue(FACING));
    }

    public static void hang(Level level, BlockPos main, Direction front) {
        for (int i = 0; i < 6; i++) {
            level.setBlock(part(main, front, i), MyMod.TV.get().defaultBlockState().setValue(FACING, front).setValue(PART, i), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    /** Пропала соседняя часть — разбирается весь телевизор. */
    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
        BlockPos main = main(pos, state);
        for (int i = 0; i < 6; i++) {
            if (part(main, state.getValue(FACING), i).equals(otherPos) && !(other.is(this) && other.getValue(PART) == i && other.getValue(FACING) == state.getValue(FACING))) {
                return Blocks.AIR.defaultBlockState();
            }
        }
        return super.updateShape(state, side, other, level, pos, otherPos);
    }

    /** Предмет выпадает из главной части, какую бы ни сломали. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        BlockPos main = main(pos, state);
        if (!level.isClientSide && !main.equals(pos) && level.getBlockState(main).is(this)) {
            level.destroyBlock(main, !player.isCreative(), player);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    /** ПКМ — пульт, Shift + ПКМ — пауза. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        Entity tv = at(level, pos);
        if (tv == null) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            if (!player.isSecondaryUseActive()) {
                remote.accept(tv.getBlockPos());
            } else if (tv.video.isEmpty()) {
                starter.accept(tv.getBlockPos(), false);
            }
        } else if (player.isSecondaryUseActive() && !tv.video.isEmpty()) {
            tv.pause();
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == MAIN ? new Entity(pos, state) : null;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide && state.getValue(PART) == MAIN ? (l, p, s, e) -> watcher.accept((Entity) e) : null;
    }

    public static class Entity extends BlockEntity {
        /** Что включено: имя мультика или «file:имя.mp4»; пусто — выключен. */
        public String video = "";
        /** С какого такта мира идёт показ. */
        public long since;
        /** На каком такте показа стоит пауза, -1 — идёт. */
        public int paused = -1;
        /** Который это показ по счёту: повтор того же видео тоже новый. */
        public int show;
        public int volume = 7;
        /** Кто включил: его пульт и выбирает следующее. */
        @Nullable
        public UUID by;

        public Entity(BlockPos pos, BlockState state) {
            super(MyMod.TV_ENTITY.get(), pos, state);
        }

        public long at() {
            return paused >= 0 ? paused : level == null ? 0 : level.getGameTime() - since;
        }

        public void play(String what, @Nullable UUID who) {
            video = what;
            since = level.getGameTime();
            paused = -1;
            show++;
            by = who;
            light(!what.isEmpty());
            changed();
        }

        public void pause() {
            if (paused >= 0) {
                since = level.getGameTime() - paused;
                paused = -1;
            } else {
                paused = (int) Math.min(at(), Integer.MAX_VALUE);
            }
            level.playSound(null, worldPosition, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.3F, 1.6F);
            changed();
        }

        private void light(boolean on) {
            for (int i = 0; i < 6; i++) {
                BlockPos pos = part(worldPosition, getBlockState().getValue(FACING), i);
                BlockState state = level.getBlockState(pos);
                if (state.getBlock() instanceof TvBlock && state.getValue(LIT) != on) {
                    level.setBlock(pos, state.setValue(LIT, on), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
            level.playSound(null, worldPosition, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.3F, on ? 1.5F : 1.1F);
        }

        void changed() {
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
            super.saveAdditional(tag, provider);
            tag.putString("Video", video);
            tag.putLong("Since", since);
            tag.putInt("Paused", paused);
            tag.putInt("Show", show);
            tag.putInt("Volume", volume);
            if (by != null) {
                tag.putUUID("By", by);
            }
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
            super.loadAdditional(tag, provider);
            video = tag.getString("Video");
            since = tag.getLong("Since");
            paused = tag.contains("Paused") ? tag.getInt("Paused") : -1;
            show = tag.getInt("Show");
            volume = tag.contains("Volume") ? Math.clamp(tag.getInt("Volume"), 0, 10) : 7;
            by = tag.hasUUID("By") ? tag.getUUID("By") : null;
        }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider provider) {
            return saveWithoutMetadata(provider);
        }

        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }
    }

    /** Клиент -> сервер, кнопки пульта: PLAY и NEXT несут имя видео, VOLUME — громкость, SEEK — такт показа. */
    public record Control(BlockPos pos, int what, String video, int value) implements CustomPacketPayload {
        public static final int PLAY = 0, STOP = 1, PAUSE = 2, VOLUME = 3, SEEK = 4, NEXT = 5;
        public static final Type<Control> TYPE = new Type<>(MyMod.id("tv_control"));
        public static final StreamCodec<ByteBuf, Control> STREAM_CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, Control::pos, ByteBufCodecs.VAR_INT, Control::what,
                ByteBufCodecs.stringUtf8(256), Control::video, ByteBufCodecs.VAR_INT, Control::value, Control::new);

        public void handle(IPayloadContext context) {
            if (context.player() instanceof ServerPlayer player) {
                apply(player);
            }
        }

        /** NEXT приходит сам, когда видео кончилось, поэтому издалека можно только его и только тому, кто включал. */
        public boolean apply(ServerPlayer player) {
            double far = what == NEXT ? 64 : 10;
            if (!player.level().isLoaded(pos) || player.distanceToSqr(pos.getCenter()) > far * far || !(player.level().getBlockEntity(pos) instanceof Entity tv)
                    || what == NEXT && !player.getUUID().equals(tv.by)) {
                return false;
            }
            switch (what) {
                case PLAY, NEXT -> {
                    if (what == NEXT && value != tv.show) {
                        return false;
                    }
                    tv.play(video, player.getUUID());
                    if (what == PLAY && !video.isEmpty()) {
                        Milestones.award(player, "tv", "done");
                    }
                }
                case STOP -> tv.play("", null);
                case PAUSE -> {
                    if (!tv.video.isEmpty()) {
                        tv.pause();
                    }
                }
                case VOLUME -> {
                    tv.volume = Math.clamp(value, 0, 10);
                    tv.changed();
                }
                case SEEK -> {
                    if (!tv.video.isEmpty() && value >= 0) {
                        tv.since = player.level().getGameTime() - value;
                        tv.paused = tv.paused >= 0 ? value : -1;
                        tv.show++;
                        tv.changed();
                    }
                }
                default -> {
                    return false;
                }
            }
            return true;
        }

        @Override
        public Type<Control> type() {
            return TYPE;
        }
    }

    /** Сервер -> игрок: няня зовёт смотреть мультики, пусть его пульт выберет первый. */
    public record Start(BlockPos pos) implements CustomPacketPayload {
        public static final Type<Start> TYPE = new Type<>(MyMod.id("tv_start"));
        public static final StreamCodec<ByteBuf, Start> STREAM_CODEC = BlockPos.STREAM_CODEC.map(Start::new, Start::pos);

        public static void send(ServerPlayer player, BlockPos pos) {
            PacketDistributor.sendToPlayer(player, new Start(pos));
        }

        public void handle(IPayloadContext context) {
            starter.accept(pos, true);
        }

        @Override
        public Type<Start> type() {
            return TYPE;
        }
    }
}
