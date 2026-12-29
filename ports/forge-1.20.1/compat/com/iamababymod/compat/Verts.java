package com.iamababymod.compat;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Matrix4f;

/** Вершины и модели: в 1.21 цвет — одно число, в 1.20.1 — четыре. */
public final class Verts {
    private Verts() {}

    public static BufferBuilder begin(VertexFormat.Mode mode, VertexFormat format) {
        BufferBuilder out = Tesselator.getInstance().getBuilder();
        out.begin(mode, format);
        return out;
    }

    public static Vertex at(VertexConsumer out, PoseStack.Pose pose, float x, float y, float z) {
        return at(out, pose.pose(), x, y, z);
    }

    public static Vertex at(VertexConsumer out, Matrix4f pose, float x, float y, float z) {
        return new Vertex(out.vertex(pose, x, y, z));
    }

    public record Vertex(VertexConsumer out) {
        public Vertex setColor(int argb) {
            out.color(argb >> 16 & 255, argb >> 8 & 255, argb & 255, argb >>> 24);
            return this;
        }

        public Vertex setUv(float u, float v) {
            out.uv(u, v);
            return this;
        }

        public Vertex setOverlay(int overlay) {
            out.overlayCoords(overlay);
            return this;
        }

        public Vertex setLight(int light) {
            out.uv2(light);
            return this;
        }

        public Vertex setNormal(PoseStack.Pose pose, float x, float y, float z) {
            out.normal(pose.normal(), x, y, z);
            return this;
        }

        public Vertex setNormal(float x, float y, float z) {
            out.normal(x, y, z);
            return this;
        }

        public void end() {
            out.endVertex();
        }
    }

    public static void model(Model model, PoseStack pose, VertexConsumer out, int light, int overlay, int argb) {
        model.renderToBuffer(pose, out, light, overlay, (argb >> 16 & 255) / 255F, (argb >> 8 & 255) / 255F, (argb & 255) / 255F, (argb >>> 24) / 255F);
    }

    public static void model(Model model, PoseStack pose, VertexConsumer out, int light, int overlay) {
        model(model, pose, out, light, overlay, -1);
    }

    public static void part(ModelPart part, PoseStack pose, VertexConsumer out, int light, int overlay, int argb) {
        part.render(pose, out, light, overlay, (argb >> 16 & 255) / 255F, (argb >> 8 & 255) / 255F, (argb & 255) / 255F, (argb >>> 24) / 255F);
    }

    /** Живой портрет в рамке: в 1.21 задают рамку, в 1.20.1 — точку, где стоят ноги. */
    public static void entity(net.minecraft.client.gui.GuiGraphics g, int x1, int y1, int x2, int y2, int scale, float up, float mouseX, float mouseY,
            net.minecraft.world.entity.LivingEntity who) {
        float x = (x1 + x2) / 2F, y = (y1 + y2) / 2F;
        g.enableScissor(x1, y1, x2, y2);
        net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventoryFollowsMouse(g, Math.round(x), Math.round(y + (who.getBbHeight() / 2 + up) * scale),
                scale, x - mouseX, y - mouseY, who);
        g.disableScissor();
    }
}
