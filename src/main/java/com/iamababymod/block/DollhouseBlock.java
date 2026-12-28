package com.iamababymod.block;

import com.mojang.serialization.MapCodec;
import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.DreamToy;
import com.iamababymod.diaper.Milestones;
import com.iamababymod.diaper.Phrases;
import com.iamababymod.entity.NannyEntity;
import com.iamababymod.entity.NannyStyle;
import com.iamababymod.entity.Story;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Кукольный домик: пять комнат, бумажные куколки и их маленькие желания. Экран — client/DollScreen, картинка — tools/gen_dollhouse.py. */
public class DollhouseBlock extends CozyBlock implements EntityBlock {
    public static final MapCodec<DollhouseBlock> CODEC = simpleCodec(DollhouseBlock::new);
    /** Сколько лампочек горит: от этого домик светится. */
    public static final IntegerProperty LAMPS = IntegerProperty.create("lamps", 0, 5);
    /** Размер картинки домика; все координаты комнат и мест в этих точках. */
    public static final int WIDTH = 160, HEIGHT = 208;
    /** Десять нянь по порядку NannyStyle, потом зверята и сам игрок. */
    public static final int TEDDY = 10, BUNNY = 11, KITTY = 12, SHEEP = 13, YOU = 14, DOLLS = 15;
    public static final int MOST = 8, WISHES = 5, DECOS = 10;
    private static final double REACH = 8;
    /** Открывает экран; подставляет MyModClient. */
    public static Consumer<BlockPos> opener = pos -> {};
    /** Кто сейчас играет и где. */
    private static final Map<UUID, BlockPos> PLAYING = new HashMap<>();

    public enum Room {
        ATTIC(62, 98, 78, 80, 14), BEDROOM(18, 72, 140, 44, 84), PLAYROOM(88, 142, 140, 114, 84), KITCHEN(18, 72, 202, 44, 146), LIVING(88, 142, 202, 114, 146);

        /** Где может стоять кукла, где пол и где висит лампочка. */
        public final int from, to, floor, lampX, lampY;

        Room(int from, int to, int floor, int lampX, int lampY) {
            this.from = from;
            this.to = to;
            this.floor = floor;
            this.lampX = lampX;
            this.lampY = lampY;
        }

        /** Комната под этой точкой картинки или null. */
        @Nullable
        public static Room at(double x, double y) {
            if (y < 80) {
                return y > 8 && Math.abs(x - 80) < y ? ATTIC : null;
            }
            return x < 8 || x > 152 || y > 208 ? null : y < 143 ? x < 80 ? BEDROOM : PLAYROOM : x < 80 ? KITCHEN : LIVING;
        }
    }

    /** Места, где кукле есть чем заняться. */
    public enum Spot {
        BED(Room.BEDROOM, 30), MIRROR(Room.BEDROOM, 58), PIANO(Room.PLAYROOM, 107), HORSE(Room.PLAYROOM, 134), STOVE(Room.KITCHEN, 34), TABLE(Room.KITCHEN, 61),
        SOFA(Room.LIVING, 100), DANCE(Room.LIVING, 129), TELESCOPE(Room.ATTIC, 65), CHEST(Room.ATTIC, 95);

        public final Room room;
        public final int x;

        Spot(Room room, int x) {
            this.room = room;
            this.x = x;
        }

        public String key() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        public Item icon() {
            return switch (this) {
                case BED -> Items.PINK_BED;
                case MIRROR -> Items.GOLDEN_HELMET;
                case PIANO -> Items.NOTE_BLOCK;
                case HORSE -> Items.SADDLE;
                case STOVE -> Items.FURNACE;
                case TABLE -> Items.CAKE;
                case SOFA -> Items.BOOK;
                case DANCE -> Items.JUKEBOX;
                case TELESCOPE -> Items.SPYGLASS;
                case CHEST -> Items.CHEST;
            };
        }

        SoundEvent sound() {
            return switch (this) {
                case BED -> MyMod.SOUND_LULLABY.get();
                case MIRROR -> SoundEvents.ARMOR_EQUIP_LEATHER.value();
                case PIANO -> SoundEvents.NOTE_BLOCK_HARP.value();
                case HORSE -> SoundEvents.HORSE_STEP_WOOD;
                case STOVE -> SoundEvents.CAMPFIRE_CRACKLE;
                case TABLE -> SoundEvents.GENERIC_EAT;
                case SOFA -> SoundEvents.BOOK_PAGE_TURN;
                case DANCE -> SoundEvents.NOTE_BLOCK_PLING.value();
                case TELESCOPE -> SoundEvents.SPYGLASS_USE;
                case CHEST -> SoundEvents.CHEST_OPEN;
            };
        }

