package com.iamababymod.entity;

import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.Milestones;
import com.iamababymod.entity.NannyEntity.Action;
import com.iamababymod.entity.NannyEntity.Mood;
import com.iamababymod.item.PillowItem;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Бой подушками до пяти. Вызов: стукнуть знакомую няню подушкой. Замах видно заранее: присел или отскочил, и мимо. */
public class NannyPillow {
    private enum Step { IDLE, READY, FIGHT }

    public static final int GOAL = 5;
    private static final int READY = 60, LIMIT = 2400, SWING = 16, STRIKE = 10, SAFE = 14;
    private static final double REACH = 2.9, FAR = 32;

    private final NannyEntity nanny;
    private Step step = Step.IDLE;
    @Nullable
    private ServerPlayer player;
    private int ticks, swing, pause, safe, mine, theirs, extra;
    private boolean habit;

    NannyPillow(NannyEntity nanny) {
        this.nanny = nanny;
    }

    public boolean active() {
        return step != Step.IDLE;
    }

    public int score(boolean nannys) {
        return nannys ? mine : theirs;
    }

    /** Игрок попал подушкой: рукой или броском. */
    public void hit(ServerPlayer who) {
        if (nanny.isKeter()) {
            nanny.feel(Mood.SMIRK, 80);
            nanny.sayRandom(who, "keter_pillow");
            Story.set(who, "pillow_keter");
            return;
        }
        if (!active()) {
            if (nanny.isAngryAt(who) || !nanny.memory(who).level().atLeast(NannyMemory.Level.ACQUAINTANCE)) {
                nanny.feel(Mood.SURPRISED, 50);
                nanny.sayRandom(who, "nanny_pillow_stranger");
            } else {
                nanny.breakOff(); // разговор подождёт, подушка нет
                if (nanny.isFree()) {
                    begin(who);
                }
            }
            return;
        }
        if (who != player || step != Step.FIGHT || safe > 0) {
            return;
        }
        safe = SAFE;
        if (swing == 0 && nanny.getRandom().nextInt(nanny.getStyle().manners.dodge()) == 0) {
            if (nanny.getStyle() != NannyStyle.CHESTNUT || !habit()) {
                nanny.sayRandom(who, "nanny_pillow_dodge");
            }
            return;
        }
        theirs++;
        swing = 0;
        boolean giggles = nanny.getStyle() == NannyStyle.HONEY; // щекотно: хохочет и забывает защищаться
        pause = giggles ? 45 : 22;
        nanny.act(Action.GIGGLE, giggles ? 40 : 18);
        if (giggles && habit()) {
            scored();
            return;
        }
        if (extra > 0) { // совесть замучила: вернула приписанное очко
            extra = 0;
            mine--;
            nanny.sayRandom(who, "habit_pillow_ginger_sorry");
        } else if (nanny.getRandom().nextInt(3) == 0) {
            nanny.sayRandom(who, "nanny_pillow_ouch");
        }
        scored();
    }

    /** Привычка сестры, словами один раз за бой; true, если сейчас сказала. */
    private boolean habit() {
        if (habit) {
            return false;
        }
        habit = true;
        nanny.sayRandom(player, "habit_pillow_" + nanny.getStyle().id());
        return true;
    }

    /** Нянина подушка долетела. */
    void landed(ServerPlayer who) {
        if (step != Step.FIGHT || who != player) {
            return;
        }
        mine++;
        pause = 25;
        NannyStyle style = nanny.getStyle();
        if (style == NannyStyle.GINGER && !habit && theirs > mine && mine < GOAL - 1) { // «это считается за два»
            mine++;
            extra = 1;
            habit();
        } else if (style == NannyStyle.MAID) { // поклон публике; в это время она открыта
            nanny.act(Action.TWIRL, 24);
            pause = 40;
            habit();
        } else if (style == NannyStyle.CLASSIC && habit()) {
            nanny.feel(Mood.HAPPY, 60);
        } else if (nanny.getRandom().nextInt(3) == 0) {
            nanny.sayRandom(who, "nanny_pillow_hit");
        }
        scored();
    }

