package com.iamababymod.gametest;

import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperData;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.entity.NannyEntity;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** gradlew runDemo: сам создаёт мир, показывает мод и сохраняет снимки. */
@EventBusSubscriber(modid = MyMod.MOD_ID, value = Dist.CLIENT)
public class Demo {
    private record Step(int delay, Runnable action) {}

    private static final Deque<Step> STEPS = new ArrayDeque<>();
    private static final boolean VILLAGE = "6".equals(System.getenv("DEMO_PART"));
    private static boolean started;
    private static boolean planned;
    private static int wait;

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (!Boolean.getBoolean("iamababymod.demo")) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (!started) {
            if (mc.getOverlay() != null || mc.screen == null) {
                return;
            }
            started = true;
            mc.options.pauseOnLostFocus = false;
            mc.options.onboardAccessibility = false;
            GameRules rules = new GameRules();
            rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
            mc.createWorldOpenFlows().createFreshLevel("demo" + System.currentTimeMillis(),
                    new LevelSettings("demo", GameType.CREATIVE, false, Difficulty.NORMAL, true, rules, WorldDataConfiguration.DEFAULT),
                    new WorldOptions(VILLAGE ? 20261226 : 1, VILLAGE, false),
                    r -> r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(VILLAGE ? WorldPresets.NORMAL : WorldPresets.FLAT).value().createWorldDimensions(),
                    new TitleScreen());
            return;
        }
        if (mc.player == null || mc.level == null) {
            return;
        }
        if (!planned) {
            planned = true;
            plan(mc);
            wait = 60;
        }
        if (--wait <= 0 && !STEPS.isEmpty()) {
            Step step = STEPS.poll();
            step.action.run();
            wait = step.delay;
        }
    }

    private static void step(int wait, Runnable action) {
        STEPS.add(new Step(wait, action));
    }

    private static void cmd(Minecraft mc, String... commands) {
        step(8, () -> {
            for (String c : commands) {
                mc.player.connection.sendCommand(c);
            }
        });
    }

    private static void shot(Minecraft mc, String name) {
        step(3, () -> {
            mc.getToasts().clear();
            if (!name.contains("nanny")) {
                mc.gui.getChat().clearMessages(true);
            }
            mc.options.hideGui = name.endsWith("_clean");
        });
        step(5, () -> Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), m -> {}));
        step(1, () -> mc.options.hideGui = false);
    }

    private static void use(Minecraft mc) {
        step(12, () -> mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND));
    }

    /** Ждёт условия, но не дольше limit тиков, и пишет в журнал, дождался ли. */
    private static void until(Minecraft mc, String name, int limit, Predicate<NannyEntity> test) {
        int[] left = {limit};
        Runnable[] check = new Runnable[1];
        check[0] = () -> {
            NannyEntity nanny = nanny(mc);
            if (nanny != null && test.test(nanny)) {
                System.out.println("DEMO ok " + name + " after " + (limit - left[0]));
            } else if (--left[0] <= 0) {
                System.out.println("DEMO TIMEOUT " + name);
            } else {
                STEPS.addFirst(new Step(1, check[0]));
            }
        };
        step(1, check[0]);
    }

    private static NannyEntity nanny(Minecraft mc) {
        ServerPlayer p = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
        return p.serverLevel().getEntitiesOfClass(NannyEntity.class, p.getBoundingBox().inflate(40)).stream().findFirst().orElse(null);
    }

    private static void server(Minecraft mc, BiConsumer<NannyEntity, ServerPlayer> action) {
        step(8, () -> mc.getSingleplayerServer().execute(() ->
                action.accept(nanny(mc), mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst())));
    }

    private static void fov(Minecraft mc, int fov) {
        step(12, () -> mc.options.fov().set(fov));
    }

    /** Нажимает кнопку открытого окна по ключу перевода. */
    private static void press(Minecraft mc, String key) {
        step(8, () -> {
            String label = net.minecraft.network.chat.Component.translatable(key).getString();
            boolean found = mc.screen != null && mc.screen.children().stream()
                    .filter(c -> c instanceof net.minecraft.client.gui.components.Button b && b.getMessage().getString().equals(label))
                    .map(c -> (net.minecraft.client.gui.components.Button) c).findFirst().map(b -> {
                        b.onPress();
                        return true;
                    }).orElse(false);
            System.out.println("DEMO press " + key + " " + found);
        });
    }

    private static void face(Minecraft mc, CameraType type) {
        step(15, () -> mc.options.setCameraType(type));
    }

    /** Восьмая часть, DEMO_PART=8: манеж, прыгунки, стульчик, присыпка и крем. */
    private static void planNursery(Minecraft mc) {
        cmd(mc, "time set 6000", "gamerule doDaylightCycle false", "gamemode survival", "tp @s 0.5 -60 0.5 0 14");
        // Вся мебель в четырёх расцветках
        String[] looks = {"pink", "blue", "mint", "lilac"};
        for (int i = 0; i < 4; i++) {
            cmd(mc, "setblock " + (4 - i * 2) + " -60 5 iamababymod:high_chair[facing=north,look=" + looks[i] + "]", "setblock " + (5 - i * 3) + " -60 8 iamababymod:jumper[facing=north,look=" + looks[i] + "]");
        }
        cmd(mc, "tp @s 0.5 -58.8 1.6 0 18");
        shot(mc, "81_furniture_clean");
        cmd(mc, "tp @s 2.9 -60 2.7 -35 8");
        fov(mc, 50);
        shot(mc, "82_chair_close_clean");
        cmd(mc, "fill -8 -60 3 8 -60 9 air", "setblock 0 -60 4 iamababymod:jumper[facing=north,look=blue]", "tp @s 0.9 -60 1.6 10 10");
        shot(mc, "83_jumper_close_clean");
        cmd(mc, "fill -8 -60 3 8 -60 9 air");
        fov(mc, 70);
        // Манеж 3 x 3 с шариками
        for (int x = -1; x <= 1; x++) {
            for (int z = 3; z <= 5; z++) {
                cmd(mc, "setblock " + x + " -60 " + z + " iamababymod:playpen");
            }
        }
        cmd(mc, "tp @s 2.6 -59 0.2 25 25");
        shot(mc, "84_pen_clean");
        cmd(mc, "tp @s 0.5 -60 1.6 0 40", "item replace entity @s weapon.mainhand with pink_wool");
        step(12, () -> mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, (net.minecraft.world.phys.BlockHitResult) mc.hitResult));
        cmd(mc, "clear @s");
        step(12, () -> mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, (net.minecraft.world.phys.BlockHitResult) mc.hitResult));
        step(20, () -> {});
        shot(mc, "85_pen_inside_nanny");
        cmd(mc, "tp @s 0.5 -59.9 4.5 180 20");
        face(mc, CameraType.THIRD_PERSON_FRONT);
        shot(mc, "86_pen_player_clean");
        face(mc, CameraType.FIRST_PERSON);
        cmd(mc, "fill -8 -60 3 8 -60 9 air", "setblock 0 -60 4 iamababymod:jumper[facing=north]", "tp @s 0.5 -60 1.6 0 20");
        // Прыгунки: настоящий пробел в такт
        step(12, () -> mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, (net.minecraft.world.phys.BlockHitResult) mc.hitResult));
        step(20, () -> {});
        shot(mc, "87_jump_first_nanny");
        face(mc, CameraType.THIRD_PERSON_FRONT);
        step(1, () -> mc.player.setXRot(5));
        for (int i = 0; i < 420; i++) {
            int n = i;
            step(1, () -> {
                boolean press = mc.player.getVehicle() instanceof com.iamababymod.entity.SeatEntity seat && seat.ready();
                mc.options.keyJump.setDown(press);
                if (n % 60 == 0 && mc.player.getVehicle() instanceof com.iamababymod.entity.SeatEntity seat) {
                    System.out.println("DEMO combo " + seat.combo());
                }
            });
            if (i > 300 && i % 5 == 0 && i < 345) {
                step(1, () -> Screenshot.grab(mc.gameDirectory, "88_jump_" + n + ".png", mc.getMainRenderTarget(), m -> {}));
            }
        }
        face(mc, CameraType.FIRST_PERSON);
        shot(mc, "89_combo");
        step(1, () -> mc.options.keyJump.setDown(false));
        step(5, () -> mc.options.keyShift.setDown(true));
        step(10, () -> mc.options.keyShift.setDown(false));
        step(5, () -> System.out.println("DEMO out " + mc.player.position() + " riding " + mc.player.isPassenger()));
        // Стульчик и манка
        cmd(mc, "setblock 0 -60 4 air", "setblock 0 -60 4 iamababymod:high_chair[facing=north]", "tp @s 0.5 -60 1.6 0 20", "effect give @s hunger 2 150", "item replace entity @s weapon.mainhand with iamababymod:semolina");
        step(12, () -> mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, (net.minecraft.world.phys.BlockHitResult) mc.hitResult));
        step(10, () -> {});
        shot(mc, "90_tray_clean");
        step(12, () -> mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, (net.minecraft.world.phys.BlockHitResult) mc.hitResult));
        step(10, () -> mc.player.setXRot(50));
        shot(mc, "91_chair_first_nanny");
        face(mc, CameraType.THIRD_PERSON_FRONT);
        step(1, () -> mc.player.setXRot(5));
        shot(mc, "92_chair_player_clean");
        step(1, () -> mc.player.setYRot(mc.player.getYRot() + 60));
        step(5, () -> {});
        shot(mc, "93_chair_side_clean");
        face(mc, CameraType.FIRST_PERSON);
        step(1, () -> mc.player.setYRot(mc.player.getYRot() - 60));
        step(5, () -> mc.player.setXRot(50));
        for (int i = 0; i < 4; i++) {
            step(12, () -> {
                net.minecraft.client.KeyMapping.click(mc.options.keyUse.getKey());
                System.out.println("DEMO food " + mc.player.getFoodData().getFoodLevel());
            });
        }
        shot(mc, "94_eaten_nanny");
        step(5, () -> mc.options.keyShift.setDown(true));
        step(10, () -> mc.options.keyShift.setDown(false));
        // Крем, присыпка
        cmd(mc, "setblock 0 -60 4 air", "tp @s 0.5 -60 0.5 0 0", "item replace entity @s weapon.mainhand with iamababymod:cheek_cream");
        use(mc);
        fov(mc, 40);
        face(mc, CameraType.THIRD_PERSON_FRONT);
        shot(mc, "95_cream_clean");
        fov(mc, 70);
        cmd(mc, "item replace entity @s weapon.mainhand with iamababymod:baby_powder");
        use(mc);
        step(1, () -> Screenshot.grab(mc.gameDirectory, "96_powder.png", mc.getMainRenderTarget(), m -> {}));
        face(mc, CameraType.FIRST_PERSON);
        cmd(mc, "clear @s", "give @s iamababymod:playpen", "give @s iamababymod:jumper", "give @s iamababymod:high_chair", "give @s iamababymod:semolina", "give @s iamababymod:baby_powder", "give @s iamababymod:cheek_cream");
        step(15, () -> mc.setScreen(new InventoryScreen(mc.player)));
        shot(mc, "97_icons");
        step(5, () -> mc.setScreen(null));
        step(20, mc::stop);
    }

    /** Девятая часть, DEMO_PART=9: качалки. */
    private static void planRocker(Minecraft mc) {
        cmd(mc, "time set 6000", "gamerule doDaylightCycle false", "gamemode survival");
        String[] kinds = {"midnight", "bunny", "bear", "dino", "kitty", "cloud"};
        for (int i = 0; i < 6; i++) {
            cmd(mc, "setblock " + (5 - i % 3 * 3 - i / 3) + " -60 " + (5 + i / 3 * 4) + " iamababymod:rocker_" + kinds[i] + "[facing=north]");
        }
        cmd(mc, "tp @s 2.5 -58 0.5 0 22");
        shot(mc, "91_all_clean");
        fov(mc, 45);
        cmd(mc, "tp @s -1.5 -58 5.5 0 25");
        shot(mc, "91_back_row_clean");
        cmd(mc, "fill -8 -60 3 8 -60 12 air", "setblock 0 -60 4 iamababymod:rocker_midnight[facing=north]", "tp @s 1.9 -59.6 1.6 32 18");
        fov(mc, 60);
        shot(mc, "92_midnight_clean");
        cmd(mc, "tp @s 3.6 -60 5.0 98 5");
        shot(mc, "93_side_clean");
        fov(mc, 70);
        cmd(mc, "tp @s 0.5 -60 1.6 0 20");
        step(12, () -> mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, (net.minecraft.world.phys.BlockHitResult) mc.hitResult));
        step(20, () -> System.out.println("DEMO rider " + mc.player.isPassenger() + " " + mc.player.position() + " eye " + mc.player.getEyeY()));
        shot(mc, "94_first_nanny");
        step(5, () -> mc.options.keyJump.setDown(true));
        step(5, () -> mc.options.keyJump.setDown(false));
        step(5, () -> net.minecraft.client.KeyMapping.click(mc.options.keyUse.getKey()));
        step(10, () -> net.minecraft.client.KeyMapping.click(mc.options.keyUse.getKey()));
        step(60, () -> {});
        shot(mc, "95_fast_nanny");
        step(1, () -> mc.player.setXRot(35));
        shot(mc, "96_down_nanny");
        face(mc, CameraType.THIRD_PERSON_FRONT);
        step(1, () -> mc.player.setXRot(10));
        for (int i = 0; i < 4; i++) {
            int n = i;
            step(9, () -> Screenshot.grab(mc.gameDirectory, "97_sway_" + n + ".png", mc.getMainRenderTarget(), m -> {}));
        }
        step(1, () -> mc.player.setYRot(mc.player.getYRot() + 60));
        step(5, () -> {});
        shot(mc, "98_player_side_clean");
        fov(mc, 35);
        step(1, () -> {
            mc.player.setYRot(mc.player.getYRot() - 30);
            mc.player.setXRot(-25);
        });
        shot(mc, "98_player_close_clean");
        step(1, () -> {
            mc.player.setYRot(mc.player.getYRot() - 30);
            mc.player.setXRot(-5);
        });
        shot(mc, "98_player_front_clean");
        fov(mc, 70);
        face(mc, CameraType.FIRST_PERSON);
        step(5, () -> mc.options.keyShift.setDown(true));
        step(10, () -> mc.options.keyShift.setDown(false));
        step(5, () -> System.out.println("DEMO out " + mc.player.position() + " riding " + mc.player.isPassenger()));
        for (String kind : kinds) {
            cmd(mc, "give @s iamababymod:rocker_" + kind);
        }
        step(15, () -> mc.setScreen(new InventoryScreen(mc.player)));
        shot(mc, "99_icons");
        step(5, () -> mc.setScreen(null));
        step(20, mc::stop);
    }

    /** Тринадцатая часть, DEMO_PART=13: лужи, сапожки, снеговик, санки, карусель, змей. */
    private static void planWeather(Minecraft mc) {
        cmd(mc, "time set 5000", "gamerule doDaylightCycle false", "gamerule doWeatherCycle false", "gamemode survival", "tp @s 0.5 -58.5 -3 0 22");
        for (int i = 0; i < 4; i++) {
            String look = new String[] {"pink", "blue", "mint", "lilac"}[i];
            cmd(mc, "setblock " + (-6 + i * 4) + " -60 4 iamababymod:carousel[look=" + look + "]");
        }
        step(40, () -> {});
        shot(mc, "130_carousels_clean");
        cmd(mc, "tp @s -1.5 -59 0.5 0 15");
        shot(mc, "130_carousel_near_clean");
        cmd(mc, "tp @s 0.5 -60 1 0 10", "setblock 2 -60 4 air", "setblock -6 -60 4 air", "setblock 6 -60 4 air");
        server(mc, (n, p) -> com.iamababymod.block.CarouselBlock.seats(p.level(), new BlockPos(-2, -60, 4)).getFirst().sit(p));
        step(60, () -> mc.options.hideGui = true);
        frames(mc, "131_ride_eyes", 3, 12);
        face(mc, CameraType.THIRD_PERSON_BACK);
        step(1, () -> mc.options.hideGui = true);
        frames(mc, "131_ride", 4, 14);
        step(1, () -> mc.player.setYRot(mc.player.getYRot() + 90));
        frames(mc, "131_ride_side", 3, 14);
        server(mc, (n, p) -> p.stopRiding());
        cmd(mc, "fill -9 -60 1 9 -56 8 air", "tp @s 0.5 -60 0.5 0 0");
        // Змей
        cmd(mc, "item replace entity @s hotbar.0 with iamababymod:kite_bunny");
        face(mc, CameraType.FIRST_PERSON);
        step(3, () -> mc.player.getInventory().selected = 0);
        use(mc);
        step(120, () -> {});
        step(1, () -> mc.level.getEntitiesOfClass(com.iamababymod.entity.KiteEntity.class, mc.player.getBoundingBox().inflate(40)).stream().findFirst()
                .ifPresent(k -> mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, k.position().add(0, -1.5, 0))));
        frames(mc, "132_kite_eyes", 2, 10);
        face(mc, CameraType.THIRD_PERSON_BACK);
        frames(mc, "132_kite_back", 2, 10);
        face(mc, CameraType.THIRD_PERSON_FRONT);
        step(1, () -> mc.player.setXRot(-5));
        frames(mc, "132_kite_hand", 1, 10);
        face(mc, CameraType.FIRST_PERSON);
        use(mc);
        // Сапожки и лужи
        cmd(mc, "clear @s", "weather rain", "gamerule randomTickSpeed 0");
        for (int i = 0; i < 9; i++) {
            cmd(mc, "setblock " + (-3 + i * 7 % 8) + " -60 " + (2 + i % 4) + " iamababymod:puddle[size=" + i % 3 + "]");
        }
        cmd(mc, "tp @s 0.5 -60 0.5 0 35");
        step(40, () -> {});
        shot(mc, "133_puddles_clean");
        cmd(mc, "item replace entity @s armor.feet with iamababymod:rubber_boots[iamababymod:design=\"bunny\"]", "setblock 0 -60 0 iamababymod:puddle[size=2]", "tp @s 0.5 -60 0.5 0 -28");
        face(mc, CameraType.THIRD_PERSON_FRONT);
        fov(mc, 50);
        shot(mc, "134_boots_clean");
        step(1, () -> mc.player.setYRot(60));
        shot(mc, "134_boots_side_clean");
        for (int i = 0; i < 3; i++) {
            step(14, () -> mc.player.jumpFromGround());
        }
        frames(mc, "135_splash", 6, 3);
        face(mc, CameraType.FIRST_PERSON);
        fov(mc, 70);
        // Снег: снеговики и санки
        cmd(mc, "weather clear", "clear @s", "fill -40 -61 -10 40 -61 60 snow_block", "fill -9 -60 0 9 -60 9 air", "tp @s 0.5 -60 0.5 0 12");
        String[] looks = {"pink", "blue", "mint", "lilac"};
        for (int i = 0; i < 4; i++) {
            cmd(mc, "setblock " + (-3 + i * 2) + " -60 4 iamababymod:snowman[facing=north,balls=3,coal=true,nose=true,scarf=true,look=" + looks[i] + "]",
                    "summon iamababymod:sled " + (-2.5 + i * 2) + " -60 7.5 {Look:" + i + ",Rotation:[160f,0f]}");
        }
        cmd(mc, "setblock 5 -60 4 iamababymod:snowman[balls=1]", "setblock -5 -60 4 iamababymod:snowman[balls=2]");
        shot(mc, "136_snowmen_clean");
        cmd(mc, "tp @s 0.5 -58.6 5.2 0 35");
        shot(mc, "137_sleds_clean");
        cmd(mc, "kill @e[type=iamababymod:sled]", "fill -9 -60 0 9 -60 9 air", "tp @s 0.5 -60 0.5 0 0", "summon iamababymod:sled 0.5 -60 2.5 {Look:0,Rotation:[0f,0f]}", "summon iamababymod:nanny 3 -60 3 {Style:\"classic\"}");
        step(30, () -> {});
        server(mc, (n, p) -> {
            for (int i = 0; i < 4; i++) {
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CAKE));
                n.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
            }
            n.closeTalks();
        });
        server(mc, (n, p) -> n.closeTalks());
        step(5, () -> mc.setScreen(null));
        cmd(mc, "clear @s");
        server(mc, (n, p) -> p.startRiding(p.level().getEntitiesOfClass(com.iamababymod.entity.SledEntity.class, p.getBoundingBox().inflate(9)).getFirst()));
        until(mc, "pulls", 400, n -> !mc.level.getEntitiesOfClass(com.iamababymod.entity.SledEntity.class, n.getBoundingBox().inflate(9), x -> x.puller() != null).isEmpty());
        step(80, () -> mc.options.hideGui = true);
        frames(mc, "138_pull_eyes", 3, 14);
        face(mc, CameraType.THIRD_PERSON_BACK);
        step(1, () -> mc.player.setXRot(12));
        step(1, () -> mc.options.hideGui = true);
        frames(mc, "138_pull", 4, 14);
        step(1, () -> mc.player.setYRot(mc.player.getYRot() + 70));
        frames(mc, "138_pull_side", 3, 14);
        face(mc, CameraType.FIRST_PERSON);
        server(mc, (n, p) -> p.stopRiding());
        // Горка
        cmd(mc, "tp @e[type=iamababymod:nanny] 0 -200 300", "kill @e[type=iamababymod:nanny]", "kill @e[type=iamababymod:sled]");
        for (int i = 0; i < 10; i++) {
            cmd(mc, "fill -3 -60 " + (-4 - i * 2) + " 3 " + (-60 + i) + " " + (-24) + " snow_block");
        }
        cmd(mc, "tp @s 0.5 -50 -23 0 10", "summon iamababymod:sled 0.5 -50 -22.5 {Look:1,Rotation:[0f,0f]}");
        step(20, () -> {});
        server(mc, (n, p) -> p.startRiding(p.level().getEntitiesOfClass(com.iamababymod.entity.SledEntity.class, p.getBoundingBox().inflate(9)).getFirst()));
        face(mc, CameraType.THIRD_PERSON_BACK);
        step(10, () -> mc.options.keyUp.setDown(true));
        step(1, () -> mc.options.hideGui = true);
        frames(mc, "139_hill", 14, 6);
        step(1, () -> mc.options.keyUp.setDown(false));
        face(mc, CameraType.FIRST_PERSON);
        step(20, () -> System.out.println("DEMO sled at " + mc.player.position()));
        cmd(mc, "give @s iamababymod:album");
        step(40, mc::stop);
    }

    /** Десятая часть, DEMO_PART=10: коляски, прогулка с няней и мини-игра. */
    /** Одиннадцатая часть, DEMO_PART=11: площадка, прятки, погремушка, телефон, альбом. */
    /** Ждём, пока сон не начнётся по-настоящему. */
    private static void dreaming(Minecraft mc) {
        int[] left = {600};
        Runnable[] check = new Runnable[1];
        check[0] = () -> {
            if (com.iamababymod.diaper.DreamLand.in(mc.level) || --left[0] <= 0) {
                System.out.println("DEMO dream after " + (600 - left[0]));
            } else {
                STEPS.addFirst(new Step(1, check[0]));
            }
        };
        step(1, check[0]);
    }

    private static com.iamababymod.diaper.DreamBuilder.Dream dream;

    /** Семнадцатая часть, DEMO_PART=17: сны по кроваткам, кит, мишка, сонные игрушки. */
    private static void planDreams(Minecraft mc) {
        cmd(mc, "time set 5000", "gamerule doDaylightCycle false", "gamemode survival", "clear @s", "kill @e[type=!player]");
        for (var theme : com.iamababymod.diaper.DreamBuilder.Theme.values()) {
            String name = theme.key();
            server(mc, (n, p) -> {
                var level = p.server.getLevel(com.iamababymod.diaper.DreamLand.LEVEL);
                com.iamababymod.diaper.DreamLand.begin(p, level, theme);
                dream = com.iamababymod.diaper.DreamLand.dreamForTest(p);
                System.out.println("DEMO " + theme + " stops " + dream.stops() + " " + dream.kinds());
            });
            step(100, () -> {});
            shot(mc, "180_" + name + "_start_nanny");
            face(mc, CameraType.THIRD_PERSON_BACK);
            shot(mc, "181_" + name + "_back_clean");
            face(mc, CameraType.FIRST_PERSON);
            cmd(mc, "gamemode spectator");
            for (int i = 0; i < 5; i++) {
                int at = i;
                server(mc, (n, p) -> {
                    var c = dream.stops().get(at);
                    p.teleportTo(p.serverLevel(), c.getX() - 9, c.getY() + 9, c.getZ() - 14, -33, 28);
                });
                step(25, () -> {});
                shot(mc, "182_" + name + "_" + i + "_clean");
            }
            if (theme == com.iamababymod.diaper.DreamBuilder.Theme.SEA) {
                server(mc, (n, p) -> {
                    var c = dream.stops().get(dream.kinds().indexOf(com.iamababymod.diaper.DreamBuilder.Island.REEF));
                    p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                    p.teleportTo(p.serverLevel(), c.getX() + 0.5, c.getY() - 5, c.getZ() - 5, 0, 15);
                });
                step(40, () -> {});
                shot(mc, "183_reef_inside");
                face(mc, CameraType.THIRD_PERSON_BACK);
                shot(mc, "183_reef_inside_back_clean");
                face(mc, CameraType.FIRST_PERSON);
            }
            cmd(mc, "gamemode survival");
        }
        // Кит
        server(mc, (n, p) -> {
            com.iamababymod.diaper.DreamLand.begin(p, p.server.getLevel(com.iamababymod.diaper.DreamLand.LEVEL), com.iamababymod.diaper.DreamBuilder.Theme.CLOUDS);
            dream = com.iamababymod.diaper.DreamLand.dreamForTest(p);
        });
        step(60, () -> {});
        server(mc, (n, p) -> {
            var c = dream.stops().getFirst();
            p.teleportTo(p.serverLevel(), c.getX() + 3.5, c.getY() + 1, c.getZ() - 3.5, -75, 12);
        });
        step(20, () -> {});
        shot(mc, "184_whale_docked_clean");
        server(mc, (n, p) -> {
            var w = p.serverLevel().getEntitiesOfClass(com.iamababymod.entity.DreamWhale.class, p.getBoundingBox().inflate(60)).getFirst();
            p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
            p.teleportTo(p.serverLevel(), w.getX() + 3, w.getY() + 1.5, w.getZ() + 7.5, 158, 12);
        });
        step(15, () -> {});
        shot(mc, "184_whale_face_clean");
        server(mc, (n, p) -> p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL));
        server(mc, (n, p) -> p.serverLevel().getEntitiesOfClass(com.iamababymod.entity.DreamWhale.class, p.getBoundingBox().inflate(60)).getFirst().interact(p, net.minecraft.world.InteractionHand.MAIN_HAND));
        step(25, () -> {});
        shot(mc, "185_whale_first_nanny");
        face(mc, CameraType.THIRD_PERSON_BACK);
        for (int i = 0; i < 4; i++) {
            step(45, () -> {});
            shot(mc, "186_whale_ride_" + i + "_clean");
        }
        face(mc, CameraType.THIRD_PERSON_FRONT);
        shot(mc, "187_whale_front_clean");
        face(mc, CameraType.FIRST_PERSON);
        step(3, () -> mc.options.keyShift.setDown(true));
        step(6, () -> mc.options.keyShift.setDown(false));
        step(20, () -> System.out.println("DEMO off whale at " + mc.player.position() + " riding " + mc.player.getVehicle()));
        shot(mc, "188_off_whale");
        server(mc, (n, p) -> {
            dream.chests().forEach(pos -> com.iamababymod.diaper.DreamLand.treasure(p, pos));
            System.out.println("DEMO toys " + com.iamababymod.diaper.DreamToy.mask(p));
        });
        step(10, () -> mc.options.hideGui = false);
        step(8, () -> Screenshot.grab(mc.gameDirectory, "189_toast.png", mc.getMainRenderTarget(), m -> {}));
        server(mc, (n, p) -> com.iamababymod.diaper.DreamLand.leave(p, false));
        step(60, () -> {});
        // Полочка с игрушками
        cmd(mc, "tp @s 0.5 -60 1.6 0 35", "setblock 0 -60 4 iamababymod:dollhouse[facing=north,look=lilac]");
        server(mc, (n, p) -> {
            var house = (com.iamababymod.block.DollhouseBlock.Entity) p.level().getBlockEntity(new net.minecraft.core.BlockPos(0, -60, 4));
            for (var toy : com.iamababymod.diaper.DreamToy.values()) {
                if (toy.ordinal() % 4 != 3) {
                    toy.give(p);
                }
            }
            var rooms = com.iamababymod.block.DollhouseBlock.Room.values();
            int[][] at = {{0, 66, 0, 2}, {1, 50, 112, 1}, {2, 115, 112, 2}, {4, 45, 170, 3}, {5, 110, 174, 4}, {6, 70, 0, 1}, {8, 120, 0, 0}, {9, 22, 0, 3}, {13, 90, 0, 4}, {14, 80, 60, 0}};
            for (int[] a : at) {
                System.out.println("DEMO deco " + a[0] + " " + house.decorate(a[0], a[1], a[2], rooms[a[3]], p));
            }
            house.place(0, 30, rooms[1], p);
            house.place(3, 129, rooms[4], p);
            house.place(12, 65, rooms[0], p);
        });
        step(20, () -> {});
        shot(mc, "190_house_clean");
        net.minecraft.core.BlockPos at = new net.minecraft.core.BlockPos(0, -60, 4);
        step(10, () -> mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(at.getCenter(), net.minecraft.core.Direction.NORTH, at, false)));
        step(20, () -> doll(mc).showToys(true));
        shot(mc, "191_shelf_toys");
        step(5, () -> doll(mc).act(com.iamababymod.block.DollhouseBlock.Act.LAMP, 3, 0, 0));
        step(5, () -> doll(mc).act(com.iamababymod.block.DollhouseBlock.Act.LAMP, 1, 0, 0));
        step(10, () -> doll(mc).holdForTest(110, 100, 120));
        shot(mc, "192_toys_dark");
        step(5, () -> mc.setScreen(null));
        cmd(mc, "give @s iamababymod:album", "tp @s 0.5 -60 1.6 180 10");
        server(mc, (n, p) -> {
            for (String flag : new String[] {"dream_whale", "dream_sea", "dream_moon", "dream_toy"}) {
                com.iamababymod.entity.Story.set(p, flag);
            }
            com.iamababymod.diaper.Album.open(p, -1);
        });
        step(20, () -> {});
        for (int i = 0; i < 6; i++) {
            step(1, () -> mc.screen.keyPressed(262, 0, 0));
            step(25, () -> {});
            shot(mc, "193_album_" + i);
        }
        step(20, mc::stop);
    }

    /** Двадцать первая часть, DEMO_PART=21: пелёнки, гусеничка, прыжок, кроватка, коляска, качалка и няня. */
    private static void planSwaddles(Minecraft mc) {
        cmd(mc, "gamerule doDaylightCycle false", "gamemode survival", "clear @s", "kill @e[type=!player]", "time set 6000", "weather clear", "tp @s 0.5 -60 0.5 0 8");
        step(20, () -> {});
        server(mc, (n, p) -> MyMod.SWADDLES.values().forEach(s -> p.getInventory().add(new net.minecraft.world.item.ItemStack(s.get()))));
        fov(mc, 34);
        for (var kind : "nanny".equals(System.getenv("DEMO_FROM")) ? new com.iamababymod.item.SwaddleItem.Kind[] {com.iamababymod.item.SwaddleItem.Kind.KITTY} : com.iamababymod.item.SwaddleItem.Kind.values()) {
            server(mc, (n, p) -> com.iamababymod.diaper.SwaddleLogic.wrap(p, kind));
            step(18, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
            shot(mc, "230_" + kind.key() + "_front_clean");
            step(2, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
            shot(mc, "230_" + kind.key() + "_back_clean");
        }
        fov(mc, 60);
        step(1, () -> mc.options.keyUp.setDown(true));
        for (int i = 0; i < 4; i++) {
            step(6, () -> {});
            shot(mc, "231_crawl_" + i);
        }
        step(1, () -> mc.options.keyJump.setDown(true));
        for (int i = 0; i < 4; i++) {
            step(4, () -> {});
            shot(mc, "231_hop_" + i);
        }
        step(1, () -> {
            mc.options.keyUp.setDown(false);
            mc.options.keyJump.setDown(false);
        });
        server(mc, (n, p) -> DiaperLogic.applyDiaper(p, p, com.iamababymod.diaper.DiaperDesign.withLook(new net.minecraft.world.item.ItemStack(MyMod.DIAPER.get()), -1, com.iamababymod.diaper.DiaperDesign.Pattern.WHALE)));
        step(1, () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        step(4, () -> {});
        shot(mc, "232_inventory");
        server(mc, (n, p) -> DiaperLogic.clickSlot(p));
        step(4, () -> {});
        shot(mc, "232_inventory_empty");
        server(mc, (n, p) -> p.inventoryMenu.setCarried(net.minecraft.world.item.ItemStack.EMPTY));
        step(2, () -> mc.setScreen(null));
        cmd(mc, "tp @s 0.5 -60 0.5 0 20", "summon iamababymod:nanny 2 -60 1");
        step(10, () -> {});
        server(mc, (n, p) -> {
            n.setStyle(com.iamababymod.entity.NannyStyle.CLASSIC);
            com.iamababymod.diaper.SwaddleLogic.unwrap(p, "swaddle_off");
            for (int i = 0; i < 9; i++) {
                p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CAKE));
                n.interact(p, net.minecraft.world.InteractionHand.OFF_HAND);
            }
            p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, net.minecraft.world.item.ItemStack.EMPTY);
            n.closeTalks();
            n.carry().begin(p);
            n.teleportTo(p.getX() + 1.3, p.getY(), p.getZ() - 0.5);
        });
        step(6, () -> {
            mc.setScreen(null);
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
        });
        shot(mc, "233_wrap_nanny");
        step(14, () -> mc.setScreen(null));
        shot(mc, "233_wrapped_clean");
        cmd(mc, "kill @e[type=iamababymod:nanny]", "setblock 4 -60 4 iamababymod:rocker_bunny[facing=north]");
        step(5, () -> {});
        server(mc, (n, p) -> {
            var pos = new net.minecraft.core.BlockPos(4, -60, 4);
            p.serverLevel().getBlockState(pos).useWithoutItem(p.serverLevel(), p, new net.minecraft.world.phys.BlockHitResult(pos.getCenter(), net.minecraft.core.Direction.UP, pos, false));
        });
        step(25, () -> {});
        shot(mc, "234_rocker_clean");
        server(mc, (n, p) -> {
            p.stopRiding();
            var stroller = MyMod.STROLLER.get().create(p.serverLevel());
            stroller.moveTo(-4, -60, 4, 0, 0);
            p.serverLevel().addFreshEntity(stroller);
            p.startRiding(stroller, true);
        });
        step(25, () -> {});
        shot(mc, "234_stroller_clean");
        server(mc, (n, p) -> com.iamababymod.diaper.SwaddleLogic.unwrap(p, "swaddle_off"));
        step(8, () -> {});
        shot(mc, "234_stroller_plain_clean");
        server(mc, (n, p) -> com.iamababymod.diaper.SwaddleLogic.wrap(p, com.iamababymod.item.SwaddleItem.Kind.BUNNY));
        cmd(mc, "time set 18000");
        server(mc, (n, p) -> {
            p.stopRiding();
            p.teleportTo(p.serverLevel(), 8.5, -60, 2.5, 0, 20);
        });
        cmd(mc, "setblock 8 -60 4 minecraft:pink_bed[facing=north,part=foot]", "setblock 8 -60 3 minecraft:pink_bed[facing=north,part=head]");
        step(5, () -> {});
        server(mc, (n, p) -> p.startSleepInBed(new net.minecraft.core.BlockPos(8, -60, 3)));
        step(30, () -> {});
        shot(mc, "235_bed");
        step(20, mc::stop);
    }

    /** Двадцать третья часть, DEMO_PART=23: полоска меняет цвет, глазки закрываются в коляске, в кровати и на ручках. */
    /** Часть 25: домашние вещи, домик няни, телевизор, пульт и своё видео (файлы лежат в run-demo/iamababymod_tv). */
    /** Часть 27: серия по кадрам, сбоку. DEMO_STYLE выбирает няню, DEMO_FOE босса. */
    private static void planBattle(Minecraft mc) {
        String style = System.getenv().getOrDefault("DEMO_STYLE", "classic"), foe = System.getenv().getOrDefault("DEMO_FOE", "minecraft:warden");
        if ("war".equals(System.getenv("DEMO_SHOW"))) { // общий бой: снимок раз в секунду, DEMO_FOE с именем «Сатана»
            cmd(mc, "time set 6000", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule mobGriefing false", "difficulty normal", "kill @e[type=!player]", "gamemode spectator", "tp @s 0.5 -56.5 -11 0 2",
                    "summon iamababymod:nanny 4 -60 -3 {Style:\"" + style + "\"}", "summon iamababymod:nanny 14 -60 12 {Style:\"sunny\"}");
            step(30, () -> {});
            cmd(mc, "summon " + foe + " 0.5 -60 1.5 {NoAI:1b,Rotation:[180f,0f],CustomName:'\"Сатана\"'}");
            step(1, () -> mc.options.hideGui = true);
            for (int i = 0; i < 74; i++) {
                String name = String.format("370_war_%02d.png", i);
                step(20, () -> Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), m -> {}));
            }
            server(mc, (n, p) -> p.serverLevel().getEntitiesOfClass(NannyEntity.class, p.getBoundingBox().inflate(60)).forEach(x -> System.out.println("DEMO left " + x.getStyle() + " " + x.position() + " guest " + x.isGuest())));
            step(20, mc::stop);
            return;
        }
        cmd(mc, "time set 6000", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule mobGriefing false", "difficulty normal", "gamemode survival", "clear @s", "kill @e[type=!player]",
                "effect give @s minecraft:resistance infinite 4 true", "gamemode spectator", "tp @s 0.5 -57 -11 0 -4", "summon iamababymod:nanny 4 -60 -3 {Style:\"" + style + "\"}");
        step(30, () -> {});
        cmd(mc, "summon " + foe + " 0.5 -60 1.5 {NoAI:1b,Rotation:[180f,0f]}");
        step(1, () -> mc.options.hideGui = true);
        server(mc, (n, p) -> p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(30), m -> !(m instanceof NannyEntity)).forEach(m -> {
            m.setTarget(n);
        }));
        for (int i = "seal".equals(System.getenv("DEMO_SHOW")) ? 52 : 0; i < 52; i++) {
            String name = String.format("350_%s_%02d.png", style, i);
            step(System.getenv("DEMO_FAST") != null ? 1 : 2, () -> Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), m -> {}));
        }
        // запечатывание: порог опущен, босс уже наполовину уставший
        cmd(mc, "kill @e[type=!player]", "gamemode spectator", "tp @s 0.5 -55 -21 0 -8", "summon iamababymod:nanny 4 -60 -4 {Style:\"" + style + "\"}");
        step(20, () -> com.iamababymod.entity.OtherMods.sealForTest = 100);
        cmd(mc, "summon " + foe + " 0.5 -60 1.5 {NoAI:1b,Rotation:[180f,0f]}");
        server(mc, (n, p) -> p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(40), m -> !(m instanceof NannyEntity)).forEach(m -> {
            m.setHealth(m.getMaxHealth() / 2);
            System.out.println("DEMO seal " + m.getHealth() + "/" + m.getMaxHealth());
            m.setTarget(n);
        }));
        for (int i = 0; i < 70; i++) {
            String name = String.format("351_seal_%02d.png", i);
            step(3, () -> Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), m -> {}));
        }
        step(1, () -> com.iamababymod.entity.OtherMods.sealForTest = 0);
        cmd(mc, "kill @e[type=!player]", "gamemode survival", "tp @s 0.5 -60 -9 0 6", "summon iamababymod:nanny 0.5 -60 -4.5 {Style:\"" + style + "\"}");
        step(20, () -> mc.options.hideGui = false);
        server(mc, (n, p) -> n.callSiblings(p));
        step(60, () -> {});
        server(mc, (n, p) -> n.closeTalks());
        step(5, () -> mc.setScreen(null));
        step(2, () -> Screenshot.grab(mc.gameDirectory, "352_siblings.png", mc.getMainRenderTarget(), m -> {}));
        step(120, () -> {});
        step(2, () -> Screenshot.grab(mc.gameDirectory, "352_siblings2.png", mc.getMainRenderTarget(), m -> {}));
    }

    /** Часть 29: мирная родня, с которой няня здоровается, а потом та нападает; заодно игрок загорается. DEMO_EXTRA=id,id. */
    /** Язык и голос: язык берётся из run-demo/options.txt. В журнал пишется, какая запись прозвучала на самом деле. */
    private static void planVoice(Minecraft mc) {
        cmd(mc, "time set 6000", "gamerule doMobSpawning false", "gamemode survival", "difficulty normal", "tp @s 0.5 -60 0.5 0 0", "summon iamababymod:nanny 2 -60 2",
                "summon minecraft:husk 0.5 -60 9 {NoAI:1b,Invulnerable:1b,CustomName:'\"Scarlet King\"'}");
        step(1, () -> mc.getSoundManager().addListener((sound, events, range) -> {
            if (sound.getLocation().getNamespace().equals("iamababymod")) System.out.println("DEMO heard " + sound.getLocation() + " file " + sound.getSound().getLocation() + " volume " + sound.getVolume() + " pitch " + sound.getPitch());
        }));
        for (String name : "hush".equals(System.getenv("DEMO_SHOW")) ? new String[] {"hey", "sisters"} : new String[] {"oh", "hey", "ah", "stop", "got", "seek", "found", "smile", "bday", "candles", "forme", "sisters", "together", "squeal"}) {
            server(mc, (n, p) -> n.playSound(net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.get(MyMod.id("nanny_" + name)), 1.4F, 1.05F));
            step(50, () -> {});
        }
        for (int i = 0; i < 40; i++) { // няня попросит не шуметь, как только освободится
            step(20, () -> mc.getSingleplayerServer().execute(() -> {
                if (nanny(mc) != null) nanny(mc).closeTalks();
            }));
        }
        step(1, () -> Screenshot.grab(mc.gameDirectory, "voice_chat.png", mc.getMainRenderTarget(), m -> {}));
        step(20, mc::stop);
    }

    private static void planNaughty(Minecraft mc) {
        cmd(mc, "time set 6000", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamemode survival", "difficulty normal");
        for (String id : System.getenv("DEMO_EXTRA").split(",")) {
            server(mc, (n, p) -> {
                for (var e : com.google.common.collect.Lists.newArrayList(p.serverLevel().getAllEntities())) {
                    if (e != null && e != p) e.discard();
                }
                p.getPersistentData().remove("mymod_special");
                p.getPersistentData().remove("mymod_mods");
                p.getPersistentData().remove("mymod_douse");
                p.setHealth(20);
            });
            cmd(mc, "tp @s 0.5 -60 0.5 0 0", "summon iamababymod:nanny 2 -60 2", "summon " + id + " 0.5 -60 5");
            int[] left = {120};
            Runnable[] wait = new Runnable[1];
            wait[0] = () -> { // ждём, пока няня сама с ней поздоровается
                boolean met = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst().getPersistentData().getCompound("mymod_mods").contains(id);
                if (left[0] % 10 == 0 && nanny(mc) != null) {
                    System.out.println("DEMO wait " + nanny(mc).isFree() + " " + nanny(mc).getAction() + " at " + nanny(mc).blockPosition() + " player " + mc.player.blockPosition());
                }
                if (!met && left[0]-- > 0) {
                    mc.getSingleplayerServer().execute(() -> {
                        if (nanny(mc) != null) nanny(mc).closeTalks();
                    });
                    STEPS.addFirst(new Step(10, wait[0]));
                } else {
                    System.out.println("DEMO met " + id + " " + met);
                }
            };
            step(10, wait[0]);
            step(60, () -> {});
            server(mc, (n, p) -> {
                System.out.println("DEMO attack " + id + " health " + p.getHealth());
                p.setRemainingFireTicks(200);
                p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(30), m -> !(m instanceof NannyEntity)).forEach(m -> {
                    m.setTarget(p);
                    p.hurt(p.damageSources().mobAttack(m), 3);
                });
            });
            step(100, () -> {});
            server(mc, (n, p) -> System.out.println("DEMO after " + id + " health " + p.getHealth() + " fire " + p.isOnFire() + " foes " + p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(30), m -> !(m instanceof NannyEntity) && m.isAlive()).size()));
        }
        step(20, mc::stop);
    }

    /** Часть 28: портреты мобов крупным планом, DEMO_EXTRA=id,id. */
    private static void planPortraits(Minecraft mc) {
        cmd(mc, "time set 6000", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamemode spectator", "kill @e[type=!player]", "tp @s 0.5 -60.3 0.5 0 5");
        step(20, () -> mc.options.hideGui = true);
        fov(mc, 45);
        for (String id : System.getenv("DEMO_EXTRA").split(",")) {
            for (int side = 0; side < 2; side++) {
                cmd(mc, "summon " + id + " 0.5 -60 4 {NoAI:1b,Silent:1b,Rotation:[" + (side == 0 ? 180 : 145) + "f,0f]}");
                step(20, () -> {});
                String name = "380_" + id.replace(':', '_') + "_" + side + ".png";
                step(2, () -> Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), m -> {}));
                step(2, () -> mc.getSingleplayerServer().execute(() -> mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst().serverLevel().getAllEntities().forEach(e -> {
                    if (e != null && !(e instanceof net.minecraft.world.entity.player.Player)) e.discard();
                })));
            }
        }
        step(20, mc::stop);
    }

    /** Настоящие боссы из модов, положенных в run-demo/mods: каждый должен упасть за четыре серии. */
    private static void planMods(Minecraft mc) {
        cmd(mc, "time set 6000", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule mobGriefing false", "difficulty normal", "gamemode survival", "clear @s", "kill @e[type=!player]", "tp @s 0.5 -60 0.5 0 0",
                "summon iamababymod:nanny 2 -60 2 {Style:\"classic\"}");
        if (System.getenv("DEMO_RATE") != null) { // бои считаются в тиках сервера, поэтому ускорение ничего в них не меняет
            cmd(mc, "tick rate " + System.getenv("DEMO_RATE"));
        }
        net.minecraft.world.entity.Mob[] foe = new net.minecraft.world.entity.Mob[1];
        java.util.List<String> all = new java.util.ArrayList<>(com.iamababymod.entity.OtherMods.ids());
        if (System.getenv("DEMO_EXTRA") != null) { // ещё мобы, которых нет в списке боссов: SCP, братики, сестрички
            all = java.util.List.of(System.getenv("DEMO_EXTRA").split(","));
        }
        for (String id : all) {
            var key = net.minecraft.resources.ResourceLocation.parse(id);
            if (!net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.containsKey(key) || System.getenv("DEMO_ONLY") != null && !id.matches(System.getenv("DEMO_ONLY"))) {
                continue;
            }
            server(mc, (n, p) -> {
                var level = p.serverLevel();
                for (var e : com.google.common.collect.Lists.newArrayList(level.getAllEntities())) {
                    if (e != null && e != p) e.discard();
                }
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 100000, 4, false, false));
                p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1024); // проверяем няню, а не живучесть игрока
                p.getPersistentData().remove("mymod_special"); // каждый моб как первый
                p.getPersistentData().remove("mymod_mods");
                p.setHealth(1024);
                p.removeEffect(net.minecraft.world.effect.MobEffects.LEVITATION);
                p.connection.teleport(0.5, -60, 0.5, 0, 0);
                NannyEntity fresh = MyMod.NANNY.get().create(level);
                fresh.setStyle(id.contains("scp") ? com.iamababymod.entity.NannyStyle.KETER : com.iamababymod.entity.NannyStyle.values()[p.getRandom().nextInt(6)]);
                fresh.moveTo(2.5, -60, 2.5);
                level.addFreshEntity(fresh);
                foe[0] = null;
                if (net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(key).create(level) instanceof net.minecraft.world.entity.Mob mob) {
                    mob.moveTo(0.5, -60, 10.5, 180, 0);
                    level.addFreshEntity(mob);
                    mob.setTarget(p);
                    foe[0] = mob;
                }
            });
            step(1, () -> {
                if (foe[0] != null) System.out.println("DEMO boss " + id + " hp " + foe[0].getMaxHealth() + " armor " + foe[0].getArmorValue());
            });
            step(25, () -> {});
            shot(mc, "340_nanny_" + key.getPath());
            if (System.getenv("DEMO_TALK") != null) { // те же слова, что шлёт сам мод
                cmd(mc, "tellraw @s {\"translate\":\"" + System.getenv("DEMO_TALK") + "\"}");
            }
            int[] left = {System.getenv("DEMO_LEFT") != null ? Integer.parseInt(System.getenv("DEMO_LEFT")) : 75};
            Runnable[] check = new Runnable[1];
            check[0] = () -> {
                if (foe[0] != null && foe[0].isAlive() && left[0]-- > 0) {
                    mc.getSingleplayerServer().execute(() -> {
                        mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst().setHealth(1024);
                        if (nanny(mc) != null) nanny(mc).closeTalks(); // окно знакомства мешает ей заметить мирную родню
                        if (foe[0].getTarget() == null) foe[0].setTarget(mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst());
                    });
                    if (left[0] % 10 == 0) System.out.println("DEMO taken " + mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst().getStats().getValue(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.DAMAGE_TAKEN)) + " still " + id + " health " + foe[0].getHealth() + " hits " + com.iamababymod.entity.OtherMods.struck(foe[0]) + " at " + foe[0].blockPosition() + " target " + (foe[0].getTarget() != null) + " nanny " + (nanny(mc) == null ? null : nanny(mc).blockPosition() + " " + nanny(mc).getAction()));
                    STEPS.addFirst(new Step(10, check[0]));
                    return;
                }
                System.out.println("DEMO result " + id + (foe[0] == null ? " none" : foe[0].isAlive() ? " ALIVE " + foe[0].getHealth() + " target " + foe[0].getTarget() + " at " + foe[0].position() + " invulnerable " + foe[0].isInvulnerable() + " named " + foe[0].hasCustomName() + " nanny " + (nanny(mc) == null ? "none" : nanny(mc).position() + " " + nanny(mc).getAction()) + " owned " + (foe[0] instanceof net.minecraft.world.entity.OwnableEntity) + " box " + foe[0].getBoundingBox() : " down") + ", hits " + (foe[0] == null ? 0 : com.iamababymod.entity.OtherMods.struck(foe[0])));
            };
            step(1, check[0]);
        }
        cmd(mc, "kill @e[type=!player]", "tp @s 0.5 -60 0.5 0 12", "summon iamababymod:nanny 2 -60 4 {Style:\"classic\"}", "setblock 0 -60 5 create:water_wheel", "setblock 3 -60 5 handcrafted:oak_chair", "setblock -2 -60 5 farmersdelight:stove");
        step(260, () -> {});
        shot(mc, "340_nanny_neighbours");
    }

    private static void planTv(Minecraft mc) {
        cmd(mc, "time set 6000", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamemode creative", "clear @s", "kill @e[type=!player]", "fill -12 -60 -12 24 -50 24 air",
                "setblock -4 -60 4 iamababymod:stove[facing=north]", "setblock -2 -60 4 iamababymod:sink[facing=north]", "setblock 0 -60 4 iamababymod:washer[facing=north]", "setblock 2 -60 4 iamababymod:ironing_board[facing=north]",
                "setblock 4 -60 4 iamababymod:floor_lamp[facing=north]", "setblock 6 -60 4 iamababymod:cabinet[facing=north]", "tp @s 1 -60 0 0 12");
        step(20, () -> {});
        shot(mc, "330_home_clean");
        cmd(mc, "setblock -4 -60 4 iamababymod:stove[facing=north,lit=true]", "setblock -2 -60 4 iamababymod:sink[facing=north,lit=true]", "setblock 0 -60 4 iamababymod:washer[facing=north,lit=true]", "setblock 2 -60 4 iamababymod:ironing_board[facing=north,lit=true]",
                "setblock 4 -60 4 iamababymod:floor_lamp[facing=north,lit=true]");
        step(20, () -> {});
        shot(mc, "330_home_on_clean");
        server(mc, (n, p) -> com.iamababymod.block.TvBlock.hang(p.serverLevel(), new BlockPos(1, -59, 8), net.minecraft.core.Direction.NORTH));
        cmd(mc, "fill -4 -60 4 6 -60 4 air", "setblock 0 -60 8 iamababymod:cabinet[facing=north]", "setblock 1 -60 8 iamababymod:cabinet[facing=north]", "setblock 2 -60 8 iamababymod:cabinet[facing=north]", "tp @s 1.5 -60 4.5 0 0");
        step(20, () -> {});
        shot(mc, "330_tv_off_clean");
        step(5, () -> com.iamababymod.client.TvClient.start(new BlockPos(1, -59, 8), false));
        step(500, () -> {});
        step(1, () -> System.out.println("DEMO sound: " + com.iamababymod.client.TvClient.show(new BlockPos(1, -59, 8)).soundForTest()));
        shot(mc, "330_tv_on_clean");
        step(10, () -> mc.setScreen(new com.iamababymod.client.TvScreen(new BlockPos(1, -59, 8))));
        step(80, () -> {});
        shot(mc, "330_remote");
        for (String name : new String[] {"wing_it", "file:my 480p.mp4", "file:broken.mp4"}) {
            step(5, () -> mc.setScreen(null));
            step(5, () -> net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.iamababymod.block.TvBlock.Control(new BlockPos(1, -59, 8), 0, name, 0)));
            step(5, () -> net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.iamababymod.block.TvBlock.Control(new BlockPos(1, -59, 8), 4, "", 1300)));
            step(name.contains("broken") ? 15 : 160, () -> {});
            shot(mc, "330_play_" + name.replaceAll("[^a-z0-9]", "") + "_clean");
        }
        step(130, () -> System.out.println("DEMO after broken: " + com.iamababymod.block.TvBlock.at(mc.level, new BlockPos(1, -59, 8)).video));
        step(5, () -> System.out.println("DEMO info: " + com.iamababymod.client.TvLibrary.INFO));
        cmd(mc, "fill -12 -60 -12 24 -50 24 air", "place template iamababymod:village/nanny_house_plains 0 -61 0", "gamemode spectator", "tp @s 6.4 -58.6 2.6 25 8");
        step(60, () -> server0(mc));
        step(200, () -> {});
        shot(mc, "330_house_tv_clean");
        cmd(mc, "tp @s 2.6 -57.9 4.6 -90 25");
        step(20, () -> {});
        shot(mc, "330_house_kitchen_clean");
        cmd(mc, "tp @s 6.6 -57.9 5.9 125 25");
        step(20, () -> {});
        shot(mc, "330_house_crib_clean");
        for (int[] at : new int[][] {{7, 3}, {7, 4}, {7, 5}, {6, 5}}) {
            step(5, () -> mc.getSingleplayerServer().execute(() -> mc.getSingleplayerServer().overworld().getEntitiesOfClass(NannyEntity.class, new net.minecraft.world.phys.AABB(-2, -62, -2, 12, -50, 12)).forEach(n -> n.routine().busy(new BlockPos(at[0], -60, at[1])))));
            cmd(mc, "tp @s 3.4 -58.4 3.4 -75 22");
            step(75, () -> {});
            shot(mc, "330_chore_nanny_" + at[0] + at[1]);
            step(80, () -> {});
        }
    }

    private static void server0(Minecraft mc) {
        net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.iamababymod.block.TvBlock.Control(new BlockPos(4, -59, 6), 0, "gran_dillama", 0));
        net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.iamababymod.block.TvBlock.Control(new BlockPos(4, -59, 6), 4, "", 1200));
    }

    private static void planNotebook(Minecraft mc) {
        cmd(mc, "time set 6000", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamemode survival", "clear @s", "kill @e[type=!player]", "tp @s 0.5 -60 0.5 0 10",
                "give @s iamababymod:diary", "give @s iamababymod:crayons", "give @s iamababymod:stickers", "summon iamababymod:nanny 0.5 -60 2.5 {Style:\"classic\"}");
        server(mc, (n, p) -> {
            int i = 0;
            for (var deed : com.iamababymod.diaper.Diary.Deed.values()) {
                if (i++ % 3 != 0 || deed.chapter == com.iamababymod.diaper.Diary.Chapter.NURSERY) {
                    com.iamababymod.entity.Story.set(p, deed.flag());
                }
            }
            com.iamababymod.diaper.Diary.open(p);
        });
        step(20, () -> {});
        shot(mc, "320_mood_clean0");
        step(2, () -> ((com.iamababymod.client.DiaryScreen) mc.screen).showForTest(1, "", 1));
        shot(mc, "320_games");
        step(2, () -> ((com.iamababymod.client.DiaryScreen) mc.screen).showForTest(3, "crayon", 4, new int[] {20, 70, 30, 50, 40, 70, 20, 70}, new int[] {90, 80, 110, 60, 130, 80}));
        shot(mc, "320_draw");
        step(2, () -> ((com.iamababymod.client.DiaryScreen) mc.screen).showForTest(6, "pencil", 9, new int[] {20, 30, 60, 30, 60, 70, 20, 70, 20, 30, 40, 12, 60, 30}, new int[] {100, 20, 100, 60}));
        shot(mc, "320_mine");
        step(2, () -> ((com.iamababymod.client.DiaryScreen) mc.screen).showForTest(6, "stick", 1));
        step(2, () -> {
            var screen = (com.iamababymod.client.DiaryScreen) mc.screen;
            int left = screen.width / 2 - 150, top = (screen.height - 186) / 2 - 4;
            int[][] at = {{0, 40, 60}, {3, 110, 120}, {5, 200, 40}, {6, 240, 120}, {10, 200, 150}, {13, 60, 150}, {23, 270, 60}};
            for (int[] a : at) {
                screen.mouseClicked(left + 311 + a[0] % 3 * 18 + 9, top + a[0] / 3 * 23 + 9, 0);
                screen.mouseClicked(left + a[1], top + a[2], 0);
            }
        });
        shot(mc, "320_stick");
        step(5, () -> mc.setScreen(null));
        server(mc, (n, p) -> com.iamababymod.diaper.Diary.open(p));
        step(10, () -> ((com.iamababymod.client.DiaryScreen) mc.screen).showForTest(6, "", 1));
        shot(mc, "320_saved");
        step(5, () -> mc.setScreen(null));
        server(mc, (n, p) -> n.playForTest(p, "diary_new"));
        step(15, () -> {});
        shot(mc, "320_nanny_ask");
        server(mc, (n, p) -> {
            com.iamababymod.diaper.Notebook.takeDiary(p);
            n.playForTest(p, "diary_oops");
        });
        step(40, () -> {});
        shot(mc, "320_nanny_lost");
        step(5, () -> mc.setScreen(null));
    }

    private static void planEyes(Minecraft mc) {
        cmd(mc, "time set 6000", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamemode survival", "clear @s", "kill @e[type=!player]", "tp @s 0.5 -60 0.5 0 10");
        face(mc, CameraType.THIRD_PERSON_FRONT);
        fov(mc, 45);
        server(mc, (n, p) -> {
            var d = DiaperLogic.data(p);
            d.worn = true;
            d.used = false;
            d.fill = 0;
            d.color = -1;
            d.pacifier = true;
            d.ticksUntilUse = 100000;
            DiaperLogic.sync(p);
        });
        step(20, () -> {});
        for (int i = 0; i <= 4; i++) {
            int fill = i;
            server(mc, (n, p) -> {
                var d = DiaperLogic.data(p);
                d.used = fill > 0;
                d.fill = fill;
                d.ticksUntilUse = 100000;
                DiaperLogic.sync(p);
            });
            step(1, () -> mc.player.setXRot(-18));
            if (i > 0) {
                step(5, () -> {});
                shot(mc, "300_wet_" + i + "a_clean");
                step(5, () -> {});
            }
            shot(mc, "300_wet_" + i + "b_clean");
        }
        face(mc, CameraType.FIRST_PERSON);
        fov(mc, 70);
        cmd(mc, "summon iamababymod:stroller 0.5 -60 0.5 {Kind:0,Rotation:[180f,0f]}", "summon iamababymod:nanny 0.5 -60 3.5 {Style:\"classic\"}");
        server(mc, (n, p) -> {
            com.iamababymod.diaper.DreamLand.promise(p, true);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(com.iamababymod.MyMod.TEDDY_ITEM.get()));
            for (int i = 0; i < 9; i++) {
                p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CAKE));
                n.interact(p, net.minecraft.world.InteractionHand.OFF_HAND);
            }
            p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, net.minecraft.world.item.ItemStack.EMPTY);
            n.closeTalks();
            p.startRiding(stroller(p));
        });
        step(20, () -> {});
        server(mc, (n, p) -> n.closeTalks());
        step(5, () -> mc.setScreen(null));
        server(mc, (n, p) -> {
            try {
                var set = com.iamababymod.entity.StrollerEntity.class.getDeclaredMethod("setState", com.iamababymod.entity.StrollerEntity.State.class);
                set.setAccessible(true);
                set.invoke(stroller(p), com.iamababymod.entity.StrollerEntity.State.LULLABY);
            } catch (ReflectiveOperationException e) {
                throw new RuntimeException(e);
            }
            stroller(p).finishGame(p, com.iamababymod.entity.StrollerEntity.Result.SLEPT);
        });
        blinks(mc, "301_stroller");
        step(1, () -> net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.iamababymod.diaper.DreamLand.Wake()));
        step(45, () -> {});
        shot(mc, "302_home_a");
        step(14, () -> {});
        shot(mc, "302_home_b");
        step(40, () -> {});
        shot(mc, "302_home_c");
        server(mc, (n, p) -> System.out.println("DEMO home " + p.getVehicle() + " " + p.level().dimension().location()));
        cmd(mc, "ride @s dismount", "kill @e[type=iamababymod:stroller]", "time set 14000", "tp @s 0.5 -60 0.5", "setblock 2 -60 3 minecraft:white_bed[facing=north,part=foot]", "setblock 2 -60 2 minecraft:white_bed[facing=north,part=head]");
        for (int kind = 0; kind < 2; kind++) {
            boolean land = kind == 0;
            server(mc, (n, p) -> {
                n.closeTalks();
                n.teleportTo(3.5, -60, 1.5);
                com.iamababymod.Config.DREAMLAND.set(land);
                com.iamababymod.diaper.DreamLand.promise(p, land);
                var d = DiaperLogic.data(p);
                d.pacifier = true;
                d.fill = 0;
                d.used = false;
                p.level().setBlockAndUpdate(new net.minecraft.core.BlockPos(0, -60, 2), MyMod.TEDDY.get().defaultBlockState());
                System.out.println("DEMO bed " + p.startSleepInBed(new net.minecraft.core.BlockPos(2, -60, 2)));
            });
            step(55, () -> {});
            server(mc, (n, p) -> {
                System.out.println("DEMO missing " + com.iamababymod.diaper.DreamLand.missing(p, DiaperLogic.data(p).teddyNear, DiaperLogic.data(p).lullaby));
                DiaperLogic.data(p).calm = 100;
            });
            if (!land) {
                step(1, () -> mc.getSingleplayerServer().execute(() -> dream(mc, 1, 0)));
            }
            blinks(mc, land ? "303_bed" : "304_cartoon");
            if (land) {
                step(1, () -> net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.iamababymod.diaper.DreamLand.Wake()));
                step(70, () -> {});
                shot(mc, "305_back_bed");
                server(mc, (n, p) -> System.out.println("DEMO bed home sleeping " + p.isSleeping() + " asleep " + DiaperLogic.data(p).asleep));
                server(mc, (n, p) -> p.stopSleepInBed(true, true));
                cmd(mc, "time set 14000", "tp @s 0.5 -60 0.5");
                step(40, () -> {});
            }
        }
        server(mc, (n, p) -> {
            p.stopSleepInBed(true, true);
            com.iamababymod.Config.DREAMLAND.set(true);
        });
        cmd(mc, "time set 6000", "tp @s 0.5 -60 0.5", "give @s iamababymod:swaddle_bunny");
        step(60, () -> mc.setScreen(null));
        server(mc, (n, p) -> {
            n.closeTalks();
            n.teleportTo(p.getX() + 0.3, p.getY(), p.getZ() + 1.4);
            n.carry().begin(p);
        });
        until(mc, "carried", 200, n -> n.carry().baby() != null);
        step(20, () -> {});
        server(mc, (n, p) -> {
            n.closeTalks();
            com.iamababymod.diaper.DreamLand.promise(p, true);
            n.carry().rockNow();
        });
        step(5, () -> mc.setScreen(null));
        server(mc, (n, p) -> n.carry().hurry());
        blinks(mc, "306_arms");
        step(1, () -> net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.iamababymod.diaper.DreamLand.Wake()));
        until(mc, "back in arms", 200, n -> n.carry().baby() != null);
        step(50, () -> {});
        shot(mc, "307_arms_home");
        step(10, mc::stop);
    }

    private static void blinks(Minecraft mc, String name) {
        for (int i = 0; i < 7; i++) {
            shot(mc, name + "_" + i);
            step(8, () -> {});
        }
        step(12, () -> {});
        for (int i = 7; i < 11; i++) {
            shot(mc, name + "_" + (char) ('a' + i - 7));
            step(8, () -> {});
        }
        step(30, () -> {});
    }

    /** Двадцать вторая часть, DEMO_PART=22: бантик, на ручках у няни, дела одной рукой, баю-бай и коляска лёжа. */
    private static void planArms(Minecraft mc) {
        cmd(mc, "time set 6000", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamemode survival", "clear @s", "kill @e[type=!player]", "tp @s 0.5 -60 0.5 0 10",
                "give @s iamababymod:swaddle_bunny", "setblock 5 -60 5 minecraft:crafting_table", "summon iamababymod:nanny 2 -60 2 {Style:\"classic\"}");
        step(20, () -> {});
        server(mc, (n, p) -> {
            for (int i = 0; i < 9; i++) {
                p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CAKE));
                n.interact(p, net.minecraft.world.InteractionHand.OFF_HAND);
            }
            p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, net.minecraft.world.item.ItemStack.EMPTY);
            n.closeTalks();
            n.teleportTo(p.getX() + 0.3, p.getY(), p.getZ() + 1.4);
            n.carry().begin(p);
        });
        step(12, () -> mc.setScreen(null));
        shot(mc, "240_tie_nanny");
        until(mc, "carried", 200, n -> n.carry().baby() != null);
        step(8, () -> {});
        shot(mc, "241_ask_nanny");
        step(2, () -> mc.setScreen(null));
        server(mc, (n, p) -> {
            n.closeTalks();
            n.carry().answer(true);
        });
        step(14, () -> {});
        shot(mc, "242_view_nanny");
        face(mc, CameraType.THIRD_PERSON_BACK);
        fov(mc, 32);
        for (int i = 0; i < 4; i++) {
            int turn = i;
            step(1, () -> {
                mc.player.setYRot(((com.iamababymod.entity.NannyEntity) mc.player.getVehicle()).yBodyRot + 180 + turn * 60);
                mc.player.setXRot(12);
            });
            step(3, () -> {});
            shot(mc, "243_arms_" + i + "_clean");
        }
        server(mc, (n, p) -> n.carry().chore("RATTLE"));
        step(12, () -> {});
        step(1, () -> {
            mc.player.setYRot(((com.iamababymod.entity.NannyEntity) mc.player.getVehicle()).yBodyRot + 205);
            mc.player.setXRot(8);
        });
        step(2, () -> {});
        shot(mc, "244_rattle_clean");
        server(mc, (n, p) -> n.carry().chore("WORK"));
        until(mc, "work", 200, n -> n.getAction() == com.iamababymod.entity.NannyEntity.Action.WORK);
        step(8, () -> {});
        step(1, () -> {
            mc.player.setYRot(((com.iamababymod.entity.NannyEntity) mc.player.getVehicle()).yBodyRot + 205);
            mc.player.setXRot(8);
        });
        step(2, () -> {});
        shot(mc, "245_work_clean");
        server(mc, (n, p) -> n.carry().chore("ADJUST"));
        step(10, () -> {});
        step(1, () -> {
            mc.player.setYRot(((com.iamababymod.entity.NannyEntity) mc.player.getVehicle()).yBodyRot + 205);
            mc.player.setXRot(8);
        });
        step(2, () -> {});
        shot(mc, "246_adjust_clean");
        server(mc, (n, p) -> n.carry().rockNow());
        step(30, () -> {});
        step(1, () -> {
            mc.player.setYRot(((com.iamababymod.entity.NannyEntity) mc.player.getVehicle()).yBodyRot + 205);
            mc.player.setXRot(8);
        });
        step(2, () -> {});
        shot(mc, "247_rock_a_clean");
        face(mc, CameraType.FIRST_PERSON);
        fov(mc, 70);
        step(1, () -> {
            mc.player.setYRot(((com.iamababymod.entity.NannyEntity) mc.player.getVehicle()).yBodyRot + 145);
            mc.player.setXRot(-48);
        });
        step(15, () -> {});
        shot(mc, "248_rock_b_nanny");
        server(mc, (n, p) -> n.carry().answer(true));
        cmd(mc, "summon minecraft:zombie ~6 ~ ~6 {IsBaby:0b,ArmorItems:[{},{},{},{id:\"minecraft:iron_helmet\",count:1}]}");
        step(25, () -> {});
        shot(mc, "249_fight_nanny");
        step(90, () -> {});
        shot(mc, "250_after_nanny");
        cmd(mc, "setblock ~4 -60 ~-2 iamababymod:rocker_bunny[facing=north]");
        server(mc, (n, p) -> {
            com.iamababymod.diaper.DreamLand.promise(p, true);
            n.carry().rockNow();
        });
        step(10, () -> {});
        server(mc, (n, p) -> {
            System.out.println("DEMO missing " + com.iamababymod.diaper.DreamLand.missing(p, false, true) + " worn " + DiaperLogic.data(p).worn);
            n.carry().hurry();
        });
        step(100, () -> {});
        shot(mc, "254_dream");
        step(1, () -> net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.iamababymod.diaper.DreamLand.Wake()));
        until(mc, "back in arms", 200, n -> n.carry().baby() != null);
        step(20, () -> {});
        shot(mc, "255_back_nanny");
        server(mc, (n, p) -> {
            com.iamababymod.Config.DREAMLAND.set(false);
            n.carry().rockNow();
        });
        step(5, () -> {});
        server(mc, (n, p) -> n.carry().hurry());
        step(70, () -> {});
        shot(mc, "256_hush");
        face(mc, CameraType.THIRD_PERSON_FRONT);
        step(4, () -> {});
        shot(mc, "257_hush_side");
        server(mc, (n, p) -> {
            com.iamababymod.Config.DREAMLAND.set(true);
            var rocker = net.minecraft.core.BlockPos.betweenClosedStream(n.blockPosition().offset(-40, -1, -40), n.blockPosition().offset(40, 1, 40))
                    .filter(b -> p.level().getBlockState(b).getBlock() instanceof com.iamababymod.block.RockerBlock).map(net.minecraft.core.BlockPos::immutable).toList();
            System.out.println("DEMO nanny at " + n.blockPosition() + " rockers " + rocker + " seats "
                    + p.level().getEntitiesOfClass(com.iamababymod.entity.SeatEntity.class, n.getBoundingBox().inflate(40)).size());
            n.carry().hurry();
        });
        until(mc, "laid", 620, n -> !n.carry().active());
        step(10, () -> {});
        shot(mc, "258_laid_nanny");
        server(mc, (n, p) -> {
            System.out.println("DEMO laid " + p.getVehicle() + " pacifier " + DiaperLogic.data(p).pacifier + " " + n.carry().state());
            p.stopRiding();
            n.carry().take(p);
        });
        face(mc, CameraType.FIRST_PERSON);
        step(5, () -> {});
        server(mc, (n, p) -> com.iamababymod.diaper.SwaddleLogic.wriggle(p));
        server(mc, (n, p) -> com.iamababymod.diaper.SwaddleLogic.wriggle(p));
        server(mc, (n, p) -> com.iamababymod.diaper.SwaddleLogic.wriggle(p));
        step(2, () -> {});
        shot(mc, "251_wriggle");
        server(mc, (n, p) -> {
            n.carry().stop();
            var stroller = MyMod.STROLLER.get().create(p.serverLevel());
            stroller.moveTo(p.getX() + 2, -60, p.getZ() + 4, 200, 0);
            stroller.setHood(false);
            p.serverLevel().addFreshEntity(stroller);
            n.discard();
            p.startRiding(stroller, true);
        });
        step(25, () -> {});
        shot(mc, "252_stroller_view");
        face(mc, CameraType.THIRD_PERSON_FRONT);
        for (int i = 0; i < 3; i++) {
            int turn = i;
            step(1, () -> {
                mc.player.setYRot(((com.iamababymod.entity.StrollerEntity) mc.player.getVehicle()).face() + turn * 60 - 60);
                mc.player.setXRot(-25);
            });
            step(3, () -> {});
            shot(mc, "253_stroller_" + i + "_clean");
        }
        step(10, mc::stop);
    }

    /** Двадцатая часть, DEMO_PART=20: свой рисунок, редкие подгузники, намокание, коврик и рожицы. */
    private static void planDiapers(Minecraft mc) {
        cmd(mc, "gamerule doDaylightCycle false", "gamemode survival", "clear @s", "kill @e[type=!player]", "time set 6000", "weather clear", "tp @s 0.5 -60 0.5 0 8");
        step(20, () -> {});
        String[] arts = {com.iamababymod.diaper.Drawing.HOUSE, "cloud", "rainbow"};
        fov(mc, 34);
        for (int i = 0; i < 6; i++) {
            String art = arts[i / 2];
            int fill = i % 2 * 4;
            wear(mc, art, fill);
            step(70, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
            shot(mc, "220_back_" + i);
            step(2, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
            shot(mc, "220_front_" + i);
        }
        step(2, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
        step(1, () -> mc.options.keyUp.setDown(true));
        for (int i = 0; i < 3; i++) {
            step(7, () -> {});
            shot(mc, "221_waddle_" + i);
        }
        step(1, () -> mc.options.keyUp.setDown(false));
        fov(mc, 70);
        step(2, () -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
        cmd(mc, "summon iamababymod:nanny 2 -60 5", "tp @s 0.5 -60 0.5 0 40", "setblock 0 -60 2 iamababymod:changing_mat[facing=south]");
        step(10, () -> {});
        server(mc, (n, p) -> {
            n.setStyle(com.iamababymod.entity.NannyStyle.CLASSIC);
            for (int i = 0; i < 9; i++) {
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CAKE));
                n.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
            }
            p.getInventory().clearContent();
            for (String art : arts) {
                p.getInventory().add(com.iamababymod.diaper.DiaperArt.put(new net.minecraft.world.item.ItemStack(MyMod.DIAPER.get()), art));
                p.getInventory().add(com.iamababymod.diaper.DiaperArt.put(new net.minecraft.world.item.ItemStack(MyMod.USED_DIAPER.get()), art));
            }
            n.closeTalks();
        });
        step(5, () -> mc.setScreen(null));
        shot(mc, "222_items");
        step(1, () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        step(4, () -> {});
        shot(mc, "222_inventory");
        step(2, () -> mc.setScreen(new com.iamababymod.client.DrawScreen(null, true)));
        step(4, () -> ((com.iamababymod.client.DrawScreen) mc.screen).paintForTest(com.iamababymod.diaper.Drawing.HOUSE));
        shot(mc, "222_draw");
        step(2, () -> mc.setScreen(null));
        server(mc, (n, p) -> {
            n.closeTalks();
            com.iamababymod.diaper.MatLogic.start(p, new net.minecraft.core.BlockPos(0, -60, 2), 0);
        });
        for (int i = 0; i < 12; i++) {
            step(12, () -> mc.setScreen(null));
            shot(mc, "223_mat_" + (char) ('a' + i) + "_nanny");
        }
        step(40, () -> mc.setScreen(null));
        shot(mc, "223_mat_z_nanny");
        step(2, () -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
        String[] faces = {"TONGUE", "CHEEKS", "KISS", "CROSSED"};
        for (String face : faces) {
            server(mc, (n, p) -> {
                n.closeTalks();
                n.feel(com.iamababymod.entity.NannyEntity.Mood.valueOf(face), 40);
                net.minecraft.world.phys.Vec3 at = n.position().add(net.minecraft.world.phys.Vec3.directionFromRotation(0, n.yBodyRot).scale(1.4));
                p.teleportTo(p.serverLevel(), at.x, at.y, at.z, n.yBodyRot + 180, 0);
            });
            step(4, () -> mc.setScreen(null));
            shot(mc, "224_face_" + face + "_clean");
        }
        step(20, mc::stop);
    }

    private static void wear(Minecraft mc, String art, int fill) {
        server(mc, (n, p) -> {
            var d = com.iamababymod.diaper.DiaperLogic.data(p);
            d.worn = true;
            d.art = art;
            d.fill = fill;
            d.used = fill > 0;
            d.ticksUntilUse = 100000;
            com.iamababymod.diaper.DiaperLogic.sync(p);
        });
    }

    /** Девятнадцатая часть, DEMO_PART=19: настроение и дневник дел. */
    private static void planDiary(Minecraft mc) {
        cmd(mc, "gamerule doDaylightCycle false", "gamemode survival", "clear @s", "kill @e[type=!player]", "time set 30000", "weather clear", "fill -12 -60 -12 12 -56 12 air",
                "tp @s 0.5 -60 0.5 -45 12", "summon iamababymod:nanny 2 -60 3");
        step(10, () -> {});
        server(mc, (n, p) -> {
            n.setStyle(com.iamababymod.entity.NannyStyle.CLASSIC);
            for (int i = 0; i < 9; i++) {
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CAKE));
                n.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
            }
            p.getInventory().clearContent();
            n.closeTalks();
        });
        step(5, () -> mc.setScreen(null));
        for (int i = 0; i < com.iamababymod.diaper.Mood.values().length; i++) {
            int now = i;
            server(mc, (n, p) -> {
                n.closeTalks();
                var mood = com.iamababymod.diaper.Mood.values()[now];
                p.getFoodData().setFoodLevel(mood == com.iamababymod.diaper.Mood.HUNGRY ? 4 : 20);
                com.iamababymod.diaper.Mood.setFun(p, mood == com.iamababymod.diaper.Mood.PLAYED ? 95 : mood == com.iamababymod.diaper.Mood.BORED ? 3 : 40);
                p.getStats().setValue(p, net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.TIME_SINCE_REST),
                        mood == com.iamababymod.diaper.Mood.RESTED ? 0 : mood == com.iamababymod.diaper.Mood.SLEEPY ? 40000 : 9000);
                p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, n.getEyePosition());
                com.iamababymod.entity.NannyEntity.notice(p, mood);
            });
            step(26, () -> mc.setScreen(null));
            shot(mc, "210_mood_" + i);
            if (com.iamababymod.diaper.Mood.values()[i] == com.iamababymod.diaper.Mood.BORED) {
                step(60, () -> mc.setScreen(null));
                shot(mc, "210_bored_nanny");
            }
        }
        server(mc, (n, p) -> {
            n.closeTalks();
            for (String deed : new String[] {"hide", "pillow", "drawing", "dollhouse", "swing", "slide", "kite", "puddle", "snowman", "breakfast", "read", "sung", "dreamland", "dream_whale"}) {
                com.iamababymod.entity.Story.set(p, deed);
            }
            com.iamababymod.entity.Story.pretend(p, "pillow", 1);
            com.iamababymod.entity.Story.pretend(p, "kite", 5);
            com.iamababymod.diaper.Diary.Deed.in(com.iamababymod.diaper.Diary.Chapter.NURSERY).forEach(d -> com.iamababymod.entity.Story.set(p, d.flag()));
            p.getFoodData().setFoodLevel(20);
        });
        step(80, () -> mc.setScreen(null));
        server(mc, (n, p) -> {
            n.closeTalks();
            com.iamababymod.diaper.Diary.open(p);
        });
        step(15, () -> {});
        for (int i = 0; i < 6; i++) {
            shot(mc, "211_diary_" + i + "_nanny");
            step(4, () -> {
                if (mc.screen != null) {
                    mc.screen.keyPressed(262, 0, 0);
                }
            });
        }
        step(20, mc::stop);
    }

    /** Восемнадцатая часть, DEMO_PART=18: распорядок няни, привычки сестёр и память о вчерашнем. */
    private static void planRoutine(Minecraft mc) {
        cmd(mc, "gamerule doDaylightCycle false", "gamemode survival", "clear @s", "kill @e[type=!player]", "time set 25000", "weather clear",
                "fill -12 -60 -12 12 -56 12 air", "setblock 4 -60 4 minecraft:furnace[facing=west]", "setblock 5 -60 4 minecraft:crafting_table", "setblock -3 -60 6 minecraft:poppy", "setblock -4 -60 6 minecraft:cornflower",
                "tp @s 0.5 -60 0.5 -45 12", "summon iamababymod:nanny 1 -60 4");
        step(10, () -> {});
        server(mc, (n, p) -> {
            n.setStyle(com.iamababymod.entity.NannyStyle.SUNNY);
            for (int i = 0; i < 9; i++) {
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CAKE));
                n.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
            }
            p.getInventory().clearContent();
            n.closeTalks();
            n.routine().soon();
        });
        step(5, () -> mc.setScreen(null));
        for (int i = 0; i < 24; i++) {
            server(mc, (n, p) -> {
                System.out.println("DEMO morning " + n.routine().state() + " " + n.position() + " hand " + n.getMainHandItem() + " days " + com.iamababymod.entity.Story.daysAgo(p, "breakfast"));
                n.closeTalks();
                p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, n.getEyePosition());
            });
            step(3, () -> mc.setScreen(null));
            shot(mc, "200_morning_" + i + "_nanny");
            step(25, () -> {});
        }
        cmd(mc, "time set 29000", "summon iamababymod:nanny 3 -60 8 {Tags:[\"second\"]}");
        for (int i = 0; i < 14; i++) {
            server(mc, (n, p) -> {
                n.closeTalks();
                n.routine().soon();
                System.out.println("DEMO day " + n.routine().state() + " " + n.position() + " walk " + com.iamababymod.entity.Story.has(p, "walk"));
                p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, n.getEyePosition());
            });
            step(3, () -> mc.setScreen(null));
            shot(mc, "201_day_" + i + "_nanny");
            step(25, () -> {});
        }
        cmd(mc, "kill @e[tag=second]", "effect give @s minecraft:regeneration 5 5", "time set 35400");
        for (int i = 0; i < 10; i++) {
            server(mc, (n, p) -> {
                System.out.println("DEMO dusk " + n.getStyle() + " " + n.routine().state() + " free " + n.isFree() + " dist " + n.distanceTo(p) + " days " + com.iamababymod.entity.Story.daysAgo(p, "dusk"));
                n.closeTalks();
                n.routine().soon();
                p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, n.getEyePosition());
            });
            step(25, () -> mc.setScreen(null));
            shot(mc, "202_dusk_" + i + "_nanny");
        }
        // Назавтра
        cmd(mc, "time set 53000");
        server(mc, (n, p) -> {
            com.iamababymod.entity.Story.pretend(p, "snowman", 1);
            com.iamababymod.entity.Story.pretend(p, "dream_whale", 1);
            n.moveTo(p.getX() + 1.5, p.getY(), p.getZ() + 1.5);
            n.closeTalks();
            n.playForTest(p, "y_snowman");
        });
        step(40, () -> {});
        shot(mc, "203_yesterday_nanny");
        step(3, () -> mc.setScreen(null));
        // Рыжая подглядывает
        server(mc, (n, p) -> {
            n.closeTalks();
            n.setStyle(com.iamababymod.entity.NannyStyle.GINGER);
            n.moveTo(p.getX() + 2, p.getY(), p.getZ() + 2);
            n.hide().begin(p);
            n.hide().skipForTest(296);
            p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, n.getEyePosition());
        });
        step(3, () -> mc.setScreen(null));
        shot(mc, "204_count_nanny");
        step(24, () -> {});
        shot(mc, "205_peek_nanny");
        cmd(mc, "give @s iamababymod:pancakes 3");
        step(10, () -> {});
        shot(mc, "206_pancakes_nanny");
        step(20, mc::stop);
    }

    /** Шестнадцатая часть, DEMO_PART=16: кукольный домик и новый путь в Страну снов. */
    private static void planDolls(Minecraft mc) {
        cmd(mc, "time set 5000", "gamerule doDaylightCycle false", "gamerule doWeatherCycle false", "gamemode survival", "clear @s", "kill @e[type=!player]", "fill -8 -61 -4 8 -61 9 oak_planks", "fill -8 -60 6 8 -56 6 pink_wool", "tp @s 0.5 -60 0.5 0 12");
        String[] looks = {"pink", "blue", "mint", "lilac"};
        for (int i = 0; i < 4; i++) {
            cmd(mc, "setblock " + (3 - i * 2) + " -60 4 iamababymod:dollhouse[facing=north,look=" + looks[i] + "]");
        }
        server(mc, (n, p) -> {
            int[][] at = {{0, 30, 1}, {5, 58, 1}, {9, 95, 0}, {12, 134, 2}, {8, 107, 2}, {10, 61, 3}, {14, 129, 4}, {11, 100, 4}};
            for (int i = 0; i < 4; i++) {
                var house = (com.iamababymod.block.DollhouseBlock.Entity) p.level().getBlockEntity(new net.minecraft.core.BlockPos(3 - i * 2, -60, 4));
                house.keter = true;
                house.you = p.getUUID();
                for (int[] doll : at) {
                    house.place((doll[0] + i * 2) % 15, doll[1], com.iamababymod.block.DollhouseBlock.Room.values()[doll[2]], p);
                }
            }
        });
        step(30, () -> {});
        shot(mc, "161_all_clean");
        cmd(mc, "tp @s 3.5 -60.4 2.6 0 40");
        fov(mc, 50);
        cmd(mc, "tp @s 3.5 -60 2.3 0 35");
        shot(mc, "162_close_clean");
        cmd(mc, "tp @s 2 -60 2.6 -40 35");
        shot(mc, "163_side_clean");
        cmd(mc, "tp @s 3.2 -60 5.6 -170 30", "fill -8 -60 6 8 -56 6 air");
        cmd(mc, "tp @s 4.5 -60 6.6 160 30");
        shot(mc, "164_back_clean");
        fov(mc, 70);
        cmd(mc, "time set 18000", "tp @s 0.5 -60 1.2 0 22");
        step(30, () -> {});
        shot(mc, "165_night_clean");
        cmd(mc, "time set 5000", "tp @s 3.5 -60 2 0 35", "summon iamababymod:nanny 0.5 -60 2 {Style:\"classic\"}");
        server(mc, (n, p) -> {
            for (int i = 0; i < 4; i++) {
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CAKE));
                n.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
            }
            n.closeTalks();
        });
        step(10, () -> mc.setScreen(null));
        net.minecraft.core.BlockPos first = new net.minecraft.core.BlockPos(3, -60, 4);
        step(20, () -> mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(first.getCenter(), net.minecraft.core.Direction.NORTH, first, false)));
        step(10, () -> System.out.println("DEMO screen " + mc.screen));
        shot(mc, "166_screen_nanny");
        step(5, () -> doll(mc).act(com.iamababymod.block.DollhouseBlock.Act.LAMP, 1, 0, 0));
        step(5, () -> doll(mc).act(com.iamababymod.block.DollhouseBlock.Act.REMOVE, 5, 0, 0));
        step(12, () -> doll(mc).act(com.iamababymod.block.DollhouseBlock.Act.PLACE, 6, 34, 3));
        step(3, () -> doll(mc).holdForTest(13, 100, 120));
        shot(mc, "167_screen_hold");
        step(3, () -> doll(mc).holdForTest(-1, 0, 0));
        for (int i = 0; i < 4; i++) {
            step(110, () -> {});
            shot(mc, "168_screen_nanny_" + i);
        }
        step(3, () -> mc.options.guiScale().set(2));
        step(5, mc::resizeDisplay);
        shot(mc, "169_screen_small");
        step(3, () -> mc.options.guiScale().set(0));
        step(5, mc::resizeDisplay);
        step(5, () -> mc.setScreen(null));
        shot(mc, "170_nanny_beside");
        face(mc, CameraType.THIRD_PERSON_BACK);
        shot(mc, "171_nanny_beside_far");
        face(mc, CameraType.FIRST_PERSON);
        // Страна снов: сперва кровать без мишки, потом со всем
        cmd(mc, "time set 18000", "clear @s", "setblock -4 -60 2 pink_bed[part=foot,facing=south]", "setblock -4 -60 3 pink_bed[part=head,facing=south]", "tp @s -2.5 -60 1.5");
        server(mc, (n, p) -> {
            var d = com.iamababymod.diaper.DiaperLogic.data(p);
            d.worn = true;
            p.startSleepInBed(new net.minecraft.core.BlockPos(-4, -60, 3));
            System.out.println("DEMO sleeping " + p.isSleeping());
        });
        step(30, () -> {});
        shot(mc, "172_bed_missing");
        server(mc, (n, p) -> {
            p.stopSleepInBed(true, true);
            com.iamababymod.diaper.DiaperLogic.data(p).pacifier = true;
            com.iamababymod.diaper.DiaperLogic.sync(p);
            p.level().setBlockAndUpdate(new net.minecraft.core.BlockPos(-5, -60, 4), com.iamababymod.MyMod.TEDDY.get().defaultBlockState());
            p.startSleepInBed(new net.minecraft.core.BlockPos(-4, -60, 3));
        });
        step(90, () -> {});
        shot(mc, "173_bed_ready_nanny");
        dreaming(mc);
        step(60, () -> {});
        shot(mc, "174_dream");
        server(mc, (n, p) -> com.iamababymod.diaper.DreamLand.leave(p, false));
        step(60, () -> {});
        cmd(mc, "time set 5000", "summon iamababymod:stroller 0.5 -60 0.5 {Kind:0,Rotation:[180f,0f]}");
        server(mc, (n, p) -> {
            com.iamababymod.diaper.DreamLand.promise(p, true);
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(com.iamababymod.MyMod.TEDDY_ITEM.get()));
            p.startRiding(stroller(p));
            var d = com.iamababymod.diaper.DiaperLogic.data(p);
            System.out.println("DEMO stroller " + p.getVehicle() + " missing " + com.iamababymod.diaper.DreamLand.missing(p, com.iamababymod.diaper.DreamLand.teddy(p), true) + " " + d.worn + d.pacifier);
        });
        step(20, () -> {});
        server(mc, (n, p) -> n.closeTalks());
        step(5, () -> mc.setScreen(null));
        until(mc, "pushing", 300, n -> n.stroll().pushing());
        server(mc, (n, p) -> n.stroll().startSong());
        step(20, () -> {});
        server(mc, (n, p) -> stroller(p).finishGame(p, com.iamababymod.entity.StrollerEntity.Result.SLEPT));
        step(40, () -> {});
        shot(mc, "175_stroller_doze");
        dreaming(mc);
        step(60, () -> {});
        shot(mc, "176_dream_from_stroller");
        server(mc, (n, p) -> com.iamababymod.diaper.DreamLand.leave(p, true));
        step(80, () -> {});
        server(mc, (n, p) -> System.out.println("DEMO back in " + p.getVehicle()));
        shot(mc, "177_back");
        // и то же в качалке
        cmd(mc, "ride @s dismount", "kill @e[type=iamababymod:stroller]", "tp @s 0.5 -60 -0.5", "setblock 0 -60 1 " + net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(com.iamababymod.MyMod.ROCKERS.get(com.iamababymod.block.RockerBlock.Kind.BUNNY).get()));
        server(mc, (n, p) -> {
            com.iamababymod.diaper.DreamLand.promise(p, true);
            var at = new net.minecraft.core.BlockPos(0, -60, 1);
            p.level().getBlockState(at).useWithoutItem(p.level(), p, new net.minecraft.world.phys.BlockHitResult(at.getCenter(), net.minecraft.core.Direction.UP, at, false));
        });
        step(40, () -> {});
        server(mc, (n, p) -> {
            n.closeTalks();
            com.iamababymod.diaper.DreamLand.singAt(p);
            System.out.println("DEMO rocker " + p.getVehicle() + " sings " + n.play().active());
        });
        step(120, () -> mc.setScreen(null));
        shot(mc, "179_rocker_song_nanny");
        dreaming(mc);
        step(40, () -> {});
        server(mc, (n, p) -> com.iamababymod.diaper.DreamLand.leave(p, true));
        step(80, () -> {});
        server(mc, (n, p) -> System.out.println("DEMO back in rocker " + p.getVehicle()));
        server(mc, (n, p) -> com.iamababymod.entity.Story.set(p, "dollhouse"));
        server(mc, (n, p) -> com.iamababymod.diaper.Album.open(p, -1));
        step(20, () -> {});
        for (int i = 0; i < 6; i++) {
            step(1, () -> mc.screen.keyPressed(262, 0, 0));
            step(25, () -> {});
            shot(mc, "178_album_" + i);
        }
        step(20, mc::stop);
    }

    private static com.iamababymod.client.DollScreen doll(Minecraft mc) {
        return (com.iamababymod.client.DollScreen) mc.screen;
    }

    /** Пятнадцатая часть, DEMO_PART=15: поручения сестёр, браслет и тайна Кетер. */
    private static void planErrands(Minecraft mc) {
        cmd(mc, "time set 5000", "gamerule doDaylightCycle false", "gamerule doWeatherCycle false", "gamemode survival", "clear @s", "kill @e[type=!player]", "fill -7 -60 -4 7 -55 9 air", "tp @s 0.5 -60 0.5 0 5",
                "summon iamababymod:nanny 0.5 -60 3.4 {Style:\"maid\"}", "give @s iamababymod:bunny_button", "give @s iamababymod:sisters_bracelet[iamababymod:beads=273]", "give @s iamababymod:sisters_bracelet[iamababymod:beads=1023]");
        step(30, () -> {});
        shot(mc, "150_items");
        String[] nodes = {"e_maid", "e_maid_yes", "e_maid_done", "e_call"};
        cmd(mc, "clear @s", "kill @e[type=item]");
        for (String node : nodes) {
            server(mc, (n, p) -> {
                n.closeTalks();
                n.playForTest(p, node);
            });
            step(30, () -> {});
            shot(mc, "151_nanny_" + node);
            step(5, () -> mc.setScreen(null));
        }
        step(40, () -> {});
        shot(mc, "152_nanny_guest");
        server(mc, (n, p) -> p.serverLevel().getEntitiesOfClass(NannyEntity.class, p.getBoundingBox().inflate(20)).forEach(e -> System.out.println("DEMO nanny " + e.getStyle() + " visitor " + e.isVisitor() + " " + e.position())));
        server(mc, (n, p) -> p.serverLevel().getEntitiesOfClass(NannyEntity.class, p.getBoundingBox().inflate(20), NannyEntity::isVisitor).forEach(NannyEntity::sendHomeForTest));
        step(30, () -> {});
        server(mc, (n, p) -> {
            for (var style : com.iamababymod.entity.NannyStyle.values()) {
                if (style != com.iamababymod.entity.NannyStyle.KETER && style != com.iamababymod.entity.NannyStyle.MAID) {
                    n.setStyle(style);
                    n.closeTalks();
                    n.playForTest(p, "e_" + style.id() + "_done");
                }
            }
            n.setStyle(com.iamababymod.entity.NannyStyle.CLASSIC);
            n.closeTalks();
            System.out.println("DEMO beads " + com.iamababymod.entity.Errands.beads(p));
        });
        step(20, () -> mc.setScreen(null));
        server(mc, (n, p) -> n.playForTest(p, "e_sisters"));
        step(20, () -> mc.setScreen(null));
        step(60, () -> mc.options.hideGui = true);
        shot(mc, "153_nanny_keter_comes");
        step(560, () -> {});
        shot(mc, "154_nanny_keter_talk");
        for (String node : new String[] {"k_secret", "k_secret_song", "k_secret_ten"}) {
            server(mc, (n, p) -> p.serverLevel().getEntitiesOfClass(NannyEntity.class, p.getBoundingBox().inflate(20), NannyEntity::isKeter).stream().findFirst().ifPresentOrElse(k -> k.playForTest(p, node), () -> System.out.println("DEMO no keter")));
            step(35, () -> {});
            shot(mc, "155_nanny_" + node);
        }
        step(10, () -> mc.setScreen(null));
        cmd(mc, "summon husk -3 -60 5 {NoAI:1b}");
        step(5, () -> mc.player.getInventory().selected = java.util.stream.IntStream.range(0, 9).filter(i -> mc.player.getInventory().getItem(i).is(com.iamababymod.MyMod.BRACELET)).findFirst().orElse(0));
        step(10, () -> mc.player.connection.send(new net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket(mc.player.getInventory().selected)));
        shot(mc, "156_hand");
        use(mc);
        step(40, () -> {});
        shot(mc, "157_song_clean");
        face(mc, CameraType.THIRD_PERSON_FRONT);
        step(20, () -> {});
        shot(mc, "158_lullaby_clean");
        face(mc, CameraType.FIRST_PERSON);
        step(5, () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        shot(mc, "159_inventory");
        step(5, () -> mc.setScreen(null));
        server(mc, (n, p) -> com.iamababymod.diaper.Album.open(p, -1));
        step(20, () -> System.out.println("DEMO screen " + mc.screen));
        for (int i = 0; i < 6; i++) {
            step(1, () -> mc.screen.keyPressed(262, 0, 0));
            step(25, () -> {});
            shot(mc, "160_album_" + i);
        }
        step(20, mc::stop);
    }

    /** Крепость, бой подушками и Страна снов. */
    private static void planFort(Minecraft mc) {
        cmd(mc, "time set 5000", "gamerule doDaylightCycle false", "gamerule doWeatherCycle false", "gamemode survival", "tp @s 0.5 -60 -5.5 0 8");
        server(mc, (n, p) -> {
            var level = p.serverLevel();
            for (int x = -2; x <= 2; x++) {
                for (int z = 0; z <= 4; z++) {
                    boolean wall = Math.abs(x) == 2 || z == 0 || z == 4;
                    for (int y = 0; y < 3; y++) {
                        if (wall && !(x == 0 && z == 0 && y < 2)) {
                            level.setBlock(new BlockPos(x, -60 + y, z), com.iamababymod.MyMod.CUSHION.get().defaultBlockState().setValue(com.iamababymod.block.Look.PROPERTY, com.iamababymod.block.Look.values()[Math.floorMod(x + 2 * y + 3 * z, 4)]), 3);
                        }
                    }
                    level.setBlock(new BlockPos(x, -57, z), com.iamababymod.MyMod.BLANKET.get().defaultBlockState(), 3);
                }
            }
            for (int x = -2; x <= 2; x++) {
                for (int z = 0; z <= 4; z++) {
                    BlockPos pos = new BlockPos(x, -57, z);
                    level.setBlock(pos, ((com.iamababymod.block.FortBlock.Blanket) com.iamababymod.MyMod.BLANKET.get()).joined(level.getBlockState(pos), level, pos), 3);
                }
            }
        });
        cmd(mc, "setblock 4 -60 0 iamababymod:cushion[look=mint]", "setblock 4 -60 1 iamababymod:dream_cloud[look=pink]", "setblock 4 -60 2 iamababymod:star_chest[facing=north]", "setblock -4 -60 1 iamababymod:star_chest[facing=north,open=true]");
        step(30, () -> {});
        shot(mc, "140_fort_clean");
        cmd(mc, "tp @s 4.5 -57.5 -3 35 28");
        shot(mc, "140_fort_top_clean");
        cmd(mc, "tp @s 0.5 -60 2.8 180 5");
        step(25, () -> {});
        shot(mc, "141_inside");
        cmd(mc, "fill -5 -60 0 5 -56 5 air", "tp @s 0.5 -60 0.5 0 5", "summon iamababymod:nanny 0.5 -60 4 {Style:\"classic\"}", "give @s iamababymod:cushion 3", "give @s iamababymod:blanket 3", "give @s iamababymod:dream_cloud 3", "give @s iamababymod:dream_star", "give @s iamababymod:pillow");
        step(30, () -> {});
        server(mc, (n, p) -> {
            for (int i = 0; i < 4; i++) {
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CAKE));
                n.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
            }
            n.closeTalks();
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(com.iamababymod.MyMod.PILLOW.get()));
        });
        step(5, () -> mc.setScreen(null));
        server(mc, (n, p) -> n.pillow().hit(p));
        step(40, () -> {});
        step(40, () -> mc.gui.getChat().clearMessages(true));
        step(1, () -> mc.options.hideGui = true);
        frames(mc, "142_fight", 12, 4);
        face(mc, CameraType.THIRD_PERSON_BACK);
        step(1, () -> mc.options.hideGui = true);
        frames(mc, "143_fight_back", 9, 5);
        face(mc, CameraType.FIRST_PERSON);
        server(mc, (n, p) -> System.out.println("DEMO score nanny " + n.pillow().score(true) + " active " + n.pillow().active()));
        // Страна снов: звёздочка под подушкой, кровать, сон
        cmd(mc, "kill @e[type=iamababymod:nanny]", "kill @e[type=item]", "time set 14000", "setblock 0 -60 3 iamababymod:crib_moon[part=foot,facing=south]", "setblock 0 -60 4 iamababymod:crib_moon[part=head,facing=south]", "tp @s 0.5 -60 1.5 0 0");
        step(20, () -> {});
        server(mc, (n, p) -> {
            com.iamababymod.diaper.DreamLand.promise(p, true);
            p.startSleepInBed(new BlockPos(0, -60, 4)).ifLeft(problem -> System.out.println("DEMO cannot sleep: " + problem));
            com.iamababymod.diaper.DiaperLogic.data(p).calm = 99;
        });
        dreaming(mc);
        if (System.getenv("DEMO_QUIT") != null) { // выход посреди сна не должен подвесить сохранение
            step(Integer.parseInt(System.getenv("DEMO_QUIT")), mc::stop);
            return;
        }
        step(1, () -> System.out.println("DEMO level " + mc.level.dimension().location() + " at " + mc.player.position()));
        shot(mc, "144_dream_arrive");
        step(60, () -> {});
        shot(mc, "144_dream_clean");
        server(mc, (n, p) -> {
            var sheep = p.serverLevel().getEntitiesOfClass(com.iamababymod.entity.DreamSheep.class, p.getBoundingBox().inflate(200));
            System.out.println("DEMO sheep " + sheep.size());
            p.teleportTo(p.serverLevel(), p.getX() - 34, p.getY() + 22, p.getZ() + 40, -90, 25);
            p.setNoGravity(true);
        });
        step(30, () -> {});
        shot(mc, "145_islands_clean");
        for (int i = 0; i < 5; i++) {
            int index = i;
            server(mc, (n, p) -> {
                java.util.List<BlockPos> chests = new java.util.ArrayList<>();
                for (BlockPos pos : BlockPos.betweenClosed(-100, 90, -20, 100, 125, 150)) {
                    if (p.serverLevel().getBlockState(pos).is(com.iamababymod.MyMod.STAR_CHEST)) {
                        chests.add(pos.immutable());
                    }
                }
                if (index == 0) {
                    System.out.println("DEMO chests " + chests);
                }
                chests.sort(java.util.Comparator.comparingInt(BlockPos::getZ));
                BlockPos c = chests.get(index);
                p.teleportTo(p.serverLevel(), c.getX() + 0.5, c.getY() + 7, c.getZ() - 14, 0, 22);
            });
            step(25, () -> {});
            shot(mc, "146_island_" + i + "_clean");
        }
        server(mc, (n, p) -> {
            p.setNoGravity(false);
            var sheep = p.serverLevel().getEntitiesOfClass(com.iamababymod.entity.DreamSheep.class, p.getBoundingBox().inflate(200)).stream().min(java.util.Comparator.comparingDouble(e -> e.getZ())).get();
            p.teleportTo(p.serverLevel(), sheep.getX(), sheep.getY() + 4, sheep.getZ(), 0, 40);
        });
        face(mc, CameraType.THIRD_PERSON_BACK);
        double[] top = new double[1];
        for (int i = 0; i < 8; i++) {
            step(6, () -> top[0] = Math.max(top[0], mc.player.getDeltaMovement().y));
            shot(mc, "147_bounce_" + i);
        }
        step(1, () -> System.out.println("DEMO best bounce speed " + top[0]));
        server(mc, (n, p) -> {
            System.out.println("DEMO bounced " + com.iamababymod.entity.Story.has(p, "dream_sheep"));
            BlockPos.betweenClosedStream(-100, 90, -20, 100, 125, 150).map(BlockPos::immutable).filter(pos -> p.serverLevel().getBlockState(pos).is(com.iamababymod.MyMod.STAR_CHEST)).toList()
                    .forEach(pos -> com.iamababymod.diaper.DreamLand.treasure(p, pos));
        });
        face(mc, CameraType.FIRST_PERSON);
        step(20, () -> {});
        shot(mc, "148_all_chests");
        step(1, () -> net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.iamababymod.diaper.DreamLand.Wake()));
        step(60, () -> System.out.println("DEMO woke in " + mc.level.dimension().location() + " at " + mc.player.position() + " sleeping " + mc.player.isSleeping()));
        shot(mc, "149_home");
        // Второй раз досматриваем до конца: игрок досыпает в кровати, и наступает утро
        cmd(mc, "gamerule doDaylightCycle true", "time set 14000");
        server(mc, (n, p) -> {
            com.iamababymod.diaper.DreamLand.promise(p, true);
            p.startSleepInBed(new BlockPos(0, -60, 4));
            com.iamababymod.diaper.DiaperLogic.data(p).calm = 99;
        });
        dreaming(mc);
        // Нажал Q в первый же миг: проснётся чуть погодя, а мир не споткнётся
        step(1, () -> net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.iamababymod.diaper.DreamLand.Wake()));
        step(90, () -> {});
        server(mc, (n, p) -> System.out.println("DEMO quick wake in " + p.level().dimension().location() + " tick ms " + p.server.getAverageTickTimeNanos() / 1e6));
        step(100, () -> {});
        server(mc, (n, p) -> System.out.println("DEMO after quick wake tick ms " + p.server.getAverageTickTimeNanos() / 1e6));
        server(mc, (n, p) -> {
            com.iamababymod.diaper.DreamLand.promise(p, true);
            p.startSleepInBed(new BlockPos(0, -60, 4));
            com.iamababymod.diaper.DiaperLogic.data(p).calm = 99;
        });
        dreaming(mc);
        step(80, () -> {});
        server(mc, (n, p) -> {
            System.out.println("DEMO again in " + p.level().dimension().location());
            com.iamababymod.diaper.DreamLand.leave(p, true);
        });
        step(40, () -> System.out.println("DEMO asleep again " + mc.player.isSleeping()));
        for (int i = 0; i < 6; i++) {
            step(35, () -> {});
            server(mc, (n, p) -> System.out.println("DEMO night day " + p.level().getDayTime() + " game " + p.level().getGameTime() + " tick " + p.server.getTickCount() + " counter " + p.getSleepTimer() + " sleeping " + p.isSleeping() + " asleep " + com.iamababymod.diaper.DiaperLogic.data(p).asleep + " dream " + com.iamababymod.diaper.DiaperLogic.data(p).dreamTicks + " " + p.level().dimension().location()));
        }
        step(20, () -> System.out.println("DEMO morning " + mc.level.getDayTime() % 24000 + " sleeping " + mc.player.isSleeping()));
        cmd(mc, "give @s iamababymod:album");
        step(40, mc::stop);
    }

    private static void planPlay(Minecraft mc) {
        cmd(mc, "time set 6000", "gamerule doDaylightCycle false", "gamemode survival", "tp @s 0.5 -58.5 -1.5 0 20");
        String[] looks = {"pink", "blue", "mint", "lilac"};
        cmd(mc, "setblock 4 -60 4 iamababymod:swing[facing=north,look=pink]", "setblock 0 -60 4 iamababymod:slide[facing=north,look=blue]", "setblock 4 -60 8 iamababymod:swing[facing=north,look=mint]", "setblock 0 -60 8 iamababymod:slide[facing=south,look=lilac]");
        for (int x = -5; x <= -3; x++) for (int z = 3; z <= 4; z++) {
            cmd(mc, "setblock " + x + " -60 " + z + " iamababymod:sandbox[look=pink,cakes=" + (x + 5 + (z - 3) * 2) + "]");
        }
        for (int x = -5; x <= -3; x++) for (int z = 3; z <= 4; z++) {
            cmd(mc, "setblock " + x + " -60 " + z + " iamababymod:sandbox[look=pink,cakes=" + (x + 5 + (z - 3) * 2) + ",east=" + (x < -3) + ",west=" + (x > -5) + ",south=" + (z < 4) + ",north=" + (z > 3) + "]");
        }
        step(20, () -> {});
        shot(mc, "111_playground_clean");
        cmd(mc, "tp @s -3.5 -58.3 0.8 0 35");
        shot(mc, "111_sand_clean");
        cmd(mc, "fill -6 -60 2 6 -58 10 air", "tp @s 0.5 -60 0.5 0 10", "summon iamababymod:nanny 2 -60 3 {Style:\"classic\"}");
        step(30, () -> {});
        server(mc, (n, p) -> {
            for (int i = 0; i < 4; i++) {
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CAKE));
                n.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
            }
            n.closeTalks();
            com.iamababymod.entity.Story.set(p, "sand");
        });
        server(mc, (n, p) -> n.closeTalks());
        step(5, () -> mc.setScreen(null));
        cmd(mc, "clear @s");
        server(mc, (n, p) -> n.play().photograph(p));
        until(mc, "phone", 300, n -> n.getAction() == NannyEntity.Action.PHONE);
        step(1, () -> mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, nanny(mc).getEyePosition().add(0, -0.4, 0)));
        frames(mc, "112_phone", 7, 8);
        step(40, () -> {});
        // Погремушка у прыгунков и в качелях
        cmd(mc, "setblock 0 -60 0 iamababymod:jumper[facing=south,look=pink]");
        server(mc, (n, p) -> {
            com.iamababymod.entity.SeatEntity.sit(p, new net.minecraft.core.BlockPos(0, -60, 0), p.level().getBlockState(new net.minecraft.core.BlockPos(0, -60, 0)));
            n.play().rattleSoon();
        });
        server(mc, (n, p) -> n.closeTalks());
        step(5, () -> mc.setScreen(null));
        server(mc, (n, p) -> n.play().rattleSoon());
        until(mc, "rattle", 300, n -> n.getAction() == NannyEntity.Action.RATTLE);
        step(4, () -> {});
        step(1, () -> mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, nanny(mc).getEyePosition().add(0, -0.2, 0)));
        frames(mc, "113_rattle", 4, 7);
        face(mc, CameraType.THIRD_PERSON_BACK);
        step(5, () -> {});
        shot(mc, "113_rattle_out_nanny");
        face(mc, CameraType.FIRST_PERSON);
        step(80, () -> {});
        server(mc, (n, p) -> p.stopRiding());
        cmd(mc, "setblock 0 -60 0 air", "setblock 0 -60 2 iamababymod:swing[facing=south,look=pink]");
        server(mc, (n, p) -> com.iamababymod.entity.SeatEntity.sit(p, new net.minecraft.core.BlockPos(0, -60, 2), p.level().getBlockState(new net.minecraft.core.BlockPos(0, -60, 2))));
        server(mc, (n, p) -> n.closeTalks());
        step(5, () -> mc.setScreen(null));
        until(mc, "swing push", 400, n -> n.play().active() || n.getAction() == NannyEntity.Action.PUSH);
        step(320, () -> {});
        step(1, () -> mc.player.setXRot(8));
        face(mc, CameraType.THIRD_PERSON_BACK);
        step(1, () -> mc.player.setYRot(mc.player.getYRot() + 75));
        frames(mc, "114_swing", 6, 7);
        face(mc, CameraType.FIRST_PERSON);
        step(1, () -> mc.player.setYRot(0));
        frames(mc, "114_swing_eyes", 3, 12);
        server(mc, (n, p) -> p.stopRiding());
        cmd(mc, "setblock 0 -60 2 air", "setblock 0 -60 2 iamababymod:slide[facing=south,look=blue]");
        face(mc, CameraType.THIRD_PERSON_BACK);
        server(mc, (n, p) -> com.iamababymod.entity.SeatEntity.sit(p, new net.minecraft.core.BlockPos(0, -60, 2), p.level().getBlockState(new net.minecraft.core.BlockPos(0, -60, 2))));
        step(1, () -> mc.player.setYRot(75));
        frames(mc, "115_slide", 7, 5);
        face(mc, CameraType.FIRST_PERSON);
        step(120, () -> {});
        server(mc, (n, p) -> n.closeTalks());
        step(5, () -> mc.setScreen(null));
        // Прятки
        cmd(mc, "setblock 0 -60 2 air", "tp @s 0.5 -60 0.5 0 10", "setblock 0 -60 6 chest[facing=north]", "setblock 3 -60 6 oak_leaves[persistent=true]", "setblock -3 -60 6 barrel", "tp @e[type=iamababymod:nanny] 0.5 -60 3.5");
        step(20, () -> {});
        server(mc, (n, p) -> n.hide().begin(p));
        step(20, () -> mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, nanny(mc).getEyePosition().add(0, -0.4, 0)));
        shot(mc, "116_count_nanny");
        server(mc, (n, p) -> {
            com.iamababymod.entity.HideEntity.hide(p, new net.minecraft.core.BlockPos(0, -60, 6));
            n.hide().skipForTest(395);
        });
        step(1, () -> mc.player.setYRot(180));
        step(60, () -> {});
        shot(mc, "117_from_chest_nanny");
        face(mc, CameraType.THIRD_PERSON_FRONT);
        shot(mc, "117_chest_out_clean");
        face(mc, CameraType.FIRST_PERSON);
        until(mc, "hide over", 1500, n -> n.getAction() == NannyEntity.Action.GIGGLE || mc.player.getVehicle() == null);
        shot(mc, "118_hide_over_nanny");
        step(55, () -> {});
        // Альбом
        server(mc, (n, p) -> {
            for (var kind : com.iamababymod.diaper.Album.Kind.values()) {
                com.iamababymod.entity.Story.set(p, kind.flag());
            }
            n.teleportTo(0.5, -60, 3.5);
            p.teleportTo(0.5, -60, 1.2);
        });
        step(100, () -> {});
        server(mc, (n, p) -> n.play().openAlbum(p));
        step(20, () -> mc.setScreen(mc.screen));
        shot(mc, "119_album_cover");
        for (int i = 0; i < 17; i++) {
            step(1, () -> mc.screen.keyPressed(262, 0, 0));
            if (i == 2) {
                step(3, () -> {});
                shot(mc, "119_album_flip");
            }
            step(14, () -> {});
            shot(mc, "119_album_" + (i + 10));
        }
        step(5, () -> mc.setScreen(null));
        server(mc, (n, p) -> n.play().openAlbum(p));
        step(15, () -> mc.screen = null);
        server(mc, (n, p) -> n.play().openAlbum(p));
        step(15, () -> mc.screen = null);
        step(1, () -> mc.player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, nanny(mc).getEyePosition().add(0, -0.4, 0)));
        frames(mc, "120_leaf", 8, 9);
        cmd(mc, "tp @s 1.9 -59.2 2.4 58 28");
        server(mc, (n, p) -> n.play().turned(p, true));
        frames(mc, "120_leaf_side", 8, 2);
        step(20, mc::stop);
    }

    private static String picture(int which) {
        char[] c = com.iamababymod.diaper.Drawing.BLANK.toCharArray();
        BiConsumer<int[], Character> box = (r, ink) -> {
            for (int x = r[0]; x <= r[2]; x++) for (int y = r[1]; y <= r[3]; y++) c[y * 24 + x] = ink;
        };
        if (which == 0) {
            return com.iamababymod.diaper.Drawing.HOUSE;
        }
        if (which == 1) { // мишка
            box.accept(new int[] {6, 5, 17, 14}, 'd');
            box.accept(new int[] {5, 3, 8, 6}, 'd');
            box.accept(new int[] {15, 3, 18, 6}, 'd');
            box.accept(new int[] {8, 15, 15, 21}, 'd');
            box.accept(new int[] {9, 8, 9, 9}, 'b');
            box.accept(new int[] {14, 8, 14, 9}, 'b');
            box.accept(new int[] {11, 11, 12, 11}, 'e');
            box.accept(new int[] {10, 16, 13, 19}, 'o');
        } else { // сердечко или радуга
            for (int i = 0; i < 6; i++) box.accept(new int[] {1, 4 + i * 2, 22, 5 + i * 2}, "efghkm".charAt((i + which) % 6));
        }
        return new String(c);
    }

    /** Двенадцатая часть, DEMO_PART=12: мелки, холодильник, день рождения, живой мишка. */
    private static void planParty(Minecraft mc) {
        var eyes = net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES;
        cmd(mc, "time set 6000", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamemode survival", "tp @s 0.5 -59 -0.5 0 12");
        String[] looks = {"pink", "blue", "mint", "lilac"};
        for (int i = 0; i < 4; i++) {
            int x = 3 - i * 2;
            cmd(mc, "setblock " + x + " -60 4 iamababymod:fridge[facing=north,half=lower,look=" + looks[i] + "]", "setblock " + x + " -59 4 iamababymod:fridge[facing=north,half=upper,look=" + looks[i] + "]");
        }
        server(mc, (n, p) -> {
            for (int i = 0; i < 4; i++) for (int j = 0; j < 6 - i; j++) {
                com.iamababymod.block.FridgeBlock.at(p.level(), new net.minecraft.core.BlockPos(3 - i * 2, -60, 4)).hang(new com.iamababymod.diaper.Drawing(picture((j + i) % 5), "Игрок"));
            }
        });
        step(20, () -> {});
        shot(mc, "121_fridges_clean");
        cmd(mc, "tp @s 3.5 -60 1.6 0 0");
        shot(mc, "121_fridge_near_clean");
        step(10, () -> mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, (net.minecraft.world.phys.BlockHitResult) mc.hitResult));
        step(15, () -> {});
        shot(mc, "122_fridge_menu");
        step(1, () -> mc.screen = null);
        cmd(mc, "tp @s 4.9 -59.4 1.4 33 14");
        shot(mc, "122_fridge_open_clean");
        step(5, () -> mc.player.closeContainer());
        // Рисуем
        cmd(mc, "fill -6 -60 3 6 -58 6 air", "tp @s 0.5 -60 0.5 0 10", "give @s iamababymod:crayons", "give @s paper 8", "summon iamababymod:nanny 2 -60 3 {Style:\"classic\"}", "setblock -7 -60 5 iamababymod:fridge[facing=north,half=lower,look=pink]", "setblock -7 -59 5 iamababymod:fridge[facing=north,half=upper,look=pink]", "kill @e[type=item]");
        step(20, () -> {});
        server(mc, (n, p) -> {
            for (int i = 0; i < 4; i++) {
                var held = p.getMainHandItem();
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CAKE));
                n.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, held);
            }
            n.closeTalks();
        });
        step(5, () -> mc.setScreen(null));
        use(mc);
        step(10, () -> {});
        shot(mc, "123_draw_blank");
        step(2, () -> {
            if (mc.screen instanceof com.iamababymod.client.DrawScreen draw) {
                draw.paintForTest(picture(0));
            }
        });
        shot(mc, "123_draw");
        press(mc, "gui.iamababymod.draw.done");
        step(20, () -> {});
        cmd(mc, "clear @s iamababymod:crayons");
        step(5, () -> {
            for (int i = 0; i < 9; i++) if (mc.player.getInventory().getItem(i).has(MyMod.DRAWING)) mc.player.getInventory().selected = i;
        });
        step(15, () -> {});
        shot(mc, "124_drawing_hand_nanny");
        server(mc, (n, p) -> n.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND));
        server(mc, (n, p) -> n.closeTalks());
        step(5, () -> mc.setScreen(null));
        until(mc, "holds drawing", 300, n -> n.getMainHandItem().has(MyMod.DRAWING));
        step(1, () -> mc.player.lookAt(eyes, nanny(mc).getEyePosition().add(0, -0.4, 0)));
        for (int i = 0; i < 12; i++) {
            step(1, () -> mc.player.lookAt(eyes, nanny(mc).getEyePosition().add(0, -0.4, 0)));
            frames(mc, "125_carry_" + (i + 10), 1, 7);
        }
        until(mc, "hung", 600, n -> !n.getMainHandItem().has(MyMod.DRAWING));
        cmd(mc, "tp @s -5.4 -60 2.6 30 5");
        shot(mc, "126_hung_nanny");
        // Праздник
        cmd(mc, "clear @s", "fill -4 -60 3 0 -58 6 air", "tp @s 0.5 -60 0.5 0 12", "tp @e[type=iamababymod:nanny] 1.5 -60 3.5");
        server(mc, (n, p) -> System.out.println("DEMO party " + com.iamababymod.entity.Party.begin(p, n)));
        step(60, () -> {});
        shot(mc, "131_party_start_nanny");
        BiConsumer<String, Integer> phase = (name, limit) -> until(mc, name, limit, n -> {
            var party = com.iamababymod.entity.Party.of(n.level().getServer().getPlayerList().getPlayers().getFirst());
            return party != null && party.state().startsWith(name);
        });
        phase.accept("SONG", 600);
        step(40, () -> {});
        cmd(mc, "gamemode spectator", "tp @s 0.5 -56.6 -2.6 0 36");
        shot(mc, "132_song_clean");
        cmd(mc, "tp @s 0.5 -60 0.5 0 14");
        shot(mc, "132_song_eyes_clean");
        cmd(mc, "gamemode survival");
        phase.accept("CANDLES", 700);
        step(1, () -> {
            var party = com.iamababymod.entity.Party.of(mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst());
            mc.player.lookAt(eyes, party.cake().getCenter().add(0, 0.2, 0));
        });
        shot(mc, "133_candles_nanny");
        step(12, () -> mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, (net.minecraft.world.phys.BlockHitResult) mc.hitResult));
        shot(mc, "133_blown_nanny");
        phase.accept("GIFTS", 100);
        step(57, () -> mc.player.setXRot(4));
        frames(mc, "134_gift", 4, 5);
        phase.accept("KETER", 900);
        step(12, () -> {});
        frames(mc, "135_keter", 4, 12);
        step(120, () -> {});
        shot(mc, "135_keter_gift_nanny");
        phase.accept("FUN", 400);
        frames(mc, "136_fun", 6, 12);
        cmd(mc, "gamemode spectator", "tp @s 0.5 -56.6 -2.6 0 36");
        shot(mc, "136_fun_top_clean");
        cmd(mc, "tp @s 0.5 -60 0.5 0 10", "gamemode survival");
        until(mc, "party over", 900, n -> com.iamababymod.entity.Party.of(n.level().getServer().getPlayerList().getPlayers().getFirst()) == null);
        step(20, () -> {});
        shot(mc, "137_after_nanny");
        step(10, () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        shot(mc, "138_gifts_inventory");
        step(5, () -> mc.setScreen(null));
        cmd(mc, "clear @s", "give @s iamababymod:universe_sock", "give @s iamababymod:gift_box", "give @s iamababymod:crayons", "give @s iamababymod:birthday_cake", "give @s iamababymod:fridge", "give @s iamababymod:drawing");
        step(10, () -> {});
        step(1, () -> mc.player.getInventory().selected = 1);
        step(20, () -> {});
        shot(mc, "139_gift_hand_nanny");
        // Живой мишка
        cmd(mc, "clear @s", "fill -8 -60 -8 8 -57 8 air", "kill @e[type=iamababymod:nanny]", "kill @e[type=item]", "time set 14000", "effect give @s night_vision 300 0 true", "setblock 0 -60 5 pink_bed[facing=south,part=foot]", "setblock 0 -60 6 pink_bed[facing=south,part=head]",
                "setblock 2 -60 5 iamababymod:teddy_bear[facing=north]", "setblock -2 -60 5 iamababymod:night_light[facing=north,lit=true]", "tp @s 0.5 -60 1.5 0 15");
        step(20, () -> {});
        shot(mc, "141_toy_clean");
        step(8, () -> mc.getSingleplayerServer().execute(() -> com.iamababymod.diaper.TeddyBond.add(mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst(), 20)));
        step(45, () -> {});
        cmd(mc, "tp @s 1.6 -60 2.2 -12 22");
        frames(mc, "142_teddy", 4, 14);
        cmd(mc, "summon zombie -3 -60 3 {PersistenceRequired:1b,ArmorItems:[{},{},{},{id:\"minecraft:leather_helmet\",count:1}]}", "tp @s 0.5 -60 0.2 0 15");
        frames(mc, "143_fight", 14, 5);
        step(40, () -> {});
        cmd(mc, "time set 1000");
        frames(mc, "144_morning", 5, 7);
        step(30, () -> {});
        shot(mc, "145_back_clean");
        cmd(mc, "give @s iamababymod:album");
        step(10, () -> {});
        step(1, () -> mc.player.getInventory().selected = 0);
        use(mc);
        step(20, () -> {});
        shot(mc, "146_album_cover");
        for (int i = 0; i < 4; i++) {
            step(1, () -> {
                if (mc.screen != null) mc.screen.keyPressed(262, 0, 0);
            });
            step(16, () -> {});
            shot(mc, "146_album_" + i);
        }
        step(20, mc::stop);
    }

    private static void planStroller(Minecraft mc) {
        cmd(mc, "time set 6000", "gamerule doDaylightCycle false", "gamemode survival");
        for (int i = 0; i < 6; i++) {
            cmd(mc, "summon iamababymod:stroller " + (4.5 - i % 3 * 3) + " -60 " + (5 + i / 3 * 4) + " {Kind:" + i + ",Hood:" + (i % 2 == 0 ? "1b" : "0b") + ",Rotation:[" + (i < 3 ? 160 : 150) + "f,0f]}");
        }
        cmd(mc, "tp @s 1.5 -58 0.5 0 20");
        step(20, () -> {});
        shot(mc, "101_all_clean");
        fov(mc, 45);
        cmd(mc, "tp @s -1.5 -58.5 5.5 0 20");
        shot(mc, "101_back_row_clean");
        cmd(mc, "tp @s 1.5 -58.5 1.5 0 20");
        shot(mc, "101_front_row_clean");
        fov(mc, 70);
        cmd(mc, "kill @e[type=iamababymod:stroller]", "tp @s 0.5 -60 0.5 0 20", "summon iamababymod:stroller 0.5 -60 3 {Kind:0,Rotation:[0f,0f]}",
                "summon iamababymod:nanny 3 -60 1 {Style:\"classic\"}");
        step(30, () -> {});
        server(mc, (n, p) -> {
            for (int i = 0; i < 4; i++) {
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CAKE));
                n.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
            }
            n.closeTalks();
        });
        step(10, () -> mc.setScreen(null));
        cmd(mc, "clear @s");
        server(mc, (n, p) -> p.startRiding(stroller(p)));
        until(mc, "pushing", 200, n -> n.stroll().pushing());
        step(40, () -> {});
        shot(mc, "102_ride_nanny");
        face(mc, CameraType.THIRD_PERSON_FRONT);
        step(40, () -> {});
        shot(mc, "103_front_clean");
        step(1, () -> mc.player.setYRot(mc.player.getYRot() + 70));
        step(10, () -> {});
        shot(mc, "103_side_clean");
        face(mc, CameraType.FIRST_PERSON);
        server(mc, (n, p) -> stroller(p).press(p, true));
        step(30, () -> {});
        step(5, () -> mc.player.setYRot(((com.iamababymod.entity.StrollerEntity) mc.player.getVehicle()).face()));
        shot(mc, "104_look_at_her_nanny");
        cmd(mc, "weather rain");
        step(140, () -> {});
        shot(mc, "105_rain_nanny");
        face(mc, CameraType.THIRD_PERSON_BACK);
        shot(mc, "105_rain_out_clean");
        cmd(mc, "weather clear");
        face(mc, CameraType.FIRST_PERSON);
        server(mc, (n, p) -> n.stroll().startSong());
        for (int i = 0; i < 75; i++) { // сначала выигрываем
            int n = i;
            step(10, () -> {
                if (mc.screen instanceof com.iamababymod.client.StrollerGame game) {
                    game.demoClick();
                    if (n % 15 == 7) {
                        Screenshot.grab(mc.gameDirectory, "106_game_" + n / 15 + ".png", mc.getMainRenderTarget(), m -> {});
                    }
                }
            });
        }
        step(20, () -> System.out.println("DEMO won: " + (mc.player.getVehicle() instanceof com.iamababymod.entity.StrollerEntity s ? s.state() + " " + s.position() : null)));
        shot(mc, "106_won_nanny");
        server(mc, (n, p) -> n.stroll().startSong());
        for (int i = 0; i < 70; i++) { // теперь одним пробелом
            step(10, () -> {
                if (mc.screen instanceof com.iamababymod.client.StrollerGame game) {
                    game.keyPressed(32, 0, 0);
                }
            });
        }
        step(400, () -> {});
        step(60, () -> System.out.println("DEMO state " + (mc.player.getVehicle() instanceof com.iamababymod.entity.StrollerEntity s ? s.state() : null)));
        shot(mc, "107_doze_nanny");
        face(mc, CameraType.THIRD_PERSON_FRONT);
        step(5, () -> {});
        shot(mc, "107_doze_out");
        face(mc, CameraType.FIRST_PERSON);
        server(mc, (n, p) -> stroller(p).press(p, true));
        step(30, () -> {});
        shot(mc, "108_awake_nanny");
        step(5, () -> mc.options.keyShift.setDown(true));
        step(20, () -> mc.options.keyShift.setDown(false));
        step(5, () -> System.out.println("DEMO out riding " + mc.player.isPassenger()));
        for (String kind : new String[] {"midnight", "bunny", "bear", "dino", "kitty", "cloud"}) {
            cmd(mc, "give @s iamababymod:stroller_" + kind);
        }
        step(15, () -> mc.setScreen(new InventoryScreen(mc.player)));
        shot(mc, "109_icons");
        step(5, () -> mc.setScreen(null));
        step(20, mc::stop);
    }

    private static com.iamababymod.entity.StrollerEntity stroller(ServerPlayer p) {
        return p.serverLevel().getEntitiesOfClass(com.iamababymod.entity.StrollerEntity.class, p.getBoundingBox().inflate(40)).getFirst();
    }

    /** Вторая часть, DEMO_PART=2: одежда, катана вблизи, Кетер и ночь в кровати. */
    private static void planCloseUp(Minecraft mc) {
        cmd(mc, "time set 6000", "gamerule doDaylightCycle false", "tp @s 0.5 -60 0.5 0 5", "gamemode survival");
        step(3, () -> mc.player.getInventory().selected = 0);
        fov(mc, 60);
        String[] heroes = {"kitty", "whale", "strawberry"};
        for (String hero : heroes) {
            cmd(mc, "clear @s", "diaper remove");
            for (String item : new String[] {"diaper", "pacifier"}) {
                cmd(mc, "item replace entity @s hotbar.0 with iamababymod:" + item + "[iamababymod:design=\"" + hero + "\"]");
                use(mc);
            }
            cmd(mc, "item replace entity @s armor.chest with iamababymod:bodysuit[iamababymod:design=\"" + hero + "\"]",
                    "item replace entity @s hotbar.0 with iamababymod:rattle[iamababymod:design=\"" + hero + "\"]");
            face(mc, CameraType.THIRD_PERSON_FRONT);
            shot(mc, "61_suit_" + hero + "_clean");
            cmd(mc, "item replace entity @s armor.legs with iamababymod:tutu[iamababymod:design=\"" + hero + "\"]");
            step(10, () -> {});
            shot(mc, "62_tutu_" + hero + "_front_clean");
            face(mc, CameraType.THIRD_PERSON_BACK);
            shot(mc, "62_tutu_" + hero + "_back_clean");
        }
        face(mc, CameraType.FIRST_PERSON);
        fov(mc, 70);
        cmd(mc, "clear @s", "diaper remove", "item replace entity @s hotbar.0 with iamababymod:teddy_bear");
        step(10, () -> {});
        shot(mc, "63_teddy_hand");
        step(2, () -> mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND));
        shot(mc, "64_teddy_squeezed");
        face(mc, CameraType.THIRD_PERSON_FRONT);
        shot(mc, "64_teddy_third_clean");
        face(mc, CameraType.FIRST_PERSON);
        cmd(mc, "item replace entity @s hotbar.0 with iamababymod:catalog");
        use(mc);
        step(10, () -> {});
        shot(mc, "65_catalog");
        step(5, () -> mc.setScreen(null));
        cmd(mc, "clear @s", "effect clear @s", "summon iamababymod:nanny 0.5 -60 5.5 {Style:\"scholar\"}");
        until(mc, "talks", 400, n -> n.getAction() == NannyEntity.Action.WAVE || n.getAction() == NannyEntity.Action.TALK);
        step(60, () -> {});
        press(mc, "nanny.iamababymod.button.bye");
        step(20, () -> mc.setScreen(null));
        fov(mc, 40);
        server(mc, (n, p) -> n.feel(NannyEntity.Mood.SURPRISED, 60));
        shot(mc, "66_surprised_clean");
        // Катана днём
        fov(mc, 45);
        cmd(mc, "summon husk 3 -60 6 {NoAI:1b}", "summon creeper -2 -60 6 {NoAI:1b}", "summon slime 1 -60 9 {Size:1,NoAI:1b}");
        until(mc, "draws", 100, n -> n.getAction() == NannyEntity.Action.DRAW);
        step(18, () -> {});
        shot(mc, "67_draw_clean");
        until(mc, "slashes", 100, n -> n.getAction() == NannyEntity.Action.SLASH);
        for (int i = 0; i < 4; i++) {
            String name = "68_slash_" + i + ".png";
            step(3, () -> Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), m -> {}));
        }
        until(mc, "sheathes", 200, n -> n.getAction() == NannyEntity.Action.SHEATHE);
        for (int i = 0; i < 4; i++) {
            String name = "69_sheathe_" + i + ".png";
            step(6, () -> Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), m -> {}));
        }
        step(60, () -> {});
        cmd(mc, "tp @e[type=iamababymod:nanny] 0 -200 300", "kill @e[type=iamababymod:nanny]", "kill @e[type=slime]", "clear @s");
        // Ночь: ворочаемся с боку на бок
        cmd(mc, "time set 12700", "effect give @s night_vision 60 0 true", "setblock 0 -60 3 light_blue_bed[facing=south,part=foot]", "setblock 0 -60 4 light_blue_bed[facing=south,part=head]", "tp @s 0.5 -60 1.5 0 35");
        face(mc, CameraType.THIRD_PERSON_BACK);
        step(5, () -> {
            var hit = new net.minecraft.world.phys.BlockHitResult(new net.minecraft.world.phys.Vec3(0.5, -59.5, 3.5), net.minecraft.core.Direction.UP, new BlockPos(0, -60, 3), false);
            mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
        });
        for (int i = 0; i < 4; i++) {
            step(6, () -> {});
            shot(mc, "74_toss_" + i + "_clean");
        }
        step(5, () -> log(mc));
        step(20, mc::stop);
    }

    private static void node(Minecraft mc, String id) {
        server(mc, (n, p) -> n.playForTest(p, id));
        step(25, () -> {});
    }

    private static void frames(Minecraft mc, String name, int count, int every) {
        for (int i = 0; i < count; i++) {
            String file = name + "_" + i + ".png";
            step(every, () -> Screenshot.grab(mc.gameDirectory, file, mc.getMainRenderTarget(), m -> {}));
        }
    }

    /** Третья часть, DEMO_PART=3: кроватки, домик, разговоры, сны, коврик, спасение и танец клинков. */
    private static void planNight(Minecraft mc) {
        cmd(mc, "time set 6000", "gamerule doDaylightCycle false", "gamemode creative", "tp @s 0.5 -60 0.5 0 25");
        String[] cribs = {"moon", "forest", "sea", "rocket"};
        for (int i = 0; i < 4; i++) {
            int x = 4 - i * 2 - (i > 1 ? 1 : 0);
            cmd(mc, "setblock " + x + " -60 3 iamababymod:crib_" + cribs[i] + "[facing=south,part=foot,mobile=true]", "setblock " + x + " -60 4 iamababymod:crib_" + cribs[i] + "[facing=south,part=head,mobile=true]");
        }
        cmd(mc, "setblock 0 -60 2 iamababymod:changing_mat[facing=south]");
        for (int i = 0; i < 4; i++) {
            cmd(mc, "item replace entity @s hotbar." + i + " with iamababymod:crib_" + cribs[i]);
        }
        cmd(mc, "item replace entity @s hotbar.4 with iamababymod:mobile", "item replace entity @s hotbar.5 with iamababymod:changing_mat");
        fov(mc, 60);
        shot(mc, "80_cribs");
        cmd(mc, "tp @s 0.5 -59 8 180 30");
        shot(mc, "80_cribs_behind_clean");
        cmd(mc, "tp @s 4.5 -60 1 0 20");
        fov(mc, 45);
        shot(mc, "80_crib_moon_clean");
        cmd(mc, "tp @s -2.5 -60 1 0 20");
        shot(mc, "80_crib_rocket_clean");
        fov(mc, 70);
        cmd(mc, "fill -5 -60 1 6 -58 6 air", "kill @e[type=item]", "place template iamababymod:village/nanny_house_plains 20 -61 -4", "tp @s 14 -59 -4 -70 5");
        step(30, () -> {});
        shot(mc, "81_house_clean");
        cmd(mc, "tp @s 22 -60 0.5 -90 15");
        shot(mc, "81_house_inside_clean");
        cmd(mc, "tp @s 26.5 -60 0.5 90 20");
        shot(mc, "81_house_door_clean");
        cmd(mc, "tp @e[type=iamababymod:nanny] 0 -200 300", "kill @e[type=iamababymod:nanny]", "clear @s", "gamemode survival", "tp @s 0.5 -60 0.5 0 5", "summon iamababymod:nanny 0.5 -60 4.5");
        // Разговоры
        until(mc, "greets", 400, n -> n.getAction() == NannyEntity.Action.WAVE || n.getAction() == NannyEntity.Action.TALK);
        step(100, () -> {});
        shot(mc, "82_talk");
        node(mc, "q_travel");
        shot(mc, "82_question");
        step(5, () -> mc.setScreen(null));
        for (int i = 0; i < 14; i++) {
            server(mc, (n, p) -> {
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CAKE));
                n.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
            });
        }
        node(mc, "keter_call");
        shot(mc, "83_keter_call");
        step(100, () -> {});
        shot(mc, "83_keter_later");
        step(5, () -> mc.setScreen(null));
        shot(mc, "83_keter_clean");
        cmd(mc, "kill @e[type=iamababymod:nanny,nbt={Style:\"keter\"}]", "clear @s");
        // Кроватка: няня садится рядом и поёт, потом читает
        cmd(mc, "time set 13000", "setblock 0 -60 3 pink_bed[facing=south,part=foot]", "setblock 0 -60 4 pink_bed[facing=south,part=head]", "tp @s 0.5 -60 1.5 0 35", "tp @e[type=iamababymod:nanny,limit=1] 3 -60 3");
        step(5, () -> {
            var hit = new net.minecraft.world.phys.BlockHitResult(new net.minecraft.world.phys.Vec3(0.5, -59.5, 3.5), net.minecraft.core.Direction.UP, new BlockPos(0, -60, 3), false);
            mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
        });
        step(1, () -> log(mc));
        press(mc, "message.iamababymod.bed_story");
        face(mc, CameraType.THIRD_PERSON_BACK);
        until(mc, "sits", 150, n -> n.getAction() == NannyEntity.Action.SIT);
        step(20, () -> {});
        shot(mc, "84_sit");
        until(mc, "reads", 150, n -> n.getAction() == NannyEntity.Action.READ);
        step(20, () -> {});
        shot(mc, "85_read_clean");
        shot(mc, "85_read");
        face(mc, CameraType.THIRD_PERSON_FRONT);
        shot(mc, "85_read_front");
        step(5, () -> log(mc));
        face(mc, CameraType.FIRST_PERSON);
        server(mc, (n, p) -> p.stopSleepInBed(true, true));
        step(30, () -> {});
        step(5, () -> mc.setScreen(null));
        cmd(mc, "fill 0 -60 3 0 -60 4 air", "setblock 0 -60 3 iamababymod:crib_moon[facing=south,part=foot,mobile=true]", "setblock 0 -60 4 iamababymod:crib_moon[facing=south,part=head,mobile=true]", "tp @s 0.5 -60 1.5 0 35");
        step(15, () -> {
            var hit = new net.minecraft.world.phys.BlockHitResult(new net.minecraft.world.phys.Vec3(0.5, -59.5, 3.5), net.minecraft.core.Direction.UP, new BlockPos(0, -60, 3), false);
            mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
        });
        face(mc, CameraType.THIRD_PERSON_BACK);
        until(mc, "sings", 100, n -> n.getAction() == NannyEntity.Action.SING);
        shot(mc, "85_crib_sing_clean");
        face(mc, CameraType.FIRST_PERSON);
        for (int kind = 1; kind <= 3; kind++) {
            int dream = kind;
            step(2, () -> {
                mc.getSingleplayerServer().execute(() -> {
                    DiaperData d = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst().getData(MyMod.DIAPER_DATA);
                    d.calm = 100;
                    d.dreamTicks = 4000;
                });
            });
            for (int theme = 0; theme < (kind == 1 ? 5 : 1); theme++) {
                int th = theme;
                step(kind == 1 && theme == 0 ? 20 : 4, () -> dream(mc, dream, th));
                if (kind == 1 && theme == 0) {
                    shot(mc, "86_falling");
                    step(60, () -> dream(mc, dream, th));
                }
                step(20, () -> dream(mc, dream, th));
                shot(mc, "86_dream_" + kind + "_" + theme);
            }
            if (kind == 2) {
                for (int i = 0; i < 30; i++) {
                    step(2, () -> mc.screen.keyPressed(32, 0, 0));
                }
                shot(mc, "86_sheep_later");
            }
        }
        server(mc, (n, p) -> p.stopSleepInBed(true, true));
        step(100, () -> {});
        shot(mc, "87_morning");
        step(5, () -> mc.setScreen(null));
        // Коврик
        planMat(mc);
        // Спасение и танец клинков
        cmd(mc, "tp @s 0.5 -60 -6 0 12", "clear @s", "effect clear @s");
        step(5, () -> mc.setScreen(null));
        cmd(mc, "damage @s 100 minecraft:mob_attack");
        frames(mc, "89_rescue", 5, 6);
        step(5, () -> System.out.println("DEMO health " + mc.player.getHealth() + " screen " + mc.screen));
        step(80, () -> {});
        step(5, () -> mc.setScreen(null));
        cmd(mc, "summon husk 5 -60 6", "summon husk 6 -60 7", "summon husk -6 -60 8", "summon creeper -7 -60 7 {NoAI:1b}", "summon husk 1 -60 10");
        until(mc, "draws", 100, n -> n.getAction() == NannyEntity.Action.DRAW);
        frames(mc, "90_dance", 12, 4);
        step(80, () -> {});
        step(1, () -> System.out.println("DEMO enemies left " + mc.level.getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, mc.player.getBoundingBox().inflate(40)).size()));
        shot(mc, "91_after_nanny");
        step(40, mc::stop);
    }

    @SubscribeEvent
    public static void onChat(net.neoforged.neoforge.client.event.ClientChatReceivedEvent event) {
        if (Boolean.getBoolean("iamababymod.demo")) {
            System.out.println("CHAT " + event.getMessage().getString());
        }
    }

    /** Часть 5: погоня, оружие, позы, Кетер, «пора в кроватку», чат в кровати, овечки, колготки. */
    private static void planSisters(Minecraft mc) {
        cmd(mc, "time set 6000", "gamerule doDaylightCycle false", "gamerule sendCommandFeedback false", "gamemode survival", "tp @s 0.5 -60 0.5 0 5");
        // Погоня
        cmd(mc, "summon iamababymod:nanny 0.5 -60 9 {Style:\"sunny\"}");
        step(4, () -> {});
        for (int i = 0; i < 34; i++) {
            cmd(mc, "execute at @s run tp @s ~ ~ ~-2.3 0 5");
            if (i == 12) shot(mc, "50_chase_nanny");
        }
        step(60, () -> {});
        cmd(mc, "tp @s 0.5 -60 0.5 0 5", "tp @e[type=iamababymod:nanny] 0.5 -60 4.5");
        step(110, () -> {});
        shot(mc, "50_hello_nanny");
        step(5, () -> mc.setScreen(null));
        cmd(mc, "tp @e[type=iamababymod:nanny] 0 -200 300", "kill @e[type=iamababymod:nanny]", "clear @s");
        // Оружие и позы вблизи
        fov(mc, 50);
        String[] armed = {"classic", "chestnut", "honey", "moon"};
        for (int i = 0; i < 4; i++) {
            cmd(mc, "summon iamababymod:nanny " + (3.9 - i * 2.3) + " -60 5.2 {NoAI:1b,Silent:1b,Style:\"" + armed[i] + "\",Rotation:[" + (i % 2 == 0 ? 140 : 160) + "f,0f]}");
        }
        for (NannyEntity.Action action : new NannyEntity.Action[] {NannyEntity.Action.DRAW, NannyEntity.Action.SLASH, NannyEntity.Action.SHEATHE}) {
            all(mc, action, NannyEntity.Mood.FIERCE);
            frames(mc, "51_" + action.name().toLowerCase(), 4, 3);
        }
        for (NannyEntity.Action action : new NannyEntity.Action[] {NannyEntity.Action.LEAD, NannyEntity.Action.WHISPER, NannyEntity.Action.BOW, NannyEntity.Action.POSE, NannyEntity.Action.DESCEND}) {
            all(mc, action, action == NannyEntity.Action.POSE ? NannyEntity.Mood.SMIRK : NannyEntity.Mood.HAPPY);
            step(14, () -> {});
            shot(mc, "52_" + action.name().toLowerCase() + "_clean");
        }
        all(mc, NannyEntity.Action.POSE, NannyEntity.Mood.SMIRK);
        fov(mc, 22);
        cmd(mc, "tp @s 0.5 -60 0.5 0 2");
        shot(mc, "52_smirk_clean");
        fov(mc, 70);
        cmd(mc, "tp @e[type=iamababymod:nanny] 0 -200 300", "kill @e[type=iamababymod:nanny]");
        // Кетер приходит к сестре
        cmd(mc, "tp @s 0.5 -60 0.5 0 5", "summon iamababymod:nanny 0.5 -60 4 {Style:\"ginger\"}");
        step(40, () -> {});
        step(5, () -> mc.setScreen(null));
        for (int i = 0; i < 20; i++) {
            server(mc, (n, p) -> {
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CAKE));
                n.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
            });
        }
        cmd(mc, "clear @s");
        step(60, () -> {});
        fov(mc, 45);
        node(mc, "keter_call");
        step(1, () -> mc.setScreen(null));
        frames(mc, "53_duet", 31, 14);
        step(60, () -> {});
        shot(mc, "53_after_nanny");
        fov(mc, 70);
        step(5, () -> mc.setScreen(null));
        cmd(mc, "tp @e[type=iamababymod:nanny,nbt={Style:\"keter\"}] 0 -200 300", "kill @e[type=iamababymod:nanny,nbt={Style:\"keter\"}]");
        // Прогулка: вместо «пока» — «идём дальше»
        server(mc, (n, p) -> { n.playForTest(p, "bedtime"); });
        step(20, () -> {});
        step(5, () -> mc.setScreen(null));
        // За ручку в кроватку, по дороге два раза отвлекают
        cmd(mc, "time set 14000", "tp @s 0.5 -60 0.5 90 15", "item replace entity @s armor.legs with iamababymod:tutu", "item replace entity @s armor.feet with iamababymod:tights");
        step(60, () -> {});
        shot(mc, "54_bedtime_nanny");
        step(5, () -> mc.setScreen(null));
        cmd(mc, "setblock 0 -60 -14 pink_bed[facing=north,part=foot]", "setblock 0 -60 -15 pink_bed[facing=north,part=head]");
        server(mc, (n, p) -> n.leadToBed(p));
        face(mc, CameraType.THIRD_PERSON_BACK);
        frames(mc, "55_lead", 5, 8);
        cmd(mc, "execute at @s run summon husk ~6 ~ ~-3");
        step(90, () -> {});
        cmd(mc, "execute at @s run summon husk ~-6 ~ ~-3", "execute at @s run summon husk ~18 ~ ~4");
        step(20, () -> {});
        frames(mc, "55_rage", 4, 12);
        {
            int[] left = {500};
            Runnable[] check = new Runnable[1];
            check[0] = () -> {
                if (!mc.player.isSleeping() && --left[0] > 0) {
                    STEPS.addFirst(new Step(1, check[0]));
                }
            };
            step(1, check[0]);
        }
        cmd(mc, "summon iamababymod:nanny 3 -60 -13 {Style:\"honey\"}");
        server(mc, (n, p) -> p.serverLevel().getEntitiesOfClass(NannyEntity.class, p.getBoundingBox().inflate(12)).forEach(x -> {
            x.sing(p);
            x.tuckIn(p, x != n);
        }));
        step(60, () -> {});
        step(1, () -> System.out.println("DEMO sleeping " + mc.player.isSleeping() + " screen " + mc.screen));
        shot(mc, "56_bed_two_clean");
        face(mc, CameraType.THIRD_PERSON_FRONT);
        shot(mc, "56_bed_two_front_clean");
        face(mc, CameraType.FIRST_PERSON);
        shot(mc, "56_bed_nanny_first");
        // Сны
        step(4, () -> mc.getSingleplayerServer().execute(() -> {
            DiaperData d = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst().getData(MyMod.DIAPER_DATA);
            d.calm = 100;
            d.dreamTicks = 6000;
        }));
        step(30, () -> dream(mc, 1, 0));
        step(4, () -> mc.getSingleplayerServer().execute(() -> mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst().getData(MyMod.DIAPER_DATA).dreamTicks = 6000));
        for (int theme = 0; theme < 5; theme++) {
            int th = theme;
            step(70, () -> dream(mc, 1, th));
            shot(mc, "57_dream_" + theme);
        }
        step(30, () -> dream(mc, 2, 0));
        for (int i = 0; i < 420; i++) {
            int n = i;
            step(1, () -> {
                if (com.iamababymod.client.SleepyClient.demoJumpTime() && n < 330) {
                    mc.keyboardHandler.keyPress(mc.getWindow().getWindow(), 32, 0, 1, 0);
                }
            });
            if (i % 30 == 29) {
                step(1, () -> Screenshot.grab(mc.gameDirectory, "58_sheep_" + (n / 30 + 10) + ".png", mc.getMainRenderTarget(), m -> {}));
            }
        }
        server(mc, (n, p) -> p.stopSleepInBed(true, true));
        step(40, () -> {});
        step(5, () -> mc.setScreen(null));
        cmd(mc, "time set 6000", "tp @e[type=iamababymod:nanny] 0 -200 300", "kill @e[type=iamababymod:nanny]", "tp @s 0.5 -60 0.5 0 5", "clear @s");
        // Колготки
        fov(mc, 45);
        face(mc, CameraType.THIRD_PERSON_FRONT);
        String[] looks = {"", "hearts", "stars", "bunny", "kitty", "dino", "octopus"};
        for (int i = 0; i < looks.length; i++) {
            String look = looks[i];
            int colour = new int[] {-1, 0xF38BAA, 0x3AB3DA, -1, -1, -1, -1}[i];
            step(6, () -> mc.getSingleplayerServer().execute(() -> {
                var stack = new net.minecraft.world.item.ItemStack(MyMod.TIGHTS.get());
                for (var pattern : com.iamababymod.diaper.DiaperDesign.Pattern.values()) {
                    if (pattern.isHero() && pattern.getSerializedName().equals(look)) {
                        com.iamababymod.diaper.DiaperDesign.withLook(stack, -1, pattern);
                    }
                }
                if (colour != -1) {
                    com.iamababymod.diaper.DiaperDesign.withColor(stack, colour);
                }
                mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst().getData(MyMod.DIAPER_DATA).tights = stack;
                DiaperLogic.sync(mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst());
            }));
            step(6, () -> {});
            shot(mc, "59_tights_" + i + "_clean");
        }
        face(mc, CameraType.FIRST_PERSON);
        fov(mc, 70);
        cmd(mc, "effect clear @s", "effect give @s iamababymod:cuddled 100", "effect give @s iamababymod:giggles 100", "effect give @s iamababymod:zoomies 100", "effect give @s iamababymod:hiccups 100", "effect give @s iamababymod:safe_zone 100", "give @s iamababymod:tights");
        step(15, () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        shot(mc, "60_effects");
        step(20, mc::stop);
    }

    private static void all(Minecraft mc, NannyEntity.Action action, NannyEntity.Mood mood) {
        step(3, () -> mc.getSingleplayerServer().execute(() -> {
            ServerPlayer p = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
            p.serverLevel().getEntitiesOfClass(NannyEntity.class, p.getBoundingBox().inflate(20)).forEach(n -> {
                n.feel(mood, 200);
                n.act(action, 200);
            });
        }));
    }

    /** Часть 6: настоящий новый мир, три деревни, в каждой должен быть домик няни. */
    private static void planVillages(Minecraft mc) {
        cmd(mc, "time set 6000", "gamerule doDaylightCycle false", "gamemode spectator");
        String only = System.getenv("DEMO_VILLAGES"); // например taiga,plains или taiga@-5696:-416
        for (String biome : only == null ? com.iamababymod.entity.NannyHouses.BIOMES : java.util.List.of(only.split(","))) {
            step(20, () -> mc.getSingleplayerServer().execute(() -> {
                ServerPlayer p = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
                var level = p.serverLevel();
                if (biome.contains("@")) {
                    String[] at = biome.split("[@:]");
                    p.teleportTo(level, Integer.parseInt(at[1]), 120, Integer.parseInt(at[2]), 0, 60);
                    return;
                }
                var village = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(net.minecraft.resources.ResourceKey.create(Registries.STRUCTURE,
                        net.minecraft.resources.ResourceLocation.withDefaultNamespace("village_" + biome)));
                var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, net.minecraft.core.HolderSet.direct(village), p.blockPosition(), 100, false);
                System.out.println("DEMO village " + biome + " " + found);
                if (found != null) {
                    p.teleportTo(level, found.getFirst().getX(), 120, found.getFirst().getZ(), 0, 60);
                }
            }));
            step(500, () -> {});
            step(20, () -> mc.getSingleplayerServer().execute(() -> {
                ServerPlayer p = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
                var level = p.serverLevel();
                for (NannyEntity n : level.getEntitiesOfClass(NannyEntity.class, p.getBoundingBox().inflate(120))) {
                    System.out.println("DEMO nanny " + biome + " at " + n.blockPosition().toShortString() + " home " + n.getRestrictCenter().toShortString());
                }
                int[] mats = {0};
                BlockPos[] house = {null};
                BlockPos.betweenClosedStream(p.blockPosition().offset(-90, -75, -90), p.blockPosition().offset(90, 40, 90)).forEach(pos -> {
                    if (level.isLoaded(pos) && level.getBlockState(pos).is(MyMod.CHANGING_MAT.get())) {
                        mats[0]++;
                        house[0] = pos.immutable();
                    }
                });
                System.out.println("DEMO house " + biome + " mats " + mats[0] + " at " + house[0]);
                if (house[0] != null) {
                    p.teleportTo(level, house[0].getX() - 17, house[0].getY() + 13, house[0].getZ() - 17, -45, 28);
                }
            }));
            step(60, () -> {});
            shot(mc, "61_village_" + biome.replaceAll("@.*", "") + "_clean");
        }
        step(20, mc::stop);
    }

    /** Часть 7: колготки на холоде, погоня, тётя Кетер, новая одежда, подушка и мишка в снах. */
    private static void planCold(Minecraft mc) {
        cmd(mc, "time set 6000", "gamerule doDaylightCycle false", "gamemode survival", "fillbiome -24 -64 -24 24 -52 24 minecraft:taiga", "tp @s 0.5 -60 0.5 0 5",
                "summon iamababymod:nanny 2 -60 3 {Style:\"classic\"}");
        step(40, () -> {});
        server(mc, (n, p) -> {
            for (int i = 0; i < 4; i++) {
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CAKE));
                n.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
            }
        });
        cmd(mc, "clear @s");
        server(mc, (n, p) -> n.askTights(p));
        step(70, () -> {});
        shot(mc, "70_tights_ask_nanny");
        step(5, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        server(mc, (n, p) -> n.playForTest(p, "tights_away"));
        step(1, () -> mc.setScreen(null));
        step(1, () -> mc.options.keySprint.setDown(true));
        step(1, () -> mc.options.keyUp.setDown(true));
        frames(mc, "71_chase", 6, 12);
        step(1, () -> mc.options.keyUp.setDown(false));
        step(1, () -> mc.options.keySprint.setDown(false));
        until(mc, "caught", 320, n -> com.iamababymod.diaper.TightsLogic.wears(mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst()));
        step(15, () -> {});
        shot(mc, "72_caught_nanny");
        face(mc, CameraType.FIRST_PERSON);
        step(15, () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        shot(mc, "73_slot");
        step(5, () -> mc.setScreen(null));
        // Подушка и угол
        cmd(mc, "tp @s 0.5 -60 0.5 0 5", "fill -2 -60 -3 -2 -58 3 oak_planks", "fill -2 -60 3 3 -58 3 oak_planks", "tp @e[type=iamababymod:nanny] 1.5 -60 -1.5");
        step(20, () -> {});
        for (int i = 0; i < 2; i++) {
            server(mc, (n, p) -> {
                n.invulnerableTime = 0;
                n.hurt(p.damageSources().playerAttack(p), 1);
            });
        }
        face(mc, CameraType.THIRD_PERSON_BACK);
        frames(mc, "74_bonk", 5, 6);
        step(60, () -> {});
        shot(mc, "75_corner_nanny");
        server(mc, (n, p) -> n.stopScolding());
        face(mc, CameraType.FIRST_PERSON);
        // Тётя Кетер
        cmd(mc, "fill -2 -60 -3 3 -58 3 air", "tp @s 0.5 -60 0.5 0 0", "tp @e[type=iamababymod:nanny] 0.5 -60 4");
        server(mc, (n, p) -> DiaperLogic.applyDiaper(p, p, new net.minecraft.world.item.ItemStack(MyMod.DIAPER.get())));
        node(mc, "keter_call");
        step(1, () -> mc.setScreen(null));
        frames(mc, "76_duet", 31, 14);
        step(80, () -> {});
        shot(mc, "77_tease_nanny");
        step(5, () -> mc.setScreen(null));
        step(360, () -> {});
        cmd(mc, "tp @e[type=iamababymod:nanny] 0 -200 300", "kill @e[type=iamababymod:nanny]", "effect clear @s", "tp @s 0.5 -60 0.5 0 5");
        // Одежда
        fov(mc, 45);
        String[][] looks = {{"", "bunny", "dino", "clouds"}};
        for (int i = 0; i < 4; i++) {
            String look = looks[0][i];
            for (CameraType side : new CameraType[] {CameraType.THIRD_PERSON_FRONT, CameraType.THIRD_PERSON_BACK}) {
                face(mc, side);
                int k = i;
                step(8, () -> mc.getSingleplayerServer().execute(() -> {
                    ServerPlayer p = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
                    java.util.function.Function<net.minecraft.world.item.Item, net.minecraft.world.item.ItemStack> make = item -> {
                        var stack = new net.minecraft.world.item.ItemStack(item);
                        for (var pattern : com.iamababymod.diaper.DiaperDesign.Pattern.values()) {
                            if (pattern.isHero() && pattern.getSerializedName().equals(look)) {
                                com.iamababymod.diaper.DiaperDesign.withLook(stack, -1, pattern);
                            }
                        }
                        return k == 0 ? com.iamababymod.diaper.DiaperDesign.withColor(stack, 0xFED83D) : stack;
                    };
                    p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, make.apply(MyMod.WARM_HAT.get()));
                    p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, k % 2 == 0 ? make.apply(MyMod.SUNDRESS.get()) : net.minecraft.world.item.ItemStack.EMPTY);
                    p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, k % 2 == 1 ? make.apply(MyMod.OVERALLS.get()) : net.minecraft.world.item.ItemStack.EMPTY);
                }));
                step(10, () -> {});
                shot(mc, "78_clothes_" + i + (side == CameraType.THIRD_PERSON_FRONT ? "_front" : "_back") + "_clean");
            }
        }
        face(mc, CameraType.FIRST_PERSON);
        fov(mc, 70);
        // Мишка в снах
        cmd(mc, "time set 14000", "setblock 0 -60 4 pink_bed[facing=south,part=foot]", "setblock 0 -60 5 pink_bed[facing=south,part=head]", "setblock 1 -60 5 iamababymod:teddy_bear", "tp @s 0.5 -60 2.5");
        step(20, () -> mc.getSingleplayerServer().execute(() -> mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst().startSleepInBed(new BlockPos(0, -60, 5))));
        step(40, () -> mc.getSingleplayerServer().execute(() -> {
            DiaperData d = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst().getData(MyMod.DIAPER_DATA);
            d.calm = 100;
            d.dreamTicks = 6000;
        }));
        step(30, () -> dream(mc, 1, 0));
        step(4, () -> mc.getSingleplayerServer().execute(() -> mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst().getData(MyMod.DIAPER_DATA).dreamTicks = 6000));
        for (int theme = 0; theme < 5; theme++) {
            int th = theme;
            step(70, () -> dream(mc, 1, th));
            shot(mc, "79_teddy_dream_" + theme);
        }
        step(30, () -> dream(mc, 2, 0));
        for (int i = 0; i < 300; i++) {
            int n = i;
            step(1, () -> {
                if (com.iamababymod.client.SleepyClient.demoJumpTime() && n < 240) {
                    mc.keyboardHandler.keyPress(mc.getWindow().getWindow(), 32, 0, 1, 0);
                }
            });
            if (i % 30 == 29) {
                step(1, () -> Screenshot.grab(mc.gameDirectory, "80_teddy_sheep_" + (n / 30 + 10) + ".png", mc.getMainRenderTarget(), m -> {}));
            }
        }
        step(1, () -> System.out.println("DEMO asleep before Q " + mc.player.isSleeping()));
        step(20, () -> mc.keyboardHandler.keyPress(mc.getWindow().getWindow(), 81, 0, 1, 0));
        step(1, () -> System.out.println("DEMO Q woke " + !mc.player.isSleeping()));
        step(20, mc::stop);
    }

    private static void planMat(Minecraft mc) {
        cmd(mc, "time set 6000", "fill -1 -60 2 1 -58 6 air", "kill @e[type=item]", "tp @e[type=iamababymod:nanny] 6 -60 -8", "tp @s 0.5 -60 0.5 0 40", "setblock 0 -60 2 iamababymod:changing_mat[facing=south]", "give @s iamababymod:diaper_pack");
        server(mc, (n, p) -> com.iamababymod.diaper.MatLogic.start(p, new BlockPos(0, -60, 2), 9));
        step(15, () -> {});
        for (int i = 0; i < 4; i++) {
            step(14, () -> {});
            shot(mc, "88_mat_" + i);
        }
        step(90, () -> {});
        step(1, () -> System.out.println("DEMO after mat worn=" + mc.player.getData(MyMod.DIAPER_DATA).worn + " camera=" + mc.options.getCameraType()));
    }

    private static void dream(Minecraft mc, int kind, int theme) {
        DiaperData d = mc.player.getData(MyMod.DIAPER_DATA);
        d.dream = kind;
        d.theme = theme;
    }

    /** Тридцатая часть, DEMO_PART=30: овечка прыгает, теряет три сердечка, отдыхает и бежит снова. */
    private static void planSheep(Minecraft mc) {
        cmd(mc, "time set 14000", "gamemode survival", "kill @e[type=!player]", "setblock 0 -60 4 pink_bed[facing=south,part=foot]", "setblock 0 -60 5 pink_bed[facing=south,part=head]", "setblock 1 -60 5 iamababymod:teddy_bear", "tp @s 0.5 -60 2.5");
        server(mc, (n, p) -> p.startSleepInBed(new BlockPos(0, -60, 5)));
        step(40, () -> mc.getSingleplayerServer().execute(() -> {
            DiaperData d = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst().getData(MyMod.DIAPER_DATA);
            d.calm = 100;
            d.dreamTicks = 6000;
        }));
        step(30, () -> dream(mc, 2, 0));
        step(4, () -> mc.getSingleplayerServer().execute(() -> mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst().getData(MyMod.DIAPER_DATA).dreamTicks = 6000));
        for (int i = 0; i < 640; i++) {
            int n = i;
            if (n == 90) {
                step(1, com.iamababymod.client.SleepyClient::demoTopSpeed);
            }
            step(1, () -> { // сначала играем, потом ловим все заборчики, отдыхаем и начинаем снова
                if (com.iamababymod.client.SleepyClient.demoJumpTime() && (n < 420 || n > 560) || n == 540) {
                    mc.keyboardHandler.keyPress(mc.getWindow().getWindow(), 32, 0, 1, 0);
                }
            });
            if (i % 20 == 19) {
                step(1, () -> Screenshot.grab(mc.gameDirectory, "300_sheep_" + (n / 20 + 10) + ".png", mc.getMainRenderTarget(), m -> {}));
            }
        }
        step(20, mc::stop);
    }

    /** Тридцать первая часть, DEMO_PART=31: прорезыватели в руке и у ротика, первый зубик, няня радуется, каталог. */
    private static void planTeether(Minecraft mc) {
        cmd(mc, "time set 6000", "gamemode creative", "kill @e[type=!player]", "clear @s", "tp @s 0.5 -60 0.5 0 0", "summon iamababymod:nanny -1.6 -60 -0.4 {NoAI:1b}",
                "give @s iamababymod:teether[iamababymod:design=bunny]", "give @s iamababymod:teether", "give @s iamababymod:teether[dyed_color=15961002]", "give @s iamababymod:teether[dyed_color=3847130]",
                "give @s iamababymod:teether[iamababymod:design=whale]", "give @s iamababymod:teether[iamababymod:design=dino]", "give @s iamababymod:teether[iamababymod:design=unicorn]", "give @s iamababymod:teether[iamababymod:design=octopus]");
        step(40, () -> mc.player.getInventory().selected = 0);
        shot(mc, "310_hand");
        step(5, () -> mc.options.keyUse.setDown(true));
        step(20, () -> {});
        shot(mc, "311_chew");
        face(mc, CameraType.THIRD_PERSON_FRONT);
        step(10, () -> {});
        shot(mc, "312_chew_front");
        for (int i = 0; i < 8; i++) {
            step(20, () -> {});
            shot(mc, "313_nanny_tooth_" + i);
        }
        step(1, () -> mc.options.keyUse.setDown(false));
        face(mc, CameraType.FIRST_PERSON);
        step(20, mc::stop);
    }

    /** Тридцать вторая часть, DEMO_PART=32: Мила говорит в чате, что вышла новая версия (адрес проверки в gradle.properties). */
    /** Тридцать третья часть, DEMO_PART=33: мелок, карандаш, фломастер и краски разной толщины, в листочке, на холодильнике, на подгузнике и в дневнике. */
    private static void planTools(Minecraft mc) {
        cmd(mc, "time set 6000", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamemode survival", "clear @s", "kill @e[type=!player]", "tp @s 0.5 -60 0.5 0 10",
                "give @s iamababymod:diary", "give @s iamababymod:crayons", "give @s minecraft:paper 4");
        step(10, () -> mc.setScreen(new com.iamababymod.client.DrawScreen(null)));
        int[][] rows = {{1, 1}, {0, 4}, {2, 11}, {3, 13}};
        for (int r = 0; r < rows.length; r++) {
            for (int w = 0; w < 4; w++) {
                int medium = rows[r][0], color = rows[r][1], width = new int[] {1, 2, 3, 5}[w], x = 2 + w * 5 + w / 3, y = 1 + r * 6;
                step(1, () -> {
                    var screen = (com.iamababymod.client.DrawScreen) mc.screen;
                    int cell = Math.clamp((screen.height - 54) / 24, 5, 14), left = (screen.width - cell * 24) / 2, top = (screen.height - cell * 24) / 2 + 4;
                    screen.mouseClicked(left - 58 + color % 2 * 24 + 3, top + color / 2 * (cell * 3) + 3, 0);
                    screen.take(medium, width);
                    double c = cell, px = left + (x + 0.5) * c, py = top + (y + 0.5) * c;
                    screen.mouseClicked(px, py, 0);
                    screen.mouseDragged(px + c, py + 2 * c, 0, 0, 0);
                    screen.mouseDragged(px, py + 3 * c, 0, 0, 0);
                    screen.mouseReleased(px, py + 3 * c, 0);
                    kept = screen.cellsForTest();
                });
            }
        }
        shot(mc, "330_draw");
        step(2, () -> mc.setScreen(new com.iamababymod.client.DrawScreen(new com.iamababymod.diaper.Drawing(com.iamababymod.diaper.Drawing.HOUSE, "Старый рисунок"))));
        shot(mc, "330_old");
        step(2, () -> mc.setScreen(null));
        cmd(mc, "setblock 0 -60 3 iamababymod:fridge[half=lower]", "setblock 0 -59 3 iamababymod:fridge[half=upper]", "tp @s 0.5 -60 1.4 0 0");
        server(mc, (n, p) -> {
            for (int dy = 0; dy < 2; dy++) {
                if (p.serverLevel().getBlockEntity(new net.minecraft.core.BlockPos(0, -60 + dy, 3)) instanceof com.iamababymod.block.FridgeBlock.Entity fridge) {
                    fridge.drawings.add(new com.iamababymod.diaper.Drawing(kept, "Jenny"));
                    fridge.drawings.add(new com.iamababymod.diaper.Drawing(com.iamababymod.diaper.Drawing.HOUSE, "Jenny"));
                    fridge.setChanged();
                    p.serverLevel().sendBlockUpdated(fridge.getBlockPos(), fridge.getBlockState(), fridge.getBlockState(), 3);
                }
            }
        });
        step(20, () -> {});
        shot(mc, "331_fridge");
        cmd(mc, "setblock 0 -60 3 air", "setblock 0 -59 3 air", "kill @e[type=item]");
        fov(mc, 34);
        server(mc, (n, p) -> {
            var d = com.iamababymod.diaper.DiaperLogic.data(p);
            d.worn = true;
            d.art = kept;
            com.iamababymod.diaper.DiaperLogic.sync(p);
        });
        step(60, () -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
        shot(mc, "332_diaper");
        fov(mc, 70);
        step(2, () -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
        server(mc, (n, p) -> com.iamababymod.diaper.Diary.open(p));
        String[] tools = {"pencil", "crayon", "marker"};
        for (int t = 0; t < 3; t++) {
            for (int w = 0; w < 4; w++) {
                int tool = t, wide = w;
                step(t + w == 0 ? 10 : 1, () -> {
                    var screen = (com.iamababymod.client.DiaryScreen) mc.screen;
                    screen.widthForTest(tools[tool], wide + 1);
                    int x = 12 + tool * 45, y = 22 + wide * 17;
                    screen.showForTest(6, tools[tool], new int[] {11, 4, 8}[tool], new int[] {x, y, x + 12, y + 8, x + 28, y});
                });
            }
        }
        shot(mc, "333_diary");
        step(10, mc::stop);
    }

    private static String kept = com.iamababymod.diaper.Drawing.HOUSE;

    private static void planNews(Minecraft mc) {
        step(160, () -> {});
        shot(mc, "320_nanny_news");
        step(20, mc::stop);
    }

    /** Тридцать четвёртая часть, DEMO_PART=34: няня зовёт показать рисунок, экран отправки, ответ сайта (адрес пробного сервера в JAVA_TOOL_OPTIONS: -Diamababymod.site=http://127.0.0.1:8138). */
    private static void planShare(Minecraft mc) {
        cmd(mc, "time set 6000", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamemode survival", "clear @s", "kill @e[type=!player]", "tp @s 0.5 -60 0.5 0 10", "summon iamababymod:nanny 0.5 -60 2.5 {Style:\"classic\"}");
        step(20, () -> {});
        server(mc, (n, p) -> {
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new com.iamababymod.diaper.Drawing(com.iamababymod.diaper.Drawing.HOUSE.replace('e', 'u').replace('i', 'I'), p.getGameProfile().getName()).stack());
            n.interact(p, net.minecraft.world.InteractionHand.MAIN_HAND);
        });
        step(160, () -> {});
        shot(mc, "340_ask");
        server(mc, (n, p) -> n.onButton(p, "answer", 1));
        step(25, () -> {});
        shot(mc, "341_share");
        step(1, () -> ((com.iamababymod.client.ShareScreen) mc.screen).writeForTest("Стёпа", "Привет, няня! Это наш дом, а внутри живёт кот.\nОн спит, поэтому его не видно."));
        shot(mc, "341_written");
        step(1, () -> ((com.iamababymod.client.ShareScreen) mc.screen).sendForTest());
        step(100, () -> System.out.println("DEMO share " + ((com.iamababymod.client.ShareScreen) mc.screen).stateForTest()));
        shot(mc, "342_sent");
        step(10, mc::stop);
    }

    /** Тридцать пятая часть, DEMO_PART=35: божественная кара, загородка без крышки, домик с дверью, лодка, поводок, побои и оба вопроса. */
    private static void planSafety(Minecraft mc) {
        cmd(mc, "time set 6000", "gamerule doDaylightCycle false", "gamerule doWeatherCycle false", "gamerule sendCommandFeedback false", "gamerule doTileDrops true", "gamemode survival", "tp @s 0.5 -59 -1.5 0 12", "setblock 0 -60 -2 stone");
        cmd(mc, "summon iamababymod:nanny 7.5 -60 9.5"); // здесь её дом
        step(20, () -> {});
        // Клетка из прутьев с крышкой, снаружи 5 на 5; рядом чужая стенка и сундук. Ждём честную минуту
        cmd(mc, "fill -2 -60 3 2 -58 7 iron_bars hollow", "fill -1 -60 4 1 -58 6 air", "fill -2 -57 3 2 -57 7 oak_planks", "fill -4 -60 3 -4 -57 7 bricks", "setblock 0 -60 7 chest", "item replace block 0 -60 7 container.0 with diamond 5");
        cmd(mc, "tp @e[type=iamababymod:nanny] 0.5 -60 5.5");
        quiet(mc);
        shot(mc, "351_cage_clean");
        until(mc, "a minute passed", 1500, n -> n.safety().state().startsWith("заперта 1100"));
        step(45, () -> {});
        for (int i = 0; i < 130; i++) {
            String file = String.format("352_kara_nanny_%03d.png", i);
            step(1, () -> {
                mc.setScreen(null);
                Screenshot.grab(mc.gameDirectory, file, mc.getMainRenderTarget(), m -> {});
            });
        }
        until(mc, "punishes", 100, n -> n.level().getBlockState(new BlockPos(0, -57, 5)).isAir());
        step(30, () -> {});
        quiet(mc);
        shot(mc, "353_free_nanny");
        report(mc, "after kara", new BlockPos(0, -60, 7), new BlockPos(-4, -59, 5), new BlockPos(0, -61, 5), new BlockPos(2, -59, 5), new BlockPos(0, -60, 3), new BlockPos(-2, -57, 3));
        // Спросить, что это было
        step(60, () -> {}); // сначала сама подбежит поздороваться
        quiet(mc);
        talk(mc);
        server(mc, (n, p) -> n.onButton(p, "skip", 0));
        step(15, () -> {});
        shot(mc, "354_topics_nanny");
        press(mc, "dlg.iamababymod.kara.q");
        step(100, () -> {});
        shot(mc, "355_kara_answer_nanny");
        server(mc, (n, p) -> System.out.println("DEMO kara again " + n.opensForTest(p, com.iamababymod.entity.NannyDialog.NODES.get("kara"))));
        // Загородка без крышки
        quiet(mc);
        cmd(mc, "fill -5 -60 2 5 -56 8 air", "kill @e[type=item]", "fill -2 -60 3 2 -59 7 iron_bars", "fill -1 -60 4 1 -59 6 air", "tp @s 0.5 -57 -1.5 0 25", "tp @e[type=iamababymod:nanny] 0.5 -60 5.5");
        quiet(mc);
        shot(mc, "356_pen_clean");
        server(mc, (n, p) -> n.safety().hurry());
        until(mc, "leaves pen", 150, n -> n.getZ() > 8);
        step(1, () -> mc.setScreen(null));
        shot(mc, "357_pen_left_nanny");
        report(mc, "pen", new BlockPos(0, -60, 3), new BlockPos(2, -59, 5), new BlockPos(-2, -60, 5));
        // Крошечный домик с деревянной дверью
        quiet(mc);
        cmd(mc, "fill -2 -60 3 2 -56 7 air", "fill -2 -60 3 2 -57 7 oak_planks hollow", "fill -2 -61 3 2 -61 7 grass_block", "fill -1 -60 4 1 -58 6 air", "setblock 0 -60 3 oak_door[facing=south,half=lower]", "setblock 0 -59 3 oak_door[facing=south,half=upper]",
                "setblock -1 -59 3 glass", "setblock 1 -59 3 glass", "tp @e[type=iamababymod:nanny] 0.5 -60 5.5");
        server(mc, (n, p) -> n.safety().hurry());
        step(60, () -> {});
        quiet(mc);
        step(60, () -> {});
        quiet(mc);
        shot(mc, "358_house_clean");
        report(mc, "house", new BlockPos(0, -60, 3), new BlockPos(0, -57, 5), new BlockPos(2, -59, 5), new BlockPos(-1, -59, 3));
        // Лодка, вагонетка и поводок
        cmd(mc, "fill -2 -60 3 2 -56 7 air", "kill @e[type=item]", "tp @s 0.5 -60 0.5 0 15", "tp @e[type=iamababymod:nanny] 0.5 -60 3.5");
        quiet(mc);
        server(mc, (n, p) -> {
            var boat = net.minecraft.world.entity.EntityType.BOAT.create(p.serverLevel());
            boat.moveTo(n.getX(), n.getY(), n.getZ(), 90, 0);
            p.serverLevel().addFreshEntity(boat);
            System.out.println("DEMO forced into boat " + n.startRiding(boat, true));
        });
        step(30, () -> {});
        shot(mc, "359_boat_nanny");
        server(mc, (n, p) -> System.out.println("DEMO riding " + n.isPassenger()));
        cmd(mc, "kill @e[type=boat]", "item replace entity @s weapon.mainhand with lead");
        step(200, () -> {});
        quiet(mc);
        cmd(mc, "tp @e[type=iamababymod:nanny] 0.5 -60 3.0");
        interact(mc);
        step(10, () -> {});
        shot(mc, "360_lead_nanny");
        server(mc, (n, p) -> System.out.println("DEMO leashed " + n.isLeashed() + " leads " + p.getMainHandItem().getCount()));
        // Урон ни от кого
        cmd(mc, "clear @s", "damage @e[type=iamababymod:nanny,limit=1] 100");
        step(1, () -> mc.setScreen(null));
        shot(mc, "361_hurt_nanny");
        server(mc, (n, p) -> System.out.println("DEMO after 100 damage alive " + n.isAlive() + " " + n.getHealth() + " at " + n.position()));
        // Команда /kill и вопрос другой няне
        cmd(mc, "kill @e[type=iamababymod:nanny]");
        step(30, () -> {});
        cmd(mc, "summon iamababymod:nanny 0.5 -60 3.0");
        step(10, () -> {});
        server(mc, (n, p) -> {
            for (int i = 0; i < 2; i++) {
                p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CAKE));
                p.interactOn(n, net.minecraft.world.InteractionHand.MAIN_HAND);
            }
        });
        quiet(mc);
        cmd(mc, "tp @e[type=iamababymod:nanny] 0.5 -60 3.0");
        talk(mc);
        server(mc, (n, p) -> n.onButton(p, "skip", 0)); // иногда няня начинает со своего вопроса
        step(15, () -> {});
        shot(mc, "362_topics_nanny");
        press(mc, "dlg.iamababymod.unkillable.q");
        step(120, () -> {});
        shot(mc, "363_unkillable_answer_nanny");
        step(20, mc::stop);
    }

    /** Закрыть разговор, чтобы окно не заслоняло кадр. */
    private static void quiet(Minecraft mc) {
        server(mc, (n, p) -> n.closeTalks());
        step(3, () -> mc.setScreen(null));
    }

    private static void interact(Minecraft mc) {
        step(12, () -> mc.level.getEntitiesOfClass(NannyEntity.class, mc.player.getBoundingBox().inflate(6)).stream().findFirst()
                .ifPresentOrElse(n -> mc.gameMode.interact(mc.player, n, net.minecraft.world.InteractionHand.MAIN_HAND), () -> System.out.println("DEMO no nanny near")));
    }

    /** Подойти и заговорить, как обычный игрок. */
    private static void talk(Minecraft mc) {
        cmd(mc, "clear @s"); // с бутылочкой в руке разговор не откроется
        server(mc, (n, p) -> {
            var at = n.position();
            p.teleportTo(p.serverLevel(), at.x, at.y, at.z - 2, 0, 10);
        });
        step(15, () -> {});
        interact(mc);
        step(30, () -> {});
    }

    private static void report(Minecraft mc, String name, BlockPos... spots) {
        server(mc, (n, p) -> System.out.println("DEMO " + name + ": nanny " + n.position() + ", " + java.util.Arrays.stream(spots)
                .map(b -> b.toShortString() + " " + p.level().getBlockState(b).getBlock().getDescriptionId()).toList()));
    }

    private static void plan(Minecraft mc) {
        if ("35".equals(System.getenv("DEMO_PART"))) {
            planSafety(mc);
            return;
        }
        if ("34".equals(System.getenv("DEMO_PART"))) {
            planShare(mc);
            return;
        }
        if ("33".equals(System.getenv("DEMO_PART"))) {
            planTools(mc);
            return;
        }
        if ("32".equals(System.getenv("DEMO_PART"))) {
            planNews(mc);
            return;
        }
        if ("31".equals(System.getenv("DEMO_PART"))) {
            planTeether(mc);
            return;
        }
        if ("30".equals(System.getenv("DEMO_PART"))) {
            planSheep(mc);
            return;
        }
        if ("2".equals(System.getenv("DEMO_PART"))) {
            planCloseUp(mc);
            return;
        }
        if ("5".equals(System.getenv("DEMO_PART"))) {
            planSisters(mc);
            return;
        }
        if ("7".equals(System.getenv("DEMO_PART"))) {
            planCold(mc);
            return;
        }
        if ("13".equals(System.getenv("DEMO_PART"))) {
            planWeather(mc);
            return;
        }
        if ("16".equals(System.getenv("DEMO_PART"))) {
            planDolls(mc);
            return;
        }
        if ("30".equals(System.getenv("DEMO_PART"))) {
            planVoice(mc);
            return;
        }
        if ("29".equals(System.getenv("DEMO_PART"))) {
            planNaughty(mc);
            return;
        }
        if ("28".equals(System.getenv("DEMO_PART"))) {
            planPortraits(mc);
            return;
        }
        if ("27".equals(System.getenv("DEMO_PART"))) {
            planBattle(mc);
            return;
        }
        if ("26".equals(System.getenv("DEMO_PART"))) {
            planMods(mc);
            return;
        }
        if ("25".equals(System.getenv("DEMO_PART"))) {
            planTv(mc);
            return;
        }
        if ("24".equals(System.getenv("DEMO_PART"))) {
            planNotebook(mc);
            return;
        }
        if ("23".equals(System.getenv("DEMO_PART"))) {
            planEyes(mc);
            return;
        }
        if ("22".equals(System.getenv("DEMO_PART"))) {
            planArms(mc);
            return;
        }
        if ("21".equals(System.getenv("DEMO_PART"))) {
            planSwaddles(mc);
            return;
        }
        if ("20".equals(System.getenv("DEMO_PART"))) {
            planDiapers(mc);
            return;
        }
        if ("19".equals(System.getenv("DEMO_PART"))) {
            planDiary(mc);
            return;
        }
        if ("18".equals(System.getenv("DEMO_PART"))) {
            planRoutine(mc);
            return;
        }
        if ("17".equals(System.getenv("DEMO_PART"))) {
            planDreams(mc);
            return;
        }
        if ("15".equals(System.getenv("DEMO_PART"))) {
            planErrands(mc);
            return;
        }
        if ("14".equals(System.getenv("DEMO_PART"))) {
            planFort(mc);
            return;
        }
        if ("12".equals(System.getenv("DEMO_PART"))) {
            planParty(mc);
            return;
        }
        if ("11".equals(System.getenv("DEMO_PART"))) {
            planPlay(mc);
            return;
        }
        if ("10".equals(System.getenv("DEMO_PART"))) {
            planStroller(mc);
            return;
        }
        if ("9".equals(System.getenv("DEMO_PART"))) {
            planRocker(mc);
            return;
        }
        if ("8".equals(System.getenv("DEMO_PART"))) {
            planNursery(mc);
            return;
        }
        if ("6".equals(System.getenv("DEMO_PART"))) {
            planVillages(mc);
            return;
        }
        if ("4".equals(System.getenv("DEMO_PART"))) {
            cmd(mc, "time set 6000", "gamemode survival", "tp @s 0.5 -60 0.5 0 40");
            planMat(mc);
            step(20, mc::stop);
            return;
        }
        if ("3".equals(System.getenv("DEMO_PART"))) {
            planNight(mc);
            return;
        }
        cmd(mc, "time set 6000", "gamerule doDaylightCycle false", "gamerule doImmediateRespawn true", "tp @s 0.5 -60 0.5 0 5", "gamemode survival");
        // Десять нянь в ряд, спереди и сзади
        String[] styles = {"classic", "sunny", "sakura", "ginger", "chestnut", "maid", "scholar", "moon", "honey", "keter"};
        for (int side = 0; side < 2; side++) {
            for (int i = 0; i < 10; i++) {
                cmd(mc, "summon iamababymod:nanny " + (4.0 - i % 5 * 1.6) + " " + (i < 5 ? "-60 5" : "-60 5") + " {NoAI:1b,Silent:1b,Style:\"" + styles[i] + "\",Rotation:[" + (side == 0 ? 180 : 0) + "f,0f]}");
                if (i % 5 == 4) {
                    step(10, () -> {});
                    fov(mc, 60);
                    shot(mc, "31_looks_" + side + "_" + i / 5 + "_clean");
                    cmd(mc, "tp @e[type=iamababymod:nanny] 0 -200 300", "kill @e[type=iamababymod:nanny]");
                }
            }
        }
        // Пачки с персонажами
        String[] heroes = {"bunny", "kitty", "panda", "penguin", "whale", "unicorn", "dino", "astro", "strawberry", "octopus"};
        cmd(mc, "fill -2 -60 4 2 -60 4 smooth_quartz");
        for (int i = 0; i < 10; i++) {
            cmd(mc, "setblock " + (2 - i % 5) + " " + (i < 5 ? "-60 3" : "-59 4") + " iamababymod:diaper_pack[facing=north]{count:8,design:\"" + heroes[i] + "\"}");
        }
        step(10, () -> {});
        fov(mc, 45);
        cmd(mc, "tp @s 0.5 -60 0.0 0 12");
        shot(mc, "32_packs_clean");
        cmd(mc, "fill -3 -60 3 3 -58 5 air", "kill @e[type=item]");
        // Каталог и вкладка
        step(3, () -> mc.player.getInventory().selected = 0);
        cmd(mc, "item replace entity @s hotbar.0 with iamababymod:catalog");
        use(mc);
        step(10, () -> {});
        shot(mc, "33_catalog");
        step(5, () -> mc.setScreen(null));
        cmd(mc, "gamemode creative");
        step(20, () -> mc.setScreen(new CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), false)));
        step(10, () -> {
            var screen = (CreativeModeInventoryScreen) mc.screen;
            try {
                var select = CreativeModeInventoryScreen.class.getDeclaredMethod("selectTab", net.minecraft.world.item.CreativeModeTab.class);
                select.setAccessible(true);
                select.invoke(screen, net.minecraft.world.item.CreativeModeTabs.searchTab());
                for (var c : screen.children()) {
                    if (c instanceof net.minecraft.client.gui.components.EditBox box) {
                        box.setValue("");
                        for (char ch : "подгуз".toCharArray()) screen.charTyped(ch, 0);
                        System.out.println("DEMO search '" + box.getValue() + "' items " + screen.getMenu().items.size());
                    }
                }
            } catch (ReflectiveOperationException e) {
                System.out.println("DEMO search " + e);
            }
        });
        shot(mc, "34_search");
        step(5, () -> mc.player.closeContainer());
        cmd(mc, "gamemode survival");
        // Одежда, погремушка и мишка
        for (String hero : new String[] {"kitty", "whale"}) {
            cmd(mc, "clear @s", "diaper remove");
            cmd(mc, "item replace entity @s hotbar.0 with iamababymod:diaper[iamababymod:design=\"" + hero + "\"]");
            use(mc);
            cmd(mc, "item replace entity @s hotbar.0 with iamababymod:pacifier[iamababymod:design=\"" + hero + "\"]");
            use(mc);
            fov(mc, 32);
            face(mc, CameraType.THIRD_PERSON_FRONT);
            shot(mc, "35_worn_" + hero + "_clean");
            cmd(mc, "item replace entity @s armor.chest with iamababymod:bodysuit[iamababymod:design=\"" + hero + "\"]", "item replace entity @s armor.legs with iamababymod:tutu[iamababymod:design=\"" + hero + "\"]",
                    "item replace entity @s hotbar.0 with iamababymod:rattle[iamababymod:design=\"" + hero + "\"]");
            step(10, () -> {});
            shot(mc, "36_outfit_" + hero + "_front_clean");
            face(mc, CameraType.THIRD_PERSON_BACK);
            shot(mc, "36_outfit_" + hero + "_back_clean");
        }
        face(mc, CameraType.FIRST_PERSON);
        fov(mc, 70);
        cmd(mc, "clear @s", "diaper remove", "item replace entity @s hotbar.0 with iamababymod:teddy_bear");
        shot(mc, "37_teddy_hand");
        step(2, () -> mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND));
        shot(mc, "38_teddy_squeezed");
        // Няня: разговор, характер, лавка
        cmd(mc, "clear @s", "effect clear @s", "summon iamababymod:nanny 0.5 -60 8.5");
        until(mc, "greets", 400, n -> n.getAction() == NannyEntity.Action.WAVE || n.getAction() == NannyEntity.Action.TALK);
        step(100, () -> {});
        shot(mc, "40_talk");
        press(mc, "nanny.iamababymod.button.shop");
        step(20, () -> {});
        shot(mc, "43_shop");
        step(20, () -> mc.player.closeContainer());
        step(20, () -> {});
        shot(mc, "44_after_shop");
        press(mc, "nanny.iamababymod.button.bye");
        step(20, () -> mc.setScreen(null));
        // Анимации
        fov(mc, 50);
        server(mc, (n, p) -> n.feel(NannyEntity.Mood.SURPRISED, 60));
        shot(mc, "45_surprised_clean");
        cmd(mc, "tp @s 0.5 -60 0.5 0 0");
        step(40, () -> {});
        server(mc, (n, p) -> {
            n.teleportTo(p.getX(), p.getY(), p.getZ() + 1.1);
            n.setYRot(180);
            n.pat(p);
        });
        face(mc, CameraType.THIRD_PERSON_BACK);
        shot(mc, "46_pat_clean");
        face(mc, CameraType.FIRST_PERSON);
        step(40, () -> {});
        // Катана
        cmd(mc, "tp @s 0.5 -60 -6 0 12", "time set 14000");
        fov(mc, 70);
        cmd(mc, "summon zombie 4 -60 6 {NoAI:1b}", "summon skeleton -4 -60 6 {NoAI:1b}", "summon creeper 0 -60 9 {NoAI:1b}", "summon slime 3 -60 2 {Size:2}");
        until(mc, "draws", 100, n -> n.getAction() == NannyEntity.Action.DRAW);
        step(22, () -> {});
        shot(mc, "47_draw");
        until(mc, "slashes", 100, n -> n.getAction() == NannyEntity.Action.SLASH);
        for (int i = 0; i < 3; i++) {
            step(1, () -> Screenshot.grab(mc.gameDirectory, "48_slash_" + STEPS.size() + ".png", mc.getMainRenderTarget(), m -> {}));
        }
        until(mc, "sheathes", 200, n -> n.getAction() == NannyEntity.Action.SHEATHE);
        step(8, () -> {});
        step(9, () -> Screenshot.grab(mc.gameDirectory, "49_sheathe.png", mc.getMainRenderTarget(), m -> {}));
        step(2, () -> Screenshot.grab(mc.gameDirectory, "49_strike.png", mc.getMainRenderTarget(), m -> {}));
        until(mc, "done", 300, n -> n.getAction() == NannyEntity.Action.GIGGLE || n.getAction() == NannyEntity.Action.NONE || n.getAction() == NannyEntity.Action.TALK);
        shot(mc, "50_after_nanny");
        step(5, () -> System.out.println("DEMO enemies left " + mc.level.getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, mc.player.getBoundingBox().inflate(40)).size()));
        cmd(mc, "tp @e[type=iamababymod:nanny] 0 -200 300", "kill @e[type=iamababymod:nanny]", "kill @e[type=item]");
        // Сонливость: веки, падение, дневной сон
        cmd(mc, "time set 6000", "tp @s 0.5 -60 0.5 0 10", "give @s iamababymod:teddy_bear", "effect give @s iamababymod:drowsy 300 0");
        step(160, () -> {});
        shot(mc, "51_eyes");
        face(mc, CameraType.THIRD_PERSON_FRONT);
        step(8, () -> mc.getSingleplayerServer().execute(() -> com.iamababymod.diaper.DrowsyLogic.stumble(mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst(), true)));
        shot(mc, "52_fall_clean");
        step(30, () -> System.out.println("DEMO pose after fall " + mc.player.getPose()));
        step(5, () -> System.out.println("DEMO pose later " + mc.player.getPose()));
        face(mc, CameraType.FIRST_PERSON);
        cmd(mc, "setblock 0 -60 3 light_blue_bed[facing=south,part=foot]", "setblock 0 -60 4 light_blue_bed[facing=south,part=head]", "tp @s 0.5 -60 1.5 0 35", "gamerule doDaylightCycle true");
        step(5, () -> {
            var hit = new net.minecraft.world.phys.BlockHitResult(new net.minecraft.world.phys.Vec3(0.5, -59.5, 3.5), net.minecraft.core.Direction.UP, new BlockPos(0, -60, 3), false);
            mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
        });
        step(20, () -> {});
        shot(mc, "53_nap_a");
        press(mc, "message.iamababymod.squeeze");
        step(20, () -> {});
        shot(mc, "53_nap_b");
        step(5, () -> log(mc));
        cmd(mc, "effect clear @s");
        face(mc, CameraType.THIRD_PERSON_BACK);
        for (int i = 0; i < 3; i++) {
            step(30, () -> {});
            shot(mc, "54_toss_" + i);
        }
        face(mc, CameraType.FIRST_PERSON);
        step(1, () -> log(mc));
        step(300, () -> {});
        step(5, () -> log(mc));
        step(40, mc::stop);
    }

    private static void log(Minecraft mc) {
        ServerPlayer p = mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
        DiaperData d = p.getData(MyMod.DIAPER_DATA);
        System.out.println("DEMO sleeping=" + p.isSleeping() + " asleep=" + d.asleep + " calm=" + d.calm + " timer=" + p.getSleepTimer()
                + " clientTimer=" + mc.player.getSleepTimer() + " day=" + p.level().getDayTime());
    }
}
