package dev.rbazo.inscribed;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.math.Axis;
import dev.rbazo.inscribed.InscriptionMenu.Offer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentNames;
import net.minecraft.client.model.BookModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;

public final class InscriptionScreen extends AbstractContainerScreen<InscriptionMenu> {
    private static final ResourceLocation BOOK = ResourceLocation.withDefaultNamespace("textures/entity/enchanting_table_book.png");
    private BookModel book;
    private float open, previousOpen, page, previousPage, targetPage, pageSpeed;
    private static final ResourceLocation SLOT = ResourceLocation.withDefaultNamespace("container/slot");
    private static final ResourceLocation OFFER = ResourceLocation.withDefaultNamespace("container/enchanting_table/enchantment_slot");
    private static final ResourceLocation HIGHLIGHT = ResourceLocation.withDefaultNamespace("container/enchanting_table/enchantment_slot_highlighted");
    private static final ResourceLocation DISABLED = ResourceLocation.withDefaultNamespace("container/enchanting_table/enchantment_slot_disabled");
    private static final ResourceLocation SCROLLER = ResourceLocation.withDefaultNamespace("container/creative_inventory/scroller");
    private static final int TEXT = 0x404040;
    private static final int COST_RIGHT = 142;
    private static final List<ResourceLocation> XP = levelSprites("");
    private static final List<ResourceLocation> XP_DISABLED = levelSprites("_disabled");

    private static List<ResourceLocation> levelSprites(String suffix) {
        return List.of(1, 2, 3).stream().map(level -> ResourceLocation.withDefaultNamespace(
                "container/enchanting_table/level_" + level + suffix)).toList();
    }
    private static final String[] LABELS = {"item", "book"};
    private static final int CARDS = 6, LEVELS_PER_PAGE = 5, BOOK_STEP = 15;
    private static final int LIST_X = 60, LIST_Y = 37, ROW_HEIGHT = 24, TRACK_X = 268;
    private static final int HEIGHT = ROW_HEIGHT * (CARDS / 2), THUMB = 15;
    private final LevelButton[][] buttons = new LevelButton[CARDS][LEVELS_PER_PAGE];
    private final Button[] previous = new Button[CARDS], next = new Button[CARDS];
    private final SlotHints hints = new SlotHints();
    private final Map<Integer, Offer> queue = new LinkedHashMap<>();
    private final Map<Integer, Integer> previews = new LinkedHashMap<>();
    private final Map<Integer, Integer> pages = new LinkedHashMap<>();
    private List<Offer> rows = List.of();
    private ItemStack equipment = ItemStack.EMPTY;
    private MaterialCost total;
    private Button apply, clear, manualTab, randomTab;
    private final RandomOffer[] offers = new RandomOffer[3];
    private boolean randomMode, descriptionShift;
    private int lastRevision = -1;
    private int firstRow;
    private double grab = -1;
    private int dragOffset;

    public InscriptionScreen(InscriptionMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 288;
        imageHeight = 228;
    }

    private static final int SHELF_EDGE = 0xFFD6AF74;
    private static final int[] SPINES = {0xFF176963, 0xFF51772D, 0xFF773E96, 0xFF973348, 0xFF30578D};

    private final class LevelButton extends Button {
        private boolean selected, applied, incompatible, compact;
        private int minimum, maximum, level;
        private int binding = -1, spine;
        private long lastFrame;
        private float lift;

        LevelButton(OnPress action) {
            super(0, 0, BOOK_STEP, 13, Component.empty(), action, DEFAULT_NARRATION);
        }

