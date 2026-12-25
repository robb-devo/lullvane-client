package com.lullvane.client.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AimedWeaponTest {
    @Test
    void slowsTheMouseByTheZoom() {
        assertEquals(1.0F / 3.0F, AimedWeapon.mouseSpeed(3.0F, 1.0F), 1.0E-6F);
    }

    @Test
    void leavesTheMouseAloneWhereNothingComesNearer() {
        assertEquals(1.0F, AimedWeapon.mouseSpeed(0.0F, 1.0F), "a weapon without sights");
        assertEquals(1.0F, AimedWeapon.mouseSpeed(3.0F, 0.0F), "FOV effects switched off");
    }
}
