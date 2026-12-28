package com.iamababymod.client;

import com.iamababymod.MyMod;
import com.iamababymod.diaper.Album;
import com.iamababymod.diaper.Album.Kind;
import com.iamababymod.entity.NannyEntity;
import com.iamababymod.entity.NannyEntity.Action;
import com.iamababymod.entity.NannyStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

/** Альбом: слева снимок, справа подпись. Страницы переворачиваются. На снимках сам игрок и та няня, что фотографировала. */
public class AlbumScreen extends Screen {
    private static final int PAGE = 150, HIGH = 186, FLIP = 9;
    private static final int COVER = 0xFFF48FB4, COVER_DARK = 0xFFD9739B, PAPER = 0xFFFFF8EE, INK = 0x5A4460;

    /** Что вокруг на снимке: небо, земля, поза няни и картинки (имя, x, y от угла снимка, размер). */
    private record Set(int sky, int ground, Action pose, Object... props) {}

    private final Album.Open album;
    private int spread, from, turning, left, top;
    private NannyEntity model;
    private Button back, next;

    public AlbumScreen(Album.Open album) {
        super(Component.translatable("item.iamababymod.album"));
        this.album = album;
    }

    private static Set scene(Kind kind) {
        return switch (kind) {
            case MET -> new Set(0xFFBFE6FF, 0xFF9AD48A, Action.WAVE, "tree", 16, 44, 2, "cloud", 92, 18, 1);
            case READ -> new Set(0xFF4B4A80, 0xFF8C6FA8, Action.READ, "moon", 98, 20, 1, "star", 24, 18, 1, "star", 56, 12, 1);
            case CRIB -> new Set(0xFF3E3F70, 0xFF7B6AA5, Action.SING, "moon", 20, 20, 1, "teddy", 104, 74, 1, "star", 90, 14, 1);
            case PEN -> new Set(0xFFFFE3EE, 0xFFF7C6DA, Action.WAVE, "ball", 16, 80, 1, "ball", 104, 84, 1, "teddy", 104, 62, 1);
            case STROLL -> new Set(0xFFBFE6FF, 0xFF9AD48A, Action.WAVE, "tree", 104, 44, 2, "cloud", 24, 16, 1);
            case STROLL_WON -> new Set(0xFFFFE9B8, 0xFF9AD48A, Action.GIGGLE, "star", 18, 18, 2, "star", 102, 20, 2, "star", 60, 10, 1);
            case HIDE_FOUND -> new Set(0xFFC9F0DC, 0xFF86C98A, Action.GIGGLE, "tree", 16, 44, 2, "box", 102, 80, 1);
            case HIDE_WON -> new Set(0xFFC9F0DC, 0xFF86C98A, Action.COUNT, "box", 18, 80, 2, "star", 104, 18, 2);
            case SWING -> new Set(0xFFBFE6FF, 0xFF9AD48A, Action.PUSH, "cloud", 24, 20, 1, "cloud", 96, 30, 1);
            case SLIDE -> new Set(0xFFD6F0FF, 0xFF9AD48A, Action.WAVE, "rocket", 104, 40, 1, "cloud", 24, 18, 1);
            case SAND -> new Set(0xFFBFE6FF, 0xFFF0D9A0, Action.WAVE, "crab", 18, 82, 1, "cloud", 94, 18, 1);
            case CAROUSEL -> new Set(0xFFFFE3EE, 0xFF9AD48A, Action.WAVE, "sheep", 16, 78, 1, "whale", 96, 66, 1, "star", 104, 18, 1);
            case KITE -> new Set(0xFFBFE6FF, 0xFF9AD48A, Action.WAVE, "kite", 92, 14, 1, "cloud", 24, 22, 1);
            case PUDDLE -> new Set(0xFF9FB4CC, 0xFF7FA8C9, Action.GIGGLE, "drop", 20, 20, 1, "drop", 44, 12, 1, "drop", 98, 18, 1, "drop", 110, 34, 1, "puddle", 30, 96, 1);
            case SNOWMAN -> new Set(0xFFD6E8FA, 0xFFFFFFFF, Action.WAVE, "snowman", 14, 58, 2, "cloud", 94, 18, 1);
            case SLED -> new Set(0xFFD6E8FA, 0xFFFFFFFF, Action.GIGGLE, "tree", 104, 44, 2, "sled", 20, 88, 1, "cloud", 24, 18, 1);
            case FORT -> new Set(0xFFFFE9B8, 0xFFF7C6DA, Action.WAVE, "fort", 12, 64, 1, "star", 104, 18, 1);
            case PILLOW -> new Set(0xFFE6DBFF, 0xFFCDB2F5, Action.BONK, "pillow", 18, 24, 1, "pillow", 100, 44, 1, "feather", 60, 12, 1, "feather", 40, 50, 1, "feather", 112, 24, 1);
            case DREAMLAND -> new Set(0xFFF3C6EC, 0xFFFFE3F3, Action.TWIRL, "sheep", 14, 70, 1, "moon", 100, 18, 1, "star", 24, 18, 1, "star", 62, 10, 1, "cloud", 98, 84, 1);
            case DREAM_WHALE -> new Set(0xFFBDA6F2, 0xFFFFDDEB, Action.WAVE, "whale", 28, 18, 2, "note", 82, 10, 1, "star", 104, 20, 1);
            case DREAM_SEA -> new Set(0xFF8FD3F0, 0xFFF6E2B5, Action.TWIRL, "fish", 16, 24, 1, "octopus", 98, 20, 1, "bubble", 60, 14, 1, "crab", 104, 84, 1);
            case DREAM_MOON -> new Set(0xFF2A2650, 0xFFD6D6E4, Action.POSE, "rocket", 14, 22, 2, "planet", 98, 22, 1, "star", 60, 10, 1);
            case DREAM_TOY -> new Set(0xFFE9B7F0, 0xFFFFDDEB, Action.GIGGLE, "owl", 14, 22, 1, "star", 104, 18, 2, "moon", 56, 14, 1);
            case DOLLHOUSE -> new Set(0xFFFFE3EE, 0xFFE8B48A, Action.GIGGLE, "dollhouse", 14, 40, 1, "star", 104, 18, 1, "note", 60, 10, 1);
            case SISTERS -> new Set(0xFFFFE3EE, 0xFFF7C6DA, Action.TWIRL, "bracelet", 10, 14, 1, "note", 104, 20, 1, "note", 46, 10, 1, "note", 66, 20, 1);
            case SECRET -> new Set(0xFF241F3A, 0xFF4A3F66, Action.WHISPER, "bracelet", 10, 14, 1, "star", 44, 14, 1, "note", 60, 10, 1, "star", 104, 22, 1);
            case DRAWING -> new Set(0xFFFFF3D9, 0xFFF7C6DA, Action.GIGGLE, "drawing", 18, 26, 2, "star", 104, 18, 1);
            case BIRTHDAY -> new Set(0xFFFFD9E8, 0xFFCDE6FF, Action.WAVE, "cake", 104, 74, 1, "balloon", 14, 24, 1, "balloon", 108, 26, 1, "star", 60, 10, 1);
            case TEDDY_ALIVE -> new Set(0xFF3E3F70, 0xFF7B6AA5, Action.POSE, "teddy", 84, 68, 2, "moon", 100, 20, 1, "star", 20, 16, 1);
            case JUMPER_STAR -> new Set(0xFFE6DBFF, 0xFFCDB2F5, Action.TWIRL, "star", 18, 20, 2, "star", 102, 26, 2);
            case TIGHTS_RAN -> new Set(0xFFE4F1FF, 0xFFF5FAFF, Action.TIGHTS, "cloud", 24, 18, 1, "hedgehog", 104, 84, 1);
            case TIGHTS -> new Set(0xFFE4F1FF, 0xFFF5FAFF, Action.TIGHTS, "cloud", 24, 18, 1, "kitten", 104, 82, 1);
            case SAVED -> new Set(0xFF6A5A8C, 0xFF56506E, Action.PAT, "star", 20, 18, 1, "moon", 100, 20, 1);
            case KETER_MET -> new Set(0xFF241F3A, 0xFF4A3F66, Action.POSE, "star", 18, 18, 1, "star", 60, 10, 1, "star", 104, 22, 1);
            case BOSS -> new Set(0xFF8C5A7A, 0xFF5E4A60, Action.POSE, "star", 18, 18, 2, "star", 102, 18, 2);
        };
    }

