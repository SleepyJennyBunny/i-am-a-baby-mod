package com.iamababymod.diaper;

import com.iamababymod.MyMod;
import com.iamababymod.entity.Story;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Что игрок накалякал и наклеил в дневнике. Хранится у игрока, как и отметки.
 * Наклейку можно содрать, рисунок нельзя: чистый дневник даёт только няня. Два последних прежних варианта лежат про запас.
 */
public final class Notebook {
    /** Страниц: настроение, пять глав и три чистые. Клетка рисунка — 2 точки, на развороте их 150 на 93. */
    public static final int PAGES = 9, WIDE = 150, HIGH = 93, CELLS = WIDE * HIGH, PER_PAGE = 40;
    /** Наклейки по порядку; картинки в textures/gui/sticker. Новые дописывать в конец. */
    public static final List<String> STICKERS = List.of("heart_pink", "heart_blue", "bow", "pacifier", "diaper", "rainbow", "teddy", "star", "moon", "cloud", "whale", "sheep",
            "owl", "kitten", "hedgehog", "squirrel", "octopus", "crab", "fish", "cake", "balloon", "rocket", "mushroom", "snowman");
    /** Без мелков есть только простой карандаш на верёвочке: чёрный и серый. */
    public static final int PENCILS = 2;
    private static final String BOOK = "mymod_notebook", OLD = "mymod_notebook_old";

    private Notebook() {}

    /** Наклейка: какая, на какой странице, середина в точках разворота и наклон в градусах. */
    public record Sticker(int page, int kind, int x, int y, int turn) {
        public static final StreamCodec<ByteBuf, Sticker> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Sticker::page, ByteBufCodecs.VAR_INT, Sticker::kind,
                ByteBufCodecs.VAR_INT, Sticker::x, ByteBufCodecs.VAR_INT, Sticker::y, ByteBufCodecs.VAR_INT, Sticker::turn, Sticker::new);

