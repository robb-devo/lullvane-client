package com.lullvane.client.render;

import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/**
 * The way of {@link IdleCamera} round the player: all the way round where there is room, to and fro where a wall is in the way.
 * It comes nearer to a wall in good time and leaves it as slowly. Angles are the yaw the camera looks along, in degrees.
 */
final class OrbitPath {
    /** Directions the room is measured in. */
    static final int RAYS = 128;
    static final double FAR = 3.8;
    /** With less room than this there is no picture. */
    static final double NEAR = 1.7;

    private static final double DEGREES_PER_RAY = 360.0 / RAYS;
    private static final double DEGREES_PER_SECOND = 7.0;
    private static final double SMALLEST_SWING = 60;
    /** How much farther away the camera may be from one ray to the next. */
    private static final double SLOPE = 0.09;
    private static final int SOFTNESS = 5;
    /** Seconds until the camera begins to turn, and until it turns at full speed. */
    private static final double TURN_AFTER = 1.2;
    private static final double GATHER = 2.5;

    private final double[] distance;
    /** Half the width of the swing, or 0 for all the way round. */
    private final double swing;
    private final double middle;
    private final double start;

    private OrbitPath(double[] distance, double start, double middle, double swing) {
        this.distance = distance;
        this.start = start;
        this.middle = middle;
        this.swing = swing;
    }

    /**
     * @param room blocks from the player to the nearest wall for each ray, the first one for a camera that looks along yaw 0
     * @param yaw where the camera looks now; it starts there, or as near to it as there is room
     */
    @Nullable
    static OrbitPath find(double[] room, double yaw) {
        boolean[] free = new boolean[RAYS];
        int widest = 0;
        int first = 0;
        for (int i = 0; i < RAYS; i++) {
            free[i] = room[i] >= NEAR;
        }
        for (int i = 0; i < RAYS; i++) {
            int width = 0;
            while (width < RAYS && free[(i + width) % RAYS]) {
                width++;
            }
            if (width > widest) {
                widest = width;
                first = i;
            }
        }
        double from = yaw - 360 * Math.floor(yaw / 360);
        double[] distance = soften(room, free);
        if (widest == RAYS) {
            return new OrbitPath(distance, from, 0, 0);
        }
        double swing = (widest - 1) * DEGREES_PER_RAY / 2;
        if (swing * 2 < SMALLEST_SWING) {
            return null;
        }
        double middle = first * DEGREES_PER_RAY + swing;
        double away = from - middle - 360 * Math.round((from - middle) / 360);
        return new OrbitPath(distance, middle + Math.clamp(away, -swing, swing), middle, swing);
    }

    private static double[] soften(double[] room, boolean[] free) {
        double[] slope = new double[RAYS];
        for (int i = 0; i < RAYS; i++) {
            double nearest = FAR;
            for (int j = 0; j < RAYS; j++) {
                if (free[j]) {
                    int apart = Math.abs(i - j);
                    nearest = Math.min(nearest, room[j] + SLOPE * Math.min(apart, RAYS - apart));
                }
            }
            slope[i] = nearest;
        }
        return average(lowest(slope));
    }

    private static double[] lowest(double[] values) {
        double[] result = new double[RAYS];
        Arrays.fill(result, FAR);
        for (int i = 0; i < RAYS; i++) {
            for (int j = -SOFTNESS; j <= SOFTNESS; j++) {
                result[i] = Math.min(result[i], values[Math.floorMod(i + j, RAYS)]);
            }
        }
        return result;
    }

    private static double[] average(double[] values) {
        double[] result = new double[RAYS];
        for (int i = 0; i < RAYS; i++) {
            for (int j = -SOFTNESS; j <= SOFTNESS; j++) {
                result[i] += values[Math.floorMod(i + j, RAYS)] / (2 * SOFTNESS + 1);
            }
        }
        return result;
    }

    boolean isCircle() {
        return swing == 0;
    }

    /** Not wrapped, so that it never jumps. */
    double yaw(double seconds) {
        double turning = Math.max(0, seconds - TURN_AFTER);
        double turned = DEGREES_PER_SECOND * (turning < GATHER ? turning * turning / (2 * GATHER) : turning - GATHER / 2);
        if (isCircle()) {
            return start + turned;
        }
        // The farther end first
        double phase = Math.asin(Math.clamp((start - middle) / swing, -1, 1));
        return start > middle ? middle + swing * Math.sin(Math.PI - phase + turned / swing) : middle + swing * Math.sin(phase + turned / swing);
    }

    double distance(double yaw) {
        double ray = yaw / DEGREES_PER_RAY;
        int before = (int) Math.floor(ray);
        double part = ray - before;
        return distance[Math.floorMod(before, RAYS)] * (1 - part) + distance[Math.floorMod(before + 1, RAYS)] * part;
    }

    /** From 0 to 1 without a visible start or stop. */
    static double ease(double part) {
        double x = Math.clamp(part, 0, 1);
        return x * x * x * (x * (x * 6 - 15) + 10);
    }
}
