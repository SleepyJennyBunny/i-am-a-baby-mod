package com.iamababymod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.iamababymod.MyMod;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Пиксельные мультики для снов. Сцена — это небо, земля и несколько героев, каждый двигается по-своему. */
final class Dreams {
    /** Как двигается герой; x и y — доли экрана, size — размах, speed — скорость. */
    private enum Move { STAY, WALK, HOP, FLOAT, LEAP, RISE, FALL, ORBIT, POP }

    private record Actor(String sprite, Move move, float x, float y, float size, float speed, int scale) {}

    private record Scene(int skyTop, int skyBottom, int ground, List<Actor> actors) {}

    private record Size(int w, int h) {}

    private static final Map<String, Size> SIZES = new HashMap<>();
    /** По три мультика на тему: обычная кровать, луна, лес, море, ракета. */
    private static final Scene[][] CARTOONS = {
            {scene(0x3B2F63, 0x8C6BB1, 0x5C4A86, // котёнок в коробке: то ли есть, то ли нет
                    actor("star", Move.FLOAT, 0.15F, 0.2F, 3, 0.05F), actor("star", Move.FLOAT, 0.8F, 0.15F, 3, 0.04F), actor("moon", Move.STAY, 0.85F, 0.3F, 0, 0),
                    actor("kitten", Move.POP, 0.5F, 0.70F, 16, 0.045F, 2), actor("box", Move.STAY, 0.5F, 0.82F, 0, 0, 2), actor("ball", Move.HOP, 0, 0.9F, 9, 0.5F)),
             scene(0xF6A6B8, 0xFFE3C2, 0x8CCB8A, // парад мишек
                    actor("cloud", Move.WALK, 0, 0.15F, 0, 0.15F), actor("cloud", Move.WALK, 0.5F, 0.28F, 0, 0.1F), actor("tree", Move.STAY, 0.12F, 0.72F, 0, 0), actor("tree", Move.STAY, 0.9F, 0.72F, 0, 0),
                    actor("teddy", Move.HOP, 0, 0.84F, 5, 0.45F, 2), actor("teddy", Move.HOP, 0.2F, 0.84F, 5, 0.45F, 2), actor("teddy", Move.HOP, 0.4F, 0.84F, 5, 0.45F, 2), actor("ball", Move.HOP, 0.58F, 0.88F, 14, 0.45F, 2)),
             scene(0x121B45, 0x3A3F86, 0x2A2C66, // звёздочка, которая боялась темноты
                    actor("moon", Move.FLOAT, 0.25F, 0.3F, 3, 0.04F, 2), actor("star", Move.ORBIT, 0.25F, 0.3F, 34, 0.03F, 2), actor("star", Move.FLOAT, 0.7F, 0.2F, 2, 0.06F), actor("star", Move.FLOAT, 0.85F, 0.45F, 2, 0.05F), actor("star", Move.FLOAT, 0.55F, 0.12F, 2, 0.07F),
                    actor("kitten", Move.STAY, 0.72F, 0.84F, 0, 0, 2))},
            {scene(0x0E1440, 0x3D4B94, 0x4E8A62, // корова прыгает через луну
                    actor("star", Move.FLOAT, 0.12F, 0.3F, 2, 0.05F), actor("star", Move.FLOAT, 0.9F, 0.2F, 2, 0.06F), actor("moon", Move.STAY, 0.5F, 0.5F, 0, 0, 2), actor("cow", Move.LEAP, 0, 0.84F, 62, 0.5F, 2), actor("fence", Move.STAY, 0.2F, 0.86F, 0, 0), actor("fence", Move.STAY, 0.26F, 0.86F, 0, 0)),
             scene(0x1B1F55, 0x7864B0, 0xC9C2E8, // звёздный снегопад
                    actor("star", Move.FALL, 0.1F, 0, 6, 0.3F), actor("star", Move.FALL, 0.3F, 0.4F, 6, 0.24F), actor("star", Move.FALL, 0.55F, 0.7F, 6, 0.33F), actor("star", Move.FALL, 0.75F, 0.2F, 6, 0.27F), actor("star", Move.FALL, 0.92F, 0.55F, 6, 0.3F),
                    actor("moon", Move.STAY, 0.82F, 0.25F, 0, 0), actor("sheep", Move.HOP, 0, 0.85F, 8, 0.35F, 2), actor("kitten", Move.HOP, 0.3F, 0.85F, 4, 0.35F, 2)),
             scene(0x24123F, 0x6A3F8F, 0x3B2A60, // луна качает котёнка
                    actor("moon", Move.FLOAT, 0.5F, 0.42F, 5, 0.05F, 3), actor("kitten", Move.FLOAT, 0.52F, 0.16F, 5, 0.05F, 2), actor("cloud", Move.WALK, 0, 0.65F, 0, 0.18F, 2), actor("cloud", Move.WALK, 0.5F, 0.76F, 0, 0.12F, 2), actor("note", Move.RISE, 0.3F, 0, 6, 0.2F), actor("note", Move.RISE, 0.72F, 0.5F, 6, 0.24F))},
            {scene(0x9AD6C4, 0xE9F7C9, 0x6FB36B, // ёжик и яблоко
                    actor("tree", Move.STAY, 0.15F, 0.66F, 0, 0, 2), actor("tree", Move.STAY, 0.85F, 0.66F, 0, 0, 2), actor("mushroom", Move.STAY, 0.32F, 0.88F, 0, 0), actor("mushroom", Move.STAY, 0.68F, 0.9F, 0, 0), actor("hedgehog", Move.WALK, 0, 0.86F, 0, 0.35F, 2), actor("apple", Move.WALK, -0.01F, 0.74F, 0, 0.35F, 2)),
             scene(0x10243A, 0x27574F, 0x1E4034, // сова и светлячки
                    actor("tree", Move.STAY, 0.2F, 0.6F, 0, 0, 3), actor("tree", Move.STAY, 0.8F, 0.64F, 0, 0, 2), actor("owl", Move.FLOAT, 0.5F, 0.45F, 5, 0.06F, 2), actor("firefly", Move.ORBIT, 0.5F, 0.45F, 34, 0.05F), actor("firefly", Move.ORBIT, 0.5F, 0.5F, 46, -0.035F), actor("firefly", Move.ORBIT, 0.3F, 0.7F, 16, 0.06F), actor("firefly", Move.ORBIT, 0.75F, 0.7F, 20, -0.05F)),
             scene(0xF3B56B, 0xFFE9B8, 0xB98246, // белка и жёлуди
                    actor("tree", Move.STAY, 0.1F, 0.66F, 0, 0, 2), actor("squirrel", Move.FLOAT, 0.5F, 0.82F, 2, 0.2F, 2), actor("acorn", Move.ORBIT, 0.5F, 0.5F, 20, 0.1F, 2), actor("acorn", Move.ORBIT, 0.505F, 0.5F, -20, 0.1F, 2), actor("mushroom", Move.HOP, 0, 0.88F, 10, 0.3F), actor("mushroom", Move.HOP, 0.15F, 0.88F, 10, 0.3F))},
            {scene(0x7EC8F0, 0xCDEBFA, 0x3E86C4, // кит с фонтанчиком
                    actor("cloud", Move.WALK, 0.3F, 0.15F, 0, 0.12F), actor("whale", Move.FLOAT, 0.5F, 0.72F, 4, 0.05F, 3), actor("drop", Move.LEAP, 0.38F, 0.55F, 20, 0.12F), actor("drop", Move.LEAP, 0.42F, 0.55F, 26, 0.12F), actor("star", Move.FLOAT, 0.85F, 0.2F, 2, 0.05F)),
             scene(0x1B4F8F, 0x3FA7B8, 0xE2CE9A, // осьминог дирижирует рыбками
                    actor("octopus", Move.FLOAT, 0.5F, 0.55F, 5, 0.08F, 3), actor("fish", Move.WALK, 0, 0.25F, 0, -0.3F, 2), actor("fish", Move.WALK, 0.15F, 0.32F, 0, -0.3F), actor("fish", Move.WALK, 0.6F, 0.75F, 0, -0.4F), actor("bubble", Move.RISE, 0.2F, 0, 5, 0.3F), actor("bubble", Move.RISE, 0.8F, 0.5F, 5, 0.25F), actor("note", Move.RISE, 0.62F, 0.3F, 5, 0.2F)),
             scene(0xFFC3A0, 0xFFE8CF, 0xE9D29B, // крабик танцует
                    actor("moon", Move.STAY, 0.78F, 0.3F, 0, 0), actor("crab", Move.FLOAT, 0.5F, 0.82F, 6, 0.2F, 3), actor("crab", Move.HOP, 0, 0.9F, 5, 0.25F), actor("crab", Move.HOP, 0.5F, 0.9F, 5, 0.25F), actor("note", Move.RISE, 0.35F, 0.2F, 6, 0.25F), actor("note", Move.RISE, 0.65F, 0.6F, 6, 0.25F))},
            {scene(0x0A0E2B, 0x2A2360, 0x443A7D, // ракета летит к планете
                    actor("star", Move.FALL, 0.1F, 0, 2, 0.5F), actor("star", Move.FALL, 0.85F, 0.5F, 2, 0.6F), actor("star", Move.FALL, 0.65F, 0.8F, 2, 0.45F), actor("planet", Move.FLOAT, 0.8F, 0.25F, 4, 0.04F, 2), actor("rocket", Move.FLOAT, 0.4F, 0.5F, 7, 0.1F, 3)),
             scene(0x101a3f, 0x3A2F70, 0xBDB8D6, // космонавт ловит звёздочку
                    actor("planet", Move.STAY, 0.15F, 0.25F, 0, 0), actor("astronaut", Move.LEAP, 0, 0.8F, 40, 0.3F, 2), actor("star", Move.LEAP, 0.09F, 0.62F, 44, 0.3F, 2), actor("star", Move.FLOAT, 0.7F, 0.15F, 2, 0.05F)),
             scene(0x13213D, 0x4A5C92, 0x5B9A66, // тарелка катает корову
                    actor("moon", Move.STAY, 0.12F, 0.2F, 0, 0), actor("ufo", Move.FLOAT, 0.5F, 0.3F, 4, 0.08F, 3), actor("cow", Move.FLOAT, 0.5F, 0.6F, 14, 0.06F, 2), actor("cow", Move.STAY, 0.2F, 0.86F, 0, 0), actor("sheep", Move.HOP, 0, 0.88F, 6, 0.25F), actor("star", Move.FLOAT, 0.88F, 0.15F, 2, 0.05F))}};
    private static final Scene MEADOW = scene(0x1A2358, 0x6E7FC2, 0x5E9E68, actor("moon", Move.STAY, 0.82F, 0.24F, 0, 0), actor("star", Move.FLOAT, 0.2F, 0.2F, 2, 0.05F), actor("star", Move.FLOAT, 0.5F, 0.12F, 2, 0.06F),
            actor("cloud", Move.WALK, 0.1F, 0.35F, 0, -0.1F));

