package dev.lapeace;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

public final class Bets {
    public static final int[] COLORS = {0xFFFFD700, 0xFF7FFFD4, 0xFFFF66CC, 0xFF66CCFF, 0xFF77FF77, 0xFFFFFFFF};
    public static final String[] COLOR_NAMES = {"Gold", "Aqua", "Pink", "Blue", "Green", "White"};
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
        Payments.Payment payment = Payments.parse(text);
        if (payment != null && payment.amount() > LapeaceClient.config.minBet) {
            add(payment.name(), payment.amount());
        }
    }

    public static void add(String name, long amount) {
        Config c = LapeaceClient.config;
        c.bets.add(new Bet(name, amount));
        c.save();
        if (c.sounds) playSound(amount > c.bigBet);
    }

    private static void playSound(boolean big) {
        var sounds = Minecraft.getInstance().getSoundManager();
        if (big) {
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f));
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.TOTEM_USE, 1.2f, 0.6f));
        } else {
            sounds.play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.4f, 1.0f));
        }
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
        int color = COLORS[Math.floorMod(c.betColor, COLORS.length)];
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
            graphics.drawString(client.font, line, 4, row, bet.amount > c.bigBet ? 0xFFFF5555 : 0xFFFFFFFF, true);
            row += 11;
        }
        if (c.bets.size() > shown) {
            graphics.drawString(client.font, "+" + (c.bets.size() - shown) + " more", 4, row, color, true);
        }
        graphics.pose().popMatrix();
    }
}
