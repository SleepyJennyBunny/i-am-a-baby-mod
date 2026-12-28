package com.iamababymod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.iamababymod.MyMod;
import com.iamababymod.entity.NannyEntity;
import com.iamababymod.entity.NannyEntity.Action;
import com.iamababymod.entity.NannyEntity.Mood;
import com.iamababymod.entity.NannyStyle;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/** Лицо меняется с настроением; спокойная няня моргает, а в разговоре шевелит губами. */
public class NannyRenderer extends HumanoidMobRenderer<NannyEntity, NannyModel> {
    private static final Map<String, ResourceLocation> FACES = new HashMap<>();

    public NannyRenderer(EntityRendererProvider.Context context) {
        super(context, new NannyModel(context.bakeLayer(NannyModel.MODEL)), 0.5F);
        addLayer(new NannyBookLayer(this, context.getModelSet()));
        addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack pose, MultiBufferSource buffers, int light, NannyEntity nanny, float limbSwing, float limbSwingAmount,
                    float partial, float age, float headYaw, float headPitch) {
                if (nanny.isKeter() && !nanny.isInvisible()) {
                    getParentModel().renderHalo(pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(getTextureLocation(nanny))), age);
                }
            }
        });
    }

    /** Пока рисуется портрет в окне разговора, имя над головой не нужно. */
    static boolean portrait;

    @Override
    protected boolean shouldShowName(NannyEntity nanny) {
        return !portrait && !ghost && super.shouldShowName(nanny);
    }

    private static ResourceLocation face(NannyStyle style, String name) {
        return FACES.computeIfAbsent(style.id() + "/" + name, f -> MyMod.id("textures/entity/nanny/" + f + ".png"));
    }

    /** Сейчас рисуется не сама няня, а её след. */
    private boolean ghost;

    /** Кому дорисовать след в этом кадре. Рисуется после всех существ, иначе прозрачный след вырезает дырки в тех, кто за ним. */
    private static final java.util.Set<NannyEntity> TRAILS = new java.util.LinkedHashSet<>();

    @Override
    public void render(NannyEntity nanny, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(nanny, yaw, partial, pose, buffers, light);
        Action action = nanny.getAction();
        if (!ghost && !portrait && (action == Action.COMBO || action == Action.FLIP || action == Action.DIVE)) {
            TRAILS.add(nanny);
        }
    }

    public static void onStage(net.neoforged.neoforge.client.event.RenderLevelStageEvent event) {
        if (event.getStage() != net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage.AFTER_ENTITIES || TRAILS.isEmpty()) {
            return;
        }
        var mc = net.minecraft.client.Minecraft.getInstance();
        var buffers = mc.renderBuffers().bufferSource();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        for (NannyEntity nanny : TRAILS) {
            if (mc.getEntityRenderDispatcher().getRenderer(nanny) instanceof NannyRenderer renderer) {
                renderer.trail(nanny, partial, event.getPoseStack(), event.getCamera().getPosition(), buffers, mc.getEntityRenderDispatcher().getPackedLightCoords(nanny, partial));
            }
        }
        TRAILS.clear();
        buffers.endBatch();
    }

    /** Полупрозрачные следы там, где няня была один, два и три тика назад. */
    private void trail(NannyEntity nanny, float partial, PoseStack pose, net.minecraft.world.phys.Vec3 camera, MultiBufferSource buffers, int light) {
        float[] saved = nanny.clientPose.clone();
        float savedAge = nanny.clientPoseAge;
        ghost = true;
        try {
            for (int i = 1; i <= 3; i++) {
                net.minecraft.world.phys.Vec3 at = nanny.trace(i, partial), back = at.subtract(nanny.getPosition(partial));
                if (back.lengthSqr() > 0.15 && back.lengthSqr() < 200) {
                    pose.pushPose();
                    pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
                    render(nanny, nanny.getViewYRot(partial), partial, pose, buffers, light);
                    pose.popPose();
                }
            }
        } finally {
            ghost = false;
            System.arraycopy(saved, 0, nanny.clientPose, 0, saved.length);
            nanny.clientPoseAge = savedAge;
        }
    }

    @Override
    protected boolean isBodyVisible(NannyEntity nanny) {
        return !ghost && super.isBodyVisible(nanny);
    }

    @Override
    protected void setupRotations(NannyEntity nanny, PoseStack pose, float age, float bodyYaw, float partial, float scale) {
        if (nanny.getAction() == Action.TWIRL) {
            bodyYaw += Math.min(1, nanny.actionTime(age) / 22) * 720;
        }
        super.setupRotations(nanny, pose, age, bodyYaw, partial, scale);
        float time = nanny.actionTime(age), pitch = switch (nanny.getAction()) {
            case COMBO -> -28;
            case FLIP -> -Math.min(1, time / 14) * 1080; // три оборота за прыжок
            case DIVE -> -Math.min(1, time / 3) * 165;
            default -> 0;
        };
        if (pitch != 0) {
            pose.translate(0, 0.95, 0);
            pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(pitch));
            pose.translate(0, -0.95, 0);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(NannyEntity nanny) {
        Mood mood = nanny.getMood();
        NannyStyle style = nanny.getStyle();
        if (mood == Mood.CALM) {
            if ((nanny.tickCount + nanny.getId() * 7) % 83 < 4) {
                return face(style, "blink");
            }
            Action action = nanny.getAction();
            if (action == Action.TALK && nanny.tickCount / 4 % 2 == 0 || (action == Action.SING || action == Action.SIT || action == Action.READ) && nanny.tickCount / 9 % 2 == 0) {
                return face(style, "talk");
            }
        }
        return face(style, mood.name().toLowerCase(Locale.ROOT));
    }
}
