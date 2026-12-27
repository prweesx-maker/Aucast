package dev.donutcast.core;

import java.math.BigDecimal;

public enum Tier {
    CARD, BIG, LEGENDARY, MYTHIC;

    public static Tier of(BigDecimal amount, BigDecimal big, BigDecimal legendary, BigDecimal mythic) {
        if (amount.compareTo(mythic) >= 0) return MYTHIC;
        if (amount.compareTo(legendary) >= 0) return LEGENDARY;
        if (amount.compareTo(big) >= 0) return BIG;
        return CARD;
    }
}
