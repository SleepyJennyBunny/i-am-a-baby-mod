package com.iamababymod.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.iamababymod.MyMod;
import com.iamababymod.diaper.Drawing;
import com.iamababymod.item.DrawingItem;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Рисунки как текстуры: бумага, зернистый мелок, карандаш, фломастер, краски и, если надо, магнитик сердечком. */
public final class DrawingArt {
    /** Сторона текстуры: клетка — 4 точки, поля по 8. */
    static final int CELL = 4, EDGE = 8, SIDE = Drawing.SIZE * CELL + EDGE * 2;
    private static final int KEEP = 160;
    private static int made;
    private static final Map<String, ResourceLocation> TEXTURES = new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, ResourceLocation> eldest) {
            if (size() > KEEP) {
                Minecraft.getInstance().getTextureManager().release(eldest.getValue());
                return true;
            }
            return false;
        }
    };

    private DrawingArt() {}

    static ResourceLocation texture(String cells, boolean magnet) {
        return TEXTURES.computeIfAbsent((magnet ? "+" : "-") + cells, k -> {
            NativeImage image = new NativeImage(SIDE, SIDE, false);
            Random grain = new Random(7);
            int[] codes = codes(cells);
            for (int x = 0; x < SIDE; x++) {
                for (int y = 0; y < SIDE; y++) {
                    int cx = Math.floorDiv(x - EDGE, CELL), cy = Math.floorDiv(y - EDGE, CELL);
                    boolean inside = cx >= 0 && cy >= 0 && cx < Drawing.SIZE && cy < Drawing.SIZE;
                    int c = inside ? codes[cy * Drawing.SIZE + cx] : 0, ink = c >= Drawing.COLORS ? ink(codes, x - EDGE, y - EDGE) : -1;
                    image.setPixelRGBA(x, y, abgr(ink >= 0 ? ink : crayon(c >= Drawing.COLORS ? 0 : c, grain, x == 0 || y == 0 || x == SIDE - 1 || y == SIDE - 1)));
                }
            }
            if (magnet) {
                String[] heart = {".##.##.", "#######", "#######", ".#####.", "..###..", "...#..."};
                int color = cells.hashCode() % 2 == 0 ? 0xF0568A : 0x5AA9F0;
                for (int x = 0; x < 14; x++) {
                    for (int y = 0; y < 12; y++) {
                        if (heart[y / 2].charAt(x / 2) == '#') {
                            image.setPixelRGBA(SIDE / 2 - 7 + x, 1 + y, abgr(x / 2 == 1 && y / 2 == 1 ? 0xFFFFFF : color));
                        }
                    }
                }
            }
            ResourceLocation id = MyMod.id("drawing/" + made++);
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
            return id;
        });
    }

    /** Рисунок на развёртке подгузника (64x32 по 8 точек): большой сзади, маленький спереди. Чистая бумага прозрачная. */
    static ResourceLocation worn(String cells) {
        return TEXTURES.computeIfAbsent("d" + cells, k -> {
            NativeImage image = new NativeImage(512, 256, true);
            Random grain = new Random(7);
            int[] codes = codes(cells);
            for (int x = 0; x < Drawing.SIZE; x++) {
                for (int y = 0; y < Drawing.SIZE; y++) {
                    int c = codes[y * Drawing.SIZE + x];
                    if (c == 0) {
                        continue;
                    }
                    if (c >= Drawing.COLORS) {
                        for (int i = 0; i < 4; i++) {
                            int ink = blend(codes, x * CELL + i % 2 * 2, y * CELL + i / 2 * 2, 2);
                            if (ink >= 0) {
                                image.setPixelRGBA(264 + x * 2 + i % 2, 208 + y * 2 + i / 2, abgr(ink));
                            }
                        }
                        image.setPixelRGBA(180 + x, 213 + y, abgr(blend(codes, x * CELL, y * CELL, CELL)));
                        continue;
                    }
                    for (int i = 0; i < 4; i++) {
                        image.setPixelRGBA(264 + x * 2 + i % 2, 208 + y * 2 + i / 2, abgr(crayon(c, grain, false)));
                    }
                    image.setPixelRGBA(180 + x, 213 + y, abgr(crayon(c, grain, false)));
                }
            }
            ResourceLocation id = MyMod.id("drawing/" + made++);
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
            return id;
        });
    }

    static int[] codes(CharSequence cells) {
        return cells.chars().map(c -> Math.max(0, Drawing.code((char) c))).toArray();
    }

    private static boolean same(int[] codes, int cx, int cy, int me) {
        return cx >= 0 && cy >= 0 && cx < Drawing.SIZE && cy < Drawing.SIZE && codes[cy * Drawing.SIZE + cx] == me;
    }

    private static boolean full(int[] codes, int cx, int cy, int dx, int dy, int me) {
        return same(codes, cx + dx, cy, me) && same(codes, cx, cy + dy, me) && same(codes, cx + dx, cy + dy, me);
    }

    /**
     * Точка (x, y) всего листа, по 4 на клетку: цвет или -1, если тут бумага. То же, что ink в site/js/art.js.
     * Карандаш тоненький и соединяется в линию, а большое пятно штрихует. Фломастер ровный, с тёмным краешком. Краски прозрачные, у края гуще.
     */
    static int ink(int[] codes, int x, int y) {
        int cx = x / CELL, cy = y / CELL, u = x % CELL, v = y % CELL, me = codes[cy * Drawing.SIZE + cx], sx = u < 2 ? -1 : 1, sy = v < 2 ? -1 : 1;
        boolean edgeX = u == 0 || u == 3, edgeY = v == 0 || v == 3, h = same(codes, cx + sx, cy, me), w = same(codes, cx, cy + sy, me), d = same(codes, cx + sx, cy + sy, me);
        int color = Drawing.PALETTE[me % Drawing.COLORS];
        if (me / Drawing.COLORS == Drawing.PENCIL) {
            if (edgeX && edgeY ? !d || h != w : edgeX ? !h : edgeY && !w) {
                return -1;
            }
            boolean gap = (x + y) % 3 == 0 && (full(codes, cx, cy, -1, -1, me) || full(codes, cx, cy, 1, -1, me) || full(codes, cx, cy, -1, 1, me) || full(codes, cx, cy, 1, 1, me));
            return mix(color, gap ? 0.22F : (x * 31 + y * 17 + x * y % 7) % 5 != 0 ? 0.88F : 0.62F, 1);
        }
        if (edgeX && edgeY && !h && !w && !d) {
            return -1;
        }
        boolean rim = edgeX && !h || edgeY && !w;
        return me / Drawing.COLORS == Drawing.MARKER ? mix(color, 1, rim ? 0.84F : 1) : mix(color, rim ? 0.86F : 0.52F + (x / 3 * 7 + y / 3 * 5) % 4 * 0.05F, 1);
    }

    private static int mix(int color, float thick, float shade) {
        int out = 0;
        for (int s = 0; s <= 16; s += 8) {
            out |= (int) (((color >> s & 255) * thick + (Drawing.PALETTE[0] >> s & 255) * (1 - thick)) * shade) << s;
        }
        return out;
    }

    /** Средний цвет закрашенных точек квадратика: на подгузнике рисунок мельче. */
    private static int blend(int[] codes, int x, int y, int side) {
        int n = 0, r = 0, g = 0, b = 0;
        for (int i = 0; i < side * side; i++) {
            int ink = ink(codes, x + i % side, y + i / side);
            if (ink >= 0) {
                n++;
                r += ink >> 16 & 255;
                g += ink >> 8 & 255;
                b += ink & 255;
            }
        }
        return n == 0 ? -1 : r / n << 16 | g / n << 8 | b / n;
    }

    /** Мелок ложится неровно: где-то проступает бумага. */
    private static int crayon(int c, Random grain, boolean edge) {
        int color = Drawing.PALETTE[c], paper = Drawing.PALETTE[0];
        if (edge) {
            return 0xDCD0BE;
        }
        float mix = c == 0 ? 0 : grain.nextInt(5) == 0 ? 0.35F : grain.nextFloat() * 0.12F;
        int out = 0;
        for (int s = 0; s <= 16; s += 8) {
            out |= (int) ((color >> s & 255) * (1 - mix) + (paper >> s & 255) * mix) << s;
        }
        return out;
    }

    private static int abgr(int rgb) {
        return 0xFF000000 | (rgb & 255) << 16 | rgb & 0xFF00 | rgb >> 16 & 255;
    }

    /** Листок в плоскости XY с центром в нуле, лицом к +Z. */
    static void sheet(PoseStack pose, MultiBufferSource buffers, String cells, boolean magnet, float size, int light) {
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutout(texture(cells, magnet)));
        side(pose, out, size, 1, light);
        side(pose, buffers.getBuffer(RenderType.entityCutout(texture(Drawing.BLANK, false))), size, -1, light);
    }

    private static void side(PoseStack pose, VertexConsumer out, float size, int face, int light) {
        PoseStack.Pose at = pose.last();
        float h = size / 2;
        float[][] corners = {{-1, -1, 0, 1}, {1, -1, 1, 1}, {1, 1, 1, 0}, {-1, 1, 0, 0}};
        for (int i = 0; i < 4; i++) {
            float[] c = corners[face > 0 ? i : 3 - i];
            out.addVertex(at, c[0] * h, c[1] * h, face * 0.001F).setColor(-1).setUv(c[2], c[3]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(at, 0, 0, face);
        }
    }

    static void draw(GuiGraphics g, String cells, int x, int y, int size) {
        g.blit(texture(cells, false), x, y, size, size, 0, 0, SIDE, SIDE, SIDE, SIDE);
    }

    /** Предмет «Рисунок» показывает саму картинку. */
    public static class ItemRenderer extends BlockEntityWithoutLevelRenderer {
        public ItemRenderer() {
            super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
        }

        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            Drawing drawing = stack.get(MyMod.DRAWING);
            pose.pushPose();
            pose.translate(0.5, 0.5, 0.5);
            if (context == ItemDisplayContext.FIXED) {
                pose.mulPose(Axis.YP.rotationDegrees(180));
            }
            sheet(pose, buffers, drawing == null ? Drawing.BLANK : drawing.cells(), false, 0.9F, light);
            pose.popPose();
        }
    }

    public record Tooltip(DrawingItem.Picture picture) implements ClientTooltipComponent {
        @Override
        public int getHeight() {
            return 68;
        }

        @Override
        public int getWidth(Font font) {
            return 64;
        }

        @Override
        public void renderImage(Font font, int x, int y, GuiGraphics g) {
            draw(g, picture.drawing().cells(), x, y, 64);
        }
    }
}
