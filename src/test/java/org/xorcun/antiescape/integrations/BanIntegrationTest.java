package org.xorcun.antiescape.integrations;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** LiteBans / AdvancedBan lookups, against stand-in API classes. */
class BanIntegrationTest {

    private final ClassLoader loader = BanIntegrationTest.class.getClassLoader();
    private final UUID banned = litebans.api.Database.BANNED;

    @Test
    void liteBans() throws Exception {
        BanIntegration.Checker liteBans = BanIntegration.liteBansChecker(loader);
        assertTrue(liteBans.isBanned("Cheater1", banned));
        assertFalse(liteBans.isBanned("Clean", UUID.randomUUID()));
        assertFalse(liteBans.isBanned("Old", null), "unknown UUID: not banned, no crash");
    }

    @Test
    void advancedBan() throws Exception {
        BanIntegration.Checker advancedBan = BanIntegration.advancedBanChecker(loader);
        assertTrue(advancedBan.isBanned("Cheater2", null));
        assertFalse(advancedBan.isBanned("Clean", null));
        assertFalse(advancedBan.isBanned("ghost", null), "name with no UUID");
    }

    @Test
    void combinedLookup() throws Exception {
        BanIntegration integration = new BanIntegration(null);
        assertFalse(integration.hasCheckers());
        assertTrue(integration.findBanned(Collections.singletonMap("x", banned)).isEmpty());

        integration.useCheckers(Arrays.asList(BanIntegration.liteBansChecker(loader), BanIntegration.advancedBanChecker(loader)));
        Map<String, UUID> accounts = new LinkedHashMap<>();
        accounts.put("Cheater1", banned);
        accounts.put("Clean", UUID.randomUUID());
        accounts.put("Cheater2", null);
        accounts.put("Old", null);
        assertEquals(Arrays.asList("Cheater1", "Cheater2"), integration.findBanned(accounts));
    }
}
