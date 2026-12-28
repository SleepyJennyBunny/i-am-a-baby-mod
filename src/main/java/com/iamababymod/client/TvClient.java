package com.iamababymod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.iamababymod.MyMod;
import com.iamababymod.block.TvBlock;
import com.iamababymod.block.TvBlock.Control;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Телевизоры рядом с игроком: показывает не больше двух сразу и сам листает список, если включал этот игрок. */
public final class TvClient {
    private static final int FAR = 28, MOST = 2;
    private static final ResourceLocation WAIT = MyMod.id("textures/gui/tv_wait.png"), LOST = MyMod.id("textures/gui/tv_lost.png");

    private static class Set {
        TvBlock.Entity tv;
        TvShow show;
        int number = -1, seen, asked;
    }

    private static final Map<BlockPos, Set> SETS = new HashMap<>();
    private static int ticks;

    private TvClient() {}

    static double time(TvBlock.Entity tv, float partial) {
        return Math.max(0, tv.at() + (tv.paused >= 0 ? 0 : partial)) / 20.0;
    }

    @Nullable
    public static TvShow show(BlockPos pos) {
        Set set = SETS.get(pos);
        return set == null ? null : set.show;
    }

    /** Раз в такт на каждый телевизор поблизости. */
    public static void watch(TvBlock.Entity tv) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        Set set = SETS.get(tv.getBlockPos());
        double far = mc.player.distanceToSqr(tv.getBlockPos().getCenter());
        boolean wanted = !tv.video.isEmpty() && far < FAR * FAR
                && SETS.values().stream().filter(s -> s.tv != tv && s.show != null && s.tv.getBlockPos().getCenter().distanceToSqr(mc.player.position()) < far).count() < MOST;
        if (!wanted) {
            if (set != null) {
                close(set);
                SETS.remove(tv.getBlockPos());
            }
            return;
        }
        if (set == null) {
            SETS.put(tv.getBlockPos().immutable(), set = new Set());
        }
        set.tv = tv;
        set.seen = ticks;
        double time = time(tv, 0);
        if (set.show == null || set.number != tv.show || !set.show.video.equals(tv.video)) {
            close(set);
            set.number = tv.show;
            set.asked = 0;
            set.show = new TvShow(tv.video, time);
        }
        set.show.hear(tv, time);
        if (set.show.failed()) {
            TvLibrary.INFO.put(tv.video, new TvLibrary.Info(0, 0, true));
        }
        boolean over = set.show.over(time) || set.show.failed() && time > 4;
        if (over && tv.paused < 0 && mc.player.getUUID().equals(tv.by) && set.asked++ % 40 == 0) {
            PacketDistributor.sendToServer(new Control(tv.getBlockPos(), Control.NEXT, TvLibrary.after(tv.video), tv.show));
        }
    }

    private static void close(Set set) {
        if (set.show != null) {
            set.show.close();
            set.show = null;
        }
    }

    /** Телевизор сломали, выгрузили или игрок вышел из мира. */
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.isPaused()) {
            return;
        }
        ticks++;
        for (Iterator<Set> it = SETS.values().iterator(); it.hasNext(); ) {
            Set set = it.next();
            if (mc.level == null || set.tv.isRemoved() || set.tv.getLevel() != mc.level || ticks - set.seen > 5) {
                close(set);
                it.remove();
            }
        }
    }

    /** Няня зовёт или игрок нажал Shift + ПКМ: первый мультик по списку. */
    public static void start(BlockPos pos, boolean nanny) {
        if (nanny && !TvLibrary.nanny()) {
            return;
        }
        String first = TvLibrary.mode() == TvLibrary.Mode.SHUFFLE ? TvLibrary.after("") : TvLibrary.step("", 1);
        if (!first.isEmpty()) {
            PacketDistributor.sendToServer(new Control(pos, Control.PLAY, first, 0));
        }
    }

    public static class Renderer implements BlockEntityRenderer<TvBlock.Entity> {
        /** Экран в пикселях модели: середина, низ, ширина, высота, перед какой плоскостью. */
        private static final float CX = 8, BOTTOM = 5.2F, WIDE = 44, HIGH = 24.75F, FRONT = 6.35F;

        public Renderer(BlockEntityRendererProvider.Context context) {}

        @Override
        public void render(TvBlock.Entity tv, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            if (tv.video.isEmpty() || !(tv.getBlockState().getBlock() instanceof TvBlock)) {
                return;
            }
            TvShow show = TvClient.show(tv.getBlockPos());
            if (show == null) {
                return;
            }
            show.show(time(tv, Minecraft.getInstance().isPaused() ? 0 : partial));
            ResourceLocation picture = show.texture();
            float aspect = picture == null ? 16 / 9F : show.aspect();
            pose.pushPose();
            pose.translate(0.5, 0, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(180 - tv.getBlockState().getValue(TvBlock.FACING).toYRot()));
            pose.translate(-0.5, 0, -0.5);
            pose.scale(1 / 16F, 1 / 16F, 1 / 16F);
            float w = Math.min(WIDE, HIGH * aspect), h = Math.min(HIGH, WIDE / aspect), middle = BOTTOM + HIGH / 2;
            // Вид text: без теней и всегда яркий, как и положено экрану
            VertexConsumer out = buffers.getBuffer(RenderType.text(picture != null ? picture : show.failed() ? LOST : WAIT));
            PoseStack.Pose last = pose.last();
            float[][] corners = {{CX + w / 2, middle + h / 2, 0, 0}, {CX + w / 2, middle - h / 2, 0, 1}, {CX - w / 2, middle - h / 2, 1, 1}, {CX - w / 2, middle + h / 2, 1, 0}};
            for (float[] c : corners) {
                out.addVertex(last, c[0], c[1], FRONT).setColor(0xFFFFFFFF).setUv(c[2], c[3]).setLight(LightTexture.FULL_BRIGHT);
            }
            pose.popPose();
        }

        @Override
        public AABB getRenderBoundingBox(TvBlock.Entity tv) {
            return new AABB(tv.getBlockPos()).inflate(1.5, 1, 1.5).expandTowards(0, 1, 0);
        }

        @Override
        public int getViewDistance() {
            return 48;
        }
    }
}
