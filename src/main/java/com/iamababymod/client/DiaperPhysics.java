package com.iamababymod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.iamababymod.Config;
import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperArt;
import com.iamababymod.diaper.DiaperData;
import com.iamababymod.diaper.DiaperDesign;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/** Подгузник как мягкая игрушка: пухнет, пружинит на шагах и прыжках, шуршит. И значок с полоской у хотбара. */
public final class DiaperPhysics {
    private static final Map<Player, Jelly> JELLY = new WeakHashMap<>();
    private static final float STIFF = 0.32F, DAMP = 0.8F;
    private static int shownFill = -1;
    private static long changed;

    /** Пружинка одного игрока. */
    private static final class Jelly {
        float bounce, bounceOld, speed, puff, puffOld, lastFall, tone = -1;
        int step;
        boolean ground = true, seated;
    }

    private DiaperPhysics() {}

    public static void register(IEventBus game) {
        game.addListener(DiaperPhysics::onTick);
        game.addListener(DiaperPhysics::onGui);
    }

    private static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            shownFill = -1;
            return;
        }
        if (!mc.isPaused()) {
            mc.level.players().forEach(DiaperPhysics::tick);
        }
    }

    private static void tick(AbstractClientPlayer player) {
        DiaperData d = player.getData(MyMod.DIAPER_DATA);
        if (!d.worn || player.isSpectator()) {
            JELLY.remove(player);
            return;
        }
        Jelly j = JELLY.computeIfAbsent(player, p -> new Jelly());
        float weight = 0.35F + d.fill * 0.2F;
        double fall = player.getY() - player.yo;
        j.speed -= (float) Mth.clamp(fall - j.lastFall, -0.6, 0.6) * 0.5F * weight; // отстаёт от тела
        if (!j.ground && player.onGround() && j.lastFall < -0.35F) {
            j.speed += 0.35F * weight;
            sound(player, MyMod.SOUND_POOF.get(), 0.25F, 1.15F);
        }
        boolean seated = player.isPassenger();
        if (seated && !j.seated) { // плюх на сиденье
            j.speed += 0.5F * weight;
            sound(player, MyMod.SOUND_POOF.get(), 0.4F, 1);
            for (int i = 0; i < 3; i++) {
                player.level().addParticle(ParticleTypes.CLOUD, player.getRandomX(0.7), player.getY() + 0.5, player.getRandomZ(0.7), 0, 0.02, 0);
            }
        }
        int step = (int) (player.walkAnimation.position() * 0.6662F / Mth.PI);
        float walk = Math.min(1, player.walkAnimation.speed());
        if (step != j.step && walk > 0.15F && player.onGround()) {
            j.speed += 0.14F * weight * walk;
            if (step % 2 == 0 && !player.isCrouching()) {
                sound(player, d.fill >= 3 && step % 4 == 0 ? MyMod.SOUND_SQUISH.get() : MyMod.SOUND_STEP.get(), 0.45F, 0.9F + player.getRandom().nextFloat() * 0.25F);
            }
        }
        if (walk > 0.3F && !seated) {
            trail(player, d.art);
        }
        j.step = step;
        j.ground = player.onGround();
        j.seated = seated;
        j.lastFall = (float) fall;
        j.bounceOld = j.bounce;
        j.speed = (j.speed - j.bounce * STIFF) * DAMP;
        j.bounce = Mth.clamp(j.bounce + j.speed, -1, 1);
        // Полоска меняет цвет не сразу, а понемногу; чистый подгузник сразу жёлтый
        j.tone = j.tone < 0 || d.fill == 0 ? d.fill : Mth.approach(j.tone, d.fill, 1 / 200F);
        j.puffOld = j.puff;
        j.puff = Mth.approach(j.puff, d.fill, 0.012F);
        if (j.puff < d.fill && player.tickCount % 5 == 0) {
            j.speed += 0.06F;
        }
    }

    /** Редкие оставляют след: облачко или радугу. */
    private static void trail(Player player, String art) {
        RandomSource random = player.getRandom();
        if (!DiaperArt.rare(art) || random.nextInt(4) != 0) {
            return;
        }
        double x = player.getRandomX(0.4), y = player.getY() + 0.7, z = player.getRandomZ(0.4);
        if (art.equals(DiaperArt.CLOUD)) {
            player.level().addParticle(ParticleTypes.CLOUD, x, y, z, 0, 0, 0);
        } else {
            Vec3 color = Vec3.fromRGB24(Mth.hsvToRgb(player.tickCount % 60 / 60F, 0.55F, 1));
            player.level().addParticle(new DustParticleOptions(color.toVector3f(), 1), x, y, z, 0, 0, 0);
        }
    }

    private static void sound(Player player, SoundEvent sound, float volume, float pitch) {
        if (Config.DIAPER_SOUNDS.get()) {
            player.level().playLocalSound(player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch, false);
        }
    }

    /** Надувает модель. Под комбинезоном и бодиком тесно, там почти не видно. */
    static void puff(HumanoidModel<?> model, AbstractClientPlayer player, boolean thick, float partial) {
        Jelly j = JELLY.get(player);
        if (j == null || !Config.DIAPER_PHYSICS.get()) {
            return;
        }
        boolean covered = player.getItemBySlot(EquipmentSlot.CHEST).is(MyMod.BODYSUIT) || player.getItemBySlot(EquipmentSlot.LEGS).is(MyMod.OVERALLS);
        float room = !covered ? 1 : thick ? 0 : 0.25F;
        float puff = Mth.lerp(partial, j.puffOld, j.puff) * room, bounce = Mth.lerp(partial, j.bounceOld, j.bounce) * room;
        model.body.xScale = 1 + puff * 0.018F + bounce * 0.05F;
        model.body.zScale = 1 + puff * 0.075F + bounce * 0.12F;
        model.body.yScale = 1 + puff * 0.008F - bounce * 0.03F;
        for (ModelPart leg : new ModelPart[] {model.leftLeg, model.rightLeg}) {
            leg.xScale = 1 + puff * 0.03F + bounce * 0.05F;
            leg.zScale = 1 + puff * 0.06F + bounce * 0.08F;
        }
    }

    /** Насколько намок, от 0 до FULL, плавно. */
    static float tone(Player player) {
        Jelly j = JELLY.get(player);
        return j == null || j.tone < 0 ? player.getData(MyMod.DIAPER_DATA).fill : j.tone;
    }

    /** Жёлтая, потускнела, светло-зелёная, бирюзовая, голубая. */
    private static final int[] STRIPE = {0xF6D33F, 0xDCCB78, 0xB4DC9A, 0x86D2C4, 0x68B0F2};

    static int stripe(float tone) {
        tone = Mth.clamp(tone, 0, STRIPE.length - 1);
        int i = Math.min((int) tone, STRIPE.length - 2);
        return net.minecraft.util.FastColor.ARGB32.lerp(tone - i, 0xFF000000 | STRIPE[i], 0xFF000000 | STRIPE[i + 1]);
    }

    /** Вперевалочку: чем тяжелее, тем смешнее. */
    static void waddle(AbstractClientPlayer player, PoseStack pose, float partial) {
        Jelly j = JELLY.get(player);
        if (j == null || j.puff < 1.5F || player.isPassenger() || player.isSleeping() || player.isSwimming() || !player.onGround() || !Config.DIAPER_PHYSICS.get()) {
            return;
        }
        float walk = Math.min(1, player.walkAnimation.speed(partial)), swing = Mth.sin(player.walkAnimation.position(partial) * 0.6662F);
        float amount = (Mth.lerp(partial, j.puffOld, j.puff) - 1) * 2.4F * walk;
        Vec3 ahead = Vec3.directionFromRotation(0, Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot));
        pose.translate(0, Math.abs(swing) * amount * 0.004F, 0);
        pose.mulPose(Axis.of(ahead.toVector3f()).rotationDegrees(swing * amount));
    }

    // Значок

    private static void onGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.player.isSpectator() || mc.player.isSleeping() || !Config.WET_ICON.get()) {
            return;
        }
        DiaperData d = mc.player.getData(MyMod.DIAPER_DATA);
        if (!d.worn) {
            shownFill = -1;
            return;
        }
        if (d.fill != shownFill) {
            changed = shownFill < 0 ? 0 : System.currentTimeMillis();
            shownFill = d.fill;
        }
        long since = System.currentTimeMillis() - changed;
        int hop = since < 900 ? (int) (Math.abs(Math.sin(since / 150.0)) * 5 * (1 - since / 900F)) : 0;
        if (mc.player.hasEffect(MyMod.SOGGY)) {
            hop += mc.player.tickCount / 3 % 2;
        }
        GuiGraphics g = event.getGuiGraphics();
        int x = g.guiWidth() / 2 + (Config.MOOD_ICON.get() ? 143 : 122), y = g.guiHeight() - 21 - hop;
        RenderSystem.enableBlend();
        int tint = DiaperArt.rare(d.art) ? -1 : DiaperDesign.tint(d.color, d.hero);
        g.setColor((tint >> 16 & 255) / 255F, (tint >> 8 & 255) / 255F, (tint & 255) / 255F, 1);
        g.blit(MyMod.id("textures/gui/diaper" + (DiaperArt.rare(d.art) ? "_" + d.art : "") + ".png"), x, y, 16, 16, 0, 0, 16, 16, 16, 16);
        g.setColor(1, 1, 1, 1);
        for (int i = 0; i < DiaperData.FULL; i++) { // снизу полоска меняет цвет чуть раньше
            g.fill(x + 7, y + 11 - i * 2, x + 9, y + 13 - i * 2, stripe(tone(mc.player) + 0.45F * (1.5F - i) * Math.min(1, tone(mc.player))));
        }
    }

    /** Свой рисунок маленьким листочком в углу ячейки. */
    public static void onDecorations(RegisterItemDecorationsEvent event) {
        for (var item : new net.minecraft.world.level.ItemLike[] {MyMod.DIAPER, MyMod.USED_DIAPER}) {
            event.register(item, (g, font, stack, x, y) -> {
                String art = DiaperArt.of(stack);
                if (!DiaperArt.drawn(art)) {
                    return false;
                }
                g.pose().pushPose();
                g.pose().translate(0, 0, 150);
                g.fill(x + 3, y + 4, x + 13, y + 14, 0xFFFFFFFF);
                g.blit(DrawingArt.texture(art, false), x + 4, y + 5, 8, 8, DrawingArt.EDGE, DrawingArt.EDGE, 96, 96, DrawingArt.SIDE, DrawingArt.SIDE);
                g.pose().popPose();
                return true;
            });
        }
    }
}
