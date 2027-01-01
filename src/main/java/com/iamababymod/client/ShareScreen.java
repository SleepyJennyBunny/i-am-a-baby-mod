package com.iamababymod.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.iamababymod.Config;
import com.iamababymod.diaper.Drawing;
import com.iamababymod.diaper.Share;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** Конверт для рисунка: что полетит, куда и кто увидит. Пока малыш не нажал «Отправить», никуда ничего не уходит. */
public class ShareScreen extends Screen {
    /** Адрес свой, а не с сервера. Для проверки: -Diamababymod.site=http://127.0.0.1:8138 */
    private static final String SITE = System.getProperty("iamababymod.site", "https://imababyofficial.space");
    private static final Set<String> LANGUAGES = Set.of("ru", "en", "es", "ja", "zh");
    private static final int PICTURE = 72, NAME = 24, WORDS = 500, LETTER = 42, WAIT = 10;
    private static final String[] NOTES = {"where", "what", "care"};
    private static final int[] COLORS = {0xFFE9F0, 0xC9BFD6, 0xFFD9A0};
    private static HttpClient web;

    private final Drawing drawing;
    private EditBox name;
    /** Письмецо к рисунку: его читает только хозяин сайта. */
    private MultiLineEditBox letter;
    private Button send, close;
    /** Ключ слова внизу: пусто, sending, ok, ban, limit, full, fail. */
    private String state = "";
    private int left, top, panelWidth, panelHeight, notes, ticks;

    private ShareScreen(Drawing drawing) {
        super(Component.translatable("gui.iamababymod.share"));
        this.drawing = drawing;
    }

    public static void open(Drawing drawing) {
        if (Config.SHARE_DRAWINGS.get()) {
            Minecraft.getInstance().setScreen(new ShareScreen(drawing));
        }
    }

    @Override
    protected void init() {
        panelWidth = Math.min(340, width - 12);
        notes = 0;
        for (String note : NOTES) {
            notes += font.split(note(note), textWidth()).size() * 9 + 4;
        }
        panelHeight = 22 + Math.max(PICTURE + 4, notes) + 24 + LETTER + 38;
        left = (width - panelWidth) / 2;
        top = Math.max(2, (height - panelHeight) / 2);
        int y = top + panelHeight - 62 - LETTER, half = (panelWidth - 20) / 2;
        String typed = name == null ? "" : name.getValue(), written = letter == null ? "" : letter.getValue();
        name = new EditBox(font, left + 9, y, panelWidth - 18, 18, Component.translatable("gui.iamababymod.share.name"));
        name.setMaxLength(NAME);
        name.setHint(Component.translatable("gui.iamababymod.share.name").withStyle(ChatFormatting.DARK_GRAY));
        name.setValue(typed);
        addRenderableWidget(name);
        letter = new MultiLineEditBox(font, left + 8, y + 22, panelWidth - 16, LETTER, Component.translatable("gui.iamababymod.share.letter"), Component.translatable("gui.iamababymod.share.letter"));
        letter.setCharacterLimit(WORDS);
        letter.setValue(written);
        addRenderableWidget(letter);
        send = addRenderableWidget(Button.builder(Component.translatable("gui.iamababymod.share.send"), b -> send()).bounds(left + 8, top + panelHeight - 24, half, 18).build());
        close = addRenderableWidget(Button.builder(Component.empty(), b -> onClose()).bounds(left + 12 + half, top + panelHeight - 24, half, 18).build());
        update();
    }

    private int textWidth() {
        return panelWidth - PICTURE - 24;
    }

    private static Component note(String key) {
        return Component.translatable("gui.iamababymod.share." + key);
    }

    private void update() {
        boolean over = state.equals("ok") || state.equals("ban") || state.equals("limit") || state.equals("full");
        send.active = ticks >= WAIT && !over && !state.equals("sending"); // сразу не нажать: вдруг это второй щелчок по ответу няне
        boolean write = !over && !state.equals("sending");
        name.setEditable(write);
        letter.active = write;
        if (!write && getFocused() == letter) {
            setFocused(null);
        }
        close.setMessage(Component.translatable(over ? "gui.iamababymod.share.close" : "gui.iamababymod.share.no"));
    }

    @Override
    public void tick() {
        ticks++;
        update();
    }

    private void send() {
        state = "sending";
        update();
        String chosen = minecraft.getLanguageManager().getSelected(), lang = chosen.length() > 2 ? chosen.substring(0, 2) : chosen;
        JsonObject mail = new JsonObject();
        mail.addProperty("do", "game");
        mail.addProperty("pic", Share.pack(drawing.cells()));
        mail.addProperty("name", name.getValue().strip());
        mail.addProperty("text", letter.getValue().strip());
        mail.addProperty("lang", LANGUAGES.contains(lang) ? lang : "en");
        web = web == null ? HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NORMAL).build() : web;
        HttpRequest request = HttpRequest.newBuilder(URI.create(SITE + "/api/nanny/")).timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(mail.toString())).build();
        Minecraft mc = minecraft;
        web.sendAsync(request, HttpResponse.BodyHandlers.ofString()).handle((r, e) -> e != null ? "fail" : answer(r.statusCode(), r.body())).thenAccept(result -> mc.execute(() -> done(mc, result)));
    }

    private static String answer(int status, String body) {
        try {
            JsonObject out = JsonParser.parseString(body).getAsJsonObject();
            if (status == 200 && out.has("ok")) {
                return "ok";
            }
            String error = out.get("error").getAsString();
            return Set.of("ban", "limit", "full").contains(error) ? error : "fail";
        } catch (RuntimeException e) {
            return "fail";
        }
    }

    private void done(Minecraft mc, String result) {
        state = result;
        if (mc.screen == this) {
            update();
        } else if (mc.player != null) { // экран закрыли раньше, чем пришёл ответ
            mc.gui.getChat().addMessage(note(result).copy().withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    public String stateForTest() {
        return state;
    }

    public void writeForTest(String author, String words) {
        name.setValue(author);
        letter.setValue(words);
    }

    public void sendForTest() {
        send.onPress();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.renderBackground(g, mouseX, mouseY, partial);
        g.fill(left - 1, top - 1, left + panelWidth + 1, top + panelHeight + 1, 0xFFF7B6CC);
        g.fill(left, top, left + panelWidth, top + panelHeight, 0xF02B2036);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        g.drawCenteredString(font, title, left + panelWidth / 2, top + 7, 0xF7B6CC);
        DrawingArt.draw(g, drawing.cells(), left + 9, top + 22, PICTURE);
        int x = left + PICTURE + 16, y = top + 22;
        for (int i = 0; i < NOTES.length; i++) {
            for (FormattedCharSequence line : font.split(note(NOTES[i]), textWidth())) {
                g.drawString(font, line, x, y, COLORS[i]);
                y += 9;
            }
            y += 4;
        }
        if (!state.isEmpty()) {
            g.drawCenteredString(font, note(state), left + panelWidth / 2, top + panelHeight - 35, state.equals("ok") ? 0xA8DE62 : state.equals("sending") ? 0xFFE9F0 : 0xFF9F9F);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
