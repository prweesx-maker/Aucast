package dev.donutcast.platform;

import com.mojang.blaze3d.platform.InputConstants;
import dev.donutcast.DonutCast;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import java.util.function.Consumer;

public final class Compat {
    private static KeyMapping.Category category;

    private Compat() {}

    public static KeyMapping key(String name, char letter) {
        if (category == null) category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(DonutCast.ID, "main"));
        int code = letter == 'J' ? GLFW.GLFW_KEY_J : GLFW.GLFW_KEY_K;
        return KeyBindingHelper.registerKeyBinding(new KeyMapping(name, InputConstants.Type.KEYSYM, code, category));
    }

    public static void hud(Consumer<Canvas> draw) {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(DonutCast.ID, "hud"), (g, delta) -> draw.accept(new Gfx(g)));
    }

    public static void open(Screen screen) {
        Minecraft.getInstance().setScreen(screen);
    }
}
