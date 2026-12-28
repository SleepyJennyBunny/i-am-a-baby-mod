package com.iamababymod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperDesign.Pattern;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** Объёмные детали подгузника на игроке: хвостики, оборки, бантики. */
class HeroExtras {
    static final ModelLayerLocation MODEL = new ModelLayerLocation(MyMod.id("diaper_extras"), "main");
    private static final ResourceLocation TEXTURE = MyMod.id("textures/entity/diaper/extras.png");
    // Клетки палитры, порядок как PALETTE в tools/gen_heroes.py
    private static final int WHITE = 0, PINK = 1, ROSE = 2, PEACH = 3, BLACK = 5, NAVY = 6, ORANGE = 7, SKY = 8, BLUE = 9, LILAC = 10, GOLD = 11, MINT = 12, CORAL = 13, GREEN = 14, SILVER = 15;

    private final ModelPart body, leftLeg, rightLeg;
    private final Map<Pattern, List<ModelPart>> parts = new EnumMap<>(Pattern.class);

    HeroExtras(EntityModelSet models) {
        ModelPart root = models.bakeLayer(MODEL);
        body = root.getChild("body");
        leftLeg = root.getChild("left_leg");
        rightLeg = root.getChild("right_leg");
        for (Pattern hero : Pattern.HEROES) {
            String name = hero.getSerializedName();
            parts.put(hero, List.of(body.getChild(name), leftLeg.getChild(name), rightLeg.getChild(name)));
        }
    }

    private static CubeListBuilder cube(CubeListBuilder list, int color, double x, double y, double z, double w, double h, double d) {
        return list.texOffs(color % 4 * 16, color / 4 * 16).addBox((float) x, (float) y, (float) z, (float) w, (float) h, (float) d);
    }

