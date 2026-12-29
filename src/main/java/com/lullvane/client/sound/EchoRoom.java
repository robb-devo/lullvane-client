package com.lullvane.client.sound;

import net.minecraft.util.Mth;

/**
 * How a place answers to a sound, from looks in all directions but down.
 *
 * @param level how loud the answer is, from 0 in the open to 1
 * @param decay seconds until it has died away
 * @param delay seconds until the first of it comes back from the walls
 */
record EchoRoom(float level, float decay, float delay) {
    static final EchoRoom OPEN = new EchoRoom(0.0F, 1.0F, 0.0F);

    /** A look that found no wall. */
    static final float NO_WALL = Float.POSITIVE_INFINITY;

    private static final float SPEED_OF_SOUND = 343.0F;
    private static final float MAX_DECAY = 3.2F;
    private static final float MAX_DELAY = 0.09F;

    /** Unit vectors: first those that look for a roof, then those that look for walls. */
    static final float[][] DIRECTIONS = directions();
    static final int UPWARD = 9;

    private static float[][] directions() {
        float[][] directions = new float[UPWARD + 12][];
        directions[0] = new float[] {0.0F, 1.0F, 0.0F};
        ring(directions, 1, 3, 65.0F);
        ring(directions, 4, 5, 40.0F);
        ring(directions, UPWARD, 4, 15.0F);
        ring(directions, UPWARD + 4, 8, 0.0F);
        return directions;
    }

    private static void ring(float[][] directions, int from, int count, float pitch) {
        float up = Mth.sin(pitch * Mth.DEG_TO_RAD);
        float out = Mth.cos(pitch * Mth.DEG_TO_RAD);
        for (int i = 0; i < count; i++) {
            // Not along the axes, where a straight corridor would let most of them through
            float yaw = (i + 0.3F) / count * Mth.TWO_PI;
            directions[from + i] = new float[] {out * Mth.cos(yaw), up, out * Mth.sin(yaw)};
        }
    }

    /**
     * @param distances in blocks for each of the {@link #DIRECTIONS}, or {@link #NO_WALL}
     * @param hardness  of what was found there, from 0 for wool to 1 for stone
     */
    static EchoRoom of(float[] distances, float[] hardness) {
        // A yard has walls but no roof, and a porch a roof but no walls. Neither of them holds a sound.
        float closed = Math.min(closed(distances, 0, UPWARD), closed(distances, UPWARD, DIRECTIONS.length));
        if (closed == 0.0F) {
            return OPEN;
        }
        float size = 0.0F;
        float hard = 0.0F;
        int walls = 0;
        for (int i = 0; i < DIRECTIONS.length; i++) {
            if (distances[i] != NO_WALL) {
                size += distances[i];
                hard += hardness[i];
                walls++;
            }
        }
        size /= walls;
        hard /= walls;
        float level = smooth(0.5F, 0.9F, closed) * smooth(0.25F, 0.85F, hard) * smooth(1.0F, 4.0F, size);
        float decay = Math.min(MAX_DECAY, 0.6F * (float) Math.pow(size, 0.55)) * (0.6F + 0.4F * hard);
        return level < 0.02F ? OPEN : new EchoRoom(level, decay, Math.min(MAX_DELAY, size / SPEED_OF_SOUND));
    }

    private static float closed(float[] distances, int from, int to) {
        int walls = 0;
        for (int i = from; i < to; i++) {
            if (distances[i] != NO_WALL) {
                walls++;
            }
        }
        return (float) walls / (to - from);
    }

    private static float smooth(float from, float to, float value) {
        float x = Math.clamp((value - from) / (to - from), 0.0F, 1.0F);
        return x * x * (3.0F - 2.0F * x);
    }

    /** Whether the difference can be heard. */
    boolean soundsLike(EchoRoom other) {
        return Math.abs(decay - other.decay) < 0.12F * other.decay && Math.abs(delay - other.delay) < 0.006F;
    }
}
