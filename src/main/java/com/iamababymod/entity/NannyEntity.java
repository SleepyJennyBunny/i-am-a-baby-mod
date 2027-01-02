package com.iamababymod.entity;

import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.EntityDataAccessor;
import com.iamababymod.diaper.Milestones;
import com.iamababymod.diaper.DiaperDesign;
import com.iamababymod.Config;
import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperData;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.Phrases;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import com.iamababymod.entity.NannyDialogPayload.Option;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/** Няня: дружелюбный житель деревни. ИИ, память об игроках, дружба и разговор в отдельном окне. */
public class NannyEntity extends PathfinderMob {
    /** Настроение меняет лицо и позу. */
    public enum Mood { CALM, HAPPY, SURPRISED, OFFENDED, SLEEPY, FIERCE, SMIRK, TONGUE, CHEEKS, KISS, CROSSED }

    /** Чем няня занята прямо сейчас. */
    public enum Action { NONE, WAVE, TALK, SING, WORK, PAT, GIGGLE, TWIRL, STRETCH, SIT, READ, LEAD, WHISPER, BOW, POSE, DESCEND, DRAW, SLASH, SHEATHE, TIGHTS, BONK, PUSH, LULL, COUNT, RATTLE, PHONE, LEAF, PEEK, TIE, CARRY, ROCK, HUSH, COMBO, FLIP, CALL, DIVE }

    /** Черты характера, каждая от 0 до 100. Порядок совпадает с ползунками в NannyScreen. */
    static final int PLAYFUL = 0, TALKATIVE = 1, CARING = 2, BOLD = 3;
    private static final String[] TRAITS = {"playful", "talkative", "caring", "bold"};

