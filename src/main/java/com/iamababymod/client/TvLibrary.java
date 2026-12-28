package com.iamababymod.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import com.iamababymod.MyMod;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.jcodec.common.io.ByteBufferSeekableByteChannel;
import org.jcodec.common.io.NIOUtils;
import org.jcodec.common.io.SeekableByteChannel;

/** Что умеет показывать телевизор: мультики из мода (assets/iamababymod/tv, авторы в VIDEOS.md) и свои видео из папки iamababymod_tv рядом с миром. */
public final class TvLibrary {
    public static final List<String> CARTOONS = com.iamababymod.block.TvBlock.CARTOONS;
    public static final String FILE = "file:";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public enum Mode { ALL, SHUFFLE, REPEAT, ONCE }

    /** Содержимое library.json. */
    private static class Saved {
        List<String> order = new ArrayList<>();
        Set<String> off = new HashSet<>();
        String mode = Mode.ALL.name();
        boolean nanny = true;
    }

    /** Что известно о файле: длина в секундах и высота кадра; bad — открыть не вышло. */
    public record Info(double seconds, int height, boolean bad) {
        public boolean heavy() {
            return height > 576;
        }
    }

    private static Saved saved;
    private static boolean moved;
    public static final Map<String, Info> INFO = new ConcurrentHashMap<>();
    private static final Map<String, Long> SIZES = new HashMap<>();

    private TvLibrary() {}

    public static Path folder() {
        Path game = Minecraft.getInstance().gameDirectory.toPath(), folder = game.resolve("iamababymod_tv");
        if (!moved) {
            moved = true;
            com.iamababymod.Legacy.move(game.resolve("mymod_tv"), folder);
        }
        return folder;
    }

    private static Saved saved() {
        if (saved == null) {
            try {
                Path file = folder().resolve("library.json");
                saved = Files.exists(file) ? GSON.fromJson(Files.readString(file), Saved.class) : null;
            } catch (Exception e) {
                LogUtils.getLogger().warn("Не прочиталась библиотека телевизора", e);
            }
            if (saved == null) {
                saved = new Saved();
            }
            saved.order = new ArrayList<>(saved.order == null ? List.of() : saved.order);
            saved.off = new HashSet<>(saved.off == null ? Set.of() : saved.off);
        }
        return saved;
    }

    public static void save() {
        try {
            Files.createDirectories(folder());
            Files.writeString(folder().resolve("library.json"), GSON.toJson(saved()));
        } catch (IOException e) {
            LogUtils.getLogger().warn("Не сохранилась библиотека телевизора", e);
        }
    }

    private static boolean video(Path path) {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        return name.endsWith(".mp4") || name.endsWith(".mov") || name.endsWith(".m4v");
    }

    /** Сверяет список с папкой: новые файлы встают в конец, пропавшие уходят. Возвращает всё по порядку. */
    public static List<String> scan() {
        List<String> found = new ArrayList<>(CARTOONS);
        try {
            Files.createDirectories(folder());
            try (Stream<Path> files = Files.list(folder())) {
                files.filter(f -> Files.isRegularFile(f) && video(f)).sorted().forEach(f -> {
                    String id = FILE + f.getFileName();
                    found.add(id);
                    long size = f.toFile().length();
                    Long old = SIZES.put(id, size);
                    if (old != null && old != size) { // файл подменили: проверим заново
                        INFO.remove(id);
                    }
                });
            }
        } catch (IOException e) {
            LogUtils.getLogger().warn("Не открылась папка телевизора", e);
        }
        List<String> order = saved().order;
        order.retainAll(found);
        for (String id : found) {
            if (!order.contains(id)) {
                order.add(id);
            }
        }
        return order;
    }

    public static boolean on(String id) {
        return !saved().off.contains(id);
    }

    public static void toggle(String id) {
        if (!saved().off.remove(id)) {
            saved().off.add(id);
        }
        save();
    }

    public static void move(String id, int by) {
        List<String> order = saved().order;
        int at = order.indexOf(id), to = at + by;
        if (at >= 0 && to >= 0 && to < order.size()) {
            order.remove(at);
            order.add(to, id);
            save();
        }
    }

    public static Mode mode() {
        try {
            return Mode.valueOf(saved().mode);
        } catch (RuntimeException e) {
            return Mode.ALL;
        }
    }

    public static void mode(Mode mode) {
        saved().mode = mode.name();
        save();
    }

    /** Можно ли няне включать мультики самой. */
    public static boolean nanny() {
        return saved().nanny;
    }

    public static void nanny(boolean on) {
        saved().nanny = on;
        save();
    }

    private static boolean ready(String id) {
        return on(id) && !(INFO.get(id) instanceof Info info && info.bad());
    }

    /** Соседнее включённое видео по списку; пусто, если показывать нечего. */
    public static String step(String from, int by) {
        List<String> order = scan();
        int at = order.indexOf(from);
        for (int i = 1; i <= order.size(); i++) {
            String id = order.get(Math.floorMod((at < 0 && by < 0 ? 0 : at) + i * by, order.size()));
            if (ready(id)) {
                return id;
            }
        }
        return "";
    }

    /** Что включить, когда видео кончилось само. */
    public static String after(String from) {
        return switch (mode()) {
            case ONCE -> "";
            case REPEAT -> ready(from) ? from : step(from, 1);
            case ALL -> step(from, 1);
            case SHUFFLE -> {
                List<String> all = scan().stream().filter(id -> ready(id) && !id.equals(from)).toList();
                yield all.isEmpty() ? ready(from) ? from : "" : all.get(Minecraft.getInstance().level.random.nextInt(all.size()));
            }
        };
    }

    public static boolean cartoon(String id) {
        return !id.startsWith(FILE);
    }

    public static Component title(String id) {
        if (cartoon(id)) {
            return Component.translatable("tv.iamababymod." + id);
        }
        String name = id.substring(FILE.length());
        return Component.literal(name.contains(".") ? name.substring(0, name.lastIndexOf('.')) : name);
    }

    /** Имя приходит и от других игроков, поэтому из папки оно не выводит. */
    static SeekableByteChannel open(String id) throws IOException {
        if (cartoon(id)) {
            if (!CARTOONS.contains(id)) {
                throw new IOException("Нет такого мультика: " + id);
            }
            try (InputStream in = Minecraft.getInstance().getResourceManager().open(MyMod.id("tv/" + id + ".mp4"))) {
                return ByteBufferSeekableByteChannel.readFromByteBuffer(ByteBuffer.wrap(in.readAllBytes()));
            }
        }
        String name = id.substring(FILE.length());
        if (name.isEmpty() || name.contains("/") || name.contains("\\") || name.contains(":") || name.contains("..")) {
            throw new IOException("Странное имя видео");
        }
        Path file = folder().resolve(name);
        if (!Files.isRegularFile(file)) {
            throw new IOException("Нет файла " + name);
        }
        return NIOUtils.readableChannel(file.toFile());
    }

    /** Брошенные в окно файлы копируются в папку. Возвращает, сколько видео прибавилось. */
    public static int add(List<Path> files) {
        int count = 0;
        for (Path file : files) {
            if (Files.isRegularFile(file) && video(file)) {
                try {
                    Files.createDirectories(folder());
                    Path to = folder().resolve(file.getFileName().toString());
                    if (!Files.exists(to) || !Files.isSameFile(file, to)) {
                        Files.copy(file, to, StandardCopyOption.REPLACE_EXISTING);
                    }
                    count++;
                } catch (IOException e) {
                    LogUtils.getLogger().warn("Не скопировалось видео {}", file, e);
                }
            }
        }
        return count;
    }
}
