package com.iamababymod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.iamababymod.MyMod;
import com.iamababymod.block.JumperBlock;
import com.iamababymod.block.Look;
import com.iamababymod.block.NurseryBlock;
import com.iamababymod.block.RockerBlock;
import com.iamababymod.entity.SeatEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.network.PacketDistributor;

/** Сиденье прыгунков на пружинках, вертушки и тарелка на столике. Ещё подсказка «пробел в такт». */
public class NurseryRenderer implements BlockEntityRenderer<NurseryBlock.Entity> {
    private static boolean pressed;

    public NurseryRenderer(BlockEntityRendererProvider.Context context) {}

    private static ModelResourceLocation model(String part, Look look) {
        return ModelResourceLocation.standalone(MyMod.id("block/jumper_" + part + "_" + look.getSerializedName()));
    }

    public static void registerModels(ModelEvent.RegisterAdditional event) {
        for (Look look : Look.values()) {
            for (String part : new String[] {"seat", "spring", "toy"}) {
                event.register(model(part, look));
            }
            event.register(swing(look));
            event.register(carousel("ring", look));
            event.register(carousel("roof", look));
        }
        for (String animal : ANIMALS) {
            event.register(animal(animal));
        }
    }

    /** Кто едет по кругу; фигурки в tools/gen_data.py. */
    private static final String[] ANIMALS = {"bunny", "whale", "unicorn", "dino"};

    private static ModelResourceLocation carousel(String part, Look look) {
        return ModelResourceLocation.standalone(MyMod.id("block/carousel_" + part + "_" + look.getSerializedName()));
    }

    private static ModelResourceLocation animal(String name) {
        return ModelResourceLocation.standalone(MyMod.id("block/carousel_" + name));
    }

