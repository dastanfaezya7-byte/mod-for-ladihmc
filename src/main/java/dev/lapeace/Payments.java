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

    private static final Pattern SENT = Pattern.compile("^You paid " + NAME + " " + MONEY + "\\.?$");

    public static Payment parseSent(String message) {
        Matcher m = SENT.matcher(message.replaceAll("\u00a7.", "").trim());
        if (!m.matches()) return null;
        long value = parseAmount(m.group("num") + m.group("unit"));
        return value < 0 ? null : new Payment(m.group("name"), value);
    }

    /** Reads "250m", "$1.5B" or "7,500,000". Returns -1 if it isn't a valid amount. */
    public static long parseAmount(String input) {
        Matcher m = Pattern.compile("^\\$?\\s?(\\d{1,15}(?:\\.\\d+)?)\\s?([KMBTkmbt]?)$")
                .matcher(input.replace(",", "").trim());
        if (!m.matches()) return -1;
        long multiplier = switch (m.group(2).toUpperCase(Locale.ROOT)) {
            case "K" -> 1_000L;
            case "M" -> 1_000_000L;
            case "B" -> 1_000_000_000L;
            case "T" -> 1_000_000_000_000L;
            default -> 1L;
        };
        BigDecimal value = new BigDecimal(m.group(1)).multiply(BigDecimal.valueOf(multiplier));
        return value.compareTo(BigDecimal.valueOf(Long.MAX_VALUE / 1000)) > 0 ? -1 : value.longValue();
    }

    /** Reads "5" (minutes) or "2:30". Returns seconds, or -1. */
    public static long parseDuration(String input) {
        String s = input.trim();
        if (s.matches("\\d{1,4}")) return Long.parseLong(s) * 60;
        if (s.matches("\\d{1,4}:[0-5]\\d")) {
            String[] parts = s.split(":");
            return Long.parseLong(parts[0]) * 60 + Long.parseLong(parts[1]);
        }
        return -1;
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
