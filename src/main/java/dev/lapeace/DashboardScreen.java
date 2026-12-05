package dev.lapeace;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;

public class DashboardScreen extends CardScreen {
    private static final String[] TABS = {"Home", "Bets", "Rules", "Auction", "Leaders", "Graph", "Money", "HUD", "Style"};
    private static final String[] SOUNDS = {"bet", "bigwin", "timer", "sent", "off"};
    private static final String[] SOUND_NAMES = {"Chime", "Fanfare", "Beeps", "Drop", "Off"};

    private static int tab;
    private static boolean balanceGraph;
    private static Bets.Bet removed;
    private static String customName = "", worthText = "", minText = "", timeText = "";

    private long opened = System.currentTimeMillis();
    private boolean confirmReset;
    private String notice = "";
    private int page;
    private String built = "";

    public DashboardScreen() {
        super("LaPeace Dashboard");
    }

    @Override
    protected void init() {
        layout();
        int tw = (w - 16) / TABS.length;
        for (int i = 0; i < TABS.length; i++) {
            int target = i;
            button(TABS[i], left + 8 + i * tw, top + 24, tw - 2, () -> {
                tab = target;
                page = 0;
                notice = "";
                confirmReset = false;
                opened = System.currentTimeMillis();
            });
        }
        if (tab == 1) initBets();
        if (tab == 2) initRules();
        if (tab == 3) initAuction();
        if (tab == 5) button("Showing: " + (balanceGraph ? "Balance" : "Up / down"), left + 8, bottom(), 150,
                () -> balanceGraph = !balanceGraph);
        if (tab == 6) initMoney();
        if (tab == 7) initHud();
        if (tab == 8) initStyle();
        card("Close", left + w - 78, top + h - 24, 70, this::onClose);
        built = state();
    }

    /** y of the last row of buttons inside a tab. */
    private int bottom() {
        return top + h - 48;
    }

    private int perPage() {
        return Math.max(1, (h - 112) / 22);
    }

    private String state() {
        Config c = LapeaceClient.config;
        if (tab == 1) return "bets" + c.bets.size() + (c.bets.isEmpty() ? "" : c.bets.get(0).time);
        if (tab == 3) return "auction" + c.auction.running() + c.auction.refunds;
        return "";
    }

    @Override
    public void tick() {
        super.tick();
        if (!built.equals(state())) rebuildWidgets();
    }

    private void button(String label, int x, int y, int width, Runnable action) {
        card(label, x, y, width, () -> {
            action.run();
            LapeaceClient.config.save();
            // keep what was typed if there was a mistake
            if (minecraft.screen == this && notice.isEmpty()) rebuildWidgets();
        });
    }

    private void initBets() {
        Config c = LapeaceClient.config;
        int per = perPage();
        int pages = Math.max(1, (c.bets.size() + per - 1) / per);
        page = Math.max(0, Math.min(page, pages - 1));
        for (int i = page * per; i < Math.min(c.bets.size(), (page + 1) * per); i++) {
            Bets.Bet bet = c.bets.get(i);
            button("Done", left + w - 68, top + 62 + (i % per) * 22, 60, () -> {
                c.bets.remove(bet);
                removed = bet;
            });
        }
        button("Undo", left + 8, bottom(), 70, () -> {
            if (removed != null) {
                removed.time = System.currentTimeMillis();
                c.bets.add(removed);
                removed = null;
            }
        });
        button("<", left + w / 2 - 44, bottom(), 40, () -> page--);
        button(">", left + w / 2 + 4, bottom(), 40, () -> page++);
        button("Hold: " + onOff(c.holdBets), left + w - 88, bottom(), 80, () -> {
            c.holdBets = !c.holdBets;
            c.bets.forEach(b -> b.time = System.currentTimeMillis());
        });
    }

