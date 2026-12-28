package com.iamababymod.entity;

import com.iamababymod.MyMod;
import com.iamababymod.diaper.Milestones;
import com.iamababymod.entity.NannyEntity.Action;
import com.iamababymod.entity.NannyEntity.Mood;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * «Сёстры!» Самому страшному врагу (Дьяволу, Сатане, Алому Королю) няня не выходит навстречу одна: сходятся все десять,
 * дерутся тремя волнами, между ними враг отбивается и один раз залечивается, а кончается всё общим ударом с неба.
 * Чуть больше минуты, сколько бы здоровья у него ни было. Здоровье убывает по расписанию, поэтому вынести его в ноль сразу нельзя.
 */
class NannyWar extends NannyCombo {
    private static final int CALL = 30, COME = 50, WAVE1 = 120, ROAR1 = 330, WAVE2 = 375, ROAR2 = 615, WAVE3 = 665, ROAR3 = 865, FINALE = 915, DIVE = 1085, HIT = 1097, BYE = 1115, LEAVE = 1185, END = 1260;
    private static final int SERAPHS = 6;
    private static final double NEAR = 64;
    /** Мелких чертей с таким именем в чужом моде может быть много: ради них сёстры сходятся не чаще раза в пять минут. */
    private static final int PAUSE = 6000;
    private static final DustParticleOptions BLOOD = new DustParticleOptions(new Vector3f(0.75F, 0.08F, 0.12F), 2.2F);

    /** Кто из нянь ведёт бой с этим врагом: остальные не мешают. */
    private static final Map<Mob, NannyEntity> LEADERS = new WeakHashMap<>();
    private static final Map<Mob, Boolean> FOUGHT = new WeakHashMap<>();
    private static final Map<ServerLevel, Long> LAST = new WeakHashMap<>();

    private static final class Fighter {
        final NannyEntity who;
        final DustParticleOptions trail;
        /** Откуда пришла няня, которая и так жила рядом; null, если её позвали и потом она исчезнет. */
        @Nullable
        final Vec3 home;
        Vec3 from;

        Fighter(NannyEntity who, @Nullable Vec3 home) {
            this.who = who;
            this.home = home;
            from = who.position();
            int c = who.getStyle().bead;
            trail = new DustParticleOptions(new Vector3f((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F), 1.5F);
        }
    }

    private final List<Fighter> fighters = new ArrayList<>();
    private final List<NannyStyle> coming = new ArrayList<>();
    private final List<HeavenEntity> seraphs = new ArrayList<>();
    /** Кто ещё не сказал своих слов. */
    private final List<Fighter> silent = new ArrayList<>();
    private final double turn;
    private long lastTick;
    private boolean over;
    private Vec3 at;
    private Vec3 pinned;

    NannyWar(NannyEntity nanny, Mob boss, DustParticleOptions trail) {
        super(nanny, boss, trail);
        turn = nanny.getRandom().nextDouble() * Math.PI * 2;
        at = pinned = boss.position();
        lastTick = level.getGameTime();
        FOUGHT.put(boss, true);
        LAST.put(level, lastTick);
        claim(boss, nanny);
        fighters.add(new Fighter(nanny, nanny.position()));
        coming.addAll(Arrays.asList(NannyStyle.values()));
        coming.remove(nanny.getStyle());
        Collections.shuffle(coming, new java.util.Random(nanny.getRandom().nextLong()));
        coming.remove(NannyStyle.KETER);
        if (!nanny.isKeter()) {
            coming.add(NannyStyle.KETER); // старшая приходит последней
        }
        nanny.feel(Mood.SURPRISED, CALL);
        nanny.act(Action.PEEK, CALL);
    }

    /** Пора ли звать сестёр: враг тот самый, этот бой у него первый, и есть кому смотреть. */
    static boolean due(NannyEntity nanny, Mob boss) {
        if (!OtherMods.devil(boss) || FOUGHT.containsKey(boss) || others(nanny, boss) || !(nanny.level() instanceof ServerLevel level)
                || level.getPlayers(p -> p.isAlive() && p.distanceToSqr(nanny) < NEAR * NEAR).isEmpty()) {
            return false;
        }
        Long last = LAST.get(level);
        return boss.hasCustomName() || OtherMods.boss(boss) != null || last == null || level.getGameTime() < last || level.getGameTime() - last > PAUSE;
    }

