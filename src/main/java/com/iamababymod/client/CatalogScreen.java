package com.iamababymod.client;

import com.iamababymod.item.Catalog;
import com.iamababymod.item.Catalog.Section;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Книжка-каталог: все предметы мода, их виды и откуда их взять. В творческом режиме по клику выдаёт предмет. */
public class CatalogScreen extends Screen {
    private static final int CELL = 20;
    private static Section section = Section.DIAPERS;

    private List<ItemStack> items = List.of();
    private ItemStack selected = ItemStack.EMPTY;
    private int left, top, panelWidth, panelHeight, columns, rows, scroll;

    public CatalogScreen() {
        super(Component.translatable("item.iamababymod.catalog"));
    }

    @Override
    protected void init() {
        panelWidth = Math.min(370, width - 10);
        panelHeight = Math.min(216, height - 10);
        left = (width - panelWidth) / 2;
        top = (height - panelHeight) / 2;
        columns = Math.max(4, (panelWidth - 150) / CELL);
        rows = (panelHeight - 56) / CELL;
        Section[] all = Section.values();
        int text = java.util.Arrays.stream(all).mapToInt(s -> font.width(s.title())).sum();
        int extra = (panelWidth - 12 - text) / all.length, x0 = left + 6;
        for (int i = 0; i < all.length; i++) {
            Section s = all[i];
            int w = font.width(s.title()) + extra;
            Button b = Button.builder(s.title(), x -> open(s)).bounds(x0, top + 20, w - 2, 18).build();
            x0 += w;
            b.active = s != section;
            addRenderableWidget(b);
        }
        items = section.items();
        if (selected.isEmpty()) {
            selected = items.getFirst();
        }
    }

    private void open(Section next) {
        section = next;
        scroll = 0;
        selected = ItemStack.EMPTY;
        rebuildWidgets();
    }

    private int gridX() {
        return left + 8;
    }

    private int gridY() {
        return top + 44;
    }

    private int maxScroll() {
        return Math.max(0, (items.size() + columns - 1) / columns - rows);
    }

    private int indexAt(double x, double y) {
        int cx = Mth.floor((x - gridX()) / CELL), cy = Mth.floor((y - gridY()) / CELL);
        int index = (cy + scroll) * columns + cx;
        return cx >= 0 && cx < columns && cy >= 0 && cy < rows && index < items.size() ? index : -1;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        int index = indexAt(x, y);
        if (index < 0) {
            return super.mouseClicked(x, y, button);
        }
        ItemStack stack = items.get(index);
        if (minecraft.player.isCreative() && ItemStack.isSameItemSameComponents(stack, selected)) {
            take(stack); // первый клик выбирает, второй кладёт в инвентарь
        }
        selected = stack;
        return true;
    }

    private void take(ItemStack stack) {
        Inventory inventory = minecraft.player.getInventory();
        int slot = inventory.getFreeSlot();
        if (slot >= 0) {
            ItemStack copy = stack.copy();
            inventory.setItem(slot, copy);
            minecraft.gameMode.handleCreativeModeItemAdd(copy, slot < 9 ? 36 + slot : slot);
        }
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        scroll = Mth.clamp(scroll - (int) Math.signum(dy), 0, maxScroll());
        return true;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.renderBackground(g, mouseX, mouseY, partial);
        g.fill(left, top, left + panelWidth, top + panelHeight, 0xF0FFF3F8);
        g.fill(left, top, left + panelWidth, top + 17, 0xFFF7A9C6);
        g.renderOutline(left, top, panelWidth, panelHeight, 0xFFD9739B);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        g.drawCenteredString(font, title, width / 2, top + 5, 0xFFFFFF);
        int hovered = indexAt(mouseX, mouseY);
        for (int i = scroll * columns; i < Math.min(items.size(), (scroll + rows) * columns); i++) {
            int x = gridX() + i % columns * CELL, y = gridY() + (i / columns - scroll) * CELL;
            boolean chosen = ItemStack.isSameItemSameComponents(items.get(i), selected);
            g.fill(x, y, x + CELL - 2, y + CELL - 2, chosen ? 0xFFF7A9C6 : i == hovered ? 0xFFCDE8FB : 0xFFE9E4F2);
            g.renderItem(items.get(i), x + 1, y + 1);
        }
        if (maxScroll() > 0) {
            int h = rows * CELL - 2, bar = Math.max(12, h * rows / (rows + maxScroll())), x = gridX() + columns * CELL;
            int y = gridY() + (h - bar) * scroll / maxScroll();
            g.fill(x, gridY(), x + 3, gridY() + h, 0xFFE9E4F2);
            g.fill(x, y, x + 3, y + bar, 0xFFD9739B);
        }
        details(g);
        if (hovered >= 0) {
            g.renderTooltip(font, items.get(hovered), mouseX, mouseY);
        }
    }

    /** Справа: предмет крупно, название и откуда его взять. */
    private void details(GuiGraphics g) {
        int x = gridX() + columns * CELL + 10, w = left + panelWidth - 8 - x;
        g.fill(x, gridY(), x + w, gridY() + 52, 0xFFFFFFFF);
        g.pose().pushPose();
        g.pose().translate(x + w / 2F - 24, gridY() + 2, 0);
        g.pose().scale(3, 3, 3);
        g.renderItem(selected, 0, 0);
        g.pose().popPose();
        List<Component> text = new ArrayList<>();
        text.add(selected.getHoverName().copy().withStyle(ChatFormatting.BOLD));
        text.addAll(Catalog.howTo(selected));
        if (minecraft.player != null && minecraft.player.isCreative()) {
            text.add(Component.translatable("catalog.iamababymod.creative").withStyle(ChatFormatting.DARK_AQUA));
        }
        int y = gridY() + 57, bottom = top + panelHeight - 4;
        for (Component part : text) {
            for (FormattedCharSequence line : font.split(part, w)) {
                if (y + 9 <= bottom) {
                    g.drawString(font, line, x, y, 0x4B3B52, false);
                }
                y += 9;
            }
            y += 3;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
