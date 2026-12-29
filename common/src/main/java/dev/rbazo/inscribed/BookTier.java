package dev.rbazo.inscribed;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.storage.loot.LootContext;

public enum BookTier {
    COMMON("tier_1", 2), UNCOMMON("tier_2", 4), RARE("tier_3", 5);

    private final TagKey<LootTable> tag;
    private final int cap;

    BookTier(String name, int cap) {
        this.tag = TagKey.create(Registries.LOOT_TABLE, Inscribed.id(name));
        this.cap = cap;
    }

    public static BookTier forTable(Holder<LootTable> table) {
        var key = table.unwrapKey().orElse(null);
        if (key == null) return null;
        var id = key.location();
        if (id.getNamespace().equals("minecraft") && (id.getPath().startsWith("chests/village/")
                || id.getPath().equals("chests/igloo_chest"))) return null;

        // Multiple packs can add the same table. Prefer the highest tier.
        if (table.is(RARE.tag)) return RARE;
        if (table.is(UNCOMMON.tag)) return UNCOMMON;
        return table.is(COMMON.tag) ? COMMON : null;
    }

    public static int bonusPercent(ResourceLocation id) {
        if (!id.getNamespace().equals("minecraft")) return 0;
        return switch (id.getPath()) {
            case "chests/shipwreck_map", "chests/shipwreck_supply", "chests/shipwreck_treasure",
                    "chests/ruined_portal", "chests/underwater_ruin_small" -> 10;
            case "chests/nether_bridge" -> 15;
            case "chests/buried_treasure", "chests/end_city_treasure" -> 25;
            default -> 0;
        };
    }

    public boolean roll(ItemStack book, LootContext context) {
        var registry = context.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        var choices = registry.holders()
                .filter(e -> this == RARE || !e.is(EnchantmentTags.TREASURE))
                .filter(e -> this != COMMON || e.value().getMaxLevel() > 1)
                .filter(e -> e.value().getMinLevel() <= cap)
                .toList();
        if (choices.isEmpty()) return false;
        var random = context.getRandom();
        var choice = choices.get(random.nextInt(choices.size()));
        var enchantment = choice.value();
        int level = random.nextIntBetweenInclusive(enchantment.getMinLevel(), Math.min(cap, enchantment.getMaxLevel()));
        EnchantmentHelper.setEnchantments(book, ItemEnchantments.EMPTY);
        book.enchant(choice, level);
        return true;
    }
}
