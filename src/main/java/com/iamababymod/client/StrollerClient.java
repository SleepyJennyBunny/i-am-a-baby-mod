package com.iamababymod.client;

import com.iamababymod.Config;
import com.iamababymod.entity.StrollerEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/** Седок коляски: подсказка про кнопки, запуск мини-игры и сон на ходу. Сон на ручках у няни рисуется так же. */
public final class StrollerClient {
    private static int ride, doze, cartoon, theme;
    private static boolean played;
    private static float lids, lidsOld;

    private StrollerClient() {}

    private static StrollerEntity mine() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.getVehicle() instanceof StrollerEntity s ? s : null;
    }

    private static boolean arms() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.getVehicle() instanceof com.iamababymod.entity.NannyEntity;
    }

    private static boolean hush() {
        return arms() && ((com.iamababymod.entity.NannyEntity) Minecraft.getInstance().player.getVehicle()).getAction() == com.iamababymod.entity.NannyEntity.Action.HUSH;
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        StrollerEntity s = mine();
        lidsOld = lids;
        if (s == null && !arms()) {
            ride = doze = 0;
            lids = lidsOld = 0;
            played = false;
            if (mc.screen instanceof StrollerGame) {
                mc.setScreen(null);
            }
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        ride++;
        boolean asleep = s == null ? hush() : s.state() == StrollerEntity.State.DOZE;
        if (asleep && doze == 0) {
            cartoon = mc.player.getRandom().nextInt(3);
            theme = mc.player.getRandom().nextInt(5);
        }
        doze = asleep ? doze + 1 : 0;
        lids = asleep ? Eyes.fall(doze, Eyes.SPAN) : Mth.approach(lids, 0, 0.05F);
        if (s != null && s.state() == StrollerEntity.State.LULLABY) {
            if (!played && mc.screen == null) {
                played = true;
                mc.setScreen(new StrollerGame());
            }
        } else {
            played = false;
            if (mc.screen instanceof StrollerGame) {
                mc.setScreen(null);
            }
        }
    }

    /** Сон на ходу: веки закрыты, под ними мультик. */
    public static void onSleep(RenderGuiEvent.Pre event) {
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false), closed = Mth.lerp(partial, lidsOld, lids);
        if (mine() == null && !arms() || closed < 0.01F) {
            return;
        }
        GuiGraphics g = event.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight();
        boolean inside = Minecraft.getInstance().options.getCameraType().isFirstPerson(); // со стороны видно, как няня катит спящего
        if (inside && !Eyes.active()) {
            SleepyClient.lids(g, closed * 1.05F);
        }
        if (doze == 0) {
            return;
        }
        float time = Math.max(0, doze + partial - Eyes.SPAN + 15), alpha = Mth.clamp((time - 15) / 25, 0, 1);
        var font = Minecraft.getInstance().font;
        if (inside && Config.DREAMS.get() && alpha > 0) {
            Dreams.cartoon(g, theme, cartoon, time, 0, 0, w, h, alpha);
            int edge = (int) (alpha * 0xE0) << 24 | 0x100A18;
            g.fillGradient(0, 0, w, h / 5, edge, 0x00100A18);
            g.fillGradient(0, h - h / 5, w, h, 0x00100A18, edge);
            if (time % Dreams.SCENE_TICKS > 20 && time % Dreams.SCENE_TICKS < 100) {
                g.drawCenteredString(font, Dreams.title(theme, cartoon, time), w / 2, h / 9, 0xFFF3C4);
            }
        }
        g.drawCenteredString(font, arms() ? Component.translatable("message.iamababymod.carry_wake", Minecraft.getInstance().options.keyUse.getTranslatedKeyMessage())
                : Component.translatable("message.iamababymod.stroller_wake", Minecraft.getInstance().options.keyJump.getTranslatedKeyMessage()), w / 2, h - 62, 0xFFFFFF);
    }

    public static void onGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        StrollerEntity s = mine();
        if (s == null || mc.options.hideGui || mc.screen != null || ride > 200 || s.state() != StrollerEntity.State.RIDE) {
            return;
        }
        GuiGraphics g = event.getGuiGraphics();
        Component hood = Component.translatable("message.iamababymod.stroller_hint_hood", mc.options.keyUse.getTranslatedKeyMessage());
        Component turn = Component.translatable("message.iamababymod.stroller_hint_turn", mc.options.keyJump.getTranslatedKeyMessage());
        int x = g.guiWidth() / 2, y = g.guiHeight() - 92, w = Math.max(mc.font.width(hood), mc.font.width(turn)) / 2 + 7;
        g.fill(x - w, y - 17, x + w, y + 11, 0x80FFFFFF);
        g.fill(x - w + 1, y - 16, x + w - 1, y + 10, 0x90503A5A);
        g.drawCenteredString(mc.font, hood, x, y - 13, 0xFFFFFF);
        g.drawCenteredString(mc.font, turn, x, y - 1, 0xFFC8DC);
    }
}
