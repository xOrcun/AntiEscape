package org.xorcun.antiescape.integrations;

import org.xorcun.antiescape.util.Scheduler;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;
import org.xorcun.antiescape.AntiEscape;
import org.xorcun.antiescape.util.StaffAlerts;

import java.util.ArrayList;
import java.util.List;

/**
 * Listens to Grim / Vulcan flag events. When a player collects enough flags in a short time,
 * staff get a clickable "[Take into control]" alert and the player can be auto-flagged.
 * Does nothing for anti-cheats that aren't installed.
 */
public class AntiCheatHookManager implements Listener {

    private final AntiEscape plugin;
    private final FlagTracker tracker = new FlagTracker();
    private final List<AntiCheatProvider> hooked = new ArrayList<>();

    private boolean autoFlag;
    private String alertPermission;

    public AntiCheatHookManager(AntiEscape plugin) {
        this.plugin = plugin;
    }

    /** Reads the config and hooks every enabled anti-cheat that is installed. */
    public void start() {
        FileConfiguration config = plugin.getConfig();
        if (!config.getBoolean("anticheat-hooks.enabled", true)) return;

        tracker.configure(
                config.getInt("anticheat-hooks.threshold", 10),
                config.getInt("anticheat-hooks.time-window", 60),
                config.getInt("anticheat-hooks.alert-cooldown", 300),
                config.getStringList("anticheat-hooks.ignored-checks"));
        autoFlag = config.getBoolean("anticheat-hooks.auto-flag", true);
        alertPermission = config.getString("anticheat-hooks.alert-permission", "antiescape.general");

        for (AntiCheatProvider provider : AntiCheatProvider.ALL) {
            if (config.getBoolean("anticheat-hooks.providers." + provider.configKey, true)) {
                hook(provider);
            }
        }
        if (!hooked.isEmpty()) {
            Bukkit.getPluginManager().registerEvents(this, plugin);
        }
    }

    /** Unhooks everything (plugin disable or reload). */
    /** Names of the hooked anti-cheats, e.g. ["Grim"]. */
    public List<String> getHookedNames() {
        List<String> names = new ArrayList<>();
        for (AntiCheatProvider provider : hooked) names.add(provider.displayName);
        return names;
    }

    public void stop() {
        HandlerList.unregisterAll(this);
        for (AntiCheatProvider provider : hooked) provider.clearCache();
        hooked.clear();
        tracker.clear();
    }

    @SuppressWarnings("unchecked")
    private void hook(AntiCheatProvider provider) {
        Plugin acPlugin = Bukkit.getPluginManager().getPlugin(provider.pluginName);
        if (acPlugin == null || !acPlugin.isEnabled()) return;

        Class<? extends Event> eventClass;
        try {
            Class<?> raw = Class.forName(provider.eventClass, true, acPlugin.getClass().getClassLoader());
            if (!Event.class.isAssignableFrom(raw)) throw new ClassCastException(raw + " is not a Bukkit event");
            eventClass = (Class<? extends Event>) raw;
        } catch (Throwable e) {
            Bukkit.getConsoleSender().sendMessage("§8[§eAntiEscape§8] §c" + provider.displayName
                    + " is installed but its flag event could not be found (" + e.getMessage()
                    + "). This " + provider.displayName + " version is not supported yet.");
            return;
        }

        // MONITOR + ignoreCancelled: only flags the anti-cheat (and other plugins) let through count
        Bukkit.getPluginManager().registerEvent(eventClass, this, EventPriority.MONITOR,
                (listener, event) -> {
                    if (eventClass.isInstance(event)) onFlag(provider, event);
                }, plugin, true);
        hooked.add(provider);
        Bukkit.getConsoleSender().sendMessage("§8[§eAntiEscape§8] §aHooked into " + provider.displayName
                + " " + acPlugin.getDescription().getVersion() + " flag alerts.");
    }

    // May run off the main thread (Grim fires flags asynchronously)
    private void onFlag(AntiCheatProvider provider, Event event) {
        AntiCheatProvider.Flag flag;
        try {
            flag = provider.read(event);
        } catch (Throwable e) {
            plugin.debug("Could not read " + provider.displayName + " flag: " + e);
            return;
        }
        if (flag == null) return;

        FlagTracker.Alert alert = tracker.record(flag.playerId, flag.playerName,
                provider.displayName, flag.check, System.currentTimeMillis());
        if (alert == null) return;

        if (!Scheduler.isFolia() && Bukkit.isPrimaryThread()) {
            handleAlert(alert);
        } else {
            Player target = Bukkit.getPlayer(alert.playerId);
            if (target != null) Scheduler.runForEntity(target, () -> handleAlert(alert));
        }
    }

    private void handleAlert(FlagTracker.Alert alert) {
        if (!plugin.isEnabled()) return;
        Player target = Bukkit.getPlayer(alert.playerId);
        if (target == null) return; // left before the alert reached the main thread
        if (plugin.getControlStatusMap().containsKey(alert.playerId)) return; // already being interrogated
        if (plugin.getAdvancedSecurityManager().isWhitelisted(target.getName())) return;

        String seconds = String.valueOf(plugin.getConfig().getInt("anticheat-hooks.time-window", 60));
        String summary = alert.summary();
        plugin.debug("Anti-cheat alert: " + target.getName() + " - " + alert.count + " flags - " + summary);

        String line = plugin.getMessageFileManager().getLangMessage("anticheat-alert")
                .replace("%player%", target.getName())
                .replace("%count%", String.valueOf(alert.count))
                .replace("%seconds%", seconds)
                .replace("%checks%", summary);
        StaffAlerts.send(plugin, line, target.getName(), alertPermission);

        if (autoFlag && !plugin.getAdvancedSecurityManager().isFlagged(target.getName())) {
            String reason = plugin.getMessageFileManager().getLangMessageNoPrefix("anticheat-auto-flag-reason")
                    .replace("%count%", String.valueOf(alert.count))
                    .replace("%checks%", summary);
            plugin.getAdvancedSecurityManager().addFlag(target.getName(), reason, "AntiEscape");
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        tracker.forget(event.getPlayer().getUniqueId());
    }
}
