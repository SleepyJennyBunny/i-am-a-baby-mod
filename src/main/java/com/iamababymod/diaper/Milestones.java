package com.iamababymod.diaper;

import com.iamababymod.MyMod;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.level.ServerPlayer;

/** Достижения, которые выдаёт код (условие minecraft:impossible в data/iamababymod/advancement). */
public final class Milestones {
    private Milestones() {}

    public static void award(ServerPlayer player, String name, String criterion) {
        AdvancementHolder advancement = player.server.getAdvancements().get(MyMod.id(name));
        if (advancement != null) {
            player.getAdvancements().award(advancement, criterion);
        }
    }
}
