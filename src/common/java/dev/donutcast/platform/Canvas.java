package dev.donutcast.platform;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** The drawing calls that differ between Minecraft versions. */
public interface Canvas {
    int width();
    int height();
    void fill(int x1, int y1, int x2, int y2, int color);
    void text(Font font, Component text, int x, int y, int color);
    void item(ItemStack stack, int x, int y);
    void push(float x, float y, float scale);
    void pop();
}
