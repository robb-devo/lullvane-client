package com.lullvane.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResourcesTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/lullvane");
    private static final Path CODE = Path.of("src/main/java");
    /** Whole keys, not the beginnings that the code completes. */
    private static final Pattern KEY_IN_CODE = Pattern.compile("\"(lullvane\\.[a-z_]+\\.[a-z_.]*[a-z_])\"");
    private static final Pattern PLACEHOLDER = Pattern.compile("%(\\d\\$)?s");

    private static JsonObject language(String code) throws IOException {
        try (Reader reader = Files.newBufferedReader(ASSETS.resolve("lang/" + code + ".json"))) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static long placeholders(JsonObject language, String key) {
        return PLACEHOLDER.matcher(language.get(key).getAsString()).results().count();
    }

    @Test
    void bothLanguagesHaveTheSameTexts() throws IOException {
        JsonObject english = language("en_us");
        JsonObject german = language("de_de");
        assertEquals(english.keySet(), german.keySet());
        for (String key : english.keySet()) {
            assertFalse(german.get(key).getAsString().isBlank(), key);
            assertEquals(placeholders(english, key), placeholders(german, key), key);
        }
    }

    @Test
    void everyTextInTheCodeExists() throws IOException {
        Set<String> used = new TreeSet<>();
        try (Stream<Path> files = Files.walk(CODE)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                Matcher matcher = KEY_IN_CODE.matcher(Files.readString(file));
                while (matcher.find()) {
                    used.add(matcher.group(1));
                }
            }
        }
        assertFalse(used.isEmpty());
        used.removeAll(language("en_us").keySet());
        assertTrue(used.isEmpty(), "Without a text: " + used);
    }
}
