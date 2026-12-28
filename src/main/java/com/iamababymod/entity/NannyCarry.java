package com.iamababymod.entity;

import com.iamababymod.MyMod;
import com.iamababymod.block.RockerBlock;
import com.iamababymod.diaper.DiaperData;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.DreamLand;
import com.iamababymod.diaper.PacifierLogic;
import com.iamababymod.diaper.Phrases;
import com.iamababymod.diaper.SwaddleLogic;
import com.iamababymod.entity.NannyEntity.Action;
import com.iamababymod.entity.NannyEntity.Mood;
import com.iamababymod.item.SwaddleItem;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Рулетик на ручках. Няня пеленает, вяжет бантик, берёт на руки и спрашивает, удобно ли. Через минуту даёт соску, через две
 * укачивает. Попросили поносить подольше: не укачивает, а занимается делами одной рукой, гуляет и дерётся.
 */
public class NannyCarry {
    private enum Step { IDLE, COMING, WRAP, BOW, HOLD, ROCK, HUSH, LAY }

    private enum Chore { NONE, WALK, WORK, RATTLE, ADJUST }

    public static final int PACIFIER = DiaperLogic.MINUTE, ROCK = 2 * DiaperLogic.MINUTE;
    /** Как далеко няня понесёт укладывать: на прогулке она успевает отойти от качалки. */
    private static final int FAR = 24;
    private static final int WRAP_TICKS = 40, BOW_TICKS = 34, ASLEEP = 460, NAP = 900, LINE = 110;
    /** Одной рукой вдвое медленнее. */
    private static final int WORK_TICKS = 80;
    private static final double SPEED = 0.42;

    private final NannyEntity nanny;
    private Step step = Step.IDLE;
    private Chore chore = Chore.NONE;
    @Nullable
    private ServerPlayer baby;
    @Nullable
    private BlockPos spot;
    @Nullable
    private Animal animal;
    private int ticks, held, choreTicks, work, rest;
    private boolean longer, fed, asked, dream;
    private long nextWord;

    NannyCarry(NannyEntity nanny) {
        this.nanny = nanny;
    }

    public boolean active() {
        return step != Step.IDLE;
    }

    /** Кого несёт на руках. */
    @Nullable
    public ServerPlayer baby() {
        return baby != null && baby.getVehicle() == nanny ? baby : null;
    }

    /** Для автотестов и показа. */
    public String state() {
        return step == Step.HOLD ? "HOLD_" + chore : step.name();
    }

    public void chore(String name) {
        done(0);
        rest = choreTicks = work = 0;
        chore = Chore.valueOf(name);
        if (chore == Chore.WORK && !findWork()) {
            chore = Chore.NONE;
        }
    }

    /** Для показа: баюкает или спит уже почти сколько нужно. */
    public void hurry() {
        ticks = (step == Step.HUSH ? NAP : ASLEEP) - 5;
    }

    public void skip(int to) {
        held = to;
    }

    /** Игрок сам попросил. Если он уже закутан, остаётся бантик и ручки. */
    public void begin(ServerPlayer player) {
        baby = player;
        go(Step.COMING);
        held = 0;
        longer = fed = asked = false;
        chore = Chore.NONE;
        nanny.feel(Mood.HAPPY, 100);
    }

    /** Взять уже готовый рулетик, без расспросов: после сна. */
    public void take(ServerPlayer player) {
        begin(player);
        asked = longer = fed = true;
        pickUp();
    }

    private void go(Step to) {
        step = to;
        ticks = 0;
        dream = false;
    }

    public void stop() {
        ServerPlayer who = baby();
        step = Step.IDLE;
        chore = Chore.NONE;
        baby = null;
        spot = null;
        animal = null;
        if (who != null) {
            SwaddleLogic.letGo(who);
        }
        if (nanny.getAction() == Action.TIE || nanny.getAction() == Action.CARRY || nanny.getAction() == Action.ROCK || nanny.getAction() == Action.HUSH) {
            nanny.act(Action.NONE, 0);
        }
    }

