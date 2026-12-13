package net.badgersmc.enthusiahub.module.modules.hotbar.items;

import net.badgersmc.enthusiahub.action.actions.ProxyAction;
import net.badgersmc.enthusiahub.module.modules.hotbar.HotbarItem;
import net.badgersmc.enthusiahub.module.modules.hotbar.HotbarManager;
import net.badgersmc.enthusiahub.module.modules.hotbar.SurvivalEntrySettings;
import net.badgersmc.enthusiahub.module.modules.world.BuildMode;
import net.badgersmc.enthusiahub.config.ConfigType;
import net.badgersmc.enthusiahub.utility.TextUtil;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.NamespacedKey;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

public final class StartSurvivalItem extends HotbarItem {
    // The existing greeting runs at tick 3 and its title lasts 20 + 40 + 20 ticks.
    private static final long WELCOME_DELAY_TICKS = 90L;
    // Keep absent-list behavior identical to the packaged YAML. A parity test prevents drift
    // without reading and parsing a resource on the server thread when a player joins.
    private static final List<String> DEFAULT_WELCOME = List.of(
            "<dark_gray>[ </dark_gray><gradient:#ffd36a:#f6a531>ᴇɴᴛʜᴜsɪᴀ</gradient><dark_gray> ]</dark_gray> <#f0ebe0>Welcome to the network.</#f0ebe0>",
            "<#f0ebe0>Use </#f0ebe0><#ffc354>Start Survival</#ffc354><#f0ebe0> to join the SMP.</#f0ebe0>");
    private final SurvivalEntrySettings settings;
    // One server-thread task per first join. Never treat a reconnect as the same session.
    private final Map<Player, PendingWelcome> pending = new IdentityHashMap<>();

    public StartSurvivalItem(HotbarManager manager, ItemStack item, SurvivalEntrySettings settings) {
        super(manager, item, settings.slot(), "START_SURVIVAL");
        this.settings = settings;
        setAllowMovement(true);
    }

    @Override
    public void giveItem(Player player) {
        if (getHotbarManager().inDisabledWorld(player.getLocation())
                || BuildMode.getInstance().isPresent(player.getUniqueId())) return;
        ItemStack existing = player.getInventory().getItem(getSlot());
        if (existing != null && existing.getType() != Material.AIR
                && existing.getType() != Material.CAVE_AIR && existing.getType() != Material.VOID_AIR
                && !owned(existing)) return;
        super.giveItem(player);
    }

    @Override
    @EventHandler(priority = EventPriority.HIGHEST)
    public void hotbarPlayerJoin(PlayerJoinEvent event) {
        super.hotbarPlayerJoin(event);
        Player player = event.getPlayer();
        if (settings.selectOnJoin() && !BuildMode.getInstance().isPresent(player.getUniqueId())
                && !getHotbarManager().inDisabledWorld(player.getLocation())
                && owned(player.getInventory().getItem(getSlot()))) {
            player.getInventory().setHeldItemSlot(getSlot());
        }
        if (pending.containsKey(player) || welcomeLines(player).isEmpty()) return;
        var welcome = new PendingWelcome(player);
        welcome.task = getPlugin().getServer().getScheduler().runTaskLater(getPlugin(), welcome, WELCOME_DELAY_TICKS);
        pending.put(player, welcome);
    }

    private List<String> welcomeLines(Player player) {
        if (!player.isOnline() || player.hasPlayedBefore()
                || BuildMode.getInstance().isPresent(player.getUniqueId())
                || getHotbarManager().inDisabledWorld(player.getLocation())
                || !owned(player.getInventory().getItem(getSlot()))) return List.of();
        var config = getHotbarManager().getConfig(ConfigType.SETTINGS);
        if (config == null || !config.getBoolean("start_survival.welcome.enabled", false)
                || !settings.equals(SurvivalEntrySettings.read(config))) return List.of();
        var messages = config.contains("start_survival.welcome.messages")
                ? config.getStringList("start_survival.welcome.messages")
                : DEFAULT_WELCOME;
        return messages.stream().filter(line -> !line.isBlank()).toList();
    }

    private final class PendingWelcome implements Runnable {
        final Player player;
        final World world;
        BukkitTask task;

        PendingWelcome(Player player) {
            this.player = player;
            this.world = player.getWorld();
        }

        @Override
        public void run() {
            if (!pending.remove(player, this) || !getPlugin().isEnabled()
                    || getPlugin().getServer().getPlayer(player.getUniqueId()) != player
                    || player.getWorld() != world) return;
            for (String message : welcomeLines(player)) player.sendMessage(TextUtil.color(message));
        }
    }

    @EventHandler
    public void abandonOnQuit(PlayerQuitEvent event) {
        cancelWelcome(event.getPlayer());
    }

    @EventHandler
    public void abandonOnWorldChange(PlayerChangedWorldEvent event) {
        cancelWelcome(event.getPlayer());
    }

    private void cancelWelcome(Player player) {
        PendingWelcome welcome = pending.remove(player);
        if (welcome != null) welcome.task.cancel();
    }

    public void cancelPendingWelcomes() {
        pending.values().forEach(welcome -> welcome.task.cancel());
        pending.clear();
    }

    @Override
    protected void onInteract(Player player) {
        if (!player.isOnline() || BuildMode.getInstance().isPresent(player.getUniqueId())
                || getHotbarManager().inDisabledWorld(player.getLocation())) return;
        cancelWelcome(player);
        new ProxyAction().execute(getPlugin(), player, settings.server());
    }

    private boolean owned(ItemStack item) {
        return item != null && item.hasItemMeta() && "START_SURVIVAL".equals(item.getItemMeta()
                .getPersistentDataContainer().get(new NamespacedKey(getPlugin(), "hotbarItem"), PersistentDataType.STRING));
    }
}
