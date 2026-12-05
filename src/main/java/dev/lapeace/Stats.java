package dev.lapeace;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Money tracked from payment messages. Saved inside the config file. */
public class Stats {
    public long totalIn;
    public long totalOut;
    public long balance;
    public boolean balanceSet;
    public Map<String, Long> payers = new LinkedHashMap<>();
    public List<String> recent = new ArrayList<>();
    public long totalSales;
    public long totalSpent;
    public List<String> unknown = new ArrayList<>();

    public void bought(String item, long amount) {
        totalSpent += amount;
        if (balanceSet) balance -= amount;
        log("- $" + Payments.format(amount) + " bought " + item);
    }

    public void sale(String item, long amount) {
        totalSales += amount;
        if (balanceSet) balance += amount;
        log("+ $" + Payments.format(amount) + " sold " + item);
    }

    public void setBalance(long value) {
        balance = value;
        balanceSet = true;
    }

    public void unknown(String line) {
        unknown.add(0, line);
        while (unknown.size() > 3) unknown.remove(unknown.size() - 1);
    }

    public void received(String name, long amount) {
        totalIn += amount;
        if (balanceSet) balance += amount;
        payers.merge(name, amount, Long::sum);
        log("+ $" + Payments.format(amount) + " from " + name);
    }

    public void sent(String name, long amount) {
        totalOut += amount;
        if (balanceSet) balance -= amount;
        log("- $" + Payments.format(amount) + " to " + name);
    }

    public long profit() {
        return totalIn - totalOut;
    }

    public List<Map.Entry<String, Long>> leaderboard() {
        List<Map.Entry<String, Long>> list = new ArrayList<>(payers.entrySet());
        list.sort(Map.Entry.<String, Long>comparingByValue().reversed());
        return list;
    }

    public void reset() {
        totalIn = 0;
        totalOut = 0;
        totalSales = 0;
        totalSpent = 0;
        unknown.clear();
        payers.clear();
        recent.clear();
    }

    private void log(String line) {
        recent.add(0, line);
        while (recent.size() > 10) recent.remove(recent.size() - 1);
    }
}