    /** Зовётся и во время боя: выпавшего рулетика няня не держит. */
    void check() {
        if (step == Step.IDLE) {
            if (nanny.isVehicle()) {
                nanny.ejectPassengers();
            }
            return;
        }
        boolean arms = step.ordinal() >= Step.HOLD.ordinal();
        if (baby == null || baby.isRemoved() || !baby.isAlive() || baby.isSpectator() || baby.level() != nanny.level() || nanny.isAngryAt(baby)
                || arms && (baby.getVehicle() != nanny || !SwaddleLogic.wrapped(baby)) || !arms && baby.distanceToSqr(nanny) > 256) {
            boolean ran = arms && baby != null && !baby.isRemoved() && baby.level() == nanny.level() && !SwaddleLogic.wrapped(baby);
            ServerPlayer who = baby;
            stop();
            if (ran) {
                nanny.act(Action.GIGGLE, 40);
                nanny.sayRandom(who, "nanny_carry_out");
            }
        }
    }

    void tick() {
        if (step == Step.IDLE) {
            return;
        }
        ticks++;
        switch (step) {
            case COMING -> come();
            case WRAP -> wrap();
            case BOW -> tie();
            case HOLD -> hold();
            case ROCK -> rock();
            case HUSH -> hush();
            case LAY -> lay();
            default -> { }
        }
    }

    // ---- Рулетик ----

    private void come() {
        nanny.getLookControl().setLookAt(baby, 30, 30);
        if (nanny.distanceToSqr(baby) < 3.2 || ticks > 80 && nanny.distanceToSqr(baby) < 16) {
            nanny.getNavigation().stop();
            go(SwaddleLogic.wrapped(baby) ? Step.BOW : Step.WRAP);
        } else if (ticks > 200) {
            stop();
        } else if (ticks % 10 == 1) {
            nanny.getNavigation().moveTo(baby, 0.75);
        }
    }

    /** Ребёнок отбежал: значит, передумал или играет. Догонит, если недалеко. */
    private boolean near() {
        nanny.getNavigation().stop();
        nanny.getLookControl().setLookAt(baby, 30, 30);
        if (nanny.distanceToSqr(baby) > 9) {
            go(Step.COMING);
            return false;
        }
        nanny.act(Action.TIE, 6);
        return true;
    }

    private void wrap() {
        if (!near()) {
            return;
        }
        if (ticks == 1) {
            DiaperLogic.play(baby, MyMod.SOUND_WRAP.get(), 0.9F, 1);
        }
        if (ticks >= WRAP_TICKS) {
            SwaddleItem.Kind kind = SwaddleLogic.forNanny(nanny, baby);
            if (kind == null || !SwaddleLogic.wrap(baby, kind)) {
                stop();
                return;
            }
            Story.set(baby, "swaddle_nanny");
            go(Step.BOW);
        }
    }

    private void tie() {
        if (!SwaddleLogic.wrapped(baby)) { // выпутался раньше бантика
            stop();
            return;
        }
        if (!near()) {
            return;
        }
        if (ticks % 12 == 4) {
            DiaperLogic.play(baby, MyMod.SOUND_FUSS.get(), 0.4F, 1.2F);
        }
        if (ticks >= BOW_TICKS || DiaperLogic.data(baby).swaddleBow) {
            SwaddleLogic.bow(baby);
            pickUp();
        }
    }

    private void pickUp() {
        ServerPlayer who = baby;
        SwaddleLogic.letGo(who);
        if (!who.startRiding(nanny, true)) {
            stop();
            return;
        }
        go(Step.HOLD);
        rest = 30;
        nanny.act(Action.CARRY, 10);
        nanny.feel(Mood.HAPPY, 100);
        Story.set(who, "carried");
        if (!asked) {
            asked = true;
            nanny.invite(who, "sw_comfy");
        }
    }

    // ---- На ручках ----

    /** Ответ на «удобно?» и поздние просьбы. */
    public void answer(boolean carryLonger) {
        longer = carryLonger;
        if (step == Step.ROCK && longer) {
            go(Step.HOLD);
        }
    }

    public void rockNow() {
        if (step == Step.HOLD) {
            longer = false;
            startRock();
        }
    }

    public void down() {
        if (baby() != null) {
            spot = place();
            go(Step.LAY);
        }
    }

