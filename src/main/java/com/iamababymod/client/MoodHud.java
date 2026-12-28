package com.iamababymod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.iamababymod.Config;
import com.iamababymod.MyMod;
import com.iamababymod.diaper.Mood;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/** Значок настроения справа от хотбара и полоска веселья под ним. Сменилось — мордочка подпрыгнет и подпишется. */
public final class MoodHud {
    private static final int SHOW = 3500;
    private static Mood mood;
    private static int fun;
    private static long changed;

    private MoodHud() {}

    public static void show(Mood.Sync sync) {
        Mood now = Mood.values()[Mth.clamp(sync.mood(), 0, Mood.values().length - 1)];
        if (now != mood) {
            changed = System.currentTimeMillis();
        }
        mood = now;
        fun = sync.fun();
    }

    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        mood = null;
    }

    static void face(GuiGraphics g, Mood mood, int x, int y, int size) {
        RenderSystem.enableBlend();
        g.blit(MyMod.id("textures/gui/mood/" + mood.id() + ".png"), x, y, size, size, 0, 0, 16, 16, 16, 16);
    }

    static void bar(GuiGraphics g, int x, int y, int w, int h, int percent, int color) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF5A4460);
        g.fill(x, y, x + w, y + h, 0xFFFFF8EE);
        g.fill(x, y, x + w * Mth.clamp(percent, 0, 100) / 100, y + h, color);
    }

    public static void onGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mood == null || mc.player == null || mc.options.hideGui || mc.player.isSpectator() || mc.player.isSleeping() || !Config.MOOD_ICON.get()) {
            return;
        }
        GuiGraphics g = event.getGuiGraphics();
        int x = g.guiWidth() / 2 + 122, y = g.guiHeight() - 21;
        long since = System.currentTimeMillis() - changed;
        int hop = since < 900 ? (int) (Math.abs(Math.sin(since / 150.0)) * 5 * (1 - since / 900F)) : 0;
        face(g, mood, x, y - hop, 16);
        bar(g, x + 1, y + 17, 14, 2, fun, 0xFFFF8FB4);
        if (since < SHOW) {
            Component name = Component.translatable("mood.iamababymod." + mood.id());
            int alpha = (int) (Mth.clamp((SHOW - since) / 500F, 0.1F, 1) * 255);
            g.drawString(mc.font, name, Math.min(x + 8 - mc.font.width(name) / 2, g.guiWidth() - mc.font.width(name) - 2), y - 12, alpha << 24 | 0xFFD6E4);
        }
    }
}
