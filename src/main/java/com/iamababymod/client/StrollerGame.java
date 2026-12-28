package com.iamababymod.client;

import com.iamababymod.MyMod;
import com.iamababymod.entity.StrollerEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Мини-игра «не засни»: сонные мультяшки плывут к середине и опускают веки. Щёлкни по ним, пока не доплыли; звёздочка бодрит. Размеры в сотых долях высоты экрана. */
public class StrollerGame extends Screen {
    /** Сколько тиков продержаться. */
    static final int LENGTH = 700;
    private static final String[][] CASTS = {{"sheep", "moon", "cloud", "teddy", "owl"}, {"whale", "fish", "octopus", "bubble", "crab"}, {"ufo", "rocket", "planet", "astronaut", "cow"}};
    /** Каким мультиком затягивает небо: луна, море, ракета. */
    private static final int[] THEMES = {1, 3, 4};
    private static final int RAYS = 12;

    private static class Toon {
        final String sprite;
        final boolean star;
        final float vx, vy, phase;
        float x, y, oldX, oldY;
        /** Меньше нуля — ещё плывёт, иначе сколько тиков назад лопнул. */
        int popped = -1;
        boolean yawned;

        Toon(String sprite, boolean star, float x, float y, float vx, float vy, float phase) {
            this.sprite = sprite;
            this.star = star;
            this.x = oldX = x;
            this.y = oldY = y;
            this.vx = vx;
            this.vy = vy;
            this.phase = phase;
        }
    }

    private final List<Toon> toons = new ArrayList<>();
    private final RandomSource random = RandomSource.create();
    private final int cast = random.nextInt(CASTS.length);
    private int ticks, spawnIn = 30, spawned, score, keyPause;
    private float sleepy = 0.12F, sleepyOld = 0.12F;
    private boolean over;

