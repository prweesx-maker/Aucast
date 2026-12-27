package dev.donutcast.core;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Incoming payments that can be answered with x2, tie or lose. Each one only once. */
public final class Ledger {
    public enum Choice { NONE, DOUBLE, TIE, LOSE }

    public static final class Entry {
        public final int id;
        public final String name;
        public final BigDecimal amount;
        public Choice choice = Choice.NONE;
        /** Set when the server's "You paid" message for this payout arrives. */
        public boolean confirmed;
        private Choice armed = Choice.NONE;
        private long armedAt;

        private Entry(int id, String name, BigDecimal amount) {
            this.id = id;
            this.name = name;
            this.amount = amount;
        }

        public BigDecimal payout(Choice c, boolean tieRefunds) {
            if (c == Choice.DOUBLE) return amount.multiply(BigDecimal.valueOf(2));
            if (c == Choice.TIE && tieRefunds) return amount;
            return BigDecimal.ZERO;
        }
    }

    public enum Status { OK, CONFIRM, DONE }

    public final List<Entry> entries = new ArrayList<>(); // newest first
    private int nextId = 1;

    public Entry add(String name, BigDecimal amount) {
        Entry e = new Entry(nextId++, name, amount);
        entries.add(0, e);
        if (entries.size() > 100) entries.remove(entries.size() - 1);
        return e;
    }

    public Entry find(int id) {
        for (Entry e : entries) if (e.id == id) return e;
        return null;
    }

    /** Payouts of at least confirmFrom need the same button twice within 5 seconds (zero = never). */
    public Status choose(Entry e, Choice c, boolean tieRefunds, BigDecimal confirmFrom, long now) {
        if (e.choice != Choice.NONE) return Status.DONE;
        BigDecimal pay = e.payout(c, tieRefunds);
        if (confirmFrom.signum() > 0 && pay.compareTo(confirmFrom) >= 0 && (e.armed != c || now - e.armedAt > 5000)) {
            e.armed = c;
            e.armedAt = now;
            return Status.CONFIRM;
        }
        e.choice = c;
        return Status.OK;
    }

    /** Marks the oldest matching payout as confirmed. */
    public void confirm(String name, BigDecimal amount, boolean tieRefunds) {
        for (int i = entries.size() - 1; i >= 0; i--) {
            Entry e = entries.get(i);
            if (!e.confirmed && e.name.equalsIgnoreCase(name)
                    && e.payout(e.choice, tieRefunds).signum() > 0
                    && e.payout(e.choice, tieRefunds).compareTo(amount) == 0) {
                e.confirmed = true;
                return;
            }
        }
    }
}
