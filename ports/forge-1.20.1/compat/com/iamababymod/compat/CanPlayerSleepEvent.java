package com.iamababymod.compat;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.Event;

/** Можно ли лечь: событие знает, что мешает, и может это снять. */
public class CanPlayerSleepEvent extends Event {
    private final ServerPlayer player;
    private final BlockPos pos;
    @Nullable
    private Player.BedSleepingProblem problem;

    public CanPlayerSleepEvent(ServerPlayer player, BlockPos pos, @Nullable Player.BedSleepingProblem problem) {
        this.player = player;
        this.pos = pos;
        this.problem = problem;
    }

    public ServerPlayer getEntity() {
        return player;
    }

    public BlockPos getPos() {
        return pos;
    }

    @Nullable
    public Player.BedSleepingProblem getProblem() {
        return problem;
    }

    public void setProblem(@Nullable Player.BedSleepingProblem problem) {
        this.problem = problem;
    }
}
