package com.iamababymod.diaper;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import com.iamababymod.block.CozyBlock;
import com.iamababymod.block.CribBlock;
import com.iamababymod.Config;
import com.iamababymod.MyMod;
import com.iamababymod.entity.NannyEntity;
import java.lang.reflect.Field;
import java.util.List;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Засыпание: спокойствие копится до 100, до этого ночь не пропускается. */
public final class SleepLogic {
    public static final float CALM_NEEDED = 100;
    private static final int COZY_RADIUS = 4;
    private static final int HALF_DARK = 50;
    private static final int NOTE_TICKS = 14;
    /** Длина записей hum и mobile (tools/gen_sounds.py) в тиках, с запасом на тишину. */
    private static final int HUM_TICKS = 320, MOBILE_TICKS = 310;
    /** Колыбельная, полутона нотного блока (0–24). */
    private static final int[] MELODY = {16, 12, 12, 16, 12, 12, 16, 17, 16, 14, 12, 14, 9, 7};
    private static final Field SLEEP_COUNTER = ObfuscationReflectionHelper.findField(Player.class, "sleepCounter");

    private SleepLogic() {}

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player instanceof ServerPlayer serverPlayer) {
            serverTick(serverPlayer);
        } else if (player.isLocalPlayer() && player.isSleeping() && holdsNight(DiaperLogic.data(player))) {
            holdHalfDark(player);
        }
    }

    /** Клиент сам досчитывает до полной темноты; пока идёт сон, рано. */
    private static boolean holdsNight(DiaperData d) {
        return !d.asleep || d.dream > 0;
    }

    public static void serverTick(ServerPlayer player) {
        DiaperData d = DiaperLogic.data(player);
        DreamLand.backToBed(player, d);
        if (!player.isSleeping()) {
            d.dreamland = false;
            if (d.wasInBed) {
                if (d.asleep) { // поспал, значит, и молочная сонливость прошла
                    player.removeEffect(MyMod.DROWSY);
                }
                if (d.asleep && d.dreamTicks == 0) {
                    BabyLogic.wokeUp(player);
                }
                d.wasInBed = false;
                d.asleep = false;
                d.calm = 0;
                d.bedTicks = 0;
                d.napping = false;
                d.dream = d.dreamTicks = 0;
                stopStory(player, d);
                sendState(player, d);
            }
            if (d.wakeDelay > 0 && --d.wakeDelay == 0) {
                NannyEntity nanny = findNanny(player);
                if (nanny != null) {
                    nanny.wakeUp(player);
                }
            }
            return;
        }
        if (!d.wasInBed) {
            lieDown(player, d);
        }
        d.bedTicks++;
        music(player, d);
        if (d.asleep) {
            if (d.dreamTicks > 0) { // сон ещё идёт: ночь подождёт
                d.dreamTicks--;
                holdHalfDark(player);
                if (d.dreamland && d.dreamTicks == 0) {
                    d.dreamland = false;
                    DreamLand.enter(player);
                }
            }
            return;
        }
        if (d.bedTicks % 20 == 0) {
            NannyEntity nanny = findNanny(player);
            d.nannyNear = nanny != null;
            if (nanny != null) {
                findNannies(player).forEach(n -> n.sing(player));
            }
            int before = d.cozy;
            boolean teddy = d.teddyNear, song = d.lullaby;
            lookAround(player, d);
            d.lullaby &= d.nannyNear;
            d.cozy = cozy(player, d);
            if (before != d.cozy || teddy != d.teddyNear || song != d.lullaby) {
                sendState(player, d);
            }
        }
        d.calm += calmPerTick(player, d);
        story(player, d);
        if (d.bedTicks >= d.nextToss) {
            somethingHappens(player, d);
        }
        if (d.bedTicks < 100 && d.nannyNear && DreamLand.open(player) && DreamLand.missing(player, d.teddyNear, true) == 0) {
            d.calm = Math.min(d.calm, CALM_NEEDED * 0.95F); // всё готово для Страны снов: дослушаем хоть куплет колыбельной
        }
        if (d.calm >= CALM_NEEDED) {
            fallAsleep(player, d);
            return;
        }
        holdHalfDark(player);
        if (d.bedTicks >= d.phraseUntil && d.bedTicks % 10 == 0) {
            player.displayClientMessage(progressBar(d.calm), true);
        }
    }

    /** Няня напевает, мобиль играет, а с соской звучит тихая колыбельная из колокольчиков. */
    private static void music(ServerPlayer player, DiaperData d) {
        if (d.nannyNear && d.storyPage == 0 && !d.asleep) {
            if (d.bedTicks >= d.nextHum) {
                NannyEntity nanny = findNanny(player);
                if (nanny != null && !nanny.isBusy()) {
                    d.nextHum = d.bedTicks + HUM_TICKS;
                    nanny.playSound(MyMod.SOUND_HUM.get(), 0.8F, 1);
                    if (!d.lullaby) {
                        d.lullaby = true;
                        sendState(player, d);
                    }
                    com.iamababymod.entity.Story.set(player, "sung"); // теперь о колыбельной можно спросить
                }
            }
        } else if (d.mobile && d.dream != 3) {
            if (d.bedTicks % MOBILE_TICKS == 10) {
                DiaperLogic.play(player, MyMod.SOUND_MOBILE.get(), 0.4F, 1);
            }
        } else if (d.pacifier && !d.asleep && d.bedTicks % NOTE_TICKS == 0) {
            int note = MELODY[d.bedTicks / NOTE_TICKS % MELODY.length];
            DiaperLogic.play(player, MyMod.SOUND_LULLABY.get(), 0.35F, (float) Math.pow(2, (note - 12) / 12.0));
        }
    }

    private static void fallAsleep(ServerPlayer player, DiaperData d) {
        d.asleep = true;
        d.dream = 0;
        // Иногда просто проспишь до утра; с мобилем сны приходят чаще
        int missing = DreamLand.missing(player, d.teddyNear, d.lullaby);
        d.dreamland = DreamLand.chosen(player, missing);
        if (d.dreamland) {
            d.dreamTicks = DreamLand.EYES;
            DreamLand.closeEyes(player, DreamLand.EYES);
        } else if (Config.DREAMS.get() && player.getRandom().nextInt(100) < (d.mobile ? 92 : 75)) {
            d.dream = 1 + Math.max(0, player.getRandom().nextInt(4) - 1); // мультики вдвое чаще
            d.dreamTicks = DreamLand.EYES + Config.DREAM_SECONDS.get() * 20;
        }
        d.lastDream = d.dreamland ? 4 : d.dream;
        if (d.teddyNear && d.lampNear) {
            Milestones.award(player, "cozy_night", "done");
        }
        if (d.mobile) {
            com.iamababymod.entity.Story.set(player, "mobile");
        }
        if (d.theme > 0) {
            com.iamababymod.entity.Story.set(player, "crib");
            Milestones.award(player, "crib", "done");
        }
        boolean tomorrow = missing == 0 && !d.dreamland && DreamLand.open(player); // всё было готово, просто не в этот раз
        player.displayClientMessage(Component.translatable(tomorrow ? "message.iamababymod.asleep_tomorrow" : "message.iamababymod.asleep"), true);
        sendState(player, d);
    }

    // Книжка перед сном

    /** Игрок просит почитать: пока няня читает, сон терпеливо ждёт за дверью. */
    public static void askStory(ServerPlayer player) {
        DiaperData d = DiaperLogic.data(player);
        NannyEntity nanny = findNanny(player);
        if (player.isSleeping() && !d.asleep && d.storyPage == 0 && nanny != null && !nanny.isBusy()) {
            d.storyBook = d.storyBook < 0 ? player.getRandom().nextInt(100) : d.storyBook + 1;
            d.storyPage = 1;
            d.nextPage = d.bedTicks + nanny.readInBed(player, d.storyBook, 1);
        }
    }

    private static void story(ServerPlayer player, DiaperData d) {
        if (d.storyPage == 0) {
            return;
        }
        d.calm = Math.min(d.calm, CALM_NEEDED * 0.9F);
        if (d.bedTicks < d.nextPage) {
            return;
        }
        NannyEntity nanny = findNanny(player);
        int listen = nanny == null || nanny.isBusy() ? 0 : nanny.readInBed(player, d.storyBook, ++d.storyPage);
        if (listen == 0) {
            d.storyPage = 0;
        } else {
            d.nextPage = d.bedTicks + listen;
        }
    }

    private static void stopStory(ServerPlayer player, DiaperData d) {
        if (d.storyPage > 0) {
            d.storyPage = 0;
            NannyEntity nanny = findNanny(player);
            if (nanny != null) {
                nanny.stopReading();
            }
        }
    }

    private static void lieDown(ServerPlayer player, DiaperData d) {
        d.wasInBed = true;
        d.asleep = false;
        d.calm = 0;
        d.bedTicks = 0;
        d.phraseUntil = 0;
        d.sheep = 0;
        d.hugged = d.lullaby = false;
        d.nextHum = 40;
        d.dream = d.dreamTicks = 0;
        d.nextToss = tossDelay(d, player.getRandom());
        DiaperLogic.say(player, Phrases.random(d.isWet() ? "bed_wet" : d.pacifier ? "bed_pacifier" : "bed", player.getRandom()));
        NannyEntity nanny = findNanny(player);
        d.nannyNear = nanny != null;
        BlockPos pos = player.getSleepingPos().orElse(player.blockPosition());
        BlockState bed = player.level().getBlockState(pos);
        d.theme = 0;
        d.mobile = d.goodSpot = false;
        if (bed.getBlock() instanceof CribBlock crib) {
            d.theme = 1 + crib.kind.ordinal();
            d.mobile = bed.getValue(CribBlock.MOBILE);
            d.goodSpot = crib.kind.likes(player.level(), pos);
            DiaperLogic.say(player, Phrases.random(d.goodSpot ? "crib_good" : "crib_plain", player.getRandom()));
        }
        lookAround(player, d);
        d.cozy = cozy(player, d);
        sendState(player, d);
        List<NannyEntity> free = findNannies(player).stream().filter(n -> !n.isBusy()).toList();
        for (int i = 0; i < free.size(); i++) { // если няни две, укладывают вместе
            free.get(i).sing(player);
            free.get(i).tuckIn(player, i > 0);
        }
    }

    /** Сколько помощников успокаивает: от 0 до 4; мокрый подгузник отнимает двоих. */
    private static int cozy(Player player, DiaperData d) {
        int cozy = 0;
        for (boolean helper : new boolean[] {d.pacifier, d.teddyNear, d.nannyNear, player.hasEffect(MyMod.DROWSY), d.theme > 0, d.swaddle > 0}) {
            cozy += helper ? 1 : 0;
        }
        return Math.clamp(cozy - (d.isWet() ? 2 : 0), 0, 4);
    }

    /** Есть ли у кровати мишка и включённый ночник. */
    private static void lookAround(ServerPlayer player, DiaperData d) {
        d.teddyNear = d.hugged || TeddyLogic.isHolding(player);
        d.lampNear = false;
        BlockPos bed = player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(bed.offset(-COZY_RADIUS, -2, -COZY_RADIUS), bed.offset(COZY_RADIUS, 2, COZY_RADIUS))) {
            BlockState state = player.level().getBlockState(pos);
            d.teddyNear |= state.is(MyMod.TEDDY);
            d.lampNear |= state.is(MyMod.NIGHT_LIGHT) && state.getValue(CozyBlock.NightLight.LIT);
        }
    }

    /** Множители: соска 2,5; пелёнка 1,4; сонливость 2; няня 1,5; мишка 1,3; ночник 1,2; кроватка 1,3, а на любимом месте ещё 1,3; мокрый подгузник 0,3. */
    public static float calmPerTick(Player player, DiaperData d) {
        float calm = CALM_NEEDED / (Config.FALL_ASLEEP.get() * 20);
        if (d.pacifier) {
            calm *= 2.5F;
        }
        if (player.hasEffect(MyMod.DROWSY)) {
            calm *= 2;
        }
        if (d.nannyNear) {
            calm *= 1.5F;
        }
        if (d.teddyNear) {
            calm *= 1.3F;
        }
        if (d.swaddle > 0) {
            calm *= 1.4F;
        }
        if (d.lampNear) {
            calm *= 1.2F;
        }
        if (d.theme > 0) {
            calm *= d.goodSpot ? 1.7F : 1.3F;
        }
        if (d.isWet()) {
            calm *= 0.3F;
        }
        return calm;
    }

    public static float tossChance(Player player, DiaperData d) {
        float chance = d.isWet() ? 0.70F : 0.35F;
        if (d.pacifier) {
            chance -= 0.25F;
        }
        if (d.teddyNear) {
            chance -= 0.20F;
        }
        if (d.nannyNear) {
            chance -= 0.30F;
        }
        if (d.theme > 0) {
            chance -= 0.10F;
        }
        if (player.hasEffect(MyMod.DROWSY)) {
            chance -= 0.15F;
        }
        if (d.lampNear) {
            chance -= 0.10F;
        }
        return Math.max(0, chance);
    }

    private static int tossDelay(DiaperData d, RandomSource random) {
        return (d.isWet() ? 80 : 120) + d.cozy * 40 + random.nextInt(81);
    }

    private static void somethingHappens(ServerPlayer player, DiaperData d) {
        RandomSource random = player.getRandom();
        d.nextToss = d.bedTicks + tossDelay(d, random);
        if (random.nextFloat() < tossChance(player, d)) {
            d.calm = Math.max(0, d.calm - (d.isWet() ? 25 : 15));
            DiaperLogic.play(player, MyMod.SOUND_TOSS.get(), 0.6F, 1.0F);
            DiaperLogic.say(player, Phrases.random(d.isWet() ? "toss_wet" : "toss", random));
        } else if (d.pacifier) {
            PacifierLogic.suck(player);
        } else {
            DiaperLogic.say(player, Component.translatable("message.iamababymod.sheep", ++d.sheep));
        }
    }

    /** Клиент -> сервер: «Сказку, пожалуйста!» */
    public record StoryPayload() implements CustomPacketPayload {
        public static final Type<StoryPayload> TYPE = new Type<>(MyMod.id("bed_story"));
        public static final StreamCodec<ByteBuf, StoryPayload> STREAM_CODEC = StreamCodec.unit(new StoryPayload());

        public void handle(IPayloadContext context) {
            if (context.player() instanceof ServerPlayer player) {
                askStory(player);
            }
        }

        @Override
        public Type<StoryPayload> type() {
            return TYPE;
        }
    }

    private static NannyEntity findNanny(Player player) {
        return findNannies(player).stream().findFirst().orElse(null);
    }

    /** Две ближайшие няни: больше к кроватке не помещается. */
    private static List<NannyEntity> findNannies(Player player) {
        int radius = Config.LULLABY_RADIUS.get();
        List<NannyEntity> found = player.level().getEntitiesOfClass(NannyEntity.class,
                player.getBoundingBox().inflate(radius), n -> n.isAlive() && n.distanceToSqr(player) <= radius * radius);
        return found.stream().sorted(java.util.Comparator.comparingDouble(player::distanceToSqr)).limit(2).toList();
    }

    private static Component progressBar(float calm) {
        int full = Math.min(10, (int) (calm / 10));
        return Component.translatable("message.iamababymod.falling_asleep", "■".repeat(full) + "□".repeat(10 - full));
    }

    static void sendState(ServerPlayer player, DiaperData d) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new SleepStatePayload(player.getId(), d.asleep, d.cozy | (d.teddyNear ? 8 : 0) | (d.lullaby ? 16 : 0) | (DreamLand.open(player) ? 32 : 0), d.nannyNear, d.dream, d.theme));
    }

    /** Не даёт счётчику сна дойти до 100: ночь не пропускается, экран темнеет наполовину. */
    private static void holdHalfDark(Player player) {
        try {
            if (SLEEP_COUNTER.getInt(player) > HALF_DARK) {
                SLEEP_COUNTER.setInt(player, HALF_DARK);
            }
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Ночь прошла (а не игрок сам встал): рассказываем сон. */
    @SubscribeEvent
    public static void onWakeUp(PlayerWakeUpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !event.wakeImmediately() && !event.updateLevel()
                && DiaperLogic.data(player).asleep) {
            DiaperData d = DiaperLogic.data(player);
            com.iamababymod.entity.Errands.did(player, com.iamababymod.entity.NannyStyle.SAKURA);
            if (d.theme > 0) { // кроватка на любимом месте дарит эффект подольше
                player.addEffect(new net.minecraft.world.effect.MobEffectInstance(CribBlock.Kind.values()[d.theme - 1].gift, (d.goodSpot ? 180 : 45) * 20));
            }
            if (findNanny(player) != null) {
                d.wakeDelay = 25; // расскажем сон няне
            } else {
                player.sendSystemMessage(Phrases.random("dream", player.getRandom()));
            }
        }
    }
}