    static void claim(Mob boss, NannyEntity nanny) {
        LEADERS.put(boss, nanny);
    }

    /** С этим врагом уже разбирается другая няня. */
    static boolean others(NannyEntity nanny, Mob boss) {
        NannyEntity leader = LEADERS.get(boss);
        return leader != null && leader != nanny && leader.isAlive() && !leader.isRemoved() && leader.level() == boss.level() && leader.isFighting();
    }

    /** Бой кончился или ведущая няня пропала вместе с ним: гостьям пора домой. */
    boolean over() {
        return over || nanny.isRemoved() || !nanny.isAlive() || Math.abs(level.getGameTime() - lastTick) > 40;
    }

    @Override
    boolean tick() {
        lastTick = level.getGameTime();
        if (ticks < BYE) {
            if (!boss.isAlive()) { // упал раньше срока: помогли игроки
                start(BYE);
            } else if (boss.isRemoved() || boss.level() != level || boss.distanceToSqr(nanny) > 96 * 96) {
                stop();
                return false;
            } else {
                at = boss.position();
                OtherMods.fighting(boss);
            }
        }
        if (ticks < COME) {
            alarm();
        } else if (ticks < WAVE1) {
            gather();
        } else if (ticks < ROAR1) {
            rush(ticks - WAVE1, ROAR1 - WAVE1, 30, 1, 0.72F);
        } else if (ticks < WAVE2) {
            roar(ticks - ROAR1, WAVE2 - ROAR1, 1);
        } else if (ticks < ROAR2) {
            carousel(ticks - WAVE2, ROAR2 - WAVE2);
        } else if (ticks < WAVE3) {
            roar(ticks - ROAR2, WAVE3 - ROAR2, 2);
        } else if (ticks < ROAR3) {
            rush(ticks - WAVE3, ROAR3 - WAVE3, 20, 0.55F, 0.25F);
        } else if (ticks < FINALE) {
            roar(ticks - ROAR3, FINALE - ROAR3, 3);
        } else if (ticks < BYE) {
            finale();
        } else {
            goodbye();
        }
        for (Fighter f : fighters) {
            f.who.setDeltaMovement(Vec3.ZERO);
            f.who.hasImpulse = true;
            f.who.fallDistance = 0;
        }
        if (ticks < BYE && ticks % 20 == 0) {
            sweep();
        }
        if (++ticks >= END) {
            stop();
            return false;
        }
        return true;
    }

    private void start(int phase) {
        ticks = phase;
        remember();
    }

    /** Новый номер начинается оттуда, где сестру застал старый. */
    private void remember() {
        fighters.forEach(f -> f.from = f.who.position());
    }

    private void all(Action action, int length) {
        fighters.forEach(f -> f.who.act(action, length));
    }

    private void go(Fighter f, Vec3 to) {
        Vec3 from = f.who.position(), way = to.subtract(from);
        int dots = Math.min(4, (int) way.length() + 1);
        for (int i = 0; i < dots && way.lengthSqr() > 0.2; i++) {
            Vec3 p = from.add(way.scale(i / (double) dots));
            level.sendParticles(f.trail, p.x, p.y + 1, p.z, 1, 0.06, 0.25, 0.06, 0);
        }
        f.who.setPos(to);
        Vec3 look = at.subtract(to);
        if (look.horizontalDistanceSqr() > 0.05) {
            f.who.setYRot((float) Math.toDegrees(Math.atan2(-look.x, look.z)));
        }
        f.who.yBodyRot = f.who.yHeadRot = f.who.getYRot();
    }

    private void blend(Fighter f, Vec3 to, int t, int length) {
        double k = Math.min(1, (t + 1) / (double) length);
        go(f, k >= 1 ? to : f.from.lerp(to, k * k * (3 - 2 * k)));
    }

    private Vec3 middle() {
        return at.add(0, height() / 2, 0);
    }

    private Vec3 around(double angle, double radius, double up) {
        return open(new Vec3(at.x + Math.cos(angle) * radius, at.y + up, at.z + Math.sin(angle) * radius));
    }

    /** Место сестры на земле вокруг врага. */
    private Vec3 ground(int i, double radius) {
        Vec3 high = around(turn + i * Math.PI * 2 / Math.max(1, fighters.size()), radius, 1.5);
        HitResult hit = level.clip(new ClipContext(high, high.add(0, -24, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, nanny));
        return hit.getType() == HitResult.Type.MISS ? high : hit.getLocation();
    }

    private double far() {
        return reach() + 2.5;
    }

    private void sound(SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y + 1, at.z, sound, nanny.getSoundSource(), volume, pitch);
    }

