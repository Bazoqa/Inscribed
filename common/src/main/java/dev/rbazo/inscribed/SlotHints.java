package dev.rbazo.inscribed;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.CyclingSlotBackground;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;

final class SlotHints {
    private static final List<ResourceLocation> EQUIPMENT = List.of(
            ResourceLocation.withDefaultNamespace("item/empty_slot_sword"),
            ResourceLocation.withDefaultNamespace("item/empty_slot_pickaxe"),
            ResourceLocation.withDefaultNamespace("item/empty_armor_slot_helmet"));
    private final CyclingSlotBackground equipment = new CyclingSlotBackground(0);

    SlotHints() {
        tick();
    }

    void tick() {
        equipment.tick(EQUIPMENT);
    }

    void render(InscriptionMenu menu, GuiGraphics graphics, int left, int top, float partial) {
        equipment.render(menu, graphics, partial, left, top);
        bookOutline(graphics, menu.getSlot(1), left, top);
    }

    private static void bookOutline(GuiGraphics graphics, Slot slot, int left, int top) {
        if (slot.hasItem()) return;
        int x = left + slot.x;
        int y = top + slot.y;
        var client = Minecraft.getInstance();
        var sprite = client.getItemRenderer().getModel(Items.ENCHANTED_BOOK.getDefaultInstance(), client.level, null, 0).getParticleIcon();
        SpriteContents pixels = sprite.contents();
        for (int u = 0; u < 16; u++) {
            for (int v = 0; v < 16; v++) {
                if (!clear(pixels, u, v) && (clear(pixels, u - 1, v) || clear(pixels, u + 1, v)
                        || clear(pixels, u, v - 1) || clear(pixels, u, v + 1))) {
                    graphics.fill(x + u, y + v, x + u + 1, y + v + 1, 0xFF555555);
                }
            }
        }
    }

    private static boolean clear(SpriteContents sprite, int x, int y) {
        return x < 0 || y < 0 || x >= 16 || y >= 16
                || sprite.isTransparent(0, x * sprite.width() / 16, y * sprite.height() / 16);
    }
}
