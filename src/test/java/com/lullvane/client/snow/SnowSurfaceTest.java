package com.lullvane.client.snow;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SnowSurfaceTest {
    private static final int SIZE = SnowLook.SIZE;

    private static SnowLook level(float height, boolean trodden) {
        float[] heights = new float[SIZE * SIZE];
        Arrays.fill(heights, height);
        return new SnowLook(heights, trodden, null);
    }

    /** The surface of one block in a row from west to east; no snow to the north and south of it. */
    private static SnowSurface surface(int at, IntFunction<SnowLook> looks, IntFunction<Track> tracks) {
        return new SnowSurface(new SnowSurface.Surroundings() {
            @Override
            public SnowLook look(int x, int z) {
                return z == 0 ? looks.apply(at + x) : null;
            }

            @Override
            public Track track(int x, int z) {
                return z == 0 ? tracks.apply(at + x) : null;
            }
        });
    }

    private static void press(Track track, int block, Shape shape, double middleX) {
        for (int z = 0; z < SIZE; z++) {
            for (int x = 0; x < SIZE; x++) {
                double awayX = block + (x + 0.5) / SIZE - middleX;
                double awayZ = (z + 0.5) / SIZE - 0.5;
                track.press(z * SIZE + x, shape.change(awayX, awayZ), shape.known(awayX, awayZ));
            }
        }
    }

    @Test
    void untouchedSnowStaysLevelAndBright() {
        SnowSurface surface = surface(0, block -> level(6, false), block -> new Track(0));
        AtomicInteger pieces = new AtomicInteger();
        surface.pieces((x, z, size) -> pieces.incrementAndGet());
        assertEquals(4, pieces.get());
        assertEquals(6, surface.height(8, 8), 1.0E-4);
        assertEquals(1, surface.shade(8, 8), 1.0E-4);
        assertFalse(surface.showsSide(1, 0));
        assertTrue(surface.showsSide(0, 1));
    }

    @Test
    void footprintsMeetAtTheBorderOfTwoBlocks() {
        Track[] tracks = {new Track(0), new Track(0)};
        Shape foot = Shape.foot(0, 0.2, 0.12, 5, 0.1);
        press(tracks[0], 0, foot, 1);
        press(tracks[1], 1, foot, 1);
        IntFunction<Track> near = block -> block == 0 || block == 1 ? tracks[block] : null;
        SnowSurface west = surface(0, block -> level(6, false), near);
        SnowSurface east = surface(1, block -> level(6, false), near);
        for (int z = 0; z <= SIZE; z++) {
            assertEquals(west.height(SIZE, z), east.height(0, z), 1.0E-4, "row " + z);
        }
        assertTrue(west.height(SIZE, 8) < 2.5, "No hollow: " + west.height(SIZE, 8));
        float highest = 0;
        for (int z = 0; z <= SIZE; z++) {
            highest = Math.max(highest, west.height(SIZE - 1, z));
        }
        assertTrue(highest > 6.2, "No rim: " + highest);
    }

    @Test
    void theServersTrackGivesWayToOurOwnAndComesBackForACart() {
        Track track = new Track(level(0.5F, true).amount());
        press(track, 0, Shape.trail(2), 0.5);
        SnowSurface surface = surface(0, block -> block == 0 ? level(0.5F, true) : null, block -> block == 0 ? track : null);
        assertTrue(surface.height(8, 8) > 4, "Only the trough: " + surface.height(8, 8));
        for (int i = 0; i < 5; i++) {
            track.grow(1);
        }
        assertFalse(track.serverShows(level(0.5F, true).amount()));
        assertTrue(track.serverShows(0));
        assertEquals(0, track.seen(0));
    }

    @Test
    void tracksFillSlowlyAndNeverSpringOpenAgain() {
        Track track = new Track(0);
        track.press(0, -5, 0);
        float before = track.change(0);
        int changes = 0;
        for (int second = 0; second < 600; second++) {
            changes += track.grow(1) ? 1 : 0;
            assertTrue(track.change(0) >= before);
            assertTrue(track.change(0) - before < 0.6, "It jumps");
            before = track.change(0);
        }
        assertEquals(10, changes);
        assertEquals(0, before, 0.0F);
        track.renew();
        assertEquals(0, track.change(0));
    }

    @Test
    void topsAreReadFromAModel() {
        float[] heights = new float[SIZE * SIZE];
        assertTrue(SnowLook.addTop(heights, sheet(0, 0.5F, 0.25F, 1)));
        assertEquals(4, heights[0]);
        assertEquals(0, heights[SIZE - 1]);
        assertFalse(SnowLook.addTop(heights, sheet(0, 1, -0.5F, 1)));
        assertFalse(SnowLook.addTop(heights, sheet(0, 1.1F, 0.5F, 1)));
    }

    private static int[] sheet(float west, float east, float height, float south) {
        int[] vertices = new int[32];
        float[][] corners = {{west, 0}, {west, south}, {east, south}, {east, 0}};
        for (int i = 0; i < 4; i++) {
            vertices[i * 8] = Float.floatToRawIntBits(corners[i][0]);
            vertices[i * 8 + 1] = Float.floatToRawIntBits(height);
            vertices[i * 8 + 2] = Float.floatToRawIntBits(corners[i][1]);
        }
        return vertices;
    }
}
