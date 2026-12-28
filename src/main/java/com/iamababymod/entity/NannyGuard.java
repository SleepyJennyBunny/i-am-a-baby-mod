package com.iamababymod.entity;

import com.iamababymod.Config;
import com.iamababymod.MyMod;
import com.iamababymod.diaper.Milestones;
import com.iamababymod.entity.NannyEntity.Action;
import com.iamababymod.entity.NannyEntity.Mood;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Няня с катаной. Она быстрее глаза: только что рубила одних, уже стоит у других, а на прежнем месте ещё полторы секунды танцуют клинки. */
class NannyGuard {
    private enum Phase { REST, DRAW, SLASH, COMBO, SHEATHE }

    /** Танец клинков там, где няня только что была. */
    private static class Dance {
        final Vec3 center;
        final double radius;
        final List<Mob> victims;
        int ticks;

        Dance(Vec3 center, double radius, List<Mob> victims) {
            this.center = center;
            this.radius = radius;
            this.victims = victims;
        }
    }

    private static final int DRAW_TICKS = 14, HOP_TICKS = 4, SHEATHE_TICKS = 30, CLICK = 16;
    /** Танец длится полторы секунды, а враги падают уже на его середине. */
    private static final int DANCE_TICKS = 30, FALL = 12;
    private static final double GROUP = 5;
    private static final int MAX_TARGETS = 60, MAX_ROUNDS = 12, MAX_SERIES = 40;
    /** Красивый замах — не чаще раза в 30 секунд (речи ещё реже, см. NannyEntity.mayBoast), представление босса — раза в минуту. */
    private static final int SCENE_PAUSE = 600, BOSS_PAUSE = 1200;
    private static final int BOSS_RADIUS = 48;
    private static final DustParticleOptions MOON_TRAIL = new DustParticleOptions(new Vector3f(0.65F, 0.6F, 1.0F), 1.4F);
    private static final DustParticleOptions GOLD_TRAIL = new DustParticleOptions(new Vector3f(1.0F, 0.85F, 0.4F), 1.6F);
    private static final DustParticleOptions TRAIL = new DustParticleOptions(new Vector3f(1.0F, 0.55F, 0.75F), 1.4F);
    private static final DustParticleOptions BLADE = new DustParticleOptions(new Vector3f(0.93F, 0.96F, 1.0F), 1.1F);

    private final NannyEntity nanny;
    private Phase phase = Phase.REST;
    private int ticks;
    private int rounds;
    private int series;
    @Nullable
    private NannyCombo combo;
    private boolean last;
    /** Родня среди врагов этого боя. */
    @Nullable
    private Mob kin;
    private boolean scene;
    private boolean boss;
    private long nextScene;
    private long nextBoss;
    private Vec3 origin = Vec3.ZERO;
    private final List<Mob> queue = new ArrayList<>();
    private final List<Dance> dances = new ArrayList<>();

    NannyGuard(NannyEntity nanny) {
        this.nanny = nanny;
    }

    boolean active() {
        return phase != Phase.REST;
    }

    /** Кого няня считает врагом: монстров, а нейтральных — только если они злятся на неё или её друга. */
    boolean threatens(Mob mob) {
        if (!mob.isAlive() || mob.isInvulnerable() && OtherMods.boss(mob) == null && OtherMods.scp(mob) < 0 || mob.hasCustomName() && !OtherMods.listed(mob) && !(mob instanceof Enemy && OtherMods.devil(mob)) || mob instanceof NannyEntity
                || mob instanceof TamableAnimal pet && pet.isTame()) {
            return false;
        }
        LivingEntity target = mob.getTarget();
        if (OtherMods.helper(mob)) { // чужой помощник плох, только если напал на друга
            return target == nanny || target instanceof ServerPlayer player && nanny.isProtected(player);
        }
        if (OtherMods.devil(mob) && !(mob instanceof Enemy) && target == null) { // тихий, хоть и с громким именем
            return false;
        }
        if (bossName(mob) != null) {
            return Config.NANNY_BOSSES.get() && (OtherMods.boss(mob) == null || OtherMods.awake(mob));
        }
        if (OtherMods.scp(mob) >= 0 && target instanceof ServerPlayer) { // многие SCP у себя в моде не числятся монстрами
            return true;
        }
        if (mob instanceof Enemy && (!(mob instanceof NeutralMob) || target != null)) {
            return true;
        }
        // за свою родню няня отвечает сама: братику нельзя обижать даже того, с кем она едва знакома
        return target == nanny || target instanceof ServerPlayer player && (nanny.isProtected(player) || !nanny.isAngryAt(player) && Kin.of(mob) != null);
    }

