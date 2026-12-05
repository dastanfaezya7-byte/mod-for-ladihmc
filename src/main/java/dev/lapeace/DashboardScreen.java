package dev.lapeace;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Map;

public class DashboardScreen extends Screen {
    private static final String[] TABS = {"Home", "Bets", "Auction", "Leaders", "Money", "HUD", "Style"};
    private static final int GREEN = 0xFF3DDC84;
    private static final int RED = 0xFFFF6B6B;
    private static final int GREY = 0xFF9AA0B4;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int GOLD = 0xFFFFD700;
    private static final int PER_PAGE = 5;

    private static int tab;
    private static Bets.Bet removed;
    private long opened = System.currentTimeMillis();
    private boolean confirmReset;
    private String notice = "";
    private int page;
    private String built = "";
    private int left, top, w;

    public DashboardScreen() {
        super(Component.literal("Lapeace Dashboard"));
    }

    @Override
    protected void init() {
        w = Math.min(400, width - 8);
        left = (width - w) / 2;
        top = Math.max(2, (height - 232) / 2);
        int tw = (w - 16) / TABS.length;
        for (int i = 0; i < TABS.length; i++) {
            int target = i;
            button(TABS[i], left + 8 + i * tw, top + 22, tw - 2, () -> {
                tab = target;
                page = 0;
                notice = "";
                confirmReset = false;
                opened = System.currentTimeMillis();
            });
        }
        if (tab == 0) initHome();
        if (tab == 1) initBets();
        if (tab == 2) initAuction();
        if (tab == 4) initMoney();
        if (tab == 5) initHud();
        if (tab == 6) initStyle();
        button("Close", left + w / 2 - 50, top + 208, 100, this::onClose);
        built = state();
    }

    /** Changes to this mean the buttons need rebuilding. */
    private String state() {
        Config c = LapeaceClient.config;
        if (tab == 1) return "bets" + c.bets.size() + (c.bets.isEmpty() ? "" : c.bets.get(0).time);
        if (tab == 2) return "auction" + c.auction.running() + c.auction.refunds;
        return "";
    }

    @Override
    public void tick() {
        super.tick();
        if (!built.equals(state())) rebuildWidgets();
    }

    private void initHome() {
        button("Change keybinds", left + 8, top + 184, 120,
                () -> minecraft.setScreen(new KeyBindsScreen(this, minecraft.options)));
        button(confirmReset ? "Click again to reset" : "Reset stats", left + w - 138, top + 184, 130, () -> {
            if (confirmReset) LapeaceClient.config.stats.reset();
            confirmReset = !confirmReset;
        });
    }

