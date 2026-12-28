package com.iamababymod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.iamababymod.MyMod;
import com.mojang.math.Axis;
import com.iamababymod.diaper.DiaperData;
import com.iamababymod.diaper.DiaperDesign;
import com.iamababymod.diaper.PacifierLogic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/** Соска на лице: щиток 4 x 2 пикселя, кнопочка и колечко. Двигается вместе с головой. */
public class PacifierLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ModelLayerLocation MODEL = new ModelLayerLocation(MyMod.id("pacifier"), "main");
    private static final ResourceLocation TEXTURE = MyMod.id("textures/entity/pacifier.png");

    public static final ModelLayerLocation CREAM = new ModelLayerLocation(MyMod.id("cheek_cream"), "main");
    private static final ResourceLocation CREAM_TEXTURE = MyMod.id("textures/entity/cheek_cream.png");

    private final ModelPart cream;
    private final ModelPart shield;
    private final ModelPart details;

    public PacifierLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
        super(parent);
        ModelPart root = models.bakeLayer(MODEL);
        cream = models.bakeLayer(CREAM);
        shield = root.getChild("shield");
        details = root.getChild("details");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        // Второй слой скина на голове выступает до z = -4.5, щиток чуть впереди него
        mesh.getRoot().addOrReplaceChild("shield", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2, -3, -5, 4, 2, 1), PartPose.ZERO);
        mesh.getRoot().addOrReplaceChild("details", CubeListBuilder.create()
                .texOffs(0, 4).addBox(-1, -2.5F, -5.4F, 2, 1, 1)
                .texOffs(0, 8).addBox(-1.5F, -2, -5.5F, 3, 2, 0), PartPose.ZERO);
        return LayerDefinition.create(mesh, 16, 16);
    }

    /** Два мазка крема на щеках, по одному с каждой стороны, и точка на носу. */
    public static LayerDefinition createCream() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("dabs", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.8F, -2.7F, -4.75F, 1.6F, 0.9F, 0.3F)
                .texOffs(0, 0).addBox(2.2F, -2.7F, -4.75F, 1.6F, 0.9F, 0.3F)
                .texOffs(0, 0).addBox(-0.4F, -3, -4.75F, 0.8F, 0.6F, 0.3F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 16, 16);
    }

    /** Модель соски без сосочка, которая видна на лице. */
    public static ModelResourceLocation worn(DiaperDesign.Pattern hero) {
        return ModelResourceLocation.standalone(MyMod.id("item/worn_pacifier_" + hero.getSerializedName()));
    }

    private void renderHero(PoseStack pose, MultiBufferSource buffers, int light, DiaperData d) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel model = mc.getModelManager().getModel(worn(d.pacifierHero));
        pose.pushPose();
        getParentModel().head.translateAndRotate(pose);
        pose.translate(0, -1.6F / 16, -4.85F / 16);
        pose.mulPose(Axis.XP.rotationDegrees(180));
        pose.scale(0.31F, 0.31F, 0.5F);
        mc.getItemRenderer().render(PacifierLogic.asItem(d), ItemDisplayContext.NONE, false, pose, buffers, light, OverlayTexture.NO_OVERLAY, model);
        pose.popPose();
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing,
            float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
        DiaperData d = player.getData(MyMod.DIAPER_DATA);
        if (player.hasEffect(MyMod.CREAMY) && !player.isInvisible()) {
            pose.pushPose();
            getParentModel().head.translateAndRotate(pose);
            cream.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(CREAM_TEXTURE)), light, LivingEntityRenderer.getOverlayCoords(player, 0));
            pose.popPose();
        }
        if (!d.pacifier || player.isInvisible()) {
            return;
        }
        if (d.pacifierHero != null) {
            renderHero(pose, buffers, light, d);
            return;
        }
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0);
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        pose.pushPose();
        getParentModel().head.translateAndRotate(pose);
        shield.render(pose, buffer, light, overlay, com.iamababymod.diaper.DiaperDesign.soft(d.pacifierColor));
        details.render(pose, buffer, light, overlay, -1);
        pose.popPose();
    }
}