    /** Обложка, снимки и последняя страничка. */
    private int spreads() {
        return album.shots().size() + 2;
    }

    @Override
    protected void init() {
        left = width / 2 - PAGE;
        top = (height - HIGH) / 2 - 8;
        back = addRenderableWidget(Button.builder(Component.literal("◀"), b -> turn(-1)).bounds(left - 2, top + HIGH + 6, 40, 18).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose()).bounds(width / 2 - 45, top + HIGH + 6, 90, 18).build());
        next = addRenderableWidget(Button.builder(Component.literal("▶"), b -> turn(1)).bounds(left + PAGE * 2 - 38, top + HIGH + 6, 40, 18).build());
        update();
    }

    private void update() {
        back.active = spread > 0;
        next.active = spread < spreads() - 1;
    }

    private void turn(int by) {
        int to = Mth.clamp(spread + by, 0, spreads() - 1);
        if (to == spread || turning > 0) {
            return;
        }
        from = spread;
        spread = to;
        turning = FLIP;
        model = null;
        update();
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1));
        if (album.nanny() >= 0) {
            PacketDistributor.sendToServer(new Album.Turn(album.nanny(), true));
        }
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        turn(dy < 0 ? 1 : -1);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == 262 || key == 263) { // стрелочки
            turn(key == 262 ? 1 : -1);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void tick() {
        if (turning > 0) {
            turning--;
        }
        if (model != null) {
            model.tickCount++;
        }
    }

    @Override
    public void removed() {
        if (album.nanny() >= 0) {
            PacketDistributor.sendToServer(new Album.Turn(album.nanny(), false));
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.renderBackground(g, mouseX, mouseY, partial);
        g.fill(left - 7, top - 6, left + PAGE * 2 + 7, top + HIGH + 5, COVER_DARK);
        g.fill(left - 6, top - 5, left + PAGE * 2 + 6, top + HIGH + 4, COVER);
        for (int i = 0; i < 3; i++) { // стопка страниц под верхней
            g.fill(left - 3 + i, top + 2 - i, left + PAGE * 2 + 3 - i, top + HIGH + 2 - i, i % 2 == 0 ? 0xFFE6D8C8 : 0xFFF5EADB);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        boolean flips = turning > 0, forward = spread > from;
        float t = flips ? Mth.clamp((FLIP - turning + partial) / FLIP, 0, 1) : 1;
        page(g, flips && forward ? from : spread, true, 1, !flips, mouseX, mouseY);
        page(g, flips && !forward ? from : spread, false, 1, !flips, mouseX, mouseY);
        if (flips) { // лист поднимается с одной стороны и ложится на другую
            boolean first = t < 0.5F;
            float wide = Math.max(0.02F, Math.abs(Mth.cos(t * Mth.PI)));
            page(g, first ? from : spread, first != forward, wide, false, mouseX, mouseY);
        }
        g.fill(left + PAGE - 1, top, left + PAGE + 1, top + HIGH, 0x30805060);
    }

    private void page(GuiGraphics g, int number, boolean leftSide, float wide, boolean alive, int mouseX, int mouseY) {
        g.pose().pushPose();
        if (wide < 1) {
            g.pose().translate(left + PAGE, 0, 200);
            g.pose().scale(wide, 1, 1);
            g.pose().translate(-(left + PAGE), 0, 0);
        }
        int x = leftSide ? left : left + PAGE;
        g.fill(x, top, x + PAGE, top + HIGH, PAPER);
        for (int i = 0; i < 10; i++) { // тень у корешка
            int sx = leftSide ? x + PAGE - 1 - i : x + i;
            g.fill(sx, top, sx + 1, top + HIGH, (0x20 - i * 3) << 24 | 0x805060);
        }
        if (wide < 1) {
            g.fill(x, top, x + PAGE, top + HIGH, (int) ((1 - wide) * 60) << 24 | 0x805060);
        }
        int shots = album.shots().size();
        if (number == 0) {
            cover(g, x, leftSide);
        } else if (number > shots) {
            last(g, x, leftSide);
        } else if (leftSide) {
            photo(g, x + 11, top + 14, album.shots().get(number - 1), alive, mouseX, mouseY);
        } else {
            caption(g, x + 14, album.shots().get(number - 1), number);
        }
        g.pose().popPose();
    }

    private void cover(GuiGraphics g, int x, boolean leftSide) {
        if (leftSide) {
            Dreams.sprite(g, "teddy", x + PAGE / 2F, top + 72, 4, 1, 1, 0, 1);
            Dreams.sprite(g, "star", x + 28, top + 34, 2, 1, 1, -12, 1);
            Dreams.sprite(g, "star", x + PAGE - 28, top + 126, 2, 1, 1, 12, 1);
            Dreams.sprite(g, "kitten", x + PAGE / 2F, top + 146, 2, 1, 1, 0, 1);
            return;
        }
        g.drawCenteredString(font, Component.empty(), x, top, INK);
        center(g, title.copy().withStyle(ChatFormatting.BOLD), x, top + 38);
        center(g, minecraft.player.getName().copy(), x, top + 54);
        text(g, Component.translatable(album.shots().isEmpty() ? "album.iamababymod.empty" : "album.iamababymod.intro"), x + 14, top + 80);
        if (album.birthday() >= 0) {
            center(g, Component.translatable(album.birthday() == 0 ? "album.iamababymod.birthday_now" : "album.iamababymod.birthday_in", album.birthday()), x, top + HIGH - 36);
        }
        center(g, Component.translatable("album.iamababymod.count", album.shots().size(), Kind.values().length), x, top + HIGH - 22);
    }

    private void last(GuiGraphics g, int x, boolean leftSide) {
        if (leftSide) {
            Dreams.sprite(g, "moon", x + PAGE / 2F, top + 80, 3, 1, 1, 0, 1);
            return;
        }
        boolean full = album.shots().size() == Kind.values().length;
        text(g, Component.translatable(full ? "album.iamababymod.full" : "album.iamababymod.more"), x + 14, top + 44);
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

    private void caption(GuiGraphics g, int x, Album.Shot shot, int number) {
        String key = "album.iamababymod." + shot.what().flag();
        int y = text(g, Component.translatable(key).withStyle(ChatFormatting.BOLD), x, top + 20) + 3;
        g.fill(x, y - 2, x + PAGE - 28, y - 1, COVER);
        y = text(g, Component.translatable(key + ".text"), x, y + 5) + 6;
        Component when = shot.day() < 0 ? Component.translatable("album.iamababymod.old") : Component.translatable("album.iamababymod.day", shot.day());
        y = text(g, when.copy().withStyle(ChatFormatting.ITALIC), x, y);
        if (shot.style() >= 0) {
            text(g, Component.translatable("album.iamababymod.by", shot.nanny()).withStyle(ChatFormatting.ITALIC), x, y);
        }
        String n = String.valueOf(number);
        g.drawString(font, n, left + PAGE * 2 - 12 - font.width(n), top + HIGH - 14, 0xB59AAE, false);
    }

    /** Снимок с белой рамкой и двумя полосками скотча. */
    private void photo(GuiGraphics g, int x, int y, Album.Shot shot, boolean alive, int mouseX, int mouseY) {
        int w = 124, h = 112;
        Set set = scene(shot.what());
        g.fill(x + 2, y + 2, x + w + 6, y + h + 26, 0x30805060);
        g.fill(x, y, x + w + 4, y + h + 24, 0xFFFFFFFF);
        x += 2;
        y += 4;
        g.fillGradient(x + 2, y, x + w - 2, y + 78, set.sky, mix(set.sky, 0xFFFFFFFF));
        g.fillGradient(x + 2, y + 78, x + w - 2, y + h, mix(set.ground, 0xFFFFFFFF), set.ground);
        for (int i = 0; i + 3 < set.props.length; i += 4) {
            Dreams.sprite(g, (String) set.props[i], x + (int) set.props[i + 1], y + (int) set.props[i + 2], (int) set.props[i + 3], 1, 1, 0, 1);
        }
        if (alive && minecraft.player != null) {
            boolean pair = shot.style() >= 0;
            NannyRenderer.portrait = true;
            if (pair) {
                if (model == null) {
                    model = new NannyEntity(MyMod.NANNY.get(), minecraft.level);
                    model.setStyle(NannyStyle.values()[Math.min(shot.style(), NannyStyle.values().length - 1)]);
                    model.act(set.pose, 100000);
                    model.feel(NannyEntity.Mood.HAPPY, 100000);
                }
                InventoryScreen.renderEntityInInventoryFollowsMouse(g, x + 56, y + 14, x + 112, y + h - 4, 38, 0.06F, mouseX, mouseY, model);
            }
            int px = pair ? x + 14 : x + 34;
            InventoryScreen.renderEntityInInventoryFollowsMouse(g, px, y + 20, px + 54, y + h, 36, 0.06F, mouseX, mouseY, minecraft.player);
            NannyRenderer.portrait = false;
        }
        Component name = Component.translatable("album.iamababymod." + shot.what().flag());
        FormattedCharSequence line = font.split(name, w - 4).getFirst();
        g.drawString(font, line, x + (w - font.width(line)) / 2, y + h + 6, 0xD9739B, false);
        g.fill(x - 6, y - 8, x + 18, y, 0xA0A9DBFA);
        g.fill(x + w - 16, y - 8, x + w + 8, y, 0xA0FFB3CE);
    }

    private static int mix(int a, int b) {
        return 0xFF000000 | ((a & 0xFEFEFE) >> 1) + ((b & 0xFEFEFE) >> 1);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
