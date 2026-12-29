<p align="center">
  <img src="common/src/main/resources/assets/inscribed/icon.png" width="96" alt="Inscribed mod icon">
</p>

# Inscribed

**Build a library of enchanted books and choose what goes on your gear.** Find an Efficiency III book, put it in a nearby chiseled bookshelf, and you can give every new pickaxe Efficiency I, II, or III. The book stays on the shelf.

**Minecraft Java Edition 1.21.1** · **Fabric or NeoForge** · **Java 21**

## Two ways to enchant

Open a regular enchanting table and choose a tab.

| | Manual Inscription | Random Inscription |
| --- | --- | --- |
| How it works | Pick compatible enchantments and their exact levels | Choose one of three vanilla offers with possible bonus enchantments |
| What you can enchant | New or already enchanted gear | Unenchanted gear, plus plain books if enabled |
| Books you need | A matching enchanted book in the table or a nearby chiseled bookshelf | None |
| What shelves do | Increase the number of enchantment levels your gear can hold | Improve the available offers |
| Lapis cost | One per selected level by default | 4, 8, or 16 per offer by default |

> [!IMPORTANT]
> **Use the enchanting table to apply enchanted books.** Anvils can still rename books, but they can’t combine them or apply them to gear. Combining two tools with the same enchantment keeps the higher level. Two Efficiency III pickaxes still give you Efficiency III.

## Installation

1. Choose the Inscribed JAR for Minecraft **1.21.1** and your loader.
2. Install **Fabric Loader 0.16.14 or newer** with **Fabric API** for 1.21.1, or **NeoForge 21.1.172 or newer** for 1.21.1.
3. Put the matching JAR in your Minecraft instance’s `mods` folder and launch the game.

For multiplayer, install Inscribed on the server and on each player’s client. **Inexperienced** is optional.

## Your first manual inscription

Try putting Efficiency III on a fresh pickaxe. With default settings in Survival, you’ll need an Efficiency III book, five bookshelves, three lapis lazuli, and one XP level.

1. **Set up the table.** Place the shelves two blocks away, leaving a clear gap. Shelves can sit at the same height as the table or one block higher.
2. **Add your gear.** Open **Manual Inscription** and place the pickaxe in the left slot. Put the enchanted book in the right slot, or leave it in one of the five shelves if it’s a chiseled bookshelf.
3. **Choose a level.** Click the book marked **III** beneath Efficiency. It rises and shimmers. You can select other compatible enchantments in the same way.
4. **Check the cost and click Enchant.** The table takes lapis directly from your inventory or hotbar. Your enchanted book is ready to use again.

