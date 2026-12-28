package com.iamababymod.diaper;

import com.iamababymod.MyMod;
import com.iamababymod.block.PlaypenBlock;
import com.iamababymod.entity.Story;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.joml.Vector3f;

/** В манеже спокойно: понемногу лечит, а в шариках весело. */
public final class NurseryLogic {
    private static final int SETTLE = 100, REST = 200;
    private static final int[] BALLS = {0xFFB3CE, 0xA9DBFA, 0xFFD75E, 0xA6E6C6, 0xCDB2F5};

    private NurseryLogic() {}

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.isAlive() && !player.isSpectator()) {
            tick(player, player.level().getBlockState(player.blockPosition()));
        }
    }

    public static void tick(ServerPlayer player, BlockState under) {
        DiaperData d = DiaperLogic.data(player);
        if (!under.is(MyMod.PLAYPEN)) {
            d.penTicks = 0;
            return;
        }
        if (++d.penTicks == SETTLE) {
            DiaperLogic.say(player, Phrases.random(under.getValue(PlaypenBlock.BALLS) ? "pen_balls" : "pen_cozy", player.getRandom()));
            Milestones.award(player, "pen", "done");
            Story.set(player, "pen");
        }
        if (d.penTicks % REST == SETTLE) {
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 110, 0, true, false, true));
        }
        boolean moved = player.position().distanceToSqr(player.xOld, player.yOld, player.zOld) > 0.002 || !player.onGround();
        if (under.getValue(PlaypenBlock.BALLS) && moved && d.penTicks % 7 == 0) {
            int c = BALLS[player.getRandom().nextInt(BALLS.length)];
            player.serverLevel().sendParticles(new DustParticleOptions(new Vector3f((c >> 16) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F), 1.8F),
                    player.getX(), player.getY() + 0.45, player.getZ(), 5, 0.35, 0.15, 0.35, 0.1);
            DiaperLogic.play(player, MyMod.SOUND_BALLS.get(), 0.35F, 0.9F + player.getRandom().nextFloat() * 0.4F);
        }
    }
}
