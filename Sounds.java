package dev.donutcast;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public final class Sounds {
    private Sounds() {}

    public static void play(String name) {
        Config c = DonutCast.config;
        if (!c.sound || c.volume <= 0) return;
        play(name, 1f, c.volume / 100f);
    }

    public static void click() {
        Config c = DonutCast.config;
        if (c.clickSound && c.volume > 0) play("donate", 1.6f, c.volume / 400f);
    }

    private static void play(String name, float pitch, float volume) {
        SoundEvent event = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(DonutCast.ID, name));
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(event, pitch, volume));
    }
}
