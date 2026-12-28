package com.iamababymod.diaper;

import com.iamababymod.Config;
import com.iamababymod.MyMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Мороз: без колготок в холодных местах минус три сердечка и немного сытости. Чтобы прошло, надо отогреться. */
public final class ColdLogic {
    /** Замерзает за полминуты, отогревается за двадцать секунд. */
    public static final int FROZEN = 600;
    private static final int WARMING = 30, NEAR_FIRE = 12, INDOORS = 8;

    private ColdLogic() {}

    /** Холодный ли здесь воздух. Глубокие пещеры и тёплый дом не считаются. */
    public static boolean cold(Player player) {
        BlockPos pos = player.blockPosition();
        Holder<Biome> biome = player.level().getBiome(pos);
        if (!biome.is(Tags.Biomes.IS_COLD_OVERWORLD) && !snowy(player) || biome.value().getBaseTemperature() > 0.35F && !snowy(player)) {
            return false;
        }
        boolean sky = player.level().canSeeSky(pos);
        int light = player.level().getBrightness(LightLayer.BLOCK, pos);
        return (sky || pos.getY() > player.level().getSeaLevel() - 10) && light < (sky ? NEAR_FIRE : INDOORS);
    }

    /** Там, где идёт снег, няня уговорам не поддаётся. */
    public static boolean snowy(Player player) {
        BlockPos pos = player.blockPosition();
        return player.level().dimensionType().natural() && player.level().getBiome(pos).value().coldEnoughToSnow(pos);
    }

    public static boolean warmHat(Player player) {
        return player.getItemBySlot(EquipmentSlot.HEAD).is(MyMod.WARM_HAT);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 20 == 0 && player.isAlive()) {
            second(player, Config.COLD.get() && !player.isCreative() && !player.isSpectator() && cold(player));
        }
    }

    /** Одна секунда на холоде или в тепле. */
    public static void second(ServerPlayer player, boolean cold) {
        DiaperData d = DiaperLogic.data(player);
        cold &= d.swaddle == 0 && !player.hasEffect(MyMod.CREAMY) // крем на щёчках
                && !(player.getVehicle() instanceof com.iamababymod.entity.StrollerEntity stroller && stroller.hoodUp()); // под капюшоном тепло
        if (cold && !TightsLogic.wears(player)) {
            int before = d.chill;
            if (!player.isSleeping()) {
                d.chill = Math.min(FROZEN, d.chill + (warmHat(player) ? 10 : 20));
            }
            if (before < FROZEN / 2 && d.chill >= FROZEN / 2 && !d.chilled) {
                DiaperLogic.say(player, Phrases.random("cold_warn", player.getRandom()));
            }
            if (d.chill >= FROZEN && !d.chilled) {
                d.chilled = true;
                d.foodTaken = Math.min(Config.COLD_HUNGER.get(), player.getFoodData().getFoodLevel());
                player.getFoodData().setFoodLevel(player.getFoodData().getFoodLevel() - d.foodTaken);
                DiaperLogic.say(player, Phrases.random("cold_on", player.getRandom()));
                DiaperLogic.play(player, MyMod.SOUND_FUSS.get(), 0.6F, 1.1F);
            }
        } else if (d.chill > 0) {
            d.chill = Math.max(0, d.chill - WARMING);
        }
        if (!d.chilled) {
            return;
        }
        if (d.chill == 0) {
            d.chilled = false;
            player.removeEffect(MyMod.CHILLY);
            player.getFoodData().setFoodLevel(Math.min(20, player.getFoodData().getFoodLevel() + d.foodTaken));
            d.foodTaken = 0;
            DiaperLogic.say(player, Phrases.random("cold_off", player.getRandom()));
            return;
        }
        player.addEffect(new MobEffectInstance(MyMod.CHILLY, 60, 0, false, false, true));
        Vec3 mouth = player.getEyePosition().add(player.getLookAngle().scale(0.4)); // пар изо рта
        player.serverLevel().sendParticles(ParticleTypes.SNOWFLAKE, mouth.x, mouth.y - 0.15, mouth.z, 3, 0.06, 0.04, 0.06, 0.01);
    }
}
