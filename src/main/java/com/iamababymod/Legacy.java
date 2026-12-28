package com.iamababymod;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * До версии 3.9.0 мод внутри назывался mymod. Здесь всё, что переносит старые миры на новое имя.
 * Предметы, блоки, няни, эффекты и данные игрока узнаются по псевдонимам реестров, даже в чанках, куда годами не заходили.
 * Чего псевдонимы не умеют (достижения, рецепты в книге, Страна снов), переписывается до загрузки мира, с копией старых файлов.
 * Сундуки, недостроенные домики в деревнях и чанки Страны снов ссылаются на файлы data/mymod, поэтому те остаются в моде (tools/gen_house.py).
 */
public final class Legacy {
    public static final String OLD = "mymod";
    private static final Pattern ID = Pattern.compile("(?<![A-Za-z0-9_])mymod:"), KEY = Pattern.compile("\\.mymod\\.");

    private Legacy() {}

    /** До регистрации: старое имя каждой записи ведёт на новую. */
    static void aliases(DeferredRegister<?>... registers) {
        for (DeferredRegister<?> register : registers) {
            register.getEntries().forEach(entry ->
                    register.addAlias(ResourceLocation.fromNamespaceAndPath(OLD, entry.getId().getPath()), entry.getId()));
        }
    }

    /** До чтения настроек: файл настроек и папка путеводителя переезжают вместе с модом. */
    static void config() {
        Path config = FMLPaths.CONFIGDIR.get();
        move(config.resolve("mymod-common.toml"), config.resolve(MyMod.MOD_ID + "-common.toml"));
        move(config.resolve(OLD), config.resolve(MyMod.MOD_ID));
    }

    public static void move(Path from, Path to) {
        try {
            if (Files.exists(from) && !Files.exists(to)) {
                Files.createDirectories(to.getParent());
                Files.move(from, to);
                LogUtils.getLogger().info("Переехало: {} -> {}", from, to);
            }
        } catch (IOException e) {
            LogUtils.getLogger().error("Не переехало: {} -> {}", from, to, e);
        }
    }

    public static String text(String old) {
        return KEY.matcher(ID.matcher(old).replaceAll(MyMod.MOD_ID + ":")).replaceAll("." + MyMod.MOD_ID + ".");
    }

    /** Имя няни или гостя хранится ключом перевода. */
    public static void name(Entity entity) {
        if (entity.getCustomName() != null && entity.getCustomName().getContents() instanceof TranslatableContents t && t.getKey().contains(".mymod.")) {
            entity.setCustomName(Component.translatable(text(t.getKey())));
        }
    }

    /** Меняет старое имя во всех строках и ключах; true, если что-то нашлось. */
    public static boolean rewrite(Tag tag) {
        boolean changed = false;
        if (tag instanceof CompoundTag map) {
            for (String key : List.copyOf(map.getAllKeys())) {
                Tag value = map.get(key);
                if (value instanceof StringTag string) {
                    String now = text(string.getAsString());
                    if (!now.equals(string.getAsString())) {
                        map.putString(key, now);
                        changed = true;
                    }
                } else {
                    changed |= rewrite(value);
                }
                String renamed = text(key);
                if (!renamed.equals(key) && !map.contains(renamed)) {
                    map.put(renamed, map.get(key));
                    map.remove(key);
                    changed = true;
                }
            }
        } else if (tag instanceof ListTag list) {
            for (int i = 0; i < list.size(); i++) {
                if (list.get(i) instanceof StringTag string) {
                    String now = text(string.getAsString());
                    if (!now.equals(string.getAsString())) {
                        list.set(i, StringTag.valueOf(now));
                        changed = true;
                    }
                } else {
                    changed |= rewrite(list.get(i));
                }
            }
        }
        return changed;
    }

    /** Раньше всего остального: игроки и измерения ещё не загружены. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onStart(ServerAboutToStartEvent event) {
        MinecraftServer server = event.getServer();
        CompoundTag owner = server.getWorldData().getLoadedPlayerTag();   // хозяин одиночного мира лежит в level.dat
        if (owner != null) {
            rewrite(owner);
        }
        world(server.getWorldPath(LevelResource.ROOT).normalize());
    }

    public static void world(Path root) {
        move(root.resolve("dimensions/" + OLD), root.resolve("dimensions/" + MyMod.MOD_ID));
        files(root, "playerdata", file -> {
            CompoundTag tag = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
            if (rewrite(tag)) {
                keep(root, file);
                Path fresh = file.resolveSibling(file.getFileName() + ".new");
                NbtIo.writeCompressed(tag, fresh);
                Files.move(fresh, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        });
        files(root, "advancements", file -> json(root, file));
        files(root, "stats", file -> json(root, file));
    }

    private static void json(Path root, Path file) throws IOException {
        String was = Files.readString(file), now = text(was);
        if (!now.equals(was)) {
            keep(root, file);
            Path fresh = file.resolveSibling(file.getFileName() + ".new");
            Files.write(fresh, now.getBytes(StandardCharsets.UTF_8));
            Files.move(fresh, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** Старый файл остаётся в папке мира mymod_backup. */
    private static void keep(Path root, Path file) throws IOException {
        Path copy = root.resolve("mymod_backup").resolve(root.relativize(file).toString());
        if (!Files.exists(copy)) {
            Files.createDirectories(copy.getParent());
            Files.copy(file, copy);
        }
    }

    private interface Work {
        void on(Path file) throws IOException;
    }

    private static void files(Path root, String folder, Work work) {
        Path dir = root.resolve(folder);
        if (!Files.isDirectory(dir)) {
            return;
        }
        try (Stream<Path> found = Files.list(dir)) {
            for (Path file : found.filter(f -> f.toString().matches(".*\\.(dat|dat_old|json)")).toList()) {
                try {
                    work.on(file);
                } catch (Exception e) {
                    LogUtils.getLogger().error("Не вышло перенести {} на новое имя мода, файл остался прежним", file, e);
                }
            }
        } catch (IOException e) {
            LogUtils.getLogger().error("Не открылась папка {}", dir, e);
        }
    }
}
