package org.xorcun.antiescape.client;

import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Locale;

/** Pure helpers for client detection: decoding the brand payload and matching the configured lists. No Bukkit dependency. */
public final class ClientMatcher {

    /** Longest brand we keep; anything longer is cut (the client controls this string). */
    static final int MAX_BRAND_LENGTH = 64;

    private ClientMatcher() {
    }

    /**
     * Decodes a minecraft:brand payload: a VarInt length followed by that many UTF-8 bytes.
     * Falls back to the raw bytes as UTF-8 if the length prefix doesn't fit.
     */
    public static String decodeBrand(byte[] data) {
        if (data == null || data.length == 0) return null;
        int length = 0;
        int position = 0;
        int shift = 0;
        boolean prefixOk = false;
        while (position < data.length && position < 5) {
            byte b = data[position++];
            length |= (b & 0x7F) << shift;
            if ((b & 0x80) == 0) {
                prefixOk = true;
                break;
            }
            shift += 7;
        }
        String brand;
        if (prefixOk && length >= 0 && length <= data.length - position) {
            brand = new String(data, position, length, StandardCharsets.UTF_8);
        } else {
            brand = new String(data, StandardCharsets.UTF_8);
        }
        return sanitize(brand);
    }

    /** Drops colour codes and control characters and limits the length; the client can send anything here. */
    public static String sanitize(String brand) {
        if (brand == null) return null;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < brand.length() && sb.length() < MAX_BRAND_LENGTH; i++) {
            char c = brand.charAt(i);
            if (c == '§') {
                i++; // skip the colour code's next character too
                continue;
            }
            if (!Character.isISOControl(c)) sb.append(c);
        }
        String result = sb.toString().trim();
        return result.isEmpty() ? null : result;
    }

    /**
     * Returns a short description of the first configured pattern the client matches
     * (case-insensitive "contains"), e.g. {@code brand "wurst"} or {@code channel "meteor-client:x"}, or null.
     */
    public static String match(String brand, Collection<String> channels,
                               Collection<String> brandPatterns, Collection<String> channelPatterns) {
        if (brand != null) {
            String lower = brand.toLowerCase(Locale.ROOT);
            for (String pattern : brandPatterns) {
                if (isUsable(pattern) && lower.contains(pattern.trim().toLowerCase(Locale.ROOT))) {
                    return "brand \"" + brand + "\"";
                }
            }
        }
        if (channels != null) {
            for (String channel : channels) {
                String lower = channel.toLowerCase(Locale.ROOT);
                for (String pattern : channelPatterns) {
                    if (isUsable(pattern) && lower.contains(pattern.trim().toLowerCase(Locale.ROOT))) {
                        return "channel \"" + channel + "\"";
                    }
                }
            }
        }
        return null;
    }

    private static boolean isUsable(String pattern) {
        return pattern != null && !pattern.trim().isEmpty();
    }
}
