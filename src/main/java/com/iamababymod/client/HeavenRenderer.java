package com.iamababymod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.iamababymod.MyMod;
import com.iamababymod.entity.HeavenEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Серафимы и длань. Свет складывается с картинкой и не закрывает глубину, поэтому рисуется после всех существ. */
public abstract class HeavenRenderer extends EntityRenderer<HeavenEntity> {
    private static final ModelLayerLocation SERAPH = layer("seraph"), SERAPH_GLOW = layer("seraph_glow"), HAND = layer("heaven_hand"), HAND_GLOW = layer("heaven_hand_glow");
    private static final ResourceLocation LIGHT = MyMod.id("textures/entity/heaven/light.png");
    private static final List<HeavenEntity> QUEUE = new ArrayList<>();

    protected HeavenRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(MyMod.id(name), "main");
    }

    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(SERAPH, () -> Seraph.create(0));
        event.registerLayerDefinition(SERAPH_GLOW, () -> Seraph.create(0.9F));
        event.registerLayerDefinition(HAND, () -> Hand.create(0));
        event.registerLayerDefinition(HAND_GLOW, () -> Hand.create(0.7F));
    }

    @Override
    public void render(HeavenEntity guest, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        QUEUE.add(guest);
    }

    public static void onStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || QUEUE.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        var buffers = mc.renderBuffers().bufferSource();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        for (HeavenEntity guest : QUEUE) {
            if (mc.getEntityRenderDispatcher().getRenderer(guest) instanceof HeavenRenderer renderer) {
                Vec3 at = guest.getPosition(partial).subtract(camera);
                pose.pushPose();
                pose.translate(at.x, at.y, at.z);
                renderer.shine(guest, partial, pose, buffers);
                pose.popPose();
            }
        }
        QUEUE.clear();
        buffers.endBatch();
    }

    protected abstract void shine(HeavenEntity guest, float partial, PoseStack pose, MultiBufferSource buffers);

    static int light(float r, float g, float b, float power) {
        return 0xFF000000 | (int) (r * power * 255) << 16 | (int) (g * power * 255) << 8 | (int) (b * power * 255);
    }

    @Override
    public ResourceLocation getTextureLocation(HeavenEntity guest) {
        return LIGHT;
    }

    /** Белый силуэт: шесть крыльев, нимб и длинный меч. */
    public static class Seraph extends HeavenRenderer {
        private final ModelPart core, glow;

        public Seraph(EntityRendererProvider.Context context) {
            super(context);
            core = context.bakeLayer(SERAPH);
            glow = context.bakeLayer(SERAPH_GLOW);
        }

        static LayerDefinition create(float grow) {
            CubeDeformation g = new CubeDeformation(grow), thin = new CubeDeformation(grow * 0.6F);
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                    .addBox(-3.5F, -16, -2, 7, 8, 4, g).addBox(-2.5F, -8, -1.5F, 5, 4, 3, g).addBox(-3.5F, -4, -2.2F, 7, 7, 4.4F, g)
                    .addBox(-4.5F, 3, -2.8F, 9, 8, 5.6F, g).addBox(-5.5F, 11, -3.4F, 11, 6, 6.8F, g), PartPose.offset(0, 6, 0));
            PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().addBox(-2.5F, -6, -2.5F, 5, 6, 5, g)
                    .addBox(-3, -5.5F, 1, 6, 9, 2, g), PartPose.offset(0, -16.5F, 0));
            CubeListBuilder ring = CubeListBuilder.create();
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI / 6;
                ring.addBox((float) Math.cos(a) * 5 - 0.8F, (float) Math.sin(a) * 5 - 0.8F, 0, 1.6F, 1.6F, 0.6F, thin);
            }
            head.addOrReplaceChild("halo", ring, PartPose.offset(0, -4, 3.5F));
            for (int side : new int[] {1, -1}) {
                String name = side > 0 ? "left" : "right";
                PartDefinition arm = body.addOrReplaceChild(name + "_arm", CubeListBuilder.create().addBox(-1.1F, -1, -1.1F, 2.2F, 12, 2.2F, g), PartPose.offset(side * 4.6F, -15, 0));
                if (side < 0) {
                    arm.addOrReplaceChild("sword", CubeListBuilder.create().addBox(-0.5F, -3, -0.5F, 1, 5, 1, thin).addBox(-3, -4, -0.6F, 6, 1, 1.2F, thin)
                            .addBox(-1, -30, -0.3F, 2, 26, 0.6F, thin).addBox(-0.5F, -33, -0.3F, 1, 3, 0.6F, thin), PartPose.offsetAndRotation(0, 10.5F, 0, 1.45F, 0, 0));
                }
                for (int pair = 0; pair < 3; pair++) {
                    PartDefinition wing = body.addOrReplaceChild(name + "_wing" + pair, CubeListBuilder.create(), PartPose.offset(side * 1.5F, -14 + pair * 2.5F, 2.4F + pair * 0.3F));
                    float size = pair == 0 ? 1 : pair == 1 ? 0.85F : 0.65F;
                    for (int f = 0; f < 5; f++) { // перья веером
                        float length = (25 - f * 3.6F) * size;
                        wing.addOrReplaceChild("f" + f, CubeListBuilder.create().addBox(side > 0 ? 0 : -length, -1.4F, 0, length, 2.8F, 0.5F, thin)
                                .addBox(side > 0 ? length : -length - 1.5F, -0.8F, 0, 1.5F, 1.6F, 0.5F, thin), PartPose.offsetAndRotation(0, f * 0.7F, f * 0.12F, 0, 0, side * f * 0.24F));
                    }
                }
            }
            return LayerDefinition.create(mesh, 16, 16);
        }

        /** Рисовать только крылья или только всё остальное. */
        private static void wings(ModelPart root, boolean only) {
            ModelPart body = root.getChild("body");
            body.skipDraw = only;
            for (String name : new String[] {"head", "left_arm", "right_arm"}) {
                body.getChild(name).visible = !only;
            }
            for (int pair = 0; pair < 3; pair++) {
                body.getChild("left_wing" + pair).visible = body.getChild("right_wing" + pair).visible = only;
            }
        }

        private static void pose(ModelPart root, HeavenEntity guest, float partial) {
            root.getAllParts().forEach(ModelPart::resetPose);
            ModelPart body = root.getChild("body");
            float age = guest.tickCount + partial, swing = guest.swung(partial);
            for (int side : new int[] {1, -1}) {
                String name = side > 0 ? "left" : "right";
                for (int pair = 0; pair < 3; pair++) {
                    ModelPart wing = body.getChild(name + "_wing" + pair);
                    float beat = Mth.sin(age * 0.55F - pair * 0.7F);
                    wing.zRot = side * (-0.95F + pair * 0.75F + beat * 0.14F);
                    wing.yRot = side * (-0.3F + beat * 0.25F);
                }
            }
            ModelPart right = body.getChild("right_arm"), left = body.getChild("left_arm");
            body.getChild("head").getChild("halo").zRot = age * 0.08F;
            left.zRot = -0.35F;
            if (swing < 0) { // стоит с поднятым мечом
                right.xRot = -2.5F;
                right.zRot = 0.2F;
            } else { // рубит сверху вниз наискосок
                float t = Mth.clamp(swing / 7, 0, 1);
                right.xRot = -2.9F + t * t * 3.1F;
                right.yRot = -0.5F + t;
                body.xRot = 0.5F * Mth.sin(t * Mth.PI) + 0.15F;
                left.xRot = 0.8F;
            }
        }

        @Override
        protected void shine(HeavenEntity guest, float partial, PoseStack pose, MultiBufferSource buffers) {
            float s = guest.size(), power = Mth.clamp((guest.tickCount + partial) / 5, 0, 1);
            float swing = guest.swung(partial);
            if (swing > 11) {
                power *= Mth.clamp(1 - (swing - 11) / 5, 0, 1);
            }
            pose.mulPose(Axis.YP.rotationDegrees(180 - guest.getViewYRot(partial)));
            pose.scale(-s, -s, s);
            pose.translate(0, -1.5F, 0);
            VertexConsumer light = buffers.getBuffer(RenderType.eyes(LIGHT));
            pose(core, guest, partial);
            wings(core, false);
            core.render(pose, light, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, light(0.8F, 0.82F, 0.88F, power));
            wings(core, true); // крылья прозрачнее тела, иначе весь серафим сливается в пятно
            core.render(pose, light, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, light(0.13F, 0.15F, 0.2F, power));
            pose(glow, guest, partial);
            wings(glow, false);
            glow.render(pose, light, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, light(0.26F, 0.22F, 0.12F, power));
        }
    }

    /** Ладонь размером с дом, белый рукав и золотой браслет. Модель смотрит вверх по-настоящему, без майнкрафтовского переворота. */
    public static class Hand extends HeavenRenderer {
        private static final String[] SKINS = {"skin", "sleeve", "gold"};
        private final ModelPart core, glow;

        public Hand(EntityRendererProvider.Context context) {
            super(context);
            core = context.bakeLayer(HAND);
            glow = context.bakeLayer(HAND_GLOW);
        }

        static LayerDefinition create(float grow) {
            CubeDeformation g = new CubeDeformation(grow);
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            PartDefinition skin = root.addOrReplaceChild("skin", CubeListBuilder.create().addBox(-8, 0, -8, 16, 4.5F, 15, g).addBox(-7, 4.5F, -6, 14, 1, 12, g), PartPose.ZERO);
            float[] length = {9, 11.5F, 12.5F, 10.5F};
            for (int i = 0; i < 4; i++) {
                PartDefinition finger = skin.addOrReplaceChild("finger" + i, CubeListBuilder.create().addBox(-1.75F, -1.7F, -length[i] * 0.55F, 3.5F, 3.6F, length[i] * 0.55F, g),
                        PartPose.offsetAndRotation(-6 + i * 4, 2.4F, -8, 0.12F, (1.5F - i) * 0.09F, 0));
                finger.addOrReplaceChild("tip", CubeListBuilder.create().addBox(-1.6F, -1.6F, -length[i] * 0.5F, 3.2F, 3.3F, length[i] * 0.5F, g),
                        PartPose.offsetAndRotation(0, 0, -length[i] * 0.55F, -0.28F, 0, 0));
            }
            PartDefinition thumb = skin.addOrReplaceChild("thumb", CubeListBuilder.create().addBox(-2, -1.8F, -7, 4, 3.8F, 8, g), PartPose.offsetAndRotation(-7.5F, 2, 1, 0, 0.95F, 0));
            thumb.addOrReplaceChild("tip", CubeListBuilder.create().addBox(-1.8F, -1.7F, -5, 3.6F, 3.4F, 5, g), PartPose.offsetAndRotation(0, 0, -7, -0.15F, -0.4F, 0));
            PartPose up = PartPose.offsetAndRotation(0, 2.5F, 5, -1.15F, 0, 0); // рука уходит в небо
            skin.addOrReplaceChild("wrist", CubeListBuilder.create().addBox(-5, -3, 0, 10, 6.5F, 16, g), up);
            root.addOrReplaceChild("gold", CubeListBuilder.create().addBox(-6, -4, 9, 12, 8.5F, 3, g).addBox(-9.5F, -7.5F, 14.5F, 19, 15.5F, 2, g), up);
            root.addOrReplaceChild("sleeve", CubeListBuilder.create().addBox(-9, -7, 15, 18, 14.5F, 24, g).addBox(-11, -9, 34, 22, 18.5F, 90, g), up);
            return LayerDefinition.create(mesh, 16, 16);
        }

        @Override
        protected void shine(HeavenEntity guest, float partial, PoseStack pose, MultiBufferSource buffers) {
            float s = guest.size(); // ширина ладони в блоках, в модели это один блок
            pose.mulPose(Axis.YP.rotationDegrees(180 - guest.getViewYRot(partial)));
            pose.mulPose(Axis.YP.rotationDegrees(35)); // чуть вполоборота к няне, так видно пальцы
            pose.scale(s, s, s);
            for (String part : SKINS) {
                core.getChild(part).render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(MyMod.id("textures/entity/heaven/" + part + ".png"))), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            }
            glow.render(pose, buffers.getBuffer(RenderType.eyes(LIGHT)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, light(0.3F, 0.25F, 0.13F, 1));
        }
    }
}
