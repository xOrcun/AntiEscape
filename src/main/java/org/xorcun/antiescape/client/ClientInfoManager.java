package org.xorcun.antiescape.client;

import org.xorcun.antiescape.util.Scheduler;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRegisterChannelEvent;
import org.bukkit.plugin.messaging.PluginMessageListener;
import org.xorcun.antiescape.AntiEscape;
import org.xorcun.antiescape.util.StaffAlerts;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Remembers which client each player reports (the minecraft:brand string) and which plugin channels
 * it registers, and optionally alerts staff when they match the configured lists.
 * This is a hint for staff, not proof: clients choose what they report.
 */
public class ClientInfoManager implements Listener, PluginMessageListener {

    private static final String BRAND_CHANNEL = "minecraft:brand";

    private final AntiEscape plugin;
    private final Map<UUID, String> brands = new ConcurrentHashMap<>();
    private final Set<UUID> alerted = ConcurrentHashMap.newKeySet();
    private boolean running;
    private boolean brandChannelRegistered;
    private List<String> suspiciousBrands = Collections.emptyList();
    private List<String> suspiciousChannels = Collections.emptyList();
    private boolean alertOnJoin;
    private boolean autoFlag;

    public ClientInfoManager(AntiEscape plugin) {
        this.plugin = plugin;
    }

    public void start() {
        FileConfiguration config = plugin.getConfig();
        if (!config.getBoolean("client-detection.enabled", true)) return;
        alertOnJoin = config.getBoolean("client-detection.alert-on-join", true);
        autoFlag = config.getBoolean("client-detection.auto-flag", false);
        suspiciousBrands = config.getStringList("client-detection.suspicious-brands");
        suspiciousChannels = config.getStringList("client-detection.suspicious-channels");

        Bukkit.getPluginManager().registerEvents(this, plugin);
        try {
            Bukkit.getMessenger().registerIncomingPluginChannel(plugin, BRAND_CHANNEL, this);
            brandChannelRegistered = true;
        } catch (RuntimeException e) {
            // Some server versions reserve the channel; the Paper API fallback below still works there
            plugin.debug("Could not listen on " + BRAND_CHANNEL + ": " + e.getMessage());
        }
        running = true;
    }

    public void stop() {
        HandlerList.unregisterAll(this);
        if (brandChannelRegistered) {
            Bukkit.getMessenger().unregisterIncomingPluginChannel(plugin, BRAND_CHANNEL, this);
            brandChannelRegistered = false;
        }
        alerted.clear();
        running = false;
        // brands are kept: players stay online across a reload and won't resend their brand
    }

    /** The brand the player's client reported, or null if unknown (or detection is off). */
    public String getBrand(Player player) {
        if (!running) return null;
        String brand = brands.get(player.getUniqueId());
        if (brand == null) {
            brand = paperBrand(player);
            if (brand != null) brands.put(player.getUniqueId(), brand);
        }
        return brand;
    }

    /** The plugin channels the client registered, sorted. Empty if detection is off. */
    public List<String> getChannels(Player player) {
        if (!running) return Collections.emptyList();
        return new ArrayList<>(new TreeSet<>(player.getListeningPluginChannels()));
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        if (!BRAND_CHANNEL.equals(channel)) return;
        String brand = ClientMatcher.decodeBrand(message);
        if (brand == null) return;
        brands.put(player.getUniqueId(), brand);
        plugin.debug("Client brand of " + player.getName() + ": " + brand);
        scheduleCheck(player, 1L);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        // Give the client time to send its brand and channels (on newer versions they arrive before join)
        scheduleCheck(event.getPlayer(), 40L);
    }

    @EventHandler
    public void onRegisterChannel(PlayerRegisterChannelEvent event) {
        scheduleCheck(event.getPlayer(), 1L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        brands.remove(event.getPlayer().getUniqueId());
        alerted.remove(event.getPlayer().getUniqueId());
    }

    private void scheduleCheck(Player player, long delayTicks) {
        if (!alertOnJoin || (suspiciousBrands.isEmpty() && suspiciousChannels.isEmpty())) return;
        UUID id = player.getUniqueId();
        Scheduler.runForEntityLater(player, () -> check(id), delayTicks);
    }

    private void check(UUID id) {
        if (!running || alerted.contains(id)) return;
        Player player = Bukkit.getPlayer(id);
        if (player == null) return;
        if (plugin.getControlStatusMap().containsKey(id)) return;
        if (plugin.getAdvancedSecurityManager().isWhitelisted(player.getName())) return;

        String match = ClientMatcher.match(getBrand(player), player.getListeningPluginChannels(),
                suspiciousBrands, suspiciousChannels);
        if (match == null || !alerted.add(id)) return;

        plugin.debug("Suspicious client: " + player.getName() + " - " + match);
        String line = plugin.getMessageFileManager().getLangMessage("client-alert")
                .replace("%player%", player.getName())
                .replace("%match%", match);
        StaffAlerts.send(plugin, line, player.getName(),
                plugin.getConfigFileManager().getConfigMessage("permissions.general"));

        if (autoFlag && !plugin.getAdvancedSecurityManager().isFlagged(player.getName())) {
            String reason = plugin.getMessageFileManager().getLangMessageNoPrefix("client-auto-flag-reason")
                    .replace("%match%", match);
            plugin.getAdvancedSecurityManager().addFlag(player.getName(), reason, "AntiEscape");
        }
    }

    // Paper (and newer Spigot) keep the brand themselves; it is sent before join on 1.20.2+,
    // where our channel listener may not see it. Looked up by reflection to stay compatible.
    private static String paperBrand(Player player) {
        try {
            Method method = player.getClass().getMethod("getClientBrandName");
            Object value = method.invoke(player);
            return value instanceof String ? ClientMatcher.sanitize((String) value) : null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }
}
