package com.iamababymod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.iamababymod.MyMod;
import com.iamababymod.entity.DreamWhale;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Облачный кит. Шкурку рисует tools/gen_dreams2.py, размеры кубиков там те же. */
public class WhaleRenderer extends EntityRenderer<DreamWhale> {
    public static final ModelLayerLocation MODEL = new ModelLayerLocation(MyMod.id("dream_whale"), "main");
    private static final ResourceLocation AWAKE = MyMod.id("textures/entity/dream_whale.png"), BLINK = MyMod.id("textures/entity/dream_whale_blink.png");
    private static final float SIZE = 1.35F;

    private final ModelPart root, body, tail, tip, leftFin, rightFin, star;

    public WhaleRenderer(EntityRendererProvider.Context context) {
        super(context);
        root = context.bakeLayer(MODEL);
        body = root.getChild("body");
        tail = body.getChild("tail");
        tip = tail.getChild("tip");
        leftFin = body.getChild("left_fin");
        rightFin = body.getChild("right_fin");
        star = body.getChild("star");
        shadowRadius = 1.8F;
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-20, -12, -22, 40, 24, 44)
                .texOffs(0, 68).addBox(-18, -9, -32, 36, 20, 10)
                .texOffs(0, 98).addBox(-17, 11.5F, -26, 34, 4, 40)
                .texOffs(0, 142).addBox(-11, -15, -16, 22, 3, 30), PartPose.offset(0, 8.5F, 0));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(168, 0).addBox(-11, -7, 0, 22, 14, 18), PartPose.offset(0, 0, 21));
        PartDefinition tip = tail.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(168, 32).addBox(-6, -4, 0, 12, 8, 12), PartPose.offset(0, -1, 17));
        tip.addOrReplaceChild("left_fluke", CubeListBuilder.create().texOffs(168, 52).addBox(0, -1.5F, 0, 18, 3, 12), PartPose.offsetAndRotation(1, 0, 8, 0, -0.45F, -0.12F));
        tip.addOrReplaceChild("right_fluke", CubeListBuilder.create().texOffs(168, 52).mirror().addBox(-18, -1.5F, 0, 18, 3, 12), PartPose.offsetAndRotation(-1, 0, 8, 0, 0.45F, 0.12F));
        body.addOrReplaceChild("left_fin", CubeListBuilder.create().texOffs(92, 68).addBox(0, -1.5F, -6, 18, 3, 12), PartPose.offset(19, 7, -8));
        body.addOrReplaceChild("right_fin", CubeListBuilder.create().texOffs(92, 68).mirror().addBox(-18, -1.5F, -6, 18, 3, 12), PartPose.offset(-19, 7, -8));
        body.addOrReplaceChild("star", CubeListBuilder.create().texOffs(152, 98).addBox(-3, -3, -3, 6, 6, 6), PartPose.offset(0, -22, -24));
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void render(DreamWhale whale, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = whale.tickCount + partial, speed = whale.isVehicle() ? 1 : 0.6F;
        root.getAllParts().forEach(ModelPart::resetPose);
        tail.xRot = Mth.sin(age * 0.09F) * 0.14F * speed;
        tip.xRot = Mth.sin(age * 0.09F - 0.9F) * 0.28F * speed;
        leftFin.zRot = 0.25F + Mth.sin(age * 0.07F) * 0.25F;
        rightFin.zRot = -leftFin.zRot;
        leftFin.yRot = -0.35F;
        rightFin.yRot = 0.35F;
        star.yRot = age * 0.06F;
        star.y += Mth.sin(age * 0.1F) * 1.5F; // звёздочка вместо фонтанчика
        star.visible = whale.sings();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - yaw));
        pose.scale(-SIZE, -SIZE, SIZE);
        pose.translate(0, -1.5F, 0);
        ResourceLocation skin = whale.tickCount % 110 < 6 ? BLINK : AWAKE;
        root.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(skin)), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(whale, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(DreamWhale whale) {
        return AWAKE;
    }
}
