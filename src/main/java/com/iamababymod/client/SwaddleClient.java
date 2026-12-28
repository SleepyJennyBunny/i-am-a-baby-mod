package com.iamababymod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperData;
import com.iamababymod.diaper.SwaddleLogic;
import com.iamababymod.entity.NannyEntity;
import com.iamababymod.entity.StrollerEntity;
import com.iamababymod.item.SwaddleItem.Kind;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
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
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderBlockScreenEffectEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Кокон на экране. Игрока в пелёнке рисует отдельный рисовальщик: без рук, ног, брони и предметов в руках. */
public final class SwaddleClient {
    public static final ModelLayerLocation MODEL = new ModelLayerLocation(MyMod.id("swaddle"), "main");
    private static final int SPIN = 14;
    private static final Map<PlayerSkin.Model, Wrapped> RENDERERS = new EnumMap<>(PlayerSkin.Model.class);

    private SwaddleClient() {}

    public static void register(IEventBus game) {
        game.addListener(EventPriority.HIGHEST, SwaddleClient::onRender);
        game.addListener(SwaddleClient::onMove);
        game.addListener(SwaddleClient::onHand);
        game.addListener(SwaddleClient::onKey);
        game.addListener(SwaddleClient::onMouse);
        game.addListener(SwaddleClient::onCamera);
        game.addListener(SwaddleClient::onWall);
    }

