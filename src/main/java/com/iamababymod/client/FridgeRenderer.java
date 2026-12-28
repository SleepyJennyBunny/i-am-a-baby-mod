package com.iamababymod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.iamababymod.MyMod;
import com.iamababymod.block.FridgeBlock;
import com.iamababymod.block.Look;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.ModelEvent;

/** Дверца холодильника: открывается вместе с рисунками на ней. */
public class FridgeRenderer implements BlockEntityRenderer<FridgeBlock.Entity> {
    /** Середины рисунков на дверце в точках модели (x справа налево, если смотреть спереди) и наклон. */
    private static final float[][] SPOTS = {{11.1F, 24, 4}, {5.6F, 23.4F, -5}, {11.1F, 17.4F, -4}, {5.6F, 16.8F, 5}, {11.1F, 10.8F, 3}, {5.6F, 10.2F, -3}};
    private static final float SIZE = 6.2F / 16, HINGE_X = 15.4F / 16, HINGE_Z = 3 / 16F, FRONT = 0.95F / 16;

    public FridgeRenderer(BlockEntityRendererProvider.Context context) {}

    private static ModelResourceLocation door(Look look) {
        return ModelResourceLocation.standalone(MyMod.id("block/fridge_door_" + look.getSerializedName()));
    }

    public static void registerModels(ModelEvent.RegisterAdditional event) {
        for (Look look : Look.values()) {
            event.register(door(look));
        }
    }

    @Override
    public void render(FridgeBlock.Entity fridge, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!(fridge.getBlockState().getBlock() instanceof FridgeBlock)) {
            return;
        }
        float open = 1 - fridge.door.getOpenness(partial);
        open = 1 - open * open * open;
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(180 - fridge.getBlockState().getValue(FridgeBlock.FACING).toYRot()));
        pose.translate(-0.5 + HINGE_X, 0, -0.5 + HINGE_Z);
        pose.mulPose(Axis.YP.rotationDegrees(-105 * open));
        pose.translate(-HINGE_X, 0, -HINGE_Z);
        NurseryRenderer.draw(door(fridge.getBlockState().getValue(Look.PROPERTY)), pose, buffers, light, overlay);
        for (int i = 0; i < fridge.drawings.size() && i < SPOTS.length; i++) {
            pose.pushPose();
            pose.translate(SPOTS[i][0] / 16, SPOTS[i][1] / 16, FRONT - i * 0.0004F);
            pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.mulPose(Axis.ZP.rotationDegrees(SPOTS[i][2]));
            DrawingArt.sheet(pose, buffers, fridge.drawings.get(i).cells(), true, SIZE, light);
            pose.popPose();
        }
        pose.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(FridgeBlock.Entity fridge) {
        return new AABB(fridge.getBlockPos()).inflate(1).expandTowards(0, 1, 0);
    }
}
