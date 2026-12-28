package com.iamababymod.entity;

import com.iamababymod.Config;
import com.iamababymod.MyMod;
import com.iamababymod.block.BirthdayCakeBlock;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.Milestones;
import com.iamababymod.diaper.Phrases;
import com.iamababymod.entity.NannyEntity.Action;
import com.iamababymod.entity.NannyEntity.Mood;
import com.iamababymod.item.GiftItem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** День рождения: раз в игровой год сёстры собираются вокруг торта, поют и дарят подарки, а последней спускается Кетер. */
public final class Party {
    private enum Phase { GATHER, SONG, CANDLES, GIFTS, KETER, FUN, BYE }

    private static final String NEXT = "mymod_birthday", AGE = "mymod_age", HINTED = "mymod_birthday_hint";
    /** Первый праздник приходит скоро, чтобы новенькие не ждали целый год. */
    private static final int FIRST = 7;
    private static final int POP = 12, GIFT = 50, LINE = 80, FUN = 420, PATIENCE = 1200;
    private static final double AWAY = 28;
    /** Нота (полутона нотного блока) и сколько тиков она звучит. Мелодия давно в общественном достоянии. */
    private static final int[][] SONG = {{8, 6}, {8, 4}, {10, 10}, {8, 10}, {13, 10}, {12, 20}, {8, 6}, {8, 4}, {10, 10}, {8, 10}, {15, 10}, {13, 20},
            {8, 6}, {8, 4}, {20, 10}, {17, 10}, {13, 10}, {12, 10}, {10, 20}, {18, 6}, {18, 4}, {17, 10}, {13, 10}, {15, 10}, {13, 24}};
    private static final List<Party> ACTIVE = new ArrayList<>();

    private record Place(NannyEntity nanny, Vec3 at) {}

    private final ServerLevel level;
    private final ServerPlayer player;
    private final NannyEntity host;
    private final BlockPos cake;
    private final List<Vec3> spots;
    private final List<Place> nannies = new ArrayList<>();
    private final List<NannyStyle> invited = new ArrayList<>();
    @Nullable
    private NannyEntity keter;
    @Nullable
    private Vec3 keterSpot;
    private Phase phase = Phase.GATHER;
    private int t, note, nextNote;
    private boolean photo;

    private Party(ServerPlayer player, NannyEntity host, BlockPos cake, List<Vec3> spots) {
        this.level = player.serverLevel();
        this.player = player;
        this.host = host;
        this.cake = cake;
        this.spots = spots;
    }

    // ---- Календарь ----

