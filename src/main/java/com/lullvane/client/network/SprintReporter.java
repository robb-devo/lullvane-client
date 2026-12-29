package com.lullvane.client.network;

import com.lullvane.client.config.LullvaneConfig;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;

/**
 * Makes the sprint key work on Lullvane's mounts. Minecraft tells a server about sprinting on foot and on a camel, but on
 * no other ride, so a horse never learns of the key. Only a server that listens on {@code lullvane:sprint} gets the
 * message: once after joining, so that it knows the key can be used, and then whenever the key changes on a mount.
 */
public final class SprintReporter {
    private static final int UNKNOWN = -1;
    private static final int RELEASED = 0;
    private static final int PRESSED = 1;

    /** What the current server was told last. */
    private static int sent = UNKNOWN;

    private SprintReporter() {
    }

    public static void register() {
        PayloadTypeRegistry.serverboundPlay().register(SprintPayload.TYPE, SprintPayload.CODEC);
        ClientPlayConnectionEvents.JOIN.register((listener, sender, minecraft) -> sent = UNKNOWN);
        ClientTickEvents.END_CLIENT_TICK.register(SprintReporter::tick);
    }

    private static void tick(Minecraft minecraft) {
        boolean enabled = LullvaneConfig.get().mountSprint;
        if (minecraft.player == null || !enabled && sent != PRESSED || !ClientPlayNetworking.canSend(SprintPayload.TYPE)) {
            return;
        }
        boolean pressed = enabled && minecraft.player.isPassenger() && minecraft.options.keySprint.isDown();
        int current = pressed ? PRESSED : RELEASED;
        if (current != sent) {
            ClientPlayNetworking.send(new SprintPayload(pressed));
            sent = current;
        }
    }
}
