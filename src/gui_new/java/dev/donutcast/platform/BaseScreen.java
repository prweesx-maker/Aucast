package dev.donutcast.platform;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public abstract class BaseScreen extends Screen {
    protected BaseScreen(Component title) { super(title); }

    /** Drawn under the buttons. */
    protected void drawBack(Canvas c) {}
    /** Drawn over the buttons. */
    protected void drawFront(Canvas c) {}

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        drawBack(new Gfx(g));
        super.extractRenderState(g, mouseX, mouseY, delta);
        drawFront(new Gfx(g));
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
