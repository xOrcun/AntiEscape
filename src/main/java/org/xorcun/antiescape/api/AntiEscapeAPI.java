package org.xorcun.antiescape.api;

import org.bukkit.plugin.java.JavaPlugin;
import org.xorcun.antiescape.AntiEscape;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Public API for other plugins. Add {@code depend: [AntiEscape]} or
 * {@code softdepend: [AntiEscape]} to your plugin.yml and call these from the main thread
 * after AntiEscape has enabled.
 *
 * <pre>{@code
 * if (AntiEscapeAPI.isUnderControl(player.getUniqueId())) {
 *     player.sendMessage("You can't do that while under control.");
 * }
 * }</pre>
 *
 * Events: {@link org.xorcun.antiescape.api.event.ControlStartEvent},
 * {@link org.xorcun.antiescape.api.event.ControlEndEvent},
 * {@link org.xorcun.antiescape.api.event.PlayerFlaggedEvent}.
 */
public final class AntiEscapeAPI {

    private AntiEscapeAPI() {}

    /** True if the player is currently under control ({@code /control take}). */
    public static boolean isUnderControl(UUID playerId) {
        return plugin().getControlStatusMap().containsKey(playerId);
    }

    /** UUID of the staff member controlling the player, or null if they are not under control. */
    public static UUID getController(UUID playerId) {
        return plugin().getControllerMap().get(playerId);
    }

    /** Every player currently under control. The returned set is a copy. */
    public static Set<UUID> getPlayersUnderControl() {
        return Collections.unmodifiableSet(new HashSet<>(plugin().getControlStatusMap().keySet()));
    }

    /** True if the player is held by the lightweight freeze ({@code /control freeze}). */
    public static boolean isFrozen(UUID playerId) {
        return plugin().getFrozenMap().containsKey(playerId);
    }

    /** True if the player is on the watch list ({@code /control flag}). Case-insensitive. */
    public static boolean isFlagged(String playerName) {
        return plugin().getAdvancedSecurityManager().isFlagged(playerName);
    }

    /** The reason the player was flagged, or null if they are not flagged. */
    public static String getFlagReason(String playerName) {
        AntiEscape plugin = plugin();
        return plugin.getAdvancedSecurityManager().isFlagged(playerName)
                ? plugin.getAdvancedSecurityManager().getFlagReason(playerName) : null;
    }

    /** True if the player is on AntiEscape's whitelist ({@code /control whitelist}). */
    public static boolean isWhitelisted(String playerName) {
        return plugin().getAdvancedSecurityManager().isWhitelisted(playerName);
    }

    /**
     * Puts a player on the watch list, as {@code /control flag} does. Staff are alerted when
     * they join. Fires {@link org.xorcun.antiescape.api.event.PlayerFlaggedEvent}.
     *
     * @param flaggedBy shown to staff as who flagged the player, e.g. your plugin's name
     * @return false if another plugin cancelled the flag
     */
    public static boolean flagPlayer(String playerName, String reason, String flaggedBy) {
        return plugin().getAdvancedSecurityManager().addFlag(playerName, reason, flaggedBy);
    }

    /**
     * The client brand the player reported (e.g. "vanilla", "fabric"), or null if unknown or
     * client detection is off. Reported by the client itself, so it can be faked.
     */
    public static String getClientBrand(org.bukkit.entity.Player player) {
        AntiEscape plugin = plugin();
        return plugin.getClientInfoManager() == null ? null : plugin.getClientInfoManager().getBrand(player);
    }

    private static AntiEscape plugin() {
        AntiEscape plugin = JavaPlugin.getPlugin(AntiEscape.class);
        if (!plugin.isEnabled()) {
            throw new IllegalStateException("AntiEscape is not enabled");
        }
        return plugin;
    }
}