    private Dreams() {}

    private static Actor actor(String sprite, Move move, float x, float y, float size, float speed) {
        return actor(sprite, move, x, y, size, speed, 1);
    }

    private static Actor actor(String sprite, Move move, float x, float y, float size, float speed, int scale) {
        return new Actor(sprite, move, x, y, size, speed, scale);
    }

    private static Scene scene(int top, int bottom, int ground, Actor... actors) {
        return new Scene(top, bottom, ground, List.of(actors));
    }

    static final int SCENE_TICKS = 200;

    /** Мультик темы на прямоугольнике экрана: сцены сменяют друг друга плавно. */
    static void cartoon(GuiGraphics g, int theme, int number, float time, int x, int y, int w, int h, float alpha) {
        Scene[] scenes = CARTOONS[Mth.clamp(theme, 0, CARTOONS.length - 1)];
        float into = time % SCENE_TICKS;
        int now = number + (int) time / SCENE_TICKS;
        draw(g, scenes[Math.floorMod(now, scenes.length)], time, x, y, w, h, alpha);
        if (into > SCENE_TICKS - 20) {
            draw(g, scenes[Math.floorMod(now + 1, scenes.length)], time, x, y, w, h, alpha * smooth((into - SCENE_TICKS + 20) / 20));
        }
    }

