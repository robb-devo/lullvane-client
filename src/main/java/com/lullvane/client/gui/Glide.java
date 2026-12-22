package com.lullvane.client.gui;

/** A value that glides to its target, equally fast at every frame rate. */
public final class Glide {
    private static final float TICKS_PER_SECOND = 20;
    private static final float CLOSE_ENOUGH = 0.002F;

    private final float speed;
    private float value = Float.NaN;

    /** @param speed after 1/speed seconds, about two thirds of the way are done */
    public Glide(float speed) {
        this.speed = speed;
    }

    /** Moves on by one frame and returns the new value. The first call jumps straight to the target. */
    public float to(float target, float partialTick) {
        float step = 1 - (float) Math.exp(-speed * partialTick / TICKS_PER_SECOND);
        value = Float.isNaN(value) || Math.abs(target - value) < CLOSE_ENOUGH ? target : value + (target - value) * step;
        return value;
    }

    /** Starts and stops gently. */
    public static float ease(float progress) {
        return progress * progress * (3 - 2 * progress);
    }

    /** Starts fast and slows down. */
    public static float easeOut(float progress) {
        float rest = 1 - progress;
        return 1 - rest * rest * rest;
    }
}
