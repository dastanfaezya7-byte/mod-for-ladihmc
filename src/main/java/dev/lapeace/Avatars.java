package dev.lapeace;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.component.ResolvableProfile;

import java.util.HashMap;
import java.util.Map;

/** Draws a player's face or standing front view from their skin. */
public final class Avatars {
    private static final Map<String, ResolvableProfile> PROFILES = new HashMap<>();

    private static Identifier skin(String name) {
        ResolvableProfile profile = PROFILES.computeIfAbsent(name, n -> ResolvableProfile.createUnresolved(n));
        return Minecraft.getInstance().playerSkinRenderCache().getOrDefault(profile).playerSkin().body().texturePath();
    }

    public static void face(GuiGraphics g, String name, int x, int y, int size) {
        Identifier texture = skin(name);
        part(g, texture, x, y, size, size, 8, 8, 8, 8);
        part(g, texture, x, y, size, size, 40, 8, 8, 8);
    }

    /** 16 wide and 32 tall before scaling. */
    public static void standing(GuiGraphics g, String name, float x, float y, float scale) {
        Identifier texture = skin(name);
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        part(g, texture, 4, 0, 8, 8, 8, 8, 8, 8);
        part(g, texture, 4, 0, 8, 8, 40, 8, 8, 8);
        part(g, texture, 4, 8, 8, 12, 20, 20, 8, 12);
        part(g, texture, 0, 8, 4, 12, 44, 20, 4, 12);
        part(g, texture, 12, 8, 4, 12, 36, 52, 4, 12);
        part(g, texture, 4, 20, 4, 12, 4, 20, 4, 12);
        part(g, texture, 8, 20, 4, 12, 20, 52, 4, 12);
        g.pose().popMatrix();
    }

    private static void part(GuiGraphics g, Identifier texture, int x, int y, int w, int h,
                             int u, int v, int sourceW, int sourceH) {
        g.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, w, h, sourceW, sourceH, 64, 64);
    }
}