    private void initRules() {
        Config c = LapeaceClient.config;
        int half = (w - 20) / 2;
        int a = left + 8;
        int b = left + 12 + half;
        int y = top + 52;
        EditBox min = input(a + 52, y, half - 52, "10m to 100b", Payments.format(c.minBet));
        EditBox max = input(b + 52, y, half - 52, "10m to 100b", Payments.format(c.maxBet));
        EditBox big = input(a + 52, y + 22, half - 52, "10m to 100b", Payments.format(c.bigBet));
        button("Save limits", b, y + 22, half, () -> {
            long lo = Payments.parseAmount(min.getValue());
            long hi = Payments.parseAmount(max.getValue());
            long over = Payments.parseAmount(big.getValue());
            if (!Config.inRange(lo) || !Config.inRange(hi) || !Config.inRange(over)) notice = "Use 10m to 100b";
            else if (lo > hi) notice = "Min is higher than max";
            else {
                notice = "";
                c.minBet = lo;
                c.maxBet = hi;
                c.bigBet = over;
            }
        });
        y += 44;
        button("Small sound: " + soundName(c.smallSound), a, y, half, () -> c.smallSound = nextSound(c.smallSound));
        button("Big sound: " + soundName(c.bigSound), b, y, half, () -> c.bigSound = nextSound(c.bigSound));
        y += 22;
        button("Small effect: " + effectName(c.smallEffect), a, y, half,
                () -> c.smallEffect = (c.smallEffect + 1) % Effects.STYLES.length);
        button("Big effect: " + effectName(c.effectStyle), b, y, half,
                () -> c.effectStyle = (c.effectStyle + 1) % Effects.STYLES.length);
        y += 22;
        button("Small color: " + Theme.name(c.smallColor), a, y, half, () -> c.smallColor = Theme.next(c.smallColor));
        button("Big color: " + Theme.name(c.bigColor), b, y, half, () -> c.bigColor = Theme.next(c.bigColor));
        y += 22;
        int third = (w - 24) / 3;
        button("Test small", a, y, third, () -> Bets.add("TEST", Math.min(c.minBet, c.bigBet)));
        button("Test big", a + third + 4, y, third, () -> Bets.add("TEST", c.bigBet + 1));
        button("Flag outside: " + onOff(c.flagOutside), a + 2 * third + 8, y, third,
                () -> c.flagOutside = !c.flagOutside);
    }

    private void initAuction() {
        Config c = LapeaceClient.config;
        Auction a = c.auction;
        if (a.running()) {
            int third = (w - 24) / 3;
            button("Test bid", left + 8, bottom(), third, () -> a.bid("TEST", Math.max(1, a.minimum)));
            button("End now", left + 12 + third, bottom(), third, () -> Tracker.endAuction(false));
            button("Cancel", left + 16 + 2 * third, bottom(), third, () -> Tracker.endAuction(true));
            return;
        }
        int half = (w - 20) / 2;
        int b = left + 12 + half;
        card("Pick item", left + 32, top + 52, half - 24, () -> minecraft.setScreen(new ItemPickerScreen(this, (id, name) -> {
            c.auction.itemId = id;
            customName = name;
            c.save();
        })));
        EditBox name = input(b, top + 52, half, "Name your item", customName);
        name.setResponder(v -> customName = v);
        EditBox worth = input(left + 8, top + 74, half, "Worth, ex 500m", worthText);
        worth.setResponder(v -> worthText = v);
        EditBox minimum = input(b, top + 74, half, "Min bid, ex 10m", minText);
        minimum.setResponder(v -> minText = v);
        EditBox time = input(left + 8, top + 96, half, "Minutes or mm:ss", timeText);
        time.setResponder(v -> timeText = v);
        card("Start auction", b, top + 96, half, () -> {
            long value = Payments.parseAmount(worthText);
            long min = Payments.parseAmount(minText);
            long seconds = Payments.parseDuration(timeText);
            if (customName.isBlank()) notice = "Pick or name an item";
            else if (value < 0 || min < 0) notice = "Worth and min need numbers like 10m";
            else if (seconds <= 0) notice = "Time: type 5 or 2:30";
            else {
                a.start(customName.trim(), value, min, seconds, System.currentTimeMillis());
                c.save();
                // close so the timer shows on screen
                minecraft.setScreen(null);
            }
        });
        int i = 0;
        for (Map.Entry<String, Long> owed : List.copyOf(a.refunds.entrySet())) {
            if (i == refundRows()) break;
            int y = top + 134 + i++ * 22;
            String who = owed.getKey();
            long amount = owed.getValue();
            button("Copy /pay", left + w - 142, y, 74,
                    () -> minecraft.keyboardHandler.setClipboard("/pay " + who + " " + amount));
            button("Done", left + w - 64, y, 56, () -> a.refunds.remove(who));
        }
    }

