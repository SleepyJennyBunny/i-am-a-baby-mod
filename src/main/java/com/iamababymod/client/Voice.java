package com.iamababymod.client;

import com.iamababymod.MyMod;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

/** Голос няни на языке игры: на русском говорит по-русски, на любом другом по-английски, как и все надписи. */
public final class Voice {
    /** Возгласы со словами. Остальные («Кия!», «Уиии!», писк, мурлыканье) понятны без перевода. */
    public static final Set<String> SPOKEN = Set.of("nanny_oh", "nanny_hey", "nanny_ah", "nanny_stop", "nanny_got", "nanny_seek", "nanny_found", "nanny_smile",
            "nanny_bday", "nanny_candles", "nanny_forme", "nanny_sisters", "nanny_together");
    private static final String FOLDER = "en.";

    private Voice() {}

    public static ResourceLocation english(String name) {
        return MyMod.id(FOLDER + name);
    }

    public static void onPlay(PlaySoundEvent event) {
        SoundInstance sound = event.getSound();
        if (sound == null || !sound.getLocation().getNamespace().equals(MyMod.MOD_ID) || !SPOKEN.contains(sound.getLocation().getPath())
                || Minecraft.getInstance().getLanguageManager().getSelected().equals("ru_ru")) {
            return;
        }
        SoundManager sounds = Minecraft.getInstance().getSoundManager();
        ResourceLocation id = english(sound.getLocation().getPath());
        WeighedSoundEvents found = sounds.getSoundEvent(id);
        if (found == null || sound.resolve(sounds) == null) { // громкость и высоту можно спросить только после resolve
            return;
        }
        event.setSound(new SimpleSoundInstance(id, sound.getSource(), sound.getVolume(), sound.getPitch(), SoundInstance.createUnseededRandom(), sound.isLooping(), sound.getDelay(),
                sound.getAttenuation(), sound.getX(), sound.getY(), sound.getZ(), sound.isRelative()));
    }
}
