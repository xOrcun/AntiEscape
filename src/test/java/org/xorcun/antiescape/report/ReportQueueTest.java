package org.xorcun.antiescape.report;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReportQueueTest {

    private final UUID steve = UUID.randomUUID();
    private final UUID alex = UUID.randomUUID();
    private final UUID r1 = UUID.randomUUID();
    private final UUID r2 = UUID.randomUUID();

    @Test
    void newAddedAndDuplicateReports() {
        ReportQueue q = new ReportQueue();
        assertEquals(ReportQueue.AddResult.NEW, q.add(steve, "Steve", r1, "R1", "fly", 1000));
        assertEquals(ReportQueue.AddResult.DUPLICATE, q.add(steve, "Steve", r1, "R1", "fly again", 2000));
        assertEquals(ReportQueue.AddResult.ADDED, q.add(steve, "Steve", r2, "R2", "kill aura", 3000));
        assertEquals(2, q.get(steve).getCount());
        assertEquals(2, q.get(steve).getEntries().size());
    }

    @Test
    void mostReportedFirstThenNewest() {
        ReportQueue q = new ReportQueue();
        q.add(steve, "Steve", r1, "R1", "fly", 1000);
        q.add(steve, "Steve", r2, "R2", "fly", 2000);
        q.add(alex, "Alex", r1, "R1", "speed", 5000);
        q.add(UUID.randomUUID(), "Bob", r1, "R1", "x", 6000);
        List<ReportQueue.Report> sorted = q.sorted();
        assertEquals("Steve", sorted.get(0).getTargetName());
        assertEquals("Bob", sorted.get(1).getTargetName());
        assertEquals("Alex", sorted.get(2).getTargetName());
    }

    @Test
    void expiry() {
        ReportQueue q = new ReportQueue();
        q.add(steve, "Steve", r1, "R1", "fly", 1000);
        q.add(alex, "Alex", r1, "R1", "fly", 6000);
        assertEquals(2, q.expire(6000 + 3_600_000L + 1, 3_600_000L));
        assertEquals(0, q.size());
        q.add(steve, "Steve", r1, "R1", "a", 0);
        assertEquals(0, q.expire(10, 0), "0 means never expire");
    }

    @Test
    void resolveOnlyOnce() {
        ReportQueue q = new ReportQueue();
        q.add(steve, "Steve", r1, "R1", "a", 0);
        assertNotNull(q.resolve(steve));
        assertNull(q.resolve(steve));
    }

    @Test
    void entriesAreCappedButCountKeepsGoing() {
        ReportQueue q = new ReportQueue();
        for (int i = 0; i < 30; i++) q.add(alex, "Alex", UUID.randomUUID(), "P" + i, "r", i);
        assertEquals(30, q.get(alex).getCount());
        assertEquals(ReportQueue.MAX_ENTRIES, q.get(alex).getEntries().size());
    }

    @Test
    void restoreFromStorage() {
        ReportQueue q = new ReportQueue();
        q.restore(steve, "Steve", 5, 1, 2, Arrays.asList(new ReportQueue.Entry(r1, "R1", "x", 1)));
        assertEquals(5, q.get(steve).getCount());
        assertEquals(1, q.get(steve).getEntries().size());
    }

    @Test
    void reasonsAreCleaned() {
        assertEquals("fly hack", ReportManager.clean("  §cfly\nhack  "));
        assertEquals(100, ReportManager.clean(new String(new char[300]).replace('\0', 'a')).length());
        assertTrue(ReportManager.clean(null).isEmpty());
    }
}