        @Nullable
        static Spot near(Room room, int x) {
            Spot best = null;
            for (Spot spot : values()) {
                if (spot.room == room && Math.abs(spot.x - x) <= 15 && (best == null || Math.abs(spot.x - x) < Math.abs(best.x - x))) {
                    best = spot;
                }
            }
            return best;
        }
    }

    /** Кукла в домике. spot — чем занята, или null, если просто стоит. */
    public record Doll(int who, int x, Room room, @Nullable Spot spot, int hat) {}

    public static String name(int who) {
        return "doll.iamababymod." + (who < TEDDY ? NannyStyle.values()[who].id() : new String[] {"teddy", "bunny", "kitty", "sheep", "you"}[who - TEDDY]);
    }

    /** Сонная игрушка в комнате: на полу или на стене; y — где её низ. */
    public record Deco(int toy, int x, int y, Room room) {}

    public DollhouseBlock(Properties properties) {
        super(properties, box(0, 0, 1.5, 16, 16, 14.5));
        registerDefaultState(defaultBlockState().setValue(LAMPS, 5).setValue(Look.PROPERTY, Look.PINK));
    }

    @Override
    protected MapCodec<DollhouseBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LAMPS, Look.PROPERTY);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return NurseryBlock.paint(stack, state, level, pos, player) ? ItemInteractionResult.sidedSuccess(level.isClientSide) : super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            opener.accept(pos);
        } else if (level.getBlockEntity(pos) instanceof Entity house) {
            house.join((ServerPlayer) player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Домик, в который игрок сейчас играет, или null. */
    @Nullable
    public static Entity playing(ServerPlayer player) {
        BlockPos pos = PLAYING.get(player.getUUID());
        if (pos == null) {
            return null;
        }
        if (player.isRemoved() || player.distanceToSqr(pos.getCenter()) > REACH * REACH || !(player.level().getBlockEntity(pos) instanceof Entity house)) {
            PLAYING.remove(player.getUUID());
            return null;
        }
        return house;
    }

    public static class Entity extends BlockEntity {
        public final List<Doll> dolls = new ArrayList<>();
        public final List<Deco> decos = new ArrayList<>();
        /** Горящие лампочки по комнатам, битами. */
        public int lamps = 31;
        /** Чего хочет кукла: кто и где; -1 — пока ничего. */
        public int wishWho = -1, wishSpot, wishes;
        /** Последняя реплика: кто, что и который раз по счёту. */
        public int sayWho = -1, sayCount;
        public String say = "";
        /** На кого похожа кукла «Ты» и показывать ли куклу Кетер. */
        @Nullable
        public UUID you;
        public boolean keter;

        public Entity(BlockPos pos, BlockState state) {
            super(MyMod.DOLLHOUSE_ENTITY.get(), pos, state);
        }

        public void join(ServerPlayer player) {
            DreamToy.sync(player);
            PLAYING.put(player.getUUID(), worldPosition);
            boolean met = Story.has(player, "keter_met");
            if (you == null || met && !keter) {
                you = you == null ? player.getUUID() : you;
                keter |= met;
                changed();
            }
            level.playSound(null, worldPosition, SoundEvents.WOODEN_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.4F, 1.7F);
        }

        @Nullable
        public Doll doll(int who) {
            return dolls.stream().filter(d -> d.who == who).findFirst().orElse(null);
        }

        private boolean free(Spot spot, int except) {
            return dolls.stream().noneMatch(d -> d.spot == spot && d.who != except);
        }

        /** Поставить куклу. Рядом с делом она сразу за него берётся. by — чья это рука, null для няни. */
        public boolean place(int who, int x, Room room, @Nullable ServerPlayer by) {
            Doll old = doll(who);
            if (who < 0 || who >= DOLLS || who == NannyStyle.KETER.ordinal() && !keter || old == null && dolls.size() >= MOST) {
                return false;
            }
            if (who == YOU && by != null) {
                you = by.getUUID();
            }
            Spot spot = Spot.near(room, x);
            if (spot != null && !free(spot, who)) {
                spot = null;
            }
            int hat = old == null ? 0 : old.hat;
            if (spot == Spot.MIRROR) {
                hat = (hat + 1) % 4;
            }
            dolls.remove(old);
            dolls.add(new Doll(who, spot != null ? spot.x : Math.clamp(x, room.from, room.to), room, spot, hat));
            RandomSource random = level.random;
            level.playSound(null, worldPosition, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.3F, 1.8F);
            if (spot != null) {
                level.playSound(null, worldPosition, spot.sound(), SoundSource.BLOCKS, 0.6F, 1.1F + random.nextFloat() * 0.4F);
                speak(who, Phrases.random("doll_" + spot.key(), random));
            }
            if (who == wishWho && spot != null && spot.ordinal() == wishSpot) {
                granted(by);
            } else if (wishWho < 0 || doll(wishWho) == null) {
                wish();
            }
            changed();
            return true;
        }

        public void remove(int who) {
            if (dolls.removeIf(d -> d.who == who)) {
                if (wishWho == who) {
                    wish();
                }
                level.playSound(null, worldPosition, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.3F, 1.4F);
                changed();
            }
        }

        /** Поставить или передвинуть сонную игрушку. Новую приносит только тот, кто её нашёл. */
        public boolean decorate(int toy, int x, int y, Room room, ServerPlayer by) {
            if (toy < 0 || toy >= DreamToy.values().length) {
                return false;
            }
            Deco old = decos.stream().filter(d -> d.toy == toy).findFirst().orElse(null);
            DreamToy kind = DreamToy.values()[toy];
            if (old == null && (decos.size() >= DECOS || !kind.in(DreamToy.mask(by)))) {
                return false;
            }
            decos.remove(old);
            int at = Math.clamp(x, room.from - 4, room.to + 4);
            int highest = room == Room.ATTIC ? Math.max(room.floor - 34, Math.abs(at - 80) + 46) : room.floor - 30;
            decos.add(new Deco(toy, at, kind.hangs ? Math.clamp(y, Math.min(highest, room.floor), room.floor) : room.floor, room));
            level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.BLOCKS, 0.6F, 1.5F);
            Story.set(by, "dream_decor");
            changed();
            return true;
        }

        public void undecorate(int toy) {
            if (decos.removeIf(d -> d.toy == toy)) {
                level.playSound(null, worldPosition, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.3F, 1.4F);
                changed();
            }
        }

        public void lamp(int room) {
            lamps ^= 1 << Math.clamp(room, 0, 4);
            level.playSound(null, worldPosition, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.3F, (lamps >> room & 1) != 0 ? 1.7F : 1.3F);
            level.setBlock(worldPosition, getBlockState().setValue(LAMPS, Integer.bitCount(lamps)), Block.UPDATE_ALL);
            changed();
        }

        private void speak(int who, Component line) {
            sayWho = who;
            say = line.getContents() instanceof TranslatableContents text ? text.getKey() : "";
            sayCount++;
        }

        /** Новое желание: другое дело, чем сейчас, и чтобы место было свободно. */
        private void wish() {
            wishWho = -1;
            if (dolls.isEmpty()) {
                return;
            }
            RandomSource random = level.random;
            Doll doll = dolls.get(random.nextInt(dolls.size()));
            List<Spot> can = java.util.Arrays.stream(Spot.values()).filter(s -> s != doll.spot && free(s, doll.who)).toList();
            wishWho = doll.who;
            wishSpot = can.get(random.nextInt(can.size())).ordinal();
        }

        private void granted(@Nullable ServerPlayer by) {
            wishes++;
            ServerLevel server = (ServerLevel) level;
            BlockPos pos = worldPosition;
            server.sendParticles(ParticleTypes.HEART, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 3, 0.4, 0.3, 0.4, 0.02);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1, 1 + wishes * 0.12F);
            if (wishes >= WISHES) {
                wishes = 0;
                level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.4F, 1.6F);
                if (by != null) {
                    finished(by);
                }
            }
            wish();
        }

        /** Все пять желаний исполнены. Подарок куколки складывают раз в день. */
        private void finished(ServerPlayer by) {
            Milestones.award(by, "dollhouse", "done");
            Story.set(by, "dollhouse");
            long today = level.getDayTime() / 24000 + 1;
            CompoundTag data = by.getPersistentData();
            if (data.getLong("mymod_doll_day") == today) {
                DiaperLogic.say(by, Phrases.random("doll_again", level.random));
                return;
            }
            data.putLong("mymod_doll_day", today);
            DiaperLogic.give(by, new ItemStack(Items.COOKIE, 3));
            DiaperLogic.give(by, switch (level.random.nextInt(4)) {
                case 0 -> new ItemStack(Items.EMERALD, 2);
                case 1 -> new ItemStack(MyMod.CUSHION_ITEM.get(), 2);
                case 2 -> new ItemStack(MyMod.DREAM_CLOUD_ITEM.get(), 3);
                default -> new ItemStack(Items.AMETHYST_SHARD, 3);
            });
            DiaperLogic.say(by, Phrases.random("doll_gift", level.random));
        }

        /** Ход няни: её кукла идёт заниматься чем-нибудь другим. Чужое желание она не подсматривает. */
        public boolean nannyTurn(NannyEntity nanny) {
            int who = nanny.getStyle().ordinal();
            Doll own = doll(who);
            List<Spot> can = java.util.Arrays.stream(Spot.values()).filter(s -> (own == null || s != own.spot) && free(s, who) && !(who == wishWho && s.ordinal() == wishSpot)).toList();
            Spot to = can.get(level.random.nextInt(can.size()));
            return place(who, to.x, to.room, null);
        }

        private void changed() {
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
            super.saveAdditional(tag, provider);
            ListTag list = new ListTag();
            for (Doll d : dolls) {
                CompoundTag t = new CompoundTag();
                t.putInt("Who", d.who);
                t.putInt("X", d.x);
                t.putInt("Room", d.room.ordinal());
                t.putInt("Spot", d.spot == null ? -1 : d.spot.ordinal());
                t.putInt("Hat", d.hat);
                list.add(t);
            }
            tag.put("Dolls", list);
            ListTag toys = new ListTag();
            for (Deco d : decos) {
                CompoundTag t = new CompoundTag();
                t.putIntArray("At", new int[] {d.toy, d.x, d.y, d.room.ordinal()});
                toys.add(t);
            }
            tag.put("Toys", toys);
            tag.putInt("Lamps", lamps);
            tag.putIntArray("Wish", new int[] {wishWho, wishSpot, wishes});
            tag.putBoolean("Keter", keter);
            if (you != null) {
                tag.putUUID("You", you);
            }
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
            super.loadAdditional(tag, provider);
            dolls.clear();
            for (Tag each : tag.getList("Dolls", Tag.TAG_COMPOUND)) {
                CompoundTag t = (CompoundTag) each;
                int spot = t.getInt("Spot");
                dolls.add(new Doll(Math.clamp(t.getInt("Who"), 0, DOLLS - 1), t.getInt("X"), Room.values()[Math.clamp(t.getInt("Room"), 0, 4)],
                        spot < 0 || spot >= Spot.values().length ? null : Spot.values()[spot], Math.clamp(t.getInt("Hat"), 0, 3)));
            }
            decos.clear();
            for (Tag each : tag.getList("Toys", Tag.TAG_COMPOUND)) {
                int[] t = ((CompoundTag) each).getIntArray("At");
                if (t.length == 4 && t[0] >= 0 && t[0] < DreamToy.values().length) {
                    decos.add(new Deco(t[0], t[1], t[2], Room.values()[Math.clamp(t[3], 0, 4)]));
                }
            }
            lamps = tag.contains("Lamps") ? tag.getInt("Lamps") : 31;
            int[] wish = tag.getIntArray("Wish");
            if (wish.length == 3) {
                wishWho = wish[0];
                wishSpot = Math.clamp(wish[1], 0, Spot.values().length - 1);
                wishes = wish[2];
            }
            keter = tag.getBoolean("Keter");
            you = tag.hasUUID("You") ? tag.getUUID("You") : null;
            if (tag.contains("Say")) {
                say = com.iamababymod.Legacy.text(tag.getString("Say"));
                sayWho = tag.getInt("SayWho");
                sayCount = tag.getInt("SayCount");
            }
        }

        @Override
        public CompoundTag getUpdateTag(HolderLookup.Provider provider) {
            CompoundTag tag = saveCustomOnly(provider);
            tag.putString("Say", say);
            tag.putInt("SayWho", sayWho);
            tag.putInt("SayCount", sayCount);
            return tag;
        }

        @Override
        public Packet<ClientGamePacketListener> getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }
    }

    /** Клиент -> сервер: что игрок сделал в домике. */
    public record Act(BlockPos pos, int kind, int a, int b, int c) implements CustomPacketPayload {
        public static final int PLACE = 0, REMOVE = 1, LAMP = 2, CLOSE = 3, TOY = 4, UNTOY = 5;
        public static final Type<Act> TYPE = new Type<>(MyMod.id("dollhouse"));
        public static final StreamCodec<FriendlyByteBuf, Act> STREAM_CODEC = StreamCodec.of((buf, act) -> {
            buf.writeBlockPos(act.pos);
            buf.writeByte(act.kind);
            buf.writeVarInt(act.a);
            buf.writeVarInt(act.b);
            buf.writeVarInt(act.c);
        }, buf -> new Act(buf.readBlockPos(), buf.readByte(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt()));

        public void handle(IPayloadContext context) {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            if (kind == CLOSE) {
                PLAYING.remove(player.getUUID());
                return;
            }
            Entity house = playing(player);
            if (house == null || !house.getBlockPos().equals(pos)) {
                return;
            }
            switch (kind) {
                case PLACE -> house.place(a, b, Room.values()[Math.clamp(c, 0, 4)], player);
                case REMOVE -> house.remove(a);
                case TOY -> house.decorate(a, b, c >> 3, Room.values()[Math.clamp(c & 7, 0, 4)], player); // высота и комната одним числом
                case UNTOY -> house.undecorate(a);
                case LAMP -> house.lamp(Math.clamp(a, 0, 4));
                default -> { }
            }
        }

        @Override
        public Type<Act> type() {
            return TYPE;
        }
    }
}
