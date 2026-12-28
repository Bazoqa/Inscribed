package dev.rbazo.inscribed.neoforge;

import dev.rbazo.inscribed.Inscribed;
import dev.rbazo.inscribed.EnchantBatch;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import dev.rbazo.inscribed.InscriptionMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.fml.common.Mod;

@Mod(Inscribed.MOD_ID)
public final class InscribedNeoForge {
    public InscribedNeoForge(IEventBus bus) {
        Inscribed.init(net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get());
        bus.addListener(this::register);
        bus.addListener(this::network);
    }

    private void network(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(EnchantBatch.TYPE, EnchantBatch.CODEC,
                (batch, context) -> batch.handle(context.player()));
    }

    private void register(RegisterEvent event) {
        event.register(Registries.MENU, helper -> {
            InscriptionMenu.TYPE = new MenuType<>(InscriptionMenu::new, FeatureFlags.VANILLA_SET);
            helper.register(Inscribed.id("table"), InscriptionMenu.TYPE);
        });
    }
}
