package com.iamababymod.entity;

import com.iamababymod.MyMod;
import com.iamababymod.entity.NannyEntity.Action;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Запечатывание: огромного босса няня серией доводит до половины, отходит, зовёт папу, и с небес падает длань. */
class NannySeal extends NannyCombo {
    private static final int BACK = 10, FALL = 118, HIT = 130, RISE = 152, END = 170;
    private static final double SKY = 70;
    private final Vec3 pinned;
    private final float size;
    private HeavenEntity hand;

    NannySeal(NannyEntity nanny, Mob boss, DustParticleOptions trail) {
        super(nanny, boss, trail);
        pinned = boss.position();
        size = (float) Math.clamp(boss.getBbWidth() * 2, 11, 28); // в кубиках: ширина ладони
        Vec3 away = nanny.position().subtract(boss.position()).multiply(1, 0, 1);
        away = (away.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : away.normalize()).scale(reach() + size * 0.6 + 2);
        Vec3 high = open(boss.position().add(away).add(0, 1.5, 0));
        HitResult ground = level.clip(new ClipContext(high, high.add(0, -24, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, nanny));
        to = ground.getType() == HitResult.Type.MISS ? high : ground.getLocation();
        nanny.act(Action.FLIP, BACK + 2);
    }

    @Override
    boolean tick() {
        if (gone()) {
            stop();
            return false;
        }
        OtherMods.fighting(boss);
        if (ticks < BACK) {
            double t = (ticks + 1) / (double) BACK;
            move(from.lerp(to, t).add(0, Math.sin(Math.PI * t) * 2.5, 0));
        } else {
            move(to);
        }
        if (ticks > 30 && ticks < HIT) { // печать держит: никуда не уйдёт
            boss.setDeltaMovement(Vec3.ZERO);
            boss.setPos(pinned);
            boss.hasImpulse = true;
            circle();
        }
        switch (ticks) {
            case BACK + 2 -> {
                nanny.act(Action.WAVE, 25);
                nanny.shout("nanny_seal_1");
            }
            case 40 -> {
                nanny.act(Action.CALL, 200);
                nanny.shout("nanny_seal_2");
                nanny.playSound(SoundEvents.BEACON_ACTIVATE, 2, 0.7F);
            }
            case 72 -> {
                nanny.shout("nanny_seal_3");
                sky(SoundEvents.BELL_BLOCK, 4, 0.5F);
            }
            case 104 -> {
                nanny.shout("nanny_seal_4");
                sky(SoundEvents.BELL_RESONATE, 4, 0.6F);
            }
            default -> {}
        }
        hand();
        nanny.setDeltaMovement(Vec3.ZERO);
        nanny.hasImpulse = true;
        if (++ticks >= END) {
            stop();
            return false;
        }
        return true;
    }

    /** Длань добивает на HIT, но досматриваем до конца, даже если босса уже нет. */
    private boolean gone() {
        return ticks <= HIT && super.lost();
    }

    private void sky(net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
        level.playSound(null, pinned.x, pinned.y + 8, pinned.z, sound, nanny.getSoundSource(), volume, pitch);
    }

    /** Печать на земле: два золотых круга и столб света. */
    private void circle() {
        double r = size * 0.6;
        for (int i = 0; i < 10; i++) {
            double a = ticks * 0.11 + i * Math.PI / 5, b = -ticks * 0.07 + i * Math.PI / 5;
            level.sendParticles(ParticleTypes.END_ROD, pinned.x + Math.cos(a) * r, pinned.y + 0.15, pinned.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
            level.sendParticles(GOLD, pinned.x + Math.cos(b) * r * 0.65, pinned.y + 0.15, pinned.z + Math.sin(b) * r * 0.65, 1, 0, 0, 0, 0);
        }
        if (ticks > 72) {
            level.sendParticles(ParticleTypes.END_ROD, pinned.x, pinned.y + 14, pinned.z, 6, r * 0.4, 9, r * 0.4, 0);
        }
    }

    private void hand() {
        double top = Math.min(height() * 0.5, 4); // ладонь вминает босса в землю
        Vec3 look = nanny.position();
        if (ticks == FALL - 14) {
            hand = HeavenEntity.call(MyMod.HEAVEN_HAND.get(), level, pinned.add(0, SKY, 0), look, size);
        }
        if (hand == null) {
            return;
        }
        double y = ticks < FALL ? SKY : ticks <= HIT ? top + (SKY - top) * (1 - Math.pow((ticks - FALL) / (double) (HIT - FALL), 2))
                : ticks < RISE ? top : top + Math.pow(ticks - RISE, 2) * 0.25;
        hand.fly(pinned.add(0, y, 0), look);
        if (ticks != HIT) {
            return;
        }
        OtherMods.strike(nanny, boss, 0);
        sky(SoundEvents.GENERIC_EXPLODE.value(), 4, 0.5F);
        sky(SoundEvents.LIGHTNING_BOLT_THUNDER, 4, 0.7F);
        level.sendParticles(ParticleTypes.FLASH, pinned.x, pinned.y + 2, pinned.z, 3, size * 0.3, 1, size * 0.3, 0);
        level.sendParticles(ParticleTypes.EXPLOSION, pinned.x, pinned.y + 0.5, pinned.z, 14, size * 0.4, 0.4, size * 0.4, 0);
        for (int ring = 0; ring < 3; ring++) {
            for (int i = 0; i < 48; i++) {
                double a = i * Math.PI / 24, speed = 0.5 + ring * 0.35;
                level.sendParticles(ring == 1 ? ParticleTypes.CLOUD : ParticleTypes.END_ROD, pinned.x + Math.cos(a) * size * 0.4, pinned.y + 0.3, pinned.z + Math.sin(a) * size * 0.4, 0, Math.cos(a), 0.06, Math.sin(a), speed);
            }
        }
    }

    @Override
    void stop() {
        super.stop();
        if (hand != null) {
            hand.discard();
        }
    }
}
