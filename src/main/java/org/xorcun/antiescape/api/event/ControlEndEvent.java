package org.xorcun.antiescape.api.event;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import java.util.UUID;

/**
 * Called after a player's control has ended, for any reason. The player is no longer under
 * control when this fires. Not called when the server stops or AntiEscape is disabled.
 */
public class ControlEndEvent extends Event {
    private static final HandlerList HANDLERS = new HandlerList();

    /** Why the control ended. */
    public enum Reason {
        /** Staff released the player ({@code /control end <player>}). */
        RELEASED,
        /** Staff ended the control with a ban ({@code /control end <player> ban}). */
        BANNED,
        /** The configured time limit ran out and the player was released automatically. */
        TIME_LIMIT,
        /** The player logged out while under control. They may be auto-banned for it. */
        ESCAPED
    }

    private final Player target;
    private final UUID staffId;
    private final Reason reason;

    public ControlEndEvent(Player target, UUID staffId, Reason reason) {
        this.target = target;
        this.staffId = staffId;
        this.reason = reason;
    }

    /** The player whose control ended. For {@link Reason#ESCAPED} they are logging out. */
    public Player getTarget() {
        return target;
    }

    /** UUID of the staff member who was running the control, or null if unknown. */
    public UUID getStaffId() {
        return staffId;
    }

    /** The staff member who was running the control, or null if unknown or offline. */
    public Player getStaff() {
        return staffId == null ? null : Bukkit.getPlayer(staffId);
    }

    public Reason getReason() {
        return reason;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