    private void initBets() {
        Config c = LapeaceClient.config;
        int pages = Math.max(1, (c.bets.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.max(0, Math.min(page, pages - 1));
        for (int i = page * PER_PAGE; i < Math.min(c.bets.size(), (page + 1) * PER_PAGE); i++) {
            Bets.Bet bet = c.bets.get(i);
            button("Done", left + w - 68, top + 60 + (i % PER_PAGE) * 22, 56, () -> {
                c.bets.remove(bet);
                removed = bet;
            });
        }
        button("Undo", left + 8, top + 184, 80, () -> {
            if (removed != null) {
                removed.time = System.currentTimeMillis();
                c.bets.add(removed);
                removed = null;
            }
        });
        button("<", left + w / 2 - 44, top + 184, 40, () -> page--);
        button(">", left + w / 2 + 4, top + 184, 40, () -> page++);
        button("Hold: " + onOff(c.holdBets), left + w - 88, top + 184, 80, () -> {
            c.holdBets = !c.holdBets;
            c.bets.forEach(b -> b.time = System.currentTimeMillis());
        });
    }

    private void initAuction() {
        Auction a = LapeaceClient.config.auction;
        if (a.running()) {
            int third = (w - 24) / 3;
            button("Test bid", left + 8, top + 184, third, () -> a.bid("TEST", Math.max(1, a.minimum)));
            button("End now", left + 12 + third, top + 184, third, () -> Tracker.endAuction(false));
            button("Cancel", left + 16 + 2 * third, top + 184, third, () -> Tracker.endAuction(true));
            return;
        }
        int half = (w - 20) / 2;
        EditBox item = input(left + 8, top + 46, w - 16, "Item name", a.item);
        EditBox worth = input(left + 8, top + 68, half, "Worth, ex 500m", a.worth > 0 ? Payments.format(a.worth) : "");
        EditBox minimum = input(left + 12 + half, top + 68, half, "Min bid, ex 5m",
                a.minimum > 0 ? Payments.format(a.minimum) : "");
        EditBox time = input(left + 8, top + 90, half, "Minutes or mm:ss", "");
        button("Start auction", left + 12 + half, top + 90, half, () -> {
            long value = Payments.parseAmount(worth.getValue());
            long min = Payments.parseAmount(minimum.getValue());
            long seconds = Payments.parseDuration(time.getValue());
            if (item.getValue().isBlank()) notice = "Type the item name";
            else if (value < 0 || min < 0) notice = "Worth and min need numbers like 5m";
            else if (seconds <= 0) notice = "Time: type 5 or 2:30";
            else {
                notice = "";
                a.start(item.getValue().trim(), value, min, seconds, System.currentTimeMillis());
            }
        });
        int i = 0;
        for (Map.Entry<String, Long> owed : List.copyOf(a.refunds.entrySet())) {
            if (i == 3) break;
            int y = top + 132 + i++ * 22;
            String name = owed.getKey();
            long amount = owed.getValue();
            button("Copy /pay", left + w - 132, y, 70,
                    () -> minecraft.keyboardHandler.setClipboard("/pay " + name + " " + amount));
            button("Done", left + w - 58, y, 50, () -> a.refunds.remove(name));
        }
    }

    private void initMoney() {
        Config c = LapeaceClient.config;
        EditBox box = input(left + 8, top + 184, 120, "Balance, ex 1.5b", "");
        button("Set", left + 132, top + 184, 50, () -> {
            long value = Payments.parseAmount(box.getValue());
            if (value < 0) notice = "Type a number like 250m";
            else {
                notice = "";
                c.stats.setBalance(value);
            }
        });
        button("Auto sidebar: " + onOff(c.autoBalance), left + w - 138, top + 184, 130,
                () -> c.autoBalance = !c.autoBalance);
    }

    private void initHud() {
        Config c = LapeaceClient.config;
        grid(0, "Title", c.title, () -> c.title = !c.title);
        grid(1, "FPS", c.fps, () -> c.fps = !c.fps);
        grid(2, "Ping", c.ping, () -> c.ping = !c.ping);
        grid(3, "Coords", c.coords, () -> c.coords = !c.coords);
        grid(4, "Direction", c.direction, () -> c.direction = !c.direction);
        grid(5, "Clock", c.clock, () -> c.clock = !c.clock);
        grid(6, "Armor", c.armor, () -> c.armor = !c.armor);
        grid(7, "Right side", c.rightSide, () -> c.rightSide = !c.rightSide);
        grid(8, "Up/down", c.hudProfit, () -> c.hudProfit = !c.hudProfit);
        grid(9, "Balance", c.hudBalance, () -> c.hudBalance = !c.hudBalance);
        grid(10, "Auction", c.hudTimer, () -> c.hudTimer = !c.hudTimer);
        grid(11, "Bet box", c.betDisplay, () -> c.betDisplay = !c.betDisplay);
        int third = (w - 24) / 3;
        int y = top + 138;
        button("Box bg: " + Bets.BACKGROUND_NAMES[Math.floorMod(c.betBackground, 4)], left + 8, y, third,
                () -> c.betBackground = (c.betBackground + 1) % 4);
        button("Box size: " + Bets.SCALES[Math.floorMod(c.betScale, Bets.SCALES.length)] + "x", left + 12 + third, y,
                third, () -> c.betScale = (c.betScale + 1) % Bets.SCALES.length);
        button("Bets over: $" + Payments.format(c.minBet), left + 16 + 2 * third, y, third,
                () -> c.minBet = c.minBet < 5_000_000L ? 5_000_000L : c.minBet < 10_000_000L ? 10_000_000L
                        : c.minBet < 50_000_000L ? 50_000_000L : 1_000_000L);
        int quarter = (w - 28) / 4;
        y += 24;
        button("Box left", left + 8, y, quarter, () -> c.betX = Math.max(0, c.betX - 5));
        button("Box right", left + 12 + quarter, y, quarter, () -> c.betX = Math.min(100, c.betX + 5));
        button("Box up", left + 16 + 2 * quarter, y, quarter, () -> c.betY = Math.max(0, c.betY - 5));
        button("Box down", left + 20 + 3 * quarter, y, quarter, () -> c.betY = Math.min(100, c.betY + 5));
    }

    private void grid(int index, String name, boolean value, Runnable flip) {
        int third = (w - 24) / 3;
        button(name + ": " + onOff(value), left + 8 + (index % 3) * (third + 4), top + 48 + (index / 3) * 22,
                third, flip);
    }

    private void initStyle() {
        Config c = LapeaceClient.config;
        int half = (w - 20) / 2;
        int a = left + 8;
        int b = left + 12 + half;
        int y = top + 48;
        button("Color: " + Theme.accentName(), a, y, half, () -> {
            int next = 0;
            for (int i = 0; i < Theme.ACCENTS.length; i++)
                if (Theme.ACCENTS[i] == Theme.accent()) next = (i + 1) % Theme.ACCENTS.length;
            c.accent = Theme.ACCENTS[next];
        });
        EditBox hex = input(b, y, half - 52, "#8B5CF6", "");
        button("Apply", b + half - 50, y, 50, () -> {
            String value = hex.getValue().trim().replace("#", "");
            if (value.matches("[0-9a-fA-F]{6}")) {
                c.accent = 0xFF000000 | Integer.parseInt(value, 16);
                notice = "";
            } else notice = "Use a hex color like #FF00AA";
        });
        y += 24;
        button("Panels: " + Theme.OPACITY_NAMES[Math.floorMod(c.opacity, 4)], a, y, half,
                () -> c.opacity = (c.opacity + 1) % Theme.OPACITY.length);
        button("Menu animations: " + onOff(c.uiAnimations), b, y, half, () -> c.uiAnimations = !c.uiAnimations);
        y += 24;
        button("100M+ animation: " + onOff(c.bigAnimation), a, y, half, () -> c.bigAnimation = !c.bigAnimation);
        button("Effect: " + Effects.STYLES[Math.floorMod(c.effectStyle, Effects.STYLES.length)], b, y, half,
                () -> c.effectStyle = (c.effectStyle + 1) % Effects.STYLES.length);
        y += 24;
        button("Sounds: " + onOff(c.sounds), a, y, half, () -> c.sounds = !c.sounds);
        button("Sound pack: " + (c.vanillaSounds ? "Minecraft" : "Lapeace"), b, y, half,
                () -> c.vanillaSounds = !c.vanillaSounds);
        y += 24;
        button("Test bet", a, y, half, () -> Bets.add("TEST", c.minBet + 1_000_000L));
        button("Test 100M+", b, y, half, () -> Bets.add("TEST", c.bigBet + 50_000_000L));
    }

    private EditBox input(int x, int y, int width, String hint, String value) {
        EditBox box = new EditBox(font, x, y, width, 20, Component.literal(hint));
        box.setMaxLength(48);
        box.setHint(Component.literal(hint));
        box.setValue(value);
        return addRenderableWidget(box);
    }

    private void button(String text, int x, int y, int width, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(text), b -> {
            action.run();
            LapeaceClient.config.save();
            // keep what was typed if there was a mistake
            if (minecraft.screen == this && notice.isEmpty()) rebuildWidgets();
        }).bounds(x, y, width, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        float p = 1f;
        if (LapeaceClient.config.uiAnimations) {
            float t = Math.min(1f, (System.currentTimeMillis() - opened) / 450f);
            p = 1f - (1f - t) * (1f - t) * (1f - t);
        }
        Theme.rounded(g, left, top, w, 232, Theme.panel(0x0C0D12));
        g.fill(left + 10, top, left + 10 + (int) ((w - 20) * p), top + 2, Theme.accent());
        center(g, "LAPEACE DASHBOARD", left + w / 2, top + 9, WHITE);
        int tw = (w - 16) / TABS.length;
        g.fill(left + 8 + tab * tw, top + 43, left + 6 + (tab + 1) * tw, top + 45, Theme.accent());

        if (tab == 0) drawHome(g, p);
        if (tab == 1) drawBets(g);
        if (tab == 2) drawAuction(g);
        if (tab == 3) drawLeaders(g, p);
        if (tab == 4) drawMoney(g);

        super.render(g, mouseX, mouseY, delta);
        if (!notice.isEmpty()) center(g, notice, left + w / 2, top + 198, RED);
        Effects.draw(g);
    }

    private void drawHome(GuiGraphics g, float p) {
        Config c = LapeaceClient.config;
        Stats s = c.stats;
        int third = (w - 24) / 3;
        int half = (w - 20) / 2;
        signed(g, left + 8, top + 48, third, "BETS UP/DOWN", s.profit(), p);
        stat(g, left + 12 + third, top + 48, third, "BALANCE",
                s.balanceSet ? money(s.balance) : "waiting...", WHITE);
        signed(g, left + 16 + 2 * third, top + 48, third, "OVERALL", s.profit() + s.totalSales - s.totalSpent, p);
        stat(g, left + 8, top + 92, half, "SALES", "$" + Payments.format(s.totalSales), GREEN);
        stat(g, left + 12 + half, top + 92, half, "SPENT", "$" + Payments.format(s.totalSpent), RED);
        var board = s.leaderboard();
        stat(g, left + 8, top + 136, half, "TOP PAYER",
                board.isEmpty() ? "nobody yet" : board.get(0).getKey() + " $" + Payments.format(board.get(0).getValue()),
                GOLD);
        String leader = c.auction.leader();
        stat(g, left + 12 + half, top + 136, half, "AUCTION " + c.auction.timeLeft(System.currentTimeMillis()),
                !c.auction.running() ? "not running" : leader == null ? "no bids yet"
                        : leader + " $" + Payments.format(c.auction.bids.get(leader)), Theme.accent());
    }

    private void drawBets(GuiGraphics g) {
        Config c = LapeaceClient.config;
        g.drawString(font, "PENDING BETS: " + c.bets.size(), left + 10, top + 49, GREY, true);
        for (int i = page * PER_PAGE; i < Math.min(c.bets.size(), (page + 1) * PER_PAGE); i++) {
            Bets.Bet bet = c.bets.get(i);
            int y = top + 60 + (i % PER_PAGE) * 22;
            Theme.rounded(g, left + 8, y, w - 80, 20, Theme.panel(0x1B1D26));
            g.drawString(font, bet.name, left + 16, y + 6, WHITE, true);
            String amount = "$" + Payments.format(bet.amount);
            g.drawString(font, amount, left + w - 80 - font.width(amount), y + 6,
                    bet.amount > c.bigBet ? RED : GOLD, true);
        }
    }

    private void drawAuction(GuiGraphics g) {
        Auction a = LapeaceClient.config.auction;
        if (!a.running()) {
            center(g, a.lastResult.isEmpty() ? "Payments count as bids while it runs" : a.lastResult,
                    left + w / 2, top + 114, a.lastResult.isEmpty() ? GREY : GOLD);
            int i = 0;
            for (var owed : a.refunds.entrySet()) {
                if (i == 3) break;
                g.drawString(font, "Refund " + owed.getKey() + " $" + Payments.format(owed.getValue()),
                        left + 10, top + 138 + i++ * 22, RED, true);
            }
            if (a.refunds.size() > 3) center(g, "+" + (a.refunds.size() - 3) + " more refunds", left + w / 2, top + 199, RED);
            return;
        }
        Theme.card(g, left + 8, top + 48, w - 16, 46);
        g.drawString(font, font.plainSubstrByWidth(a.item, w - 90), left + 16, top + 55, WHITE, true);
        g.drawString(font, "Worth $" + Payments.format(a.worth) + "   Min $" + Payments.format(a.minimum),
                left + 16, top + 68, GREY, true);
        String time = a.timeLeft(System.currentTimeMillis());
        g.drawString(font, time, left + w - 18 - font.width(time), top + 55, Theme.accent(), true);
        double part = (a.end - System.currentTimeMillis()) / (double) Math.max(1, a.length);
        g.fill(left + 16, top + 84, left + 16 + (int) ((w - 32) * Math.max(0, Math.min(1, part))), top + 87,
                Theme.accent());
        var ranking = a.ranking();
        if (ranking.isEmpty()) center(g, "Waiting for bids...", left + w / 2, top + 130, GREY);
        String leader = a.leader();
        for (int i = 0; i < Math.min(5, ranking.size()); i++) {
            var bid = ranking.get(i);
            boolean top1 = bid.getKey().equals(leader);
            boolean low = bid.getValue() < a.minimum;
            int y = top + 99 + i * 16;
            Theme.rounded(g, left + 8, y, w - 16, 14, Theme.panel(0x1B1D26));
            g.drawString(font, (i + 1) + ". " + bid.getKey() + (top1 ? "  HIGHEST" : low ? "  below min" : ""),
                    left + 16, y + 3, top1 ? GOLD : low ? GREY : WHITE, true);
            String amount = "$" + Payments.format(bid.getValue());
            g.drawString(font, amount, left + w - 16 - font.width(amount), y + 3, top1 ? GOLD : WHITE, true);
        }
    }

    private void drawLeaders(GuiGraphics g, float p) {
        List<Map.Entry<String, Long>> board = LapeaceClient.config.stats.leaderboard();
        if (board.isEmpty()) {
            center(g, "Nobody has paid you yet", left + w / 2, top + 110, GREY);
            return;
        }
        String[] places = {"1st", "2nd", "3rd", "4th", "5th", "6th", "7th"};
        int[] medals = {GOLD, 0xFFC9D1E0, 0xFFE0955A};
        long best = Math.max(1, board.get(0).getValue());
        for (int i = 0; i < Math.min(places.length, board.size()); i++) {
            var entry = board.get(i);
            int y = top + 50 + i * 22;
            int color = i < 3 ? medals[i] : GREY;
            Theme.rounded(g, left + 8, y, w - 16, 20, Theme.panel(0x1B1D26));
            int bar = (int) ((w - 16) * (entry.getValue() / (double) best) * p);
            if (bar > 8) Theme.rounded(g, left + 8, y, bar, 20, Theme.withAlpha(i < 3 ? color : Theme.accent(), 0x45));
            g.drawString(font, places[i], left + 16, y + 6, color, true);
            g.drawString(font, entry.getKey(), left + 46, y + 6, WHITE, true);
            String amount = "$" + Payments.format(entry.getValue());
            g.drawString(font, amount, left + w - 16 - font.width(amount), y + 6, color, true);
        }
    }

    private void drawMoney(GuiGraphics g) {
        Stats s = LapeaceClient.config.stats;
        Theme.card(g, left + 8, top + 48, w - 16, 84);
        if (s.recent.isEmpty()) g.drawString(font, "No activity yet", left + 16, top + 56, GREY, true);
        for (int i = 0; i < Math.min(6, s.recent.size()); i++) {
            String line = s.recent.get(i);
            g.drawString(font, font.plainSubstrByWidth(line, w - 32), left + 16, top + 54 + i * 13,
                    line.startsWith("+") ? GREEN : RED, true);
        }
        g.drawString(font, "Not recognised (screenshot these):", left + 10, top + 137, GREY, true);
        for (int i = 0; i < s.unknown.size(); i++) {
            g.drawString(font, font.plainSubstrByWidth(s.unknown.get(i), w - 24), left + 10, top + 149 + i * 11,
                    WHITE, true);
        }
    }

    private void signed(GuiGraphics g, int x, int y, int width, String label, long value, float p) {
        long shown = (long) (Math.abs(value) * (double) p);
        stat(g, x, y, width, label, (value >= 0 ? "+$" : "-$") + Payments.format(shown), value >= 0 ? GREEN : RED);
    }

    private void stat(GuiGraphics g, int x, int y, int width, String label, String value, int color) {
        Theme.card(g, x, y, width, 41);
        g.drawString(font, label, x + 8, y + 7, GREY, true);
        float scale = Math.min(1.4f, (width - 14) / (float) Math.max(1, font.width(value)));
        g.pose().pushMatrix();
        g.pose().translate(x + 8, y + 22);
        g.pose().scale(scale, scale);
        g.drawString(font, value, 0, 0, color, true);
        g.pose().popMatrix();
    }

    private void center(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(font, s, x - font.width(s) / 2, y, color, true);
    }

    private static String money(long value) {
        return (value < 0 ? "-$" : "$") + Payments.format(Math.abs(value));
    }

    private static String onOff(boolean value) {
        return value ? "ON" : "OFF";
    }
}
