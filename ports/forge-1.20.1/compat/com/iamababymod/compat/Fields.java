package com.iamababymod.compat;

import java.lang.reflect.Field;

/** Закрытые поля игры: при разработке они под обычным именем, в настоящей игре Forge — под именем SRG. */
public final class Fields {
    private Fields() {}

    public static Field find(Class<?> owner, String... names) {
        for (String name : names) {
            try {
                Field field = owner.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {
                // под другим именем
            }
        }
        throw new IllegalStateException("Нет поля " + String.join("/", names) + " в " + owner);
    }

    @SuppressWarnings("unchecked")
    public static <T> T get(Class<?> owner, Object from, String... names) {
        try {
            return (T) find(owner, names).get(from);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    public static void set(Class<?> owner, Object to, Object value, String... names) {
        try {
            find(owner, names).set(to, value);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
