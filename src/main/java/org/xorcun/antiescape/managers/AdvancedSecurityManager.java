package org.xorcun.antiescape.managers;

import java.util.Locale;
import org.xorcun.antiescape.util.Scheduler;
import org.bukkit.BanList;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.xorcun.antiescape.AntiEscape;
import org.xorcun.antiescape.integrations.BanIntegration;
import org.xorcun.antiescape.api.event.PlayerFlaggedEvent;
import org.xorcun.antiescape.util.DurationUtil;
import org.json.simple.JSONObject;
import org.json.simple.parser.JSONParser;
import java.text.SimpleDateFormat;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class AdvancedSecurityManager {
    private final AntiEscape plugin;
    private final Map<String, List<String>> ipToPlayers;
    private final Map<String, String> playerToIP;
    private final Map<String, Integer> suspiciousActivityCount;
    private final Map<String, List<Long>> playerActions;
    private final Map<String, Boolean> vpnCache;
    private final Map<String, String> ipToCountry;
    private final Map<String, String> whitelist;
    private final Map<String, String> whitelistAdmins;

    // Watch flags — mark a suspicious (but not bannable) player; staff is alerted when they join
    private final Map<String, String> flags;        // lowercase name -> reason
    private final Map<String, String> flagAdmins;   // lowercase name -> admin who flagged
    private File flagsFile;
    private FileConfiguration flagsConfig;

    // Persistent IP history (survives restarts) — powers /control alts and ban-evasion detection
    private final Map<String, Set<String>> ipHistory;      // real IP -> player names ever seen on it
    private final Map<String, String> playerLastIp;        // lowercase name -> last known IP
    private final Map<String, UUID> playerUuids = new ConcurrentHashMap<>(); // lowercase name -> UUID (for LiteBans)
    private File ipHistoryFile;
    private FileConfiguration ipHistoryConfig;
    
    // Ban escalation tracking
    private final Map<String, Integer> violationCount;
    private final Map<String, String> lastBanDuration;
    
    private File whitelistFile;
    private FileConfiguration whitelistConfig;
    private final SimpleDateFormat dateFormat;

    // Cached configuration values
    private boolean securityEnabled;
    private boolean suspiciousActivityEnabled;
    private int suspiciousActivityTimeWindow;
    private int suspiciousActivityThreshold;
    private int autoBanMaxSuspicious;
    private boolean ipControlEnabled;
    private boolean vpnDetectionEnabled;
    private String ipLookupProvider;
    private String ipLookupApiKey;
    private boolean whitelistEnabled;

    public AdvancedSecurityManager(AntiEscape plugin) {
        this.plugin = plugin;
        this.ipToPlayers = new ConcurrentHashMap<>();
        this.playerToIP = new ConcurrentHashMap<>();
        this.suspiciousActivityCount = new ConcurrentHashMap<>();
        this.playerActions = new ConcurrentHashMap<>();
        this.vpnCache = new ConcurrentHashMap<>();
        this.ipToCountry = new ConcurrentHashMap<>();
        this.whitelist = new ConcurrentHashMap<>();
        this.whitelistAdmins = new ConcurrentHashMap<>();
        this.flags = new ConcurrentHashMap<>();
        this.flagAdmins = new ConcurrentHashMap<>();
        this.violationCount = new ConcurrentHashMap<>();
        this.lastBanDuration = new ConcurrentHashMap<>();
        this.ipHistory = new ConcurrentHashMap<>();
        this.playerLastIp = new ConcurrentHashMap<>();
        this.dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        initializeWhitelistFile();
        loadWhitelist();
        initializeFlagsFile();
        loadFlags();
        initializeIpHistoryFile();
        loadIpHistory();
        reloadConfig();
    }

    public void reloadConfig() {
        FileConfiguration config = plugin.getConfig();
        this.securityEnabled = config.getBoolean("advanced-security.enabled", true);
        this.suspiciousActivityEnabled = config.getBoolean("advanced-security.suspicious-activity.enabled", true);
        this.suspiciousActivityTimeWindow = config.getInt("advanced-security.suspicious-activity.time-window", 10) * 1000;
        this.suspiciousActivityThreshold = config.getInt("advanced-security.suspicious-activity.threshold", 5);
        this.autoBanMaxSuspicious = config.getInt("advanced-security.auto-ban.suspicious-activity", 5);
        this.ipControlEnabled = config.getBoolean("advanced-security.ip-control.enabled", true);
        this.vpnDetectionEnabled = config.getBoolean("advanced-security.vpn-detection.enabled", true);
        this.ipLookupProvider = config.getString("advanced-security.ip-lookup.provider", "ip-api").trim().toLowerCase(Locale.ROOT);
        // Older configs kept an (unused) key under vpn-detection; honour it as a fallback
        this.ipLookupApiKey = config.getString("advanced-security.ip-lookup.api-key",
                config.getString("advanced-security.vpn-detection.api-key", "")).trim();
        this.whitelistEnabled = config.getBoolean("advanced-security.whitelist.enabled", true);
    }

    private void initializeWhitelistFile() {
        whitelistFile = new File(plugin.getDataFolder(), "data/whitelist.yml");
        
        File parentDir = whitelistFile.getParentFile();
        if (parentDir != null && !parentDir.exists()) {
            parentDir.mkdirs();
        }
        
        if (!whitelistFile.exists()) {
            try {
                whitelistFile.createNewFile();
            } catch (IOException e) {
                plugin.debug("Whitelist file could not be created: " + e.getMessage());
            }
        }
        
        whitelistConfig = YamlConfiguration.loadConfiguration(whitelistFile);
    }

    /**
     * Map key for a player name. Minecraft names are ASCII, so a dotless "ı" can only come from files
     * that older versions wrote on a Turkish-locale server ("Irfan" lowercased to "ırfan"): read it as "i".
     */
    static String nameKey(String name) {
        return name.toLowerCase(Locale.ROOT).replace('ı', 'i');
    }

    private void loadWhitelist() {
        if (!plugin.getConfig().getBoolean("advanced-security.whitelist.enabled", true)) return;
        
        for (String playerName : whitelistConfig.getKeys(false)) {
            if (whitelistConfig.isConfigurationSection(playerName)) {
                boolean isWhitelisted = whitelistConfig.getBoolean(playerName + ".whitelist", false);
                if (isWhitelisted) {
                    whitelist.put(nameKey(playerName), "Whitelisted");

                    String admin = whitelistConfig.getString(playerName + ".admin", "Console");
                    whitelistAdmins.put(nameKey(playerName), admin);
                }
            } else {

                String reason = whitelistConfig.getString(playerName, "Whitelisted");
                whitelist.put(nameKey(playerName), reason);
                whitelistAdmins.put(nameKey(playerName), "Console");
            }
        }
        
        plugin.debug("Whitelist loaded: " + whitelist.size() + " players");
    }

    // Saves off the main thread while the plugin is running; falls back to a synchronous
    // save during shutdown, where scheduling a task throws IllegalPluginAccessException.
    private void saveAsync(Runnable task) {
        if (plugin.isEnabled()) {
            Scheduler.runAsync(task);
        } else {
            task.run();
        }
    }

    public void saveWhitelist() {
        if (!plugin.getConfig().getBoolean("advanced-security.whitelist.enabled", true)) return;
        
        for (Map.Entry<String, String> entry : whitelist.entrySet()) {
            String playerName = entry.getKey();
            

            whitelistConfig.set(playerName + ".whitelist", true);
            whitelistConfig.set(playerName + ".date", dateFormat.format(new Date()));
            

            String admin = whitelistAdmins.getOrDefault(playerName, "Console");
            whitelistConfig.set(playerName + ".admin", admin);
        }
        
        saveAsync(() -> {
            try {
                whitelistConfig.save(whitelistFile);
            } catch (IOException e) {
                plugin.debug("Whitelist file could not be saved: " + e.getMessage());
            }
        });
    }

    public void onPlayerJoin(Player player) {
        if (!plugin.getConfig().getBoolean("advanced-security.enabled", true)) return;
        
        String playerName = player.getName();
        String ipAddress = player.getAddress().getAddress().getHostAddress();
        

        playerToIP.put(playerName, ipAddress);


        ipToPlayers.computeIfAbsent(ipAddress, k -> new ArrayList<>()).add(playerName);

        // Ban-evasion check runs against PRIOR history, before this join is recorded
        checkBanEvasion(player, ipAddress);
        recordIpHistory(playerName, player.getUniqueId(), ipAddress);
        checkFlagged(player);

        if (isWhitelisted(playerName)) {
            return;
        }


        if (plugin.getConfig().getBoolean("advanced-security.ip-control.check-on-join", true)) {
            checkIPAddress(player, ipAddress);
        }

        // Single async geo lookup handles both VPN/proxy and country blocking
        checkGeoAsync(player, ipAddress);


        suspiciousActivityCount.put(playerName, 0);
        playerActions.put(playerName, new ArrayList<>());
        
        plugin.debug("Security check completed: " + playerName);
    }

    public void onPlayerQuit(Player player) {
        String playerName = player.getName();
        String ipAddress = playerToIP.get(playerName);
        
        if (ipAddress != null) {

            List<String> players = ipToPlayers.get(ipAddress);
            if (players != null) {
                players.remove(playerName);
                if (players.isEmpty()) {
                    ipToPlayers.remove(ipAddress);
                }
            }
        }
        

        playerToIP.remove(playerName);
        suspiciousActivityCount.remove(playerName);
        playerActions.remove(playerName);
    }

    public void onPlayerAction(Player player, String actionType) {
        if (!securityEnabled || !suspiciousActivityEnabled) return;
        
        final String playerName = player.getName();
        if (isWhitelisted(playerName)) return;

        // Check if the specific action type detection is enabled
        final String configKey = "advanced-security.suspicious-activity.rapid-" + actionType;
        if (!plugin.getConfig().getBoolean(configKey, true)) return;

        Scheduler.runAsync(() -> {
            long currentTime = System.currentTimeMillis();
            
            List<Long> actions = playerActions.computeIfAbsent(playerName, k -> new ArrayList<>());
            
            synchronized (actions) {
                actions.add(currentTime);
                actions.removeIf(time -> currentTime - time > suspiciousActivityTimeWindow);
                
                if (actions.size() >= suspiciousActivityThreshold) {
                    final int finalSize = actions.size();
                    Scheduler.runForEntity(player, () -> handleSuspiciousActivity(player, actionType, finalSize));
                    actions.clear();
                }
            }
        });
    }

    private void checkIPAddress(Player player, String ipAddress) {
        if (!ipControlEnabled) return;
        

        List<String> playersOnIP = ipToPlayers.get(ipAddress);
        int maxAccountsPerIP = plugin.getConfig().getInt("advanced-security.ip-control.max-accounts-per-ip", 3);
        
        if (playersOnIP != null && playersOnIP.size() > maxAccountsPerIP) {
            handleSecurityViolation(player, "Too many accounts per IP: " + playersOnIP.size());
        }
        // Country blocking is handled by checkGeoAsync() (needs the async geo lookup result)
    }

    // Single async lookup that resolves both proxy/VPN status and country code for an IP,
    // caches them, then applies VPN detection and country blocking on the main thread.
    private void checkGeoAsync(Player player, String ipAddress) {
        List<String> blockedCountries = plugin.getConfig().getStringList("advanced-security.ip-control.blocked-countries");
        List<String> allowedCountries = plugin.getConfig().getStringList("advanced-security.ip-control.allowed-countries");
        boolean needCountry = !blockedCountries.isEmpty() || !allowedCountries.isEmpty();

        if (!vpnDetectionEnabled && !needCountry) return;
        if ("none".equals(ipLookupProvider)) return; // server owner chose not to send IPs anywhere
        if (isLocalAddress(ipAddress)) return; // never lookup/ban LAN or loopback addresses

        // Serve from cache when possible (avoids the 45 req/min free-tier limit)
        if (vpnCache.containsKey(ipAddress) && (!needCountry || ipToCountry.containsKey(ipAddress))) {
            applyGeoResult(player, ipAddress, vpnCache.get(ipAddress), ipToCountry.get(ipAddress),
                    blockedCountries, allowedCountries);
            return;
        }

        Scheduler.runAsync(() -> {
            IpInfo info = fetchIpInfo(ipAddress);
            final boolean proxy = info != null && info.proxy;
            final String country = info != null ? info.country : null;
            if (info != null) {
                vpnCache.put(ipAddress, proxy);
                if (country != null) ipToCountry.put(ipAddress, country);
            }
            Scheduler.runForEntity(player, () ->
                    applyGeoResult(player, ipAddress, proxy, country, blockedCountries, allowedCountries));
        });
    }

    private void applyGeoResult(Player player, String ipAddress, boolean proxy, String country,
                                List<String> blockedCountries, List<String> allowedCountries) {
        if (player == null || !player.isOnline() || isWhitelisted(player.getName())) return;

        if (vpnDetectionEnabled && proxy) {
            handleVPNDetection(player, ipAddress);
        }

        if (country != null && !country.isEmpty()) {
            String cc = country.toUpperCase(Locale.ROOT);
            boolean blocked = containsIgnoreCase(blockedCountries, cc);
            boolean notAllowed = !allowedCountries.isEmpty() && !containsIgnoreCase(allowedCountries, cc);
            if (blocked || notAllowed) {
                if (plugin.getConfig().getBoolean("advanced-security.security-logging.log-ip-changes", true)) {
                    plugin.debug("Blocked country connection: " + player.getName() + " - " + cc + " (IP: " + ipAddress + ")");
                }
                handleSecurityViolation(player, "Connection from blocked country: " + cc);
            }
        }
    }

    // Resolves proxy/VPN status and country code for an IP with the configured provider.
    // Returns null when the lookup fails, so callers never ban on a failed lookup.
    private IpInfo fetchIpInfo(String ipAddress) {
        try {
            if ("proxycheck".equals(ipLookupProvider)) return fetchFromProxyCheck(ipAddress);
            if ("ip-api".equals(ipLookupProvider)) return fetchFromIpApi(ipAddress);
            plugin.debug("Unknown ip-lookup provider '" + ipLookupProvider + "' (use ip-api, proxycheck or none)");
            return null;
        } catch (Exception e) {
            plugin.debug("IP info lookup error for " + ipAddress + ": " + e.getMessage());
            return null;
        }
    }

    // ip-api.com: free, no key, HTTP only, 45 req/min, non-commercial use only.
    // Results are cached per IP so joins rarely hit the limit.
    private IpInfo fetchFromIpApi(String ipAddress) throws Exception {
        JSONObject json = getJson("http://ip-api.com/json/" + ipAddress + "?fields=status,countryCode,proxy,hosting");
        if (json == null || !"success".equals(json.get("status"))) return null;

        boolean proxy = Boolean.TRUE.equals(json.get("proxy")) || Boolean.TRUE.equals(json.get("hosting"));
        return new IpInfo(proxy, (String) json.get("countryCode"));
    }

    // proxycheck.io: HTTPS, commercial use allowed; 100 lookups/day without a key, 1000/day with a free key.
    private IpInfo fetchFromProxyCheck(String ipAddress) throws Exception {
        String url = "https://proxycheck.io/v2/" + ipAddress + "?vpn=1&asn=1";
        if (!ipLookupApiKey.isEmpty()) url += "&key=" + java.net.URLEncoder.encode(ipLookupApiKey, "UTF-8");

        JSONObject json = getJson(url);
        if (json == null) return null;
        Object status = json.get("status");
        if (!"ok".equals(status) && !"warning".equals(status)) {
            plugin.debug("proxycheck.io lookup refused for " + ipAddress + ": " + json.get("message"));
            return null;
        }
        Object entry = json.get(ipAddress);
        if (!(entry instanceof JSONObject)) return null;
        JSONObject result = (JSONObject) entry;

        boolean proxy = "yes".equalsIgnoreCase(String.valueOf(result.get("proxy")));
        return new IpInfo(proxy, (String) result.get("isocode"));
    }

    private JSONObject getJson(String address) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        try {
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(10000);
            connection.setRequestProperty("User-Agent", "AntiEscape-Plugin");

            if (connection.getResponseCode() != 200) return null;

            StringBuilder sb = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), "UTF-8"))) {
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
            }
            Object parsed = new JSONParser().parse(sb.toString());
            return parsed instanceof JSONObject ? (JSONObject) parsed : null;
        } finally {
            connection.disconnect();
        }
    }

    private boolean isLocalAddress(String ip) {
        if (ip == null || ip.isEmpty()) return true;
        if (ip.equalsIgnoreCase("localhost") || ip.equals("127.0.0.1") || ip.equals("::1") || ip.startsWith("0:0:0:0")) return true;
        if (ip.startsWith("10.") || ip.startsWith("192.168.")) return true;
        if (ip.startsWith("172.")) {
            String[] parts = ip.split("\\.");
            if (parts.length > 1) {
                try {
                    int second = Integer.parseInt(parts[1]);
                    if (second >= 16 && second <= 31) return true;
                } catch (NumberFormatException ignored) {}
            }
        }
        // IPv6 unique-local (fc00::/7) and link-local (fe80::/10)
        return ip.startsWith("fc") || ip.startsWith("fd") || ip.startsWith("fe80");
    }

    private boolean containsIgnoreCase(List<String> list, String value) {
        for (String item : list) {
            if (item != null && item.equalsIgnoreCase(value)) return true;
        }
        return false;
    }

    private static class IpInfo {
        final boolean proxy;
        final String country;
        IpInfo(boolean proxy, String country) {
            this.proxy = proxy;
            this.country = country;
        }
    }

    private void handleVPNDetection(Player player, String ipAddress) {
        if (!vpnDetectionEnabled) return;
        
        String playerName = player.getName();
        

        if (plugin.getConfig().getBoolean("advanced-security.security-logging.log-vpn", true)) {
            plugin.debug("VPN detected: " + playerName + " - IP: " + ipAddress);
        }
        
        if (plugin.getConfig().getBoolean("advanced-security.vpn-detection.warn-vpn", true)) {
            for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                if (onlinePlayer.hasPermission(plugin.getConfig().getString("permissions.general"))) {
                    onlinePlayer.sendMessage(plugin.getMessageFileManager().getLangMessageNoPrefix("security-vpn-detected").replace("%player%", playerName));
                }
            }
        }
        
        if (plugin.getConfig().getBoolean("advanced-security.vpn-detection.block-vpn", true)) {
            handleSecurityViolation(player, "VPN/Proxy usage detected");
        }
    }

    private void handleSuspiciousActivity(Player player, String actionType, int actionCount) {
        if (!suspiciousActivityEnabled) return;
        
        String playerName = player.getName();
        

        int currentCount = suspiciousActivityCount.getOrDefault(playerName, 0) + 1;
        suspiciousActivityCount.put(playerName, currentCount);
        
        if (plugin.getConfig().getBoolean("advanced-security.security-logging.log-suspicious", true)) {
            plugin.debug("Suspicious activity: " + playerName + " - " + actionType + " (Count: " + actionCount + ")");
        }
        
        final String securityMsg = plugin.getMessageFileManager().getLangMessageNoPrefix("security-suspicious-activity")
                .replace("%player%", playerName)
                .replace("%action%", actionType);

        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            if (onlinePlayer.hasPermission(plugin.getConfig().getString("permissions.general"))) {
                onlinePlayer.sendMessage(securityMsg);
            }
        }
        
        if (currentCount >= autoBanMaxSuspicious) {
            handleSecurityViolation(player, "Suspicious activity threshold exceeded");
        }
    }

    private void handleSecurityViolation(Player player, String reason) {
        if (!plugin.getConfig().getBoolean("advanced-security.auto-ban.enabled", true)) return;
        
        String playerName = player.getName();
        
        plugin.debug("Security violation: " + playerName + " - Reason: " + reason);
        
        int currentViolations = violationCount.getOrDefault(playerName, 0) + 1;
        violationCount.put(playerName, currentViolations);
        
        String baseBanDuration = plugin.getConfig().getString("advanced-security.auto-ban.normal-ban.duration", "1d");
        String banReason = plugin.getConfig().getString("advanced-security.auto-ban.normal-ban.reason", "Security violation detected");
        
        String finalBanDuration = calculateBanDuration(playerName, baseBanDuration, currentViolations);
        
        String finalReason = banReason + " (Violation #" + currentViolations + ")";
        
        String banCommandTemplate = plugin.getConfig().getString("advanced-security.auto-ban.ban-command");
        if (banCommandTemplate != null && !banCommandTemplate.isEmpty()) {
            String finalCommand;
            if (DurationUtil.isPermanentDuration(finalBanDuration)) {
                String permanentFormat = getPermanentFormat(finalBanDuration);
                finalCommand = banCommandTemplate
                    .replace("%player%", playerName)
                    .replace("%duration%", permanentFormat)
                    .replace("%reason%", finalReason);
            } else {
                finalCommand = banCommandTemplate
                    .replace("%player%", playerName)
                    .replace("%duration%", finalBanDuration)
                    .replace("%reason%", finalReason);
            }
            executeBanCommand(finalCommand);
        } else {
            String defaultBanCommand;
            if (DurationUtil.isPermanentDuration(finalBanDuration)) {
                defaultBanCommand = "ban " + playerName + " " + finalReason + " (Violation #" + currentViolations + ")";
            } else {
                defaultBanCommand = "tempban " + playerName + " " + finalBanDuration + " " + finalReason + " (Violation #" + currentViolations + ")";
            }
            executeBanCommand(defaultBanCommand);
        }
        
        lastBanDuration.put(playerName, finalBanDuration);
        
        if (plugin.getConfig().getBoolean("advanced-security.auto-ban.log-to-console", true)) {
            Bukkit.getConsoleSender().sendMessage("§c[Security] Auto-ban: " + playerName + " - Reason: " + reason + " - Duration: " + finalBanDuration + " - Violation #" + currentViolations);
        }

        if (plugin.getConfig().getBoolean("advanced-security.auto-ban.notify-admins", true)) {
            String banAlert = plugin.getMessageFileManager().getLangMessageNoPrefix("security-auto-ban")
                    .replace("%player%", playerName)
                    .replace("%reason%", reason)
                    .replace("%duration%", finalBanDuration)
                    .replace("%count%", String.valueOf(currentViolations));
            for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                if (onlinePlayer.hasPermission(plugin.getConfig().getString("permissions.general"))) {
                    onlinePlayer.sendMessage(banAlert);
                }
            }
            forwardToNetwork(banAlert);
        }
        
        if (plugin.getConfig().getBoolean("advanced-security.auto-ban.discord-webhook", true)) {
            try {
                Object discordManager = plugin.getClass().getDeclaredField("discordManager").get(plugin);
                if (discordManager != null) {
                    discordManager.getClass().getMethod("sendSecurityBan", Player.class, String.class)
                        .invoke(discordManager, player, reason + " (Violation #" + currentViolations + ")");
                }
            } catch (Exception e) {
                plugin.debug("Could not send Discord webhook for security ban: " + e.getMessage());
            }
        }
    }
    
    private String calculateBanDuration(String playerName, String baseDuration, int violationCount) {
        if (!plugin.getConfig().getBoolean("advanced-security.auto-ban.escalation.enabled", true)) {
            return baseDuration;
        }
        
        if (violationCount <= 1) {
            return baseDuration;
        }
        
        int multiplier = plugin.getConfig().getInt("advanced-security.auto-ban.escalation.multiplier", 2);
        String maxDuration = plugin.getConfig().getString("advanced-security.auto-ban.escalation.max-duration", "1m");
        
        String escalatedDuration = DurationUtil.escalateDuration(baseDuration, violationCount, multiplier);

        if (DurationUtil.isDurationLonger(escalatedDuration, maxDuration)) {
            return maxDuration;
        }
        
        return escalatedDuration;
    }
    
    // Duration math lives in DurationUtil (unit-tested). This stays here because it reads config.
    private String getPermanentFormat(String baseDuration) {
        return plugin.getConfig().getString("advanced-security.auto-ban.permanent-format", "permanent");
    }

    private void executeBanCommand(String command) {
        if (command == null || command.isEmpty()) return;
        
        // Remove leading slash if present (dispatchCommand expects no slash)
        if (command.startsWith("/")) {
            command = command.substring(1);
        }
        
        plugin.debug("Executing ban command: " + command);
        final String consoleCommand = command;
        Scheduler.onGlobal(() -> {
            try {
                plugin.getServer().dispatchCommand(plugin.getServer().getConsoleSender(), consoleCommand);
            } catch (Exception e) {
                Bukkit.getConsoleSender().sendMessage("§c[Security] Error executing ban command: " + e.getMessage());
                plugin.debug("Ban command execution failed: " + e.getMessage());
            }
        });
    }
    

    public boolean isWhitelisted(String playerName) {
        if (!whitelistEnabled) return false;
        return whitelist.containsKey(nameKey(playerName));
    }

    public void addToWhitelist(String playerName, String reason, String adminName) {
        whitelist.put(nameKey(playerName), reason);
        
        if (adminName == null || adminName.isEmpty()) {
            adminName = "Console";
        }
        whitelistAdmins.put(nameKey(playerName), adminName);
        
        whitelistConfig.set(playerName + ".whitelist", true);
        whitelistConfig.set(playerName + ".date", dateFormat.format(new Date()));
        whitelistConfig.set(playerName + ".admin", adminName);
        
        saveAsync(() -> {
            try {
                whitelistConfig.save(whitelistFile);
            } catch (IOException e) {
                plugin.debug("Whitelist could not be saved: " + e.getMessage());
            }
        });
        
        plugin.debug("Added to whitelist: " + playerName + " - Reason: " + reason + " - Admin: " + adminName);
    }

    public void removeFromWhitelist(String playerName, String adminName) {
        whitelist.remove(nameKey(playerName));
        
        if (adminName == null || adminName.isEmpty()) {
            adminName = "Console";
        }
        whitelistAdmins.remove(nameKey(playerName));
        
        whitelistConfig.set(playerName + ".whitelist", false);
        whitelistConfig.set(playerName + ".date", dateFormat.format(new Date()));
        whitelistConfig.set(playerName + ".admin", adminName);
        
        saveAsync(() -> {
            try {
                whitelistConfig.save(whitelistFile);
            } catch (IOException e) {
                plugin.debug("Whitelist could not be saved: " + e.getMessage());
            }
        });
        
        plugin.debug("Removed from whitelist: " + playerName + " - Admin: " + adminName);
    }

    public Map<String, String> getWhitelist() {
        return new HashMap<>(whitelist);
    }

    public String getWhitelistAdmin(String playerName) {
        return whitelistAdmins.getOrDefault(nameKey(playerName), "Console");
    }

    public Map<String, String> getWhitelistAdmins() {
        return new HashMap<>(whitelistAdmins);
    }

    public int getSuspiciousActivityCount(String playerName) {
        return suspiciousActivityCount.getOrDefault(playerName, 0);
    }

    public List<String> getPlayersOnIP(String ipAddress) {
        return ipToPlayers.getOrDefault(ipAddress, new ArrayList<>());
    }

    public String getPlayerIP(String playerName) {
        return playerToIP.get(playerName);
    }

    public void clearSuspiciousActivity(String playerName) {
        suspiciousActivityCount.remove(playerName);
        playerActions.remove(playerName);
    }
    
    /** Violation counts are stored under the player's exact name; staff may type it in any case. */
    private String violationKey(String playerName) {
        for (String key : violationCount.keySet()) {
            if (key.equalsIgnoreCase(playerName)) return key;
        }
        return playerName;
    }

    public int getViolationCount(String playerName) {
        return violationCount.getOrDefault(violationKey(playerName), 0);
    }
    
    public void clearViolationCount(String playerName) {
        String key = violationKey(playerName);
        violationCount.remove(key);
        lastBanDuration.remove(key);
        plugin.debug("Violation count cleared for: " + key);
    }

    public void clearAllViolationCounts() {
        violationCount.clear();
        lastBanDuration.clear();
    }
    
    public String getLastBanDuration(String playerName) {
        return lastBanDuration.getOrDefault(violationKey(playerName), "None");
    }
    
    /** A copy: changing it does not change the stored counts. */
    public Map<String, Integer> getAllViolationCounts() {
        return new HashMap<>(violationCount);
    }

    // ----------------------------------------------------------------
    // Watch flags
    // ----------------------------------------------------------------

    private void initializeFlagsFile() {
        flagsFile = new File(plugin.getDataFolder(), "data/flags.yml");

        File parentDir = flagsFile.getParentFile();
        if (parentDir != null && !parentDir.exists()) {
            parentDir.mkdirs();
        }

        if (!flagsFile.exists()) {
            try {
                flagsFile.createNewFile();
            } catch (IOException e) {
                plugin.debug("Flags file could not be created: " + e.getMessage());
            }
        }

        flagsConfig = YamlConfiguration.loadConfiguration(flagsFile);
    }

    private void loadFlags() {
        if (flagsConfig == null) return;

        for (String name : flagsConfig.getKeys(false)) {
            String reason = flagsConfig.getString(name + ".reason", "Flagged");
            String admin = flagsConfig.getString(name + ".admin", "Console");
            flags.put(nameKey(name), reason);
            flagAdmins.put(nameKey(name), admin);
        }

        plugin.debug("Flags loaded: " + flags.size() + " players");
    }

    private void saveFlagsFile() {
        if (flagsConfig == null) return;
        saveAsync(() -> {
            try {
                flagsConfig.save(flagsFile);
            } catch (IOException e) {
                plugin.debug("Flags file could not be saved: " + e.getMessage());
            }
        });
    }

    private void checkFlagged(Player player) {
        String reason = flags.get(nameKey(player.getName()));
        if (reason == null) return;

        plugin.debug("Flagged player joined: " + player.getName() + " (" + reason + ")");

        String message = plugin.getMessageFileManager().getLangMessageNoPrefix("security-flag-join")
                .replace("%player%", player.getName())
                .replace("%reason%", reason);

        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            if (onlinePlayer.hasPermission(plugin.getConfig().getString("permissions.general"))) {
                onlinePlayer.sendMessage(message);
            }
        }
        forwardToNetwork(message);
    }

    // Relays a staff alert to other servers on a BungeeCord/Velocity network (no-op if disabled)
    private void forwardToNetwork(String message) {
        if (plugin.getBungeeManager() != null) {
            plugin.getBungeeManager().forwardAlert(message);
        }
    }

    public boolean isFlagged(String playerName) {
        return flags.containsKey(nameKey(playerName));
    }

    /** Flags a player for watching. Returns false if another plugin cancelled it. */
    public boolean addFlag(String playerName, String reason, String adminName) {
        String key = nameKey(playerName);
        if (adminName == null || adminName.isEmpty()) adminName = "Console";

        PlayerFlaggedEvent event = new PlayerFlaggedEvent(playerName, reason == null ? "" : reason, adminName);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            plugin.debug("Flag on " + playerName + " was cancelled by another plugin");
            return false;
        }
        reason = event.getReason();

        flags.put(key, reason);
        flagAdmins.put(key, adminName);

        flagsConfig.set(key + ".name", playerName);
        flagsConfig.set(key + ".reason", reason);
        flagsConfig.set(key + ".admin", adminName);
        flagsConfig.set(key + ".date", dateFormat.format(new Date()));
        saveFlagsFile();

        plugin.debug("Flag added: " + playerName + " - " + reason + " - by " + adminName);
        return true;
    }

    public void removeFlag(String playerName) {
        String key = nameKey(playerName);
        flags.remove(key);
        flagAdmins.remove(key);
        flagsConfig.set(key, null);
        saveFlagsFile();

        plugin.debug("Flag removed: " + playerName);
    }

    public Map<String, String> getFlags() {
        return new HashMap<>(flags);
    }

    public String getFlagReason(String playerName) {
        return flags.getOrDefault(nameKey(playerName), "");
    }

    public String getFlagAdmin(String playerName) {
        return flagAdmins.getOrDefault(nameKey(playerName), "Console");
    }

    // ----------------------------------------------------------------
    // IP history persistence (alts + ban-evasion)
    // ----------------------------------------------------------------

    private void initializeIpHistoryFile() {
        ipHistoryFile = new File(plugin.getDataFolder(), "data/ip-history.yml");

        File parentDir = ipHistoryFile.getParentFile();
        if (parentDir != null && !parentDir.exists()) {
            parentDir.mkdirs();
        }

        if (!ipHistoryFile.exists()) {
            try {
                ipHistoryFile.createNewFile();
            } catch (IOException e) {
                plugin.debug("IP history file could not be created: " + e.getMessage());
            }
        }

        ipHistoryConfig = YamlConfiguration.loadConfiguration(ipHistoryFile);
    }

    private void loadIpHistory() {
        if (ipHistoryConfig == null) return;

        ConfigurationSection ipsSection = ipHistoryConfig.getConfigurationSection("ips");
        if (ipsSection != null) {
            for (String key : ipsSection.getKeys(false)) {
                String realIp = ipHistoryConfig.getString("ips." + key + ".ip", key);
                List<String> players = ipHistoryConfig.getStringList("ips." + key + ".players");
                ipHistory.put(realIp, new LinkedHashSet<>(players));
            }
        }

        ConfigurationSection uuidsSection = ipHistoryConfig.getConfigurationSection("uuids");
        if (uuidsSection != null) {
            for (String name : uuidsSection.getKeys(false)) {
                try {
                    playerUuids.put(nameKey(name), UUID.fromString(uuidsSection.getString(name, "")));
                } catch (IllegalArgumentException ignored) {
                    // skip a hand-edited or corrupt entry
                }
            }
        }

        ConfigurationSection playersSection = ipHistoryConfig.getConfigurationSection("players");
        if (playersSection != null) {
            for (String name : playersSection.getKeys(false)) {
                playerLastIp.put(nameKey(name), ipHistoryConfig.getString("players." + name));
            }
        }

        plugin.debug("IP history loaded: " + ipHistory.size() + " addresses");
    }

    private void recordIpHistory(String playerName, UUID playerId, String ipAddress) {
        if (ipHistoryConfig == null || ipAddress == null || isLocalAddress(ipAddress)) return;

        Set<String> names = ipHistory.computeIfAbsent(ipAddress, k -> new LinkedHashSet<>());
        names.add(playerName);
        playerLastIp.put(nameKey(playerName), ipAddress);

        // Update only the touched entry (O(1)) instead of rebuilding the whole file each join
        String key = sanitizeIp(ipAddress);
        ipHistoryConfig.set("ips." + key + ".ip", ipAddress);
        ipHistoryConfig.set("ips." + key + ".players", new ArrayList<>(names));
        ipHistoryConfig.set("players." + nameKey(playerName), ipAddress);
        playerUuids.put(nameKey(playerName), playerId);
        ipHistoryConfig.set("uuids." + nameKey(playerName), playerId.toString());

        saveIpHistory();
    }

    private void saveIpHistory() {
        if (ipHistoryConfig == null) return;
        saveAsync(() -> {
            try {
                ipHistoryConfig.save(ipHistoryFile);
            } catch (IOException e) {
                plugin.debug("IP history could not be saved: " + e.getMessage());
            }
        });
    }

    private String sanitizeIp(String ip) {
        return ip.replaceAll("[^a-zA-Z0-9]", "_");
    }

    // Most accounts on one IP to ask ban plugins about (shared IPs such as schools can have many)
    private static final int MAX_BAN_LOOKUPS = 25;

    private void checkBanEvasion(Player player, String ipAddress) {
        if (!plugin.getConfig().getBoolean("advanced-security.ban-evasion.enabled", true)) return;

        Set<String> names = ipHistory.get(ipAddress);
        if (names == null || names.isEmpty()) return;

        String playerName = player.getName();
        List<String> bannedNames = new ArrayList<>();
        Map<String, UUID> toLookUp = new LinkedHashMap<>();
        for (String name : names) {
            if (name.equalsIgnoreCase(playerName)) continue;
            if (Bukkit.getBanList(BanList.Type.NAME).isBanned(name)) {
                bannedNames.add(name);
            } else if (toLookUp.size() < MAX_BAN_LOOKUPS) {
                toLookUp.put(name, playerUuids.get(nameKey(name)));
            }
        }

        BanIntegration bans = plugin.getBanIntegration();
        if (bans == null || !bans.hasCheckers() || toLookUp.isEmpty()) {
            reportBanEvasion(playerName, bannedNames);
            return;
        }

        // LiteBans/AdvancedBan query their databases, which must not happen on the main thread
        Scheduler.runAsync(() -> {
            List<String> external = bans.findBanned(toLookUp);
            if (!plugin.isEnabled()) return;
            Scheduler.runGlobal(() -> {
                List<String> all = new ArrayList<>(bannedNames);
                all.addAll(external);
                reportBanEvasion(playerName, all);
            });
        });
    }

    private void reportBanEvasion(String playerName, List<String> bannedNames) {
        if (bannedNames.isEmpty()) return;

        plugin.debug("Ban evasion suspected: " + playerName + " shares IP with banned account(s): " + bannedNames);

        String message = plugin.getMessageFileManager().getLangMessageNoPrefix("security-ban-evasion")
                .replace("%player%", playerName)
                .replace("%banned%", String.join(", ", bannedNames));

        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            if (onlinePlayer.hasPermission(plugin.getConfig().getString("permissions.general"))) {
                onlinePlayer.sendMessage(message);
            }
        }
        forwardToNetwork(message);
    }

    // All accounts ever seen on an IP (persistent history, online + offline).
    // ponytail: only detects same-IP accounts; VPN/mobile-IP rotation evades it.
    public Set<String> getAccountsForIp(String ip) {
        if (ip == null) return Collections.emptySet();
        return new LinkedHashSet<>(ipHistory.getOrDefault(ip, Collections.<String>emptySet()));
    }

    public String getKnownIp(String playerName) {
        String ip = playerToIP.get(playerName);
        if (ip == null) ip = playerLastIp.get(nameKey(playerName));
        return ip;
    }

    public void onDisable() {
        saveWhitelist();
        saveIpHistory();
        plugin.debug("Security system disabled");
    }
} 