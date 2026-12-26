package dev.donutcast.ui;

import dev.donutcast.Config;
import dev.donutcast.DonutCast;
import dev.donutcast.core.Auction;
import dev.donutcast.core.Money;
import dev.donutcast.core.Payment;
import dev.donutcast.platform.Canvas;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

import java.util.ArrayDeque;

public final class Overlay {
    public static final int[] COLORS = {0x7C3AED, 0x16A34A, 0xDC2626, 0xD97706, 0x2563EB, 0xDB2777, 0x111827};
    public static final String[] COLOR_NAMES = {"ม่วง", "เขียว", "แดง", "ส้ม", "น้ำเงิน", "ชมพู", "ดำ"};
    public static final float[] ALERT_SIZES = {1.0f, 1.5f, 2.0f, 2.5f, 3.0f};

    private static final long ENTER_MS = 350;
    private static final long EXIT_MS = 300;
    private static final long RESULT_MS = 12_000;

    private static final ArrayDeque<Payment> queue = new ArrayDeque<>();
    private static Payment current;
    private static long startedAt;

    private Overlay() {}

    public static void push(Payment p) {
        if (queue.size() >= 50) queue.removeFirst();
        queue.addLast(p);
    }

    public static void draw(Canvas c) {
        Font font = Minecraft.getInstance().font;
        Config cfg = DonutCast.config;
        if (cfg.statsHud) drawStats(c, font, cfg);
        drawAuction(c, font, cfg);
        drawAlert(c, font, cfg);
    }

    static Component bold(String text) {
        return Component.literal(text).withStyle(ChatFormatting.BOLD);
    }

    private static int argb(int rgb, float alpha) {
        // text with a very low alpha is drawn opaque by the game, so keep a floor
        int a = Math.max(8, Math.min(255, Math.round(alpha * 255)));
        return a << 24 | rgb;
    }

    private static void drawAlert(Canvas c, Font font, Config cfg) {
        long now = System.currentTimeMillis();
        long life = cfg.alertSeconds * 1000L;
        if (current == null || now - startedAt >= life) {
            current = queue.pollFirst();
            if (current == null) return;
            startedAt = now;
        }
        long age = now - startedAt;
        float alpha = 1f;
        float pop = 1f;
        float rise = 0f;
        if (age < ENTER_MS) {
            float t = age / (float) ENTER_MS;
            float u = t - 1f;
            pop = 0.4f + 0.6f * (1f + 2.7f * u * u * u + 1.7f * u * u); // overshoot, then settle
            alpha = t;
        } else if (age > life - EXIT_MS) {
            float t = (age - (life - EXIT_MS)) / (float) EXIT_MS;
            alpha = 1f - t;
            rise = -20f * t;
        }

        Component name = bold(current.name());
        Component money = bold((current.incoming() ? "+" : "-") + Money.format(current.amount()));
        Component label = bold(current.incoming() ? "โอนเงินเข้า" : "โอนเงินออก");

        float size = ALERT_SIZES[Math.floorMod(cfg.alertSize, ALERT_SIZES.length)];
        int gap = 6;
        int nameW = font.width(name) + 8;
        int moneyW = font.width(money) + 8;
        int total = nameW + gap + moneyW;
        size = Math.min(size, (c.width() - 10f) / total); // long names must still fit

        c.push(c.width() / 2f, c.height() * 0.32f + rise, size * pop);
        int x = -total / 2;
        c.text(font, label, -font.width(label) / 2, -16, argb(0xFFFFFF, alpha));
        int moneyColor = COLORS[Math.floorMod(current.incoming() ? cfg.inColor : cfg.outColor, COLORS.length)];
        int nameColor = COLORS[Math.floorMod(cfg.nameColor, COLORS.length)];
        // highlight only behind the name and the amount
        c.fill(x, -3, x + nameW, 11, argb(nameColor, alpha * 0.9f));
        c.text(font, name, x + 4, 0, argb(0xFFFFFF, alpha));
        int mx = x + nameW + gap;
        c.fill(mx, -3, mx + moneyW, 11, argb(moneyColor, alpha * 0.9f));
        c.text(font, money, mx + 4, 0, argb(0xFFFFFF, alpha));
        c.pop();
    }

    private static int cornerX(Canvas c, int corner, int w) {
        return corner % 2 == 0 ? 6 : c.width() - w - 6;
    }

    private static int cornerY(Canvas c, int corner, int h) {
        return corner < 2 ? 6 : c.height() - h - 48;
    }

