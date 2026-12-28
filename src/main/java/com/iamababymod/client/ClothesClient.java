package com.iamababymod.client;

import com.iamababymod.MyMod;
import com.iamababymod.diaper.DiaperLogic;
import com.iamababymod.diaper.TightsLogic;
import com.iamababymod.entity.BlushPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Ячейки для колготок и подгузника в инвентаре и розовые щёки, когда дразнят. */
public final class ClothesClient {
    /** Над ячейкой второй руки. */
    private static final int SLOT_X = 77, SLOT_Y = 44, DIAPER_Y = 26;
    private static float blush, blushOld;
    private static int alone;

    private ClothesClient() {}

    public static void register(IEventBus game) {
        game.addListener(ClothesClient::onBackground);
        game.addListener(ClothesClient::onTooltip);
        game.addListener(ClothesClient::onClick);
        game.addListener(ClothesClient::onTick);
        game.addListener(ClothesClient::onGui);
    }

    private static boolean over(InventoryScreen screen, double x, double y, int slot) {
        double dx = x - screen.getGuiLeft() - SLOT_X, dy = y - screen.getGuiTop() - slot;
        return dx >= -1 && dx < 17 && dy >= -1 && dy < 17;
    }

    private static void onBackground(ContainerScreenEvent.Render.Background event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!(event.getContainerScreen() instanceof InventoryScreen screen) || player == null) {
            return;
        }
        slot(event, screen, SLOT_Y, TightsLogic.worn(player), "tights", TightsLogic.locked(player));
        slot(event, screen, DIAPER_Y, DiaperLogic.wornStack(player), "diaper", false);
    }

    private static void slot(ContainerScreenEvent.Render.Background event, InventoryScreen screen, int top, ItemStack worn, String name, boolean locked) {
        GuiGraphics g = event.getGuiGraphics();
        int x = screen.getGuiLeft() + SLOT_X, y = screen.getGuiTop() + top;
        g.fill(x - 1, y - 1, x + 16, y + 16, 0xFF373737); // рамка, как у обычных ячеек
        g.fill(x, y, x + 17, y + 17, 0xFFFFFFFF);
        g.fill(x, y, x + 16, y + 16, 0xFF8B8B8B);
        if (worn.isEmpty()) {
            g.blit(MyMod.id("textures/gui/" + name + "_slot.png"), x, y, 0, 0, 16, 16, 16, 16);
        } else {
            g.renderItem(worn, x, y);
            g.renderItemDecorations(Minecraft.getInstance().font, worn, x, y);
            if (locked) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                g.blit(MyMod.id("textures/gui/lock.png"), x + 9, y + 8, 0, 0, 7, 8, 7, 8);
                g.pose().popPose();
            }
        }
        if (over(screen, event.getMouseX(), event.getMouseY(), top)) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 250);
            g.fill(x, y, x + 16, y + 16, 0x80FFFFFF);
            g.pose().popPose();
        }
    }

    private static void onTooltip(ScreenEvent.Render.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!(event.getScreen() instanceof InventoryScreen screen) || player == null
                || !player.inventoryMenu.getCarried().isEmpty()) {
            return;
        }
        boolean diaper = over(screen, event.getMouseX(), event.getMouseY(), DIAPER_Y);
        if (!diaper && !over(screen, event.getMouseX(), event.getMouseY(), SLOT_Y)) {
            return;
        }
        ItemStack worn = diaper ? DiaperLogic.wornStack(player) : TightsLogic.worn(player);
        List<Component> lines = new ArrayList<>();
        if (worn.isEmpty()) {
            lines.add(Component.translatable(diaper ? "item.iamababymod.diaper" : "message.iamababymod.tights_slot"));
        } else {
            lines.addAll(Screen.getTooltipFromItem(Minecraft.getInstance(), worn));
            if (!diaper && TightsLogic.locked(player)) {
                lines.add(Component.translatable("message.iamababymod.tights_locked", TightsLogic.timeLeft(player)).withStyle(ChatFormatting.LIGHT_PURPLE));
            }
        }
        event.getGuiGraphics().renderComponentTooltip(Minecraft.getInstance().font, lines, event.getMouseX(), event.getMouseY());
    }

    private static void onClick(ScreenEvent.MouseButtonPressed.Pre event) {
        if (event.getScreen() instanceof InventoryScreen screen) {
            boolean diaper = over(screen, event.getMouseX(), event.getMouseY(), DIAPER_Y);
            if (diaper || over(screen, event.getMouseX(), event.getMouseY(), SLOT_Y)) {
                PacketDistributor.sendToServer(new TightsLogic.Payload(diaper ? TightsLogic.Payload.DIAPER : TightsLogic.Payload.TIGHTS));
                event.setCanceled(true);
            }
        }
    }

    private static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        alone = BlushPayload.blushing && !(mc.screen instanceof NannyScreen) ? alone + 1 : 0;
        if (mc.player == null || alone > 300) { // разговор оборвался: сами остываем
            BlushPayload.blushing = false;
        }
        blushOld = blush;
        blush = Mth.approach(blush, BlushPayload.blushing ? 1 : 0, BlushPayload.blushing ? 0.05F : 0.025F);
    }

    /** Щёки горят: по краям всё розовеет в такт сердечку. */
    private static void onGui(RenderGuiEvent.Pre event) {
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false), now = Mth.lerp(partial, blushOld, blush);
        LocalPlayer player = Minecraft.getInstance().player;
        if (now < 0.01F || player == null) {
            return;
        }
        GuiGraphics g = event.getGuiGraphics();
        int w = g.guiWidth(), h = g.guiHeight();
        float beat = 0.85F + 0.15F * Mth.sin((player.tickCount + partial) * 0.32F);
        int pink = 0xFF7FA6, strong = (int) (now * beat * 150) << 24 | pink, none = pink;
        g.fill(0, 0, w, h, (int) (now * 34) << 24 | pink);
        g.fillGradient(0, 0, w, h / 3, strong, none);
        g.fillGradient(0, h - h * 2 / 5, w, h, none, strong);
        int steps = 24, side = w / 5;
        for (int i = 0; i < steps; i++) { // бока: щёчки
            float t = 1 - i / (float) steps;
            int a = (int) (now * beat * 120 * t * t) << 24 | pink, x0 = side * i / steps, x1 = side * (i + 1) / steps;
            g.fill(x0, 0, x1, h, a);
            g.fill(w - x1, 0, w - x0, h, a);
        }
    }
}
