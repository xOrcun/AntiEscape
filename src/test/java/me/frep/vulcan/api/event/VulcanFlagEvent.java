// Test stand-in for the real plugin API, read through reflection like the real one. Not shipped.
package me.frep.vulcan.api.event;
import org.bukkit.entity.Player;
public class VulcanFlagEvent {
    private final Player p; private final Object c;
    public VulcanFlagEvent(Player p, String check) { this.p = p; this.c = new VCheck(check); }
    public Player getPlayer() { return p; }
    public Object getCheck() { return c; }
}
class VCheck { private final String n; VCheck(String n) { this.n = n; } public String getName() { return n; } }
