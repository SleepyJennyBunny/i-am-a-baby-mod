package com.iamababymod.client;

import com.iamababymod.block.TvBlock;
import com.iamababymod.block.TvBlock.Control;
import java.nio.file.Path;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jcodec.api.FrameGrab;
import org.jcodec.common.DemuxerTrackMeta;
import org.jcodec.common.io.SeekableByteChannel;

/** Пульт: слева список видео с галочками и порядком, справа что идёт, громкость и настройки. Файлы можно бросать прямо в окно. */
public class TvScreen extends Screen {
    private static final int WIDE = 340, HIGH = 206, LIST = 190, ROW = 18, ROWS = 9;
    private static final int FRAME = 0xFFFF9DBD, FRAME_DARK = 0xFFE8789C, PAPER = 0xFFFFF8EE, INK = 0xFF5A4460, FAINT = 0xFFB59AAE, BLUE = 0xFF9CCBF2, BLUE_DARK = 0xFF6FA4D3;
    private static volatile boolean probing;

    private final BlockPos pos;
    private List<String> list = List.of();
    private int left, top, scroll, volume = -1;
    private Button pause;
    private long told;
    private Component note = Component.empty();

    public TvScreen(BlockPos pos) {
        super(Component.translatable("block.iamababymod.tv"));
        this.pos = pos;
    }

    @Nullable
    private TvBlock.Entity tv() {
        return minecraft.level != null && minecraft.level.getBlockEntity(pos) instanceof TvBlock.Entity tv ? tv : null;
    }

    private void send(int what, String video, int value) {
        PacketDistributor.sendToServer(new Control(pos, what, video, value));
    }

