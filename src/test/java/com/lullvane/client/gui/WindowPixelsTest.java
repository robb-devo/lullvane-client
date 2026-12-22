package com.lullvane.client.gui;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WindowPixelsTest {
    @ParameterizedTest
    @CsvSource({
        "1920, 1080, 1",
        "2560, 1440, 1.3333",
        "3440, 1440, 1.3333",
        "3840, 2160, 2",
        "1280,  720, 0.6667",
        "1080, 1920, 0.6353",
        " 320,  240, 0.55"
    })
    void growsWithTheWindow(int width, int height, float expected) {
        assertEquals(expected, WindowPixels.scale(width, height), 0.0001F);
    }
}
