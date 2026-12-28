package com.iamababymod.entity;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.network.chat.Component;

/** Дерево диалогов из iamababymod_dialog.json. Пишется в tools/dialog.txt, собирается tools/gen_lang.py. */
public final class NannyDialog {
    /** Ответ игрока: куда ведёт (to), при каких условиях виден, что делает. У вопросов няни to пустое. */
    record Answer(String to, List<String> when, String action) {}

    /** Реплика: в lines по строке на вариант, буква на абзац (N — няня, K — Кетер). */
    public record Node(String id, List<String> lines, List<String> when, List<String> effects, int priority, boolean topic, boolean repeat,
            boolean keep, boolean ask, boolean open, List<Answer> answers, List<Set<String>> stems) {
        Component question(NannyEntity nanny) {
            return text("dlg.iamababymod." + id + ".q", nanny);
        }

        Component answer(int i, NannyEntity nanny) {
            return text("dlg.iamababymod." + id + ".a" + (i + 1), nanny);
        }
    }

    record Book(String id, int pages) {
        Component title() {
            return Component.translatable("book.iamababymod." + id);
        }

        Component page(int n) {
            return Component.translatable("book.iamababymod." + id + "." + n);
        }
    }

    /** Слова, по которым нельзя судить о теме. Тот же список — в tools/dialogs.py. */
    private static final Set<String> STOP = Set.of(("что как это ты тебя тебе меня мне мой моя она они для или про при над под "
            + "the you your are and for with this that what how who why can does has have his her его").split(" "));
    public static final Map<String, Node> NODES = new LinkedHashMap<>();
    static final List<Book> BOOKS = new ArrayList<>();

    static {
        try (var in = new InputStreamReader(NannyDialog.class.getResourceAsStream("/iamababymod_dialog.json"), StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(in).getAsJsonObject();
            for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("nodes").entrySet()) {
                JsonObject n = entry.getValue().getAsJsonObject();
                List<Answer> answers = new ArrayList<>();
                for (JsonElement e : n.getAsJsonArray("answers")) {
                    JsonObject a = e.getAsJsonObject();
                    answers.add(new Answer(a.has("to") ? a.get("to").getAsString() : "", strings(a, "if"), a.has("do") ? a.get("do").getAsString() : ""));
                }
                List<Set<String>> stems = new ArrayList<>();
                if (n.has("stems")) {
                    for (JsonElement e : n.getAsJsonArray("stems")) {
                        Set<String> set = new HashSet<>();
                        e.getAsJsonArray().forEach(s -> set.add(s.getAsString()));
                        stems.add(set);
                    }
                }
                NODES.put(entry.getKey(), new Node(entry.getKey(), strings(n, "lines"), strings(n, "if"), strings(n, "do"),
                        n.has("prio") ? n.get("prio").getAsInt() : n.has("rep") ? 1 : 2, n.has("q"), n.has("rep"), n.has("keep"), n.has("ask"), n.has("open"),
                        List.copyOf(answers), stems));
            }
            for (JsonElement e : root.getAsJsonArray("books")) {
                BOOKS.add(new Book(e.getAsJsonObject().get("id").getAsString(), e.getAsJsonObject().get("pages").getAsInt()));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private NannyDialog() {}

    /** Текст, в котором уже подставлены имя няни, её сфира и её оружие. */
    static Component text(String key, NannyEntity nanny) {
        return Component.translatable(key, nanny.shortName(), nanny.getStyle().sefira(), Component.translatable("nanny.iamababymod.weapon." + nanny.getStyle().weapon.id()));
    }

    private static List<String> strings(JsonObject from, String key) {
        List<String> out = new ArrayList<>();
        if (from.has(key)) {
            JsonArray array = from.getAsJsonArray(key);
            array.forEach(e -> out.add(e.getAsString().strip()));
        }
        return List.copyOf(out);
    }

    static Set<String> stems(String text) {
        Set<String> out = new HashSet<>();
        for (String word : text.toLowerCase(Locale.ROOT).replace('ё', 'е').split("[^\\p{L}\\d_]+")) {
            if (word.length() >= 3 && !STOP.contains(word)) {
                out.add(word.substring(0, Math.min(5, word.length())));
            }
        }
        return out;
    }

    /** Насколько слова игрока похожи на вопрос этой темы: от 0 до 1. */
    static double likeness(Node node, Set<String> said) {
        double best = 0;
        for (Set<String> stems : node.stems) {
            long common = stems.stream().filter(said::contains).count();
            if (common > 0 && !said.isEmpty()) {
                double covered = (double) common / stems.size(), used = (double) common / said.size();
                best = Math.max(best, used < 0.4 ? 0 : covered);
            }
        }
        return best;
    }
}
