package dev.lapeace;

import net.minecraft.client.gui.GuiGraphics;

public final class Theme {
    public static final int[] ACCENTS = {0xFF4C8DFF, 0xFF8B5CF6, 0xFFFF5CA8, 0xFF2EE6A6, 0xFFFFC845, 0xFFFF5A5A, 0xFF38D9FF};
    public static final String[] ACCENT_NAMES = {"Blue", "Purple", "Pink", "Mint", "Gold", "Red", "Cyan"};
    public static final int[] OPACITY = {0x60, 0x99, 0xCC, 0xF2};
    public static final String[] OPACITY_NAMES = {"Glass", "Light", "Medium", "Solid"};

    public static int accent() {
        return LapeaceClient.config.accent | 0xFF000000;
    }

    public static String name(int color) {
        for (int i = 0; i < ACCENTS.length; i++) if (ACCENTS[i] == color) return ACCENT_NAMES[i];
        return "Custom";
    }

    public static int next(int color) {
        for (int i = 0; i < ACCENTS.length; i++) if (ACCENTS[i] == color) return ACCENTS[(i + 1) % ACCENTS.length];
        return ACCENTS[0];
    }

    public static int withAlpha(int color, int alpha) {
        return (Math.max(0, Math.min(255, alpha)) << 24) | (color & 0xFFFFFF);
    }

    public static int panel(int rgb) {
        return withAlpha(rgb, OPACITY[Math.floorMod(LapeaceClient.config.opacity, OPACITY.length)]);
    }

    /** Rectangle with softly cut corners. */
    public static void rounded(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 3, y, x + w - 3, y + 1, color);
        g.fill(x + 1, y + 1, x + w - 1, y + 3, color);
        g.fill(x, y + 3, x + w, y + h - 3, color);
        g.fill(x + 1, y + h - 3, x + w - 1, y + h - 1, color);
        g.fill(x + 3, y + h - 1, x + w - 3, y + h, color);
    }

    public static void card(GuiGraphics g, int x, int y, int w, int h) {
        rounded(g, x, y, w, h, panel(0x1B1D26));
        g.fillGradient(x + 3, y + h / 2, x + w - 3, y + h - 1, 0x00000000, withAlpha(accent(), 0x38));
        g.fill(x + 6, y, x + w - 6, y + 1, withAlpha(accent(), 0x90));
    }
}
