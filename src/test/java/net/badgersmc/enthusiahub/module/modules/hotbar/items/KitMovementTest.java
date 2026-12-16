package net.badgersmc.enthusiahub.module.modules.hotbar.items;

import net.badgersmc.enthusiahub.EnthusiaHubPlugin;
import net.badgersmc.enthusiahub.config.ConfigType;
import net.badgersmc.enthusiahub.module.modules.hotbar.HotbarManager;
import net.badgersmc.enthusiahub.module.modules.world.BuildMode;
import net.badgersmc.enthusiahub.config.Messages;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import java.util.UUID;
import static org.mockito.Mockito.*;

final class KitMovementTest {
    private final BukkitScheduler scheduler = mock(BukkitScheduler.class);
    private final Player player = mock(Player.class);
    private final PlayerInventory inventory = mock(PlayerInventory.class);
    private final HotbarManager manager = mock(HotbarManager.class);
    private final ItemStack sword = markedSword();
    private final YamlConfiguration config = new YamlConfiguration();
    private MockedStatic<BuildMode> build;
    private MockedStatic<Bukkit> bukkit;
    private PvPSwordItem kit;

    @BeforeEach void setUp() {
        bukkit = mockStatic(Bukkit.class);
        bukkit.when(Bukkit::getScheduler).thenReturn(scheduler);
        Messages.setConfiguration(new YamlConfiguration());
        build = mockStatic(BuildMode.class);
        build.when(BuildMode::getInstance).thenReturn(mock(BuildMode.class));
        var plugin = mock(EnthusiaHubPlugin.class);
        when(plugin.namespace()).thenReturn("enthusiahub");
        when(plugin.getName()).thenReturn("EnthusiaHub");
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getInventory()).thenReturn(inventory);
        when(player.isOnline()).thenReturn(true);
        when(inventory.getArmorContents()).thenReturn(new ItemStack[4]);
        when(inventory.getItem(2)).thenReturn(sword);
        when(manager.getPlugin()).thenReturn(plugin);
        config.set("pvp_sword.disable_inventory_movement", true);
        when(manager.getConfig(ConfigType.SETTINGS)).thenReturn(config);
        kit = new PvPSwordItem(manager, sword, 2, "PVP_SWORD");
        kit.setAllowMovement(true);
    }
    @AfterEach void closeMocks() {
        build.close();
        bukkit.close();
    }
    private ItemStack markedSword() {
        var stack = mock(ItemStack.class);
        var meta = mock(ItemMeta.class);
        var data = mock(PersistentDataContainer.class);
        when(stack.getType()).thenReturn(Material.IRON_SWORD);
        when(stack.getItemMeta()).thenReturn(meta);
        when(meta.getPersistentDataContainer()).thenReturn(data);
        when(data.get(any(), eq(PersistentDataType.STRING))).thenReturn("PVP_SWORD");
        return stack;
    }
    private PlayerDropItemEvent drop(ItemStack stack) {
        Item item = mock(Item.class);
        when(item.getItemStack()).thenReturn(stack);
        var drop = mock(PlayerDropItemEvent.class);
        when(drop.getItemDrop()).thenReturn(item);
        when(drop.getPlayer()).thenReturn(player);
        kit.onPlayerDropItem(drop);
        return drop;
    }
    @Test void lockedSwordStaysEvenBeforeOptInButOrdinaryItemsAreNotOwned() {
        verify(drop(sword)).setCancelled(true);
        var regular = mock(ItemStack.class);
        when(regular.getType()).thenReturn(Material.IRON_SWORD);
        verify(drop(regular), never()).setCancelled(anyBoolean());
    }
    @Test void numberKeyProtectsKitSlotNotAnUnrelatedSlot() {
        var click = mock(InventoryClickEvent.class);
        when(click.getWhoClicked()).thenReturn(player);
        when(click.getClick()).thenReturn(ClickType.NUMBER_KEY);
        when(click.getHotbarButton()).thenReturn(2);
        kit.onInventoryClick(click);
        verify(click).setCancelled(true);
        clearInvocations(click);
        when(click.getHotbarButton()).thenReturn(5);
        kit.onInventoryClick(click);
        verify(click, never()).setCancelled(anyBoolean());
    }
    @Test void handAndCursorSwapsCheckBothSources() {
        var swap = mock(PlayerSwapHandItemsEvent.class);
        when(swap.getPlayer()).thenReturn(player);
        when(swap.getOffHandItem()).thenReturn(sword);
        kit.onHandSwap(swap);
        verify(swap).setCancelled(true);
        var click = mock(InventoryClickEvent.class);
        when(click.getWhoClicked()).thenReturn(player);
        when(click.getClick()).thenReturn(ClickType.SWAP_OFFHAND);
        when(inventory.getItemInOffHand()).thenReturn(sword);
        kit.onInventoryClick(click);
        verify(click).setCancelled(true);
        var drag = mock(org.bukkit.event.inventory.InventoryDragEvent.class);
        when(drag.getWhoClicked()).thenReturn(player);
        when(drag.getOldCursor()).thenReturn(sword);
        kit.onKitDrag(drag);
        verify(drag).setCancelled(true);
    }

    @Test void buildModeBypassesKitLock() {
        when(BuildMode.getInstance().isPresent(player.getUniqueId())).thenReturn(true);
        verify(drop(sword), never()).setCancelled(anyBoolean());
    }

    private void finishCountdown() {
        config.set("pvp_sword.countdown.duration", 0);
        config.set("pvp_sword.countdown.sound.enabled", false);
        config.set("pvp_sword.armor.random_trim", false);
        var ready = new java.util.concurrent.atomic.AtomicReference<Runnable>();
        when(scheduler.runTaskTimer(any(org.bukkit.plugin.Plugin.class), any(Runnable.class), eq(0L), eq(20L)))
                .thenAnswer(call -> {
                    ready.set(call.getArgument(1));
                    return mock(BukkitTask.class);
                });
        kit.onInteract(player);
        ready.get().run();
    }

    @Test void personalArmorBlocksActivationRatherThanBeingReplaced() {
        var original = mock(ItemStack.class);
        when(original.getType()).thenReturn(Material.LEATHER_BOOTS);
        when(inventory.getArmorContents()).thenReturn(new ItemStack[]{original, null, null, null});
        finishCountdown();
        org.junit.jupiter.api.Assertions.assertFalse(kit.isInPvPMode(player));
        verify(inventory, never()).setBoots(any());
    }

    @Test void markedArmorIsLockedAndRemovedFromDropsWithoutTouchingPersonalItems() {
        finishCountdown();
        org.junit.jupiter.api.Assertions.assertTrue(kit.isInPvPMode(player));
        var armor = mock(ItemStack.class);
        var meta = mock(ItemMeta.class);
        var data = mock(PersistentDataContainer.class);
        when(armor.getType()).thenReturn(Material.IRON_HELMET);
        when(armor.getItemMeta()).thenReturn(meta);
        when(meta.getPersistentDataContainer()).thenReturn(data);
        when(data.has(any(), eq(PersistentDataType.BYTE))).thenReturn(true);
        var own = mock(ItemStack.class);
        when(own.getType()).thenReturn(Material.IRON_BOOTS);
        verify(drop(armor)).setCancelled(true);
        verify(drop(own), never()).setCancelled(anyBoolean());
        var death = mock(PlayerDeathEvent.class);
        var drops = new java.util.ArrayList<>(java.util.List.of(armor, sword, own));
        when(death.getEntity()).thenReturn(player);
        when(death.getDrops()).thenReturn(drops);
        when(death.getKeepInventory()).thenReturn(true);
        when(inventory.getHelmet()).thenReturn(armor);
        when(inventory.getBoots()).thenReturn(own);
        kit.onKitDrops(death);
        org.junit.jupiter.api.Assertions.assertEquals(java.util.List.of(own), drops);
        org.junit.jupiter.api.Assertions.assertTrue(kit.isInPvPMode(player), "death effects must see membership");
        kit.onPlayerDeath(death);
        org.junit.jupiter.api.Assertions.assertFalse(kit.isInPvPMode(player));
        verify(inventory).setHelmet(null);
        verify(inventory, never()).setBoots(null);
    }

    @Test void dropProtectionHonorsConfiguredOptOutAndWorldScope() {
        when(manager.inDisabledWorld(nullable(org.bukkit.Location.class))).thenReturn(true);
        verify(drop(sword), never()).setCancelled(anyBoolean());
        when(manager.inDisabledWorld(nullable(org.bukkit.Location.class))).thenReturn(false);
        config.set("pvp_sword.disable_inventory_movement", false);
        kit.setAllowMovement(false);
        verify(drop(sword), never()).setCancelled(anyBoolean());
    }
}