        @Override protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
            boolean hover = active && isHoveredOrFocused();
            long now = net.minecraft.Util.getMillis();
            float target = selected ? 3 : hover ? 2 : 0;
            lift = Mth.approach(lift, target, (now - lastFrame) * 0.03F);
            lastFrame = now;
            // At rest the bottom trim shares the shelf edge, including on disabled books.
            int raised = Math.round(lift);
            int x = getX() + 1, y = getY() + 3 - raised;
            int w = getWidth() - 2;
            int color = applied ? 0xFF805520 : active ? SPINES[spine]
                    : incompatible ? 0xFF393432 : 0xFF706D66;
            int trim = applied ? 0xFFFFCC55 : selected ? 0xFFAEF69A : hover ? 0xFFFFEDB0
                    : active ? 0xFFCFA451 : 0xFF898477;
            g.fill(x, y, x + w, y + 10, color);
            g.fill(x, y, x + 2, y + 10, 0x36FFFFFF);
            g.fill(x + w - 2, y, x + w, y + 10, 0x49000000);
            g.fill(x, y, x + w, y + 1, trim);
            g.fill(x, y + 9, x + w, y + 10, raised == 0 ? SHELF_EDGE : trim);
            if (selected) {
                int gleam = (int) (now / 65 % 40);
                for (int k = 0; k < 10; k++) {
                    int dx = gleam - k / 2;
                    if (dx >= 0 && dx < w - 1) g.fill(x + dx, y + k, x + dx + 2, y + k + 1, 0x66EDD3FF);
                }
            }
            var font = InscriptionScreen.this.font;
            int textWidth = font.width(getMessage());
            // Fit wide numerals horizontally without moving their baseline into the bottom trim.
            float scaleX = Math.min(1F, (w - 1F) / Math.max(1, textWidth));
            g.pose().pushPose();
            g.pose().translate(x + Math.round((w - textWidth * scaleX) / 2), y + 2, 0);
            g.pose().scale(scaleX, 1, 1);
            g.drawString(font, getMessage(), 0, 0, applied ? 0xFFFFDA72 : active ? 0xFFFFEB9D
                    : incompatible ? 0xFF827970 : 0xFFC2BFB8, false);
            g.pose().popPose();
        }
    }

    private Button button(int x, int y, int width, int height, Component name, Button.OnPress action) {
        return addRenderableWidget(Button.builder(name, action).bounds(leftPos + x, topPos + y, width, height).build());
    }

    private Button tab(int x, boolean random) {
        Component label = Component.translatable(random ? "inscribed.random" : "inscribed.manual");
        return addRenderableWidget(new Button(leftPos + x, topPos + 18, 109, 17, label, b -> {
            if (randomMode == random) return;
            randomMode = random;
            grab = -1;
            queue.clear();
            updateButtons();
        }, n -> n.get()) {
            @Override protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
                int x = getX(), y = getY();
                boolean selected = randomMode == random, hover = isHoveredOrFocused();
                int face = selected ? (hover ? 0xFFE6D3AB : 0xFFDAC59B) : (hover ? 0xFFBDAE91 : 0xFFA29376);
                // Stepped corners and a single warm shadow keep the tabs on the same plane.
                g.fill(x + 1, y, x + width - 1, y + 1, selected ? 0xFFF6E4BF : 0xFFCCB992);
                g.fill(x, y + 1, x + width, y + height - 1, face);
                g.fill(x + 1, y + height - 1, x + width - 1, y + height, selected ? 0xFF846437 : 0xFF76684F);
                if (selected) g.fill(x + 1, y + height - 2, x + width - 1, y + height - 1, 0xFFAC8447);
                g.drawString(font, getMessage(), x + (width - font.width(getMessage())) / 2, y + 5, 0xFF362C1C, false);
            }
        });
    }

    private final class RandomOffer extends Button {
        private final int tier;

        RandomOffer(int tier) {
            super(InscriptionScreen.this.leftPos + LIST_X, InscriptionScreen.this.topPos + 43 + 26 * tier,
                    220, 24, Component.empty(), b -> {
                        if (menu.canRoll(tier)) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, menu.randomButton(tier));
                    }, DEFAULT_NARRATION);
            this.tier = tier;
        }

        void sync() {
            visible = randomMode;
            active = visible && menu.canRoll(tier);
            if (!visible) return;
            var clue = menu.clue(tier);
            if (menu.randomCost(tier) <= 0 || clue == null) {
                setMessage(Component.empty());
                setTooltip(null);
                return;
            }
            var label = Component.translatable("container.enchant.clue", Enchantment.getFullname(clue, menu.clueLevel(tier)));
            setMessage(label);
            int xp = menu.randomXp(tier), lapis = menu.randomLapis(tier);
            var tip = label.copy().append("\n\n");
            if (xp > 0 && !menu.hasLevels(menu.randomCost(tier))) {
                tip.append(Component.translatable("container.enchant.level.requirement", menu.randomCost(tier))
                        .withStyle(ChatFormatting.RED));
            } else {
                tip.append(lapisLine(lapis, total.availableLapis()));
                if (xp > 0) tip.append("\n").append(Component.translatable(
                        xp == 1 ? "container.enchant.level.one" : "container.enchant.level.many", xp).withStyle(ChatFormatting.GRAY));
                if (minecraft.player.hasInfiniteMaterials()) tip.append("\n").append(
                        Component.translatable("inscribed.creative_free").withStyle(ChatFormatting.GREEN));
            }
            setTooltip(Tooltip.create(tip));
        }

        @Override protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
            int x = getX(), y = getY();
            boolean hover = active && isHoveredOrFocused();
            g.blitSprite(!active ? DISABLED : hover ? HIGHLIGHT : OFFER, x, y, width, height);
            int cost = menu.randomCost(tier);
            if (cost <= 0) return;
            String amount = Integer.toString(cost);
            int space = width - 30 - font.width(amount);
            var runes = EnchantmentNames.getInstance().getRandomName(font, space);
            g.blitSprite((active ? XP : XP_DISABLED).get(tier), x + 4, y + 4, 16, 16);
            g.drawWordWrap(font, runes, x + 23, y + 4, space, !active ? 0x342D25 : hover ? 0xFFFF80 : 0x685E4A);
            g.drawString(font, amount, x + width - font.width(amount) - 4, y + 12, active ? 0x80FF20 : 0x407F10);
        }
    }

    @Override protected void init() {
        super.init();
        book = new BookModel(minecraft.getEntityModels().bakeLayer(ModelLayers.BOOK));
        grab = -1;
        manualTab = tab(LIST_X, false);
        randomTab = tab(LIST_X + 111, true);
        for (int i = 0; i < offers.length; i++) offers[i] = addRenderableWidget(new RandomOffer(i));
        for (int i = 0; i < CARDS; i++) {
            int row = i;
            previous[i] = button(0, 0, 11, 13, Component.literal("<"), b -> adjust(row, buttons[row][0].compact && hasShiftDown() ? -10 : -1));
            next[i] = button(0, 0, 11, 13, Component.literal(">"), b -> adjust(row, buttons[row][0].compact && hasShiftDown() ? 10 : 1));
            for (int j = 0; j < LEVELS_PER_PAGE; j++) {
                int col = j;
                buttons[i][j] = addRenderableWidget(new LevelButton(b -> toggle(row, col)));
            }
        }
        clear = button(145, 112, 51, 20, Component.translatable("inscribed.clear"), b -> {
            queue.clear();
            updateButtons();
        });
        apply = addRenderableWidget(Button.builder(Component.translatable("inscribed.enchant"), b -> {
            refresh();
            if (!apply.active) return;
            var batch = new EnchantBatch(menu.containerId, queue.values().stream().map(Offer::buttonId).toList());
            minecraft.getConnection().send(new ServerboundCustomPayloadPacket(batch));
        }).bounds(leftPos + 199, topPos + 112, 81, 20).build());
        refresh();
        updateButtons();
    }

    @Override protected void containerTick() {
        super.containerTick();
        hints.tick();
        refresh();
        previousOpen = open;
        open = Mth.clamp(open + (equipment.isEmpty() ? -0.2F : 0.2F), 0, 1);
        previousPage = page;
        float speed = Mth.clamp((targetPage - page) * 0.4F, -0.2F, 0.2F);
        pageSpeed = Mth.lerp(0.9F, pageSpeed, speed);
        page += pageSpeed;
    }

    private void refresh() {
        var stack = menu.getSlot(0).getItem();
        boolean changed = !ItemStack.matches(equipment, stack);
        List<Offer> library = menu.library();
        if (changed || !rows.equals(library) || lastRevision != menu.revision()) {
            lastRevision = menu.revision();
            rows = library;
            if (changed) {
                targetPage = Math.round(page) + (minecraft.level.random.nextBoolean() ? 2 : -2);
                equipment = stack.copy();
                if (stack.is(Items.BOOK) && menu.enabled(Rule.RANDOM)) randomMode = true;
                queue.clear();
                pages.clear();
                previews.clear();
                firstRow = 0;
            } else {
                // Never silently apply only part of a selection after a shelf changes.
                if (!menu.fits(queue.values()) || queue.values().stream().anyMatch(q -> rows.stream().noneMatch(
                        r -> r.index() == q.index() && r.level() >= q.level()))) queue.clear();
                firstRow = Math.min(firstRow, maxScroll());
            }
            updateButtons();
        } else if (!randomMode && EnchantmentDescriptions.available() && descriptionShift != hasShiftDown()) {
            updateButtons();
        } else if (total == null || total.availableLapis() != menu.available(Items.LAPIS_LAZULI)
                || !queue.isEmpty() && !total.equals(menu.price(queue.values()))) {
            updateButtons();
        }
        if (randomMode) for (var offer : offers) offer.sync();
        else if (!queue.isEmpty() && apply.active != menu.canPay(total, costXp())) updateCostTooltip();
        apply.active = !randomMode && menu.canPay(total, menu.manualXp(queue.values()));
    }

    private int maxScroll() {
        return Math.max(0, (rows.size() + 1) / 2 - CARDS / 2);
    }

    private int thumbOffset() {
        if (grab >= 0) return dragOffset;
        return maxScroll() == 0 ? 0 : Math.round((HEIGHT - THUMB) * firstRow / (float) maxScroll());
    }

    private void moveTo(int row) {
        int clamped = Math.clamp(row, 0, maxScroll());
        if (firstRow == clamped) return;
        firstRow = clamped;
        updateButtons();
    }

    private void drag(double y) {
        dragOffset = Math.clamp(Math.round(y - topPos - LIST_Y - grab), 0, HEIGHT - THUMB);
        moveTo(Math.round(dragOffset * maxScroll() / (float) (HEIGHT - THUMB)));
    }

    @Override public boolean mouseClicked(double x, double y, int key) {
        if (key == 1) {
            int card = selectorAt(x, y);
            if (card >= 0) {
                adjust(card, buttons[card][0].maximum);
                return true;
            }
        }
        if (!randomMode && key == 0 && maxScroll() > 0 && isHovering(TRACK_X, LIST_Y, 12, HEIGHT, x, y)) {
            grab = y - topPos - LIST_Y - thumbOffset();
            if (grab < 0 || grab >= THUMB) grab = THUMB / 2.0;
            drag(y);
            return true;
        }
        return super.mouseClicked(x, y, key);
    }

    @Override public boolean mouseDragged(double x, double y, int key, double dx, double dy) {
        if (key == 0 && grab >= 0) {
            drag(y);
            return true;
        }
        return super.mouseDragged(x, y, key, dx, dy);
    }

    @Override public boolean mouseReleased(double x, double y, int key) {
        if (key == 0 && grab >= 0) {
            grab = -1;
            return true;
        }
        return super.mouseReleased(x, y, key);
    }

    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (!randomMode && vertical != 0 && isHovering(LIST_X, LIST_Y, TRACK_X + 12 - LIST_X, HEIGHT, x, y)) {
            int card = selectorAt(x, y);
            if (card >= 0) {
                adjust(card, vertical > 0 ? 1 : -1);
                return true;
            }
            moveTo(firstRow + (vertical > 0 ? -1 : 1));
            return true;
        }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }

    private int selectorAt(double x, double y) {
        if (!randomMode) {
            for (int i = 0; i < CARDS; i++) {
                LevelButton b = buttons[i][0];
                if (b.visible && b.compact && b.active && x >= b.getX() && x < b.getX() + b.getWidth()
                        && y >= b.getY() && y < b.getY() + b.getHeight()) return i;
            }
        }
        return -1;
    }

    private void adjust(int card, int delta) {
        Offer entry = rows.get(firstRow * 2 + card);
        LevelButton b = buttons[card][0];
        if (b.compact) {
            int level = Mth.clamp(b.level + delta, b.minimum, b.maximum);
            if (level == b.level) return;
            previews.put(entry.index(), level);
            if (b.selected) queue.put(entry.index(), new Offer(entry.index(), entry.enchantment(), level));
        } else {
            pages.merge(entry.index(), delta, Integer::sum);
        }
        updateButtons();
    }

    private Offer choice(Offer entry, int col) {
        int level = compact(entry) ? previews.get(entry.index())
                : pages.getOrDefault(entry.index(), 0) * LEVELS_PER_PAGE + col + 1;
        return new Offer(entry.index(), entry.enchantment(), level);
    }

    private static boolean compact(Offer entry) {
        return entry.enchantment().value().getMaxLevel() > 10;
    }

    private static Component offerName(Offer offer) {
        if (offer.enchantment().value().getMaxLevel() <= 5) {
            return Enchantment.getFullname(offer.enchantment(), offer.level());
        }
        return offer.enchantment().value().description().copy().append(" " + offer.level());
    }

    private void configureSelector(LevelButton b, Offer entry) {
        int applied = equipment.getEnchantments().getLevel(entry.enchantment());
        b.minimum = Math.min(applied + 1, entry.level());
        // Keep the first upgrade visible even if blocked, so its tooltip can explain why.
        int low = b.minimum, high = Math.min(255, entry.level());
        while (low < high) {
            int mid = (low + high + 1) / 2;
            if (conflict(new Offer(entry.index(), entry.enchantment(), mid)) == null) low = mid;
            else high = mid - 1;
        }
        b.maximum = low;
        b.level = Mth.clamp(previews.getOrDefault(entry.index(), b.minimum), b.minimum, b.maximum);
        previews.put(entry.index(), b.level);
    }

    private void toggle(int row, int col) {
        Offer offer = choice(rows.get(firstRow * 2 + row), col);
        if (!queue.remove(offer.index(), offer)) queue.put(offer.index(), offer);
        updateButtons();
    }

    private Component lapisLine(int count, int available) {
        return Component.translatable(count == 1 ? "container.enchant.lapis.one" : "container.enchant.lapis.many", count)
                .withStyle(enough(count, available) ? ChatFormatting.GRAY : ChatFormatting.RED);
    }

    private Component offerCost(Offer offer) {
        var cost = Component.empty().append(lapisLine(menu.manualLapis(offer), total.availableLapis()));
        var options = offer.catalysts();
        if (options.isEmpty()) return cost;
        var items = Component.empty();
        for (var catalyst : options) {
            if (!items.getSiblings().isEmpty()) items.append(" / ");
            items.append(catalyst.getDescription());
        }
        return cost.append("\n").append(Component.translatable("inscribed.material", 1, items)
                .withStyle(ChatFormatting.GRAY));
    }

    private boolean enough(int needed, int available) {
        return minecraft.player.hasInfiniteMaterials() || available >= needed;
    }

    private record Blocked(Component reason, boolean incompatible) {}

    private Blocked conflict(Offer entry) {
        List<Offer> combined = new ArrayList<>();
        for (var other : queue.values()) {
            if (other.index() == entry.index()) continue;
            if (!Enchantment.areCompatible(entry.enchantment(), other.enchantment())) {
                return new Blocked(Component.translatable("inscribed.conflict", other.enchantment().value().description()), true);
            }
            combined.add(other);
        }
        combined.add(entry);
        if (!menu.fits(combined)) {
            return new Blocked(Component.translatable("inscribed.capacity_locked", menu.capacityUsed(combined), menu.power()), false);
        }
        return null;
    }

    private int cardY(int card) {
        int visibleRows = Math.min(CARDS / 2, (rows.size() + 1) / 2);
        return LIST_Y + (HEIGHT - visibleRows * ROW_HEIGHT) / 2 + card / 2 * ROW_HEIGHT;
    }

    private int cardWidth() {
        return ((maxScroll() > 0 ? TRACK_X - 3 : TRACK_X + 12) - LIST_X - 3) / 2;
    }

    private int cardX(int card) {
        return LIST_X + (card % 2) * (cardWidth() + 3);
    }

    private void updateButtons() {
        descriptionShift = hasShiftDown();
        boolean manual = menu.enabled(Rule.MANUAL), random = menu.enabled(Rule.RANDOM);
        manualTab.visible = manualTab.active = manual;
        randomTab.visible = randomTab.active = random;
        manualTab.setWidth(random ? 109 : 220);
        randomTab.setWidth(manual ? 109 : 220);
        randomTab.setX(leftPos + LIST_X + (manual ? 111 : 0));
        if (!manual || !random) randomMode = random;
        total = menu.price(queue.values());
        for (var offer : offers) offer.sync();
        apply.visible = clear.visible = manual && !randomMode;
        apply.active = !randomMode && menu.canPay(total, menu.manualXp(queue.values()));
        clear.active = !randomMode && !queue.isEmpty();
        updateCostTooltip();
        for (int i = 0; i < CARDS; i++) {
            Offer entry = !randomMode && firstRow * 2 + i < rows.size() ? rows.get(firstRow * 2 + i) : null;
            int max = entry == null ? 0 : entry.enchantment().value().getMaxLevel();
            int page = entry == null ? 0 : pages.getOrDefault(entry.index(), 0);
            LevelButton selector = buttons[i][0];
            selector.compact = entry != null && compact(entry);
            if (selector.compact) configureSelector(selector, entry);
            previous[i].visible = next[i].visible = max > LEVELS_PER_PAGE;
            previous[i].active = previous[i].visible && !randomMode && (selector.compact ? selector.level > selector.minimum : page > 0);
            next[i].active = next[i].visible && !randomMode && (selector.compact
                    ? selector.level < selector.maximum : (page + 1) * LEVELS_PER_PAGE < max);
            int y = topPos + cardY(i) + 9;
            int x = leftPos + cardX(i);
            int step = selector.compact ? 25 : BOOK_STEP;
            int count = selector.compact ? 1 : Math.min(max - page * LEVELS_PER_PAGE, LEVELS_PER_PAGE);
            int start = x + (cardWidth() - count * step) / 2;
            previous[i].setPosition(selector.compact ? start - 15 : x + 1, y);
            next[i].setPosition(selector.compact ? start + step + 4 : x + cardWidth() - 12, y);
            for (int j = 0; j < LEVELS_PER_PAGE; j++) {
                LevelButton b = buttons[i][j];
                b.setWidth(step);
                b.setPosition(start + j * step, y);
                b.visible = j < count;
                if (!b.visible) {
                    b.active = false;
                    continue;
                }
                Offer offer = choice(entry, j);
                Blocked blocked = conflict(offer);
                int level = offer.level();
                int current = equipment.getEnchantments().getLevel(entry.enchantment());
                boolean selected = offer.equals(queue.get(entry.index()));
                b.active = !randomMode && blocked == null && level > current && level <= entry.level();
                int binding = selector.compact ? entry.index() * 256 : offer.buttonId();
                if (b.binding != binding) {
                    b.binding = binding;
                    b.lift = selected ? 3 : 0;
                }
                b.spine = j;
                b.incompatible = blocked != null && blocked.incompatible();
                b.selected = selected;
                b.applied = level == current;
                var numeral = max <= 5 ? Component.translatable("enchantment.level." + level)
                        : Component.literal(Integer.toString(level));
                b.setMessage(numeral);
                var tip = Component.empty().append(offerName(offer).copy().withStyle(ChatFormatting.WHITE));
                EnchantmentDescriptions.append(tip, offer);
                tip.append("\n\n");
                if (level <= current) tip.append(Component.translatable("inscribed.applied").withStyle(ChatFormatting.GRAY));
                else if (level > entry.level()) tip.append(Component.translatable("inscribed.locked").withStyle(ChatFormatting.RED));
                else if (blocked != null) tip.append(blocked.reason().copy().withStyle(ChatFormatting.RED));
                else {
                    tip.append(offerCost(offer));
                    if (selected) tip.append("\n").append(Component.translatable("inscribed.remove").withStyle(ChatFormatting.GRAY));
                }
                if (selector.compact && b.active && selector.maximum > selector.minimum) {
                    tip.append("\n").append(Component.translatable("inscribed.selector", selector.maximum)
                            .withColor(0xAAAAAA));
                }
                b.setTooltip(Tooltip.create(tip));
            }
        }
    }

    private void updateCostTooltip() {
        apply.setTooltip(randomMode || queue.isEmpty() ? null : Tooltip.create(manualCost()));
    }

    private Component manualCost() {
        var tip = Component.empty();
        for (var offer : queue.values()) {
            tip.append(offerName(offer).copy().withStyle(ChatFormatting.WHITE)).append("\n");
        }
        tip.append("\n").append(lapisLine(total.lapis(), total.availableLapis()));
        for (var c : total.catalysts()) {
            tip.append("\n").append(Component.translatable("inscribed.material", c.needed(), c.item().getDescription())
                    .withStyle(enough(c.needed(), c.available()) ? ChatFormatting.GRAY : ChatFormatting.RED));
        }
        int xp = costXp();
        if (xp > 0) tip.append("\n").append(Component.translatable(
                xp == 1 ? "container.enchant.level.one" : "container.enchant.level.many", xp)
                .withStyle(menu.hasLevels(xp) ? ChatFormatting.GRAY : ChatFormatting.RED));
        if (minecraft.player.hasInfiniteMaterials()) tip.append("\n").append(
                Component.translatable("inscribed.creative_free").withStyle(ChatFormatting.GREEN));
        return tip;
    }

    private static void inset(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + h, 0xFFF0F0F0);
        g.fill(x, y, x + w - 1, y + h - 1, 0xFF737373);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, color);
    }

    @Override protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        int right = x + imageWidth, bottom = y + imageHeight;
        // Stepped corners and two-pixel bevel of a vanilla container.
        g.fill(x + 2, y, right - 2, bottom, 0xFF000000);
        g.fill(x, y + 2, right, bottom - 2, 0xFF000000);
        g.fill(x + 1, y + 1, right - 1, bottom - 1, 0xFF000000);
        g.fill(x + 2, y + 1, right - 2, bottom - 1, 0xFF555555);
        g.fill(x + 1, y + 2, right - 1, bottom - 2, 0xFF555555);
        g.fill(x + 2, y + 1, right - 2, y + 3, 0xFFFFFFFF);
        g.fill(x + 1, y + 2, x + 3, bottom - 2, 0xFFFFFFFF);
        g.fill(x + 3, y + 3, right - 3, bottom - 3, 0xFFC6C6C6);
        int gridY = y + menu.getSlot(0).y - 5;
        inset(g, x + 8, gridY, 46, 26, 0xFFA5A5A5);
        renderBook(g, x + 31, gridY - 24, partial);
        if (randomMode) EnchantmentNames.getInstance().initSeed(menu.runeSeed());
        else if (maxScroll() > 0) {
            inset(g, x + TRACK_X - 1, y + LIST_Y - 1, 14, HEIGHT + 2, 0xFF616161);
            g.blitSprite(SCROLLER, x + TRACK_X, y + LIST_Y + thumbOffset(), 12, THUMB);
        }
        for (int i = 0; !randomMode && i < CARDS && firstRow * 2 + i < rows.size(); i++) {
            int left = x + cardX(i), cardRight = left + cardWidth(), top = y + cardY(i);
            boolean selected = queue.containsKey(rows.get(firstRow * 2 + i).index());
            boolean hover = !randomMode && isHovering(cardX(i), cardY(i), cardWidth(), 23, mouseX, mouseY);
            g.fill(left, top, cardRight, top + 10, selected ? 0xFFB0C9A6 : hover ? 0xFFE1E1E1 : 0xFFD5D5D5);
            g.fill(left, top, left + 2, top + 10, selected ? 0xFF416639 : 0xFF878787);
            g.fill(left, top + 10, cardRight, top + 23, 0xFF473527);
            g.fill(left, top + 10, cardRight, top + 12, 0xFF302319);
            g.fill(left, top + 21, cardRight, top + 22, SHELF_EDGE);
            g.fill(left, top + 22, cardRight, top + 23, 0xFF937044);
        }
        for (var slot : menu.slots) {
            g.blitSprite(SLOT, x + slot.x - 1, y + slot.y - 1, 18, 18);
        }
        hints.render(menu, g, x, y, partial);
    }

    private void renderBook(GuiGraphics g, int x, int y, float partial) {
        float spread = Mth.lerp(partial, previousOpen, open);
        float closed = 1 - spread;
        float turn = Mth.lerp(partial, previousPage, page);
        var pose = g.pose();
        g.flush();
        Lighting.setupForEntityInInventory();
        pose.pushPose();
        try {
            pose.translate(x, y, 100);
            pose.scale(-40, 40, 40);
            pose.mulPose(Axis.XP.rotationDegrees(25));
            pose.translate(closed * 0.2F, closed * 0.1F, closed * 0.25F);
            pose.mulPose(Axis.YP.rotationDegrees(-90 * (1 + closed)));
            pose.mulPose(Axis.XP.rotationDegrees(180));
            book.setupAnim(0, pagePosition(turn + 0.25F), pagePosition(turn + 0.75F), spread);
            var vertices = g.bufferSource().getBuffer(book.renderType(BOOK));
            book.renderToBuffer(pose, vertices, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            g.flush();
        } finally {
            pose.popPose();
            Lighting.setupFor3DItems();
        }
    }

    private static float pagePosition(float turn) {
        return Mth.clamp(Mth.frac(turn) * 1.6F - 0.3F, 0, 1);
    }

    private Component header() {
        return Component.translatable("inscribed.power", menu.power(), InscriptionMenu.MAX_POWER);
    }

    private Component powerTip() {
        int missing = (InscriptionMenu.MAX_POWER - menu.power() + 1) / 2;
        var tip = Component.empty().append(Component.translatable("inscribed.power_title")
                .withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD));
        if (menu.enabled(Rule.MANUAL)) {
            tip.append("\n\n").append(Component.translatable("inscribed.manual").withStyle(ChatFormatting.GOLD))
                    .append("\n");
            if (missing == 0) {
                tip.append(Component.translatable("inscribed.unlimited_hint").withStyle(ChatFormatting.GREEN));
            } else {
                tip.append(Component.translatable("inscribed.capacity_per_level", InscriptionMenu.CAPACITY_PER_LEVEL)
                        .withStyle(ChatFormatting.GRAY))
                        .append("\n").append(Component.translatable("inscribed.capacity",
                                menu.capacityUsed(queue.values()), menu.power()).withStyle(ChatFormatting.GREEN));
            }
        }
        if (menu.enabled(Rule.RANDOM)) {
            tip.append("\n\n").append(Component.translatable("inscribed.random").withStyle(ChatFormatting.GOLD))
                    .append("\n").append(Component.translatable(missing == 0 ? "inscribed.random_max" : "inscribed.random_power")
                            .withStyle(missing == 0 ? ChatFormatting.GREEN : ChatFormatting.GRAY));
        }
        tip.append("\n\n");
        if (!menu.enabled(Rule.MANUAL) && !menu.enabled(Rule.RANDOM)) {
            return tip.append(Component.translatable("inscribed.disabled").withStyle(ChatFormatting.GRAY));
        }
        if (missing == 0) return tip.append(Component.translatable("inscribed.max_power").withStyle(ChatFormatting.GREEN));
        String hint = missing == 1 ? "inscribed.shelf_hint" : "inscribed.shelves_hint";
        if (menu.enabled(Rule.MANUAL)) {
            hint = missing == 1 ? "inscribed.shelf_unlock" : "inscribed.shelves_unlock";
        }
        return tip.append(Component.translatable(hint, missing, InscriptionMenu.MAX_POWER).withStyle(ChatFormatting.YELLOW));
    }

    @Override protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 9, 7, TEXT, false);
        var power = header();
        g.drawString(font, power, imageWidth - 8 - font.width(power), 7, 0x315B29, false);
        g.drawString(font, playerInventoryTitle, 64, 135, TEXT, false);
        int rule = 69 + font.width(playerInventoryTitle);
        if (rule < 225) {
            g.fill(rule, 139, 225, 140, 0xFF979797);
            g.fill(rule, 140, 225, 141, 0xFFEAEAEA);
        }
        if (randomMode) return;
        if (!menu.enabled(Rule.MANUAL)) {
            g.drawString(font, Component.translatable("inscribed.disabled"), LIST_X, LIST_Y + 28, TEXT, false);
            return;
        }
        if (!equipment.isEmpty() && menu.power() < InscriptionMenu.MAX_POWER) {
            var label = Component.translatable("inscribed.capacity_short");
            String usage = menu.capacityUsed(queue.values()) + "/" + menu.power();
            g.drawString(font, label, 31 - font.width(label) / 2, 91, TEXT, false);
            g.drawString(font, usage, 31 - font.width(usage) / 2, 101, menu.fits(queue.values()) ? 0x315B29 : 0xAA0000, false);
        }
        if (!queue.isEmpty()) renderCosts(g);
        if (rows.isEmpty()) {
            String key = equipment.isEmpty() ? "need_item" : equipment.is(Items.BOOK) ? "random_book" : menu.hasBooks() ? "no_match" : "need_book";
            var lines = font.split(Component.translatable("inscribed." + key), 202);
            int y = LIST_Y + (HEIGHT - lines.size() * 11) / 2;
            for (var line : lines) {
                g.drawString(font, line, LIST_X + 6, y, TEXT, false);
                y += 11;
            }
        } else {
            if (maxScroll() > 0) {
                var range = Component.translatable("inscribed.range", firstRow * 2 + 1, Math.min(firstRow * 2 + CARDS, rows.size()), rows.size());
                g.drawString(font, range, LIST_X, 7, TEXT, false);
            }
            for (int i = 0; !randomMode && i < CARDS && firstRow * 2 + i < rows.size(); i++) {
                var entry = rows.get(firstRow * 2 + i);
                boolean selected = queue.containsKey(entry.index());
                String name = entry.enchantment().value().description().getString();
                int space = cardWidth() - 8;
                if (font.width(name) > space) name = font.plainSubstrByWidth(name, space - font.width("…")) + "…";
                g.drawString(font, name, cardX(i) + (cardWidth() - font.width(name)) / 2, cardY(i) + 1, selected ? 0x203B1C : 0x303030, false);
            }
        }
    }

    private int costXp() {
        return menu.manualXp(queue.values());
    }

    private int costLeft() {
        return total.catalysts().isEmpty() ? LIST_X : 8;
    }

    private void renderCosts(GuiGraphics g) {
        int xp = costXp();
        int left = costLeft();
        boolean catalyst = !total.catalysts().isEmpty();
        inset(g, left, 112, COST_RIGHT - left, 20, 0xFFD8D8D8);
        if (xp > 0) {
            int width = catalyst ? 28 : 36;
            boolean paid = menu.hasLevels(xp);
            g.blitSprite((paid ? XP : XP_DISABLED).get(xp - 1), left + width / 2 - 8, 114, 16, 16);
            left += width;
            g.fill(left, 116, left + 1, 128, 0xFFAAAAAA);
        }
        int lapis = total.lapis();
        int end = catalyst ? left + 40 : COST_RIGHT;
        String label = Integer.toString(lapis);
        int x = (left + end - 18 - font.width(label)) / 2;
        g.renderItem(Items.LAPIS_LAZULI.getDefaultInstance(), x, 114);
        g.drawString(font, label, x + 18, 118, enough(lapis, total.availableLapis()) ? 0xFFFFFF : 0xFF5555);
        if (catalyst) {
            g.fill(end, 116, end + 1, 128, 0xFFAAAAAA);
            renderCatalysts(g, end + 3, COST_RIGHT - end - 6);
        }
    }

    private void renderCatalysts(GuiGraphics g, int left, int width) {
        var costs = total.catalysts();
        int count = costs.size();
        // Keep a readable minimum size for large modded batches. The tooltip lists every cost.
        if (count * 9 > width) {
            int shown = (width - 18) / 9;
            g.drawString(font, "+" + (count - shown), left + width - 18, 118, TEXT, false);
            width -= 18;
            count = shown;
        }
        int step = Math.min(18, width / count);
        float scale = Math.min(16, step - 1) / 16F;
        int start = left + (width - count * step) / 2;
        for (int i = 0; i < count; i++) {
            var c = costs.get(i);
            var pose = g.pose();
            pose.pushPose();
            pose.translate(start + i * step + step / 2 - 8 * scale, 122 - 8 * scale, 0);
            pose.scale(scale, scale, 1);
            g.renderItem(c.item().getDefaultInstance(), 0, 0);
            pose.translate(0, 0, 200);
            String amount = Integer.toString(c.needed());
            g.drawString(font, amount, 17 - font.width(amount), 9, enough(c.needed(), c.available()) ? 0xFFFFFF : 0xFF5555);
            pose.popPose();
        }
    }

    @Override public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
        int left = costLeft();
        boolean overCosts = isHovering(left, 112, COST_RIGHT - left, 20, mouseX, mouseY);
        int width = font.width(header());
        if (isHovering(imageWidth - 8 - width, 7, width, font.lineHeight, mouseX, mouseY)) {
            g.renderTooltip(font, font.split(powerTip(), 205), mouseX, mouseY);
        }
        if (!queue.isEmpty() && overCosts) {
            g.renderTooltip(font, font.split(manualCost(), 170), mouseX, mouseY);
        }
        for (int i = 0; !randomMode && i < CARDS && firstRow * 2 + i < rows.size(); i++) {
            var name = rows.get(firstRow * 2 + i).enchantment().value().description();
            int space = cardWidth() - 8;
            if (font.width(name) > space && isHovering(cardX(i), cardY(i), cardWidth(), 9, mouseX, mouseY)) {
                g.renderTooltip(font, name, mouseX, mouseY);
            }
        }
        if (hoveredSlot != null && hoveredSlot.index < LABELS.length && !hoveredSlot.hasItem()
                && menu.getCarried().isEmpty()) {
            String key = "inscribed." + LABELS[hoveredSlot.index];
            if (hoveredSlot.index == 1 && !menu.enabled(Rule.MANUAL)) {
                g.renderTooltip(font, Component.translatable("inscribed.manual_disabled"), mouseX, mouseY);
                return;
            }
            if (hoveredSlot.index == 0 && menu.enabled(Rule.BOOKS) && menu.enabled(Rule.RANDOM)) {
                key = "inscribed.item_or_book";
            }
            var hint = Component.translatable(key).append("\n")
                    .append(Component.translatable(key + "_hint").withColor(0xAAAAAA));
            g.renderTooltip(font, font.split(hint, 155), mouseX, mouseY);
        }
    }
}
