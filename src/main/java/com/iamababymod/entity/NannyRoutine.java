package com.iamababymod.entity;

import com.iamababymod.Config;
import com.iamababymod.MyMod;
import com.iamababymod.block.HomeBlock;
import com.iamababymod.block.TvBlock;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.entity.NannyEntity.Action;
import com.iamababymod.entity.NannyEntity.Mood;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Распорядок: утром няня готовит завтрак и несёт его, днём гуляет, вечером зовёт спать. Любое другое дело важнее. */
public class NannyRoutine extends Goal {
    private enum Step { NONE, KITCHEN, SERVE, WALK, CHORE, DUSK, BED }

    static final int BREAKFAST_END = 3500, DUSK = 11300, NIGHT = 12600;
    private static final int COOK = 160, LOOK = 90, REACH = 32;

    /** Для автотестов: остальным проверкам няня, ушедшая варить кашу, только мешает. */
    public static boolean quiet;

    private final NannyEntity nanny;
    private Step step = Step.NONE;
    private int ticks, work;
    private long nextWord;
    private long next, cookedDay = -1, servedDay = -1, duskDay = -1;
    @Nullable
    private BlockPos spot;
    private boolean stove, holding;
    @Nullable
    private BlockPos lastChore, order;
    @Nullable
    private ServerPlayer player;
    @Nullable
    private NannyEntity sister;

    NannyRoutine(NannyEntity nanny) {
        this.nanny = nanny;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private long day() {
        return nanny.level().getDayTime() / 24000;
    }

    private int hour() {
        return (int) (nanny.level().getDayTime() % 24000);
    }

    /** Для автотестов и показа: чем занята по распорядку. */
    public String state() {
        return step.name();
    }

    public void soon() {
        next = 0;
    }

    @Override
    public boolean canUse() {
        if (order != null && nanny.isFree()) {
            spot = order;
            order = null;
            player = null;
            sister = null;
            return go(Step.CHORE);
        }
        if (quiet || nanny.home() == null || nanny.tickCount % 20 >= 2 || !Config.NANNY_ROUTINE.get() || nanny.isKeter() || nanny.isGuest() || nanny.isVisitor() || nanny.level().getGameTime() < next || !nanny.isFree()) {
            return false;
        }
        return choose();
    }

    private boolean choose() {
        int hour = hour();
        spot = null;
        player = null;
        sister = null;
        if (hour < BREAKFAST_END) {
            if (cookedDay != day()) {
                if (nanny.follows()) { // в дороге печки нет, зато есть кармашек
                    cookedDay = day();
                } else {
                    kitchen();
                    return go(Step.KITCHEN);
                }
            }
            if (servedDay != day()) {
                player = near(NannyMemory.Level.ACQUAINTANCE, "breakfast");
                if (player != null) {
                    return go(Step.SERVE);
                }
            }
        } else if (hour >= DUSK && hour < NIGHT) {
            player = duskDay == day() ? null : near(NannyMemory.Level.PAL, "dusk");
            if (player != null) {
                return go(Step.DUSK);
            }
        } else if (hour >= NIGHT && hour < 18000 && nanny.bedtime().wants()) {
            player = near(NannyMemory.Level.PAL, "");
            if (player != null && nanny.distanceToSqr(player) > 64 && !nanny.isBusy(player)) {
                return go(Step.BED);
            }
        }
        boolean wet = nanny.level().isRaining();
        if (hour >= 1000 && hour < NIGHT && !nanny.follows() && (wet || hour >= DUSK || nanny.getRandom().nextInt(5) < 3) && chore()) {
            return go(Step.CHORE);
        }
        if (hour >= 1000 && hour < DUSK && !nanny.follows() && !wet) {
            stroll();
            return spot != null && go(Step.WALK);
        }
        next = nanny.level().getGameTime() + 100;
        return false;
    }

    private boolean go(Step to) {
        step = to;
        return true;
    }

    /** Ближайший друг, которому сегодня этого ещё не доставалось ни от одной сестры. */
    @Nullable
    private ServerPlayer near(NannyMemory.Level level, String once) {
        ServerPlayer best = null;
        for (ServerPlayer p : ((ServerLevel) nanny.level()).getPlayers(p -> p.isAlive() && !p.isSpectator() && !p.isSleeping() && !p.isPassenger()
                && p.distanceToSqr(nanny) < REACH * REACH && !nanny.isAngryAt(p) && nanny.memory(p).level().atLeast(level))) {
            if ((once.isEmpty() || Story.daysAgo(p, once) != 0) && (best == null || p.distanceToSqr(nanny) < best.distanceToSqr(nanny))) {
                best = p;
            }
        }
        return best;
    }

    /** Печка, костёр или хотя бы верстак рядом с домом; иначе прямо на крылечке. */
    private void kitchen() {
        BlockPos home = nanny.home();
        spot = home;
        stove = false;
        double best = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(home.offset(-10, -3, -10), home.offset(10, 4, 10))) {
            BlockState state = nanny.level().getBlockState(pos);
            boolean hot = state.getBlock() instanceof AbstractFurnaceBlock || state.getBlock() instanceof CampfireBlock || state.getBlock() instanceof HomeBlock home1 && home1.kind == HomeBlock.Kind.STOVE || state.is(OtherMods.STOVES);
            if (hot || state.getBlock() instanceof CraftingTableBlock) {
                double far = pos.distSqr(home) + (hot ? 0 : 500);
                if (far < best) {
                    best = far;
                    spot = pos.immutable();
                    stove = true;
                }
            }
        }
    }

