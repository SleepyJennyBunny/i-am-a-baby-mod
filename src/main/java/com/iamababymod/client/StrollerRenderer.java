package com.iamababymod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.iamababymod.MyMod;
import com.iamababymod.block.RockerBlock;
import com.iamababymod.entity.StrollerEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.neoforge.client.event.ModelEvent;

/** Рисует коляску: рама, люлька (поворачивается), капюшон из шести долек и колёса, которые крутятся ровно на пройденный путь. */
public class StrollerRenderer extends EntityRenderer<StrollerEntity> {
    private static final int SLICES = 6;
    private static final float SLICE = 22.5F;

    public StrollerRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.7F;
    }

    private static ModelResourceLocation model(RockerBlock.Kind kind, String part) {
        return ModelResourceLocation.standalone(MyMod.id("block/stroller_" + kind.key() + "_" + part));
    }

    public static void registerModels(ModelEvent.RegisterAdditional event) {
        for (RockerBlock.Kind kind : RockerBlock.Kind.values()) {
            for (String part : new String[] {"frame", "tub", "hood", "brim", "wheel"}) {
                event.register(model(kind, part));
            }
        }
    }

    /** Радиусы колёс спереди и сзади; то же в STROLLERS (tools/gen_data.py). */
    private static float[] wheels(RockerBlock.Kind kind) {
        return switch (kind) {
            case MIDNIGHT, CLOUD -> new float[] {5, 5};
            case BUNNY, BEAR -> new float[] {6.5F, 6.5F};
            case DINO, KITTY -> new float[] {3.6F, 5};
        };
    }

    @Override
    public void render(StrollerEntity s, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        RockerBlock.Kind kind = s.kind();
        Minecraft mc = Minecraft.getInstance();
        boolean mine = mc.options.getCameraType().isFirstPerson() && mc.player != null && mc.player.getVehicle() == s;
        int none = OverlayTexture.NO_OVERLAY;
        float sway = StrollerEntity.sway(s.level().getGameTime() % 24000 + partial) * Mth.lerp(partial, s.rockOld, s.rock);
        float path = Mth.lerp(partial, s.wheelOld, s.wheel) + sway;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(partial, s.yRotO, s.getYRot())));
        pose.translate(0, 0, -sway);
        pose.pushPose();
        pose.translate(-0.5, 0, -0.5);
        NurseryRenderer.draw(model(kind, "frame"), pose, buffers, light, none);
        pose.popPose();
        float[] radius = wheels(kind);
        for (int i = 0; i < 4; i++) {
            float r = radius[i / 2] / 16;
            pose.pushPose();
            pose.translate((i % 2 * 2 - 1) * 0.6F, r, i / 2 == 0 ? -0.5 : 0.5);
            pose.mulPose(Axis.XP.rotation(-path / r));
            pose.scale(1, r * 3.2F, r * 3.2F);
            NurseryRenderer.draw(model(kind, "wheel"), pose, buffers, light, none);
            pose.popPose();
        }
        float flip = Mth.lerp(partial, s.flipOld, s.flip);
        flip = flip * flip * (3 - 2 * flip);
        pose.translate(0, Mth.sin(path * 5) * 0.006F + Mth.sin(flip * Mth.PI) * 0.12F, 0); // мягкие рессоры; при повороте люлька приподнимается
        pose.mulPose(Axis.YP.rotationDegrees(180 * flip));
        pose.pushPose();
        pose.translate(-0.5, 0, -0.5);
        NurseryRenderer.draw(model(kind, "tub"), pose, buffers, light, none);
        pose.popPose();
        float open = Mth.lerp(partial, s.hoodOld, s.hood);
        open = open * open * (3 - 2 * open);
        for (int i = 0; i < SLICES; i++) {
            float folded = 97 - i * 1.5F, raised = 90 - i * SLICE, size = 1 - i * 0.004F - (1 - open) * i * 0.012F;
            pose.pushPose();
            pose.translate(0, 17.5F / 16, 5F / 16);
            pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(open, folded, raised)));
            pose.scale(size, size, size);
            NurseryRenderer.draw(model(kind, i == SLICES - 1 ? "brim" : "hood"), pose, buffers, light, none);
            pose.popPose();
        }
        if (open > 0.4F) { // зверята под капюшоном, те же, что у качалки
            float tilt = (90 - (SLICES - 1) * SLICE) * Mth.DEG_TO_RAD * open, time = s.level().getGameTime() % 24000 + partial;
            for (int i = 0; i < 2; i++) {
                float size = open * (mine ? 0.5F : 0.8F), x = (i * 2 - 1) * (mine ? 6.4F : 5.4F) / 16, up = 11.2F / 16;
                pose.pushPose();
                pose.translate(x, 17.5F / 16 + Mth.cos(tilt) * up, 5F / 16 + Mth.sin(tilt) * up);
                pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(time * 0.08F + i * 2) * 6));
                pose.mulPose(Axis.XP.rotationDegrees(Mth.sin(time * 0.1F + i) * 5 + sway * 70));
                if (mine) {
                    pose.mulPose(Axis.YP.rotationDegrees(180));
                }
                pose.scale(size, size, size);
                NurseryRenderer.draw(ModelResourceLocation.standalone(MyMod.id("block/rocker_" + kind.key() + "_toy" + (i + 1))), pose, buffers, light, none);
                pose.popPose();
            }
        }
        pose.popPose();
        super.render(s, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(StrollerEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
