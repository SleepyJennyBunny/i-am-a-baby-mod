package com.iamababymod.entity;

import com.iamababymod.entity.NannyEntity.Action;
import com.iamababymod.entity.NannyEntity.Mood;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Сцена двух сестёр: Кетер спускается, они шепчутся лицом друг к другу, а потом обе хитро смотрят на игрока. */
class NannyDuet {
    private static final int ARRIVE = 45, BOW = 30, LINE = 60, TURN = 14, SMIRK = 50;
    private static final double HEIGHT = 2.2;

    private final NannyEntity sister, keter;
    private final ServerPlayer player;
    private Vec3 spot;
    private final String speakers;
    private final int variant;
    private int ticks;

    NannyDuet(NannyEntity sister, NannyEntity keter, ServerPlayer player, boolean first) {
        this.sister = sister;
        this.keter = keter;
        this.player = player;
        spot = keter.position();
        NannyDialog.Node node = NannyDialog.NODES.get("meet_keter");
        variant = first ? 1 : 2 + sister.getRandom().nextInt(node.lines().size() - 1);
        speakers = node.lines().get(variant - 1);
        keter.setNoGravity(true);
        keter.setPos(spot.add(0, HEIGHT, 0));
        keter.act(Action.DESCEND, ARRIVE + 5);
        sister.act(Action.WAVE, 30);
    }

    boolean joins(NannyEntity nanny) {
        return nanny == sister || nanny == keter;
    }

    /** Возвращает true, когда сцена закончилась. */
    boolean tick() {
        if (!sister.isAlive() || !keter.isAlive() || player.isRemoved() || !player.isAlive() || player.level() != sister.level() || player.distanceToSqr(sister) > 24 * 24) {
            stop();
            return true;
        }
        ServerLevel level = (ServerLevel) sister.level();
        sister.getNavigation().stop();
        keter.getNavigation().stop();
        int t = ticks++, talk = ARRIVE + BOW, turned = talk + speakers.length() * LINE;
        if (t <= ARRIVE) {
            Vec3 away = sister.position().subtract(player.position()).multiply(1, 0, 1);
            if (away.length() < 3.4) { // отходит на пару шагов, чтобы хватило места обеим
                Vec3 before = sister.position();
                sister.move(net.minecraft.world.entity.MoverType.SELF, away.normalize().scale(0.07));
                spot = spot.add(sister.position().subtract(before).multiply(1, 0, 1));
            }
            float down = Mth.clamp(t / (float) ARRIVE, 0, 1);
            down = 1 - (1 - down) * (1 - down);
            keter.setDeltaMovement(Vec3.ZERO);
            keter.setPos(spot.add(0, HEIGHT * (1 - down), 0));
            for (int i = 0; i < 2; i++) { // две светлые ленты вокруг неё
                double a = t * 0.35 + i * Math.PI, r = 1.1 - 0.5 * down;
                level.sendParticles(ParticleTypes.END_ROD, keter.getX() + Math.cos(a) * r, keter.getY() + 0.2 + t % 20 * 0.1, keter.getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0);
            }
            if (t == ARRIVE) {
                keter.setNoGravity(false);
                keter.act(Action.BOW, BOW);
                sister.act(Action.BOW, BOW);
                keter.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F, 1.4F);
                level.sendParticles(ParticleTypes.CHERRY_LEAVES, spot.x, spot.y + 1, spot.z, 25, 0.8, 0.6, 0.8, 0);
            }
        }
        if (t < turned) {
            face(sister, keter.getEyePosition());
            face(keter, sister.getEyePosition());
            if (t >= talk && (t - talk) % LINE == 0) {
                speak((t - talk) / LINE);
            }
            return false;
        }
        face(sister, player.getEyePosition());
        face(keter, player.getEyePosition());
        if (t == turned + TURN) {
            for (NannyEntity one : new NannyEntity[] {sister, keter}) {
                one.feel(Mood.SMIRK, SMIRK + 40);
                one.act(Action.POSE, SMIRK + 30);
            }
            sister.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.8F);
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new BlushPayload(true));
        }
        if (t < turned + TURN + SMIRK) {
            return false;
        }
        keter.greetAfterDuet(player, sister);
        return true;
    }

    private void speak(int i) {
        boolean keters = speakers.charAt(i) == 'K';
        NannyEntity who = keters ? keter : sister, other = keters ? sister : keter;
        who.act(i % 2 == 0 ? Action.WHISPER : Action.TALK, LINE - 8);
        if (i == speakers.length() - 1) {
            other.act(Action.GIGGLE, 40);
        }
        who.sayAloud(player, NannyDialog.text("dlg.iamababymod.meet_keter." + variant + "." + (i + 1), sister));
    }

    private static void face(NannyEntity who, Vec3 at) {
        float want = (float) Math.toDegrees(Math.atan2(at.z - who.getZ(), at.x - who.getX())) - 90;
        float yaw = Mth.rotLerp(0.25F, who.getYRot(), want);
        who.setYRot(yaw);
        who.yBodyRot = yaw;
        who.getLookControl().setLookAt(at.x, at.y, at.z, 40, 40);
    }

    void stop() {
        if (!player.isRemoved()) {
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new BlushPayload(false));
        }
        keter.setNoGravity(false);
        sister.act(Action.NONE, 0);
        keter.act(Action.NONE, 0);
    }
}
