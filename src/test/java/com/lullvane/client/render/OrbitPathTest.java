package com.lullvane.client.render;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrbitPathTest {
    private static final double FRAME = 1.0 / 144;

    private static double[] room(double distance) {
        double[] room = new double[OrbitPath.RAYS];
        Arrays.fill(room, distance);
        return room;
    }

    /** Neither the speed nor the distance ever jumps from one frame to the next. */
    private static void assertSmooth(OrbitPath path) {
        double yaw = path.yaw(0);
        double speed = 0;
        double distance = path.distance(yaw);
        for (int frame = 1; frame < 144 * 120; frame++) {
            double next = path.yaw(frame * FRAME);
            double nextSpeed = (next - yaw) / FRAME;
            assertEquals(speed, nextSpeed, 0.1, "speed at frame " + frame);
            assertTrue(Math.abs(nextSpeed) < 7.1);
            assertEquals(distance, path.distance(next), 0.01, "distance at frame " + frame);
            yaw = next;
            speed = nextSpeed;
            distance = path.distance(next);
        }
    }

    @Test
    void allTheWayRoundInTheOpen() {
        OrbitPath path = OrbitPath.find(room(9), -90);
        assertNotNull(path);
        assertTrue(path.isCircle());
        assertEquals(270, path.yaw(0), 1.0E-9);
        assertEquals(OrbitPath.FAR, path.distance(123), 1.0E-9);
        assertTrue(path.yaw(60) - path.yaw(0) > 360);
        assertSmooth(path);
    }

    @Test
    void neverBehindAWall() {
        double[] room = room(6);
        Arrays.fill(room, 40, 70, 0.4);
        room[100] = 2.1;
        for (double yaw : new double[] {0, 100, 150, 200, 350, -500}) {
            OrbitPath path = OrbitPath.find(room, yaw);
            assertNotNull(path);
            assertFalse(path.isCircle());
            for (double seconds = 0; seconds < 200; seconds += 0.05) {
                double ray = path.yaw(seconds) / 360 * OrbitPath.RAYS;
                int before = Math.floorMod((int) Math.floor(ray + 1.0E-6), OrbitPath.RAYS);
                assertTrue(before < 40 || before >= 70, "in the wall at " + before);
                assertTrue(path.distance(path.yaw(seconds)) <= room[before] + 0.05, "through the wall at " + before);
            }
            assertSmooth(path);
        }
    }

    @Test
    void nothingWithoutRoom() {
        assertNull(OrbitPath.find(room(1), 0));
        double[] slit = room(1);
        Arrays.fill(slit, 10, 20, 5);
        assertNull(OrbitPath.find(slit, 0));
    }
}
