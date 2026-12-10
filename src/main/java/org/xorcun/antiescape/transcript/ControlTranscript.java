package org.xorcun.antiescape.transcript;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * The record of one control session: timestamped chat and events. Thread-safe, since control
 * chat arrives on async chat threads. No Bukkit dependency.
 */
public final class ControlTranscript {

    private final String targetName;
    private final long startedAt;
    private final int maxLines;
    private final List<String> lines = new ArrayList<>();
    private int dropped;

    public ControlTranscript(String targetName, long startedAt, int maxLines) {
        this.targetName = targetName;
        this.startedAt = startedAt;
        this.maxLines = Math.max(1, maxLines);
    }

    public String getTargetName() {
        return targetName;
    }

    public long getStartedAt() {
        return startedAt;
    }

    /** Adds "[HH:mm:ss] text". Past max-lines, lines are counted but not kept. */
    public synchronized void add(long time, String text) {
        if (lines.size() >= maxLines) {
            dropped++;
            return;
        }
        lines.add("[" + new SimpleDateFormat("HH:mm:ss").format(new Date(time)) + "] " + clean(text));
    }

    /** The whole transcript as text, with a header line. */
    public synchronized String render(String header) {
        StringBuilder sb = new StringBuilder();
        sb.append(clean(header)).append('\n');
        sb.append(new SimpleDateFormat("yyyy-MM-dd").format(new Date(startedAt))).append('\n');
        sb.append(repeat('-', 40)).append('\n');
        for (String line : lines) sb.append(line).append('\n');
        if (dropped > 0) sb.append("... ").append(dropped).append(" more line(s) not recorded (max-lines)\n");
        return sb.toString();
    }

    public synchronized int size() {
        return lines.size();
    }

    // Strips Minecraft colour codes (§x) and line breaks so every entry is one plain line.
    // '&' is left alone: in player chat it is literal text ("R&D"), and config colours arrive as § already.
    static String clean(String text) {
        if (text == null) return "";
        return text.replaceAll("(?i)§[0-9A-FK-ORX]", "").replace('\n', ' ').replace('\r', ' ');
    }

    private static String repeat(char c, int n) {
        StringBuilder sb = new StringBuilder(n);
        for (int i = 0; i < n; i++) sb.append(c);
        return sb.toString();
    }
}
