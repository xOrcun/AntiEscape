package org.xorcun.antiescape.transcript;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ControlTranscriptTest {

    private static final long T0 = 1765360931000L;

    @Test
    void renderCleansTextAndCountsDroppedLines() {
        ControlTranscript t = new ControlTranscript("Steve", T0, 3);
        t.add(T0, "§aKontrol başladı §f— Şüpheli: Steve");
        t.add(T0 + 1000, "Steve: R&D &e değil renk\nikinci satır");
        t.add(T0 + 2000, "Orcun: §cAnyDesk");
        t.add(T0 + 3000, "dropped 1");
        t.add(T0 + 4000, "dropped 2");
        assertEquals(3, t.size());

        String text = t.render("§6AntiEscape kontrol dökümü — Steve");
        assertTrue(text.startsWith("AntiEscape kontrol dökümü — Steve\n"), text);
        assertTrue(text.contains("] Kontrol başladı — Şüpheli: Steve\n"), "colour codes removed");
        assertTrue(text.contains("Steve: R&D &e değil renk ikinci satır\n"), "& kept, newline flattened");
        assertTrue(text.contains("... 2 more line(s) not recorded"));
        assertEquals("", ControlTranscript.clean(null));
    }

    @Test
    void concurrentWritersLoseNothing() throws InterruptedException {
        ControlTranscript t = new ControlTranscript("X", T0, 100000);
        Thread[] threads = new Thread[8];
        for (int i = 0; i < threads.length; i++) {
            threads[i] = new Thread(() -> {
                for (int k = 0; k < 1000; k++) t.add(T0, "m");
            });
            threads[i].start();
        }
        for (Thread thread : threads) thread.join();
        assertEquals(8000, t.size());
    }
}
