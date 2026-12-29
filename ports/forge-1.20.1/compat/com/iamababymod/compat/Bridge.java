package com.iamababymod.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.event.entity.player.SleepingTimeCheckEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Пересказывает события Forge 1.20.1 так, как их ждёт код мода из 1.21. */
public final class Bridge {
    private Bridge() {}

    @SubscribeEvent
    public static void onPlayer(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            MinecraftForge.EVENT_BUS.post(new PlayerTickEvent.Post(event.player));
        }
    }

    @SubscribeEvent
    public static void onServer(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            MinecraftForge.EVENT_BUS.post(new ServerTickEvent.Post(event.getServer()));
        }
    }

    @SubscribeEvent
    public static void onClient(TickEvent.ClientTickEvent event) {
        MinecraftForge.EVENT_BUS.post(event.phase == TickEvent.Phase.START ? new ClientTickEvent.Pre() : new ClientTickEvent.Post());
    }

    private static boolean ask(ServerPlayer player, BlockPos pos, Player.BedSleepingProblem problem) {
        CanPlayerSleepEvent ask = new CanPlayerSleepEvent(player, pos, problem);
        MinecraftForge.EVENT_BUS.post(ask);
        return ask.getProblem() == null;
    }

    /** Днём: Forge спрашивает и когда ложишься, и каждый тик сна. */
    @SubscribeEvent
    public static void onTime(SleepingTimeCheckEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.level().isDay()) {
            return;
        }
        if (player.isSleeping()) {
            CanContinueSleepingEvent ask = new CanContinueSleepingEvent(player);
            MinecraftForge.EVENT_BUS.post(ask);
            if (ask.goesOn()) {
                event.setResult(Event.Result.ALLOW);
            }
        } else if (ask(player, event.getSleepingLocation().orElse(player.blockPosition()), Player.BedSleepingProblem.NOT_POSSIBLE_NOW)) {
            event.setResult(Event.Result.ALLOW);
        }
    }

    /** Монстры рядом: в 1.20.1 игра откажет сама, и событие её не переспорит, поэтому укладываем игрока сами. */
    @SubscribeEvent
    public static void onBed(PlayerSleepInBedEvent event) {
        if (event.getResultStatus() != null || !(event.getEntity() instanceof ServerPlayer player) || player.isCreative() || player.isSleeping() || !player.isAlive()
                || !player.level().dimensionType().natural() || !net.minecraftforge.event.ForgeEventFactory.fireSleepingTimeCheck(player, event.getOptionalPos())) {
            return;
        }
        BlockPos pos = event.getOptionalPos().orElse(null);
        if (pos == null || !player.position().closerThan(Vec3.atBottomCenterOf(pos), 3)) {
            return;
        }
        boolean unsafe = !player.level().getEntitiesOfClass(Monster.class, new AABB(pos).inflate(7.5, 4.5, 7.5), m -> m.isPreventingPlayerRest(player)).isEmpty();
        if (unsafe && ask(player, pos, Player.BedSleepingProblem.NOT_SAFE)) {
            player.setRespawnPosition(player.level().dimension(), pos, player.getYRot(), false, true);
            player.startSleeping(pos);
            player.serverLevel().updateSleepingPlayerList();
            event.setResult(Player.BedSleepingProblem.OTHER_PROBLEM); // без сообщения: уже спит
        }
    }
}
