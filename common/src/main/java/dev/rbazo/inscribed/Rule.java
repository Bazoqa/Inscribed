package dev.rbazo.inscribed;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Properties;

public enum Rule {
    MANUAL("enableManualInscription", true),
    RANDOM("enableRandomInscription", true),
    BOOKS("allowEnchantingBooks", false),
    UPGRADES("allowEnchantmentUpgrades", true),
    LIBRARIANS("modifyLibrarianTrades", true),
    STRUCTURE_LOOT("modifyStructureLoot", true);

    public enum Section {
        MANUAL_INSCRIPTION("Manual Inscription", MANUAL, UPGRADES),
        RANDOM_INSCRIPTION("Random Inscription", RANDOM, BOOKS),
        WORLD("World", LIBRARIANS, STRUCTURE_LOOT);

        public final String title;
        public final List<Rule> rules;

        Section(String title, Rule... rules) {
            this.title = title;
            this.rules = List.of(rules);
        }
    }

    public static final String BASE = "baseLapisCost";
    public static final List<String> RANDOM_KEYS = List.of("randomTopLapisCost", "randomMiddleLapisCost", "randomBottomLapisCost");
    private static final List<Integer> RANDOM_DEFAULTS = List.of(4, 8, 16);
    private static volatile List<Integer> randomCosts = RANDOM_DEFAULTS;
    private static volatile int base = 1;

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

    public static int base() { return base; }

    public static List<Integer> randomCosts() { return randomCosts; }

    public static int minimumCost(String key) {
        return BASE.equals(key) ? 1 : 0;
    }

    // Menu data slots transmit signed shorts.
    private static int readCost(Properties properties, String key, int fallback) {
        String value = properties.getProperty(key);
        if (value == null) return fallback;
        try {
            int cost = Integer.parseInt(value.trim());
            if (cost >= minimumCost(key) && cost <= Short.MAX_VALUE) return cost;
        } catch (NumberFormatException ignored) {
            // Report malformed and out-of-range settings consistently.
        }
        Inscribed.LOGGER.warn("Invalid value for {}, using {}", key, fallback);
        return fallback;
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
        base = readCost(properties, BASE, 1);
        randomCosts = java.util.stream.IntStream.range(0, RANDOM_KEYS.size())
                .mapToObj(i -> readCost(properties, RANDOM_KEYS.get(i), RANDOM_DEFAULTS.get(i))).toList();
        boolean rewrite = !properties.containsKey(BASE) || !properties.keySet().containsAll(RANDOM_KEYS)
                || properties.containsKey("enableProgressiveLapisCosts")
                || properties.containsKey("minimumTreasureLapisCost");
        for (Rule rule : values()) {
            String raw = properties.getProperty(rule.key);
            if (raw == null) rewrite = true;
            else if (!raw.trim().equalsIgnoreCase("true") && !raw.trim().equalsIgnoreCase("false")) {
                Inscribed.LOGGER.warn("Invalid value for {}, using {}", rule.key, rule.initial);
                raw = null;
            }
            if (raw == null ? rule.initial : Boolean.parseBoolean(raw.trim())) flags |= rule.bit;
        }
        settings = flags;
        if (readable && rewrite) save(flags);
    }

    public static boolean save(int flags) {
        return save(flags, base);
    }

    public static boolean save(int flags, int lapisPerLevel) {
        return save(flags, lapisPerLevel, randomCosts);
    }

    public static boolean save(int flags, int lapisPerLevel, List<Integer> prices) {
        prices = List.copyOf(prices);
        if (lapisPerLevel < 1 || lapisPerLevel > Short.MAX_VALUE || prices.size() != RANDOM_KEYS.size()
                || prices.stream().anyMatch(cost -> cost < 0 || cost > Short.MAX_VALUE))
            return false;
        try {
            Files.createDirectories(file.getParent());
            Path temp = Files.createTempFile(file.getParent(), "inscribed", ".tmp");
            try {
                var text = new StringBuilder("# Inscribed - Restart after editing this file.\n");
                for (Section section : Section.values()) {
                    text.append("\n# ").append(section.title).append("\n");
                    for (Rule rule : section.rules) {
                        text.append(rule.key).append('=').append(rule.enabled(flags)).append('\n');
                    }
                    if (section == Section.MANUAL_INSCRIPTION) {
                        text.append(BASE).append('=').append(lapisPerLevel).append('\n');
                    } else if (section == Section.RANDOM_INSCRIPTION) {
                        for (int i = 0; i < prices.size(); i++) {
                            text.append(RANDOM_KEYS.get(i)).append('=').append(prices.get(i)).append('\n');
                        }
                    }
                }
                Files.writeString(temp, text);
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temp);
            }
            base = lapisPerLevel;
            randomCosts = prices;
            settings = flags;
            return true;
        } catch (IOException e) {
            Inscribed.LOGGER.error("Cannot write {}", file, e);
            return false;
        }
    }
}
