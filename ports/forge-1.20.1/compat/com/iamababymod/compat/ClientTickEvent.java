package com.iamababymod.compat;

import net.minecraftforge.eventbus.api.Event;

public abstract class ClientTickEvent extends Event {
    public static class Pre extends ClientTickEvent {}

    public static class Post extends ClientTickEvent {}
}