    /** Название мультика, как на титрах. */
    static Component title(int theme, int number, float time) {
        return Component.translatable("dream.iamababymod." + Mth.clamp(theme, 0, CARTOONS.length - 1) + "." + Math.floorMod(number + (int) time / SCENE_TICKS, 3));
    }

    private static float smooth(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static int pixel(int h) {
        return Math.max(1, Math.round(h / 100F));
    }

    private static void draw(GuiGraphics g, Scene scene, float time, int x, int y, int w, int h, float alpha) {
        int a = (int) (alpha * 255) << 24, horizon = y + (int) (h * 0.8F), px = pixel(h);
        if (alpha < 0.02F) {
            return;
        }
        g.enableScissor(x, y, x + w, y + h);
        int bands = 24; // небо мягкими полосами
        for (int i = 0; i < bands; i++) {
            g.fill(x, y + (horizon - y) * i / bands, x + w, y + (horizon - y) * (i + 1) / bands, a | mix(scene.skyTop, scene.skyBottom, i / (bands - 1F)));
        }
        hills(g, time * 0.05F, x, w, horizon, 13 * px, 97 * px, px, a | mix(scene.skyBottom, scene.ground, 0.35F));
        hills(g, time * 0.12F + 400, x, w, horizon, 7 * px, 61 * px, px, a | mix(scene.skyBottom, scene.ground, 0.65F));
        g.fill(x, horizon, x + w, y + h, a | scene.ground);
        g.fill(x, horizon, x + w, horizon + px, a | mix(scene.ground, 0xFFFFFF, 0.3F));
        for (Actor actor : scene.actors) {
            act(g, actor, time, x, y, w, h, px, alpha);
        }
        g.disableScissor();
    }

    /** Холмы вдалеке медленно едут: сразу видно, что мультик живой. */
    private static void hills(GuiGraphics g, float shift, int x, int w, int horizon, int high, int wide, int px, int colour) {
        for (int i = 0; i < w; i += px) {
            float up = 0.55F + 0.3F * Mth.sin((i + shift * px) / wide * Mth.TWO_PI) + 0.15F * Mth.sin((i + shift * px) / wide * 13);
            g.fill(x + i, horizon - Math.round(up * high), Math.min(x + i + px, x + w), horizon, colour);
        }
    }

    /** Тень на земле: чем выше герой, тем она меньше. */
    private static void shadow(GuiGraphics g, float cx, float ground, float width, float up, int px, float alpha) {
        float size = width * (1 - 0.5F * Mth.clamp(up, 0, 1));
        int a = (int) (alpha * 70) << 24;
        g.fill((int) (cx - size / 2), (int) ground, (int) (cx + size / 2), (int) ground + 2 * px, a);
        g.fill((int) (cx - size * 0.35F), (int) ground - px, (int) (cx + size * 0.35F), (int) ground + 3 * px, a);
    }

    private static void act(GuiGraphics g, Actor actor, float time, int x, int y, int w, int h, int px, float alpha) {
        float cx = x + actor.x * w, cy = y + actor.y * h, t = time * actor.speed;
        float wide = w + 80 * px, walk = Mth.positiveModulo(actor.x * wide + t * px * 2, wide) - 40 * px + x;
        float stretchX = 1, stretchY = 1, turn = 0;
        switch (actor.move) {
            case WALK -> {
                cx = walk;
                cy += Mth.sin(time * 0.15F + actor.x * 9) * px;
            }
            case HOP -> {
                cx = walk;
                float beat = Mth.positiveModulo(time * 0.05F + actor.x * 2.9F, 1), up = 4 * beat * (1 - beat);
                float land = Math.max(0, 1 - up * 5); // приземлился: сплющился и снова вытянулся
                shadow(g, cx, cy + size(actor).h * actor.scale * px / 2F - px, size(actor).w * actor.scale * px * 0.8F, up, px, alpha);
                cy -= up * actor.size * px * 1.6F;
                stretchX = 1 + land * 0.16F;
                stretchY = 1 - land * 0.18F;
                turn = (0.5F - beat) * -8;
            }
            case FLOAT -> {
                cy += Mth.sin(t + actor.x * 20) * actor.size * px;
                turn = Mth.sin(t * 0.7F + actor.x * 11) * 4;
            }
            case LEAP -> {
                if (actor.size < 30 && actor.speed < 0.2F) { // капли фонтана взлетают на месте
                    float jump = Mth.positiveModulo(t * 0.4F + actor.x * 7, 1);
                    cx += (jump - 0.5F) * 14 * px * (actor.x < 0.4F ? -1 : 1);
                    cy -= 4 * jump * (1 - jump) * actor.size * px;
                } else {
                    cx = walk;
                    float across = Mth.clamp((cx - x - w * 0.22F) / (w * 0.56F), 0, 1);
                    cy -= 4 * across * (1 - across) * actor.size * px;
                    turn = across > 0 && across < 1 ? (across - 0.5F) * 50 : 0;
                }
            }
            case RISE, FALL -> {
                float path = Mth.positiveModulo(actor.y + time * actor.speed * 0.015F, 1);
                cy = y + (actor.move == Move.RISE ? 1 - path : path) * (h + 20 * px) - 10 * px;
                cx += Mth.sin(time * 0.05F + actor.y * 9) * actor.size * px;
            }
            case ORBIT -> {
                cx += Mth.cos(t) * actor.size * px;
                cy += Mth.sin(t) * actor.size * px * 0.7F;
            }
            case POP -> cy += (1 - smooth(Mth.sin(t) * 1.6F)) * actor.size * px;
            case STAY -> stretchY = 1 + Mth.sin(time * 0.08F + actor.x * 7) * 0.015F; // дышит
        }
        sprite(g, actor.sprite, cx, cy, px * actor.scale, stretchX, stretchY, turn, alpha);
    }

    private static Size size(Actor actor) {
        return SIZES.computeIfAbsent(actor.sprite, Dreams::size);
    }

    private static void sprite(GuiGraphics g, String name, float cx, float cy, int scale, float alpha) {
        sprite(g, name, cx, cy, scale, 1, 1, 0, alpha);
    }

    /** Герой с серединой в (cx, cy): движется плавно, умеет сплющиваться и наклоняться, а ноги остаются на месте. */
    static void sprite(GuiGraphics g, String name, float cx, float cy, int scale, float stretchX, float stretchY, float turn, float alpha) {
        Size size = SIZES.computeIfAbsent(name, Dreams::size);
        int w = size.w * scale, h = size.h * scale;
        RenderSystem.enableBlend();
        g.setColor(1, 1, 1, alpha);
        g.pose().pushPose();
        g.pose().translate(cx, cy + h / 2F, 0);
        g.pose().scale(stretchX, stretchY, 1);
        g.pose().translate(0, -h / 2F, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(turn));
        g.pose().translate(-w / 2F, -h / 2F, 0);
        g.blit(texture(name), 0, 0, w, h, 0, 0, size.w, size.h, size.w, size.h);
        g.pose().popPose();
        g.setColor(1, 1, 1, 1);
    }

    private static ResourceLocation texture(String name) {
        return MyMod.id("textures/gui/dream/" + name + ".png");
    }

    private static Size size(String name) {
        try (var in = net.minecraft.client.Minecraft.getInstance().getResourceManager().open(texture(name)); var image = com.mojang.blaze3d.platform.NativeImage.read(in)) {
            return new Size(image.getWidth(), image.getHeight());
        } catch (java.io.IOException e) {
            return new Size(16, 16);
        }
    }

    private static int mix(int a, int b, float t) {
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            out |= (int) Mth.lerp(t, a >> shift & 255, b >> shift & 255) << shift;
        }
        return out;
    }

