package dev.rbazo.inscribed;

import java.lang.reflect.Method;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

// Client only. Resolve the optional mod once without adding a loader or server dependency.
final class EnchantmentDescriptions {
    private record Hooks(Object mod, Method canDisplay, Method keyHeld, Method hint, Method insert) {}
    private static Hooks hooks = findHooks();

    private static Hooks findHooks() {
        try {
            var type = Class.forName("net.darkhax.enchdesc.common.impl.EnchdescMod");
            return new Hooks(type.getMethod("getInstance").invoke(null),
                    type.getMethod("canDisplayDescription", ItemStack.class),
                    type.getMethod("isKeybindConditionMet"), type.getMethod("getKeybindText"),
                    type.getMethod("insertDescriptions", Holder.class, int.class, Consumer.class));
        } catch (ClassNotFoundException absent) {
            return null;
        } catch (ReflectiveOperationException | LinkageError e) {
            Inscribed.LOGGER.warn("Cannot connect to Enchantment Descriptions", e);
            return null;
        }
    }

    static boolean available() {
        return hooks != null;
    }

    static void append(MutableComponent tip, InscriptionMenu.Offer offer) {
        var api = hooks;
        if (api == null) return;
        try {
            // Manual level buttons represent enchanted books, including when the book is on a shelf.
            var book = new ItemStack(Items.ENCHANTED_BOOK);
            book.enchant(offer.enchantment(), offer.level());
            if (!(boolean) api.canDisplay.invoke(api.mod, book)) return;
            Consumer<Component> line = text -> tip.append("\n").append(text);
            if ((boolean) api.keyHeld.invoke(api.mod)) {
                api.insert.invoke(api.mod, offer.enchantment(), offer.level(), line);
            } else {
                line.accept((Component) api.hint.invoke(api.mod));
            }
        } catch (ReflectiveOperationException | LinkageError e) {
            Inscribed.LOGGER.warn("Disabling Enchantment Descriptions integration", e);
            hooks = null;
        }
    }

    private EnchantmentDescriptions() {}
}
