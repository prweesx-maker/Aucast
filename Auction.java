package dev.donutcast.core;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/** Bids are the payments each player sends during the auction, added together. */
public final class Auction {
    public final String itemName;
    public long durationMs;
    public final BigDecimal minBid;
    /** Reaching this ends the auction at once. Zero means no limit. */
    public final BigDecimal buyout;
    private long endAt;
    /** A bid in the last extendWindowMs adds extendByMs. Zero turns it off. */
    public long extendWindowMs;
    public long extendByMs;
    private final Map<String, BigDecimal> bids = new LinkedHashMap<>();
    private String leader;
    private boolean finished;
    private long finishedAt;

    public Auction(String itemName, long durationMs, BigDecimal minBid, BigDecimal buyout, long now) {
        this.itemName = itemName;
        this.durationMs = durationMs;
        this.minBid = minBid;
        this.buyout = buyout;
        this.endAt = now + durationMs;
    }

    public boolean bid(String name, BigDecimal amount, long now) {
        tick(now);
        if (finished) return false;
        if (extendWindowMs > 0 && endAt - now <= extendWindowMs) {
            endAt += extendByMs;
            durationMs = Math.max(durationMs, endAt - now);
        }
        BigDecimal total = bids.merge(name, amount, BigDecimal::add);
        if (leader == null || total.compareTo(bids.get(leader)) > 0) leader = name;
        if (buyout.signum() > 0 && total.compareTo(buyout) >= 0) finish(now);
        return true;
    }

    public void tick(long now) {
        if (!finished && now >= endAt) finish(endAt);
    }

    public void finish(long now) {
        if (finished) return;
        finished = true;
        finishedAt = now;
    }

    public boolean finished() { return finished; }
    public long finishedAt() { return finishedAt; }
    public long remainingMs(long now) { return finished ? 0 : Math.max(0, endAt - now); }
    public int bidders() { return bids.size(); }
    public String leader() { return leader; }
    public BigDecimal leaderTotal() { return leader == null ? BigDecimal.ZERO : bids.get(leader); }

    /** Null when nobody reached the minimum bid. */
    public String winner() {
        return leader != null && leaderTotal().compareTo(minBid) >= 0 ? leader : null;
    }

    private final Map<String, BigDecimal> refunded = new LinkedHashMap<>();

    /** True when this payment is the exact refund of a losing bidder, counted once. */
    public boolean takeRefund(String name, BigDecimal amount) {
        BigDecimal owed = refunds().get(name);
        if (!finished || owed == null || owed.compareTo(amount) != 0 || refunded.containsKey(name)) return false;
        refunded.put(name, amount);
        return true;
    }

    public Map<String, BigDecimal> refunds() {
        Map<String, BigDecimal> result = new LinkedHashMap<>(bids);
        if (winner() != null) result.remove(winner());
        return result;
    }
}
