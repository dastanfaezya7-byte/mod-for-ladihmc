package dev.lapeace;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Map;

public class DashboardScreen extends Screen {
    private static final String[] TABS = {"Overview", "Leaderboard", "Timer", "Style"};
    private static final int GREEN = 0xFF3DDC84;
    private static final int RED = 0xFFFF6B6B;
    private static final int GREY = 0xFF9AA0B4;
    private static final int WHITE = 0xFFFFFFFF;

    private static int tab;
    private long opened = System.currentTimeMillis();
    private boolean confirmReset;
    private String notice = "";
    private int left, top, w;

    public DashboardScreen() {
        super(Component.literal("Lapeace Dashboard"));
    }

    @Override
    protected void init() {
        w = Math.min(380, width - 8);
        left = (width - w) / 2;
        top = Math.max(2, (height - 232) / 2);
        int tw = (w - 16) / TABS.length;
        for (int i = 0; i < TABS.length; i++) {
            int target = i;
            String name = i == tab ? "[ " + TABS[i] + " ]" : TABS[i];
            button(name, left + 8 + i * tw, top + 22, tw - 2, () -> {
                tab = target;
                notice = "";
                confirmReset = false;
                opened = System.currentTimeMillis();
            });
        }
        if (tab == 0) initOverview();
        if (tab == 2) initTimer();
        if (tab == 3) initStyle();
        button("Close", left + w / 2 - 50, top + 208, 100, this::onClose);
    }

    private void initOverview() {
        EditBox box = input(left + 8, top + 184, 120, "Your balance, ex 1.5b");
        button("Set balance", left + 132, top + 184, 90, () -> {
            long value = Payments.parseAmount(box.getValue());
            if (value < 0) {
                notice = "Type a number like 250m or 1.5b";
                return;
            }
            Stats s = LapeaceClient.config.stats;
            s.balance = value;
            s.balanceSet = true;
            notice = "";
        });
        button("Pending bets", left + w - 108, top + 184, 100, () -> minecraft.setScreen(new BetsScreen()));
    }

    private void initTimer() {
        EditBox box = input(left + w / 2 - 105, top + 136, 120, "Minutes or mm:ss");
        button("Start", left + w / 2 + 19, top + 136, 86, () -> {
            long seconds = Payments.parseDuration(box.getValue());
            if (seconds <= 0) notice = "Type 5 or 2:30";
            else {
                notice = "";
                AuctionTimer.start(seconds);
            }
        });
        int[] minutes = {1, 5, 10, 30};
        for (int i = 0; i < minutes.length; i++) {
            int m = minutes[i];
            button(m + " min", left + w / 2 - 105 + i * 53, top + 160, 51, () -> AuctionTimer.start(m * 60L));
        }
        button("Stop timer", left + w / 2 - 50, top + 184, 100, AuctionTimer::stop);
    }

    private void initStyle() {
        Config c = LapeaceClient.config;
        int half = (w - 20) / 2;
        int a = left + 8;
        int b = left + 12 + half;
        int y = top + 46;
        button("Color: " + Theme.accentName(), a, y, half, () -> {
            int next = 0;
            for (int i = 0; i < Theme.ACCENTS.length; i++)
                if (Theme.ACCENTS[i] == Theme.accent()) next = (i + 1) % Theme.ACCENTS.length;
            c.accent = Theme.ACCENTS[next];
        });
        EditBox hex = input(b, y, half - 52, "#8B5CF6");
        button("Apply", b + half - 50, y, 50, () -> {
            String value = hex.getValue().trim().replace("#", "");
            if (value.matches("[0-9a-fA-F]{6}")) {
                c.accent = 0xFF000000 | Integer.parseInt(value, 16);
                notice = "";
            } else notice = "Use a hex color like #FF00AA";
        });
        y += 22;
        button("Panels: " + Theme.OPACITY_NAMES[Math.floorMod(c.opacity, 4)], a, y, half,
                () -> c.opacity = (c.opacity + 1) % Theme.OPACITY.length);
        button("Menu animations: " + onOff(c.uiAnimations), b, y, half, () -> c.uiAnimations = !c.uiAnimations);
        y += 22;
        button("100M+ animation: " + onOff(c.bigAnimation), a, y, half, () -> c.bigAnimation = !c.bigAnimation);
        button("Effect: " + Effects.STYLES[Math.floorMod(c.effectStyle, Effects.STYLES.length)], b, y, half,
                () -> c.effectStyle = (c.effectStyle + 1) % Effects.STYLES.length);
        y += 22;
        button("Sounds: " + onOff(c.sounds), a, y, half, () -> c.sounds = !c.sounds);
        button("Sound pack: " + (c.vanillaSounds ? "Minecraft" : "Lapeace"), b, y, half,
                () -> c.vanillaSounds = !c.vanillaSounds);
        y += 22;
        button("Test bet", a, y, half, () -> Bets.add("TEST", c.minBet + 1_000_000L));
        button("Test 100M+", b, y, half, () -> Bets.add("TEST", c.bigBet + 50_000_000L));
        y += 22;
        button("Timer on HUD: " + onOff(c.hudTimer), a, y, half, () -> c.hudTimer = !c.hudTimer);
        button("Bet box settings", b, y, half, () -> minecraft.setScreen(new BetSettingsScreen()));
        y += 22;
        button(confirmReset ? "Click again to reset" : "Reset stats", a, y, half, () -> {
            if (confirmReset) c.stats.reset();
            confirmReset = !confirmReset;
        });
    }

