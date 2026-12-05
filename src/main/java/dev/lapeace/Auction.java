package dev.lapeace;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** An auction you run yourself. Payments received while it is open count as bids. */
public class Auction {
    public String item = "";
    public String itemId = "";
    public long worth;
    public long minimum;
    public long length;
    public long end;
    public Map<String, Long> bids = new LinkedHashMap<>();
    public String lastResult = "";
    /** Money still to be sent back to people who didn't win. */
    public Map<String, Long> refunds = new LinkedHashMap<>();

    public boolean running() {
        return end > 0;
    }

    public boolean open(long now) {
        return running() && now < end;
    }

    public void start(String item, long worth, long minimum, long seconds, long now) {
        this.item = item;
        this.worth = worth;
        this.minimum = minimum;
        this.length = seconds * 1000;
        this.end = now + length;
        bids.clear();
        lastResult = "";
    }

    /** A player's payments add up to their bid. */
    public void bid(String name, long amount) {
        bids.merge(name, amount, Long::sum);
    }

    public List<Map.Entry<String, Long>> ranking() {
        List<Map.Entry<String, Long>> list = new ArrayList<>(bids.entrySet());
        list.sort(Map.Entry.<String, Long>comparingByValue().reversed());
        return list;
    }

    /** Highest bidder who reached the minimum, or null. */
    public String leader() {
        var list = ranking();
        return list.isEmpty() || list.get(0).getValue() < minimum ? null : list.get(0).getKey();
    }

    public void finish(boolean cancelled) {
        String winner = cancelled ? null : leader();
        lastResult = cancelled ? "Auction cancelled" : winner == null ? "No winning bid"
                : winner + " won " + item + " for $" + Payments.format(bids.get(winner));
        bids.forEach((name, total) -> {
            if (!name.equals(winner) && !name.equals("TEST")) refunds.merge(name, total, Long::sum);
        });
        bids.clear();
        end = 0;
    }

    public void paidBack(String name, long amount) {
        Long owed = refunds.get(name);
        if (owed == null) return;
        if (owed > amount) refunds.put(name, owed - amount);
        else refunds.remove(name);
    }

    public String timeLeft(long now) {
        if (!running()) return "--:--";
        long s = (Math.max(0, end - now) + 999) / 1000;
        return String.format("%02d:%02d", s / 60, s % 60);
    }
}
