package com.iamababymod.diaper;

import com.iamababymod.MyMod;
import com.iamababymod.block.FortBlock;
import com.iamababymod.entity.NannyEntity;
import com.iamababymod.entity.Story;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Крепость из подушек: плед над головой и стены вокруг. Внутри лечит и монстры не замечают. */
public final class FortLogic {
    public static final int WALLS = 10, ROOF = 4;
    private static final int WIDE = 3, HIGH = 4;
    private static final Set<Player> INSIDE = Collections.newSetFromMap(new WeakHashMap<>());

    private FortLogic() {}

    /** Стоит ли крепость вокруг этого места: плед прямо над головой, ещё три рядом и десять подушек. */
    public static boolean fort(BlockGetter level, BlockPos feet) {
        int roof = -1;
        for (int y = 1; y <= HIGH && roof < 0; y++) {
            roof = level.getBlockState(feet.above(y)).is(MyMod.BLANKET) ? y : -1;
        }
        if (roof < 0) {
            return false;
        }
        int walls = 0, blankets = 0;
        for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-WIDE, 0, -WIDE), feet.offset(WIDE, HIGH, WIDE))) {
            var state = level.getBlockState(pos);
            walls += FortBlock.soft(state) ? 1 : 0;
            blankets += state.is(MyMod.BLANKET) ? 1 : 0;
        }
        return walls >= WALLS && blankets >= ROOF;
    }

    public static boolean inside(Player player) {
        return INSIDE.contains(player);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 20 == 0) {
            check(player);
        }
    }

    public static void check(ServerPlayer player) {
        boolean was = INSIDE.contains(player);
        if (!player.isAlive() || player.isSpectator() || !fort(player.level(), player.blockPosition())) {
            INSIDE.remove(player);
            return;
        }
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 70, 0, true, false, true));
        if (was) {
            return;
        }
        INSIDE.add(player);
        boolean first = !Story.has(player, "fort");
        Story.set(player, "fort");
        Milestones.award(player, "fort", "done");
        DiaperLogic.say(player, Phrases.random(first ? "fort_first" : "fort_in", player.getRandom()));
        player.serverLevel().sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.5, player.getZ(), 3, 0.5, 0.2, 0.5, 0);
        if (first) {
            player.level().getEntitiesOfClass(NannyEntity.class, player.getBoundingBox().inflate(16), NannyEntity::isAlive).stream().findFirst()
                    .ifPresent(nanny -> nanny.play().cheer(player, "nanny_fort"));
        }
    }

    /** «Пароль?» Монстры пароля не знают. */
    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof Monster && event.getNewAboutToBeSetTarget() instanceof ServerPlayer player && inside(player)) {
            event.setCanceled(true);
        }
    }
}
