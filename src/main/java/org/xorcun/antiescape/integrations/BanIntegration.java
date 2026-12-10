package org.xorcun.antiescape.integrations;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.xorcun.antiescape.AntiEscape;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Asks LiteBans and AdvancedBan whether accounts are banned. Both keep bans in their own
 * database, outside the vanilla ban list, so without this ban-evasion alerts miss them.
 * Read by reflection: no compile-time dependency; plugins that aren't installed are skipped.
 * {@link #findBanned} queries databases and must run off the main thread.
 */
public class BanIntegration {

    /** One ban plugin's "is this account banned?" check. */
    interface Checker {
        String name();

        boolean isBanned(String playerName, UUID playerId) throws Exception;
    }

    private final AntiEscape plugin;
    // Read from async ban checks while /control reload may rebuild it
    private final List<Checker> checkers = new java.util.concurrent.CopyOnWriteArrayList<>();

    public BanIntegration(AntiEscape plugin) {
        this.plugin = plugin;
    }

    public void start() {
        hookLiteBans();
        hookAdvancedBan();
    }

    public void stop() {
        checkers.clear();
    }

    /** Names of the hooked ban plugins, e.g. ["LiteBans"]. */
    public List<String> getHookedNames() {
        List<String> names = new java.util.ArrayList<>();
        for (Checker checker : checkers) names.add(checker.name());
        return names;
    }

    public boolean hasCheckers() {
        return !checkers.isEmpty();
    }

    /**
     * Returns the names among {@code accounts} (name → UUID, UUID may be null) that any hooked
     * ban plugin reports as banned. Must not run on the main thread: LiteBans refuses that.
     */
    public List<String> findBanned(Map<String, UUID> accounts) {
        if (checkers.isEmpty()) return Collections.emptyList();
        List<String> banned = new ArrayList<>();
        for (Map.Entry<String, UUID> account : accounts.entrySet()) {
            for (Checker checker : checkers) {
                try {
                    if (checker.isBanned(account.getKey(), account.getValue())) {
                        banned.add(account.getKey());
                        break;
                    }
                } catch (Exception e) {
                    plugin.debug(checker.name() + " ban lookup failed for " + account.getKey() + ": " + e);
                }
            }
        }
        return banned;
    }

    // LiteBans: litebans.api.Database.get().isPlayerBanned(UUID uuid, String ip). Needs the UUID.
    private void hookLiteBans() {
        Plugin lb = enabledPlugin("LiteBans");
        if (lb == null) return;
        try {
            checkers.add(liteBansChecker(lb.getClass().getClassLoader()));
            hooked(lb);
        } catch (Throwable e) {
            unsupported(lb, e);
        }
    }

    // AdvancedBan: PunishmentManager.get().isBanned(UUIDManager.get().getUUID(name)).
    // AdvancedBan has its own id format (no hyphens, or the name in offline mode), so ask it to resolve.
    private void hookAdvancedBan() {
        Plugin ab = enabledPlugin("AdvancedBan");
        if (ab == null) return;
        try {
            checkers.add(advancedBanChecker(ab.getClass().getClassLoader()));
            hooked(ab);
        } catch (Throwable e) {
            unsupported(ab, e);
        }
    }

    static Checker liteBansChecker(ClassLoader loader) throws ReflectiveOperationException {
        Class<?> database = Class.forName("litebans.api.Database", true, loader);
        Method get = database.getMethod("get");
        Method isPlayerBanned = database.getMethod("isPlayerBanned", UUID.class, String.class);
        return new Checker() {
            public String name() { return "LiteBans"; }

            public boolean isBanned(String playerName, UUID playerId) throws Exception {
                if (playerId == null) return false; // LiteBans bans are keyed by UUID
                return Boolean.TRUE.equals(isPlayerBanned.invoke(get.invoke(null), playerId, null));
            }
        };
    }

    static Checker advancedBanChecker(ClassLoader loader) throws ReflectiveOperationException {
        Class<?> uuidManager = Class.forName("me.leoko.advancedban.manager.UUIDManager", true, loader);
        Class<?> punishmentManager = Class.forName("me.leoko.advancedban.manager.PunishmentManager", true, loader);
        Method uuidGet = uuidManager.getMethod("get");
        Method getUuid = uuidManager.getMethod("getUUID", String.class);
        Method punishGet = punishmentManager.getMethod("get");
        Method isBanned = punishmentManager.getMethod("isBanned", String.class);
        return new Checker() {
            public String name() { return "AdvancedBan"; }

            public boolean isBanned(String playerName, UUID playerId) throws Exception {
                Object id = getUuid.invoke(uuidGet.invoke(null), playerName);
                if (id == null) return false;
                return Boolean.TRUE.equals(isBanned.invoke(punishGet.invoke(null), id));
            }
        };
    }

    /** For tests: use these checkers instead of hooking installed plugins. */
    void useCheckers(List<Checker> list) {
        checkers.clear();
        checkers.addAll(list);
    }

    private Plugin enabledPlugin(String name) {
        Plugin p = Bukkit.getPluginManager().getPlugin(name);
        return p != null && p.isEnabled() ? p : null;
    }

    private void hooked(Plugin p) {
        Bukkit.getConsoleSender().sendMessage("§8[§eAntiEscape§8] §aBan evasion checks will also use "
                + p.getName() + " " + p.getDescription().getVersion() + ".");
    }

    private void unsupported(Plugin p, Throwable e) {
        Bukkit.getConsoleSender().sendMessage("§8[§eAntiEscape§8] §c" + p.getName() + " is installed but its API could not be used ("
                + e + "). Ban evasion checks will only see vanilla bans.");
    }
}
