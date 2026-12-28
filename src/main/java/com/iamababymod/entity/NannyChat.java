package com.iamababymod.entity;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.ServerChatEvent;

/** Понимает свои слова игрока по ключевым словам (русский и английский) и слышит обычный чат рядом с няней. */
public final class NannyChat {
    private static final double HEARING = 6;
    private static final Map<String, Pattern> TOPICS = new LinkedHashMap<>();

    private static final Set<String> POLITE = Set.of("ok", "thanks", "love", "hello", "friend"), CHATTY = Set.of("monster", "sleep", "items", "food", "weather", "village", "about");
    private static final Pattern QUESTION = Pattern.compile("\\?|^(а |и |ну )*(что|чем|кто|кому|кого|как|какая|какой|какие|где|куда|откуда|когда|почему|зачем|сколько|чей|разве|"
            + "what|who|how|where|when|why|which|do|does|did|can|could|is|are|will|would)\\b", Pattern.UNICODE_CHARACTER_CLASS);

    static {
        // Порядок важен: побеждает первая подходящая тема
        topic("shop", "лавк|магаз|купи|прода|товар|торг|\\bshop|\\bbuy|\\bsell|\\btrade");
        topic("stay", "не ходи|\\bстой|остан(ься|овись)|хватит ходить|\\bstay\\b|\\bstop\\b");
        topic("follow", "пойдем|пошли|\\bидем|за мной|со мной|\\bfollow|come with|let'?s go");
        topic("refill", "молок|бутыл|\\bmilk|\\bbottle");
        topic("pat", "погладь|по голов|\\bпат\\b|пат-пат|\\bpat\\b");
        topic("joke", "\\bшут|анекдот|смешн|рассмеши|\\bjoke|\\bfunny");
        topic("tip", "совет|подскаж|помог|помощ|что делать|\\btip\\b|\\badvice|\\bhelp");
        topic("ask", "спроси|вопрос|ask me|\\bquestion");
        topic("how", "как (ты|дела|жизнь|пожива|настро)|что делаешь|how are|how is it|what'?s up");
        topic("name", "зовут|тво[ей] имя|как звать|кто ты|your name|who are you");
        topic("age", "\\bлет\\b|сколько тебе|how old");
        topic("friend", "друж|друз|\\bдруг\\b|подруг|\\bfriend");
        topic("rude", "\\bдур|\\bтуп|ненавиж|не люблю|плохая|уйди|отстань|бесишь|\\bstupid|\\bhate|\\bugly|go away");
        topic("love", "люблю|обним|обня|красив|\\bмила|хорошая|добрая|классн|умниц|\\blove|\\bhug\\b|\\bcute|\\bnice|\\bpretty");
        topic("sorry", "прости|извин|\\bsorry");
        topic("thanks", "спасиб|благодар|\\bthank");
        topic("monster", "крипер|зомби|монстр|скелет|страш|боюсь|creeper|zombie|monster|\\bscar(ed|y)");
        topic("sleep", "\\bспать|\\bсон\\b|\\bсплю|\\bустал|колыбел|\\bsleep|\\btired|lullab");
        topic("items", "подгуз|памперс|\\bсоск|\\bсосоч|погрем|\\bпачк|каталог|мишк|ночник|diaper|pacifier|rattle|catalog|teddy");
        topic("food", "есть хоч|голод|кушать|\\bеда\\b|\\bеды\\b|печень|торт|\\bfood|hungry|cookie|\\bcake");
        topic("weather", "погод|дожд|солнц|гроз|weather|\\brain|\\bsun");
        topic("village", "деревн|жител|\\bдом\\b|\\bдома\\b|village|\\bhome\\b|\\bhouse");
        topic("about", "расскаж|о себе|about you|\\bstory");
        topic("bye", "\\bпока\\b|до свид|прощай|\\bbye|goodbye");
        topic("hello", "привет|здравств|добр(ый|ое|ого) |\\bхай\\b|\\bhello|\\bhi\\b|\\bhey\\b");
        topic("ok", "^(да|ага|угу|ок|ладно|хорошо|нет|неа|yes|yeah|ok|okay|no|nope)\\b");
    }

    private NannyChat() {}

    private static void topic(String name, String words) {
        TOPICS.put(name, Pattern.compile(words, Pattern.UNICODE_CHARACTER_CLASS));
    }

    /** О чём говорит игрок; «unknown», если непонятно. */
    public static String topicOf(String text) {
        String clean = text.toLowerCase(Locale.ROOT).replace('ё', 'е').strip();
        int words = clean.split("\\s+").length;
        boolean question = QUESTION.matcher(clean).find();
        for (Map.Entry<String, Pattern> topic : TOPICS.entrySet()) {
            // Вежливость слышна только в коротких фразах без вопроса, а в длинных речах одно знакомое слово ещё не тема
            if (POLITE.contains(topic.getKey()) && (question || words > 5) || CHATTY.contains(topic.getKey()) && words > 6) {
                continue;
            }
            if (topic.getValue().matcher(clean).find()) {
                return topic.getKey();
            }
        }
        return "unknown";
    }

    /** Обычный чат рядом с няней: она отвечает, если обращаются к ней или рядом больше никого нет. */
    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        String text = event.getRawText();
        player.server.execute(() -> hear(player, text));
    }

    public static boolean hear(ServerPlayer player, String text) {
        String clean = text.toLowerCase(Locale.ROOT);
        boolean called = clean.contains("нян") || clean.contains("nanny");
        boolean alone = player.serverLevel().getPlayers(p -> p != player && p.distanceToSqr(player) < 256).isEmpty();
        if (!player.isAlive() || player.isSpectator() || !called && !alone) {
            return false;
        }
        return player.serverLevel().getEntitiesOfClass(NannyEntity.class, player.getBoundingBox().inflate(HEARING), NannyEntity::isAlive).stream()
                .min(Comparator.comparingDouble(player::distanceToSqr))
                .map(nanny -> {
                    nanny.hear(player, text);
                    return true;
                }).orElse(false);
    }
}
