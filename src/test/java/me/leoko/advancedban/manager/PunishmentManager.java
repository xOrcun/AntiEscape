// Test stand-in for the real plugin API, read through reflection like the real one. Not shipped.
package me.leoko.advancedban.manager;
public class PunishmentManager {
    private static PunishmentManager instance;
    public static synchronized PunishmentManager get() { return instance == null ? instance = new PunishmentManager() : instance; }
    public boolean isBanned(String uuid) { return uuid.equals("abcheater2"); }
}
