package dev.lapeace;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public final class Hud {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    public static void draw(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        if (player == null) return;
        Bets.draw(graphics);
        Effects.draw(graphics);
        Config c = LapeaceClient.config;

        List<String> lines = new ArrayList<>();
        if (c.title) lines.add("Lapeace Client");
        if (c.fps) lines.add("FPS: " + client.getFps());
        if (c.ping && client.getConnection() != null) {
            PlayerInfo info = client.getConnection().getPlayerInfo(player.getUUID());
            if (info != null) lines.add("Ping: " + info.getLatency() + " ms");
        }
        if (c.coords) {
            lines.add("XYZ: " + (int) Math.floor(player.getX()) + " "
                    + (int) Math.floor(player.getY()) + " " + (int) Math.floor(player.getZ()));
        }
        if (c.direction) lines.add("Facing: " + player.getDirection().getName());
        if (c.clock) lines.add("Time: " + LocalTime.now().format(TIME));

        if (c.hudProfit) {
            long profit = c.stats.profit();
            lines.add((profit >= 0 ? "Up: +$" : "Down: -$") + Payments.format(Math.abs(profit)));
        }
        if (c.hudBalance && c.stats.balanceSet) {
            lines.add("Balance: " + (c.stats.balance < 0 ? "-$" : "$") + Payments.format(Math.abs(c.stats.balance)));
        }
        if (c.hudTimer && c.auction.running()) {
            lines.add("Auction: " + c.auction.item + " " + c.auction.timeLeft(System.currentTimeMillis()));
            String leader = c.auction.leader();
            if (leader != null) lines.add("Highest: " + leader + " $" + Payments.format(c.auction.bids.get(leader)));
        }

        int y = 4;
        for (String line : lines) {
            int width = client.font.width(line);
            int x = c.rightSide ? graphics.guiWidth() - width - 6 : 6;
            graphics.fill(x - 2, y - 2, x + width + 2, y + 9, 0x90000000);
            graphics.drawString(client.font, line, x, y, Theme.accent(), true);
            y += 12;
        }

        if (!c.armor) return;
        for (EquipmentSlot slot : ARMOR) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.isEmpty()) continue;
            int x = c.rightSide ? graphics.guiWidth() - 50 : 4;
            graphics.renderItem(stack, x, y);
            if (stack.isDamageableItem()) {
                int left = stack.getMaxDamage() - stack.getDamageValue();
                graphics.drawString(client.font, String.valueOf(left), x + 19, y + 4, 0xFFFFFFFF, true);
            }
            y += 18;
        }
    }
}
