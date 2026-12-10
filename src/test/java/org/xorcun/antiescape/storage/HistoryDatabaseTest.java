package org.xorcun.antiescape.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Round trip of control history through a real SQLite file. */
class HistoryDatabaseTest {

    @TempDir
    File dir;

    @Test
    void recordsRoundTripAndPersist() throws Exception {
        String url = "jdbc:sqlite:" + new File(dir, "history.db").getAbsolutePath();

        HistoryDatabase db = new HistoryDatabase(url, null, null, "org.sqlite.JDBC");
        db.addRecord(new HistoryEntry("StaffA", "Cheater1", "01/01/2026 10:00", "01/01/2026 10:05", 300000L, false));
        db.addRecord(new HistoryEntry("StaffB", "Cheater1", "02/01/2026 11:00", "02/01/2026 11:10", 600000L, true));
        db.addRecord(new HistoryEntry("StaffA", "Cheater2", "03/01/2026 12:00", "03/01/2026 12:01", 60000L, false));

        List<HistoryEntry> cheater1 = db.getRecords("Cheater1");
        assertEquals(2, cheater1.size());
        assertEquals("StaffA", cheater1.get(0).controller, "oldest record first");
        assertTrue(cheater1.get(1).banned);
        assertEquals(600000L, cheater1.get(1).duration);
        assertEquals(1, db.getRecords("Cheater2").size());
        assertTrue(db.getRecords("Nobody").isEmpty());

        Map<String, List<HistoryEntry>> all = db.getAll();
        assertEquals(2, all.size());
        assertEquals(2, all.get("Cheater1").size());
        db.close();

        HistoryDatabase reopened = new HistoryDatabase(url, null, null, "org.sqlite.JDBC");
        assertEquals(2, reopened.getRecords("Cheater1").size(), "records persist after reopening");
        reopened.close();
    }
}
