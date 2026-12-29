package dev.rbazo.inscribed.mixin;

import dev.rbazo.inscribed.BookSale;
import dev.rbazo.inscribed.Rule;
import java.util.ArrayList;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades.ItemListing;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Villager.class)
abstract class VillagerMixin {
    @ModifyArg(method = "updateTrades", index = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/npc/Villager;addOffersFromItemListings(Lnet/minecraft/world/item/trading/MerchantOffers;[Lnet/minecraft/world/entity/npc/VillagerTrades$ItemListing;I)V"))
    private ItemListing[] inscribed$librarianTrades(ItemListing[] listings) {
        if (!Rule.LIBRARIANS.enabled(Rule.settings())) return listings;
        var data = ((Villager) (Object) this).getVillagerData();
        if (data.getProfession() != VillagerProfession.LIBRARIAN) return listings;

        // Edit a local pool before vanilla draws its two offers. Leave the shared trade map intact.
        var pool = new ArrayList<ItemListing>(listings.length);
        for (var listing : listings) {
            var trade = listing instanceof TypeSpecificTradeAccessor byType
                    ? byType.inscribed$trades().get(data.getType()) : listing;
            if (!(trade instanceof BookSale)) {
                pool.add(listing);
                continue;
            }
            switch (data.getLevel()) {
                case 1 -> pool.add((seller, random) -> new MerchantOffer(new ItemCost(Items.EMERALD, 8),
                        new ItemStack(Items.CHISELED_BOOKSHELF), 12, 1, 0.2F));
                case 2, 4, 5 -> { } // Add the expert table below for both trade sets.
                case 3 -> pool.add((seller, random) -> new MerchantOffer(new ItemCost(Items.ENCHANTED_BOOK),
                        new ItemStack(Items.EMERALD, 4), 12, 10, 0.2F));
            }
        }
        // The experimental expert pool lacks the book slot that normally becomes a table.
        if (data.getLevel() == 4) {
            pool.add((seller, random) -> new MerchantOffer(new ItemCost(Items.EMERALD, 24),
                    new ItemStack(Items.ENCHANTING_TABLE), 12, 15, 0.2F));
        }
        return pool.toArray(ItemListing[]::new);
    }
}
