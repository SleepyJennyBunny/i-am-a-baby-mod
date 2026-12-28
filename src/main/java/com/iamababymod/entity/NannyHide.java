package com.iamababymod.entity;

import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.Milestones;
import com.iamababymod.entity.NannyEntity.Action;
import com.iamababymod.entity.NannyEntity.Mood;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Прятки: няня считает до двадцати с закрытыми глазами, потом ходит и ищет вслух. Не нашла за минуту — победа игрока. */
public class NannyHide {
    private enum Step { IDLE, COUNT, SEEK }

    public static final int COUNT = 20, LIMIT = 1200;
    private static final double FAR = 40;
    private static final int LOOK = 35, WALK = 140;
    /** Кто с кем сейчас играет. */
    private static final Map<UUID, NannyEntity> GAMES = new HashMap<>();

    private final NannyEntity nanny;
    private Step step = Step.IDLE;
    @Nullable
    private ServerPlayer player;
    private final List<BlockPos> spots = new ArrayList<>();
    @Nullable
    private BlockPos target;
    private int ticks, walking, looking, seen, checked, heard, nap;
    /** Рыжая подсмотрела, куда спрятались. */
    @Nullable
    private BlockPos peeked;

    NannyHide(NannyEntity nanny) {
        this.nanny = nanny;
    }

    public boolean active() {
        return step != Step.IDLE;
    }

    public boolean seeking() {
        return step == Step.SEEK;
    }

    @Nullable
    public ServerPlayer player() {
        return player;
    }

    public void begin(ServerPlayer who) {
        NannyEntity other = GAMES.get(who.getUUID());
        if (other != null && other != nanny && other.isAlive() && other.hide().active()) {
            return;
        }
        player = who;
        step = Step.COUNT;
        ticks = checked = seen = heard = nap = 0;
        peeked = null;
        target = null;
        spots.clear();
        GAMES.put(who.getUUID(), nanny);
        nanny.getNavigation().stop();
        nanny.feel(Mood.HAPPY, 60);
        nanny.sayRandom(who, "nanny_hide_start");
        DiaperLogic.say(who, Component.translatable("message.iamababymod.hide_hint"));
    }

    /** Игра прервалась: бой, ссора или игрок далеко ушёл. */
    void stop(boolean aloud) {
        if (player != null) {
            GAMES.remove(player.getUUID(), nanny);
            if (aloud && !player.isRemoved() && player.level() == nanny.level()) {
                nanny.sayRandom(player, "nanny_hide_off");
            }
            comeOut();
        }
        step = Step.IDLE;
        player = null;
        nanny.act(Action.NONE, 0);
    }

    private void comeOut() {
        if (player.getVehicle() instanceof HideEntity) {
            player.stopRiding();
        }
    }

    void tick() {
        if (step == Step.IDLE) {
            return;
        }
        if (player == null || player.isRemoved() || !player.isAlive() || player.isSpectator() || player.level() != nanny.level()
                || nanny.isAngryAt(player) || nanny.distanceToSqr(player) > FAR * FAR) {
            stop(true);
            return;
        }
        ticks++;
        if (step == Step.COUNT) {
            count();
        } else {
            seek();
        }
    }

    /** Словечко, по которому сестру узнаешь с закрытыми глазами. */
    private void habit() {
        nanny.sayRandom(player, "habit_hide_" + nanny.getStyle().id());
    }

