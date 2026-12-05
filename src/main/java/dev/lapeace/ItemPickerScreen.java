package dev.lapeace;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;

public class ItemPickerScreen extends CardScreen {
    private record Entry(ItemStack stack, String id, String name) {}

    private final Screen parent;
    private final BiConsumer<String, String> picked;
    private final List<Entry> all = new ArrayList<>();
    private final List<Entry> found = new ArrayList<>();
    private final List<Button> slots = new ArrayList<>();
    private String search = "";
    private int page;
    private int columns;

    public ItemPickerScreen(Screen parent, BiConsumer<String, String> picked) {
        super("Pick an item");
        this.parent = parent;
        this.picked = picked;
        for (Item item : BuiltInRegistries.ITEM) {
            if (item == Items.AIR) continue;
            ItemStack stack = new ItemStack(item);
            all.add(new Entry(stack, BuiltInRegistries.ITEM.getKey(item).toString(), stack.getHoverName().getString()));
        }
    }

    @Override
    protected void init() {
        layout();
        slots.clear();
        EditBox box = input(left + 8, top + 22, w - 16, "Search items...", search);
        box.setResponder(value -> {
            search = value;
            page = 0;
            filter();
        });
        columns = (w - 16) / 22;
        int rows = (h - 96) / 22;
        int startX = left + (w - columns * 22) / 2;
        for (int i = 0; i < columns * rows; i++) {
            int index = i;
            Button slot = Button.builder(net.minecraft.network.chat.Component.empty(), b -> choose(index))
                    .bounds(startX + (i % columns) * 22, top + 48 + (i / columns) * 22, 20, 20).build();
            slots.add(addRenderableWidget(slot));
        }
        card("< Previous", left + 8, top + h - 26, 90, () -> {
            page = Math.max(0, page - 1);
            filter();
        });
        card("Next >", left + 102, top + h - 26, 90, () -> {
            page++;
            filter();
        });
        card("Back", left + w - 78, top + h - 26, 70, this::onClose);
        setInitialFocus(box);
        filter();
    }

    private void filter() {
        found.clear();
        String q = search.trim().toLowerCase(Locale.ROOT);
        for (Entry e : all) {
            if (e.name().toLowerCase(Locale.ROOT).contains(q) || e.id().contains(q.replace(' ', '_'))) found.add(e);
        }
        if (slots.isEmpty()) return;
        page = Math.min(page, Math.max(0, (found.size() - 1) / slots.size()));
        for (int i = 0; i < slots.size(); i++) slots.get(i).visible = page * slots.size() + i < found.size();
    }

    private void choose(int slot) {
        int index = page * slots.size() + slot;
        if (index >= found.size()) return;
        picked.accept(found.get(index).id(), found.get(index).name());
        onClose();
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        Theme.rounded(g, left, top, w, h, 0xF20C0D12);
        fitted(g, "PICK AN ITEM", left + w / 2f, top + 8, w, 1f, WHITE);
        super.render(g, mouseX, mouseY, delta);
        paintCards(g);
        String hovered = found.isEmpty() ? "No items found" : found.size() + " items";
        for (int i = 0; i < slots.size(); i++) {
            Button b = slots.get(i);
            if (!b.visible) continue;
            Entry e = found.get(page * slots.size() + i);
            g.fill(b.getX(), b.getY(), b.getX() + 20, b.getY() + 20, b.isHovered() ? Theme.accent() : 0xFF1B1D26);
            g.renderItem(e.stack(), b.getX() + 2, b.getY() + 2);
            if (b.isHovered()) hovered = e.name();
        }
        fitted(g, hovered, left + w / 2f, top + h - 40, w - 16, 1f, GOLD);
    }
}
