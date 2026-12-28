package dev.rbazo.inscribed.neoforge;

import dev.rbazo.inscribed.InscriptionMenu;
import dev.rbazo.inscribed.InscriptionScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@Mod(value = "inscribed", dist = Dist.CLIENT)
public final class InscribedClient {
    public InscribedClient(IEventBus bus, net.neoforged.fml.ModContainer container) {
        container.registerExtensionPoint(net.neoforged.neoforge.client.gui.IConfigScreenFactory.class,
                (mod, parent) -> new ConfigScreen(parent));
        bus.addListener(this::screens);
    }

    private void screens(RegisterMenuScreensEvent event) {
        event.register(InscriptionMenu.TYPE, InscriptionScreen::new);
    }
}
