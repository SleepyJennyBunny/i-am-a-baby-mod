package com.iamababymod.entity;

import com.iamababymod.MyMod;
import com.iamababymod.block.DollhouseBlock;
import com.iamababymod.block.FridgeBlock;
import com.iamababymod.block.PlaypenBlock;
import com.iamababymod.diaper.Album;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.Drawing;
import com.iamababymod.diaper.DreamLand;
import com.iamababymod.diaper.Milestones;
import com.iamababymod.entity.NannyEntity.Action;
import com.iamababymod.entity.NannyEntity.Mood;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Милые мелочи: погремушка, телефон, качели и альбом на двоих. */
@SuppressWarnings("resource")
public class NannyPlay {
    public enum Scene { NONE, RATTLE, PHOTO }

    private enum Step { IDLE, GO, SCENE, SWING, ALBUM, HANG, SLED, SONG, DOLLS, FACES }

    private static final int RATTLE_TICKS = 70, PHOTO_TICKS = 62, FLASH = 34, WAIT = 1200, ALBUM_LIMIT = 6000, SONG_TICKS = 220;

    private final NannyEntity nanny;
    private Step step = Step.IDLE;
    private Scene scene = Scene.NONE;
    @Nullable
    private ServerPlayer player;
    /** Кого просили сфотографировать и до какого времени ждём удобной минутки. */
    @Nullable
    private ServerPlayer model;
    private long modelUntil, nextRattle;
    private int ticks, sceneTicks;
    private long nextCheer, nextSled;
    @Nullable
    private Vec3 goal;
    /** Подаренный рисунок ждёт в кармашке, пока няня не дойдёт до холодильника. */
    @Nullable
    private Drawing art;
    @Nullable
    private UUID artist;
    @Nullable
    private BlockPos fridge;
    private boolean ownFridge;
    /** Песенка у качалки закончится Страной снов. */
    private boolean dream;
    private int turnAt;

    NannyPlay(NannyEntity nanny) {
        this.nanny = nanny;
        nextRattle = 400 + nanny.getRandom().nextInt(800);
    }

    public boolean active() {
        return step != Step.IDLE;
    }

    /** Заводит сцену в альбоме: снимок уже записан, осталось достать телефон. */
    public void photograph(ServerPlayer who) {
        model = who;
        modelUntil = nanny.level().getGameTime() + WAIT;
    }

    /** Что няня хочет сделать для этого игрока прямо сейчас. */
    Scene wish(ServerPlayer who) {
        if (model == who) {
            return Scene.PHOTO;
        }
        return nanny.level().getGameTime() >= nextRattle && !nanny.isKeter() && !nanny.isAngryAt(who)
                && nanny.memory(who).level().atLeast(NannyMemory.Level.PAL) ? Scene.RATTLE : Scene.NONE;
    }

    public void rattleSoon() {
        nextRattle = 0;
    }

    /** Снимок уже сделан, второй раз доставать телефон незачем. */
    void forget() {
        model = null;
    }

    void stop() {
        if (active()) {
            if (player != null && player.getVehicle() instanceof SledEntity sled && sled.puller() == nanny) {
                sled.setPuller(null);
            }
            if (step == Step.HANG) {
                nanny.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            }
            step = Step.IDLE;
            scene = Scene.NONE;
            player = null;
            nanny.act(Action.NONE, 0);
        }
    }

    void tick() {
        if (model != null && (model.isRemoved() || nanny.level().getGameTime() > modelUntil || model.level() != nanny.level())) {
            model = null;
        }
        if (step == Step.IDLE && nanny.tickCount % 5 == 0 && !nanny.isKeter() && nanny.isIdle()) {
            cheer();
        }
        if (step == Step.IDLE) {
            if (nanny.tickCount % 10 == 0 && nanny.isFree()) {
                look();
                if (step == Step.IDLE && art != null && nanny.tickCount % 40 == 0) {
                    findFridge();
                }
            }
            return;
        }
        ticks++;
        if (step == Step.HANG) {
            hang();
            return;
        }
        if (player == null || player.isRemoved() || !player.isAlive() || player.level() != nanny.level() || nanny.isAngryAt(player) || nanny.distanceToSqr(player) > 200) {
            stop();
            return;
        }
        switch (step) {
            case GO -> go();
            case SCENE -> {
                nanny.getNavigation().stop();
                if (!perform(player)) {
                    stop();
                }
            }
            case SWING -> swing();
            case ALBUM -> album();
            case SLED -> sled();
            case SONG -> song();
            case DOLLS -> dolls();
            case FACES -> faces();
            default -> { }
        }
    }

