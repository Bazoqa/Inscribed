# Inscribed

***Build your library.***

With Inscribed, the enchanted books you find while exploring become part of your library. Store them in chiseled bookshelves near your enchanting table and reuse them whenever you enchant.

With **Manual Inscription**, you can choose any enchantment in your library, up to the highest level you've collected. If you prefer the vanilla enchanting experience, you can still use **Random Inscription**.

Inscribed is highly configurable. You can tweak lapis costs, turn off either enchanting method, or keep vanilla librarian trades and structure loot. You can also use data packs to add **optional catalysts**, like requiring an amethyst shard for Fortune.

<details>
<summary><strong>Using the Enchanting Table</strong></summary>

### Manual Inscription

Place an enchanted book directly in the table or draw from nearby chiseled bookshelves. All six slots count. Your highest-level book unlocks every level below it.

Select several compatible enchantments at once, upgrade existing ones, and preview the total cost. Hover over a numbered book to see its price or why it's unavailable.

### Table Power & Capacity

Regular and chiseled bookshelves each provide **2 Table Power**. Each non-curse enchantment level on the finished item uses **3 capacity**, including levels already on your gear.

| Bookshelves | Table Power | Manual Inscription capacity |
| ---: | ---: | ---: |
| 2 | 4/30 | 4 |
| 5 | 10/30 | 10 |
| 10 | 20/30 | 20 |
| 14 | 28/30 | 28 |
| 15 | 30/30 | Unlimited |

At 15 shelves, a ring of runes appears above the table. You now have **unlimited capacity**, but compatibility rules still apply. Fortune and Silk Touch still can't share a pickaxe.

### Manual Inscription Costs

| Selected level | I | II | III | IV | V |
| --- | ---: | ---: | ---: | ---: | ---: |
| Default | 1 | 2 | 3 | 4 | 5 |
| Progressive | 1 | 3 | 6 | 10 | 15 |
| Progressive, treasure | 3 | 6 | 10 | 15 | 21 |

By default, each level costs one lapis. Upgrades cost the full price of the new level. With **Progressive Lapis Costs** enabled, treasure enchantments cost one level higher. Mending I costs 3 lapis and still applies at level I.

The table takes materials from your inventory and charges 1–3 XP levels for the whole selection, based on the finished item's capacity usage.

### Random Inscription

Place unenchanted gear in the table and choose from three vanilla offers. By default, the top, middle, and bottom offers cost **4, 8, and 16 lapis** and spend **1, 2, and 3 XP levels** respectively. You can set each lapis price independently. No books or catalysts required.

### Books & Anvils

Use an anvil to rename enchanted books and the enchanting table to apply them. Anvils can't combine enchanted books. Combining two Efficiency III pickaxes still gives you Efficiency III.

</details>

<details>
<summary><strong>Explore for Enchanted Books</strong></summary>

Looking for Silk Touch? Start with Tier II. For Mending, Efficiency V, or Wind Burst III, head to a Tier III structure.

| Tier | Possible enchantments | Maximum level | Where to look |
| --- | --- | --- | --- |
| I | Non-treasure enchantments with multiple levels | II | Dungeons, mineshafts, shipwrecks, ocean ruins, ruined portals |
| II | All non-treasure enchantments, including single-level ones | IV | Desert pyramids, jungle temples, pillager outposts, buried treasure, Nether fortresses, bastions, stronghold corridors and crossings, regular vaults |
| III | All enchantments, including treasure enchantments and curses | V | Stronghold libraries, ancient cities, woodland mansions, End Cities, ominous vaults |

Each book gets one enchantment within its natural level range, up to the tier cap. The chance of finding a book stays the same. Even books that used to guarantee Swift Sneak now draw from their tier.

### Extra Book Drops

These chests also have a chance to contain one extra enchanted book alongside their usual loot.

| Chest | Tier | Chance per chest |
| --- | --- | ---: |
| Shipwreck map, supply, and treasure chests | I | 10% |
| Ruined portals and small ocean ruins | I | 10% |
| Nether fortresses | II | 15% |
| Buried treasure | II | 25% |
| End Cities | III | 25% |

</details>

<details>
<summary><strong>Librarian Trades</strong></summary>

By default, librarians help you build your library and buy spare enchanted books. They no longer sell enchanted books. Existing offers stay unchanged.

| Rank | New offers at base prices |
| --- | --- |
| Novice | Buy a chiseled bookshelf for 8 emeralds. |
| Apprentice | Librarians always buy regular books and sell lanterns. |
| Journeyman | Sell any enchanted book for 4 emeralds. |
| Expert | Buy an enchanting table for 24 emeralds. |

**Keep your best copy.** Selling a book hands it over to the librarian.

</details>

<details>
<summary><strong>Configuration</strong></summary>

Use the NeoForge configuration screen or edit `config/inscribed-server.properties` and restart. In multiplayer, the server controls these settings.

| Section | Setting | Default |
| --- | --- | --- |
| Manual | Manual Inscription | Enabled |
| Manual | Upgrade Existing Enchantments | Enabled |
| Manual | Progressive Lapis Costs | Disabled |
| Manual | Base Lapis Cost | 1 |
| Random | Random Inscription | Enabled |
| Random | Enchant Plain Books | Disabled |
| Random | Top Offer Lapis Cost | 4 |
| Random | Middle Offer Lapis Cost | 8 |
| Random | Bottom Offer Lapis Cost | 16 |
| World | Modify Librarian Trades | Enabled |
| World | Modify Structure Loot | Enabled |

You can change librarian trades and structure loot independently. Turning off an inscription method hides its tab.

</details>

<details>
<summary><strong>Data Pack Support</strong></summary>

### Modded Structures

Modded chests keep their original loot by default. Assign a loot table to `inscribed:tier_1`, `inscribed:tier_2`, or `inscribed:tier_3` to change its existing enchanted books. The highest assigned tier wins.

To add a tomb to Tier III, save this as `data/inscribed/tags/loot_table/tier_3.json` and replace the example ID with the tomb's loot table ID.

```json
{
  "replace": false,
  "values": [
    { "id": "examplemod:chests/ancient_tomb", "required": false }
  ]
}
```

### Custom Catalysts

Catalysts are optional. You can require an extra item for an enchantment or a specific level.

| Enchantment | Example catalyst |
| --- | --- |
| Unbreaking I | Cobblestone |
| Unbreaking II | Deepslate |
| Unbreaking III | Obsidian |
| Fortune | Amethyst Shard |
| Silk Touch | Honeycomb |
| Efficiency V | Echo Shard |

To charge one obsidian for **Unbreaking III** only, add `data/inscribed/tags/item/catalysts/minecraft/unbreaking/3.json` to your pack.

```json
{
  "replace": true,
  "values": ["minecraft:obsidian"]
}
```

Enable the pack and run `/reload`.

</details>

<details>
<summary><strong>Compatibility</strong></summary>

Inscribed works on its own and supports enchantments from other mods.

### Enchantment Descriptions

Install [Enchantment Descriptions](https://modrinth.com/mod/enchantment-descriptions) on your client to see what each enchantment does when you hover over a numbered book. Hold **Shift** if required. In version 21.1.11, leave `only_in_enchanting_table` disabled so descriptions appear in Manual Inscription.

### Inexperienced

With [Inexperienced](https://modrinth.com/mod/inexperienced-bazoqa), Manual Inscription costs no XP. Random Inscription follows Inexperienced's XP setting. Inscribed sets the lapis price for each offer even when enchanting is XP-free.

</details>