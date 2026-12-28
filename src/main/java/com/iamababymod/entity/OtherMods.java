package com.iamababymod.entity;

import com.iamababymod.MyMod;
import com.iamababymod.diaper.Phrases;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Что няни знают о других модах. Ни один из них не обязателен: всё узнаётся по именам в реестре.
 * Новый босс: строка в BOSSES и фразы nanny_boss_КЛЮЧ в tools/gen_lang.py. Незнакомых больших врагов няня узнаёт сама.
 */
public final class OtherMods {
    /** Клинок няни: броня, щиты и заговоры ему не мешают. */
    static final ResourceKey<DamageType> BLADE = ResourceKey.create(Registries.DAMAGE_TYPE, MyMod.id("nanny_blade"));
    private static final TagKey<EntityType<?>> BOSS_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("c", "bosses"));
    /** Чужие плиты, на которых няня тоже готовит. */
    static final TagKey<Block> STOVES = TagKey.create(Registries.BLOCK, MyMod.id("nanny_stoves"));
    private static final float BIG = 150;

    private static final Map<String, String> BOSSES = new HashMap<>();
    /** Обычные чудища: по моду, у каждого пара фраз. */
    private static final Map<String, String> FOES = new HashMap<>();
    /** Мирные соседи: по моду, что няня о них думает. */
    private static final Map<String, String> TOPICS = new HashMap<>();
    private static final Map<String, String> CREATURES = new HashMap<>();

    static {
        bosses("cataclysm", "ender_guardian ender_guardian", "netherite_monstrosity monstrosity", "old_netherite_monstrosity monstrosity", "ignis ignis", "the_harbinger harbinger",
                "the_leviathan leviathan", "ancient_remnant remnant", "ancient_ancient_remnant remnant", "modern_remnant remnant", "maledictus maledictus", "scylla scylla",
                "ender_golem big", "amethyst_crab crab", "coralssus big", "kobolediator big", "wadjet big", "aptrgangr big", "clawdian crab", "the_prowler big");
        bosses("mowziesmobs", "ferrous_wroughtnaut wroughtnaut", "umvuthi umvuthi", "frostmaw frostmaw");
        bosses("bosses_of_mass_destruction", "lich lich", "obsidilith obsidilith", "gauntlet gauntlet", "void_blossom blossom");
        bosses("block_factorys_bosses", "infernal_dragon wings", "kraken leviathan", "sandworm worm", "yeti frostmaw", "underworld_knight knight", "pirate_captain pirate");
        bosses("mutantmonsters", "mutant_creeper mutant", "mutant_enderman mutant", "mutant_skeleton mutant", "mutant_zombie mutant");
        bosses("aquamirae", "captain_cornelia pirate", "maze_mother leviathan");
        bosses("aether", "slider slider", "valkyrie_queen valkyrie", "sun_spirit sun");
        bosses("draconicevolution", "draconic_guardian wings", "guardian_wither wither");
        bosses("deeperdarker", "stalker warden");
        bosses("undergarden", "forgotten_guardian big");
        bosses("alexsmobs", "void_worm worm", "warped_mosco mosco");
        bosses("eternal_starlight", "the_gatekeeper gatekeeper", "starlight_golem big", "lunar_monstrosity blossom");
        bosses("born_in_chaos_v1", "lord_pumpkinhead pumpkin", "lord_pumpkinhead_withouta_horse pumpkin", "sir_pumpkinhead pumpkin", "sir_pumpkinhead_without_horse pumpkin", "lord_the_headless pumpkin",
                "krampus krampus", "missioner lich", "lifestealer lich", "lifestealer_true_form lich", "supreme_bonescaller lich", "nightmare_stalker big", "fallen_chaos_knight knight");
        bosses("goety", "apostle lich");
        bosses("ars_nouveau", "wilden_boss big");
        bosses("irons_spellbooks", "dead_king lich", "fire_boss ignis");
        for (String name : ("ancient_entity the_watcher king_of_scorchers kitra ayeraco blue_ayeraco green_ayeraco pink_ayeraco purple_ayeraco red_ayeraco yellow_ayeraco white_ayeraco dramix parasecta sunstorm termasect "
                + "eternal_archer experienced_cori vamacheron karot twilight_demon densos reyvor soul_fiend hive_queen karos lady_luna quadro raglok wreck").split(" ")) {
            BOSSES.put("divinerpg:" + name, "divine");
        }
        String[] foes = {"cataclysm", "mowziesmobs", "divinerpg", "born_in_chaos_v1", "undergarden", "deeperdarker", "aether", "alexsmobs", "creeperoverhaul", "endermanoverhaul", "occultism", "goety", "eternal_starlight", "species"};
        for (String mod : foes) {
            FOES.put(mod, switch (mod) {
                case "creeperoverhaul" -> "creepers";
                case "endermanoverhaul" -> "endermen";
                case "divinerpg" -> "divine";
                case "born_in_chaos_v1", "goety", "occultism" -> "spooky";
                case "undergarden", "deeperdarker" -> "deep";
                default -> "guest";
            });
        }
        topics("create", "create");
        topics("tech", "mekanism", "mekanismgenerators", "modern_industrialization", "industrialforegoing", "ae2", "draconicevolution", "immersiveengineering", "powah", "enderio", "thermal", "pneumaticcraft");
        topics("magic", "ars_nouveau", "irons_spellbooks", "occultism", "goety", "botania");
        topics("furniture", "handcrafted", "another_furniture", "refurbished_furniture", "mcwfurnitures", "fantasyfurniture");
        topics("food", "farmersdelight", "chefsdelight", "vinery");
        CREATURES.put("cobblemon:pokemon", "critter");
        CREATURES.put("touhou_little_maid:maid", "maid");
        CREATURES.put("guardvillagers:guard", "guard");
    }

    /** Сколько раз босса уже ударили; запись исчезает вместе с ним. */
    private static final Map<Mob, Integer> STRUCK = new WeakHashMap<>();

    private OtherMods() {
    }

    private static void bosses(String mod, String... pairs) {
        for (String pair : pairs) {
            String[] parts = pair.split(" ");
            BOSSES.put(mod + ":" + parts[0], parts[1]);
        }
    }

    private static void topics(String topic, String... mods) {
        for (String mod : mods) {
            TOPICS.put(mod, topic);
        }
    }

    private static ResourceLocation id(Mob mob) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
    }

    /** Ключ фразы для босса из другого мода; «big», если няня видит его впервые; null, если это не босс. */
    @Nullable
    static String boss(Mob mob) {
        ResourceLocation id = id(mob);
        if (id.getNamespace().equals("minecraft") || id.getNamespace().equals("iamababymod")) {
            return null;
        }
        String known = boss(id);
        return known != null ? known : mob.getType().is(BOSS_TAG) || mob instanceof Enemy && mob.getMaxHealth() >= BIG ? "big" : null;
    }

    @Nullable
    public static String boss(ResourceLocation id) {
        return id.getPath().contains("mobzilla") ? "mobzilla" : BOSSES.get(id.toString());
    }

    /** Тот самый: Дьявол, Сатана, Алый Король. Из любого мода, а ещё чудовище с такой биркой. */
    static boolean devil(Mob mob) {
        if (mob.hasCustomName() && mob instanceof Enemy && Kin.devil(mob.getCustomName().getString())) {
            return true;
        }
        return "devil".equals(Kin.of(mob));
    }

    @Nullable
    static String foe(Mob mob) {
        return FOES.get(id(mob).getNamespace());
    }

    @Nullable
    public static String topic(ResourceLocation block) {
        return TOPICS.get(block.getNamespace());
    }

    /** Босс из другого мода дерётся, а не дремлет в своём храме: спящих и мирных няня не трогает. */
    static boolean awake(Mob boss) {
        return recent(boss) || boss.getTarget() != null || boss.getLastHurtByMob() instanceof Player;
    }

    /** Чей-то помощник: призванный игроком слуга или питомец. */
    /** Босс из списка; у некоторых имя висит с рождения, поэтому именная бирка тут не признак питомца. */
    static boolean listed(Mob mob) {
        return BOSSES.containsKey(id(mob).toString());
    }

    static boolean helper(Mob mob) {
        if (scp(mob) == 999) { // щекотун, он добрый
            return true;
        }
        if (mob instanceof OwnableEntity pet && pet.getOwnerUUID() != null && (pet.getOwner() == null || pet.getOwner() instanceof Player)) {
            return true;
        }
        ResourceLocation id = id(mob);
        String path = id.getPath();
        return !id.getNamespace().equals("minecraft") && (path.endsWith("_servant") || path.startsWith("summoned_") || path.contains("familiar"));
    }

    static DamageSource blade(NannyEntity nanny) {
        return nanny.damageSources().source(BLADE, nanny);
    }

    /** Когда няня последний раз била этого босса: начатое она доводит до конца, даже если он отвлёкся. */
    private static final Map<Mob, Long> FIGHTS = new WeakHashMap<>();

    /** Для автотестов: свой порог запечатывания, 0 значит из настроек. */
    public static int sealForTest;

    static void fighting(Mob boss) {
        FIGHTS.put(boss, boss.level().getGameTime());
    }

    static boolean recent(Mob boss) {
        Long when = FIGHTS.get(boss);
        return when != null && boss.level().getGameTime() - when < 200;
    }

    /** Удар, после которого у босса остаётся ровно left здоровья. Босс может срезать урон или не заметить его, поэтому остаток проверяется. */
    static void strike(NannyEntity nanny, Mob boss, float left) {
        STRUCK.merge(boss, 1, Integer::sum);
        float before = boss.getHealth();
        boss.invulnerableTime = 0;
        if (boss instanceof EnderDragon dragon) { // дракону вредят только игроки и взрывы, а умирает он особенно, поэтому последний удар настоящий
            dragon.hurt(dragon.head, nanny.damageSources().explosion(nanny, nanny), left <= 0 ? Float.MAX_VALUE : 1);
            if (left > 0 && dragon.getHealth() > left) {
                dragon.setHealth(left);
            }
            return;
        }
        DamageSource source = blade(nanny);
        boss.hurt(source, left <= 0 ? Float.MAX_VALUE : Math.max(0.1F, before - left));
        // Алый Король из SCP Unleashed теряет за удар не больше 1,25% здоровья, поэтому бьём, пока поддаётся
        for (int i = 0; i < 200 && boss.isAlive() && boss.getHealth() > left; i++) {
            float now = boss.getHealth();
            boss.setHealth(left);
            if (boss.getHealth() >= now) {
                break;
            }
        }
        if (left <= 0 && boss.isDeadOrDying() && !boss.isRemoved() && boss.deathTime == 0) {
            boss.die(source); // второй раз уже упавшего игра не считает
        }
    }

    /** Обычный взмах. Иной моб из мода не замечает никакого урона, кроме своего особенного (каменного ангела берёт только кирка), тогда здоровье убавляется напрямую. */
    static void cut(NannyEntity nanny, Mob mob, float damage) {
        float before = mob.getHealth();
        DamageSource source = blade(nanny);
        mob.hurt(source, damage);
        if (mob.isAlive() && mob.getHealth() >= before && !id(mob).getNamespace().equals("minecraft")) {
            mob.setHealth(before - damage);
            if (mob.isDeadOrDying() && !mob.isRemoved() && mob.deathTime == 0) {
                mob.die(source);
            }
        }
    }

    // ---- Родня, SCP и финальные боссы ----

    private static final Pattern SCP = Pattern.compile("scp_?(\\d+)");
    /** Объекты, у которых класс правда «Кетер». */
    private static final Set<Integer> KETER = Set.of(17, 35, 58, 76, 106, 610, 682, 939);
    private static final Set<String> LAST = Set.of("minecraft:ender_dragon", "minecraft:wither", "draconicevolution:draconic_guardian", "aether:sun_spirit", "goety:apostle", "eternal_starlight:lunar_monstrosity", "divinerpg:wreck", "divinerpg:raglok", "divinerpg:karos", "divinerpg:quadro");

    /** Номер объекта SCP из любого мода; -1, если это не он. */
    static int scp(Mob mob) {
        return scp(id(mob));
    }

    public static int scp(ResourceLocation id) {
        Matcher m = SCP.matcher(id.getPath());
        return id.getNamespace().equals("minecraft") || !m.find() || m.group(1).length() > 5 ? -1 : Integer.parseInt(m.group(1));
    }

    /** Кому няня говорит что-то особенное: родне из словарика Kin и всем, кого назвали как Кетер. */
    @Nullable
    static String special(NannyEntity nanny, Mob mob) {
        String number = numbered(id(mob), nanny.isKeter());
        return number != null ? number : devil(mob) ? "devil" : Kin.of(mob);
    }

    @Nullable
    public static String numbered(ResourceLocation id, boolean keter) {
        int scp = scp(id);
        return scp < 0 ? null : !keter ? "scp" : KETER.contains(scp) ? "scp_keter" : "scp_other";
    }

    static boolean last(Mob mob) {
        ResourceLocation id = id(mob);
        return LAST.contains(id.toString()) || id.getPath().contains("mobzilla");
    }

    /** Босс из другого мода что-то сказал игроку: ближайшая няня отвечает. Раз в восемь секунд, чтобы не спорили без конца. */
    public static void bossSaid(ServerPlayer player) {
        long now = player.level().getGameTime(), before = player.getPersistentData().getLong("mymod_reply");
        if (now >= before && now - before < 160 && before != 0) {
            return;
        }
        var box = player.getBoundingBox().inflate(32);
        Mob boss = player.level().getEntitiesOfClass(Mob.class, box, m -> m.isAlive() && boss(m) != null).stream().min(java.util.Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
        NannyEntity nanny = player.level().getEntitiesOfClass(NannyEntity.class, box, n -> n.isAlive() && !n.isAngryAt(player)).stream().min(java.util.Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
        if (boss == null || nanny == null) {
            return;
        }
        player.getPersistentData().putLong("mymod_reply", now);
        String kin = special(nanny, boss), key = "nanny_reply_" + boss(boss);
        if (!Phrases.COUNTS.containsKey(key)) {
            key = kin == null || kin.startsWith("scp") ? "nanny_reply" : kin.equals("brother") ? "nanny_reply_brother" : "nanny_reply_family";
        }
        nanny.replyLater(player, key, boss.getType().getDescription());
    }

    /** Клиент заметил в чате слова босса. Верить на слово незачем: сервер сам проверяет, есть ли он рядом. */
    public record BossSaid() implements CustomPacketPayload {
        public static final Type<BossSaid> TYPE = new Type<>(MyMod.id("boss_said"));
        public static final StreamCodec<io.netty.buffer.ByteBuf, BossSaid> STREAM_CODEC = StreamCodec.unit(new BossSaid());

        public void handle(net.neoforged.neoforge.network.handling.IPayloadContext context) {
            if (context.player() instanceof ServerPlayer player) {
                bossSaid(player);
            }
        }

        @Override
        public Type<BossSaid> type() {
            return TYPE;
        }
    }

    private static final Pattern SPEECH = Pattern.compile("^message\\.(?!iamababymod)[a-z0-9_]+\\..+|^gui\\.[a-z0-9_]+\\..*(dialog|line\\d|\\.dead).*|.*defeat_message$|.*\\.(boss_?chat|speech|taunt)\\..*");

    /** Похоже ли сообщение на реплику персонажа другого мода. */
    public static boolean speech(net.minecraft.network.chat.Component text) {
        if (text.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents words) {
            if (SPEECH.matcher(words.getKey()).matches()) {
                return true;
            }
            for (Object arg : words.getArgs()) {
                if (arg instanceof net.minecraft.network.chat.Component inner && speech(inner)) {
                    return true;
                }
            }
        }
        return text.getSiblings().stream().anyMatch(OtherMods::speech);
    }

    public static int struck(Mob mob) {
        return STRUCK.getOrDefault(mob, 0);
    }

    public static java.util.Set<String> ids() {
        return new java.util.TreeSet<>(BOSSES.keySet());
    }

    /** Все ключи фраз, которые здесь могут понадобиться. */
    public static java.util.Set<String> keys() {
        java.util.Set<String> keys = new java.util.TreeSet<>();
        BOSSES.values().forEach(k -> keys.add("nanny_boss_" + k));
        FOES.values().forEach(k -> keys.add("nanny_foe_" + k));
        TOPICS.values().forEach(k -> keys.add("mods_" + k));
        CREATURES.values().forEach(k -> keys.add("mods_" + k));
        keys.add("nanny_boss_big");
        keys.add("nanny_boss_mobzilla");
        for (String scp : new String[] {"scp", "scp_keter", "scp_other"}) {
            keys.add("nanny_boss_" + scp);
        }
        for (String kin : Kin.KINDS) {
            keys.add("nanny_boss_" + kin);
            keys.add("nanny_bye_" + kin);
        }
        Kin.GREETED.forEach(kin -> keys.add("mods_kin_" + kin));
        for (NannyStyle style : NannyStyle.values()) {
            keys.add("nanny_war_" + style.id());
        }
        for (String line : "call go hit1 hit2 hit3 chorus1 chorus2 chorus3 strike bye".split(" ")) {
            keys.add("nanny_war_" + line);
        }
        keys.addAll(java.util.List.of("nanny_douse", "nanny_hush", "nanny_hush_pacifier", "nanny_naughty_brother", "nanny_naughty_sister", "nanny_reply", "nanny_reply_family", "nanny_final_1", "nanny_final_2", "nanny_final_3", "nanny_final_done"));
        return keys;
    }

    private static final String SEEN = "mymod_mods";
    private static final int LOOK_EVERY = 200, PAUSE = 12000, AGAIN = 3 * 24000;

    /** Рядом чужой механизм, волшебство или мебель: няня смотрит туда и говорит, что думает. О каждом не чаще раза в три дня. */
    static void look(NannyEntity nanny) {
        if (NannyRoutine.quiet || (nanny.tickCount + nanny.getId()) % LOOK_EVERY != 0 || !nanny.isFree()) {
            return;
        }
        ServerLevel level = (ServerLevel) nanny.level();
        ServerPlayer friend = level.getNearestPlayer(nanny, 10) instanceof ServerPlayer p && !p.isSpectator() && !p.isSleeping() && !nanny.isAngryAt(p) ? p : null;
        if (friend == null) {
            return;
        }
        CompoundTag seen = friend.getPersistentData().getCompound(SEEN);
        long now = level.getGameTime();
        if (hush(nanny, friend, seen, now)) {
            return;
        }
        if (fresh(seen, "kin", now, 1200)) { // мирная родня: поздороваться, даже если только что болтали о мебели
            for (Mob mob : level.getEntitiesOfClass(Mob.class, nanny.getBoundingBox().inflate(12), m -> m.isAlive() && nanny.hasLineOfSight(m))) {
                if (dozing(nanny, mob)) {
                    continue;
                }
                String kin = Kin.of(mob);
                kin = "devil".equals(kin) ? "brother" : kin; // пришёл мирно, значит, просто братик
                if (kin != null && Kin.GREETED.contains(kin) && mob.getTarget() == null && !nanny.sees(mob) && fresh(seen, id(mob).toString(), now, AGAIN)) {
                    seen.putLong("kin", now);
                    seen.putLong(id(mob).toString(), now);
                    friend.getPersistentData().put(SEEN, seen);
                    nanny.sayRandom(friend, "mods_kin_" + kin, mob.getType().getDescription());
                    nanny.getLookControl().setLookAt(mob, 30, 30);
                    nanny.act(NannyEntity.Action.WAVE, 40);
                    return;
                }
            }
        }
        if (!fresh(seen, "any", now, PAUSE)) {
            return;
        }
        for (Mob mob : level.getEntitiesOfClass(Mob.class, nanny.getBoundingBox().inflate(8))) {
            String topic = CREATURES.get(id(mob).toString());
            if (topic != null && fresh(seen, topic, now, AGAIN)) {
                tell(nanny, friend, seen, topic, now);
                nanny.getLookControl().setLookAt(mob, 30, 30);
                return;
            }
        }
        BlockPos at = nanny.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-6, -2, -6), at.offset(6, 3, 6))) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) {
                continue;
            }
            String topic = topic(BuiltInRegistries.BLOCK.getKey(state.getBlock()));
            if (topic != null && (state.hasBlockEntity() || topic.equals("furniture") || topic.equals("food")) && fresh(seen, topic, now, AGAIN)) {
                tell(nanny, friend, seen, topic, now);
                nanny.getLookControl().setLookAt(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 30, 30);
                return;
            }
        }
    }

    /** Самый страшный братик рядом, но спит: его никто не трогал, и он никого не заметил. */
    private static boolean dozing(NannyEntity nanny, Mob mob) {
        return mob instanceof Enemy && mob.isAlive() && devil(mob) && mob.getTarget() == null && !nanny.sees(mob);
    }

    /** Шёпотом просит малыша не шуметь. Не чаще раза в десять минут. */
    public static boolean hush(NannyEntity nanny, ServerPlayer friend, CompoundTag seen, long now) {
        if (!fresh(seen, "hush", now, PAUSE)) {
            return false;
        }
        for (Mob mob : nanny.level().getEntitiesOfClass(Mob.class, nanny.getBoundingBox().inflate(24), m -> dozing(nanny, m) && (nanny.hasLineOfSight(m) || friend.hasLineOfSight(m)))) {
            seen.putLong("hush", now);
            friend.getPersistentData().put(SEEN, seen);
            nanny.sayRandom(friend, com.iamababymod.diaper.DiaperLogic.data(friend).pacifier ? "nanny_hush_pacifier" : "nanny_hush");
            nanny.getLookControl().setLookAt(friend, 30, 30);
            nanny.act(NannyEntity.Action.WHISPER, 60);
            return true;
        }
        return false;
    }

    /** Няня недавно уже знакомила игрока с такой роднёй. */
    static boolean met(ServerPlayer player, Mob mob) {
        return !fresh(player.getPersistentData().getCompound(SEEN), id(mob).toString(), player.level().getGameTime(), AGAIN);
    }

    private static boolean fresh(CompoundTag seen, String topic, long now, long pause) {
        long last = seen.getLong(topic);
        return !seen.contains(topic) || now < last || now - last >= pause;
    }

    private static void tell(NannyEntity nanny, ServerPlayer friend, CompoundTag seen, String topic, long now) {
        seen.putLong("any", now);
        seen.putLong(topic, now);
        friend.getPersistentData().put(SEEN, seen);
        nanny.sayRandom(friend, "mods_" + topic);
    }
}
