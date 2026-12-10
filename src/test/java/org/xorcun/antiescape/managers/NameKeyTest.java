package org.xorcun.antiescape.managers;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NameKeyTest {

    @Test
    void playerNameKeysIgnoreCaseAndLocale() {
        assertEquals("irfan", AdvancedSecurityManager.nameKey("Irfan"));
        assertEquals("irfan", AdvancedSecurityManager.nameKey("IRFAN"));
        // written by an older version on a Turkish-locale server
        assertEquals("irfan", AdvancedSecurityManager.nameKey("ırfan"));
        assertEquals("steve_123", AdvancedSecurityManager.nameKey("Steve_123"));
    }
}
