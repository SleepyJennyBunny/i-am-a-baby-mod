package com.iamababymod.compat;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/** Прибавки к атрибутам: в 1.21 у них имя, в 1.20.1 — UUID, который здесь получается из имени. */
public final class Mods {
    private Mods() {}

    public static UUID uuid(ResourceLocation id) {
        return UUID.nameUUIDFromBytes(id.toString().getBytes(StandardCharsets.UTF_8));
    }

    public static AttributeModifier of(ResourceLocation id, double amount, AttributeModifier.Operation how) {
        return new AttributeModifier(uuid(id), id.toString(), amount, how);
    }

    public static boolean has(AttributeInstance value, ResourceLocation id) {
        return value.getModifier(uuid(id)) != null;
    }

    public static void remove(AttributeInstance value, ResourceLocation id) {
        value.removeModifier(uuid(id));
    }
}
