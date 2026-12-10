package org.xorcun.antiescape.util;

/**
 * Framework-free self-check for DurationUtil (the ban-duration money path).
 * Run: javac DurationUtil.java DurationUtilTest.java && java org.xorcun.antiescape.util.DurationUtilTest
 * Exits non-zero on the first failed check.
 */
public class DurationUtilTest {

    private static int checks = 0;

    private static void check(boolean condition, String label) {
        checks++;
        if (!condition) {
            System.out.println("FAIL: " + label);
            System.exit(1);
        }
    }

    private static void eq(Object actual, Object expected, String label) {
        check(expected.equals(actual), label + " (expected " + expected + ", got " + actual + ")");
    }

    public static void main(String[] args) {
        // isPermanentDuration
        check(DurationUtil.isPermanentDuration("permanent"), "permanent");
        check(DurationUtil.isPermanentDuration("perm"), "perm");
        check(DurationUtil.isPermanentDuration("0"), "0 is permanent");
        check(DurationUtil.isPermanentDuration("forever"), "forever");
        check(!DurationUtil.isPermanentDuration("1d"), "1d not permanent");
        check(!DurationUtil.isPermanentDuration(null), "null not permanent");

        // escalateDuration: base * multiplier^(violation-1)
        eq(DurationUtil.escalateDuration("1d", 1, 2), "1d", "escalate v1");
        eq(DurationUtil.escalateDuration("1d", 2, 2), "2d", "escalate v2");
        eq(DurationUtil.escalateDuration("1d", 3, 2), "4d", "escalate v3");
        eq(DurationUtil.escalateDuration("2w", 2, 2), "4w", "escalate weeks");
        eq(DurationUtil.escalateDuration("1mo", 2, 3), "3mo", "escalate months (mo)");
        eq(DurationUtil.escalateDuration("1m", 2, 2), "2m", "escalate months (m)");
        eq(DurationUtil.escalateDuration("permanent", 5, 2), "permanent", "escalate permanent");

        // toSeconds — "m" means MONTH (regression guard for the old minute bug)
        eq(DurationUtil.toSeconds(1, "d"), 86400L, "1 day");
        eq(DurationUtil.toSeconds(1, "h"), 3600L, "1 hour");
        eq(DurationUtil.toSeconds(2, "w"), 1209600L, "2 weeks");
        eq(DurationUtil.toSeconds(1, "m"), 2592000L, "1 month via m");
        eq(DurationUtil.toSeconds(1, "mo"), 2592000L, "1 month via mo");

        // isDurationLonger
        check(DurationUtil.isDurationLonger("2d", "1d"), "2d > 1d");
        check(!DurationUtil.isDurationLonger("1d", "2d"), "1d !> 2d");
        check(DurationUtil.isDurationLonger("permanent", "1y"), "permanent > 1y");
        check(!DurationUtil.isDurationLonger("1d", "permanent"), "1d !> permanent");
        // 40 days (3.456M s) exceeds a 1-month (2.592M s) cap; 20 days does not
        check(DurationUtil.isDurationLonger("40d", "1m"), "40d > 1m month");
        check(!DurationUtil.isDurationLonger("20d", "1m"), "20d !> 1m month");

        // parsing helpers
        eq(DurationUtil.getDurationValue("64d"), 64, "value 64d");
        eq(DurationUtil.getDurationUnit("64d"), "d", "unit 64d");
        eq(DurationUtil.getDurationUnit("1mo"), "mo", "unit 1mo");

        System.out.println("All " + checks + " DurationUtil checks passed.");
    }
}
