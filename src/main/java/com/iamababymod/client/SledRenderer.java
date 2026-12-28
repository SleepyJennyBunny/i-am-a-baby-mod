package com.iamababymod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.iamababymod.MyMod;
import com.iamababymod.block.Look;
import com.iamababymod.entity.SledEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ModelEvent;

/** Санки и верёвочка до няниной руки. */
public class SledRenderer extends EntityRenderer<SledEntity> {
    public SledRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.5F;
    }

    private static ModelResourceLocation model(Look look) {
        return ModelResourceLocation.standalone(MyMod.id("block/sled_" + look.getSerializedName()));
    }

    public static void registerModels(ModelEvent.RegisterAdditional event) {
        for (Look look : Look.values()) {
            event.register(model(look));
        }
    }

    @Override
    public void render(SledEntity sled, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float turn = Mth.rotLerp(partial, sled.yRotO, sled.getYRot());
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - turn));
        pose.translate(-0.5, 0, -0.5);
        NurseryRenderer.draw(model(sled.look()), pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        Entity puller = sled.puller();
        if (puller != null) {
            Vec3 nose = Vec3.directionFromRotation(0, turn).scale(0.75).add(0, 0.35, 0);
            Vec3 hand = puller.getPosition(partial).add(0, 0.85, 0).subtract(sled.getPosition(partial));
            rope(pose, buffers, nose, hand, 0.25F, 0xFFF38BAA);
        }
        super.render(sled, yaw, partial, pose, buffers, light);
    }

    /** Верёвочка с провисом; начало и конец — относительно точки, где рисуют. */
    static void rope(PoseStack pose, MultiBufferSource buffers, Vec3 from, Vec3 to, float sag, int color) {
        VertexConsumer line = buffers.getBuffer(RenderType.lineStrip());
        Vec3 way = to.subtract(from).normalize();
        PoseStack.Pose last = pose.last();
        for (int i = 0; i <= 16; i++) {
            float t = i / 16F;
            Vec3 at = from.lerp(to, t);
            line.addVertex(last, (float) at.x, (float) at.y - sag * 4 * t * (1 - t), (float) at.z).setColor(color)
                    .setNormal(last, (float) way.x, (float) way.y, (float) way.z);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(SledEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
