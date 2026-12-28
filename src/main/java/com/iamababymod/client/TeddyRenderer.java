package com.iamababymod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.iamababymod.MyMod;
import com.iamababymod.entity.TeddyEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Живой мишка: большая голова, ночной колпак и подушка в лапах. Текстуру рисует tools/gen_teddy.py. */
public class TeddyRenderer extends MobRenderer<TeddyEntity, TeddyRenderer.Model> {
    public static final ModelLayerLocation MODEL = new ModelLayerLocation(MyMod.id("living_teddy"), "main");
    private static final ResourceLocation TEXTURE = MyMod.id("textures/entity/living_teddy.png");

    public TeddyRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context.bakeLayer(MODEL)), 0.35F);
    }

    @Override
    public ResourceLocation getTextureLocation(TeddyEntity teddy) {
        return TEXTURE;
    }

    @Override
    protected void scale(TeddyEntity teddy, PoseStack pose, float partial) {
        // Первые полсекунды растёт из игрушки
        float s = Mth.clamp((teddy.tickCount + partial) / 10, 0.35F, 1);
        pose.scale(s, s, s);
    }

    /** Числа в texOffs и размеры кубиков повторены в tools/gen_teddy.py. */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 18).addBox(-3.5F, -7, -2.5F, 7, 7, 5)
                .texOffs(24, 18).addBox(-1, -1.6F, 2.2F, 2, 2, 1), PartPose.offset(0, 21, 0));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5, -8, -4, 10, 8, 8)
                .texOffs(36, 0).addBox(-2, -3.6F, -5, 4, 3, 1)
                .texOffs(36, 4).addBox(-6, -9.4F, -1, 3, 3, 2)
                .texOffs(46, 4).addBox(3, -9.4F, -1, 3, 3, 2)
                .texOffs(36, 10).addBox(-3, -0.8F, -3.4F, 6, 2, 1), PartPose.offset(0, 14, 0));
        PartDefinition cap = head.addOrReplaceChild("cap", CubeListBuilder.create()
                .texOffs(0, 32).addBox(-3.5F, -2, -3.5F, 7, 2, 7)
                .texOffs(28, 32).addBox(-2.5F, -5, -2.5F, 5, 3, 5), PartPose.offsetAndRotation(0.6F, -7.6F, 0, 0, 0, 0.12F));
        PartDefinition tail = cap.addOrReplaceChild("cap_tail", CubeListBuilder.create()
                .texOffs(48, 32).addBox(-1.5F, -4, -1.5F, 3, 4, 3), PartPose.offsetAndRotation(0.6F, -4.6F, 0, 0, 0, 0.9F));
        tail.addOrReplaceChild("pompom", CubeListBuilder.create().texOffs(48, 40).addBox(-1.5F, -3, -1.5F, 3, 3, 3), PartPose.offset(0, -3.6F, 0));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(24, 22).addBox(0, -1, -1.5F, 3, 6, 3), PartPose.offset(3.3F, 15.2F, 0));
        PartDefinition arm = root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(36, 22).addBox(-3, -1, -1.5F, 3, 6, 3), PartPose.offset(-3.3F, 15.2F, 0));
        arm.addOrReplaceChild("pillow", CubeListBuilder.create()
                .texOffs(0, 42).addBox(-4, -8, -1.5F, 8, 8, 3)
                .texOffs(22, 42).addBox(-3, -7, -2, 6, 6, 4, new CubeDeformation(0.1F)), PartPose.offsetAndRotation(-1.5F, 5, -1, 1.35F, 0, 0));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 54).addBox(-1.5F, 0, -2, 3, 4, 4), PartPose.offset(1.9F, 20, 0));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(14, 54).addBox(-1.5F, 0, -2, 3, 4, 4), PartPose.offset(-1.9F, 20, 0));
        return LayerDefinition.create(mesh, 64, 64);
    }

    public static class Model extends HierarchicalModel<TeddyEntity> {
        private final ModelPart root, body, head, cap, tail, leftArm, rightArm, leftLeg, rightLeg;

        Model(ModelPart root) {
            this.root = root;
            body = root.getChild("body");
            head = root.getChild("head");
            cap = head.getChild("cap");
            tail = cap.getChild("cap_tail");
            leftArm = root.getChild("left_arm");
            rightArm = root.getChild("right_arm");
            leftLeg = root.getChild("left_leg");
            rightLeg = root.getChild("right_leg");
        }

        @Override
        public ModelPart root() {
            return root;
        }

        @Override
        public void setupAnim(TeddyEntity teddy, float walk, float speed, float age, float yaw, float pitch) {
            root.getAllParts().forEach(ModelPart::resetPose);
            speed = Math.min(1, speed);
            float step = Mth.cos(walk * 0.9F);
            head.yRot = yaw * Mth.DEG_TO_RAD;
            head.xRot = pitch * Mth.DEG_TO_RAD;
            leftLeg.xRot = step * speed;
            rightLeg.xRot = -step * speed;
            // Ходит вперевалочку
            body.zRot = Mth.sin(walk * 0.9F) * 0.12F * speed;
            head.zRot = -body.zRot + Mth.sin(age * 0.06F) * 0.04F;
            head.y += Math.abs(step) * speed * 0.5F + Mth.sin(age * 0.1F) * 0.12F;
            tail.zRot += Mth.sin(age * 0.09F) * 0.1F + Mth.sin(walk * 0.9F) * 0.3F * speed;
            leftArm.xRot = -step * speed * 0.8F;
            leftArm.zRot = -0.25F - Mth.sin(age * 0.1F) * 0.04F;
            rightArm.xRot = -0.55F + step * speed * 0.25F;
            rightArm.zRot = 0.18F;
            if (teddy.isAggressive()) {
                rightArm.xRot = -2.5F + Mth.sin(age * 0.5F) * 0.12F;
                leftArm.xRot = -0.9F;
            }
            if (attackTime > 0) {
                float hit = Mth.sin(Mth.sqrt(attackTime) * Mth.PI);
                rightArm.xRot = -2.6F + 2.2F * hit;
                body.yRot = -0.25F * hit;
                head.y += hit * 0.4F;
            }
            if (teddy.isLeaving()) { // машет лапой на прощание
                leftArm.xRot = 0;
                leftArm.x += 1;
                leftArm.zRot = -2.05F + Mth.sin(age * 0.7F) * 0.3F;
            }
        }
    }
}