    private EditBox input(int x, int y, int width, String hint) {
        EditBox box = new EditBox(font, x, y, width, 20, Component.literal(hint));
        box.setMaxLength(24);
        box.setHint(Component.literal(hint));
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

        if (tab == 0) drawOverview(g, p);
        if (tab == 1) drawLeaderboard(g, p);
        if (tab == 2) drawTimer(g);

        super.render(g, mouseX, mouseY, delta);
        if (!notice.isEmpty()) center(g, notice, left + w / 2, top + 198, RED);
        Effects.draw(g);
    }

    private void drawOverview(GuiGraphics g, float p) {
        Stats s = LapeaceClient.config.stats;
        int third = (w - 24) / 3;
        long profit = s.profit();
        long shown = (long) (Math.abs(profit) * (double) p);
        stat(g, left + 8, top + 46, third, profit >= 0 ? "YOU'RE UP" : "YOU'RE DOWN",
                (profit >= 0 ? "+$" : "-$") + Payments.format(shown), profit >= 0 ? GREEN : RED);
        stat(g, left + 12 + third, top + 46, third, "BALANCE",
                s.balanceSet ? money(s.balance) : "not set", WHITE);
        stat(g, left + 16 + 2 * third, top + 46, third, "RECEIVED", "$" + Payments.format(s.totalIn), WHITE);

        int half = (w - 20) / 2;
        List<Map.Entry<String, Long>> board = s.leaderboard();
        stat(g, left + 8, top + 96, half, "TOP PAYER",
                board.isEmpty() ? "nobody yet" : board.get(0).getKey() + " $" + Payments.format(board.get(0).getValue()),
                0xFFFFD700);
        stat(g, left + 12 + half, top + 96, half, "BETS / TIMER",
                LapeaceClient.config.bets.size() + " pending  " + AuctionTimer.text(), Theme.accent());

        Theme.card(g, left + 8, top + 146, w - 16, 34);
        if (s.recent.isEmpty()) g.drawString(font, "No payments yet", left + 16, top + 158, GREY, true);
        for (int i = 0; i < Math.min(2, s.recent.size()); i++) {
            String line = s.recent.get(i);
            g.drawString(font, line, left + 16, top + 152 + i * 13, line.startsWith("+") ? GREEN : RED, true);
        }
    }

    private void drawLeaderboard(GuiGraphics g, float p) {
        List<Map.Entry<String, Long>> board = LapeaceClient.config.stats.leaderboard();
        if (board.isEmpty()) {
            center(g, "Nobody has paid you yet", left + w / 2, top + 110, GREY);
            return;
        }
        String[] places = {"1st", "2nd", "3rd", "4th", "5th", "6th", "7th"};
        int[] medals = {0xFFFFD700, 0xFFC9D1E0, 0xFFE0955A};
        long best = Math.max(1, board.get(0).getValue());
        for (int i = 0; i < Math.min(places.length, board.size()); i++) {
            var entry = board.get(i);
            int y = top + 48 + i * 22;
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

    private void drawTimer(GuiGraphics g) {
        Theme.card(g, left + 8, top + 46, w - 16, 84);
        center(g, "AUCTION TIMER", left + w / 2, top + 56, GREY);
        g.pose().pushMatrix();
        g.pose().translate(left + w / 2f, top + 74);
        g.pose().scale(3f, 3f);
        center(g, AuctionTimer.text(), 0, 0, WHITE);
        g.pose().popMatrix();
        if (AuctionTimer.running()) {
            double part = AuctionTimer.remainingMs() / (double) Math.max(1, LapeaceClient.config.auctionLength);
            g.fill(left + 20, top + 114, left + 20 + (int) ((w - 40) * Math.min(1, part)), top + 118, Theme.accent());
        }
    }

    private void stat(GuiGraphics g, int x, int y, int width, String label, String value, int color) {
        Theme.card(g, x, y, width, 46);
        g.drawString(font, label, x + 8, y + 8, GREY, true);
        float scale = Math.min(1.4f, (width - 14) / (float) Math.max(1, font.width(value)));
        g.pose().pushMatrix();
        g.pose().translate(x + 8, y + 25);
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
