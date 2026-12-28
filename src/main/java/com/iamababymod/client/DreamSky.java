package com.iamababymod.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.iamababymod.MyMod;
import com.iamababymod.diaper.DreamBuilder;
import com.iamababymod.diaper.DreamLand;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SheepRenderer;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;

/** Небо Страны снов: от персикового края до сиреневой макушки, со звёздочками. Здесь же кнопка Q. */
public final class DreamSky extends DimensionSpecialEffects {
    /** Высота в градусах и цвет. */
    private static final float[] RINGS = {-90, -8, 6, 24, 50, 90};
    /** По строке на каждую тему из DreamBuilder.Theme. */
    private static final int[][] COLOURS = {
        {0xFFFFDDEB, 0xFFFFDDEB, 0xFFFFC9E2, 0xFFE9B7F0, 0xFFBDA6F2, 0xFF9C93EA}, {0xFF8E7BC8, 0xFF8E7BC8, 0xFF6A5BB0, 0xFF453F8C, 0xFF2C2A66, 0xFF1E1D4C},
        {0xFFFFF0C9, 0xFFFFF0C9, 0xFFFFE0C2, 0xFFD9F0C4, 0xFFA9E3D0, 0xFF8FD0E0}, {0xFFD7F7F2, 0xFFD7F7F2, 0xFFB4ECF0, 0xFF86D3F0, 0xFF5FAEE8, 0xFF4A86D6},
        {0xFF3A2F6B, 0xFF3A2F6B, 0xFF2A2456, 0xFF1C1A42, 0xFF121231, 0xFF0B0C24}};
    private static final int SIDES = 24, STARS = 260, NIGHT_STARS = 700;

    private DreamSky() {
        super(70, true, SkyType.NONE, false, true); // облака плывут далеко внизу
    }

    public static void register(RegisterDimensionSpecialEffectsEvent event) {
        event.register(MyMod.id("dreamland"), new DreamSky());
    }

    /** Q во сне будит, а не выбрасывает вещи. */
    public static void onTick(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.player != null && DreamLand.in(mc.level)) {
            boolean wake = false;
            while (mc.options.keyDrop.consumeClick()) {
                wake = true;
            }
            if (wake) {
                PacketDistributor.sendToServer(new DreamLand.Wake());
            }
        }
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        return Vec3.fromRGB24(COLOURS[DreamBuilder.Theme.at(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().z).ordinal()][1]);
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return false;
    }

    private static void point(BufferBuilder out, Matrix4f pose, float up, float side, float r, int color) {
        float a = up * Mth.DEG_TO_RAD, b = side * Mth.DEG_TO_RAD;
        out.addVertex(pose, r * Mth.cos(a) * Mth.sin(b), r * Mth.sin(a), r * Mth.cos(a) * Mth.cos(b)).setColor(color);
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partial, Matrix4f view, Camera camera, Matrix4f projection, boolean isFoggy, Runnable setupFog) {
        PoseStack pose = new PoseStack();
        pose.mulPose(view);
        Matrix4f at = pose.last().pose();
        DreamBuilder.Theme theme = DreamBuilder.Theme.at(camera.getPosition().z);
        int[] colours = COLOURS[theme.ordinal()];
        boolean night = theme == DreamBuilder.Theme.STARS || theme == DreamBuilder.Theme.SPACE;
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float step = 360F / SIDES;
        for (int i = 0; i + 1 < RINGS.length; i++) {
            for (int s = 0; s < SIDES; s++) {
                point(out, at, RINGS[i], s * step, 100, colours[i]);
                point(out, at, RINGS[i], (s + 1) * step, 100, colours[i]);
                point(out, at, RINGS[i + 1], (s + 1) * step, 100, colours[i + 1]);
                point(out, at, RINGS[i + 1], s * step, 100, colours[i + 1]);
            }
        }
        BufferUploader.drawWithShader(out.buildOrThrow());
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        RandomSource random = RandomSource.create(77);
        for (int i = 0; i < (night ? NIGHT_STARS : STARS); i++) { // ромбики, каждый мигает по-своему
            float up = 8 + random.nextFloat() * 80, side = random.nextFloat() * 360 + (ticks + partial) * 0.01F, size = 0.25F + random.nextFloat() * 0.5F;
            float blink = 0.55F + 0.45F * Mth.sin((ticks + partial) * (0.03F + random.nextFloat() * 0.06F) + i);
            int color = FastColor.ARGB32.color((int) (230 * blink * Math.min(1, up / (night ? 12 : 40))), i % 3 == 0 ? 0xFFF3B8 : 0xFFFFFF);
            float wide = size / Math.max(0.2F, Mth.cos(up * Mth.DEG_TO_RAD));
            point(out, at, up - size, side, 99, color);
            point(out, at, up, side + wide, 99, color);
            point(out, at, up + size, side, 99, color);
            point(out, at, up, side - wide, 99, color);
        }
        BufferUploader.drawWithShader(out.buildOrThrow());
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        return true;
    }

    /** Обычная овечка, только пухлая. */
    public static class SheepLook extends SheepRenderer {
        public SheepLook(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        protected void scale(Sheep sheep, PoseStack pose, float partial) {
            float puff = 1.15F + 0.03F * Mth.sin((sheep.tickCount + partial) * 0.08F);
            pose.scale(puff * 1.1F, puff, puff);
        }
    }
}