    /** Музыкальный сон: ноты плывут, а круги расходятся в такт. */
    static void music(GuiGraphics g, float time, int w, int h, float alpha) {
        int px = pixel(h);
        draw(g, scene(0x221747, 0x57408F, 0x2C1F57), time, 0, 0, w, h, alpha);
        for (int i = 0; i < 9; i++) {
            float height = (0.25F + 0.75F * Math.abs(Mth.sin(time * 0.09F + i * 0.8F))) * h * 0.3F;
            int left = w / 2 + (i - 4) * 14 * px - 5 * px, colour = new int[] {0xF7A8C4, 0xF2A154, 0xFFD966, 0x86C98A, 0x7DE0D2, 0x7FB4EE, 0xB9A5E8, 0x8567C4, 0xE8637F}[i];
            g.fill(left, (int) (h * 0.8F - height) / px * px, left + 10 * px, (int) (h * 0.8F), (int) (alpha * 220) << 24 | colour);
        }
        for (int i = 0; i < 8; i++) {
            act(g, actor(i % 3 == 2 ? "star" : "note", Move.RISE, 0.08F + i * 0.12F, i * 0.37F % 1, 8, 0.18F + i % 3 * 0.05F, 2), time, 0, 0, w, h, px, alpha);
        }
        act(g, actor("teddy", Move.FLOAT, 0.5F, 0.86F, 3, 0.18F, 2), time, 0, 0, w, h, px, alpha);
    }

