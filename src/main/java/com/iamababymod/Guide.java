package com.iamababymod;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.neoforged.fml.loading.FMLPaths;

/** Кладёт путеводитель из мода в config/iamababymod, на русском и на английском: там всё о моде и советы для ИИ-помощника. О нём рассказывает Кетер. */
public final class Guide {
    public static final String[] FILES = {"MOD_GUIDE.md", "MOD_GUIDE_EN.md"};

    private Guide() {}

    static void write() {
        for (String name : FILES) {
            Path file = FMLPaths.CONFIGDIR.get().resolve("iamababymod/" + name);
            try (var in = Guide.class.getResourceAsStream("/" + name)) {
                if (in != null) {
                    Files.createDirectories(file.getParent());
                    Files.copy(in, file, StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException e) {
                LogUtils.getLogger().warn("Не вышло записать {}", file, e);
            }
        }
    }
}
