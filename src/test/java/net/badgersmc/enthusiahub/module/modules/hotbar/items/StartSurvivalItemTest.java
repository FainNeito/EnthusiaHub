package net.badgersmc.enthusiahub.module.modules.hotbar.items;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.util.UUID;
import net.badgersmc.enthusiahub.EnthusiaHubPlugin;
import net.badgersmc.enthusiahub.module.modules.hotbar.HotbarManager;
import net.badgersmc.enthusiahub.module.modules.hotbar.SurvivalEntrySettings;
import net.badgersmc.enthusiahub.module.modules.world.BuildMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.configuration.file.YamlConfiguration;
import net.badgersmc.enthusiahub.config.ConfigType;
import org.bukkit.event.player.PlayerJoinEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import net.badgersmc.enthusiahub.utility.TextUtil;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

final class StartSurvivalItemTest {
    private static YamlConfiguration configuredEntry() {
        var config = new YamlConfiguration();
        config.set("start_survival.enabled", true);
        config.set("start_survival.server", "SMP");
        config.set("start_survival.welcome.enabled", true);
        return config;
    }

    @ParameterizedTest
    @ValueSource(strings = {"custom", "stock", "missing"})
    void firstJoinWelcomeRequiresAnActualOwnedEntryAndPreservesJoinSelection(String copy) throws Exception {
        try (var mode = mockStatic(BuildMode.class)) {
            var buildMode = mock(BuildMode.class);
            mode.when(BuildMode::getInstance).thenReturn(buildMode);
            var plugin = mock(EnthusiaHubPlugin.class);
            when(plugin.namespace()).thenReturn("enthusiahub");
            var manager = mock(HotbarManager.class);
            when(manager.getPlugin()).thenReturn(plugin);
            var config = configuredEntry();
            var custom = java.util.List.of("&bAdmin greeting", "&7Their next step", "One more note");
            var stock = stockWelcome();
            if (copy.equals("stock")) config.set("start_survival.welcome.messages", stock);
            if (copy.equals("custom")) config.set("start_survival.welcome.messages", custom);
            var server = mock(org.bukkit.Server.class);
            var scheduler = mock(org.bukkit.scheduler.BukkitScheduler.class);
            var scheduled = mock(org.bukkit.scheduler.BukkitTask.class);
            when(plugin.getServer()).thenReturn(server);
            when(plugin.isEnabled()).thenReturn(true);
            when(server.getScheduler()).thenReturn(scheduler);
            when(scheduler.runTaskLater(eq(plugin), any(Runnable.class), eq(90L))).thenReturn(scheduled);
            when(manager.getConfig(ConfigType.SETTINGS)).thenReturn(config);
            var template = mock(ItemStack.class);
            var meta = mock(ItemMeta.class);
            var data = mock(PersistentDataContainer.class);
            when(template.getItemMeta()).thenReturn(meta);
            when(template.hasItemMeta()).thenReturn(true);
            when(template.clone()).thenReturn(template);
            when(meta.getPersistentDataContainer()).thenReturn(data);
            when(data.get(any(org.bukkit.NamespacedKey.class), eq(PersistentDataType.STRING))).thenReturn("START_SURVIVAL");
            var player = mock(Player.class);
            when(player.getUniqueId()).thenReturn(UUID.randomUUID());
            when(player.isOnline()).thenReturn(true);
            var inventory = mock(PlayerInventory.class);
            when(player.getInventory()).thenReturn(inventory);
            var current = new java.util.concurrent.atomic.AtomicReference<ItemStack>();
            when(inventory.getItem(4)).thenAnswer(call -> current.get());
            doAnswer(call -> { current.set(call.getArgument(1)); return null; }).when(inventory).setItem(eq(4), any(ItemStack.class));
            var entry = new StartSurvivalItem(manager, template, new SurvivalEntrySettings(4, "SMP", true));
            var event = mock(PlayerJoinEvent.class);
            when(event.getPlayer()).thenReturn(player);

            entry.hotbarPlayerJoin(event);
            verify(player, never()).sendMessage(anyString());
            verify(inventory).setHeldItemSlot(4);
            when(server.getPlayer(player.getUniqueId())).thenReturn(player);
            var delivery = ArgumentCaptor.forClass(Runnable.class);
            verify(scheduler).runTaskLater(eq(plugin), delivery.capture(), eq(90L));
            delivery.getValue().run();
            delivery.getValue().run(); // A stale scheduler callback must be harmless.
            var expected = copy.equals("custom") ? custom : stock;
            var notices = ArgumentCaptor.forClass(String.class);
            verify(player, times(expected.size())).sendMessage(notices.capture());
            assertEquals(expected.stream().map(TextUtil::color).toList(), notices.getAllValues());
            clearInvocations(player);
            when(player.hasPlayedBefore()).thenReturn(true);
            entry.hotbarPlayerJoin(event);
            verify(player, never()).sendMessage(anyString());
            when(player.hasPlayedBefore()).thenReturn(false);
            config.set("start_survival.welcome.enabled", false);
            entry.hotbarPlayerJoin(event);
            verify(player, never()).sendMessage(anyString());
            config.set("start_survival.welcome.enabled", true);
            config.set("start_survival.welcome.messages", java.util.List.of());
            entry.hotbarPlayerJoin(event);
            verify(player, never()).sendMessage(anyString());
            verify(scheduler, times(1)).runTaskLater(eq(plugin), any(Runnable.class), anyLong());
        }
    }

