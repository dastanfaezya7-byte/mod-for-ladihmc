package dev.lapeace;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads shop, auction and balance messages. Anchored so player chat can't fake them. */
public final class Trades {
    private static final String NAME = "(?<name>\\.?[A-Za-z0-9_]{1,16})";
    private static final String MONEY = "\\$\\s?(?<money>\\d[\\d,]*(?:\\.\\d+)?\\s?[KMBTkmbt]?)";
    private static final Pattern BOUGHT = Pattern.compile("^You bought (?<item>.+?) for " + MONEY + "\\.?$");
    private static final Pattern THEY_BOUGHT = Pattern.compile("^" + NAME + " bought your (?<item>.+?) for " + MONEY + "\\.?$");
    private static final Pattern SOLD = Pattern.compile("^You sold (?<item>.+?) for " + MONEY + "\\.?$");
    private static final Pattern NAMED_BUY = Pattern.compile("^" + NAME + " bought (?!your )(?<item>.+?) for " + MONEY + "\\.?$");
    private static final Pattern BALANCE = Pattern.compile("^You have " + MONEY + "\\.?$");
    private static final Pattern SIDEBAR = Pattern.compile(
            "^(?:[^A-Za-z0-9$]*(?:money|balance)[^0-9]*|[^A-Za-z0-9$]*\\$[^0-9]*?(?:money[^0-9]*|balance[^0-9]*)?)"
            + "(?<num>\\d[\\d,]*(?:\\.(?<dec>\\d+))?)\\s?(?<unit>[KMBT]?)\\s*$", Pattern.CASE_INSENSITIVE);

    public enum Kind { BUY, SALE, BALANCE }

    public record Trade(Kind kind, String text, long amount) {}

    public record Reading(long amount, long precision) {}

    public static Trade parse(String message, String myName) {
        String s = message.replaceAll("§.", "").trim();
        Matcher m;
        if ((m = BALANCE.matcher(s)).matches()) return trade(Kind.BALANCE, "balance", m);
        if ((m = BOUGHT.matcher(s)).matches()) return trade(Kind.BUY, m.group("item"), m);
        if ((m = SOLD.matcher(s)).matches()) return trade(Kind.SALE, m.group("item"), m);
        if ((m = THEY_BOUGHT.matcher(s)).matches()) {
            return trade(Kind.SALE, m.group("item") + " to " + m.group("name"), m);
        }
        if ((m = NAMED_BUY.matcher(s)).matches() && m.group("name").equals(myName)) {
            return trade(Kind.BUY, m.group("item"), m);
        }
        return null;
    }

    private static Trade trade(Kind kind, String text, Matcher m) {
        long amount = Payments.parseAmount(m.group("money"));
        return amount < 0 ? null : new Trade(kind, text, amount);
    }

    /** A money line from the sidebar, with how coarse its rounding is. */
    public static Reading sidebar(String line) {
        Matcher m = SIDEBAR.matcher(line.replaceAll("§.", "").trim());
        if (!m.matches()) return null;
        long amount = Payments.parseAmount(m.group("num") + m.group("unit"));
        if (amount < 0) return null;
        long unit = m.group("unit").isEmpty() ? 1 : Payments.parseAmount("1" + m.group("unit"));
        int decimals = m.group("dec") == null ? 0 : m.group("dec").length();
        for (int i = 0; i < decimals; i++) unit /= 10;
        return new Reading(amount, Math.max(1, unit));
    }
}
