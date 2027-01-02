package com.iamababymod.entity;

import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.Phrases;
import com.iamababymod.entity.NannyEntity.Action;
import com.iamababymod.entity.NannyEntity.Mood;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Прогулка: няня подходит к коляске с седоком, катит её, а через три минуты останавливается, покачивает и поёт. */
public class NannyStroll {
    private enum Step { IDLE, COMING, WALK, LULLABY, FRONT }

    /** Через сколько тиков прогулки колыбельная в первый раз и потом. */
    public static final int FIRST = 3 * DiaperLogic.MINUTE, AGAIN = 6 * DiaperLogic.MINUTE;
    private static final int LINE = 110, SONG_LIMIT = 1400;
    /** Дальше этого от начала прогулки не уходит. */
    private static final double FAR = 48;
    private static final double SPEED = 0.12;

    private final NannyEntity nanny;
    private Step step = Step.IDLE;
    @Nullable
    private StrollerEntity stroller;
    @Nullable
    private ServerPlayer rider;
    @Nullable
    private Path path;
    private boolean returning;
    private int node, ticks, walked, next, rest, stuck, verse;
    private Vec3 start = Vec3.ZERO, before = Vec3.ZERO;

    NannyStroll(NannyEntity nanny) {
        this.nanny = nanny;
    }

    boolean active() {
        return step != Step.IDLE;
    }

    public boolean pushing() {
        return step == Step.WALK || step == Step.LULLABY;
    }

    void tick() {
        if (step == Step.IDLE) {
            if (nanny.tickCount % 20 == 0) {
                look();
            }
            return;
        }
        if (stroller == null || rider == null || stroller.isRemoved() || rider.isRemoved() || !rider.isAlive() || stroller.level() != nanny.level()
                || stroller.rider() != rider || stroller.hasPusher() || nanny.isAngryAt(rider)
                || nanny.bedtime().leading() || nanny.tights().chasing()) {
            finish();
            return;
        }
        ticks++;
        if (step != Step.FRONT) {
            nanny.getNavigation().stop();
        }
        switch (step) {
            case COMING -> come();
            case WALK -> walk();
            case LULLABY -> sing();
            case FRONT -> front();
            default -> { }
        }
    }

    private void look() {
        if (nanny.isKeter() || !nanny.isFree()) {
            return;
        }
        for (StrollerEntity near : nanny.level().getEntitiesOfClass(StrollerEntity.class, nanny.getBoundingBox().inflate(12))) {
            ServerPlayer who = near.rider();
            if (who == null || near.hasPusher() || nanny.isAngryAt(who) || near.tickCount < 20
                    || !nanny.level().getEntitiesOfClass(NannyEntity.class, near.getBoundingBox().inflate(16), n -> n.stroll().stroller == near).isEmpty()) {
                continue;
            }
            if (nanny.strolls(who)) {
                begin(near, who);
                return;
            }
            if (!near.refused) {
                near.refused = true;
                nanny.sayRandom(who, "nanny_stroll_early");
            }
        }
    }

    public void begin(StrollerEntity what, ServerPlayer who) {
        stroller = what;
        rider = who;
        step = Step.COMING;
        ticks = walked = rest = stuck = 0;
        next = FIRST;
        path = null;
        returning = false;
        start = what.position();
        nanny.feel(Mood.HAPPY, 100);
        nanny.sayRandom(who, "nanny_stroll_come");
    }

    /** Няня ушла домой посреди дела, прощаться некогда. */
    void drop() {
        if (active()) {
            rider = null;
            finish();
        }
    }

    private void finish() {
        if (rider != null && !rider.isRemoved() && pushing() && rider.level() == nanny.level() && !nanny.isAngryAt(rider)) {
            nanny.sayRandom(rider, "nanny_stroll_bye");
        }
        if (stroller != null && !stroller.isRemoved() && stroller.state() == StrollerEntity.State.LULLABY) {
            stroller.setState(StrollerEntity.State.RIDE);
        }
        step = Step.IDLE;
        stroller = null;
        rider = null;
        path = null;
        if (nanny.getAction() == Action.PUSH || nanny.getAction() == Action.LULL) {
            nanny.act(Action.NONE, 0);
        }
    }

