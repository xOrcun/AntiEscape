package org.xorcun.antiescape.managers;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.json.simple.JSONObject;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * mStats: anonymous usage statistics, sent to AntiEscape's own statistics service.
 *
 * Sent every 30 minutes: an anonymous random server ID, plugin version, Minecraft version,
 * server software, online player count, OS name/arch, CPU core count and Java version.
 * No player names, UUIDs, IP addresses or chat are ever sent.
 *
 * Server owners can turn it off with "metrics.mstats: false" in config.yml.
 */
public class MStats {
    private static final String API_ENDPOINT = "https://mstats.moduvon.com/api/v1/submit.php";
    private static final int PLUGIN_ID = 1;
    private static final long INITIAL_DELAY_MINUTES = 5;
    private static final long INTERVAL_MINUTES = 30;
    private static final int TIMEOUT_MS = 10_000;

    private final JavaPlugin plugin;
    private final String serverId;
    private final ScheduledExecutorService scheduler;

    public MStats(JavaPlugin plugin) {
        this.plugin = plugin;
        this.serverId = loadOrCreateServerId();
        this.scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "AntiEscape-mStats");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleAtFixedRate(this::submitData, INITIAL_DELAY_MINUTES, INTERVAL_MINUTES, TimeUnit.MINUTES);
    }

    /** Stops the submit thread. Must be called from onDisable so reloads don't leave it running. */
    public void shutdown() {
        scheduler.shutdownNow();
    }

    // A random ID kept in data/mstats.yml. It identifies nothing about the server or its players;
    // it only lets the statistics service count each server once.
    private String loadOrCreateServerId() {
        File file = new File(plugin.getDataFolder(), "data/mstats.yml");
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        String id = yaml.getString("server-id");
        if (id == null || id.isEmpty()) {
            id = UUID.randomUUID().toString();
            yaml.options().header("Anonymous ID for AntiEscape usage statistics (mStats). Safe to delete.");
            yaml.set("server-id", id);
            try {
                yaml.save(file);
            } catch (IOException e) {
                plugin.getLogger().fine("Could not save mStats server ID: " + e.getMessage());
            }
        }
        return id;
    }

    @SuppressWarnings("unchecked")
    private void submitData() {
        try {
            // Bukkit API values are read on the main thread; the HTTP request stays on this thread.
            // Folia has no main thread; its online player list is safe to read from here
            int playerCount;
            if (org.xorcun.antiescape.util.Scheduler.isFolia()) {
                playerCount = Bukkit.getOnlinePlayers().size();
            } else {
                Callable<Integer> count = () -> Bukkit.getOnlinePlayers().size();
                Future<Integer> players = Bukkit.getScheduler().callSyncMethod(plugin, count);
                playerCount = players.get(30, TimeUnit.SECONDS);
            }

            JSONObject json = new JSONObject();
            json.put("plugin_id", PLUGIN_ID);
            json.put("server_hash", serverId);
            json.put("players_count", playerCount);
            json.put("version", plugin.getDescription().getVersion());
            json.put("mc_version", Bukkit.getBukkitVersion().split("-")[0]);
            json.put("software_name", Bukkit.getName());
            json.put("os", System.getProperty("os.name"));
            json.put("arch", System.getProperty("os.arch"));
            json.put("cores", Runtime.getRuntime().availableProcessors());
            json.put("java_version", System.getProperty("java.version"));

            HttpURLConnection con = (HttpURLConnection) new URL(API_ENDPOINT).openConnection();
            con.setRequestMethod("POST");
            con.setConnectTimeout(TIMEOUT_MS);
            con.setReadTimeout(TIMEOUT_MS);
            con.setRequestProperty("Content-Type", "application/json");
            con.setRequestProperty("User-Agent", "AntiEscape-mStats/" + plugin.getDescription().getVersion());
            con.setDoOutput(true);

            try (OutputStream os = con.getOutputStream()) {
                os.write(json.toJSONString().getBytes(StandardCharsets.UTF_8));
            }

            con.getResponseCode();
            con.disconnect();
        } catch (Exception e) {
            // Statistics must never disturb the server; failures are silent outside debug.
            plugin.getLogger().fine("mStats submit failed: " + e.getMessage());
        }
    }
}
