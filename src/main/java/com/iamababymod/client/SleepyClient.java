package com.iamababymod.client;

import com.iamababymod.Config;
import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperData;
import com.iamababymod.diaper.DiaperDesign;
import com.iamababymod.diaper.MatLogic;
import com.iamababymod.diaper.RescueLogic;
import com.iamababymod.diaper.SleepLogic;
import com.iamababymod.diaper.TeddyLogic;
import com.mojang.math.Axis;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.InBedChatScreen;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.Util;
import net.minecraft.client.gui.components.EditBox;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

/** Сон и сонливость на экране: ворочаемся с боку на бок, дрыгаем ножками, веки медленно закрываются. */
public final class SleepyClient {
    private static int bedTicks;
    private static float drowsy;
    private static float drowsyOld;
    private static int drowsyTicks;
    /** Сколько тиков идёт сон и какой мультик показываем. */
    private static int dreamTicks;
    private static int cartoon;
    private static int matTicks;
    private static CameraType cameraBefore;
    private static float pitchBefore;
    private static Button story, teddy;
    /** Последнее сообщение: в кровати вместо чата видно только его, мелко и недолго. */
    private static Component message;
    private static long messageAt;

    private SleepyClient() {}

    public static void register(IEventBus game) {
        game.addListener(SleepyClient::onClientTick);
        game.addListener(SleepyClient::onCameraAngles);
        game.addListener(SleepyClient::onGui);
        game.addListener(SleepyClient::onScreen);
        game.addListener(SleepyClient::onScreenDraw);
        game.addListener(SleepyClient::onMessage);
        game.addListener(SleepyClient::onKey);
        game.addListener(SleepyClient::onChar);
        game.addListener(SleepyClient::onMouse);
        game.addListener(SleepyClient::onMove);
        game.addListener(SleepyClient::onFov);
        RescueLogic.Payload.show = SleepyClient::rescued;
        game.addListener(EventPriority.LOWEST, SleepyClient::onRenderPre);
        game.addListener(EventPriority.HIGHEST, SleepyClient::onRenderPost);
    }

    private static boolean tossing(Player player) {
        return player.isSleeping() && !player.getData(MyMod.DIAPER_DATA).asleep;
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        drowsyOld = drowsy;
        if (player == null || mc.level == null) {
            bedTicks = drowsyTicks = dreamTicks = matTicks = 0;
            drowsy = drowsyOld = 0;
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        bedTicks = !player.isSleeping() ? 0 : tossing(player) ? bedTicks + 1 : bedTicks;
        boolean sleepy = player.hasEffect(MyMod.DROWSY) && !player.isSleeping() && Config.DROWSY_EYES.get();
        drowsyTicks = sleepy ? drowsyTicks + 1 : 0;
        drowsy = Mth.approach(drowsy, sleepy ? lids(drowsyTicks) : 0, 0.05F);
        for (Player other : mc.level.players()) {
            // Ножки дрыгаются короткими сериями в начале каждого поворота
            int cozy = Math.min(other.getData(MyMod.DIAPER_DATA).cozy, KICKS.length - 1);
            long beat = mc.level.getGameTime() + other.getId() * 17L;
            if (tossing(other) && beat % KICKS[cozy] < 18 - cozy * 4) {
                other.walkAnimation.update(0.8F - cozy * 0.15F, 0.6F);
            }
            DiaperData d = other.getData(MyMod.DIAPER_DATA);
            if (d.matTicks > 0) { // на коврике ноги сучат без остановки, с короткими передышками
                d.matTicks--;
                if (MatLogic.wriggles(MatLogic.TICKS - d.matTicks)) {
                    other.walkAnimation.update(1.1F, 0.7F);
                }
            }
        }
        mat(mc, player);
        dream(player);
    }

    /** Раз в сколько тиков дрыгаются ножки: чем уютнее, тем реже. */
    private static final int[] KICKS = {60, 170, 330, 600, 1000};

    /** Пока идёт возня, смотрим на неё со стороны. */
    private static void mat(Minecraft mc, LocalPlayer player) {
        boolean now = player.getData(MyMod.DIAPER_DATA).matTicks > 0;
        if (now && matTicks == 0) {
            cameraBefore = mc.options.getCameraType();
            pitchBefore = player.getXRot();
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            player.setXRot(-40); // камера смотрит сверху, а не в пол
        } else if (!now && matTicks > 0 && cameraBefore != null) {
            mc.options.setCameraType(cameraBefore);
            player.setXRot(pitchBefore);
        }
        matTicks = now ? matTicks + 1 : 0;
    }

    private static void dream(LocalPlayer player) {
        DiaperData d = player.getData(MyMod.DIAPER_DATA);
        if (!player.isSleeping() || !d.asleep) {
            if (dreamTicks > Eyes.SPAN && d.lastDream == 2 && Dreams.game.best > 0) {
                player.displayClientMessage(Component.translatable("message.iamababymod.sheep_result", Dreams.game.best), false);
            }
            dreamTicks = 0;
            return;
        }
        if (dreamTicks++ == 0) {
            dreamTicks = Eyes.shut() ? Eyes.SPAN : 1; // вернулись из Страны снов: глазки и так закрыты
            cartoon = player.getRandom().nextInt(3);
            d.lastDream = d.dream;
            Dreams.startSheep();
        }
        if (d.dream == 2 && dreamTicks > Eyes.SPAN) {
            Dreams.game.tick();
        }
        if (d.dream == 3 && (dreamTicks - Eyes.SPAN) % 310 == 1 && dreamTicks > Eyes.SPAN) {
            player.playSound(MyMod.SOUND_MOBILE.get(), 0.7F, 1);
        }
    }

    private static void rescued(int nannyId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.gameRenderer.displayItemActivation(DiaperDesign.withLook(new ItemStack(MyMod.RATTLE.get()), -1, DiaperDesign.Pattern.BUNNY));
            mc.particleEngine.createTrackingEmitter(mc.player, ParticleTypes.TOTEM_OF_UNDYING, 30);
        }
    }

