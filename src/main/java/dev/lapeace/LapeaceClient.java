package dev.lapeace;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class LapeaceClient implements ClientModInitializer {
    public static Config config;

    @Override
    public void onInitializeClient() {
        config = Config.load();

        KeyMapping.Category category = KeyMapping.Category.register(id("main"));
        KeyMapping dashboardKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.lapeace.menu", InputConstants.Type.KEYSYM, InputConstants.KEY_RSHIFT, category));
        KeyMapping removeKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.lapeace.remove", InputConstants.Type.KEYSYM, InputConstants.KEY_B, category));

        // Only server messages are read, never player chat.
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) Tracker.onMessage(message.getString());
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            Bets.tick();
            Tracker.tick(client);
            while (removeKey.consumeClick()) {
                Bets.Bet bet = Bets.removeOldest();
                if (bet != null && client.player != null) {
                    client.player.displayClientMessage(Component.literal(
                            "Removed bet: " + bet.name + " $" + Payments.format(bet.amount)), true);
                }
            }
            while (dashboardKey.consumeClick()) {
                client.setScreen(new DashboardScreen());
            }
        });

        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id("hud"), Hud::draw);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("lapeace", path);
    }
}