    private void hold() {
        if (ticks == 12) { // после игровой подсказки «Shift, чтобы спешиться»
            DiaperLogic.say(baby, Phrases.random("carry_hint", baby.getRandom()));
        }
        if (nanny.isTalkingWith(baby)) {
            nanny.getNavigation().stop();
            if (nanny.getAction() == Action.NONE) {
                nanny.act(Action.CARRY, 6);
            }
            return;
        }
        nanny.finishPhrase(); // говорит на ходу
        held++;
        if (!fed && held >= PACIFIER) {
            fed = true;
            pacifier();
        }
        if (!longer && held >= ROCK) {
            startRock();
            return;
        }
        if (rest > 0) {
            rest--;
            keep();
            return;
        }
        if (chore == Chore.NONE) {
            choose();
        }
        choreTicks++;
        switch (chore) {
            case WALK -> {
                keep();
                if (choreTicks > 20 && nanny.getNavigation().isDone() || choreTicks > 240) {
                    done(40);
                }
            }
            case WORK -> work();
            case RATTLE -> {
                nanny.act(Action.RATTLE, 5);
                if (choreTicks % 9 == 1) {
                    nanny.playSound(MyMod.SOUND_RATTLE.get(), 0.6F, 0.95F + nanny.getRandom().nextFloat() * 0.25F);
                }
                if (choreTicks == 1) {
                    word("nanny_rattle");
                }
                if (choreTicks >= 70) {
                    Story.set(baby, "rattled");
                    done(30);
                }
            }
            case ADJUST -> {
                nanny.act(Action.TIE, 5);
                if (choreTicks == 1) {
                    DiaperLogic.play(baby, MyMod.SOUND_FUSS.get(), 0.5F, 1);
                    word("nanny_carry_adjust");
                }
                if (choreTicks >= 40) {
                    done(30);
                }
            }
            default -> { }
        }
    }

    private void keep() {
        if (nanny.getAction() == Action.NONE || nanny.getAction() == Action.CARRY) {
            nanny.act(Action.CARRY, 6);
        }
    }

    private void done(int pause) {
        chore = Chore.NONE;
        spot = null;
        animal = null;
        rest = pause + nanny.getRandom().nextInt(60);
        nanny.getNavigation().stop();
    }

    /** Говорит не чаще раза в полминуты: на ручках хорошо и помолчать. */
    private void word(String key) {
        long now = nanny.level().getGameTime();
        if (now >= nextWord) {
            nextWord = now + 600;
            nanny.sayRandom(baby, key);
        }
    }

    private boolean home() {
        return nanny.home() != null && nanny.blockPosition().closerThan(nanny.home(), 24);
    }

    private void choose() {
        choreTicks = work = 0;
        int roll = nanny.getRandom().nextInt(10);
        if (roll == 0) {
            chore = Chore.RATTLE;
        } else if (roll == 1) {
            chore = Chore.ADJUST;
        } else if (longer && roll < 7 && home() && findWork()) {
            chore = Chore.WORK;
            word("nanny_carry_work");
        } else {
            chore = Chore.WALK;
            Vec3 to = nanny.home() != null && !nanny.follows() && !nanny.blockPosition().closerThan(nanny.home(), 20)
                    ? LandRandomPos.getPosTowards(nanny, 12, 5, nanny.home().getCenter()) : LandRandomPos.getPos(nanny, 10, 4);
            if (to != null) {
                nanny.getNavigation().moveTo(to.x, to.y, to.z, SPEED);
            }
            word("nanny_carry_walk");
        }
    }

