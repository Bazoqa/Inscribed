package dev.rbazo.inscribed;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;

public final class InscriptionMenu extends AbstractContainerMenu {
    public static final int MAX_POWER = 30;
    public static final int CAPACITY_PER_LEVEL = 3;
    public static MenuType<InscriptionMenu> TYPE;
    private final SimpleContainer inputs = new SimpleContainer(2);
    private final ContainerLevelAccess access;
    private final List<Holder.Reference<Enchantment>> registry;
    private final int[] levels;
    private final DataSlot baseLapis = DataSlot.standalone();
    private final DataSlot rules = DataSlot.standalone();
    private final DataSlot power = DataSlot.standalone();
    private final Inventory inventory;
    private final int[] lapis = Rule.randomCosts().stream().mapToInt(Integer::intValue).toArray();
    private int vanillaFuel = 3;
    private final DataSlot freeXp = DataSlot.standalone();
    private final DataSlot inexperienced = DataSlot.standalone();
    private final int[] costs = new int[3], clues = {-1, -1, -1}, clueLevels = new int[3];
    private final DataSlot offerVersion = DataSlot.standalone();
    private final DataSlot runeSeed = DataSlot.standalone();
    private EnchantmentMenu vanilla;
    private int lastShelfCount = -1;
    private int revision;

    @Override public void setData(int index, int value) {
        super.setData(index, value);
        revision++;
    }

    public int revision() {
        return revision;
    }

    public InscriptionMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public InscriptionMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(TYPE, id);
        this.access = access;
        this.inventory = inventory;
        addDataSlot(rules).set(Rule.settings());
        addDataSlot(baseLapis).set(Rule.base());
        addDataSlot(power);
        addDataSlot(freeXp);
        addDataSlot(inexperienced);
        if (inventory.player instanceof ServerPlayer) readOptionalCosts();
        for (int i = 0; i < 3; i++) {
            addDataSlot(DataSlot.shared(lapis, i));
        }
        addDataSlot(offerVersion);
        addDataSlot(runeSeed);
        for (int i = 0; i < 3; i++) {
            addDataSlot(DataSlot.shared(costs, i));
            addDataSlot(DataSlot.shared(clues, i));
            addDataSlot(DataSlot.shared(clueLevels, i));
        }
        // A stable index lets the server identify a choice even if another player moves a book.
        registry = inventory.player.registryAccess().registryOrThrow(Registries.ENCHANTMENT).holders()
                .sorted(Comparator.comparing(h -> h.key().location().toString())).toList();
        levels = new int[registry.size()];
        for (int i = 0; i < levels.length; i++) addDataSlot(DataSlot.shared(levels, i));

        for (int i = 0; i < inputs.getContainerSize(); i++) {
            int index = i;
            addSlot(new Slot(inputs, i, 13 + 20 * i, 67) {
                @Override public boolean mayPlace(ItemStack stack) {
                    return index == 0 ? acceptsEquipment(stack) : enabled(Rule.MANUAL) && stack.is(Items.ENCHANTED_BOOK);
                }
                @Override public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + row * 9 + col, 64 + col * 18, 146 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 64 + col * 18, 204));
        refresh();
    }

    public boolean enabled(Rule rule) {
        return rule.enabled(rules.get());
    }

    private boolean acceptsEquipment(ItemStack item) {
        if (item.is(Items.BOOK)) return enabled(Rule.RANDOM) && enabled(Rule.BOOKS);
        if (!enabled(Rule.MANUAL) && (!enabled(Rule.RANDOM) || !item.isEnchantable())) return false;
        return equipment(item) && registry.stream().anyMatch(e -> e.value().canEnchant(item));
    }

    private static boolean equipment(ItemStack item) {
        return !item.isEmpty() && !item.is(Items.BOOK) && !item.is(Items.ENCHANTED_BOOK)
                && item.has(DataComponents.ENCHANTMENTS) && !item.has(DataComponents.STORED_ENCHANTMENTS);
    }

