package org.xorcun.antiescape.api.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/** Fired when a player reports another player with {@code /report}. Cancel it to drop the report. */
public class PlayerReportEvent extends Event implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Player reporter;
    private final Player target;
    private String reason;
    private boolean cancelled;

    public PlayerReportEvent(Player reporter, Player target, String reason) {
        this.reporter = reporter;
        this.target = target;
        this.reason = reason;
    }

    public Player getReporter() {
        return reporter;
    }

    public Player getTarget() {
        return target;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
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
