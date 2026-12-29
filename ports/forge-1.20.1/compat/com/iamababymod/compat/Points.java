package com.iamababymod.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public final class Points {
    private Points() {}

    public static Vec3 getBottomCenter(BlockPos pos) {
        return Vec3.atBottomCenterOf(pos);
    }
}
