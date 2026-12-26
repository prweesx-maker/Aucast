package dev.donutcast.core;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class Money {
    private static final String SUFFIX = "KMBT";

    private Money() {}

    /** Parses "1,500", "2.5K", "$ 25M". Returns null when the text is not a number. */
    public static BigDecimal parse(String text) {
        if (text == null) return null;
        String s = text.replace(",", "").replace("$", "").replace(" ", "").toUpperCase();
        if (s.isEmpty()) return null;
        int power = SUFFIX.indexOf(s.charAt(s.length() - 1)) + 1;
        if (power > 0) s = s.substring(0, s.length() - 1);
        if (!s.matches("\\d+(\\.\\d+)?")) return null;
        return new BigDecimal(s).movePointRight(power * 3);
    }

    /** Short form for display: 111940000000 -> $111.94B */
    public static String format(BigDecimal value) {
        String sign = value.signum() < 0 ? "-" : "";
        BigDecimal v = value.abs();
        int power = 0;
        while (power < SUFFIX.length() && v.compareTo(BigDecimal.ONE.movePointRight((power + 1) * 3)) >= 0) power++;
        BigDecimal shown = v.movePointLeft(power * 3).setScale(2, RoundingMode.DOWN).stripTrailingZeros();
        return sign + "$" + shown.toPlainString() + (power > 0 ? String.valueOf(SUFFIX.charAt(power - 1)) : "");
    }

    /** Exact digits, for /pay commands. */
    public static String plain(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }
}
