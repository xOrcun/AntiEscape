package org.xorcun.antiescape.storage;

import java.io.File;
import java.util.List;
import java.util.Map;

/**
 * Real round-trip check for HistoryDatabase against a temporary SQLite file.
 * Run: javac (with sqlite-jdbc on cp) && java org.xorcun.antiescape.storage.HistoryDatabaseTest
 */
public class HistoryDatabaseTest {

    private static void check(boolean condition, String label) {
        if (!condition) {
            System.out.println("FAIL: " + label);
            System.exit(1);
        }
    }

    public static void main(String[] args) throws Exception {
        File dbFile = File.createTempFile("ae-history-test", ".db");
        dbFile.deleteOnExit();
        String url = "jdbc:sqlite:" + dbFile.getAbsolutePath();

        HistoryDatabase db = new HistoryDatabase(url, null, null, "org.sqlite.JDBC");
        db.addRecord(new HistoryEntry("StaffA", "Cheater1", "01/01/2026 10:00", "01/01/2026 10:05", 300000L, false));
        db.addRecord(new HistoryEntry("StaffB", "Cheater1", "02/01/2026 11:00", "02/01/2026 11:10", 600000L, true));
        db.addRecord(new HistoryEntry("StaffA", "Cheater2", "03/01/2026 12:00", "03/01/2026 12:01", 60000L, false));

        List<HistoryEntry> c1 = db.getRecords("Cheater1");
        check(c1.size() == 2, "Cheater1 has 2 records");
        check(c1.get(0).controller.equals("StaffA"), "chronological order (first = StaffA)");
        check(c1.get(1).banned, "second record banned flag");
        check(c1.get(1).duration == 600000L, "duration round-trips");

        List<HistoryEntry> c2 = db.getRecords("Cheater2");
        check(c2.size() == 1, "Cheater2 has 1 record");

        check(db.getRecords("Nobody").isEmpty(), "unknown target returns empty");

        Map<String, List<HistoryEntry>> all = db.getAll();
        check(all.size() == 2, "getAll groups by 2 targets");
        check(all.get("Cheater1").size() == 2, "getAll Cheater1 count");
        db.close();

        // Reopen to confirm persistence across connections
        HistoryDatabase db2 = new HistoryDatabase(url, null, null, "org.sqlite.JDBC");
        check(db2.getRecords("Cheater1").size() == 2, "records persist after reopen");
        db2.close();

        System.out.println("All HistoryDatabase round-trip checks passed.");
    }
}
