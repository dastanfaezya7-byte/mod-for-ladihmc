package dev.lapeace;

import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

public final class Graph {
    private static final int GREEN = 0xFF3DDC84;
    private static final int RED = 0xFFFF6B6B;

    /** Green above the starting line, red below it. */
    public static void draw(GuiGraphics g, List<Long> history, long start, int x, int y, int w, int h, float progress) {
        List<Long> points = new ArrayList<>(history);
        if (points.isEmpty()) points.add(start);
        if (points.size() == 1) points.add(points.get(0));
        long min = start;
        long max = start;
        for (long v : points) {
            min = Math.min(min, v);
            max = Math.max(max, v);
        }
        if (max == min) {
            max++;
            min--;
        }
        double range = (double) max - min;
        int base = y + (int) ((max - start) / range * (h - 2));
        g.fill(x, base, x + w, base + 1, 0x60FFFFFF);
        int previous = -1;
        for (int i = 0; i < (int) (w * progress); i++) {
            double at = i / (double) Math.max(1, w - 1) * (points.size() - 1);
            int low = (int) at;
            int high = Math.min(points.size() - 1, low + 1);
            double value = points.get(low) + (points.get(high) - points.get(low)) * (at - low);
            int py = y + (int) ((max - value) / range * (h - 2));
            int color = value >= start ? GREEN : RED;
            g.fill(x + i, Math.min(py, base), x + i + 1, Math.max(py, base), Theme.withAlpha(color, 0x38));
            if (previous < 0) previous = py;
            g.fill(x + i, Math.min(py, previous), x + i + 1, Math.max(py, previous) + 2, color);
            previous = py;
        }
    }
}
