package com.iamababymod.client;

import com.iamababymod.diaper.Drawing;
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

/** Рисуем мелками: слева коробка, посередине листок, справа инструменты. Готовый рисунок этим же экраном просто смотрят. */
public class DrawScreen extends Screen {
    private static final int UNDO = 40;
    /** Недорисованное не пропадает, если случайно закрыть. */
    private static String draft = Drawing.BLANK;

    private final Drawing seen;
    /** Рисуем прямо на подгузнике из другой руки. */
    private final boolean diaper;
    private char[] cells;
    private final Deque<String> undo = new ArrayDeque<>();
    private int color = 4, brush = 1, cell, left, top, lastX = -1, lastY = -1;
    private boolean fill, drawing, done;
    private Button ready, back, size, bucket;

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
        size = addRenderableWidget(Button.builder(Component.empty(), b -> {
            brush = brush % 3 + 1;
            fill = false;
            update();
        }).bounds(x, top, w, 20).tooltip(Tooltip.create(Component.translatable("gui.iamababymod.draw.size.tip"))).build());
        bucket = addRenderableWidget(Button.builder(Component.empty(), b -> {
            fill = !fill;
            update();
        }).bounds(x, top + 24, w, 20).tooltip(Tooltip.create(Component.translatable("gui.iamababymod.draw.fill.tip"))).build());
        back = addRenderableWidget(Button.builder(Component.translatable("gui.iamababymod.draw.undo"), b -> undo()).bounds(x, top + 48, w, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.iamababymod.draw.clear"), b -> {
            keep();
            cells = Drawing.BLANK.toCharArray();
            update();
        }).bounds(x, top + 72, w, 20).build());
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
        size.setMessage(Component.translatable("gui.iamababymod.draw.size", brush));
        bucket.setMessage(Component.translatable(fill ? "gui.iamababymod.draw.fill_on" : "gui.iamababymod.draw.fill"));
    }

    private void keep() {
        undo.addLast(new String(cells));
        if (undo.size() > UNDO) {
            undo.removeFirst();
        }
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
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.6F, 0.15F));
                return true;
            }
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
        return (char) ('a' + (button == 1 ? 0 : color));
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
        int from = -(brush - 1) / 2;
        for (int dx = from; dx < from + brush; dx++) {
            for (int dy = from; dy < from + brush; dy++) {
                if (inside(x + dx, y + dy)) {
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
        for (int y = 0; y < Drawing.SIZE; y++) {
            for (int x = 0; x < Drawing.SIZE; x++) {
                int c = cells[y * Drawing.SIZE + x] - 'a';
                if (c > 0) {
                    int px = left + x * cell, py = top + y * cell, rgb = Drawing.PALETTE[c];
                    g.fill(px, py, px + cell, py + cell, 0xFF000000 | rgb);
                    int dot = (x * 31 + y * 17) % (cell - 1); // крупинки мелка
                    g.fill(px + dot, py + (x * 13 + y * 29) % (cell - 1), px + dot + 1, py + (x * 13 + y * 29) % (cell - 1) + 1, 0x60FFFFFF);
                    g.fill(px + cell - 1 - dot, py + (x * 7 + y * 11) % cell, px + cell - dot, py + (x * 7 + y * 11) % cell + 1, 0x18000000);
                }
            }
        }
        if (seen != null) {
            return;
        }
        for (int i = 0; i < Drawing.COLORS; i++) {
            crayon(g, swatchX(i) + (i == color ? 3 : 0), swatchY(i) + 2, i);
        }
        int cx = Math.floorDiv(mouseX - left, cell), cy = Math.floorDiv(mouseY - top, cell);
        if (inside(cx, cy)) {
            int b = fill ? 1 : brush, from = -(b - 1) / 2;
            g.renderOutline(left + (cx + from) * cell, top + (cy + from) * cell, b * cell, b * cell, 0x90402040);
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
