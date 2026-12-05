package dev.lapeace;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public class LapeaceClient implements ClientModInitializer {
    public static Config config;

    @Override
    public void onInitializeClient() {
        config = Config.load();

        KeyMapping.Category category = KeyMapping.Category.register(id("main"));
        KeyMapping menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.lapeace.menu", InputConstants.Type.KEYSYM, InputConstants.KEY_RSHIFT, category));

        KeyMapping betsKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.lapeace.bets", InputConstants.Type.KEYSYM, InputConstants.KEY_B, category));

        KeyMapping dashboardKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.lapeace.dashboard", InputConstants.Type.KEYSYM, InputConstants.KEY_J, category));

        // Only server messages are read, never player chat.
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) Bets.onMessage(message.getString());
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            Bets.tick();
            AuctionTimer.tick();
            while (dashboardKey.consumeClick()) {
                client.setScreen(new DashboardScreen());
            }
            while (betsKey.consumeClick()) {
                client.setScreen(new BetsScreen());
            }
            while (menuKey.consumeClick()) {
                client.setScreen(new ModMenuScreen());
            }
        });

        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id("hud"), Hud::draw);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("lapeace", path);
    }
}
