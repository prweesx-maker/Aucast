package dev.donutcast.core;

import java.math.BigDecimal;

/** Win streak = incoming payments in a row; paying anyone resets it. */
public final class Stats {
    public int streak = 0;
    public BigDecimal received = BigDecimal.ZERO;
    public BigDecimal paid = BigDecimal.ZERO;

    public void add(Payment p) {
        if (p.incoming()) {
            streak++;
            received = received.add(p.amount());
        } else {
            streak = 0;
            paid = paid.add(p.amount()).add(p.tax());
        }
    }

    public BigDecimal profit() {
        return received.subtract(paid);
    }
}
