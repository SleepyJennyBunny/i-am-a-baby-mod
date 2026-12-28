package com.iamababymod.entity;

import com.iamababymod.MyMod;
import com.iamababymod.block.RockerBlock;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.Milestones;
import com.iamababymod.diaper.Phrases;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.Nullable;

/** Коляска. Сама не едет: её катит няня (NannyStroll) или друг. Седок раскрывает капюшон и поворачивает люльку. */
public class StrollerEntity extends Entity {
    /** Просто едем, няня поёт (идёт мини-игра), седок уснул. */
    public enum State { RIDE, LULLABY, DOZE }

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(StrollerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> HOOD = SynchedEntityData.defineId(StrollerEntity.class, EntityDataSerializers.BOOLEAN);
    /** Люлька развёрнута лицом к тому, кто катит. */
    private static final EntityDataAccessor<Boolean> FLIPPED = SynchedEntityData.defineId(StrollerEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> STATE = SynchedEntityData.defineId(StrollerEntity.class, EntityDataSerializers.BYTE);
    /** Насколько за коляской идёт тот, кто катит, и где в люльке сидят (в блоках от середины). */
    public static final double GAP = 1.95, SEAT = 0.3;
    private static final int DOZE = 1200, NAP = 200;

    @Nullable
    private UUID pusher;
    private long drivenAt = -1;
    private int dozed, rideTicks;
    /** Во сне ждёт Страна снов: через сколько тиков после засыпания. */
    private int dreamAt;
    /** Няня уже объяснила этому седоку, почему пока не катает. */
    boolean refused;

    // Только клиент: плавность
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ, lerpYaw;
    public float hood, hoodOld, flip, flipOld, wheel, wheelOld, rock, rockOld;
    private float faceBefore = Float.NaN;

    public StrollerEntity(EntityType<? extends StrollerEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0).define(HOOD, false).define(FLIPPED, false).define(STATE, (byte) 0);
    }

    public RockerBlock.Kind kind() {
        return RockerBlock.Kind.values()[Math.floorMod(entityData.get(KIND), RockerBlock.Kind.values().length)];
    }

    public void setKind(RockerBlock.Kind kind) {
        entityData.set(KIND, kind.ordinal());
    }

    public boolean hoodUp() {
        return entityData.get(HOOD);
    }

    public void setHood(boolean up) {
        if (up != hoodUp()) {
            entityData.set(HOOD, up);
            playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.8F, up ? 1.3F : 1);
        }
    }

    public boolean flipped() {
        return entityData.get(FLIPPED);
    }

    public void setFlipped(boolean on) {
        entityData.set(FLIPPED, on);
    }

    public State state() {
        return State.values()[entityData.get(STATE)];
    }

    void setState(State state) {
        entityData.set(STATE, (byte) state.ordinal());
        dozed = dreamAt = 0;
    }

    @Nullable
    public ServerPlayer rider() {
        return getFirstPassenger() instanceof ServerPlayer player ? player : null;
    }

    public boolean hasPusher() {
        return pusher != null;
    }

    /** Место того, кто катит: у ручки. */
    public Vec3 handle() {
        return position().subtract(Vec3.directionFromRotation(0, getYRot()).scale(GAP));
    }