    /** Грядки, печка, сундуки, зверята: что найдётся рядом с домом. */
    private boolean findWork() {
        List<BlockPos> spots = new ArrayList<>();
        BlockPos at = nanny.home();
        boolean may = nanny.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-10, -3, -10), at.offset(10, 4, 10))) {
            BlockState state = nanny.level().getBlockState(pos);
            Block b = state.getBlock();
            if (b instanceof AbstractFurnaceBlock || b instanceof CampfireBlock || b instanceof CraftingTableBlock || b instanceof ChestBlock || b instanceof BarrelBlock
                    || may && b instanceof CropBlock crop && !crop.isMaxAge(state)) {
                spots.add(pos.immutable());
            }
        }
        List<Animal> animals = nanny.level().getEntitiesOfClass(Animal.class, nanny.getBoundingBox().inflate(10, 3, 10), a -> a.isAlive() && nanny.hasLineOfSight(a));
        if (!animals.isEmpty() && (spots.isEmpty() || nanny.getRandom().nextInt(4) == 0)) {
            animal = animals.get(nanny.getRandom().nextInt(animals.size()));
        } else if (!spots.isEmpty()) {
            spot = spots.get(nanny.getRandom().nextInt(spots.size()));
        }
        return animal != null || spot != null;
    }

    private void work() {
        if (animal != null && !animal.isAlive() || choreTicks > 400) {
            done(20);
            return;
        }
        Vec3 to = animal != null ? animal.position() : spot.getBottomCenter();
        nanny.getLookControl().setLookAt(to.x, to.y + 0.5, to.z);
        if (work == 0 && nanny.distanceToSqr(to) > 5) {
            keep();
            if (choreTicks % 10 == 1) {
                nanny.getNavigation().moveTo(to.x, to.y, to.z, SPEED);
            }
            if (choreTicks > 60 && nanny.getNavigation().isDone()) { // не подойти
                done(20);
            }
            return;
        }
        nanny.getNavigation().stop();
        nanny.act(Action.WORK, 6);
        ServerLevel level = (ServerLevel) nanny.level();
        BlockState state = animal != null ? null : level.getBlockState(spot);
        boolean crop = state != null && state.getBlock() instanceof CropBlock;
        if (work % 8 == 0) {
            level.sendParticles(crop ? ParticleTypes.SPLASH : ParticleTypes.HAPPY_VILLAGER, to.x, to.y + (animal != null || crop ? 0.6 : 1.1), to.z, 3, 0.25, 0.1, 0.25, 0.02);
        }
        if (++work < WORK_TICKS) {
            return;
        }
        if (animal != null) {
            animal.heal(2);
            level.sendParticles(ParticleTypes.HEART, animal.getX(), animal.getY() + 1, animal.getZ(), 3, 0.3, 0.2, 0.3, 0.02);
            nanny.playSound(SoundEvents.GENERIC_EAT, 0.4F, 1.3F);
        } else if (crop) {
            CropBlock block = (CropBlock) state.getBlock();
            if (!block.isMaxAge(state)) {
                level.setBlock(spot, block.getStateForAge(block.getAge(state) + 1), Block.UPDATE_CLIENTS);
            }
            nanny.playSound(SoundEvents.BUCKET_EMPTY, 0.4F, 1.4F);
        } else {
            nanny.playSound(state.getBlock() instanceof ChestBlock ? SoundEvents.CHEST_CLOSE : SoundEvents.NOTE_BLOCK_BELL.value(), 0.4F, 1.5F);
        }
        nanny.feel(Mood.HAPPY, 60);
        Story.set(baby, "carried_chore");
        done(30);
    }

    /** Соска: своя из рюкзака, а нет своей, няня достанет из кармашка. */
    private void pacifier() {
        DiaperData d = DiaperLogic.data(baby);
        if (d.pacifier) {
            return;
        }
        ItemStack own = ItemStack.EMPTY;
        for (ItemStack stack : baby.getInventory().items) {
            if (stack.is(MyMod.PACIFIER)) {
                own = stack;
                break;
            }
        }
        PacifierLogic.putIn(baby, own.isEmpty() ? NannyShop.hero(MyMod.PACIFIER.get(), nanny.getRandom()) : own);
        nanny.sayRandom(baby, "nanny_carry_pacifier");
    }

    // ---- Баю-бай ----

    private void startRock() {
        nanny.getNavigation().stop();
        chore = Chore.NONE;
        go(Step.ROCK);
        nanny.sayRandom(baby, "nanny_carry_rock");
        if (!fed) {
            fed = true;
            pacifier();
        }
    }

    private void rock() {
        nanny.getNavigation().stop();
        if (nanny.isTalkingWith(baby)) {
            ticks--;
            return;
        }
        nanny.act(Action.ROCK, 6);
        if (ticks % 130 == 30) {
            nanny.playSound(MyMod.SOUND_HUM.get(), 0.9F, 1);
        }
        if (ticks % LINE == 40) {
            DiaperLogic.say(baby, Phrases.get("nanny_song_3", ticks / LINE % 4 + 1));
        }
        if (ticks % 30 == 0) {
            ((ServerLevel) nanny.level()).sendParticles(ParticleTypes.NOTE, nanny.getX(), nanny.getY() + 2.1, nanny.getZ(), 1, 0.3, 0.1, 0.3, 1);
        }
        if (ticks < ASLEEP) {
            return;
        }
        if (dream) { // глазки уже закрываются
            if (ticks >= ASLEEP + DreamLand.EYES) {
                dream = false;
                DreamLand.enter(baby);
            }
            return;
        }
        Story.set(baby, "carried_sleep");
        int missing = DreamLand.missing(baby, DreamLand.teddy(baby), true);
        if (DreamLand.chosen(baby, missing)) {
            dream = true;
            ticks = ASLEEP;
            DreamLand.closeEyes(baby, DreamLand.EYES);
            return;
        }
        go(Step.HUSH);
    }

    /** Спит на руках. Сон лечит и засчитывается как отдых; разбудить может только он сам. */
    private void hush() {
        nanny.getNavigation().stop();
        nanny.act(Action.HUSH, 6);
        if (ticks % 100 == 0) {
            baby.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 110, 1, true, false, true));
            ((ServerLevel) nanny.level()).sendParticles(ParticleTypes.NOTE, nanny.getX(), nanny.getY() + 2.1, nanny.getZ(), 1, 0.3, 0.1, 0.3, 1);
        }
        if (ticks >= NAP) {
            rested();
            down();
        }
    }

    private void rested() {
        baby.resetStat(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.TIME_SINCE_REST));
        baby.removeEffect(MyMod.DROWSY);
    }

    public boolean asleep() {
        return step == Step.HUSH;
    }

    /** Проснулся: дальше просто носит. */
    public void wake() {
        if (step == Step.HUSH) {
            if (ticks > 100) {
                rested();
            }
            longer = true;
            rest = 40;
            go(Step.HOLD);
            nanny.sayRandom(baby, "nanny_carry_woke");
        }
    }

    // ---- Уложить ----

    /** Кроватка ночью, качалка или коляска рядом. null — некуда, просто поставит на ножки. */
    @Nullable
    private BlockPos place() {
        BlockPos at = nanny.blockPosition(), best = null;
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-FAR, -4, -FAR), at.offset(FAR, 4, FAR))) {
            if (suits(pos) && (best == null || pos.distSqr(at) < best.distSqr(at))) {
                best = pos.immutable();
            }
        }
        StrollerEntity near = stroller(at, FAR);
        return near != null && (best == null || near.blockPosition().distSqr(at) < best.distSqr(at)) ? near.blockPosition() : best;
    }

    private boolean suits(BlockPos pos) {
        BlockState state = nanny.level().getBlockState(pos);
        if (state.getBlock() instanceof BedBlock) {
            return !nanny.level().isDay() && !state.getValue(BedBlock.OCCUPIED) && nanny.level().dimensionType().bedWorks();
        }
        return state.getBlock() instanceof RockerBlock && nanny.level().getEntitiesOfClass(SeatEntity.class, new net.minecraft.world.phys.AABB(pos)).isEmpty();
    }

    @Nullable
    private StrollerEntity stroller(BlockPos at, int radius) {
        return nanny.level().getEntitiesOfClass(StrollerEntity.class, new net.minecraft.world.phys.AABB(at).inflate(radius), s -> !s.isVehicle() && !s.hasPusher()).stream()
                .min(java.util.Comparator.comparingDouble(nanny::distanceToSqr)).orElse(null);
    }

    private void lay() {
        keep();
        if (spot != null && nanny.distanceToSqr(spot.getBottomCenter()) > 4.5 && ticks < 600) {
            if (ticks % 10 == 1) {
                nanny.getNavigation().moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, SPEED);
            }
            return;
        }
        nanny.getNavigation().stop();
        ServerPlayer who = baby;
        BlockPos to = spot != null && nanny.distanceToSqr(spot.getBottomCenter()) < 9 ? spot : null;
        pacifier(); // уложила в пелёнке — значит, и соску дала
        stop();
        boolean lies = false;
        if (to != null) {
            BlockState state = nanny.level().getBlockState(to);
            StrollerEntity stroller = stroller(to, 1);
            if (state.getBlock() instanceof BedBlock && suits(to)) {
                BlockPos head = state.getValue(BedBlock.PART) == net.minecraft.world.level.block.state.properties.BedPart.HEAD ? to : to.relative(state.getValue(BedBlock.FACING));
                lies = who.startSleepInBed(head).right().isPresent();
            } else if (suits(to)) {
                lies = SeatEntity.sit(who, to, state);
            } else if (stroller != null) {
                lies = who.startRiding(stroller, true);
            }
        }
        nanny.act(Action.PAT, 40);
        nanny.feel(Mood.HAPPY, 80);
        nanny.sayRandom(who, lies ? "nanny_carry_laid" : "nanny_carry_down");
    }
}
