package org.xorcun.antiescape.api.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * Called when a staff member is about to put a player under control ({@code /control take}),
 * after all checks have passed and before the player is frozen or teleported.
 * <p>
 * Cancelling it stops the control from starting. AntiEscape sends no message in that case,
 * so the cancelling plugin should tell the staff member why.
 */
public class ControlStartEvent extends Event implements Cancellable {
    private static final HandlerList HANDLERS = new HandlerList();

    private final Player target;
    private final Player staff;
    private boolean cancelled;

    public ControlStartEvent(Player target, Player staff) {
        this.target = target;
        this.staff = staff;
    }

    /** The player being put under control. */
    public Player getTarget() {
        return target;
    }

    /** The staff member starting the control. */
    public Player getStaff() {
        return staff;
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
