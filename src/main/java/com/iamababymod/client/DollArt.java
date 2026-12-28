package com.iamababymod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import com.iamababymod.MyMod;
import com.iamababymod.block.DollhouseBlock;
import com.iamababymod.block.DollhouseBlock.Doll;
import com.iamababymod.block.DollhouseBlock.Room;
import com.iamababymod.block.DollhouseBlock.Spot;
import com.iamababymod.block.Look;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/** Рисует куколок одинаково и на экране, и в самом домике: координаты картинки, вниз по игреку. */
public final class DollArt {
    private static final ResourceLocation SHEET = MyMod.id("textures/entity/dolls.png");
    private static final float SHEET_W = 336, SHEET_H = 144;

    /** Прямоугольник с куском картинки; u и v в долях. */
    interface Sink {
        void quad(PoseStack pose, ResourceLocation texture, float x, float y, float w, float h, float u0, float v0, float u1, float v1);
    }

    static final Sink SCREEN = (pose, texture, x, y, w, h, u0, v0, u1, v1) -> {
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.enableBlend();
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        out.addVertex(pose.last(), x, y, 0).setUv(u0, v0);
        out.addVertex(pose.last(), x, y + h, 0).setUv(u0, v1);
        out.addVertex(pose.last(), x + w, y + h, 0).setUv(u1, v1);
        out.addVertex(pose.last(), x + w, y, 0).setUv(u1, v0);
        RenderSystem.disableCull();
        BufferUploader.drawWithShader(out.buildOrThrow());
        RenderSystem.enableCull();
    };

    /** Та же картинка, но одной тенью: цвет берётся из setShaderColor. */
    static final Sink SHADOW = SCREEN;

    private DollArt() {}

    static ResourceLocation layer(String name) {
        return MyMod.id("textures/block/dollhouse_" + name + ".png");
    }

    static void whole(Sink sink, PoseStack pose, ResourceLocation texture) {
        sink.quad(pose, texture, 0, 0, DollhouseBlock.WIDTH, DollhouseBlock.HEIGHT, 0, 0, 1, 1);
    }

    private static PlayerSkin skin(@Nullable UUID you) {
        Minecraft mc = Minecraft.getInstance();
        PlayerInfo info = you == null || mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(you);
        return info != null ? info.getSkin() : DefaultPlayerSkin.get(you == null ? new UUID(0, 0) : you);
    }

    /** Кукла 24x36, ступни в нуле. face: 0 спокойная, 1 радостная, 2 спит. */
    static void doll(Sink sink, PoseStack pose, int who, int face, int hat, @Nullable UUID you) {
        if (who == DollhouseBlock.YOU) {
            ResourceLocation skin = skin(you).texture();
            float[][] parts = { // куда и откуда: ножки, тело, ручки, голова; потом второй слой
                {-5, -9, 5, 9, 4, 20, 4, 12}, {0, -9, 5, 9, 20, 52, 4, 12}, {-5, -18, 10, 10, 20, 20, 8, 12}, {-8, -18, 3, 9, 44, 20, 3, 12}, {5, -18, 3, 9, 36, 52, 3, 12}, {-8, -34, 16, 16, 8, 8, 8, 8},
                {-5, -9, 5, 9, 4, 36, 4, 12}, {0, -9, 5, 9, 4, 52, 4, 12}, {-5.3F, -18.3F, 10.6F, 10.6F, 20, 36, 8, 12}, {-9, -35, 18, 18, 40, 8, 8, 8}};
            for (float[] p : parts) {
                sink.quad(pose, skin, p[0], p[1], p[2], p[3], p[4] / 64, p[5] / 64, (p[4] + p[6]) / 64, (p[5] + p[7]) / 64);
                pose.translate(0, 0, 0.01F);
            }
        } else {
            sink.quad(pose, SHEET, -12, -36, 24, 36, who * 24 / SHEET_W, face * 36 / SHEET_H, (who + 1) * 24 / SHEET_W, (face + 1) * 36 / SHEET_H);
        }
        if (hat > 0) {
            pose.translate(0, 0, 0.02F);
            sink.quad(pose, SHEET, -12, -41, 24, 36, (hat - 1) * 24 / SHEET_W, 108 / SHEET_H, hat * 24 / SHEET_W, 1);
        }
    }

