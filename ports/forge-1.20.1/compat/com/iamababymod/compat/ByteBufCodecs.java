package com.iamababymod.compat;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class ByteBufCodecs {
    private ByteBufCodecs() {}

    public static final StreamCodec<FriendlyByteBuf, Integer> VAR_INT = StreamCodec.of((b, v) -> b.writeVarInt(v), FriendlyByteBuf::readVarInt);
    public static final StreamCodec<FriendlyByteBuf, Integer> INT = StreamCodec.of((b, v) -> b.writeInt(v), FriendlyByteBuf::readInt);
    public static final StreamCodec<FriendlyByteBuf, Boolean> BOOL = StreamCodec.of((b, v) -> b.writeBoolean(v), FriendlyByteBuf::readBoolean);
    public static final StreamCodec<FriendlyByteBuf, String> STRING_UTF8 = stringUtf8(32767);
    public static final StreamCodec<FriendlyByteBuf, CompoundTag> TRUSTED_COMPOUND_TAG = StreamCodec.of((b, v) -> b.writeNbt(v),
            b -> (CompoundTag) b.readNbt(net.minecraft.nbt.NbtAccounter.UNLIMITED));
    public static final StreamCodec<FriendlyByteBuf, BlockPos> BLOCK_POS = StreamCodec.of((b, v) -> b.writeBlockPos(v), FriendlyByteBuf::readBlockPos);
    public static final StreamCodec<FriendlyByteBuf, Component> COMPONENT = StreamCodec.of((b, v) -> b.writeComponent(v), FriendlyByteBuf::readComponent);
    public static final StreamCodec<FriendlyByteBuf, ItemStack> ITEM = StreamCodec.of((b, v) -> b.writeItem(v), FriendlyByteBuf::readItem);

    public static StreamCodec<FriendlyByteBuf, String> stringUtf8(int max) {
        return StreamCodec.of((b, v) -> b.writeUtf(v, max), b -> b.readUtf(max));
    }

    public static StreamCodec<FriendlyByteBuf, byte[]> byteArray(int max) {
        return StreamCodec.of((b, v) -> b.writeByteArray(v), b -> b.readByteArray(max));
    }

    public static <T> StreamCodec<FriendlyByteBuf, T> idMapper(IntFunction<T> byId, ToIntFunction<T> id) {
        return StreamCodec.of((b, v) -> b.writeVarInt(id.applyAsInt(v)), b -> byId.apply(b.readVarInt()));
    }

    public static <V> Function<StreamCodec<FriendlyByteBuf, V>, StreamCodec<FriendlyByteBuf, List<V>>> list() {
        return list(Integer.MAX_VALUE);
    }

    public static <V> Function<StreamCodec<FriendlyByteBuf, V>, StreamCodec<FriendlyByteBuf, List<V>>> list(int max) {
        return codec -> StreamCodec.of((b, list) -> {
            b.writeVarInt(list.size());
            list.forEach(v -> codec.encode(b, v));
        }, b -> {
            int size = b.readVarInt();
            if (size < 0 || size > max) {
                throw new io.netty.handler.codec.DecoderException("Слишком длинный список: " + size);
            }
            List<V> out = new ArrayList<>(Math.min(size, 1024));
            for (int i = 0; i < size; i++) {
                out.add(codec.decode(b));
            }
            return out;
        });
    }
}
