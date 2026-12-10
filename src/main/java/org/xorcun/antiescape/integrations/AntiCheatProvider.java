package org.xorcun.antiescape.integrations;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * An anti-cheat whose Bukkit flag event AntiEscape listens to. The event is read by reflection,
 * so AntiEscape needs none of the anti-cheat's classes to compile and runs without them.
 */
public abstract class AntiCheatProvider {

    /** The player and check read from one flag event. */
    public static final class Flag {
        public final UUID playerId;
        public final String playerName;
        public final String check;

        Flag(UUID playerId, String playerName, String check) {
            this.playerId = playerId;
            this.playerName = playerName;
            this.check = check;
        }
    }

    public final String configKey;
    public final String displayName;
    public final String pluginName;
    public final String eventClass;

    // Keyed by the Class itself (not its name) so a reloaded anti-cheat never hits a stale Method
    private final Map<Class<?>, Map<String, Method>> methodCache = new ConcurrentHashMap<>();

    protected AntiCheatProvider(String configKey, String displayName, String pluginName, String eventClass) {
        this.configKey = configKey;
        this.displayName = displayName;
        this.pluginName = pluginName;
        this.eventClass = eventClass;
    }

    /** Reads the flag from an event of {@link #eventClass}. Returns null if it can't be read. */
    public abstract Flag read(Object event) throws ReflectiveOperationException;

    /** Calls a public no-arg method; method lookups are cached per class (flags can be frequent). */
    protected Object call(Object target, String method) throws ReflectiveOperationException {
        if (target == null) return null;
        Map<String, Method> methods = methodCache.computeIfAbsent(target.getClass(), c -> new ConcurrentHashMap<>());
        Method m = methods.get(method);
        if (m == null) {
            m = target.getClass().getMethod(method);
            m.setAccessible(true); // implementation classes are often not public
            methods.put(method, m);
        }
        return m.invoke(target);
    }

    /** Forgets cached methods so the anti-cheat's classes can be unloaded. */
    public void clearCache() {
        methodCache.clear();
    }

    /** GrimAC: ac.grim.grimac.api.events.FlagEvent → getUser() {getUniqueId, getName}, getCheck().getCheckName(). */
    public static final AntiCheatProvider GRIM = new AntiCheatProvider(
            "grim", "Grim", "GrimAC", "ac.grim.grimac.api.events.FlagEvent") {
        @Override
        public Flag read(Object event) throws ReflectiveOperationException {
            Object user = call(event, "getUser");
            Object id = call(user, "getUniqueId");
            if (!(id instanceof UUID)) return null;
            Object check = call(event, "getCheck");
            return new Flag((UUID) id, String.valueOf(call(user, "getName")),
                    String.valueOf(call(check, "getCheckName")));
        }
    };

    /** Vulcan: me.frep.vulcan.api.event.VulcanFlagEvent → getPlayer(), getCheck().getName(). */
    public static final AntiCheatProvider VULCAN = new AntiCheatProvider(
            "vulcan", "Vulcan", "Vulcan", "me.frep.vulcan.api.event.VulcanFlagEvent") {
        @Override
        public Flag read(Object event) throws ReflectiveOperationException {
            Object player = call(event, "getPlayer");
            Object id = call(player, "getUniqueId");
            if (!(id instanceof UUID)) return null;
            Object check = call(event, "getCheck");
            return new Flag((UUID) id, String.valueOf(call(player, "getName")),
                    String.valueOf(call(check, "getName")));
        }
    };

    public static final AntiCheatProvider[] ALL = {GRIM, VULCAN};
}
