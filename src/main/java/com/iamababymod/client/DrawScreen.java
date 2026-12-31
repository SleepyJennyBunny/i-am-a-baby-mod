package com.iamababymod.client;

import com.iamababymod.diaper.Drawing;
import java.nio.CharBuffer;
import java.util.ArrayDeque;
import java.util.Deque;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.network.PacketDistributor;

/** Рисуем мелком, карандашом, фломастером или красками: слева коробка, посередине листок, справа инструменты и толщина. Готовый рисунок этим же экраном просто смотрят. */
public class DrawScreen extends Screen {
    private static final int UNDO = 40, WIDTHS = 5, ERASER = 4;
    /** Инструменты по порядку из Drawing (мелок, карандаш, фломастер, краски) и ластик. */
    private static final String[] TOOLS = {"crayon", "pencil", "marker", "paint", "eraser"};
    private static final int[] SHELF = {1, 0, 2, 3, 4};
    /** У каждого инструмента своя толщина, рисовалка её помнит. */
    private static final int[] widths = {2, 1, 2, 4, 3};
    private static int tool = Drawing.CRAYON, medium = Drawing.CRAYON;
    /** Недорисованное не пропадает, если случайно закрыть. */
    private static String draft = Drawing.BLANK;

    private final Drawing seen;
    /** Рисуем прямо на подгузнике из другой руки. */
    private final boolean diaper;
    private char[] cells;
    private final Deque<String> undo = new ArrayDeque<>();
    private int color = 4, cell, side, slot, left, top, lastX = -1, lastY = -1;
    private boolean fill, drawing, done;
    private Button ready, back, bucket;

    public DrawScreen(@Nullable Drawing seen) {
        this(seen, false);
    }

    public DrawScreen(@Nullable Drawing seen, boolean diaper) {
        super(Component.translatable(diaper ? "gui.iamababymod.draw.diaper" : seen == null ? "item.iamababymod.crayons" : "item.iamababymod.drawing"));
        this.diaper = diaper;
        this.seen = seen;
        cells = (seen == null ? draft : seen.cells()).toCharArray();
    }

