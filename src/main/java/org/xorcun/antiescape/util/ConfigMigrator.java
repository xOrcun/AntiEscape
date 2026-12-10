package org.xorcun.antiescape.util;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Adds settings that are new in this version to a server's existing YAML file
 * (config.yml, lang/*.yml, webhook.yml) without losing anything the owner changed.
 *
 * The new file is the bundled default (with all its comments) with every one of the owner's
 * values written back into it. Runs only when keys are missing, backs the old file up to
 * backups/ first, and refuses to write if the result would not hold every one of the owner's values.
 */
public final class ConfigMigrator {

    private static final Pattern KEY_LINE = Pattern.compile("^( *)([^\\s#'\"\\-][^:#]*?):(?: (.*))?$");

    private ConfigMigrator() {}

    /** Outcome of {@link #merge}. {@code text} is null when nothing needs to change. */
    public static final class Result {
        public final String text;
        public final List<String> added;
        public final List<String> notCarriedOver;

        Result(String text, List<String> added, List<String> notCarriedOver) {
            this.text = text;
            this.added = added;
            this.notCarriedOver = notCarriedOver;
        }
    }

    /**
     * Migrates one file in the plugin's data folder against the bundled resource of the same path.
     *
     * @param renames       new path → old path, for settings that moved (the old value is carried over)
     * @param alwaysDefault paths that must always take the bundled value (e.g. "version")
     * @return true if the file was rewritten
     */
    public static boolean migrate(JavaPlugin plugin, String resourcePath,
                                  Map<String, String> renames, Set<String> alwaysDefault) {
        File file = new File(plugin.getDataFolder(), resourcePath);
        if (!file.exists()) return false;

        try (InputStream in = plugin.getResource(resourcePath)) {
            if (in == null) return false; // e.g. a custom language with no bundled default

            String defaultText = readAll(in);
            String userText = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);

            Result result = merge(defaultText, userText, renames, alwaysDefault);
            if (result.text == null) return false;

            File backupDir = new File(plugin.getDataFolder(), "backups");
            if (!backupDir.exists() && !backupDir.mkdirs()) {
                throw new IOException("could not create " + backupDir);
            }
            String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss").format(new Date());
            String baseName = resourcePath.replace('/', '-').replaceAll("\\.yml$", "");
            File backup = new File(backupDir, baseName + "-" + stamp + ".yml");
            Files.copy(file.toPath(), backup.toPath());
            Files.write(file.toPath(), result.text.getBytes(StandardCharsets.UTF_8));

            Bukkit.getConsoleSender().sendMessage("§8[§eAntiEscape§8] §a" + resourcePath + " updated: "
                    + result.added.size() + " new setting(s) added. Your values were kept (backup: backups/" + backup.getName() + ").");
            if (!result.notCarriedOver.isEmpty()) {
                Bukkit.getConsoleSender().sendMessage("§8[§eAntiEscape§8] §e" + resourcePath
                        + ": these old settings are no longer used and were left in the backup only: "
                        + String.join(", ", result.notCarriedOver));
            }
            return true;
        } catch (InvalidConfigurationException e) {
            Bukkit.getConsoleSender().sendMessage("§8[§eAntiEscape§8] §c" + resourcePath
                    + " has a YAML error, so it was not updated: " + e.getMessage());
        } catch (Exception e) {
            Bukkit.getConsoleSender().sendMessage("§8[§eAntiEscape§8] §c" + resourcePath
                    + " could not be updated (" + e.getMessage() + "). It was left unchanged.");
        }
        return false;
    }

    /**
     * Pure merge, no file access. Returns a Result whose text is null when no key is missing.
     *
     * @throws InvalidConfigurationException if the user's text is not valid YAML
     * @throws IllegalStateException         if the merged text would not hold the user's values
     */
    public static Result merge(String defaultText, String userText,
                               Map<String, String> renames, Set<String> alwaysDefault)
            throws InvalidConfigurationException {
        YamlConfiguration defaults = new YamlConfiguration();
        defaults.loadFromString(defaultText);
        YamlConfiguration user = new YamlConfiguration();
        user.loadFromString(userText); // throws on broken YAML, so a broken file is never overwritten

        for (Map.Entry<String, String> rename : renames.entrySet()) {
            if (!user.contains(rename.getKey()) && user.contains(rename.getValue())) {
                user.set(rename.getKey(), user.get(rename.getValue()));
            }
        }

        List<String> added = new ArrayList<>();
        for (String path : defaults.getKeys(true)) {
            if (!defaults.isConfigurationSection(path) && !user.contains(path)) added.add(path);
        }
        if (added.isEmpty()) return new Result(null, Collections.emptyList(), Collections.emptyList());

        List<String> notCarriedOver = new ArrayList<>();
        for (String path : user.getKeys(true)) {
            if (user.isConfigurationSection(path) || renames.containsValue(path)) continue;
            if (!defaults.contains(path) || defaults.isConfigurationSection(path)) notCarriedOver.add(path);
        }

        String merged = render(defaultText, defaults, user, alwaysDefault);
        verify(merged, defaults, user, alwaysDefault);
        return new Result(merged, added, notCarriedOver);
    }

    // Walks the default text line by line, keeping it verbatim except where the user's value differs.
    private static String render(String defaultText, YamlConfiguration defaults,
                                 YamlConfiguration user, Set<String> alwaysDefault) {
        String[] lines = defaultText.replace("\r\n", "\n").split("\n", -1);
        StringBuilder out = new StringBuilder();
        List<Integer> indents = new ArrayList<>();
        List<String> keys = new ArrayList<>();

        int i = 0;
        while (i < lines.length) {
            String line = lines[i];
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                out.append(line).append('\n');
                i++;
                continue;
            }

            Matcher m = KEY_LINE.matcher(line);
            if (!m.matches()) throw new IllegalStateException("unsupported line in default file: " + line);

            int indent = m.group(1).length();
            String key = m.group(2).trim();
            String pathKey = resolveKey(key);
            while (!indents.isEmpty() && indents.get(indents.size() - 1) >= indent) {
                indents.remove(indents.size() - 1);
                keys.remove(keys.size() - 1);
            }
            String path = keys.isEmpty() ? pathKey : String.join(".", keys) + "." + pathKey;

            int end = blockEnd(lines, i, indent);

            if (defaults.isConfigurationSection(path)) {
                out.append(line).append('\n');
                indents.add(indent);
                keys.add(pathKey);
                i++;
                continue;
            }

            Object userValue = user.get(path);
            boolean keepDefault = alwaysDefault.contains(path)
                    || userValue == null
                    || userValue instanceof ConfigurationSection
                    || Objects.equals(userValue, defaults.get(path));

            if (keepDefault) {
                for (int j = i; j < end; j++) out.append(lines[j]).append('\n');
            } else {
                out.append(dump(key, userValue, indent, inlineComment(m.group(3))));
            }
            i = end;
        }

        // Every line was written with a '\n' after it; the last one has no newline in the source
        return out.substring(0, out.length() - 1);
    }

    // Index just past the value of the key on line `start`: its block-list items and nested lines.
    private static int blockEnd(String[] lines, int start, int indent) {
        int last = start;
        for (int j = start + 1; j < lines.length; j++) {
            String t = lines[j].trim();
            if (t.isEmpty() || t.startsWith("#")) continue;
            int ind = lines[j].length() - lines[j].replaceAll("^ +", "").length();
            if (ind > indent || (ind == indent && t.startsWith("- "))) {
                last = j;
            } else {
                break;
            }
        }
        return last + 1;
    }

    // "value # comment" → " # comment", respecting quotes. Null when there is none.
    private static String inlineComment(String rest) {
        if (rest == null) return null;
        char quote = 0;
        for (int k = 0; k < rest.length(); k++) {
            char c = rest.charAt(k);
            if (quote != 0) {
                if (c == quote) quote = 0;
            } else if (c == '"' || c == '\'') {
                quote = c;
            } else if (c == '#' && (k == 0 || rest.charAt(k - 1) == ' ')) {
                return " " + rest.substring(k);
            }
        }
        return null;
    }

    // Writes one key/value in the same style as the bundled files ("double quotes", lists indented
    // one level). Anything else (e.g. lists of maps) goes through Bukkit's YAML writer.
    /**
     * The path segment Bukkit gives a key: SnakeYAML (YAML 1.1) reads unquoted yes/no/on/off/true/false
     * as booleans, so {@code yes:} ends up at "true" and {@code no:} at "false".
     */
    static String resolveKey(String key) {
        if (key.matches("yes|Yes|YES|true|True|TRUE|on|On|ON")) return "true";
        if (key.matches("no|No|NO|false|False|FALSE|off|Off|OFF")) return "false";
        return key;
    }

    private static String dump(String key, Object value, int indent, String comment) {
        String pad = repeat(' ', indent);
        String tail = comment != null ? comment : "";

        String scalar = formatScalar(value);
        if (scalar != null) return pad + key + ": " + scalar + tail + "\n";

        if (value instanceof List) {
            List<?> list = (List<?>) value;
            if (list.isEmpty()) return pad + key + ": []" + tail + "\n";
            StringBuilder sb = new StringBuilder(pad + key + ":" + tail + "\n");
            for (Object item : list) {
                String formatted = formatScalar(item);
                if (formatted == null) return dumpWithBukkit(key, value, indent);
                sb.append(pad).append("    - ").append(formatted).append('\n');
            }
            return sb.toString();
        }
        return dumpWithBukkit(key, value, indent);
    }

    private static String formatScalar(Object value) {
        if (value instanceof Boolean || value instanceof Number) return String.valueOf(value);
        if (!(value instanceof String)) return null;
        String s = (String) value;
        StringBuilder sb = new StringBuilder("\"");
        for (int k = 0; k < s.length(); k++) {
            char c = s.charAt(k);
            switch (c) {
                case '\\': sb.append("\\\\"); break;
                case '"': sb.append("\\\""); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                default:
                    if (c < 0x20) sb.append(String.format("\\x%02x", (int) c));
                    else sb.append(c);
            }
        }
        return sb.append('"').toString();
    }

    private static String dumpWithBukkit(String key, Object value, int indent) {
        YamlConfiguration tmp = new YamlConfiguration();
        tmp.set("__k", value);
        String dumped = tmp.saveToString().replaceFirst("^__k:", Matcher.quoteReplacement(key) + ":");
        if (dumped.endsWith("\n")) dumped = dumped.substring(0, dumped.length() - 1);

        // Nested lines are pushed one level deeper so lists line up with the rest of the file
        String[] parts = dumped.split("\n", -1);
        StringBuilder sb = new StringBuilder();
        for (int p = 0; p < parts.length; p++) {
            sb.append(repeat(' ', p == 0 ? indent : indent + 4)).append(parts[p]).append('\n');
        }
        return sb.toString();
    }

    private static void verify(String merged, YamlConfiguration defaults,
                               YamlConfiguration user, Set<String> alwaysDefault) {
        YamlConfiguration check = new YamlConfiguration();
        try {
            check.loadFromString(merged);
        } catch (InvalidConfigurationException e) {
            throw new IllegalStateException("merged file is not valid YAML: " + e.getMessage());
        }
        for (String path : defaults.getKeys(true)) {
            if (defaults.isConfigurationSection(path)) continue;
            if (!check.contains(path)) throw new IllegalStateException("merged file lost " + path);
            Object userValue = user.get(path);
            Object expected = alwaysDefault.contains(path) || userValue == null || userValue instanceof ConfigurationSection
                    ? defaults.get(path) : userValue;
            if (!Objects.equals(String.valueOf(expected), String.valueOf(check.get(path)))) {
                throw new IllegalStateException("merged file changed " + path);
            }
        }
    }

    private static String readAll(InputStream in) throws IOException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        byte[] chunk = new byte[8192];
        int n;
        while ((n = in.read(chunk)) != -1) buf.write(chunk, 0, n);
        return new String(buf.toByteArray(), StandardCharsets.UTF_8);
    }

    private static String repeat(char c, int count) {
        StringBuilder sb = new StringBuilder(count);
        for (int k = 0; k < count; k++) sb.append(c);
        return sb.toString();
    }
}