    private void count() {
        nanny.getNavigation().stop();
        NannyStyle style = nanny.getStyle();
        if (nap > 0) { // задремала, и счёт вместе с ней
            nap--;
            ticks--;
            nanny.feel(Mood.SLEEPY, 10);
            return;
        }
        if (style == NannyStyle.MOON && ticks == 201) {
            nap = 70;
            habit();
        }
        if (style == NannyStyle.GINGER && ticks >= 300 && ticks < 330) { // а кто это подглядывает?
            nanny.act(Action.NONE, 0);
            nanny.feel(Mood.SMIRK, 10);
            nanny.getLookControl().setLookAt(player, 60, 60);
            if (ticks == 315) {
                habit();
                peeked = hidden(player) ? player.getVehicle().blockPosition() : null;
            }
            return;
        }
        nanny.act(Action.COUNT, 10);
        if (ticks % 20 == 0) {
            int number = ticks / 20;
            player.displayClientMessage(Component.translatable("message.iamababymod.hide_count", number).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD), true);
            DiaperLogic.play(player, SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), 0.5F, 0.8F + number * 0.03F);
            if (number == COUNT) {
                step = Step.SEEK;
                ticks = 0;
                findSpots();
                nanny.act(Action.NONE, 0);
                nanny.playSound(com.iamababymod.MyMod.SOUND_SEEK.get(), 1.4F, 1);
                nanny.sayRandom(player, "nanny_hide_go");
            }
        }
    }

    /** Все сундуки, кровати и листва поблизости, несколько наугад. */
    private void findSpots() {
        BlockPos at = nanny.blockPosition();
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-14, -3, -14), at.offset(14, 4, 14))) {
            if (HideEntity.fits(nanny.level().getBlockState(p))) {
                spots.add(p.immutable());
            }
        }
        Collections.shuffle(spots, new java.util.Random(nanny.getRandom().nextLong()));
        while (spots.size() > 12) {
            spots.removeLast();
        }
        if (nanny.getStyle() == NannyStyle.SCHOLAR) { // по порядку, от ближних к дальним
            spots.sort(java.util.Comparator.comparingDouble(p -> -p.distSqr(at)));
        }
    }

    public static boolean hidden(ServerPlayer who) {
        return who.getVehicle() instanceof HideEntity;
    }

    private void seek() {
        if (ticks >= LIMIT) {
            won();
            return;
        }
        if (ticks % 20 == 0) {
            player.displayClientMessage(Component.translatable("message.iamababymod.hide_left", (LIMIT - ticks) / 20), true);
        }
        if (ticks == 90 && nanny.getStyle() != NannyStyle.GINGER && nanny.getStyle() != NannyStyle.MOON) {
            habit();
        }
        boolean hidden = hidden(player);
        double far = nanny.distanceToSqr(player);
        if (ticks > 30 && ticks % 5 == 0) {
            boolean ahead = nanny.getLookAngle().dot(player.position().subtract(nanny.position()).normalize()) > 0.35;
            seen = !hidden && far < 144 && (ahead || far < 6) && nanny.hasLineOfSight(player) ? seen + 1 : 0;
            if (seen >= nanny.getStyle().manners.sees()) {
                found();
                return;
            }
        }
        if (hidden && far < nanny.getStyle().manners.hears() && ticks > heard) { // хихикнул, а она рядом
            heard = ticks + 200;
            DiaperLogic.play(player, MyMod.SOUND_FUSS.get(), 0.4F, 1.5F);
            nanny.sayRandom(player, "nanny_hide_giggle");
            nanny.feel(Mood.SMIRK, 60);
        }
        if (looking > 0) {
            nanny.getNavigation().stop();
            nanny.getLookControl().setLookAt(Vec3.atCenterOf(target));
            nanny.act(Action.WORK, 5);
            if (--looking == 0) {
                checked++;
                if (hidden && target.distManhattan(player.getVehicle().blockPosition()) <= 1) {
                    found();
                    return;
                }
                if (nanny.getRandom().nextInt(3) > 0) {
                    nanny.sayRandom(player, "nanny_hide_empty");
                }
                target = null;
            }
            return;
        }
        if (target == null) {
            choose();
            return;
        }
        if (nanny.position().distanceToSqr(Vec3.atBottomCenterOf(target)) < 5 || ++walking > WALK || walking > 20 && nanny.getNavigation().isDone()) {
            looking = LOOK;
        } else if (walking % 20 == 1) {
            nanny.getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, nanny.getStyle().manners.speed());
        }
    }

    /** Первые два раза всегда мимо, потом может и угадать. */
    private void choose() {
        walking = 0;
        if (checked >= 2 && peeked != null) { // если успел перепрятаться, найдёт пустой сундук
            target = peeked;
            peeked = null;
            return;
        }
        if (checked >= 2 && hidden(player) && nanny.getRandom().nextFloat() < nanny.getStyle().manners.guess()) {
            target = player.getVehicle().blockPosition();
            return;
        }
        spots.removeIf(p -> hidden(player) && p.distManhattan(player.getVehicle().blockPosition()) <= 1);
        if (!spots.isEmpty()) {
            target = spots.removeLast();
        } else {
            Vec3 to = LandRandomPos.getPos(nanny, 10, 4);
            target = to == null ? nanny.blockPosition() : BlockPos.containing(to);
        }
    }

    private void found() {
        ServerPlayer who = player;
        finish("hide_found");
        nanny.act(Action.GIGGLE, 45);
        nanny.playSound(com.iamababymod.MyMod.SOUND_FOUND.get(), 1, 1);
        nanny.sayRandom(who, "nanny_hide_found");
        nanny.chatTrust(who, 1);
        who.serverLevel().sendParticles(ParticleTypes.HEART, who.getX(), who.getY() + 1.6, who.getZ(), 5, 0.4, 0.3, 0.4, 0);
    }

    private void won() {
        ServerPlayer who = player;
        finish("hide_won");
        if (nanny.distanceToSqr(who) > 36) {
            nanny.teleportNear(who);
        }
        nanny.sayRandom(who, "nanny_hide_won");
        Errands.did(who, NannyStyle.GINGER);
        nanny.chatTrust(who, 2);
        DiaperLogic.give(who, new ItemStack(Items.COOKIE, 4));
        DiaperLogic.play(who, SoundEvents.PLAYER_LEVELUP, 0.5F, 1.4F);
        ((ServerLevel) nanny.level()).sendParticles(ParticleTypes.HAPPY_VILLAGER, who.getX(), who.getY() + 1.2, who.getZ(), 20, 0.7, 0.6, 0.7, 0);
        Milestones.award(who, "hide", "done");
    }

    private void finish(String flag) {
        ServerPlayer who = player;
        comeOut();
        GAMES.remove(who.getUUID(), nanny);
        step = Step.IDLE;
        player = null;
        nanny.getNavigation().stop();
        nanny.act(Action.NONE, 0);
        nanny.feel(Mood.HAPPY, 120);
        who.displayClientMessage(Component.empty(), true);
        Story.set(who, "hide");
        Story.set(who, flag);
    }

    /** Для автотестов и показа. */
    public void skipForTest(int to) {
        ticks = to;
    }

    public boolean peekedForTest() {
        return peeked != null;
    }

    public void checkForTest() {
        target = player.getVehicle().blockPosition();
        looking = 2;
    }

    /** Пока идёт игра, щелчок по сундуку, кровати или листве прячет туда, а не открывает. */
    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer who)) {
            return;
        }
        NannyEntity with = GAMES.get(who.getUUID());
        if (with == null) {
            return;
        }
        if (!with.isAlive() || !with.hide().active() || with.hide().player != who) {
            GAMES.remove(who.getUUID());
            return;
        }
        if (HideEntity.fits(who.level().getBlockState(event.getPos()))) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            if (event.getHand() == InteractionHand.MAIN_HAND && HideEntity.hide(who, event.getPos())) {
                DiaperLogic.say(who, com.iamababymod.diaper.Phrases.random("hide_in", who.getRandom()));
                DiaperLogic.play(who, MyMod.SOUND_FUSS.get(), 0.4F, 1.4F);
            }
        }
    }
}
