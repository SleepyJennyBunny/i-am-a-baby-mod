package com.iamababymod.client;

import com.iamababymod.entity.NannyAnswerPayload;
import com.iamababymod.entity.NannyDialogPayload;
import com.iamababymod.entity.NannyDialogPayload.Option;
import com.iamababymod.entity.NannyEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Разговор с няней: её слова, под ними реплики игрока строчками и строка для своих слов. Лавка и характер — два маленьких значка. */
public class NannyScreen extends Screen {
    private static final int PORTRAIT = 62, TEXT_HEIGHT = 66, ROW = 21, SERVICE = 15;
    private static final String[] TRAITS = {"playful", "talkative", "caring", "bold"};

    private final NannyEntity nanny;
    private NannyDialogPayload dialog;
    private EditBox input;
    private String said = "";
    private int ticks;
    private int scroll;
    /** Открыты ползунки характера. */
    private boolean temper;
    private final int[] traits = new int[TRAITS.length];
    private int left, top, panelWidth, panelHeight;

    private NannyScreen(NannyEntity nanny, NannyDialogPayload dialog) {
        super(title(nanny, dialog));
        this.nanny = nanny;
        this.dialog = dialog;
    }

    /** Кто она на самом деле, видно только тому, кому она рассказала (бит 16 в hearts). */
    private static Component title(NannyEntity nanny, NannyDialogPayload p) {
        return (p.hearts() & 16) != 0 ? Component.translatable("nanny.iamababymod.title", nanny.getDisplayName(), nanny.getStyle().sefira()) : nanny.getDisplayName();
    }

    /** Пришли слова няни: открыть окно, обновить его или закрыть. */
    public static void show(NannyDialogPayload p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        NannyScreen open = mc.screen instanceof NannyScreen s && s.nanny.getId() == p.entityId() ? s : null;
        if (p.options().isEmpty()) {
            if (open != null) {
                mc.setScreen(null);
            }
        } else if (open != null) {
            open.dialog = p;
            open.ticks = 0;
            open.scroll = 0;
            open.temper = false;
            open.rebuildWidgets();
        } else if (mc.level.getEntity(p.entityId()) instanceof NannyEntity nanny && (mc.screen == null || !p.fromNanny())) {
            mc.player.lookAt(EntityAnchorArgument.Anchor.EYES, nanny.getEyePosition());
            mc.setScreen(new NannyScreen(nanny, p));
        } else {
            send(p.entityId(), "close", 0, ""); // игрок занят другим окном
        }
    }

    private static void send(int id, String action, int number, String text) {
        PacketDistributor.sendToServer(new NannyAnswerPayload(id, action, number, text));
    }

    /** Реплики игрока — строчками во всю ширину, служебные слова (пойдём, подарок, пока) — короткими внизу. */
    private static boolean isReply(Option o) {
        return switch (o.action()) {
            case "topic", "answer", "book" -> true;
            default -> false;
        };
    }

    private static boolean isIcon(Option o) {
        return o.action().equals("shop") || o.action().equals("temper");
    }

