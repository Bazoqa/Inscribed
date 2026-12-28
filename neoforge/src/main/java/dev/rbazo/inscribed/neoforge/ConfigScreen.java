package dev.rbazo.inscribed.neoforge;

import dev.rbazo.inscribed.Rule;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

final class ConfigScreen extends Screen {
    private final Screen parent;
    private int flags = Rule.settings();

    ConfigScreen(Screen parent) {
        super(Component.literal("Inscribed"));
        this.parent = parent;
    }

    private static Component label(String key) {
        return Component.translatable("inscribed.config." + key);
    }

    @Override protected void init() {
        int w = Math.min(width - 20, 310), x = (width - w) / 2;
        int step = Math.min(24, (height - 88) / Rule.values().length);
        int y = (height - 66 - step * Rule.values().length) / 2;
        addRenderableOnly(new StringWidget(x, y, w, 16, title, font));
        y += 16;
        for (Rule rule : Rule.values()) {
            if (rule == Rule.MANUAL) {
                addRenderableOnly(new StringWidget(x, y, w, 16,
                        label("methods"), font).setColor(0xFFFF55));
                y += 16;
            }
            var help = Tooltip.create(label(rule.key + ".tooltip"));
            addRenderableOnly(new StringWidget(x, y, w - 88, step - 2, label(rule.key), font).alignLeft()).setTooltip(help);
            addRenderableWidget(CycleButton.onOffBuilder(rule.enabled(flags)).displayOnlyValue()
                    .withTooltip(value -> help)
                    .create(x + w - 82, y, 82, Math.min(20, step - 2), label(rule.key),
                            (button, value) -> flags = value ? flags | rule.bit : flags & ~rule.bit));
            y += step;
        }
        var status = addRenderableOnly(new StringWidget(x, y, w, 14, label("local"), font).setColor(0xAAAAAA));
        y += 14;
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> {
            if (Rule.save(flags)) onClose();
            else {
                status.setMessage(label("error"));
                status.setColor(0xFF5555);
            }
        }).bounds(x, y, w / 2 - 3, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> onClose())
                .bounds(x + w / 2 + 3, y, w / 2 - 3, 20).build());
    }

    @Override public void onClose() {
        minecraft.setScreen(parent);
    }
}
