// Test stand-in for the real plugin API, read through reflection like the real one. Not shipped.
package litebans.api;
import java.util.UUID;
public abstract class Database {
    private static Database instance = new Impl();
    public static Database get() { return instance; }
    public abstract boolean isPlayerBanned(UUID uuid, String ip);
    public abstract boolean isPlayerBanned(UUID uuid, String ip, String server);
    public static UUID BANNED = UUID.fromString("00000000-0000-0000-0000-00000000000b");
}
class Impl extends Database {
    public boolean isPlayerBanned(UUID uuid, String ip) { if (ip != null) throw new AssertionError("ip must be null"); return BANNED.equals(uuid); }
    public boolean isPlayerBanned(UUID uuid, String ip, String server) { throw new AssertionError("wrong overload"); }
}