    /** Подходит к ручке. */
    private void come() {
        Vec3 to = stroller.handle();
        nanny.getLookControl().setLookAt(rider, 30, 30);
        if (nanny.position().distanceToSqr(to) < 1.4 || ticks > 100) {
            step = Step.WALK;
            hold();
            if (!returning) {
                nanny.sayRandom(rider, "nanny_stroll_go");
            }
            returning = false;
            Story.set(rider, "stroll");
            stroller.ridden(rider);
        } else {
            nanny.getNavigation().moveTo(to.x, to.y, to.z, 0.75);
        }
    }

    // ---- Едем ----

    private void walk() {
        nanny.act(Action.PUSH, 10);
        if (nanny.isTalkingWith(rider)) {
            hold();
            return; // поговорим и поедем дальше
        }
        if (++walked >= next && stroller.state() == StrollerEntity.State.RIDE && stroller.onGround()) {
            startSong();
            return;
        }
        NannyPlay.Scene wish = walked % 20 == 10 && stroller.state() == StrollerEntity.State.RIDE ? nanny.play().wish(rider) : NannyPlay.Scene.NONE;
        if (wish != NannyPlay.Scene.NONE) { // выходит вперёд, к личику
            nanny.play().begin(wish);
            nanny.act(Action.NONE, 0);
            step = Step.FRONT;
            ticks = 0;
            return;
        }
        if (rest > 0) { // постояли, посмотрели на цветочек
            rest--;
        } else if (path == null || node >= path.getNodeCount()) {
            choose();
        } else {
            roll();
        }
        hold();
        if (walked % 900 == 450 && stroller.state() == StrollerEntity.State.RIDE) {
            nanny.sayRandom(rider, "nanny_stroll_chat");
        }
        if (stroller.flipped() && walked % 400 == 200) {
            nanny.feel(Mood.HAPPY, 60); // смотрят друг на друга
        }
    }

    /** Обойти коляску, погреметь или сфотографировать, вернуться к ручке. */
    private void front() {
        Vec3 to = stroller.position().add(Vec3.directionFromRotation(0, stroller.getYRot()).scale(stroller.flipped() ? -1.9 : 1.9));
        if (ticks < 80 && nanny.position().distanceToSqr(to) > 0.8) {
            nanny.getLookControl().setLookAt(rider, 30, 30);
            if (ticks % 10 == 1) {
                nanny.getNavigation().moveTo(to.x, to.y, to.z, 0.75);
            }
            return;
        }
        ticks = 80; // дошла (или ближе не подойти)
        if (!nanny.play().perform(rider)) {
            nanny.act(Action.NONE, 0);
            step = Step.COMING;
            returning = true;
            ticks = 0;
        }
    }

    /** Куда дальше: чаще туда, куда смотрит седок, а далеко от дома — обратно. */
    private void choose() {
        path = null;
        Vec3 from = stroller.position(), to = null;
        if (from.distanceToSqr(start) > FAR * FAR) {
            to = LandRandomPos.getPosTowards(nanny, 14, 6, start);
        } else if (nanny.getRandom().nextInt(3) > 0) {
            to = LandRandomPos.getPosTowards(nanny, 16, 6, from.add(rider.getLookAngle().multiply(1, 0, 1).normalize().scale(16)));
        }
        if (to == null) {
            to = LandRandomPos.getPos(nanny, 16, 6);
        }
        if (to == null) {
            rest = 20;
            return;
        }
        nanny.setPassDoors(false); // в дверь коляска не пройдёт
        Path found = nanny.getNavigation().createPath(BlockPos.containing(to), 1);
        nanny.setPassDoors(true);
        if (found == null || found.getNodeCount() < 4) {
            rest = 20;
            return;
        }
        path = found;
        node = 0;
        double best = Double.MAX_VALUE; // начало пути у ног няни, коляска уже впереди
        for (int i = 0; i < found.getNodeCount(); i++) {
            double d = found.getNodePos(i).getBottomCenter().distanceToSqr(from);
            if (d < best) {
                best = d;
                node = i + 1;
            }
        }
        stuck = 0;
    }

