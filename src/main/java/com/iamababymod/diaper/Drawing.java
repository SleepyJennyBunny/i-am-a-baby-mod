package com.iamababymod.diaper;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.iamababymod.MyMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Рисунок: клеточки 24 на 24 и имя художника. Клеточка — буква, в ней и цвет, и чем рисовали. Старые рисунки целиком из мелка, это буквы от «a» (чистая бумага) до «p». */
public record Drawing(String cells, String author) {
    public static final int SIZE = 24, COLORS = 16;
    public static final String BLANK = "a".repeat(SIZE * SIZE);
    /** Мелки: бумага, чёрный, серый, коричневый, красный, оранжевый, жёлтый, салатовый, зелёный, бирюзовый, голубой, синий, сиреневый, розовый, малиновый, персиковый. */
    public static final int[] PALETTE = {0xFFFBF2, 0x4A3F55, 0xA7A3B5, 0xA9744F, 0xEF5B6B, 0xFF9F4A, 0xFFD84D, 0xA8DE62, 0x4DB56A, 0x4FCFC4, 0x82CBFA, 0x4A78DC, 0xB08BE6, 0xFFA3C7, 0xE84F96, 0xFFCFA8};

    /** Чем рисовать, по 16 букв на каждого. Порядок не менять: по нему лежат рисунки в мирах и на сайте (site/js/art.js). */
    public static final int CRAYON = 0, PENCIL = 1, MARKER = 2, PAINT = 3;
    public static final String LETTERS = "abcdefghijklmnop" + "ABCDEFGHIJKLMNOP" + "qrstuvwxyzQRSTUV" + "0123456789WXYZ-_";

    /** Чем и каким цветом: medium * 16 + цвет, 0 — бумага, -1 — не наша буква. */
    public static int code(char letter) {
        int at = LETTERS.indexOf(letter);
        return at > 0 && at % COLORS == 0 ? -1 : at; // бумага бывает только «a»
    }

    public static char letter(int medium, int color) {
        return LETTERS.charAt(color == 0 ? 0 : medium * COLORS + color);
    }

    public static final Codec<Drawing> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.validate(s -> valid(s) ? DataResult.success(s) : DataResult.error(() -> "Это не рисунок")).fieldOf("cells").forGetter(Drawing::cells),
            Codec.STRING.optionalFieldOf("author", "").forGetter(Drawing::author)).apply(i, Drawing::new));
    public static final StreamCodec<ByteBuf, Drawing> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(SIZE * SIZE), Drawing::cells,
            ByteBufCodecs.stringUtf8(64), Drawing::author, Drawing::new);

    /** Образец для каталога: домик и солнышко. */
    public static final String HOUSE = house();

    private static String house() {
        char[] cells = BLANK.toCharArray();
        int[][] parts = {{0, 20, 23, 23, 'h'}, {5, 12, 13, 20, 'e'}, {4, 11, 14, 11, 'd'}, {5, 10, 13, 10, 'd'}, {6, 9, 12, 9, 'd'}, {7, 8, 11, 8, 'd'}, {8, 7, 10, 7, 'd'},
                {8, 15, 10, 20, 'k'}, {17, 2, 21, 6, 'g'}, {18, 16, 18, 20, 'i'}, {17, 14, 19, 15, 'n'}};
        for (int[] p : parts) {
            for (int x = p[0]; x <= p[2]; x++) {
                for (int y = p[1]; y <= p[3]; y++) {
                    cells[y * SIZE + x] = (char) p[4];
                }
            }
        }
        return new String(cells);
    }

    public static boolean valid(String cells) {
        return cells.length() == SIZE * SIZE && cells.chars().allMatch(c -> code((char) c) >= 0);
    }

    public ItemStack stack() {
        ItemStack stack = new ItemStack(MyMod.DRAWING_ITEM.get());
        stack.set(MyMod.DRAWING, this);
        return stack;
    }

    /** О чём рисунок, если судить по мелкам: няня скажет что-нибудь подходящее. */
    public String about() {
        int[] count = new int[COLORS];
        cells.chars().forEach(c -> count[Math.max(0, code((char) c)) % COLORS]++);
        int used = 0, inked = 0, main = 1;
        for (int i = 1; i < COLORS; i++) {
            inked += count[i];
            used += count[i] >= 4 ? 1 : 0;
            main = count[i] > count[main] ? i : main;
        }
        if (inked < SIZE * SIZE / 25) {
            return "tiny";
        }
        if (used >= 7) {
            return "rainbow";
        }
        return switch (main) {
            case 1, 2 -> "dark";
            case 3, 15 -> "brown";
            case 4, 13, 14 -> "pink";
            case 5, 6 -> "sun";
            case 7, 8 -> "green";
            case 12 -> "lilac";
            default -> "blue";
        };
    }

    public static boolean hasPaper(Player player) {
        return player.hasInfiniteMaterials() || player.getInventory().contains(s -> s.is(Items.PAPER));
    }

    /** Готово: листик уходит из инвентаря, мелки чуть стираются. */
    public static boolean finish(ServerPlayer player, String cells) {
        if (!valid(cells) || cells.equals(BLANK) || !hasPaper(player)) {
            return false;
        }
        ItemStack crayons = ItemStack.EMPTY;
        for (int i = 0; i < player.getInventory().getContainerSize() && crayons.isEmpty(); i++) {
            crayons = player.getInventory().getItem(i).is(MyMod.CRAYONS) ? player.getInventory().getItem(i) : ItemStack.EMPTY;
        }
        if (crayons.isEmpty()) {
            return false;
        }
        if (!player.hasInfiniteMaterials()) {
            for (ItemStack stack : player.getInventory().items) {
                if (stack.is(Items.PAPER)) {
                    stack.shrink(1);
                    break;
                }
            }
            crayons.hurtAndBreak(1, player.serverLevel(), player, item -> DiaperLogic.play(player, SoundEvents.ITEM_BREAK, 0.6F, 1.4F));
        }
        DiaperLogic.give(player, new Drawing(cells, player.getGameProfile().getName()).stack());
        DiaperLogic.play(player, SoundEvents.BOOK_PAGE_TURN, 1, 1.2F);
        player.displayClientMessage(Component.translatable("message.iamababymod.drawing_done"), true);
        Milestones.award(player, "drawing", "done");
        return true;
    }

    /** Клиент -> сервер: рисунок готов. */
    public record Done(String cells, boolean diaper) implements CustomPacketPayload {
        public static final Type<Done> TYPE = new Type<>(MyMod.id("drawing_done"));
        public static final StreamCodec<ByteBuf, Done> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(SIZE * SIZE), Done::cells, ByteBufCodecs.BOOL, Done::diaper, Done::new);

        public void handle(IPayloadContext context) {
            if (context.player() instanceof ServerPlayer player) {
                if (diaper) {
                    DiaperArt.draw(player, cells);
                } else {
                    finish(player, cells);
                }
            }
        }

        @Override
        public Type<Done> type() {
            return TYPE;
        }
    }
}