    @Override
    protected void init() {
        panelWidth = Math.min(330, width - 12);
        List<Option> replies = dialog.options().stream().filter(NannyScreen::isReply).toList();
        List<Option> service = dialog.options().stream().filter(o -> !isReply(o) && !isIcon(o)).toList();
        int inner = panelWidth - 16, body = 0;
        List<int[]> spots = new ArrayList<>();
        if (temper) {
            body = (TRAITS.length / 2 + 1) * ROW;
        } else {
            for (Option o : replies) {
                body += Line.height(font, o, inner) + 1;
            }
            int x = 0, y = body + 2;
            for (Option o : service) {
                int w = font.width(o.label()) + 14;
                if (x > 0 && x + w > inner) {
                    x = 0;
                    y += SERVICE + 2;
                }
                spots.add(new int[] {x, y, w});
                x += w + 4;
            }
            body = service.isEmpty() ? body : y + SERVICE;
        }
        panelHeight = 22 + TEXT_HEIGHT + body + 30;
        left = (width - panelWidth) / 2;
        top = Math.max(2, (height - panelHeight) / 2);
        int y0 = top + 22 + TEXT_HEIGHT, half = (inner - 4) / 2;
        if (temper) {
            for (int i = 0; i < TRAITS.length; i++) {
                addRenderableWidget(new TraitSlider(i, left + 8 + i % 2 * (half + 4), y0 + i / 2 * ROW, half));
            }
            int y1 = y0 + TRAITS.length / 2 * ROW;
            addRenderableWidget(Button.builder(Component.translatable("nanny.iamababymod.button.temper_done"), b -> {
                said = "";
                send(nanny.getId(), "temper", traits[0] | traits[1] << 7 | traits[2] << 14 | traits[3] << 21, "");
            }).bounds(left + 8, y1, half, 19).build());
            addRenderableWidget(Button.builder(Component.translatable("nanny.iamababymod.button.back"), b -> toggleTemper(false)).bounds(left + 12 + half, y1, half, 19).build());
        } else {
            int y = y0;
            for (Option o : replies) {
                Line line = new Line(o, left + 8, y, inner, Line.height(font, o, inner), true);
                addRenderableWidget(line);
                y += line.getHeight() + 1;
            }
            for (int i = 0; i < service.size(); i++) {
                int[] s = spots.get(i);
                addRenderableWidget(new Line(service.get(i), left + 8 + s[0], y0 + s[1], s[2], SERVICE, false));
            }
            int icon = left + panelWidth - 18;
            for (String action : new String[] {"temper", "shop"}) {
                for (Option o : dialog.options()) {
                    if (o.action().equals(action)) {
                        addRenderableWidget(Button.builder(Component.literal(action.equals("shop") ? "$" : "\u2699"), b -> choose(o)).bounds(icon, top + 2, 16, 15)
                                .tooltip(Tooltip.create(Component.translatable("nanny.iamababymod.button." + action + ".hint"))).build());
                        icon -= 18;
                    }
                }
            }
        }
        int y = top + panelHeight - 25;
        String typed = input == null ? "" : input.getValue();
        input = new EditBox(font, left + 9, y, panelWidth - 90, 18, Component.translatable("nanny.iamababymod.input"));
        input.setMaxLength(NannyAnswerPayload.MAX_TEXT / 2);
        input.setHint(Component.translatable("nanny.iamababymod.input").withStyle(ChatFormatting.DARK_GRAY));
        input.setValue(typed);
        addRenderableWidget(input);
        addRenderableWidget(Button.builder(Component.translatable("nanny.iamababymod.send"), b -> sendText())
                .bounds(left + panelWidth - 77, y - 1, 69, 20).tooltip(Tooltip.create(Component.translatable("nanny.iamababymod.send.hint"))).build());
        setInitialFocus(input);
    }

    /** Реплика без кнопочной рамки: просто строчка, которая светлеет под мышкой. */
    private class Line extends Button {
        private final boolean reply;

        Line(Option option, int x, int y, int w, int h, boolean reply) {
            super(x, y, w, h, option.label(), b -> choose(option), DEFAULT_NARRATION);
            this.reply = reply;
        }

        static int height(net.minecraft.client.gui.Font font, Option option, int w) {
            return font.split(option.label(), w - 16).size() * 10 + 4;
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
            boolean hot = isHoveredOrFocused();
            g.fill(getX(), getY(), getX() + width, getY() + height, hot ? 0x70F7B6CC : reply ? 0x30FFFFFF : 0x18FFFFFF);
            if (!reply) {
                g.drawCenteredString(font, getMessage(), getX() + width / 2, getY() + 4, hot ? 0xFFFFFF : 0xC9BFD6);
                return;
            }
            g.drawString(font, "›", getX() + 4, getY() + 3, 0xF7B6CC);
            int y = getY() + 3;
            for (FormattedCharSequence line : font.split(getMessage(), width - 16)) {
                g.drawString(font, line, getX() + 12, y, hot ? 0xFFFFFF : 0xFFE9F0);
                y += 10;
            }
        }
    }

    private void toggleTemper(boolean open) {
        temper = open;
        for (int i = 0; i < traits.length && i < dialog.traits().size(); i++) {
            traits[i] = dialog.traits().get(i);
        }
        rebuildWidgets();
    }

    private class TraitSlider extends AbstractSliderButton {
        private final int trait;

        TraitSlider(int trait, int x, int y, int width) {
            super(x, y, width, 19, Component.empty(), traits[trait] / 100.0);
            this.trait = trait;
            setTooltip(Tooltip.create(Component.translatable("nanny.iamababymod.trait." + TRAITS[trait] + ".hint")));
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable("nanny.iamababymod.trait." + TRAITS[trait], traits[trait]));
        }

