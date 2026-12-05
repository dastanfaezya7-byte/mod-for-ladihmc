package dev.lapeace;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.screens.Screen;

import java.util.function.BooleanSupplier;

public class ModMenuScreen extends Screen {
    private int index;

    public ModMenuScreen() {
        super(Component.literal("Lapeace Client"));
    }

    @Override
    protected void init() {
        index = 0;
        Config c = LapeaceClient.config;
        toggle("Title", () -> c.title, () -> c.title = !c.title);
        toggle("FPS", () -> c.fps, () -> c.fps = !c.fps);
        toggle("Ping", () -> c.ping, () -> c.ping = !c.ping);
        toggle("Coordinates", () -> c.coords, () -> c.coords = !c.coords);
        toggle("Direction", () -> c.direction, () -> c.direction = !c.direction);
        toggle("Clock", () -> c.clock, () -> c.clock = !c.clock);
        toggle("Armor", () -> c.armor, () -> c.armor = !c.armor);
        toggle("Right side", () -> c.rightSide, () -> c.rightSide = !c.rightSide);

        toggle("Profit", () -> c.hudProfit, () -> c.hudProfit = !c.hudProfit);
        toggle("Balance", () -> c.hudBalance, () -> c.hudBalance = !c.hudBalance);

        addRenderableWidget(Button.builder(Component.literal("Dashboard"),
                        b -> minecraft.setScreen(new DashboardScreen()))
                .bounds(width / 2 - 75, 50 + 5 * 24 + 32, 150, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Bet tracker"),
                        b -> minecraft.setScreen(new BetSettingsScreen()))
                .bounds(width / 2 - 154, 50 + 5 * 24 + 8, 150, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(width / 2 + 4, 50 + 5 * 24 + 8, 150, 20).build());
    }

    private void toggle(String name, BooleanSupplier value, Runnable flip) {
        int x = width / 2 - 154 + (index % 2) * 158;
        int y = 50 + (index / 2) * 24;
        index++;
        addRenderableWidget(Button.builder(label(name, value), b -> {
            flip.run();
            LapeaceClient.config.save();
            b.setMessage(label(name, value));
        }).bounds(x, y, 150, 20).build());
    }

    private static Component label(String name, BooleanSupplier value) {
        return Component.literal(name + ": " + (value.getAsBoolean() ? "ON" : "OFF"));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawString(font, title, (width - font.width(title)) / 2, 28, 0xFFFFFFFF, true);
    }
}
