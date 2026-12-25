package com.lullvane.client.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CameraShakeTest {
    @Test
    void fadesFromFullToNothing() {
        assertEquals(1.0F, CameraShake.fade(0, 400));
        assertTrue(CameraShake.fade(200, 400) < 0.5F);
        assertEquals(0.0F, CameraShake.fade(400, 400));
    }

    @Test
    void isStillWithoutAShake() {
        assertEquals(0.0F, CameraShake.fade(0, 0));
        assertEquals(0.0F, CameraShake.fade(-5, 400));
    }
}
