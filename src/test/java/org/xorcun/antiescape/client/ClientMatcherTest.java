package org.xorcun.antiescape.client;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ClientMatcherTest {

    /** A brand payload as the client sends it: VarInt length, then UTF-8. */
    private static byte[] brand(String text) {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int v = bytes.length;
        while ((v & ~0x7F) != 0) {
            out.write((v & 0x7F) | 0x80);
            v >>>= 7;
        }
        out.write(v);
        out.write(bytes, 0, bytes.length);
        return out.toByteArray();
    }

    @Test
    void decodesBrands() {
        assertEquals("vanilla", ClientMatcher.decodeBrand(brand("vanilla")));
        assertEquals("fabric", ClientMatcher.decodeBrand(brand("fabric")));
        assertEquals("lunarclient:1.2.3", ClientMatcher.decodeBrand(brand("lunarclient:1.2.3")));
        assertEquals("vanilla", ClientMatcher.decodeBrand("vanilla".getBytes(StandardCharsets.UTF_8)), "no length prefix");
    }

    @Test
    void longBrandIsCapped() {
        String longBrand = new String(new char[200]).replace('\0', 'x'); // needs a two-byte VarInt
        assertEquals(ClientMatcher.MAX_BRAND_LENGTH, ClientMatcher.decodeBrand(brand(longBrand)).length());
    }

    @Test
    void emptyAndMalformedInput() {
        assertNull(ClientMatcher.decodeBrand(null));
        assertNull(ClientMatcher.decodeBrand(new byte[0]));
        assertNull(ClientMatcher.decodeBrand(brand("")));
        assertDoesNotThrow(() -> ClientMatcher.decodeBrand(new byte[]{-1, -1, -1, -1, -1, -1}));
    }

    @Test
    void colourAndControlCharactersAreRemoved() {
        assertEquals("forge", ClientMatcher.decodeBrand(brand("§cfor\nge")));
    }

    @Test
    void matching() {
        List<String> none = Collections.emptyList();
        assertNull(ClientMatcher.match("vanilla", Arrays.asList("fabric:x"), none, none), "empty lists never match");
        assertEquals("brand \"Wurst-Client\"",
                ClientMatcher.match("Wurst-Client", none, Arrays.asList(" wurst "), none), "case-insensitive, trimmed");
        assertEquals("channel \"meteor-client:x\"", ClientMatcher.match("fabric",
                Arrays.asList("fabric:registry/sync", "meteor-client:x"), none, Arrays.asList("METEOR")));
        assertNull(ClientMatcher.match(null, null, Arrays.asList("x"), Arrays.asList("y")));
        assertNull(ClientMatcher.match("vanilla", none, Arrays.asList("", "  "), none), "blank patterns ignored");
        assertNull(ClientMatcher.match("vanilla", none, Arrays.asList((String) null), none), "null pattern ignored");
    }
}