    private static void readBook(ItemStack book, Map<Holder<Enchantment>, Integer> known) {
        if (!book.is(Items.ENCHANTED_BOOK)) return;
        for (var entry : book.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).entrySet()) {
            known.merge(entry.getKey(), entry.getIntValue(), Math::max);
        }
    }

    private void scan(Level world, BlockPos table) {
        Map<Holder<Enchantment>, Integer> known = new HashMap<>();
        readBook(inputs.getItem(1), known);
        int shelves = 0;
        for (BlockPos offset : EnchantingTableBlock.BOOKSHELF_OFFSETS) {
            if (!EnchantingTableBlock.isValidBookShelf(world, table, offset)) continue;
            shelves++;
            BlockPos pos = table.offset(offset);
            if (world.getBlockEntity(pos) instanceof ChiseledBookShelfBlockEntity shelf) {
                for (int slot = 0; slot < shelf.getContainerSize(); slot++) readBook(shelf.getItem(slot), known);
            }
        }
        if (enabled(Rule.RANDOM)) refreshOffers(shelves);
        // Vanilla's third offer guarantees two levels per shelf. Omit random bonuses.
        power.set(Math.clamp(shelves * 2, 1, MAX_POWER));
        for (int i = 0; i < levels.length; i++) {
            var enchantment = registry.get(i);
            levels[i] = Math.min(known.getOrDefault(enchantment, 0), enchantment.value().getMaxLevel());
        }
    }

    public int power() {
        return power.get();
    }

    public int capacityUsed(Iterable<Offer> batch) {
        var existing = inputs.getItem(0).getEnchantments();
        int used = 0;
        for (var entry : existing.entrySet()) {
            if (!entry.getKey().is(EnchantmentTags.CURSE)) used += entry.getIntValue();
        }
        for (Offer offer : batch) {
            if (!offer.enchantment().is(EnchantmentTags.CURSE)) {
                used += Math.max(0, offer.level() - existing.getLevel(offer.enchantment()));
            }
        }
        return used * CAPACITY_PER_LEVEL;
    }

    public boolean fits(Iterable<Offer> batch) {
        return power() == MAX_POWER || capacityUsed(batch) <= power();
    }

    // The temporary vanilla menu still needs the fuel expected by Inexperienced.
    private void readOptionalCosts() {
        try {
            var mod = Class.forName("dev.rbazo.inexperienced.Inexperienced");
            inexperienced.set(1);
            var settings = mod.getMethod("settings").invoke(null);
            var type = settings.getClass();
            var cost = type.getMethod("lapisCost", int.class);
            if ((boolean) type.getMethod("xpFreeEnchanting").invoke(settings)) {
                for (int tier = 1; tier <= 3; tier++) {
                    vanillaFuel = Math.max(vanillaFuel, (int) cost.invoke(settings, tier));
                }
                freeXp.set(1);
            }
        } catch (ClassNotFoundException absent) {
            // Standalone installation.
        } catch (ReflectiveOperationException e) {
            Inscribed.LOGGER.warn("Could not read Inexperienced enchanting costs", e);
        }
    }

    // Reuse the vanilla menu that generated the preview, including loader hooks.
    private void refreshOffers(int shelves) {
        ItemStack item = inputs.getItem(0);
        int seed = inventory.player.getEnchantmentSeed();
        if (vanilla != null && shelves == lastShelfCount && vanilla.getEnchantmentSeed() == seed
                && ItemStack.matches(item, vanilla.getSlot(0).getItem())) return;
        lastShelfCount = shelves;
        vanilla = new EnchantmentMenu(containerId, inventory, access);
        vanilla.getSlot(1).set(new ItemStack(Items.LAPIS_LAZULI, vanillaFuel));
        vanilla.getSlot(0).set(item.copy());
        runeSeed.set((short) seed);
        for (int i = 0; i < 3; i++) {
            costs[i] = vanilla.costs[i];
            clues[i] = vanilla.enchantClue[i];
            clueLevels[i] = vanilla.levelClue[i];
        }
        // Pack a stale-offer guard and tier into the signed button packet byte.
        offerVersion.set((offerVersion.get() + 1) % 42);
    }

    public int randomButton(int tier) { return offerVersion.get() * 3 + tier; }
    public int runeSeed() { return runeSeed.get(); }
    public int randomCost(int tier) { return costs[tier]; }
    public int randomLapis(int tier) {
        return lapis[tier];
    }
    public int randomXp(int tier) { return freeXp.get() != 0 ? 0 : tier + 1; }
    public int clueLevel(int tier) { return clueLevels[tier]; }

    public Holder.Reference<Enchantment> clue(int tier) {
        if (clues[tier] < 0) return null;
        return inventory.player.registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                .getHolder(clues[tier]).orElse(null);
    }

    public boolean hasLevels(int required) {
        return inventory.player.getAbilities().instabuild || inventory.player.experienceLevel >= required;
    }

    public boolean canRoll(int tier) {
        var item = inputs.getItem(0);
        return enabled(Rule.RANDOM) && tier >= 0 && tier < 3 && costs[tier] > 0 && clues[tier] >= 0
                && item.getCount() == 1 && item.isEnchantable() && (equipment(item) || item.is(Items.BOOK) && enabled(Rule.BOOKS))
                && (inventory.player.hasInfiniteMaterials() || available(Items.LAPIS_LAZULI) >= randomLapis(tier))
                && (randomXp(tier) == 0 || hasLevels(Math.max(costs[tier], tier + 1)));
    }

    @Override public boolean clickMenuButton(Player player, int button) {
        if (!(player instanceof ServerPlayer) || player != inventory.player || player.isSpectator()
                || button < 0 || !stillValid(player)) return false;
        refresh();
        int tier = button % 3;
        if (button != randomButton(tier) || !canRoll(tier)) return false;
        // Vanilla spends its temporary stack. Only debit real inventory on success.
        int fuel = randomLapis(tier);
        if (!roll(vanilla, player, tier)) return false;
        var result = vanilla.getSlot(0).getItem();
        if (inputs.getItem(0).is(Items.BOOK) ? !result.is(Items.ENCHANTED_BOOK) : !result.isEnchanted()) return false;
        inputs.setItem(0, result.copy());
        vanilla = null;
        if (!player.hasInfiniteMaterials()) MaterialCost.consume(inventory, Items.LAPIS_LAZULI, fuel);
        refresh();
        return true;
    }

    private static boolean roll(EnchantmentMenu vanilla, Player player, int tier) {
        if (!player.getAbilities().instabuild) return vanilla.clickMenuButton(player, tier);
        // Vanilla can still subtract levels in Creative. Keep its seed change and preserve XP.
        int level = player.experienceLevel;
        float progress = player.experienceProgress;
        int total = player.totalExperience;
        try {
            return vanilla.clickMenuButton(player, tier);
        } finally {
            player.experienceLevel = level;
            player.experienceProgress = progress;
            player.totalExperience = total;
        }
    }

    private void refresh() {
        access.execute(this::scan);
    }

    @Override public void broadcastChanges() {
        refresh();
        super.broadcastChanges();
    }

    public record Offer(int index, Holder.Reference<Enchantment> enchantment, int level) {
        public int buttonId() {
            return index * 256 + level;
        }

        public List<Item> catalysts() {
            var id = enchantment.key().location();
            String path = "catalysts/" + id.getNamespace() + "/" + id.getPath();
            var specific = TagKey.create(Registries.ITEM, Inscribed.id(path + "/" + level));
            return BuiltInRegistries.ITEM.getTag(specific)
                    .filter(items -> items.size() > 0)
                    .or(() -> BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, Inscribed.id(path))))
                    .map(items -> items.stream().map(Holder::value).toList())
                    .orElse(List.of());
        }
    }

    private boolean compatible(ItemStack item, Holder<Enchantment> enchantment) {
        if (!enabled(Rule.MANUAL) || !equipment(item) || !enchantment.value().canEnchant(item)) return false;
        if (!enabled(Rule.UPGRADES) && item.getEnchantments().getLevel(enchantment) > 0) return false;
        for (var existing : item.getEnchantments().keySet()) {
            if (!existing.equals(enchantment) && !Enchantment.areCompatible(existing, enchantment)) return false;
        }
        return true;
    }

    // One row per relevant book, including completed enchantments for the gold level indicator.
    public List<Offer> library() {
        List<Offer> choices = new ArrayList<>();
        ItemStack item = inputs.getItem(0);
        for (int i = 0; i < levels.length; i++) {
            var enchantment = registry.get(i);
            if (levels[i] == 0 || !compatible(item, enchantment)) continue;
            choices.add(new Offer(i, enchantment, levels[i]));
        }
        return choices;
    }

    public boolean hasBooks() {
        for (int level : levels) if (level > 0) return true;
        return false;
    }

    int manualLapis(Offer offer) {
        return baseLapis.get() * offer.level();
    }

    MaterialCost price(Iterable<Offer> batch) {
        int lapis = 0;
        var requirements = new ArrayList<List<Item>>();
        for (var offer : batch) {
            lapis = (int) Math.min(Integer.MAX_VALUE, (long) lapis + manualLapis(offer));
            var options = offer.catalysts();
            if (!options.isEmpty()) requirements.add(options);
        }
        return MaterialCost.allocate(inventory, lapis, requirements);
    }

    int available(Item item) {
        int count = 0;
        for (var stack : inventory.items) {
            if (stack.is(item)) count += stack.getCount();
        }
        return count;
    }

    public int manualXp(Iterable<Offer> batch) {
        if (inexperienced.get() != 0 || !batch.iterator().hasNext()) return 0;
        int capacity = capacityUsed(batch);
        return capacity >= 20 ? 3 : capacity >= 10 ? 2 : 1;
    }

    boolean canPay(MaterialCost cost, int xp) {
        return cost.lapis() > 0 && hasLevels(xp) && (inventory.player.hasInfiniteMaterials() || cost.covered());
    }

    boolean applyBatch(Player player, List<Integer> buttons) {
        if (!(player instanceof ServerPlayer server) || player != inventory.player || !stillValid(player) || player.isSpectator()) return false;
        ItemStack item = inputs.getItem(0);
        if (!enabled(Rule.MANUAL) || buttons.isEmpty() || buttons.size() > 64 || item.getCount() != 1) return false;
        refresh();
        List<Offer> batch = new ArrayList<>();
        for (int button : buttons) {
            int index = button >>> 8;
            int level = button & 255;
            if (index >= registry.size() || level == 0 || level > levels[index]) return false;
            var enchantment = registry.get(index);
            if (!compatible(item, enchantment) || level <= item.getEnchantments().getLevel(enchantment)) return false;
            for (Offer other : batch) {
                if (other.index() == index || !Enchantment.areCompatible(other.enchantment(), enchantment)) return false;
            }
            batch.add(new Offer(index, enchantment, level));
        }
        if (!fits(batch)) return false;
        MaterialCost cost = price(batch);
        int xp = manualXp(batch);
        if (!canPay(cost, xp)) return false;
        if (!player.hasInfiniteMaterials()) cost.consume(inventory);
        for (Offer offer : batch) item.enchant(offer.enchantment(), offer.level());
        if (xp > 0 && !player.getAbilities().instabuild) player.giveExperienceLevels(-xp);
        player.awardStat(Stats.ENCHANT_ITEM);
        CriteriaTriggers.ENCHANTED_ITEM.trigger(server, item, cost.lapis());
        access.execute((world, pos) -> world.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE,
                SoundSource.BLOCKS, 1.0F, 1.0F));
        return true;
    }

    @Override public boolean stillValid(Player player) {
        return stillValid(access, player, Blocks.ENCHANTING_TABLE);
    }

    @Override public void removed(Player player) {
        super.removed(player);
        access.execute((world, pos) -> clearContainer(player, inputs));
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = getSlot(index);
        ItemStack stack = slot.getItem();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        ItemStack original = stack.copy();
        if (index < inputs.getContainerSize()) {
            if (!moveItemStackTo(stack, inputs.getContainerSize(), slots.size(), true)) return ItemStack.EMPTY;
        } else {
            int target = stack.is(Items.ENCHANTED_BOOK) ? 1 : 0;
            if (!getSlot(target).mayPlace(stack) || !moveItemStackTo(stack, target, target + 1, false)) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