    /** Как няня зовёт этого босса; null — не босс. */
    @Nullable
    static String bossName(Mob mob) {
        return OtherMods.devil(mob) ? "devil" : mob instanceof EnderDragon ? "dragon" : mob instanceof Warden ? "warden" : mob instanceof WitherBoss ? "wither"
                : mob instanceof ElderGuardian ? "guardian" : OtherMods.boss(mob);
    }

    /** Игрока только что спасли: никаких речей, сразу к делу. */
    void hurry() {
        if (phase == Phase.REST && Config.NANNY_GUARD.get()) {
            List<Mob> enemies = find();
            if (!enemies.isEmpty()) {
                nextScene = Math.max(nextScene, nanny.level().getGameTime() + 1);
                begin((ServerLevel) nanny.level(), enemies);
            }
        }
    }

    List<Mob> find() {
        ServerLevel level = (ServerLevel) nanny.level();
        boolean bedtime = nanny.bedtime().leading(), rage = nanny.bedtime().raging();
        int radius = bedtime ? nanny.bedtime().guardRadius() : nanny.stroll().active() ? Math.min(12, Config.NANNY_GUARD_RADIUS.get()) : Config.NANNY_GUARD_RADIUS.get(); // ведёт спать: на дальних не отвлекается
        Set<Mob> found = new LinkedHashSet<>(level.getEntitiesOfClass(Mob.class, nanny.getBoundingBox().inflate(radius),
                m -> threatens(m) && m.distanceToSqr(nanny) <= radius * radius && (rage || nanny.hasLineOfSight(m))));
        for (ServerPlayer player : level.getPlayers(p -> p.isAlive() && !p.isSpectator() && p.distanceToSqr(nanny) < 32 * 32 && !nanny.isAngryAt(p))) {
            found.addAll(level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(radius),
                    m -> threatens(m) && m.distanceToSqr(player) <= radius * radius && (rage || player.hasLineOfSight(m))));
        }
        if (Config.NANNY_BOSSES.get()) { // боссов видно издалека, но спящему стражу в чужом храме няня не мешает
            found.addAll(level.getEntitiesOfClass(Mob.class, nanny.getBoundingBox().inflate(BOSS_RADIUS),
                    m -> bossName(m) != null && threatens(m) && (m instanceof EnderDragon || m.getTarget() != null || OtherMods.recent(m))));
        }
        found.removeIf(m -> NannyWar.others(nanny, m)); // там уже командует сестра
        return found.stream().sorted(Comparator.comparingDouble(nanny::distanceToSqr)).limit(MAX_TARGETS).toList();
    }

    void tick() {
        ServerLevel level = (ServerLevel) nanny.level();
        dances.removeIf(dance -> dance(level, dance));
        ticks++;
        if (phase == Phase.REST) {
            if (Config.NANNY_GUARD.get() && nanny.tickCount % 10 == 0 && !nanny.leavesToSister()) {
                List<Mob> enemies = find();
                if (!enemies.isEmpty()) {
                    begin(level, enemies);
                }
            }
            return;
        }
        nanny.getNavigation().stop();
        nanny.fallDistance = 0;
        if (combo != null) {
            hold(combo.boss);
        }
        queue.forEach(NannyGuard::hold);
        dances.forEach(dance -> dance.victims.forEach(NannyGuard::hold));
        switch (phase) {
            case DRAW -> {
                if (!queue.isEmpty()) {
                    nanny.getLookControl().setLookAt(queue.getFirst(), 60, 60);
                }
                if (ticks % 2 == 0) {
                    petals(level, nanny.position(), 3);
                }
                if (ticks == 6) {
                    nanny.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F, 0.6F);
                    level.sendParticles(ParticleTypes.END_ROD, nanny.getX(), nanny.getY() + 1.4, nanny.getZ(), 16, 0.2, 0.7, 0.2, 0.08);
                }
                if (ticks >= (scene ? DRAW_TICKS : 4)) {
                    phase = Phase.SLASH;
                    ticks = 0;
                    nanny.act(Action.SLASH, 400);
                }
            }
            case SLASH -> {
                if (ticks % HOP_TICKS == 1) {
                    queue.removeIf(m -> !m.isAlive());
                    Mob big = queue.stream().filter(m -> bossName(m) != null).findFirst().orElse(null);
                    if (big != null && queue.stream().allMatch(m -> bossName(m) != null)) { // мелочь убрана, теперь всё внимание боссу
                        queue.clear();
                        boolean seal = NannyCombo.sealed(big);
                        combo = NannyCombo.next(nanny, big, trail());
                        phase = Phase.COMBO;
                        nanny.beforeSeries(series++, last && !seal);
                    } else if (queue.isEmpty()) {
                        dash(level, origin);
                        phase = Phase.SHEATHE;
                        ticks = 0;
                        nanny.act(Action.SHEATHE, SHEATHE_TICKS);
                    } else {
                        slash(level);
                    }
                }
            }
            case COMBO -> {
                if (!combo.tick()) {
                    combo = null;
                    if (series < MAX_SERIES) {
                        queue.addAll(find());
                    }
                    phase = Phase.SLASH;
                    ticks = 0;
                    nanny.act(Action.SLASH, 400);
                }
            }
            case SHEATHE -> {
                if (ticks == CLICK) {
                    nanny.playSound(SoundEvents.IRON_TRAPDOOR_CLOSE, 1.0F, 1.9F);
                    nanny.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.5F, 1.4F);
                }
                if (ticks < SHEATHE_TICKS && rounds < MAX_ROUNDS && series < MAX_SERIES && ticks % 3 == 0) {
                    List<Mob> more = new ArrayList<>(find()); // подоспели новые, разделился слизень или босс ещё стоит
                    dances.forEach(dance -> more.removeAll(dance.victims));
                    if (!more.isEmpty()) {
                        rounds++;
                        queue.addAll(more);
                        phase = Phase.SLASH;
                        ticks = 0;
                        nanny.act(Action.SLASH, 400);
                    }
                } else if (ticks >= SHEATHE_TICKS) {
                    phase = Phase.REST;
                    String bye = kin == null || !kin.isDeadOrDying() ? null : OtherMods.devil(kin) ? "devil" : Kin.of(kin);
                    var name = kin == null ? null : kin.getType().getDescription();
                    kin = null;
                    if (boss) {
                        nanny.afterBoss(last, bye, name);
                    } else {
                        if (bye != null) {
                            nanny.byeKin(bye, name);
                        }
                        nanny.afterFight();
                    }
                }
            }
            default -> { }
        }
    }

    private void begin(ServerLevel level, List<Mob> enemies) {
        phase = Phase.DRAW;
        ticks = 0;
        rounds = 0;
        series = 0;
        queue.clear();
        queue.addAll(enemies);
        origin = nanny.position();
        scene = level.getGameTime() >= nextScene;
        Mob big = enemies.stream().filter(m -> bossName(m) != null).findFirst().orElse(null);
        boss = big != null;
        boolean war = boss && NannyWar.due(nanny, big);
        if (boss) {
            scene = true;
            last = OtherMods.last(big) || war;
            kin = big;
            if (war) {
                NannyWar.claim(big, nanny);
            }
            nanny.beforeBoss(java.util.Objects.requireNonNullElse(OtherMods.special(nanny, big), bossName(big)), big.getType().getDescription(), war || level.getGameTime() >= nextBoss);
            nextBoss = level.getGameTime() + BOSS_PAUSE;
        } else {
            kin = enemies.stream().filter(m -> OtherMods.special(nanny, m) != null).findFirst().orElse(null);
            nanny.beforeFight(enemies.stream().map(OtherMods::foe).filter(java.util.Objects::nonNull).findFirst().orElse(null),
                    kin == null ? null : OtherMods.special(nanny, kin), kin);
            if (nanny.bedtime().raging()) { // теперь радиус больше
                queue.clear();
                queue.addAll(find());
            }
        }
        if (scene) {
            nextScene = level.getGameTime() + SCENE_PAUSE;
        }
        nanny.act(Action.DRAW, DRAW_TICKS + 10);
        nanny.feel(Mood.FIERCE, 400);
        nanny.playSound(war ? MyMod.SOUND_SQUEAL.get() : MyMod.SOUND_KIAI.get(), war ? 2.0F : 1.0F, 1.0F + nanny.getRandom().nextFloat() * (war ? 0.05F : 0.15F));
    }

    /** Пока няня работает, враг стоит как вкопанный, а крипер не успевает взорваться. */
    private static void hold(Mob mob) {
        mob.getNavigation().stop();
        mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10, 9, false, false));
        mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 10, 9, false, false));
        if (mob instanceof Creeper creeper) {
            creeper.setSwellDir(-1);
        }
    }

    /** Няня уже среди следующей группы врагов; рубить будет танец клинков, который она там оставит. */
    private void slash(ServerLevel level) {
        Mob first = queue.stream().filter(m -> bossName(m) == null).findFirst().orElseThrow();
        List<Mob> group = new ArrayList<>(queue.stream().filter(m -> m.distanceToSqr(first) <= GROUP * GROUP && bossName(m) == null).toList());
        queue.removeAll(group);
        Vec3 sum = Vec3.ZERO;
        for (Mob mob : group) {
            sum = sum.add(mob.position());
        }
        Vec3 center = sum.scale(1.0 / group.size());
        double radius = 1.6;
        for (Mob mob : group) {
            radius = Math.max(radius, Math.sqrt(mob.distanceToSqr(center)) + mob.getBbWidth() / 2 + 0.6);
        }
        Vec3 way = center.subtract(nanny.position()).multiply(1, 0, 1);
        way = way.lengthSqr() < 0.01 ? nanny.getLookAngle().multiply(1, 0, 1) : way;
        Vec3 behind = center.add(way.normalize().scale(Math.min(radius, 3)));
        dash(level, level.noCollision(nanny, nanny.getType().getDimensions().makeBoundingBox(behind)) ? behind : first.position());
        nanny.setYRot((float) Math.toDegrees(Math.atan2(way.x, -way.z)));
        nanny.yBodyRot = nanny.yHeadRot = nanny.getYRot();
        nanny.playSound(MyMod.SOUND_BLADES.get(), 1.0F, 0.95F + nanny.getRandom().nextFloat() * 0.15F);
        if (nanny.getRandom().nextInt(3) == 0) {
            nanny.playSound(MyMod.SOUND_KIAI.get(), 1.0F, 1.0F + nanny.getRandom().nextFloat() * 0.15F);
        }
        dances.add(new Dance(center, Math.min(radius, 8), group));
    }

    /** Клинки кружат по кольцу, сужаясь и поднимаясь лепестком; возвращает true, когда танец кончился. */
    private boolean dance(ServerLevel level, Dance dance) {
        double grow = Math.sin(Math.PI * Math.min(1, (dance.ticks + 4) / (double) DANCE_TICKS));
        for (int blade = 0; blade < 5; blade++) {
            double angle = dance.ticks * 0.9 + blade * Math.PI * 2 / 5, r = dance.radius * (0.35 + 0.65 * grow);
            for (int i = 0; i < 5; i++) { // короткая дуга — след одного взмаха
                double a = angle - i * 0.14, y = dance.center.y + 0.5 + blade * 0.35 + Math.sin(a * 2) * 0.35;
                level.sendParticles(i == 0 ? ParticleTypes.END_ROD : BLADE, dance.center.x + Math.cos(a) * r, y, dance.center.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
            }
        }
        if (dance.ticks % 3 == 0) {
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, dance.center.x, dance.center.y + 1, dance.center.z, 2, dance.radius / 2, 0.5, dance.radius / 2, 0);
            petals(level, dance.center, 4);
        }
        if (dance.ticks == FALL) {
            strike(level, dance);
        }
        return ++dance.ticks >= DANCE_TICKS;
    }

    /** Рывок: розовый след и лепестки вдоль всего пути. */
    private void dash(ServerLevel level, Vec3 to) {
        Vec3 from = nanny.position();
        DustParticleOptions trail = trail();
        int steps = Math.min(40, (int) (from.distanceTo(to) * 2) + 1);
        for (int i = 0; i <= steps; i++) {
            Vec3 p = from.lerp(to, i / (double) steps);
            level.sendParticles(trail, p.x, p.y + 1.1, p.z, 2, 0.05, 0.25, 0.05, 0);
            if (i % 3 == 0) {
                level.sendParticles(ParticleTypes.CHERRY_LEAVES, p.x, p.y + 1.4, p.z, 1, 0.2, 0.3, 0.2, 0);
            }
        }
        nanny.setPos(to);
        nanny.setDeltaMovement(Vec3.ZERO);
    }

    private DustParticleOptions trail() {
        return nanny.isKeter() ? GOLD_TRAIL : nanny.getStyle().weapon == NannyStyle.Weapon.SCYTHE ? MOON_TRAIL : TRAIL;
    }

    private void strike(ServerLevel level, Dance dance) {
        int fallen = 0;
        for (Mob mob : dance.victims) {
            if (!mob.isAlive()) {
                continue;
            }
            Vec3 c = mob.getBoundingBox().getCenter();
            level.sendParticles(ParticleTypes.FLASH, c.x, c.y, c.z, 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 12, 0.3, 0.4, 0.3, 0.5);
            mob.invulnerableTime = 0;
            OtherMods.cut(nanny, mob, Config.NANNY_KATANA_DAMAGE.get());
            if (!mob.isAlive()) {
                fallen++;
            }
        }
        if (fallen > 0) {
            for (ServerPlayer player : level.getPlayers(p -> p.distanceToSqr(nanny) < 32 * 32)) {
                Milestones.award(player, "nanny_guard", "done");
            }
        }
    }

    private void petals(ServerLevel level, Vec3 at, int count) {
        level.sendParticles(ParticleTypes.CHERRY_LEAVES, at.x, at.y + 1.6, at.z, count, 0.7, 0.5, 0.7, 0);
    }
}
