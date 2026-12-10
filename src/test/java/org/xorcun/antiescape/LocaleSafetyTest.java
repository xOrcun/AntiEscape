package org.xorcun.antiescape;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The plugin must behave the same on a server whose system language is Turkish. There,
 * "TIME_LIMIT".toLowerCase() is "tıme_lımıt" and "blindness".toUpperCase() is "BLİNDNESS",
 * and String.format("%.2f") writes "1,50". The build runs every test with a Turkish locale (pom.xml).
 */
class LocaleSafetyTest {

    private static final Pattern DEFAULT_LOCALE_CASE = Pattern.compile("\\.to(?:Lower|Upper)Case\\(\\)");
    private static final Pattern DEFAULT_LOCALE_DECIMAL = Pattern.compile("String\\.format\\(\\s*\"[^\"]*%[0-9]*\\.[0-9]+f");

    @Test
    void testsRunWithTurkishLocale() {
        assertEquals("tr", Locale.getDefault().getLanguage(), "surefire argLine sets -Duser.language=tr");
    }

    @Test
    void noLocaleDependentCaseOrDecimalFormatting() throws IOException {
        List<String> problems = new ArrayList<>();
        try (Stream<Path> files = Files.walk(Paths.get("src/main/java"))) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).collect(Collectors.toList())) {
                List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
                for (int i = 0; i < lines.size(); i++) {
                    Matcher c = DEFAULT_LOCALE_CASE.matcher(lines.get(i));
                    Matcher d = DEFAULT_LOCALE_DECIMAL.matcher(lines.get(i));
                    if (c.find() || d.find()) problems.add(file.getFileName() + ":" + (i + 1) + "  " + lines.get(i).trim());
                }
            }
        }
        assertTrue(problems.isEmpty(), "use Locale.ROOT:\n" + String.join("\n", problems));
    }
}