    /** Кукла на своём месте и за своим делом. */
    static void inHouse(Sink sink, PoseStack pose, Doll doll, float time, @Nullable UUID you) {
        pose.pushPose();
        pose.translate(doll.x(), doll.room().floor, 0);
        float t = time + doll.who() * 13;
        int face = t % 90 < 5 ? 2 : 0;
        Spot spot = doll.spot();
        if (spot != null) {
            face = spot == Spot.BED ? 2 : spot == Spot.STOVE || spot == Spot.SOFA || spot == Spot.TELESCOPE ? face : 1;
            switch (spot) {
                case BED -> {
                    pose.translate(17, -14 + Mth.sin(t * 0.08F) * 0.5F, 0);
                    pose.mulPose(Axis.ZP.rotationDegrees(-90));
                    pose.scale(0.86F, 0.86F, 1);
                }
                case MIRROR -> pose.scale(Mth.cos(t * 0.08F) < 0 ? -1 : 1, 1, 1);
                case PIANO -> pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(t * 0.25F) * 4));
                case HORSE -> {
                    pose.translate(1, -14, 0);
                    pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(t * 0.2F) * 9));
                }
                case STOVE -> pose.translate(Mth.sin(t * 0.5F) * 0.7F, 0, 0);
                case TABLE -> pose.translate(0, -2 - Math.abs(Mth.sin(t * 0.2F)), 0);
                case SOFA -> pose.translate(0, -8, 0);
                case DANCE -> {
                    pose.translate(0, -Math.abs(Mth.sin(t * 0.3F)) * 5, 0);
                    pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(t * 0.3F) * 12));
                }
                case TELESCOPE -> pose.mulPose(Axis.ZP.rotationDegrees(-5));
                case CHEST -> pose.translate(0, -Math.abs(Mth.sin(t * 0.22F)) * 3, 0);
            }
        }
        doll(sink, pose, doll.who(), face, doll.hat(), you);
        pose.popPose();
    }

    /** Домик в мире: стены и мебель в модели блока, а здесь куколки, одеяло со столом и тёплый свет в комнатах. */
    public static class Renderer implements BlockEntityRenderer<DollhouseBlock.Entity> {
        private static final int[][] GLOW = {{36, 14, 88, 64}, {12, 84, 66, 56}, {82, 84, 66, 56}, {12, 146, 66, 56}, {82, 146, 66, 56}};

        public Renderer(BlockEntityRendererProvider.Context context) {}

        @Override
        public void render(DollhouseBlock.Entity house, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            if (!(house.getBlockState().getBlock() instanceof DollhouseBlock) || house.getLevel() == null) {
                return;
            }
            float time = house.getLevel().getGameTime() % 100000 + partial;
            pose.pushPose();
            pose.translate(0.5, 0, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(180 - house.getBlockState().getValue(DollhouseBlock.FACING).toYRot()));
            pose.translate(0.5, DollhouseBlock.HEIGHT / 160F, -0.5);
            pose.scale(-1 / 160F, -1 / 160F, 1);
            String look = house.getBlockState().getValue(Look.PROPERTY).getSerializedName();
            Sink bright = sink(buffers, LightTexture.FULL_BRIGHT);
            for (int i = 0; i < 5; i++) {
                if ((house.lamps >> i & 1) != 0) {
                    int[] r = GLOW[i];
                    for (int j = 0; j < 2; j++) {
                        pose.pushPose();
                        pose.translate(0, 0, (j == 0 ? 8.46F : 6.36F) / 16);
                        bright.quad(pose, layer(j == 0 ? "back_" + look : "things"), r[0], r[1], r[2], r[3], r[0] / 160F, r[1] / 208F, (r[0] + r[2]) / 160F, (r[1] + r[3]) / 208F);
                        pose.popPose();
                    }
                }
            }
            Sink plain = sink(buffers, light);
            for (int i = 0; i < house.decos.size(); i++) {
                DollhouseBlock.Deco deco = house.decos.get(i);
                pose.pushPose();
                pose.translate(0, 0, (6.2F - i * 0.05F) / 16);
                ToyArt.inHouse((house.lamps >> deco.room().ordinal() & 1) != 0 || com.iamababymod.diaper.DreamToy.values()[deco.toy()].glows ? bright : plain, pose, deco, time);
                pose.popPose();
            }
            for (int i = 0; i < house.dolls.size(); i++) {
                Doll doll = house.dolls.get(i);
                pose.pushPose();
                pose.translate(0, 0, (5.4F - i * 0.2F) / 16);
                pose.scale(1, 1, -1 / 160F); // слои куклы чуть ближе к зрителю
                inHouse((house.lamps >> doll.room().ordinal() & 1) != 0 ? bright : plain, pose, doll, time, house.you);
                pose.popPose();
            }
            pose.translate(0, 0, 3.7F / 16);
            whole(plain, pose, layer("over"));
            pose.popPose();
        }

        private static Sink sink(MultiBufferSource buffers, int light) {
            return (pose, texture, x, y, w, h, u0, v0, u1, v1) -> {
                VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
                PoseStack.Pose at = pose.last();
                float[][] corners = {{x, y, u0, v0}, {x, y + h, u0, v1}, {x + w, y + h, u1, v1}, {x + w, y, u1, v0}};
                for (float[] c : corners) {
                    out.addVertex(at, c[0], c[1], 0).setColor(-1).setUv(c[2], c[3]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 1, 0);
                }
            };
        }

        @Override
        public AABB getRenderBoundingBox(DollhouseBlock.Entity house) {
            return new AABB(house.getBlockPos()).expandTowards(0, 0.5, 0);
        }
    }

    static boolean overLamp(Room room, double x, double y) {
        return Math.abs(x - room.lampX) <= 9 && y >= room.lampY - 2 && y <= room.lampY + 15;
    }
}