    private void look() {
        if (model != null && nanny.distanceToSqr(model) < 144 && nanny.hasLineOfSight(model) && !NannyHide.hidden(model)) {
            start(model, Scene.PHOTO);
            step = Step.SCENE;
            return;
        }
        for (ServerPlayer who : ((ServerLevel) nanny.level()).getPlayers(p -> p.isAlive() && !p.isSpectator() && p.distanceToSqr(nanny) < 100 && !nanny.isAngryAt(p))) {
            if (who.getVehicle() instanceof SeatEntity seat && seat.swinging() && nanny.memory(who).level() != NannyMemory.Level.STRANGER
                    && nanny.level().getEntitiesOfClass(NannyEntity.class, seat.getBoundingBox().inflate(12), n -> n != nanny && n.play().step == Step.SWING && n.play().player == who).isEmpty()) {
                player = who;
                step = Step.SWING;
                ticks = 0;
                nanny.sayRandom(who, "nanny_swing_come");
                return;
            }
            if (who.getVehicle() instanceof SledEntity sled && sled.still() > 60 && sled.slick() && sled.puller() == null && nanny.level().getGameTime() >= nextSled
                    && !nanny.isKeter() && nanny.memory(who).level().atLeast(NannyMemory.Level.PAL)) {
                player = who;
                step = Step.SLED;
                ticks = 0;
                goal = null;
                sled.setPuller(nanny);
                nanny.sayRandom(who, "nanny_sled_come");
                return;
            }
            if (DollhouseBlock.playing(who) instanceof DollhouseBlock.Entity house && !nanny.isKeter() && nanny.memory(who).level().atLeast(NannyMemory.Level.PAL)
                    && nanny.level().getEntitiesOfClass(NannyEntity.class, who.getBoundingBox().inflate(12), n -> n != nanny && n.play().step == Step.DOLLS && n.play().player == who).isEmpty()) {
                player = who;
                step = Step.DOLLS;
                ticks = 0;
                turnAt = 60;
                nanny.sayRandom(who, "nanny_doll_come");
                return;
            }
            if (playing(who) && wish(who) == Scene.RATTLE) {
                start(who, Scene.RATTLE);
                step = Step.GO;
                return;
            }
        }
    }

    /** Сидит в прыгунках, стульчике, качалке или возится в манеже. */
    private static boolean playing(ServerPlayer who) {
        return who.getVehicle() instanceof SeatEntity seat ? !seat.sliding() && !seat.swinging()
                : who.level().getBlockState(who.blockPosition()).getBlock() instanceof PlaypenBlock;
    }

    private void start(ServerPlayer who, Scene what) {
        player = who;
        ticks = 0;
        begin(what);
    }

    /** Коляска зовёт это сама: там няня сперва выходит вперёд. */
    void begin(Scene what) {
        scene = what;
        sceneTicks = 0;
    }

    /** Подойти к личику. */
    private void go() {
        nanny.getLookControl().setLookAt(player, 30, 30);
        if (!playing(player)) {
            stop();
            return;
        }
        boolean seated = player.getVehicle() instanceof SeatEntity;
        Vec3 to = seated ? player.getVehicle().position().add(Vec3.directionFromRotation(0, player.getVehicle().getYRot()).scale(1.9)) : player.position();
        double far = nanny.position().distanceToSqr(to);
        if (far < (seated ? 0.7 : 7)) {
            step = Step.SCENE;
        } else if (ticks > 140 || ticks > 30 && nanny.getNavigation().isDone()) {
            if (nanny.distanceToSqr(player) < 14) {
                step = Step.SCENE;
            } else { // не подойти, попробует в другой раз
                later();
                stop();
            }
        } else if (ticks % 15 == 1) {
            nanny.getNavigation().moveTo(to.x, to.y, to.z, 0.6);
        }
    }

