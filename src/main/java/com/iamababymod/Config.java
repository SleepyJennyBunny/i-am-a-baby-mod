package com.iamababymod;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Настройки мода: файл config/iamababymod-common.toml. */
public final class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue USE_INTERVAL_MIN = BUILDER
            .comment("Shortest time, in minutes, before a diaper gets one mark wetter (four marks in all)", "Через сколько минут (минимум) подгузник намокает на одно деление из четырёх")
            .defineInRange("wetEveryMinMinutes", 4, 1, 600);
    public static final ModConfigSpec.IntValue USE_INTERVAL_MAX = BUILDER
            .comment("Longest time, in minutes, before a diaper gets one mark wetter (four marks in all)", "Через сколько минут (максимум) подгузник намокает на одно деление из четырёх")
            .defineInRange("wetEveryMaxMinutes", 7, 1, 600);
    public static final ModConfigSpec.IntValue SOGGY_DELAY = BUILDER
            .comment("Minutes without a change before the Soggy effect starts", "Через сколько минут без смены включается дебаф «Мокро»")
            .defineInRange("soggyDelayMinutes", 10, 0, 600);
    public static final ModConfigSpec.IntValue FALL_ASLEEP = BUILDER
            .comment("Seconds to fall asleep with no helpers and no tossing and turning", "За сколько секунд игрок засыпает без помощников и ворочания")
            .defineInRange("fallAsleepSeconds", 12, 1, 120);

    public static final ModConfigSpec.IntValue NANNY_CHANCE = BUILDER
            .comment("Chance, in percent, that a nanny appears near a villager (one per 48 blocks)", "Шанс в процентах, что рядом с жителем деревни появится няня (одна на 48 блоков)")
            .defineInRange("nannyChancePercent", 25, 0, 100);
    public static final ModConfigSpec.IntValue NANNY_QUESTIONS = BUILDER
            .comment("How many questions a nanny discusses in one talk", "Сколько вопросов няня обсуждает за один разговор")
            .defineInRange("nannyQuestionsPerTalk", 3, 1, 20);
    public static final ModConfigSpec.IntValue LULLABY_RADIUS = BUILDER
            .comment("How many blocks from the bed the nanny's lullaby can be heard", "За сколько блоков от кровати слышна колыбельная няни")
            .defineInRange("lullabyRadius", 12, 0, 48);
    public static final ModConfigSpec.BooleanValue NANNY_CHORES = BUILDER
            .comment("Nannies water crops and look after animals", "Поливает ли няня грядки и ухаживает ли за животными")
            .define("nannyChores", true);

    public static final ModConfigSpec.BooleanValue NANNY_ROUTINE = BUILDER
            .comment("The nannies' day: they cook breakfast, go for walks and call you to bed in the evening", "Распорядок нянь: утром готовят завтрак, днём гуляют, вечером зовут спать")
            .define("nannyRoutine", true);

    public static final ModConfigSpec.BooleanValue NANNY_GUARD = BUILDER
            .comment("Nannies draw their weapon when enemies are near", "Достаёт ли няня катану, когда рядом враги")
            .define("nannyGuard", true);
    public static final ModConfigSpec.IntValue NANNY_GUARD_RADIUS = BUILDER
            .comment("How far from herself and from the player a nanny notices enemies, in blocks", "За сколько блоков от себя и от игрока няня замечает врагов")
            .defineInRange("nannyGuardRadius", 15, 4, 48);
    public static final ModConfigSpec.IntValue NANNY_KATANA_DAMAGE = BUILDER
            .comment("Damage of the nanny's weapon", "Урон няниной катаны")
            .defineInRange("nannyKatanaDamage", 12000, 1, 1000000);
    /** Сдвиг характера сразу для всех нянь; у каждой есть и свои ползунки в разговоре. */
    public static final ModConfigSpec.IntValue[] NANNY_TRAITS = {
            trait("nannyPlayful", "playfulness", "весёлость"), trait("nannyTalkative", "talkativeness", "разговорчивость"), trait("nannyCaring", "caring", "заботливость"), trait("nannyBold", "boldness", "пафос")};
    public static final ModConfigSpec.BooleanValue SHARE_DRAWINGS = BUILDER
            .comment("A nanny who gets your drawing asks whether to show it to other kids on the mod's website. Nothing is sent until the player presses Send", "Спрашивает ли няня, показать ли подаренный рисунок другим деткам на сайте мода. Пока игрок не нажал «Отправить», ничего не уходит")
            .define("shareDrawings", true);
    public static final ModConfigSpec.BooleanValue DROWSY_EYES = BUILDER
            .comment("Eyes close while the player is drowsy", "Закрываются ли глаза во время сонливости")
            .define("drowsyEyes", true);
    public static final ModConfigSpec.BooleanValue DROWSY_STUMBLE = BUILDER
            .comment("A drowsy player stumbles", "Спотыкается ли сонный игрок")
            .define("drowsyStumble", true);

    public static final ModConfigSpec.BooleanValue NANNY_BOSSES = BUILDER
            .comment("Nannies fight bosses: the dragon, the Wither, the Warden, the Elder Guardian and bosses from other mods", "Вступается ли няня против боссов: дракона, Иссушителя, Вардена, древнего стража и боссов из других модов")
            .define("nannyBosses", true);
    public static final ModConfigSpec.IntValue NANNY_SEAL_HEALTH = BUILDER
            .comment("From this health a boss counts as huge: the nanny fights in combos down to half, then a hand comes down from heaven", "С какого здоровья босс считается огромным: до половины няня бьёт сериями, а потом падает длань с небес")
            .defineInRange("nannySealHealth", 10000, 100, Integer.MAX_VALUE);
    public static final ModConfigSpec.ConfigValue<java.util.List<? extends String>> NANNY_KIN = BUILDER
            .comment("Your own words for the family dictionary: word=kind or mod:mob=kind. Kinds: demon, demon_sister, angel, angel_sister, fallen, fallen_sister, none (not family), devil (the nanny calls all her sisters)", "Свои слова для словарика родни: слово=вид или мод:моб=вид. Виды: demon, demon_sister, angel, angel_sister, fallen, fallen_sister, none (не родня), devil (на такого няня зовёт всех сестёр)", "Например: \"gremlin=demon\", \"somemod:lady_dusk=fallen_sister\"")
            .defineListAllowEmpty("nannyKin", java.util.List.of(), () -> "gremlin=demon", o -> o instanceof String s && s.contains("="));
    public static final ModConfigSpec.BooleanValue NANNY_RESCUE = BUILDER
            .comment("Nannies save players from a deadly blow", "Спасает ли няня игрока от смертельного удара")
            .define("nannyRescue", true);
    public static final ModConfigSpec.IntValue NANNY_RESCUE_RADIUS = BUILDER
            .comment("How close a nanny must be for a deadly blow not to be deadly, in blocks", "На каком расстоянии от няни смертельный удар не смертелен")
            .defineInRange("nannyRescueRadius", 20, 1, 64);
    public static final ModConfigSpec.BooleanValue NANNY_HOUSES = BUILDER
            .comment("Build nannies' houses in new villages", "Строить ли домики нянь в новых деревнях")
            .define("nannyHouses", true);
    public static final ModConfigSpec.BooleanValue NANNY_BEDTIME = BUILDER
            .comment("Nannies call their friends to bed at night and lead them by the hand", "Зовёт ли няня друзей ночью в кроватку и ведёт ли за ручку")
            .define("nannyBedtime", true);
    public static final ModConfigSpec.BooleanValue NANNY_TIGHTS = BUILDER
            .comment("A nanny who walks with you puts tights on you in cold places", "Надевает ли няня, которая идёт за игроком, колготки в холодных местах")
            .define("nannyTights", true);
    public static final ModConfigSpec.BooleanValue COLD = BUILDER
            .comment("Players without tights get cold in cold biomes", "Мёрзнет ли игрок без колготок в холодных биомах")
            .define("coldWeather", true);
    public static final ModConfigSpec.BooleanValue PUDDLES = BUILDER
            .comment("Puddles appear in the rain", "Натекают ли лужи под дождём")
            .define("puddles", true);
    public static final ModConfigSpec.IntValue COLD_HUNGER = BUILDER
            .comment("How much food the cold takes (the whole bar is 20, one drumstick is 2)", "Сколько сытости забирает мороз (вся шкала — 20, одна ножка — 2)")
            .defineInRange("coldHunger", 5, 0, 20);
    public static final ModConfigSpec.BooleanValue BABY_POWERS = BUILDER
            .comment("Childlike abilities: soft landing, safe zone, zoomies, hiccups and giggles", "Детские способности: мягкая посадка, «я в домике», бесилки, икота и хихикалка")
            .define("babyPowers", true);
    public static final ModConfigSpec.BooleanValue DREAMS = BUILDER
            .comment("Dreams with cartoons, sheep and music", "Снятся ли мультики, овечки и музыка")
            .define("dreams", true);
    public static final ModConfigSpec.IntValue DREAM_SECONDS = BUILDER
            .comment("How long a dream lasts, in seconds", "Сколько секунд длится сон")
            .defineInRange("dreamSeconds", 20, 5, 120);
    public static final ModConfigSpec.BooleanValue DREAMLAND = BUILDER
            .comment("Dreams can lead to Dreamland", "Можно ли во сне попасть в Страну снов")
            .define("dreamland", true);
    public static final ModConfigSpec.IntValue DREAMLAND_CHANCE = BUILDER
            .comment("Chance, in percent, to enter Dreamland with a diaper, a pacifier, a teddy and a nanny's lullaby. Never two misses in a row", "С какой вероятностью в Страну снов пускают, когда надет подгузник, есть соска и мишка и няня поёт колыбельную, в процентах. Два раза подряд мимо не бывает")
            .defineInRange("dreamlandReadyChance", 60, 0, 100);
    public static final ModConfigSpec.IntValue DREAMLAND_SECONDS = BUILDER
            .comment("How long a dream in Dreamland lasts, in seconds", "Сколько секунд длится сон в Стране снов")
            .defineInRange("dreamlandSeconds", 240, 30, 1200);

    public static final ModConfigSpec.BooleanValue WET_ICON = BUILDER
            .comment("Show the diaper icon with its strip next to the hotbar", "Показывать ли значок подгузника с полоской рядом с хотбаром")
            .define("wetIcon", true);
    public static final ModConfigSpec.BooleanValue DIAPER_PHYSICS = BUILDER
            .comment("Diapers puff up and bounce, and the player waddles", "Пухнет ли подгузник, пружинит ли и ходит ли игрок вперевалку")
            .define("diaperPhysics", true);
    public static final ModConfigSpec.BooleanValue DIAPER_SOUNDS = BUILDER
            .comment("Diapers rustle when you walk and poof when you sit down", "Шуршит ли подгузник при ходьбе и пуфает ли при посадке")
            .define("diaperSounds", true);
    public static final ModConfigSpec.BooleanValue MOOD_ICON = BUILDER
            .comment("Show the mood icon next to the hotbar", "Показывать ли значок настроения рядом с хотбаром")
            .define("moodIcon", true);
    public static final ModConfigSpec.BooleanValue MOOD_BONUS = BUILDER
            .comment("A good mood gives bonuses: rested makes you faster, joy adds two hearts", "Даёт ли хорошее настроение бонусы: бодрость ускоряет шаг, веселье добавляет два сердечка")
            .define("moodBonus", true);

    public static final ModConfigSpec.IntValue BIRTHDAY_DAYS = BUILDER
            .comment("Game days in a year, that is, how often your birthday comes; 0 means no birthdays", "Сколько игровых дней в году, то есть как часто приходит день рождения; 0 — не праздновать")
            .defineInRange("birthdayEveryDays", 96, 0, 10000);
    public static final ModConfigSpec.BooleanValue LIVING_TEDDY = BUILDER
            .comment("A teddy you have been friends with for long comes alive at night", "Оживает ли по ночам мишка, с которым долго дружат")
            .define("livingTeddy", true);

    private static ModConfigSpec.IntValue trait(String key, String english, String name) {
        return BUILDER.comment("Shift for all nannies: " + english, "Насколько сдвинуть у всех нянь: " + name).defineInRange(key, 0, -100, 100);
    }

    public static final ModConfigSpec SPEC = BUILDER.build();

    private Config() {}
}
