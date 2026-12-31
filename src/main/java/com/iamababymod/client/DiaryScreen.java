package com.iamababymod.client;

import com.iamababymod.diaper.Diary;
import com.iamababymod.diaper.Diary.Chapter;
import com.iamababymod.diaper.Diary.Deed;
import com.iamababymod.diaper.Drawing;
import com.iamababymod.diaper.Mood;
import com.iamababymod.diaper.Notebook;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Дневник дел: страничка настроения, пять глав (слева список, справа выбранное дело и подсказка) и три чистые странички.
 * Поверх любой страницы можно рисовать и клеить наклейки, см. diaper/Notebook.
 */
public class DiaryScreen extends Screen {
    private static final int PAGE = 150, HIGH = 186, ROW = 15;
    private static final int COVER = 0xFF9CCBF2, COVER_DARK = 0xFF6FA4D3, PAPER = 0xFFFFF8EE, INK = 0x5A4460, FAINT = 0xB59AAE;
    private static final int[] TABS = {0xFFFFD75E, 0xFFFF9DBD, 0xFF9ADFA6, 0xFFFFC38A, 0xFF9CCBF2, 0xFFC9A8F0, 0xFF9FE6DA};
    private static final int UNDO = 40, TOOL = 24, WIDTHS = 4;
    private static final byte CLEAN = 0;

    private enum Mode { READ, DRAW, STICK }

    private final Diary.Open diary;
    private int tab, chosen, left, top;
    /** Каракули: что уже навсегда, и новые штрихи — их ещё можно стереть. */
    private final byte[][] pages = new byte[Notebook.PAGES][];
    private byte[] fresh = new byte[Notebook.CELLS];
    private final List<Notebook.Sticker> stuck;
    private final Deque<byte[]> undo = new ArrayDeque<>();
    private NotebookArt.Layer layer;
    private Mode mode = Mode.READ;
    private String tool = "pencil";
    /** Толщина 1–4, у каждого инструмента своя. */
    private final java.util.Map<String, Integer> widths = new java.util.HashMap<>(java.util.Map.of("pencil", 1, "crayon", 2, "marker", 2, "eraser", 2));
    private int color = 1, sticker = -1, turn, lastX, lastY;
    private boolean drawing, dirty = true;

    public DiaryScreen(Diary.Open diary) {
        super(Component.translatable("item.iamababymod.diary"));
        this.diary = diary;
        for (int i = 0; i < pages.length; i++) {
            pages[i] = Notebook.page(diary.book(), i);
        }
        stuck = new ArrayList<>(Notebook.stickers(diary.book()));
    }