    private void later() {
        nextRattle = nanny.level().getGameTime() + 1800 + nanny.getRandom().nextInt(2400);
    }

    /** Один тик сцены; false — закончилась. */
    boolean perform(ServerPlayer who) {
        ServerLevel level = (ServerLevel) nanny.level();
        int t = ++sceneTicks;
        nanny.getLookControl().setLookAt(who, 60, 60);
        Vec3 way = who.position().subtract(nanny.position());
        nanny.setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
        nanny.yBodyRot = nanny.getYRot();
        if (scene == Scene.RATTLE) {
            nanny.act(Action.RATTLE, 5);
            if (t == 1) {
                later();
                nanny.feel(Mood.HAPPY, RATTLE_TICKS);
                nanny.sayRandom(who, "nanny_rattle");
            }
            if (t % 7 == 3) {
                nanny.playSound(MyMod.SOUND_RATTLE.get(), 0.7F, 0.95F + nanny.getRandom().nextFloat() * 0.25F);
                Vec3 near = nanny.getEyePosition().lerp(who.getEyePosition(), 0.55);
                level.sendParticles(ParticleTypes.NOTE, near.x, near.y + 0.3, near.z, 1, 0.25, 0.1, 0.25, 1);
            }
            if (t >= RATTLE_TICKS) {
                Story.set(who, "rattled");
                return false;
            }
            return true;
        }
        nanny.act(Action.PHONE, 5);
        if (t == 1) {
            model = null;
            nanny.playSound(MyMod.SOUND_SMILE.get(), 0.9F, 1);
            nanny.sayRandom(who, "nanny_photo");
        }
        if (t == FLASH) {
            nanny.playSound(SoundEvents.SPYGLASS_USE, 1, 1.7F);
            nanny.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.4F, 1.9F);
            Vec3 at = nanny.getEyePosition().add(nanny.getLookAngle().scale(0.7));
            level.sendParticles(ParticleTypes.FLASH, at.x, at.y, at.z, 1, 0, 0, 0, 0);
            nanny.feel(Mood.HAPPY, 60);
            Story.set(who, "photo");
            who.displayClientMessage(Component.translatable("message.iamababymod.album_new"), true);
            if (!Story.has(who, "album_given")) {
                Story.set(who, "album_given");
                DiaperLogic.give(who, new ItemStack(MyMod.ALBUM.get()));
                nanny.sayRandom(who, "nanny_album_gift");
            }
        }
        return t < PHOTO_TICKS;
    }

    // ---- Рожицы у коврика ----

    private static final Mood[] FACES = {Mood.TONGUE, Mood.CHEEKS, Mood.CROSSED, Mood.KISS};
    private static final int FACE = 26;

    /** Коврик короткий, поэтому няня бежит к нему сразу. */
    private void cheer() {
        for (ServerPlayer who : ((ServerLevel) nanny.level()).getPlayers(p -> DiaperLogic.data(p).matTicks > 50 && p.distanceToSqr(nanny) < 144 && !nanny.isAngryAt(p))) {
            if (nanny.memory(who).level().atLeast(NannyMemory.Level.PAL)
                    && nanny.level().getEntitiesOfClass(NannyEntity.class, who.getBoundingBox().inflate(12), n -> n != nanny && n.play().step == Step.FACES && n.play().player == who).isEmpty()) {
                player = who;
                step = Step.FACES;
                nanny.finishPhrase();
                ticks = sceneTicks = 0;
                nanny.sayRandom(who, "nanny_mat");
                return;
            }
        }
    }

    /** Игрок возится на коврике сам, а няня рядом смешит: ку-ку, рожица, погремушка. */
    private void faces() {
        nanny.getLookControl().setLookAt(player, 60, 60);
        if (DiaperLogic.data(player).matTicks == 0) {
            boolean done = DiaperLogic.data(player).worn && !DiaperLogic.data(player).used;
            if (done && sceneTicks > 0) {
                nanny.sayRandom(player, "nanny_mat_done");
                Story.set(player, "mat_faces");
            }
            stop();
            nanny.feel(Mood.HAPPY, 60);
            nanny.act(Action.GIGGLE, 40);
            return;
        }
        // Встаёт в ногах коврика, лицом к игроку и камере
        BlockPos mat = DiaperLogic.data(player).matPos;
        var state = nanny.level().getBlockState(mat);
        Vec3 spot = mat.getBottomCenter();
        if (state.hasProperty(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING)) {
            spot = spot.subtract(Vec3.atLowerCornerOf(state.getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING).getNormal()).scale(1.9));
        }
        if (sceneTicks == 0 && nanny.position().distanceToSqr(spot) > 0.35 && ticks < 45) {
            if (nanny.position().distanceToSqr(spot) < 3) {
                nanny.getNavigation().stop();
                nanny.getMoveControl().setWantedPosition(spot.x, spot.y, spot.z, 0.9);
            } else if (ticks % 8 == 1) {
                nanny.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.1);
            }
            return;
        }
        nanny.getNavigation().stop();
        Vec3 way = player.position().subtract(nanny.position());
        nanny.setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
        nanny.yBodyRot = nanny.getYRot();
        int t = sceneTicks++ % FACE, turn = sceneTicks / FACE;
        if (turn % 3 == 2) {
            if (t % 7 == 3) {
                nanny.playSound(MyMod.SOUND_RATTLE.get(), 0.6F, 1 + nanny.getRandom().nextFloat() * 0.2F);
            }
            nanny.act(Action.RATTLE, 5);
        } else if (t < 11) { // ладошки у лица
            nanny.feel(Mood.HAPPY, 5);
            nanny.act(Action.PEEK, 3);
        }
        if (t == 11) {
            nanny.feel(FACES[turn % FACES.length], FACE - 11);
            nanny.playSound(SoundEvents.ITEM_PICKUP, 0.5F, 0.7F + turn % 4 * 0.2F);
            Vec3 near = nanny.getEyePosition();
            ((ServerLevel) nanny.level()).sendParticles(ParticleTypes.NOTE, near.x, near.y + 0.5, near.z, 1, 0.2, 0.1, 0.2, 1);
        }
    }

    // ---- Качели ----

    /** Стоит за качелями и подталкивает каждый раз, когда они возвращаются. */
    private void swing() {
        if (!(player.getVehicle() instanceof SeatEntity seat) || !seat.swinging()) {
            Story.set(player, "swing_push");
            nanny.sayRandom(player, "nanny_swing_bye");
            stop();
            return;
        }
        Vec3 back = seat.position().add(Vec3.directionFromRotation(0, seat.getYRot()).scale(-1.9));
        if (nanny.position().distanceToSqr(back) > 0.5) {
            if (nanny.position().distanceToSqr(back) < 6 && ticks > 10) { // путь кончается за шаг до места, дальше напрямик
                nanny.getNavigation().stop();
                nanny.getMoveControl().setWantedPosition(back.x, back.y, back.z, 0.6);
            } else if (ticks % 15 == 1) {
                nanny.getNavigation().moveTo(back.x, back.y, back.z, 0.65);
            }
            nanny.getLookControl().setLookAt(player, 30, 30);
            if (ticks > 300) {
                stop();
            }
            return;
        }
        ticks = 20;
        nanny.getNavigation().stop();
        nanny.setYRot(seat.getYRot());
        nanny.yBodyRot = seat.getYRot();
        nanny.getLookControl().setLookAt(player, 30, 30);
        if (seat.ready() || seat.justLanded()) {
            nanny.act(Action.PUSH, 8);
            seat.push();
        }
    }

    // ---- Погода и площадка ----

    /** Рядом случилось что-то весёлое: похлопать и сказать словечко, но не чаще раза в полминуты. */
    public void cheer(ServerPlayer who, String key) {
        if (nanny.isAngryAt(who) || nanny.level().getGameTime() < nextCheer) {
            return;
        }
        nextCheer = nanny.level().getGameTime() + 600;
        nanny.feel(Mood.HAPPY, 80);
        if (nanny.isFree()) {
            nanny.act(Action.WAVE, 40);
        }
        nanny.sayRandom(who, nanny.isKeter() ? "keter_cheer" : key);
    }

    /** Игрок шлёпнул по луже. Без сапожек няня один раз дарит свои запасные. */
    public void splashed(ServerPlayer who, boolean boots) {
        if (!boots && !nanny.isKeter() && !nanny.isAngryAt(who) && nanny.distanceToSqr(who) < 49 && !Story.has(who, "boots_given")) {
            Story.set(who, "boots_given");
            ItemStack pair = NannyShop.hero(MyMod.RUBBER_BOOTS.get(), nanny.getRandom());
            DiaperLogic.give(who, pair);
            nanny.feel(Mood.SURPRISED, 50);
            nanny.playSound(MyMod.SOUND_OH.get(), 0.9F, 1);
            nanny.sayRandom(who, "nanny_boots");
            nextCheer = nanny.level().getGameTime() + 600;
            return;
        }
        cheer(who, boots ? "nanny_splash" : "nanny_wet");
    }

    /** Тянет санки за верёвочку туда, куда смотрит седок. */
    private void sled() {
        ServerPlayer who = player;
        if (!(who.getVehicle() instanceof SledEntity sled) || sled.puller() != nanny || ticks > 1200 || who.zza < 0 || ticks > 200 && !sled.slick()) {
            Story.set(who, "sled_pull");
            nextSled = nanny.level().getGameTime() + 600;
            nanny.sayRandom(who, "nanny_sled_bye");
            stop();
            return;
        }
        Vec3 front = sled.position().add(Vec3.directionFromRotation(0, sled.getYRot()).scale(SledEntity.ROPE));
        if (goal == null && ticks < 100 && nanny.position().distanceToSqr(front) > 1.5) {
            if (ticks % 10 == 1) {
                nanny.getNavigation().moveTo(front.x, front.y, front.z, 0.7);
            }
            return;
        }
        if (goal == null || ticks % 60 == 0 || nanny.getNavigation().isDone()) {
            Vec3 ahead = sled.position().add(Vec3.directionFromRotation(0, who.getYRot()).scale(12));
            Vec3 to = net.minecraft.world.entity.ai.util.LandRandomPos.getPosTowards(nanny, 12, 5, ahead);
            goal = to == null ? ahead : to;
            nanny.getNavigation().moveTo(goal.x, goal.y, goal.z, 0.6);
        }
        if (nanny.position().distanceToSqr(sled.position()) < 36) {
            sled.towed(nanny.position());
        }
        if (ticks % 400 == 200) {
            nanny.sayRandom(who, "nanny_sled_chat");
        }
    }

    // ---- Кукольный домик ----

    /** Подсаживается рядом и время от времени ходит своей куколкой. */
    private void dolls() {
        ServerPlayer who = player;
        if (!(DollhouseBlock.playing(who) instanceof DollhouseBlock.Entity house)) {
            Story.set(who, "dolls_together");
            nanny.sayRandom(who, "nanny_doll_bye");
            stop();
            return;
        }
        BlockPos pos = house.getBlockPos();
        nanny.getLookControl().setLookAt(pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 30, 60);
        if (nanny.distanceToSqr(pos.getCenter()) > 5 && ticks < 160) {
            if (ticks % 15 == 1) {
                nanny.getNavigation().moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.6);
            }
            turnAt = Math.max(turnAt, ticks + 20);
            return;
        }
        nanny.getNavigation().stop();
        if (nanny.distanceToSqr(pos.getCenter()) > 16) {
            return; // не дотянуться, просто смотрит
        }
        Vec3 way = pos.getCenter().subtract(nanny.position());
        nanny.setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
        nanny.yBodyRot = nanny.getYRot();
        if (ticks >= turnAt) {
            turnAt = ticks + 160 + nanny.getRandom().nextInt(120);
            nanny.act(Action.PUSH, 16);
            nanny.feel(Mood.HAPPY, 60);
            house.nannyTurn(nanny);
        }
    }

    // ---- Колыбельная у качалки ----

    /** Подойти к качалке и спеть; в конце песенки, если повезёт, начнётся Страна снов. */
    public boolean lullaby(ServerPlayer who) {
        if (active() || nanny.isKeter()) {
            return false;
        }
        player = who;
        step = Step.SONG;
        ticks = sceneTicks = 0;
        dream = false;
        return true;
    }

    private void song() {
        ServerPlayer who = player;
        if (!(who.getVehicle() instanceof SeatEntity seat) || !seat.rocking()) {
            stop();
            return;
        }
        nanny.getLookControl().setLookAt(who, 30, 30);
        Vec3 side = seat.position().add(Vec3.directionFromRotation(0, seat.getYRot() + 60).scale(1.8));
        if (sceneTicks == 0 && ticks < 140 && nanny.position().distanceToSqr(side) > 1.4) {
            if (ticks % 15 == 1) {
                nanny.getNavigation().moveTo(side.x, side.y, side.z, 0.55);
            }
            return;
        }
        if (nanny.distanceToSqr(who) > 25) { // не подойти, а из-за стены не поют
            stop();
            return;
        }
        sceneTicks++;
        nanny.getNavigation().stop();
        nanny.act(Action.SING, 10);
        if (sceneTicks == 1) {
            nanny.sayRandom(who, "nanny_rocker_song");
        }
        if (sceneTicks % 330 == 10) {
            nanny.playSound(MyMod.SOUND_HUM.get(), 0.9F, 1);
        }
        if (sceneTicks % 30 == 0) {
            ((ServerLevel) nanny.level()).sendParticles(ParticleTypes.NOTE, nanny.getX(), nanny.getY() + 2, nanny.getZ(), 1, 0.3, 0.1, 0.3, 1);
        }
        if (sceneTicks == SONG_TICKS) {
            dream = DreamLand.chosen(who, DreamLand.missing(who, DreamLand.teddy(who), true));
            if (dream) { // глазки закрываются
                DreamLand.closeEyes(who, DreamLand.EYES);
            }
        }
        if (sceneTicks >= SONG_TICKS + (dream ? DreamLand.EYES : 0)) {
            stop();
            if (dream) {
                DreamLand.enter(who);
            } else {
                DiaperLogic.say(who, com.iamababymod.diaper.Phrases.random("rocker_lulled", who.getRandom()));
            }
        }
    }

    // ---- Рисунок на холодильник ----

    /** Игрок подарил рисунок. Если в кармашке уже лежит один, он сразу отправляется на дверцу. */
    void receive(ServerPlayer who, Drawing drawing) {
        if (art != null && fridge != null && FridgeBlock.at(nanny.level(), fridge) != null) {
            FridgeBlock.at(nanny.level(), fridge).hang(art);
        } else if (art != null) {
            nanny.spawnAtLocation(art.stack());
        }
        art = drawing;
        artist = who.getUUID();
        fridge = null;
        nanny.playSound(MyMod.SOUND_FOR_ME.get(), 1, 1);
        nanny.sayRandom(who, nanny.isKeter() ? "keter_art" : "nanny_art_" + drawing.about());
        nanny.feel(Mood.HAPPY, 120);
        Story.set(who, "drawing");
        Milestones.award(who, "drawing_gift", "done");
    }

    private void findFridge() {
        ServerLevel level = (ServerLevel) nanny.level();
        BlockPos home = nanny.home();
        boolean near = home != null && nanny.blockPosition().closerThan(home, 48) && level.isLoaded(home);
        fridge = near ? FridgeBlock.near(level, home, 10) : null;
        fridge = fridge == null ? FridgeBlock.near(level, nanny.blockPosition(), 12) : fridge;
        ownFridge = false;
        if (fridge == null && near) {
            fridge = FridgeBlock.install(level, home);
            ownFridge = fridge != null;
        }
        if (fridge != null) {
            step = Step.HANG;
            ticks = sceneTicks = 0;
            nanny.setItemSlot(EquipmentSlot.MAINHAND, art.stack());
        }
    }

    private void hang() {
        FridgeBlock.Entity door = FridgeBlock.at(nanny.level(), fridge);
        if (door == null || art == null) {
            fridge = null;
            stop();
            return;
        }
        Vec3 front = fridge.relative(door.getBlockState().getValue(FridgeBlock.FACING)).getBottomCenter();
        boolean there = nanny.position().distanceToSqr(front) < 2.2;
        if (!there && ticks < 500 && sceneTicks == 0) {
            if (ticks % 15 == 1) {
                nanny.getNavigation().moveTo(front.x, front.y, front.z, 0.75);
            }
            return;
        }
        sceneTicks++;
        nanny.getNavigation().stop();
        nanny.getLookControl().setLookAt(fridge.getX() + 0.5, fridge.getY() + 1.4, fridge.getZ() + 0.5, 60, 60);
        Vec3 way = fridge.getBottomCenter().subtract(nanny.position());
        nanny.setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
        nanny.yBodyRot = nanny.getYRot();
        nanny.act(Action.PUSH, 5);
        if (sceneTicks < 22) {
            return;
        }
        door.hang(art); // если дорогу завалило, рисунок долетает сам
        art = null;
        sceneTicks = 0;
        ServerLevel level = (ServerLevel) nanny.level();
        level.sendParticles(ParticleTypes.HEART, front.x, front.y + 1.6, front.z, 5, 0.3, 0.3, 0.3, 0.02);
        step = Step.IDLE;
        nanny.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        nanny.act(Action.GIGGLE, 45);
        nanny.feel(Mood.HAPPY, 100);
        if (artist != null && level.getPlayerByUUID(artist) instanceof ServerPlayer who) {
            Story.set(who, "art_hung");
            if (who.distanceToSqr(nanny) < 48 * 48) {
                nanny.sayRandom(who, ownFridge ? "nanny_art_fridge" : "nanny_art_hung");
            }
        }
    }

    void save(CompoundTag tag) {
        if (art != null) {
            Drawing.CODEC.encodeStart(NbtOps.INSTANCE, art).result().ifPresent(t -> tag.put("Drawing", t));
            if (artist != null) {
                tag.putUUID("Artist", artist);
            }
        }
    }

    void load(CompoundTag tag) {
        art = tag.contains("Drawing") ? Drawing.CODEC.parse(NbtOps.INSTANCE, tag.get("Drawing")).result().orElse(null) : null;
        artist = tag.hasUUID("Artist") ? tag.getUUID("Artist") : null;
    }

    // ---- Альбом ----

    public void openAlbum(ServerPlayer who) {
        player = who;
        step = Step.ALBUM;
        ticks = 0;
        nanny.playSound(SoundEvents.BOOK_PAGE_TURN, 1, 0.9F);
        Album.open(who, nanny.getId());
        Story.set(who, "album");
    }

    private void album() {
        nanny.getNavigation().stop();
        nanny.act(Action.LEAF, 10);
        nanny.getLookControl().setLookAt(player, 30, 30);
        if (ticks > ALBUM_LIMIT) {
            stop();
        }
    }

    public void turned(ServerPlayer who, boolean page) {
        if (step != Step.ALBUM || who != player) {
            return;
        }
        if (page) {
            nanny.level().broadcastEntityEvent(nanny, NannyEntity.TURN_PAGE);
            return;
        }
        stop();
        nanny.feel(Mood.HAPPY, 80);
        nanny.sayRandom(who, "nanny_album_end");
    }
}
