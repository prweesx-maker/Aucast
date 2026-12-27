package dev.donutcast.ui;

import dev.donutcast.Config;
import dev.donutcast.DonutCast;
import dev.donutcast.Sounds;
import dev.donutcast.core.Auction;
import dev.donutcast.core.Money;
import dev.donutcast.core.Payment;
import dev.donutcast.core.Tier;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Everything drawn over the game: donation cards, big events, stats and auction. */
public final class Hud {
    private static final class Card {
        final String name;
        final BigDecimal amount;
        final boolean incoming;
        final boolean bid;
        final Tier tier;
        long born;
        float y = -1;

        Card(String name, BigDecimal amount, boolean incoming, boolean bid, Tier tier) {
            this.name = name;
            this.amount = amount;
            this.incoming = incoming;
            this.bid = bid;
            this.tier = tier;
        }
    }

    private static final List<Card> cards = new ArrayList<>();
    private static final ArrayDeque<Card> events = new ArrayDeque<>();
    private static final Set<String> friends = new HashSet<>();
    private static Card event;
    private static String friend = "";
    private static long friendAt;

    private Hud() {}

    public static void payment(Payment p, boolean bid) {
        Config c = DonutCast.config;
        if (!c.alerts || (!p.incoming() && !c.outAlerts)) return;
        Tier tier = !p.incoming() || bid ? Tier.CARD : tierOf(p.amount());
        add(new Card(p.name(), p.amount(), p.incoming(), bid, tier));
    }

    public static Tier tierOf(BigDecimal amount) {
        Config c = DonutCast.config;
        return Tier.of(amount, DonutCast.money(c.bigFrom, "500M"), DonutCast.money(c.legendaryFrom, "1B"),
                DonutCast.money(c.mythicFrom, "5B"));
    }

    /** Used by the test buttons. */
    public static void test(String name, BigDecimal amount) {
        add(new Card(name, amount, true, false, tierOf(amount)));
    }

    private static void add(Card card) {
        card.born = System.currentTimeMillis();
        cards.add(card);
        while (cards.size() > 5) cards.remove(0);
        if (card.tier == Tier.CARD) Sounds.play("donate");
        else if (events.size() < 10) events.add(card);
        if (DonutCast.config.achievement && card.incoming && !card.bid && friends.add(card.name)) {
            friend = card.name;
            friendAt = card.born;
        }
    }

    public static void draw(GuiGraphicsExtractor g) {
        Draw d = new Draw(g);
        Config c = DonutCast.config;
        long now = System.currentTimeMillis();
        if (c.statsHud) stats(d, c);
        auction(d, c, now);
        event(d, c, now);
        cards(d, c, now);
    }

    // ---------------------------------------------------------------- cards

    private static void cards(Draw d, Config c, long now) {
        long life = c.cardSeconds * 1000L;
        cards.removeIf(card -> now - card.born > life);
        float scale = c.cardSize / 100f * 0.9f;
        int screen = Math.round(d.g.guiWidth() / scale);
        d.push(0, 0, scale);
        float slot = 6;
        for (Card card : cards) {
            long age = now - card.born;
            card.y = card.y < 0 ? slot : card.y + (slot - card.y) * 0.2f;
            int accent = !card.incoming ? 0xF87171 : card.tier == Tier.CARD ? 0x55FF55 : 0x55FFFF;
            int w = Math.max(104, 40 + Math.max(d.width(card.name, false), 40));
            float in = Draw.overshoot(age / 350f);
            float out = age > life - 350 ? Draw.easeOut((age - (life - 350)) / 350f) : 0;
            int x = Math.round(screen - (w + 4) * in + (w + 12) * out);
            int y = Math.round(card.y);
            d.alpha = 1f - out;
            d.fill(x, y, w + 8, 30, 0x0B1220, 0.78f);
            d.fill(x, y, w + 8, 1, accent, 0.8f);
            d.fill(x, y + 29, w + 8, 1, accent, 0.8f);
            d.fill(x, y, 3, 30, accent, 1f);
            d.face(card.name, x + 9, y + 5, 20);
            d.text(card.name, x + 35, y + 6, 0xFFFFFF, false, 1f, true);
            String sum = (card.incoming ? "+" : "-") + Money.format(card.amount) + (card.bid ? " (bid)" : "");
            d.text(sum, x + 35, y + 18, accent, true, 1f, true);
            slot += 34;
        }
        d.alpha = 1f;
        long since = now - friendAt;
        if (since < 3500 && !cards.isEmpty()) {
            d.alpha = since > 3000 ? (3500 - since) / 500f : Draw.easeOut(since / 300f);
            int w = Math.max(120, d.width(friend, false) + 80);
            int x = screen - w - 4;
            int y = Math.round(slot);
            d.fill(x, y, w, 24, 0x0B1220, 0.8f);
            d.fill(x, y, w, 1, 0xFFFF55, 1f);
            d.text("Achievement Get!", x + 6, y + 4, 0xFFFF55, false, 1f, true);
            d.text("Rich Friend - " + friend, x + 6, y + 14, 0xFFFFFF, false, 1f, true);
            d.alpha = 1f;
        }
        d.pop();
    }

