package com.iamababymod.compat;

import com.mojang.serialization.Codec;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.item.ItemStack;

/** Значение, которое хранится в теге предмета под своим именем. */
public abstract class DataComponentType<T> {
    @Nullable
    public abstract T read(ItemStack stack);

    public abstract void write(ItemStack stack, T value);

    public abstract void clear(ItemStack stack);

    public static class Builder<T> {
        private Codec<T> codec;

        public Builder<T> persistent(Codec<T> codec) {
            this.codec = codec;
            return this;
        }

        /** Тег предмета и так уходит клиенту целиком. */
        public Builder<T> networkSynchronized(Object codec) {
            return this;
        }

        DataComponentType<T> build(String key) {
            Codec<T> codec = this.codec;
            return new DataComponentType<>() {
                @Override
                public T read(ItemStack stack) {
                    CompoundTag tag = stack.getTag();
                    return tag == null || !tag.contains(key) ? null : codec.parse(NbtOps.INSTANCE, tag.get(key)).result().orElse(null);
                }

                @Override
                public void write(ItemStack stack, T value) {
                    codec.encodeStart(NbtOps.INSTANCE, value).result().ifPresent(t -> stack.getOrCreateTag().put(key, t));
                }

                @Override
                public void clear(ItemStack stack) {
                    stack.removeTagKey(key);
                }
            };
        }
    }
}
