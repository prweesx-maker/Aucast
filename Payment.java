package dev.donutcast.core;

import java.math.BigDecimal;

/** amount = money that moved to/from the other player, tax = extra paid on top (outgoing only). */
public record Payment(boolean incoming, String name, BigDecimal amount, BigDecimal tax) {}