    @Override
    protected void init() {
        cell = Math.clamp((height - 54) / Drawing.SIZE, 5, 14);
        left = (width - cell * Drawing.SIZE) / 2;
        top = (height - cell * Drawing.SIZE) / 2 + 4;
        if (seen != null) {
            return;
        }
        int x = left + cell * Drawing.SIZE + 16, w = Math.min(84, width - x - 4);
        side = x;
        slot = w / WIDTHS;
        bucket = addRenderableWidget(Button.builder(Component.empty(), b -> {
            fill = !fill;
            update();
        }).bounds(x, top + 38, w, 18).tooltip(Tooltip.create(Component.translatable("gui.iamababymod.draw.fill.tip"))).build());
        back = addRenderableWidget(Button.builder(Component.translatable("gui.iamababymod.draw.undo"), b -> undo()).bounds(x, top + 58, w, 18).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.iamababymod.draw.clear"), b -> {
            keep();
            cells = Drawing.BLANK.toCharArray();
            update();
        }).bounds(x, top + 78, w, 18).build());
        ready = addRenderableWidget(Button.builder(Component.translatable("gui.iamababymod.draw.done"), b -> {
            done = true;
            draft = Drawing.BLANK;
            PacketDistributor.sendToServer(new Drawing.Done(new String(cells), diaper));
            onClose();
        }).bounds(x, top + cell * Drawing.SIZE - 20, w, 20).build());
        update();
    }

    private void update() {
        ready.active = !new String(cells).equals(Drawing.BLANK);
        back.active = !undo.isEmpty();
        bucket.setMessage(Component.translatable(fill ? "gui.iamababymod.draw.fill_on" : "gui.iamababymod.draw.fill"));
    }

    private void keep() {
        undo.addLast(new String(cells));
        if (undo.size() > UNDO) {
            undo.removeFirst();
        }
    }

    public String cellsForTest() {
        return new String(cells);
    }

    /** Для показа. */
    public void paintForTest(String drawing) {
        keep();
        cells = drawing.toCharArray();
        update();
    }

    private void undo() {
        if (!undo.isEmpty()) {
            cells = undo.removeLast().toCharArray();
            update();
        }
    }

    private void click(float pitch) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), pitch, 0.15F));
    }

    /** Чем и как толсто. */
    public void take(int tool, int width) {
        DrawScreen.tool = tool;
        medium = tool == ERASER ? medium : tool;
        widths[tool] = width;
        fill = false;
        update();
    }

    /** Полочка справа: инструменты (0) или толщина (1), номер под мышкой или -1. */
    private int shelf(double x, double y, int row) {
        int from = top + row * 20, i = (int) Math.floor((x - side) / slot);
        return seen == null && y >= from && y < from + 18 - row * 2 && i >= 0 && i < WIDTHS ? i : -1;
    }

    private int swatchX(int i) {
        return left - 58 + i % 2 * 24;
    }

    private int swatchY(int i) {
        return top + i / 2 * (cell * Drawing.SIZE / 8);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (seen != null) {
            onClose();
            return true;
        }
        for (int i = 0; i < Drawing.COLORS; i++) {
            if (x >= swatchX(i) && x < swatchX(i) + 21 && y >= swatchY(i) && y < swatchY(i) + cell * 3) {
                color = i;
                tool = medium;
                click(1.6F);
                return true;
            }
        }
        int picked = shelf(x, y, 0), wide = shelf(x, y, 1);
        if (picked >= 0 || wide >= 0) {
            take(picked >= 0 ? SHELF[picked] : tool, picked >= 0 ? widths[SHELF[picked]] : wide + 1);
            click(1.4F);
            return true;
        }
        int cx = (int) Math.floor((x - left) / cell), cy = (int) Math.floor((y - top) / cell);
        if (inside(cx, cy)) {
            keep();
            if (fill) {
                flood(cx, cy, cells[cy * Drawing.SIZE + cx], ink(button));
            } else {
                drawing = true;
                lastX = cx;
                lastY = cy;
                dab(cx, cy, ink(button));
            }
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, 1.7F, 0.2F));
            update();
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    /** Правая кнопка стирает. */
    private char ink(int button) {
        return Drawing.letter(medium, button == 1 || tool == ERASER && !fill ? 0 : color);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (!drawing) {
            return super.mouseDragged(x, y, button, dx, dy);
        }
        int cx = (int) Math.floor((x - left) / cell), cy = (int) Math.floor((y - top) / cell);
        int steps = Math.max(1, Math.max(Math.abs(cx - lastX), Math.abs(cy - lastY)));
        for (int i = 1; i <= steps; i++) { // быстрая линия без дырок
            dab(lastX + Math.round((cx - lastX) * i / (float) steps), lastY + Math.round((cy - lastY) * i / (float) steps), ink(button));
        }
        lastX = cx;
        lastY = cy;
        update();
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        drawing = false;
        return super.mouseReleased(x, y, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (seen == null && key == 90 && hasControlDown()) {
            undo();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    private static boolean inside(int x, int y) {
        return x >= 0 && y >= 0 && x < Drawing.SIZE && y < Drawing.SIZE;
    }

    private void dab(int x, int y, char ink) {
        int brush = widths[tool], from = -(brush - 1) / 2, to = from + brush - 1;
        for (int dx = from; dx < from + brush; dx++) {
            for (int dy = from; dy < from + brush; dy++) {
                boolean corner = brush > 3 && (dx == from || dx == to) && (dy == from || dy == to); // толстая кисть круглее
                if (!corner && inside(x + dx, y + dy)) {
                    cells[(y + dy) * Drawing.SIZE + x + dx] = ink;
                }
            }
        }
    }

    private void flood(int x, int y, char was, char ink) {
        if (was == ink) {
            return;
        }
        Deque<int[]> next = new ArrayDeque<>();
        next.add(new int[] {x, y});
        while (!next.isEmpty()) {
            int[] at = next.poll();
            if (inside(at[0], at[1]) && cells[at[1] * Drawing.SIZE + at[0]] == was) {
                cells[at[1] * Drawing.SIZE + at[0]] = ink;
                next.add(new int[] {at[0] + 1, at[1]});
                next.add(new int[] {at[0] - 1, at[1]});
                next.add(new int[] {at[0], at[1] + 1});
                next.add(new int[] {at[0], at[1] - 1});
            }
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.renderBackground(g, mouseX, mouseY, partial);
        int all = cell * Drawing.SIZE;
        g.fill(left - 7, top - 7, left + all + 11, top + all + 11, 0x40402040);
        g.fill(left - 9, top - 9, left + all + 9, top + all + 9, 0xFFE3D7C6);
        g.fill(left - 8, top - 8, left + all + 8, top + all + 8, 0xFFFFFBF2);
        if (seen == null) { // коробка мелков
            int x = left - 66, w = 58;
            g.fill(x, top - 8, x + w - 4, top + all + 8, 0xFFD9739B);
            g.fill(x + 1, top - 7, x + w - 5, top + all + 7, 0xFFF9A9C6);
            g.fill(x + 4, top - 4, x + w - 8, top + all + 4, 0xFFFFE3EE);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        g.drawCenteredString(font, seen == null || seen.author().isEmpty() ? title : Component.translatable("item.iamababymod.drawing.author", seen.author()), width / 2, top - 21, 0xFFFFFF);
        int[] codes = DrawingArt.codes(CharBuffer.wrap(cells));
        g.drawManaged(() -> paint(g, codes)); // одним махом, а не по точке
        if (seen != null) {
            return;
        }
        for (int i = 0; i < Drawing.COLORS; i++) {
            crayon(g, swatchX(i) + (i == color ? 3 : 0), swatchY(i) + 2, i);
        }
        shelves(g, mouseX, mouseY);
        int cx = Math.floorDiv(mouseX - left, cell), cy = Math.floorDiv(mouseY - top, cell);
        if (inside(cx, cy)) {
            int b = fill ? 1 : widths[tool], from = -(b - 1) / 2;
            g.renderOutline(left + (cx + from) * cell, top + (cy + from) * cell, b * cell, b * cell, 0x90402040);
        }
    }

    /** Инструменты и толщина: выбранное розовое, как в дневнике. */
    private void shelves(GuiGraphics g, int mouseX, int mouseY) {
        for (int i = 0; i < WIDTHS; i++) {
            int x = side + i * slot, y = top;
            card(g, x, y, 18, SHELF[i] == tool, shelf(mouseX, mouseY, 0) == i);
            g.pose().pushPose();
            g.pose().translate(x + slot / 2F, y + 9, 0);
            float scale = Math.min(1, (slot - 2) / 16F);
            g.pose().scale(scale, scale, 1);
            NotebookArt.tool(g, TOOLS[SHELF[i]], -8, -8);
            g.pose().popPose();
            card(g, x, y + 20, 16, widths[tool] == i + 1, shelf(mouseX, mouseY, 1) == i);
            int dot = Math.min(2 + i * 2, slot - 3), at = x + (slot - 1 - dot) / 2, up = y + 28 - dot / 2;
            g.fill(at, up, at + dot, up + dot, 0xFF4A3F55);
        }
        int name = shelf(mouseX, mouseY, 0), wide = shelf(mouseX, mouseY, 1);
        if (name >= 0) {
            g.renderTooltip(font, Component.translatable("gui.iamababymod.draw.tool." + TOOLS[SHELF[name]]), mouseX, mouseY);
        } else if (wide >= 0) {
            g.renderTooltip(font, Component.translatable("gui.iamababymod.draw.size", wide + 1), mouseX, mouseY);
        }
    }

    private void card(GuiGraphics g, int x, int y, int h, boolean on, boolean over) {
        g.fill(x, y, x + slot - 1, y + h, 0xFFC9A6B8);
        g.fill(x + 1, y + 1, x + slot - 2, y + h - 1, on ? 0xFFFFB3CF : over ? 0xFFFFFFFF : 0xFFFFF8EE);
    }

    private void paint(GuiGraphics g, int[] codes) {
        g.pose().pushPose(); // тут клетка — 4 точки, как в текстуре рисунка
        g.pose().translate(left, top, 0);
        g.pose().scale(cell / 4F, cell / 4F, 1);
        for (int y = 0; y < Drawing.SIZE * 4; y++) {
            for (int x = 0; x < Drawing.SIZE * 4; x++) {
                int ink = codes[y / 4 * Drawing.SIZE + x / 4] < Drawing.COLORS ? -1 : DrawingArt.ink(codes, x, y);
                int from = x;
                while (ink >= 0 && x + 1 < Drawing.SIZE * 4 && codes[y / 4 * Drawing.SIZE + (x + 1) / 4] >= Drawing.COLORS && DrawingArt.ink(codes, x + 1, y) == ink) {
                    x++;
                }
                if (ink >= 0) {
                    g.fill(from, y, x + 1, y + 1, 0xFF000000 | ink);
                }
            }
        }
        g.pose().popPose();
        for (int y = 0; y < Drawing.SIZE; y++) {
            for (int x = 0; x < Drawing.SIZE; x++) {
                int c = codes[y * Drawing.SIZE + x];
                if (c > 0 && c < Drawing.COLORS) {
                    int px = left + x * cell, py = top + y * cell, rgb = Drawing.PALETTE[c];
                    g.fill(px, py, px + cell, py + cell, 0xFF000000 | rgb);
                    int dot = (x * 31 + y * 17) % (cell - 1); // крупинки мелка
                    g.fill(px + dot, py + (x * 13 + y * 29) % (cell - 1), px + dot + 1, py + (x * 13 + y * 29) % (cell - 1) + 1, 0x60FFFFFF);
                    g.fill(px + cell - 1 - dot, py + (x * 7 + y * 11) % cell, px + cell - dot, py + (x * 7 + y * 11) % cell + 1, 0x18000000);
                }
            }
        }
    }

    /** Мелок лежит на боку: обёртка, кончик. Выбранный выдвинут и обведён. */
    private void crayon(GuiGraphics g, int x, int y, int i) {
        int h = Math.min(12, cell * 2), rgb = 0xFF000000 | Drawing.PALETTE[i], dark = 0xFF000000 | (Drawing.PALETTE[i] & 0xFEFEFE) >> 1;
        if (i == color) {
            g.fill(x - 2, y - 2, x + 22, y + h + 2, 0xFFFFFFFF);
        }
        g.fill(x - 1, y - 1, x + 15, y + h + 1, dark);
        g.fill(x + 14, y + 1, x + 18, y + h - 1, dark);
        g.fill(x, y, x + 14, y + h, rgb);
        g.fill(x + 14, y + 2, x + 17, y + h - 2, rgb);
        g.fill(x + 17, y + h / 2 - 1, x + 20, y + h / 2 + 1, rgb);
        g.fill(x + 3, y, x + 4, y + h, dark);
        g.fill(x + 10, y, x + 11, y + h, dark);
        g.fill(x, y + 1, x + 14, y + 3, 0x50FFFFFF);
    }

    @Override
    public void removed() {
        if (seen == null && !done) {
            draft = new String(cells);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