    private static void drawStats(Canvas c, Font font, Config cfg) {
        Component title = bold("WIN STREAK");
        Component streak = bold(String.valueOf(cfg.stats.streak));
        boolean loss = cfg.stats.profit().signum() < 0;
        Component label = bold("Profit: ");
        Component profit = bold(Money.format(cfg.stats.profit()));
        int w = Math.max(100, font.width(label) + font.width(profit) + 14);
        int h = 52;
        int x = cornerX(c, cfg.statsCorner, w);
        int y = cornerY(c, cfg.statsCorner, h);
        c.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF8B5CF6);
        c.fill(x, y, x + w, y + h, 0xF02E1065);
        c.text(font, title, x + 6, y + 5, 0xFFA78BFA);
        c.push(x + 6, y + 17, 2f);
        c.text(font, streak, 0, 0, 0xFF4ADE80);
        c.pop();
        c.text(font, label, x + 6, y + 39, 0xFFE5E7EB);
        c.text(font, profit, x + 6 + font.width(label), y + 39, loss ? 0xFFF87171 : 0xFF4ADE80);
    }

    private static void drawAuction(Canvas c, Font font, Config cfg) {
        Auction a = DonutCast.auction;
        if (a == null) return;
        long now = System.currentTimeMillis();
        if (a.finished() && now - a.finishedAt() > RESULT_MS) return;

        int w = 180;
        int h = 118;
        int x = cornerX(c, cfg.auctionCorner, w);
        int y = cornerY(c, cfg.auctionCorner, h);
        c.fill(x, y, x + w, y + h, 0xF0141A1B);
        c.fill(x, y, x + w, y + 2, 0xFFE5E7EB);

        c.text(font, bold("AUCTION"), x + 8, y + 7, 0xFF9CA3AF);
        Component count = bold(a.bidders() + " bidders");
        c.text(font, count, x + w - 8 - font.width(count), y + 7, 0xFF9CA3AF);

        c.fill(x + 8, y + 20, x + 48, y + 60, 0xFF0B0F10);
        c.push(x + 12, y + 24, 2f);
        c.item(DonutCast.auctionItem, 0, 0);
        c.pop();
        c.text(font, bold(trim(font, a.itemName, w - 64)), x + 56, y + 28, 0xFFFFFFFF);
        c.text(font, bold("min bid " + Money.format(a.minBid)), x + 56, y + 42, 0xFF9CA3AF);

        long left = a.remainingMs(now);
        long seconds = (left + 999) / 1000;
        float fraction = left / (float) a.durationMs;
        int accent = fraction > 0.5f ? 0xFF22C55E : fraction > 0.2f ? 0xFFF59E0B : 0xFFEF4444;
        c.push(x + 8, y + 68, 2.2f);
        c.text(font, bold(seconds / 60 + ":" + String.format("%02d", seconds % 60)), 0, 0, 0xFFFFFFFF);
        c.pop();
        drawRing(c, x + w - 24, y + 76, 11, fraction, accent);

        c.fill(x + 8, y + 93, x + w - 8, y + 96, 0xFF374151);
        c.fill(x + 8, y + 93, x + 8 + Math.round((w - 16) * fraction), y + 96, accent);

        String status;
        if (a.finished()) {
            status = a.winner() == null ? "No winner" : "Winner: " + a.winner() + " " + Money.format(a.leaderTotal());
        } else {
            status = a.leader() == null ? "Waiting for bids" : "Top: " + a.leader() + " " + Money.format(a.leaderTotal());
        }
        c.text(font, bold(trim(font, status, w - 16)), x + 8, y + 104, 0xFFD1D5DB);
    }

    private static void drawRing(Canvas c, int cx, int cy, int radius, float fraction, int accent) {
        int dots = 60;
        for (int i = 0; i < dots; i++) {
            double angle = Math.PI * 2 * i / dots - Math.PI / 2;
            int px = cx + (int) Math.round(Math.cos(angle) * radius);
            int py = cy + (int) Math.round(Math.sin(angle) * radius);
            c.fill(px - 1, py - 1, px + 1, py + 1, i < fraction * dots ? accent : 0xFF374151);
        }
    }

    private static String trim(Font font, String text, int maxWidth) {
        if (font.width(bold(text)) <= maxWidth) return text;
        String s = text;
        while (!s.isEmpty() && font.width(bold(s + "...")) > maxWidth) s = s.substring(0, s.length() - 1);
        return s + "...";
    }
}