    private int refundRows() {
        return Math.max(1, (h - 166) / 22);
    }

    private void initMoney() {
        Config c = LapeaceClient.config;
        EditBox box = input(left + 8, bottom(), 120, "Balance, ex 1.5b", "");
        button("Set", left + 132, bottom(), 50, () -> {
            long value = Payments.parseAmount(box.getValue());
            if (value < 0) notice = "Type a number like 250m";
            else {
                notice = "";
                c.stats.setBalance(value);
            }
        });
        button("Auto sidebar: " + onOff(c.autoBalance), left + w - 138, bottom(), 130,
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
        grid(10, "Auction timer", c.hudTimer, () -> c.hudTimer = !c.hudTimer);
        grid(11, "Bet box", c.betDisplay, () -> c.betDisplay = !c.betDisplay);
        int third = (w - 24) / 3;
        int y = top + 142;
        button("Box bg: " + Bets.BACKGROUND_NAMES[Math.floorMod(c.betBackground, 4)], left + 8, y, third,
                () -> c.betBackground = (c.betBackground + 1) % 4);
        button("Box size: " + Bets.SCALES[Math.floorMod(c.betScale, Bets.SCALES.length)] + "x", left + 12 + third, y,
                third, () -> c.betScale = (c.betScale + 1) % Bets.SCALES.length);
        button("Timer: " + (c.timerTop ? "Top" : "Middle"), left + 16 + 2 * third, y, third,
                () -> c.timerTop = !c.timerTop);
        int quarter = (w - 28) / 4;
        y += 22;
        button("Box left", left + 8, y, quarter, () -> c.betX = Math.max(0, c.betX - 5));
        button("Box right", left + 12 + quarter, y, quarter, () -> c.betX = Math.min(100, c.betX + 5));
        button("Box up", left + 16 + 2 * quarter, y, quarter, () -> c.betY = Math.max(0, c.betY - 5));
        button("Box down", left + 20 + 3 * quarter, y, quarter, () -> c.betY = Math.min(100, c.betY + 5));
    }

    private void grid(int index, String name, boolean value, Runnable flip) {
        int third = (w - 24) / 3;
        button(name + ": " + onOff(value), left + 8 + (index % 3) * (third + 4), top + 52 + (index / 3) * 22,
                third, flip);
    }

    private void initStyle() {
        Config c = LapeaceClient.config;
        int half = (w - 20) / 2;
        int a = left + 8;
        int b = left + 12 + half;
        int y = top + 52;
        button("Color: " + Theme.name(c.accent), a, y, half, () -> c.accent = Theme.next(c.accent));
        EditBox hex = input(b, y, half - 54, "#8B5CF6", "");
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
        button("100M+/big animation: " + onOff(c.bigAnimation), a, y, half, () -> c.bigAnimation = !c.bigAnimation);
        button("All sounds: " + onOff(c.sounds), b, y, half, () -> c.sounds = !c.sounds);
        y += 24;
        button("Sound pack: " + (c.vanillaSounds ? "Minecraft" : "LaPeace"), a, y, half,
                () -> c.vanillaSounds = !c.vanillaSounds);
        card("Change keybinds", b, y, half, () -> minecraft.setScreen(new KeyBindsScreen(this, minecraft.options)));
        y += 24;
        button(confirmReset ? "Click again to reset" : "Reset stats", a, y, half, () -> {
            if (confirmReset) c.stats.reset();
            confirmReset = !confirmReset;
        });
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        float p = 1f;
        if (LapeaceClient.config.uiAnimations) {
            float t = Math.min(1f, (System.currentTimeMillis() - opened) / 450f);
            p = 1f - (1f - t) * (1f - t) * (1f - t);
        }
        Theme.rounded(g, left, top, w, h, Theme.panel(0x0C0D12));
        g.fill(left + 10, top, left + 10 + (int) ((w - 20) * p), top + 2, Theme.accent());
        drawTitle(g);

        if (tab == 0) drawHome(g, p);
        if (tab == 1) drawBets(g);
        if (tab == 2) drawRules(g);
        if (tab == 3) drawAuction(g);
        if (tab == 4) drawLeaders(g, p);
        if (tab == 5) drawGraph(g, top + 52, h - 106, balanceGraph, p);
        if (tab == 6) drawMoney(g);

        super.render(g, mouseX, mouseY, delta);
        paintCards(g);
        int tw = (w - 16) / TABS.length;
        g.fill(left + 8 + tab * tw, top + 44, left + 6 + (tab + 1) * tw, top + 47, Theme.accent());
        if (!notice.isEmpty()) text(g, notice, left + 10, top + h - 18, RED);
        Effects.draw(g);
    }

    private void drawTitle(GuiGraphics g) {
        String main = "LaPeace Dashboard";
        String by = " (made by lafairsmc)";
        float big = 1.35f, small = 1.0f;
        float x = left + (w - font.width(main) * big - font.width(by) * small) / 2f;
        g.pose().pushMatrix();
        g.pose().translate(x, top + 8);
        g.pose().scale(big, big);
        g.drawString(font, main, 0, 0, WHITE, true);
        g.pose().popMatrix();
        g.pose().pushMatrix();
        g.pose().translate(x + font.width(main) * big, top + 11);
        g.pose().scale(small, small);
        g.drawString(font, by, 0, 0, Theme.accent(), true);
        g.pose().popMatrix();
    }

    private void drawHome(GuiGraphics g, float p) {
        Config c = LapeaceClient.config;
        Stats s = c.stats;
        int third = (w - 24) / 3;
        int half = (w - 20) / 2;
        int y = top + 52;
        signed(g, left + 8, y, third, "BETS UP/DOWN", s.profit(), p);
        stat(g, left + 12 + third, y, third, "BALANCE", s.balanceSet ? money(s.balance) : "waiting...", WHITE);
        signed(g, left + 16 + 2 * third, y, third, "OVERALL", s.net(), p);
        y += 44;
        stat(g, left + 8, y, half, "SALES", "$" + Payments.format(s.totalSales), GREEN);
        stat(g, left + 12 + half, y, half, "SPENT", "$" + Payments.format(s.totalSpent), RED);
        y += 44;
        var board = s.leaderboard();
        stat(g, left + 8, y, half, "TOP PAYER",
                board.isEmpty() ? "nobody yet" : board.get(0).getKey() + " $" + Payments.format(board.get(0).getValue()),
                GOLD);
        String leader = c.auction.leader();
        stat(g, left + 12 + half, y, half, "AUCTION " + c.auction.timeLeft(System.currentTimeMillis()),
                !c.auction.running() ? "not running" : leader == null ? "no bids yet"
                        : leader + " $" + Payments.format(c.auction.bids.get(leader)), Theme.accent());
        y += 44;
        int room = top + h - 28 - y;
        if (room >= 36) drawGraph(g, y, room, false, p);
        else if (!s.recent.isEmpty()) text(g, font.plainSubstrByWidth(s.recent.get(0), w - 20), left + 10, y + 6, GREY);
    }

    private void drawGraph(GuiGraphics g, int y, int height, boolean balance, float p) {
        Stats s = LapeaceClient.config.stats;
        List<Long> data = balance ? s.balanceHistory : s.netHistory;
        long start = balance && !data.isEmpty() ? data.get(0) : 0;
        long now = data.isEmpty() ? start : data.get(data.size() - 1);
        long change = now - start;
        Theme.card(g, left + 8, y, w - 16, height);
        text(g, balance ? "BALANCE" : "MONEY UP / DOWN", left + 16, y + 5, GREY);
        rightText(g, (change >= 0 ? "UP +$" : "DOWN -$") + Payments.format(Math.abs(change)), left + w - 16, y + 5,
                change >= 0 ? GREEN : RED);
        Graph.draw(g, data, start, left + 16, y + 18, w - 32, height - 23, p);
    }

    private void drawBets(GuiGraphics g) {
        Config c = LapeaceClient.config;
        int per = perPage();
        text(g, "PENDING BETS: " + c.bets.size()
                + (c.auction.refunds.isEmpty() ? "" : "   Refunds owed: " + c.auction.refunds.size() + " (Auction tab)"),
                left + 10, top + 51, GREY);
        for (int i = page * per; i < Math.min(c.bets.size(), (page + 1) * per); i++) {
            Bets.Bet bet = c.bets.get(i);
            int y = top + 62 + (i % per) * 22;
            Theme.card(g, left + 8, y, w - 80, 20);
            Avatars.face(g, bet.name, left + 14, y + 4, 12);
            text(g, bet.name, left + 32, y + 6, WHITE);
            rightText(g, "$" + Payments.format(bet.amount), left + w - 80, y + 6,
                    bet.amount > c.bigBet ? c.bigColor : c.smallColor);
        }
    }

    private void drawRules(GuiGraphics g) {
        int half = (w - 20) / 2;
        text(g, "Min bet", left + 10, top + 58, GREY);
        text(g, "Max bet", left + 14 + half, top + 58, GREY);
        text(g, "Big over", left + 10, top + 80, GREY);
    }

    private void drawAuction(GuiGraphics g) {
        Auction a = LapeaceClient.config.auction;
        ItemStack icon = ItemIcons.stack(a.itemId);
        if (!a.running()) {
            Theme.card(g, left + 8, top + 52, 20, 20);
            if (!icon.isEmpty()) g.renderItem(icon, left + 10, top + 54);
            fitted(g, a.lastResult.isEmpty() ? "Payments count as bids while it runs" : a.lastResult,
                    left + w / 2f, top + 121, w - 16, 1f, a.lastResult.isEmpty() ? GREY : GOLD);
            int i = 0;
            for (var owed : a.refunds.entrySet()) {
                if (i == refundRows()) break;
                text(g, "Refund " + owed.getKey() + " $" + Payments.format(owed.getValue()),
                        left + 10, top + 140 + i++ * 22, RED);
            }
            return;
        }
        Theme.card(g, left + 8, top + 52, w - 16, 44);
        if (!icon.isEmpty()) g.renderItem(icon, left + 16, top + 62);
        text(g, font.plainSubstrByWidth(a.item, w - 120), left + 40, top + 59, WHITE);
        text(g, "Worth $" + Payments.format(a.worth) + "   Min $" + Payments.format(a.minimum), left + 40, top + 72, GREY);
        rightText(g, a.timeLeft(System.currentTimeMillis()), left + w - 18, top + 59, Theme.accent());
        var ranking = a.ranking();
        if (ranking.isEmpty()) fitted(g, "Waiting for bids...", left + w / 2f, top + 130, w, 1f, GREY);
        String leader = a.leader();
        int rows = Math.min(ranking.size(), (h - 150) / 16);
        for (int i = 0; i < rows; i++) {
            var bid = ranking.get(i);
            boolean first = bid.getKey().equals(leader);
            boolean low = bid.getValue() < a.minimum;
            int y = top + 100 + i * 16;
            Theme.card(g, left + 8, y, w - 16, 14);
            Avatars.face(g, bid.getKey(), left + 14, y + 2, 10);
            text(g, bid.getKey() + (first ? "  HIGHEST" : low ? "  below min" : ""), left + 30, y + 3,
                    first ? GOLD : low ? GREY : WHITE);
            rightText(g, "$" + Payments.format(bid.getValue()), left + w - 16, y + 3, first ? GOLD : WHITE);
        }
    }

    private void drawLeaders(GuiGraphics g, float p) {
        List<Map.Entry<String, Long>> board = LapeaceClient.config.stats.leaderboard();
        if (board.isEmpty()) {
            fitted(g, "Nobody has paid you yet", left + w / 2f, top + 120, w, 1f, GREY);
            return;
        }
        float scale = h >= 270 ? 2f : 1.5f;
        int floor = top + 52 + (int) (32 * scale) + 46;
        Theme.card(g, left + 8, top + 50, w - 16, floor - top - 46);
        int column = Math.min(110, (w - 40) / 3);
        int[] order = {1, 0, 2};
        int[] heights = {32, 24, 18};
        int[] medals = {GOLD, 0xFFC9D1E0, 0xFFE0955A};
        String[] places = {"1st", "2nd", "3rd"};
        for (int slot = 0; slot < 3; slot++) {
            int rank = order[slot];
            if (rank >= board.size()) continue;
            var entry = board.get(rank);
            int cx = left + w / 2 + (slot - 1) * (column + 4);
            int block = (int) (heights[rank] * p);
            Theme.rounded(g, cx - column / 2, floor - Math.max(7, block), column, Math.max(7, block),
                    Theme.withAlpha(medals[rank], 0x70));
            int feet = floor - Math.max(7, block);
            Avatars.standing(g, entry.getKey(), cx - 8 * scale, feet - 32 * scale, scale);
            fitted(g, entry.getKey(), cx, feet - 32 * scale - 10, column, 1f, medals[rank]);
            if (block >= 17) {
                fitted(g, places[rank] + "  $" + Payments.format(entry.getValue()), cx, floor - block + 5,
                        column - 4, 1f, WHITE);
            }
        }
        int y = floor + 6;
        for (int i = 3; i < board.size() && y + 15 <= top + h - 28; i++, y += 17) {
            var entry = board.get(i);
            Theme.card(g, left + 8, y, w - 16, 15);
            text(g, (i + 1) + "th", left + 14, y + 4, GREY);
            Avatars.face(g, entry.getKey(), left + 42, y + 2, 11);
            text(g, entry.getKey(), left + 60, y + 4, WHITE);
            rightText(g, "$" + Payments.format(entry.getValue()), left + w - 16, y + 4, Theme.accent());
        }
    }

    private void drawMoney(GuiGraphics g) {
        Stats s = LapeaceClient.config.stats;
        int cardHeight = h - 148;
        Theme.card(g, left + 8, top + 52, w - 16, cardHeight);
        if (s.recent.isEmpty()) text(g, "No activity yet", left + 16, top + 60, GREY);
        for (int i = 0; i < Math.min((cardHeight - 6) / 12, s.recent.size()); i++) {
            String line = s.recent.get(i);
            text(g, font.plainSubstrByWidth(line, w - 32), left + 16, top + 57 + i * 12,
                    line.startsWith("+") ? GREEN : RED);
        }
        int y = top + 56 + cardHeight;
        text(g, "Not recognised (screenshot these):", left + 10, y, GREY);
        for (int i = 0; i < s.unknown.size(); i++) {
            text(g, font.plainSubstrByWidth(s.unknown.get(i), w - 24), left + 10, y + 11 + i * 10, WHITE);
        }
    }

    private void signed(GuiGraphics g, int x, int y, int width, String label, long value, float p) {
        long shown = (long) (Math.abs(value) * (double) p);
        stat(g, x, y, width, label, (value >= 0 ? "+$" : "-$") + Payments.format(shown), value >= 0 ? GREEN : RED);
    }

    private void stat(GuiGraphics g, int x, int y, int width, String label, String value, int color) {
        Theme.card(g, x, y, width, 41);
        text(g, label, x + 8, y + 7, GREY);
        float scale = Math.min(1.4f, (width - 14) / (float) Math.max(1, font.width(value)));
        g.pose().pushMatrix();
        g.pose().translate(x + 8, y + 22);
        g.pose().scale(scale, scale);
        g.drawString(font, value, 0, 0, color, true);
        g.pose().popMatrix();
    }

    private static String soundName(String id) {
        for (int i = 0; i < SOUNDS.length; i++) if (SOUNDS[i].equals(id)) return SOUND_NAMES[i];
        return "Chime";
    }

    private static String nextSound(String id) {
        int next = 0;
        for (int i = 0; i < SOUNDS.length; i++) if (SOUNDS[i].equals(id)) next = (i + 1) % SOUNDS.length;
        Sounds.play(SOUNDS[next]);
        return SOUNDS[next];
    }

    private static String effectName(int index) {
        return Effects.STYLES[Math.floorMod(index, Effects.STYLES.length)];
    }

    private static String money(long value) {
        return (value < 0 ? "-$" : "$") + Payments.format(Math.abs(value));
    }

    private static String onOff(boolean value) {
        return value ? "ON" : "OFF";
    }
}
