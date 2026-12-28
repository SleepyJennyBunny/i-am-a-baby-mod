package com.iamababymod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperDesign;
import java.util.Arrays;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Бодик, сарафан, комбинезон, шапка, колготки и балетная пачка на игроке. */
public class OutfitLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ModelLayerLocation SUIT = new ModelLayerLocation(MyMod.id("bodysuit"), "main");
    public static final ModelLayerLocation TUTU = new ModelLayerLocation(MyMod.id("tutu"), "main");
    public static final ModelLayerLocation TIGHTS = new ModelLayerLocation(MyMod.id("tights"), "main");
    private static final ResourceLocation BASE = texture("bodysuit/base"), PANEL = texture("bodysuit/panel"), TULLE = texture("tutu");
    private static final ResourceLocation[] PATTERNS = Arrays.stream(DiaperDesign.Pattern.values())
            .map(p -> texture("bodysuit/" + p.getSerializedName())).toArray(ResourceLocation[]::new);
    private static final ResourceLocation TIGHTS_BASE = texture("tights/base"), TIGHTS_PANEL = texture("tights/panel");
    private static final ResourceLocation[] TIGHTS_PATTERNS = Arrays.stream(DiaperDesign.Pattern.values())
            .map(p -> texture("tights/" + p.getSerializedName())).toArray(ResourceLocation[]::new);

    public static final ModelLayerLocation SUNDRESS = new ModelLayerLocation(MyMod.id("sundress"), "main");
    public static final ModelLayerLocation OVERALLS = new ModelLayerLocation(MyMod.id("overalls"), "main");
    public static final ModelLayerLocation HAT = new ModelLayerLocation(MyMod.id("warm_hat"), "main");
    private static final Cloth SUNDRESS_LOOK = new Cloth("sundress"), OVERALLS_LOOK = new Cloth("overalls"), HAT_LOOK = new Cloth("warm_hat"), BOOTS_LOOK = new Cloth("rubber_boots");
    public static final ModelLayerLocation BOOTS = new ModelLayerLocation(MyMod.id("rubber_boots"), "main");

    /** Три слоя вещи: ткань в цвет, белая отделка и рисунок. */
    private record Cloth(ResourceLocation base, ResourceLocation panel, ResourceLocation[] patterns) {
        Cloth(String name) {
            this(texture(name + "/base"), texture(name + "/panel"),
                    Arrays.stream(DiaperDesign.Pattern.values()).map(p -> texture(name + "/" + p.getSerializedName())).toArray(ResourceLocation[]::new));
        }
    }

    private final HumanoidModel<AbstractClientPlayer> overalls;
    private final ModelPart sundress, hat, leftBoot, rightBoot;
    private final HumanoidModel<AbstractClientPlayer> suit;
    private final HumanoidModel<AbstractClientPlayer> tights;
    private final ModelPart tutu;

    public OutfitLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
        super(parent);
        suit = new HumanoidModel<>(models.bakeLayer(SUIT));
        tights = new HumanoidModel<>(models.bakeLayer(TIGHTS));
        tutu = models.bakeLayer(TUTU).getChild("body");
        overalls = new HumanoidModel<>(models.bakeLayer(OVERALLS));
        sundress = models.bakeLayer(SUNDRESS).getChild("body");
        hat = models.bakeLayer(HAT).getChild("head");
        leftBoot = models.bakeLayer(BOOTS).getChild("left_leg");
        rightBoot = models.bakeLayer(BOOTS).getChild("right_leg");
    }

    public static LayerDefinition createOveralls() {
        return LayerDefinition.create(HumanoidModel.createMesh(new CubeDeformation(0.6F), 0), 64, 32);
    }

    /** Лиф и юбка из трёх расширяющихся ярусов. */
    public static LayerDefinition createSundress() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, 0, -2, 8, 10, 4, new CubeDeformation(0.62F)), PartPose.ZERO);
        body.addOrReplaceChild("skirt", CubeListBuilder.create()
                .texOffs(0, 14).addBox(-5, 9.6F, -3, 10, 3, 6, new CubeDeformation(0.15F))
                .texOffs(0, 23).addBox(-5.5F, 12.4F, -3.5F, 11, 3, 7, new CubeDeformation(0.25F))
                .texOffs(0, 33).addBox(-6, 15.2F, -4, 12, 3, 8, new CubeDeformation(0.35F)), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** Резиновые сапожки: голенище, широкий отворот, носок и толстая подошва. */
    public static LayerDefinition createBoots() {
        MeshDefinition mesh = new MeshDefinition();
        for (boolean left : new boolean[] {true, false}) {
            mesh.getRoot().addOrReplaceChild(left ? "left_leg" : "right_leg", CubeListBuilder.create().mirror(left)
                    .texOffs(0, 0).addBox(-2, 6.6F, -2, 4, 5, 4, new CubeDeformation(0.4F, 0.72F, 0.72F))
                    .texOffs(0, 10).addBox(-2, 5.4F, -2, 4, 1.4F, 4, new CubeDeformation(0.52F, 0.6F, 0.95F))
                    .texOffs(18, 0).addBox(-2, 9.6F, -3.8F, 4, 2, 2, new CubeDeformation(0.39F, 0.6F, 0.6F))
                    .texOffs(18, 10).addBox(-2, 11.6F, -3.8F, 4, 0.6F, 6, new CubeDeformation(0.5F, 0.2F, 0.75F)), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** Вязаная шапка: отворот, макушка, помпон и ушки. */
    public static LayerDefinition createHat() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, -9.5F, -4, 8, 4, 8, new CubeDeformation(0.7F))
                .texOffs(0, 13).addBox(-4, -7.3F, -4, 8, 2, 8, new CubeDeformation(0.95F))
                .texOffs(34, 0).addBox(-2, -13.4F, -2, 4, 4, 4, new CubeDeformation(-0.4F))
                .texOffs(34, 13).addBox(-5.7F, -4.6F, -1.5F, 1, 4, 3, new CubeDeformation(0.15F))
                .texOffs(34, 13).addBox(4.7F, -4.6F, -1.5F, 1, 4, 3, new CubeDeformation(0.15F)), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** Чуть свободнее самого пухлого подгузника, чтобы ткань лежала поверх него. */
    public static LayerDefinition createSuit() {
        return LayerDefinition.create(HumanoidModel.createMesh(new CubeDeformation(0.54F), 0), 64, 32);
    }

    /** Облегают ножку и прячутся под подгузник. */
    public static LayerDefinition createTights() {
        return LayerDefinition.create(HumanoidModel.createMesh(new CubeDeformation(0.29F), 0), 64, 32);
    }

    /** Пояс и три круга фатина: восемь наклонных лепестков в каждом. */
    public static LayerDefinition createTutu() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.8F, 8.2F, -2.8F, 9.6F, 1.6F, 5.6F), PartPose.ZERO);
        for (int ring = 0; ring < 3; ring++) {
            for (int i = 0; i < 8; i++) {
                float length = 6 + ring;
                body.addOrReplaceChild("petal" + ring + "_" + i, CubeListBuilder.create()
                                .texOffs(ring * 7, 12 + ring * 11).addBox(-3.2F - ring * 0.3F, 0, 1.4F, 6.4F + ring * 0.6F, 0.3F, length),
                        PartPose.offsetAndRotation(0, 9.1F + ring * 0.35F, 0, -0.16F - ring * 0.2F, (float) (i * Math.PI / 4), 0));
            }
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static ResourceLocation texture(String name) {
        return MyMod.id("textures/entity/" + name + ".png");
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing,
            float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
        if (player.isInvisible()) {
            return;
        }
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0);
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST), legs = player.getItemBySlot(EquipmentSlot.LEGS);
        ItemStack feet = com.iamababymod.diaper.TightsLogic.worn(player), head = player.getItemBySlot(EquipmentSlot.HEAD);
        if (feet.is(MyMod.TIGHTS)) {
            getParentModel().copyPropertiesTo(tights);
            tights.setAllVisible(false);
            tights.body.visible = tights.leftLeg.visible = tights.rightLeg.visible = true;
            look(tights, pose, buffers, light, overlay, feet, TIGHTS_BASE, TIGHTS_PANEL, TIGHTS_PATTERNS);
        }
        if (chest.is(MyMod.BODYSUIT)) {
            getParentModel().copyPropertiesTo(suit);
            suit.setAllVisible(true);
            suit.head.visible = suit.hat.visible = false;
            look(suit, pose, buffers, light, overlay, chest, BASE, PANEL, PATTERNS);
        }
        if (legs.is(MyMod.OVERALLS)) {
            getParentModel().copyPropertiesTo(overalls);
            overalls.setAllVisible(false);
            overalls.body.visible = overalls.leftLeg.visible = overalls.rightLeg.visible = true;
            look(overalls, pose, buffers, light, overlay, legs, OVERALLS_LOOK.base, OVERALLS_LOOK.panel, OVERALLS_LOOK.patterns);
        }
        if (player.getItemBySlot(EquipmentSlot.FEET).is(MyMod.RUBBER_BOOTS)) {
            ItemStack boots = player.getItemBySlot(EquipmentSlot.FEET);
            leftBoot.copyFrom(getParentModel().leftLeg);
            rightBoot.copyFrom(getParentModel().rightLeg);
            part(leftBoot, pose, buffers, light, overlay, boots, BOOTS_LOOK);
            part(rightBoot, pose, buffers, light, overlay, boots, BOOTS_LOOK);
        }
        if (chest.is(MyMod.SUNDRESS)) {
            sundress.copyFrom(getParentModel().body);
            part(sundress, pose, buffers, light, overlay, chest, SUNDRESS_LOOK);
        }
        if (head.is(MyMod.WARM_HAT)) {
            hat.copyFrom(getParentModel().head);
            part(hat, pose, buffers, light, overlay, head, HAT_LOOK);
        }
        if (legs.is(MyMod.TUTU)) {
            tutu.copyFrom(getParentModel().body);
            tutu.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TULLE)), light, overlay, tint(legs));
        }
    }

    private static void part(ModelPart part, PoseStack pose, MultiBufferSource buffers, int light, int overlay, ItemStack stack, Cloth cloth) {
        DiaperDesign.Pattern look = DiaperDesign.pattern(stack);
        int color = tint(stack);
        part.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(cloth.base)), light, overlay, color);
        part.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(cloth.panel)), light, overlay, -1);
        part.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(cloth.patterns[look.ordinal()])), light, overlay, look.isHero() ? -1 : color);
    }

    private static int tint(ItemStack stack) {
        return DiaperDesign.tint(DiaperDesign.colorOf(stack), DiaperDesign.heroOf(stack));
    }

    private static void look(HumanoidModel<?> model, PoseStack pose, MultiBufferSource buffers, int light, int overlay, ItemStack stack,
            ResourceLocation base, ResourceLocation panel, ResourceLocation[] patterns) {
        DiaperDesign.Pattern look = DiaperDesign.pattern(stack);
        int color = tint(stack);
        draw(model, pose, buffers, light, overlay, base, color);
        draw(model, pose, buffers, light, overlay, panel, -1);
        draw(model, pose, buffers, light, overlay, patterns[look.ordinal()], look.isHero() ? -1 : color);
    }

    private static void draw(HumanoidModel<?> model, PoseStack pose, MultiBufferSource buffers, int light, int overlay, ResourceLocation texture, int color) {
        model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, overlay, color);
    }
}
