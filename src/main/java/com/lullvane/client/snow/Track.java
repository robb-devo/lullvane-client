package com.lullvane.client.snow;

import java.util.Arrays;

/**
 * What the mod knows about the snow of one block. The client thread writes, the threads that build the world's meshes read: a
 * mesh that catches half a footprint is built again right after, because its section is marked only once the print is finished.
 */
final class Track {
    private static final int CELLS = SnowLook.SIZE * SnowLook.SIZE;
    /** Steps in a pixel. */
    private static final float FINE = 8;
    private static final int FULL = 255;
    /** Seconds a track lies open, seconds it takes to fill, and in how many steps: each one builds the section again. */
    private static final int STILL = 210;
    private static final int FILLS = 150;
    private static final int STEPS = 10;

    /** How far the snow is pressed down, or pushed up where it is above 0. */
    private final byte[] changes = new byte[CELLS];
    /** Where the mod has seen itself who walked, so that its own finer track takes the place of the server's. */
    private final byte[] seen = new byte[CELLS];
    private volatile float open = 1;
    private int age;
    private int untouched;
    private float amount;

    Track(float amount) {
        this.amount = amount;
    }

    /** In pixels, with what has fallen into it since. */
    float change(int cell) {
        return changes[cell] / FINE * open;
    }

    /** 0 to 1 */
    float seen(int cell) {
        return (seen[cell] & FULL) / (float) FULL;
    }

    /** 1 for a new track, 0 for one that has filled up. */
    float open() {
        return open;
    }

    /** New steps in an old track: it stays as full as it was, and the new ones begin from there. */
    void renew() {
        untouched = 0;
        if (open < 1) {
            for (int i = 0; i < CELLS; i++) {
                changes[i] = (byte) Math.round(changes[i] * open);
            }
            open = 1;
        }
        age = 0;
    }

    /** True when it has changed something. A hollow stays a hollow when the rim of the next one runs over it. */
    boolean press(int cell, float change, float known) {
        int fine = Math.clamp(Math.round(change * FINE), -128, 127);
        int old = changes[cell];
        int pressed = fine < 0 ? Math.min(old, fine) : old < 0 ? old : Math.max(old, fine);
        int own = Math.max(seen[cell] & FULL, Math.round(Math.clamp(known, 0, 1) * FULL));
        if (pressed == old && own == (seen[cell] & FULL)) {
            return false;
        }
        changes[cell] = (byte) pressed;
        seen[cell] = (byte) own;
        return true;
    }

    /**
     * @param seconds how much older it is
     * @return whether it looks different now
     */
    boolean grow(int seconds) {
        age += seconds;
        untouched++;
        int step = Math.clamp((age - STILL) * STEPS / FILLS, 0, STEPS);
        float now = 1 - (float) step / STEPS;
        if (now >= open) {
            return false;
        }
        open = now;
        return true;
    }

    /**
     * The server shows another look here. When there is less snow than before and nobody the mod can see has been here, then something
     * else has pressed it down, a cart or a blow, and the server's look counts.
     */
    boolean serverShows(float amount) {
        boolean less = amount < this.amount - SnowLook.SIZE * 2 && untouched > 2;
        this.amount = amount;
        if (less) {
            Arrays.fill(seen, (byte) 0);
        }
        return less;
    }
}
