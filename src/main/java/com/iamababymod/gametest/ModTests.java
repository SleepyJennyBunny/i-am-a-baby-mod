package com.iamababymod.gametest;

import com.iamababymod.block.CozyBlock;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import com.mojang.authlib.GameProfile;
import com.iamababymod.Config;
import com.iamababymod.MyMod;
import com.iamababymod.block.DiaperPackBlock;
import com.iamababymod.block.DiaperPackBlockEntity;
import com.iamababymod.diaper.DiaperData;
import com.iamababymod.diaper.DiaperDesign;
import com.iamababymod.diaper.DiaperDesign.Pattern;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.PacifierLogic;
import com.iamababymod.diaper.SleepLogic;
import com.iamababymod.entity.NannyEntity;
import com.iamababymod.entity.NannySpawner;
import com.iamababymod.item.DiaperPackItem;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.ComposterBlock;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Проверки серверной логики: gradlew runGameTestServer. */
@GameTestHolder(MyMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class ModTests {
    private static final String FLOOR = "floor";
    private static final int PINK = 0xF38BAA;

    /** Всё, что лежало в мирах под именем mymod, узнаётся и под новым. */
    @GameTest(template = FLOOR, batch = "old_names")   // отдельно: иначе хозяйственная няня попадает по соседству с общим боем сестёр
    public static void oldNames(GameTestHelper h) {
        int count = 0;
        for (var registry : List.of(net.minecraft.core.registries.BuiltInRegistries.ITEM, net.minecraft.core.registries.BuiltInRegistries.BLOCK,
                net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE, net.minecraft.core.registries.BuiltInRegistries.BLOCK_ENTITY_TYPE,
                net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT, net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_TYPE,
                net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT, net.neoforged.neoforge.registries.NeoForgeRegistries.ATTACHMENT_TYPES)) {
            for (net.minecraft.resources.ResourceLocation id : registry.keySet()) {
                if (id.getNamespace().equals(MyMod.MOD_ID)) {
                    var old = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("mymod", id.getPath());
                    h.assertTrue(registry.get(old) == registry.get(id), "забыто старое имя " + old);
                    count++;
                }
            }
        }
        h.assertTrue(count > 200, "мало записей: " + count);

        var chest = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("mymod", "chests/nanny_house"));
        h.assertTrue(h.getLevel().getServer().reloadableRegistries().getLootTable(chest) != net.minecraft.world.level.storage.loot.LootTable.EMPTY, "бочка из старого домика пуста");
        for (String biome : com.iamababymod.entity.NannyHouses.BIOMES) {
            h.assertTrue(h.getLevel().getStructureManager().get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("mymod", "village/nanny_house_" + biome)).isPresent(), "нет старого домика " + biome);
        }

        CompoundTag item = new CompoundTag(), components = new CompoundTag();
        item.putString("id", "mymod:diaper_pack");
        item.putInt("count", 1);
        components.putInt("mymod:diaper_count", 5);
        item.put("components", components);
        ItemStack stack = ItemStack.parse(h.getLevel().registryAccess(), item).orElse(ItemStack.EMPTY);
        h.assertTrue(stack.getItem() instanceof DiaperPackItem && stack.getOrDefault(MyMod.DIAPER_COUNT.get(), 0) == 5, "пачка из старого мира не прочиталась");

        CompoundTag player = new CompoundTag();
        player.putString("Dimension", "mymod:dreamland");
        player.putString("Name", "{\"translate\":\"nanny.mymod.name.3\"}");
        player.putString("Other", "notmymod:thing");
        CompoundTag kept = new CompoundTag();
        kept.putInt("mymod_dream_toys", 7);
        kept.put("mymod:diaper", new CompoundTag());
        player.put("Kept", kept);
        h.assertTrue(com.iamababymod.Legacy.rewrite(player) && !com.iamababymod.Legacy.rewrite(player), "переписывание не с первого раза");
        h.assertTrue(player.getString("Dimension").equals("iamababymod:dreamland") && player.getString("Name").contains("nanny.iamababymod.name.3")
                && player.getString("Other").equals("notmymod:thing") && kept.getInt("mymod_dream_toys") == 7 && kept.contains("iamababymod:diaper"), "переписано не то: " + player);
        h.succeed();
    }

    private static ServerPlayer player(GameTestHelper h) {
        ServerPlayer p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "tester"));
        p.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 1, 3.5)));
        return p;
    }

    /** Настоящий игрок с пустым соединением: FakePlayer не умеет садиться и телепортироваться. */
    static {
        com.iamababymod.entity.NannyRoutine.quiet = net.neoforged.neoforge.gametest.GameTestHooks.isGametestServer();
    }

    private static ServerPlayer realPlayer(GameTestHelper h) {
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "rider"), false);
        var server = h.getLevel().getServer();
        ServerPlayer p = new ServerPlayer(server, h.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        net.neoforged.neoforge.network.registration.NetworkRegistry.configureMockConnection(connection);
        server.getPlayerList().placeNewPlayer(connection, p, cookie);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.getInventory().clearContent();
        p.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 1, 3.5)));
        return p;
    }

    private static int has(ServerPlayer p, ItemLike item) {
        return p.getInventory().countItem(item.asItem());
    }

    private static ItemStack dyed(ItemLike item, int color) {
        return DiaperDesign.withColor(new ItemStack(item), color);
    }

    private static void click(GameTestHelper h, BlockPos pos, ServerPlayer p, ItemStack held) {
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        h.useBlock(pos, p);
    }

    private static ItemStack find(ServerPlayer p, ItemLike item) {
        return p.getInventory().items.stream().filter(s -> s.is(item.asItem())).findFirst().orElse(ItemStack.EMPTY);
    }

    @GameTest(template = FLOOR)
    public static void diaperCycle(GameTestHelper h) {
        ServerPlayer p = player(h);
        DiaperData d = DiaperLogic.data(p);
        ItemStack stack = dyed(MyMod.DIAPER, PINK).copyWithCount(3);
        h.assertTrue(DiaperLogic.applyDiaper(p, p, stack) && d.worn && !d.used && d.color == PINK && stack.getCount() == 2, "надеть");
        int min = Config.USE_INTERVAL_MIN.get() * DiaperLogic.MINUTE * 3 / 2, max = Config.USE_INTERVAL_MAX.get() * DiaperLogic.MINUTE * 3 / 2;
        h.assertTrue(d.ticksUntilUse >= min && d.ticksUntilUse <= max, "таймер в диапазоне");
        h.assertTrue(!DiaperLogic.applyDiaper(p, p, stack) && stack.getCount() == 2, "чистый не тратится");
        int wait = d.ticksUntilUse;
        for (int i = 0; i < wait - 1; i++) DiaperLogic.tick(p);
        h.assertTrue(!d.used, "рано");
        DiaperLogic.tick(p);
        h.assertTrue(d.used, "использован вовремя");
        int delay = Config.SOGGY_DELAY.get() * DiaperLogic.MINUTE * 2;
        for (int i = 0; i < delay - 1; i++) DiaperLogic.tick(p);
        h.assertTrue(!p.hasEffect(MyMod.SOGGY), "дебаф не раньше срока");
        DiaperLogic.tick(p);
        h.assertTrue(p.hasEffect(MyMod.SOGGY) && p.getMaxHealth() == 16, "Мокро: -4 здоровья");
        ServerPlayer friend = player(h);
        h.assertTrue(DiaperLogic.applyDiaper(friend, p, new ItemStack(MyMod.DIAPER.get())), "смена другим игроком");
        h.assertTrue(!d.used && d.color == DiaperData.WHITE && !p.hasEffect(MyMod.SOGGY) && p.getMaxHealth() == 20, "дебаф снят");
        h.assertTrue(DiaperDesign.colorOf(find(friend, MyMod.USED_DIAPER)) == PINK && has(p, MyMod.USED_DIAPER) == 0, "использованный у того, кто менял");
        h.succeed();
    }

    @GameTest(template = FLOOR)
    public static void dataSurvivesSaving(GameTestHelper h) {
        DiaperData d = new DiaperData();
        d.worn = d.used = d.pacifier = true;
        d.color = PINK;
        d.ticksSinceUsed = 77;
        d.pacifierColor = 5;
        DiaperData copy = DiaperData.CODEC.parse(NbtOps.INSTANCE, DiaperData.CODEC.encodeStart(NbtOps.INSTANCE, d).getOrThrow()).getOrThrow();
        h.assertTrue(copy.worn && copy.used && copy.pacifier && copy.color == PINK && copy.ticksSinceUsed == 77 && copy.pacifierColor == 5, "данные сохраняются");
        h.succeed();
    }

    @GameTest(template = FLOOR)
    public static void bottle(GameTestHelper h) {
        ServerPlayer p = player(h);
        DiaperLogic.applyDiaper(p, p, new ItemStack(MyMod.DIAPER.get()));
        DiaperData d = DiaperLogic.data(p);
        d.ticksUntilUse = 10000;
        p.getFoodData().setFoodLevel(10);
        ItemStack left = MyMod.BABY_BOTTLE.get().finishUsingItem(new ItemStack(MyMod.BABY_BOTTLE.get()), h.getLevel(), p);
        h.assertTrue(left.is(MyMod.EMPTY_BABY_BOTTLE) && p.getFoodData().getFoodLevel() == 13 && p.hasEffect(MyMod.DROWSY), "сытость, сонливость, пустая");
        h.assertTrue(d.ticksUntilUse == 10000 - 3600, "на 3 минуты раньше");
        DiaperLogic.onDrink(p);
        DiaperLogic.onDrink(p);
        h.assertTrue(d.ticksUntilUse == 100, "не меньше 5 секунд");
        h.succeed();
    }

    @GameTest(template = FLOOR)
    public static void pacifier(GameTestHelper h) {
        ServerPlayer p = player(h);
        DiaperData d = DiaperLogic.data(p);
        PacifierLogic.putIn(p, dyed(MyMod.PACIFIER, PINK));
        h.assertTrue(d.pacifier && d.pacifierColor == PINK, "взять");
        PacifierLogic.putIn(p, new ItemStack(MyMod.PACIFIER.get()));
        h.assertTrue(d.pacifierColor == -1 && DiaperDesign.colorOf(find(p, MyMod.PACIFIER)) == PINK, "старая вернулась");
        p.getInventory().clearContent();
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD));
        p.getFoodData().setFoodLevel(5);
        p.startUsingItem(InteractionHand.MAIN_HAND);
        h.assertTrue(!d.pacifier && has(p, MyMod.PACIFIER) == 1, "выскочила при еде");
        h.succeed();
    }

    /** Сколько тиков до сна; -1, если не уснул за 5 минут. */
    private static int fallAsleep(ServerPlayer p) {
        for (int i = 1; i <= 6000; i++) {
            SleepLogic.serverTick(p);
            if (DiaperLogic.data(p).asleep) return i;
        }
        return -1;
    }

    @GameTest(template = FLOOR)
    public static void sleep(GameTestHelper h) {
        ServerPlayer p = player(h);
        DiaperData d = DiaperLogic.data(p);
        BlockPos bed = h.absolutePos(new BlockPos(3, 2, 3));
        p.startSleeping(bed);
        int plain = fallAsleep(p);
        h.assertTrue(plain == -1 || plain >= 239, "без помощников не быстрее 12 секунд: " + plain);
        p.stopSleeping();
        SleepLogic.serverTick(p);
        h.assertTrue(!d.asleep && d.calm == 0, "встал — всё с нуля");
        d.pacifier = true;
        DiaperLogic.onDrink(p);
        p.startSleeping(bed);
        int helped = fallAsleep(p);
        h.assertTrue(helped >= 47 && helped <= 50, "соска и сонливость: ×5, вышло " + helped);
        p.removeAllEffects();
        d.pacifier = false;
        d.nannyNear = false;
        float base = SleepLogic.calmPerTick(p, d);
        d.teddyNear = d.lampNear = true;
        h.assertTrue(Math.abs(SleepLogic.calmPerTick(p, d) / base - 1.56F) < 0.001F, "мишка и ночник помогают");
        d.teddyNear = d.lampNear = false;
        d.worn = d.used = true;
        h.assertTrue(Math.abs(SleepLogic.calmPerTick(p, d) / base - 0.3F) < 0.001F && SleepLogic.tossChance(p, d) == 0.7F, "мокрый мешает");
        p.stopSleeping();
        h.succeed();
    }

    @GameTest(template = FLOOR)
    public static void packBlock(GameTestHelper h) {
        BlockPos pos = new BlockPos(3, 1, 3), abs = h.absolutePos(pos);
        ServerPlayer p = player(h);
        ItemStack item = dyed(MyMod.DIAPER_PACK, PINK);
        item.set(MyMod.DIAPER_COUNT, 15);
        h.setBlock(pos, MyMod.PACK_BLOCK.get());
        DiaperPackBlockEntity pack = h.getBlockEntity(pos);
        pack.applyComponentsFromItemStack(item);
        h.assertTrue(pack.getCount() == 15 && pack.getColor() == PINK, "предмет -> блок");
        click(h, pos, p, ItemStack.EMPTY);
        h.assertTrue(pack.getCount() == 14 && DiaperDesign.colorOf(find(p, MyMod.DIAPER)) == PINK, "взять");
        p.getInventory().clearContent();
        for (int i = 0; i < 3; i++) click(h, pos, p, dyed(MyMod.DIAPER, PINK));
        h.assertTrue(pack.getCount() == 16, "не больше 16");
        p.getInventory().clearContent();
        pack.setCount(5);
        click(h, pos, p, new ItemStack(MyMod.DIAPER.get()));
        h.assertTrue(pack.getCount() == 5, "другой цвет не кладётся");
        BlockState looks = h.getLevel().getBlockState(abs);
        h.assertTrue(looks.getValue(DiaperPackBlock.FILL) == 2 && looks.getValue(DiaperPackBlock.PATTERN) == Pattern.HEARTS, "вид пачки: " + looks);
        h.getLevel().destroyBlock(abs, true);
        List<ItemEntity> drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(abs).inflate(2));
        h.assertTrue(drops.size() == 1 && DiaperPackItem.count(drops.getFirst().getItem()) == 5
                && DiaperDesign.colorOf(drops.getFirst().getItem()) == PINK, "блок -> предмет: " + drops);
        h.setBlock(pos, MyMod.PACK_BLOCK.get());
        p.getInventory().clearContent();
        for (int i = 0; i < 8; i++) {
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            click(h, pos, p, ItemStack.EMPTY);
        }
        h.assertBlockNotPresent(MyMod.PACK_BLOCK.get(), pos);
        h.succeed();
    }

    @GameTest(template = FLOOR)
    public static void packItem(GameTestHelper h) {
        ServerPlayer p = player(h);
        ItemStack pack = new ItemStack(MyMod.DIAPER_PACK.get());
        p.setItemInHand(InteractionHand.MAIN_HAND, pack);
        for (int i = 0; i < 7; i++) MyMod.DIAPER_PACK.get().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(DiaperPackItem.count(pack) == 1 && has(p, MyMod.DIAPER) == 7, "достать из предмета");
        MyMod.DIAPER_PACK.get().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(pack.isEmpty() && has(p, MyMod.DIAPER) == 8, "пустая пачка исчезла");
        h.succeed();
    }

    private static ItemStack craft(GameTestHelper h, int w, int ht, ItemStack... items) {
        CraftingInput in = CraftingInput.of(w, ht, List.of(items));
        return h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, in, h.getLevel())
                .map(r -> r.value().assemble(in, h.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
    }

    private static ItemStack[] stacks(Item... items) {
        return Stream.of(items).map(ItemStack::new).toArray(ItemStack[]::new);
    }

    @GameTest(template = FLOOR)
    public static void recipes(GameTestHelper h) {
        Item paper = Items.PAPER, wool = Items.BLUE_WOOL, air = Items.AIR;
        h.assertTrue(craft(h, 3, 2, stacks(paper, wool, paper, air, paper, air)).is(MyMod.DIAPER), "подгузник");
        ItemStack pack = craft(h, 3, 3, stacks(paper, paper, paper, paper, wool, paper, paper, paper, paper));
        h.assertTrue(pack.is(MyMod.DIAPER_PACK) && DiaperPackItem.count(pack) == 8, "пачка");
        for (Item top : List.of(Items.SLIME_BALL, Items.HONEYCOMB)) {
            h.assertTrue(craft(h, 1, 3, stacks(top, wool, Items.STRING)).is(MyMod.PACIFIER), "соска");
        }
        h.assertTrue(craft(h, 2, 1, stacks(Items.GLASS_BOTTLE, Items.PINK_DYE)).is(MyMod.EMPTY_BABY_BOTTLE), "пустая бутылочка");
        Item empty = MyMod.EMPTY_BABY_BOTTLE.get();
        ItemStack full = craft(h, 2, 2, stacks(empty, empty, empty, Items.MILK_BUCKET));
        h.assertTrue(full.is(MyMod.BABY_BOTTLE) && full.getCount() == 3, "бутылочки с молоком");
        for (ItemLike item : List.of(MyMod.DIAPER, MyMod.DIAPER_PACK, MyMod.PACIFIER)) {
            h.assertTrue(craft(h, 2, 1, stacks(item.asItem(), Items.LIME_DYE)).has(DataComponents.DYED_COLOR), "покраска " + item);
        }
        h.assertTrue(ComposterBlock.getValue(new ItemStack(MyMod.USED_DIAPER.get())) == 0.3F, "компостер");
        h.succeed();
    }

    @GameTest(template = FLOOR)
    public static void patterns(GameTestHelper h) {
        for (DyeColor c : DyeColor.values()) {
            Pattern expected = switch (c) {
                case WHITE, LIGHT_GRAY, GRAY, BLACK -> Pattern.CLOUDS;
                case PINK, RED, MAGENTA -> Pattern.HEARTS;
                case LIGHT_BLUE, BLUE, CYAN -> Pattern.STARS;
                case ORANGE -> Pattern.DOTS;
                case YELLOW -> Pattern.DUCKS;
                case BROWN -> Pattern.BEARS;
                case LIME, GREEN -> Pattern.LEAVES;
                case PURPLE -> Pattern.MOONS;
            };
            ItemStack dyed = DyedItemColor.applyDyes(new ItemStack(MyMod.DIAPER.get()), List.of(DyeItem.byColor(c)));
            Pattern got = DiaperDesign.pattern(DiaperDesign.colorOf(dyed));
            h.assertTrue(got == expected, c + ": " + got);
        }
        h.succeed();
    }

    private static void give(NannyEntity nanny, ServerPlayer p, Item item) {
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        p.interactOn(nanny, InteractionHand.MAIN_HAND);
    }

    @GameTest(template = FLOOR, timeoutTicks = 400, batch = "nanny")
    public static void nanny(GameTestHelper h) {
        ServerPlayer p = player(h);
        NannyEntity nanny = h.spawnWithNoFreeWill(MyMod.NANNY.get(), new BlockPos(2, 2, 2));
        nanny.finalizeSpawn(h.getLevel(), h.getLevel().getCurrentDifficultyAt(nanny.blockPosition()), net.minecraft.world.entity.MobSpawnType.EVENT, null);
        nanny.setTraits(50, 50, 50, 50);
        give(nanny, p, Items.CAKE);
        h.assertTrue(nanny.trustOf(p) == 5, "торт +5: " + nanny.trustOf(p));
        give(nanny, p, Items.POPPY);
        h.assertTrue(nanny.trustOf(p) == 8 && nanny.isFollowing(p), "цветок +3 и прогулка");
        give(nanny, p, MyMod.EMPTY_BABY_BOTTLE.get());
        h.assertTrue(nanny.trustOf(p) == 9 && has(p, MyMod.BABY_BOTTLE) == 1, "наполнила бутылочку");
        nanny.hurt(h.getLevel().damageSources().playerAttack(p), 1);
        h.assertTrue(nanny.trustOf(p) == 9 && !nanny.isAngryAt(p), "первый пинок прощает");
        nanny.invulnerableTime = 0;
        nanny.hurt(h.getLevel().damageSources().playerAttack(p), 1);
        nanny.stopScolding();
        h.assertTrue(nanny.trustOf(p) == 4 && nanny.isAngryAt(p) && !nanny.isFollowing(p), "обида");
        give(nanny, p, Items.COOKIE);
        h.assertTrue(nanny.trustOf(p) == 4 && p.getMainHandItem().is(Items.COOKIE), "обиженная не берёт печенье");
        give(nanny, p, Items.DANDELION);
        h.assertTrue(!nanny.isAngryAt(p) && nanny.trustOf(p) == 7, "простила за цветок");
        CompoundTag tag = nanny.saveWithoutId(new CompoundTag());
        NannyEntity copy = MyMod.NANNY.get().create(h.getLevel());
        copy.load(tag);
        h.assertTrue(copy.trustOf(p) == 7 && copy.hasCustomName() && copy.getStyle() == nanny.getStyle() && copy.getTraits().equals(List.of(50, 50, 50, 50)), "память, внешность и характер сохраняются");
        p.getInventory().clearContent();
        nanny.onButton(p, "bye", 0);
        h.assertTrue(!nanny.onButton(p, "topic", 0), "без разговора кнопки не работают");
        h.runAfterDelay(25, () -> {
            give(nanny, p, Items.AIR);
            h.assertTrue(has(p, MyMod.BABY_BOTTLE) == 1, "бутылочка раз в день");
        });
        h.runAfterDelay(50, () -> h.assertTrue(nanny.onButton(p, "ask", 0) && !nanny.onButton(p, "answer", 9), "вопрос; несуществующий ответ не принимается"));
        h.runAfterDelay(75, () -> h.assertTrue(nanny.onButton(p, "answer", 2) && nanny.trustOf(p) == 8, "ответ +1: " + nanny.trustOf(p)));
        h.runAfterDelay(100, () -> {
            h.assertTrue(nanny.onButton(p, "follow", 0) && nanny.isFollowing(p), "идёт гулять");
            h.assertTrue(!nanny.onButton(p, "stay", 0), "разговор закрылся сам, без «пока»");
        });
        h.runAfterDelay(200, () -> {
            p.getInventory().clearContent();
            give(nanny, p, Items.AIR);
            h.assertTrue(has(p, MyMod.BABY_BOTTLE) == 0 && nanny.trustOf(p) >= 8, "второй раз тема, а не бутылочка: доверие " + nanny.trustOf(p) + ", бутылочек " + has(p, MyMod.BABY_BOTTLE) + ", жива " + nanny.isAlive());
            nanny.discard();
            h.succeed();
        });
    }

    @GameTest(template = FLOOR, batch = "spawner")
    public static void nannySpacing(GameTestHelper h) {
        h.getLevel().getEntitiesOfClass(NannyEntity.class, h.getBounds().inflate(200)).forEach(NannyEntity::discard);
        Villager villager = h.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(3, 1, 3));
        h.assertTrue(NannySpawner.spawnNear(villager) && !NannySpawner.spawnNear(villager), "одна няня на 48 блоков");
        h.getLevel().getEntitiesOfClass(NannyEntity.class, h.getBounds().inflate(200)).forEach(NannyEntity::discard);
        h.succeed();
    }

    @GameTest(template = FLOOR)
    public static void cozyBlocks(GameTestHelper h) {
        ServerPlayer p = player(h);
        BlockPos lamp = new BlockPos(2, 1, 3), teddy = new BlockPos(4, 1, 3);
        h.setBlock(teddy, MyMod.TEDDY.get());
        h.setBlock(lamp, MyMod.NIGHT_LIGHT.get());
        p.startSleeping(h.absolutePos(new BlockPos(3, 1, 3)));
        SleepLogic.serverTick(p);
        DiaperData d = DiaperLogic.data(p);
        h.assertTrue(d.teddyNear && d.lampNear, "мишка и ночник у кровати");
        p.stopSleeping();
        SleepLogic.serverTick(p);
        click(h, lamp, p, ItemStack.EMPTY);
        h.assertBlockProperty(lamp, CozyBlock.NightLight.LIT, false);
        p.startSleeping(h.absolutePos(new BlockPos(3, 1, 3)));
        SleepLogic.serverTick(p);
        h.assertTrue(d.teddyNear && !d.lampNear, "выключенный ночник не помогает");
        p.stopSleeping();
        h.assertTrue(craft(h, 3, 3, stacks(Items.BLUE_WOOL, Items.STRING, Items.BLUE_WOOL, Items.LEATHER, Items.BLUE_WOOL, Items.LEATHER, Items.BLUE_WOOL, Items.AIR, Items.BLUE_WOOL)).is(MyMod.TEDDY_ITEM), "мишка");
        h.assertTrue(craft(h, 3, 3, stacks(Items.PAPER, Items.PAPER, Items.PAPER, Items.PAPER, Items.GLOW_BERRIES, Items.PAPER, Items.OAK_PLANKS, Items.OAK_PLANKS, Items.OAK_PLANKS)).is(MyMod.NIGHT_LIGHT_ITEM), "ночник");
        h.succeed();
    }

    @GameTest(template = FLOOR)
    public static void advancementsLoaded(GameTestHelper h) {
        for (String name : List.of("root", "pack", "collector", "pacifier", "teddy", "cozy_night", "nanny", "nanny_shop", "nanny_best",
                "friends", "rattle", "dressed", "nanny_pat", "nanny_guard", "keter", "crib", "mat", "rescue", "boss")) {
            h.assertTrue(h.getLevel().getServer().getAdvancements().get(MyMod.id(name)) != null, "достижение " + name);
        }
        h.assertTrue(h.getLevel().getServer().getAdvancements().get(MyMod.id("collector")).value().criteria().keySet()
                .equals(Stream.of(Pattern.values()).filter(x -> !x.isHero()).map(Pattern::getSerializedName).collect(java.util.stream.Collectors.toSet())), "рисунки коллекции");
        h.assertTrue(h.getLevel().getServer().getAdvancements().get(MyMod.id("friends")).value().criteria().size() == 10, "персонажи коллекции");
        h.succeed();
    }

    @GameTest(template = FLOOR, batch = "chores")
    public static void nannyWaters(GameTestHelper h) {
        h.setBlock(new BlockPos(4, 1, 4), Blocks.FARMLAND);
        BlockPos crop = new BlockPos(4, 2, 4);
        h.setBlock(crop, Blocks.WHEAT);
        NannyEntity nanny = h.spawnWithNoFreeWill(MyMod.NANNY.get(), new BlockPos(2, 2, 2));
        h.assertTrue(nanny.doChoreNow(), "нашла грядку");
        h.assertBlockProperty(crop, net.minecraft.world.level.block.CropBlock.AGE, 1);
        nanny.discard();
        h.succeed();
    }

    @GameTest(template = FLOOR, batch = "nannyShop")
    public static void nannyShop(GameTestHelper h) {
        ServerPlayer p = player(h);
        NannyEntity nanny = h.spawnWithNoFreeWill(MyMod.NANNY.get(), new BlockPos(2, 2, 2));
        Merchant shop = nanny.shopFor(p);
        h.assertTrue(shop.getOffers().size() == 55, "товаров: " + shop.getOffers().size());
        int before = shop.getOffers().get(2).getCostA().getCount();
        for (int i = 0; i < 7; i++) give(nanny, p, Items.CAKE);
        h.assertTrue(nanny.trustOf(p) == 35, "лучший друг");
        shop = nanny.shopFor(p);
        h.assertTrue(before == 5 && shop.getOffers().get(2).getCostA().getCount() == 3 && shop.getOffers().get(15).getCostA().getCount() == 1, "скидка лучшему другу 2, но не ниже 1");
        h.assertTrue(shop.getOffers().get(0).getCostA().getCount() == 12, "шерсть без скидки");
        shop.notifyTrade(shop.getOffers().get(2));
        h.assertTrue(shop.getOffers().get(2).getUses() == 1 && nanny.getMood() == NannyEntity.Mood.HAPPY, "покупка радует няню");
        nanny.discard();
        h.succeed();
    }

    @GameTest(template = FLOOR)
    public static void looks(GameTestHelper h) {
        ItemStack bunny = craft(h, 2, 1, stacks(MyMod.DIAPER.get(), Items.CARROT));
        h.assertTrue(DiaperDesign.heroOf(bunny) == Pattern.BUNNY, "морковка рисует зайку: " + bunny);
        for (ItemLike item : List.of(MyMod.BODYSUIT, MyMod.TUTU, MyMod.TIGHTS, MyMod.SUNDRESS, MyMod.OVERALLS, MyMod.WARM_HAT, MyMod.RUBBER_BOOTS, MyMod.RATTLE, MyMod.PACIFIER, MyMod.DIAPER_PACK)) {
            h.assertTrue(DiaperDesign.heroOf(craft(h, 2, 1, stacks(item.asItem(), Items.CARROT))) == Pattern.BUNNY, "персонаж на " + item);
        }
        ServerPlayer p = player(h);
        DiaperLogic.applyDiaper(p, p, bunny.copy());
        DiaperLogic.applyDiaper(p, p, ItemStack.EMPTY);
        DiaperData d = DiaperLogic.data(p);
        h.assertTrue(d.hero == Pattern.BUNNY, "надет зайка");
        d.used = true;
        DiaperLogic.applyDiaper(p, p, new ItemStack(MyMod.DIAPER.get()));
        h.assertTrue(DiaperDesign.heroOf(find(p, MyMod.USED_DIAPER)) == Pattern.BUNNY && d.hero == null, "рисунок остаётся на использованном");
        List<ItemStack> all = new java.util.ArrayList<>();
        com.iamababymod.item.Catalog.all(all::add);
        for (Item item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
            if (net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(MyMod.MOD_ID)) {
                h.assertTrue(item == MyMod.PHONE.get() || all.stream().anyMatch(s -> s.is(item)), "нет в каталоге: " + item); // телефон есть только у няни
            }
        }
        for (int i = 0; i < all.size(); i++) {
            for (int j = 0; j < i; j++) {
                h.assertTrue(!ItemStack.isSameItemSameComponents(all.get(i), all.get(j)), "повтор в каталоге: " + all.get(i));
            }
        }
        h.assertTrue(craft(h, 3, 3, stacks(wool(), Items.AIR, wool(), wool(), wool(), wool(), Items.AIR, Items.STRING, Items.AIR)).is(MyMod.BODYSUIT), "бодик");
        h.assertTrue(craft(h, 3, 3, stacks(Items.STRING, Items.STRING, Items.STRING, wool(), wool(), wool(), Items.PAPER, Items.PAPER, Items.PAPER)).is(MyMod.TUTU), "балетная пачка");
        h.assertTrue(craft(h, 3, 3, stacks(wool(), Items.AIR, wool(), wool(), Items.AIR, wool(), wool(), Items.AIR, wool())).is(MyMod.TIGHTS), "колготки");
        h.succeed();
    }

    private static Item wool() {
        return Items.PINK_WOOL;
    }

    @GameTest(template = FLOOR)
    public static void chatTopics(GameTestHelper h) {
        for (String[] pair : new String[][] {{"Что есть в лавке?", "shop"}, {"привет!", "hello"}, {"Пойдём со мной", "follow"}, {"погладь меня", "pat"},
                {"как дела?", "how"}, {"расскажи анекдот", "joke"}, {"Спасибо", "thanks"}, {"ты хорошая", "love"}, {"what do you sell", "shop"}, {"пока", "bye"},
                {"я боюсь крипера", "monster"}, {"ыыы", "unknown"},
                {"какого цвета ночь?", "unknown"}, {"ты любишь квадратные корни?", "unknown"}, {"сколько будет два плюс два", "unknown"}, {"хорошо ли живётся рыбам?", "unknown"}}) {
            String got = com.iamababymod.entity.NannyChat.topicOf(pair[0]);
            h.assertTrue(got.equals(pair[1]), pair[0] + " -> " + got);
        }
        h.succeed();
    }

    @GameTest(template = FLOOR)
    public static void teddyInHands(GameTestHelper h) {
        ServerPlayer p = player(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MyMod.TEDDY_ITEM.get()));
        MyMod.TEDDY_ITEM.get().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        var effect = p.getEffect(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE);
        h.assertTrue(effect != null && effect.getDuration() == 300 && effect.getAmplifier() == 0, "защита I на 15 секунд");
        h.assertTrue(p.getMainHandItem().getCount() == 1, "мишка остаётся в руках");
        p.startSleeping(h.absolutePos(new BlockPos(3, 1, 3)));
        SleepLogic.serverTick(p);
        h.assertTrue(DiaperLogic.data(p).teddyNear, "в кровати с мишкой уютнее");
        p.stopSleeping();
        h.succeed();
    }

    @GameTest(template = FLOOR)
    public static void daytimeNap(GameTestHelper h) {
        ServerPlayer p = player(h);
        var day = net.minecraft.world.entity.player.Player.BedSleepingProblem.NOT_POSSIBLE_NOW;
        BlockPos bed = h.absolutePos(new BlockPos(3, 2, 3));
        var awake = new net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent(p, bed, day);
        com.iamababymod.diaper.DrowsyLogic.onCanSleep(awake);
        h.assertTrue(awake.getProblem() == day, "бодрый днём не спит");
        DiaperLogic.onDrink(p);
        var sleepy = new net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent(p, bed, day);
        com.iamababymod.diaper.DrowsyLogic.onCanSleep(sleepy);
        h.assertTrue(sleepy.getProblem() == null && DiaperLogic.data(p).napping, "после молока можно вздремнуть");
        com.iamababymod.diaper.DrowsyLogic.stumble(p, true);
        h.assertTrue(!p.isSleeping() && DiaperLogic.data(p).fallTicks > 0, "упал, но не уснул");
        h.succeed();
    }

    @GameTest(template = FLOOR, timeoutTicks = 300, batch = "katana")
    public static void nannyKatana(GameTestHelper h) {
        NannyEntity nanny = h.spawn(MyMod.NANNY.get(), new BlockPos(1, 2, 1));
        var zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(5, 2, 5));
        var slime = h.spawnWithNoFreeWill(EntityType.SLIME, new BlockPos(5, 2, 2));
        slime.setSize(1, true);
        var cow = h.spawnWithNoFreeWill(EntityType.COW, new BlockPos(3, 2, 5));
        var golem = h.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(2, 2, 5));
        ServerPlayer p = player(h);
        h.assertTrue(nanny.isEnemy(zombie) && nanny.isEnemy(slime) && !nanny.isEnemy(cow) && !nanny.isEnemy(golem), "враги — только монстры");
        golem.setTarget(p);
        h.assertTrue(!nanny.isEnemy(golem), "незнакомца от голема не защищает");
        for (int i = 0; i < 3; i++) give(nanny, p, Items.CAKE);
        h.assertTrue(nanny.trustOf(p) == 15 && nanny.isEnemy(golem), "с третьего уровня защищает и от голема");
        golem.setTarget(null);
        h.succeedWhen(() -> {
            h.assertTrue(!zombie.isAlive() && !slime.isAlive(), "враги ещё живы");
            h.assertTrue(cow.isAlive() && golem.isAlive() && nanny.isAlive(), "мирные целы");
            nanny.discard();
        });
    }

    @GameTest(template = FLOOR, batch = "keter")
    public static void keterComes(GameTestHelper h) {
        ServerPlayer p = player(h);
        NannyEntity nanny = h.spawnWithNoFreeWill(MyMod.NANNY.get(), new BlockPos(2, 2, 2));
        for (int i = 0; i < 14; i++) give(nanny, p, Items.CAKE);
        var area = h.getBounds().inflate(6);
        h.assertTrue(h.getLevel().getEntitiesOfClass(NannyEntity.class, area, NannyEntity::isKeter).isEmpty(), "сама Кетер не приходит");
        nanny.onButton(p, "bye", 0);
        h.runAfterDelay(20, () -> {
            give(nanny, p, Items.AIR);
            h.assertTrue(nanny.onText(p, "Почему я не встречал Кетер?"), "поняла вопрос про Кетер");
        });
        h.runAfterDelay(30, () -> nanny.playForTest(p, "keter_call"));
        h.runAfterDelay(40, () -> {
            List<NannyEntity> keters = h.getLevel().getEntitiesOfClass(NannyEntity.class, area, NannyEntity::isKeter);
            h.assertTrue(keters.size() == 1, "Кетер приходит на зов одна: " + keters.size());
            keters.forEach(NannyEntity::discard);
            nanny.discard();
            h.succeed();
        });
    }

    /** Все реплики можно произнести, все условия понятны, все ссылки ведут куда-то. */
    @GameTest(template = FLOOR, batch = "dialogs")
    public static void dialogs(GameTestHelper h) {
        ServerPlayer p = player(h);
        NannyEntity nanny = h.spawnWithNoFreeWill(MyMod.NANNY.get(), new BlockPos(2, 2, 2));
        for (int i = 0; i < 14; i++) give(nanny, p, Items.CAKE);
        var texts = net.minecraft.locale.Language.getInstance();
        for (var node : com.iamababymod.entity.NannyDialog.NODES.values()) {
            for (int v = 0; v < node.lines().size(); v++) {
                for (int i = 0; i < node.lines().get(v).length(); i++) {
                    String key = "dlg.iamababymod." + node.id() + "." + (v + 1) + "." + (i + 1);
                    h.assertTrue(texts.has(key), "нет текста " + key);
                }
            }
            nanny.mayOpenForTest(p, node); // незнакомое условие уронит проверку
            if (!node.effects().contains("keter") && !node.effects().contains("sister")) {
                nanny.playForTest(p, node.id());
            }
        }
        nanny.carry().stop();
        // Ни один вопрос няни не повторяется
        java.util.Set<String> asked = new java.util.HashSet<>();
        ServerPlayer fresh = player(h);
        for (int i = 0; i < 14; i++) give(nanny, fresh, Items.CAKE);
        for (int i = 0; i < 40; i++) {
            String q = nanny.askForTest(fresh);
            h.assertTrue(q == null || asked.add(q), "вопрос повторился: " + q);
        }
        h.assertTrue(asked.size() == 10, "вопросов: " + asked.size());
        nanny.discard();
        h.succeed();
    }

    @GameTest(template = FLOOR, batch = "rescue")
    public static void rescue(GameTestHelper h) {
        ServerPlayer p = player(h);
        h.assertTrue(!com.iamababymod.diaper.RescueLogic.rescue(p), "без няни чуда нет");
        NannyEntity nanny = h.spawnWithNoFreeWill(MyMod.NANNY.get(), new BlockPos(1, 2, 1));
        p.setHealth(1);
        h.assertTrue(com.iamababymod.diaper.RescueLogic.rescue(p) && p.getHealth() == 10 && p.hasEffect(net.minecraft.world.effect.MobEffects.ABSORPTION), "няня спасла");
        var hit = new net.neoforged.neoforge.event.entity.living.LivingDeathEvent(p, h.getLevel().damageSources().generic());
        com.iamababymod.diaper.RescueLogic.onDeath(hit);
        var kill = new net.neoforged.neoforge.event.entity.living.LivingDeathEvent(p, h.getLevel().damageSources().genericKill());
        com.iamababymod.diaper.RescueLogic.onDeath(kill);
        h.assertTrue(hit.isCanceled() && !kill.isCanceled(), "от удара спасает, от /kill нет");
        nanny.discard();
        h.succeed();
    }

    @GameTest(template = FLOOR)
    public static void cribs(GameTestHelper h) {
        ServerPlayer p = player(h);
        BlockPos foot = new BlockPos(3, 1, 4), head = new BlockPos(3, 1, 3);
        var crib = MyMod.CRIBS.get(com.iamababymod.block.CribBlock.Kind.MOON).get();
        BlockState state = crib.defaultBlockState();
        h.setBlock(foot, state);
        h.setBlock(head, state.setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
        h.setBlock(foot, state);
        click(h, foot, p, new ItemStack(MyMod.MOBILE.get()));
        h.assertBlockProperty(foot, com.iamababymod.block.CribBlock.MOBILE, true);
        h.assertBlockProperty(head, com.iamababymod.block.CribBlock.MOBILE, true);
        p.startSleeping(h.absolutePos(head));
        SleepLogic.serverTick(p);
        DiaperData d = DiaperLogic.data(p);
        h.assertTrue(p.isSleeping() && d.theme == 1 && d.mobile && d.cozy >= 1, "кроватка узнана");
        d.calm = 100;
        SleepLogic.serverTick(p);
        h.assertTrue(d.asleep && d.lastDream == d.dream && d.dreamTicks == (d.dream == 0 ? 0 : com.iamababymod.diaper.DreamLand.EYES + Config.DREAM_SECONDS.get() * 20), "сон начался");
        d.dreamTicks = 5;
        for (int i = 0; i < 6; i++) SleepLogic.serverTick(p);
        h.assertTrue(d.dreamTicks == 0, "сон кончился");
        p.stopSleeping();
        SleepLogic.serverTick(p);
        d.pacifier = d.teddyNear = d.nannyNear = true;
        h.assertTrue(SleepLogic.tossChance(p, d) == 0, "с уютом не ворочаемся");
        h.getLevel().destroyBlock(h.absolutePos(head), true);
        h.runAfterDelay(2, () -> {
            var drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(h.absolutePos(head)).inflate(3)).stream().map(e -> e.getItem().getItem()).toList();
            h.assertTrue(drops.size() == 2 && drops.contains(MyMod.MOBILE.get()) && drops.contains(crib.asItem()), "кроватка и мобиль выпали: " + drops);
            h.assertBlockNotPresent(crib, foot);
            h.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void changingMat(GameTestHelper h) {
        ServerPlayer p = player(h);
        DiaperData d = DiaperLogic.data(p);
        BlockPos mat = new BlockPos(3, 1, 3);
        h.setBlock(mat, MyMod.CHANGING_MAT.get());
        click(h, mat, p, ItemStack.EMPTY);
        h.assertTrue(d.matTicks == 0, "без подгузника не начать");
        ItemStack pack = new ItemStack(MyMod.DIAPER_PACK.get());
        p.getInventory().setItem(9, pack);
        d.worn = d.used = true;
        com.iamababymod.diaper.MatLogic.start(p, h.absolutePos(mat), 0);
        h.assertTrue(d.matTicks == com.iamababymod.diaper.MatLogic.TICKS, "возня началась");
        for (int i = 0; i < com.iamababymod.diaper.MatLogic.TICKS && d.matTicks > 0; i++) com.iamababymod.diaper.MatLogic.tick(p, d);
        h.assertTrue(d.worn && !d.used && DiaperPackItem.count(pack) == 7 && has(p, MyMod.USED_DIAPER) == 1 && p.getForcedPose() == null, "переоделся: " + pack);
        h.succeed();
    }

    @GameTest(template = FLOOR, timeoutTicks = 900, batch = "boss")
    public static void boss(GameTestHelper h) {
        NannyEntity nanny = h.spawn(MyMod.NANNY.get(), new BlockPos(1, 2, 1));
        var warden = h.spawnWithNoFreeWill(EntityType.WARDEN, new BlockPos(5, 2, 5));
        warden.setTarget(nanny);
        var dragon = EntityType.ENDER_DRAGON.create(h.getLevel());
        float before = dragon.getHealth();
        dragon.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(3, 30, 3)));
        h.assertTrue(dragon.hurt(dragon.head, h.getLevel().damageSources().explosion(nanny, nanny), 60) && dragon.getHealth() < before, "дракон чувствует клинок");
        h.succeedWhen(() -> {
            h.assertTrue(!warden.isAlive(), "страж ещё не спит");
            nanny.discard();
        });
    }

    /** Серия снимает четверть здоровья за пять секунд, броня и сопротивление не мешают. */
    @GameTest(template = FLOOR, timeoutTicks = 900, batch = "otherMods")
    public static void combo(GameTestHelper h) {
        NannyEntity nanny = h.spawn(MyMod.NANNY.get(), new BlockPos(1, 2, 1));
        var warden = h.spawnWithNoFreeWill(EntityType.WARDEN, new BlockPos(5, 2, 5));
        warden.setTarget(nanny);
        warden.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(30);
        warden.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 2000, 4));
        float max = warden.getMaxHealth();
        long[] first = {-1};
        h.onEachTick(() -> {
            if (first[0] < 0 && warden.getHealth() < max) {
                first[0] = h.getTick();
            } else if (first[0] >= 0 && warden.isAlive()) {
                long passed = h.getTick() - first[0];
                if (passed == 98) h.assertTrue(Math.abs(warden.getHealth() - max * 0.75F) < max * 0.02F, "после серии осталось " + warden.getHealth());
            }
        });
        h.succeedWhen(() -> {
            h.assertTrue(!warden.isAlive(), "босс ещё стоит: " + warden.getHealth());
            long passed = h.getTick() - first[0];
            h.assertTrue(passed > 380 && passed < 520, "бой длился " + passed);
            nanny.discard();
        });
    }

    /** Подожгли: урон проходит, но няня рядом тушит. Без няни горишь дальше, а сердитая не помогает. */
    @GameTest(template = FLOOR)
    public static void douse(GameTestHelper h) {
        ServerPlayer p = player(h);
        java.util.function.BooleanSupplier burns = () -> {
            p.setRemainingFireTicks(100);
            var event = new net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent(p, new net.neoforged.neoforge.common.damagesource.DamageContainer(h.getLevel().damageSources().onFire(), 1));
            com.iamababymod.diaper.RescueLogic.onHurt(event);
            h.assertTrue(!event.isCanceled(), "урон проходит");
            return p.getRemainingFireTicks() > 0;
        };
        p.setPos(p.position().add(0, 200, 0)); // подальше от нянь из соседних тестов
        h.assertTrue(burns.getAsBoolean(), "без няни некому");
        NannyEntity nanny = MyMod.NANNY.get().create(h.getLevel());
        nanny.setNoAi(true);
        nanny.setPos(p.position().add(2, 0, 0));
        h.getLevel().addFreshEntity(nanny);
        h.assertTrue(!burns.getAsBoolean(), "няня потушила");
        nanny.discard();
        h.succeed();
    }

    /** «Сёстры!»: на чудовище с именем Сатана сходятся все десять, бой длится около минуты, потом гостьи исчезают. Просто зомби с биркой никого не волнует. */
    @GameTest(template = FLOOR, timeoutTicks = 1700, batch = "war")
    public static void war(GameTestHelper h) {
        war(h, h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(4, 2, 4)), "Сатана");
    }

    /** Страшный братик спит: няня просит не шуметь, один раз и только пока он никого не заметил. */
    @GameTest(template = FLOOR, batch = "hush")
    public static void hush(GameTestHelper h) {
        ServerPlayer p = realPlayer(h);
        NannyEntity nanny = h.spawn(MyMod.NANNY.get(), new BlockPos(1, 2, 1));
        var seen = new net.minecraft.nbt.CompoundTag();
        var husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(5, 2, 5));
        h.assertTrue(!com.iamababymod.entity.OtherMods.hush(nanny, p, seen, 100000), "обычный кадавр не братик");
        husk.setCustomName(net.minecraft.network.chat.Component.literal("Алый Король"));
        husk.setTarget(p);
        h.assertTrue(!com.iamababymod.entity.OtherMods.hush(nanny, p, seen, 100000), "проснулся, шептать поздно");
        husk.setTarget(null);
        h.assertTrue(!com.iamababymod.entity.OtherMods.hush(nanny, p, seen, 100000), "с этим няня уже дерётся");
        husk.setInvulnerable(true); // неуязвимого няня не трогает, как и дремлющего босса из мода
        h.assertTrue(!nanny.isEnemy(husk), "спящего не будим");
        h.assertTrue(com.iamababymod.entity.OtherMods.hush(nanny, p, seen, 100000), "братик спит, а няня молчит");
        h.assertTrue(!com.iamababymod.entity.OtherMods.hush(nanny, p, seen, 100200), "второй раз подряд не просит");
        h.assertTrue(com.iamababymod.entity.OtherMods.hush(nanny, p, seen, 200000), "а через десять минут напомнит");
        h.succeed();
    }

    /** У каждого возгласа со словами есть английская запись, и у каждой записи файл. */
    @GameTest(template = FLOOR)
    public static void englishVoice(GameTestHelper h) throws java.io.IOException {
        String json;
        try (var in = ModTests.class.getResourceAsStream("/assets/iamababymod/sounds.json")) {
            json = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
        var sounds = com.google.gson.JsonParser.parseString(json).getAsJsonObject();
        for (String name : new String[] {"oh", "hey", "ah", "stop", "got", "seek", "found", "smile", "bday", "candles", "forme", "sisters", "together"}) {
            var event = sounds.getAsJsonObject("en.nanny_" + name);
            h.assertTrue(event != null && sounds.has("nanny_" + name), "нет английского " + name);
            for (var sound : event.getAsJsonArray("sounds")) {
                String file = sound.getAsJsonObject().get("name").getAsString().substring("iamababymod:".length());
                h.assertTrue(ModTests.class.getResource("/assets/iamababymod/sounds/" + file + ".ogg") != null, "нет файла " + file);
            }
        }
        for (String file : com.iamababymod.Guide.FILES) {
            h.assertTrue(ModTests.class.getResource("/" + file) != null, "нет " + file);
        }
        h.succeed();
    }

    /** Алый Король из SCP Unleashed: за один удар теряет не больше 1,25% здоровья, хоть бей, хоть ставь здоровье напрямую. */
    @GameTest(template = FLOOR, timeoutTicks = 1500, batch = "warCapped")
    public static void warCapped(GameTestHelper h) {
        var king = new net.minecraft.world.entity.monster.Husk(EntityType.HUSK, h.getLevel()) {
            @Override
            public void setHealth(float value) {
                super.setHealth(tickCount > 0 ? Math.max(value, getHealth() - getMaxHealth() * 0.0125F) : value);
            }
        };
        king.setNoAi(true);
        king.setPersistenceRequired();
        king.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(4.5, 2, 4.5)));
        h.getLevel().addFreshEntity(king);
        war(h, king, "Люцифер");
    }

    private static void war(GameTestHelper h, net.minecraft.world.entity.monster.Husk satan, String name) {
        ServerPlayer p = realPlayer(h);
        NannyEntity nanny = h.spawn(MyMod.NANNY.get(), new BlockPos(1, 2, 1));
        nanny.setStyle(com.iamababymod.entity.NannyStyle.CLASSIC);
        var pet = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(1, 2, 5));
        pet.setCustomName(net.minecraft.network.chat.Component.literal("Вася"));
        h.assertTrue(!nanny.isEnemy(pet), "Вася свой");
        pet.discard();
        satan.setCustomName(net.minecraft.network.chat.Component.literal(name));
        h.assertTrue(nanny.isEnemy(satan), "а Сатана нет");
        var area = h.getBounds().inflate(40);
        java.util.Set<com.iamababymod.entity.NannyStyle> seen = new java.util.HashSet<>();
        long[] hurt = {-1, -1};
        float[] low = {99};
        boolean[] healed = {false};
        h.onEachTick(() -> {
            h.getLevel().getEntitiesOfClass(NannyEntity.class, area).forEach(n -> seen.add(n.getStyle()));
            if (hurt[0] < 0 && satan.getHealth() < satan.getMaxHealth()) hurt[0] = h.getTick();
            if (hurt[1] < 0 && !satan.isAlive()) hurt[1] = h.getTick();
            healed[0] |= satan.isAlive() && satan.getHealth() > low[0] + 1;
            low[0] = Math.min(low[0], satan.getHealth());
        });
        h.succeedWhen(() -> {
            h.assertTrue(hurt[1] > 0, "ещё стоит: " + satan.getHealth());
            h.assertTrue(hurt[1] - hurt[0] > 900 && hurt[1] - hurt[0] < 1050, "бой длился " + (hurt[1] - hurt[0]));
            h.assertTrue(seen.size() == 10 && healed[0], "сестёр было " + seen.size() + ", лечился " + healed[0]);
            h.assertTrue(h.getLevel().getEntitiesOfClass(NannyEntity.class, area).size() == 1, "гостьи ещё не ушли");
            h.assertTrue(h.getLevel().getEntitiesOfClass(com.iamababymod.entity.HeavenEntity.class, area).isEmpty(), "серафимы улетели");
            nanny.discard();
            h.getLevel().getServer().getPlayerList().remove(p);
        });
    }

    /** Огромный босс на половине здоровья: ни одной серии, няня отходит, длань добивает одним ударом сквозь броню. */
    @GameTest(template = FLOOR, timeoutTicks = 500, batch = "seal")
    public static void seal(GameTestHelper h) {
        com.iamababymod.entity.OtherMods.sealForTest = 100;
        NannyEntity nanny = h.spawn(MyMod.NANNY.get(), new BlockPos(1, 2, 1));
        var warden = h.spawnWithNoFreeWill(EntityType.WARDEN, new BlockPos(5, 2, 5));
        warden.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(30);
        warden.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 2000, 4));
        float half = warden.getMaxHealth() / 2;
        warden.setHealth(half);
        warden.setTarget(nanny);
        boolean[] hand = {false};
        h.onEachTick(() -> {
            hand[0] |= !h.getLevel().getEntitiesOfClass(com.iamababymod.entity.HeavenEntity.class, h.getBounds().inflate(90)).isEmpty();
            if (warden.isAlive()) h.assertTrue(warden.getHealth() == half, "до длани босса никто не трогает: " + warden.getHealth());
        });
        h.succeedWhen(() -> {
            h.assertTrue(!warden.isAlive() && hand[0], "длань ещё не упала");
            h.assertTrue(h.getLevel().getEntitiesOfClass(com.iamababymod.entity.HeavenEntity.class, h.getBounds().inflate(90)).isEmpty(), "длань ушла обратно");
            com.iamababymod.entity.OtherMods.sealForTest = 0;
            nanny.discard();
        });
    }

    /** «Кто были эти белые?» открывается только после босса и признания; приходят пятеро и сами уходят. Кетер называет имя. */
    @GameTest(template = FLOOR, timeoutTicks = 600, batch = "siblings")
    public static void siblings(GameTestHelper h) {
        ServerPlayer p = player(h);
        NannyEntity nanny = h.spawnWithNoFreeWill(MyMod.NANNY.get(), new BlockPos(3, 2, 3));
        var white = com.iamababymod.entity.NannyDialog.NODES.get("n_white");
        give(nanny, p, Items.CAKE);
        h.assertTrue(!nanny.opensForTest(p, white), "рано");
        com.iamababymod.entity.Story.set(p, "boss_won");
        h.assertTrue(!nanny.opensForTest(p, white), "ещё не призналась");
        com.iamababymod.entity.Story.set(p, "who");
        h.assertTrue(nanny.opensForTest(p, white), "можно спросить");
        nanny.playForTest(p, "n_white");
        var area = h.getBounds().inflate(6);
        h.assertTrue(h.getLevel().getEntitiesOfClass(com.iamababymod.entity.SiblingEntity.class, area).size() == 5, "пятеро");
        h.assertTrue(!nanny.opensForTest(p, white), "второй раз другой вопрос");
        NannyEntity keter = h.spawnWithNoFreeWill(MyMod.NANNY.get(), new BlockPos(1, 2, 1));
        CompoundTag tag = new CompoundTag();
        tag.putString("Style", "keter");
        keter.readAdditionalSaveData(tag);
        keter.setCustomName(net.minecraft.network.chat.Component.translatable("nanny.iamababymod.name.keter"));
        keter.playForTest(p, "k_name");
        h.assertTrue(keter.getCustomName().toString().contains("name.nastya"), "Настя: " + keter.getCustomName());
        keter.discard();
        h.runAfterDelay(400, () -> {
            h.assertTrue(h.getLevel().getEntitiesOfClass(com.iamababymod.entity.SiblingEntity.class, area).isEmpty(), "ушли домой");
            nanny.discard();
            h.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void otherMods(GameTestHelper h) {
        for (String key : com.iamababymod.entity.OtherMods.keys()) {
            h.assertTrue(com.iamababymod.diaper.Phrases.COUNTS.containsKey(key), "нет фразы " + key);
        }
        h.assertTrue("mobzilla".equals(com.iamababymod.entity.OtherMods.boss(net.minecraft.resources.ResourceLocation.parse("any:mobzilla"))), "Мобзилла");
        var rl = (java.util.function.Function<String, net.minecraft.resources.ResourceLocation>) net.minecraft.resources.ResourceLocation::parse;
        String[][] kin = {{"x:devil", "devil"}, {"x:the_satan", "devil"}, {"x:scarlet_king", "devil"}, {"scp:scp_001_scarlet_king", "devil"}, {"x:dust_devil", null}, {"x:devil_knight", "brother"}, {"x:incubus", "brother"}, {"x:succubus", "sister"}, {"divinerpg:twilight_demon", "brother"}, {"aether:valkyrie_queen", "angel_sister"}, {"x:seraph", "angel"}, {"x:grim_reaper", "arcana_brother"}, {"eternal_starlight:lunar_monstrosity", "arcana_sister"},
                {"x:death_worm", null}, {"x:hermit_crab", null}, {"weeping_angels:weeping_angel", "weeping"}, {"cataclysm:deepling_angler", null}, {"naturalist:anglerfish", null}, {"csmod:gundevil", "brother"}, {"neovitae:daemonium_ignis", "brother"}, {"occultism:demonic_wife", "sister"},
                {"occultism:demonic_husband", "brother"}, {"x:fallen_angel", "fallen"}, {"x:fallen_angel_queen", "fallen_sister"}, {"x:lucifer", "devil"}, {"x:lord_lucifer_boss", "devil"}, {"x:lucifer_servant", "fallen"}, {"x:samael", "fallen"}, {"x:the_fallen", "fallen"}, {"born_in_chaos_v1:fallen_chaos_knight", null}, {"x:archangel", "angel"}, {"x:angel_girl", "angel_sister"},
                {"x:demoness", "sister"}, {"x:lilith", "sister"}, {"x:imp", "brother"}, {"x:imperial_guard", null}, {"x:tasmanian_devil", null}, {"x:angelfish", null}, {"x:demon_hunter", null}, {"minecraft:vex", null}, {"x:evangeline", null}};
        for (String[] k : kin) {
            h.assertTrue(java.util.Objects.equals(k[1], com.iamababymod.entity.Kin.of(rl.apply(k[0]), "", List.of())), k[0] + " " + com.iamababymod.entity.Kin.of(rl.apply(k[0]), "", List.of()));
        }
        String[][] signed = {{"Падший ангел", "fallen"}, {"Демоница", "sister"}, {"Огненный демон", "brother"}, {"Fallen Angel", "fallen"}, {"Lady of the Seraphim", "angel_sister"}, {"Морской чёрт", "brother"}, {"Сатана", "devil"}, {"Люцифер", "devil"}, {"Lucifer Morningstar", "devil"}, {"Алый Король", "devil"}, {"Дьявол", "devil"}, {"Рыба-ангел", null}, {"Скелет", null}};
        for (String[] k : signed) { // в реестре имя ни о чём, а подпись говорящая
            h.assertTrue(java.util.Objects.equals(k[1], com.iamababymod.entity.Kin.of(rl.apply("x:mob_17"), k[0], List.of())), k[0]);
        }
        h.assertTrue("brother".equals(com.iamababymod.entity.Kin.of(rl.apply("x:mob_17"), "Gorl", List.of("mobs/demons"))) && com.iamababymod.entity.Kin.of(rl.apply("x:mob_17"), "Gorl", List.of("demon_slayer_bonus")) == null, "по тегу");
        h.assertTrue("scp_keter".equals(com.iamababymod.entity.OtherMods.numbered(rl.apply("x:scp_682"), true)) && "scp_other".equals(com.iamababymod.entity.OtherMods.numbered(rl.apply("breached:scp_173"), true))
                && "scp".equals(com.iamababymod.entity.OtherMods.numbered(rl.apply("x:scp_682"), false)), "номера SCP");
        h.assertTrue(com.iamababymod.entity.OtherMods.speech(net.minecraft.network.chat.Component.literal("[Boss] ").append(net.minecraft.network.chat.Component.translatable("message.karos.1")))
                && !com.iamababymod.entity.OtherMods.speech(net.minecraft.network.chat.Component.translatable("commands.time.set", 1)), "узнаёт реплики");
        h.succeed();
    }

    @GameTest(template = FLOOR)
    public static void nannyHouses(GameTestHelper h) {
        var pools = h.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.TEMPLATE_POOL);
        for (String biome : com.iamababymod.entity.NannyHouses.BIOMES) {
            var house = h.getLevel().getStructureManager().get(MyMod.id("village/nanny_house_" + biome));
            h.assertTrue(house.isPresent() && house.get().getSize().getX() == 9, "домик " + biome);
            var pool = pools.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace("village/" + biome + "/houses"));
            h.assertTrue(pool.getShuffledTemplates(h.getLevel().random).stream().anyMatch(e -> e.toString().contains("nanny_house")), "домик в деревне " + biome);
        }
        h.succeed();
    }

    /** Сколько настоящих деревень получают домик няни. */
    @GameTest(template = FLOOR, batch = "villages")
    public static void villagesHaveHouses(GameTestHelper h) {
        var level = h.getLevel();
        var structures = level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
        var source = level.getChunkSource();
        for (String biome : com.iamababymod.entity.NannyHouses.BIOMES) {
            var village = structures.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace("village_" + biome));
            int villages = 0, withHouse = 0, houses = 0;
            for (int i = 0; i < 60; i++) {
                var start = village.generate(level.registryAccess(), source.getGenerator(), source.getGenerator().getBiomeSource(), source.randomState(),
                        level.getStructureManager(), 1000L + i * 7919L, new net.minecraft.world.level.ChunkPos(i * 40, i * 24), 0, level, b -> true);
                if (!start.isValid()) continue;
                villages++;
                long n = start.getPieces().stream().filter(p -> p.toString().contains("nanny_house")).count();
                houses += n;
                if (n > 0) withHouse++;
            }
            com.mojang.logging.LogUtils.getLogger().info("VILLAGE {}: {} деревень, с домиком {}, домиков {}", biome, villages, withHouse, houses);
        }
        h.succeed();
    }

    /** Домик строится на свободной лужайке и не строится там, где всё занято. */
    @GameTest(template = FLOOR, batch = "houseBuild")
    public static void houseBuild(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos far = h.absolutePos(new BlockPos(0, 0, 0)).offset(400, 0, 400);
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) level.getChunk((far.getX() >> 4) + x, (far.getZ() >> 4) + z);
        BlockPos ground = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, far);
        for (int x = -30; x <= 30; x++) for (int z = -30; z <= 30; z++) level.setBlock(ground.offset(x, 0, z), net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState(), 2);
        var all = new net.minecraft.world.level.levelgen.structure.BoundingBox(far.getX() - 60, -4096, far.getZ() - 60, far.getX() + 60, 4096, far.getZ() + 60);
        h.assertTrue(!com.iamababymod.entity.NannyHouses.build(level, ground.above(), "plains", List.of(all)), "на чужом месте не строит");
        for (String biome : com.iamababymod.entity.NannyHouses.BIOMES) {
            h.assertTrue(com.iamababymod.entity.NannyHouses.build(level, ground.above(), biome, List.of()), "домик построен: " + biome);
        }
        int doors = 0, jigsaws = 0;
        for (BlockPos pos : BlockPos.betweenClosed(ground.offset(-30, 0, -30), ground.offset(30, 10, 30))) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof net.minecraft.world.level.block.DoorBlock && state.getValue(net.minecraft.world.level.block.DoorBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER) doors++;
            if (state.is(net.minecraft.world.level.block.Blocks.JIGSAW)) jigsaws++;
        }
        h.assertTrue(doors >= 5 && jigsaws == 0, "дверей " + doors + ", заготовок " + jigsaws);
        level.getEntitiesOfClass(NannyEntity.class, new net.minecraft.world.phys.AABB(ground).inflate(64)).forEach(NannyEntity::discard);
        h.succeed();
    }

    /** Кетер встаёт вплотную к сестре, даже если вокруг стены. */
    @GameTest(template = FLOOR, batch = "duet", timeoutTicks = 700)
    public static void duet(GameTestHelper h) {
        ServerPlayer p = player(h);
        NannyEntity nanny = h.spawnWithNoFreeWill(MyMod.NANNY.get(), new BlockPos(3, 2, 1));
        for (int i = 0; i < 20; i++) give(nanny, p, Items.CAKE);
        for (BlockPos pos : List.of(new BlockPos(2, 2, 1), new BlockPos(4, 2, 1), new BlockPos(3, 2, 0), new BlockPos(3, 2, 2))) {
            h.setBlock(pos, net.minecraft.world.level.block.Blocks.DIRT);
            h.setBlock(pos.above(), net.minecraft.world.level.block.Blocks.DIRT);
        }
        nanny.playForTest(p, "keter_call");
        h.runAfterDelay(5, () -> {
            List<NannyEntity> keters = h.getLevel().getEntitiesOfClass(NannyEntity.class, h.getBounds().inflate(6), NannyEntity::isKeter);
            h.assertTrue(keters.size() == 1, "Кетер одна: " + keters.size() + ", няня в " + h.relativePos(nanny.blockPosition()) + ", ломать можно " + h.getLevel().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING));
            NannyEntity keter = keters.getFirst();
            h.assertTrue(keter.position().subtract(nanny.position()).multiply(1, 0, 1).length() < 1.6, "Кетер рядом с сестрой");
            keter.discard();
            nanny.discard();
            h.succeed();
        });
    }

    /** Ночью берёт за ручку, а если кровати нет, ставит колыбельку; второй раз отвлекли — сердится. */
    @GameTest(template = FLOOR, batch = "bedtime", timeoutTicks = 400)
    public static void bedtime(GameTestHelper h) {
        h.getLevel().setDayTime(14000);
        ServerPlayer p = player(h);
        NannyEntity nanny = h.spawn(MyMod.NANNY.get(), new BlockPos(2, 1, 2));
        nanny.leadToBed(p);
        h.succeedWhen(() -> {
            long cribs = BlockPos.betweenClosedStream(h.absolutePos(new BlockPos(-4, 0, -4)), h.absolutePos(new BlockPos(11, 3, 11)))
                    .filter(pos -> h.getLevel().getBlockState(pos).getBlock() instanceof com.iamababymod.block.CribBlock).count();
            h.assertTrue(cribs == 2, "колыбелька: " + cribs);
            nanny.discard();
            h.getLevel().setDayTime(6000);
        });
    }

    /** Детские способности: мягкая посадка и «я в домике». */
    @GameTest(template = FLOOR, batch = "powers")
    public static void powers(GameTestHelper h) {
        ServerPlayer p = player(h);
        h.assertTrue(com.iamababymod.diaper.BabyLogic.softness(p) == 1, "без подгузника жёстко");
        DiaperLogic.applyDiaper(p, p, new ItemStack(MyMod.DIAPER.get()));
        com.iamababymod.diaper.TightsLogic.putOn(p, new ItemStack(MyMod.TIGHTS.get()));
        h.assertTrue(com.iamababymod.diaper.BabyLogic.softness(p) < 0.55F, "подгузник и колготки смягчают падение");
        var husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(1, 2, 1));
        husk.setTarget(p);
        com.iamababymod.diaper.BabyLogic.hide(p);
        h.assertTrue(p.hasEffect(MyMod.SAFE_ZONE) && husk.getTarget() == null, "я в домике");
        husk.setTarget(p);
        h.assertTrue(husk.getTarget() == null, "домик не видно");
        husk.discard();
        h.succeed();
    }

    /** Колготки живут в своей ячейке, старые переезжают с места ботинок, надетые няней не снять пять минут. */
    @GameTest(template = FLOOR)
    public static void tightsSlot(GameTestHelper h) {
        ServerPlayer p = player(h);
        var feet = net.minecraft.world.entity.EquipmentSlot.FEET;
        p.setItemSlot(feet, dyed(MyMod.TIGHTS, PINK));
        p.tickCount = 20;
        com.iamababymod.diaper.TightsLogic.onTick(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(p));
        h.assertTrue(p.getItemBySlot(feet).isEmpty() && DiaperDesign.colorOf(com.iamababymod.diaper.TightsLogic.worn(p)) == PINK, "переехали в свою ячейку");
        com.iamababymod.diaper.TightsLogic.takeOff(p);
        h.assertTrue(!com.iamababymod.diaper.TightsLogic.wears(p) && has(p, MyMod.TIGHTS) == 1, "свои снимаются сразу");
        p.getInventory().clearContent();
        com.iamababymod.diaper.TightsLogic.dress(p, new ItemStack(MyMod.TIGHTS.get()));
        com.iamababymod.diaper.TightsLogic.takeOff(p);
        com.iamababymod.diaper.TightsLogic.click(p);
        h.assertTrue(com.iamababymod.diaper.TightsLogic.locked(p) && has(p, MyMod.TIGHTS) == 0, "бантик держит");
        DiaperData d = DiaperLogic.data(p);
        DiaperData copy = DiaperData.CODEC.parse(h.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE),
                DiaperData.CODEC.encodeStart(h.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE), d).getOrThrow()).getOrThrow();
        h.assertTrue(copy.tights.is(MyMod.TIGHTS) && copy.tightsLock == d.tightsLock, "сохраняются с миром");
        for (int i = 0; i < com.iamababymod.diaper.TightsLogic.LOCK; i++) {
            com.iamababymod.diaper.TightsLogic.onTick(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(p));
        }
        com.iamababymod.diaper.TightsLogic.click(p);
        h.assertTrue(!com.iamababymod.diaper.TightsLogic.wears(p) && p.inventoryMenu.getCarried().is(MyMod.TIGHTS), "через пять минут снимаются в инвентаре");
        h.succeed();
    }

    /** Холод забирает три сердечка и пять сытости, колготки возвращают, но не сразу. */
    @GameTest(template = FLOOR)
    public static void coldWeather(GameTestHelper h) {
        ServerPlayer p = player(h);
        p.getFoodData().setFoodLevel(18);
        for (int i = 0; i < 29; i++) com.iamababymod.diaper.ColdLogic.second(p, true);
        h.assertTrue(!p.hasEffect(MyMod.CHILLY), "сначала только мёрзнет");
        com.iamababymod.diaper.ColdLogic.second(p, true);
        h.assertTrue(p.hasEffect(MyMod.CHILLY) && p.getMaxHealth() == 14 && p.getFoodData().getFoodLevel() == 13, "замёрз: " + p.getMaxHealth() + " " + p.getFoodData().getFoodLevel());
        com.iamababymod.diaper.TightsLogic.putOn(p, new ItemStack(MyMod.TIGHTS.get()));
        com.iamababymod.diaper.ColdLogic.second(p, true);
        h.assertTrue(p.hasEffect(MyMod.CHILLY), "сразу не проходит");
        for (int i = 0; i < 19; i++) com.iamababymod.diaper.ColdLogic.second(p, true);
        h.assertTrue(!p.hasEffect(MyMod.CHILLY) && p.getMaxHealth() == 20 && p.getFoodData().getFoodLevel() == 18, "отогрелся в колготках");
        for (int i = 0; i < 100; i++) com.iamababymod.diaper.ColdLogic.second(p, true);
        h.assertTrue(!p.hasEffect(MyMod.CHILLY), "в колготках не мёрзнет");
        h.succeed();
    }

    /** Молоко и сон: после пробуждения сонливости нет. */
    @GameTest(template = FLOOR)
    public static void milkSleepIsOver(GameTestHelper h) {
        ServerPlayer p = player(h);
        DiaperLogic.onDrink(p);
        DiaperLogic.data(p).pacifier = true;
        h.assertTrue(p.hasEffect(MyMod.DROWSY), "выпил молоко");
        p.startSleeping(h.absolutePos(new BlockPos(3, 1, 3)));
        h.assertTrue(fallAsleep(p) > 0, "уснул");
        p.stopSleeping();
        SleepLogic.serverTick(p);
        h.assertTrue(!p.hasEffect(MyMod.DROWSY), "выспался");
        h.succeed();
    }

    /** Погоня с колготками: пятнадцать секунд форы, потом всё равно поймает. */
    @GameTest(template = FLOOR, batch = "tights", timeoutTicks = 500)
    public static void tightsChase(GameTestHelper h) {
        ServerPlayer p = player(h);
        NannyEntity nanny = h.spawn(MyMod.NANNY.get(), new BlockPos(2, 2, 2));
        nanny.playForTest(p, "tights_away");
        long start = h.getLevel().getGameTime();
        h.onEachTick(() -> { // убегает от няни по кругу
            if (!com.iamababymod.diaper.TightsLogic.wears(p)) {
                double a = (h.getLevel().getGameTime() - start) * 0.05;
                p.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(4 + Math.cos(a) * 8, 6, 4 + Math.sin(a) * 8)));
            }
        });
        h.succeedWhen(() -> {
            long ran = h.getLevel().getGameTime() - start;
            h.assertTrue(com.iamababymod.diaper.TightsLogic.wears(p), "ещё бежит");
            h.assertTrue(ran >= 290 && ran <= 310 && com.iamababymod.diaper.TightsLogic.locked(p), "поймала через " + ran);
            nanny.discard();
        });
    }

    /** На коне не уйти: вездесущность. */
    @GameTest(template = FLOOR, batch = "tightsFast", timeoutTicks = 200)
    public static void tightsOmnipresence(GameTestHelper h) {
        ServerPlayer p = player(h);
        NannyEntity nanny = h.spawn(MyMod.NANNY.get(), new BlockPos(2, 2, 2));
        nanny.playForTest(p, "tights_away");
        long start = h.getLevel().getGameTime();
        h.onEachTick(() -> {
            if (!com.iamababymod.diaper.TightsLogic.wears(p)) {
                p.setPos(p.position().add(0, 0, 0.8));
            }
        });
        h.succeedWhen(() -> {
            h.assertTrue(com.iamababymod.diaper.TightsLogic.wears(p), "ещё скачет");
            h.assertTrue(h.getLevel().getGameTime() - start < 60 && nanny.distanceTo(p) < 8, "догнала сразу: " + nanny.distanceTo(p));
            nanny.discard();
        });
    }

    /** Пинок: первый прощён, второй — бонк подушкой; чужому «Шишка стыда», другу минута в углу. */
    @GameTest(template = FLOOR, batch = "scold", timeoutTicks = 1600)
    public static void scolding(GameTestHelper h) {
        ServerPlayer rude = player(h), friend = player(h);
        NannyEntity nanny = h.spawnWithNoFreeWill(MyMod.NANNY.get(), new BlockPos(2, 2, 2));
        NannyEntity other = h.spawnWithNoFreeWill(MyMod.NANNY.get(), new BlockPos(5, 2, 5));
        for (int i = 0; i < 4; i++) give(other, friend, Items.CAKE);
        kick(h, nanny, rude);
        kick(h, other, friend);
        h.assertTrue(!nanny.isScolding() && !other.isScolding() && !nanny.isAngryAt(rude), "первый раз прощает любого");
        kick(h, nanny, rude);
        kick(h, other, friend);
        h.assertTrue(nanny.isScolding() && other.isScolding(), "второй подряд — уже нет");
        float health = rude.getHealth();
        h.runAfterDelay(90, () -> {
            h.assertTrue(rude.hasEffect(MyMod.SHAME) && rude.getMaxHealth() == 14 && nanny.isAngryAt(rude) && !nanny.isScolding(), "шишка стыда");
            h.assertTrue(rude.getHealth() >= Math.min(health, 14), "подушка не ранит");
            h.assertTrue(friend.hasEffect(MyMod.THINKING) && !friend.hasEffect(MyMod.SHAME) && !other.isAngryAt(friend), "друг думает в углу");
            h.assertTrue(friend.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) == 0, "стоим");
        });
        h.runAfterDelay(1400, () -> {
            h.assertTrue(!other.isScolding() && !friend.hasEffect(MyMod.THINKING), "минута прошла");
            nanny.discard();
            other.discard();
            h.succeed();
        });
    }

    private static void kick(GameTestHelper h, NannyEntity nanny, ServerPlayer p) {
        nanny.invulnerableTime = 0;
        nanny.hurt(h.getLevel().damageSources().playerAttack(p), 1);
    }

    private static NannyEntity safeNanny(GameTestHelper h, BlockPos at) {
        NannyEntity nanny = h.spawnWithNoFreeWill(MyMod.NANNY.get(), at);
        nanny.tickCount = 1;
        return nanny;
    }

    /** Ни в лодку, ни в вагонетку, ни на поводок; а старая лодка из сохранённого мира няню не теряет. */
    @GameTest(template = FLOOR, batch = "safety")
    public static void nannyRefuses(GameTestHelper h) {
        NannyEntity nanny = safeNanny(h, new BlockPos(2, 2, 2));
        var boat = h.spawn(net.minecraft.world.entity.EntityType.BOAT, new BlockPos(2, 2, 2));
        var cart = h.spawn(net.minecraft.world.entity.EntityType.MINECART, new BlockPos(5, 2, 5));
        h.assertTrue(!nanny.startRiding(boat) && !nanny.startRiding(cart, true) && !nanny.isPassenger(), "не садится даже силой");
        ServerPlayer p = player(h);
        give(nanny, p, Items.LEAD);
        h.assertTrue(!nanny.isLeashed() && p.getMainHandItem().getCount() == 1, "поводок не цепляется и не тратится");
        nanny.setLeashedTo(p, true);
        NannyEntity old = MyMod.NANNY.get().create(h.getLevel());
        h.assertTrue(old.startRiding(cart, true), "загрузилась вместе с вагонеткой");
        old.moveTo(cart.position());
        h.getLevel().addFreshEntity(old);
        h.runAfterDelay(20, () -> {
            h.assertTrue(!nanny.isPassenger() && !nanny.isLeashed(), "лодка не подобрала, силой надетый поводок снят");
            h.assertTrue(old.isAlive() && !old.isPassenger(), "слезла сама");
            nanny.discard();
            old.discard();
            boat.discard();
            cart.discard();
            h.succeed();
        });
    }

    /** Не умирает: от большого урона, от побоев без виноватого и от пустоты уходит домой целой. */
    @GameTest(template = FLOOR, batch = "safety2")
    public static void nannyGoesHome(GameTestHelper h) {
        NannyEntity nanny = safeNanny(h, new BlockPos(2, 2, 2));
        ServerPlayer p = player(h);
        h.runAfterDelay(5, () -> { // дом она запоминает сама
            var home = nanny.position();
            var away = h.absoluteVec(new net.minecraft.world.phys.Vec3(6.5, 2, 6.5));
            nanny.moveTo(away);
            nanny.hurt(h.getLevel().damageSources().playerAttack(p), 1000);
            h.assertTrue(nanny.isAlive() && nanny.getHealth() == nanny.getMaxHealth() && nanny.position().distanceTo(home) < 1 && nanny.isAngryAt(p) && !nanny.isScolding(), "ушла домой и дуется");
            nanny.moveTo(away);
            for (int i = 0; i < 5; i++) {
                h.assertTrue(nanny.position().distanceTo(away) < 1, "удар " + i + " ещё терпит");
                nanny.invulnerableTime = 0;
                nanny.hurt(h.getLevel().damageSources().magic(), 1);
            }
            h.assertTrue(nanny.position().distanceTo(home) < 1 && nanny.getHealth() == nanny.getMaxHealth(), "пятый лишний");
            nanny.moveTo(away);
            nanny.setHealth(0);
            nanny.die(h.getLevel().damageSources().magic());
            h.assertTrue(nanny.isAlive() && nanny.position().distanceTo(home) < 1, "и в обход hurt");
            nanny.moveTo(away);
            nanny.hurt(h.getLevel().damageSources().fellOutOfWorld(), 4);
            h.assertTrue(nanny.position().distanceTo(home) < 1, "из пустоты");
            nanny.kill();
            h.assertTrue(!nanny.isAlive(), "команда /kill работает");
            h.succeed();
        });
    }

    /** Из тесной загородки без крышки тихо уходит домой (стенки в два блока: над ними испытательная площадка закрыта барьером); с дверью, с другом внутри или на просторе это не клетка. */
    @GameTest(template = FLOOR, batch = "safety3", timeoutTicks = 500)
    public static void nannyUncaged(GameTestHelper h) {
        BlockPos in = new BlockPos(5, 2, 5);
        NannyEntity nanny = safeNanny(h, new BlockPos(2, 2, 2));
        h.runAfterDelay(5, () -> {
            var home = nanny.position();
            for (BlockPos pos : BlockPos.betweenClosed(in.offset(-1, 0, -1), in.offset(1, 1, 1))) {
                if (pos.getX() != in.getX() || pos.getZ() != in.getZ()) {
                    h.setBlock(pos, Blocks.IRON_BARS);
                }
            }
            BlockPos door = in.north();
            h.setBlock(door, Blocks.OAK_DOOR);
            h.setBlock(door.above(), Blocks.OAK_DOOR.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
            var cell = h.absoluteVec(new net.minecraft.world.phys.Vec3(5.5, 2, 5.5));
            nanny.moveTo(cell);
            nanny.safety().hurry();
            h.runAfterDelay(105, () -> {
                h.assertTrue(nanny.position().distanceTo(cell) < 1, "за дверью не заперта");
                h.setBlock(door.above(), Blocks.IRON_BARS);
                h.setBlock(door, Blocks.IRON_BARS);
                nanny.safety().hurry();
                h.runAfterDelay(105, () -> {
                    h.assertBlockPresent(Blocks.IRON_BARS, in.south());
                    h.assertTrue(nanny.position().distanceTo(home) < 1, "вышла из клетки домой: " + nanny.position() + " дом " + home + ", " + nanny.safety().state());
                    nanny.discard();
                    h.succeed();
                });
            });
        });
    }

    /** Клетка 5 на 5 снаружи рассыпается вся, даже если няня стояла в уголке. */
    @GameTest(template = FLOOR, batch = "safety5", timeoutTicks = 300)
    public static void nannyPunishesFromCorner(GameTestHelper h) {
        NannyEntity nanny = safeNanny(h, new BlockPos(2, 2, 2));
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(1, 2, 1), new BlockPos(5, 5, 5))) {
            boolean inside = pos.getX() > 1 && pos.getX() < 5 && pos.getZ() > 1 && pos.getZ() < 5 && pos.getY() < 5;
            h.setBlock(pos, inside ? Blocks.AIR : Blocks.OAK_PLANKS);
        }
        nanny.safety().hurry();
        h.runAfterDelay(110, () -> {
            for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(1, 2, 1), new BlockPos(5, 5, 5))) {
                h.assertBlockPresent(Blocks.AIR, pos);
            }
            nanny.discard();
            h.succeed();
        });
    }

    /** Закрытую клетку разносит, а сундук, бедрок, пол и стенку подальше не трогает; спросить об этом можно один раз. */
    @GameTest(template = FLOOR, batch = "safety4", timeoutTicks = 300)
    public static void nannyPunishes(GameTestHelper h) {
        BlockPos in = new BlockPos(3, 2, 3);
        NannyEntity nanny = safeNanny(h, in);
        ServerPlayer p = player(h);
        p.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(7.5, 2, 7.5)));
        for (BlockPos pos : BlockPos.betweenClosed(in.offset(-1, 0, -1), in.offset(1, 2, 1))) {
            if (pos.getX() != in.getX() || pos.getZ() != in.getZ() || pos.getY() == in.getY() + 2) {
                h.setBlock(pos, Blocks.STONE);
            }
        }
        h.setBlock(in.north(), Blocks.CHEST);
        h.setBlock(in.west(), Blocks.BEDROCK);
        h.setBlock(in.east(2), Blocks.OAK_PLANKS);
        h.setBlock(in.south(), Blocks.AIR); // щель у ног не выход
        var floor = h.getBlockState(in.below());
        nanny.safety().hurry();
        h.runAfterDelay(110, () -> {
            h.assertBlockPresent(Blocks.AIR, in.east());
            h.assertBlockPresent(Blocks.AIR, in.above(2));
            h.assertBlockPresent(Blocks.CHEST, in.north());
            h.assertBlockPresent(Blocks.BEDROCK, in.west());
            h.assertBlockPresent(Blocks.OAK_PLANKS, in.east(2));
            h.assertTrue(h.getBlockState(in.below()).equals(floor), "пол цел");
            var ask = com.iamababymod.entity.NannyDialog.NODES.get("kara");
            h.assertTrue(nanny.opensForTest(p, ask), "можно спросить");
            nanny.playForTest(p, "kara");
            h.assertTrue(!nanny.opensForTest(p, ask), "но один раз");
            NannyEntity other = safeNanny(h, new BlockPos(6, 2, 6));
            var killed = com.iamababymod.entity.NannyDialog.NODES.get("unkillable");
            h.assertTrue(!other.opensForTest(p, killed), "ещё никого не убивали");
            com.iamababymod.entity.Story.set(p, "nanny_killed");
            h.assertTrue(!other.opensForTest(p, killed), "незнакомая не расскажет");
            for (int i = 0; i < 2; i++) give(other, p, Items.CAKE);
            h.assertTrue(other.opensForTest(p, killed), "с двух сердечек расскажет");
            nanny.discard();
            other.discard();
            h.succeed();
        });
    }

    /** Тётя Кетер: три ответа, и каждый кончается обычным разговором. */
    @GameTest(template = FLOOR, batch = "tease")
    public static void auntieKeter(GameTestHelper h) {
        for (String id : List.of("k_tease_both", "k_tease_diaper", "k_tease_tights", "k_tease")) {
            for (int answer = 1; answer <= 3; answer++) {
                ServerPlayer p = player(h);
                NannyEntity keter = h.spawnWithNoFreeWill(MyMod.NANNY.get(), new BlockPos(2, 2, 2));
                CompoundTag tag = new CompoundTag();
                tag.putString("Style", "keter");
                keter.readAdditionalSaveData(tag);
                h.assertTrue(keter.isKeter(), "Кетер");
                keter.playForTest(p, id);
                h.assertTrue(com.iamababymod.entity.Story.has(p, "teased") && keter.onButton(p, "answer", answer), id + " ответ " + answer);
                keter.discard();
            }
        }
        h.succeed();
    }

    /** Манеж срастается, шарики и краска расходятся по всему, перелезть можно в обе стороны. */
    @GameTest(template = FLOOR)
    public static void playpen(GameTestHelper h) {
        ServerPlayer p = realPlayer(h);
        for (int x = 2; x <= 3; x++) for (int z = 2; z <= 3; z++) h.setBlock(new BlockPos(x, 1, z), MyMod.PLAYPEN.get());
        BlockPos a = new BlockPos(2, 1, 2), b = new BlockPos(3, 1, 3);
        for (int x = 2; x <= 3; x++) for (int z = 2; z <= 3; z++) {
            BlockPos at = h.absolutePos(new BlockPos(x, 1, z));
            h.getLevel().setBlockAndUpdate(at, net.minecraft.world.level.block.Block.updateFromNeighbourShapes(h.getLevel().getBlockState(at), h.getLevel(), at));
        }
        BlockState state = h.getBlockState(a);
        h.assertTrue(state.getValue(com.iamababymod.block.PlaypenBlock.side(net.minecraft.core.Direction.EAST)) && !state.getValue(com.iamababymod.block.PlaypenBlock.side(net.minecraft.core.Direction.WEST)), "бортик только снаружи " + state);
        h.assertTrue(com.iamababymod.block.PlaypenBlock.whole(h.getLevel(), h.absolutePos(a)).size() == 4, "один манеж");
        click(h, a, p, new ItemStack(Items.PINK_WOOL));
        h.assertTrue(h.getBlockState(b).getValue(com.iamababymod.block.PlaypenBlock.BALLS), "шарики везде");
        click(h, a, p, new ItemStack(Items.LIGHT_BLUE_DYE));
        h.assertTrue(h.getBlockState(b).getValue(com.iamababymod.block.Look.PROPERTY) == com.iamababymod.block.Look.BLUE, "покрасился весь");
        p.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(0.5, 1, 2.5)));
        click(h, a, p, ItemStack.EMPTY);
        h.assertTrue(p.blockPosition().equals(h.absolutePos(a)), "перелез внутрь " + p.position());
        p.setHealth(10);
        for (int i = 0; i < 110; i++) com.iamababymod.diaper.NurseryLogic.tick(p, h.getBlockState(a));
        h.assertTrue(p.hasEffect(net.minecraft.world.effect.MobEffects.REGENERATION), "в манеже отдыхаешь");
        h.setBlock(a.west(), Blocks.AIR); // в полу испытательной площадки тут камень
        h.assertTrue(com.iamababymod.block.PlaypenBlock.climb(p, h.absolutePos(a).west(), true) && p.blockPosition().equals(h.absolutePos(a).west()), "перелез наружу " + p.position());
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** Прыгунки: в такт всё выше, мимо — ниже; барабанить бесполезно. */
    @GameTest(template = FLOOR, timeoutTicks = 60)
    public static void jumperRhythm(GameTestHelper h) {
        ServerPlayer p = realPlayer(h);
        BlockPos pos = new BlockPos(3, 1, 3);
        h.setBlock(pos, MyMod.JUMPER.get());
        click(h, pos, p, ItemStack.EMPTY);
        h.assertTrue(p.getVehicle() instanceof com.iamababymod.entity.SeatEntity, "сел");
        var seat = (com.iamababymod.entity.SeatEntity) p.getVehicle();
        h.assertTrue(!seat.shouldRiderSit() && seat.length() < 15, "сначала качается тихонько");
        float low = 0, high = 0;
        for (int i = 0; i < 40; i++) {
            low = Math.max(low, seat.height());
            seat.hop(); // барабанит без разбора
            seat.tick();
        }
        h.assertTrue(seat.combo() <= 2, "барабанить бесполезно: " + seat.combo());
        for (int i = 0; i < 700 && seat.combo() < 25; i++) {
            if (seat.ready()) seat.hop();
            seat.tick();
            high = Math.max(high, seat.height());
        }
        h.assertTrue(seat.combo() == 25 && high > 0.9F && high <= 1 && low < 0.4F, "в такт " + seat.combo() + " " + low + " " + high);
        h.assertTrue(p.hasEffect(MyMod.ZOOMIES), "награда за десять");
        for (int i = 0; i < 70; i++) seat.tick();
        h.assertTrue(seat.combo() == 0 && seat.length() < 22, "пропустил и притих " + seat.combo() + " " + seat.length());
        p.stopRiding();
        seat.tick();
        h.assertTrue(seat.isRemoved(), "встал, сиденье убралось");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** Стульчик: еда на столик, четыре «ам», миска возвращается, за столом сытнее. */
    @GameTest(template = FLOOR)
    public static void highChair(GameTestHelper h) {
        ServerPlayer p = realPlayer(h);
        BlockPos pos = new BlockPos(3, 1, 3);
        h.setBlock(pos, MyMod.HIGH_CHAIR.get());
        p.getFoodData().setFoodLevel(6);
        click(h, pos, p, new ItemStack(MyMod.SEMOLINA.get()));
        var chair = (com.iamababymod.block.NurseryBlock.Entity) h.getLevel().getBlockEntity(h.absolutePos(pos));
        h.assertTrue(chair.tray.is(MyMod.SEMOLINA) && p.getMainHandItem().isEmpty(), "манка на столике");
        click(h, pos, p, ItemStack.EMPTY);
        h.assertTrue(p.getVehicle() instanceof com.iamababymod.entity.SeatEntity seat && seat.shouldRiderSit(), "сел за стол");
        for (int i = 0; i < 3; i++) com.iamababymod.block.HighChairBlock.act(p, chair);
        h.assertTrue(p.getFoodData().getFoodLevel() == 6 && chair.bites == 3, "ещё не доел");
        com.iamababymod.block.HighChairBlock.act(p, chair);
        h.assertTrue(p.getFoodData().getFoodLevel() == 14 && chair.tray.isEmpty() && has(p, Items.BOWL) == 1, "съел сам: " + p.getFoodData().getFoodLevel() + " " + has(p, Items.BOWL));
        p.stopRiding();
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** Качалка: лёг и поехал, кнопки по кругу, краска меняет вид, убаюкивает, пустая выключается. */
    @GameTest(template = FLOOR)
    public static void rocker(GameTestHelper h) {
        ServerPlayer p = realPlayer(h);
        BlockPos pos = new BlockPos(3, 1, 3), at = h.absolutePos(pos);
        var level = h.getLevel();
        for (var kind : com.iamababymod.block.RockerBlock.Kind.values()) {
            h.setBlock(pos, MyMod.ROCKERS.get(kind).get());
            h.assertTrue(level.getBlockEntity(at) instanceof com.iamababymod.block.NurseryBlock.Entity, "качалка " + kind);
        }
        h.setBlock(pos, MyMod.ROCKERS.get(com.iamababymod.block.RockerBlock.Kind.MIDNIGHT).get());
        click(h, pos, p, new ItemStack(Items.PINK_DYE));
        h.assertTrue(h.getBlockState(pos).is(MyMod.ROCKERS.get(com.iamababymod.block.RockerBlock.Kind.BUNNY)), "краска меняет вид");
        BlockPos behind = pos.relative(h.getBlockState(pos).getValue(com.iamababymod.block.RockerBlock.FACING).getOpposite()).above();
        h.setBlock(behind, Blocks.STONE);
        h.assertFalse(com.iamababymod.block.RockerBlock.roomy(level, at, h.getBlockState(pos)), "голове тесно");
        h.setBlock(behind, Blocks.AIR);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(at).add(0, 0.4, 0), net.minecraft.core.Direction.UP, at, false);
        h.getBlockState(pos).useWithoutItem(level, p, hit);
        var block = (com.iamababymod.block.NurseryBlock.Entity) level.getBlockEntity(at);
        h.assertTrue(p.getVehicle() instanceof com.iamababymod.entity.SeatEntity seat && seat.rocking() && !seat.shouldRiderSit() && block.speed == 1, "лёг и поехал");
        var seat = (com.iamababymod.entity.SeatEntity) p.getVehicle();
        h.assertTrue(Math.abs(p.getEyeY() - at.getY() - com.iamababymod.entity.SeatEntity.LYING_EYES) < 0.02 && !p.isInWall(), "глаза у подголовника " + (p.getEyeY() - at.getY()));
        for (int want : new int[] {2, 3, 0, 1}) {
            com.iamababymod.block.RockerBlock.press(p, block, false);
            h.assertTrue(block.speed == want, "скорость " + want);
        }
        for (int want : new int[] {1, 2, 3, 0, 1}) {
            com.iamababymod.block.RockerBlock.press(p, block, true);
            h.assertTrue(block.tune == want, "мелодия " + want);
            for (int i = 0; i < 400; i++) com.iamababymod.block.RockerBlock.serverTick(level, at, block);
        }
        p.getStats().setValue(p, net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.TIME_SINCE_REST), 100000);
        for (int i = 1; i <= 1200; i++) seat.lull(p, i);
        h.assertTrue(p.hasEffect(net.minecraft.world.effect.MobEffects.REGENERATION)
                && p.getStats().getValue(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.TIME_SINCE_REST)) == 0, "убаюкало");
        p.stopRiding();
        seat.tick();
        h.assertTrue(seat.isRemoved(), "встал");
        for (int i = 0; i < 1300; i++) com.iamababymod.block.RockerBlock.serverTick(level, at, block);
        h.assertTrue(block.speed == 0 && block.tune == 0, "пустая выключилась");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** Коляска: разложил, перекрасил, сел, капюшон, поворот, мини-игра, сон, друг катит, сложил обратно. */
    @GameTest(template = FLOOR)
    public static void stroller(GameTestHelper h) {
        ServerPlayer p = realPlayer(h), friend = player(h);
        var level = h.getLevel();
        BlockPos at = h.absolutePos(new BlockPos(3, 2, 3));
        ItemStack folded = new ItemStack(MyMod.STROLLER_ITEMS.get(com.iamababymod.block.RockerBlock.Kind.MIDNIGHT).get());
        p.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 2, 1.5)));
        p.setItemInHand(InteractionHand.MAIN_HAND, folded);
        folded.useOn(new net.minecraft.world.item.context.UseOnContext(p, InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(at).add(0, 0.5, 0), net.minecraft.core.Direction.UP, at, false)));
        var found = level.getEntitiesOfClass(com.iamababymod.entity.StrollerEntity.class, new net.minecraft.world.phys.AABB(at).inflate(3));
        h.assertTrue(found.size() == 1 && folded.isEmpty(), "разложилась " + found.size() + folded + level.getBlockState(at) + level.getBlockState(at.above()));
        var s = found.getFirst();
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.PINK_DYE));
        s.interact(p, InteractionHand.MAIN_HAND);
        h.assertTrue(s.kind() == com.iamababymod.block.RockerBlock.Kind.BUNNY && !p.isPassenger(), "перекрасилась");
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        s.interact(p, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getVehicle() == s, "сел");
        h.assertFalse(s.hurt(p.damageSources().playerAttack(friend), 1) || s.isRemoved(), "с седоком не сломать");
        s.press(p, false);
        s.press(p, true);
        h.assertTrue(s.hoodUp() && s.flipped() && Math.abs(net.minecraft.util.Mth.wrapDegrees(s.face() - s.getYRot())) > 179, "капюшон и поворот");
        s.finishGame(p, com.iamababymod.entity.StrollerEntity.Result.SLEPT);
        h.assertTrue(s.state() == com.iamababymod.entity.StrollerEntity.State.RIDE, "без колыбельной не уснёт");
        for (int i = 0; i < 60; i++) com.iamababymod.diaper.ColdLogic.second(p, true);
        h.assertFalse(p.hasEffect(MyMod.CHILLY), "под капюшоном тепло");
        s.setYRot(0);
        friend.setPos(s.handle());
        friend.setYRot(0);
        s.grab(friend);
        h.assertTrue(s.hasPusher(), "друг взялся");
        s.grab(friend);
        h.assertFalse(s.hasPusher(), "и отпустил");
        double z = s.getZ();
        for (int i = 0; i < 10; i++) s.drive(new net.minecraft.world.phys.Vec3(0, 0, 0.12));
        h.assertTrue(s.getZ() - z > 1, "едет: " + (s.getZ() - z));
        p.stopRiding();
        h.assertTrue(!p.isPassenger() && s.hurt(p.damageSources().playerAttack(p), 1) && s.isRemoved(), "сложил");
        level.getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** Прогулка: няня берётся с двух сердечек, катит, поёт, а после проигрыша везёт спящего дальше. */
    @GameTest(template = FLOOR, batch = "stroll", timeoutTicks = 1600)
    public static void nannyStroll(GameTestHelper h) {
        ServerPlayer p = realPlayer(h);
        var level = h.getLevel();
        NannyEntity nanny = h.spawn(MyMod.NANNY.get(), new BlockPos(1, 2, 1));
        var s = MyMod.STROLLER.get().create(level);
        s.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 2, 3.5)));
        level.addFreshEntity(s);
        p.startRiding(s, true);
        double[] rolled = {0};
        net.minecraft.world.phys.Vec3[] last = {s.position()};
        h.onEachTick(() -> {
            rolled[0] += last[0].distanceTo(s.position());
            last[0] = s.position();
        });
        h.startSequence().thenExecuteAfter(60, () -> {
            h.assertFalse(nanny.stroll().pushing(), "незнакомца не катает");
            for (int i = 0; i < 4; i++) {
                p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CAKE));
                nanny.interact(p, InteractionHand.MAIN_HAND);
            }
            nanny.closeTalks();
        }).thenWaitUntil(() -> h.assertTrue(nanny.stroll().pushing(), "взялась за ручку")).thenExecute(() -> rolled[0] = 0)
                .thenWaitUntil(() -> h.assertTrue(rolled[0] > 3, "проехали " + rolled[0]))
                .thenWaitUntil(() -> h.assertTrue(p.getVehicle() == s && nanny.position().multiply(1, 0, 1).distanceTo(s.handle().multiply(1, 0, 1)) < 1, "няня у ручки: " + nanny.position().distanceTo(s.handle()))).thenExecute(() -> {
                    nanny.stroll().startSong();
                    h.assertTrue(s.state() == com.iamababymod.entity.StrollerEntity.State.LULLABY, "поёт");
                }).thenExecuteAfter(20, () -> {
                    s.finishGame(p, com.iamababymod.entity.StrollerEntity.Result.SLEPT);
                    h.assertTrue(s.state() == com.iamababymod.entity.StrollerEntity.State.DOZE && nanny.stroll().pushing(), "уснул, а няня катает");
                    rolled[0] = 0;
                }).thenWaitUntil(() -> h.assertTrue(rolled[0] > 1.5, "везёт спящего"))
                .thenExecute(() -> {
                    h.assertTrue(s.state() == com.iamababymod.entity.StrollerEntity.State.DOZE, "ещё спит");
                    s.press(p, true);
                    h.assertTrue(s.state() == com.iamababymod.entity.StrollerEntity.State.RIDE, "проснулся");
                    p.stopRiding();
                }).thenExecuteAfter(5, () -> {
                    h.assertFalse(nanny.stroll().pushing(), "прогулка окончена");
                    s.discard();
                    level.getServer().getPlayerList().remove(p);
                }).thenSucceed();
    }

    private static void befriend(NannyEntity nanny, ServerPlayer p) {
        for (int i = 0; i < 4; i++) {
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CAKE));
            nanny.interact(p, InteractionHand.MAIN_HAND);
        }
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        nanny.closeTalks();
    }

    /** Крепость, бой подушками до пяти и острова Страны снов. */
    @GameTest(template = FLOOR, timeoutTicks = 500)
    public static void fortAndPillows(GameTestHelper h) {
        ServerPlayer p = realPlayer(h);
        p.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 2, 3.5)));
        for (int x = 2; x <= 4; x++) {
            for (int z = 2; z <= 4; z++) {
                boolean door = x == 3 && z == 2;
                if ((x != 3 || z != 3) && !door) {
                    h.setBlock(new BlockPos(x, 2, z), MyMod.CUSHION.get());
                    h.setBlock(new BlockPos(x, 3, z), MyMod.CUSHION.get());
                }
            }
        }
        BlockPos feet = h.absolutePos(new BlockPos(3, 2, 3));
        h.assertTrue(!com.iamababymod.diaper.FortLogic.fort(h.getLevel(), feet), "без пледа не крепость");
        for (int x = 2; x <= 4; x++) {
            for (int z = 2; z <= 4; z++) {
                h.setBlock(new BlockPos(x, 4, z), MyMod.BLANKET.get());
            }
        }
        com.iamababymod.diaper.FortLogic.check(p);
        h.assertTrue(com.iamababymod.diaper.FortLogic.inside(p) && com.iamababymod.entity.Story.has(p, "fort"), "в крепости");
        var zombie = net.minecraft.world.entity.EntityType.ZOMBIE.create(h.getLevel());
        zombie.setTarget(p);
        h.assertTrue(zombie.getTarget() == null, "монстр не видит");
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(2, 2, 2), new BlockPos(4, 4, 4))) {
            h.setBlock(pos, Blocks.AIR);
        }
        com.iamababymod.diaper.FortLogic.check(p);
        h.assertTrue(!com.iamababymod.diaper.FortLogic.inside(p), "крепости нет");

        BlockPos sky = h.absolutePos(new BlockPos(3, 2, 3)).above(80); // высоко над остальными проверками
        for (var kind : com.iamababymod.diaper.DreamBuilder.Island.values()) {
            com.iamababymod.diaper.DreamBuilder.island(h.getLevel(), sky, kind, h.getLevel().random);
            int chests = 0;
            for (BlockPos pos : BlockPos.betweenClosed(sky.offset(-12, -10, -12), sky.offset(12, 18, 12))) {
                chests += h.getLevel().getBlockState(pos).is(MyMod.STAR_CHEST) ? 1 : 0;
                h.getLevel().setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            }
            h.assertTrue(chests == 1, kind + ": сундучков " + chests);
        }
        h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(sky).inflate(20)).forEach(net.minecraft.world.entity.Entity::discard);
        ItemStack star = new ItemStack(MyMod.DREAM_STAR.get());
        p.setItemInHand(InteractionHand.MAIN_HAND, star);
        star.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(com.iamababymod.diaper.DreamLand.promised(p) && p.getMainHandItem().isEmpty(), "звёздочка под подушкой");

        NannyEntity nanny = h.spawn(MyMod.NANNY.get(), new BlockPos(1, 2, 1));
        h.startSequence().thenExecuteAfter(5, () -> {
            nanny.pillow().hit(p);
            h.assertTrue(!nanny.pillow().active(), "с незнакомцем не дерётся");
            befriend(nanny, p);
            nanny.pillow().hit(p);
            h.assertTrue(nanny.pillow().active() && has(p, MyMod.PILLOW) > 0 && nanny.getMainHandItem().is(MyMod.PILLOW), "вызов принят");
        }).thenExecuteFor(330, () -> {
            if (nanny.pillow().active()) {
                nanny.pillow().hit(p);
            }
        }).thenExecute(() -> {
            h.assertTrue(!nanny.pillow().active() && com.iamababymod.entity.Story.has(p, "pillow") && nanny.getMainHandItem().isEmpty(), "бой окончен");
            h.assertTrue(com.iamababymod.entity.Story.has(p, "pillow_won") ? has(p, MyMod.CUSHION) == 4 : has(p, Items.COOKIE) >= 2, "награда");
            h.getLevel().getServer().getPlayerList().remove(p);
        }).thenSucceed();
    }

    private static void play(NannyEntity nanny, ServerPlayer p, com.iamababymod.entity.NannyStyle style, String node) {
        nanny.setStyle(style);
        nanny.closeTalks();
        nanny.playForTest(p, node);
        nanny.closeTalks();
    }

    private static boolean opens(NannyEntity nanny, ServerPlayer p, String node) {
        return nanny.isOpenForTest(p, node);
    }

    /** Девять поручений: каждое берётся, делается по-настоящему и приносит бусинку. Потом гостья, песенка и тайна. */
    @GameTest(template = FLOOR, batch = "errands", timeoutTicks = 400)
    public static void errands(GameTestHelper h) {
        ServerPlayer p = realPlayer(h);
        NannyEntity nanny = h.spawnWithNoFreeWill(MyMod.NANNY.get(), new BlockPos(2, 2, 2));
        befriend(nanny, p);
        p.getInventory().selected = 8; // чтобы вещи в руке не затирали карман
        for (var style : com.iamababymod.entity.NannyStyle.values()) {
            String id = style.id();
            if (style == com.iamababymod.entity.NannyStyle.KETER) {
                continue;
            }
            nanny.setStyle(style);
            h.assertTrue(opens(nanny, p, "e_" + id), id + ": поручения нет");
            h.assertTrue(!opens(nanny, p, "e_lost") || com.iamababymod.entity.Errands.beads(p) != 0, "браслета ещё не было");
            if (style == com.iamababymod.entity.NannyStyle.CHESTNUT) {
                play(nanny, p, style, "e_chestnut_done");
                h.assertTrue(com.iamababymod.entity.Errands.has(p, style), "загадки");
                continue;
            }
            com.iamababymod.entity.Errands.did(p, style);
            h.assertTrue(!com.iamababymod.entity.Errands.ready(p, style), id + ": не взято, а засчитано");
            play(nanny, p, style, "e_" + id + "_yes");
            h.assertTrue(opens(nanny, p, "e_" + id + "_wait") && !opens(nanny, p, "e_" + id + "_done"), id + ": рано");
            switch (style) {
                case CLASSIC -> {
                    p.getInventory().add(new ItemStack(Items.POPPY, 3));
                    h.assertTrue(!com.iamababymod.entity.Errands.ready(p, style), "одинаковые цветы не годятся");
                    p.getInventory().add(new ItemStack(Items.DANDELION));
                    p.getInventory().add(new ItemStack(Items.CORNFLOWER));
                }
                case SUNNY -> {
                    var cow = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.COW, new BlockPos(1, 2, 1));
                    var pig = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.PIG, new BlockPos(3, 2, 1));
                    var hen = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.CHICKEN, new BlockPos(1, 2, 3));
                    for (var feed : List.of(java.util.Map.entry(cow, Items.WHEAT), java.util.Map.entry(cow, Items.WHEAT), java.util.Map.entry(pig, Items.WHEAT), java.util.Map.entry(pig, Items.CARROT))) {
                        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(feed.getValue()));
                        p.interactOn(feed.getKey(), InteractionHand.MAIN_HAND);
                    }
                    h.assertTrue(!com.iamababymod.entity.Errands.ready(p, style), "двое, а не трое");
                    p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT_SEEDS));
                    p.interactOn(hen, InteractionHand.MAIN_HAND);
                    p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
                    List.of(cow, pig, hen).forEach(net.minecraft.world.entity.Entity::discard);
                }
                case MAID -> {
                    for (int i = 0; i < 12; i++) {
                        BlockPos grass = new BlockPos(1, 2, 1);
                        h.setBlock(grass, Blocks.OAK_LEAVES);
                        p.gameMode.destroyBlock(h.absolutePos(grass));
                    }
                    var found = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(6), e -> e.getItem().is(MyMod.BUNNY_BUTTON));
                    h.assertTrue(!found.isEmpty(), "пуговка нашлась");
                    found.forEach(net.minecraft.world.entity.Entity::discard);
                    p.getInventory().add(new ItemStack(MyMod.BUNNY_BUTTON.get()));
                }
                case MOON -> p.getInventory().add(new ItemStack(MyMod.DREAM_STAR.get()));
                case HONEY -> {
                    h.setBlock(new BlockPos(4, 1, 4), Blocks.GRASS_BLOCK);
                    for (int i = 0; i < 5; i++) {
                        h.setBlock(new BlockPos(4, 2, 4), Blocks.AIR);
                        BlockPos soil = h.absolutePos(new BlockPos(4, 1, 4));
                        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.OAK_SAPLING));
                        p.gameMode.useItemOn(p, h.getLevel(), p.getMainHandItem(), InteractionHand.MAIN_HAND,
                                new net.minecraft.world.phys.BlockHitResult(soil.getCenter().add(0, 0.5, 0), net.minecraft.core.Direction.UP, soil, false));
                    }
                    h.setBlock(new BlockPos(4, 2, 4), Blocks.AIR);
                    p.getInventory().clearOrCountMatchingItems(s -> s.is(Items.OAK_SAPLING), -1, p.inventoryMenu.getCraftSlots());
                }
                default -> {
                    for (int i = 0; i < com.iamababymod.entity.Errands.need(style); i++) {
                        com.iamababymod.entity.Errands.did(p, style);
                    }
                }
            }
            h.assertTrue(opens(nanny, p, "e_" + id + "_done") && !opens(nanny, p, "e_" + id + "_wait"), id + ": сделано, а няня не верит");
            play(nanny, p, style, "e_" + id + "_done");
            h.assertTrue(com.iamababymod.entity.Errands.has(p, style) && !opens(nanny, p, "e_" + id) && !opens(nanny, p, "e_" + id + "_done"), id + ": бусинка");
        }
        h.assertTrue(has(p, MyMod.BRACELET) == 1 && has(p, MyMod.DREAM_STAR) == 0 && has(p, MyMod.BUNNY_BUTTON) == 0 && has(p, Items.POPPY) == 2, "браслет один, вещи отданы");
        ItemStack bracelet = find(p, MyMod.BRACELET.get());
        h.assertTrue(com.iamababymod.item.BraceletItem.beads(bracelet) == 511 && com.iamababymod.entity.Story.has(p, "sisters"), "девять бусинок");
        h.assertTrue(opens(nanny, p, "e_sisters") && !opens(nanny, p, "e_call"), "пора к Кетер, звать больше некого");
        nanny.setStyle(com.iamababymod.entity.NannyStyle.KETER);
        h.assertTrue(opens(nanny, p, "k_secret") && !opens(nanny, p, "e_sisters"), "Кетер готова рассказать");
        play(nanny, p, com.iamababymod.entity.NannyStyle.KETER, "k_secret_ten");
        h.assertTrue(com.iamababymod.item.BraceletItem.beads(find(p, MyMod.BRACELET.get())) == com.iamababymod.item.BraceletItem.ALL && !opens(nanny, p, "k_secret"), "десятая");
        p.getInventory().clearContent();
        nanny.setStyle(com.iamababymod.entity.NannyStyle.HONEY);
        h.assertTrue(opens(nanny, p, "e_lost") && opens(nanny, p, "n_secret"), "потерялся");
        play(nanny, p, com.iamababymod.entity.NannyStyle.HONEY, "e_lost");
        ItemStack again = find(p, MyMod.BRACELET.get());
        h.assertTrue(com.iamababymod.item.BraceletItem.beads(again) == com.iamababymod.item.BraceletItem.ALL, "бусинки вернулись");
        nanny.discard();

        // Гостья: приходит недостающая сестра, вторую не зовут, уходит сама
        ServerPlayer q = realPlayer(h);
        NannyEntity host = h.spawnWithNoFreeWill(MyMod.NANNY.get(), new BlockPos(2, 2, 2));
        befriend(host, q);
        play(host, q, com.iamababymod.entity.NannyStyle.CHESTNUT, "e_chestnut_done");
        h.assertTrue(opens(host, q, "e_call"), "можно звать");
        host.playForTest(q, "e_call");
        host.playForTest(q, "e_call");
        host.closeTalks();
        var guests = h.getLevel().getEntitiesOfClass(NannyEntity.class, host.getBoundingBox().inflate(6), NannyEntity::isVisitor);
        h.assertTrue(guests.size() == 1 && guests.get(0).getStyle() != com.iamababymod.entity.NannyStyle.CHESTNUT && opens(guests.get(0), q, "e_" + guests.get(0).getStyle().id()), "гостья одна и с поручением: " + guests.size());
        NannyEntity guest = guests.get(0);
        guest.sendHomeForTest();
        var husk = new net.minecraft.world.entity.monster.Monster[1];
        h.startSequence().thenExecuteAfter(30, () -> { // гостья ушла, прогнать его некому
            h.assertTrue(guest.isRemoved(), "гостья ушла домой");
            host.discard(); // чтобы некому было прогнать пустынника раньше песенки
            husk[0] = h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.HUSK, new BlockPos(1, 2, 4));
            p.setItemInHand(InteractionHand.MAIN_HAND, again);
            again.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        }).thenExecuteFor(100, () -> com.iamababymod.item.BraceletItem.tick(p)).thenExecute(() -> {
            h.assertTrue(husk[0].hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN) && p.hasEffect(net.minecraft.world.effect.MobEffects.REGENERATION), "песенка убаюкала");
            husk[0].discard();
            h.getLevel().getServer().getPlayerList().remove(p);
            h.getLevel().getServer().getPlayerList().remove(q);
        }).thenSucceed();
    }

    /** Прятки: считает, в сундуке не видно, проверила сундук — нашла; не успела — победа. */
    @GameTest(template = FLOOR, timeoutTicks = 400)
    public static void hideAndSeek(GameTestHelper h) {
        ServerPlayer p = realPlayer(h);
        p.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 2, 3.5)));
        NannyEntity nanny = h.spawn(MyMod.NANNY.get(), new BlockPos(1, 2, 1));
        BlockPos chest = new BlockPos(5, 2, 5);
        h.setBlock(chest, Blocks.CHEST);
        h.startSequence().thenExecuteAfter(5, () -> {
            befriend(nanny, p);
            nanny.hide().begin(p);
        }).thenExecuteAfter(25, () -> {
            h.assertTrue(nanny.hide().active() && !nanny.hide().seeking() && nanny.getAction() == NannyEntity.Action.COUNT, "считает: " + nanny.getAction());
            var event = new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock(p, InteractionHand.MAIN_HAND, h.absolutePos(chest),
                    new net.minecraft.world.phys.BlockHitResult(h.absolutePos(chest).getCenter(), net.minecraft.core.Direction.UP, h.absolutePos(chest), false));
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
            h.assertTrue(event.isCanceled() && com.iamababymod.entity.NannyHide.hidden(p), "спрятался в сундук");
            nanny.hide().skipForTest(com.iamababymod.entity.NannyHide.COUNT * 20 - 1);
        }).thenExecuteAfter(40, () -> {
            h.assertTrue(nanny.hide().seeking() && com.iamababymod.entity.NannyHide.hidden(p), "ищет");
            nanny.hide().checkForTest();
        }).thenExecuteAfter(5, () -> {
            h.assertTrue(!nanny.hide().active() && !p.isPassenger() && com.iamababymod.entity.Story.has(p, "hide_found") && !com.iamababymod.entity.Story.has(p, "hide_won"), "нашла");
            nanny.hide().begin(p);
            nanny.hide().skipForTest(com.iamababymod.entity.NannyHide.COUNT * 20 - 1);
            com.iamababymod.entity.HideEntity.hide(p, h.absolutePos(chest));
        }).thenExecuteAfter(5, () -> nanny.hide().skipForTest(com.iamababymod.entity.NannyHide.LIMIT - 1)).thenExecuteAfter(5, () -> {
            h.assertTrue(!nanny.hide().active() && !p.isPassenger() && com.iamababymod.entity.Story.has(p, "hide_won") && p.getInventory().hasAnyMatching(s -> s.is(Items.COOKIE)), "победа и печенье");
            h.getLevel().getServer().getPlayerList().remove(p);
        }).thenSucceed();
    }

    /** Качели раскачиваются в такт и от няни, горка спускает вниз, песочница считает куличики. */
    @GameTest(template = FLOOR, timeoutTicks = 500)
    public static void playground(GameTestHelper h) {
        ServerPlayer p = realPlayer(h);
        BlockPos sand = new BlockPos(1, 2, 5), swing = new BlockPos(3, 2, 3), slide = new BlockPos(5, 2, 4);
        h.setBlock(sand, MyMod.SANDBOX.get());
        for (int i = 1; i <= 4; i++) {
            click(h, sand, p, ItemStack.EMPTY);
            h.assertTrue(h.getBlockState(sand).getValue(com.iamababymod.block.SandboxBlock.CAKES) == i, "куличик " + i);
        }
        click(h, sand, p, ItemStack.EMPTY);
        h.assertTrue(h.getBlockState(sand).getValue(com.iamababymod.block.SandboxBlock.CAKES) == 0 && com.iamababymod.entity.Story.has(p, "sand"), "бух");
        h.setBlock(sand, Blocks.AIR);
        h.setBlock(swing, MyMod.SWING.get());
        click(h, swing, p, ItemStack.EMPTY);
        var seat = (com.iamababymod.entity.SeatEntity) p.getVehicle();
        h.assertTrue(seat.swinging() && seat.shouldRiderSit(), "сел на качели");
        NannyEntity nanny = h.spawn(MyMod.NANNY.get(), new BlockPos(1, 2, 1));
        befriend(nanny, p);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(seat.combo() >= 3, "няня раскачала: " + seat.combo() + " " + nanny.getAction())).thenExecute(() -> {
            h.assertTrue(com.iamababymod.entity.Story.has(p, "swing"), "записано");
            p.stopRiding();
            nanny.discard();
            h.setBlock(swing, Blocks.AIR);
            h.setBlock(slide, MyMod.SLIDE.get());
        }).thenExecuteAfter(5, () -> {
            click(h, slide, p, ItemStack.EMPTY);
            h.assertTrue(p.getVehicle() instanceof com.iamababymod.entity.SeatEntity s && s.sliding(), "на горке");
        }).thenExecuteAfter(45, () -> {
            h.assertTrue(!p.isPassenger() && com.iamababymod.entity.Story.has(p, "slide"), "съехал");
            double z = p.getZ() - h.absolutePos(slide).getCenter().z;
            h.assertTrue(z < -1.2, "внизу перед горкой: " + z);
            h.getLevel().getServer().getPlayerList().remove(p);
        }).thenSucceed();
    }

    /** Лужа: без сапожек няня дарит пару, в сапожках семь прыжков подряд; снеговик собирается и разбирается; санки едут с горки. */
    @GameTest(template = FLOOR, timeoutTicks = 400)
    public static void weather(GameTestHelper h) {
        ServerPlayer p = realPlayer(h);
        BlockPos puddle = new BlockPos(3, 2, 3), snow = new BlockPos(1, 2, 1);
        h.setBlock(puddle, MyMod.PUDDLE.get().defaultBlockState().setValue(com.iamababymod.block.PuddleBlock.SIZE, 2));
        p.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 2, 3.5)));
        NannyEntity nanny = h.spawn(MyMod.NANNY.get(), new BlockPos(5, 2, 5));
        com.iamababymod.diaper.WeatherLogic.splash(p, h.absolutePos(puddle));
        ItemStack boots = find(p, MyMod.RUBBER_BOOTS);
        h.assertTrue(!boots.isEmpty() && com.iamababymod.entity.Story.has(p, "wet_socks") && !com.iamababymod.entity.Story.has(p, "puddle"), "няня подарила сапожки");
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, boots.copy());
        for (int i = 0; i < 7; i++) {
            h.setBlock(puddle, MyMod.PUDDLE.get().defaultBlockState().setValue(com.iamababymod.block.PuddleBlock.SIZE, 2));
            com.iamababymod.diaper.WeatherLogic.splash(p, h.absolutePos(puddle));
        }
        h.assertTrue(com.iamababymod.entity.Story.has(p, "puddle") && p.hasEffect(MyMod.ZOOMIES), "прыжки в сапожках");
        var done = h.getLevel().getServer().getAdvancements().get(MyMod.id("puddle"));
        h.assertTrue(p.getAdvancements().getOrStartProgress(done).isDone(), "достижение за семь прыжков");
        h.setBlock(puddle, MyMod.PUDDLE.get());
        com.iamababymod.block.PuddleBlock.shrink(h.getLevel(), h.absolutePos(puddle), h.getBlockState(puddle));
        h.assertBlockPresent(Blocks.AIR, puddle);
        nanny.discard();

        h.setBlock(snow, MyMod.SNOWMAN.get());
        for (ItemLike item : List.of(Items.CARROT)) { // рано: головы ещё нет
            click(h, snow, p, new ItemStack(item));
            h.assertTrue(!h.getBlockState(snow).getValue(com.iamababymod.block.SnowmanBlock.NOSE), "нос без головы");
        }
        for (ItemLike item : List.of(MyMod.SNOWMAN_ITEM, MyMod.SNOWMAN_ITEM, Items.COAL, Items.CARROT, Items.LIGHT_BLUE_WOOL)) {
            click(h, snow, p, new ItemStack(item));
        }
        var man = h.getBlockState(snow);
        h.assertTrue(com.iamababymod.block.SnowmanBlock.finished(man) && man.getValue(com.iamababymod.block.Look.PROPERTY) == com.iamababymod.block.Look.BLUE && com.iamababymod.entity.Story.has(p, "snowman"), "снеговик: " + man);
        click(h, snow, p, ItemStack.EMPTY);
        h.assertTrue(p.hasEffect(MyMod.GIGGLES), "обнял");
        var drops = net.minecraft.world.level.block.Block.getDrops(man, h.getLevel(), h.absolutePos(snow), null);
        h.assertTrue(drops.size() == 4 && drops.stream().anyMatch(s -> s.is(MyMod.SNOWMAN_ITEM) && s.getCount() == 3), "добыча: " + drops);
        h.setBlock(snow, Blocks.AIR);

        for (int x = 2; x <= 4; x++) { // горка в три ступеньки, спуск на север
            for (int z = 3; z <= 6; z++) {
                for (int y = 2; y <= z - 2; y++) {
                    h.setBlock(new BlockPos(x, y, z), Blocks.SNOW_BLOCK);
                }
            }
        }
        for (int x = 2; x <= 4; x++) {
            for (int z = 0; z <= 2; z++) {
                h.setBlock(new BlockPos(x, 1, z), Blocks.SNOW_BLOCK);
            }
        }
        var sled = MyMod.SLED.get().create(h.getLevel());
        var top = h.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 5, 6.3));
        sled.moveTo(top.x, top.y, top.z, 180, 0);
        double[] fastest = new double[1];
        h.startSequence().thenExecuteFor(60, () -> {
            sled.slide(sled.getZ() > top.z - 1.5 ? 1 : 0);
            fastest[0] = Math.max(fastest[0], sled.speed());
        }).thenExecute(() -> {
            h.assertTrue(sled.getY() < top.y - 2.5 && fastest[0] > 0.3, "съехали: " + (top.y - sled.getY()) + " скорость " + fastest[0]);
            h.assertTrue(sled.hurt(h.getLevel().damageSources().playerAttack(p), 1) && sled.isRemoved(), "санки забрали");
            h.getLevel().getServer().getPlayerList().remove(p);
        }).thenSucceed();
    }

    /** Карусель: четыре зверя, круг за кругом, кнопки, сломали — слез. Змей: под крышей не летит, под небом летит. */
    @GameTest(template = FLOOR, timeoutTicks = 400)
    public static void carouselAndKite(GameTestHelper h) {
        ServerPlayer p = realPlayer(h);
        BlockPos at = new BlockPos(3, 2, 3);
        h.setBlock(at, MyMod.CAROUSEL.get());
        BlockPos real = h.absolutePos(at);
        click(h, at, p, ItemStack.EMPTY);
        h.assertTrue(p.getVehicle() instanceof com.iamababymod.entity.CarouselSeat, "сел на зверя");
        var seat = (com.iamababymod.entity.CarouselSeat) p.getVehicle();
        var ring = (com.iamababymod.block.NurseryBlock.Entity) h.getLevel().getBlockEntity(real);
        h.startSequence().thenExecuteAfter(110, () -> {
            h.assertTrue(com.iamababymod.block.CarouselBlock.seats(h.getLevel(), real).size() == 4, "четыре зверя");
            h.assertTrue(ring.speed == 1 && ring.angle > 90 && com.iamababymod.entity.Story.has(p, "carousel"), "крутится: " + ring.angle);
            double away = seat.position().subtract(net.minecraft.world.phys.Vec3.atBottomCenterOf(real)).horizontalDistance();
            h.assertTrue(Math.abs(away - com.iamababymod.entity.CarouselSeat.RADIUS) < 0.01, "по кругу: " + away);
            com.iamababymod.block.CarouselBlock.press(p, ring, true);
            com.iamababymod.block.CarouselBlock.press(p, ring, true);
            com.iamababymod.block.CarouselBlock.press(p, ring, false);
            h.assertTrue(ring.speed == 3 && ring.tune == 2, "кнопки: " + ring.speed + " " + ring.tune);
            p.stopRiding();
            double out = p.position().subtract(net.minecraft.world.phys.Vec3.atBottomCenterOf(real)).horizontalDistance();
            h.assertTrue(out > 1.6, "слез рядом с кругом: " + out);
            h.setBlock(at, Blocks.AIR);
        }).thenExecuteAfter(5, () -> {
            h.assertTrue(seat.isRemoved(), "звери ушли вместе с каруселью");
            p.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 2, 3.5)));
            ItemStack kite = new ItemStack(MyMod.KITE_ITEMS.get(com.iamababymod.item.KiteItem.Kind.WHALE).get());
            p.setItemInHand(InteractionHand.MAIN_HAND, kite);
            var fly = new com.iamababymod.entity.KiteEntity(MyMod.KITE.get(), h.getLevel());
            fly.launch(p, com.iamababymod.item.KiteItem.Kind.WHALE);
            h.getLevel().addFreshEntity(fly);
        }).thenExecuteAfter(110, () -> {
            var fly = com.iamababymod.entity.KiteEntity.of(p);
            h.assertTrue(fly != null && com.iamababymod.entity.Story.has(p, "kite"), "змей летит");
            p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }).thenExecuteAfter(5, () -> {
            h.assertTrue(com.iamababymod.entity.KiteEntity.of(p) == null, "катушку убрали, змей смотан");
            h.getLevel().getServer().getPlayerList().remove(p);
        }).thenSucceed();
    }

    /** Первое событие: няня достаёт телефон, дарит альбом, снимок на месте. Потом погремушка у прыгунков. */
    @GameTest(template = FLOOR, timeoutTicks = 700)
    public static void photoAlbumRattle(GameTestHelper h) {
        ServerPlayer p = realPlayer(h);
        p.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(4.5, 2, 4.5)));
        NannyEntity nanny = h.spawn(MyMod.NANNY.get(), new BlockPos(1, 2, 1));
        BlockPos jumper = new BlockPos(4, 2, 4);
        boolean[] seen = new boolean[3];
        h.onEachTick(() -> {
            if (h.getTick() % 20 == 10 && !nanny.play().active()) {
                nanny.closeTalks(); // знакомиться прибежала, а закрыть окошко некому
            }
            seen[0] |= nanny.getAction() == NannyEntity.Action.PHONE;
            seen[1] |= nanny.getAction() == NannyEntity.Action.RATTLE;
            seen[2] |= nanny.getAction() == NannyEntity.Action.LEAF;
        });
        h.startSequence().thenExecuteAfter(5, () -> {
            befriend(nanny, p);
            com.iamababymod.entity.Story.set(p, "sand");
            com.iamababymod.entity.Story.set(p, "sand");
            h.assertTrue(com.iamababymod.diaper.Album.shots(p).stream().filter(s -> s.what() == com.iamababymod.diaper.Album.Kind.SAND && s.day() > 0 && s.style() >= 0).count() == 1, "снимок один");
        }).thenWaitUntil(() -> h.assertTrue(seen[0] && p.getInventory().hasAnyMatching(s -> s.is(MyMod.ALBUM)), "телефон и альбом " + nanny.getAction()))
                .thenWaitUntil(() -> h.assertFalse(nanny.play().active(), "убрала телефон")).thenExecute(() -> {
                    h.setBlock(jumper, MyMod.JUMPER.get());
                    click(h, jumper, p, ItemStack.EMPTY);
                    h.assertTrue(p.isPassenger(), "сел");
                    nanny.play().rattleSoon();
                }).thenWaitUntil(() -> h.assertTrue(com.iamababymod.entity.Story.has(p, "rattled"), "погремела " + nanny.getAction())).thenExecute(() -> {
                    h.assertTrue(seen[1], "анимация погремушки");
                    p.stopRiding();
                    nanny.play().openAlbum(p);
                }).thenExecuteAfter(10, () -> {
                    h.assertTrue(seen[2], "листает");
                    nanny.play().turned(p, false);
                    h.assertFalse(nanny.play().active(), "закрыла");
                    h.getLevel().getServer().getPlayerList().remove(p);
                }).thenSucceed();
    }

    /** Крем спасает от мороза, присыпка прячет от монстра. */
    @GameTest(template = FLOOR)
    public static void powderAndCream(GameTestHelper h) {
        ServerPlayer p = player(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MyMod.CHEEK_CREAM.get()));
        MyMod.CHEEK_CREAM.get().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        for (int i = 0; i < 60; i++) com.iamababymod.diaper.ColdLogic.second(p, true);
        h.assertTrue(p.hasEffect(MyMod.CREAMY) && !p.hasEffect(MyMod.CHILLY) && p.getMainHandItem().getDamageValue() == 1, "щёчки в креме, не мёрзнет");
        var zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(5, 1, 5));
        zombie.setTarget(p);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MyMod.BABY_POWDER.get()));
        MyMod.BABY_POWDER.get().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(zombie.getTarget() == null && p.hasEffect(MyMod.SAFE_ZONE), "зомби потерял в облаке");
        com.iamababymod.diaper.BabyLogic.onPlayerTick(new net.neoforged.neoforge.event.tick.PlayerTickEvent.Post(p));
        h.assertTrue(p.hasEffect(MyMod.SAFE_ZONE), "облако держится и стоя");
        h.succeed();
    }

    private static com.iamababymod.diaper.Drawing sun(String author) {
        char[] cells = com.iamababymod.diaper.Drawing.BLANK.toCharArray();
        java.util.Arrays.fill(cells, 60, 260, 'g');
        return new com.iamababymod.diaper.Drawing(new String(cells), author);
    }

    /** Старые рисунки мелком открываются как раньше, новые помнят, чем нарисованы. */
    @GameTest(template = FLOOR, batch = "drawing")
    public static void drawingTools(GameTestHelper h) {
        String old = "abcdefghijklmnop".repeat(36), mixed;
        StringBuilder out = new StringBuilder(com.iamababymod.diaper.Drawing.BLANK);
        for (int medium = 0; medium < 4; medium++) {
            for (int color = 0; color < 16; color++) {
                char letter = com.iamababymod.diaper.Drawing.letter(medium, color);
                h.assertTrue(com.iamababymod.diaper.Drawing.code(letter) == (color == 0 ? 0 : medium * 16 + color), "буква " + letter);
                out.setCharAt(medium * 24 + color, letter);
            }
        }
        mixed = out.toString();
        for (int i = 0; i < 16; i++) {
            h.assertTrue(com.iamababymod.diaper.Drawing.code(old.charAt(i)) == i, "старые буквы на месте");
        }
        for (String cells : new String[] {old, mixed}) {
            var drawing = new com.iamababymod.diaper.Drawing(cells, "tester");
            var ops = net.minecraft.nbt.NbtOps.INSTANCE;
            var tag = com.iamababymod.diaper.Drawing.CODEC.encodeStart(ops, drawing).result().orElseThrow();
            h.assertTrue(com.iamababymod.diaper.Drawing.CODEC.parse(ops, tag).result().orElseThrow().equals(drawing) && !drawing.about().isEmpty(), "сохранилось и открылось");
        }
        h.assertFalse(com.iamababymod.diaper.Drawing.valid("A" + old.substring(1)) || com.iamababymod.diaper.Drawing.valid("?" + old.substring(1)), "чужие буквы не принимаются");
        h.succeed();
    }

    /** Няня спрашивает только художника; «нет» закрывает вопрос до завтра; строчка для сайта та же, что у site/js/art.js. */
    @GameTest(template = FLOOR, batch = "drawing")
    public static void drawingShare(GameTestHelper h) {
        ServerPlayer p = player(h);
        NannyEntity nanny = h.spawn(MyMod.NANNY.get(), new BlockPos(2, 2, 2));
        befriend(nanny, p);
        java.util.function.Function<String, java.util.List<com.iamababymod.entity.NannyDialogPayload.Option>> give = author -> {
            nanny.closeTalks();
            p.setItemInHand(InteractionHand.MAIN_HAND, sun(author).stack());
            nanny.interact(p, InteractionHand.MAIN_HAND);
            return nanny.options(p);
        };
        h.assertTrue(give.apply("чужой").isEmpty(), "про чужой рисунок не спрашивает");
        h.assertTrue(give.apply("tester").size() == 2, "спрашивает художника");
        h.assertTrue(nanny.onButton(p, "answer", 1) && nanny.options(p).isEmpty(), "«да» закрывает разговор, дальше экран");
        h.assertTrue(give.apply("tester").size() == 2 && nanny.onButton(p, "answer", 2), "спросила снова, ответ «нет»");
        h.assertTrue(give.apply("tester").isEmpty(), "сегодня больше не спрашивает");
        String crayons = "abcdefghijklmnop".repeat(36), mixed = "aBr1" + "a".repeat(572);
        h.assertTrue(com.iamababymod.diaper.Share.pack(crayons).equals(java.util.Base64.getUrlEncoder().encodeToString(java.util.HexFormat.of().parseHex("0123456789abcdef".repeat(36)))), "мелки по полбайта");
        h.assertTrue(com.iamababymod.diaper.Share.pack(mixed).equals("ARhx" + "A".repeat(572)), "остальное по знаку");
        nanny.discard(); // иначе унесёт подарки на чужой холодильник
        h.succeed();
    }

    /** Мелки → листок → няня → дверца холодильника; седьмой рисунок уходит внутрь. */
    @GameTest(template = FLOOR, timeoutTicks = 900, batch = "drawing")
    public static void drawingOnFridge(GameTestHelper h) {
        ServerPlayer p = player(h);
        String cells = sun("").cells();
        h.assertFalse(com.iamababymod.diaper.Drawing.finish(p, cells), "без бумаги нельзя");
        p.getInventory().add(new ItemStack(Items.PAPER, 2));
        p.getInventory().add(new ItemStack(MyMod.CRAYONS.get()));
        h.assertFalse(com.iamababymod.diaper.Drawing.finish(p, "привет") || com.iamababymod.diaper.Drawing.finish(p, com.iamababymod.diaper.Drawing.BLANK), "мусор и пустой лист не принимаются");
        h.assertTrue(com.iamababymod.diaper.Drawing.finish(p, cells) && has(p, Items.PAPER) == 1, "нарисовал");
        ItemStack drawing = find(p, MyMod.DRAWING_ITEM).copy();
        h.assertTrue(drawing.get(MyMod.DRAWING).author().equals("tester") && drawing.get(MyMod.DRAWING).about().equals("sun"), "рисунок подписан: " + drawing.get(MyMod.DRAWING).about());
        BlockPos low = new BlockPos(5, 2, 5);
        h.setBlock(low, MyMod.FRIDGE.get());
        h.setBlock(low.above(), MyMod.FRIDGE.get().defaultBlockState().setValue(com.iamababymod.block.FridgeBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        var fridge = com.iamababymod.block.FridgeBlock.at(h.getLevel(), h.absolutePos(low.above()));
        NannyEntity nanny = h.spawn(MyMod.NANNY.get(), new BlockPos(1, 2, 1));
        befriend(nanny, p);
        p.setItemInHand(InteractionHand.MAIN_HAND, drawing);
        nanny.interact(p, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getMainHandItem().isEmpty() && com.iamababymod.entity.Story.has(p, "drawing"), "подарил");
        nanny.closeTalks();
        CompoundTag saved = new CompoundTag();
        nanny.addAdditionalSaveData(saved);
        h.assertTrue(saved.contains("Drawing"), "рисунок не потеряется при выходе");
        h.succeedWhen(() -> {
            h.assertTrue(fridge.drawings.size() == 1 && nanny.getMainHandItem().isEmpty(), "висит: " + fridge.drawings.size() + " " + nanny.getAction());
            h.assertTrue(nanny.position().distanceTo(fridge.getBlockPos().getBottomCenter()) < 3, "подошла сама");
            for (int i = 0; i < 6; i++) {
                fridge.hang(sun("гость " + i));
            }
            h.assertTrue(fridge.drawings.size() == 6 && fridge.countItem(MyMod.DRAWING_ITEM.get()) == 1, "старый внутри");
            CompoundTag tag = fridge.saveWithoutMetadata(h.getLevel().registryAccess());
            var copy = new com.iamababymod.block.FridgeBlock.Entity(fridge.getBlockPos(), fridge.getBlockState());
            copy.loadWithComponents(tag, h.getLevel().registryAccess());
            h.assertTrue(copy.drawings.equals(fridge.drawings), "сохраняется");
        });
    }

    /** Весь праздник: гости, песня, свечки, подарки, Кетер, снимок. Потом гости исчезают, а календарь переведён. */
    @GameTest(template = FLOOR, timeoutTicks = 2600, batch = "party")
    public static void birthday(GameTestHelper h) {
        BlockPos.betweenClosed(-5, 40, -5, 11, 40, 11).forEach(b -> h.setBlock(b.immutable(), Blocks.STONE));
        ServerPlayer p = realPlayer(h);
        p.setPos(h.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 41, 0.5)));
        p.setYRot(0);
        NannyEntity nanny = h.spawn(MyMod.NANNY.get(), new BlockPos(2, 41, 2));
        befriend(nanny, p);
        var zombie = h.spawn(EntityType.ZOMBIE, new BlockPos(9, 41, 9));
        int before = com.iamababymod.entity.Party.daysLeft(p);
        h.assertTrue(before == 7, "первый праздник через неделю: " + before);
        h.assertTrue(com.iamababymod.entity.Party.begin(p, nanny), "началось");
        var party = com.iamababymod.entity.Party.of(p);
        var around = nanny.getBoundingBox().inflate(16);
        java.util.function.Supplier<List<NannyEntity>> all = () -> h.getLevel().getEntitiesOfClass(NannyEntity.class, around);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(party.state().startsWith("CANDLES"), party.state())).thenExecute(() -> {
            h.assertTrue(all.get().size() == 9 && all.get().stream().map(NannyEntity::getStyle).distinct().count() == 9, "все сёстры: " + all.get().size());
            h.assertTrue(zombie.isRemoved(), "зомби не приглашали");
            h.assertTrue(com.iamababymod.entity.Party.daysLeft(p) == before, "до свечек день не засчитан");
            h.getBlockState(BlockPos.ZERO);
            var cake = h.getLevel().getBlockState(party.cake());
            h.assertTrue(cake.is(MyMod.BIRTHDAY_CAKE.get()) && cake.getValue(com.iamababymod.block.BirthdayCakeBlock.LIT), "торт горит");
            click(h, party.cake().subtract(h.absolutePos(BlockPos.ZERO)), p, ItemStack.EMPTY);
            h.assertFalse(h.getLevel().getBlockState(party.cake()).getValue(com.iamababymod.block.BirthdayCakeBlock.LIT), "задул");
        }).thenWaitUntil(() -> h.assertTrue(party.state().startsWith("FUN"), party.state())).thenExecute(() -> {
            h.assertTrue(com.iamababymod.entity.Party.daysLeft(p) == Config.BIRTHDAY_DAYS.get(), "следующий через год");
            h.assertTrue(all.get().stream().anyMatch(NannyEntity::isKeter) && !com.iamababymod.entity.Story.has(p, "keter_met"), "Кетер пришла в гости, знакомство не тронуто");
            long gifts = has(p, MyMod.GIFT_BOX) + h.getLevel().getEntitiesOfClass(ItemEntity.class, around, i -> i.getItem().is(MyMod.GIFT_BOX.get())).stream().mapToInt(i -> i.getItem().getCount()).sum();
            h.assertTrue(gifts == 10, "десять подарков: " + gifts);
        }).thenWaitUntil(() -> h.assertTrue(com.iamababymod.entity.Party.of(p) == null, party.state())).thenExecute(() -> {
            h.assertTrue(com.iamababymod.entity.Story.has(p, "birthday"), "снимок в альбоме");
            h.assertTrue(all.get().size() == 1 && all.get().getFirst() == nanny && !nanny.isGuest(), "гости ушли: " + all.get().size());
            ItemStack box = com.iamababymod.item.GiftItem.from(nanny.getDisplayName(), com.iamababymod.entity.Party.present(com.iamababymod.entity.NannyStyle.KETER, p.getRandom()));
            p.setItemInHand(InteractionHand.MAIN_HAND, box);
            box.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
            h.assertTrue(p.getInventory().hasAnyMatching(s -> s.is(MyMod.SOCK)), "носок");
            for (int i = 0; i < com.iamababymod.item.SockItem.WONDERS; i++) {
                com.iamababymod.item.SockItem.wonder(p, i);
            }
            BlockPos cake = party.cake().subtract(h.absolutePos(BlockPos.ZERO));
            for (int i = 0; i < 7; i++) {
                p.getFoodData().setFoodLevel(5);
                click(h, cake, p, ItemStack.EMPTY);
            }
            h.assertTrue(h.getBlockState(cake).isAir(), "торт съеден");
            h.getLevel().getServer().getPlayerList().remove(p);
            BlockPos.betweenClosed(-5, 40, -5, 11, 40, 11).forEach(b -> h.setBlock(b.immutable(), Blocks.AIR));
        }).thenSucceed();
    }

    /** Мишка: дружба копится по чуть-чуть, ночью он встаёт, гоняет зомби, утром снова сидит. */
    @GameTest(template = FLOOR, timeoutTicks = 700, batch = "night")
    public static void livingTeddy(GameTestHelper h) {
        var level = h.getLevel();
        long time = level.getDayTime();
        level.setDayTime(14000);
        ServerPlayer p = realPlayer(h);
        BlockPos seat = new BlockPos(5, 2, 3), bed = new BlockPos(3, 2, 5);
        h.setBlock(seat, MyMod.TEDDY.get());
        h.setBlock(bed, Blocks.PINK_BED);
        for (int i = 0; i < 9; i++) {
            click(h, seat, p, ItemStack.EMPTY);
        }
        h.assertTrue(com.iamababymod.diaper.TeddyBond.love(p) == 3, "за день три раза: " + com.iamababymod.diaper.TeddyBond.love(p));
        com.iamababymod.diaper.TeddyBond.add(p, com.iamababymod.diaper.TeddyBond.ALIVE);
        h.assertTrue(com.iamababymod.diaper.TeddyBond.isFriend(p), "друзья");
        var state = new Object() { com.iamababymod.entity.TeddyEntity teddy; net.minecraft.world.entity.monster.Zombie zombie; };
        h.startSequence().thenExecuteAfter(3, () -> {
            state.teddy = com.iamababymod.diaper.TeddyBond.wake(p, h.absolutePos(seat));
            h.assertTrue(state.teddy != null && h.getBlockState(seat).getValue(CozyBlock.Teddy.AWAY), "встал, осталась записка");
            state.zombie = h.spawn(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
            state.zombie.setTarget(p);
            var event = new net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent(p, h.absolutePos(bed), net.minecraft.world.entity.player.Player.BedSleepingProblem.NOT_SAFE);
            com.iamababymod.diaper.TeddyBond.onSleep(event);
            h.assertTrue(event.getProblem() == null, "под охраной спать можно");
        }).thenWaitUntil(() -> h.assertTrue(state.zombie.isDeadOrDying() || state.zombie.isRemoved(), "зомби ещё здесь: " + state.zombie.getHealth())).thenExecute(() -> {
            h.assertTrue(p.getHealth() == p.getMaxHealth() && state.teddy.isAlive(), "все целы");
            level.setDayTime(24000 + 1000);
        }).thenWaitUntil(() -> h.assertTrue(state.teddy.isRemoved() && !h.getBlockState(seat).getValue(CozyBlock.Teddy.AWAY), "утром на месте")).thenExecute(() -> {
            h.assertTrue(com.iamababymod.entity.Story.has(p, "teddy_alive"), "записано");
            level.setDayTime(time);
            level.getServer().getPlayerList().remove(p);
        }).thenSucceed();
    }

    /** Страна снов пускает, только когда всё сразу: подгузник, соска, мишка и колыбельная. */
    @GameTest(template = FLOOR, timeoutTicks = 700)
    public static void dreamRule(GameTestHelper h) {
        ServerPlayer p = realPlayer(h);
        DiaperData d = DiaperLogic.data(p);
        BlockPos rock = new BlockPos(3, 1, 3), toy = new BlockPos(5, 2, 5);
        h.assertTrue(com.iamababymod.diaper.DreamLand.missing(p, false, false) == 15, "нет ничего");
        for (int mask = 0; mask < 16; mask++) {
            d.worn = (mask & 1) != 0;
            d.pacifier = (mask & 2) != 0;
            int lack = com.iamababymod.diaper.DreamLand.missing(p, (mask & 4) != 0, (mask & 8) != 0);
            h.assertTrue(lack == 15 - mask, "маска " + mask + ": " + lack);
            com.iamababymod.diaper.DreamLand.promise(p, true);
            boolean go = com.iamababymod.diaper.DreamLand.chosen(p, lack);
            h.assertTrue(go == (mask == 15 && com.iamababymod.diaper.DreamLand.open(p)), "пускают только со всем сразу: " + mask);
            h.assertTrue(go || com.iamababymod.diaper.DreamLand.promised(p), "звёздочка ждёт дальше");
        }
        System.out.println("TEST dreamland open: " + com.iamababymod.diaper.DreamLand.open(p));
        com.iamababymod.diaper.DreamLand.promise(p, false);
        h.assertFalse(com.iamababymod.diaper.DreamLand.teddy(p), "мишки нет");
        h.setBlock(toy, MyMod.TEDDY.get());
        h.assertTrue(com.iamababymod.diaper.DreamLand.teddy(p), "мишка рядом");
        h.setBlock(rock, MyMod.ROCKERS.get(com.iamababymod.block.RockerBlock.Kind.BUNNY).get());
        click(h, rock, p, ItemStack.EMPTY);
        h.assertTrue(p.getVehicle() instanceof com.iamababymod.entity.SeatEntity seat && seat.rocking(), "в качалке");
        NannyEntity nanny = h.spawn(MyMod.NANNY.get(), new BlockPos(1, 2, 1));
        h.startSequence().thenExecuteAfter(5, () -> {
            d.pacifier = false;
            com.iamababymod.diaper.DreamLand.singAt(p);
            h.assertTrue(!nanny.play().active(), "без соски не поёт");
            d.pacifier = d.worn = true;
            com.iamababymod.diaper.DreamLand.singAt(p);
            h.assertTrue(nanny.play().active() || !com.iamababymod.diaper.DreamLand.open(p), "няня идёт петь");
        }).thenWaitUntil(() -> h.assertTrue(!nanny.play().active(), "поёт")).thenExecute(() -> {
            h.assertTrue(com.iamababymod.diaper.DreamLand.in(p.level()) == com.iamababymod.diaper.DreamLand.open(p), "из качалки в сон");
            h.getLevel().getServer().getPlayerList().remove(p);
        }).thenSucceed();
    }

    @GameTest(template = FLOOR, timeoutTicks = 900)
    public static void dollhouse(GameTestHelper h) {
        ServerPlayer p = realPlayer(h);
        BlockPos pos = new BlockPos(3, 2, 3), at = h.absolutePos(pos);
        h.setBlock(pos, MyMod.DOLLHOUSE.get());
        click(h, pos, p, new ItemStack(Items.LIGHT_BLUE_DYE));
        h.assertTrue(h.getBlockState(pos).getValue(com.iamababymod.block.Look.PROPERTY) == com.iamababymod.block.Look.BLUE, "перекрасился");
        var house = (com.iamababymod.block.DollhouseBlock.Entity) h.getLevel().getBlockEntity(at);
        h.assertTrue(com.iamababymod.block.DollhouseBlock.playing(p) == null, "ещё не играет");
        click(h, pos, p, ItemStack.EMPTY);
        h.assertTrue(com.iamababymod.block.DollhouseBlock.playing(p) == house, "играет");
        var bedroom = com.iamababymod.block.DollhouseBlock.Room.BEDROOM;
        h.assertTrue(house.place(0, 34, bedroom, p) && house.doll(0).spot() == com.iamababymod.block.DollhouseBlock.Spot.BED && house.wishWho == 0, "легла и чего-то хочет");
        h.assertTrue(house.place(1, 30, bedroom, p) && house.doll(1).spot() == null, "кровать занята");
        house.place(1, 58, bedroom, p);
        house.place(1, 58, bedroom, p);
        h.assertTrue(house.doll(1).hat() == 2 && house.dolls.size() == 2, "вторая шапочка");
        h.assertFalse(house.place(com.iamababymod.entity.NannyStyle.KETER.ordinal(), 58, bedroom, p), "Кетер пока не пришла");
        h.assertFalse(house.place(99, 58, bedroom, p) || house.place(-1, 58, bedroom, p), "чужих кукол нет");
        for (int who = 2; who < 9; who++) {
            house.place(who, 100, com.iamababymod.block.DollhouseBlock.Room.LIVING, p);
        }
        h.assertTrue(house.dolls.size() == 8 && house.doll(8) == null, "помещаются восемь: " + house.dolls.size());
        for (int who = 2; who < 8; who++) {
            house.remove(who);
        }
        house.lamp(1);
        h.assertTrue(h.getBlockState(pos).getValue(com.iamababymod.block.DollhouseBlock.LAMPS) == 4 && h.getLevel().getBlockEntity(at) == house, "лампочка погасла");
        int cookies = has(p, Items.COOKIE);
        for (int i = 0; i < 40 && !com.iamababymod.entity.Story.has(p, "dollhouse"); i++) {
            h.assertTrue(house.wishWho >= 0 && house.doll(house.wishWho) != null, "желание есть всегда");
            var spot = com.iamababymod.block.DollhouseBlock.Spot.values()[house.wishSpot];
            house.dolls.stream().filter(d -> d.who() != house.wishWho && d.spot() == spot).map(d -> d.who()).toList().forEach(house::remove); // место занято соседкой
            house.place(house.wishWho, spot.x, spot.room, p);
        }
        h.assertTrue(com.iamababymod.entity.Story.has(p, "dollhouse") && has(p, Items.COOKIE) == cookies + 3 && house.wishes == 0, "пять желаний и подарок: " + com.iamababymod.entity.Story.has(p, "dollhouse") + " " + has(p, Items.COOKIE) + "/" + cookies + " " + house.wishes + " " + h.getLevel().getDayTime());
        var copy = new com.iamababymod.block.DollhouseBlock.Entity(at, h.getBlockState(pos));
        copy.loadWithComponents(house.saveWithoutMetadata(h.getLevel().registryAccess()), h.getLevel().registryAccess());
        h.assertTrue(copy.dolls.equals(house.dolls) && copy.lamps == house.lamps && copy.wishWho == house.wishWho, "всё сохранилось");
        house.remove(0);
        house.remove(1);
        NannyEntity nanny = h.spawn(MyMod.NANNY.get(), new BlockPos(1, 2, 1));
        h.startSequence().thenExecuteAfter(5, () -> befriend(nanny, p))
                .thenWaitUntil(() -> h.assertTrue(house.doll(nanny.getStyle().ordinal()) != null, "няня ещё не сыграла"))
                .thenExecute(() -> p.setPos(p.position().add(0, 0, 9)))
                .thenWaitUntil(() -> h.assertTrue(com.iamababymod.entity.Story.has(p, "dolls_together") && !nanny.play().active(), "ещё играет"))
                .thenExecute(() -> h.getLevel().getServer().getPlayerList().remove(p)).thenSucceed();
    }

    @GameTest(template = FLOOR, timeoutTicks = 900, batch = "dreamToys")
    public static void dreamToys(GameTestHelper h) {
        ServerPlayer p = realPlayer(h);
        var random = h.getLevel().random;
        for (var theme : com.iamababymod.diaper.DreamBuilder.Theme.values()) {
            h.assertTrue(theme.islands.size() == com.iamababymod.diaper.DreamLand.CHESTS && com.iamababymod.diaper.DreamBuilder.Theme.at(theme.z()) == theme
                    && com.iamababymod.diaper.DreamBuilder.Theme.at(theme.z() + 200) == theme && com.iamababymod.diaper.DreamBuilder.Theme.at(theme.z() - 30) == theme, "тема " + theme);
            for (int i = 0; i < 3; i++) {
                h.assertTrue(com.iamababymod.diaper.DreamToy.find(p, theme, true, random), theme + ": игрушка " + i);
            }
            h.assertFalse(com.iamababymod.diaper.DreamToy.find(p, theme, true, random), theme + ": больше нет");
        }
        h.assertTrue(com.iamababymod.diaper.DreamToy.mask(p) == com.iamababymod.diaper.DreamToy.ALL && has(p, MyMod.DREAM_STAR.get()) == 3, "вся коллекция");
        for (var kind : com.iamababymod.block.CribBlock.Kind.values()) {
            h.assertTrue(com.iamababymod.diaper.DreamLand.themeOf(MyMod.CRIBS.get(kind).get().defaultBlockState()).ordinal() == kind.ordinal() + 1, "кроватка " + kind);
        }
        h.assertTrue(com.iamababymod.diaper.DreamLand.themeOf(Blocks.RED_BED.defaultBlockState()) == com.iamababymod.diaper.DreamBuilder.Theme.CLOUDS, "обычная кровать");

        BlockPos pos = new BlockPos(3, 2, 3);
        h.setBlock(pos, MyMod.DOLLHOUSE.get());
        var house = (com.iamababymod.block.DollhouseBlock.Entity) h.getLevel().getBlockEntity(h.absolutePos(pos));
        var bedroom = com.iamababymod.block.DollhouseBlock.Room.BEDROOM;
        int owl = com.iamababymod.diaper.DreamToy.OWL.ordinal(), moon = com.iamababymod.diaper.DreamToy.MOON.ordinal();
        h.assertTrue(house.decorate(owl, 40, 100, bedroom, p) && house.decos.getFirst().y() == bedroom.floor, "сова на полу");
        h.assertTrue(house.decorate(moon, 40, 115, bedroom, p) && house.decos.getLast().y() == 115, "месяц висит");
        ServerPlayer guest = realPlayer(h);
        h.assertFalse(house.decorate(0, 40, 100, bedroom, guest), "чужих игрушек у гостя нет");
        h.assertTrue(house.decorate(owl, 60, 100, bedroom, guest) && house.decos.size() == 2, "а передвинуть можно");
        h.assertFalse(house.decorate(-1, 0, 0, bedroom, p) || house.decorate(99, 0, 0, bedroom, p), "таких игрушек нет");
        for (int i = 0; i < 15; i++) {
            house.decorate(i, 30, 100, bedroom, p);
        }
        h.assertTrue(house.decos.size() == com.iamababymod.block.DollhouseBlock.DECOS, "десять, и хватит");
        var copy = new com.iamababymod.block.DollhouseBlock.Entity(h.absolutePos(pos), h.getBlockState(pos));
        copy.loadWithComponents(house.saveWithoutMetadata(h.getLevel().registryAccess()), h.getLevel().registryAccess());
        h.assertTrue(copy.decos.equals(house.decos), "игрушки сохранились");
        house.undecorate(owl);
        h.assertTrue(house.decos.size() == 9, "убрали сову");

        // Кит: два острова, посадка, поездка, высадка
        BlockPos sky = h.absolutePos(new BlockPos(3, 2, 3)).above(110);
        for (int x = -7; x <= 7; x++) {
            for (int z : new int[] {-1, 0, 1, 19, 20, 21}) {
                h.getLevel().setBlock(sky.offset(x, 0, z), Blocks.STONE.defaultBlockState(), 2);
            }
        }
        // Весь путь кита, вместе с причалами сбоку: иначе он замрёт на краю загруженного
        var path = net.minecraft.world.level.ChunkPos.rangeClosed(new net.minecraft.world.level.ChunkPos(sky), new net.minecraft.world.level.ChunkPos(sky.offset(16, 0, 20))).toList();
        path.forEach(c -> h.getLevel().setChunkForced(c.x, c.z, true));
        var grove = com.iamababymod.diaper.DreamBuilder.Island.GROVE;
        var whale = MyMod.DREAM_WHALE.get().create(h.getLevel());
        whale.route(new com.iamababymod.diaper.DreamBuilder.Dream(sky.above(), java.util.List.of(sky, sky.offset(0, 0, 20)), java.util.List.of(grove, grove), java.util.List.of()));
        h.getLevel().addFreshEntity(whale);
        p.setPos(sky.above().getBottomCenter());
        guest.setPos(sky.above().getBottomCenter());
        whale.interact(p, InteractionHand.MAIN_HAND);
        h.assertTrue(p.getVehicle() == whale && com.iamababymod.entity.Story.has(p, "dream_whale"), "верхом");
        h.startSequence().thenWaitUntil(() -> h.assertTrue(whale.stop() == 1 && !whale.moving(), "ещё плывёт")).thenExecute(() -> {
            p.stopRiding();
            h.assertTrue(p.blockPosition().getY() == sky.getY() + 1 && Math.abs(p.getZ() - sky.getZ() - 20.5) < 2, "сошёл на второй остров: " + p.position());
        }).thenExecute(() -> {
            whale.discard();
            path.forEach(c -> h.getLevel().setChunkForced(c.x, c.z, false));
            for (int x = -7; x <= 7; x++) {
                for (int z : new int[] {-1, 0, 1, 19, 20, 21}) {
                    h.getLevel().setBlock(sky.offset(x, 0, z), Blocks.AIR.defaultBlockState(), 2);
                }
            }
            h.getLevel().getServer().getPlayerList().remove(p);
            h.getLevel().getServer().getPlayerList().remove(guest);
        }).thenSucceed();
    }

    /** Утром завтрак, днём прогулка, вечером «скоро спать», а назавтра няня это помнит. */
    @GameTest(template = FLOOR, timeoutTicks = 2600, batch = "routine")
    public static void routine(GameTestHelper h) {
        var level = h.getLevel();
        long time = level.getDayTime(), dawn = (time / 24000 + 1) * 24000;
        level.setDayTime(dawn + 1000);
        ServerPlayer p = realPlayer(h);
        h.setBlock(new BlockPos(5, 2, 5), Blocks.FURNACE);
        h.setBlock(new BlockPos(1, 2, 5), Blocks.GRASS_BLOCK);
        h.setBlock(new BlockPos(1, 3, 5), Blocks.POPPY);
        NannyEntity nanny = h.spawn(MyMod.NANNY.get(), new BlockPos(1, 2, 1));
        nanny.setStyle(com.iamababymod.entity.NannyStyle.SUNNY);
        befriend(nanny, p);
        com.iamababymod.entity.NannyRoutine.quiet = false;
        java.util.Set<String> seen = new java.util.HashSet<>();
        h.onEachTick(() -> {
            nanny.closeTalks();
            nanny.routine().soon();
            seen.add(nanny.routine().state());
            if (nanny.routine().state().equals("WALK")) { // идёт рядышком
                p.setPos(nanny.getX() + 1, nanny.getY(), nanny.getZ());
            }
        });
        h.startSequence().thenWaitUntil(() -> h.assertTrue(com.iamababymod.entity.Story.daysAgo(p, "breakfast") == 0, "завтрака нет " + seen)).thenExecute(() -> {
            h.assertTrue(seen.contains("KITCHEN") && has(p, MyMod.PANCAKES) == 2, "оладушки " + seen);
            level.setDayTime(dawn + 5000);
        }).thenExecuteAfter(2, () -> h.assertTrue(nanny.getMainHandItem().isEmpty(), "тарелку убрала"))
                .thenWaitUntil(() -> h.assertTrue(com.iamababymod.entity.Story.has(p, "walk"), "не погуляли " + seen + " " + nanny.routine().state() + " " + h.relativePos(nanny.blockPosition()) + " дождь " + level.isRaining() + " свободна " + nanny.isFree() + " жива " + nanny.isAlive() + " час " + level.getDayTime() % 24000 + " игрок " + p.isAlive() + p.isPassenger() + p.isSleeping() + " " + Math.sqrt(p.distanceToSqr(nanny)) + " злится " + nanny.isAngryAt(p))).thenExecute(() -> level.setDayTime(dawn + 11500))
                .thenWaitUntil(() -> h.assertTrue(com.iamababymod.entity.Story.daysAgo(p, "dusk") == 0, "не позвала " + seen)).thenExecute(() -> {
                    com.iamababymod.entity.NannyRoutine.quiet = true;
                    h.assertFalse(opens(nanny, p, "y_breakfast"), "это ещё сегодня");
                    level.setDayTime(dawn + 25000);
                    h.assertTrue(opens(nanny, p, "y_breakfast") && opens(nanny, p, "y_walk") && !opens(nanny, p, "y_snowman"), "помнит вчерашнее");
                    com.iamababymod.entity.Story.set(p, "snowman");
                    level.setDayTime(dawn + 49000);
                    h.assertTrue(opens(nanny, p, "y_snowman") && !opens(nanny, p, "y_walk"), "а позавчерашнее уже нет");
                    level.setDayTime(time);
                    level.getServer().getPlayerList().remove(p);
                }).thenSucceed();
    }

    /** Каждая сестра играет по-своему, но до конца доигрывает любая. */
    @GameTest(template = FLOOR, timeoutTicks = 1500, batch = "manners")
    public static void manners(GameTestHelper h) {
        ServerPlayer p = realPlayer(h);
        List<NannyEntity> sisters = new java.util.ArrayList<>();
        for (var style : com.iamababymod.entity.NannyStyle.values()) {
            if (style != com.iamababymod.entity.NannyStyle.KETER) {
                NannyEntity nanny = h.spawn(MyMod.NANNY.get(), new BlockPos(2 + style.ordinal() % 3, 2, 2 + style.ordinal() / 3));
                nanny.setStyle(style);
                befriend(nanny, p);
                nanny.pillow().begin(p);
                sisters.add(nanny);
            }
        }
        h.onEachTick(() -> {
            if (h.getTick() % 40 == 0) {
                sisters.forEach(n -> {
                    if (n.pillow().active()) {
                        n.pillow().hit(p);
                    }
                });
            }
        });
        NannyEntity ginger = sisters.get(com.iamababymod.entity.NannyStyle.GINGER.ordinal());
        BlockPos chest = new BlockPos(5, 2, 1);
        h.setBlock(chest, Blocks.CHEST);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(sisters.stream().noneMatch(n -> n.pillow().active()), "ещё дерутся")).thenExecute(() -> {
            sisters.forEach(n -> {
                if (n != ginger) {
                    n.discard();
                }
            });
            ginger.closeTalks();
            ginger.hide().begin(p);
            h.assertTrue(com.iamababymod.entity.HideEntity.hide(p, h.absolutePos(chest)), "в сундук");
            ginger.hide().skipForTest(308);
        }).thenExecuteAfter(12, () -> {
            h.assertTrue(ginger.hide().peekedForTest(), "подсмотрела");
            ginger.closeTalks();
        }).thenWaitUntil(() -> h.assertTrue(com.iamababymod.entity.Story.has(p, "hide_found"), "не нашла")).thenExecute(() -> h.getLevel().getServer().getPlayerList().remove(p)).thenSucceed();
    }

    /** Настроение: играешь — веселеешь, выспался — быстрее, заскучал — няня подскажет и подарит дневник. */
    @GameTest(template = FLOOR, timeoutTicks = 700, batch = "mood")
    public static void mood(GameTestHelper h) {
        ServerPlayer p = realPlayer(h);
        var rest = net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.TIME_SINCE_REST);
        NannyEntity nanny = h.spawn(MyMod.NANNY.get(), new BlockPos(2, 2, 2));
        befriend(nanny, p);
        float before = com.iamababymod.diaper.Mood.fun(p);
        com.iamababymod.entity.Story.set(p, "swing");
        float once = com.iamababymod.diaper.Mood.fun(p);
        com.iamababymod.entity.Story.set(p, "swing");
        com.iamababymod.entity.Story.set(p, "met");
        h.assertTrue(once > before && com.iamababymod.diaper.Mood.fun(p) == once, "новое дело веселит, повтор и не дело нет");
        com.iamababymod.diaper.Mood.setFun(p, 90);
        h.onEachTick(() -> {
            nanny.closeTalks();
            com.iamababymod.diaper.Mood.update(p); // ненастоящий игрок сам не тикает
        });
        h.startSequence().thenExecuteAfter(5, () -> {
            h.assertTrue(com.iamababymod.diaper.Mood.of(p) == com.iamababymod.diaper.Mood.PLAYED && p.getMaxHealth() == 24, "наигрался: " + p.getMaxHealth());
            com.iamababymod.diaper.Mood.setFun(p, 30);
        }).thenExecuteAfter(5, () -> {
            h.assertTrue(com.iamababymod.diaper.Mood.of(p) == com.iamababymod.diaper.Mood.RESTED && p.getMaxHealth() == 20
                    && p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).hasModifier(MyMod.id("mood_speed")), "выспался");
            p.getStats().setValue(p, rest, 10000);
            com.iamababymod.diaper.Mood.setFun(p, 0);
        }).thenWaitUntil(() -> h.assertTrue(has(p, MyMod.DIARY) == 1, "дневник от няни")).thenExecute(() -> {
            h.assertTrue(com.iamababymod.diaper.Mood.of(p) == com.iamababymod.diaper.Mood.BORED && com.iamababymod.diaper.Mood.noticed(p, com.iamababymod.diaper.Mood.BORED), "скучает");
            h.assertTrue(opens(nanny, p, "m_bored"), "можно пожаловаться");
            p.getStats().setValue(p, rest, 30000);
            h.assertTrue(com.iamababymod.diaper.Mood.of(p) == com.iamababymod.diaper.Mood.SLEEPY, "сонный");
            p.getFoodData().setFoodLevel(4);
            h.assertTrue(com.iamababymod.diaper.Mood.of(p) == com.iamababymod.diaper.Mood.HUNGRY, "голодный");
            h.getLevel().getServer().getPlayerList().remove(p);
        }).thenSucceed();
    }

    /** Дневник: все дела с названием, подсказкой и картинкой, за полную главу одна звёздочка. */
    @GameTest(template = FLOOR, batch = "diary")
    public static void diary(GameTestHelper h) {
        ServerPlayer p = realPlayer(h);
        var texts = net.minecraft.locale.Language.getInstance();
        for (var deed : com.iamababymod.diaper.Diary.Deed.values()) {
            h.assertTrue(texts.has("diary.iamababymod." + deed.flag()) && texts.has("diary.iamababymod." + deed.flag() + ".hint"), "нет текста " + deed);
            h.assertTrue(ModTests.class.getResource("/assets/iamababymod/textures/gui/dream/" + deed.picture + ".png") != null, "нет картинки " + deed.picture);
        }
        for (var mood : com.iamababymod.diaper.Mood.values()) {
            h.assertTrue(texts.has("mood.iamababymod." + mood.id() + ".desc") && ModTests.class.getResource("/assets/iamababymod/textures/gui/mood/" + mood.id() + ".png") != null, "нет мордочки " + mood);
        }
        for (var chapter : com.iamababymod.diaper.Diary.Chapter.values()) {
            int size = com.iamababymod.diaper.Diary.Deed.in(chapter).size();
            h.assertTrue(size > 0 && size <= 10, "глава помещается на страницу: " + size);
        }
        for (int i = 0; i < 60; i++) {
            h.assertFalse(com.iamababymod.diaper.Diary.idea(p).rare, "редкое не советует");
        }
        com.iamababymod.diaper.Diary.Deed.in(com.iamababymod.diaper.Diary.Chapter.NURSERY).forEach(d -> com.iamababymod.entity.Story.set(p, d.flag()));
        com.iamababymod.diaper.Diary.open(p);
        com.iamababymod.diaper.Diary.open(p);
        h.assertTrue(com.iamababymod.diaper.Diary.complete(p, com.iamababymod.diaper.Diary.Chapter.NURSERY) && !com.iamababymod.diaper.Diary.complete(p, com.iamababymod.diaper.Diary.Chapter.GAMES)
                && has(p, MyMod.DREAM_STAR) == 1, "одна звёздочка: " + has(p, MyMod.DREAM_STAR));
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** Полоска: подгузник намокает по делениям, дальше четырёх не растёт, смена всё обнуляет. */
    @GameTest(template = FLOOR)
    public static void diaperFills(GameTestHelper h) {
        ServerPlayer p = player(h);
        DiaperData d = DiaperLogic.data(p);
        DiaperLogic.applyDiaper(p, p, new ItemStack(MyMod.DIAPER.get()));
        for (int mark = 1; mark <= DiaperData.FULL; mark++) {
            h.assertTrue(d.fill == mark - 1, "деление " + d.fill);
            d.ticksUntilUse = 1;
            DiaperLogic.tick(p);
            h.assertTrue(d.used && d.fill == mark, "намок на деление " + mark + ": " + d.fill);
        }
        d.ticksUntilUse = 1;
        for (int i = 0; i < 5; i++) DiaperLogic.tick(p);
        h.assertTrue(d.fill == DiaperData.FULL, "больше не влезет");
        d.art = com.iamababymod.diaper.DiaperArt.CLOUD;
        DiaperLogic.applyDiaper(p, p, new ItemStack(MyMod.DIAPER.get()));
        h.assertTrue(d.fill == 0 && !d.used && d.art.isEmpty() && com.iamababymod.diaper.DiaperArt.CLOUD.equals(com.iamababymod.diaper.DiaperArt.of(find(p, MyMod.USED_DIAPER))), "чистый");
        int wait = d.ticksUntilUse;
        DiaperLogic.onDrink(p);
        h.assertTrue(d.ticksUntilUse < wait, "питьё приближает");
        h.succeed();
    }

    /** Свой рисунок: мелками из руки и на верстаке; персонаж его сменяет; редкие с вида не путаются с пачкой. */
    @GameTest(template = FLOOR)
    public static void diaperArt(GameTestHelper h) {
        ServerPlayer p = player(h);
        String house = com.iamababymod.diaper.Drawing.HOUSE;
        h.assertTrue(!com.iamababymod.diaper.DiaperArt.draw(p, house), "нечем и не на чем");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MyMod.CRAYONS.get()));
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(MyMod.DIAPER.get(), 3));
        h.assertTrue(!com.iamababymod.diaper.DiaperArt.draw(p, com.iamababymod.diaper.Drawing.BLANK) && com.iamababymod.diaper.DiaperArt.draw(p, house), "нарисовано");
        ItemStack drawn = p.getInventory().items.stream().filter(s -> com.iamababymod.diaper.DiaperArt.drawn(com.iamababymod.diaper.DiaperArt.of(s))).findFirst().orElse(ItemStack.EMPTY);
        h.assertTrue(p.getOffhandItem().getCount() == 2 && p.getMainHandItem().getDamageValue() == 1 && drawn.getCount() == 1, "один подгузник потрачен");
        DiaperData d = DiaperLogic.data(p);
        h.assertTrue(DiaperLogic.applyDiaper(p, p, drawn) && d.art.equals(house) && d.hero == null, "надет со своим рисунком");
        var tag = p.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        ServerPlayer again = player(h);
        again.load(tag);
        h.assertTrue(DiaperLogic.data(again).art.equals(house), "рисунок сохраняется");
        var level = h.getLevel();
        var grid = net.minecraft.world.item.crafting.CraftingInput.of(2, 1, java.util.List.of(new ItemStack(MyMod.DIAPER.get()), new com.iamababymod.diaper.Drawing(house, "Я").stack()));
        var recipe = level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, grid, level).orElseThrow().value();
        h.assertTrue(com.iamababymod.diaper.DiaperArt.of(recipe.assemble(grid, level.registryAccess())).equals(house) && recipe.getRemainingItems(grid).get(1).is(MyMod.DRAWING_ITEM), "верстак, рисунок остался");
        ItemStack rare = com.iamababymod.diaper.DiaperArt.put(new ItemStack(MyMod.DIAPER.get()), com.iamababymod.diaper.DiaperArt.RAINBOW);
        h.assertTrue(!DiaperDesign.sameLook(rare, new ItemStack(MyMod.DIAPER_PACK.get())), "в обычную пачку не сложить");
        var sweet = net.minecraft.world.item.crafting.CraftingInput.of(2, 1, java.util.List.of(rare, new ItemStack(Items.CARROT)));
        ItemStack bunny = level.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, sweet, level).orElseThrow().value().assemble(sweet, level.registryAccess());
        h.assertTrue(DiaperDesign.heroOf(bunny) == Pattern.BUNNY && com.iamababymod.diaper.DiaperArt.of(bunny).isEmpty(), "зайка вместо радуги");
        com.iamababymod.diaper.DiaperArt.find(p, com.iamababymod.diaper.DiaperArt.CLOUD);
        h.assertTrue(p.getInventory().items.stream().anyMatch(s -> com.iamababymod.diaper.DiaperArt.of(s).equals("cloud") && s.getCount() == 2), "находка из сна");
        h.succeed();
    }

    /** Няня-подружка строит рожицы у коврика, а переодевается игрок сам. */
    @GameTest(template = FLOOR, timeoutTicks = 400, batch = "matFaces")
    public static void matFaces(GameTestHelper h) {
        ServerPlayer p = realPlayer(h);
        NannyEntity nanny = h.spawn(MyMod.NANNY.get(), new BlockPos(1, 2, 1));
        befriend(nanny, p);
        nanny.closeTalks();
        BlockPos mat = new BlockPos(3, 2, 3);
        h.setBlock(mat, MyMod.CHANGING_MAT.get());
        DiaperData d = DiaperLogic.data(p);
        d.worn = d.used = true;
        d.fill = 3;
        p.getInventory().setItem(9, new ItemStack(MyMod.DIAPER.get()));
        com.iamababymod.diaper.MatLogic.start(p, h.absolutePos(mat), 0);
        var seen = new java.util.HashSet<NannyEntity.Mood>();
        h.onEachTick(() -> {
            nanny.closeTalks();
            seen.add(nanny.getMood());
            if (d.matTicks > 0) com.iamababymod.diaper.MatLogic.tick(p, d); // ненастоящий игрок сам не тикает
        });
        h.succeedWhen(() -> {
            h.assertTrue(d.matTicks == 0 && d.worn && !d.used && d.fill == 0, "ещё возится: " + d.matTicks);
            h.assertTrue(seen.contains(NannyEntity.Mood.TONGUE) && seen.contains(NannyEntity.Mood.CHEEKS), "рожицы: " + seen);
            h.assertTrue(com.iamababymod.entity.Story.has(p, "mat_faces") && com.iamababymod.entity.Story.has(p, "mat_done"), "посмешила");
            h.getLevel().getServer().getPlayerList().remove(p);
        });
    }

    /** Пелёнка: завернулся, прыгаешь, тепло, спится крепче, и выбраться можно всегда. */
    @GameTest(template = FLOOR)
    public static void swaddle(GameTestHelper h) {
        ServerPlayer p = player(h);
        DiaperData d = DiaperLogic.data(p);
        float plain = com.iamababymod.diaper.SleepLogic.calmPerTick(p, d);
        for (var kind : com.iamababymod.item.SwaddleItem.Kind.values()) {
            ItemStack stack = new ItemStack(MyMod.SWADDLES.get(kind).get());
            p.setItemInHand(InteractionHand.MAIN_HAND, stack);
            stack.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
            h.assertTrue(d.swaddle == kind.ordinal() + 1 && com.iamababymod.diaper.SwaddleLogic.kind(d) == kind, "завернулся: " + kind);
            com.iamababymod.diaper.SwaddleLogic.tick(p);
            h.assertTrue(com.iamababymod.diaper.SwaddleLogic.wrapped(p), "держится: " + kind);
            h.assertFalse(d.swaddleBow, "бантик сам себе не завяжешь");
            for (int i = 0; i < com.iamababymod.diaper.SwaddleLogic.WRIGGLES; i++) {
                h.assertTrue(d.swaddle > 0, "не сразу");
                com.iamababymod.diaper.SwaddleLogic.wriggle(p);
            }
            h.assertTrue(d.swaddle == 0 && p.getMainHandItem() == stack && stack.getCount() == 1, "выпутался, пелёнка цела");
            var grid = net.minecraft.world.item.crafting.CraftingInput.of(3, 2, java.util.stream.Stream.of(Items.WHITE_WOOL, Items.PINK_WOOL, Items.WHITE_WOOL, Items.RED_WOOL, dyeFor(kind), Items.WHITE_WOOL).map(ItemStack::new).toList());
            h.assertTrue(h.getLevel().getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING, grid, h.getLevel()).orElseThrow().value()
                    .assemble(grid, h.getLevel().registryAccess()).is(MyMod.SWADDLES.get(kind).get()), "рецепт " + kind);
        }
        var kind = com.iamababymod.item.SwaddleItem.Kind.STARS;
        com.iamababymod.diaper.SwaddleLogic.wrap(p, kind);
        h.assertTrue(com.iamababymod.diaper.SleepLogic.calmPerTick(p, d) > plain * 1.3F, "спится крепче");
        d.chill = 0;
        com.iamababymod.diaper.ColdLogic.second(p, true);
        h.assertTrue(d.chill == 0, "не мёрзнет");
        for (int i = 0; i < com.iamababymod.diaper.SwaddleLogic.HOPS; i++) com.iamababymod.diaper.SwaddleLogic.hop(p);
        h.assertTrue(com.iamababymod.entity.Story.has(p, "swaddle") && d.swaddleHops == com.iamababymod.diaper.SwaddleLogic.HOPS, "десять прыжков");
        com.iamababymod.diaper.SwaddleLogic.wriggle(p);
        com.iamababymod.diaper.SwaddleLogic.wriggle(p);
        for (int i = 0; i < 80; i++) com.iamababymod.diaper.SwaddleLogic.tick(p);
        h.assertTrue(d.swaddle > 0 && d.wriggles == 0, "отдохнул, и пелёнка села обратно");
        h.assertTrue(com.iamababymod.diaper.DreamLand.missing(p, false, true) == com.iamababymod.diaper.DreamLand.PACIFIER, "рулетику для сна нужна только соска");
        var bus = net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
        h.assertTrue(bus.post(new net.neoforged.neoforge.event.entity.player.AttackEntityEvent(p, p)).isCanceled(), "ручки внутри: не ударить");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD));
        h.assertTrue(bus.post(new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem(p, InteractionHand.MAIN_HAND)).isCanceled(), "и не взять");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MyMod.PACIFIER.get()));
        h.assertFalse(bus.post(new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickItem(p, InteractionHand.MAIN_HAND)).isCanceled(), "а соску можно");
        p.hurtTime = 5;
        com.iamababymod.diaper.SwaddleLogic.tick(p);
        h.assertTrue(d.swaddle == 0, "удар раскутывает");
        p.hurtTime = 0;
        com.iamababymod.diaper.SwaddleLogic.wrap(p, kind);
        p.getInventory().clearContent();
        com.iamababymod.diaper.SwaddleLogic.tick(p);
        h.assertTrue(d.swaddle == 0, "без пелёнки нет и кокона");
        h.succeed();
    }

    private static net.minecraft.world.item.Item dyeFor(com.iamababymod.item.SwaddleItem.Kind kind) {
        return switch (kind) {
            case ROSE -> Items.PINK_DYE;
            case SKY -> Items.LIGHT_BLUE_DYE;
            case BUNNY -> Items.CARROT;
            case KITTY -> Items.COD;
            case BEAR -> Items.HONEYCOMB;
            case WHALE -> Items.KELP;
            case DUCK -> Items.EGG;
            case STARS -> Items.GLOWSTONE_DUST;
        };
    }

    /** Няня укутывает только приятеля и только если он сам попросил; своей пелёнки нет, подарит. */
    @GameTest(template = FLOOR, batch = "swaddleNanny", timeoutTicks = 700)
    public static void swaddleByNanny(GameTestHelper h) {
        ServerPlayer p = realPlayer(h);
        NannyEntity nanny = h.spawn(MyMod.NANNY.get(), new BlockPos(1, 2, 1));
        h.assertFalse(opens(nanny, p, "sw_wrap"), "незнакомая не укутывает");
        befriend(nanny, p);
        h.assertTrue(opens(nanny, p, "sw_wrap") && DiaperLogic.data(p).swaddle == 0, "сама не укутывает, ждёт просьбы");
        nanny.setNoGravity(true);
        var log = com.iamababymod.diaper.DiaperLogic.data(p);
        nanny.teleportTo(p.getX() + 1, p.getY(), p.getZ());
        nanny.playForTest(p, "sw_wrap");
        h.assertTrue(nanny.carry().active(), "взялась за дело");
        h.startSequence().thenWaitUntil(() -> h.assertTrue(nanny.carry().baby() == p, "на ручках: " + nanny.carry().state())).thenExecute(() -> {
            h.assertTrue(log.swaddle > 0 && log.swaddleBow && com.iamababymod.entity.Story.has(p, "swaddle_nanny") && com.iamababymod.entity.Story.has(p, "carried"), "укутала, бантик, взяла");
            h.assertTrue(p.getInventory().items.stream().filter(s -> s.getItem() instanceof com.iamababymod.item.SwaddleItem).count() == 1, "подарила одну");
            h.assertFalse(opens(nanny, p, "sw_wrap"), "уже в пелёнке");
            h.assertTrue(opens(nanny, p, "sw_down") && opens(nanny, p, "sw_more"), "можно попросить");
            nanny.closeTalks();
            nanny.carry().answer(false);
            p.setShiftKeyDown(true);
            p.stopRiding();
            h.assertTrue(p.getVehicle() == nanny, "Shift не роняет");
            p.setShiftKeyDown(false);
            nanny.carry().skip(com.iamababymod.entity.NannyCarry.PACIFIER - 2);
        }).thenWaitUntil(() -> h.assertTrue(log.pacifier, "через минуту соска")).thenExecute(() -> {
            h.assertTrue(nanny.carry().state().startsWith("HOLD"), "ещё не укачивает");
            com.iamababymod.diaper.DreamLand.promise(p, false);
            p.getPersistentData().putBoolean("mymod_dream_roll", true);
            nanny.carry().skip(com.iamababymod.entity.NannyCarry.ROCK - 2);
        }).thenWaitUntil(() -> h.assertTrue(nanny.carry().state().equals("ROCK"), "через две укачивает")).thenExecute(() -> {
            nanny.carry().answer(true);
            nanny.carry().skip(com.iamababymod.entity.NannyCarry.ROCK * 3);
        }).thenExecuteAfter(30, () -> h.assertTrue(nanny.carry().state().startsWith("HOLD"), "попросил подольше, не укачивает")).thenExecute(() -> {
            for (int i = 0; i < com.iamababymod.diaper.SwaddleLogic.WRIGGLES; i++) com.iamababymod.diaper.SwaddleLogic.wriggle(p);
            h.assertTrue(p.getVehicle() == null && log.swaddle == 0, "выпутался и с ручек");
        }).thenExecuteAfter(5, () -> {
            h.assertFalse(nanny.carry().active(), "ручки свободны");
            nanny.carry().begin(p);
        }).thenWaitUntil(() -> h.assertTrue(nanny.carry().baby() == p, "ещё раз")).thenExecute(() -> {
            h.assertTrue(p.getInventory().items.stream().filter(s -> s.getItem() instanceof com.iamababymod.item.SwaddleItem).count() == 1, "второй раз своя");
            nanny.closeTalks();
            nanny.carry().down();
        }).thenWaitUntil(() -> h.assertTrue(p.getVehicle() == null && !nanny.carry().active(), "поставила")).thenExecute(() -> {
            h.assertTrue(log.swaddle > 0 && log.pacifier, "рулетик цел, соска при нём");
            nanny.discard();
            h.getLevel().getServer().getPlayerList().remove(p);
        }).thenSucceed();
    }

    /** Друг пеленает друга: без согласия никак, потом пелёнка, потом бантик, и всё не сразу. */
    @GameTest(template = FLOOR)
    public static void swaddleFriend(GameTestHelper h) {
        ServerPlayer who = player(h), friend = player(h);
        DiaperData d = DiaperLogic.data(friend);
        who.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MyMod.SWADDLES.get(com.iamababymod.item.SwaddleItem.Kind.DUCK).get()));
        for (int i = 0; i < 30; i++) com.iamababymod.diaper.SwaddleLogic.bundle(who, friend);
        h.assertTrue(d.swaddle == 0, "без согласия нельзя");
        h.assertFalse(com.iamababymod.diaper.SwaddleLogic.agree(who, friend), "сам за друга не согласишься");
        h.assertTrue(com.iamababymod.diaper.SwaddleLogic.agree(friend, who), "согласен");
        for (int i = 0; i < com.iamababymod.diaper.SwaddleLogic.HANDS - 1; i++) com.iamababymod.diaper.SwaddleLogic.bundle(who, friend);
        h.assertTrue(d.swaddle == 0, "не сразу");
        com.iamababymod.diaper.SwaddleLogic.bundle(who, friend);
        h.assertTrue(d.swaddle > 0 && !d.swaddleBow && who.getMainHandItem().isEmpty(), "сначала просто пелёнка");
        for (int i = 0; i < com.iamababymod.diaper.SwaddleLogic.HANDS; i++) com.iamababymod.diaper.SwaddleLogic.bundle(who, friend);
        h.assertTrue(d.swaddleBow, "потом бантик");
        h.succeed();
    }

    /** Своя ячейка: надеть, поменять и снять щелчком. Трусики держат меньше полноценного. */
    @GameTest(template = FLOOR)
    public static void diaperSlot(GameTestHelper h) {
        ServerPlayer p = player(h);
        DiaperData d = DiaperLogic.data(p);
        DiaperLogic.clickSlot(p);
        h.assertTrue(!d.worn, "пусто на пусто");
        p.inventoryMenu.setCarried(new ItemStack(Items.DIRT));
        DiaperLogic.clickSlot(p);
        h.assertTrue(!d.worn && p.inventoryMenu.getCarried().is(Items.DIRT), "чужое не надеть");
        ItemStack pants = DiaperDesign.withLook(new ItemStack(MyMod.DIAPER.get()), DiaperData.WHITE, DiaperDesign.Pattern.KITTY);
        p.inventoryMenu.setCarried(pants.copy());
        DiaperLogic.clickSlot(p);
        h.assertTrue(d.worn && d.hero == DiaperDesign.Pattern.KITTY && p.inventoryMenu.getCarried().isEmpty(), "надел трусики");
        h.assertTrue(ItemStack.isSameItemSameComponents(DiaperLogic.wornStack(p), pants), "в ячейке тот же");
        h.assertTrue(DiaperLogic.soggyDelay(d) == Config.SOGGY_DELAY.get() * DiaperLogic.MINUTE, "трусики по настройке");
        p.inventoryMenu.setCarried(new ItemStack(MyMod.DIAPER.get()));
        DiaperLogic.clickSlot(p);
        h.assertTrue(d.worn && d.hero == null && ItemStack.isSameItemSameComponents(p.inventoryMenu.getCarried(), pants), "поменял, чистые вернулись");
        h.assertTrue(DiaperLogic.soggyDelay(d) == 2 * Config.SOGGY_DELAY.get() * DiaperLogic.MINUTE, "полноценный держит вдвое дольше");
        p.inventoryMenu.setCarried(ItemStack.EMPTY);
        d.used = true;
        d.fill = 2;
        DiaperLogic.clickSlot(p);
        h.assertTrue(!d.worn && d.fill == 0 && p.inventoryMenu.getCarried().is(MyMod.USED_DIAPER), "снял мокрый");
        h.succeed();
    }

    /** Дневник: рисунок навсегда, наклейку можно содрать, новый даёт няня, а два прежних лежат про запас. */
    @GameTest(template = FLOOR)
    public static void notebook(GameTestHelper h) {
        ServerPlayer p = realPlayer(h);
        NannyEntity nanny = h.spawn(MyMod.NANNY.get(), 2, 1, 2);
        byte[] cells = new byte[com.iamababymod.diaper.Notebook.CELLS];
        cells[5] = 1;
        h.assertFalse(com.iamababymod.diaper.Notebook.draw(p, 1, cells), "без дневника не рисуем");
        h.assertFalse(nanny.isOpenForTest(p, "diary_new") || nanny.isOpenForTest(p, "diary_where"), "дневника ещё не было");
        p.getInventory().add(new ItemStack(MyMod.DIARY.get()));
        com.iamababymod.diaper.Diary.open(p);
        h.assertTrue(com.iamababymod.diaper.Notebook.draw(p, 1, cells), "простой карандаш есть всегда");
        cells[5] = 0;
        cells[6] = 4;
        h.assertFalse(com.iamababymod.diaper.Notebook.draw(p, 1, cells), "красный только с мелками");
        p.getInventory().add(new ItemStack(MyMod.CRAYONS.get()));
        h.assertTrue(com.iamababymod.diaper.Notebook.draw(p, 1, cells), "мелки");
        byte[] page = com.iamababymod.diaper.Notebook.page(com.iamababymod.diaper.Notebook.book(p), 1);
        h.assertTrue(page[5] == 1 && page[6] == 4, "старое не стёрлось");
        h.assertFalse(com.iamababymod.diaper.Notebook.draw(p, 1, new byte[7]) || com.iamababymod.diaper.Notebook.draw(p, 99, cells), "чужие пакеты");
        var bow = new com.iamababymod.diaper.Notebook.Sticker(0, 2, 50, 60, 350);
        h.assertFalse(com.iamababymod.diaper.Notebook.stick(p, bow), "нет пачки");
        p.getInventory().add(new ItemStack(MyMod.STICKERS.get()));
        h.assertTrue(com.iamababymod.diaper.Notebook.stick(p, bow) && com.iamababymod.diaper.Notebook.find(p, MyMod.STICKERS.get()).getDamageValue() == 1, "приклеили");
        h.assertFalse(com.iamababymod.diaper.Notebook.stick(p, new com.iamababymod.diaper.Notebook.Sticker(0, 999, 0, 0, 0)), "такой наклейки нет");
        h.assertTrue(com.iamababymod.diaper.Notebook.peel(p, bow) && com.iamababymod.diaper.Notebook.find(p, MyMod.STICKERS.get()).getDamageValue() == 0 && !com.iamababymod.diaper.Notebook.peel(p, bow), "содрали один раз");
        h.assertTrue(nanny.isOpenForTest(p, "diary_new") && !nanny.isOpenForTest(p, "diary_back"), "просим новый");
        nanny.playForTest(p, "diary_oops");
        h.assertTrue(has(p, MyMod.DIARY) == 1 && com.iamababymod.diaper.Notebook.drawn(p), "не терял — не выдаст");
        nanny.playForTest(p, "diary_give");
        h.assertTrue(has(p, MyMod.DIARY) == 1 && !com.iamababymod.diaper.Notebook.drawn(p) && com.iamababymod.diaper.Notebook.copies(p) == 1, "чистый взамен старого");
        for (int i = 0; i < 3; i++) {
            cells[20 + i] = 2;
            com.iamababymod.diaper.Notebook.draw(p, 0, cells);
            com.iamababymod.diaper.Diary.open(p);
            com.iamababymod.diaper.Diary.open(p);
        }
        h.assertTrue(com.iamababymod.diaper.Notebook.copies(p) == 2, "ровно две копии");
        com.iamababymod.diaper.Notebook.takeDiary(p);
        nanny.playForTest(p, "diary_oops");
        h.assertTrue(has(p, MyMod.DIARY) == 1 && !com.iamababymod.diaper.Notebook.drawn(p), "потерял, получил новый");
        nanny.playForTest(p, "diary_backed");
        h.assertTrue(com.iamababymod.diaper.Notebook.page(com.iamababymod.diaper.Notebook.book(p), 0)[22] == 2 && has(p, MyMod.DIARY) == 1, "вернула прежний");
        for (String name : com.iamababymod.diaper.Notebook.STICKERS) {
            h.assertTrue(ModTests.class.getResource("/assets/iamababymod/textures/gui/sticker/" + name + ".png") != null, "нет наклейки " + name);
        }
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** Телевизор: шесть частей, пульт, пауза, перемотка; ломается целиком и даёт один предмет. */
    @GameTest(template = FLOOR)
    public static void tv(GameTestHelper h) {
        ServerPlayer p = realPlayer(h);
        net.minecraft.server.level.ServerLevel level = h.getLevel();
        BlockPos main = h.absolutePos(new BlockPos(3, 2, 3));
        p.teleportTo(main.getX() + 0.5, main.getY(), main.getZ() - 2);
        com.iamababymod.block.TvBlock.hang(level, main, net.minecraft.core.Direction.NORTH);
        int parts = 0;
        for (BlockPos pos : BlockPos.betweenClosed(main.offset(-1, 0, 0), main.offset(1, 1, 0))) {
            var tv = com.iamababymod.block.TvBlock.at(level, pos);
            parts += tv != null && tv.getBlockPos().equals(main) ? 1 : 0;
        }
        h.assertTrue(parts == 6, "частей: " + parts);
        var tv = com.iamababymod.block.TvBlock.at(level, main);
        h.assertTrue(new com.iamababymod.block.TvBlock.Control(main, 0, "llamigos", 0).apply(p) && tv.video.equals("llamigos") && p.getUUID().equals(tv.by), "включили");
        h.assertTrue(level.getBlockState(main.above()).getValue(com.iamababymod.block.TvBlock.LIT), "экран светится");
        h.assertTrue(new com.iamababymod.block.TvBlock.Control(main, 4, "", 600).apply(p) && tv.at() == 600, "перемотка");
        h.assertTrue(new com.iamababymod.block.TvBlock.Control(main, 2, "", 0).apply(p) && tv.paused == 600, "пауза");
        new com.iamababymod.block.TvBlock.Control(main, 2, "", 0).apply(p);
        h.assertTrue(tv.paused < 0 && tv.at() == 600, "дальше с того же места");
        new com.iamababymod.block.TvBlock.Control(main, 3, "", 99).apply(p);
        h.assertTrue(tv.volume == 10, "громкость не больше десяти");
        h.assertFalse(new com.iamababymod.block.TvBlock.Control(main, 5, "wing_it", tv.show - 1).apply(p), "опоздавшее «дальше»");
        h.assertTrue(new com.iamababymod.block.TvBlock.Control(main, 5, "wing_it", tv.show).apply(p) && tv.video.equals("wing_it"), "следующий");
        p.teleportTo(main.getX() + 30, main.getY(), main.getZ());
        h.assertFalse(new com.iamababymod.block.TvBlock.Control(main, 1, "", 0).apply(p), "издалека пульт не достаёт");
        for (String name : com.iamababymod.block.TvBlock.CARTOONS) {
            h.assertTrue(ModTests.class.getResource("/assets/iamababymod/tv/" + name + ".mp4") != null, "нет мультика " + name);
        }
        level.destroyBlock(main.offset(1, 1, 0), false);
        h.assertTrue(BlockPos.betweenClosedStream(main.offset(-1, 0, 0), main.offset(1, 1, 0)).allMatch(b -> level.getBlockState(b).isAir()), "разобрался целиком");
        long items = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(main).inflate(3)).stream().filter(e -> e.getItem().is(MyMod.TV_ITEM.get())).count();
        h.assertTrue(items == 1, "выпало телевизоров: " + items);
        level.getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** Домашние вещи включаются, а няня за ними хлопочет и прибирает за собой. */
    @GameTest(template = FLOOR, timeoutTicks = 400, batch = "homeChores")   // отдельно: соседние тесты отвлекают няню
    public static void chores(GameTestHelper h) {
        net.minecraft.server.level.ServerLevel level = h.getLevel();
        BlockPos low = new BlockPos(4, 2, 5), wash = new BlockPos(1, 2, 5);
        var stove = MyMod.HOME.get(com.iamababymod.block.HomeBlock.Kind.STOVE).get();
        var washer = MyMod.HOME.get(com.iamababymod.block.HomeBlock.Kind.WASHER).get();
        h.setBlock(low, stove);
        h.setBlock(wash, washer);
        washer.run(level, h.absolutePos(wash), true);
        h.assertTrue(level.getBlockState(h.absolutePos(wash)).getValue(com.iamababymod.block.HomeBlock.RUN) && level.getBlockTicks().hasScheduledTick(h.absolutePos(wash), washer), "стирает и сама закончит");
        NannyEntity nanny = h.spawn(MyMod.NANNY.get(), 4, 2, 1);
        nanny.routine().busy(h.absolutePos(low));
        boolean[] lit = {false};
        h.onEachTick(() -> lit[0] |= level.getBlockState(h.absolutePos(low)).getValue(com.iamababymod.block.HomeBlock.RUN));
        h.succeedWhen(() -> {
            h.assertTrue(lit[0], "няня зажгла плиту: " + nanny.routine().state() + " " + nanny.position() + " свободна " + nanny.isFree() + " время " + level.getDayTime());
            h.assertFalse(level.getBlockState(h.absolutePos(low)).getValue(com.iamababymod.block.HomeBlock.RUN), "и погасила");
            h.assertTrue(nanny.getMainHandItem().isEmpty(), "миску убрала");
        });
    }

    private static com.iamababymod.diaper.SheepGame sheep(java.util.List<com.iamababymod.diaper.SheepGame.Event> heard) {
        return new com.iamababymod.diaper.SheepGame(heard::add);
    }

    /** Нажатие у самой земли не пропадает: овечка прыгает в тот же такт, что и приземляется. */
    @GameTest(template = FLOOR)
    public static void sheepJumpsAtOnce(GameTestHelper h) {
        int air = 0;
        var plain = sheep(new java.util.ArrayList<>());
        plain.press();
        do {
            plain.tick();
            air++;
        } while (plain.y > 0);
        plain.press();
        plain.tick();
        h.assertTrue(plain.y > 3, "сразу после приземления прыгает во всю силу: " + plain.y);
        for (int early = 1; early <= 2; early++) { // чуть раньше земли
            var game = sheep(new java.util.ArrayList<>());
            game.press();
            for (int i = 0; i < air - early; i++) {
                game.tick();
            }
            h.assertTrue(game.y > 0, "ещё в воздухе");
            game.press();
            for (int i = 0; i < early + 6; i++) {
                game.tick();
            }
            h.assertTrue(game.y > 10, "нажали за " + early + " до земли, прыжок полный: " + game.y);
        }
        var twice = sheep(new java.util.ArrayList<>());
        twice.press();
        for (int i = 0; i < 10; i++) {
            twice.tick();
        }
        twice.press();
        while (twice.y + 4 * twice.vy > 0 || twice.vy > 0) {
            twice.tick();
        }
        twice.press(); // оба прыжка потрачены, земля совсем рядом
        for (int i = 0; i < 9; i++) {
            twice.tick();
        }
        h.assertTrue(twice.y > 10, "после двойного прыжка тоже: " + twice.y);
        h.succeed();
    }

    /** Три сердечка: три задетых заборчика, отдых, новый забег. Кувырок прыгать не мешает. */
    @GameTest(template = FLOOR)
    public static void sheepThreeLives(GameTestHelper h) {
        var heard = new java.util.ArrayList<com.iamababymod.diaper.SheepGame.Event>();
        var game = sheep(heard);
        while (game.score < 2) {
            if (game.jumpTime()) {
                game.press();
            }
            game.tick();
        }
        for (int left = 2; left >= 0; left--) {
            for (int i = 0; i < 400 && game.lives > left; i++) {
                game.tick();
            }
            h.assertTrue(game.lives == left, "осталось " + left + ", а в игре " + game.lives);
            h.assertTrue(game.resting() == (left == 0), "отдыхает только без сердечек");
            if (left > 0) {
                game.press();
                game.tick();
                h.assertTrue(game.y > 3, "прыгает и посреди кувырка: " + game.y);
            }
        }
        h.assertTrue(heard.getLast() == com.iamababymod.diaper.SheepGame.Event.REST, "прилегла: " + heard);
        float run = game.run;
        game.press();
        game.tick();
        h.assertTrue(game.resting() && game.run == run, "случайное нажатие новый забег не начинает");
        for (int i = 0; i < com.iamababymod.diaper.SheepGame.BREATH; i++) {
            game.tick();
        }
        game.press();
        h.assertTrue(game.lives == 3 && game.score == 0 && game.best == 2, "новый забег, а лучший счёт помним: " + game.best);
        h.succeed();
    }

    /** Кто прыгает вовремя, бежит долго: нажатие на светлой полоске всегда выручает. */
    @GameTest(template = FLOOR)
    public static void sheepIsFair(GameTestHelper h) {
        for (int round = 0; round < 20; round++) {
            var game = sheep(new java.util.ArrayList<>());
            for (int i = 0; i < 4000; i++) {
                if (game.jumpTime()) {
                    game.press();
                }
                game.tick();
            }
            h.assertTrue(game.lives == 3 && game.score > 50, "сердечек " + game.lives + ", заборчиков " + game.score);
        }
        h.succeed();
    }

    /** Скорость не выше предела, и на любой скорости один прыжок берёт и заборчик, и все три звёздочки над ним. */
    @GameTest(template = FLOOR)
    public static void sheepTakesEveryStar(GameTestHelper h) {
        var game = sheep(new java.util.ArrayList<>());
        int stars = 0;
        for (int i = 0; i < 12000; i++) {
            float apex = game.speed * 11; // вершина прыжка точно над серединой группы
            if (game.y == 0 && game.things.stream().anyMatch(t -> !t.star && !t.done && t.index == 0 && t.x > 46 && t.x - 46 + (t.size - 1) * com.iamababymod.diaper.SheepGame.STEP / 2 <= apex)) {
                game.press();
            }
            stars += (int) game.things.stream().filter(t -> t.star && !t.done && t.x < 30).count();
            game.tick();
            h.assertTrue(game.speed <= com.iamababymod.diaper.SheepGame.TOP, "быстрее предела: " + game.speed);
            h.assertTrue(game.score < 51 || game.speed > com.iamababymod.diaper.SheepGame.TOP - 0.01F, "к семнадцатой группе уже предел: " + game.speed);
        }
        h.assertTrue(stars == 0 && game.lives == 3 && game.speed == com.iamababymod.diaper.SheepGame.TOP && game.stars > 100, "упущено " + stars + ", сердечек " + game.lives + ", поймано " + game.stars);
        h.succeed();
    }

    /** Попадаются и по два, и по три подряд; задетая группа отнимает одно сердечко, а не по одному за заборчик. */
    @GameTest(template = FLOOR)
    public static void sheepMeetsGroups(GameTestHelper h) {
        var game = sheep(new java.util.ArrayList<>());
        var sizes = new java.util.TreeSet<Integer>();
        for (int i = 0; i < 12000; i++) {
            if (game.jumpTime()) {
                game.press();
            }
            game.tick();
            game.things.stream().filter(t -> !t.star).forEach(t -> sizes.add(t.size));
            h.assertTrue(game.score >= 5 || sizes.stream().allMatch(s -> s == 1), "сначала по одному: " + sizes);
        }
        h.assertTrue(sizes.equals(java.util.Set.of(1, 2, 3)) && game.lives == 3, "группы " + sizes + ", сердечек " + game.lives);
        for (int i = 0; i < 4000; i++) {
            var next = game.things.stream().filter(t -> !t.star && !t.done).findFirst().orElse(null);
            if (game.y == 0 && next != null && next.size == 3) {
                int score = game.score;
                while (game.things.stream().anyMatch(t -> t.group == next.group && !t.star && t.x > 40)) {
                    game.tick();
                }
                h.assertTrue(game.lives == 2 && game.score == score, "за тройку одно сердечко: " + game.lives);
                h.succeed();
                return;
            }
            if (game.jumpTime()) {
                game.press();
            }
            game.tick();
        }
        h.fail("тройка так и не встретилась");
    }

    /** Даже после самого неудачного двойного прыжка до следующего заборчика остаётся время. */
    @GameTest(template = FLOOR)
    public static void sheepAlwaysHasTime(GameTestHelper h) {
        var random = new java.util.Random(7);
        double least = 99;
        for (int round = 0; round < 60; round++) {
            var game = sheep(new java.util.ArrayList<>());
            int when = 4, second = 10, air = 0;
            for (int i = 0; i < 4000; i++) {
                float ahead = (float) game.things.stream().filter(t -> !t.star && !t.done).mapToDouble(t -> t.x - 46).min().orElse(999);
                if (game.landed == 0) {
                    least = Math.min(least, ahead / game.speed);
                }
                if (game.y == 0) {
                    air = 0;
                    int size = game.things.stream().filter(t -> !t.star && !t.done).findFirst().map(t -> t.size).orElse(1);
                    if (ahead <= Math.min(game.speed * when, game.speed * 19 - (size - 1) * com.iamababymod.diaper.SheepGame.STEP)) {
                        game.press();
                        when = 4 + random.nextInt(14);
                        second = 6 + random.nextInt(15);
                    }
                } else if (++air == second) {
                    game.press();
                }
                game.tick();
            }
            h.assertTrue(game.lives == 3, "заборчик, который нельзя было взять: счёт " + game.score);
        }
        h.assertTrue(least > 2, "времени после приземления, тактов: " + least);
        h.succeed();
    }

    /** Прорезыватель: не кончается, три раза пожевал, вылез зубик; в день один, всего двадцать. */
    @GameTest(template = FLOOR, batch = "teeth")
    public static void teetherGrowsTeeth(GameTestHelper h) {
        ServerPlayer p = realPlayer(h);
        ItemStack ring = new ItemStack(MyMod.TEETHER.get());
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ring);
        ring.use(h.getLevel(), p, net.minecraft.world.InteractionHand.MAIN_HAND);
        h.assertTrue(p.isUsingItem() && p.getUseItemRemainingTicks() > 0, "жуёт");
        for (int i = 0; i < 3; i++) {
            h.assertTrue(com.iamababymod.diaper.Teeth.count(p) == 0, "рано: " + i);
            ItemStack left = ring.finishUsingItem(h.getLevel(), p);
            h.assertTrue(left.is(MyMod.TEETHER) && left.getCount() == 1, "колечко цело");
        }
        h.assertTrue(com.iamababymod.diaper.Teeth.count(p) == 1 && com.iamababymod.entity.Story.has(p, "tooth"), "первый зубик");
        long today = h.getLevel().getDayTime() / 24000;
        for (int i = 0; i < 9; i++) {
            com.iamababymod.diaper.Teeth.chew(p, today);
        }
        h.assertTrue(com.iamababymod.diaper.Teeth.count(p) == 1, "в день один зубик");
        for (int day = 1; day <= 25; day++) {
            for (int i = 0; i < 3; i++) {
                com.iamababymod.diaper.Teeth.chew(p, today + day);
            }
        }
        h.assertTrue(com.iamababymod.diaper.Teeth.count(p) == com.iamababymod.diaper.Teeth.ALL && com.iamababymod.entity.Story.has(p, "teeth_all"), "всего двадцать: " + com.iamababymod.diaper.Teeth.count(p));
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** С соской жевать нельзя: она выскакивает и остаётся у игрока. */
    @GameTest(template = FLOOR, batch = "teeth")
    public static void teetherPopsPacifier(GameTestHelper h) {
        ServerPlayer p = realPlayer(h);
        com.iamababymod.diaper.PacifierLogic.putIn(p, new ItemStack(MyMod.PACIFIER.get()));
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(MyMod.TEETHER.get()));
        p.getMainHandItem().use(h.getLevel(), p, net.minecraft.world.InteractionHand.MAIN_HAND);
        h.assertTrue(!DiaperLogic.data(p).pacifier && has(p, MyMod.PACIFIER) == 1, "соска вынута");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }
}
