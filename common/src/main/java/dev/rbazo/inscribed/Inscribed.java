package dev.rbazo.inscribed;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

public final class Inscribed {
    public static final String MOD_ID = "inscribed";
    public static final Logger LOGGER = LogUtils.getLogger();

    private Inscribed() {}

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public static void init(java.nio.file.Path configDirectory) {
        Rule.load(configDirectory);
        LOGGER.info("Inscribed initialized");
    }
}