    // ---------------------------------------------------------------- big events

    private static long length(Tier tier) {
        return tier == Tier.MYTHIC ? 8500 : tier == Tier.LEGENDARY ? 6500 : 5000;
    }

    private static void event(Draw d, Config c, long now) {
        if (event == null || now - event.born >= length(event.tier)) {
            event = events.poll();
            if (event == null) return;
            event.born = now;
            Sounds.play(event.tier == Tier.MYTHIC ? "mythic" : event.tier == Tier.LEGENDARY ? "legendary" : "big_spender");
        }
        long age = now - event.born;
        long life = length(event.tier);
        float fade = Math.min(Draw.easeOut(age / 350f), Math.min(1f, (life - age) / 500f));
        d.alpha = fade;
        if (event.tier == Tier.BIG) banner(d, event, age);
        else celebration(d, c, event, age);
        d.alpha = 1f;
    }

    private static void banner(Draw d, Card e, long age) {
        int cx = d.g.guiWidth() / 2;
        String title = "★ BIG SPENDER ALERT ★";
        String line = e.name + " donated " + Money.format(e.amount) + "!";
        int w = Math.max(d.width(title, true), d.width(line, false)) + 30;
        float y = d.g.guiHeight() * 0.30f - 20 * (1 - Draw.overshoot(age / 450f));
        d.push(cx, y, 1f);
        d.fill(-w / 2f, 0, w, 42, 0x0B1220, 0.55f);
        d.fill(-w / 2f, 0, w, 2, 0xFF6B8A, 1f);
        d.fill(-w / 2f, 40, w, 2, 0xFF6B8A, 1f);
        d.face(e.name, -10, -16, 20);
        float pulse = 1f + 0.05f * (float) Math.sin(age / 120.0);
        d.center(title, 0, 9, 0xFF6B8A, true, pulse, true);
        d.center(line, 0, 25, 0xFFFFFF, false, 1f, true);
        d.pop();
    }

    private static void rays(Draw d, int count, float turn, float length, int rgb, float a) {
        for (int i = 0; i < count; i++) {
            d.push(0, 0, 1f);
            d.rotate(turn + (float) (Math.PI * 2 * i / count));
            // three pieces that widen outwards
            d.fill(0, -1, length / 3, 2, rgb, a);
            d.fill(length / 3, -3, length / 3, 6, rgb, a * 0.6f);
            d.fill(length * 2 / 3, -6, length / 3, 12, rgb, a * 0.3f);
            d.pop();
        }
    }

