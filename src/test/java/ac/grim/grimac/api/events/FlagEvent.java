// Test stand-in for the real plugin API, read through reflection like the real one. Not shipped.
package ac.grim.grimac.api.events;
import java.util.UUID;
public class FlagEvent {
    private final Object user, check;
    public FlagEvent(UUID id, String name, String checkName) { user = new User(id, name); check = new Check(checkName); }
    public Object getUser() { return user; }
    public Object getCheck() { return check; }
}
class User { // package-private like real implementation classes
    private final UUID id; private final String name;
    User(UUID id, String name) { this.id = id; this.name = name; }
    public UUID getUniqueId() { return id; }
    public String getName() { return name; }
}
class Check { private final String n; Check(String n) { this.n = n; } public String getCheckName() { return n; } }
