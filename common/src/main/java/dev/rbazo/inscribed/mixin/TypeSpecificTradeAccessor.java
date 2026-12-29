package dev.rbazo.inscribed.mixin;

import java.util.Map;
import net.minecraft.world.entity.npc.VillagerTrades.ItemListing;
import net.minecraft.world.entity.npc.VillagerType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.world.entity.npc.VillagerTrades$TypeSpecificTrade")
public interface TypeSpecificTradeAccessor {
    @Accessor("trades")
    Map<VillagerType, ItemListing> inscribed$trades();
}
