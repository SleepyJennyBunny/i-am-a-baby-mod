package com.iamababymod.entity;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;

/** Что игрок уже узнал и пережил. Общее для всех нянь, переживает смерть. */
public final class Story {
    private static final String FLAGS = "mymod_story", NANNIES = "mymod_nannies", DAYS = "mymod_days";
    /** Метка из версии 1.2.0: Кетер уже приходила. */
    private static final String OLD_KETER = "mymod_keter";

    private Story() {}

    private static CompoundTag kept(Player player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG, Tag.TAG_COMPOUND)) {
            data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        return data.getCompound(Player.PERSISTED_NBT_TAG);
    }

    public static boolean has(Player player, String flag) {
        CompoundTag kept = kept(player);
        return kept.getCompound(FLAGS).getBoolean(flag) || flag.equals("keter_met") && kept.getBoolean(OLD_KETER);
    }

    public static void set(Player player, String flag) {
        CompoundTag kept = kept(player), flags = kept.getCompound(FLAGS);
        boolean first = !flags.getBoolean(flag);
        flags.putBoolean(flag, true);
        kept.put(FLAGS, flags);
        if (flag.indexOf(':') < 0) {
            today(player, flag);
        }
        if (first) {
            com.iamababymod.diaper.Album.moment(player, flag);
        }
    }

    /** Записать, что это было сегодня, без странички в альбоме. */
    public static void today(Player player, String deed) {
        CompoundTag kept = kept(player), days = kept.getCompound(DAYS);
        boolean fresh = daysAgo(player, deed) != 0;
        days.putLong(deed, day(player));
        kept.put(DAYS, days);
        com.iamababymod.diaper.Mood.played(player, deed, fresh);
    }

    private static long day(Player player) {
        return player.level().getDayTime() / 24000;
    }

    /** Сколько дней прошло: 0 — сегодня, 1 — вчера, -1 — никогда. Если время открутили назад, тоже никогда. */
    public static long daysAgo(Player player, String deed) {
        CompoundTag days = kept(player).getCompound(DAYS);
        return days.contains(deed) ? Math.max(-1, day(player) - days.getLong(deed)) : -1;
    }

    /** Для автотестов и показа: как будто это было столько дней назад. */
    public static void pretend(Player player, String deed, int ago) {
        CompoundTag kept = kept(player), days = kept.getCompound(DAYS);
        days.putLong(deed, day(player) - ago);
        kept.put(DAYS, days);
    }

    /** Сколько разных нянь знает игрок; больше двух считать незачем. */
    public static int nannies(Player player) {
        return kept(player).getList(NANNIES, Tag.TAG_INT_ARRAY).size();
    }

    static void meet(Player player, UUID nanny) {
        CompoundTag kept = kept(player);
        ListTag list = kept.getList(NANNIES, Tag.TAG_INT_ARRAY);
        Tag id = NbtUtils.createUUID(nanny);
        if (list.size() < 2 && !list.contains(id)) {
            list.add(id);
            kept.put(NANNIES, list);
            if (list.size() == 1) {
                set(player, "met");
            }
        }
    }
}
