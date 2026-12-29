package com.lullvane.client.server;

import net.minecraft.client.resources.server.DownloadQueue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PackPreloaderTest {
    private static final String HASH = "0123456789abcdef0123456789abcdef01234567";

    @TempDir
    private Path cache;
    private final Properties index = new Properties();

    @BeforeEach
    void describePlaces() {
        index.setProperty("places", "hub, start, far");
        index.setProperty("first", "start");
        for (String place : List.of("hub", "start", "far")) {
            index.setProperty(place + ".file", place + ".zip");
            index.setProperty(place + ".sha1", HASH);
            index.setProperty(place + ".servers", place.equals("hub") ? "*" : place);
        }
    }

    private static UUID id(String place) {
        return UUID.nameUUIDFromBytes(("aetherion:sounds:" + place).getBytes(StandardCharsets.UTF_8));
    }

    private Map<UUID, DownloadQueue.DownloadRequest> sounds(boolean newcomer) throws IOException {
        Map<UUID, DownloadQueue.DownloadRequest> packs = new HashMap<>();
        PackPreloader.addSounds(packs, index, cache, newcomer);
        return packs;
    }

    @Test
    void aNewcomerGetsWhatEverybodyHasAndTheFirstPlace() throws IOException {
        Map<UUID, DownloadQueue.DownloadRequest> packs = sounds(true);
        assertEquals(Set.of(id("hub"), id("start")), packs.keySet());
        assertEquals("http://play.lullvane.com:8088/hub.zip", packs.get(id("hub")).url().toString());
        assertEquals(HASH, packs.get(id("hub")).hash().toString());
    }

    @Test
    void othersGetThePlacesTheyKnowWhenThoseHaveChanged() throws IOException {
        Files.createDirectories(cache.resolve(id("far").toString()));
        Files.createDirectories(cache.resolve(id("hub").toString()));
        Files.createFile(cache.resolve(id("hub").toString()).resolve(HASH));
        assertEquals(Set.of(id("far")), sounds(false).keySet());
    }

    @Test
    void knowsAPackByItsSize() throws IOException {
        assertFalse(PackPreloader.hasFileOfSize(cache.resolve("none"), 3));
        Files.write(cache.resolve("pack"), new byte[3]);
        assertTrue(PackPreloader.hasFileOfSize(cache, 3));
        assertFalse(PackPreloader.hasFileOfSize(cache, 4));
    }
}