    private static boolean countingSheep() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && dreamTicks > Eyes.SPAN && player.getData(MyMod.DIAPER_DATA).dream == 2;
    }

    /** Q во сне будит, если в строке чата ничего не набрано. */
    private static boolean mayWake(net.minecraft.client.gui.screens.Screen screen) {
        LocalPlayer player = Minecraft.getInstance().player;
        return screen instanceof InBedChatScreen && player != null && player.isSleeping() && player.getData(MyMod.DIAPER_DATA).asleep
                && screen.children().stream().noneMatch(c -> c instanceof EditBox input && !input.getValue().isEmpty());
    }

    private static void onKey(ScreenEvent.KeyPressed.Pre event) {
        if (event.getKeyCode() == GLFW.GLFW_KEY_Q && mayWake(event.getScreen())) {
            LocalPlayer player = Minecraft.getInstance().player;
            player.connection.send(new net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket(player, net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action.STOP_SLEEPING));
            event.setCanceled(true);
            return;
        }
        if (event.getScreen() instanceof InBedChatScreen && event.getKeyCode() == GLFW.GLFW_KEY_SPACE && countingSheep()) {
            Dreams.game.press();
            event.setCanceled(true);
        }
    }

    private static void onChar(ScreenEvent.CharacterTyped.Pre event) {
        boolean q = "qQйЙ".indexOf(event.getCodePoint()) >= 0 && mayWake(event.getScreen());
        if (q || event.getScreen() instanceof InBedChatScreen && event.getCodePoint() == ' ' && countingSheep()) {
            event.setCanceled(true);
        }
    }

    private static void onMouse(ScreenEvent.MouseButtonPressed.Pre event) {
        if (event.getScreen() instanceof InBedChatScreen screen && countingSheep()
                && screen.children().stream().noneMatch(c -> c.isMouseOver(event.getMouseX(), event.getMouseY()))) {
            Dreams.game.press();
            event.setCanceled(true);
        }
    }

    /** С коврика не убежишь: ноги заняты. */
    private static void onMove(MovementInputUpdateEvent event) {
        if (event.getEntity().getData(MyMod.DIAPER_DATA).matTicks > 0) {
            event.getInput().forwardImpulse = event.getInput().leftImpulse = 0;
            event.getInput().jumping = false;
        }
    }

    /** Мультик под веками притягивает взгляд. */
    private static void onFov(ViewportEvent.ComputeFov event) {
        if (event.usedConfiguredFov() && drowsy > 0.01F) {
            float closed = Mth.lerp((float) event.getPartialTick(), drowsyOld, drowsy);
            event.setFOV(event.getFOV() * (1 - 0.14F * closed * closed));
        }
    }

    /** Насколько закрыты глаза: с каждым разом веки опускаются ниже, потом с усилием поднимаются. */
    static float lids(int ticks) {
        float heavy = Math.min(1, ticks / 600F);
        float wave = (1 - Mth.cos(ticks % 110 / 110F * Mth.TWO_PI)) / 2;
        return 0.12F * heavy + wave * wave * (0.35F + 0.5F * heavy);
    }

    private static float turn(float time, float period) {
        int step = (int) (time / period);
        float progress = Mth.clamp((time - step * period) / (period * 0.4F), 0, 1);
        progress = progress * progress * (3 - 2 * progress);
        return Mth.lerp(progress, side(step - 1), side(step));
    }

    private static int side(int step) {
        return step < 0 ? 0 : new int[] {-1, 0, 1, 0}[step % 4];
    }

    /** Поворот от -1 (левый бок) до 1 (правый). Соска, мишка, няня, сонливость и кроватка успокаивают. */
    private static float ownTurn(Player player, float partial) {
        DiaperData d = player.getData(MyMod.DIAPER_DATA);
        int cozy = Math.clamp(d.cozy, 0, 4);
        return turn(bedTicks + (d.asleep ? 0 : partial), d.isWet() && cozy == 0 ? 50 : 75 + cozy * 60) * (d.isWet() && cozy == 0 ? 1 : new float[] {0.85F, 0.4F, 0.22F, 0.14F, 0.1F}[cozy]);
    }

    private static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || !player.isSleeping() || !mc.options.getCameraType().isFirstPerson()) {
            return;
        }
        float turn = ownTurn(player, (float) event.getPartialTick());
        event.setYaw(event.getYaw() + turn * 55);
        event.setPitch(event.getPitch() - 20 + Math.abs(turn) * 14);
        event.setRoll(event.getRoll() + turn * 28);
    }

    /** Тело перекатывается вокруг своей оси вместе с камерой. */
    private static void onRenderPre(RenderPlayerEvent.Pre event) {
        event.getPoseStack().pushPose();
        int mat = event.getEntity().getData(MyMod.DIAPER_DATA).matTicks;
        if (mat > 0) { // перекатывается, подпрыгивает и пыхтит
            float t = MatLogic.TICKS - mat + event.getPartialTick();
            Player lying = event.getEntity();
            BlockState under = lying.level().getBlockState(lying.blockPosition());
            Direction head = under.hasProperty(HorizontalDirectionalBlock.FACING) ? under.getValue(HorizontalDirectionalBlock.FACING) : Direction.fromYRot(lying.getYRot());
            Vector3f axis = head.step();
            float busy = wriggle(t); // то смирно, пока липучки, то вовсю
            // Середина тела на середине коврика, голова на подушке
            event.getPoseStack().translate(-axis.x * 0.92F, 0.14F + busy * Math.abs(Mth.sin(t * 0.45F)) * 0.07F, -axis.z * 0.92F);
            event.getPoseStack().mulPose(Axis.of(axis).rotationDegrees(busy * (Mth.sin(t * 0.24F) * 34 + Mth.sin(t * 0.9F) * 7)));
            // Лёжа игра кладёт голову по направлению (-cos, sin) от поворота тела; поправляем его к подушке
            float body = lying.getBedOrientation() != null ? 0 : Mth.rotLerp(event.getPartialTick(), lying.yBodyRotO, lying.yBodyRot);
            float want = (float) Math.toDegrees(Math.atan2(axis.z, -axis.x));
            event.getPoseStack().mulPose(Axis.YP.rotationDegrees(want - body + busy * Mth.sin(t * 0.13F) * 12));
        } else if (event.getEntity() instanceof AbstractClientPlayer player && tossing(player)) {
            Direction bed = player.getBedOrientation();
            if (bed != null) {
                float turn = player == Minecraft.getInstance().player ? ownTurn(player, event.getPartialTick())
                        : turn((player.level().getGameTime() + player.getId() * 17L) % 100000 + event.getPartialTick(), 75 + player.getData(MyMod.DIAPER_DATA).cozy * 60) * 0.85F / (1 + player.getData(MyMod.DIAPER_DATA).cozy);
                Vector3f axis = bed.step();
                event.getPoseStack().translate(0, 0.12F, 0);
                event.getPoseStack().mulPose(Axis.of(axis).rotationDegrees(turn * 38));
                event.getPoseStack().translate(0, -0.12F, 0);
            }
        } else if (event.getEntity() instanceof AbstractClientPlayer player) {
            DiaperPhysics.waddle(player, event.getPoseStack(), event.getPartialTick());
        }
    }

    private static float wriggle(float t) {
        float now = 0.12F;
        for (int i = -5; i <= 5; i++) { // плавный переход
            now += MatLogic.wriggles((int) t + i) ? 0.08F : 0;
        }
        return now;
    }

    private static void onRenderPost(RenderPlayerEvent.Post event) {
        event.getPoseStack().popPose();
    }

    /** Веки: сверху и снизу, край мягкий. Прицел и панель остаются видны поверх. */
    private static void onGui(RenderGuiEvent.Pre event) {
        float closed = Mth.lerp(event.getPartialTick().getGameTimeDeltaPartialTick(false), drowsyOld, drowsy);
        if (closed < 0.01F) {
            return;
        }
        GuiGraphics g = event.getGuiGraphics();
        // Глаза слипаются, и в темноте век уже идёт мультик: чем ниже веки, тем он ближе
        if (closed > 0.35F && Config.DREAMS.get()) {
            float near = Mth.clamp((closed - 0.35F) / 0.5F, 0, 1);
            int cw = (int) (g.guiWidth() * (0.35F + 0.55F * near)), ch = (int) (g.guiHeight() * (0.3F + 0.5F * near));
            Dreams.cartoon(g, 0, drowsyTicks / 110, drowsyTicks + event.getPartialTick().getGameTimeDeltaPartialTick(false),
                    (g.guiWidth() - cw) / 2, (g.guiHeight() - ch) / 2, cw, ch, near * 0.75F);
        }
        lids(g, closed);
    }

    /** Сон поверх экрана кровати: сначала закрываются глаза, и только потом начинается мультик, музыка или овечки. */
    private static void onScreenDraw(ScreenEvent.Render.Pre event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!(event.getScreen() instanceof InBedChatScreen screen) || player == null) {
            return;
        }
        event.setCanceled(true); // большой чат в кровати только мешает
        if (dreamTicks > 0) {
            drawDream(event, player);
        }
        bedOverlay(event, screen, player);
    }

    private static void onMessage(ClientChatReceivedEvent event) {
        if (!(event instanceof ClientChatReceivedEvent.System system && system.isOverlay())) {
            message = event.getMessage();
            messageAt = Util.getMillis();
        }
    }

    /** Кнопки, строка ввода (если в ней что-то набрали) и одно маленькое сообщение. */
    private static void bedOverlay(ScreenEvent.Render.Pre event, InBedChatScreen screen, LocalPlayer player) {
        GuiGraphics g = event.getGuiGraphics();
        DiaperData d = player.getData(MyMod.DIAPER_DATA);
        if (story != null) {
            story.visible = d.nannyNear && !d.asleep;
        }
        if (teddy != null) {
            teddy.visible = !d.asleep;
        }
        for (var child : screen.children()) {
            if (child instanceof EditBox input) {
                if (!input.getValue().isEmpty()) {
                    g.fill(2, screen.height - 14, screen.width - 2, screen.height - 2, 0x80000000);
                    input.render(g, event.getMouseX(), event.getMouseY(), event.getPartialTick());
                }
            } else if (child instanceof Button button) {
                if (button != story && button != teddy) { // во сне «Встать» прячется в уголок и не загораживает мультик
                    boolean dream = dreamTicks > 0 && d.dream > 0;
                    button.setRectangle(dream ? 100 : 200, dream ? 16 : 20, dream ? screen.width - 104 : screen.width / 2 - 100, screen.height - (dream ? 20 : 40));
                }
                button.render(g, event.getMouseX(), event.getMouseY(), event.getPartialTick());
            }
        }
        if (d.dreamsOpen && !d.asleep) {
            dreamList(g, d, screen.width);
        }
        float age = (Util.getMillis() - messageAt) / 1000F;
        if (message != null && age < 6) {
            var font = Minecraft.getInstance().font;
            int fade = (int) (Mth.clamp((6 - age) / 1.5F, 0, 1) * 200);
            if (fade > 8) {
                g.pose().pushPose();
                g.pose().scale(0.6F, 0.6F, 1);
                var lines = font.split(message, (int) (screen.width * 0.55F / 0.6F));
                for (int i = 0; i < Math.min(2, lines.size()); i++) {
                    g.drawString(font, lines.get(i), 6, 6 + i * 10, fade << 24 | 0xFFFFFF, true);
                }
                g.pose().popPose();
            }
        }
    }

    /** Что нужно для Страны снов: подгузник, соска, мишка и колыбельная. Чего нет, то бледное, а под рядом подсказка. */
    private static void dreamList(GuiGraphics g, DiaperData d, int width) {
        var font = Minecraft.getInstance().font;
        boolean[] have = {d.worn, d.pacifier, d.teddyNear, d.lullaby};
        ItemStack[] icons = {new ItemStack(MyMod.DIAPER.get()), new ItemStack(MyMod.PACIFIER.get()), new ItemStack(MyMod.TEDDY_ITEM.get())};
        int cell = 22, x = width - cell * 4 - 8, y = 40, need = -1;
        g.drawCenteredString(font, Component.translatable("message.iamababymod.dreamland"), x + cell * 2 - 1, y - 11, 0xFFF3C4);
        for (int i = 0; i < 4; i++) {
            int at = x + i * cell;
            g.fill(at, y, at + 20, y + 20, have[i] ? 0xD0FFF0F6 : 0x70301C40);
            g.renderOutline(at, y, 20, 20, have[i] ? 0xFFF58DB2 : 0x90C9B4DC);
            if (i < 3) {
                g.renderItem(icons[i], at + 2, y + 2);
            } else {
                g.drawString(font, "\u266A", at + 8, y + 6, have[i] ? 0xFFD9688F : 0xFFC9B4DC, false);
            }
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            if (have[i]) {
                g.drawString(font, "\u2714", at + 13, y + 12, 0xFF3FAE62, false);
            } else {
                g.fill(at + 1, y + 1, at + 19, y + 19, 0x90301C40);
                need = need < 0 ? i : need;
            }
            g.pose().popPose();
        }
        Component hint = Component.translatable("message.iamababymod.dream_hint." + (need < 0 ? "ready" : need == 3 && d.nannyNear ? "soon" : need));
        var lines = font.split(hint, (int) (cell * 4 / 0.75F));
        for (int i = 0; i < lines.size(); i++) {
            g.pose().pushPose();
            g.pose().translate(x + cell * 2 - 1, y + 24 + i * 8, 0);
            g.pose().scale(0.75F, 0.75F, 1);
            g.drawCenteredString(font, lines.get(i), 0, 0, 0xFFFFFF);
            g.pose().popPose();
        }
    }

    private static void drawDream(ScreenEvent.Render.Pre event, LocalPlayer player) {
        DiaperData d = player.getData(MyMod.DIAPER_DATA);
        GuiGraphics g = event.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight();
        float eyes = dreamTicks + event.getPartialTick(), time = Math.max(0, eyes - Eyes.SPAN + 40), alpha = Mth.clamp((time - 40) / 25, 0, 1);
        lids(g, Eyes.fall(eyes, Eyes.SPAN) * 1.05F);
        if (d.dream == 1) {
            Dreams.cartoon(g, d.theme, cartoon, time, 0, 0, w, h, alpha);
            if (d.teddyNear) {
                Dreams.guest(g, d.theme, cartoon, time, w, h, alpha);
            }
        } else if (d.dream == 2) {
            Dreams.sheep(g, time, event.getPartialTick(), w, h, alpha);
        } else if (d.dream == 3) {
            Dreams.music(g, time, w, h, alpha);
        }
        if (d.dream > 0 && alpha > 0) { // мягкие края: это сон, а не экран
            int edge = (int) (alpha * 0xE0) << 24 | 0x100A18;
            g.fillGradient(0, 0, w, h / 6, edge, 0x00100A18);
            g.fillGradient(0, h - h / 6, w, h, 0x00100A18, edge);
        }
        if (d.dream == 2 && d.teddyNear) {
            Dreams.fan(g, time, event.getPartialTick(), w, h, alpha);
        }
        if (d.dream > 0 && alpha > 0.5F) { // подсказка в уголке, над самым краем
            var font = Minecraft.getInstance().font;
            g.drawString(font, Component.translatable("message.iamababymod.wake_key"), 6, h - 14, (int) (alpha * 150) << 24 | 0xFFFFFF, true);
        }
        if (d.dream == 1 && time > 45 && time % Dreams.SCENE_TICKS < 110) { // титры в начале каждой сцены
            float into = time % Dreams.SCENE_TICKS, show = Mth.clamp(Math.min((time < Dreams.SCENE_TICKS ? into - 45 : into) / 15, (110 - into) / 20), 0, 1);
            if (show > 0.05F) {
                g.drawCenteredString(Minecraft.getInstance().font, Dreams.title(d.theme, cartoon, time), w / 2, h / 9, (int) (show * 255) << 24 | 0xFFF3C4);
            }
        }
        if (d.dream == 2 && alpha > 0.5F) {
            var font = Minecraft.getInstance().font;
            g.drawCenteredString(font, Component.translatable("message.iamababymod.sheep_score", Dreams.game.score), w / 2, 14, 0xFFFFFF);
            Dreams.hearts(g, time, w / 2, 32, alpha);
            if (Dreams.game.stars > 0) {
                g.drawCenteredString(font, Component.translatable("message.iamababymod.sheep_stars", Dreams.game.stars), w / 2, 42, 0xFFE48A);
            }
            int below = Math.max(h / 5, 56);
            if (Dreams.game.resting()) {
                g.drawCenteredString(font, Component.translatable("message.iamababymod.sheep_rest", Dreams.game.best), w / 2, below, 0xFFFFFF);
                if (Dreams.game.mayRestart()) {
                    g.drawCenteredString(font, Component.translatable("message.iamababymod.sheep_again"), w / 2, below + 14, 0xD6E4FF);
                }
            } else if (Dreams.game.score < 3) {
                g.drawCenteredString(font, Component.translatable("message.iamababymod.wake_hint"), w / 2, below, 0xD6E4FF);
            }
        }
    }

    static void lids(GuiGraphics g, float closed) {
        int w = g.guiWidth(), h = g.guiHeight(), lid = (int) (h * 0.5F * closed), soft = h / 7;
        g.fill(0, 0, w, lid, 0xF0100A18);
        g.fillGradient(0, lid, w, lid + soft, 0xF0100A18, 0x00100A18);
        g.fill(0, h - lid, w, h, 0xF0100A18);
        g.fillGradient(0, h - lid - soft, w, h - lid, 0x00100A18, 0xF0100A18);
    }

    /** В кровати чат перехватывает клики, поэтому у мишки там своя кнопка. */
    private static void onScreen(ScreenEvent.Init.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!(event.getScreen() instanceof InBedChatScreen screen) || mc.player == null) {
            return;
        }
        teddy = null;
        story = Button.builder(Component.translatable("message.iamababymod.bed_story"), b -> {
            PacketDistributor.sendToServer(new SleepLogic.StoryPayload());
            screen.setFocused(screen.children().getFirst());
        }).bounds(screen.width / 2 - 100, screen.height - 61, 200, 20).build();
        event.addListener(story);
        if (TeddyLogic.has(mc.player)) {
            event.addListener(teddy = Button.builder(Component.translatable("message.iamababymod.squeeze"), b -> {
                PacketDistributor.sendToServer(new TeddyLogic.Payload());
                screen.setFocused(screen.children().getFirst());
            }).bounds(screen.width / 2 + 104, screen.height - 40, 104, 20).build());
        }
    }

    /** Для показа в gradlew runDemo. */
    public static boolean demoJumpTime() {
        return Dreams.game.jumpTime();
    }

    /** Для показа: сразу предельная скорость и тройные заборчики. */
    public static void demoTopSpeed() {
        Dreams.game.speed = com.iamababymod.diaper.SheepGame.TOP;
        Dreams.game.score = Math.max(12, Dreams.game.score);
    }
}