    /** Дело по дому: плита, раковина, стирка, утюг, торшер к вечеру или телевизор. То, что только что делала, не повторяет. */
    private boolean chore() {
        BlockPos home = nanny.home();
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(home.offset(-8, -3, -8), home.offset(8, 4, 8))) {
            BlockState state = nanny.level().getBlockState(pos);
            boolean fits = state.getBlock() instanceof TvBlock ? state.getValue(TvBlock.PART) == TvBlock.MAIN
                    : state.getBlock() instanceof HomeBlock block && (block.kind != HomeBlock.Kind.LAMP || state.getValue(HomeBlock.RUN) != late()) && !(block.kind == HomeBlock.Kind.WASHER && state.getValue(HomeBlock.RUN));
            if (fits && !pos.equals(lastChore)) {
                found.add(pos.immutable());
            }
        }
        if (found.isEmpty()) {
            return false;
        }
        spot = found.get(nanny.getRandom().nextInt(found.size()));
        for (BlockPos pos : found) { // стемнело: сначала свет
            if (late() && HomeBlock.kindAt(nanny.level(), pos) == HomeBlock.Kind.LAMP) {
                spot = pos;
            }
        }
        lastChore = spot;
        return true;
    }

    private boolean late() {
        return hour() >= DUSK - 600;
    }

    /** Для автотестов и показа: взяться за эту вещь прямо сейчас. */
    public void busy(BlockPos pos) {
        order = pos;
    }

    /** Куда сегодня: к сестрёнке поболтать, понюхать цветок, посмотреть на колокол или просто вперёд. */
    private void stroll() {
        List<NannyEntity> sisters = nanny.level().getEntitiesOfClass(NannyEntity.class, nanny.getBoundingBox().inflate(20, 6, 20), n -> n != nanny && !n.isKeter() && n.isFree() && !n.follows());
        if (!sisters.isEmpty() && nanny.getRandom().nextInt(3) == 0) {
            sister = sisters.get(nanny.getRandom().nextInt(sisters.size()));
            spot = sister.blockPosition();
            return;
        }
        List<BlockPos> nice = new ArrayList<>();
        BlockPos at = nanny.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-14, -3, -14), at.offset(14, 3, 14))) {
            BlockState state = nanny.level().getBlockState(pos);
            if ((state.is(BlockTags.FLOWERS) || state.getBlock() instanceof BellBlock) && pos.distSqr(at) > 16 && pos.distSqr(nanny.home()) < 900) {
                nice.add(pos.immutable());
            }
        }
        if (!nice.isEmpty() && nanny.getRandom().nextInt(4) > 0) {
            spot = nice.get(nanny.getRandom().nextInt(nice.size()));
            return;
        }
        Vec3 to = LandRandomPos.getPos(nanny, 14, 4);
        spot = to == null ? null : BlockPos.containing(to);
    }

    @Override
    public void start() {
        ticks = work = 0;
        if (step == Step.KITCHEN || step == Step.SERVE) {
            nanny.setItemSlot(EquipmentSlot.MAINHAND, step == Step.KITCHEN ? new ItemStack(Items.BOWL) : nanny.getStyle().breakfast());
        }
        if (step == Step.CHORE) {
            nanny.setItemSlot(EquipmentSlot.MAINHAND, tool());
            holding = true;
        }
        if (step == Step.SERVE) {
            nanny.sayRandom(player, "routine_breakfast");
        }
        if (step == Step.WALK && nanny.getRandom().nextInt(2) == 0) {
            ServerPlayer friend = near(NannyMemory.Level.PAL, "walk_call");
            if (friend != null && friend.distanceToSqr(nanny) < 144) {
                Story.today(friend, "walk_call");
                nanny.act(Action.WAVE, 40);
                nanny.sayRandom(friend, "routine_walk");
            }
        }
    }

    @Override
    public boolean canContinueToUse() {
        return step != Step.NONE && ticks < 600 && nanny.isFree() && (player == null || player.isAlive() && !player.isRemoved() && !player.isSleeping() && player.level() == nanny.level() && nanny.distanceToSqr(player) < 48 * 48);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        ticks++;
        switch (step) {
            case KITCHEN -> cook();
            case SERVE -> {
                if (reach(player.position(), 6, 0.7)) {
                    serve();
                }
            }
            case WALK -> walk();
            case CHORE -> work();
            case DUSK -> {
                if (reach(player.position(), 16, 0.6)) {
                    duskDay = day();
                    Story.today(player, "dusk");
                    nanny.act(Action.WAVE, 40);
                    nanny.sayRandom(player, "routine_dusk");
                    step = Step.NONE;
                }
            }
            case BED -> { // дальше разговор начнёт NannyBedtime
                if (reach(player.position(), 20, 0.7)) {
                    step = Step.NONE;
                }
            }
            default -> { }
        }
    }

    /** Подойти на расстояние (в квадрате); true, когда уже там. */
    private boolean reach(Vec3 to, double near, double speed) {
        nanny.getLookControl().setLookAt(to.x, to.y + 1, to.z, 30, 30);
        if (nanny.position().distanceToSqr(to) <= near) {
            nanny.getNavigation().stop();
            return true;
        }
        if (ticks % 10 == 1) {
            nanny.getNavigation().moveTo(to.x, to.y, to.z, speed);
        }
        return false;
    }

    private void cook() {
        Vec3 at = Vec3.atBottomCenterOf(spot);
        if (work == 0 && !reach(at, stove ? 5 : 3, 0.6) && ticks < 300) { // дверь заперта? сварит там, где стоит
            return;
        }
        ServerLevel level = (ServerLevel) nanny.level();
        nanny.getNavigation().stop();
        nanny.getLookControl().setLookAt(at.x, at.y + 0.9, at.z);
        nanny.act(Action.WORK, 6);
        work++;
        if (work % 8 == 0) {
            Vec3 pot = stove ? at.add(0, 1.1, 0) : nanny.getEyePosition().add(nanny.getLookAngle().scale(0.6)).add(0, -0.3, 0);
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, pot.x, pot.y, pot.z, 0, 0, 0.04, 0, 1);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pot.x, pot.y, pot.z, 2, 0.25, 0.1, 0.25, 0);
        }
        if (work % 40 == 1) {
            nanny.playSound(SoundEvents.CAMPFIRE_CRACKLE, 0.8F, 1.3F);
        }
        if (work == 1 || work >= COOK) {
            turn(work == 1);
        }
        if (work >= COOK) {
            cookedDay = day();
            nanny.playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 0.7F, 1.6F);
            nanny.feel(Mood.HAPPY, 100);
            step = Step.NONE;
        }
    }

    /** Включить или выключить вещь, у которой стоит. */
    private void turn(boolean on) {
        if (nanny.level() instanceof ServerLevel level && spot != null && level.getBlockState(spot).getBlock() instanceof HomeBlock home) {
            home.run(level, spot, on);
        }
    }

    private ItemStack tool() {
        HomeBlock.Kind kind = HomeBlock.kindAt(nanny.level(), spot);
        return new ItemStack(kind == null ? Items.FEATHER : switch (kind) { // перо — метёлочка от пыли
            case STOVE, SINK -> Items.BOWL;
            case WASHER -> Items.PINK_WOOL;
            case IRONING -> Items.PINK_CARPET;
            case LAMP -> Items.AIR;
            case CABINET -> Items.FEATHER;
        });
    }

    /** Хлопочет: подошла, включила, повозилась, прибрала за собой. */
    private void work() {
        ServerLevel level = (ServerLevel) nanny.level();
        BlockState state = level.getBlockState(spot);
        HomeBlock.Kind kind = HomeBlock.kindAt(level, spot);
        boolean tv = state.getBlock() instanceof TvBlock;
        if (kind == null && !tv) {
            step = Step.NONE;
            return;
        }
        Vec3 at = Vec3.atBottomCenterOf(spot), stand = at.add(Vec3.atLowerCornerOf(state.getValue(HomeBlock.FACING).getNormal()));
        boolean near = nanny.position().distanceToSqr(at.x, nanny.getY(), at.z) < 5;
        if (work == 0 && !near && !reach(stand, 1.5, 0.6) && ticks < 200) {
            return;
        }
        if (work == 0 && !near) { // не дошла, значит не сегодня
            step = Step.NONE;
            return;
        }
        nanny.getNavigation().stop();
        nanny.getLookControl().setLookAt(at.x, at.y + 0.9, at.z);
        nanny.act(Action.WORK, 6);
        work++;
        if (work == 1) {
            chatter(level, kind);
        }
        if (work == 12) {
            if (tv) {
                invite(level);
            } else {
                turn(kind != HomeBlock.Kind.LAMP || late());
            }
        }
        if (work % 12 == 0 && (tv || kind == HomeBlock.Kind.CABINET)) {
            level.sendParticles(ParticleTypes.WAX_OFF, at.x, at.y + 1, at.z, 3, 0.5, 0.2, 0.5, 0);
            nanny.playSound(SoundEvents.BRUSH_GENERIC, 0.3F, 1.5F);
        }
        if (work >= (kind == HomeBlock.Kind.LAMP || kind == HomeBlock.Kind.WASHER ? 30 : LOOK)) {
            if (kind != HomeBlock.Kind.LAMP && kind != HomeBlock.Kind.WASHER) { // машинка достирает сама
                turn(false);
            }
            nanny.feel(Mood.HAPPY, 60);
            step = Step.NONE;
        }
    }

    /** Изредка приговаривает над делом, если рядом есть кому слушать. */
    private void chatter(ServerLevel level, @Nullable HomeBlock.Kind kind) {
        ServerPlayer friend = near(NannyMemory.Level.ACQUAINTANCE, "");
        if (friend != null && friend.distanceToSqr(nanny) < 100 && level.getGameTime() > nextWord && kind != null) {
            nextWord = level.getGameTime() + 3600;
            nanny.sayRandom(friend, "chore_" + kind.id);
        }
    }

    /** Раз в день няня сама зовёт к телевизору. */
    private void invite(ServerLevel level) {
        ServerPlayer friend = near(NannyMemory.Level.PAL, "tv_call");
        if (friend != null && friend.distanceToSqr(nanny) < 144 && level.getBlockEntity(spot) instanceof TvBlock.Entity tv && tv.video.isEmpty()) {
            Story.today(friend, "tv_call");
            nanny.sayRandom(friend, "chore_tv");
            TvBlock.Start.send(friend, spot);
        }
    }

    private void serve() {
        servedDay = day();
        Story.set(player, "breakfast");
        DiaperLogic.give(player, nanny.getStyle().breakfast());
        nanny.say(player, net.minecraft.network.chat.Component.translatable("nanny.iamababymod.breakfast." + nanny.getStyle().id()));
        nanny.act(Action.PAT, 30);
        nanny.feel(Mood.HAPPY, 100);
        nanny.chatTrust(player, 1);
        player.serverLevel().sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.8, player.getZ(), 4, 0.4, 0.2, 0.4, 0);
        step = Step.NONE;
    }

    private void walk() {
        if (sister != null && (!sister.isAlive() || !sister.isFree())) {
            step = Step.NONE;
            return;
        }
        Vec3 to = sister != null ? sister.position() : Vec3.atBottomCenterOf(spot);
        boolean stuck = ticks > 40 && ticks % 10 == 0 && nanny.getNavigation().isDone(); // дальше не пройти: полюбуется отсюда
        if (work == 0 && !reach(to, sister != null ? 4 : 3, 0.5) && !stuck) {
            return;
        }
        nanny.getNavigation().stop();
        nanny.getLookControl().setLookAt(to.x, to.y + (sister != null ? 1.5 : 0.4), to.z);
        work++;
        ServerLevel level = (ServerLevel) nanny.level();
        if (sister != null) { // шепчутся и хихикают по очереди
            sister.getNavigation().stop();
            sister.getLookControl().setLookAt(nanny, 30, 30);
            boolean mine = work / 25 % 2 == 0;
            (mine ? nanny : sister).act(work > 60 ? Action.GIGGLE : Action.TALK, 6);
            if (work % 25 == 1) {
                NannyEntity who = mine ? nanny : sister;
                level.sendParticles(ParticleTypes.NOTE, who.getX(), who.getY() + 2.1, who.getZ(), 1, 0.2, 0, 0.2, 1);
            }
        } else if (level.getBlockState(spot).is(BlockTags.FLOWERS)) {
            nanny.act(Action.BOW, 6); // наклонилась понюхать
            if (work % 30 == 10) {
                level.sendParticles(ParticleTypes.CHERRY_LEAVES, to.x, to.y + 0.7, to.z, 4, 0.2, 0.1, 0.2, 0);
            }
        } else if (work == 1 && nanny.getRandom().nextBoolean()) {
            nanny.act(Action.STRETCH, 45);
        }
        if (work >= LOOK) {
            together(level);
            step = Step.NONE;
        }
    }

    /** Кто всю дорогу был рядом, тот гулял вместе с няней. */
    private void together(ServerLevel level) {
        for (ServerPlayer p : level.getPlayers(p -> p.isAlive() && p.distanceToSqr(nanny) < 64 && !nanny.isAngryAt(p) && nanny.memory(p).level().atLeast(NannyMemory.Level.PAL))) {
            boolean first = Story.daysAgo(p, "walk") != 0;
            Story.set(p, "walk");
            if (first) {
                nanny.feel(Mood.HAPPY, 100);
                nanny.sayRandom(p, "routine_together");
                nanny.chatTrust(p, 1);
                if (level.getBlockState(spot).is(BlockTags.SMALL_FLOWERS)) {
                    DiaperLogic.give(p, new ItemStack(level.getBlockState(spot).getBlock()));
                }
            }
        }
    }

    @Override
    public void stop() {
        if (work > 0 && (step == Step.KITCHEN || step == Step.CHORE && work >= 12 && HomeBlock.kindAt(nanny.level(), spot) != HomeBlock.Kind.LAMP
                && HomeBlock.kindAt(nanny.level(), spot) != HomeBlock.Kind.WASHER)) { // отвлекли: плиту и воду без присмотра не оставляем
            turn(false);
        }
        if (step == Step.KITCHEN || step == Step.SERVE || holding || nanny.getMainHandItem().is(Items.BOWL) || nanny.getMainHandItem().is(nanny.getStyle().breakfast().getItem())) {
            nanny.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
        holding = false;
        boolean walked = step == Step.WALK || sister != null || spot != null && hour() >= BREAKFAST_END;
        next = nanny.level().getGameTime() + (walked ? 300 + nanny.getRandom().nextInt(500) : 30);
        step = Step.NONE;
        player = null;
        sister = null;
        nanny.getNavigation().stop();
    }
}
