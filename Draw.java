package dev.donutcast.ui;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Drawing helpers. "alpha" fades everything except item icons. */
public final class Draw {
    public final GuiGraphicsExtractor g;
    public final Font font = Minecraft.getInstance().font;
    public float alpha = 1f;

    public Draw(GuiGraphicsExtractor g) { this.g = g; }

    public int color(int rgb, float a) {
        int v = Math.round(Math.max(0f, Math.min(1f, a * alpha)) * 255);
        return v << 24 | (rgb & 0xFFFFFF);
    }

    public static int mix(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = (int) ((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * t);
        int gr = (int) ((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * t);
        int bl = (int) ((a & 255) + ((b & 255) - (a & 255)) * t);
        return r << 16 | gr << 8 | bl;
    }

    public static float easeOut(float t) {
        t = Math.max(0f, Math.min(1f, t));
        float u = 1f - t;
        return 1f - u * u * u;
    }

    public static float overshoot(float t) {
        t = Math.max(0f, Math.min(1f, t));
        float u = t - 1f;
        return 1f + 2.7f * u * u * u + 1.7f * u * u;
    }

    public void fill(float x, float y, float w, float h, int rgb, float a) {
        if (w <= 0 || h <= 0 || a * alpha <= 0.004f) return;
        g.fill(Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + h), color(rgb, a));
    }

    /** Rounded rectangle with a left to right gradient. */
    public void round(int x, int y, int w, int h, int radius, int from, int to, float a) {
        if (w <= 0 || h <= 0 || a * alpha <= 0.004f) return;
        int r = Math.min(radius, Math.min(w, h) / 2);
        int steps = from == to ? 1 : Math.min(24, w);
        for (int i = 0; i < steps; i++) {
            int x1 = x + w * i / steps;
            int x2 = x + w * (i + 1) / steps;
            int c = color(mix(from, to, steps == 1 ? 0 : i / (steps - 1f)), a);
            // columns inside a corner are cut shorter
            int left = Math.min(x2, x + r);
            for (int cx = x1; cx < left; cx++) corner(cx, x + r - cx, y, h, r, c);
            int right = Math.max(x1, x + w - r);
            for (int cx = right; cx < x2; cx++) corner(cx, cx - (x + w - r) + 1, y, h, r, c);
            int mid1 = Math.max(x1, x + r);
            int mid2 = Math.min(x2, x + w - r);
            if (mid2 > mid1) g.fill(mid1, y, mid2, y + h, c);
        }
    }

    private void corner(int cx, int dist, int y, int h, int r, int c) {
        int inset = r - (int) Math.round(Math.sqrt(Math.max(0, r * r - (dist - 0.5) * (dist - 0.5))));
        g.fill(cx, y + inset, cx + 1, y + h - inset, c);
    }

    public void round(int x, int y, int w, int h, int radius, int rgb, float a) {
        round(x, y, w, h, radius, rgb, rgb, a);
    }

    private static Component styled(String s, boolean bold) {
        return bold ? Component.literal(s).withStyle(ChatFormatting.BOLD) : Component.literal(s);
    }

    public int width(String s, boolean bold) { return font.width(styled(s, bold)); }

    public void text(String s, float x, float y, int rgb, boolean bold, float scale, boolean shadow) {
        // text with a very low alpha would be drawn opaque by the game
        if (alpha < 0.05f || s.isEmpty()) return;
        push(x, y, scale);
        g.text(font, styled(s, bold), 0, 0, color(rgb, 1f), shadow);
        pop();
    }

    public void text(String s, float x, float y, int rgb) { text(s, x, y, rgb, false, 1f, false); }

    public void center(String s, float cx, float y, int rgb, boolean bold, float scale, boolean shadow) {
        text(s, cx - width(s, bold) * scale / 2f, y, rgb, bold, scale, shadow);
    }

    public String trim(String s, int max, boolean bold) {
        if (width(s, bold) <= max) return s;
        while (!s.isEmpty() && width(s + "..", bold) > max) s = s.substring(0, s.length() - 1);
        return s + "..";
    }

    public void push(float x, float y, float scale) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
    }

    public void rotate(float radians) { g.pose().rotate(radians); }

    public void pop() { g.pose().popMatrix(); }

    public void item(ItemStack stack, float x, float y, float size) {
        if (stack.isEmpty() || alpha < 0.35f) return;
        push(x, y, size / 16f);
        g.item(stack, 0, 0);
        pop();
    }

    /** Skin face of an online player; a head item when the player is not in the tab list. */
    public void face(String name, int x, int y, int size) {
        if (alpha < 0.35f) return;
        Minecraft client = Minecraft.getInstance();
        PlayerInfo info = client.getConnection() == null ? null : client.getConnection().getPlayerInfo(name);
        if (info == null) {
            item(new ItemStack(Items.PLAYER_HEAD), x, y, size);
            return;
        }
        Identifier skin = info.getSkin().body().texturePath();
        int tint = color(0xFFFFFF, 1f);
        g.blit(RenderPipelines.GUI_TEXTURED, skin, x, y, 8f, 8f, size, size, 8, 8, 64, 64, tint);
        g.blit(RenderPipelines.GUI_TEXTURED, skin, x, y, 40f, 8f, size, size, 8, 8, 64, 64, tint);
    }
}
