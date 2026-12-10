package org.xorcun.antiescape.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ban durations: escalation, units and comparisons. */
class DurationUtilTest {

    @Test
    void permanentDurations() {
        assertTrue(DurationUtil.isPermanentDuration("permanent"));
        assertTrue(DurationUtil.isPermanentDuration("perm"));
        assertTrue(DurationUtil.isPermanentDuration("0"));
        assertTrue(DurationUtil.isPermanentDuration("forever"));
        assertFalse(DurationUtil.isPermanentDuration("1d"));
        assertFalse(DurationUtil.isPermanentDuration(null));
    }

    @Test
    void escalationMultipliesPerViolation() {
        assertEquals("1d", DurationUtil.escalateDuration("1d", 1, 2));
        assertEquals("2d", DurationUtil.escalateDuration("1d", 2, 2));
        assertEquals("4d", DurationUtil.escalateDuration("1d", 3, 2));
        assertEquals("4w", DurationUtil.escalateDuration("2w", 2, 2));
        assertEquals("3mo", DurationUtil.escalateDuration("1mo", 2, 3));
        assertEquals("2m", DurationUtil.escalateDuration("1m", 2, 2));
        assertEquals("permanent", DurationUtil.escalateDuration("permanent", 5, 2));
    }

    @Test
    void unitsToSeconds() {
        assertEquals(86400L, DurationUtil.toSeconds(1, "d"));
        assertEquals(3600L, DurationUtil.toSeconds(1, "h"));
        assertEquals(1209600L, DurationUtil.toSeconds(2, "w"));
        // "m" means month, not minute (regression guard for the old bug)
        assertEquals(2592000L, DurationUtil.toSeconds(1, "m"));
        assertEquals(2592000L, DurationUtil.toSeconds(1, "mo"));
    }

    @Test
    void compareDurations() {
        assertTrue(DurationUtil.isDurationLonger("2d", "1d"));
        assertFalse(DurationUtil.isDurationLonger("1d", "2d"));
        assertTrue(DurationUtil.isDurationLonger("permanent", "1y"));
        assertFalse(DurationUtil.isDurationLonger("1d", "permanent"));
        // 40 days exceeds a one-month cap, 20 days does not
        assertTrue(DurationUtil.isDurationLonger("40d", "1m"));
        assertFalse(DurationUtil.isDurationLonger("20d", "1m"));
    }

    @Test
    void parsing() {
        assertEquals(64, DurationUtil.getDurationValue("64d"));
        assertEquals("d", DurationUtil.getDurationUnit("64d"));
        assertEquals("mo", DurationUtil.getDurationUnit("1mo"));
    }
}