    private static java.util.List<String> stockWelcome() throws Exception {
        try (var input = StartSurvivalItem.class.getResourceAsStream("/config.yml")) {
            assertNotNull(input);
            var yaml = YamlConfiguration.loadConfiguration(
                    new java.io.InputStreamReader(input, java.nio.charset.StandardCharsets.UTF_8));
            assertFalse(yaml.getBoolean("start_survival.enabled", true));
            assertFalse(yaml.getBoolean("start_survival.welcome.enabled", true));
            assertEquals("", yaml.getString("start_survival.server"));
            return yaml.getStringList("start_survival.welcome.messages");
        }
    }

    @Test
    void stockBadgeAndActionRenderWithoutMarkupOrExternalFont() throws Exception {
        var lines = stockWelcome().stream().map(TextUtil::color).toList();
        assertEquals(2, lines.size());
        var rendered = lines.stream().map(LegacyComponentSerializer.legacySection()::deserialize)
                .map(PlainTextComponentSerializer.plainText()::serialize).toList();
        assertEquals(java.util.List.of("[ ᴇɴᴛʜᴜsɪᴀ ] Welcome to Enthusia!", "Use Start Survival to join the SMP."), rendered);
        assertTrue(rendered.get(1).codePoints().allMatch(c -> c >= 32 && c < 127));
        for (String line : rendered) {
            assertTrue(line.codePoints().noneMatch(c -> Character.getType(c) == Character.PRIVATE_USE));
        }
        assertTrue(lines.get(0).startsWith(colorCode("c0261d") + "[ "));
        assertTrue(lines.get(0).contains(colorCode("c0261d") + " ]"));
        for (String hex : java.util.List.of("f2d887", "edc330", "fff6e0")) {
            assertTrue(lines.get(0).toLowerCase(java.util.Locale.ROOT).contains(colorCode(hex)), hex);
        }
        String action = lines.get(1).toLowerCase(java.util.Locale.ROOT);
        assertEquals(colorCode("fff6e0") + "use " + colorCode("ffcf1f") + "start survival"
                + colorCode("fff6e0") + " to join the smp.", action);
    }

    private static String colorCode(String hex) {
        return "\u00a7x" + hex.replaceAll("(.)", "\u00a7$1");
    }

    @Test
    void welcomeFailsClosedForUnusableEntryAndNeverRunsOnItemRegrant() {
        try (var mode = mockStatic(BuildMode.class)) {
            var buildMode = mock(BuildMode.class);
            mode.when(BuildMode::getInstance).thenReturn(buildMode);
            var plugin = mock(EnthusiaHubPlugin.class);
            when(plugin.namespace()).thenReturn("enthusiahub");
            var manager = mock(HotbarManager.class);
            when(manager.getPlugin()).thenReturn(plugin);
            var config = configuredEntry();
            when(manager.getConfig(ConfigType.SETTINGS)).thenReturn(config);
            var template = mock(ItemStack.class);
            when(template.clone()).thenReturn(template);
            var meta = mock(ItemMeta.class);
            var data = mock(PersistentDataContainer.class);
            when(template.getItemMeta()).thenReturn(meta);
            when(template.hasItemMeta()).thenReturn(true);
            when(meta.getPersistentDataContainer()).thenReturn(data);
            when(data.get(any(org.bukkit.NamespacedKey.class), eq(PersistentDataType.STRING))).thenReturn("START_SURVIVAL");
            var player = mock(Player.class);
            when(player.getUniqueId()).thenReturn(UUID.randomUUID());
            when(player.isOnline()).thenReturn(true);
            var inventory = mock(PlayerInventory.class);
            when(player.getInventory()).thenReturn(inventory);
            var existing = mock(ItemStack.class);
            when(existing.getType()).thenReturn(Material.DIAMOND);
            when(inventory.getItem(4)).thenReturn(existing);
            var entry = new StartSurvivalItem(manager, template, new SurvivalEntrySettings(4, "SMP", true));
            var event = mock(PlayerJoinEvent.class);
            when(event.getPlayer()).thenReturn(player);
            entry.hotbarPlayerJoin(event);
            // Keep an owned entry present so each later guard independently prevents chat.
            when(inventory.getItem(4)).thenReturn(template);
            when(template.getType()).thenReturn(Material.GRASS_BLOCK);
            when(buildMode.isPresent(player.getUniqueId())).thenReturn(true);
            entry.hotbarPlayerJoin(event);
            when(buildMode.isPresent(player.getUniqueId())).thenReturn(false);
            when(manager.inDisabledWorld((org.bukkit.Location) null)).thenReturn(true);
            entry.hotbarPlayerJoin(event);
            when(manager.inDisabledWorld((org.bukkit.Location) null)).thenReturn(false);
            when(player.isOnline()).thenReturn(false);
            entry.hotbarPlayerJoin(event);
            when(player.isOnline()).thenReturn(true);
            entry.giveItem(player);
            verify(player, never()).sendMessage(anyString());
        }
    }

