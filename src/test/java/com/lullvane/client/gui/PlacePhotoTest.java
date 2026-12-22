package com.lullvane.client.gui;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlacePhotoTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/lullvane");

    @Test
    void everyPlaceHasAPhotoAndACaption() throws IOException {
        try (Stream<Path> photos = Files.list(ASSETS.resolve("textures/gui/place"))) {
            assertEquals(new TreeSet<>(PlacePhoto.PLACES),
                photos.map(photo -> photo.getFileName().toString().replace(".jpg", "")).collect(Collectors.toCollection(TreeSet::new)));
        }
        String language = Files.readString(ASSETS.resolve("lang/en_us.json"));
        for (String place : PlacePhoto.PLACES) {
            assertTrue(language.contains("\"lullvane.place." + place + "\""), place);
        }
    }
}
