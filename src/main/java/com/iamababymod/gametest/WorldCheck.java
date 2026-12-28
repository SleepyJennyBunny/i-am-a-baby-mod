package com.iamababymod.gametest;

import com.iamababymod.MyMod;
import com.mojang.logging.LogUtils;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** gradlew runCheck: загружает каждый готовый чанк мира и пересохраняет его, время при этом стоит. */
@EventBusSubscriber(modid = MyMod.MOD_ID, value = Dist.CLIENT)
public final class WorldCheck {
    private record Spot(ServerLevel level, ChunkPos pos) {}

    private static ArrayDeque<Spot> queue;
    private static final List<Spot> batch = new ArrayList<>();
    private static int waited, total;

    private WorldCheck() {}

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) throws Exception {
        MinecraftServer server = event.getServer();
        if (!Boolean.getBoolean("iamababymod.check") || server.getPlayerList().getPlayers().isEmpty()) {
            return;
        }
        if (queue == null) {
            server.tickRateManager().setFrozen(true);
            queue = new ArrayDeque<>();
            for (ServerLevel level : server.getAllLevels()) {
                Path dir = DimensionType.getStorageFolder(level.dimension(), server.getWorldPath(LevelResource.ROOT)).resolve("region");
                if (Files.isDirectory(dir)) {
                    try (Stream<Path> files = Files.list(dir)) {
                        for (Path file : files.filter(f -> f.toString().endsWith(".mca")).toList()) {
                            scan(level, file);
                        }
                    }
                }
            }
            total = queue.size();
            ServerPlayer p = server.getPlayerList().getPlayers().getFirst();
            LogUtils.getLogger().info("CHECK start chunks={} player={} at {} items={}", total, p.getName().getString(), p.level().dimension().location(),
                    p.getInventory().items.stream().filter(i -> !i.isEmpty()).toList());
        }
        if (batch.isEmpty()) {
            if (queue.isEmpty()) {
                if (total >= 0) {
                    total = -1;
                    server.saveEverything(false, true, true);
                    LogUtils.getLogger().info("CHECK tv={} nannyChores={}", com.iamababymod.client.TvLibrary.scan(), com.iamababymod.Config.NANNY_CHORES.get());
                    LogUtils.getLogger().info("CHECK done");
                    Minecraft.getInstance().execute(() -> Minecraft.getInstance().stop());
                }
                return;
            }
            while (batch.size() < 200 && !queue.isEmpty()) {
                Spot s = queue.poll();
                s.level.setChunkForced(s.pos.x, s.pos.z, true);
                batch.add(s);
            }
            waited = 0;
            return;
        }
        boolean ready = batch.stream().allMatch(s -> s.level.getChunkSource().getChunkNow(s.pos.x, s.pos.z) != null && s.level.areEntitiesLoaded(s.pos.toLong()));
        if (ready || ++waited > 1200) {
            if (!ready) {
                LogUtils.getLogger().error("CHECK batch not loaded");
            }
            for (Spot s : batch) {
                LevelChunk chunk = s.level.getChunkSource().getChunkNow(s.pos.x, s.pos.z);
                if (chunk != null) {
                    chunk.setUnsaved(true);
                }
                s.level.setChunkForced(s.pos.x, s.pos.z, false);
            }
            batch.clear();
        }
    }

    /** Обычное предупреждение игры о своём измерении: жмём «Я знаю, что делаю». */
    @SubscribeEvent
    public static void onClient(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
        if (Boolean.getBoolean("iamababymod.check") && Minecraft.getInstance().screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen screen) {
            for (var child : List.copyOf(screen.children())) {
                if (child instanceof net.minecraft.client.gui.components.Button button
                        && button.getMessage().equals(net.minecraft.network.chat.Component.translatable("selectWorld.backupJoinSkipButton"))) {
                    button.onPress();
                }
            }
        }
    }

    private static void scan(ServerLevel level, Path file) throws Exception {
        String[] name = file.getFileName().toString().split("\\.");
        byte[] bytes = Files.readAllBytes(file);
        for (int i = 0; i < 1024 && bytes.length >= 8192; i++) {
            if (ByteBuffer.wrap(bytes).getInt(i * 4) != 0) {
                ChunkPos pos = new ChunkPos(Integer.parseInt(name[1]) * 32 + i % 32, Integer.parseInt(name[2]) * 32 + i / 32);
                CompoundTag tag = level.getChunkSource().chunkMap.read(pos).get().orElse(null);
                if (tag != null && tag.getString("Status").endsWith("full")) {
                    queue.add(new Spot(level, pos));
                }
            }
        }
    }
}