    /** Идёт ли здесь дождь или снег. */
    public static boolean wetWeather(Level level, BlockPos pos) {
        return level.isRaining() && level.canSeeSky(pos) && level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, pos).getY() <= pos.getY()
                && level.getBiome(pos).value().getPrecipitationAt(pos) != Biome.Precipitation.NONE;
    }

    // ---- Движение ----

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            clientTick();
            return;
        }
        if (pusher != null) {
            pushed();
        }
        if (drivenAt != level().getGameTime()) {
            drive(Vec3.ZERO);
        }
        ServerPlayer rider = rider();
        if (rider == null) {
            rideTicks = 0;
            refused = false;
            if (state() != State.RIDE) {
                setState(State.RIDE);
            }
            return;
        }
        if (++rideTicks % 20 == 0 && !hoodUp() && wetWeather(level(), blockPosition().above())) {
            setHood(true); // первая капля, и капюшон уже наверху
            DiaperLogic.say(rider, Phrases.random("stroller_rain", rider.getRandom()));
        }
        if (state() == State.DOZE) {
            doze(rider, ++dozed);
        }
    }

    /** Сон в коляске лечит и засчитывается как отдых. */
    public void doze(ServerPlayer rider, int ticks) {
        if (dreamAt > 0 && ticks >= dreamAt) {
            setState(State.RIDE);
            com.iamababymod.diaper.DreamLand.enter(rider);
            return;
        }
        if (ticks % NAP == 0) {
            rider.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 110, com.iamababymod.diaper.SwaddleLogic.wrapped(rider) ? 1 : 0, true, false, true));
            rider.serverLevel().sendParticles(ParticleTypes.NOTE, getX(), getY() + 2, getZ(), 1, 0.3, 0.1, 0.3, 1);
        }
        if (ticks >= DOZE) {
            wake(rider);
        }
    }

    public void wake(ServerPlayer rider) {
        if (state() != State.DOZE) {
            return;
        }
        boolean rested = dozed >= NAP;
        setState(State.RIDE);
        if (rested) {
            rider.resetStat(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.TIME_SINCE_REST));
            rider.removeEffect(MyMod.DROWSY);
        }
        DiaperLogic.say(rider, Phrases.random("stroller_wake", rider.getRandom()));
    }

    /** Проехать на столько блоков; на ступеньку в блок заезжает сама. */
    public void drive(Vec3 by) {
        drivenAt = level().getGameTime();
        double fall = onGround() ? -0.08 : isInWater() ? -0.05 : Math.max(-1.5, getDeltaMovement().y - 0.08);
        setDeltaMovement(0, fall, 0);
        move(MoverType.SELF, by.add(0, fall, 0));
        if (onGround()) {
            setDeltaMovement(Vec3.ZERO);
        }
    }

    /** Повернуть к нужному направлению, но не резче turn градусов за тик. */
    public void steer(float yaw, float turn) {
        setYRot(Mth.approachDegrees(getYRot(), yaw, turn));
    }

    private void pushed() {
        Player friend = level().getPlayerByUUID(pusher);
        if (friend == null || !friend.isAlive() || friend.isPassenger() || friend.isSpectator() || friend.distanceToSqr(this) > 25) {
            pusher = null;
            return;
        }
        steer(friend.getYRot(), 9);
        Vec3 want = friend.position().add(Vec3.directionFromRotation(0, getYRot()).scale(GAP)).subtract(position()).multiply(1, 0, 1);
        drive(want.length() < 0.04 ? Vec3.ZERO : want.length() > 0.45 ? want.normalize().scale(0.45) : want);
        if (rideTicks == 100 && friend instanceof ServerPlayer kind && rider() != null) {
            Milestones.award(rider(), "stroll", "done");
            ridden(rider());
            Story.set(kind, "pushed_friend");
        }
    }

    /** Прокатился: засчитать вид коляски. */
    void ridden(ServerPlayer rider) {
        Milestones.award(rider, "stroll", "done");
        Milestones.award(rider, "strollers", kind().key());
    }

    @Override
    public float maxUpStep() {
        return 1.05F;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYaw = yaw;
        lerpSteps = 4;
    }

    private void clientTick() {
        double x = getX(), z = getZ();
        if (lerpSteps > 0) {
            float part = 1F / lerpSteps--;
            setPos(Mth.lerp(part, getX(), lerpX), Mth.lerp(part, getY(), lerpY), Mth.lerp(part, getZ(), lerpZ));
            setYRot(getYRot() + part * Mth.wrapDegrees((float) lerpYaw - getYRot()));
        }
        Vec3 front = Vec3.directionFromRotation(0, getYRot());
        wheelOld = wheel;
        wheel += (float) ((getX() - x) * front.x + (getZ() - z) * front.z);
        hoodOld = hood;
        hood = Mth.approach(hood, hoodUp() ? 1 : 0, 0.07F);
        flipOld = flip;
        flip = Mth.approach(flip, flipped() ? 1 : 0, 0.06F);
        rockOld = rock;
        float swing = state() == State.LULLABY ? 1 : 0;
        rock += (swing - rock) * 0.08F;
    }

    /** Покачивание вперёд-назад, пока няня поёт; считается одинаково и для коляски, и для рук няни. */
    public static float sway(float time) {
        return Mth.sin(time * 0.11F) * 0.13F;
    }

    private float swayNow() {
        return level().isClientSide ? sway(level().getGameTime() % 24000) * rock : 0;
    }

    // ---- Седок ----

    /** Куда смотрит люлька: вперёд или на того, кто катит. */
    public float face() {
        float turn = level().isClientSide ? flip * flip * (3 - 2 * flip) : flipped() ? 1 : 0;
        return getYRot() + 180 * turn;
    }

    @Override
    protected void positionRider(Entity rider, MoveFunction move) {
        if (!hasPassenger(rider)) {
            return;
        }
        Vec3 at = position().subtract(Vec3.directionFromRotation(0, face()).scale(SEAT)).add(Vec3.directionFromRotation(0, getYRot()).scale(swayNow()));
        boolean lies = rider instanceof Player who && com.iamababymod.diaper.SwaddleLogic.wrapped(who); // в пелёнке только лёжа
        move.accept(rider, at.x, at.y + (lies ? 1.12 - rider.getEyeHeight() : 0.02), at.z);
        if (level().isClientSide) { // коляска повернула, и седок вместе с ней
            float face = face(), by = Float.isNaN(faceBefore) ? 0 : Mth.wrapDegrees(face - faceBefore);
            faceBefore = face;
            rider.setYRot(rider.getYRot() + by);
            rider.setYHeadRot(rider.getYHeadRot() + by);
        }
        turn(rider);
    }

    @Override
    protected void addPassenger(Entity rider) {
        super.addPassenger(rider);
        faceBefore = Float.NaN;
        rider.setYRot(face());
        rider.setYHeadRot(face());
        if (rider instanceof Player who && com.iamababymod.diaper.SwaddleLogic.wrapped(who)) {
            rider.setXRot(-35);
        }
    }

    @Override
    public void onPassengerTurned(Entity rider) {
        turn(rider);
    }

    private void turn(Entity rider) {
        rider.setYBodyRot(face());
        float off = Mth.wrapDegrees(rider.getYRot() - face()), kept = Mth.clamp(off, -100, 100);
        rider.yRotO += kept - off;
        rider.setYRot(rider.getYRot() + kept - off);
        rider.setYHeadRot(rider.getYRot());
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity rider) {
        for (int side : new int[] {90, -90, 0, 45, -45}) {
            BlockPos to = BlockPos.containing(position().add(Vec3.directionFromRotation(0, getYRot() + side).scale(1.2)));
            for (int dy : new int[] {0, 1, -1}) {
                Vec3 spot = net.minecraft.world.entity.vehicle.DismountHelper.findSafeDismountLocation(rider.getType(), level(), to.above(dy), false);
                if (spot != null) {
                    return spot;
                }
            }
        }
        return position().add(0, 0.5, 0);
    }

    // ---- Руки ----

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hasPassenger(player)) {
            return InteractionResult.PASS;
        }
        if (stack.getItem() instanceof DyeItem dye) {
            RockerBlock.Kind next = RockerBlock.Kind.of(dye.getDyeColor());
            if (next == kind()) {
                return InteractionResult.PASS;
            }
            if (level() instanceof ServerLevel server) {
                setKind(next);
                stack.consume(1, player);
                playSound(SoundEvents.DYE_USE, 1, 1);
                server.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 1.2, getZ(), 12, 0.5, 0.4, 0.5, 0);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer who) {
            if (player.isSecondaryUseActive()) {
                grab(who);
            } else if (isVehicle()) {
                DiaperLogic.say(who, Phrases.random("seat_taken", who.getRandom()));
            } else if (who.startRiding(this)) {
                boolean near = !level().getEntitiesOfClass(NannyEntity.class, getBoundingBox().inflate(12), n -> n.isAlive() && !n.isKeter()).isEmpty();
                DiaperLogic.say(who, Phrases.random(near || pusher != null ? "stroller_sit" : "stroller_alone", who.getRandom()));
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Взяться за ручку или отпустить её. */
    public void grab(ServerPlayer who) {
        boolean mine = who.getUUID().equals(pusher);
        if (pusher != null && !mine) {
            DiaperLogic.say(who, Phrases.random("seat_taken", who.getRandom()));
            return;
        }
        pusher = mine ? null : who.getUUID();
        DiaperLogic.say(who, Phrases.random(mine ? "stroller_let_go" : "stroller_grab", who.getRandom()));
    }

    /** Кнопки седока: пробел поворачивает люльку (или будит), ПКМ — капюшон. */
    public void press(ServerPlayer rider, boolean jump) {
        if (state() == State.DOZE) {
            wake(rider);
        } else if (state() == State.LULLABY) {
            return; // идёт мини-игра
        } else if (jump) {
            setFlipped(!flipped());
            playSound(SoundEvents.WOODEN_TRAPDOOR_OPEN, 0.3F, 1.7F);
            DiaperLogic.say(rider, Phrases.random(flipped() ? "stroller_to_nanny" : "stroller_to_world", rider.getRandom()));
        } else if (hoodUp() && wetWeather(level(), blockPosition().above())) {
            DiaperLogic.say(rider, Phrases.random("stroller_rain", rider.getRandom()));
        } else {
            setHood(!hoodUp());
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved() || isVehicle() || !(source.getEntity() instanceof Player player)) {
            return false; // с седоком внутри коляску не сломать
        }
        if (!player.getAbilities().instabuild) {
            spawnAtLocation(getPickResult());
        }
        playSound(SoundEvents.WOOD_BREAK, 0.8F, 1.2F);
        discard();
        return true;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(MyMod.STROLLER_ITEMS.get(kind()).get());
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(KIND, tag.getInt("Kind"));
        entityData.set(HOOD, tag.getBoolean("Hood"));
        setFlipped(tag.getBoolean("Flipped"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Kind", entityData.get(KIND));
        tag.putBoolean("Hood", hoodUp());
        tag.putBoolean("Flipped", flipped());
    }

    /** Клиент -> сервер: чем кончилась мини-игра «не засни». */
    public record Result(int outcome) implements CustomPacketPayload {
        public static final int SLEPT = 0, WON = 1, SKIPPED = 2;
        public static final Type<Result> TYPE = new Type<>(MyMod.id("stroller_result"));
        public static final StreamCodec<io.netty.buffer.ByteBuf, Result> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(Result::new, Result::outcome);

        public void handle(IPayloadContext context) {
            if (context.player() instanceof ServerPlayer player && player.getVehicle() instanceof StrollerEntity stroller) {
                stroller.finishGame(player, outcome);
            }
        }

        @Override
        public Type<Result> type() {
            return TYPE;
        }
    }

    public void finishGame(ServerPlayer rider, int outcome) {
        if (state() != State.LULLABY) {
            return;
        }
        setState(outcome == Result.SLEPT ? State.DOZE : State.RIDE);
        if (outcome == Result.WON) {
            Milestones.award(rider, "stroll_awake", "done");
            Story.set(rider, "stroll_won");
        } else if (outcome == Result.SLEPT) {
            Story.set(rider, "stroll_slept");
            int missing = com.iamababymod.diaper.DreamLand.missing(rider, com.iamababymod.diaper.DreamLand.teddy(rider), true);
            if (com.iamababymod.diaper.DreamLand.chosen(rider, missing)) {
                dreamAt = com.iamababymod.diaper.DreamLand.EYES;
                com.iamababymod.diaper.DreamLand.closeEyes(rider, dreamAt);
            } else if (missing != 0 && com.iamababymod.diaper.DreamLand.open(rider)) {
                DiaperLogic.say(rider, com.iamababymod.diaper.DreamLand.missingText(missing));
            }
        }
        for (NannyEntity nanny : level().getEntitiesOfClass(NannyEntity.class, getBoundingBox().inflate(6))) {
            nanny.stroll().gameOver(this, rider, outcome);
        }
    }
}
