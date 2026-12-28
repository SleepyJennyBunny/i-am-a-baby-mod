package com.iamababymod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.iamababymod.MyMod;
import com.iamababymod.block.DollhouseBlock.Deco;
import com.iamababymod.diaper.DreamToy;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Сонные игрушки: одна картинка на полочку, на домик и на сообщение о находке. */
public final class ToyArt {
    static final int SIZE = 22;
    private static final ResourceLocation SHEET = MyMod.id("textures/entity/dream_toys.png");

    private ToyArt() {}

    /** Низ игрушки в нуле, у висящей там же. */
    static void toy(DollArt.Sink sink, PoseStack pose, DreamToy toy) {
        float n = DreamToy.values().length;
        sink.quad(pose, SHEET, -SIZE / 2F, -SIZE, SIZE, SIZE, toy.ordinal() / n, 0, (toy.ordinal() + 1) / n, 1);
    }

    static void inHouse(DollArt.Sink sink, PoseStack pose, Deco deco, float time) {
        DreamToy toy = DreamToy.values()[deco.toy()];
        pose.pushPose();
        pose.translate(deco.x(), deco.y(), 0);
        if (toy.hangs) { // качается на ниточке
            pose.translate(0, -SIZE, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin((time + deco.toy() * 17) * 0.07F) * 5));
            pose.translate(0, SIZE, 0);
        }
        toy(sink, pose, toy);
        pose.popPose();
    }

    /** Нашлась новая игрушка. */
    public record Found(DreamToy toy) implements Toast {
        private static final long SHOWN = 5000;

        @Override
        public Visibility render(GuiGraphics g, ToastComponent toasts, long age) {
            Font font = toasts.getMinecraft().font;
            g.fill(0, 0, width(), height(), 0xFFB9557F);
            g.fill(1, 1, width() - 1, height() - 1, 0xFFFFF1F7);
            g.drawString(font, Component.translatable("gui.iamababymod.dream_toy"), 32, 7, 0xFFD9688F, false);
            g.drawString(font, toy.title(), 32, 18, 0xFF5A3A56, false);
            g.flush();
            g.pose().pushPose();
            g.pose().translate(16, 27 - Math.abs(Mth.sin(age * 0.006F)) * 3, 1);
            RenderSystem.setShaderColor(1, 1, 1, 1);
            ToyArt.toy(DollArt.SCREEN, g.pose(), toy);
            g.pose().popPose();
            return age < SHOWN ? Visibility.SHOW : Visibility.HIDE;
        }
    }
}
