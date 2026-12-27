package com.lullvane.client.sound;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EchoRoomTest {
    private static float[] all(float value) {
        float[] values = new float[EchoRoom.DIRECTIONS.length];
        Arrays.fill(values, value);
        return values;
    }

    private static EchoRoom stone(float[] distances) {
        return EchoRoom.of(distances, all(1));
    }

    @Test
    void directionsHaveLengthOneAndNoneLooksDown() {
        for (float[] direction : EchoRoom.DIRECTIONS) {
            assertEquals(1, Math.sqrt(direction[0] * direction[0] + direction[1] * direction[1] + direction[2] * direction[2]), 1.0E-4);
            assertTrue(direction[1] >= 0);
        }
    }

    @Test
    void theOpenIsSilent() {
        assertEquals(EchoRoom.OPEN, stone(all(EchoRoom.NO_WALL)));
        float[] yard = all(6);
        Arrays.fill(yard, 0, EchoRoom.UPWARD, EchoRoom.NO_WALL);
        assertEquals(EchoRoom.OPEN, stone(yard));
        float[] porch = all(EchoRoom.NO_WALL);
        Arrays.fill(porch, 0, EchoRoom.UPWARD, 4);
        assertEquals(EchoRoom.OPEN, stone(porch));
    }

    @Test
    void largerRoomsAnswerLonger() {
        EchoRoom cave = stone(all(5));
        EchoRoom hall = stone(all(20));
        assertEquals(1, cave.level());
        assertEquals(1, hall.level());
        assertTrue(hall.decay() > 1.5 * cave.decay());
        assertTrue(hall.delay() > cave.delay());
        assertTrue(stone(all(64)).decay() <= 3.2F);
    }

    @Test
    void smallAndSoftRoomsHardlyAnswer() {
        assertTrue(stone(all(2)).level() < 0.3F);
        assertTrue(EchoRoom.of(all(6), all(0.5F)).level() < 0.5F);
        assertEquals(EchoRoom.OPEN, EchoRoom.of(all(6), all(0.05F)));
    }

    @Test
    void aHoleInTheRoofDoesNotEndIt() {
        float[] hall = all(15);
        hall[0] = EchoRoom.NO_WALL;
        assertTrue(stone(hall).level() > 0.8F);
    }

    @Test
    void aStepFurtherSoundsTheSame() {
        assertTrue(stone(all(10)).soundsLike(stone(all(10.5F))));
        assertTrue(!stone(all(5)).soundsLike(stone(all(15))));
    }
}
