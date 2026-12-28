package com.iamababymod.entity;

import com.iamababymod.Config;
import com.iamababymod.MyMod;
import com.iamababymod.diaper.ColdLogic;
import com.iamababymod.diaper.DiaperDesign;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.Milestones;
import com.iamababymod.diaper.TightsLogic;
import com.iamababymod.entity.NannyEntity.Action;
import com.iamababymod.entity.NannyEntity.Mood;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** «Зайка, давай ножку!» На холоде няня достаёт колготки, а если игрок убегает, гонится за ним пятнадцать секунд и всё равно догоняет. */
public class NannyTights {
    private enum Step { IDLE, ASKED, CHASE }

    public static final int CHASE = 300;
    /** Быстрее этого (блоков за тик) бегом не разогнаться: конь, элитры, лодка на льду. */
    private static final double FAST = 0.55;
    private static final int FAST_TICKS = 10, HEAD_START = 60, SHOUT = 60;

    private final NannyEntity nanny;
    private Step step = Step.IDLE;
    @Nullable
    private ServerPlayer player;
    private int ticks, fast;
    private long askAt;
    private Vec3 before = Vec3.ZERO;

    NannyTights(NannyEntity nanny) {
        this.nanny = nanny;
    }

    /** У каждой няни в кармане своя пара. */
    static ItemStack pair(NannyEntity nanny) {
        var heroes = DiaperDesign.Pattern.HEROES;
        return DiaperDesign.withLook(new ItemStack(MyMod.TIGHTS.get()), -1, heroes.get(Math.floorMod(nanny.getId(), heroes.size())));
    }

    static ItemStack rattle(NannyEntity nanny) {
        var heroes = DiaperDesign.Pattern.HEROES;
        return DiaperDesign.withLook(new ItemStack(MyMod.RATTLE.get()), -1, heroes.get(Math.floorMod(nanny.getId() * 3 + 1, heroes.size())));
    }

    boolean chasing() {
        return step == Step.CHASE;
    }

    void tick() {
        if (step == Step.IDLE) {
            if (nanny.tickCount % 20 == 0) {
                look();
            }
            return;
        }
        if (player == null || player.isRemoved() || !player.isAlive() || player.isSpectator() || player.isSleeping() || player.level() != nanny.level()
                || TightsLogic.wears(player)) {
            finish(DiaperLogic.MINUTE);
            return;
        }
        if (step == Step.ASKED) {
            nanny.act(Action.TIGHTS, 10);
            if (!nanny.isTalkingWith(player)) {
                run(player); // закрыл окно и молчит: значит, удирает
            }
            return;
        }
        chase();
    }

    private void look() {
        if (!Config.NANNY_TIGHTS.get() || nanny.isKeter() || nanny.level().getGameTime() < askAt || !nanny.isFree()) {
            return;
        }
        for (Player near : nanny.level().players()) {
            if (near instanceof ServerPlayer who && nanny.isFollowing(who) && who.isAlive() && !who.isSpectator() && !who.isSleeping() && !TightsLogic.wears(who)
                    && nanny.distanceToSqr(who) < 64 && ColdLogic.cold(who) && !nanny.isBusy(who)) {
                ask(who);
                return;
            }
        }
    }

    public void ask(ServerPlayer who) {
        player = who;
        step = Step.ASKED;
        nanny.feel(Mood.HAPPY, 60);
        nanny.invite(who, "tights");
        nanny.act(Action.TIGHTS, 10);
    }

    /** Уговорил: вернётся к этому через пять минут. */
    void later() {
        finish(5 * DiaperLogic.MINUTE);
    }

    void run(ServerPlayer who) {
        player = who;
        step = Step.CHASE;
        ticks = fast = 0;
        before = who.position();
        Story.set(who, "tights_ran");
        nanny.sayRandom(who, "nanny_tights_run");
        nanny.playSound(MyMod.SOUND_STOP.get(), 1.2F, 1);
    }

    /** Бой важнее колготок. */
    void beforeFight() {
        if (step != Step.IDLE) {
            finish(200);
        }
    }

