package com.iamababymod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.iamababymod.MyMod;
import com.iamababymod.block.CribBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Мобиль над кроваткой медленно крутится; у каждой кроватки свои игрушки (модели block/mobile_*). */
public class MobileRenderer implements BlockEntityRenderer<CribBlock.Entity> {
    public MobileRenderer(BlockEntityRendererProvider.Context context) {}

    public static ModelResourceLocation model(CribBlock.Kind kind) {
        return ModelResourceLocation.standalone(MyMod.id("block/mobile_" + kind.name().toLowerCase(java.util.Locale.ROOT)));
    }

    @Override
    public void render(CribBlock.Entity crib, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = crib.getBlockState();
        if (!(state.getBlock() instanceof CribBlock block) || !state.getValue(CribBlock.MOBILE)) {
            return;
        }
        float time = (crib.getLevel() == null ? 0 : crib.getLevel().getGameTime() % 24000) + partial;
        pose.pushPose();
        // Перекладина тянется от изголовья к середине кроватки
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(180 - state.getValue(CribBlock.FACING).toYRot()));
        pose.translate(0, 1.78 + Math.sin(time * 0.06) * 0.015, 0.1);
        pose.mulPose(Axis.YP.rotationDegrees(time * 1.5F));
        pose.translate(-0.5, 0, -0.5);
        Minecraft mc = Minecraft.getInstance();
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()), null,
                mc.getModelManager().getModel(model(block.kind)), 1, 1, 1, light, overlay, ModelData.EMPTY, RenderType.cutout());
        pose.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(CribBlock.Entity crib) {
        return new AABB(crib.getBlockPos()).inflate(1).expandTowards(0, 1, 0);
    }
}
