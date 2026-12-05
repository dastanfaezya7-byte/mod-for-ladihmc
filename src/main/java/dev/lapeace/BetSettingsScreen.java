package dev.lapeace;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class BetSettingsScreen extends Screen {
    private static final long[] MINIMUMS = {1_000_000L, 5_000_000L, 10_000_000L, 50_000_000L};

    public BetSettingsScreen() {
        super(Component.literal("Customize Bets"));
    }

    @Override
    protected void init() {
        Config c = LapeaceClient.config;
        int left = width / 2 - 154;
        int right = width / 2 + 4;
        button("Display: " + onOff(c.betDisplay), left, 36, 150, () -> c.betDisplay = !c.betDisplay);
        button("Hold bets: " + onOff(c.holdBets), right, 36, 150, () -> {
            c.holdBets = !c.holdBets;
            // restart timers so existing bets don't vanish instantly
            c.bets.forEach(b -> b.time = System.currentTimeMillis());
        });
        button("Color: " + Bets.COLOR_NAMES[Math.floorMod(c.betColor, Bets.COLORS.length)], left, 60, 150,
                () -> c.betColor = (c.betColor + 1) % Bets.COLORS.length);
        button("Background: " + Bets.BACKGROUND_NAMES[Math.floorMod(c.betBackground, Bets.BACKGROUNDS.length)],
                right, 60, 150, () -> c.betBackground = (c.betBackground + 1) % Bets.BACKGROUNDS.length);
        button("Size: " + Bets.SCALES[Math.floorMod(c.betScale, Bets.SCALES.length)] + "x", left, 84, 150,
                () -> c.betScale = (c.betScale + 1) % Bets.SCALES.length);
        button("Sounds: " + onOff(c.sounds), right, 84, 150, () -> c.sounds = !c.sounds);
        button("Show bets over: $" + Payments.format(c.minBet), left, 108, 150, () -> c.minBet = next(c.minBet));
        button("Test bet", right, 108, 75, () -> Bets.add("TEST", c.minBet + 1_000_000L));
        button("Test big", right + 75, 108, 75, () -> Bets.add("TEST", c.bigBet + 50_000_000L));
        button("Left", left, 132, 74, () -> c.betX = Math.max(0, c.betX - 5));
        button("Right", left + 78, 132, 74, () -> c.betX = Math.min(100, c.betX + 5));
        button("Up", right, 132, 74, () -> c.betY = Math.max(0, c.betY - 5));
        button("Down", right + 78, 132, 74, () -> c.betY = Math.min(100, c.betY + 5));
        button("Manage bets", left, 164, 150, () -> minecraft.setScreen(new BetsScreen()));
        button("Done", right, 164, 150, this::onClose);
    }

    private static long next(long current) {
        for (long option : MINIMUMS) if (option > current) return option;
        return MINIMUMS[0];
    }

    private static String onOff(boolean value) {
        return value ? "ON" : "OFF";
    }

    private void button(String text, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(text), b -> {
            action.run();
            LapeaceClient.config.save();
            if (minecraft.screen == this) rebuildWidgets();
        }).bounds(x, y, w, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawString(font, title, (width - font.width(title)) / 2, 18, 0xFFFFFFFF, true);
    }
}