    @Test
    void playerOwnedSlotIsPreservedAndEmptySlotReceivesEntry() {
        try (var mode = mockStatic(BuildMode.class)) {
            var buildMode = mock(BuildMode.class);
            mode.when(BuildMode::getInstance).thenReturn(buildMode);
            var plugin = mock(EnthusiaHubPlugin.class);
            when(plugin.namespace()).thenReturn("enthusiahub");
            var manager = mock(HotbarManager.class);
            when(manager.getPlugin()).thenReturn(plugin);
            var template = mock(ItemStack.class);
            var meta = mock(ItemMeta.class);
            when(template.getItemMeta()).thenReturn(meta);
            when(meta.getPersistentDataContainer()).thenReturn(mock(PersistentDataContainer.class));
            when(template.clone()).thenReturn(template);
            var player = mock(Player.class);
            when(player.getUniqueId()).thenReturn(UUID.randomUUID());
            var inventory = mock(PlayerInventory.class);
            when(player.getInventory()).thenReturn(inventory);
            var existing = mock(ItemStack.class);
            when(existing.getType()).thenReturn(Material.DIAMOND);
            when(inventory.getItem(4)).thenReturn(existing);
            var item = new StartSurvivalItem(manager, template, new SurvivalEntrySettings(4, "SMP", true));
            item.giveItem(player);
            verify(inventory, never()).setItem(anyInt(), any(ItemStack.class));
            when(inventory.getItem(4)).thenReturn(null);
            item.giveItem(player);
            verify(inventory).setItem(4, template);
            when(buildMode.isPresent(player.getUniqueId())).thenReturn(true);
            item.giveItem(player);
            verify(inventory, times(1)).setItem(anyInt(), any(ItemStack.class));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"quit", "switch", "disable", "earlyUse", "offline", "newSession", "world",
            "build", "blocked", "replaced", "return", "optOut", "pluginStopped",
            "routeChanged", "entryDisabled", "slotConflict", "emptyCopy"})
    void pendingWelcomeCannotEscapeItsFirstJoin(String change) {
        try (var mode = mockStatic(BuildMode.class)) {
            var build = mock(BuildMode.class);
            mode.when(BuildMode::getInstance).thenReturn(build);
            var plugin = mock(EnthusiaHubPlugin.class);
            var server = mock(org.bukkit.Server.class);
            var scheduler = mock(org.bukkit.scheduler.BukkitScheduler.class);
            var task = mock(org.bukkit.scheduler.BukkitTask.class);
            var delivery = ArgumentCaptor.forClass(Runnable.class);
            when(plugin.namespace()).thenReturn("enthusiahub");
            when(plugin.getServer()).thenReturn(server);
            when(plugin.isEnabled()).thenReturn(true);
            when(server.getScheduler()).thenReturn(scheduler);
            when(scheduler.runTaskLater(eq(plugin), delivery.capture(), eq(90L))).thenReturn(task);
            var manager = mock(HotbarManager.class);
            when(manager.getPlugin()).thenReturn(plugin);
            var config = configuredEntry();
            when(manager.getConfig(ConfigType.SETTINGS)).thenReturn(config);
            var player = mock(Player.class);
            var inventory = mock(PlayerInventory.class);
            UUID id = UUID.randomUUID();
            when(player.getName()).thenReturn("Pilot");
            when(player.getUniqueId()).thenReturn(id);
            when(player.isOnline()).thenReturn(true);
            when(player.getInventory()).thenReturn(inventory);
            when(server.getPlayer(id)).thenReturn(player);
            var item = mock(ItemStack.class);
            var meta = mock(ItemMeta.class);
            var data = mock(PersistentDataContainer.class);
            when(item.getType()).thenReturn(Material.GRASS_BLOCK);
            when(item.hasItemMeta()).thenReturn(true);
            when(item.clone()).thenReturn(item);
            when(item.getItemMeta()).thenReturn(meta);
            when(meta.getPersistentDataContainer()).thenReturn(data);
            when(data.get(any(org.bukkit.NamespacedKey.class), eq(PersistentDataType.STRING))).thenReturn("START_SURVIVAL");
            when(inventory.getItem(4)).thenReturn(item);
            var entry = new StartSurvivalItem(manager, item, new SurvivalEntrySettings(4, "SMP", true));
            var event = mock(PlayerJoinEvent.class);
            when(event.getPlayer()).thenReturn(player);
            entry.hotbarPlayerJoin(event);
            entry.hotbarPlayerJoin(event);
            assertEquals(1, delivery.getAllValues().size());
            verify(player, never()).sendMessage(anyString());
            switch (change) {
                case "quit" -> {
                    var quit = mock(org.bukkit.event.player.PlayerQuitEvent.class);
                    when(quit.getPlayer()).thenReturn(player);
                    entry.abandonOnQuit(quit);
                }
                case "switch" -> {
                    var move = mock(org.bukkit.event.player.PlayerChangedWorldEvent.class);
                    when(move.getPlayer()).thenReturn(player);
                    entry.abandonOnWorldChange(move);
                }
                case "disable" -> entry.cancelPendingWelcomes();
                case "earlyUse" -> {
                    entry.onInteract(player);
                    verify(player).sendPluginMessage(eq(plugin), eq("BungeeCord"), any(byte[].class));
                }
                case "offline" -> when(player.isOnline()).thenReturn(false);
                case "newSession" -> when(server.getPlayer(id)).thenReturn(mock(Player.class));
                case "world" -> when(player.getWorld()).thenReturn(mock(org.bukkit.World.class));
                case "build" -> when(build.isPresent(id)).thenReturn(true);
                case "blocked" -> when(manager.inDisabledWorld((org.bukkit.Location) null)).thenReturn(true);
                case "replaced" -> when(inventory.getItem(4)).thenReturn(null);
                case "return" -> when(player.hasPlayedBefore()).thenReturn(true);
                case "optOut" -> config.set("start_survival.welcome.enabled", false);
                case "routeChanged" -> config.set("start_survival.server", "OTHER");
                case "entryDisabled" -> config.set("start_survival.enabled", false);
                case "slotConflict" -> {
                    config.set("player_hider.enabled", true);
                    config.set("player_hider.slot", 4);
                }
                case "emptyCopy" -> config.set("start_survival.welcome.messages", java.util.List.of("  "));
                case "pluginStopped" -> when(plugin.isEnabled()).thenReturn(false);
                default -> fail(change);
            }
            if (java.util.Set.of("quit", "switch", "earlyUse", "disable").contains(change)) verify(task).cancel();
            delivery.getValue().run();
            verify(player, never()).sendMessage(anyString());
        }
    }

