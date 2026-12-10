package org.xorcun.antiescape.storage;

/** Pure data holder for one control-history row (no Bukkit dependency, so it is unit-testable). */
public class HistoryEntry {
    public final String controller;
    public final String target;
    public final String startTime;
    public final String endTime;
    public final long duration;
    public final boolean banned;

    public HistoryEntry(String controller, String target, String startTime, String endTime, long duration, boolean banned) {
        this.controller = controller;
        this.target = target;
        this.startTime = startTime;
        this.endTime = endTime;
        this.duration = duration;
        this.banned = banned;
    }
}