    private static void celebration(Draw d, Config c, Card e, long age) {
        boolean mythic = e.tier == Tier.MYTHIC;
        int w = d.g.guiWidth();
        int h = d.g.guiHeight();
        float unit = h / 270f;
        d.fill(0, 0, w, h, mythic ? 0x0A0520 : 0x000000, mythic ? 0.55f : 0.35f);

        // the mythic sound swells for one second before its hit
        long burst = mythic ? 1000 : 0;
        float sx = 0;
        float sy = 0;
        if (mythic && c.shake) {
            for (long hit : new long[] {1000, 4800}) {
                long s = age - hit;
                if (s >= 0 && s < 600) {
                    float power = 3.5f * (1 - s / 600f) * (1 - s / 600f);
                    sx += power * (float) Math.sin(s / 22.0);
                    sy += power * (float) Math.cos(s / 29.0);
                }
            }
        }

        d.push(w / 2f + sx, h * 0.42f + sy, unit);
        if (age >= burst) {
            long t = age - burst;
            float grow = Draw.easeOut(t / 600f);
            rays(d, 12, age / 2600f, 280 * grow, 0xFFD93D, 0.45f);
            if (mythic) {
                rays(d, 16, -age / 1900f, 300 * grow, 0xC084FC, 0.4f);
                for (int i = 0; i < 4; i++) {
                    float r = ((t / 1500f + i / 4f) % 1f);
                    ring(d, 30 + r * 170, Draw.mix(0x7DD3FC, 0xF0ABFC, r), 0.8f * (1 - r));
                }
            }
            int glow = mythic ? 0xC084FC : 0xFFD93D;
            d.round(-34, -94, 68, 68, 34, glow, 0.45f);
            float pop = Draw.overshoot(t / 500f);
            d.push(0, -60, pop);
            d.face(e.name, -18, -18, 36);
            // crown
            d.fill(-18, -25, 36, 6, 0xFFD700, 1f);
            for (int i = 0; i < 3; i++) d.fill(-18 + i * 15, -33, 6, 8, 0xFFD700, 1f);
            d.pop();
            d.center(mythic ? "✦✦✦ MYTHIC ✦✦✦" : "★★★ LEGENDARY ★★★", 0, -16,
                    mythic ? rainbow(age) : 0xFF6B6B, true, 1.4f * pop, true);
            BigDecimal shown = e.amount.multiply(BigDecimal.valueOf(Draw.easeOut(t / 1200f)));
            d.center(Money.format(shown), 0, 6, 0xFFD93D, true, 3.2f * pop, true);
            String name = e.name + (mythic ? " IS A GOD" : " IS A LEGEND");
            d.center(name, 0, 44, mythic ? rainbow(age + 400) : 0xFFFFFF, true, 1.7f, true);
        } else {
            float k = age / (float) burst;
            ring(d, 160 * (1 - k) + 10, 0xC084FC, k);
            d.round((int) (-20 * k), (int) (-20 * k), (int) (40 * k), (int) (40 * k), 40, 0xFFFFFF, k);
        }
        d.pop();

        particles(d, e, age - burst, w, h, mythic);
    }

    private static int rainbow(long t) {
        int[] palette = {0x7DD3FC, 0xF0ABFC, 0xFDE68A, 0x86EFAC};
        float p = (t % 2400) / 600f;
        int i = (int) p % 4;
        return Draw.mix(palette[i], palette[(i + 1) % 4], p - (int) p);
    }

    private static void ring(Draw d, float radius, int rgb, float a) {
        for (int i = 0; i < 48; i++) {
            double angle = Math.PI * 2 * i / 48;
            d.fill((float) Math.cos(angle) * radius - 1.5f, (float) Math.sin(angle) * radius - 1.5f, 3, 3, rgb, a);
        }
    }

    private static void particles(Draw d, Card e, long t, int w, int h, boolean mythic) {
        if (t < 0) return;
        Random random = new Random(e.born);
        int[] colors = {0x55FFFF, 0x55FF55, 0xFFFF55, 0xFF55FF, 0xFF5555};
        for (int i = 0; i < (mythic ? 160 : 80); i++) {
            float x = random.nextFloat() * w;
            float speed = 30 + random.nextFloat() * 90;
            float y = (random.nextFloat() * h + speed * t / 1000f) % h;
            int size = 2 + random.nextInt(2);
            d.fill(x + (float) Math.sin(t / 400.0 + i) * 4, y, size, size, colors[i % colors.length], 1f);
        }
        for (int i = 0; i < 16; i++) {
            float x = random.nextFloat() * w;
            float y = (random.nextFloat() * h + (40 + i * 3) * t / 1000f) % h;
            d.face(e.name, (int) x, (int) y, 10);
        }
        if (!mythic) return;
        // fireworks
        for (int i = 0; i < 8; i++) {
            long start = i * 800L + 200;
            float p = (t - start) / 900f;
            float cx = random.nextFloat() * w;
            float cy = random.nextFloat() * h * 0.6f;
            if (p < 0 || p > 1) continue;
            for (int k = 0; k < 20; k++) {
                double angle = Math.PI * 2 * k / 20;
                float r = 55 * Draw.easeOut(p);
                d.fill(cx + (float) Math.cos(angle) * r, cy + (float) Math.sin(angle) * r + 25 * p * p, 2, 2,
                        colors[i % colors.length], 1 - p);
            }
        }
    }

