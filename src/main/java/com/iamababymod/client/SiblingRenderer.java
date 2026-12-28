package com.iamababymod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.iamababymod.MyMod;
import com.iamababymod.entity.SiblingEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Пять обычных человечков в свитерах. Скины рисует tools/gen_battle.py. */
public class SiblingRenderer extends HumanoidMobRenderer<SiblingEntity, PlayerModel<SiblingEntity>> {
    private static final ResourceLocation[] SKINS = new ResourceLocation[SiblingEntity.COUNT];

    static {
        for (int i = 0; i < SKINS.length; i++) {
            SKINS[i] = MyMod.id("textures/entity/sibling/" + i + ".png");
        }
    }

    public SiblingRenderer(EntityRendererProvider.Context context) {
        super(context, new Waving(context.bakeLayer(ModelLayers.PLAYER_SLIM)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(SiblingEntity guest) {
        return SKINS[guest.who()];
    }

    @Override
    protected void scale(SiblingEntity guest, PoseStack pose, float partial) {
        float s = 0.94F * Mth.clamp((guest.tickCount + partial) / 8, 0.1F, 1);
        pose.scale(s, s, s);
    }

    private static class Waving extends PlayerModel<SiblingEntity> {
        Waving(ModelPart root) {
            super(root, true);
        }

        @Override
        public void setupAnim(SiblingEntity guest, float walk, float speed, float age, float yaw, float pitch) {
            super.setupAnim(guest, walk, speed, age, yaw, pitch);
            float t = age + guest.who() * 7;
            boolean both = guest.who() == 2; // Аня машет обеими руками
            rightArm.xRot = 0;
            rightArm.zRot = 2.45F + Mth.sin(t * 0.45F) * 0.35F;
            if (both) {
                leftArm.xRot = 0;
                leftArm.zRot = -rightArm.zRot;
            }
            head.zRot = Mth.sin(t * 0.12F) * 0.08F;
            hat.copyFrom(head);
            rightSleeve.copyFrom(rightArm);
            leftSleeve.copyFrom(leftArm);
        }
    }
}
