package com.iamababymod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.iamababymod.MyMod;
import com.iamababymod.block.NurseryBlock;
import com.iamababymod.block.RockerBlock;
import com.iamababymod.entity.SeatEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.common.util.TriState;

/** Качающееся сиденье, зверята под капюшоном, огоньки на панельке и поза того, кто лёг. */
public final class RockerRenderer {
    /** Наклон сиденья; такой же у деталей модели (lean в tools/gen_data.py). */
    private static final float LEAN = 22.5F;
    /** Откуда свисают зверята, в пикселях неоткинутой модели (SPOTS в tools/gen_data.py). */
    private static final float[][] SPOTS = {{4.4F, 25.2F, 14.4F}, {11.6F, 25.2F, 14.4F}};
    static boolean inLevel, lying;

    private RockerRenderer() {}

    private static ModelResourceLocation model(String name) {
        return ModelResourceLocation.standalone(MyMod.id("block/rocker_" + name));
    }

    public static void registerModels(ModelEvent.RegisterAdditional event) {
        for (RockerBlock.Kind kind : RockerBlock.Kind.values()) {
            for (String part : new String[] {"seat", "belt", "toy1", "toy2"}) {
                event.register(model(kind.key() + "_" + part));
            }
        }
        event.register(model("lamp"));
        event.register(model("note"));
    }

    /** Качнуть вокруг ножки. Начало координат — середина блока у пола, перед смотрит на -z. */
    private static void rock(PoseStack pose, float angle) {
        pose.translate(0, RockerBlock.PIVOT, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(angle));
        pose.translate(0, -RockerBlock.PIVOT, 0);
    }

    /** Точка откинутого сиденья: из пикселей модели в блоки от середины. */
    private static Vec3 leaned(float x, float y, float z) {
        float c = Mth.cos(LEAN * Mth.DEG_TO_RAD), s = Mth.sin(LEAN * Mth.DEG_TO_RAD), dy = y - 16, dz = z - 8;
        return new Vec3((x - 8) / 16, (16 + dy * c + dz * s) / 16, (dz * c - dy * s) / 16);
    }

    static void render(NurseryBlock.Entity block, RockerBlock.Kind kind, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float angle = Mth.lerp(partial, block.angleOld, block.angle), time = (block.getLevel() == null ? 0 : block.getLevel().getGameTime() % 24000) + partial;
        String key = kind.key() + "_";
        Minecraft mc = Minecraft.getInstance();
        boolean mine = mc.options.getCameraType().isFirstPerson() && mc.player != null && mc.player.getVehicle() instanceof SeatEntity seat && seat.home().equals(block.getBlockPos());
        pose.pushPose();
        rock(pose, angle);
        pose.pushPose();
        pose.translate(-0.5, 0, -0.5);
        NurseryRenderer.draw(model(key + "seat"), pose, buffers, light, overlay);
        if (block.lying && !mine) { // ремешки поверх кофты
            pose.translate(0, 0.235, -0.1);
        }
        NurseryRenderer.draw(model(key + "belt"), pose, buffers, light, overlay);
        pose.popPose();
        for (int i = 0; i < 2; i++) {
            Vec3 at = leaned(SPOTS[i][0], SPOTS[i][1], SPOTS[i][2]);
            float lag = Mth.lerp(partial, block.angle, block.angleOld); // чуть запаздывают
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(Axis.ZP.rotationDegrees(-angle - lag * 1.4F + Mth.sin(time * 0.06F + i * 2) * 2));
            pose.mulPose(Axis.XP.rotationDegrees(Mth.sin(time * 0.09F + i) * (2 + block.power)));
            pose.mulPose(Axis.YP.rotationDegrees(Mth.sin(time * 0.04F + i * 3) * 18));
            if (mine) { // тому, кто лежит, зверята смотрят в глаза и не загораживают мир
                pose.mulPose(Axis.YP.rotationDegrees(180));
                pose.scale(0.6F, 0.6F, 0.6F);
            }
            NurseryRenderer.draw(model(key + "toy" + (i + 1)), pose, buffers, light, overlay);
            pose.popPose();
        }
        pose.popPose();
        for (int i = 0; i < block.speed; i++) { // огоньки: сколько горит, такая и скорость
            lamp("lamp", 1.5F - i * 1.05F, 3.1F, 0, pose, buffers, overlay);
        }
        if (block.tune > 0) {
            lamp("note", -1.5F, 3.1F + Mth.sin(time * 0.3F) * 0.25F, time * 4, pose, buffers, overlay);
        }
    }