    // ---------------------------------------------------------------- stats and auction

    private static int[] place(Draw d, int pos, int w, int h, float scale) {
        int sw = d.g.guiWidth();
        int sh = d.g.guiHeight();
        int rw = Math.round(w * scale);
        int rh = Math.round(h * scale);
        int x = pos == 1 ? (sw - rw) / 2 : pos == 2 || pos == 4 ? sw - rw - 6 : 6;
        int y = pos == 1 ? Math.round(sh * 0.09f) : pos >= 3 ? sh - rh - 48 : 6;
        return new int[] {x, y};
    }

    private static void stats(Draw d, Config c) {
        String profit = Money.format(c.stats.profit());
        boolean loss = c.stats.profit().signum() < 0;
        int w = Math.max(100, d.width("Profit: " + profit, true) + 14);
        float scale = c.statsSize / 100f;
        int[] at = place(d, c.statsPos, w, 52, scale);
        d.push(at[0], at[1], scale);
        d.fill(-1, -1, w + 2, 54, 0x8B5CF6, 1f);
        d.fill(0, 0, w, 52, 0x2E1065, 0.94f);
        d.text("WIN STREAK", 6, 5, 0xA78BFA, true, 1f, true);
        d.text(String.valueOf(c.stats.streak), 6, 17, 0x4ADE80, true, 2f, true);
        d.text("Profit: ", 6, 39, 0xE5E7EB, true, 1f, true);
        d.text(profit, 6 + d.width("Profit: ", true), 39, loss ? 0xF87171 : 0x4ADE80, true, 1f, true);
        d.pop();
    }

    private static void auction(Draw d, Config c, long now) {
        Auction a = DonutCast.auction;
        if (a == null || (a.finished() && now - a.finishedAt() > 12_000)) return;
        int w = 180;
        float scale = c.auctionSize / 100f * 0.9f;
        int[] at = place(d, c.auctionPos, w, 118, scale);
        d.push(at[0], at[1], scale);
        d.round(0, 0, w, 118, 8, 0xF4F9FF, 0.95f);
        d.round(0, 0, w, 17, 8, c.color1, c.color2, 1f);
        d.text("AUCTION", 8, 5, 0xFFFFFF, true, 1f, true);
        String count = a.bidders() + " bidders";
        d.text(count, w - 8 - d.width(count, false), 5, 0xFFFFFF, false, 1f, true);
        d.round(8, 22, 40, 40, 6, 0xDCEBFF, 1f);
        d.item(DonutCast.auctionItem, 12, 26, 32);
        d.text(d.trim(a.itemName, w - 62, true), 55, 29, 0x16324F, true, 1f, false);
        d.text("min bid " + Money.format(a.minBid), 55, 45, 0x5B7A99);
        long left = a.remainingMs(now);
        long seconds = (left + 999) / 1000;
        float fraction = Math.min(1f, left / (float) a.durationMs);
        int accent = fraction > 0.5f ? c.color2 : fraction > 0.2f ? 0xF59E0B : 0xEF4444;
        d.text(seconds / 60 + ":" + String.format("%02d", seconds % 60), 8, 69, 0x16324F, true, 2.2f, false);
        d.fill(8, 93, w - 16, 4, 0xC7DBF5, 1f);
        d.fill(8, 93, (w - 16) * fraction, 4, accent, 1f);
        String status;
        if (a.finished()) {
            status = a.winner() == null ? "No winner" : "Winner: " + a.winner() + " " + Money.format(a.leaderTotal());
        } else {
            status = a.leader() == null ? "Waiting for bids" : "Top: " + a.leader() + " " + Money.format(a.leaderTotal());
        }
        d.text(d.trim(status, w - 16, true), 8, 104, 0x16324F, true, 1f, false);
        d.pop();
    }
}
