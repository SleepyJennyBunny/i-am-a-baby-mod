package com.iamababymod.diaper;

import com.iamababymod.Config;
import com.iamababymod.MyMod;
import com.iamababymod.block.PuddleBlock;
import com.iamababymod.entity.NannyEntity;
import com.iamababymod.entity.Story;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Погода для игры: под дождём натекают лужи, а в лужах прыгают. */
public final class WeatherLogic {
    private static final int EVERY = 30, RADIUS = 10, MOST = 12, STREAK = 100, WET_PAUSE = 600;

    /** Прыжки одного игрока. Живёт только пока он в игре. */
    private static final class Jumps {
        int air, streak;
        long last = -10000, wet = -10000;
    }

    private static final Map<Player, Jumps> JUMPS = new WeakHashMap<>();

    private WeatherLogic() {}

    public static boolean boots(Player player) {
        return player.getItemBySlot(EquipmentSlot.FEET).is(MyMod.RUBBER_BOOTS);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()) {
            return;
        }
        if (Config.PUDDLES.get() && player.tickCount % EVERY == 0 && player.level().isRaining()) {
            pour(player.serverLevel(), player.blockPosition(), player.getRandom());
        }
        Jumps jumps = JUMPS.computeIfAbsent(player, p -> new Jumps());
        if (!player.onGround()) {
            jumps.air++;
            return;
        }
        if (jumps.air > 3) {
            BlockPos at = BlockPos.containing(player.getX(), player.getY() + 0.05, player.getZ());
            if (player.level().getBlockState(at).is(MyMod.PUDDLE)) {
                splash(player, at);
            }
        }
        jumps.air = 0;
    }

    /** Капля за каплей: новая лужа рядом с игроком или старая становится шире. */
    public static void pour(ServerLevel level, BlockPos around, RandomSource random) {
        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, around.offset(random.nextInt(RADIUS * 2 + 1) - RADIUS, 0, random.nextInt(RADIUS * 2 + 1) - RADIUS));
        if (Math.abs(pos.getY() - around.getY()) > RADIUS || !level.isRainingAt(pos)) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (state.is(MyMod.PUDDLE)) {
            level.setBlockAndUpdate(pos, state.setValue(PuddleBlock.SIZE, Math.min(2, state.getValue(PuddleBlock.SIZE) + 1)));
            return;
        }
        BlockState puddle = MyMod.PUDDLE.get().defaultBlockState();
        if (!state.isAir() || !puddle.canSurvive(level, pos)) {
            return;
        }
        int near = 0;
        for (BlockPos p : BlockPos.betweenClosed(around.offset(-RADIUS, -4, -RADIUS), around.offset(RADIUS, 4, RADIUS))) {
            if (level.getBlockState(p).is(MyMod.PUDDLE) && ++near >= MOST) {
                return;
            }
        }
        level.setBlockAndUpdate(pos, puddle);
    }

    /** Приземлился прямо в лужу. */
    public static void splash(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        BlockState state = level.getBlockState(pos);
        int size = state.getValue(PuddleBlock.SIZE);
        Jumps jumps = JUMPS.computeIfAbsent(player, p -> new Jumps());
        long now = level.getGameTime();
        jumps.streak = now - jumps.last < STREAK ? jumps.streak + 1 : 1;
        jumps.last = now;
        level.sendParticles(ParticleTypes.SPLASH, player.getX(), player.getY() + 0.1, player.getZ(), 30 + size * 20, 0.5, 0.05, 0.5, 0.2);
        level.sendParticles(ParticleTypes.FALLING_WATER, player.getX(), player.getY() + 0.8, player.getZ(), 10 + size * 6, 0.7, 0.4, 0.7, 0);
        level.playSound(null, pos, SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, 0.5F, 1.2F + Math.min(jumps.streak, 8) * 0.06F);
        boolean dry = boots(player);
        if (dry) {
            Story.set(player, "puddle");
            if (jumps.streak == 1) {
                DiaperLogic.say(player, Phrases.random("puddle_boots", player.getRandom()));
            }
            if (jumps.streak % 3 == 0) {
                player.addEffect(new MobEffectInstance(MyMod.ZOOMIES, 200));
                level.playSound(null, pos, MyMod.SOUND_WEE.get(), SoundSource.PLAYERS, 0.5F, 1.1F);
            }
            if (jumps.streak == 7) {
                DiaperLogic.say(player, Phrases.random("puddle_seven", player.getRandom()));
                Milestones.award(player, "puddle", "done");
            }
        } else if (now - jumps.wet > WET_PAUSE) {
            jumps.wet = now;
            Story.set(player, "wet_socks");
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 0, true, false, true));
            DiaperLogic.say(player, Phrases.random("puddle_wet", player.getRandom()));
        }
        for (NannyEntity nanny : level.getEntitiesOfClass(NannyEntity.class, player.getBoundingBox().inflate(7))) {
            nanny.play().splashed(player, dry);
        }
        if (player.getRandom().nextInt(6) == 0) {
            PuddleBlock.shrink(level, pos, state);
        }
    }
}
