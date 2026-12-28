package dev.rbazo.inscribed.fabric;

import dev.rbazo.inscribed.InscriptionMenu;
import dev.rbazo.inscribed.InscriptionScreen;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screens.MenuScreens;

public final class InscribedClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        MenuScreens.register(InscriptionMenu.TYPE, InscriptionScreen::new);
    }
}
