package dev.rbazo.inscribed;

import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;

public class InscriptionTests implements FabricGameTest {
    @GameTest(template = EMPTY_STRUCTURE)
    public void library(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockServerPlayerInLevel();
        var table = test.absolutePos(new BlockPos(3, 2, 3));
        player.moveTo(table.getX(), table.getY(), table.getZ());
        level.setBlockAndUpdate(table, Blocks.ENCHANTING_TABLE.defaultBlockState());
        var provider = level.getBlockState(table).getMenuProvider(level, table);
        var menu = (InscriptionMenu) provider.createMenu(1, player.getInventory(), player);
        var registry = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        var efficiency = registry.getHolderOrThrow(Enchantments.EFFICIENCY);
        var fortune = registry.getHolderOrThrow(Enchantments.FORTUNE);
        var silk = registry.getHolderOrThrow(Enchantments.SILK_TOUCH);
        test.assertTrue(new InscriptionMenu.Offer(0, silk, 1).catalysts().equals(List.of(Items.HONEYCOMB)),
                "Silk Touch should require honeycomb");
        var tool = new ItemStack(Items.DIAMOND_PICKAXE);
        var book = new ItemStack(Items.ENCHANTED_BOOK);
        book.enchant(efficiency, 3);
        test.assertTrue(!menu.getSlot(0).mayPlace(book) && !menu.getSlot(0).mayPlace(new ItemStack(Items.BOOK)),
                "Books accepted as equipment");
        var inventory = player.getInventory();
        test.assertTrue(menu.slots.size() == 38 && menu.getSlot(0).mayPlace(tool) && menu.getSlot(1).mayPlace(book)
                && menu.getSlot(2).container == inventory, "Expected two inputs and 36 inventory slots");
        inventory.setItem(9, tool.copy());
        inventory.setItem(0, book.copy());
        menu.quickMoveStack(player, 2);
        menu.quickMoveStack(player, 29);
        test.assertTrue(menu.getSlot(0).hasItem() && menu.getSlot(1).hasItem(), "Shift-click routing failed");
        menu.getSlot(0).set(ItemStack.EMPTY);
        menu.getSlot(1).set(ItemStack.EMPTY);
        for (int rank = 1; rank <= 3; rank++) {
            test.assertTrue(new InscriptionMenu.Offer(0, fortune, rank).catalysts().equals(List.of(Items.AMETHYST_SHARD)),
                    "Fortune should require amethyst at every level");
        }
        registry.holders().filter(e -> e.key().location().getNamespace().equals("minecraft") && e.value().getMaxLevel() >= 5)
                .forEach(e -> {
                    test.assertTrue(new InscriptionMenu.Offer(0, e, 5).catalysts().equals(List.of(Items.ECHO_SHARD)),
                            "Missing level V echo shard for " + e.key());
                    test.assertTrue(new InscriptionMenu.Offer(0, e, 4).catalysts().isEmpty(), "Level IV should be free");
                });
        menu.getSlot(0).set(tool);
        menu.getSlot(1).set(book);
        inventory.setItem(9, new ItemStack(Items.LAPIS_LAZULI, 6));
        menu.broadcastChanges();
        test.assertTrue(menu.library().size() == 1 && menu.library().getFirst().level() == 3, "Expected one Efficiency row up to III");
        int third = menu.library().getLast().buttonId();
        var efficiencyRow = menu.library().getFirst();
        var first = new InscriptionMenu.Offer(efficiencyRow.index(), efficiency, 1);
        test.assertTrue(menu.power() == 1 && menu.capacityUsed(List.of(first)) == 3 && !menu.fits(List.of(first)),
                "A single level should require three capacity");
        test.assertTrue(!menu.applyBatch(player, List.of(third)),
                "Bare table allowed Efficiency III");
        var lower = EnchantingTableBlock.BOOKSHELF_OFFSETS.stream().filter(p -> p.getY() == 0).toList();
        level.setBlockAndUpdate(table.offset(lower.getFirst()), Blocks.BOOKSHELF.defaultBlockState());
        var upper = table.offset(2, 1, 0);
        level.setBlockAndUpdate(upper, Blocks.CHISELED_BOOKSHELF.defaultBlockState());
        menu.broadcastChanges();
        test.assertTrue(menu.power() == 4 && menu.fits(List.of(first)) && !menu.fits(List.of(efficiencyRow)),
                "Two shelves should support I but not III");
        for (int i = 1; i < 5; i++) {
            level.setBlockAndUpdate(table.offset(lower.get(i)), Blocks.BOOKSHELF.defaultBlockState());
        }
        menu.broadcastChanges();
        test.assertTrue(menu.power() == 12 && menu.capacityUsed(List.of(efficiencyRow)) == 9 && menu.fits(List.of(efficiencyRow)),
                "Efficiency III should use nine capacity");
        var twoBooks = book.copy();
        twoBooks.enchant(fortune, 2);
        menu.getSlot(1).set(twoBooks);
        inventory.setItem(10, new ItemStack(Items.AMETHYST_SHARD));
        menu.broadcastChanges();
        int fortuneII = menu.library().stream().filter(o -> o.enchantment().equals(fortune)).findFirst().orElseThrow().buttonId();
        test.assertTrue(!menu.applyBatch(player, List.of(third, fortuneII)) && !tool.isEnchanted()
                && inventory.getItem(9).getCount() == 6 && !inventory.getItem(10).isEmpty(), "Queue exceeded total capacity");
        menu.getSlot(1).set(book);
        inventory.setItem(10, ItemStack.EMPTY);
        var upgraded = tool.copy();
        upgraded.enchant(efficiency, 2);
        upgraded.enchant(fortune, 1);
        menu.getSlot(0).set(upgraded);
        test.assertTrue(menu.capacityUsed(List.of(efficiencyRow)) == 12 && menu.fits(List.of(efficiencyRow)),
                "Upgrade counted the old rank twice");
        upgraded.enchant(fortune, 2);
        test.assertTrue(!menu.applyBatch(player, List.of(third)), "Ignored existing levels");
        menu.getSlot(0).set(tool);
        level.setBlockAndUpdate(table.offset(lower.get(4)), Blocks.AIR.defaultBlockState());
        menu.broadcastChanges();
        test.assertTrue(menu.power() == 10 && menu.fits(List.of(efficiencyRow)), "Five shelves should support III");
        level.setBlockAndUpdate(table.offset(1, 1, 0), Blocks.STONE.defaultBlockState());
        test.assertTrue(!menu.applyBatch(player, List.of(third)) && menu.power() == 8 && !tool.isEnchanted()
                && inventory.getItem(9).getCount() == 6, "Blocked shelf did not invalidate a pending enchantment");
        level.setBlockAndUpdate(table.offset(1, 1, 0), Blocks.AIR.defaultBlockState());
        for (int i = 4; i < 10; i++) {
            level.setBlockAndUpdate(table.offset(lower.get(i)), Blocks.BOOKSHELF.defaultBlockState());
        }
        menu.broadcastChanges();
        test.assertTrue(menu.power() == 22, "Empty chiseled shelf did not add power");
        for (int i = 10; i < 14; i++) {
            level.setBlockAndUpdate(table.offset(lower.get(i)), Blocks.BOOKSHELF.defaultBlockState());
        }
        menu.broadcastChanges();
        var overCap = tool.copy();
        overCap.enchant(fortune, 30);
        menu.getSlot(0).set(overCap);
        test.assertTrue(menu.power() == 30 && menu.capacityUsed(List.of(efficiencyRow)) == 99
                && menu.applyBatch(player, List.of(third)), "Full power limited a manual upgrade");
        boolean withInexperienced = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("inexperienced");
        var unbreakingForXp = registry.getHolderOrThrow(Enchantments.UNBREAKING);
        player.getAbilities().instabuild = false;
        for (int tier = 1; tier <= 3; tier++) {
            var target = tool.copy();
            if (tier >= 2) target.enchant(fortune, 1);
            if (tier == 3) target.enchant(unbreakingForXp, 3);
            menu.getSlot(0).set(target);
            inventory.setItem(9, new ItemStack(Items.LAPIS_LAZULI, 3));
            int price = withInexperienced ? 0 : tier;
            test.assertTrue(menu.manualXp(List.of(efficiencyRow)) == price, "Wrong manual XP tier " + tier);
            if (price > 0) {
                player.experienceLevel = price - 1;
                test.assertTrue(!menu.applyBatch(player, List.of(third)) && player.experienceLevel == price - 1
                        && target.getEnchantments().getLevel(efficiency) == 0 && inventory.getItem(9).getCount() == 3,
                        "Insufficient XP should leave materials and equipment untouched");
            }
            player.experienceLevel = price;
            test.assertTrue(menu.applyBatch(player, List.of(third)) && player.experienceLevel == 0
                    && inventory.getItem(9).isEmpty(), "Wrong manual XP payment for tier " + tier);
        }
        player.getAbilities().instabuild = true;
        test.assertTrue(menu.manualXp(List.of(efficiencyRow)) == (withInexperienced ? 0 : 3),
                "Creative should display the same manual price as survival");
        menu.getSlot(0).set(tool);
        inventory.setItem(9, new ItemStack(Items.LAPIS_LAZULI, 6));
        level.setBlockAndUpdate(table.offset(lower.get(14)), Blocks.BOOKSHELF.defaultBlockState());
        menu.broadcastChanges();
        test.assertTrue(menu.power() == 30, "Power exceeded 30");
        player.getAbilities().instabuild = false;
        player.experienceLevel = 40;
        test.assertTrue(!menu.applyBatch(player, List.of(third + 1)), "Level above book allowed");
        inventory.setItem(9, new ItemStack(Items.LAPIS_LAZULI, 2));
        test.assertTrue(!menu.applyBatch(player, List.of(third)), "Insufficient fuel accepted");
        inventory.setItem(9, new ItemStack(Items.LAPIS_LAZULI, 6));
        tool.enchant(efficiency, 1);
        test.assertTrue(!menu.applyBatch(player, List.of(third - 2)), "Repeated level offered");
        player.getAbilities().instabuild = true;
        player.experienceLevel = 5;
        int xp = player.experienceLevel;
        test.assertTrue(menu.applyBatch(player, List.of(third)), "Failed to enchant");
        test.assertTrue(player.experienceLevel == xp, "Spent XP");
        test.assertTrue(tool.getEnchantments().getLevel(efficiency) == 3 && menu.getSlot(1).getItem() == book
                && inventory.getItem(9).getCount() == 6 && inventory.getItem(10).isEmpty(),
                "Wrong enchantment or cost");
        player.getAbilities().instabuild = false;
        player.experienceLevel = 40;
        test.assertTrue(!menu.applyBatch(player, List.of(third)), "Charged twice");

        menu.getSlot(0).set(new ItemStack(Items.DIAMOND_PICKAXE));
        inventory.setItem(10, new ItemStack(Items.EMERALD, 2));
        test.assertTrue(menu.applyBatch(player, List.of(third)) && inventory.getItem(10).getCount() == 2,
                "An unrelated catalyst was consumed or blocked enchanting");
        menu.getSlot(0).set(tool);
        inventory.setItem(9, new ItemStack(Items.LAPIS_LAZULI, 3));
        inventory.setItem(10, ItemStack.EMPTY);

        var shelf = (ChiseledBookShelfBlockEntity) level.getBlockEntity(upper);
        var libraryBook = new ItemStack(Items.ENCHANTED_BOOK);
        libraryBook.enchant(fortune, 3);
        shelf.setItem(5, libraryBook);
        menu.broadcastChanges();
        int choice = menu.library().stream().filter(o -> o.enchantment().equals(fortune)).findFirst().orElseThrow().buttonId();
        test.assertTrue(!menu.applyBatch(player, List.of(choice)), "Ignored catalyst tag");
        inventory.setItem(10, new ItemStack(Items.EMERALD));
        test.assertTrue(!menu.applyBatch(player, List.of(choice)), "Wrong catalyst accepted");
        inventory.setItem(10, new ItemStack(Items.AMETHYST_SHARD, 2));
        level.setBlockAndUpdate(table.offset(1, 1, 0), Blocks.STONE.defaultBlockState());
        test.assertTrue(!menu.applyBatch(player, List.of(choice)), "Blocked shelf offered a book");
        level.setBlockAndUpdate(table.offset(1, 1, 0), Blocks.AIR.defaultBlockState());
        shelf.removeItemNoUpdate(5);
        test.assertTrue(!menu.applyBatch(player, List.of(choice)), "Removed book still available");
        shelf.setItem(0, libraryBook);
        test.assertTrue(menu.applyBatch(player, List.of(choice)), "Custom catalyst failed");
        test.assertTrue(inventory.getItem(10).getCount() == 1 && inventory.getItem(9).isEmpty(),
                "Expected exactly one amethyst shard and three lapis to be spent");
        test.assertTrue(tool.getEnchantments().getLevel(fortune) == 3 && shelf.getItem(0).is(Items.ENCHANTED_BOOK),
                "Lost shelf book or failed to apply Fortune");
        var silkBook = new ItemStack(Items.ENCHANTED_BOOK);
        silkBook.enchant(silk, 1);
        menu.getSlot(1).set(silkBook);
        menu.broadcastChanges();
        test.assertTrue(menu.library().stream().noneMatch(o -> o.enchantment().equals(silk)), "Silk Touch offered alongside Fortune");

        // Exercise a mixed queue and prove that a bad entry never applies the valid prefix.
        var fresh = new ItemStack(Items.DIAMOND_PICKAXE);
        menu.getSlot(0).set(fresh);
        menu.getSlot(1).set(book);
        inventory.setItem(9, new ItemStack(Items.LAPIS_LAZULI, 5));
        shelf.setItem(1, silkBook);
        menu.broadcastChanges();
        int silkId = menu.library().stream().filter(o -> o.enchantment().equals(silk)).findFirst().orElseThrow().buttonId();
        var batch = List.of(third, choice);
        test.assertTrue(!menu.applyBatch(player, batch), "Overspent lapis");
        inventory.setItem(9, new ItemStack(Items.LAPIS_LAZULI, 10));
        test.assertTrue(!menu.applyBatch(player, List.of(third, third - 1)), "Duplicate selection accepted");
        test.assertTrue(!menu.applyBatch(player, List.of(third, choice, silkId)), "Conflicting batch accepted");
        test.assertTrue(!menu.applyBatch(player, List.of(third, -1)), "Invalid offer accepted");
        shelf.removeItemNoUpdate(0);
        test.assertTrue(!menu.applyBatch(player, batch), "Stale queue accepted");
        test.assertTrue(!fresh.isEnchanted() && inventory.getItem(9).getCount() == 10
                && inventory.getItem(10).getCount() == 1, "Failed batch spent materials or modified equipment");
        shelf.setItem(0, libraryBook);
        player.containerMenu = menu;
        new EnchantBatch(menu.containerId + 1, batch).handle(player);
        test.assertTrue(!fresh.isEnchanted(), "Wrong menu accepted the packet");
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
        try {
            EnchantBatch.CODEC.encode(buffer, new EnchantBatch(menu.containerId, batch));
            EnchantBatch.CODEC.decode(buffer).handle(player);
        } finally {
            buffer.release();
        }
        test.assertTrue(fresh.getEnchantments().getLevel(efficiency) == 3 && fresh.getEnchantments().getLevel(fortune) == 3
                && inventory.getItem(9).getCount() == 4 && inventory.getItem(10).isEmpty(), "Wrong batch result or total");
        player.containerMenu = player.inventoryMenu;

        var anvil = new AnvilMenu(2, player.getInventory());
        anvil.getSlot(0).set(book.copy());
        anvil.getSlot(1).set(book.copy());
        test.assertTrue(!anvil.getSlot(2).hasItem(), "Combined two books");
        anvil.getSlot(0).set(tool.copy());
        test.assertTrue(!anvil.getSlot(2).hasItem(), "Anvil consumed a book");
        anvil.getSlot(1).set(tool.copy());
        test.assertTrue(anvil.getSlot(2).getItem().getEnchantments().getLevel(efficiency) == 3,
                "Anvil upgraded equal enchantments");
        var unbreaking = registry.getHolderOrThrow(Enchantments.UNBREAKING);
        var durabilityBook = new ItemStack(Items.ENCHANTED_BOOK);
        durabilityBook.enchant(unbreaking, 3);
        var pick = new ItemStack(Items.IRON_PICKAXE);
        menu.getSlot(0).set(pick);
        menu.getSlot(1).set(durabilityBook);
        inventory.setItem(9, new ItemStack(Items.LAPIS_LAZULI, 6));
        menu.broadcastChanges();
        int index = menu.library().stream().filter(o -> o.enchantment().equals(unbreaking))
                .findFirst().orElseThrow().index();
        var looting = registry.getHolderOrThrow(Enchantments.LOOTING);
        var lootingOne = new InscriptionMenu.Offer(0, looting, 1);
        var lootingTwo = new InscriptionMenu.Offer(0, looting, 2);
        test.assertTrue(lootingOne.catalysts().equals(List.of(Items.COBBLESTONE))
                && lootingTwo.catalysts().equals(List.of(Items.EMERALD)), "Level override or fallback failed");
        var materials = List.of(Items.COBBLESTONE, Items.DEEPSLATE, Items.OBSIDIAN);
        for (int rank = 1; rank <= 3; rank++) {
            var offer = new InscriptionMenu.Offer(index, unbreaking, rank);
            var material = materials.get(rank - 1);
            test.assertTrue(offer.catalysts().equals(List.of(material)), "Wrong catalyst for level " + rank);
            test.assertTrue(menu.price(List.of(lootingOne, offer)).catalysts().size() == (rank == 1 ? 1 : 2),
                    "Incorrect catalyst grouping");
            inventory.setItem(10, new ItemStack(materials.get(rank % 3)));
            test.assertTrue(!menu.applyBatch(player, List.of(offer.buttonId())), "Accepted another level's catalyst");
            int lapis = inventory.getItem(9).getCount();
            var stack = new ItemStack(material, 2);
            inventory.setItem(10, stack);
            test.assertTrue(menu.applyBatch(player, List.of(offer.buttonId()))
                    && pick.getEnchantments().getLevel(unbreaking) == rank
                    && inventory.getItem(9).getCount() == lapis - rank
                    && inventory.getItem(10).getCount() == 1, "Wrong Unbreaking cost or result");
        }
        // One batch draws three different catalysts and split lapis from main inventory and hotbar.
        var mixedBook = durabilityBook.copy();
        mixedBook.enchant(efficiency, 5);
        mixedBook.enchant(fortune, 3);
        menu.getSlot(1).set(mixedBook);
        var mixedTool = new ItemStack(Items.DIAMOND_PICKAXE);
        menu.getSlot(0).set(mixedTool);
        inventory.setItem(9, new ItemStack(Items.LAPIS_LAZULI, 6));
        inventory.setItem(0, new ItemStack(Items.LAPIS_LAZULI, 7));
        inventory.setItem(10, new ItemStack(Items.AMETHYST_SHARD));
        inventory.setItem(1, new ItemStack(Items.OBSIDIAN));
        inventory.offhand.set(0, new ItemStack(Items.ECHO_SHARD));
        menu.broadcastChanges();
        var mixed = List.of(third + 2, choice, (index << 8) | 3);
        int beforeMixed = player.experienceLevel;
        test.assertTrue(!menu.applyBatch(player, mixed) && !mixedTool.isEnchanted()
                && inventory.getItem(9).getCount() == 6 && inventory.getItem(0).getCount() == 7
                && inventory.getItem(10).is(Items.AMETHYST_SHARD) && inventory.getItem(1).is(Items.OBSIDIAN)
                && player.experienceLevel == beforeMixed, "Used offhand or spent part of a failed batch");
        inventory.setItem(11, new ItemStack(Items.ECHO_SHARD));
        test.assertTrue(menu.applyBatch(player, mixed) && mixedTool.getEnchantments().size() == 3
                && inventory.getItem(9).isEmpty() && inventory.getItem(0).getCount() == 2
                && inventory.getItem(10).isEmpty() && inventory.getItem(11).isEmpty() && inventory.getItem(1).isEmpty()
                && inventory.offhand.getFirst().is(Items.ECHO_SHARD)
                && player.experienceLevel == beforeMixed - (withInexperienced ? 0 : 3), "Incorrect mixed batch payment");
        inventory.offhand.set(0, ItemStack.EMPTY);
        inventory.setItem(0, ItemStack.EMPTY);
        player.getAbilities().instabuild = true;
        menu.getSlot(0).set(new ItemStack(Items.DIAMOND_PICKAXE));
        test.assertTrue(menu.applyBatch(player, mixed), "Creative required materials");
        player.getAbilities().instabuild = false;

        inventory.setItem(9, new ItemStack(Items.LAPIS_LAZULI, 2));
        inventory.setItem(10, new ItemStack(Items.EMERALD));
        inventory.setItem(11, new ItemStack(Items.DIAMOND));
        var alternatives = MaterialCost.allocate(inventory, 2, List.of(
                List.of(Items.EMERALD, Items.DIAMOND), List.of(Items.EMERALD)));
        test.assertTrue(alternatives.covered() && alternatives.catalysts().size() == 2, "Overlapping tags blocked a valid batch");
        var repeated = MaterialCost.allocate(inventory, 2, List.of(List.of(Items.EMERALD), List.of(Items.EMERALD)));
        test.assertTrue(!repeated.covered() && repeated.catalysts().getFirst().needed() == 2, "Counted the same emerald twice");
        test.assertTrue(!MaterialCost.allocate(inventory, 2, List.of(List.of(Items.LAPIS_LAZULI))).covered(),
                "Used the same lapis for fuel and catalyst");

        var plain = new ItemStack(Items.DIAMOND_PICKAXE);
        menu.getSlot(0).set(plain);
        menu.getSlot(1).set(ItemStack.EMPTY);
        inventory.setItem(9, new ItemStack(Items.LAPIS_LAZULI));
        inventory.setItem(0, new ItemStack(Items.LAPIS_LAZULI, 63));
        inventory.setItem(10, new ItemStack(Items.EMERALD));
        shelf.clearContent();
        menu.broadcastChanges();
        player.getAbilities().instabuild = false;
        var vanilla = new net.minecraft.world.inventory.EnchantmentMenu(2, inventory,
                net.minecraft.world.inventory.ContainerLevelAccess.create(level, table));
        vanilla.getSlot(0).set(plain.copy());
        for (int tier = 0; tier < 3; tier++) {
            test.assertTrue(menu.randomCost(tier) == vanilla.costs[tier]
                    && menu.clue(tier) == registry.getHolder(vanilla.enchantClue[tier]).orElse(null)
                    && menu.clueLevel(tier) == vanilla.levelClue[tier], "Wrong vanilla offer " + tier);
        }
        int roll = menu.randomCost(2);
        int button = menu.randomButton(2);
        player.experienceLevel = 0;
        if (menu.randomXp(2) > 0) {
            test.assertTrue(!menu.canRoll(2) && !menu.clickMenuButton(player, button), "Vanilla XP requirement bypassed");
            player.experienceLevel = 40;
        }
        test.assertTrue(menu.library().isEmpty() && roll == 30 && menu.canRoll(2), "Bookless level 30 roll unavailable");
        test.assertTrue(!menu.clickMenuButton(player, -1), "Negative tier accepted");
        int spent = menu.randomLapis(2);
        int xpSpent = menu.randomXp(2);
        var expected = EnchantmentHelper.selectEnchantment(RandomSource.create(player.getEnchantmentSeed() + 2),
                plain, roll, registry.getTag(EnchantmentTags.IN_ENCHANTING_TABLE).orElseThrow().stream());
        int beforeRoll = player.experienceLevel;
        test.assertTrue(menu.clickMenuButton(player, button), "Server rejected the vanilla roll");
        for (var entry : expected) {
            test.assertTrue(menu.getSlot(0).getItem().getEnchantments().getLevel(entry.enchantment) == entry.level,
                    "Roll differs from vanilla at full power");
        }
        test.assertTrue(menu.getSlot(0).getItem().isEnchanted(), "Random roll did not enchant the item");
        test.assertTrue(menu.available(Items.LAPIS_LAZULI) == 64 - spent, "Unexpected lapis cost");
        test.assertTrue(player.experienceLevel == beforeRoll - xpSpent, "Unexpected XP charge: " + player.experienceLevel);
        test.assertTrue(!inventory.getItem(10).isEmpty(), "Random roll consumed a catalyst");
        test.assertTrue(!menu.clickMenuButton(player, button), "Random enchantment repeated on enchanted equipment");
        menu.getSlot(0).set(new ItemStack(Items.DIAMOND_PICKAXE));
        menu.broadcastChanges();
        button = menu.randomButton(2);
        for (int i = 2; i < 15; i++) level.setBlockAndUpdate(table.offset(lower.get(i)), Blocks.AIR.defaultBlockState());
        test.assertTrue(!menu.clickMenuButton(player, button) && menu.power() == 6, "Stale level 30 roll accepted");
        for (int tier = 0; tier < 2; tier++) {
            menu.getSlot(0).set(new ItemStack(Items.DIAMOND_PICKAXE));
            menu.broadcastChanges();
            int lapisBefore = menu.available(Items.LAPIS_LAZULI);
            int xpBefore = player.experienceLevel;
            var clue = menu.clue(tier);
            int clueLevel = menu.clueLevel(tier);
            test.assertTrue(clue != null && menu.clickMenuButton(player, menu.randomButton(tier))
                    && menu.getSlot(0).getItem().getEnchantments().getLevel(clue) == clueLevel
                    && menu.available(Items.LAPIS_LAZULI) == lapisBefore - menu.randomLapis(tier)
                    && player.experienceLevel == xpBefore - menu.randomXp(tier), "Wrong tier payment or clue " + tier);
        }
        int survivalPrice = menu.randomXp(2);
        int survivalLapis = menu.randomLapis(2);
        int remaining = menu.available(Items.LAPIS_LAZULI);
        player.getAbilities().instabuild = true;
        player.experienceLevel = 1;
        player.experienceProgress = 0.5F;
        player.totalExperience = 12;
        menu.getSlot(0).set(new ItemStack(Items.DIAMOND_PICKAXE));
        menu.broadcastChanges();
        test.assertTrue(menu.randomXp(2) == survivalPrice && menu.randomLapis(2) == survivalLapis && menu.clickMenuButton(player, menu.randomButton(2))
                && menu.available(Items.LAPIS_LAZULI) == remaining
                && player.experienceLevel == 1 && player.experienceProgress == 0.5F && player.totalExperience == 12,
                "Creative random enchanting should display the survival price and preserve XP");
        var configured = (InscriptionMenu) provider.createMenu(3, inventory, player);
        // The first data slot carries the server's rules. Exercise alternative
        // configurations without changing the installation's config file.
        configured.setData(0, Rule.MANUAL.bit);
        var existing = new ItemStack(Items.DIAMOND_PICKAXE);
        existing.enchant(efficiency, 1);
        configured.getSlot(0).set(existing);
        configured.getSlot(1).set(book.copy());
        configured.broadcastChanges();
        test.assertTrue(!configured.applyBatch(player, List.of(efficiencyRow.buttonId())),
                "Upgraded an existing enchantment with upgrades off");
        configured.getSlot(0).set(new ItemStack(Items.DIAMOND_PICKAXE));
        configured.broadcastChanges();
        test.assertTrue(!configured.clickMenuButton(player, configured.randomButton(2)),
                "Used disabled Random Inscription");
        test.assertTrue(configured.applyBatch(player, List.of(first.buttonId())) && configured.getSlot(1).hasItem(),
                "Disabling upgrades blocked new enchantments or consumed a book");
        configured.setData(0, Rule.RANDOM.bit | Rule.BOOKS.bit);
        configured.getSlot(0).set(new ItemStack(Items.DIAMOND_PICKAXE));
        configured.broadcastChanges();
        test.assertTrue(!configured.applyBatch(player, List.of(first.buttonId())) && configured.library().isEmpty(),
                "Used disabled Manual Inscription");
        var plainBook = new ItemStack(Items.BOOK);
        test.assertTrue(configured.getSlot(0).mayPlace(plainBook), "Plain book rejected with setting enabled");
        configured.getSlot(0).set(plainBook);
        configured.broadcastChanges();
        test.assertTrue(configured.clickMenuButton(player, configured.randomButton(2))
                && configured.getSlot(0).getItem().is(Items.ENCHANTED_BOOK)
                && configured.getSlot(1).hasItem(), "Plain book failed to enchant or source book was consumed");
        configured.setData(0, 0);
        test.assertTrue(!configured.getSlot(0).mayPlace(plainBook)
                && !configured.getSlot(0).mayPlace(new ItemStack(Items.DIAMOND_PICKAXE))
                && !configured.getSlot(1).mayPlace(book), "Disabled table accepted inputs");
        test.succeed();
    }
}
