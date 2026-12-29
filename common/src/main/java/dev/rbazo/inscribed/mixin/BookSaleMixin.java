package dev.rbazo.inscribed.mixin;

import dev.rbazo.inscribed.BookSale;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(targets = "net.minecraft.world.entity.npc.VillagerTrades$EnchantBookForEmeralds")
abstract class BookSaleMixin implements BookSale {}
