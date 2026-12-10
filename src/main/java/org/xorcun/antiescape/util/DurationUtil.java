package org.xorcun.antiescape.util;

import java.util.Locale;

/**
 * Pure helpers for ban-duration math (escalation and comparison).
 * Extracted from AdvancedSecurityManager so the money-path logic is unit-testable.
 *
 * Unit convention (matches config docs): s=seconds, h=hours, d=days, w=weeks,
 * m / mo = months (30 days), y=years. Note "m" means MONTH here, not minute —
 * ban escalation never uses minute granularity and the config documents "1m = 1 month".
 */
public final class DurationUtil {

    private DurationUtil() {}

    public static boolean isPermanentDuration(String duration) {
        if (duration == null) return false;
        String d = duration.toLowerCase(Locale.ROOT);
        return d.equals("permanent")
            || d.equals("perm")
            || d.equals("-1")
            || d.equals("0")
            || d.equals("infinity")
            || d.equals("forever");
    }

    public static String escalateDuration(String baseDuration, int violationCount, int multiplier) {
        if (baseDuration.endsWith("mo")) {
            int months = Integer.parseInt(baseDuration.substring(0, baseDuration.length() - 2));
            return (months * (int) Math.pow(multiplier, violationCount - 1)) + "mo";
        } else if (baseDuration.endsWith("d")) {
            int days = Integer.parseInt(baseDuration.substring(0, baseDuration.length() - 1));
            return (days * (int) Math.pow(multiplier, violationCount - 1)) + "d";
        } else if (baseDuration.endsWith("w")) {
            int weeks = Integer.parseInt(baseDuration.substring(0, baseDuration.length() - 1));
            return (weeks * (int) Math.pow(multiplier, violationCount - 1)) + "w";
        } else if (baseDuration.endsWith("m")) {
            int months = Integer.parseInt(baseDuration.substring(0, baseDuration.length() - 1));
            return (months * (int) Math.pow(multiplier, violationCount - 1)) + "m";
        } else if (baseDuration.endsWith("y")) {
            int years = Integer.parseInt(baseDuration.substring(0, baseDuration.length() - 1));
            return (years * (int) Math.pow(multiplier, violationCount - 1)) + "y";
        }
        return baseDuration; // permanent or unrecognised: leave unchanged
    }

    public static boolean isDurationLonger(String duration1, String duration2) {
        if (isPermanentDuration(duration1)) return true;
        if (isPermanentDuration(duration2)) return false;
        try {
            long seconds1 = toSeconds(getDurationValue(duration1), getDurationUnit(duration1));
            long seconds2 = toSeconds(getDurationValue(duration2), getDurationUnit(duration2));
            return seconds1 > seconds2;
        } catch (Exception e) {
            return false;
        }
    }

    public static int getDurationValue(String duration) {
        String numeric = duration.replaceAll("[^0-9]", "");
        return numeric.isEmpty() ? 0 : Integer.parseInt(numeric);
    }

    public static String getDurationUnit(String duration) {
        return duration.replaceAll("[0-9]", "").toLowerCase(Locale.ROOT);
    }

    public static long toSeconds(int val, String unit) {
        switch (unit) {
            case "s":  return val;
            case "h":  return val * 3600L;
            case "d":  return val * 86400L;
            case "w":  return val * 604800L;
            case "m":  // fall through — "m" and "mo" both mean month
            case "mo": return val * 2592000L; // 30 days
            case "y":  return val * 31536000L;
            default:   return val * 86400L; // default to days
        }
    }
}