    public void begin(ServerPlayer who) {
        player = who;
        step = Step.READY;
        ticks = swing = pause = safe = mine = theirs = extra = 0;
        habit = false;
        nanny.closeTalks();
        nanny.getNavigation().stop();
        nanny.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MyMod.PILLOW.get()));
        nanny.feel(Mood.HAPPY, 100);
        nanny.playSound(MyMod.SOUND_HEY.get(), 1, 1.1F);
        nanny.sayRandom(who, "nanny_pillow_start");
        if (!who.getInventory().hasAnyMatching(s -> s.is(MyMod.PILLOW))) { // бросил единственную, она ещё летит
            DiaperLogic.give(who, new ItemStack(MyMod.PILLOW.get()));
        }
    }

    void stop(boolean aloud) {
        if (!active()) {
            return;
        }
        if (aloud && player != null && !player.isRemoved() && player.level() == nanny.level()) {
            nanny.sayRandom(player, "nanny_pillow_off");
        }
        end();
    }

    private void end() {
        step = Step.IDLE;
        player = null;
        nanny.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        nanny.act(Action.NONE, 0);
        nanny.getNavigation().stop();
    }

    void tick() {
        if (step == Step.IDLE) {
            if (nanny.tickCount % 20 == 0 && nanny.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND).is(MyMod.PILLOW)) {
                nanny.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY); // мир закрыли посреди боя
            }
            return;
        }
        if (player == null || player.isRemoved() || !player.isAlive() || player.isSpectator() || player.level() != nanny.level() || player.isSleeping()
                || nanny.isAngryAt(player) || nanny.distanceToSqr(player) > FAR * FAR || ++ticks > LIMIT) {
            stop(true);
            return;
        }
        nanny.getLookControl().setLookAt(player, 40, 40);
        if (step == Step.READY) {
            nanny.getNavigation().stop();
            if (ticks % 20 == 0) {
                int left = (READY - ticks) / 20;
                player.displayClientMessage(Component.translatable(left > 0 ? "message.iamababymod.pillow_ready" : "message.iamababymod.pillow_go", left).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD), true);
                DiaperLogic.play(player, SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), 0.6F, left > 0 ? 1 : 1.5F);
                if (left <= 0) {
                    step = Step.FIGHT;
                    DiaperLogic.say(player, Component.translatable("message.iamababymod.pillow_hint"));
                }
            }
            return;
        }
        safe = Math.max(0, safe - 1);
        if (pause > 0) {
            pause--;
            nanny.getNavigation().stop();
            return;
        }
        double far = nanny.distanceTo(player);
        if (swing > 0) {
            nanny.getNavigation().stop();
            if (++swing == STRIKE + 1) {
                strike(far);
            } else if (swing > SWING) {
                swing = 0;
                pause = Math.round((8 + nanny.getRandom().nextInt(12)) * nanny.getStyle().manners.rest());
            }
            return;
        }
        if (far < REACH - 0.4) {
            swing = 1;
            if (nanny.getStyle() == NannyStyle.SAKURA) { // честно предупреждает
                habit();
            }
            nanny.act(Action.BONK, SWING);
        } else if (far > 5 && far < 14 && ticks % 25 == 0 && nanny.getRandom().nextInt(nanny.getStyle().manners.toss()) == 0 && nanny.hasLineOfSight(player)) {
            toss();
        } else if (ticks % 6 == 0) {
            nanny.getNavigation().moveTo(player, 0.8);
        }
    }

    private void strike(double far) {
        if (far > REACH || !nanny.hasLineOfSight(player)) {
            miss();
        } else if (nanny.getRandom().nextInt(100) < nanny.getStyle().manners.miss()) {
            if (nanny.getStyle() == NannyStyle.SUNNY || nanny.getStyle() == NannyStyle.MOON) {
                habit();
            }
            miss();
        } else if (player.isCrouching()) {
            DiaperLogic.say(player, com.iamababymod.diaper.Phrases.random("pillow_duck", player.getRandom()));
            miss();
        } else {
            PillowItem.bonk(player, nanny.position(), 0.6);
            landed(player);
        }
    }

    private void miss() {
        nanny.playSound(SoundEvents.PLAYER_ATTACK_WEAK, 0.8F, 0.8F);
        pause = 18; // промахнулась и открылась
    }

    private void toss() {
        if (nanny.getStyle() == NannyStyle.SCHOLAR) {
            habit();
        }
        PillowShot shot = new PillowShot(nanny.level(), nanny);
        Vec3 to = player.getEyePosition().add(0, -0.4, 0).subtract(shot.position());
        shot.shoot(to.x, to.y + to.horizontalDistance() * 0.14, to.z, 1.05F, 3);
        nanny.level().addFreshEntity(shot);
        nanny.act(Action.WAVE, 12);
        nanny.playSound(SoundEvents.SNOWBALL_THROW, 0.7F, 0.7F);
        pause = 15;
    }

    private void scored() {
        ServerPlayer who = player;
        who.displayClientMessage(Component.translatable("message.iamababymod.pillow_score", theirs, mine, nanny.getDisplayName()).withStyle(ChatFormatting.LIGHT_PURPLE), true);
        if (mine < GOAL && theirs < GOAL) {
            return;
        }
        boolean won = theirs >= GOAL;
        end();
        Story.set(who, "pillow");
        Story.set(who, won ? "pillow_won" : "pillow_lost");
        nanny.feel(Mood.HAPPY, 160);
        nanny.act(won ? Action.BOW : Action.TWIRL, 45);
        nanny.sayRandom(who, won ? "nanny_pillow_won" : "nanny_pillow_lost");
        nanny.chatTrust(who, won ? 2 : 1);
        DiaperLogic.give(who, won ? new ItemStack(MyMod.CUSHION_ITEM.get(), 4) : new ItemStack(Items.COOKIE, 2));
        who.serverLevel().sendParticles(ParticleTypes.HEART, who.getX(), who.getY() + 1.8, who.getZ(), 6, 0.5, 0.3, 0.5, 0);
        PillowItem.feathers(who.serverLevel(), nanny.getEyePosition(), 40);
        if (won) {
            Errands.did(who, NannyStyle.GINGER);
            DiaperLogic.play(who, SoundEvents.PLAYER_LEVELUP, 0.5F, 1.4F);
            Milestones.award(who, "pillow", "done");
        }
    }
}
