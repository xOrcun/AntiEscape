package org.xorcun.antiescape.api.event;

import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * Called when a player is about to be put on the watch list ({@code /control flag} or
 * {@link org.xorcun.antiescape.api.AntiEscapeAPI#flagPlayer}). The player may be offline,
 * so only their name is given.
 * <p>
 * Cancelling it stops the flag from being saved. The reason can be changed.
 */
public class PlayerFlaggedEvent extends Event implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();

    private final String playerName;
    private final String flaggedBy;
    private String reason;
    private boolean cancelled;

    public PlayerFlaggedEvent(String playerName, String reason, String flaggedBy) {
        this.playerName = playerName;
        this.reason = reason;
        this.flaggedBy = flaggedBy;
    }

    /** Name of the player being flagged. */
    public String getPlayerName() {
        return playerName;
    }

    /** Why the player is being flagged. */
    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason == null ? "" : reason;
    }

    /** Who flagged the player: a staff name, "Console", or the name a plugin passed in. */
    public String getFlaggedBy() {
        return flaggedBy;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
