package org.xorcun.antiescape.integrations;

import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Grim / Vulcan event reading (against stand-in API classes) and the flag threshold logic. */
class AntiCheatTest {

    private final UUID id = UUID.randomUUID();

    @Test
    void readsGrimFlags() throws Exception {
        AntiCheatProvider.Flag flag = AntiCheatProvider.GRIM.read(new ac.grim.grimac.api.events.FlagEvent(id, "Steve", "Reach"));
        assertEquals(id, flag.playerId);
        assertEquals("Steve", flag.playerName);
        assertEquals("Reach", flag.check);
        // second read goes through the cached methods
        assertEquals("Timer", AntiCheatProvider.GRIM.read(new ac.grim.grimac.api.events.FlagEvent(id, "Steve", "Timer")).check);
    }

    @Test
    void readsVulcanFlags() throws Exception {
        Player player = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
                (proxy, method, args) -> method.getName().equals("getUniqueId") ? id
                        : method.getName().equals("getName") ? "Steve" : null);
        AntiCheatProvider.Flag flag = AntiCheatProvider.VULCAN.read(new me.frep.vulcan.api.event.VulcanFlagEvent(player, "Speed"));
        assertEquals(id, flag.playerId);
        assertEquals("Steve", flag.playerName);
        assertEquals("Speed", flag.check);
    }

    @Test
    void alertsAtThresholdThenWaitsForCooldown() {
        FlagTracker tracker = new FlagTracker();
        tracker.configure(10, 60, 300, Arrays.asList("BadPacketsN"));
        long now = 1_000_000;
        for (int i = 0; i < 9; i++) assertNull(tracker.record(id, "Steve", "Grim", "Reach", now + i));
        assertNull(tracker.record(id, "Steve", "Grim", "badpacketsn", now + 9), "ignored checks don't count");

        FlagTracker.Alert alert = tracker.record(id, "Steve", "Grim", "Timer", now + 10);
        assertNotNull(alert);
        assertEquals(10, alert.count);
        assertEquals("Grim: Reach ×9, Timer ×1", alert.summary());

        for (int i = 0; i < 20; i++) assertNull(tracker.record(id, "Steve", "Grim", "Reach", now + 100 + i), "cooldown");

        long later = now + 301_000;
        for (int i = 0; i < 9; i++) tracker.record(id, "Steve", "Vulcan", "Speed", later + i);
        FlagTracker.Alert again = tracker.record(id, "Steve", "Grim", "Reach", later + 9);
        assertNotNull(again, "alerts again after the cooldown");
        assertEquals("Vulcan: Speed ×9; Grim: Reach ×1", again.summary());
    }

    @Test
    void oldFlagsLeaveTheWindow() {
        FlagTracker tracker = new FlagTracker();
        tracker.configure(3, 60, 0, Collections.emptyList());
        UUID alex = UUID.randomUUID();
        tracker.record(alex, "Alex", "Grim", "A", 0);
        tracker.record(alex, "Alex", "Grim", "A", 1000);
        assertNull(tracker.record(alex, "Alex", "Grim", "A", 70_000));
        assertNull(tracker.record(alex, "Alex", "Grim", "A", 71_000));
        assertNotNull(tracker.record(alex, "Alex", "Grim", "A", 72_000));
    }

    @Test
    void exactlyOneAlertUnderConcurrency() throws InterruptedException {
        FlagTracker tracker = new FlagTracker();
        tracker.configure(50, 60, 300, Collections.emptyList());
        UUID bob = UUID.randomUUID();
        AtomicInteger alerts = new AtomicInteger();
        ExecutorService pool = Executors.newFixedThreadPool(8);
        for (int t = 0; t < 8; t++) {
            pool.submit(() -> {
                for (int i = 0; i < 1000; i++) {
                    if (tracker.record(bob, "Bob", "Grim", "Reach", 5_000_000) != null) alerts.incrementAndGet();
                }
            });
        }
        pool.shutdown();
        assertTrue(pool.awaitTermination(30, TimeUnit.SECONDS));
        assertEquals(1, alerts.get());
    }
}