    // ---- Номера ----

    private void alarm() {
        go(fighters.getFirst(), fighters.getFirst().from);
        if (ticks == CALL) {
            nanny.shout("nanny_war_call");
            nanny.act(Action.CALL, WAVE1 - CALL);
            nanny.playSound(MyMod.SOUND_SISTERS.get(), 3, 1);
            sound(SoundEvents.BELL_BLOCK, 3, 0.8F);
        }
    }

    /** Сёстры спускаются по одной: каждая со своим цветом, старшая последней. */
    private void gather() {
        if ((ticks - COME) % 6 == 0 && !coming.isEmpty()) {
            Fighter f = invite(coming.removeFirst());
            if (f != null) {
                fighters.add(f);
                silent.add(f);
                f.who.act(Action.DESCEND, 24);
                f.who.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.6F, 0.8F + fighters.size() * 0.08F);
                Vec3 p = f.from;
                level.sendParticles(ParticleTypes.END_ROD, p.x, p.y + 1, p.z, 16, 0.3, 1.2, 0.3, 0.05);
            }
        }
        for (int i = 0; i < fighters.size(); i++) {
            Fighter f = fighters.get(i);
            Vec3 spot = ground(i, far() + 1);
            go(f, f.who.position().lerp(spot, 0.25));
        }
        if (ticks == COME + 14 || ticks == COME + 38) {
            word();
        }
        if (ticks == WAVE1 - 10) {
            nanny.shout("nanny_war_go");
            nanny.playSound(MyMod.SOUND_TOGETHER.get(), 2, 1);
        }
        if (ticks == WAVE1 - 1) {
            remember();
        }
    }

    @Nullable
    private Fighter invite(NannyStyle style) {
        for (NannyEntity near : level.getEntitiesOfClass(NannyEntity.class, nanny.getBoundingBox().inflate(32), n -> n != nanny && n.getStyle() == style && n.isAlive() && !n.isGuest() && n.isFree())) {
            near.joinWar(this); // живёт по соседству: прибежала сама
            return new Fighter(near, near.position());
        }
        NannyEntity sister = MyMod.NANNY.get().create(level);
        if (sister == null) {
            return null;
        }
        sister.setStyle(style);
        sister.setGuest();
        sister.nameUnlike(fighters.stream().map(f -> f.who.getDisplayName().getString()).toList());
        Vec3 spot = around(turn + fighters.size() * 0.7, far() + 1, 9);
        sister.moveTo(spot.x, spot.y, spot.z, 0, 0);
        sister.joinWar(this);
        return level.addFreshEntity(sister) ? new Fighter(sister, null) : null;
    }

    /** Волна рывков: проносятся сквозь врага одна за другой, каждая со своей стороны. */
    private void rush(int t, int length, int cycle, float start, float end) {
        int size = fighters.size(), dash = 6;
        if (t == 0) {
            all(Action.COMBO, length + 10);
            sound(MyMod.SOUND_KIAI.get(), 2, 1.1F);
        }
        for (int i = 0; i < size; i++) {
            Fighter f = fighters.get(i);
            int own = t + i * cycle / size, lap = own / cycle, step = own % cycle;
            Vec3 a = stand(i, lap), b = stand(i, lap + 1);
            double k = Math.min(1, (step + 1) / (double) dash);
            blend(f, a.lerp(b, k * k * (3 - 2 * k)), t, 8);
            if (step == dash / 2 && t >= 8) {
                hit(f, start + (end - start) * t / length);
            }
        }
        if (t == length / 2) {
            word();
        }
        if (t == length - 1) {
            remember();
        }
    }

    private Vec3 stand(int i, int lap) {
        return around(turn + i * Math.PI * 2 / fighters.size() + lap * (Math.PI + 0.45), far() + 0.5, 0.1 + (i + lap) % 3 * height() * 0.45);
    }

