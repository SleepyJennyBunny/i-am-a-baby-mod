package com.iamababymod.compat;

import java.util.function.Supplier;

/** Зарегистрированная вещь: в 1.20.1 это просто ссылка, которая заполняется позже. */
public class DeferredHolder<R, T extends R> implements Supplier<T> {
    private final Supplier<? extends T> value;

    public DeferredHolder(Supplier<? extends T> value) {
        this.value = value;
    }

    @Override
    public T get() {
        return value.get();
    }
}
