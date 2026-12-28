package com.iamababymod.entity;

import com.iamababymod.Config;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

/**
 * Словарик няниной родни: по словам в названии угадывает демонов, ангелов, падших и старшие арканы из любого мода.
 * Сначала смотрит имя в реестре, потом теги, потом подпись на языке игры. Если пол не понять, это братик.
 * Свои слова добавляются в настройке nannyKin.
 */
public final class Kin {
    /** Все виды: на каждый есть фразы nanny_boss_ВИД и nanny_bye_ВИД. */
    public static final List<String> KINDS = List.of("brother", "sister", "angel", "angel_sister", "fallen", "fallen_sister", "arcana_brother", "arcana_sister", "weeping", "devil");
    /** С этими няня здоровается, даже когда они мирные: фразы mods_kin_ВИД. */
    public static final List<String> GREETED = KINDS.subList(0, 6);

    private static final String[] DEMON = {"demon", "daemon", "devil", "fiend", "incub", "succub", "archdemon", "hellspawn", "tiefling", "afrit", "ifrit", "efreet", "marid", "djinn", "asmode", "baphomet", "beelzebub", "mephisto", "belial", "abaddon", "lilith",
            "демон", "архидемон", "дьявол", "суккуб", "инкуб", "ифрит", "африт", "марид", "джинн", "бесён", "бесен", "чертён", "чертен"};
    private static final Set<String> DEMON_WHOLE = Set.of("imp", "imps", "oni", "baal", "бес", "чёрт", "черт", "имп");
    private static final String[] ANGEL = {"angel", "archangel", "seraph", "cherub", "valkyrie", "metatron", "uriel", "azrael", "ангел", "архангел", "серафим", "херувим", "валькири"};
    private static final String[] FALLEN = {"lucifer", "samael", "azazel", "nephil", "люцифер", "нефилим"};
    /** Слова, после которых это уже не родня: рыбы, звери, охотники на демонов и их поклонники. */
    private static final String[] NOT_KIN = {"fish", "shark", "manta", "ray", "tasmanian", "dust", "thorny", "hunter", "slayer", "killer", "cultist", "worshipper", "summoner", "рыба", "акула", "скат", "тасманский", "охотник", "убийца", "культист"};
    /** Те самые. Только имя целиком: пыльный дьявол или рыцарь Сатаны сюда не попадают. */
    private static final Pattern DEVIL = Pattern.compile("(devil|satan|satanas|shaitan|iblis|antichrist|diablo|(scarlet|crimson) king|(devil|satan) king|king satan|lord satan|king of hell|prince of darkness|((king|lord) )?lucifer( morningstar)?"
            + "|дьявол|сатана|шайтан|иблис|антихрист|диабло|(алый|багровый) король|король ада|владыка ада|князь тьмы|((король|владыка) )?люцифер)");
    private static final Pattern NOT_ROOT = Pattern.compile("angel(ica|fish).*|demonstr.*|demonolog.*|демонстр.*|демонолог.*|ангелика");
    private static final Set<String> WOMAN = Set.of("queen", "lady", "maiden", "maid", "girl", "woman", "female", "princess", "empress", "mother", "mistress", "goddess", "wife", "sister", "daughter", "witch", "nun", "bride", "she", "lilith",
            "королева", "леди", "дева", "девушка", "девочка", "женщина", "принцесса", "мать", "госпожа", "богиня", "жена", "сестра", "дочь", "ведьма", "невеста", "владычица", "лилит", "падшая");
    private static final Pattern WOMAN_ROOT = Pattern.compile("succub.*|суккуб.*|valkyrie.*|валькири.*|(arch)?(demon|daemon|devil|angel).*ess(es)?|(архи?)?(демон|дьявол|ангел).*(ица|есса)");
    private static final Pattern TAG = Pattern.compile("(demon|daemon|devil|fiend|angel|archangel|fallen_angel|seraph|cherub|valkyrie)s?|seraphim|cherubim|succub(us|i)|incub(us|i)");
    // старшие арканы: имя целиком, иначе рак-отшельник и императорский пингвин тоже станут роднёй
    private static final Pattern ARCANA_SISTER = Pattern.compile("^(the_)?(lunar_monstrosity|empress|(high_)?priestess|justice|temperance|moon|moon_spirit|moon_goddess)(_boss)?$"),
            ARCANA_BROTHER = Pattern.compile("^(the_)?(death|grim_reaper|reaper|emperor|hierophant|magician|hermit|hanged_man|chariot|fool|judgement)(_boss)?$");