With [Enchantment Descriptions](https://modrinth.com/mod/enchantment-descriptions) installed on the client, numbered books in Manual Inscription also show the enchantment description. Hold Shift if required by your settings. In Enchantment Descriptions 21.1.11, leave `only_in_enchanting_table` off because that option recognizes only the vanilla screen.

Hover over a book to see its cost or why it’s unavailable. Gold marks a level already on your gear. Click a selected book again to deselect it, or use **Clear** to start over. Hover over the cost bar or **Enchant** to see the combined price. Missing materials and XP appear in red.

<details>
<summary>Choosing levels above V in modded worlds</summary>

Enchantments with six to ten levels use two pages of numbered books. Those with eleven or more use one adjustable book. Click the arrows or scroll over the book to change the level by one. Shift-click an arrow to move by ten, or right-click the book to jump to the highest level your library and capacity allow. Click the book to select or deselect it. Adjusting a selected book updates the cost immediately.

</details>

## Bookshelves and table power

Regular and chiseled bookshelves both provide **2 table power** each, even when empty. Chiseled bookshelves also share enchanted books from all six slots. If you have several copies of an enchantment, the highest level you own determines which levels you can choose.

Each non-curse enchantment level on the finished item uses **3 capacity**, including levels already on your gear. Hover over **Table Power** to see how many more shelves you need.

| Valid shelves | Table power | Manual capacity | Non-curse levels that fit |
| ---: | ---: | ---: | ---: |
| 0 | 1 | 1 | 0 |
| 2 | 4 | 4 | 1 |
| 5 | 10 | 10 | 3 |
| 10 | 20 | 20 | 6 |
| 14 | 28 | 28 | 9 |
| 15 or more | 30 | Unlimited | Unlimited |

At **30/30 Table Power**, a ring of runes appears above the table and Manual Inscription gains **unlimited capacity**. You still need the right books and materials, and enchantments must be compatible. Fortune and Silk Touch still can’t share a pickaxe.

## What does enchanting cost?

### Manual Inscription

You pay lapis for the full level you select. By default each level costs one lapis, including treasure enchantments. With progressive costs enabled, levels I through V cost 1, 3, 6, 10 and 15 lapis. Treasure enchantments count as one level higher for pricing only, so Mending I costs 3 and Swift Sneak III costs 10. Both pricing modes use the base cost as a multiplier. XP is charged once for the whole selection, based on the finished item’s capacity usage. The same prices apply at maximum power.

| Capacity used | Survival XP levels spent |
| ---: | ---: |
| 0–9 | 1 |
| 10–19 | 2 |
| 20+ | 3 |

For example, upgrading Efficiency II to III and adding Fortune II uses **15 capacity** on the finished pickaxe. You’ll need eight shelves, five lapis, and two XP levels. The Efficiency upgrade costs three lapis even though it adds only one level.

### Random Inscription

Hover over an offer for a clue and its costs. **Clicking an offer enchants immediately.** Switching tabs clears manual selections and keeps the same random offers.

The top, middle, and bottom offers cost **4, 8, and 16 lapis** by default. Set any offer’s price to 0 to remove its lapis requirement. The green number is the level you need to choose an offer. The top, middle, and bottom offers spend one, two, and three XP levels respectively. If you take the bottom offer at level 30, you’ll have 27 levels left.

## Configuration

Both loaders generate `config/inscribed-server.properties` at startup. Restart after editing the file. On NeoForge, you can also use **Mods → Inscribed → Config** and reopen the table after saving. In multiplayer the server controls these settings.

| Setting | Default | Effect |
| --- | --- | --- |
| `enableManualInscription` | `true` | Choose enchantments from your reusable books. |
| `allowEnchantmentUpgrades` | `true` | Raise existing levels through Manual Inscription. Disabling this still allows adding new compatible enchantments. |
| `enableProgressiveLapisCosts` | `false` | Use progressive prices and count treasure enchantments one level higher for lapis only. |
| `baseLapisCost` | `1` | Multiply each manual price by this amount (1–32767). |
| `enableRandomInscription` | `true` | Choose among vanilla enchanting offers. |
| `allowEnchantingBooks` | `false` | Enchant a plain book in the left slot through Random Inscription. Requires Random Inscription to be enabled. |
| `randomTopLapisCost` | `4` | Lapis for the top random offer (0–32767). |
| `randomMiddleLapisCost` | `8` | Lapis for the middle random offer (0–32767). |
| `randomBottomLapisCost` | `16` | Lapis for the bottom random offer (0–32767). |
| `modifyLibrarianTrades` | `true` | Replace librarian enchanted book sales when generating new offers. Existing offers stay unchanged. |
| `modifyStructureLoot` | `true` | Roll enchanted books by structure tier and add bonus books to selected chests. Disable to keep vanilla book rewards. |

The NeoForge screen groups settings under Manual, Random and World. Existing configurations keep their saved progressive setting. The table shows only enabled tabs. Turning off both methods disables enchanting at the table. Manual inscription always preserves enchanted books, including those on shelves. Anvil restrictions are fixed.

## Common questions

**Where do I get enchanted books?**  
Look for enchanted books in structure loot. By default, librarians no longer sell enchanted books and Random Inscription cannot enchant plain books.

**Which books can I find?**

When a structure rolls an enchanted book, Inscribed chooses one eligible enchantment at random, then rolls a level up to the lower of its natural maximum and the tier cap.

| Tier | Eligible enchantments | Cap | Structures with existing enchanted book drops in 1.21.1 |
| --- | --- | --- | --- |
| I | Non-treasure enchantments with multiple levels | II | Dungeons, mineshafts, large ocean ruins |
| II | All non-treasure enchantments | IV | Desert pyramids, jungle temples, pillager outposts, bastions, stronghold corridors and crossings, regular vaults |
| III | All enchantments, including treasure and curses | V | Stronghold libraries, ancient cities, woodland mansions, ominous vaults |

This keeps existing book drop chances and replaces specific book rewards, including Soul Speed, Swift Sneak and Wind Burst. It leaves plain books, gear, fishing and already generated loot alone. The following chests also get one independent chance to contain an extra enchanted book after their normal loot rolls.

| Chests | Tier | Chance per chest |
| --- | --- | --- |
| Shipwrecks (map, supply and treasure), ruined portals, small ocean ruins | I | 10% |
| Nether fortresses | II | 15% |
| Buried treasure | II | 25% |
| End Cities | III | 25% |

Village chests, igloo chests and archaeology loot are unchanged.

**How do I assign modded chests to a tier?**

Add the loot table IDs to a data pack under `data/inscribed/tags/loot_table/`. Use `tier_1.json`, `tier_2.json` or `tier_3.json`. For example, put this in `tier_3.json` and run `/reload` after enabling the pack.

```json
{
  "replace": false,
  "values": [
    { "id": "examplemod:chests/ancient_tomb", "required": false },
    { "id": "examplemod:chests/dragon_fortress", "required": false }
  ]
}
```

Replace the example IDs with the actual loot table IDs. Optional entries let the pack load even when a mod is absent. Tagged modded chests reroll existing enchanted books without adding extra drops. Untagged tables keep their original rewards. For nested loot tables, tag only the table that generates the books.

If a table appears in multiple tiers, the highest tier wins. To remove or downgrade an assignment, copy the relevant [default tier file](common/src/main/resources/data/inscribed/tags/loot_table), set `"replace": true` and keep only the IDs you want in that tier. This replaces lower-priority packs' entries for the entire tier. Removing a vanilla table from all tiers also disables its bonus roll. Vanilla villages and igloos stay excluded even if tagged.

**How do librarian trades change?**

| Rank | New offer at base price | Chance |
| --- | --- | --- |
| Novice | Buy a chiseled bookshelf for 8 emeralds | 2 in 3 |
| Apprentice | The book sale is removed. Both the regular book purchase and lantern sale are guaranteed. | 100% |
| Journeyman | Sell any enchanted book for 4 emeralds | 2 in 3 |
| Expert | Buy an enchanting table for 24 emeralds | 1 in 2 |

Selling a book consumes it. Keep your best copy on the shelf. With the experimental trade rebalance enabled, the Master book sale is also removed. Set `modifyLibrarianTrades=false` to restore vanilla trade generation.

**Why isn’t the table finding my materials?**  
Keep lapis and catalysts in your main inventory or hotbar. The table can combine stacks and checks the main inventory first. It ignores your offhand, armor slots, and anything held on the cursor.

**Do I need catalysts?**  
Only if a data pack adds them. Manual Inscription consumes one catalyst for each enchantment that requires one. Random Inscription never uses catalysts.

**Can I play without XP?**  
With **Inexperienced** installed on the server or in your singleplayer game, Manual Inscription costs no XP. Random Inscription follows Inexperienced’s `xpFreeEnchanting` setting for XP. Inscribed sets the lapis price for each offer even when enchanting is XP-free.

**What happens in Creative mode?**  
Both tabs show Survival prices, but you can enchant without spending XP or materials.

## Optional catalyst data pack

The [sample data pack](examples/unbreaking-catalysts) adds the following requirements for manual enchanting.

| Enchantment | Catalyst |
| --- | --- |
| Bane of Arthropods V, Density V, Efficiency V, Impaling V, Power V, Sharpness V, Smite V | Echo shard |
| Fortune I–III | Amethyst shard |
| Silk Touch | Honeycomb |
| Unbreaking I | Cobblestone |
| Unbreaking II | Deepslate |
| Unbreaking III | Obsidian |

Copy the sample folder or its ZIP into your world’s `datapacks` folder and run `/reload`. If you already have the previous sample installed, replace it.

<details>
<summary>Customize catalysts for your own data pack</summary>

Add item tags under `data/inscribed/tags/item/catalysts/` to require an item for an entire enchantment or a specific level.

| Scope | Example tag file relative to the data pack root |
| --- | --- |
| All Unbreaking levels | `data/inscribed/tags/item/catalysts/minecraft/unbreaking.json` |
| Unbreaking III only | `data/inscribed/tags/item/catalysts/minecraft/unbreaking/3.json` |

For modded enchantments, replace `minecraft/unbreaking` with the enchantment’s namespace and path. A nonempty level tag takes priority over the general tag. If neither supplies any items, the level requires no catalyst.

For example, put this in `unbreaking/3.json` to accept either obsidian or crying obsidian for Unbreaking III.

```json
{
  "replace": true,
  "values": ["minecraft:obsidian", "minecraft:crying_obsidian"]
}
```

Each selected enchantment with a catalyst requirement consumes **one item**. Items listed in the same tag are alternatives. You can use several different catalysts in a single batch. The table reserves lapis for fuel first and matches the remaining items to the selected enchantments without counting any item twice.

</details>

<details>
<summary>Building from source</summary>

With JDK 21, run `./gradlew build` on macOS or Linux, or `.\gradlew.bat build` on Windows. Both loader jars are written to `build/mods/`. The sample pack is written to `build/datapacks/inscribed-unbreaking-1.21.1.zip`. Run the `:fabric:runGameTest` Gradle task to check enchanting behavior.

</details>