    /** Спина игрока — это z = 2, подгузник заканчивается на 2,35. По высоте он занимает 6..12. */
    static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition left = mesh.getRoot().addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition right = mesh.getRoot().addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.ZERO);
        for (Pattern hero : Pattern.HEROES) {
            CubeListBuilder b = CubeListBuilder.create();
            switch (hero) {
                case BUNNY -> cube(cube(b, WHITE, -1.5, 7.5, 2.3, 3, 3, 2.4), WHITE, -1, 8, 4.4, 2, 2, 0.6);
                case KITTY -> cube(cube(cube(b, PEACH, -0.5, 9, 2.3, 1, 1, 3), PEACH, -0.5, 5.5, 4.4, 1, 3.6, 1), ORANGE, -0.5, 4.3, 4.4, 1, 1.3, 1);
                case PANDA -> cube(b, BLACK, -1, 8, 2.3, 2, 2, 1.4);
                case PENGUIN -> cube(cube(b, NAVY, -1.5, 9.5, 2.3, 3, 1, 2), NAVY, -1, 9.8, 4.2, 2, 0.8, 1.2);
                case WHALE -> cube(cube(cube(b, BLUE, -1, 8, 2.3, 2, 2, 2.6), SKY, -3.6, 7.6, 4.2, 3, 0.9, 2), SKY, 0.6, 7.6, 4.2, 3, 0.9, 2);
                case UNICORN -> cube(cube(cube(b, PINK, -1.3, 7.5, 2.3, 0.9, 5, 1.2), LILAC, -0.4, 7, 2.4, 0.9, 6.2, 1.3), SKY, 0.5, 7.5, 2.3, 0.9, 5, 1.2);
                case DINO -> cube(cube(cube(cube(cube(b, MINT, -1.6, 8.4, 2.3, 3.2, 3, 2), MINT, -1.1, 9.4, 4.2, 2.2, 2, 2), MINT, -0.6, 10.3, 6.1, 1.2, 1.1, 1.5), CORAL, -0.4, 7.3, 2.6, 0.8, 1.2, 1.2), CORAL, -0.4, 8.5, 4.5, 0.8, 1, 1.1);
                case ASTRO -> cube(cube(cube(cube(b, SILVER, -2.4, 7, 2.3, 2, 3.6, 1.8), SILVER, 0.4, 7, 2.3, 2, 3.6, 1.8), ORANGE, -2, 10.6, 2.6, 1.2, 0.9, 1.2), ORANGE, 0.8, 10.6, 2.6, 1.2, 0.9, 1.2);
                case STRAWBERRY -> {
                    for (int i = 0; i < 4; i++) {
                        cube(b, GREEN, -4.1 + i * 2.1, 5.6, -2.7, 1.8, i % 2 == 0 ? 1.4 : 2, 0.4);
                        cube(b, GREEN, -4.1 + i * 2.1, 5.6, 2.3, 1.8, i % 2 == 0 ? 1.4 : 2, 0.4);
                    }
                }
                default -> {
                    for (int i = 0; i < 4; i++) {
                        cube(b, LILAC, -4 + i * 2.2, 10.6, 2.3, 1.4, 1.6, 1.2);
                        cube(b, PINK, -3.9 + i * 2.2, 12, 2.9, 1.2, 0.6, 1.1);
                    }
                }
            }
            boolean frill = hero.cut.equals("frill");
            if (frill) { // оборка по поясу и бантик спереди
                int color = hero == Pattern.STRAWBERRY ? CORAL : hero == Pattern.UNICORN ? LILAC : PINK;
                for (int i = 0; i < 4 && hero != Pattern.STRAWBERRY; i++) {
                    cube(b, i % 2 == 0 ? WHITE : color, -4.6 + i * 2.3, 5.7, -2.8, 2.3, 0.9, 0.5);
                    cube(b, i % 2 == 0 ? WHITE : color, -4.6 + i * 2.3, 5.7, 2.3, 2.3, 0.9, 0.5);
                }
                int bow = hero == Pattern.UNICORN ? GOLD : ROSE;
                cube(b, bow, -1.6, 6.4, -3, 1.2, 1.2, 0.5);
                cube(b, bow, 0.4, 6.4, -3, 1.2, 1.2, 0.5);
                cube(b, WHITE, -0.4, 6.6, -3.1, 0.8, 0.8, 0.6);
            }
            String name = hero.getSerializedName();
            body.addOrReplaceChild(name, b, PartPose.ZERO);
            left.addOrReplaceChild(name, legs(hero, frill, 1), PartPose.ZERO);
            right.addOrReplaceChild(name, legs(hero, frill, -1), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** Рюши вокруг ноги; side — наружная сторона. */
    private static CubeListBuilder legs(Pattern hero, boolean frill, int side) {
        CubeListBuilder b = CubeListBuilder.create();
        if (frill) {
            int color = hero == Pattern.STRAWBERRY ? CORAL : hero == Pattern.UNICORN ? LILAC : PINK;
            for (int row = 0; row < 2; row++) {
                int c = row == 0 ? WHITE : color;
                double y = 0.4 + row * 0.8, out = 2.4 + row * 0.25;
                double x0 = side > 0 ? -1.9 : -out;
                cube(b, c, x0, y, -out - 0.3, out + 1.9, 0.8, 0.5);
                cube(b, c, x0, y, out - 0.2, out + 1.9, 0.8, 0.5);
                cube(b, c, side > 0 ? out - 0.2 : -out - 0.3, y, -out, 0.5, 0.8, out * 2);
            }
        }
        return b;
    }

    void render(PoseStack pose, MultiBufferSource buffers, int light, int overlay, HumanoidModel<?> parent, Pattern hero) {
        parts.forEach((h, list) -> list.forEach(p -> p.visible = h == hero));
        body.copyFrom(parent.body);
        leftLeg.copyFrom(parent.leftLeg);
        rightLeg.copyFrom(parent.rightLeg);
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        body.render(pose, buffer, light, overlay, -1);
        leftLeg.render(pose, buffer, light, overlay, -1);
        rightLeg.render(pose, buffer, light, overlay, -1);
    }
}