    @Override
    protected void init() {
        left = width / 2 - PAGE;
        top = (height - HIGH) / 2 - 4;
        if (layer == null) {
            layer = new NotebookArt.Layer();
        }
        dirty = true;
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose()).bounds(width / 2 - 45, top + HIGH + 8, 90, 18).build());
    }

    private int when(Deed deed) {
        return deed.ordinal() < diary.days().size() ? diary.days().get(deed.ordinal()) : Diary.NEVER;
    }

    private boolean done(Deed deed) {
        return when(deed) != Diary.NEVER;
    }

    private List<Deed> deeds() {
        return tab == 0 || tab > Chapter.values().length ? List.of() : Deed.in(Chapter.values()[tab - 1]);
    }

    private void turn(int to) {
        to = Mth.clamp(to, 0, Notebook.PAGES - 1);
        if (to == tab) {
            return;
        }
        finish();
        dirty = true;
        tab = to;
        chosen = 0;
        List<Deed> deeds = deeds();
        for (int i = deeds.size() - 1; i >= 0; i--) { // открыть на первом неиспробованном
            if (!done(deeds.get(i))) {
                chosen = i;
            }
        }
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1));
    }

    private int tabX(int i) {
        return left + 4 + i * 42;
    }

    /** Закладка нынешней страницы: у трёх чистых она общая. */
    private int mark() {
        return Math.min(tab, TABS.length - 1);
    }

    private void sound(net.minecraft.sounds.SoundEvent sound, float pitch, float volume) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    /** Штрихи остаются насовсем: ластик их больше не возьмёт. */
    private void finish() {
        drawing = false;
        undo.clear();
        boolean any = false;
        for (int i = 0; i < fresh.length; i++) {
            if (fresh[i] != CLEAN) {
                pages[tab][i] = fresh[i];
                any = true;
            }
        }
        if (any) {
            PacketDistributor.sendToServer(new Notebook.Strokes(tab, fresh));
            fresh = new byte[Notebook.CELLS];
            dirty = true;
        }
    }

    private void undo() {
        if (!undo.isEmpty()) {
            fresh = undo.removeLast();
            dirty = true;
        }
    }

    private List<String> tools() {
        return switch (mode) {
            case READ -> List.of("draw", "stick");
            case DRAW -> List.of("draw", "stick", "pencil", "crayon", "marker", "eraser", "undo", "done");
            case STICK -> List.of("draw", "stick", "peel", "done");
        };
    }

    private int toolX() {
        return Math.max(2, left - 12 - TOOL);
    }

    private int toolY(int i) {
        return top + i * (TOOL + 2) + (i > 1 ? 4 : 0);
    }

    private int sideX() {
        return Math.min(left + PAGE * 2 + 11, width - 56);
    }

    private void press(String name) {
        sound(SoundEvents.UI_BUTTON_CLICK.value(), 1.5F, 0.25F);
        switch (name) {
            case "draw", "stick" -> {
                finish();
                Mode next = name.equals("draw") ? Mode.DRAW : Mode.STICK;
                mode = mode == next ? Mode.READ : next;
                sticker = -1;
            }
            case "undo" -> undo();
            case "done" -> {
                finish();
                mode = Mode.READ;
                sound(SoundEvents.BOOK_PAGE_TURN, 1.3F, 0.6F);
            }
            case "peel" -> sticker = -1;
            default -> tool = name;
        }
    }

    /** Пробный штрих, он меняет толщину: последнее место в коробке, сразу за персиковым. */
    private boolean onWidth(double x, double y) {
        return mode == Mode.DRAW && x >= sideX() + 25 && x < sideX() + 48 && y >= top + 7 * 23 && y < top + 7 * 23 + 21;
    }

    private void wider(int by) {
        widths.put(tool, Math.floorMod(widths.get(tool) - 1 + by, WIDTHS) + 1);
        sound(SoundEvents.UI_BUTTON_CLICK.value(), 1.2F + widths.get(tool) * 0.1F, 0.15F);
    }

    /** Панель справа: мелки или наклейки. */
    private boolean pick(double x, double y) {
        int sx = sideX();
        if (onWidth(x, y)) {
            wider(1);
            return true;
        }
        if (mode == Mode.DRAW) {
            for (int c = 1; c < Drawing.COLORS; c++) {
                int px = sx + (c - 1) % 2 * 25, py = top + (c - 1) / 2 * 23;
                if (x >= px && x < px + 24 && y >= py && y < py + 22) {
                    if (c <= Notebook.PENCILS || Notebook.hasCrayons(minecraft.player)) {
                        color = c;
                        tool = tool.equals("eraser") ? "pencil" : tool;
                        sound(SoundEvents.UI_BUTTON_CLICK.value(), 1.6F, 0.15F);
                    }
                    return true;
                }
            }
        }
        if (mode == Mode.STICK && x >= sx && x < sx + 54 && y >= top && y < top + 8 * 23) {
            int kind = (int) (y - top) / 23 * 3 + (int) (x - sx) / 18;
            if (kind < Notebook.STICKERS.size() && Notebook.hasStickers(minecraft.player)) {
                sticker = kind;
                turn = tilt();
                sound(SoundEvents.UI_BUTTON_CLICK.value(), 1.6F, 0.15F);
            }
            return true;
        }
        return false;
    }

    /** Ровно наклейки клеят только взрослые. */
    private int tilt() {
        return Math.floorMod(minecraft.player.getRandom().nextInt(25) - 12, 360);
    }

    private boolean onBook(double x, double y) {
        return x >= left && y >= top && x < left + PAGE * 2 && y < top + HIGH;
    }

    private boolean scribble(double x, double y, int button) {
        if (mode == Mode.DRAW) {
            undo.addLast(fresh.clone());
            if (undo.size() > UNDO) {
                undo.removeFirst();
            }
            drawing = true;
            lastX = (int) (x - left) / 2;
            lastY = (int) (y - top) / 2;
            dab(lastX, lastY, button);
            sound(SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, 1.7F, 0.2F);
            return true;
        }
        if (mode != Mode.STICK) {
            return false;
        }
        if (sticker < 0 || button == 1) { // содрать верхнюю
            for (int i = stuck.size() - 1; i >= 0; i--) {
                Notebook.Sticker s = stuck.get(i);
                int[] size = NotebookArt.stickerSize(s.kind());
                if (s.page() == tab && Math.abs(x - left - s.x()) < size[0] / 2F && Math.abs(y - top - s.y()) < size[1] / 2F) {
                    stuck.remove(i);
                    PacketDistributor.sendToServer(new Notebook.Stick(s, false));
                    sound(SoundEvents.ITEM_FRAME_REMOVE_ITEM, 1.5F, 0.7F);
                    break;
                }
            }
        } else if (Notebook.hasStickers(minecraft.player) && stuck.stream().filter(s -> s.page() == tab).count() < Notebook.PER_PAGE) {
            Notebook.Sticker s = new Notebook.Sticker(tab, sticker, (int) (x - left), (int) (y - top), turn);
            stuck.add(s);
            PacketDistributor.sendToServer(new Notebook.Stick(s, true));
            sound(SoundEvents.SLIME_BLOCK_PLACE, 1.8F, 0.35F);
            turn = tilt();
        }
        return true;
    }

    /** Карандаш тонкий, а толстым штрихует. Мелок с просветами, фломастер ровный. Правая кнопка тоже стирает. */
    private void dab(int x, int y, int button) {
        boolean rub = button == 1 || tool.equals("eraser");
        boolean pencil = tool.equals("pencil"), crayon = tool.equals("crayon");
        int wide = widths.get(rub ? "eraser" : tool);
        float r = rub ? 0.8F + wide * 0.9F : pencil ? new float[] {0.4F, 1, 1.7F, 2.6F}[wide - 1] : new float[] {1, 1.7F, 2.6F, 3.8F}[wide - 1];
        int edge = Mth.ceil(r);
        for (int dx = -edge; dx <= edge; dx++) {
            for (int dy = -edge; dy <= edge; dy++) {
                int px = x + dx, py = y + dy;
                if (dx * dx + dy * dy > r * r || px < 0 || py < 0 || px >= Notebook.WIDE || py >= Notebook.HIGH) {
                    continue;
                }
                if (rub) {
                    fresh[py * Notebook.WIDE + px] = CLEAN;
                } else if (pencil ? r < 1 || (px + py) % 3 != 0 : !crayon || ((px * 7919 ^ py * 104729) >>> 3) % 7 != 0) {
                    fresh[py * Notebook.WIDE + px] = (byte) color;
                }
            }
        }
        dirty = true;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (!drawing) {
            return super.mouseDragged(x, y, button, dx, dy);
        }
        int cx = Mth.floor((x - left) / 2), cy = Mth.floor((y - top) / 2), steps = Math.max(1, Math.max(Math.abs(cx - lastX), Math.abs(cy - lastY)));
        for (int i = 1; i <= steps; i++) {
            dab(lastX + Math.round((cx - lastX) * i / (float) steps), lastY + Math.round((cy - lastY) * i / (float) steps), button);
        }
        lastX = cx;
        lastY = cy;
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        drawing = false;
        return super.mouseReleased(x, y, button);
    }

    @Override
    public void removed() {
        finish();
        if (layer != null) {
            layer.close();
            layer = null;
        }
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        List<String> tools = tools();
        for (int i = 0; i < tools.size(); i++) {
            if (x >= toolX() && x < toolX() + TOOL && y >= toolY(i) && y < toolY(i) + TOOL) {
                press(tools.get(i));
                return true;
            }
        }
        if (pick(x, y) || onBook(x, y) && scribble(x, y, button)) {
            return true;
        }
        for (int i = 0; i < TABS.length; i++) {
            if (x >= tabX(i) && x < tabX(i) + 39 && y >= top - 20 && y < top - 4) {
                turn(i < TABS.length - 1 ? i : tab < i || tab == Notebook.PAGES - 1 ? i : tab + 1); // чистые листаются по кругу
                return true;
            }
        }
        int row = (int) Math.floor((y - top - 30) / ROW);
        if (x >= left && x < left + PAGE && row >= 0 && row < deeds().size()) {
            chosen = row;
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.4F, 0.3F));
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (mode == Mode.STICK && sticker >= 0) {
            turn = Math.floorMod(turn + (dy < 0 ? 15 : -15), 360);
            return true;
        }
        if (onWidth(x, y)) {
            wider(dy < 0 ? -1 : 1);
            return true;
        }
        turn(tab + (dy < 0 ? 1 : -1));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (mode == Mode.DRAW && key == 90 && hasControlDown()) {
            undo();
            return true;
        }
        switch (key) {
            case 262 -> turn(tab + 1);
            case 263 -> turn(tab - 1);
            case 264 -> chosen = Math.min(chosen + 1, Math.max(0, deeds().size() - 1));
            case 265 -> chosen = Math.max(chosen - 1, 0);
            default -> {
                return super.keyPressed(key, scan, mods);
            }
        }
        return true;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.renderBackground(g, mouseX, mouseY, partial);
        for (int i = 0; i < TABS.length; i++) {
            int up = i == mark() ? 20 : 16;
            g.fill(tabX(i), top - up, tabX(i) + 39, top, 0xFF000000 | (TABS[i] & 0xFEFEFE) >> 1);
            g.fill(tabX(i) + 1, top - up + 1, tabX(i) + 38, top, TABS[i]);
        }
        g.fill(left - 7, top - 6, left + PAGE * 2 + 7, top + HIGH + 5, COVER_DARK);
        g.fill(left - 6, top - 5, left + PAGE * 2 + 6, top + HIGH + 4, COVER);
        g.fill(left - 2, top, left + PAGE * 2 + 2, top + HIGH + 1, 0xFFE6D8C8);
        g.fill(left, top - 1, left + PAGE * 2, top + HIGH, PAPER);
        for (int y = top + 28; y < top + HIGH - 6; y += ROW) { // линеечки
            g.fill(left + 8, y, left + PAGE * 2 - 8, y + 1, 0x28709AC8);
        }
        for (int i = 0; i < 10; i++) {
            g.fill(left + PAGE - 1 - i, top, left + PAGE + 1 + i, top + HIGH, 0x06805060);
        }
        for (int i = 0; i < TABS.length; i++) {
            int y = top - (i == mark() ? 12 : 10);
            if (i == 0) {
                MoodHud.face(g, Mood.PLAYED, tabX(i) + 13, y - 6, 12);
                continue;
            }
            if (i == TABS.length - 1) {
                NotebookArt.tool(g, "draw", tabX(i) + 11, y - 8);
                continue;
            }
            float scale = new float[] {1, 1, 0.45F, 0.65F, 1, 0.55F}[i];
            Dreams.sprite(g, new String[] {"", "ball", "tree", "teddy", "note", "moon"}[i], tabX(i) + 19, y + new int[] {0, 0, -9, -3, 0, -5}[i], 1, scale, scale, 0, 1);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        if (tab == 0) {
            mood(g);
            total(g);
        } else if (tab <= Chapter.values().length) {
            chapter(g);
        } else {
            center(g, Component.translatable("diary.iamababymod.mine", tab - Chapter.values().length).withStyle(ChatFormatting.BOLD), left, top + 9);
            NotebookArt.pencil(g, "under", left + 35, top + 19);
        }
        if (dirty) {
            layer.show(pages[tab], fresh);
            dirty = false;
        }
        layer.draw(g, left, top);
        for (Notebook.Sticker s : stuck) {
            if (s.page() == tab) {
                NotebookArt.sticker(g, s.kind(), left + s.x(), top + s.y(), s.turn(), 1, 1);
            }
        }
        side(g, mouseX, mouseY);
    }

    /** Кнопки слева, мелки или наклейки справа, и то, что сейчас в руке. */
    private void side(GuiGraphics g, int mouseX, int mouseY) {
        List<String> tools = tools();
        Component tip = null;
        for (int i = 0; i < tools.size(); i++) {
            String name = tools.get(i);
            int x = toolX(), y = toolY(i);
            boolean on = name.equals("draw") && mode == Mode.DRAW || name.equals("stick") && mode == Mode.STICK || mode == Mode.DRAW && name.equals(tool) || name.equals("peel") && sticker < 0;
            boolean over = mouseX >= x && mouseX < x + TOOL && mouseY >= y && mouseY < y + TOOL;
            card(g, x, y, TOOL, TOOL, on ? 0xFFFFD0E0 : over ? 0xFFFFFFFF : PAPER);
            NotebookArt.tool(g, name, x + 4, y + 4);
            tip = over ? Component.translatable("diary.iamababymod.tool." + name) : tip;
        }
        int sx = sideX();
        if (mode == Mode.DRAW) {
            boolean crayons = Notebook.hasCrayons(minecraft.player);
            for (int c = 1; c < Drawing.COLORS; c++) {
                int x = sx + (c - 1) % 2 * 25, y = top + (c - 1) / 2 * 23;
                boolean may = crayons || c <= Notebook.PENCILS;
                card(g, x, y, 23, 21, c == color ? 0xFFFFD0E0 : PAPER);
                g.fill(x + 4, y + 4, x + 19, y + 17, (may ? 0xFF000000 : 0x40000000) | (Drawing.PALETTE[c] & 0xFEFEFE) >> 1);
                g.fill(x + 5, y + 5, x + 18, y + 16, (may ? 0xFF000000 : 0x40000000) | Drawing.PALETTE[c]);
                if (may) {
                    g.fill(x + 6, y + 6, x + 10, y + 8, 0x80FFFFFF);
                } else if (mouseX >= x && mouseX < x + 23 && mouseY >= y && mouseY < y + 21) {
                    tip = Component.translatable("diary.iamababymod.no_crayons");
                }
            }
        }
        if (mode == Mode.DRAW) {
            int x = sx + 25, y = top + 7 * 23, line = widths.get(tool) * 3 - 1;
            boolean over = onWidth(mouseX, mouseY);
            card(g, x, y, 23, 21, over ? 0xFFFFFFFF : PAPER);
            g.fill(x + 4, y + 10 - line / 2, x + 19, y + 10 - line / 2 + line, 0xFF4A3F55); // пробный штрих
            g.fill(x + 4, y + 18, x + 4 + widths.get(tool) * 15 / WIDTHS, y + 19, 0xFFFF9DC0);
            tip = over ? Component.translatable("gui.iamababymod.draw.size", widths.get(tool)) : tip;
        }
        if (mode == Mode.STICK) {
            boolean pack = Notebook.hasStickers(minecraft.player);
            card(g, sx - 1, top - 1, 56, 8 * 23 + 2, 0xFFFFE3EE);
            for (int i = 0; i < Notebook.STICKERS.size(); i++) {
                int x = sx + i % 3 * 18, y = top + i / 3 * 23;
                if (i == sticker) {
                    g.fill(x, y, x + 18, y + 23, 0xFFFF9DC0);
                }
                int[] size = NotebookArt.stickerSize(i);
                NotebookArt.sticker(g, i, x + 9, y + 11.5F, 0, Math.min(17F / size[0], 21F / size[1]), pack ? 1 : 0.3F);
            }
            if (!pack && mouseX >= sx && mouseY >= top && mouseY < top + 8 * 23) {
                tip = Component.translatable("diary.iamababymod.no_stickers");
            }
        }
        if (onBook(mouseX, mouseY)) {
            if (mode == Mode.DRAW) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                NotebookArt.tool(g, tool, mouseX - 2, mouseY - 14);
                g.pose().popPose();
            } else if (mode == Mode.STICK && sticker >= 0) {
                NotebookArt.sticker(g, sticker, mouseX, mouseY, turn, 1.1F, 0.8F);
            }
        }
        if (tip != null) {
            g.renderTooltip(font, font.split(tip, 170), mouseX, mouseY);
        }
    }

    private static void card(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 1, y + 1, x + w + 1, y + h + 1, 0x40402040);
        g.fill(x, y, x + w, y + h, 0xFFC9A6B8);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, color);
    }

    public void widthForTest(String tool, int width) {
        widths.put(tool, width);
    }

    /** Для показа: режим, наклейка и готовые каракули. */
    public void showForTest(int page, String tool, int color, int[]... lines) {
        turn(page);
        mode = tool.equals("stick") ? Mode.STICK : tool.isEmpty() ? Mode.READ : Mode.DRAW;
        if (mode == Mode.DRAW) {
            this.tool = tool;
            this.color = color;
            for (int[] line : lines) {
                for (int i = 0; i + 3 < line.length; i += 2) {
                    int steps = Math.max(1, Math.max(Math.abs(line[i + 2] - line[i]), Math.abs(line[i + 3] - line[i + 1])));
                    for (int k = 0; k <= steps; k++) {
                        dab(line[i] + (line[i + 2] - line[i]) * k / steps, line[i + 1] + (line[i + 3] - line[i + 1]) * k / steps, 0);
                    }
                }
            }
        }
    }

    private void chapter(GuiGraphics g) {
        Chapter chapter = Chapter.values()[tab - 1];
        List<Deed> deeds = deeds();
        center(g, name(chapter).withStyle(ChatFormatting.BOLD), left, top + 9);
        for (int i = 0; i < deeds.size(); i++) {
            Deed deed = deeds.get(i);
            int y = top + 30 + i * ROW;
            if (i == chosen) {
                NotebookArt.pencil(g, "mark", left + 4, y - 1, 1, TABS[tab] & 0xFFFFFF | 0xA0000000);
            }
            NotebookArt.pencil(g, "box", left + 7, y - 1);
            if (done(deed)) {
                NotebookArt.pencil(g, "heart", left + 7, y - 1);
            }
            float fit = Math.min(1, (PAGE - 32F) / font.width(deed.title())); // длинное название пишем мельче
            g.pose().pushPose();
            g.pose().translate(left + 23, y + 6, 0);
            g.pose().scale(fit, fit, 1);
            g.drawString(font, deed.title(), 0, -4, done(deed) ? INK : FAINT, false);
            g.pose().popPose();
        }
        if ((diary.stickers() >> chapter.ordinal() & 1) != 0) {
            NotebookArt.pencil(g, "star", left + PAGE - 24, top + 4);
        }
        Deed deed = deeds.get(Math.min(chosen, deeds.size() - 1));
        int x = left + PAGE;
        NotebookArt.pencil(g, "wash", x + 45, top + 12, 1, TABS[tab] & 0xFFFFFF | 0x90000000);
        NotebookArt.pencil(g, "picture", x + 42, top + 9);
        Dreams.sprite(g, deed.picture, x + 75, top + 39, 1, 1.5F, 1.5F, 0, done(deed) ? 1 : 0.4F);
        int y = text(g, deed.title().copy().withStyle(ChatFormatting.BOLD), x + 14, top + 74) + 4;
        y = text(g, Component.translatable("diary.iamababymod." + deed.flag() + ".hint"), x + 14, y) + 6;
        text(g, ago(when(deed)).copy().withStyle(ChatFormatting.ITALIC), x + 14, y);
    }

    private static net.minecraft.network.chat.MutableComponent name(Chapter chapter) {
        return Component.translatable("diary.iamababymod.chapter." + chapter.name().toLowerCase(Locale.ROOT));
    }

    private static Component ago(int days) {
        return switch (days) {
            case Diary.NEVER -> Component.translatable("diary.iamababymod.never");
            case Diary.LONG_AGO -> Component.translatable("diary.iamababymod.once");
            case 0 -> Component.translatable("diary.iamababymod.today");
            case 1 -> Component.translatable("diary.iamababymod.yesterday");
            default -> Component.translatable("diary.iamababymod.ago", days);
        };
    }

    private void mood(GuiGraphics g) {
        Mood mood = Mood.values()[Mth.clamp(diary.mood(), 0, Mood.values().length - 1)];
        center(g, Component.translatable("diary.iamababymod.now").withStyle(ChatFormatting.BOLD), left, top + 9);
        NotebookArt.pencil(g, "mood_" + mood.id(), left + PAGE / 2 - 26, top + 23);
        center(g, Component.translatable("mood.iamababymod." + mood.id()).withStyle(ChatFormatting.BOLD), left, top + 80);
        int y = text(g, Component.translatable("mood.iamababymod." + mood.id() + ".desc"), left + 14, top + 94);
        y = Math.max(y + 6, top + 142);
        g.drawString(font, Component.translatable("diary.iamababymod.fun"), left + 14, y, INK, false);
        NotebookArt.bar(g, left + 72, y + 1, 62, 5, diary.fun(), 0xFFFF8FB4);
        g.drawString(font, Component.translatable("diary.iamababymod.rest"), left + 14, y + 14, INK, false);
        NotebookArt.bar(g, left + 72, y + 15, 62, 5, diary.rest(), 0xFF8EC5F2);
    }

    private void total(GuiGraphics g) {
        int x = left + PAGE, all = 0;
        center(g, title.copy().withStyle(ChatFormatting.BOLD), x, top + 9);
        for (Chapter chapter : Chapter.values()) {
            List<Deed> deeds = Deed.in(chapter);
            int done = (int) deeds.stream().filter(this::done).count(), y = top + 34 + chapter.ordinal() * 22;
            all += done;
            g.drawString(font, name(chapter), x + 14, y, INK, false);
            String count = done + "/" + deeds.size();
            g.drawString(font, count, x + PAGE - 30 - font.width(count), y, INK, false);
            NotebookArt.bar(g, x + 15, y + 11, PAGE - 46, 3, done * 100 / deeds.size(), TABS[chapter.ordinal() + 1]);
            NotebookArt.pencil(g, (diary.stickers() >> chapter.ordinal() & 1) != 0 ? "star" : "star_empty", x + PAGE - 25, y - 2);
        }
        text(g, Component.translatable(all == Deed.values().length ? "diary.iamababymod.full" : "diary.iamababymod.count", all, Deed.values().length), x + 14, top + 150);
    }

    private void center(GuiGraphics g, Component text, int x, int y) {
        g.drawString(font, text, x + (PAGE - font.width(text)) / 2, y, INK, false);
    }

    private int text(GuiGraphics g, Component text, int x, int y) {
        for (FormattedCharSequence line : font.split(text, PAGE - 28)) {
            g.drawString(font, line, x, y, INK, false);
            y += 11;
        }
        return y;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
