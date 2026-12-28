package com.iamababymod.client;

import java.util.Arrays;
import com.mojang.blaze3d.vertex.PoseStack;
import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperArt;
import com.iamababymod.diaper.DiaperData;
import com.iamababymod.diaper.DiaperDesign;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Подгузник поверх скина: чуть больше тела (0,35), но меньше штанов-брони (0,5). */
public class DiaperLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public static final ModelLayerLocation MODEL = new ModelLayerLocation(MyMod.id("diaper"), "main");
    /** Ночной фасон пухлее обычного. */
    public static final ModelLayerLocation PUFFY = new ModelLayerLocation(MyMod.id("diaper"), "night");
    private static final ResourceLocation BASE = texture("base");
    private static final ResourceLocation PANEL = texture("panel");
    private static final ResourceLocation PANEL_PANTS = texture("panel_pants");
    /** Полоска из трёх кусочков, снизу вверх: нижний меняет цвет первым. */
    private static final ResourceLocation[] STRIPE = {texture("stripe_0"), texture("stripe_1"), texture("stripe_2")};
    private static final ResourceLocation DAMP = texture("damp");
    private static final ResourceLocation[] PATTERNS = Arrays.stream(DiaperDesign.Pattern.values())
            .map(p -> texture(p.getSerializedName())).toArray(ResourceLocation[]::new);

    private final HumanoidModel<AbstractClientPlayer> thin;
    private final HumanoidModel<AbstractClientPlayer> puffy;
    private final HeroExtras extras;

    public DiaperLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
        super(parent);
        thin = new HumanoidModel<>(models.bakeLayer(MODEL));
        puffy = new HumanoidModel<>(models.bakeLayer(PUFFY));
        extras = new HeroExtras(models);
    }

    public static LayerDefinition createLayer(float size) {
        return LayerDefinition.create(HumanoidModel.createMesh(new CubeDeformation(size), 0), 64, 32);
    }

    public static void registerExtras(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(HeroExtras.MODEL, HeroExtras::createLayer);
    }

    private static ResourceLocation texture(String name) {
        return MyMod.id("textures/entity/diaper/" + name + ".png");
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing,
            float limbSwingAmount, float partialTick, float age, float headYaw, float headPitch) {
        DiaperData d = player.getData(MyMod.DIAPER_DATA);
        if (!d.worn || player.isInvisible()) {
            return;
        }
        DiaperDesign.Pattern look = DiaperDesign.pattern(d.color, d.hero);
        HumanoidModel<AbstractClientPlayer> model = look.cut.equals("night") ? puffy : thin;
        getParentModel().copyPropertiesTo(model);
        DiaperPhysics.puff(model, player, model == puffy, partialTick);
        model.setAllVisible(false);
        model.body.visible = true;
        model.leftLeg.visible = true;
        model.rightLeg.visible = true;
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0);
        boolean rare = DiaperArt.rare(d.art);
        int color = rare ? -1 : DiaperDesign.tint(d.color, d.hero);
        draw(model, pose, buffers, light, overlay, BASE, color);
        draw(model, pose, buffers, light, overlay, look.cut.equals("pants") ? PANEL_PANTS : PANEL, -1);
        if (d.art.isEmpty()) {
            draw(model, pose, buffers, light, overlay, PATTERNS[look.ordinal()], look.isHero() ? -1 : color);
        } else {
            draw(model, pose, buffers, light, overlay, rare ? texture(d.art) : DrawingArt.worn(d.art), -1);
        }
        float tone = DiaperPhysics.tone(player);
        if (tone > 0.05F) { // ткань снизу чуть тускнеет
            int alpha = (int) (255 * Math.min(1, 0.25F + tone * 0.2F));
            model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(DAMP)), light, overlay, alpha << 24 | 0xFFFFFF);
        }
        for (int i = 0; i < STRIPE.length; i++) {
            draw(model, pose, buffers, light, overlay, STRIPE[i], DiaperPhysics.stripe(tone + 0.5F * (1 - i) * Math.min(1, tone)));
        }
        if (look.isHero()) {
            extras.render(pose, buffers, light, overlay, model, look);
        }
    }

    private static void draw(HumanoidModel<AbstractClientPlayer> model, PoseStack pose, MultiBufferSource buffers, int light, int overlay, ResourceLocation texture, int color) {
        model.renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, overlay, color);
    }
}
