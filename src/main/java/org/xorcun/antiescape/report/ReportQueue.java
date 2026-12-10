package org.xorcun.antiescape.report;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Open reports, one per reported player; further reports about the same player are added to it.
 * Not thread-safe: use it from the main thread. No Bukkit dependency.
 */
public final class ReportQueue {

    /** Reports kept per player; later ones still count but their text isn't stored. */
    static final int MAX_ENTRIES = 20;

    public enum AddResult { NEW, ADDED, DUPLICATE }

    public static final class Entry {
        public final UUID reporterId;
        public final String reporterName;
        public final String reason;
        public final long time;

        public Entry(UUID reporterId, String reporterName, String reason, long time) {
            this.reporterId = reporterId;
            this.reporterName = reporterName;
            this.reason = reason;
            this.time = time;
        }
    }

    public static final class Report {
        public final UUID targetId;
        String targetName;
        final List<Entry> entries = new ArrayList<>();
        int count;
        long firstAt;
        long lastAt;

        Report(UUID targetId, String targetName) {
            this.targetId = targetId;
            this.targetName = targetName;
        }

        public String getTargetName() { return targetName; }
        public List<Entry> getEntries() { return Collections.unmodifiableList(entries); }
        public int getCount() { return count; }
        public long getFirstAt() { return firstAt; }
        public long getLastAt() { return lastAt; }

        boolean hasReporter(UUID reporterId) {
            for (Entry entry : entries) {
                if (entry.reporterId.equals(reporterId)) return true;
            }
            return false;
        }
    }

    private final Map<UUID, Report> open = new LinkedHashMap<>();

    public AddResult add(UUID targetId, String targetName, UUID reporterId, String reporterName, String reason, long now) {
        Report report = open.get(targetId);
        AddResult result = AddResult.ADDED;
        if (report == null) {
            report = new Report(targetId, targetName);
            report.firstAt = now;
            open.put(targetId, report);
            result = AddResult.NEW;
        } else if (report.hasReporter(reporterId)) {
            return AddResult.DUPLICATE;
        }
        report.targetName = targetName;
        report.count++;
        report.lastAt = now;
        if (report.entries.size() < MAX_ENTRIES) {
            report.entries.add(new Entry(reporterId, reporterName, reason, now));
        }
        return result;
    }

    /** Restores a stored report (used when loading from disk). */
    public void restore(UUID targetId, String targetName, int count, long firstAt, long lastAt, List<Entry> entries) {
        Report report = new Report(targetId, targetName);
        for (Entry entry : entries) {
            if (report.entries.size() >= MAX_ENTRIES) break;
            report.entries.add(entry);
        }
        report.count = Math.max(count, report.entries.size());
        report.firstAt = firstAt;
        report.lastAt = lastAt;
        open.put(targetId, report);
    }

    public Report get(UUID targetId) {
        return open.get(targetId);
    }

    /** Closes the player's report. Returns it, or null if there was none. */
    public Report resolve(UUID targetId) {
        return open.remove(targetId);
    }

    /** Drops reports whose latest report is older than {@code maxAgeMillis}. Returns how many were dropped. */
    public int expire(long now, long maxAgeMillis) {
        if (maxAgeMillis <= 0) return 0;
        int before = open.size();
        open.values().removeIf(report -> now - report.lastAt > maxAgeMillis);
        return before - open.size();
    }

    /** Open reports, most reported first, then most recent first. */
    public List<Report> sorted() {
        List<Report> list = new ArrayList<>(open.values());
        list.sort(Comparator.comparingInt((Report r) -> r.count).reversed()
                .thenComparing(Comparator.comparingLong((Report r) -> r.lastAt).reversed()));
        return list;
    }

    public int size() {
        return open.size();
    }

    public void clear() {
        open.clear();
    }
}
