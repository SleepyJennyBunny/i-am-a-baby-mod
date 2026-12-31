package com.iamababymod.client;

import com.iamababymod.MyMod;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.VersionChecker;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Мила один раз за запуск игры говорит в чате, что вышла новая версия. Сверяет сам NeoForge (updateJSONURL в neoforge.mods.toml),
 * в своём потоке; нет интернета или сайт молчит, и мы молчим. Выключается там же, где у всех модов: versionCheck в config/fml.toml.
 */
public final class News {
    private static final String SITE = "https://imababyofficial.space";
    /** Сначала дать осмотреться в мире: пять секунд. */
    private static final int WAIT = 100;
    private static int inWorld;
    private static boolean told;

    private News() {
    }

    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (told || mc.player == null) {
            inWorld = 0;
            return;
        }
        if (++inWorld < WAIT || inWorld % 20 != 0 || mc.screen != null) {
            return;
        }
        var info = ModList.get().getModContainerById(MyMod.MOD_ID).orElseThrow().getModInfo();
        var found = VersionChecker.getResult(info);
        if (found.status() == VersionChecker.Status.PENDING) {
            return; // ответ ещё в пути
        }
        told = true;
        boolean old = found.status() == VersionChecker.Status.OUTDATED || found.status() == VersionChecker.Status.BETA_OUTDATED;
        String fresh = String.valueOf(found.target());
        if (!old || !fresh.matches("[0-9][0-9A-Za-z.+-]{0,19}")) {
            return;
        }
        Component link = Component.translatable("news.iamababymod.link").withStyle(s -> s.withColor(ChatFormatting.AQUA).withUnderlined(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, SITE)) // адрес всегда свой, а не из ответа
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal(SITE))));
        mc.gui.getChat().addMessage(Component.translatable("news.iamababymod.update", fresh, info.getVersion().toString()).withStyle(ChatFormatting.LIGHT_PURPLE).append(" ").append(link));
    }
}
