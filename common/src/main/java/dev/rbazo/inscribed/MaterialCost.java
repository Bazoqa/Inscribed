package dev.rbazo.inscribed;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToIntFunction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

// A snapshot shared by the preview and the server's final payment check.
record MaterialCost(int lapis, int availableLapis, List<Ingredient> catalysts) {
    record Ingredient(Item item, int needed, int available) {}

    static int count(Inventory inventory, Item item) {
        int count = 0;
        for (var stack : inventory.items) {
            if (stack.is(item)) count += stack.getCount();
        }
        return count;
    }

    static MaterialCost resolve(Inventory inventory, Iterable<InscriptionMenu.Offer> batch,
                                ToIntFunction<InscriptionMenu.Offer> lapisPrice) {
        int lapis = 0;
        var requirements = new ArrayList<List<Item>>();
        for (var offer : batch) {
            lapis = (int) Math.min(Integer.MAX_VALUE, (long) lapis + lapisPrice.applyAsInt(offer));
            var options = offer.catalysts();
            if (!options.isEmpty()) requirements.add(options);
        }
        return allocate(inventory, lapis, requirements);
    }

    static MaterialCost allocate(Inventory inventory, int lapis, List<List<Item>> requirements) {
        var stock = new HashMap<Item, Integer>();
        for (var stack : inventory.items) {
            if (!stack.isEmpty()) stock.merge(stack.getItem(), stack.getCount(), Integer::sum);
        }
        int available = stock.getOrDefault(Items.LAPIS_LAZULI, 0);
        stock.put(Items.LAPIS_LAZULI, Math.max(0, available - lapis));

        var assigned = new Item[requirements.size()];
        Map<Item, List<Integer>> owners = new HashMap<>();
        for (int i = 0; i < requirements.size(); i++) {
            if (!assign(i, requirements, stock, owners, assigned, new HashSet<>())) {
                // Show the first accepted item for a missing unit. Never debit a partial plan.
                assigned[i] = requirements.get(i).getFirst();
            }
        }
        var totals = new LinkedHashMap<Item, Integer>();
        for (Item item : assigned) totals.merge(item, 1, Integer::sum);
        var costs = new ArrayList<Ingredient>();
        totals.forEach((item, amount) -> costs.add(new Ingredient(item, amount, stock.getOrDefault(item, 0))));
        return new MaterialCost(lapis, available, List.copyOf(costs));
    }

    // Move earlier flexible choices to alternatives when a later tag needs their item.
    private static boolean assign(int index, List<List<Item>> requirements, Map<Item, Integer> stock,
                                  Map<Item, List<Integer>> owners, Item[] assigned, Set<Item> visited) {
        for (Item item : requirements.get(index)) {
            int amount = stock.getOrDefault(item, 0);
            if (amount == 0 || !visited.add(item)) continue;
            var users = owners.computeIfAbsent(item, ignored -> new ArrayList<>());
            if (users.size() < amount) {
                users.add(index);
                assigned[index] = item;
                return true;
            }
            for (int i = 0; i < users.size(); i++) {
                if (assign(users.get(i), requirements, stock, owners, assigned, visited)) {
                    users.set(i, index);
                    assigned[index] = item;
                    return true;
                }
            }
        }
        return false;
    }

    boolean covered() {
        return availableLapis >= lapis && catalysts.stream().allMatch(c -> c.available >= c.needed);
    }

    void consume(Inventory inventory) {
        consume(inventory, Items.LAPIS_LAZULI, lapis);
        for (var c : catalysts) consume(inventory, c.item, c.needed);
    }

    static void consume(Inventory inventory, Item item, int amount) {
        // Prefer the main inventory over the hotbar. Never access armor or offhand slots.
        for (int i = 0; i < inventory.items.size() && amount > 0; i++) {
            int slot = (i + Inventory.getSelectionSize()) % inventory.items.size();
            if (inventory.items.get(slot).is(item)) {
                amount -= inventory.removeItem(slot, amount).getCount();
            }
        }
    }
}