    private static CompoundTag kept(Player player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG)) {
            data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        return data.getCompound(Player.PERSISTED_NBT_TAG);
    }

    private static long today(Player player) {
        return player.level().getDayTime() / 24000;
    }

    /** Сколько дней до праздника; -1, если праздники выключены. */
    public static int daysLeft(ServerPlayer player) {
        if (Config.BIRTHDAY_DAYS.get() == 0) {
            return -1;
        }
        CompoundTag kept = kept(player);
        if (!kept.contains(NEXT) || kept.getLong(NEXT) - today(player) > Config.BIRTHDAY_DAYS.get()) { // часы могли перевести назад
            kept.putLong(NEXT, today(player) + Math.min(FIRST, Config.BIRTHDAY_DAYS.get()));
        }
        return (int) Math.max(0, kept.getLong(NEXT) - today(player));
    }

    public static void setBirthday(ServerPlayer player, int inDays) {
        kept(player).putLong(NEXT, today(player) + inDays);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 100 != 50 || !player.isAlive() || player.isSpectator()
                || !player.level().dimensionType().natural()) {
            return;
        }
        int left = daysLeft(player);
        long time = player.level().getDayTime() % 24000;
        if (left < 0 || left > 1 || time < 500 || time > 11000 || player.isSleeping() || player.isPassenger() || of(player) != null) {
            return;
        }
        NannyEntity host = player.serverLevel().getEntitiesOfClass(NannyEntity.class, player.getBoundingBox().inflate(16), n -> n.mayHost(player)).stream()
                .min(Comparator.comparingDouble(n -> n.distanceToSqr(player))).orElse(null);
        if (host == null) {
            return;
        }
        CompoundTag kept = kept(player);
        if (left == 1) { // накануне няня что-то скрывает
            if (kept.getLong(HINTED) != kept.getLong(NEXT)) {
                kept.putLong(HINTED, kept.getLong(NEXT));
                host.feel(Mood.SMIRK, 100);
                host.act(Action.GIGGLE, 45);
                host.sayRandom(player, "nanny_bday_eve");
            }
        } else if (!begin(player, host) && player.tickCount % 1200 == 50) {
            host.sayRandom(player, "nanny_bday_tight");
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        for (Party party : List.copyOf(ACTIVE)) {
            if (!party.tick()) {
                party.end();
                ACTIVE.remove(party);
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ACTIVE.clear();
    }

    @Nullable
    public static Party of(Player player) {
        return ACTIVE.stream().filter(p -> p.player == player).findFirst().orElse(null);
    }

    // ---- Начало ----

    /** Возвращает false, если вокруг слишком тесно. */
    public static boolean begin(ServerPlayer player, NannyEntity host) {
        BlockPos cake = cakeSpot(player, host);
        if (cake == null || of(player) != null) {
            return false;
        }
        List<Vec3> spots = ring(player, host, cake);
        if (spots.size() < 6) {
            return false;
        }
        Party party = new Party(player, host, cake, spots);
        party.join(host, party.nearest(host.position()));
        for (NannyEntity near : player.serverLevel().getEntitiesOfClass(NannyEntity.class, player.getBoundingBox().inflate(16), n -> n != host && n.isAlive() && n.isFree() && !n.isAngryAt(player))) {
            if (near.isKeter()) {
                party.keter = near;
            } else if (party.nannies.size() < 9 && spots.size() > 1) {
                party.join(near, party.nearest(near.position()));
            }
        }
        for (NannyStyle style : NannyStyle.values()) {
            if (style != NannyStyle.KETER && party.nannies.stream().noneMatch(p -> p.nanny.getStyle() == style)) {
                party.invited.add(style);
            }
        }
        while (party.nannies.size() + party.invited.size() > 9) {
            party.invited.removeLast();
        }
        ACTIVE.add(party);
        host.feel(Mood.HAPPY, 200);
        host.act(Action.WAVE, 40);
        host.playSound(MyMod.SOUND_BDAY.get(), 1, 1);
        party.aloud(host, Phrases.random("nanny_bday", player.getRandom(), player.getDisplayName()));
        return true;
    }

    private void join(NannyEntity nanny, Vec3 at) {
        spots.remove(at);
        nannies.add(new Place(nanny, at));
        nanny.joinParty(this);
    }

    private Vec3 nearest(Vec3 to) {
        return spots.stream().min(Comparator.comparingDouble(s -> s.distanceToSqr(to))).orElse(to);
    }

    @Nullable
    private static BlockPos cakeSpot(ServerPlayer player, NannyEntity host) {
        Level level = player.level();
        Vec3 front = player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(2.2));
        BlockPos middle = BlockPos.containing(front);
        return BlockPos.betweenClosedStream(middle.offset(-3, -2, -3), middle.offset(3, 2, 3)).map(BlockPos::immutable)
                .filter(p -> level.getBlockState(p).canBeReplaced() && level.getFluidState(p).isEmpty() && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()
                        && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP) && level.getEntities(null, new AABB(p)).isEmpty() && seen(level, player, p.getCenter()))
                .min(Comparator.comparingDouble(p -> p.getCenter().distanceToSqr(front) + Math.abs(p.getY() - player.getY()) * 3)).orElse(null);
    }

    private static boolean seen(Level level, Player player, Vec3 to) {
        return level.clip(new ClipContext(player.getEyePosition(), to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
    }

    /** Места вокруг торта. Со стороны игрока остаётся просвет. */
    private static List<Vec3> ring(ServerPlayer player, NannyEntity host, BlockPos cake) {
        List<Vec3> out = new ArrayList<>();
        Vec3 middle = cake.getBottomCenter();
        double open = Math.atan2(player.getZ() - middle.z, player.getX() - middle.x);
        for (int i = 0; i < 10; i++) {
            double angle = open + Math.toRadians(50 + i * 260 / 9.0);
            spot:
            for (double far : new double[] {3.3, 2.7, 4, 4.8}) {
                for (int up : new int[] {0, 1, -1, 2, -2}) {
                    BlockPos under = BlockPos.containing(middle.x + Math.cos(angle) * far, middle.y + up - 1, middle.z + Math.sin(angle) * far);
                    Vec3 at = new Vec3(middle.x + Math.cos(angle) * far, middle.y + up, middle.z + Math.sin(angle) * far);
                    if (player.level().getBlockState(under).isFaceSturdy(player.level(), under, Direction.UP) && player.level().getFluidState(under.above()).isEmpty()
                            && player.level().noCollision(host.getType().getDimensions().makeBoundingBox(at)) && seen(player.level(), player, at.add(0, 1.5, 0))
                            && out.stream().allMatch(o -> o.distanceToSqr(at) > 0.8)) {
                        out.add(at);
                        break spot;
                    }
                }
            }
        }
        return out;
    }

    // ---- Праздник ----

    private boolean tick() {
        if (player.isRemoved() || !player.isAlive() || player.level() != level || player.distanceToSqr(cake.getCenter()) > AWAY * AWAY || !host.isAlive()) {
            return false;
        }
        if (level.getGameTime() % 10 == 0) {
            noMonsters();
        }
        for (Place place : nannies) {
            hold(place.nanny, place.at);
        }
        if (keter != null && keterSpot != null && phase != Phase.KETER) {
            hold(keter, keterSpot);
        }
        t++;
        switch (phase) {
            case GATHER -> gather();
            case SONG -> song();
            case CANDLES -> candles();
            case GIFTS -> gifts();
            case KETER -> descend();
            case FUN -> fun();
            case BYE -> {
                return bye();
            }
        }
        return true;
    }

    private void next(Phase phase) {
        this.phase = phase;
        t = 0;
    }

    /** Стоит на своём месте и смотрит на именинника, а во время песни и свечек — на торт. */
    private void hold(NannyEntity nanny, Vec3 at) {
        Vec3 look = phase == Phase.SONG && t % 60 < 30 ? cake.getCenter() : player.getEyePosition();
        double far = nanny.position().distanceToSqr(at);
        if (far > 0.4) {
            if (phase != Phase.GATHER && far > 2.5 || t > 160) { // не дошла: одно взмахивание, и на месте
                nanny.moveTo(at.x, at.y, at.z, nanny.getYRot(), 0);
            } else if (far < 6) {
                nanny.getMoveControl().setWantedPosition(at.x, at.y, at.z, 0.6);
            } else if (t % 15 == 1) {
                nanny.getNavigation().moveTo(at.x, at.y, at.z, 0.7);
            }
            return;
        }
        nanny.getNavigation().stop();
        float want = (float) Math.toDegrees(Math.atan2(look.z - nanny.getZ(), look.x - nanny.getX())) - 90;
        float yaw = net.minecraft.util.Mth.rotLerp(0.3F, nanny.getYRot(), want);
        nanny.setYRot(yaw);
        nanny.yBodyRot = yaw;
        nanny.getLookControl().setLookAt(look.x, look.y, look.z, 40, 40);
    }

    /** Чудовищ не приглашали. Боссов и тех, кому дали имя, не трогаем. */
    private void noMonsters() {
        for (Monster monster : level.getEntitiesOfClass(Monster.class, new AABB(cake).inflate(16), m -> !m.hasCustomName() && m.getMaxHealth() <= 60)) {
            level.sendParticles(ParticleTypes.POOF, monster.getX(), monster.getY() + 0.8, monster.getZ(), 14, 0.3, 0.5, 0.3, 0.02);
            level.playSound(null, monster.blockPosition(), SoundEvents.CHICKEN_EGG, SoundSource.NEUTRAL, 0.7F, 1.4F);
            monster.discard();
        }
    }

    private void gather() {
        if (t == 30) {
            level.setBlock(cake, MyMod.BIRTHDAY_CAKE.get().defaultBlockState().setValue(BirthdayCakeBlock.FACING, player.getDirection().getOpposite()), Block.UPDATE_ALL);
            level.sendParticles(ParticleTypes.CHERRY_LEAVES, cake.getX() + 0.5, cake.getY() + 1, cake.getZ() + 0.5, 20, 0.5, 0.4, 0.5, 0);
            level.playSound(null, cake, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.2F, 1.5F);
        }
        if (t >= 45 && (t - 45) % POP == 0) {
            if (!invited.isEmpty() && spots.size() > 1) { // последнее место — для старшей
                arrive(invited.removeFirst(), nearest(cake.getBottomCenter()));
            } else if (t > 100) {
                aloud(host, Phrases.random("nanny_bday_song", player.getRandom()));
                next(Phase.SONG);
            }
        }
    }

    @Nullable
    private NannyEntity create(NannyStyle style, Vec3 at) {
        NannyEntity nanny = MyMod.NANNY.get().create(level);
        if (nanny == null) {
            return null;
        }
        nanny.setStyle(style);
        nanny.setGuest();
        nanny.moveTo(at.x, at.y, at.z, (float) Math.toDegrees(Math.atan2(player.getZ() - at.z, player.getX() - at.x)) - 90, 0);
        nanny.joinParty(this);
        return level.addFreshEntity(nanny) ? nanny : null;
    }

    private void arrive(NannyStyle style, Vec3 at) {
        spots.remove(at);
        NannyEntity guest = create(style, at);
        if (guest == null) {
            return;
        }
        nannies.add(new Place(guest, at));
        puff(guest);
        guest.feel(Mood.HAPPY, 200);
        guest.act(Action.WAVE, 40);
    }

    private void puff(NannyEntity nanny) {
        level.sendParticles(ParticleTypes.POOF, nanny.getX(), nanny.getY() + 0.9, nanny.getZ(), 12, 0.3, 0.6, 0.3, 0.01);
        level.sendParticles(ParticleTypes.END_ROD, nanny.getX(), nanny.getY() + 1.1, nanny.getZ(), 8, 0.4, 0.7, 0.4, 0.02);
        nanny.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7F, 1.1F + nannies.size() * 0.09F);
    }

    private void song() {
        if (t == 1) {
            note = 0;
            nextNote = 15;
        }
        if (t < nextNote) {
            return;
        }
        if (note == SONG.length) {
            host.playSound(MyMod.SOUND_CANDLES.get(), 1, 1);
            aloud(host, Phrases.random("nanny_bday_candles", player.getRandom()));
            next(Phase.CANDLES);
            return;
        }
        float pitch = (float) Math.pow(2, (SONG[note][0] - 12) / 12.0);
        level.playSound(null, cake, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.RECORDS, 0.8F, pitch);
        level.playSound(null, cake, SoundEvents.NOTE_BLOCK_HARP.value(), SoundSource.RECORDS, 0.9F, pitch);
        for (int i = 0; i < nannies.size(); i++) {
            NannyEntity singer = nannies.get(i).nanny;
            singer.act(Action.SING, 30);
            singer.feel(Mood.HAPPY, 60);
            if ((note + i) % 4 == 0) {
                level.sendParticles(ParticleTypes.NOTE, singer.getX(), singer.getY() + 2.1, singer.getZ(), 1, 0.2, 0, 0.2, 1);
            }
        }
        nextNote = t + SONG[note++][1];
    }

    private void candles() {
        BlockState state = level.getBlockState(cake);
        boolean lit = state.is(MyMod.BIRTHDAY_CAKE.get()) && state.getValue(BirthdayCakeBlock.LIT);
        if (lit && t < PATIENCE) {
            if (t % 300 == 299) {
                aloud(host, Phrases.random("nanny_bday_candles", player.getRandom()));
            }
            return;
        }
        if (lit) {
            BirthdayCakeBlock.blow(level, cake, state);
        }
        CompoundTag kept = kept(player);
        int age = kept.getInt(AGE) + 1;
        kept.putInt(AGE, age);
        setBirthday(player, Config.BIRTHDAY_DAYS.get());
        Milestones.award(player, "birthday", "done");
        player.displayClientMessage(Component.translatable("message.iamababymod.birthday", age), true);
        for (Place place : nannies) {
            place.nanny.act(place.nanny.getRandom().nextBoolean() ? Action.TWIRL : Action.GIGGLE, 40);
            place.nanny.playSound(MyMod.SOUND_WEE.get(), 0.35F, 0.95F + player.getRandom().nextFloat() * 0.15F);
        }
        confetti(60);
        next(Phase.GIFTS);
    }

    private void confetti(int amount) {
        level.sendParticles(ParticleTypes.CHERRY_LEAVES, cake.getX() + 0.5, cake.getY() + 3, cake.getZ() + 0.5, amount, 2.5, 0.6, 2.5, 0);
        level.sendParticles(ParticleTypes.FIREWORK, cake.getX() + 0.5, cake.getY() + 2.2, cake.getZ() + 0.5, amount / 2, 0.4, 0.4, 0.4, 0.14);
        level.playSound(null, cake, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.NEUTRAL, 0.7F, 1.4F);
        level.playSound(null, cake, SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.NEUTRAL, 0.7F, 1.3F);
    }

    private void gifts() {
        if (t < GIFT || t % GIFT != 0) {
            return;
        }
        int i = t / GIFT - 1;
        if (i >= nannies.size()) {
            next(Phase.KETER);
            return;
        }
        NannyEntity nanny = nannies.get(i).nanny;
        nanny.act(Action.WAVE, 30);
        nanny.feel(Mood.HAPPY, 80);
        toss(nanny, GiftItem.from(nanny.getDisplayName(), present(nanny.getStyle(), player.getRandom())));
        aloud(nanny, Component.translatable("nanny.iamababymod.bday." + nanny.getStyle().id()));
    }

    /** Коробочка летит прямо в руки. */
    private void toss(NannyEntity from, ItemStack stack) {
        Vec3 at = from.getEyePosition().add(0, -0.4, 0), way = player.position().add(0, 0.6, 0).subtract(at);
        ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, stack, way.x * 0.09, 0.28, way.z * 0.09);
        item.setPickUpDelay(12);
        item.setTarget(player.getUUID());
        level.addFreshEntity(item);
        from.playSound(SoundEvents.SNOWBALL_THROW, 0.5F, 1.2F);
    }

    /** У каждой сестры свой подарок. */
    public static ItemStack[] present(NannyStyle style, RandomSource random) {
        return switch (style) {
            case CLASSIC -> new ItemStack[] {new ItemStack(MyMod.TEDDY_ITEM.get()), new ItemStack(Items.COOKIE, 4)};
            case SUNNY -> new ItemStack[] {new ItemStack(Items.GOLDEN_APPLE, 2), new ItemStack(Items.SUNFLOWER)};
            case SAKURA -> new ItemStack[] {new ItemStack(MyMod.PILLOW.get()), new ItemStack(Items.PINK_PETALS, 8)};
            case GINGER -> new ItemStack[] {GiftItem.hero(MyMod.RATTLE.get(), random), new ItemStack(Items.FIREWORK_ROCKET, 6)};
            case CHESTNUT -> new ItemStack[] {new ItemStack(MyMod.CRAYONS.get()), new ItemStack(Items.PAPER, 16)};
            case MAID -> new ItemStack[] {GiftItem.hero(MyMod.TUTU.get(), random), GiftItem.hero(MyMod.TIGHTS.get(), random)};
            case SCHOLAR -> new ItemStack[] {new ItemStack(Items.SPYGLASS), new ItemStack(Items.EXPERIENCE_BOTTLE, 8)};
            case MOON -> new ItemStack[] {new ItemStack(MyMod.NIGHT_LIGHT_ITEM.get()), new ItemStack(MyMod.MOBILE.get())};
            case HONEY -> new ItemStack[] {new ItemStack(Items.HONEY_BOTTLE, 4), new ItemStack(Items.EMERALD, 5)};
            case KETER -> new ItemStack[] {new ItemStack(MyMod.SOCK.get())};
        };
    }

    /** Старшая появляется последней и дарит самое странное. */
    private void descend() {
        if (t == 1) {
            keterSpot = spots.isEmpty() ? cake.getBottomCenter().add(0, 1, 0) : nearest(cake.getBottomCenter().add(cake.getBottomCenter().subtract(player.position())));
            if (keter == null) {
                keter = create(NannyStyle.KETER, keterSpot.add(0, 2.4, 0));
            } else {
                keter.joinParty(this);
            }
            if (keter == null) {
                next(Phase.FUN);
                return;
            }
            keter.setNoGravity(true);
            keter.act(Action.DESCEND, 50);
            keter.playSound(SoundEvents.BEACON_ACTIVATE, 0.8F, 1.6F);
            level.sendParticles(ParticleTypes.FLASH, keterSpot.x, keterSpot.y + 2.5, keterSpot.z, 1, 0, 0, 0, 0);
        }
        if (keter == null || !keter.isAlive()) {
            next(Phase.FUN);
            return;
        }
        if (t <= 45) {
            float left = 1 - t / 45F;
            keter.setDeltaMovement(Vec3.ZERO);
            keter.moveTo(keterSpot.x, keterSpot.y + 2.4 * left * left, keterSpot.z, (float) Math.toDegrees(Math.atan2(player.getZ() - keterSpot.z, player.getX() - keterSpot.x)) - 90, 0);
            keter.yBodyRot = keter.getYRot();
            for (int i = 0; i < 2; i++) {
                double a = t * 0.35 + i * Math.PI;
                level.sendParticles(ParticleTypes.END_ROD, keter.getX() + Math.cos(a) * 0.9, keter.getY() + 0.2 + t % 20 * 0.1, keter.getZ() + Math.sin(a) * 0.9, 1, 0, 0, 0, 0);
            }
            if (t == 45) {
                keter.setNoGravity(false);
                keter.act(Action.BOW, 25);
                nannies.forEach(p -> p.nanny.act(Action.BOW, 25));
            }
            return;
        }
        hold(keter, keterSpot);
        int line = (t - 75) / LINE;
        if (t >= 75 && (t - 75) % LINE == 0) {
            if (line < 3) {
                keter.act(line == 1 ? Action.POSE : Action.TALK, LINE - 15);
                aloud(keter, Component.translatable("nanny.iamababymod.bday.keter" + (line + 1)));
                if (line == 1) {
                    toss(keter, GiftItem.from(keter.getDisplayName(), present(NannyStyle.KETER, player.getRandom())));
                }
            } else {
                next(Phase.FUN);
            }
        }
    }

    /** Веселимся: няни кружатся, а хозяйка достаёт телефон. */
    private void fun() {
        if (t == 1) {
            confetti(40);
            host.play().begin(NannyPlay.Scene.PHOTO);
            photo = true;
        }
        if (photo) {
            photo = host.play().perform(player);
            if (!photo) {
                host.act(Action.NONE, 0);
                Story.set(player, "birthday");
                host.play().forget();
            }
        }
        if (t % 9 == 0) {
            NannyEntity one = nannies.get(player.getRandom().nextInt(nannies.size())).nanny;
            if (one.getAction() == Action.NONE && !(photo && one == host)) {
                boolean spin = player.getRandom().nextInt(3) > 0;
                one.act(spin ? Action.TWIRL : Action.GIGGLE, spin ? 24 : 40);
                one.feel(Mood.HAPPY, 60);
            }
        }
        if (t % 5 == 0 && t < FUN - 40) { // весёлый перезвон
            int[] jig = {13, 17, 20, 17, 15, 18, 22, 18};
            level.playSound(null, cake, SoundEvents.NOTE_BLOCK_XYLOPHONE.value(), SoundSource.RECORDS, 0.35F, (float) Math.pow(2, (jig[t / 5 % jig.length] - 12) / 12.0));
        }
        if (t >= FUN) {
            aloud(host, Phrases.random("nanny_bday_bye", player.getRandom()));
            nannies.forEach(p -> p.nanny.act(Action.WAVE, 60));
            next(Phase.BYE);
        }
    }

    private boolean bye() {
        if (t < 40 || t % 8 != 0) {
            return true;
        }
        if (keter != null) {
            leave(keter);
            keter = null;
            return true;
        }
        for (Place place : nannies) {
            if (place.nanny.isGuest()) {
                leave(place.nanny);
                nannies.remove(place);
                return true;
            }
        }
        return false;
    }

    private void leave(NannyEntity nanny) {
        nanny.joinParty(null);
        if (nanny.isGuest()) {
            puff(nanny);
            nanny.discard();
        }
    }

    /** Праздник кончился или прервался: гости исчезают, свои остаются. */
    private void end() {
        for (Place place : List.copyOf(nannies)) {
            leave(place.nanny);
        }
        if (keter != null) {
            keter.setNoGravity(false);
            leave(keter);
        }
    }

    /** ПКМ по няне во время праздника. */
    void wish(ServerPlayer who, NannyEntity nanny) {
        nanny.feel(Mood.HAPPY, 60);
        aloud(nanny, Phrases.random(nanny.isKeter() ? "keter_bday_wish" : "nanny_bday_wish", nanny.getRandom()));
    }

    private void aloud(NannyEntity nanny, Component text) {
        nanny.sayAloud(player, text);
    }

    /** Для автотестов и показа. */
    public String state() {
        return phase + " " + t + ", нянь " + nannies.size() + (keter == null ? "" : " и Кетер");
    }

    public BlockPos cake() {
        return cake;
    }
}
