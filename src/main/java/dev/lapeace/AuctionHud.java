package dev.lapeace;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

/** The big auction timer shown while you play. */
public final class AuctionHud {
    private static long endedAt;

    public static void ended() {
        endedAt = System.currentTimeMillis();
    }

    public static void draw(GuiGraphics g) {
        Config c = LapeaceClient.config;
        Auction a = c.auction;
        boolean result = !a.running() && System.currentTimeMillis() - endedAt < 6000;
        if (!c.hudTimer || (!a.running() && !result)) return;
        Font font = Minecraft.getInstance().font;
        int w = 190;
        int x = (g.guiWidth() - w) / 2;
        int y = c.timerTop ? 8 : Math.max(8, g.guiHeight() / 2 - 84);
        Theme.rounded(g, x, y, w, 62, Theme.panel(0x0C0D12));
        g.fill(x + 6, y, x + w - 6, y + 2, Theme.accent());
        if (result) {
            center(g, font, "AUCTION OVER", x + w / 2, y + 16, Theme.accent(), 1.4f, w - 12);
            center(g, font, a.lastResult, x + w / 2, y + 38, 0xFFFFD700, 1f, w - 12);
            return;
        }
        ItemStack icon = ItemIcons.stack(a.itemId);
        if (!icon.isEmpty()) {
            g.pose().pushMatrix();
            g.pose().translate(x + 8, y + 10);
            g.pose().scale(2f, 2f);
            g.renderItem(icon, 0, 0);
            g.pose().popMatrix();
        }
        long left = a.end - System.currentTimeMillis();
        center(g, font, a.item, x + 114, y + 7, 0xFFFFFFFF, 1f, 142);
        center(g, font, a.timeLeft(System.currentTimeMillis()), x + 114, y + 19,
                left <= 10_000 ? 0xFFFF6B6B : Theme.accent(), 2.2f, 142);
        String leader = a.leader();
        center(g, font, leader == null ? "Min bid $" + Payments.format(a.minimum)
                : "Highest: " + leader + " $" + Payments.format(a.bids.get(leader)),
                x + w / 2, y + 44, 0xFFFFD700, 1f, w - 12);
        double part = left / (double) Math.max(1, a.length);
        g.fill(x + 8, y + 56, x + 8 + (int) ((w - 16) * Math.max(0, Math.min(1, part))), y + 59, Theme.accent());
    }

    private static void center(GuiGraphics g, Font font, String text, int x, int y, int color, float scale, int max) {
        float s = Math.min(scale, max / (float) Math.max(1, font.width(text)));
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(s, s);
        g.drawString(font, text, -font.width(text) / 2, 0, color, true);
        g.pose().popMatrix();
    }
}
