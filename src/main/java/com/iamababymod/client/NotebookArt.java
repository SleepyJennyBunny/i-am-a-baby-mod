package com.iamababymod.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import com.iamababymod.MyMod;
import com.iamababymod.diaper.Drawing;
import com.iamababymod.diaper.Notebook;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Картинки дневника: карандашные рамки и штриховка (textures/gui/pencil), наклейки и слой с каракулями. */
final class NotebookArt {
    private static final Map<String, int[]> SIZES = new HashMap<>();

    private NotebookArt() {}

    /** Карандашный рисунок: в текстуре две точки на точку экрана. */
    static void pencil(GuiGraphics g, String name, float x, float y) {
        pencil(g, name, x, y, 1, 0xFFFFFFFF);
    }

    /** part — какую долю ширины показать, color — краска для белой штриховки. */
    static void pencil(GuiGraphics g, String name, float x, float y, float part, int color) {
        int[] size = size("pencil/" + name);
        cut(g, name, x, y, Math.round(size[0] * part), size[1], 0.5F, color);
    }

    private static void cut(GuiGraphics g, String name, float x, float y, int w, int h, float scale, int color) {
        int[] size = size("pencil/" + name);
        if (w <= 0) {
            return;
        }
        RenderSystem.enableBlend();
        g.setColor((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F, (color >>> 24) / 255F);
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        g.blit(id("pencil/" + name), 0, 0, w, h, 0, 0, w, h, size[0], size[1]);
        g.pose().popPose();
        g.setColor(1, 1, 1, 1);
    }

    /** Полоска: рамка от руки и цветная штриховка внутри. */
    static void bar(GuiGraphics g, int x, int y, int w, int h, int percent, int color) {
        cut(g, "fill", x, y, w * 2 * Mth.clamp(percent, 0, 100) / 100, h * 2, 0.5F, color);
        pencil(g, w > 80 ? "bar_long" : "bar_short", x - 3, y - 3);
    }

    static void tool(GuiGraphics g, String name, int x, int y) {
        cut(g, "tool_" + name, x, y, 16, 16, 1, 0xFFFFFFFF);
    }

    /** Наклейка серединой в (x, y). */
    static void sticker(GuiGraphics g, int kind, float x, float y, float turn, float scale, float alpha) {
        String name = "sticker/" + Notebook.STICKERS.get(kind);
        int[] size = size(name);
        RenderSystem.enableBlend();
        g.setColor(1, 1, 1, alpha);
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(turn));
        g.pose().scale(scale, scale, 1);
        g.pose().translate(-size[0] / 2F, -size[1] / 2F, 0);
        g.blit(id(name), 0, 0, size[0], size[1], 0, 0, size[0], size[1], size[0], size[1]);
        g.pose().popPose();
        g.setColor(1, 1, 1, 1);
    }

    static int[] stickerSize(int kind) {
        return size("sticker/" + Notebook.STICKERS.get(kind));
    }

    private static ResourceLocation id(String name) {
        return MyMod.id("textures/gui/" + name + ".png");
    }

    private static int[] size(String name) {
        return SIZES.computeIfAbsent(name, n -> {
            try (var in = Minecraft.getInstance().getResourceManager().open(id(n)); var image = NativeImage.read(in)) {
                return new int[] {image.getWidth(), image.getHeight()};
            } catch (java.io.IOException e) {
                return new int[] {16, 16};
            }
        });
    }

    /** Каракули одной страницы. Сквозь карандаш видно, что под ним написано. */
    static final class Layer implements AutoCloseable {
        private static final int W = Notebook.WIDE * 2, H = Notebook.HIGH * 2;
        private static final ResourceLocation ID = MyMod.id("notebook_layer");
        private final DynamicTexture texture = new DynamicTexture(W, H, true);

        Layer() {
            Minecraft.getInstance().getTextureManager().register(ID, texture);
        }

        void show(byte[] old, byte[] fresh) {
            NativeImage image = texture.getPixels();
            if (image == null) {
                return;
            }
            for (int y = 0; y < H; y++) {
                for (int x = 0; x < W; x++) {
                    int at = y / 2 * Notebook.WIDE + x / 2, c = fresh[at] > 0 ? fresh[at] : old[at], rgb = Drawing.PALETTE[Mth.clamp(c, 0, Drawing.COLORS - 1)];
                    int grain = (x * 73856093 ^ y * 19349663) >>> 7 & 63;
                    image.setPixelRGBA(x, y, c <= 0 ? 0 : 168 + grain << 24 | (rgb & 255) << 16 | rgb & 0xFF00 | rgb >> 16 & 255);
                }
            }
            texture.upload();
        }

        void draw(GuiGraphics g, int x, int y) {
            RenderSystem.enableBlend();
            g.blit(ID, x, y, 0, 0, W, H, W, H);
        }

        @Override
        public void close() {
            Minecraft.getInstance().getTextureManager().release(ID);
        }
    }
}
