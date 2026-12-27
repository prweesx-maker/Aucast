package dev.donutcast.ui;

import dev.donutcast.DonutCast;
import dev.donutcast.Sounds;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** A scaled 440x264 window. Widgets are drawn each frame and register their own click areas. */
public abstract class UiScreen extends Screen {
    protected static final int W = 440;
    protected static final int H = 264;
    protected static final int INK = 0x16324F;
    protected static final int MUTED = 0x5B7A99;

    private record Hit(int x, int y, int w, int h, Consumer<Float> action, boolean drag) {}

    private final List<Hit> hits = new ArrayList<>();
    private final Map<String, Float> anim = new HashMap<>();
    private Hit dragging;
    private EditBox input;
    private String focus;
    private Consumer<String> writer = s -> {};
    private final long openedAt = System.currentTimeMillis();
    private long pageAt = openedAt;
    private long lastFrame = openedAt;
    private float step;
    private float scale = 1;
    private float left;
    private float top;
    protected int mx;
    protected int my;
    protected int scroll;
    protected Draw d;

    protected UiScreen() {
        super(Component.literal("DonutCast"));
    }

    @Override
    protected void init() {
        input = new EditBox(font, -3000, -3000, 100, 12, Component.empty());
        input.setMaxLength(32);
        input.setResponder(s -> writer.accept(s));
        addRenderableWidget(input);
        focus = null;
    }

    /** Call when another page is shown, to replay the slide-in. */
    protected void transition() {
        pageAt = System.currentTimeMillis();
        scroll = 0;
        unfocus();
    }

    protected void unfocus() {
        focus = null;
        writer = s -> {};
        setFocused(null);
    }

    protected abstract void window();
    protected abstract void page();

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        if (DonutCast.config.blur) super.extractBackground(g, mouseX, mouseY, delta);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();
        step = Math.min(1f, (now - lastFrame) / 90f);
        lastFrame = now;
        float open = Draw.easeOut((now - openedAt) / 260f);
        float fit = Math.min((width - 8f) / W, (height - 8f) / H);
        scale = Math.min(fit, fit * 0.88f * DonutCast.config.menuSize / 100f) * (0.93f + 0.07f * open);
        left = (width - W * scale) / 2f;
        top = (height - H * scale) / 2f + 10 * (1 - open);
        mx = Math.round((mouseX - left) / scale);
        my = Math.round((mouseY - top) / scale);
        hits.clear();

        d = new Draw(g);
        d.alpha = open;
        d.push(left, top, scale);
        d.round(-2, -2, W + 4, H + 4, 14, DonutCast.config.color1, DonutCast.config.color2, 0.95f);
        d.round(0, 0, W, H, 12, 0xEEF6FF, 0.97f);
        window();
        float enter = Draw.easeOut((now - pageAt) / 280f);
        d.alpha = open * enter;
        d.push(18 * (1 - enter), 0, 1f);
        page();
        d.pop();
        d.alpha = open;
        if (DonutCast.config.snow) snow(now);
        d.pop();
        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    private void snow(long now) {
        Random random = new Random(7);
        for (int i = 0; i < 45; i++) {
            float x = random.nextFloat() * (W - 4);
            float speed = 6 + random.nextFloat() * 14;
            float y = (random.nextFloat() * H + speed * (now % 1_000_000) / 1000f) % (H - 3);
            d.fill(x + (float) Math.sin(now / 900.0 + i) * 2, y, 2, 2, i % 2 == 0 ? 0xFFFFFF : 0x93C5FD, 0.8f);
        }
    }

    // ---------------------------------------------------------------- widgets

    protected void hit(int x, int y, int w, int h, Runnable action) {
        hits.add(new Hit(x, y, w, h, f -> action.run(), false));
    }

    protected boolean over(int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    /** Eases the stored value for id towards target. */
    protected float ease(String id, float target) {
        float v = anim.getOrDefault(id, target == 1f && id.startsWith("t:") ? 1f : 0f);
        v += (target - v) * step;
        anim.put(id, v);
        return v;
    }

    protected void button(String label, int x, int y, int w, int h, boolean primary, Runnable action) {
        float hover = ease("b:" + x + "," + y + label, over(x, y, w, h) ? 1 : 0);
        int lift = Math.round(hover);
        if (primary) {
            d.round(x, y - lift, w, h, 6, DonutCast.config.color1, DonutCast.config.color2, 0.9f + 0.1f * hover);
        } else {
            d.round(x, y - lift, w, h, 6, Draw.mix(0xDCEBFF, DonutCast.config.color1, hover * 0.6f), 1f);
        }
        d.center(d.trim(label, w - 6, primary), x + w / 2f, y - lift + (h - 8) / 2f, primary ? 0xFFFFFF : INK,
                primary, 1f, primary);
        hit(x, y, w, h, action);
    }

    protected void toggle(String label, int x, int y, int w, boolean on, Runnable flip) {
        float k = ease("t:" + label, on ? 1 : 0);
        d.text(label, x, y + 3, INK);
        int sx = x + w - 30;
        d.round(sx, y, 30, 14, 7, Draw.mix(0xB6C6DB, DonutCast.config.color2, k), 1f);
        d.round(sx + 2 + Math.round(16 * k), y + 2, 10, 10, 5, 0xFFFFFF, 1f);
        hit(x, y - 2, w, 18, flip);
    }

    protected void slider(int x, int y, int w, float value, Consumer<Float> set, int from, int to) {
        if (from >= 0) d.round(x, y + 4, w, 6, 3, from, to, 1f);
        int knob = x + Math.round(Math.max(0, Math.min(1, value)) * (w - 10));
        d.round(knob, y + 2, 10, 10, 5, DonutCast.config.color2, 1f);
        d.round(knob + 3, y + 5, 4, 4, 2, 0xFFFFFF, 1f);
        hits.add(new Hit(x, y, w, 14, set, true));
    }

    protected void field(String id, int x, int y, int w, int h, Supplier<String> get, Consumer<String> set) {
        boolean active = id.equals(focus);
        d.round(x - 1, y - 1, w + 2, h + 2, 6, active ? DonutCast.config.color2 : 0xC7DBF5, 1f);
        d.round(x, y, w, h, 5, 0xFFFFFF, 1f);
        String shown = get.get();
        String cursor = active && System.currentTimeMillis() / 500 % 2 == 0 ? "_" : "";
        d.text(d.trim(shown, w - 12, false) + cursor, x + 5, y + (h - 8) / 2f, INK);
        hit(x, y, w, h, () -> {
            writer = s -> {};
            input.setValue(get.get());
            focus = id;
            writer = set;
            setFocused(input);
        });
    }

    // ---------------------------------------------------------------- input

    private float fraction(Hit h) {
        return Math.max(0, Math.min(1, (mx - h.x() - 5f) / (h.w() - 10f)));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        mx = (int) Math.round((event.x() - left) / scale);
        my = (int) Math.round((event.y() - top) / scale);
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (!over(h.x(), h.y(), h.w(), h.h())) continue;
            unfocus();
            Sounds.click();
            if (h.drag()) dragging = h;
            h.action().accept(fraction(h));
            if (!h.drag()) DonutCast.config.save();
            return true;
        }
        unfocus();
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging == null) return false;
        mx = (int) Math.round((event.x() - left) / scale);
        dragging.action().accept(fraction(dragging));
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging != null) DonutCast.config.save();
        dragging = null;
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        scroll = Math.max(0, scroll - (int) Math.signum(sy));
        return true;
    }

    @Override
    public void removed() {
        DonutCast.config.save();
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
