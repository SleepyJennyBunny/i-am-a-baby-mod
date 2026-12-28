package com.iamababymod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.iamababymod.MyMod;
import com.iamababymod.entity.KiteEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Змей: полотнище с мордочкой, хвост из бантиков и верёвочка до руки. Картинки рисует tools/gen_weather.py. */
public class KiteRenderer extends EntityRenderer<KiteEntity> {
    private static final int BOWS = 7;
    private static final int[] COLORS = {0xFFF7A8C4, 0xFFFFFFFF, 0xFF9AD3F5, 0xFFFFE08A};

    public KiteRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(KiteEntity kite, Frustum frustum, double x, double y, double z) {
        return true; // верёвочка видна, даже когда сам змей за спиной
    }

    @Override
    public void render(KiteEntity kite, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Player owner = kite.owner();
        Vec3 at = kite.getPosition(partial), way = owner == null ? new Vec3(0, -1, 0.5) : owner.getPosition(partial).subtract(at);
        float time = kite.level().getGameTime() % 24000 + partial;
        float turn = (float) Math.toDegrees(Math.atan2(way.x, way.z));
        VertexConsumer cloth = buffers.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(kite)));
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(turn));
        pose.mulPose(Axis.XP.rotationDegrees(24 + Mth.sin(time * 0.09F) * 5));
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(time * 0.06F) * 9));
        quad(cloth, pose.last(), -1.1F, -1.1F, 1.1F, 1.1F, 0, 1, 0, -1, light);
        // Хвост: верёвочка из бантиков, каждый следующий отстаёт
        float x = 0, y = -1.05F;
        for (int i = 0; i < BOWS; i++) {
            float bend = Mth.sin(time * 0.11F - i * 0.7F) * (4 + i * 3.5F) * Mth.DEG_TO_RAD, nx = x + Mth.sin(bend) * 0.34F, ny = y - Mth.cos(bend) * 0.34F;
            pose.pushPose();
            pose.translate((x + nx) / 2, (y + ny) / 2, -0.01);
            pose.mulPose(Axis.ZP.rotation(bend));
            float s = 0.15F - i * 0.008F;
            quad(buffers.getBuffer(RenderType.entityCutoutNoCull(BOW)), pose.last(), -s * 1.4F, -0.17F, s * 1.4F, 0.17F, 0, 1, 0, COLORS[i % COLORS.length], light);
            pose.popPose();
            x = nx;
            y = ny;
        }
        pose.popPose();
        if (owner != null) {
            SledRenderer.rope(pose, buffers, Vec3.ZERO, hand(owner, kite, partial).subtract(at), 0.5F, 0xFFFFFFFF);
        }
        super.render(kite, yaw, partial, pose, buffers, light);
    }

    private static final ResourceLocation BOW = MyMod.id("textures/entity/kite/bow.png");

    /** Где рука с катушкой: в первом лице перед глазами справа, иначе у бока. */
    private static Vec3 hand(Player owner, KiteEntity kite, float partial) {
        boolean main = owner.getMainHandItem().getItem() instanceof com.iamababymod.item.KiteItem;
        int side = owner.getMainArm() == HumanoidArm.RIGHT == main ? 1 : -1;
        Minecraft mc = Minecraft.getInstance();
        if (owner == mc.player && mc.options.getCameraType().isFirstPerson()) {
            float yaw = owner.getViewYRot(partial), pitch = owner.getViewXRot(partial);
            Vec3 front = Vec3.directionFromRotation(pitch, yaw), right = Vec3.directionFromRotation(0, yaw + 90), up = Vec3.directionFromRotation(pitch - 90, yaw);
            return owner.getEyePosition(partial).add(front.scale(0.6)).add(right.scale(0.42 * side)).add(up.scale(-0.22));
        }
        float body = Mth.lerp(partial, owner.yBodyRotO, owner.yBodyRot);
        return owner.getPosition(partial).add(Vec3.directionFromRotation(0, body + 90).scale(0.38 * side)).add(Vec3.directionFromRotation(0, body).scale(0.45)).add(0, 0.95, 0);
    }

    private static void quad(VertexConsumer out, PoseStack.Pose pose, float x0, float y0, float x1, float y1, float u0, float u1, float z, int color, int light) {
        float[][] corners = {{x0, y0, u0, 1}, {x1, y0, u1, 1}, {x1, y1, u1, 0}, {x0, y1, u0, 0}};
        for (float[] c : corners) {
            out.addVertex(pose, c[0], c[1], z).setColor(color).setUv(c[2], c[3]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(KiteEntity kite) {
        return MyMod.id("textures/entity/kite/" + kite.kind().key() + ".png");
    }
}
