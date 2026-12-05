package dev.lapeace;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public final class Sounds {
    public static void play(String name) {
        Config c = LapeaceClient.config;
        if (!c.sounds || name.equals("off")) return;
        SoundEvent sound;
        if (c.vanillaSounds) {
            sound = name.equals("bigwin") ? SoundEvents.TOTEM_USE : SoundEvents.PLAYER_LEVELUP;
        } else {
            sound = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("lapeace", name));
        }
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, 1.0f, 1.0f));
    }
}
