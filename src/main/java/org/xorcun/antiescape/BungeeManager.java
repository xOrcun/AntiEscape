package org.xorcun.antiescape;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.messaging.PluginMessageListener;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Relays security staff-alerts across a BungeeCord/Velocity network using the standard
 * "BungeeCord" plugin messaging channel. Events already notify local staff directly; this
 * forwards the same alert to OTHER servers so network staff see it too.
 *
 * Note: requires at least one player online to carry the message (a plugin-messaging limitation).
 */
public class BungeeManager implements PluginMessageListener {

    public static final String CHANNEL = "BungeeCord";
    private static final String SUBCHANNEL = "antiescape_alert";

    private final AntiEscape plugin;

    public BungeeManager(AntiEscape plugin) {
        this.plugin = plugin;
    }

    /** Forwards an already-formatted alert message to staff on all other servers. */
    public void forwardAlert(String message) {
        if (Bukkit.getOnlinePlayers().isEmpty()) return; // no carrier available

        try {
            ByteArrayOutputStream payload = new ByteArrayOutputStream();
            DataOutputStream msgOut = new DataOutputStream(payload);
            msgOut.writeUTF(message);
            byte[] data = payload.toByteArray();

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            DataOutputStream dos = new DataOutputStream(out);
            dos.writeUTF("Forward");
            dos.writeUTF("ALL");
            dos.writeUTF(SUBCHANNEL);
            dos.writeShort(data.length);
            dos.write(data);

            Player carrier = Bukkit.getOnlinePlayers().iterator().next();
            carrier.sendPluginMessage(plugin, CHANNEL, out.toByteArray());
        } catch (IOException e) {
            plugin.debug("Bungee forward failed: " + e.getMessage());
        }
    }

    @Override
    public void onPluginMessageReceived(String channel, Player player, byte[] message) {
        if (!CHANNEL.equals(channel)) return;

        try {
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(message));
            String subchannel = in.readUTF();
            if (!SUBCHANNEL.equals(subchannel)) return;

            short len = in.readShort();
            byte[] data = new byte[len];
            in.readFully(data);

            String text = new DataInputStream(new ByteArrayInputStream(data)).readUTF();
            String perm = plugin.getConfig().getString("permissions.general");
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (online.hasPermission(perm)) {
                    online.sendMessage(text);
                }
            }
        } catch (IOException e) {
            plugin.debug("Bungee receive failed: " + e.getMessage());
        }
    }
}