    private void roll() {
        Vec3 way = path.getNodePos(node).getBottomCenter().subtract(stroller.position()).multiply(1, 0, 1);
        if (way.lengthSqr() < 0.36) {
            if (++node >= path.getNodeCount()) {
                rest = 30 + nanny.getRandom().nextInt(50);
            }
            return;
        }
        BlockPos ahead = path.getNodePos(node);
        if (!nanny.level().getFluidState(ahead).isEmpty() || !nanny.level().getFluidState(ahead.below()).isEmpty()) {
            path = null; // в лужу не поедем
            rest = 10;
            return;
        }
        float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z)), off = Math.abs(Mth.wrapDegrees(yaw - stroller.getYRot()));
        stroller.steer(yaw, 4);
        double speed = SPEED * Mth.clamp(1.15 - off / 80, 0, 1);
        stroller.drive(Vec3.directionFromRotation(0, stroller.getYRot()).scale(speed));
        if (++stuck % 40 == 0) {
            if (before.distanceToSqr(stroller.position()) < 0.25 && off < 60) {
                path = null; // упёрлись: поищем другую дорожку
                rest = 5;
            }
            before = stroller.position();
        }
    }

    /** Держится за ручку: стоит ровно за коляской, на своей ступеньке. */
    private void hold() {
        Vec3 to = stroller.handle();
        nanny.setYRot(stroller.getYRot());
        nanny.yBodyRot = stroller.getYRot();
        if (step == Step.LULLABY || stroller.flipped()) {
            nanny.getLookControl().setLookAt(rider, 30, 30);
        }
        if (nanny.position().multiply(1, 0, 1).distanceToSqr(to.multiply(1, 0, 1)) < 0.0004) {
            return;
        }
        Vec3 from = nanny.position(), near = from.distanceToSqr(to) > 1 ? to : new Vec3(Mth.lerp(0.5, from.x, to.x), from.y, Mth.lerp(0.5, from.z, to.z));
        double base = Math.floor(stroller.getY() + 0.01);
        for (double y : new double[] {from.y, stroller.getY(), base, base + 1, base - 1}) {
            AABB body = nanny.getType().getDimensions().makeBoundingBox(near.x, y, near.z);
            if (nanny.level().noCollision(nanny, body) && !nanny.level().noCollision(nanny, body.move(0, -0.6, 0))) {
                nanny.setPos(near.x, y, near.z);
                nanny.fallDistance = 0;
                return;
            }
        }
        if (from.distanceToSqr(to) > 9) {
            nanny.teleportNear(rider);
        }
    }

    // ---- Колыбельная ----

    public void startSong() {
        step = Step.LULLABY;
        ticks = 0;
        verse = 1 + nanny.getRandom().nextInt(2);
        if (!stroller.hoodUp() && nanny.getRandom().nextBoolean()) {
            stroller.setHood(true);
            nanny.sayRandom(rider, "nanny_stroll_hood");
        } else {
            nanny.sayRandom(rider, "nanny_stroll_stop");
        }
        stroller.setState(StrollerEntity.State.LULLABY);
    }

    private void sing() {
        nanny.act(Action.LULL, 10);
        hold();
        if (ticks % 130 == 30) {
            nanny.playSound(MyMod.SOUND_HUM.get(), 0.9F, 1);
        }
        if (ticks % LINE == 40) {
            int line = ticks / LINE % 4 + 1;
            DiaperLogic.say(rider, Phrases.get("nanny_song_" + verse, line));
        }
        if (ticks % 30 == 0) {
            ((net.minecraft.server.level.ServerLevel) nanny.level()).sendParticles(net.minecraft.core.particles.ParticleTypes.NOTE, nanny.getX(), nanny.getY() + 2, nanny.getZ(), 1, 0.3, 0.1, 0.3, 1);
        }
        if (ticks > SONG_LIMIT) { // ответа нет: значит, просто едем дальше
            stroller.finishGame(rider, StrollerEntity.Result.SKIPPED);
        }
    }

    void gameOver(StrollerEntity which, ServerPlayer who, int outcome) {
        if (which != stroller || step != Step.LULLABY) {
            return;
        }
        step = Step.WALK;
        walked = 0;
        next = AGAIN;
        rest = 20;
        nanny.feel(Mood.HAPPY, 100);
        nanny.sayRandom(who, outcome == StrollerEntity.Result.WON ? "nanny_stroll_won" : outcome == StrollerEntity.Result.SLEPT ? "nanny_stroll_slept" : "nanny_stroll_on");
    }
}
