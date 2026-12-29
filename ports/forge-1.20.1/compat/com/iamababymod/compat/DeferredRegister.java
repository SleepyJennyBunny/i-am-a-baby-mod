package com.iamababymod.compat;

import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.eventbus.api.IEventBus;

/** Регистрация с удобными методами из 1.21 поверх регистрации Forge. */
public class DeferredRegister<R> {
    protected final net.minecraftforge.registries.DeferredRegister<R> inner;
    protected final String mod;

    protected DeferredRegister(net.minecraftforge.registries.DeferredRegister<R> inner, String mod) {
        this.inner = inner;
        this.mod = mod;
    }

    public static <R> DeferredRegister<R> create(ResourceKey<? extends Registry<R>> key, String mod) {
        return new DeferredRegister<>(net.minecraftforge.registries.DeferredRegister.create(key, mod), mod);
    }

    public static Items createItems(String mod) {
        return new Items(mod);
    }

    public static Blocks createBlocks(String mod) {
        return new Blocks(mod);
    }

    public static DataComponents createDataComponents(String mod) {
        return new DataComponents(mod);
    }

    public <T extends R> DeferredHolder<R, T> register(String name, Supplier<? extends T> maker) {
        return new DeferredHolder<>(inner.register(name, maker));
    }

    public void register(IEventBus bus) {
        inner.register(bus);
    }

    public static class Items extends DeferredRegister<Item> {
        Items(String mod) {
            super(net.minecraftforge.registries.DeferredRegister.create(Registries.ITEM, mod), mod);
        }

        public <T extends Item> DeferredItem<T> registerItem(String name, Function<Item.Properties, ? extends T> maker, Item.Properties properties) {
            return new DeferredItem<>(inner.register(name, () -> maker.apply(properties)));
        }

        public DeferredItem<Item> registerSimpleItem(String name, Item.Properties properties) {
            return registerItem(name, Item::new, properties);
        }

        public DeferredItem<BlockItem> registerSimpleBlockItem(DeferredBlock<?> block) {
            return registerSimpleBlockItem(block, new Item.Properties());
        }

        public DeferredItem<BlockItem> registerSimpleBlockItem(DeferredBlock<?> block, Item.Properties properties) {
            return registerItem(block.name, p -> new BlockItem(block.get(), p), properties);
        }
    }

    public static class Blocks extends DeferredRegister<Block> {
        Blocks(String mod) {
            super(net.minecraftforge.registries.DeferredRegister.create(Registries.BLOCK, mod), mod);
        }

        public <T extends Block> DeferredBlock<T> registerBlock(String name, Function<BlockBehaviour.Properties, ? extends T> maker, BlockBehaviour.Properties properties) {
            return new DeferredBlock<>(name, inner.register(name, () -> maker.apply(properties)));
        }
    }

    /** Компонентов предмета в 1.20.1 нет: значения лежат в теге предмета. */
    public static class DataComponents {
        private final String mod;

        DataComponents(String mod) {
            this.mod = mod;
        }

        public <T> DeferredHolder<DataComponentType<?>, DataComponentType<T>> registerComponentType(String name, UnaryOperator<DataComponentType.Builder<T>> setup) {
            DataComponentType<T> type = setup.apply(new DataComponentType.Builder<>()).build(mod + ":" + name);
            return new DeferredHolder<>(() -> type);
        }

        public void register(IEventBus bus) {}
    }
}