    // Мини-игра «овечки»: наша овечка бежит, заборчики едут навстречу. Все размеры в сотых долях высоты экрана.

    private static final float GROUND = 80, HOME = 46, GRAVITY = 0.3F, JUMP = 3.35F, CLEAR = 8;
    private static final int TRAIL = 120;

    private static class Thing {
        float x;
        final float y;
        final boolean star;
        boolean done, fallen;

        Thing(float x, float y, boolean star) {
            this.x = x;
            this.y = y;
            this.star = star;
        }
    }

    static int score, stars;
    private static final List<Thing> THINGS = new ArrayList<>();
    /** Высота овечки в прошлые тики: по ней прыгают те, кто бежит следом. */
    private static final float[] HISTORY = new float[TRAIL];
    private static float y, oldY, vy, run, oldRun, speed;
    private static int jumps, tumble, clock, landed, cheer, fences;
    private static boolean pressed;

    static void startSheep() {
        THINGS.clear();
        java.util.Arrays.fill(HISTORY, 0);
        score = stars = jumps = tumble = clock = cheer = fences = 0;
        landed = 99;
        y = oldY = vy = run = oldRun = 0;
        speed = 1.25F;
        pressed = false;
        addFence(HOME + 105);
    }

    private static void addFence(float x) {
        THINGS.add(new Thing(x, 0, false));
        if (++fences > 2 && fences % 2 == 1) { // звёздочки висят дугой: по ним видно, как прыгать
            for (int i = -1; i <= 1; i++) {
                THINGS.add(new Thing(x + i * 9, 25 - Math.abs(i) * 5, true));
            }
        }
    }

