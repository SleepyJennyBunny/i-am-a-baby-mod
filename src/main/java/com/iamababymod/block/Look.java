package com.iamababymod.block;

import javax.annotation.Nullable;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** Расцветка мебели для детской. Меняется краской прямо на месте. */
public enum Look implements StringRepresentable {
    PINK, BLUE, MINT, LILAC;

    public static final EnumProperty<Look> PROPERTY = EnumProperty.create("look", Look.class);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    /** Любая краска ложится в самую близкую из четырёх расцветок. */
    @Nullable
    public static Look of(DyeColor dye) {
        return switch (dye) {
            case PINK, RED, ORANGE, WHITE -> PINK;
            case LIGHT_BLUE, BLUE, CYAN, LIGHT_GRAY -> BLUE;
            case LIME, GREEN, YELLOW -> MINT;
            case PURPLE, MAGENTA -> LILAC;
            default -> null;
        };
    }
}
