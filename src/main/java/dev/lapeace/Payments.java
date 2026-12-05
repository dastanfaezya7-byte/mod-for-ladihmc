package dev.lapeace;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads payment messages. Patterns are anchored so normal player chat can't fake a bet. */
public final class Payments {
    private static final String NAME = "(?<name>\\.?[A-Za-z0-9_]{1,16})";
    private static final String MONEY = "\\$\\s?(?<num>\\d[\\d,]*(?:\\.\\d+)?)\\s?(?<unit>[KMBTkmbt]?)";
    private static final Pattern[] FORMATS = {
            Pattern.compile("^" + NAME + " paid you " + MONEY + "\\.?$"),
            Pattern.compile("^You were paid " + MONEY + " by " + NAME + "\\.?$")
    };

    public record Payment(String name, long amount) {}

    public static Payment parse(String message) {
        String text = message.replaceAll("§.", "").trim();
        for (Pattern pattern : FORMATS) {
            Matcher m = pattern.matcher(text);
            if (!m.matches()) continue;
            long multiplier = switch (m.group("unit").toUpperCase(Locale.ROOT)) {
                case "K" -> 1_000L;
                case "M" -> 1_000_000L;
                case "B" -> 1_000_000_000L;
                case "T" -> 1_000_000_000_000L;
                default -> 1L;
            };
            BigDecimal value = new BigDecimal(m.group("num").replace(",", ""))
                    .multiply(BigDecimal.valueOf(multiplier));
            return new Payment(m.group("name"), value.longValue());
        }
        return null;
    }

    public static String format(long amount) {
        if (amount >= 1_000_000_000L) return trim(amount / 1e9) + "B";
        if (amount >= 1_000_000L) return trim(amount / 1e6) + "M";
        if (amount >= 1_000L) return trim(amount / 1e3) + "K";
        return Long.toString(amount);
    }

    private static String trim(double v) {
        return BigDecimal.valueOf(v).setScale(2, java.math.RoundingMode.DOWN)
                .stripTrailingZeros().toPlainString();
    }
}
