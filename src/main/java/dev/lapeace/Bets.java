package dev.lapeace;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class Bets {
    public static final int[] BACKGROUNDS = {0x00000000, 0x60000000, 0xA0000000, 0xE0000000};
    public static final String[] BACKGROUND_NAMES = {"None", "Light", "Medium", "Dark"};
    public static final float[] SCALES = {0.75f, 1.0f, 1.25f, 1.5f, 2.0f};
    private static final long TEMPORARY_MS = 15_000;

    public static class Bet {
        public String name;
        public long amount;
        public long time;

        public Bet(String name, long amount) {
            this.name = name;
            this.amount = amount;
            this.time = System.currentTimeMillis();
        }
    }

    public static void onMessage(String text) {
        Config c = LapeaceClient.config;
        Payments.Payment in = Payments.parse(text);
        if (in != null) {
            c.stats.received(in.name(), in.amount());
            if (in.amount() > c.minBet || in.amount() > c.bigBet) add(in.name(), in.amount());
            else c.save();
            return;
        }
        Payments.Payment out = Payments.parseSent(text);
        if (out != null) {
            c.stats.sent(out.name(), out.amount());
            c.save();
            Sounds.play("sent");
        }
    }

    public static void add(String name, long amount) {
        Config c = LapeaceClient.config;
        c.bets.add(new Bet(name, amount));
        c.save();
        boolean big = amount > c.bigBet;
        Sounds.play(big ? "bigwin" : "bet");
        if (big) Effects.bigPayment(name, amount);
    }

    /** With hold off, bets disappear on their own. */
    public static void tick() {
        Config c = LapeaceClient.config;
        if (c.holdBets) return;
        long cutoff = System.currentTimeMillis() - TEMPORARY_MS;
        if (c.bets.removeIf(b -> b.time < cutoff)) c.save();
    }

    public static void draw(GuiGraphics graphics) {
        Config c = LapeaceClient.config;
        if (!c.betDisplay || c.bets.isEmpty()) return;
        Minecraft client = Minecraft.getInstance();
        float scale = SCALES[Math.floorMod(c.betScale, SCALES.length)];
        int color = Theme.accent();
        int background = BACKGROUNDS[Math.floorMod(c.betBackground, BACKGROUNDS.length)];
        int shown = Math.min(c.bets.size(), 6);
        int height = 14 + shown * 11 + (c.bets.size() > shown ? 11 : 0);
        int width = 150;
        int x = Math.round(Math.max(0, graphics.guiWidth() - width * scale) * c.betX / 100f);
        int y = Math.round(Math.max(0, graphics.guiHeight() - height * scale) * c.betY / 100f);

        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale, scale);
        graphics.fill(0, 0, width, height, background);
        graphics.drawString(client.font, "PENDING BETS (" + c.bets.size() + ")", 4, 3, color, true);
        int row = 15;
        for (int i = 0; i < shown; i++) {
            Bet bet = c.bets.get(i);
            String line = bet.name + "  $" + Payments.format(bet.amount)
                    + (bet.amount > c.bigBet ? "  BIG!" : "");
            long age = System.currentTimeMillis() - bet.time;
            int slide = c.uiAnimations && age < 400 ? (int) ((400 - age) / 4) : 0;
            graphics.drawString(client.font, line, 4 + slide, row, bet.amount > c.bigBet ? 0xFFFF5555 : 0xFFFFFFFF, true);
            row += 11;
        }
        if (c.bets.size() > shown) {
            graphics.drawString(client.font, "+" + (c.bets.size() - shown) + " more", 4, row, color, true);
        }
        graphics.pose().popMatrix();
    }
}
