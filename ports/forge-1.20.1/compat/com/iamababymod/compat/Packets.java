package com.iamababymod.compat;

import java.util.Optional;
import java.util.function.BiConsumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Пакеты мода через канал Forge: и регистрация, и отправка. */
public final class Packets {
    private static SimpleChannel channel;
    private int next;

    public Packets(ResourceLocation name, String version) {
        channel = NetworkRegistry.newSimpleChannel(name, () -> version, version::equals, version::equals);
    }

    public <T extends CustomPacketPayload> void playToClient(Class<T> kind, CustomPacketPayload.Type<T> type, StreamCodec<FriendlyByteBuf, T> codec, BiConsumer<T, IPayloadContext> handler) {
        register(kind, codec, handler, NetworkDirection.PLAY_TO_CLIENT);
    }

    public <T extends CustomPacketPayload> void playToServer(Class<T> kind, CustomPacketPayload.Type<T> type, StreamCodec<FriendlyByteBuf, T> codec, BiConsumer<T, IPayloadContext> handler) {
        register(kind, codec, handler, NetworkDirection.PLAY_TO_SERVER);
    }

    private <T extends CustomPacketPayload> void register(Class<T> kind, StreamCodec<FriendlyByteBuf, T> codec, BiConsumer<T, IPayloadContext> handler, NetworkDirection way) {
        channel.registerMessage(next++, kind, (msg, buf) -> codec.encode(buf, msg), codec::decode, (msg, context) -> {
            context.get().enqueueWork(() -> {
                Player player = context.get().getSender();
                if (player == null) {
                    player = DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> Client::player);
                }
                if (player != null) {
                    handler.accept(msg, new IPayloadContext(player));
                }
            });
            context.get().setPacketHandled(true);
        }, Optional.of(way));
    }

    public static void sendToServer(CustomPacketPayload payload) {
        channel.sendToServer(payload);
    }

    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        if (player.connection != null) {
            channel.send(PacketDistributor.PLAYER.with(() -> player), payload);
        }
    }

    public static void sendToPlayersTrackingEntityAndSelf(Entity entity, CustomPacketPayload payload) {
        channel.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity), payload);
    }

    private static final class Client {
        static Player player() {
            return net.minecraft.client.Minecraft.getInstance().player;
        }
    }
}