    private void finish(int pause) {
        step = Step.IDLE;
        player = null;
        askAt = nanny.level().getGameTime() + pause;
        nanny.getNavigation().stop();
        if (nanny.getAction() == Action.TIGHTS) {
            nanny.act(Action.NONE, 0);
        }
    }

    private void chase() {
        ticks++;
        nanny.act(Action.TIGHTS, 10);
        nanny.getLookControl().setLookAt(player, 40, 40);
        double moved = player.position().distanceTo(before);
        before = player.position();
        fast = moved > FAST ? fast + 1 : Math.max(0, fast - 1);
        if (fast >= FAST_TICKS) {
            omnipresence();
            return;
        }
        double apart = nanny.distanceTo(player);
        if (ticks >= CHASE || ticks > HEAD_START && apart < 1.7) {
            if (apart > 2.5) {
                appear();
            }
            nanny.sayRandom(player, "nanny_tights_caught");
            nanny.playSound(MyMod.SOUND_GOT.get(), 1, 1);
            putOn(player);
            return;
        }
        if (ticks % 5 == 1) {
            nanny.getNavigation().moveTo(player, 0.6); // чуть отстаёт: пятнадцать секунд форы честные
        }
        if (ticks % SHOUT == 0) {
            nanny.sayRandom(player, "nanny_tights_chase");
            if (ticks % (2 * SHOUT) == 0) {
                nanny.playSound(MyMod.SOUND_STOP.get(), 1.2F, 1);
            }
        }
    }

    /** На коне и на элитрах тоже не уйти. */
    private void omnipresence() {
        nanny.sayRandom(player, "nanny_tights_fast");
        nanny.sayAloud(player, nanny.knowsSefira(player) ? net.minecraft.network.chat.Component.translatable("nanny.iamababymod.omnipresence", nanny.getStyle().sefira())
                : net.minecraft.network.chat.Component.translatable("nanny.iamababymod.omnipresence_secret"));
        appear();
        Milestones.award(player, "omnipresence", "done");
        putOn(player);
    }

    private void appear() {
        ServerLevel level = (ServerLevel) nanny.level();
        level.sendParticles(ParticleTypes.CHERRY_LEAVES, nanny.getX(), nanny.getY() + 1, nanny.getZ(), 30, 0.4, 0.8, 0.4, 0);
        if (!nanny.teleportNear(player)) { // в воздухе встать негде: подлетает сама и мягко опускается
            Vec3 behind = player.position().subtract(player.getLookAngle().multiply(1, 0, 1).normalize());
            nanny.moveTo(behind.x, behind.y, behind.z, player.getYRot(), 0);
            nanny.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 400, 0, false, false));
        }
        level.sendParticles(ParticleTypes.FLASH, nanny.getX(), nanny.getY() + 1.2, nanny.getZ(), 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.CHERRY_LEAVES, nanny.getX(), nanny.getY() + 1, nanny.getZ(), 40, 0.6, 0.8, 0.6, 0);
        nanny.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.4F, 1.6F);
        nanny.playSound(MyMod.SOUND_BLADES.get(), 0.5F, 1.4F);
    }

    /** Вжик, и колготки уже на ножках, поверх всего. */
    void putOn(ServerPlayer who) {
        TightsLogic.dress(who, pair(nanny));
        who.serverLevel().sendParticles(ParticleTypes.CLOUD, who.getX(), who.getY() + 0.5, who.getZ(), 14, 0.35, 0.4, 0.35, 0.02);
        who.serverLevel().sendParticles(ParticleTypes.HEART, who.getX(), who.getY() + 1.9, who.getZ(), 3, 0.3, 0.2, 0.3, 0);
        DiaperLogic.play(who, MyMod.SOUND_CRINKLE.get(), 0.9F, 1.3F);
        Milestones.award(who, "tights", "done");
        Story.set(who, "tights");
        finish(DiaperLogic.MINUTE);
        nanny.feel(Mood.HAPPY, 100);
        nanny.act(Action.GIGGLE, 40);
    }
}
