package com.iamababymod;

import java.nio.file.Path;
import net.minecraft.world.entity.Entity;

/** На 1.20.1 мод сразу вышел под именем iamababymod, переносить нечего. */
public final class Legacy {
    private Legacy() {}

    public static String text(String old) {
        return old;
    }

    public static void name(Entity entity) {}

    public static void move(Path from, Path to) {}
}