        boolean valid() {
            return page >= 0 && page < PAGES && kind >= 0 && kind < STICKERS.size() && x >= 0 && x <= WIDE * 2 && y >= 0 && y <= HIGH * 2 && turn >= 0 && turn < 360;
        }

        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putIntArray("At", new int[] {page, kind, x, y, turn});
            return tag;
        }

        public static Sticker load(CompoundTag tag) {
            int[] at = tag.getIntArray("At");
            return at.length == 5 ? new Sticker(at[0], at[1], at[2], at[3], at[4]) : new Sticker(-1, 0, 0, 0, 0);
        }
    }

    private static CompoundTag kept(Player player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG, Tag.TAG_COMPOUND)) {
            data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        return data.getCompound(Player.PERSISTED_NBT_TAG);
    }

    public static CompoundTag book(Player player) {
        return kept(player).getCompound(BOOK);
    }

    private static void write(Player player, CompoundTag book) {
        kept(player).put(BOOK, book);
    }

    /** Краски страницы: по байту на клетку, 0 — пусто. */
    public static byte[] page(CompoundTag book, int page) {
        byte[] cells = book.getByteArray("Page" + page);
        return cells.length == CELLS ? cells.clone() : new byte[CELLS];
    }

    public static List<Sticker> stickers(CompoundTag book) {
        return book.getList("Stickers", Tag.TAG_COMPOUND).stream().map(t -> Sticker.load((CompoundTag) t)).filter(Sticker::valid).toList();
    }

    public static boolean drawn(Player player) {
        return book(player).getAllKeys().stream().anyMatch(k -> k.startsWith("Page"));
    }

    private static boolean blank(CompoundTag book) {
        return book.isEmpty() || book.size() == 1 && book.contains("Stickers") && book.getList("Stickers", Tag.TAG_COMPOUND).isEmpty();
    }

    /** Сколько прежних вариантов лежит про запас: 0, 1 или 2. */
    public static int copies(Player player) {
        return kept(player).getList(OLD, Tag.TAG_COMPOUND).size();
    }

    /** Отложить копию, если она не пустая и не такая же, как последняя. */
    private static void keep(Player player, CompoundTag book) {
        ListTag old = kept(player).getList(OLD, Tag.TAG_COMPOUND);
        if (blank(book) || !old.isEmpty() && old.getCompound(0).equals(book)) {
            return;
        }
        old.add(0, book.copy());
        while (old.size() > 2) {
            old.remove(2);
        }
        kept(player).put(OLD, old);
    }

    /** Открыли дневник: запомнить, каким он был до сегодняшних художеств. */
    static void opened(Player player) {
        Story.set(player, "diary:had");
        keep(player, book(player));
    }

    /** Чистый дневник, прежний — про запас. */
    public static void renew(ServerPlayer player) {
        keep(player, book(player));
        write(player, new CompoundTag());
    }

    /** Вернуть прежний вариант (0 — последний), а нынешний отложить на его место. */
    public static boolean restore(ServerPlayer player, int which) {
        ListTag old = kept(player).getList(OLD, Tag.TAG_COMPOUND);
        CompoundTag now = book(player);
        if (which < old.size() && old.getCompound(which).equals(now)) { // последняя копия — это он сам
            which++;
        }
        if (which >= old.size()) {
            return false;
        }
        CompoundTag back = old.getCompound(which).copy();
        old.remove(which);
        kept(player).put(OLD, old);
        keep(player, now);
        write(player, back);
        return true;
    }

    /** Есть ли прежний вариант, не похожий на нынешний. */
    public static boolean canRestore(Player player) {
        CompoundTag now = book(player);
        return kept(player).getList(OLD, Tag.TAG_COMPOUND).stream().anyMatch(t -> !t.equals(now));
    }

    public static ItemStack find(Player player, Item item) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(item)) {
                return player.getInventory().getItem(i);
            }
        }
        return ItemStack.EMPTY;
    }

    private static boolean has(Player player, Item item) {
        return player.hasInfiniteMaterials() || !find(player, item).isEmpty();
    }

    public static boolean hasCrayons(Player player) {
        return has(player, MyMod.CRAYONS.get());
    }

    public static boolean hasStickers(Player player) {
        return has(player, MyMod.STICKERS.get());
    }

    /** Новые штрихи ложатся поверх старых и остаются навсегда. */
    public static boolean draw(ServerPlayer player, int page, byte[] fresh) {
        if (page < 0 || page >= PAGES || fresh.length != CELLS || !hasDiary(player)) {
            return false;
        }
        CompoundTag book = book(player).copy();
        byte[] cells = page(book, page);
        int most = hasCrayons(player) ? Drawing.COLORS : PENCILS + 1;
        boolean any = false, crayon = false;
        for (int i = 0; i < CELLS; i++) {
            if (fresh[i] < 0 || fresh[i] >= most) {
                return false;
            }
            if (fresh[i] > 0) {
                cells[i] = fresh[i];
                any = true;
                crayon |= fresh[i] > PENCILS;
            }
        }
        if (!any) {
            return false;
        }
        book.putByteArray("Page" + page, cells);
        write(player, book);
        if (crayon && !player.hasInfiniteMaterials()) {
            find(player, MyMod.CRAYONS.get()).hurtAndBreak(1, player.serverLevel(), player, item -> DiaperLogic.play(player, SoundEvents.ITEM_BREAK, 0.6F, 1.4F));
        }
        Milestones.award(player, "notebook", "done");
        return true;
    }

    public static boolean stick(ServerPlayer player, Sticker sticker) {
        CompoundTag book = book(player).copy();
        if (!sticker.valid() || !hasDiary(player) || !hasStickers(player) || stickers(book).stream().filter(s -> s.page == sticker.page).count() >= PER_PAGE) {
            return false;
        }
        ListTag list = book.getList("Stickers", Tag.TAG_COMPOUND);
        list.add(sticker.save());
        book.put("Stickers", list);
        write(player, book);
        if (!player.hasInfiniteMaterials()) {
            find(player, MyMod.STICKERS.get()).hurtAndBreak(1, player.serverLevel(), player, item -> player.displayClientMessage(Component.translatable("message.iamababymod.stickers_out"), true));
        }
        return true;
    }

    /** Содрать. Наклейка возвращается в пачку, если в ней есть место. */
    public static boolean peel(ServerPlayer player, Sticker sticker) {
        CompoundTag book = book(player).copy();
        ListTag list = book.getList("Stickers", Tag.TAG_COMPOUND);
        if (!hasDiary(player) || !list.remove(sticker.save())) {
            return false;
        }
        book.put("Stickers", list);
        write(player, book);
        ItemStack pack = find(player, MyMod.STICKERS.get());
        if (pack.isDamaged()) {
            pack.setDamageValue(pack.getDamageValue() - 1);
        }
        return true;
    }

    public static boolean hasDiary(Player player) {
        return !find(player, MyMod.DIARY.get()).isEmpty();
    }

    /** Забрать дневник из рук или сумки. */
    public static boolean takeDiary(Player player) {
        ItemStack diary = find(player, MyMod.DIARY.get());
        boolean had = !diary.isEmpty();
        diary.shrink(1);
        return had;
    }

    /** Клиент -> сервер: штрихи с одной страницы. */
    public record Strokes(int page, byte[] cells) implements CustomPacketPayload {
        public static final Type<Strokes> TYPE = new Type<>(MyMod.id("notebook_draw"));
        public static final StreamCodec<ByteBuf, Strokes> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Strokes::page, ByteBufCodecs.byteArray(CELLS), Strokes::cells, Strokes::new);

        public void handle(IPayloadContext context) {
            if (context.player() instanceof ServerPlayer player) {
                draw(player, page, cells);
            }
        }

        @Override
        public Type<Strokes> type() {
            return TYPE;
        }
    }

    /** Клиент -> сервер: приклеить (on) или содрать. */
    public record Stick(Sticker sticker, boolean on) implements CustomPacketPayload {
        public static final Type<Stick> TYPE = new Type<>(MyMod.id("notebook_stick"));
        public static final StreamCodec<ByteBuf, Stick> STREAM_CODEC = StreamCodec.composite(Sticker.STREAM_CODEC, Stick::sticker, ByteBufCodecs.BOOL, Stick::on, Stick::new);

        public void handle(IPayloadContext context) {
            if (context.player() instanceof ServerPlayer player) {
                if (on) {
                    stick(player, sticker);
                } else {
                    peel(player, sticker);
                }
            }
        }

        @Override
        public Type<Stick> type() {
            return TYPE;
        }
    }
}
