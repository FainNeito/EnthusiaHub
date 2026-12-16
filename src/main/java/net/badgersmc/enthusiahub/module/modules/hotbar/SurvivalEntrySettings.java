package net.badgersmc.enthusiahub.module.modules.hotbar;

import java.util.List;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

/** Configuration validation; preserves all pre-existing hotbar reservations. */
public record SurvivalEntrySettings(int slot, String server, boolean selectOnJoin) {
    // Use the packaged appearance only when the entire item section is absent.
    // An administrator's explicit name/lore, including blanks, stays authoritative.
    static ConfigurationSection itemSection(FileConfiguration config) {
        var configured = config.getConfigurationSection("start_survival.item");
        if (configured != null) return configured;
        var fallback = new YamlConfiguration().createSection("item");
        fallback.set("material", "GRASS_BLOCK");
        fallback.set("amount", 1);
        fallback.set("display_name", "<#ffcf1f><bold>Start Survival </bold></#ffcf1f><#ad914b>(Use item)</#ad914b>");
        fallback.set("lore", List.of("<#fff6e0>Find wilderness, build a home.</#fff6e0>",
                "<#fff6e0>Use this item to join the SMP.</#fff6e0>"));
        return fallback;
    }

    public static SurvivalEntrySettings read(FileConfiguration config) {
        if (!config.getBoolean("start_survival.enabled", false)) return null;
        int slot = config.getInt("start_survival.slot", 4);
        String server = config.getString("start_survival.server", "").trim();
        if (slot < 0 || slot > 8 || !server.matches("[A-Za-z0-9_-]+")) return null;
        if (config.getBoolean("custom_join_items.enabled")) {
            var items = config.getConfigurationSection("custom_join_items.items");
            if (items != null) {
                for (String key : items.getKeys(false)) {
                    if (items.getInt(key + ".slot", -1) == slot) return null;
                }
            }
        }
        for (String feature : List.of("player_hider", "pvp_mode", "pvp_sword", "teleportation_bow")) {
            if (config.getBoolean(feature + ".enabled") && config.getInt(feature + ".slot", -1) == slot) return null;
        }
        if (config.getBoolean("teleportation_bow.enabled")
                && config.getInt("teleportation_bow.arrow_slot", -1) == slot) return null;
        return new SurvivalEntrySettings(slot, server, config.getBoolean("start_survival.select_on_join", true));
    }
}