    @Override
    protected void init() {
        left = (width - WIDE) / 2;
        top = (height - HIGH) / 2;
        refresh();
        int x = left + LIST + 14, w = WIDE - LIST - 24;
        int key = (w - 9) / 4;
        button("⏮", "prev", x, top + 74, key, () -> send(Control.PLAY, TvLibrary.step(now(), -1), 0));
        pause = button("⏸", "pause", x + key + 3, top + 74, key, () -> {
            if (now().isEmpty()) {
                TvClient.start(pos, false);
            } else {
                send(Control.PAUSE, "", 0);
            }
        });
        button("⏹", "stop", x + (key + 3) * 2, top + 74, key, () -> send(Control.STOP, "", 0));
        button("⏭", "next", x + (key + 3) * 3, top + 74, key, () -> send(Control.PLAY, TvLibrary.step(now(), 1), 0));
        addRenderableWidget(Button.builder(mode(), b -> {
            TvLibrary.Mode[] all = TvLibrary.Mode.values();
            TvLibrary.mode(all[(TvLibrary.mode().ordinal() + 1) % all.length]);
            b.setMessage(mode());
        }).bounds(x, top + 122, w, 18).build());
        addRenderableWidget(Button.builder(nanny(), b -> {
            TvLibrary.nanny(!TvLibrary.nanny());
            b.setMessage(nanny());
        }).bounds(x, top + 143, w, 18).tooltip(Tooltip.create(Component.translatable("tv.iamababymod.nanny.tip"))).build());
        addRenderableWidget(Button.builder(Component.translatable("tv.iamababymod.folder"), b -> {
            refresh();
            Util.getPlatform().openPath(TvLibrary.folder());
        }).bounds(x, top + 164, w, 18).tooltip(Tooltip.create(Component.translatable("tv.iamababymod.folder.tip"))).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose()).bounds(x, top + 185, w, 16).build());
    }

    private Button button(String sign, String name, int x, int y, int w, Runnable what) {
        return addRenderableWidget(Button.builder(Component.literal(sign), b -> what.run()).bounds(x, y, w, 18).tooltip(Tooltip.create(Component.translatable("tv.iamababymod." + name))).build());
    }

    private static Component mode() {
        return Component.translatable("tv.iamababymod.mode." + TvLibrary.mode().name().toLowerCase(java.util.Locale.ROOT));
    }

    private static Component nanny() {
        return Component.translatable(TvLibrary.nanny() ? "tv.iamababymod.nanny.on" : "tv.iamababymod.nanny.off");
    }

    private String now() {
        TvBlock.Entity tv = tv();
        return tv == null ? "" : tv.video;
    }

    /** Перечитать папку и узнать длину новых видео. */
    private void refresh() {
        list = List.copyOf(TvLibrary.scan());
        scroll = Mth.clamp(scroll, 0, Math.max(0, list.size() - ROWS));
        if (probing || list.stream().allMatch(TvLibrary.INFO::containsKey)) {
            return;
        }
        probing = true;
        List<String> ask = list;
        Util.ioPool().execute(() -> {
            try {
                for (String id : ask) {
                    TvLibrary.INFO.computeIfAbsent(id, TvScreen::probe);
                }
            } finally {
                probing = false;
            }
        });
    }

    private static TvLibrary.Info probe(String id) {
        try (SeekableByteChannel in = TvLibrary.open(id)) {
            FrameGrab grab = FrameGrab.createFrameGrab(in);
            DemuxerTrackMeta meta = grab.getVideoTrack().getMeta();
            return new TvLibrary.Info(meta.getTotalDuration(), grab.getMediaInfo().getDim().getHeight(), false);
        } catch (Throwable e) {
            return new TvLibrary.Info(0, 0, true);
        }
    }

    @Override
    public void onFilesDrop(List<Path> files) {
        int added = TvLibrary.add(files);
        note = added > 0 ? Component.translatable("tv.iamababymod.added", added) : Component.translatable("tv.iamababymod.not_video");
        told = Util.getMillis();
        refresh();
    }

    @Override
    public void tick() {
        TvBlock.Entity tv = tv();
        if (tv == null || minecraft.player.distanceToSqr(pos.getCenter()) > 100) {
            onClose();
            return;
        }
        pause.setMessage(Component.literal(tv.video.isEmpty() || tv.paused >= 0 ? "▶" : "⏸"));
        if (minecraft.level.getGameTime() % 40 == 0) { // положили файл в папку, пока пульт открыт
            refresh();
        }
    }

    // ---- Рисование ----

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        // мультик видно и за пультом: без размытия
        g.fill(0, 0, width, height, 0x50201828);
        round(g, left - 5, top - 5, WIDE + 10, HIGH + 10, FRAME_DARK);
        round(g, left - 4, top - 4, WIDE + 8, HIGH + 8, FRAME);
        round(g, left + 4, top + 20, LIST, HIGH - 24, PAPER);
        round(g, left + LIST + 10, top + 4, WIDE - LIST - 16, HIGH - 8, 0xFFFFE4EE);
        for (int i = 0; i < 3; i++) { // лампочки
            g.fill(left + LIST - 26 + i * 9, top + 8, left + LIST - 21 + i * 9, top + 13, new int[] {0xFF9ADFA6, 0xFFFFD75E, BLUE}[i]);
        }
    }

    private static void round(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + h, color);
        g.fill(x, y + 2, x + 2, y + h - 2, color);
        g.fill(x + w - 2, y + 2, x + w, y + h - 2, color);
        g.fill(x + 1, y + 1, x + 2, y + 2, color);
        g.fill(x + w - 2, y + 1, x + w - 1, y + 2, color);
        g.fill(x + 1, y + h - 2, x + 2, y + h - 1, color);
        g.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, color);
    }

    private static String length(double seconds) {
        int s = (int) Math.round(seconds);
        return s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60;
    }

    private String fit(Component text, int wide) {
        String s = text.getString();
        return font.width(s) <= wide ? s : font.plainSubstrByWidth(s, wide - font.width("…")) + "…";
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        g.drawString(font, title, left + 8, top + 7, 0xFFFFFFFF, true);
        String now = now();
        for (int i = 0; i < ROWS && i + scroll < list.size(); i++) {
            String id = list.get(i + scroll);
            int y = rowY(i);
            boolean over = over(mouseX, mouseY, left + 6, y, LIST - 8, ROW - 1), on = TvLibrary.on(id), bad = TvLibrary.INFO.get(id) instanceof TvLibrary.Info info && info.bad();
            if (id.equals(now)) {
                g.fill(left + 6, y, left + LIST + 2, y + ROW - 1, 0xFFD6EAFB);
            } else if (over) {
                g.fill(left + 6, y, left + LIST + 2, y + ROW - 1, 0xFFFFEDF3);
            }
            g.fill(left + 9, y + 4, left + 18, y + 13, on ? FRAME_DARK : FAINT);
            g.fill(left + 10, y + 5, left + 17, y + 12, on ? FRAME : 0xFFFFFFFF);
            if (on) {
                g.drawString(font, "✔", left + 10, y + 4, 0xFFFFFFFF, false);
            }
            String side = !(TvLibrary.INFO.get(id) instanceof TvLibrary.Info known) ? "…" : known.bad() ? "✖" : length(known.seconds()) + (known.heavy() ? " !" : "");
            int sideX = left + LIST - 24 - font.width(side);
            g.drawString(font, fit(TvLibrary.title(id), sideX - left - 28), left + 23, y + 5, bad || !on ? FAINT : INK, false);
            g.drawString(font, side, sideX, y + 5, bad ? 0xFFE0607A : FAINT, false);
            g.drawString(font, "▲", left + LIST - 19, y + 5, i + scroll == 0 ? 0x40B59AAE : over(mouseX, mouseY, left + LIST - 20, y, 10, ROW) ? FRAME_DARK : FAINT, false);
            g.drawString(font, "▼", left + LIST - 9, y + 5, i + scroll == list.size() - 1 ? 0x40B59AAE : over(mouseX, mouseY, left + LIST - 10, y, 10, ROW) ? FRAME_DARK : FAINT, false);
            if (over) {
                if (bad) {
                    g.renderTooltip(font, font.split(Component.translatable("tv.iamababymod.bad"), 200), mouseX, mouseY);
                } else if (TvLibrary.INFO.get(id) instanceof TvLibrary.Info known && known.heavy()) {
                    g.renderTooltip(font, font.split(Component.translatable("tv.iamababymod.heavy"), 200), mouseX, mouseY);
                } else if (TvLibrary.cartoon(id)) {
                    g.renderTooltip(font, font.split(Component.translatable("tv.iamababymod." + id + ".by"), 200), mouseX, mouseY);
                }
            }
        }
        if (list.size() > ROWS) {
            int h = ROWS * ROW, bar = Math.max(12, h * ROWS / list.size());
            int y = rowY(0) + (h - bar) * scroll / (list.size() - ROWS);
            g.fill(left + LIST + 3, y, left + LIST + 5, y + bar, FRAME_DARK);
        }
        Component hint = Util.getMillis() - told < 4000 ? note : Component.translatable("tv.iamababymod.drop");
        g.drawString(font, fit(hint, LIST - 10), left + 9, top + HIGH - 14, FAINT, false);
        side(g, now);
    }

    private int rowY(int i) {
        return top + 24 + i * ROW;
    }

    private int sideX() {
        return left + LIST + 14;
    }

    private int sideW() {
        return WIDE - LIST - 24;
    }

    private void side(GuiGraphics g, String now) {
        TvBlock.Entity tv = tv();
        if (tv == null) {
            return;
        }
        int x = sideX(), w = sideW();
        g.drawString(font, Component.translatable(now.isEmpty() ? "tv.iamababymod.off" : tv.paused >= 0 ? "tv.iamababymod.paused" : "tv.iamababymod.now"), x, top + 10, FAINT, false);
        if (!now.isEmpty()) {
            var lines = font.split(TvLibrary.title(now), w);
            for (int i = 0; i < Math.min(2, lines.size()); i++) {
                g.drawString(font, lines.get(i), x, top + 22 + i * 10, INK, false);
            }
            TvLibrary.Info info = TvLibrary.INFO.get(now);
            double time = TvClient.time(tv, 0), all = info == null ? 0 : info.seconds();
            g.fill(x, top + 60, x + w, top + 66, 0xFFFFFFFF);
            if (all > 0) {
                g.fill(x, top + 60, x + (int) (w * Mth.clamp(time / all, 0, 1)), top + 66, BLUE_DARK);
                g.drawString(font, length(Math.min(time, all)) + " / " + length(all), x, top + 48, FAINT, false);
            }
        }
        g.drawString(font, Component.translatable("tv.iamababymod.volume"), x, top + 97, INK, false);
        int loud = volume >= 0 ? volume : tv.volume, step = w / 10;
        for (int i = 0; i < 10; i++) {
            int h = 3 + i * 8 / 9;
            g.fill(x + i * step, top + 118 - h, x + i * step + step - 2, top + 118, i < loud ? BLUE_DARK : 0xFFFFFFFF);
        }
    }

    // ---- Мышка ----

    private static boolean over(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void click(float pitch) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, pitch));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) {
            return true;
        }
        for (int i = 0; i < ROWS && i + scroll < list.size(); i++) {
            int y = rowY(i);
            if (!over(mx, my, left + 6, y, LIST - 4, ROW)) {
                continue;
            }
            String id = list.get(i + scroll);
            if (mx < left + 21) {
                TvLibrary.toggle(id);
            } else if (mx >= left + LIST - 20) {
                TvLibrary.move(id, mx < left + LIST - 10 ? -1 : 1);
                refresh();
            } else {
                TvLibrary.INFO.computeIfPresent(id, (k, v) -> v.bad() ? null : v); // ещё одна попытка
                send(Control.PLAY, id, 0);
            }
            click(1.2F);
            return true;
        }
        if (over(mx, my, sideX(), top + 57, sideW(), 12) && TvLibrary.INFO.get(now()) instanceof TvLibrary.Info info && info.seconds() > 0) {
            send(Control.SEEK, "", (int) ((mx - sideX()) / sideW() * info.seconds() * 20));
            click(1.4F);
            return true;
        }
        if (over(mx, my, sideX() - 4, top + 106, sideW() + 8, 14)) {
            loud(mx);
            return true;
        }
        return false;
    }

    private void loud(double mx) {
        volume = Mth.clamp((int) Math.ceil((mx - sideX()) / (sideW() / 10)), 0, 10);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (volume >= 0) {
            loud(mx);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (volume >= 0) {
            send(Control.VOLUME, "", volume);
            volume = -1;
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        scroll = Mth.clamp(scroll - (int) Math.signum(dy), 0, Math.max(0, list.size() - ROWS));
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
