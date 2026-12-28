package com.iamababymod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.InBedChatScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * Глазки: моргают всё медленнее, закрываются, а по ту сторону сна медленно открываются.
 * Одни и те же веки для мультиков, для Страны снов и для дороги домой.
 */
public final class Eyes {
    /** Сколько тиков глазки закрываются, если не торопиться. */
    public static final int SPAN = com.iamababymod.diaper.DreamLand.EYES;
    private static final int OPEN = 55, PATIENCE = 100;
    private static int time = -1, span, settled;
    private static boolean opening;
    private static ResourceKey<Level> from;

    private Eyes() {}

    public static void register(IEventBus game) {
        com.iamababymod.diaper.DreamLand.Eyelids.show = Eyes::close;
        game.addListener(Eyes::onTick);
        game.addListener(Eyes::onGui);
        game.addListener(Eyes::onScreen);
    }

    private static void close(int ticks) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            time = settled = 0;
            span = Math.max(1, ticks);
            opening = false;
            from = mc.level.dimension();
        }
    }

    static boolean active() {
        return time >= 0;
    }

    /** Глаза уже закрыты совсем. */
    static boolean shut() {
        return time >= span && !opening && time >= 0;
    }

    private static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            time = mc.screen instanceof ReceivingLevelScreen ? time : -1;
            return;
        }
        if (time < 0 || mc.isPaused()) {
            return;
        }
        time++;
        if (opening) {
            time = time >= OPEN ? -1 : time;
        } else if (time >= span) {
            boolean there = mc.level.dimension() != from && !(mc.screen instanceof ReceivingLevelScreen);
            settled = there ? settled + 1 : 0;
            if (settled > (com.iamababymod.diaper.DreamLand.in(mc.level) ? 8 : 24) || time > span + PATIENCE && !there) {
                opening = true;
                time = 0;
            }
        }
    }

    private static float smooth(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** Насколько закрыты глаза: два медленных моргания, каждое глубже, и на третий раз уже не открываем. */
    static float fall(float time, float span) {
        float u = time / span;
        if (u >= 1 || span < 50) {
            return smooth(u);
        }
        float heavy = 0.45F * smooth(u / 0.68F);
        if (u < 0.68F) {
            boolean first = u < 0.32F;
            float wave = Mth.sin((first ? u / 0.32F : (u - 0.32F) / 0.36F) * Mth.PI);
            return Mth.lerp(wave * wave * (first ? 0.75F : 1), heavy, 1);
        }
        return Mth.lerp(smooth((u - 0.68F) / 0.32F), heavy, 1);
    }

    /** Просыпаемся: приоткрыли, зажмурились, открыли. */
    private static float rise(float time) {
        float u = time / OPEN;
        return u < 0.4F ? 1 - 0.55F * smooth(u / 0.4F) : u < 0.62F ? 0.45F + 0.35F * smooth((u - 0.4F) / 0.22F) : 0.8F * (1 - smooth((u - 0.62F) / 0.38F));
    }

    private static void draw(GuiGraphics g, float partial) {
        float closed = opening ? rise(time + partial) : fall(time + partial, span);
        if (closed > 0.005F) {
            SleepyClient.lids(g, closed * 1.05F);
        }
    }

    private static void onGui(RenderGuiEvent.Post event) {
        if (time >= 0 && !(Minecraft.getInstance().screen instanceof InBedChatScreen)) {
            draw(event.getGuiGraphics(), event.getPartialTick().getGameTimeDeltaPartialTick(false));
        }
    }

    /** Пока грузится сон, вместо серого экрана остаются закрытые глазки. */
    private static void onScreen(ScreenEvent.Render.Post event) {
        if (time >= 0 && event.getScreen() instanceof ReceivingLevelScreen) {
            event.getGuiGraphics().fill(0, 0, event.getScreen().width, event.getScreen().height, 400, 0xFF100A18);
        }
    }
}
