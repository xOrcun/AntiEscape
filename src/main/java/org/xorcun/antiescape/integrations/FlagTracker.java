package org.xorcun.antiescape.integrations;

import java.util.Locale;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Counts anti-cheat flags per player in a sliding time window and decides when staff should be
 * alerted. Thread-safe: anti-cheats such as Grim report flags off the main thread.
 * No Bukkit dependency, so it can be tested on its own.
 */
public final class FlagTracker {

    /** What triggered an alert: the flags inside the window, grouped as "Provider: Check". */
    public static final class Alert {
        public final UUID playerId;
        public final String playerName;
        public final int count;
        /** "Grim: Reach" → 5, sorted by count, highest first. */
        public final Map<String, Integer> byCheck;

        Alert(UUID playerId, String playerName, int count, Map<String, Integer> byCheck) {
            this.playerId = playerId;
            this.playerName = playerName;
            this.count = count;
            this.byCheck = byCheck;
        }

        /** "Grim: Reach ×5, Timer ×7; Vulcan: Speed ×2" style summary. */
        public String summary() {
            Map<String, List<String>> byProvider = new LinkedHashMap<>();
            for (Map.Entry<String, Integer> e : byCheck.entrySet()) {
                int sep = e.getKey().indexOf(": ");
                String provider = e.getKey().substring(0, sep);
                String check = e.getKey().substring(sep + 2);
                byProvider.computeIfAbsent(provider, k -> new ArrayList<>()).add(check + " ×" + e.getValue());
            }
            List<String> parts = new ArrayList<>();
            for (Map.Entry<String, List<String>> e : byProvider.entrySet()) {
                parts.add(e.getKey() + ": " + String.join(", ", e.getValue()));
            }
            return String.join("; ", parts);
        }
    }

    private static final class Hit {
        final long time;
        final String key;

        Hit(long time, String key) {
            this.time = time;
            this.key = key;
        }
    }

    private final Map<UUID, Deque<Hit>> hits = new ConcurrentHashMap<>();
    private final Map<UUID, Long> lastAlert = new ConcurrentHashMap<>();

    private volatile int threshold = 10;
    private volatile long windowMillis = 60_000;
    private volatile long cooldownMillis = 300_000;
    private volatile Set<String> ignoredChecks = Collections.emptySet();

    public void configure(int threshold, long windowSeconds, long cooldownSeconds, List<String> ignored) {
        this.threshold = Math.max(1, threshold);
        this.windowMillis = Math.max(1, windowSeconds) * 1000L;
        this.cooldownMillis = Math.max(0, cooldownSeconds) * 1000L;
        Set<String> set = new HashSet<>();
        for (String s : ignored) set.add(s.trim().toLowerCase(Locale.ROOT));
        this.ignoredChecks = set;
    }

    /**
     * Records one flag. Returns an Alert when this flag pushes the player over the threshold and
     * they are not in their alert cooldown; otherwise null.
     */
    public Alert record(UUID playerId, String playerName, String provider, String check, long now) {
        if (check == null || check.isEmpty()) check = "Unknown";
        if (ignoredChecks.contains(check.toLowerCase(Locale.ROOT))) return null;

        Deque<Hit> deque = hits.computeIfAbsent(playerId, k -> new ArrayDeque<>());
        synchronized (deque) {
            deque.addLast(new Hit(now, provider + ": " + check));
            while (!deque.isEmpty() && now - deque.peekFirst().time > windowMillis) {
                deque.pollFirst();
            }
            if (deque.size() < threshold) return null;

            Long last = lastAlert.get(playerId);
            if (last != null && now - last < cooldownMillis) return null;
            lastAlert.put(playerId, now);

            Map<String, Integer> counts = new LinkedHashMap<>();
            for (Hit h : deque) counts.merge(h.key, 1, Integer::sum);
            List<Map.Entry<String, Integer>> sorted = new ArrayList<>(counts.entrySet());
            sorted.sort((a, b) -> b.getValue() - a.getValue());
            Map<String, Integer> byCheck = new LinkedHashMap<>();
            for (Map.Entry<String, Integer> e : sorted) byCheck.put(e.getKey(), e.getValue());

            int count = deque.size();
            deque.clear(); // the next alert needs a fresh set of flags
            return new Alert(playerId, playerName, count, byCheck);
        }
    }

    /** Drops a player's pending flags (e.g. on quit). The alert cooldown is kept so relogging doesn't spam. */
    public void forget(UUID playerId) {
        hits.remove(playerId);
    }

    public void clear() {
        hits.clear();
        lastAlert.clear();
    }
}
