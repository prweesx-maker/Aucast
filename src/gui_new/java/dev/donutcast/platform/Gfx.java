package dev.donutcast.platform;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public record Gfx(GuiGraphicsExtractor g) implements Canvas {
    @Override public int width() { return g.guiWidth(); }
    @Override public int height() { return g.guiHeight(); }
    @Override public void fill(int x1, int y1, int x2, int y2, int color) { g.fill(x1, y1, x2, y2, color); }
    @Override public void text(Font font, Component text, int x, int y, int color) { g.text(font, text, x, y, color, true); }
    @Override public void item(ItemStack stack, int x, int y) { g.item(stack, x, y); }
    @Override public void push(float x, float y, float scale) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
    }
    @Override public void pop() { g.pose().popMatrix(); }
}
