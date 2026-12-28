package com.iamababymod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.iamababymod.MyMod;
import com.iamababymod.entity.NannyEntity;
import net.minecraft.client.model.BookModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Настоящая книжка в руках няни: раскрывается, и страницы переворачиваются. Сказка голубая, альбом розовый. */
class NannyBookLayer extends RenderLayer<NannyEntity, NannyModel> {
    private static final ResourceLocation STORY = MyMod.id("textures/entity/nanny_book.png"), ALBUM = MyMod.id("textures/entity/nanny_album.png");
    static final float OPENING = 16, FLIP = 15;
    private final BookModel book;

    NannyBookLayer(RenderLayerParent<NannyEntity, NannyModel> parent, EntityModelSet models) {
        super(parent);
        book = new BookModel(models.bakeLayer(ModelLayers.BOOK));
    }

    static boolean holds(NannyEntity nanny) {
        return nanny.getAction() == NannyEntity.Action.READ || nanny.getAction() == NannyEntity.Action.LEAF;
    }

    /** Насколько перевёрнута страница, 0..1. Сама листает неспешно, а в альбоме ещё и вместе с игроком. */
    static float page(NannyEntity nanny, float age) {
        float since = age - nanny.turnedAt;
        if (since >= 0 && since < FLIP) {
            return since / FLIP;
        }
        float time = nanny.actionTime(age);
        float cycle = time % 110 - 60;
        return time > OPENING && cycle >= 0 && cycle < FLIP ? cycle / FLIP : 0;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, NannyEntity nanny, float limbSwing, float limbSwingAmount,
            float partial, float age, float headYaw, float headPitch) {
        if (!holds(nanny) || nanny.isInvisible()) {
            return;
        }
        float open = Mth.clamp(nanny.actionTime(age) / OPENING, 0, 1), page = page(nanny, age);
        open = open * open * (3 - 2 * open);
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        pose.translate(0, Mth.lerp(open, 10, 6.2F) / 16, Mth.lerp(open, -5, -9.5F) / 16);
        pose.mulPose(Axis.XP.rotationDegrees(48));
        pose.mulPose(Axis.YP.rotationDegrees(-90));
        pose.scale(0.95F, 0.95F, 0.95F);
        book.setupAnim(0, page, 1, open * 1.15F);
        book.renderToBuffer(pose, buffers.getBuffer(book.renderType(nanny.getAction() == NannyEntity.Action.LEAF ? ALBUM : STORY)), light, OverlayTexture.NO_OVERLAY, -1);
        pose.popPose();
    }
}
