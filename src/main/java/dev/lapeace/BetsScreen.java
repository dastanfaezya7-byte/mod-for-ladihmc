package dev.lapeace;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class BetsScreen extends Screen {
    private static final int PER_PAGE = 5;
    private int page;

    public BetsScreen() {
        super(Component.literal("Pending Bets"));
    }

    @Override
    protected void init() {
        Config c = LapeaceClient.config;
        int pages = Math.max(1, (c.bets.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.min(page, pages - 1);
        int end = Math.min(c.bets.size(), (page + 1) * PER_PAGE);
        int y = 44;
        for (int i = page * PER_PAGE; i < end; i++) {
            Bets.Bet bet = c.bets.get(i);
            String label = "Remove: " + bet.name + "  $" + Payments.format(bet.amount);
            button(label, width / 2 - 110, y, 220, () -> {
                c.bets.remove(bet);
                c.save();
            });
            y += 22;
        }
        button("< Page", width / 2 - 110, 160, 70, () -> page = Math.max(0, page - 1));
        button("Page >", width / 2 + 40, 160, 70, () -> page++);
        button("Customize", width / 2 - 110, 184, 108, () -> minecraft.setScreen(new BetSettingsScreen()));
        button("Close", width / 2 + 2, 184, 108, this::onClose);
    }

    private void button(String text, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(text), b -> {
            action.run();
            if (minecraft.screen == this) rebuildWidgets();
        }).bounds(x, y, w, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        String heading = "Pending Bets: " + LapeaceClient.config.bets.size();
        graphics.drawString(font, heading, (width - font.width(heading)) / 2, 24, 0xFFFFFFFF, true);
    }
}