    @Test
    void interactionUsesExistingProxyWireFormatAndBuildDisabledWorldGates() throws Exception {
        try (var mode = mockStatic(BuildMode.class)) {
            var buildMode = mock(BuildMode.class);
            mode.when(BuildMode::getInstance).thenReturn(buildMode);
            var plugin = mock(EnthusiaHubPlugin.class);
            when(plugin.namespace()).thenReturn("enthusiahub");
            var manager = mock(HotbarManager.class);
            when(manager.getPlugin()).thenReturn(plugin);
            var template = mock(ItemStack.class);
            var player = mock(Player.class);
            UUID id = UUID.randomUUID();
            when(player.getUniqueId()).thenReturn(id);
            when(player.getName()).thenReturn("NewPlayer");
            when(player.isOnline()).thenReturn(true);
            var item = new StartSurvivalItem(manager, template, new SurvivalEntrySettings(4, "SMP", true));
            item.onInteract(player);
            var capture = ArgumentCaptor.forClass(byte[].class);
            verify(player).sendPluginMessage(eq(plugin), eq("BungeeCord"), capture.capture());
            try (var data = new DataInputStream(new ByteArrayInputStream(capture.getValue()))) {
                assertEquals("ConnectOther", data.readUTF());
                assertEquals("NewPlayer", data.readUTF());
                assertEquals("SMP", data.readUTF());
            }
            when(buildMode.isPresent(id)).thenReturn(true);
            item.onInteract(player);
            when(buildMode.isPresent(id)).thenReturn(false);
            when(manager.inDisabledWorld((org.bukkit.Location) null)).thenReturn(true);
            item.onInteract(player);
            verify(player, times(1)).sendPluginMessage(eq(plugin), eq("BungeeCord"), any(byte[].class));
        }
    }
}