    /** Карусель: кружат хороводом, и каждые четыре тика одна взлетает и падает врагу на макушку. */
    private void carousel(int t, int length) {
        int size = fighters.size(), cycle = 4 * size;
        if (t == 0) {
            all(Action.COMBO, length + 10);
            sound(MyMod.SOUND_KIAI.get(), 2, 0.95F);
        }
        for (int i = 0; i < size; i++) {
            Fighter f = fighters.get(i);
            int step = (t + i * 4) % cycle;
            Vec3 ring = around(turn + i * Math.PI * 2 / size + t * 0.13, far() + 1, 0.3 + (1 + Math.sin(t * 0.09 + i)) * height() * 0.3);
            Vec3 top = open(at.add(0, height() + 5, 0)), head = at.add(0, height() * 0.8, 0);
            Vec3 to = step < 8 ? ring.lerp(top, (step + 1) / 8.0) : step < 13 ? top.lerp(head, Math.pow((step - 7) / 5.0, 2)) : step < 19 ? head.lerp(ring, (step - 12) / 6.0) : ring;
            blend(f, to, t, 8);
            if (t < 8) {
                continue;
            }
            switch (step) {
                case 0 -> f.who.act(Action.FLIP, 9);
                case 8 -> f.who.act(Action.DIVE, 6);
                case 12 -> hit(f, 0.7F - 0.27F * t / length);
                case 13 -> f.who.act(Action.COMBO, cycle);
                default -> { }
            }
        }
        if (t == length / 3 || t == length * 2 / 3) {
            word();
        }
        if (t == length - 1) {
            remember();
        }
    }

