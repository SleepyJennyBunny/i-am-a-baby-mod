package com.iamababymod.diaper;

import com.iamababymod.Config;
import com.iamababymod.MyMod;
import com.iamababymod.block.CribBlock;
import com.iamababymod.block.RockerBlock;
import com.iamababymod.entity.DreamWhale;
import com.iamababymod.entity.SeatEntity;
import com.iamababymod.entity.Story;
import com.iamababymod.entity.StrollerEntity;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.locks.LockSupport;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Страна снов: вместо мультика игрок сам попадает в сон. Пускают только с подгузником, соской, мишкой и под колыбельную
 * няни, всё сразу: в кровати, в коляске или в качалке. Там не больно, ничего не сломать, а Q будит.
 */
public final class DreamLand {
    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, MyMod.id("dreamland"));
    /** Сколько сундучков в одном сне: по одному на остров. */
    public static final int CHESTS = 5;
    private static final String HOME = "mymod_dream_home", PROMISE = "mymod_dream_star", ROLL = "mymod_dream_roll", SONG_AT = "mymod_dream_song";
    /** Чего не хватает для сна, битами. Те же числа видит клиент (SleepyClient). */
    public static final int DIAPER = 1, PACIFIER = 2, TEDDY = 4, SONG = 8;
    private static final int TEDDY_RADIUS = 4, SONG_PAUSE = 6000;
    private static final int PLOT = 1024, BACK_TO_BED = 12;
    /** Раньше не просыпаемся: дом ещё выгружается, а вернуться в наполовину убранный мир игре тяжело. */
    private static final int SETTLE = 60;
    /** Сколько глазки закрываются перед сном и перед дорогой домой. */
    public static final int EYES = 100, EYES_HOME = 24;

    /** Один сон одного игрока. */
    private static final class Visit {
        BlockPos start = BlockPos.ZERO;
        Vec3 safe = Vec3.ZERO;
        int left, opened, jumps, age, toys, closing;
        boolean wake;
        @Nullable
        DreamWhale whale;
        @Nullable
        com.iamababymod.entity.DreamTeddy teddy;
        DreamBuilder.Theme theme = DreamBuilder.Theme.CLOUDS;
        DreamBuilder.Dream dream = new DreamBuilder.Dream(BlockPos.ZERO, java.util.List.of(), java.util.List.of(), java.util.List.of());
    }

    private static final Map<UUID, Visit> VISITS = new HashMap<>();

    private DreamLand() {}

    public static boolean in(Level level) {
        return level.dimension() == LEVEL;
    }

    public static boolean promised(Player player) {
        return player.getPersistentData().getBoolean(PROMISE);
    }

    public static void promise(Player player, boolean on) {
        player.getPersistentData().putBoolean(PROMISE, on);
    }

    public static boolean open(ServerPlayer player) {
        return Config.DREAMLAND.get() && player.server.getLevel(LEVEL) != null;
    }

    /** Мишка с собой: в руке, обнят в кровати или сидит рядышком. */
    public static boolean teddy(ServerPlayer player) {
        BlockPos at = player.blockPosition();
        return TeddyLogic.isHolding(player) || player.isSleeping() && DiaperLogic.data(player).hugged
                || BlockPos.betweenClosedStream(at.offset(-TEDDY_RADIUS, -2, -TEDDY_RADIUS), at.offset(TEDDY_RADIUS, 2, TEDDY_RADIUS)).anyMatch(p -> player.level().getBlockState(p).is(MyMod.TEDDY));
    }

    /** Чего не хватает, чтобы попасть в Страну снов; 0 — всё на месте. */
    public static int missing(ServerPlayer player, boolean teddy, boolean song) {
        DiaperData d = DiaperLogic.data(player);
        boolean roll = d.swaddle > 0; // рулетику мишку не обнять: хватит соски и песенки
        return (d.worn || roll ? 0 : DIAPER) | (d.pacifier ? 0 : PACIFIER) | (teddy || roll ? 0 : TEDDY) | (song ? 0 : SONG);
    }

    /** «Для Страны снов не хватает: соска, мишка». */
    public static Component missingText(int missing) {
        net.minecraft.network.chat.MutableComponent list = Component.empty();
        for (int bit = 0; bit < 4; bit++) {
            if ((missing & 1 << bit) != 0) {
                list.append(list.getSiblings().isEmpty() ? "" : ", ").append(Component.translatable("message.iamababymod.dream_need." + bit));
            }
        }
        return Component.translatable("message.iamababymod.dream_missing", list);
    }

    /**
     * Приснится ли Страна снов. Без подгузника, соски, мишки и колыбельной туда не попасть, и звёздочка тогда ждёт дальше.
     * Когда всё есть, первый раз наверняка, а потом как повезёт, но два раза подряд мимо не бывает.
     */
    public static boolean chosen(ServerPlayer player, int missing) {
        if (!open(player) || missing != 0) {
            return false;
        }
        CompoundTag data = player.getPersistentData();
        boolean sure = promised(player) || !data.getBoolean(ROLL);
        boolean go = sure || player.getRandom().nextInt(100) < Config.DREAMLAND_CHANCE.get();
        promise(player, false);
        data.putBoolean(ROLL, go);
        return go;
    }

    /** Игрока укачивают в качалке, и всё для сна при нём: свободная няня рядом подойдёт и споёт. */
    public static void singAt(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        long now = player.level().getGameTime();
        if (!open(player) || now < data.getLong(SONG_AT) && data.getLong(SONG_AT) - now <= SONG_PAUSE || missing(player, teddy(player), true) != 0) {
            return;
        }
        for (com.iamababymod.entity.NannyEntity nanny : player.level().getEntitiesOfClass(com.iamababymod.entity.NannyEntity.class, player.getBoundingBox().inflate(10))) {
            if (nanny.isFree() && !nanny.isAngryAt(player) && nanny.play().lullaby(player)) {
                data.putLong(SONG_AT, now + SONG_PAUSE);
                return;
            }
        }
    }

    /** Глазки начинают закрываться; через столько же тиков зовут enter или leave. */
    public static void closeEyes(ServerPlayer player, int ticks) {
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new Eyelids(ticks));
    }

    /** Сервер -> игрок: глазки закрываются за столько тиков, а в новом мире откроются сами. */
    public record Eyelids(int ticks) implements CustomPacketPayload {
        public static final Type<Eyelids> TYPE = new Type<>(MyMod.id("eyelids"));
        public static final StreamCodec<ByteBuf, Eyelids> STREAM_CODEC = net.minecraft.network.codec.ByteBufCodecs.VAR_INT.map(Eyelids::new, Eyelids::ticks);
        public static java.util.function.IntConsumer show = ticks -> {};

        public void handle(IPayloadContext context) {
            show.accept(ticks);
        }

        @Override
        public Type<Eyelids> type() {
            return TYPE;
        }
    }

    /** Глазки закрылись: в сон. */
    public static void enter(ServerPlayer player) {
        ServerLevel dream = player.server.getLevel(LEVEL);
        net.minecraft.world.entity.Entity ride = player.getVehicle();
        boolean stroller = ride instanceof StrollerEntity, rocker = ride instanceof SeatEntity seat && seat.rocking(), arms = ride instanceof com.iamababymod.entity.NannyEntity;
        if (dream == null || !player.isSleeping() && !stroller && !rocker && !arms) {
            return;
        }
        DiaperData d = DiaperLogic.data(player);
        CompoundTag home = new CompoundTag();
        if (stroller || arms) { // коляска или нянины ручки: туда же и вернёмся
            home.putUUID("Stroller", ride.getUUID());
        } else {
            home.putLong(rocker ? "Rocker" : "Bed", rocker ? ((SeatEntity) ride).home().asLong() : player.getSleepingPos().orElse(player.blockPosition()).asLong());
        }
        DreamBuilder.Theme theme = player.isSleeping() ? themeOf(player.level().getBlockState(player.getSleepingPos().orElse(player.blockPosition()))) : DreamBuilder.Theme.CLOUDS;
        d.asleep = d.wasInBed = false; // не проснулся, а уснул крепче
        d.dream = d.dreamTicks = 0;
        d.calm = d.bedTicks = 0;
        if (player.isSleeping()) {
            player.stopSleepInBed(true, true);
            SleepLogic.sendState(player, d);
        }
        SwaddleLogic.letGo(player);
        if (d.swaddle > 0) { // во сне ручки и ножки свободны, а рулетик ждёт дома
            home.putInt("Swaddle", d.swaddle);
            home.putBoolean("Bow", d.swaddleBow);
            d.swaddle = d.wriggles = 0;
            d.swaddleBow = false;
            DiaperLogic.sync(player);
        }
        home.putString("Level", player.level().dimension().location().toString());
        home.putDouble("X", player.getX());
        home.putDouble("Y", player.getY());
        home.putDouble("Z", player.getZ());
        home.putFloat("Yaw", player.getYRot());
        player.getPersistentData().put(HOME, home);
        begin(player, dream, theme);
    }

    /** Какой сон навевает эта кровать. */
    public static DreamBuilder.Theme themeOf(BlockState bed) {
        return bed.getBlock() instanceof CribBlock crib ? DreamBuilder.Theme.values()[1 + crib.kind.ordinal()] : DreamBuilder.Theme.CLOUDS;
    }

    /** Построить сон и перенести туда игрока. */
    public static void begin(ServerPlayer player, ServerLevel dream, DreamBuilder.Theme theme) {
        Visit visit = new Visit();
        visit.theme = theme;
        visit.left = Config.DREAMLAND_SECONDS.get() * 20;
        visit.start = new BlockPos(freePlot() * PLOT, DreamBuilder.HEIGHT, theme.z());
        VISITS.put(player.getUUID(), visit);
        visit.dream = DreamBuilder.build(dream, visit.start, theme, player.getRandom());
        visit.safe = visit.dream.first().getBottomCenter();
        player.teleportTo(dream, visit.safe.x, visit.safe.y, visit.safe.z, DreamBuilder.START_YAW, 5);
        player.connection.send(new ClientboundSetTitlesAnimationPacket(15, 50, 25));
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("message.iamababymod.dreamland_hint")));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.translatable(theme == DreamBuilder.Theme.CLOUDS ? "message.iamababymod.dreamland" : "message.iamababymod.dreamland." + theme.key())));
        if (theme == DreamBuilder.Theme.SPACE) {
            weight(player, true);
        }
        DiaperLogic.play(player, MyMod.SOUND_MOBILE.get(), 0.7F, 1);
    }

    /** Кит и мишка приходят, когда облака вокруг уже загрузились, и возвращаются, если отстали и выгрузились. */
    private static void company(ServerPlayer player, Visit visit) {
        ServerLevel dream = player.serverLevel();
        if (visit.teddy == null || visit.teddy.isRemoved()) {
            Vec3 at = visit.safe.add(visit.age < 40 ? 1.4 : 0, 0, visit.age < 40 ? 0.6 : 0);
            if (dream.isPositionEntityTicking(BlockPos.containing(at))) {
                visit.teddy = MyMod.DREAM_TEDDY.get().create(dream);
                visit.teddy.follow(player, at);
                dream.addFreshEntity(visit.teddy);
            }
        }
        if (visit.whale == null || visit.whale.isRemoved()) {
            DreamWhale whale = MyMod.DREAM_WHALE.get().create(dream);
            whale.route(visit.dream);
            whale.waitNear(player);
            if (dream.isPositionEntityTicking(whale.blockPosition())) {
                visit.whale = whale;
                dream.addFreshEntity(whale);
            }
        }
    }

    /** На Луне всё лёгкое: и прыжок, и ты. */
    private static void weight(ServerPlayer player, boolean light) {
        var gravity = player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY);
        ResourceLocation id = MyMod.id("dream_moon");
        gravity.removeModifier(id);
        if (light) {
            gravity.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(id, -0.55, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    /** Закрытый сундучок, до которого отсюда ближе всего, или null. */
    @Nullable
    public static BlockPos nearestChest(ServerPlayer player) {
        Visit visit = visit(player);
        return visit == null ? null : visit.dream.chests().stream().filter(p -> player.level().getBlockState(p).is(MyMod.STAR_CHEST) && !player.level().getBlockState(p).getValue(com.iamababymod.block.StarChestBlock.OPEN))
                .min(java.util.Comparator.comparingDouble(p -> p.distSqr(player.blockPosition()))).orElse(null);
    }

    /** Для проверок: что сейчас снится. */
    @Nullable
    public static DreamBuilder.Dream dreamForTest(ServerPlayer player) {
        Visit visit = VISITS.get(player.getUUID());
        return visit == null ? null : visit.dream;
    }

    /** Участки по кругу: занятый чужим сном не трогаем. */
    private static int freePlot() {
        for (int plot = 0; ; plot++) {
            int x = plot * PLOT;
            if (VISITS.values().stream().noneMatch(v -> v.start.getX() == x)) {
                return plot;
            }
        }
    }

    /** Домой. byItself: сон досмотрен, и игрок досыпает ночь в той же кровати; иначе проснулся сам. */
    public static void leave(ServerPlayer player, boolean byItself) {
        Visit visit = VISITS.remove(player.getUUID());
        CompoundTag home = player.getPersistentData().getCompound(HOME);
        player.getPersistentData().remove(HOME);
        player.stopRiding();
        if (visit != null && visit.whale != null) {
            visit.whale.discard();
        }
        if (visit != null && visit.teddy != null) {
            visit.teddy.discard();
        }
        weight(player, false);
        ServerLevel level = home.isEmpty() ? null : player.server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(home.getString("Level"))));
        player.fallDistance = 0;
        player.setDeltaMovement(Vec3.ZERO);
        if (level == null) {
            level = player.server.overworld();
            BlockPos spawn = level.getSharedSpawnPos();
            player.teleportTo(level, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, 0, 0);
            return;
        }
        player.teleportTo(level, home.getDouble("X"), home.getDouble("Y"), home.getDouble("Z"), home.getFloat("Yaw"), 0);
        DiaperData d = DiaperLogic.data(player);
        d.lastDream = 4;
        d.swaddle = home.getInt("Swaddle");
        d.swaddleBow = home.getBoolean("Bow");
        d.wriggles = 0;
        DiaperLogic.sync(player);
        DiaperLogic.say(player, Phrases.random(byItself ? "dreamland_end" : "dreamland_wake", player.getRandom()));
        d.backTo = home.hasUUID("Stroller") ? home.getUUID("Stroller") : null;
        d.backToRocker = home.contains("Rocker");
        if (byItself || d.backTo != null || d.backToRocker) { // в коляску и качалку возвращаемся, даже если проснулись сами
            d.backToBed = BACK_TO_BED;
            d.bedPos = BlockPos.of(home.getLong(d.backToRocker ? "Rocker" : "Bed"));
        }
    }

    /** Немного погодя после возвращения: снова в кровать, уже спящим, чтобы ночь прошла как обычно. */
    static void backToBed(ServerPlayer player, DiaperData d) {
        if (d.backToBed == 0 || --d.backToBed > 0 || player.isSleeping()) {
            return;
        }
        if (d.backTo != null) {
            if (player.serverLevel().getEntity(d.backTo) instanceof StrollerEntity stroller && !stroller.isVehicle() && stroller.distanceToSqr(player) < 256) {
                player.startRiding(stroller, true);
            }
            if (d.swaddle > 0 && player.serverLevel().getEntity(d.backTo) instanceof com.iamababymod.entity.NannyEntity nanny && nanny.isFree() && nanny.distanceToSqr(player) < 256) {
                nanny.carry().take(player);
            }
            d.backTo = null;
            return;
        }
        if (d.backToRocker) {
            d.backToRocker = false;
            BlockState state = player.level().getBlockState(d.bedPos);
            if (state.getBlock() instanceof RockerBlock && player.getVehicle() == null) {
                SeatEntity.sit(player, d.bedPos, state);
            }
            return;
        }
        if (!player.level().getBlockState(d.bedPos).isBed(player.level(), d.bedPos, player) || player.startSleepInBed(d.bedPos).right().isEmpty()) {
            return; // уже утро или кровать унесли
        }
        d.wasInBed = d.asleep = true;
        d.bedTicks = 0;
        d.dream = d.dreamTicks = 0;
        d.theme = player.level().getBlockState(d.bedPos).getBlock() instanceof CribBlock crib ? 1 + crib.kind.ordinal() : 0;
        SleepLogic.sendState(player, d);
    }

    @Nullable
    private static Visit visit(ServerPlayer player) {
        return in(player.level()) ? VISITS.get(player.getUUID()) : null;
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!in(player.level())) {
            VISITS.remove(player.getUUID());
            return;
        }
        Visit visit = VISITS.get(player.getUUID());
        if (visit == null) { // гость без сна: заглянул командой
            if (player.getY() < DreamBuilder.HEIGHT - 60 && !player.isSpectator()) {
                leave(player, false);
            }
            return;
        }
        if (player.getY() < DreamBuilder.HEIGHT - 26) {
            player.teleportTo(player.serverLevel(), visit.safe.x, visit.safe.y + 0.3, visit.safe.z, player.getYRot(), player.getXRot());
            player.setDeltaMovement(Vec3.ZERO);
            player.fallDistance = 0;
            DiaperLogic.say(player, Phrases.random("dreamland_fall", player.getRandom()));
            DiaperLogic.play(player, MyMod.SOUND_PUFF.get(), 0.6F, 1.2F);
        } else if (player.onGround() && !player.isPassenger() && player.tickCount % 10 == 0) {
            BlockPos under = player.blockPosition().below();
            if (player.level().getBlockState(under).isCollisionShapeFullBlock(player.level(), under)) {
                visit.safe = player.blockPosition().getBottomCenter();
            }
        }
        visit.left--;
        if (player.tickCount % 10 == 0) {
            company(player, visit);
        }
        if (visit.theme == DreamBuilder.Theme.SEA && player.tickCount % 20 == 0) { // в этом море дышится
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WATER_BREATHING, 100, 0, true, false, false));
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DOLPHINS_GRACE, 100, 0, true, false, false));
            if (player.isUnderWater()) {
                Story.set(player, "dream_sea");
            }
        } else if (visit.theme == DreamBuilder.Theme.SPACE && player.onGround() && visit.age % 100 == 99) {
            Story.set(player, "dream_moon");
        }
        visit.age++;
        if (visit.closing == 0 && (visit.age >= SETTLE && visit.wake || visit.left <= EYES_HOME)) {
            visit.closing = EYES_HOME;
            closeEyes(player, EYES_HOME);
        } else if (visit.closing > 0 && --visit.closing == 0) {
            leave(player, !visit.wake);
            return;
        }
        if (visit.left % 20 == 0 && visit.left > 0 && (visit.left <= 200 || visit.left % 200 == 0)) {
            player.displayClientMessage(Component.translatable(visit.left <= 200 ? "message.iamababymod.dreamland_melts" : "message.iamababymod.dreamland_left",
                    visit.left / 20, visit.opened, CHESTS), true);
        }
        if (visit.left % 310 == 0) {
            DiaperLogic.play(player, MyMod.SOUND_MOBILE.get(), 0.35F, 1);
        }
    }

    /** Овечка подбросила. */
    public static void jumped(ServerPlayer player) {
        Story.set(player, "dream_sheep");
        Visit visit = visit(player);
        if (visit != null && ++visit.jumps % 5 == 1) {
            DiaperLogic.say(player, Phrases.random("dreamland_sheep", player.getRandom()));
        }
    }

    /** Открыл сундучок. За все пять ещё и звёздочка. */
    public static void treasure(ServerPlayer player, BlockPos pos) {
        RandomSource random = player.getRandom();
        ServerLevel level = player.serverLevel();
        DiaperLogic.give(player, prize(random));
        DiaperLogic.give(player, new ItemStack(random.nextBoolean() ? Items.COOKIE : Items.AMETHYST_SHARD, 2 + random.nextInt(4)));
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, player.getSoundSource(), 1.5F, 1.2F);
        level.playSound(null, pos, MyMod.SOUND_LULLABY.get(), player.getSoundSource(), 0.8F, 1.6F);
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 24, 0.2, 0.2, 0.2, 0.12);
        Story.set(player, "dreamland");
        Milestones.award(player, "dreamland", "done");
        Visit visit = visit(player);
        if (visit == null) {
            return;
        }
        visit.opened++;
        if (DreamToy.find(player, visit.theme, visit.opened == CHESTS && visit.toys == 0, random)) {
            visit.toys++;
        }
        DiaperArt.treasure(player, random);
        DiaperLogic.say(player, Component.translatable("message.iamababymod.dreamland_chest", visit.opened, CHESTS));
        if (visit.opened == CHESTS) {
            DiaperLogic.give(player, new ItemStack(MyMod.DREAM_STAR.get()));
            DiaperLogic.play(player, SoundEvents.PLAYER_LEVELUP, 0.5F, 1.5F);
            DiaperLogic.say(player, Phrases.random("dreamland_all", random));
            Milestones.award(player, "dream_all", "done");
        }
    }

    private static ItemStack prize(RandomSource random) {
        return switch (random.nextInt(7)) {
            case 0, 1 -> new ItemStack(MyMod.DREAM_CLOUD_ITEM.get(), 4 + random.nextInt(5));
            case 2 -> new ItemStack(MyMod.CUSHION_ITEM.get(), 4 + random.nextInt(5));
            case 3 -> new ItemStack(MyMod.BLANKET_ITEM.get(), 3 + random.nextInt(4));
            case 4 -> new ItemStack(Items.GOLDEN_APPLE);
            case 5 -> new ItemStack(Items.EMERALD, 2 + random.nextInt(3));
            default -> new ItemStack(Items.GLOW_BERRIES, 6);
        };
    }

    // Во сне не больно и ничего не сломать

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Player player && in(player.level()) && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (in(event.getPlayer().level()) && !event.getPlayer().isCreative()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (in(event.getLevel()) && !event.getEntity().isCreative()) {
            event.setUseItem(TriState.FALSE);
        }
    }

    @SubscribeEvent
    public static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        if (in(event.getLevel()) && !event.getEntity().isCreative() && event.getItemStack().getItem() instanceof BucketItem) {
            event.setCanceled(true);
        }
    }

    /** Вышел из игры посреди сна: проснётся у своей кровати. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && in(player.level()) && player.getPersistentData().contains(HOME)) {
            leave(player, false);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        VISITS.remove(event.getEntity().getUUID());
        if (event.getEntity() instanceof ServerPlayer player && in(player.level())) {
            player.stopRiding(); // иначе кит сохранится вместе с игроком
        }
    }

    /**
     * Мир закрывают. Если облака ещё достраиваются, сохранение игры крутилось бы вечно: участок ждёт соседей, а соседям
     * уже не дают слова. Поэтому сперва спокойно доделываем начатое.
     */
    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent event) {
        VISITS.clear();
        ServerLevel dream = event.getServer().getLevel(LEVEL);
        if (dream == null) {
            return;
        }
        long now = Util.getMillis(), end = now + 5000, quiet = now + 300;
        while (now < end && now < quiet) {
            boolean busy = false;
            for (ServerLevel level : event.getServer().getAllLevels()) {
                busy |= level.getChunkSource().pollTask();
            }
            if (!busy) {
                LockSupport.parkNanos(1_000_000);
            }
            now = Util.getMillis();
            if (busy) {
                quiet = now + 300;
            }
        }
    }

    /** Клиент -> сервер: нажал Q во сне. */
    public record Wake() implements CustomPacketPayload {
        public static final Type<Wake> TYPE = new Type<>(MyMod.id("dream_wake"));
        public static final StreamCodec<ByteBuf, Wake> STREAM_CODEC = StreamCodec.unit(new Wake());

        public void handle(IPayloadContext context) {
            if (context.player() instanceof ServerPlayer player && visit(player) instanceof Visit visit) {
                visit.wake = true;
            }
        }

        @Override
        public Type<Wake> type() {
            return TYPE;
        }
    }
}
