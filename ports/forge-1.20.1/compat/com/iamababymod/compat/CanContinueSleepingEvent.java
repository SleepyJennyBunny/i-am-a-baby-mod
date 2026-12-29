package com.iamababymod.compat;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.Event;

public class CanContinueSleepingEvent extends Event {
    private final Player player;
    private boolean go;

    public CanContinueSleepingEvent(Player player) {
        this.player = player;
    }

    public LivingEntity getEntity() {
        return player;
    }

    public Player.BedSleepingProblem getProblem() {
        return Player.BedSleepingProblem.NOT_POSSIBLE_NOW;
    }

    public void setContinueSleeping(boolean go) {
        this.go = go;
    }

    boolean goesOn() {
        return go;
    }
}
