package com.iamababymod.client;

import com.iamababymod.MyMod;
import com.iamababymod.entity.NannyEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.iamababymod.entity.NannyEntity.Mood;
import com.iamababymod.entity.NannyStyle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Модель игрока с тонкими руками, пышная юбка, причёски и уборы на выбор (NannyStyle), катана. Позы зависят от настроения и занятия. */
public class NannyModel extends PlayerModel<NannyEntity> {
    public static final ModelLayerLocation MODEL = new ModelLayerLocation(MyMod.id("nanny"), "main");

    /** Детали, которые зависят от внешности. */
    private static final List<String> HEAD_PARTS = List.of("bun", "bow", "long", "ponytail", "twintails", "braids", "bob", "puffs",
            "straw_hat", "cap", "beret", "kerchief", "headband", "flower");

    private final Map<String, ModelPart> headParts = new HashMap<>();
    private final ModelPart katana, scythe, spear, twinRight, twinLeft;
    private final ModelPart floorHair;
    private final ModelPart halo;

    public NannyModel(ModelPart root) {
        super(root, true);
        HEAD_PARTS.forEach(name -> headParts.put(name, head.getChild(name)));
        katana = rightArm.getChild("katana");
        scythe = rightArm.getChild("scythe");
        spear = rightArm.getChild("spear");
        twinRight = rightArm.getChild("twin");
        twinLeft = leftArm.getChild("twin");
        floorHair = body.getChild("floor_hair");
        halo = head.getChild("halo");
        halo.visible = false; // рисуется отдельно, полупрозрачным
        // Место второго слоя одежды на развёртке занято юбкой и бантиком
        jacket.visible = false;
        leftSleeve.visible = false;
        rightSleeve.visible = false;
        leftPants.visible = false;
        rightPants.visible = false;
        hat.visible = false;
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, true);
        PartDefinition root = mesh.getRoot();
        root.getChild("body").addOrReplaceChild("skirt", CubeListBuilder.create()
                .texOffs(0, 32).addBox(-4.5F, 10, -2.5F, 9, 6, 5, new CubeDeformation(0.3F)), PartPose.ZERO);
        PartDefinition head = root.getChild("head");
        head.addOrReplaceChild("bun", CubeListBuilder.create().texOffs(28, 32).addBox(-2, -8.5F, 3.2F, 4, 4, 3), PartPose.ZERO);
        head.addOrReplaceChild("bow", CubeListBuilder.create()
                .texOffs(50, 32).addBox(-1, -9.6F, 2.6F, 2, 2, 2)
                .texOffs(42, 32).addBox(-4, -10.1F, 3.1F, 3, 3, 1)
                .texOffs(42, 32).addBox(1, -10.1F, 3.1F, 3, 3, 1), PartPose.ZERO);
        part(head, "long", CubeListBuilder.create()
                .texOffs(64, 0).addBox(-4, -1, 2.6F, 8, 11, 2, new CubeDeformation(0.25F))
                .texOffs(84, 0).addBox(-4.7F, -4, -0.5F, 1, 10, 4).texOffs(84, 0).mirror().addBox(3.7F, -4, -0.5F, 1, 10, 4));
        part(head, "ponytail", CubeListBuilder.create().texOffs(96, 0).addBox(-1.5F, -7.5F, 3.6F, 3, 3, 3))
                .addOrReplaceChild("tail", CubeListBuilder.create().texOffs(108, 0).addBox(-1, 0, 0, 2, 11, 2, new CubeDeformation(0.4F)), PartPose.offsetAndRotation(0, -6, 5.6F, 0.25F, 0, 0));
        PartDefinition twins = part(head, "twintails", CubeListBuilder.create());
        PartDefinition braids = part(head, "braids", CubeListBuilder.create());
        PartDefinition puffs = part(head, "puffs", CubeListBuilder.create());
        for (int side = -1; side <= 1; side += 2) {
            String name = side < 0 ? "right" : "left";
            twins.addOrReplaceChild(name, CubeListBuilder.create()
                    .texOffs(50, 32).addBox(-1, -1, -1, 2, 2, 2, new CubeDeformation(0.2F))
                    .texOffs(108, 0).addBox(-1, 0.8F, -1, 2, 11, 2, new CubeDeformation(0.35F)), PartPose.offsetAndRotation(side * 4.8F, -5.5F, 1.5F, 0.08F, 0, side * -0.3F));
            braids.addOrReplaceChild(name, CubeListBuilder.create()
                    .texOffs(116, 0).addBox(-1, 0, -1, 2, 9, 2, new CubeDeformation(0.2F)), PartPose.offsetAndRotation(side * 4.2F, -1.5F, -0.5F, -0.12F, 0, side * -0.1F));
            puffs.addOrReplaceChild(name, CubeListBuilder.create()
                    .texOffs(92, 16).addBox(-2, -2, -2, 4, 4, 4, new CubeDeformation(0.5F)), PartPose.offset(side * 4.4F, -8, 1));
        }
        part(head, "bob", CubeListBuilder.create().texOffs(64, 16).addBox(-4, -6.5F, -1.6F, 8, 7, 6, new CubeDeformation(0.45F)));
        part(head, "straw_hat", CubeListBuilder.create()
                .texOffs(64, 32).addBox(-7, -8, -7, 14, 1, 14).texOffs(64, 48).addBox(-4, -11, -4, 8, 3, 8, new CubeDeformation(0.3F)));
        part(head, "cap", CubeListBuilder.create().texOffs(98, 48).addBox(-4.5F, -9.6F, -3, 9, 2, 1));
        part(head, "beret", CubeListBuilder.create().texOffs(64, 64).addBox(-5.2F, -9.8F, -4.6F, 10, 2, 10));
        part(head, "kerchief", CubeListBuilder.create().texOffs(64, 80).addBox(-4, -8.2F, -3, 8, 4, 8, new CubeDeformation(0.4F)));
        part(head, "headband", CubeListBuilder.create().texOffs(98, 80).addBox(-4, -8, -2.2F, 8, 7, 2, new CubeDeformation(0.6F)));
        part(head, "flower", CubeListBuilder.create().texOffs(98, 94).addBox(4, -8, -2.5F, 1, 3, 3).texOffs(98, 94).addBox(4.6F, -7, -1.5F, 1, 1, 1));
        part(root.getChild("body"), "floor_hair", CubeListBuilder.create().texOffs(0, 88).addBox(-4.8F, 8, 3.4F, 9.6F, 15, 1.4F));
        part(head, "halo", CubeListBuilder.create()
                .texOffs(0, 108).addBox(-5, -11.5F, -5, 10, 0.7F, 1).texOffs(0, 108).addBox(-5, -11.5F, 4, 10, 0.7F, 1)
                .texOffs(0, 111).addBox(-5, -11.5F, -4, 1, 0.7F, 8).texOffs(0, 111).addBox(4, -11.5F, -4, 1, 0.7F, 8));
        PartDefinition katana = part(root.getChild("right_arm"), "katana", CubeListBuilder.create()
                .texOffs(42, 64).addBox(-1, 8.6F, -2.5F, 1, 1, 7, new CubeDeformation(0.15F))
                .texOffs(42, 74).addBox(-2, 7.6F, -3.2F, 3, 3, 1));
        PartDefinition blade = katana.addOrReplaceChild("blade", CubeListBuilder.create()
                .texOffs(0, 64).addBox(-0.25F, -1, -16, 0.5F, 2, 16), PartPose.offset(-0.5F, 9.1F, -3));
        blade.addOrReplaceChild("tip", CubeListBuilder.create()
                .texOffs(0, 64).addBox(-0.25F, -1, -18, 0.5F, 1.8F, 18.3F), PartPose.offsetAndRotation(0, 0, -15.8F, -0.09F, 0, 0));
        // Древко идёт вдоль клинка катаны: вперёд от ладони
        PartDefinition scythe = root.getChild("right_arm").addOrReplaceChild("scythe", CubeListBuilder.create()
                .texOffs(28, 88).addBox(-0.5F, -13, -0.5F, 1, 30, 1), PartPose.offsetAndRotation(-0.5F, 9.1F, 0, -Mth.HALF_PI, 0, 0));
        PartDefinition edge = scythe.addOrReplaceChild("edge", CubeListBuilder.create().texOffs(42, 74).addBox(-1, -1.4F, -1, 2, 2.8F, 2)
                .texOffs(0, 64).addBox(-0.3F, -1.6F, 0.6F, 0.6F, 3.2F, 6), PartPose.offset(0, 16, 0));
        PartDefinition bend = edge.addOrReplaceChild("bend", CubeListBuilder.create()
                .texOffs(0, 64).addBox(-0.25F, -1.4F, 0, 0.5F, 2.6F, 6), PartPose.offsetAndRotation(0, 0, 6.2F, 0.38F, 0, 0));
        bend.addOrReplaceChild("tip", CubeListBuilder.create()
                .texOffs(0, 64).addBox(-0.2F, -1.1F, 0, 0.4F, 1.6F, 5), PartPose.offsetAndRotation(0, 0, 5.8F, 0.42F, 0, 0));
        PartDefinition spear = root.getChild("right_arm").addOrReplaceChild("spear", CubeListBuilder.create()
                .texOffs(28, 88).addBox(-0.5F, -12, -0.5F, 1, 30, 1)
                .texOffs(42, 74).addBox(-1, 17.4F, -1, 2, 1.2F, 2)
                .texOffs(0, 64).addBox(-0.25F, 18.6F, -1.5F, 0.5F, 4, 3)
                .texOffs(0, 64).addBox(-0.2F, 22.6F, -0.8F, 0.4F, 2.4F, 1.6F), PartPose.offsetAndRotation(-0.5F, 9.1F, 0, -Mth.HALF_PI, 0, 0));
        spear.addOrReplaceChild("ribbon", CubeListBuilder.create().texOffs(98, 80).addBox(0, 0, 0, 0.2F, 5, 1.6F), PartPose.offsetAndRotation(0, 17, 0.6F, 2.5F, 0, 0));
        for (String arm : List.of("right_arm", "left_arm")) {
            float x = arm.equals("right_arm") ? -0.5F : 0.5F;
            part(root.getChild(arm), "twin", CubeListBuilder.create()
                    .texOffs(42, 64).addBox(x - 0.5F, 8.6F, -2, 1, 1, 5).texOffs(42, 74).addBox(x - 1, 8.1F, -2.6F, 2, 2, 0.8F)
                    .texOffs(0, 64).addBox(x - 0.25F, 8.2F, -12.6F, 0.5F, 1.8F, 10).texOffs(0, 64).addBox(x - 0.2F, 8.2F, -14.6F, 0.4F, 1.1F, 2));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static PartDefinition part(PartDefinition parent, String name, CubeListBuilder cubes) {
        return parent.addOrReplaceChild(name, cubes, PartPose.ZERO);
    }

    /** Нимб над головой, мягко покачивается. */
    void renderHalo(PoseStack pose, VertexConsumer buffer, float age) {
        pose.pushPose();
        head.translateAndRotate(pose);
        pose.translate(0, Mth.sin(age * 0.08F) * 0.03F, 0);
        halo.visible = true;
        halo.render(pose, buffer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        halo.visible = false;
        pose.popPose();
    }

    /** Позы перетекают одна в другую: руки, ноги и наклоны догоняют цель, а не перескакивают. Ходьба не сглаживается. */
    private void blend(NannyEntity nanny, float age, float speed) {
        boolean walking = nanny.getAction() == NannyEntity.Action.NONE && nanny.walkAnimation.speed() > 0.15F;
        float[] goal = {rightArm.xRot, rightArm.yRot, rightArm.zRot, leftArm.xRot, leftArm.yRot, leftArm.zRot, head.zRot, body.zRot, rightLeg.xRot, leftLeg.xRot, rightLeg.yRot, leftLeg.yRot};
        float[] pose = nanny.clientPose;
        float passed = age - nanny.clientPoseAge;
        if (passed < 0 || passed > 10 || Float.isNaN(nanny.clientPoseAge)) {
            System.arraycopy(goal, 0, pose, 0, goal.length);
        } else {
            float step = 1 - (float) Math.exp(-passed * (walking ? 0.8F : speed));
            for (int i = 0; i < goal.length; i++) {
                pose[i] += (goal[i] - pose[i]) * step;
            }
        }
        nanny.clientPoseAge = age;
        rightArm.xRot = pose[0];
        rightArm.yRot = pose[1];
        rightArm.zRot = pose[2];
        leftArm.xRot = pose[3];
        leftArm.yRot = pose[4];
        leftArm.zRot = pose[5];
        head.zRot = pose[6];
        body.zRot = pose[7];
        rightLeg.xRot = pose[8];
        leftLeg.xRot = pose[9];
        rightLeg.yRot = pose[10];
        leftLeg.yRot = pose[11];
        hat.copyFrom(head);
    }

    private static float ease(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    @Override
    public void setupAnim(NannyEntity nanny, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch) {
        rightLeg.zRot = leftLeg.zRot = 0;
        riding = nanny.isSitting();
        super.setupAnim(nanny, limbSwing, limbSwingAmount * 0.6F, age, headYaw, headPitch);
        headParts.forEach((name, part) -> part.visible = nanny.getStyle().parts.contains(name));
        floorHair.visible = nanny.getStyle().parts.contains("floor_hair");
        NannyEntity.Action action = nanny.getAction();
        body.zRot = 0;
        float time = nanny.actionTime(age);
        NannyStyle.Weapon weapon = nanny.getStyle().weapon;
        boolean fights = action == NannyEntity.Action.COMBO || action == NannyEntity.Action.FLIP || action == NannyEntity.Action.CALL || action == NannyEntity.Action.DIVE;
        boolean armed = fights || action == NannyEntity.Action.DRAW || action == NannyEntity.Action.SLASH || action == NannyEntity.Action.SHEATHE && time < 17;
        katana.visible = armed && weapon == NannyStyle.Weapon.KATANA;
        scythe.visible = armed && weapon == NannyStyle.Weapon.SCYTHE;
        spear.visible = armed && weapon == NannyStyle.Weapon.SPEAR;
        twinRight.visible = twinLeft.visible = armed && weapon == NannyStyle.Weapon.TWINS;
        scythe.zRot = spear.zRot = 0;
        spear.z = 0;
        head.zRot = 0; // базовая модель наклон головы сама не сбрасывает
        switch (action) {
            case WAVE -> {
                rightArm.xRot = 0;
                rightArm.zRot = 2.5F + Mth.sin(age * 0.6F) * 0.3F;
            }
            case TALK -> {
                rightArm.xRot -= 0.6F + Mth.sin(age * 0.25F) * 0.25F;
                rightArm.yRot -= 0.25F;
                leftArm.xRot -= 0.25F + Mth.sin(age * 0.18F + 2) * 0.15F;
                head.xRot += Mth.sin(age * 0.3F) * 0.05F;
            }
            case SING -> {
                head.zRot = Mth.sin(age * 0.12F) * 0.16F;
                rightArm.xRot = leftArm.xRot = -0.75F;
                rightArm.yRot = -0.5F;
                leftArm.yRot = 0.5F;
            }
            case SIT -> { // на краю кровати: ладони на коленях, покачивается в такт напеву
                head.zRot = Mth.sin(age * 0.1F) * 0.1F;
                body.zRot = Mth.sin(age * 0.1F) * 0.03F;
                rightArm.xRot = leftArm.xRot = -0.7F;
                rightArm.yRot = -0.25F;
                leftArm.yRot = 0.25F;
                rightArm.zRot = leftArm.zRot = 0;
            }
            case READ, LEAF -> { // книжка перед собой, иногда переворачивает страницу
                float open = ease(time / NannyBookLayer.OPENING), page = Mth.sin(NannyBookLayer.page(nanny, age) * Mth.PI);
                rightArm.xRot = Mth.lerp(open, -0.6F, -1.0F);
                rightArm.yRot = Mth.lerp(open, -0.6F, -0.2F) - page * 0.55F; // правая ладошка ведёт страницу
                rightArm.zRot = 0;
                leftArm.xRot = Mth.lerp(open, -0.6F, -1.0F);
                leftArm.yRot = Mth.lerp(open, 0.6F, 0.2F);
                leftArm.zRot = 0;
                rightArm.xRot -= page * 0.25F;
                if (action == NannyEntity.Action.READ) {
                    head.xRot = 0.35F;
                } else { // альбом: то на картинку, то на того, с кем листают
                    head.xRot = Mth.lerp(ease(Mth.sin(age * 0.05F) * 2), 0.38F, head.xRot);
                }
            }
            case WORK -> {
                rightArm.xRot = -1.0F + Mth.sin(age * 0.35F) * 0.25F;
                head.xRot = 0.45F;
            }
            case PAT -> { // рука над головой игрока: пат-пат-пат
                rightArm.xRot = -1.75F + Mth.sin(time * 0.8F) * 0.16F;
                rightArm.yRot = -0.15F + Mth.sin(time * 0.4F) * 0.12F;
                rightArm.zRot = 0;
                head.zRot = 0.12F;
            }
            case GIGGLE -> {
                rightArm.xRot = -2.1F;
                rightArm.yRot = -0.55F;
                head.xRot += Mth.sin(time * 1.1F) * 0.08F;
                head.zRot = 0.1F;
            }
            case TWIRL -> {
                rightArm.zRot = 1.3F;
                leftArm.zRot = -1.3F;
                rightArm.xRot = leftArm.xRot = 0;
            }
            case STRETCH -> {
                float up = Mth.sin(Mth.clamp(time / 45, 0, 1) * Mth.PI);
                rightArm.xRot = leftArm.xRot = -3.0F * up;
                rightArm.zRot = 0.2F * up;
                leftArm.zRot = -0.2F * up;
                head.xRot = -0.3F * up;
            }
            case DRAW -> { // от бедра вверх, клинок описывает дугу и замирает над головой
                float up = ease((time - 2) / 7);
                rightArm.xRot = Mth.lerp(up, -0.7F, -2.5F);
                rightArm.yRot = Mth.lerp(up, -0.9F, 0.1F);
                rightArm.zRot = Mth.lerp(up, 0, 0.35F);
                leftArm.xRot = Mth.lerp(up, -0.5F, -1.3F);
                leftArm.yRot = Mth.lerp(up, 0.4F, 0.2F);
                head.xRot = Mth.lerp(up, 0.35F, -0.05F);
                rightLeg.xRot = -0.25F * up;
                leftLeg.xRot = 0.35F * up;
                switch (weapon) {
                    case SCYTHE -> { // полный оборот над головой
                        scythe.zRot = (1 - up) * 9;
                        leftArm.xRot = Mth.lerp(up, -0.5F, -2.2F);
                    }
                    case SPEAR -> {
                        spear.zRot = (1 - up) * 12;
                        rightArm.xRot = Mth.lerp(up, -0.7F, -1.7F);
                        rightArm.yRot = 0.3F * up;
                    }
                    case TWINS -> { // крест-накрест
                        rightArm.xRot = leftArm.xRot = Mth.lerp(up, -0.6F, -1.9F);
                        rightArm.yRot = Mth.lerp(up, 0.4F, -0.75F);
                        leftArm.yRot = -rightArm.yRot;
                        rightArm.zRot = leftArm.zRot = 0;
                    }
                    case KATANA -> { }
                }
            }
            case SLASH -> {
                float swing = Mth.sin(time * 1.3F);
                rightArm.xRot = -1.45F + Mth.cos(time * 0.8F) * 0.35F;
                rightArm.yRot = swing * 1.5F;
                rightArm.zRot = swing * 0.4F;
                leftArm.xRot = 0.8F;
                leftArm.zRot = -0.7F;
                body.zRot = swing * 0.08F;
                rightLeg.xRot = -0.7F;
                leftLeg.xRot = 0.7F;
                switch (weapon) {
                    case SCYTHE -> { // широкий покос двумя руками
                        rightArm.xRot = -1.3F;
                        rightArm.yRot = Mth.sin(time * 0.9F) * 1.7F;
                        leftArm.xRot = -1.2F;
                        leftArm.yRot = rightArm.yRot * 0.6F + 0.5F;
                        leftArm.zRot = 0;
                        scythe.zRot = Mth.sin(time * 0.9F) > 0 ? 1.4F : -1.4F;
                        body.zRot = Mth.sin(time * 0.9F) * 0.14F;
                    }
                    case SPEAR -> { // частые уколы
                        rightArm.xRot = -1.55F;
                        rightArm.yRot = Mth.sin(time * 0.5F) * 0.4F;
                        rightArm.zRot = 0;
                        spear.z = -7 * Math.max(0, Mth.sin(time * 1.7F));
                    }
                    case TWINS -> {
                        leftArm.xRot = -1.45F + Mth.sin(time * 0.8F) * 0.35F;
                        leftArm.yRot = Mth.cos(time * 1.3F) * 1.3F;
                        leftArm.zRot = -Mth.cos(time * 1.3F) * 0.4F;
                    }
                    case KATANA -> { }
                }
            }
            case COMBO -> { // выпад: вытянулась стрелой, клинок режет крест-накрест
                float cut = Mth.sin(time * Mth.PI / 4);
                rightArm.xRot = -1.7F + Math.abs(cut) * 0.3F;
                rightArm.yRot = cut * 1.35F;
                rightArm.zRot = cut * 0.5F;
                leftArm.xRot = 1.1F;
                leftArm.zRot = -0.45F;
                if (weapon == NannyStyle.Weapon.TWINS) {
                    leftArm.xRot = rightArm.xRot;
                    leftArm.yRot = -rightArm.yRot;
                    leftArm.zRot = -rightArm.zRot;
                } else if (weapon == NannyStyle.Weapon.SCYTHE) {
                    leftArm.xRot = -1.3F;
                    leftArm.yRot = rightArm.yRot * 0.6F + 0.5F;
                    leftArm.zRot = 0;
                    scythe.zRot = cut * 1.5F;
                } else if (weapon == NannyStyle.Weapon.SPEAR) {
                    rightArm.xRot = -1.55F;
                    rightArm.yRot = cut * 0.3F;
                    spear.z = -8 * Math.abs(cut);
                }
                rightLeg.xRot = -0.95F;
                leftLeg.xRot = 0.95F;
            }
            case FLIP -> { // сальто: сгруппировалась в комочек
                rightArm.xRot = -1.3F;
                leftArm.xRot = -1.3F;
                rightArm.yRot = -0.3F;
                leftArm.yRot = 0.3F;
                rightArm.zRot = leftArm.zRot = 0;
                rightLeg.xRot = leftLeg.xRot = -1.5F;
                head.xRot = 0.5F;
            }
            case CALL -> { // зовёт помощниц: руки к небу
                rightArm.xRot = leftArm.xRot = -2.75F + Mth.sin(time * 0.35F) * 0.12F;
                rightArm.yRot = leftArm.yRot = 0;
                rightArm.zRot = 0.45F;
                leftArm.zRot = -0.45F;
                rightLeg.xRot = 0.35F;
                leftLeg.xRot = -0.1F;
                head.xRot = -0.35F;
            }
            case DIVE -> { // вниз головой, клинок вперёд
                rightArm.xRot = leftArm.xRot = -2.9F;
                rightArm.yRot = leftArm.yRot = 0;
                rightArm.zRot = -0.12F;
                leftArm.zRot = 0.12F;
                rightLeg.xRot = 0.15F;
                leftLeg.xRot = -0.15F;
                head.xRot = -0.5F;
            }
            case SHEATHE -> { // спиной к врагам, клинок медленно уходит в ножны
                float down = ease(time / 16);
                rightArm.xRot = Mth.lerp(down, -1.5F, -0.7F);
                rightArm.yRot = Mth.lerp(down, 0.8F, -0.95F);
                leftArm.xRot = -0.55F;
                leftArm.yRot = 0.45F;
                head.xRot = 0.35F * down;
                if (weapon == NannyStyle.Weapon.SCYTHE || weapon == NannyStyle.Weapon.SPEAR) { // древко крутится в ладони и пропадает
                    scythe.zRot = spear.zRot = down * 9;
                }
            }
            case LEAD -> { // ладошка протянута назад, к тому, кого ведут спать
                rightArm.xRot = 0.75F + Mth.sin(age * 0.3F) * 0.05F;
                rightArm.yRot = 0;
                rightArm.zRot = 0.25F;
                head.zRot = Mth.sin(age * 0.15F) * 0.06F;
            }
            case WHISPER -> { // ладошка у рта, наклон к сестре
                float lean = ease(time / 8);
                rightArm.xRot = -1.85F * lean;
                rightArm.yRot = -0.05F * lean;
                rightArm.zRot = 0;
                leftArm.xRot = -0.35F * lean;
                leftArm.yRot = 0.5F * lean;
                head.xRot = 0.12F * lean + Mth.sin(age * 0.35F) * 0.04F;
                head.zRot = 0.2F * lean;
                body.zRot = 0.05F * lean;
            }
            case BOW -> { // реверанс: юбку в стороны, ножку назад
                float down = Mth.sin(Mth.clamp(time / 28, 0, 1) * Mth.PI);
                rightArm.xRot = leftArm.xRot = -0.15F * down;
                rightArm.zRot = 0.75F * down;
                leftArm.zRot = -0.75F * down;
                head.xRot = 0.6F * down;
                rightLeg.xRot = 0.45F * down;
                leftLeg.xRot = -0.2F * down;
            }
            case POSE -> { // обе смотрят на игрока: одна руку в бок, старшая скрестила руки
                float in = ease(time / 7);
                if (nanny.isKeter()) {
                    rightArm.xRot = leftArm.xRot = -1.0F * in;
                    rightArm.yRot = -0.8F * in;
                    leftArm.yRot = 0.8F * in;
                    rightArm.zRot = leftArm.zRot = 0;
                    head.zRot = 0.14F * in;
                } else {
                    leftArm.xRot = 0.35F * in;
                    leftArm.zRot = -0.75F * in;
                    leftArm.yRot = 0.5F * in;
                    rightArm.xRot = 0.35F * in;
                    rightArm.zRot = 0.75F * in;
                    rightArm.yRot = -0.5F * in;
                    head.zRot = -0.16F * in;
                }
                head.xRot = 0.1F * in;
                rightLeg.xRot = -0.08F * in;
            }
            case DESCEND -> { // руки в стороны, подол и ноги чуть позади
                float open = 1 - ease((time - 28) / 16);
                rightArm.zRot = 0.35F + 0.95F * open + Mth.sin(age * 0.1F) * 0.05F;
                leftArm.zRot = -rightArm.zRot;
                rightArm.xRot = leftArm.xRot = 0.15F * open;
                rightLeg.xRot = 0.3F * open;
                leftLeg.xRot = 0.12F * open;
                head.xRot = 0.28F;
            }
            case BONK -> { // замах подушкой и мягкий «бонк»
                float beat = time % 16 / 16;
                float up = beat < 0.5F ? ease(beat * 2) : 1 - ease((beat - 0.5F) * 6);
                rightArm.xRot = Mth.lerp(up, -1.1F, -2.9F);
                rightArm.yRot = -0.2F;
                rightArm.zRot = 0;
                leftArm.xRot = 0.35F;
                leftArm.zRot = -0.75F;
                leftArm.yRot = 0.5F;
                head.xRot += 0.12F;
            }
            case TIGHTS -> { // колготки наготове: держит повыше и помахивает
                rightArm.xRot = -1.9F + Mth.sin(age * 0.45F) * 0.2F;
                rightArm.yRot = -0.15F;
                rightArm.zRot = 0.1F;
                leftArm.xRot = -1.3F + Mth.sin(age * 0.45F + 1) * 0.12F;
                leftArm.yRot = 0.3F;
                head.zRot = Mth.sin(age * 0.2F) * 0.08F;
            }
            case PUSH, LULL -> { // обе ладони на ручке коляски
                float reach = action == NannyEntity.Action.LULL ? com.iamababymod.entity.StrollerEntity.sway(nanny.level().getGameTime() % 24000 + age % 1) : 0;
                rightArm.xRot = leftArm.xRot = -1.15F - reach * 1.6F;
                rightArm.yRot = -0.08F;
                leftArm.yRot = 0.08F;
                rightArm.zRot = leftArm.zRot = 0;
                if (action == NannyEntity.Action.LULL) {
                    head.zRot = Mth.sin(age * 0.11F) * 0.14F;
                    head.xRot += 0.12F;
                }
            }
            case TIE -> { // обе ладошки порхают: завернуть, подоткнуть, завязать
                float work = Mth.sin(time * 0.7F), other = Mth.sin(time * 0.7F + 2);
                rightArm.xRot = -1.05F + work * 0.22F;
                leftArm.xRot = -1.05F + other * 0.22F;
                rightArm.yRot = -0.3F + other * 0.22F;
                leftArm.yRot = 0.3F - work * 0.22F;
                rightArm.zRot = leftArm.zRot = 0;
                head.xRot = 0.35F;
                head.zRot = Mth.sin(time * 0.12F) * 0.1F;
            }
            case CARRY, ROCK, HUSH -> {
                rightArm.xRot = -0.95F;
                rightArm.yRot = -0.42F;
                rightArm.zRot = 0;
                if (action != NannyEntity.Action.CARRY) { // баю-бай: качается вся, глаз не сводит
                    float sway = SwaddleClient.rocking(nanny, age % 1);
                    body.zRot = sway * 0.25F;
                    head.zRot = sway * 0.7F;
                    head.xRot = 0.35F;
                    head.yRot = 0.35F;
                } else {
                    head.xRot += 0.12F;
                }
            }
            case COUNT -> { // ладошки на глазах, но разок подглядывает
                float peek = time % 160 > 130 ? ease((time % 160 - 130) / 5) * (1 - ease((time % 160 - 152) / 6)) : 0;
                rightArm.xRot = -2.2F;
                rightArm.yRot = -0.42F;
                rightArm.zRot = 0;
                leftArm.xRot = -2.2F + peek * 0.55F;
                leftArm.yRot = 0.42F + peek * 0.15F;
                leftArm.zRot = 0;
                head.xRot = 0.12F;
                head.yRot = peek * 0.25F;
                head.zRot = Mth.sin(age * 0.16F) * 0.06F;
            }
            case RATTLE -> { // погремушка перед личиком, сама чуть наклонилась
                float shake = Mth.sin(time * 1.5F) * (Mth.sin(time * 0.18F) > -0.4F ? 1 : 0.15F);
                rightArm.xRot = -1.55F + shake * 0.13F;
                rightArm.yRot = -0.25F + Mth.sin(time * 0.18F) * 0.2F;
                rightArm.zRot = shake * 0.3F;
                leftArm.xRot = -0.45F;
                leftArm.yRot = 0.35F;
                leftArm.zRot = 0;
                head.zRot = Mth.sin(time * 0.2F) * 0.16F;
                head.xRot += 0.1F;
            }
            case PHONE -> { // из кармашка, к глазам, щёлк, глянула, что вышло
                float up = ease((time - 8) / 10), look = ease((time - 42) / 7);
                rightArm.xRot = Mth.lerp(up, -0.15F, Mth.lerp(look, -1.6F, -1.05F));
                rightArm.yRot = Mth.lerp(up, 0, -0.35F);
                rightArm.zRot = Mth.lerp(up, 0.12F, 0);
                leftArm.xRot = up * Mth.lerp(look, -1.6F, -0.95F) + (time > 31 && time < 36 ? 0.12F : 0);
                leftArm.yRot = up * 0.45F;
                leftArm.zRot = 0;
                head.xRot = Mth.lerp(look, head.xRot, 0.35F);
                head.zRot = up * (1 - look) * 0.14F;
            }
            case PEEK -> { // ку-ку: личико за ладошками
                rightArm.xRot = leftArm.xRot = -2.15F;
                rightArm.yRot = -0.42F;
                leftArm.yRot = 0.42F;
                rightArm.zRot = leftArm.zRot = 0;
                head.xRot = 0.2F;
                head.zRot = 0;
            }
            case NONE -> { }
        }
        if (nanny.isVehicle()) { // левая рука всегда держит рулетик, дела делает правая
            leftArm.xRot = -0.95F;
            leftArm.yRot = 0.42F;
            leftArm.zRot = 0;
            twinLeft.visible = false;
            if (action == NannyEntity.Action.RATTLE || action == NannyEntity.Action.TIE) {
                rightArm.xRot -= 0.25F;
                rightArm.yRot -= 0.35F;
                head.yRot = 0.3F;
                head.xRot = 0.35F;
            }
        }
        if (action.ordinal() >= NannyEntity.Action.DRAW.ordinal()) {
            blend(nanny, age, action == NannyEntity.Action.SLASH || fights ? 1.4F : 0.75F);
            return;
        }
        Mood mood = nanny.getMood();
        if (mood == Mood.HAPPY) {
            head.zRot += Mth.sin(age * 0.45F) * 0.07F;
        } else if (action != NannyEntity.Action.NONE) {
            // руки заняты делом, настроение видно по лицу
        } else if (mood == Mood.SURPRISED) {
            // ладошка у рта, вторая прижата к груди
            rightArm.xRot = -1.78F + Mth.sin(age * 0.2F) * 0.03F;
            rightArm.yRot = -0.68F;
            rightArm.zRot = 0;
            leftArm.xRot = -1.2F;
            leftArm.yRot = 0.8F;
            head.xRot -= 0.08F;
        } else if (mood == Mood.OFFENDED) {
            rightArm.xRot = leftArm.xRot = -0.95F;
            rightArm.yRot = -0.75F;
            leftArm.yRot = 0.75F;
            head.xRot += 0.15F;
        } else if (mood == Mood.SMIRK) {
            head.zRot = 0.13F;
        } else if (mood == Mood.SLEEPY) {
            head.xRot = 0.35F + Mth.sin(age * 0.05F) * 0.08F;
        }
        blend(nanny, age, 0.28F);
    }
}
