package com.iamababymod.diaper;

import com.iamababymod.MyMod;
import io.netty.buffer.ByteBuf;
import java.util.Base64;
import java.util.function.Consumer;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Рисунок другим деткам, на сайт мода. Няня спрашивает, и если малыш согласен, сервер просит его игру открыть экран ShareScreen.
 * Отправляет только сама игра малыша и только по кнопке: сервер за него ничего послать не может, а сайт считает и банит каждого по его адресу.
 */
public final class Share {
    private static final String URL64 = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_";

    private Share() {}

    /** Рисунок одной строчкой, как pack в site/js/art.js: одни мелки по полбайта на клеточку, остальное по знаку. */
    public static String pack(String cells) {
        if (cells.chars().allMatch(c -> c >= 'a' && c <= 'p')) {
            byte[] out = new byte[cells.length() / 2];
            for (int i = 0; i < out.length; i++) {
                out[i] = (byte) (cells.charAt(i * 2) - 'a' << 4 | cells.charAt(i * 2 + 1) - 'a');
            }
            return Base64.getUrlEncoder().withoutPadding().encodeToString(out);
        }
        StringBuilder out = new StringBuilder();
        cells.chars().forEach(c -> out.append(URL64.charAt(Math.max(0, Drawing.code((char) c)))));
        return out.toString();
    }

    /** Сервер -> клиент: малыш согласился, покажи ему, что и куда полетит. */
    public record Ask(Drawing drawing) implements CustomPacketPayload {
        public static final Type<Ask> TYPE = new Type<>(MyMod.id("share"));
        public static final StreamCodec<ByteBuf, Ask> STREAM_CODEC = StreamCodec.composite(Drawing.STREAM_CODEC, Ask::drawing, Ask::new);
        /** Подставляет MyModClient. */
        public static Consumer<Drawing> opener = d -> {};

        public void handle(IPayloadContext context) {
            if (Drawing.valid(drawing.cells())) {
                opener.accept(drawing);
            }
        }

        @Override
        public Type<Ask> type() {
            return TYPE;
        }
    }
}