    /** Враг отбивается: волна огня раскидывает сестёр, на второй раз он ещё и залечивается. */
    private void roar(int t, int length, int number) {
        int size = fighters.size();
        if (t == 0) {
            sound(SoundEvents.ENDER_DRAGON_GROWL, 3, 0.6F);
            sound(SoundEvents.WARDEN_ROAR, 2, 0.7F);
            sound(SoundEvents.GENERIC_EXPLODE.value(), 1.5F, 0.6F);
            all(Action.FLIP, 14);
            level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + height() / 2, at.z, 6, reach() * 0.4, height() * 0.3, reach() * 0.4, 0);
            if (number == 2 && boss.isAlive()) {
                boss.setHealth(Math.max(boss.getHealth(), boss.getMaxHealth() * 0.55F));
                level.sendParticles(ParticleTypes.HEART, at.x, at.y + height(), at.z, 8, 0.8, 0.5, 0.8, 0);
            }
        }
        if (t < 10) {
            for (int i = 0; i < 28; i++) {
                double a = i * Math.PI / 14, r = 1 + t * 0.9;
                level.sendParticles(i % 2 == 0 ? ParticleTypes.FLAME : BLOOD, at.x + Math.cos(a) * r, at.y + 0.4, at.z + Math.sin(a) * r, 1, 0, 0.1, 0, 0);
            }
        } else if (t % 2 == 0) {
            level.sendParticles(BLOOD, at.x, at.y + height() / 2, at.z, 8, reach() * 0.3, height() * 0.4, reach() * 0.3, 0);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + height(), at.z, 3, 0.5, 0.3, 0.5, 0.02);
        }
        for (int i = 0; i < size; i++) {
            Fighter f = fighters.get(i);
            Vec3 to = ground(i, far() + 5);
            double k = Math.min(1, (t + 1) / 12.0);
            go(f, f.from.lerp(to, 1 - (1 - k) * (1 - k)).add(0, Math.sin(Math.PI * k) * 2.5, 0));
        }
        if (t == 13) {
            all(Action.POSE, length - 13);
            nanny.shout("nanny_war_hit" + number);
        }
        if (t == 32) {
            word();
        }
        if (t == length - 1) {
            remember();
        }
    }

    /** Все в небе кругом, серафимы над ними; говорят по очереди, потом падают вместе. */
    private void finale() {
        int size = fighters.size(), t = ticks - FINALE;
        if (t == 0) {
            pinned = at;
            all(Action.CALL, DIVE - FINALE + 5);
            sound(SoundEvents.BEACON_ACTIVATE, 3, 0.7F);
            for (int i = 0; i < SERAPHS; i++) {
                seraphs.add(HeavenEntity.call(MyMod.SERAPH.get(), level, at.add(0, 30, 0), at, (float) Math.clamp(boss.getBbHeight() / 2.2, 2, 4)));
            }
        }
        if (ticks <= HIT && boss.isAlive()) {
            boss.setDeltaMovement(Vec3.ZERO);
            boss.setPos(pinned);
            boss.hasImpulse = true;
        }
        for (int i = 0; i < seraphs.size(); i++) {
            double a = -turn + i * Math.PI * 2 / SERAPHS - t * 0.03, k = Math.min(1, t / 40.0);
            double up = ticks > HIT ? Math.pow(ticks - HIT, 2) * 0.3 : 0;
            seraphs.get(i).fly(new Vec3(pinned.x + Math.cos(a) * (far() + 6), pinned.y + 8 + 22 * (1 - k) * (1 - k) + up, pinned.z + Math.sin(a) * (far() + 6)), pinned);
            if (ticks == HIT - 3) {
                seraphs.get(i).swing();
            }
        }
        if (ticks < DIVE) {
            for (int i = 0; i < size; i++) {
                blend(fighters.get(i), around(turn + i * Math.PI * 2 / size + t * 0.04, far() + 2, height() + 5 + Math.sin(t * 0.15 + i) * 0.3), t, 24);
            }
            circle(t);
            Fighter elder = fighters.stream().filter(f -> f.who.isKeter()).findFirst().orElse(fighters.getFirst());
            switch (t) {
                case 24 -> say(fighters.get(size / 2), "nanny_war_chorus1");
                case 70 -> say(elder, "nanny_war_chorus2");
                case 118 -> {
                    say(fighters.getFirst(), "nanny_war_chorus3");
                    sound(SoundEvents.BELL_RESONATE, 4, 0.6F);
                }
                default -> { }
            }
            return;
        }
        if (ticks == DIVE) {
            remember();
            all(Action.DIVE, HIT - DIVE + 4);
            nanny.shout("nanny_war_strike");
            nanny.playSound(MyMod.SOUND_TOGETHER.get(), 3, 1.05F);
        }
        double k = Math.min(1, (ticks - DIVE + 1) / (double) (HIT - DIVE));
        for (int i = 0; i < size; i++) {
            Fighter f = fighters.get(i);
            Vec3 down = around(turn + i * Math.PI * 2 / size, reach() * 0.6, height() * 0.4);
            if (ticks <= HIT) {
                go(f, f.from.lerp(down, k * k));
            }
        }
        if (ticks == HIT) {
            blow();
        }
        if (ticks == BYE - 1) {
            remember();
        }
    }

    /** Золотая печать, в ней по цветному огоньку на каждую сестру. */
    private void circle(int t) {
        double r = far() + 1;
        for (int i = 0; i < 12; i++) {
            double a = t * 0.09 + i * Math.PI / 6;
            level.sendParticles(ParticleTypes.END_ROD, pinned.x + Math.cos(a) * r, pinned.y + 0.15, pinned.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
            level.sendParticles(GOLD, pinned.x + Math.cos(-a) * r * 0.6, pinned.y + 0.15, pinned.z + Math.sin(-a) * r * 0.6, 1, 0, 0, 0, 0);
        }
        if (t % 2 == 0) {
            for (Fighter f : fighters) { // лучик от каждой к врагу
                Vec3 p = f.who.position().add(0, 1, 0).lerp(middle(), (t % 20) / 20.0);
                level.sendParticles(f.trail, p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0);
            }
        }
    }

    private void blow() {
        OtherMods.strike(nanny, boss, 0);
        Vec3 c = middle();
        sound(SoundEvents.GENERIC_EXPLODE.value(), 4, 0.6F);
        sound(SoundEvents.LIGHTNING_BOLT_THUNDER, 4, 0.8F);
        sound(MyMod.SOUND_BLADES.get(), 3, 0.8F);
        level.sendParticles(ParticleTypes.FLASH, c.x, c.y, c.z, 3, 1, 1, 1, 0);
        level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y, c.z, 12, 2, 1, 2, 0);
        for (int ring = 0; ring < 2; ring++) {
            for (int i = 0; i < 40; i++) {
                double a = i * Math.PI / 20;
                level.sendParticles(ring == 0 ? ParticleTypes.END_ROD : ParticleTypes.CLOUD, at.x, at.y + 0.4, at.z, 0, Math.cos(a), 0.06, Math.sin(a), 0.6 + ring * 0.35);
            }
        }
        level.sendParticles(ParticleTypes.CHERRY_LEAVES, c.x, c.y + 2, c.z, 90, 5, 2, 5, 0);
        for (ServerPlayer player : level.getPlayers(p -> p.isAlive() && p.distanceToSqr(nanny) < NEAR * NEAR)) {
            Milestones.award(player, "nanny_war", "done");
        }
    }

    private void goodbye() {
        int t = ticks - BYE;
        if (t == 0) {
            clearSeraphs();
            all(Action.TWIRL, 30);
        }
        for (int i = 0; i < fighters.size(); i++) {
            Fighter f = fighters.get(i);
            blend(f, ground(i, far() + 1), t, 14);
            ServerPlayer friend = level.getNearestPlayer(f.who, NEAR) instanceof ServerPlayer p ? p : null;
            if (friend != null && t > 14) {
                f.who.setYRot((float) Math.toDegrees(Math.atan2(friend.getZ() - f.who.getZ(), friend.getX() - f.who.getX())) - 90);
                f.who.yBodyRot = f.who.yHeadRot = f.who.getYRot();
            }
        }
        if (t == 34) {
            all(Action.WAVE, END - BYE);
            say(fighters.getLast(), "nanny_war_bye");
        }
        if (ticks >= LEAVE && (ticks - LEAVE) % 6 == 0 && fighters.size() > 1) {
            leave(fighters.remove(1));
        }
    }

    private void leave(Fighter f) {
        if (!f.who.isRemoved()) {
            level.sendParticles(ParticleTypes.END_ROD, f.who.getX(), f.who.getY() + 1, f.who.getZ(), 18, 0.3, 0.8, 0.3, 0.05);
            f.who.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.5F);
        }
        f.who.joinWar(null);
        if (f.home == null) {
            f.who.discard();
        } else {
            f.who.setPos(f.home);
        }
    }

    // ---- Мелочи ----

    /** Удар одной сестры. Здоровье опускается до отметки расписания, но не раньше срока. */
    private void hit(Fighter f, float part) {
        float health = boss.getHealth(), max = boss.getMaxHealth(), left = Math.min(health, Math.max(max * part, Math.min(health, max * 0.05F)));
        OtherMods.strike(f.who, boss, left);
        if (boss.isAlive() && boss.getHealth() < left) {
            boss.setHealth(left);
        }
        Vec3 c = middle();
        double w = reach() * 0.3, h = height() * 0.3;
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, c.x, c.y, c.z, 1, w, h, w, 0);
        level.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 6, w, h, w, 0.4);
        level.sendParticles(f.trail, c.x, c.y, c.z, 6, w, h, w, 0);
        f.who.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.8F, 0.9F + nanny.getRandom().nextFloat() * 0.5F);
        if (nanny.getRandom().nextInt(9) == 0) {
            f.who.playSound(MyMod.SOUND_BLADES.get(), 0.8F, 1 + nanny.getRandom().nextFloat() * 0.15F);
        }
    }

    private void say(Fighter f, String key) {
        f.who.shout(key);
        silent.remove(f);
    }

    /** Следующая сестра говорит своё; Кетер держит слово до последнего. */
    private void word() {
        Fighter f = ticks > ROAR3 ? silent.stream().filter(s -> s.who.isKeter()).findFirst().orElse(silent.isEmpty() ? null : silent.getFirst())
                : silent.stream().filter(s -> !s.who.isKeter()).findFirst().orElse(null);
        if (f != null) {
            say(f, "nanny_war_" + f.who.getStyle().id());
        }
    }

    /** Мелочь, которая лезет под шумок, сёстры убирают между делом. */
    private void sweep() {
        for (Mob mob : nanny.enemies()) {
            if (mob != boss && NannyGuard.bossName(mob) == null) {
                Vec3 c = mob.getBoundingBox().getCenter();
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, c.x, c.y, c.z, 1, 0, 0, 0, 0);
                level.sendParticles(ParticleTypes.CHERRY_LEAVES, c.x, c.y, c.z, 6, 0.4, 0.4, 0.4, 0);
                OtherMods.cut(nanny, mob, com.iamababymod.Config.NANNY_KATANA_DAMAGE.get());
            }
        }
    }

    private void clearSeraphs() {
        seraphs.forEach(HeavenEntity::discard);
        seraphs.clear();
    }

    @Override
    void stop() {
        super.stop();
        over = true;
        clearSeraphs();
        while (fighters.size() > 1) {
            leave(fighters.remove(1));
        }
    }
}
