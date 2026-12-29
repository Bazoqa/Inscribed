package dev.rbazo.inscribed.neoforge;

import dev.rbazo.inscribed.Rule;
import dev.rbazo.inscribed.Rule.Section;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

final class ConfigScreen extends Screen {
    private final Screen parent;
    private int flags = Rule.settings();
    private final Map<String, String> costs = new HashMap<>();
    private Section section = Section.MANUAL_INSCRIPTION;

    ConfigScreen(Screen parent) {
        super(Component.literal("Inscribed"));
        this.parent = parent;
        costs.put(Rule.BASE, Integer.toString(Rule.base()));
        var prices = Rule.randomCosts();
        for (int i = 0; i < prices.size(); i++) costs.put(Rule.RANDOM_KEYS.get(i), prices.get(i).toString());
    }

    private static Component label(String key) {
        return Component.translatable("inscribed.config." + key);
    }

    private boolean validCosts() {
        for (var entry : costs.entrySet()) {
            String value = entry.getValue();
            if (value.isEmpty()) return false;
            int cost = Integer.parseInt(value);
            if (cost < Rule.minimumCost(entry.getKey()) || cost > Short.MAX_VALUE) return false;
        }
        return true;
    }

    @Override protected void init() {
        int w = Math.min(width - 20, 310), x = (width - w) / 2;
        int step = Math.min(24, (height - 98) / 5);
        int y = (height - 88 - step * 5) / 2;
        addRenderableOnly(new StringWidget(x, y, w, 16, title, font));
        y += 20;
        int tabWidth = (w - 8) / 3;
        for (var tab : Section.values()) {
            int left = x + tab.ordinal() * (tabWidth + 4);
            var name = label("section." + tab.name().toLowerCase(Locale.ROOT));
            var button = addRenderableWidget(Button.builder(name, clicked -> {
                section = tab;
                rebuildWidgets();
            }).bounds(left, y, tab == Section.WORLD ? x + w - left : tabWidth, 20).build());
            button.active = tab != section;
            if (tab == section) button.setMessage(name.copy().withColor(0xFFDD77));
        }
        y += 28;
        int footer = y + 5 * step;
        for (Rule rule : section.rules) {
            var help = Tooltip.create(label(rule.key + ".tooltip"));
            addRenderableOnly(new StringWidget(x, y, w - 88, step - 2, label(rule.key), font).alignLeft()).setTooltip(help);
            addRenderableWidget(CycleButton.onOffBuilder(rule.enabled(flags)).displayOnlyValue()
                    .withTooltip(value -> help)
                    .create(x + w - 82, y, 82, Math.min(20, step - 2), label(rule.key),
                            (button, value) -> flags = value ? flags | rule.bit : flags & ~rule.bit));
            y += step;
        }
        var status = addRenderableOnly(new StringWidget(x, footer, w, 16, label("local"), font).setColor(0xAAAAAA));
        var done = Button.builder(CommonComponents.GUI_DONE, button -> {
            var prices = Rule.RANDOM_KEYS.stream().map(key -> Integer.parseInt(costs.get(key))).toList();
            if (Rule.save(flags, Integer.parseInt(costs.get(Rule.BASE)), prices)) onClose();
            else {
                status.setMessage(label("error"));
                status.setColor(0xFF5555);
            }
        }).bounds(x, footer + 20, w / 2 - 3, 20).build();
        Runnable validate = () -> {
            done.active = validCosts();
            status.setMessage(label(done.active ? "local" : "invalidCost"));
            status.setColor(done.active ? 0xAAAAAA : 0xFF5555);
        };
        List<String> keys = switch (section) {
            case MANUAL_INSCRIPTION -> List.of(Rule.BASE);
            case RANDOM_INSCRIPTION -> Rule.RANDOM_KEYS;
            case WORLD -> List.of();
        };
        for (String key : keys) {
            var help = Tooltip.create(label(key + ".tooltip"));
            addRenderableOnly(new StringWidget(x, y, w - 88, step - 2, label(key), font).alignLeft()).setTooltip(help);
            var field = addRenderableWidget(new EditBox(font, x + w - 81, y + 1, 80, Math.min(18, step - 4), label(key)));
            field.setMaxLength(5);
            field.setFilter(text -> text.matches("[0-9]*"));
            field.setValue(costs.get(key));
            field.setTooltip(help);
            field.setResponder(text -> {
                costs.put(key, text);
                validate.run();
            });
            y += step;
        }
        validate.run();
        addRenderableWidget(done);
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> onClose())
                .bounds(x + w / 2 + 3, footer + 20, w / 2 - 3, 20).build());
    }

    @Override public void onClose() {
        minecraft.setScreen(parent);
    }
}
