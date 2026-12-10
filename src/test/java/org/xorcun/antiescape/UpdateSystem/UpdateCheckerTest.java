package org.xorcun.antiescape.UpdateSystem;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.xorcun.antiescape.UpdateSystem.UpdateChecker.VersionStatus.AHEAD;
import static org.xorcun.antiescape.UpdateSystem.UpdateChecker.VersionStatus.OUTDATED;
import static org.xorcun.antiescape.UpdateSystem.UpdateChecker.VersionStatus.UNKNOWN;
import static org.xorcun.antiescape.UpdateSystem.UpdateChecker.VersionStatus.UP_TO_DATE;

/** The in-game update notice compares the running version with the latest GitHub release tag. */
class UpdateCheckerTest {

    private static UpdateChecker.VersionStatus compare(String current, String latest) {
        return UpdateChecker.compareVersions(current, latest);
    }

    @Test
    void oldBetaServersSee200AsUpdate() {
        assertEquals(OUTDATED, compare("1.4.1-Beta", "2.0.0"));
        assertEquals(OUTDATED, compare("1.4.3-Beta", "2.0.0"));
        assertEquals(OUTDATED, compare("1.3-Beta", "2.0.0"));
    }

    @Test
    void sameVersion() {
        assertEquals(UP_TO_DATE, compare("2.0.0", "2.0.0"));
        assertEquals(UP_TO_DATE, compare("2.0.0", "v2.0.0"));
        assertEquals(UP_TO_DATE, compare("2.0", "2.0.0"));
    }

    @Test
    void releaseIsNewerThanItsPreReleases() {
        assertEquals(OUTDATED, compare("2.0.0-Beta", "2.0.0"));
        assertEquals(OUTDATED, compare("2.0.0-alpha", "2.0.0-Beta"));
        assertEquals(OUTDATED, compare("2.0.0-RC", "2.0.0"));
        assertEquals(AHEAD, compare("2.0.0", "2.0.0-Beta"));
    }

    @Test
    void numericNotAlphabeticOrder() {
        assertEquals(OUTDATED, compare("2.0.9", "2.0.10"));
        assertEquals(OUTDATED, compare("2.9.0", "2.10.0"));
        assertEquals(AHEAD, compare("2.1.0", "2.0.5"));
    }

    @Test
    void garbageIsUnknown() {
        assertEquals(UNKNOWN, compare("2.0.0", "latest"));
    }
}
