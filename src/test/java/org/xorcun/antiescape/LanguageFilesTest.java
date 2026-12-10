package org.xorcun.antiescape;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.xorcun.antiescape.api.event.ControlEndEvent;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Every message the code asks for exists, and both languages have the same keys. */
class LanguageFilesTest {

    private static final String[] LANGUAGES = {"en", "tr"};

    /** Calls that read a language key given as a whole string literal (not "prefix-" + something). */
    private static final Pattern LANG_CALL = Pattern.compile(
            "\\b(?:getLangMessage|getLangMessageNoPrefix|getLangMessageList|getLangMessageListNoPrefix|msg|chat)"
                    + "\\(\\s*\"([A-Za-z0-9_.-]+)\"\\s*[,)]");

    private static YamlConfiguration lang(String code) {
        return YamlConfiguration.loadConfiguration(new File("src/main/resources/lang/" + code + ".yml"));
    }

    private static Set<String> leaves(YamlConfiguration yaml) {
        Set<String> keys = new TreeSet<>();
        for (String key : yaml.getKeys(true)) if (!yaml.isConfigurationSection(key)) keys.add(key);
        return keys;
    }

    @Test
    void englishAndTurkishHaveTheSameKeys() {
        Set<String> en = leaves(lang("en"));
        Set<String> tr = leaves(lang("tr"));
        Set<String> onlyEn = new TreeSet<>(en);
        onlyEn.removeAll(tr);
        Set<String> onlyTr = new TreeSet<>(tr);
        onlyTr.removeAll(en);
        assertTrue(onlyEn.isEmpty(), "missing in tr.yml: " + onlyEn);
        assertTrue(onlyTr.isEmpty(), "missing in en.yml: " + onlyTr);
    }

    @Test
    void sameKeysHaveTheSameShape() {
        YamlConfiguration en = lang("en");
        YamlConfiguration tr = lang("tr");
        List<String> different = new ArrayList<>();
        for (String key : leaves(en)) {
            if (tr.contains(key) && en.isList(key) != tr.isList(key)) different.add(key);
        }
        assertTrue(different.isEmpty(), "list in one language, text in the other: " + different);
    }

    @Test
    void everyMessageUsedInCodeExists() throws IOException {
        Set<String> used = new TreeSet<>();
        try (Stream<Path> files = Files.walk(Paths.get("src/main/java"))) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).collect(Collectors.toList())) {
                Matcher m = LANG_CALL.matcher(new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
                while (m.find()) used.add(m.group(1));
            }
        }
        assertTrue(used.size() > 100, "the scan should find the plugin's messages, found " + used.size());
        for (String code : LANGUAGES) {
            YamlConfiguration yaml = lang(code);
            Set<String> missing = used.stream().filter(k -> !yaml.contains(k)).collect(Collectors.toCollection(TreeSet::new));
            assertEquals(new TreeSet<String>(), missing, "keys used in code but missing in " + code + ".yml");
        }
    }

    @Test
    void everyControlEndReasonHasATranscriptMessage() {
        for (String code : LANGUAGES) {
            YamlConfiguration yaml = lang(code);
            for (ControlEndEvent.Reason reason : ControlEndEvent.Reason.values()) {
                String key = org.xorcun.antiescape.transcript.TranscriptManager.reasonKey(reason);
                assertTrue(yaml.isString(key), key + " in " + code + ".yml");
            }
        }
    }
}
