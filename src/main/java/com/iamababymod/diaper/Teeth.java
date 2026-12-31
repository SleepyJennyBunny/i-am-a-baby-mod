package com.iamababymod.diaper;

import com.iamababymod.MyMod;
import com.iamababymod.entity.NannyEntity;
import com.iamababymod.entity.Story;
import java.util.Comparator;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

/** Молочные зубки: три раза пожевал прорезыватель, вылез зубик. Не больше одного в день, всего двадцать. */
public final class Teeth {
    public static final int ALL = 20, CHEWS = 3;
    private static final String TEETH = "mymod_teeth", COUNT = "Count", CHEWED = "Chewed", DAY = "Day";

    private Teeth() {}

    private static CompoundTag kept(Player player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG, Tag.TAG_COMPOUND)) {
            data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        CompoundTag kept = data.getCompound(Player.PERSISTED_NBT_TAG);
        if (!kept.contains(TEETH, Tag.TAG_COMPOUND)) {
            kept.put(TEETH, new CompoundTag());
        }
        return kept.getCompound(TEETH);
    }

    public static int count(Player player) {
        return kept(player).getInt(COUNT);
    }

    /** Дожевал один раз. Возвращает true, если вылез новый зубик. */
    public static boolean chew(ServerPlayer player, long day) {
        player.removeEffect(MobEffects.CONFUSION);
        CompoundTag teeth = kept(player);
        int count = teeth.getInt(COUNT);
        boolean ready = count < ALL && !(teeth.contains(DAY) && teeth.getLong(DAY) == day);
        int chewed = ready ? teeth.getInt(CHEWED) + 1 : 0;
        if (chewed < CHEWS) {
            teeth.putInt(CHEWED, chewed);
            DiaperLogic.say(player, Phrases.random(ready ? "teether_itch" : count >= ALL ? "teether_all" : "teether", player.getRandom()));
            return false;
        }
        teeth.putInt(CHEWED, 0);
        teeth.putInt(COUNT, ++count);
        teeth.putLong(DAY, day);
        grew(player, count);
        return true;
    }

    private static void grew(ServerPlayer player, int count) {
        DiaperLogic.say(player, Component.translatable(count == ALL ? "message.iamababymod.tooth_last" : count == 1 ? "message.iamababymod.tooth_first" : "message.iamababymod.tooth", count, ALL));
        DiaperLogic.play(player, MyMod.SOUND_TOOTH.get(), 0.8F, 1);
        player.serverLevel().sendParticles(ParticleTypes.WAX_OFF, player.getX(), player.getEyeY() - 0.1, player.getZ(), 10, 0.35, 0.25, 0.35, 0);
        Mood.setFun(player, Mood.fun(player) + Mood.NEW);
        Story.set(player, "tooth");
        Milestones.award(player, "tooth", "done");
        if (count == ALL) {
            Story.set(player, "teeth_all");
            Milestones.award(player, "teeth_all", "done");
        }
        player.level().getEntitiesOfClass(NannyEntity.class, player.getBoundingBox().inflate(10), n -> n.isAlive() && !n.isAngryAt(player)).stream()
                .min(Comparator.comparingDouble(n -> n.distanceToSqr(player))).ifPresent(n -> n.praiseTooth(player, count == ALL));
    }
}