    public StrollerGame() {
        super(Component.translatable("message.iamababymod.stay_awake"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {}

    private void finish(int outcome) {
        if (!over) {
            over = true;
            PacketDistributor.sendToServer(new StrollerEntity.Result(outcome));
            if (minecraft != null) {
                minecraft.setScreen(null);
            }
        }
    }

    /** Esc: не хочу играть, просто поедем. */
    @Override
    public void onClose() {
        finish(StrollerEntity.Result.SKIPPED);
    }

    private float middle() {
        return 50F * width / height;
    }

    @Override
    public void tick() {
        ticks++;
        keyPause = Math.max(0, keyPause - 1);
        sleepyOld = sleepy;
        sleepy = Math.max(0, sleepy + 0.0010F);
        if (--spawnIn <= 0 && ticks < LENGTH - 40) {
            spawn();
            spawnIn = Math.max(13, 26 - ticks / 45);
        }
        for (Toon toon : toons) {
            toon.oldX = toon.x;
            toon.oldY = toon.y;
            if (toon.popped >= 0) {
                toon.popped++;
                continue;
            }
            toon.x += toon.vx;
            toon.y += toon.vy;
            if (!toon.star && Math.hypot(toon.x - middle(), toon.y - 50) < 9) {
                toon.popped = 0;
                toon.yawned = true;
                sleepy += 0.13F;
                minecraft.player.playSound(MyMod.SOUND_PURR.get(), 0.6F, 1.3F);
            }
        }
        toons.removeIf(t -> t.popped > 16 || t.star && (t.x < -30 || t.x > 2 * middle() + 30));
        if (sleepy >= 1) {
            finish(StrollerEntity.Result.SLEPT);
        } else if (ticks >= LENGTH) {
            minecraft.player.playSound(MyMod.SOUND_MOBILE.get(), 0.5F, 1.3F);
            finish(StrollerEntity.Result.WON);
        }
    }

    private void spawn() {
        float m = middle();
        if (++spawned % 6 == 0) { // звёздочка пролетает мимо, успей поймать
            boolean left = random.nextBoolean();
            toons.add(new Toon("star", true, left ? -8 : 2 * m + 8, 18 + random.nextFloat() * 50, left ? 1.1F : -1.1F, 0, random.nextFloat() * 6));
            return;
        }
        float angle = random.nextFloat() * Mth.TWO_PI, far = m + 14, x = m + Mth.cos(angle) * far, y = 50 + Mth.sin(angle) * 62;
        float time = 105 - Math.min(35, ticks / 16F);
        String[] sprites = CASTS[cast];
        toons.add(new Toon(sprites[random.nextInt(sprites.length)], false, x, y, (m - x) / time, (50 - y) / time, random.nextFloat() * 6));
    }

    private void pop(Toon toon) {
        toon.popped = 0;
        score++;
        sleepy = Math.max(0, sleepy - (toon.star ? 0.14F : 0.018F));
        minecraft.player.playSound(toon.star ? MyMod.SOUND_LULLABY.get() : MyMod.SOUND_TEDDY.get(), 0.4F, toon.star ? 1.8F : 1.1F + random.nextFloat() * 0.5F);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        float x = (float) (mouseX * 100 / height), y = (float) (mouseY * 100 / height);
        toons.stream().filter(t -> t.popped < 0 && Math.hypot(t.x - x, t.y - y) < 11)
                .min(java.util.Comparator.comparingDouble(t -> Math.hypot(t.x - x, t.y - y))).ifPresent(this::pop);
        return true;
    }

    /** Пробел прогоняет ближайшего, но не чаще раза в секунду с небольшим: одним пробелом не победить. */
    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_SPACE) {
            if (keyPause == 0) {
                keyPause = 24;
                toons.stream().filter(t -> t.popped < 0 && t.x > 0 && t.x < 2 * middle() && t.y > 0 && t.y < 100)
                        .min(java.util.Comparator.comparingDouble(t -> Math.hypot(t.x - middle(), t.y - 50))).ifPresent(this::pop);
            }
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        float closed = Mth.clamp(Mth.lerp(partial, sleepyOld, sleepy), 0, 1), time = ticks + partial, unit = height / 100F;
        int px = Math.max(1, Math.round(height / 100F));
        Dreams.cartoon(g, THEMES[cast], cast, time, 0, 0, width, height, 0.15F + closed * 0.6F);
        float blink = Math.max(0, Mth.sin(time * 0.045F) - 0.8F) * closed; // глаза слипаются и открываются
        SleepyClient.lids(g, Math.min(0.9F, closed * 0.62F + blink));
        for (Toon toon : toons) {
            float x = Mth.lerp(partial, toon.oldX, toon.x) * unit, y = (Mth.lerp(partial, toon.oldY, toon.y) + Mth.sin(time * 0.1F + toon.phase) * 1.6F) * unit;
            if (toon.popped >= 0) {
                float t = (toon.popped + partial) / 16F;
                if (toon.yawned) {
                    g.drawCenteredString(font, "z-z-Z", (int) x, (int) (y - 14 * unit * t), (int) (Mth.clamp(1 - t, 0.05F, 1) * 255) << 24 | 0xC9B8FF);
                } else {
                    for (int i = 0; i < RAYS; i++) { // лопнул конфетти
                        float a = i * Mth.TWO_PI / RAYS + toon.phase, r = (4 + 14 * t) * unit;
                        int colour = new int[] {0xF7A8C4, 0xFFD966, 0x7FB4EE}[i % 3], size = Math.max(1, Math.round(2 * px * (1 - t))), cx = (int) (x + Mth.cos(a) * r), cy = (int) (y + Mth.sin(a) * r);
                        g.fill(cx, cy, cx + size, cy + size, 0xFF000000 | colour);
                    }
                }
                continue;
            }
            Dreams.sprite(g, toon.sprite, x, y, px, toon.star ? 1.1F : 1 + Mth.sin(time * 0.13F + toon.phase) * 0.05F, 1, Mth.sin(time * 0.08F + toon.phase) * 10, 1);
            if (!toon.star && ticks % 40 < 24) {
                g.drawString(font, "z", (int) (x + 8 * unit), (int) (y - 11 * unit), 0xFFE3D8FF, true);
            }
        }
        // Шкала: сколько ещё продержаться, и бодрость
        int w = Math.min(200, width - 40), left = (width - w) / 2;
        g.drawCenteredString(font, title, width / 2, 10, 0xFFF3C4);
        bar(g, left, 23, w, 1 - (ticks + partial) / LENGTH, 0xFFFFD966);
        bar(g, left, 31, w, 1 - closed, closed > 0.7F && ticks % 10 < 5 ? 0xFFFFFFFF : 0xFFF58FB2);
        g.drawCenteredString(font, Component.translatable("message.iamababymod.stay_awake_score", score), width / 2, 42, 0xFFFFFF);
        if (ticks < 160) {
            g.drawCenteredString(font, Component.translatable("message.iamababymod.stay_awake_hint"), width / 2, 58, 0xFFFFFF);
            g.drawCenteredString(font, Component.translatable("message.iamababymod.stay_awake_star"), width / 2, 70, 0xFFE48A);
        }
    }

    private static void bar(GuiGraphics g, int x, int y, int w, float full, int colour) {
        g.fill(x - 1, y - 1, x + w + 1, y + 5, 0xA0FFFFFF);
        g.fill(x, y, x + w, y + 4, 0xC0503A5A);
        g.fill(x, y, x + (int) (w * Mth.clamp(full, 0, 1)), y + 4, colour);
    }

    /** Для показа в gradlew runDemo: щёлкнуть по ближайшему к середине. */
    public void demoClick() {
        toons.stream().filter(t -> t.popped < 0 && t.x > 0 && t.x < 2 * middle()).min(java.util.Comparator.comparingDouble(t -> Math.hypot(t.x - middle(), t.y - 50)))
                .ifPresent(t -> mouseClicked(t.x * height / 100, t.y * height / 100, 0));
    }
}