    /** Заборчик уже близко: самое время прыгать. */
    public static boolean jumpTime() {
        return y == 0 && tumble == 0 && THINGS.stream().anyMatch(t -> !t.star && !t.done && t.x > HOME + 8 && t.x < HOME + 24);
    }

    /** Прыжок, а в воздухе ещё один, поменьше. */
    static void jump() {
        pressed = true;
        hop();
    }

    private static void hop() {
        if (tumble == 0 && jumps < 2) {
            vy = jumps == 0 ? JUMP : JUMP * 0.75F;
            jumps++;
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.player != null) {
                mc.player.playSound(MyMod.SOUND_TEDDY.get(), 0.25F, jumps == 1 ? 1.3F : 1.6F);
            }
        }
    }

    static void tickSheep() {
        clock++;
        landed++;
        oldY = y;
        oldRun = run;
        cheer = Math.max(0, cheer - 1);
        tumble = Math.max(0, tumble - 1);
        run += speed;
        if (y > 0 || vy > 0) {
            y = Math.max(0, y + vy);
            vy -= GRAVITY;
            if (y == 0) {
                vy = 0;
                jumps = 0;
                landed = 0;
            }
        }
        System.arraycopy(HISTORY, 0, HISTORY, 1, TRAIL - 1);
        HISTORY[0] = y;
        float last = 0;
        for (Thing thing : THINGS) {
            float before = thing.x;
            thing.x -= speed;
            last = Math.max(last, thing.star ? 0 : thing.x);
            if (thing.star && !thing.done && Math.abs(thing.x - HOME) < 7 && Math.abs(thing.y - y) < 10) {
                thing.done = true;
                stars++;
                net.minecraft.client.Minecraft.getInstance().player.playSound(MyMod.SOUND_LULLABY.get(), 0.4F, 1.2F + stars % 5 * 0.12F);
            }
            if (!thing.star && !thing.done) {
                if (!pressed && score == 0 && thing.x < HOME + 17 && y == 0) {
                    hop(); // первый прыжок овечка показывает сама
                }
                if (before >= HOME && thing.x < HOME) {
                    thing.done = true;
                    if (y < CLEAR) { // задела: кувыркнулась и бежит дальше, счёт не пропадает
                        thing.fallen = true;
                        tumble = 22;
                    } else {
                        score++;
                        cheer = 24;
                        speed = Math.min(2.1F, speed + 0.045F);
                    }
                }
            }
        }
        THINGS.removeIf(thing -> thing.x < -30);
        if (last < HOME + 110) {
            addFence(last + 88 + (float) Math.random() * 40);
        }
    }

    static void sheep(GuiGraphics g, float time, float partial, int w, int h, float alpha) {
        int px = pixel(h);
        float unit = h / 100F, ground = GROUND * unit, moved = Mth.lerp(partial, oldRun, run), ride = speed * partial;
        draw(g, MEADOW, time, 0, 0, w, h, alpha);
        for (int i = 0; i < w / unit / 95 + 2; i++) { // деревья подальше едут медленнее
            sprite(g, "tree", (i * 95 + 20 - Mth.positiveModulo(moved * 0.5F, 95)) * unit, ground - 17 * unit, px * 2, 0.75F, 0.75F, 0, alpha);
        }
        for (int i = 0; i < w / unit / 24 + 2; i++) { // травинки едут навстречу: видно, что бежим
            float at = (i * 24 - Mth.positiveModulo(moved, 24)) * unit;
            int grass = (int) (alpha * 255) << 24 | 0x4C8A57;
            g.fill((int) at, (int) (ground + 6 * unit), (int) at + 5 * px, (int) (ground + 6 * unit) + px, grass);
            g.fill((int) (at + 11 * unit), (int) (ground + 13 * unit), (int) (at + 11 * unit) + 7 * px, (int) (ground + 13 * unit) + px, grass);
        }
        for (Thing thing : THINGS) {
            float at = (thing.x - ride) * unit;
            if (thing.star) {
                if (!thing.done) {
                    sprite(g, "star", at, ground - (thing.y + 7) * unit, px, 1, 1, Mth.sin(time * 0.15F + thing.x) * 12, alpha);
                }
            } else {
                if (!thing.done) { // светлая полоска перед заборчиком: отсюда пора прыгать
                    float near = 1 - Mth.clamp(Math.abs(thing.x - HOME - 16) / 40, 0, 1);
                    g.fill((int) (at - 24 * unit), (int) ground, (int) (at - 9 * unit), (int) (ground + 2 * unit), (int) (alpha * (70 + 150 * near)) << 24 | 0xFFE48A);
                }
                sprite(g, "fence", at, ground - 6 * unit, px, 1, 1, thing.fallen ? 80 : 0, alpha);
            }
        }
        for (int i = Math.min(score, 5); i >= 1; i--) { // кто уже перепрыгнул, бежит следом
            int delay = Math.min(TRAIL - 1, Math.round(i * 9 / speed));
            follower(g, "sheep", (HOME - i * 9) * unit, ground, HISTORY[delay], time + i * 5, unit, px, alpha * 0.92F);
        }
        float high = Mth.lerp(partial, oldY, y);
        shadow(g, HOME * unit, ground, 17 * unit, high / 22, px, alpha);
        float turn = tumble > 0 ? (22 - tumble + partial) / 22 * 360 : y > 0 ? -vy * 5 : 0;
        float squash = landed < 6 ? (6 - landed) / 6F * 0.25F : 0, bounce = y > 0 ? 0 : Math.abs(Mth.sin(time * 0.45F)) * 1.6F;
        float tall = y > 0 ? 1.08F : 1 - squash;
        sprite(g, "sheep", HOME * unit, ground - (high + bounce + 7) * unit, px, (2 - tall) * 1.15F, tall * 1.15F, turn, alpha);
        var font = net.minecraft.client.Minecraft.getInstance().font;
        int white = (int) (alpha * 255) << 24 | 0xFFFFFF;
        if (alpha > 0.3F) {
            if (tumble > 0) {
                words(g, font, Component.translatable("message.iamababymod.sheep_oops"), HOME * unit, ground - 32 * unit, white);
            } else if (cheer > 0) {
                words(g, font, Component.literal("+1"), HOME * unit, ground - (26 + (24 - cheer) * 0.4F) * unit, (int) (alpha * 255) << 24 | 0xFFE48A);
            }
            if (score < 3 && jumpTime()) {
                words(g, font, Component.translatable("message.iamababymod.sheep_now"), HOME * unit, ground - 30 * unit, (int) (alpha * 255) << 24 | 0xFFE48A);
            }
        }
    }

    /** Мишка-болельщик сбоку: подпрыгивает и держит плакат, а слова на нём меняются. */
    static void fan(GuiGraphics g, float time, int w, int h, float alpha) {
        int px = pixel(h);
        float unit = h / 100F, x = w - 34 * unit, ground = GROUND * unit + 9 * unit;
        float up = cheer > 0 ? Math.abs(Mth.sin((24 - cheer) * 0.4F)) * 7 : Math.abs(Mth.sin(time * 0.12F)) * 1.5F, sway = Mth.sin(time * 0.12F) * 4;
        String says = tumble > 0 ? "oops" : cheer > 0 ? "hooray" : score < 3 && jumpTime() ? "now" : score >= 10 ? "ten" : (int) time / 90 % 2 == 0 ? "go" : "love";
        shadow(g, x, ground, 22 * unit, up / 12, px, alpha);
        float feet = ground - up * unit, scale = 2 * px;
        sprite(g, "teddy", x, feet - 17 * scale / 2, 2 * px, 1, 1, sway * 0.6F, alpha);
        var font = net.minecraft.client.Minecraft.getInstance().font;
        Component text = Component.translatable("dream.iamababymod.fan." + says);
        g.pose().pushPose(); // плакат на палочке, качается вместе с мишкой
        g.pose().translate(x - 9 * unit, feet - 12 * unit, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(sway - 6));
        int a = (int) (alpha * 255) << 24, half = Math.max((int) (15 * unit), font.width(text) / 2 + 5), top = (int) (-37 * unit), bottom = top + Math.max((int) (13 * unit), 16);
        g.fill(-px, bottom, px, (int) (4 * unit), a | 0x8A5A34);
        g.fill(-half - px, top - px, half + px, bottom + px, a | 0xF487AC);
        g.fill(-half, top, half, bottom, a | 0xFFF8EC);
        if (alpha > 0.1F) {
            g.drawString(font, text, -font.width(text) / 2, (top + bottom) / 2 - 4, a | 0x8A3F66, false);
        }
        g.pose().popPose();
        sprite(g, "paw", x - 9 * unit, feet - 11 * unit, 2 * px, alpha); // лапка поверх палочки
    }

    /** Где мишка в каждом из пятнадцати мультиков: там, где никого не заслоняет. */
    private static final Actor[] GUEST = {
            bear(Move.POP, 0.24F, 0.86F, 14, 0.05F), bear(Move.STAY, 0.74F, 0.85F, 0, 0), bear(Move.STAY, 0.55F, 0.85F, 0, 0),
            bear(Move.FLOAT, 0.76F, 0.44F, 5, 0.06F), bear(Move.POP, 0.18F, 0.86F, 12, 0.05F), bear(Move.FLOAT, 0.7F, 0.24F, 5, 0.05F),
            bear(Move.POP, 0.5F, 0.84F, 14, 0.05F), bear(Move.STAY, 0.36F, 0.85F, 0, 0), bear(Move.STAY, 0.7F, 0.85F, 0, 0),
            bear(Move.FLOAT, 0.14F, 0.42F, 6, 0.05F), bear(Move.FLOAT, 0.2F, 0.55F, 6, 0.05F), bear(Move.FLOAT, 0.2F, 0.45F, 6, 0.05F),
            bear(Move.FLOAT, 0.66F, 0.62F, 6, 0.05F), bear(Move.FLOAT, 0.62F, 0.34F, 6, 0.05F), bear(Move.STAY, 0.72F, 0.85F, 0, 0)};

    private static Actor bear(Move move, float x, float y, float size, float speed) {
        return actor("teddy", move, x, y, size, speed, 2);
    }

    /** Мишка заглядывает в каждый мультик: едет, летит или выглядывает снизу, смотря что показывают. */
    static void guest(GuiGraphics g, int theme, int number, float time, int w, int h, float alpha) {
        float into = time % SCENE_TICKS;
        int now = Math.floorMod(number + (int) time / SCENE_TICKS, 3), px = pixel(h);
        float show = alpha * smooth(into / 20) * smooth((SCENE_TICKS - into) / 20);
        if (show < 0.02F) {
            return;
        }
        Actor bear = GUEST[Mth.clamp(theme, 0, 4) * 3 + now];
        if (theme == 3) { // под водой мишка сидит в пузыре
            float cy = bear.y * h + Mth.sin(time * bear.speed + bear.x * 20) * bear.size * px;
            act(g, bear, time, 0, 0, w, h, px, show);
            sprite(g, "bubble", bear.x * w, cy, px * 6, show * 0.45F);
        } else {
            act(g, bear, time, 0, 0, w, h, px, show);
        }
    }

    private static void follower(GuiGraphics g, String name, float x, float ground, float high, float time, float unit, int px, float alpha) {
        shadow(g, x, ground, 11 * unit, high / 22, px, alpha);
        float bounce = high > 0 ? 0 : Math.abs(Mth.sin(time * 0.45F)) * 1.4F;
        sprite(g, name, x, ground - (high + bounce + 6) * unit, px, 0.75F, 0.75F, 0, alpha);
    }

    private static void words(GuiGraphics g, net.minecraft.client.gui.Font font, Component text, float x, float y, int colour) {
        g.drawCenteredString(font, text, Math.round(x), Math.round(y), colour);
    }
}
