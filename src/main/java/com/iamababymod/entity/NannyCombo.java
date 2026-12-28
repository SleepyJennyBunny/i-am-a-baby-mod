package com.iamababymod.entity;

import com.iamababymod.MyMod;
import com.iamababymod.entity.NannyEntity.Action;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Серия на босса, ровно пять секунд и четверть его здоровья: рывки насквозь со всех сторон, прыжок с сальто,
 * серафимы с мечами из света и удар сверху. Урон размазан по ударам, последний и самый тяжёлый приходится на падение.
 */
class NannyCombo {
    static final int TICKS = 100;
    private static final int LUNGE = 4, JUMP = 44, CALL = 58, HELP = 66, HELP_EVERY = 3, HELP_FLY = 5, DIVE = 84, LAND = 92;
    private static final int HELPERS = 6, LUNGES = JUMP / LUNGE, HEAVY = 5, WEIGHT = LUNGES + HELPERS + HEAVY;
    private static final double[] HEIGHTS = {0.1, 0.6, 0.25, 0.85, 0.05, 0.5, 0.95, 0.3, 0.7, 0.15, 0.55};
    private static final double FAR = 96;

    final Mob boss;
    static final DustParticleOptions GOLD = new DustParticleOptions(new org.joml.Vector3f(1, 0.85F, 0.4F), 1.8F);
    final NannyEntity nanny;
    final ServerLevel level;
    private final DustParticleOptions trail;
    private final double turn;
    private final float quarter;
    private final List<HeavenEntity> helpers = new ArrayList<>();
    private float left;
    int ticks;
    Vec3 from, to;

    NannyCombo(NannyEntity nanny, Mob boss, DustParticleOptions trail) {
        this.nanny = nanny;
        this.boss = boss;
        this.trail = trail;
        level = (ServerLevel) nanny.level();
        turn = nanny.getRandom().nextDouble() * Math.PI * 2;
        quarter = boss.getMaxHealth() / 4;
        left = boss.getHealth();
        from = to = nanny.position();
        nanny.act(Action.COMBO, JUMP + 10);
        nanny.playSound(MyMod.SOUND_KIAI.get(), 1, 1 + nanny.getRandom().nextFloat() * 0.15F);
    }

    /** Очередной номер: серия, а для огромного босса, от которого осталась половина, запечатывание. */
    static NannyCombo next(NannyEntity nanny, Mob boss, DustParticleOptions trail) {
        if (NannyWar.due(nanny, boss)) {
            return new NannyWar(nanny, boss, trail);
        }
        return sealed(boss) ? new NannySeal(nanny, boss, trail) : new NannyCombo(nanny, boss, trail);
    }

    static boolean sealed(Mob boss) {
        return boss.getMaxHealth() >= (OtherMods.sealForTest > 0 ? OtherMods.sealForTest : com.iamababymod.Config.NANNY_SEAL_HEALTH.get()) && boss.getHealth() <= boss.getMaxHealth() * 0.51F;
    }

    boolean lost() {
        return !boss.isAlive() || boss.isRemoved() || boss.level() != level || boss.distanceToSqr(nanny) > FAR * FAR;
    }

    double reach() {
        return Math.min(boss.getBbWidth() / 2, 5) + 3.6;
    }

    double height() {
        return Math.min(boss.getBbHeight(), 12);
    }

    private Vec3 center() {
        return new Vec3(boss.getX(), boss.getY() + height() / 2, boss.getZ());
    }

    /** Точка рядом с боссом, но не за стеной и не в потолке. */
    Vec3 open(Vec3 to) {
        Vec3 center = center();
        HitResult hit = level.clip(new ClipContext(center, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, nanny));
        return hit.getType() == HitResult.Type.MISS ? to : hit.getLocation().add(center.subtract(to).normalize().scale(0.8));
    }

    private Vec3 side(int i) {
        double a = turn + i * 2.4;
        Vec3 at = new Vec3(boss.getX() + Math.cos(a) * reach(), boss.getY() + 0.1 + Math.max(0, height() - 1) * HEIGHTS[i % HEIGHTS.length], boss.getZ() + Math.sin(a) * reach());
        return open(at);
    }

    private Vec3 apex() {
        return open(new Vec3(boss.getX(), boss.getY() + height() + 5, boss.getZ()));
    }

