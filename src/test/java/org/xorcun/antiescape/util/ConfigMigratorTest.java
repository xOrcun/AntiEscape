package org.xorcun.antiescape.util;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Updating files from older releases: the bundled defaults (src/main/resources) are merged into the
 * files that 1.4.1-Beta and 1.4.3-Beta shipped (src/test/resources/migration/&lt;version&gt;).
 */
class ConfigMigratorTest {

    /** The same arguments the plugin passes, per file. */
    private static Map<String, String> renames(String file) {
        if (!file.equals("config.yml")) return Collections.emptyMap();
        Map<String, String> renames = new HashMap<>();
        renames.put("advanced-security.ip-lookup.api-key", "advanced-security.vpn-detection.api-key");
        return renames;
    }

    private static Set<String> alwaysDefault(String file) {
        return file.equals("config.yml") ? Collections.singleton("version") : Collections.emptySet();
    }

    private static String bundledPath(String file) {
        return file.endsWith("en.yml") || file.endsWith("tr.yml") ? "lang/" + file : file;
    }

    static String resource(String path) throws IOException {
        try (InputStream in = ConfigMigratorTest.class.getClassLoader().getResourceAsStream(path)) {
            assertNotNull(in, "missing resource " + path);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    static YamlConfiguration parse(String text) throws InvalidConfigurationException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(text);
        return yaml;
    }

    private static ConfigMigrator.Result merge(String file, String userText) throws Exception {
        return ConfigMigrator.merge(resource(bundledPath(file)), userText, renames(file), alwaysDefault(file));
    }

    static Stream<Arguments> oldFiles() {
        List<Arguments> list = new ArrayList<>();
        for (String version : Arrays.asList("1.4.1-Beta", "1.4.3-Beta")) {
            for (String file : Arrays.asList("config.yml", "webhook.yml", "en.yml", "tr.yml")) {
                list.add(Arguments.of(version, file));
            }
        }
        return list.stream();
    }

    @ParameterizedTest(name = "{1} from {0}")
    @MethodSource("oldFiles")
    void oldFileGetsEveryNewSettingAndKeepsItsValues(String version, String file) throws Exception {
        String userText = resource("migration/" + version + "/" + file);
        YamlConfiguration defaults = parse(resource(bundledPath(file)));
        YamlConfiguration user = parse(userText);

        ConfigMigrator.Result result = merge(file, userText);
        if (result.text == null) {
            // Nothing new for this file: every default must already be there.
            for (String path : defaults.getKeys(true)) assertTrue(user.contains(path), path);
            return;
        }
        YamlConfiguration merged = parse(result.text);

        for (String path : defaults.getKeys(true)) {
            assertTrue(merged.contains(path), "default missing after migration: " + path);
        }
        for (String path : user.getKeys(true)) {
            if (user.isConfigurationSection(path) || !defaults.contains(path)
                    || defaults.isConfigurationSection(path) || alwaysDefault(file).contains(path)) continue;
            assertEquals(String.valueOf(user.get(path)), String.valueOf(merged.get(path)), "value changed: " + path);
        }
        if (file.equals("config.yml")) {
            assertEquals(defaults.getString("version"), merged.getString("version"), "version is updated");
        }
        assertNull(merge(file, result.text).text, "a second run changes nothing");
    }

    @Test
    void customisedConfigKeepsOwnerValuesEvenWithoutComments() throws Exception {
        YamlConfiguration owner = parse(resource("migration/1.4.1-Beta/config.yml"));
        owner.set("debug", true);
        owner.set("language", "tr");
        owner.set("advanced-security.vpn-detection.api-key", "abc123");
        owner.set("control-location", "world,1.5,64.0,-3.2,90.0,0.0");
        List<String> questions = Arrays.asList("&eAnyDesk kodunu at: #1 öncelik, 'hemen'", "&eİkinci soru");
        owner.set("advanced-control.questions", questions);
        String ownerText = owner.saveToString(); // saveConfig() drops all comments

        String defaultText = resource("config.yml");
        ConfigMigrator.Result result = merge("config.yml", ownerText);
        YamlConfiguration merged = parse(result.text);

        assertTrue(merged.getBoolean("debug"));
        assertEquals("tr", merged.getString("language"));
        assertEquals("abc123", merged.getString("advanced-security.ip-lookup.api-key"), "renamed setting carried over");
        assertEquals("world,1.5,64.0,-3.2,90.0,0.0", merged.getString("control-location"));
        assertEquals(questions, merged.getStringList("advanced-control.questions"));
        String firstComment = defaultText.split("\n")[0];
        assertTrue(firstComment.startsWith("#") && result.text.contains(firstComment), "comments come back");
    }

    @Test
    void languageFileKeepsEditedMessagesAndRestoresRemovedOnes() throws Exception {
        String bundled = resource("lang/en.yml");
        YamlConfiguration defaults = parse(bundled);
        YamlConfiguration user = parse(bundled);
        user.set("no-permission", null);
        user.set("config-reloaded", null);
        String tricky = "&cBu çok uzun bir mesaj: \"tırnak\", 'tek tırnak', # diyez, %player% ve: iki nokta;"
                + " satır kaydırma olmasın diye yüz karakteri geçen bir metin burada.";
        user.set("no-player", tricky);
        user.set("no-prefix.true", "Tabii"); // the "yes:" key, as Bukkit sees it

        ConfigMigrator.Result result = ConfigMigrator.merge(bundled, user.saveToString(),
                Collections.emptyMap(), Collections.emptySet());
        YamlConfiguration merged = parse(result.text);

        assertEquals(Arrays.asList("no-permission", "config-reloaded"), result.added);
        assertEquals(defaults.getString("no-permission"), merged.getString("no-permission"));
        assertEquals(tricky, merged.getString("no-player"));
        assertEquals("Tabii", merged.getString("no-prefix.true"), "custom yes/no text survives");
    }

    @Test
    void webhookEmbedFieldEditsAreKept() throws Exception {
        String bundled = resource("webhook.yml");
        YamlConfiguration defaults = parse(bundled);
        String fieldsKey = null;
        String leafKey = null;
        for (String key : defaults.getKeys(true)) {
            if (fieldsKey == null && defaults.isList(key) && !defaults.getMapList(key).isEmpty()) fieldsKey = key;
            if (leafKey == null && defaults.isString(key)) leafKey = key;
        }
        assertNotNull(fieldsKey);
        YamlConfiguration user = parse(bundled);
        List<Map<?, ?>> fields = new ArrayList<>(defaults.getMapList(fieldsKey));
        Map<String, Object> first = new LinkedHashMap<>();
        for (Map.Entry<?, ?> e : fields.get(0).entrySet()) first.put(String.valueOf(e.getKey()), e.getValue());
        first.put("name", "Oyuncu Adı");
        fields.set(0, first);
        user.set(fieldsKey, fields);
        user.set(leafKey, null);

        ConfigMigrator.Result result = ConfigMigrator.merge(bundled, user.saveToString(),
                Collections.emptyMap(), Collections.emptySet());
        YamlConfiguration merged = parse(result.text);

        assertEquals(Collections.singletonList(leafKey), result.added);
        assertEquals("Oyuncu Adı", merged.getMapList(fieldsKey).get(0).get("name"));
        assertEquals(fields.size(), merged.getMapList(fieldsKey).size());
    }

    @Test
    void currentFilesAreLeftAlone() throws Exception {
        for (String file : Arrays.asList("config.yml", "webhook.yml", "en.yml", "tr.yml")) {
            assertNull(merge(file, resource(bundledPath(file))).text, file);
        }
    }

    @Test
    void brokenYamlIsRefusedNotOverwritten() {
        assertThrows(InvalidConfigurationException.class,
                () -> merge("config.yml", "debug: [unclosed\n  x: : :"));
    }

    @Test
    void yesNoKeysResolveLikeBukkit() {
        for (String yes : Arrays.asList("yes", "Yes", "YES", "true", "on", "ON")) {
            assertEquals("true", ConfigMigrator.resolveKey(yes), yes);
        }
        for (String no : Arrays.asList("no", "No", "false", "off", "OFF")) {
            assertEquals("false", ConfigMigrator.resolveKey(no), no);
        }
        assertEquals("unknown", ConfigMigrator.resolveKey("unknown"));
        assertEquals("yesterday", ConfigMigrator.resolveKey("yesterday"));
    }
}
