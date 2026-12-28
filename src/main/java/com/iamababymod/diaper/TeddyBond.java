package com.iamababymod.diaper;

import com.iamababymod.Config;
import com.iamababymod.MyMod;
import com.iamababymod.block.CozyBlock;
import com.iamababymod.entity.Story;
import com.iamababymod.entity.TeddyEntity;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Дружба с мишкой: обнимай его и спи рядом, и однажды ночью он оживёт и встанет на стражу у кроватки. */
public final class TeddyBond {
    public static final int ALIVE = 20;
    private static final int HALF = ALIVE / 2, HUGS_A_DAY = 3, NIGHT = 3, BED_RADIUS = 4, SEEK = 9;
    private static final String LOVE = "mymod_teddy_love", DAY = "mymod_teddy_day", HUGS = "mymod_teddy_hugs";
    private static final Map<UUID, TeddyEntity> GUARDS = new HashMap<>();

    private TeddyBond() {}

    private static CompoundTag kept(Player player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG)) {
            data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        return data.getCompound(Player.PERSISTED_NBT_TAG);
    }

    public static int love(Player player) {
        return kept(player).getInt(LOVE);
    }

    public static boolean isFriend(Player player) {
        return Config.LIVING_TEDDY.get() && love(player) >= ALIVE;
    }

    public static void add(ServerPlayer player, int amount) {
        int before = love(player), after = Math.min(ALIVE, before + amount);
        kept(player).putInt(LOVE, after);
        if (!Config.LIVING_TEDDY.get()) {
            return;
        }
        if (before < HALF && after >= HALF) {
            DiaperLogic.say(player, Phrases.random("teddy_wink", player.getRandom()));
        } else if (before < ALIVE && after >= ALIVE) {
            DiaperLogic.say(player, Phrases.random("teddy_warm", player.getRandom()));
            Story.set(player, "teddy_warm");
        }
    }

    /** Обнял: за день считаются первые три раза. */
    public static void hugged(ServerPlayer player) {
        CompoundTag kept = kept(player);
        long day = player.level().getDayTime() / 24000;
        if (kept.getLong(DAY) != day + 1) {
            kept.putLong(DAY, day + 1);
            kept.putInt(HUGS, 0);
        }
        if (kept.getInt(HUGS) < HUGS_A_DAY) {
            kept.putInt(HUGS, kept.getInt(HUGS) + 1);
            add(player, 1);
        }
    }

    @SubscribeEvent
    public static void onWakeUp(PlayerWakeUpEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !event.wakeImmediately() && !event.updateLevel() && DiaperLogic.data(player).asleep
                && (TeddyLogic.has(player) || DiaperLogic.data(player).teddyNear)) {
            add(player, NIGHT);
        }
    }

    // ---- Стража ----

    @Nullable
    public static TeddyEntity guardOf(Player player) {
        TeddyEntity teddy = GUARDS.get(player.getUUID());
        return teddy == null || teddy.isRemoved() ? null : teddy;
    }

    private static boolean night(ServerLevel level) {
        return level.dimensionType().natural() && level.isNight();
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 7 || !player.isAlive() || player.isSpectator()
                || !night(player.serverLevel()) || !isFriend(player) || guardOf(player) != null) {
            return;
        }
        BlockPos seat = seated(player);
        if (seat != null) {
            wake(player, seat);
        } else if (player.isSleeping() && TeddyLogic.has(player)) {
            wake(player, null);
        }
    }

    /** Посаженный мишка, рядом с которым есть кровать. */
    @Nullable
    private static BlockPos seated(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        return BlockPos.betweenClosedStream(player.blockPosition().offset(-SEEK, -3, -SEEK), player.blockPosition().offset(SEEK, 3, SEEK))
                .filter(p -> level.getBlockState(p).is(MyMod.TEDDY) && !level.getBlockState(p).getValue(CozyBlock.Teddy.AWAY)).map(BlockPos::immutable)
                .filter(p -> bedNear(level, p) != null).min(Comparator.comparingDouble(p -> p.distSqr(player.blockPosition()))).orElse(null);
    }

    @Nullable
    private static BlockPos bedNear(ServerLevel level, BlockPos center) {
        return BlockPos.betweenClosedStream(center.offset(-BED_RADIUS, -2, -BED_RADIUS), center.offset(BED_RADIUS, 2, BED_RADIUS))
                .filter(p -> level.getBlockState(p).is(BlockTags.BEDS)).map(BlockPos::immutable).min(Comparator.comparingDouble(p -> p.distSqr(center))).orElse(null);
    }

    /** seat — где он сидел; null — был в обнимку, вылезает из-под одеяла. */
    @Nullable
    public static TeddyEntity wake(ServerPlayer player, @Nullable BlockPos seat) {
        ServerLevel level = player.serverLevel();
        TeddyEntity teddy = MyMod.LIVING_TEDDY.get().create(level);
        if (teddy == null) {
            return null;
        }
        BlockPos bed = seat == null ? player.getSleepingPos().orElse(player.blockPosition()) : bedNear(level, seat);
        Vec3 at = seat == null ? beside(level, teddy, bed) : seat.getBottomCenter();
        if (at == null) {
            return null;
        }
        teddy.moveTo(at.x, at.y, at.z, player.getYRot() + 180, 0);
        teddy.guard(player, bed == null ? seat : bed, seat);
        if (!level.addFreshEntity(teddy)) {
            return null;
        }
        GUARDS.put(player.getUUID(), teddy);
        if (seat != null) { // на его месте остаётся записка
            level.setBlock(seat, level.getBlockState(seat).setValue(CozyBlock.Teddy.AWAY, true), Block.UPDATE_ALL);
            level.scheduleTick(seat, MyMod.TEDDY.get(), 40);
        }
        level.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 0.6, at.z, 16, 0.3, 0.4, 0.3, 0.03);
        teddy.playSound(MyMod.SOUND_TEDDY.get(), 0.8F, 0.8F);
        DiaperLogic.say(player, Phrases.random(Story.has(player, "teddy_alive") ? "teddy_guard" : "teddy_first", player.getRandom()));
        Story.set(player, "teddy_alive");
        Milestones.award(player, "teddy_alive", "done");
        return teddy;
    }

    @Nullable
    private static Vec3 beside(ServerLevel level, TeddyEntity teddy, BlockPos bed) {
        for (int far = 1; far <= 2; far++) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                for (int up : new int[] {0, -1, 1}) {
                    BlockPos pos = bed.relative(side, far).above(up);
                    BlockState under = level.getBlockState(pos.below());
                    if (under.isFaceSturdy(level, pos.below(), Direction.UP) && level.noCollision(teddy.getType().getDimensions().makeBoundingBox(pos.getBottomCenter()))) {
                        return pos.getBottomCenter();
                    }
                }
            }
        }
        return null;
    }

    /** Сторож ли кто-нибудь этого места; иначе мишка возвращается на полку. */
    public static boolean isOut(ServerLevel level, BlockPos seat) {
        return GUARDS.values().stream().anyMatch(t -> !t.isRemoved() && t.level() == level && seat.equals(t.seat()));
    }

    /** «Рядом монстры» — не беда, если у кроватки живой мишка. */
    @SubscribeEvent
    public static void onSleep(CanPlayerSleepEvent event) {
        ServerPlayer player = event.getEntity();
        if (event.getProblem() == Player.BedSleepingProblem.NOT_SAFE && isFriend(player)
                && (TeddyLogic.has(player) || guardOf(player) != null && guardOf(player).distanceToSqr(event.getPos().getCenter()) < 400)) {
            event.setProblem(null);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        GUARDS.clear();
    }
}