    /** false, когда серия кончилась или бить больше некого. */
    boolean tick() {
        if (lost()) {
            stop();
            return false;
        }
        OtherMods.fighting(boss);
        if (ticks < JUMP) {
            lunge();
        } else if (ticks < CALL) {
            jump();
        } else if (ticks < DIVE) {
            hover();
        } else if (ticks < LAND) {
            dive();
        } else {
            land();
        }
        if (ticks >= CALL) {
            helpers();
        }
        nanny.setDeltaMovement(Vec3.ZERO);
        nanny.hasImpulse = true; // координаты уходят игрокам каждый тик, иначе рывков не видно
        if (++ticks >= TICKS || !boss.isAlive()) {
            stop();
            return false;
        }
        return true;
    }

    void move(Vec3 at) {
        Vec3 way = at.subtract(nanny.position());
        int dots = Math.min(8, (int) (way.length() * 2) + 1);
        for (int i = 0; i < dots; i++) {
            Vec3 p = nanny.position().add(way.scale(i / (double) dots));
            level.sendParticles(trail, p.x, p.y + 1, p.z, 1, 0.06, 0.25, 0.06, 0);
        }
        nanny.setPos(at);
        Vec3 look = center().subtract(at);
        if (look.horizontalDistanceSqr() > 0.05) {
            nanny.setYRot((float) Math.toDegrees(Math.atan2(-look.x, look.z)));
        }
        nanny.yBodyRot = nanny.yHeadRot = nanny.getYRot();
    }

