// Test stand-in for the real plugin API, read through reflection like the real one. Not shipped.
package me.leoko.advancedban.manager;
public class UUIDManager {
    private static UUIDManager instance;
    public static synchronized UUIDManager get() { return instance == null ? instance = new UUIDManager() : instance; }
    public String getUUID(String name) { return name.equalsIgnoreCase("ghost") ? null : "ab" + name.toLowerCase(); }
}
