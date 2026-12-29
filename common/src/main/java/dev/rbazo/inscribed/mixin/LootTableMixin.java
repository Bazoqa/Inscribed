package dev.rbazo.inscribed.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.rbazo.inscribed.BookTier;
import dev.rbazo.inscribed.Rule;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(LootTable.class)
abstract class LootTableMixin {
    @WrapMethod(method = "getRandomItemsRaw(Lnet/minecraft/world/level/storage/loot/LootContext;Ljava/util/function/Consumer;)V")
    private void inscribed$tierBooks(LootContext context, Consumer<ItemStack> output, Operation<Void> original) {
        if (!Rule.STRUCTURE_LOOT.enabled(Rule.settings())) {
            original.call(context, output);
            return;
        }
        var tables = context.getLevel().getServer().reloadableRegistries().get().registryOrThrow(Registries.LOOT_TABLE);
        var table = tables.wrapAsHolder((LootTable) (Object) this);
        var tier = BookTier.forTable(table);
        if (tier == null) {
            original.call(context, output);
            return;
        }
        Consumer<ItemStack> tiered = stack -> {
            if (stack.is(Items.ENCHANTED_BOOK)) tier.roll(stack, context);
            output.accept(stack);
        };
        original.call(context, tiered);

        // Roll after the normal pools so the bonus never competes with existing entries.
        int chance = BookTier.bonusPercent(table.unwrapKey().orElseThrow().location());
        if (chance > 0 && context.getRandom().nextInt(100) < chance) {
            var book = new ItemStack(Items.ENCHANTED_BOOK);
            if (tier.roll(book, context)) output.accept(book);
        }
    }
}
