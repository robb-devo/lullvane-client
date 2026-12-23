package com.lullvane.client.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WornPartsTest {
    @Test
    void aRiderWhoLooksAheadSitsLikeTheMount() {
        assertEquals(30, WornParts.ridingBodyYaw(30, 30), 1.0E-4);
        assertEquals(30, WornParts.ridingBodyYaw(30, 70), 1.0E-4);
    }

    @Test
    void theBodyTurnsAlongOnceTheHeadLooksFarAside() {
        assertEquals(12, WornParts.ridingBodyYaw(0, 60), 1.0E-4);
        assertEquals(-12, WornParts.ridingBodyYaw(0, -60), 1.0E-4);
        // the body never stays further behind the head than 85 degrees, less a fifth of that
        assertEquals(120 - 85 + 17, WornParts.ridingBodyYaw(0, 120), 1.0E-4);
    }

    @Test
    void theShortWayRoundCounts() {
        assertEquals(0, Math.floorMod(Math.round(WornParts.ridingBodyYaw(170, -170)) - 170, 360));
    }
}