        @Override
        protected void applyValue() {
            traits[trait] = (int) Math.round(value * 100);
        }
    }

    private void choose(Option option) {
        if (option.action().equals("temper")) {
            toggleTemper(true);
            return;
        }
        said = option.label().getString();
        send(nanny.getId(), option.action(), option.number(), "");
    }

    private void sendText() {
        String text = input.getValue().strip();
        if (text.isEmpty()) {
            return;
        }
        input.setValue("");
        Option match = match(text);
        if (match != null) {
            choose(match);
        }
        said = text;
        if (match == null) {
            send(nanny.getId(), "text", 0, text);
        }
    }

    /** Свои слова похожи на один из предложенных ответов? Можно написать и просто его номер. */
    private Option match(String text) {
        List<Option> answers = dialog.options().stream().filter(o -> o.action().equals("answer") || o.action().equals("book")).toList();
        if (text.matches("\\d") && text.charAt(0) >= '1' && text.charAt(0) - '1' < answers.size()) {
            return answers.get(text.charAt(0) - '1');
        }
        List<String> words = stems(text);
        Option best = null;
        double bestScore = 0.55; // лучше переспросить, чем ответить не на то
        for (Option o : answers) {
            List<String> label = stems(o.label().getString());
            double common = label.stream().filter(words::contains).count();
            double score = label.isEmpty() || words.isEmpty() || common / words.size() < 0.5 ? 0 : common / label.size();
            if (score > bestScore) {
                bestScore = score;
                best = o;
            }
        }
        return best;
    }

    private static List<String> stems(String text) {
        List<String> out = new ArrayList<>();
        for (String word : text.toLowerCase(Locale.ROOT).replace('ё', 'е').split("[^\\p{L}\\d]+")) {
            if (word.length() >= 3) {
                out.add(word.substring(0, Math.min(4, word.length())));
            }
        }
        return out;
    }

    @Override
    public void tick() {
        ticks++;
        if (!nanny.isAlive() || minecraft.player == null || nanny.distanceToSqr(minecraft.player) > 100) {
            onClose();
        }
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if ((key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) && input.isFocused()) {
            sendText();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        scroll = Math.max(0, scroll - (int) Math.signum(dy));
        return true;
    }

    /** Мир остаётся виден: затемняется только само окно. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        g.fill(left, top, left + panelWidth, top + panelHeight, 0xA8141420);
        g.renderOutline(left, top, panelWidth, panelHeight, 0xC0F7B6CC);
        g.fill(left + 1, top + 1, left + panelWidth - 1, top + 18, 0x60F487AC);
        g.fill(left + 8, top + 22, left + 8 + PORTRAIT - 4, top + 18 + TEXT_HEIGHT, 0x50FFFFFF);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        g.drawString(font, title(nanny, dialog), left + 8, top + 6, 0xFFFFFF);
        for (int i = 0; i < 6; i++) { // сердечки дружбы, по одному за уровень
            g.drawString(font, "❤", left + panelWidth - 112 + i * 11, top + 6, i < (dialog.hearts() & 15) ? 0xFF7FA6 : 0x50505C);
        }
        NannyRenderer.portrait = true;
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, left + 8, top + 22, left + 4 + PORTRAIT, top + 18 + TEXT_HEIGHT, 44, 0.42F, mouseX, mouseY, nanny);
        NannyRenderer.portrait = false;
        int x = left + 10 + PORTRAIT, w = panelWidth - PORTRAIT - 20, bottom = top + 18 + TEXT_HEIGHT;
        List<FormattedCharSequence> text = new ArrayList<>();
        if (!said.isEmpty()) {
            text.addAll(font.split(Component.translatable("nanny.iamababymod.you", said).withStyle(ChatFormatting.GRAY), w));
        }
        int budget = ticks * 3; // слова появляются постепенно
        for (Component line : dialog.lines()) {
            String full = line.getString();
            if (budget <= 0) {
                break;
            }
            text.addAll(font.split(budget >= full.length() ? line : Component.literal(full.substring(0, budget)).withStyle(line.getStyle()), w));
            budget -= full.length();
        }
        int visible = (bottom - top - 22) / 10;
        scroll = Mth.clamp(scroll, 0, Math.max(0, text.size() - visible));
        for (int i = 0; i < Math.min(visible, text.size() - scroll); i++) {
            g.drawString(font, text.get(i + scroll), x, top + 23 + i * 10, 0xFFFFFF);
        }
        if (text.size() > visible + scroll) {
            g.drawString(font, "▼", left + panelWidth - 14, bottom - 9, 0xF7B6CC);
        }
    }

    @Override
    public void onClose() {
        send(nanny.getId(), "bye", 0, "");
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