    private static final EntityDataAccessor<Byte> MOOD = SynchedEntityData.defineId(NannyEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> ACTION = SynchedEntityData.defineId(NannyEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> STYLE = SynchedEntityData.defineId(NannyEntity.class, EntityDataSerializers.BYTE);
    private static final int NAMES = 40;
    private static final int CLICK_PAUSE = 10;
    private static final int CHAT_TRUST = 6;
    private static final long DAY = 24000;
    /** Сколько тем показываем в окне сразу. */
    private static final int TOPICS = 3;

    /** Создаётся в registerGoals, то есть ещё в конструкторе Mob: здесь не присваивать. */
    private BedsideGoal bedside;
    private NannyRoutine routine;
    private final Map<UUID, NannyMemory> memories = new HashMap<>();
    private final Map<UUID, Talk> talks = new HashMap<>();
    @Nullable
    private UUID friendId;
    /** Сколько тиков друга нет рядом (вышел из игры или ушёл в другое измерение). */
    private int friendAway;
    @Nullable
    private Player talkingTo;
    private int talkTicks;
    private int moodTicks;
    private int actionTicks;
    private long nextWarning;
    /** Место, которое няня считает домом: там, где появилась. */
    @Nullable
    private BlockPos home;
    private final NannyShop shop = new NannyShop(this);
    private final NannyGuard guard = new NannyGuard(this);
    private final NannyHide hide = new NannyHide(this);
    private final NannyPillow pillow = new NannyPillow(this);
    private final NannyPlay play = new NannyPlay(this);
    /** Событие «перевернула страницу» и когда оно случилось (клиент). */
    static final byte TURN_PAGE = 100;
    public float turnedAt = -100;
    private final NannyBedtime bedtime = new NannyBedtime(this);
    private final NannyTights tights = new NannyTights(this);
    private final NannyScold scold = new NannyScold(this);
    private final NannyStroll stroll = new NannyStroll(this);
    private final NannyCarry carry = new NannyCarry(this);
    private final NannySafety safety = new NannySafety(this);
    /** Сестра, которая стоит рядом с Кетер, пока та дразнится. */
    @Nullable
    private NannyEntity teaser;
    /** Сцена, которую ведёт эта няня, и сцена, в которой она участвует. */
    @Nullable
    private NannyDuet duet;
    private boolean onStage;
    /** Праздник, на котором няня сейчас, и пришла ли она только ради него. */
    @Nullable
    private Party party;
    private boolean guest;
    /** Кого няня провожает до кровати вместе с сестрой. */
    @Nullable
    private UUID escort;
    private long escortUntil;
    private long nextMurmur, nextPat;
    private int[] traits = NannyStyle.CLASSIC.traits.clone();
    /** Где игрок стоял секунду назад и сколько секунд он стоит на месте. */
    private final Map<UUID, Vec3> lastSpot = new HashMap<>();
    private final Map<UUID, Integer> stillSeconds = new HashMap<>();
    /** На клиенте: когда началось нынешнее занятие, для анимаций. */
    private int actionStart;
    private final Map<String, Integer> lastPhrase = new HashMap<>();

    /** Текущий разговор с одним игроком, не сохраняется. */
    private static class Talk {
        final ServerPlayer player;
        /** Слова няни, которые ещё не показаны в окне. */
        final List<Component> lines = new ArrayList<>();
        boolean reopen;
        int asked;
        int sinceAsk;
        /** Реплика, на которую игрок сейчас отвечает; null — свободный разговор. */
        @Nullable
        NannyDialog.Node node;
        List<NannyDialog.Node> topics = List.of();
        /** После ответа окно закрывается, а слова остаются в чате. */
        boolean closing;
        final Set<String> used = new HashSet<>();
        /** Няня предложила выбрать книжку; потом — открытая книжка и страница. */
        boolean books;
        @Nullable
        NannyDialog.Book book;
        int page;
        /** Подаренный рисунок, про который няня спросила, показать ли его другим деткам. */
        @Nullable
        com.iamababymod.diaper.Drawing shown;

        Talk(ServerPlayer player) {
            this.player = player;
        }
    }

    public NannyEntity(EntityType<? extends NannyEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20)
                .add(Attributes.MOVEMENT_SPEED, 0.5)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        GroundPathNavigation navigation = new GroundPathNavigation(this, level);
        navigation.setCanOpenDoors(true);
        navigation.setCanPassDoors(true);
        navigation.setCanFloat(true);
        return navigation;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 0.8));
        goalSelector.addGoal(2, new OpenDoorGoal(this, true));
        goalSelector.addGoal(2, new BusyGoal());
        bedside = new BedsideGoal();
        goalSelector.addGoal(3, bedside);
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Zombie.class, 7, 0.6, 0.75) {
            @Override
            public boolean canUse() {
                return !Config.NANNY_GUARD.get() && super.canUse(); // с катаной убегать незачем
            }
        });
        goalSelector.addGoal(4, new FollowFriendGoal());
        goalSelector.addGoal(5, new NoticePlayerGoal());
        goalSelector.addGoal(6, new GoHomeGoal());
        goalSelector.addGoal(7, new ChoreGoal());
        routine = new NannyRoutine(this);
        goalSelector.addGoal(7, routine);
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.5) {
            @Override
            public boolean canUse() {
                return !isHomeTime() && super.canUse();
            }
        });
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType type, @Nullable SpawnGroupData data) {
        setStyle(NannyStyle.random(random));
        chooseName();
        for (int i = 0; i < traits.length; i++) { // у каждой чуть свой характер
            traits[i] = Math.clamp(traits[i] + random.nextIntBetweenInclusive(-10, 10), 0, 100);
        }
        return super.finalizeSpawn(level, difficulty, type, data);
    }

    private void chooseName() {
        if (!hasCustomName()) {
            setCustomName(Component.translatable("nanny.iamababymod.name." + (isKeter() ? "keter" : 1 + random.nextInt(NAMES))));
        }
    }

    /** Имя, которого ещё нет у сестёр рядом. */
    void nameUnlike(List<String> taken) {
        chooseName();
        for (int i = 0; i < 40 && !isKeter() && taken.contains(getDisplayName().getString()); i++) {
            setCustomName(null);
            chooseName();
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        chooseName();
        if (home == null) {
            home = blockPosition();
            restrictTo(home, HOME_RADIUS);
        }
        updateMood();
        if (war != null && war.over()) {
            war = null;
        }
        if (guest && party == null && war == null) {
            discard();
            return;
        }
        if (leaving > 0 && --leaving == 0) {
            particles(ParticleTypes.END_ROD, 25);
            playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.5F);
            discard();
            return;
        }
        shop.tick();
        OtherMods.look(this);
        if (duet != null && duet.tick()) {
            duet = null;
        }
        if (onStage()) {
            return;
        }
        carry.check();
        if (reply != null && --replyIn <= 0) {
            reply.run();
            reply = null;
        }
        guard.tick();
        if (guard.active()) {
            if (hide.active()) {
                hide.stop(true);
            }
            play.stop();
            pillow.stop(true);
            return;
        }
        tickTalks();
        scold.tick();
        if (scold.active()) {
            return;
        }
        bedtime.tick();
        tights.tick();
        stroll.tick();
        carry.tick();
        hide.tick();
        pillow.tick();
        play.tick();
        if (friendId != null && tickCount % 20 == 0) {
            Player friend = level().getPlayerByUUID(friendId);
            friendAway = friend == null || friend.isSpectator() ? friendAway + 20 : 0;
            if (friendAway > 2 * DiaperLogic.MINUTE) {
                friendId = null; // друга давно нет: возвращается домой
            }
        }
        if (tickCount % 200 == 0) {
            heal(1);
        }
        if (tickCount % 20 == 0) {
            lookAfterFriends();
            idle();
        }
        if (talkTicks > 0) {
            talkTicks--;
            if (talkingTo == null || !talkingTo.isAlive() || distanceToSqr(talkingTo) > 100) {
                talkTicks = 0;
            } else {
                getNavigation().stop();
                getLookControl().setLookAt(talkingTo, 30, 30);
            }
        }
    }

    // Настроение и занятия

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MOOD, (byte) 0);
        builder.define(ACTION, (byte) 0);
        builder.define(STYLE, (byte) 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ACTION.equals(key)) {
            actionStart = tickCount;
        }
    }

    /** Сколько тиков длится занятие; считает клиент для анимаций. */
    public float actionTime(float age) {
        return Math.max(0, age - actionStart);
    }

    public NannyStyle getStyle() {
        return NannyStyle.values()[Math.clamp(entityData.get(STYLE), 0, NannyStyle.values().length - 1)];
    }

    public void setStyle(NannyStyle style) {
        entityData.set(STYLE, (byte) style.ordinal());
        traits = style.traits.clone();
    }

    public boolean isKeter() {
        return getStyle() == NannyStyle.KETER;
    }

    /** Сестра, которую позвали в гости; может остаться или уйти домой. leaving — сколько тиков ей ещё махать на прощание. */
    private boolean visitor;
    private int leaving;

    /** Зовёт в гости сестру, чьей бусинки у игрока ещё нет. По одной: пока гостья рядом, новую не зовём. */
    private void inviteSister(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        NannyEntity waiting = level.getEntitiesOfClass(NannyEntity.class, getBoundingBox().inflate(48), n -> n.isAlive() && !n.isKeter() && !Errands.has(player, n.getStyle()))
                .stream().findFirst().orElse(null);
        if (waiting != null) {
            if (waiting == this) {
                sayRandom(player, "nanny_sister_me");
            } else {
                sayRandom(player, "nanny_sister_here", waiting.getDisplayName());
            }
            return;
        }
        NannyStyle style = Errands.missing(player);
        Vec3 spot = placeBeside(player);
        NannyEntity guest = style == null || spot == null ? null : MyMod.NANNY.get().create(level);
        if (guest == null) {
            sayRandom(player, "nanny_sister_tight");
            return;
        }
        guest.setStyle(style);
        guest.visitor = true;
        guest.moveTo(spot.x, spot.y, spot.z, getYRot(), 0);
        guest.chooseName();
        NannyMemory m = guest.memory(player);
        m.known = true;
        m.lastMet = level().getGameTime();
        m.lastGreetDay = day();
        m.trust = 5; // сестра о тебе уже всё рассказала
        if (!level.addFreshEntity(guest)) {
            return;
        }
        level.sendParticles(ParticleTypes.CHERRY_LEAVES, spot.x, spot.y + 1, spot.z, 25, 0.5, 0.7, 0.5, 0);
        guest.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.3F);
        guest.feel(Mood.HAPPY, 120);
        guest.act(Action.WAVE, 50);
        guest.sayAloud(player, com.iamababymod.diaper.Phrases.random("nanny_sister_hi", random));
    }

    public void sendHomeForTest() {
        leaving = 20;
    }

    public boolean isOpenForTest(ServerPlayer player, String node) {
        return open(player, NannyDialog.NODES.get(node));
    }

    public boolean isVisitor() {
        return visitor;
    }

    /** Няня зовёт старшую сестру, и та спускается прямо рядом с ней. Возвращает false, если встать негде совсем. */
    private boolean callKeter(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 spot = placeBeside(player);
        if (spot == null) {
            return false;
        }
        NannyEntity keter = keterNear(player);
        boolean first = !Story.has(player, "keter_met");
        if (keter == null) {
            keter = MyMod.NANNY.get().create(level);
            if (keter == null) {
                return false;
            }
            keter.setStyle(NannyStyle.KETER);
            keter.moveTo(spot.x, spot.y, spot.z, getYRot() + 180, 0);
            if (!level.addFreshEntity(keter)) {
                return false;
            }
        } else {
            keter.moveTo(spot.x, spot.y, spot.z, getYRot() + 180, 0);
        }
        Story.set(player, "keter_met");
        keter.chooseName();
        keter.rememberName(player);
        level.sendParticles(ParticleTypes.FLASH, keter.getX(), keter.getY() + 2, keter.getZ(), 1, 0, 0, 0, 0);
        keter.playSound(SoundEvents.BEACON_ACTIVATE, 0.8F, 1.6F);
        Milestones.award(player, "keter", "done");
        endTalk(player);
        duet = new NannyDuet(this, keter, player, first);
        return true;
    }

    /** Место вплотную к няне: сбоку, чтобы игрок видел обеих. Если всё заставлено, разбирает два блока. */
    @Nullable
    private Vec3 placeBeside(ServerPlayer player) {
        Vec3 way = player.position().subtract(position()).multiply(1, 0, 1).normalize();
        for (int side : new int[] {1, -1}) {
            Vec3 at = position().add(-way.z * 1.15 * side, 0, way.x * 1.15 * side);
            BlockPos under = BlockPos.containing(at.x, at.y - 0.2, at.z);
            if (level().noCollision(this, getType().getDimensions().makeBoundingBox(at)) && level().getFluidState(under.above()).isEmpty()
                    && level().getBlockState(under).isFaceSturdy(level(), under, net.minecraft.core.Direction.UP)) {
                return at;
            }
        }
        List<net.minecraft.core.Direction> sides = new ArrayList<>(net.minecraft.core.Direction.Plane.HORIZONTAL.stream().toList());
        sides.sort(java.util.Comparator.comparingDouble(d -> Math.abs(d.getStepX() * way.x + d.getStepZ() * way.z)));
        for (int up : new int[] {0, 1, -1}) {
            for (net.minecraft.core.Direction side : sides) {
                BlockPos pos = blockPosition().relative(side).above(up);
                if (stands(pos) && !player.getBoundingBox().intersects(getType().getDimensions().makeBoundingBox(pos.getBottomCenter()))) {
                    return pos.getBottomCenter();
                }
            }
        }
        for (net.minecraft.core.Direction side : sides) {
            BlockPos pos = blockPosition().relative(side);
            if (breakable(pos) && breakable(pos.above()) && level().getBlockState(pos.below()).isFaceSturdy(level(), pos.below(), net.minecraft.core.Direction.UP)) {
                level().destroyBlock(pos.above(), true, this);
                level().destroyBlock(pos, true, this);
                return pos.getBottomCenter();
            }
        }
        return null;
    }

    boolean stands(BlockPos pos) {
        return level().getBlockState(pos.below()).isFaceSturdy(level(), pos.below(), net.minecraft.core.Direction.UP) && level().getFluidState(pos).isEmpty()
                && level().noCollision(this, getType().getDimensions().makeBoundingBox(pos.getBottomCenter()));
    }

    /** Сундуки, печки и прочее с содержимым, а также неразрушимое не трогает. */
    private boolean breakable(BlockPos pos) {
        BlockState state = level().getBlockState(pos);
        return state.isAir() || state.getDestroySpeed(level(), pos) >= 0 && !state.hasBlockEntity() && state.getFluidState().isEmpty()
                && level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
    }

    private boolean onStage() {
        onStage = party != null || war != null || duet != null || !level().getEntitiesOfClass(NannyEntity.class, getBoundingBox().inflate(6), n -> n.duet != null && n.duet.joins(this)).isEmpty();
        return onStage;
    }

    void joinParty(@Nullable Party party) {
        this.party = party;
        onStage = party != null;
        if (party != null) {
            closeTalks();
            talkTicks = 0;
        }
    }

    /** Общий бой с сёстрами: её ведёт NannyWar, пока не отпустит. */
    @Nullable
    private NannyWar war;

    void joinWar(@Nullable NannyWar war) {
        this.war = war;
        onStage = war != null;
        if (war != null) {
            closeTalks();
            talkTicks = 0;
            getNavigation().stop();
            feel(Mood.FIERCE, 1200);
        } else {
            act(Action.NONE, 0);
        }
    }

    /** Игрок горит, а няня рядом: пшш, и потушила. Слова не чаще раза в полминуты. */
    public static void douse(ServerPlayer player) {
        NannyEntity nanny = player.serverLevel().getEntitiesOfClass(NannyEntity.class, player.getBoundingBox().inflate(32), n -> n.isAlive() && !n.isAngryAt(player))
                .stream().min(java.util.Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
        if (nanny == null) {
            return;
        }
        player.clearFire();
        player.serverLevel().sendParticles(ParticleTypes.SPLASH, player.getX(), player.getY() + 1, player.getZ(), 30, 0.3, 0.6, 0.3, 0.1);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH, nanny.getSoundSource(), 0.6F, 1.3F);
        long now = player.level().getGameTime(), last = player.getPersistentData().getLong("mymod_douse");
        if (last == 0 || now < last || now - last > 600) {
            player.getPersistentData().putLong("mymod_douse", now);
            nanny.sayRandom(player, "nanny_douse");
        }
    }

    boolean isFighting() {
        return guard.active();
    }

    List<net.minecraft.world.entity.Mob> enemies() {
        return guard.find();
    }

    void setGuest() {
        guest = true;
    }

    public boolean isGuest() {
        return guest;
    }

    /** Гости в мире не сохраняются: праздник кончится, и они вернутся к себе. */
    @Override
    public boolean shouldBeSaved() {
        return !guest && super.shouldBeSaved();
    }

    /** Может ли устроить праздник этому игроку. */
    boolean mayHost(ServerPlayer player) {
        return isAlive() && !guest && !isKeter() && isFree() && !isAngryAt(player) && memory(player).level().atLeast(NannyMemory.Level.PAL);
    }

    @Nullable
    BlockPos home() {
        return home;
    }

    /** Дразнит только один раз и только за то, что есть на самом деле. */
    static String teaseFor(ServerPlayer player) {
        boolean ran = Story.has(player, "tights_ran");
        return DiaperLogic.data(player).worn ? ran ? "k_tease_both" : "k_tease_diaper" : ran ? "k_tease_tights" : "k_tease";
    }

    void greetAfterDuet(ServerPlayer player, NannyEntity sister) {
        teaser = sister;
        boolean tease = !Story.has(player, "teased");
        NannyMemory m = memory(player);
        boolean first = !m.known;
        m.known = true;
        m.lastMet = level().getGameTime();
        m.lastGreetDay = day();
        openTalk(player);
        play(player, talks.get(player.getUUID()), NannyDialog.NODES.get(tease ? teaseFor(player) : first ? "k_hello" : "k_again"));
        show(player, false);
        if (!tease) {
            PacketDistributor.sendToPlayer(player, new BlushPayload(false));
        }
    }

    @Nullable
    private static NannyEntity keterNear(ServerPlayer player) {
        return player.serverLevel().getEntitiesOfClass(NannyEntity.class, player.getBoundingBox().inflate(16), n -> n.isKeter() && n.isAlive())
                .stream().findFirst().orElse(null);
    }

    /** Свою сфиру няня открывает другу, который уже расспросил её о сёстрах. */
    boolean knowsSefira(ServerPlayer player) {
        return isKeter() || memory(player).level().atLeast(NannyMemory.Level.FRIEND) && Story.has(player, "who");
    }

    /** При Кетер остальные няни притихают. */
    private boolean isHushed() {
        return !isKeter() && !level().getEntitiesOfClass(NannyEntity.class, getBoundingBox().inflate(8), NannyEntity::isKeter).isEmpty();
    }

    private final Vec3[] trace = new Vec3[5];

    /** Где няня была столько тиков назад; только на клиенте, для следа в бою. */
    public Vec3 trace(int ago, float partial) {
        Vec3 now = trace[Math.min(ago, 3)], before = trace[Math.min(ago, 3) + 1];
        return now == null || before == null ? getPosition(partial) : before.lerp(now, partial);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            System.arraycopy(trace, 0, trace, 1, trace.length - 1);
            trace[0] = position();
        }
        if (level().isClientSide && isKeter() && random.nextInt(8) == 0) {
            level().addParticle(ParticleTypes.END_ROD, getRandomX(0.8), getRandomY() + 0.3, getRandomZ(0.8), 0, 0.02, 0);
        }
    }

    /** Черта с учётом общей настройки мода. */
    int trait(int i) {
        return Math.clamp(traits[i] + Config.NANNY_TRAITS[i].get(), 0, 100);
    }

    public void setTraits(int playful, int talkative, int caring, int bold) {
        traits = new int[] {playful, talkative, caring, bold};
        for (int i = 0; i < traits.length; i++) {
            traits[i] = Math.clamp(traits[i], 0, 100);
        }
    }

    public List<Integer> getTraits() {
        return java.util.Arrays.stream(traits).boxed().toList();
    }

    /** Сколько вопросов няня готова обсудить: болтушка больше, молчунья меньше. */
    private int patience() {
        return Math.max(1, Config.NANNY_QUESTIONS.get() + Math.round((trait(TALKATIVE) - 50) / 25F));
    }

    public Mood getMood() {
        return Mood.values()[entityData.get(MOOD)];
    }

    public Action getAction() {
        return Action.values()[entityData.get(ACTION)];
    }

    public void feel(Mood mood, int ticks) {
        entityData.set(MOOD, (byte) mood.ordinal());
        moodTicks = ticks;
    }

    public void act(Action action, int ticks) {
        entityData.set(ACTION, (byte) action.ordinal());
        actionTicks = ticks;
    }

    private void updateMood() {
        if (moodTicks > 0) {
            moodTicks--;
        } else {
            Mood usual = isEvening() && talkTicks == 0 && getNavigation().isDone() && getAction() == Action.NONE ? Mood.SLEEPY : Mood.CALM;
            entityData.set(MOOD, (byte) usual.ordinal());
        }
        if (actionTicks > 0 && --actionTicks == 0) {
            entityData.set(ACTION, (byte) 0);
        }
    }

    /** Укладывает игрока: подходит, садится на край кровати и поёт. SleepLogic зовёт раз в секунду, пока игрок не уснул. */
    public void sing(Player sleeper) {
        if (!guard.active()) {
            if (sleeper instanceof ServerPlayer player && talks.containsKey(player.getUUID())) {
                endTalk(player); // разговоры подождут до утра
                talkTicks = 0;
            }
            bedside.sleeper = sleeper;
            bedside.until = level().getGameTime() + 30;
        }
    }

    public boolean isBusy() {
        return guard.active();
    }

    /** Сидит ли няня на краю кровати этого игрока. */
    public boolean sitsBy(Player sleeper) {
        return bedside.sleeper == sleeper && bedside.sitting;
    }

    /** Читает вслух страницу книжки игроку в кровати; возвращает, сколько тиков её слушать, или 0, если книжка кончилась. */
    public int readInBed(ServerPlayer player, int book, int page) {
        NannyDialog.Book b = NannyDialog.BOOKS.get(book % NannyDialog.BOOKS.size());
        if (page > b.pages()) {
            sayRandom(player, "nanny_read_end");
            bedside.reading = false;
            return 0;
        }
        Story.set(player, "read");
        if (page == 1) {
            sayRandom(player, "nanny_read_start");
        }
        bedside.reading = true;
        say(player, b.page(page));
        return 110;
    }

    public void stopReading() {
        bedside.reading = false;
    }

    public void tuckIn(ServerPlayer player, boolean second) {
        sayRandom(player, second ? "nanny_tuck_two" : "nanny_tuck");
    }

    /** Игрок проснулся рядом: доброе утро, что снилось? */
    public void wakeUp(ServerPlayer player) {
        if (guard.active() || isAngryAt(player) || isKeter()) {
            return;
        }
        openTalk(player);
        Talk talk = talks.get(player.getUUID());
        play(player, talk, NannyDialog.NODES.get(isEvening() ? "evening_wake" : "morning"));
        act(Action.WAVE, 40);
        show(player, false);
    }

    private boolean isEvening() {
        long time = level().getDayTime() % DAY;
        return time >= 12500 && time < 23500;
    }

    /** Вечером и в дождь няня держится дома. */
    private boolean isHomeTime() {
        return isEvening() || level().isRaining();
    }

    /** Ночью няня дремлет на ходу и бормочет во сне. */
    private void murmur() {
        if (!isEvening() || getMood() != Mood.SLEEPY || !isFree() || level().getGameTime() < nextMurmur) {
            return;
        }
        for (ServerPlayer player : audience(7)) {
            if (!player.isSleeping() && !isAngryAt(player) && memory(player).known) {
                nextMurmur = level().getGameTime() + 2400 + random.nextInt(1200);
                sayRandom(player, "nanny_murmur");
                return;
            }
        }
    }

    public NannyCarry carry() {
        return carry;
    }

    // ---- Ручки: рулетик лежит поперёк, головой на локотке, и смотрит снизу вверх ----

    /** Где голова того, кого несут: чуть впереди и слева, но не в стене. */
    private Vec3 elbow(Entity rider) {
        Vec3 front = Vec3.directionFromRotation(0, yBodyRot), left = new Vec3(front.z, 0, -front.x);
        Vec3 chest = position().add(0, 1.12, 0), to = chest.add(front.scale(0.62)).add(left.scale(0.3));
        net.minecraft.world.phys.HitResult wall = level().clip(new net.minecraft.world.level.ClipContext(chest, to.add(front.scale(0.12)), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this));
        double room = wall.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? 1 : Math.clamp((wall.getLocation().distanceTo(chest) - 0.15) / 0.7, 0.25, 1);
        return chest.lerp(to, room).subtract(0, rider.getEyeHeight(), 0);
    }

    private float turnedBody = Float.NaN;

    @Override
    protected void positionRider(Entity rider, MoveFunction move) {
        if (!(rider instanceof Player)) {
            super.positionRider(rider, move);
            return;
        }
        Vec3 at = elbow(rider);
        move.accept(rider, at.x, at.y, at.z);
        rider.fallDistance = 0;
        if (level().isClientSide) { // няня повернулась, и взгляд вместе с ней
            float by = Float.isNaN(turnedBody) ? 0 : net.minecraft.util.Mth.wrapDegrees(yBodyRot - turnedBody);
            turnedBody = yBodyRot;
            rider.setYRot(rider.getYRot() + by);
            rider.setYHeadRot(rider.getYRot());
        }
        rider.setYBodyRot(rider.getYRot());
    }

    @Override
    protected void addPassenger(Entity rider) {
        super.addPassenger(rider);
        turnedBody = Float.NaN;
        if (rider instanceof Player) { // первым делом видно нянино лицо
            rider.setYRot(yBodyRot + 145);
            rider.setXRot(-48);
            rider.setYHeadRot(rider.getYRot());
        }
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    public boolean canRiderInteract() {
        return true;
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity rider) {
        for (int side : new int[] {0, 45, -45, 90, -90, 180}) {
            BlockPos to = BlockPos.containing(position().add(Vec3.directionFromRotation(0, yBodyRot + side).scale(1.1)));
            for (int dy : new int[] {0, 1, -1}) {
                Vec3 spot = net.minecraft.world.entity.vehicle.DismountHelper.findSafeDismountLocation(rider.getType(), level(), to.above(dy), false);
                if (spot != null) {
                    return spot;
                }
            }
        }
        return position();
    }

    public NannyStroll stroll() {
        return stroll;
    }

    /** Катает в коляске с двух сердечек. */
    boolean strolls(ServerPlayer player) {
        return !isAngryAt(player) && memory(player).level().atLeast(NannyMemory.Level.PAL);
    }

    void setPassDoors(boolean may) {
        ((GroundPathNavigation) getNavigation()).setCanOpenDoors(may);
        getNavigation().getNodeEvaluator().setCanPassDoors(may);
    }

    public NannyTights tights() {
        return tights;
    }

    public NannyPillow pillow() {
        return pillow;
    }

    public NannyHide hide() {
        return hide;
    }

    public NannyPlay play() {
        return play;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == TURN_PAGE) {
            turnedAt = tickCount;
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** Подружка-няня рядом замечает настроение, раз в день каждое. Заскучал — подскажет дело из дневника, а в первый раз подарит и сам дневник. */
    public static void notice(ServerPlayer player, com.iamababymod.diaper.Mood mood) {
        if (com.iamababymod.diaper.Mood.noticed(player, mood) || player.isSleeping()) {
            return;
        }
        level(player).getEntitiesOfClass(NannyEntity.class, player.getBoundingBox().inflate(10), n -> n.isAlive() && !n.isKeter() && n.isFree() && !n.isAngryAt(player)
                && n.memory(player).level().atLeast(NannyMemory.Level.PAL) && n.hasLineOfSight(player)).stream().findFirst().ifPresent(n -> {
            Story.today(player, "mood_" + mood.id());
            n.getLookControl().setLookAt(player, 30, 30);
            n.act(Action.WAVE, 40);
            n.sayRandom(player, "mood_" + mood.id(), com.iamababymod.diaper.Diary.idea(player).title());
            if (mood == com.iamababymod.diaper.Mood.BORED && !Story.has(player, "diary:given")) {
                Story.set(player, "diary:given");
                if (!carries(player, MyMod.DIARY.get())) {
                    DiaperLogic.give(player, new ItemStack(MyMod.DIARY.get()));
                    n.sayRandom(player, "diary_gift");
                }
            }
        });
    }

    private static net.minecraft.world.level.Level level(ServerPlayer player) {
        return player.level();
    }

    public NannyRoutine routine() {
        return routine;
    }

    /** Ходит за другом, а не сама по себе. */
    boolean follows() {
        return friendId != null;
    }

    NannyBedtime bedtime() {
        return bedtime;
    }

    boolean isTalkingWith(Player player) {
        return talks.containsKey(player.getUUID());
    }

    /** Няня ничем не занята: не дерётся, не разговаривает, не на сцене и никого не укладывает. */
    public boolean isFree() {
        return talkTicks == 0 && isIdle();
    }

    void finishPhrase() {
        talkTicks = 0;
    }

    /** Ничем не занята, разве что договаривает фразу. */
    boolean isIdle() {
        return !guard.active() && talks.isEmpty() && !onStage && !bedtime.leading() && !tights.chasing() && !scold.active() && !stroll.active() && !carry.active() && !hide.active() && !pillow.active() && !play.active() && bedside.sleeper == null;
    }

    /** Няня сама открывает разговор с нужной реплики. */
    void invite(ServerPlayer player, String node) {
        openTalk(player);
        play(player, talks.get(player.getUUID()), NannyDialog.NODES.get(node));
        show(player, false);
    }

    /** Для автотестов: повести игрока спать. */
    public void leadToBed(ServerPlayer player) {
        bedtime.begin(player);
    }

    /** Идёт рядом, пока сестра ведёт игрока спать. */
    void escort(Player player) {
        escort = player.getUUID();
        escortUntil = level().getGameTime() + 1200;
    }

    void moveHome(BlockPos to) {
        home = to;
        restrictTo(home, HOME_RADIUS);
    }

    /** Свободная минутка: погладить стоящего рядом друга, похихикать, покружиться или потянуться. */
    private void idle() {
        murmur();
        for (Player near : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(4), p -> p.isAlive() && !p.isSpectator() && !p.isSleeping())) {
            Vec3 spot = lastSpot.put(near.getUUID(), near.position());
            int still = spot != null && spot.distanceToSqr(near.position()) < 0.01 ? stillSeconds.getOrDefault(near.getUUID(), 0) + 1 : 0;
            stillSeconds.put(near.getUUID(), still);
            if (near.hurtTime > 0 && !isAngryAt(near)) {
                feel(Mood.SURPRISED, 50);
            }
            if (still >= 4 && level().getGameTime() >= nextPat && near instanceof ServerPlayer player && talks.isEmpty() && getAction() == Action.NONE && distanceToSqr(player) < 9
                    && !isAngryAt(player) && memory(player).level().atLeast(NannyMemory.Level.PAL) && random.nextInt(130) < 5 + trait(CARING) / 5) {
                stillSeconds.put(near.getUUID(), 0);
                pat(player);
                return;
            }
        }
        if (talks.isEmpty() && talkTicks == 0 && getAction() == Action.NONE && getNavigation().isDone() && !isEvening() && !isHushed() && random.nextInt(400) < 8 + trait(PLAYFUL) / 5) {
            Action fun = random.nextInt(100) < trait(PLAYFUL) ? random.nextBoolean() ? Action.GIGGLE : Action.TWIRL : Action.STRETCH;
            act(fun, fun == Action.TWIRL ? 24 : 45);
            if (fun != Action.STRETCH) {
                feel(Mood.HAPPY, 50);
            }
        }
    }

    /** Гладит по голове и воркует: лечит, обнимает заботой, а иногда щекочет. */
    public void pat(ServerPlayer player) {
        getNavigation().stop();
        attend(player);
        talkTicks = Math.min(talkTicks, 60);
        nextPat = level().getGameTime() + 900;
        sayRandom(player, "nanny_coo");
        soothe(player);
    }

    /** Рука на макушке: лечение и «Под крылышком». */
    private void soothe(ServerPlayer player) {
        act(Action.PAT, 50);
        feel(Mood.HAPPY, 60);
        Story.set(player, "patted");
        ((ServerLevel) level()).sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 2.1, player.getZ(), 4, 0.3, 0.1, 0.3, 0.02);
        DiaperLogic.play(player, MyMod.SOUND_PURR.get(), 0.6F, 1.1F);
        Milestones.award(player, "nanny_pat", "done");
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, isKeter() ? 300 : 160, isKeter() ? 1 : 0));
        player.addEffect(new MobEffectInstance(MyMod.CUDDLED, isKeter() ? 3600 : 1800, 0));
        if (random.nextInt(4) == 0) {
            player.addEffect(new MobEffectInstance(MyMod.GIGGLES, 200, 0));
        }
        if (isKeter()) { // укрывает светом
            ((ServerLevel) level()).sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1, player.getZ(), 30, 0.5, 0.9, 0.5, 0.02);
        }
        NannyMemory m = memory(player);
        if (m.patDay != day()) {
            m.patDay = day();
            addTrust(player, 1);
        }
    }

    // Катана (сам бой — в NannyGuard)

    /** С уровня «друг» няня защищает и от голема, и от собаки, если они напали. */
    boolean isProtected(ServerPlayer player) {
        NannyMemory m = memories.get(player.getUUID());
        return m != null && !isAngry(m) && m.level().atLeast(NannyMemory.Level.FRIEND);
    }

    private List<ServerPlayer> audience() {
        return audience(32);
    }

    private List<ServerPlayer> audience(double radius) {
        return ((ServerLevel) level()).getPlayers(p -> p.isAlive() && distanceToSqr(p) < radius * radius);
    }

    /** Речь перед боем каждый игрок слышит не чаще раза в пять минут; в остальное время няня работает молча. */
    void beforeFight(@Nullable String foe, @Nullable String special, @Nullable net.minecraft.world.entity.Mob kin) {
        for (Talk talk : List.copyOf(talks.values())) {
            endTalk(talk.player);
        }
        shop.close();
        tights.beforeFight();
        scold.release();
        boolean leading = bedtime.beforeFight();
        for (ServerPlayer player : audience()) {
            Story.set(player, "fight");
            Story.set(player, "fight:" + getStyle().weapon.id());
            if (special != null && maySpecial(player)) {
                boolean naughty = Kin.GREETED.contains(special) && OtherMods.met(player, kin); // недавно здоровались по-хорошему, а он дерётся
                sayRandom(player, naughty ? special.endsWith("sister") ? "nanny_naughty_sister" : "nanny_naughty_brother" : "nanny_boss_" + special, kin.getType().getDescription());
                greeted.add(player.getUUID());
                continue;
            }
            if (leading || !mayBoast(player)) {
                continue;
            }
            boolean near = distanceToSqr(player) <= 100;
            if (foe != null) {
                sayRandom(player, "nanny_foe_" + foe);
            } else if (near && random.nextInt(100) < trait(BOLD) / 2) {
                if (knowsSefira(player)) {
                    say(player, getStyle().battleCry());
                } else {
                    sayRandom(player, "nanny_cry");
                }
            } else {
                sayRandom(player, !near ? "nanny_guard_far" : isProtected(player) ? "nanny_guard_friend" : "nanny_guard_near");
            }
            boasted.add(player.getUUID());
        }
    }

    private static final String BOAST = "mymod_boast";
    private static final int BOAST_PAUSE = 5 * DiaperLogic.MINUTE;
    /** Кто слышал речь перед этим боем: только им няня скажет что-нибудь и после. */
    private final Set<UUID> boasted = new HashSet<>();

    /** Общая пауза для всех нянь сразу: две сестры не говорят речи по очереди. */
    private boolean mayBoast(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        long now = level().getGameTime(), last = data.getLong(BOAST);
        if (data.contains(BOAST) && now >= last && now - last < BOAST_PAUSE) {
            return false;
        }
        data.putLong(BOAST, now);
        return true;
    }

    /** Братикам, сестричкам и тёзкам няня говорит словечко не чаще раза в минуту. */
    private boolean maySpecial(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        long now = level().getGameTime(), last = data.getLong("mymod_special");
        if (last != 0 && now >= last && now - last < DiaperLogic.MINUTE) {
            return false;
        }
        data.putLong("mymod_special", now);
        return true;
    }

    /** Перед каждой новой серией по финальному боссу няня договаривает свою речь. */
    void beforeSeries(int number, boolean last) {
        if (last && number >= 1 && number <= 3) {
            for (ServerPlayer player : audience(64)) {
                sayRandom(player, "nanny_final_" + number);
            }
        }
    }

    /** Реплика из сцены: слышат все, кто рядом. */
    void shout(String key) {
        for (ServerPlayer player : audience(64)) {
            sayRandom(player, key);
        }
    }

    /** Братики и сестрички встают вокруг няни в обычном виде, машут и через четверть минуты уходят в свет. */
    public void callSiblings(ServerPlayer player) {
        if (!(level() instanceof ServerLevel server) || !server.getEntitiesOfClass(SiblingEntity.class, getBoundingBox().inflate(16)).isEmpty()) {
            return;
        }
        double facing = Math.atan2(player.getZ() - getZ(), player.getX() - getX());
        for (int i = 0; i < SiblingEntity.COUNT; i++) {
            Vec3 spot = null;
            for (int t = 0; t < 12 && spot == null; t++) { // полукругом за няней, а где занято, там поближе или сбоку
                double a = facing + Math.PI + (i < 2 ? i * 0.5 - 0.95 : i * 0.5 - 0.55) + (t % 4 - 1.5) * 0.15 * (t / 4), r = 2.4 - t / 4 * 0.6;
                for (int dy = 1; dy >= -2 && spot == null; dy--) {
                    Vec3 at = new Vec3(getX() + Math.cos(a) * r, Math.floor(getY()) + dy, getZ() + Math.sin(a) * r);
                    BlockPos under = BlockPos.containing(at.x, at.y - 0.2, at.z);
                    if (server.noCollision(MyMod.SIBLING.get().getDimensions().makeBoundingBox(at)) && server.getBlockState(under).isFaceSturdy(server, under, net.minecraft.core.Direction.UP)) {
                        spot = at;
                    }
                }
            }
            SiblingEntity.visit(server, spot == null ? position() : spot, player, i);
        }
        playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 2, 1.3F);
    }

    /** Кетер призналась этому игроку, как её зовут. */
    private void rememberName(ServerPlayer player) {
        if (isKeter() && Story.has(player, "k_name") && getCustomName() != null && getCustomName().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t
                && t.getKey().equals("nanny.iamababymod.name.keter")) {
            setCustomName(Component.translatable("nanny.iamababymod.name.nastya"));
        }
    }

    @Nullable
    private Runnable reply;
    private int replyIn;

    void replyLater(ServerPlayer player, String key, Component name) {
        replyIn = 30;
        reply = () -> {
            if (player.isAlive() && player.level() == level()) {
                sayRandom(player, key, name);
            }
        };
    }

    /** Большой враг: няня называет его по имени и просит постоять позади. */
    void beforeBoss(String boss, Component name, boolean speech) {
        for (Talk talk : List.copyOf(talks.values())) {
            endTalk(talk.player);
        }
        shop.close();
        for (ServerPlayer player : audience(64)) {
            Story.set(player, "boss");
            Story.set(player, "fight");
            if (speech) {
                sayRandom(player, "nanny_boss_" + boss, name);
            }
        }
    }

    /** С кем няня поздоровалась по-семейному в этом бою: им же потом расскажет, куда родня отправилась. */
    private final java.util.Set<UUID> greeted = new java.util.HashSet<>();

    /** Няня видит в нём врага. */
    boolean sees(net.minecraft.world.entity.Mob mob) {
        return guard.threatens(mob);
    }

    /** Родня уложена: ангела на работку, демонёнка в угол. */
    void byeKin(String kin, Component name) {
        for (ServerPlayer player : audience(64)) {
            if (greeted.remove(player.getUUID())) {
                sayRandom(player, "nanny_bye_" + kin, name);
                boasted.remove(player.getUUID());
            }
        }
        greeted.clear();
    }

    void afterBoss(boolean last, @Nullable String kin, @Nullable Component name) {
        feel(Mood.HAPPY, 100);
        act(Action.GIGGLE, 45);
        for (ServerPlayer player : audience(64)) {
            if (last || kin == null) {
                sayRandom(player, last ? "nanny_final_done" : "nanny_boss_done");
            }
            if (kin != null) {
                sayRandom(player, "nanny_bye_" + kin, name);
            }
            Milestones.award(player, "boss", "done");
            Story.set(player, "boss_won");
        }
    }

    /** Смертельный удар рядом с няней: погремушка звенит, и няня уже рядом. */
    public void rescue(ServerPlayer player) {
        endTalk(player);
        if (distanceToSqr(player) > 6) {
            Vec3 from = position();
            if (teleportNear(player)) {
                ((ServerLevel) level()).sendParticles(ParticleTypes.CHERRY_LEAVES, from.x, from.y + 1, from.z, 20, 0.4, 0.8, 0.4, 0);
            }
        }
        Story.set(player, "saved");
        attend(player);
        talkTicks = 60;
        sayRandom(player, "nanny_rescue");
        act(Action.PAT, 50);
        feel(Mood.SURPRISED, 50);
        Milestones.award(player, "rescue", "done");
        guard.hurry();
    }

    /** Возвращается и отшучивается: чужим коротко, друзьям с подтруниванием. */
    void afterFight() {
        feel(Mood.HAPPY, 100);
        if (bedtime.leading()) {
            bedtime.afterFight();
            return;
        }
        ServerPlayer nearest = null;
        for (ServerPlayer player : audience()) {
            boolean friendly = !isAngryAt(player) && memory(player).level().atLeast(NannyMemory.Level.PAL);
            if (boasted.remove(player.getUUID())) {
                sayRandom(player, friendly ? "nanny_tease" : "nanny_guard_done");
            }
            if (friendly && (nearest == null || distanceToSqr(player) < distanceToSqr(nearest))) {
                nearest = player;
            }
        }
        if (nearest != null) {
            getNavigation().moveTo(nearest, 0.75);
            getLookControl().setLookAt(nearest, 30, 30);
            act(Action.GIGGLE, 45);
        } else {
            act(Action.NONE, 0);
        }
    }

    /** Пока одна сестра разговаривает, защищает другая. */
    boolean leavesToSister() {
        return !talks.isEmpty() && !level().getEntitiesOfClass(NannyEntity.class, getBoundingBox().inflate(24),
                n -> n != this && n.isAlive() && n.talks.isEmpty() && !n.onStage).isEmpty();
    }

    /** Для автотестов: кого няня сейчас считает врагом. */
    public boolean isEnemy(net.minecraft.world.entity.Mob mob) {
        return guard.threatens(mob);
    }

    /** Предупреждает знакомых о крипере, а проголодавшимся даёт хлеб (раз в день). */
    private void lookAfterFriends() {
        long now = level().getGameTime();
        for (Player near : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(12), p -> p.isAlive() && !p.isSpectator() && !p.isCreative())) {
            NannyMemory m = memories.get(near.getUUID());
            if (!(near instanceof ServerPlayer player) || m == null || !m.known || isAngry(m)) {
                continue;
            }
            if (now >= nextWarning && !Config.NANNY_GUARD.get() && !level().getEntitiesOfClass(Creeper.class, player.getBoundingBox().inflate(8), Creeper::isAlive).isEmpty()) {
                nextWarning = now + DiaperLogic.MINUTE;
                feel(Mood.SURPRISED, 60);
                sayRandom(player, "nanny_creeper");
            }
            if (m.snackDay != day() && player.getFoodData().getFoodLevel() <= 5 + trait(CARING) / 14 && distanceToSqr(player) < 36) {
                m.snackDay = day();
                DiaperLogic.give(player, new ItemStack(Items.BREAD, 3));
                sayRandom(player, "nanny_snack");
                Story.set(player, "snack");
            }
        }
    }

    // Память и дружба

    NannyMemory memory(Player player) {
        return memories.computeIfAbsent(player.getUUID(), id -> new NannyMemory());
    }

    private long day() {
        return level().getDayTime() / DAY;
    }

    private boolean isAngry(NannyMemory m) {
        return m.angryDay == day();
    }

    public int trustOf(Player player) {
        return memory(player).trust;
    }

    public boolean isAngryAt(Player player) {
        return isAngry(memory(player));
    }

    public boolean isFollowing(Player player) {
        return player.getUUID().equals(friendId);
    }

    private void addTrust(ServerPlayer player, int amount) {
        NannyMemory m = memory(player);
        NannyMemory.Level before = m.level();
        m.trust = Math.max(NannyMemory.MIN_TRUST, m.trust + amount);
        NannyMemory.Level after = m.level();
        if (after.ordinal() > before.ordinal()) {
            tell(player, Component.translatable("message.iamababymod.nanny_level", getDisplayName(),
                    Component.translatable("nanny.iamababymod.level." + after.name().toLowerCase(java.util.Locale.ROOT))).withStyle(ChatFormatting.GOLD));
            particles(ParticleTypes.HEART, 7);
            feel(Mood.HAPPY, 100);
            if (after.atLeast(NannyMemory.Level.BEST)) {
                Milestones.award(player, "nanny_best", "done");
            }
        }
    }

    int discount(Player player) {
        NannyMemory.Level level = memory(player).level();
        return level == NannyMemory.Level.FAMILY ? 3 : level == NannyMemory.Level.BEST ? 2 : level.atLeast(NannyMemory.Level.FRIEND) ? 1 : 0;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) {
            tag.putLong("Home", home.asLong());
        }
        tag.putString("Style", getStyle().id());
        tag.putBoolean("Visitor", visitor);
        tag.putBoolean("Punished", punished);
        play.save(tag);
        tag.putIntArray("Traits", traits);
        ListTag list = new ListTag();
        memories.forEach((id, m) -> list.add(m.save(id)));
        tag.put("Memories", list);
        if (friendId != null) {
            tag.putUUID("Friend", friendId);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        com.iamababymod.Legacy.name(this);
        setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY); // ведро или пшеница, если выгрузили посреди дела
        if (tag.contains("Home")) {
            home = BlockPos.of(tag.getLong("Home"));
            restrictTo(home, HOME_RADIUS);
        }
        for (NannyStyle style : NannyStyle.values()) { // няни из прошлых версий остаются такими, как были
            if (style.id().equals(tag.getString("Style"))) {
                setStyle(style);
            }
        }
        play.load(tag);
        visitor = tag.getBoolean("Visitor");
        punished = tag.getBoolean("Punished");
        int[] saved = tag.getIntArray("Traits");
        if (saved.length == traits.length) {
            traits = saved;
        }
        friendId = tag.hasUUID("Friend") ? tag.getUUID("Friend") : null;
        memories.clear();
        for (Tag entry : tag.getList("Memories", Tag.TAG_COMPOUND)) {
            CompoundTag memory = (CompoundTag) entry;
            memories.put(memory.getUUID("Player"), NannyMemory.load(memory));
        }
    }

    // Предметы и удар

    @Override
    protected InteractionResult mobInteract(Player who, InteractionHand hand) {
        ItemStack stack = com.iamababymod.diaper.SwaddleLogic.wrapped(who) ? ItemStack.EMPTY : who.getItemInHand(hand); // в пелёнке в ручках ничего нет
        if (stack.is(Items.LEAD)) {
            if (!level().isClientSide) {
                safety.refuse("nanny_no_leash");
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (hand != InteractionHand.MAIN_HAND || !(stack.isEmpty() || isGift(stack) || stack.is(MyMod.EMPTY_BABY_BOTTLE) || stack.is(MyMod.RATTLE))) {
            return super.mobInteract(who, hand);
        }
        if (!(who instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }
        if (guard.active()) {
            return InteractionResult.CONSUME;
        }
        if (carry.active() && (carry.baby() != player || carry.asleep())) { // руки заняты; спящий просыпается
            if (carry.baby() == player) {
                carry.wake();
            } else if (mayClick(player)) {
                sayRandom(player, "nanny_carry_busy");
            }
            return InteractionResult.CONSUME;
        }
        if (party != null) {
            if (mayClick(player)) {
                party.wish(player, this);
            }
            return InteractionResult.CONSUME;
        }
        if (player.isSecondaryUseActive() && !isAngryAt(player)) { // Shift + ПКМ — сразу в лавку
            shop.open(player);
        } else if (receive(player, stack)) {
            Talk talk = talks.get(player.getUUID());
            if (talk != null && talk.shown != null) {
                show(player, false);
            }
        } else if (mayClick(player)) {
            startTalk(player, true);
        }
        return InteractionResult.CONSUME;
    }

    private static int treatValue(ItemStack stack) {
        return stack.is(Items.CAKE) ? 5 : stack.is(Items.COOKIE) || stack.is(Items.PUMPKIN_PIE) ? 2 : 0;
    }

    private static boolean isGift(ItemStack stack) {
        return stack.is(ItemTags.SMALL_FLOWERS) || treatValue(stack) > 0 || stack.has(MyMod.DRAWING);
    }

    /** Берёт цветок, угощение или пустую бутылочку. Обиженная няня берёт только цветок. */
    private boolean receive(ServerPlayer player, ItemStack stack) {
        NannyMemory m = memory(player);
        if (stack.is(ItemTags.SMALL_FLOWERS)) {
            stack.consume(1, player);
            sayRandom(player, isAngry(m) ? "nanny_forgive" : "nanny_flower");
            m.angryDay = -1;
            follow(player);
            feel(Mood.HAPPY, 100);
            particles(ParticleTypes.HEART, 7);
            addTrust(player, 3);
            return true;
        }
        if (isAngry(m)) {
            return false;
        }
        com.iamababymod.diaper.Drawing drawing = stack.get(MyMod.DRAWING);
        if (drawing != null) {
            stack.consume(1, player);
            particles(ParticleTypes.HEART, 7);
            boolean ask = mayShare(player, drawing);
            if (ask && !talks.containsKey(player.getUUID())) {
                openTalk(player);
            }
            play.receive(player, drawing);
            chatTrust(player, 3);
            if (ask) {
                Talk talk = talks.get(player.getUUID());
                talk.shown = drawing;
                play(player, talk, NannyDialog.NODES.get("n_share"));
            }
            return true;
        }
        int treat = treatValue(stack);
        if (treat > 0) {
            stack.consume(1, player);
            feel(Mood.HAPPY, 100);
            sayRandom(player, "nanny_treat");
            particles(ParticleTypes.HAPPY_VILLAGER, 10);
            addTrust(player, treat);
            return true;
        }
        if (stack.is(MyMod.EMPTY_BABY_BOTTLE)) {
            ItemStack full = DiaperDesign.like(new ItemStack(MyMod.BABY_BOTTLE.get()), stack);
            stack.consume(1, player);
            DiaperLogic.give(player, full);
            sayRandom(player, "nanny_refill");
            addTrust(player, 1);
            return true;
        }
        return false;
    }

    /** Спрашивать ли, показать ли рисунок на сайте: только самого художника и в спокойную минутку. Отказался, значит, сегодня больше не спрашиваем. */
    private boolean mayShare(ServerPlayer player, com.iamababymod.diaper.Drawing drawing) {
        return com.iamababymod.Config.SHARE_DRAWINGS.get() && !isKeter() && drawing.author().equals(player.getGameProfile().getName())
                && memory(player).opened.getOrDefault("n_share", -1L) != day() && !isBusy(player);
    }

    private void follow(Player player) {
        friendId = player.getUUID();
        friendAway = 0;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if ((guard.active() || scold.active() || onStage) && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        if (!level().isClientSide && safety.spare(source, amount)) {
            return false;
        }
        int leaves = safety.leaves();
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && (safety.leaves() != leaves || safety.enough(source))) {
            return true;
        }
        if (hurt && source.getEntity() instanceof ServerPlayer player) {
            NannyMemory m = memory(player);
            boolean friend = m.level().atLeast(NannyMemory.Level.PAL);
            if (!scold.provoked(player)) { // первый раз прощает любого
                endTalk(player);
                feel(Mood.SURPRISED, 60);
                sayRandom(player, "nanny_hit_first");
                playSound(random.nextBoolean() ? MyMod.SOUND_HEY.get() : MyMod.SOUND_OH.get(), 1, 1);
                return true;
            }
            tights.beforeFight();
            addTrust(player, friend ? -2 : -5);
            if (!friend) {
                m.angryDay = day();
            }
            endTalk(player);
            shop.close();
            feel(Mood.OFFENDED, 200);
            act(Action.NONE, 0);
            if (player.getUUID().equals(friendId)) {
                friendId = null;
            }
            particles(ParticleTypes.ANGRY_VILLAGER, 5);
            pillow.stop(false);
            scold.begin(player, friend);
        }
        return hurt;
    }

    // Никаких клеток, лодок и поводков (NannySafety)

    public NannySafety safety() {
        return safety;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && isAlive()) {
            safety.tick();
        }
    }

    /** Ходит только ножками. Из сохранённого мира вместе с лодкой загрузиться надо, иначе няня пропадёт; слезет она сразу. */
    @Override
    public boolean startRiding(Entity vehicle, boolean force) {
        if (level().isClientSide || tickCount == 0) {
            return super.startRiding(vehicle, force);
        }
        safety.refuse("nanny_no_ride");
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    /** Чужой мод мог поднять урон уже после проверки в hurt. Команда /kill по-прежнему работает. */
    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide && !isRemoved() && !source.is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL) && mayLeave()) {
            safety.leave(source);
            return;
        }
        if (source.is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL) && level() instanceof ServerLevel server) {
            List<ServerPlayer> near = server.getPlayers(p -> p.distanceToSqr(this) < 64 * 64);
            (near.isEmpty() ? server.players() : near).forEach(p -> Story.set(p, "nanny_killed")); // кто набрал команду, игра не говорит
        }
        super.die(source);
    }

    /** Один раз разнесла клетку: об этом можно спросить. */
    private boolean punished;

    void punished() {
        punished = true;
        act(Action.POSE, 60);
        feel(Mood.FIERCE, 60);
    }

    /** Посреди боя и сцены не уходит: там ей и так ничего не сделать. */
    boolean mayLeave() {
        return !guard.active() && !scold.active() && !onStage;
    }

    /** На празднике или уже прощается: остаётся на месте, но целой. */
    boolean mustStay() {
        return party != null || guest || leaving > 0;
    }

    boolean isFriendly(Player player) {
        NannyMemory m = memories.get(player.getUUID());
        return m != null && !isAngry(m) && m.level().atLeast(NannyMemory.Level.PAL);
    }

    /** Куда уходить: домой, а если дома ещё нет, то тут же рядом. */
    BlockPos refugeCenter() {
        return home == null ? blockPosition() : home;
    }

    /** Бросает все дела и никого больше не провожает. */
    void dropEverything() {
        shop.close();
        for (Talk talk : List.copyOf(talks.values())) {
            endTalk(talk.player);
        }
        talkTicks = 0;
        reply = null;
        friendId = null;
        escort = null;
        hide.stop(false);
        play.stop();
        pillow.stop(false);
        carry.stop();
        stroll.drop();
        tights.beforeFight();
        bedtime.drop();
        bedside.stop();
        getNavigation().stop();
        act(Action.NONE, 0);
    }

    /** Дуется до завтра. */
    void sulk(ServerPlayer player) {
        addTrust(player, -5);
        memory(player).angryDay = day();
        feel(Mood.OFFENDED, 200);
    }

    // Разговор

    private final Map<UUID, Long> lastClick = new HashMap<>();

    /** Пауза между щелчками по няне — полсекунды. */
    private boolean mayClick(Player player) {
        long now = level().getGameTime();
        Long last = lastClick.get(player.getUUID());
        if (last != null && now - last < CLICK_PAUSE) {
            return false;
        }
        lastClick.put(player.getUUID(), now);
        return true;
    }

    void startTalk(ServerPlayer player, boolean playerStarted) {
        NannyMemory m = memory(player);
        if (isAngry(m)) {
            openTalk(player);
            feel(Mood.OFFENDED, 100);
            sayRandom(player, "nanny_offended");
            particles(ParticleTypes.ANGRY_VILLAGER, 3);
            show(player, false);
            return;
        }
        // Если игрок дерётся или занят сундуком, няня только здоровается в чате
        boolean window = playerStarted || !isBusy(player);
        if (window) {
            openTalk(player);
        }
        long now = level().getGameTime();
        if (!isKeter()) {
            Story.meet(player, getUUID());
        }
        greet(player, m, now - m.lastMet);
        boolean firstKeter = isKeter() && !m.known;
        m.known = true;
        m.talks++;
        m.lastMet = now;
        m.lastGreetDay = day();
        Milestones.award(player, "nanny", "done");
        if (m.lastBottleDay != day()) {
            m.lastBottleDay = day();
            sayRandom(player, "nanny_bottle");
            DiaperLogic.give(player, new ItemStack(MyMod.BABY_BOTTLE.get()));
        } else {
            if (m.giftDay != day() && m.level().atLeast(NannyMemory.Level.FRIEND)) {
                gift(player, m);
            }
            chatTrust(player, 1);
        }
        attend(player);
        if (window) {
            Talk talk = talks.get(player.getUUID());
            if (firstKeter) {
                play(player, talk, NannyDialog.NODES.get("k_hello"));
            } else if (m.talks > 1 && !openWith(player, talk) && !recall(player) && (random.nextInt(3) > 0 || !askQuestion(player, talk))) {
                sayRandom(player, isKeter() ? "keter_else" : "nanny_else");
            }
            show(player, !playerStarted);
        }
    }

    boolean isBusy(ServerPlayer player) {
        return player.hurtTime > 0 || player.containerMenu != player.inventoryMenu || player.isPassenger()
                || !level().getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, player.getBoundingBox().inflate(10), LivingEntity::isAlive).isEmpty();
    }

    /** Няня заводит речь о том, что видит прямо сейчас: одежда, мишка, погода, недавний случай. Об одном и том же раз в день. */
    private boolean openWith(ServerPlayer player, Talk talk) {
        NannyMemory m = memory(player);
        Map<NannyDialog.Node, Float> score = new HashMap<>();
        for (NannyDialog.Node n : NannyDialog.NODES.values()) {
            if (n.open() && m.opened.getOrDefault(n.id(), -1L) != day() && open(player, n)) {
                score.put(n, n.priority() + random.nextFloat() * 3 - (m.opened.containsKey(n.id()) ? 2 : 0));
            }
        }
        NannyDialog.Node best = score.keySet().stream().max(java.util.Comparator.comparing(score::get)).orElse(null);
        if (best == null || best.priority() < 5 && random.nextInt(5) == 0) {
            return false;
        }
        m.opened.put(best.id(), day());
        play(player, talk, best);
        return true;
    }

    void openTalk(ServerPlayer player) {
        rememberName(player);
        Talk talk = new Talk(player);
        talks.put(player.getUUID(), talk);
        chooseTopics(player, talk);
        attend(player);
    }

    /** Пока окно открыто, няня стоит рядом; если игрок ушёл, окно закрывается. */
    private void tickTalks() {
        for (Talk talk : List.copyOf(talks.values())) {
            ServerPlayer player = talk.player;
            if (player.isRemoved() || !player.isAlive() || player.level() != level() || distanceToSqr(player) > 100) {
                endTalk(player);
                continue;
            }
            attend(player);
            if (talk.reopen && player.containerMenu == player.inventoryMenu) {
                talk.reopen = false;
                sayRandom(player, "nanny_else");
                show(player, false);
            }
        }
    }

    /** Лавку закрыли: продолжаем разговор. */
    void shopClosed(Player player) {
        Talk talk = talks.get(player.getUUID());
        if (talk != null) {
            talk.reopen = true;
        }
    }

    /** Разговоры дружат постепенно: не больше CHAT_TRUST доверия в день. */
    void chatTrust(ServerPlayer player, int amount) {
        NannyMemory m = memory(player);
        if (m.chatDay != day()) {
            m.chatDay = day();
            m.chatTrust = 0;
        }
        if (m.chatTrust < CHAT_TRUST) {
            m.chatTrust += amount;
            addTrust(player, amount);
        }
    }

    private void greet(ServerPlayer player, NannyMemory m, long away) {
        NannyMemory.Level level = m.level();
        String key;
        if (!m.known) {
            if (isKeter()) {
                return;
            }
            key = "nanny_first";
        } else if (away > 7 * DAY) {
            key = "nanny_week";
        } else if (away > DAY) {
            key = "nanny_day";
        } else if (away > 5 * DiaperLogic.MINUTE) {
            key = level.atLeast(NannyMemory.Level.BEST) ? "nanny_hello_best" : level.atLeast(NannyMemory.Level.FRIEND) ? "nanny_hello_friend" : "nanny_hello";
        } else {
            return;
        }
        sayRandom(player, key, shortName());
        act(Action.WAVE, 40);
    }

    /** Имя без слова «няня»: «Здравствуй, я Марта, я няня…» */
    Component shortName() {
        Component name = getCustomName();
        return name == null ? getDisplayName() : name.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t && t.getKey().startsWith("nanny.iamababymod.name.")
                ? Component.translatable(t.getKey().replace(".name.", ".short.")) : name;
    }

    /** Другу — маленький подарок раз в день; лучшему другу первым делом мишка. */
    private void gift(ServerPlayer player, NannyMemory m) {
        m.giftDay = day();
        ItemStack gift;
        if (m.level().atLeast(NannyMemory.Level.BEST) && !m.teddyGiven) {
            m.teddyGiven = true;
            gift = new ItemStack(MyMod.TEDDY_ITEM.get());
        } else {
            gift = switch (random.nextInt(5)) {
                case 0 -> new ItemStack(Items.COOKIE, 4);
                case 1 -> new ItemStack(Items.HONEY_BOTTLE);
                case 2 -> NannyShop.hero(random.nextBoolean() ? MyMod.PACIFIER.get() : MyMod.RATTLE.get(), random);
                case 3 -> NannyShop.hero(MyMod.TEETHER.get(), random);
                default -> new ItemStack(Items.CORNFLOWER, 2);
            };
        }
        sayRandom(player, "nanny_gift");
        DiaperLogic.give(player, gift);
        feel(Mood.HAPPY, 80);
    }

    /** Вспоминает, что игрок отвечал раньше; каждый ответ — один раз. */
    private boolean recall(ServerPlayer player) {
        NannyMemory m = memory(player);
        List<String> known = m.answers.keySet().stream().filter(q -> !m.recalled.contains(q) && NannyDialog.NODES.containsKey(q)).sorted().toList();
        if (known.isEmpty() || random.nextInt(2) != 0) {
            return false;
        }
        String question = known.get(random.nextInt(known.size()));
        m.recalled.add(question);
        say(player, NannyDialog.text("dlg.iamababymod." + question + ".a" + m.answers.get(question) + ".m", this));
        return true;
    }

    // Дерево диалогов

    /** Выполнено ли условие из dialog.txt. */
    private boolean holds(ServerPlayer player, String condition) {
        if (condition.equals("-keter")) {
            return !isKeter();
        }
        if (condition.startsWith("!")) {
            return !holds(player, condition.substring(1));
        }
        if (condition.startsWith("+")) {
            return Story.has(player, condition.substring(1));
        }
        if (condition.startsWith("-")) {
            return !Story.has(player, condition.substring(1));
        }
        if (condition.startsWith("mood_")) {
            return com.iamababymod.diaper.Mood.of(player).id().equals(condition.substring(5));
        }
        if (condition.startsWith("y_")) { // было вчера
            return Story.daysAgo(player, condition.substring(2)) == 1;
        }
        if (condition.startsWith("is_")) {
            return getStyle().id().equals(condition.substring(3));
        }
        if (condition.startsWith("dream")) {
            return DiaperLogic.data(player).lastDream == condition.charAt(5) - '0';
        }
        NannyMemory.Level level = memory(player).level();
        return switch (condition) {
            case "keter" -> isKeter();
            case "ready" -> Errands.ready(player, getStyle());
            case "beads" -> Errands.beads(player) != 0;
            case "bracelet" -> Errands.carries(player);
            case "given" -> Errands.has(player, getStyle());
            case "visitor" -> visitor;
            case "kara" -> punished;
            case "sock" -> carries(player, MyMod.SOCK.get());
            case "katana", "scythe", "spear", "twins" -> getStyle().weapon == NannyStyle.Weapon.valueOf(condition.toUpperCase(java.util.Locale.ROOT));
            case "evening" -> isEvening();
            case "rain" -> level().isRaining() && !level().isThundering();
            case "thunder" -> level().isThundering();
            case "wet" -> DiaperLogic.data(player).isWet();
            case "swaddled" -> com.iamababymod.diaper.SwaddleLogic.wrapped(player);
            case "diary" -> com.iamababymod.diaper.Notebook.hasDiary(player);
            case "diary_art" -> com.iamababymod.diaper.Notebook.drawn(player);
            case "diary_old" -> com.iamababymod.diaper.Notebook.canRestore(player);
            case "carried" -> player.getVehicle() == this;
            case "diaper" -> DiaperLogic.data(player).worn;
            case "pacifier" -> DiaperLogic.data(player).pacifier;
            case "bodysuit" -> player.getItemBySlot(EquipmentSlot.CHEST).is(MyMod.BODYSUIT);
            case "tutu" -> player.getItemBySlot(EquipmentSlot.LEGS).is(MyMod.TUTU);
            case "tights" -> com.iamababymod.diaper.TightsLogic.wears(player);
            case "locked" -> com.iamababymod.diaper.TightsLogic.locked(player);
            case "sundress" -> player.getItemBySlot(EquipmentSlot.CHEST).is(MyMod.SUNDRESS);
            case "overalls" -> player.getItemBySlot(EquipmentSlot.LEGS).is(MyMod.OVERALLS);
            case "hat" -> com.iamababymod.diaper.ColdLogic.warmHat(player);
            case "snow" -> com.iamababymod.diaper.ColdLogic.snowy(player);
            case "chilly" -> DiaperLogic.data(player).chilled;
            case "powder" -> carries(player, MyMod.BABY_POWDER.get());
            case "creamy" -> player.hasEffect(MyMod.CREAMY);
            case "teddy" -> carries(player, MyMod.TEDDY_ITEM.get());
            case "pack" -> carries(player, MyMod.DIAPER_PACK.get());
            case "rattle" -> carries(player, MyMod.RATTLE.get());
            case "hurt" -> player.getHealth() < player.getMaxHealth() * 0.6F;
            case "drowsy" -> player.hasEffect(MyMod.DROWSY);
            case "following" -> isFollowing(player);
            case "two" -> !level().getEntitiesOfClass(NannyEntity.class, getBoundingBox().inflate(16), n -> n != this && n.isAlive() && !n.isKeter()).isEmpty();
            case "first" -> Story.nannies(player) <= 1;
            case "others" -> Story.nannies(player) > 1;
            case "acq" -> level.atLeast(NannyMemory.Level.ACQUAINTANCE);
            case "pal" -> level.atLeast(NannyMemory.Level.PAL);
            case "friend" -> level.atLeast(NannyMemory.Level.FRIEND);
            case "close" -> level.atLeast(NannyMemory.Level.CLOSE);
            case "best" -> level.atLeast(NannyMemory.Level.BEST);
            case "family" -> level.atLeast(NannyMemory.Level.FAMILY);
            default -> throw new IllegalArgumentException(condition);
        };
    }

    private static boolean carries(Player player, Item item) {
        return player.getInventory().contains(new ItemStack(item)) || player.getInventory().hasAnyMatching(s -> s.is(item));
    }

    private boolean open(ServerPlayer player, NannyDialog.Node node) {
        return node.when().stream().allMatch(c -> holds(player, c));
    }

    public boolean opensForTest(ServerPlayer player, NannyDialog.Node node) {
        return open(player, node);
    }

    public boolean mayOpenForTest(ServerPlayer player, NannyDialog.Node node) {
        return open(player, node) | node.when().stream().map(c -> holds(player, c)).reduce(false, Boolean::logicalOr);
    }

    /** Самые подходящие темы: сначала важные и новые, уже сказанное — в последнюю очередь. */
    private void chooseTopics(ServerPlayer player, Talk talk) {
        NannyMemory m = memory(player);
        Map<NannyDialog.Node, Float> score = new HashMap<>();
        for (NannyDialog.Node n : NannyDialog.NODES.values()) {
            if (n.topic() && open(player, n) && (n.repeat() || n.keep() || !m.seen.contains(n.id()))) {
                score.put(n, n.priority() + random.nextFloat() * 1.5F - (talk.used.contains(n.id()) ? 8 : 0)
                        - (!n.repeat() && Story.has(player, "seen:" + n.id()) ? 4 : 0));
            }
        }
        talk.topics = score.keySet().stream().sorted(java.util.Comparator.comparing(n -> -score.get(n))).limit(TOPICS).toList();
    }

    /** Няня произносит реплику дерева и ждёт ответа, если он предусмотрен. */
    private void play(ServerPlayer player, Talk talk, NannyDialog.Node node) {
        String key = "dlg:" + node.id();
        int count = node.lines().size(), last = lastPhrase.getOrDefault(key, 0);
        int variant = count == 1 ? 1 : 1 + random.nextInt(last == 0 ? count : count - 1);
        variant = last > 0 && count > 1 && variant >= last ? variant + 1 : variant;
        lastPhrase.put(key, variant);
        String speakers = node.lines().get(variant - 1);
        for (int i = 0; i < speakers.length(); i++) {
            Component line = NannyDialog.text("dlg.iamababymod." + node.id() + "." + variant + "." + (i + 1), this);
            if (speakers.charAt(i) == 'S') { // вставляет слово сестра
                boolean here = teaser != null && teaser.isAlive() && teaser.level() == level();
                line = Component.translatable("nanny.iamababymod.say", (here ? teaser.getDisplayName().copy() : getType().getDescription().copy()).withStyle(ChatFormatting.LIGHT_PURPLE), line);
                if (here) {
                    teaser.feel(Mood.SMIRK, 100);
                    teaser.act(Action.TALK, 50);
                }
            }
            say(player, line);
        }
        memory(player).seen.add(node.id());
        talk.used.add(node.id());
        Story.set(player, "seen:" + node.id());
        talk.books = false;
        talk.book = null;
        talk.node = node.ask() || node.answers().stream().anyMatch(a -> a.when().stream().allMatch(c -> holds(player, c))) ? node : null;
        for (String effect : node.effects()) {
            apply(player, talk, effect);
        }
        if (talks.get(player.getUUID()) != talk) {
            return; // разговор сменился сценой
        }
        if (talk.node == null && !talk.books) {
            if (node.topic()) {
                chatTrust(player, 1);
            }
            if (++talk.sinceAsk >= 2 && random.nextInt(100) < 30 + trait(TALKATIVE) / 2) {
                askQuestion(player, talk);
            }
        }
        chooseTopics(player, talk);
    }

    private void apply(ServerPlayer player, Talk talk, String effect) {
        switch (effect) {
            case "happy" -> feel(Mood.HAPPY, 80);
            case "surprised" -> feel(Mood.SURPRISED, 60);
            case "giggle" -> {
                feel(Mood.HAPPY, 80);
                act(Action.GIGGLE, 45);
            }
            case "shine" -> particles(ParticleTypes.END_ROD, 20);
            case "trust" -> chatTrust(player, 2);
            case "book" -> talk.books = true;
            case "siblings" -> callSiblings(player);
            case "keter_name" -> rememberName(player);
            case "keter" -> {
                List<Component> said = List.copyOf(talk.lines);
                if (callKeter(player)) {
                    said.forEach(line -> sayAloud(player, line));
                } else {
                    sayRandom(player, "keter_wait");
                }
            }
            case "bed_go" -> {
                talk.closing = true;
                carry.stop();
                bedtime.begin(player);
            }
            case "bed_wait" -> {
                talk.closing = true;
                bedtime.pause(player);
            }
            case "pacifier" -> DiaperLogic.give(player, NannyShop.hero(MyMod.PACIFIER.get(), random));
            case "swaddle" -> {
                talk.closing = true;
                carry.begin(player);
            }
            case "carry_rock", "carry_long" -> {
                talk.closing = true;
                carry.answer(effect.equals("carry_long"));
            }
            case "carry_sleep" -> {
                talk.closing = true;
                carry.rockNow();
            }
            case "carry_down" -> {
                talk.closing = true;
                carry.down();
            }
            case "tights_on" -> {
                talk.closing = true;
                tights.putOn(player);
            }
            case "tights_wait" -> {
                talk.closing = true;
                tights.later();
            }
            case "tights_run" -> {
                talk.closing = true;
                tights.run(player);
            }
            case "diary_swap" -> { // старый отдал, новый получил
                if (com.iamababymod.diaper.Notebook.takeDiary(player)) {
                    com.iamababymod.diaper.Notebook.renew(player);
                    DiaperLogic.give(player, new ItemStack(MyMod.DIARY.get()));
                }
            }
            case "diary_lost" -> {
                if (!com.iamababymod.diaper.Notebook.hasDiary(player)) {
                    com.iamababymod.diaper.Notebook.renew(player);
                    DiaperLogic.give(player, new ItemStack(MyMod.DIARY.get()));
                }
            }
            case "diary_back" -> {
                if (com.iamababymod.diaper.Notebook.restore(player, 0) && !com.iamababymod.diaper.Notebook.hasDiary(player)) {
                    DiaperLogic.give(player, new ItemStack(MyMod.DIARY.get()));
                }
            }
            case "share" -> { // дальше решает экран у игрока, см. Share
                talk.closing = true;
                if (talk.shown != null) {
                    PacketDistributor.sendToPlayer(player, new com.iamababymod.diaper.Share.Ask(talk.shown));
                }
            }
            case "share_no" -> {
                talk.closing = true;
                memory(player).opened.put("n_share", day());
            }
            case "blush" -> PacketDistributor.sendToPlayer(player, new BlushPayload(true));
            case "blush_off" -> PacketDistributor.sendToPlayer(player, new BlushPayload(false));
            case "k_intro" -> {
                if (!Story.has(player, "seen:k_hello")) {
                    play(player, talk, NannyDialog.NODES.get("k_hello"));
                }
            }
            case "tights" -> DiaperLogic.give(player, NannyShop.hero(MyMod.TIGHTS.get(), random));
            case "cookie" -> DiaperLogic.give(player, new ItemStack(Items.COOKIE, 3));
            case "take" -> Errands.take(player, getStyle());
            case "bead" -> Errands.bead(player, getStyle());
            case "bracelet" -> Errands.bracelet(player);
            case "sister" -> inviteSister(player);
            case "home" -> {
                talk.closing = true;
                leaving = visitor ? 60 : 0;
                act(Action.WAVE, 50);
            }
            case "pat" -> soothe(player);
            case "smirk" -> feel(Mood.SMIRK, 100);
            default -> Story.set(player, effect.substring(1)); // +метка
        }
    }

    /** Слова вслух, мимо окна разговора: их видно в чате, пока идёт сцена. */
    void sayAloud(ServerPlayer player, Component text) {
        player.sendSystemMessage(Component.translatable("nanny.iamababymod.say", getDisplayName().copy().withStyle(ChatFormatting.LIGHT_PURPLE), text));
        playSound(MyMod.SOUND_LULLABY.get(), 0.3F, 1.2F + random.nextFloat() * 0.4F);
    }

    /** Для автотестов и показа: произнести узел дерева в открытом (или новом) разговоре. */
    public void askTights(ServerPlayer player) {
        tights.ask(player);
    }

    public boolean isScolding() {
        return scold.active();
    }

    public void stopScolding() {
        scold.release();
    }

    public void closeTalks() {
        talks.clear();
    }

    /** Бросить разговор на полуслове. */
    void breakOff() {
        talks.clear();
        talkTicks = 0;
    }

    public void playForTest(ServerPlayer player, String node) {
        if (!talks.containsKey(player.getUUID())) {
            openTalk(player);
        }
        Talk talk = talks.get(player.getUUID());
        talk.node = null;
        play(player, talk, NannyDialog.NODES.get(node));
        show(player, false);
    }

    /** Для автотестов: какой вопрос няня задала, или null, если вопросы кончились. */
    @Nullable
    public String askForTest(ServerPlayer player) {
        Talk talk = new Talk(player);
        if (!askQuestion(player, talk)) {
            return null;
        }
        Story.set(player, "q:" + talk.node.id());
        return talk.node.id();
    }

    /** Няня спрашивает сама. Ни один вопрос не повторяется, даже у другой няни. */
    private boolean askQuestion(ServerPlayer player, Talk talk) {
        List<NannyDialog.Node> fresh = isKeter() ? List.of() : NannyDialog.NODES.values().stream()
                .filter(n -> n.ask() && !Story.has(player, "q:" + n.id()) && open(player, n)).toList();
        if (fresh.isEmpty() || talk.asked >= patience()) {
            return false;
        }
        talk.asked++;
        talk.sinceAsk = 0;
        talk.books = false;
        talk.book = null;
        NannyDialog.Node question = fresh.get(random.nextInt(fresh.size()));
        sayRandom(player, "nanny_ask_lead");
        say(player, NannyDialog.text("dlg.iamababymod." + question.id() + ".1.1", this));
        talk.node = question;
        return true;
    }

    private void weather(ServerPlayer player) {
        sayRandom(player, level().isThundering() ? "nanny_weather_thunder"
                : level().isRaining() ? "nanny_weather_rain"
                : level().isDay() ? "nanny_weather_day" : "nanny_weather_night");
    }

    // Окно разговора

    private static Option option(String action) {
        return new Option(Component.translatable("nanny.iamababymod.button." + action), action, 0);
    }

    /** Что можно ответить прямо сейчас. */
    public List<Option> options(ServerPlayer player) {
        List<Option> out = new ArrayList<>();
        Talk talk = talks.get(player.getUUID());
        if (talk == null) {
            return out;
        }
        boolean gifts = player.getInventory().items.stream().anyMatch(s -> isGift(s) && (!isAngryAt(player) || s.is(ItemTags.SMALL_FLOWERS)));
        if (isAngryAt(player)) {
            out.add(option("sorry"));
        } else if (talk.node != null) {
            for (int i = 0; i < talk.node.answers().size(); i++) {
                if (talk.node.answers().get(i).when().stream().allMatch(c -> holds(player, c))) {
                    out.add(new Option(talk.node.answer(i, this), "answer", i + 1));
                }
            }
            if (talk.node.ask()) {
                out.add(option("skip"));
            }
            return out;
        } else if (talk.books) {
            for (int i = 0; i < NannyDialog.BOOKS.size(); i++) {
                out.add(new Option(NannyDialog.BOOKS.get(i).title(), "book", i));
            }
            out.add(option("back"));
            return out;
        } else if (talk.book != null) {
            out.add(option("next"));
            out.add(option("book_stop"));
            return out;
        } else {
            for (int i = 0; i < talk.topics.size(); i++) {
                out.add(new Option(talk.topics.get(i).question(this), "topic", i));
            }
            if (player.getInventory().items.stream().anyMatch(s -> s.is(MyMod.EMPTY_BABY_BOTTLE))) {
                out.add(option("refill"));
            }
            if (isFollowing(player)) {
                out.add(option("stay"));
            } else if (memory(player).level() != NannyMemory.Level.STRANGER) {
                out.add(option("follow"));
            }
            if (!isKeter() && memory(player).level() != NannyMemory.Level.STRANGER) {
                out.add(option("hide"));
            }
            if (Story.has(player, "album_given")) {
                out.add(option("album"));
            }
        }
        if (gifts) {
            out.add(option("gift"));
        }
        out.add(option(isFollowing(player) && !isAngryAt(player) ? "go" : "bye")); // уже идём вместе: прощаться незачем
        if (!isAngryAt(player)) { // эти две в окне — маленькие значки
            out.add(option("shop"));
            out.add(option("temper"));
        }
        return out;
    }

    private void show(ServerPlayer player, boolean fromNanny) {
        show(player, fromNanny, options(player));
    }

    private void show(ServerPlayer player, boolean fromNanny, List<Option> options) {
        Talk talk = talks.get(player.getUUID());
        if (talk != null) {
            PacketDistributor.sendToPlayer(player, new NannyDialogPayload(getId(), fromNanny, memory(player).level().ordinal() + (knowsSefira(player) ? 16 : 0), List.copyOf(talk.lines), options, getTraits()));
            talk.lines.clear();
        }
    }

    /** Нажатие кнопки в окне разговора. */
    public boolean onButton(ServerPlayer player, String action, int number) {
        Talk talk = talks.get(player.getUUID());
        if (talk == null) {
            return false;
        }
        attend(player);
        memory(player).lastMet = level().getGameTime();
        if (action.equals("bye") || action.equals("close") || action.equals("go")) {
            boolean angry = isAngryAt(player);
            endTalk(player);
            if (isFollowing(player)) {
                if (action.equals("go")) {
                    sayRandom(player, "nanny_go_on");
                }
            } else if (action.equals("bye") && !angry && bedtime.player() != player) {
                sayRandom(player, memory(player).level().ordinal() >= NannyMemory.Level.FRIEND.ordinal() ? "nanny_bye_friend" : "nanny_bye");
                act(Action.WAVE, 40);
            }
            return true;
        }
        if (isAngryAt(player) && !action.equals("gift") && !action.equals("give")) {
            feel(Mood.OFFENDED, 100);
            sayRandom(player, action.equals("sorry") ? "nanny_t_sorry_angry" : "nanny_offended");
            show(player, false);
            return action.equals("sorry");
        }
        switch (action) {
            case "ask" -> {
                if (!askQuestion(player, talk)) {
                    sayRandom(player, "nanny_else");
                }
            }
            case "topic" -> {
                if (number < 0 || number >= talk.topics.size() || talk.node != null) {
                    return false;
                }
                play(player, talk, talk.topics.get(number));
            }
            case "answer" -> {
                NannyDialog.Node node = talk.node;
                if (node == null || number < 1 || number > node.answers().size()) {
                    return false;
                }
                NannyDialog.Answer answer = node.answers().get(number - 1);
                if (!answer.when().stream().allMatch(c -> holds(player, c))) {
                    return false;
                }
                talk.node = null;
                if (node.ask()) {
                    say(player, NannyDialog.text("dlg.iamababymod." + node.id() + ".a" + number + ".r", this));
                    memory(player).answers.put(node.id(), number);
                    Story.set(player, "q:" + node.id());
                    feel(Mood.HAPPY, 60);
                    chatTrust(player, 1);
                    chooseTopics(player, talk);
                } else if (answer.to().equals("hub")) {
                    sayRandom(player, "nanny_t_ok");
                    chooseTopics(player, talk);
                } else {
                    play(player, talk, NannyDialog.NODES.get(answer.to()));
                    if (talk.closing) {
                        List<Component> words = List.copyOf(talk.lines);
                        endTalk(player);
                        words.forEach(line -> sayAloud(player, line));
                        return true;
                    }
                }
            }
            case "hide", "album" -> {
                if (action.equals("hide") ? isKeter() || memory(player).level() == NannyMemory.Level.STRANGER : !Story.has(player, "album_given")) {
                    return false;
                }
                endTalk(player);
                talkTicks = 0;
                if (action.equals("hide")) {
                    hide.begin(player);
                } else {
                    sayRandom(player, "nanny_album_open");
                    play.openAlbum(player);
                }
                return true;
            }
            case "book" -> {
                if (!talk.books || number < 0 || number >= NannyDialog.BOOKS.size()) {
                    return false;
                }
                talk.books = false;
                talk.book = NannyDialog.BOOKS.get(number);
                talk.page = 1;
                say(player, talk.book.page(1));
                act(Action.READ, 400);
            }
            case "next" -> {
                if (talk.book == null) {
                    return false;
                }
                if (++talk.page > talk.book.pages()) {
                    talk.book = null;
                    act(Action.NONE, 0);
                    feel(Mood.HAPPY, 80);
                    sayRandom(player, "nanny_t_ok");
                    chatTrust(player, 1);
                } else {
                    say(player, talk.book.page(talk.page));
                    act(Action.READ, 400);
                }
            }
            case "pat" -> {
                if (!memory(player).level().atLeast(NannyMemory.Level.PAL)) {
                    return false;
                }
                pat(player);
            }
            case "temper" -> {
                setTraits(number & 127, number >> 7 & 127, number >> 14 & 127, number >> 21 & 127);
                int top = 0;
                for (int i = 1; i < traits.length; i++) {
                    top = traits[i] > traits[top] ? i : top;
                }
                feel(Mood.SURPRISED, 40);
                sayRandom(player, "nanny_temper_" + TRAITS[top]);
            }
            case "skip", "back", "book_stop" -> {
                talk.node = null;
                talk.books = false;
                talk.book = null;
                if (getAction() == Action.READ) {
                    act(Action.NONE, 0);
                }
                sayRandom(player, "nanny_t_ok");
            }
            case "shop" -> {
                talk.node = null;
                talk.books = false;
                talk.book = null;
                sayRandom(player, "nanny_shop");
                talk.lines.clear();
                shop.open(player);
                return true;
            }
            case "gift" -> {
                List<Option> gifts = new ArrayList<>();
                Set<Item> seen = new HashSet<>();
                for (int i = 0; i < player.getInventory().items.size() && gifts.size() < 6; i++) {
                    ItemStack stack = player.getInventory().items.get(i);
                    if (isGift(stack) && (!isAngryAt(player) || stack.is(ItemTags.SMALL_FLOWERS)) && seen.add(stack.getItem())) {
                        gifts.add(new Option(stack.getHoverName(), "give", i));
                    }
                }
                sayRandom(player, "nanny_t_gift");
                gifts.add(option("back"));
                show(player, false, gifts);
                return true;
            }
            case "give" -> {
                if (number < 0 || number >= player.getInventory().items.size() || !isGift(player.getInventory().items.get(number))) {
                    return false;
                }
                ItemStack given = player.getInventory().items.get(number);
                if (given.is(ItemTags.SMALL_FLOWERS)) { // за цветок идёт гулять, значит, и разговор окончен
                    endTalk(player);
                    receive(player, given);
                    return true;
                }
                if (!receive(player, given)) {
                    return false;
                }
            }
            case "refill" -> {
                ItemStack empty = player.getInventory().items.stream().filter(s -> s.is(MyMod.EMPTY_BABY_BOTTLE)).findFirst().orElse(ItemStack.EMPTY);
                if (empty.isEmpty()) {
                    sayRandom(player, "nanny_t_milk");
                } else {
                    receive(player, empty);
                }
            }
            case "follow" -> {
                if (memory(player).level() == NannyMemory.Level.STRANGER) {
                    sayRandom(player, "nanny_t_follow_no");
                } else {
                    follow(player);
                    endTalk(player); // уже идём: прощаться незачем
                    feel(Mood.HAPPY, 80);
                    sayRandom(player, "nanny_t_follow");
                    return true;
                }
            }
            case "stay" -> {
                friendId = null;
                endTalk(player);
                sayRandom(player, "nanny_t_stay");
                return true;
            }
            case "sorry" -> sayRandom(player, "nanny_t_sorry");
            default -> {
                return false;
            }
        }
        show(player, false);
        return true;
    }

    /** Игрок написал своими словами в окне. */
    public boolean onText(ServerPlayer player, String text) {
        Talk talk = talks.get(player.getUUID());
        if (talk == null) {
            return false;
        }
        Set<String> said = NannyDialog.stems(text);
        NannyDialog.Node like = null;
        double likeness = 0;
        for (NannyDialog.Node n : NannyDialog.NODES.values()) {
            double score = n.topic() && n.when().contains("keter") == isKeter() ? NannyDialog.likeness(n, said) : 0;
            if (score > likeness || score == likeness && score > 0 && !open(player, like) && open(player, n)) {
                like = n;
                likeness = score;
            }
        }
        String topic = NannyChat.topicOf(text);
        if (isAngryAt(player)) {
            return onButton(player, topic.equals("bye") ? topic : "sorry", 0);
        }
        if (likeness >= 0.66 && playIfOpen(player, talk, like)) {
            return true;
        }
        if (List.of("how", "joke", "tip", "about").contains(topic)) {
            List<NannyDialog.Node> all = NannyDialog.NODES.values().stream()
                    .filter(n -> n.topic() && open(player, n) && (topic.equals("about") ? n.id().startsWith("a_") || n.id().equals("k_free") : n.id().equals(topic) || topic.equals("tip") && n.id().equals("k_advice"))).toList();
            List<NannyDialog.Node> fresh = all.stream().filter(n -> !talk.used.contains(n.id())).toList();
            if (!all.isEmpty()) {
                List<NannyDialog.Node> from = fresh.isEmpty() ? all : fresh;
                return playIfOpen(player, talk, from.get(random.nextInt(from.size())));
            }
        }
        if (List.of("shop", "stay", "follow", "refill", "ask", "sorry", "bye").contains(topic)
                || topic.equals("pat") && memory(player).level().atLeast(NannyMemory.Level.PAL)) {
            talk.node = null;
            talk.books = false;
            talk.book = null;
            return onButton(player, topic, 0);
        }
        if (topic.equals("unknown") && likeness >= 0.5 && playIfOpen(player, talk, like)) {
            return true;
        }
        attend(player);
        switch (topic) {
            case "name" -> sayRandom(player, "nanny_t_name", shortName());
            case "friend" -> sayRandom(player, memory(player).level().ordinal() >= NannyMemory.Level.FRIEND.ordinal() ? "nanny_t_friend" : "nanny_t_friend_soon");
            case "weather" -> weather(player);
            case "love" -> {
                feel(Mood.HAPPY, 100);
                particles(ParticleTypes.HEART, 3);
                sayRandom(player, "nanny_t_love");
                chatTrust(player, 1);
            }
            case "rude" -> {
                feel(Mood.OFFENDED, 100);
                sayRandom(player, "nanny_t_rude");
                addTrust(player, -1);
            }
            case "hello", "thanks" -> {
                feel(Mood.HAPPY, 60);
                sayRandom(player, "nanny_t_" + topic);
            }
            case "unknown", "about", "how", "joke", "tip" -> { // честно: не поняла. Открытый вопрос остаётся открытым
                feel(Mood.SURPRISED, 50);
                sayRandom(player, isKeter() ? "keter_unknown" : "nanny_t_unknown");
            }
            default -> sayRandom(player, "nanny_t_" + topic); // age, monster, sleep, items, food, village, pat, ok
        }
        show(player, false);
        return true;
    }

    /** Игрок спросил о теме своими словами. Для чужих ушей не всё, и няня говорит об этом прямо. */
    private boolean playIfOpen(ServerPlayer player, Talk talk, NannyDialog.Node node) {
        attend(player);
        if (open(player, node)) {
            play(player, talk, node);
        } else if (node.when().stream().anyMatch(c -> List.of("acq", "pal", "friend", "close", "best", "family").contains(c) && !holds(player, c))) {
            talk.node = null;
            sayRandom(player, "nanny_t_secret");
        } else {
            return false;
        }
        show(player, false);
        return true;
    }

    /** Игрок что-то сказал рядом в обычном чате: открывается окно с ответом. */
    void hear(ServerPlayer player, String text) {
        if (guard.active()) {
            return;
        }
        NannyMemory m = memory(player);
        m.known = true;
        m.lastMet = level().getGameTime();
        Milestones.award(player, "nanny", "done");
        openTalk(player);
        onText(player, text);
    }

    void endTalk(Player player) {
        if (talks.remove(player.getUUID()) != null && player instanceof ServerPlayer serverPlayer && !player.isRemoved()) {
            PacketDistributor.sendToPlayer(serverPlayer, new NannyDialogPayload(getId(), false, 0, List.of(), List.of(), List.of()));
        }
        talkTicks = 0;
        if (isKeter() && player instanceof ServerPlayer serverPlayer && !player.isRemoved()) {
            PacketDistributor.sendToPlayer(serverPlayer, new BlushPayload(false));
        }
    }

    private void attend(Player player) {
        talkingTo = player;
        talkTicks = 200;
    }

    /** У малыша рядом вылез зубик. */
    public void praiseTooth(ServerPlayer player, boolean last) {
        sayRandom(player, isKeter() ? "keter_tooth" : last ? "nanny_tooth_last" : "nanny_tooth");
        feel(Mood.HAPPY, 80);
        particles(net.minecraft.core.particles.ParticleTypes.HEART, 3);
    }

    void sayRandom(ServerPlayer player, String key, Object... args) {
        int last = lastPhrase.getOrDefault(key, 0);
        int number = Phrases.numberExcept(key, last, random);
        lastPhrase.put(key, number);
        say(player, Phrases.get(key, number, args));
    }

    void say(ServerPlayer player, Component text) {
        Talk talk = talks.get(player.getUUID());
        if (talk != null && !talk.reopen) {
            talk.lines.add(text);
        } else {
            player.sendSystemMessage(Component.translatable("nanny.iamababymod.say",
                    getDisplayName().copy().withStyle(ChatFormatting.LIGHT_PURPLE), text));
        }
        playSound(MyMod.SOUND_LULLABY.get(), 0.3F, 1.2F + random.nextFloat() * 0.4F);
        if (!guard.active() && getAction() != Action.PAT && getAction() != Action.TIGHTS && !stroll.pushing() && !hide.active() && !pillow.active() && !play.active() && !(bedside.sitting || getAction() == Action.READ)) {
            act(Action.TALK, 50);
        }
    }

    /** Важная новость: в окно разговора, а если оно закрыто — в чат. */
    private void tell(ServerPlayer player, Component text) {
        Talk talk = talks.get(player.getUUID());
        if (talk != null) {
            talk.lines.add(text);
        } else {
            player.sendSystemMessage(text);
        }
    }

    private void particles(ParticleOptions type, int count) {
        if (level() instanceof ServerLevel server) {
            server.sendParticles(type, getX(), getY() + 1.6, getZ(), count, 0.4, 0.4, 0.4, 0.02);
        }
    }

    // Цели ИИ

    /** Разговор и бой: пока няня занята, ни одна другая цель не двигает её и не крутит голову. */
    private class BusyGoal extends Goal {
        BusyGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return guard.active() || talkTicks > 0 || bedtime.leading() || tights.chasing() || scold.active() || stroll.active() || carry.active() || hide.active() || pillow.active() || play.active() || onStage;
        }

        @Override
        public void start() {
            getNavigation().stop();
        }
    }

    /** Подходит к кровати засыпающего и садится на край. У кроватки с бортиками стоит рядом и покачивает. */
    private class BedsideGoal extends Goal {
        @Nullable
        private Player sleeper;
        private long until;
        private boolean sitting;
        private boolean reading;
        private int ticks;
        private Vec3 seat = Vec3.ZERO;
        @Nullable
        private Vec3 stand;
        /** Стоит у бортика кроватки или у подушки, если на краю уже сидит сестра. */
        private boolean upright;

        BedsideGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return sleeper != null && level().getGameTime() < until && sleeper.isSleeping() && talkTicks == 0 && !guard.active();
        }

        @Override
        public void start() {
            ticks = 0;
            sitting = false;
            choosePlace();
        }

        private void choosePlace() {
            BlockPos head = sleeper.getSleepingPos().orElse(sleeper.blockPosition());
            BlockState bed = level().getBlockState(head);
            List<NannyEntity> sisters = level().getEntitiesOfClass(NannyEntity.class, getBoundingBox().inflate(16),
                    n -> n != NannyEntity.this && n.bedside.sleeper == sleeper && n.bedside.stand != null);
            upright = bed.getBlock() instanceof com.iamababymod.block.CribBlock || !sisters.isEmpty();
            net.minecraft.core.Direction along = bed.hasProperty(net.minecraft.world.level.block.BedBlock.FACING)
                    ? bed.getValue(net.minecraft.world.level.block.BedBlock.FACING) : net.minecraft.core.Direction.NORTH;
            BlockPos foot = bed.getBlock() instanceof net.minecraft.world.level.block.BedBlock ? head.relative(along.getOpposite()) : head;
            stand = null;
            for (net.minecraft.core.Direction side : new net.minecraft.core.Direction[] {along.getClockWise(), along.getCounterClockWise()}) {
                BlockPos floor = (sisters.isEmpty() ? foot : head).relative(side);
                if (sisters.stream().anyMatch(n -> n.bedside.stand.distanceToSqr(floor.getBottomCenter()) < 1.5)) {
                    continue; // с этой стороны уже сестра
                }
                if (level().noCollision(NannyEntity.this, getType().getDimensions().makeBoundingBox(floor.getBottomCenter()))
                        && (stand == null || distanceToSqr(floor.getBottomCenter()) < distanceToSqr(stand))) {
                    stand = floor.getBottomCenter();
                    seat = foot.getBottomCenter().add(side.getStepX() * 0.32, 0, side.getStepZ() * 0.32);
                    face = side.toYRot();
                }
            }
        }

        private float face;

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (stand == null) { // к кровати не подойти: поёт издалека
                getNavigation().stop();
                look();
                return;
            }
            if (!sitting) {
                getLookControl().setLookAt(sleeper, 30, 30);
                if (distanceToSqr(stand) < 1.2 || ticks > 120) {
                    getNavigation().stop();
                    sitting = true;
                    setNoGravity(true);
                } else if (ticks % 10 == 1) {
                    getNavigation().moveTo(stand.x, stand.y, stand.z, 0.65);
                }
                return;
            }
            Vec3 to = upright ? stand : seat;
            setDeltaMovement(Vec3.ZERO);
            setPos(position().distanceToSqr(to) < 0.01 ? to : position().lerp(to, 0.35));
            float yaw = upright ? net.minecraft.util.Mth.wrapDegrees(face + 180) : face;
            setYRot(yaw);
            yBodyRot = yaw;
            look();
        }

        private void look() {
            getLookControl().setLookAt(sleeper, 20, 30);
            act(reading ? Action.READ : upright || stand == null ? Action.SING : Action.SIT, 10);
            if (!reading && ticks % 25 == 0) {
                particles(ParticleTypes.NOTE, 1);
            }
        }

        @Override
        public void stop() {
            if (sitting) {
                setNoGravity(false);
                setPos(stand);
            }
            sitting = false;
            reading = false;
            sleeper = null;
            stand = null;
        }
    }

    /** Последняя показанная поза: только для клиента (NannyModel сглаживает переходы). */
    public final float[] clientPose = new float[12];
    public float clientPoseAge = Float.NaN;

    /** Что в руке, видно только на клиенте и пока идёт занятие. Книжку рисует client/NannyBookLayer. */
    @Override
    public ItemStack getMainHandItem() {
        if (level().isClientSide && getAction() == Action.BONK) {
            return new ItemStack(MyMod.PILLOW.get());
        }
        if (level().isClientSide && getAction() == Action.TIGHTS) {
            return NannyTights.pair(this);
        }
        if (level().isClientSide && getAction() == Action.RATTLE) {
            return NannyTights.rattle(this);
        }
        if (level().isClientSide && getAction() == Action.PHONE) {
            return new ItemStack(MyMod.PHONE.get());
        }
        return level().isClientSide && (getAction() == Action.READ || getAction() == Action.LEAF) ? ItemStack.EMPTY : super.getMainHandItem();
    }

    /** Для клиента: сидит ли няня (читать можно и сидя, и стоя). */
    public boolean isSitting() {
        return getAction() == Action.SIT || getAction() == Action.READ && isNoGravity();
    }

    /** Ходит за игроком, пока он не попросит подождать. */
    private class FollowFriendGoal extends Goal {
        private int recalc;

        FollowFriendGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Nullable
        private Player friend() {
            boolean escorting = escort != null && level().getGameTime() < escortUntil;
            if (friendId == null && !escorting) {
                return null;
            }
            Player player = level().getPlayerByUUID(escorting ? escort : friendId);
            return player != null && player.isAlive() && !player.isSpectator() ? player : null;
        }

        @Override
        public boolean canUse() {
            Player player = friend();
            return player != null && distanceToSqr(player) > 16;
        }

        @Override
        public boolean canContinueToUse() {
            Player player = friend();
            return player != null && distanceToSqr(player) > 6;
        }

        @Override
        public void start() {
            recalc = 0;
        }

        @Override
        public void tick() {
            Player player = friend();
            if (player == null) {
                return;
            }
            getLookControl().setLookAt(player, 30, 30);
            if (--recalc > 0) {
                return;
            }
            recalc = adjustedTickDelay(6);
            if (distanceToSqr(player) > 24 * 24) {
                teleportNear(player);
            } else {
                getNavigation().moveTo(player, distanceToSqr(player) > 100 ? 0.95 : 0.72);
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }

    private static final int HOME_RADIUS = 32;

    /** Вечером, в дождь или уйдя слишком далеко, няня возвращается домой. */
    private class GoHomeGoal extends Goal {
        private int ticks;
        private long restUntil;

        GoHomeGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private double distance() {
            return home == null ? 0 : distanceToSqr(home.getBottomCenter());
        }

        @Override
        public boolean canUse() {
            return talkTicks == 0 && getAction() != Action.SING && friendId == null && level().getGameTime() >= restUntil
                    && distance() > (isHomeTime() ? 9 : HOME_RADIUS * HOME_RADIUS);
        }

        @Override
        public boolean canContinueToUse() {
            return talkTicks == 0 && getAction() != Action.SING && friendId == null && distance() > 4 && ticks < 600;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (ticks++ % 20 == 0) {
                getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 0.6);
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
            if (ticks >= 600) { // дорогу перегородили: отдохнуть и попробовать позже
                restUntil = level().getGameTime() + DiaperLogic.MINUTE;
            }
        }
    }

    /** Днём поливает грядки и подкармливает животных. */
    private class ChoreGoal extends Goal {
        private static final int WORK_TICKS = 40;
        @Nullable
        private BlockPos crop;
        @Nullable
        private Animal animal;
        private int ticks;
        private int work;

        ChoreGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!Config.NANNY_CHORES.get() || talkTicks > 0 || friendId != null || isHomeTime() || random.nextInt(reducedTickDelay(300)) != 0) {
                return false;
            }
            return find();
        }

        private boolean find() {
            crop = null;
            animal = null;
            List<BlockPos> crops = new ArrayList<>();
            if (level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
                for (BlockPos pos : BlockPos.betweenClosed(blockPosition().offset(-8, -2, -8), blockPosition().offset(8, 2, 8))) {
                    if (needsWater(pos)) {
                        crops.add(pos.immutable());
                    }
                }
            }
            List<Animal> animals = level().getEntitiesOfClass(Animal.class, getBoundingBox().inflate(10, 3, 10), a -> a.isAlive() && hasLineOfSight(a));
            if (!crops.isEmpty() && (animals.isEmpty() || random.nextBoolean())) {
                crop = crops.get(random.nextInt(crops.size()));
            } else if (!animals.isEmpty()) {
                animal = animals.get(random.nextInt(animals.size()));
            }
            return crop != null || animal != null;
        }

        private boolean needsWater(BlockPos pos) {
            BlockState state = level().getBlockState(pos);
            return state.getBlock() instanceof CropBlock block && !block.isMaxAge(state);
        }

        private Vec3 target() {
            return crop != null ? crop.getBottomCenter() : animal.position();
        }

        @Override
        public void start() {
            ticks = 0;
            work = 0;
            setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(crop != null ? Items.WATER_BUCKET : Items.WHEAT));
        }

        @Override
        public boolean canContinueToUse() {
            return talkTicks == 0 && ticks < 300 && work < WORK_TICKS && (crop != null ? needsWater(crop) : animal != null && animal.isAlive());
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            Vec3 to = target();
            getLookControl().setLookAt(to.x, to.y + 0.3, to.z);
            if (distanceToSqr(to) > 5) {
                if (ticks % 10 == 1) {
                    getNavigation().moveTo(to.x, to.y, to.z, 0.5);
                }
                return;
            }
            getNavigation().stop();
            act(Action.WORK, 10);
            if (level() instanceof ServerLevel server && work % 5 == 0) {
                server.sendParticles(crop != null ? ParticleTypes.SPLASH : ParticleTypes.HAPPY_VILLAGER, to.x, to.y + 0.6, to.z, 4, 0.25, 0.15, 0.25, 0.02);
            }
            if (++work == WORK_TICKS) {
                finish();
            }
        }

        private void finish() {
            if (crop != null) {
                BlockState state = level().getBlockState(crop);
                CropBlock block = (CropBlock) state.getBlock();
                level().setBlock(crop, block.getStateForAge(block.getAge(state) + 1), Block.UPDATE_CLIENTS);
                playSound(SoundEvents.BUCKET_EMPTY, 0.4F, 1.4F);
            } else {
                animal.heal(2);
                if (level() instanceof ServerLevel server) {
                    server.sendParticles(ParticleTypes.HEART, animal.getX(), animal.getY() + 1, animal.getZ(), 3, 0.3, 0.2, 0.3, 0.02);
                }
                playSound(SoundEvents.GENERIC_EAT, 0.4F, 1.3F);
            }
            feel(Mood.HAPPY, 60);
        }

        @Override
        public void stop() {
            setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            getNavigation().stop();
        }
    }

    /** Для автотестов: лавка со скидкой этого игрока, без открытия окна. */
    public net.minecraft.world.item.trading.Merchant shopFor(Player player) {
        shop.prepare(player);
        return shop;
    }

    /** Для автотестов: сразу взяться за дело, если оно есть. */
    public boolean doChoreNow() {
        ChoreGoal goal = new ChoreGoal();
        if (!goal.find()) {
            return false;
        }
        goal.finish();
        return true;
    }

    @Override
    public void remove(RemovalReason reason) {
        shop.close();
        for (Talk talk : List.copyOf(talks.values())) {
            endTalk(talk.player);
        }
        super.remove(reason);
    }

    boolean teleportNear(Player player) {
        BlockPos center = player.blockPosition();
        for (int i = 0; i < 16; i++) {
            BlockPos pos = center.offset(random.nextIntBetweenInclusive(-3, 3), random.nextIntBetweenInclusive(-1, 1), random.nextIntBetweenInclusive(-3, 3));
            if (level().getBlockState(pos.below()).isFaceSturdy(level(), pos.below(), net.minecraft.core.Direction.UP)
                    && level().getFluidState(pos).isEmpty()
                    && level().noCollision(this, getType().getDimensions().makeBoundingBox(pos.getBottomCenter()))) {
                moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, getYRot(), getXRot());
                getNavigation().stop();
                return true;
            }
        }
        return false;
    }

    /** Замечает игрока и бежит поздороваться раз в игровой день. Незнакомца зовёт издалека, а убегающего догоняет не дольше десяти секунд. */
    private class NoticePlayerGoal extends Goal {
        private static final int BEG = 80, HUFF = 120, STOP = 200, WAY_TOO_LONG = 500;
        @Nullable
        private ServerPlayer target;
        private int ticks;
        /** Сколько тиков игрок удирает. */
        private int chase;
        private Vec3 before = Vec3.ZERO;

        NoticePlayerGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean suits(Player player) {
            if (!player.isAlive() || player.isSpectator() || player.isSleeping()) {
                return false;
            }
            NannyMemory m = memories.get(player.getUUID());
            return m == null || !isAngry(m) && m.lastGreetDay != day() && level().getGameTime() >= m.chaseAgain;
        }

        @Override
        public boolean canUse() {
            if (talkTicks > 0 || !hasCustomName() || random.nextInt(reducedTickDelay(20)) != 0) {
                return false;
            }
            target = level().getNearestPlayer(getX(), getY(), getZ(), 12, e -> e instanceof ServerPlayer p && suits(p) && hasLineOfSight(p))
                    instanceof ServerPlayer player ? player : null;
            return target != null;
        }

        @Override
        public void start() {
            ticks = chase = 0;
            before = target.position();
        }

        @Override
        public boolean canContinueToUse() {
            return target != null && suits(target) && distanceToSqr(target) < 40 * 40;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (target == null) {
                return;
            }
            NannyMemory m = memory(target);
            boolean again = m.snubs > 0 || m.known;
            getLookControl().setLookAt(target, 30, 30);
            if (ticks++ == 0 && !m.known && !isKeter()) {
                feel(Mood.HAPPY, 100);
                sayRandom(target, m.snubs > 0 ? "nanny_shout_again" : "nanny_shout");
                act(Action.WAVE, 40);
                playSound(MyMod.SOUND_TEDDY.get(), 0.7F, 1.5F);
            }
            if (distanceToSqr(target) <= 9) {
                m.snubs = 0;
                startTalk(target, false);
                target = null; // продолжение цели проверяется не каждый тик, второй раз здороваться не нужно
                return;
            }
            if (ticks % 10 == 1) {
                boolean running = target.position().distanceToSqr(before) > 1; // стоящий за забором не убегает
                getNavigation().moveTo(target, running ? 0.6 : 0.85); // от бегущего чуть отстаёт: сбежать можно
                if (running) {
                    chase += 10;
                    if (chase == BEG) {
                        sayRandom(target, again ? "nanny_chase_again" : "nanny_chase");
                    } else if (chase == HUFF) {
                        sayRandom(target, "nanny_huff");
                        feel(Mood.OFFENDED, 100);
                    }
                }
                before = target.position();
            }
            if (chase >= STOP || ticks > WAY_TOO_LONG) {
                if (chase >= STOP) {
                    Story.set(target, "ran");
                    m.snubs++;
                }
                if (m.known || m.snubs > 2) {
                    m.lastGreetDay = day();
                } else {
                    m.chaseAgain = level().getGameTime() + DiaperLogic.MINUTE;
                }
                target = null;
            }
        }

        @Override
        public void stop() {
            target = null;
            getNavigation().stop();
        }
    }
}