    private static void lamp(String name, float x, float y, float turn, PoseStack pose, MultiBufferSource buffers, int overlay) {
        pose.pushPose();
        pose.translate(x / 16, y / 16, -13.55F / 16);
        pose.mulPose(Axis.ZP.rotationDegrees(turn));
        NurseryRenderer.draw(model(name), pose, buffers, LightTexture.FULL_BRIGHT, overlay);
        pose.popPose();
    }

    // ---- Поза лежащего ----

    public static void onStage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) {
            inLevel = true;
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
            inLevel = false; // в окошке инвентаря человечек стоит как обычно
        }
    }

    public static void onPlayer(RenderPlayerEvent.Pre event) {
        Entity player = event.getEntity();
        lying = inLevel && player.getVehicle() instanceof SeatEntity seat && seat.rocking();
        if (!lying || !(player.level().getBlockEntity(((SeatEntity) player.getVehicle()).home()) instanceof NurseryBlock.Entity block)) {
            lying = false;
            return;
        }
        SeatEntity seat = (SeatEntity) player.getVehicle();
        float partial = event.getPartialTick();
        PoseStack pose = event.getPoseStack();
        Vec3 home = Vec3.atBottomCenterOf(seat.home()), at = player.getPosition(partial), feet = leaned(8, 18.6F, -6.6F);
        pose.pushPose();
        pose.translate(home.x - at.x, home.y - at.y, home.z - at.z);
        pose.mulPose(Axis.YP.rotationDegrees(180 - seat.getYRot()));
        rock(pose, Mth.lerp(partial, block.angleOld, block.angle));
        pose.translate(feet.x, feet.y, feet.z);
        pose.mulPose(Axis.XP.rotationDegrees(90 - LEAN));
        pose.mulPose(Axis.YP.rotationDegrees(seat.getYRot() - 180));
    }

    public static void onPlayerDone(RenderPlayerEvent.Post event) {
        if (lying) {
            event.getPoseStack().popPose();
            lying = false;
        }
    }

    public static void onNameTag(RenderNameTagEvent event) {
        if (lying) {
            event.setCanRender(TriState.FALSE); // иначе табличка ложится вместе с игроком
        }
    }

    private static int shown, until;

    /** Подсказка: какие кнопки что делают. Видна первые секунды и после каждого нажатия. */
    static void hint(RenderGuiEvent.Post event, SeatEntity seat) {
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.level.getBlockEntity(seat.home()) instanceof NurseryBlock.Entity block)) {
            return;
        }
        int now = block.speed * 10 + block.tune;
        if (now != shown || seat.tickCount < 5) {
            shown = now;
            until = seat.tickCount + (seat.tickCount < 5 ? 160 : 60);
        }
        if (seat.tickCount > until) {
            return;
        }
        var g = event.getGuiGraphics();
        int x = g.guiWidth() / 2, y = g.guiHeight() - 92;
        String dots = "●".repeat(block.speed) + "○".repeat(RockerBlock.SPEEDS - block.speed);
        Component speed = Component.translatable("message.iamababymod.rocker_hint_speed", mc.options.keyUse.getTranslatedKeyMessage(), dots);
        Component tune = Component.translatable("message.iamababymod.rocker_hint_tune", mc.options.keyJump.getTranslatedKeyMessage(), Component.translatable("message.iamababymod.rocker_tune." + block.tune));
        int w = Math.max(mc.font.width(speed), mc.font.width(tune)) / 2 + 7;
        g.fill(x - w, y - 17, x + w, y + 11, 0x80FFFFFF);
        g.fill(x - w + 1, y - 16, x + w - 1, y + 10, 0x90503A5A);
        g.drawCenteredString(mc.font, speed, x, y - 13, 0xFFFFFF);
        g.drawCenteredString(mc.font, tune, x, y - 1, 0xFFC8DC);
    }
}
