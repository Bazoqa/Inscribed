package dev.rbazo.inscribed;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

public enum Rule {
    MANUAL("enableManualInscription", true),
    RANDOM("enableRandomInscription", true),
    BOOKS("allowEnchantingBooks", false),
    UPGRADES("allowEnchantmentUpgrades", true);

    public final String key;
    public final int bit;
    private final boolean initial;
    private static Path file;
    private static volatile int settings;

    Rule(String key, boolean initial) {
        this.key = key;
        this.initial = initial;
        this.bit = 1 << ordinal();
    }

    public boolean enabled(int flags) {
        return (flags & bit) != 0;
    }

    public static int settings() {
        return settings;
    }

    static void load(Path directory) {
        file = directory.resolve("inscribed-server.properties");
        Properties properties = new Properties();
        boolean readable = true;
        if (Files.exists(file)) {
            try (var reader = Files.newBufferedReader(file)) {
                properties.load(reader);
            } catch (IOException | IllegalArgumentException e) {
                Inscribed.LOGGER.error("Cannot read {}, using defaults", file, e);
                properties.clear();
                readable = false;
            }
        }
        int flags = 0;
        boolean missing = false;
        for (Rule rule : values()) {
            String raw = properties.getProperty(rule.key);
            if (raw == null) missing = true;
            else if (!raw.trim().equalsIgnoreCase("true") && !raw.trim().equalsIgnoreCase("false")) {
                Inscribed.LOGGER.warn("Invalid value for {}, using {}", rule.key, rule.initial);
                raw = null;
            }
            if (raw == null ? rule.initial : Boolean.parseBoolean(raw.trim())) flags |= rule.bit;
        }
        settings = flags;
        if (readable && missing) save(flags);
    }

    public static boolean save(int flags) {
        try {
            Files.createDirectories(file.getParent());
            Path temp = Files.createTempFile(file.getParent(), "inscribed", ".tmp");
            try {
                var text = new StringBuilder("# Inscribed - Restart after editing this file.\n\n# Enchanting methods\n");
                for (Rule rule : values()) {
                    text.append(rule.key).append('=').append(rule.enabled(flags)).append('\n');
                }
                Files.writeString(temp, text);
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temp);
            }
            settings = flags;
            return true;
        } catch (IOException e) {
            Inscribed.LOGGER.error("Cannot write {}", file, e);
            return false;
        }
    }
}