    public static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            RENDERERS.put(skin, new Wrapped(event.getContext(), skin == PlayerSkin.Model.SLIM));
        }
    }

    private static void onRender(RenderPlayerEvent.Pre event) {
        if (event.getRenderer() instanceof Wrapped || !(event.getEntity() instanceof AbstractClientPlayer player)
                || !SwaddleLogic.wrapped(player) || player.isInvisible() || player.isSpectator()) {
            return;
        }
        Wrapped renderer = RENDERERS.get(player.getSkin().model());
        if (renderer != null) {
            event.setCanceled(true);
            float partial = event.getPartialTick();
            PoseStack pose = event.getPoseStack();
            if (!SwaddleLogic.lying(player)) {
                renderer.render(player, Mth.rotLerp(partial, player.yRotO, player.getYRot()), partial, pose, event.getMultiBufferSource(), event.getPackedLight());
                return;
            }
            pose.pushPose();
            layDown(player, pose, partial);
            float[] look = {player.yHeadRot, player.yHeadRotO, player.yBodyRot, player.yBodyRotO, player.getXRot(), player.xRotO};
            player.yHeadRot = player.yHeadRotO = player.yBodyRot = player.yBodyRotO = player.xRotO = 0; // лежит ровно, личиком вверх
            player.setXRot(0);
            renderer.render(player, 0, partial, pose, event.getMultiBufferSource(), event.getPackedLight());
            player.yHeadRot = look[0];
            player.yHeadRotO = look[1];
            player.yBodyRot = look[2];
            player.yBodyRotO = look[3];
            player.setXRot(look[4]);
            player.xRotO = look[5];
            pose.popPose();
        }
    }

    /** Покачивание, пока няня баюкает: одно и то же для её рук, рулетика и камеры. */
    static float rocking(NannyEntity nanny, float partial) {
        boolean rocks = nanny.getAction() == NannyEntity.Action.ROCK || nanny.getAction() == NannyEntity.Action.HUSH;
        return rocks ? Mth.sin((nanny.level().getGameTime() % 24000 + partial) * 0.09F) * (nanny.getAction() == NannyEntity.Action.HUSH ? 0.14F : 0.26F) : 0;
    }

    /** Рулетик лёг: поперёк няниных рук, головой на локоток, или в люльку головой на подушку. */
    private static void layDown(AbstractClientPlayer player, PoseStack pose, float partial) {
        Vec3 from = player.getPosition(partial);
        if (player.getVehicle() instanceof NannyEntity nanny) {
            Vec3 to = nanny.getPosition(partial).subtract(from);
            pose.translate(to.x, to.y, to.z);
            pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partial, nanny.yBodyRotO, nanny.yBodyRot)));
            float sway = rocking(nanny, partial);
            pose.translate(sway * 0.25F, ARMS_Y + Math.abs(sway) * 0.1F, ARMS_Z);
            pose.mulPose(Axis.ZP.rotationDegrees(12 + sway * 35));
            pose.mulPose(Axis.XP.rotationDegrees(-62)); // чуть повёрнут к няне
            pose.mulPose(Axis.ZP.rotationDegrees(-90));
            pose.scale(DOLL, DOLL, DOLL);
            pose.translate(0, -0.95F, 0);
        } else if (player.getVehicle() instanceof StrollerEntity stroller) {
            Vec3 to = stroller.getPosition(partial).subtract(from);
            pose.translate(to.x, to.y, to.z);
            pose.mulPose(Axis.YP.rotationDegrees(-stroller.face()));
            pose.translate(0, CRADLE_Y, CRADLE_Z);
            pose.mulPose(Axis.XP.rotationDegrees(-74));
            pose.scale(CRADLE, CRADLE, CRADLE);
            pose.translate(0, -0.95F, 0);
        }
    }

    private static final float ARMS_Y = 1.12F, ARMS_Z = 0.42F, DOLL = 0.62F, CRADLE = 0.62F, CRADLE_Y = 0.82F, CRADLE_Z = -0.05F;

    // ---- Ворочаемся: каждое нажатие Shift ----

    private static void press(boolean matches) {
        Minecraft mc = Minecraft.getInstance();
        if (matches && mc.screen == null && mc.player != null && SwaddleLogic.wrapped(mc.player)) {
            PacketDistributor.sendToServer(new SwaddleLogic.Wriggle());
        }
    }

    private static void onKey(InputEvent.Key event) {
        press(event.getAction() == GLFW.GLFW_PRESS && Minecraft.getInstance().options.keyShift.matches(event.getKey(), event.getScanCode()));
    }

    private static void onMouse(InputEvent.MouseButton.Post event) {
        press(event.getAction() == GLFW.GLFW_PRESS && Minecraft.getInstance().options.keyShift.matchesMouse(event.getButton()));
    }

    /** Как трясёт от возни: короткий затухающий рывок. */
    private static float shake(Player player, float partial) {
        float t = player.tickCount - player.getData(MyMod.DIAPER_DATA).wriggleAt + partial;
        return t < 0 || t > 10 ? 0 : Mth.sin(t * 1.5F) * (1 - t / 10);
    }

    private static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        Player player = Minecraft.getInstance().player;
        if (player == null || !SwaddleLogic.wrapped(player) || player.isSleeping()) {
            return;
        }
        float partial = (float) event.getPartialTick(), roll = shake(player, partial) * 7;
        if (player.getVehicle() instanceof NannyEntity nanny && Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
            float sway = rocking(nanny, partial);
            roll += 7 + sway * 45; // голова на локотке, мир чуть набок
            event.setPitch(event.getPitch() + sway * 10);
        }
        event.setRoll(event.getRoll() + roll);
    }

    /** Няня подошла к стене вплотную: стену перед глазами не рисуем. */
    private static void onWall(RenderBlockScreenEffectEvent event) {
        if (SwaddleLogic.carried(event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    private static void onMove(MovementInputUpdateEvent event) {
        if (SwaddleLogic.wrapped(event.getEntity()) && !event.getEntity().isPassenger()) {
            event.getInput().forwardImpulse *= SwaddleLogic.CRAWL;
            event.getInput().leftImpulse *= SwaddleLogic.CRAWL;
        }
    }

    private static void onHand(RenderHandEvent event) {
        var player = net.minecraft.client.Minecraft.getInstance().player;
        if (player != null && SwaddleLogic.wrapped(player)) {
            event.setCanceled(true);
        }
    }

    private static final class Wrapped extends PlayerRenderer {
        Wrapped(EntityRendererProvider.Context context, boolean slim) {
            super(context, slim);
            layers.clear();
            addLayer(new Cocoon(this, context.getModelSet()));
            addLayer(new PacifierLayer(this, context.getModelSet()));
        }

        @Override
        protected void renderNameTag(AbstractClientPlayer player, Component name, PoseStack pose, MultiBufferSource buffers, int light, float partial) {
            if (!SwaddleLogic.lying(player)) { // лёжа табличка перевернулась бы вместе с рулетиком
                super.renderNameTag(player, name, pose, buffers, light, partial);
            }
        }

        @Override
        protected void setupRotations(AbstractClientPlayer player, PoseStack pose, float age, float bodyYaw, float partial, float scale) {
            super.setupRotations(player, pose, age, SwaddleLogic.lying(player) ? 0 : bodyYaw, partial, scale);
            PlayerModel<AbstractClientPlayer> m = getModel();
            for (ModelPart part : new ModelPart[] {m.body, m.jacket, m.leftArm, m.rightArm, m.leftSleeve, m.rightSleeve, m.leftLeg, m.rightLeg, m.leftPants, m.rightPants}) {
                part.visible = false;
            }
            float t = player.tickCount - player.getData(MyMod.DIAPER_DATA).swaddleAt + partial;
            if (t >= 0 && t < SPIN) { // закутывается волчком
                float left = 1 - t / SPIN;
                pose.mulPose(Axis.YP.rotationDegrees(left * left * 540));
            }
            pose.mulPose(Axis.ZP.rotationDegrees(shake(player, partial) * 11)); // ворочается
            if (player.isPassenger() || player.isSleeping()) {
                return;
            }
            float walk = Math.min(1, player.walkAnimation.speed(partial) * 2.5F), wave = player.walkAnimation.position(partial) * 1.6F;
            float stretch;
            if (player.onGround()) { // гусеничка: то сожмётся, то вытянется, и переваливается
                stretch = Mth.sin(wave) * 0.09F * walk;
                pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(wave * 0.5F) * 9 * walk));
                pose.mulPose(Axis.XP.rotationDegrees(Mth.cos(wave) * 6 * walk));
            } else {
                stretch = Mth.clamp((float) player.getDeltaMovement().y * 0.35F, -0.12F, 0.16F);
            }
            pose.scale(1 - stretch * 0.6F, 1 + stretch, 1 - stretch * 0.6F);
        }
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("wrap", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5.5F, -0.4F, -3.5F, 11, 13, 7), PartPose.ZERO);
        root.addOrReplaceChild("legs", CubeListBuilder.create()
                .texOffs(0, 20).addBox(-4.5F, -0.5F, -3, 9, 9, 6, new CubeDeformation(0.2F))
                .texOffs(30, 20).addBox(-3, 8.4F, -2.5F, 6, 3, 5), PartPose.offset(0, 12, 0));
        root.addOrReplaceChild("bow", CubeListBuilder.create()
                .texOffs(36, 0).addBox(-3.2F, -1.5F, -0.5F, 3, 3, 1).texOffs(36, 0).mirror().addBox(0.2F, -1.5F, -0.5F, 3, 3, 1).mirror(false)
                .texOffs(44, 0).addBox(-0.8F, -0.9F, -0.8F, 2, 2, 1, new CubeDeformation(-0.1F)), PartPose.offset(0, 5, -3.7F));
        PartDefinition hood = root.addOrReplaceChild("hood", CubeListBuilder.create()
                .texOffs(0, 40).addBox(-4, -8, -4, 8, 8, 8, new CubeDeformation(0.85F)), PartPose.ZERO);
        for (Kind kind : Kind.values()) {
            CubeListBuilder ears = CubeListBuilder.create();
            switch (kind) {
                case BUNNY -> ears.texOffs(32, 40).addBox(-3.6F, -15, 0, 3, 7, 1).texOffs(32, 40).addBox(0.6F, -15, 0, 3, 7, 1);
                case KITTY -> ears.texOffs(40, 40).addBox(-4.6F, -11.4F, 0, 3, 3, 1).texOffs(40, 40).addBox(1.6F, -11.4F, 0, 3, 3, 1);
                case BEAR -> ears.texOffs(40, 40).addBox(-5.2F, -10.8F, 0, 3, 3, 1).texOffs(40, 40).addBox(2.2F, -10.8F, 0, 3, 3, 1);
                case WHALE -> ears.texOffs(32, 48).addBox(-3, -12.4F, 0, 6, 2, 1).texOffs(40, 40).addBox(-1, -10.6F, 0, 2, 2, 1);
                case DUCK -> ears.texOffs(48, 48).addBox(-2, -7.6F, -6.6F, 4, 1, 2).texOffs(40, 40).addBox(-0.5F, -11, 0, 1, 2, 1);
                default -> ears.texOffs(48, 40).addBox(-1.5F, -11.2F, -1, 3, 3, 3);
            }
            hood.addOrReplaceChild(kind.key(), ears, PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static final class Cocoon extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        private final ModelPart root, wrap, legs, bow, hood;

        Cocoon(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
            super(parent);
            root = models.bakeLayer(MODEL);
            wrap = root.getChild("wrap");
            legs = root.getChild("legs");
            bow = root.getChild("bow");
            hood = root.getChild("hood");
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                float partial, float age, float headYaw, float headPitch) {
            DiaperData d = player.getData(MyMod.DIAPER_DATA);
            Kind kind = SwaddleLogic.kind(d);
            hood.copyFrom(getParentModel().head);
            for (Kind each : Kind.values()) {
                hood.getChild(each.key()).visible = each == kind;
            }
            legs.xRot = player.isPassenger() && !SwaddleLogic.lying(player) ? getParentModel().leftLeg.xRot * 0.85F : 0;
            float breath = 1 + Mth.sin(age * 0.08F) * 0.012F;
            wrap.xScale = wrap.zScale = breath;
            bow.visible = d.swaddleBow;
            bow.zRot = Mth.sin(age * 0.05F) * 0.04F;
            ResourceLocation texture = MyMod.id("textures/entity/swaddle/" + kind.key() + ".png");
            VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
            root.render(pose, buffer, light, LivingEntityRenderer.getOverlayCoords(player, 0));
        }
    }
}
