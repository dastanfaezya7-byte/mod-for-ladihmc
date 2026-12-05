package dev.lapeace;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Celebration shown for payments over the big limit. */
public final class Effects {
    public static final String[] STYLES = {"All", "Confetti", "Glow", "Banner"};
    private static final long LENGTH = 4000;
    private static long started;
    private static String text = "";

    public static void bigPayment(String name, long amount) {
        if (!LapeaceClient.config.bigAnimation) return;
        started = System.currentTimeMillis();
        text = name + " paid $" + Payments.format(amount) + "!";
    }

    public static void draw(GuiGraphics g) {
        long age = System.currentTimeMillis() - started;
        if (age >= LENGTH || !LapeaceClient.config.bigAnimation) return;
        int style = Math.floorMod(LapeaceClient.config.effectStyle, STYLES.length);
        int w = g.guiWidth();
        int h = g.guiHeight();
        float t = age / (float) LENGTH;
        int fade = (int) (255 * Math.min(1f, (1f - t) * 3f));

        if (style == 0 || style == 2) {
            // one slow fade, no strobing
            int glow = Theme.withAlpha(Theme.accent(), (int) (0x70 * (1f - t)));
            g.fillGradient(0, 0, w, h / 3, glow, 0x00000000);
            g.fillGradient(0, h - h / 3, w, h, 0x00000000, glow);
        }
        if (style == 0 || style == 1) {
            for (int i = 0; i < 90; i++) {
                int x = Math.floorMod(i * 73 + (int) (Math.sin(age / 250.0 + i) * 8), Math.max(1, w));
                int y = (int) (-20 - (i * 37 % 120) + t * (h + 160) * (0.8f + (i % 5) * 0.12f));
                int color = Theme.ACCENTS[i % Theme.ACCENTS.length];
                g.fill(x, y, x + 3, y + 5, Theme.withAlpha(color, fade));
            }
        }
        if ((style == 0 || style == 3) && fade > 8) {
            var font = Minecraft.getInstance().font;
            float slide = Math.min(1f, age / 350f);
            float ease = 1f - (1f - slide) * (1f - slide);
            int bw = (int) (font.width(text) * 1.5f) + 30;
            int y = (int) (-40 + 70 * ease);
            Theme.rounded(g, (w - bw) / 2, y, bw, 34, Theme.withAlpha(0x12131A, fade * 230 / 255));
            g.fill((w - bw) / 2 + 6, y, (w + bw) / 2 - 6, y + 2, Theme.withAlpha(Theme.accent(), fade));
            g.drawString(font, "BIG PAYMENT", (w - font.width("BIG PAYMENT")) / 2, y + 6,
                    Theme.withAlpha(Theme.accent(), fade), true);
            g.pose().pushMatrix();
            g.pose().translate(w / 2f, y + 18);
            g.pose().scale(1.5f, 1.5f);
            g.drawString(font, text, -font.width(text) / 2, 0, Theme.withAlpha(0xFFFFFF, fade), true);
            g.pose().popMatrix();
        }
    }
}
