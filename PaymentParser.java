package dev.donutcast.core;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Matches whole server messages only, so a player typing "x paid you $1M" in chat
 * (which always carries their name in front) is not counted.
 */
public final class PaymentParser {
    private static final String NAME = "(?<name>\\.?[A-Za-z0-9_]{2,16})";
    private static final String AMOUNT = "\\$ ?(?<amount>[0-9][0-9,]*(?:\\.[0-9]+)? ?[KkMmBbTt]?)";
    private static final String TAX = "(?: \\(\\+ ?\\$ ?(?<tax>[0-9][0-9,]*(?:\\.[0-9]+)? ?[KkMmBbTt]?) tax\\))?";

    public static final List<String> DEFAULT_IN = List.of(
            "^" + NAME + " (?:has )?paid you " + AMOUNT + "[.!]?$",
            "^You (?:have )?received " + AMOUNT + " from " + NAME + "[.!]?$");
    public static final List<String> DEFAULT_OUT = List.of(
            "^You paid " + NAME + " " + AMOUNT + TAX + "[.!]?$",
            "^You (?:have )?sent " + AMOUNT + " to " + NAME + "[.!]?$");

    private final List<Pattern> in;
    private final List<Pattern> out;

    public PaymentParser(List<String> incoming, List<String> outgoing) {
        this.in = compile(incoming);
        this.out = compile(outgoing);
    }

    private static List<Pattern> compile(List<String> sources) {
        List<Pattern> result = new ArrayList<>();
        for (String s : sources) {
            try {
                Pattern p = Pattern.compile(s, Pattern.CASE_INSENSITIVE);
                if (s.contains("(?<name>") && s.contains("(?<amount>")) result.add(p);
            } catch (PatternSyntaxException ignored) {
                // a broken custom pattern in the config is skipped
            }
        }
        return result;
    }

    /** Removes colour codes; spans() positions refer to this text. */
    public static String clean(String message) {
        return message.replaceAll("\u00a7.", "").trim();
    }

    /** {nameStart, nameEnd, amountStart, amountEnd} of a payment message, or null. */
    public int[] spans(String text) {
        for (List<Pattern> list : List.of(in, out)) {
            for (Pattern pattern : list) {
                Matcher m = pattern.matcher(text);
                if (!m.matches()) continue;
                int from = m.start("amount");
                if (from > 0 && text.charAt(from - 1) == ' ') from--;
                if (from > 0 && text.charAt(from - 1) == '$') from--;
                return new int[] {m.start("name"), m.end("name"), from, m.end("amount")};
            }
        }
        return null;
    }

    public Payment parse(String message) {
        String text = clean(message);
        Payment p = match(in, text, true);
        return p != null ? p : match(out, text, false);
    }

    private static Payment match(List<Pattern> patterns, String text, boolean incoming) {
        for (Pattern pattern : patterns) {
            Matcher m = pattern.matcher(text);
            if (!m.matches()) continue;
            BigDecimal amount = Money.parse(m.group("amount"));
            if (amount == null || amount.signum() <= 0) continue;
            BigDecimal tax = BigDecimal.ZERO;
            if (pattern.pattern().contains("(?<tax>")) {
                BigDecimal t = Money.parse(m.group("tax"));
                if (t != null) tax = t;
            }
            return new Payment(incoming, m.group("name"), amount, tax);
        }
        return null;
    }
}