    private static void carousel(NurseryBlock.Entity block, Look look, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float angle = Mth.lerp(partial, block.angleOld, block.angle);
        pose.mulPose(Axis.YP.rotationDegrees(-angle));
        pose.pushPose();
        pose.translate(-0.5, 0, -0.5);
        draw(carousel("ring", look), pose, buffers, light, overlay);
        pose.translate(0, 2, 0);
        draw(carousel("roof", look), pose, buffers, light, overlay);
        pose.popPose();
        for (int i = 0; i < ANIMALS.length; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-i * 90));
            pose.translate(0, com.iamababymod.entity.CarouselSeat.bob(angle, block.rate, i), com.iamababymod.entity.CarouselSeat.RADIUS);
            pose.mulPose(Axis.YP.rotationDegrees(90));
            pose.translate(-0.5, 0, -0.5);
            draw(animal(ANIMALS[i]), pose, buffers, light, overlay);
            pose.popPose();
        }
    }

    private static ModelResourceLocation swing(Look look) {
        return ModelResourceLocation.standalone(MyMod.id("block/swing_seat_" + look.getSerializedName()));
    }

    static void draw(ModelResourceLocation model, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()), null,
                mc.getModelManager().getModel(model), 1, 1, 1, light, overlay, ModelData.EMPTY, RenderType.cutout());
    }

    @Override
    public void render(NurseryBlock.Entity block, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = block.getBlockState();
        if (!(state.getBlock() instanceof NurseryBlock) && !(state.getBlock() instanceof RockerBlock)) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        if (state.getBlock() instanceof com.iamababymod.block.CarouselBlock) {
            carousel(block, state.getValue(Look.PROPERTY), partial, pose, buffers, light, overlay);
            pose.popPose();
            return;
        }
        pose.mulPose(Axis.YP.rotationDegrees(180 - state.getValue(NurseryBlock.FACING).toYRot()));
        if (state.getBlock() instanceof RockerBlock rocker) {
            RockerRenderer.render(block, rocker.kind(), partial, pose, buffers, light, overlay);
        } else if (state.getBlock() instanceof JumperBlock) {
            jumper(block, state.getValue(Look.PROPERTY), partial, pose, buffers, light, overlay);
        } else if (state.getBlock() instanceof com.iamababymod.block.SwingBlock) {
            float angle = Mth.lerp(partial, block.heightOld, block.height);
            pose.translate(0, SeatEntity.BAR, 0);
            pose.mulPose(Axis.XP.rotation(angle));
            pose.translate(-0.5, -SeatEntity.BAR, -0.5);
            draw(swing(state.getValue(Look.PROPERTY)), pose, buffers, light, overlay);
        } else if (!block.tray.isEmpty()) {
            float size = 0.36F * (1 - block.bites * 0.13F); // откусили — стало меньше
            pose.translate(0, 1.11, -0.59);
            pose.mulPose(Axis.XP.rotationDegrees(90));
            pose.mulPose(Axis.ZP.rotationDegrees(180));
            pose.scale(size, size, size);
            Minecraft.getInstance().getItemRenderer().renderStatic(block.tray, ItemDisplayContext.FIXED, light, overlay, pose, buffers, block.getLevel(), 0);
        }
        pose.popPose();
    }

    private static void jumper(NurseryBlock.Entity block, Look look, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float height = Mth.lerp(partial, block.heightOld, block.height), time = (block.getLevel() == null ? 0 : block.getLevel().getGameTime() % 24000) + partial;
        pose.pushPose();
        pose.translate(-0.5, height, -0.5);
        draw(model("seat", look), pose, buffers, light, overlay);
        pose.popPose();
        float ring = 12 / 16F + height, top = 29 / 16F;
        for (int i = 0; i < 4; i++) {
            int sx = i % 2 * 2 - 1, sz = i / 2 * 2 - 1;
            pose.pushPose(); // пружинка от стойки к сиденью: сжимается и растягивается
            pose.translate(sx * 0.46, ring, sz * 0.46);
            pose.scale(1, Math.max(0.05F, top - ring), 1);
            draw(model("spring", look), pose, buffers, light, overlay);
            pose.popPose();
            pose.pushPose(); // вертушка на стойке
            pose.translate(sx * 0.5, 31.5 / 16, sz * 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(time * 1.2F * sx + Mth.lerp(partial, block.spinOld, block.spin) * sx));
            draw(model("toy", look), pose, buffers, light, overlay);
            pose.popPose();
        }
    }

    @Override
    public AABB getRenderBoundingBox(NurseryBlock.Entity block) {
        return new AABB(block.getBlockPos()).inflate(block.getBlockState().getBlock() instanceof com.iamababymod.block.CarouselBlock ? 2 : 0.75).expandTowards(0, 1.5, 0);
    }

    // ---- Пробел в такт ----

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        boolean down = mc.options.keyJump.isDown() && mc.screen == null;
        if (down && !pressed && mc.player != null && (mc.player.getVehicle() instanceof com.iamababymod.entity.StrollerEntity || mc.player.getVehicle() instanceof com.iamababymod.entity.CarouselSeat || mc.player.getVehicle() instanceof SeatEntity seat && (seat.bouncy() || seat.rocking()))) {
            PacketDistributor.sendToServer(new SeatEntity.Hop(true));
        }
        pressed = down;
    }

    /** За столиком любой щелчок — «ам»: целиться в тарелку не надо. */
    public static void onUse(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        boolean pram = mc.player != null && mc.player.getVehicle() instanceof com.iamababymod.entity.StrollerEntity;
        if (pram && ((com.iamababymod.entity.StrollerEntity) mc.player.getVehicle()).state() == com.iamababymod.entity.StrollerEntity.State.RIDE && mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit && hit.getEntity() instanceof com.iamababymod.entity.NannyEntity) {
            return; // с няней можно поболтать прямо из коляски
        }
        if (event.isUseItem() && mc.player != null && (pram || mc.player.getVehicle() instanceof com.iamababymod.entity.CarouselSeat || mc.player.getVehicle() instanceof SeatEntity seat && !seat.bouncy())
                && !((pram || mc.player.getVehicle() instanceof SeatEntity rocker && rocker.rocking()) && mc.player.getMainHandItem().getUseDuration(mc.player) > 0)) { // в качалке можно и печеньку съесть
            event.setCanceled(true);
            event.setSwingHand(event.getHand() == InteractionHand.MAIN_HAND);
            if (event.getHand() == InteractionHand.MAIN_HAND) {
                PacketDistributor.sendToServer(new SeatEntity.Hop(false));
            }
        }
    }

    private static boolean tilted;

    /** Спрятавшихся не видно вовсе, а на качелях человечек наклоняется вместе с верёвочками. */
    public static void onPlayer(net.neoforged.neoforge.client.event.RenderPlayerEvent.Pre event) {
        var player = event.getEntity();
        if (RockerRenderer.inLevel && player.getVehicle() instanceof com.iamababymod.entity.HideEntity) {
            event.setCanceled(true);
            return;
        }
        tilted = RockerRenderer.inLevel && player.getVehicle() instanceof SeatEntity seat && seat.swinging();
        if (tilted) {
            SeatEntity seat = (SeatEntity) player.getVehicle();
            var at = player.getPosition(event.getPartialTick());
            float angle = seat.level().getBlockEntity(seat.home()) instanceof NurseryBlock.Entity block ? Mth.lerp(event.getPartialTick(), block.heightOld, block.height) : 0;
            PoseStack pose = event.getPoseStack();
            pose.pushPose();
            pose.translate(seat.getX() - at.x, seat.getY() + SeatEntity.BAR - at.y, seat.getZ() - at.z);
            pose.mulPose(Axis.YP.rotationDegrees(180 - seat.getYRot()));
            pose.mulPose(Axis.XP.rotation(angle));
            pose.mulPose(Axis.YP.rotationDegrees(seat.getYRot() - 180));
            pose.translate(0, -SeatEntity.ROPE - 0.6, 0);
        }
    }

    public static void onPlayerDone(net.neoforged.neoforge.client.event.RenderPlayerEvent.Post event) {
        if (tilted) {
            tilted = false;
            event.getPoseStack().popPose();
        }
    }

    /** Кнопка-подсказка: розовеет, когда пора жать. */
    public static void onGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || !(mc.player.getVehicle() instanceof SeatEntity seat)) {
            return;
        }
        if (seat.rocking()) {
            RockerRenderer.hint(event, seat);
        }
        if (!seat.bouncy()) {
            return;
        }
        var g = event.getGuiGraphics();
        int x = g.guiWidth() / 2, y = g.guiHeight() - 92;
        boolean now = seat.ready();
        int color = now ? 0xFFFF8FB5 : 0xFFFFFFFF, grow = now ? 2 : 0;
        Component key = mc.options.keyJump.getTranslatedKeyMessage();
        int w = mc.font.width(key) / 2 + 8;
        g.fill(x - w - grow, y - 4 - grow, x + w + grow, y + 12 + grow, now ? 0xFFFFFFFF : 0x80FFFFFF);
        g.fill(x - w + 1 - grow, y - 3 - grow, x + w - 1 + grow, y + 11 + grow, now ? 0xFFFF8FB5 : 0x90503A5A);
        g.drawCenteredString(mc.font, key, x, y, 0xFFFFFF);
        if (seat.combo() > 0) {
            g.drawCenteredString(mc.font, Component.translatable(seat.swinging() ? "message.iamababymod.swing_combo" : "message.iamababymod.jumper_combo", seat.combo()), x, y - 18, color);
        }
    }
}
