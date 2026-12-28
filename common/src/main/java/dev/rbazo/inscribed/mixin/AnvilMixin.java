package dev.rbazo.inscribed.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.Holder;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilMenu.class)
abstract class AnvilMixin {
    @Shadow @Final private DataSlot cost;

    @Inject(method = "createResult", at = @At("HEAD"), cancellable = true)
    private void inscribed$keepBooks(CallbackInfo ci) {
        AnvilMenu menu = (AnvilMenu) (Object) this;
        var left = menu.getSlot(0).getItem();
        var right = menu.getSlot(1).getItem();
        if (!right.isEmpty() && (left.is(Items.ENCHANTED_BOOK) || right.is(Items.ENCHANTED_BOOK))) {
            menu.getSlot(2).set(net.minecraft.world.item.ItemStack.EMPTY);
            cost.set(0);
            ci.cancel();
        }
    }

    // Two identical equipment enchantments must not manufacture the next rank.
    @WrapOperation(method = "createResult",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/ItemEnchantments$Mutable;getLevel(Lnet/minecraft/core/Holder;)I"))
    private int inscribed$noPromotion(ItemEnchantments.Mutable current, Holder<Enchantment> enchantment,
                                       Operation<Integer> original) {
        int previous = original.call(current, enchantment);
        var right = ((AnvilMenu) (Object) this).getSlot(1).getItem();
        return previous == right.getEnchantments().getLevel(enchantment) ? 0 : previous;
    }
}
