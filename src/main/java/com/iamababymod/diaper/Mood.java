package com.iamababymod.diaper;

import com.iamababymod.Config;
import com.iamababymod.MyMod;
import com.iamababymod.entity.NannyEntity;
import com.iamababymod.entity.Story;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Настроение малыша. Хорошее помогает, плохое ничем не наказывает: няня просто предложит, что делать. */
public enum Mood {
    CALM, RESTED, PLAYED, BORED, SLEEPY, HUNGRY;

    private static final String FUN = "mymod_fun";
    /** Веселья от 0 до 100; за сутки без игр уходит почти всё. */
    static final float START = 40, NEW = 20, AGAIN = 7, FADE = 0.05F;
    private static final int MERRY = 65, DULL = 12, FRESH = 6000, TIRED = 26000;
    private static final ResourceLocation SPEED = MyMod.id("mood_speed"), HEALTH = MyMod.id("mood_health");

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    private static CompoundTag kept(Player player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG, Tag.TAG_COMPOUND)) {
            data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        return data.getCompound(Player.PERSISTED_NBT_TAG);
    }

    public static float fun(Player player) {
        CompoundTag kept = kept(player);
        return kept.contains(FUN) ? kept.getFloat(FUN) : START;
    }

    public static void setFun(Player player, float fun) {
        kept(player).putFloat(FUN, Mth.clamp(fun, 0, 100));
    }

    private static int awake(ServerPlayer player) {
        return player.getStats().getValue(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
    }

    /** Сколько осталось бодрости, в процентах. */
    static int rest(ServerPlayer player) {
        return Mth.clamp(100 - awake(player) * 100 / TIRED, 0, 100);
    }

    public static Mood of(ServerPlayer player) {
        if (player.getFoodData().getFoodLevel() <= 6) {
            return HUNGRY;
        }
        int awake = awake(player);
        if (awake >= TIRED || player.hasEffect(MyMod.DROWSY)) {
            return SLEEPY;
        }
        float fun = fun(player);
        return fun >= MERRY ? PLAYED : awake < FRESH ? RESTED : fun <= DULL ? BORED : CALM;
    }

    /** Дело из дневника: новое за сегодня веселит сильнее. Одно и то же подряд не считается. */
    public static void played(Player who, String flag, boolean fresh) {
        if (!(who instanceof ServerPlayer player) || Diary.Deed.of(flag) == null) {
            return;
        }
        DiaperData d = DiaperLogic.data(player);
        if (flag.equals(d.lastDeed) && player.tickCount - d.lastDeedAt < 600 && player.tickCount >= d.lastDeedAt) {
            return;
        }
        d.lastDeed = flag;
        d.lastDeedAt = player.tickCount;
        setFun(player, fun(player) + (fresh ? NEW : AGAIN));
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 20 == 0 && !player.isSpectator()) {
            update(player);
        }
    }

    /** Раз в секунду: веселье понемногу уходит, бонус по настроению, значок клиенту и нянино внимание. */
    public static void update(ServerPlayer player) {
        if (!player.isSleeping()) {
            setFun(player, fun(player) - FADE);
        }
        Mood mood = of(player);
        boolean bonus = Config.MOOD_BONUS.get();
        bonus(player, Attributes.MOVEMENT_SPEED, SPEED, bonus && mood == RESTED ? 0.08 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        bonus(player, Attributes.MAX_HEALTH, HEALTH, bonus && mood == PLAYED ? 4 : 0, AttributeModifier.Operation.ADD_VALUE);
        DiaperData d = DiaperLogic.data(player);
        int fun = (int) fun(player);
        if (d.moodSent != mood.ordinal() || Math.abs(d.funSent - fun) >= 4) {
            d.moodSent = mood.ordinal();
            d.funSent = fun;
            PacketDistributor.sendToPlayer(player, new Sync(mood.ordinal(), fun));
        }
        if (mood != CALM) {
            NannyEntity.notice(player, mood);
        }
    }

    private static void bonus(ServerPlayer player, Holder<Attribute> what, ResourceLocation id, double amount, AttributeModifier.Operation how) {
        AttributeInstance value = player.getAttribute(what);
        if (value == null || value.hasModifier(id) == (amount != 0)) {
            return;
        }
        if (amount == 0) {
            value.removeModifier(id);
            player.setHealth(Math.min(player.getHealth(), player.getMaxHealth()));
        } else {
            value.addTransientModifier(new AttributeModifier(id, amount, how));
        }
    }

    /** Няня уже говорила сегодня про такое настроение? */
    public static boolean noticed(Player player, Mood mood) {
        return Story.daysAgo(player, "mood_" + mood.id()) == 0;
    }

    /** Сервер -> свой игрок: какой значок показать. */
    public record Sync(int mood, int fun) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(MyMod.id("mood"));
        public static final StreamCodec<ByteBuf, Sync> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Sync::mood, ByteBufCodecs.VAR_INT, Sync::fun, Sync::new);
        /** Подставляет MyModClient. */
        public static java.util.function.Consumer<Sync> shown = s -> {};

        public void handle(IPayloadContext context) {
            shown.accept(this);
        }

        @Override
        public Type<Sync> type() {
            return TYPE;
        }
    }
}
