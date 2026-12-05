package dev.lapeace;

import net.minecraft.client.Minecraft;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

/** Connects server messages and the sidebar to the saved data. */
public final class Tracker {
    private static int ticks;

    public static void onMessage(String text) {
        Config c = LapeaceClient.config;
        Payments.Payment in = Payments.parse(text);
        if (in != null) {
            c.stats.received(in.name(), in.amount());
            if (c.auction.open(System.currentTimeMillis())) {
                c.auction.bid(in.name(), in.amount());
                Bets.alert(in.name(), in.amount());
            } else if (in.amount() >= c.minBet && in.amount() <= c.maxBet) {
                Bets.add(in.name(), in.amount());
            } else if (c.flagOutside) {
                c.auction.refunds.merge(in.name(), in.amount(), Long::sum);
                Sounds.play("sent");
            }
            c.save();
            return;
        }
        Payments.Payment out = Payments.parseSent(text);
        if (out != null) {
            c.stats.sent(out.name(), out.amount());
            c.auction.paidBack(out.name(), out.amount());
            c.save();
            Sounds.play("sent");
            return;
        }
        Trades.Trade trade = Trades.parse(text, Minecraft.getInstance().getUser().getName());
        if (trade != null) {
            if (trade.kind() == Trades.Kind.BUY) c.stats.bought(trade.text(), trade.amount());
            else if (trade.kind() == Trades.Kind.SALE) c.stats.sale(trade.text(), trade.amount());
            else c.stats.setBalance(trade.amount());
            c.save();
        } else if (text.contains("$") && !text.contains(":")) {
            c.stats.unknown(text);
        }
    }

    public static void tick(Minecraft client) {
        Config c = LapeaceClient.config;
        if (c.auction.running() && !c.auction.open(System.currentTimeMillis())) {
            endAuction(false);
        }
        if (++ticks % 20 == 0 && c.autoBalance) readSidebar(client);
    }

    public static void endAuction(boolean cancelled) {
        Config c = LapeaceClient.config;
        c.auction.finish(cancelled);
        AuctionHud.ended();
        c.save();
        if (!cancelled) Sounds.play("timer");
    }

    private static void readSidebar(Minecraft client) {
        if (client.level == null) return;
        Scoreboard board = client.level.getScoreboard();
        Objective objective = board.getDisplayObjective(DisplaySlot.SIDEBAR);
        if (objective == null) return;
        for (PlayerScoreEntry entry : board.listPlayerScores(objective)) {
            PlayerTeam team = board.getPlayersTeam(entry.owner());
            String line = PlayerTeam.formatNameForTeam(team, entry.ownerName()).getString();
            Trades.Reading reading = Trades.sidebar(line);
            if (reading == null) continue;
            Stats s = LapeaceClient.config.stats;
            // keep a more exact number if it still agrees with the rounded sidebar
            if (!s.balanceSet || Math.abs(s.balance - reading.amount()) >= reading.precision()) {
                s.setBalance(reading.amount());
                LapeaceClient.config.save();
            }
            return;
        }
    }
}
