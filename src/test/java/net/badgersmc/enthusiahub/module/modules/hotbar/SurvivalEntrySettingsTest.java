package net.badgersmc.enthusiahub.module.modules.hotbar;

import static org.junit.jupiter.api.Assertions.*;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.badgersmc.enthusiahub.utility.TextUtil;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

final class SurvivalEntrySettingsTest {
    private YamlConfiguration config() {
        var yaml = new YamlConfiguration();
        yaml.set("start_survival.enabled", true);
        yaml.set("start_survival.server", "SMP");
        yaml.set("start_survival.slot", 4);
        return yaml;
    }

    @Test
    void stockItemMatchesMissingSectionFallbackAndRendersTheWebsitePalette() throws Exception {
        YamlConfiguration yaml;
        try (var input = getClass().getResourceAsStream("/config.yml")) {
            assertNotNull(input);
            yaml = YamlConfiguration.loadConfiguration(new InputStreamReader(input, StandardCharsets.UTF_8));
        }
        var configured = SurvivalEntrySettings.itemSection(yaml);
        var fallback = SurvivalEntrySettings.itemSection(new YamlConfiguration());
        assertEquals(configured.getValues(false), fallback.getValues(false));
        assertEquals("GRASS_BLOCK", fallback.getString("material"));
        assertEquals(1, fallback.getInt("amount"));
        assertEquals(rgb("ffcf1f") + "\u00a7lStart Survival " + rgb("ad914b") + "(Use item)",
                TextUtil.color(fallback.getString("display_name")));
        assertEquals(List.of(rgb("fff6e0") + "Find wilderness, build a home.",
                        rgb("fff6e0") + "Use this item to join the SMP."),
                fallback.getStringList("lore").stream().map(TextUtil::color).toList());
    }

    @Test
    void itemOverridesIncludingBlankNameOrLoreStayAuthoritative() {
        var yaml = config();
        var configured = yaml.createSection("start_survival.item");
        configured.set("material", "OAK_SAPLING");
        configured.set("display_name", "&fCustom name");
        configured.set("lore", List.of("&8Custom lore", ""));
        assertSame(configured, SurvivalEntrySettings.itemSection(yaml));
        assertEquals("&fCustom name", configured.getString("display_name"));
        assertEquals(List.of("&8Custom lore", ""), configured.getStringList("lore"));

        configured.set("display_name", "");
        configured.set("lore", List.of());
        assertSame(configured, SurvivalEntrySettings.itemSection(yaml));
        assertEquals("", configured.getString("display_name"));
        assertEquals(List.of(), configured.getStringList("lore"));
        assertEquals("OAK_SAPLING", configured.getString("material"));
    }

    private static String rgb(String hex) {
        return "\u00a7x" + hex.replaceAll("(.)", "\u00a7$1");
    }

    @Test
    void existingConfigurationsStayOffAndValidTargetIsPreserved() {
        assertNull(SurvivalEntrySettings.read(new YamlConfiguration()));
        var settings = SurvivalEntrySettings.read(config());
        assertEquals("SMP", settings.server());
        assertEquals(4, settings.slot());
        assertTrue(settings.selectOnJoin());
    }

    @Test
    void invalidTargetAndSlotCannotRegisterItem() {
        var yaml = config();
        for (String target : List.of("", "SMP other", "[PROXY] SMP")) {
            yaml.set("start_survival.server", target);
            assertNull(SurvivalEntrySettings.read(yaml));
        }
        yaml.set("start_survival.server", "SMP");
        yaml.set("start_survival.slot", 9);
        assertNull(SurvivalEntrySettings.read(yaml));
        yaml.set("start_survival.slot", -1);
        assertNull(SurvivalEntrySettings.read(yaml));
    }

    @Test
    void configuredSelectorAndEveryKnownSpecialItemReserveTheirSlot() {
        var yaml = config();
        yaml.set("custom_join_items.enabled", true);
        yaml.set("custom_join_items.items.server_selector.slot", 4);
        assertNull(SurvivalEntrySettings.read(yaml));
        yaml.set("custom_join_items.items.server_selector.slot", 0);
        assertNotNull(SurvivalEntrySettings.read(yaml));
        for (String feature : List.of("player_hider", "pvp_mode", "pvp_sword", "teleportation_bow")) {
            yaml.set(feature + ".enabled", true);
            yaml.set(feature + ".slot", 4);
            assertNull(SurvivalEntrySettings.read(yaml));
            yaml.set(feature + ".enabled", false);
        }
        yaml.set("teleportation_bow.enabled", true);
        yaml.set("teleportation_bow.arrow_slot", 4);
        assertNull(SurvivalEntrySettings.read(yaml));
    }
}
