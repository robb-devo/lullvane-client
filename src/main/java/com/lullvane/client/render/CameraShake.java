package com.lullvane.client.render;

import com.lullvane.client.config.LullvaneConfig;
import com.lullvane.client.network.EffectPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;

/**
 * A short tremble of the camera when something heavy comes down near the player. The view only rolls and bobs: it never turns
 * away from what the crosshair is on.
 */
public final class CameraShake {
    private static final int MILLIS_PER_TICK = 50;
    private static final int MAX_MILLIS = 1500;
    /** At full strength, in radians and in blocks. */
    private static final float ROLL = 0.024F;
    private static final float LIFT = 0.07F;
    /** Swings a second. Two that never meet, so that it does not look like a pendulum. */
    private static final float ROLL_SPEED = 9.0F;
    private static final float LIFT_SPEED = 13.0F;

    private static float strength;
    private static long start;
    private static int length;

    private CameraShake() {
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(EffectPayload.TYPE, EffectPayload.CODEC);
        ClientPlayNetworking.registerGlobalReceiver(EffectPayload.TYPE, (payload, context) -> {
            if (payload.effect().equals(EffectPayload.SHAKE)) {
                shake(payload.strength(), payload.ticks());
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((listener, minecraft) -> length = 0);
    }

    private static void shake(float newStrength, int ticks) {
        // A weaker one does not calm down a stronger one that is still going on.
        if (LullvaneConfig.get().cameraShake && newStrength > left()) {
            strength = Math.clamp(newStrength, 0.0F, 1.0F);
            length = Math.clamp(ticks * MILLIS_PER_TICK, 0, MAX_MILLIS);
            start = Util.getMillis();
        }
    }

    /** How strong it is right now. */
    private static float left() {
        return strength * fade(Util.getMillis() - start, length);
    }

    /** In radians for the camera. */
    public static float roll() {
        return swing(ROLL, ROLL_SPEED);
    }

    /** In blocks. */
    public static float lift() {
        return swing(LIFT, LIFT_SPEED);
    }

    private static float swing(float size, float speed) {
        float left = left();
        return left == 0.0F ? 0.0F : size * left * Mth.sin((Util.getMillis() - start) / 1000.0F * speed * Mth.TWO_PI);
    }

    /** From 1 at the start to 0 at the end, most of it early. */
    static float fade(long millis, int length) {
        if (millis < 0 || millis >= length) {
            return 0.0F;
        }
        float left = 1.0F - (float) millis / length;
        return left * left;
    }
}