    /** Рывок насквозь: с одного бока на другой, удар на полпути. */
    private void lunge() {
        int i = ticks / LUNGE, step = ticks % LUNGE;
        if (step == 0) {
            from = nanny.position();
            to = side(i);
        }
        double t = (step + 1) / (double) LUNGE;
        move(from.lerp(to, t * t * (3 - 2 * t)));
        if (step == LUNGE / 2) {
            hit(1);
            slashMark(center().add(rnd(reach() * 0.5), rnd(height() * 0.3), rnd(reach() * 0.5)));
            nanny.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.9F, 1.1F + i * 0.06F);
            if (i % 5 == 0) {
                nanny.playSound(MyMod.SOUND_BLADES.get(), 0.9F, 1 + nanny.getRandom().nextFloat() * 0.15F);
            }
        }
    }

    private double rnd(double size) {
        return (nanny.getRandom().nextDouble() * 2 - 1) * size;
    }

    private void jump() {
        if (ticks == JUMP) {
            from = nanny.position();
            nanny.act(Action.FLIP, CALL - JUMP + 5);
            nanny.playSound(MyMod.SOUND_KIAI.get(), 1, 1.15F);
            level.sendParticles(ParticleTypes.CLOUD, from.x, from.y + 0.1, from.z, 14, 0.5, 0.05, 0.5, 0.08);
        }
        double t = (ticks - JUMP + 1) / (double) (CALL - JUMP);
        move(from.lerp(apex(), 1 - (1 - t) * (1 - t)));
        level.sendParticles(ParticleTypes.CHERRY_LEAVES, nanny.getX(), nanny.getY() + 1, nanny.getZ(), 2, 0.4, 0.4, 0.4, 0);
    }

    private void hover() {
        if (ticks == CALL) {
            nanny.act(Action.CALL, DIVE - CALL + 5);
            nanny.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 2, 1.2F);
            nanny.playSound(SoundEvents.BELL_RESONATE, 0.6F, 1.8F);
            float size = (float) Math.clamp(boss.getBbHeight() / 2.2, 1.6, 4);
            for (int i = 0; i < HELPERS; i++) {
                HeavenEntity seraph = HeavenEntity.call(MyMod.SERAPH.get(), level, ring(i).add(0, 8, 0), center(), size);
                helpers.add(seraph);
                level.sendParticles(ParticleTypes.END_ROD, seraph.getX(), seraph.getY() + 1, seraph.getZ(), 14, 0.4, 1.5, 0.4, 0.05);
            }
        }
        move(apex().add(0, Math.sin(ticks * 0.4) * 0.15, 0));
    }

    private Vec3 ring(int i) {
        double a = turn + i * Math.PI * 2 / HELPERS + Math.min(ticks, HELP) * 0.05, r = reach() + 2.5;
        return new Vec3(boss.getX() + Math.cos(a) * r, boss.getY() + 0.6, boss.getZ() + Math.sin(a) * r);
    }

    /** Спускаются со света и встают вокруг, потом один за другим проносятся сквозь босса с мечом и уходят в небо. */
    private void helpers() {
        for (int i = 0; i < helpers.size(); i++) {
            HeavenEntity seraph = helpers.get(i);
            if (seraph.isRemoved()) {
                continue;
            }
            int fly = ticks - HELP - i * HELP_EVERY;
            Vec3 center = center(), start = ring(i);
            if (fly <= 0) {
                double t = Math.min(1, (ticks - CALL + 1) / 7.0);
                seraph.fly(start.add(0, 8 * (1 - t) * (1 - t), 0), center);
                continue;
            }
            if (fly == 1) {
                seraph.swing();
            }
            Vec3 end = new Vec3(2 * boss.getX() - start.x, start.y, 2 * boss.getZ() - start.z);
            if (fly <= HELP_FLY * 2) {
                seraph.fly(start.lerp(end, fly / (HELP_FLY * 2.0)), end);
            } else {
                double up = fly - HELP_FLY * 2;
                seraph.fly(end.add(0, up * up * 0.35, 0), end.add(end.subtract(start)));
            }
            if (fly == HELP_FLY) {
                hit(1);
                slashMark(center.add(rnd(reach() * 0.3), rnd(height() * 0.3), rnd(reach() * 0.3)));
                level.sendParticles(ParticleTypes.END_ROD, center.x, center.y, center.z, 16, 0.4, height() * 0.3, 0.4, 0.2);
                level.playSound(null, center.x, center.y, center.z, SoundEvents.TRIDENT_THROW.value(), nanny.getSoundSource(), 1.2F, 1.3F);
                level.playSound(null, center.x, center.y, center.z, SoundEvents.AMETHYST_BLOCK_CHIME, nanny.getSoundSource(), 1.5F, 0.8F + i * 0.1F);
            }
        }
    }

    private void dive() {
        if (ticks == DIVE) {
            from = nanny.position();
            nanny.act(Action.DIVE, LAND - DIVE + 3);
            nanny.playSound(MyMod.SOUND_KIAI.get(), 1.2F, 0.95F);
        }
        double t = (ticks - DIVE + 1) / (double) (LAND - DIVE);
        move(from.lerp(new Vec3(boss.getX(), boss.getY() + height() * 0.75, boss.getZ()), t * t));
        if (ticks == LAND - 1) {
            Vec3 c = center();
            hit(HEAVY);
            level.sendParticles(ParticleTypes.FLASH, c.x, c.y, c.z, 1, 0, 0, 0, 0);
            for (int i = 0; i < 36; i++) { // звёздное кольцо по земле
                double a = i * Math.PI / 18;
                level.sendParticles(ParticleTypes.END_ROD, boss.getX() + Math.cos(a), boss.getY() + 0.3, boss.getZ() + Math.sin(a), 0, Math.cos(a), 0.05, Math.sin(a), 0.55);
            }
            level.sendParticles(ParticleTypes.CHERRY_LEAVES, c.x, c.y + 1, c.z, 40, reach() * 0.6, height() * 0.4, reach() * 0.6, 0);
            nanny.playSound(MyMod.SOUND_BLADES.get(), 1.2F, 0.8F);
            nanny.playSound(SoundEvents.GENERIC_EXPLODE.value(), 0.35F, 1.7F);
        }
    }

    private void land() {
        if (ticks == LAND) {
            from = nanny.position();
            to = side(0).with(net.minecraft.core.Direction.Axis.Y, boss.getY() + 0.1);
            nanny.act(Action.COMBO, TICKS - LAND + 5);
        }
        double t = (ticks - LAND + 1) / (double) (TICKS - LAND);
        move(from.lerp(to, 1 - (1 - t) * (1 - t)));
    }

    private void slashMark(Vec3 at) {
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 6, 0.3, 0.3, 0.3, 0.4);
    }

    /** Доля четверти; до последнего удара босс держится хотя бы на капельке здоровья, чтобы досмотреть серию. */
    private void hit(int weight) {
        boolean heavy = weight == HEAVY;
        left -= quarter * weight / WEIGHT;
        if (heavy && left < boss.getMaxHealth() * 0.01F) {
            left = 0;
        }
        OtherMods.strike(nanny, boss, heavy ? left : Math.max(left, Math.min(1, boss.getHealth())));
    }

    void stop() {
        helpers.forEach(HeavenEntity::discard);
        helpers.clear();
    }
}
