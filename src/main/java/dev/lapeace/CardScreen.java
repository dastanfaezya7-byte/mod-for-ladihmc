package dev.lapeace;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Shared look: buttons painted as dashboard cards. */
public abstract class CardScreen extends Screen {
    protected static final int GREEN = 0xFF3DDC84;
    protected static final int RED = 0xFFFF6B6B;
    protected static final int GREY = 0xFF9AA0B4;
    protected static final int WHITE = 0xFFFFFFFF;
    protected static final int GOLD = 0xFFFFD700;

    private record Card(Button button, String label) {}

    private final List<Card> cards = new ArrayList<>();
    protected int left, top, w, h;

    protected CardScreen(String title) {
        super(Component.literal(title));
    }

    protected void layout() {
        cards.clear();
        w = Math.min(520, width - 8);
        h = Math.max(232, Math.min(300, height - 4));
        left = (width - w) / 2;
        top = Math.max(2, (height - h) / 2);
    }

    protected Button card(String label, int x, int y, int width, Runnable action) {
        Button button = Button.builder(Component.literal(label), b -> action.run()).bounds(x, y, width, 20).build();
        cards.add(new Card(button, label));
        return addRenderableWidget(button);
    }

    protected EditBox input(int x, int y, int width, String hint, String value) {
        EditBox box = new EditBox(font, x, y, width, 20, Component.literal(hint));
        box.setMaxLength(48);
        box.setHint(Component.literal(hint));
        box.setValue(value);
        return addRenderableWidget(box);
    }

    protected void paintCards(GuiGraphics g) {
        g.nextStratum();
        for (Card card : cards) {
            Button b = card.button();
            int x = b.getX(), y = b.getY(), cw = b.getWidth(), ch = b.getHeight();
            g.fill(x, y, x + cw, y + ch, b.isHovered() ? 0xFF2C3042 : 0xFF1B1D26);
            g.fill(x, y, x + cw, y + 1, Theme.accent());
            if (b.isHovered()) g.fill(x, y + ch - 2, x + cw, y + ch, Theme.accent());
            fitted(g, card.label(), x + cw / 2f, y + 6, cw - 4, 1f, WHITE);
        }
    }

    /** Centred text that shrinks to fit. */
    protected void fitted(GuiGraphics g, String text, float x, float y, int max, float scale, int color) {
        float s = Math.min(scale, max / (float) Math.max(1, font.width(text)));
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(s, s);
        g.drawString(font, text, -font.width(text) / 2, 0, color, true);
        g.pose().popMatrix();
    }

    protected void text(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(font, s, x, y, color, true);
    }

    protected void rightText(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(font, s, x - font.width(s), y, color, true);
    }
}
