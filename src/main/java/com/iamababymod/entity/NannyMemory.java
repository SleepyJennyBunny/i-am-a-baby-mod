package com.iamababymod.entity;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

/** Что няня помнит об одном игроке. */
class NannyMemory {
    static final int MIN_TRUST = -20;

    boolean known;
    int trust;
    int talks;
    long lastBottleDay = -1;
    long angryDay = -1;
    long lastMet;
    long lastGreetDay = -1;
    long giftDay = -1;
    long snackDay = -1;
    /** Сколько доверия принесли разговоры за сегодня. */
    long chatDay = -1;
    int chatTrust;
    boolean teddyGiven;
    long patDay = -1;
    /** Сколько раз игрок убежал от знакомства и когда можно догонять снова; не сохраняется. */
    int snubs;
    long chaseAgain;
    /** В какой день няня заводила речь об этом. */
    final Map<String, Long> opened = new HashMap<>();
    /** Ответы на вопросы няни: вопрос -> номер ответа. */
    final Map<String, Integer> answers = new HashMap<>();
    /** Какие ответы няня уже вспоминала и какие темы с ней обсудили. */
    final Set<String> recalled = new HashSet<>();
    final Set<String> seen = new HashSet<>();

    enum Level {
        STRANGER, ACQUAINTANCE, PAL, FRIEND, CLOSE, BEST, FAMILY;

        private static final int[] TRUST = {5, 10, 15, 25, 35, 60};

        static Level of(int trust) {
            int level = 0;
            while (level < TRUST.length && trust >= TRUST[level]) {
                level++;
            }
            return values()[level];
        }

        boolean atLeast(Level other) {
            return ordinal() >= other.ordinal();
        }
    }

    Level level() {
        return Level.of(trust);
    }

    CompoundTag save(UUID player) {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("Player", player);
        tag.putBoolean("Known", known);
        tag.putInt("Trust", trust);
        tag.putInt("Talks", talks);
        tag.putLong("LastBottleDay", lastBottleDay);
        tag.putLong("AngryDay", angryDay);
        tag.putLong("LastMet", lastMet);
        tag.putLong("LastGreetDay", lastGreetDay);
        tag.putLong("GiftDay", giftDay);
        tag.putLong("SnackDay", snackDay);
        tag.putLong("ChatDay", chatDay);
        tag.putInt("ChatTrust", chatTrust);
        tag.putLong("PatDay", patDay);
        tag.putBoolean("TeddyGiven", teddyGiven);
        CompoundTag days = new CompoundTag();
        opened.forEach(days::putLong);
        tag.put("Opened", days);
        CompoundTag replies = new CompoundTag();
        answers.forEach(replies::putInt);
        tag.put("Replies", replies);
        tag.put("Recalled", list(recalled));
        tag.put("Seen", list(seen));
        return tag;
    }

    static NannyMemory load(CompoundTag tag) {
        NannyMemory m = new NannyMemory();
        m.known = tag.getBoolean("Known");
        m.trust = tag.getInt("Trust");
        m.talks = tag.getInt("Talks");
        m.lastBottleDay = tag.getLong("LastBottleDay");
        m.angryDay = tag.getLong("AngryDay");
        m.lastMet = tag.getLong("LastMet");
        m.lastGreetDay = tag.getLong("LastGreetDay");
        if (tag.contains("GiftDay")) { // у нянь из версии 1.0.0 этих полей нет
            m.giftDay = tag.getLong("GiftDay");
            m.snackDay = tag.getLong("SnackDay");
            m.teddyGiven = tag.getBoolean("TeddyGiven");
        }
        if (tag.contains("ChatDay")) {
            m.chatDay = tag.getLong("ChatDay");
            m.chatTrust = tag.getInt("ChatTrust");
            m.patDay = tag.getLong("PatDay");
        }
        CompoundTag days = tag.getCompound("Opened");
        days.getAllKeys().forEach(id -> m.opened.put(id, days.getLong(id)));
        CompoundTag replies = tag.getCompound("Replies");
        replies.getAllKeys().forEach(q -> m.answers.put(q, replies.getInt(q)));
        tag.getList("Recalled", Tag.TAG_STRING).forEach(s -> m.recalled.add(s.getAsString()));
        tag.getList("Seen", Tag.TAG_STRING).forEach(s -> m.seen.add(s.getAsString()));
        return m;
    }

    private static ListTag list(Collection<String> from) {
        ListTag out = new ListTag();
        from.forEach(s -> out.add(StringTag.valueOf(s)));
        return out;
    }
}