    private Kin() {
    }

    @Nullable
    static String of(Mob mob) {
        var type = mob.getType();
        return of(BuiltInRegistries.ENTITY_TYPE.getKey(type), type.getDescription().getString(), type.builtInRegistryHolder().tags().map(t -> t.location().getPath()).toList());
    }

    @Nullable
    public static String of(ResourceLocation id, String name, List<String> tags) {
        if (id.getNamespace().equals("minecraft") || id.getNamespace().equals("iamababymod")) {
            return null;
        }
        String path = id.getPath();
        List<String> words = words(path), signed = words(name), all = new ArrayList<>(words);
        all.addAll(signed);
        for (String line : Config.NANNY_KIN.get()) { // своё слово главнее словарика
            String[] pair = line.toLowerCase(Locale.ROOT).split("=");
            if (pair.length == 2 && (pair[0].strip().equals(id.toString()) || all.contains(pair[0].strip()))) {
                String kind = kind(pair[1].strip());
                return kind == null || KINDS.contains(kind) ? kind : null;
            }
        }
        if (devil(path) || devil(name)) {
            return "devil";
        }
        if (path.contains("weeping_angel")) {
            return "weeping";
        }
        String blood = blood(words);
        if (blood == null && all.stream().noneMatch(w -> Arrays.asList(NOT_KIN).contains(w))) {
            for (String tag : tags) {
                String last = tag.substring(tag.lastIndexOf('/') + 1);
                blood = blood != null || !TAG.matcher(last).matches() ? blood : blood(words(last));
            }
            blood = blood == null ? blood(signed) : blood;
        }
        if (blood != null) {
            boolean sister = all.stream().anyMatch(w -> WOMAN.contains(w) || WOMAN_ROOT.matcher(w).matches()) && all.stream().noneMatch(w -> w.startsWith("incub") || w.equals("husband"));
            return blood.equals("demon") ? sister ? "sister" : "brother" : sister ? blood + "_sister" : blood;
        }
        return ARCANA_SISTER.matcher(path).find() ? "arcana_sister" : ARCANA_BROTHER.matcher(path).find() ? "arcana_brother" : null;
    }

    /** Имя целиком, не считая «the», «boss» и номеров. */
    static boolean devil(String name) {
        return DEVIL.matcher(String.join(" ", words(name).stream().filter(w -> !java.util.Set.of("the", "boss", "scp", "entity").contains(w)).toList())).matches();
    }

    /** Как вид пишут в настройке: devil, demon, demon_sister, angel, angel_sister, fallen, fallen_sister, none. */
    @Nullable
    private static String kind(String written) {
        return switch (written) {
            case "demon" -> "brother";
            case "demon_sister" -> "sister";
            case "none" -> null;
            default -> written;
        };
    }

    private static List<String> words(String text) {
        return Arrays.stream(text.toLowerCase(Locale.ROOT).split("[^\\p{L}]+")).filter(w -> !w.isEmpty()).toList();
    }

    @Nullable
    private static String blood(List<String> words) {
        for (String word : words) {
            if (Arrays.asList(NOT_KIN).contains(word) || NOT_ROOT.matcher(word).matches()) {
                return null;
            }
        }
        boolean angel = has(words, ANGEL), fallen = words.stream().anyMatch(w -> w.equals("fallen") || w.startsWith("падш"));
        if (has(words, FALLEN) || fallen && (angel || words.stream().allMatch(w -> Set.of("the", "fallen", "one", "boss").contains(w) || w.startsWith("падш")))) {
            return "fallen";
        }
        return has(words, DEMON) || words.stream().anyMatch(DEMON_WHOLE::contains) ? "demon" : angel ? "angel" : null;
    }

    /** Корень в начале слова или в конце: gundevil тоже родня. */
    private static boolean has(List<String> words, String[] roots) {
        return words.stream().anyMatch(w -> Arrays.stream(roots).anyMatch(r -> w.startsWith(r) || w.endsWith(r)));
    }
}
