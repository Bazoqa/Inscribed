package dev.rbazo.inscribed.fabric;

import dev.rbazo.inscribed.Inscribed;
import dev.rbazo.inscribed.EnchantBatch;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import dev.rbazo.inscribed.InscriptionMenu;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

public final class InscribedFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        Inscribed.init(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir());
        PayloadTypeRegistry.playC2S().register(EnchantBatch.TYPE, EnchantBatch.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(EnchantBatch.TYPE, (batch, context) -> batch.handle(context.player()));
        InscriptionMenu.TYPE = Registry.register(BuiltInRegistries.MENU, Inscribed.id("table"),
                new MenuType<>(InscriptionMenu::new, FeatureFlags.VANILLA_SET));
    }
}
