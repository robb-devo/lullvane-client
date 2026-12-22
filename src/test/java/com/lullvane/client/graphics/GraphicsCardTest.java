package com.lullvane.client.graphics;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GraphicsCardTest {
    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
        NVIDIA GeForce RTX 4070/PCIe/SSE2                      | BALANCED
        NVIDIA GeForce GTX 1060 6GB/PCIe/SSE2                  | PERFORMANCE
        AMD Radeon RX 7800 XT                                  | BALANCED
        AMD Radeon RX 9070 XT                                  | BALANCED
        AMD Radeon RX 580 Series                               | PERFORMANCE
        AMD Radeon(TM) Graphics                                | PERFORMANCE
        AMD Radeon(TM) Vega 8 Graphics                         | PERFORMANCE
        Intel(R) Arc(TM) A770 Graphics                         | BALANCED
        Intel(R) Iris(R) Xe Graphics                           | PERFORMANCE
        Intel(R) UHD Graphics 630                              | MAX_FPS
        Mesa Intel(R) HD Graphics 520 (SKL GT2)                | MAX_FPS
        Apple M2                                               | PERFORMANCE
        llvmpipe (LLVM 17.0.6, 256 bits)                       | MAX_FPS
        A card nobody has heard of                             | PERFORMANCE
        """)
    void recommendsWhatTheCardCanDo(String renderer, GraphicsProfile expected) {
        assertEquals(expected, GraphicsCard.recommendedProfile(renderer));
    }
}
